package com.example.engine

import com.example.model.AchievementSpatialBucket
import com.example.model.AchievementTemporalBucket
import com.example.model.BiText

/**
 * Strict 5-tier verification model mandated by Phase 5 of AL RED LINE.
 *
 * No achievement or historical record may be displayed as "Verified" unless
 * its verification tier is at least [VERIFIED] (level >= 4) AND it carries
 * non-empty evidence documents and verification sources.
 */
enum class RecognitionVerificationTier(
    val level: Int,
    val label: BiText,
    val shortBadge: BiText
) {
    UNVERIFIED(
        level = 1,
        label = BiText("غير موثق", "Unverified"),
        shortBadge = BiText("غير موثق · L1", "UNVERIFIED · L1")
    ),
    UNDER_REVIEW(
        level = 2,
        label = BiText("قيد المراجعة", "Under Review"),
        shortBadge = BiText("قيد المراجعة · L2", "UNDER REVIEW · L2")
    ),
    PARTIALLY_VERIFIED(
        level = 3,
        label = BiText("موثق جزئياً", "Partially Verified"),
        shortBadge = BiText("موثق جزئياً · L3", "PARTIAL · L3")
    ),
    VERIFIED(
        level = 4,
        label = BiText("موثق", "Verified"),
        shortBadge = BiText("موثق · L4", "VERIFIED · L4")
    ),
    INDEPENDENTLY_CERTIFIED(
        level = 5,
        label = BiText("موثق من جهات مستقلة معتمدة", "Independently Certified"),
        shortBadge = BiText("اعتماد مستقل · L5", "CERTIFIED · L5")
    );

    /** True only when the record has passed formal verification (Tier 4 or Tier 5). */
    val isPubliclyVerified: Boolean
        get() = level >= 4

    companion object {
        fun fromRaw(raw: String): RecognitionVerificationTier =
            entries.firstOrNull { it.name == raw } ?: UNVERIFIED
    }
}

/**
 * 5 lifecycle states for historical records in AL RED LINE so history is never erased.
 */
enum class HistoricalRecordLifecycle(val label: BiText) {
    STILL_STANDING(BiText("لا يزال قائماً", "Still Standing")),
    BROKEN(BiText("تم تحطيمه", "Broken")),
    EXPIRED(BiText("انتهت صلاحيته", "Expired")),
    NO_LONGER_ACHIEVABLE(BiText("لم يعد من الممكن تحقيقه", "No Longer Achievable")),
    BEST_IN_ERA(BiText("الأفضل خلال فترة محددة", "Best in Specific Era"));

    companion object {
        fun fromRaw(raw: String): HistoricalRecordLifecycle =
            entries.firstOrNull { it.name == raw } ?: STILL_STANDING
    }
}

/**
 * Standalone Achievement Record carrying all 10 mandatory Phase 5 fields:
 * 1. Name ([title])
 * 2. Description ([description])
 * 3. Achieving entity ([entityId], [entityName])
 * 4. Date achieved ([achievedDate])
 * 5. Location achieved ([location], [spatialBucket])
 * 6. Domain ([domainId], [domainLabel])
 * 7. Associated temporal period ([temporalPeriod], [temporalBucket])
 * 8. Evidence & documents ([evidenceDocuments])
 * 9. Verification sources ([verificationSources])
 * 10. Verification status ([verificationTier])
 */
data class RecognizedAchievement(
    val id: String,
    val title: BiText,
    val description: BiText,
    val entityId: String,
    val entityName: BiText,
    val achievedDate: String,
    val location: BiText,
    val spatialBucket: AchievementSpatialBucket,
    val domainId: String,
    val domainLabel: BiText,
    val temporalPeriod: BiText,
    val temporalBucket: AchievementTemporalBucket,
    val evidenceDocuments: List<String>,
    val verificationSources: List<String>,
    val verificationTier: RecognitionVerificationTier,
    val auditNote: BiText = BiText("", "")
) {
    /**
     * Public display guard: NEVER returns true before passing verification (L4/L5)
     * with both evidence documents and verification sources present.
     */
    val isDisplayedAsVerified: Boolean
        get() = verificationTier.isPubliclyVerified &&
            evidenceDocuments.any { it.isNotBlank() } &&
            verificationSources.any { it.isNotBlank() }
}

