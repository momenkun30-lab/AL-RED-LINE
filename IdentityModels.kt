package com.example.model

/**
 * AL RED LINE IDENTITY — Global Multi-Domain Digital Identity System Models.
 *
 * Core Philosophy:
 * - Multi-Domain Isolation: Excellence in one domain (e.g., Gaming -> GLOBAL_ACHIEVER)
 *   NEVER automatically grants or elevates status in another domain (e.g., Programming, Medicine).
 * - Non-Sequential Per-Domain Levels: A user can achieve GLOBAL_ACHIEVER directly without
 *   prior LOCAL_ACHIEVER or NATIONAL_ACHIEVER steps.
 * - Authentic Evidence-Backed Titles: Official titles are bound to rankings, domains,
 *   spatial/temporal scopes, independent sources, and approving authorities — never follower counts.
 * - Immutable Historical Preservation: Ranking updates archive prior titles as HISTORICAL
 *   rather than deleting them.
 */

enum class DomainExcellenceLevel(
    val code: String,
    val tierWeight: Int,
    val label: BiText,
    val criteriaSummary: BiText
) {
    LOCAL_ACHIEVER(
        code = "LOCAL_ACHIEVER",
        tierWeight = 1,
        label = BiText("متميز محلياً", "LOCAL ACHIEVER"),
        criteriaSummary = BiText(
            "إنجاز موثّق ومعتمد على مستوى المدينة أو المجتمع المحلي في هذا المجال فقط.",
            "Verified achievement endorsed at city or local level strictly within this domain."
        )
    ),
    NATIONAL_ACHIEVER(
        code = "NATIONAL_ACHIEVER",
        tierWeight = 2,
        label = BiText("متميز وطنياً", "NATIONAL ACHIEVER"),
        criteriaSummary = BiText(
            "تصنيف وطني معتمد أو إنجاز موثّق على مستوى الدولة داخل هذا المجال.",
            "Official national ranking or country-level verified achievement within this domain."
        )
    ),
    CONTINENTAL_ACHIEVER(
        code = "CONTINENTAL_ACHIEVER",
        tierWeight = 3,
        label = BiText("متميز قارياً", "CONTINENTAL ACHIEVER"),
        criteriaSummary = BiText(
            "حضور رسمي موثّق وتصنيف متقدم على مستوى القارة داخل هذا المجال.",
            "Verified continental ranking and audited regional impact within this domain."
        )
    ),
    GLOBAL_ACHIEVER(
        code = "GLOBAL_ACHIEVER",
        tierWeight = 4,
        label = BiText("متميز عالمياً", "GLOBAL ACHIEVER"),
        criteriaSummary = BiText(
            "إنجاز عالمي موثّق أو ترتيب عالمي رسمي في تصنيفات AL RED LINE لهذا المجال.",
            "Verified global achievement or official world ranking in AL RED LINE for this domain."
        )
    ),
    HISTORICAL_ICON(
        code = "HISTORICAL_ICON",
        tierWeight = 5,
        label = BiText("أيقونة تاريخية", "HISTORICAL ICON"),
        criteriaSummary = BiText(
            "إنجاز تاريخي ممتد أو رقم قياسي عالمي معتمد عبر الزمن داخل هذا المجال.",
            "Enduring historical milestone or multi-era verified world record in this domain."
        )
    );

    companion object {
        fun fromCode(code: String): DomainExcellenceLevel =
            entries.firstOrNull { it.code.equals(code, ignoreCase = true) } ?: LOCAL_ACHIEVER
    }
}

enum class IdentitySpatialScope(
    val code: String,
    val weight: Int,
    val label: BiText
) {
    CITY("CITY", 1, BiText("محلي / المدينة", "Local / City")),
    COUNTRY("COUNTRY", 2, BiText("وطني / الدولة", "National / Country")),
    CONTINENT("CONTINENT", 3, BiText("قاري / القارة", "Continental")),
    WORLD("WORLD", 4, BiText("عالمي / العالم", "Global / World"));

    companion object {
        fun fromCode(code: String): IdentitySpatialScope =
            entries.firstOrNull { it.code.equals(code, ignoreCase = true) } ?: CITY
    }
}

