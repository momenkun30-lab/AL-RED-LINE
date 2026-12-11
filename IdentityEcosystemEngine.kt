package com.example.engine

import com.example.model.BiText
import com.example.model.DomainCategory
import com.example.model.DomainExcellenceLevel
import com.example.model.DomainStanding
import com.example.model.IdentityBadge
import com.example.model.IdentityDomainDefinition
import com.example.model.IdentityDomainStatistics
import com.example.model.IdentityHistoryEvent
import com.example.model.IdentityHistoryEventType
import com.example.model.IdentityProfile
import com.example.model.IdentityRankingAward
import com.example.model.IdentitySpatialScope
import com.example.model.IdentityTemporalScope
import com.example.model.IdentityTitle
import com.example.model.IdentityTitlePeriodType
import com.example.model.MultiDomainFootprintOverview
import com.example.model.OverallIdentityEvaluation
import com.example.model.OverallIdentityStatusCode
import com.example.model.OverallStatusPillar
import com.example.model.SameDomainComparisonReport
import com.example.model.UserIdentityBundle
import com.example.model.VerifiedIdentityAchievement
import java.security.MessageDigest
import kotlin.math.min

/**
 * Extensible 17+ independent domain catalog + curated read-only multi-domain showcase identities
 * (such as SHADOW PLAYER) for instant inspection and same-domain comparison.
 */
object IdentityCatalog {

    val defaultDomains: List<IdentityDomainDefinition> = listOf(
        IdentityDomainDefinition(
            domainId = "sports",
            name = BiText("الرياضة", "Sports"),
            description = BiText("ألعاب القوى، كرة القدم، السباحة، والبطولات البدنية الرسمية.", "Athletics, football, swimming, and verified competitive sports."),
            iconKey = "sports",
            accentHex = "#F97316"
        ),
        IdentityDomainDefinition(
            domainId = "gaming",
            name = BiText("الألعاب والرياضات الإلكترونية", "Esports & Gaming"),
            description = BiText("بطولات الألعاب التنافسية والتصنيفات العالمية للرياضات الإلكترونية.", "Competitive esports tournaments and verified global gaming rankings."),
            iconKey = "gaming",
            accentHex = "#EF4444"
        ),
        IdentityDomainDefinition(
            domainId = "programming",
            name = BiText("البرمجة", "Programming"),
            description = BiText("الخوارزميات، هندسة البرمجيات، المسابقات البرمجية، والمصادر المفتوحة.", "Algorithms, software engineering, competitive coding, and open-source."),
            iconKey = "programming",
            accentHex = "#3B82F6"
        ),
        IdentityDomainDefinition(
            domainId = "technology",
            name = BiText("التقنية", "Technology"),
            description = BiText("الذكاء الاصطناعي، الأمن السيبراني، والأنظمة السحابية المتقدمة.", "Artificial intelligence, cybersecurity, and advanced computing systems."),
            iconKey = "technology",
            accentHex = "#06B6D4"
        ),
        IdentityDomainDefinition(
            domainId = "medicine",
            name = BiText("الطب", "Medicine"),
            description = BiText("الجراحة، الأبحاث السريرية، الصحة العامة، والابتكار الطبي الموثّق.", "Surgery, clinical research, public health, and audited medical breakthroughs."),
            iconKey = "medicine",
            accentHex = "#10B981"
        ),
        IdentityDomainDefinition(
            domainId = "engineering",
            name = BiText("الهندسة", "Engineering"),
            description = BiText("الهندسة المدنية، الميكانيكية، الكهربائية، وهندسة الطيران والطاقة.", "Civil, mechanical, electrical, aerospace, and energy engineering."),
            iconKey = "engineering",
            accentHex = "#F59E0B"
        ),
        IdentityDomainDefinition(
            domainId = "education",
            name = BiText("التعليم", "Education"),
            description = BiText("المبادرات التعليمية، التميز التربوي، والمناهج المعتمدة.", "Educational leadership, pedagogy excellence, and accredited curricula."),
            iconKey = "education",
            accentHex = "#6366F1"
        ),
        IdentityDomainDefinition(
            domainId = "sciences",
            name = BiText("العلوم", "Sciences"),
            description = BiText("الفيزياء، الكيمياء، الأحياء، الرياضيات، وأبحاث الفضاء.", "Physics, chemistry, biology, mathematics, and space research."),
            iconKey = "sciences",
            accentHex = "#8B5CF6"
        ),
        IdentityDomainDefinition(
            domainId = "business",
            name = BiText("الأعمال والاستثمار", "Business & Investment"),
            description = BiText("ريادة الأعمال، بناء الشركات، والاستثمار المؤسسي الموثّق.", "Entrepreneurship, venture leadership, and audited institutional impact."),
            iconKey = "business",
            accentHex = "#D4AF37"
        ),
        IdentityDomainDefinition(
            domainId = "arts",
            name = BiText("الفنون", "Arts"),
            description = BiText("الفنون التشكيلية، التصميم البصري، المسرح، والسينما.", "Fine arts, visual design, theater, and cinema."),
            iconKey = "arts",
            accentHex = "#EC4899"
        ),
        IdentityDomainDefinition(
            domainId = "music",
            name = BiText("الموسيقى", "Music"),
            description = BiText("التأليف الموسيقي، العزف، والإنتاج الصوتي المعتمد.", "Composition, performance, and recognized audio production."),
            iconKey = "music",
            accentHex = "#A855F7"
        ),
        IdentityDomainDefinition(
            domainId = "content_creation",
            name = BiText("صناعة المحتوى", "Content Creation"),
            description = BiText("الإنتاج الرقمي الهادف، الوثائقيات، والتأثير الإعلامي الموثّق.", "Digital documentaries, educational media, and audited creator impact."),
            iconKey = "content_creation",
            accentHex = "#F43F5E"
        ),
        IdentityDomainDefinition(
            domainId = "photography",
            name = BiText("التصوير", "Photography"),
            description = BiText("التصوير الصحفي، الوثائقي، الفوتوغرافي، والمعارض الدولية.", "Photojournalism, documentary photography, and international exhibitions."),
            iconKey = "photography",
            accentHex = "#14B8A6"
        ),
        IdentityDomainDefinition(
            domainId = "writing",
            name = BiText("الكتابة", "Writing"),
            description = BiText("الأدب، الرواية، الصحافة الاستقصائية، والتأليف المنشور.", "Literature, novels, investigative journalism, and published authorship."),
            iconKey = "writing",
            accentHex = "#EAB308"
        ),
        IdentityDomainDefinition(
            domainId = "inventions",
            name = BiText("الاختراعات", "Inventions"),
            description = BiText("براءات الاختراع المسجلة والابتكارات الصناعية الموثّقة.", "Registered patents and independently audited technological inventions."),
            iconKey = "inventions",
            accentHex = "#22D3EE"
        ),
        IdentityDomainDefinition(
            domainId = "professional",
            name = BiText("المجالات المهنية", "Professional"),
            description = BiText("التميز المهني والحرفي والاعتمادات التخصصية المعترف بها.", "Specialized professional excellence and accredited vocational leadership."),
            iconKey = "professional",
            accentHex = "#64748B"
        ),
        IdentityDomainDefinition(
            domainId = "academic",
            name = BiText("المجالات الأكاديمية", "Academic"),
            description = BiText("الأولمبيادات الجامعية، المنح البحثية، والتفوق الأكاديمي الموثّق.", "University olympiads, peer-reviewed scholarship, and academic honors."),
            iconKey = "academic",
            accentHex = "#38BDF8"
        )
    )

    val defaultCategories: List<DomainCategory> = listOf(
        DomainCategory("cat_freefire", "gaming", BiText("فري فاير", "Free Fire"), "cls_esports"),
        DomainCategory("cat_algorithms", "programming", BiText("الخوارزميات والأنظمة", "Algorithms & Systems"), "cls_tech"),
        DomainCategory("cat_athletics", "sports", BiText("ألعاب القوى والرياضة", "Athletics & Sports"), "cls_sports"),
        DomainCategory("cat_documentary_photo", "photography", BiText("التصوير الوثائقي", "Documentary Photography"), "cls_arts"),
        DomainCategory("cat_clinical_med", "medicine", BiText("الأبحاث السريرية", "Clinical Research"), "cls_medicine"),
        DomainCategory("cat_clean_energy", "engineering", BiText("هندسة الطاقة النظيفة", "Clean Energy Engineering"), "cls_engineering"),
        DomainCategory("cat_physics", "sciences", BiText("الفيزياء التطبيقية", "Applied Physics"), "cls_science")
    )