/**
 * Historical Record with full provenance, measurable value, 5-tier verification,
 * and 5-state historical lifecycle tracking.
 */
data class HistoricalRecordEntry(
    val id: String,
    val title: BiText,
    val metricValue: BiText,
    val description: BiText,
    val entityId: String,
    val entityName: BiText,
    val achievedDate: String,
    val location: BiText,
    val spatialBucket: AchievementSpatialBucket,
    val domainId: String,
    val domainLabel: BiText,
    val temporalPeriod: BiText,
    val temporalBucket: AchievementTemporalBucket,
    val evidenceDocuments: List<String>,
    val verificationSources: List<String>,
    val verificationTier: RecognitionVerificationTier,
    val recordStatus: HistoricalRecordLifecycle,
    val brokenByRecordId: String? = null,
    val statusNote: BiText = BiText("", "")
) {
    val isDisplayedAsVerified: Boolean
        get() = verificationTier.isPubliclyVerified &&
            evidenceDocuments.any { it.isNotBlank() } &&
            verificationSources.any { it.isNotBlank() }
}

/**
 * Evidence-backed Title strictly bound to classification, spatial scope,
 * temporal period, verified documents, and verification sources.
 * Cosmetic or unverified titles are rejected by both the engine and Firestore rules.
 */
data class EvidenceBackedTitle(
    val id: String,
    val title: BiText,
    val entityId: String,
    val entityName: BiText,
    val classificationId: String,
    val classificationLabel: BiText,
    val spatialScope: BiText,
    val spatialBucket: AchievementSpatialBucket,
    val temporalPeriod: BiText,
    val temporalBucket: AchievementTemporalBucket,
    val evidenceDocuments: List<String>,
    val verificationSources: List<String>,
    val linkedAchievementId: String? = null,
    val verificationTier: RecognitionVerificationTier,
    val awardedDate: String,
    val active: Boolean = true
) {
    val isLegitimateTitle: Boolean
        get() = classificationId.isNotBlank() &&
            spatialScope.ar.isNotBlank() &&
            temporalPeriod.ar.isNotBlank() &&
            evidenceDocuments.any { it.isNotBlank() } &&
            verificationSources.any { it.isNotBlank() } &&
            verificationTier.isPubliclyVerified
}

sealed class VerificationTransitionResult<out T> {
    data class Approved<T>(val updated: T) : VerificationTransitionResult<T>()
    data class Rejected(val reason: BiText) : VerificationTransitionResult<Nothing>()
}

sealed class TitleGrantResult {
    data class Granted(val title: EvidenceBackedTitle) : TitleGrantResult()
    data class Rejected(val reason: BiText) : TitleGrantResult()
}

/**
 * Standalone Phase 5 Recognition Engine managing:
 * - 10-field achievements with strict 5-tier verification enforcement
 * - 5-state historical records preserving broken/expired/unachievable/era history
 * - Evidence-backed titles bound to classification, space, time, and audited proofs
 */
class AchievementsRecognitionEngine {

    private val achievementsById = LinkedHashMap<String, RecognizedAchievement>()
    private val recordsById = LinkedHashMap<String, HistoricalRecordEntry>()
    private val titlesById = LinkedHashMap<String, EvidenceBackedTitle>()

    fun allAchievements(): List<RecognizedAchievement> = achievementsById.values.toList()

    fun allHistoricalRecords(): List<HistoricalRecordEntry> = recordsById.values.toList()

    fun allVerifiedTitles(): List<EvidenceBackedTitle> =
        titlesById.values.filter { it.isLegitimateTitle }

    fun getAchievement(id: String): RecognizedAchievement? = achievementsById[id]

    fun getHistoricalRecord(id: String): HistoricalRecordEntry? = recordsById[id]

    fun getVerifiedTitle(id: String): EvidenceBackedTitle? = titlesById[id]

