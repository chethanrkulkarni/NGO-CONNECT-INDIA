package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Autorenew
import androidx.compose.material.icons.filled.CardGiftcard
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.ReceiptLong
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material.icons.filled.VolunteerActivism
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.NgoOrganization
import com.example.data.seed.KarnatakaNgoDirectoryData
import com.example.ui.theme.DeepGreen
import com.example.ui.theme.ForestGreen
import com.example.ui.theme.UrgentAmber
import com.example.ui.theme.VerifiedBlue

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun DonateHeroBanner(
    activeMode: DonationStructureMode,
    totalNgoCount: Int,
    helpContent: @Composable () -> Unit
) {
    val gradient = Brush.linearGradient(
        colors = listOf(DeepGreen, ForestGreen)
    )
    Surface(
        shape = RoundedCornerShape(22.dp),
        color = Color.Transparent,
        tonalElevation = 2.dp,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("donate_hero_banner")
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(gradient)
                .padding(18.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Donate",
                            style = MaterialTheme.typography.headlineSmall,
                            color = Color.White,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = when (activeMode) {
                                DonationStructureMode.ONE_TIME -> "Direct gift • $totalNgoCount NGOs"
                                DonationStructureMode.MONTHLY -> "Recurring • Pause anytime"
                                DonationStructureMode.SPONSOR -> "Complete care kits"
                                DonationStructureMode.OCCASION -> "Gift with tribute card"
                                DonationStructureMode.GOODS -> "Food, books & essentials"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = Color.White.copy(alpha = 0.9f)
                        )
                    }
                    Surface(
                        color = Color.White.copy(alpha = 0.92f),
                        shape = CircleShape
                    ) {
                        helpContent()
                    }
                }
            }
        }
    }
}

