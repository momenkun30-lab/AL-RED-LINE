package com.example

import com.example.data.DemoLedgerData
import com.example.data.Phase3SeedTelemetry
import com.example.engine.*
import com.example.model.BiText
import com.example.model.EntityType
import org.junit.Assert.*
import org.junit.Test

class GlobalRankingsEngineTest {

    private fun seededEntries(): List<ClassifiedEntityEntry> {
        return DemoLedgerData.entities.map { r ->
            ClassifiedEntityEntry(
                entityId = r.id,
                categoryId = r.categoryId,
                entityType = r.type,
                classificationIds = r.classificationIds.toSet(),
                geoNodeId = r.geoNodeId,
                coordinate = GeoCoordinate(r.latitude, r.longitude),
                score = r.score,
                eventDate = EngineDate(r.eventYear, r.eventMonth, r.eventDay),
                explicitProjected = r.isProjected,
                displayName = r.name,
                record = r
            )
        }
    }

    @Test
    fun doctorsMultiScopeHierarchyAcrossCityStateCountryContinentWorldAndPeriods() {
        val engine = GlobalRankingsEngine()
        val entries = seededEntries()
        val metrics = Phase3SeedTelemetry.entityMetrics

        // 1. Khartoum City (2026) -> 2 doctors (Prof. Tarig #1, Dr. Salma #2)
        val cityResult = engine.evaluate(
            request = GlobalRankingRequest(
                categoryId = "doctors",
                spatialScopeId = "city:sd:khartoum",
                temporalScope = TemporalScope.Year(2026)
            ),
            entries = entries,
            metricsByEntityId = metrics
        )
        assertEquals(2, cityResult.allRanked.size)
        assertEquals("ent_dr_tarig_khartoum", cityResult.first?.entry?.entityId)
        assertEquals("ent_dr_salma_khartoum", cityResult.second?.entry?.entityId)

        // 2. Khartoum State (Current Decade 2020..2029) -> 3 doctors (Khartoum + Omdurman)
        val stateResult = engine.evaluate(
            request = GlobalRankingRequest(
                categoryId = "doctors",
                spatialScopeId = "state:sd:kh",
                temporalScope = TemporalScope.FullDecade(2020)
            ),
            entries = entries,
            metricsByEntityId = metrics
        )
        assertEquals(3, stateResult.allRanked.size)
        assertTrue(stateResult.allRanked.any { it.entry.entityId == "ent_dr_khalid_omdurman" })

        // 3. Sudan (Current Century 21st) -> 4 doctors (Khartoum + Omdurman + Wad Madani)
        val countryResult = engine.evaluate(
            request = GlobalRankingRequest(
                categoryId = "doctors",
                spatialScopeId = "country:sd",
                temporalScope = TemporalScope.FullCentury(21)
            ),
            entries = entries,
            metricsByEntityId = metrics
        )
        assertEquals(4, countryResult.allRanked.size)
        assertTrue(countryResult.allRanked.any { it.entry.entityId == "ent_dr_amina_wadmadani" })

        // 4. Africa (Full History) -> 5 doctors (Sudan + Prof. Magdi Cairo)
        val africaResult = engine.evaluate(
            request = GlobalRankingRequest(
                categoryId = "doctors",
                spatialScopeId = "continent:af",
                temporalScope = TemporalScope.FullHistory
            ),
            entries = entries,
            metricsByEntityId = metrics
        )
        assertEquals(5, africaResult.allRanked.size)
        assertEquals("ent_dr_magdi_cairo", africaResult.first?.entry?.entityId)

        // 5. World (2026) -> 6 doctors (Dr. Helena London #1 globally)
        val worldResult = engine.evaluate(
            request = GlobalRankingRequest(
                categoryId = "doctors",
                spatialScopeId = SpatialEngine.WORLD_ID,
                temporalScope = TemporalScope.Year(2026)
            ),
            entries = entries,
            metricsByEntityId = metrics
        )
        assertEquals(6, worldResult.allRanked.size)
        assertEquals("ent_dr_helena_london", worldResult.first?.entry?.entityId)
    }

