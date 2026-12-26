package com.example.ui.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.ai.AiToolMode
import com.example.ai.NgoGeminiAssistant
import com.example.ai.StructuredTriageResult
import com.example.data.model.AuditLogRecord
import com.example.data.model.CommunityMessageRecord
import com.example.data.model.EmergencyIncidentRecord
import com.example.data.model.EmergencyVolunteerReg
import com.example.data.model.FacilityActivityRecord
import com.example.data.model.KitchenScheduleRecord
import com.example.data.model.PaymentGatewaySecurityStatus
import com.example.data.model.PlatformRole
import com.example.data.model.PublicHelpRequestRecord
import com.example.data.model.SocialProgramRecord
import com.example.data.model.VolunteerProfileRecord
import com.example.data.repository.SuperAppRepository
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

sealed interface AiUiState {
    data object Idle : AiUiState
    data object Loading : AiUiState
    data class Streaming(val text: String) : AiUiState
    data class Success(val text: String, val structured: StructuredTriageResult? = null) : AiUiState
    data class Error(val message: String) : AiUiState
}

/**
 * ViewModel powering all NGO Super-App modules:
 * Volunteer Management, NGO Facilities & Kitchen, Emergency Response Centre,
 * Confidential Public Help Requests, Social Service Modules, Community Chat & Polls,
 * Firebase AI Logic (Gemini 3.8 Flash), and 13-Role Admin Controls + Audit Logs.
 */
