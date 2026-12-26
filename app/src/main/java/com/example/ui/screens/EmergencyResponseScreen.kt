package com.example.ui.screens

import android.Manifest
import android.annotation.SuppressLint
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AddPhotoAlternate
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Warning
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
import androidx.core.content.ContextCompat
import com.example.data.model.EMERGENCY_CATEGORIES
import com.example.data.model.EMERGENCY_VOLUNTEER_SKILLS
import com.example.data.model.EmergencyIncidentRecord
import com.example.data.model.EmergencyVolunteerReg
import com.example.data.seed.AppStrings
import com.example.google.GoogleEcosystemIntents
import com.example.ui.components.ScreenHelpButton
import com.example.ui.theme.DisasterRed
import com.example.ui.theme.DisasterRedBg
import com.google.android.gms.location.LocationServices

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun EmergencyResponseScreen(
    strings: AppStrings,
    defaultName: String,
    emergencies: List<EmergencyIncidentRecord>,
    myEmergencyReg: EmergencyVolunteerReg?,
    userLocation: Pair<Double, Double>?,
    isAdmin: Boolean,
    isBusy: Boolean,
    onLocationResolved: (Double, Double) -> Unit,
    onBack: () -> Unit,
    onReportEmergency: (String, String, String, String, String, Boolean, Double, Double, String, Boolean, Boolean, String, String, Boolean, String) -> Unit,
    onRegisterEmergencyVolunteer: (String, String, String, List<String>, String, Boolean) -> Unit,
    onAdminUpdateEmergency: (String, String, String) -> Unit
) {
    val context = LocalContext.current
    var activeTab by remember { mutableIntStateOf(0) }

    // Incident reporting state
    var category by remember { mutableStateOf(EMERGENCY_CATEGORIES.first()) }
    var title by remember { mutableStateOf("") }
    var description by remember { mutableStateOf("") }
    var city by remember { mutableStateOf("Bengaluru") }
    var address by remember { mutableStateOf("") }
    var reliefNeeds by remember { mutableStateOf("Drinking water, dry food, blankets") }
    var shelterInfo by remember { mutableStateOf("Nearest Government School / Community Hall") }
    var locationConsent by remember { mutableStateOf(false) }
    var hazardousRescue by remember { mutableStateOf(false) }
    var vehicleNeeded by remember { mutableStateOf(false) }
    var photoName by remember { mutableStateOf("") }

    // Emergency volunteer registration state
    var volName by remember(myEmergencyReg) { mutableStateOf(myEmergencyReg?.fullName?.ifBlank { defaultName } ?: defaultName) }
    var volCity by remember(myEmergencyReg) { mutableStateOf(myEmergencyReg?.city?.ifBlank { "Bengaluru" } ?: "Bengaluru") }
    var volPhone by remember(myEmergencyReg) { mutableStateOf(myEmergencyReg?.phone ?: "") }
    var certInfo by remember(myEmergencyReg) { mutableStateOf(myEmergencyReg?.rescueTrainingCertInfo ?: "") }
    var selectedSkills by remember(myEmergencyReg) {
        mutableStateOf((myEmergencyReg?.selectedSkills ?: listOf("Food distribution", "First aid")).toSet())
    }

    @SuppressLint("MissingPermission")
    fun fetchGpsIfPermitted() {
        val hasPerm = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED ||
            ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED
        if (hasPerm) {
            LocationServices.getFusedLocationProviderClient(context).lastLocation.addOnSuccessListener { loc ->
                if (loc != null) onLocationResolved(loc.latitude, loc.longitude)
            }
        }
    }

    val locPermLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { grants ->
        if (grants.values.any { it }) {
            locationConsent = true
            fetchGpsIfPermitted()
        }
    }

    val photoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) photoName = uri.lastPathSegment ?: "emergency_photo.jpg"
    }

    fun dial(num: String) {
        context.startActivity(Intent(Intent.ACTION_DIAL, Uri.parse("tel:$num")))
    }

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
                Text("Emergency Response Centre", style = MaterialTheme.typography.titleLarge, color = DisasterRed)
            }
            ScreenHelpButton(
                screenTitle = "Emergency & Disaster Centre",
                plainExplanation = "Call official 112 / 108 / 101 / 1078 emergency lines immediately in life-threatening danger. Report disasters with explicit GPS consent, track live relief operations, or register as an emergency volunteer (hazardous rescue strictly requires Admin verification).",
                dialogTitle = strings.helpDialogTitle,
                closeLabel = strings.closeBtn
            )
        }

        TabRow(selectedTabIndex = activeTab) {
            Tab(selected = activeTab == 0, onClick = { activeTab = 0 }, text = { Text("SOS & Report") }, modifier = Modifier.testTag("em_tab_sos"))
            Tab(selected = activeTab == 1, onClick = { activeTab = 1 }, text = { Text("Live Ops (${emergencies.size})") }, modifier = Modifier.testTag("em_tab_ops"))
            Tab(selected = activeTab == 2, onClick = { activeTab = 2 }, text = { Text("Rescue Reg") }, modifier = Modifier.testTag("em_tab_vol"))
        }

        LazyColumn(
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Mandatory Official Escalation & Safety Banner
            item {
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = DisasterRedBg),
                    border = BorderStroke(1.5.dp, DisasterRed)
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.Warning, contentDescription = null, tint = DisasterRed)
                            Spacer(Modifier.width(8.dp))
                            Text("Official Emergency Escalation (Life Safety First)", style = MaterialTheme.typography.titleSmall, color = DisasterRed, fontWeight = FontWeight.Bold)
                        }
                        Text(
                            "For active fire, flood rescue, severe injury, or life-threatening danger, always call official government responders first. Only Admin-verified rescue-trained volunteers may enter hazardous zones.",
                            style = MaterialTheme.typography.bodySmall
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Button(
                                onClick = { dial("112") },
                                colors = ButtonDefaults.buttonColors(containerColor = DisasterRed),
                                modifier = Modifier.weight(1f).testTag("sos_dial_112_btn")
                            ) {
                                Icon(Icons.Default.Call, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("112 SOS")
                            }
                            OutlinedButton(onClick = { dial("108") }, modifier = Modifier.weight(1f)) { Text("108 Med") }
                            OutlinedButton(onClick = { dial("101") }, modifier = Modifier.weight(1f)) { Text("101 Fire") }
                        }
                    }
                }
            }

            if (activeTab == 0) {
                item {
                    Card(
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                    ) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text("Log Emergency Help Request", style = MaterialTheme.typography.titleMedium)
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                EMERGENCY_CATEGORIES.forEach { cat ->
                                    FilterChip(selected = category == cat, onClick = { category = cat }, label = { Text(cat) })
                                }
                            }
                            OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Emergency Headline") }, singleLine = true, modifier = Modifier.fillMaxWidth().testTag("emergency_title_input"))
                            OutlinedTextField(value = description, onValueChange = { description = it }, label = { Text("Situation Details & People Affected") }, modifier = Modifier.fillMaxWidth())
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedTextField(value = city, onValueChange = { city = it }, label = { Text("City / District") }, singleLine = true, modifier = Modifier.weight(1f))
                                OutlinedTextField(value = address, onValueChange = { address = it }, label = { Text("Landmark / Area") }, singleLine = true, modifier = Modifier.weight(1f))
                            }
                            OutlinedTextField(value = reliefNeeds, onValueChange = { reliefNeeds = it }, label = { Text("Food, Water & Relief Materials Needed") }, modifier = Modifier.fillMaxWidth())
                            OutlinedTextField(value = shelterInfo, onValueChange = { shelterInfo = it }, label = { Text("Nearby Shelter Location") }, singleLine = true, modifier = Modifier.fillMaxWidth())

                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Checkbox(
                                    checked = locationConsent,
                                    onCheckedChange = { checked ->
                                        if (checked) {
                                            locPermLauncher.launch(arrayOf(Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION))
                                        } else {
                                            locationConsent = false
                                        }
                                    }
                                )
                                Text(
                                    text = if (locationConsent && userLocation != null) {
                                        "Explicit GPS Consent Granted (${"%.4f".format(userLocation.first)}, ${"%.4f".format(userLocation.second)})"
                                    } else {
                                        "Share my live GPS location (explicit consent)"
                                    },
                                    style = MaterialTheme.typography.bodySmall
                                )
                            }
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Checkbox(checked = hazardousRescue, onCheckedChange = { hazardousRescue = it })
                                Text("Hazardous rescue needed (trained & certified responders only)", style = MaterialTheme.typography.bodySmall)
                            }
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Checkbox(checked = vehicleNeeded, onCheckedChange = { vehicleNeeded = it })
                                Text("Emergency vehicle / ambulance support required", style = MaterialTheme.typography.bodySmall)
                            }
                            OutlinedButton(
                                onClick = { photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Icon(Icons.Default.AddPhotoAlternate, contentDescription = null)
                                Spacer(Modifier.width(6.dp))
                                Text(if (photoName.isBlank()) "Attach Emergency Photo" else "Attached: $photoName")
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Button(
                                    onClick = {
                                        val lat = if (locationConsent) (userLocation?.first ?: 0.0) else 0.0
                                        val lng = if (locationConsent) (userLocation?.second ?: 0.0) else 0.0
                                        onReportEmergency(
                                            category,
                                            title.ifBlank { "SOS: $category in $city" },
                                            description.ifBlank { "Immediate emergency assistance requested." },
                                            city, address, locationConsent, lat, lng,
                                            "critical", true, hazardousRescue, reliefNeeds, shelterInfo, vehicleNeeded, photoName
                                        )
                                        title = ""; description = ""; photoName = ""
                                    },
                                    enabled = !isBusy,
                                    colors = ButtonDefaults.buttonColors(containerColor = DisasterRed),
                                    modifier = Modifier.weight(1f).height(50.dp).testTag("submit_sos_btn")
                                ) {
                                    Text("Send SOS Alert")
                                }
                                OutlinedButton(
                                    onClick = {
                                        if (title.length >= 2) {
                                            val lat = if (locationConsent) (userLocation?.first ?: 0.0) else 0.0
                                            val lng = if (locationConsent) (userLocation?.second ?: 0.0) else 0.0
                                            onReportEmergency(
                                                category, title, description, city, address,
                                                locationConsent, lat, lng, "high", false,
                                                hazardousRescue, reliefNeeds, shelterInfo, vehicleNeeded, photoName
                                            )
                                            title = ""; description = ""; photoName = ""
                                        }
                                    },
                                    enabled = !isBusy && title.length >= 2,
                                    modifier = Modifier.weight(1f).height(50.dp)
                                ) {
                                    Text("Log Request")
                                }
                            }
                        }
                    }
                }
            } else if (activeTab == 1) {
                if (emergencies.isEmpty()) {
                    item { Text("No active emergency incidents logged right now.", style = MaterialTheme.typography.bodyMedium) }
                } else {
                    items(emergencies, key = { it.id }) { em ->
                        Card(
                            shape = RoundedCornerShape(14.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            border = BorderStroke(1.2.dp, if (em.sosTriggered) DisasterRed else MaterialTheme.colorScheme.outline)
                        ) {
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text("${em.category} • ${em.city}", style = MaterialTheme.typography.labelLarge, color = DisasterRed)
                                    Text(em.status.uppercase(), style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                                }
                                Text(em.title, style = MaterialTheme.typography.titleMedium)
                                Text(em.description, style = MaterialTheme.typography.bodySmall)
                                Text("Relief Needed: ${em.reliefRequirements}", style = MaterialTheme.typography.labelMedium)
                                Text("Shelter: ${em.shelterLocation}", style = MaterialTheme.typography.labelSmall)
                                if (em.hazardousRescueRequired) {
                                    Surface(color = DisasterRedBg, shape = RoundedCornerShape(8.dp)) {
                                        Text("HAZARDOUS RESCUE: Only certified rescue teams & 112/NDRF permitted.", modifier = Modifier.padding(8.dp), style = MaterialTheme.typography.labelSmall, color = DisasterRed)
                                    }
                                }
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    OutlinedButton(
                                        onClick = {
                                            GoogleEcosystemIntents.openMapsNearbySearch(context, "${em.shelterLocation} ${em.city}")
                                        },
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Icon(Icons.Default.LocationOn, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text("Maps Shelter")
                                    }
                                    if (isAdmin) {
                                        Button(
                                            onClick = {
                                                val next = when (em.status) {
                                                    "reported" -> "verified"
                                                    "verified" -> "deployed"
                                                    else -> "resolved"
                                                }
                                                onAdminUpdateEmergency(em.id, next, em.shelterLocation)
                                            },
                                            modifier = Modifier.weight(1f)
                                        ) {
                                            Text("Next Stage")
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            } else {
                // Emergency Volunteer Registration Form (10 Skills + Safety Policy)
                item {
                    Card(
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                    ) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Text("Emergency Volunteer Registration", style = MaterialTheme.typography.titleMedium)
                            myEmergencyReg?.let { reg ->
                                Surface(color = MaterialTheme.colorScheme.primaryContainer, shape = RoundedCornerShape(10.dp), modifier = Modifier.fillMaxWidth()) {
                                    Text("Verification Status: ${reg.verificationStatus.uppercase()}", modifier = Modifier.padding(10.dp), fontWeight = FontWeight.Bold)
                                }
                            }
                            OutlinedTextField(value = volName, onValueChange = { volName = it }, label = { Text("Full Name") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedTextField(value = volCity, onValueChange = { volCity = it }, label = { Text("City") }, singleLine = true, modifier = Modifier.weight(1f))
                                OutlinedTextField(value = volPhone, onValueChange = { volPhone = it }, label = { Text("Mobile Number") }, singleLine = true, modifier = Modifier.weight(1f))
                            }
                            Text("Select Emergency Skills (10 Categories)", style = MaterialTheme.typography.labelLarge)
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                EMERGENCY_VOLUNTEER_SKILLS.forEach { sk ->
                                    val sel = sk in selectedSkills
                                    FilterChip(
                                        selected = sel,
                                        onClick = { selectedSkills = if (sel) selectedSkills - sk else selectedSkills + sk },
                                        label = { Text(sk) }
                                    )
                                }
                            }
                            OutlinedTextField(
                                value = certInfo,
                                onValueChange = { certInfo = it },
                                label = { Text("Rescue / First-Aid Training Certificate Details (Required for hazardous rescue)") },
                                modifier = Modifier.fillMaxWidth()
                            )
                            Button(
                                onClick = {
                                    onRegisterEmergencyVolunteer(volName, volCity, volPhone, selectedSkills.toList(), certInfo, true)
                                },
                                enabled = !isBusy && volName.isNotBlank() && selectedSkills.isNotEmpty(),
                                modifier = Modifier.fillMaxWidth().height(50.dp).testTag("submit_emergency_vol_btn")
                            ) {
                                Text("Submit for Coordinator Verification")
                            }
                        }
                    }
                }
            }
        }
    }
}
