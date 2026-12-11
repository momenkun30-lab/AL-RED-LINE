package com.example

import com.example.engine.*
import com.example.model.BiText
import com.example.model.VerificationStatus
import com.example.viewmodel.MainViewModel
import org.junit.Assert.*
import org.junit.Test

class UserAccountGovernanceTest {

    @Test
    fun emailAuthLifecycle_hashesSaltedPbkdf2_verifiesEmail_andResetsPassword() {
        val engine = UserAccountGovernanceEngine()

        // Short password rejected
        val weak = engine.registerWithEmail("Tariq", "tariq@alredline.org", "short", AccountRole.REGULAR_USER)
        assertTrue(weak is EmailAuthResult.Error)

        // Attempt to self-register as SYSTEM_ADMIN is safely downgraded to REGULAR_USER
        val reg = engine.registerWithEmail("Tariq Ali", "Tariq@AlRedLine.org", "Str0ngPass!2026", AccountRole.SYSTEM_ADMIN)
        assertTrue(reg is EmailAuthResult.Success)
        val created = (reg as EmailAuthResult.Success).account
        assertEquals(AccountRole.REGULAR_USER, created.role)
        assertFalse(created.emailVerified)
        assertNotEquals("Str0ngPass!2026", created.passwordHashHex)
        assertTrue(created.saltHex.length >= 32)
        assertTrue(created.passwordHashHex.length >= 64)

        // Wrong password fails
        val badLogin = engine.signInWithEmail("tariq@alredline.org", "WrongPassword1")
        assertTrue(badLogin is EmailAuthResult.Error)

        // Correct password succeeds
        val goodLogin = engine.signInWithEmail("tariq@alredline.org", "Str0ngPass!2026")
        assertTrue(goodLogin is EmailAuthResult.Success)

        // Email verification flow
        val badCode = engine.verifyEmailWithCode("tariq@alredline.org", "000000")
        assertTrue(badCode is EmailAuthResult.Error)
        val okVerify = engine.verifyEmailWithCode("tariq@alredline.org", reg.issuedCode!!)
        assertTrue(okVerify is EmailAuthResult.Success)
        assertTrue((okVerify as EmailAuthResult.Success).account.emailVerified)

        // Password recovery & reset flow
        val resetReq = engine.requestPasswordReset("tariq@alredline.org")
        assertTrue(resetReq is EmailAuthResult.Success)
        val resetCode = (resetReq as EmailAuthResult.Success).issuedCode!!

        val resetDone = engine.completePasswordReset("tariq@alredline.org", resetCode, "NewSecure#2027")
        assertTrue(resetDone is EmailAuthResult.Success)
        assertTrue(engine.signInWithEmail("tariq@alredline.org", "Str0ngPass!2026") is EmailAuthResult.Error)
        assertTrue(engine.signInWithEmail("tariq@alredline.org", "NewSecure#2027") is EmailAuthResult.Success)
    }

    @Test
    fun allEightAccountRolesExist_andZeroRolesAllowSelfApproval() {
        val engine = UserAccountGovernanceEngine()
        assertEquals(8, AccountRole.entries.size)
        val matrix = engine.permissionMatrix()
        assertEquals(8, matrix.size)
        matrix.forEach { row ->
            assertFalse("No role may ever self-approve its own entity: ${row.role}", row.canSelfApproveOwnEntity)
        }
    }

