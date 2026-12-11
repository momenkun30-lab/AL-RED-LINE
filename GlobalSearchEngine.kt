package com.example.engine

import com.example.model.*
import java.text.Normalizer
import kotlin.math.min

enum class SearchTemporalFilter(val label: BiText) {
    ALL(BiText("كل الفترات", "All Periods")),
    YEAR_2026(BiText("عام 2026", "Year 2026")),
    CURRENT_DECADE(BiText("العقد الحالي (2020–2029)", "Current Decade (2020–2029)")),
    CENTURY_21(BiText("القرن 21", "21st Century")),
    FULL_HISTORY(BiText("التاريخ الكامل", "Full History"))
}

enum class SearchVerificationFilter(val label: BiText) {
    ALL(BiText("جميع حالات التوثيق", "All Verification States")),
    VERIFIED_ONLY(BiText("موثّق فقط (المستوى 4+)", "Verified Only (Tier 4+)")),
    INDEPENDENTLY_CERTIFIED(BiText("موثّق من جهات مستقلة (المستوى 5)", "Independently Certified (Tier 5)")),
    PENDING_OR_UNVERIFIED(BiText("قيد المراجعة / غير موثّق", "Under Review / Unverified"))
}

data class GlobalSearchFilters(
    val entityTypeId: String? = null,
    val continentId: String? = null,
    val countryId: String? = null,
    val cityId: String? = null,
    val temporalFilter: SearchTemporalFilter = SearchTemporalFilter.ALL,
    val domainId: String? = null,
    val verificationFilter: SearchVerificationFilter = SearchVerificationFilter.ALL
) {
    val activeSpatialNodeId: String?
        get() = cityId ?: countryId ?: continentId

    val activeFilterCount: Int
        get() = listOfNotNull(
            entityTypeId,
            continentId,
            countryId,
            cityId,
            domainId,
            temporalFilter.takeIf { it != SearchTemporalFilter.ALL },
            verificationFilter.takeIf { it != SearchVerificationFilter.ALL }
        ).size
}

enum class SearchSuggestionKind(val label: BiText) {
    RANKING_QUERY(BiText("تصنيف ذكي", "Smart Ranking")),
    ENTITY(BiText("كيان", "Entity")),
    ACHIEVEMENT(BiText("إنجاز", "Achievement")),
    RECORD(BiText("رقم قياسي", "Record")),
    TITLE(BiText("لقب موثّق", "Verified Title"))
}

data class SearchSuggestion(
    val id: String,
    val kind: SearchSuggestionKind,
    val text: BiText,
    val subtitle: BiText,
    val targetEntityId: String? = null,
    val queryFill: BiText? = null,
    val score: Double = 1.0
)

data class ScoredSearchHit<T>(
    val item: T,
    val relevance: Double,
    val matchReason: BiText
)

data class ParsedRankingIntent(
    val originalQuery: String,
    val categoryId: String,
    val categoryLabel: BiText,
    val spatialNodeId: String,
    val spatialLevel: SpatialLevel,
    val spatialLabel: BiText,
    val temporalScope: TemporalScope,
    val temporalLevel: TemporalLevel,
    val customYear: String,
    val temporalLabel: BiText,
    val capacityLimit: Int,
    val previewTitle: BiText,
    val liveRankedPreview: List<EntityRecord>,
    val totalEligibleCount: Int
)

data class GlobalSearchOutput(
    val query: String,
    val parsedRanking: ParsedRankingIntent? = null,
    val suggestions: List<SearchSuggestion> = emptyList(),
    val entities: List<ScoredSearchHit<EntityRecord>> = emptyList(),
    val categories: List<ScoredSearchHit<CategoryItem>> = emptyList(),
    val recognizedAchievements: List<ScoredSearchHit<RecognizedAchievement>> = emptyList(),
    val historicalRecords: List<ScoredSearchHit<HistoricalRecordEntry>> = emptyList(),
    val verifiedTitles: List<ScoredSearchHit<EvidenceBackedTitle>> = emptyList()
) {
    val totalMatchCount: Int
        get() = entities.size + categories.size + recognizedAchievements.size + historicalRecords.size + verifiedTitles.size +
            (if (parsedRanking != null) 1 else 0)
}

/**
 * Bilingual Arabic/English normalizer, synonym/transliteration expander,
 * and typo-tolerant Damerau-Levenshtein fuzzy matcher.
 */
object BilingualTextMatcher {

    private val ARABIC_DIACRITICS = Regex("[\u064B-\u065F\u0670\u0640]")
    private val NON_WORD = Regex("[^\\p{L}\\p{N}\\s]")
    private val MULTI_SPACE = Regex("\\s+")

