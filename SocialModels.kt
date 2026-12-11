package com.example.model

enum class PrivacyAudience(val labelAr: String, val labelEn: String) {
    EVERYONE("الجميع", "Everyone"),
    FOLLOWERS("المتابِعون فقط", "Followers Only"),
    NOBODY("لا أحد", "Nobody")
}

enum class ConversationType {
    DIRECT,
    GROUP
}

enum class MessageType(val labelAr: String, val labelEn: String) {
    TEXT("نص", "Text"),
    IMAGE("صورة", "Photo"),
    VIDEO("فيديو", "Video"),
    VOICE("رسالة صوتية", "Voice Note"),
    FILE("ملف مرفق", "Attachment"),
    STICKER("ملصق", "Sticker"),
    LOCATION("موقع جغرافي", "Location"),
    SYSTEM("تنبيه نظام", "System")
}

enum class MessageDeliveryStatus {
    SENDING,
    SENT,
    DELIVERED,
    READ,
    FAILED
}

enum class MessageListFilter(val labelAr: String, val labelEn: String) {
    ALL("الكل", "All"),
    UNREAD("غير مقروءة", "Unread"),
    GROUPS("المجموعات", "Groups"),
    REQUESTS("طلبات المراسلة", "Requests"),
    ARCHIVED("المؤرشفة", "Archived")
}

enum class SocialPostType(val labelAr: String, val labelEn: String) {
    TEXT("منشور نصي", "Text"),
    PHOTO("صور", "Photo"),
    VIDEO("فيديو", "Video"),
    MIXED("منشور مختلط", "Mixed")
}

enum class PostReactionType(val emoji: String, val labelAr: String, val labelEn: String) {
    LIKE("👍", "إعجاب", "Like"),
    LOVE("❤️", "أحببته", "Love"),
    FIRE("🔥", "مذهل", "Fire"),
    CLAP("👏", "إنجاز رائع", "Applause"),
    INSIGHT("💡", "ملهم", "Insightful")
}

enum class PostVisibility(val labelAr: String, val labelEn: String) {
    PUBLIC("عام للجميع", "Public"),
    FOLLOWERS("المتابِعون فقط", "Followers Only")
}

enum class VideoPrivacy(val labelAr: String, val labelEn: String) {
    PUBLIC("عام", "Public"),
    FOLLOWERS("المتابِعون", "Followers"),
    PRIVATE("خاص بي", "Private")
}

/**
 * 5 Signature RED LINE REELS Feeds (Section 2.4).
 */
enum class RedLineVideoTab(val labelAr: String, val labelEn: String) {
    FOR_YOU("لك · For You", "For You"),
    FOLLOWING("المتابَعون", "Following"),
    TRENDING("الرائجة", "Trending"),
    LATEST("الأحدث", "Latest"),
    RANKED_CREATORS("أصحاب التصنيفات", "Ranked Creators")
}

enum class FollowTargetType {
    USER,
    ENTITY
}

enum class FollowStatus {
    ACTIVE,
    PENDING
}

enum class SocialNotificationType(val labelAr: String, val labelEn: String) {
    NEW_FOLLOWER("متابع جديد", "New Follower"),
    POST_LIKE("إعجاب بمنشور", "Post Like"),
    POST_COMMENT("تعليق على منشور", "Post Comment"),
    COMMENT_REPLY("رد على تعليق", "Comment Reply"),
    POST_SHARE("مشاركة منشور", "Post Share"),
    NEW_MESSAGE("رسالة جديدة", "New Message"),
    MESSAGE_REQUEST("طلب مراسلة جديد", "Message Request"),
    POST_MENTION("إشارة في منشور", "Post Mention"),
    COMMENT_MENTION("إشارة في تعليق", "Comment Mention"),
    NEW_VIDEO("فيديو جديد", "New Video"),
    ACHIEVEMENT_RANKING_UPDATE("تحديث إنجاز أو تصنيف", "Achievement & Ranking"),
    PROFILE_ENTITY_UPDATE("تحديث ملف أو كيان", "Profile & Entity"),
    TITLE_GRANTED("منح لقب تصنيفي موثّق", "Verified Title Granted"),
    RANKING_CHANGED("تحديث مركز التصنيف", "Ranking Status Changed"),
    STORY_REPLY("رد على قصتك", "Story Reply"),
    STORY_REACTION("تفاعل مع قصتك", "Story Reaction")
}

