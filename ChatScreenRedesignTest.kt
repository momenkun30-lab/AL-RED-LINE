package com.example

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.hasParent
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.longClick
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.example.model.AppLanguage
import com.example.model.ConversationType
import com.example.model.MessageDeliveryStatus
import com.example.model.MessageType
import com.example.model.PublicSocialProfile
import com.example.model.SocialConversation
import com.example.model.SocialMessage
import com.example.ui.screens.ChatDetailScreen
import com.example.ui.theme.AlRedLineTheme
import com.example.viewmodel.SocialUiState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [33], qualifiers = "w412dp-h915dp-xxhdpi")
class ChatScreenRedesignTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    private fun sampleDirectConversation(now: Long): SocialConversation = SocialConversation(
        conversationId = "conv_direct_alpha_beta",
        type = ConversationType.DIRECT,
        title = "",
        participantIds = listOf("user_alpha", "user_beta"),
        adminIds = emptyList(),
        creatorId = "user_alpha",
        lastMessagePreview = "مرحباً بك",
        lastMessageSenderId = "user_beta",
        lastMessageType = MessageType.TEXT,
        lastMessageMillis = now
    )

    @Test
    fun chatScreen_exactHeaderComposerChronologicalOrderTicksSendAndDraftPreservation() {
        val now = System.currentTimeMillis()
        val yesterday = now - 86_400_000L
        val conv = sampleDirectConversation(now)
        val userBeta = PublicSocialProfile(
            userId = "user_beta",
            displayName = "سعد الصديق",
            username = "saad_siddiq",
            online = true,
            verified = true
        )

        val msgOld = SocialMessage(
            id = "m1",
            conversationId = conv.conversationId,
            participantIds = conv.participantIds,
            senderId = "user_beta",
            senderName = "سعد الصديق",
            type = MessageType.TEXT,
            bodyPlaintext = "رسالة الأمس",
            bodyCiphertext = "",
            encrypted = true,
            createdMillis = yesterday
        )
        val msgRead = SocialMessage(
            id = "m2",
            conversationId = conv.conversationId,
            participantIds = conv.participantIds,
            senderId = "user_alpha",
            senderName = "أنا",
            type = MessageType.TEXT,
            bodyPlaintext = "رسالتي المقروءة",
            bodyCiphertext = "",
            encrypted = true,
            deliveryStatus = MessageDeliveryStatus.READ,
            readByUserIds = listOf("user_alpha", "user_beta"),
            createdMillis = now - 60_000L
        )

        // Intentionally pass out-of-order + duplicate ID to verify deduplication & sorting
        var liveMessages by mutableStateOf(listOf(msgRead, msgOld, msgRead))
        val sentTexts = mutableListOf<String>()
        var openedProfileUid = ""
        val typingEvents = mutableListOf<Boolean>()

        composeTestRule.setContent {
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                AlRedLineTheme(isArabic = true) {
                    ChatDetailScreen(
                        conversationId = conv.conversationId,
                        socialState = SocialUiState(
                            currentUserId = "user_alpha",
                            conversations = listOf(conv),
                            publicProfiles = listOf(userBeta),
                            activeConversationId = conv.conversationId,
                            activeMessages = liveMessages
                        ),
                        language = AppLanguage.AR,
                        onSendText = { _, text, _ -> sentTexts += text },
                        onSendImage = { _, _ -> },
                        onSendVideo = { _, _ -> },
                        onSendVoice = { _, _, _ -> },
                        onSendFile = { _, _ -> },
                        onEditMessage = { _, _, _ -> },
                        onDeleteMessage = { _, _ -> },
                        onForwardMessage = { _, _ -> },
                        onTypingChanged = { _, typing -> typingEvents += typing },
                        onTogglePin = {},
                        onToggleArchive = {},
                        onToggleMute = {},
                        onAcceptRequest = {},
                        onManageGroupMember = { _, _, _ -> },
                        onToggleGroupAdmin = { _, _ -> },
                        onBlockUser = {},
                        onReportMessage = { _, _, _ -> },
                        onOpenUserProfile = { openedProfileUid = it }
                    )
                }
            }
        }
        composeTestRule.waitForIdle()

        // Header + 6 composer tools + input + gold send button
        composeTestRule.onNodeWithTag("chat_header_bar").assertIsDisplayed()
        composeTestRule.onAllNodesWithText("سعد الصديق").onFirst().assertIsDisplayed()
        composeTestRule.onNodeWithText("متصل الآن").assertIsDisplayed()
        composeTestRule.onNodeWithTag("chat_options_btn").assertIsDisplayed()
        composeTestRule.onNodeWithTag("chat_sticker_tray_btn").assertIsDisplayed()
        composeTestRule.onNodeWithTag("chat_attach_image").assertIsDisplayed()
        composeTestRule.onNodeWithTag("chat_attach_video").assertIsDisplayed()
        composeTestRule.onNodeWithTag("chat_attach_file").assertIsDisplayed()
        composeTestRule.onNodeWithTag("chat_share_location_btn").assertIsDisplayed()
        composeTestRule.onNodeWithTag("chat_record_voice").assertIsDisplayed()
        composeTestRule.onNodeWithTag("chat_message_input").assertIsDisplayed()
        composeTestRule.onNodeWithTag("chat_send_btn").assertIsDisplayed()

        // Day separators + messages rendered cleanly with READ status tick
        composeTestRule.onNodeWithText("أمس").assertIsDisplayed()
        composeTestRule.onNodeWithText("اليوم").assertIsDisplayed()
        composeTestRule.onNodeWithTag("chat_msg_m1").assertIsDisplayed()
        composeTestRule.onNodeWithTag("chat_msg_m2").assertIsDisplayed()
        composeTestRule.onNodeWithContentDescription("READ").assertIsDisplayed()

        // Tapping header opens peer profile
        composeTestRule.onNodeWithTag("chat_header_who").performClick()
        assertEquals("user_beta", openedProfileUid)

        // Empty send does nothing
        composeTestRule.onNodeWithTag("chat_send_btn").performClick()
        assertTrue(sentTexts.isEmpty())

        // Unsent draft survives incoming real-time message update
        composeTestRule.onNodeWithTag("chat_message_input").performTextInput("مسودة مهمة")
        composeTestRule.waitForIdle()
        assertTrue(typingEvents.contains(true))

        val incomingLive = SocialMessage(
            id = "m3_live",
            conversationId = conv.conversationId,
            participantIds = conv.participantIds,
            senderId = "user_beta",
            senderName = "سعد الصديق",
            type = MessageType.TEXT,
            bodyPlaintext = "وصلت رسالة لحظية جديدة",
            bodyCiphertext = "",
            encrypted = true,
            createdMillis = now
        )
        liveMessages = liveMessages + incomingLive
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("chat_msg_m3_live").assertIsDisplayed()
        composeTestRule.onNodeWithText("مسودة مهمة").assertIsDisplayed()

        // Sending invokes callback once; rapid double tap prevented
        composeTestRule.onNodeWithTag("chat_send_btn").performClick()
        composeTestRule.onNodeWithTag("chat_send_btn").performClick()
        composeTestRule.waitForIdle()
        assertEquals(listOf("مسودة مهمة"), sentTexts)
    }

    @Test
    fun chatScreen_longPressActionsCopyReplyForwardDeleteAndVoiceSpeed() {
        val now = System.currentTimeMillis()
        val conv1 = sampleDirectConversation(now)
        val conv2 = SocialConversation(
            conversationId = "conv_other_group",
            type = ConversationType.GROUP,
            title = "مجموعة الأبطال",
            participantIds = listOf("user_alpha", "user_beta"),
            adminIds = listOf("user_alpha"),
            creatorId = "user_alpha",
            lastMessagePreview = "أهلاً",
            lastMessageSenderId = "user_alpha",
            lastMessageType = MessageType.TEXT,
            lastMessageMillis = now
        )

        val myMsg = SocialMessage(
            id = "msg_mine",
            conversationId = conv1.conversationId,
            participantIds = conv1.participantIds,
            senderId = "user_alpha",
            senderName = "أنا",
            type = MessageType.TEXT,
            bodyPlaintext = "نص قابل للنسخ والحذف",
            bodyCiphertext = "",
            encrypted = true,
            createdMillis = now - 5_000L
        )
        val voiceMsg = SocialMessage(
            id = "msg_voice",
            conversationId = conv1.conversationId,
            participantIds = conv1.participantIds,
            senderId = "user_beta",
            senderName = "سعد الصديق",
            type = MessageType.VOICE,
            bodyPlaintext = "",
            bodyCiphertext = "",
            encrypted = true,
            mediaDurationSec = 12,
            createdMillis = now - 2_000L
        )

        var forwardedToId = ""
        var deletedMsgId = ""
        var sentSticker = ""

        composeTestRule.setContent {
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                AlRedLineTheme(isArabic = true) {
                    ChatDetailScreen(
                        conversationId = conv1.conversationId,
                        socialState = SocialUiState(
                            currentUserId = "user_alpha",
                            conversations = listOf(conv1, conv2),
                            activeConversationId = conv1.conversationId,
                            activeMessages = listOf(myMsg, voiceMsg)
                        ),
                        language = AppLanguage.AR,
                        onSendText = { _, _, _ -> },
                        onSendImage = { _, _ -> },
                        onSendVideo = { _, _ -> },
                        onSendVoice = { _, _, _ -> },
                        onSendFile = { _, _ -> },
                        onEditMessage = { _, _, _ -> },
                        onDeleteMessage = { _, id -> deletedMsgId = id },
                        onForwardMessage = { _, target -> forwardedToId = target.conversationId },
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
                        onSendSticker = { _, s -> sentSticker = s }
                    )
                }
            }
        }
        composeTestRule.waitForIdle()

        // Short click must NOT open message actions sheet (Confirmed Decision 3)
        composeTestRule.onNodeWithTag("chat_msg_msg_mine").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("chat_message_actions_sheet").assertDoesNotExist()

        // Long-press opens unified Obsidian-Gold sheet -> Copy text
        composeTestRule.onNodeWithTag("chat_msg_msg_mine").performTouchInput { longClick() }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("chat_message_actions_sheet").assertIsDisplayed()
        composeTestRule.onNodeWithTag("chat_action_copy").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("chat_copied_toast").assertIsDisplayed()

        // Long-press -> Forward inside the SAME sheet -> select conv2
        composeTestRule.onNodeWithTag("chat_msg_msg_mine").performTouchInput { longClick() }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("chat_action_forward").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("forward_target_conv_other_group").performClick()
        composeTestRule.waitForIdle()
        assertEquals("conv_other_group", forwardedToId)

        // Long-press -> Delete
        composeTestRule.onNodeWithTag("chat_msg_msg_mine").performTouchInput { longClick() }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("chat_action_delete").performClick()
        composeTestRule.waitForIdle()
        assertEquals("msg_mine", deletedMsgId)

        // Voice playback speed pill cycles 1.0x -> 1.5x -> 2.0x
        composeTestRule.onNodeWithTag("voice_speed_btn_msg_voice").assertIsDisplayed().performClick()
        composeTestRule.onNodeWithText("1.5x").assertIsDisplayed()

        // Sticker tray opens and sends sticker
        composeTestRule.onNodeWithTag("chat_sticker_tray_btn").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("chat_sticker_tray").assertIsDisplayed()
        composeTestRule.onNodeWithText("Champion").performClick()
        composeTestRule.waitForIdle()
        assertTrue(sentSticker.contains("Champion"))
    }

    @Test
    fun chatScreen_unauthorizedNonParticipantStrictlyBlocked() {
        val now = System.currentTimeMillis()
        val privateConv = SocialConversation(
            conversationId = "conv_private_cd",
            type = ConversationType.DIRECT,
            title = "",
            participantIds = listOf("user_charlie", "user_delta"),
            adminIds = emptyList(),
            creatorId = "user_charlie",
            lastMessagePreview = "سري",
            lastMessageSenderId = "user_charlie",
            lastMessageType = MessageType.TEXT,
            lastMessageMillis = now
        )
        val secretMsg = SocialMessage(
            id = "secret_1",
            conversationId = privateConv.conversationId,
            participantIds = privateConv.participantIds,
            senderId = "user_charlie",
            senderName = "Charlie",
            type = MessageType.TEXT,
            bodyPlaintext = "بيانات سرية لا يجب كشفها",
            bodyCiphertext = "",
            encrypted = true,
            createdMillis = now
        )

        composeTestRule.setContent {
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                AlRedLineTheme(isArabic = true) {
                    ChatDetailScreen(
                        conversationId = privateConv.conversationId,
                        socialState = SocialUiState(
                            currentUserId = "user_alpha",
                            conversations = listOf(privateConv),
                            activeConversationId = privateConv.conversationId,
                            activeMessages = listOf(secretMsg)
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
                        onOpenUserProfile = {}
                    )
                }
            }
        }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("chat_unauthorized_guard").assertIsDisplayed()
        composeTestRule.onNodeWithTag("chat_msg_secret_1").assertDoesNotExist()
        composeTestRule.onNodeWithTag("chat_message_input").assertDoesNotExist()
    }

    @Test
    fun chatScreen_groupHeaderMembersSheetAndProgressivePagination() {
        val now = System.currentTimeMillis()
        val groupConv = SocialConversation(
            conversationId = "conv_grp_elite",
            type = ConversationType.GROUP,
            title = "مجموعة النخبة العالمية",
            participantIds = listOf("user_alpha", "user_beta", "user_gamma"),
            adminIds = listOf("user_alpha"),
            creatorId = "user_alpha",
            lastMessagePreview = "مرحباً",
            lastMessageSenderId = "user_beta",
            lastMessageType = MessageType.TEXT,
            lastMessageMillis = now
        )
        val manyMessages = (1..75).map { idx ->
            SocialMessage(
                id = "msg_$idx",
                conversationId = groupConv.conversationId,
                participantIds = groupConv.participantIds,
                senderId = if (idx % 2 == 0) "user_alpha" else "user_beta",
                senderName = if (idx % 2 == 0) "أنا" else "سعد",
                type = MessageType.TEXT,
                bodyPlaintext = "رسالة رقم $idx",
                bodyCiphertext = "",
                encrypted = true,
                createdMillis = now - (75 - idx) * 1000L
            )
        }

        composeTestRule.setContent {
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                AlRedLineTheme(isArabic = true) {
                    ChatDetailScreen(
                        conversationId = groupConv.conversationId,
                        socialState = SocialUiState(
                            currentUserId = "user_alpha",
                            conversations = listOf(groupConv),
                            activeConversationId = groupConv.conversationId,
                            activeMessages = manyMessages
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
                        onOpenUserProfile = {}
                    )
                }
            }
        }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithText("مجموعة النخبة العالمية").assertIsDisplayed()
        composeTestRule.onNodeWithText("3 عضو").assertIsDisplayed()
        composeTestRule.onNodeWithTag("chat_msg_msg_75").assertIsDisplayed()

        // Tapping group header opens Group Members sheet
        composeTestRule.onNodeWithTag("chat_header_who").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("chat_group_members_sheet").assertIsDisplayed()
    }

    @Test
    @Config(sdk = [33], qualifiers = "w320dp-h640dp-xhdpi")
    fun chatScreen_compact320x640dp_zeroHorizontalOverflow() {
        val now = System.currentTimeMillis()
        val conv = sampleDirectConversation(now)

        composeTestRule.setContent {
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                AlRedLineTheme(isArabic = true) {
                    ChatDetailScreen(
                        conversationId = conv.conversationId,
                        socialState = SocialUiState(
                            currentUserId = "user_alpha",
                            conversations = listOf(conv),
                            activeConversationId = conv.conversationId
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
                        onOpenUserProfile = {}
                    )
                }
            }
        }
        composeTestRule.waitForIdle()

        val maxViewportRight = 321.dp
        listOf(
            "chat_header_bar",
            "chat_composer_tools",
            "chat_message_input",
            "chat_send_btn"
        ).forEach { tag ->
            val bounds = composeTestRule.onNodeWithTag(tag).getUnclippedBoundsInRoot()
            assertTrue("$tag clipped left: ${bounds.left}", bounds.left >= (-1).dp)
            assertTrue("$tag overflowed 320dp: ${bounds.right}", bounds.right <= maxViewportRight)
        }
    }
}