    /**
     * Bidirectional alias groups connecting Arabic & English spelling variants,
     * transliterations, and common domain synonyms.
     */
    private val aliasGroups: List<Set<String>> = listOf(
        setOf("free fire", "freefire", "فري فاير", "فريفاير", "فرى فاير", "العاب", "لعبه", "لاعب", "gaming", "esports", "player", "game"),
        setOf("technova", "tech nova", "تيك نوفا", "تكنوفا", "تك نوفا"),
        setOf("alex falco", "اليكس فالكو", "الكس فالكو", "فالكو", "falco"),
        setOf("marcus red", "ماركوس ريد", "ماركس ريد"),
        setOf("elena nova", "ايلينا نوفا", "الينا نوفا"),
        setOf("apex", "ابيكس", "ابكس", "apex gt r", "apex gtr", "gt r"),
        setOf("sadiki", "الصادقيه", "الصادقية", "المدرسه الصادقيه", "sadiki college"),
        setOf("zitouna", "ez zitouna", "الزيتونه", "الزيتونة", "جامع الزيتونه"),
        setOf("nilegrid", "nile grid", "النيل", "شركه النيل", "النيل للطاقه"),
        setOf("sudatech", "suda tech", "سوداتك", "مجموعه سوداتك"),
        setOf("aether", "ايثر", "روبوتات"),
        setOf("novacore", "نوفاكور", "نوفا كور"),
        setOf("titan", "تايتان", "تيتان", "هاتف", "موبايل", "جوال", "phone", "smartphone"),
        setOf("burj khalifa", "برج خليفه", "برج خليفة"),
        setOf("doctor", "doctors", "طبيب", "اطباء", "دكتور", "بروفيسور", "جراح", "طب", "medical", "physician"),
        setOf("hospital", "hospitals", "مستشفي", "مستشفى", "مستشفيات", "مركز طبي", "clinic"),
        setOf("school", "schools", "مدرسه", "مدرسة", "مدارس", "معهد", "اكاديميه", "academy", "college"),
        setOf("university", "universities", "جامعه", "جامعة", "جامعات", "كليه"),
        setOf("company", "companies", "شركه", "شركة", "شركات", "مؤسسه تجاريه", "corp", "corporation", "enterprise"),
        setOf("car", "cars", "سياره", "سيارة", "سيارات", "مركبه", "vehicle", "auto", "motors"),
        setOf("product", "products", "منتج", "منتجات", "ابتكار", "جهاز", "device"),
        setOf("person", "people", "شخص", "اشخاص", "بشر", "انسان", "طالب", "معلم", "مدير", "human"),
        setOf("sudan", "السودان", "سودان", "سوداني", "سودانيه"),
        setOf("khartoum", "الخرطوم", "خرطوم"),
        setOf("omdurman", "ام درمان", "امدرمان"),
        setOf("tunisia", "تونس", "تونسي", "تونسيه"),
        setOf("egypt", "مصر", "مصري", "القاهره", "cairo"),
        setOf("africa", "افريقيا", "أفريقيا", "افريقي", "افريقيه"),
        setOf("europe", "اوروبا", "أوروبا", "اوربا", "اوروبي", "اوروبيه"),
        setOf("asia", "اسيا", "آسيا", "اسيوي"),
        setOf("saudi", "السعوديه", "السعودية", "الرياض", "riyadh"),
        setOf("germany", "المانيا", "ألمانيا", "برلين", "berlin"),
        setOf("france", "فرنسا", "باريس", "paris"),
        setOf("japan", "اليابان", "طوكيو", "tokyo"),
        setOf("turkey", "تركيا", "اسطنبول", "إسطنبول", "istanbul"),
        setOf("switzerland", "سويسرا", "زيورخ", "zurich"),
        setOf("world", "global", "العالم", "عالمي", "عالميا", "دولي")
    )

    private val normalizedAliasGroups: List<Set<String>> = aliasGroups.map { group ->
        group.map { normalize(it) }.toSet()
    }

    fun normalize(raw: String): String {
        if (raw.isBlank()) return ""
        val nfd = Normalizer.normalize(raw, Normalizer.Form.NFD)
        val sb = StringBuilder(nfd.length)
        for (ch in nfd) {
            val mapped = when (ch) {
                'أ', 'إ', 'آ', 'ٱ' -> 'ا'
                'ة' -> 'ه'
                'ى' -> 'ي'
                'ؤ' -> 'و'
                'ئ' -> 'ي'
                '٠' -> '0'
                '١' -> '1'
                '٢' -> '2'
                '٣' -> '3'
                '٤' -> '4'
                '٥' -> '5'
                '٦' -> '6'
                '٧' -> '7'
                '٨' -> '8'
                '٩' -> '9'
                else -> ch.lowercaseChar()
            }
            // Skip combining Latin marks
            if (Character.getType(mapped) != Character.NON_SPACING_MARK.toInt()) {
                sb.append(mapped)
            }
        }
        return sb.toString()
            .replace(ARABIC_DIACRITICS, "")
            .replace(NON_WORD, " ")
            .replace(MULTI_SPACE, " ")
            .trim()
    }

    fun tokens(raw: String): List<String> =
        normalize(raw).split(" ").filter { it.isNotBlank() }

    /**
     * Expands a normalized query or token with its bilingual synonyms/transliterations.
     */
    fun expandAliases(normalizedTerm: String): Set<String> {
        val result = linkedSetOf(normalizedTerm)
        normalizedAliasGroups.forEach { group ->
            if (normalizedTerm in group || group.any { it.length >= 4 && (normalizedTerm.contains(it) || it.contains(normalizedTerm)) }) {
                result.addAll(group)
            }
        }
        return result
    }

    /**
     * Computes a relevance score in [0.0, 1.0] between a user query and a list of candidate fields
     * (Arabic + English names, highlights, locations, codes, keywords).
     * Supports exact, prefix, bilingual alias, multi-token, and typo-tolerant fuzzy matches.
     */
    fun scoreMatch(queryRaw: String, candidateFields: List<String>): Double {
        val normQuery = normalize(queryRaw)
        if (normQuery.isBlank()) return 1.0

        val normFields = candidateFields.map { normalize(it) }.filter { it.isNotBlank() }
        if (normFields.isEmpty()) return 0.0
        val combinedDoc = normFields.joinToString(" ")
        val docTokens = combinedDoc.split(" ").filter { it.isNotBlank() }

        // 1. Exact or prefix match on primary fields (highest precision)
        normFields.forEachIndexed { idx, field ->
            val primaryBonus = if (idx <= 1) 0.08 else 0.0
            if (field == normQuery) return (0.98 + primaryBonus).coerceAtMost(1.0)
            if (field.startsWith(normQuery)) return (0.90 + primaryBonus).coerceAtMost(0.99)
            if (field.contains(normQuery)) return (0.82 + primaryBonus).coerceAtMost(0.95)
        }

        // 2. Bilingual phrase alias match
        val phraseAliases = expandAliases(normQuery)
        if (phraseAliases.any { alias -> alias.length >= 3 && combinedDoc.contains(alias) }) {
            return 0.84
        }

        // 3. Token-by-token coverage (with Arabic stopword stripping + alias + fuzzy edit distance)
        val queryTokens = normQuery.split(" ").filter { it.length >= 2 && it !in STOPWORDS }
        if (queryTokens.isEmpty()) return 0.0

        var matchedScoreSum = 0.0
        var matchedCount = 0
        for (qTok in queryTokens) {
            val bestTokenScore = scoreSingleToken(qTok, docTokens, combinedDoc)
            if (bestTokenScore > 0.0) {
                matchedCount++
                matchedScoreSum += bestTokenScore
            }
        }
        if (matchedCount == 0) return 0.0
        val coverage = matchedCount.toDouble() / queryTokens.size.toDouble()
        val avgQuality = matchedScoreSum / queryTokens.size.toDouble()
        // Require meaningful token coverage for multi-word queries
        return if (coverage >= 0.5) {
            (avgQuality * (0.65 + 0.35 * coverage)).coerceIn(0.0, 0.92)
        } else {
            0.0
        }
    }

