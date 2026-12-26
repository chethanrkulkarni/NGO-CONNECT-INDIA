package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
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
import androidx.compose.material.icons.automirrored.filled.ReceiptLong
import androidx.compose.material.icons.filled.Bloodtype
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.LocalHospital
import androidx.compose.material.icons.filled.OfflinePin
import androidx.compose.material.icons.filled.QrCode2
import androidx.compose.material.icons.filled.ReceiptLong
import androidx.compose.material.icons.filled.Restaurant
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.VolunteerActivism
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.local.CachedReceiptEntity
import com.example.data.model.DonationRecord
import com.example.data.model.VolunteerApplication
import com.example.data.model.VolunteerOpportunity
import com.example.data.seed.AppStrings
import com.example.data.seed.SampleNgoData
import com.example.ui.components.ScreenHelpButton
import com.example.ui.components.SimpleQrPatternBox
import com.example.ui.theme.DisasterRed
import com.example.ui.theme.DisasterRedBg

@Composable
fun ActivityHubScreen(
    strings: AppStrings,
    initialSubTab: Int = 0,
    cloudDonations: List<DonationRecord>,
    offlineReceipts: List<CachedReceiptEntity>,
    volunteerOpportunities: List<VolunteerOpportunity>,
    myApplications: List<VolunteerApplication>,
    onUpdateDonationStatus: (String, String) -> Unit,
    onApplyVolunteer: (VolunteerOpportunity, String, Boolean) -> Unit,
    onLogVolunteerHours: (String, Long) -> Unit,
    onOpenReceipt: (DonationRecord) -> Unit,
    initialVolunteerQuery: String = ""
) {
    var selectedTab by remember(initialSubTab) { mutableIntStateOf(initialSubTab) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(strings.tabActivity, style = MaterialTheme.typography.headlineSmall)
            ScreenHelpButton(
                screenTitle = strings.tabActivity,
                plainExplanation = "View your saved 80G tax receipts (even offline), join volunteer drives in 1 tap, log hours for certificates, or find blood donors and free helplines.",
                dialogTitle = strings.helpDialogTitle,
                closeLabel = strings.closeBtn
            )
        }

        TabRow(selectedTabIndex = selectedTab) {
            Tab(
                selected = selectedTab == 0,
                onClick = { selectedTab = 0 },
                text = { Text(strings.myDonationsTab) },
                modifier = Modifier.testTag("activity_tab_donations")
            )
            Tab(
                selected = selectedTab == 1,
                onClick = { selectedTab = 1 },
                text = { Text(strings.myVolunteerTab) },
                modifier = Modifier.testTag("activity_tab_volunteer")
            )
            Tab(
                selected = selectedTab == 2,
                onClick = { selectedTab = 2 },
                text = { Text(strings.rescueHelpTab) },
                modifier = Modifier.testTag("activity_tab_rescue")
            )
        }

        when (selectedTab) {
            0 -> DonationsAndReceiptsPane(
                cloudDonations = cloudDonations,
                offlineReceipts = offlineReceipts,
                onUpdateStatus = onUpdateDonationStatus,
                onOpenReceipt = onOpenReceipt
            )
            1 -> VolunteerPane(
                opportunities = volunteerOpportunities,
                myApplications = myApplications,
                initialQuery = initialVolunteerQuery,
                onApply = onApplyVolunteer,
                onLogHours = onLogVolunteerHours
            )
            else -> RescueAndHelpPane()
        }
    }
}

