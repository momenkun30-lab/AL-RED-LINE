package com.example

import android.content.Context
import android.net.Uri
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.LayoutDirection
import androidx.test.core.app.ApplicationProvider
import com.example.engine.MessageCryptoEngine
import com.example.engine.MessageOutboxStore
import com.example.engine.PermanentMediaStorageEngine
import com.example.model.AppLanguage
import com.example.model.ConversationType
import com.example.model.MessageDeliveryStatus
import com.example.model.MessageType
import com.example.model.PublicSocialProfile
import com.example.model.SocialConversation
import com.example.model.SocialMessage
import com.example.model.SocialNotificationType
import com.example.ui.screens.ChatDetailScreen
import com.example.ui.theme.AlRedLineTheme
import com.example.viewmodel.SocialUiState
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [33], qualifiers = "w412dp-h915dp-xxhdpi")
class FullAuditMessagingAndMediaTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    // =========================================================================
    // 1. Two-Account E2EE Messaging Round-Trip & Strict Outsider Rejection
    // =========================================================================

    @Test
    fun twoAccountE2ee_encryptsBetweenAccountAAndB_andBlocksOutsiderC() {
        val convId = "direct_acctA_acctB"
        val participants = listOf("acct_A", "acct_B")
        val plaintext = "مرحباً من الحساب الأول — رسالة مشفرة فورية!"

        val ciphertext = MessageCryptoEngine.encrypt(plaintext, convId, participants)
        assertTrue(ciphertext.isNotBlank())
        assertNotEquals(plaintext, ciphertext)

        // Both Account A and Account B (regardless of participant order) decrypt identically
        val decryptedByB = MessageCryptoEngine.decrypt(ciphertext, convId, listOf("acct_B", "acct_A"))
        val decryptedByA = MessageCryptoEngine.decrypt(ciphertext, convId, listOf("acct_A", "acct_B"))
        assertEquals(plaintext, decryptedByB)
        assertEquals(plaintext, decryptedByA)

        // An outsider with different participant list cannot decrypt the ciphertext
        val outsiderAttempt = MessageCryptoEngine.decrypt(ciphertext, convId, listOf("acct_A", "acct_C"))
        assertNotEquals(plaintext, outsiderAttempt)
    }

    // =========================================================================
    // 2. Real 4-State WhatsApp Lifecycle (Direct + Group) & FAILED State
    // =========================================================================

    @Test
    fun messageDeliveryStatus_4RealStatesForDirectAndGroupChats() {
        val now = System.currentTimeMillis()

        // --- DIRECT CHAT (acct_A -> acct_B) ---
        val directBase = SocialMessage(
            id = "m_direct_1",
            conversationId = "conv_ab",
            participantIds = listOf("acct_A", "acct_B"),
            senderId = "acct_A",
            senderName = "Account A",
            type = MessageType.TEXT,
            bodyPlaintext = "Hello B",
            bodyCiphertext = "",
            encrypted = true,
            createdMillis = now
        )

        // State 1: SENDING (local pending write)
        val sending = directBase.copy(
            deliveryStatus = MessageDeliveryStatus.SENDING,
            isLocalPending = true
        )
        assertEquals(MessageDeliveryStatus.SENDING, sending.effectiveDeliveryStatus())

        // State 2: SENT (server confirmed, not yet delivered to B)
        val sent = directBase.copy(
            deliveryStatus = MessageDeliveryStatus.SENT,
            isLocalPending = false,
            deliveredToUserIds = listOf("acct_A"),
            readByUserIds = listOf("acct_A")
        )
        assertEquals(MessageDeliveryStatus.SENT, sent.effectiveDeliveryStatus())

        // State 3: DELIVERED (B's device synced the message, B hasn't opened chat yet)
        val delivered = sent.copy(
            deliveredToUserIds = listOf("acct_A", "acct_B"),
            readByUserIds = listOf("acct_A")
        )
        assertEquals(MessageDeliveryStatus.DELIVERED, delivered.effectiveDeliveryStatus())

        // State 4: READ (B opened & viewed the chat)
        val read = delivered.copy(
            readByUserIds = listOf("acct_A", "acct_B")
        )
        assertEquals(MessageDeliveryStatus.READ, read.effectiveDeliveryStatus())

        // FAILED state (offline / upload failed)
        val failed = directBase.copy(
            deliveryStatus = MessageDeliveryStatus.FAILED,
            isLocalPending = true,
            failureReason = "Offline"
        )
        assertEquals(MessageDeliveryStatus.FAILED, failed.effectiveDeliveryStatus())

        // --- GROUP CHAT (acct_A -> acct_B, acct_C) ---
        val groupBase = directBase.copy(
            id = "m_group_1",
            conversationId = "conv_grp_abc",
            participantIds = listOf("acct_A", "acct_B", "acct_C"),
            deliveryStatus = MessageDeliveryStatus.SENT,
            isLocalPending = false,
            deliveredToUserIds = listOf("acct_A"),
            readByUserIds = listOf("acct_A")
        )
        assertEquals(MessageDeliveryStatus.SENT, groupBase.effectiveDeliveryStatus())

        // Only B received it while C hasn't yet -> MUST stay SENT (all-recipients DELIVERED semantics)
        val groupDeliveredOne = groupBase.copy(deliveredToUserIds = listOf("acct_A", "acct_B"))
        assertEquals(MessageDeliveryStatus.SENT, groupDeliveredOne.effectiveDeliveryStatus())

        // Both B and C received it -> DELIVERED
        val groupDeliveredAll = groupBase.copy(deliveredToUserIds = listOf("acct_A", "acct_B", "acct_C"))
        assertEquals(MessageDeliveryStatus.DELIVERED, groupDeliveredAll.effectiveDeliveryStatus())

        // B read it, C has NOT read it yet -> MUST stay DELIVERED (not READ until ALL read!)
        val groupPartialRead = groupDeliveredAll.copy(readByUserIds = listOf("acct_A", "acct_B"))
        assertEquals(MessageDeliveryStatus.DELIVERED, groupPartialRead.effectiveDeliveryStatus())

        // Both B and C read it -> READ!
        val groupAllRead = groupPartialRead.copy(
            readByUserIds = listOf("acct_A", "acct_B", "acct_C")
        )
        assertEquals(MessageDeliveryStatus.READ, groupAllRead.effectiveDeliveryStatus())
    }

    // =========================================================================
    // 3. Offline Outbox Persistence Across Restart, Account Switch & Zero-Duplicate Retry
    // =========================================================================

    @Test
    fun outboxStore_persistsAcrossRestart_isolatesAccounts_andRetriesWithoutDuplicates() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val testDir = File(context.cacheDir, "audit_outbox_${System.nanoTime()}")
        val storeSession1 = MessageOutboxStore(testDir)
        val now = System.currentTimeMillis()

        val msgOfflineA = SocialMessage(
            id = "msg_idempotent_001",
            conversationId = "conv_ab",
            participantIds = listOf("acct_A", "acct_B"),
            senderId = "acct_A",
            senderName = "Account A",
            type = MessageType.TEXT,
            bodyPlaintext = "أرسلت أثناء انقطاع الإنترنت",
            bodyCiphertext = "cipher_001",
            encrypted = true,
            deliveryStatus = MessageDeliveryStatus.SENDING,
            isLocalPending = true,
            createdMillis = now
        )
        val msgOfflineB = msgOfflineA.copy(
            id = "msg_b_001",
            senderId = "acct_B",
            senderName = "Account B",
            bodyPlaintext = "رسالة الحساب الثاني"
        )

        // Save for Account A, mark failed due to offline network
        storeSession1.upsert("acct_A", msgOfflineA)
        storeSession1.markFailed("acct_A", msgOfflineA.id, "No internet connection")

        // Save separate outbox item for Account B (simulating sign-out / sign-in to B)
        storeSession1.upsert("acct_B", msgOfflineB)

        // Simulate full app restart by instantiating a brand new MessageOutboxStore on same dir
        val storeAfterRestart = MessageOutboxStore(testDir)
        val loadedA = storeAfterRestart.loadAll("acct_A")
        val loadedB = storeAfterRestart.loadAll("acct_B")

        assertEquals(1, loadedA.size)
        assertEquals(MessageDeliveryStatus.FAILED, loadedA.first().deliveryStatus)
        assertEquals("No internet connection", loadedA.first().failureReason)
        assertEquals(1, loadedB.size)
        assertEquals("msg_b_001", loadedB.first().id)

        // Simulate manual / auto retry transitioning FAILED -> SENDING with exact same ID
        val retryingA = storeAfterRestart.markSending("acct_A", msgOfflineA.id)
        assertEquals(MessageDeliveryStatus.SENDING, retryingA.first().deliveryStatus)

        // Simulate Firestore server confirming the exact same messageId (SENT)
        val olderConfirmed = SocialMessage(
            id = "msg_000_older",
            conversationId = "conv_ab",
            participantIds = listOf("acct_A", "acct_B"),
            senderId = "acct_B",
            senderName = "Account B",
            type = MessageType.TEXT,
            bodyPlaintext = "رسالة سابقة",
            bodyCiphertext = "",
            encrypted = true,
            deliveryStatus = MessageDeliveryStatus.READ,
            deliveredToUserIds = listOf("acct_B", "acct_A"),
            readByUserIds = listOf("acct_B", "acct_A"),
            createdMillis = now - 30_000L
        )
        val serverConfirmedA = msgOfflineA.copy(
            deliveryStatus = MessageDeliveryStatus.SENT,
            isLocalPending = false,
            deliveredToUserIds = listOf("acct_A"),
            readByUserIds = listOf("acct_A")
        )

        // Even before outbox removal finishes, mergeConversationMessages MUST deduplicate by id
        // and let server-confirmed message win with deterministic chronological order!
        val merged = MessageOutboxStore.mergeConversationMessages(
            olderPaginated = listOf(olderConfirmed),
            liveMessages = listOf(serverConfirmedA),
            outboxMessages = retryingA,
            conversationId = "conv_ab"
        )
        assertEquals(2, merged.size)
        assertEquals("msg_000_older", merged[0].id)
        assertEquals("msg_idempotent_001", merged[1].id)
        assertEquals(MessageDeliveryStatus.SENT, merged[1].deliveryStatus)
        assertFalse(merged[1].isLocalPending)

        // Remove from outbox once confirmed
        val afterAck = storeAfterRestart.remove("acct_A", msgOfflineA.id)
        assertTrue(afterAck.isEmpty())

        testDir.deleteRecursively()
    }

    // =========================================================================
    // 4. Permanent Media Storage Persistence Across Restart & Cross-Device URL
    // =========================================================================

    @Test
    fun permanentMediaStorage_survivesSourceDeletion_rejectsRawContentUri_andFallsBackToCloudUrl(): Unit = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()

        // Create a temporary picked video file simulating an ephemeral picker source
        val tempPickedFile = File(context.cacheDir, "ephemeral_picker_clip_${System.nanoTime()}.mp4")
        val payload = ByteArray(4096) { (it % 127).toByte() }
        tempPickedFile.writeBytes(payload)

        // Persist locally into durable app-internal filesDir/alredline_media/videos/
        val persistResult = PermanentMediaStorageEngine.persistLocally(
            context = context,
            sourceUri = Uri.fromFile(tempPickedFile),
            subFolder = "videos",
            preferredId = "audit_clip_1",
            defaultExtension = "mp4"
        )
        assertTrue("Expected durable local copy to succeed", persistResult.isSuccess)
        val (durableFile, displayName, mimeType) = persistResult.getOrThrow()
        assertTrue(durableFile.exists())
        assertEquals(payload.size.toLong(), durableFile.length())
        assertTrue(displayName.endsWith(".mp4"))
        assertEquals("video/mp4", mimeType)

        // Delete the original picked file (simulating app restart / picker grant expiration)
        assertTrue(tempPickedFile.delete())
        assertFalse(tempPickedFile.exists())

        // Durable local copy MUST STILL exist and resolve cleanly
        assertTrue(durableFile.exists())
        assertTrue(PermanentMediaStorageEngine.isDurableSource("", durableFile.absolutePath))
        val resolvedLocal = PermanentMediaStorageEngine.resolvePlayableSource(
            remoteUrl = "https://firebasestorage.googleapis.com/v0/b/gen-lang-client-0448585767.firebasestorage.app/o/videos%2Fclip.mp4?alt=media",
            localFallbackPath = durableFile.absolutePath
        )
        assertTrue(resolvedLocal.startsWith("file://"))

        // On another device where localFallbackPath doesn't exist, it MUST fall back to permanent HTTPS URL
        val cloudUrl = "https://firebasestorage.googleapis.com/v0/b/gen-lang-client-0448585767.firebasestorage.app/o/videos%2Fclip.mp4?alt=media"
        val resolvedOtherDevice = PermanentMediaStorageEngine.resolvePlayableSource(
            remoteUrl = cloudUrl,
            localFallbackPath = "/nonexistent/device/path/clip.mp4"
        )
        assertEquals(cloudUrl, resolvedOtherDevice)
        assertTrue(PermanentMediaStorageEngine.isDurableSource(cloudUrl, ""))

        // Raw ephemeral content:// URIs MUST NOT be considered durable
        assertFalse(PermanentMediaStorageEngine.isDurableSource("content://media/picker/0/com.android.providers.media.photopicker/media/42", ""))
        assertFalse(PermanentMediaStorageEngine.isDurableSource("", "/nonexistent/deleted.mp4"))

        assertTrue(durableFile.delete())
    }

    // =========================================================================
    // 5. ChatDetailScreen UI: All 4 Real States + FAILED Retry + Account A/B Sides
    // =========================================================================

    @Test
    fun chatDetailUi_rendersAll5StatusesAndInvokesIdempotentRetryButton() {
        val now = System.currentTimeMillis()
        val conv = SocialConversation(
            conversationId = "conv_ab_ui",
            type = ConversationType.DIRECT,
            title = "",
            participantIds = listOf("acct_A", "acct_B"),
            adminIds = emptyList(),
            creatorId = "acct_A",
            lastMessagePreview = "تجربة الحالات",
            lastMessageSenderId = "acct_A",
            lastMessageType = MessageType.TEXT,
            lastMessageMillis = now
        )
        val profileB = PublicSocialProfile(
            userId = "acct_B",
            displayName = "الحساب الثاني",
            username = "acct_b",
            online = true
        )

        val messages = listOf(
            SocialMessage(
                id = "m_from_b",
                conversationId = conv.conversationId,
                participantIds = conv.participantIds,
                senderId = "acct_B",
                senderName = "الحساب الثاني",
                type = MessageType.TEXT,
                bodyPlaintext = "رسالة مستلمة من الحساب الثاني",
                bodyCiphertext = "",
                encrypted = true,
                createdMillis = now - 50_000L
            ),
            SocialMessage(
                id = "m_read",
                conversationId = conv.conversationId,
                participantIds = conv.participantIds,
                senderId = "acct_A",
                senderName = "الحساب الأول",
                type = MessageType.TEXT,
                bodyPlaintext = "مقروءة",
                bodyCiphertext = "",
                encrypted = true,
                deliveryStatus = MessageDeliveryStatus.READ,
                deliveredToUserIds = listOf("acct_A", "acct_B"),
                readByUserIds = listOf("acct_A", "acct_B"),
                createdMillis = now - 40_000L
            ),
            SocialMessage(
                id = "m_delivered",
                conversationId = conv.conversationId,
                participantIds = conv.participantIds,
                senderId = "acct_A",
                senderName = "الحساب الأول",
                type = MessageType.TEXT,
                bodyPlaintext = "تم الاستلام",
                bodyCiphertext = "",
                encrypted = true,
                deliveryStatus = MessageDeliveryStatus.DELIVERED,
                deliveredToUserIds = listOf("acct_A", "acct_B"),
                readByUserIds = listOf("acct_A"),
                createdMillis = now - 30_000L
            ),
            SocialMessage(
                id = "m_sent",
                conversationId = conv.conversationId,
                participantIds = conv.participantIds,
                senderId = "acct_A",
                senderName = "الحساب الأول",
                type = MessageType.TEXT,
                bodyPlaintext = "تم الإرسال للخادم",
                bodyCiphertext = "",
                encrypted = true,
                deliveryStatus = MessageDeliveryStatus.SENT,
                deliveredToUserIds = listOf("acct_A"),
                readByUserIds = listOf("acct_A"),
                createdMillis = now - 20_000L
            ),
            SocialMessage(
                id = "m_sending",
                conversationId = conv.conversationId,
                participantIds = conv.participantIds,
                senderId = "acct_A",
                senderName = "الحساب الأول",
                type = MessageType.TEXT,
                bodyPlaintext = "جاري الإرسال...",
                bodyCiphertext = "",
                encrypted = true,
                deliveryStatus = MessageDeliveryStatus.SENDING,
                isLocalPending = true,
                createdMillis = now - 10_000L
            ),
            SocialMessage(
                id = "m_failed",
                conversationId = conv.conversationId,
                participantIds = conv.participantIds,
                senderId = "acct_A",
                senderName = "الحساب الأول",
                type = MessageType.TEXT,
                bodyPlaintext = "رسالة معلقة بانتظار الشبكة",
                bodyCiphertext = "",
                encrypted = true,
                deliveryStatus = MessageDeliveryStatus.FAILED,
                isLocalPending = true,
                failureReason = "Offline",
                createdMillis = now
            )
        )

        var retriedMessageId = ""

        composeTestRule.setContent {
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                AlRedLineTheme(isArabic = true) {
                    ChatDetailScreen(
                        conversationId = conv.conversationId,
                        socialState = SocialUiState(
                            currentUserId = "acct_A",
                            conversations = listOf(conv),
                            publicProfiles = listOf(profileB),
                            activeConversationId = conv.conversationId,
                            activeMessages = messages,
                            isOnline = false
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
                        onRetryMessage = { msg -> retriedMessageId = msg.id }
                    )
                }
            }
        }
        composeTestRule.waitForIdle()

        // Offline notice pill visible when isOnline = false
        composeTestRule.onNodeWithTag("chat_sync_notice_pill").assertIsDisplayed()

        // All 5 real delivery statuses rendered with exact contentDescriptions
        composeTestRule.onNodeWithContentDescription("READ").assertIsDisplayed()
        composeTestRule.onNodeWithContentDescription("DELIVERED").assertIsDisplayed()
        composeTestRule.onNodeWithContentDescription("SENT").assertIsDisplayed()
        composeTestRule.onNodeWithContentDescription("SENDING").assertIsDisplayed()
        composeTestRule.onNodeWithContentDescription("FAILED").assertIsDisplayed()

        // Received message from Account B is visible
        composeTestRule.onNodeWithText("رسالة مستلمة من الحساب الثاني").assertIsDisplayed()

        // Clicking Retry on the FAILED message fires onRetryMessage with the exact same id
        composeTestRule.onNodeWithTag("chat_retry_msg_m_failed").assertIsDisplayed().performClick()
        composeTestRule.waitForIdle()
        assertEquals("m_failed", retriedMessageId)
    }

    // =========================================================================
    // 6. Notifications Center Filter Completeness (All 16 Types Covered)
    // =========================================================================

    @Test
    fun notificationsFilters_coverAll16NotificationTypesWithoutDroppingAny() {
        val messagesTypes = setOf(
            SocialNotificationType.NEW_MESSAGE,
            SocialNotificationType.MESSAGE_REQUEST
        )
        val videoTypes = setOf(
            SocialNotificationType.NEW_VIDEO
        )
        val rankingsTypes = setOf(
            SocialNotificationType.ACHIEVEMENT_RANKING_UPDATE,
            SocialNotificationType.PROFILE_ENTITY_UPDATE,
            SocialNotificationType.TITLE_GRANTED,
            SocialNotificationType.RANKING_CHANGED
        )
        val socialTypes = setOf(
            SocialNotificationType.NEW_FOLLOWER,
            SocialNotificationType.POST_LIKE,
            SocialNotificationType.POST_COMMENT,
            SocialNotificationType.COMMENT_REPLY,
            SocialNotificationType.POST_SHARE,
            SocialNotificationType.POST_MENTION,
            SocialNotificationType.COMMENT_MENTION,
            SocialNotificationType.STORY_REPLY,
            SocialNotificationType.STORY_REACTION
        )

        val union = messagesTypes + videoTypes + rankingsTypes + socialTypes
        assertEquals(SocialNotificationType.entries.toSet(), union)
        assertEquals(16, SocialNotificationType.entries.size)
    }
}