    fun domainById(domainId: String, extraDomains: List<IdentityDomainDefinition> = emptyList()): IdentityDomainDefinition {
        return (defaultDomains + extraDomains).firstOrNull { it.domainId == domainId }
            ?: IdentityDomainDefinition(
                domainId = domainId,
                name = BiText(domainId, domainId.replaceFirstChar { it.uppercase() }),
                description = BiText("مجال مستقل قابل للتوسع", "Extensible independent domain"),
                iconKey = "professional",
                accentHex = "#DC2626"
            )
    }

    /**
     * Curated read-only multi-domain showcase identities so any user (even a brand-new user
     * whose own identity is authentically Incomplete) can inspect multi-domain isolation,
     * click titles to jump to live rankings, and run Same-Domain Comparisons.
     */
    fun curatedShowcaseBundles(): List<UserIdentityBundle> {
        val shadowUserId = "showcase_shadow_player"
        val shadowBaseProfile = IdentityProfile(
            userId = shadowUserId,
            identityNumber = "ARL-ID-2026-SHDW",
            displayName = "SHADOW PLAYER",
            username = "shadow_player",
            bio = "Multi-domain AL RED LINE showcase profile demonstrating strictly isolated per-domain standings.",
            identityCreatedAtMs = 1736985600000L, // Jan 2025
            accountVerified = true,
            personIdentityVerified = true,
            showPrimaryTitleGlobally = true,
            qrVerificationHash = IdentityNumberGenerator.verificationHash("ARL-ID-2026-SHDW", shadowUserId),
            isReferenceShowcase = true
        )
        val shadowAchievements = listOf(
            VerifiedIdentityAchievement(
                achievementId = "ach_shdw_ff_2026",
                userId = shadowUserId,
                domainId = "gaming",
                categoryId = "cat_freefire",
                title = BiText("بطل عالمي في Free Fire 2026", "World Champion in Free Fire 2026"),
                rankingId = "cls_esports",
                rankPosition = 1,
                spatialScope = IdentitySpatialScope.WORLD,
                spatialLabel = "World",
                temporalScope = IdentityTemporalScope.YEAR,
                temporalLabel = "2026",
                achievedDateIso = "2026-08-19",
                evidenceDocs = listOf("https://esports.alredline.org/records/ff-world-2026"),
                independentSources = listOf("Global Esports Audit Board", "FF World Series Official Ledger"),
                approvingAuthority = "AL RED LINE Global Verification Council",
                reliabilityScore = 98,
                createdAtMs = 1787100000000L
            ),
            VerifiedIdentityAchievement(
                achievementId = "ach_shdw_ff_2025",
                userId = shadowUserId,
                domainId = "gaming",
                categoryId = "cat_freefire",
                title = BiText("بطل موسم 2025 في Free Fire", "2025 Free Fire World Series Finalist #1"),
                rankingId = "cls_esports",
                rankPosition = 1,
                spatialScope = IdentitySpatialScope.WORLD,
                spatialLabel = "World",
                temporalScope = IdentityTemporalScope.YEAR,
                temporalLabel = "2025",
                achievedDateIso = "2025-11-10",
                evidenceDocs = listOf("https://esports.alredline.org/records/ff-world-2025"),
                independentSources = listOf("Global Esports Audit Board"),
                approvingAuthority = "AL RED LINE Global Verification Council",
                reliabilityScore = 96,
                createdAtMs = 1762732800000L
            ),
            VerifiedIdentityAchievement(
                achievementId = "ach_shdw_prog_sd_2026",
                userId = shadowUserId,
                domainId = "programming",
                categoryId = "cat_algorithms",
                title = BiText("من أفضل 10 مبرمجين في السودان", "Top 10 Programmers in Sudan"),
                rankingId = "cls_tech",
                rankPosition = 6,
                spatialScope = IdentitySpatialScope.COUNTRY,
                spatialLabel = "Sudan",
                temporalScope = IdentityTemporalScope.YEAR,
                temporalLabel = "2026",
                achievedDateIso = "2026-05-14",
                evidenceDocs = listOf("https://icpc.alredline.org/sudan-2026/rank-6"),
                independentSources = listOf("Sudan National Programming Council", "ACPC Regional Archive"),
                approvingAuthority = "AL RED LINE Technical Audit Board",
                reliabilityScore = 94,
                createdAtMs = 1778716800000L
            ),
            VerifiedIdentityAchievement(
                achievementId = "ach_shdw_sports_af_2026",
                userId = shadowUserId,
                domainId = "sports",
                categoryId = "cat_athletics",
                title = BiText("من أفضل 100 رياضي في أفريقيا", "Top 100 Athletes in Africa"),
                rankingId = "cls_sports",
                rankPosition = 42,
                spatialScope = IdentitySpatialScope.CONTINENT,
                spatialLabel = "Africa",
                temporalScope = IdentityTemporalScope.YEAR,
                temporalLabel = "2026",
                achievedDateIso = "2026-04-02",
                evidenceDocs = listOf("https://athletics.alredline.org/africa-top100-2026"),
                independentSources = listOf("African Athletics Confederation"),
                approvingAuthority = "AL RED LINE Sports Verification Panel",
                reliabilityScore = 91,
                createdAtMs = 1775088000000L
            ),
            VerifiedIdentityAchievement(
                achievementId = "ach_shdw_photo_local_2026",
                userId = shadowUserId,
                domainId = "photography",
                categoryId = "cat_documentary_photo",
                title = BiText("صاحب إنجاز محلي في التصوير الوثائقي — الخرطوم", "Local Documentary Photography Honoree — Khartoum"),
                rankingId = "cls_arts",
                rankPosition = 3,
                spatialScope = IdentitySpatialScope.CITY,
                spatialLabel = "Khartoum",
                temporalScope = IdentityTemporalScope.YEAR,
                temporalLabel = "2026",
                achievedDateIso = "2026-02-20",
                evidenceDocs = listOf("https://arts.alredline.org/khartoum-photo-2026"),
                independentSources = listOf("Khartoum Visual Arts Guild"),
                approvingAuthority = "AL RED LINE Cultural Audit Panel",
                reliabilityScore = 88,
                createdAtMs = 1771545600000L
            )
        )
        val shadowTitles = listOf(
            IdentityTitle(
                titleId = "ttl_shdw_ff_2026",
                userId = shadowUserId,
                domainId = "gaming",
                achievementId = "ach_shdw_ff_2026",
                rankingId = "cls_esports",
                rankPosition = 1,
                label = BiText("بطل عالمي في Free Fire", "World Champion in Free Fire"),
                periodType = IdentityTitlePeriodType.GLOBAL,
                spatialScope = IdentitySpatialScope.WORLD,
                spatialLabel = "World",
                temporalLabel = "2026",
                earnedDateIso = "2026-08-19",
                approvingAuthority = "AL RED LINE Global Verification Council",
                evidenceDocs = listOf("https://esports.alredline.org/records/ff-world-2026"),
                isCurrent = true,
                createdAtMs = 1787100000000L
            ),
            IdentityTitle(
                titleId = "ttl_shdw_ff_2025_hist",
                userId = shadowUserId,
                domainId = "gaming",
                achievementId = "ach_shdw_ff_2025",
                rankingId = "cls_esports",
                rankPosition = 1,
                label = BiText("بطل العالم التاريخي في Free Fire (2025)", "Historical Free Fire World Champion (2025)"),
                periodType = IdentityTitlePeriodType.HISTORICAL,
                spatialScope = IdentitySpatialScope.WORLD,
                spatialLabel = "World",
                temporalLabel = "2025",
                earnedDateIso = "2025-11-10",
                approvingAuthority = "AL RED LINE Global Verification Council",
                evidenceDocs = listOf("https://esports.alredline.org/records/ff-world-2025"),
                isCurrent = false,
                createdAtMs = 1762732800000L
            ),
            IdentityTitle(
                titleId = "ttl_shdw_prog_sd_2026",
                userId = shadowUserId,
                domainId = "programming",
                achievementId = "ach_shdw_prog_sd_2026",
                rankingId = "cls_tech",
                rankPosition = 6,
                label = BiText("أفضل 10 مبرمجين في السودان", "Top 10 Programmers in Sudan"),
                periodType = IdentityTitlePeriodType.ANNUAL,
                spatialScope = IdentitySpatialScope.COUNTRY,
                spatialLabel = "Sudan",
                temporalLabel = "2026",
                earnedDateIso = "2026-05-14",
                approvingAuthority = "AL RED LINE Technical Audit Board",
                evidenceDocs = listOf("https://icpc.alredline.org/sudan-2026/rank-6"),
                isCurrent = true,
                createdAtMs = 1778716800000L
            ),
            IdentityTitle(
                titleId = "ttl_shdw_sports_af_2026",
                userId = shadowUserId,
                domainId = "sports",
                achievementId = "ach_shdw_sports_af_2026",
                rankingId = "cls_sports",
                rankPosition = 42,
                label = BiText("أفضل 100 رياضي في أفريقيا", "Top 100 Athletes in Africa"),
                periodType = IdentityTitlePeriodType.CONTINENTAL,
                spatialScope = IdentitySpatialScope.CONTINENT,
                spatialLabel = "Africa",
                temporalLabel = "2026",
                earnedDateIso = "2026-04-02",
                approvingAuthority = "AL RED LINE Sports Verification Panel",
                evidenceDocs = listOf("https://athletics.alredline.org/africa-top100-2026"),
                isCurrent = true,
                createdAtMs = 1775088000000L
            ),
            IdentityTitle(
                titleId = "ttl_shdw_photo_local_2026",
                userId = shadowUserId,
                domainId = "photography",
                achievementId = "ach_shdw_photo_local_2026",
                rankingId = "cls_arts",
                rankPosition = 3,
                label = BiText("إنجاز محلي في التصوير — الخرطوم", "Local Photography Achievement — Khartoum"),
                periodType = IdentityTitlePeriodType.CURRENT,
                spatialScope = IdentitySpatialScope.CITY,
                spatialLabel = "Khartoum",
                temporalLabel = "2026",
                earnedDateIso = "2026-02-20",
                approvingAuthority = "AL RED LINE Cultural Audit Panel",
                evidenceDocs = listOf("https://arts.alredline.org/khartoum-photo-2026"),
                isCurrent = true,
                createdAtMs = 1771545600000L
            )
        )
        val shadowAwards = listOf(
            IdentityRankingAward("aw_shdw_1", shadowUserId, "gaming", "cls_esports", "Global Esports Championship 2026", 1, IdentitySpatialScope.WORLD, "2026", "ttl_shdw_ff_2026", "AL RED LINE Verification Council", 1787100000000L),
            IdentityRankingAward("aw_shdw_2", shadowUserId, "programming", "cls_tech", "Sudan National Programming Ledger 2026", 6, IdentitySpatialScope.COUNTRY, "2026", "ttl_shdw_prog_sd_2026", "AL RED LINE Technical Audit Board", 1778716800000L),
            IdentityRankingAward("aw_shdw_3", shadowUserId, "sports", "cls_sports", "Africa Continental Athletics Top 100", 42, IdentitySpatialScope.CONTINENT, "2026", "ttl_shdw_sports_af_2026", "AL RED LINE Sports Verification Panel", 1775088000000L)
        )
        val shadowHistory = listOf(
            IdentityHistoryEvent("ev_shdw_1", shadowUserId, "", IdentityHistoryEventType.IDENTITY_CREATED, BiText("تم إنشاء بطاقة الهوية الرقمية ARL-ID-2026-SHDW", "Digital Identity ARL-ID-2026-SHDW issued"), "ARL-ID-2026-SHDW", "system", 1736985600000L),
            IdentityHistoryEvent("ev_shdw_2", shadowUserId, "gaming", IdentityHistoryEventType.TITLE_ARCHIVED_HISTORICAL, BiText("حفظ لقب 2025 كـ لقب تاريخي بعد تحديث تصنيف 2026", "Preserved 2025 title as Historical upon 2026 ranking refresh"), "ttl_shdw_ff_2025_hist", "system", 1787100000000L),
            IdentityHistoryEvent("ev_shdw_3", shadowUserId, "gaming", IdentityHistoryEventType.TITLE_GRANTED, BiText("اعتماد لقب بطل عالمي في Free Fire (2026)", "Endorsed World Champion in Free Fire (2026)"), "ttl_shdw_ff_2026", "system", 1787100050000L)
        )

        // Second showcase: DR. SALMA AL-NOOR (Medicine Continental + Sciences Global + Academic National)
        val salmaId = "showcase_dr_salma"
        val salmaBase = IdentityProfile(
            userId = salmaId,
            identityNumber = "ARL-ID-2026-SLMA",
            displayName = "DR. SALMA AL-NOOR",
            username = "dr_salma_noor",
            bio = "Clinical researcher & applied physicist demonstrating scientific multi-domain distinction.",
            identityCreatedAtMs = 1738368000000L,
            accountVerified = true,
            personIdentityVerified = true,
            showPrimaryTitleGlobally = true,
            qrVerificationHash = IdentityNumberGenerator.verificationHash("ARL-ID-2026-SLMA", salmaId),
            isReferenceShowcase = true
        )
        val salmaAchievements = listOf(
            VerifiedIdentityAchievement(
                achievementId = "ach_slma_sci_2026",
                userId = salmaId,
                domainId = "sciences",
                categoryId = "cat_physics",
                title = BiText("جائزة البحث العلمي العالمي — الفيزياء الطبية", "Global Scientific Research Laureate — Medical Physics"),
                rankingId = "cls_science",
                rankPosition = 2,
                spatialScope = IdentitySpatialScope.WORLD,
                spatialLabel = "World",
                temporalScope = IdentityTemporalScope.DECADE,
                temporalLabel = "2020–2029",
                achievedDateIso = "2026-06-11",
                evidenceDocs = listOf("https://science.alredline.org/laureates/salma-2026"),
                independentSources = listOf("International Medical Physics Society", "Peer-Reviewed Journal Index"),
                approvingAuthority = "AL RED LINE Scientific Review Board",
                reliabilityScore = 99,
                createdAtMs = 1781136000000L
            ),
            VerifiedIdentityAchievement(
                achievementId = "ach_slma_med_2026",
                userId = salmaId,
                domainId = "medicine",
                categoryId = "cat_clinical_med",
                title = BiText("أفضل 20 باحثاً طبياً في أفريقيا والشرق الأوسط", "Top 20 Clinical Researchers in Africa & MENA"),
                rankingId = "cls_medicine",
                rankPosition = 5,
                spatialScope = IdentitySpatialScope.CONTINENT,
                spatialLabel = "Africa",
                temporalScope = IdentityTemporalScope.YEAR,
                temporalLabel = "2026",
                achievedDateIso = "2026-03-18",
                evidenceDocs = listOf("https://medicine.alredline.org/africa-2026/salma"),
                independentSources = listOf("Continental Medical Board"),
                approvingAuthority = "AL RED LINE Medical Verification Council",
                reliabilityScore = 97,
                createdAtMs = 1773792000000L
            )
        )
        val salmaTitles = listOf(
            IdentityTitle(
                titleId = "ttl_slma_sci_2026",
                userId = salmaId,
                domainId = "sciences",
                achievementId = "ach_slma_sci_2026",
                rankingId = "cls_science",
                rankPosition = 2,
                label = BiText("المرتبة #2 عالمياً في الفيزياء الطبية", "World #2 in Medical Physics"),
                periodType = IdentityTitlePeriodType.GLOBAL,
                spatialScope = IdentitySpatialScope.WORLD,
                spatialLabel = "World",
                temporalLabel = "2020–2029",
                earnedDateIso = "2026-06-11",
                approvingAuthority = "AL RED LINE Scientific Review Board",
                evidenceDocs = listOf("https://science.alredline.org/laureates/salma-2026"),
                isCurrent = true,
                createdAtMs = 1781136000000L
            ),
            IdentityTitle(
                titleId = "ttl_slma_med_2026",
                userId = salmaId,
                domainId = "medicine",
                achievementId = "ach_slma_med_2026",
                rankingId = "cls_medicine",
                rankPosition = 5,
                label = BiText("أفضل 20 باحثاً طبياً قارياً", "Continental Top 20 Medical Researcher"),
                periodType = IdentityTitlePeriodType.CONTINENTAL,
                spatialScope = IdentitySpatialScope.CONTINENT,
                spatialLabel = "Africa",
                temporalLabel = "2026",
                earnedDateIso = "2026-03-18",
                approvingAuthority = "AL RED LINE Medical Verification Council",
                evidenceDocs = listOf("https://medicine.alredline.org/africa-2026/salma"),
                isCurrent = true,
                createdAtMs = 1773792000000L
            )
        )

        // Third showcase: ENG. TARIQ AL-ZAHRANI (Programming Global + Engineering Continental + Gaming National — shares Programming & Gaming with SHADOW PLAYER!)
        val tariqId = "showcase_eng_tariq"
        val tariqBase = IdentityProfile(
            userId = tariqId,
            identityNumber = "ARL-ID-2026-TRQZ",
            displayName = "ENG. TARIQ AL-ZAHRANI",
            username = "tariq_zahrani",
            bio = "Distributed systems architect & energy engineer for fair same-domain comparison.",
            identityCreatedAtMs = 1739577600000L,
            accountVerified = true,
            personIdentityVerified = true,
            showPrimaryTitleGlobally = true,
            qrVerificationHash = IdentityNumberGenerator.verificationHash("ARL-ID-2026-TRQZ", tariqId),
            isReferenceShowcase = true
        )
        val tariqAchievements = listOf(
            VerifiedIdentityAchievement(
                achievementId = "ach_trq_prog_2026",
                userId = tariqId,
                domainId = "programming",
                categoryId = "cat_algorithms",
                title = BiText("المرتبة #3 عالمياً في هندسة الأنظمة الموزعة", "Global #3 in Distributed Systems Engineering"),
                rankingId = "cls_tech",
                rankPosition = 3,
                spatialScope = IdentitySpatialScope.WORLD,
                spatialLabel = "World",
                temporalScope = IdentityTemporalScope.YEAR,
                temporalLabel = "2026",
                achievedDateIso = "2026-07-05",
                evidenceDocs = listOf("https://tech.alredline.org/systems-2026/rank-3"),
                independentSources = listOf("Open Systems Consortium", "ICPC Alumni Verification"),
                approvingAuthority = "AL RED LINE Technical Audit Board",
                reliabilityScore = 96,
                createdAtMs = 1783209600000L
            ),
            VerifiedIdentityAchievement(
                achievementId = "ach_trq_eng_2026",
                userId = tariqId,
                domainId = "engineering",
                categoryId = "cat_clean_energy",
                title = BiText("وسام التميز القاري في هندسة الطاقة النظيفة", "Continental Distinction in Clean Energy Engineering"),
                rankingId = "cls_engineering",
                rankPosition = 4,
                spatialScope = IdentitySpatialScope.CONTINENT,
                spatialLabel = "Asia",
                temporalScope = IdentityTemporalScope.YEAR,
                temporalLabel = "2026",
                achievedDateIso = "2026-01-28",
                evidenceDocs = listOf("https://eng.alredline.org/asia-clean-2026/tariq"),
                independentSources = listOf("Asian Energy Engineering Council"),
                approvingAuthority = "AL RED LINE Engineering Board",
                reliabilityScore = 95,
                createdAtMs = 1769558400000L
            ),
            VerifiedIdentityAchievement(
                achievementId = "ach_trq_gaming_2026",
                userId = tariqId,
                domainId = "gaming",
                categoryId = "cat_freefire",
                title = BiText("المرتبة #8 وطنياً في الرياضات الإلكترونية", "National #8 in Competitive Esports"),
                rankingId = "cls_esports",
                rankPosition = 8,
                spatialScope = IdentitySpatialScope.COUNTRY,
                spatialLabel = "Saudi Arabia",
                temporalScope = IdentityTemporalScope.YEAR,
                temporalLabel = "2026",
                achievedDateIso = "2026-05-01",
                evidenceDocs = listOf("https://esports.alredline.org/sa-2026/rank-8"),
                independentSources = listOf("National Esports League"),
                approvingAuthority = "AL RED LINE Sports Verification Panel",
                reliabilityScore = 90,
                createdAtMs = 1777593600000L
            )
        )
        val tariqTitles = listOf(
            IdentityTitle(
                titleId = "ttl_trq_prog_2026",
                userId = tariqId,
                domainId = "programming",
                achievementId = "ach_trq_prog_2026",
                rankingId = "cls_tech",
                rankPosition = 3,
                label = BiText("المرتبة #3 عالمياً في البرمجة والأنظمة", "Global #3 in Systems Programming"),
                periodType = IdentityTitlePeriodType.GLOBAL,
                spatialScope = IdentitySpatialScope.WORLD,
                spatialLabel = "World",
                temporalLabel = "2026",
                earnedDateIso = "2026-07-05",
                approvingAuthority = "AL RED LINE Technical Audit Board",
                evidenceDocs = listOf("https://tech.alredline.org/systems-2026/rank-3"),
                isCurrent = true,
                createdAtMs = 1783209600000L
            ),
            IdentityTitle(
                titleId = "ttl_trq_eng_2026",
                userId = tariqId,
                domainId = "engineering",
                achievementId = "ach_trq_eng_2026",
                rankingId = "cls_engineering",
                rankPosition = 4,
                label = BiText("متميز قارياً في هندسة الطاقة النظيفة", "Continental Clean Energy Laureate"),
                periodType = IdentityTitlePeriodType.CONTINENTAL,
                spatialScope = IdentitySpatialScope.CONTINENT,
                spatialLabel = "Asia",
                temporalLabel = "2026",
                earnedDateIso = "2026-01-28",
                approvingAuthority = "AL RED LINE Engineering Board",
                evidenceDocs = listOf("https://eng.alredline.org/asia-clean-2026/tariq"),
                isCurrent = true,
                createdAtMs = 1769558400000L
            ),
            IdentityTitle(
                titleId = "ttl_trq_gaming_2026",
                userId = tariqId,
                domainId = "gaming",
                achievementId = "ach_trq_gaming_2026",
                rankingId = "cls_esports",
                rankPosition = 8,
                label = BiText("أفضل 10 لاعبين وطنياً", "National Top 10 Esports Player"),
                periodType = IdentityTitlePeriodType.ANNUAL,
                spatialScope = IdentitySpatialScope.COUNTRY,
                spatialLabel = "Saudi Arabia",
                temporalLabel = "2026",
                earnedDateIso = "2026-05-01",
                approvingAuthority = "AL RED LINE Sports Verification Panel",
                evidenceDocs = listOf("https://esports.alredline.org/sa-2026/rank-8"),
                isCurrent = true,
                createdAtMs = 1777593600000L
            )
        )

        return listOf(
            MultiDomainLevelEvaluator.assembleBundle(shadowBaseProfile, shadowAchievements, shadowTitles, shadowAwards, shadowHistory),
            MultiDomainLevelEvaluator.assembleBundle(salmaBase, salmaAchievements, salmaTitles, emptyList(), emptyList()),
            MultiDomainLevelEvaluator.assembleBundle(tariqBase, tariqAchievements, tariqTitles, emptyList(), emptyList())
        )
    }
}

