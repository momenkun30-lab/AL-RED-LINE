package com.example.model

/**
 * Official 7-Role RBAC hierarchy for the decoupled AL RED LINE Admin Control Panel.
 * Enforced server-side via Firestore Security Rules (/admin_roles/{uid}).
 *
 * CRITICAL PRIVACY INVARIANT:
 * [canReadPrivateMessages] is strictly `false` for ALL 7 roles.
 * Routine reading of users' private direct/group messages is prohibited at both
 * application and Firestore security rule layers.
 */
enum class AdminStaffRole(
    val label: BiText,
    val description: BiText,
    val canManageRoles: Boolean,
    val canManageSystem: Boolean,
    val canManageRankings: Boolean,
    val canManageEntities: Boolean,
    val canManageVerifications: Boolean,
    val canModerateContent: Boolean,
    val canSupportUsers: Boolean,
    val canViewAnalytics: Boolean,
    val canManageBackups: Boolean,
    val canReadPrivateMessages: Boolean = false
) {
    SUPER_ADMIN(
        label = BiText("المشرف الأعلى", "Super Admin"),
        description = BiText(
            "صلاحيات كاملة لإدارة الأدوار، البنية المركزية، النسخ الاحتياطي، وكافة الأنظمة مع احترام خصوصية الرسائل الخاصة.",
            "Full governance across roles, central configuration, backups, and all modules while preserving private message privacy."
        ),
        canManageRoles = true,
        canManageSystem = true,
        canManageRankings = true,
        canManageEntities = true,
        canManageVerifications = true,
        canModerateContent = true,
        canSupportUsers = true,
        canViewAnalytics = true,
        canManageBackups = true
    ),
    SYSTEM_ADMIN(
        label = BiText("مدير النظام", "System Admin"),
        description = BiText(
            "إدارة البنية التحتية، مراقبة المحركات المركزية، الإعلانات الرسمية، والنسخ الاحتياطي دون تعديل صلاحيات المشرف الأعلى.",
            "Manages infrastructure, backend engine telemetry, announcements, and backups without mutating Super Admin roles."
        ),
        canManageRoles = false,
        canManageSystem = true,
        canManageRankings = true,
        canManageEntities = true,
        canManageVerifications = true,
        canModerateContent = true,
        canSupportUsers = true,
        canViewAnalytics = true,
        canManageBackups = true
    ),
    RANKING_ADMIN(
        label = BiText("مدير التصنيفات", "Ranking Admin"),
        description = BiText(
            "إنشاء ومراجعة ونشر التصنيفات المكانية والزمانية وإدارة ملفات الكيانات والمجالات.",
            "Creates, reviews, and publishes spatial/temporal rankings and manages central entity catalogs and domains."
        ),
        canManageRoles = false,
        canManageSystem = false,
        canManageRankings = true,
        canManageEntities = true,
        canManageVerifications = false,
        canModerateContent = false,
        canSupportUsers = false,
        canViewAnalytics = true,
        canManageBackups = false
    ),
    VERIFICATION_ADMIN(
        label = BiText("مدير التحقق والتوثيق", "Verification Admin"),
        description = BiText(
            "فحص الأدلة والمصادر المستقلة، اعتماد الإنجازات والألقاب، وتحديث مستويات التميز لكل مجال على حدة.",
            "Audits evidence and independent sources, endorses achievements/titles, and updates independent per-domain excellence tiers."
        ),
        canManageRoles = false,
        canManageSystem = false,
        canManageRankings = false,
        canManageEntities = false,
        canManageVerifications = true,
        canModerateContent = false,
        canSupportUsers = false,
        canViewAnalytics = true,
        canManageBackups = false
    ),
    CONTENT_MODERATOR(
        label = BiText("مشرف المحتوى", "Content Moderator"),
        description = BiText(
            "مراجعة بلاغات المنشورات والفيديوهات والقصص وإزالة المحتوى المخالف وفق السياسات دون الوصول للمحادثات الخاصة.",
            "Reviews reported posts, videos, and stories and removes violating public content without accessing private chats."
        ),
        canManageRoles = false,
        canManageSystem = false,
        canManageRankings = false,
        canManageEntities = false,
        canManageVerifications = false,
        canModerateContent = true,
        canSupportUsers = false,
        canViewAnalytics = true,
        canManageBackups = false
    ),
    USER_SUPPORT(
        label = BiText("دعم المستخدمين", "User Support"),
        description = BiText(
            "مساعدة المستخدمين، معالجة حالات تعليق الحسابات، وإرسال إشعارات الدعم الرسمية.",
            "Assists users, manages account suspension reviews, and delivers official support notifications."
        ),
        canManageRoles = false,
        canManageSystem = false,
        canManageRankings = false,
        canManageEntities = false,
        canManageVerifications = false,
        canModerateContent = false,
        canSupportUsers = true,
        canViewAnalytics = true,
        canManageBackups = false
    ),
    ANALYST(
        label = BiText("محلل البيانات", "Analyst"),
        description = BiText(
            "قراءة الإحصاءات، حالة المحركات المركزية، وسجلات التدقيق بصلاحية قراءة فقط.",
            "Read-only access to platform analytics, core engine telemetry, published rankings, and audit trails."
        ),
        canManageRoles = false,
        canManageSystem = false,
        canManageRankings = false,
        canManageEntities = false,
        canManageVerifications = false,
        canModerateContent = false,
        canSupportUsers = false,
        canViewAnalytics = true,
        canManageBackups = false
    )
}

