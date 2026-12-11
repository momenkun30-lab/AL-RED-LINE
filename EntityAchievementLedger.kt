package com.example.engine

import com.example.model.BiText

/**
 * Trust & verification provenance tier attached to every historical entity achievement.
 */
enum class VerificationLevel(val tierOrder: Int, val label: BiText) {
    OFFICIAL_GOVERNMENT_SEAL(5, BiText("ختم حكومي رسمي", "Official Government Seal")),
    INSTITUTIONAL_AUDIT(4, BiText("تدقيق مؤسسي معتمد", "Institutional Audit")),
    PEER_REVIEWED(3, BiText("تحكيم علمي محكّم", "Peer-Reviewed")),
    PRIMARY_DOCUMENT(2, BiText("وثيقة أصلية موثّقة", "Primary Document")),
    PENDING_REVIEW(1, BiText("قيد المراجعة الأولية", "Pending Review"))
}

/**
 * Single immutable achievement record inside an entity's chronological archive.
 * Carries mandatory Date, Location, Source Authority, and Verification Level provenance.
 */
data class ProvenancedAchievement(
    val id: String,
    val entityId: String,
    val title: BiText,
    val dateIso: String,
    val location: BiText,
    val sourceAuthority: BiText,
    val verificationLevel: VerificationLevel,
    val documentCode: String,
    val isProjected: Boolean = false
)

/**
 * Strictly append-only chronological achievement archive per entity.
 * Historical achievements are NEVER deleted or overwritten when new achievements are added.
 */
class EntityAchievementLedger {
    private val archiveByEntityId: MutableMap<String, MutableList<ProvenancedAchievement>> = linkedMapOf()
    private var seqCounter: Int = 1

    fun appendAchievement(
        entityId: String,
        title: BiText,
        dateIso: String,
        location: BiText,
        sourceAuthority: BiText,
        verificationLevel: VerificationLevel,
        documentCode: String = "",
        isProjected: Boolean = false
    ): ProvenancedAchievement {
        require(entityId.isNotBlank()) { "entityId must not be blank" }
        require(dateIso.isNotBlank()) { "Achievement date must not be blank" }
        val list = archiveByEntityId.getOrPut(entityId) { mutableListOf() }
        val generatedId = "ach_hist_${seqCounter++}"
        val cleanDoc = documentCode.ifBlank { "ARL-DOC-${dateIso.take(4)}-${seqCounter.toString().padStart(4, '0')}" }
        val record = ProvenancedAchievement(
            id = generatedId,
            entityId = entityId,
            title = title,
            dateIso = dateIso.trim(),
            location = location,
            sourceAuthority = sourceAuthority,
            verificationLevel = verificationLevel,
            documentCode = cleanDoc,
            isProjected = isProjected
        )
        list.add(record)
        return record
    }

    /**
     * Returns an immutable copy of every achievement ever recorded for [entityId],
     * ordered newest-first by date while retaining complete historical preservation.
     */
    fun getTimeline(entityId: String): List<ProvenancedAchievement> {
        return archiveByEntityId[entityId]
            ?.sortedByDescending { it.dateIso }
            ?.toList()
            .orEmpty()
    }

    /**
     * Returns achievements strictly in insertion order (oldest appended -> newest appended).
     */
    fun getInsertionHistory(entityId: String): List<ProvenancedAchievement> {
        return archiveByEntityId[entityId]?.toList().orEmpty()
    }

    fun countForEntity(entityId: String): Int = archiveByEntityId[entityId]?.size ?: 0
}