class SuperAppViewModel(
    private val repository: SuperAppRepository,
    private val aiAssistant: NgoGeminiAssistant = NgoGeminiAssistant(),
    val currentUserId: String,
    val currentUserEmail: String,
    val currentUserName: String
) : ViewModel() {

    val isSuperAdmin: Boolean =
        currentUserEmail.equals("chethan.r.kulkarni@gmail.com", ignoreCase = true)

    val effectiveRole: PlatformRole =
        if (isSuperAdmin) PlatformRole.SUPER_ADMIN else PlatformRole.VOLUNTEER

    val paymentGatewayStatus = PaymentGatewaySecurityStatus()

    // Live Firestore StateFlows (two-tier CancellationException safe)
    val myVolunteerProfile: StateFlow<VolunteerProfileRecord?> =
        safeFlow(repository.observeMyVolunteerProfile(currentUserId), null)
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), null)

    val volunteerLeaderboard: StateFlow<List<VolunteerProfileRecord>> =
        safeFlow(repository.observeVolunteerLeaderboard(), emptyList())
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val facilityActivities: StateFlow<List<FacilityActivityRecord>> =
        safeFlow(repository.observeFacilityActivities(), emptyList())
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val emergencies: StateFlow<List<EmergencyIncidentRecord>> =
        safeFlow(repository.observeEmergencies(), emptyList())
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val myEmergencyVolunteerReg: StateFlow<EmergencyVolunteerReg?> =
        safeFlow(repository.observeMyEmergencyVolunteerReg(currentUserId), null)
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), null)

    val adminEmergencyVolunteers: StateFlow<List<EmergencyVolunteerReg>> =
        (if (isSuperAdmin) safeFlow(repository.observeAllEmergencyVolunteersForAdmin(), emptyList()) else flowOf(emptyList()))
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val myHelpRequests: StateFlow<List<PublicHelpRequestRecord>> =
        safeFlow(repository.observeMyHelpRequests(currentUserId), emptyList())
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val adminAllHelpRequests: StateFlow<List<PublicHelpRequestRecord>> =
        (if (isSuperAdmin) safeFlow(repository.observeAllHelpRequestsForAdmin(), emptyList()) else flowOf(emptyList()))
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val kitchenSchedules: StateFlow<List<KitchenScheduleRecord>> =
        safeFlow(repository.observeKitchenSchedules(), emptyList())
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val publicSocialPrograms: StateFlow<List<SocialProgramRecord>> =
        safeFlow(repository.observePublicSocialPrograms(), emptyList())
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val myRestrictedPrograms: StateFlow<List<SocialProgramRecord>> =
        safeFlow(repository.observeMyRestrictedPrograms(currentUserId), emptyList())
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val communityMessages: StateFlow<List<CommunityMessageRecord>> =
        safeFlow(repository.observeCommunityMessages(), emptyList())
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val adminAuditLogs: StateFlow<List<AuditLogRecord>> =
        (if (isSuperAdmin) safeFlow(repository.observeAuditLogsForAdmin(), emptyList()) else flowOf(emptyList()))
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    private val _aiState = MutableStateFlow<AiUiState>(AiUiState.Idle)
    val aiState: StateFlow<AiUiState> = _aiState.asStateFlow()

    private val _statusBanner = MutableStateFlow<String?>(null)
    val statusBanner: StateFlow<String?> = _statusBanner.asStateFlow()

    private val _isBusy = MutableStateFlow(false)
    val isBusy: StateFlow<Boolean> = _isBusy.asStateFlow()

    fun clearStatusBanner() { _statusBanner.value = null }

    // --- VOLUNTEER MANAGEMENT ACTIONS ---

    fun saveVolunteerProfile(
        fullName: String,
        city: String,
        skills: List<String>,
        experienceYears: Long,
        availabilityDays: List<String>,
        emergencyAvailable: Boolean
    ) {
        viewModelScope.launch {
            _isBusy.value = true
            val res = repository.upsertVolunteerProfile(
                fullName, city, skills, experienceYears, availabilityDays, emergencyAvailable
            )
            _isBusy.value = false
            _statusBanner.value = res.fold(
                onSuccess = { "Volunteer profile & Digital QR ID updated!" },
                onFailure = { it.localizedMessage ?: "Could not save volunteer profile." }
            )
        }
    }

    fun checkInVolunteer(taskTitle: String) {
        viewModelScope.launch {
            val res = repository.checkInOrOutVolunteer(taskTitle = taskTitle, checkOutHoursToAdd = 0L)
            _statusBanner.value = res.fold(
                onSuccess = { "Checked in via QR for '$taskTitle'." },
                onFailure = { it.localizedMessage ?: "Check-in failed." }
            )
        }
    }

    fun checkOutVolunteer(hoursToAdd: Long) {
        viewModelScope.launch {
            val res = repository.checkInOrOutVolunteer(taskTitle = "", checkOutHoursToAdd = hoursToAdd)
            _statusBanner.value = res.fold(
                onSuccess = { "Checked out! Added $hoursToAdd verified service hour(s)." },
                onFailure = { it.localizedMessage ?: "Check-out failed." }
            )
        }
    }

    // --- NGO FACILITIES & KITCHEN ACTIONS ---

    fun createFacilityActivity(
        category: String,
        title: String,
        description: String,
        scheduleDateTime: String,
        volunteersRequired: Long,
        orgName: String,
        photoAttachedName: String
    ) {
        viewModelScope.launch {
            _isBusy.value = true
            val res = repository.createFacilityActivity(
                category, title, description, scheduleDateTime, volunteersRequired, orgName, photoAttachedName
            )
            _isBusy.value = false
            _statusBanner.value = res.fold(
                onSuccess = { "Facility activity '$title' scheduled!" },
                onFailure = { it.localizedMessage ?: "Could not create activity." }
            )
        }
    }

    fun joinFacilityActivity(facilityId: String) {
        viewModelScope.launch {
            val res = repository.joinFacilityActivity(facilityId)
            _statusBanner.value = res.fold(
                onSuccess = { "Registered as a volunteer for this facility activity!" },
                onFailure = { it.localizedMessage ?: "Could not join activity." }
            )
        }
    }

    fun updateFacilityStatus(facilityId: String, status: String, approve: Boolean, note: String) {
        viewModelScope.launch {
            val res = repository.updateFacilityStatus(facilityId, status, approve, note)
            if (res.isSuccess && isSuperAdmin) {
                repository.appendAuditLog(
                    currentUserEmail, effectiveRole.key, "UPDATE_FACILITY",
                    "facilities", facilityId, "Status=$status, Approved=$approve"
                )
            }
            _statusBanner.value = res.fold(
                onSuccess = { "Facility status updated to ${status.uppercase()}." },
                onFailure = { it.localizedMessage ?: "Update failed." }
            )
        }
    }

    fun createKitchenSchedule(
        mealType: String,
        scheduleDate: String,
        menuSummary: String,
        plannedServings: Long,
        groceryNotes: String,
        expiryAlert: String,
        expenseInr: Long
    ) {
        viewModelScope.launch {
            _isBusy.value = true
            val res = repository.createKitchenSchedule(
                mealType, scheduleDate, menuSummary, plannedServings, groceryNotes, expiryAlert, expenseInr
            )
            _isBusy.value = false
            _statusBanner.value = res.fold(
                onSuccess = { "Community kitchen $mealType schedule published with QR meal tokens!" },
                onFailure = { it.localizedMessage ?: "Could not create kitchen schedule." }
            )
        }
    }

    fun joinKitchenCook(scheduleId: String) {
        viewModelScope.launch {
            val res = repository.joinKitchenCookShift(scheduleId)
            _statusBanner.value = res.fold(
                onSuccess = { "Registered as a volunteer cook for this meal shift!" },
                onFailure = { it.localizedMessage ?: "Could not register for shift." }
            )
        }
    }

    fun logKitchenMealReport(scheduleId: String, peopleServed: Long, wastageKg: Double) {
        viewModelScope.launch {
            val res = repository.updateKitchenMealReport(scheduleId, peopleServed, wastageKg)
            _statusBanner.value = res.fold(
                onSuccess = { "Logged $peopleServed people served (${wastageKg}kg wastage)." },
                onFailure = { it.localizedMessage ?: "Could not log meal report." }
            )
        }
    }

    // --- EMERGENCY RESPONSE ACTIONS ---

    fun reportEmergencyIncident(
        category: String,
        title: String,
        description: String,
        city: String,
        address: String,
        locationConsentGranted: Boolean,
        latitude: Double,
        longitude: Double,
        severity: String,
        sosTriggered: Boolean,
        hazardousRescueRequired: Boolean,
        reliefRequirements: String,
        shelterLocation: String,
        vehicleNeeded: Boolean,
        photoRefName: String
    ) {
        viewModelScope.launch {
            _isBusy.value = true
            val res = repository.createEmergencyIncident(
                reporterName = currentUserName,
                category = category,
                title = title,
                description = description,
                city = city,
                address = address,
                locationConsentGranted = locationConsentGranted,
                latitude = latitude,
                longitude = longitude,
                severity = severity,
                sosTriggered = sosTriggered,
                hazardousRescueRequired = hazardousRescueRequired,
                reliefRequirements = reliefRequirements,
                shelterLocation = shelterLocation,
                vehicleNeeded = vehicleNeeded,
                photoRefName = photoRefName
            )
            _isBusy.value = false
            _statusBanner.value = res.fold(
                onSuccess = {
                    if (sosTriggered) "SOS alert logged! Please also dial 112 / 108 for immediate official emergency dispatch."
                    else "Emergency request logged to the Operations Dashboard."
                },
                onFailure = { it.localizedMessage ?: "Could not log emergency request." }
            )
        }
    }

    fun registerEmergencyVolunteer(
        fullName: String,
        city: String,
        phone: String,
        skills: List<String>,
        certInfo: String,
        available: Boolean
    ) {
        viewModelScope.launch {
            _isBusy.value = true
            val res = repository.registerEmergencyVolunteer(fullName, city, phone, skills, certInfo, available)
            _isBusy.value = false
            _statusBanner.value = res.fold(
                onSuccess = { "Emergency volunteer registration submitted! Hazardous rescue requires Admin credential verification." },
                onFailure = { it.localizedMessage ?: "Could not submit registration." }
            )
        }
    }

    // --- CONFIDENTIAL PUBLIC HELP REQUESTS ---

    fun submitPublicHelpRequest(
        requesterName: String,
        contactPhone: String,
        category: String,
        city: String,
        description: String,
        confidentialNotes: String,
        urgency: String
    ) {
        viewModelScope.launch {
            _isBusy.value = true
            val res = repository.submitPublicHelpRequest(
                requesterName, contactPhone, category, city, description, confidentialNotes, urgency
            )
            _isBusy.value = false
            _statusBanner.value = res.fold(
                onSuccess = { "Confidential help request submitted! Track all 6 stages here." },
                onFailure = { it.localizedMessage ?: "Could not submit help request." }
            )
        }
    }

    // --- SOCIAL MODULES (HEALTHCARE, EDUCATION, ENVIRONMENT, EVENTS, TRANSPORT, ANIMAL WELFARE) ---

    fun createSocialProgram(
        moduleType: String,
        subCategory: String,
        title: String,
        details: String,
        city: String,
        locationAddress: String,
        scheduleText: String,
        capacity: Long,
        restrictedPrivacy: Boolean,
        guardianConsentVerified: Boolean,
        expenseInr: Long
    ) {
        viewModelScope.launch {
            _isBusy.value = true
            val res = repository.createSocialProgram(
                moduleType, subCategory, title, details, city, locationAddress,
                scheduleText, capacity, restrictedPrivacy, guardianConsentVerified, expenseInr
            )
            _isBusy.value = false
            _statusBanner.value = res.fold(
                onSuccess = { "Published '$title' to ${moduleType.replace("_", " ").uppercase()}!" },
                onFailure = { it.localizedMessage ?: "Could not publish entry." }
            )
        }
    }

    fun joinSocialProgram(programId: String) {
        viewModelScope.launch {
            val res = repository.registerForSocialProgram(programId)
            _statusBanner.value = res.fold(
                onSuccess = { "Registered successfully!" },
                onFailure = { it.localizedMessage ?: "Could not register." }
            )
        }
    }

    // --- COMMUNITY CHAT & POLLS ---

    fun postCommunityMessage(
        channel: String,
        text: String,
        languageCode: String,
        pollOptionA: String = "",
        pollOptionB: String = ""
    ) {
        viewModelScope.launch {
            val res = repository.postCommunityMessage(
                senderName = currentUserName,
                channel = channel,
                messageText = text,
                languageCode = languageCode,
                pollOptionA = pollOptionA,
                pollOptionB = pollOptionB
            )
            _statusBanner.value = res.fold(
                onSuccess = { "Message posted to community!" },
                onFailure = { it.localizedMessage ?: "Could not post message." }
            )
        }
    }

    fun voteOnPoll(messageId: String, voteA: Boolean) {
        viewModelScope.launch {
            val res = repository.voteOnPoll(messageId, voteA)
            _statusBanner.value = res.fold(
                onSuccess = { "Vote recorded!" },
                onFailure = { it.localizedMessage ?: "Could not submit vote." }
            )
        }
    }

    // --- ADMIN ACTIONS + IMMUTABLE AUDIT LOGS ---

    fun adminAdvanceHelpRequest(requestId: String, nextStatus: String, note: String, volunteerName: String) {
        viewModelScope.launch {
            val res = repository.adminAdvanceHelpRequest(requestId, nextStatus, note, volunteerName)
            if (res.isSuccess && isSuperAdmin) {
                repository.appendAuditLog(
                    currentUserEmail, effectiveRole.key, "ADVANCE_HELP_REQUEST",
                    "serviceRequests", requestId, "Moved to $nextStatus (Volunteer: $volunteerName)"
                )
            }
            _statusBanner.value = res.fold(
                onSuccess = { "Help request advanced to ${nextStatus.replace("_", " ").uppercase()}." },
                onFailure = { it.localizedMessage ?: "Admin update failed." }
            )
        }
    }

    fun adminUpdateEmergencyStatus(emergencyId: String, status: String, shelter: String) {
        viewModelScope.launch {
            val res = repository.updateEmergencyStatus(emergencyId, status, shelter)
            if (res.isSuccess && isSuperAdmin) {
                repository.appendAuditLog(
                    currentUserEmail, effectiveRole.key, "UPDATE_EMERGENCY",
                    "emergencies", emergencyId, "Status=$status, Shelter=$shelter"
                )
            }
            _statusBanner.value = res.fold(
                onSuccess = { "Emergency updated to ${status.uppercase()}." },
                onFailure = { it.localizedMessage ?: "Update failed." }
            )
        }
    }

    fun adminCertifyEmergencyVolunteer(targetUid: String, status: String) {
        viewModelScope.launch {
            val res = repository.adminVerifyEmergencyVolunteer(targetUid, status)
            if (res.isSuccess && status == "verified_rescue") {
                repository.adminVerifyVolunteerRescue(targetUid, true)
            }
            if (res.isSuccess && isSuperAdmin) {
                repository.appendAuditLog(
                    currentUserEmail, effectiveRole.key, "VERIFY_EMERGENCY_VOLUNTEER",
                    "emergencyDeployments", targetUid, "Set verification=$status"
                )
            }
            _statusBanner.value = res.fold(
                onSuccess = { "Volunteer certification set to $status." },
                onFailure = { it.localizedMessage ?: "Certification failed." }
            )
        }
    }

    // --- FIREBASE AI LOGIC (GEMINI 3.8 FLASH) ---

    fun runGeminiStreaming(mode: AiToolMode, userInput: String, appContextSummary: String = "") {
        if (userInput.isBlank()) {
            _aiState.value = AiUiState.Error("Please enter your question or details first.")
            return
        }
        viewModelScope.launch {
            _aiState.value = AiUiState.Loading
            try {
                var finalResult = ""
                aiAssistant.streamAssistantResponse(mode, userInput, appContextSummary).collect { partial ->
                    finalResult = partial
                    _aiState.value = AiUiState.Streaming(partial)
                }
                _aiState.value = AiUiState.Success(finalResult)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e("SuperAppAI", "Gemini streaming error", e)
                _aiState.value = AiUiState.Error(
                    e.localizedMessage ?: "Gemini AI could not respond right now. Please check your connection."
                )
            }
        }
    }

    fun runGeminiStructured(mode: AiToolMode, userInput: String, appContextSummary: String = "") {
        if (userInput.isBlank()) {
            _aiState.value = AiUiState.Error("Please enter details to analyze.")
            return
        }
        viewModelScope.launch {
            _aiState.value = AiUiState.Loading
            val res = aiAssistant.runStructuredAnalysis(mode, userInput, appContextSummary)
            res.onSuccess { structured ->
                val formatted = buildString {
                    appendLine(structured.summary)
                    appendLine()
                    appendLine("Recommended Coordinator Steps:")
                    structured.recommendedActions.forEachIndexed { i, step ->
                        appendLine("${i + 1}. $step")
                    }
                    appendLine()
                    appendLine("Safety & Governance Note: ${structured.safetyWarning}")
                }
                _aiState.value = AiUiState.Success(formatted, structured)
            }.onFailure { err ->
                _aiState.value = AiUiState.Error(
                    err.localizedMessage ?: "Structured AI analysis failed."
                )
            }
        }
    }

    fun resetAiState() {
        _aiState.value = AiUiState.Idle
    }

    private fun <T> safeFlow(upstream: Flow<T>, fallback: T): Flow<T> =
        upstream.catch { error ->
            val fsErr = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (fsErr == null && error is CancellationException) throw error
            Log.w("SuperAppViewModel", "Firestore stream error", fsErr ?: error)
            emit(fallback)
        }
}