    @Test
    fun entityOwnersAndManagers_cannotModifyRankings_orApproveAchievements() {
        val engine = UserAccountGovernanceEngine()
        val ownerRoles = listOf(
            AccountRole.REGULAR_USER,
            AccountRole.PROFILE_OWNER,
            AccountRole.COMPANY_REPRESENTATIVE,
            AccountRole.INSTITUTION_REPRESENTATIVE,
            AccountRole.ENTITY_MANAGER
        )

        ownerRoles.forEach { role ->
            val profile = UserAccountProfile(
                userId = "u_${role.name}",
                displayName = "Owner",
                email = "owner@alredline.org",
                emailVerified = true,
                authProvider = AccountAuthProvider.GOOGLE,
                role = role,
                ownedEntityIds = listOf("ent_technova_corp", "ent_sadiki_college"),
                linkedPersonalEntityId = "ent_alex_falco"
            )

            assertFalse(
                engine.checkPermission(profile, PlatformPermission.MODIFY_RANKING_WEIGHTS_AND_CLASSIFICATIONS).isAllowed
            )
            assertFalse(
                engine.checkPermission(profile, PlatformPermission.AUDIT_ACHIEVEMENTS_5_TIER, "ent_technova_corp").isAllowed
            )
            assertFalse(
                engine.checkPermission(profile, PlatformPermission.REVIEW_ENTITY_CLAIMS, "ent_technova_corp").isAllowed
            )
            assertFalse(
                engine.checkPermission(profile, PlatformPermission.MANAGE_USER_ROLES_AND_GOVERNANCE).isAllowed
            )
        }
    }

    @Test
    fun separationOfDuties_blocksSelfApprovalEvenForAuditorModeratorAndSystemAdmin() {
        val engine = UserAccountGovernanceEngine()
        val governanceRoles = listOf(
            AccountRole.ACHIEVEMENT_AUDITOR,
            AccountRole.MODERATOR,
            AccountRole.SYSTEM_ADMIN
        )

        governanceRoles.forEach { role ->
            val profile = UserAccountProfile(
                userId = "gov_${role.name}",
                displayName = "Governance Officer",
                email = "gov@alredline.org",
                emailVerified = true,
                authProvider = AccountAuthProvider.GOOGLE,
                role = role,
                ownedEntityIds = listOf("ent_technova_corp"),
                linkedPersonalEntityId = "ent_saad_siddiq"
            )

            // Auditing own company -> BLOCKED with conflictOfInterest = true
            val ownAudit = engine.checkPermission(
                profile,
                PlatformPermission.AUDIT_ACHIEVEMENTS_5_TIER,
                targetEntityId = "ent_technova_corp"
            )
            assertTrue(ownAudit is PermissionDecision.Denied && ownAudit.conflictOfInterest)

            // Auditing own linked personal profile -> BLOCKED with conflictOfInterest = true
            val ownPersonalAudit = engine.checkPermission(
                profile,
                PlatformPermission.AUDIT_ACHIEVEMENTS_5_TIER,
                targetEntityId = "ent_saad_siddiq"
            )
            assertTrue(ownPersonalAudit is PermissionDecision.Denied && ownPersonalAudit.conflictOfInterest)

            // Auditing an unrelated third-party entity -> ALLOWED
            val thirdPartyAudit = engine.checkPermission(
                profile,
                PlatformPermission.AUDIT_ACHIEVEMENTS_5_TIER,
                targetEntityId = "ent_sadiki_college"
            )
            assertTrue(thirdPartyAudit.isAllowed)
        }
    }

