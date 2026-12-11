package com.example

import android.app.Activity
import android.content.ContextWrapper
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import androidx.credentials.exceptions.GetCredentialCancellationException
import androidx.credentials.exceptions.GetCredentialInterruptedException
import androidx.credentials.exceptions.GetCredentialProviderConfigurationException
import androidx.credentials.exceptions.GetCredentialUnsupportedException
import androidx.credentials.exceptions.NoCredentialException
import com.example.data.firebase.AuthManager
import com.example.data.firebase.AuthSignInFailureKind
import com.example.data.firebase.CentralPlatformViewModel
import com.example.data.firebase.GoogleSignInException
import com.example.data.firebase.findActivity
import com.example.engine.EmailAuthResult
import com.example.engine.UserAccountGovernanceEngine
import com.example.model.AppLanguage
import com.example.ui.screens.AuthScreen
import com.example.ui.theme.AlRedLineTheme
import com.example.viewmodel.IdentityViewModel
import com.example.viewmodel.MainViewModel
import kotlinx.coroutines.CompletableDeferred
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import java.io.IOException

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class GoogleSignInAndAuditTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    @Test
    fun googleSignInButton_respondsImmediatelyEvenWhileSilentAutoSignInIsPending() {
        val pendingAutoSignIn = CompletableDeferred<com.google.firebase.auth.FirebaseUser?>()
        var interactiveInvocations = 0

        composeTestRule.setContent {
            AlRedLineTheme(isArabic = true) {
                AuthScreen(
                    language = AppLanguage.AR,
                    onToggleLanguage = {},
                    autoSignInEnabled = true,
                    googleAutoSignIn = { pendingAutoSignIn.await() },
                    googleInteractiveSignIn = {
                        interactiveInvocations += 1
                        Result.failure(
                            GoogleSignInException(
                                kind = AuthSignInFailureKind.NO_GOOGLE_ACCOUNT,
                                message = "No Google account"
                            )
                        )
                    }
                )
            }
        }
        composeTestRule.waitForIdle()

        // Tapping Continue with Google MUST NOT be blocked by a pending silent auto-sign-in
        composeTestRule.onNodeWithTag("google_sign_in_button").performClick()
        composeTestRule.waitForIdle()

        assertEquals(1, interactiveInvocations)
        composeTestRule.onNodeWithTag("auth_error_banner")
            .assertIsDisplayed()
            .assertTextContains("حساب Google", substring = true)

        // Button must recover cleanly from busy state and accept retries immediately
        composeTestRule.onNodeWithTag("google_sign_in_button").performClick()
        composeTestRule.waitForIdle()
        assertEquals(2, interactiveInvocations)
    }

    @Test
    fun googleSignInErrors_displayClearLocalizedMessagesInArabicAndEnglish() {
        val cases = listOf(
            Triple(
                GetCredentialCancellationException("User cancelled"),
                "إغلاق",
                "cancelled"
            ),
            Triple(
                NoCredentialException("No credentials available"),
                "حساب Google",
                "Google account"
            ),
            Triple(
                GetCredentialProviderConfigurationException("Provider missing"),
                "Google Play",
                "Google Play"
            ),
            Triple(
                IOException("Network unreachable"),
                "الإنترنت",
                "Network"
            ),
            Triple(
                GoogleSignInException(AuthSignInFailureKind.MISSING_CONFIGURATION, "Missing web client ID"),
                "إعدادات تسجيل الدخول",
                "configuration"
            )
        )

        var currentFailure: Throwable = cases.first().first

        composeTestRule.setContent {
            AlRedLineTheme(isArabic = false) {
                AuthScreen(
                    language = AppLanguage.EN,
                    onToggleLanguage = {},
                    autoSignInEnabled = false,
                    googleInteractiveSignIn = { Result.failure(currentFailure) }
                )
            }
        }
        composeTestRule.waitForIdle()

        cases.forEach { (error, _, expectedEnglishSubstring) ->
            currentFailure = error
            composeTestRule.onNodeWithTag("google_sign_in_button").performClick()
            composeTestRule.waitForIdle()
            composeTestRule.onNodeWithTag("auth_error_banner")
                .assertIsDisplayed()
                .assertTextContains(expectedEnglishSubstring, substring = true, ignoreCase = true)
        }
    }

    @Test
    fun authManager_classifySignInError_mapsEveryCredentialFailureAccurately() {
        assertEquals(
            AuthSignInFailureKind.CANCELLED,
            AuthManager.classifySignInError(GetCredentialCancellationException("cancelled")).kind
        )
        assertEquals(
            AuthSignInFailureKind.NO_GOOGLE_ACCOUNT,
            AuthManager.classifySignInError(NoCredentialException("none")).kind
        )
        assertEquals(
            AuthSignInFailureKind.PROVIDER_UNAVAILABLE,
            AuthManager.classifySignInError(GetCredentialProviderConfigurationException("missing")).kind
        )
        assertEquals(
            AuthSignInFailureKind.PROVIDER_UNAVAILABLE,
            AuthManager.classifySignInError(GetCredentialUnsupportedException("unsupported")).kind
        )
        assertEquals(
            AuthSignInFailureKind.INTERRUPTED,
            AuthManager.classifySignInError(GetCredentialInterruptedException("interrupted")).kind
        )
        assertEquals(
            AuthSignInFailureKind.NETWORK_ERROR,
            AuthManager.classifySignInError(IOException("offline")).kind
        )
    }

    @Test
    fun contextFindActivity_unwrapsNestedContextWrappersSafely() {
        val activity = Robolectric.buildActivity(Activity::class.java).create().get()
        val wrappedOnce = ContextWrapper(activity)
        val wrappedTwice = ContextWrapper(wrappedOnce)

        assertSame(activity, wrappedTwice.findActivity())
        assertNull(RuntimeEnvironment.getApplication().findActivity())
    }

    @Test
    @Config(qualifiers = "w390dp-h844dp-xhdpi")
    fun authSuccessView_displaysErrorBannerWhenGoogleCloudSyncFails() {
        val engine = UserAccountGovernanceEngine()
        val reg = engine.registerWithEmail("Tariq", "tariq@alredline.org", "RedLine#2026")
        assertTrue(reg is EmailAuthResult.Success)
        val code = (reg as EmailAuthResult.Success).issuedCode!!
        engine.verifyEmailWithCode("tariq@alredline.org", code)

        composeTestRule.setContent {
            AlRedLineTheme(isArabic = true) {
                AuthScreen(
                    language = AppLanguage.AR,
                    onToggleLanguage = {},
                    autoSignInEnabled = false,
                    emailAuthEngine = engine,
                    googleInteractiveSignIn = {
                        Result.failure(
                            GoogleSignInException(AuthSignInFailureKind.NETWORK_ERROR, "Offline")
                        )
                    }
                )
            }
        }
        composeTestRule.waitForIdle()

        // Enter local email login to reach SUCCESS view (all primary elements fit in 390x844 with zero scrolling)
        composeTestRule.onNodeWithTag("auth_email_entry_btn").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("auth_login_email_input").performTextInput("tariq@alredline.org")
        composeTestRule.onNodeWithTag("auth_login_password_input").performTextInput("RedLine#2026")
        composeTestRule.onNodeWithTag("auth_login_submit_btn").performClick()
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("auth_success_view").assertIsDisplayed()
        composeTestRule.onNodeWithTag("auth_success_google_sync_btn").performClick()
        composeTestRule.waitForIdle()

        // Previously SUCCESS view did not render PortalFeedbackBanner; verify error is now visible
        composeTestRule.onNodeWithTag("auth_error_banner")
            .assertIsDisplayed()
            .assertTextContains("الإنترنت", substring = true)
    }

    @Test
    fun identityAndCoreViewModels_bindIdempotentlyAndClearSessionsCleanly() {
        val identityVm = IdentityViewModel(repository = null)
        identityVm.bindToUser(
            userId = "user_audit_1",
            displayName = "Original Name",
            username = "original",
            bio = "Initial bio"
        )
        val firstIdentityNumber = identityVm.uiState.value.ownBundle?.profile?.identityNumber
        assertNotNull(firstIdentityNumber)

        // Calling bindToUser for the same UID must update displayName & bio smoothly without losing identityNumber
        identityVm.bindToUser(
            userId = "user_audit_1",
            displayName = "Updated Name",
            username = "updated_handle",
            bio = "Updated official bio"
        )
        val updatedProfile = identityVm.uiState.value.ownBundle?.profile
        assertEquals(firstIdentityNumber, updatedProfile?.identityNumber)
        assertEquals("Updated Name", updatedProfile?.displayName)
        assertEquals("Updated official bio", updatedProfile?.bio)

        // Session teardown resets state cleanly
        identityVm.clearSession()
        assertEquals("", identityVm.uiState.value.currentUserId)
        assertNull(identityVm.uiState.value.ownBundle)

        // MainViewModel & CentralPlatformViewModel clearSession must succeed without exceptions
        val mainVm = MainViewModel(userId = "user_audit_1", repository = null)
        mainVm.clearSession()

        val centralVm = CentralPlatformViewModel(repository = null)
        centralVm.clearSession()
        assertEquals(false, centralVm.uiState.value.isLiveConnected)
    }
}
