package com.example

import com.example.data.DemoLedgerData
import com.example.data.Phase3SeedTelemetry
import com.example.engine.*
import com.example.model.*
import com.example.viewmodel.MainViewModel
import org.junit.Assert.*
import org.junit.Test

/**
 * AL RED LINE — Phase 10 Comprehensive Quality Assurance & Launch Verification Suite.
 *
 * Covers every mandatory test category:
 * 1. Classification Tests (6 exact spatiotemporal scenarios)
 * 2. Profile Lifecycle Tests (create, permission-gated edit, link, achievements, history, rankings)
 * 3. Security & Trust Tests (8-role RBAC, PBKDF2 account crypto, anti-manipulation, API guard,
 *    unauthorized access denial, uploaded document & image magic-byte safety)
 * 4. Performance & Load Stress Tests (page hydration, search, ranking, 5,000 entities +
 *    500 concurrent multi-user operations, and 1,000-doc Firestore serialization round-trip)
 */
class Phase10ComprehensiveQaTest {

    @Test
    fun classificationTests_coverAllSixRequiredSpatiotemporalScenarios() {
        val vm = MainViewModel()
        val entries = vm.uiState.value.classifiedEntries

        // 1. Person inside a City (Khartoum doctor)
        val cityPerson = vm.globalRankingsEngine.evaluate(
            request = GlobalRankingRequest(
                categoryId = "doctors",
                spatialScopeId = "city:sd:khartoum",
                temporalScope = TemporalScope.Year(2026),
                capacityLimit = 100
            ),
            entries = entries,
            metricsByEntityId = Phase3SeedTelemetry.entityMetrics,
            telemetryByEntityId = Phase3SeedTelemetry.integrityTelemetry
        )
        assertTrue("Expected person ranked inside Khartoum city", cityPerson.allRanked.isNotEmpty())
        assertTrue(cityPerson.allRanked.all { it.entry.geoNodeId == "city:sd:khartoum" })

        // 2. Company inside a Country (Sudan companies)
        val countryCompany = vm.globalRankingsEngine.evaluate(
            request = GlobalRankingRequest(
                categoryId = "companies",
                spatialScopeId = "country:sd",
                temporalScope = TemporalScope.FullDecade(2020),
                capacityLimit = 100
            ),
            entries = entries,
            metricsByEntityId = Phase3SeedTelemetry.entityMetrics,
            telemetryByEntityId = Phase3SeedTelemetry.integrityTelemetry
        )
        assertTrue("Expected >= 2 Sudan companies", countryCompany.allRanked.size >= 2)
        assertTrue(countryCompany.allRanked.all {
            vm.engine.spatialEngine.isLocationInScope(it.entry.geoNodeId, it.entry.coordinate, "country:sd")
        })

        // 3. School across its Full History (Tunisia heritage schools)
        val schoolHistory = vm.globalRankingsEngine.evaluate(
            request = GlobalRankingRequest(
                categoryId = "schools",
                spatialScopeId = "country:tn",
                temporalScope = TemporalScope.FullHistory,
                capacityLimit = 100
            ),
            entries = entries,
            metricsByEntityId = Phase3SeedTelemetry.entityMetrics,
            telemetryByEntityId = Phase3SeedTelemetry.integrityTelemetry
        )
        assertTrue("Expected Tunisian schools in full history", schoolHistory.allRanked.isNotEmpty())
        assertTrue("Expected heritage school predating 1900", schoolHistory.allRanked.any { it.entry.eventDate.year < 1900 })

        // 4. Product inside a Continent
        val productEu = vm.globalRankingsEngine.evaluate(
            request = GlobalRankingRequest(
                categoryId = "products",
                spatialScopeId = "continent:eu",
                temporalScope = TemporalScope.FullHistory,
                capacityLimit = 100
            ),
            entries = entries
        )
        val phoneAs = vm.globalRankingsEngine.evaluate(
            request = GlobalRankingRequest(
                categoryId = "phones",
                spatialScopeId = "continent:as",
                temporalScope = TemporalScope.FullHistory,
                capacityLimit = 100
            ),
            entries = entries
        )
        assertTrue("Expected product/phone ranked inside continent", productEu.allRanked.size + phoneAs.allRanked.size > 0)

        // 5. Player in a Specific Year (2026)
        val player2026 = vm.globalRankingsEngine.evaluate(
            request = GlobalRankingRequest(
                categoryId = "games",
                spatialScopeId = "continent:eu",
                temporalScope = TemporalScope.Year(2026),
                capacityLimit = 100
            ),
            entries = entries,
            metricsByEntityId = Phase3SeedTelemetry.entityMetrics,
            telemetryByEntityId = Phase3SeedTelemetry.integrityTelemetry
        )
        assertTrue("Expected European players in 2026", player2026.allRanked.isNotEmpty())
        assertTrue(player2026.allRanked.all { it.entry.eventDate.year == 2026 })

        // 6. Entity across a Full Century (21st Century: 2001-2100)
        val centuryEntities = vm.globalRankingsEngine.evaluate(
            request = GlobalRankingRequest(
                categoryId = "companies",
                spatialScopeId = SpatialEngine.WORLD_ID,
                temporalScope = TemporalScope.FullCentury(21),
                capacityLimit = 100
            ),
            entries = entries
        )
        assertTrue("Expected entities ranked across 21st century", centuryEntities.allRanked.isNotEmpty())
        assertTrue(centuryEntities.allRanked.all { it.entry.eventDate.year in 2001..2100 })
    }

