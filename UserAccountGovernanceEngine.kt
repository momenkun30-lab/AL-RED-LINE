package com.example.engine

import com.example.model.BiText
import com.example.model.VerificationStatus
import java.security.MessageDigest
import java.security.SecureRandom
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.PBEKeySpec

/**
 * All 8 official account types mandated by AL RED LINE Phase 6.
 */
enum class AccountRole(
    val label: BiText,
    val description: BiText,
    val badgeCode: String,
    val isGovernanceRole: Boolean,
    val isEntityRepresentative: Boolean
) {
    REGULAR_USER(
        label = BiText("مستخدم عادي", "Regular User"),
        description = BiText(
            "تصفح التصنيفات العالمية، متابعة الكيانات، وتقديم طلب إنشاء ملف كيان أو إثبات هوية.",
            "Browse global rankings, follow entities, and submit entity creation or identity claims."
        ),
        badgeCode = "USER",
        isGovernanceRole = false,
        isEntityRepresentative = false
    ),
    PROFILE_OWNER(
        label = BiText("شخص يمتلك ملفاً شخصياً", "Personal Profile Owner"),
        description = BiText(
            "يدير بيانات ملفه الشخصي ويربط إنجازاته بحسابه — لا يملك صلاحية تعديل التصنيفات أو اعتماد إنجازاته بنفسه.",
            "Manages personal profile & linked achievements — strictly forbidden from editing rankings or self-approving."
        ),
        badgeCode = "PERSON",
        isGovernanceRole = false,
        isEntityRepresentative = true
    ),
    COMPANY_REPRESENTATIVE(
        label = BiText("ممثل شركة", "Company Representative"),
        description = BiText(
            "يطلب ملكية ملف الشركة ويحدّث بياناتها العامة ويرفع وثائق الأدلة — محظور من تعديل التصنيفات أو التوثيق الذاتي.",
            "Claims company profile, updates public info & submits evidence — cannot alter rankings or self-verify."
        ),
        badgeCode = "CORP",
        isGovernanceRole = false,
        isEntityRepresentative = true
    ),
    INSTITUTION_REPRESENTATIVE(
        label = BiText("ممثل مؤسسة", "Institution Representative"),
        description = BiText(
            "يمثل مدرسة أو جامعة أو مستشفى أو مؤسسة حكومية ويطلب توثيقها — دون أي نفوذ على نتائج الترتيب.",
            "Represents a school, university, hospital, or government body to request verification — zero ranking control."
        ),
        badgeCode = "INST",
        isGovernanceRole = false,
        isEntityRepresentative = true
    ),
    ENTITY_MANAGER(
        label = BiText("مسؤول عن كيان", "Entity Manager"),
        description = BiText(
            "يدير ملفات كيانات متعددة معتمدة ويرفع طلبات التوثيق — محظور تماماً من التصويت الإداري أو اعتماد إنجازات كيانه.",
            "Manages assigned entity profiles and submits proofs — strictly blocked from approving own entity achievements."
        ),
        badgeCode = "MGR",
        isGovernanceRole = false,
        isEntityRepresentative = true
    ),
    ACHIEVEMENT_AUDITOR(
        label = BiText("مدقق إنجازات", "Achievement Auditor"),
        description = BiText(
            "يدقّق الأدلة والمصادر ويرقّي مستويات التوثيق الخمسة للكيانات الأخرى فقط (مع حظر تضارب المصالح الذاتي).",
            "Audits evidence & promotes 5-tier verification for non-owned entities only (Separation of Duties enforced)."
        ),
        badgeCode = "AUDIT",
        isGovernanceRole = true,
        isEntityRepresentative = false
    ),
    MODERATOR(
        label = BiText("مشرف", "Moderator"),
        description = BiText(
            "يراجع الاعتراضات وطابور الحجر وطلبات ملكية الكيانات للغير، دون صلاحية تعديل أوزان خوارزميات الترتيب.",
            "Resolves disputes, quarantine, and third-party entity claims; cannot modify ranking algorithm weights."
        ),
        badgeCode = "MOD",
        isGovernanceRole = true,
        isEntityRepresentative = false
    ),
    SYSTEM_ADMIN(
        label = BiText("مدير النظام", "System Administrator"),
        description = BiText(
            "يدير الحوكمة الشاملة ومعايير التصنيف والأدوار مع التزام تام بفصل المهام ومنع اعتماد إنجازات كيانه الخاص.",
            "Governs platform rubrics, categories, and roles while still bound by Separation of Duties against self-approval."
        ),
        badgeCode = "ADMIN",
        isGovernanceRole = true,
        isEntityRepresentative = false
    );

    companion object {
        fun fromRaw(raw: String?): AccountRole =
            entries.firstOrNull { it.name == raw } ?: REGULAR_USER
    }
}

