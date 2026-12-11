package com.example.engine

import com.example.model.BiText

/**
 * Bidirectional semantic relationship types interconnecting entities into a global knowledge graph.
 */
enum class EntityRelationType(val label: BiText) {
    // School & University Academic Relations
    STUDIED_AT(BiText("درس في", "Studied At")),
    HAS_STUDENT(BiText("الطلاب", "Students")),
    TAUGHT_AT(BiText("درّس في", "Taught At")),
    HAS_TEACHER(BiText("المعلمون", "Teachers")),
    PRINCIPAL_OF(BiText("مدير لـ", "Principal Of")),
    LED_BY_PRINCIPAL(BiText("المديرون والإدارة", "Principals & Leadership")),
    FACULTY_OF(BiText("كلية تابعة لـ", "Faculty Of")),
    HAS_FACULTY(BiText("الكليات", "Faculties")),
    PROFESSOR_AT(BiText("أستاذ جامعي في", "Professor At")),
    HAS_PROFESSOR(BiText("الأساتذة", "Professors")),

    // Company & Product Industrial Relations
    EMPLOYED_AT(BiText("عمل في", "Employed At")),
    HAS_EMPLOYEE(BiText("الموظفون", "Employees")),
    ENGINEERED_AT(BiText("مهندس في", "Engineer At")),
    HAS_ENGINEER(BiText("المهندسون", "Engineers")),
    EXECUTIVE_AT(BiText("مدير تنفيذي في", "Executive At")),
    HAS_EXECUTIVE(BiText("المديرون التنفيذيون", "Executives")),
    MANUFACTURED_BY(BiText("من تصنيع", "Manufactured By")),
    MANUFACTURES_PRODUCT(BiText("المنتجات والإصدارات", "Products & Vehicles")),

    // Sports, Creative & Institutional Relations
    PLAYS_FOR(BiText("يلعب لصالح", "Plays For")),
    HAS_PLAYER(BiText("اللاعبون", "Players")),
    DESIGNED_BY(BiText("من إبداع / تصميم", "Created By")),
    CREATED_WORK(BiText("الأعمال والاختراعات", "Created Works")),
    AFFILIATED_WITH(BiText("مرتبط بـ", "Affiliated With"));

    fun inverse(): EntityRelationType = when (this) {
        STUDIED_AT -> HAS_STUDENT
        HAS_STUDENT -> STUDIED_AT
        TAUGHT_AT -> HAS_TEACHER
        HAS_TEACHER -> TAUGHT_AT
        PRINCIPAL_OF -> LED_BY_PRINCIPAL
        LED_BY_PRINCIPAL -> PRINCIPAL_OF
        FACULTY_OF -> HAS_FACULTY
        HAS_FACULTY -> FACULTY_OF
        PROFESSOR_AT -> HAS_PROFESSOR
        HAS_PROFESSOR -> PROFESSOR_AT
        EMPLOYED_AT -> HAS_EMPLOYEE
        HAS_EMPLOYEE -> EMPLOYED_AT
        ENGINEERED_AT -> HAS_ENGINEER
        HAS_ENGINEER -> ENGINEERED_AT
        EXECUTIVE_AT -> HAS_EXECUTIVE
        HAS_EXECUTIVE -> EXECUTIVE_AT
        MANUFACTURED_BY -> MANUFACTURES_PRODUCT
        MANUFACTURES_PRODUCT -> MANUFACTURED_BY
        PLAYS_FOR -> HAS_PLAYER
        HAS_PLAYER -> PLAYS_FOR
        DESIGNED_BY -> CREATED_WORK
        CREATED_WORK -> DESIGNED_BY
        AFFILIATED_WITH -> AFFILIATED_WITH
    }
}

data class EntityRelationshipEdge(
    val edgeId: String,
    val fromEntityId: String,
    val toEntityId: String,
    val relationType: EntityRelationType,
    val roleLabel: BiText,
    val periodLabel: String = "2026",
    val internalRank: Int? = null,
    val scoreInRelation: Double? = null
)

/**
 * Bidirectional Entity Knowledge Graph.
 * Linking A -> B automatically materializes the exact semantic inverse B -> A,
 * enabling seamless navigation in both directions (e.g., School <-> Student,
 * University <-> Faculty/Professor/Student, Company <-> Engineer/Product, Car <-> Manufacturer).
 */
class EntityRelationshipGraph {
    private val outgoingByEntityId: MutableMap<String, MutableList<EntityRelationshipEdge>> = linkedMapOf()
    private val seenEdgeKeys: MutableSet<String> = hashSetOf()
    private var edgeSeq: Int = 1

    fun link(
        fromEntityId: String,
        toEntityId: String,
        relationType: EntityRelationType,
        roleLabel: BiText = relationType.label,
        inverseRoleLabel: BiText = relationType.inverse().label,
        periodLabel: String = "2026",
        internalRank: Int? = null,
        scoreInRelation: Double? = null
    ) {
        if (fromEntityId == toEntityId) return
        val forwardKey = "$fromEntityId|${relationType.name}|$toEntityId"
        if (forwardKey in seenEdgeKeys) return
        seenEdgeKeys.add(forwardKey)

        val forwardEdge = EntityRelationshipEdge(
            edgeId = "rel_${edgeSeq++}",
            fromEntityId = fromEntityId,
            toEntityId = toEntityId,
            relationType = relationType,
            roleLabel = roleLabel,
            periodLabel = periodLabel,
            internalRank = internalRank,
            scoreInRelation = scoreInRelation
        )
        outgoingByEntityId.getOrPut(fromEntityId) { mutableListOf() }.add(forwardEdge)

        val invType = relationType.inverse()
        val inverseKey = "$toEntityId|${invType.name}|$fromEntityId"
        if (inverseKey !in seenEdgeKeys) {
            seenEdgeKeys.add(inverseKey)
            val inverseEdge = EntityRelationshipEdge(
                edgeId = "rel_${edgeSeq++}",
                fromEntityId = toEntityId,
                toEntityId = fromEntityId,
                relationType = invType,
                roleLabel = inverseRoleLabel,
                periodLabel = periodLabel,
                internalRank = internalRank,
                scoreInRelation = scoreInRelation
            )
            outgoingByEntityId.getOrPut(toEntityId) { mutableListOf() }.add(inverseEdge)
        }
    }

    fun getEdges(
        entityId: String,
        relationType: EntityRelationType? = null
    ): List<EntityRelationshipEdge> {
        val list = outgoingByEntityId[entityId].orEmpty()
        return if (relationType == null) {
            list.toList()
        } else {
            list.filter { it.relationType == relationType }
        }
    }

    /**
     * Returns top-N related entities for an institutional roster
     * (e.g., Top 100 Students in School History, Top Engineers in Company).
     */
    fun getTopLinked(
        entityId: String,
        relationType: EntityRelationType,
        limit: Int = 100
    ): List<EntityRelationshipEdge> {
        return getEdges(entityId, relationType)
            .sortedWith(
                compareBy<EntityRelationshipEdge> { it.internalRank ?: Int.MAX_VALUE }
                    .thenByDescending { it.scoreInRelation ?: 0.0 }
            )
            .take(limit.coerceAtLeast(1))
    }

    fun totalDirectedEdges(): Int = outgoingByEntityId.values.sumOf { it.size }
}