enum class IdentityTemporalScope(
    val code: String,
    val label: BiText
) {
    YEAR("YEAR", BiText("سنوي", "Annual")),
    DECADE("DECADE", BiText("عقدي", "Decade")),
    CENTURY("CENTURY", BiText("قرني", "Century")),
    FULL_HISTORY("FULL_HISTORY", BiText("التاريخ الكامل", "Full History"));

    companion object {
        fun fromCode(code: String): IdentityTemporalScope =
            entries.firstOrNull { it.code.equals(code, ignoreCase = true) } ?: YEAR
    }
}

enum class IdentityTitlePeriodType(
    val code: String,
    val label: BiText
) {
    CURRENT("CURRENT", BiText("لقب حالي", "Current Title")),
    HISTORICAL("HISTORICAL", BiText("لقب تاريخي", "Historical Title")),
    ANNUAL("ANNUAL", BiText("لقب سنوي", "Annual Title")),
    SEASONAL("SEASONAL", BiText("لقب موسمي", "Seasonal Title")),
    CONTINENTAL("CONTINENTAL", BiText("لقب قاري", "Continental Title")),
    GLOBAL("GLOBAL", BiText("لقب عالمي", "Global Title")),
    LIFETIME("LIFETIME", BiText("لقب مدى الحياة", "Lifetime Title"));

    companion object {
        fun fromCode(code: String): IdentityTitlePeriodType =
            entries.firstOrNull { it.code.equals(code, ignoreCase = true) } ?: CURRENT
    }
}

enum class OverallIdentityStatusCode(
    val code: String,
    val label: BiText,
    val summary: BiText
) {
    INCOMPLETE(
        code = "INCOMPLETE",
        label = BiText("غير مكتملة", "Incomplete"),
        summary = BiText(
            "لا توجد إنجازات موثّقة كافية بعد. تظل الهوية حقيقية وشفافة حتى اعتماد أول إنجاز موثّق.",
            "Insufficient verified achievements yet. Identity remains authentic and transparent until verified evidence is approved."
        )
    ),
    EMERGING_SPECIALIST(
        code = "EMERGING_SPECIALIST",
        label = BiText("متخصص صاعد", "Emerging Specialist"),
        summary = BiText(
            "حضور موثّق مبدئي في مجال واحد بأدلة معتمدة دون تضخيم أو تداخل بين المجالات.",
            "Initial verified footprint in one domain backed by audited evidence."
        )
    ),
    ESTABLISHED_MULTI_DOMAIN(
        code = "ESTABLISHED_MULTI_DOMAIN",
        label = BiText("هوية متعددة المجالات راسخة", "Established Multi-Domain"),
        summary = BiText(
            "إنجازات موثّقة مستقلة عبر مجالات متعددة ونطاقات مكانية وزمانية متنوعة.",
            "Independent verified achievements spanning multiple domains and geographic scopes."
        )
    ),
    DISTINGUISHED_GLOBAL(
        code = "DISTINGUISHED_GLOBAL",
        label = BiText("تميز عالمي متعدد المجالات", "Distinguished Global"),
        summary = BiText(
            "حضور عالمي موثّق مع تنوّع في المجالات وموثوقية عالية للأدلة واستمرارية زمنية.",
            "Verified global standing paired with multi-domain rigor, high evidence reliability, and continuity."
        )
    ),
    HISTORIC_FIGURE(
        code = "HISTORIC_FIGURE",
        label = BiText("شخصية تاريخية موثّقة", "Historic Verified Figure"),
        summary = BiText(
            "إرث موثّق عبر أزمنة متعددة وألقاب تاريخية وحالية محمية بأعلى معايير التدقيق.",
            "Multi-era verified legacy with preserved historical and global honors under highest audit standards."
        )
    );

    companion object {
        fun fromCode(code: String): OverallIdentityStatusCode =
            entries.firstOrNull { it.code.equals(code, ignoreCase = true) } ?: INCOMPLETE
    }
}