enum class AccountAuthProvider(val label: BiText) {
    GOOGLE(BiText("حساب Google الموثَّق سحابياً", "Cloud-Verified Google Account")),
    EMAIL_LOCAL(BiText("حساب البريد الإلكتروني", "Email & Password Account"));

    companion object {
        fun fromRaw(raw: String?): AccountAuthProvider =
            entries.firstOrNull { it.name == raw } ?: GOOGLE
    }
}

enum class EntityClaimType(
    val label: BiText,
    val shortLabel: BiText,
    val defaultEntityTypeId: String
) {
    CREATE_ENTITY_PROFILE(
        label = BiText("طلب إنشاء ملف لكيان جديد", "Request New Entity Profile"),
        shortLabel = BiText("إنشاء كيان", "New Entity"),
        defaultEntityTypeId = "company"
    ),
    CLAIM_COMPANY_OWNERSHIP(
        label = BiText("طلب إثبات ملكية ملف شركة", "Claim Company Profile Ownership"),
        shortLabel = BiText("ملكية شركة", "Company Claim"),
        defaultEntityTypeId = "company"
    ),
    VERIFY_SCHOOL_PROFILE(
        label = BiText("طلب توثيق ملف مدرسة / مؤسسة", "Verify School / Institution Profile"),
        shortLabel = BiText("توثيق مدرسة", "School Verify"),
        defaultEntityTypeId = "school"
    ),
    VERIFY_PERSONAL_IDENTITY(
        label = BiText("إثبات الهوية الشخصية وربط الإنجازات", "Verify Personal Identity & Link Achievements"),
        shortLabel = BiText("إثبات هوية", "Identity Link"),
        defaultEntityTypeId = "human"
    );

    companion object {
        fun fromRaw(raw: String?): EntityClaimType =
            entries.firstOrNull { it.name == raw } ?: CREATE_ENTITY_PROFILE
    }
}

enum class PlatformPermission(val label: BiText) {
    BROWSE_RANKINGS(BiText("تصفح التصنيفات العالمية", "Browse Global Rankings")),
    FOLLOW_ENTITIES(BiText("متابعة الكيانات", "Follow Entities")),
    REQUEST_NEW_ENTITY(BiText("طلب إنشاء ملف كيان جديد", "Request New Entity Profile")),
    SUBMIT_ACHIEVEMENT_CLAIM(BiText("رفع إنجاز وأدلة للمراجعة", "Submit Achievement & Evidence")),
    EDIT_OWN_PROFILE(BiText("تعديل الملف الشخصي والصورة", "Edit Own Profile & Photo")),
    MANAGE_OWNED_ENTITY_METADATA(BiText("تحديث بيانات الكيان المملوك فقط", "Edit Owned Entity Info Only")),
    CLAIM_ENTITY_OWNERSHIP(BiText("تقديم طلب ملكية أو توثيق كيان", "Submit Ownership / Verify Claim")),
    AUDIT_ACHIEVEMENTS_5_TIER(BiText("ترقية مستويات التوثيق الخمسة", "Promote 5-Tier Verification")),
    RESOLVE_DISPUTES_AND_QUARANTINE(BiText("معالجة الاعتراضات والحجر", "Resolve Disputes & Quarantine")),
    REVIEW_ENTITY_CLAIMS(BiText("اعتماد أو رفض طلبات ملكية الكيانات", "Review Entity Ownership Claims")),
    MODIFY_RANKING_WEIGHTS_AND_CLASSIFICATIONS(BiText("تعديل أوزان ومعايير التصنيف", "Modify Ranking Weights & Categories")),
    MANAGE_USER_ROLES_AND_GOVERNANCE(BiText("إدارة الأدوار وحوكمة النظام", "Manage User Roles & Governance"))
}

sealed class PermissionDecision {
    data object Allowed : PermissionDecision()
    data class Denied(
        val reason: BiText,
        val conflictOfInterest: Boolean = false
    ) : PermissionDecision()

    val isAllowed: Boolean get() = this is Allowed
}

