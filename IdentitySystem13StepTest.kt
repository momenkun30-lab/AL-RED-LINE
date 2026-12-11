package com.example

import com.example.engine.IdentityCatalog
import com.example.engine.IdentityNumberGenerator
import com.example.engine.IdentityQrMatrixGenerator
import com.example.engine.IdentityRankingBridgeEngine
import com.example.engine.MultiDomainLevelEvaluator
import com.example.engine.SameDomainComparator
import com.example.model.BiText
import com.example.model.DomainExcellenceLevel
import com.example.model.IdentityHistoryEventType
import com.example.model.IdentityProfile
import com.example.model.IdentitySpatialScope
import com.example.model.IdentityTemporalScope
import com.example.model.IdentityTitlePeriodType
import com.example.model.OverallIdentityStatusCode
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Section 14 — Comprehensive 13-Step End-to-End Verification Suite for AL RED LINE IDENTITY
 * plus strict cross-domain non-bleed, same-domain comparison fairness, audited revocation,
 * and deterministic QR verification matrix tests.
 */
class IdentitySystem13StepTest {

    @Test
    fun section14_full13StepMultiDomainIdentityLifecycle_withZeroCrossDomainBleed() {
        // Step 1 & 2: New user account creates an authentic Digital Identity Card (starts genuinely INCOMPLETE)
        val userId = "user_section14_e2e"
        val idNumber = IdentityNumberGenerator.generateIdentityNumber(userId, year = 2026)
        assertTrue(idNumber.startsWith("ARL-ID-2026-"))
        assertNotEquals(idNumber, IdentityNumberGenerator.generateIdentityNumber("another_user_uid", year = 2026))

        val initialProfile = IdentityProfile(
            userId = userId,
            identityNumber = idNumber,
            displayName = "OMAR AL-NILE",
            username = "omar_nile",
            bio = "Multi-domain verified builder",
            identityCreatedAtMs = 1770000000000L,
            accountVerified = true,
            personIdentityVerified = true,
            showPrimaryTitleGlobally = true,
            qrVerificationHash = IdentityNumberGenerator.verificationHash(idNumber, userId)
        )
        var bundle = MultiDomainLevelEvaluator.assembleBundle(
            baseProfile = initialProfile,
            achievements = emptyList(),
            titles = emptyList(),
            awards = emptyList(),
            history = emptyList()
        )
        assertEquals(OverallIdentityStatusCode.INCOMPLETE, bundle.overallEvaluation.statusCode)
        assertTrue(bundle.overallEvaluation.isIncomplete)
        assertEquals(0, bundle.domainStandings.size)
        assertEquals(0, bundle.profile.verifiedAchievementsCount)

        // Step 3: Add & verify LOCAL achievement in Programming
        val step3 = IdentityRankingBridgeEngine.grantVerifiedRankingAchievement(
            currentBundle = bundle,
            domainId = "programming",
            categoryId = "cat_algorithms",
            rankingId = "cls_tech",
            rankingTitle = "Khartoum Local Programming Cup 2026",
            achievementTitle = BiText("أفضل مبرمج محلي في الخرطوم 2026", "Top Local Programmer in Khartoum 2026"),
            titleLabel = BiText("متميز محلي في البرمجة — الخرطوم", "Local Programming Honoree — Khartoum"),
            rankPosition = 2,
            spatialScope = IdentitySpatialScope.CITY,
            spatialLabel = "Khartoum",
            temporalScope = IdentityTemporalScope.YEAR,
            temporalLabel = "2026",
            achievedDateIso = "2026-03-10",
            evidenceDocs = listOf("https://code.alredline.org/khartoum-2026/rank-2"),
            independentSources = listOf("Khartoum Developers Association"),
            approvingAuthority = "AL RED LINE Technical Audit Board",
            reliabilityScore = 92,
            nowMs = 1773100000000L
        )
        bundle = step3.updatedBundle
        assertEquals(DomainExcellenceLevel.LOCAL_ACHIEVER, bundle.standingForDomain("programming")?.level)

        // Step 4: Add & verify GLOBAL achievement in Gaming (non-sequential direct jump to GLOBAL_ACHIEVER!)
        val step4 = IdentityRankingBridgeEngine.grantVerifiedRankingAchievement(
            currentBundle = bundle,
            domainId = "gaming",
            categoryId = "cat_freefire",
            rankingId = "cls_esports",
            rankingTitle = "Global Free Fire World Championship 2026",
            achievementTitle = BiText("بطل العالم في Free Fire 2026", "World Champion in Free Fire 2026"),
            titleLabel = BiText("بطل عالمي في Free Fire", "World Champion in Free Fire"),
            rankPosition = 1,
            spatialScope = IdentitySpatialScope.WORLD,
            spatialLabel = "World",
            temporalScope = IdentityTemporalScope.YEAR,
            temporalLabel = "2026",
            achievedDateIso = "2026-06-22",
            evidenceDocs = listOf("https://esports.alredline.org/world-2026/rank-1"),
            independentSources = listOf("Global Esports Federation"),
            approvingAuthority = "AL RED LINE Global Verification Council",
            reliabilityScore = 98,
            nowMs = 1782086400000L
        )
        bundle = step4.updatedBundle

        // Step 5 & 6: Add & verify CONTINENTAL achievement in Photography
        val step5 = IdentityRankingBridgeEngine.grantVerifiedRankingAchievement(
            currentBundle = bundle,
            domainId = "photography",
            categoryId = "cat_documentary_photo",
            rankingId = "cls_arts",
            rankingTitle = "Africa Continental Photography Biennale 2026",
            achievementTitle = BiText("جائزة التصوير القاري — أفريقيا 2026", "Africa Continental Photography Award 2026"),
            titleLabel = BiText("متميز قارياً في التصوير — أفريقيا", "Continental Photography Laureate — Africa"),
            rankPosition = 4,
            spatialScope = IdentitySpatialScope.CONTINENT,
            spatialLabel = "Africa",
            temporalScope = IdentityTemporalScope.YEAR,
            temporalLabel = "2026",
            achievedDateIso = "2026-08-05",
            evidenceDocs = listOf("https://arts.alredline.org/africa-photo-2026/rank-4"),
            independentSources = listOf("African Visual Arts Confederation"),
            approvingAuthority = "AL RED LINE Cultural Audit Panel",
            reliabilityScore = 95,
            nowMs = 1785888000000L
        )
        bundle = step5.updatedBundle

        // Step 7: Strict Independent Per-Domain Levels & ZERO Cross-Domain Bleed!
        assertEquals(DomainExcellenceLevel.LOCAL_ACHIEVER, bundle.standingForDomain("programming")?.level)
        assertEquals(DomainExcellenceLevel.GLOBAL_ACHIEVER, bundle.standingForDomain("gaming")?.level)
        assertEquals(DomainExcellenceLevel.CONTINENTAL_ACHIEVER, bundle.standingForDomain("photography")?.level)
        // Unrelated domains MUST stay completely unaffected (null!)
        assertNull(bundle.standingForDomain("medicine"))
        assertNull(bundle.standingForDomain("sports"))
        assertNull(bundle.standingForDomain("engineering"))

        // Step 8: Overall Identity Status automatically recalculates across all 6 transparent pillars
        assertFalse(bundle.overallEvaluation.isIncomplete)
        assertEquals(OverallIdentityStatusCode.DISTINGUISHED_GLOBAL, bundle.overallEvaluation.statusCode)
        assertEquals(6, bundle.overallEvaluation.pillars.size)

        // Step 9: MY DOMAINS exposes exactly the 3 active verified domains
        assertEquals(3, bundle.domainStandings.size)
        assertEquals(3, bundle.profile.activeDomainsCount)
        assertEquals(3, bundle.profile.verifiedAchievementsCount)
        assertEquals(3, bundle.profile.titlesCount)

        // Step 10, 11, 12: Primary title beside name + official proof metadata + link to original ranking
        assertTrue(bundle.profile.primaryTitleText.en.contains("World Champion"))
        assertEquals("gaming", bundle.profile.primaryTitleDomainId)
        val gamingTitle2026 = bundle.titlesForDomain("gaming").first()
        assertEquals("cls_esports", gamingTitle2026.rankingId)
        assertEquals(1, gamingTitle2026.rankPosition)
        assertTrue(gamingTitle2026.evidenceDocs.isNotEmpty())
        assertEquals("AL RED LINE Global Verification Council", gamingTitle2026.approvingAuthority)

        // Step 13: Update Gaming ranking for 2027 -> 2026 title MUST BE PRESERVED as HISTORICAL (never deleted!)
        val step13 = IdentityRankingBridgeEngine.updateRankingPreservingHistory(
            currentBundle = bundle,
            domainId = "gaming",
            rankingId = "cls_esports",
            rankingTitle = "Global Free Fire World Championship 2027",
            newAchievementTitle = BiText("وصيف العالم في Free Fire 2027", "World Runner-Up in Free Fire 2027"),
            newTitleLabel = BiText("المرتبة #2 عالمياً في Free Fire (2027)", "World #2 in Free Fire (2027)"),
            newRankPosition = 2,
            spatialScope = IdentitySpatialScope.WORLD,
            spatialLabel = "World",
            temporalScope = IdentityTemporalScope.YEAR,
            newTemporalLabel = "2027",
            achievedDateIso = "2027-07-15",
            evidenceDocs = listOf("https://esports.alredline.org/world-2027/rank-2"),
            independentSources = listOf("Global Esports Federation"),
            approvingAuthority = "AL RED LINE Global Verification Council",
            nowMs = 1815609600000L
        )
        bundle = step13.updatedBundle

        val gamingTitlesAfterUpdate = bundle.titlesForDomain("gaming")
        assertEquals(2, gamingTitlesAfterUpdate.size)
        val preserved2026 = gamingTitlesAfterUpdate.firstOrNull { it.temporalLabel == "2026" }
        val active2027 = gamingTitlesAfterUpdate.firstOrNull { it.temporalLabel == "2027" }
        assertNotNull(preserved2026)
        assertNotNull(active2027)
        assertFalse(preserved2026!!.isCurrent)
        assertEquals(IdentityTitlePeriodType.HISTORICAL, preserved2026.periodType)
        assertTrue(active2027!!.isCurrent)
        // Immutable history event must record archival
        assertTrue(bundle.history.any { it.eventType == IdentityHistoryEventType.TITLE_ARCHIVED_HISTORICAL })
        // Multi-year top-3 world excellence elevates Gaming to HISTORICAL_ICON while Programming stays LOCAL_ACHIEVER!
        assertEquals(DomainExcellenceLevel.HISTORICAL_ICON, bundle.standingForDomain("gaming")?.level)
        assertEquals(DomainExcellenceLevel.LOCAL_ACHIEVER, bundle.standingForDomain("programming")?.level)
    }