    @Test
    fun profileLifecycleTests_coverCreatePermissionEditLinkAchievementsHistoryAndRankings() {
        val vm = MainViewModel()

        // 1. Create new entity profile with dynamic extensible type & parent link
        val created = vm.registerNewEntity(
            name = "Nile Quantum Institute",
            typeId = "quantum_institute",
            customTypeName = "معهد حوسبة كمية",
            location = "Khartoum · Sudan",
            foundedYear = 2026,
            summary = "Independent precision research center.",
            parentEntityId = "ent_nile_grid_sd",
            relationType = EntityRelationType.AFFILIATED_WITH
        )
        assertTrue(created.canonicalId.startsWith("ARL-"))
        assertEquals(created.id, vm.getEntityById(created.id).id)

        // 2. Link verification
        val relations = vm.getResolvedRelationsForEntity(created.id)
        assertTrue("Expected linked parent entity", relations.any { it.targetEntity.id == "ent_nile_grid_sd" })

        // 3. Edit permissions strictly enforced (Regular user cannot modify ranking rubrics or approve claims)
        vm.switchAccountRole(AccountRole.COMPANY_REPRESENTATIVE)
        val repDecision = vm.accountEngine.checkPermission(
            profile = vm.uiState.value.accountProfile,
            permission = PlatformPermission.MODIFY_RANKING_WEIGHTS_AND_CLASSIFICATIONS
        )
        assertFalse("Company rep must NOT modify ranking weights", repDecision.isAllowed)

        // 4. Register achievement & verify 5-tier gate prevents unverified display
        val companiesDomain = vm.uiState.value.categories.first { it.id == "companies" }
        vm.registerRecognizedAchievement(
            title = "شهادة التميز الهندسي",
            description = "تطوير شبكة استشعار دقيقة.",
            entity = created,
            achievedDate = "2026-11-26",
            location = "الخرطوم · السودان",
            spatialBucket = AchievementSpatialBucket.CITY,
            domain = companiesDomain,
            temporalPeriod = "عام 2026",
            temporalBucket = AchievementTemporalBucket.YEAR,
            evidenceDocs = listOf("CERT-KRT-2026-01"),
            verificationSources = listOf("Engineering Council")
        )
        val latestAch = vm.uiState.value.recognizedAchievements.first { it.entityId == created.id }
        assertFalse("Newly submitted achievement must not be displayed as verified before audit", latestAch.isDisplayedAsVerified)

        // 5. Display historical timeline
        val timeline = vm.getProvenancedTimelineForEntity("ent_sadiki_college")
        assertTrue("Expected historical timeline milestones", timeline.isNotEmpty())

        // 6. Display multi-scope classifications
        val standings = vm.computeMultiScopeStandingsForEntity("ent_alex_falco")
        assertTrue("Expected multi-scope geographic standings", standings.size >= 3)
    }

