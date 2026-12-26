package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.LinkOff
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.model.DonationRecord
import com.example.data.model.NgoOrganization
import com.example.data.seed.AppStrings
import com.example.google.GoogleWorkspaceService
import com.example.google.GoogleWorkspaceUiState
import com.example.google.GoogleWorkspaceViewModel
import com.example.ui.components.ScreenHelpButton

@Composable
fun GoogleWorkspaceHubScreen(
    strings: AppStrings,
    state: GoogleWorkspaceUiState,
    viewModel: GoogleWorkspaceViewModel,
    ngos: List<NgoOrganization>,
    donations: List<DonationRecord>,
    userLocation: Pair<Double, Double>?,
    onLocationResolved: (Double, Double) -> Unit,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    var activeSection by remember { mutableIntStateOf(0) }
    val sections = listOf(
        "Permissions",
        "Calendar & Meet",
        "Gmail",
        "Drive & Photos",
        "Tasks & Contacts",
        "Sheets & Docs",
        "Maps & Search"
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        // Top Header Bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(
                    onClick = onBack,
                    modifier = Modifier.size(48.dp).testTag("google_hub_back_button")
                ) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                }
                Column {
                    Text("Google Workspace Hub", style = MaterialTheme.typography.titleLarge)
                    Text(
                        "${state.connectedServices.size}/${GoogleWorkspaceService.entries.size} services authorized",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }
            ScreenHelpButton(
                screenTitle = "Google Workspace Hub",
                plainExplanation = "Connect only the Google apps you want to use with NGO Connect India. Each app asks for permission on Google's official screen only when needed, and you can disconnect or revoke access anytime.",
                dialogTitle = strings.helpDialogTitle,
                closeLabel = strings.closeBtn
            )
        }

        if (state.busyService != null) {
            LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
        }

        // Scrollable Section Tabs
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            sections.forEachIndexed { index, label ->
                FilterChip(
                    selected = activeSection == index,
                    onClick = { activeSection = index },
                    label = { Text(label) },
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("google_hub_tab_$index")
                )
            }
        }

        // Main Scrollable Body
        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Inline error or status feedback banner
            state.errorMessage?.let { err ->
                Surface(
                    color = MaterialTheme.colorScheme.errorContainer,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = err,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onErrorContainer,
                            modifier = Modifier.weight(1f)
                        )
                        TextButton(onClick = { viewModel.clearMessages() }) {
                            Text("Dismiss")
                        }
                    }
                }
            }

            state.statusMessage?.let { msg ->
                Surface(
                    color = MaterialTheme.colorScheme.primaryContainer,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = msg,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.weight(1f)
                        )
                        TextButton(onClick = { viewModel.clearMessages() }) {
                            Text("OK")
                        }
                    }
                }
            }

            when (activeSection) {
                0 -> PermissionsAndIdentityPanel(
                    state = state,
                    viewModel = viewModel,
                    onOpenGoogleAccountSettings = {
                        context.startActivity(viewModel.buildManagePermissionsIntent())
                    }
                )
                1 -> CalendarAndMeetPanel(state = state, viewModel = viewModel)
                2 -> GmailPanel(state = state, viewModel = viewModel)
                3 -> DriveAndPhotosPanel(state = state, viewModel = viewModel, donations = donations)
                4 -> TasksAndContactsPanel(state = state, viewModel = viewModel)
                5 -> SheetsAndDocsPanel(
                    state = state,
                    viewModel = viewModel,
                    donations = donations,
                    donorName = state.identity.displayName.ifBlank { "Donor" }
                )
                6 -> MapsAndSearchPanel(
                    ngos = ngos,
                    userLocation = userLocation,
                    onLocationResolved = onLocationResolved
                )
            }
        }
    }

    // Drive text file preview modal
    state.downloadedFilePreview?.let { (name, text) ->
        AlertDialog(
            onDismissRequest = { viewModel.clearFilePreview() },
            title = { Text(name) },
            text = {
                Text(
                    text = text.ifBlank { "(Empty file)" },
                    style = MaterialTheme.typography.bodySmall
                )
            },
            confirmButton = {
                TextButton(onClick = { viewModel.clearFilePreview() }) { Text("Close") }
            }
        )
    }
}

@Composable
private fun PermissionsAndIdentityPanel(
    state: GoogleWorkspaceUiState,
    viewModel: GoogleWorkspaceViewModel,
    onOpenGoogleAccountSettings: () -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        // Verified Identity & Active Session Card
        Card(
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f)),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.3f))
        ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.Default.VerifiedUser, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    Text("Verified Google Identity", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                }
                Text(state.identity.displayName.ifBlank { "Signed-in Google User" }, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.SemiBold)
                Text(state.identity.email, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text(
                    text = if (state.identity.sessionActive && state.identity.emailVerified) {
                        "OAuth 2.0 & Firebase session verified • Tokens stay in memory only"
                    } else {
                        "Signed in via Google Identity Services"
                    },
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary
                )
            }
        }

        // Security explanation
        Surface(
            color = MaterialTheme.colorScheme.surface,
            shape = RoundedCornerShape(14.dp),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Default.Security, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                Spacer(Modifier.width(10.dp))
                Text(
                    text = "Permissions are requested one app at a time on Google's official consent screen. Revoke any service below anytime.",
                    style = MaterialTheme.typography.bodySmall
                )
            }
        }

        // Incremental OAuth service cards
        GoogleWorkspaceService.entries.forEach { service ->
            val connected = service in state.connectedServices
            val busy = state.busyService == service
            Card(
                shape = RoundedCornerShape(14.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(
                    width = if (connected) 1.5.dp else 1.dp,
                    color = if (connected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
                )
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text(service.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                if (connected) {
                                    Icon(Icons.Default.CheckCircle, contentDescription = "Connected", tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(16.dp))
                                }
                            }
                            Text(service.description, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        if (connected) {
                            OutlinedButton(
                                onClick = { viewModel.revokeService(service) },
                                enabled = !busy,
                                modifier = Modifier.weight(1f).height(48.dp).testTag("revoke_${service.name.lowercase()}"),
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Icon(Icons.Default.LinkOff, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Revoke Access")
                            }
                        } else {
                            Button(
                                onClick = { viewModel.connectService(service) },
                                enabled = !busy,
                                modifier = Modifier.weight(1f).height(48.dp).testTag("connect_${service.name.lowercase()}"),
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Text("Connect ${service.shortLabel}")
                            }
                        }
                    }
                }
            }
        }

        OutlinedButton(
            onClick = onOpenGoogleAccountSettings,
            modifier = Modifier.fillMaxWidth().height(50.dp).testTag("manage_google_account_permissions_btn"),
            shape = RoundedCornerShape(12.dp)
        ) {
            Icon(Icons.AutoMirrored.Filled.OpenInNew, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(8.dp))
            Text("Manage All Permissions in Google Account")
        }
    }
}
