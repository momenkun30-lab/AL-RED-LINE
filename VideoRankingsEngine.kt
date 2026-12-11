package com.example.engine

import com.example.data.firebase.HeartsUiState
import com.example.model.BiText
import com.example.model.PublishedRankingEntry
import com.example.model.PublishedRankingRecord
import com.example.model.PublishedRankingStatus
import com.example.model.RedLineVideoItem
import com.example.model.VideoPrivacy
import com.example.ui.screens.RankingsBridgePayloadBuilder
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import kotlin.math.roundToLong

data class VideoTitleBadge(
    val titleId: String,
    val rankingId: String,
    val videoId: String,
    val position: Int,
    val labelAr: String,
    val labelEn: String,
    val tier: String,
    val kind: String,
    val dateText: String,
    val hearts: Int,
    val liked: Boolean
)

/**
 * Pure Kotlin + Firestore Video Rankings & Achievements Engine for AL RED LINE REELS.
 *
 * Computes real, reproducible video ranking tables solely from live `RedLineVideoItem` metrics
 * (views, engagement, watch-time retention, and real video categories), and resolves each video's
 * verified achievement titles (`reel.titles`) strictly keyed by `videoId`.
 *
 * Strictly forbids:
 * - Fabricating placeholder videos, synthetic engagement numbers, fake rank positions, or dates.
 * - Mixing creator personal titles (`author.titles`) with video achievement titles (`reel.titles`).
 */
object VideoRankingsEngine {

    const val MAX_ENTRIES_PER_TABLE = 100
    const val RANKING_TOP_VIEWS = "vid_top_views_global"
    const val RANKING_TOP_ENGAGED = "vid_top_engagement_global"
    const val RANKING_TOP_WATCH = "vid_top_watch_global"

