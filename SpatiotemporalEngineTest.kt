package com.example

import com.example.data.DemoLedgerData
import com.example.engine.*
import com.example.model.BiText
import com.example.model.EntityType
import org.junit.Assert.*
import org.junit.Before
import org.junit.Test

class SpatiotemporalEngineTest {

    private lateinit var spatialEngine: SpatialEngine
    private lateinit var temporalEngine: TemporalEngine
    private lateinit var engine: SpatiotemporalClassificationEngine

    @Before
    fun setUp() {
        spatialEngine = SpatialEngine()
        temporalEngine = TemporalEngine()
        engine = SpatiotemporalClassificationEngine(spatialEngine, temporalEngine)
    }

    @Test
    fun `spatial hierarchy validates every default node chain to world with verified coordinates and bounds`() {
        val allNodes = spatialEngine.allNodes()
        assertTrue("Expected rich geographic catalog", allNodes.size >= 40)

        allNodes.forEach { node ->
            assertTrue(
                "Hierarchy validation failed for ${node.id}",
                spatialEngine.validateNodeHierarchy(node.id)
            )
        }

        // Verify exact ancestry: Tunis -> Tunis Governorate -> Tunisia -> Africa -> World
        val tunisAncestry = spatialEngine.ancestryPath("city:tn:tunis").map { it.id }
        assertEquals(
            listOf("city:tn:tunis", "state:tn:tunis", "country:tn", "continent:af", "world"),
            tunisAncestry
        )

        // Verify coordinate-based quadrant and hemisphere derivation across all 4 quadrants
        assertEquals(SpatialEngine.QUAD_NE, spatialEngine.deriveQuadrantId(GeoCoordinate(36.8, 10.18)))
        assertEquals(SpatialEngine.HEMI_EAST, spatialEngine.deriveHemisphereId(GeoCoordinate(36.8, 10.18)))

        assertEquals(SpatialEngine.QUAD_NW, spatialEngine.deriveQuadrantId(GeoCoordinate(37.77, -122.41)))
        assertEquals(SpatialEngine.HEMI_WEST, spatialEngine.deriveHemisphereId(GeoCoordinate(37.77, -122.41)))

        assertEquals(SpatialEngine.QUAD_SE, spatialEngine.deriveQuadrantId(GeoCoordinate(-33.86, 151.20)))
        assertEquals(SpatialEngine.HEMI_EAST, spatialEngine.deriveHemisphereId(GeoCoordinate(-33.86, 151.20)))

        assertEquals(SpatialEngine.QUAD_SW, spatialEngine.deriveQuadrantId(GeoCoordinate(-23.55, -46.63)))
        assertEquals(SpatialEngine.HEMI_WEST, spatialEngine.deriveHemisphereId(GeoCoordinate(-23.55, -46.63)))

        // Dual verification: spoofed coordinates outside Tunisia bounds must NOT match country:tn
        assertFalse(
            spatialEngine.isLocationInScope(
                geoNodeId = "city:tn:tunis",
                coordinate = GeoCoordinate(35.6762, 139.6503), // Tokyo coordinates!
                targetScopeId = "country:tn"
            )
        )
    }

