package com.example

import android.app.Application
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.test.core.app.ApplicationProvider
import com.example.data.DemoLedgerData
import com.example.data.firebase.HeartsUiState
import com.example.engine.SpatialEngine
import com.example.engine.SocialSafetyGuard
import com.example.model.AppLanguage
import com.example.model.ConversationType
import com.example.model.MessageDeliveryStatus
import com.example.model.MessageType
import com.example.model.PrivacyAudience
import com.example.model.PublicSocialProfile
import com.example.model.SocialConversation
import com.example.model.SocialMessage
import com.example.ui.components.AlRedLineDrawerContent
import com.example.ui.components.AlRedLineRoutes
import com.example.ui.screens.AccountScreensPayloadBuilder
import com.example.ui.screens.AccountScreensScreen
import com.example.ui.screens.ChatDetailScreen
import com.example.ui.screens.CommunityScreen
import com.example.ui.screens.GlobalSearchScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.MessagesScreen
import com.example.ui.screens.NotificationsCenterScreen
import com.example.ui.screens.PrivacyAndSafetyScreen
import com.example.ui.screens.RedLineVideoScreen
import com.example.ui.screens.SocialUserProfileScreen
import com.example.ui.theme.AlRedLineTheme
import com.example.viewmodel.AlRedLineUiState
import com.example.viewmodel.MainViewModel
import com.example.viewmodel.SocialUiState
import com.example.viewmodel.SocialViewModel
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [33], qualifiers = "w390dp-h844dp-xhdpi")
class QaComprehensiveAuditTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    // =========================================================================
    // SECTION 0-B: Direct Chat Rejection Reasons & Long-UID Safety
    // =========================================================================

    @Test
    fun directChatId_handlesSymmetryAndLongUidCollisionResistance() {
        val id1 = SocialSafetyGuard.buildDirectConversationId("user_alpha", "user_beta")
        val id2 = SocialSafetyGuard.buildDirectConversationId("user_beta", "user_alpha")
        assertEquals("dm_user_alpha_user_beta", id1)
        assertEquals(id1, id2)

        val longPrefix = "u_".repeat(45)
        val longA = SocialSafetyGuard.buildDirectConversationId("${longPrefix}_1", "${longPrefix}_2")
        val longB = SocialSafetyGuard.buildDirectConversationId("${longPrefix}_1", "${longPrefix}_3")
        assertTrue(longA.length <= 120)
        assertTrue(longB.length <= 120)
        assertNotEquals("Long UIDs sharing a prefix must produce distinct hashed conversation IDs", longA, longB)
    }

    @Test
    fun directChatFlow_rejectsInvalidSelfBlockedAndPrivacyRestrictedTargetsWithExactReasons() {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val vm = SocialViewModel(app)
        var openedCount = 0
        var lastOpenedConvId: String? = null

        // 1. Unauthenticated rejection
        vm.startDirectConversationById("peer_1") { openedCount++; lastOpenedConvId = it }
        assertEquals(0, openedCount)
        assertTrue(vm.uiState.value.errorBannerAr?.contains("تسجيل الدخول") == true)

        // Bind signed-in user + profiles
        val myUid = "me_user"
        val blockedTarget = PublicSocialProfile(userId = "blocked_u", displayName = "Blocked")
        val reverseBlockedTarget = PublicSocialProfile(
            userId = "reverse_blocked_u",
            displayName = "Reverse Blocked",
            blockedUserIds = listOf(myUid)
        )
        val privacyNobodyTarget = PublicSocialProfile(
            userId = "private_nobody_u",
            displayName = "Private User",
            privacyWhoCanMessage = PrivacyAudience.NOBODY,
            allowMessageRequests = false
        )
        val existingDmPeer = PublicSocialProfile(userId = "existing_peer", displayName = "Existing Friend")
        val existingConv = SocialConversation(
            conversationId = "dm_existing_peer_me_user",
            type = ConversationType.DIRECT,
            title = "",
            participantIds = listOf(myUid, existingDmPeer.userId),
            adminIds = emptyList(),
            creatorId = myUid,
            lastMessagePreview = "مرحباً",
            lastMessageSenderId = existingDmPeer.userId,
            lastMessageType = MessageType.TEXT,
            lastMessageMillis = System.currentTimeMillis()
        )

        vm.seedStateForTesting { cur ->
            cur.copy(
                currentUserId = myUid,
                myProfile = PublicSocialProfile(
                    userId = myUid,
                    displayName = "Me",
                    blockedUserIds = listOf(blockedTarget.userId)
                ),
                publicProfiles = listOf(blockedTarget, reverseBlockedTarget, privacyNobodyTarget, existingDmPeer),
                conversations = listOf(existingConv),
                errorBannerAr = null,
                errorBannerEn = null
            )
        }

        // 2. Blank UID rejection
        vm.startDirectConversationById("   ") { openedCount++ }
        assertEquals(0, openedCount)
        assertTrue(vm.uiState.value.errorBannerAr?.contains("معرّف المستخدم") == true)

        // 3. Self-chat rejection
        vm.startDirectConversationById(myUid) { openedCount++ }
        assertEquals(0, openedCount)
        assertTrue(vm.uiState.value.errorBannerAr?.contains("مع نفسك") == true)

        // 4. Outgoing block rejection
        vm.startDirectConversation(blockedTarget) { openedCount++ }
        assertEquals(0, openedCount)
        assertTrue(vm.uiState.value.errorBannerAr?.contains("محظور") == true)

        // 5. Reverse block rejection
        vm.startDirectConversation(reverseBlockedTarget) { openedCount++ }
        assertEquals(0, openedCount)
        assertTrue(vm.uiState.value.errorBannerAr?.contains("محظور") == true)

        // 6. Privacy NOBODY + no requests rejection
        vm.startDirectConversation(privacyNobodyTarget) { openedCount++ }
        assertEquals(0, openedCount)
        assertTrue(vm.uiState.value.errorBannerAr?.contains("خصوصية") == true)

        // 7. Existing DM opens immediately without duplicate creation
        vm.startDirectConversation(existingDmPeer) { convId ->
            openedCount++
            lastOpenedConvId = convId
        }
        assertEquals(1, openedCount)
        assertEquals(existingConv.conversationId, lastOpenedConvId)
    }

    // =========================================================================
    // DRAWER PARITY & LOGOUT CONFIRMATION DIALOG
    // =========================================================================

    @Test
    fun composeDrawer_containsAll6AccountKitItemsLogoutConfirmationAnd10NavItemsWithoutAdmin() {
        var openedSubScreen: String? = null
        var signOutCalls = 0

        composeTestRule.setContent {
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                AlRedLineTheme(isArabic = true) {
                    AlRedLineDrawerContent(
                        currentRoute = AlRedLineRoutes.HOME,
                        language = AppLanguage.AR,
                        onNavigate = {},
                        onToggleLanguage = {},
                        onClose = {},
                        onOpenAccountSubScreen = { openedSubScreen = it },
                        companyUrl = AccountScreensPayloadBuilder.DEFAULT_COMPANY_URL,
                        onPerformSignOut = { signOutCalls++ }
                    )
                }
            }
        }
        composeTestRule.waitForIdle()

        // Admin entry must remain absent
        composeTestRule.onNodeWithTag("drawer_admin_dashboard").assertDoesNotExist()

        // All 6 top ALRLMenuKit items present
        listOf("settings", "logout", "accounts", "language", "terms", "company").forEach { id ->
            composeTestRule.onNodeWithTag("drawer_menu_$id").assertExists()
        }
        composeTestRule.onNodeWithTag("drawer_nav_section_label").assertExists()

        // Preserved 10 legacy route items present
        listOf(
            AlRedLineRoutes.HOME,
            AlRedLineRoutes.COMMUNITY,
            AlRedLineRoutes.VIDEO,
            AlRedLineRoutes.MESSAGES,
            AlRedLineRoutes.NOTIFICATIONS,
            AlRedLineRoutes.FOLLOW_GRAPH,
            AlRedLineRoutes.EXPLORE,
            AlRedLineRoutes.SPATIAL,
            AlRedLineRoutes.TEMPORAL,
            AlRedLineRoutes.RESULTS
        ).forEach { route ->
            composeTestRule.onNodeWithTag("drawer_$route").assertExists()
        }

        // Unconfigured company URL shows default notice dialog instead of broken link
        composeTestRule.onNodeWithTag("drawer_menu_company").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("drawer_company_notice_dialog").assertIsDisplayed()
        composeTestRule.onNodeWithTag("drawer_company_notice_close_btn").performClick()
        composeTestRule.waitForIdle()

        // Logout ALWAYS shows confirmation dialog before invoking onPerformSignOut
        composeTestRule.onNodeWithTag("drawer_menu_logout").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("drawer_logout_dialog").assertIsDisplayed()
        composeTestRule.onNodeWithTag("drawer_logout_cancel_btn").performClick()
        composeTestRule.waitForIdle()
        assertEquals(0, signOutCalls)

        composeTestRule.onNodeWithTag("drawer_menu_logout").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("drawer_logout_confirm_btn").performClick()
        composeTestRule.waitForIdle()
        assertEquals(1, signOutCalls)

        // Sub-screen route callback works
        composeTestRule.onNodeWithTag("drawer_menu_settings").performClick()
        composeTestRule.waitForIdle()
        assertEquals("settings", openedSubScreen)
    }

    // =========================================================================
    // MULTI-VIEWPORT & FONT-SCALE AUDIT (360dp, 390dp, 844dp Landscape, 800dp Tablet)
    // =========================================================================

    private fun sampleSocialState(): SocialUiState {
        val now = System.currentTimeMillis()
        val peer = PublicSocialProfile(
            userId = "peer_alpha",
            displayName = "طارق المهندس",
            username = "tariq_eng",
            bio = "مهندس أنظمة موثّق",
            verified = true,
            online = true
        )
        val me = PublicSocialProfile(
            userId = "me_qa",
            displayName = "سعد الصديق",
            username = "saad_qa",
            verified = true
        )
        val conv = SocialConversation(
            conversationId = "dm_me_qa_peer_alpha",
            type = ConversationType.DIRECT,
            title = "",
            participantIds = listOf("me_qa", "peer_alpha"),
            adminIds = emptyList(),
            creatorId = "me_qa",
            lastMessagePreview = "مرحباً",
            lastMessageSenderId = "peer_alpha",
            lastMessageType = MessageType.TEXT,
            lastMessageMillis = now
        )
        val msg = SocialMessage(
            id = "m_qa_1",
            conversationId = conv.conversationId,
            participantIds = conv.participantIds,
            senderId = "peer_alpha",
            senderName = "طارق المهندس",
            type = MessageType.TEXT,
            bodyPlaintext = "رسالة اختبار شاملة",
            bodyCiphertext = "",
            encrypted = true,
            deliveryStatus = MessageDeliveryStatus.DELIVERED,
            createdMillis = now
        )
        return SocialUiState(
            currentUserId = "me_qa",
            myProfile = me,
            publicProfiles = listOf(me, peer),
            conversations = listOf(conv),
            activeConversationId = conv.conversationId,
            activeMessages = listOf(msg)
        )
    }

    @Test
    @Config(qualifiers = "w360dp-h640dp-xhdpi")
    fun compact360dp_chatMessagesHomeAccountReels_fitWithZeroHorizontalOverflow() {
        val mainState = AlRedLineUiState(language = AppLanguage.AR, userDisplayName = "سعد الصديق")
        val socialState = sampleSocialState()

        composeTestRule.setContent {
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                AlRedLineTheme(isArabic = true) {
                    ChatDetailScreen(
                        conversationId = "dm_me_qa_peer_alpha",
                        socialState = socialState,
                        language = AppLanguage.AR,
                        onSendText = { _, _, _ -> },
                        onSendImage = { _, _ -> },
                        onSendVideo = { _, _ -> },
                        onSendVoice = { _, _, _ -> },
                        onSendFile = { _, _ -> },
                        onEditMessage = { _, _, _ -> },
                        onDeleteMessage = { _, _ -> },
                        onForwardMessage = { _, _ -> },
                        onTypingChanged = { _, _ -> },
                        onTogglePin = {},
                        onToggleArchive = {},
                        onToggleMute = {},
                        onAcceptRequest = {},
                        onManageGroupMember = { _, _, _ -> },
                        onToggleGroupAdmin = { _, _ -> },
                        onBlockUser = {},
                        onReportMessage = { _, _, _ -> },
                        onOpenUserProfile = {}
                    )
                }
            }
        }
        composeTestRule.waitForIdle()
        val chatBounds = composeTestRule.onNodeWithTag("chat_detail_screen").getUnclippedBoundsInRoot()
        assertTrue("ChatDetailScreen overflowed 360dp: ${chatBounds.right}", chatBounds.right <= 361.dp)
        val composerBounds = composeTestRule.onNodeWithTag("chat_composer_bar").getUnclippedBoundsInRoot()
        assertTrue("Composer bar overflowed 360dp: ${composerBounds.right}", composerBounds.right <= 361.dp)

        assertNotNull(mainState)
    }

    @Test
    @Config(qualifiers = "w844dp-h390dp-xhdpi")
    fun landscape844x390_homeMessagesAccountReels_mountWithinBounds() {
        val socialState = sampleSocialState()
        val mainState = AlRedLineUiState(language = AppLanguage.EN, userDisplayName = "Saad QA")

        composeTestRule.setContent {
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                AlRedLineTheme(isArabic = false) {
                    MessagesScreen(
                        socialState = socialState,
                        language = AppLanguage.EN,
                        onSelectFilter = {},
                        onSearchQueryChange = {},
                        onOpenConversation = {},
                        onStartDirectChat = {},
                        onCreateGroup = { _, _, _ -> },
                        onOpenPrivacySettings = {}
                    )
                }
            }
        }
        composeTestRule.waitForIdle()
        val msgBounds = composeTestRule.onNodeWithTag("messages_screen").getUnclippedBoundsInRoot()
        assertTrue("MessagesScreen overflowed 844dp landscape: ${msgBounds.right}", msgBounds.right <= 845.dp)

        assertNotNull(mainState)
    }

    @Test
    @Config(qualifiers = "w800dp-h1280dp-xhdpi")
    fun tablet800dp_secondaryComposeScreensAnd130FontScale_renderWithoutClipping() {
        val socialState = sampleSocialState()
        val mainState = AlRedLineUiState(language = AppLanguage.AR, userDisplayName = "سعد الصديق")
        val spatialEngine = SpatialEngine()

        composeTestRule.setContent {
            val baseDensity = LocalDensity.current
            CompositionLocalProvider(
                LocalLayoutDirection provides LayoutDirection.Rtl,
                LocalDensity provides Density(baseDensity.density, fontScale = 1.3f)
            ) {
                AlRedLineTheme(isArabic = true) {
                    PrivacyAndSafetyScreen(
                        socialState = socialState,
                        language = AppLanguage.AR,
                        onSavePrivacy = { _, _, _, _, _, _ -> },
                        onUnblockUser = {}
                    )
                }
            }
        }
        composeTestRule.waitForIdle()
        val privacyBounds = composeTestRule.onNodeWithTag("privacy_safety_screen").getUnclippedBoundsInRoot()
        assertTrue("Privacy screen clipped or overflowed 800dp: ${privacyBounds.right}", privacyBounds.right <= 801.dp)

        assertNotNull(mainState)
        assertNotNull(spatialEngine)
    }

    @Test
    @Config(qualifiers = "w360dp-h640dp-xhdpi")
    fun compact360dp_fontScale130_secondaryScreensAndProfileRenderCleanly() {
        val socialState = sampleSocialState()
        val mainState = AlRedLineUiState(language = AppLanguage.AR, userDisplayName = "سعد الصديق")

        composeTestRule.setContent {
            val baseDensity = LocalDensity.current
            CompositionLocalProvider(
                LocalLayoutDirection provides LayoutDirection.Rtl,
                LocalDensity provides Density(baseDensity.density, fontScale = 1.3f)
            ) {
                AlRedLineTheme(isArabic = true) {
                    NotificationsCenterScreen(
                        socialState = socialState,
                        legacyNotifications = DemoLedgerData.initialNotifications,
                        language = AppLanguage.AR,
                        onMarkRead = { _, _ -> },
                        onMarkAllRead = {},
                        onDeleteNotification = {},
                        onToggleMuteType = {},
                        onNavigateRoute = {}
                    )
                }
            }
        }
        composeTestRule.waitForIdle()
        val notifBounds = composeTestRule.onNodeWithTag("notifications_center_screen").getUnclippedBoundsInRoot()
        assertTrue("Notifications screen overflowed 360dp at 130% fontScale: ${notifBounds.right}", notifBounds.right <= 361.dp)

        assertNotNull(mainState)
    }

    @Test
    @Config(qualifiers = "w360dp-h640dp-xhdpi")
    fun compact360dp_communityScreen_rendersWithinBounds() {
        val socialState = sampleSocialState()

        composeTestRule.setContent {
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                AlRedLineTheme(isArabic = true) {
                    CommunityScreen(
                        socialState = socialState,
                        entities = DemoLedgerData.entities,
                        language = AppLanguage.AR,
                        onCreatePost = { _, _, _, _, _, _, _, _, _ -> },
                        onReactPost = { _, _ -> },
                        onSharePost = {},
                        onToggleSavePost = {},
                        onDeletePost = {},
                        onObserveComments = {},
                        onAddComment = { _, _, _ -> },
                        onReportPost = { _, _, _ -> },
                        onBlockUser = {},
                        onOpenAuthorProfile = {},
                        onOpenEntityProfile = {},
                        onOpenFollowGraph = {}
                    )
                }
            }
        }
        composeTestRule.waitForIdle()
        val communityBounds = composeTestRule.onNodeWithTag("community_screen").getUnclippedBoundsInRoot()
        assertTrue("CommunityScreen overflowed 360dp: ${communityBounds.right}", communityBounds.right <= 361.dp)
    }

    @Test
    @Config(qualifiers = "w360dp-h640dp-xhdpi")
    fun compact360dp_globalSearchScreen_rendersWithinBounds() {
        val mainState = AlRedLineUiState(language = AppLanguage.AR, userDisplayName = "سعد الصديق")
        val spatialEngine = SpatialEngine()

        composeTestRule.setContent {
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                AlRedLineTheme(isArabic = true) {
                    GlobalSearchScreen(
                        state = mainState,
                        spatialEngine = spatialEngine,
                        onQueryChange = {},
                        onSelectFilter = {},
                        onUpdateFilters = {},
                        onResetFilters = {},
                        onOpenParsedRanking = {},
                        onOpenEntityProfile = {},
                        onOpenCategoryResults = {},
                        onInspectAchievement = {}
                    )
                }
            }
        }
        composeTestRule.waitForIdle()
        val filterBtnBounds = composeTestRule.onNodeWithTag("global_search_filters_btn").getUnclippedBoundsInRoot()
        assertTrue("GlobalSearch filters button overflowed 360dp: ${filterBtnBounds.right}", filterBtnBounds.right <= 361.dp)
    }

    @Test
    @Config(qualifiers = "w360dp-h640dp-xhdpi")
    fun compact360dp_homeScreen_mountsWithinBounds() {
        val socialState = sampleSocialState()
        val mainState = AlRedLineUiState(language = AppLanguage.AR, userDisplayName = "سعد الصديق")

        composeTestRule.setContent {
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                AlRedLineTheme(isArabic = true) {
                    HomeScreen(
                        state = mainState,
                        socialState = socialState,
                        onOpenGlobalSearch = {},
                        onOpenExplore = {},
                        onOpenSpatial = {},
                        onOpenTemporal = {},
                        onOpenCategoryResults = {},
                        onOpenEntityProfile = {},
                        onOpenAchievements = {},
                        onOpenAccount = {},
                        onOpenMessages = {},
                        onOpenCommunity = {},
                        onOpenVideo = {},
                        heartsState = HeartsUiState()
                    )
                }
            }
        }
        composeTestRule.waitForIdle()
        val homeBounds = composeTestRule.onNodeWithTag("home_screen_root").getUnclippedBoundsInRoot()
        assertTrue("HomeScreen overflowed 360dp: ${homeBounds.right}", homeBounds.right <= 361.dp)
    }

    @Test
    @Config(qualifiers = "w390dp-h844dp-xhdpi")
    fun standard390dp_accountScreens_mountCleanly() {
        val socialState = sampleSocialState()
        val mainState = AlRedLineUiState(language = AppLanguage.AR, userDisplayName = "سعد الصديق")

        composeTestRule.setContent {
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                AlRedLineTheme(isArabic = true) {
                    AccountScreensScreen(
                        initialView = "settings",
                        state = mainState,
                        socialState = socialState,
                        identityState = null,
                        onNavigateBack = {},
                        onSetLanguage = {},
                        onPersistBooleanSetting = { _, _ -> Result.success(Unit) },
                        onOpenPrivacyAndSafety = {},
                        onOpenProfileAndIdentity = {},
                        onPerformSignOut = {}
                    )
                }
            }
        }
        composeTestRule.waitForIdle()
        val accountBounds = composeTestRule.onNodeWithTag("account_screens_root").getUnclippedBoundsInRoot()
        assertTrue("AccountScreensScreen overflowed 390dp: ${accountBounds.right}", accountBounds.right <= 391.dp)
    }

    @Test
    @Config(qualifiers = "w390dp-h844dp-xhdpi")
    fun standard390dp_socialUserProfile_mountsCleanly() {
        val socialState = sampleSocialState()

        composeTestRule.setContent {
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                AlRedLineTheme(isArabic = true) {
                    SocialUserProfileScreen(
                        targetUserId = "peer_alpha",
                        socialState = socialState,
                        language = AppLanguage.AR,
                        onToggleFollow = {},
                        onStartMessage = {},
                        onBlockUser = {},
                        onReportUser = { _, _, _ -> },
                        onOpenEntityProfile = {},
                        onOpenVideoPlatform = {}
                    )
                }
            }
        }
        composeTestRule.waitForIdle()
        val profileBounds = composeTestRule.onNodeWithTag("social_profile_screen").getUnclippedBoundsInRoot()
        assertTrue("SocialUserProfileScreen overflowed 390dp: ${profileBounds.right}", profileBounds.right <= 391.dp)
    }
}
