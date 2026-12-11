package com.example.engine

import com.example.model.BiText
import com.example.model.EntityRecord
import com.example.model.EntityType

data class ClassificationDefinition(
    val id: String,
    val categoryId: String,
    val entityType: EntityType,
    val title: BiText,
    val metricLabel: BiText,
    val active: Boolean = true
)

data class ClassifiedEntityEntry(
    val entityId: String,
    val categoryId: String,
    val entityType: EntityType,
    val classificationIds: Set<String>,
    val geoNodeId: String,
    val coordinate: GeoCoordinate,
    val score: Double,
    val eventDate: EngineDate,
    val explicitProjected: Boolean = false,
    val displayName: BiText = BiText(entityId, entityId),
    val record: EntityRecord? = null
)

data class ScopeRankStanding(
    val scopeNode: GeoNode,
    val rank: Int,
    val totalCompetitors: Int
)

data class RankedEntityResult(
    val rank: Int,
    val entry: ClassifiedEntityEntry,
    val temporalStatus: AchievementTemporalStatus,
    val multiScopeStandings: List<ScopeRankStanding>
)

data class ClassificationQuery(
    val classificationId: String? = null,
    val categoryId: String? = null,
    val entityType: EntityType? = null,
    val spatialScopeId: String = SpatialEngine.WORLD_ID,
    val temporalScope: TemporalScope = TemporalScope.FullHistory,
    val referenceDate: EngineDate = TemporalEngine.DEFAULT_REFERENCE_DATE,
    val includeProjected: Boolean = true,
    val limit: Int = 100
)

data class ClassificationResult(
    val query: ClassificationQuery,
    val spatialNode: GeoNode,
    val temporalInterval: DateInterval,
    val rankedEntries: List<RankedEntityResult>,
    val totalMatchingCount: Int,
    val achievedCount: Int,
    val projectedCount: Int
)

data class EntityClassificationSummary(
    val classification: ClassificationDefinition,
    val worldRank: Int,
    val multiScopeStandings: List<ScopeRankStanding>
)

/**
 * Core Spatiotemporal Classification Engine for AL RED LINE.
 * - Combines Space x Time across all entity types (People, Companies, Schools, Hospitals,
 *   Products, Cars, Phones, Games, Institutions, Animals).
 * - Supports simultaneous non-conflicting multi-level rankings (City -> State -> Country ->
 *   Continent -> Quadrant -> Hemisphere -> World) AND multiple classifications per entity.
 * - Extensible at runtime via [registerClassification] without engine changes.
 */
