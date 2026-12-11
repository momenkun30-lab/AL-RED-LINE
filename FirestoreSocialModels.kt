package com.example.data.firebase

import androidx.annotation.Keep
import com.example.engine.MessageCryptoEngine
import com.example.model.*
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties

@Keep
@IgnoreExtraProperties
data class FirestorePublicProfileDoc(
    @DocumentId val id: String = "",
    val userId: String = "",
    val displayName: String = "",
    val username: String = "",
    val realName: String = "",
    val showRealName: Boolean = false,
    val bio: String = "",
    val avatarBase64: String = "",
    val coverBase64: String = "",
    val verified: Boolean = false,
    val verifiedLabel: String = "",
    val privateAccount: Boolean = false,
    val online: Boolean = false,
    val lastSeenAt: Timestamp? = null,
    val linkedEntityId: String = "",
    val topAchievementSummary: String = "",
    val topRankingSummary: String = "",
    val showTitlesInPosts: Boolean = true,
    val showTitlesInStories: Boolean = true,
    val pinnedTitleIds: List<String> = emptyList(),
    val closeFollowerIds: List<String> = emptyList(),
    val interestCategories: List<String> = emptyList(),
    val privacyWhoCanMessage: String = "EVERYONE",
    val privacyOnlineStatus: String = "EVERYONE",
    val privacyLastSeen: String = "EVERYONE",
    val privacyGroupAdd: String = "FOLLOWERS",
    val allowMessageRequests: Boolean = true,
    val blockedUserIds: List<String> = emptyList(),
    val savedPostIds: List<String> = emptyList(),
    val savedVideoIds: List<String> = emptyList(),
    val followedEntityIds: List<String> = emptyList(),
    val notificationMutedTypes: List<String> = emptyList(),
    val createdAt: Timestamp? = null,
    val updatedAt: Timestamp? = null
) {
    fun toDomain(): PublicSocialProfile = PublicSocialProfile(
        userId = userId.ifBlank { id },
        displayName = displayName.ifBlank { "Member" },
        username = username,
        realName = realName,
        showRealName = showRealName,
        bio = bio,
        avatarBase64 = avatarBase64,
        coverBase64 = coverBase64,
        verified = verified,
        verifiedLabel = verifiedLabel,
        privateAccount = privateAccount,
        online = online,
        lastSeenMillis = lastSeenAt?.toDate()?.time ?: System.currentTimeMillis(),
        linkedEntityId = linkedEntityId,
        topAchievementSummary = topAchievementSummary,
        topRankingSummary = topRankingSummary,
        showTitlesInPosts = showTitlesInPosts,
        showTitlesInStories = showTitlesInStories,
        pinnedTitleIds = pinnedTitleIds,
        closeFollowerIds = closeFollowerIds,
        interestCategories = interestCategories,
        privacyWhoCanMessage = runCatching { PrivacyAudience.valueOf(privacyWhoCanMessage) }.getOrDefault(PrivacyAudience.EVERYONE),
        privacyOnlineStatus = runCatching { PrivacyAudience.valueOf(privacyOnlineStatus) }.getOrDefault(PrivacyAudience.EVERYONE),
        privacyLastSeen = runCatching { PrivacyAudience.valueOf(privacyLastSeen) }.getOrDefault(PrivacyAudience.EVERYONE),
        privacyGroupAdd = runCatching { PrivacyAudience.valueOf(privacyGroupAdd) }.getOrDefault(PrivacyAudience.FOLLOWERS),
        allowMessageRequests = allowMessageRequests,
        blockedUserIds = blockedUserIds,
        savedPostIds = savedPostIds,
        savedVideoIds = savedVideoIds,
        followedEntityIds = followedEntityIds,
        notificationMutedTypes = notificationMutedTypes
    )
}