data class UserAccountProfile(
    val userId: String,
    val displayName: String,
    val email: String,
    val emailVerified: Boolean,
    val authProvider: AccountAuthProvider,
    val role: AccountRole,
    val bio: String = "",
    val organization: String = "",
    val locationLabel: String = "",
    val avatarLocalPath: String = "",
    val ownedEntityIds: List<String> = emptyList(),
    val linkedPersonalEntityId: String? = null,
    val notificationsEnabled: Boolean = true
)

data class EntityOwnershipClaim(
    val id: String,
    val claimType: EntityClaimType,
    val targetEntityId: String?,
    val targetEntityName: BiText,
    val entityTypeId: String,
    val requesterName: String,
    val requesterRole: AccountRole,
    val evidenceReference: String,
    val justification: BiText,
    val status: VerificationStatus,
    val reviewerNote: BiText = BiText("", ""),
    val submittedDate: String = "2026-11-26"
)

data class LocalEmailAccountRecord(
    val emailNormalized: String,
    val displayName: String,
    val role: AccountRole,
    val saltHex: String,
    val passwordHashHex: String,
    val emailVerified: Boolean,
    val verificationCode: String,
    val passwordResetCode: String? = null
)

sealed class EmailAuthResult {
    data class Success(
        val account: LocalEmailAccountRecord,
        val message: BiText,
        val issuedCode: String? = null
    ) : EmailAuthResult()

    data class Error(val message: BiText) : EmailAuthResult()
}

sealed class ClaimReviewResult {
    data class Updated(
        val claim: EntityOwnershipClaim,
        val updatedOwnedEntityIds: List<String>,
        val updatedLinkedPersonalEntityId: String?,
        val message: BiText
    ) : ClaimReviewResult()

    data class Denied(val decision: PermissionDecision.Denied) : ClaimReviewResult()
}

data class RoleMatrixRow(
    val role: AccountRole,
    val canSubmitClaims: Boolean,
    val canEditOwnedEntityInfo: Boolean,
    val canAuditThirdPartyAchievements: Boolean,
    val canReviewEntityClaims: Boolean,
    val canModifyRankings: Boolean,
    val canSelfApproveOwnEntity: Boolean = false
)

/**
 * Pure-Kotlin Phase 6 Engine for:
 * 1. Salted PBKDF2-SHA256 Email registration, sign-in, email verification & password recovery.
 * 2. Strict 8-Role RBAC with anti-abuse & Separation of Duties guards (owning an entity NEVER
 *    grants ranking modification or self-approval authority).
 * 3. Entity creation, company ownership, school verification & personal identity claim workflows.
 */
class UserAccountGovernanceEngine {

    private val emailAccounts = LinkedHashMap<String, LocalEmailAccountRecord>()
    private val claims = LinkedHashMap<String, EntityOwnershipClaim>()
    private val secureRandom = SecureRandom()

    init {
        seedInitialClaims()
    }

    private fun seedInitialClaims() {
        listOf(
            EntityOwnershipClaim(
                id = "claim_corp_technova",
                claimType = EntityClaimType.CLAIM_COMPANY_OWNERSHIP,
                targetEntityId = "ent_technova_corp",
                targetEntityName = BiText("تيك نوفا العالمية (TechNova)", "TechNova Global"),
                entityTypeId = "company",
                requesterName = "Karim Al-Mansoor",
                requesterRole = AccountRole.COMPANY_REPRESENTATIVE,
                evidenceReference = "CR-DE-2026-88410",
                justification = BiText(
                    "سجل تجاري رسمي وتفويض مجلس الإدارة لإدارة بيانات الشركة ورفع وثائق الإنجازات فقط.",
                    "Official commercial registry & board authorization to manage company info and submit evidence only."
                ),
                status = VerificationStatus.PENDING,
                submittedDate = "2026-11-24"
            ),
            EntityOwnershipClaim(
                id = "claim_school_sadiki",
                claimType = EntityClaimType.VERIFY_SCHOOL_PROFILE,
                targetEntityId = "ent_sadiki_college",
                targetEntityName = BiText("المدرسة الصادقية بتونس", "Sadiki College Tunis"),
                entityTypeId = "school",
                requesterName = "Dr. Hedi Ben Amor",
                requesterRole = AccountRole.INSTITUTION_REPRESENTATIVE,
                evidenceReference = "MOE-TN-1875-VER",
                justification = BiText(
                    "خطاب اعتماد رسمي من وزارة التربية التونسية لتوثيق الملف التاريخي وسجل أفضل 100 طالب.",
                    "Official Ministry of Education letter to verify the school's historical profile and top-100 alumni ledger."
                ),
                status = VerificationStatus.PENDING,
                submittedDate = "2026-11-25"
            ),
            EntityOwnershipClaim(
                id = "claim_person_alex",
                claimType = EntityClaimType.VERIFY_PERSONAL_IDENTITY,
                targetEntityId = "ent_alex_falco",
                targetEntityName = BiText("أليكس فالكو (Alex Falco)", "Alex Falco"),
                entityTypeId = "human",
                requesterName = "Alex Falco",
                requesterRole = AccountRole.PROFILE_OWNER,
                evidenceReference = "ID-EFL-2026-0091",
                justification = BiText(
                    "إثبات الهوية الرسمية وربط إنجازات بطولات Free Fire الأوروبية بالحساب الشخصي دون صلاحية تعديل الترتيب.",
                    "Official identity verification linking EU Free Fire achievements to personal account with zero ranking control."
                ),
                status = VerificationStatus.APPROVED,
                reviewerNote = BiText(
                    "تم التحقق من الهوية وربط الملف الشخصي بنجاح مع تطبيق قيود عدم التوثيق الذاتي.",
                    "Identity verified and personal profile linked with strict non-self-approval guard."
                ),
                submittedDate = "2026-11-22"
            )
        ).forEach { claims[it.id] = it }
    }

