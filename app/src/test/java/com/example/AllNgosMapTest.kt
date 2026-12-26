package com.example

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.example.data.seed.AppStringsProvider
import com.example.data.seed.SampleNgoData
import com.example.ui.components.SlippyMapMath
import com.example.ui.screens.AllNgosMapScreen
import com.example.ui.theme.NgoConnectTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import kotlin.math.abs

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class AllNgosMapTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun `web mercator projection round trips Bengaluru and New Delhi accurately`() {
        val cities = listOf(
            12.9716 to 77.5946, // Bengaluru
            28.6139 to 77.2090  // New Delhi
        )
        for ((lat, lng) in cities) {
            val (wx, wy) = SlippyMapMath.latLngToWorldPx(lat, lng, 10.0)
            val (rtLat, rtLng) = SlippyMapMath.worldPxToLatLng(wx, wy, 10.0)
            assertTrue("lat mismatch: $lat vs $rtLat", abs(lat - rtLat) < 0.001)
            assertTrue("lng mismatch: $lng vs $rtLng", abs(lng - rtLng) < 0.001)
        }
    }

    @Test
    fun `haversine distance between Bengaluru and Mysuru is realistic`() {
        val km = SlippyMapMath.distanceKm(12.9716, 77.5946, 12.3052, 76.6450)
        assertTrue("Expected ~127 km between Bengaluru & Mysuru, got $km", km in 115.0..150.0)
    }

    @Test
    fun `clustering groups dense pins at India zoom and preserves total NGO count`() {
        val allNgos = SampleNgoData.ngos
        val clusters = SlippyMapMath.clusterNgos(
            ngos = allNgos,
            centerLat = 20.5937,
            centerLng = 78.9629,
            zoom = 5.0,
            viewportWidthPx = 1080f,
            viewportHeightPx = 1600f
        )
        val totalClusteredCount = clusters.sumOf { it.ngos.size }
        assertEquals(allNgos.size, totalClusteredCount)
        assertTrue(
            "Expected clustering to reduce 85 NGOs into fewer pins/clusters at zoom 5",
            clusters.size < allNgos.size
        )
    }

    @Test
    fun `all ngos map screen renders core controls and region filtering updates count`() {
        val allNgos = SampleNgoData.ngos
        val kaCount = allNgos.count { it.state.equals("Karnataka", ignoreCase = true) }

        composeRule.setContent {
            NgoConnectTheme {
                AllNgosMapScreen(
                    strings = AppStringsProvider.get("en"),
                    allNgos = allNgos,
                    userLocation = 12.9716 to 77.5946,
                    onLocationResolved = { _, _ -> },
                    onBack = {},
                    onOpenNgo = {},
                    onDonateNgo = {},
                    onVolunteerNgo = {}
                )
            }
        }
        composeRule.waitForIdle()

        composeRule.onNodeWithText("All NGOs Live Map").assertIsDisplayed()
        composeRule.onNodeWithText("${allNgos.size} NGOs pinned • Zoom & tap pins").assertIsDisplayed()
        composeRule.onNodeWithTag("map_search_input").assertIsDisplayed()
        composeRule.onNodeWithTag("map_region_chip_All").assertIsDisplayed()
        composeRule.onNodeWithTag("map_region_chip_Karnataka").assertIsDisplayed()
        composeRule.onNodeWithTag("all_ngos_map_canvas").assertIsDisplayed()
        composeRule.onNodeWithTag("map_zoom_in_btn").assertIsDisplayed()
        composeRule.onNodeWithTag("map_zoom_out_btn").assertIsDisplayed()
        composeRule.onNodeWithTag("map_my_location_btn").assertIsDisplayed()

        // Tap Karnataka region chip and verify displayed pin count updates
        composeRule.onNodeWithTag("map_region_chip_Karnataka").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText("$kaCount NGOs pinned • Zoom & tap pins").assertIsDisplayed()
    }
}