    @Test
    fun expandableTop100Top500Top1000CapacityAndPodiumSlots() {
        val engine = GlobalRankingsEngine()
        val syntheticDoctors = (1..1200).map { i ->
            val scoreVal = 99.9 - (i * 0.04)
            ClassifiedEntityEntry(
                entityId = "doc_$i",
                categoryId = "doctors",
                entityType = EntityType.PERSON,
                classificationIds = setOf("cls_doctors_excellence"),
                geoNodeId = "city:sd:khartoum",
                coordinate = GeoCoordinate(15.5007, 32.5599),
                score = scoreVal.coerceAtLeast(10.0),
                eventDate = EngineDate(2026, 5, 1),
                displayName = BiText("طبيب رقم $i", "Doctor #$i")
            )
        }

        // Default Top 100
        val top100 = engine.evaluate(
            request = GlobalRankingRequest(
                categoryId = "doctors",
                spatialScopeId = "city:sd:khartoum",
                temporalScope = TemporalScope.Year(2026),
                capacityLimit = RankingCapacityPreset.TOP_100.limit
            ),
            entries = syntheticDoctors
        )
        assertEquals(100, top100.allRanked.size)
        assertEquals(1200, top100.totalEligibleCount)
        assertEquals(1, top100.first?.rank)
        assertEquals("doc_1", top100.first?.entry?.entityId)
        assertEquals(2, top100.second?.rank)
        assertEquals("doc_2", top100.second?.entry?.entityId)
        assertEquals(3, top100.third?.rank)
        assertEquals("doc_3", top100.third?.entry?.entityId)
        assertEquals(97, top100.remainingStandings.size)
        assertEquals(100, top100.remainingStandings.last().rank)

        // Expanded Top 500
        val top500 = engine.evaluate(
            request = GlobalRankingRequest(
                categoryId = "doctors",
                spatialScopeId = "city:sd:khartoum",
                temporalScope = TemporalScope.Year(2026),
                capacityLimit = RankingCapacityPreset.TOP_500.limit
            ),
            entries = syntheticDoctors
        )
        assertEquals(500, top500.allRanked.size)
        assertEquals(500, top500.allRanked.last().rank)

        // Expanded Top 1000
        val top1000 = engine.evaluate(
            request = GlobalRankingRequest(
                categoryId = "doctors",
                spatialScopeId = "city:sd:khartoum",
                temporalScope = TemporalScope.Year(2026),
                capacityLimit = RankingCapacityPreset.TOP_1000.limit
            ),
            entries = syntheticDoctors
        )
        assertEquals(1000, top1000.allRanked.size)
        assertEquals(1000, top1000.allRanked.last().rank)
    }

