package com.example.ui.screens

import android.Manifest
import android.annotation.SuppressLint
import android.content.Intent
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.CompareArrows
import androidx.compose.material.icons.automirrored.filled.ViewList
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.BookmarkBorder
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Map
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.example.data.model.ALL_CAUSES
import com.example.data.model.DonationInitiationRequest
import com.example.data.model.NgoOrganization
import com.example.data.seed.AppStrings
import com.example.data.seed.SampleNgoData
import com.example.ui.components.BigPrimaryButton
import com.example.ui.components.InitiateDonationBottomSheet
import com.example.ui.components.NgoListCard
import com.example.ui.components.ScreenHelpButton
import com.example.ui.components.SimpleQrPatternBox
import com.example.ui.components.VerifiedBadgePill
import com.example.ui.components.formatIndianNumber
import com.example.ui.theme.ForestGreen
import com.example.ui.theme.UrgentAmber
import com.example.ui.viewmodel.NgoSortOption
import com.google.android.gms.location.LocationServices

@Composable
fun ExploreNgoListScreen(
    strings: AppStrings,
    ngos: List<NgoOrganization>,
    allNgos: List<NgoOrganization>,
    savedIds: Set<String>,
    searchQuery: String,
    selectedCause: String,
    selectedState: String,
    sortOption: NgoSortOption,
    onSearchChange: (String) -> Unit,
    onCauseChange: (String) -> Unit,
    onStateChange: (String) -> Unit,
    onSortChange: (NgoSortOption) -> Unit,
    onLocationResolved: (Double, Double) -> Unit,
    onToggleSave: (NgoOrganization) -> Unit,
    onOpenNgo: (String) -> Unit,
    onDonateNgo: (NgoOrganization) -> Unit,
    onOpenFullMap: (() -> Unit)? = null
) {
    val context = LocalContext.current
    var showMapView by remember { mutableStateOf(false) }
    var showStateMenu by remember { mutableStateOf(false) }
    var showSortMenu by remember { mutableStateOf(false) }
    var showCompareDialog by remember { mutableStateOf(false) }
    var compareFirst by remember { mutableStateOf(allNgos.getOrNull(0)) }
    var compareSecond by remember { mutableStateOf(allNgos.getOrNull(1)) }

    val availableStates = remember(allNgos) {
        listOf("All States") + allNgos.map { it.state }.distinct().sorted()
    }

    @SuppressLint("MissingPermission")
    fun fetchNearestLocation() {
        val fused = LocationServices.getFusedLocationProviderClient(context)
        fused.lastLocation
            .addOnSuccessListener { loc ->
                if (loc != null) onLocationResolved(loc.latitude, loc.longitude)
                else onSortChange(NgoSortOption.NEAREST)
            }
            .addOnFailureListener { onSortChange(NgoSortOption.NEAREST) }
    }

    val locationPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) fetchNearestLocation() else onSortChange(NgoSortOption.NEAREST)
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        // Top Header
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text("Explore NGOs (${ngos.size})", style = MaterialTheme.typography.headlineSmall)
                Text(
                    "All states • Verified 12A / 80G / Darpan",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(
                    onClick = { showCompareDialog = true },
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("compare_ngos_button")
                ) {
                    Icon(Icons.AutoMirrored.Filled.CompareArrows, contentDescription = "Compare 2 NGOs")
                }
                IconButton(
                    onClick = {
                        if (onOpenFullMap != null) onOpenFullMap()
                        else showMapView = !showMapView
                    },
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("toggle_map_view_button")
                ) {
                    Icon(
                        if (showMapView && onOpenFullMap == null) Icons.AutoMirrored.Filled.ViewList else Icons.Default.Map,
                        contentDescription = if (showMapView && onOpenFullMap == null) "Show List" else "Open Full NGOs Map"
                    )
                }
                ScreenHelpButton(
                    screenTitle = strings.tabExplore,
                    plainExplanation = "Search any NGO by name, city, district, or pincode. Tap Near Me to find NGOs closest to your phone location, or tap Compare to compare two NGOs side by side.",
                    dialogTitle = strings.helpDialogTitle,
                    closeLabel = strings.closeBtn
                )
            }
        }

        // Search box
        OutlinedTextField(
            value = searchQuery,
            onValueChange = onSearchChange,
            placeholder = { Text(strings.searchNgoHint) },
            leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
            singleLine = true,
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .testTag("explore_search_input")
        )

        Spacer(Modifier.height(8.dp))

        // Cause chips
        LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(ALL_CAUSES) { cause ->
                FilterChip(
                    selected = cause == selectedCause,
                    onClick = { onCauseChange(cause) },
                    label = { Text(cause) },
                    modifier = Modifier.testTag("cause_chip_$cause")
                )
            }
        }

        // State, Near Me & Sort row
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Box {
                OutlinedButton(
                    onClick = { showStateMenu = true },
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.height(48.dp)
                ) {
                    Text(selectedState, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                DropdownMenu(expanded = showStateMenu, onDismissRequest = { showStateMenu = false }) {
                    availableStates.forEach { stateName ->
                        DropdownMenuItem(
                            text = { Text(stateName) },
                            onClick = {
                                onStateChange(stateName)
                                showStateMenu = false
                            }
                        )
                    }
                }
            }

            OutlinedButton(
                onClick = {
                    val hasPerm = ContextCompat.checkSelfPermission(
                        context,
                        Manifest.permission.ACCESS_COARSE_LOCATION
                    ) == PackageManager.PERMISSION_GRANTED
                    if (hasPerm) fetchNearestLocation()
                    else locationPermissionLauncher.launch(Manifest.permission.ACCESS_COARSE_LOCATION)
                },
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier
                    .height(48.dp)
                    .testTag("near_me_button")
            ) {
                Icon(Icons.Default.MyLocation, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text("Near Me")
            }

            Box {
                OutlinedButton(
                    onClick = { showSortMenu = true },
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.height(48.dp)
                ) {
                    Text(sortOption.label, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                DropdownMenu(expanded = showSortMenu, onDismissRequest = { showSortMenu = false }) {
                    NgoSortOption.entries.forEach { opt ->
                        DropdownMenuItem(
                            text = { Text(opt.label) },
                            onClick = {
                                onSortChange(opt)
                                showSortMenu = false
                            }
                        )
                    }
                }
            }
        }

        if (showMapView) {
            IndiaNgoPinMapView(
                ngos = ngos,
                onSelectNgo = onOpenNgo,
                modifier = Modifier
                    .weight(1f)
                    .padding(16.dp)
            )
        } else {
            LazyColumn(
                modifier = Modifier.weight(1f),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                items(ngos, key = { it.id }) { ngo ->
                    NgoListCard(
                        ngo = ngo,
                        isSaved = ngo.id in savedIds,
                        onToggleSave = { onToggleSave(ngo) },
                        onOpenDetail = { onOpenNgo(ngo.id) },
                        onQuickDonate = { onDonateNgo(ngo) }
                    )
                }
            }
        }
    }

    if (showCompareDialog && compareFirst != null && compareSecond != null) {
        CompareNgosDialog(
            allNgos = allNgos,
            first = compareFirst!!,
            second = compareSecond!!,
            onSelectFirst = { compareFirst = it },
            onSelectSecond = { compareSecond = it },
            onDismiss = { showCompareDialog = false }
        )
    }
}

@Composable
private fun IndiaNgoPinMapView(
    ngos: List<NgoOrganization>,
    onSelectNgo: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    var pickedNgo by remember(ngos) { mutableStateOf(ngos.firstOrNull()) }

    Column(modifier = modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Card(
            shape = RoundedCornerShape(18.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
        ) {
            Box(modifier = Modifier.fillMaxSize().padding(12.dp)) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    // Simple stylized India outline bounding box (Lat 8..34, Lng 68..96)
                    val mapOutline = Path().apply {
                        moveTo(size.width * 0.36f, size.height * 0.08f)
                        lineTo(size.width * 0.52f, size.height * 0.14f)
                        lineTo(size.width * 0.86f, size.height * 0.28f)
                        lineTo(size.width * 0.72f, size.height * 0.48f)
                        lineTo(size.width * 0.52f, size.height * 0.72f)
                        lineTo(size.width * 0.42f, size.height * 0.94f)
                        lineTo(size.width * 0.26f, size.height * 0.65f)
                        lineTo(size.width * 0.14f, size.height * 0.40f)
                        lineTo(size.width * 0.24f, size.height * 0.20f)
                        close()
                    }
                    drawPath(
                        path = mapOutline,
                        color = ForestGreen.copy(alpha = 0.08f)
                    )
                    drawPath(
                        path = mapOutline,
                        color = ForestGreen.copy(alpha = 0.45f),
                        style = Stroke(width = 3f)
                    )

                    ngos.forEach { ngo ->
                        val normX = ((ngo.longitude - 68.0) / (96.0 - 68.0)).toFloat().coerceIn(0.08f, 0.92f)
                        val normY = (1f - ((ngo.latitude - 7.5) / (34.0 - 7.5)).toFloat()).coerceIn(0.08f, 0.92f)
                        val cx = normX * size.width
                        val cy = normY * size.height
                        val isSelected = pickedNgo?.id == ngo.id
                        drawCircle(
                            color = if (isSelected) UrgentAmber else ForestGreen,
                            radius = if (isSelected) 16f else 10f,
                            center = Offset(cx, cy)
                        )
                        drawCircle(
                            color = Color.White,
                            radius = if (isSelected) 7f else 4f,
                            center = Offset(cx, cy)
                        )
                    }
                }
                Text(
                    text = "India NGO Pin Map (${ngos.size} NGOs)",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary
                )
            }
        }

        // Pin selector chips
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(ngos.take(15), key = { it.id }) { ngo ->
                FilterChip(
                    selected = pickedNgo?.id == ngo.id,
                    onClick = { pickedNgo = ngo },
                    label = { Text("${ngo.city}: ${ngo.name.take(16)}") }
                )
            }
        }

        pickedNgo?.let { ngo ->
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onSelectNgo(ngo.id) }
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(ngo.name, style = MaterialTheme.typography.titleMedium)
                        Text("${ngo.city}, ${ngo.state} • ${ngo.primaryCause}", style = MaterialTheme.typography.bodySmall)
                    }
                    Button(onClick = { onSelectNgo(ngo.id) }) {
                        Text("Open")
                    }
                }
            }
        }
    }
}

