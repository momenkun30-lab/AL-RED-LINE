package com.example.engine

import com.example.model.BiText

enum class RankingCapacityPreset(val limit: Int, val label: BiText) {
    TOP_100(100, BiText("أفضل 100", "Top 100")),
    TOP_500(500, BiText("أفضل 500", "Top 500")),
    TOP_1000(1000, BiText("أفضل 1000", "Top 1000"))
}

data class GlobalRankingRequest(
    val categoryId: String,
    val classificationId: String? = null,
    val spatialScopeId: String = SpatialEngine.WORLD_ID,
    val temporalScope: TemporalScope = TemporalScope.FullHistory,
    val customRubricId: String? = null,
    val capacityLimit: Int = RankingCapacityPreset.TOP_100.limit,
    val referenceDate: EngineDate = TemporalEngine.DEFAULT_REFERENCE_DATE,
    val includeProjected: Boolean = true,
    val recordHistoryReason: BiText? = null,
    val timestampIso: String = "2026-11-25T12:00:00Z"
)

data class GlobalRankedItem(
    val rank: Int,
    val entry: ClassifiedEntityEntry,
    val temporalStatus: AchievementTemporalStatus,
    val multiScopeStandings: List<ScopeRankStanding>,
    val scoreBreakdown: EvaluationScoreBreakdown,
    val movementType: RankMovementType,
    val previousRank: Int?,
    val rankDelta: Int
)

data class GlobalRankingOutput(
    val rankingKey: RankingKey,
    val capacityLimit: Int,
    val spatialNode: GeoNode,
    val temporalInterval: DateInterval,
    val rubricUsed: EvaluationRubric,
    val first: GlobalRankedItem?,
    val second: GlobalRankedItem?,
    val third: GlobalRankedItem?,
    val remainingStandings: List<GlobalRankedItem>,
    val allRanked: List<GlobalRankedItem>,
    val totalEligibleCount: Int,
    val quarantinedRecords: List<QuarantinedRecord>,
    val achievedCount: Int,
    val projectedCount: Int,
    val latestRevision: RankingRevision?,
    val historyRevisions: List<RankingRevision>,
    val previousChampion: Pair<String, BiText>?
)

/**
 * Unified Global Rankings Engine for AL RED LINE (Phase 3).
 * Dynamically manages millions of combinatorial Category x SpatialScope x TemporalScope rankings
 * from a single extensible architecture:
 *  1. Expandable Top-N Podium & Standings (Top 100 default, expandable to 500, 1000, or custom N)
 *  2. Merit-based Weighted Criteria Evaluation (customizable per category/ranking, fame-resistant)
 *  3. 5-Detector Anti-Manipulation Quarantine Guard (quarantines & alerts Admin)
 *  4. Append-Only Immutable Ranking History Ledger (never deletes prior revisions)
 */