    @Test
    fun `temporal engine accurately computes all 11 granularities custom ranges and achieved vs projected status`() {
        val y2026 = temporalEngine.toInterval(TemporalScope.Year(2026))
        assertEquals(EngineDate(2026, 1, 1), y2026.start)
        assertEquals(EngineDate(2026, 12, 31), y2026.end)

        val h1Decade = temporalEngine.toInterval(TemporalScope.FirstHalfDecade(2023))
        assertEquals(EngineDate(2020, 1, 1), h1Decade.start)
        assertEquals(EngineDate(2024, 12, 31), h1Decade.end)

        val h2Decade = temporalEngine.toInterval(TemporalScope.SecondHalfDecade(2026))
        assertEquals(EngineDate(2025, 1, 1), h2Decade.start)
        assertEquals(EngineDate(2029, 12, 31), h2Decade.end)

        val fullDecade = temporalEngine.toInterval(TemporalScope.FullDecade(2020))
        assertEquals(EngineDate(2020, 1, 1), fullDecade.start)
        assertEquals(EngineDate(2029, 12, 31), fullDecade.end)

        val h1Century21 = temporalEngine.toInterval(TemporalScope.FirstHalfCentury(21))
        assertEquals(EngineDate(2001, 1, 1), h1Century21.start)
        assertEquals(EngineDate(2050, 12, 31), h1Century21.end)

        val h2Century21 = temporalEngine.toInterval(TemporalScope.SecondHalfCentury(21))
        assertEquals(EngineDate(2051, 1, 1), h2Century21.start)
        assertEquals(EngineDate(2100, 12, 31), h2Century21.end)

        val fullCentury21 = temporalEngine.toInterval(TemporalScope.FullCentury(21))
        assertEquals(EngineDate(2001, 1, 1), fullCentury21.start)
        assertEquals(EngineDate(2100, 12, 31), fullCentury21.end)

        val h1Mill3 = temporalEngine.toInterval(TemporalScope.FirstHalfMillennium(3))
        assertEquals(EngineDate(2001, 1, 1), h1Mill3.start)
        assertEquals(EngineDate(2500, 12, 31), h1Mill3.end)

        val h2Mill3 = temporalEngine.toInterval(TemporalScope.SecondHalfMillennium(3))
        assertEquals(EngineDate(2501, 1, 1), h2Mill3.start)
        assertEquals(EngineDate(3000, 12, 31), h2Mill3.end)

        val fullMill3 = temporalEngine.toInterval(TemporalScope.FullMillennium(3))
        assertEquals(EngineDate(2001, 1, 1), fullMill3.start)
        assertEquals(EngineDate(3000, 12, 31), fullMill3.end)

        val fullHist = temporalEngine.toInterval(TemporalScope.FullHistory)
        assertTrue(fullHist.contains(EngineDate(737, 1, 1)))
        assertTrue(fullHist.contains(EngineDate(2026, 11, 25)))
        assertTrue(fullHist.contains(EngineDate(2035, 1, 1)))

        // Custom start/end range (even if passed reversed, normalizes cleanly)
        val custom = temporalEngine.toInterval(
            TemporalScope.CustomRange(EngineDate(2026, 6, 30), EngineDate(2024, 3, 15))
        )
        assertEquals(EngineDate(2024, 3, 15), custom.start)
        assertEquals(EngineDate(2026, 6, 30), custom.end)
        assertTrue(custom.contains(EngineDate(2025, 8, 1)))
        assertFalse(custom.contains(EngineDate(2026, 7, 1)))

        // Achieved vs Projected distinction
        val ref = EngineDate(2026, 11, 25)
        assertEquals(
            AchievementTemporalStatus.ACHIEVED,
            temporalEngine.classifyStatus(EngineDate(2026, 11, 24), false, ref)
        )
        assertEquals(
            AchievementTemporalStatus.PROJECTED,
            temporalEngine.classifyStatus(EngineDate(2027, 6, 1), false, ref)
        )
        assertEquals(
            AchievementTemporalStatus.PROJECTED,
            temporalEngine.classifyStatus(EngineDate(2026, 11, 20), true, ref)
        )
    }

