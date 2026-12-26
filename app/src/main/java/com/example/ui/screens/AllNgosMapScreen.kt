package com.example.ui.screens

import android.Manifest
import android.annotation.SuppressLint
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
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
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ViewList
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Directions
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.VolunteerActivism
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SmallFloatingActionButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.example.data.model.ALL_CAUSES
import com.example.data.model.NgoOrganization
import com.example.data.seed.AppStrings
import com.example.data.seed.KarnatakaNgoDirectoryData
import com.example.google.GoogleEcosystemIntents
import com.example.ui.components.OsmTileLoader
import com.example.ui.components.ScreenHelpButton
import com.example.ui.components.SlippyMapMath
import com.example.ui.components.VerifiedBadgePill
import com.example.ui.theme.DisasterRed
import com.example.ui.theme.ForestGreen
import com.example.ui.theme.UrgentAmber
import com.google.android.gms.location.LocationServices
import kotlinx.coroutines.launch
import kotlin.math.ceil
import kotlin.math.floor
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.math.sqrt

private val INDIA_CENTER = 20.5937 to 78.9629
private val KARNATAKA_CENTER = 14.3000 to 76.2500
private val BENGALURU_CENTER = 12.9716 to 77.5946
private val MYSURU_CENTER = 12.3052 to 76.6450

// Simplified geographic outline of mainland India (lat, lng) for offline vector fallback
private val INDIA_OUTLINE_COORDS = listOf(
    35.5 to 74.5, 34.5 to 77.8, 32.5 to 78.8, 30.2 to 80.3, 28.0 to 81.5,
    27.0 to 85.0, 27.6 to 88.2, 26.8 to 89.8, 28.2 to 94.5, 27.6 to 97.2,
    25.8 to 95.0, 23.0 to 93.0, 22.0 to 91.5, 21.8 to 88.6, 20.2 to 86.8,
    18.0 to 83.6, 15.8 to 80.8, 13.0 to 80.3, 10.2 to 79.8, 8.1 to 77.5,
    9.5 to 76.3, 12.5 to 74.9, 15.4 to 73.8, 19.0 to 72.8, 21.5 to 72.6,
    22.8 to 69.0, 24.3 to 68.8, 26.9 to 69.6, 29.8 to 73.2, 32.4 to 74.6
)

/**
 * Standalone interactive NGO Map feature displaying all NGOs (pan-India + Karnataka directory)
 * on one zoomable, pannable OpenStreetMap tile canvas with clustering, offline vector fallback,
 * GPS Near-Me distance, filters, and direct Open / Donate / Volunteer / Directions actions.
 */