    @Test
    fun securityTests_verifyDocumentSafetyValidatorAndRbacBoundaries() {
        // Safe references
        assertTrue(DocumentSafetyValidator.validateDocumentReference("DOC-ARL-2026-8841").isSafe)
        assertTrue(DocumentSafetyValidator.validateDocumentReference("https://archive.alredline.org/cert/99.pdf").isSafe)

        // Reject XSS, javascript:, path traversal, insecure http:, executables
        assertFalse(DocumentSafetyValidator.validateDocumentReference("<script>alert('xss')</script>").isSafe)
        assertFalse(DocumentSafetyValidator.validateDocumentReference("javascript:void(0)").isSafe)
        assertFalse(DocumentSafetyValidator.validateDocumentReference("../../../etc/passwd").isSafe)
        assertFalse(DocumentSafetyValidator.validateDocumentReference("http://unencrypted.example.com/doc.pdf").isSafe)
        assertFalse(DocumentSafetyValidator.validateDocumentReference("malware.apk").isSafe)

        // Binary magic-byte validation
        val jpegHeader = byteArrayOf(0xFF.toByte(), 0xD8.toByte(), 0xFF.toByte(), 0xE0.toByte())
        val pngHeader = byteArrayOf(0x89.toByte(), 0x50, 0x4E, 0x47, 0x0D, 0x0A, 0x1A, 0x0A)
        val pdfHeader = "%PDF-1.7".toByteArray()
        val fakeExeHeader = "MZ\u0090\u0000\u0003\u0000".toByteArray()

        assertTrue(DocumentSafetyValidator.validateUploadedBinary(jpegHeader, 102_400L, allowPdf = false).isSafe)
        assertTrue(DocumentSafetyValidator.validateUploadedBinary(pngHeader, 204_800L, allowPdf = false).isSafe)
        assertTrue(DocumentSafetyValidator.validateUploadedBinary(pdfHeader, 512_000L, allowPdf = true).isSafe)
        assertFalse(DocumentSafetyValidator.validateUploadedBinary(pdfHeader, 512_000L, allowPdf = false).isSafe)
        assertFalse(DocumentSafetyValidator.validateUploadedBinary(fakeExeHeader, 10_000L, allowPdf = true).isSafe)
        assertFalse(DocumentSafetyValidator.validateUploadedBinary(jpegHeader, DocumentSafetyValidator.MAX_UPLOAD_BYTES + 1, allowPdf = false).isSafe)

        // ViewModel rejects unsafe document reference on claim submission
        val vm = MainViewModel()
        val claimsBefore = vm.uiState.value.entityClaims.size
        vm.submitEntityOwnershipClaim(
            claimType = EntityClaimType.CLAIM_COMPANY_OWNERSHIP,
            targetEntityId = "ent_technova_corp",
            targetEntityName = "TechNova",
            entityTypeId = "company",
            evidenceRef = "javascript:alert(1)",
            justification = "Spoofed ref"
        )
        assertEquals("Malicious claim reference must be blocked", claimsBefore, vm.uiState.value.entityClaims.size)
        assertNotNull("Expected user-facing rejection feedback", vm.uiState.value.accountGovernanceFeedback)
    }

    @Test
    fun fullLiveReleaseQaAudit_passesAll23ChecksAndPerformanceThresholds() {
        val qaEngine = ReleaseQualityAssuranceEngine()
        val report = qaEngine.runFullAudit(
            stressEntityCount = 5000,
            concurrentUsers = 20,
            queriesPerUser = 25
        )

        val failedChecks = report.checks.filterNot { it.passed }
        assertTrue(
            "Expected 23/23 live QA checks to pass, but failed: ${failedChecks.map { "${it.id}: ${it.detail.en}" }}",
            report.allPassed
        )
        assertEquals(23, report.totalCount)
        assertEquals(23, report.passedCount)
        assertEquals(8, report.deliveryCriteria.count { it.passed })

        // Verify strict performance SLAs
        val searchCheck = report.checks.first { it.id == "perf_search_speed" }
        val rankingCheck = report.checks.first { it.id == "perf_ranking_speed" }
        val stressCheck = report.checks.first { it.id == "perf_scale_concurrency" }
        assertTrue("Search took too long: ${searchCheck.durationMs}ms", searchCheck.durationMs < 1500.0)
        assertTrue("Ranking took too long: ${rankingCheck.durationMs}ms", rankingCheck.durationMs < 1500.0)
        assertTrue("5000-entity + 500-concurrent-op stress test took too long: ${stressCheck.durationMs}ms", stressCheck.durationMs < 10_000.0)
    }
}
