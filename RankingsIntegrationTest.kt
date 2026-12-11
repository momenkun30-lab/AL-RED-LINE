package com.example

import com.example.data.firebase.FirestoreHeartsRepository
import com.example.data.firebase.HeartsUiState
import com.example.engine.SpatialEngine
import com.example.model.BiText
import com.example.model.CategoryItem
import com.example.model.GlobalManagedEntity
import com.example.model.IdentityDomainDefinition
import com.example.model.PublicSocialProfile
import com.example.model.PublishedRankingEntry
import com.example.model.PublishedRankingRecord
import com.example.model.PublishedRankingStatus
import com.example.ui.screens.RankingsBridgePayloadBuilder
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import java.io.File

@RunWith(RobolectricTestRunner::class)
class RankingsIntegrationTest {

    @Test
    fun rankingsHtmlAssetExistsAndContainsZeroSampleData() {
        val candidates = listOf(
            File("src/main/assets/rankings.html"),
            File("app/src/main/assets/rankings.html")
        )
        val htmlFile = candidates.firstOrNull { it.exists() }
        assertTrue("Expected clean rankings.html asset to exist", htmlFile != null)

        val content = htmlFile!!.readText(Charsets.UTF_8)
        assertTrue("rankings.html must expose window.ALRL_RANKINGS", content.contains("ALRL_RANKINGS"))
        assertTrue("rankings.html must expose unified ALRLTitles heart bridge", content.contains("ALRLTitles"))

        // Verify ALL preview/sample data markers were stripped
        assertFalse("Sample data comment header must be stripped", content.contains("ALRL SAMPLE DATA"))
        assertFalse("Sample ranking fb-players must not exist", content.contains("fb-players"))
        assertFalse("Sample ranking doctors-world must not exist", content.contains("doctors-world"))
        assertFalse("Preview toast helper must not exist", content.contains("pv-toast"))
    }

    @Test
    fun payloadBuilderProducesZeroRankingsWhenFirestoreHasNone() {
        val spatialEngine = SpatialEngine()
        val payload = RankingsBridgePayloadBuilder.buildUpdatePayload(
            userDisplayName = "طارق العلي",
            userAvatarBase64 = "",
            unreadMessagesCount = 4,
            geoNodes = spatialEngine.allNodes(),
            categories = listOf(
                CategoryItem(
                    id = "sports",
                    title = BiText("الرياضة", "Sports"),
                    top100Title = BiText("أفضل 100 في الرياضة", "Top 100 Sports"),
                    group = com.example.model.CategoryGroup.entries.first(),
                    iconKey = "sports",
                    isFeaturedTop100 = true,
                    entityCountLabel = "100"
                )
            ),
            domains = listOf(
                IdentityDomainDefinition(
                    domainId = "science",
                    name = BiText("العلوم", "Science"),
                    description = BiText("وصف", "Desc"),
                    iconKey = "science",
                    accentHex = "#FF2233"
                )
            ),
            publishedRankings = emptyList(),
            globalEntities = emptyList(),
            publicProfiles = emptyList(),
            heartsState = HeartsUiState()
        )

        val userObj = payload.getJSONObject("user")
        assertEquals("طارق العلي", userObj.getString("fullName"))
        assertEquals(4, userObj.getInt("messages"))

        assertTrue("Real geo entities must be populated from SpatialEngine", payload.getJSONArray("entities").length() > 0)
        assertTrue("Real fields/domains must be populated", payload.getJSONArray("fields").length() >= 2)
        assertEquals(
            "Zero fake rankings should be injected when Firestore published_rankings is empty",
            0,
            payload.getJSONArray("rankings").length()
        )
    }

