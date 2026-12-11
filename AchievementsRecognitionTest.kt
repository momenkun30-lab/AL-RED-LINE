package com.example

import com.example.data.Phase5RecognitionSeed
import com.example.engine.*
import com.example.model.AchievementSpatialBucket
import com.example.model.AchievementTemporalBucket
import com.example.model.BiText
import org.junit.Assert.*
import org.junit.Before
import org.junit.Test

class AchievementsRecognitionTest {

    private lateinit var engine: AchievementsRecognitionEngine

    @Before
    fun setup() {
        engine = AchievementsRecognitionEngine()
        Phase5RecognitionSeed.populateEngine(engine)
    }

    @Test
    fun `seed catalog covers all 5 verification tiers and strictly hides unverified items from verified display`() {
        val all = engine.allAchievements()
        val tiersPresent = all.map { it.verificationTier }.toSet()
        assertEquals(RecognitionVerificationTier.entries.toSet(), tiersPresent)

        // L1, L2, L3 must NEVER be displayed as verified
        all.filter { !it.verificationTier.isPubliclyVerified }.forEach { item ->
            assertFalse(
                "Tier ${item.verificationTier} must NEVER display as verified",
                item.isDisplayedAsVerified
            )
        }

        // L4, L5 with evidence & sources display as verified
        val verifiedItems = all.filter { it.verificationTier.isPubliclyVerified }
        assertTrue(verifiedItems.isNotEmpty())
        verifiedItems.forEach { item ->
            assertTrue(item.evidenceDocuments.isNotEmpty())
            assertTrue(item.verificationSources.isNotEmpty())
            assertTrue(item.isDisplayedAsVerified)
        }
    }

    @Test
    fun `public achievement submission cannot self-verify and starts unverified or under review`() {
        val selfClaimedVerified = RecognizedAchievement(
            id = "ach_self_claim",
            title = BiText("إنجاز طبي جديد", "New Medical Milestone"),
            description = BiText("وصف تفصيلي للإنجاز الجديد.", "Detailed description."),
            entityId = "ent_dr_tarig_khartoum",
            entityName = BiText("بروفيسور طارق", "Prof. Tarig"),
            achievedDate = "2026-11-26",
            location = BiText("الخرطوم", "Khartoum"),
            spatialBucket = AchievementSpatialBucket.CITY,
            domainId = "doctors",
            domainLabel = BiText("الطب", "Medicine"),
            temporalPeriod = BiText("عام 2026", "Year 2026"),
            temporalBucket = AchievementTemporalBucket.YEAR,
            evidenceDocuments = listOf("DOC-PENDING-01"),
            verificationSources = listOf("Hospital Registry"),
            verificationTier = RecognitionVerificationTier.INDEPENDENTLY_CERTIFIED
        )

        val registered = engine.registerAchievement(selfClaimedVerified, preAuditedImport = false)
        assertEquals(RecognitionVerificationTier.UNDER_REVIEW, registered.verificationTier)
        assertFalse(registered.isDisplayedAsVerified)

        val noEvidenceClaim = selfClaimedVerified.copy(
            id = "ach_no_docs_claim",
            evidenceDocuments = emptyList(),
            verificationSources = emptyList(),
            verificationTier = RecognitionVerificationTier.VERIFIED
        )
        val registeredNoDocs = engine.registerAchievement(noEvidenceClaim, preAuditedImport = false)
        assertEquals(RecognitionVerificationTier.UNVERIFIED, registeredNoDocs.verificationTier)
        assertFalse(registeredNoDocs.isDisplayedAsVerified)
    }

    @Test
    fun `5-tier verification promotion blocks L4 and L5 without evidence and succeeds once audited`() {
        val unverifiedId = "ach_unverified_robotics_claim"
        val initial = engine.getAchievement(unverifiedId)!!
        assertEquals(RecognitionVerificationTier.UNVERIFIED, initial.verificationTier)
        assertFalse(initial.isDisplayedAsVerified)

        // Promoting to VERIFIED without evidence must be rejected
        val blockedNoDocs = engine.transitionAchievementVerification(
            achievementId = unverifiedId,
            targetTier = RecognitionVerificationTier.VERIFIED
        )
        assertTrue(blockedNoDocs is VerificationTransitionResult.Rejected)
        assertFalse(engine.getAchievement(unverifiedId)!!.isDisplayedAsVerified)

        // Promoting to UNDER_REVIEW and PARTIALLY_VERIFIED works even while gathering docs
        val step2 = engine.transitionAchievementVerification(
            achievementId = unverifiedId,
            targetTier = RecognitionVerificationTier.UNDER_REVIEW,
            additionalEvidence = listOf("LAB-CERT-2026")
        )
        assertTrue(step2 is VerificationTransitionResult.Approved)
        assertFalse(engine.getAchievement(unverifiedId)!!.isDisplayedAsVerified)

        // Still blocked from VERIFIED because verification source is missing
        val blockedNoSource = engine.transitionAchievementVerification(
            achievementId = unverifiedId,
            targetTier = RecognitionVerificationTier.VERIFIED
        )
        assertTrue(blockedNoSource is VerificationTransitionResult.Rejected)

        // Adding independent source enables L4 VERIFIED -> L5 INDEPENDENTLY_CERTIFIED
        val verified = engine.transitionAchievementVerification(
            achievementId = unverifiedId,
            targetTier = RecognitionVerificationTier.VERIFIED,
            additionalSources = listOf("International Robotics Audit Board")
        )
        assertTrue(verified is VerificationTransitionResult.Approved)
        assertTrue(engine.getAchievement(unverifiedId)!!.isDisplayedAsVerified)

        val certified = engine.transitionAchievementVerification(
            achievementId = unverifiedId,
            targetTier = RecognitionVerificationTier.INDEPENDENTLY_CERTIFIED
        )
        assertTrue(certified is VerificationTransitionResult.Approved)
        assertEquals(
            RecognitionVerificationTier.INDEPENDENTLY_CERTIFIED,
            engine.getAchievement(unverifiedId)!!.verificationTier
        )
    }

