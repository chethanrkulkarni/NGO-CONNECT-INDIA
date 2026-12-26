package com.example.ui.components

import com.example.data.model.NgoOrganization
import kotlin.math.PI
import kotlin.math.asin
import kotlin.math.atan
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.ln
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.math.tan

/**
 * Pure Web Mercator projection, pin clustering, and Haversine distance helpers
 * for the standalone All-NGOs interactive map.
 */
object SlippyMapMath {
    const val TILE_SIZE_PX = 256.0
    const val MIN_ZOOM = 4.0
    const val MAX_ZOOM = 15.0

    fun clampLat(lat: Double): Double = lat.coerceIn(-85.0511, 85.0511)

    fun normalizeLng(lng: Double): Double {
        var x = lng
        while (x < -180.0) x += 360.0
        while (x > 180.0) x -= 360.0
        return x
    }

    fun worldPixelSize(zoom: Double): Double = TILE_SIZE_PX * 2.0.pow(zoom)

    fun latLngToWorldPx(lat: Double, lng: Double, zoom: Double): Pair<Double, Double> {
        val clampedLat = clampLat(lat)
        val normLng = normalizeLng(lng)
        val world = worldPixelSize(zoom)
        val x = (normLng + 180.0) / 360.0 * world
        val latRad = Math.toRadians(clampedLat)
        val mercN = ln(tan(PI / 4.0 + latRad / 2.0))
        val y = (0.5 - mercN / (2.0 * PI)) * world
        return x to y
    }

    fun worldPxToLatLng(worldX: Double, worldY: Double, zoom: Double): Pair<Double, Double> {
        val world = worldPixelSize(zoom)
        val lng = normalizeLng((worldX / world) * 360.0 - 180.0)
        val n = PI - 2.0 * PI * (worldY / world)
        val lat = Math.toDegrees(atan(0.5 * (exp(n) - exp(-n))))
        return clampLat(lat) to lng
    }

    /** Haversine distance in kilometers between two lat/lng points. */
    fun distanceKm(lat1: Double, lng1: Double, lat2: Double, lng2: Double): Double {
        val earthRadiusKm = 6371.0
        val dLat = Math.toRadians(lat2 - lat1)
        val dLng = Math.toRadians(lng2 - lng1)
        val a = sin(dLat / 2.0).pow(2) +
            cos(Math.toRadians(lat1)) * cos(Math.toRadians(lat2)) *
            sin(dLng / 2.0).pow(2)
        val c = 2.0 * asin(sqrt(a.coerceIn(0.0, 1.0)))
        return earthRadiusKm * c
    }

    data class MapCluster(
        val id: String,
        val ngos: List<NgoOrganization>,
        val screenX: Float,
        val screenY: Float,
        val centerLat: Double,
        val centerLng: Double
    ) {
        val isSingle: Boolean get() = ngos.size == 1
        val primaryNgo: NgoOrganization get() = ngos.first()
    }

    /**
     * Groups nearby NGOs into clean tap-friendly clusters at the current zoom level.
     * At zoom >= 13.5, clustering radius shrinks so individual city NGOs separate clearly.
     */
    fun clusterNgos(
        ngos: List<NgoOrganization>,
        centerLat: Double,
        centerLng: Double,
        zoom: Double,
        viewportWidthPx: Float,
        viewportHeightPx: Float,
        clusterRadiusPx: Float = 56f
    ): List<MapCluster> {
        if (ngos.isEmpty() || viewportWidthPx <= 0f || viewportHeightPx <= 0f) return emptyList()
        val effectiveRadius = when {
            zoom >= 13.5 -> 26f
            zoom >= 11.5 -> 38f
            else -> clusterRadiusPx
        }
        val (centerWx, centerWy) = latLngToWorldPx(centerLat, centerLng, zoom)
        val halfW = viewportWidthPx / 2.0
        val halfH = viewportHeightPx / 2.0
        val margin = 90f

        data class Placed(val ngo: NgoOrganization, val sx: Float, val sy: Float)
        val visible = ngos.mapNotNull { ngo ->
            if (ngo.latitude == 0.0 && ngo.longitude == 0.0) return@mapNotNull null
            val (wx, wy) = latLngToWorldPx(ngo.latitude, ngo.longitude, zoom)
            val sx = (wx - centerWx + halfW).toFloat()
            val sy = (wy - centerWy + halfH).toFloat()
            if (sx in -margin..(viewportWidthPx + margin) && sy in -margin..(viewportHeightPx + margin)) {
                Placed(ngo, sx, sy)
            } else {
                null
            }
        }

        val clusters = mutableListOf<MutableList<Placed>>()
        val centers = mutableListOf<Pair<Float, Float>>()
        val radiusSq = effectiveRadius * effectiveRadius

        for (item in visible) {
            var bestIdx = -1
            var bestDistSq = Float.MAX_VALUE
            for (i in centers.indices) {
                val dx = item.sx - centers[i].first
                val dy = item.sy - centers[i].second
                val dSq = dx * dx + dy * dy
                if (dSq <= radiusSq && dSq < bestDistSq) {
                    bestDistSq = dSq
                    bestIdx = i
                }
            }
            if (bestIdx >= 0) {
                clusters[bestIdx].add(item)
                val avgX = clusters[bestIdx].map { it.sx }.average().toFloat()
                val avgY = clusters[bestIdx].map { it.sy }.average().toFloat()
                centers[bestIdx] = avgX to avgY
            } else {
                clusters.add(mutableListOf(item))
                centers.add(item.sx to item.sy)
            }
        }

        return clusters.mapIndexed { idx, group ->
            val avgLat = group.map { it.ngo.latitude }.average()
            val avgLng = group.map { it.ngo.longitude }.average()
            val (cx, cy) = centers[idx]
            MapCluster(
                id = if (group.size == 1) "pin_${group.first().ngo.id}" else "cluster_${idx}_${group.size}",
                ngos = group.map { it.ngo },
                screenX = cx,
                screenY = cy,
                centerLat = avgLat,
                centerLng = avgLng
            )
        }
    }
}