/**
 * Generates deterministic, unique, non-repeating ARL-ID numbers and verification fingerprints.
 */
object IdentityNumberGenerator {

    fun generateIdentityNumber(userId: String, year: Int = 2026): String {
        val digest = sha256Hex("AL_RED_LINE_ID::$userId").uppercase()
        val blockA = digest.substring(0, 4)
        val blockB = digest.substring(4, 8)
        return "ARL-ID-$year-$blockA-$blockB"
    }

    fun verificationHash(identityNumber: String, userId: String): String {
        return "sha256:" + sha256Hex("$identityNumber::$userId::AL_RED_LINE_V1").take(24)
    }

    fun qrPayload(profile: IdentityProfile): String {
        return "alredline://verify/${profile.identityNumber}?u=${profile.username}&sig=${profile.qrVerificationHash.removePrefix("sha256:")}"
    }

    private fun sha256Hex(input: String): String {
        val bytes = MessageDigest.getInstance("SHA-256").digest(input.toByteArray(Charsets.UTF_8))
        return bytes.joinToString("") { "%02x".format(it) }
    }
}

/**
 * Strictly isolated per-domain level evaluator (Section 3) + overall multi-factor evaluator (Section 4).
 *
 * INVARIANTS:
 * 1. Domain levels are computed EXCLUSIVELY from non-revoked verified achievements inside THAT domainId.
 *    Achievements in Gaming have ZERO effect on Programming, Medicine, Photography, or any other domain.
 * 2. Levels are NON-SEQUENTIAL: a single verified Global achievement immediately grants GLOBAL_ACHIEVER
 *    without requiring prior LOCAL_ACHIEVER or NATIONAL_ACHIEVER records.
 * 3. Overall Identity Status uses 6 transparent pillars — NEVER a single simplistic numeric sum —
 *    and explicitly reports INCOMPLETE when 0 verified achievements exist.
 */