    fun computeVideoRankings(
        videos: List<RedLineVideoItem>,
        currentUserId: String,
        followingUserIds: Set<String> = emptySet(),
        blockedUserIds: Set<String> = emptySet(),
        referenceNowMillis: Long = System.currentTimeMillis()
    ): List<PublishedRankingRecord> {
        val eligibleVideos = videos
            .asSequence()
            .distinctBy { it.id }
            .filter { video ->
                video.id.isNotBlank() &&
                    video.creatorId !in blockedUserIds &&
                    isAccessibleVideo(video, currentUserId, followingUserIds)
            }
            .toList()

        if (eligibleVideos.isEmpty()) return emptyList()

        val tables = mutableListOf<PublishedRankingRecord>()

        // 1. Most Viewed Videos (Global)
        val topViewed = eligibleVideos
            .filter { it.viewsCount > 0 }
            .sortedWith(
                compareByDescending<RedLineVideoItem> { it.viewsCount }
                    .thenByDescending { it.likedByUserIds.size }
                    .thenByDescending { it.createdMillis }
                    .thenBy { it.id }
            )
            .take(MAX_ENTRIES_PER_TABLE)

        if (topViewed.isNotEmpty()) {
            val latestTs = topViewed.maxOf { it.createdMillis }.takeIf { it > 0L } ?: referenceNowMillis
            tables += PublishedRankingRecord(
                rankingId = RANKING_TOP_VIEWS,
                title = BiText("الفيديوهات الأكثر مشاهدة", "Most Viewed Videos"),
                description = BiText(
                    "ترتيب الفيديوهات الأعلى مشاهدةً وتأثيراً على منصة AL RED LINE",
                    "Top-viewed videos on AL RED LINE ranked by verified real view counts"
                ),
                domainId = "videos",
                entityType = "VIDEO",
                spatialScope = "WORLD",
                spatialRegion = "World",
                temporalScope = "YEAR",
                temporalPeriod = yearFromMillis(latestTs),
                capacityLimit = MAX_ENTRIES_PER_TABLE,
                status = PublishedRankingStatus.PUBLISHED,
                entries = topViewed.mapIndexed { index, video ->
                    PublishedRankingEntry(
                        rank = index + 1,
                        entityId = video.id,
                        entityName = videoDisplayName(video),
                        score = video.viewsCount.toDouble(),
                        verified = true,
                        evidenceSummary = "${video.viewsCount} views"
                    )
                },
                createdBy = "system_video_rankings",
                approvedBy = "AL RED LINE Video Rankings Engine",
                publishedAtMs = latestTs
            )
        }

        // 2. Top Engaged Videos (Global)
        val topEngaged = eligibleVideos
            .map { video -> video to engagementScore(video) }
            .filter { (_, score) -> score > 0.0 }
            .sortedWith(
                compareByDescending<Pair<RedLineVideoItem, Double>> { it.second }
                    .thenByDescending { it.first.viewsCount }
                    .thenByDescending { it.first.createdMillis }
                    .thenBy { it.first.id }
            )
            .take(MAX_ENTRIES_PER_TABLE)

        if (topEngaged.isNotEmpty()) {
            val latestTs = topEngaged.maxOf { it.first.createdMillis }.takeIf { it > 0L } ?: referenceNowMillis
            tables += PublishedRankingRecord(
                rankingId = RANKING_TOP_ENGAGED,
                title = BiText("الفيديوهات الأعلى تفاعلاً", "Most Engaged Videos"),
                description = BiText(
                    "الفيديوهات الأعلى تفاعلاً بناءً على الإعجابات والتعليقات والمشاركات الحقيقية",
                    "Videos ranked by verified real likes, comments, and shares"
                ),
                domainId = "videos",
                entityType = "VIDEO",
                spatialScope = "WORLD",
                spatialRegion = "World",
                temporalScope = "YEAR",
                temporalPeriod = yearFromMillis(latestTs),
                capacityLimit = MAX_ENTRIES_PER_TABLE,
                status = PublishedRankingStatus.PUBLISHED,
                entries = topEngaged.mapIndexed { index, (video, score) ->
                    PublishedRankingEntry(
                        rank = index + 1,
                        entityId = video.id,
                        entityName = videoDisplayName(video),
                        score = score,
                        verified = true,
                        evidenceSummary = "score=${score.roundToLong()}"
                    )
                },
                createdBy = "system_video_rankings",
                approvedBy = "AL RED LINE Video Rankings Engine",
                publishedAtMs = latestTs
            )
        }

        // 3. Highest Watch-Time Retention Videos (Global)
        val topWatch = eligibleVideos
            .map { video -> video to averageWatchScore(video) }
            .filter { (video, score) -> video.watchTimeTotalSec > 0L && score > 0.0 }
            .sortedWith(
                compareByDescending<Pair<RedLineVideoItem, Double>> { it.second }
                    .thenByDescending { it.first.watchTimeTotalSec }
                    .thenByDescending { it.first.viewsCount }
                    .thenBy { it.first.id }
            )
            .take(MAX_ENTRIES_PER_TABLE)

        if (topWatch.isNotEmpty()) {
            val latestTs = topWatch.maxOf { it.first.createdMillis }.takeIf { it > 0L } ?: referenceNowMillis
            tables += PublishedRankingRecord(
                rankingId = RANKING_TOP_WATCH,
                title = BiText("الأعلى احتفاظاً بالمشاهدة", "Highest Watch-Time Videos"),
                description = BiText(
                    "الفيديوهات التي حققت أعلى متوسط مدة مشاهدة فعلية",
                    "Videos ranked by verified average viewer watch duration"
                ),
                domainId = "videos",
                entityType = "VIDEO",
                spatialScope = "WORLD",
                spatialRegion = "World",
                temporalScope = "YEAR",
                temporalPeriod = yearFromMillis(latestTs),
                capacityLimit = MAX_ENTRIES_PER_TABLE,
                status = PublishedRankingStatus.PUBLISHED,
                entries = topWatch.mapIndexed { index, (video, score) ->
                    PublishedRankingEntry(
                        rank = index + 1,
                        entityId = video.id,
                        entityName = videoDisplayName(video),
                        score = score,
                        verified = true,
                        evidenceSummary = "${video.watchTimeTotalSec}s watched"
                    )
                },
                createdBy = "system_video_rankings",
                approvedBy = "AL RED LINE Video Rankings Engine",
                publishedAtMs = latestTs
            )
        }

        // 4. Category-specific Top Videos (only for real non-blank categories that have qualifying metrics)
        val videosByCat = eligibleVideos
            .filter { it.category.isNotBlank() && (it.viewsCount > 0 || engagementScore(it) > 0.0) }
            .groupBy { normalizeCategorySlug(it.category) }

        videosByCat.forEach { (catSlug, catVideos) ->
            if (catSlug.isBlank() || catSlug == "general") return@forEach
            val sortedCat = catVideos
                .sortedWith(
                    compareByDescending<RedLineVideoItem> { it.viewsCount * 1.5 + engagementScore(it) }
                        .thenByDescending { it.createdMillis }
                        .thenBy { it.id }
                )
                .take(MAX_ENTRIES_PER_TABLE)
            if (sortedCat.isNotEmpty()) {
                val rawCatName = sortedCat.first().category.trim()
                val (catAr, catEn) = localizedCategoryTitle(catSlug, rawCatName)
                val latestTs = sortedCat.maxOf { it.createdMillis }.takeIf { it > 0L } ?: referenceNowMillis
                tables += PublishedRankingRecord(
                    rankingId = "vid_cat_${catSlug}_global",
                    title = BiText("أفضل فيديوهات $catAr", "Top $catEn Videos"),
                    description = BiText(
                        "ترتيب الفيديوهات المعتمدة في فئة $catAr",
                        "Top verified videos in the $catEn category"
                    ),
                    domainId = "videos",
                    entityType = "VIDEO",
                    spatialScope = "WORLD",
                    spatialRegion = "World",
                    temporalScope = "YEAR",
                    temporalPeriod = yearFromMillis(latestTs),
                    capacityLimit = MAX_ENTRIES_PER_TABLE,
                    status = PublishedRankingStatus.PUBLISHED,
                    entries = sortedCat.mapIndexed { index, video ->
                        val composite = video.viewsCount * 1.5 + engagementScore(video)
                        PublishedRankingEntry(
                            rank = index + 1,
                            entityId = video.id,
                            entityName = videoDisplayName(video),
                            score = composite,
                            verified = true,
                            evidenceSummary = "cat=$catSlug"
                        )
                    },
                    createdBy = "system_video_rankings",
                    approvedBy = "AL RED LINE Video Rankings Engine",
                    publishedAtMs = latestTs
                )
            }
        }

        return tables
    }

