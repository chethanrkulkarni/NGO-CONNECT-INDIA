package com.example

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performScrollTo
import com.example.data.seed.AppStringsProvider
import com.example.data.seed.KarnatakaNgoDirectoryData
import com.example.data.seed.SampleNgoData
import com.example.ui.screens.NgoDetailScreen
import com.example.ui.theme.NgoConnectTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class KarnatakaNgoDirectoryTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun `all 35 Karnataka NGOs are included with honest directory metadata and matching volunteer drives`() {
        val kaNgos = KarnatakaNgoDirectoryData.ngos
        assertEquals(35, kaNgos.size)
        assertEquals(85, SampleNgoData.ngos.size)

        val kaVols = KarnatakaNgoDirectoryData.volunteerOpportunities
        assertEquals(35, kaVols.size)
        assertEquals(43, SampleNgoData.volunteerOpportunities.size)

        val volByNgoId = SampleNgoData.volunteerOpportunities.groupBy { it.ngoId }

        kaNgos.forEach { ngo ->
            assertEquals("Karnataka", ngo.state)
            assertTrue("Missing website for ${ngo.name}", KarnatakaNgoDirectoryData.getWebsiteUrl(ngo.id)?.startsWith("https://") == true)
            assertFalse("Should not claim unverified 80G for ${ngo.name}", ngo.has80G)
            assertFalse("Should not claim unverified 12A for ${ngo.name}", ngo.has12A)
            assertEquals("Should not invent Darpan ID for ${ngo.name}", "", ngo.darpanId)
            assertEquals("Should not invent phone for ${ngo.name}", "", ngo.phone)
            assertNotNull("Missing volunteer opportunity for ${ngo.name}", volByNgoId[ngo.id]?.firstOrNull())
        }

        // Spot-check first, middle, and last PDF entries
        assertTrue(kaNgos.any { it.name.contains("Association of People with Disability (APD)") })
        assertTrue(kaNgos.any { it.name.contains("BOSCO") })
        assertTrue(kaNgos.any { it.name.contains("The Akshaya Patra Foundation") })
        assertTrue(kaNgos.any { it.name.contains("Organisation for the Development of People (ODP)") })
        assertTrue(kaNgos.any { it.name.contains("Shree Manya Charitable Trust") })
    }

    @Test
    fun `NgoDetailScreen shows official website button plus Donate and Volunteer CTAs for Karnataka NGO`() {
        val apd = KarnatakaNgoDirectoryData.ngos.first()
        composeRule.setContent {
            NgoConnectTheme {
                NgoDetailScreen(
                    strings = AppStringsProvider.get("en"),
                    ngo = apd,
                    isSaved = false,
                    onBack = {},
                    onToggleSave = {},
                    onDonateClick = {},
                    onInitiateDonation = {},
                    onSaveToGoogleContacts = {},
                    onScheduleGoogleMeet = {},
                    onVolunteerClick = {},
                    onSubmitReport = { _, _ -> }
                )
            }
        }

        composeRule.onNodeWithTag("ngo_open_website_btn").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("detail_volunteer_button").assertIsDisplayed()
        composeRule.onNodeWithTag("detail_donate_button").assertIsDisplayed()
    }
}
