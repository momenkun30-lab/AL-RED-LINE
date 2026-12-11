package com.example.engine

import com.example.model.*
import kotlin.math.ln
import kotlin.math.max

/**
 * 1. Verified Ranking Titles & Historical Preservation Engine (Sections 5, 6, 7 & 10).
 * Connects AL RED LINE real ranking results and verified achievements directly to user profiles,
 * enforces verification integrity, preserves historical titles when rankings change, and computes
 * smart display priority with optional user pinning.
 */
object RankingTitleSyncEngine {

    /**
     * Grants a real, verified Ranking Title bound directly to an AL RED LINE category,
     * geographic scope, temporal period, and verified rank position.
     */
    fun grantVerifiedRankingTitle(
        ownerUserId: String,
        entityId: String,
        categoryId: String,
        rankingNameAr: String,
        rankingNameEn: String,
        rankPosition: Int,
        geographicScopeAr: String,
        geographicScopeEn: String,
        geographicTier: TitleGeographicTier,
        spatialLevelName: String,
        temporalPeriodAr: String,
        temporalPeriodEn: String,
        temporalLevelName: String,
        year: Int,
        lifecycleStatus: TitleLifecycleStatus = TitleLifecycleStatus.CURRENT,
        nowMillis: Long = System.currentTimeMillis()
    ): ProfileRankingTitle {
        val safeRank = rankPosition.coerceIn(1, 100)
        val prefixAr = when {
            safeRank == 1 -> "أفضل"
            safeRank <= 3 -> "المركز #$safeRank في"
            safeRank <= 10 -> "ضمن أفضل 10 في"
            else -> "ضمن أفضل 100 في"
        }
        val prefixEn = when {
            safeRank == 1 -> "#1 Best"
            safeRank <= 3 -> "Rank #$safeRank"
            safeRank <= 10 -> "Top 10"
            else -> "Top 100"
        }
        val titleAr = "$prefixAr $rankingNameAr — $geographicScopeAr $year"
        val titleEn = "$prefixEn $rankingNameEn — $geographicScopeEn $year"
        val shortAr = if (safeRank == 1) "$prefixAr $rankingNameAr $geographicScopeAr $year" else "$prefixAr $rankingNameAr $year"
        val shortEn = if (safeRank == 1) "$prefixEn $rankingNameEn $geographicScopeEn $year" else "$prefixEn $rankingNameEn $year"

        return ProfileRankingTitle(
            id = "rt_${ownerUserId.take(10)}_${categoryId}_${spatialLevelName}_${year}_r$safeRank",
            ownerUserId = ownerUserId,
            entityId = entityId,
            titleAr = titleAr,
            titleEn = titleEn,
            shortBadgeAr = shortAr,
            shortBadgeEn = shortEn,
            categoryId = categoryId,
            rankingNameAr = rankingNameAr,
            rankingNameEn = rankingNameEn,
            rankPosition = safeRank,
            geographicScopeAr = geographicScopeAr,
            geographicScopeEn = geographicScopeEn,
            geographicTier = geographicTier,
            spatialLevelName = spatialLevelName,
            temporalPeriodAr = temporalPeriodAr,
            temporalPeriodEn = temporalPeriodEn,
            temporalLevelName = temporalLevelName,
            year = year,
            lifecycleStatus = lifecycleStatus,
            verified = true,
            earnedAtMillis = nowMillis
        )
    }

