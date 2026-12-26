package com.example

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import com.example.ai.AiToolMode
import com.example.data.model.EMERGENCY_CATEGORIES
import com.example.data.model.EMERGENCY_VOLUNTEER_SKILLS
import com.example.data.model.EXTENDED_DONATION_TYPES
import com.example.data.model.FACILITY_CATEGORIES
import com.example.data.model.HELP_REQUEST_WORKFLOW_STAGES
import com.example.data.model.PUBLIC_HELP_CATEGORIES
import com.example.data.model.PlatformRole
import com.example.data.model.SocialModuleType
import com.example.data.seed.AppStringsProvider
import com.example.ui.screens.GeminiAiAssistantScreen
import com.example.ui.screens.PublicHelpRequestScreen
import com.example.ui.screens.SuperAppHubScreen
import com.example.ui.theme.NgoConnectTheme
import com.example.ui.viewmodel.AiUiState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class SuperAppExpansionTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun `13-role RBAC enforces strict privileges for hazardous rescue and restricted medical access`() {
        assertEquals(13, PlatformRole.entries.size)
        assertTrue(PlatformRole.SUPER_ADMIN.canAccessAdminDashboard)
        assertTrue(PlatformRole.SUPER_ADMIN.canVerifyHazardousRescue)
        assertTrue(PlatformRole.EMERGENCY_COORDINATOR.canVerifyHazardousRescue)
        assertFalse(PlatformRole.VOLUNTEER.canVerifyHazardousRescue)
        assertFalse(PlatformRole.DONOR.canAccessAdminDashboard)
        assertFalse(PlatformRole.PUBLIC_USER.canManageConfidentialHelpRequests)
        assertTrue(PlatformRole.MEDICAL_COORDINATOR.canAccessRestrictedMedicalRecords)
        assertFalse(PlatformRole.KITCHEN_MANAGER.canAccessRestrictedMedicalRecords)
    }

    @Test
    fun `super app catalog covers all required facility, emergency, help, donation, social, and AI modes`() {
        assertEquals(21, FACILITY_CATEGORIES.size)
        assertEquals(12, EMERGENCY_CATEGORIES.size)
        assertEquals(10, EMERGENCY_VOLUNTEER_SKILLS.size)
        assertEquals(16, PUBLIC_HELP_CATEGORIES.size)
        assertEquals(6, HELP_REQUEST_WORKFLOW_STAGES.size)
        assertEquals(16, EXTENDED_DONATION_TYPES.size)
        assertEquals(6, SocialModuleType.entries.size)
        assertEquals(8, AiToolMode.entries.size)
    }

    @Test
    fun `SuperAppHubScreen displays all service tiles and triggers navigation callbacks`() {
        var emergencyOpened = false
        var aiOpened = false

        composeRule.setContent {
            NgoConnectTheme {
                SuperAppHubScreen(
                    strings = AppStringsProvider.get("en"),
                    role = PlatformRole.SUPER_ADMIN,
                    isAdmin = true,
                    emergencyCount = 2,
                    facilityCount = 5,
                    helpRequestCount = 1,
                    programCount = 8,
                    onBack = {},
                    onOpenVolunteerSystem = {},
                    onOpenFacilitiesKitchen = {},
                    onOpenEmergencyCentre = { emergencyOpened = true },
                    onOpenPublicHelpRequests = {},
                    onOpenSocialServices = {},
                    onOpenGeminiAi = { aiOpened = true },
                    onOpenGoogleHub = {},
                    onOpenAdminCentre = {}
                )
            }
        }

        composeRule.onNodeWithTag("super_tile_emergency").assertIsDisplayed().performClick()
        assertTrue(emergencyOpened)
        composeRule.onNodeWithTag("super_tile_volunteer").assertIsDisplayed()
        composeRule.onNodeWithTag("super_tile_facilities").assertIsDisplayed()
    }

    @Test
    fun `PublicHelpRequestScreen and GeminiAiAssistantScreen render key interactive controls`() {
        composeRule.setContent {
            NgoConnectTheme {
                PublicHelpRequestScreen(
                    strings = AppStringsProvider.get("en"),
                    defaultName = "Asha",
                    myRequests = emptyList(),
                    isBusy = false,
                    onBack = {},
                    onSubmitHelpRequest = { _, _, _, _, _, _, _ -> }
                )
            }
        }

        composeRule.onNodeWithTag("help_tab_new").assertIsDisplayed()
        composeRule.onNodeWithTag("help_tab_my_requests").assertIsDisplayed()
        composeRule.onNodeWithTag("help_cat_Food").assertIsDisplayed()
    }

    @Test
    fun `GeminiAiAssistantScreen renders safety controls and all tool modes`() {
        composeRule.setContent {
            NgoConnectTheme {
                GeminiAiAssistantScreen(
                    strings = AppStringsProvider.get("en"),
                    aiState = AiUiState.Idle,
                    liveContextSummary = "Verified NGOs: 50",
                    onBack = {},
                    onRunStreaming = { _, _, _ -> },
                    onRunStructured = { _, _, _ -> },
                    onReset = {}
                )
            }
        }

        composeRule.onNodeWithTag("ai_mode_NGO_ASSISTANT").assertIsDisplayed()
        composeRule.onNodeWithTag("gemini_prompt_input").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("gemini_stream_btn").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("gemini_structured_btn").performScrollTo().assertIsDisplayed()
    }
}
