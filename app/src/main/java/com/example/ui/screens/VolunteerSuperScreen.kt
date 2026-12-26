package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.QrCode2
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.model.VolunteerProfileRecord
import com.example.data.seed.AppStrings
import com.example.ui.components.PdfAndCsvExporter
import com.example.ui.components.ScreenHelpButton
import com.example.ui.components.SimpleQrPatternBox
import com.example.ui.theme.UrgentAmber

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun VolunteerSuperScreen(
    strings: AppStrings,
    defaultName: String,
    myProfile: VolunteerProfileRecord?,
    leaderboard: List<VolunteerProfileRecord>,
    isBusy: Boolean,
    onBack: () -> Unit,
    onSaveProfile: (String, String, List<String>, Long, List<String>, Boolean) -> Unit,
    onCheckIn: (String) -> Unit,
    onCheckOut: (Long) -> Unit,
    onNotify: (String) -> Unit
) {
    val context = LocalContext.current
    var activeTab by remember { mutableIntStateOf(0) }

    var fullName by remember(myProfile) { mutableStateOf(myProfile?.fullName?.ifBlank { defaultName } ?: defaultName) }
    var city by remember(myProfile) { mutableStateOf(myProfile?.city?.ifBlank { "Bengaluru" } ?: "Bengaluru") }
    var experienceYears by remember(myProfile) { mutableStateOf((myProfile?.experienceYears ?: 1L).toString()) }
    var emergencyToggle by remember(myProfile) { mutableStateOf(myProfile?.emergencyAvailable ?: false) }
    var selectedSkills by remember(myProfile) {
        mutableStateOf((myProfile?.skills ?: listOf("Food Distribution", "Teaching")).toSet())
    }
    var selectedDays by remember(myProfile) {
        mutableStateOf((myProfile?.availabilityDays ?: listOf("Saturday", "Sunday")).toSet())
    }
    var checkInTask by remember { mutableStateOf("Morning Community Kitchen Shift") }
    var hoursToLog by remember { mutableStateOf("3") }

    val skillChoices = listOf(
        "Teaching", "Food Distribution", "First Aid", "Cooking", "Medical Support",
        "Translation", "Computer Training", "Childcare", "Elder Care", "Animal Care", "Driving", "Event Management"
    )
    val weekDays = listOf("Mon", "Tue", "Wed", "Thu", "Fri", "Saturday", "Sunday")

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
                Text("Volunteer System & ID", style = MaterialTheme.typography.titleLarge)
            }
            ScreenHelpButton(
                screenTitle = "Volunteer Management",
                plainExplanation = "View your Digital Volunteer ID with QR code, set your skills and availability calendar, check in/out of tasks to track service hours, download PDF certificates, and view the community leaderboard.",
                dialogTitle = strings.helpDialogTitle,
                closeLabel = strings.closeBtn
            )
        }

        TabRow(selectedTabIndex = activeTab) {
            Tab(selected = activeTab == 0, onClick = { activeTab = 0 }, text = { Text("ID & QR") }, modifier = Modifier.testTag("vol_tab_id"))
            Tab(selected = activeTab == 1, onClick = { activeTab = 1 }, text = { Text("Profile & Days") }, modifier = Modifier.testTag("vol_tab_profile"))
            Tab(selected = activeTab == 2, onClick = { activeTab = 2 }, text = { Text("Leaderboard") }, modifier = Modifier.testTag("vol_tab_board"))
        }

        LazyColumn(
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            if (activeTab == 0) {
                // Digital Volunteer ID Card with QR
                item {
                    val code = myProfile?.volunteerCode?.ifBlank { "NCI-VOL-PENDING" } ?: "NCI-VOL-NEW"
                    val hours = myProfile?.hoursLogged ?: 0L
                    val tier = myProfile?.badgeTier ?: "Bronze"
                    Card(
                        shape = RoundedCornerShape(20.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
                        border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary),
                        modifier = Modifier.fillMaxWidth().testTag("digital_volunteer_id_card")
                    ) {
                        Column(
                            modifier = Modifier.padding(18.dp).fillMaxWidth(),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Default.VerifiedUser, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                Spacer(Modifier.width(6.dp))
                                Text("NGO CONNECT INDIA • VOLUNTEER ID", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                            }
                            Text(fullName, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                            Text("ID: $code • $city", style = MaterialTheme.typography.bodyMedium)
                            SimpleQrPatternBox(seedText = "VOL|$code|$fullName|$hours")
                            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                Surface(shape = RoundedCornerShape(10.dp), color = MaterialTheme.colorScheme.surface) {
                                    Text("Tier: $tier", modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp), fontWeight = FontWeight.Bold)
                                }
                                Surface(shape = RoundedCornerShape(10.dp), color = MaterialTheme.colorScheme.surface) {
                                    Text("$hours Service Hrs", modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp), color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
                                }
                            }
                            if (myProfile?.rescueTrainedVerified == true) {
                                Text("Admin-Certified Rescue Volunteer ✓", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                            }
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                (myProfile?.badges ?: listOf("Verified Member")).forEach { badge ->
                                    Surface(shape = RoundedCornerShape(50), color = UrgentAmber.copy(alpha = 0.2f)) {
                                        Text(badge, modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp), style = MaterialTheme.typography.labelSmall)
                                    }
                                }
                            }
                        }
                    }
                }

                // QR Check-In / Check-Out Attendance
                item {
                    Card(
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                    ) {
                        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Default.QrCode2, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                Spacer(Modifier.width(8.dp))
                                Text("QR Attendance Check-In & Check-Out", style = MaterialTheme.typography.titleMedium)
                            }
                            if (!myProfile?.activeCheckInTask.isNullOrBlank()) {
                                Surface(color = MaterialTheme.colorScheme.primaryContainer, shape = RoundedCornerShape(10.dp), modifier = Modifier.fillMaxWidth()) {
                                    Text("Currently Checked In: ${myProfile?.activeCheckInTask}", modifier = Modifier.padding(10.dp), style = MaterialTheme.typography.bodyMedium)
                                }
                                OutlinedTextField(
                                    value = hoursToLog,
                                    onValueChange = { hoursToLog = it.filter { c -> c.isDigit() }.take(2) },
                                    label = { Text("Hours Completed for Check-Out") },
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth()
                                )
                                Button(
                                    onClick = { onCheckOut((hoursToLog.toLongOrNull() ?: 2L).coerceIn(1L, 16L)) },
                                    modifier = Modifier.fillMaxWidth().height(50.dp).testTag("vol_checkout_btn")
                                ) {
                                    Text("Complete Check-Out & Credit Hours")
                                }
                            } else {
                                OutlinedTextField(
                                    value = checkInTask,
                                    onValueChange = { checkInTask = it },
                                    label = { Text("Activity / Event QR Code or Shift Title") },
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth()
                                )
                                Button(
                                    onClick = { if (checkInTask.isNotBlank()) onCheckIn(checkInTask) },
                                    modifier = Modifier.fillMaxWidth().height(50.dp).testTag("vol_checkin_btn")
                                ) {
                                    Text("QR Check-In to Shift")
                                }
                            }
                        }
                    }
                }

                // Downloadable PDF Certificate
                item {
                    OutlinedButton(
                        onClick = {
                            val code = myProfile?.volunteerCode?.ifBlank { "NCI-VOL-001" } ?: "NCI-VOL-001"
                            val hours = myProfile?.hoursLogged ?: 0L
                            val tier = myProfile?.badgeTier ?: "Bronze"
                            val res = PdfAndCsvExporter.generateVolunteerCertificatePdf(
                                context = context,
                                volunteerName = fullName,
                                volunteerCode = code,
                                hoursLogged = hours,
                                badgeTier = tier
                            )
                            res.onSuccess { file ->
                                onNotify("PDF Certificate generated: ${file.name}")
                                PdfAndCsvExporter.shareTextReport(
                                    context,
                                    "Volunteer Certificate - $fullName",
                                    "NGO Connect India Verified Volunteer Certificate\nName: $fullName\nVolunteer ID: $code\nService Hours: $hours\nRecognition Tier: $tier\nQR Verification: QR-$code-$hours\nPDF saved at: ${file.name}"
                                )
                            }.onFailure {
                                onNotify(it.localizedMessage ?: "Could not create PDF certificate.")
                            }
                        },
                        modifier = Modifier.fillMaxWidth().height(52.dp).testTag("download_pdf_certificate_btn"),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Icon(Icons.Default.PictureAsPdf, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text("Generate & Share PDF Certificate")
                    }
                }
            } else if (activeTab == 1) {
                item {
                    Card(
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                    ) {
                        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Text("Volunteer Profile & Availability Calendar", style = MaterialTheme.typography.titleMedium)
                            OutlinedTextField(value = fullName, onValueChange = { fullName = it }, label = { Text("Full Name") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedTextField(value = city, onValueChange = { city = it }, label = { Text("City") }, singleLine = true, modifier = Modifier.weight(1f))
                                OutlinedTextField(value = experienceYears, onValueChange = { experienceYears = it.filter { c -> c.isDigit() }.take(2) }, label = { Text("Exp (Yrs)") }, singleLine = true, modifier = Modifier.weight(0.6f))
                            }
                            Text("Select Your Skills", style = MaterialTheme.typography.labelLarge)
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                skillChoices.forEach { sk ->
                                    val sel = sk in selectedSkills
                                    FilterChip(
                                        selected = sel,
                                        onClick = { selectedSkills = if (sel) selectedSkills - sk else selectedSkills + sk },
                                        label = { Text(sk) }
                                    )
                                }
                            }
                            Text("Weekly Availability Calendar", style = MaterialTheme.typography.labelLarge)
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                weekDays.forEach { day ->
                                    val sel = day in selectedDays
                                    FilterChip(
                                        selected = sel,
                                        onClick = { selectedDays = if (sel) selectedDays - day else selectedDays + day },
                                        label = { Text(day) }
                                    )
                                }
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("Emergency Volunteer Availability", style = MaterialTheme.typography.titleSmall)
                                    Text("Allow coordinators to contact you for safe disaster relief", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                Switch(checked = emergencyToggle, onCheckedChange = { emergencyToggle = it })
                            }
                            Button(
                                onClick = {
                                    onSaveProfile(
                                        fullName,
                                        city,
                                        selectedSkills.toList(),
                                        experienceYears.toLongOrNull() ?: 0L,
                                        selectedDays.toList(),
                                        emergencyToggle
                                    )
                                },
                                enabled = !isBusy && fullName.isNotBlank(),
                                modifier = Modifier.fillMaxWidth().height(52.dp).testTag("save_volunteer_profile_btn")
                            ) {
                                Text(if (isBusy) "Saving..." else "Save Volunteer Profile & Digital ID")
                            }
                        }
                    }
                }
            } else {
                item {
                    Text("Volunteer Leaderboard & Recognition", style = MaterialTheme.typography.titleLarge)
                }
                if (leaderboard.isEmpty()) {
                    item {
                        Text("Save your Volunteer Profile and log service hours to appear on the community leaderboard!", style = MaterialTheme.typography.bodyMedium)
                    }
                } else {
                    itemsIndexed(leaderboard, key = { _, v -> v.id.ifBlank { v.userId } }) { idx, vol ->
                        Card(
                            shape = RoundedCornerShape(14.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(14.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                                    Icon(Icons.Default.EmojiEvents, contentDescription = null, tint = if (idx == 0) UrgentAmber else MaterialTheme.colorScheme.primary)
                                    Spacer(Modifier.width(10.dp))
                                    Column {
                                        Text("#${idx + 1} ${vol.fullName}", style = MaterialTheme.typography.titleMedium)
                                        Text("${vol.city} • ${vol.badgeTier} Tier • ${vol.completedTasksCount} tasks", style = MaterialTheme.typography.bodySmall)
                                    }
                                }
                                Text("${vol.hoursLogged} hrs", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }
        }
    }
}
