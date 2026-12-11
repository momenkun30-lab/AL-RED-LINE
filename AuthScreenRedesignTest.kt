package com.example

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.engine.UserAccountGovernanceEngine
import com.example.model.AppLanguage
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.isValidAuthEmail
import com.example.ui.screens.scoreAuthPassword
import com.example.ui.theme.AlRedLineTheme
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
class AuthScreenRedesignTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    private fun assertAllPrimaryChooseElementsFitInOneScreenWithoutScrolling(
        viewportWidth: Dp,
        viewportHeight: Dp
    ) {
        val rootBounds = composeTestRule.onNodeWithTag("auth_screen_root").getUnclippedBoundsInRoot()
        val maxY = rootBounds.bottom
        val maxX = rootBounds.right

        val requiredTags = listOf(
            "auth_language_toggle",
            "auth_wordmark_title",
            "auth_wordmark_subtitle",
            "auth_medallion",
            "auth_logo_sd_genesis",
            "auth_logo_al_red_line",
            "auth_governance_badge",
            "auth_lead_text",
            "auth_cyber_portal",
            "auth_portal_title",
            "google_sign_in_button",
            "auth_email_entry_btn",
            "auth_go_register_link",
            "auth_footer_terms_link",
            "auth_footer_privacy_link",
            "auth_footer_copyright"
        )

        requiredTags.forEach { tag ->
            val node = composeTestRule.onNodeWithTag(tag)
            node.assertIsDisplayed()
            val bounds = node.getUnclippedBoundsInRoot()
            assertTrue(
                "[$viewportWidth x $viewportHeight] Element '$tag' top (${bounds.top}) must be >= 0.dp",
                bounds.top >= (-0.5).dp
            )
            assertTrue(
                "[$viewportWidth x $viewportHeight] Element '$tag' bottom (${bounds.bottom}) must fit within viewport height ($maxY)",
                bounds.bottom <= maxY + 1.dp
            )
            assertTrue(
                "[$viewportWidth x $viewportHeight] Element '$tag' left (${bounds.left}) must be >= 0.dp (no horizontal overflow)",
                bounds.left >= (-0.5).dp
            )
            assertTrue(
                "[$viewportWidth x $viewportHeight] Element '$tag' right (${bounds.right}) must fit within viewport width ($maxX)",
                bounds.right <= maxX + 1.dp
            )
        }

        // Verify zero vertical overlap between Identity section, Portal Card, and Footer
        val leadBottom = composeTestRule.onNodeWithTag("auth_lead_text").getUnclippedBoundsInRoot().bottom
        val portalBounds = composeTestRule.onNodeWithTag("auth_cyber_portal").getUnclippedBoundsInRoot()
        val footerTop = composeTestRule.onNodeWithTag("auth_footer_terms_link").getUnclippedBoundsInRoot().top
        assertTrue(
            "[$viewportWidth x $viewportHeight] Lead text ($leadBottom) must not overlap Cyber Portal top (${portalBounds.top})",
            leadBottom <= portalBounds.top + 1.dp
        )
        assertTrue(
            "[$viewportWidth x $viewportHeight] Cyber Portal bottom (${portalBounds.bottom}) must not overlap Footer top ($footerTop)",
            portalBounds.bottom <= footerTop + 1.dp
        )
    }

    @Test
    fun emailAndPasswordStrengthHelpers_matchReferenceSpec() {
        assertTrue(isValidAuthEmail("member@alredline.org"))
        assertFalse(isValidAuthEmail("invalid-email"))
        assertEquals(0, scoreAuthPassword(""))
        assertEquals(1, scoreAuthPassword("abc"))
        assertEquals(2, scoreAuthPassword("abcdefgh1"))
        assertEquals(3, scoreAuthPassword("Abcdefgh12"))
        assertEquals(4, scoreAuthPassword("Abcdefgh1234!"))
    }

    @Test
    @Config(qualifiers = "w360dp-h640dp-xhdpi")
    fun smallPhone360x640_fitsEntireLoginScreenWithZeroScrolling() {
        composeTestRule.setContent {
            AlRedLineTheme(isArabic = true) {
                AuthScreen(
                    language = AppLanguage.AR,
                    onToggleLanguage = {},
                    autoSignInEnabled = false
                )
            }
        }
        composeTestRule.waitForIdle()
        assertAllPrimaryChooseElementsFitInOneScreenWithoutScrolling(360.dp, 640.dp)
    }

    @Test
    @Config(qualifiers = "w360dp-h780dp-xhdpi")
    fun mediumPhone360x780_fitsEntireLoginScreenWithZeroScrolling() {
        composeTestRule.setContent {
            AlRedLineTheme(isArabic = true) {
                AuthScreen(
                    language = AppLanguage.AR,
                    onToggleLanguage = {},
                    autoSignInEnabled = false
                )
            }
        }
        composeTestRule.waitForIdle()
        assertAllPrimaryChooseElementsFitInOneScreenWithoutScrolling(360.dp, 780.dp)
    }

    @Test
    @Config(qualifiers = "w412dp-h915dp-xhdpi")
    fun largeTallPhone412x915_fitsEntireLoginScreenWithZeroScrolling() {
        composeTestRule.setContent {
            AlRedLineTheme(isArabic = true) {
                AuthScreen(
                    language = AppLanguage.AR,
                    onToggleLanguage = {},
                    autoSignInEnabled = false
                )
            }
        }
        composeTestRule.waitForIdle()
        assertAllPrimaryChooseElementsFitInOneScreenWithoutScrolling(412.dp, 915.dp)
    }

    @Test
    @Config(qualifiers = "w390dp-h844dp-xhdpi")
    fun standardPhone390x844_fitsChooseAndEmailLoginViewsWithoutScrolling_andSupportsAllInteractions() {
        var lang by mutableStateOf(AppLanguage.AR)

        composeTestRule.setContent {
            AlRedLineTheme(isArabic = lang == AppLanguage.AR) {
                AuthScreen(
                    language = lang,
                    onToggleLanguage = {
                        lang = if (lang == AppLanguage.AR) AppLanguage.EN else AppLanguage.AR
                    },
                    autoSignInEnabled = false
                )
            }
        }
        composeTestRule.waitForIdle()

        // 1. All CHOOSE elements fit in ONE viewport with ZERO scrolling
        assertAllPrimaryChooseElementsFitInOneScreenWithoutScrolling(390.dp, 844.dp)

        // 2. Tap profession icon -> displays floating gold profession pill label, then auto-dismisses after 2.2s
        composeTestRule.mainClock.autoAdvance = false
        composeTestRule.onNodeWithTag("auth_prof_doctor").performClick()
        composeTestRule.mainClock.advanceTimeBy(350L)
        composeTestRule.onNodeWithTag("auth_prof_active_label").assertIsDisplayed()
            .assertTextContains("الطبيب")
        composeTestRule.mainClock.autoAdvance = true
        composeTestRule.waitForIdle()

        // 3. Toggle language AR -> EN and verify portal title updates cleanly
        composeTestRule.onNodeWithTag("auth_language_toggle").performClick()
        composeTestRule.waitForIdle()
        assertEquals(AppLanguage.EN, lang)
        composeTestRule.onNodeWithTag("auth_portal_title").assertTextContains("Secure Access Gateway")

        // 4. Footer legal link opens styled in-app Terms dialog directly (NO scroll needed!)
        composeTestRule.onNodeWithTag("auth_footer_terms_link").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("auth_legal_dialog").assertIsDisplayed()
        composeTestRule.onNodeWithTag("auth_legal_close_btn").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("auth_legal_dialog").assertDoesNotExist()

        // 5. Switch to Email LOGIN view -> Email, Password, Forgot, Submit, and Footer ALL fit in one screen!
        composeTestRule.onNodeWithTag("auth_email_entry_btn").performClick()
        composeTestRule.waitForIdle()
        val rootBottom = composeTestRule.onNodeWithTag("auth_screen_root").getUnclippedBoundsInRoot().bottom
        listOf(
            "auth_wordmark_title",
            "auth_medallion",
            "auth_login_email_input",
            "auth_login_password_input",
            "auth_forgot_link",
            "auth_login_submit_btn",
            "auth_footer_copyright"
        ).forEach { tag ->
            val node = composeTestRule.onNodeWithTag(tag)
            node.assertIsDisplayed()
            val b = node.getUnclippedBoundsInRoot()
            assertTrue("LOGIN view '$tag' bottom (${b.bottom}) must fit within $rootBottom", b.bottom <= rootBottom + 1.dp)
        }
    }

    @Test
    @Config(qualifiers = "w390dp-h460dp-xhdpi")
    fun keyboardOpenViewportSimulation_compactsEmblemAndKeepsLoginInputsUsable() {
        val engine = UserAccountGovernanceEngine()
        val reg = engine.registerWithEmail("Tariq", "tariq@alredline.org", "RedLine#2026")
        assertTrue(reg is com.example.engine.EmailAuthResult.Success)
        val code = (reg as com.example.engine.EmailAuthResult.Success).issuedCode!!
        engine.verifyEmailWithCode("tariq@alredline.org", code)

        composeTestRule.setContent {
            AlRedLineTheme(isArabic = true) {
                AuthScreen(
                    language = AppLanguage.AR,
                    onToggleLanguage = {},
                    autoSignInEnabled = false,
                    emailAuthEngine = engine
                )
            }
        }
        composeTestRule.waitForIdle()

        // Emblem compacts smoothly when viewport height simulates soft keyboard open (460dp)
        val medallionBounds = composeTestRule.onNodeWithTag("auth_medallion").getUnclippedBoundsInRoot()
        assertTrue("Medallion should compact cleanly under IME height", (medallionBounds.bottom - medallionBounds.top) < 80.dp)

        // Open Email login form, type credentials & submit smoothly with temporary scroll support
        composeTestRule.onNodeWithTag("auth_email_entry_btn").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("auth_login_email_input").performScrollTo().performTextInput("tariq@alredline.org")
        composeTestRule.onNodeWithTag("auth_login_password_input").performScrollTo().performTextInput("RedLine#2026")
        composeTestRule.onNodeWithTag("auth_login_submit_btn").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("auth_success_view").assertIsDisplayed()
    }

    @Test
    @Config(qualifiers = "w340dp-h780dp-xhdpi")
    fun loginScreen_completeEmailRegisterVerifyLoginAndPasswordResetFlow_onCompactViewport() {
        val engine = UserAccountGovernanceEngine()

        composeTestRule.setContent {
            AlRedLineTheme(isArabic = true) {
                AuthScreen(
                    language = AppLanguage.AR,
                    onToggleLanguage = {},
                    autoSignInEnabled = false,
                    emailAuthEngine = engine
                )
            }
        }
        composeTestRule.waitForIdle()

        // 1. Navigate to Register view from choose screen
        composeTestRule.onNodeWithTag("auth_go_register_link").performClick()
        composeTestRule.waitForIdle()

        // Validation check: submitting empty form displays error banner
        composeTestRule.onNodeWithTag("auth_reg_submit_btn").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("auth_error_banner").assertIsDisplayed()

        // Fill valid registration data + check Terms checkbox
        composeTestRule.onNodeWithTag("auth_reg_email_input").performScrollTo().performTextInput("tariq@alredline.org")
        composeTestRule.onNodeWithTag("auth_reg_password_input").performScrollTo().performTextInput("RedLine#2026")
        composeTestRule.onNodeWithTag("auth_reg_confirm_input").performScrollTo().performTextInput("RedLine#2026")
        composeTestRule.onNodeWithTag("auth_password_meter").assertIsDisplayed()
        composeTestRule.onNodeWithTag("auth_terms_checkbox").performScrollTo().performClick()
        composeTestRule.onNodeWithTag("auth_reg_submit_btn").performScrollTo().performClick()
        composeTestRule.waitForIdle()

        // 2. Verify view opens with issued 6-digit code stored in engine
        composeTestRule.onNodeWithTag("auth_verify_code_input").assertIsDisplayed()
        val registeredRecord = engine.getLocalEmailAccount("tariq@alredline.org")
        assertNotNull(registeredRecord)
        assertFalse(registeredRecord!!.emailVerified)

        // Enter the exact issued verification code
        composeTestRule.onNodeWithTag("auth_verify_code_input").performTextInput(registeredRecord.verificationCode)
        composeTestRule.onNodeWithTag("auth_verify_submit_btn").performScrollTo().performClick()
        composeTestRule.waitForIdle()

        // Account is now verified and returned to LOGIN with success banner
        assertTrue(engine.getLocalEmailAccount("tariq@alredline.org")!!.emailVerified)
        composeTestRule.onNodeWithTag("auth_success_banner").performScrollTo().assertIsDisplayed()

        // 3. Forgot password -> Reset password full roundtrip
        composeTestRule.onNodeWithTag("auth_forgot_link").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("auth_forgot_submit_btn").performScrollTo().performClick()
        composeTestRule.waitForIdle()

        val resetCode = engine.getLocalEmailAccount("tariq@alredline.org")!!.passwordResetCode
        assertNotNull(resetCode)
        composeTestRule.onNodeWithTag("auth_reset_code_input").performScrollTo().performTextInput(resetCode!!)
        composeTestRule.onNodeWithTag("auth_reset_password_input").performScrollTo().performTextInput("NewRedLine#2026")
        composeTestRule.onNodeWithTag("auth_reset_confirm_input").performScrollTo().performTextInput("NewRedLine#2026")
        composeTestRule.onNodeWithTag("auth_reset_submit_btn").performScrollTo().performClick()
        composeTestRule.waitForIdle()

        // 4. Sign in with new password -> transitions to emerald SUCCESS view
        composeTestRule.onNodeWithTag("auth_login_password_input").performScrollTo().performTextInput("NewRedLine#2026")
        composeTestRule.onNodeWithTag("auth_login_submit_btn").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("auth_success_view").assertIsDisplayed()
    }
}
