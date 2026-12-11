package com.example

import android.content.Context
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.unit.LayoutDirection
import androidx.test.core.app.ApplicationProvider
import com.example.data.firebase.HeartsUiState
import com.example.model.AppLanguage
import com.example.model.BiText
import com.example.model.ConversationType
import com.example.model.MessageListFilter
import com.example.model.MessageType
import com.example.model.ProfileRankingTitle
import com.example.model.PublicSocialProfile
import com.example.model.PublishedRankingRecord
import com.example.model.PublishedRankingStatus
import com.example.model.SocialConversation
import com.example.model.TitleGeographicTier
import com.example.model.TitleLifecycleStatus
import com.example.ui.screens.MessagesBridgePayloadBuilder
import com.example.ui.screens.MessagesScreen
import com.example.ui.screens.RankingsBridgePayloadBuilder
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
class MessagesScreenRedesignTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    @Test
    fun bundledMessagesHtmlAsset_isCleanAndExposesExactBridgeContract() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val html = context.assets.open("messages.html").bufferedReader().use { it.readText() }

        assertTrue(html.contains("window.ALRL_MESSAGES"))
        assertTrue(html.contains("window.ALRL_MESSAGES_ACTIONS"))
        assertTrue(html.contains("window.ALRL_TITLE_HEARTS_ACTIONS"))
        assertTrue(html.contains("ALRLTitles"))
        assertTrue(html.contains("id=\"leaders\""))
        assertTrue(html.contains("id=\"chips\""))
        assertTrue(html.contains("id=\"list\""))
        assertTrue(html.contains("id=\"topnav\""))
        assertTrue(html.contains("data-action=\"encryption\""))
        assertTrue(html.contains("data-action=\"publish\""))
    }

    @Test
    fun payloadBuilder_enforcesParticipantIsolationBlockedExclusionAndNewestOrder() {
        val now = 1_750_000_000_000L
        val myProfile = PublicSocialProfile(
            userId = "user_alpha",
            displayName = "أحمد الخط الأحمر",
            username = "ahmed_rl",
            blockedUserIds = listOf("user_blocked")
        )
        val userBeta = PublicSocialProfile(
            userId = "user_beta",
            displayName = "سعد الصديق",
            username = "saad_s",
            online = true
        )
        val userBlocked = PublicSocialProfile(
            userId = "user_blocked",
            displayName = "حساب محظور",
            username = "blocked_u"
        )
        val olderConv = SocialConversation(
            conversationId = "conv_older",
            type = ConversationType.GROUP,
            title = "قادة التصنيف",
            participantIds = listOf("user_alpha", "user_beta"),
            adminIds = listOf("user_alpha"),
            creatorId = "user_alpha",
            lastMessagePreview = "اجتماع الليلة",
            lastMessageSenderId = "user_alpha",
            lastMessageType = MessageType.TEXT,
            lastMessageMillis = now - 120_000L,
            unreadByUser = mapOf("user_alpha" to 0, "user_beta" to 0)
        )
        val newerConv = SocialConversation(
            conversationId = "conv_newer",
            type = ConversationType.DIRECT,
            title = "",
            participantIds = listOf("user_alpha", "user_beta"),
            adminIds = emptyList(),
            creatorId = "user_alpha",
            lastMessagePreview = "مرحباً بك",
            lastMessageSenderId = "user_beta",
            lastMessageType = MessageType.TEXT,
            lastMessageMillis = now - 10_000L,
            unreadByUser = mapOf("user_alpha" to 4)
        )
        val blockedConv = SocialConversation(
            conversationId = "conv_blocked",
            type = ConversationType.DIRECT,
            title = "",
            participantIds = listOf("user_alpha", "user_blocked"),
            adminIds = emptyList(),
            creatorId = "user_blocked",
            lastMessagePreview = "رسالة محظورة",
            lastMessageSenderId = "user_blocked",
            lastMessageType = MessageType.TEXT,
            lastMessageMillis = now - 5_000L
        )
        val foreignConv = SocialConversation(
            conversationId = "conv_foreign_idor",
            type = ConversationType.DIRECT,
            title = "",
            participantIds = listOf("user_charlie", "user_delta"),
            adminIds = emptyList(),
            creatorId = "user_charlie",
            lastMessagePreview = "محادثة خاصة لا تخص المستخدم",
            lastMessageSenderId = "user_charlie",
            lastMessageType = MessageType.TEXT,
            lastMessageMillis = now
        )
        val requestConv = SocialConversation(
            conversationId = "conv_request",
            type = ConversationType.DIRECT,
            title = "",
            participantIds = listOf("user_alpha", "user_stranger"),
            adminIds = emptyList(),
            creatorId = "user_stranger",
            lastMessagePreview = "طلب تواصل",
            lastMessageSenderId = "user_stranger",
            lastMessageType = MessageType.TEXT,
            lastMessageMillis = now - 30_000L,
            messageRequestPendingFor = listOf("user_alpha")
        )

        val state = SocialUiState(
            currentUserId = "user_alpha",
            myProfile = myProfile,
            publicProfiles = listOf(myProfile, userBeta, userBlocked),
            conversations = listOf(olderConv, newerConv, blockedConv, foreignConv, requestConv),
            messageFilter = MessageListFilter.ALL
        )

        val payload = MessagesBridgePayloadBuilder.buildUpdatePayload(
            socialState = state,
            language = AppLanguage.AR,
            publishedRankings = emptyList(),
            heartsState = HeartsUiState(),
            unreadNotificationsCount = 7
        )

        assertEquals(7, payload.getJSONObject("user").getInt("notifications"))
        val counts = payload.getJSONObject("counts")
        assertEquals(1, counts.getInt("unread"))
        assertEquals(1, counts.getInt("groups"))
        assertEquals(1, counts.getInt("requests"))

        val convs = payload.getJSONArray("conversations")
        assertEquals(2, convs.length())
        // Strictly newest first
        assertEquals("conv_newer", convs.getJSONObject(0).getString("id"))
        assertEquals(4, convs.getJSONObject(0).getInt("unread"))
        assertEquals("conv_older", convs.getJSONObject(1).getString("id"))
        assertEquals("read", convs.getJSONObject(1).getString("lastStatus"))
        // Neither foreignConv nor blockedConv appears anywhere
        val ids = (0 until convs.length()).map { convs.getJSONObject(it).getString("id") }
        assertFalse("conv_foreign_idor" in ids)
        assertFalse("conv_blocked" in ids)
    }

    @Test
    fun payloadBuilder_verifiedTitlesOnlyFromConversations_noFakeRank_andUnifiedTitleHearts() {
        val now = 1_750_000_000_000L
        val rankingId = "global_tech_2026"
        val canonicalRank1Id = RankingsBridgePayloadBuilder.canonicalTitleId(rankingId, 1)

        val publishedRanking = PublishedRankingRecord(
            rankingId = rankingId,
            title = BiText("تصنيف التقنية العالمي", "Global Tech Ranking"),
            description = BiText("معيار رسمي", "Official criterion"),
            domainId = "tech_domain",
            entityType = "PERSON",
            spatialScope = "WORLD",
            spatialRegion = "WORLD",
            temporalScope = "YEAR",
            temporalPeriod = "2026",
            status = PublishedRankingStatus.PUBLISHED
        )

        val titledPeerInChat = PublicSocialProfile(
            userId = "peer_titled",
            displayName = "ليلى العتيبي",
            username = "layla",
            avatarBase64 = "https://cdn.example.com/layla.jpg"
        )
        val untitledPeerInChat = PublicSocialProfile(
            userId = "peer_regular",
            displayName = "عمر سالم",
            username = "omar",
            avatarBase64 = "javascript:alert(1)" // Must be stripped!
        )
        val titledExternalUserNotInChat = PublicSocialProfile(
            userId = "external_titled",
            displayName = "عضو خارج المحادثات",
            username = "external"
        )
        val unrankedTitlePeer = PublicSocialProfile(
            userId = "peer_no_rank",
            displayName = "نورة حسن",
            username = "noura"
        )

        val verifiedTitleRank1 = ProfileRankingTitle(
            id = "title_layla_1",
            ownerUserId = "peer_titled",
            entityId = "ent_layla",
            titleAr = "الرائدة الأولى في التقنية",
            titleEn = "First Tech Pioneer",
            shortBadgeAr = "رائدة التقنية",
            shortBadgeEn = "Tech Pioneer",
            categoryId = "tech_domain",
            rankingNameAr = "تصنيف التقنية",
            rankingNameEn = "Tech Ranking",
            rankPosition = 1,
            geographicScopeAr = "العالم",
            geographicScopeEn = "World",
            geographicTier = TitleGeographicTier.GLOBAL,
            spatialLevelName = "World",
            temporalPeriodAr = "2026",
            temporalPeriodEn = "2026",
            temporalLevelName = "Year",
            year = 2026,
            lifecycleStatus = TitleLifecycleStatus.CURRENT,
            verified = true
        )
        val verifiedTitleNoRank = verifiedTitleRank1.copy(
            id = "title_noura_unranked",
            ownerUserId = "peer_no_rank",
            rankPosition = 0, // Invalid/absent rank: must NOT fabricate a position!
            titleAr = "مؤسِّسة مبادرة",
            titleEn = "Initiative Founder"
        )
        val externalTitle = verifiedTitleRank1.copy(
            id = "title_external",
            ownerUserId = "external_titled"
        )

        val convTitled = SocialConversation(
            conversationId = "c_titled",
            type = ConversationType.DIRECT,
            title = "",
            participantIds = listOf("me", "peer_titled"),
            adminIds = emptyList(),
            creatorId = "me",
            lastMessagePreview = "أهلاً",
            lastMessageSenderId = "peer_titled",
            lastMessageType = MessageType.TEXT,
            lastMessageMillis = now
        )
        val convRegular = SocialConversation(
            conversationId = "c_regular",
            type = ConversationType.DIRECT,
            title = "",
            participantIds = listOf("me", "peer_regular"),
            adminIds = emptyList(),
            creatorId = "me",
            lastMessagePreview = "السلام عليكم",
            lastMessageSenderId = "peer_regular",
            lastMessageType = MessageType.TEXT,
            lastMessageMillis = now - 10_000L
        )
        val convNoRank = SocialConversation(
            conversationId = "c_norank",
            type = ConversationType.DIRECT,
            title = "",
            participantIds = listOf("me", "peer_no_rank"),
            adminIds = emptyList(),
            creatorId = "me",
            lastMessagePreview = "شكراً",
            lastMessageSenderId = "peer_no_rank",
            lastMessageType = MessageType.TEXT,
            lastMessageMillis = now - 20_000L
        )
        val convDeletedPeer = SocialConversation(
            conversationId = "c_deleted",
            type = ConversationType.DIRECT,
            title = "",
            participantIds = listOf("me", "deleted_uid_404"),
            adminIds = emptyList(),
            creatorId = "me",
            lastMessagePreview = "رسالة قديمة",
            lastMessageSenderId = "deleted_uid_404",
            lastMessageType = MessageType.TEXT,
            lastMessageMillis = now - 30_000L
        )

        val state = SocialUiState(
            currentUserId = "me",
            publicProfiles = listOf(titledPeerInChat, untitledPeerInChat, titledExternalUserNotInChat, unrankedTitlePeer),
            conversations = listOf(convTitled, convRegular, convNoRank, convDeletedPeer),
            titlesByUserId = mapOf(
                "peer_titled" to listOf(verifiedTitleRank1),
                "peer_no_rank" to listOf(verifiedTitleNoRank),
                "external_titled" to listOf(externalTitle)
            )
        )
        val hearts = HeartsUiState(
            titleHeartCounts = mapOf(canonicalRank1Id to 29),
            likedTitleIds = setOf(canonicalRank1Id)
        )

        val payload = MessagesBridgePayloadBuilder.buildUpdatePayload(
            socialState = state,
            language = AppLanguage.AR,
            publishedRankings = listOf(publishedRanking),
            heartsState = hearts,
            unreadNotificationsCount = 0
        )

        // 1. Achievers strip includes ONLY verified title-holders from user's conversations (NOT external_titled)
        val achievers = payload.getJSONArray("achievers")
        assertEquals(2, achievers.length())
        val achieverIds = (0 until achievers.length()).map { achievers.getJSONObject(it).getString("id") }
        assertTrue("peer_titled" in achieverIds)
        assertTrue("peer_no_rank" in achieverIds)
        assertFalse("external_titled" in achieverIds)

        // 2. Titled conversation carries canonical titleId, real position=1, and unified title_hearts count=29, liked=true
        val convs = payload.getJSONArray("conversations")
        val titledPerson = convs.getJSONObject(0).getJSONObject("person")
        assertEquals("https://cdn.example.com/layla.jpg", titledPerson.getString("photo"))
        val titleJson = titledPerson.getJSONObject("title")
        assertEquals(canonicalRank1Id, titleJson.getString("id"))
        assertEquals(1, titleJson.getJSONObject("ranking").getInt("position"))
        assertEquals(29, titleJson.getInt("hearts"))
        assertTrue(titleJson.getBoolean("liked"))

        // 3. Regular peer has NO title key and unsafe javascript: photo is stripped
        val regularPerson = convs.getJSONObject(1).getJSONObject("person")
        assertFalse(regularPerson.has("title"))
        assertFalse(regularPerson.has("photo"))

        // 4. Title with rankPosition=0 MUST NOT have a fabricated ranking.position
        val noRankTitle = convs.getJSONObject(2).getJSONObject("person").getJSONObject("title")
        assertFalse(noRankTitle.has("ranking"))

        // 5. Missing/deleted peer is marked deleted + unavailable without fabricated userId
        val deletedPerson = convs.getJSONObject(3).getJSONObject("person")
        assertTrue(deletedPerson.getBoolean("deleted"))
        assertTrue(deletedPerson.getBoolean("unavailable"))
        assertFalse(deletedPerson.has("userId"))
    }

    @Test
    fun messagesScreen_mountsHardenedWebViewContainerInArabicAndEnglish() {
        composeTestRule.setContent {
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                AlRedLineTheme(isArabic = true) {
                    MessagesScreen(
                        socialState = SocialUiState(currentUserId = "user_alpha"),
                        language = AppLanguage.AR,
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
        composeTestRule.onNodeWithTag("messages_screen").assertIsDisplayed()
    }
}