    @Test
    fun payloadBuilderPreservesExactRankOrderAndSeparatesTitleFromTableHearts() {
        val spatialEngine = SpatialEngine()
        val rankingId = "world_football_2025"
        val titleIdRank1 = RankingsBridgePayloadBuilder.canonicalTitleId(rankingId, 1)
        val titleIdRank2 = RankingsBridgePayloadBuilder.canonicalTitleId(rankingId, 2)

        val record = PublishedRankingRecord(
            rankingId = rankingId,
            title = BiText("أفضل لاعبي كرة القدم في العالم 2025", "Best Football Players 2025"),
            description = BiText("معيار رسمي", "Official criterion"),
            domainId = "sports",
            entityType = "PERSON",
            spatialScope = "WORLD",
            spatialRegion = "WORLD",
            temporalScope = "YEAR",
            temporalPeriod = "2025",
            status = PublishedRankingStatus.PUBLISHED,
            entries = listOf(
                // Intentionally unsorted input to verify strict ascending rank sorting
                PublishedRankingEntry(rank = 3, entityId = "ent_3", entityName = "المركز الثالث", score = 90.0),
                PublishedRankingEntry(rank = 1, entityId = "ent_1", entityName = "المركز الأول", score = 99.0),
                PublishedRankingEntry(rank = 2, entityId = "ent_2", entityName = "المركز الثاني", score = 95.0)
            )
        )

        val profiles = listOf(
            PublicSocialProfile(
                userId = "uid_player_1",
                displayName = "المركز الأول",
                linkedEntityId = "ent_1",
                avatarBase64 = "https://example.com/p1.jpg"
            )
        )

        val globalEntities = listOf(
            GlobalManagedEntity(
                entityId = "ent_2",
                entityType = "PERSON",
                domainId = "sports",
                name = BiText("المركز الثاني", "Rank 2"),
                countryOrOrigin = BiText("الأردن", "Jordan"),
                summary = BiText("ملخص", "Summary")
            )
        )

        val heartsState = HeartsUiState(
            titleHeartCounts = mapOf(titleIdRank1 to 42, titleIdRank2 to 7),
            likedTitleIds = setOf(titleIdRank1),
            tableHeartCounts = mapOf(rankingId to 120),
            likedTableIds = setOf(rankingId)
        )

        val payload = RankingsBridgePayloadBuilder.buildUpdatePayload(
            userDisplayName = "Admin",
            userAvatarBase64 = "",
            unreadMessagesCount = 0,
            geoNodes = spatialEngine.allNodes(),
            categories = emptyList(),
            domains = emptyList(),
            publishedRankings = listOf(record),
            globalEntities = globalEntities,
            publicProfiles = profiles,
            heartsState = heartsState
        )

        val rankings = payload.getJSONArray("rankings")
        assertEquals(1, rankings.length())
        val r0 = rankings.getJSONObject(0)
        assertEquals(rankingId, r0.getString("id"))
        assertEquals(120, r0.getInt("hearts"))
        assertTrue(r0.getBoolean("liked"))
        assertEquals(3, r0.getInt("total"))

        val entries = r0.getJSONArray("entries")
        assertEquals(3, entries.length())
        assertEquals(1, entries.getJSONObject(0).getInt("position"))
        assertEquals("uid_player_1", entries.getJSONObject(0).getString("personId"))
        assertEquals(42, entries.getJSONObject(0).getInt("hearts"))
        assertTrue(entries.getJSONObject(0).getBoolean("titleLiked"))

        assertEquals(2, entries.getJSONObject(1).getInt("position"))
        assertEquals("ent_2", entries.getJSONObject(1).getString("entityRef"))
        assertEquals(7, entries.getJSONObject(1).getInt("hearts"))
        assertFalse(entries.getJSONObject(1).getBoolean("titleLiked"))

        assertEquals(3, entries.getJSONObject(2).getInt("position"))
        assertEquals(0, entries.getJSONObject(2).getInt("hearts"))
    }