    /**
     * Registers an achievement. Public user submissions are strictly capped below [VERIFIED]
     * until they pass verification through [transitionAchievementVerification].
     * Audited imports (seed / verified cloud sync) retain their tier only when evidence & sources exist.
     */
    fun registerAchievement(
        achievement: RecognizedAchievement,
        preAuditedImport: Boolean = false
    ): RecognizedAchievement {
        val cleanDocs = achievement.evidenceDocuments.map { it.trim() }.filter { it.isNotBlank() }
        val cleanSources = achievement.verificationSources.map { it.trim() }.filter { it.isNotBlank() }

        val enforcedTier = when {
            !preAuditedImport && achievement.verificationTier.isPubliclyVerified -> {
                if (cleanDocs.isNotEmpty() || cleanSources.isNotEmpty()) {
                    RecognitionVerificationTier.UNDER_REVIEW
                } else {
                    RecognitionVerificationTier.UNVERIFIED
                }
            }
            achievement.verificationTier.isPubliclyVerified && (cleanDocs.isEmpty() || cleanSources.isEmpty()) -> {
                RecognitionVerificationTier.UNDER_REVIEW
            }
            else -> achievement.verificationTier
        }

        val sanitized = achievement.copy(
            evidenceDocuments = cleanDocs,
            verificationSources = cleanSources,
            verificationTier = enforcedTier
        )
        achievementsById[sanitized.id] = sanitized
        return sanitized
    }

    /**
     * Admin / Audit Gate transition across the 5 verification tiers.
     * Blocks promotion to VERIFIED (L4) or INDEPENDENTLY_CERTIFIED (L5) unless
     * evidence documents AND verification sources are present.
     */
    fun transitionAchievementVerification(
        achievementId: String,
        targetTier: RecognitionVerificationTier,
        auditNote: BiText? = null,
        additionalEvidence: List<String> = emptyList(),
        additionalSources: List<String> = emptyList()
    ): VerificationTransitionResult<RecognizedAchievement> {
        val existing = achievementsById[achievementId]
            ?: return VerificationTransitionResult.Rejected(
                BiText("لم يتم العثور على الإنجاز المطلوب.", "Achievement record not found.")
            )

        val mergedDocs = (existing.evidenceDocuments + additionalEvidence)
            .map { it.trim() }
            .filter { it.isNotBlank() }
            .distinct()
        val mergedSources = (existing.verificationSources + additionalSources)
            .map { it.trim() }
            .filter { it.isNotBlank() }
            .distinct()

        if (targetTier.isPubliclyVerified) {
            if (mergedDocs.isEmpty()) {
                return VerificationTransitionResult.Rejected(
                    BiText(
                        "لا يمكن ترقية الإنجاز إلى مستوى موثق قبل إرفاق الأدلة والمستندات.",
                        "Cannot promote achievement to Verified without attached evidence documents."
                    )
                )
            }
            if (mergedSources.isEmpty()) {
                return VerificationTransitionResult.Rejected(
                    BiText(
                        "لا يمكن ترقية الإنجاز إلى مستوى موثق دون وجود مصدر تحقق معتمد.",
                        "Cannot promote achievement to Verified without at least one verification source."
                    )
                )
            }
        }

        val updated = existing.copy(
            evidenceDocuments = mergedDocs,
            verificationSources = mergedSources,
            verificationTier = targetTier,
            auditNote = auditNote ?: defaultAuditNoteFor(targetTier)
        )
        achievementsById[achievementId] = updated
        return VerificationTransitionResult.Approved(updated)
    }

    fun registerHistoricalRecord(
        record: HistoricalRecordEntry,
        preAuditedImport: Boolean = false
    ): HistoricalRecordEntry {
        val cleanDocs = record.evidenceDocuments.map { it.trim() }.filter { it.isNotBlank() }
        val cleanSources = record.verificationSources.map { it.trim() }.filter { it.isNotBlank() }

        val enforcedTier = when {
            !preAuditedImport && record.verificationTier.isPubliclyVerified -> {
                if (cleanDocs.isNotEmpty() || cleanSources.isNotEmpty()) {
                    RecognitionVerificationTier.UNDER_REVIEW
                } else {
                    RecognitionVerificationTier.UNVERIFIED
                }
            }
            record.verificationTier.isPubliclyVerified && (cleanDocs.isEmpty() || cleanSources.isEmpty()) -> {
                RecognitionVerificationTier.UNDER_REVIEW
            }
            else -> record.verificationTier
        }

        val sanitized = record.copy(
            evidenceDocuments = cleanDocs,
            verificationSources = cleanSources,
            verificationTier = enforcedTier
        )
        recordsById[sanitized.id] = sanitized
        return sanitized
    }