    private fun scoreSingleToken(qTok: String, docTokens: List<String>, combinedDoc: String): Double {
        if (docTokens.any { it == qTok }) return 1.0
        if (docTokens.any { it.startsWith(qTok) }) return 0.90
        if (qTok.length >= 3 && combinedDoc.contains(qTok)) return 0.80

        // Check bilingual alias expansion for token
        val aliases = expandAliases(qTok)
        for (alias in aliases) {
            if (alias == qTok) continue
            if (alias.length >= 3 && combinedDoc.contains(alias)) return 0.82
        }

        // Fuzzy typo tolerance via Damerau-Levenshtein distance
        val maxDist = when {
            qTok.length >= 7 -> 2
            qTok.length >= 4 -> 1
            else -> 0
        }
        if (maxDist > 0) {
            var bestDist = maxDist + 1
            for (dTok in docTokens) {
                if (kotlin.math.abs(dTok.length - qTok.length) > maxDist) continue
                val d = damerauLevenshtein(qTok, dTok)
                if (d < bestDist) bestDist = d
                if (bestDist == 1) break
            }
            if (bestDist <= maxDist) {
                return if (bestDist == 1) 0.72 else 0.58
            }
        }
        return 0.0
    }

    fun damerauLevenshtein(a: String, b: String): Int {
        val m = a.length
        val n = b.length
        if (m == 0) return n
        if (n == 0) return m
        val dp = Array(m + 1) { IntArray(n + 1) }
        for (i in 0..m) dp[i][0] = i
        for (j in 0..n) dp[0][j] = j
        for (i in 1..m) {
            for (j in 1..n) {
                val cost = if (a[i - 1] == b[j - 1]) 0 else 1
                var best = min(min(dp[i - 1][j] + 1, dp[i][j - 1] + 1), dp[i - 1][j - 1] + cost)
                if (i > 1 && j > 1 && a[i - 1] == b[j - 2] && a[i - 2] == b[j - 1]) {
                    best = min(best, dp[i - 2][j - 2] + cost)
                }
                dp[i][j] = best
            }
        }
        return dp[m][n]
    }

    private val STOPWORDS = setOf(
        "في", "من", "علي", "عن", "الي", "خلال", "عام", "سنه", "العام", "السنه", "افضل", "احسن", "اقوي",
        "in", "of", "the", "for", "during", "year", "top", "best", "all", "and"
    )
}

/**
 * Phase 8 Global Search Engine:
 * - Bilingual Arabic/English fuzzy search over Entities (18+ types), Categories/Classifications,
 *   Phase 5 Recognized Achievements, Historical Records, and Evidence-Backed Titles.
 * - Natural-language spatiotemporal ranking parser connected directly to SpatialEngine,
 *   TemporalEngine, and GlobalRankingsEngine.
 * - 7-dimension hierarchical filtering (Entity Type, City, Country, Continent, Temporal Period,
 *   Domain, Verification Status).
 * - Instant autocomplete suggestions while typing.
 */