enum class IdentityVerificationLayer(
    val code: String,
    val orderIndex: Int,
    val title: BiText,
    val subtitle: BiText
) {
    ACCOUNT_VERIFICATION(
        code = "ACCOUNT_VERIFICATION",
        orderIndex = 1,
        title = BiText("1. توثيق الحساب", "1. Account Verification"),
        subtitle = BiText("التحقق من ملكية الحساب وسلامة بيانات التسجيل.", "Validates account ownership and sign-in integrity.")
    ),
    PERSON_IDENTITY_VERIFICATION(
        code = "PERSON_IDENTITY_VERIFICATION",
        orderIndex = 2,
        title = BiText("2. توثيق هوية الشخص", "2. Person Identity Verification"),
        subtitle = BiText("مطابقة الهوية الحقيقية للشخص دون منح أي ألقاب إنجاز تلقائياً.", "Confirms real-world personal identity without granting achievement titles.")
    ),
    ACHIEVEMENT_VERIFICATION(
        code = "ACHIEVEMENT_VERIFICATION",
        orderIndex = 3,
        title = BiText("3. توثيق الإنجاز", "3. Achievement Verification"),
        subtitle = BiText("تدقيق الأدلة الرسمية والمصادر المستقلة لكل إنجاز على حدة.", "Audits official proof documents and independent sources per achievement.")
    ),
    TITLE_ENDORSEMENT(
        code = "TITLE_ENDORSEMENT",
        orderIndex = 4,
        title = BiText("4. اعتماد اللقب", "4. Title Endorsement"),
        subtitle = BiText("ربط اللقب الرسمي مباشرة بالتصنيف والترتيب والجهة المعتمدة.", "Binds official titles directly to a verified ranking, rank, and approving authority.")
    ),
    DOMAIN_EXCELLENCE_LEVEL(
        code = "DOMAIN_EXCELLENCE_LEVEL",
        orderIndex = 5,
        title = BiText("5. مستوى التميز داخل المجال", "5. Domain Excellence Level"),
        subtitle = BiText("ترقية مستوى مجال واحد فقط استناداً إلى إنجازاته الموثّقة حصراً.", "Elevates a single isolated domain strictly from its own verified achievements.")
    );

    companion object {
        fun fromCode(code: String): IdentityVerificationLayer =
            entries.firstOrNull { it.code.equals(code, ignoreCase = true) } ?: ACCOUNT_VERIFICATION
    }
}

enum class VerificationCaseKind(val code: String, val label: BiText) {
    VERIFICATION_REQUEST("VERIFICATION_REQUEST", BiText("طلب توثيق", "Verification Request")),
    APPEAL("APPEAL", BiText("اعتراض / استئناف", "Appeal / Challenge")),
    REVOCATION_REVIEW("REVOCATION_REVIEW", BiText("مراجعة سحب لقب", "Revocation Review"));

    companion object {
        fun fromCode(code: String): VerificationCaseKind =
            entries.firstOrNull { it.code.equals(code, ignoreCase = true) } ?: VERIFICATION_REQUEST
    }
}

enum class VerificationCaseStatus(val code: String, val label: BiText) {
    PENDING("PENDING", BiText("قيد الانتظار", "Pending")),
    UNDER_REVIEW("UNDER_REVIEW", BiText("قيد التدقيق", "Under Review")),
    APPROVED("APPROVED", BiText("معتمد", "Approved")),
    REJECTED("REJECTED", BiText("مرفوض", "Rejected")),
    REVOKED("REVOKED", BiText("تم السحب", "Revoked"));

    companion object {
        fun fromCode(code: String): VerificationCaseStatus =
            entries.firstOrNull { it.code.equals(code, ignoreCase = true) } ?: PENDING
    }
}

enum class IdentityHistoryEventType(val code: String, val label: BiText) {
    IDENTITY_CREATED("IDENTITY_CREATED", BiText("إنشاء الهوية الرقمية", "Identity Created")),
    ACHIEVEMENT_VERIFIED("ACHIEVEMENT_VERIFIED", BiText("توثيق إنجاز", "Achievement Verified")),
    TITLE_GRANTED("TITLE_GRANTED", BiText("منح لقب رسمي", "Title Granted")),
    TITLE_ARCHIVED_HISTORICAL("TITLE_ARCHIVED_HISTORICAL", BiText("حفظ لقب تاريخي", "Historical Title Preserved")),
    DOMAIN_LEVEL_UPDATED("DOMAIN_LEVEL_UPDATED", BiText("تحديث مستوى مجال", "Domain Level Updated")),
    OVERALL_STATUS_RECALCULATED("OVERALL_STATUS_RECALCULATED", BiText("تحديث حالة التميز العام", "Overall Status Recalculated")),
    APPEAL_SUBMITTED("APPEAL_SUBMITTED", BiText("تقديم اعتراض", "Appeal Submitted")),
    APPEAL_RESOLVED("APPEAL_RESOLVED", BiText("حسم اعتراض", "Appeal Resolved")),
    ACHIEVEMENT_REVOKED("ACHIEVEMENT_REVOKED", BiText("سحب إنجاز بموجب تدقيق", "Achievement Revoked")),
    TITLE_REVOKED("TITLE_REVOKED", BiText("سحب لقب بموجب تدقيق", "Title Revoked"));