@Composable
private fun HeroTrustChip(icon: ImageVector, label: String) {
    Surface(
        color = Color.White.copy(alpha = 0.16f),
        shape = RoundedCornerShape(50)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Icon(icon, contentDescription = null, tint = Color.White, modifier = Modifier.size(14.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = Color.White,
                fontWeight = FontWeight.SemiBold
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun VerifiedNgoSelectorCard(
    ngo: NgoOrganization,
    isKaDirectory: Boolean,
    allNgoCount: Int,
    onChangeClick: () -> Unit,
    onNeedClick: (String) -> Unit
) {
    val accent = if (isKaDirectory) UrgentAmber else MaterialTheme.colorScheme.primary
    Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.5.dp, accent.copy(alpha = 0.45f)),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("donate_selected_ngo_card")
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = if (isKaDirectory) Icons.Default.Warning else Icons.Default.Verified,
                        contentDescription = if (isKaDirectory) "Directory listing" else "Verified NGO",
                        tint = accent,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = if (isKaDirectory) "Selected NGO • KA Directory" else "Selected Verified NGO",
                        style = MaterialTheme.typography.labelLarge,
                        color = accent,
                        fontWeight = FontWeight.Bold
                    )
                }
                OutlinedButton(
                    onClick = onChangeClick,
                    shape = RoundedCornerShape(12.dp),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("donate_change_ngo_btn")
                ) {
                    Icon(Icons.Default.SwapHoriz, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Change ($allNgoCount)", maxLines = 1)
                }
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(onClick = onChangeClick),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = ngo.name,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(
                        Icons.Default.LocationOn,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(14.dp)
                    )
                    Text(
                        text = "${ngo.city}, ${ngo.state} • ${ngo.primaryCause}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            if (isKaDirectory) {
                SmallTagPill("KA Directory • Verify 80G directly", UrgentAmber)
            } else {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    if (ngo.has80G) SmallTagPill("80G", MaterialTheme.colorScheme.primary)
                    if (ngo.has12A) SmallTagPill("12A", VerifiedBlue)
                    if (ngo.hasFcra) SmallTagPill("FCRA", UrgentAmber)
                    SmallTagPill("${ngo.trustScore}% Trust", MaterialTheme.colorScheme.primary)
                }
            }

            // Urgent goal bar when the selected NGO has an active urgent need
            if (ngo.urgentNeedGoalInr > 0L && ngo.urgentNeedTitle.isNotBlank()) {
                val progress = (ngo.urgentNeedRaisedInr.toFloat() / ngo.urgentNeedGoalInr.coerceAtLeast(1L).toFloat())
                    .coerceIn(0f, 1f)
                Surface(
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            text = "Urgent Need: ${ngo.urgentNeedTitle}",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold
                        )
                        LinearProgressIndicator(
                            progress = { progress },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(6.dp)
                                .clip(RoundedCornerShape(3.dp))
                        )
                        Text(
                            text = "₹${formatIndianNumber(ngo.urgentNeedRaisedInr)} raised of ₹${formatIndianNumber(ngo.urgentNeedGoalInr)}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            // Interactive Monthly Needs chips — tap any need to auto-match goods/note
            if (ngo.monthlyNeeds.isNotEmpty()) {
                Text(
                    text = "What ${ngo.name.take(24)} needs now (tap to match):",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(ngo.monthlyNeeds) { need ->
                        Surface(
                            onClick = { onNeedClick(need) },
                            shape = RoundedCornerShape(50),
                            color = MaterialTheme.colorScheme.surfaceVariant,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                            modifier = Modifier.minimumInteractiveComponentSize()
                        ) {
                            Text(
                                text = "+ $need",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SmallTagPill(text: String, color: Color) {
    Surface(
        color = color.copy(alpha = 0.12f),
        shape = RoundedCornerShape(50)
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall,
            color = color,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
        )
    }
}

@Composable
fun DonationNgoPickerDialog(
    allNgos: List<NgoOrganization>,
    selectedNgoId: String,
    onSelect: (NgoOrganization) -> Unit,
    onDismiss: () -> Unit
) {
    var pickerQuery by remember { mutableStateOf("") }
    var filterKey by remember { mutableStateOf("All") }
    val filters = listOf("All", "Verified 80G", "Karnataka", "Disaster", "KA Directory")

    val matches = remember(allNgos, pickerQuery, filterKey) {
        DonateStructureCatalog.filterNgosForPicker(
            ngos = allNgos,
            query = pickerQuery,
            filterKey = filterKey,
            isDirectoryFn = KarnatakaNgoDirectoryData::isDirectoryListing
        )
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Choose NGO (${matches.size}/${allNgos.size})") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = pickerQuery,
                    onValueChange = { pickerQuery = it },
                    label = { Text("Search name, city, state, or cause") },
                    leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("donate_ngo_picker_search")
                )
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(filters) { f ->
                        FilterChip(
                            selected = filterKey == f,
                            onClick = { filterKey = f },
                            label = { Text(f) },
                            modifier = Modifier.testTag("donate_picker_filter_$f")
                        )
                    }
                }
                if (matches.isEmpty()) {
                    Text(
                        text = "No NGOs match this search. Try clearing filters.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(vertical = 16.dp)
                    )
                } else {
                    LazyColumn(modifier = Modifier.heightIn(max = 310.dp)) {
                        items(matches, key = { it.id }) { ngo ->
                            val isDir = KarnatakaNgoDirectoryData.isDirectoryListing(ngo.id)
                            val isSelected = ngo.id == selectedNgoId
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(
                                        if (isSelected) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.6f)
                                        else Color.Transparent
                                    )
                                    .clickable { onSelect(ngo) }
                                    .padding(horizontal = 8.dp, vertical = 10.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = ngo.name,
                                        style = MaterialTheme.typography.bodyLarge,
                                        fontWeight = FontWeight.SemiBold,
                                        modifier = Modifier.weight(1f),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    if (isSelected) {
                                        Icon(
                                            Icons.Default.CheckCircle,
                                            contentDescription = "Selected",
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                                Text(
                                    text = "${ngo.city}, ${ngo.state} • ${ngo.primaryCause}" +
                                        if (isDir) " • KA Directory" else if (ngo.has80G) " • 80G Verified" else "",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = if (isDir) UrgentAmber else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            HorizontalDivider()
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("Close") }
        }
    )
}

@Composable
fun DonationStructureSelector(
    selectedMode: DonationStructureMode,
    onSelectMode: (DonationStructureMode) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text("Choose Giving Structure", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            DonationStructureMode.entries.forEach { mode ->
                val selected = mode == selectedMode
                val icon = when (mode) {
                    DonationStructureMode.ONE_TIME -> Icons.Default.Favorite
                    DonationStructureMode.MONTHLY -> Icons.Default.Autorenew
                    DonationStructureMode.SPONSOR -> Icons.Default.VolunteerActivism
                    DonationStructureMode.OCCASION -> Icons.Default.CardGiftcard
                    DonationStructureMode.GOODS -> Icons.Default.Inventory2
                }
                Surface(
                    onClick = { onSelectMode(mode) },
                    shape = RoundedCornerShape(14.dp),
                    color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surface,
                    border = BorderStroke(
                        width = if (selected) 1.5.dp else 1.dp,
                        color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline
                    ),
                    tonalElevation = if (selected) 2.dp else 0.dp,
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 74.dp)
                        .testTag("donate_mode_${mode.key}")
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 3.dp, vertical = 10.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Icon(
                            imageVector = icon,
                            contentDescription = mode.title,
                            tint = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = mode.title,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun ImpactBreakdownCard(
    amount: Long,
    currency: String,
    has80G: Boolean,
    isKaDirectory: Boolean,
    csrMatch: Boolean,
    zeroFee: Boolean,
    frequencyLabel: String
) {
    val split = remember(amount) { DonateStructureCatalog.splitTransparencyAmounts(amount) }
    val taxEst = remember(amount, currency, has80G, isKaDirectory) {
        DonateStructureCatalog.estimated80GTaxSaving(
            amountInr = amount,
            currency = currency,
            has80G = has80G && !isKaDirectory,
            isMoney = true
        )
    }
    val symbol = if (currency == "USD") "$" else "₹"
    val totalEffectiveImpact = if (csrMatch) amount * 2L else amount

    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.25f)),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("donate_impact_breakdown_card")
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "Your Impact Breakdown",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "$frequencyLabel • ${if (zeroFee) "₹0 platform fee" else "Standard fee applied"}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Surface(
                    color = MaterialTheme.colorScheme.primary,
                    shape = RoundedCornerShape(50)
                ) {
                    Text(
                        text = "$symbol${formatIndianNumber(totalEffectiveImpact)}${if (csrMatch) " (2×)" else ""}",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onPrimary,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
            }

            // Stacked proportional allocation bar (85% / 10% / 5%)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(10.dp)
                    .clip(RoundedCornerShape(5.dp))
            ) {
                Box(modifier = Modifier.weight(0.85f).height(10.dp).background(ForestGreen))
                Box(modifier = Modifier.weight(0.10f).height(10.dp).background(VerifiedBlue))
                Box(modifier = Modifier.weight(0.05f).height(10.dp).background(UrgentAmber))
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                SplitLegendItem("Field (85%)", "$symbol${split.directFieldInr}", ForestGreen)
                SplitLegendItem("Supplies (10%)", "$symbol${split.logisticsInr}", VerifiedBlue)
                SplitLegendItem("Audit (5%)", "$symbol${split.auditComplianceInr}", UrgentAmber)
            }

            AnimatedVisibility(visible = taxEst != null) {
                taxEst?.let { est ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "Est. 80G tax saving",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = "~₹${formatIndianNumber(est.estimatedSavingInr)}*",
                            style = MaterialTheme.typography.labelMedium,
                            color = ForestGreen,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }

            if (taxEst == null && currency == "INR") {
                Text(
                    text = if (isKaDirectory) "Confirm 80G directly with NGO." else "Standard receipt issued.",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun SplitLegendItem(label: String, value: String, color: Color) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        Box(modifier = Modifier.size(8.dp).clip(CircleShape).background(color))
        Column {
            Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(value, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
fun TributeCardPreview(
    occasion: DonationOccasion,
    dedicatedTo: String,
    ngoName: String,
    amountLabel: String
) {
    val gradient = Brush.linearGradient(
        colors = listOf(
            MaterialTheme.colorScheme.tertiaryContainer,
            MaterialTheme.colorScheme.primaryContainer
        )
    )
    Card(
        shape = RoundedCornerShape(18.dp),
        border = BorderStroke(1.5.dp, UrgentAmber.copy(alpha = 0.55f)),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("donate_tribute_preview_card")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(gradient)
                .padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Icon(
                Icons.Default.CardGiftcard,
                contentDescription = "Tribute gift card",
                tint = UrgentAmber,
                modifier = Modifier.size(26.dp)
            )
            Text(
                text = occasion.cardHeadline,
                style = MaterialTheme.typography.labelMedium,
                color = UrgentAmber,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = dedicatedTo.ifBlank { "Someone Special" },
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                fontStyle = FontStyle.Italic,
                textAlign = TextAlign.Center
            )
            Text(
                text = "A gift of $amountLabel supporting $ngoName",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                Icon(Icons.Default.Star, contentDescription = null, tint = UrgentAmber, modifier = Modifier.size(14.dp))
                Text(
                    text = "Included on your shareable digital receipt",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}
