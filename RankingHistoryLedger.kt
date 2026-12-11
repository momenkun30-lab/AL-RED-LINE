package com.example.engine

import com.example.model.BiText

/**
 * Canonical combinatorial identifier enabling millions of distinct Category x Space x Time rankings
 * without separate code structures per category.
 */
data class RankingKey(
    val categoryId: String,
    val classificationId: String?,
    val spatialScopeId: String,
    val temporalScopeKey: String
) {
    val canonicalId: String
        get() = listOf(
            categoryId,
            classificationId ?: "all",
            spatialScopeId,
            temporalScopeKey
        ).joinToString("|")
}

enum class RankMovementType(val label: BiText) {
    ROSE(BiText("صعد", "Rose")),
    FELL(BiText("تراجع", "Fell")),
    UNCHANGED(BiText("ثابت", "Unchanged")),
    NEW_ENTRY(BiText("دخول جديد", "New Entry"))
}

data class RankingSnapshotEntry(
    val rank: Int,
    val entityId: String,
    val displayName: BiText,
    val compositeScore: Double
)

data class RankChangeRecord(
    val entityId: String,
    val displayName: BiText,
    val previousRank: Int?,
    val newRank: Int,
    /** Positive means moved UP (e.g. from #3 to #1 => +2), negative means dropped. */
    val delta: Int,
    val movementType: RankMovementType,
    val compositeScore: Double
)

data class RankingRevision(
    val revisionNumber: Int,
    val rankingKey: RankingKey,
    val timestampIso: String,
    val reason: BiText,
    val championEntityId: String?,
    val championName: BiText?,
    val previousChampionEntityId: String?,
    val previousChampionName: BiText?,
    val entries: List<RankingSnapshotEntry>,
    val movements: List<RankChangeRecord>
) {
    val risers: List<RankChangeRecord>
        get() = movements.filter { it.movementType == RankMovementType.ROSE }

    val fallers: List<RankChangeRecord>
        get() = movements.filter { it.movementType == RankMovementType.FELL }
}

/**
 * Strictly append-only Immutable Ranking History Ledger.
 * Historical revisions are NEVER deleted or overwritten when rankings update.
 * Tracks who was #1 previously, who climbed, who fell, when the shift occurred, and why.
 */
class RankingHistoryLedger {
    private val revisionsByKey: MutableMap<String, MutableList<RankingRevision>> = linkedMapOf()

    fun recordRevision(
        key: RankingKey,
        entries: List<RankingSnapshotEntry>,
        timestampIso: String,
        reason: BiText
    ): RankingRevision {
        val list = revisionsByKey.getOrPut(key.canonicalId) { mutableListOf() }
        val previous = list.lastOrNull()
        val prevRankByEntity = previous?.entries?.associate { it.entityId to it.rank }.orEmpty()

        val movements = entries.map { current ->
            val oldRank = prevRankByEntity[current.entityId]
            val delta = if (oldRank != null) oldRank - current.rank else 0
            val movement = when {
                oldRank == null -> RankMovementType.NEW_ENTRY
                delta > 0 -> RankMovementType.ROSE
                delta < 0 -> RankMovementType.FELL
                else -> RankMovementType.UNCHANGED
            }
            RankChangeRecord(
                entityId = current.entityId,
                displayName = current.displayName,
                previousRank = oldRank,
                newRank = current.rank,
                delta = delta,
                movementType = movement,
                compositeScore = current.compositeScore
            )
        }

        val currentChamp = entries.firstOrNull()
        val revision = RankingRevision(
            revisionNumber = list.size + 1,
            rankingKey = key,
            timestampIso = timestampIso,
            reason = reason,
            championEntityId = currentChamp?.entityId,
            championName = currentChamp?.displayName,
            previousChampionEntityId = previous?.championEntityId,
            previousChampionName = previous?.championName,
            entries = entries.toList(),
            movements = movements
        )
        list.add(revision)
        return revision
    }

    /**
     * Returns an immutable copy of all historical revisions (oldest -> newest).
     */
    fun getHistory(key: RankingKey): List<RankingRevision> {
        return revisionsByKey[key.canonicalId]?.toList().orEmpty()
    }

    fun getLatestRevision(key: RankingKey): RankingRevision? {
        return revisionsByKey[key.canonicalId]?.lastOrNull()
    }

    /**
     * Answers "Who was #1 before the current champion?" across historical revisions.
     */
    fun getPreviousChampion(key: RankingKey): Pair<String, BiText>? {
        val revisions = revisionsByKey[key.canonicalId] ?: return null
        if (revisions.size < 2) return null
        val currentChampId = revisions.last().championEntityId
        val priorDiff = revisions.dropLast(1).lastOrNull {
            it.championEntityId != null && it.championEntityId != currentChampId
        } ?: revisions[revisions.lastIndex - 1]
        val id = priorDiff.championEntityId ?: return null
        val name = priorDiff.championName ?: return null
        return id to name
    }

    fun totalTrackedRankings(): Int = revisionsByKey.size
}
