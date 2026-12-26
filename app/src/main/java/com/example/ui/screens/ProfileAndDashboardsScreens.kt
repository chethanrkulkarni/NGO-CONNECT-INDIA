package com.example.ui.screens

import android.content.Intent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.DeleteForever
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.local.LocalAppPreferences
import com.example.data.local.SavedNgoEntity
import com.example.data.model.ALL_CAUSES
import com.example.data.model.AppLanguage
import com.example.data.model.GrievanceReport
import com.example.data.model.NgoOrganization
import com.example.data.model.TextSizeOption
import com.example.data.model.UserProfile
import com.example.data.model.UserRole
import com.example.data.seed.AppStrings
import com.example.data.seed.SampleNgoData
import com.example.ui.components.BigPrimaryButton
import com.example.ui.components.ScreenHelpButton
import com.example.ui.components.SimpleDonationBarChart
import com.example.ui.components.VerifiedBadgePill
import com.example.ui.theme.DisasterRed

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ProfileScreen(
    strings: AppStrings,
    userEmail: String,
    profile: UserProfile?,
    prefs: LocalAppPreferences,
    savedNgos: List<SavedNgoEntity>,
    isVerifiedAdmin: Boolean,
    onSelectLanguage: (AppLanguage) -> Unit,
    onSelectTextSize: (TextSizeOption) -> Unit,
    onToggleDarkMode: (Boolean) -> Unit,
    onToggleOfflineMode: (Boolean) -> Unit,
    onUpdateProfile: (Map<String, Any>) -> Unit,
    onOpenNgo: (String) -> Unit,
    onOpenNgoDashboard: () -> Unit,
    onOpenAdminDashboard: () -> Unit,
    connectedGoogleCount: Int = 0,
    onOpenGoogleHub: () -> Unit = {},
    onSignOut: () -> Unit,
    onDeleteAccount: () -> Unit
) {
    var nameInput by remember(profile) { mutableStateOf(profile?.name ?: "") }
    var cityInput by remember(profile) { mutableStateOf(profile?.city ?: "Bengaluru") }
    var phoneInput by remember(profile) { mutableStateOf(profile?.phone ?: "") }
    var panInput by remember(profile) { mutableStateOf(profile?.panNumber ?: "") }
    var hideName by remember(profile) { mutableStateOf(profile?.hideNameOnDonations ?: false) }
    var notifyUpdates by remember(profile) { mutableStateOf(profile?.notifyUpdates ?: true) }
    var notifyTax by remember(profile) { mutableStateOf(profile?.notifyTaxReminder ?: true) }

    var showPoliciesDialog by remember { mutableStateOf(false) }
    var showRoadmapDialog by remember { mutableStateOf(false) }
    var showDeleteConfirm by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(strings.tabProfile, style = MaterialTheme.typography.headlineSmall)
                    Text(userEmail.ifBlank { "Signed in with Google" }, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                ScreenHelpButton(
                    screenTitle = strings.tabProfile,
                    plainExplanation = "Change your language, make text bigger, switch between Light and Dark mode, save your PAN for 80G tax receipts, or open the NGO and Admin dashboards.",
                    dialogTitle = strings.helpDialogTitle,
                    closeLabel = strings.closeBtn
                )
            }
        }

        // Connected Google Workspace & Permissions Management
        item {
            Card(
                onClick = onOpenGoogleHub,
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.6f)),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)),
                modifier = Modifier.fillMaxWidth().testTag("profile_google_permissions_card")
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Connected Google Apps & Permissions", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        Text(
                            "$connectedGoogleCount service(s) active • Manage or revoke OAuth access",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    OutlinedButton(onClick = onOpenGoogleHub) {
                        Text("Manage")
                    }
                }
            }
        }

        // Dashboards entry (NGO Dashboard + Admin Dashboard)
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Button(
                    onClick = onOpenNgoDashboard,
                    modifier = Modifier
                        .weight(1f)
                        .height(52.dp)
                        .testTag("open_ngo_dashboard_button"),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Icon(Icons.Default.AccountBalance, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(strings.ngoDashboardBtn, maxLines = 1)
                }
                if (isVerifiedAdmin) {
                    OutlinedButton(
                        onClick = onOpenAdminDashboard,
                        modifier = Modifier
                            .weight(1f)
                            .height(52.dp)
                            .testTag("open_admin_dashboard_button"),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Icon(Icons.Default.AdminPanelSettings, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(strings.adminDashboardBtn, maxLines = 1)
                    }
                }
            }
        }

        // Role switcher
        item {
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("My Role", style = MaterialTheme.typography.titleMedium)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        UserRole.entries.forEach { role ->
                            FilterChip(
                                selected = (profile?.role ?: "donor") == role.key,
                                onClick = { onUpdateProfile(mapOf("role" to role.key)) },
                                label = { Text(role.label) }
                            )
                        }
                    }
                }
            }
        }

        // Language, Text Size, Dark Mode, Offline Mode
        item {
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Language & Readability", style = MaterialTheme.typography.titleMedium)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        AppLanguage.entries.forEach { lang ->
                            FilterChip(
                                selected = prefs.languageCode == lang.code,
                                onClick = { onSelectLanguage(lang) },
                                label = { Text(lang.nativeName) }
                            )
                        }
                    }

                    Text("Text Size", style = MaterialTheme.typography.titleSmall)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        TextSizeOption.entries.forEach { opt ->
                            FilterChip(
                                selected = prefs.textSizeKey == opt.key,
                                onClick = { onSelectTextSize(opt) },
                                label = { Text(opt.label) },
                                modifier = Modifier.testTag("text_size_${opt.key}")
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Dark Mode", style = MaterialTheme.typography.bodyLarge)
                        Switch(
                            checked = prefs.darkMode,
                            onCheckedChange = onToggleDarkMode,
                            modifier = Modifier.testTag("dark_mode_switch")
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Offline Mode", style = MaterialTheme.typography.bodyLarge)
                            Text("View saved NGOs & receipts without internet", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Switch(checked = prefs.offlineModeEnabled, onCheckedChange = onToggleOfflineMode)
                    }
                }
            }
        }

        // Saved NGOs (Offline Ready)
        item {
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Saved Favourite NGOs (${savedNgos.size})", style = MaterialTheme.typography.titleMedium)
                    if (savedNgos.isEmpty()) {
                        Text("Tap the bookmark icon on any NGO to save it here for offline access.", style = MaterialTheme.typography.bodySmall)
                    } else {
                        savedNgos.forEach { s ->
                            Surface(
                                color = MaterialTheme.colorScheme.background,
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.fillMaxWidth().clickable { onOpenNgo(s.ngoId) }
                            ) {
                                Row(
                                    modifier = Modifier.padding(12.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column {
                                        Text(s.name, style = MaterialTheme.typography.titleSmall)
                                        Text("${s.city}, ${s.state} • ${s.primaryCause}", style = MaterialTheme.typography.bodySmall)
                                    }
                                    Text("Open", color = MaterialTheme.colorScheme.primary, style = MaterialTheme.typography.labelLarge)
                                }
                            }
                        }
                    }
                }
            }
        }

        // Personal Details, PAN KYC & Privacy
        item {
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Profile, PAN KYC & Privacy", style = MaterialTheme.typography.titleMedium)
                    OutlinedTextField(value = nameInput, onValueChange = { nameInput = it }, label = { Text("Full Name") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = cityInput, onValueChange = { cityInput = it }, label = { Text("City") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = phoneInput, onValueChange = { phoneInput = it }, label = { Text("Mobile Number (+91)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = panInput, onValueChange = { panInput = it.uppercase().take(10) }, label = { Text("PAN Number (for 80G Tax Receipts)") }, singleLine = true, modifier = Modifier.fillMaxWidth())

                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text("Hide my name on donations", style = MaterialTheme.typography.bodyMedium)
                        Switch(checked = hideName, onCheckedChange = { hideName = it })
                    }
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text("Campaign & volunteer reminders", style = MaterialTheme.typography.bodyMedium)
                        Switch(checked = notifyUpdates, onCheckedChange = { notifyUpdates = it })
                    }
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text("Jan–Mar 80G tax-saving reminders", style = MaterialTheme.typography.bodyMedium)
                        Switch(checked = notifyTax, onCheckedChange = { notifyTax = it })
                    }

                    Button(
                        onClick = {
                            onUpdateProfile(
                                mapOf(
                                    "name" to nameInput.ifBlank { "Friend" },
                                    "city" to cityInput,
                                    "phone" to phoneInput,
                                    "panNumber" to panInput,
                                    "hideNameOnDonations" to hideName,
                                    "notifyUpdates" to notifyUpdates,
                                    "notifyTaxReminder" to notifyTax
                                )
                            )
                        },
                        modifier = Modifier.fillMaxWidth().height(48.dp)
                    ) {
                        Text("Save Profile & Settings")
                    }
                }
            }
        }

        // Roadmap, Policies, Sign Out, Delete Data
        item {
            OutlinedButton(
                onClick = { showRoadmapDialog = true },
                modifier = Modifier.fillMaxWidth().height(48.dp)
            ) {
                Icon(Icons.Default.Info, contentDescription = null)
                Spacer(Modifier.width(8.dp))
                Text("App Build Plan (Phase 1, 2, 3)")
            }
            Spacer(Modifier.height(8.dp))
            OutlinedButton(
                onClick = { showPoliciesDialog = true },
                modifier = Modifier.fillMaxWidth().height(48.dp)
            ) {
                Icon(Icons.Default.VerifiedUser, contentDescription = null)
                Spacer(Modifier.width(8.dp))
                Text("DPDP Act Privacy, Terms & Refund Policy")
            }
            Spacer(Modifier.height(10.dp))
            OutlinedButton(
                onClick = onSignOut,
                modifier = Modifier.fillMaxWidth().height(50.dp).testTag("sign_out_button")
            ) {
                Icon(Icons.AutoMirrored.Filled.Logout, contentDescription = null)
                Spacer(Modifier.width(8.dp))
                Text(strings.signOutBtn)
            }
            Spacer(Modifier.height(8.dp))
            TextButton(
                onClick = { showDeleteConfirm = true },
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(Icons.Default.DeleteForever, contentDescription = null, tint = DisasterRed)
                Spacer(Modifier.width(6.dp))
                Text("Delete my account and data", color = DisasterRed)
            }
        }
    }

    if (showPoliciesDialog) {
        AlertDialog(
            onDismissRequest = { showPoliciesDialog = false },
            title = { Text("Trust, DPDP Act & Refund Policy") },
            text = {
                Text(
                    "1. DPDP Act (India): Your personal details, PAN, and donation records are encrypted and never sold.\n\n" +
                        "2. Verified NGOs Only: Money goes directly to Admin-checked 12A/80G verified NGO bank accounts.\n\n" +
                        "3. Refunds & Cancellation: Monthly donations can be paused or cancelled anytime in 1 tap. Refund requests are reviewed within 7 working days."
                )
            },
            confirmButton = { TextButton(onClick = { showPoliciesDialog = false }) { Text("Close") } }
        )
    }

    if (showRoadmapDialog) {
        AlertDialog(
            onDismissRequest = { showRoadmapDialog = false },
            title = { Text("Step-by-Step Build Plan") },
            text = {
                Column(
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    SampleNgoData.buildRoadmapPhases.forEach { (phase, steps) ->
                        Text(phase, style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.primary)
                        steps.forEach { step ->
                            Text("• $step", style = MaterialTheme.typography.bodySmall)
                        }
                    }
                }
            },
            confirmButton = { TextButton(onClick = { showRoadmapDialog = false }) { Text("Close") } }
        )
    }

    if (showDeleteConfirm) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirm = false },
            title = { Text("Delete Account & Data?") },
            text = { Text("This will delete your profile, saved NGOs, and donation history from this phone and cloud. Are you sure?") },
            confirmButton = {
                Button(
                    onClick = {
                        showDeleteConfirm = false
                        onDeleteAccount()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = DisasterRed)
                ) {
                    Text("Yes, Delete All")
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteConfirm = false }) { Text("Cancel") }
            }
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun NgoDashboardScreen(
    strings: AppStrings,
    myOwnedNgos: List<NgoOrganization>,
    isBusy: Boolean,
    onBack: () -> Unit,
    onSubmitNewNgo: (String, String, String, String, String, String, String, String, String, Boolean, Boolean, String, String) -> Unit,
    onPostVolunteerDrive: (NgoOrganization, String, String, String, String, Boolean) -> Unit,
    onPostCampaign: (NgoOrganization, String, String, Long, Boolean) -> Unit
) {
    val context = LocalContext.current
    var name by remember { mutableStateOf("") }
    var tagline by remember { mutableStateOf("") }
    var description by remember { mutableStateOf("") }
    var cause by remember { mutableStateOf("Education") }
    var city by remember { mutableStateOf("") }
    var state by remember { mutableStateOf("") }
    var pincode by remember { mutableStateOf("") }
    var regNo by remember { mutableStateOf("") }
    var darpanId by remember { mutableStateOf("") }
    var has12A by remember { mutableStateOf(true) }
    var has80G by remember { mutableStateOf(true) }
    var phone by remember { mutableStateOf("") }
    var needsCsv by remember { mutableStateOf("Notebooks, Rice 100kg, First-aid kits") }

    // Post Volunteer or Campaign quick form
    var volTitle by remember { mutableStateOf("") }
    var volSchedule by remember { mutableStateOf("Saturday, 9 AM - 12 PM") }
    var campTitle by remember { mutableStateOf("") }
    var campGoal by remember { mutableStateOf("50000") }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onBack, modifier = Modifier.size(48.dp)) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                }
                Text("NGO Dashboard", style = MaterialTheme.typography.titleLarge)
            }
            ScreenHelpButton(
                screenTitle = "NGO Dashboard",
                plainExplanation = "Register your NGO with registration and Darpan details for Admin verification. Track monthly donation graphs, compliance dates, and post volunteer drives.",
                dialogTitle = strings.helpDialogTitle,
                closeLabel = strings.closeBtn
            )
        }

        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Donation Graph & Compliance Card
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Donation Graph (Last 6 Months)", style = MaterialTheme.typography.titleMedium)
                    SimpleDonationBarChart(
                        monthlyValues = listOf(
                            "Jun" to 42000L,
                            "Jul" to 58000L,
                            "Aug" to 74000L,
                            "Sep" to 61000L,
                            "Oct" to 89000L,
                            "Nov" to 112000L
                        )
                    )
                    Text("Compliance Reminders:", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.primary)
                    Text("• 80G & 12A Renewal: Valid till Mar 2027 ✓\n• Annual ITR-7 & Audit Upload: Due 31 Oct", style = MaterialTheme.typography.bodySmall)
                    OutlinedButton(
                        onClick = {
                            val csv = "Month,Donations_INR\nJun,42000\nJul,58000\nAug,74000\nSep,61000\nOct,89000\nNov,112000"
                            val intent = Intent(Intent.ACTION_SEND).apply {
                                type = "text/plain"
                                putExtra(Intent.EXTRA_TEXT, csv)
                            }
                            context.startActivity(Intent.createChooser(intent, "Export NGO Report CSV"))
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Default.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Download / Share Excel CSV Report")
                    }
                }
            }

            if (myOwnedNgos.isNotEmpty()) {
                Text("My Registered NGOs (${myOwnedNgos.size})", style = MaterialTheme.typography.titleLarge)
                myOwnedNgos.forEach { ngo ->
                    Card(
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)
                    ) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            VerifiedBadgePill(
                                verified = ngo.verifiedBadge,
                                text = "Status: ${ngo.approvalStatus.uppercase()}"
                            )
                            Text(ngo.name, style = MaterialTheme.typography.titleMedium)
                            Text("${ngo.city}, ${ngo.state} • Reg: ${ngo.registrationNumber}", style = MaterialTheme.typography.bodySmall)
                            if (ngo.approvalStatus == "approved") {
                                OutlinedTextField(value = volTitle, onValueChange = { volTitle = it }, label = { Text("New Volunteer Drive Title") }, modifier = Modifier.fillMaxWidth())
                                OutlinedTextField(value = volSchedule, onValueChange = { volSchedule = it }, label = { Text("Schedule") }, modifier = Modifier.fillMaxWidth())
                                Button(
                                    onClick = {
                                        if (volTitle.isNotBlank()) {
                                            onPostVolunteerDrive(ngo, volTitle, "Join our verified field drive.", "Field Help", volSchedule, false)
                                            volTitle = ""
                                        }
                                    },
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text("Post Volunteer Drive")
                                }
                                OutlinedTextField(value = campTitle, onValueChange = { campTitle = it }, label = { Text("New Campaign Title") }, modifier = Modifier.fillMaxWidth())
                                OutlinedTextField(value = campGoal, onValueChange = { campGoal = it.filter { c -> c.isDigit() } }, label = { Text("Goal (₹)") }, modifier = Modifier.fillMaxWidth())
                                Button(
                                    onClick = {
                                        if (campTitle.isNotBlank()) {
                                            onPostCampaign(ngo, campTitle, "Help us reach our monthly community target.", campGoal.toLongOrNull() ?: 50000L, true)
                                            campTitle = ""
                                        }
                                    },
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text("Publish Campaign")
                                }
                            }
                        }
                    }
                }
            }

            // Register New NGO Form
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Register Your NGO for Admin Verification", style = MaterialTheme.typography.titleMedium)
                    OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("NGO Name") }, singleLine = true, modifier = Modifier.fillMaxWidth().testTag("ngo_reg_name"))
                    OutlinedTextField(value = tagline, onValueChange = { tagline = it }, label = { Text("Short 1-line summary") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = description, onValueChange = { description = it }, label = { Text("How you help people") }, modifier = Modifier.fillMaxWidth())
                    Text("Primary Cause", style = MaterialTheme.typography.labelMedium)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        ALL_CAUSES.drop(1).take(8).forEach { c ->
                            FilterChip(selected = cause == c, onClick = { cause = c }, label = { Text(c) })
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(value = city, onValueChange = { city = it }, label = { Text("City") }, singleLine = true, modifier = Modifier.weight(1f))
                        OutlinedTextField(value = state, onValueChange = { state = it }, label = { Text("State") }, singleLine = true, modifier = Modifier.weight(1f))
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(value = pincode, onValueChange = { pincode = it.filter { ch -> ch.isDigit() }.take(6) }, label = { Text("Pincode") }, singleLine = true, modifier = Modifier.weight(1f))
                        OutlinedTextField(value = phone, onValueChange = { phone = it }, label = { Text("Phone") }, singleLine = true, modifier = Modifier.weight(1f))
                    }
                    OutlinedTextField(value = regNo, onValueChange = { regNo = it }, label = { Text("Trust / Society Registration No.") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = darpanId, onValueChange = { darpanId = it }, label = { Text("NGO Darpan ID") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = needsCsv, onValueChange = { needsCsv = it }, label = { Text("Monthly Needs (comma separated)") }, modifier = Modifier.fillMaxWidth())

                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Checkbox(checked = has12A, onCheckedChange = { has12A = it })
                        Text("12A Registered", style = MaterialTheme.typography.bodyMedium)
                        Spacer(Modifier.width(12.dp))
                        Checkbox(checked = has80G, onCheckedChange = { has80G = it })
                        Text("80G Tax Exempt", style = MaterialTheme.typography.bodyMedium)
                    }

                    BigPrimaryButton(
                        text = if (isBusy) "Submitting..." else "Submit NGO for Verification",
                        enabled = !isBusy && name.length >= 2 && city.length >= 2 && state.length >= 2,
                        onClick = {
                            onSubmitNewNgo(
                                name,
                                tagline.ifBlank { "Community support in $city" },
                                description.ifBlank { "$name serves communities in $city, $state." },
                                cause,
                                city,
                                state,
                                pincode.ifBlank { "560001" },
                                regNo.ifBlank { "REG/2026/001" },
                                darpanId.ifBlank { "IND/2026/0001" },
                                has12A,
                                has80G,
                                phone,
                                needsCsv
                            )
                            name = ""
                            tagline = ""
                            description = ""
                        },
                        testTag = "submit_ngo_button"
                    )
                }
            }
        }
    }
}