    @Test
    fun payloadBuilderBlocksUnsafeImageSchemesAndServesLazySlicesUpTo100() {
        assertEquals("", RankingsBridgePayloadBuilder.safeImageUrl("javascript:alert(1)"))
        assertEquals("", RankingsBridgePayloadBuilder.safeImageUrl("file:///etc/passwd"))
        assertEquals("https://cdn.alredline.app/a.png", RankingsBridgePayloadBuilder.safeImageUrl("https://cdn.alredline.app/a.png"))

        val manyEntries = (1..100).map { pos ->
            PublishedRankingEntry(rank = pos, entityId = "e_$pos", entityName = "Member $pos", score = (101 - pos).toDouble())
        }
        val record = PublishedRankingRecord(
            rankingId = "top_100_test",
            title = BiText("أفضل 100", "Top 100"),
            description = BiText("", ""),
            domainId = "science",
            entityType = "PERSON",
            spatialScope = "WORLD",
            spatialRegion = "WORLD",
            temporalScope = "YEAR",
            temporalPeriod = "2025",
            entries = manyEntries
        )

        val slice = RankingsBridgePayloadBuilder.buildEntriesSlicePayload(
            record = record,
            from = 16,
            to = 30,
            publicProfiles = emptyList(),
            globalEntities = emptyList(),
            heartsState = HeartsUiState()
        )
        val rankingPatch = slice.getJSONArray("rankings").getJSONObject(0)
        assertEquals(100, rankingPatch.getInt("total"))
        val sliceEntries = rankingPatch.getJSONArray("entries")
        assertEquals(15, sliceEntries.length())
        assertEquals(16, sliceEntries.getJSONObject(0).getInt("position"))
        assertEquals(30, sliceEntries.getJSONObject(14).getInt("position"))
    }

    @Test
    fun firestoreHeartDocIdsAreDeterministicAndSanitized() {
        val cleanTitleId = FirestoreHeartsRepository.sanitizeKey("world/2025:1")
        assertFalse(cleanTitleId.contains("/"))
        assertEquals("world_2025:1__user_99", FirestoreHeartsRepository.compositeDocId(cleanTitleId, "user_99"))
        assertEquals("rank_abc__user_99", FirestoreHeartsRepository.compositeDocId("rank_abc", "user_99"))
    }

    @Test
    fun payloadBuilderIncludesVideosCategoryVideoEntityTypeAndComputedVideoRankings() {
        val spatialEngine = SpatialEngine()
        val video = com.example.model.RedLineVideoItem(
            id = "vid_rank_1",
            creatorId = "creator_1",
            creatorName = "Tariq",
            title = "اختبار التصنيف المرئي",
            description = "وصف الفيديو التجريبي للاختبار",
            category = "Tech",
            videoStreamUrl = "https://cdn.alredline.app/videos/vid_rank_1.mp4",
            coverBase64 = "https://cdn.alredline.app/covers/vid_rank_1.jpg",
            viewsCount = 2400,
            likedByUserIds = listOf("u1", "u2"),
            watchTimeTotalSec = 1800,
            watchSessionsCount = 30
        )
        val payload = RankingsBridgePayloadBuilder.buildUpdatePayload(
            userDisplayName = "Admin",
            userAvatarBase64 = "",
            unreadMessagesCount = 0,
            geoNodes = spatialEngine.allNodes(),
            categories = emptyList(),
            domains = emptyList(),
            publishedRankings = emptyList(),
            globalEntities = emptyList(),
            publicProfiles = listOf(
                PublicSocialProfile(userId = "vid_rank_1", displayName = "Wrong Person Match")
            ),
            heartsState = HeartsUiState(),
            videos = listOf(video),
            currentUserId = "viewer_1"
        )

        val cats = payload.getJSONArray("categories")
        val types = payload.getJSONArray("entityTypes")
        assertTrue((0 until cats.length()).any { cats.getJSONObject(it).getString("id") == "videos" })
        assertTrue((0 until types.length()).any { types.getJSONObject(it).getString("id") == "video" })

        val rankings = payload.getJSONArray("rankings")
        val topViews = (0 until rankings.length())
            .map { rankings.getJSONObject(it) }
            .first { it.getString("id") == com.example.engine.VideoRankingsEngine.RANKING_TOP_VIEWS }
        assertEquals("videos", topViews.getString("category"))
        assertEquals("video", topViews.getString("entityType"))

        val entry0 = topViews.getJSONArray("entries").getJSONObject(0)
        assertEquals("video", entry0.getString("type"))
        assertEquals("vid_rank_1", entry0.getString("entityRef"))
        assertFalse("Video ranking entry must never emit personId", entry0.has("personId"))
        assertEquals("https://cdn.alredline.app/covers/vid_rank_1.jpg", entry0.getString("photo"))
    }
}