    @Test
    fun `canonical example 1 - top 100 Free Fire players in Europe during 2026`() {
        val dataset = buildSeedEntries() + listOf(
            // Non-European competitor in 2026 (must be excluded)
            ClassifiedEntityEntry(
                entityId = "ff_tokyo_2026",
                categoryId = "games",
                entityType = EntityType.GAME_PLAYER,
                classificationIds = setOf("cls_free_fire_players"),
                geoNodeId = "city:jp:tokyo",
                coordinate = GeoCoordinate(35.6762, 139.6503),
                score = 99.9,
                eventDate = EngineDate(2026, 10, 1)
            )
        )

        val result = engine.rank(
            ClassificationQuery(
                classificationId = "cls_free_fire_players",
                spatialScopeId = "continent:eu",
                temporalScope = TemporalScope.Year(2026),
                limit = 100
            ),
            dataset
        )

        assertEquals(6, result.rankedEntries.size)
        assertEquals("ent_alex_falco", result.rankedEntries[0].entry.entityId)
        assertEquals(1, result.rankedEntries[0].rank)
        assertEquals("ent_marcus_red", result.rankedEntries[1].entry.entityId)
        assertEquals("ent_elena_nova", result.rankedEntries[2].entry.entityId)
        assertTrue(result.rankedEntries.none { it.entry.entityId == "ff_tokyo_2026" })
        // 2027 projected player excluded from strict Year(2026) query
        assertTrue(result.rankedEntries.none { it.entry.entityId == "ent_viktor_2027" })

        // Expanding to 2nd Half of Decade (2025-2029) includes BOTH achieved 2026 & projected 2027 together!
        val decadeResult = engine.rank(
            ClassificationQuery(
                classificationId = "cls_free_fire_players",
                spatialScopeId = "continent:eu",
                temporalScope = TemporalScope.SecondHalfDecade(2020),
                includeProjected = true,
                limit = 100
            ),
            dataset
        )
        assertEquals(7, decadeResult.rankedEntries.size)
        assertEquals(6, decadeResult.achievedCount)
        assertEquals(1, decadeResult.projectedCount)
        val viktor = decadeResult.rankedEntries.first { it.entry.entityId == "ent_viktor_2027" }
        assertEquals(AchievementTemporalStatus.PROJECTED, viktor.temporalStatus)
        assertEquals(3, viktor.rank) // 95.6 sits between Marcus (96.8) and Elena (94.2)
    }

    @Test
    fun `canonical example 2 - top 100 schools in the history of Tunisia`() {
        val dataset = buildSeedEntries()
        val result = engine.rank(
            ClassificationQuery(
                classificationId = "cls_schools_excellence",
                spatialScopeId = "country:tn",
                temporalScope = TemporalScope.FullHistory,
                limit = 100
            ),
            dataset
        )

        assertEquals(3, result.rankedEntries.size)
        assertEquals("ent_zitouna_academy", result.rankedEntries[0].entry.entityId) // 737 CE
        assertEquals("ent_sadiki_college", result.rankedEntries[1].entry.entityId)  // 1875 CE
        assertEquals("ent_pioneer_sfax", result.rankedEntries[2].entry.entityId)    // 2025 CE
        // UK Cambridge Academy must NOT appear in Tunisia
        assertTrue(result.rankedEntries.none { it.entry.entityId == "ent_lumina_academy" })
    }

    @Test
    fun `canonical example 3 - top 100 companies in the world during 1st half of 21st century`() {
        val dataset = buildSeedEntries() + listOf(
            // 20th century company (1995) — excluded from 2001..2050
            ClassifiedEntityEntry(
                entityId = "corp_1995_legacy",
                categoryId = "companies",
                entityType = EntityType.COMPANY,
                classificationIds = setOf("cls_global_companies"),
                geoNodeId = "city:us:sf",
                coordinate = GeoCoordinate(37.7749, -122.4194),
                score = 99.9,
                eventDate = EngineDate(1995, 5, 1)
            ),
            // 2nd half of 21st century (2055) — excluded from 2001..2050
            ClassifiedEntityEntry(
                entityId = "corp_2055_future",
                categoryId = "companies",
                entityType = EntityType.COMPANY,
                classificationIds = setOf("cls_global_companies"),
                geoNodeId = "city:jp:tokyo",
                coordinate = GeoCoordinate(35.6762, 139.6503),
                score = 99.8,
                eventDate = EngineDate(2055, 1, 1),
                explicitProjected = true
            )
        )

        val result = engine.rank(
            ClassificationQuery(
                classificationId = "cls_global_companies",
                spatialScopeId = SpatialEngine.WORLD_ID,
                temporalScope = TemporalScope.FirstHalfCentury(21),
                includeProjected = true,
                limit = 100
            ),
            dataset
        )

        assertEquals(3, result.rankedEntries.size)
        assertEquals(2, result.achievedCount)
        assertEquals(1, result.projectedCount)
        assertEquals("ent_technova_corp", result.rankedEntries[0].entry.entityId)
        assertEquals(AchievementTemporalStatus.ACHIEVED, result.rankedEntries[0].temporalStatus)
        assertEquals("ent_aether_robotics", result.rankedEntries[1].entry.entityId)
        assertEquals("ent_helios_quantum", result.rankedEntries[2].entry.entityId)
        assertEquals(AchievementTemporalStatus.PROJECTED, result.rankedEntries[2].temporalStatus)
    }

