package com.example

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.dp
import com.example.data.firebase.HeartsUiState
import com.example.engine.VideoRankingsEngine
import com.example.model.AppLanguage
import com.example.model.BiText
import com.example.model.FollowStatus
import com.example.model.FollowTargetType
import com.example.model.ProfileRankingTitle
import com.example.model.PublicSocialProfile
import com.example.model.PublishedRankingEntry
import com.example.model.PublishedRankingRecord
import com.example.model.PublishedRankingStatus
import com.example.model.RedLineVideoItem
import com.example.model.RedLineVideoTab
import com.example.model.SocialFollowEdge
import com.example.model.TitleGeographicTier
import com.example.model.TitleLifecycleStatus
import com.example.model.VideoPrivacy
import com.example.ui.screens.RankingsBridgePayloadBuilder
import com.example.ui.screens.RedLineVideoScreen
import com.example.ui.screens.ReelsBridgePayloadBuilder
import com.example.ui.screens.ReelsQuickPublishSheet
import com.example.ui.screens.formatDuration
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
import java.io.File

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [33])
class ReelsScreenRedesignTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    private fun buildRichSocialState(
        selectedTab: RedLineVideoTab = RedLineVideoTab.FOR_YOU,
        creatorShowTitles: Boolean = true
    ): Pair<SocialUiState, HeartsUiState> {
        val creator1 = PublicSocialProfile(
            userId = "creator_1",
            displayName = "Saad Siddiq",
            username = "saad_siddiq",
            avatarBase64 = "https://cdn.alredline.app/avatars/saad.jpg",
            verified = true,
            showTitlesInPosts = creatorShowTitles
        )
        val creator2 = PublicSocialProfile(
            userId = "creator_2",
            displayName = "Lina Khaled",
            username = "lina_k",
            avatarBase64 = "http://insecure.example.com/lina.jpg",
            verified = true,
            showTitlesInPosts = true
        )
        val authorTitle = ProfileRankingTitle(
            id = "author_title_tech_1",
            ownerUserId = "creator_1",
            entityId = "ent_saad",
            titleAr = "المرتبة #1 عالمياً · التكنولوجيا",
            titleEn = "#1 Global · Technology",
            shortBadgeAr = "#1 عالمياً",
            shortBadgeEn = "#1 Global",
            categoryId = "tech",
            rankingNameAr = "أفضل قادة التكنولوجيا",
            rankingNameEn = "Top Technology Leaders",
            rankPosition = 1,
            geographicScopeAr = "العالم",
            geographicScopeEn = "World",
            geographicTier = TitleGeographicTier.GLOBAL,
            spatialLevelName = "WORLD",
            temporalPeriodAr = "2026",
            temporalPeriodEn = "2026",
            temporalLevelName = "YEAR",
            year = 2026,
            lifecycleStatus = TitleLifecycleStatus.CURRENT,
            verified = true
        )
        val video1 = RedLineVideoItem(
            id = "reel_1",
            creatorId = "creator_1",
            creatorName = "Saad Siddiq",
            creatorVerified = true,
            title = "أحمد بطل السباق العالمي",
            description = "تفاصيل التوثيق الرياضي العالمي.",
            category = "Sports",
            hashtags = listOf("ALRedLine", "SportsHistory"),
            videoStreamUrl = "https://cdn.alredline.app/reels/reel1.mp4",
            coverBase64 = "https://cdn.alredline.app/covers/reel1.jpg",
            durationSec = 42,
            audioTrackTitle = "الصوت الأصلي · AL RED LINE",
            likedByUserIds = listOf("u_a", "u_b", "u_c"),
            viewsCount = 1520,
            commentsCount = 14,
            sharesCount = 9,
            watchTimeTotalSec = 4000,
            watchSessionsCount = 100,
            privacy = VideoPrivacy.PUBLIC,
            createdMillis = 1_760_000_000_000L
        )
        val video2 = RedLineVideoItem(
            id = "reel_2",
            creatorId = "creator_2",
            creatorName = "Lina Khaled",
            creatorVerified = true,
            title = "نبض الإيقاع",
            description = "جولة في سجل النخبة.",
            category = "Music",
            hashtags = listOf("Pulse", "ALRedLine"),
            videoStreamUrl = "http://insecure.example.com/reel2.mp4",
            localFallbackPath = "/data/user/0/com.example/files/reels/reel2.mp4",
            coverBase64 = "javascript:alert(1)",
            durationSec = 25,
            audioTrackTitle = "AL RED LINE Pulse",
            likedByUserIds = listOf("u_x"),
            viewsCount = 840,
            commentsCount = 4,
            sharesCount = 2,
            watchTimeTotalSec = 900,
            watchSessionsCount = 50,
            privacy = VideoPrivacy.PUBLIC,
            createdMillis = 1_759_000_000_000L
        )
        val privateOther = RedLineVideoItem(
            id = "reel_private_other",
            creatorId = "creator_2",
            creatorName = "Lina Khaled",
            title = "Private Clip",
            description = "Private clip description",
            category = "Tech",
            videoStreamUrl = "https://cdn.alredline.app/reels/private.mp4",
            viewsCount = 9999,
            privacy = VideoPrivacy.PRIVATE
        )

        val videoTitleId = RankingsBridgePayloadBuilder.canonicalTitleId(
            VideoRankingsEngine.RANKING_TOP_VIEWS,
            1
        )
        val authorCanonicalId = RankingsBridgePayloadBuilder.canonicalTitleId("tech", 1)
        val heartsState = HeartsUiState(
            titleHeartCounts = mapOf(
                videoTitleId to 77,
                authorCanonicalId to 31
            ),
            likedTitleIds = setOf(videoTitleId)
        )

        val state = SocialUiState(
            currentUserId = "viewer_me",
            publicProfiles = listOf(creator1, creator2),
            videos = listOf(video1, video2, privateOther),
            followEdges = listOf(
                SocialFollowEdge(
                    id = "viewer_me__creator_1",
                    followerId = "viewer_me",
                    followerName = "Viewer",
                    targetId = "creator_1",
                    targetType = FollowTargetType.USER,
                    targetName = "Saad Siddiq",
                    status = FollowStatus.ACTIVE
                )
            ),
            selectedVideoTab = selectedTab,
            titlesByUserId = mapOf("creator_1" to listOf(authorTitle))
        )
        return state to heartsState
    }

    @Test
    fun reelsHtmlAssetExistsMatchesReferenceAndHasNoSampleData() {
        val assetCandidates = listOf(
            File("src/main/assets/reels.html"),
            File("app/src/main/assets/reels.html")
        )
        val assetFile = assetCandidates.firstOrNull { it.exists() }
        assertTrue("Expected assets/reels.html to exist", assetFile != null)
        val content = assetFile!!.readText(Charsets.UTF_8)
        assertTrue(content.contains("ALRL_REELS_FEED"))
        assertTrue(content.contains("ALRLTitles"))

        val refCandidates = listOf(
            File("public/assets/aistudio/ReelsScreen_601465e0.html"),
            File("../public/assets/aistudio/ReelsScreen_601465e0.html")
        )
        val refFile = refCandidates.firstOrNull { it.exists() }
        if (refFile != null) {
            assertEquals(
                "assets/reels.html must remain byte-identical to the provided ReelsScreen template",
                refFile.readText(Charsets.UTF_8),
                content
            )
        }
    }

    @Test
    fun payloadBuilder_enforcesAll5Tabs_zeroFakeDataWhenEmpty_andBlocksUnsafeUrls() {
        val tabs = ReelsBridgePayloadBuilder.buildTabsArray()
        assertEquals(5, tabs.length())
        assertEquals(
            listOf("foryou", "following", "trending", "latest", "ranked_creators"),
            (0 until tabs.length()).map { tabs.getJSONObject(it).getString("id") }
        )

        assertEquals("https://cdn.alredline.app/v.mp4", ReelsBridgePayloadBuilder.safeMediaUrl("https://cdn.alredline.app/v.mp4", "video"))
        assertEquals("blob:https://reels.alredline.local/123", ReelsBridgePayloadBuilder.safeMediaUrl("blob:https://reels.alredline.local/123", "video"))
        assertEquals("data:image/png;base64,AAA", ReelsBridgePayloadBuilder.safeMediaUrl("data:image/png;base64,AAA", "image"))
        assertEquals("", ReelsBridgePayloadBuilder.safeMediaUrl("http://insecure.example.com/v.mp4", "video"))
        assertEquals("", ReelsBridgePayloadBuilder.safeMediaUrl("file:///sdcard/v.mp4", "video"))
        assertEquals("", ReelsBridgePayloadBuilder.safeMediaUrl("javascript:alert(1)", "image"))
        assertEquals("", ReelsBridgePayloadBuilder.safeMediaUrl("content://media/external/video/1", "video"))
        assertEquals("", ReelsBridgePayloadBuilder.safeMediaUrl("data:text/html,<script>", "image"))

        val emptyBundle = ReelsBridgePayloadBuilder.buildFeedBundle(
            socialState = SocialUiState(currentUserId = "u1"),
            publishedRankings = emptyList(),
            heartsState = HeartsUiState()
        )
        assertEquals(0, emptyBundle.updateJson.getJSONArray("reels").length())
        assertTrue(emptyBundle.updateJson.getBoolean("end"))
        assertTrue(emptyBundle.computedVideoRankings.isEmpty())
    }

    @Test
    fun payloadBuilder_strictlySeparatesAuthorAndVideoTitles_andSupportsSoundAndArabicSearch() {
        val (state, hearts) = buildRichSocialState()
        val bundle = ReelsBridgePayloadBuilder.buildFeedBundle(
            socialState = state,
            publishedRankings = emptyList(),
            heartsState = hearts
        )
        val reelsArr = bundle.updateJson.getJSONArray("reels")
        assertEquals("Private video of other creator must be excluded", 2, reelsArr.length())

        val reel1Json = reelsArr.getJSONObject(0)
        assertEquals("reel_1", reel1Json.getString("id"))
        assertTrue("reel.titles must contain earned video achievement", reel1Json.has("titles"))
        val videoTitles = reel1Json.getJSONArray("titles")
        assertTrue(videoTitles.length() >= 1)
        val topVideoBadge = videoTitles.getJSONObject(0)
        assertEquals("reel_1", topVideoBadge.getJSONObject("ranking").getString("entityId"))
        assertEquals(77, topVideoBadge.getInt("hearts"))
        assertTrue(topVideoBadge.getBoolean("liked"))

        val authorJson = reel1Json.getJSONObject("author")
        assertTrue("author.titles must appear when showTitlesInPosts is true", authorJson.has("titles"))
        val authorTitles = authorJson.getJSONArray("titles")
        assertEquals(1, authorTitles.length())
        assertTrue(
            authorTitles.getJSONObject(0).getJSONObject("label").getString("en").contains("Technology")
        )
        // Video titles must NEVER contain creator personal titles, and vice versa
        assertFalse(
            (0 until videoTitles.length()).any {
                videoTitles.getJSONObject(it).getJSONObject("label").getString("en").contains("Technology")
            }
        )

        // When creator disables showTitlesInPosts, author.titles is omitted while reel.titles still renders
        val (hiddenAuthorTitlesState, _) = buildRichSocialState(creatorShowTitles = false)
        val hiddenBundle = ReelsBridgePayloadBuilder.buildFeedBundle(
            socialState = hiddenAuthorTitlesState,
            publishedRankings = emptyList(),
            heartsState = hearts
        )
        val hiddenReel1 = hiddenBundle.updateJson.getJSONArray("reels").getJSONObject(0)
        assertFalse(hiddenReel1.getJSONObject("author").has("titles"))
        assertTrue(hiddenReel1.has("titles"))

        // Check cleartext http:// URLs stripped & safe local fallback rewritten to virtual https host
        val reel2Json = reelsArr.getJSONObject(1)
        assertTrue(reel2Json.getString("src").startsWith("https://reels.alredline.local/media?path="))
        assertFalse(reel2Json.has("poster"))
        assertFalse(reel2Json.getJSONObject("author").has("photo"))

        // Search by Arabic text without hamza (احمد matches أحمد)
        val arabicSearch = ReelsBridgePayloadBuilder.buildSearchResultsPayload(
            query = "احمد",
            categoryId = "all",
            socialState = state,
            publishedRankings = emptyList(),
            heartsState = hearts
        ).getJSONObject("search").getJSONArray("results")
        assertEquals(1, arabicSearch.length())
        assertEquals("reel_1", arabicSearch.getJSONObject(0).getString("id"))

        // Search by sound track matches reel_2
        val soundSearch = ReelsBridgePayloadBuilder.buildSearchResultsPayload(
            query = "AL RED LINE Pulse",
            categoryId = "all",
            socialState = state,
            publishedRankings = emptyList(),
            heartsState = hearts
        ).getJSONObject("search").getJSONArray("results")
        assertEquals(1, soundSearch.length())
        assertEquals("reel_2", soundSearch.getJSONObject(0).getString("id"))
    }

    @Test
    fun payloadBuilder_paginatesAndDeduplicatesReelsAppend() {
        val manyVideos = (1..12).map { i ->
            RedLineVideoItem(
                id = "vid_$i",
                creatorId = "c_$i",
                creatorName = "Creator $i",
                title = "Video $i",
                description = "Description $i",
                category = "Tech",
                videoStreamUrl = "https://cdn.alredline.app/v$i.mp4",
                viewsCount = 1000 - i,
                createdMillis = 1_760_000_000_000L - i * 1000L
            )
        }
        val state = SocialUiState(currentUserId = "viewer", videos = manyVideos)
        val bundle = ReelsBridgePayloadBuilder.buildFeedBundle(
            socialState = state,
            publishedRankings = emptyList(),
            heartsState = HeartsUiState(),
            visibleCount = 8
        )
        assertEquals(8, bundle.shownCount)
        assertEquals(12, bundle.totalCount)
        assertFalse(bundle.updateJson.getBoolean("end"))

        val (appendJson, newCount) = ReelsBridgePayloadBuilder.buildAppendPayload(
            socialState = state,
            publishedRankings = emptyList(),
            heartsState = HeartsUiState(),
            lastReelId = "vid_8",
            pageSize = 6
        )
        assertEquals(12, newCount)
        assertTrue(appendJson.getBoolean("end"))
        val appended = appendJson.getJSONArray("reelsAppend")
        assertEquals(4, appended.length())
        assertEquals("vid_9", appended.getJSONObject(0).getString("id"))
        assertEquals("vid_12", appended.getJSONObject(3).getString("id"))
    }

    @Test
    fun videoRankingsEngine_computesRealTablesAndMergesFirestorePublishedVideoRankings() {
        val (state, hearts) = buildRichSocialState()
        val computed = VideoRankingsEngine.computeVideoRankings(
            videos = state.videos,
            currentUserId = state.currentUserId,
            followingUserIds = state.activeFollowingUserIds,
            blockedUserIds = emptySet()
        )
        assertTrue(computed.any { it.rankingId == VideoRankingsEngine.RANKING_TOP_VIEWS })
        assertTrue(computed.any { it.rankingId == VideoRankingsEngine.RANKING_TOP_ENGAGED })
        assertTrue(computed.any { it.rankingId == VideoRankingsEngine.RANKING_TOP_WATCH })
        assertTrue(computed.any { it.rankingId == "vid_cat_sports_global" })

        val topViews = computed.first { it.rankingId == VideoRankingsEngine.RANKING_TOP_VIEWS }
        assertEquals("videos", topViews.domainId)
        assertEquals("VIDEO", topViews.entityType)
        assertEquals(2, topViews.entries.size)
        assertEquals("reel_1", topViews.entries[0].entityId)
        assertEquals(1, topViews.entries[0].rank)
        assertEquals("reel_2", topViews.entries[1].entityId)
        assertEquals(2, topViews.entries[1].rank)

        // Merge with an official Firestore PUBLISHED VIDEO ranking
        val officialRecord = PublishedRankingRecord(
            rankingId = "official_reels_awards_2026",
            title = BiText("جائزة أفضل ريلز 2026", "Best Reel Award 2026"),
            description = BiText("معيار رسمي", "Official award"),
            domainId = "videos",
            entityType = "VIDEO",
            spatialScope = "WORLD",
            spatialRegion = "WORLD",
            temporalScope = "YEAR",
            temporalPeriod = "2026",
            status = PublishedRankingStatus.PUBLISHED,
            entries = listOf(
                PublishedRankingEntry(rank = 1, entityId = "reel_2", entityName = "نبض الإيقاع", score = 99.0, verified = true)
            )
        )
        val badgesForReel2 = VideoRankingsEngine.extractVideoTitles(
            videoId = "reel_2",
            computedVideoRankings = computed,
            firestorePublishedRankings = listOf(officialRecord),
            heartsState = hearts
        )
        assertTrue(badgesForReel2.any { it.rankingId == "official_reels_awards_2026" && it.position == 1 })
        assertTrue(badgesForReel2.any { it.rankingId == VideoRankingsEngine.RANKING_TOP_VIEWS && it.position == 2 })

        // Zero-metric videos should never fabricate rankings
        val zeroMetricsOnly = listOf(
            RedLineVideoItem(
                id = "z1",
                creatorId = "u1",
                creatorName = "Creator 1",
                title = "Fresh upload",
                description = "No engagement yet",
                category = "Tech",
                videoStreamUrl = "https://cdn.alredline.app/z1.mp4",
                viewsCount = 0
            )
        )
        assertTrue(
            VideoRankingsEngine.computeVideoRankings(
                videos = zeroMetricsOnly,
                currentUserId = "u1"
            ).isEmpty()
        )
    }

    @Test
    fun reelsQuickPublishSheet_rendersAllThreeActionsAndDispatchesCallbacks() {
        var clicked = ""
        composeTestRule.setContent {
            AlRedLineTheme(isArabic = true) {
                ReelsQuickPublishSheet(
                    language = AppLanguage.AR,
                    onDismiss = {},
                    onPublishReel = { clicked = "reel" },
                    onPublishPost = { clicked = "post" },
                    onPublishStory = { clicked = "story" }
                )
            }
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("reels_quick_publish_sheet").assertIsDisplayed()
        composeTestRule.onNodeWithTag("reels_quick_publish_video").assertIsDisplayed().performClick()
        assertEquals("reel", clicked)

        composeTestRule.onNodeWithTag("reels_quick_publish_post").assertIsDisplayed().performClick()
        assertEquals("post", clicked)

        composeTestRule.onNodeWithTag("reels_quick_publish_story").assertIsDisplayed().performClick()
        assertEquals("story", clicked)
    }

    @Test
    @Config(qualifiers = "w320dp-h640dp-xhdpi")
    fun redLineVideoScreen_mountsCleanlyOnCompactViewportWithoutOverflow() {
        val (state, hearts) = buildRichSocialState()
        composeTestRule.setContent {
            AlRedLineTheme(isArabic = true) {
                RedLineVideoScreen(
                    socialState = state,
                    language = AppLanguage.AR,
                    heartsState = hearts,
                    onSelectTab = {},
                    onOpenUploadScreen = {},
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
            }
        }
        composeTestRule.waitForIdle()
        val root = composeTestRule.onNodeWithTag("red_line_video_screen")
        root.assertIsDisplayed()
        val bounds = root.getUnclippedBoundsInRoot()
        assertTrue(bounds.right - bounds.left >= 319.dp)
        assertEquals("0:00", formatDuration(0))
        assertEquals("1:05", formatDuration(65))
    }
}