enum class ReportTargetType {
    POST,
    VIDEO,
    STORY,
    COMMENT,
    MESSAGE,
    USER
}

enum class ReportReasonCode(val labelAr: String, val labelEn: String) {
    SPAM("محتوى مزعج أو مكرر", "Spam or Duplicate"),
    HARASSMENT("تحرش أو إساءة", "Harassment or Abuse"),
    IMPERSONATION("انتحال شخصية أو كيان", "Impersonation"),
    PHISHING_LINK("رابط مشبوه أو احتيالي", "Suspicious / Phishing Link"),
    INAPPROPRIATE("محتوى غير لائق", "Inappropriate Content"),
    MISINFORMATION("معلومات مضللة", "Misinformation"),
    OTHER("سبب آخر", "Other")
}

// ==================== RED LINE STORIES MODELS (SECTION 4) ====================

enum class StoryMediaType(val labelAr: String, val labelEn: String) {
    IMAGE("صورة", "Photo"),
    VIDEO("فيديو", "Video"),
    TEXT_GRADIENT("نص بخلفية", "Text Card")
}

enum class StoryPrivacyMode(val labelAr: String, val labelEn: String) {
    EVERYONE("الجميع", "Everyone"),
    FOLLOWERS("المتابِعون", "Followers"),
    CLOSE_FOLLOWERS("المتابِعون المعتمدون", "Approved Close Followers"),
    SPECIFIC_USERS("أشخاص محددون", "Specific People"),
    HIDE_FROM_USERS("إخفاء عن أشخاص محددين", "Hide From Specific People")
}

data class SocialStory(
    val id: String,
    val authorId: String,
    val authorName: String,
    val authorAvatarBase64: String = "",
    val authorVerified: Boolean = false,
    val authorTopTitle: String = "",
    val showTitleBadge: Boolean = true,
    val mediaType: StoryMediaType = StoryMediaType.TEXT_GRADIENT,
    val mediaBase64: String = "",
    val videoUrl: String = "",
    val localFallbackPath: String = "",
    val captionText: String = "",
    val backgroundStyleId: String = "crimson_obsidian",
    val stickers: List<String> = emptyList(),
    val linkUrl: String = "",
    val linkLabel: String = "",
    val privacyMode: StoryPrivacyMode = StoryPrivacyMode.EVERYONE,
    val allowedUserIds: List<String> = emptyList(),
    val hiddenUserIds: List<String> = emptyList(),
    val viewedByUserIds: List<String> = emptyList(),
    val reactionsByUser: Map<String, String> = emptyMap(),
    val createdMillis: Long = System.currentTimeMillis(),
    val expiresAtMillis: Long = System.currentTimeMillis() + 24L * 60L * 60L * 1000L
) {
    fun isExpired(nowMillis: Long = System.currentTimeMillis()): Boolean = nowMillis >= expiresAtMillis
}

// ==================== VERIFIED RANKING TITLES & ACHIEVEMENT BADGES (SECTION 5 & 6) ====================

enum class TitleLifecycleStatus(val labelAr: String, val labelEn: String) {
    CURRENT("لقب حالي", "Current Title"),
    HISTORICAL("لقب تاريخي", "Historical Title"),
    SEASONAL("لقب موسمي", "Seasonal Title")
}

enum class TitleGeographicTier(val labelAr: String, val labelEn: String) {
    GLOBAL("عالمي", "Global"),
    REGIONAL("إقليمي", "Regional"),
    LOCAL("محلي", "Local")
}

