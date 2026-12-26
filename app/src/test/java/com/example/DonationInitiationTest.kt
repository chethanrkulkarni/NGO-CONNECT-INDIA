package com.example

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextClearance
import androidx.compose.ui.test.performTextInput
import com.example.data.model.DonationAmountValidation
import com.example.data.model.DonationCurrency
import com.example.data.model.DonationFrequency
import com.example.data.model.DonationInitiationRequest
import com.example.data.model.DonationInitiationUiState
import com.example.data.model.DonationInitiationValidator
import com.example.data.model.NgoOrganization
import com.example.ui.components.InitiateDonationCard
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
class DonationInitiationTest {

    @get:Rule
    val composeRule = createComposeRule()

    private val sampleNgo = NgoOrganization(
        id = "ngo_vidya_blr",
        name = "Vidya Deepa Foundation",
        tagline = "Books and meals for rural children",
        primaryCause = "Education",
        city = "Bengaluru",
        district = "Bengaluru Urban",
        state = "Karnataka",
        has80G = true,
        verifiedBadge = true
    )

    @Test
    fun `validator checks empty, zero, max, and valid donation amounts`() {
        assertTrue(DonationInitiationValidator.validateAmount("") is DonationAmountValidation.Invalid)
        assertTrue(DonationInitiationValidator.validateAmount("0") is DonationAmountValidation.Invalid)
        assertTrue(
            DonationInitiationValidator.validateAmount("20000000", DonationCurrency.INR)
                is DonationAmountValidation.Invalid
        )
        val valid = DonationInitiationValidator.validateAmount("750", DonationCurrency.INR)
        assertTrue(valid is DonationAmountValidation.Valid)
        assertEquals(750L, (valid as DonationAmountValidation.Valid).amount)
    }

    @Test
    fun `ui state builds validated DonationInitiationRequest and PendingDonationDraft`() {
        val state = DonationInitiationUiState(
            selectedNgo = sampleNgo,
            amountInput = "1200",
            currency = DonationCurrency.INR,
            frequency = DonationFrequency.MONTHLY,
            anonymous = true,
            dedicatedTo = "Grandmother"
        )

        val request = state.toRequestOrNull()
        assertNotNull(request)
        assertEquals("ngo_vidya_blr", request!!.ngoId)
        assertEquals(1200L, request.amount)
        assertEquals(DonationFrequency.MONTHLY, request.frequency)
        assertTrue(request.anonymous)
        assertTrue(request.tax80GEligible)

        val draft = request.toPendingDonationDraft(sampleNgo)
        assertEquals(1, draft.items.size)
        assertEquals(1200L, draft.items.first().amountInr)
        assertEquals("monthly", draft.frequency)
        assertEquals("INR", draft.currency)
        assertEquals("Grandmother", draft.dedicatedTo)

        val invalidState = state.copy(amountInput = "")
        assertNull(invalidState.toRequestOrNull())
    }

    @Test
    fun `InitiateDonationCard updates amount, validates empty input, and submits request`() {
        var submitted: DonationInitiationRequest? = null

        composeRule.setContent {
            NgoConnectTheme {
                Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                    InitiateDonationCard(
                        selectedNgo = sampleNgo,
                        initialAmount = 250L,
                        onInitiateDonation = { submitted = it }
                    )
                }
            }
        }
        composeRule.waitForIdle()

        // Selected NGO name is displayed
        composeRule.onNodeWithTag("selected_ngo_name")
            .performScrollTo()
            .assertIsDisplayed()
            .assertTextContains("Vidya Deepa Foundation")

        // Clearing amount shows error and disables submit button
        composeRule.onNodeWithTag("donation_amount_input")
            .performScrollTo()
            .performTextClearance()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("donation_amount_error", useUnmergedTree = true)
            .performScrollTo()
            .assertIsDisplayed()
        composeRule.onNodeWithTag("initiate_donation_submit_button")
            .performScrollTo()
            .assertIsNotEnabled()

        // Typing a custom amount re-enables submission and emits exact amount
        composeRule.onNodeWithTag("donation_amount_input")
            .performScrollTo()
            .performTextInput("750")
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("initiate_donation_submit_button")
            .performScrollTo()
            .assertIsEnabled()

        // Selecting frequency and submitting
        composeRule.onNodeWithTag("frequency_chip_monthly")
            .performScrollTo()
            .performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("initiate_donation_submit_button")
            .performScrollTo()
            .performClick()
        composeRule.waitForIdle()

        val result = requireNotNull(submitted)
        assertEquals("ngo_vidya_blr", result.ngoId)
        assertEquals("Vidya Deepa Foundation", result.ngoName)
        assertEquals(750L, result.amount)
        assertEquals(DonationFrequency.MONTHLY, result.frequency)
        assertEquals(DonationCurrency.INR, result.currency)
    }
}
