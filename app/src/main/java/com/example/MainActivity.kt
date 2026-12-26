package com.example

import android.os.Bundle
import android.util.Log
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.IntentSenderRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.outlined.Explore
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.credentials.ClearCredentialStateRequest
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.ai.configureAppCheck
import com.example.data.local.LocalAppPreferences
import com.example.data.local.PreferencesManager
import com.example.data.model.AppLanguage
import com.example.data.model.DonationRecord
import com.example.data.model.TextSizeOption
import com.example.data.model.UiState
import com.example.data.model.UserRole
import com.example.data.repository.NgoConnectRepository
import com.example.data.repository.SuperAppRepository
import com.example.data.seed.AppStringsProvider
import com.example.data.seed.SampleNgoData
import com.example.google.GoogleWorkspaceAuthManager
import com.example.google.GoogleWorkspaceService
import com.example.google.GoogleWorkspaceViewModel
import com.example.ui.screens.ActivityHubScreen
import com.example.ui.screens.AllNgosMapScreen
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.DonateScreen
import com.example.ui.screens.EmergencyResponseScreen
import com.example.ui.screens.ExploreNgoListScreen
import com.example.ui.screens.FacilitiesAndKitchenScreen
import com.example.ui.screens.GeminiAiAssistantScreen
import com.example.ui.screens.GoogleWorkspaceHubScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.LanguageChoiceScreen
import com.example.ui.screens.NgoDashboardScreen
import com.example.ui.screens.NgoDetailScreen
import com.example.ui.screens.PaymentScreen
import com.example.ui.screens.ProfileScreen
import com.example.ui.screens.PublicHelpRequestScreen
import com.example.ui.screens.ReceiptScreen
import com.example.ui.screens.SocialModulesScreen
import com.example.ui.screens.SuperAdminControlScreen
import com.example.ui.screens.SuperAppHubScreen
import com.example.ui.screens.VolunteerSuperScreen
import com.example.ui.theme.NgoConnectTheme
import com.example.ui.viewmodel.MainViewModel
import com.example.ui.viewmodel.SuperAppViewModel
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.auth
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

enum class MainTab(
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val tag: String
) {
    HOME(Icons.Filled.Home, Icons.Outlined.Home, "nav_home"),
    EXPLORE(Icons.Filled.Explore, Icons.Outlined.Explore, "nav_explore"),
    DONATE(Icons.Filled.Favorite, Icons.Outlined.FavoriteBorder, "nav_donate"),
    ACTIVITY(Icons.Filled.History, Icons.Outlined.History, "nav_activity"),
    PROFILE(Icons.Filled.Person, Icons.Outlined.Person, "nav_profile")
}

sealed interface SubScreen {
    data object None : SubScreen
    data class NgoDetail(val ngoId: String) : SubScreen
    data object Payment : SubScreen
    data class Receipt(val record: DonationRecord) : SubScreen
    data object NgoDashboard : SubScreen
    data object AdminDashboard : SubScreen
    data object GoogleHub : SubScreen
    data object SuperAppHub : SubScreen
    data object VolunteerSystem : SubScreen
    data object FacilitiesKitchen : SubScreen
    data object EmergencyCentre : SubScreen
    data object PublicHelpRequests : SubScreen
    data object SocialModules : SubScreen
    data object GeminiAi : SubScreen
    data object NgoMap : SubScreen
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // MUST run before any ViewModel or Firebase AI / Firestore SDK calls
        configureAppCheck(this, intent)
        enableEdgeToEdge()
        setContent {
            NgoConnectRoot()
        }
    }
}

internal fun FirebaseAuth.authStateFlow(): Flow<FirebaseUser?> = callbackFlow {
    val listener = FirebaseAuth.AuthStateListener { auth ->
        trySend(auth.currentUser)
    }
    addAuthStateListener(listener)
    awaitClose { removeAuthStateListener(listener) }
}