    @Test
    fun entityOwnershipClaimWorkflows_enforceReviewAuthority_andBindApprovedEntities() {
        val engine = UserAccountGovernanceEngine()
        val companyRep = UserAccountProfile(
            userId = "u_rep",
            displayName = "Lina Haddad",
            email = "lina@technova.io",
            emailVerified = true,
            authProvider = AccountAuthProvider.GOOGLE,
            role = AccountRole.COMPANY_REPRESENTATIVE
        )

        // Submit all 4 claim types
        val c1 = engine.submitEntityClaim(
            companyRep, EntityClaimType.CREATE_ENTITY_PROFILE, null,
            BiText("مختبر المدار", "Orbital Lab"), "company", "CR-NEW-1", BiText("إنشاء ملف", "Create")
        )
        val c2 = engine.submitEntityClaim(
            companyRep, EntityClaimType.CLAIM_COMPANY_OWNERSHIP, "ent_aether_robotics",
            BiText("إيثر للروبوتات", "Aether Robotics"), "company", "CR-AETH-2", BiText("ملكية", "Ownership")
        )
        val c3 = engine.submitEntityClaim(
            companyRep, EntityClaimType.VERIFY_SCHOOL_PROFILE, "ent_pioneer_sfax",
            BiText("المعهد النموذجي بصفاقس", "Pioneer Sfax"), "school", "MOE-SFAX-3", BiText("توثيق مدرسة", "School")
        )
        val c4 = engine.submitEntityClaim(
            companyRep, EntityClaimType.VERIFY_PERSONAL_IDENTITY, "ent_elena_nova",
            BiText("إيلينا نوفا", "Elena Nova"), "human", "ID-ELENA-4", BiText("إثبات هوية", "Identity")
        )
        assertEquals(VerificationStatus.PENDING, c1.status)
        assertEquals(VerificationStatus.PENDING, c2.status)
        assertEquals(VerificationStatus.PENDING, c3.status)
        assertEquals(VerificationStatus.PENDING, c4.status)

        // Company rep cannot approve their own claim
        val selfAttempt = engine.reviewEntityClaim(companyRep, c2.id, approve = true)
        assertTrue(selfAttempt is ClaimReviewResult.Denied)

        // Independent Moderator approves company ownership claim
        val moderator = UserAccountProfile(
            userId = "u_mod",
            displayName = "Nadia Moderator",
            email = "mod@alredline.org",
            emailVerified = true,
            authProvider = AccountAuthProvider.GOOGLE,
            role = AccountRole.MODERATOR
        )
        val approved = engine.reviewEntityClaim(moderator, c2.id, approve = true)
        assertTrue(approved is ClaimReviewResult.Updated)
        val upd = approved as ClaimReviewResult.Updated
        assertEquals(VerificationStatus.APPROVED, upd.claim.status)
        assertTrue("ent_aether_robotics" in upd.updatedOwnedEntityIds)

        // Approving personal identity links linkedPersonalEntityId
        val personalApproved = engine.reviewEntityClaim(moderator, c4.id, approve = true) as ClaimReviewResult.Updated
        assertEquals("ent_elena_nova", personalApproved.updatedLinkedPersonalEntityId)
    }

    @Test
    fun mainViewModel_liveRbacEnforcement_blocksRankingEditsWhenSwitchedToCompanyRep() {
        val vm = MainViewModel()
        val initialRubric = vm.uiState.value.activeRubrics.first { it.categoryId == "doctors" }
        val firstCrit = initialRubric.criteria.first()
        val initialWeight = firstCrit.weight

        // Switch active user to COMPANY_REPRESENTATIVE
        vm.switchAccountRole(AccountRole.COMPANY_REPRESENTATIVE)
        assertEquals(AccountRole.COMPANY_REPRESENTATIVE, vm.uiState.value.accountProfile.role)

        // Attempt to adjust ranking rubric weight -> MUST BE BLOCKED
        vm.adjustRubricCriterionWeight("doctors", firstCrit.id, 0.10)
        val afterWeight = vm.uiState.value.activeRubrics
            .first { it.categoryId == "doctors" }
            .criteria.first { it.id == firstCrit.id }.weight
        assertEquals(initialWeight, afterWeight, 0.0001)
        assertNotNull(vm.uiState.value.accountGovernanceFeedback)

        // Switch back to SYSTEM_ADMIN -> ranking edit now succeeds
        vm.switchAccountRole(AccountRole.SYSTEM_ADMIN)
        vm.adjustRubricCriterionWeight("doctors", firstCrit.id, 0.05)
        val adminWeight = vm.uiState.value.activeRubrics
            .first { it.categoryId == "doctors" }
            .criteria.first { it.id == firstCrit.id }.weight
        assertNotEquals(initialWeight, adminWeight, 0.0001)
    }
}