    @Test
    fun weightedCriteriaRubricsRejectPopularityAndAllowDynamicRecalibration() {
        val criteriaEngine = CriteriaEvaluationEngine()

        // Verify built-in rubrics exist for Doctors, Schools, Companies, Cars, Phones, Products
        assertEquals(6, criteriaEngine.getRubricForCategory("doctors").criteria.size)
        assertEquals(5, criteriaEngine.getRubricForCategory("schools").criteria.size)
        assertEquals(5, criteriaEngine.getRubricForCategory("companies").criteria.size)
        assertEquals(5, criteriaEngine.getRubricForCategory("cars").criteria.size)
        assertEquals(5, criteriaEngine.getRubricForCategory("phones").criteria.size)
        assertEquals(5, criteriaEngine.getRubricForCategory("products").criteria.size)

        // Popularity exclusion test: 10M followers + low verified merit loses to high merit + 0 followers
        val viralLowMerit = criteriaEngine.evaluate(
            categoryId = "doctors",
            rawMetrics = mapOf(
                "followers" to 10_000_000.0,
                "fame" to 100.0,
                "experience" to 45.0,
                "achievements" to 40.0,
                "specialization" to 50.0,
                "research" to 20.0,
                "awards" to 15.0,
                "verifications" to 50.0
            )
        )
        val meritDoctor = criteriaEngine.evaluate(
            categoryId = "doctors",
            rawMetrics = mapOf(
                "followers" to 0.0,
                "experience" to 96.0,
                "achievements" to 95.0,
                "specialization" to 94.0,
                "research" to 98.0,
                "awards" to 92.0,
                "verifications" to 99.0
            )
        )
        assertTrue(viralLowMerit.popularityIgnored)
        assertTrue(meritDoctor.compositeScore > viralLowMerit.compositeScore + 45.0)

        // Dynamic weight recalibration changes rank order between two specialists
        val engine = GlobalRankingsEngine(criteriaEngine = criteriaEngine)
        val doctorA = ClassifiedEntityEntry(
            entityId = "doc_researcher",
            categoryId = "doctors",
            entityType = EntityType.PERSON,
            classificationIds = setOf("cls_doctors_excellence"),
            geoNodeId = "city:sd:khartoum",
            coordinate = GeoCoordinate(15.5007, 32.5599),
            score = 80.0,
            eventDate = EngineDate(2026, 6, 1),
            displayName = BiText("طبيب باحث", "Research Doctor")
        )
        val doctorB = ClassifiedEntityEntry(
            entityId = "doc_veteran",
            categoryId = "doctors",
            entityType = EntityType.PERSON,
            classificationIds = setOf("cls_doctors_excellence"),
            geoNodeId = "city:sd:khartoum",
            coordinate = GeoCoordinate(15.5007, 32.5599),
            score = 80.0,
            eventDate = EngineDate(2026, 6, 1),
            displayName = BiText("طبيب خبير", "Veteran Clinician")
        )
        val customMetrics = mapOf(
            "doc_researcher" to mapOf(
                "experience" to 70.0, "achievements" to 85.0, "specialization" to 85.0,
                "research" to 100.0, "awards" to 85.0, "verifications" to 90.0
            ),
            "doc_veteran" to mapOf(
                "experience" to 100.0, "achievements" to 85.0, "specialization" to 85.0,
                "research" to 70.0, "awards" to 85.0, "verifications" to 90.0
            )
        )

        // Increase research weight strongly -> doc_researcher becomes #1
        criteriaEngine.updateCriterionWeight("doctors", "research", 0.60)
        criteriaEngine.updateCriterionWeight("doctors", "experience", 0.10)
        val resResearchPriority = engine.evaluate(
            GlobalRankingRequest("doctors", spatialScopeId = "city:sd:khartoum", temporalScope = TemporalScope.Year(2026)),
            listOf(doctorA, doctorB),
            metricsByEntityId = customMetrics
        )
        assertEquals("doc_researcher", resResearchPriority.first?.entry?.entityId)

        // Flip priority to clinical experience -> doc_veteran overtakes #1
        criteriaEngine.updateCriterionWeight("doctors", "research", 0.10)
        criteriaEngine.updateCriterionWeight("doctors", "experience", 0.60)
        val resExpPriority = engine.evaluate(
            GlobalRankingRequest("doctors", spatialScopeId = "city:sd:khartoum", temporalScope = TemporalScope.Year(2026)),
            listOf(doctorA, doctorB),
            metricsByEntityId = customMetrics
        )
        assertEquals("doc_veteran", resExpPriority.first?.entry?.entityId)
    }