@Composable
fun NgoConnectRoot() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val preferencesManager = remember(context) { PreferencesManager(context.applicationContext) }
    val localPrefs by preferencesManager.preferencesFlow.collectAsStateWithLifecycle(
        initialValue = LocalAppPreferences()
    )

    val currentUser by Firebase.auth.authStateFlow().collectAsStateWithLifecycle(
        initialValue = Firebase.auth.currentUser
    )

    var forceLanguagePicker by remember { mutableStateOf(false) }
    var chosenRole by remember { mutableStateOf(UserRole.DONOR) }

    val textScale = TextSizeOption.fromKey(localPrefs.textSizeKey).scaleFactor
    val strings = AppStringsProvider.get(localPrefs.languageCode)

    NgoConnectTheme(
        darkTheme = localPrefs.darkMode,
        textScaleFactor = textScale
    ) {
        when {
            forceLanguagePicker -> {
                LanguageChoiceScreen(
                    selectedCode = localPrefs.languageCode,
                    strings = strings,
                    onSelectLanguage = { lang ->
                        scope.launch { preferencesManager.setLanguage(lang.code) }
                    },
                    onContinue = {
                        forceLanguagePicker = false
                    }
                )
            }
            currentUser == null -> {
                AuthScreen(
                    strings = strings,
                    selectedRole = chosenRole,
                    onRoleSelected = { chosenRole = it },
                    onChangeLanguageClick = { forceLanguagePicker = true },
                    onAuthSuccess = { }
                )
            }
            else -> {
                val user = currentUser!!
                key(user.uid) {
                    AuthenticatedMainApp(
                        user = user,
                        chosenRoleKey = chosenRole.key,
                        onSignedOut = { }
                    )
                }
            }
        }
    }
}