object MultiDomainLevelEvaluator {

    fun evaluateSingleDomainLevel(
        domainAchievements: List<VerifiedIdentityAchievement>,
        domainTitles: List<IdentityTitle>
    ): DomainExcellenceLevel? {
        val active = domainAchievements.filter { !it.revoked }
        if (active.isEmpty()) return null

        val activeTitles = domainTitles.filter { !it.revoked }
        val hasHistoricalEra = active.any {
            it.temporalScope == IdentityTemporalScope.FULL_HISTORY ||
                it.temporalScope == IdentityTemporalScope.CENTURY
        }
        val hasLifetimeOrMultiYearGlobal = activeTitles.any { it.periodType == IdentityTitlePeriodType.LIFETIME } ||
            (active.count { it.spatialScope == IdentitySpatialScope.WORLD && it.rankPosition <= 3 } >= 2 &&
                active.map { it.temporalLabel }.distinct().size >= 2)

        if (hasHistoricalEra || hasLifetimeOrMultiYearGlobal) {
            return DomainExcellenceLevel.HISTORICAL_ICON
        }
        if (active.any { it.spatialScope == IdentitySpatialScope.WORLD }) {
            return DomainExcellenceLevel.GLOBAL_ACHIEVER
        }
        if (active.any { it.spatialScope == IdentitySpatialScope.CONTINENT }) {
            return DomainExcellenceLevel.CONTINENTAL_ACHIEVER
        }
        if (active.any { it.spatialScope == IdentitySpatialScope.COUNTRY }) {
            return DomainExcellenceLevel.NATIONAL_ACHIEVER
        }
        return DomainExcellenceLevel.LOCAL_ACHIEVER
    }

