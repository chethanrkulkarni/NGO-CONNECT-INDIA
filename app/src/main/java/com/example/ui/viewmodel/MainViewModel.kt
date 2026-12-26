package com.example.ui.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.local.CachedReceiptEntity
import com.example.data.local.LocalAppPreferences
import com.example.data.local.PreferencesManager
import com.example.data.local.SavedNgoEntity
import com.example.data.model.AppLanguage
import com.example.data.model.Campaign
import com.example.data.model.DonationCartItem
import com.example.data.model.DonationInitiationRequest
import com.example.data.model.DonationRecord
import com.example.data.model.GrievanceReport
import com.example.data.model.NgoOrganization
import com.example.data.model.PendingDonationDraft
import com.example.data.model.TextSizeOption
import com.example.data.model.UiState
import com.example.data.model.UserProfile
import com.example.data.model.VolunteerApplication
import com.example.data.model.VolunteerOpportunity
import com.example.data.repository.NgoConnectRepository
import com.example.data.seed.SampleNgoData
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

enum class NgoSortOption(val label: String) {
    HIGHEST_RATED("Highest Rated"),
    MOST_HELPED("Most People Helped"),
    NEAREST("Nearest to Me"),
    NEWEST("Newest First")
}

class MainViewModel(
    private val repository: NgoConnectRepository,
    private val preferencesManager: PreferencesManager,
    val currentUserId: String,
    val currentUserEmail: String,
    val currentUserName: String
) : ViewModel() {

    val isVerifiedAdmin: Boolean =
        currentUserEmail.equals("chethan.r.kulkarni@gmail.com", ignoreCase = true)

    // Local preferences (language, text size, dark mode, offline mode)
    val localPreferences: StateFlow<LocalAppPreferences> = preferencesManager.preferencesFlow
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
            initialValue = LocalAppPreferences()
        )

    // User profile from Firestore
    val userProfileState: StateFlow<UiState<UserProfile?>> =
        safeStateFlow(repository.observeUserProfile(currentUserId), null)

    init {
        viewModelScope.launch {
            runCatching {
                repository.verifiedNgoRepository.seedLocalVerifiedNgosIfEmpty(SampleNgoData.ngos)
            }
        }
    }

    // Combined Room-cached verified NGOs + live cloud approved NGOs (seeded with bundled directory)
    val allNgos: StateFlow<List<NgoOrganization>> =
        combine(
            repository.verifiedNgoRepository.observeCachedVerifiedNgos(),
            safeFlow(repository.observeApprovedCloudNgos(), emptyList())
        ) { roomNgos, cloudNgos ->
            val byId = LinkedHashMap<String, NgoOrganization>()
            SampleNgoData.ngos.forEach { byId[it.id] = it }
            roomNgos.forEach { byId[it.id] = it }
            cloudNgos.forEach { byId[it.id] = it }
            byId.values.toList()
        }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
                initialValue = SampleNgoData.ngos
            )

    // My owned NGOs (for NGO Dashboard)
    val myOwnedNgos: StateFlow<List<NgoOrganization>> =
        safeFlow(repository.observeMyOwnedNgos(currentUserId), emptyList())
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
                initialValue = emptyList()
            )

    // Admin pending NGOs & open reports (ONLY subscribed when verified admin!)
    val adminPendingNgos: StateFlow<List<NgoOrganization>> =
        (if (isVerifiedAdmin) safeFlow(repository.observePendingNgosForAdmin(), emptyList()) else flowOf(emptyList()))
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
                initialValue = emptyList()
            )

    val adminOpenReports: StateFlow<List<GrievanceReport>> =
        (if (isVerifiedAdmin) safeFlow(repository.observeOpenReportsForAdmin(), emptyList()) else flowOf(emptyList()))
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
                initialValue = emptyList()
            )

    // Saved NGOs (Room offline + Firestore sync)
    val offlineSavedNgos: StateFlow<List<SavedNgoEntity>> =
        repository.observeOfflineSavedNgos()
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
                initialValue = emptyList()
            )

    val cloudSavedNgoIds: StateFlow<Set<String>> =
        safeFlow(repository.observeSavedNgos(currentUserId), emptyList())
            .map { list -> list.map { it.ngoId }.toSet() }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
                initialValue = emptySet()
            )

    val savedNgoIds: StateFlow<Set<String>> = combine(
        offlineSavedNgos,
        cloudSavedNgoIds
    ) { localList, cloudSet ->
        cloudSet + localList.map { it.ngoId }.toSet()
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
        initialValue = emptySet()
    )

    // Donations & offline cached receipts
    val cloudDonations: StateFlow<List<DonationRecord>> =
        safeFlow(repository.observeUserDonations(currentUserId), emptyList())
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
                initialValue = emptyList()
            )

    val offlineReceipts: StateFlow<List<CachedReceiptEntity>> =
        repository.observeOfflineReceipts()
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
                initialValue = emptyList()
            )

    // Campaigns (bundled + cloud)
    val campaigns: StateFlow<List<Campaign>> =
        safeFlow(repository.observeCloudCampaigns(), emptyList())
            .map { cloud ->
                val byId = LinkedHashMap<String, Campaign>()
                SampleNgoData.campaigns.forEach { byId[it.id] = it }
                cloud.forEach { byId[it.id] = it }
                byId.values.sortedByDescending { it.disasterMode || it.urgent }
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
                initialValue = SampleNgoData.campaigns
            )

    // Volunteer opportunities & my applications
    val volunteerOpportunities: StateFlow<List<VolunteerOpportunity>> =
        safeFlow(repository.observeCloudVolunteerOpportunities(), emptyList())
            .map { cloud ->
                val byId = LinkedHashMap<String, VolunteerOpportunity>()
                SampleNgoData.volunteerOpportunities.forEach { byId[it.id] = it }
                cloud.forEach { byId[it.id] = it }
                byId.values.toList()
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
                initialValue = SampleNgoData.volunteerOpportunities
            )

    val myVolunteerApplications: StateFlow<List<VolunteerApplication>> =
        safeFlow(repository.observeMyVolunteerApplications(currentUserId), emptyList())
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
                initialValue = emptyList()
            )

    val myReports: StateFlow<List<GrievanceReport>> =
        safeFlow(repository.observeMyReports(currentUserId), emptyList())
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
                initialValue = emptyList()
            )

    // Explore Directory Filter States
    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private val _selectedCause = MutableStateFlow("All")
    val selectedCause: StateFlow<String> = _selectedCause.asStateFlow()

    private val _selectedState = MutableStateFlow("All States")
    val selectedState: StateFlow<String> = _selectedState.asStateFlow()

    private val _sortOption = MutableStateFlow(NgoSortOption.HIGHEST_RATED)
    val sortOption: StateFlow<NgoSortOption> = _sortOption.asStateFlow()

    private val _userLocation = MutableStateFlow<Pair<Double, Double>?>(null)
    val userLocation: StateFlow<Pair<Double, Double>?> = _userLocation.asStateFlow()

    // Donation Flow & Cart State
    private val _donationCart = MutableStateFlow<List<DonationCartItem>>(emptyList())
    val donationCart: StateFlow<List<DonationCartItem>> = _donationCart.asStateFlow()

    private val _pendingDraft = MutableStateFlow(PendingDonationDraft())
    val pendingDraft: StateFlow<PendingDonationDraft> = _pendingDraft.asStateFlow()

    private val _latestReceipt = MutableStateFlow<DonationRecord?>(null)
    val latestReceipt: StateFlow<DonationRecord?> = _latestReceipt.asStateFlow()

    // Feedback snackbar / status message
    private val _statusMessage = MutableStateFlow<String?>(null)
    val statusMessage: StateFlow<String?> = _statusMessage.asStateFlow()

    private val _isBusy = MutableStateFlow(false)
    val isBusy: StateFlow<Boolean> = _isBusy.asStateFlow()

    // Ensure user profile exists on session start
    fun initializeProfileIfNeeded(selectedRole: String) {
        viewModelScope.launch {
            val prefs = localPreferences.value
            repository.ensureUserProfileExists(
                name = currentUserName,
                email = currentUserEmail,
                languageCode = prefs.languageCode,
                textScaleLevel = prefs.textSizeKey,
                role = selectedRole
            )
        }
    }

    // Filtered & Sorted NGOs
    val filteredNgos: StateFlow<List<NgoOrganization>> = combine(
        allNgos,
        _searchQuery,
        _selectedCause,
        _selectedState,
        _sortOption,
        _userLocation
    ) { values ->
        @Suppress("UNCHECKED_CAST")
        val ngos = values[0] as List<NgoOrganization>
        val query = (values[1] as String).trim().lowercase()
        val cause = values[2] as String
        val state = values[3] as String
        val sort = values[4] as NgoSortOption
        @Suppress("UNCHECKED_CAST")
        val loc = values[5] as Pair<Double, Double>?

        val filtered = ngos.filter { ngo ->
            val matchesQuery = query.isEmpty() ||
                ngo.name.lowercase().contains(query) ||
                ngo.city.lowercase().contains(query) ||
                ngo.district.lowercase().contains(query) ||
                ngo.state.lowercase().contains(query) ||
                ngo.pincode.contains(query) ||
                ngo.primaryCause.lowercase().contains(query)
            val matchesCause = cause == "All" ||
                ngo.primaryCause.equals(cause, ignoreCase = true) ||
                ngo.causes.any { it.equals(cause, ignoreCase = true) }
            val matchesState = state == "All States" ||
                ngo.state.equals(state, ignoreCase = true)
            matchesQuery && matchesCause && matchesState
        }

        when (sort) {
            NgoSortOption.HIGHEST_RATED -> filtered.sortedByDescending { it.ratingAverage * 10 + it.trustScore }
            NgoSortOption.MOST_HELPED -> filtered.sortedByDescending { it.peopleHelped }
            NgoSortOption.NEWEST -> filtered.sortedByDescending { it.yearStarted }
            NgoSortOption.NEAREST -> {
                val (lat, lng) = loc ?: (12.9716 to 77.5946) // Default Bengaluru center if GPS not granted
                filtered.sortedBy { distanceKm(lat, lng, it.latitude, it.longitude) }
            }
        }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
        initialValue = SampleNgoData.ngos
    )

    fun setSearchQuery(q: String) { _searchQuery.value = q }
    fun setSelectedCause(cause: String) { _selectedCause.value = cause }
    fun setSelectedState(state: String) { _selectedState.value = state }
    fun setSortOption(sort: NgoSortOption) { _sortOption.value = sort }
    fun setUserLocation(lat: Double, lng: Double) {
        _userLocation.value = lat to lng
        _sortOption.value = NgoSortOption.NEAREST
    }

    fun clearStatusMessage() { _statusMessage.value = null }

    fun setLanguage(lang: AppLanguage) {
        viewModelScope.launch {
            preferencesManager.setLanguage(lang.code)
            repository.updateUserProfile(mapOf("languageCode" to lang.code))
        }
    }

    fun setTextSize(size: TextSizeOption) {
        viewModelScope.launch {
            preferencesManager.setTextSize(size.key)
            repository.updateUserProfile(mapOf("textScaleLevel" to size.key))
        }
    }

    fun setDarkMode(enabled: Boolean) {
        viewModelScope.launch { preferencesManager.setDarkMode(enabled) }
    }

    fun setOfflineMode(enabled: Boolean) {
        viewModelScope.launch { preferencesManager.setOfflineMode(enabled) }
    }

    fun recordNgoViewed(ngoId: String) {
        viewModelScope.launch { preferencesManager.recordRecentlyViewed(ngoId) }
    }

    fun toggleSaveNgo(ngo: NgoOrganization) {
        viewModelScope.launch {
            val currentlySaved = ngo.id in savedNgoIds.value
            val result = repository.toggleSaveNgo(ngo, currentlySaved)
            result.onSuccess { saved ->
                _statusMessage.value = if (saved) {
                    "${ngo.name} saved for offline viewing."
                } else {
                    "Removed ${ngo.name} from saved NGOs."
                }
            }.onFailure {
                _statusMessage.value = it.localizedMessage ?: "Could not update saved NGO."
            }
        }
    }

    // Donation Cart & Flow Actions
    fun addToDonationCart(ngo: NgoOrganization, amountInr: Long) {
        val current = _donationCart.value.toMutableList()
        val idx = current.indexOfFirst { it.ngo.id == ngo.id }
        if (idx >= 0) {
            current[idx] = current[idx].copy(amountInr = amountInr)
        } else {
            current.add(DonationCartItem(ngo, amountInr))
        }
        _donationCart.value = current
        _statusMessage.value = "Added ${ngo.name} (₹$amountInr) to donation cart."
    }

    fun removeFromCart(ngoId: String) {
        _donationCart.value = _donationCart.value.filterNot { it.ngo.id == ngoId }
    }

    fun prepareSingleDonationDraft(ngo: NgoOrganization, amountInr: Long, causeNote: String = "") {
        _pendingDraft.value = PendingDonationDraft(
            items = listOf(DonationCartItem(ngo, amountInr)),
            causeNote = causeNote
        )
    }

    fun initiateDonation(ngo: NgoOrganization, request: DonationInitiationRequest) {
        _pendingDraft.value = request.toPendingDonationDraft(ngo)
    }

    fun updatePendingDraft(draft: PendingDonationDraft) {
        _pendingDraft.value = draft
    }

    fun completePayment(paymentMethod: String, onReceiptReady: (DonationRecord) -> Unit) {
        viewModelScope.launch {
            _isBusy.value = true
            val draft = _pendingDraft.value
            val profile = (userProfileState.value as? UiState.Success)?.data
            val displayName = profile?.name?.ifBlank { currentUserName } ?: currentUserName
            val isAnon = draft.anonymous || (profile?.hideNameOnDonations == true)

            val items = draft.items.ifEmpty {
                listOf(DonationCartItem(SampleNgoData.ngos.first(), 100L))
            }

            var lastCreated: DonationRecord? = null
            var lastError: String? = null

            items.forEach { item ->
                val finalAmount = if (draft.donationType == "goods") 0L else item.amountInr
                val baseSummary = when {
                    draft.donationType == "goods" ->
                        "Goods (${draft.goodsCategory}) pickup scheduled for ${item.ngo.name}"
                    draft.matchingSponsorApplied ->
                        "85% field work, 10% supplies, 5% ops • Matched 2x by CSR partner"
                    else ->
                        "85% direct field work, 10% supplies, 5% verified ops"
                }
                val summary = if (draft.causeNote.isNotBlank()) {
                    "${draft.causeNote.trim()} • $baseSummary".take(300)
                } else {
                    baseSummary
                }
                val record = DonationRecord(
                    ngoId = item.ngo.id,
                    ngoName = item.ngo.name,
                    ngoCity = item.ngo.city,
                    donorDisplayName = displayName,
                    amountInr = finalAmount,
                    currency = draft.currency,
                    frequency = draft.frequency,
                    paymentMethod = paymentMethod,
                    donationType = draft.donationType,
                    goodsDetails = if (draft.donationType == "goods") {
                        "${draft.goodsCategory}: ${draft.goodsDetails} (Pickup: ${draft.pickupAddress})"
                    } else "",
                    anonymous = isAnon,
                    dedicatedTo = draft.dedicatedTo,
                    tax80GEligible = item.ngo.has80G && draft.donationType == "money",
                    whereMoneyWentSummary = summary
                )
                val res = repository.createDonation(record)
                res.onSuccess { created -> lastCreated = created }
                    .onFailure { err -> lastError = err.localizedMessage }
            }

            _isBusy.value = false
            if (lastCreated != null) {
                _latestReceipt.value = lastCreated
                _donationCart.value = emptyList()
                onReceiptReady(lastCreated!!)
            } else {
                _statusMessage.value = lastError ?: "Payment failed. Please retry safely."
            }
        }
    }

    fun updateRecurringStatus(donationId: String, newStatus: String) {
        viewModelScope.launch {
            val res = repository.updateDonationStatus(donationId, newStatus)
            res.onSuccess {
                _statusMessage.value = when (newStatus) {
                    "paused" -> "Monthly donation paused."
                    "cancelled" -> "Monthly donation cancelled."
                    "refund_requested" -> "Refund request sent to support team."
                    else -> "Donation updated."
                }
            }.onFailure {
                _statusMessage.value = it.localizedMessage ?: "Could not update donation."
            }
        }
    }

    fun applyForVolunteer(
        opportunity: VolunteerOpportunity,
        skill: String,
        under18Consent: Boolean
    ) {
        viewModelScope.launch {
            _isBusy.value = true
            val profile = (userProfileState.value as? UiState.Success)?.data
            val name = profile?.name?.ifBlank { currentUserName } ?: currentUserName
            val res = repository.applyToVolunteer(opportunity, name, skill, under18Consent)
            _isBusy.value = false
            res.onSuccess {
                _statusMessage.value = "Applied to ${opportunity.title}! Check your pass in Volunteer tab."
            }.onFailure {
                _statusMessage.value = it.localizedMessage ?: "Could not apply right now."
            }
        }
    }

    fun logVolunteerHours(applicationId: String, hours: Long) {
        viewModelScope.launch {
            val res = repository.logVolunteerHours(applicationId, hours)
            res.onSuccess {
                _statusMessage.value = "Logged $hours volunteer hours. Certificate ready!"
            }.onFailure {
                _statusMessage.value = it.localizedMessage ?: "Could not log hours."
            }
        }
    }

    fun updateProfileSettings(updates: Map<String, Any>) {
        viewModelScope.launch {
            val res = repository.updateUserProfile(updates)
            res.onSuccess {
                _statusMessage.value = "Settings saved."
            }.onFailure {
                _statusMessage.value = it.localizedMessage ?: "Could not save settings."
            }
        }
    }

    fun submitNewNgo(
        name: String,
        tagline: String,
        description: String,
        primaryCause: String,
        city: String,
        state: String,
        pincode: String,
        regNo: String,
        darpanId: String,
        has12A: Boolean,
        has80G: Boolean,
        phone: String,
        needsCsv: String
    ) {
        viewModelScope.launch {
            _isBusy.value = true
            val needs = needsCsv.split(",").map { it.trim() }.filter { it.isNotBlank() }
            val res = repository.submitNewNgo(
                name = name,
                tagline = tagline,
                description = description,
                primaryCause = primaryCause,
                city = city,
                district = city,
                state = state,
                pincode = pincode,
                registrationNumber = regNo,
                darpanId = darpanId,
                has12A = has12A,
                has80G = has80G,
                phone = phone,
                monthlyNeeds = needs
            )
            _isBusy.value = false
            res.onSuccess {
                _statusMessage.value = "NGO submitted! Admin team will verify documents and approve."
            }.onFailure {
                _statusMessage.value = it.localizedMessage ?: "Could not submit NGO."
            }
        }
    }

    fun postVolunteerDriveAsNgo(
        ngo: NgoOrganization,
        title: String,
        description: String,
        skill: String,
        schedule: String,
        remoteOnline: Boolean
    ) {
        viewModelScope.launch {
            val res = repository.createVolunteerOpportunity(
                ngoId = ngo.id,
                ngoName = ngo.name,
                title = title,
                description = description,
                cause = ngo.primaryCause,
                skillNeeded = skill,
                city = ngo.city,
                state = ngo.state,
                scheduleText = schedule,
                remoteOnline = remoteOnline
            )
            res.onSuccess {
                _statusMessage.value = "Volunteer opportunity posted!"
            }.onFailure {
                _statusMessage.value = it.localizedMessage ?: "Failed to post drive."
            }
        }
    }

    fun postCampaignAsNgo(
        ngo: NgoOrganization,
        title: String,
        story: String,
        goalInr: Long,
        urgent: Boolean
    ) {
        viewModelScope.launch {
            val res = repository.createCampaign(
                ngoId = ngo.id,
                ngoName = ngo.name,
                title = title,
                story = story,
                cause = ngo.primaryCause,
                city = ngo.city,
                goalInr = goalInr,
                urgent = urgent
            )
            res.onSuccess {
                _statusMessage.value = "Campaign published!"
            }.onFailure {
                _statusMessage.value = it.localizedMessage ?: "Failed to publish campaign."
            }
        }
    }

    fun adminApproveOrRejectNgo(ngoId: String, approve: Boolean) {
        viewModelScope.launch {
            val res = repository.adminReviewNgo(ngoId, approve)
            res.onSuccess {
                _statusMessage.value = if (approve) "NGO verified and approved!" else "NGO rejected."
            }.onFailure {
                _statusMessage.value = it.localizedMessage ?: "Admin action failed."
            }
        }
    }

    fun submitGrievanceReport(ngoId: String, ngoName: String, reason: String, details: String) {
        viewModelScope.launch {
            val res = repository.submitReport(ngoId, ngoName, reason, details)
            res.onSuccess {
                _statusMessage.value = "Report received. Our trust team will review it within 24 hours."
            }.onFailure {
                _statusMessage.value = it.localizedMessage ?: "Could not submit report."
            }
        }
    }

    fun resolveReportAsAdmin(reportId: String) {
        viewModelScope.launch {
            val res = repository.resolveReportAsAdmin(reportId)
            res.onSuccess {
                _statusMessage.value = "Report marked as resolved."
            }.onFailure {
                _statusMessage.value = it.localizedMessage ?: "Could not resolve report."
            }
        }
    }

    fun deleteAccountAndData(onDeleted: () -> Unit) {
        viewModelScope.launch {
            _isBusy.value = true
            val res = repository.deleteAllMyUserData()
            preferencesManager.clearAll()
            _isBusy.value = false
            res.onSuccess {
                onDeleted()
            }.onFailure {
                _statusMessage.value = it.localizedMessage ?: "Could not delete all data."
            }
        }
    }

    private fun <T> safeFlow(upstream: Flow<T>, fallback: T): Flow<T> =
        upstream.catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            Log.w(TAG, "Stream error", firestoreError ?: error)
            emit(fallback)
        }

    private fun <T> safeStateFlow(upstream: Flow<T>, initialData: T): StateFlow<UiState<T>> =
        upstream
            .map<T, UiState<T>> { UiState.Success(it) }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                val root = firestoreError ?: error
                Log.w(TAG, "StateFlow error", root)
                emit(UiState.Error(root.localizedMessage ?: "Something went wrong"))
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
                initialValue = UiState.Success(initialData)
            )

    private fun distanceKm(lat1: Double, lon1: Double, lat2: Double, lon2: Double): Double {
        if (lat2 == 0.0 && lon2 == 0.0) return 9999.0
        val r = 6371.0
        val dLat = Math.toRadians(lat2 - lat1)
        val dLon = Math.toRadians(lon2 - lon1)
        val a = sin(dLat / 2) * sin(dLat / 2) +
            cos(Math.toRadians(lat1)) * cos(Math.toRadians(lat2)) *
            sin(dLon / 2) * sin(dLon / 2)
        val c = 2 * atan2(sqrt(a), sqrt(1 - a))
        return r * c
    }

    private companion object {
        const val TAG = "MainViewModel"
        const val STOP_TIMEOUT_MS = 5000L
    }
}