    /**
     * When a ranking changes (e.g., a new champion takes #1 in the next year/season or rank shifts),
     * NEVER delete the user's previously earned verified title! Transition it cleanly from CURRENT
     * to HISTORICAL while retaining its exact year, rank, and original ranking link.
     */
    fun applyRankingUpdatePreservingHistory(
        existingTitles: List<ProfileRankingTitle>,
        categoryId: String,
        spatialLevelName: String,
        supersededOwnerUserId: String,
        newRankOrNull: Int?,
        newYear: Int,
        newChampionName: String = "",
        nowMillis: Long = System.currentTimeMillis()
    ): List<ProfileRankingTitle> {
        val updated = existingTitles.map { title ->
            if (
                title.ownerUserId == supersededOwnerUserId &&
                title.categoryId == categoryId &&
                title.spatialLevelName == spatialLevelName &&
                title.lifecycleStatus == TitleLifecycleStatus.CURRENT &&
                title.verified
            ) {
                title.copy(
                    lifecycleStatus = TitleLifecycleStatus.HISTORICAL,
                    supersededByNoteAr = if (newChampionName.isNotBlank()) {
                        "محفوظ كسجل تاريخي موثّق لعام ${title.year} بعد تحديث تصنيف $newYear ($newChampionName)"
                    } else {
                        "محفوظ كسجل تاريخي موثّق لعام ${title.year} بعد تحديث التصنيف في $newYear"
                    },
                    supersededByNoteEn = if (newChampionName.isNotBlank()) {
                        "Preserved as verified ${title.year} historical title after $newYear ranking update ($newChampionName)"
                    } else {
                        "Preserved as verified ${title.year} historical title after $newYear ranking update"
                    }
                )
            } else {
                title
            }
        }.toMutableList()

        // If the user still holds a top-100 rank in the new cycle, grant the new current title alongside the preserved historical record
        val reference = existingTitles.firstOrNull {
            it.ownerUserId == supersededOwnerUserId &&
                it.categoryId == categoryId &&
                it.spatialLevelName == spatialLevelName
        }
        if (newRankOrNull != null && newRankOrNull in 1..100 && reference != null) {
            val freshTitle = grantVerifiedRankingTitle(
                ownerUserId = supersededOwnerUserId,
                entityId = reference.entityId,
                categoryId = categoryId,
                rankingNameAr = reference.rankingNameAr,
                rankingNameEn = reference.rankingNameEn,
                rankPosition = newRankOrNull,
                geographicScopeAr = reference.geographicScopeAr,
                geographicScopeEn = reference.geographicScopeEn,
                geographicTier = reference.geographicTier,
                spatialLevelName = spatialLevelName,
                temporalPeriodAr = "عام $newYear",
                temporalPeriodEn = "Year $newYear",
                temporalLevelName = reference.temporalLevelName,
                year = newYear,
                lifecycleStatus = TitleLifecycleStatus.CURRENT,
                nowMillis = nowMillis
            )
            if (updated.none { it.id == freshTitle.id }) {
                updated.add(0, freshTitle)
            }
        }
        return updated
    }

    /**
     * Orders verified titles for profile & cross-platform display.
     * STRICT INTEGRITY RULE: Unverified titles are NEVER shown as official badges.
     * Users can pin verified titles to the top, but cannot mutate ranks or forge unverified badges.
     */
    fun orderVerifiedTitles(
        allTitles: List<ProfileRankingTitle>,
        pinnedTitleIds: List<String> = emptyList()
    ): List<ProfileRankingTitle> {
        val verifiedOnly = allTitles.filter { it.verified }
        val pinnedRankMap = pinnedTitleIds.withIndex().associate { it.value to it.index }
        return verifiedOnly.sortedWith(
            compareBy<ProfileRankingTitle>(
                { pinnedRankMap[it.id] ?: Int.MAX_VALUE },
                { -it.priorityScore },
                { -it.year },
                { it.rankPosition }
            )
        )
    }

    fun primaryTitleForUser(
        titlesByUser: Map<String, List<ProfileRankingTitle>>,
        userId: String,
        pinnedTitleIds: List<String> = emptyList()
    ): ProfileRankingTitle? = orderVerifiedTitles(titlesByUser[userId].orEmpty(), pinnedTitleIds).firstOrNull()
}

/**
 * 2. Multi-Signal RED LINE REELS Recommendation Engine (Section 2.5).
 * Evaluates watch-time retention, user category/hashtag interests, follow graph affinity,
 * diverse interaction signals (comments/shares/likes — NOT likes alone), creator rank prestige,
 * and recency.
 */
object ReelsRecommendationEngine {

