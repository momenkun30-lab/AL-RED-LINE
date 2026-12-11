package com.example

import com.example.core.CentralCoreOrchestrator
import com.example.engine.IdentityNumberGenerator
import com.example.engine.MultiDomainLevelEvaluator
import com.example.model.*
import org.junit.Assert.*
import org.junit.Test

/**
 * End-to-End Verification Suite for AL RED LINE — UNIFIED CENTRAL SYSTEM,
 * 7-Role RBAC Governance, Cross-System Automated Workflows, and Core Engine Independence.
 */
class UnifiedCentralArchitectureTest {

    private fun freshIdentityBundle(userId: String, displayName: String, username: String): UserIdentityBundle {
        val idNum = IdentityNumberGenerator.generateIdentityNumber(userId, year = 2026)
        val profile = IdentityProfile(
            userId = userId,
            identityNumber = idNum,
            displayName = displayName,
            username = username,
            bio = "AL RED LINE verified user",
            identityCreatedAtMs = 1770000000000L,
            accountVerified = true,
            personIdentityVerified = true,
            showPrimaryTitleGlobally = true,
            qrVerificationHash = IdentityNumberGenerator.verificationHash(idNum, userId)
        )
        return MultiDomainLevelEvaluator.assembleBundle(
            baseProfile = profile,
            achievements = emptyList(),
            titles = emptyList(),
            awards = emptyList(),
            history = emptyList()
        )
    }

    @Test
    fun `1 - 7-Role RBAC matrix enforces least-privilege and strictly blocks private message reads for ALL roles`() {
        assertEquals(7, AdminStaffRole.entries.size)

        // CRITICAL PRIVACY INVARIANT: ZERO admin roles may routinely read users' private messages!
        AdminStaffRole.entries.forEach { role ->
            assertFalse(
                "Role ${role.name} MUST NOT have routine private message read permission",
                role.canReadPrivateMessages
            )
        }

        // SUPER_ADMIN is the only role allowed to manage admin roles
        assertTrue(AdminStaffRole.SUPER_ADMIN.canManageRoles)
        AdminStaffRole.entries.filter { it != AdminStaffRole.SUPER_ADMIN }.forEach { role ->
            assertFalse("Only SUPER_ADMIN may manage roles", role.canManageRoles)
        }

        // RANKING_ADMIN manages rankings/entities only (not verifications, moderation, or backups)
        assertTrue(AdminStaffRole.RANKING_ADMIN.canManageRankings)
        assertTrue(AdminStaffRole.RANKING_ADMIN.canManageEntities)
        assertFalse(AdminStaffRole.RANKING_ADMIN.canManageVerifications)
        assertFalse(AdminStaffRole.RANKING_ADMIN.canModerateContent)
        assertFalse(AdminStaffRole.RANKING_ADMIN.canManageBackups)

        // VERIFICATION_ADMIN verifies achievements/identities only
        assertTrue(AdminStaffRole.VERIFICATION_ADMIN.canManageVerifications)
        assertFalse(AdminStaffRole.VERIFICATION_ADMIN.canManageRankings)
        assertFalse(AdminStaffRole.VERIFICATION_ADMIN.canModerateContent)

        // CONTENT_MODERATOR moderates public content only
        assertTrue(AdminStaffRole.CONTENT_MODERATOR.canModerateContent)
        assertFalse(AdminStaffRole.CONTENT_MODERATOR.canManageRankings)
        assertFalse(AdminStaffRole.CONTENT_MODERATOR.canManageVerifications)

        // ANALYST is strictly read-only
        assertTrue(AdminStaffRole.ANALYST.canViewAnalytics)
        assertFalse(AdminStaffRole.ANALYST.canManageSystem)
        assertFalse(AdminStaffRole.ANALYST.canManageRankings)
        assertFalse(AdminStaffRole.ANALYST.canManageVerifications)
        assertFalse(AdminStaffRole.ANALYST.canModerateContent)
        assertFalse(AdminStaffRole.ANALYST.canSupportUsers)
    }