    fun evaluateOverallIdentity(
        achievements: List<VerifiedIdentityAchievement>,
        titles: List<IdentityTitle>,
        standings: List<DomainStanding>
    ): OverallIdentityEvaluation {
        val activeAchievements = achievements.filter { !it.revoked }
        val activeTitles = titles.filter { !it.revoked }

        if (activeAchievements.isEmpty() || standings.isEmpty()) {
            return OverallIdentityEvaluation(
                statusCode = OverallIdentityStatusCode.INCOMPLETE,
                statusLabel = OverallIdentityStatusCode.INCOMPLETE.label,
                explanation = OverallIdentityStatusCode.INCOMPLETE.summary,
                isIncomplete = true,
                pillars = listOf(
                    OverallStatusPillar("domains", BiText("عدد المجالات الموثّقة", "Active Verified Domains"), BiText("0 مجالات نشطة", "0 active domains"), 0f),
                    OverallStatusPillar("significance", BiText("أهمية الإنجازات", "Achievement Significance"), BiText("بانتظار أول إنجاز موثّق", "Awaiting first verified achievement"), 0f),
                    OverallStatusPillar("spatial", BiText("الاتساع المكاني", "Spatial Breadth"), BiText("غير متاح بعد", "Not yet established"), 0f),
                    OverallStatusPillar("reliability", BiText("موثوقية الأدلة", "Evidence Reliability"), BiText("لا توجد وثائق مدقّقة بعد", "No audited proof documents yet"), 0f),
                    OverallStatusPillar("continuity", BiText("الاستمرارية التاريخية", "Historical Continuity"), BiText("0 سنوات نشاط موثّقة", "0 verified years"), 0f),
                    OverallStatusPillar("mastery", BiText("قوة التميز لكل مجال", "Per-Domain Mastery"), BiText("مستقل لكل مجال عند الاعتماد", "Evaluated independently per domain"), 0f)
                )
            )
        }

        val activeDomainsCount = standings.size
        val distinctScopes = activeAchievements.map { it.spatialScope }.distinct()
        val highestScope = distinctScopes.maxByOrNull { it.weight } ?: IdentitySpatialScope.CITY
        val avgReliability = activeAchievements.map { it.reliabilityScore }.average().toInt()
        val distinctYears = activeAchievements.map { it.achievedDateIso.take(4) }.distinct().size
        val hasHistoricalIcon = standings.any { it.level == DomainExcellenceLevel.HISTORICAL_ICON }
        val hasGlobalDomain = standings.any {
            it.level == DomainExcellenceLevel.GLOBAL_ACHIEVER || it.level == DomainExcellenceLevel.HISTORICAL_ICON
        }
        val top10Count = activeAchievements.count { it.rankPosition <= 10 }
        val historicalTitlesCount = activeTitles.count { !it.isCurrent || it.periodType == IdentityTitlePeriodType.HISTORICAL }

        val statusCode = when {
            hasHistoricalIcon && (activeDomainsCount >= 2 || distinctYears >= 2 || historicalTitlesCount >= 1) ->
                OverallIdentityStatusCode.HISTORIC_FIGURE
            hasGlobalDomain && (activeDomainsCount >= 2 || top10Count >= 2) && avgReliability >= 85 ->
                OverallIdentityStatusCode.DISTINGUISHED_GLOBAL
            activeDomainsCount >= 2 || standings.any { it.level.tierWeight >= DomainExcellenceLevel.CONTINENTAL_ACHIEVER.tierWeight } ->
                OverallIdentityStatusCode.ESTABLISHED_MULTI_DOMAIN
            else ->
                OverallIdentityStatusCode.EMERGING_SPECIALIST
        }

        val pillars = listOf(
            OverallStatusPillar(
                key = "domains",
                title = BiText("عدد المجالات الموثّقة", "Active Verified Domains"),
                detail = BiText("$activeDomainsCount مجالات مستقلة نشطة", "$activeDomainsCount active independent domains"),
                strengthFraction = min(1f, activeDomainsCount / 4f)
            ),
            OverallStatusPillar(
                key = "significance",
                title = BiText("أهمية الإنجازات والمراكز", "Achievement Significance"),
                detail = BiText("${activeAchievements.size} إنجازات موثّقة ($top10Count ضمن أفضل 10)", "${activeAchievements.size} verified ($top10Count Top-10 ranks)"),
                strengthFraction = min(1f, (activeAchievements.size * 0.2f) + (top10Count * 0.15f))
            ),
            OverallStatusPillar(
                key = "spatial",
                title = BiText("الاتساع المكاني", "Spatial Breadth"),
                detail = BiText("أعلى نطاق: ${highestScope.label.ar} (${distinctScopes.size} مستويات)", "Highest scope: ${highestScope.label.en} (${distinctScopes.size} levels)"),
                strengthFraction = highestScope.weight / 4f
            ),
            OverallStatusPillar(
                key = "reliability",
                title = BiText("موثوقية الأدلة والمصادر", "Evidence Reliability"),
                detail = BiText("متوسط موثوقية التدقيق $avgReliability%", "Audit reliability average: $avgReliability%"),
                strengthFraction = avgReliability / 100f
            ),
            OverallStatusPillar(
                key = "continuity",
                title = BiText("الاستمرارية التاريخية", "Historical Continuity"),
                detail = BiText("$distinctYears سنوات موثّقة · $historicalTitlesCount ألقاب محفوظة", "$distinctYears verified years · $historicalTitlesCount archived titles"),
                strengthFraction = min(1f, (distinctYears * 0.35f) + if (historicalTitlesCount > 0) 0.3f else 0f)
            ),
            OverallStatusPillar(
                key = "mastery",
                title = BiText("قوة التميز داخل كل مجال", "Per-Domain Mastery"),
                detail = BiText("أعلى مستوى مجال: ${standings.maxBy { it.level.tierWeight }.level.label.ar}", "Peak domain tier: ${standings.maxBy { it.level.tierWeight }.level.label.en}"),
                strengthFraction = (standings.maxOf { it.level.tierWeight }) / 5f
            )
        )

        return OverallIdentityEvaluation(
            statusCode = statusCode,
            statusLabel = statusCode.label,
            explanation = statusCode.summary,
            pillars = pillars,
            isIncomplete = false
        )
    }

