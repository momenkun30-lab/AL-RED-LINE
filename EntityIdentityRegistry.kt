package com.example.engine

import com.example.model.*

/**
 * Resolved relationship row pairing a directed graph edge with its full target EntityRecord.
 */
data class ResolvedEntityRelation(
    val edge: EntityRelationshipEdge,
    val targetEntity: EntityRecord
)

/**
 * Unified Identity & Standalone Profile Registry for AL RED LINE (Phase 4).
 * Guarantees every entity holds:
 *  - A unique canonical identifier (e.g. ARL-SCH-0001, ARL-CMP-0001, ARL-PER-0001)
 *  - An extensible entity type descriptor (17 built-in + unlimited future types)
 *  - A specialized profile template
 *  - Bidirectional knowledge-graph links to related entities
 *  - A strictly append-only historical achievement ledger with provenance
 */
class EntityIdentityRegistry(
    val typeRegistry: EntityTypeRegistry = EntityTypeRegistry(),
    val relationshipGraph: EntityRelationshipGraph = EntityRelationshipGraph(),
    val achievementLedger: EntityAchievementLedger = EntityAchievementLedger()
) {
    private val entitiesById: MutableMap<String, EntityRecord> = linkedMapOf()
    private val canonicalIdsByEntityId: MutableMap<String, String> = linkedMapOf()
    private val typeCounters: MutableMap<String, Int> = hashMapOf()

    fun registerEntity(record: EntityRecord, explicitTypeId: String? = null): EntityRecord {
        val resolvedTypeId = (explicitTypeId ?: record.typeId)
            .takeIf { it.isNotBlank() }
            ?: BuiltInEntityTypes.inferTypeId(record.type, record.categoryId)
        val descriptor = typeRegistry.getOrDefault(resolvedTypeId)

        val canonicalId = canonicalIdsByEntityId[record.id]
            ?: record.canonicalId.takeIf { it.isNotBlank() }
            ?: nextCanonicalId(descriptor.codePrefix)

        canonicalIdsByEntityId[record.id] = canonicalId
        val enriched = record.copy(
            canonicalId = canonicalId,
            typeId = descriptor.typeId
        )
        entitiesById[record.id] = enriched

        // Seed existing milestone history into the append-only archive if not yet archived
        if (achievementLedger.countForEntity(record.id) == 0) {
            record.history.forEach { m ->
                val isoDate = if (m.year.length <= 4) "${m.year.padStart(4, '0')}-01-01" else m.year
                achievementLedger.appendAchievement(
                    entityId = record.id,
                    title = m.title,
                    dateIso = isoDate,
                    location = m.scope,
                    sourceAuthority = record.proofAuthority,
                    verificationLevel = if (m.isProjected) {
                        VerificationLevel.PENDING_REVIEW
                    } else {
                        VerificationLevel.INSTITUTIONAL_AUDIT
                    },
                    documentCode = m.proofId,
                    isProjected = m.isProjected
                )
            }
        }
        return enriched
    }

    /**
     * Dynamically creates and registers a new entity of ANY built-in or future custom type,
     * optionally linking it bidirectionally to a parent entity (e.g. Student -> School).
     */
    fun createAndRegisterEntity(
        name: BiText,
        typeId: String,
        customTypeLabel: BiText? = null,
        locationLabel: BiText,
        geoNodeId: String = SpatialEngine.WORLD_ID,
        foundedOrReleaseYear: Int = 2026,
        summary: BiText,
        parentEntityId: String? = null,
        relationToParent: EntityRelationType? = null,
        initialRoleLabel: BiText? = null
    ): EntityRecord {
        val descriptor = typeRegistry.get(typeId)
            ?: typeRegistry.registerCustomType(
                typeId = typeId,
                label = customTypeLabel ?: BiText(typeId, typeId)
            )

        val canonicalId = nextCanonicalId(descriptor.codePrefix)
        val newEntityId = "ent_${descriptor.typeId}_${canonicalId.lowercase().replace("-", "_")}"
        val initials = name.en
            .split(" ")
            .filter { it.isNotBlank() }
            .take(2)
            .joinToString("") { it.first().uppercase() }
            .ifBlank { descriptor.codePrefix.take(2) }

        val template: EntityTemplateDetails = when (descriptor.templateKind) {
            EntityProfileTemplateKind.PERSON -> EntityTemplateDetails.Person(
                bio = summary,
                nationality = locationLabel,
                peakRankTitle = BiText("ملف مسجل حديثاً", "Newly Registered Profile"),
                certificates = listOf(BiText("شهادة تسجيل الهوية $canonicalId", "Identity Registration Seal $canonicalId"))
            )
            EntityProfileTemplateKind.SCHOOL -> EntityTemplateDetails.School(
                foundedYear = foundedOrReleaseYear.toString(),
                location = locationLabel,
                administration = BiText("إدارة ${name.ar}", "${name.en} Administration"),
                principalName = BiText("الإدارة الأكاديمية", "Academic Directorate"),
                awards = listOf(BiText("اعتماد التسجيل التاريخي $canonicalId", "Historical Registry Seal $canonicalId")),
                rankingsSummary = listOf(BiText("مؤهل لتصنيف أفضل 100 مدرسة", "Eligible for Top 100 Schools"))
            )
            EntityProfileTemplateKind.UNIVERSITY -> EntityTemplateDetails.University(
                foundedYear = foundedOrReleaseYear.toString(),
                location = locationLabel,
                chancellor = BiText("رئاسة ${name.ar}", "Chancellery of ${name.en}"),
                accreditations = listOf(BiText("اعتماد التعليم العالي $canonicalId", "Higher Education Accreditation $canonicalId")),
                rankingsSummary = listOf(BiText("مؤهل لتصنيف أفضل 100 جامعة", "Eligible for Top 100 Universities"))
            )
            EntityProfileTemplateKind.COMPANY -> EntityTemplateDetails.Company(
                foundedYear = foundedOrReleaseYear.toString(),
                sector = summary,
                headquarters = locationLabel,
                topEmployees = emptyList(),
                topExecutives = emptyList(),
                topEngineers = emptyList(),
                flagshipProducts = emptyList()
            )
            EntityProfileTemplateKind.CAR -> EntityTemplateDetails.Car(
                manufacturerEntityId = parentEntityId,
                manufacturerName = parentEntityId?.let { entitiesById[it]?.name } ?: BiText("شركة مصنّعة موثقة", "Verified Automaker"),
                modelName = name,
                productionYear = foundedOrReleaseYear.toString(),
                specs = listOf(BiText("سنة الإنتاج", "Production Year") to BiText(foundedOrReleaseYear.toString(), foundedOrReleaseYear.toString())),
                awards = listOf(BiText("سجل الإدراج الهندسي $canonicalId", "Engineering Registry $canonicalId")),
                releaseHistory = listOf(
                    VehicleReleaseVersion(
                        year = foundedOrReleaseYear.toString(),
                        generation = BiText("الإصدار الأولي", "Initial Release"),
                        highlight = summary
                    )
                )
            )
            else -> EntityTemplateDetails.GenericExtensible(
                typeDisplayLabel = descriptor.label,
                establishedOrRelease = foundedOrReleaseYear.toString(),
                locationOrOrigin = locationLabel,
                attributes = listOf(
                    BiText("نوع الكيان", "Entity Type") to descriptor.label,
                    BiText("المعرف الفريد", "Canonical ID") to BiText(canonicalId, canonicalId)
                ),
                awards = emptyList(),
                certifications = listOf(BiText("وثيقة الهوية الموحدة $canonicalId", "Unified Identity Seal $canonicalId"))
            )
        }

        val record = EntityRecord(
            id = newEntityId,
            canonicalId = canonicalId,
            typeId = descriptor.typeId,
            rank = 1,
            categoryId = descriptor.defaultCategoryId,
            type = descriptor.legacyEntityType,
            name = name,
            initials = initials,
            countryOrOrigin = locationLabel,
            score = 88.5,
            highlightMetric = BiText("${descriptor.label.ar} · $canonicalId", "${descriptor.label.en} · $canonicalId"),
            summary = summary,
            proofCode = "#$canonicalId",
            proofAuthority = BiText("سجل الهوية الموحد — AL RED LINE", "AL RED LINE Unified Identity Registry"),
            verifiedDate = "$foundedOrReleaseYear-01-01",
            badges = listOf(descriptor.label, BiText("هوية مستقلة", "Standalone Identity")),
            history = listOf(
                HistoricalMilestone(
                    year = foundedOrReleaseYear.toString(),
                    title = BiText("التسجيل الرسمي للهوية في AL RED LINE", "Official Identity Registration in AL RED LINE"),
                    scope = locationLabel,
                    proofId = "#$canonicalId"
                )
            ),
            templateDetails = template,
            geoNodeId = geoNodeId,
            eventYear = foundedOrReleaseYear
        )

        val registered = registerEntity(record, descriptor.typeId)

        if (!parentEntityId.isNullOrBlank() && relationToParent != null && entitiesById.containsKey(parentEntityId)) {
            relationshipGraph.link(
                fromEntityId = registered.id,
                toEntityId = parentEntityId,
                relationType = relationToParent,
                roleLabel = initialRoleLabel ?: relationToParent.label,
                periodLabel = "$foundedOrReleaseYear–2026"
            )
        }
        return registered
    }

    fun getEntity(entityId: String): EntityRecord? = entitiesById[entityId]

    fun getAllEntities(): List<EntityRecord> = entitiesById.values.toList()

    fun getEntitiesByType(typeId: String): List<EntityRecord> =
        entitiesById.values.filter { it.typeId == typeId }

    fun getCanonicalId(entityId: String): String = canonicalIdsByEntityId[entityId] ?: "ARL-GEN-0000"

    fun getResolvedRelations(
        entityId: String,
        relationType: EntityRelationType? = null
    ): List<ResolvedEntityRelation> {
        return relationshipGraph.getEdges(entityId, relationType).mapNotNull { edge ->
            val target = entitiesById[edge.toEntityId] ?: return@mapNotNull null
            ResolvedEntityRelation(edge = edge, targetEntity = target)
        }
    }

    fun getTopResolvedRelations(
        entityId: String,
        relationType: EntityRelationType,
        limit: Int = 100
    ): List<ResolvedEntityRelation> {
        return relationshipGraph.getTopLinked(entityId, relationType, limit).mapNotNull { edge ->
            val target = entitiesById[edge.toEntityId] ?: return@mapNotNull null
            ResolvedEntityRelation(edge = edge, targetEntity = target)
        }
    }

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
        val appended = achievementLedger.appendAchievement(
            entityId = entityId,
            title = title,
            dateIso = dateIso,
            location = location,
            sourceAuthority = sourceAuthority,
            verificationLevel = verificationLevel,
            documentCode = documentCode,
            isProjected = isProjected
        )
        // Also mirror into EntityRecord.history (append-only) for legacy screen views
        val existing = entitiesById[entityId]
        if (existing != null) {
            val milestone = HistoricalMilestone(
                year = dateIso.take(4),
                title = title,
                scope = location,
                proofId = appended.documentCode,
                isProjected = isProjected
            )
            entitiesById[entityId] = existing.copy(
                history = listOf(milestone) + existing.history
            )
        }
        return appended
    }

    private fun nextCanonicalId(codePrefix: String): String {
        val next = (typeCounters[codePrefix] ?: 0) + 1
        typeCounters[codePrefix] = next
        return "ARL-$codePrefix-${next.toString().padStart(4, '0')}"
    }
}
