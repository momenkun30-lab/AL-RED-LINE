package com.example.engine

import com.example.model.BiText
import kotlin.math.abs

enum class ManipulationViolationType(val label: BiText) {
    FAKE_RATING_BURST(BiText("تقييمات مزيفة / تصويت مريب", "Fake Rating Burst")),
    FAKE_ACCOUNT(BiText("حساب وهمي غير موثق", "Fake / Bot Account")),
    RANK_MANIPULATION(BiText("محاولة تلاعب بالترتيب", "Score / Rank Manipulation")),
    DUPLICATE_ENTITY(BiText("تكرار كيان مسجل مسبقاً", "Duplicate Entity Submission")),
    UNVERIFIED_ACHIEVEMENT(BiText("إنجاز غير حقيقي أو بلا إثبات", "Unverified / Fabricated Claim"))
}

enum class QuarantineStatus(val label: BiText) {
    QUARANTINED(BiText("محجور مؤقتاً — مستبعد من الترتيب", "Quarantined — Excluded")),
    CLEARED(BiText("تم التحقق — مُعاد للترتيب", "Cleared — Restored")),
    CONFIRMED_BLOCKED(BiText("محظور نهائياً بقرار الإدارة", "Confirmed Blocked"))
}

data class IntegrityTelemetry(
    val entityId: String,
    val submittedByAccountId: String = "verified_registrar",
    val accountAgeDays: Int = 365,
    val accountVerified: Boolean = true,
    val recentRatingVelocityPerMin: Int = 4,
    val ratingSpikeRatio: Double = 1.0,
    val verifiedProofHash: String = "SHA256-VERIFIED",
    val normalizedIdentityKey: String? = null,
    val previousRecordedScore: Double? = null,
    val reportedScore: Double? = null,
    val claimedAchievementVerified: Boolean = true
)

data class IntegrityViolation(
    val type: ManipulationViolationType,
    val riskContribution: Int,
    val detail: BiText
)

data class QuarantinedRecord(
    val entityId: String,
    val entityName: BiText,
    val categoryId: String,
    val violations: List<IntegrityViolation>,
    val riskScore: Int,
    val detectedAtIso: String,
    val status: QuarantineStatus
)

data class IntegrityAuditOutcome(
    val cleanEntries: List<ClassifiedEntityEntry>,
    val quarantinedRecords: List<QuarantinedRecord>
)

/**
 * Deterministic 5-layer Anti-Manipulation & Integrity Guard.
 * Detects fake ratings, fake accounts, score tampering, duplicate entity fingerprints,
 * and unverified/fabricated achievements. Flagged entities are temporarily quarantined
 * and excluded from live rankings while routing actionable alerts to Admin Control Center.
 */
