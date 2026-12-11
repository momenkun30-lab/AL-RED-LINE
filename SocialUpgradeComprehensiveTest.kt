package com.example

import com.example.engine.MessageCryptoEngine
import com.example.engine.SocialSafetyGuard
import com.example.model.*
import com.example.viewmodel.SocialUiState
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * Comprehensive verification suite for the AL RED LINE Social Network & Communication Upgrade:
 * - AES-256-GCM direct message encryption & key isolation
 * - Anti-spam, phishing URL guard, file validation, 15m edit window, hashtag/mention extraction
 * - RED LINE VIDEO 6-tab sorting & blocked-user content isolation
 * - Follow graph counts, pending private follow requests, unread message & notification counters
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class SocialUpgradeComprehensiveTest {

    @Test
    fun messageCryptoEngine_encryptsAndDecryptsBilingualMessages_andIsolatesKeys() {
        val participants = listOf("user_alpha", "user_beta")
        val convId = SocialSafetyGuard.buildDirectConversationId("user_alpha", "user_beta")
        val reverseConvId = SocialSafetyGuard.buildDirectConversationId("user_beta", "user_alpha")
        assertEquals("Direct conversation ID must be deterministic regardless of order", convId, reverseConvId)

        val secretMessage = "مرحباً بك في AL RED LINE — رسالة مشفرة 100% 🔒"
        val cipher1 = MessageCryptoEngine.encrypt(secretMessage, convId, participants)
        val cipher2 = MessageCryptoEngine.encrypt(secretMessage, convId, participants)

        assertTrue("Ciphertext must carry AES-GCM version prefix", MessageCryptoEngine.isEncryptedPayload(cipher1))
        assertFalse("Ciphertext must never leak plaintext", cipher1.contains("AL RED LINE"))
        assertNotEquals("Random IV must produce distinct ciphertexts per encryption", cipher1, cipher2)

        val decrypted1 = MessageCryptoEngine.decrypt(cipher1, convId, participants)
        val decrypted2 = MessageCryptoEngine.decrypt(cipher2, convId, listOf("user_beta", "user_alpha"))
        assertEquals(secretMessage, decrypted1)
        assertEquals(secretMessage, decrypted2)

        // Wrong conversation key MUST NOT decrypt the message
        val wrongKeyAttempt = MessageCryptoEngine.decrypt(cipher1, "dm_other_1_other_2", listOf("other_1", "other_2"))
        assertNotEquals(secretMessage, wrongKeyAttempt)
    }

    @Test
    fun socialSafetyGuard_blocksPhishingSpamAndUnsafeFiles_andEnforcesEditWindow() {
        val user = "safety_tester_${System.nanoTime()}"

        // Normal clean post passes
        val clean = SocialSafetyGuard.checkContentSafety(user, "post", "إنجاز جديد رائع #التكنولوجيا @saad")
        assertTrue("Clean content should pass safety check", clean.allowed)

        // Duplicate immediate spam is rejected
        val dup = SocialSafetyGuard.checkContentSafety(user, "post", "إنجاز جديد رائع #التكنولوجيا @saad")
        assertFalse("Immediate duplicate post should be blocked by anti-spam guard", dup.allowed)

        // Phishing / suspicious links are blocked
        val phishing = SocialSafetyGuard.checkContentSafety(user, "msg", "Claim prize now at https://bit.ly/free-nitro")
        assertFalse("Suspicious phishing link should be blocked", phishing.allowed)

        // Rate limit enforcement
        val spammer = "rate_limit_tester_${System.nanoTime()}"
        assertTrue(SocialSafetyGuard.checkContentSafety(spammer, "fast_action", "msg 1", maxPerMinute = 2).allowed)
        assertTrue(SocialSafetyGuard.checkContentSafety(spammer, "fast_action", "msg 2", maxPerMinute = 2).allowed)
        assertFalse(SocialSafetyGuard.checkContentSafety(spammer, "fast_action", "msg 3", maxPerMinute = 2).allowed)

        // 15-minute edit window
        val now = 1_750_000_000_000L
        assertTrue("Message within 14m must be editable", SocialSafetyGuard.canEditMessage(now - 14 * 60_000L, now))
        assertFalse("Message older than 16m must NOT be editable", SocialSafetyGuard.canEditMessage(now - 16 * 60_000L, now))

        // Attachment file safety validation
        assertTrue("PDF under 20MB should be allowed", SocialSafetyGuard.validateAttachmentFile("certificate.pdf", 2 * 1024 * 1024L).allowed)
        assertFalse("APK executable must be blocked", SocialSafetyGuard.validateAttachmentFile("trojan.apk", 500_000L).allowed)
        assertFalse("DEX executable must be blocked", SocialSafetyGuard.validateAttachmentFile("classes.dex", 100_000L).allowed)
        assertFalse("Oversized 25MB file must be blocked", SocialSafetyGuard.validateAttachmentFile("huge.zip", 25 * 1024 * 1024L).allowed)

        // Bilingual hashtag and mention extraction
        val tags = SocialSafetyGuard.extractHashtags("أفضل إنجاز #التصنيف_العالمي #ALRedLine2026")
        assertTrue(tags.contains("التصنيف_العالمي"))
        assertTrue(tags.contains("ALRedLine2026"))

        val mentions = SocialSafetyGuard.extractMentions("تهانينا @Saad_CEO و @LinaK على المركز الأول")
        assertTrue(mentions.contains("Saad_CEO"))
        assertTrue(mentions.contains("LinaK"))
    }

    @Test
    fun socialUiState_filtersBlockedUsers_sorts6VideoTabs_andComputesSocialGraphCounts() {
        val myProfile = PublicSocialProfile(
            userId = "u_me",
            displayName = "Me",
            blockedUserIds = listOf("u_blocked")
        )
        val posts = listOf(
            SocialPost(
                id = "p1",
                authorId = "u_friend",
                authorName = "Friend",
                postType = SocialPostType.TEXT,
                textBody = "Hello AL RED LINE"
            ),
            SocialPost(
                id = "p2",
                authorId = "u_blocked",
                authorName = "Blocked",
                postType = SocialPostType.TEXT,
                textBody = "Spam"
            )
        )
        val videos = listOf(
            RedLineVideoItem(
                id = "v_old_viral",
                creatorId = "u_creator1",
                creatorName = "Creator 1",
                creatorVerified = true,
                title = "Viral Video",
                description = "Global rankings showcase",
                category = "Global",
                videoStreamUrl = "https://example.com/v1.mp4",
                viewsCount = 5000,
                likedByUserIds = listOf("a", "b", "c"),
                commentsCount = 40,
                sharesCount = 15,
                createdMillis = 1000L
            ),
            RedLineVideoItem(
                id = "v_newest",
                creatorId = "u_friend",
                creatorName = "Friend",
                creatorVerified = false,
                title = "Fresh Upload",
                description = "New highlight",
                category = "Tech",
                videoStreamUrl = "https://example.com/v2.mp4",
                viewsCount = 200,
                likedByUserIds = listOf("a", "b", "c", "d", "e", "f", "g", "h", "i", "j"),
                commentsCount = 100,
                sharesCount = 50,
                createdMillis = 9000L
            ),
            RedLineVideoItem(
                id = "v_blocked",
                creatorId = "u_blocked",
                creatorName = "Blocked",
                title = "Hidden Blocked Video",
                description = "Blocked",
                category = "General",
                videoStreamUrl = "https://example.com/v3.mp4",
                viewsCount = 99999,
                createdMillis = 99999L
            )
        )
        val edges = listOf(
            SocialFollowEdge(
                id = "e1",
                followerId = "u_me",
                followerName = "Me",
                targetId = "u_friend",
                targetType = FollowTargetType.USER,
                targetName = "Friend",
                status = FollowStatus.ACTIVE
            ),
            SocialFollowEdge(
                id = "e2",
                followerId = "u_fan",
                followerName = "Fan",
                targetId = "u_me",
                targetType = FollowTargetType.USER,
                targetName = "Me",
                status = FollowStatus.ACTIVE
            ),
            SocialFollowEdge(
                id = "e3",
                followerId = "u_pending_fan",
                followerName = "Pending Fan",
                targetId = "u_me",
                targetType = FollowTargetType.USER,
                targetName = "Me",
                status = FollowStatus.PENDING
            ),
            SocialFollowEdge(
                id = "e4",
                followerId = "u_me",
                followerName = "Me",
                targetId = "ent_technova_corp",
                targetType = FollowTargetType.ENTITY,
                targetName = "TechNova Corp",
                status = FollowStatus.ACTIVE
            )
        )
        val conversations = listOf(
            SocialConversation(
                conversationId = "c1",
                type = ConversationType.DIRECT,
                title = "Friend",
                participantIds = listOf("u_me", "u_friend"),
                adminIds = listOf("u_me"),
                creatorId = "u_me",
                lastMessagePreview = "Hi",
                lastMessageSenderId = "u_friend",
                lastMessageType = MessageType.TEXT,
                lastMessageMillis = 5000L,
                unreadByUser = mapOf("u_me" to 3),
                archivedByUserIds = emptyList()
            ),
            SocialConversation(
                conversationId = "c2",
                type = ConversationType.GROUP,
                title = "Archived Group",
                participantIds = listOf("u_me", "u_friend"),
                adminIds = listOf("u_me"),
                creatorId = "u_me",
                lastMessagePreview = "Old",
                lastMessageSenderId = "u_friend",
                lastMessageType = MessageType.TEXT,
                lastMessageMillis = 2000L,
                unreadByUser = mapOf("u_me" to 5),
                archivedByUserIds = listOf("u_me")
            )
        )
        val notifications = listOf(
            SocialNotificationItem(
                id = "n1",
                recipientId = "u_me",
                actorId = "u_friend",
                actorName = "Friend",
                type = SocialNotificationType.NEW_MESSAGE,
                titleAr = "رسالة جديدة",
                titleEn = "New Message",
                bodyAr = "مرحباً",
                bodyEn = "Hi",
                read = false
            ),
            SocialNotificationItem(
                id = "n2",
                recipientId = "u_me",
                actorId = "u_fan",
                actorName = "Fan",
                type = SocialNotificationType.NEW_FOLLOWER,
                titleAr = "متابع جديد",
                titleEn = "New Follower",
                bodyAr = "بدأ بمتابعتك",
                bodyEn = "Started following you",
                read = true
            ),
            SocialNotificationItem(
                id = "n3",
                recipientId = "u_me",
                actorId = "u_creator1",
                actorName = "Creator 1",
                type = SocialNotificationType.NEW_VIDEO,
                titleAr = "فيديو جديد",
                titleEn = "New Video",
                bodyAr = "شاهد الآن",
                bodyEn = "Watch now",
                read = false
            )
        )

        val verifiedCreatorTitle = com.example.engine.RankingTitleSyncEngine.grantVerifiedRankingTitle(
            ownerUserId = "u_creator1",
            entityId = "ent_alex_falco",
            categoryId = "games",
            rankingNameAr = "أفضل 100 لاعب",
            rankingNameEn = "Top 100 Players",
            rankPosition = 1,
            geographicScopeAr = "العالم",
            geographicScopeEn = "World",
            geographicTier = TitleGeographicTier.GLOBAL,
            spatialLevelName = "WORLD",
            temporalPeriodAr = "عام 2026",
            temporalPeriodEn = "Year 2026",
            temporalLevelName = "YEAR",
            year = 2026
        )

        val state = SocialUiState(
            currentUserId = "u_me",
            myProfile = myProfile,
            posts = posts,
            videos = videos,
            titlesByUserId = mapOf("u_creator1" to listOf(verifiedCreatorTitle)),
            followEdges = edges,
            conversations = conversations,
            notifications = notifications
        )

        // Blocked users hidden across posts & videos
        assertEquals(1, state.visiblePosts.size)
        assertEquals("p1", state.visiblePosts.first().id)
        assertEquals(2, state.visibleVideos.size)
        assertFalse(state.visibleVideos.any { it.creatorId == "u_blocked" })

        // RED LINE REELS 5-tab sorting & filtering
        assertEquals("v_newest", state.filteredVideosFor(RedLineVideoTab.LATEST).first().id)
        assertEquals(listOf("v_newest"), state.filteredVideosFor(RedLineVideoTab.FOLLOWING).map { it.id })
        assertEquals(listOf("v_old_viral"), state.filteredVideosFor(RedLineVideoTab.RANKED_CREATORS).map { it.id })
        assertTrue(state.filteredVideosFor(RedLineVideoTab.TRENDING).isNotEmpty())
        assertTrue(state.filteredVideosFor(RedLineVideoTab.FOR_YOU).isNotEmpty())

        // Follow graph & badge counts
        assertEquals(1, state.followersCountOf("u_me"))
        assertEquals(2, state.followingCountOf("u_me")) // 1 user + 1 entity
        assertTrue(state.isFollowingUser("u_friend"))
        assertTrue(state.isFollowingEntity("ent_technova_corp"))
        assertEquals(1, state.incomingFollowRequests.size)
        assertEquals(3, state.unreadMessagesCount) // excludes archived c2
        assertEquals(2, state.unreadNotificationsCount)
    }
}