enum class PublishedRankingStatus(val label: BiText) {
    DRAFT(BiText("مسودة", "Draft")),
    PENDING_REVIEW(BiText("قيد المراجعة", "Pending Review")),
    PUBLISHED(BiText("منشور ومعتمد", "Published")),
    ARCHIVED(BiText("مؤرشف تاريخياً", "Archived"))
}

data class PublishedRankingEntry(
    val rank: Int,
    val entityId: String,
    val entityName: String,
    val score: Double,
    val verified: Boolean = true,
    val evidenceSummary: String = "",
    val countryOrOrigin: String = ""
)

data class PublishedRankingRecord(
    val rankingId: String,
    val title: BiText,
    val description: BiText,
    val domainId: String,
    val entityType: String,
    val spatialScope: String,
    val spatialRegion: String,
    val temporalScope: String,
    val temporalPeriod: String,
    val capacityLimit: Int = 100,
    val status: PublishedRankingStatus = PublishedRankingStatus.PUBLISHED,
    val entries: List<PublishedRankingEntry> = emptyList(),
    val createdBy: String = "",
    val approvedBy: String = "",
    val publishedAtMs: Long = 0L
)

data class GlobalManagedEntity(
    val entityId: String,
    val entityType: String,
    val domainId: String,
    val name: BiText,
    val countryOrOrigin: BiText,
    val summary: BiText,
    val verified: Boolean = true,
    val active: Boolean = true,
    val linkedUserId: String = "",
    val proofAuthority: String = ""
)

data class AdminAuditLogEntry(
    val logId: String,
    val actorId: String,
    val actorEmail: String,
    val actorRole: AdminStaffRole,
    val actionType: String,
    val targetCollection: String,
    val targetId: String,
    val summary: BiText,
    val severity: String = "INFO",
    val createdAtMs: Long = System.currentTimeMillis()
)

enum class CoreServiceStatus(val label: BiText) {
    OPERATIONAL(BiText("يعمل بكفاءة", "Operational")),
    DEGRADED(BiText("أداء منخفض", "Degraded")),
    MAINTENANCE(BiText("صيانة مجدولة", "Maintenance"))
}

data class CoreEngineServiceHealth(
    val serviceId: String,
    val serviceName: BiText,
    val status: CoreServiceStatus,
    val latencyMs: Int,
    val uptimePercent: Double,
    val activeJobsCount: Int,
    val independentOfAdminPanel: Boolean = true
)