    fun transitionRecordVerification(
        recordId: String,
        targetTier: RecognitionVerificationTier,
        additionalEvidence: List<String> = emptyList(),
        additionalSources: List<String> = emptyList()
    ): VerificationTransitionResult<HistoricalRecordEntry> {
        val existing = recordsById[recordId]
            ?: return VerificationTransitionResult.Rejected(
                BiText("لم يتم العثور على الرقم القياسي.", "Historical record not found.")
            )
        val mergedDocs = (existing.evidenceDocuments + additionalEvidence)
            .map { it.trim() }
            .filter { it.isNotBlank() }
            .distinct()
        val mergedSources = (existing.verificationSources + additionalSources)
            .map { it.trim() }
            .filter { it.isNotBlank() }
            .distinct()

        if (targetTier.isPubliclyVerified && (mergedDocs.isEmpty() || mergedSources.isEmpty())) {
            return VerificationTransitionResult.Rejected(
                BiText(
                    "يتطلب توثيق الرقم القياسي وجود مستندات إثبات ومصدر تحقق معتمد.",
                    "Verifying a historical record requires both evidence documents and a verification source."
                )
            )
        }

        val updated = existing.copy(
            evidenceDocuments = mergedDocs,
            verificationSources = mergedSources,
            verificationTier = targetTier
        )
        recordsById[recordId] = updated
        return VerificationTransitionResult.Approved(updated)
    }

    fun transitionRecordStatus(
        recordId: String,
        newStatus: HistoricalRecordLifecycle,
        brokenByRecordId: String? = null,
        statusNote: BiText? = null
    ): VerificationTransitionResult<HistoricalRecordEntry> {
        val existing = recordsById[recordId]
            ?: return VerificationTransitionResult.Rejected(
                BiText("لم يتم العثور على الرقم القياسي.", "Historical record not found.")
            )

        val resolvedNote = statusNote ?: when (newStatus) {
            HistoricalRecordLifecycle.STILL_STANDING -> BiText("لا يزال قائماً ومعتمداً حتى الآن.", "Currently standing as the verified benchmark.")
            HistoricalRecordLifecycle.BROKEN -> BiText("تم تحطيم هذا الرقم مع حفظه في السجل التاريخي.", "Superseded by a newer record and preserved in history.")
            HistoricalRecordLifecycle.EXPIRED -> BiText("انتهت صلاحية الدورة أو المعيار المرتبط بهذا الرقم.", "Validity window or standard for this record has expired.")
            HistoricalRecordLifecycle.NO_LONGER_ACHIEVABLE -> BiText("لم يعد بالإمكان تحقيقه لتغير اللوائح أو السياق التاريخي.", "No longer achievable due to retired rules or historic context.")
            HistoricalRecordLifecycle.BEST_IN_ERA -> BiText("مُغلق كأفضل رقم قياسي موثق خلال هذه الفترة الزمنية.", "Locked as the highest verified record within its specific era.")
        }

        val updated = existing.copy(
            recordStatus = newStatus,
            brokenByRecordId = if (newStatus == HistoricalRecordLifecycle.BROKEN) {
                brokenByRecordId ?: existing.brokenByRecordId
            } else {
                null
            },
            statusNote = resolvedNote
        )
        recordsById[recordId] = updated
        return VerificationTransitionResult.Approved(updated)
    }

    /**
     * Grants an evidence-backed title ONLY when linked to a valid classification,
     * spatial scope, temporal period, non-empty evidence & sources, and verified tier (L4/L5).
     */
    fun grantEvidenceBackedTitle(title: EvidenceBackedTitle): TitleGrantResult {
        val cleanDocs = title.evidenceDocuments.map { it.trim() }.filter { it.isNotBlank() }
        val cleanSources = title.verificationSources.map { it.trim() }.filter { it.isNotBlank() }

        if (title.classificationId.isBlank()) {
            return TitleGrantResult.Rejected(
                BiText("يجب ربط اللقب بتصنيف رسمي داخل المنصة.", "A title must be bound to an official classification.")
            )
        }
        if (title.spatialScope.ar.isBlank() || title.spatialScope.en.isBlank()) {
            return TitleGrantResult.Rejected(
                BiText("يجب تحديد النطاق المكاني للقب.", "A title must specify its spatial scope.")
            )
        }
        if (title.temporalPeriod.ar.isBlank() || title.temporalPeriod.en.isBlank()) {
            return TitleGrantResult.Rejected(
                BiText("يجب تحديد الفترة الزمنية للقب.", "A title must specify its temporal period.")
            )
        }
        if (cleanDocs.isEmpty() || cleanSources.isEmpty()) {
            return TitleGrantResult.Rejected(
                BiText(
                    "لا تُمنح ألقاب شكلية؛ يجب إرفاق الأدلة ومصادر التحقق المعتمدة.",
                    "Cosmetic titles are rejected: evidence documents and verification sources are mandatory."
                )
            )
        }
        if (!title.verificationTier.isPubliclyVerified) {
            return TitleGrantResult.Rejected(
                BiText(
                    "لا يمكن اعتماد اللقب قبل اجتياز التحقق (مستوى موثق فأعلى).",
                    "Cannot grant title before passing verification (Tier 4 Verified or Tier 5 Certified)."
                )
            )
        }

        val sanitized = title.copy(
            evidenceDocuments = cleanDocs,
            verificationSources = cleanSources
        )
        titlesById[sanitized.id] = sanitized
        return TitleGrantResult.Granted(sanitized)
    }