    @Test
    fun antiManipulationGuardQuarantinesAllFiveViolationTypesAndSupportsAdminOverride() {
        val engine = GlobalRankingsEngine()
        val entries = seededEntries() + Phase3SeedTelemetry.suspiciousDemoEntries

        // Evaluate Khartoum Doctors with suspicious bot burst, fake account, unverified claim, and duplicate entity
        val doctorAudit = engine.evaluate(
            request = GlobalRankingRequest(
                categoryId = "doctors",
                spatialScopeId = "city:sd:khartoum",
                temporalScope = TemporalScope.Year(2026)
            ),
            entries = entries,
            metricsByEntityId = Phase3SeedTelemetry.entityMetrics,
            telemetryByEntityId = Phase3SeedTelemetry.integrityTelemetry
        )
        // Only the 2 clean doctors appear in live standings; 2 suspicious entries are quarantined & excluded
        assertEquals(2, doctorAudit.allRanked.size)
        assertEquals(2, doctorAudit.quarantinedRecords.size)
        assertTrue(doctorAudit.allRanked.none { it.entry.entityId == "ent_dr_suspect_bot" })
        assertTrue(doctorAudit.allRanked.none { it.entry.entityId == "ent_dr_tarig_dup" })

        val botRecord = doctorAudit.quarantinedRecords.first { it.entityId == "ent_dr_suspect_bot" }
        val botTypes = botRecord.violations.map { it.type }.toSet()
        assertTrue(ManipulationViolationType.FAKE_RATING_BURST in botTypes)
        assertTrue(ManipulationViolationType.FAKE_ACCOUNT in botTypes)
        assertTrue(ManipulationViolationType.UNVERIFIED_ACHIEVEMENT in botTypes)
        assertEquals(QuarantineStatus.QUARANTINED, botRecord.status)

        val dupRecord = doctorAudit.quarantinedRecords.first { it.entityId == "ent_dr_tarig_dup" }
        assertTrue(dupRecord.violations.any { it.type == ManipulationViolationType.DUPLICATE_ENTITY })

        // Evaluate Free Fire EU with score tampering submission -> triggers RANK_MANIPULATION
        val gamesAudit = engine.evaluate(
            request = GlobalRankingRequest(
                categoryId = "games",
                spatialScopeId = "continent:eu",
                temporalScope = TemporalScope.Year(2026)
            ),
            entries = entries,
            metricsByEntityId = Phase3SeedTelemetry.entityMetrics,
            telemetryByEntityId = Phase3SeedTelemetry.integrityTelemetry
        )
        val tamperRecord = gamesAudit.quarantinedRecords.first { it.entityId == "ent_ff_tamper_eu" }
        assertTrue(tamperRecord.violations.any { it.type == ManipulationViolationType.RANK_MANIPULATION })
        assertTrue(gamesAudit.allRanked.none { it.entry.entityId == "ent_ff_tamper_eu" })

        // Admin clears ent_dr_suspect_bot -> restored to live rankings; confirmBlock keeps ent_dr_tarig_dup out
        engine.antiManipulationGuard.clearFromQuarantine("ent_dr_suspect_bot")
        engine.antiManipulationGuard.confirmBlock("ent_dr_tarig_dup")
        val afterAdminDecision = engine.evaluate(
            request = GlobalRankingRequest(
                categoryId = "doctors",
                spatialScopeId = "city:sd:khartoum",
                temporalScope = TemporalScope.Year(2026)
            ),
            entries = entries,
            metricsByEntityId = Phase3SeedTelemetry.entityMetrics,
            telemetryByEntityId = Phase3SeedTelemetry.integrityTelemetry
        )
        assertEquals(3, afterAdminDecision.allRanked.size)
        assertTrue(afterAdminDecision.allRanked.any { it.entry.entityId == "ent_dr_suspect_bot" })
        assertTrue(afterAdminDecision.allRanked.none { it.entry.entityId == "ent_dr_tarig_dup" })
        assertEquals(
            QuarantineStatus.CONFIRMED_BLOCKED,
            afterAdminDecision.quarantinedRecords.first { it.entityId == "ent_dr_tarig_dup" }.status
        )
    }