class GlobalSearchEngine(
    private val spatialEngine: SpatialEngine,
    private val temporalEngine: TemporalEngine,
    private val globalRankingsEngine: GlobalRankingsEngine
) {

    fun search(
        query: String,
        filters: GlobalSearchFilters = GlobalSearchFilters(),
        entities: List<EntityRecord>,
        classifiedEntries: List<ClassifiedEntityEntry>,
        categories: List<CategoryItem>,
        recognizedAchievements: List<RecognizedAchievement>,
        historicalRecords: List<HistoricalRecordEntry>,
        verifiedTitles: List<EvidenceBackedTitle>,
        metricsByEntityId: Map<String, Map<String, Double>> = emptyMap(),
        telemetryByEntityId: Map<String, IntegrityTelemetry> = emptyMap()
    ): GlobalSearchOutput {
        val trimmed = query.trim()

        // 1. Parse Natural-Language Spatiotemporal Ranking Intent (if present)
        val parsedRanking = parseRankingIntent(
            query = trimmed,
            categories = categories,
            classifiedEntries = classifiedEntries,
            metricsByEntityId = metricsByEntityId,
            telemetryByEntityId = telemetryByEntityId
        )

        // 2. Score & Filter Entities across all 7 dimensions
        val matchedEntities = entities
            .filter { matchesEntityFilters(it, filters, recognizedAchievements) }
            .mapNotNull { entity ->
                val rel = if (trimmed.isBlank()) {
                    entity.score / 100.0
                } else {
                    BilingualTextMatcher.scoreMatch(
                        trimmed,
                        listOf(
                            entity.name.ar,
                            entity.name.en,
                            entity.type.label.ar,
                            entity.type.label.en,
                            entity.typeId,
                            entity.countryOrOrigin.ar,
                            entity.countryOrOrigin.en,
                            entity.highlightMetric.ar,
                            entity.highlightMetric.en,
                            entity.summary.ar,
                            entity.summary.en,
                            entity.proofCode,
                            entity.canonicalId,
                            entity.geoNodeId
                        )
                    )
                }
                if (rel >= MIN_MATCH_THRESHOLD || trimmed.isBlank()) {
                    val reason = if (trimmed.isBlank()) {
                        entity.type.label
                    } else if (rel >= 0.88) {
                        BiText("تطابق مباشر", "Direct Match")
                    } else {
                        BiText("تطابق ذكي / مرادف", "Smart / Alias Match")
                    }
                    ScoredSearchHit(entity, rel, reason)
                } else null
            }
            .sortedWith(compareByDescending<ScoredSearchHit<EntityRecord>> { it.relevance }.thenByDescending { it.item.score })

        // 3. Score & Filter Categories / Rankings
        val matchedCategories = categories
            .filter { cat -> filters.domainId == null || cat.id == filters.domainId }
            .mapNotNull { cat ->
                val rel = if (trimmed.isBlank()) {
                    if (cat.isFeaturedTop100) 0.9 else 0.7
                } else {
                    BilingualTextMatcher.scoreMatch(
                        trimmed,
                        listOf(cat.title.ar, cat.title.en, cat.top100Title.ar, cat.top100Title.en, cat.id)
                    )
                }
                if (rel >= MIN_MATCH_THRESHOLD || trimmed.isBlank()) {
                    ScoredSearchHit(cat, rel, BiText("تصنيف عالمي", "Global Ranking"))
                } else null
            }
            .sortedByDescending { it.relevance }

        // 4. Score & Filter Phase 5 Recognized Achievements
        val matchedAchievements = recognizedAchievements
            .filter { matchesAchievementFilters(it, filters, entities) }
            .mapNotNull { ach ->
                val rel = if (trimmed.isBlank()) {
                    if (ach.isDisplayedAsVerified) 0.92 else 0.65
                } else {
                    BilingualTextMatcher.scoreMatch(
                        trimmed,
                        listOf(
                            ach.title.ar, ach.title.en,
                            ach.entityName.ar, ach.entityName.en,
                            ach.description.ar, ach.description.en,
                            ach.location.ar, ach.location.en,
                            ach.domainLabel.ar, ach.domainLabel.en,
                            ach.temporalPeriod.ar, ach.temporalPeriod.en
                        ) + ach.verificationSources
                    )
                }
                if (rel >= MIN_MATCH_THRESHOLD || trimmed.isBlank()) {
                    ScoredSearchHit(ach, rel, ach.verificationTier.label)
                } else null
            }
            .sortedByDescending { it.relevance }

        // 5. Score & Filter Phase 5 Historical Records
        val matchedRecords = historicalRecords
            .filter { matchesHistoricalRecordFilters(it, filters, entities) }
            .mapNotNull { rec ->
                val rel = if (trimmed.isBlank()) {
                    0.85
                } else {
                    BilingualTextMatcher.scoreMatch(
                        trimmed,
                        listOf(
                            rec.title.ar, rec.title.en,
                            rec.metricValue.ar, rec.metricValue.en,
                            rec.entityName.ar, rec.entityName.en,
                            rec.location.ar, rec.location.en,
                            rec.domainLabel.ar, rec.domainLabel.en,
                            rec.recordStatus.label.ar, rec.recordStatus.label.en
                        )
                    )
                }
                if (rel >= MIN_MATCH_THRESHOLD || trimmed.isBlank()) {
                    ScoredSearchHit(rec, rel, rec.recordStatus.label)
                } else null
            }
            .sortedByDescending { it.relevance }

        // 6. Score & Filter Phase 5 Evidence-Backed Titles
        val matchedTitles = verifiedTitles
            .filter { matchesTitleFilters(it, filters, entities) }
            .mapNotNull { title ->
                val rel = if (trimmed.isBlank()) {
                    0.90
                } else {
                    BilingualTextMatcher.scoreMatch(
                        trimmed,
                        listOf(
                            title.title.ar, title.title.en,
                            title.entityName.ar, title.entityName.en,
                            title.classificationLabel.ar, title.classificationLabel.en,
                            title.spatialScope.ar, title.spatialScope.en,
                            title.temporalPeriod.ar, title.temporalPeriod.en
                        )
                    )
                }
                if (rel >= MIN_MATCH_THRESHOLD || trimmed.isBlank()) {
                    ScoredSearchHit(title, rel, title.verificationTier.label)
                } else null
            }
            .sortedByDescending { it.relevance }

        // 7. Build Live Autocomplete Suggestions
        val suggestions = buildAutocompleteSuggestions(
            query = trimmed,
            parsedRanking = parsedRanking,
            entities = matchedEntities,
            achievements = matchedAchievements,
            records = matchedRecords,
            titles = matchedTitles
        )

        return GlobalSearchOutput(
            query = trimmed,
            parsedRanking = parsedRanking,
            suggestions = suggestions,
            entities = matchedEntities,
            categories = matchedCategories,
            recognizedAchievements = matchedAchievements,
            historicalRecords = matchedRecords,
            verifiedTitles = matchedTitles
        )
    }

    /**
     * Parses natural-language Arabic & English ranking queries such as:
     * - "أفضل 100 طبيب في أفريقيا عام 2026"
     * - "أفضل مدرسة في تاريخ تونس"
     * - "أفضل لاعب Free Fire في أوروبا خلال عام 2026"
     * - "أفضل شركة في السودان خلال العقد الحالي"
     * - "Top 100 doctors in Africa 2026"
     */
    fun parseRankingIntent(
        query: String,
        categories: List<CategoryItem>,
        classifiedEntries: List<ClassifiedEntityEntry>,
        metricsByEntityId: Map<String, Map<String, Double>> = emptyMap(),
        telemetryByEntityId: Map<String, IntegrityTelemetry> = emptyMap()
    ): ParsedRankingIntent? {
        if (query.isBlank()) return null
        val norm = BilingualTextMatcher.normalize(query)

        val hasRankingKeyword = RANKING_INTENT_KEYWORDS.any { norm.contains(it) }
        val detectedCategoryId = detectCategoryId(norm)
        val detectedGeoNode = detectGeoNode(norm)
        val detectedTemporal = detectTemporal(norm)

        // Require either an explicit ranking intent + domain OR domain + (geo or time)
        if (detectedCategoryId == null) return null
        if (!hasRankingKeyword && detectedGeoNode == null && detectedTemporal == null) return null

        val category = categories.firstOrNull { it.id == detectedCategoryId }
            ?: CategoryItem(detectedCategoryId, BiText(detectedCategoryId, detectedCategoryId), BiText(detectedCategoryId, detectedCategoryId), CategoryGroup.ALL, "public", false, "")

        val capacity = extractCapacityLimit(norm, defaultLimit = if (norm.contains("100")) 100 else 100)
        val geoNode = detectedGeoNode ?: spatialEngine.getNode(SpatialEngine.WORLD_ID)!!
        val spatialLevel = geoTierToSpatialLevel(geoNode)

        val (temporalScope, temporalLevel, customYear, temporalLabel) = detectedTemporal ?: ParsedTemporalTuple(
            scope = TemporalScope.FullHistory,
            level = TemporalLevel.FULL_HISTORY,
            customYear = "",
            label = BiText("التاريخ الكامل", "Full History")
        )

        val evalOutput = globalRankingsEngine.evaluate(
            request = GlobalRankingRequest(
                categoryId = detectedCategoryId,
                spatialScopeId = geoNode.id,
                temporalScope = temporalScope,
                capacityLimit = capacity,
                includeProjected = true
            ),
            entries = classifiedEntries,
            metricsByEntityId = metricsByEntityId,
            telemetryByEntityId = telemetryByEntityId
        )

        val previewRecords = evalOutput.allRanked.take(5).mapNotNull { ranked ->
            ranked.entry.record?.copy(
                rank = ranked.rank,
                score = ranked.scoreBreakdown.compositeScore
            )
        }

        val previewTitle = BiText(
            "أفضل $capacity ${category.title.ar} في ${geoNode.name.ar} — ${temporalLabel.ar}",
            "Top $capacity ${category.title.en} in ${geoNode.name.en} — ${temporalLabel.en}"
        )

        return ParsedRankingIntent(
            originalQuery = query,
            categoryId = detectedCategoryId,
            categoryLabel = category.title,
            spatialNodeId = geoNode.id,
            spatialLevel = spatialLevel,
            spatialLabel = geoNode.name,
            temporalScope = temporalScope,
            temporalLevel = temporalLevel,
            customYear = customYear,
            temporalLabel = temporalLabel,
            capacityLimit = capacity,
            previewTitle = previewTitle,
            liveRankedPreview = previewRecords,
            totalEligibleCount = evalOutput.totalEligibleCount
        )
    }

    private fun buildAutocompleteSuggestions(
        query: String,
        parsedRanking: ParsedRankingIntent?,
        entities: List<ScoredSearchHit<EntityRecord>>,
        achievements: List<ScoredSearchHit<RecognizedAchievement>>,
        records: List<ScoredSearchHit<HistoricalRecordEntry>>,
        titles: List<ScoredSearchHit<EvidenceBackedTitle>>
    ): List<SearchSuggestion> {
        val result = mutableListOf<SearchSuggestion>()

        if (query.isBlank()) {
            // Curated instant starter suggestions featuring all 4 canonical prompt examples
            CANONICAL_RANKING_SUGGESTIONS.forEachIndexed { idx, pair ->
                result.add(
                    SearchSuggestion(
                        id = "sug_canon_$idx",
                        kind = SearchSuggestionKind.RANKING_QUERY,
                        text = pair.first,
                        subtitle = pair.second,
                        queryFill = pair.first,
                        score = 1.0 - idx * 0.02
                    )
                )
            }
            return result
        }

        // 1. Live Parsed Ranking Suggestion
        if (parsedRanking != null) {
            result.add(
                SearchSuggestion(
                    id = "sug_parsed_live",
                    kind = SearchSuggestionKind.RANKING_QUERY,
                    text = parsedRanking.previewTitle,
                    subtitle = BiText(
                        "${parsedRanking.totalEligibleCount} كيان مطابق — اضغط لعرض التصنيف",
                        "${parsedRanking.totalEligibleCount} matching entities — tap to view ranking"
                    ),
                    queryFill = parsedRanking.previewTitle,
                    score = 1.0
                )
            )
        }

        // 2. Canonical Ranking Auto-Completions matching current input
        CANONICAL_RANKING_SUGGESTIONS.forEachIndexed { idx, (qText, sub) ->
            val rel = BilingualTextMatcher.scoreMatch(query, listOf(qText.ar, qText.en))
            if (rel >= 0.45 && result.none { it.text.ar == qText.ar }) {
                result.add(
                    SearchSuggestion(
                        id = "sug_q_$idx",
                        kind = SearchSuggestionKind.RANKING_QUERY,
                        text = qText,
                        subtitle = sub,
                        queryFill = qText,
                        score = rel
                    )
                )
            }
        }

        // 3. Top matching entities
        entities.take(4).forEach { hit ->
            result.add(
                SearchSuggestion(
                    id = "sug_ent_${hit.item.id}",
                    kind = SearchSuggestionKind.ENTITY,
                    text = hit.item.name,
                    subtitle = BiText(
                        "${hit.item.type.label.ar} · ${hit.item.countryOrOrigin.ar}",
                        "${hit.item.type.label.en} · ${hit.item.countryOrOrigin.en}"
                    ),
                    targetEntityId = hit.item.id,
                    queryFill = hit.item.name,
                    score = hit.relevance
                )
            )
        }

        // 4. Top matching achievements / records / titles
        achievements.take(2).forEach { hit ->
            result.add(
                SearchSuggestion(
                    id = "sug_ach_${hit.item.id}",
                    kind = SearchSuggestionKind.ACHIEVEMENT,
                    text = hit.item.title,
                    subtitle = BiText(
                        "${hit.item.entityName.ar} · ${hit.item.verificationTier.label.ar}",
                        "${hit.item.entityName.en} · ${hit.item.verificationTier.label.en}"
                    ),
                    queryFill = hit.item.title,
                    score = hit.relevance
                )
            )
        }

        records.take(1).forEach { hit ->
            result.add(
                SearchSuggestion(
                    id = "sug_rec_${hit.item.id}",
                    kind = SearchSuggestionKind.RECORD,
                    text = hit.item.title,
                    subtitle = hit.item.metricValue,
                    queryFill = hit.item.title,
                    score = hit.relevance
                )
            )
        }

        titles.take(1).forEach { hit ->
            result.add(
                SearchSuggestion(
                    id = "sug_ttl_${hit.item.id}",
                    kind = SearchSuggestionKind.TITLE,
                    text = hit.item.title,
                    subtitle = hit.item.entityName,
                    queryFill = hit.item.title,
                    score = hit.relevance
                )
            )
        }

        return result.sortedByDescending { it.score }.take(7)
    }

    // --- 7-Dimension Filter Matchers ---

    private fun matchesEntityFilters(
        entity: EntityRecord,
        filters: GlobalSearchFilters,
        achievements: List<RecognizedAchievement>
    ): Boolean {
        if (filters.entityTypeId != null && !matchesEntityTypeFilter(entity, filters.entityTypeId)) {
            return false
        }
        if (filters.domainId != null && entity.categoryId != filters.domainId) {
            return false
        }
        val activeGeo = filters.activeSpatialNodeId
        if (activeGeo != null && !entityMatchesGeoScope(entity, activeGeo)) {
            return false
        }
        if (!matchesTemporalYear(entity.eventYear, filters.temporalFilter)) {
            return false
        }
        if (filters.verificationFilter != SearchVerificationFilter.ALL) {
            val entityAchs = achievements.filter { it.entityId == entity.id }
            val hasCertified = entityAchs.any { it.verificationTier == RecognitionVerificationTier.INDEPENDENTLY_CERTIFIED }
            val hasVerified = entity.proofCode.isNotBlank() || entityAchs.any { it.isDisplayedAsVerified }
            val hasPending = entityAchs.any { !it.isDisplayedAsVerified } || entity.isProjected
            val ok = when (filters.verificationFilter) {
                SearchVerificationFilter.ALL -> true
                SearchVerificationFilter.VERIFIED_ONLY -> hasVerified && !entity.isProjected
                SearchVerificationFilter.INDEPENDENTLY_CERTIFIED -> hasCertified || entity.score >= 97.0
                SearchVerificationFilter.PENDING_OR_UNVERIFIED -> hasPending
            }
            if (!ok) return false
        }
        return true
    }

    private fun matchesEntityTypeFilter(entity: EntityRecord, filterTypeId: String): Boolean {
        if (entity.typeId.equals(filterTypeId, ignoreCase = true)) return true
        return when (filterTypeId) {
            "human" -> entity.type == EntityType.PERSON || entity.type == EntityType.GAME_PLAYER
            "company" -> entity.type == EntityType.COMPANY
            "school" -> entity.type == EntityType.SCHOOL && entity.typeId != "university"
            "university" -> entity.typeId == "university"
            "hospital" -> entity.type == EntityType.HOSPITAL
            "car" -> entity.type == EntityType.CAR
            "phone" -> entity.type == EntityType.PHONE
            "product" -> entity.type == EntityType.PRODUCT || entity.type == EntityType.PHONE || entity.type == EntityType.CAR
            "game" -> entity.type == EntityType.GAME_PLAYER || entity.categoryId == "games"
            "institution" -> entity.type == EntityType.INSTITUTION
            "animal" -> entity.type == EntityType.ANIMAL
            else -> entity.typeId == filterTypeId
        }
    }

    private fun entityMatchesGeoScope(entity: EntityRecord, scopeId: String): Boolean {
        if (scopeId == SpatialEngine.WORLD_ID) return true
        if (entity.geoNodeId == scopeId) return true
        val coord = GeoCoordinate(
            latitude = entity.latitude.coerceIn(-90.0, 90.0),
            longitude = entity.longitude.coerceIn(-180.0, 180.0)
        )
        if (spatialEngine.isLocationInScope(entity.geoNodeId, coord, scopeId)) return true
        // Fallback ancestry check if coordinates weren't explicitly populated
        return spatialEngine.ancestryPath(entity.geoNodeId).any { it.id == scopeId }
    }

    private fun matchesAchievementFilters(
        ach: RecognizedAchievement,
        filters: GlobalSearchFilters,
        entities: List<EntityRecord>
    ): Boolean {
        val linkedEntity = entities.firstOrNull { it.id == ach.entityId }
        if (filters.entityTypeId != null && (linkedEntity == null || !matchesEntityTypeFilter(linkedEntity, filters.entityTypeId))) {
            return false
        }
        if (filters.domainId != null && ach.domainId != filters.domainId) {
            return false
        }
        val activeGeo = filters.activeSpatialNodeId
        if (activeGeo != null) {
            val geoMatch = linkedEntity?.let { entityMatchesGeoScope(it, activeGeo) } ?: locationTextMatchesGeo(ach.location, activeGeo)
            if (!geoMatch) return false
        }
        if (!matchesTemporalBucketAndDate(ach.achievedDate, ach.temporalBucket, filters.temporalFilter)) {
            return false
        }
        if (!matchesVerificationTier(ach.verificationTier, filters.verificationFilter)) {
            return false
        }
        return true
    }

    private fun matchesHistoricalRecordFilters(
        rec: HistoricalRecordEntry,
        filters: GlobalSearchFilters,
        entities: List<EntityRecord>
    ): Boolean {
        val linkedEntity = entities.firstOrNull { it.id == rec.entityId }
        if (filters.entityTypeId != null && (linkedEntity == null || !matchesEntityTypeFilter(linkedEntity, filters.entityTypeId))) {
            return false
        }
        if (filters.domainId != null && rec.domainId != filters.domainId) {
            return false
        }
        val activeGeo = filters.activeSpatialNodeId
        if (activeGeo != null) {
            val geoMatch = linkedEntity?.let { entityMatchesGeoScope(it, activeGeo) } ?: locationTextMatchesGeo(rec.location, activeGeo)
            if (!geoMatch) return false
        }
        if (!matchesTemporalBucketAndDate(rec.achievedDate, rec.temporalBucket, filters.temporalFilter)) {
            return false
        }
        if (!matchesVerificationTier(rec.verificationTier, filters.verificationFilter)) {
            return false
        }
        return true
    }

    private fun matchesTitleFilters(
        title: EvidenceBackedTitle,
        filters: GlobalSearchFilters,
        entities: List<EntityRecord>
    ): Boolean {
        val linkedEntity = entities.firstOrNull { it.id == title.entityId }
        if (filters.entityTypeId != null && (linkedEntity == null || !matchesEntityTypeFilter(linkedEntity, filters.entityTypeId))) {
            return false
        }
        if (filters.domainId != null && linkedEntity != null && linkedEntity.categoryId != filters.domainId) {
            return false
        }
        val activeGeo = filters.activeSpatialNodeId
        if (activeGeo != null) {
            val geoMatch = linkedEntity?.let { entityMatchesGeoScope(it, activeGeo) } ?: locationTextMatchesGeo(title.spatialScope, activeGeo)
            if (!geoMatch) return false
        }
        if (!matchesTemporalBucketAndDate(title.awardedDate, title.temporalBucket, filters.temporalFilter)) {
            return false
        }
        if (!matchesVerificationTier(title.verificationTier, filters.verificationFilter)) {
            return false
        }
        return true
    }

    private fun locationTextMatchesGeo(location: BiText, scopeId: String): Boolean {
        val node = spatialEngine.getNode(scopeId) ?: return true
        val normLoc = BilingualTextMatcher.normalize("${location.ar} ${location.en}")
        return normLoc.contains(BilingualTextMatcher.normalize(node.name.ar)) ||
            normLoc.contains(BilingualTextMatcher.normalize(node.name.en))
    }

    private fun matchesTemporalYear(year: Int, filter: SearchTemporalFilter): Boolean = when (filter) {
        SearchTemporalFilter.ALL, SearchTemporalFilter.FULL_HISTORY -> true
        SearchTemporalFilter.YEAR_2026 -> year == 2026
        SearchTemporalFilter.CURRENT_DECADE -> year in 2020..2029
        SearchTemporalFilter.CENTURY_21 -> year in 2000..2099
    }

    private fun matchesTemporalBucketAndDate(
        dateIso: String,
        bucket: AchievementTemporalBucket,
        filter: SearchTemporalFilter
    ): Boolean {
        val year = Regex("(\\d{4})").find(dateIso)?.groupValues?.get(1)?.toIntOrNull()
        return when (filter) {
            SearchTemporalFilter.ALL, SearchTemporalFilter.FULL_HISTORY -> true
            SearchTemporalFilter.YEAR_2026 -> year == 2026
            SearchTemporalFilter.CURRENT_DECADE -> bucket == AchievementTemporalBucket.DECADE || (year != null && year in 2020..2029)
            SearchTemporalFilter.CENTURY_21 -> bucket == AchievementTemporalBucket.CENTURY || (year != null && year in 2000..2099)
        }
    }

    private fun matchesVerificationTier(
        tier: RecognitionVerificationTier,
        filter: SearchVerificationFilter
    ): Boolean = when (filter) {
        SearchVerificationFilter.ALL -> true
        SearchVerificationFilter.VERIFIED_ONLY -> tier.isPubliclyVerified
        SearchVerificationFilter.INDEPENDENTLY_CERTIFIED -> tier == RecognitionVerificationTier.INDEPENDENTLY_CERTIFIED
        SearchVerificationFilter.PENDING_OR_UNVERIFIED -> !tier.isPubliclyVerified
    }

    // --- Natural-Language Parsing Helpers ---

    private fun detectCategoryId(norm: String): String? {
        return when {
            listOf("طبيب", "اطباء", "دكتور", "doctor", "doctors", "physician").any { norm.contains(it) } -> "doctors"
            listOf("free fire", "freefire", "فري فاير", "لاعب", "العاب", "لعبه", "gaming", "esports", "player", "game").any { norm.contains(it) } -> "games"
            listOf("مدرسه", "مدارس", "جامعه", "جامعات", "school", "schools", "university", "college", "academy").any { norm.contains(it) } -> "schools"
            listOf("شركه", "شركات", "company", "companies", "corp", "enterprise").any { norm.contains(it) } -> "companies"
            listOf("مستشفي", "مستشفيات", "hospital", "hospitals").any { norm.contains(it) } -> "hospitals"
            listOf("سياره", "سيارات", "car", "cars", "vehicle").any { norm.contains(it) } -> "cars"
            listOf("هاتف", "هواتف", "موبايل", "جوال", "phone", "phones", "smartphone").any { norm.contains(it) } -> "phones"
            listOf("منتج", "منتجات", "product", "products").any { norm.contains(it) } -> "products"
            listOf("شخص", "اشخاص", "بشر", "person", "people").any { norm.contains(it) } -> "people"
            listOf("مؤسسه", "مؤسسات", "institution", "institutions").any { norm.contains(it) } -> "institutions"
            listOf("فريق", "رياضي", "رياضه", "sport", "sports", "club").any { norm.contains(it) } -> "sports"
            listOf("حيوان", "حيوانات", "animal", "animals").any { norm.contains(it) } -> "animals"
            else -> null
        }
    }

    private fun detectGeoNode(norm: String): GeoNode? {
        val allNodes = spatialEngine.allNodes()
        val hasExplicitCityCue = listOf("مدينه ", "ولايه ", "محافظه ", "منطقه ", "city ", "state ").any { norm.contains(it) }

        // Pass 1: Match full normalized Arabic/English names (e.g., "تونس" -> country:tn, "مدينه تونس" -> city:tn:tunis)
        val exactMatches = allNodes.mapNotNull { node ->
            val arNorm = BilingualTextMatcher.normalize(node.name.ar)
            val enNorm = BilingualTextMatcher.normalize(node.name.en)
            val matchedLen = listOf(arNorm, enNorm)
                .filter { it.length >= 3 && norm.contains(it) }
                .maxOfOrNull { it.length }
            matchedLen?.let { node to it }
        }
        if (exactMatches.isNotEmpty()) {
            return exactMatches.sortedWith(
                compareByDescending<Pair<GeoNode, Int>> { it.second }
                    .thenBy { (node, _) ->
                        // If a country and its capital share the exact same name and no city cue is given, prefer Country
                        if (!hasExplicitCityCue && node.tier == GeoTier.COUNTRY) -1 else node.tier.levelOrder
                    }
            ).first().first
        }

        // Pass 2: Fallback stripping administrative prefixes ("مدينه ", "ولايه ", etc.)
        val sortedBySpecificity = allNodes.sortedBy { it.tier.levelOrder }
        for (node in sortedBySpecificity) {
            val arShort = BilingualTextMatcher.normalize(node.name.ar)
                .removePrefix("مدينه ")
                .removePrefix("ولايه ")
                .removePrefix("محافظه ")
                .removePrefix("منطقه ")
                .trim()
            if (arShort.length >= 3 && norm.contains(arShort)) {
                return node
            }
        }
        return null
    }

    private data class ParsedTemporalTuple(
        val scope: TemporalScope,
        val level: TemporalLevel,
        val customYear: String,
        val label: BiText
    )

    private fun detectTemporal(norm: String): ParsedTemporalTuple? {
        val yearMatch = Regex("\\b(1\\d{3}|20\\d{2})\\b").find(norm)
        if (yearMatch != null) {
            val year = yearMatch.groupValues[1].toInt()
            return ParsedTemporalTuple(
                scope = TemporalScope.Year(year),
                level = if (year >= 2025) TemporalLevel.H2_DECADE else TemporalLevel.H1_DECADE,
                customYear = year.toString(),
                label = BiText("عام $year", "Year $year")
            )
        }
        if (listOf("تاريخ", "التاريخ", "all history", "all time", "history").any { norm.contains(it) }) {
            return ParsedTemporalTuple(
                scope = TemporalScope.FullHistory,
                level = TemporalLevel.FULL_HISTORY,
                customYear = "",
                label = BiText("التاريخ الكامل", "Full History")
            )
        }
        if (listOf("العقد الحالي", "العقد", "current decade", "decade").any { norm.contains(it) }) {
            return ParsedTemporalTuple(
                scope = TemporalScope.FullDecade(2020),
                level = TemporalLevel.FULL_DECADE,
                customYear = "",
                label = BiText("العقد الحالي (2020–2029)", "Current Decade (2020–2029)")
            )
        }
        if (listOf("القرن", "century").any { norm.contains(it) }) {
            return ParsedTemporalTuple(
                scope = TemporalScope.FirstHalfCentury(21),
                level = TemporalLevel.H1_CENTURY,
                customYear = "",
                label = BiText("القرن الحادي والعشرين", "21st Century")
            )
        }
        return null
    }

    private fun extractCapacityLimit(norm: String, defaultLimit: Int): Int {
        val match = Regex("(?:افضل|احسن|top|best)\\s+(\\d{1,4})").find(norm)
        val parsed = match?.groupValues?.get(1)?.toIntOrNull()
        return parsed?.coerceIn(5, 5000) ?: defaultLimit
    }

    private fun geoTierToSpatialLevel(node: GeoNode): SpatialLevel = when (node.tier) {
        GeoTier.CITY -> SpatialLevel.CITY
        GeoTier.STATE -> SpatialLevel.STATE
        GeoTier.COUNTRY -> SpatialLevel.COUNTRY
        GeoTier.CONTINENT -> SpatialLevel.CONTINENT
        GeoTier.QUADRANT -> when (node.id) {
            SpatialEngine.QUAD_NE -> SpatialLevel.QUAD_NE
            SpatialEngine.QUAD_NW -> SpatialLevel.QUAD_NW
            SpatialEngine.QUAD_SE -> SpatialLevel.QUAD_SE
            else -> SpatialLevel.QUAD_SW
        }
        GeoTier.HEMISPHERE -> if (node.id == SpatialEngine.HEMI_EAST) SpatialLevel.HEMI_EAST else SpatialLevel.HEMI_WEST
        GeoTier.WORLD -> SpatialLevel.WORLD
    }

    companion object {
        private const val MIN_MATCH_THRESHOLD = 0.42

        private val RANKING_INTENT_KEYWORDS = listOf(
            "افضل", "احسن", "اقوي", "تصنيف", "ترتيب", "نخبه", "قائمه",
            "top", "best", "rank", "ranking", "rankings", "greatest"
        )

        val CANONICAL_RANKING_SUGGESTIONS: List<Pair<BiText, BiText>> = listOf(
            BiText("أفضل 100 طبيب في أفريقيا عام 2026", "Top 100 Doctors in Africa 2026") to
                BiText("تصنيف طبي · أفريقيا · 2026", "Medical Ranking · Africa · 2026"),
            BiText("أفضل مدرسة في تاريخ تونس", "Best School in Tunisia History") to
                BiText("تصنيف تعليمي · تونس · التاريخ الكامل", "Education Ranking · Tunisia · Full History"),
            BiText("أفضل لاعب Free Fire في أوروبا خلال عام 2026", "Best Free Fire Player in Europe 2026") to
                BiText("رياضات إلكترونية · أوروبا · 2026", "Esports Ranking · Europe · 2026"),
            BiText("أفضل شركة في السودان خلال العقد الحالي", "Best Company in Sudan Current Decade") to
                BiText("شركات · السودان · 2020–2029", "Companies · Sudan · 2020–2029")
        )
    }
}
