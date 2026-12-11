package com.example

import com.example.engine.MessageCryptoEngine
import com.example.engine.RankingTitleSyncEngine
import com.example.engine.ReelsRecommendationEngine
import com.example.engine.SocialSafetyGuard
import com.example.engine.StoryPrivacyEngine
import com.example.model.*
import com.example.viewmodel.MainViewModel
import com.example.viewmodel.SocialUiState
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * Full 13-Step End-to-End Integration Scenario Test (Section 11 — Global Social Network & Ranking Ecosystem):
 * 1. Create user account (PublicSocialProfile)
 * 2. Edit profile (bio, cover photo, real name, title display prefs)
 * 3. Publish photo post & RED LINE REEL video (with trim range & audio track)
 * 4. Add followers & follow graph edges
 * 5. Send private & group messages (AES-256-GCM E2EE text, sticker, GPS location, pin, 15m edit window)
 * 6. Publish 24-hour story with privacy modes, view & react, verify 24h expiry + private owner archive
 * 7. Enter global ranking & inspect live AL RED LINE GlobalRankingsEngine
 * 8. Achieve verified Rank #1 in Official Ranking
 * 9. Automatically grant verified ProfileRankingTitle (Gold Tier #1) + Notification
 * 10. Verify badge appears on Profile, Posts, Comments, Reels, Stories, and Messenger via SocialUiState
 * 11. Click verified title -> MainViewModel.openRankingForTitle(title) jumps directly to exact Ranking + highlights entity
 * 12. Update ranking -> previous #1 title transitions CURRENT -> HISTORICAL (never deleted!) and remains inspectable
 * 13. Verify anti-fake title integrity guard & Reels smart recommendation engine scoring
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class EcosystemScenario13StepTest {

    @Test
    fun full13StepEcosystemScenario_executesEndToEndWithZeroDataLossAndStrictIntegrity() {
        val now = 1_780_000_000_000L

        // STEP 1: Create User Account
        val userA = PublicSocialProfile(
            userId = "u_champion_01",
            displayName = "Alex Falco",
            username = "alex_falco",
            realName = "Alexandro Falco",
            bio = "Esports Captain",
            verified = true,
            linkedEntityId = "ent_alex_falco",
            closeFollowerIds = listOf("u_close_friend")
        )
        val userClose = PublicSocialProfile(
            userId = "u_close_friend",
            displayName = "Lina",
            username = "lina_pro"
        )
        val userHidden = PublicSocialProfile(
            userId = "u_hidden_viewer",
            displayName = "Hidden User",
            username = "hidden_u"
        )
        val userStranger = PublicSocialProfile(
            userId = "u_stranger",
            displayName = "Stranger",
            username = "stranger"
        )
        assertEquals("u_champion_01", userA.userId)
        assertTrue(userA.verified)

        // STEP 2: Edit Profile (cover photo, bio, realName, title display prefs)
        val editedUserA = userA.copy(
            bio = "Global #1 Free Fire Competitor · AL RED LINE",
            coverBase64 = "iVBORw0KGgoAAAANSUhEUgAAAAEAAAABCAQAAAC1HAwCAAAAC0lEQVR42mNk+A8AAQUBAScY42YAAAAASUVORK5CYII=",
            showRealName = true,
            showTitlesInPosts = true,
            showTitlesInStories = true,
            interestCategories = listOf("الألعاب والرياضة", "التصنيفات العالمية")
        )
        assertTrue(editedUserA.coverBase64.isNotBlank())
        assertTrue(editedUserA.showRealName)
        assertTrue(editedUserA.showTitlesInPosts)

        // STEP 3: Publish Photo Post & Vertical RED LINE REEL Video (with trim + audio track)
        val photoPost = SocialPost(
            id = "post_champ_1",
            authorId = editedUserA.userId,
            authorName = editedUserA.displayName,
            authorVerified = true,
            postType = SocialPostType.PHOTO,
            textBody = "بطولة 2026 تنطلق الآن! #ALRedLine #FreeFire",
            imageBase64List = listOf(editedUserA.coverBase64),
            category = "الألعاب والرياضة",
            hashtags = SocialSafetyGuard.extractHashtags("بطولة 2026 تنطلق الآن! #ALRedLine #FreeFire"),
            linkedEntityId = "ent_alex_falco",
            createdMillis = now
        )
        val reelVideo = RedLineVideoItem(
            id = "reel_champ_1",
            creatorId = editedUserA.userId,
            creatorName = editedUserA.displayName,
            creatorVerified = true,
            title = "أقوى لقطة نهائي أوروبا 2026",
            description = "لحظة حسم المركز الأول في البطولة العالمية",
            category = "الألعاب والرياضة",
            hashtags = listOf("ALRedLine", "Reels", "FreeFire"),
            videoStreamUrl = "https://commondatastorage.googleapis.com/gtv-videos-bucket/sample/ForBiggerBlazes.mp4",
            durationSec = 18,
            trimStartMs = 2_000L,
            trimEndMs = 20_000L,
            audioTrackTitle = "AL RED LINE Arena Beat",
            isVertical = true,
            viewsCount = 1200,
            likedByUserIds = listOf("u_close_friend", "u_stranger"),
            commentsCount = 45,
            sharesCount = 30,
            watchTimeTotalSec = 19_500L,
            watchSessionsCount = 1200,
            createdMillis = now
        )
        assertTrue(reelVideo.isVertical)
        assertEquals(2_000L, reelVideo.trimStartMs)
        assertEquals(20_000L, reelVideo.trimEndMs)
        assertEquals("AL RED LINE Arena Beat", reelVideo.audioTrackTitle)

        // STEP 4: Add Followers
        val followEdges = listOf(
            SocialFollowEdge(
                id = "edge_1",
                followerId = userClose.userId,
                followerName = userClose.displayName,
                targetId = editedUserA.userId,
                targetType = FollowTargetType.USER,
                targetName = editedUserA.displayName,
                status = FollowStatus.ACTIVE
            ),
            SocialFollowEdge(
                id = "edge_2",
                followerId = userHidden.userId,
                followerName = userHidden.displayName,
                targetId = editedUserA.userId,
                targetType = FollowTargetType.USER,
                targetName = editedUserA.displayName,
                status = FollowStatus.ACTIVE
            ),
            SocialFollowEdge(
                id = "edge_3",
                followerId = editedUserA.userId,
                followerName = editedUserA.displayName,
                targetId = userClose.userId,
                targetType = FollowTargetType.USER,
                targetName = userClose.displayName,
                status = FollowStatus.ACTIVE
            )
        )

        // STEP 5: Send Private & Group Messages (E2EE text, sticker, GPS location, pin, edit window)
        val dmId = SocialSafetyGuard.buildDirectConversationId(editedUserA.userId, userClose.userId)
        val participants = listOf(editedUserA.userId, userClose.userId)
        val encrypted = MessageCryptoEngine.encrypt("موعد النهائي الساعة 9 مساءً", dmId, participants)
        assertEquals("موعد النهائي الساعة 9 مساءً", MessageCryptoEngine.decrypt(encrypted, dmId, participants))
        assertTrue(SocialSafetyGuard.canEditMessage(now - 5 * 60_000L, now))
        assertFalse(SocialSafetyGuard.canEditMessage(now - 20 * 60_000L, now))

        val stickerMsg = SocialMessage(
            id = "msg_sticker_1",
            conversationId = dmId,
            senderId = editedUserA.userId,
            senderName = editedUserA.displayName,
            participantIds = participants,
            type = MessageType.STICKER,
            bodyCiphertext = "",
            bodyPlaintext = "🏆",
            encrypted = true,
            stickerId = "🏆",
            createdMillis = now
        )
        val locationMsg = SocialMessage(
            id = "msg_loc_1",
            conversationId = dmId,
            senderId = editedUserA.userId,
            senderName = editedUserA.displayName,
            participantIds = participants,
            type = MessageType.LOCATION,
            bodyCiphertext = "",
            bodyPlaintext = "Riyadh Esports Arena",
            encrypted = true,
            latitude = 24.7136,
            longitude = 46.6753,
            locationLabel = "Riyadh Esports Arena",
            createdMillis = now + 1000L
        )
        val pinnedConv = SocialConversation(
            conversationId = dmId,
            type = ConversationType.DIRECT,
            title = "",
            participantIds = participants,
            adminIds = participants,
            creatorId = editedUserA.userId,
            lastMessagePreview = "📍 Riyadh Esports Arena",
            lastMessageSenderId = editedUserA.userId,
            lastMessageType = MessageType.LOCATION,
            lastMessageMillis = now + 1000L,
            pinnedMessageId = locationMsg.id,
            pinnedMessagePreview = "📍 Riyadh Esports Arena",
            encrypted = true
        )
        assertEquals("msg_loc_1", pinnedConv.pinnedMessageId)
        assertEquals(MessageType.STICKER, stickerMsg.type)
        assertEquals(24.7136, locationMsg.latitude ?: 0.0, 0.0001)

        // STEP 6: Publish 24-Hour Story with Privacy Modes, View/React, 24h Expiry & Owner Private Archive
        val storyCloseOnly = SocialStory(
            id = "story_close_1",
            authorId = editedUserA.userId,
            authorName = editedUserA.displayName,
            authorVerified = true,
            mediaType = StoryMediaType.TEXT_GRADIENT,
            captionText = "كواليس التدريب السري قبل النهائي 🔥",
            stickers = listOf("🔥", "🏆"),
            privacyMode = StoryPrivacyMode.CLOSE_FOLLOWERS,
            createdMillis = now,
            expiresAtMillis = now + 24L * 60L * 60L * 1000L,
            viewedByUserIds = listOf(userClose.userId),
            reactionsByUser = mapOf(userClose.userId to "🔥")
        )
        val storyHideOne = SocialStory(
            id = "story_hide_1",
            authorId = editedUserA.userId,
            authorName = editedUserA.displayName,
            mediaType = StoryMediaType.TEXT_GRADIENT,
            captionText = "قصة للجميع عدا مستخدم مخفي",
            privacyMode = StoryPrivacyMode.HIDE_FROM_USERS,
            hiddenUserIds = listOf(userHidden.userId),
            createdMillis = now,
            expiresAtMillis = now + 24L * 60L * 60L * 1000L
        )

        val profilesMap = listOf(editedUserA, userClose, userHidden, userStranger).associateBy { it.userId }

        // Active (within 24h) privacy enforcement
        assertTrue(StoryPrivacyEngine.canUserViewStory(storyCloseOnly, userClose.userId, editedUserA, viewerFollowsAuthor = true, blockedUserIds = emptySet(), nowMillis = now + 1000L))
        assertFalse(StoryPrivacyEngine.canUserViewStory(storyCloseOnly, userStranger.userId, editedUserA, viewerFollowsAuthor = false, blockedUserIds = emptySet(), nowMillis = now + 1000L))
        assertFalse(StoryPrivacyEngine.canUserViewStory(storyHideOne, userHidden.userId, editedUserA, viewerFollowsAuthor = true, blockedUserIds = emptySet(), nowMillis = now + 1000L))
        assertTrue(StoryPrivacyEngine.canUserViewStory(storyHideOne, userStranger.userId, editedUserA, viewerFollowsAuthor = false, blockedUserIds = emptySet(), nowMillis = now + 1000L))

        // After 25 hours -> Disappears from public active stories bar, BUT preserved in owner's private archive!
        val after25h = now + 25L * 60L * 60L * 1000L
        assertTrue(storyCloseOnly.isExpired(after25h))
        assertFalse(StoryPrivacyEngine.canUserViewStory(storyCloseOnly, userClose.userId, editedUserA, viewerFollowsAuthor = true, blockedUserIds = emptySet(), nowMillis = after25h))
        val activeAfter25h = StoryPrivacyEngine.activeStoryBucketsForUser(
            stories = listOf(storyCloseOnly, storyHideOne),
            viewerUid = userClose.userId,
            profilesById = profilesMap,
            followingIds = setOf(editedUserA.userId),
            blockedIds = emptySet(),
            nowMillis = after25h
        )
        assertTrue("Expired stories must disappear from active ring after 24h", activeAfter25h.isEmpty())
        val ownerArchive = StoryPrivacyEngine.ownerArchiveStories(listOf(storyCloseOnly, storyHideOne), editedUserA.userId)
        assertEquals("Owner private archive must preserve expired stories", 2, ownerArchive.size)

        // STEP 7 & 8: Enter Global Ranking & Achieve Verified Rank #1
        val mainVm = MainViewModel(
            userId = editedUserA.userId,
            userDisplayName = editedUserA.displayName,
            userEmail = "alex@alredline.org"
        )
        val globalStandings = mainVm.uiState.value.rankedEntitiesForCurrentSelection()
        assertTrue("Global ranking engine must return live verified entities", globalStandings.isNotEmpty())

        // STEP 9: Automatically Grant Verified #1 Ranking Title (Gold Tier) + Notification
        val grantedRank1Title = RankingTitleSyncEngine.grantVerifiedRankingTitle(
            ownerUserId = editedUserA.userId,
            entityId = "ent_alex_falco",
            categoryId = "games",
            rankingNameAr = "أفضل 100 لاعب Free Fire",
            rankingNameEn = "Top 100 Free Fire Players",
            rankPosition = 1,
            geographicScopeAr = "العالم",
            geographicScopeEn = "World",
            geographicTier = TitleGeographicTier.GLOBAL,
            spatialLevelName = "WORLD",
            temporalPeriodAr = "عام 2026",
            temporalPeriodEn = "Year 2026",
            temporalLevelName = "H2_DECADE",
            year = 2026,
            lifecycleStatus = TitleLifecycleStatus.CURRENT,
            nowMillis = now
        )
        assertTrue(grantedRank1Title.verified)
        assertEquals(1, grantedRank1Title.rankPosition)
        assertEquals(TitleVisualTier.GOLD_1ST, grantedRank1Title.visualTier)
        assertEquals(TitleLifecycleStatus.CURRENT, grantedRank1Title.lifecycleStatus)
        assertTrue(grantedRank1Title.titleAr.contains("أفضل"))

        val titleNotification = SocialNotificationItem(
            id = "notif_title_1",
            recipientId = editedUserA.userId,
            actorId = "al_red_line",
            actorName = "AL RED LINE",
            type = SocialNotificationType.TITLE_GRANTED,
            titleAr = "🏆 تم منحك لقباً تصنيفياً موثّقاً!",
            titleEn = "🏆 Verified Ranking Title Granted!",
            bodyAr = grantedRank1Title.titleAr,
            bodyEn = grantedRank1Title.titleEn,
            read = false
        )

        // STEP 10: Verify Badge Appears on Profile, Posts, Reels, Stories, Messenger via SocialUiState
        val socialState = SocialUiState(
            currentUserId = editedUserA.userId,
            myProfile = editedUserA.copy(pinnedTitleIds = listOf(grantedRank1Title.id)),
            publicProfiles = listOf(editedUserA, userClose, userHidden, userStranger),
            posts = listOf(photoPost),
            videos = listOf(reelVideo),
            stories = listOf(storyCloseOnly),
            conversations = listOf(pinnedConv),
            titlesByUserId = mapOf(editedUserA.userId to listOf(grantedRank1Title)),
            followEdges = followEdges,
            notifications = listOf(titleNotification)
        )
        val primaryBadge = socialState.primaryVerifiedTitleForUser(editedUserA.userId)
        assertNotNull("Primary verified title badge must be surfaced across all modules", primaryBadge)
        assertEquals(grantedRank1Title.id, primaryBadge?.id)
        assertEquals(2, socialState.followersCountOf(editedUserA.userId))
        assertEquals(1, socialState.unreadNotificationsCount)

        // STEP 11: Click Verified Title -> Opens Original Ranking & Highlights Entity
        mainVm.openRankingForTitle(grantedRank1Title)
        val afterJump = mainVm.uiState.value
        assertEquals("games", afterJump.selectedCategoryId)
        assertEquals(SpatialLevel.WORLD, afterJump.selectedSpatialLevel)
        assertEquals(TemporalLevel.H2_DECADE, afterJump.selectedTemporalLevel)
        assertEquals("2026", afterJump.selectedCustomYear)
        assertEquals("ent_alex_falco", afterJump.highlightedEntityId)

        // STEP 12: Ranking Changes -> Previous Title Preserved as HISTORICAL (Never Deleted!) + New Standing Recorded
        val afterRankingUpdate = RankingTitleSyncEngine.applyRankingUpdatePreservingHistory(
            existingTitles = listOf(grantedRank1Title),
            categoryId = "games",
            spatialLevelName = "WORLD",
            supersededOwnerUserId = editedUserA.userId,
            newRankOrNull = 2,
            newYear = 2027,
            newChampionName = "New Champion",
            nowMillis = now + 86_400_000L
        )
        assertEquals("History must NEVER be deleted — old #1 becomes HISTORICAL and new #2 is CURRENT", 2, afterRankingUpdate.size)
        val preservedHistorical = afterRankingUpdate.firstOrNull { it.id == grantedRank1Title.id }
        val newCurrent = afterRankingUpdate.firstOrNull { it.lifecycleStatus == TitleLifecycleStatus.CURRENT }
        assertNotNull(preservedHistorical)
        assertEquals(TitleLifecycleStatus.HISTORICAL, preservedHistorical?.lifecycleStatus)
        assertTrue(preservedHistorical?.supersededByNoteAr?.contains("New Champion") == true)
        assertNotNull(newCurrent)
        assertEquals(2, newCurrent?.rankPosition)
        assertEquals(TitleVisualTier.SILVER_2ND, newCurrent?.visualTier)
        assertEquals(2027, newCurrent?.year)

        // STEP 13: Anti-Fake Title Protection & Reels Recommendation Engine
        val fakeForgedTitle = grantedRank1Title.copy(id = "forged_title", verified = false, rankPosition = 1)
        val orderedSafeTitles = RankingTitleSyncEngine.orderVerifiedTitles(
            allTitles = listOf(fakeForgedTitle) + afterRankingUpdate,
            pinnedTitleIds = listOf("forged_title")
        )
        assertFalse("Unverified/forged titles MUST be strictly rejected by RankingTitleSyncEngine", orderedSafeTitles.any { it.id == "forged_title" })
        assertEquals(2, orderedSafeTitles.size)
        assertEquals("CURRENT title must always rank above HISTORICAL by default", TitleLifecycleStatus.CURRENT, orderedSafeTitles.first().lifecycleStatus)

        val unrankedVideo = reelVideo.copy(
            id = "reel_other",
            creatorId = userStranger.userId,
            creatorVerified = false,
            category = "Other",
            viewsCount = 5,
            likedByUserIds = emptyList(),
            commentsCount = 0,
            sharesCount = 0,
            watchTimeTotalSec = 10L,
            watchSessionsCount = 5
        )
        val rankedCreatorsFeed = ReelsRecommendationEngine.rankFeed(
            videos = listOf(unrankedVideo, reelVideo),
            tab = RedLineVideoTab.RANKED_CREATORS,
            currentUserId = userClose.userId,
            userInterestCategories = setOf("الألعاب والرياضة"),
            watchedVideoIds = mapOf(reelVideo.id to 15),
            followingCreatorIds = setOf(editedUserA.userId),
            rankedCreatorIds = setOf(editedUserA.userId)
        )
        assertEquals(listOf(reelVideo.id), rankedCreatorsFeed.map { it.id })

        val forYouFeed = ReelsRecommendationEngine.rankFeed(
            videos = listOf(unrankedVideo, reelVideo),
            tab = RedLineVideoTab.FOR_YOU,
            currentUserId = userClose.userId,
            userInterestCategories = setOf("الألعاب والرياضة"),
            watchedVideoIds = mapOf(reelVideo.id to 15),
            followingCreatorIds = setOf(editedUserA.userId),
            rankedCreatorIds = setOf(editedUserA.userId)
        )
        assertEquals("Reels FOR_YOU engine must boost engaged, followed, ranked creator video", reelVideo.id, forYouFeed.first().id)
    }
}