class GlobalRankingsEngine(
    val spatiotemporalEngine: SpatiotemporalClassificationEngine = SpatiotemporalClassificationEngine(),
    val criteriaEngine: CriteriaEvaluationEngine = CriteriaEvaluationEngine(),
    val antiManipulationGuard: AntiManipulationGuard = AntiManipulationGuard(),
    val historyLedger: RankingHistoryLedger = RankingHistoryLedger()
) {
    fun buildRankingKey(request: GlobalRankingRequest): RankingKey {
        val temporalId = when (val s = request.temporalScope) {
            is TemporalScope.Year -> "Y:${s.year}"
            is TemporalScope.FirstHalfDecade -> "D1:${s.decadeStartYear}"
            is TemporalScope.SecondHalfDecade -> "D2:${s.decadeStartYear}"
            is TemporalScope.FullDecade -> "DF:${s.decadeStartYear}"
            is TemporalScope.FirstHalfCentury -> "C1:${s.centuryNumber}"
            is TemporalScope.SecondHalfCentury -> "C2:${s.centuryNumber}"
            is TemporalScope.FullCentury -> "CF:${s.centuryNumber}"
            is TemporalScope.FirstHalfMillennium -> "M1:${s.millenniumNumber}"
            is TemporalScope.SecondHalfMillennium -> "M2:${s.millenniumNumber}"
            is TemporalScope.FullMillennium -> "MF:${s.millenniumNumber}"
            TemporalScope.FullHistory -> "HIST:ALL"
            is TemporalScope.CustomRange -> "RNG:${s.startDate.formatIso()}..${s.endDate.formatIso()}"
        }
        return RankingKey(
            categoryId = request.categoryId,
            classificationId = request.classificationId,
            spatialScopeId = request.spatialScopeId,
            temporalScopeKey = temporalId
        )
    }

    /**
     * Evaluates a global ranking dynamically with full integrity screening, weighted rubric scoring,
     * spatiotemporal filtering, expandable Top-N pagination, and optional immutable history commit.
     */
    fun evaluate(
        request: GlobalRankingRequest,
        entries: List<ClassifiedEntityEntry>,
        metricsByEntityId: Map<String, Map<String, Double>> = emptyMap(),
        telemetryByEntityId: Map<String, IntegrityTelemetry> = emptyMap()
    ): GlobalRankingOutput {
        val key = buildRankingKey(request)
        val safeLimit = request.capacityLimit.coerceAtLeast(1)

        // Step 1: Anti-Manipulation Integrity Audit & Quarantine Exclusion
        val categoryRelevantEntries = entries.filter {
            it.categoryId == request.categoryId &&
                (request.classificationId == null || request.classificationId in it.classificationIds)
        }
        val auditOutcome = antiManipulationGuard.audit(
            entries = categoryRelevantEntries,
            telemetryByEntityId = telemetryByEntityId,
            timestampIso = request.timestampIso
        )

        // Step 2: Weighted Multi-Criteria Merit Scoring (Popularity-Resistant)
        val rubric = request.customRubricId?.let { criteriaEngine.getRubricById(it) }
            ?: criteriaEngine.getRubricForCategory(request.categoryId)
        val breakdownById = hashMapOf<String, EvaluationScoreBreakdown>()
        val scoredEntries = auditOutcome.cleanEntries.map { entry ->
            val metrics = metricsByEntityId[entry.entityId].orEmpty()
            val breakdown = criteriaEngine.evaluate(
                categoryId = request.categoryId,
                rawMetrics = metrics,
                fallbackScore = entry.score,
                customRubricId = request.customRubricId
            )
            breakdownById[entry.entityId] = breakdown
            entry.copy(
                score = breakdown.compositeScore,
                record = entry.record?.copy(score = breakdown.compositeScore)
            )
        }

        // Step 3: Spatiotemporal Classification & Simultaneous Multi-Scope Standings
        val stResult = spatiotemporalEngine.rank(
            query = ClassificationQuery(
                classificationId = request.classificationId,
                categoryId = request.categoryId,
                spatialScopeId = request.spatialScopeId,
                temporalScope = request.temporalScope,
                referenceDate = request.referenceDate,
                includeProjected = request.includeProjected,
                limit = safeLimit
            ),
            entries = scoredEntries
        )

        // Step 4: Append-Only Immutable History Commit (if reason provided) & Movement Diffing
        val snapshotEntries = stResult.rankedEntries.map {
            RankingSnapshotEntry(
                rank = it.rank,
                entityId = it.entry.entityId,
                displayName = it.entry.displayName,
                compositeScore = it.entry.score
            )
        }

        val latestRevision: RankingRevision? = if (request.recordHistoryReason != null) {
            historyLedger.recordRevision(
                key = key,
                entries = snapshotEntries,
                timestampIso = request.timestampIso,
                reason = request.recordHistoryReason
            )
        } else {
            historyLedger.getLatestRevision(key)
        }

        val referenceRevisions = historyLedger.getHistory(key)
        val prevSnapshotForMovement = when {
            request.recordHistoryReason != null && referenceRevisions.size >= 2 ->
                referenceRevisions[referenceRevisions.lastIndex - 1]
            request.recordHistoryReason == null && referenceRevisions.size >= 2 ->
                referenceRevisions[referenceRevisions.lastIndex - 1]
            request.recordHistoryReason == null && referenceRevisions.size == 1 ->
                referenceRevisions.first()
            else -> null
        }
        val prevRankMap = prevSnapshotForMovement?.entries?.associate { it.entityId to it.rank }.orEmpty()

        val rankedItems = stResult.rankedEntries.map { item ->
            val breakdown = breakdownById[item.entry.entityId]
                ?: criteriaEngine.evaluate(request.categoryId, emptyMap(), item.entry.score, request.customRubricId)
            val oldRank = prevRankMap[item.entry.entityId]
            val delta = if (oldRank != null) oldRank - item.rank else 0
            val movement = when {
                prevSnapshotForMovement == null -> RankMovementType.UNCHANGED
                oldRank == null -> RankMovementType.NEW_ENTRY
                delta > 0 -> RankMovementType.ROSE
                delta < 0 -> RankMovementType.FELL
                else -> RankMovementType.UNCHANGED
            }
            GlobalRankedItem(
                rank = item.rank,
                entry = item.entry,
                temporalStatus = item.temporalStatus,
                multiScopeStandings = item.multiScopeStandings,
                scoreBreakdown = breakdown,
                movementType = movement,
                previousRank = oldRank,
                rankDelta = delta
            )
        }

        return GlobalRankingOutput(
            rankingKey = key,
            capacityLimit = safeLimit,
            spatialNode = stResult.spatialNode,
            temporalInterval = stResult.temporalInterval,
            rubricUsed = rubric,
            first = rankedItems.getOrNull(0),
            second = rankedItems.getOrNull(1),
            third = rankedItems.getOrNull(2),
            remainingStandings = rankedItems.drop(3),
            allRanked = rankedItems,
            totalEligibleCount = stResult.totalMatchingCount,
            quarantinedRecords = auditOutcome.quarantinedRecords,
            achievedCount = stResult.achievedCount,
            projectedCount = stResult.projectedCount,
            latestRevision = latestRevision,
            historyRevisions = referenceRevisions,
            previousChampion = historyLedger.getPreviousChampion(key)
        )
    }
}