    /**
     * Recomputes all per-domain standings, badges, domain statistics, overall status,
     * and primary showcase title cleanly from the raw verified achievements & titles.
     */
    fun assembleBundle(
        baseProfile: IdentityProfile,
        achievements: List<VerifiedIdentityAchievement>,
        titles: List<IdentityTitle>,
        awards: List<IdentityRankingAward>,
        history: List<IdentityHistoryEvent>,
        extraDomains: List<IdentityDomainDefinition> = emptyList()
    ): UserIdentityBundle {
        val activeAchievements = achievements.filter { !it.revoked }
        val activeTitles = titles.filter { !it.revoked }
        val groupedByDomain = activeAchievements.groupBy { it.domainId }

        val standings = groupedByDomain.mapNotNull { (domainId, domainAchievements) ->
            val domainTitles = activeTitles.filter { it.domainId == domainId }
            val level = evaluateSingleDomainLevel(domainAchievements, domainTitles) ?: return@mapNotNull null
            val bestRank = domainAchievements.minOf { it.rankPosition }
            val bestScope = domainAchievements.maxBy { it.spatialScope.weight }.spatialScope
            val latestMs = domainAchievements.maxOfOrNull { it.createdAtMs } ?: baseProfile.identityCreatedAtMs
            DomainStanding(
                levelId = "${baseProfile.userId}_$domainId",
                userId = baseProfile.userId,
                domainId = domainId,
                level = level,
                verifiedCount = domainAchievements.size,
                bestRank = bestRank,
                bestSpatialScope = bestScope,
                evidenceSummary = "Best rank #$bestRank (${bestScope.code}) · ${domainAchievements.size} verified",
                updatedAtMs = latestMs
            )
        }.sortedWith(compareByDescending<DomainStanding> { it.level.tierWeight }.thenBy { it.bestRank })

        val badges = standings.map { standing ->
            val domainDef = IdentityCatalog.domainById(standing.domainId, extraDomains)
            IdentityBadge(
                badgeId = "badge_${baseProfile.userId}_${standing.domainId}",
                userId = baseProfile.userId,
                domainId = standing.domainId,
                badgeCode = standing.level.code,
                label = BiText(
                    "${standing.level.label.ar} — ${domainDef.name.ar}",
                    "${standing.level.label.en} — ${domainDef.name.en}"
                ),
                accentHex = domainDef.accentHex
            )
        }

        val stats = groupedByDomain.map { (domainId, domainAchievements) ->
            val domainTitles = activeTitles.filter { it.domainId == domainId }
            val yearsCount = domainAchievements.map { it.achievedDateIso.take(4) }.distinct().size
            IdentityDomainStatistics(
                statId = "stat_${baseProfile.userId}_$domainId",
                userId = baseProfile.userId,
                domainId = domainId,
                verifiedAchievementsCount = domainAchievements.size,
                currentTitlesCount = domainTitles.count { it.isCurrent },
                historicalTitlesCount = domainTitles.count { !it.isCurrent || it.periodType == IdentityTitlePeriodType.HISTORICAL },
                bestRank = domainAchievements.minOf { it.rankPosition },
                activeYearsCount = yearsCount,
                averageReliability = domainAchievements.map { it.reliabilityScore }.average().toInt()
            )
        }

        val overallEval = evaluateOverallIdentity(activeAchievements, activeTitles, standings)

        // Pick highest-scope current non-revoked title (fallback to highest historical) as primary compact badge
        val primaryTitle = activeTitles
            .sortedWith(
                compareByDescending<IdentityTitle> { it.isCurrent }
                    .thenByDescending { it.spatialScope.weight }
                    .thenBy { it.rankPosition }
            )
            .firstOrNull()

        val updatedProfile = baseProfile.copy(
            verifiedAchievementsCount = activeAchievements.size,
            titlesCount = activeTitles.size,
            activeDomainsCount = standings.size,
            overallStatusCode = overallEval.statusCode,
            overallStatusLabel = overallEval.statusLabel,
            primaryTitleText = primaryTitle?.label ?: BiText("", ""),
            primaryTitleDomainId = primaryTitle?.domainId ?: ""
        )

        return UserIdentityBundle(
            profile = updatedProfile,
            domainStandings = standings,
            achievements = achievements.sortedByDescending { it.createdAtMs },
            titles = titles.sortedWith(compareByDescending<IdentityTitle> { it.isCurrent }.thenByDescending { it.createdAtMs }),
            awards = awards.sortedByDescending { it.createdAtMs },
            badges = badges,
            domainStats = stats,
            history = history.sortedByDescending { it.createdAtMs },
            overallEvaluation = overallEval
        )
    }
}

/**
 * Live 8-Step Ranking Integration & Historical Preservation Engine (Sections 8, 10, 12).
 *
 * Step 1: Approve ranking entry -> Step 2: Link rank to user -> Step 3: Auto-generate official title
 * -> Step 4: Update ONLY the target domain level -> Step 5: Recalculate Overall Identity Status
 * -> Step 6: Emit notification payload -> Step 7: Preserve all prior titles as HISTORICAL ->
 * Step 8: Append immutable audit log entry (also supports Revocation with transparent audit trail).
 */
object IdentityRankingBridgeEngine {

    data class RankingLinkResult(
        val updatedBundle: UserIdentityBundle,
        val generatedAchievement: VerifiedIdentityAchievement,
        val generatedTitle: IdentityTitle,
        val generatedAward: IdentityRankingAward,
        val notificationSummary: BiText
    )