@Composable
fun AdminDashboardScreen(
    strings: AppStrings,
    totalNgosCount: Int,
    pendingNgos: List<NgoOrganization>,
    openReports: List<GrievanceReport>,
    onBack: () -> Unit,
    onReviewNgo: (String, Boolean) -> Unit,
    onResolveReport: (String) -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onBack, modifier = Modifier.size(48.dp)) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                }
                Text("Admin Dashboard", style = MaterialTheme.typography.titleLarge)
            }
            ScreenHelpButton(
                screenTitle = "Admin Dashboard",
                plainExplanation = "Review NGO registration documents, approve or reject pending NGOs, and resolve donor complaints to keep NGO Connect India 100% trustworthy.",
                dialogTitle = strings.helpDialogTitle,
                closeLabel = strings.closeBtn
            )
        }

        LazyColumn(
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text("Platform Overview", style = MaterialTheme.typography.titleMedium)
                        Text("Verified Active NGOs: $totalNgosCount", style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.primary)
                        Text("Pending NGO Checks: ${pendingNgos.size} • Open Reports: ${openReports.size}", style = MaterialTheme.typography.bodySmall)
                    }
                }
            }

            item {
                Text("Pending NGO Approvals (${pendingNgos.size})", style = MaterialTheme.typography.titleLarge)
            }
            if (pendingNgos.isEmpty()) {
                item {
                    Surface(
                        color = MaterialTheme.colorScheme.surface,
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("All submitted NGOs have been reviewed.", modifier = Modifier.padding(16.dp), style = MaterialTheme.typography.bodyMedium)
                    }
                }
            } else {
                items(pendingNgos, key = { it.id }) { ngo ->
                    Card(
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                    ) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(ngo.name, style = MaterialTheme.typography.titleMedium)
                            Text("${ngo.city}, ${ngo.state} • Reg: ${ngo.registrationNumber} • Darpan: ${ngo.darpanId}", style = MaterialTheme.typography.bodySmall)
                            Text("12A: ${ngo.has12A} • 80G: ${ngo.has80G}", style = MaterialTheme.typography.labelSmall)
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Button(onClick = { onReviewNgo(ngo.id, true) }, modifier = Modifier.weight(1f)) {
                                    Text("Approve & Verify")
                                }
                                OutlinedButton(
                                    onClick = { onReviewNgo(ngo.id, false) },
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Text("Reject", color = DisasterRed)
                                }
                            }
                        }
                    }
                }
            }

            item {
                Text("Complaints & Fraud Reports (${openReports.size})", style = MaterialTheme.typography.titleLarge)
            }
            if (openReports.isEmpty()) {
                item {
                    Surface(
                        color = MaterialTheme.colorScheme.surface,
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("No open complaints right now.", modifier = Modifier.padding(16.dp), style = MaterialTheme.typography.bodyMedium)
                    }
                }
            } else {
                items(openReports, key = { it.id }) { rep ->
                    Card(
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                    ) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(rep.targetNgoName, style = MaterialTheme.typography.titleMedium)
                            Text("Reason: ${rep.reason}", style = MaterialTheme.typography.labelMedium, color = DisasterRed)
                            Text(rep.details, style = MaterialTheme.typography.bodySmall)
                            Button(onClick = { onResolveReport(rep.id) }, modifier = Modifier.fillMaxWidth()) {
                                Text("Mark Resolved")
                            }
                        }
                    }
                }
            }
        }
    }
}