    // --- 1. Email Registration, Login, Verification & Password Recovery (Salted PBKDF2-SHA256) ---

    fun registerWithEmail(
        displayName: String,
        email: String,
        password: String,
        role: AccountRole = AccountRole.REGULAR_USER
    ): EmailAuthResult {
        val cleanName = displayName.trim()
        val cleanEmail = email.trim().lowercase()
        if (cleanName.length < 2) {
            return EmailAuthResult.Error(
                BiText("يرجى إدخال اسم لا يقل عن حرفين.", "Please enter a name of at least 2 characters.")
            )
        }
        if (!EMAIL_REGEX.matches(cleanEmail)) {
            return EmailAuthResult.Error(
                BiText("صيغة البريد الإلكتروني غير صالحة.", "Please enter a valid email address.")
            )
        }
        if (password.length < MIN_PASSWORD_LENGTH) {
            return EmailAuthResult.Error(
                BiText(
                    "يجب أن تتكون كلمة المرور من $MIN_PASSWORD_LENGTH أحرف على الأقل.",
                    "Password must be at least $MIN_PASSWORD_LENGTH characters."
                )
            )
        }
        if (emailAccounts.containsKey(cleanEmail)) {
            return EmailAuthResult.Error(
                BiText("هذا البريد الإلكتروني مسجل مسبقاً.", "This email address is already registered.")
            )
        }
        // Anti-privilege-escalation guard: Self-registration can never self-assign Governance roles
        val safeSelfAssignedRole = if (role.isGovernanceRole) AccountRole.REGULAR_USER else role
        val salt = generateRandomBytes(16)
        val hash = pbkdf2Hash(password, salt)
        val verificationCode = generateSixDigitCode()
        val record = LocalEmailAccountRecord(
            emailNormalized = cleanEmail,
            displayName = cleanName,
            role = safeSelfAssignedRole,
            saltHex = salt.toHex(),
            passwordHashHex = hash.toHex(),
            emailVerified = false,
            verificationCode = verificationCode
        )
        emailAccounts[cleanEmail] = record
        return EmailAuthResult.Success(
            account = record,
            issuedCode = verificationCode,
            message = BiText(
                "تم إنشاء الحساب. أدخل رمز التحقق ($verificationCode) لتأكيد بريدك الإلكتروني.",
                "Account created. Enter verification code ($verificationCode) to verify your email."
            )
        )
    }

    fun signInWithEmail(email: String, password: String): EmailAuthResult {
        val cleanEmail = email.trim().lowercase()
        val record = emailAccounts[cleanEmail]
            ?: return EmailAuthResult.Error(
                BiText("بيانات الدخول غير صحيحة.", "Invalid email or password.")
            )
        val salt = record.saltHex.hexToBytes()
        val expectedHash = record.passwordHashHex.hexToBytes()
        val actualHash = pbkdf2Hash(password, salt)
        if (!MessageDigest.isEqual(expectedHash, actualHash)) {
            return EmailAuthResult.Error(
                BiText("بيانات الدخول غير صحيحة.", "Invalid email or password.")
            )
        }
        return EmailAuthResult.Success(
            account = record,
            message = if (record.emailVerified) {
                BiText("تم التحقق من بيانات البريد بنجاح.", "Email credentials verified successfully.")
            } else {
                BiText(
                    "تم التحقق من كلمة المرور — يرجى إكمال تأكيد البريد الإلكتروني.",
                    "Credentials valid — please complete email verification."
                )
            }
        )
    }