    fun grantVerifiedRankingAchievement(
        currentBundle: UserIdentityBundle,
        domainId: String,
        categoryId: String = "",
        rankingId: String,
        rankingTitle: String,
        achievementTitle: BiText,
        titleLabel: BiText,
        rankPosition: Int,
        spatialScope: IdentitySpatialScope,
        spatialLabel: String,
        temporalScope: IdentityTemporalScope,
        temporalLabel: String,
        achievedDateIso: String,
        evidenceDocs: List<String>,
        independentSources: List<String>,
        approvingAuthority: String,
        reliabilityScore: Int = 94,
        periodType: IdentityTitlePeriodType = defaultPeriodTypeFor(spatialScope, temporalScope),
        nowMs: Long = System.currentTimeMillis(),
        actorId: String = "alredline_verification_council",
        extraDomains: List<IdentityDomainDefinition> = emptyList()
    ): RankingLinkResult {
        require(evidenceDocs.isNotEmpty()) { "Verified achievement must include official proof documents." }
        require(independentSources.isNotEmpty()) { "Verified achievement must include independent verification sources." }
        require(rankPosition >= 1) { "Rank position must be >= 1." }

        val userId = currentBundle.profile.userId
        val suffix = "${domainId}_${rankPosition}_${nowMs.toString().takeLast(6)}"
        val achievementId = "ach_$suffix"
        val titleId = "ttl_$suffix"
        val awardId = "awd_$suffix"

        val newAchievement = VerifiedIdentityAchievement(
            achievementId = achievementId,
            userId = userId,
            domainId = domainId,
            categoryId = categoryId,
            title = achievementTitle,
            rankingId = rankingId,
            rankPosition = rankPosition,
            spatialScope = spatialScope,
            spatialLabel = spatialLabel,
            temporalScope = temporalScope,
            temporalLabel = temporalLabel,
            achievedDateIso = achievedDateIso,
            evidenceDocs = evidenceDocs,
            independentSources = independentSources,
            approvingAuthority = approvingAuthority,
            reliabilityScore = reliabilityScore.coerceIn(1, 100),
            revoked = false,
            createdAtMs = nowMs
        )

        val newTitle = IdentityTitle(
            titleId = titleId,
            userId = userId,
            domainId = domainId,
            achievementId = achievementId,
            rankingId = rankingId,
            rankPosition = rankPosition,
            label = titleLabel,
            periodType = periodType,
            spatialScope = spatialScope,
            spatialLabel = spatialLabel,
            temporalLabel = temporalLabel,
            earnedDateIso = achievedDateIso,
            approvingAuthority = approvingAuthority,
            evidenceDocs = evidenceDocs,
            isCurrent = true,
            revoked = false,
            createdAtMs = nowMs
        )

        val newAward = IdentityRankingAward(
            awardId = awardId,
            userId = userId,
            domainId = domainId,
            rankingId = rankingId,
            rankingTitle = rankingTitle,
            rankPosition = rankPosition,
            spatialScope = spatialScope,
            temporalLabel = temporalLabel,
            generatedTitleId = titleId,
            awardedBy = approvingAuthority,
            createdAtMs = nowMs
        )

        val domainDef = IdentityCatalog.domainById(domainId, extraDomains)
        val newHistoryEvents = mutableListOf(
            IdentityHistoryEvent(
                eventId = "ev_ach_$suffix",
                userId = userId,
                domainId = domainId,
                eventType = IdentityHistoryEventType.ACHIEVEMENT_VERIFIED,
                summary = BiText(
                    "تم توثيق الإنجاز: ${achievementTitle.ar} (#$rankPosition)",
                    "Achievement verified: ${achievementTitle.en} (#$rankPosition)"
                ),
                relatedRecordId = achievementId,
                actorId = actorId,
                createdAtMs = nowMs
            ),
            IdentityHistoryEvent(
                eventId = "ev_ttl_$suffix",
                userId = userId,
                domainId = domainId,
                eventType = IdentityHistoryEventType.TITLE_GRANTED,
                summary = BiText(
                    "تم منح اللقب الرسمي: ${titleLabel.ar} ضمن مجال ${domainDef.name.ar}",
                    "Official title granted: ${titleLabel.en} in ${domainDef.name.en}"
                ),
                relatedRecordId = titleId,
                actorId = actorId,
                createdAtMs = nowMs + 1
            )
        )

        val updatedBundle = MultiDomainLevelEvaluator.assembleBundle(
            baseProfile = currentBundle.profile,
            achievements = currentBundle.achievements + newAchievement,
            titles = currentBundle.titles + newTitle,
            awards = currentBundle.awards + newAward,
            history = currentBundle.history + newHistoryEvents,
            extraDomains = extraDomains
        )

        val domainLevel = updatedBundle.standingForDomain(domainId)?.level
        val notificationSummary = BiText(
            "تهانينا! تم اعتماد لقب «${titleLabel.ar}» وتحديث مجال ${domainDef.name.ar} إلى ${domainLevel?.label?.ar ?: ""}",
            "Verified! Title \"${titleLabel.en}\" endorsed. ${domainDef.name.en} updated to ${domainLevel?.label?.en ?: ""}."
        )

        return RankingLinkResult(
            updatedBundle = updatedBundle,
            generatedAchievement = newAchievement,
            generatedTitle = newTitle,
            generatedAward = newAward,
            notificationSummary = notificationSummary
        )
    }

    /**
     * Section 8 — Ranking Update with Historical Preservation:
     * When a ranking refreshes for a new season/year, prior active titles for the same (domainId, rankingId)
     * are NEVER deleted — they are transitioned to `isCurrent = false` and `periodType = HISTORICAL`
     * with an immutable `TITLE_ARCHIVED_HISTORICAL` history event, while the new ranking result is granted!
     */
    fun updateRankingPreservingHistory(
        currentBundle: UserIdentityBundle,
        domainId: String,
        rankingId: String,
        rankingTitle: String,
        newAchievementTitle: BiText,
        newTitleLabel: BiText,
        newRankPosition: Int,
        spatialScope: IdentitySpatialScope,
        spatialLabel: String,
        temporalScope: IdentityTemporalScope,
        newTemporalLabel: String,
        achievedDateIso: String,
        evidenceDocs: List<String>,
        independentSources: List<String>,
        approvingAuthority: String,
        nowMs: Long = System.currentTimeMillis(),
        extraDomains: List<IdentityDomainDefinition> = emptyList()
    ): RankingLinkResult {
        val archivedEvents = mutableListOf<IdentityHistoryEvent>()
        val preservedTitles = currentBundle.titles.map { existing ->
            if (existing.domainId == domainId && existing.rankingId == rankingId && existing.isCurrent && !existing.revoked) {
                archivedEvents += IdentityHistoryEvent(
                    eventId = "ev_hist_${existing.titleId}_${nowMs.toString().takeLast(5)}",
                    userId = currentBundle.profile.userId,
                    domainId = domainId,
                    eventType = IdentityHistoryEventType.TITLE_ARCHIVED_HISTORICAL,
                    summary = BiText(
                        "تم حفظ اللقب السابق «${existing.label.ar}» (${existing.temporalLabel}) كـ لقب تاريخي دائم",
                        "Preserved previous title \"${existing.label.en}\" (${existing.temporalLabel}) as permanent Historical title"
                    ),
                    relatedRecordId = existing.titleId,
                    actorId = "alredline_ranking_engine",
                    createdAtMs = nowMs - 1
                )
                existing.copy(
                    isCurrent = false,
                    periodType = IdentityTitlePeriodType.HISTORICAL
                )
            } else {
                existing
            }
        }

        val bundleWithArchived = currentBundle.copy(
            titles = preservedTitles,
            history = currentBundle.history + archivedEvents
        )

        return grantVerifiedRankingAchievement(
            currentBundle = bundleWithArchived,
            domainId = domainId,
            rankingId = rankingId,
            rankingTitle = rankingTitle,
            achievementTitle = newAchievementTitle,
            titleLabel = newTitleLabel,
            rankPosition = newRankPosition,
            spatialScope = spatialScope,
            spatialLabel = spatialLabel,
            temporalScope = temporalScope,
            temporalLabel = newTemporalLabel,
            achievedDateIso = achievedDateIso,
            evidenceDocs = evidenceDocs,
            independentSources = independentSources,
            approvingAuthority = approvingAuthority,
            nowMs = nowMs,
            extraDomains = extraDomains
        )
    }

    /**
     * Section 12 — Audited Revocation:
     * If fraud or invalidation is proven, revokes the achievement and linked title WITHOUT deleting records,
     * recalculates ONLY the affected domain + overall status, and appends an immutable revocation audit entry.
     */
    fun revokeAchievementWithAudit(
        currentBundle: UserIdentityBundle,
        achievementId: String,
        reason: String,
        actorId: String = "alredline_audit_committee",
        nowMs: Long = System.currentTimeMillis(),
        extraDomains: List<IdentityDomainDefinition> = emptyList()
    ): UserIdentityBundle {
        val target = currentBundle.achievements.firstOrNull { it.achievementId == achievementId } ?: return currentBundle
        val updatedAchievements = currentBundle.achievements.map {
            if (it.achievementId == achievementId) it.copy(revoked = true, revocationReason = reason) else it
        }
        val updatedTitles = currentBundle.titles.map {
            if (it.achievementId == achievementId) it.copy(isCurrent = false, revoked = true) else it
        }
        val auditEvent = IdentityHistoryEvent(
            eventId = "ev_rev_${achievementId}_${nowMs.toString().takeLast(5)}",
            userId = currentBundle.profile.userId,
            domainId = target.domainId,
            eventType = IdentityHistoryEventType.ACHIEVEMENT_REVOKED,
            summary = BiText(
                "تم سحب الإنجاز «${target.title.ar}» والألقاب المرتبطة به — السبب: $reason",
                "Revoked achievement \"${target.title.en}\" and linked titles — Reason: $reason"
            ),
            relatedRecordId = achievementId,
            actorId = actorId,
            createdAtMs = nowMs
        )
        return MultiDomainLevelEvaluator.assembleBundle(
            baseProfile = currentBundle.profile,
            achievements = updatedAchievements,
            titles = updatedTitles,
            awards = currentBundle.awards,
            history = currentBundle.history + auditEvent,
            extraDomains = extraDomains
        )
    }

