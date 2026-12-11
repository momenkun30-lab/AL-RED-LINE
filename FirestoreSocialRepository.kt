package com.example.data.firebase

import com.example.engine.MessageCryptoEngine
import com.example.model.ConversationType
import com.example.model.FollowStatus
import com.example.model.FollowTargetType
import com.example.model.MessageDeliveryStatus
import com.example.model.MessageType
import com.example.model.PostReactionType
import com.example.model.PostVisibility
import com.example.model.PrivacyAudience
import com.example.model.PublicSocialProfile
import com.example.model.RedLineVideoItem
import com.example.model.ReportReasonCode
import com.example.model.ReportTargetType
import com.example.model.SocialComment
import com.example.model.SocialConversation
import com.example.model.SocialFollowEdge
import com.example.model.SocialMessage
import com.example.model.SocialNotificationItem
import com.example.model.SocialNotificationType
import com.example.model.SocialPost
import com.example.model.SocialPostType
import com.example.model.SocialStory
import com.example.model.StoryMediaType
import com.example.model.StoryPrivacyMode
import com.example.model.VideoPrivacy
import android.content.Context
import android.util.Log
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.MetadataChanges
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.SetOptions
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import java.util.Date
import java.util.UUID

/**
 * Cloud-backed real-time repository for AL RED LINE Social Network, Encrypted Private & Group
 * Messaging, Community Posts, RED LINE VIDEO, Follow Graph, 12-Type Notifications Center,
 * and Moderation Reports.
 */
