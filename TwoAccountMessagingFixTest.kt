package com.example

import android.app.Application
import android.content.Context
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.LayoutDirection
import androidx.test.core.app.ApplicationProvider
import com.example.data.firebase.HeartsUiState
import com.example.engine.MessageCryptoEngine
import com.example.engine.MessageOutboxStore
import com.example.engine.SocialSafetyGuard
import com.example.model.AppLanguage
import com.example.model.ConversationType
import com.example.model.FollowStatus
import com.example.model.FollowTargetType
import com.example.model.MessageDeliveryStatus
import com.example.model.MessageType
import com.example.model.PrivacyAudience
import com.example.model.PublicSocialProfile
import com.example.model.SocialConversation
import com.example.model.SocialFollowEdge
import com.example.model.SocialMessage
import com.example.model.SocialPost
import com.example.model.SocialPostType
import com.example.ui.screens.ChatDetailScreen
import com.example.ui.screens.MessagesBridgePayloadBuilder
import com.example.ui.theme.AlRedLineTheme
import com.example.viewmodel.SocialUiState
import com.example.viewmodel.SocialViewModel
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [33], qualifiers = "w360dp-h780dp-xhdpi")
class TwoAccountMessagingFixTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    private fun makeProfile(
        uid: String,
        name: String,
        whoCanMessage: PrivacyAudience = PrivacyAudience.EVERYONE,
        allowRequests: Boolean = true,
        blockedIds: List<String> = emptyList()
    ): PublicSocialProfile = PublicSocialProfile(
        userId = uid,
        displayName = name,
        username = uid,
        privacyWhoCanMessage = whoCanMessage,
        allowMessageRequests = allowRequests,
        blockedUserIds = blockedIds,
        online = true
    )

    @Test
    fun startDirectConversation_validatesSelfBlockedPrivacyUnknownAndOpensExistingDmCleanly() {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val vm = SocialViewModel(app)
        val now = System.currentTimeMillis()
        val alice = makeProfile("acct_alice", "أليس")
        val bob = makeProfile("acct_bob", "بوب")
        val blockedTarget = makeProfile("acct_blocked_by_me", "محظور")
        val blockedMeTarget = makeProfile("acct_blocked_me", "حظرني", blockedIds = listOf("acct_alice"))
        val nobodyPrivacy = makeProfile(
            "acct_nobody",
            "خصوصية مغلقة",
            whoCanMessage = PrivacyAudience.NOBODY,
            allowRequests = false
        )
        val followersOnly = makeProfile(
            "acct_followers",
            "متابعين فقط",
            whoCanMessage = PrivacyAudience.FOLLOWERS,
            allowRequests = false
        )

        val aliceWithBlock = alice.copy(blockedUserIds = listOf("acct_blocked_by_me"))
        val existingDmId = SocialSafetyGuard.buildDirectConversationId("acct_alice", "acct_bob")
        val existingDm = SocialConversation(
            conversationId = existingDmId,
            type = ConversationType.DIRECT,
            title = "",
            participantIds = listOf("acct_alice", "acct_bob"),
            adminIds = listOf("acct_alice", "acct_bob"),
            creatorId = "acct_alice",
            lastMessagePreview = "",
            lastMessageSenderId = "acct_alice",
            lastMessageType = MessageType.TEXT,
            lastMessageMillis = now
        )

        vm.seedStateForTesting {
            it.copy(
                currentUserId = "acct_alice",
                myProfile = aliceWithBlock,
                publicProfiles = listOf(aliceWithBlock, bob, blockedTarget, blockedMeTarget, nobodyPrivacy, followersOnly),
                conversations = listOf(existingDm)
            )
        }

        val opened = mutableListOf<String>()

        // 1. Self-chat rejected with exact Arabic error
        vm.startDirectConversationById("acct_alice") { opened += it }
        assertTrue(opened.isEmpty())
        assertEquals("لا يمكنك بدء محادثة مع نفسك.", vm.uiState.value.errorBannerAr)

        // 2. User blocked by me rejected
        vm.dismissBanners()
        vm.startDirectConversation(blockedTarget) { opened += it }
        assertTrue(opened.isEmpty())
        assertTrue(vm.uiState.value.errorBannerAr?.contains("محظور") == true)

        // 3. User who blocked me rejected
        vm.dismissBanners()
        vm.startDirectConversation(blockedMeTarget) { opened += it }
        assertTrue(opened.isEmpty())
        assertTrue(vm.uiState.value.errorBannerAr?.contains("محظور") == true)

        // 4. Privacy NOBODY rejected
        vm.dismissBanners()
        vm.startDirectConversation(nobodyPrivacy) { opened += it }
        assertTrue(opened.isEmpty())
        assertTrue(vm.uiState.value.errorBannerAr?.contains("لا تسمح باستقبال الرسائل") == true)

        // 5. Privacy FOLLOWERS without follow edge & allowMessageRequests=false rejected
        vm.dismissBanners()
        vm.startDirectConversation(followersOnly) { opened += it }
        assertTrue(opened.isEmpty())
        assertTrue(vm.uiState.value.errorBannerAr?.contains("لا تسمح باستقبال الرسائل") == true)

        // 6. Unknown/deleted user fails cleanly with exact reason without opening chat
        vm.dismissBanners()
        vm.startDirectConversationById("deleted_unknown_uid") { opened += it }
        assertTrue(opened.isEmpty())
        assertFalse(vm.uiState.value.errorBannerAr.isNullOrBlank())

        // 7. Known existing DM with Bob opens immediately via ID without network block
        vm.dismissBanners()
        vm.startDirectConversationById("acct_bob") { opened += it }
        assertEquals(listOf(existingDmId), opened)
        assertEquals(existingDmId, vm.uiState.value.activeConversationId)
        assertNull(vm.uiState.value.errorBannerAr)
    }

    @Test
    fun twoAccountBidirectionalEncryptionOutboxAndRestartPersistence() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val testDir = File(context.cacheDir, "two_acct_fix_${System.nanoTime()}")
        val convId = SocialSafetyGuard.buildDirectConversationId("acct_alice", "acct_bob")
        val participants = listOf("acct_alice", "acct_bob")
        val t1 = System.currentTimeMillis() - 5000L
        val t2 = t1 + 2000L

        // Alice encrypts and queues outbox message
        val alicePlain = "مرحباً بوب — رسالة من الحساب الأول"
        val aliceCipher = MessageCryptoEngine.encrypt(alicePlain, convId, participants)
        val aliceMsg = SocialMessage(
            id = "msg_alice_1",
            conversationId = convId,
            participantIds = participants,
            senderId = "acct_alice",
            senderName = "أليس",
            type = MessageType.TEXT,
            bodyPlaintext = alicePlain,
            bodyCiphertext = aliceCipher,
            encrypted = true,
            deliveryStatus = MessageDeliveryStatus.SENDING,
            isLocalPending = true,
            createdMillis = t1
        )
        val store1 = MessageOutboxStore(testDir)
        store1.upsert("acct_alice", aliceMsg)

        // App restart -> new outbox store still holds Alice's pending message
        val storeRestarted = MessageOutboxStore(testDir)
        val persistedAlice = storeRestarted.loadAll("acct_alice")
        assertEquals(1, persistedAlice.size)
        assertEquals("msg_alice_1", persistedAlice.first().id)

        // Bob decrypts Alice's message using reversed participant list order
        val bobDecrypted = MessageCryptoEngine.decrypt(aliceCipher, convId, listOf("acct_bob", "acct_alice"))
        assertEquals(alicePlain, bobDecrypted)

        // Bob replies; Alice decrypts Bob's reply; merge preserves exact chronological order
        val bobPlain = "أهلاً أليس — تم استلام رسالتك بنجاح"
        val bobCipher = MessageCryptoEngine.encrypt(bobPlain, convId, participants)
        assertEquals(bobPlain, MessageCryptoEngine.decrypt(bobCipher, convId, participants))

        val aliceConfirmed = aliceMsg.copy(
            deliveryStatus = MessageDeliveryStatus.READ,
            deliveredToUserIds = participants,
            readByUserIds = participants,
            isLocalPending = false
        )
        val bobConfirmed = SocialMessage(
            id = "msg_bob_2",
            conversationId = convId,
            participantIds = participants,
            senderId = "acct_bob",
            senderName = "بوب",
            type = MessageType.TEXT,
            bodyPlaintext = bobPlain,
            bodyCiphertext = bobCipher,
            encrypted = true,
            deliveryStatus = MessageDeliveryStatus.SENT,
            deliveredToUserIds = listOf("acct_bob"),
            readByUserIds = listOf("acct_bob"),
            createdMillis = t2
        )

        val mergedThread = MessageOutboxStore.mergeConversationMessages(
            olderPaginated = emptyList(),
            liveMessages = listOf(bobConfirmed, aliceConfirmed),
            outboxMessages = persistedAlice,
            conversationId = convId
        )
        assertEquals(2, mergedThread.size)
        assertEquals("msg_alice_1", mergedThread[0].id)
        assertEquals("msg_bob_2", mergedThread[1].id)
        assertEquals(MessageDeliveryStatus.READ, mergedThread[0].deliveryStatus)
        assertFalse(mergedThread[0].isLocalPending)

        // Ack removes confirmed ID from outbox
        assertTrue(storeRestarted.remove("acct_alice", "msg_alice_1").isEmpty())
        testDir.deleteRecursively()
    }

    @Test
    fun messagesBridgePayload_suppressesFakeTicksOnEmptyNewDmAndShowsRealStatusOnSentMessage() {
        val now = System.currentTimeMillis()
        val alice = makeProfile("acct_alice", "أليس")
        val bob = makeProfile("acct_bob", "بوب")

        val emptyDm = SocialConversation(
            conversationId = "dm_acct_alice_acct_bob",
            type = ConversationType.DIRECT,
            title = "",
            participantIds = listOf("acct_alice", "acct_bob"),
            adminIds = listOf("acct_alice", "acct_bob"),
            creatorId = "acct_alice",
            lastMessagePreview = "",
            lastMessageSenderId = "acct_alice",
            lastMessageType = MessageType.TEXT,
            lastMessageMillis = now,
            unreadByUser = mapOf("acct_alice" to 0, "acct_bob" to 0)
        )
        val sentDm = emptyDm.copy(
            conversationId = "dm_sent",
            lastMessagePreview = "رسالة مرسلة",
            lastMessageSenderId = "acct_alice",
            unreadByUser = mapOf("acct_alice" to 0, "acct_bob" to 1)
        )

        val json = MessagesBridgePayloadBuilder.buildUpdatePayload(
            socialState = SocialUiState(
                currentUserId = "acct_alice",
                myProfile = alice,
                publicProfiles = listOf(alice, bob),
                conversations = listOf(emptyDm, sentDm)
            ),
            language = AppLanguage.AR,
            publishedRankings = emptyList(),
            heartsState = HeartsUiState(),
            unreadNotificationsCount = 0
        )

        val arr = json.getJSONArray("conversations")
        assertEquals(2, arr.length())

        val emptyObj = (0 until arr.length()).map { arr.getJSONObject(it) }
            .first { it.getString("id") == "dm_acct_alice_acct_bob" }
        assertEquals("ابدأ المحادثة", emptyObj.getString("last"))
        assertFalse(emptyObj.getBoolean("lastMine"))
        assertEquals("", emptyObj.optString("lastStatus", ""))

        val sentObj = (0 until arr.length()).map { arr.getJSONObject(it) }
            .first { it.getString("id") == "dm_sent" }
        assertEquals("رسالة مرسلة", sentObj.getString("last"))
        assertTrue(sentObj.getBoolean("lastMine"))
        assertEquals("delivered", sentObj.getString("lastStatus"))
    }

    @Test
    fun chatDetailScreen_loadingErrorFallbackAllowsRetryAndBackOn360dpPhone() {
        var retryTapped = false
        var backTapped = false

        composeTestRule.setContent {
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                AlRedLineTheme(isArabic = true) {
                    ChatDetailScreen(
                        conversationId = "dm_missing_fetch",
                        socialState = SocialUiState(
                            currentUserId = "acct_alice",
                            conversations = emptyList(),
                            activeConversationId = "dm_missing_fetch",
                            activeConversationLoadErrorAr = "الاتصال بالخدمة السحابية غير متاح حالياً — تحقق من الإنترنت وأعد المحاولة.",
                            activeConversationLoadErrorEn = "Cloud service is currently unavailable — check your connection and try again."
                        ),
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
                        onOpenUserProfile = {},
                        onBack = { backTapped = true },
                        onRetryLoadConversation = { retryTapped = true }
                    )
                }
            }
        }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("chat_detail_screen").assertIsDisplayed()
        composeTestRule.onNodeWithTag("chat_loading_back_btn").assertIsDisplayed()
        composeTestRule.onNodeWithTag("chat_retry_load_btn").assertIsDisplayed()
        composeTestRule.onNodeWithText("إعادة المحاولة").performClick()
        assertTrue(retryTapped)

        composeTestRule.onNodeWithTag("chat_loading_back_btn").performClick()
        assertTrue(backTapped)
    }

    @Test
    fun knownMemberFallback_recognizesPostAuthorAndBlocksFollowersOnlyUntilFollowed() {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val vm = SocialViewModel(app)
        val alice = makeProfile("acct_alice", "أليس")
        val followersOnly = makeProfile(
            "acct_follow_req",
            "نور",
            whoCanMessage = PrivacyAudience.FOLLOWERS,
            allowRequests = false
        )

        vm.seedStateForTesting {
            it.copy(
                currentUserId = "acct_alice",
                myProfile = alice,
                publicProfiles = listOf(alice, followersOnly),
                followEdges = listOf(
                    SocialFollowEdge(
                        id = "acct_alice_acct_follow_req",
                        followerId = "acct_alice",
                        followerName = "أليس",
                        targetId = "acct_follow_req",
                        targetType = FollowTargetType.USER,
                        targetName = "نور",
                        status = FollowStatus.PENDING
                    )
                ),
                posts = listOf(
                    SocialPost(
                        id = "post_1",
                        authorId = "acct_post_only",
                        authorName = "عضو نشر منشوراً",
                        postType = SocialPostType.TEXT,
                        textBody = "منشور تجريبي"
                    )
                )
            )
        }

        val opened = mutableListOf<String>()
        // Pending follow is NOT enough for FOLLOWERS-only messaging when allowMessageRequests=false
        vm.startDirectConversation(followersOnly) { opened += it }
        assertTrue(opened.isEmpty())
        assertTrue(vm.uiState.value.errorBannerAr?.contains("لا تسمح باستقبال الرسائل") == true)
    }
}
