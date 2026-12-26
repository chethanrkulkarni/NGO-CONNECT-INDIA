package com.example.ui.components

import android.speech.tts.TextToSpeech
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.HelpOutline
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.BookmarkBorder
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.NgoOrganization
import com.example.ui.theme.DisasterRed
import com.example.ui.theme.DisasterRedBg
import com.example.ui.theme.ForestGreen
import com.example.ui.theme.UrgentAmber
import com.example.ui.theme.UrgentAmberBg
import java.util.Locale

@Composable
fun BigPrimaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    enabled: Boolean = true,
    testTag: String = "primary_action_button"
) {
    Button(
        onClick = onClick,
        enabled = enabled,
        modifier = modifier
            .fillMaxWidth()
            .height(54.dp)
            .testTag(testTag),
        shape = RoundedCornerShape(14.dp),
        colors = ButtonDefaults.buttonColors(
            containerColor = MaterialTheme.colorScheme.primary,
            contentColor = MaterialTheme.colorScheme.onPrimary
        )
    ) {
        if (icon != null) {
            Icon(icon, contentDescription = null, modifier = Modifier.size(22.dp))
            Spacer(Modifier.width(10.dp))
        }
        Text(
            text = text,
            style = MaterialTheme.typography.labelLarge,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
fun BigSecondaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    testTag: String = "secondary_action_button"
) {
    OutlinedButton(
        onClick = onClick,
        modifier = modifier
            .fillMaxWidth()
            .height(52.dp)
            .testTag(testTag),
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary)
    ) {
        if (icon != null) {
            Icon(icon, contentDescription = null, modifier = Modifier.size(20.dp))
            Spacer(Modifier.width(8.dp))
        }
        Text(
            text = text,
            style = MaterialTheme.typography.labelLarge,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

/**
 * Every screen has a "?" help button with plain explanation + built-in Android voice read-aloud.
 */
@Composable
fun ScreenHelpButton(
    screenTitle: String,
    plainExplanation: String,
    dialogTitle: String = "About this screen",
    closeLabel: String = "Got it"
) {
    var showDialog by remember { mutableStateOf(false) }
    val context = LocalContext.current
    var tts by remember { mutableStateOf<TextToSpeech?>(null) }

    DisposableEffect(context) {
        val engine = TextToSpeech(context) { status ->
            if (status == TextToSpeech.SUCCESS) {
                tts?.language = Locale("en", "IN")
            }
        }
        tts = engine
        onDispose {
            engine.stop()
            engine.shutdown()
        }
    }

    IconButton(
        onClick = { showDialog = true },
        modifier = Modifier
            .size(48.dp)
            .testTag("screen_help_button")
            .semantics { contentDescription = "Help for $screenTitle" }
    ) {
        Icon(
            imageVector = Icons.AutoMirrored.Filled.HelpOutline,
            contentDescription = "Help",
            tint = MaterialTheme.colorScheme.primary
        )
    }

    if (showDialog) {
        AlertDialog(
            onDismissRequest = {
                tts?.stop()
                showDialog = false
            },
            title = {
                Text(
                    text = "$dialogTitle: $screenTitle",
                    style = MaterialTheme.typography.titleLarge
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(
                        text = plainExplanation,
                        style = MaterialTheme.typography.bodyLarge
                    )
                    FilledTonalButton(
                        onClick = {
                            tts?.speak(plainExplanation, TextToSpeech.QUEUE_FLUSH, null, "help_tts")
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("voice_help_button")
                    ) {
                        Icon(Icons.AutoMirrored.Filled.VolumeUp, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text("Listen (Voice Help)")
                    }
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        tts?.stop()
                        showDialog = false
                    },
                    modifier = Modifier.testTag("close_help_dialog_button")
                ) {
                    Text(closeLabel, style = MaterialTheme.typography.labelLarge)
                }
            }
        )
    }
}

@Composable
fun VerifiedBadgePill(
    verified: Boolean,
    text: String = if (verified) "Verified NGO" else "Pending Check"
) {
    val bg = if (verified) MaterialTheme.colorScheme.primaryContainer else UrgentAmberBg
    val fg = if (verified) MaterialTheme.colorScheme.primary else UrgentAmber
    Surface(
        color = bg,
        shape = RoundedCornerShape(50),
        modifier = Modifier.padding(vertical = 2.dp)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = if (verified) Icons.Default.Verified else Icons.Default.Warning,
                contentDescription = null,
                tint = fg,
                modifier = Modifier.size(16.dp)
            )
            Spacer(Modifier.width(4.dp))
            Text(
                text = text,
                style = MaterialTheme.typography.labelSmall,
                color = fg,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

@Composable
fun NgoListCard(
    ngo: NgoOrganization,
    isSaved: Boolean,
    onToggleSave: () -> Unit,
    onOpenDetail: () -> Unit,
    onQuickDonate: () -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier
            .fillMaxWidth()
            .clickable(onClick = onOpenDetail)
            .testTag("ngo_card_${ngo.id}"),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        val isKaDirectory = com.example.data.seed.KarnatakaNgoDirectoryData.isDirectoryListing(ngo.id)
                        VerifiedBadgePill(
                            verified = ngo.verifiedBadge,
                            text = if (isKaDirectory) "Karnataka Directory" else if (ngo.verifiedBadge) "Verified NGO" else "Pending Check"
                        )
                        Surface(
                            color = MaterialTheme.colorScheme.secondaryContainer,
                            shape = RoundedCornerShape(50)
                        ) {
                            Text(
                                text = ngo.primaryCause,
                                style = MaterialTheme.typography.labelSmall,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                color = MaterialTheme.colorScheme.onSecondaryContainer
                            )
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = ngo.name,
                        style = MaterialTheme.typography.titleLarge,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = ngo.tagline,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                IconButton(
                    onClick = onToggleSave,
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("save_ngo_btn_${ngo.id}")
                ) {
                    Icon(
                        imageVector = if (isSaved) Icons.Default.Bookmark else Icons.Default.BookmarkBorder,
                        contentDescription = if (isSaved) "Remove saved NGO" else "Save NGO",
                        tint = MaterialTheme.colorScheme.primary
                    )
                }
            }

            Spacer(Modifier.height(10.dp))

            val isKaDirectoryCard = com.example.data.seed.KarnatakaNgoDirectoryData.isDirectoryListing(ngo.id)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                    Icon(
                        Icons.Default.LocationOn,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(Modifier.width(4.dp))
                    Text(
                        text = "${ngo.city}, ${ngo.state}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                if (!isKaDirectoryCard) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            Icons.Default.Star,
                            contentDescription = null,
                            tint = UrgentAmber,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(Modifier.width(3.dp))
                        Text(
                            text = "${ngo.ratingAverage} • Trust ${ngo.trustScore}%",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }

            val kaWebsite = com.example.data.seed.KarnatakaNgoDirectoryData.websitesById[ngo.id]
            if (isKaDirectoryCard && !kaWebsite.isNullOrBlank()) {
                Spacer(Modifier.height(6.dp))
                Text(
                    text = "Directory / Website: $kaWebsite • Confirm details directly",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            } else if (ngo.has80G) {
                Spacer(Modifier.height(6.dp))
                Text(
                    text = "80G Tax Saving • Helped ${formatIndianNumber(ngo.peopleHelped)} people",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary
                )
            }

            Spacer(Modifier.height(12.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = onOpenDetail,
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("view_ngo_btn_${ngo.id}"),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Text("View Details")
                }
                Button(
                    onClick = onQuickDonate,
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("donate_ngo_btn_${ngo.id}"),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Text("Donate")
                }
            }
        }
    }
}

@Composable
fun DisasterReliefBanner(
    title: String,
    subtitle: String,
    onDonateClick: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onDonateClick)
            .testTag("disaster_relief_banner"),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = DisasterRedBg),
        border = BorderStroke(1.dp, DisasterRed.copy(alpha = 0.35f))
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(CircleShape)
                    .background(DisasterRed),
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Default.Warning, contentDescription = null, tint = Color.White)
            }
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    color = DisasterRed,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = Color(0xFF5C1010)
                )
            }
        }
    }
}