    companion object {
        fun fromCode(code: String): IdentityHistoryEventType =
            entries.firstOrNull { it.code.equals(code, ignoreCase = true) } ?: IDENTITY_CREATED
    }
}

data class IdentityDomainDefinition(
    val domainId: String,
    val name: BiText,
    val description: BiText,
    val iconKey: String,
    val accentHex: String,
    val active: Boolean = true
)

data class DomainCategory(
    val categoryId: String,
    val domainId: String,
    val name: BiText,
    val linkedClassificationId: String = ""
)

data class IdentityProfile(
    val userId: String,
    val identityNumber: String,
    val displayName: String,
    val username: String,
    val avatarBase64: String = "",
    val bio: String = "",
    val identityCreatedAtMs: Long = 0L,
    val accountVerified: Boolean = false,
    val personIdentityVerified: Boolean = false,
    val verifiedAchievementsCount: Int = 0,
    val titlesCount: Int = 0,
    val activeDomainsCount: Int = 0,
    val overallStatusCode: OverallIdentityStatusCode = OverallIdentityStatusCode.INCOMPLETE,
    val overallStatusLabel: BiText = OverallIdentityStatusCode.INCOMPLETE.label,
    val primaryTitleText: BiText = BiText("", ""),
    val primaryTitleDomainId: String = "",
    val showPrimaryTitleGlobally: Boolean = true,
    val qrVerificationHash: String = "",
    val isReferenceShowcase: Boolean = false
)

data class DomainStanding(
    val levelId: String,
    val userId: String,
    val domainId: String,
    val level: DomainExcellenceLevel,
    val verifiedCount: Int,
    val bestRank: Int,
    val bestSpatialScope: IdentitySpatialScope,
    val evidenceSummary: String,
    val updatedAtMs: Long = 0L
)

data class AchievementClaimRecord(
    val recordId: String,
    val userId: String,
    val domainId: String,
    val categoryId: String = "",
    val title: BiText,
    val rankingId: String = "",
    val claimedRank: Int = 1,
    val spatialScope: IdentitySpatialScope = IdentitySpatialScope.CITY,
    val spatialLabel: String = "",
    val temporalScope: IdentityTemporalScope = IdentityTemporalScope.YEAR,
    val temporalLabel: String = "2026",
    val evidenceUrls: List<String> = emptyList(),
    val independentSources: List<String> = emptyList(),
    val status: VerificationCaseStatus = VerificationCaseStatus.PENDING,
    val reviewerNote: String = "",
    val createdAtMs: Long = 0L
)

data class VerifiedIdentityAchievement(
    val achievementId: String,
    val userId: String,
    val domainId: String,
    val categoryId: String = "",
    val title: BiText,
    val rankingId: String,
    val rankPosition: Int,
    val spatialScope: IdentitySpatialScope,
    val spatialLabel: String,
    val temporalScope: IdentityTemporalScope,
    val temporalLabel: String,
    val achievedDateIso: String,
    val evidenceDocs: List<String>,
    val independentSources: List<String>,
    val approvingAuthority: String,
    val reliabilityScore: Int,
    val revoked: Boolean = false,
    val revocationReason: String = "",
    val createdAtMs: Long = 0L
)

data class IdentityTitle(
    val titleId: String,
    val userId: String,
    val domainId: String,
    val achievementId: String,
    val rankingId: String,
    val rankPosition: Int,
    val label: BiText,
    val periodType: IdentityTitlePeriodType,
    val spatialScope: IdentitySpatialScope,
    val spatialLabel: String,
    val temporalLabel: String,
    val earnedDateIso: String,
    val approvingAuthority: String,
    val evidenceDocs: List<String>,
    val isCurrent: Boolean = true,
    val revoked: Boolean = false,
    val createdAtMs: Long = 0L
)

