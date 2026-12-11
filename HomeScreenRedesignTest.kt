package com.example

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.test.core.app.ApplicationProvider
import com.example.data.firebase.HeartsUiState
import com.example.model.AppLanguage
import com.example.model.BiText
import com.example.model.PostVisibility
import com.example.model.PublicSocialProfile
import com.example.model.PublishedRankingEntry
import com.example.model.PublishedRankingRecord
import com.example.model.PublishedRankingStatus
import com.example.model.SocialPost
import com.example.model.SocialPostType
import com.example.model.SocialStory
import com.example.ui.screens.HomeBridgePayloadBuilder
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.RankingsBridgePayloadBuilder
import com.example.ui.theme.AlRedLineTheme
import com.example.viewmodel.MainViewModel
import com.example.viewmodel.SocialUiState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * Verifies the verbatim integration of `assets/home.html` as the AL RED LINE Home Screen:
 * - Asset contract & zero hardcoded sample data
 * - Authentic Firestore-only `elite` (published global rankings only + canonical titleId + unified title_hearts)
 * - Accurate 24h `stories` with `seen` calculation & unsafe URL sanitization
 * - Paginated `feed` & `feedAppend` without duplicates, separating post likes from title hearts
 * - Hardened WebView host mounting cleanly without duplicate legacy bars
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class HomeScreenRedesignTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    @Test
    fun homeAssetHtml_isPresentVerbatimWithAllRequiredBridgeHooksAndZeroSampleData() {
        val ctx = ApplicationProvider.getApplicationContext<android.content.Context>()
        val html = ctx.assets.open("home.html").bufferedReader(Charsets.UTF_8).use { it.readText() }

        assertTrue("home.html should expose window.ALRL_HOME", html.contains("window.ALRL_HOME"))
        assertTrue("home.html should expose ALRL_HOME_ACTIONS", html.contains("ALRL_HOME_ACTIONS"))
        assertTrue("home.html should expose ALRLTitles.hearts", html.contains("ALRL_TITLE_HEARTS_ACTIONS"))
        assertTrue("home.html should include DigitalSpace 0/1 canvas", html.contains("DigitalSpace"))
        assertTrue("home.html should include magnetic Intro()", html.contains("alrl.intro.session"))
        assertTrue("home.html should include built-in side drawer", html.contains("id=\"drawer\""))
        assertTrue("home.html should include built-in search layer", html.contains("id=\"searchLayer\""))
        assertTrue(
            "home.html defaults must start completely empty",
            html.contains("stories:[], storiesActive:0, posts:0, reels:0, elite:[], feed:[]")
        )
        val idxSettings = html.indexOf("{ id:'settings'")
        val idxLogout = html.indexOf("{ id:'logout'")
        val idxAccounts = html.indexOf("{ id:'accounts'")
        val idxLanguage = html.indexOf("{ id:'language'")
        val idxTerms = html.indexOf("{ id:'terms'")
        val idxCompany = html.indexOf("{ id:'company'")
        assertTrue(
            "ALRLMenuKit must order settings -> logout -> accounts -> language -> terms -> company",
            idxSettings > 0 && idxLogout > idxSettings && idxAccounts > idxLogout &&
                idxLanguage > idxAccounts && idxTerms > idxLanguage && idxCompany > idxTerms
        )
        listOf("home", "community", "reels", "messages", "notifications", "following", "entities", "place", "time", "top100")
            .forEach { legacyId ->
                assertTrue("Preserved MENU must still contain $legacyId", html.contains("['$legacyId'"))
            }
    }

    @Test
    fun homePayloadBuilder_emptyFirestoreProducesZeroFakeData() {
        val bundle = HomeBridgePayloadBuilder.buildBundle(
            userDisplayName = "User One",
            userAvatarBase64 = "",
            currentUserId = "uid_1",
            language = AppLanguage.AR,
            unreadNotificationsCount = 0,
            unreadMessagesCount = 0,
            storyBuckets = emptyList(),
            livePosts = emptyList(),
            videoCount = 0,
            publishedRankings = emptyList(),
            globalEntities = emptyList(),
            publicProfiles = emptyList(),
            heartsState = HeartsUiState()
        )
        val json = bundle.updateJson
        assertEquals(0, json.getJSONArray("elite").length())
        assertEquals(0, json.getJSONArray("stories").length())
        assertEquals(0, json.getJSONArray("feed").length())
        assertEquals(0, json.getInt("storiesActive"))
        assertEquals(0, json.getInt("notifications"))
        assertEquals(0, json.getInt("messagesUnread"))
        assertEquals("", json.getString("companyUrl"))
        assertTrue(json.getBoolean("feedEnd"))
        assertFalse(json.getBoolean("feedLoading"))
    }

    @Test
    fun homePayloadBuilder_eliteUsesPublishedGlobalRankingsOnlyWithCanonicalTitleIdAndUnifiedHearts() {
        val canonicalRank1 = RankingsBridgePayloadBuilder.canonicalTitleId("rank_global_tech", 1)
        val canonicalRank2 = RankingsBridgePayloadBuilder.canonicalTitleId("rank_global_tech", 2)

        val publishedGlobal = PublishedRankingRecord(
            rankingId = "rank_global_tech",
            title = BiText("أبرز رواد التقنية عالمياً", "Top Global Tech Pioneers"),
            description = BiText("تصنيف عالمي موثق", "Verified global ranking"),
            domainId = "tech",
            entityType = "person",
            spatialScope = "WORLD",
            spatialRegion = "",
            temporalScope = "YEAR",
            temporalPeriod = "2026",
            status = PublishedRankingStatus.PUBLISHED,
            publishedAtMs = 1_750_000_000_000L,
            entries = listOf(
                PublishedRankingEntry(rank = 2, entityId = "uid_lina", entityName = "Lina Kareem", score = 96.5, verified = true),
                PublishedRankingEntry(rank = 1, entityId = "uid_saad", entityName = "Saad Siddiq", score = 99.1, verified = true)
            )
        )
        val regionalRanking = PublishedRankingRecord(
            rankingId = "rank_city_riyadh",
            title = BiText("الأفضل في الرياض", "Best in Riyadh"),
            description = BiText("تصنيف محلي", "Local ranking"),
            domainId = "tech",
            entityType = "person",
            spatialScope = "CITY",
            spatialRegion = "riyadh",
            temporalScope = "YEAR",
            temporalPeriod = "2026",
            status = PublishedRankingStatus.PUBLISHED,
            publishedAtMs = 1_750_000_000_000L,
            entries = listOf(
                PublishedRankingEntry(rank = 1, entityId = "uid_local", entityName = "Local Only", score = 95.0, verified = true)
            )
        )
        val draftGlobal = publishedGlobal.copy(
            rankingId = "rank_global_draft",
            status = PublishedRankingStatus.PENDING_REVIEW
        )

        val profiles = listOf(
            PublicSocialProfile(
                userId = "uid_saad",
                displayName = "Saad Siddiq",
                avatarBase64 = "https://cdn.alredline.org/saad.jpg",
                verified = true
            ),
            PublicSocialProfile(
                userId = "uid_lina",
                displayName = "Lina Kareem",
                avatarBase64 = "javascript:alert(1)",
                verified = true
            )
        )

        val hearts = HeartsUiState(
            titleHeartCounts = mapOf(canonicalRank1 to 42, canonicalRank2 to 17),
            likedTitleIds = setOf(canonicalRank1)
        )

        val bundle = HomeBridgePayloadBuilder.buildBundle(
            userDisplayName = "Saad Siddiq",
            userAvatarBase64 = "https://cdn.alredline.org/me.jpg",
            currentUserId = "uid_saad",
            language = AppLanguage.AR,
            unreadNotificationsCount = 3,
            unreadMessagesCount = 5,
            storyBuckets = emptyList(),
            livePosts = emptyList(),
            videoCount = 4,
            publishedRankings = listOf(publishedGlobal, regionalRanking, draftGlobal),
            globalEntities = emptyList(),
            publicProfiles = profiles,
            heartsState = hearts
        )

        val elite = bundle.updateJson.getJSONArray("elite")
        assertEquals("Only published global entries must be included", 2, elite.length())

        val first = elite.getJSONObject(0)
        assertEquals(1, first.getInt("rank"))
        assertEquals("uid_saad", first.getString("id"))
        assertEquals(canonicalRank1, first.getString("titleId"))
        assertEquals("Saad Siddiq", first.getString("name"))
        assertEquals("https://cdn.alredline.org/saad.jpg", first.getString("photo"))
        assertEquals(42, first.getInt("hearts"))
        assertEquals("2026", first.getString("date"))
        assertEquals("أبرز رواد التقنية عالمياً", first.getJSONObject("title").getString("ar"))

        val second = elite.getJSONObject(1)
        assertEquals(2, second.getInt("rank"))
        assertEquals(canonicalRank2, second.getString("titleId"))
        assertEquals(17, second.getInt("hearts"))
        assertFalse("Unsafe javascript: photo URL must be stripped", second.has("photo"))

        val target = bundle.eliteTargetsById["uid_saad"]
        assertNotNull(target)
        assertEquals("rank_global_tech", target!!.rankingId)
        assertEquals(1, target.position)
        assertEquals("uid_saad", target.userId)
    }

    @Test
    fun homePayloadBuilder_storiesSeenStatusAndFeedPaginationDeduplicateCleanly() {
        val storySeen = SocialStory(
            id = "st_1",
            authorId = "u_seen",
            authorName = "Seen Author",
            viewedByUserIds = listOf("me_uid")
        )
        val storyUnseen = SocialStory(
            id = "st_2",
            authorId = "u_unseen",
            authorName = "Fresh Author",
            viewedByUserIds = emptyList()
        )

        val posts = (1..15).map { idx ->
            SocialPost(
                id = "post_$idx",
                authorId = "author_$idx",
                authorName = "Author $idx",
                authorVerified = idx % 2 == 0,
                postType = SocialPostType.TEXT,
                textBody = "Real community post #$idx",
                imageBase64List = if (idx == 1) listOf("javascript:evil()") else if (idx == 2) listOf("https://cdn.alredline.org/p2.jpg") else emptyList(),
                likedByUserIds = if (idx == 1) listOf("me_uid", "other_1") else listOf("other_1"),
                commentsCount = idx,
                visibility = PostVisibility.PUBLIC,
                createdMillis = 1_750_000_000_000L - idx * 1000L
            )
        }

        val bundle = HomeBridgePayloadBuilder.buildBundle(
            userDisplayName = "Me User",
            userAvatarBase64 = "",
            currentUserId = "me_uid",
            language = AppLanguage.AR,
            unreadNotificationsCount = 2,
            unreadMessagesCount = 4,
            storyBuckets = listOf("u_seen" to listOf(storySeen), "u_unseen" to listOf(storyUnseen)),
            livePosts = posts,
            videoCount = 6,
            publishedRankings = emptyList(),
            globalEntities = emptyList(),
            publicProfiles = emptyList(),
            heartsState = HeartsUiState(),
            visibleFeedCount = 10
        )

        val stories = bundle.updateJson.getJSONArray("stories")
        assertEquals(2, stories.length())
        assertTrue(stories.getJSONObject(0).getBoolean("seen"))
        assertFalse(stories.getJSONObject(1).getBoolean("seen"))

        val feed = bundle.updateJson.getJSONArray("feed")
        assertEquals(10, feed.length())
        assertFalse("More posts remain after first 10", bundle.updateJson.getBoolean("feedEnd"))

        val post1 = feed.getJSONObject(0)
        assertEquals("post_1", post1.getString("id"))
        assertEquals(2, post1.getInt("likes"))
        assertTrue(post1.getBoolean("liked"))
        assertFalse("Unsafe post image URL must be dropped", post1.has("image"))

        val post2 = feed.getJSONObject(1)
        assertEquals("https://cdn.alredline.org/p2.jpg", post2.getString("image"))
        assertFalse(post2.getBoolean("liked"))

        val (appendPatch, newVisibleCount) = HomeBridgePayloadBuilder.buildFeedAppendPayload(
            livePosts = posts,
            lastPostId = "post_10",
            pageSize = 10,
            currentUserId = "me_uid",
            publicProfiles = emptyList()
        )
        val appended = appendPatch.getJSONArray("feedAppend")
        assertEquals(5, appended.length())
        assertEquals("post_11", appended.getJSONObject(0).getString("id"))
        assertEquals("post_15", appended.getJSONObject(4).getString("id"))
        assertEquals(15, newVisibleCount)
        assertTrue(appendPatch.getBoolean("feedEnd"))
    }

    @Test
    @Config(qualifiers = "w390dp-h844dp-xhdpi")
    fun homeScreen_mountsHardenedWebViewContainerCleanly() {
        val vm = MainViewModel(userId = "user_saad", userDisplayName = "Saad Siddiq", userEmail = "saad@alredline.org")

        composeTestRule.setContent {
            AlRedLineTheme(isArabic = true) {
                HomeScreen(
                    state = vm.uiState.value,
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
                    socialState = SocialUiState(currentUserId = "user_saad"),
                    skipIntroOverride = true
                )
            }
        }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("home_screen_root").assertIsDisplayed()
        composeTestRule.onNodeWithTag("home_webview").assertIsDisplayed()
    }

    @Test
    @Config(qualifiers = "w320dp-h640dp-mdpi")
    fun homeScreen_mountsCleanlyOnSmallPhone320x640_arabic() {
        val vm = MainViewModel(userId = "user_320", userDisplayName = "Saad", userEmail = "s@alredline.org")
        composeTestRule.setContent {
            AlRedLineTheme(isArabic = true) {
                HomeScreen(
                    state = vm.uiState.value,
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
                    socialState = SocialUiState(currentUserId = "user_320"),
                    skipIntroOverride = true
                )
            }
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("home_screen_root").assertIsDisplayed()
        composeTestRule.onNodeWithTag("home_webview").assertIsDisplayed()
    }

    @Test
    @Config(qualifiers = "w430dp-h932dp-xxhdpi")
    fun homeScreen_mountsCleanlyOnLargePhone430x932_english() {
        val vm = MainViewModel(
            userId = "user_430",
            userDisplayName = "Alex",
            userEmail = "a@alredline.org",
            initialLanguage = AppLanguage.EN
        )
        composeTestRule.setContent {
            AlRedLineTheme(isArabic = false) {
                HomeScreen(
                    state = vm.uiState.value,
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
                    socialState = SocialUiState(currentUserId = "user_430"),
                    skipIntroOverride = true
                )
            }
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("home_screen_root").assertIsDisplayed()
        composeTestRule.onNodeWithTag("home_webview").assertIsDisplayed()
    }
}
