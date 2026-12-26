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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.ScrollableTabRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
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
import com.example.data.model.AuditLogRecord
import com.example.data.model.EmergencyIncidentRecord
import com.example.data.model.EmergencyVolunteerReg
import com.example.data.model.GrievanceReport
import com.example.data.model.HELP_REQUEST_WORKFLOW_STAGES
import com.example.data.model.NgoOrganization
import com.example.data.model.PaymentGatewaySecurityStatus
import com.example.data.model.PlatformRole
import com.example.data.model.PublicHelpRequestRecord
import com.example.data.seed.AppStrings
import com.example.ui.components.PdfAndCsvExporter
import com.example.ui.components.ScreenHelpButton
import com.example.ui.theme.DisasterRed
import com.example.ui.theme.UrgentAmber

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SuperAdminControlScreen(
    strings: AppStrings,
    totalNgosCount: Int,
    pendingNgos: List<NgoOrganization>,
    openReports: List<GrievanceReport>,
    allHelpRequests: List<PublicHelpRequestRecord>,
    emergencies: List<EmergencyIncidentRecord>,
    emergencyVolunteers: List<EmergencyVolunteerReg>,
    auditLogs: List<AuditLogRecord>,
    paymentGatewayStatus: PaymentGatewaySecurityStatus,
    onBack: () -> Unit,
    onReviewNgo: (String, Boolean) -> Unit,
    onResolveReport: (String) -> Unit,
    onAdvanceHelpRequest: (String, String, String, String) -> Unit,
    onCertifyEmergencyVolunteer: (String, String) -> Unit,
    onUpdateEmergency: (String, String, String) -> Unit,
    onNotify: (String) -> Unit
) {
    val context = LocalContext.current
    var activeTab by remember { mutableIntStateOf(0) }
    var searchQuery by remember { mutableStateOf("") }

    val tabs = listOf(
        "Overview & RBAC",
        "NGOs & Reports (${pendingNgos.size + openReports.size})",
        "Help Triage (${allHelpRequests.size})",
        "Rescue & Ops (${emergencies.size})",
        "Audit & Security (${auditLogs.size})"
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(
                    onClick = onBack,
                    modifier = Modifier.size(48.dp).testTag("super_admin_back_btn")
                ) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                }
                Column {
                    Text("Super-Admin Control Centre", style = MaterialTheme.typography.titleLarge)
                    Text(
                        "13-Role RBAC • Governance & Audit",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }
            ScreenHelpButton(
                screenTitle = "Super-Admin Control Centre",
                plainExplanation = "Review NGO applications, resolve reports, triage confidential beneficiary help requests across 6 stages, verify hazardous-rescue volunteer credentials, export PDF/CSV reports, and inspect immutable audit logs.",
                dialogTitle = strings.helpDialogTitle,
                closeLabel = strings.closeBtn
            )
        }

        OutlinedTextField(
            value = searchQuery,
            onValueChange = { searchQuery = it },
            leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
            label = { Text("Filter NGOs, help requests, emergencies, or logs") },
            singleLine = true,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 4.dp)
                .testTag("admin_search_input")
        )

        ScrollableTabRow(selectedTabIndex = activeTab, edgePadding = 12.dp) {
            tabs.forEachIndexed { idx, label ->
                Tab(
                    selected = activeTab == idx,
                    onClick = { activeTab = idx },
                    text = { Text(label) },
                    modifier = Modifier.testTag("admin_tab_$idx")
                )
            }
        }

        val q = searchQuery.trim().lowercase()

        when (activeTab) {
            0 -> {
                LazyColumn(
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    item {
                        Card(
                            shape = RoundedCornerShape(16.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)
                        ) {
                            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text("Live Platform Telemetry", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                Text(
                                    "Verified NGOs: $totalNgosCount • Pending NGOs: ${pendingNgos.size} • Open Reports: ${openReports.size}\n" +
                                        "Confidential Help Requests: ${allHelpRequests.size} • Active Emergencies: ${emergencies.size} • Audit Entries: ${auditLogs.size}",
                                    style = MaterialTheme.typography.bodySmall
                                )
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                                    Button(
                                        onClick = {
                                            val lines = listOf(
                                                "NGO Connect India — Admin Operations Summary",
                                                "Verified NGOs: $totalNgosCount | Pending Approvals: ${pendingNgos.size}",
                                                "Open Grievances: ${openReports.size} | Help Requests: ${allHelpRequests.size}",
                                                "Emergency Incidents: ${emergencies.size} | Certified Responders: ${emergencyVolunteers.count { it.verificationStatus == "verified_rescue" }}",
                                                "Audit Log Count: ${auditLogs.size}",
                                                "--- Recent Help Requests ---"
                                            ) + allHelpRequests.take(10).map {
                                                "${it.category} (${it.city}) -> ${it.workflowStatus.uppercase()}"
                                            }
                                            PdfAndCsvExporter.generateAdminSummaryPdf(
                                                context,
                                                "NGO Connect India Admin Audit Report",
                                                lines
                                            ).onSuccess { file ->
                                                onNotify("PDF Report saved: ${file.name}")
                                            }.onFailure {
                                                onNotify("Could not generate PDF: ${it.localizedMessage}")
                                            }
                                        },
                                        modifier = Modifier.weight(1f).height(48.dp).testTag("admin_export_pdf_btn"),
                                        shape = RoundedCornerShape(12.dp)
                                    ) {
                                        Icon(Icons.Default.PictureAsPdf, contentDescription = null, modifier = Modifier.size(18.dp))
                                        Spacer(Modifier.width(6.dp))
                                        Text("Export PDF")
                                    }
                                    OutlinedButton(
                                        onClick = {
                                            val csv = buildString {
                                                appendLine("Type,Category,City,Status,Urgency")
                                                allHelpRequests.forEach {
                                                    appendLine("HelpRequest,${it.category},${it.city},${it.workflowStatus},${it.urgency}")
                                                }
                                                emergencies.forEach {
                                                    appendLine("Emergency,${it.category},${it.city},${it.status},${it.severity}")
                                                }
                                            }
                                            PdfAndCsvExporter.shareTextReport(
                                                context,
                                                "NGO Connect India CSV Export",
                                                csv
                                            )
                                        },
                                        modifier = Modifier.weight(1f).height(48.dp).testTag("admin_export_csv_btn"),
                                        shape = RoundedCornerShape(12.dp)
                                    ) {
                                        Icon(Icons.Default.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                                        Spacer(Modifier.width(6.dp))
                                        Text("Export CSV")
                                    }
                                }
                            }
                        }
                    }

                    item {
                        Text("Complete 13-Role RBAC Matrix", style = MaterialTheme.typography.titleMedium)
                    }

                    items(PlatformRole.entries, key = { it.key }) { role ->
                        Card(
                            shape = RoundedCornerShape(14.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                        ) {
                            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(role.label, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                    Text(
                                        if (role.requiresAdminGrant) "Admin Granted" else "Self-Service",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (role.requiresAdminGrant) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Text(role.scopeDescription, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }
                }
            }

            1 -> {
                val filteredNgos = pendingNgos.filter { q.isEmpty() || it.name.lowercase().contains(q) || it.city.lowercase().contains(q) }
                val filteredReports = openReports.filter { q.isEmpty() || it.targetNgoName.lowercase().contains(q) || it.reason.lowercase().contains(q) }

                LazyColumn(
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    item { Text("Pending NGO Verification (${filteredNgos.size})", style = MaterialTheme.typography.titleMedium) }
                    if (filteredNgos.isEmpty()) {
                        item { Text("No pending NGO applications.", style = MaterialTheme.typography.bodySmall) }
                    }
                    items(filteredNgos, key = { it.id }) { ngo ->
                        Card(
                            shape = RoundedCornerShape(16.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                        ) {
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text(ngo.name, style = MaterialTheme.typography.titleMedium)
                                Text("${ngo.city}, ${ngo.state} • Reg: ${ngo.registrationNumber}", style = MaterialTheme.typography.bodySmall)
                                Text("Darpan: ${ngo.darpanId} • 12A: ${ngo.has12A} • 80G: ${ngo.has80G}", style = MaterialTheme.typography.labelSmall)
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Button(
                                        onClick = { onReviewNgo(ngo.id, true) },
                                        modifier = Modifier.weight(1f).height(48.dp)
                                    ) { Text("Approve") }
                                    OutlinedButton(
                                        onClick = { onReviewNgo(ngo.id, false) },
                                        modifier = Modifier.weight(1f).height(48.dp),
                                        colors = ButtonDefaults.outlinedButtonColors(contentColor = DisasterRed)
                                    ) { Text("Reject") }
                                }
                            }
                        }
                    }

                    item { Text("Open Grievance Reports (${filteredReports.size})", style = MaterialTheme.typography.titleMedium) }
                    if (filteredReports.isEmpty()) {
                        item { Text("No open grievance reports.", style = MaterialTheme.typography.bodySmall) }
                    }
                    items(filteredReports, key = { it.id }) { report ->
                        Card(
                            shape = RoundedCornerShape(16.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                        ) {
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text(report.targetNgoName, style = MaterialTheme.typography.titleMedium)
                                Text("Reason: ${report.reason}", style = MaterialTheme.typography.labelMedium, color = UrgentAmber)
                                Text(report.details, style = MaterialTheme.typography.bodySmall)
                                Button(
                                    onClick = { onResolveReport(report.id) },
                                    modifier = Modifier.fillMaxWidth().height(48.dp)
                                ) { Text("Mark Resolved") }
                            }
                        }
                    }
                }
            }

            2 -> {
                val filteredHelp = allHelpRequests.filter {
                    q.isEmpty() || it.category.lowercase().contains(q) || it.city.lowercase().contains(q) || it.requesterName.lowercase().contains(q)
                }
                LazyColumn(
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    if (filteredHelp.isEmpty()) {
                        item { Text("No confidential public help requests match the filter.", style = MaterialTheme.typography.bodySmall) }
                    }
                    items(filteredHelp, key = { it.id }) { req ->
                        Card(
                            shape = RoundedCornerShape(16.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                        ) {
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text("${req.category} • ${req.requesterName} (${req.city})", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                Text("Phone (Confidential): ${req.contactPhone.ifBlank { "Not provided" }} • Urgency: ${req.urgency.uppercase()}", style = MaterialTheme.typography.labelSmall)
                                Text(req.description, style = MaterialTheme.typography.bodySmall)
                                Text("Advance 6-Stage Status:", style = MaterialTheme.typography.labelMedium)
                                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    HELP_REQUEST_WORKFLOW_STAGES.forEach { (stageKey, stageLabel) ->
                                        FilterChip(
                                            selected = req.workflowStatus == stageKey,
                                            onClick = {
                                                onAdvanceHelpRequest(
                                                    req.id,
                                                    stageKey,
                                                    "Coordinator moved request to $stageLabel",
                                                    if (stageKey == "volunteer_assigned") "Verified Field Team" else req.assignedVolunteerName
                                                )
                                            },
                                            label = { Text(stageLabel) }
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            3 -> {
                LazyColumn(
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    item {
                        Text("Emergency Volunteer Rescue Verification (${emergencyVolunteers.size})", style = MaterialTheme.typography.titleMedium)
                    }
                    items(emergencyVolunteers, key = { it.id }) { vol ->
                        Card(
                            shape = RoundedCornerShape(16.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                        ) {
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Default.VerifiedUser, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                    Spacer(Modifier.width(6.dp))
                                    Text("${vol.fullName} (${vol.city})", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                }
                                Text("Status: ${vol.verificationStatus.uppercase()} • Phone: ${vol.phone}", style = MaterialTheme.typography.labelSmall)
                                Text("Skills: ${vol.selectedSkills.joinToString()}", style = MaterialTheme.typography.bodySmall)
                                if (vol.rescueTrainingCertInfo.isNotBlank()) {
                                    Text("Training Cert: ${vol.rescueTrainingCertInfo}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary)
                                }
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    OutlinedButton(
                                        onClick = { onCertifyEmergencyVolunteer(vol.userId, "verified_support") },
                                        modifier = Modifier.weight(1f).height(48.dp)
                                    ) { Text("Verify Support") }
                                    Button(
                                        onClick = { onCertifyEmergencyVolunteer(vol.userId, "verified_rescue") },
                                        modifier = Modifier.weight(1f).height(48.dp)
                                    ) { Text("Certify Rescue") }
                                }
                            }
                        }
                    }

                    item { Text("Live Emergency Operations (${emergencies.size})", style = MaterialTheme.typography.titleMedium) }
                    items(emergencies, key = { it.id }) { em ->
                        Card(
                            shape = RoundedCornerShape(14.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            border = BorderStroke(1.dp, DisasterRed.copy(alpha = 0.35f))
                        ) {
                            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text("${em.category}: ${em.title} (${em.city})", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                Text("Status: ${em.status.uppercase()} • Hazardous Rescue: ${em.hazardousRescueRequired}", style = MaterialTheme.typography.labelSmall)
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    OutlinedButton(onClick = { onUpdateEmergency(em.id, "verified", em.shelterLocation) }) { Text("Verify") }
                                    OutlinedButton(onClick = { onUpdateEmergency(em.id, "deployed", em.shelterLocation.ifBlank { "District Relief Shelter" }) }) { Text("Deploy") }
                                    Button(onClick = { onUpdateEmergency(em.id, "resolved", em.shelterLocation) }) { Text("Resolve") }
                                }
                            }
                        }
                    }
                }
            }

            else -> {
                LazyColumn(
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    item {
                        Card(
                            shape = RoundedCornerShape(16.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary)
                        ) {
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Default.Security, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                    Spacer(Modifier.width(8.dp))
                                    Text("Payment Gateway Server Verification Status", style = MaterialTheme.typography.titleMedium)
                                }
                                Text("Gateway: ${paymentGatewayStatus.gatewayName}", style = MaterialTheme.typography.labelMedium)
                                Text(
                                    "Server Webhook Configured: ${if (paymentGatewayStatus.serverWebhookConfigured) "YES (Live)" else "REQUIRES CLOUD FUNCTIONS SETUP"}",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = UrgentAmber
                                )
                                Text(paymentGatewayStatus.verificationPolicy, style = MaterialTheme.typography.bodySmall)
                                paymentGatewayStatus.requiredBackendSecrets.forEach { secret ->
                                    Text("• $secret", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }
                        }
                    }

                    item { Text("Immutable Admin Audit Logs (${auditLogs.size})", style = MaterialTheme.typography.titleMedium) }
                    if (auditLogs.isEmpty()) {
                        item { Text("No audit entries recorded yet. Admin actions are automatically logged here.", style = MaterialTheme.typography.bodySmall) }
                    }
                    items(auditLogs, key = { it.id }) { log ->
                        Card(
                            shape = RoundedCornerShape(12.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                        ) {
                            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text("${log.action} on ${log.targetCollection}", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                                Text(log.summary, style = MaterialTheme.typography.bodySmall)
                                Text("Actor: ${log.actorEmail} (${log.roleKey}) • ID: ${log.targetId}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }
                }
            }
        }
    }
}