@Composable
private fun AuthenticatedMainApp(
    user: FirebaseUser,
    chosenRoleKey: String,
    onSignedOut: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    val viewModel: MainViewModel = viewModel(
        key = user.uid,
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY])
                val repo = NgoConnectRepository(app)
                val prefs = PreferencesManager(app)
                MainViewModel(
                    repository = repo,
                    preferencesManager = prefs,
                    currentUserId = user.uid,
                    currentUserEmail = user.email.orEmpty(),
                    currentUserName = user.displayName?.ifBlank { "Friend" } ?: "Friend"
                )
            }
        }
    )

    val googleViewModel: GoogleWorkspaceViewModel = viewModel(
        key = "google_${user.uid}",
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY])
                GoogleWorkspaceViewModel(GoogleWorkspaceAuthManager(app))
            }
        }
    )

    val superViewModel: SuperAppViewModel = viewModel(
        key = "super_${user.uid}",
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY])
                SuperAppViewModel(
                    repository = SuperAppRepository(app),
                    currentUserId = user.uid,
                    currentUserEmail = user.email.orEmpty(),
                    currentUserName = user.displayName?.ifBlank { "Friend" } ?: "Friend"
                )
            }
        }
    )

    val googleState by googleViewModel.uiState.collectAsStateWithLifecycle()
    val pendingConsent by googleViewModel.pendingConsent.collectAsStateWithLifecycle()
    var activeConsentService by remember { mutableStateOf<GoogleWorkspaceService?>(null) }

    val consentLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartIntentSenderForResult()
    ) { result ->
        val svc = activeConsentService
        activeConsentService = null
        if (svc != null) {
            googleViewModel.onConsentActivityResult(svc, result.data)
        }
    }

    LaunchedEffect(pendingConsent) {
        val prompt = pendingConsent ?: return@LaunchedEffect
        activeConsentService = prompt.service
        try {
            consentLauncher.launch(
                IntentSenderRequest.Builder(prompt.pendingIntent.intentSender).build()
            )
        } catch (e: Exception) {
            Log.e("GoogleOAuth", "Failed to launch Google OAuth consent screen", e)
            googleViewModel.onConsentActivityResult(prompt.service, null)
        }
    }

    LaunchedEffect(user.uid) {
        viewModel.initializeProfileIfNeeded(chosenRoleKey)
        googleViewModel.refreshIdentity()
    }

    val prefs by viewModel.localPreferences.collectAsStateWithLifecycle()
    val profileState by viewModel.userProfileState.collectAsStateWithLifecycle()
    val userProfile = (profileState as? UiState.Success)?.data
    val allNgos by viewModel.allNgos.collectAsStateWithLifecycle()
    val filteredNgos by viewModel.filteredNgos.collectAsStateWithLifecycle()
    val savedIds by viewModel.savedNgoIds.collectAsStateWithLifecycle()
    val offlineSavedNgos by viewModel.offlineSavedNgos.collectAsStateWithLifecycle()
    val cloudDonations by viewModel.cloudDonations.collectAsStateWithLifecycle()
    val offlineReceipts by viewModel.offlineReceipts.collectAsStateWithLifecycle()
    val campaigns by viewModel.campaigns.collectAsStateWithLifecycle()
    val volunteerOps by viewModel.volunteerOpportunities.collectAsStateWithLifecycle()
    val myApps by viewModel.myVolunteerApplications.collectAsStateWithLifecycle()
    val myOwnedNgos by viewModel.myOwnedNgos.collectAsStateWithLifecycle()
    val adminPendingNgos by viewModel.adminPendingNgos.collectAsStateWithLifecycle()
    val adminOpenReports by viewModel.adminOpenReports.collectAsStateWithLifecycle()
    val userLocation by viewModel.userLocation.collectAsStateWithLifecycle()

    val searchQuery by viewModel.searchQuery.collectAsStateWithLifecycle()
    val selectedCause by viewModel.selectedCause.collectAsStateWithLifecycle()
    val selectedState by viewModel.selectedState.collectAsStateWithLifecycle()
    val sortOption by viewModel.sortOption.collectAsStateWithLifecycle()
    val cartItems by viewModel.donationCart.collectAsStateWithLifecycle()
    val pendingDraft by viewModel.pendingDraft.collectAsStateWithLifecycle()
    val statusMessage by viewModel.statusMessage.collectAsStateWithLifecycle()
    val isBusy by viewModel.isBusy.collectAsStateWithLifecycle()

    // Super-App module live states
    val myVolunteerProfile by superViewModel.myVolunteerProfile.collectAsStateWithLifecycle()
    val volunteerLeaderboard by superViewModel.volunteerLeaderboard.collectAsStateWithLifecycle()
    val facilityActivities by superViewModel.facilityActivities.collectAsStateWithLifecycle()
    val emergencies by superViewModel.emergencies.collectAsStateWithLifecycle()
    val myEmergencyReg by superViewModel.myEmergencyVolunteerReg.collectAsStateWithLifecycle()
    val adminEmergencyVolunteers by superViewModel.adminEmergencyVolunteers.collectAsStateWithLifecycle()
    val myHelpRequests by superViewModel.myHelpRequests.collectAsStateWithLifecycle()
    val adminAllHelpRequests by superViewModel.adminAllHelpRequests.collectAsStateWithLifecycle()
    val kitchenSchedules by superViewModel.kitchenSchedules.collectAsStateWithLifecycle()
    val publicSocialPrograms by superViewModel.publicSocialPrograms.collectAsStateWithLifecycle()
    val myRestrictedPrograms by superViewModel.myRestrictedPrograms.collectAsStateWithLifecycle()
    val communityMessages by superViewModel.communityMessages.collectAsStateWithLifecycle()
    val adminAuditLogs by superViewModel.adminAuditLogs.collectAsStateWithLifecycle()
    val aiState by superViewModel.aiState.collectAsStateWithLifecycle()
    val superStatusBanner by superViewModel.statusBanner.collectAsStateWithLifecycle()
    val superIsBusy by superViewModel.isBusy.collectAsStateWithLifecycle()

    val strings = AppStringsProvider.get(prefs.languageCode)

    var activeTab by remember { mutableStateOf(MainTab.HOME) }
    var activitySubTab by remember { mutableIntStateOf(0) }
    var volunteerSearchQuery by remember { mutableStateOf("") }
    var subScreen by remember { mutableStateOf<SubScreen>(SubScreen.None) }

    val snackbarHostState = remember { SnackbarHostState() }
    LaunchedEffect(statusMessage) {
        if (statusMessage != null) {
            snackbarHostState.showSnackbar(statusMessage!!)
            viewModel.clearStatusMessage()
        }
    }
    LaunchedEffect(superStatusBanner) {
        if (superStatusBanner != null) {
            snackbarHostState.showSnackbar(superStatusBanner!!)
            superViewModel.clearStatusBanner()
        }
    }
    LaunchedEffect(googleState.statusMessage, googleState.errorMessage, subScreen) {
        if (subScreen != SubScreen.GoogleHub) {
            val msg = googleState.errorMessage ?: googleState.statusMessage
            if (msg != null) {
                snackbarHostState.showSnackbar(msg)
                googleViewModel.clearMessages()
            }
        }
    }

    // System back button handling for secondary screens
    BackHandler(enabled = subScreen != SubScreen.None) {
        subScreen = when (subScreen) {
            SubScreen.VolunteerSystem,
            SubScreen.FacilitiesKitchen,
            SubScreen.EmergencyCentre,
            SubScreen.PublicHelpRequests,
            SubScreen.SocialModules,
            SubScreen.GeminiAi -> SubScreen.SuperAppHub
            else -> SubScreen.None
        }
    }

    fun openNgoDetail(ngoId: String) {
        viewModel.recordNgoViewed(ngoId)
        subScreen = SubScreen.NgoDetail(ngoId)
    }

    fun performSignOut() {
        scope.launch {
            withContext(NonCancellable) {
                try {
                    googleViewModel.clearSessionOnLogout()
                    credentialManager.clearCredentialState(ClearCredentialStateRequest())
                } catch (e: Exception) {
                    Log.w("Auth", "Could not clear credential state: ${e.message}")
                } finally {
                    Firebase.auth.signOut()
                    onSignedOut()
                }
            }
        }
    }

    val tabLabels = mapOf(
        MainTab.HOME to strings.tabHome,
        MainTab.EXPLORE to strings.tabExplore,
        MainTab.DONATE to strings.tabDonate,
        MainTab.ACTIVITY to strings.tabActivity,
        MainTab.PROFILE to strings.tabProfile
    )

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val isWideScreen = maxWidth >= 600.dp

        Scaffold(
            snackbarHost = { SnackbarHost(snackbarHostState) },
            contentWindowInsets = WindowInsets(0, 0, 0, 0),
            bottomBar = {
                if (!isWideScreen && subScreen == SubScreen.None) {
                    NavigationBar {
                        MainTab.entries.forEach { tab ->
                            val selected = activeTab == tab
                            NavigationBarItem(
                                selected = selected,
                                onClick = {
                                    if (tab == MainTab.ACTIVITY) volunteerSearchQuery = ""
                                    activeTab = tab
                                },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                        contentDescription = tabLabels[tab]
                                    )
                                },
                                label = { Text(tabLabels[tab] ?: tab.name) },
                                modifier = Modifier.testTag(tab.tag)
                            )
                        }
                    }
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                if (isWideScreen && subScreen == SubScreen.None) {
                    NavigationRail {
                        MainTab.entries.forEach { tab ->
                            val selected = activeTab == tab
                            NavigationRailItem(
                                selected = selected,
                                onClick = {
                                    if (tab == MainTab.ACTIVITY) volunteerSearchQuery = ""
                                    activeTab = tab
                                },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                        contentDescription = tabLabels[tab]
                                    )
                                },
                                label = { Text(tabLabels[tab] ?: tab.name) },
                                modifier = Modifier.testTag(tab.tag)
                            )
                        }
                    }
                }

                Box(modifier = Modifier.weight(1f).fillMaxSize()) {
                    when (val currentSub = subScreen) {
                        is SubScreen.NgoDetail -> {
                            val ngo = allNgos.firstOrNull { it.id == currentSub.ngoId }
                                ?: SampleNgoData.ngos.first()
                            NgoDetailScreen(
                                strings = strings,
                                ngo = ngo,
                                isSaved = ngo.id in savedIds,
                                onBack = { subScreen = SubScreen.None },
                                onToggleSave = { viewModel.toggleSaveNgo(ngo) },
                                onDonateClick = {
                                    viewModel.prepareSingleDonationDraft(ngo, 100L)
                                    subScreen = SubScreen.None
                                    activeTab = MainTab.DONATE
                                },
                                onInitiateDonation = { request ->
                                    viewModel.initiateDonation(ngo, request)
                                    subScreen = SubScreen.Payment
                                },
                                onSaveToGoogleContacts = {
                                    googleViewModel.saveNgoToGoogleContacts(ngo)
                                },
                                onScheduleGoogleMeet = {
                                    val tomorrow = System.currentTimeMillis() + 24L * 60L * 60L * 1000L
                                    googleViewModel.createCalendarEventWithMeet(
                                        summary = "NGO Connect Call: ${ngo.name}",
                                        description = "Verified NGO (${ngo.registrationNumber}) • ${ngo.city}, ${ngo.state}",
                                        location = "${ngo.city}, ${ngo.state}",
                                        startMillis = tomorrow,
                                        includeMeet = true
                                    )
                                },
                                onVolunteerClick = {
                                    volunteerSearchQuery = ngo.name
                                    subScreen = SubScreen.None
                                    activitySubTab = 1
                                    activeTab = MainTab.ACTIVITY
                                },
                                onSubmitReport = { reason, details ->
                                    viewModel.submitGrievanceReport(ngo.id, ngo.name, reason, details)
                                }
                            )
                        }
                        is SubScreen.Payment -> {
                            PaymentScreen(
                                strings = strings,
                                draft = pendingDraft,
                                isBusy = isBusy,
                                onBack = { subScreen = SubScreen.None },
                                onConfirmPayment = { method ->
                                    viewModel.completePayment(method) { createdReceipt ->
                                        subScreen = SubScreen.Receipt(createdReceipt)
                                    }
                                }
                            )
                        }
                        is SubScreen.Receipt -> {
                            val rec = currentSub.record
                            ReceiptScreen(
                                strings = strings,
                                receipt = rec,
                                onSaveToDrive = {
                                    val content = buildString {
                                        appendLine("NGO Connect India — 80G Donation Receipt")
                                        appendLine("Receipt No: ${rec.receiptNumber}")
                                        appendLine("NGO: ${rec.ngoName} (${rec.ngoCity})")
                                        appendLine("Donor: ${rec.donorDisplayName}")
                                        appendLine("Amount: ${rec.currency} ${rec.amountInr}")
                                        appendLine("80G Eligible: ${if (rec.tax80GEligible) "Yes" else "No"}")
                                        appendLine("Impact: ${rec.whereMoneyWentSummary}")
                                    }
                                    googleViewModel.uploadTextFileToDrive(
                                        fileName = "Receipt_${rec.receiptNumber}.txt",
                                        content = content
                                    )
                                },
                                onSyncToSheets = {
                                    googleViewModel.exportDonationsToGoogleSheets(
                                        (cloudDonations + rec).distinctBy { it.receiptNumber }
                                    )
                                },
                                onDone = {
                                    subScreen = SubScreen.None
                                    activeTab = MainTab.HOME
                                }
                            )
                        }
                        is SubScreen.NgoDashboard -> {
                            NgoDashboardScreen(
                                strings = strings,
                                myOwnedNgos = myOwnedNgos,
                                isBusy = isBusy,
                                onBack = { subScreen = SubScreen.None },
                                onSubmitNewNgo = { name, tagline, desc, cause, city, state, pin, reg, darpan, h12a, h80g, phone, needs ->
                                    viewModel.submitNewNgo(name, tagline, desc, cause, city, state, pin, reg, darpan, h12a, h80g, phone, needs)
                                },
                                onPostVolunteerDrive = { ngo, title, desc, skill, sched, remote ->
                                    viewModel.postVolunteerDriveAsNgo(ngo, title, desc, skill, sched, remote)
                                },
                                onPostCampaign = { ngo, title, story, goal, urgent ->
                                    viewModel.postCampaignAsNgo(ngo, title, story, goal, urgent)
                                }
                            )
                        }
                        is SubScreen.AdminDashboard -> {
                            SuperAdminControlScreen(
                                strings = strings,
                                totalNgosCount = allNgos.size,
                                pendingNgos = adminPendingNgos,
                                openReports = adminOpenReports,
                                allHelpRequests = adminAllHelpRequests,
                                emergencies = emergencies,
                                emergencyVolunteers = adminEmergencyVolunteers,
                                auditLogs = adminAuditLogs,
                                paymentGatewayStatus = superViewModel.paymentGatewayStatus,
                                onBack = { subScreen = SubScreen.None },
                                onReviewNgo = { id, approve -> viewModel.adminApproveOrRejectNgo(id, approve) },
                                onResolveReport = { repId -> viewModel.resolveReportAsAdmin(repId) },
                                onAdvanceHelpRequest = { id, stage, note, vol ->
                                    superViewModel.adminAdvanceHelpRequest(id, stage, note, vol)
                                },
                                onCertifyEmergencyVolunteer = { uid, st ->
                                    superViewModel.adminCertifyEmergencyVolunteer(uid, st)
                                },
                                onUpdateEmergency = { id, st, sh ->
                                    superViewModel.adminUpdateEmergencyStatus(id, st, sh)
                                },
                                onNotify = { msg -> scope.launch { snackbarHostState.showSnackbar(msg) } }
                            )
                        }
                        is SubScreen.GoogleHub -> {
                            GoogleWorkspaceHubScreen(
                                strings = strings,
                                state = googleState,
                                viewModel = googleViewModel,
                                ngos = allNgos,
                                donations = cloudDonations,
                                userLocation = userLocation,
                                onLocationResolved = { lat, lng -> viewModel.setUserLocation(lat, lng) },
                                onBack = { subScreen = SubScreen.None }
                            )
                        }
                        is SubScreen.SuperAppHub -> {
                            SuperAppHubScreen(
                                strings = strings,
                                role = superViewModel.effectiveRole,
                                isAdmin = viewModel.isVerifiedAdmin,
                                emergencyCount = emergencies.size,
                                facilityCount = facilityActivities.size + kitchenSchedules.size,
                                helpRequestCount = myHelpRequests.size,
                                programCount = publicSocialPrograms.size + myRestrictedPrograms.size,
                                onBack = { subScreen = SubScreen.None },
                                onOpenVolunteerSystem = { subScreen = SubScreen.VolunteerSystem },
                                onOpenFacilitiesKitchen = { subScreen = SubScreen.FacilitiesKitchen },
                                onOpenEmergencyCentre = { subScreen = SubScreen.EmergencyCentre },
                                onOpenPublicHelpRequests = { subScreen = SubScreen.PublicHelpRequests },
                                onOpenSocialServices = { subScreen = SubScreen.SocialModules },
                                onOpenGeminiAi = { subScreen = SubScreen.GeminiAi },
                                onOpenGoogleHub = { subScreen = SubScreen.GoogleHub },
                                onOpenAdminCentre = { subScreen = SubScreen.AdminDashboard },
                                totalNgoCount = allNgos.size,
                                onOpenNgoMap = { subScreen = SubScreen.NgoMap }
                            )
                        }
                        is SubScreen.VolunteerSystem -> {
                            VolunteerSuperScreen(
                                strings = strings,
                                defaultName = user.displayName ?: "Volunteer",
                                myProfile = myVolunteerProfile,
                                leaderboard = volunteerLeaderboard,
                                isBusy = superIsBusy,
                                onBack = { subScreen = SubScreen.SuperAppHub },
                                onSaveProfile = { name, city, skills, exp, days, emAvail ->
                                    superViewModel.saveVolunteerProfile(name, city, skills, exp, days, emAvail)
                                },
                                onCheckIn = { task -> superViewModel.checkInVolunteer(task) },
                                onCheckOut = { hrs -> superViewModel.checkOutVolunteer(hrs) },
                                onNotify = { msg -> scope.launch { snackbarHostState.showSnackbar(msg) } }
                            )
                        }
                        is SubScreen.FacilitiesKitchen -> {
                            FacilitiesAndKitchenScreen(
                                strings = strings,
                                currentUserId = user.uid,
                                isAdmin = viewModel.isVerifiedAdmin,
                                facilities = facilityActivities,
                                kitchenSchedules = kitchenSchedules,
                                isBusy = superIsBusy,
                                onBack = { subScreen = SubScreen.SuperAppHub },
                                onCreateFacility = { cat, title, desc, sched, reqVol, org, photo ->
                                    superViewModel.createFacilityActivity(cat, title, desc, sched, reqVol, org, photo)
                                },
                                onJoinFacility = { id -> superViewModel.joinFacilityActivity(id) },
                                onUpdateFacilityStatus = { id, st, approve, note ->
                                    superViewModel.updateFacilityStatus(id, st, approve, note)
                                },
                                onCreateKitchen = { meal, date, menu, servings, groceries, expiry, exp ->
                                    superViewModel.createKitchenSchedule(meal, date, menu, servings, groceries, expiry, exp)
                                },
                                onJoinKitchenCook = { id -> superViewModel.joinKitchenCook(id) },
                                onLogKitchenReport = { id, served, waste ->
                                    superViewModel.logKitchenMealReport(id, served, waste)
                                }
                            )
                        }
                        is SubScreen.EmergencyCentre -> {
                            EmergencyResponseScreen(
                                strings = strings,
                                defaultName = user.displayName ?: "Citizen",
                                emergencies = emergencies,
                                myEmergencyReg = myEmergencyReg,
                                userLocation = userLocation,
                                isAdmin = viewModel.isVerifiedAdmin,
                                isBusy = superIsBusy,
                                onLocationResolved = { lat, lng -> viewModel.setUserLocation(lat, lng) },
                                onBack = { subScreen = SubScreen.SuperAppHub },
                                onReportEmergency = { cat, title, desc, city, addr, consent, lat, lng, sev, sos, haz, relief, shelter, veh, photo ->
                                    superViewModel.reportEmergencyIncident(
                                        cat, title, desc, city, addr, consent, lat, lng, sev, sos, haz, relief, shelter, veh, photo
                                    )
                                },
                                onRegisterEmergencyVolunteer = { name, city, phone, skills, cert, avail ->
                                    superViewModel.registerEmergencyVolunteer(name, city, phone, skills, cert, avail)
                                },
                                onAdminUpdateEmergency = { id, st, sh ->
                                    superViewModel.adminUpdateEmergencyStatus(id, st, sh)
                                }
                            )
                        }
                        is SubScreen.PublicHelpRequests -> {
                            PublicHelpRequestScreen(
                                strings = strings,
                                defaultName = user.displayName ?: "Citizen",
                                myRequests = myHelpRequests,
                                isBusy = superIsBusy,
                                onBack = { subScreen = SubScreen.SuperAppHub },
                                onSubmitHelpRequest = { name, phone, cat, city, desc, notes, urg ->
                                    superViewModel.submitPublicHelpRequest(name, phone, cat, city, desc, notes, urg)
                                }
                            )
                        }
                        is SubScreen.SocialModules -> {
                            SocialModulesScreen(
                                strings = strings,
                                currentUserId = user.uid,
                                languageCode = prefs.languageCode,
                                publicPrograms = publicSocialPrograms,
                                myRestrictedPrograms = myRestrictedPrograms,
                                communityMessages = communityMessages,
                                isBusy = superIsBusy,
                                onBack = { subScreen = SubScreen.SuperAppHub },
                                onCreateProgram = { mod, sub, title, details, city, loc, sched, cap, priv, guard, exp ->
                                    superViewModel.createSocialProgram(mod, sub, title, details, city, loc, sched, cap, priv, guard, exp)
                                },
                                onJoinProgram = { id -> superViewModel.joinSocialProgram(id) },
                                onAddEventToGoogleCalendar = { title, details, loc ->
                                    val tomorrow = System.currentTimeMillis() + 24L * 60L * 60L * 1000L
                                    googleViewModel.createCalendarEventWithMeet(
                                        summary = "NGO Event: $title",
                                        description = details,
                                        location = loc,
                                        startMillis = tomorrow,
                                        includeMeet = false
                                    )
                                },
                                onPostMessage = { ch, text, lang, optA, optB ->
                                    superViewModel.postCommunityMessage(ch, text, lang, optA, optB)
                                },
                                onVotePoll = { id, voteA -> superViewModel.voteOnPoll(id, voteA) }
                            )
                        }
                        is SubScreen.GeminiAi -> {
                            val liveContext = "Verified NGOs: ${allNgos.size}, Active Emergencies: ${emergencies.size}, " +
                                "Facilities: ${facilityActivities.size}, Kitchen Schedules: ${kitchenSchedules.size}, " +
                                "Social Programmes: ${publicSocialPrograms.size}"
                            GeminiAiAssistantScreen(
                                strings = strings,
                                aiState = aiState,
                                liveContextSummary = liveContext,
                                onBack = { subScreen = SubScreen.SuperAppHub },
                                onRunStreaming = { mode, prompt, ctx ->
                                    superViewModel.runGeminiStreaming(mode, prompt, ctx)
                                },
                                onRunStructured = { mode, prompt, ctx ->
                                    superViewModel.runGeminiStructured(mode, prompt, ctx)
                                },
                                onReset = { superViewModel.resetAiState() }
                            )
                        }
                        is SubScreen.NgoMap -> {
                            AllNgosMapScreen(
                                strings = strings,
                                allNgos = allNgos,
                                userLocation = userLocation,
                                onLocationResolved = { lat, lng -> viewModel.setUserLocation(lat, lng) },
                                onBack = { subScreen = SubScreen.None },
                                onOpenNgo = { openNgoDetail(it) },
                                onDonateNgo = { ngo ->
                                    viewModel.prepareSingleDonationDraft(ngo, 100L)
                                    subScreen = SubScreen.None
                                    activeTab = MainTab.DONATE
                                },
                                onVolunteerNgo = { ngo ->
                                    volunteerSearchQuery = ngo.name
                                    subScreen = SubScreen.None
                                    activitySubTab = 1
                                    activeTab = MainTab.ACTIVITY
                                }
                            )
                        }
                        SubScreen.None -> {
                            when (activeTab) {
                                MainTab.HOME -> HomeScreen(
                                    strings = strings,
                                    userName = user.displayName ?: "Friend",
                                    profile = userProfile,
                                    offlineMode = prefs.offlineModeEnabled,
                                    ngos = allNgos,
                                    campaigns = campaigns,
                                    recentlyViewedIds = prefs.recentlyViewedNgoIds,
                                    onOpenNgo = { openNgoDetail(it) },
                                    onQuickGive50 = { ngo ->
                                        viewModel.prepareSingleDonationDraft(ngo, 50L)
                                        activeTab = MainTab.DONATE
                                    },
                                    onGoVolunteer = {
                                        subScreen = SubScreen.VolunteerSystem
                                    },
                                    onGoEmergencyHelp = {
                                        subScreen = SubScreen.EmergencyCentre
                                    },
                                    onGoExplore = { activeTab = MainTab.EXPLORE },
                                    connectedGoogleCount = googleState.connectedServices.size,
                                    onOpenGoogleHub = { subScreen = SubScreen.GoogleHub },
                                    onOpenSuperAppHub = { subScreen = SubScreen.SuperAppHub },
                                    onOpenPublicHelp = { subScreen = SubScreen.PublicHelpRequests },
                                    onOpenGeminiAi = { subScreen = SubScreen.GeminiAi },
                                    onOpenNgoMap = { subScreen = SubScreen.NgoMap }
                                )
                                MainTab.EXPLORE -> ExploreNgoListScreen(
                                    strings = strings,
                                    ngos = filteredNgos,
                                    allNgos = allNgos,
                                    savedIds = savedIds,
                                    searchQuery = searchQuery,
                                    selectedCause = selectedCause,
                                    selectedState = selectedState,
                                    sortOption = sortOption,
                                    onSearchChange = { viewModel.setSearchQuery(it) },
                                    onCauseChange = { viewModel.setSelectedCause(it) },
                                    onStateChange = { viewModel.setSelectedState(it) },
                                    onSortChange = { viewModel.setSortOption(it) },
                                    onLocationResolved = { lat, lng -> viewModel.setUserLocation(lat, lng) },
                                    onToggleSave = { viewModel.toggleSaveNgo(it) },
                                    onOpenNgo = { openNgoDetail(it) },
                                    onDonateNgo = { ngo ->
                                        viewModel.prepareSingleDonationDraft(ngo, 100L)
                                        activeTab = MainTab.DONATE
                                    },
                                    onOpenFullMap = { subScreen = SubScreen.NgoMap }
                                )
                                MainTab.DONATE -> DonateScreen(
                                    strings = strings,
                                    allNgos = allNgos,
                                    cartItems = cartItems,
                                    initialDraft = pendingDraft,
                                    onAddToCart = { ngo, amt -> viewModel.addToDonationCart(ngo, amt) },
                                    onRemoveFromCart = { viewModel.removeFromCart(it) },
                                    onProceedToPayment = { draft ->
                                        viewModel.updatePendingDraft(draft)
                                        subScreen = SubScreen.Payment
                                    }
                                )
                                MainTab.ACTIVITY -> ActivityHubScreen(
                                    strings = strings,
                                    initialSubTab = activitySubTab,
                                    cloudDonations = cloudDonations,
                                    offlineReceipts = offlineReceipts,
                                    volunteerOpportunities = volunteerOps,
                                    myApplications = myApps,
                                    onUpdateDonationStatus = { id, status -> viewModel.updateRecurringStatus(id, status) },
                                    onApplyVolunteer = { op, skill, consent -> viewModel.applyForVolunteer(op, skill, consent) },
                                    onLogVolunteerHours = { appId, hrs -> viewModel.logVolunteerHours(appId, hrs) },
                                    onOpenReceipt = { rec -> subScreen = SubScreen.Receipt(rec) },
                                    initialVolunteerQuery = volunteerSearchQuery
                                )
                                MainTab.PROFILE -> ProfileScreen(
                                    strings = strings,
                                    userEmail = user.email.orEmpty(),
                                    profile = userProfile,
                                    prefs = prefs,
                                    savedNgos = offlineSavedNgos,
                                    isVerifiedAdmin = viewModel.isVerifiedAdmin,
                                    onSelectLanguage = { viewModel.setLanguage(it) },
                                    onSelectTextSize = { viewModel.setTextSize(it) },
                                    onToggleDarkMode = { viewModel.setDarkMode(it) },
                                    onToggleOfflineMode = { viewModel.setOfflineMode(it) },
                                    onUpdateProfile = { viewModel.updateProfileSettings(it) },
                                    onOpenNgo = { openNgoDetail(it) },
                                    onOpenNgoDashboard = { subScreen = SubScreen.NgoDashboard },
                                    onOpenAdminDashboard = { subScreen = SubScreen.AdminDashboard },
                                    connectedGoogleCount = googleState.connectedServices.size,
                                    onOpenGoogleHub = { subScreen = SubScreen.GoogleHub },
                                    onSignOut = { performSignOut() },
                                    onDeleteAccount = {
                                        viewModel.deleteAccountAndData { performSignOut() }
                                    }
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
