package com.example.engine

import com.example.model.BiText
import kotlin.math.roundToInt

/**
 * Single measurable criterion inside a category's evaluation rubric.
 */
data class CriterionDefinition(
    val id: String,
    val label: BiText,
    val weight: Double,
    val requiresVerification: Boolean = true
) {
    init {
        require(weight >= 0.0) { "Criterion weight must be >= 0.0, got $weight" }
    }
}

/**
 * Category- or classification-specific evaluation rubric.
 * Popularity/fame signals are explicitly excluded from composite scoring (maxPopularityWeight = 0.0)
 * so rankings are governed strictly by verified merit criteria.
 */
data class EvaluationRubric(
    val rubricId: String,
    val categoryId: String,
    val title: BiText,
    val criteria: List<CriterionDefinition>,
    val maxPopularityWeight: Double = 0.0
) {
    init {
        require(criteria.isNotEmpty()) { "EvaluationRubric $rubricId must define at least one criterion" }
        require(criteria.sumOf { it.weight } > 0.0) { "EvaluationRubric $rubricId total weight must be > 0" }
        require(maxPopularityWeight in 0.0..0.15) {
            "Popularity cannot dominate merit-based rankings (max 0.15, default 0.0)"
        }
    }
}

data class CriterionBreakdownItem(
    val criterionId: String,
    val label: BiText,
    val rawScore: Double,
    val normalizedWeight: Double,
    val weightedContribution: Double
)

data class EvaluationScoreBreakdown(
    val rubricId: String,
    val rubricTitle: BiText,
    val compositeScore: Double,
    val popularityIgnored: Boolean,
    val items: List<CriterionBreakdownItem>
)

/**
 * Flexible, extensible weighted multi-criteria evaluation engine.
 * Supports custom rubrics per category & classification without relying on follower count or fame.
 */
class CriteriaEvaluationEngine(
    initialRubrics: List<EvaluationRubric> = DefaultEvaluationRubrics.builtIn
) {
    private val rubricsById: MutableMap<String, EvaluationRubric> = linkedMapOf()
    private val rubricsByCategory: MutableMap<String, EvaluationRubric> = linkedMapOf()

    init {
        initialRubrics.forEach { registerRubric(it) }
    }

    fun registerRubric(rubric: EvaluationRubric) {
        rubricsById[rubric.rubricId] = rubric
        rubricsByCategory[rubric.categoryId] = rubric
    }

    fun getRubricById(rubricId: String): EvaluationRubric? = rubricsById[rubricId]

    fun getRubricForCategory(categoryId: String): EvaluationRubric {
        return rubricsByCategory[categoryId] ?: DefaultEvaluationRubrics.genericMeritRubric(categoryId)
    }

    fun allRubrics(): List<EvaluationRubric> = rubricsById.values.toList()

    /**
     * Dynamically calibrates a criterion weight at runtime for any category rubric.
     */
    fun updateCriterionWeight(
        categoryId: String,
        criterionId: String,
        newWeight: Double
    ): EvaluationRubric {
        require(newWeight >= 0.0) { "Weight must be >= 0.0" }
        val existing = getRubricForCategory(categoryId)
        val updatedCriteria = existing.criteria.map { criterion ->
            if (criterion.id == criterionId) criterion.copy(weight = newWeight) else criterion
        }
        require(updatedCriteria.sumOf { it.weight } > 0.0) {
            "Total rubric weight must stay > 0.0"
        }
        val updated = existing.copy(criteria = updatedCriteria)
        registerRubric(updated)
        return updated
    }

    /**
     * Evaluates an entity against its domain rubric.
     * Any popularity/followers keys passed inside [rawMetrics] are explicitly ignored when
     * `rubric.maxPopularityWeight == 0.0`, guaranteeing popularity cannot inflate rankings.
     */
    fun evaluate(
        categoryId: String,
        rawMetrics: Map<String, Double>,
        fallbackScore: Double = 75.0,
        customRubricId: String? = null
    ): EvaluationScoreBreakdown {
        val rubric = customRubricId?.let { rubricsById[it] } ?: getRubricForCategory(categoryId)
        val totalWeight = rubric.criteria.sumOf { it.weight }
        val sanitizedFallback = fallbackScore.coerceIn(0.0, 100.0)

        val breakdownItems = rubric.criteria.map { criterion ->
            val normWeight = criterion.weight / totalWeight
            val scoreValue = (rawMetrics[criterion.id] ?: sanitizedFallback).coerceIn(0.0, 100.0)
            val contribution = scoreValue * normWeight
            CriterionBreakdownItem(
                criterionId = criterion.id,
                label = criterion.label,
                rawScore = round1(scoreValue),
                normalizedWeight = normWeight,
                weightedContribution = round2(contribution)
            )
        }

        val composite = round1(breakdownItems.sumOf { it.weightedContribution }.coerceIn(0.0, 100.0))
        val popularityKeys = setOf("followers", "fame", "social_likes", "popularity")
        val hadPopularityInput = rawMetrics.keys.any { it.lowercase() in popularityKeys }

        return EvaluationScoreBreakdown(
            rubricId = rubric.rubricId,
            rubricTitle = rubric.title,
            compositeScore = composite,
            popularityIgnored = rubric.maxPopularityWeight == 0.0 || hadPopularityInput,
            items = breakdownItems
        )
    }

    private fun round1(v: Double): Double = (v * 10.0).roundToInt() / 10.0
    private fun round2(v: Double): Double = (v * 100.0).roundToInt() / 100.0
}

