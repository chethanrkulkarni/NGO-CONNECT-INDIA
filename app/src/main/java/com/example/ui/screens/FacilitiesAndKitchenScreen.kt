package com.example.ui.screens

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
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.QrCode2
import androidx.compose.material3.AlertDialog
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
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.model.FACILITY_CATEGORIES
import com.example.data.model.FacilityActivityRecord
import com.example.data.model.KitchenScheduleRecord
import com.example.data.seed.AppStrings
import com.example.ui.components.ScreenHelpButton
import com.example.ui.components.SimpleQrPatternBox
import com.example.ui.theme.UrgentAmber

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun FacilitiesAndKitchenScreen(
    strings: AppStrings,
    currentUserId: String,
    isAdmin: Boolean,
    facilities: List<FacilityActivityRecord>,
    kitchenSchedules: List<KitchenScheduleRecord>,
    isBusy: Boolean,
    onBack: () -> Unit,
    onCreateFacility: (String, String, String, String, Long, String, String) -> Unit,
    onJoinFacility: (String) -> Unit,
    onUpdateFacilityStatus: (String, String, Boolean, String) -> Unit,
    onCreateKitchen: (String, String, String, Long, String, String, Long) -> Unit,
    onJoinKitchenCook: (String) -> Unit,
    onLogKitchenReport: (String, Long, Double) -> Unit
) {
    var activeTab by remember { mutableIntStateOf(0) }

    // Facility creation state
    var selectedCategory by remember { mutableStateOf(FACILITY_CATEGORIES.first()) }
    var facTitle by remember { mutableStateOf("") }
    var facDesc by remember { mutableStateOf("") }
    var facSchedule by remember { mutableStateOf("Tomorrow, 8:00 AM - 11:00 AM") }
    var facVolunteersReq by remember { mutableStateOf("6") }
    var attachedPhotoName by remember { mutableStateOf("") }

    // Zero-permission Android Photo Picker for completion/activity photos
    val photoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            attachedPhotoName = uri.lastPathSegment ?: "facility_photo.jpg"
        }
    }

    // Kitchen creation state
    var mealType by remember { mutableStateOf("Lunch") }
    var mealDate by remember { mutableStateOf("Today, 12:30 PM") }
    var menuSummary by remember { mutableStateOf("Rice, Sambar, Dal, Mixed Veg & Buttermilk") }
    var plannedServings by remember { mutableStateOf("250") }
    var groceryNotes by remember { mutableStateOf("Rice 50kg, Toor Dal 15kg, Oil 10L") }
    var expiryAlert by remember { mutableStateOf("Fresh vegetables — use within 2 days") }
    var expenseInr by remember { mutableStateOf("4500") }
    var qrTokenSchedule by remember { mutableStateOf<KitchenScheduleRecord?>(null) }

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
                Text("NGO Facilities & Kitchen", style = MaterialTheme.typography.titleLarge)
            }
            ScreenHelpButton(
                screenTitle = "Facilities & Community Kitchen",
                plainExplanation = "Manage all 21 daily NGO facility activities (cooking, cleaning, rooms, library, childcare, senior care, medical room, maintenance) and Community Kitchen schedules with QR meal tokens, grocery expiry alerts, and wastage logs.",
                dialogTitle = strings.helpDialogTitle,
                closeLabel = strings.closeBtn
            )
        }

        TabRow(selectedTabIndex = activeTab) {
            Tab(selected = activeTab == 0, onClick = { activeTab = 0 }, text = { Text("Facilities (21)") }, modifier = Modifier.testTag("tab_facilities"))
            Tab(selected = activeTab == 1, onClick = { activeTab = 1 }, text = { Text("Community Kitchen") }, modifier = Modifier.testTag("tab_kitchen"))
        }

        LazyColumn(
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (activeTab == 0) {
                item {
                    Card(
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                    ) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text("Schedule NGO Facility Activity", style = MaterialTheme.typography.titleMedium)
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                FACILITY_CATEGORIES.forEach { cat ->
                                    FilterChip(
                                        selected = selectedCategory == cat,
                                        onClick = { selectedCategory = cat },
                                        label = { Text(cat) }
                                    )
                                }
                            }
                            OutlinedTextField(value = facTitle, onValueChange = { facTitle = it }, label = { Text("Task Title") }, singleLine = true, modifier = Modifier.fillMaxWidth().testTag("facility_title_input"))
                            OutlinedTextField(value = facDesc, onValueChange = { facDesc = it }, label = { Text("Task Description & Checklist") }, modifier = Modifier.fillMaxWidth())
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedTextField(value = facSchedule, onValueChange = { facSchedule = it }, label = { Text("Date & Time") }, singleLine = true, modifier = Modifier.weight(1f))
                                OutlinedTextField(value = facVolunteersReq, onValueChange = { facVolunteersReq = it.filter { c -> c.isDigit() }.take(3) }, label = { Text("Vols Needed") }, singleLine = true, modifier = Modifier.weight(0.55f))
                            }
                            OutlinedButton(
                                onClick = {
                                    photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                                },
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Icon(Icons.Default.AddPhotoAlternate, contentDescription = null)
                                Spacer(Modifier.width(6.dp))
                                Text(if (attachedPhotoName.isBlank()) "Attach Photo (Android Photo Picker)" else "Photo: $attachedPhotoName")
                            }
                            Button(
                                onClick = {
                                    if (facTitle.length >= 2) {
                                        onCreateFacility(
                                            selectedCategory,
                                            facTitle,
                                            facDesc.ifBlank { "Daily NGO facility shift for $selectedCategory." },
                                            facSchedule,
                                            facVolunteersReq.toLongOrNull() ?: 5L,
                                            "NGO Connect India Facility",
                                            attachedPhotoName
                                        )
                                        facTitle = ""
                                        facDesc = ""
                                        attachedPhotoName = ""
                                    }
                                },
                                enabled = !isBusy && facTitle.length >= 2,
                                modifier = Modifier.fillMaxWidth().height(48.dp).testTag("create_facility_btn")
                            ) {
                                Text("Publish Facility Activity")
                            }
                        }
                    }
                }

                item {
                    Text("Active Facility Shifts (${facilities.size})", style = MaterialTheme.typography.titleMedium)
                }

                items(facilities, key = { it.id }) { fac ->
                    val joined = currentUserId in fac.registeredUids
                    Card(
                        shape = RoundedCornerShape(14.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                    ) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text(fac.facilityCategory, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                                Text(fac.taskStatus.uppercase(), style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                            }
                            Text(fac.title, style = MaterialTheme.typography.titleMedium)
                            Text(fac.description, style = MaterialTheme.typography.bodySmall)
                            Text("${fac.scheduleDateTime} • Volunteers: ${fac.registeredUids.size}/${fac.volunteersRequired}", style = MaterialTheme.typography.labelMedium)
                            if (fac.coordinatorApproved) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Default.CheckCircle, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("Coordinator Approved", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                                }
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                if (!joined) {
                                    Button(onClick = { onJoinFacility(fac.id) }, modifier = Modifier.weight(1f)) {
                                        Text("Register Volunteer")
                                    }
                                }
                                if (isAdmin || fac.creatorUid == currentUserId) {
                                    OutlinedButton(
                                        onClick = {
                                            val next = if (fac.taskStatus == "scheduled") "in_progress" else "completed"
                                            onUpdateFacilityStatus(fac.id, next, isAdmin || fac.coordinatorApproved, "Updated on shift")
                                        },
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Text(if (fac.taskStatus == "completed") "Approve" else "Advance Status")
                                    }
                                }
                            }
                        }
                    }
                }
            } else {
                // COMMUNITY KITCHEN & FOOD MANAGEMENT
                item {
                    Card(
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                    ) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text("Plan Daily Community Kitchen Meal", style = MaterialTheme.typography.titleMedium)
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                listOf("Breakfast", "Lunch", "Dinner").forEach { mt ->
                                    FilterChip(selected = mealType == mt, onClick = { mealType = mt }, label = { Text(mt) })
                                }
                            }
                            OutlinedTextField(value = mealDate, onValueChange = { mealDate = it }, label = { Text("Date & Serving Time") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                            OutlinedTextField(value = menuSummary, onValueChange = { menuSummary = it }, label = { Text("Meal Menu & Nutrition Plan") }, modifier = Modifier.fillMaxWidth())
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedTextField(value = plannedServings, onValueChange = { plannedServings = it.filter { c -> c.isDigit() } }, label = { Text("Planned Meals") }, singleLine = true, modifier = Modifier.weight(1f))
                                OutlinedTextField(value = expenseInr, onValueChange = { expenseInr = it.filter { c -> c.isDigit() } }, label = { Text("Budget (₹)") }, singleLine = true, modifier = Modifier.weight(1f))
                            }
                            OutlinedTextField(value = groceryNotes, onValueChange = { groceryNotes = it }, label = { Text("Grocery Inventory & Donations") }, modifier = Modifier.fillMaxWidth())
                            OutlinedTextField(value = expiryAlert, onValueChange = { expiryAlert = it }, label = { Text("Food Expiry & Redistribution Alert") }, modifier = Modifier.fillMaxWidth())
                            Button(
                                onClick = {
                                    if (menuSummary.length >= 2) {
                                        onCreateKitchen(
                                            mealType,
                                            mealDate,
                                            menuSummary,
                                            plannedServings.toLongOrNull() ?: 200L,
                                            groceryNotes,
                                            expiryAlert,
                                            expenseInr.toLongOrNull() ?: 0L
                                        )
                                    }
                                },
                                enabled = !isBusy && menuSummary.length >= 2,
                                modifier = Modifier.fillMaxWidth().height(48.dp).testTag("create_kitchen_btn")
                            ) {
                                Text("Publish Kitchen Schedule & QR Meal Tokens")
                            }
                        }
                    }
                }

                items(kitchenSchedules, key = { it.id }) { sched ->
                    Card(
                        shape = RoundedCornerShape(14.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                    ) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text("${sched.mealType} • ${sched.scheduleDate}", style = MaterialTheme.typography.titleMedium)
                                Text("₹${sched.expenseInr}", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                            }
                            Text(sched.menuSummary, style = MaterialTheme.typography.bodySmall)
                            Text("Served: ${sched.peopleServed}/${sched.plannedServings} • Wastage: ${sched.wastageKg} kg • Cooks: ${sched.cookVolunteerUids.size}", style = MaterialTheme.typography.labelMedium)
                            if (sched.expiryAlertNote.isNotBlank()) {
                                Surface(color = UrgentAmber.copy(alpha = 0.16f), shape = RoundedCornerShape(8.dp)) {
                                    Text("Expiry / Redistribution Alert: ${sched.expiryAlertNote}", modifier = Modifier.padding(8.dp), style = MaterialTheme.typography.labelSmall)
                                }
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedButton(onClick = { qrTokenSchedule = sched }, modifier = Modifier.weight(1f)) {
                                    Icon(Icons.Default.QrCode2, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("Meal Token QR")
                                }
                                Button(onClick = { onJoinKitchenCook(sched.id) }, modifier = Modifier.weight(1f)) {
                                    Text("Join as Cook")
                                }
                            }
                            if (isAdmin || sched.creatorUid == currentUserId) {
                                TextButton(onClick = { onLogKitchenReport(sched.id, sched.plannedServings, 1.5) }) {
                                    Text("Log Daily Report (${sched.plannedServings} served, 1.5kg wastage)")
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    qrTokenSchedule?.let { sched ->
        AlertDialog(
            onDismissRequest = { qrTokenSchedule = null },
            title = { Text("QR Meal Distribution Token") },
            text = {
                Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    SimpleQrPatternBox(seedText = "MEAL|${sched.mealTokenCode}|${sched.mealType}")
                    Text(sched.mealTokenCode, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Text("${sched.mealType} • ${sched.menuSummary}", style = MaterialTheme.typography.bodySmall)
                }
            },
            confirmButton = { TextButton(onClick = { qrTokenSchedule = null }) { Text("Close") } }
        )
    }
}