    private fun defaultPeriodTypeFor(
        spatialScope: IdentitySpatialScope,
        temporalScope: IdentityTemporalScope
    ): IdentityTitlePeriodType = when {
        temporalScope == IdentityTemporalScope.FULL_HISTORY -> IdentityTitlePeriodType.LIFETIME
        spatialScope == IdentitySpatialScope.WORLD -> IdentityTitlePeriodType.GLOBAL
        spatialScope == IdentitySpatialScope.CONTINENT -> IdentityTitlePeriodType.CONTINENTAL
        else -> IdentityTitlePeriodType.ANNUAL
    }
}

/**
 * Section 11 — Fair Same-Domain Comparison Engine.
 *
 * Strictly compares two users within the SAME domain (Gaming vs Gaming, Programming vs Programming).
 * Explicitly refuses cross-domain single-winner scoring in Multi-Domain Overview!
 */
object SameDomainComparator {

    fun sharedDomainIds(left: UserIdentityBundle, right: UserIdentityBundle): List<String> {
        val leftDomains = left.domainStandings.map { it.domainId }.toSet()
        val rightDomains = right.domainStandings.map { it.domainId }.toSet()
        return (leftDomains intersect rightDomains).toList()
    }

    fun compareWithinDomain(
        left: UserIdentityBundle,
        right: UserIdentityBundle,
        domainId: String,
        extraDomains: List<IdentityDomainDefinition> = emptyList()
    ): SameDomainComparisonReport {
        val domain = IdentityCatalog.domainById(domainId, extraDomains)
        val leftStanding = left.standingForDomain(domainId)
        val rightStanding = right.standingForDomain(domainId)
        val leftAch = left.achievementsForDomain(domainId)
        val rightAch = right.achievementsForDomain(domainId)
        val leftTitles = left.titlesForDomain(domainId)
        val rightTitles = right.titlesForDomain(domainId)

        val leftAvgRel = if (leftAch.isEmpty()) 0 else leftAch.map { it.reliabilityScore }.average().toInt()
        val rightAvgRel = if (rightAch.isEmpty()) 0 else rightAch.map { it.reliabilityScore }.average().toInt()

        val summary = when {
            leftStanding == null && rightStanding == null -> BiText(
                "كلا المستخدمين لم يسجّل إنجازات موثّقة في مجال ${domain.name.ar} بعد.",
                "Neither user has verified achievements in ${domain.name.en} yet."
            )
            leftStanding != null && rightStanding == null -> BiText(
                "${left.profile.displayName} يمتلك سجلاً موثّقاً في ${domain.name.ar} بينما لا توجد إنجازات موثّقة للطرف الآخر في هذا المجال.",
                "${left.profile.displayName} holds verified standing in ${domain.name.en}; the compared peer has no verified record in this domain."
            )
            leftStanding == null && rightStanding != null -> BiText(
                "${right.profile.displayName} يمتلك سجلاً موثّقاً في ${domain.name.ar} بينما لا توجد إنجازات موثّقة للطرف الآخر في هذا المجال.",
                "${right.profile.displayName} holds verified standing in ${domain.name.en}; the compared peer has no verified record in this domain."
            )
            else -> BiText(
                "مقارنة عادلة داخل مجال ${domain.name.ar} فقط دون تداخل أي مجال آخر.",
                "Fair side-by-side comparison strictly within ${domain.name.en} with zero cross-domain influence."
            )
        }

        return SameDomainComparisonReport(
            domain = domain,
            leftProfile = left.profile,
            rightProfile = right.profile,
            leftStanding = leftStanding,
            rightStanding = rightStanding,
            leftBestRank = leftStanding?.bestRank,
            rightBestRank = rightStanding?.bestRank,
            leftVerifiedCount = leftAch.size,
            rightVerifiedCount = rightAch.size,
            leftCurrentTitles = leftTitles.filter { it.isCurrent },
            rightCurrentTitles = rightTitles.filter { it.isCurrent },
            leftHistoricalTitles = leftTitles.filter { !it.isCurrent || it.periodType == IdentityTitlePeriodType.HISTORICAL },
            rightHistoricalTitles = rightTitles.filter { !it.isCurrent || it.periodType == IdentityTitlePeriodType.HISTORICAL },
            leftAverageReliability = leftAvgRel,
            rightAverageReliability = rightAvgRel,
            summaryNote = summary
        )
    }

    fun multiDomainOverview(
        left: UserIdentityBundle,
        right: UserIdentityBundle
    ): MultiDomainFootprintOverview {
        return MultiDomainFootprintOverview(
            leftProfile = left.profile,
            rightProfile = right.profile,
            sharedDomainIds = sharedDomainIds(left, right),
            leftStandings = left.domainStandings,
            rightStandings = right.domainStandings,
            antiBiasNotice = BiText(
                "مبدأ العدالة في AL RED LINE: لا يُقارن إنجاز الطب بإنجاز الألعاب في رقم واحد مضلل. تُعرض المجالات بشكل مستقل، وتُجرى المقارنة التنافسية داخل نفس المجال فقط.",
                "AL RED LINE Fairness Principle: Medicine and Gaming are never collapsed into a single cross-domain score. Footprints are displayed independently; direct comparisons occur strictly within matching domains."
            )
        )
    }
}

/**
 * Pure-Kotlin deterministic 25x25 QR-style verification matrix generator (Finder + Alignment +
 * Timing + SHA-256 deterministic payload bits) rendered natively in Compose Canvas with zero
 * extra third-party binary dependencies and zero camera permission.
 */
object IdentityQrMatrixGenerator {

    fun generateMatrix(payload: String, size: Int = 25): Array<BooleanArray> {
        val grid = Array(size) { BooleanArray(size) }
        val reserved = Array(size) { BooleanArray(size) }

        fun placeFinder(top: Int, left: Int) {
            for (r in -1..7) {
                for (c in -1..7) {
                    val rr = top + r
                    val cc = left + c
                    if (rr !in 0 until size || cc !in 0 until size) continue
                    reserved[rr][cc] = true
                    val isBorder = r in 0..6 && c in 0..6 && (r == 0 || r == 6 || c == 0 || c == 6)
                    val isCenter = r in 2..4 && c in 2..4
                    grid[rr][cc] = isBorder || isCenter
                }
            }
        }

        // Standard 3 corner finder patterns
        placeFinder(0, 0)
        placeFinder(0, size - 7)
        placeFinder(size - 7, 0)

        // Bottom-right alignment pattern (5x5 centered at size-7)
        val alignCenter = size - 7
        for (r in -2..2) {
            for (c in -2..2) {
                val rr = alignCenter + r
                val cc = alignCenter + c
                reserved[rr][cc] = true
                grid[rr][cc] = (kotlin.math.abs(r) == 2 || kotlin.math.abs(c) == 2 || (r == 0 && c == 0))
            }
        }

        // Timing patterns along row 6 and column 6
        for (i in 8 until size - 8) {
            reserved[6][i] = true
            grid[6][i] = (i % 2 == 0)
            reserved[i][6] = true
            grid[i][6] = (i % 2 == 0)
        }

        // Deterministic payload bitstream expanded via chained SHA-256 blocks
        val bits = mutableListOf<Boolean>()
        var blockIndex = 0
        val md = MessageDigest.getInstance("SHA-256")
        while (bits.size < size * size) {
            val hash = md.digest("$payload#$blockIndex".toByteArray(Charsets.UTF_8))
            for (b in hash) {
                for (bit in 7 downTo 0) {
                    bits += (((b.toInt() shr bit) and 1) == 1)
                }
            }
            blockIndex++
        }

        var bitCursor = 0
        for (r in 0 until size) {
            for (c in 0 until size) {
                if (!reserved[r][c]) {
                    val dataBit = bits[bitCursor % bits.size]
                    val maskBit = ((r + c) % 2 == 0)
                    grid[r][c] = dataBit xor maskBit
                    bitCursor++
                }
            }
        }
        return grid
    }
}