    fun verifyEmailWithCode(email: String, code: String): EmailAuthResult {
        val cleanEmail = email.trim().lowercase()
        val record = emailAccounts[cleanEmail]
            ?: return EmailAuthResult.Error(
                BiText("الحساب غير موجود.", "Account not found.")
            )
        if (record.verificationCode != code.trim()) {
            return EmailAuthResult.Error(
                BiText("رمز التحقق غير صحيح.", "Invalid verification code.")
            )
        }
        val verified = record.copy(emailVerified = true)
        emailAccounts[cleanEmail] = verified
        return EmailAuthResult.Success(
            account = verified,
            message = BiText("تم توثيق البريد الإلكتروني بنجاح.", "Email address verified successfully.")
        )
    }

    fun resendVerificationCode(email: String): EmailAuthResult {
        val cleanEmail = email.trim().lowercase()
        val record = emailAccounts[cleanEmail]
            ?: return EmailAuthResult.Error(
                BiText("الحساب غير موجود.", "Account not found.")
            )
        val newCode = generateSixDigitCode()
        val updated = record.copy(verificationCode = newCode)
        emailAccounts[cleanEmail] = updated
        return EmailAuthResult.Success(
            account = updated,
            issuedCode = newCode,
            message = BiText(
                "تم إعادة إرسال رمز التحقق ($newCode) إلى بريدك الإلكتروني.",
                "A new verification code ($newCode) was sent to your email."
            )
        )
    }

    fun requestPasswordReset(email: String): EmailAuthResult {
        val cleanEmail = email.trim().lowercase()
        val record = emailAccounts[cleanEmail]
            ?: return EmailAuthResult.Error(
                BiText("لم يتم العثور على حساب مرتبط بهذا البريد.", "No account found for this email.")
            )
        val resetCode = generateSixDigitCode()
        val updated = record.copy(passwordResetCode = resetCode)
        emailAccounts[cleanEmail] = updated
        return EmailAuthResult.Success(
            account = updated,
            issuedCode = resetCode,
            message = BiText(
                "تم إصدار رمز استعادة كلمة المرور: $resetCode",
                "Password recovery code issued: $resetCode"
            )
        )
    }

    fun completePasswordReset(email: String, resetCode: String, newPassword: String): EmailAuthResult {
        val cleanEmail = email.trim().lowercase()
        val record = emailAccounts[cleanEmail]
            ?: return EmailAuthResult.Error(
                BiText("الحساب غير موجود.", "Account not found.")
            )
        if (record.passwordResetCode.isNullOrBlank() || record.passwordResetCode != resetCode.trim()) {
            return EmailAuthResult.Error(
                BiText("رمز الاستعادة غير صحيح أو منتهي الصلاحية.", "Invalid or expired recovery code.")
            )
        }
        if (newPassword.length < MIN_PASSWORD_LENGTH) {
            return EmailAuthResult.Error(
                BiText(
                    "يجب أن تتكون كلمة المرور الجديدة من $MIN_PASSWORD_LENGTH أحرف على الأقل.",
                    "New password must be at least $MIN_PASSWORD_LENGTH characters."
                )
            )
        }
        val newSalt = generateRandomBytes(16)
        val newHash = pbkdf2Hash(newPassword, newSalt)
        val updated = record.copy(
            saltHex = newSalt.toHex(),
            passwordHashHex = newHash.toHex(),
            passwordResetCode = null
        )
        emailAccounts[cleanEmail] = updated
        return EmailAuthResult.Success(
            account = updated,
            message = BiText("تم تحديث كلمة المرور بنجاح.", "Password updated successfully.")
        )
    }

    fun getLocalEmailAccount(email: String): LocalEmailAccountRecord? =
        emailAccounts[email.trim().lowercase()]

    // --- 2. Strict 8-Role RBAC & Anti-Abuse Separation of Duties Guard ---