    @Test
    fun `simultaneous multi-scope ranking proves entity is #1 City, #5 Country, #10 Continent, and #40 World without conflict`() {
        val entries = mutableListOf<ClassifiedEntityEntry>()

        // Target entity in Tunis, Tunisia, Africa (score 800.0)
        val targetId = "hero_tunis_entity"
        entries.add(
            ClassifiedEntityEntry(
                entityId = targetId,
                categoryId = "schools",
                entityType = EntityType.SCHOOL,
                classificationIds = setOf("cls_schools_excellence", "cls_historical_pioneers"),
                geoNodeId = "city:tn:tunis",
                coordinate = GeoCoordinate(36.8065, 10.1815),
                score = 800.0,
                eventDate = EngineDate(2026, 6, 1)
            )
        )

        // 2 lower-scored competitors in Tunis (so target is #1 in city:tn:tunis)
        repeat(2) { i ->
            entries.add(
                ClassifiedEntityEntry(
                    entityId = "tunis_lower_$i",
                    categoryId = "schools",
                    entityType = EntityType.SCHOOL,
                    classificationIds = setOf("cls_schools_excellence"),
                    geoNodeId = "city:tn:tunis",
                    coordinate = GeoCoordinate(36.8065, 10.1815),
                    score = 700.0 - i,
                    eventDate = EngineDate(2026, 6, 1)
                )
            )
        }

        // 4 higher-scored competitors in Sfax, Tunisia (so target is #5 in country:tn)
        repeat(4) { i ->
            entries.add(
                ClassifiedEntityEntry(
                    entityId = "sfax_higher_$i",
                    categoryId = "schools",
                    entityType = EntityType.SCHOOL,
                    classificationIds = setOf("cls_schools_excellence"),
                    geoNodeId = "city:tn:sfax",
                    coordinate = GeoCoordinate(34.7406, 10.7603),
                    score = 900.0 - i,
                    eventDate = EngineDate(2026, 6, 1)
                )
            )
        }

        // Register a second African country (Morocco -> Casablanca) dynamically for 5 more higher-scored African peers
        spatialEngine.registerNode(
            GeoNode("country:ma", GeoTier.COUNTRY, "MA", BiText("المغرب", "Morocco"), "continent:af", GeoCoordinate(31.8, -7.1), GeoBoundingBox(27.0, 36.0, -13.5, -1.0))
        )
        spatialEngine.registerNode(
            GeoNode("state:ma:cas", GeoTier.STATE, "MA-06", BiText("الدار البيضاء", "Casablanca-Settat"), "country:ma", GeoCoordinate(33.57, -7.59), GeoBoundingBox(33.0, 34.0, -8.5, -7.0))
        )
        spatialEngine.registerNode(
            GeoNode("city:ma:casablanca", GeoTier.CITY, "CAS", BiText("الدار البيضاء", "Casablanca"), "state:ma:cas", GeoCoordinate(33.5731, -7.5898), GeoBoundingBox(33.45, 33.68, -7.72, -7.45))
        )

        // 5 higher-scored competitors in Casablanca, Africa (4 in Sfax + 5 in Morocco = 9 ahead in Africa -> target is #10 in continent:af!)
        repeat(5) { i ->
            entries.add(
                ClassifiedEntityEntry(
                    entityId = "africa_higher_$i",
                    categoryId = "schools",
                    entityType = EntityType.SCHOOL,
                    classificationIds = setOf("cls_schools_excellence"),
                    geoNodeId = "city:ma:casablanca",
                    coordinate = GeoCoordinate(33.5731, -7.5898),
                    score = 950.0 - i,
                    eventDate = EngineDate(2026, 6, 1)
                )
            )
        }

        // 30 higher-scored competitors in Europe/Asia (9 ahead in Africa + 30 outside Africa = 39 ahead globally -> target is #40 in World!)
        repeat(30) { i ->
            entries.add(
                ClassifiedEntityEntry(
                    entityId = "world_higher_$i",
                    categoryId = "schools",
                    entityType = EntityType.SCHOOL,
                    classificationIds = setOf("cls_schools_excellence"),
                    geoNodeId = "city:fr:paris",
                    coordinate = GeoCoordinate(48.8566, 2.3522),
                    score = 990.0 - i * 0.1,
                    eventDate = EngineDate(2026, 6, 1)
                )
            )
        }

        val standings = engine.computeMultiScopeStandings(
            entityId = targetId,
            classificationId = "cls_schools_excellence",
            temporalScope = TemporalScope.Year(2026),
            entries = entries
        )

        val byTier = standings.associateBy { it.scopeNode.tier }
        assertEquals(1, byTier[GeoTier.CITY]?.rank)
        assertEquals(1, byTier[GeoTier.STATE]?.rank)
        assertEquals(5, byTier[GeoTier.COUNTRY]?.rank)
        assertEquals(10, byTier[GeoTier.CONTINENT]?.rank)
        assertEquals(40, byTier[GeoTier.WORLD]?.rank)

        // Simultaneous second classification membership without conflict
        val allClassifications = engine.computeAllClassificationsForEntity(
            entityId = targetId,
            temporalScope = TemporalScope.Year(2026),
            entries = entries
        )
        assertEquals(2, allClassifications.size)
        val pioneersSummary = allClassifications.first { it.classification.id == "cls_historical_pioneers" }
        val schoolsSummary = allClassifications.first { it.classification.id == "cls_schools_excellence" }
        assertEquals(1, pioneersSummary.worldRank)
        assertEquals(40, schoolsSummary.worldRank)
    }