    @Test
    fun sameDomainComparison_comparesStrictlyWithinMatchingDomain_andPreservesAntiBiasOverview() {
        val showcases = IdentityCatalog.curatedShowcaseBundles()
        val shadow = showcases.first { it.profile.userId == "showcase_shadow_player" }
        val tariq = showcases.first { it.profile.userId == "showcase_eng_tariq" }

        val shared = SameDomainComparator.sharedDomainIds(shadow, tariq)
        assertTrue("programming" in shared)
        assertTrue("gaming" in shared)
        assertFalse("medicine" in shared)

        val progReport = SameDomainComparator.compareWithinDomain(shadow, tariq, "programming")
        assertEquals(DomainExcellenceLevel.NATIONAL_ACHIEVER, progReport.leftStanding?.level)
        assertEquals(DomainExcellenceLevel.GLOBAL_ACHIEVER, progReport.rightStanding?.level)
        assertEquals(6, progReport.leftBestRank)
        assertEquals(3, progReport.rightBestRank)

        val gamingReport = SameDomainComparator.compareWithinDomain(shadow, tariq, "gaming")
        assertEquals(DomainExcellenceLevel.HISTORICAL_ICON, gamingReport.leftStanding?.level)
        assertEquals(DomainExcellenceLevel.NATIONAL_ACHIEVER, gamingReport.rightStanding?.level)

        val overview = SameDomainComparator.multiDomainOverview(shadow, tariq)
        assertTrue(overview.antiBiasNotice.en.contains("strictly within matching domains"))
    }