object DefaultEvaluationRubrics {
    val doctorsRubric = EvaluationRubric(
        rubricId = "rubric_doctors",
        categoryId = "doctors",
        title = BiText("معايير تقييم الأطباء والاستشاريين", "Doctors & Specialists Merit Rubric"),
        criteria = listOf(
            CriterionDefinition("experience", BiText("الخبرة السريرية", "Clinical Experience"), 0.20),
            CriterionDefinition("achievements", BiText("الإنجازات المهنية", "Professional Achievements"), 0.20),
            CriterionDefinition("specialization", BiText("التخصص الدقيق", "Specialization"), 0.15),
            CriterionDefinition("research", BiText("الأبحاث المحكّمة", "Peer-Reviewed Research"), 0.20),
            CriterionDefinition("awards", BiText("الجوائز الطبية", "Medical Awards"), 0.10),
            CriterionDefinition("verifications", BiText("التوثيقات والاعتمادات", "Official Verifications"), 0.15)
        )
    )

    val schoolsRubric = EvaluationRubric(
        rubricId = "rubric_schools",
        categoryId = "schools",
        title = BiText("معايير تقييم المدارس والجامعات", "Schools & Academies Merit Rubric"),
        criteria = listOf(
            CriterionDefinition("academic_results", BiText("النتائج الأكاديمية", "Academic Results"), 0.25),
            CriterionDefinition("teaching_quality", BiText("جودة التعليم", "Teaching Quality"), 0.25),
            CriterionDefinition("awards", BiText("الجوائز العلمية", "Academic Awards"), 0.15),
            CriterionDefinition("achievements", BiText("الإنجازات التاريخية", "Achievements"), 0.20),
            CriterionDefinition("accreditations", BiText("الاعتمادات الرسمية", "Accreditations"), 0.15)
        )
    )

    val companiesRubric = EvaluationRubric(
        rubricId = "rubric_companies",
        categoryId = "companies",
        title = BiText("معايير تقييم الشركات والمؤسسات", "Companies & Corporations Merit Rubric"),
        criteria = listOf(
            CriterionDefinition("innovation", BiText("الابتكار", "Innovation"), 0.25),
            CriterionDefinition("performance", BiText("الأداء التشغيلي", "Performance"), 0.20),
            CriterionDefinition("achievements", BiText("الإنجازات الموثقة", "Achievements"), 0.15),
            CriterionDefinition("product_quality", BiText("جودة المنتجات", "Product Quality"), 0.20),
            CriterionDefinition("economic_impact", BiText("التأثير الاقتصادي", "Economic Impact"), 0.20)
        )
    )

