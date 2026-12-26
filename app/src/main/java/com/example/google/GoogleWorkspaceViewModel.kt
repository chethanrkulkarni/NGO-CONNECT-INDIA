package com.example.google

import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.model.DonationRecord
import com.example.data.model.NgoOrganization
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

data class PendingConsentPrompt(
    val service: GoogleWorkspaceService,
    val pendingIntent: PendingIntent
)

data class GoogleWorkspaceUiState(
    val identity: VerifiedIdentitySummary = VerifiedIdentitySummary(),
    val connectedServices: Set<GoogleWorkspaceService> = emptySet(),
    val busyService: GoogleWorkspaceService? = null,
    val statusMessage: String? = null,
    val errorMessage: String? = null,
    val calendarEvents: List<CalendarEventItem> = emptyList(),
    val gmailMessages: List<GmailMessageItem> = emptyList(),
    val driveFiles: List<DriveFileItem> = emptyList(),
    val downloadedFilePreview: Pair<String, String>? = null,
    val contacts: List<GoogleContactItem> = emptyList(),
    val tasks: List<GoogleTaskItem> = emptyList(),
    val lastSheet: SheetSummaryItem? = null,
    val lastDoc: DocSummaryItem? = null
)

/**
 * ViewModel orchestrating incremental Google OAuth 2.0 consent, automatic expired-token refresh,
 * and live Google Workspace actions integrated across NGO Connect India.
 */