@Keep
@IgnoreExtraProperties
data class FirestoreConversationDoc(
    @DocumentId val id: String = "",
    val conversationId: String = "",
    val type: String = "DIRECT",
    val title: String = "",
    val avatarBase64: String = "",
    val participantIds: List<String> = emptyList(),
    val adminIds: List<String> = emptyList(),
    val creatorId: String = "",
    val lastMessagePreview: String = "",
    val lastMessageSenderId: String = "",
    val lastMessageType: String = "TEXT",
    val lastMessageAt: Timestamp? = null,
    val unreadByUser: Map<String, Long> = emptyMap(),
    val pinnedByUserIds: List<String> = emptyList(),
    val archivedByUserIds: List<String> = emptyList(),
    val mutedByUserIds: List<String> = emptyList(),
    val typingUserIds: List<String> = emptyList(),
    val messageRequestPendingFor: List<String> = emptyList(),
    val pinnedMessageId: String = "",
    val pinnedMessagePreview: String = "",
    val encrypted: Boolean = true,
    val createdAt: Timestamp? = null,
    val updatedAt: Timestamp? = null
) {
    fun toDomain(): SocialConversation = SocialConversation(
        conversationId = conversationId.ifBlank { id },
        type = runCatching { ConversationType.valueOf(type) }.getOrDefault(ConversationType.DIRECT),
        title = title,
        avatarBase64 = avatarBase64,
        participantIds = participantIds,
        adminIds = adminIds,
        creatorId = creatorId,
        lastMessagePreview = lastMessagePreview,
        lastMessageSenderId = lastMessageSenderId,
        lastMessageType = runCatching { MessageType.valueOf(lastMessageType) }.getOrDefault(MessageType.TEXT),
        lastMessageMillis = lastMessageAt?.toDate()?.time ?: updatedAt?.toDate()?.time ?: System.currentTimeMillis(),
        unreadByUser = unreadByUser.mapValues { it.value.toInt() },
        pinnedByUserIds = pinnedByUserIds,
        archivedByUserIds = archivedByUserIds,
        mutedByUserIds = mutedByUserIds,
        typingUserIds = typingUserIds,
        messageRequestPendingFor = messageRequestPendingFor,
        pinnedMessageId = pinnedMessageId,
        pinnedMessagePreview = pinnedMessagePreview,
        encrypted = encrypted
    )
}

@Keep
@IgnoreExtraProperties
data class FirestoreMessageDoc(
    @DocumentId val id: String = "",
    val conversationId: String = "",
    val participantIds: List<String> = emptyList(),
    val senderId: String = "",
    val senderName: String = "",
    val type: String = "TEXT",
    val bodyCiphertext: String = "",
    val encrypted: Boolean = true,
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
    val deliveryStatus: String = "SENT",
    val deliveredToUserIds: List<String> = emptyList(),
    val readByUserIds: List<String> = emptyList(),
    val edited: Boolean = false,
    val deleted: Boolean = false,
    val createdAt: Timestamp? = null,
    val updatedAt: Timestamp? = null
) {
    fun toDomain(hasPendingWrites: Boolean = false): SocialMessage {
        val plain = if (deleted) {
            ""
        } else if (encrypted && MessageCryptoEngine.isEncryptedPayload(bodyCiphertext)) {
            MessageCryptoEngine.decrypt(bodyCiphertext, conversationId, participantIds)
        } else {
            bodyCiphertext
        }
        val parsedStatus = runCatching { MessageDeliveryStatus.valueOf(deliveryStatus) }
            .getOrDefault(MessageDeliveryStatus.SENT)
        val rawMessage = SocialMessage(
            id = id,
            conversationId = conversationId,
            participantIds = participantIds,
            senderId = senderId,
            senderName = senderName,
            type = runCatching { MessageType.valueOf(type) }.getOrDefault(MessageType.TEXT),
            bodyPlaintext = plain,
            bodyCiphertext = bodyCiphertext,
            encrypted = encrypted,
            mediaBase64 = mediaBase64,
            mediaUrl = mediaUrl,
            localFallbackPath = localFallbackPath,
            fileName = fileName,
            fileMimeType = fileMimeType,
            mediaDurationSec = mediaDurationSec,
            stickerId = stickerId,
            latitude = latitude,
            longitude = longitude,
            locationLabel = locationLabel,
            replyToMessageId = replyToMessageId,
            replyToPreview = replyToPreview,
            forwardedFromName = forwardedFromName,
            deliveryStatus = if (hasPendingWrites) MessageDeliveryStatus.SENDING else parsedStatus,
            deliveredToUserIds = deliveredToUserIds,
            readByUserIds = readByUserIds,
            isLocalPending = hasPendingWrites,
            edited = edited,
            deleted = deleted,
            createdMillis = createdAt?.toDate()?.time ?: System.currentTimeMillis(),
            updatedMillis = updatedAt?.toDate()?.time ?: System.currentTimeMillis()
        )
        return rawMessage.copy(deliveryStatus = rawMessage.effectiveDeliveryStatus())
    }
}

