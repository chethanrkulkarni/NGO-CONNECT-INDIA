package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.CloudUpload
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material.icons.filled.Navigation
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.TableChart
import androidx.compose.material.icons.filled.TaskAlt
import androidx.compose.material.icons.filled.VideoCall
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.example.data.model.DonationRecord
import com.example.data.model.NgoOrganization
import com.example.google.GoogleEcosystemIntents
import com.example.google.GoogleWorkspaceService
import com.example.google.GoogleWorkspaceUiState
import com.example.google.GoogleWorkspaceViewModel
import com.google.android.gms.location.LocationServices

@Composable
internal fun CalendarAndMeetPanel(
    state: GoogleWorkspaceUiState,
    viewModel: GoogleWorkspaceViewModel
) {
    val context = LocalContext.current
    var title by remember { mutableStateOf("NGO Volunteer & Donor Call") }
    var location by remember { mutableStateOf("Bengaluru / Google Meet") }
    var includeMeet by remember { mutableStateOf(true) }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        ServiceHeaderActionCard(
            title = "Google Calendar & Meet",
            subtitle = "View upcoming events or create one with a real Google Meet video link.",
            isConnected = GoogleWorkspaceService.CALENDAR_MEET in state.connectedServices,
            isBusy = state.busyService == GoogleWorkspaceService.CALENDAR_MEET,
            onRefresh = { viewModel.loadCalendarEvents() }
        )

        Card(
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
        ) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Create Calendar Event", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Event title") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("calendar_event_title_input")
                )
                OutlinedTextField(
                    value = location,
                    onValueChange = { location = it },
                    label = { Text("Location or City") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.VideoCall, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Spacer(Modifier.width(8.dp))
                        Text("Attach Google Meet video link", style = MaterialTheme.typography.bodyMedium)
                    }
                    Switch(checked = includeMeet, onCheckedChange = { includeMeet = it })
                }
                Button(
                    onClick = {
                        val tomorrowMillis = System.currentTimeMillis() + 24L * 60L * 60L * 1000L
                        viewModel.createCalendarEventWithMeet(
                            summary = title,
                            description = "Scheduled via NGO Connect India",
                            location = location,
                            startMillis = tomorrowMillis,
                            includeMeet = includeMeet
                        )
                    },
                    modifier = Modifier.fillMaxWidth().height(48.dp).testTag("create_calendar_event_btn"),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Icon(Icons.Default.CalendarMonth, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Create Event in Google Calendar")
                }
            }
        }

        if (state.calendarEvents.isNotEmpty()) {
            Text("Upcoming Events (${state.calendarEvents.size})", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
            state.calendarEvents.forEach { ev ->
                Card(
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(ev.summary, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                Text(ev.startTime, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                if (ev.location.isNotBlank()) {
                                    Text(ev.location, style = MaterialTheme.typography.bodySmall)
                                }
                            }
                            IconButton(
                                onClick = { viewModel.deleteCalendarEvent(ev.id) },
                                modifier = Modifier.size(48.dp)
                            ) {
                                Icon(Icons.Default.Delete, contentDescription = "Delete event", tint = MaterialTheme.colorScheme.error)
                            }
                        }
                        if (ev.meetLink.isNotBlank()) {
                            OutlinedButton(
                                onClick = { GoogleEcosystemIntents.openWebUrl(context, ev.meetLink) },
                                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                            ) {
                                Icon(Icons.Default.VideoCall, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(8.dp))
                                Text("Join Google Meet")
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
internal fun GmailPanel(
    state: GoogleWorkspaceUiState,
    viewModel: GoogleWorkspaceViewModel
) {
    var searchQuery by remember { mutableStateOf("") }
    var toEmail by remember { mutableStateOf(state.identity.email) }
    var subject by remember { mutableStateOf("NGO Connect India — Donation & Volunteer Update") }
    var body by remember { mutableStateOf("Hello,\n\nI would like to connect regarding volunteering and donations on NGO Connect India.") }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        ServiceHeaderActionCard(
            title = "Gmail",
            subtitle = "Search your inbox or send emails securely with your Google permission.",
            isConnected = GoogleWorkspaceService.GMAIL in state.connectedServices,
            isBusy = state.busyService == GoogleWorkspaceService.GMAIL,
            onRefresh = { viewModel.searchGmail(searchQuery) }
        )

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                label = { Text("Search Gmail (e.g. 80G, NGO)") },
                singleLine = true,
                modifier = Modifier.weight(1f).testTag("gmail_search_input")
            )
            Button(
                onClick = { viewModel.searchGmail(searchQuery) },
                modifier = Modifier.height(52.dp).testTag("gmail_search_btn")
            ) {
                Icon(Icons.Default.Search, contentDescription = "Search Gmail")
            }
        }

        if (state.gmailMessages.isNotEmpty()) {
            state.gmailMessages.forEach { msg ->
                Card(
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(msg.subject, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text(msg.from, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text(msg.snippet, style = MaterialTheme.typography.bodySmall, maxLines = 2, overflow = TextOverflow.Ellipsis)
                    }
                }
            }
        }

        Card(
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
        ) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Compose & Send via Gmail", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                OutlinedTextField(value = toEmail, onValueChange = { toEmail = it }, label = { Text("To email") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = subject, onValueChange = { subject = it }, label = { Text("Subject") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = body, onValueChange = { body = it }, label = { Text("Message") }, modifier = Modifier.fillMaxWidth(), minLines = 3)
                Button(
                    onClick = {
                        if (toEmail.isNotBlank()) viewModel.sendEmail(toEmail, subject, body)
                    },
                    enabled = toEmail.isNotBlank() && subject.isNotBlank(),
                    modifier = Modifier.fillMaxWidth().height(48.dp).testTag("gmail_send_btn"),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Icon(Icons.AutoMirrored.Filled.Send, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Send Email with Gmail")
                }
            }
        }
    }
}

@Composable
internal fun DriveAndPhotosPanel(
    state: GoogleWorkspaceUiState,
    viewModel: GoogleWorkspaceViewModel,
    donations: List<DonationRecord>
) {
    val context = LocalContext.current
    var fileName by remember { mutableStateOf("NGO_Connect_Notes.txt") }
    var fileContent by remember { mutableStateOf("My NGO Connect India donation & volunteering notes.") }

    // Android zero-permission Photo Picker (supports Google Photos cloud library & Play Policy)
    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            viewModel.uploadPhotoUriToDrive(context, uri)
        }
    }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        ServiceHeaderActionCard(
            title = "Google Drive & Photos",
            subtitle = "Upload notes, back up receipts, or pick from Google Photos into Drive.",
            isConnected = GoogleWorkspaceService.DRIVE in state.connectedServices,
            isBusy = state.busyService == GoogleWorkspaceService.DRIVE,
            onRefresh = { viewModel.loadDriveFiles() }
        )

        Card(
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
        ) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Upload to Google Drive", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                OutlinedTextField(value = fileName, onValueChange = { fileName = it }, label = { Text("File name") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = fileContent, onValueChange = { fileContent = it }, label = { Text("Content") }, modifier = Modifier.fillMaxWidth(), minLines = 2)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = { viewModel.uploadTextFileToDrive(fileName, fileContent) },
                        modifier = Modifier.weight(1f).height(48.dp).testTag("drive_upload_text_btn"),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Icon(Icons.Default.CloudUpload, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Upload File", maxLines = 1)
                    }
                    OutlinedButton(
                        onClick = {
                            photoPickerLauncher.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                            )
                        },
                        modifier = Modifier.weight(1f).height(48.dp).testTag("photos_pick_upload_btn"),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Icon(Icons.Default.PhotoLibrary, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Pick Photo", maxLines = 1)
                    }
                }
                OutlinedButton(
                    onClick = {
                        val summary = buildString {
                            appendLine("NGO Connect India — Donation Backup")
                            donations.forEach { d ->
                                appendLine("${d.receiptNumber} | ${d.ngoName} | ${d.currency} ${d.amountInr}")
                            }
                        }
                        viewModel.uploadTextFileToDrive("NGO_Connect_Receipts_Backup.txt", summary)
                    },
                    modifier = Modifier.fillMaxWidth().height(48.dp),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Text("Back Up ${donations.size} Donation Receipt(s) to Drive")
                }
            }
        }

        state.driveFiles.forEach { file ->
            Card(
                shape = RoundedCornerShape(14.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                        Icon(Icons.Default.Folder, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Spacer(Modifier.width(10.dp))
                        Column {
                            Text(file.name, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text(file.mimeType, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }
                    Row {
                        if (file.mimeType.startsWith("text/")) {
                            IconButton(onClick = { viewModel.downloadDriveFilePreview(file) }, modifier = Modifier.size(48.dp)) {
                                Icon(Icons.Default.Description, contentDescription = "Preview text file")
                            }
                        }
                        if (file.webViewLink.isNotBlank()) {
                            IconButton(onClick = { GoogleEcosystemIntents.openWebUrl(context, file.webViewLink) }, modifier = Modifier.size(48.dp)) {
                                Icon(Icons.AutoMirrored.Filled.OpenInNew, contentDescription = "Open in Google Drive")
                            }
                        }
                        IconButton(onClick = { viewModel.deleteDriveFile(file.id) }, modifier = Modifier.size(48.dp)) {
                            Icon(Icons.Default.Delete, contentDescription = "Delete Drive file", tint = MaterialTheme.colorScheme.error)
                        }
                    }
                }
            }
        }
    }
}

@Composable
internal fun TasksAndContactsPanel(
    state: GoogleWorkspaceUiState,
    viewModel: GoogleWorkspaceViewModel
) {
    var taskTitle by remember { mutableStateOf("") }
    var contactName by remember { mutableStateOf("") }
    var contactPhone by remember { mutableStateOf("") }
    var contactEmail by remember { mutableStateOf("") }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        ServiceHeaderActionCard(
            title = "Google Tasks",
            subtitle = "Track volunteer tasks and 80G tax reminders in your Google account.",
            isConnected = GoogleWorkspaceService.TASKS in state.connectedServices,
            isBusy = state.busyService == GoogleWorkspaceService.TASKS,
            onRefresh = { viewModel.loadTasks() }
        )

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            OutlinedTextField(
                value = taskTitle,
                onValueChange = { taskTitle = it },
                label = { Text("New Google Task") },
                singleLine = true,
                modifier = Modifier.weight(1f).testTag("google_task_input")
            )
            Button(
                onClick = {
                    if (taskTitle.isNotBlank()) {
                        viewModel.createTask(taskTitle, "Created from NGO Connect India")
                        taskTitle = ""
                    }
                },
                modifier = Modifier.height(52.dp).testTag("add_google_task_btn")
            ) {
                Icon(Icons.Default.Add, contentDescription = "Add Task")
            }
        }

        state.tasks.forEach { task ->
            Card(
                shape = RoundedCornerShape(12.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Checkbox(
                        checked = task.completed,
                        onCheckedChange = { viewModel.toggleTaskCompleted(task) }
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(task.title, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
                        if (task.notes.isNotBlank()) {
                            Text(task.notes, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            }
        }

        Spacer(Modifier.height(4.dp))

        ServiceHeaderActionCard(
            title = "Google Contacts",
            subtitle = "View contacts or save verified NGO numbers directly to Google Contacts.",
            isConnected = GoogleWorkspaceService.CONTACTS in state.connectedServices,
            isBusy = state.busyService == GoogleWorkspaceService.CONTACTS,
            onRefresh = { viewModel.loadContacts() }
        )

        Card(
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
        ) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Add New Google Contact", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                OutlinedTextField(value = contactName, onValueChange = { contactName = it }, label = { Text("Name / NGO Name") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = contactPhone, onValueChange = { contactPhone = it }, label = { Text("Phone (+91...)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = contactEmail, onValueChange = { contactEmail = it }, label = { Text("Email (Optional)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                Button(
                    onClick = {
                        if (contactName.isNotBlank()) {
                            viewModel.createContact(contactName, contactPhone, contactEmail)
                            contactName = ""
                            contactPhone = ""
                            contactEmail = ""
                        }
                    },
                    enabled = contactName.isNotBlank(),
                    modifier = Modifier.fillMaxWidth().height(48.dp).testTag("add_google_contact_btn"),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Icon(Icons.Default.PersonAdd, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Save to Google Contacts")
                }
            }
        }

        state.contacts.take(10).forEach { c ->
            Card(
                shape = RoundedCornerShape(12.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Column(modifier = Modifier.padding(12.dp)) {
                    Text(c.displayName, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                    val meta = listOf(c.phone, c.email).filter { it.isNotBlank() }.joinToString(" • ")
                    if (meta.isNotBlank()) {
                        Text(meta, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
        }
    }
}

@Composable
internal fun SheetsAndDocsPanel(
    state: GoogleWorkspaceUiState,
    viewModel: GoogleWorkspaceViewModel,
    donations: List<DonationRecord>,
    donorName: String
) {
    val context = LocalContext.current
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        ServiceHeaderActionCard(
            title = "Google Sheets — Donation Ledger",
            subtitle = "Create and sync a real Google Sheet of your 80G donation records.",
            isConnected = GoogleWorkspaceService.SHEETS in state.connectedServices,
            isBusy = state.busyService == GoogleWorkspaceService.SHEETS,
            onRefresh = { viewModel.exportDonationsToGoogleSheets(donations) }
        )

        Button(
            onClick = { viewModel.exportDonationsToGoogleSheets(donations) },
            modifier = Modifier.fillMaxWidth().height(50.dp).testTag("export_google_sheet_btn"),
            shape = RoundedCornerShape(12.dp)
        ) {
            Icon(Icons.Default.TableChart, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(8.dp))
            Text("Sync ${donations.size} Donation(s) to Google Sheets")
        }

        state.lastSheet?.let { sheet ->
            Card(
                shape = RoundedCornerShape(14.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f))
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(sheet.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    Text("${sheet.rows.size} row(s) synced in Google Sheets", style = MaterialTheme.typography.bodySmall)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(onClick = { viewModel.readLatestSheet() }, modifier = Modifier.weight(1f)) {
                            Text("Read Rows")
                        }
                        Button(
                            onClick = { GoogleEcosystemIntents.openWebUrl(context, sheet.spreadsheetUrl) },
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("Open Sheet")
                        }
                    }
                }
            }
        }

        Spacer(Modifier.height(4.dp))

        ServiceHeaderActionCard(
            title = "Google Docs — 80G Impact Report",
            subtitle = "Generate a formatted Google Doc summary of your charitable giving.",
            isConnected = GoogleWorkspaceService.DOCS in state.connectedServices,
            isBusy = state.busyService == GoogleWorkspaceService.DOCS,
            onRefresh = { viewModel.createImpactReportGoogleDoc(donorName, donations) }
        )

        Button(
            onClick = { viewModel.createImpactReportGoogleDoc(donorName, donations) },
            modifier = Modifier.fillMaxWidth().height(50.dp).testTag("create_google_doc_btn"),
            shape = RoundedCornerShape(12.dp)
        ) {
            Icon(Icons.Default.Description, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(8.dp))
            Text("Generate Impact Report in Google Docs")
        }

        state.lastDoc?.let { doc ->
            Card(
                shape = RoundedCornerShape(14.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f))
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(doc.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    Text(doc.bodyPreview, style = MaterialTheme.typography.bodySmall, maxLines = 4, overflow = TextOverflow.Ellipsis)
                    Button(
                        onClick = { GoogleEcosystemIntents.openWebUrl(context, doc.documentUrl) },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.AutoMirrored.Filled.OpenInNew, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("Open in Google Docs")
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun MapsAndSearchPanel(
    ngos: List<NgoOrganization>,
    userLocation: Pair<Double, Double>?,
    onLocationResolved: (Double, Double) -> Unit
) {
    val context = LocalContext.current
    var searchQuery by remember { mutableStateOf("") }
    var locationStatus by remember(userLocation) {
        mutableStateOf(
            if (userLocation != null) {
                "Live GPS: ${"%.4f".format(userLocation.first)}, ${"%.4f".format(userLocation.second)}"
            } else {
                "Tap Track Location for live GPS & nearby NGO routes"
            }
        )
    }

    val locationLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { grants ->
        val granted = grants[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
            grants[Manifest.permission.ACCESS_COARSE_LOCATION] == true
        if (granted) {
            val client = LocationServices.getFusedLocationProviderClient(context)
            try {
                client.lastLocation.addOnSuccessListener { loc ->
                    if (loc != null) {
                        onLocationResolved(loc.latitude, loc.longitude)
                        locationStatus = "Live GPS: ${"%.4f".format(loc.latitude)}, ${"%.4f".format(loc.longitude)}"
                    } else {
                        locationStatus = "GPS ready. Move outdoors or open Google Maps to refresh fix."
                    }
                }
            } catch (_: SecurityException) {
                locationStatus = "Location permission required."
            }
        } else {
            locationStatus = "Location permission denied. You can still search NGOs by city."
        }
    }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Card(
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
        ) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Google Maps — Live Location & Nearby Places", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                Text(locationStatus, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = {
                            val fine = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED
                            val coarse = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED
                            if (fine || coarse) {
                                LocationServices.getFusedLocationProviderClient(context).lastLocation
                                    .addOnSuccessListener { loc ->
                                        if (loc != null) onLocationResolved(loc.latitude, loc.longitude)
                                    }
                            } else {
                                locationLauncher.launch(
                                    arrayOf(
                                        Manifest.permission.ACCESS_FINE_LOCATION,
                                        Manifest.permission.ACCESS_COARSE_LOCATION
                                    )
                                )
                            }
                        },
                        modifier = Modifier.weight(1f).height(48.dp).testTag("maps_track_location_btn"),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Icon(Icons.Default.MyLocation, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Track GPS", maxLines = 1)
                    }
                    OutlinedButton(
                        onClick = {
                            GoogleEcosystemIntents.openMapsNearbySearch(
                                context = context,
                                query = "Verified NGOs and charity centers near me",
                                latitude = userLocation?.first,
                                longitude = userLocation?.second
                            )
                        },
                        modifier = Modifier.weight(1f).height(48.dp).testTag("maps_nearby_ngos_btn"),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Icon(Icons.Default.LocationOn, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Nearby Map", maxLines = 1)
                    }
                }
            }
        }

        Card(
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
        ) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Google Search — Verify NGOs & Causes", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    label = { Text("Search NGO Darpan, 80G, or cause on Google") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("google_web_search_input")
                )
                Button(
                    onClick = {
                        val q = searchQuery.ifBlank { "NGO Darpan verified NGOs India 80G" }
                        GoogleEcosystemIntents.openGoogleSearch(context, q)
                    },
                    modifier = Modifier.fillMaxWidth().height(48.dp).testTag("google_web_search_btn"),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Icon(Icons.Default.Search, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Search with Google")
                }
            }
        }

        Text("Navigate to Verified NGOs (Google Maps Routes)", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
        ngos.take(6).forEach { ngo ->
            Card(
                shape = RoundedCornerShape(14.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(ngo.name, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                        Text("${ngo.city}, ${ngo.state}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    OutlinedButton(
                        onClick = {
                            GoogleEcosystemIntents.openMapsNavigation(context, ngo.latitude, ngo.longitude, ngo.name)
                        },
                        modifier = Modifier.heightIn(min = 48.dp)
                    ) {
                        Icon(Icons.Default.Navigation, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Route")
                    }
                }
            }
        }
    }
}

@Composable
internal fun ServiceHeaderActionCard(
    title: String,
    subtitle: String,
    isConnected: Boolean,
    isBusy: Boolean,
    onRefresh: () -> Unit
) {
    Surface(
        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
        shape = RoundedCornerShape(14.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    if (isConnected) {
                        Icon(Icons.Default.CheckCircle, contentDescription = "Connected", tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(16.dp))
                    }
                }
                Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            OutlinedButton(
                onClick = onRefresh,
                enabled = !isBusy,
                modifier = Modifier.heightIn(min = 48.dp)
            ) {
                Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text(if (isConnected) "Sync" else "Connect")
            }
        }
    }
}