class SpatiotemporalClassificationEngine(
    val spatialEngine: SpatialEngine = SpatialEngine(),
    val temporalEngine: TemporalEngine = TemporalEngine(),
    initialClassifications: List<ClassificationDefinition> = DefaultClassifications.builtIn
) {
    private val classifications: MutableMap<String, ClassificationDefinition> = linkedMapOf()

    init {
        initialClassifications.forEach { registerClassification(it) }
    }

    fun registerClassification(definition: ClassificationDefinition) {
        classifications[definition.id] = definition
    }

    fun getClassification(id: String): ClassificationDefinition? = classifications[id]

    fun allClassifications(): List<ClassificationDefinition> = classifications.values.toList()

    /**
     * Executes a combined Spatial x Temporal ranking query.
     * Both [AchievementTemporalStatus.ACHIEVED] and [AchievementTemporalStatus.PROJECTED]
     * entries are ranked together in the same list (when [ClassificationQuery.includeProjected] is true)
     * with an explicit [RankedEntityResult.temporalStatus] badge.
     */
    fun rank(
        query: ClassificationQuery,
        entries: List<ClassifiedEntityEntry>
    ): ClassificationResult {
        val targetScope = spatialEngine.getNode(query.spatialScopeId)
            ?: spatialEngine.getNode(SpatialEngine.WORLD_ID)!!
        val interval = temporalEngine.toInterval(query.temporalScope)

        val eligiblePeerPool = entries.filter { entry ->
            matchesCategoryOrClassification(entry, query.classificationId, query.categoryId, query.entityType) &&
                interval.contains(entry.eventDate) &&
                (query.includeProjected || temporalEngine.classifyStatus(
                    entry.eventDate, entry.explicitProjected, query.referenceDate
                ) == AchievementTemporalStatus.ACHIEVED)
        }

        val spatiallyMatched = eligiblePeerPool.filter { entry ->
            spatialEngine.isLocationInScope(entry.geoNodeId, entry.coordinate, targetScope.id)
        }

        val sorted = sortDeterministically(spatiallyMatched, query.referenceDate)
        val achievedCount = sorted.count {
            temporalEngine.classifyStatus(it.eventDate, it.explicitProjected, query.referenceDate) ==
                AchievementTemporalStatus.ACHIEVED
        }
        val projectedCount = sorted.size - achievedCount

        val topLimited = sorted.take(query.limit.coerceAtLeast(1))
        val ranked = topLimited.mapIndexed { idx, entry ->
            val status = temporalEngine.classifyStatus(
                entry.eventDate, entry.explicitProjected, query.referenceDate
            )
            val standings = computeMultiScopeStandingsFromPool(entry, eligiblePeerPool, query.referenceDate)
            RankedEntityResult(
                rank = idx + 1,
                entry = entry,
                temporalStatus = status,
                multiScopeStandings = standings
            )
        }

        return ClassificationResult(
            query = query,
            spatialNode = targetScope,
            temporalInterval = interval,
            rankedEntries = ranked,
            totalMatchingCount = sorted.size,
            achievedCount = achievedCount,
            projectedCount = projectedCount
        )
    }

    /**
     * Computes simultaneous non-conflicting geographic ranks for a single entity across all tiers
     * it inhabits: City -> State -> Country -> Continent -> Quadrant -> Hemisphere -> World.
     */
    fun computeMultiScopeStandings(
        entityId: String,
        classificationId: String? = null,
        categoryId: String? = null,
        temporalScope: TemporalScope = TemporalScope.FullHistory,
        entries: List<ClassifiedEntityEntry>,
        referenceDate: EngineDate = TemporalEngine.DEFAULT_REFERENCE_DATE,
        includeProjected: Boolean = true
    ): List<ScopeRankStanding> {
        val targetEntry = entries.firstOrNull { it.entityId == entityId } ?: return emptyList()
        val effectiveCat = categoryId ?: if (classificationId == null) targetEntry.categoryId else null
        val interval = temporalEngine.toInterval(temporalScope)

        val peerPool = entries.filter { entry ->
            matchesCategoryOrClassification(entry, classificationId, effectiveCat, null) &&
                interval.contains(entry.eventDate) &&
                (includeProjected || temporalEngine.classifyStatus(
                    entry.eventDate, entry.explicitProjected, referenceDate
                ) == AchievementTemporalStatus.ACHIEVED)
        }
        return computeMultiScopeStandingsFromPool(targetEntry, peerPool, referenceDate)
    }

    /**
     * Evaluates all simultaneous classifications an entity participates in without conflict.
     */
    fun computeAllClassificationsForEntity(
        entityId: String,
        temporalScope: TemporalScope = TemporalScope.FullHistory,
        entries: List<ClassifiedEntityEntry>,
        referenceDate: EngineDate = TemporalEngine.DEFAULT_REFERENCE_DATE
    ): List<EntityClassificationSummary> {
        val target = entries.firstOrNull { it.entityId == entityId } ?: return emptyList()
        return target.classificationIds.mapNotNull { clsId ->
            val def = classifications[clsId] ?: return@mapNotNull null
            val standings = computeMultiScopeStandings(
                entityId = entityId,
                classificationId = clsId,
                temporalScope = temporalScope,
                entries = entries,
                referenceDate = referenceDate
            )
            val worldStanding = standings.firstOrNull { it.scopeNode.tier == GeoTier.WORLD }
                ?: return@mapNotNull null
            EntityClassificationSummary(
                classification = def,
                worldRank = worldStanding.rank,
                multiScopeStandings = standings
            )
        }
    }

    private fun computeMultiScopeStandingsFromPool(
        targetEntry: ClassifiedEntityEntry,
        peerPool: List<ClassifiedEntityEntry>,
        referenceDate: EngineDate
    ): List<ScopeRankStanding> {
        val scopes = spatialEngine.fullScopeChain(targetEntry.geoNodeId, targetEntry.coordinate)
        return scopes.mapNotNull { scopeNode ->
            val competitorsInScope = peerPool.filter { candidate ->
                spatialEngine.isLocationInScope(candidate.geoNodeId, candidate.coordinate, scopeNode.id)
            }
            val sorted = sortDeterministically(competitorsInScope, referenceDate)
            val index = sorted.indexOfFirst { it.entityId == targetEntry.entityId }
            if (index >= 0) {
                ScopeRankStanding(
                    scopeNode = scopeNode,
                    rank = index + 1,
                    totalCompetitors = sorted.size
                )
            } else null
        }
    }

    private fun matchesCategoryOrClassification(
        entry: ClassifiedEntityEntry,
        classificationId: String?,
        categoryId: String?,
        entityType: EntityType?
    ): Boolean {
        if (classificationId != null && classificationId !in entry.classificationIds) return false
        if (categoryId != null && entry.categoryId != categoryId) return false
        if (entityType != null && entry.entityType != entityType) return false
        return true
    }

    private fun sortDeterministically(
        entries: List<ClassifiedEntityEntry>,
        referenceDate: EngineDate
    ): List<ClassifiedEntityEntry> {
        return entries.sortedWith(
            compareByDescending<ClassifiedEntityEntry> { it.score }
                .thenBy {
                    // Achieved takes tie-breaker precedence over Projected at identical scores
                    if (temporalEngine.classifyStatus(it.eventDate, it.explicitProjected, referenceDate) ==
                        AchievementTemporalStatus.ACHIEVED
                    ) 0 else 1
                }
                .thenBy { it.entityId }
        )
    }
}