class FirestoreSocialRepository private constructor(
    dbLazy: Lazy<FirebaseFirestore>
) {
    constructor(db: FirebaseFirestore) : this(lazyOf(db))
    constructor(context: Context) : this(lazy { createAppFirestore(context.applicationContext) })

    private val db: FirebaseFirestore by dbLazy
    private fun publicProfilesCol() = db.collection("public_profiles")
    private fun conversationsCol() = db.collection("conversations")
    private fun messagesCol(conversationId: String) =
        conversationsCol().document(conversationId).collection("messages")
    private fun postsCol() = db.collection("social_posts")
    private fun postCommentsCol(postId: String) =
        postsCol().document(postId).collection("comments")
    private fun videosCol() = db.collection("social_videos")
    private fun videoCommentsCol(videoId: String) =
        videosCol().document(videoId).collection("comments")
    private fun storiesCol() = db.collection("social_stories")
    private fun followsCol() = db.collection("social_follows")
    private fun notificationsCol(userId: String) =
        db.collection("user_notifications").document(userId).collection("items")
    private fun moderationReportsCol() = db.collection("moderation_reports")

    private fun safeNonEmpty(raw: String, fallback: String, maxLen: Int): String =
        raw.trim().ifBlank { fallback }.take(maxLen)

    private fun safePublicProfileFromSnapshot(doc: DocumentSnapshot): PublicSocialProfile? {
        if (!doc.exists()) return null
        val typed = runCatching {
            doc.toObject(FirestorePublicProfileDoc::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)?.toDomain()
        }.getOrNull()
        if (typed != null) return typed
        val raw = doc.data ?: return null
        val uid = (raw["userId"] as? String)?.trim().orEmpty().ifBlank { doc.id }
        val name = (raw["displayName"] as? String)?.trim().orEmpty().ifBlank { "Member" }
        val username = (raw["username"] as? String)?.trim().orEmpty().ifBlank { "member_${uid.take(6)}" }
        fun parseAudience(key: String, fallback: PrivacyAudience): PrivacyAudience =
            (raw[key] as? String)?.let { runCatching { PrivacyAudience.valueOf(it) }.getOrNull() } ?: fallback
        fun parseStringList(key: String): List<String> =
            (raw[key] as? List<*>)?.mapNotNull { it as? String } ?: emptyList()
        return PublicSocialProfile(
            userId = uid,
            displayName = name,
            username = username,
            realName = (raw["realName"] as? String).orEmpty(),
            showRealName = raw["showRealName"] as? Boolean ?: false,
            bio = (raw["bio"] as? String).orEmpty(),
            avatarBase64 = (raw["avatarBase64"] as? String).orEmpty(),
            coverBase64 = (raw["coverBase64"] as? String).orEmpty(),
            verified = raw["verified"] as? Boolean ?: false,
            verifiedLabel = (raw["verifiedLabel"] as? String).orEmpty(),
            privateAccount = raw["privateAccount"] as? Boolean ?: false,
            online = raw["online"] as? Boolean ?: false,
            lastSeenMillis = (raw["lastSeenAt"] as? Timestamp)?.toDate()?.time ?: System.currentTimeMillis(),
            linkedEntityId = (raw["linkedEntityId"] as? String).orEmpty(),
            topAchievementSummary = (raw["topAchievementSummary"] as? String).orEmpty(),
            topRankingSummary = (raw["topRankingSummary"] as? String).orEmpty(),
            showTitlesInPosts = raw["showTitlesInPosts"] as? Boolean ?: true,
            showTitlesInStories = raw["showTitlesInStories"] as? Boolean ?: true,
            pinnedTitleIds = parseStringList("pinnedTitleIds"),
            closeFollowerIds = parseStringList("closeFollowerIds"),
            interestCategories = parseStringList("interestCategories"),
            privacyWhoCanMessage = parseAudience("privacyWhoCanMessage", PrivacyAudience.EVERYONE),
            privacyOnlineStatus = parseAudience("privacyOnlineStatus", PrivacyAudience.EVERYONE),
            privacyLastSeen = parseAudience("privacyLastSeen", PrivacyAudience.EVERYONE),
            privacyGroupAdd = parseAudience("privacyGroupAdd", PrivacyAudience.FOLLOWERS),
            allowMessageRequests = raw["allowMessageRequests"] as? Boolean ?: true,
            blockedUserIds = parseStringList("blockedUserIds"),
            savedPostIds = parseStringList("savedPostIds"),
            savedVideoIds = parseStringList("savedVideoIds"),
            followedEntityIds = parseStringList("followedEntityIds"),
            notificationMutedTypes = parseStringList("notificationMutedTypes")
        )
    }

    private fun safeConversationFromSnapshot(doc: DocumentSnapshot): SocialConversation? {
        if (!doc.exists()) return null
        val typed = runCatching {
            doc.toObject(FirestoreConversationDoc::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)?.toDomain()
        }.getOrNull()
        if (typed != null) return typed
        val raw = doc.data ?: return null
        fun parseStringList(key: String): List<String> =
            (raw[key] as? List<*>)?.mapNotNull { it as? String } ?: emptyList()
        val unreadRaw = (raw["unreadByUser"] as? Map<*, *>)?.entries
            ?.mapNotNull { (k, v) ->
                val uid = k as? String ?: return@mapNotNull null
                val count = (v as? Number)?.toInt() ?: 0
                uid to count
            }
            ?.toMap()
            ?: emptyMap()
        return SocialConversation(
            conversationId = (raw["conversationId"] as? String)?.ifBlank { doc.id } ?: doc.id,
            type = (raw["type"] as? String)?.let { runCatching { ConversationType.valueOf(it) }.getOrNull() } ?: ConversationType.DIRECT,
            title = (raw["title"] as? String).orEmpty(),
            avatarBase64 = (raw["avatarBase64"] as? String).orEmpty(),
            participantIds = parseStringList("participantIds"),
            adminIds = parseStringList("adminIds"),
            creatorId = (raw["creatorId"] as? String).orEmpty(),
            lastMessagePreview = (raw["lastMessagePreview"] as? String).orEmpty(),
            lastMessageSenderId = (raw["lastMessageSenderId"] as? String).orEmpty(),
            lastMessageType = (raw["lastMessageType"] as? String)?.let { runCatching { MessageType.valueOf(it) }.getOrNull() } ?: MessageType.TEXT,
            lastMessageMillis = (raw["lastMessageAt"] as? Timestamp)?.toDate()?.time
                ?: (raw["updatedAt"] as? Timestamp)?.toDate()?.time
                ?: System.currentTimeMillis(),
            unreadByUser = unreadRaw,
            pinnedByUserIds = parseStringList("pinnedByUserIds"),
            archivedByUserIds = parseStringList("archivedByUserIds"),
            mutedByUserIds = parseStringList("mutedByUserIds"),
            typingUserIds = parseStringList("typingUserIds"),
            messageRequestPendingFor = parseStringList("messageRequestPendingFor"),
            pinnedMessageId = (raw["pinnedMessageId"] as? String).orEmpty(),
            pinnedMessagePreview = (raw["pinnedMessagePreview"] as? String).orEmpty(),
            encrypted = raw["encrypted"] as? Boolean ?: true
        )
    }

    // ==================== 1. PUBLIC PROFILES & PRIVACY ====================

    fun observePublicProfiles(): Flow<List<PublicSocialProfile>> =
        publicProfilesCol().snapshots()
            .map { snap ->
                snap.documents.mapNotNull { doc ->
                    safePublicProfileFromSnapshot(doc)
                }.sortedByDescending { it.online }
            }
            .catch { error ->
                if (error is CancellationException) throw error
                Log.e("FirestoreSocialRepo", "observePublicProfiles failed", error)
                if (error is Exception) {
                    handleFirestoreError(error, OperationType.LIST, "public_profiles")
                }
            }

    suspend fun ensurePublicProfile(
        userId: String,
        displayName: String,
        bio: String,
        linkedEntityId: String = "",
        topAchievementSummary: String = "",
        topRankingSummary: String = ""
    ): Result<Unit> = runCatching {
        val cleanUid = userId.trim()
        require(cleanUid.isNotBlank()) { "INVALID_USER_ID" }
        val docRef = publicProfilesCol().document(cleanUid)
        val snap = docRef.get().await()
        val requiredKeys = listOf(
            "userId", "displayName", "username", "bio", "avatarBase64", "verified", "verifiedLabel",
            "privateAccount", "online", "lastSeenAt", "linkedEntityId", "topAchievementSummary",
            "topRankingSummary", "privacyWhoCanMessage", "privacyOnlineStatus", "privacyLastSeen",
            "privacyGroupAdd", "allowMessageRequests", "blockedUserIds", "savedPostIds",
            "savedVideoIds", "followedEntityIds", "notificationMutedTypes", "createdAt", "updatedAt"
        )
        val cleanUsernameFallback = displayName.lowercase().replace(Regex("[^a-z0-9_]"), "")
            .ifBlank { "member_${cleanUid.take(6)}" }
        val resolvedDisplayName = safeNonEmpty(
            displayName,
            snap.getString("displayName").orEmpty().ifBlank { "AL RED LINE Member" },
            120
        )

        if (!snap.exists()) {
            val payload = mapOf(
                "userId" to cleanUid,
                "displayName" to resolvedDisplayName,
                "username" to cleanUsernameFallback.take(64),
                "realName" to "",
                "showRealName" to false,
                "bio" to bio.take(400),
                "avatarBase64" to "",
                "coverBase64" to "",
                "verified" to false,
                "verifiedLabel" to "",
                "privateAccount" to false,
                "online" to true,
                "lastSeenAt" to FieldValue.serverTimestamp(),
                "linkedEntityId" to linkedEntityId.take(128),
                "topAchievementSummary" to topAchievementSummary.take(220),
                "topRankingSummary" to topRankingSummary.take(220),
                "showTitlesInPosts" to true,
                "showTitlesInStories" to true,
                "pinnedTitleIds" to emptyList<String>(),
                "closeFollowerIds" to emptyList<String>(),
                "interestCategories" to emptyList<String>(),
                "privacyWhoCanMessage" to PrivacyAudience.EVERYONE.name,
                "privacyOnlineStatus" to PrivacyAudience.EVERYONE.name,
                "privacyLastSeen" to PrivacyAudience.EVERYONE.name,
                "privacyGroupAdd" to PrivacyAudience.FOLLOWERS.name,
                "allowMessageRequests" to true,
                "blockedUserIds" to emptyList<String>(),
                "savedPostIds" to emptyList<String>(),
                "savedVideoIds" to emptyList<String>(),
                "followedEntityIds" to emptyList<String>(),
                "notificationMutedTypes" to emptyList<String>(),
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            docRef.set(payload).await()
        } else {
            val existingData = snap.data.orEmpty()
            val isIncomplete = requiredKeys.any { key -> !existingData.containsKey(key) || existingData[key] == null }
            if (isIncomplete) {
                val repairedPayload = mutableMapOf<String, Any>(
                    "userId" to cleanUid,
                    "displayName" to resolvedDisplayName,
                    "username" to (existingData["username"] as? String)?.take(64)?.ifBlank { cleanUsernameFallback.take(64) }
                        .orEmpty().ifBlank { cleanUsernameFallback.take(64) },
                    "bio" to if (bio.isNotBlank()) bio.trim().take(400) else (existingData["bio"] as? String).orEmpty().take(400),
                    "avatarBase64" to (existingData["avatarBase64"] as? String).orEmpty().take(350000),
                    "verified" to (existingData["verified"] as? Boolean ?: false),
                    "verifiedLabel" to (existingData["verifiedLabel"] as? String).orEmpty().take(80),
                    "privateAccount" to (existingData["privateAccount"] as? Boolean ?: false),
                    "online" to true,
                    "lastSeenAt" to FieldValue.serverTimestamp(),
                    "linkedEntityId" to linkedEntityId.ifBlank { (existingData["linkedEntityId"] as? String).orEmpty() }.take(128),
                    "topAchievementSummary" to topAchievementSummary.ifBlank { (existingData["topAchievementSummary"] as? String).orEmpty() }.take(220),
                    "topRankingSummary" to topRankingSummary.ifBlank { (existingData["topRankingSummary"] as? String).orEmpty() }.take(220),
                    "privacyWhoCanMessage" to ((existingData["privacyWhoCanMessage"] as? String)?.takeIf { it in PrivacyAudience.entries.map { p -> p.name } } ?: PrivacyAudience.EVERYONE.name),
                    "privacyOnlineStatus" to ((existingData["privacyOnlineStatus"] as? String)?.takeIf { it in PrivacyAudience.entries.map { p -> p.name } } ?: PrivacyAudience.EVERYONE.name),
                    "privacyLastSeen" to ((existingData["privacyLastSeen"] as? String)?.takeIf { it in PrivacyAudience.entries.map { p -> p.name } } ?: PrivacyAudience.EVERYONE.name),
                    "privacyGroupAdd" to ((existingData["privacyGroupAdd"] as? String)?.takeIf { it in PrivacyAudience.entries.map { p -> p.name } } ?: PrivacyAudience.FOLLOWERS.name),
                    "allowMessageRequests" to (existingData["allowMessageRequests"] as? Boolean ?: true),
                    "blockedUserIds" to ((existingData["blockedUserIds"] as? List<*>)?.mapNotNull { it as? String } ?: emptyList()),
                    "savedPostIds" to ((existingData["savedPostIds"] as? List<*>)?.mapNotNull { it as? String } ?: emptyList()),
                    "savedVideoIds" to ((existingData["savedVideoIds"] as? List<*>)?.mapNotNull { it as? String } ?: emptyList()),
                    "followedEntityIds" to ((existingData["followedEntityIds"] as? List<*>)?.mapNotNull { it as? String } ?: emptyList()),
                    "notificationMutedTypes" to ((existingData["notificationMutedTypes"] as? List<*>)?.mapNotNull { it as? String } ?: emptyList()),
                    "createdAt" to (existingData["createdAt"] as? Timestamp ?: FieldValue.serverTimestamp()),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                docRef.set(repairedPayload, SetOptions.merge()).await()
            } else {
                val updates = mutableMapOf<String, Any>(
                    "displayName" to resolvedDisplayName,
                    "online" to true,
                    "lastSeenAt" to FieldValue.serverTimestamp(),
                    "linkedEntityId" to linkedEntityId.take(128),
                    "topAchievementSummary" to topAchievementSummary.take(220),
                    "topRankingSummary" to topRankingSummary.take(220),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                if (bio.isNotBlank()) {
                    updates["bio"] = bio.trim().take(400)
                }
                docRef.update(updates).await()
            }
        }
        Unit
    }.onFailure {
        if (it is CancellationException) throw it
        Log.e("FirestoreSocialRepo", "ensurePublicProfile failed for $userId", it)
        if (it is Exception) {
            handleFirestoreError(it, OperationType.WRITE, "public_profiles/$userId")
        }
    }

    suspend fun updateMySocialProfile(userId: String, updates: Map<String, Any>): Result<Unit> = runCatching {
        val safeUpdates = updates.toMutableMap().apply {
            remove("verified")
            remove("verifiedLabel")
            remove("userId")
            remove("createdAt")
            this["updatedAt"] = FieldValue.serverTimestamp()
        }
        publicProfilesCol().document(userId).update(safeUpdates).await()
        Unit
    }.onFailure { if (it is CancellationException) throw it }

    suspend fun updatePresence(userId: String, online: Boolean): Result<Unit> = runCatching {
        if (userId.isBlank()) return@runCatching
        publicProfilesCol().document(userId).update(
            mapOf(
                "online" to online,
                "lastSeenAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
        ).await()
        Unit
    }.onFailure { if (it is CancellationException) throw it }

    suspend fun fetchPublicProfile(userId: String): Result<PublicSocialProfile?> = runCatching {
        val cleanId = userId.trim()
        if (cleanId.isBlank()) return@runCatching null
        val snap = publicProfilesCol().document(cleanId).get().await()
        safePublicProfileFromSnapshot(snap)
    }.onFailure {
        if (it is CancellationException) throw it
        if (it is Exception) {
            handleFirestoreError(it, OperationType.GET, "public_profiles/$userId")
        }
    }

    suspend fun fetchConversationById(conversationId: String): Result<SocialConversation?> = runCatching {
        val cleanId = conversationId.trim()
        if (cleanId.isBlank()) return@runCatching null
        val snap = conversationsCol().document(cleanId).get().await()
        safeConversationFromSnapshot(snap)
    }.onFailure {
        if (it is CancellationException) throw it
        Log.e("FirestoreSocialRepo", "fetchConversationById failed for $conversationId", it)
        if (it is Exception) {
            handleFirestoreError(it, OperationType.GET, "conversations/$conversationId")
        }
    }

    // ==================== 2. ENCRYPTED DIRECT & GROUP MESSAGING ====================

    fun observeConversations(
        userId: String,
        onError: ((Throwable) -> Unit)? = null
    ): Flow<List<SocialConversation>> =
        conversationsCol()
            .whereArrayContains("participantIds", userId)
            .snapshots()
            .map { snap ->
                snap.documents.mapNotNull { doc ->
                    safeConversationFromSnapshot(doc)
                }.sortedWith(
                    compareByDescending<SocialConversation> { userId in it.pinnedByUserIds }
                        .thenByDescending { it.lastMessageMillis }
                )
            }
            .catch { error ->
                if (error is CancellationException) throw error
                Log.e("FirestoreSocialRepo", "observeConversations failed for $userId", error)
                if (error is Exception) {
                    handleFirestoreError(error, OperationType.LIST, "conversations")
                }
                onError?.invoke(error)
            }

    fun observeMessages(
        conversationId: String,
        pageSize: Long = 100L,
        onError: ((Throwable) -> Unit)? = null
    ): Flow<List<SocialMessage>> =
        messagesCol(conversationId)
            .orderBy("createdAt", Query.Direction.ASCENDING)
            .limitToLast(pageSize)
            .snapshots(MetadataChanges.INCLUDE)
            .map { snap ->
                snap.documents.mapNotNull { doc ->
                    doc.toObject(
                        FirestoreMessageDoc::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )?.toDomain(hasPendingWrites = doc.metadata.hasPendingWrites())
                }.sortedWith(compareBy<SocialMessage> { it.createdMillis }.thenBy { it.id })
            }
            .catch { error ->
                if (error is CancellationException) throw error
                Log.e("FirestoreSocialRepo", "observeMessages failed for $conversationId", error)
                if (error is Exception) {
                    handleFirestoreError(error, OperationType.LIST, "conversations/$conversationId/messages")
                }
                onError?.invoke(error)
            }

    /**
     * Real Firestore cursor pagination for loading older messages before `beforeCreatedMillis`.
     */
    suspend fun loadOlderMessages(
        conversationId: String,
        beforeCreatedMillis: Long,
        limit: Long = 50L
    ): Result<List<SocialMessage>> = runCatching {
        val cursorTs = Timestamp(Date(beforeCreatedMillis))
        val snap = messagesCol(conversationId)
            .whereLessThan("createdAt", cursorTs)
            .orderBy("createdAt", Query.Direction.DESCENDING)
            .limit(limit)
            .get()
            .await()
        snap.documents.mapNotNull { doc ->
            doc.toObject(
                FirestoreMessageDoc::class.java,
                DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
            )?.toDomain(hasPendingWrites = doc.metadata.hasPendingWrites())
        }.sortedWith(compareBy<SocialMessage> { it.createdMillis }.thenBy { it.id })
    }.onFailure { if (it is CancellationException) throw it }

    suspend fun createOrGetDirectConversation(
        conversationId: String,
        myUid: String,
        otherUid: String,
        isMessageRequest: Boolean
    ): Result<SocialConversation> = runCatching {
        val cleanConvId = conversationId.trim()
        val cleanMyUid = myUid.trim()
        val cleanOtherUid = otherUid.trim()
        require(cleanConvId.isNotBlank() && cleanMyUid.isNotBlank() && cleanOtherUid.isNotBlank()) {
            "INVALID_CONVERSATION_PARAMS"
        }
        require(cleanMyUid != cleanOtherUid) {
            "SELF_CHAT_FORBIDDEN"
        }
        val docRef = conversationsCol().document(cleanConvId)
        val existingSnap = docRef.get().await()
        if (existingSnap.exists()) {
            val existingConv = safeConversationFromSnapshot(existingSnap)
                ?: throw IllegalStateException("CONVERSATION_PARSE_FAILED")
            require(cleanMyUid in existingConv.participantIds) {
                "NOT_CONVERSATION_PARTICIPANT"
            }
            return@runCatching existingConv
        }

        val participants = listOf(cleanMyUid, cleanOtherUid).distinct()
        val payload = mapOf(
            "conversationId" to cleanConvId,
            "type" to ConversationType.DIRECT.name,
            "title" to "",
            "avatarBase64" to "",
            "participantIds" to participants,
            "adminIds" to participants,
            "creatorId" to cleanMyUid,
            "lastMessagePreview" to "",
            "lastMessageSenderId" to cleanMyUid,
            "lastMessageType" to MessageType.TEXT.name,
            "lastMessageAt" to FieldValue.serverTimestamp(),
            "unreadByUser" to mapOf(cleanMyUid to 0, cleanOtherUid to 0),
            "pinnedByUserIds" to emptyList<String>(),
            "archivedByUserIds" to emptyList<String>(),
            "mutedByUserIds" to emptyList<String>(),
            "typingUserIds" to emptyList<String>(),
            "messageRequestPendingFor" to if (isMessageRequest) listOf(cleanOtherUid) else emptyList<String>(),
            "encrypted" to true,
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp()
        )
        try {
            docRef.set(payload).await()
            SocialConversation(
                conversationId = cleanConvId,
                type = ConversationType.DIRECT,
                title = "",
                participantIds = participants,
                adminIds = participants,
                creatorId = cleanMyUid,
                lastMessagePreview = "",
                lastMessageSenderId = cleanMyUid,
                lastMessageType = MessageType.TEXT,
                lastMessageMillis = System.currentTimeMillis(),
                unreadByUser = participants.associateWith { 0 },
                messageRequestPendingFor = if (isMessageRequest) listOf(cleanOtherUid) else emptyList(),
                encrypted = true
            )
        } catch (writeErr: Throwable) {
            if (writeErr is CancellationException) throw writeErr
            // Recover cleanly if peer created the same deterministic DM concurrently
            val raceSnap = runCatching { docRef.get().await() }.getOrNull()
            val raceConv = raceSnap?.let { safeConversationFromSnapshot(it) }
            if (raceConv == null || cleanMyUid !in raceConv.participantIds) {
                throw writeErr
            }
            raceConv
        }
    }.onFailure {
        if (it is CancellationException) throw it
        Log.e("FirestoreSocialRepo", "createOrGetDirectConversation failed for convId=$conversationId myUid=$myUid otherUid=$otherUid", it)
        if (it is Exception) {
            handleFirestoreError(it, OperationType.WRITE, "conversations/$conversationId")
        }
    }

    suspend fun createGroupConversation(
        creatorUid: String,
        creatorName: String,
        title: String,
        avatarBase64: String,
        memberIds: List<String>
    ): Result<String> = runCatching {
        val convId = "grp_${UUID.randomUUID().toString().replace("-", "").take(16)}"
        val participants = (memberIds + creatorUid).distinct().take(100)
        val unreadMap = participants.associateWith { if (it == creatorUid) 0 else 1 }
        val payload = mapOf(
            "conversationId" to convId,
            "type" to ConversationType.GROUP.name,
            "title" to safeNonEmpty(title, "مجموعة AL RED LINE", 120),
            "avatarBase64" to avatarBase64.take(350000),
            "participantIds" to participants,
            "adminIds" to listOf(creatorUid),
            "creatorId" to creatorUid,
            "lastMessagePreview" to "${safeNonEmpty(creatorName, "عضو", 60)} أنشأ المجموعة",
            "lastMessageSenderId" to creatorUid,
            "lastMessageType" to MessageType.SYSTEM.name,
            "lastMessageAt" to FieldValue.serverTimestamp(),
            "unreadByUser" to unreadMap,
            "pinnedByUserIds" to emptyList<String>(),
            "archivedByUserIds" to emptyList<String>(),
            "mutedByUserIds" to emptyList<String>(),
            "typingUserIds" to emptyList<String>(),
            "messageRequestPendingFor" to emptyList<String>(),
            "encrypted" to false,
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp()
        )
        conversationsCol().document(convId).set(payload).await()
        convId
    }.onFailure { if (it is CancellationException) throw it }

    suspend fun sendMessage(
        conversation: SocialConversation,
        senderUid: String,
        senderName: String,
        type: MessageType,
        plaintext: String,
        mediaBase64: String = "",
        mediaUrl: String = "",
        localFallbackPath: String = "",
        fileName: String = "",
        fileMimeType: String = "",
        mediaDurationSec: Int = 0,
        stickerId: String = "",
        latitude: Double? = null,
        longitude: Double? = null,
        locationLabel: String = "",
        replyToMessageId: String = "",
        replyToPreview: String = "",
        forwardedFromName: String = "",
        customMessageId: String? = null
    ): Result<String> = runCatching {
        val msgId = customMessageId?.takeIf { it.isNotBlank() }
            ?: "msg_${System.currentTimeMillis()}_${UUID.randomUUID().toString().take(6)}"
        val shouldEncrypt = conversation.type == ConversationType.DIRECT && conversation.encrypted
        val storedBody = if (shouldEncrypt && plaintext.isNotBlank()) {
            MessageCryptoEngine.encrypt(plaintext, conversation.conversationId, conversation.participantIds)
        } else {
            plaintext.take(7000)
        }
        val msgPayload = hashMapOf<String, Any?>(
            "conversationId" to conversation.conversationId,
            "participantIds" to conversation.participantIds,
            "senderId" to senderUid,
            "senderName" to safeNonEmpty(senderName, "Member", 120),
            "type" to type.name,
            "bodyCiphertext" to storedBody,
            "encrypted" to shouldEncrypt,
            "mediaBase64" to mediaBase64.take(470000),
            "mediaUrl" to mediaUrl.take(2048),
            "localFallbackPath" to localFallbackPath.take(500),
            "fileName" to fileName.take(200),
            "fileMimeType" to fileMimeType.take(100),
            "mediaDurationSec" to mediaDurationSec.coerceIn(0, 3600),
            "stickerId" to stickerId.take(80),
            "latitude" to latitude?.coerceIn(-90.0, 90.0),
            "longitude" to longitude?.coerceIn(-180.0, 180.0),
            "locationLabel" to locationLabel.take(240),
            "replyToMessageId" to replyToMessageId.take(128),
            "replyToPreview" to replyToPreview.take(200),
            "forwardedFromName" to forwardedFromName.take(120),
            // Real 4-state progression: stored on server as SENT; recipient device updates DELIVERED -> READ!
            "deliveryStatus" to MessageDeliveryStatus.SENT.name,
            "deliveredToUserIds" to listOf(senderUid),
            "readByUserIds" to listOf(senderUid),
            "edited" to false,
            "deleted" to false,
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp()
        ).filterValues { it != null }
        require(senderUid in conversation.participantIds) {
            "NOT_CONVERSATION_PARTICIPANT"
        }
        val msgRef = messagesCol(conversation.conversationId).document(msgId)
        val alreadyExists = if (!customMessageId.isNullOrBlank()) {
            runCatching { msgRef.get().await().exists() }.getOrDefault(false)
        } else false
        if (!alreadyExists) {
            msgRef.set(msgPayload).await()
        }

        val preview = when (type) {
            MessageType.IMAGE -> "📷 صورة"
            MessageType.VIDEO -> "🎬 فيديو"
            MessageType.VOICE -> "🎤 رسالة صوتية (${mediaDurationSec}s)"
            MessageType.FILE -> "📎 ${fileName.ifBlank { "ملف مرفق" }}"
            MessageType.STICKER -> "${stickerId.ifBlank { "🔥" }} ملصق"
            MessageType.LOCATION -> "📍 ${locationLabel.ifBlank { "موقع جغرافي" }}"
            else -> plaintext.trim().ifBlank { "رسالة جديدة" }.take(140)
        }
        val convUpdates = mutableMapOf<String, Any>(
            "lastMessagePreview" to preview.take(400),
            "lastMessageSenderId" to senderUid,
            "lastMessageType" to type.name,
            "lastMessageAt" to FieldValue.serverTimestamp(),
            "unreadByUser.$senderUid" to 0,
            "typingUserIds" to (conversation.typingUserIds - senderUid),
            "updatedAt" to FieldValue.serverTimestamp()
        )
        conversation.participantIds
            .filter { it.isNotBlank() && it != senderUid }
            .distinct()
            .forEach { pid ->
                convUpdates["unreadByUser.$pid"] = FieldValue.increment(1)
            }
        conversationsCol().document(conversation.conversationId).update(convUpdates).await()
        msgId
    }.onFailure {
        if (it is CancellationException) throw it
        Log.e("FirestoreSocialRepo", "sendMessage failed for conv=${conversation.conversationId}", it)
        if (it is Exception) {
            handleFirestoreError(it, OperationType.WRITE, "conversations/${conversation.conversationId}/messages")
        }
    }

    suspend fun pinMessageInConversation(
        conversationId: String,
        messageId: String,
        previewText: String
    ): Result<Unit> = runCatching {
        conversationsCol().document(conversationId).update(
            mapOf(
                "pinnedMessageId" to messageId.take(128),
                "pinnedMessagePreview" to previewText.take(240),
                "updatedAt" to FieldValue.serverTimestamp()
            )
        ).await()
        Unit
    }.onFailure { if (it is CancellationException) throw it }

    suspend fun editMessage(
        conversation: SocialConversation,
        messageId: String,
        newPlaintext: String
    ): Result<Unit> = runCatching {
        val shouldEncrypt = conversation.type == ConversationType.DIRECT && conversation.encrypted
        val storedBody = if (shouldEncrypt) {
            MessageCryptoEngine.encrypt(newPlaintext, conversation.conversationId, conversation.participantIds)
        } else {
            newPlaintext.take(7000)
        }
        messagesCol(conversation.conversationId).document(messageId).update(
            mapOf(
                "bodyCiphertext" to storedBody,
                "edited" to true,
                "updatedAt" to FieldValue.serverTimestamp()
            )
        ).await()
        Unit
    }.onFailure { if (it is CancellationException) throw it }

    suspend fun softDeleteMessage(conversationId: String, messageId: String): Result<Unit> = runCatching {
        messagesCol(conversationId).document(messageId).update(
            mapOf(
                "bodyCiphertext" to "",
                "mediaBase64" to "",
                "mediaUrl" to "",
                "fileName" to "",
                "deleted" to true,
                "updatedAt" to FieldValue.serverTimestamp()
            )
        ).await()
        Unit
    }.onFailure { if (it is CancellationException) throw it }

    /**
     * Marks incoming messages as DELIVERED when the recipient's device receives them via live sync
     * (even before opening the conversation). Uses an atomic WriteBatch.
     */
    suspend fun markMessagesDelivered(
        conversation: SocialConversation,
        myUid: String,
        incomingMessages: List<SocialMessage>
    ): Result<Unit> = runCatching {
        val pendingDelivery = incomingMessages
            .filter { msg ->
                !msg.isLocalPending &&
                    msg.senderId != myUid &&
                    myUid !in msg.deliveredToUserIds
            }
            .take(50)
        if (pendingDelivery.isEmpty()) return@runCatching
        val batch = db.batch()
        pendingDelivery.forEach { msg ->
            val updatedDelivered = (msg.deliveredToUserIds + msg.senderId + myUid).distinct()
            val otherRecipients = msg.participantIds.filter { it.isNotBlank() && it != msg.senderId }.distinct()
            val allRead = otherRecipients.isNotEmpty() && otherRecipients.all { it in msg.readByUserIds }
            val allDelivered = otherRecipients.isNotEmpty() && otherRecipients.all { it in updatedDelivered }
            val nextStatus = when {
                allRead -> MessageDeliveryStatus.READ.name
                allDelivered -> MessageDeliveryStatus.DELIVERED.name
                else -> MessageDeliveryStatus.SENT.name
            }
            batch.update(
                messagesCol(conversation.conversationId).document(msg.id),
                mapOf(
                    "deliveryStatus" to nextStatus,
                    "deliveredToUserIds" to updatedDelivered,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
        }
        batch.commit().await()
        Unit
    }.onFailure { if (it is CancellationException) throw it }

    /**
     * Background delivery acknowledgment when recipient receives a conversation list update with
     * unread incoming messages, so sender sees ✓✓ DELIVERED in real time before chat is opened.
     */
    suspend fun acknowledgeConversationDelivery(
        conversation: SocialConversation,
        myUid: String
    ): Result<Unit> = runCatching {
        val snap = messagesCol(conversation.conversationId)
            .orderBy("createdAt", Query.Direction.DESCENDING)
            .limit(20)
            .get()
            .await()
        val recent = snap.documents.mapNotNull { doc ->
            doc.toObject(
                FirestoreMessageDoc::class.java,
                DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
            )?.toDomain(hasPendingWrites = doc.metadata.hasPendingWrites())
        }
        markMessagesDelivered(conversation, myUid, recent).getOrThrow()
    }.onFailure { if (it is CancellationException) throw it }

    /**
     * Marks incoming messages as READ when the recipient opens and views the conversation.
     * Enforces true direct & group semantics: `deliveryStatus` becomes `READ` once all other
     * participants are present in `readByUserIds`. Uses atomic WriteBatch for reliability.
     */
    suspend fun markMessagesRead(
        conversation: SocialConversation,
        myUid: String,
        unreadMessages: List<SocialMessage>
    ): Result<Unit> = runCatching {
        val toMarkRead = unreadMessages
            .filter { !it.isLocalPending && myUid !in it.readByUserIds }
            .take(100)
        if (toMarkRead.isNotEmpty()) {
            val batch = db.batch()
            toMarkRead.forEach { msg ->
                val updatedDelivered = (msg.deliveredToUserIds + msg.senderId + myUid).distinct()
                val updatedRead = (msg.readByUserIds + msg.senderId + myUid).distinct()
                val otherRecipients = msg.participantIds.filter { it.isNotBlank() && it != msg.senderId }.distinct()
                val allRead = otherRecipients.isEmpty() || otherRecipients.all { it in updatedRead }
                val allDelivered = otherRecipients.isEmpty() || otherRecipients.all { it in updatedDelivered }
                val nextStatus = when {
                    allRead -> MessageDeliveryStatus.READ.name
                    allDelivered -> MessageDeliveryStatus.DELIVERED.name
                    else -> MessageDeliveryStatus.SENT.name
                }
                batch.update(
                    messagesCol(conversation.conversationId).document(msg.id),
                    mapOf(
                        "deliveryStatus" to nextStatus,
                        "deliveredToUserIds" to updatedDelivered,
                        "readByUserIds" to updatedRead,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }
            runCatching { batch.commit().await() }
                .onFailure { receiptErr ->
                    if (receiptErr is CancellationException) throw receiptErr
                    Log.w("FirestoreSocialRepo", "markMessagesRead receipt batch failed for ${conversation.conversationId}", receiptErr)
                }
        }
        if ((conversation.unreadByUser[myUid] ?: 0) > 0) {
            conversationsCol().document(conversation.conversationId).update(
                mapOf(
                    "unreadByUser.$myUid" to 0,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
        }
    }.onFailure {
        if (it is CancellationException) throw it
        Log.e("FirestoreSocialRepo", "markMessagesRead failed for ${conversation.conversationId}", it)
    }

    suspend fun updateConversationState(
        conversationId: String,
        updates: Map<String, Any>
    ): Result<Unit> = runCatching {
        val map = updates.toMutableMap().apply { this["updatedAt"] = FieldValue.serverTimestamp() }
        conversationsCol().document(conversationId).update(map).await()
        Unit
    }.onFailure { if (it is CancellationException) throw it }

    // ==================== 3. COMMUNITY POSTS & NESTED COMMENTS ====================

    fun observePosts(): Flow<List<SocialPost>> =
        postsCol()
            .orderBy("createdAt", Query.Direction.DESCENDING)
            .limit(80)
            .snapshots()
            .map { snap ->
                snap.documents.mapNotNull { doc ->
                    doc.toObject(FirestoreSocialPostDoc::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)?.toDomain()
                }
            }
            .catch { emit(emptyList()) }

    fun observePostComments(postId: String): Flow<List<SocialComment>> =
        postCommentsCol(postId)
            .orderBy("createdAt", Query.Direction.ASCENDING)
            .limit(120)
            .snapshots()
            .map { snap ->
                snap.documents.mapNotNull { doc ->
                    doc.toObject(FirestoreSocialCommentDoc::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)?.toDomain()
                }
            }
            .catch { emit(emptyList()) }

    suspend fun createPost(
        authorUid: String,
        authorName: String,
        authorAvatarBase64: String,
        authorVerified: Boolean,
        postType: SocialPostType,
        textBody: String,
        imageBase64List: List<String>,
        videoUrl: String,
        localFallbackPath: String = "",
        videoTitle: String,
        videoCoverBase64: String,
        videoDurationSec: Int,
        category: String,
        hashtags: List<String>,
        linkedEntityId: String,
        visibility: PostVisibility
    ): Result<String> = runCatching {
        val postId = "post_${System.currentTimeMillis()}_${UUID.randomUUID().toString().take(6)}"
        val payload = mapOf(
            "authorId" to authorUid,
            "authorName" to safeNonEmpty(authorName, "Member", 120),
            "authorAvatarBase64" to authorAvatarBase64.take(350000),
            "authorVerified" to authorVerified,
            "postType" to postType.name,
            "textBody" to textBody.take(5000),
            "imageBase64List" to imageBase64List.take(4),
            "videoUrl" to videoUrl.take(2048),
            "localFallbackPath" to localFallbackPath.take(500),
            "videoTitle" to videoTitle.take(200),
            "videoCoverBase64" to videoCoverBase64.take(350000),
            "videoDurationSec" to videoDurationSec.coerceIn(0, 14400),
            "category" to safeNonEmpty(category, "عام", 80),
            "hashtags" to hashtags.take(15),
            "linkedEntityId" to linkedEntityId.take(128),
            "likedByUserIds" to emptyList<String>(),
            "reactionsByUser" to emptyMap<String, String>(),
            "commentsCount" to 0,
            "sharesCount" to 0,
            "viewsCount" to 1,
            "visibility" to visibility.name,
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp()
        )
        postsCol().document(postId).set(payload).await()
        postId
    }.onFailure { if (it is CancellationException) throw it }

    suspend fun updatePostReaction(
        post: SocialPost,
        userId: String,
        reaction: PostReactionType?
    ): Result<Unit> = runCatching {
        val likes = post.likedByUserIds.toMutableList()
        val reactions = post.reactionsByUser.toMutableMap()
        if (reaction == null) {
            likes.remove(userId)
            reactions.remove(userId)
        } else {
            if (userId !in likes) likes.add(userId)
            reactions[userId] = reaction.name
        }
        postsCol().document(post.id).update(
            mapOf(
                "likedByUserIds" to likes.take(500),
                "reactionsByUser" to reactions,
                "updatedAt" to FieldValue.serverTimestamp()
            )
        ).await()
        Unit
    }.onFailure { if (it is CancellationException) throw it }

    suspend fun incrementPostShare(post: SocialPost): Result<Unit> = runCatching {
        postsCol().document(post.id).update(
            mapOf(
                "sharesCount" to (post.sharesCount + 1),
                "updatedAt" to FieldValue.serverTimestamp()
            )
        ).await()
        Unit
    }.onFailure { if (it is CancellationException) throw it }

    suspend fun addPostComment(
        post: SocialPost,
        authorUid: String,
        authorName: String,
        authorVerified: Boolean,
        text: String,
        replyToCommentId: String = ""
    ): Result<String> = runCatching {
        val commentId = "c_${System.currentTimeMillis()}_${UUID.randomUUID().toString().take(6)}"
        val payload = mapOf(
            "parentId" to post.id,
            "replyToCommentId" to replyToCommentId.take(128),
            "authorId" to authorUid,
            "authorName" to safeNonEmpty(authorName, "Member", 120),
            "authorVerified" to authorVerified,
            "text" to safeNonEmpty(text, "...", 1500),
            "likedByUserIds" to emptyList<String>(),
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp()
        )
        postCommentsCol(post.id).document(commentId).set(payload).await()
        postsCol().document(post.id).update(
            mapOf(
                "commentsCount" to (post.commentsCount + 1),
                "updatedAt" to FieldValue.serverTimestamp()
            )
        ).await()
        commentId
    }.onFailure { if (it is CancellationException) throw it }

    suspend fun deletePost(postId: String): Result<Unit> = runCatching {
        postsCol().document(postId).delete().await()
        Unit
    }.onFailure { if (it is CancellationException) throw it }

    // ==================== 4. RED LINE VIDEO PLATFORM ====================

    fun observeVideos(myUid: String): Flow<List<RedLineVideoItem>> {
        val publicFlow = videosCol()
            .whereIn("privacy", listOf(VideoPrivacy.PUBLIC.name, VideoPrivacy.FOLLOWERS.name))
            .snapshots()
            .map { snap ->
                snap.documents.mapNotNull { doc ->
                    doc.toObject(FirestoreSocialVideoDoc::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)?.toDomain()
                }
            }
            .catch { emit(emptyList()) }

        val myOwnFlow = videosCol()
            .whereEqualTo("creatorId", myUid)
            .snapshots()
            .map { snap ->
                snap.documents.mapNotNull { doc ->
                    doc.toObject(FirestoreSocialVideoDoc::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)?.toDomain()
                }
            }
            .catch { emit(emptyList()) }

        return combine(publicFlow, myOwnFlow) { pub, own ->
            (pub + own).associateBy { it.id }.values.sortedByDescending { it.createdMillis }
        }
    }

    fun observeVideoComments(videoId: String): Flow<List<SocialComment>> =
        videoCommentsCol(videoId)
            .orderBy("createdAt", Query.Direction.ASCENDING)
            .limit(120)
            .snapshots()
            .map { snap ->
                snap.documents.mapNotNull { doc ->
                    doc.toObject(FirestoreSocialCommentDoc::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)?.toDomain()
                }
            }
            .catch { emit(emptyList()) }

    suspend fun publishVideo(
        creatorUid: String,
        creatorName: String,
        creatorAvatarBase64: String,
        creatorVerified: Boolean,
        title: String,
        description: String,
        category: String,
        hashtags: List<String>,
        privacy: VideoPrivacy,
        videoStreamUrl: String,
        localFallbackPath: String = "",
        coverBase64: String,
        durationSec: Int,
        trimStartMs: Long = 0L,
        trimEndMs: Long = 0L,
        audioTrackTitle: String = "",
        isVertical: Boolean = true,
        customVideoId: String? = null
    ): Result<String> = runCatching {
        val vidId = customVideoId ?: "vid_${System.currentTimeMillis()}_${UUID.randomUUID().toString().take(6)}"
        val payload = mapOf(
            "creatorId" to creatorUid,
            "creatorName" to safeNonEmpty(creatorName, "Creator", 120),
            "creatorAvatarBase64" to creatorAvatarBase64.take(350000),
            "creatorVerified" to creatorVerified,
            "title" to safeNonEmpty(title, "RED LINE Video", 180),
            "description" to description.trim().take(2500),
            "category" to safeNonEmpty(category, "General", 80),
            "hashtags" to hashtags.take(15),
            "privacy" to privacy.name,
            "videoStreamUrl" to videoStreamUrl.trim().take(2048),
            "localFallbackPath" to localFallbackPath.trim().take(500),
            "coverBase64" to coverBase64.take(350000),
            "durationSec" to durationSec.coerceIn(0, 14400),
            "trimStartMs" to trimStartMs.coerceIn(0L, 14_400_000L),
            "trimEndMs" to trimEndMs.coerceIn(0L, 14_400_000L),
            "audioTrackTitle" to audioTrackTitle.trim().take(160),
            "isVertical" to isVertical,
            "qualityLabels" to listOf("Auto", "1080p", "720p", "480p"),
            "likedByUserIds" to emptyList<String>(),
            "viewsCount" to 1,
            "commentsCount" to 0,
            "sharesCount" to 0,
            "watchTimeTotalSec" to 0L,
            "watchSessionsCount" to 0,
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp()
        )
        videosCol().document(vidId).set(payload).await()
        vidId
    }.onFailure { if (it is CancellationException) throw it }

    suspend fun toggleVideoLike(video: RedLineVideoItem, userId: String): Result<Boolean> = runCatching {
        val likes = video.likedByUserIds.toMutableList()
        val nowLiked = if (userId in likes) {
            likes.remove(userId)
            false
        } else {
            likes.add(userId)
            true
        }
        videosCol().document(video.id).update(
            mapOf(
                "likedByUserIds" to likes.take(500),
                "updatedAt" to FieldValue.serverTimestamp()
            )
        ).await()
        nowLiked
    }.onFailure { if (it is CancellationException) throw it }

    suspend fun incrementVideoView(video: RedLineVideoItem): Result<Unit> = runCatching {
        videosCol().document(video.id).update(
            mapOf(
                "viewsCount" to (video.viewsCount + 1),
                "updatedAt" to FieldValue.serverTimestamp()
            )
        ).await()
        Unit
    }.onFailure { if (it is CancellationException) throw it }

    suspend fun recordVideoWatchTime(video: RedLineVideoItem, watchedSec: Long): Result<Unit> = runCatching {
        val safeSec = watchedSec.coerceIn(1L, 3600L)
        videosCol().document(video.id).update(
            mapOf(
                "watchTimeTotalSec" to (video.watchTimeTotalSec + safeSec),
                "watchSessionsCount" to (video.watchSessionsCount + 1),
                "updatedAt" to FieldValue.serverTimestamp()
            )
        ).await()
        Unit
    }.onFailure { if (it is CancellationException) throw it }

    suspend fun incrementVideoShare(video: RedLineVideoItem): Result<Unit> = runCatching {
        videosCol().document(video.id).update(
            mapOf(
                "sharesCount" to (video.sharesCount + 1),
                "updatedAt" to FieldValue.serverTimestamp()
            )
        ).await()
        Unit
    }.onFailure { if (it is CancellationException) throw it }

    // ==================== 4b. RED LINE STORIES (24H + ARCHIVE + 5 PRIVACY MODES) ====================

    fun observeStories(): Flow<List<SocialStory>> =
        storiesCol()
            .orderBy("createdAt", Query.Direction.DESCENDING)
            .limit(120)
            .snapshots()
            .map { snap ->
                snap.documents.mapNotNull { doc ->
                    doc.toObject(FirestoreSocialStoryDoc::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)?.toDomain()
                }
            }
            .catch { emit(emptyList()) }

    suspend fun publishStory(
        authorUid: String,
        authorName: String,
        authorAvatarBase64: String,
        authorVerified: Boolean,
        authorTopTitle: String,
        showTitleBadge: Boolean,
        mediaType: StoryMediaType,
        mediaBase64: String,
        videoUrl: String,
        localFallbackPath: String = "",
        captionText: String,
        backgroundStyleId: String,
        stickers: List<String>,
        linkUrl: String,
        linkLabel: String,
        privacyMode: StoryPrivacyMode,
        allowedUserIds: List<String>,
        hiddenUserIds: List<String>,
        customStoryId: String? = null
    ): Result<String> = runCatching {
        val storyId = customStoryId ?: "sty_${System.currentTimeMillis()}_${UUID.randomUUID().toString().take(6)}"
        val expiresAt = System.currentTimeMillis() + 24L * 60L * 60L * 1000L
        val payload = mapOf(
            "authorId" to authorUid,
            "authorName" to safeNonEmpty(authorName, "Member", 120),
            "authorAvatarBase64" to authorAvatarBase64.take(350000),
            "authorVerified" to authorVerified,
            "authorTopTitle" to authorTopTitle.take(180),
            "showTitleBadge" to showTitleBadge,
            "mediaType" to mediaType.name,
            "mediaBase64" to mediaBase64.take(470000),
            "videoUrl" to videoUrl.take(2048),
            "localFallbackPath" to localFallbackPath.take(500),
            "captionText" to captionText.trim().take(600),
            "backgroundStyleId" to backgroundStyleId.ifBlank { "crimson_obsidian" }.take(60),
            "stickers" to stickers.take(20),
            "linkUrl" to linkUrl.trim().take(500),
            "linkLabel" to linkLabel.trim().take(80),
            "privacyMode" to privacyMode.name,
            "allowedUserIds" to allowedUserIds.distinct().take(200),
            "hiddenUserIds" to hiddenUserIds.distinct().take(200),
            "viewedByUserIds" to emptyList<String>(),
            "reactionsByUser" to emptyMap<String, String>(),
            "expiresAtMillis" to expiresAt,
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp()
        )
        storiesCol().document(storyId).set(payload).await()
        storyId
    }.onFailure { if (it is CancellationException) throw it }

    suspend fun markStoryViewed(story: SocialStory, viewerUid: String): Result<Unit> = runCatching {
        if (viewerUid in story.viewedByUserIds || viewerUid == story.authorId) return@runCatching
        val updated = (story.viewedByUserIds + viewerUid).distinct().take(500)
        storiesCol().document(story.id).update(
            mapOf(
                "viewedByUserIds" to updated,
                "updatedAt" to FieldValue.serverTimestamp()
            )
        ).await()
        Unit
    }.onFailure { if (it is CancellationException) throw it }

    suspend fun reactToStory(story: SocialStory, userId: String, emoji: String): Result<Unit> = runCatching {
        val reactions = story.reactionsByUser.toMutableMap()
        if (emoji.isBlank()) reactions.remove(userId) else reactions[userId] = emoji.take(12)
        val viewers = (story.viewedByUserIds + userId).distinct().take(500)
        storiesCol().document(story.id).update(
            mapOf(
                "viewedByUserIds" to viewers,
                "reactionsByUser" to reactions,
                "updatedAt" to FieldValue.serverTimestamp()
            )
        ).await()
        Unit
    }.onFailure { if (it is CancellationException) throw it }

    suspend fun deleteStory(storyId: String): Result<Unit> = runCatching {
        storiesCol().document(storyId).delete().await()
        Unit
    }.onFailure { if (it is CancellationException) throw it }

    suspend fun addVideoComment(
        video: RedLineVideoItem,
        authorUid: String,
        authorName: String,
        authorVerified: Boolean,
        text: String,
        replyToCommentId: String = ""
    ): Result<String> = runCatching {
        val commentId = "vc_${System.currentTimeMillis()}_${UUID.randomUUID().toString().take(6)}"
        val payload = mapOf(
            "parentId" to video.id,
            "replyToCommentId" to replyToCommentId.take(128),
            "authorId" to authorUid,
            "authorName" to safeNonEmpty(authorName, "Member", 120),
            "authorVerified" to authorVerified,
            "text" to safeNonEmpty(text, "...", 1500),
            "likedByUserIds" to emptyList<String>(),
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp()
        )
        videoCommentsCol(video.id).document(commentId).set(payload).await()
        videosCol().document(video.id).update(
            mapOf(
                "commentsCount" to (video.commentsCount + 1),
                "updatedAt" to FieldValue.serverTimestamp()
            )
        ).await()
        commentId
    }.onFailure { if (it is CancellationException) throw it }

    // ==================== 5. FOLLOW & SOCIAL GRAPH ====================

    fun observeFollowEdges(): Flow<List<SocialFollowEdge>> =
        followsCol().snapshots()
            .map { snap ->
                snap.documents.mapNotNull { doc ->
                    doc.toObject(FirestoreSocialFollowDoc::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)?.toDomain()
                }
            }
            .catch { emit(emptyList()) }

    suspend fun setFollowEdge(
        followerId: String,
        followerName: String,
        targetId: String,
        targetType: FollowTargetType,
        targetName: String,
        status: FollowStatus
    ): Result<Unit> = runCatching {
        val edgeId = "${followerId}_${targetType.name.lowercase()}_${targetId}"
            .replace(Regex("[^a-zA-Z0-9_.-]"), "_")
            .take(120)
        val payload = mapOf(
            "followerId" to followerId,
            "followerName" to safeNonEmpty(followerName, "Member", 120),
            "targetId" to targetId,
            "targetType" to targetType.name,
            "targetName" to safeNonEmpty(targetName, targetId.ifBlank { "Target" }, 160),
            "status" to status.name,
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp()
        )
        followsCol().document(edgeId).set(payload).await()
        Unit
    }.onFailure { if (it is CancellationException) throw it }

    suspend fun approveFollowRequest(edgeId: String): Result<Unit> = runCatching {
        followsCol().document(edgeId).update(
            mapOf(
                "status" to FollowStatus.ACTIVE.name,
                "updatedAt" to FieldValue.serverTimestamp()
            )
        ).await()
        Unit
    }.onFailure { if (it is CancellationException) throw it }

    suspend fun removeFollowEdge(edgeId: String): Result<Unit> = runCatching {
        followsCol().document(edgeId).delete().await()
        Unit
    }.onFailure { if (it is CancellationException) throw it }

    // ==================== 6. REAL-TIME NOTIFICATIONS CENTER (12 TYPES) ====================

    fun observeNotifications(userId: String): Flow<List<SocialNotificationItem>> =
        notificationsCol(userId)
            .orderBy("createdAt", Query.Direction.DESCENDING)
            .limit(100)
            .snapshots()
            .map { snap ->
                snap.documents.mapNotNull { doc ->
                    doc.toObject(FirestoreSocialNotificationDoc::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)?.toDomain()
                }
            }
            .catch { emit(emptyList()) }

    suspend fun pushNotification(
        recipientId: String,
        actorId: String,
        actorName: String,
        type: SocialNotificationType,
        titleAr: String,
        titleEn: String,
        bodyAr: String,
        bodyEn: String,
        targetRoute: String = "",
        targetId: String = ""
    ): Result<Unit> = runCatching {
        val notifId = "ntf_${System.currentTimeMillis()}_${UUID.randomUUID().toString().take(6)}"
        val payload = mapOf(
            "recipientId" to recipientId,
            "actorId" to actorId,
            "actorName" to safeNonEmpty(actorName, "AL RED LINE", 120),
            "type" to type.name,
            "titleAr" to safeNonEmpty(titleAr, "إشعار جديد", 180),
            "titleEn" to safeNonEmpty(titleEn, "New Notification", 180),
            "bodyAr" to safeNonEmpty(bodyAr, titleAr.ifBlank { "تحديث جديد" }, 500),
            "bodyEn" to safeNonEmpty(bodyEn, titleEn.ifBlank { "New update" }, 500),
            "targetRoute" to targetRoute.take(200),
            "targetId" to targetId.take(128),
            "read" to false,
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp()
        )
        notificationsCol(recipientId).document(notifId).set(payload).await()
        Unit
    }.onFailure { if (it is CancellationException) throw it }

    suspend fun markNotificationRead(userId: String, notificationId: String, read: Boolean): Result<Unit> = runCatching {
        notificationsCol(userId).document(notificationId).update(
            mapOf(
                "read" to read,
                "updatedAt" to FieldValue.serverTimestamp()
            )
        ).await()
        Unit
    }.onFailure { if (it is CancellationException) throw it }

    suspend fun deleteNotification(userId: String, notificationId: String): Result<Unit> = runCatching {
        notificationsCol(userId).document(notificationId).delete().await()
        Unit
    }.onFailure { if (it is CancellationException) throw it }

    // ==================== 7. MODERATION & SAFETY REPORTS ====================

    suspend fun submitModerationReport(
        reporterId: String,
        reporterName: String,
        targetType: ReportTargetType,
        targetId: String,
        targetOwnerId: String,
        reasonCode: ReportReasonCode,
        details: String,
        evidenceSnapshot: String
    ): Result<String> = runCatching {
        val reportId = "rep_${System.currentTimeMillis()}_${UUID.randomUUID().toString().take(6)}"
        val payload = mapOf(
            "reporterId" to reporterId,
            "reporterName" to safeNonEmpty(reporterName, "Member", 120),
            "targetType" to targetType.name,
            "targetId" to targetId.take(128),
            "targetOwnerId" to targetOwnerId.take(128),
            "reasonCode" to reasonCode.name,
            "details" to details.trim().take(1000),
            "evidenceSnapshot" to evidenceSnapshot.trim().take(800),
            "status" to "OPEN",
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp()
        )
        moderationReportsCol().document(reportId).set(payload).await()
        reportId
    }.onFailure { if (it is CancellationException) throw it }
}