    @Test
    fun auditedRevocation_marksAchievementRevoked_recalculatesOnlyAffectedDomain_andAppendsAuditTrail() {
        val shadow = IdentityCatalog.curatedShowcaseBundles().first { it.profile.userId == "showcase_shadow_player" }
        assertNotNull(shadow.standingForDomain("photography"))
        assertNotNull(shadow.standingForDomain("gaming"))

        val afterRevocation = IdentityRankingBridgeEngine.revokeAchievementWithAudit(
            currentBundle = shadow,
            achievementId = "ach_shdw_photo_local_2026",
            reason = "Independent source verification expired"
        )

        // Photography standing removed upon revocation, Gaming completely untouched
        assertNull(afterRevocation.standingForDomain("photography"))
        assertEquals(DomainExcellenceLevel.HISTORICAL_ICON, afterRevocation.standingForDomain("gaming")?.level)
        // Original record retained with revoked=true (never deleted!)
        val revokedRecord = afterRevocation.achievements.first { it.achievementId == "ach_shdw_photo_local_2026" }
        assertTrue(revokedRecord.revoked)
        assertTrue(afterRevocation.history.any { it.eventType == IdentityHistoryEventType.ACHIEVEMENT_REVOKED })
    }

    @Test
    fun qrMatrixGenerator_producesDeterministic25x25MatrixWithValidFinderPatterns() {
        val payload = "alredline://verify/ARL-ID-2026-SHDW?u=shadow_player&sig=abc123"
        val matrix1 = IdentityQrMatrixGenerator.generateMatrix(payload)
        val matrix2 = IdentityQrMatrixGenerator.generateMatrix(payload)
        assertEquals(25, matrix1.size)
        assertEquals(25, matrix1[0].size)
        // Top-left 7x7 finder corners must be dark
        assertTrue(matrix1[0][0])
        assertTrue(matrix1[0][6])
        assertTrue(matrix1[6][0])
        assertTrue(matrix1[3][3])
        // Deterministic equality
        for (r in 0 until 25) {
            assertTrue(matrix1[r].contentEquals(matrix2[r]))
        }
    }

    @Test
    fun defaultDomainsCatalog_containsAtLeast17ExtensibleDomains() {
        assertTrue(IdentityCatalog.defaultDomains.size >= 17)
        val ids = IdentityCatalog.defaultDomains.map { it.domainId }.toSet()
        assertTrue("sports" in ids)
        assertTrue("gaming" in ids)
        assertTrue("programming" in ids)
        assertTrue("medicine" in ids)
        assertTrue("engineering" in ids)
        assertTrue("photography" in ids)
        assertTrue("academic" in ids)
    }
}