    @Test
    fun `2 - Automated Ranking Flow processes, sorts, caps, publishes, logs audit trail, and hides drafts from User App`() {
        val candidates = listOf(
            PublishedRankingEntry(rank = 0, entityId = "ent_b", entityName = "Beta Dev", score = 91.5),
            PublishedRankingEntry(rank = 0, entityId = "ent_a", entityName = "Alpha Architect", score = 98.9),
            PublishedRankingEntry(rank = 0, entityId = "ent_c", entityName = "Gamma Coder", score = 95.0)
        )

        // Draft/Pending Review stays invisible to User App
        val pendingResult = CentralCoreOrchestrator.executeRankingPublicationFlow(
            actorId = "rank_admin_1",
            actorEmail = "rankings@alredline.org",
            actorRole = AdminStaffRole.RANKING_ADMIN,
            rankingId = "rank_pending_1",
            title = BiText("تصنيف قيد المراجعة", "Pending Review Ranking"),
            description = BiText("بانتظار النشر", "Awaiting publication"),
            domainId = "programming",
            entityType = "PERSON",
            spatialScope = "COUNTRY",
            spatialRegion = "Sudan",
            temporalScope = "YEAR",
            temporalPeriod = "2026",
            capacityLimit = 2,
            candidateEntries = candidates,
            approveAndPublish = false
        )
        assertEquals(PublishedRankingStatus.PENDING_REVIEW, pendingResult.ranking.status)
        assertTrue(CentralCoreOrchestrator.visibleRankingsForUserApp(listOf(pendingResult.ranking)).isEmpty())

        // Approved & Published ranking appears immediately in User App with deterministic 1..N ranks capped at capacityLimit
        val publishedResult = CentralCoreOrchestrator.executeRankingPublicationFlow(
            actorId = "rank_admin_1",
            actorEmail = "rankings@alredline.org",
            actorRole = AdminStaffRole.RANKING_ADMIN,
            rankingId = "rank_pub_sd_2026",
            title = BiText("أفضل المبرمجين في السودان 2026", "Top Programmers in Sudan 2026"),
            description = BiText("تصنيف معتمد رسمياً", "Officially verified ranking"),
            domainId = "programming",
            entityType = "PERSON",
            spatialScope = "COUNTRY",
            spatialRegion = "Sudan",
            temporalScope = "YEAR",
            temporalPeriod = "2026",
            capacityLimit = 2,
            candidateEntries = candidates,
            approveAndPublish = true
        )

        assertEquals(PublishedRankingStatus.PUBLISHED, publishedResult.ranking.status)
        assertEquals(2, publishedResult.ranking.entries.size)
        assertEquals("Alpha Architect", publishedResult.ranking.entries[0].entityName)
        assertEquals(1, publishedResult.ranking.entries[0].rank)
        assertEquals("Gamma Coder", publishedResult.ranking.entries[1].entityName)
        assertEquals(2, publishedResult.ranking.entries[1].rank)
        assertEquals("PUBLISH_RANKING", publishedResult.auditLog.actionType)

        val userVisible = CentralCoreOrchestrator.visibleRankingsForUserApp(
            listOf(pendingResult.ranking, publishedResult.ranking)
        )
        assertEquals(1, userVisible.size)
        assertEquals("rank_pub_sd_2026", userVisible.first().rankingId)
    }

