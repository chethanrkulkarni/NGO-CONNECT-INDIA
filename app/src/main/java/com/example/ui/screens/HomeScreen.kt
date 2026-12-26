package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Apps
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Campaign
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Emergency
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Handshake
import androidx.compose.material.icons.filled.HomeWork
import androidx.compose.material.icons.filled.Map
import androidx.compose.material.icons.filled.OfflinePin
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.VolunteerActivism
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.Campaign
import com.example.data.model.NgoOrganization
import com.example.data.model.UserProfile
import com.example.data.seed.AppStrings
import com.example.ui.components.DisasterReliefBanner
import com.example.ui.components.ScreenHelpButton
import com.example.ui.components.VerifiedBadgePill
import com.example.ui.components.formatIndianNumber
import com.example.ui.theme.UrgentAmber

@Composable
fun HomeScreen(
    strings: AppStrings,
    userName: String,
    profile: UserProfile?,
    offlineMode: Boolean,
    ngos: List<NgoOrganization>,
    campaigns: List<Campaign>,
    recentlyViewedIds: List<String>,
    onOpenNgo: (String) -> Unit,
    onQuickGive50: (NgoOrganization) -> Unit,
    onGoVolunteer: () -> Unit,
    onGoEmergencyHelp: () -> Unit,
    onGoExplore: () -> Unit,
    connectedGoogleCount: Int = 0,
    onOpenGoogleHub: () -> Unit = {},
    onOpenSuperAppHub: () -> Unit = {},
    onOpenPublicHelp: () -> Unit = {},
    onOpenGeminiAi: () -> Unit = {},
    onOpenNgoMap: () -> Unit = {}
) {
    val disasterCampaign = campaigns.firstOrNull { it.disasterMode }
    val ngoOfTheDay = ngos.firstOrNull { it.id == "ngo_01" } ?: ngos.firstOrNull()
    val recentNgos = recentlyViewedIds.mapNotNull { id -> ngos.firstOrNull { it.id == id } }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Header + Help button
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "${strings.homeGreeting}, ${profile?.name?.ifBlank { userName } ?: userName}",
                        style = MaterialTheme.typography.headlineSmall,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "${ngos.size} NGOs • India",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                ScreenHelpButton(
                    screenTitle = strings.tabHome,
                    plainExplanation = "This is your Home screen. Tap Give ₹50 for fast help, Volunteer to find work near you, or Need Help for blood donors and free helplines.",
                    dialogTitle = strings.helpDialogTitle,
                    closeLabel = strings.closeBtn
                )
            }
        }

        if (offlineMode) {
            item {
                Surface(
                    color = MaterialTheme.colorScheme.primaryContainer,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Default.OfflinePin, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = "Offline mode is on. Saved NGOs and receipts are ready without internet.",
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                }
            }
        }

        // Disaster Relief Mode Top Banner
        if (disasterCampaign != null) {
            item {
                DisasterReliefBanner(
                    title = strings.disasterBannerTitle,
                    subtitle = "${disasterCampaign.title} • ${disasterCampaign.city}. Tap to help families now.",
                    onDonateClick = { onOpenNgo(disasterCampaign.ngoId) }
                )
            }
        }

        // Hero Banner + 3 Big Friendly Action Buttons
        item {
            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
            ) {
                Column {
                    Image(
                        painter = painterResource(id = R.drawable.img_hero_banner),
                        contentDescription = "Indian NGOs helping communities",
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(140.dp),
                        contentScale = ContentScale.Crop
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        QuickActionTile(
                            label = strings.quickDonateBtn,
                            icon = Icons.Default.Favorite,
                            containerColor = MaterialTheme.colorScheme.primaryContainer,
                            contentColor = MaterialTheme.colorScheme.primary,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("home_quick_donate_btn"),
                            onClick = { ngoOfTheDay?.let(onQuickGive50) }
                        )
                        QuickActionTile(
                            label = strings.quickVolunteerBtn,
                            icon = Icons.Default.VolunteerActivism,
                            containerColor = MaterialTheme.colorScheme.secondaryContainer,
                            contentColor = MaterialTheme.colorScheme.secondary,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("home_quick_volunteer_btn"),
                            onClick = onGoVolunteer
                        )
                        QuickActionTile(
                            label = strings.quickHelpBtn,
                            icon = Icons.Default.Emergency,
                            containerColor = MaterialTheme.colorScheme.tertiaryContainer,
                            contentColor = UrgentAmber,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("home_quick_help_btn"),
                            onClick = onGoEmergencyHelp
                        )
                    }
                }
            }
        }

        // Minimal 2x2 Quick Services Grid
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    MinimalServiceTile(
                        title = "Live Map",
                        subtitle = "${ngos.size} NGOs",
                        icon = Icons.Default.Map,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.weight(1f).testTag("home_all_ngos_map_card"),
                        onClick = onOpenNgoMap
                    )
                    MinimalServiceTile(
                        title = "All Services",
                        subtitle = "Volunteering & more",
                        icon = Icons.Default.Apps,
                        tint = MaterialTheme.colorScheme.secondary,
                        modifier = Modifier.weight(1f).testTag("home_open_all_services_btn"),
                        onClick = onOpenSuperAppHub
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    MinimalServiceTile(
                        title = "Ask Help",
                        subtitle = "Confidential",
                        icon = Icons.Default.Handshake,
                        tint = UrgentAmber,
                        modifier = Modifier.weight(1f).testTag("home_open_public_help_btn"),
                        onClick = onOpenPublicHelp
                    )
                    MinimalServiceTile(
                        title = "AI Tools",
                        subtitle = "Smart helper",
                        icon = Icons.Default.AutoAwesome,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.weight(1f).testTag("home_open_gemini_ai_btn"),
                        onClick = onOpenGeminiAi
                    )
                }
            }
        }

        // Compact 1-line Google Workspace Row
        item {
            Surface(
                onClick = onOpenGoogleHub,
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("home_google_hub_card")
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.HomeWork,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(22.dp)
                    )
                    Text(
                        text = "Google Workspace",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.weight(1f)
                    )
                    Text(
                        text = "$connectedGoogleCount linked",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Icon(
                        imageVector = Icons.Default.ChevronRight,
                        contentDescription = "Open Google Workspace",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }

        // Personal Impact Summary
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                ImpactMetricChip(
                    value = "₹${formatIndianNumber(profile?.totalDonatedInr ?: 0L)}",
                    label = "Given",
                    modifier = Modifier.weight(1f)
                )
                ImpactMetricChip(
                    value = "${profile?.volunteerHours ?: 0L} hrs",
                    label = "Volunteered",
                    modifier = Modifier.weight(1f)
                )
                ImpactMetricChip(
                    value = "${profile?.givingStreakDays ?: 0L}",
                    label = "Kind Acts",
                    modifier = Modifier.weight(1f)
                )
            }
        }

        // Daily NGO of the Day
        if (ngoOfTheDay != null) {
            item {
                Text(
                    text = strings.ngoOfTheDayTitle,
                    style = MaterialTheme.typography.titleLarge
                )
                Spacer(Modifier.height(8.dp))
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onOpenNgo(ngoOfTheDay.id) }
                        .testTag("ngo_of_the_day_card"),
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.4f))
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            VerifiedBadgePill(verified = true, text = strings.verifiedText)
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Default.Star, contentDescription = null, tint = UrgentAmber, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text(
                                    text = "${ngoOfTheDay.ratingAverage} • Trust ${ngoOfTheDay.trustScore}%",
                                    style = MaterialTheme.typography.labelMedium
                                )
                            }
                        }
                        Spacer(Modifier.height(8.dp))
                        Text(ngoOfTheDay.name, style = MaterialTheme.typography.titleLarge)
                        Text(
                            text = "${ngoOfTheDay.tagline} • ${ngoOfTheDay.city}, ${ngoOfTheDay.state}",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(Modifier.height(10.dp))
                        Button(
                            onClick = { onOpenNgo(ngoOfTheDay.id) },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Text("See Full Report & Donate")
                        }
                    }
                }
            }
        }

        // Urgent & Festival Campaigns
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Active Campaigns", style = MaterialTheme.typography.titleLarge)
                Text(
                    text = "See all ${ngos.size} NGOs",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier
                        .clickable(onClick = onGoExplore)
                        .padding(8.dp)
                        .testTag("see_all_ngos_link")
                )
            }
        }

        items(campaigns.take(4), key = { it.id }) { campaign ->
            val progress = (campaign.raisedInr.toFloat() / campaign.goalInr.coerceAtLeast(1L).toFloat()).coerceIn(0f, 1f)
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onOpenNgo(campaign.ngoId) },
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            Icons.Default.Campaign,
                            contentDescription = null,
                            tint = if (campaign.urgent) UrgentAmber else MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = "${campaign.ngoName} • ${campaign.city}",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                    Spacer(Modifier.height(6.dp))
                    Text(campaign.title, style = MaterialTheme.typography.titleMedium)
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = campaign.story,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(Modifier.height(10.dp))
                    LinearProgressIndicator(
                        progress = { progress },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(8.dp)
                            .clip(RoundedCornerShape(4.dp))
                    )
                    Spacer(Modifier.height(6.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "₹${formatIndianNumber(campaign.raisedInr)} raised",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "Goal ₹${formatIndianNumber(campaign.goalInr)} • Ends ${campaign.endDateText}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }

        // Recently Viewed NGOs
        if (recentNgos.isNotEmpty()) {
            item {
                Text("Recently Viewed NGOs", style = MaterialTheme.typography.titleLarge)
                Spacer(Modifier.height(8.dp))
                LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    items(recentNgos, key = { it.id }) { ngo ->
                        Card(
                            modifier = Modifier
                                .width(220.dp)
                                .clickable { onOpenNgo(ngo.id) },
                            shape = RoundedCornerShape(16.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                        ) {
                            Column(modifier = Modifier.padding(14.dp)) {
                                Text(ngo.primaryCause, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                                Spacer(Modifier.height(4.dp))
                                Text(ngo.name, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text("${ngo.city}, ${ngo.state}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun QuickActionTile(
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    containerColor: Color,
    contentColor: Color,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(14.dp),
        color = containerColor,
        modifier = modifier.height(78.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Box(
                modifier = Modifier
                    .size(32.dp)
                    .clip(CircleShape)
                    .background(contentColor.copy(alpha = 0.15f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, contentDescription = null, tint = contentColor, modifier = Modifier.size(18.dp))
            }
            Spacer(Modifier.height(6.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = contentColor,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun MinimalServiceTile(
    title: String,
    subtitle: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    tint: Color,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        modifier = modifier
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(tint.copy(alpha = 0.13f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(20.dp))
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun ImpactMetricChip(
    value: String,
    label: String,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
    ) {
        Column(
            modifier = Modifier.padding(vertical = 12.dp, horizontal = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = value,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.primary,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