    @Test
    fun immutableRankingHistoryTracksPreviousChampionRisersFallersAndNeverDeletesRevisions() {
        val engine = GlobalRankingsEngine()
        val dr1 = ClassifiedEntityEntry(
            entityId = "dr_salma",
            categoryId = "doctors",
            entityType = EntityType.PERSON,
            classificationIds = setOf("cls_doctors_excellence"),
            geoNodeId = "city:sd:khartoum",
            coordinate = GeoCoordinate(15.5007, 32.5599),
            score = 95.0,
            eventDate = EngineDate(2026, 3, 10),
            displayName = BiText("د. سلمى", "Dr. Salma")
        )
        val dr2 = ClassifiedEntityEntry(
            entityId = "dr_tarig",
            categoryId = "doctors",
            entityType = EntityType.PERSON,
            classificationIds = setOf("cls_doctors_excellence"),
            geoNodeId = "city:sd:khartoum",
            coordinate = GeoCoordinate(15.5007, 32.5599),
            score = 92.0,
            eventDate = EngineDate(2026, 3, 10),
            displayName = BiText("د. طارق", "Prof. Tarig")
        )
        val dr3 = ClassifiedEntityEntry(
            entityId = "dr_omar",
            categoryId = "doctors",
            entityType = EntityType.PERSON,
            classificationIds = setOf("cls_doctors_excellence"),
            geoNodeId = "city:sd:khartoum",
            coordinate = GeoCoordinate(15.5007, 32.5599),
            score = 90.0,
            eventDate = EngineDate(2026, 8, 15),
            displayName = BiText("د. عمر", "Dr. Omar")
        )

        // Revision #1: Dr. Salma #1, Prof. Tarig #2
        val rev1Out = engine.evaluate(
            request = GlobalRankingRequest(
                categoryId = "doctors",
                spatialScopeId = "city:sd:khartoum",
                temporalScope = TemporalScope.Year(2026),
                recordHistoryReason = BiText("إصدار السجل الأولي", "Initial Ledger Release"),
                timestampIso = "2026-04-01T10:00:00Z"
            ),
            entries = listOf(dr1, dr2)
        )
        assertEquals(1, rev1Out.historyRevisions.size)
        assertEquals("dr_salma", rev1Out.first?.entry?.entityId)

        // Revision #2: Prof. Tarig rises to #1, Dr. Salma drops to #2, Dr. Omar enters #3
        val rev2Out = engine.evaluate(
            request = GlobalRankingRequest(
                categoryId = "doctors",
                spatialScopeId = "city:sd:khartoum",
                temporalScope = TemporalScope.Year(2026),
                recordHistoryReason = BiText("توثيق أبحاث جراحة القلب للبروفيسور طارق", "Verified Cardiac Surgery Studies for Prof. Tarig"),
                timestampIso = "2026-11-18T14:00:00Z"
            ),
            entries = listOf(dr1, dr2.copy(score = 98.2), dr3)
        )
        assertEquals(2, rev2Out.historyRevisions.size)
        assertEquals("dr_tarig", rev2Out.first?.entry?.entityId)
        assertEquals(RankMovementType.ROSE, rev2Out.first?.movementType)
        assertEquals(+1, rev2Out.first?.rankDelta)
        assertEquals(RankMovementType.FELL, rev2Out.second?.movementType)
        assertEquals(-1, rev2Out.second?.rankDelta)
        assertEquals(RankMovementType.NEW_ENTRY, rev2Out.third?.movementType)
        assertEquals("dr_salma", rev2Out.previousChampion?.first)

        // Revision #3: Dr. Omar rises to #1 -> Rev #1 and Rev #2 remain preserved forever
        val rev3Out = engine.evaluate(
            request = GlobalRankingRequest(
                categoryId = "doctors",
                spatialScopeId = "city:sd:khartoum",
                temporalScope = TemporalScope.Year(2026),
                recordHistoryReason = BiText("حصول د. عمر على الجائزة العالمية", "Dr. Omar Global Medical Prize"),
                timestampIso = "2026-12-01T12:00:00Z"
            ),
            entries = listOf(dr1, dr2.copy(score = 98.2), dr3.copy(score = 99.4))
        )
        assertEquals(3, rev3Out.historyRevisions.size)
        assertEquals("dr_salma", rev3Out.historyRevisions[0].championEntityId)
        assertEquals("dr_tarig", rev3Out.historyRevisions[1].championEntityId)
        assertEquals("dr_omar", rev3Out.historyRevisions[2].championEntityId)
        assertEquals("dr_tarig", rev3Out.previousChampion?.first)
        assertEquals("2026-11-18T14:00:00Z", rev3Out.historyRevisions[1].timestampIso)
    }