    /**
     * Extracts all verified achievement titles (`reel.titles`) for a single `videoId`, merging
     * Firestore-published VIDEO rankings and computed `VideoRankingsEngine` tables.
     *
     * Keyed strictly by `videoId` — NEVER includes author titles (`userId`).
     */
    fun extractVideoTitles(
        videoId: String,
        computedVideoRankings: List<PublishedRankingRecord>,
        firestorePublishedRankings: List<PublishedRankingRecord>,
        heartsState: HeartsUiState
    ): List<VideoTitleBadge> {
        if (videoId.isBlank()) return emptyList()

        val combinedTables = linkedMapOf<String, PublishedRankingRecord>()
        firestorePublishedRankings
            .filter {
                it.status == PublishedRankingStatus.PUBLISHED &&
                    (it.entityType.equals("VIDEO", ignoreCase = true) ||
                        it.domainId.equals("videos", ignoreCase = true))
            }
            .forEach { combinedTables[it.rankingId] = it }

        computedVideoRankings.forEach { rec ->
            combinedTables.putIfAbsent(rec.rankingId, rec)
        }

        val badges = mutableListOf<VideoTitleBadge>()
        val seenTitleIds = hashSetOf<String>()

        combinedTables.values.forEach { table ->
            val matchedEntry = table.entries.firstOrNull { entry ->
                entry.entityId == videoId && entry.rank in 1..MAX_ENTRIES_PER_TABLE && entry.verified
            } ?: return@forEach

            val titleId = RankingsBridgePayloadBuilder.canonicalTitleId(table.rankingId, matchedEntry.rank)
            if (!seenTitleIds.add(titleId)) return@forEach

            val labelAr = table.title.ar.trim().ifBlank { table.title.en.trim() }
            val labelEn = table.title.en.trim().ifBlank { table.title.ar.trim() }
            if (labelAr.isBlank() && labelEn.isBlank()) return@forEach

            val dateText = formatAchievementDate(table.publishedAtMs, table.temporalPeriod)
            badges += VideoTitleBadge(
                titleId = titleId,
                rankingId = table.rankingId,
                videoId = videoId,
                position = matchedEntry.rank,
                labelAr = labelAr,
                labelEn = labelEn,
                tier = tierForRank(matchedEntry.rank),
                kind = kindForRanking(table),
                dateText = dateText,
                hearts = (heartsState.titleHeartCounts[titleId] ?: 0).coerceAtLeast(0),
                liked = titleId in heartsState.likedTitleIds
            )
        }

        return badges.sortedWith(
            compareBy<VideoTitleBadge> { it.position }
                .thenByDescending { it.hearts }
                .thenBy { it.rankingId }
        )
    }