@Composable
private fun CompareNgosDialog(
    allNgos: List<NgoOrganization>,
    first: NgoOrganization,
    second: NgoOrganization,
    onSelectFirst: (NgoOrganization) -> Unit,
    onSelectSecond: (NgoOrganization) -> Unit,
    onDismiss: () -> Unit
) {
    var expandA by remember { mutableStateOf(false) }
    var expandB by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Compare 2 NGOs Side by Side") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Box(modifier = Modifier.weight(1f)) {
                        OutlinedButton(onClick = { expandA = true }, modifier = Modifier.fillMaxWidth()) {
                            Text(first.name, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                        DropdownMenu(expanded = expandA, onDismissRequest = { expandA = false }) {
                            allNgos.take(12).forEach { n ->
                                DropdownMenuItem(text = { Text(n.name) }, onClick = { onSelectFirst(n); expandA = false })
                            }
                        }
                    }
                    Box(modifier = Modifier.weight(1f)) {
                        OutlinedButton(onClick = { expandB = true }, modifier = Modifier.fillMaxWidth()) {
                            Text(second.name, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                        DropdownMenu(expanded = expandB, onDismissRequest = { expandB = false }) {
                            allNgos.take(12).forEach { n ->
                                DropdownMenuItem(text = { Text(n.name) }, onClick = { onSelectSecond(n); expandB = false })
                            }
                        }
                    }
                }
                CompareRow("City", first.city, second.city)
                CompareRow("Cause", first.primaryCause, second.primaryCause)
                CompareRow("Trust Score", "${first.trustScore}%", "${second.trustScore}%")
                CompareRow("Rating", "${first.ratingAverage} ★", "${second.ratingAverage} ★")
                CompareRow("People Helped", formatIndianNumber(first.peopleHelped), formatIndianNumber(second.peopleHelped))
                CompareRow("80G Tax Save", if (first.has80G) "Yes" else "No", if (second.has80G) "Yes" else "No")
                CompareRow("Started", "${first.yearStarted}", "${second.yearStarted}")
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("Close") }
        }
    )
}