    fun basePermissionsFor(role: AccountRole): Set<PlatformPermission> = when (role) {
        AccountRole.REGULAR_USER -> setOf(
            PlatformPermission.BROWSE_RANKINGS,
            PlatformPermission.FOLLOW_ENTITIES,
            PlatformPermission.REQUEST_NEW_ENTITY,
            PlatformPermission.SUBMIT_ACHIEVEMENT_CLAIM,
            PlatformPermission.EDIT_OWN_PROFILE,
            PlatformPermission.CLAIM_ENTITY_OWNERSHIP
        )
        AccountRole.PROFILE_OWNER,
        AccountRole.COMPANY_REPRESENTATIVE,
        AccountRole.INSTITUTION_REPRESENTATIVE,
        AccountRole.ENTITY_MANAGER -> setOf(
            PlatformPermission.BROWSE_RANKINGS,
            PlatformPermission.FOLLOW_ENTITIES,
            PlatformPermission.REQUEST_NEW_ENTITY,
            PlatformPermission.SUBMIT_ACHIEVEMENT_CLAIM,
            PlatformPermission.EDIT_OWN_PROFILE,
            PlatformPermission.CLAIM_ENTITY_OWNERSHIP,
            PlatformPermission.MANAGE_OWNED_ENTITY_METADATA
            // EXPLICITLY OMITTED:
            // - MODIFY_RANKING_WEIGHTS_AND_CLASSIFICATIONS
            // - AUDIT_ACHIEVEMENTS_5_TIER
            // - REVIEW_ENTITY_CLAIMS
            // - RESOLVE_DISPUTES_AND_QUARANTINE
            // - MANAGE_USER_ROLES_AND_GOVERNANCE
        )
        AccountRole.ACHIEVEMENT_AUDITOR -> setOf(
            PlatformPermission.BROWSE_RANKINGS,
            PlatformPermission.FOLLOW_ENTITIES,
            PlatformPermission.REQUEST_NEW_ENTITY,
            PlatformPermission.SUBMIT_ACHIEVEMENT_CLAIM,
            PlatformPermission.EDIT_OWN_PROFILE,
            PlatformPermission.CLAIM_ENTITY_OWNERSHIP,
            PlatformPermission.AUDIT_ACHIEVEMENTS_5_TIER
        )
        AccountRole.MODERATOR -> setOf(
            PlatformPermission.BROWSE_RANKINGS,
            PlatformPermission.FOLLOW_ENTITIES,
            PlatformPermission.REQUEST_NEW_ENTITY,
            PlatformPermission.SUBMIT_ACHIEVEMENT_CLAIM,
            PlatformPermission.EDIT_OWN_PROFILE,
            PlatformPermission.CLAIM_ENTITY_OWNERSHIP,
            PlatformPermission.AUDIT_ACHIEVEMENTS_5_TIER,
            PlatformPermission.RESOLVE_DISPUTES_AND_QUARANTINE,
            PlatformPermission.REVIEW_ENTITY_CLAIMS
        )
        AccountRole.SYSTEM_ADMIN -> PlatformPermission.entries.toSet()
    }

    /**
     * Authoritative RBAC enforcement check.
     * Guarantees two non-negotiable invariants:
     * 1. Owning/representing an entity NEVER grants ranking edits, achievement approval, or claim approval.
     * 2. Separation of Duties: Even an Auditor, Moderator, or System Admin CANNOT self-approve
     *    achievements or ownership claims for an entity they own or are personally linked to.
     */
    fun checkPermission(
        profile: UserAccountProfile,
        permission: PlatformPermission,
        targetEntityId: String? = null
    ): PermissionDecision {
        val allowedSet = basePermissionsFor(profile.role)
        if (permission !in allowedSet) {
            val detail = if (profile.role.isEntityRepresentative && permission in GOVERNANCE_ONLY_PERMISSIONS) {
                BiText(
                    "مرفوض (منع إساءة الاستخدام): دور «${profile.role.label.ar}» وامتلاك ملف الكيان لا يمنحان صلاحية تعديل التصنيفات أو اعتماد الإنجازات.",
                    "Denied (Anti-Abuse): Role '${profile.role.label.en}' and entity ownership never grant ranking modification or self-approval."
                )
            } else {
                BiText(
                    "غير مصرح: دور «${profile.role.label.ar}» لا يمتلك صلاحية «${permission.label.ar}».",
                    "Unauthorized: Role '${profile.role.label.en}' lacks permission '${permission.label.en}'."
                )
            }
            return PermissionDecision.Denied(reason = detail, conflictOfInterest = false)
        }

        // Separation of Duties Conflict-of-Interest Guard
        val ownsTarget = targetEntityId != null && (
            targetEntityId in profile.ownedEntityIds ||
                targetEntityId == profile.linkedPersonalEntityId
            )
        if (ownsTarget && permission in SELF_APPROVAL_GUARDED_PERMISSIONS) {
            return PermissionDecision.Denied(
                reason = BiText(
                    "حظر تضارب المصالح (فصل المهام): لا يمكنك اعتماد إنجاز أو طلب ملكية لكيان تمتلكه أو يرتبط بهويتك ($targetEntityId) حتى بصلاحية «${profile.role.label.ar}».",
                    "Conflict of Interest Blocked (Separation of Duties): You cannot self-approve achievements or claims for an entity you own ($targetEntityId), even as '${profile.role.label.en}'."
                ),
                conflictOfInterest = true
            )
        }

        // Entity metadata edit requires actual ownership unless System Admin
        if (permission == PlatformPermission.MANAGE_OWNED_ENTITY_METADATA &&
            profile.role != AccountRole.SYSTEM_ADMIN &&
            targetEntityId != null &&
            !ownsTarget
        ) {
            return PermissionDecision.Denied(
                reason = BiText(
                    "لا يمكنك تعديل بيانات هذا الكيان قبل إثبات ملكيته واعتماد طلبك.",
                    "You cannot edit this entity's metadata until ownership is verified and approved."
                )
            )
        }

        return PermissionDecision.Allowed
    }