@Composable
private fun DonationsAndReceiptsPane(
    cloudDonations: List<DonationRecord>,
    offlineReceipts: List<CachedReceiptEntity>,
    onUpdateStatus: (String, String) -> Unit,
    onOpenReceipt: (DonationRecord) -> Unit
) {
    // Merge cloud donations with offline Room receipts so offline mode always shows saved receipts
    val merged = remember(cloudDonations, offlineReceipts) {
        val byReceipt = LinkedHashMap<String, DonationRecord>()
        cloudDonations.forEach { byReceipt[it.receiptNumber.ifBlank { it.id }] = it }
        offlineReceipts.forEach { cached ->
            if (!byReceipt.containsKey(cached.receiptNumber)) {
                byReceipt[cached.receiptNumber] = DonationRecord(
                    id = cached.donationId,
                    ngoName = cached.ngoName,
                    ngoCity = cached.ngoCity,
                    donorDisplayName = cached.donorDisplayName,
                    amountInr = cached.amountInr,
                    currency = cached.currency,
                    frequency = cached.frequency,
                    paymentMethod = cached.paymentMethod,
                    donationType = cached.donationType,
                    goodsDetails = cached.goodsDetails,
                    receiptNumber = cached.receiptNumber,
                    tax80GEligible = cached.tax80GEligible,
                    status = cached.status,
                    whereMoneyWentSummary = cached.whereMoneyWentSummary
                )
            }
        }
        byReceipt.values.toList()
    }

    val total80G = merged.filter { it.tax80GEligible && it.donationType == "money" }.sumOf { it.amountInr }

    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.OfflinePin, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Spacer(Modifier.width(8.dp))
                        Text("Yearly 80G Tax Summary (Offline Ready)", style = MaterialTheme.typography.titleMedium)
                    }
                    Text("Total Tax-Deductible Giving: ₹$total80G", style = MaterialTheme.typography.headlineSmall, color = MaterialTheme.colorScheme.primary)
                    Text("${merged.size} receipts saved safely on this phone.", style = MaterialTheme.typography.bodySmall)
                }
            }
        }

        if (merged.isEmpty()) {
            item {
                Card(
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                ) {
                    Column(
                        modifier = Modifier.padding(20.dp).fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Image(
                            painter = painterResource(id = R.drawable.img_empty_community),
                            contentDescription = "No donations yet",
                            modifier = Modifier.height(140.dp),
                            contentScale = ContentScale.Fit
                        )
                        Spacer(Modifier.height(10.dp))
                        Text("No donations yet", style = MaterialTheme.typography.titleMedium)
                        Text(
                            "Tap the Donate tab below to support any verified NGO and get your instant 80G receipt.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        } else {
            items(merged, key = { it.receiptNumber.ifBlank { it.id } }) { don ->
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(don.ngoName, style = MaterialTheme.typography.titleMedium)
                            Text(
                                if (don.donationType == "goods") "Goods" else "${don.currency} ${don.amountInr}",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.primary,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Text("Receipt: ${don.receiptNumber} • ${don.paymentMethod}", style = MaterialTheme.typography.bodySmall)
                        Text("Status: ${don.status.uppercase()} • Frequency: ${don.frequency}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text("Impact: ${don.whereMoneyWentSummary}", style = MaterialTheme.typography.bodySmall)

                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedButton(
                                onClick = { onOpenReceipt(don) },
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.AutoMirrored.Filled.ReceiptLong, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("View Receipt")
                            }
                            if (don.id.isNotBlank() && don.frequency == "monthly" && don.status == "completed") {
                                OutlinedButton(onClick = { onUpdateStatus(don.id, "paused") }) {
                                    Text("Pause")
                                }
                            }
                            if (don.id.isNotBlank() && don.status in listOf("completed", "paused")) {
                                TextButton(onClick = { onUpdateStatus(don.id, "refund_requested") }) {
                                    Text("Refund")
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun VolunteerPane(
    opportunities: List<VolunteerOpportunity>,
    myApplications: List<VolunteerApplication>,
    initialQuery: String = "",
    onApply: (VolunteerOpportunity, String, Boolean) -> Unit,
    onLogHours: (String, Long) -> Unit
) {
    val context = LocalContext.current
    var searchQuery by remember(initialQuery) { mutableStateOf(initialQuery) }
    var filterMode by remember { mutableStateOf("All") } // All, Karnataka, Online, In-Person, Group
    var selectedSkill by remember { mutableStateOf("All") }
    var applyTarget by remember { mutableStateOf<VolunteerOpportunity?>(null) }
    var qrPassTarget by remember { mutableStateOf<VolunteerApplication?>(null) }
    var under18Consent by remember { mutableStateOf(false) }
    var applicantSkill by remember { mutableStateOf("Field Help") }

    val filteredOps = remember(opportunities, searchQuery, filterMode, selectedSkill) {
        val q = searchQuery.trim().lowercase()
        opportunities.filter { op ->
            val modeOk = when (filterMode) {
                "Karnataka" -> op.state.equals("Karnataka", ignoreCase = true)
                "Online" -> op.remoteOnline
                "In-Person" -> !op.remoteOnline
                "Group" -> op.groupFriendly
                else -> true
            }
            val skillOk = selectedSkill == "All" || op.skillNeeded.equals(selectedSkill, ignoreCase = true)
            val queryOk = q.isEmpty() ||
                op.ngoName.lowercase().contains(q) ||
                op.title.lowercase().contains(q) ||
                op.city.lowercase().contains(q) ||
                op.cause.lowercase().contains(q)
            modeOk && skillOk && queryOk
        }
    }

    val totalHours = myApplications.sumOf { it.hoursLogged }

    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Volunteer Badge & Hours", style = MaterialTheme.typography.titleMedium)
                        Text(
                            text = "$totalHours Hours Logged • Level ${1 + (totalHours / 5)}",
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Text("Check in at events with QR to earn your PDF certificate", style = MaterialTheme.typography.bodySmall)
                    }
                    Icon(Icons.Default.EmojiEvents, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(36.dp))
                }
            }
        }

        if (myApplications.isNotEmpty()) {
            item {
                Text("My Volunteer Signups (${myApplications.size})", style = MaterialTheme.typography.titleMedium)
            }
            items(myApplications, key = { it.id }) { app ->
                Card(
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(app.opportunityTitle, style = MaterialTheme.typography.titleMedium)
                        Text("${app.ngoName} • Status: ${app.status.uppercase()} • ${app.hoursLogged} hrs", style = MaterialTheme.typography.bodySmall)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedButton(onClick = { qrPassTarget = app }) {
                                Icon(Icons.Default.QrCode2, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("QR Check-In")
                            }
                            if (app.status != "completed") {
                                Button(onClick = { onLogHours(app.id, 3L) }) {
                                    Text("Log 3 Hrs")
                                }
                            } else {
                                OutlinedButton(onClick = {
                                    val cert = "Volunteer Certificate - NGO Connect India\nVolunteer: ${app.volunteerName}\nNGO: ${app.ngoName}\nEvent: ${app.opportunityTitle}\nHours Completed: ${app.hoursLogged}"
                                    val intent = Intent(Intent.ACTION_SEND).apply {
                                        type = "text/plain"
                                        putExtra(Intent.EXTRA_TEXT, cert)
                                    }
                                    context.startActivity(Intent.createChooser(intent, "Share Certificate"))
                                }) {
                                    Icon(Icons.Default.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("Certificate")
                                }
                            }
                        }
                    }
                }
            }
        }

        item {
            Text("Find Volunteer Work (${filteredOps.size})", style = MaterialTheme.typography.titleLarge)
            Spacer(Modifier.height(6.dp))
            androidx.compose.material3.OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                label = { Text("Search NGO name, city, or cause") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth().testTag("volunteer_search_input")
            )
            Spacer(Modifier.height(6.dp))
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf("All", "Karnataka", "Online", "In-Person", "Group").forEach { mode ->
                    FilterChip(
                        selected = filterMode == mode,
                        onClick = { filterMode = mode },
                        label = { Text(mode) },
                        modifier = Modifier.testTag("volunteer_mode_chip_$mode")
                    )
                }
            }
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf("All", "Teaching", "Medical", "Translation", "Legal", "Field Help", "Any").forEach { sk ->
                    FilterChip(
                        selected = selectedSkill == sk,
                        onClick = { selectedSkill = sk },
                        label = { Text(sk) }
                    )
                }
            }
        }

        items(filteredOps, key = { it.id }) { op ->
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = if (op.remoteOnline) "Online / Remote" else "${op.city}, ${op.state}",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Text("${op.spotsLeft} spots left", style = MaterialTheme.typography.labelSmall)
                    }
                    Text(op.title, style = MaterialTheme.typography.titleMedium)
                    Text(op.ngoName, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text(op.description, style = MaterialTheme.typography.bodySmall)
                    Text("Skill: ${op.skillNeeded} • ${op.scheduleText}", style = MaterialTheme.typography.labelMedium)
                    Spacer(Modifier.height(4.dp))
                    Button(
                        onClick = {
                            applicantSkill = op.skillNeeded
                            applyTarget = op
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("volunteer_apply_btn_${op.id}"),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Icon(Icons.Default.VolunteerActivism, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Apply in 1 Tap")
                    }
                }
            }
        }
    }

    applyTarget?.let { op ->
        AlertDialog(
            onDismissRequest = { applyTarget = null },
            title = { Text("Confirm Volunteer Signup") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("${op.title} at ${op.ngoName}")
                    Text("Schedule: ${op.scheduleText}", style = MaterialTheme.typography.bodySmall)
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Checkbox(checked = under18Consent, onCheckedChange = { under18Consent = it })
                        Text("I am under 18 and have parent consent", style = MaterialTheme.typography.bodySmall)
                    }
                }
            },
            confirmButton = {
                Button(onClick = {
                    onApply(op, applicantSkill, under18Consent)
                    applyTarget = null
                }) {
                    Text("Confirm Apply")
                }
            },
            dismissButton = {
                TextButton(onClick = { applyTarget = null }) { Text("Cancel") }
            }
        )
    }

    qrPassTarget?.let { app ->
        AlertDialog(
            onDismissRequest = { qrPassTarget = null },
            title = { Text("Volunteer QR Check-In") },
            text = {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    SimpleQrPatternBox(seedText = "${app.id}_${app.opportunityId}")
                    Text(app.opportunityTitle, style = MaterialTheme.typography.titleMedium)
                    Text("Show this QR code to ${app.ngoName} staff at the event.", style = MaterialTheme.typography.bodySmall)
                }
            },
            confirmButton = {
                TextButton(onClick = { qrPassTarget = null }) { Text("Close") }
            }
        )
    }
}

@Composable
private fun RescueAndHelpPane() {
    val context = LocalContext.current

    fun dialNumber(number: String) {
        val intent = Intent(Intent.ACTION_DIAL, Uri.parse("tel:$number"))
        context.startActivity(intent)
    }

    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = DisasterRedBg),
                border = BorderStroke(1.dp, DisasterRed.copy(alpha = 0.4f))
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("Emergency Helplines (Free 24x7)", style = MaterialTheme.typography.titleLarge, color = DisasterRed)
                    Text("Tap Call to connect immediately on your phone.", style = MaterialTheme.typography.bodySmall)
                    Spacer(Modifier.height(6.dp))
                    SampleNgoData.helplines.forEach { help ->
                        Surface(
                            color = MaterialTheme.colorScheme.surface,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth().padding(vertical = 3.dp)
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("${help.name} (${help.number})", style = MaterialTheme.typography.titleSmall)
                                    Text(help.description, style = MaterialTheme.typography.bodySmall)
                                }
                                Button(
                                    onClick = { dialNumber(help.number) },
                                    colors = ButtonDefaults.buttonColors(containerColor = DisasterRed)
                                ) {
                                    Icon(Icons.Default.Call, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("Call")
                                }
                            }
                        }
                    }
                }
            }
        }

        item {
            Text("Urgent Blood Donor Finder", style = MaterialTheme.typography.titleLarge)
        }
        items(SampleNgoData.bloodDonorNeeds, key = { it.id }) { need ->
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                        Icon(Icons.Default.Bloodtype, contentDescription = null, tint = DisasterRed, modifier = Modifier.size(32.dp))
                        Spacer(Modifier.width(10.dp))
                        Column {
                            Text("${need.bloodGroup} Needed • ${need.city}", style = MaterialTheme.typography.titleMedium)
                            Text(need.hospitalOrNgo, style = MaterialTheme.typography.bodySmall)
                            Text(need.urgentNote, style = MaterialTheme.typography.labelSmall, color = DisasterRed)
                        }
                    }
                    OutlinedButton(onClick = { dialNumber(need.contactPhone) }) {
                        Text("Call")
                    }
                }
            }
        }

        item {
            Text("Food Rescue, Medical Camps & Drop Points", style = MaterialTheme.typography.titleLarge)
        }
        items(SampleNgoData.communityNeedPoints, key = { it.id }) { cp ->
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
            ) {
                Row(modifier = Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        if (cp.type == "Food Rescue") Icons.Default.Restaurant
                        else if (cp.type == "Medical Camp") Icons.Default.LocalHospital
                        else Icons.Default.CheckCircle,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(28.dp)
                    )
                    Spacer(Modifier.width(12.dp))
                    Column {
                        Text("${cp.type}: ${cp.title}", style = MaterialTheme.typography.titleSmall)
                        Text("${cp.city} • ${cp.address}", style = MaterialTheme.typography.bodySmall)
                        Text("${cp.timing} • ${cp.partnerNgo}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                    }
                }
            }
        }
    }
}
