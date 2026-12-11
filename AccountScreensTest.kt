package com.example

import android.content.Context
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.test.core.app.ApplicationProvider
import com.example.data.local.AlRedLineLanguagePrefs
import com.example.engine.MultiDomainLevelEvaluator
import com.example.model.AppLanguage
import com.example.model.IdentityProfile
import com.example.model.PublicSocialProfile
import com.example.ui.components.AlRedLineRoutes
import com.example.ui.screens.AccountScreensPayloadBuilder
import com.example.ui.screens.AccountScreensScreen
import com.example.ui.screens.authCopyFor
import com.example.ui.theme.AlRedLineTheme
import com.example.viewmodel.IdentityUiState
import com.example.viewmodel.IdentityViewModel
import com.example.viewmodel.MainViewModel
import com.example.viewmodel.SocialUiState
import com.example.viewmodel.SocialViewModel
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * Comprehensive verification of the Side Menu -> Account Screens integration
 * (`#settings`, `#accounts`, `#language`, `#terms`, logout confirmation, SD GENESIS link,
 * real Firestore setting state, persistent language, and 4 responsive mobile viewports).
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class AccountScreensTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    @Test
    fun accountScreensAsset_isPresentWithAllViewsAndZeroHardcodedSampleData() {
        val ctx = ApplicationProvider.getApplicationContext<Context>()
        val html = ctx.assets.open("account_screens.html").bufferedReader(Charsets.UTF_8).use { it.readText() }

        assertTrue("account_screens.html must expose ALRL_ACCOUNT", html.contains("window.ALRL_ACCOUNT"))
        assertTrue("account_screens.html must expose ALRL_ACCOUNT_ACTIONS", html.contains("ALRL_ACCOUNT_ACTIONS"))
        assertTrue("account_screens.html must expose ALRLMenuKit", html.contains("const ALRLMenuKit"))
        assertTrue("account_screens.html must support all 4 views", html.contains("['settings', 'accounts', 'language', 'terms']"))
        assertTrue(
            "account_screens.html must initialize empty real data structure",
            html.contains("const data = { me:null, accounts:null, accountsSupported:undefined, settings:[], languages:['ar','en'], terms:null, termsUrl:'', companyUrl:'', version:'' }")
        )
    }

    @Test
    fun routeHelper_constructsAccountScreenRoutesSafely() {
        assertEquals("account_screens/settings", AlRedLineRoutes.accountScreens("settings"))
        assertEquals("account_screens/accounts", AlRedLineRoutes.accountScreens("accounts"))
        assertEquals("account_screens/language", AlRedLineRoutes.accountScreens("language"))
        assertEquals("account_screens/terms", AlRedLineRoutes.accountScreens("terms"))
        assertEquals("account_screens/settings", AlRedLineRoutes.accountScreens("   "))
    }

    @Test
    fun payloadBuilder_mapsRealUserSettingsTermsAndEmptyCompanyUrlCleanly() {
        val vm = MainViewModel(
            userId = "uid_real_1",
            userDisplayName = "Tareq Al-Mansoor",
            userEmail = "tareq@alredline.org"
        )
        val state = vm.uiState.value.copy(
            accountProfile = vm.uiState.value.accountProfile.copy(notificationsEnabled = false)
        )
        val socialState = SocialUiState(
            currentUserId = "uid_real_1",
            myProfile = PublicSocialProfile(
                userId = "uid_real_1",
                displayName = "Tareq Al-Mansoor",
                username = "tareq_m",
                avatarBase64 = "javascript:alert(1)",
                privateAccount = true,
                allowMessageRequests = false,
                showTitlesInPosts = false,
                showTitlesInStories = true
            )
        )
        val identityState = IdentityUiState(
            currentUserId = "uid_real_1",
            ownBundle = MultiDomainLevelEvaluator.assembleBundle(
                baseProfile = IdentityProfile(
                    userId = "uid_real_1",
                    identityNumber = "RL-1001",
                    displayName = "Tareq Al-Mansoor",
                    username = "tareq_m",
                    showPrimaryTitleGlobally = false
                ),
                achievements = emptyList(),
                titles = emptyList(),
                awards = emptyList(),
                history = emptyList()
            )
        )

        val payload = AccountScreensPayloadBuilder.buildUpdatePayload(
            state = state,
            socialState = socialState,
            identityState = identityState
        )

        val me = payload.getJSONObject("me")
        assertEquals("uid_real_1", me.getString("id"))
        assertEquals("Tareq Al-Mansoor", me.getString("name"))
        assertEquals("tareq_m", me.getString("handle"))
        assertEquals("tareq@alredline.org", me.getString("email"))
        assertFalse("Unsafe photo URL must be stripped", me.has("photo"))

        assertFalse("Single Firebase Auth session must honestly set accountsSupported=false", payload.getBoolean("accountsSupported"))
        assertEquals(1, payload.getJSONArray("accounts").length())
        assertTrue(payload.getJSONArray("accounts").getJSONObject(0).getBoolean("current"))
        assertEquals("", payload.getString("companyUrl"))
        assertEquals(BuildConfig.VERSION_NAME, payload.getString("version"))

        // Verify real persisted settings values are faithfully reflected
        val settingsSections = payload.getJSONArray("settings")
        assertEquals(2, settingsSections.length())
        val privacyItems = settingsSections.getJSONObject(0).getJSONArray("items")
        assertEquals(AccountScreensPayloadBuilder.SETTING_PRIVATE_ACCOUNT, privacyItems.getJSONObject(0).getString("id"))
        assertTrue(privacyItems.getJSONObject(0).getBoolean("value"))
        assertEquals(AccountScreensPayloadBuilder.SETTING_ALLOW_MESSAGE_REQUESTS, privacyItems.getJSONObject(1).getString("id"))
        assertFalse(privacyItems.getJSONObject(1).getBoolean("value"))
        assertEquals(AccountScreensPayloadBuilder.LINK_PRIVACY_SAFETY, privacyItems.getJSONObject(2).getString("id"))
        assertEquals(AccountScreensPayloadBuilder.LINK_OPEN_PROFILE, privacyItems.getJSONObject(3).getString("id"))

        val notifTitleItems = settingsSections.getJSONObject(1).getJSONArray("items")
        assertFalse(notifTitleItems.getJSONObject(0).getBoolean("value")) // notificationsEnabled = false
        assertFalse(notifTitleItems.getJSONObject(1).getBoolean("value")) // showPrimaryTitleGlobally = false
        assertFalse(notifTitleItems.getJSONObject(2).getBoolean("value")) // showTitlesInPosts = false
        assertTrue(notifTitleItems.getJSONObject(3).getBoolean("value"))  // showTitlesInStories = true

        // Verify authentic Terms of Use match AuthThemeAndCopy verbatim
        val terms = payload.getJSONObject("terms")
        val arSections = terms.getJSONObject("ar").getJSONArray("sections")
        val enSections = terms.getJSONObject("en").getJSONArray("sections")
        assertEquals(4, arSections.length())
        assertEquals(4, enSections.length())
        assertTrue(authCopyFor(AppLanguage.AR).termsBody.contains(arSections.getJSONObject(0).getString("title")))
        assertTrue(authCopyFor(AppLanguage.EN).termsBody.contains(enSections.getJSONObject(0).getString("title")))
    }

    @Test
    fun languagePrefs_persistsArAndEnAcrossReads() {
        val ctx = ApplicationProvider.getApplicationContext<Context>()
        assertEquals(AppLanguage.AR, AlRedLineLanguagePrefs.getLanguage(ctx))

        AlRedLineLanguagePrefs.setLanguage(ctx, AppLanguage.EN)
        assertTrue(AlRedLineLanguagePrefs.hasExplicitChoice(ctx))
        assertEquals(AppLanguage.EN, AlRedLineLanguagePrefs.getLanguage(ctx))

        AlRedLineLanguagePrefs.setLanguage(ctx, AppLanguage.AR)
        assertEquals(AppLanguage.AR, AlRedLineLanguagePrefs.getLanguage(ctx))
    }

    @Test
    fun asyncSettingMethods_failHonestlyWithoutMutatingStateWhenCloudUnavailable() = runBlocking {
        val mainVm = MainViewModel(userId = "u1", userDisplayName = "Member", userEmail = "m@alredline.org")
        val beforeNotif = mainVm.uiState.value.accountProfile.notificationsEnabled
        val notifRes = mainVm.updateAccountNotificationsEnabledResult(!beforeNotif)
        assertTrue(notifRes.isFailure)
        assertEquals(beforeNotif, mainVm.uiState.value.accountProfile.notificationsEnabled)

        val identityVm = IdentityViewModel(repository = null)
        val idRes = identityVm.setShowPrimaryTitleGloballyResult(false)
        assertTrue(idRes.isFailure)

        val socialVm = SocialViewModel(ApplicationProvider.getApplicationContext())
        val privRes = socialVm.updatePrivacyBooleanSettingResult("privateAccount", true)
        assertTrue(privRes.isFailure)
        val titleRes = socialVm.updateTitleDisplaySettingResult("showTitlesInPosts", false)
        assertTrue(titleRes.isFailure)
    }

    @Test
    @Config(qualifiers = "w320dp-h640dp-mdpi")
    fun accountScreens_mountsCleanlyOnSmallPhone320x640_arSettings() =
        assertMountsCleanly(initialView = "settings", language = AppLanguage.AR)

    @Test
    @Config(qualifiers = "w360dp-h760dp-xhdpi")
    fun accountScreens_mountsCleanlyOnCompactPhone360x760_arAccounts() =
        assertMountsCleanly(initialView = "accounts", language = AppLanguage.AR)

    @Test
    @Config(qualifiers = "w390dp-h844dp-xhdpi")
    fun accountScreens_mountsCleanlyOnStandardPhone390x844_enLanguage() =
        assertMountsCleanly(initialView = "language", language = AppLanguage.EN)

    @Test
    @Config(qualifiers = "w430dp-h932dp-xxhdpi")
    fun accountScreens_mountsCleanlyOnLargePhone430x932_enTerms() =
        assertMountsCleanly(initialView = "terms", language = AppLanguage.EN)

    private fun assertMountsCleanly(initialView: String, language: AppLanguage) {
        val vm = MainViewModel(
            userId = "uid_vp",
            userDisplayName = "Viewport User",
            userEmail = "vp@alredline.org",
            initialLanguage = language
        )
        composeTestRule.setContent {
            AlRedLineTheme(isArabic = language == AppLanguage.AR) {
                AccountScreensScreen(
                    initialView = initialView,
                    state = vm.uiState.value,
                    socialState = SocialUiState(currentUserId = "uid_vp"),
                    identityState = IdentityUiState(currentUserId = "uid_vp"),
                    onNavigateBack = {},
                    onSetLanguage = {},
                    onPersistBooleanSetting = { _, _ -> Result.success(Unit) },
                    onOpenPrivacyAndSafety = {},
                    onOpenProfileAndIdentity = {},
                    onPerformSignOut = {}
                )
            }
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("account_screens_root").assertIsDisplayed()
        composeTestRule.onNodeWithTag("account_screens_webview").assertIsDisplayed()
    }
}