class GoogleWorkspaceViewModel(
    private val authManager: GoogleWorkspaceAuthManager,
    private val apiClient: GoogleWorkspaceApiClient = GoogleWorkspaceApiClient()
) : ViewModel() {

    private val _uiState = MutableStateFlow(GoogleWorkspaceUiState())
    val uiState: StateFlow<GoogleWorkspaceUiState> = _uiState.asStateFlow()

    private val _pendingConsent = MutableStateFlow<PendingConsentPrompt?>(null)
    val pendingConsent: StateFlow<PendingConsentPrompt?> = _pendingConsent.asStateFlow()

    private var pendingAuthorizedAction: (suspend (String) -> Unit)? = null

    init {
        refreshIdentity()
    }

    fun refreshIdentity() {
        viewModelScope.launch {
            val verified = authManager.verifyIdentitySession()
            _uiState.value = _uiState.value.copy(
                identity = verified,
                connectedServices = authManager.getConnectedServices()
            )
        }
    }

    fun clearMessages() {
        _uiState.value = _uiState.value.copy(statusMessage = null, errorMessage = null)
    }

    fun clearFilePreview() {
        _uiState.value = _uiState.value.copy(downloadedFilePreview = null)
    }

    fun clearSessionOnLogout() {
        authManager.clearAllInMemoryTokens()
        pendingAuthorizedAction = null
        _pendingConsent.value = null
        _uiState.value = GoogleWorkspaceUiState()
    }

    /**
     * Core incremental-permission wrapper:
     * 1. Requests ONLY the scope for [service].
     * 2. If user hasn't consented yet, emits [pendingConsent] so Compose launches Google's official consent screen.
     * 3. If a cached token expires (HTTP 401), automatically clears & refreshes once seamlessly.
     */
    private fun runWithServiceAuth(
        service: GoogleWorkspaceService,
        action: suspend (String) -> Unit
    ) {
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(
                busyService = service,
                errorMessage = null
            )
            when (val outcome = authManager.authorizeService(service, forceRefresh = false)) {
                is ScopeAuthOutcome.Authorized -> {
                    executeWithAutoRefresh(service, outcome.accessToken, action)
                }
                is ScopeAuthOutcome.NeedsUserConsent -> {
                    pendingAuthorizedAction = action
                    _pendingConsent.value = PendingConsentPrompt(service, outcome.pendingIntent)
                    _uiState.value = _uiState.value.copy(busyService = null)
                }
                is ScopeAuthOutcome.Failed -> {
                    _uiState.value = _uiState.value.copy(
                        busyService = null,
                        errorMessage = outcome.message
                    )
                }
            }
        }
    }

    fun onConsentActivityResult(service: GoogleWorkspaceService, data: Intent?) {
        _pendingConsent.value = null
        val actionToResume = pendingAuthorizedAction
        pendingAuthorizedAction = null

        viewModelScope.launch {
            when (val outcome = authManager.handleConsentResult(service, data)) {
                is ScopeAuthOutcome.Authorized -> {
                    _uiState.value = _uiState.value.copy(
                        connectedServices = authManager.getConnectedServices(),
                        statusMessage = "${service.title} connected securely."
                    )
                    if (actionToResume != null) {
                        executeWithAutoRefresh(service, outcome.accessToken, actionToResume)
                    }
                }
                is ScopeAuthOutcome.Failed -> {
                    _uiState.value = _uiState.value.copy(
                        busyService = null,
                        errorMessage = outcome.message
                    )
                }
                is ScopeAuthOutcome.NeedsUserConsent -> {
                    _uiState.value = _uiState.value.copy(busyService = null)
                }
            }
        }
    }

    private suspend fun executeWithAutoRefresh(
        service: GoogleWorkspaceService,
        initialToken: String,
        action: suspend (String) -> Unit
    ) {
        _uiState.value = _uiState.value.copy(
            busyService = service,
            connectedServices = authManager.getConnectedServices(),
            errorMessage = null
        )
        try {
            action(initialToken)
            _uiState.value = _uiState.value.copy(
                busyService = null,
                connectedServices = authManager.getConnectedServices()
            )
        } catch (e: CancellationException) {
            throw e
        } catch (_: GoogleApiException.TokenExpiredException) {
            // Automatically refresh expired OAuth token once
            authManager.invalidateToken(service)
            when (val refreshed = authManager.authorizeService(service, forceRefresh = true)) {
                is ScopeAuthOutcome.Authorized -> {
                    try {
                        action(refreshed.accessToken)
                        _uiState.value = _uiState.value.copy(
                            busyService = null,
                            connectedServices = authManager.getConnectedServices()
                        )
                    } catch (retryErr: Exception) {
                        _uiState.value = _uiState.value.copy(
                            busyService = null,
                            errorMessage = retryErr.localizedMessage ?: "Request failed after token refresh."
                        )
                    }
                }
                is ScopeAuthOutcome.NeedsUserConsent -> {
                    pendingAuthorizedAction = action
                    _pendingConsent.value = PendingConsentPrompt(service, refreshed.pendingIntent)
                    _uiState.value = _uiState.value.copy(busyService = null)
                }
                is ScopeAuthOutcome.Failed -> {
                    _uiState.value = _uiState.value.copy(
                        busyService = null,
                        errorMessage = refreshed.message
                    )
                }
            }
        } catch (e: GoogleApiException.PermissionDeniedException) {
            authManager.invalidateToken(service)
            _uiState.value = _uiState.value.copy(
                busyService = null,
                connectedServices = authManager.getConnectedServices(),
                errorMessage = e.message
            )
        } catch (e: Exception) {
            _uiState.value = _uiState.value.copy(
                busyService = null,
                errorMessage = e.localizedMessage ?: "Could not complete ${service.title} request."
            )
        }
    }

    // --- PERMISSION CONNECT / REVOKE ---

    fun connectService(service: GoogleWorkspaceService) {
        runWithServiceAuth(service) { token ->
            when (service) {
                GoogleWorkspaceService.CALENDAR_MEET -> {
                    val events = apiClient.listUpcomingCalendarEvents(token)
                    _uiState.value = _uiState.value.copy(
                        calendarEvents = events,
                        statusMessage = "Connected Calendar & Meet (${events.size} upcoming events)."
                    )
                }
                GoogleWorkspaceService.GMAIL -> {
                    val msgs = apiClient.searchGmailMessages(token)
                    _uiState.value = _uiState.value.copy(
                        gmailMessages = msgs,
                        statusMessage = "Connected Gmail (${msgs.size} recent messages)."
                    )
                }
                GoogleWorkspaceService.DRIVE -> {
                    val files = apiClient.listDriveFiles(token)
                    _uiState.value = _uiState.value.copy(
                        driveFiles = files,
                        statusMessage = "Connected Google Drive (${files.size} files)."
                    )
                }
                GoogleWorkspaceService.CONTACTS -> {
                    val list = apiClient.listContacts(token)
                    _uiState.value = _uiState.value.copy(
                        contacts = list,
                        statusMessage = "Connected Google Contacts (${list.size} contacts)."
                    )
                }
                GoogleWorkspaceService.TASKS -> {
                    val list = apiClient.listTasks(token)
                    _uiState.value = _uiState.value.copy(
                        tasks = list,
                        statusMessage = "Connected Google Tasks (${list.size} tasks)."
                    )
                }
                GoogleWorkspaceService.SHEETS -> {
                    _uiState.value = _uiState.value.copy(
                        statusMessage = "Connected Google Sheets. Ready to sync your donation ledger."
                    )
                }
                GoogleWorkspaceService.DOCS -> {
                    _uiState.value = _uiState.value.copy(
                        statusMessage = "Connected Google Docs. Ready to generate impact reports."
                    )
                }
            }
        }
    }

    fun revokeService(service: GoogleWorkspaceService) {
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(busyService = service, errorMessage = null)
            val result = authManager.revokeServiceAccess(service)
            _uiState.value = _uiState.value.copy(
                busyService = null,
                connectedServices = authManager.getConnectedServices(),
                calendarEvents = if (service == GoogleWorkspaceService.CALENDAR_MEET) emptyList() else _uiState.value.calendarEvents,
                gmailMessages = if (service == GoogleWorkspaceService.GMAIL) emptyList() else _uiState.value.gmailMessages,
                driveFiles = if (service == GoogleWorkspaceService.DRIVE) emptyList() else _uiState.value.driveFiles,
                contacts = if (service == GoogleWorkspaceService.CONTACTS) emptyList() else _uiState.value.contacts,
                tasks = if (service == GoogleWorkspaceService.TASKS) emptyList() else _uiState.value.tasks,
                statusMessage = if (result.isSuccess) "Disconnected and revoked ${service.title} token." else null,
                errorMessage = result.exceptionOrNull()?.localizedMessage
            )
        }
    }

    fun buildManagePermissionsIntent(): Intent = authManager.buildManageGooglePermissionsIntent()

    // --- CALENDAR & MEET ACTIONS ---

    fun loadCalendarEvents() = runWithServiceAuth(GoogleWorkspaceService.CALENDAR_MEET) { token ->
        val events = apiClient.listUpcomingCalendarEvents(token)
        _uiState.value = _uiState.value.copy(
            calendarEvents = events,
            statusMessage = "Loaded ${events.size} upcoming Calendar events."
        )
    }

    fun createCalendarEventWithMeet(
        summary: String,
        description: String,
        location: String,
        startMillis: Long,
        includeMeet: Boolean
    ) = runWithServiceAuth(GoogleWorkspaceService.CALENDAR_MEET) { token ->
        val created = apiClient.createCalendarEvent(
            accessToken = token,
            summary = summary,
            description = description,
            location = location,
            startMillis = startMillis,
            includeGoogleMeet = includeMeet
        )
        val refreshed = apiClient.listUpcomingCalendarEvents(token)
        val meetSuffix = if (created.meetLink.isNotBlank()) " with Google Meet link!" else "."
        _uiState.value = _uiState.value.copy(
            calendarEvents = refreshed,
            statusMessage = "Added '${created.summary}' to Google Calendar$meetSuffix"
        )
    }

    fun deleteCalendarEvent(eventId: String) = runWithServiceAuth(GoogleWorkspaceService.CALENDAR_MEET) { token ->
        apiClient.deleteCalendarEvent(token, eventId)
        val refreshed = apiClient.listUpcomingCalendarEvents(token)
        _uiState.value = _uiState.value.copy(
            calendarEvents = refreshed,
            statusMessage = "Removed event from Google Calendar."
        )
    }

    // --- GMAIL ACTIONS ---

    fun searchGmail(query: String = "") = runWithServiceAuth(GoogleWorkspaceService.GMAIL) { token ->
        val msgs = apiClient.searchGmailMessages(token, query)
        _uiState.value = _uiState.value.copy(
            gmailMessages = msgs,
            statusMessage = "Found ${msgs.size} Gmail message(s)."
        )
    }

    fun sendEmail(toEmail: String, subject: String, body: String) =
        runWithServiceAuth(GoogleWorkspaceService.GMAIL) { token ->
            apiClient.sendGmailMessage(token, toEmail, subject, body)
            _uiState.value = _uiState.value.copy(
                statusMessage = "Email sent via Gmail to $toEmail."
            )
        }

    // --- DRIVE & PHOTOS ACTIONS ---

    fun loadDriveFiles(query: String = "") = runWithServiceAuth(GoogleWorkspaceService.DRIVE) { token ->
        val files = apiClient.listDriveFiles(token, query)
        _uiState.value = _uiState.value.copy(
            driveFiles = files,
            statusMessage = "Loaded ${files.size} file(s) from Google Drive."
        )
    }

    fun uploadTextFileToDrive(fileName: String, content: String) =
        runWithServiceAuth(GoogleWorkspaceService.DRIVE) { token ->
            val uploaded = apiClient.uploadBinaryToDrive(
                accessToken = token,
                fileName = fileName,
                mimeType = "text/plain",
                bytes = content.toByteArray(Charsets.UTF_8)
            )
            val refreshed = apiClient.listDriveFiles(token)
            _uiState.value = _uiState.value.copy(
                driveFiles = refreshed,
                statusMessage = "Uploaded '${uploaded.name}' to Google Drive."
            )
        }

    fun uploadPhotoUriToDrive(context: Context, photoUri: Uri, labelPrefix: String = "NGO_Photo") =
        runWithServiceAuth(GoogleWorkspaceService.DRIVE) { token ->
            val bytes = withContext(Dispatchers.IO) {
                context.contentResolver.openInputStream(photoUri)?.use { it.readBytes() }
            } ?: throw IllegalStateException("Could not read selected photo.")
            val mime = context.contentResolver.getType(photoUri) ?: "image/jpeg"
            val ext = if (mime.contains("png")) "png" else "jpg"
            val fileName = "${labelPrefix}_${System.currentTimeMillis()}.$ext"
            val uploaded = apiClient.uploadBinaryToDrive(token, fileName, mime, bytes)
            val refreshed = apiClient.listDriveFiles(token)
            _uiState.value = _uiState.value.copy(
                driveFiles = refreshed,
                statusMessage = "Uploaded photo '${uploaded.name}' from Photos to Google Drive."
            )
        }

    fun downloadDriveFilePreview(file: DriveFileItem) =
        runWithServiceAuth(GoogleWorkspaceService.DRIVE) { token ->
            val text = apiClient.downloadDriveTextFile(token, file.id)
            _uiState.value = _uiState.value.copy(
                downloadedFilePreview = file.name to text.take(2000)
            )
        }

    fun deleteDriveFile(fileId: String) = runWithServiceAuth(GoogleWorkspaceService.DRIVE) { token ->
        apiClient.deleteDriveFile(token, fileId)
        val refreshed = apiClient.listDriveFiles(token)
        _uiState.value = _uiState.value.copy(
            driveFiles = refreshed,
            statusMessage = "Deleted file from Google Drive."
        )
    }

    // --- CONTACTS ACTIONS ---

    fun loadContacts() = runWithServiceAuth(GoogleWorkspaceService.CONTACTS) { token ->
        val list = apiClient.listContacts(token)
        _uiState.value = _uiState.value.copy(
            contacts = list,
            statusMessage = "Loaded ${list.size} Google Contact(s)."
        )
    }

    fun saveNgoToGoogleContacts(ngo: NgoOrganization) =
        runWithServiceAuth(GoogleWorkspaceService.CONTACTS) { token ->
            apiClient.createContact(
                accessToken = token,
                displayName = ngo.name,
                phone = ngo.phone.ifBlank { "+91-1800-000-000" },
                organization = "${ngo.primaryCause} NGO • ${ngo.city}, ${ngo.state}"
            )
            val refreshed = apiClient.listContacts(token)
            _uiState.value = _uiState.value.copy(
                contacts = refreshed,
                statusMessage = "Saved '${ngo.name}' to Google Contacts."
            )
        }

    fun createContact(name: String, phone: String, email: String) =
        runWithServiceAuth(GoogleWorkspaceService.CONTACTS) { token ->
            apiClient.createContact(token, name, phone, email)
            val refreshed = apiClient.listContacts(token)
            _uiState.value = _uiState.value.copy(
                contacts = refreshed,
                statusMessage = "Saved '$name' to Google Contacts."
            )
        }

    // --- TASKS ACTIONS ---

    fun loadTasks() = runWithServiceAuth(GoogleWorkspaceService.TASKS) { token ->
        val list = apiClient.listTasks(token)
        _uiState.value = _uiState.value.copy(
            tasks = list,
            statusMessage = "Loaded ${list.size} Google Task(s)."
        )
    }

    fun createTask(title: String, notes: String = "") =
        runWithServiceAuth(GoogleWorkspaceService.TASKS) { token ->
            apiClient.createTask(token, title, notes)
            val refreshed = apiClient.listTasks(token)
            _uiState.value = _uiState.value.copy(
                tasks = refreshed,
                statusMessage = "Added '$title' to Google Tasks."
            )
        }

    fun toggleTaskCompleted(task: GoogleTaskItem) =
        runWithServiceAuth(GoogleWorkspaceService.TASKS) { token ->
            apiClient.setTaskCompleted(token, task.id, !task.completed)
            val refreshed = apiClient.listTasks(token)
            _uiState.value = _uiState.value.copy(
                tasks = refreshed,
                statusMessage = if (!task.completed) "Marked task done in Google Tasks." else "Re-opened task."
            )
        }

    // --- SHEETS ACTIONS ---

    fun exportDonationsToGoogleSheets(donations: List<DonationRecord>) =
        runWithServiceAuth(GoogleWorkspaceService.SHEETS) { token ->
            val header = listOf("Receipt No.", "NGO Name", "City", "Amount", "Frequency", "80G Eligible")
            val dataRows = donations.map { d ->
                listOf(
                    d.receiptNumber,
                    d.ngoName,
                    d.ngoCity,
                    "${d.currency} ${d.amountInr}",
                    d.frequency,
                    if (d.tax80GEligible) "Yes" else "No"
                )
            }
            val rows = listOf(header) + dataRows
            val existingSheet = _uiState.value.lastSheet
            val updatedSheet = if (existingSheet != null && existingSheet.spreadsheetId.isNotBlank()) {
                apiClient.appendRowsToSheet(token, existingSheet.spreadsheetId, dataRows.ifEmpty { listOf(listOf("No donations yet")) })
                val allRows = apiClient.readSheetValues(token, existingSheet.spreadsheetId)
                existingSheet.copy(rows = allRows)
            } else {
                apiClient.createDonationLedgerSheet(
                    accessToken = token,
                    title = "NGO Connect India - 80G Donation Ledger",
                    rows = rows
                )
            }
            _uiState.value = _uiState.value.copy(
                lastSheet = updatedSheet,
                statusMessage = "Synced ${donations.size} donation(s) to Google Sheets!"
            )
        }

    fun readLatestSheet() = runWithServiceAuth(GoogleWorkspaceService.SHEETS) { token ->
        val sheet = _uiState.value.lastSheet ?: return@runWithServiceAuth
        val rows = apiClient.readSheetValues(token, sheet.spreadsheetId)
        _uiState.value = _uiState.value.copy(
            lastSheet = sheet.copy(rows = rows),
            statusMessage = "Refreshed ${rows.size} row(s) from Google Sheets."
        )
    }

    // --- DOCS ACTIONS ---

    fun createImpactReportGoogleDoc(
        donorName: String,
        donations: List<DonationRecord>
    ) = runWithServiceAuth(GoogleWorkspaceService.DOCS) { token ->
        val totalInr = donations.filter { it.donationType == "money" }.sumOf { it.amountInr }
        val body = buildString {
            appendLine("NGO Connect India — Verified Donor Impact & 80G Summary")
            appendLine("Donor: $donorName")
            appendLine("Total Donations Recorded: ${donations.size}")
            appendLine("Total Amount Given: INR $totalInr")
            appendLine()
            appendLine("Donation Receipts:")
            if (donations.isEmpty()) {
                appendLine("- No donations recorded yet. Make your first gift in NGO Connect India!")
            } else {
                donations.forEach { d ->
                    appendLine("- ${d.receiptNumber} | ${d.ngoName} (${d.ngoCity}) | ${d.currency} ${d.amountInr} | 80G: ${if (d.tax80GEligible) "Yes" else "No"}")
                }
            }
        }
        val doc = apiClient.createImpactDocument(
            accessToken = token,
            title = "NGO Connect India - Impact & 80G Report",
            bodyText = body
        )
        _uiState.value = _uiState.value.copy(
            lastDoc = doc,
            statusMessage = "Created '${doc.title}' in Google Docs!"
        )
    }
}