class AntiManipulationGuard(
    private val maxRatingsPerMinute: Int = 60,
    private val maxSpikeRatio: Double = 3.5,
    private val minAccountAgeDays: Int = 7,
    private val maxUnexplainedScoreJump: Double = 25.0
) {
    private val adminOverrides: MutableMap<String, QuarantineStatus> = linkedMapOf()

    fun clearFromQuarantine(entityId: String) {
        adminOverrides[entityId] = QuarantineStatus.CLEARED
    }

    fun confirmBlock(entityId: String) {
        adminOverrides[entityId] = QuarantineStatus.CONFIRMED_BLOCKED
    }

    fun resetOverride(entityId: String) {
        adminOverrides.remove(entityId)
    }

    fun getOverrideStatus(entityId: String): QuarantineStatus? = adminOverrides[entityId]

    fun audit(
        entries: List<ClassifiedEntityEntry>,
        telemetryByEntityId: Map<String, IntegrityTelemetry>,
        timestampIso: String = "2026-11-25T12:00:00Z"
    ): IntegrityAuditOutcome {
        val clean = mutableListOf<ClassifiedEntityEntry>()
        val quarantined = mutableListOf<QuarantinedRecord>()
        val seenFingerprints = hashMapOf<String, String>()

        entries.forEach { entry ->
            val telemetry = telemetryByEntityId[entry.entityId]
            val violations = mutableListOf<IntegrityViolation>()

            if (telemetry != null) {
                // 1. Fake Rating Burst Detector
                if (telemetry.recentRatingVelocityPerMin > maxRatingsPerMinute ||
                    telemetry.ratingSpikeRatio > maxSpikeRatio
                ) {
                    violations.add(
                        IntegrityViolation(
                            type = ManipulationViolationType.FAKE_RATING_BURST,
                            riskContribution = 45,
                            detail = BiText(
                                "رصد تدفق تقييمات غير طبيعي (${telemetry.recentRatingVelocityPerMin}/دقيقة، معامل تضخم ${telemetry.ratingSpikeRatio}x).",
                                "Abnormal rating burst detected (${telemetry.recentRatingVelocityPerMin}/min, spike ${telemetry.ratingSpikeRatio}x)."
                            )
                        )
                    )
                }

                // 2. Fake / Bot Account Detector
                if (!telemetry.accountVerified && telemetry.accountAgeDays < minAccountAgeDays) {
                    violations.add(
                        IntegrityViolation(
                            type = ManipulationViolationType.FAKE_ACCOUNT,
                            riskContribution = 40,
                            detail = BiText(
                                "إرسال من حساب جديد غير موثق (عمر الحساب ${telemetry.accountAgeDays} يوم).",
                                "Submitted by unverified new account (age ${telemetry.accountAgeDays} days)."
                            )
                        )
                    )
                }

                // 3. Score / Rank Manipulation Detector
                val prevScore = telemetry.previousRecordedScore
                val repScore = telemetry.reportedScore ?: entry.score
                if (prevScore != null && abs(repScore - prevScore) > maxUnexplainedScoreJump && !telemetry.claimedAchievementVerified) {
                    violations.add(
                        IntegrityViolation(
                            type = ManipulationViolationType.RANK_MANIPULATION,
                            riskContribution = 50,
                            detail = BiText(
                                "قفزة نقاط غير مبررة (+${(repScore - prevScore).toInt()} نقطة) دون إثبات معتمد.",
                                "Unexplained score jump (+${(repScore - prevScore).toInt()} pts) without verified proof."
                            )
                        )
                    )
                }

                // 4. Unverified / Fabricated Achievement Detector
                if (!telemetry.claimedAchievementVerified || telemetry.verifiedProofHash.isBlank()) {
                    violations.add(
                        IntegrityViolation(
                            type = ManipulationViolationType.UNVERIFIED_ACHIEVEMENT,
                            riskContribution = 40,
                            detail = BiText(
                                "الإنجاز المقدم يفتقر لوثيقة إثبات موثقة أو يحمل بصمة غير صالحة.",
                                "Submitted achievement lacks a verified proof document or valid hash."
                            )
                        )
                    )
                }
            }

            // 5. Duplicate Entity Fingerprint Detector (Name + GeoNode + Category)
            val fingerprint = telemetry?.normalizedIdentityKey?.lowercase()?.trim()
                ?: buildFingerprint(entry)
            val firstOwnerId = seenFingerprints[fingerprint]
            if (firstOwnerId != null && firstOwnerId != entry.entityId) {
                violations.add(
                    IntegrityViolation(
                        type = ManipulationViolationType.DUPLICATE_ENTITY,
                        riskContribution = 55,
                        detail = BiText(
                            "تطابق بصمة الكيان مع كيان مسجل مسبقاً ($firstOwnerId) داخل نفس النطاق.",
                            "Entity fingerprint duplicates already registered entry ($firstOwnerId) in the same scope."
                        )
                    )
                )
            } else {
                seenFingerprints[fingerprint] = entry.entityId
            }

            val overrideStatus = adminOverrides[entry.entityId]
            when {
                overrideStatus == QuarantineStatus.CLEARED -> {
                    clean.add(entry)
                    if (violations.isNotEmpty()) {
                        quarantined.add(
                            QuarantinedRecord(
                                entityId = entry.entityId,
                                entityName = entry.displayName,
                                categoryId = entry.categoryId,
                                violations = violations,
                                riskScore = violations.sumOf { it.riskContribution }.coerceAtMost(100),
                                detectedAtIso = timestampIso,
                                status = QuarantineStatus.CLEARED
                            )
                        )
                    }
                }
                overrideStatus == QuarantineStatus.CONFIRMED_BLOCKED -> {
                    val effectiveViolations = violations.ifEmpty {
                        listOf(
                            IntegrityViolation(
                                ManipulationViolationType.RANK_MANIPULATION,
                                100,
                                BiText("محظور إدارياً للحفاظ على نزاهة السجل.", "Administratively blocked to protect ledger integrity.")
                            )
                        )
                    }
                    quarantined.add(
                        QuarantinedRecord(
                            entityId = entry.entityId,
                            entityName = entry.displayName,
                            categoryId = entry.categoryId,
                            violations = effectiveViolations,
                            riskScore = effectiveViolations.sumOf { it.riskContribution }.coerceAtMost(100),
                            detectedAtIso = timestampIso,
                            status = QuarantineStatus.CONFIRMED_BLOCKED
                        )
                    )
                }
                violations.isNotEmpty() -> {
                    quarantined.add(
                        QuarantinedRecord(
                            entityId = entry.entityId,
                            entityName = entry.displayName,
                            categoryId = entry.categoryId,
                            violations = violations,
                            riskScore = violations.sumOf { it.riskContribution }.coerceAtMost(100),
                            detectedAtIso = timestampIso,
                            status = QuarantineStatus.QUARANTINED
                        )
                    )
                }
                else -> clean.add(entry)
            }
        }

        return IntegrityAuditOutcome(
            cleanEntries = clean,
            quarantinedRecords = quarantined
        )
    }

    private fun buildFingerprint(entry: ClassifiedEntityEntry): String {
        val cleanEn = entry.displayName.en.lowercase().replace(Regex("[^a-z0-9]"), "")
        val cleanAr = entry.displayName.ar.replace(Regex("\\s+"), "")
        return "${entry.categoryId}|${entry.geoNodeId}|$cleanEn|$cleanAr"
    }
}
