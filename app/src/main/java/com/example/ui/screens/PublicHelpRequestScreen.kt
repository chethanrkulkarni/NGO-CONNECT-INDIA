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
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.RadioButtonUnchecked
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.model.HELP_REQUEST_WORKFLOW_STAGES
import com.example.data.model.PUBLIC_HELP_CATEGORIES
import com.example.data.model.PublicHelpRequestRecord
import com.example.data.seed.AppStrings
import com.example.ui.components.ScreenHelpButton
import com.example.ui.theme.UrgentAmber

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PublicHelpRequestScreen(
    strings: AppStrings,
    defaultName: String,
    myRequests: List<PublicHelpRequestRecord>,
    isBusy: Boolean,
    onBack: () -> Unit,
    onSubmitHelpRequest: (String, String, String, String, String, String, String) -> Unit
) {
    var activeTab by remember { mutableIntStateOf(0) }
    var requesterName by remember { mutableStateOf(defaultName) }
    var contactPhone by remember { mutableStateOf("") }
    var selectedCategory by remember { mutableStateOf(PUBLIC_HELP_CATEGORIES.first()) }
    var city by remember { mutableStateOf("Bengaluru") }
    var urgency by remember { mutableStateOf("normal") }
    var description by remember { mutableStateOf("") }
    var confidentialNotes by remember { mutableStateOf("") }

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
                    modifier = Modifier.size(48.dp).testTag("help_request_back_btn")
                ) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                }
                Column {
                    Text("Request Public Help", style = MaterialTheme.typography.titleLarge)
                    Text(
                        "Strictly confidential • 6-stage tracking",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }
            ScreenHelpButton(
                screenTitle = "Request Public Help",
                plainExplanation = "Anyone in need can request Food, Water, Clothes, Shelter, Medical aid, School fees, Books, Elderly care, or other help. Your phone number and private notes are visible ONLY to you and verified NGO coordinators.",
                dialogTitle = strings.helpDialogTitle,
                closeLabel = strings.closeBtn
            )
        }

        TabRow(selectedTabIndex = activeTab) {
            Tab(
                selected = activeTab == 0,
                onClick = { activeTab = 0 },
                text = { Text("New Request") },
                modifier = Modifier.testTag("help_tab_new")
            )
            Tab(
                selected = activeTab == 1,
                onClick = { activeTab = 1 },
                text = { Text("My Requests (${myRequests.size})") },
                modifier = Modifier.testTag("help_tab_my_requests")
            )
        }

        if (activeTab == 0) {
            LazyColumn(
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                item {
                    Surface(
                        color = MaterialTheme.colorScheme.primaryContainer,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                Icons.Default.Lock,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary
                            )
                            Spacer(Modifier.width(10.dp))
                            Text(
                                "Zero-Trust Beneficiary Privacy: Your personal details are protected by Firestore security rules and NEVER shown to the public or other users.",
                                style = MaterialTheme.typography.bodySmall
                            )
                        }
                    }
                }

                item {
                    Card(
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Text("Choose Assistance Category (16 Services)", style = MaterialTheme.typography.titleMedium)
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                PUBLIC_HELP_CATEGORIES.forEach { cat ->
                                    FilterChip(
                                        selected = selectedCategory == cat,
                                        onClick = { selectedCategory = cat },
                                        label = { Text(cat) },
                                        modifier = Modifier.testTag("help_cat_$cat")
                                    )
                                }
                            }

                            Text("Urgency Level", style = MaterialTheme.typography.labelLarge)
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                listOf("normal" to "Normal", "urgent" to "Urgent", "critical" to "Critical").forEach { (key, label) ->
                                    FilterChip(
                                        selected = urgency == key,
                                        onClick = { urgency = key },
                                        label = { Text(label) }
                                    )
                                }
                            }

                            OutlinedTextField(
                                value = requesterName,
                                onValueChange = { requesterName = it },
                                label = { Text("Your Name (or Family Member Name)") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth().testTag("help_name_input")
                            )
                            OutlinedTextField(
                                value = contactPhone,
                                onValueChange = { contactPhone = it },
                                label = { Text("Contact Phone Number (Private)") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth().testTag("help_phone_input")
                            )
                            OutlinedTextField(
                                value = city,
                                onValueChange = { city = it },
                                label = { Text("City / Town / Village") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth().testTag("help_city_input")
                            )
                            OutlinedTextField(
                                value = description,
                                onValueChange = { description = it },
                                label = { Text("How can our NGO volunteers help?") },
                                minLines = 3,
                                modifier = Modifier.fillMaxWidth().testTag("help_desc_input")
                            )
                            OutlinedTextField(
                                value = confidentialNotes,
                                onValueChange = { confidentialNotes = it },
                                label = { Text("Confidential Landmark / Address / Notes (Optional)") },
                                minLines = 2,
                                modifier = Modifier.fillMaxWidth()
                            )

                            Button(
                                onClick = {
                                    if (description.isNotBlank()) {
                                        onSubmitHelpRequest(
                                            requesterName.ifBlank { defaultName },
                                            contactPhone,
                                            selectedCategory,
                                            city.ifBlank { "Bengaluru" },
                                            description,
                                            confidentialNotes,
                                            urgency
                                        )
                                        description = ""
                                        confidentialNotes = ""
                                        activeTab = 1
                                    }
                                },
                                enabled = !isBusy && description.isNotBlank(),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(52.dp)
                                    .testTag("submit_help_request_btn"),
                                shape = RoundedCornerShape(14.dp)
                            ) {
                                Text("Submit Confidential Help Request")
                            }
                        }
                    }
                }
            }
        } else {
            LazyColumn(
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                if (myRequests.isEmpty()) {
                    item {
                        Card(
                            shape = RoundedCornerShape(16.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                        ) {
                            Column(modifier = Modifier.padding(20.dp)) {
                                Text("No help requests submitted yet", style = MaterialTheme.typography.titleMedium)
                                Spacer(Modifier.height(4.dp))
                                Text(
                                    "Use the 'New Request' tab to privately ask for food, shelter, medical help, books, or other community support.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }

                items(myRequests, key = { it.id }) { req ->
                    HelpRequestStatusCard(req = req)
                }
            }
        }
    }
}

@Composable
fun HelpRequestStatusCard(req: PublicHelpRequestRecord) {
    val currentIndex = HELP_REQUEST_WORKFLOW_STAGES.indexOfFirst { it.first == req.workflowStatus }
        .coerceAtLeast(0)

    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    "${req.category} • ${req.city}",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                Surface(
                    shape = RoundedCornerShape(50),
                    color = if (req.urgency == "critical") UrgentAmber.copy(alpha = 0.2f)
                    else MaterialTheme.colorScheme.primaryContainer
                ) {
                    Text(
                        req.urgency.uppercase(),
                        style = MaterialTheme.typography.labelSmall,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            Text(req.description, style = MaterialTheme.typography.bodyMedium)

            if (req.assignedVolunteerName.isNotBlank()) {
                Text(
                    "Assigned Volunteer: ${req.assignedVolunteerName}",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary
                )
            }
            if (req.coordinatorNote.isNotBlank()) {
                Text(
                    "Coordinator Update: ${req.coordinatorNote}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Spacer(Modifier.height(4.dp))
            Text("6-Stage Progress Workflow", style = MaterialTheme.typography.labelMedium)
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                HELP_REQUEST_WORKFLOW_STAGES.forEachIndexed { idx, (_, label) ->
                    val reached = idx <= currentIndex
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = if (reached) Icons.Default.CheckCircle else Icons.Default.RadioButtonUnchecked,
                            contentDescription = null,
                            tint = if (reached) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = "${idx + 1}. $label",
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = if (idx == currentIndex) FontWeight.Bold else FontWeight.Normal,
                            color = if (reached) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }
}
