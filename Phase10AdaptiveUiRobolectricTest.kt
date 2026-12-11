package com.example

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import com.example.model.AppLanguage
import com.example.ui.AuthenticatedAlRedLineShell
import com.example.viewmodel.MainViewModel
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * Adaptive UI, Home Chrome Isolation & Core QA Gate Verification.
 * Verifies that:
 * - Phone & Tablet Home viewports render the new verbatim WebView Home Screen without duplicating
 *   legacy top/bottom bars or NavigationRail.
 * - Admin UI elements remain 100% removed from the regular user shell.
 * - Language toggling and all 23 core AL RED LINE Release QA checks pass cleanly.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class Phase10AdaptiveUiRobolectricTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    @Test
    @Config(qualifiers = "w390dp-h844dp-xhdpi")
    fun phoneViewport_showsNewHomeWebViewWithoutLegacyBars_andTogglesLanguage() {
        val vm = MainViewModel(userId = "qa_phone_user", userDisplayName = "QA Phone", userEmail = "qa@alredline.org")

        composeTestRule.setContent {
            AuthenticatedAlRedLineShell(
                viewModel = vm,
                onSignOut = {}
            )
        }
        composeTestRule.waitForIdle()

        // Home renders verbatim WebView screen and hides legacy chrome completely (no duplicate bars)
        composeTestRule.onNodeWithTag("home_screen_root").assertIsDisplayed()
        composeTestRule.onNodeWithTag("home_webview").assertIsDisplayed()
        composeTestRule.onNodeWithTag("al_red_line_navigation_rail").assertDoesNotExist()
        composeTestRule.onNodeWithTag("al_red_line_bottom_bar").assertDoesNotExist()
        composeTestRule.onNodeWithTag("top_menu_button").assertDoesNotExist()

        // Admin UI elements remain 100% absent from regular user experience
        composeTestRule.onNodeWithTag("rail_admin_dashboard").assertDoesNotExist()
        composeTestRule.onNodeWithTag("drawer_admin_dashboard").assertDoesNotExist()

        // Language state toggles cleanly between AR and EN
        assertEquals(AppLanguage.AR, vm.uiState.value.language)
        vm.setLanguage(AppLanguage.EN)
        composeTestRule.waitForIdle()
        assertEquals(AppLanguage.EN, vm.uiState.value.language)
    }

    @Test
    @Config(qualifiers = "w1280dp-h800dp-xhdpi")
    fun tabletDesktopViewport_isolatesHomeChrome_noAdminItem_andPreservesCoreQaEngine() {
        val vm = MainViewModel(userId = "qa_desktop_user", userDisplayName = "QA Desktop", userEmail = "qa@alredline.org")

        composeTestRule.setContent {
            AuthenticatedAlRedLineShell(
                viewModel = vm,
                onSignOut = {}
            )
        }
        composeTestRule.waitForIdle()

        // Home screen owns its built-in side drawer & bars even on wide screens (zero duplication)
        composeTestRule.onNodeWithTag("home_screen_root").assertIsDisplayed()
        composeTestRule.onNodeWithTag("home_webview").assertIsDisplayed()
        composeTestRule.onNodeWithTag("al_red_line_navigation_rail").assertDoesNotExist()
        composeTestRule.onNodeWithTag("al_red_line_bottom_bar").assertDoesNotExist()
        composeTestRule.onNodeWithTag("rail_admin_dashboard").assertDoesNotExist()

        // Verify all 23 core AL RED LINE Release QA checks still pass 100%
        vm.runReleaseQualityAudit()
        composeTestRule.waitUntil(timeoutMillis = 20_000L) {
            org.robolectric.shadows.ShadowLooper.idleMainLooper()
            vm.uiState.value.releaseQaReport != null && !vm.uiState.value.isRunningReleaseQa
        }
        val report = vm.uiState.value.releaseQaReport
        assertNotNull("Release QA report should be populated", report)
        assertTrue("All 23 core AL RED LINE QA checks should pass", report!!.allPassed)
    }
}