@Composable
fun AllNgosMapScreen(
    strings: AppStrings,
    allNgos: List<NgoOrganization>,
    userLocation: Pair<Double, Double>?,
    onLocationResolved: (Double, Double) -> Unit,
    onBack: () -> Unit,
    onOpenNgo: (String) -> Unit,
    onDonateNgo: (NgoOrganization) -> Unit,
    onVolunteerNgo: (NgoOrganization) -> Unit
) {
    val context = LocalContext.current
    val density = LocalDensity.current
    val textMeasurer = rememberTextMeasurer()
    val tileLoader = remember(context) { OsmTileLoader(context) }

    // Camera state
    var centerLat by remember { mutableDoubleStateOf(INDIA_CENTER.first) }
    var centerLng by remember { mutableDoubleStateOf(INDIA_CENTER.second) }
    var zoom by remember { mutableDoubleStateOf(5.0) }

    // Filters
    var searchQuery by remember { mutableStateOf("") }
    var regionFilter by remember { mutableStateOf("All") } // All, Karnataka, Directory, Disaster
    var causeFilter by remember { mutableStateOf("All") }

    // Selection & dialogs
    var selectedNgo by remember { mutableStateOf<NgoOrganization?>(null) }
    var clusterDialogNgos by remember { mutableStateOf<List<NgoOrganization>?>(null) }
    var showAllFilteredDialog by remember { mutableStateOf(false) }

    val secondaryPinColor = MaterialTheme.colorScheme.secondary
    val userDotColor = Color(0xFF1A73E8)
    val gridColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.25f)
    val offlineLandColor = ForestGreen.copy(alpha = 0.08f)
    val offlineBorderColor = ForestGreen.copy(alpha = 0.45f)

    val filteredNgos = remember(allNgos, searchQuery, regionFilter, causeFilter) {
        val q = searchQuery.trim().lowercase()
        allNgos.filter { ngo ->
            val regionOk = when (regionFilter) {
                "Karnataka" -> ngo.state.equals("Karnataka", ignoreCase = true)
                "Directory" -> KarnatakaNgoDirectoryData.isDirectoryListing(ngo.id)
                "Disaster" -> ngo.disasterRelief || ngo.primaryCause.equals("Disaster", ignoreCase = true)
                else -> true
            }
            val causeOk = causeFilter == "All" ||
                ngo.primaryCause.equals(causeFilter, ignoreCase = true) ||
                ngo.causes.any { it.equals(causeFilter, ignoreCase = true) }
            val queryOk = q.isEmpty() ||
                ngo.name.lowercase().contains(q) ||
                ngo.city.lowercase().contains(q) ||
                ngo.district.lowercase().contains(q) ||
                ngo.state.lowercase().contains(q) ||
                ngo.pincode.contains(q)
            regionOk && causeOk && queryOk && (ngo.latitude != 0.0 || ngo.longitude != 0.0)
        }
    }

    val tileCache = remember { mutableStateMapOf<String, ImageBitmap>() }
    var tileTrigger by remember { mutableIntStateOf(0) }

    @SuppressLint("MissingPermission")
    fun locateUserAndZoom() {
        val fused = LocationServices.getFusedLocationProviderClient(context)
        fused.lastLocation.addOnSuccessListener { loc ->
            if (loc != null) {
                onLocationResolved(loc.latitude, loc.longitude)
                centerLat = loc.latitude
                centerLng = loc.longitude
                zoom = 11.2
            } else {
                centerLat = BENGALURU_CENTER.first
                centerLng = BENGALURU_CENTER.second
                zoom = 11.0
            }
        }.addOnFailureListener {
            centerLat = KARNATAKA_CENTER.first
            centerLng = KARNATAKA_CENTER.second
            zoom = 7.0
        }
    }

    val locationPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) locateUserAndZoom()
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        // Header bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                IconButton(
                    onClick = onBack,
                    modifier = Modifier.size(48.dp).testTag("all_ngos_map_back_btn")
                ) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                }
                Column {
                    Text("All NGOs Live Map", style = MaterialTheme.typography.titleLarge)
                    Text(
                        "${filteredNgos.size} NGOs pinned • Zoom & tap pins",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(
                    onClick = { showAllFilteredDialog = true },
                    modifier = Modifier.size(48.dp).testTag("map_open_list_btn")
                ) {
                    Icon(Icons.AutoMirrored.Filled.ViewList, contentDescription = "Browse all mapped NGOs")
                }
                ScreenHelpButton(
                    screenTitle = "All NGOs Live Map",
                    plainExplanation = "See all verified NGOs and all 35 Karnataka directory NGOs on one interactive map. Pinch or use +/- to zoom, drag to pan, tap a number cluster to zoom into a city, or tap any pin to open, donate, volunteer, or get Google Maps directions.",
                    dialogTitle = strings.helpDialogTitle,
                    closeLabel = strings.closeBtn
                )
            }
        }

        // Search input
        OutlinedTextField(
            value = searchQuery,
            onValueChange = { searchQuery = it },
            placeholder = { Text("Search NGO, city, state, or pincode") },
            leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
            trailingIcon = {
                if (searchQuery.isNotBlank()) {
                    IconButton(onClick = { searchQuery = "" }) {
                        Icon(Icons.Default.Close, contentDescription = "Clear search")
                    }
                }
            },
            singleLine = true,
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp)
                .testTag("map_search_input")
        )

        Spacer(Modifier.height(6.dp))

        // Region & type filter chips
        LazyRow(
            contentPadding = PaddingValues(horizontal = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            val kaCount = allNgos.count { it.state.equals("Karnataka", ignoreCase = true) }
            val dirCount = allNgos.count { KarnatakaNgoDirectoryData.isDirectoryListing(it.id) }
            val disasterCount = allNgos.count { it.disasterRelief || it.primaryCause.equals("Disaster", ignoreCase = true) }
            val chips = listOf(
                "All" to "All (${allNgos.size})",
                "Karnataka" to "Karnataka ($kaCount)",
                "Directory" to "KA Directory ($dirCount)",
                "Disaster" to "Disaster ($disasterCount)"
            )
            items(chips, key = { it.first }) { (key, label) ->
                FilterChip(
                    selected = regionFilter == key,
                    onClick = {
                        regionFilter = key
                        when (key) {
                            "Karnataka", "Directory" -> {
                                centerLat = KARNATAKA_CENTER.first
                                centerLng = KARNATAKA_CENTER.second
                                zoom = 6.7
                            }
                            else -> {
                                centerLat = INDIA_CENTER.first
                                centerLng = INDIA_CENTER.second
                                zoom = 5.0
                            }
                        }
                    },
                    label = { Text(label) },
                    modifier = Modifier.testTag("map_region_chip_$key")
                )
            }
        }

        // Cause filter chips
        LazyRow(
            contentPadding = PaddingValues(horizontal = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            items(ALL_CAUSES) { cause ->
                FilterChip(
                    selected = causeFilter == cause,
                    onClick = { causeFilter = cause },
                    label = { Text(cause) },
                    modifier = Modifier.testTag("map_cause_chip_$cause")
                )
            }
        }

        // Interactive Slippy-Tile Map Canvas
        BoxWithConstraints(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 6.dp)
                .clip(RoundedCornerShape(18.dp))
                .background(Color(0xFFEAF2EC))
        ) {
            val viewportWidthPx = with(density) { maxWidth.toPx() }
            val viewportHeightPx = with(density) { maxHeight.toPx() }
            val intZoom = zoom.roundToInt().coerceIn(4, 15)

            val clusters = remember(
                filteredNgos, centerLat, centerLng, zoom, viewportWidthPx, viewportHeightPx
            ) {
                SlippyMapMath.clusterNgos(
                    ngos = filteredNgos,
                    centerLat = centerLat,
                    centerLng = centerLng,
                    zoom = zoom,
                    viewportWidthPx = viewportWidthPx,
                    viewportHeightPx = viewportHeightPx
                )
            }
            val latestClusters by rememberUpdatedState(clusters)
            val latestCenterLat by rememberUpdatedState(centerLat)
            val latestCenterLng by rememberUpdatedState(centerLng)
            val latestZoom by rememberUpdatedState(zoom)

            // Fetch visible OpenStreetMap tiles asynchronously
            LaunchedEffect(intZoom, centerLat, centerLng, viewportWidthPx, viewportHeightPx, tileTrigger) {
                val (cWx, cWy) = SlippyMapMath.latLngToWorldPx(centerLat, centerLng, intZoom.toDouble())
                val leftWx = cWx - viewportWidthPx / 2.0
                val topWy = cWy - viewportHeightPx / 2.0
                val maxTile = (1 shl intZoom) - 1
                val minTx = floor(leftWx / SlippyMapMath.TILE_SIZE_PX).toInt().coerceIn(0, maxTile)
                val maxTx = ceil((leftWx + viewportWidthPx) / SlippyMapMath.TILE_SIZE_PX).toInt().coerceIn(0, maxTile)
                val minTy = floor(topWy / SlippyMapMath.TILE_SIZE_PX).toInt().coerceIn(0, maxTile)
                val maxTy = ceil((topWy + viewportHeightPx) / SlippyMapMath.TILE_SIZE_PX).toInt().coerceIn(0, maxTile)

                for (tx in minTx..maxTx) {
                    for (ty in minTy..maxTy) {
                        val key = "$intZoom/$tx/$ty"
                        if (!tileCache.containsKey(key)) {
                            val cached = tileLoader.getCached(intZoom, tx, ty)
                            if (cached != null) {
                                tileCache[key] = cached
                            } else {
                                launch {
                                    val loaded = tileLoader.loadTile(intZoom, tx, ty)
                                    if (loaded != null) {
                                        tileCache[key] = loaded
                                    }
                                }
                            }
                        }
                    }
                }
            }

            Canvas(
                modifier = Modifier
                    .fillMaxSize()
                    .testTag("all_ngos_map_canvas")
                    .pointerInput(Unit) {
                        detectTransformGestures { _, pan, gestureZoom, _ ->
                            val newZoom = (latestZoom + kotlin.math.ln(gestureZoom.toDouble()) / kotlin.math.ln(2.0))
                                .coerceIn(SlippyMapMath.MIN_ZOOM, SlippyMapMath.MAX_ZOOM)
                            val (wx, wy) = SlippyMapMath.latLngToWorldPx(
                                latestCenterLat, latestCenterLng, newZoom
                            )
                            val newWorldX = wx - pan.x
                            val newWorldY = wy - pan.y
                            val (nLat, nLng) = SlippyMapMath.worldPxToLatLng(newWorldX, newWorldY, newZoom)
                            zoom = newZoom
                            centerLat = nLat
                            centerLng = nLng
                        }
                    }
                    .pointerInput(Unit) {
                        detectTapGestures { tapOffset ->
                            val hit = latestClusters
                                .map { c ->
                                    val dx = tapOffset.x - c.screenX
                                    val dy = tapOffset.y - c.screenY
                                    c to sqrt(dx * dx + dy * dy)
                                }
                                .filter { (_, dist) -> dist <= 64f }
                                .minByOrNull { (_, dist) -> dist }
                                ?.first

                            if (hit == null) {
                                selectedNgo = null
                            } else if (hit.isSingle) {
                                selectedNgo = hit.primaryNgo
                            } else if (latestZoom < 13.5) {
                                centerLat = hit.centerLat
                                centerLng = hit.centerLng
                                zoom = (latestZoom + 2.3).coerceAtMost(SlippyMapMath.MAX_ZOOM)
                                selectedNgo = null
                            } else {
                                clusterDialogNgos = hit.ngos
                            }
                        }
                    }
            ) {
                val scaleFactor = 2.0.pow(zoom - intZoom).toFloat()
                val tileDrawSize = (SlippyMapMath.TILE_SIZE_PX * scaleFactor).ceilToIntSafe()
                val (cWx, cWy) = SlippyMapMath.latLngToWorldPx(centerLat, centerLng, zoom)
                val halfW = size.width / 2f
                val halfH = size.height / 2f

                // 1) Draw cached/loaded OpenStreetMap raster tiles
                val (baseCWx, baseCWy) = SlippyMapMath.latLngToWorldPx(centerLat, centerLng, intZoom.toDouble())
                val scaledViewW = size.width / scaleFactor
                val scaledViewH = size.height / scaleFactor
                val leftBase = baseCWx - scaledViewW / 2.0
                val topBase = baseCWy - scaledViewH / 2.0
                val maxTile = (1 shl intZoom) - 1
                val minTx = floor(leftBase / SlippyMapMath.TILE_SIZE_PX).toInt().coerceIn(0, maxTile)
                val maxTx = ceil((leftBase + scaledViewW) / SlippyMapMath.TILE_SIZE_PX).toInt().coerceIn(0, maxTile)
                val minTy = floor(topBase / SlippyMapMath.TILE_SIZE_PX).toInt().coerceIn(0, maxTile)
                val maxTy = ceil((topBase + scaledViewH) / SlippyMapMath.TILE_SIZE_PX).toInt().coerceIn(0, maxTile)

                var drawnAnyTile = false
                for (tx in minTx..maxTx) {
                    for (ty in minTy..maxTy) {
                        val img = tileCache["$intZoom/$tx/$ty"] ?: continue
                        drawnAnyTile = true
                        val screenX = ((tx * SlippyMapMath.TILE_SIZE_PX - leftBase) * scaleFactor).roundToInt()
                        val screenY = ((ty * SlippyMapMath.TILE_SIZE_PX - topBase) * scaleFactor).roundToInt()
                        drawImage(
                            image = img,
                            dstOffset = IntOffset(screenX, screenY),
                            dstSize = IntSize(tileDrawSize + 1, tileDrawSize + 1)
                        )
                    }
                }

                // 2) Graceful offline vector India outline & subtle lat/lng grid when tiles haven't loaded
                if (!drawnAnyTile) {
                    for (latStep in 8..36 step 4) {
                        val (_, wy) = SlippyMapMath.latLngToWorldPx(latStep.toDouble(), centerLng, zoom)
                        val sy = (wy - cWy + halfH).toFloat()
                        drawLine(gridColor, Offset(0f, sy), Offset(size.width, sy), strokeWidth = 1f)
                    }
                    for (lngStep in 68..96 step 4) {
                        val (wx, _) = SlippyMapMath.latLngToWorldPx(centerLat, lngStep.toDouble(), zoom)
                        val sx = (wx - cWx + halfW).toFloat()
                        drawLine(gridColor, Offset(sx, 0f), Offset(sx, size.height), strokeWidth = 1f)
                    }
                    val path = Path()
                    INDIA_OUTLINE_COORDS.forEachIndexed { idx, (lat, lng) ->
                        val (wx, wy) = SlippyMapMath.latLngToWorldPx(lat, lng, zoom)
                        val sx = (wx - cWx + halfW).toFloat()
                        val sy = (wy - cWy + halfH).toFloat()
                        if (idx == 0) path.moveTo(sx, sy) else path.lineTo(sx, sy)
                    }
                    path.close()
                    drawPath(path, color = offlineLandColor)
                    drawPath(path, color = offlineBorderColor, style = Stroke(width = 3f))
                }

                // 3) Draw user GPS location marker if available
                userLocation?.let { (uLat, uLng) ->
                    val (wx, wy) = SlippyMapMath.latLngToWorldPx(uLat, uLng, zoom)
                    val sx = (wx - cWx + halfW).toFloat()
                    val sy = (wy - cWy + halfH).toFloat()
                    drawCircle(color = userDotColor.copy(alpha = 0.22f), radius = 34f, center = Offset(sx, sy))
                    drawCircle(color = Color.White, radius = 15f, center = Offset(sx, sy))
                    drawCircle(color = userDotColor, radius = 10f, center = Offset(sx, sy))
                }

                // 4) Draw NGO pins & smart clusters
                clusters.forEach { cluster ->
                    val cx = cluster.screenX
                    val cy = cluster.screenY
                    if (cluster.isSingle) {
                        val ngo = cluster.primaryNgo
                        val isSelected = selectedNgo?.id == ngo.id
                        val pinColor = when {
                            isSelected -> UrgentAmber
                            ngo.disasterRelief || ngo.primaryCause.equals("Disaster", ignoreCase = true) -> DisasterRed
                            KarnatakaNgoDirectoryData.isDirectoryListing(ngo.id) -> secondaryPinColor
                            else -> ForestGreen
                        }
                        val radius = if (isSelected) 22f else 15f
                        drawCircle(color = Color.White, radius = radius + 4f, center = Offset(cx, cy))
                        drawCircle(color = pinColor, radius = radius, center = Offset(cx, cy))
                        drawCircle(color = Color.White, radius = if (isSelected) 8f else 5f, center = Offset(cx, cy))
                    } else {
                        val count = cluster.ngos.size
                        val clusterRadius = (24f + (count.coerceAtMost(35) * 0.55f))
                        val hasSelected = cluster.ngos.any { it.id == selectedNgo?.id }
                        drawCircle(
                            color = (if (hasSelected) UrgentAmber else ForestGreen).copy(alpha = 0.25f),
                            radius = clusterRadius + 8f,
                            center = Offset(cx, cy)
                        )
                        drawCircle(color = Color.White, radius = clusterRadius + 3f, center = Offset(cx, cy))
                        drawCircle(
                            color = if (hasSelected) UrgentAmber else ForestGreen,
                            radius = clusterRadius,
                            center = Offset(cx, cy)
                        )
                        val label = count.toString()
                        val measured = textMeasurer.measure(
                            text = label,
                            style = TextStyle(color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                        )
                        drawText(
                            textLayoutResult = measured,
                            topLeft = Offset(
                                x = cx - measured.size.width / 2f,
                                y = cy - measured.size.height / 2f
                            )
                        )
                    }
                }
            }

            // Top overlay: Quick camera preset jump chips
            LazyRow(
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .fillMaxWidth()
                    .padding(10.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                val presets = listOf(
                    Triple("India", INDIA_CENTER, 5.0),
                    Triple("Karnataka", KARNATAKA_CENTER, 6.7),
                    Triple("Bengaluru", BENGALURU_CENTER, 11.4),
                    Triple("Mysuru", MYSURU_CENTER, 12.0)
                )
                items(presets) { (label, target, targetZoom) ->
                    Surface(
                        onClick = {
                            centerLat = target.first
                            centerLng = target.second
                            zoom = targetZoom
                        },
                        shape = RoundedCornerShape(50),
                        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.94f),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f)),
                        modifier = Modifier.testTag("map_preset_$label")
                    ) {
                        Text(
                            text = label,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                        )
                    }
                }
            }

            // Bottom-left overlay: Pin color legend + OpenStreetMap credit
            Column(
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .padding(10.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = MaterialTheme.colorScheme.surface.copy(alpha = 0.9f),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.4f))
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        LegendDot(color = ForestGreen, label = "India")
                        LegendDot(color = secondaryPinColor, label = "KA Dir")
                        LegendDot(color = DisasterRed, label = "Relief")
                    }
                }
                Surface(
                    shape = RoundedCornerShape(6.dp),
                    color = MaterialTheme.colorScheme.surface.copy(alpha = 0.85f)
                ) {
                    Text(
                        text = "© OpenStreetMap",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                    )
                }
            }

            // Bottom-right overlay: Zoom + / - & My Location controls
            Column(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(10.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                SmallFloatingActionButton(
                    onClick = { zoom = (zoom + 1.0).coerceAtMost(SlippyMapMath.MAX_ZOOM) },
                    containerColor = MaterialTheme.colorScheme.surface,
                    modifier = Modifier.testTag("map_zoom_in_btn")
                ) {
                    Icon(Icons.Default.Add, contentDescription = "Zoom in")
                }
                SmallFloatingActionButton(
                    onClick = { zoom = (zoom - 1.0).coerceAtLeast(SlippyMapMath.MIN_ZOOM) },
                    containerColor = MaterialTheme.colorScheme.surface,
                    modifier = Modifier.testTag("map_zoom_out_btn")
                ) {
                    Icon(Icons.Default.Remove, contentDescription = "Zoom out")
                }
                SmallFloatingActionButton(
                    onClick = {
                        tileLoader.clearTransientFailures()
                        tileTrigger++
                        val granted = ContextCompat.checkSelfPermission(
                            context, Manifest.permission.ACCESS_FINE_LOCATION
                        ) == PackageManager.PERMISSION_GRANTED
                        if (granted) locateUserAndZoom()
                        else locationPermissionLauncher.launch(Manifest.permission.ACCESS_FINE_LOCATION)
                    },
                    containerColor = MaterialTheme.colorScheme.primaryContainer,
                    modifier = Modifier.testTag("map_my_location_btn")
                ) {
                    Icon(Icons.Default.MyLocation, contentDescription = "Center on my location", tint = MaterialTheme.colorScheme.primary)
                }
            }
        }

        // Selected NGO Bottom Card
        selectedNgo?.let { ngo ->
            val isKaDir = KarnatakaNgoDirectoryData.isDirectoryListing(ngo.id)
            val distKm = userLocation?.let { (uLat, uLng) ->
                SlippyMapMath.distanceKm(uLat, uLng, ngo.latitude, ngo.longitude)
            }
            Card(
                shape = RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("map_selected_ngo_card")
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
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
                                VerifiedBadgePill(
                                    verified = ngo.verifiedBadge,
                                    text = if (isKaDir) "Karnataka Directory" else "Verified NGO"
                                )
                                if (distKm != null) {
                                    Text(
                                        text = "${distKm.roundToInt()} km away",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.primary,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                            Spacer(Modifier.height(4.dp))
                            Text(
                                text = ngo.name,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "${ngo.city}, ${ngo.state} • ${ngo.primaryCause}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = ngo.tagline,
                                style = MaterialTheme.typography.bodySmall,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        IconButton(
                            onClick = { selectedNgo = null },
                            modifier = Modifier.size(48.dp)
                        ) {
                            Icon(Icons.Default.Close, contentDescription = "Close pin details")
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        OutlinedButton(
                            onClick = { onOpenNgo(ngo.id) },
                            modifier = Modifier.weight(1f).height(48.dp).testTag("map_card_open_btn"),
                            shape = RoundedCornerShape(12.dp),
                            contentPadding = PaddingValues(horizontal = 6.dp)
                        ) {
                            Text("Details", maxLines = 1)
                        }
                        Button(
                            onClick = { onDonateNgo(ngo) },
                            modifier = Modifier.weight(1f).height(48.dp).testTag("map_card_donate_btn"),
                            shape = RoundedCornerShape(12.dp),
                            contentPadding = PaddingValues(horizontal = 6.dp)
                        ) {
                            Icon(Icons.Default.Favorite, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Donate", maxLines = 1)
                        }
                        OutlinedButton(
                            onClick = { onVolunteerNgo(ngo) },
                            modifier = Modifier.weight(1f).height(48.dp).testTag("map_card_volunteer_btn"),
                            shape = RoundedCornerShape(12.dp),
                            contentPadding = PaddingValues(horizontal = 6.dp)
                        ) {
                            Icon(Icons.Default.VolunteerActivism, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Help", maxLines = 1)
                        }
                        OutlinedButton(
                            onClick = {
                                GoogleEcosystemIntents.openMapsNavigation(
                                    context, ngo.latitude, ngo.longitude, ngo.name
                                )
                            },
                            modifier = Modifier.height(48.dp).testTag("map_card_directions_btn"),
                            shape = RoundedCornerShape(12.dp),
                            contentPadding = PaddingValues(horizontal = 10.dp)
                        ) {
                            Icon(Icons.Default.Directions, contentDescription = "Open directions")
                        }
                    }
                }
            }
        }
    }

    // Dialog showing NGOs in a tapped cluster OR all currently filtered pins
    val dialogList = clusterDialogNgos ?: if (showAllFilteredDialog) filteredNgos else null
    if (dialogList != null) {
        val isCluster = clusterDialogNgos != null
        AlertDialog(
            onDismissRequest = {
                clusterDialogNgos = null
                showAllFilteredDialog = false
            },
            title = {
                Text(
                    if (isCluster) "${dialogList.size} NGOs at this location"
                    else "All Mapped NGOs (${dialogList.size})"
                )
            },
            text = {
                LazyColumn(modifier = Modifier.heightIn(max = 360.dp)) {
                    items(dialogList, key = { it.id }) { ngo ->
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    selectedNgo = ngo
                                    centerLat = ngo.latitude
                                    centerLng = ngo.longitude
                                    zoom = zoom.coerceAtLeast(12.0)
                                    clusterDialogNgos = null
                                    showAllFilteredDialog = false
                                }
                                .padding(vertical = 10.dp)
                        ) {
                            Text(ngo.name, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Medium)
                            Text(
                                "${ngo.city}, ${ngo.state} • ${ngo.primaryCause}" +
                                    if (KarnatakaNgoDirectoryData.isDirectoryListing(ngo.id)) " • KA Directory" else "",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        HorizontalDivider()
                    }
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        clusterDialogNgos = null
                        showAllFilteredDialog = false
                    }
                ) {
                    Text("Close")
                }
            }
        )
    }
}

@Composable
private fun LegendDot(color: Color, label: String) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        Box(
            modifier = Modifier
                .size(10.dp)
                .clip(CircleShape)
                .background(color)
        )
        Text(text = label, style = MaterialTheme.typography.labelSmall)
    }
}

private fun Double.ceilToIntSafe(): Int = ceil(this).toInt().coerceAtLeast(1)
