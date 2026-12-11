package com.example

import android.net.Uri
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTextClearance
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.example.data.firebase.HeartsUiState
import com.example.model.AppLanguage
import com.example.model.VideoPrivacy
import com.example.ui.screens.RedLineVideoScreen
import com.example.ui.screens.RedLineVideoUploadScreen
import com.example.ui.screens.ReelsQuickPublishSheet
import com.example.ui.theme.AlRedLineTheme
import com.example.viewmodel.SocialUiState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [33], qualifiers = "w412dp-h915dp-xxhdpi")
class ReelsStudioRedesignTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    @Test
    fun reelsStudio_rendersExactLayoutSixCategoriesThreePrivacyAndValidation() {
        var uploadInvocations = 0

        composeTestRule.setContent {
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                AlRedLineTheme(isArabic = true) {
                    RedLineVideoUploadScreen(
                        uploadProgress = null,
                        language = AppLanguage.AR,
                        onUpload = { _, _, _, _, _, _, _, _, _, _, _, _, _, _ ->
                            uploadInvocations++
                        }
                    )
                }
            }
        }
        composeTestRule.waitForIdle()

        val list = composeTestRule.onNodeWithTag("red_line_video_upload_screen")
        list.assertIsDisplayed()

        // 1. Header & 3 Source Cards
        composeTestRule.onNodeWithTag("studio_header_section").assertIsDisplayed()
        composeTestRule.onNodeWithTag("upload_record_camera_btn").assertIsDisplayed()
        composeTestRule.onNodeWithTag("upload_pick_video_btn").assertIsDisplayed()
        composeTestRule.onNodeWithTag("upload_pick_cover_btn").assertIsDisplayed()

        // 2. Trim Card + Readout + Orientation Switch
        list.performScrollToNode(hasTestTag("video_trim_editor_card"))
        composeTestRule.onNodeWithTag("video_trim_editor_card").assertIsDisplayed()
        composeTestRule.onNodeWithTag("studio_trim_readout").assertIsDisplayed()
        composeTestRule.onNodeWithTag("video_trim_range_slider").assertIsDisplayed()
        composeTestRule.onNodeWithTag("studio_vertical_switch").assertIsDisplayed()

        // 3. All 5 Travelling-Light Form Inputs
        list.performScrollToNode(hasTestTag("upload_video_title_input"))
        composeTestRule.onNodeWithTag("upload_video_title_input").assertIsDisplayed()
        list.performScrollToNode(hasTestTag("upload_video_desc_input"))
        composeTestRule.onNodeWithTag("upload_video_desc_input").assertIsDisplayed()
        list.performScrollToNode(hasTestTag("upload_video_sound_input"))
        composeTestRule.onNodeWithTag("upload_video_sound_input").assertIsDisplayed()
        list.performScrollToNode(hasTestTag("upload_video_stream_input"))
        composeTestRule.onNodeWithTag("upload_video_stream_input").assertIsDisplayed()
        list.performScrollToNode(hasTestTag("upload_video_tags_input"))
        composeTestRule.onNodeWithTag("upload_video_tags_input").assertIsDisplayed()

        // 4. All 6 Categories & 3 Privacy Chips
        list.performScrollToNode(hasTestTag("studio_category_chips"))
        composeTestRule.onNodeWithTag("studio_cat_chip_0").assertIsDisplayed()
        composeTestRule.onNodeWithTag("studio_cat_chip_5").assertExists()

        list.performScrollToNode(hasTestTag("studio_privacy_chips"))
        composeTestRule.onNodeWithTag("studio_privacy_public").assertIsDisplayed()
        composeTestRule.onNodeWithTag("studio_privacy_followers").assertIsDisplayed()
        composeTestRule.onNodeWithTag("studio_privacy_private").assertIsDisplayed()

        // 5. Validation: empty title blocks submit & shows exact Arabic error
        list.performScrollToNode(hasTestTag("upload_video_publish_btn"))
        composeTestRule.onNodeWithTag("upload_video_publish_btn").performClick()
        composeTestRule.waitForIdle()
        assertEquals(0, uploadInvocations)
        list.performScrollToNode(hasTestTag("studio_error_banner"))
        composeTestRule.onNodeWithText("أدخل عنوان الفيديو.").assertIsDisplayed()

        // 6. Validation: non-HTTPS stream URL blocks submit
        list.performScrollToNode(hasTestTag("upload_video_title_input"))
        composeTestRule.onNodeWithTag("upload_video_title_input").performTextInput("ريلز اختباري")
        list.performScrollToNode(hasTestTag("upload_video_stream_input"))
        composeTestRule.onNodeWithTag("upload_video_stream_input").performTextInput("http://insecure.example/v.mp4")
        list.performScrollToNode(hasTestTag("upload_video_publish_btn"))
        composeTestRule.onNodeWithTag("upload_video_publish_btn").performClick()
        composeTestRule.waitForIdle()
        assertEquals(0, uploadInvocations)
        list.performScrollToNode(hasTestTag("studio_error_banner"))
        composeTestRule.onNodeWithText("رابط البث يجب أن يبدأ بـ https://").assertIsDisplayed()

        // 7. Validation: no video and no URL blocks submit
        list.performScrollToNode(hasTestTag("upload_video_stream_input"))
        composeTestRule.onNodeWithTag("upload_video_stream_input").performTextClearance()
        list.performScrollToNode(hasTestTag("upload_video_publish_btn"))
        composeTestRule.onNodeWithTag("upload_video_publish_btn").performClick()
        composeTestRule.waitForIdle()
        assertEquals(0, uploadInvocations)
        list.performScrollToNode(hasTestTag("studio_error_banner"))
        composeTestRule.onNodeWithText("صوّر فيديو أو اختره من المعرض، أو أدخل رابط بث.").assertIsDisplayed()
    }

    @Test
    fun reelsStudio_videoPreviewPublishFailureRetrySuccessAndAutoReturn() {
        var progressState by mutableStateOf<Float?>(null)
        var capturedTitle = ""
        var capturedDesc = ""
        var capturedCategory = ""
        var capturedPrivacy: VideoPrivacy? = null
        var capturedIsVertical = true
        var uploadCalls = 0
        var autoReturned = false
        var pendingSuccess: (() -> Unit)? = null
        var pendingFailure: ((String, String) -> Unit)? = null

        val sampleUri = Uri.parse("content://com.aistudio.alredline/sample_reel.mp4")

        composeTestRule.setContent {
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                AlRedLineTheme(isArabic = true) {
                    RedLineVideoUploadScreen(
                        uploadProgress = progressState,
                        language = AppLanguage.AR,
                        initialPickedVideoUri = sampleUri,
                        initialDurationMs = 95_000L,
                        onUpload = { title, desc, cat, _, priv, _, _, _, _, _, _, vertical, onSuccess, onFailure ->
                            uploadCalls++
                            capturedTitle = title
                            capturedDesc = desc
                            capturedCategory = cat
                            capturedPrivacy = priv
                            capturedIsVertical = vertical
                            pendingSuccess = onSuccess
                            pendingFailure = onFailure
                        },
                        onPublishedAutoReturn = { autoReturned = true }
                    )
                }
            }
        }
        composeTestRule.waitForIdle()

        val list = composeTestRule.onNodeWithTag("red_line_video_upload_screen")

        // Preview container visible when video is selected
        list.performScrollToNode(hasTestTag("studio_video_preview"))
        composeTestRule.onNodeWithTag("studio_video_preview").assertIsDisplayed()

        // Toggle orientation to Cinema (16:9)
        list.performScrollToNode(hasTestTag("studio_vertical_switch"))
        composeTestRule.onNodeWithTag("studio_vertical_switch").performClick()

        // Fill title & description
        list.performScrollToNode(hasTestTag("upload_video_title_input"))
        composeTestRule.onNodeWithTag("upload_video_title_input").performTextInput("إنجاز عالمي جديد")
        composeTestRule.onNodeWithTag("upload_video_desc_input").performTextInput("توثيق شامل للإنجاز")

        // Select Technology category (index 1) & Followers privacy
        list.performScrollToNode(hasTestTag("studio_category_chips"))
        composeTestRule.onNodeWithTag("studio_cat_chip_1").performClick()
        list.performScrollToNode(hasTestTag("studio_privacy_chips"))
        composeTestRule.onNodeWithTag("studio_privacy_followers").performClick()

        // Attempt 1: Publish -> simulate failure -> verify inline error + retry unlocked
        list.performScrollToNode(hasTestTag("upload_video_publish_btn"))
        composeTestRule.onNodeWithTag("upload_video_publish_btn").performClick()
        composeTestRule.waitForIdle()
        assertEquals(1, uploadCalls)
        assertEquals("إنجاز عالمي جديد", capturedTitle)
        assertEquals("توثيق شامل للإنجاز", capturedDesc)
        assertEquals("التكنولوجيا", capturedCategory)
        assertEquals(VideoPrivacy.FOLLOWERS, capturedPrivacy)
        assertFalse(capturedIsVertical)

        // Rapid double-tap while busy must be ignored
        composeTestRule.onNodeWithTag("upload_video_publish_btn").performClick()
        composeTestRule.waitForIdle()
        assertEquals(1, uploadCalls)

        // Trigger failure callback -> displays error banner & unlocks retry
        composeTestRule.runOnUiThread {
            pendingFailure?.invoke("تعذّر النشر — حاول مجدداً.", "Publishing failed — please try again.")
        }
        composeTestRule.waitForIdle()
        list.performScrollToNode(hasTestTag("studio_error_banner"))
        composeTestRule.onNodeWithText("تعذّر النشر — حاول مجدداً.").assertIsDisplayed()

        // Attempt 2: Retry -> progress updates -> success -> emerald banner -> auto return
        list.performScrollToNode(hasTestTag("upload_video_publish_btn"))
        composeTestRule.onNodeWithTag("upload_video_publish_btn").performClick()
        composeTestRule.waitForIdle()
        assertEquals(2, uploadCalls)

        composeTestRule.runOnUiThread {
            progressState = 0.65f
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithText("جارٍ النشر… 65٪").assertIsDisplayed()

        composeTestRule.runOnUiThread {
            progressState = null
            pendingSuccess?.invoke()
        }
        composeTestRule.waitForIdle()
        list.performScrollToNode(hasTestTag("studio_success_banner"))
        composeTestRule.onNodeWithText("تم نشر الريلز بنجاح.").assertIsDisplayed()

        // Advance past the 900ms confirmation beat to verify automatic return to Reels
        composeTestRule.mainClock.advanceTimeBy(1100L)
        composeTestRule.waitForIdle()
        assertTrue("Expected studio to auto-return to Reels after emerald success confirmation", autoReturned)
    }

    @Test
    fun reelsToStudioNavigation_opensNewStudioFromReelsPostButton() {
        var inUploadStudio by mutableStateOf(false)
        var showQuickPublish by mutableStateOf(true)
        composeTestRule.setContent {
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                AlRedLineTheme(isArabic = true) {
                    if (!inUploadStudio) {
                        RedLineVideoScreen(
                            socialState = SocialUiState(currentUserId = "test_user_studio"),
                            language = AppLanguage.AR,
                            heartsState = HeartsUiState(),
                            onSelectTab = {},
                            onOpenUploadScreen = { inUploadStudio = true },
                            onRecordView = {},
                            onToggleLike = {},
                            onShareVideo = {},
                            onToggleSave = {},
                            onObserveComments = {},
                            onAddComment = { _, _, _ -> },
                            onFollowCreator = {},
                            onReportVideo = { _, _, _ -> },
                            onOpenCreatorProfile = {}
                        )
                        if (showQuickPublish) {
                            ReelsQuickPublishSheet(
                                language = AppLanguage.AR,
                                onDismiss = { showQuickPublish = false },
                                onPublishReel = {
                                    showQuickPublish = false
                                    inUploadStudio = true
                                },
                                onPublishPost = {},
                                onPublishStory = {}
                            )
                        }
                    } else {
                        RedLineVideoUploadScreen(
                            uploadProgress = null,
                            language = AppLanguage.AR,
                            onUpload = { _, _, _, _, _, _, _, _, _, _, _, _, _, _ -> }
                        )
                    }
                }
            }
        }
        composeTestRule.waitForIdle()

        // 1. Verify redesigned Reels WebView host + Quick Publish sheet are mounted
        composeTestRule.onNodeWithTag("red_line_video_screen").assertIsDisplayed()
        composeTestRule.onNodeWithTag("reels_quick_publish_sheet").assertIsDisplayed()

        // 2. Tap "نشر ريلز" in Quick Publish sheet to open Studio
        composeTestRule.onNodeWithTag("reels_quick_publish_video").performClick()
        composeTestRule.waitForIdle()

        // 3. Verify new RED LINE REELS Studio screen opened cleanly
        composeTestRule.onNodeWithTag("red_line_video_upload_screen").assertIsDisplayed()
        composeTestRule.onNodeWithTag("studio_header_section").assertIsDisplayed()
        composeTestRule.onNodeWithTag("upload_record_camera_btn").assertIsDisplayed()
        composeTestRule.onNodeWithTag("upload_pick_video_btn").assertIsDisplayed()
        composeTestRule.onNodeWithTag("upload_pick_cover_btn").assertIsDisplayed()
    }

    @Test
    @Config(sdk = [33], qualifiers = "w320dp-h640dp-xhdpi")
    fun reelsStudio_compact320x640dp_zeroHorizontalOverflow() {
        composeTestRule.setContent {
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                AlRedLineTheme(isArabic = true) {
                    RedLineVideoUploadScreen(
                        uploadProgress = null,
                        language = AppLanguage.AR,
                        onUpload = { _, _, _, _, _, _, _, _, _, _, _, _, _, _ -> }
                    )
                }
            }
        }
        composeTestRule.waitForIdle()

        val list = composeTestRule.onNodeWithTag("red_line_video_upload_screen")
        val maxViewportRight = 321.dp

        val headerBounds = composeTestRule.onNodeWithTag("studio_header_section").getUnclippedBoundsInRoot()
        assertTrue("Header clipped left", headerBounds.left >= (-1).dp)
        assertTrue("Header overflowed 320dp: ${headerBounds.right}", headerBounds.right <= maxViewportRight)

        listOf("upload_record_camera_btn", "upload_pick_video_btn", "upload_pick_cover_btn").forEach { tag ->
            val b = composeTestRule.onNodeWithTag(tag).getUnclippedBoundsInRoot()
            assertTrue("$tag overflowed right: ${b.right}", b.right <= maxViewportRight)
        }

        list.performScrollToNode(hasTestTag("video_trim_editor_card"))
        val trimBounds = composeTestRule.onNodeWithTag("video_trim_editor_card").getUnclippedBoundsInRoot()
        assertTrue("Trim card overflowed 320dp: ${trimBounds.right}", trimBounds.right <= maxViewportRight)

        list.performScrollToNode(hasTestTag("upload_video_publish_btn"))
        val publishBounds = composeTestRule.onNodeWithTag("upload_video_publish_btn").getUnclippedBoundsInRoot()
        assertTrue("Publish button overflowed 320dp: ${publishBounds.right}", publishBounds.right <= maxViewportRight)
    }
}