    fun scoreForYou(
        video: RedLineVideoItem,
        userInterestCategories: Set<String>,
        watchedVideoIds: Map<String, Int>, // videoId -> watchedSeconds
        followingCreatorIds: Set<String>,
        rankedCreatorIds: Set<String>,
        nowMillis: Long = System.currentTimeMillis()
    ): Double {
        // 1. Watch-time retention ratio (heavily weighted signal)
        val avgWatchSec = if (video.watchSessionsCount > 0) {
            video.watchTimeTotalSec.toDouble() / video.watchSessionsCount.toDouble()
        } else {
            (watchedVideoIds[video.id] ?: 0).toDouble()
        }
        val duration = max(video.durationSec, 10).toDouble()
        val retentionRatio = (avgWatchSec / duration).coerceIn(0.0, 1.5)
        val watchScore = retentionRatio * 420.0

        // 2. Interest & Domain Affinity
        val normalizedInterests = userInterestCategories.map { it.lowercase() }.toSet()
        val categoryMatch = if (video.category.lowercase() in normalizedInterests) 280.0 else 0.0
        val hashtagMatches = video.hashtags.count { it.lowercase() in normalizedInterests } * 75.0

        // 3. Follow Graph & Ranked Creator Prestige
        val followBoost = if (video.creatorId in followingCreatorIds) 240.0 else 0.0
        val rankedCreatorBoost = if (video.creatorId in rankedCreatorIds) 260.0 else 0.0
        val verifiedBoost = if (video.creatorVerified) 90.0 else 0.0

        // 4. Multi-dimensional Engagement (comments + shares outrank raw likes so likes alone never dominate)
        val engagementScore = (video.commentsCount * 22.0) +
            (video.sharesCount * 28.0) +
            (ln((video.likedByUserIds.size + 1).toDouble()) * 45.0) +
            (ln((video.viewsCount + 1).toDouble()) * 18.0)

        // 5. Freshness Decay (rewards newer quality uploads smoothly)
        val ageHours = ((nowMillis - video.createdMillis).coerceAtLeast(0L) / 3_600_000.0)
        val freshnessBoost = 220.0 / (1.0 + ageHours / 36.0)

        return watchScore + categoryMatch + hashtagMatches + followBoost + rankedCreatorBoost + verifiedBoost + engagementScore + freshnessBoost
    }

    fun rankFeed(
        videos: List<RedLineVideoItem>,
        tab: RedLineVideoTab,
        currentUserId: String,
        userInterestCategories: Set<String>,
        watchedVideoIds: Map<String, Int>,
        followingCreatorIds: Set<String>,
        rankedCreatorIds: Set<String>,
        nowMillis: Long = System.currentTimeMillis()
    ): List<RedLineVideoItem> = when (tab) {
        RedLineVideoTab.FOR_YOU -> videos.sortedByDescending {
            scoreForYou(it, userInterestCategories, watchedVideoIds, followingCreatorIds, rankedCreatorIds, nowMillis)
        }
        RedLineVideoTab.FOLLOWING -> videos
            .filter { it.creatorId in followingCreatorIds || it.creatorId == currentUserId }
            .sortedByDescending { it.createdMillis }
        RedLineVideoTab.TRENDING -> videos.sortedByDescending {
            (it.viewsCount * 1.2) + (it.sharesCount * 25.0) + (it.commentsCount * 18.0) + (it.likedByUserIds.size * 8.0)
        }
        RedLineVideoTab.LATEST -> videos.sortedByDescending { it.createdMillis }
        RedLineVideoTab.RANKED_CREATORS -> videos
            .filter { it.creatorId in rankedCreatorIds || it.creatorVerified }
            .ifEmpty { videos }
            .sortedByDescending {
                val rankPriority = if (it.creatorId in rankedCreatorIds) 10_000.0 else 0.0
                rankPriority + it.viewsCount + (it.commentsCount * 15.0)
            }
    }
}

/**
 * 3. RED LINE STORIES 24-Hour Lifecycle & 5-Mode Privacy Engine (Section 4).
 */
object StoryPrivacyEngine {