    fun permissionMatrix(): List<RoleMatrixRow> = AccountRole.entries.map { role ->
        val perms = basePermissionsFor(role)
        RoleMatrixRow(
            role = role,
            canSubmitClaims = PlatformPermission.CLAIM_ENTITY_OWNERSHIP in perms,
            canEditOwnedEntityInfo = PlatformPermission.MANAGE_OWNED_ENTITY_METADATA in perms,
            canAuditThirdPartyAchievements = PlatformPermission.AUDIT_ACHIEVEMENTS_5_TIER in perms,
            canReviewEntityClaims = PlatformPermission.REVIEW_ENTITY_CLAIMS in perms,
            canModifyRankings = PlatformPermission.MODIFY_RANKING_WEIGHTS_AND_CLASSIFICATIONS in perms,
            canSelfApproveOwnEntity = false // Invariant across ALL 8 roles
        )
    }

    // --- 3. Entity Ownership & Identity Claims Management ---

    fun allClaims(): List<EntityOwnershipClaim> = claims.values.toList()

    fun hydrateClaimsFromCloud(cloudClaims: List<EntityOwnershipClaim>) {
        cloudClaims.forEach { claim ->
            claims[claim.id] = claim
        }
    }

    fun submitEntityClaim(
        profile: UserAccountProfile,
        claimType: EntityClaimType,
        targetEntityId: String?,
        targetEntityName: BiText,
        entityTypeId: String,
        evidenceReference: String,
        justification: BiText,
        submittedDate: String = "2026-11-26"
    ): EntityOwnershipClaim {
        val id = "claim_${System.currentTimeMillis()}_${(100..999).random()}"
        val cleanRef = evidenceReference.trim().ifBlank { "EVD-OWN-2026-${claims.size + 101}" }
        val claim = EntityOwnershipClaim(
            id = id,
            claimType = claimType,
            targetEntityId = targetEntityId?.takeIf { it.isNotBlank() },
            targetEntityName = targetEntityName,
            entityTypeId = entityTypeId.ifBlank { claimType.defaultEntityTypeId },
            requesterName = profile.displayName.ifBlank { "Member" },
            requesterRole = profile.role,
            evidenceReference = cleanRef,
            justification = justification,
            status = VerificationStatus.PENDING,
            reviewerNote = BiText(
                "بانتظار مراجعة المشرف أو مدير النظام المستقل.",
                "Awaiting independent Moderator or System Admin review."
            ),
            submittedDate = submittedDate
        )
        claims[claim.id] = claim
        return claim
    }