enum class TitleVisualTier {
    GOLD_1ST,
    SILVER_2ND,
    BRONZE_3RD,
    CRIMSON_ELITE
}

/**
 * Real Ranking-Backed Verified Title bound directly to an AL RED LINE classification,
 * spatial scope, temporal period, and verified rank position.
 * Never a static image — tapping opens official details and jumps directly to the live ranking.
 */
data class ProfileRankingTitle(
    val id: String,
    val ownerUserId: String,
    val entityId: String,
    val titleAr: String,
    val titleEn: String,
    val shortBadgeAr: String,
    val shortBadgeEn: String,
    val categoryId: String,
    val rankingNameAr: String,
    val rankingNameEn: String,
    val rankPosition: Int,
    val geographicScopeAr: String,
    val geographicScopeEn: String,
    val geographicTier: TitleGeographicTier,
    val spatialLevelName: String,
    val temporalPeriodAr: String,
    val temporalPeriodEn: String,
    val temporalLevelName: String,
    val year: Int,
    val lifecycleStatus: TitleLifecycleStatus = TitleLifecycleStatus.CURRENT,
    val verified: Boolean = true,
    val verificationAuthorityAr: String = "لجنة توثيق AL RED LINE العالمية",
    val verificationAuthorityEn: String = "AL RED LINE Global Verification Council",
    val earnedAtMillis: Long = System.currentTimeMillis(),
    val supersededByNoteAr: String = "",
    val supersededByNoteEn: String = ""
) {
    val visualTier: TitleVisualTier
        get() = when (rankPosition) {
            1 -> TitleVisualTier.GOLD_1ST
            2 -> TitleVisualTier.SILVER_2ND
            3 -> TitleVisualTier.BRONZE_3RD
            else -> TitleVisualTier.CRIMSON_ELITE
        }

    val rankIconEmoji: String
        get() = when {
            rankPosition == 1 -> "🏆"
            rankPosition == 2 -> "🥈"
            rankPosition == 3 -> "🥉"
            geographicTier == TitleGeographicTier.GLOBAL -> "🌍"
            else -> "🏅"
        }

    val priorityScore: Int
        get() {
            val verifiedWeight = if (verified) 10_000 else 0
            val lifecycleWeight = when (lifecycleStatus) {
                TitleLifecycleStatus.CURRENT -> 3_000
                TitleLifecycleStatus.SEASONAL -> 2_000
                TitleLifecycleStatus.HISTORICAL -> 1_000
            }
            val geoWeight = when (geographicTier) {
                TitleGeographicTier.GLOBAL -> 900
                TitleGeographicTier.REGIONAL -> 600
                TitleGeographicTier.LOCAL -> 300
            }
            val rankWeight = (101 - rankPosition.coerceIn(1, 100)) * 5
            return verifiedWeight + lifecycleWeight + geoWeight + rankWeight
        }

    fun displayTitle(language: AppLanguage): String = if (language == AppLanguage.AR) titleAr else titleEn
    fun displayShortBadge(language: AppLanguage): String = if (language == AppLanguage.AR) shortBadgeAr else shortBadgeEn
    fun displayRankingName(language: AppLanguage): String = if (language == AppLanguage.AR) rankingNameAr else rankingNameEn
    fun displayScope(language: AppLanguage): String = if (language == AppLanguage.AR) geographicScopeAr else geographicScopeEn
    fun displayPeriod(language: AppLanguage): String = if (language == AppLanguage.AR) temporalPeriodAr else temporalPeriodEn
}