    fun canUserViewStory(
        story: SocialStory,
        viewerUid: String,
        authorProfile: PublicSocialProfile?,
        viewerFollowsAuthor: Boolean,
        blockedUserIds: Set<String>,
        nowMillis: Long = System.currentTimeMillis()
    ): Boolean {
        if (viewerUid.isBlank()) return false
        if (story.authorId == viewerUid) return true // Owner always sees own stories (active & archive)
        if (story.isExpired(nowMillis)) return false // Others NEVER see stories older than 24h
        if (story.authorId in blockedUserIds) return false
        if (authorProfile != null && viewerUid in authorProfile.blockedUserIds) return false

        return when (story.privacyMode) {
            StoryPrivacyMode.EVERYONE -> viewerUid !in story.hiddenUserIds
            StoryPrivacyMode.FOLLOWERS -> viewerFollowsAuthor && viewerUid !in story.hiddenUserIds
            StoryPrivacyMode.CLOSE_FOLLOWERS -> {
                val closeList = authorProfile?.closeFollowerIds.orEmpty()
                (viewerUid in closeList || viewerUid in story.allowedUserIds) && viewerUid !in story.hiddenUserIds
            }
            StoryPrivacyMode.SPECIFIC_USERS -> viewerUid in story.allowedUserIds
            StoryPrivacyMode.HIDE_FROM_USERS -> viewerUid !in story.hiddenUserIds
        }
    }

    /**
     * Groups active (non-expired) stories by author, placing unseen story rings first.
     */
    fun activeStoryBucketsForUser(
        stories: List<SocialStory>,
        viewerUid: String,
        profilesById: Map<String, PublicSocialProfile>,
        followingIds: Set<String>,
        blockedIds: Set<String>,
        nowMillis: Long = System.currentTimeMillis()
    ): List<Pair<String, List<SocialStory>>> {
        val activeVisible = stories.filter { story ->
            !story.isExpired(nowMillis) &&
                canUserViewStory(
                    story = story,
                    viewerUid = viewerUid,
                    authorProfile = profilesById[story.authorId],
                    viewerFollowsAuthor = story.authorId in followingIds,
                    blockedUserIds = blockedIds,
                    nowMillis = nowMillis
                )
        }.sortedBy { it.createdMillis }

        return activeVisible
            .groupBy { it.authorId }
            .entries
            .sortedWith(
                compareByDescending<Map.Entry<String, List<SocialStory>>> { it.key == viewerUid }
                    .thenByDescending { entry -> entry.value.any { viewerUid !in it.viewedByUserIds } }
                    .thenByDescending { entry -> entry.value.maxOfOrNull { it.createdMillis } ?: 0L }
            )
            .map { it.key to it.value }
    }

    /**
     * Private Archive: returns all expired & active stories owned strictly by the current account.
     */
    fun ownerArchiveStories(stories: List<SocialStory>, ownerUid: String): List<SocialStory> =
        stories.filter { it.authorId == ownerUid }.sortedByDescending { it.createdMillis }
}

/**
 * 4. Extensible Real-Time Call Architecture Interfaces (Section 3.4).
 * Clean abstraction ready for future WebRTC Audio/Video/Group Calls signaling without exposing
 * unfinished call buttons in the user interface.
 */
enum class RedLineCallType {
    VOICE,
    VIDEO,
    GROUP_VOICE,
    GROUP_VIDEO
}

enum class RedLineCallState {
    IDLE,
    RINGING,
    CONNECTING,
    ACTIVE,
    ENDED
}

data class RedLineCallSession(
    val callId: String,
    val conversationId: String,
    val type: RedLineCallType,
    val initiatorId: String,
    val participantIds: List<String>,
    val state: RedLineCallState = RedLineCallState.IDLE
)

interface RedLineCallSignalingProvider {
    val isRtcBackendProvisioned: Boolean
    suspend fun createCallSession(conversationId: String, type: RedLineCallType, participants: List<String>): Result<RedLineCallSession>
    suspend fun joinCallSession(callId: String): Result<Unit>
    suspend fun endCallSession(callId: String): Result<Unit>
}
