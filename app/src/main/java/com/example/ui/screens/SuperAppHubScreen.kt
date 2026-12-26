package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Badge
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Emergency
import androidx.compose.material.icons.filled.Handshake
import androidx.compose.material.icons.filled.HomeWork
import androidx.compose.material.icons.filled.LocalHospital
import androidx.compose.material.icons.filled.Map
import androidx.compose.material.icons.filled.Restaurant
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.PlatformRole
import com.example.data.seed.AppStrings
import com.example.ui.components.ScreenHelpButton
import com.example.ui.theme.DisasterRed
import com.example.ui.theme.UrgentAmber

@Composable
fun SuperAppHubScreen(
    strings: AppStrings,
    role: PlatformRole,
    isAdmin: Boolean,
    emergencyCount: Int,
    facilityCount: Int,
    helpRequestCount: Int,
    programCount: Int,
    onBack: () -> Unit,
    onOpenVolunteerSystem: () -> Unit,
    onOpenFacilitiesKitchen: () -> Unit,
    onOpenEmergencyCentre: () -> Unit,
    onOpenPublicHelpRequests: () -> Unit,
    onOpenSocialServices: () -> Unit,
    onOpenGeminiAi: () -> Unit,
    onOpenGoogleHub: () -> Unit,
    onOpenAdminCentre: () -> Unit,
    totalNgoCount: Int = 0,
    onOpenNgoMap: () -> Unit = {}
) {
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
                    modifier = Modifier.size(48.dp).testTag("super_hub_back_btn")
                ) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                }
                Text("Services", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
            }
            ScreenHelpButton(
                screenTitle = "Services",
                plainExplanation = "Tap any service tile to open it.",
                dialogTitle = strings.helpDialogTitle,
                closeLabel = strings.closeBtn
            )
        }

        LazyColumn(
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            item {
                val countLabel = if (totalNgoCount > 0) "$totalNgoCount NGOs" else "All NGOs"
                SuperServiceTileCard(
                    title = "Live NGO Map",
                    subtitle = "$countLabel • India & Karnataka",
                    icon = Icons.Default.Map,
                    accentColor = MaterialTheme.colorScheme.primary,
                    testTag = "super_tile_ngo_map",
                    onClick = onOpenNgoMap
                )
            }
            item {
                SuperServiceTileCard(
                    title = "Emergency & SOS",
                    subtitle = "$emergencyCount active • Relief & shelters",
                    icon = Icons.Default.Emergency,
                    accentColor = DisasterRed,
                    testTag = "super_tile_emergency",
                    onClick = onOpenEmergencyCentre
                )
            }
            item {
                SuperServiceTileCard(
                    title = "Volunteer Hub",
                    subtitle = "QR ID, check-in & certificates",
                    icon = Icons.Default.Badge,
                    accentColor = MaterialTheme.colorScheme.primary,
                    testTag = "super_tile_volunteer",
                    onClick = onOpenVolunteerSystem
                )
            }
            item {
                SuperServiceTileCard(
                    title = "Facilities & Kitchen",
                    subtitle = "$facilityCount active • Meals & daily tasks",
                    icon = Icons.Default.Restaurant,
                    accentColor = MaterialTheme.colorScheme.primary,
                    testTag = "super_tile_facilities",
                    onClick = onOpenFacilitiesKitchen
                )
            }
            item {
                SuperServiceTileCard(
                    title = "Request Help",
                    subtitle = "$helpRequestCount mine • Private",
                    icon = Icons.Default.Handshake,
                    accentColor = UrgentAmber,
                    testTag = "super_tile_help_requests",
                    onClick = onOpenPublicHelpRequests
                )
            }
            item {
                SuperServiceTileCard(
                    title = "Community Programs",
                    subtitle = "$programCount listed • Health, Edu & more",
                    icon = Icons.Default.LocalHospital,
                    accentColor = MaterialTheme.colorScheme.primary,
                    testTag = "super_tile_social_modules",
                    onClick = onOpenSocialServices
                )
            }
            item {
                SuperServiceTileCard(
                    title = "AI Assistant",
                    subtitle = "Translate, match & summaries",
                    icon = Icons.Default.AutoAwesome,
                    accentColor = MaterialTheme.colorScheme.secondary,
                    testTag = "super_tile_gemini_ai",
                    onClick = onOpenGeminiAi
                )
            }
            item {
                SuperServiceTileCard(
                    title = "Google Workspace",
                    subtitle = "Calendar, Drive, Gmail & Sheets",
                    icon = Icons.Default.HomeWork,
                    accentColor = MaterialTheme.colorScheme.primary,
                    testTag = "super_tile_google_hub",
                    onClick = onOpenGoogleHub
                )
            }
            if (isAdmin) {
                item {
                    SuperServiceTileCard(
                        title = "Admin Controls",
                        subtitle = "Approvals, triage & audit logs",
                        icon = Icons.Default.AdminPanelSettings,
                        accentColor = MaterialTheme.colorScheme.primary,
                        testTag = "super_tile_admin_centre",
                        onClick = onOpenAdminCentre
                    )
                }
            }
        }
    }
}

@Composable
private fun SuperServiceTileCard(
    title: String,
    subtitle: String,
    icon: ImageVector,
    accentColor: Color,
    testTag: String,
    onClick: () -> Unit
) {
    Card(
        onClick = onClick,
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        modifier = Modifier
            .fillMaxWidth()
            .testTag(testTag)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = accentColor.copy(alpha = 0.13f),
                modifier = Modifier.size(44.dp)
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Icon(icon, contentDescription = title, tint = accentColor, modifier = Modifier.size(22.dp))
                }
            }
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Icon(
                imageVector = Icons.Default.ChevronRight,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(20.dp)
            )
        }
    }
}