data class PublicSocialProfile(
    val userId: String,
    val displayName: String,
    val username: String = "",
    val realName: String = "",
    val showRealName: Boolean = false,
    val bio: String = "",
    val avatarBase64: String = "",
    val coverBase64: String = "",
    // Identity Verification (strictly separate from Ranking Titles per Section 7)
    val verified: Boolean = false,
    val verifiedLabel: String = "",
    val privateAccount: Boolean = false,
    val online: Boolean = true,
    val lastSeenMillis: Long = System.currentTimeMillis(),
    val linkedEntityId: String = "",
    val topAchievementSummary: String = "",
    val topRankingSummary: String = "",
    val showTitlesInPosts: Boolean = true,
    val showTitlesInStories: Boolean = true,
    val pinnedTitleIds: List<String> = emptyList(),
    val closeFollowerIds: List<String> = emptyList(),
    val interestCategories: List<String> = emptyList(),
    val privacyWhoCanMessage: PrivacyAudience = PrivacyAudience.EVERYONE,
    val privacyOnlineStatus: PrivacyAudience = PrivacyAudience.EVERYONE,
    val privacyLastSeen: PrivacyAudience = PrivacyAudience.EVERYONE,
    val privacyGroupAdd: PrivacyAudience = PrivacyAudience.FOLLOWERS,
    val allowMessageRequests: Boolean = true,
    val blockedUserIds: List<String> = emptyList(),
    val savedPostIds: List<String> = emptyList(),
    val savedVideoIds: List<String> = emptyList(),
    val followedEntityIds: List<String> = emptyList(),
    val notificationMutedTypes: List<String> = emptyList()
)

data class SocialConversation(
    val conversationId: String,
    val type: ConversationType,
    val title: String,
    val avatarBase64: String = "",
    val participantIds: List<String>,
    val adminIds: List<String>,
    val creatorId: String,
    val lastMessagePreview: String,
    val lastMessageSenderId: String,
    val lastMessageType: MessageType,
    val lastMessageMillis: Long,
    val unreadByUser: Map<String, Int> = emptyMap(),
    val pinnedByUserIds: List<String> = emptyList(),
    val archivedByUserIds: List<String> = emptyList(),
    val mutedByUserIds: List<String> = emptyList(),
    val typingUserIds: List<String> = emptyList(),
    val messageRequestPendingFor: List<String> = emptyList(),
    val pinnedMessageId: String = "",
    val pinnedMessagePreview: String = "",
    val encrypted: Boolean = true
)

data class SocialMessage(
    val id: String,
    val conversationId: String,
    val participantIds: List<String>,
    val senderId: String,
    val senderName: String,
    val type: MessageType,
    val bodyPlaintext: String,
    val bodyCiphertext: String,
    val encrypted: Boolean,
    val mediaBase64: String = "",
    val mediaUrl: String = "",
    val localFallbackPath: String = "",
    val fileName: String = "",
    val fileMimeType: String = "",
    val mediaDurationSec: Int = 0,
    val stickerId: String = "",
    val latitude: Double? = null,
    val longitude: Double? = null,
    val locationLabel: String = "",
    val replyToMessageId: String = "",
    val replyToPreview: String = "",
    val forwardedFromName: String = "",
    val deliveryStatus: MessageDeliveryStatus = MessageDeliveryStatus.SENT,
    val deliveredToUserIds: List<String> = emptyList(),
    val readByUserIds: List<String> = emptyList(),
    val isLocalPending: Boolean = false,
    val uploadProgress: Float? = null,
    val failureReason: String = "",
    val edited: Boolean = false,
    val deleted: Boolean = false,
    val createdMillis: Long = System.currentTimeMillis(),
    val updatedMillis: Long = System.currentTimeMillis()
) {
    /**
     * Resolves the real WhatsApp-grade 4-state delivery status (+ FAILED) from server receipts:
     * - FAILED: Local outbox write/upload failed and awaits retry
     * - SENDING: Local pending write (not yet confirmed by Firestore server)
     * - READ: All other participants in the conversation have opened & read the message
     * - DELIVERED: All other participants' devices have synced/received the message
     * - SENT: Confirmed persisted on Firestore server
     */
    fun effectiveDeliveryStatus(): MessageDeliveryStatus {
        if (deliveryStatus == MessageDeliveryStatus.FAILED) return MessageDeliveryStatus.FAILED
        if (deliveryStatus == MessageDeliveryStatus.SENDING || isLocalPending) return MessageDeliveryStatus.SENDING
        val otherRecipients = participantIds.filter { it.isNotBlank() && it != senderId }.distinct()
        if (otherRecipients.isNotEmpty()) {
            if (otherRecipients.all { it in readByUserIds }) return MessageDeliveryStatus.READ
            if (otherRecipients.all { it in deliveredToUserIds }) return MessageDeliveryStatus.DELIVERED
            // Backward compatibility for legacy direct messages written before deliveredToUserIds existed
            if (otherRecipients.size == 1 && deliveryStatus == MessageDeliveryStatus.READ && readByUserIds.any { it != senderId }) {
                return MessageDeliveryStatus.READ
            }
            if (otherRecipients.size == 1 && deliveryStatus == MessageDeliveryStatus.DELIVERED && deliveredToUserIds.any { it != senderId }) {
                return MessageDeliveryStatus.DELIVERED
            }
        }
        return MessageDeliveryStatus.SENT
    }
}