@Keep
@IgnoreExtraProperties
data class FirestoreSocialPostDoc(
    @DocumentId val id: String = "",
    val authorId: String = "",
    val authorName: String = "",
    val authorAvatarBase64: String = "",
    val authorVerified: Boolean = false,
    val postType: String = "TEXT",
    val textBody: String = "",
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
    val visibility: String = "PUBLIC",
    val createdAt: Timestamp? = null,
    val updatedAt: Timestamp? = null
) {
    fun toDomain(): SocialPost = SocialPost(
        id = id,
        authorId = authorId,
        authorName = authorName,
        authorAvatarBase64 = authorAvatarBase64,
        authorVerified = authorVerified,
        postType = runCatching { SocialPostType.valueOf(postType) }.getOrDefault(SocialPostType.TEXT),
        textBody = textBody,
        imageBase64List = imageBase64List,
        videoUrl = videoUrl,
        localFallbackPath = localFallbackPath,
        videoTitle = videoTitle,
        videoCoverBase64 = videoCoverBase64,
        videoDurationSec = videoDurationSec,
        category = category,
        hashtags = hashtags,
        linkedEntityId = linkedEntityId,
        likedByUserIds = likedByUserIds,
        reactionsByUser = reactionsByUser,
        commentsCount = commentsCount,
        sharesCount = sharesCount,
        viewsCount = viewsCount,
        visibility = runCatching { PostVisibility.valueOf(visibility) }.getOrDefault(PostVisibility.PUBLIC),
        createdMillis = createdAt?.toDate()?.time ?: System.currentTimeMillis()
    )
}

@Keep
@IgnoreExtraProperties
data class FirestoreSocialCommentDoc(
    @DocumentId val id: String = "",
    val parentId: String = "",
    val replyToCommentId: String = "",
    val authorId: String = "",
    val authorName: String = "",
    val authorVerified: Boolean = false,
    val text: String = "",
    val likedByUserIds: List<String> = emptyList(),
    val createdAt: Timestamp? = null,
    val updatedAt: Timestamp? = null
) {
    fun toDomain(): SocialComment = SocialComment(
        id = id,
        parentId = parentId,
        replyToCommentId = replyToCommentId,
        authorId = authorId,
        authorName = authorName,
        authorVerified = authorVerified,
        text = text,
        likedByUserIds = likedByUserIds,
        createdMillis = createdAt?.toDate()?.time ?: System.currentTimeMillis()
    )
}

@Keep
@IgnoreExtraProperties
data class FirestoreSocialVideoDoc(
    @DocumentId val id: String = "",
    val creatorId: String = "",
    val creatorName: String = "",
    val creatorAvatarBase64: String = "",
    val creatorVerified: Boolean = false,
    val title: String = "",
    val description: String = "",
    val category: String = "",
    val hashtags: List<String> = emptyList(),
    val privacy: String = "PUBLIC",
    val videoStreamUrl: String = "",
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
    val createdAt: Timestamp? = null,
    val updatedAt: Timestamp? = null
) {
    fun toDomain(): RedLineVideoItem = RedLineVideoItem(
        id = id,
        creatorId = creatorId,
        creatorName = creatorName,
        creatorAvatarBase64 = creatorAvatarBase64,
        creatorVerified = creatorVerified,
        title = title,
        description = description,
        category = category,
        hashtags = hashtags,
        privacy = runCatching { VideoPrivacy.valueOf(privacy) }.getOrDefault(VideoPrivacy.PUBLIC),
        videoStreamUrl = videoStreamUrl,
        localFallbackPath = localFallbackPath,
        coverBase64 = coverBase64,
        durationSec = durationSec,
        trimStartMs = trimStartMs,
        trimEndMs = trimEndMs,
        audioTrackTitle = audioTrackTitle,
        isVertical = isVertical,
        qualityLabels = qualityLabels.ifEmpty { listOf("Auto", "1080p", "720p", "480p") },
        likedByUserIds = likedByUserIds,
        viewsCount = viewsCount,
        commentsCount = commentsCount,
        sharesCount = sharesCount,
        watchTimeTotalSec = watchTimeTotalSec,
        watchSessionsCount = watchSessionsCount,
        createdMillis = createdAt?.toDate()?.time ?: System.currentTimeMillis()
    )
}