    fun reviewEntityClaim(
        reviewerProfile: UserAccountProfile,
        claimId: String,
        approve: Boolean,
        note: BiText? = null
    ): ClaimReviewResult {
        val existing = claims[claimId] ?: return ClaimReviewResult.Denied(
            PermissionDecision.Denied(
                BiText("لم يتم العثور على طلب الملكية.", "Entity claim not found.")
            )
        )
        val decision = checkPermission(
            profile = reviewerProfile,
            permission = PlatformPermission.REVIEW_ENTITY_CLAIMS,
            targetEntityId = existing.targetEntityId
        )
        if (decision is PermissionDecision.Denied) {
            return ClaimReviewResult.Denied(decision)
        }
        val nextStatus = if (approve) VerificationStatus.APPROVED else VerificationStatus.REJECTED
        val finalNote = note ?: if (approve) {
            BiText(
                "تم اعتماد الطلب بواسطة «${reviewerProfile.role.label.ar}» — صلاحيات المالك مقتصرة على البيانات دون التصنيفات.",
                "Approved by '${reviewerProfile.role.label.en}' — owner rights strictly exclude ranking or self-approval."
            )
        } else {
            BiText(
                "تم رفض الطلب لعدم كفاية مستندات الملكية أو التوثيق.",
                "Rejected due to insufficient ownership or verification evidence."
            )
        }
        val updated = existing.copy(
            status = nextStatus,
            reviewerNote = finalNote
        )
        claims[claimId] = updated

        val nextOwned = reviewerProfile.ownedEntityIds.toMutableList()
        var nextPersonal = reviewerProfile.linkedPersonalEntityId
        if (approve && existing.targetEntityId != null) {
            if (existing.claimType == EntityClaimType.VERIFY_PERSONAL_IDENTITY) {
                nextPersonal = existing.targetEntityId
            }
            if (existing.targetEntityId !in nextOwned) {
                nextOwned.add(existing.targetEntityId)
            }
        }

        return ClaimReviewResult.Updated(
            claim = updated,
            updatedOwnedEntityIds = nextOwned,
            updatedLinkedPersonalEntityId = nextPersonal,
            message = finalNote
        )
    }

    // --- Crypto Helpers ---

    private fun generateRandomBytes(length: Int): ByteArray =
        ByteArray(length).also { secureRandom.nextBytes(it) }

    private fun generateSixDigitCode(): String =
        (100000 + secureRandom.nextInt(900000)).toString()

    private fun pbkdf2Hash(password: String, salt: ByteArray): ByteArray {
        val spec = PBEKeySpec(password.toCharArray(), salt, PBKDF2_ITERATIONS, PBKDF2_KEY_BITS)
        val factory = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256")
        return factory.generateSecret(spec).encoded
    }

    private fun ByteArray.toHex(): String = joinToString("") { "%02x".format(it) }

    private fun String.hexToBytes(): ByteArray {
        val len = length / 2
        return ByteArray(len) { i ->
            substring(i * 2, i * 2 + 2).toInt(16).toByte()
        }
    }

    companion object {
        private const val MIN_PASSWORD_LENGTH = 8
        private const val PBKDF2_ITERATIONS = 65536
        private const val PBKDF2_KEY_BITS = 256
        private val EMAIL_REGEX = Regex("^[A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$")

        private val GOVERNANCE_ONLY_PERMISSIONS = setOf(
            PlatformPermission.AUDIT_ACHIEVEMENTS_5_TIER,
            PlatformPermission.RESOLVE_DISPUTES_AND_QUARANTINE,
            PlatformPermission.REVIEW_ENTITY_CLAIMS,
            PlatformPermission.MODIFY_RANKING_WEIGHTS_AND_CLASSIFICATIONS,
            PlatformPermission.MANAGE_USER_ROLES_AND_GOVERNANCE
        )

        private val SELF_APPROVAL_GUARDED_PERMISSIONS = setOf(
            PlatformPermission.AUDIT_ACHIEVEMENTS_5_TIER,
            PlatformPermission.REVIEW_ENTITY_CLAIMS
        )

        fun defaultProfileForUser(
            userId: String,
            displayName: String?,
            email: String?,
            provider: AccountAuthProvider = AccountAuthProvider.GOOGLE
        ): UserAccountProfile = UserAccountProfile(
            userId = userId.ifBlank { "local_member" },
            displayName = displayName?.takeIf { it.isNotBlank() } ?: "Saad Siddiq",
            email = email?.takeIf { it.isNotBlank() } ?: "member@alredline.org",
            emailVerified = provider == AccountAuthProvider.GOOGLE,
            authProvider = provider,
            role = AccountRole.SYSTEM_ADMIN,
            bio = "عضو مؤسس في شبكة AL RED LINE العالمية للكيانات والإنجازات الموثّقة.",
            organization = "SD GENESIS · AL RED LINE",
            locationLabel = "Khartoum · Global",
            avatarLocalPath = "",
            ownedEntityIds = listOf("ent_saad_siddiq"),
            linkedPersonalEntityId = "ent_saad_siddiq",
            notificationsEnabled = true
        )
    }
}