object DefaultClassifications {
    val builtIn: List<ClassificationDefinition> = listOf(
        ClassificationDefinition(
            id = "cls_doctors_excellence",
            categoryId = "doctors",
            entityType = EntityType.PERSON,
            title = BiText("أفضل 100 طبيب واستشاري", "Top 100 Doctors & Specialists"),
            metricLabel = BiText("مؤشر الخبرة والأبحاث والتوثيق الطبي", "Clinical Experience, Research & Verification Index")
        ),
        ClassificationDefinition(
            id = "cls_free_fire_players",
            categoryId = "games",
            entityType = EntityType.GAME_PLAYER,
            title = BiText("أفضل 100 لاعب Free Fire", "Top 100 Free Fire Players"),
            metricLabel = BiText("نقاط البطولة الأوروبية والعالمية", "Tournament Rating Points")
        ),
        ClassificationDefinition(
            id = "cls_schools_excellence",
            categoryId = "schools",
            entityType = EntityType.SCHOOL,
            title = BiText("أفضل 100 مدرسة ومؤسسة تعليمية", "Top 100 Schools & Academies"),
            metricLabel = BiText("مؤشر التميز الأكاديمي والتاريخي", "Academic & Historical Excellence Index")
        ),
        ClassificationDefinition(
            id = "cls_global_companies",
            categoryId = "companies",
            entityType = EntityType.COMPANY,
            title = BiText("أفضل 100 شركة عالمية", "Top 100 Global Companies"),
            metricLabel = BiText("مؤشر الابتكار والقيمة المستدامة", "Innovation & Sustainable Value Index")
        ),
        ClassificationDefinition(
            id = "cls_people_innovators",
            categoryId = "people",
            entityType = EntityType.PERSON,
            title = BiText("أفضل 100 مبتكر وشخصية مؤثرة", "Top 100 Innovators & Pioneers"),
            metricLabel = BiText("مؤشر الأثر البشري الموثق", "Verified Human Impact Index")
        ),
        ClassificationDefinition(
            id = "cls_hospitals_clinical",
            categoryId = "hospitals",
            entityType = EntityType.HOSPITAL,
            title = BiText("أفضل 100 مستشفى ومركز طبي", "Top 100 Hospitals & Medical Centers"),
            metricLabel = BiText("مؤشر السلامة السريرية", "Clinical Safety & Outcome Index")
        ),
        ClassificationDefinition(
            id = "cls_products_flagship",
            categoryId = "products",
            entityType = EntityType.PRODUCT,
            title = BiText("أفضل 100 منتج هندسي وتقني", "Top 100 Engineering Products"),
            metricLabel = BiText("مؤشر الكفاءة والجودة", "Efficiency & Quality Benchmark")
        ),
        ClassificationDefinition(
            id = "cls_cars_performance",
            categoryId = "cars",
            entityType = EntityType.CAR,
            title = BiText("أفضل 100 سيارة أداءً وابتكاراً", "Top 100 Performance Vehicles"),
            metricLabel = BiText("مؤشر التسارع والهندسة", "Telemetry & Engineering Index")
        ),
        ClassificationDefinition(
            id = "cls_phones_flagship",
            categoryId = "phones",
            entityType = EntityType.PHONE,
            title = BiText("أفضل 100 هاتف ذكي رائد", "Top 100 Flagship Smartphones"),
            metricLabel = BiText("مؤشر البصريات والأداء الحراري", "Optics & Thermal Index")
        ),
        ClassificationDefinition(
            id = "cls_historical_pioneers",
            categoryId = "schools",
            entityType = EntityType.SCHOOL,
            title = BiText("أعرق الصروح التعليمية التاريخية", "Most Historic Educational Institutions"),
            metricLabel = BiText("العمق التاريخي الموثق", "Verified Historical Legacy")
        ),
        ClassificationDefinition(
            id = "cls_sustainable_corps",
            categoryId = "companies",
            entityType = EntityType.COMPANY,
            title = BiText("أفضل شركات الطاقة والابتكار النظيف", "Top Clean-Tech & Sustainable Corporations"),
            metricLabel = BiText("مؤشر الاستدامة الصناعية", "Industrial Sustainability Index")
        )
    )
}