    @Test
    fun `3 - Unauthorized admin roles are blocked from executing Ranking or Verification flows`() {
        assertThrows(SecurityException::class.java) {
            CentralCoreOrchestrator.executeRankingPublicationFlow(
                actorId = "analyst_1",
                actorEmail = "analyst@alredline.org",
                actorRole = AdminStaffRole.ANALYST,
                rankingId = "rank_illegal",
                title = BiText("محاولة", "Attempt"),
                description = BiText("", ""),
                domainId = "gaming",
                entityType = "GAME_PLAYER",
                spatialScope = "WORLD",
                spatialRegion = "World",
                temporalScope = "YEAR",
                temporalPeriod = "2026",
                capacityLimit = 10,
                candidateEntries = emptyList(),
                approveAndPublish = true
            )
        }

        val freshUser = freshIdentityBundle("user_fresh_1", "Omar", "omar")
        assertThrows(SecurityException::class.java) {
            CentralCoreOrchestrator.executeAchievementApprovalFlow(
                actorId = "mod_1",
                actorEmail = "mod@alredline.org",
                actorRole = AdminStaffRole.CONTENT_MODERATOR,
                currentBundle = freshUser,
                domainId = "programming",
                categoryId = "cat_code",
                rankingId = "rank_sd_2026",
                rankingTitle = "Sudan Top Programmers",
                rankPosition = 2,
                spatialScope = IdentitySpatialScope.COUNTRY,
                spatialLabel = "Sudan",
                temporalScope = IdentityTemporalScope.YEAR,
                temporalLabel = "2026",
                titleAr = "أفضل 10 مبرمجين في السودان",
                titleEn = "Top 10 Programmers in Sudan",
                evidenceDocs = listOf("DOC-1"),
                independentSources = listOf("Council")
            )
        }
    }

    @Test
    fun `4 - Automated Achievement Verification Flow updates ONLY target domain, emits notification, and logs immutable audit trail`() {
        val freshUser = freshIdentityBundle("user_target_1", "Salma", "salma")

        val result = CentralCoreOrchestrator.executeAchievementApprovalFlow(
            actorId = "ver_admin_1",
            actorEmail = "verify@alredline.org",
            actorRole = AdminStaffRole.VERIFICATION_ADMIN,
            currentBundle = freshUser,
            domainId = "programming",
            categoryId = "cat_algorithms",
            rankingId = "rank_sd_prog_2026",
            rankingTitle = "Sudan Top 100 Programmers 2026",
            rankPosition = 4,
            spatialScope = IdentitySpatialScope.COUNTRY,
            spatialLabel = "Sudan",
            temporalScope = IdentityTemporalScope.YEAR,
            temporalLabel = "2026",
            titleAr = "من أفضل 10 مبرمجين في السودان",
            titleEn = "Top 10 Programmers in Sudan",
            evidenceDocs = listOf("https://icpc.global/proof/salma-2026"),
            independentSources = listOf("Sudan Computing Federation")
        )

        // Multi-Domain Isolation: ONLY programming domain is elevated; gaming/sports remain untouched!
        assertEquals(1, result.updatedBundle.domainStandings.size)
        assertEquals(DomainExcellenceLevel.NATIONAL_ACHIEVER, result.updatedBundle.standingForDomain("programming")?.level)
        assertNull(result.updatedBundle.standingForDomain("gaming"))

        // Verified achievement + title + identity history + notification + admin audit log all generated
        assertEquals(1, result.updatedBundle.profile.verifiedAchievementsCount)
        assertEquals(1, result.updatedBundle.titles.size)
        assertTrue(result.notificationTitle.ar.isNotBlank())
        assertTrue(result.notificationBody.en.contains("Top 10 Programmers in Sudan"))
        assertEquals("APPROVE_VERIFIED_ACHIEVEMENT", result.auditLog.actionType)
        assertEquals(AdminStaffRole.VERIFICATION_ADMIN, result.auditLog.actorRole)
    }

    @Test
    fun `5 - Decoupled Backend Core Engines stay 100 percent OPERATIONAL even when Admin Panel is closed or disconnected`() {
        val reportWhileAdminClosed = CentralCoreOrchestrator.coreEngineHealthReport(adminPanelConnected = false)
        assertEquals(7, reportWhileAdminClosed.size)
        reportWhileAdminClosed.forEach { service ->
            assertEquals(
                "Engine ${service.serviceId} must stay OPERATIONAL when Admin Panel is closed",
                CoreServiceStatus.OPERATIONAL,
                service.status
            )
            assertTrue(service.independentOfAdminPanel)
        }
    }
}