    @Test
    fun `engine supports all 8 required entity categories and runtime extensibility`() {
        val dataset = buildSeedEntries()
        val requiredCategories = listOf(
            "people", "companies", "schools", "hospitals",
            "products", "cars", "phones", "games"
        )

        requiredCategories.forEach { catId ->
            val result = engine.rank(
                ClassificationQuery(
                    categoryId = catId,
                    spatialScopeId = SpatialEngine.WORLD_ID,
                    temporalScope = TemporalScope.FullHistory,
                    limit = 100
                ),
                dataset
            )
            assertTrue("Category '$catId' must produce ranked results", result.rankedEntries.isNotEmpty())
            assertEquals(1, result.rankedEntries.first().rank)
        }

        // Dynamic extensibility: register a brand-new classification at runtime without code changes
        val customCls = ClassificationDefinition(
            id = "cls_evtol_2028",
            categoryId = "cars",
            entityType = EntityType.CAR,
            title = BiText("أفضل 100 مركبة طائرة كهربائية", "Top 100 eVTOL Vehicles"),
            metricLabel = BiText("المدى الجوي الموثق", "Certified Flight Range")
        )
        engine.registerClassification(customCls)
        assertNotNull(engine.getClassification("cls_evtol_2028"))

        val evtolEntry = ClassifiedEntityEntry(
            entityId = "evtol_dubai_2028",
            categoryId = "cars",
            entityType = EntityType.CAR,
            classificationIds = setOf("cls_evtol_2028"),
            geoNodeId = "city:ae:dubai",
            coordinate = GeoCoordinate(25.2048, 55.2708),
            score = 98.5,
            eventDate = EngineDate(2028, 3, 10),
            explicitProjected = true
        )
        val customRes = engine.rank(
            ClassificationQuery(
                classificationId = "cls_evtol_2028",
                spatialScopeId = "continent:as",
                temporalScope = TemporalScope.Year(2028)
            ),
            dataset + evtolEntry
        )
        assertEquals(1, customRes.rankedEntries.size)
        assertEquals("evtol_dubai_2028", customRes.rankedEntries[0].entry.entityId)
        assertEquals(AchievementTemporalStatus.PROJECTED, customRes.rankedEntries[0].temporalStatus)
    }

    private fun buildSeedEntries(): List<ClassifiedEntityEntry> {
        return DemoLedgerData.entities.map { rec ->
            ClassifiedEntityEntry(
                entityId = rec.id,
                categoryId = rec.categoryId,
                entityType = rec.type,
                classificationIds = rec.classificationIds.toSet(),
                geoNodeId = rec.geoNodeId,
                coordinate = GeoCoordinate(rec.latitude, rec.longitude),
                score = rec.score,
                eventDate = EngineDate(rec.eventYear, rec.eventMonth, rec.eventDay),
                explicitProjected = rec.isProjected,
                displayName = rec.name,
                record = rec
            )
        }
    }
}