data class IdentityRankingAward(
    val awardId: String,
    val userId: String,
    val domainId: String,
    val rankingId: String,
    val rankingTitle: String,
    val rankPosition: Int,
    val spatialScope: IdentitySpatialScope,
    val temporalLabel: String,
    val generatedTitleId: String,
    val awardedBy: String,
    val createdAtMs: Long = 0L
)

data class IdentityHistoryEvent(
    val eventId: String,
    val userId: String,
    val domainId: String,
    val eventType: IdentityHistoryEventType,
    val summary: BiText,
    val relatedRecordId: String,
    val actorId: String,
    val createdAtMs: Long = 0L
)

data class IdentityVerificationCase(
    val verificationId: String,
    val userId: String,
    val layer: IdentityVerificationLayer,
    val caseKind: VerificationCaseKind,
    val targetRecordId: String,
    val domainId: String,
    val statement: String,
    val evidenceDocs: List<String>,
    val status: VerificationCaseStatus,
    val decisionNote: String = "",
    val createdAtMs: Long = 0L
)

data class IdentityBadge(
    val badgeId: String,
    val userId: String,
    val domainId: String,
    val badgeCode: String,
    val label: BiText,
    val accentHex: String
)

data class IdentityDomainStatistics(
    val statId: String,
    val userId: String,
    val domainId: String,
    val verifiedAchievementsCount: Int,
    val currentTitlesCount: Int,
    val historicalTitlesCount: Int,
    val bestRank: Int,
    val activeYearsCount: Int,
    val averageReliability: Int
)

data class OverallStatusPillar(
    val key: String,
    val title: BiText,
    val detail: BiText,
    val strengthFraction: Float
)

data class OverallIdentityEvaluation(
    val statusCode: OverallIdentityStatusCode,
    val statusLabel: BiText,
    val explanation: BiText,
    val pillars: List<OverallStatusPillar>,
    val isIncomplete: Boolean
)

data class UserIdentityBundle(
    val profile: IdentityProfile,
    val domainStandings: List<DomainStanding>,
    val achievements: List<VerifiedIdentityAchievement>,
    val titles: List<IdentityTitle>,
    val awards: List<IdentityRankingAward>,
    val badges: List<IdentityBadge>,
    val domainStats: List<IdentityDomainStatistics>,
    val history: List<IdentityHistoryEvent>,
    val overallEvaluation: OverallIdentityEvaluation
) {
    fun activeAchievements(): List<VerifiedIdentityAchievement> = achievements.filter { !it.revoked }
    fun activeTitles(): List<IdentityTitle> = titles.filter { !it.revoked }
    fun standingForDomain(domainId: String): DomainStanding? = domainStandings.firstOrNull { it.domainId == domainId }
    fun titlesForDomain(domainId: String): List<IdentityTitle> = titles.filter { it.domainId == domainId && !it.revoked }
    fun achievementsForDomain(domainId: String): List<VerifiedIdentityAchievement> = achievements.filter { it.domainId == domainId && !it.revoked }
    fun awardsForDomain(domainId: String): List<IdentityRankingAward> = awards.filter { it.domainId == domainId }
    fun historyForDomain(domainId: String): List<IdentityHistoryEvent> = history.filter { it.domainId == domainId }
}

data class SameDomainComparisonReport(
    val domain: IdentityDomainDefinition,
    val leftProfile: IdentityProfile,
    val rightProfile: IdentityProfile,
    val leftStanding: DomainStanding?,
    val rightStanding: DomainStanding?,
    val leftBestRank: Int?,
    val rightBestRank: Int?,
    val leftVerifiedCount: Int,
    val rightVerifiedCount: Int,
    val leftCurrentTitles: List<IdentityTitle>,
    val rightCurrentTitles: List<IdentityTitle>,
    val leftHistoricalTitles: List<IdentityTitle>,
    val rightHistoricalTitles: List<IdentityTitle>,
    val leftAverageReliability: Int,
    val rightAverageReliability: Int,
    val summaryNote: BiText
)

data class MultiDomainFootprintOverview(
    val leftProfile: IdentityProfile,
    val rightProfile: IdentityProfile,
    val sharedDomainIds: List<String>,
    val leftStandings: List<DomainStanding>,
    val rightStandings: List<DomainStanding>,
    val antiBiasNotice: BiText
)