/**
 * Deterministic visual QR code pattern for NGO pages and Volunteer QR Check-in passes.
 */
@Composable
fun SimpleQrPatternBox(
    seedText: String,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = Color.White,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        modifier = modifier
    ) {
        Canvas(
            modifier = Modifier
                .size(132.dp)
                .padding(12.dp)
        ) {
            val grid = 11
            val cell = size.width / grid
            val hash = seedText.hashCode()
            for (r in 0 until grid) {
                for (c in 0 until grid) {
                    val isCorner =
                        (r < 3 && c < 3) ||
                            (r < 3 && c >= grid - 3) ||
                            (r >= grid - 3 && c < 3)
                    val bit = ((hash ushr ((r * 3 + c) % 30)) and 1) == 1
                    if (isCorner || bit) {
                        drawRect(
                            color = Color(0xFF111C15),
                            topLeft = Offset(c * cell, r * cell),
                            size = Size(cell * 0.88f, cell * 0.88f)
                        )
                    }
                }
            }
        }
    }
}

/**
 * Simple monthly donation bar graph for NGO Dashboard using Compose Canvas.
 */
@Composable
fun SimpleDonationBarChart(
    monthlyValues: List<Pair<String, Long>>,
    modifier: Modifier = Modifier
) {
    val maxVal = (monthlyValues.maxOfOrNull { it.second } ?: 1L).coerceAtLeast(1L)
    val barColor = ForestGreen
    val trackColor = MaterialTheme.colorScheme.primaryContainer

    Column(modifier = modifier.fillMaxWidth()) {
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(140.dp)
        ) {
            val count = monthlyValues.size.coerceAtLeast(1)
            val slotWidth = size.width / count
            val barWidth = slotWidth * 0.52f
            monthlyValues.forEachIndexed { index, (_, value) ->
                val x = index * slotWidth + (slotWidth - barWidth) / 2f
                drawRect(
                    color = trackColor,
                    topLeft = Offset(x, 0f),
                    size = Size(barWidth, size.height)
                )
                val barHeight = (value.toFloat() / maxVal.toFloat()) * size.height
                drawRect(
                    color = barColor,
                    topLeft = Offset(x, size.height - barHeight),
                    size = Size(barWidth, barHeight)
                )
            }
        }
        Spacer(Modifier.height(6.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceAround
        ) {
            monthlyValues.forEach { (month, _) ->
                Text(
                    text = month,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

fun formatIndianNumber(n: Long): String {
    return when {
        n >= 100000L -> String.format(Locale.US, "%.1f Lakh", n / 100000.0)
        n >= 1000L -> "%,d".format(Locale.US, n)
        else -> n.toString()
    }
}