    fun isAccessibleVideo(
        video: RedLineVideoItem,
        currentUserId: String,
        followingUserIds: Set<String>
    ): Boolean {
        if (video.creatorId == currentUserId) return true
        return when (video.privacy) {
            VideoPrivacy.PUBLIC -> true
            VideoPrivacy.FOLLOWERS -> video.creatorId in followingUserIds
            VideoPrivacy.PRIVATE -> false
        }
    }

    fun engagementScore(video: RedLineVideoItem): Double =
        (video.likedByUserIds.size * 2.0) +
            (video.commentsCount.coerceAtLeast(0) * 3.0) +
            (video.sharesCount.coerceAtLeast(0) * 4.0)

    fun averageWatchScore(video: RedLineVideoItem): Double {
        if (video.watchTimeTotalSec <= 0L) return 0.0
        val denominator = video.watchSessionsCount.coerceAtLeast(1)
        return video.watchTimeTotalSec.toDouble() / denominator.toDouble()
    }

    private fun videoDisplayName(video: RedLineVideoItem): String =
        video.title.trim()
            .ifBlank { video.description.trim().take(48) }
            .ifBlank { video.creatorName.trim() }
            .ifBlank { video.id }

    private fun normalizeCategorySlug(raw: String): String =
        raw.trim().lowercase(Locale.ROOT)
            .replace(Regex("[^a-z0-9_]+"), "_")
            .trim('_')

    private fun localizedCategoryTitle(slug: String, fallback: String): Pair<String, String> = when (slug) {
        "sports", "sport", "football" -> "الرياضة" to "Sports"
        "gaming", "games", "esports" -> "الألعاب" to "Gaming"
        "education", "learn", "science" -> "التعليم" to "Education"
        "entertainment", "comedy", "fun" -> "الترفيه" to "Entertainment"
        "news" -> "الأخبار" to "News"
        "tech", "technology", "ai", "coding" -> "التقنية" to "Tech"
        "music" -> "الموسيقى" to "Music"
        "travel", "tourism" -> "السفر" to "Travel"
        else -> fallback to fallback
    }

    private fun tierForRank(rank: Int): String = when {
        rank == 1 -> "legend"
        rank in 2..3 -> "gold"
        rank in 4..10 -> "emerald"
        else -> "silver"
    }

    private fun kindForRanking(table: PublishedRankingRecord): String {
        val domain = table.domainId.lowercase(Locale.ROOT)
        return when {
            domain.contains("scien") || domain.contains("tech") -> "scientific"
            domain.contains("hist") -> "historical"
            table.spatialScope.equals("WORLD", ignoreCase = true) -> "achievement"
            else -> "achievement"
        }
    }

    private fun yearFromMillis(millis: Long): String {
        if (millis <= 0L) return ""
        val cal = Calendar.getInstance().apply { timeInMillis = millis }
        return cal.get(Calendar.YEAR).toString()
    }

    private fun formatAchievementDate(publishedAtMs: Long, temporalPeriod: String): String {
        if (publishedAtMs > 0L) {
            return runCatching {
                SimpleDateFormat("yyyy/M/d", Locale.US).format(Date(publishedAtMs))
            }.getOrDefault("")
        }
        return temporalPeriod.trim()
    }
}