data class SocialPost(
    val id: String,
    val authorId: String,
    val authorName: String,
    val authorAvatarBase64: String = "",
    val authorVerified: Boolean = false,
    val postType: SocialPostType,
    val textBody: String,
    val imageBase64List: List<String> = emptyList(),
    val videoUrl: String = "",
    val localFallbackPath: String = "",
    val videoTitle: String = "",
    val videoCoverBase64: String = "",
    val videoDurationSec: Int = 0,
    val category: String = "",
    val hashtags: List<String> = emptyList(),
    val linkedEntityId: String = "",
    val likedByUserIds: List<String> = emptyList(),
    val reactionsByUser: Map<String, String> = emptyMap(),
    val commentsCount: Int = 0,
    val sharesCount: Int = 0,
    val viewsCount: Int = 0,
    val visibility: PostVisibility = PostVisibility.PUBLIC,
    val createdMillis: Long = System.currentTimeMillis()
)

data class SocialComment(
    val id: String,
    val parentId: String,
    val replyToCommentId: String = "",
    val authorId: String,
    val authorName: String,
    val authorVerified: Boolean = false,
    val text: String,
    val likedByUserIds: List<String> = emptyList(),
    val createdMillis: Long = System.currentTimeMillis()
)

data class RedLineVideoItem(
    val id: String,
    val creatorId: String,
    val creatorName: String,
    val creatorAvatarBase64: String = "",
    val creatorVerified: Boolean = false,
    val title: String,
    val description: String,
    val category: String,
    val hashtags: List<String> = emptyList(),
    val privacy: VideoPrivacy = VideoPrivacy.PUBLIC,
    val videoStreamUrl: String,
    val localFallbackPath: String = "",
    val coverBase64: String = "",
    val durationSec: Int = 0,
    val trimStartMs: Long = 0L,
    val trimEndMs: Long = 0L,
    val audioTrackTitle: String = "",
    val isVertical: Boolean = true,
    val qualityLabels: List<String> = listOf("Auto", "1080p", "720p", "480p"),
    val likedByUserIds: List<String> = emptyList(),
    val viewsCount: Int = 0,
    val commentsCount: Int = 0,
    val sharesCount: Int = 0,
    val watchTimeTotalSec: Long = 0L,
    val watchSessionsCount: Int = 0,
    val createdMillis: Long = System.currentTimeMillis()
)

data class SocialFollowEdge(
    val id: String,
    val followerId: String,
    val followerName: String,
    val targetId: String,
    val targetType: FollowTargetType,
    val targetName: String,
    val status: FollowStatus,
    val createdMillis: Long = System.currentTimeMillis()
)

data class SocialNotificationItem(
    val id: String,
    val recipientId: String,
    val actorId: String,
    val actorName: String,
    val type: SocialNotificationType,
    val titleAr: String,
    val titleEn: String,
    val bodyAr: String,
    val bodyEn: String,
    val targetRoute: String = "",
    val targetId: String = "",
    val read: Boolean = false,
    val createdMillis: Long = System.currentTimeMillis()
)