    private fun hardwareCriteria() = listOf(
        CriterionDefinition("specifications", BiText("المواصفات الهندسية", "Specifications"), 0.20),
        CriterionDefinition("quality", BiText("جودة التصنيع", "Build Quality"), 0.20),
        CriterionDefinition("performance", BiText("الأداء الفعلي", "Performance"), 0.25),
        CriterionDefinition("innovation", BiText("الابتكار التقني", "Innovation"), 0.15),
        CriterionDefinition("reliability", BiText("الاعتمادية والاستدامة", "Reliability"), 0.20)
    )

    val carsRubric = EvaluationRubric(
        rubricId = "rubric_cars",
        categoryId = "cars",
        title = BiText("معايير تقييم السيارات", "Automotive Engineering Rubric"),
        criteria = hardwareCriteria()
    )

    val phonesRubric = EvaluationRubric(
        rubricId = "rubric_phones",
        categoryId = "phones",
        title = BiText("معايير تقييم الهواتف الذكية", "Smartphones Engineering Rubric"),
        criteria = hardwareCriteria()
    )

    val productsRubric = EvaluationRubric(
        rubricId = "rubric_products",
        categoryId = "products",
        title = BiText("معايير تقييم المنتجات", "Products Engineering Rubric"),
        criteria = hardwareCriteria()
    )

    val hospitalsRubric = EvaluationRubric(
        rubricId = "rubric_hospitals",
        categoryId = "hospitals",
        title = BiText("معايير تقييم المستشفيات", "Hospitals Clinical Rubric"),
        criteria = listOf(
            CriterionDefinition("surgical_safety", BiText("السلامة السريرية", "Clinical Safety"), 0.30),
            CriterionDefinition("research", BiText("البحث الطبي", "Medical Research"), 0.20),
            CriterionDefinition("technology", BiText("التجهيز التقني", "Medical Tech"), 0.20),
            CriterionDefinition("accreditations", BiText("الاعتمادات الصحية", "Accreditations"), 0.30)
        )
    )

    val gamesRubric = EvaluationRubric(
        rubricId = "rubric_games",
        categoryId = "games",
        title = BiText("معايير تقييم الرياضات الإلكترونية", "Esports Performance Rubric"),
        criteria = listOf(
            CriterionDefinition("titles", BiText("البطولات الرسمية", "Official Titles"), 0.30),
            CriterionDefinition("win_rate", BiText("نسبة الفوز", "Win Rate"), 0.25),
            CriterionDefinition("accuracy", BiText("الدقة والإقصاء", "Precision & Eliminations"), 0.25),
            CriterionDefinition("integrity", BiText("سجل النزاهة التنافسية", "Fair-Play Audit"), 0.20)
        )
    )

    val peopleRubric = EvaluationRubric(
        rubricId = "rubric_people",
        categoryId = "people",
        title = BiText("معايير تقييم الشخصيات والمبتكرين", "Innovators & Leaders Merit Rubric"),
        criteria = listOf(
            CriterionDefinition("impact", BiText("الأثر الموثق", "Verified Impact"), 0.30),
            CriterionDefinition("innovation", BiText("الابتكار والإبداع", "Innovation"), 0.25),
            CriterionDefinition("achievements", BiText("الإنجازات التاريخية", "Achievements"), 0.25),
            CriterionDefinition("verifications", BiText("التوثيقات والشهادات", "Verifications"), 0.20)
        )
    )

    fun genericMeritRubric(categoryId: String) = EvaluationRubric(
        rubricId = "rubric_generic_$categoryId",
        categoryId = categoryId,
        title = BiText("معيار الجدارة الموثقة العام", "Universal Verified Merit Rubric"),
        criteria = listOf(
            CriterionDefinition("quality", BiText("الجودة", "Quality"), 0.25),
            CriterionDefinition("performance", BiText("الأداء", "Performance"), 0.25),
            CriterionDefinition("achievements", BiText("الإنجازات", "Achievements"), 0.25),
            CriterionDefinition("verifications", BiText("التوثيق الرسمي", "Official Verification"), 0.25)
        )
    )

    val builtIn: List<EvaluationRubric> = listOf(
        doctorsRubric,
        schoolsRubric,
        companiesRubric,
        carsRubric,
        phonesRubric,
        productsRubric,
        hospitalsRubric,
        gamesRubric,
        peopleRubric
    )
}