    @Test
    fun `historical records support all 5 lifecycle states and preserve broken record chains`() {
        val records = engine.allHistoricalRecords()
        val statuses = records.map { it.recordStatus }.toSet()
        assertEquals(HistoricalRecordLifecycle.entries.toSet(), statuses)

        val brokenRecord = engine.getHistoricalRecord("rec_marcus_eu_2025")!!
        assertEquals(HistoricalRecordLifecycle.BROKEN, brokenRecord.recordStatus)
        assertEquals("rec_alex_eu_2026", brokenRecord.brokenByRecordId)
        assertNotNull(engine.getHistoricalRecord(brokenRecord.brokenByRecordId!!))

        // Transitioning standing record to BROKEN preserves historical record and records successor
        val transition = engine.transitionRecordStatus(
            recordId = "rec_alex_eu_2026",
            newStatus = HistoricalRecordLifecycle.BROKEN,
            brokenByRecordId = "rec_future_2027"
        )
        assertTrue(transition is VerificationTransitionResult.Approved)
        val updated = engine.getHistoricalRecord("rec_alex_eu_2026")!!
        assertEquals(HistoricalRecordLifecycle.BROKEN, updated.recordStatus)
        assertEquals("rec_future_2027", updated.brokenByRecordId)
    }

    @Test
    fun `evidence-backed titles cover all 4 canonical examples and strictly reject cosmetic unverified titles`() {
        val titles = engine.allVerifiedTitles()
        assertEquals(4, titles.size)
        assertTrue(titles.any { it.id == "title_best_player_eu_2026" })
        assertTrue(titles.any { it.id == "title_best_school_tunisia_history" })
        assertTrue(titles.any { it.id == "title_best_company_africa_2020s" })
        assertTrue(titles.any { it.id == "title_best_doctor_khartoum_2026" })

        titles.forEach { title ->
            assertTrue(title.isLegitimateTitle)
            assertTrue(title.classificationId.isNotBlank())
            assertTrue(title.spatialScope.ar.isNotBlank())
            assertTrue(title.temporalPeriod.ar.isNotBlank())
            assertTrue(title.evidenceDocuments.isNotEmpty())
            assertTrue(title.verificationSources.isNotEmpty())
            assertTrue(title.verificationTier.isPubliclyVerified)
        }

        // Cosmetic title without evidence must be rejected
        val cosmeticNoDocs = EvidenceBackedTitle(
            id = "title_cosmetic_1",
            title = BiText("لقب شكلي", "Cosmetic Title"),
            entityId = "ent_alex_falco",
            entityName = BiText("أليكس", "Alex"),
            classificationId = "cls_free_fire_players",
            classificationLabel = BiText("تصنيف", "Class"),
            spatialScope = BiText("أوروبا", "Europe"),
            spatialBucket = AchievementSpatialBucket.CONTINENT,
            temporalPeriod = BiText("عام 2026", "Year 2026"),
            temporalBucket = AchievementTemporalBucket.YEAR,
            evidenceDocuments = emptyList(),
            verificationSources = listOf("Board"),
            verificationTier = RecognitionVerificationTier.VERIFIED,
            awardedDate = "2026-11-26"
        )
        assertTrue(engine.grantEvidenceBackedTitle(cosmeticNoDocs) is TitleGrantResult.Rejected)

        // Unverified title (tier < VERIFIED) must be rejected
        val unverifiedTitle = cosmeticNoDocs.copy(
            id = "title_unverified_1",
            evidenceDocuments = listOf("DOC-1"),
            verificationTier = RecognitionVerificationTier.PARTIALLY_VERIFIED
        )
        assertTrue(engine.grantEvidenceBackedTitle(unverifiedTitle) is TitleGrantResult.Rejected)

        // Title missing classification binding must be rejected
        val unboundTitle = cosmeticNoDocs.copy(
            id = "title_unbound_1",
            classificationId = "",
            evidenceDocuments = listOf("DOC-1"),
            verificationTier = RecognitionVerificationTier.VERIFIED
        )
        assertTrue(engine.grantEvidenceBackedTitle(unboundTitle) is TitleGrantResult.Rejected)
    }
}