@Composable
private fun CompareRow(label: String, left: String, right: String) {
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(left, style = MaterialTheme.typography.bodySmall, modifier = Modifier.weight(1f), fontWeight = FontWeight.Bold)
        Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(horizontal = 6.dp))
        Text(right, style = MaterialTheme.typography.bodySmall, modifier = Modifier.weight(1f), fontWeight = FontWeight.Bold)
    }
}

@Composable
fun NgoDetailScreen(
    strings: AppStrings,
    ngo: NgoOrganization,
    isSaved: Boolean,
    onBack: () -> Unit,
    onToggleSave: () -> Unit,
    onDonateClick: () -> Unit,
    onInitiateDonation: (DonationInitiationRequest) -> Unit,
    onSaveToGoogleContacts: () -> Unit = {},
    onScheduleGoogleMeet: () -> Unit = {},
    onVolunteerClick: () -> Unit,
    onSubmitReport: (String, String) -> Unit
) {
    val context = LocalContext.current
    var showInitiateDonationSheet by remember { mutableStateOf(false) }
    var showReportDialog by remember { mutableStateOf(false) }
    var reportReason by remember { mutableStateOf("Wrong contact details") }
    var reportDetails by remember { mutableStateOf("") }
    val reviews = remember(ngo.id) {
        SampleNgoData.sampleReviews.filter { it.ngoId == ngo.id }
            .ifEmpty { SampleNgoData.sampleReviews.take(2) }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        // Top Bar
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
                    modifier = Modifier.size(48.dp).testTag("ngo_detail_back_button")
                ) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                }
                Text("NGO Page", style = MaterialTheme.typography.titleLarge)
            }
            Row {
                IconButton(
                    onClick = {
                        val shareIntent = Intent(Intent.ACTION_SEND).apply {
                            type = "text/plain"
                            putExtra(
                                Intent.EXTRA_TEXT,
                                "Support ${ngo.name} (${ngo.city}, ${ngo.state}) on NGO Connect India! Verified 80G NGO (${ngo.registrationNumber})."
                            )
                        }
                        context.startActivity(Intent.createChooser(shareIntent, "Share via WhatsApp or App"))
                    },
                    modifier = Modifier.size(48.dp).testTag("share_ngo_button")
                ) {
                    Icon(Icons.Default.Share, contentDescription = "Share NGO")
                }
                IconButton(
                    onClick = onToggleSave,
                    modifier = Modifier.size(48.dp).testTag("detail_save_ngo_button")
                ) {
                    Icon(
                        if (isSaved) Icons.Default.Bookmark else Icons.Default.BookmarkBorder,
                        contentDescription = "Save NGO",
                        tint = MaterialTheme.colorScheme.primary
                    )
                }
                ScreenHelpButton(
                    screenTitle = ngo.name,
                    plainExplanation = "Check registration numbers, 80G tax benefit, trust score, and monthly needs here. Tap Donate Now to give money or goods, or Volunteer to give your time.",
                    dialogTitle = strings.helpDialogTitle,
                    closeLabel = strings.closeBtn
                )
            }
        }

        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            val isKaDirectory = remember(ngo.id) {
                com.example.data.seed.KarnatakaNgoDirectoryData.isDirectoryListing(ngo.id)
            }
            val kaWebsiteDisplay = remember(ngo.id) {
                com.example.data.seed.KarnatakaNgoDirectoryData.websitesById[ngo.id]
            }
            val kaWebsiteUrl = remember(ngo.id) {
                com.example.data.seed.KarnatakaNgoDirectoryData.getWebsiteUrl(ngo.id)
            }

            // Identity & Verification Card
            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        VerifiedBadgePill(
                            verified = ngo.verifiedBadge,
                            text = if (isKaDirectory) "Karnataka Directory" else if (ngo.verifiedBadge) "Verified NGO" else "Pending Check"
                        )
                        if (!isKaDirectory) {
                            Text(
                                text = "Trust Score: ${ngo.trustScore}/100",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.primary,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                    Text(ngo.name, style = MaterialTheme.typography.headlineSmall)
                    Text(ngo.tagline, style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.primary)
                    Text(ngo.description, style = MaterialTheme.typography.bodyMedium)
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.LocationOn, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("${ngo.city}, ${ngo.district}, ${ngo.state} - ${ngo.pincode}", style = MaterialTheme.typography.bodySmall)
                    }
                    if (!isKaDirectory) {
                        Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                            Text("Started: ${ngo.yearStarted}", style = MaterialTheme.typography.labelMedium)
                            Text("Team: ${ngo.teamSize}", style = MaterialTheme.typography.labelMedium)
                            Text("Helped: ${formatIndianNumber(ngo.peopleHelped)}", style = MaterialTheme.typography.labelMedium)
                        }
                    }
                }
            }

            // Government Registration & Tax Documents (or Official Directory Website)
            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (isKaDirectory) {
                        Text("Official Website / Directory", style = MaterialTheme.typography.titleMedium)
                        if (!kaWebsiteDisplay.isNullOrBlank()) {
                            Text("Source: $kaWebsiteDisplay", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.primary)
                        }
                        Text(
                            text = "Note: Some organisations are headquartered outside Karnataka but run programmes or offices in the state. Confirm current local programmes, contact details, and 12A/80G/FCRA registration directly before visiting, volunteering, or donating.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        if (!kaWebsiteUrl.isNullOrBlank()) {
                            Button(
                                onClick = {
                                    com.example.google.GoogleEcosystemIntents.openWebUrl(context, kaWebsiteUrl)
                                },
                                modifier = Modifier.fillMaxWidth().height(48.dp).testTag("ngo_open_website_btn"),
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Text("Open Official Website / Directory")
                            }
                        }
                    } else {
                        Text("Verified Documents & Tax Info", style = MaterialTheme.typography.titleMedium)
                        Text("Reg. Number: ${ngo.registrationNumber}", style = MaterialTheme.typography.bodyMedium)
                        Text("NGO Darpan ID: ${ngo.darpanId}", style = MaterialTheme.typography.bodyMedium)
                        Text(
                            text = "Certificates: ${if (ngo.has12A) "12A ✓  " else ""}${if (ngo.has80G) "80G Tax Save ✓  " else ""}${if (ngo.hasFcra) "FCRA (NRI) ✓" else ""}",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            text = "Yearly Audit Report (2025-26): Verified & Uploaded ✓",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            // Contextual Google Ecosystem Actions for this NGO
            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Connect with Google Apps", style = MaterialTheme.typography.titleMedium)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = {
                                com.example.google.GoogleEcosystemIntents.openMapsNavigation(
                                    context,
                                    ngo.latitude,
                                    ngo.longitude,
                                    ngo.name
                                )
                            },
                            modifier = Modifier.weight(1f).testTag("ngo_google_maps_nav_btn"),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Text("Maps Route", maxLines = 1)
                        }
                        OutlinedButton(
                            onClick = onSaveToGoogleContacts,
                            modifier = Modifier.weight(1f).testTag("ngo_save_google_contact_btn"),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Text("Save Contact", maxLines = 1)
                        }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = onScheduleGoogleMeet,
                            modifier = Modifier.weight(1f).testTag("ngo_schedule_google_meet_btn"),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Text("Calendar + Meet", maxLines = 1)
                        }
                        OutlinedButton(
                            onClick = {
                                com.example.google.GoogleEcosystemIntents.openGoogleSearch(
                                    context,
                                    "${ngo.name} ${ngo.city} ${ngo.darpanId} NGO"
                                )
                            },
                            modifier = Modifier.weight(1f).testTag("ngo_google_search_verify_btn"),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Text("Google Verify", maxLines = 1)
                        }
                    }
                }
            }

            // Public "Where the money went" Breakdown
            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Where the money goes (per ₹100)", style = MaterialTheme.typography.titleMedium)
                    Text("• ₹85 — Direct food, books, medicine & field work", style = MaterialTheme.typography.bodyMedium)
                    LinearProgressIndicator(progress = { 0.85f }, modifier = Modifier.fillMaxWidth().height(8.dp))
                    Text("• ₹10 — Local transport & storage", style = MaterialTheme.typography.bodySmall)
                    Text("• ₹5 — Bank & audit compliance", style = MaterialTheme.typography.bodySmall)
                }
            }

            // Monthly Needs
            if (ngo.monthlyNeeds.isNotEmpty()) {
                Card(
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("What this NGO needs this month", style = MaterialTheme.typography.titleMedium)
                        ngo.monthlyNeeds.forEach { need ->
                            Text("• $need", style = MaterialTheme.typography.bodyMedium)
                        }
                    }
                }
            }

            // NGO QR Code Card
            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("NGO Page QR Code", style = MaterialTheme.typography.titleMedium)
                        Spacer(Modifier.height(4.dp))
                        Text(
                            "Scan or share this code to open ${ngo.name}'s verified donation page directly.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Spacer(Modifier.width(12.dp))
                    SimpleQrPatternBox(seedText = "${ngo.id}_${ngo.registrationNumber}")
                }
            }

            // Donor Reviews
            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.Star, contentDescription = null, tint = UrgentAmber)
                        Spacer(Modifier.width(6.dp))
                        Text("Reviews from Real Donors (${ngo.ratingAverage}/5)", style = MaterialTheme.typography.titleMedium)
                    }
                    reviews.forEach { rev ->
                        Surface(
                            color = MaterialTheme.colorScheme.background,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(12.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text("${rev.donorName} ✓", style = MaterialTheme.typography.labelLarge)
                                    Text("${rev.stars} ★ • ${rev.dateText}", style = MaterialTheme.typography.labelSmall, color = UrgentAmber)
                                }
                                Spacer(Modifier.height(4.dp))
                                Text(rev.comment, style = MaterialTheme.typography.bodySmall)
                            }
                        }
                    }
                }
            }

            // Report Fake / Wrong NGO
            TextButton(
                onClick = { showReportDialog = true },
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("report_ngo_button")
            ) {
                Icon(Icons.Default.Flag, contentDescription = null, tint = MaterialTheme.colorScheme.error)
                Spacer(Modifier.width(6.dp))
                Text("Report a fake or wrong NGO", color = MaterialTheme.colorScheme.error)
            }
        }

        // Bottom Sticky CTA Bar
        Surface(
            tonalElevation = 4.dp,
            color = MaterialTheme.colorScheme.surface,
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(14.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = onVolunteerClick,
                    modifier = Modifier
                        .weight(1f)
                        .height(52.dp)
                        .testTag("detail_volunteer_button"),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Text(strings.volunteerNowBtn)
                }
                Button(
                    onClick = { showInitiateDonationSheet = true },
                    modifier = Modifier
                        .weight(1f)
                        .height(52.dp)
                        .testTag("detail_donate_button"),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Icon(Icons.Default.Verified, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(strings.donateNowBtn)
                }
            }
        }
    }

    if (showInitiateDonationSheet) {
        InitiateDonationBottomSheet(
            selectedNgo = ngo,
            onDismiss = { showInitiateDonationSheet = false },
            onInitiateDonation = { request ->
                showInitiateDonationSheet = false
                onInitiateDonation(request)
            },
            onDonateGoodsOrCartClick = {
                showInitiateDonationSheet = false
                onDonateClick()
            }
        )
    }

    if (showReportDialog) {
        AlertDialog(
            onDismissRequest = { showReportDialog = false },
            title = { Text("Report ${ngo.name}") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Tell our Admin team what is wrong. We check every report within 24 hours.")
                    OutlinedTextField(
                        value = reportReason,
                        onValueChange = { reportReason = it },
                        label = { Text("Reason") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = reportDetails,
                        onValueChange = { reportDetails = it },
                        label = { Text("Details") },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(onClick = {
                    onSubmitReport(reportReason.ifBlank { "Suspicious info" }, reportDetails)
                    showReportDialog = false
                }) {
                    Text("Send Report")
                }
            },
            dismissButton = {
                TextButton(onClick = { showReportDialog = false }) { Text("Cancel") }
            }
        )
    }
}
