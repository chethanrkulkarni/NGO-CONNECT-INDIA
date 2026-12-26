package com.example

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextReplacement
import com.example.data.model.DonationCartItem
import com.example.data.model.PendingDonationDraft
import com.example.data.seed.AppStringsProvider
import com.example.data.seed.KarnatakaNgoDirectoryData
import com.example.data.seed.SampleNgoData
import com.example.ui.components.DonateStructureCatalog
import com.example.ui.screens.DonateScreen
import com.example.ui.theme.NgoConnectTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class DonateExperienceTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun `transparency split always sums cleanly to donation amount`() {
        val amounts = listOf(100L, 500L, 777L, 1000L, 2500L)
        for (amt in amounts) {
            val split = DonateStructureCatalog.splitTransparencyAmounts(amt)
            assertEquals(amt, split.directFieldInr + split.logisticsInr + split.auditComplianceInr)
        }
    }

    @Test
    fun `80G tax estimate returns value only for eligible INR money donations`() {
        val valid = DonateStructureCatalog.estimated80GTaxSaving(
            amountInr = 2000L,
            currency = "INR",
            has80G = true,
            isMoney = true
        )
        assertNotNull(valid)
        assertEquals(1000L, valid!!.deductibleInr)
        assertEquals(300L, valid.estimatedSavingInr)

        assertNull(DonateStructureCatalog.estimated80GTaxSaving(2000L, "INR", has80G = false, isMoney = true))
        assertNull(DonateStructureCatalog.estimated80GTaxSaving(2000L, "INR", has80G = true, isMoney = false))
        assertNull(DonateStructureCatalog.estimated80GTaxSaving(50L, "USD", has80G = true, isMoney = true))
    }

    @Test
    fun `picker filter separates Verified 80G NGOs from KA Directory listings`() {
        val all = SampleNgoData.ngos
        val verified80G = DonateStructureCatalog.filterNgosForPicker(
            ngos = all,
            query = "",
            filterKey = "Verified 80G",
            isDirectoryFn = KarnatakaNgoDirectoryData::isDirectoryListing
        )
        assertTrue(verified80G.isNotEmpty())
        assertTrue(verified80G.none { KarnatakaNgoDirectoryData.isDirectoryListing(it.id) })
        assertTrue(verified80G.all { it.has80G })

        val kaDir = DonateStructureCatalog.filterNgosForPicker(
            ngos = all,
            query = "",
            filterKey = "KA Directory",
            isDirectoryFn = KarnatakaNgoDirectoryData::isDirectoryListing
        )
        assertEquals(35, kaDir.size)
    }

    @Test
    fun `donate screen displays flagship hero, NGO card, all 5 modes, and tribute preview`() {
        val firstNgo = SampleNgoData.ngos.first()
        var capturedDraft: PendingDonationDraft? = null

        composeRule.setContent {
            NgoConnectTheme {
                DonateScreen(
                    strings = AppStringsProvider.get("en"),
                    allNgos = SampleNgoData.ngos,
                    cartItems = emptyList(),
                    initialDraft = PendingDonationDraft(
                        items = listOf(DonationCartItem(firstNgo, 500L))
                    ),
                    onAddToCart = { _, _ -> },
                    onRemoveFromCart = {},
                    onProceedToPayment = { capturedDraft = it }
                )
            }
        }
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("donate_hero_banner").assertIsDisplayed()
        composeRule.onNodeWithTag("donate_selected_ngo_card").assertIsDisplayed()
        composeRule.onNodeWithTag("donate_mode_one_time").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("donate_mode_monthly").assertIsDisplayed()
        composeRule.onNodeWithTag("donate_mode_sponsor").assertIsDisplayed()
        composeRule.onNodeWithTag("donate_mode_occasion").assertIsDisplayed()
        composeRule.onNodeWithTag("donate_mode_goods").assertIsDisplayed()

        // Switch to Occasion mode and enter a tribute name
        composeRule.onNodeWithTag("donate_mode_occasion").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("donate_dedication_input").performScrollTo().performTextReplacement("Amma")
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("donate_tribute_preview_card").performScrollTo().assertIsDisplayed()

        // Submit and verify draft carries Occasion context cleanly
        composeRule.onNodeWithTag("proceed_to_payment_button").performScrollTo().performClick()
        composeRule.waitForIdle()
        val draft = requireNotNull(capturedDraft)
        assertEquals("money", draft.donationType)
        assertEquals("one_time", draft.frequency)
        assertTrue(draft.dedicatedTo.contains("Amma"))
        assertTrue(draft.causeNote.startsWith("Occasion:"))
    }

    @Test
    fun `goods mode supports quantity stepper and dropoff option`() {
        val firstNgo = SampleNgoData.ngos.first()
        var capturedDraft: PendingDonationDraft? = null

        composeRule.setContent {
            NgoConnectTheme {
                DonateScreen(
                    strings = AppStringsProvider.get("en"),
                    allNgos = SampleNgoData.ngos,
                    cartItems = emptyList(),
                    initialDraft = PendingDonationDraft(
                        items = listOf(DonationCartItem(firstNgo, 100L))
                    ),
                    onAddToCart = { _, _ -> },
                    onRemoveFromCart = {},
                    onProceedToPayment = { capturedDraft = it }
                )
            }
        }
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("donate_mode_goods").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("goods_qty_plus_btn").performScrollTo().performClick()
        composeRule.onNodeWithTag("goods_mode_dropoff").performScrollTo().performClick()
        composeRule.onNodeWithTag("proceed_to_payment_button").performScrollTo().performClick()
        composeRule.waitForIdle()

        val draft = requireNotNull(capturedDraft)
        assertEquals("goods", draft.donationType)
        assertTrue(draft.goodsDetails.startsWith("2×"))
        assertTrue(draft.goodsDetails.contains("Drop at NGO Centre"))
    }
}
