package com.example

import android.content.Context
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.core.app.ApplicationProvider
import com.example.data.model.UserRole
import com.example.data.seed.AppStringsProvider
import com.example.google.GoogleWorkspaceAuthManager
import com.example.google.GoogleWorkspaceService
import com.example.google.GoogleWorkspaceUiState
import com.example.google.GoogleWorkspaceViewModel
import com.example.google.VerifiedIdentitySummary
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.GoogleWorkspaceHubScreen
import com.example.ui.theme.NgoConnectTheme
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
class GoogleEcosystemIntegrationTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun `each Google Workspace service requests distinct least-privilege OAuth scopes`() {
        val services = GoogleWorkspaceService.entries
        assertEquals(7, services.size)

        val allScopes = mutableSetOf<String>()
        services.forEach { service ->
            assertTrue("Service ${service.name} must declare at least one scope", service.scopes.isNotEmpty())
            service.scopes.forEach { scope ->
                assertTrue("Scope must use Google OAuth prefix: $scope", scope.startsWith("https://www.googleapis.com/auth/"))
                assertFalse("Scope must not be broad full-Drive scope", scope == "https://www.googleapis.com/auth/drive")
                assertTrue("Scope $scope should not be duplicated across services", allScopes.add(scope))
            }
        }
        assertEquals(8, allScopes.size)
    }

    @Test
    fun `minimal login card shows clean Google Sign-In and account recovery without onboarding clutter`() {
        var languageClicked = false

        composeRule.setContent {
            NgoConnectTheme {
                AuthScreen(
                    strings = AppStringsProvider.get("en"),
                    selectedRole = UserRole.DONOR,
                    onRoleSelected = {},
                    onChangeLanguageClick = { languageClicked = true },
                    onAuthSuccess = {}
                )
            }
        }
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("minimal_login_card").assertIsDisplayed()
        composeRule.onNodeWithTag("google_sign_in_button")
            .performScrollTo()
            .assertIsDisplayed()
        composeRule.onNodeWithTag("forgot_password_recovery_button")
            .performScrollTo()
            .assertIsDisplayed()
        composeRule.onNodeWithTag("change_language_chip")
            .assertIsDisplayed()
            .performClick()

        assertTrue(languageClicked)
    }

    @Test
    fun `GoogleWorkspaceHubScreen renders verified identity and incremental service connect buttons`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val authManager = GoogleWorkspaceAuthManager(context)
        val viewModel = GoogleWorkspaceViewModel(authManager)

        val previewState = GoogleWorkspaceUiState(
            identity = VerifiedIdentitySummary(
                uid = "uid_test_123",
                displayName = "Aarav Sharma",
                email = "aarav@example.com",
                emailVerified = true,
                sessionActive = true
            ),
            connectedServices = setOf(GoogleWorkspaceService.CALENDAR_MEET)
        )

        composeRule.setContent {
            NgoConnectTheme {
                GoogleWorkspaceHubScreen(
                    strings = AppStringsProvider.get("en"),
                    state = previewState,
                    viewModel = viewModel,
                    ngos = emptyList(),
                    donations = emptyList(),
                    userLocation = null,
                    onLocationResolved = { _, _ -> },
                    onBack = {}
                )
            }
        }
        composeRule.waitForIdle()

        // Connected service shows Revoke Access button
        composeRule.onNodeWithTag("revoke_calendar_meet")
            .performScrollTo()
            .assertIsDisplayed()
            .assertTextContains("Revoke Access")

        // Unconnected services show incremental Connect buttons
        listOf(
            "connect_gmail",
            "connect_drive",
            "connect_contacts",
            "connect_tasks",
            "connect_sheets",
            "connect_docs"
        ).forEach { tag ->
            composeRule.onNodeWithTag(tag)
                .performScrollTo()
                .assertIsDisplayed()
        }

        // Google Account permissions management link is present
        composeRule.onNodeWithTag("manage_google_account_permissions_btn")
            .performScrollTo()
            .assertIsDisplayed()
    }
}