    fun filterAchievements(
        spatial: AchievementSpatialBucket = AchievementSpatialBucket.ALL,
        temporal: AchievementTemporalBucket = AchievementTemporalBucket.ALL,
        tierFilter: RecognitionVerificationTier? = null
    ): List<RecognizedAchievement> = allAchievements().filter { item ->
        (spatial == AchievementSpatialBucket.ALL || item.spatialBucket == spatial) &&
            (temporal == AchievementTemporalBucket.ALL || item.temporalBucket == temporal) &&
            (tierFilter == null || item.verificationTier == tierFilter)
    }

    fun filterHistoricalRecords(
        spatial: AchievementSpatialBucket = AchievementSpatialBucket.ALL,
        temporal: AchievementTemporalBucket = AchievementTemporalBucket.ALL,
        statusFilter: HistoricalRecordLifecycle? = null
    ): List<HistoricalRecordEntry> = allHistoricalRecords().filter { item ->
        (spatial == AchievementSpatialBucket.ALL || item.spatialBucket == spatial) &&
            (temporal == AchievementTemporalBucket.ALL || item.temporalBucket == temporal) &&
            (statusFilter == null || item.recordStatus == statusFilter)
    }

    fun filterVerifiedTitles(
        spatial: AchievementSpatialBucket = AchievementSpatialBucket.ALL,
        temporal: AchievementTemporalBucket = AchievementTemporalBucket.ALL
    ): List<EvidenceBackedTitle> = allVerifiedTitles().filter { item ->
        (spatial == AchievementSpatialBucket.ALL || item.spatialBucket == spatial) &&
            (temporal == AchievementTemporalBucket.ALL || item.temporalBucket == temporal)
    }

    fun hydrateFromCloud(
        achievements: List<RecognizedAchievement>,
        records: List<HistoricalRecordEntry>,
        titles: List<EvidenceBackedTitle>
    ) {
        if (achievements.isNotEmpty()) {
            achievementsById.clear()
            achievements.forEach { registerAchievement(it, preAuditedImport = true) }
        }
        if (records.isNotEmpty()) {
            recordsById.clear()
            records.forEach { registerHistoricalRecord(it, preAuditedImport = true) }
        }
        if (titles.isNotEmpty()) {
            titlesById.clear()
            titles.forEach { grantEvidenceBackedTitle(it) }
        }
    }

    private fun defaultAuditNoteFor(tier: RecognitionVerificationTier): BiText = when (tier) {
        RecognitionVerificationTier.UNVERIFIED -> BiText("سجل أولي غير موثق بانتظار المراجعة.", "Initial unverified submission awaiting review.")
        RecognitionVerificationTier.UNDER_REVIEW -> BiText("قيد الفحص والتدقيق لدى لجنة التوثيق.", "Currently under active review by audit board.")
        RecognitionVerificationTier.PARTIALLY_VERIFIED -> BiText("تم التحقق الجزئي وبانتظار استكمال مصدر مستقل.", "Partially verified; awaiting secondary independent source.")
        RecognitionVerificationTier.VERIFIED -> BiText("تم اجتياز التحقق وتوثيق الأدلة رسمياً.", "Passed verification and officially documented.")
        RecognitionVerificationTier.INDEPENDENTLY_CERTIFIED -> BiText("معتمد وموثّق من جهات دولية مستقلة.", "Certified by accredited independent institutions.")
    }
}