@Keep
@IgnoreExtraProperties
data class FirestoreSocialStoryDoc(
    @DocumentId val id: String = "",
    val authorId: String = "",
    val authorName: String = "",
    val authorAvatarBase64: String = "",
    val authorVerified: Boolean = false,
    val authorTopTitle: String = "",
    val showTitleBadge: Boolean = true,
    val mediaType: String = "TEXT_GRADIENT",
    val mediaBase64: String = "",
    val videoUrl: String = "",
    val localFallbackPath: String = "",
    val captionText: String = "",
    val backgroundStyleId: String = "crimson_obsidian",
    val stickers: List<String> = emptyList(),
    val linkUrl: String = "",
    val linkLabel: String = "",
    val privacyMode: String = "EVERYONE",
    val allowedUserIds: List<String> = emptyList(),
    val hiddenUserIds: List<String> = emptyList(),
    val viewedByUserIds: List<String> = emptyList(),
    val reactionsByUser: Map<String, String> = emptyMap(),
    val expiresAtMillis: Long = 0L,
    val createdAt: Timestamp? = null,
    val updatedAt: Timestamp? = null
) {
    fun toDomain(): SocialStory {
        val created = createdAt?.toDate()?.time ?: System.currentTimeMillis()
        val expiry = if (expiresAtMillis > 0L) expiresAtMillis else created + 24L * 60L * 60L * 1000L
        return SocialStory(
            id = id,
            authorId = authorId,
            authorName = authorName,
            authorAvatarBase64 = authorAvatarBase64,
            authorVerified = authorVerified,
            authorTopTitle = authorTopTitle,
            showTitleBadge = showTitleBadge,
            mediaType = runCatching { StoryMediaType.valueOf(mediaType) }.getOrDefault(StoryMediaType.TEXT_GRADIENT),
            mediaBase64 = mediaBase64,
            videoUrl = videoUrl,
            localFallbackPath = localFallbackPath,
            captionText = captionText,
            backgroundStyleId = backgroundStyleId.ifBlank { "crimson_obsidian" },
            stickers = stickers,
            linkUrl = linkUrl,
            linkLabel = linkLabel,
            privacyMode = runCatching { StoryPrivacyMode.valueOf(privacyMode) }.getOrDefault(StoryPrivacyMode.EVERYONE),
            allowedUserIds = allowedUserIds,
            hiddenUserIds = hiddenUserIds,
            viewedByUserIds = viewedByUserIds,
            reactionsByUser = reactionsByUser,
            createdMillis = created,
            expiresAtMillis = expiry
        )
    }
}

@Keep
@IgnoreExtraProperties
data class FirestoreSocialFollowDoc(
    @DocumentId val id: String = "",
    val followerId: String = "",
    val followerName: String = "",
    val targetId: String = "",
    val targetType: String = "USER",
    val targetName: String = "",
    val status: String = "ACTIVE",
    val createdAt: Timestamp? = null,
    val updatedAt: Timestamp? = null
) {
    fun toDomain(): SocialFollowEdge = SocialFollowEdge(
        id = id,
        followerId = followerId,
        followerName = followerName,
        targetId = targetId,
        targetType = runCatching { FollowTargetType.valueOf(targetType) }.getOrDefault(FollowTargetType.USER),
        targetName = targetName,
        status = runCatching { FollowStatus.valueOf(status) }.getOrDefault(FollowStatus.ACTIVE),
        createdMillis = createdAt?.toDate()?.time ?: System.currentTimeMillis()
    )
}

@Keep
@IgnoreExtraProperties
data class FirestoreSocialNotificationDoc(
    @DocumentId val id: String = "",
    val recipientId: String = "",
    val actorId: String = "",
    val actorName: String = "",
    val type: String = "NEW_FOLLOWER",
    val titleAr: String = "",
    val titleEn: String = "",
    val bodyAr: String = "",
    val bodyEn: String = "",
    val targetRoute: String = "",
    val targetId: String = "",
    val read: Boolean = false,
    val createdAt: Timestamp? = null,
    val updatedAt: Timestamp? = null
) {
    fun toDomain(): SocialNotificationItem = SocialNotificationItem(
        id = id,
        recipientId = recipientId,
        actorId = actorId,
        actorName = actorName,
        type = runCatching { SocialNotificationType.valueOf(type) }.getOrDefault(SocialNotificationType.NEW_FOLLOWER),
        titleAr = titleAr,
        titleEn = titleEn,
        bodyAr = bodyAr,
        bodyEn = bodyEn,
        targetRoute = targetRoute,
        targetId = targetId,
        read = read,
        createdMillis = createdAt?.toDate()?.time ?: System.currentTimeMillis()
    )
}