    @Test
    fun combinatorialScalabilityAcrossDynamicCategoriesSpacesAndTimes() {
        val engine = GlobalRankingsEngine()

        // Dynamically register 4 brand-new categories without changing any engine code
        val dynamicCategories = listOf("architects", "photographers", "podcasts", "startups")
        dynamicCategories.forEach { cat ->
            engine.criteriaEngine.registerRubric(
                EvaluationRubric(
                    rubricId = "rubric_$cat",
                    categoryId = cat,
                    title = BiText("معيار $cat", "$cat Rubric"),
                    criteria = listOf(
                        CriterionDefinition("craft", BiText("الإتقان", "Craft"), 0.4),
                        CriterionDefinition("originality", BiText("الأصالة", "Originality"), 0.3),
                        CriterionDefinition("impact", BiText("الأثر", "Impact"), 0.3)
                    )
                )
            )
        }

        val dynamicEntries = dynamicCategories.flatMap { cat ->
            listOf(
                ClassifiedEntityEntry(
                    entityId = "${cat}_1",
                    categoryId = cat,
                    entityType = EntityType.PERSON,
                    classificationIds = emptySet(),
                    geoNodeId = "city:sd:khartoum",
                    coordinate = GeoCoordinate(15.5007, 32.5599),
                    score = 94.0,
                    eventDate = EngineDate(2026, 5, 1),
                    displayName = BiText("$cat الخرطوم", "$cat Khartoum")
                ),
                ClassifiedEntityEntry(
                    entityId = "${cat}_2",
                    categoryId = cat,
                    entityType = EntityType.PERSON,
                    classificationIds = emptySet(),
                    geoNodeId = "city:gb:london",
                    coordinate = GeoCoordinate(51.5072, -0.1276),
                    score = 96.5,
                    eventDate = EngineDate(2026, 6, 1),
                    displayName = BiText("$cat لندن", "$cat London")
                )
            )
        }

        val spaces = listOf("city:sd:khartoum", "state:sd:kh", "country:sd", "continent:af", "continent:eu", SpatialEngine.WORLD_ID)
        val times = listOf(
            TemporalScope.Year(2026),
            TemporalScope.FirstHalfDecade(2020),
            TemporalScope.SecondHalfDecade(2020),
            TemporalScope.FullDecade(2020),
            TemporalScope.FullCentury(21),
            TemporalScope.FullHistory
        )

        val evaluatedKeys = hashSetOf<String>()
        for (cat in dynamicCategories) {
            for (space in spaces) {
                for (time in times) {
                    val out = engine.evaluate(
                        request = GlobalRankingRequest(
                            categoryId = cat,
                            spatialScopeId = space,
                            temporalScope = time,
                            recordHistoryReason = BiText("تقييم تلقائي", "Automated Evaluation")
                        ),
                        entries = dynamicEntries
                    )
                    evaluatedKeys.add(out.rankingKey.canonicalId)
                }
            }
        }

        // 4 categories x 6 spatial scopes x 6 temporal scopes = 144 unique live rankings in one engine
        assertEquals(144, evaluatedKeys.size)
        assertEquals(144, engine.historyLedger.totalTrackedRankings())
    }
}
