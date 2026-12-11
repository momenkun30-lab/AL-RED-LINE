package com.example.data

import com.example.engine.*
import com.example.model.AchievementSpatialBucket
import com.example.model.AchievementTemporalBucket
import com.example.model.BiText

/**
 * Rich bilingual seed catalog for Phase 5 demonstrating:
 * - All 5 verification tiers (Unverified -> Independently Certified)
 * - All 5 historical record lifecycle states (Standing, Broken, Expired, No Longer Achievable, Best in Era)
 * - All 4 canonical evidence-backed titles specified in the Phase 5 brief
 */
object Phase5RecognitionSeed {

    val initialAchievements: List<RecognizedAchievement> = listOf(
        RecognizedAchievement(
            id = "ach_eu_ff_2026",
            title = BiText(
                "بطولة السلسلة الأوروبية المفتوحة 2026 بلا هزيمة في النهائي",
                "2026 European Series Grand Finals Undefeated Title"
            ),
            description = BiText(
                "حقق أليكس فالكو أعلى معدل دقة ونقاط حسم في نهائيات Free Fire الأوروبية لعام 2026 بمطابقة سجلات الخوادم المعتمدة.",
                "Alex Falco achieved the highest accuracy and match-closure index in the 2026 European Free Fire Grand Finals with audited telemetry."
            ),
            entityId = "ent_alex_falco",
            entityName = BiText("أليكس فالكو (Alex Falco)", "Alex Falco"),
            achievedDate = "2026-11-24",
            location = BiText("لندن · أوروبا", "London · Europe"),
            spatialBucket = AchievementSpatialBucket.CONTINENT,
            domainId = "games",
            domainLabel = BiText("الألعاب الإلكترونية", "Esports & Gaming"),
            temporalPeriod = BiText("عام 2026", "Year 2026"),
            temporalBucket = AchievementTemporalBucket.YEAR,
            evidenceDocuments = listOf("DOC-EU-FF-2026-01", "SERVER-TELEMETRY-994", "REFEREE-SEAL-LON"),
            verificationSources = listOf("European Esports Federation", "AL RED LINE Independent Audit Panel"),
            verificationTier = RecognitionVerificationTier.INDEPENDENTLY_CERTIFIED,
            auditNote = BiText(
                "معتمد من جهتين مستقلتين مع مطابقة كاملة لسجلات البث المباشر والخوادم.",
                "Certified by two independent bodies with full broadcast & server telemetry verification."
            )
        ),
        RecognizedAchievement(
            id = "ach_zitouna_legacy",
            title = BiText(
                "تأسيس وتواصل أقدم منارة تعليمية تاريخية موثّقة في تونس",
                "Founding & Multi-Century Continuity of Tunisia's Oldest Academic Landmark"
            ),
            description = BiText(
                "توثيق الاستمرارية الأكاديمية والمنهجية لجامع الزيتونة منذ عام 737م عبر المخطوطات الوطنية وسجلات التراث العالمي.",
                "Documented continuous educational scholarship of Ez-Zitouna since 737 CE verified via Tunisian national manuscripts and heritage archives."
            ),
            entityId = "ent_zitouna_academy",
            entityName = BiText("جامع الزيتونة التاريخي", "Ez-Zitouna Historical Academy"),
            achievedDate = "0737-01-01",
            location = BiText("مدينة تونس · تونس", "Tunis · Tunisia"),
            spatialBucket = AchievementSpatialBucket.COUNTRY,
            domainId = "schools",
            domainLabel = BiText("التعليم والمدارس", "Education & Schools"),
            temporalPeriod = BiText("التاريخ الكامل", "Full History"),
            temporalBucket = AchievementTemporalBucket.FULL_HISTORY,
            evidenceDocuments = listOf("UNESCO-TUN-737-ARCHIVE", "TUN-NAT-MANUSCRIPT-01"),
            verificationSources = listOf("National Archives of Tunisia", "UNESCO Heritage Documentation Office"),
            verificationTier = RecognitionVerificationTier.INDEPENDENTLY_CERTIFIED,
            auditNote = BiText(
                "موثق من أرشيف الدولة التونسية وهيئة التراث الدولية.",
                "Independently certified by National Archives of Tunisia and UNESCO records."
            )
        ),
        RecognizedAchievement(
            id = "ach_dr_tarig_cardiac",
            title = BiText(
                "تنفيذ 46 جراحة قلب دقيقة بنسبة نجاح سريري 99.4% في الخرطوم",
                "46 Micro-Invasive Cardiac Procedures at 99.4% Clinical Success in Khartoum"
            ),
            description = BiText(
                "إنجاز طبي موثق بالسجلات الإكلينيكية في جراحة القلب المفتوح مع نشر 46 ورقة بحثية محكّمة خلال عام 2026.",
                "Clinically audited cardiac surgery milestone accompanied by 46 peer-reviewed studies published in 2026."
            ),
            entityId = "ent_dr_tarig_khartoum",
            entityName = BiText("بروفيسور طارق المأمون", "Prof. Tarig Al-Mamoun"),
            achievedDate = "2026-11-18",
            location = BiText("مدينة الخرطوم · السودان", "Khartoum City · Sudan"),
            spatialBucket = AchievementSpatialBucket.CITY,
            domainId = "doctors",
            domainLabel = BiText("الطب والجراحة", "Medicine & Surgery"),
            temporalPeriod = BiText("عام 2026", "Year 2026"),
            temporalBucket = AchievementTemporalBucket.YEAR,
            evidenceDocuments = listOf("KRT-MED-SURG-2026-46", "PUBMED-INDEX-TARIG-26"),
            verificationSources = listOf("Sudan Medical Council", "Pan-African Cardiac Board"),
            verificationTier = RecognitionVerificationTier.VERIFIED,
            auditNote = BiText(
                "تم التحقق من السجل الجراحي والمقالات المحكمة بنجاح.",
                "Surgical log and peer-reviewed publications verified."
            )
        ),
        RecognizedAchievement(
            id = "ach_apex_volta_track",
            title = BiText(
                "تجربة سرعة كهربائية 482 كم/ساعة على حلبة الاختبار الأوروبية",
                "482 km/h Electric Track Telemetry Run on European Proving Ground"
            ),
            description = BiText(
                "سجّلت سيارة Apex Volta سرعة قصوى موثقة بأجهزة قياس المصنع وبانتظار المصادقة الثانوية من لجنة السباقات المستقلة.",
                "Apex Volta logged 482 km/h on factory optical telemetry; awaiting secondary sign-off from independent timing marshals."
            ),
            entityId = "ent_apex_volta",
            entityName = BiText("أبيكس فولتا الكهربائية (Apex Volta)", "Apex Volta Hyper-EV"),
            achievedDate = "2026-10-12",
            location = BiText("ميونخ · أوروبا", "Munich · Europe"),
            spatialBucket = AchievementSpatialBucket.CONTINENT,
            domainId = "cars",
            domainLabel = BiText("السيارات والهندسة", "Automotive & Engineering"),
            temporalPeriod = BiText("عقد العشرينيات (2020–2029)", "2020s Decade"),
            temporalBucket = AchievementTemporalBucket.DECADE,
            evidenceDocuments = listOf("OPTICAL-TRACK-LOG-482"),
            verificationSources = listOf("Factory Telemetry Lab (Pending Independent Co-Sign)"),
            verificationTier = RecognitionVerificationTier.PARTIALLY_VERIFIED,
            auditNote = BiText(
                "ثبتت بيانات الحساسات الأولية، وبانتظار شهادة جهة قياس خارجية مستقلة.",
                "Factory sensor telemetry confirmed; pending external independent timing certificate."
            )
        ),
        RecognizedAchievement(
            id = "ach_salma_outreach_review",
            title = BiText(
                "مبادرة المسح المبكر لأمراض قلب الأطفال لـ 12,000 طفل بالخرطوم",
                "Early Pediatric Cardiology Screening Initiative for 12,000 Children in Khartoum"
            ),
            description = BiText(
                "ملف إنجاز طبي مجتمعي مقدّم حالياً للمراجعة الأولية مع كشوفات العيادات الميدانية بانتظار مطابقة الوزارة.",
                "Community pediatric cardiology initiative currently under initial audit with field clinic logs awaiting ministry confirmation."
            ),
            entityId = "ent_dr_salma_khartoum",
            entityName = BiText("د. سلمى النور الهادي", "Dr. Salma Al-Nour"),
            achievedDate = "2026-11-10",
            location = BiText("مدينة الخرطوم · السودان", "Khartoum City · Sudan"),
            spatialBucket = AchievementSpatialBucket.CITY,
            domainId = "doctors",
            domainLabel = BiText("الطب والجراحة", "Medicine & Surgery"),
            temporalPeriod = BiText("عام 2026", "Year 2026"),
            temporalBucket = AchievementTemporalBucket.YEAR,
            evidenceDocuments = listOf("CLINIC-FIELD-BATCH-2026"),
            verificationSources = listOf("Khartoum Pediatric Network (Pending Verification)"),
            verificationTier = RecognitionVerificationTier.UNDER_REVIEW,
            auditNote = BiText(
                "الملف قيد المراجعة ولا يُعرض كموثق حتى اكتمال التدقيق.",
                "Under active review; strictly not displayed as verified until audited."
            )
        ),
        RecognizedAchievement(
            id = "ach_unverified_robotics_claim",
            title = BiText(
                "ادّعاء بناء أسرع ذراع روبوتية تعليمية في مسابقة طلابية 2026",
                "Claimed Fastest Student Educational Robotics Arm Prototype 2026"
            ),
            description = BiText(
                "طلب تسجيل أولي لم تُرفق معه بعد مستندات قياس مخبرية أو مصادر تحقق مستقلة؛ يظهر بشارة غير موثق صريحة.",
                "Initial unverified claim submitted without laboratory benchmarks or independent sources; explicitly marked Unverified."
            ),
            entityId = "ent_aether_robotics",
            entityName = BiText("إيثر للروبوتات الدقيقة", "Aether Precision Robotics"),
            achievedDate = "2026-11-22",
            location = BiText("العالم", "World"),
            spatialBucket = AchievementSpatialBucket.WORLD,
            domainId = "companies",
            domainLabel = BiText("الشركات والابتكار", "Companies & Innovation"),
            temporalPeriod = BiText("عام 2026", "Year 2026"),
            temporalBucket = AchievementTemporalBucket.YEAR,
            evidenceDocuments = emptyList(),
            verificationSources = emptyList(),
            verificationTier = RecognitionVerificationTier.UNVERIFIED,
            auditNote = BiText(
                "غير موثق — يفتقر للأدلة ومصادر التحقق ولن يُعتمد قبل استكمالها.",
                "Unverified — lacks evidence documents and sources; blocked from verified badge."
            )
        )
    )

    val initialHistoricalRecords: List<HistoricalRecordEntry> = listOf(
        HistoricalRecordEntry(
            id = "rec_zitouna_737",
            title = BiText(
                "أطول استمرارية أكاديمية موثّقة في تاريخ تونس وشمال أفريقيا",
                "Longest Continuous Academic Continuity in Tunisia & North Africa"
            ),
            metricValue = BiText("1,289 عاماً (منذ 737م)", "1,289 Years (Since 737 CE)"),
            description = BiText(
                "رقم قياسي تاريخي لا يزال قائماً ومعتمداً بالوثائق الأرشيفية والمخطوطات الدولية.",
                "Standing historical record verified via national archival manuscripts and international heritage registries."
            ),
            entityId = "ent_zitouna_academy",
            entityName = BiText("جامع الزيتونة التاريخي", "Ez-Zitouna Historical Academy"),
            achievedDate = "0737-01-01",
            location = BiText("تونس · أفريقيا", "Tunisia · Africa"),
            spatialBucket = AchievementSpatialBucket.COUNTRY,
            domainId = "schools",
            domainLabel = BiText("التعليم والمدارس", "Education & Schools"),
            temporalPeriod = BiText("التاريخ الكامل", "Full History"),
            temporalBucket = AchievementTemporalBucket.FULL_HISTORY,
            evidenceDocuments = listOf("UNESCO-TUN-737-ARCHIVE", "TUN-NAT-MANUSCRIPT-01"),
            verificationSources = listOf("National Archives of Tunisia", "UNESCO Heritage Office"),
            verificationTier = RecognitionVerificationTier.INDEPENDENTLY_CERTIFIED,
            recordStatus = HistoricalRecordLifecycle.STILL_STANDING,
            statusNote = BiText(
                "لا يزال قائماً دون منازع حتى عام 2026.",
                "Still standing unchallenged through 2026."
            )
        ),
        HistoricalRecordEntry(
            id = "rec_alex_eu_2026",
            title = BiText(
                "أعلى رصيد نقاط موسمي في نهائيات Free Fire الأوروبية",
                "Highest Seasonal Finals Points in European Free Fire Series"
            ),
            metricValue = BiText("99.4 نقطة · 42 انتصاراً", "99.4 PTS · 42 Wins"),
            description = BiText(
                "رقم قياسي جديد حطّم الرقم السابق المسجّل عام 2025 في البطولة الأوروبية الرسمية.",
                "New standing benchmark that broke the previous 2025 European Series finals record."
            ),
            entityId = "ent_alex_falco",
            entityName = BiText("أليكس فالكو (Alex Falco)", "Alex Falco"),
            achievedDate = "2026-11-24",
            location = BiText("أوروبا", "Europe"),
            spatialBucket = AchievementSpatialBucket.CONTINENT,
            domainId = "games",
            domainLabel = BiText("الألعاب الإلكترونية", "Esports & Gaming"),
            temporalPeriod = BiText("عام 2026", "Year 2026"),
            temporalBucket = AchievementTemporalBucket.YEAR,
            evidenceDocuments = listOf("DOC-EU-FF-2026-01", "SERVER-TELEMETRY-994"),
            verificationSources = listOf("European Esports Federation"),
            verificationTier = RecognitionVerificationTier.INDEPENDENTLY_CERTIFIED,
            recordStatus = HistoricalRecordLifecycle.STILL_STANDING,
            statusNote = BiText(
                "الرقم القياسي القائم حالياً بعد تحطيم رقم 2025.",
                "Current standing record after breaking the 2025 benchmark."
            )
        ),
        HistoricalRecordEntry(
            id = "rec_marcus_eu_2025",
            title = BiText(
                "الرقم السابق لأعلى نقاط موسمية في السلسلة الأوروبية 2025",
                "Former Highest Seasonal Finals Points in European Series 2025"
            ),
            metricValue = BiText("96.8 نقطة · 38 انتصاراً", "96.8 PTS · 38 Wins"),
            description = BiText(
                "حافظ ماركوس ريد على الصدارة طوال موسم 2025 قبل أن يُحطَّم رقمه رسمياً في نوفمبر 2026.",
                "Held by Marcus Red across the 2025 season before being officially broken in November 2026."
            ),
            entityId = "ent_marcus_red",
            entityName = BiText("ماركوس ريد", "Marcus Red"),
            achievedDate = "2025-11-15",
            location = BiText("أوروبا", "Europe"),
            spatialBucket = AchievementSpatialBucket.CONTINENT,
            domainId = "games",
            domainLabel = BiText("الألعاب الإلكترونية", "Esports & Gaming"),
            temporalPeriod = BiText("عام 2025", "Year 2025"),
            temporalBucket = AchievementTemporalBucket.YEAR,
            evidenceDocuments = listOf("DOC-EU-FF-2025-88"),
            verificationSources = listOf("European Esports Federation"),
            verificationTier = RecognitionVerificationTier.VERIFIED,
            recordStatus = HistoricalRecordLifecycle.BROKEN,
            brokenByRecordId = "rec_alex_eu_2026",
            statusNote = BiText(
                "تم تحطيمه بواسطة أليكس فالكو (99.4 نقطة) في 2026-11-24 مع حفظه تاريخياً.",
                "Broken by Alex Falco (99.4 PTS) on 2026-11-24 and preserved in the ledger."
            )
        ),
        HistoricalRecordEntry(
            id = "rec_technova_14nm_expired",
            title = BiText(
                "رقم كفاءة إنتاج معالجات 14 نانومتر وفق معيار IEEE-2016",
                "14nm Silicon Yield Efficiency Record under IEEE-2016 Standard"
            ),
            metricValue = BiText("94.2% عائد صافي", "94.2% Net Wafer Yield"),
            description = BiText(
                "انتهت صلاحية هذا التصنيف المعياري بانتقال الصناعة العالمية إلى معايير EUV دون 5 نانومتر.",
                "Standard window expired following global industry transition to sub-5nm EUV lithography."
            ),
            entityId = "ent_technova_corp",
            entityName = BiText("تيك نوفا العالمية (TechNova)", "TechNova Global"),
            achievedDate = "2018-09-10",
            location = BiText("العالم", "World"),
            spatialBucket = AchievementSpatialBucket.WORLD,
            domainId = "companies",
            domainLabel = BiText("الشركات والتقنية", "Companies & Tech"),
            temporalPeriod = BiText("عقد 2010–2019", "2010–2019 Decade"),
            temporalBucket = AchievementTemporalBucket.DECADE,
            evidenceDocuments = listOf("IEEE-YIELD-2018-14NM"),
            verificationSources = listOf("IEEE Semiconductor Audit Registry"),
            verificationTier = RecognitionVerificationTier.VERIFIED,
            recordStatus = HistoricalRecordLifecycle.EXPIRED,
            statusNote = BiText(
                "انتهت صلاحية المعيار الصناعي المرتبط به عام 2023.",
                "Associated industrial certification standard expired in 2023."
            )
        ),
        HistoricalRecordEntry(
            id = "rec_sadiki_charter_1875",
            title = BiText(
                "رقم تأسيس أول منهج ثنائي اللغة بمرسوم تعليمي من القرن التاسع عشر",
                "First 19th-Century Dual-Language Secondary Charter Curriculum"
            ),
            metricValue = BiText("مرسوم 1875 التأسيسي", "1875 Founding Charter"),
            description = BiText(
                "رقم تاريخي مغلق لا يمكن تكراره لارتباطه بالحقبة التأسيسية للتعليم الحديث في القرن التاسع عشر.",
                "Closed historical milestone that can no longer be replicated due to its 19th-century founding context."
            ),
            entityId = "ent_sadiki_college",
            entityName = BiText("المدرسة الصادقية بتونس", "Sadiki College Tunis"),
            achievedDate = "1875-01-13",
            location = BiText("مدينة تونس · تونس", "Tunis · Tunisia"),
            spatialBucket = AchievementSpatialBucket.COUNTRY,
            domainId = "schools",
            domainLabel = BiText("التعليم والمدارس", "Education & Schools"),
            temporalPeriod = BiText("القرن التاسع عشر", "19th Century"),
            temporalBucket = AchievementTemporalBucket.CENTURY,
            evidenceDocuments = listOf("TUN-DECREE-1875-SADIKI"),
            verificationSources = listOf("Tunisian Ministry of Education Historical Archive"),
            verificationTier = RecognitionVerificationTier.INDEPENDENTLY_CERTIFIED,
            recordStatus = HistoricalRecordLifecycle.NO_LONGER_ACHIEVABLE,
            statusNote = BiText(
                "لم يعد من الممكن تحقيقه تاريخياً لكونه أول مرسوم من نوعه في القرن 19.",
                "No longer achievable historically as the inaugural 19th-century decree of its kind."
            )
        ),
        HistoricalRecordEntry(
            id = "rec_khartoum_era_2010s",
            title = BiText(
                "أعلى معدل نجاة في طوارئ جراحة القلب بشرق أفريقيا (2010–2019)",
                "Highest Emergency Cardiac Triage Survival Rate in East Africa (2010–2019)"
            ),
            metricValue = BiText("97.8% معدل نجاة موثق", "97.8% Verified Survival"),
            description = BiText(
                "سجل مقفل يوثق الأفضل خلال عقد 2010–2019 في إقليم شرق أفريقيا بمراجعة صحية مستقلة.",
                "Era-locked benchmark documenting the best performance during the 2010–2019 decade in East Africa."
            ),
            entityId = "ent_dr_tarig_khartoum",
            entityName = BiText("بروفيسور طارق المأمون", "Prof. Tarig Al-Mamoun"),
            achievedDate = "2019-12-20",
            location = BiText("مدينة الخرطوم · أفريقيا", "Khartoum · Africa"),
            spatialBucket = AchievementSpatialBucket.CONTINENT,
            domainId = "doctors",
            domainLabel = BiText("الطب والجراحة", "Medicine & Surgery"),
            temporalPeriod = BiText("عقد 2010–2019", "2010–2019 Decade"),
            temporalBucket = AchievementTemporalBucket.DECADE,
            evidenceDocuments = listOf("EA-CARDIAC-DECADE-REPORT-2019"),
            verificationSources = listOf("Pan-African Cardiac Board"),
            verificationTier = RecognitionVerificationTier.VERIFIED,
            recordStatus = HistoricalRecordLifecycle.BEST_IN_ERA,
            statusNote = BiText(
                "محفوظ كأفضل رقم قياسي موثق خلال عقد 2010–2019.",
                "Preserved as the best verified record during the 2010–2019 era."
            )
        )
    )

    val initialVerifiedTitles: List<EvidenceBackedTitle> = listOf(
        EvidenceBackedTitle(
            id = "title_best_player_eu_2026",
            title = BiText(
                "أفضل لاعب في أوروبا لعام 2026",
                "Best Player in Europe — 2026"
            ),
            entityId = "ent_alex_falco",
            entityName = BiText("أليكس فالكو (Alex Falco)", "Alex Falco"),
            classificationId = "cls_free_fire_players",
            classificationLabel = BiText(
                "أفضل 100 لاعب Free Fire في أوروبا",
                "Top 100 Free Fire Players in Europe"
            ),
            spatialScope = BiText("أوروبا", "Europe"),
            spatialBucket = AchievementSpatialBucket.CONTINENT,
            temporalPeriod = BiText("عام 2026", "Year 2026"),
            temporalBucket = AchievementTemporalBucket.YEAR,
            evidenceDocuments = listOf("DOC-EU-FF-2026-01", "SERVER-TELEMETRY-994"),
            verificationSources = listOf("European Esports Federation", "AL RED LINE Independent Audit Panel"),
            linkedAchievementId = "ach_eu_ff_2026",
            verificationTier = RecognitionVerificationTier.INDEPENDENTLY_CERTIFIED,
            awardedDate = "2026-11-24",
            active = true
        ),
        EvidenceBackedTitle(
            id = "title_best_school_tunisia_history",
            title = BiText(
                "أفضل مدرسة في تاريخ تونس",
                "Best School in Tunisia History"
            ),
            entityId = "ent_zitouna_academy",
            entityName = BiText("جامع الزيتونة التاريخي", "Ez-Zitouna Historical Academy"),
            classificationId = "cls_tunisia_schools_history",
            classificationLabel = BiText(
                "أفضل 100 مدرسة في تاريخ تونس",
                "Top 100 Schools in Tunisia History"
            ),
            spatialScope = BiText("الجمهورية التونسية", "Tunisia"),
            spatialBucket = AchievementSpatialBucket.COUNTRY,
            temporalPeriod = BiText("التاريخ الكامل", "Full History"),
            temporalBucket = AchievementTemporalBucket.FULL_HISTORY,
            evidenceDocuments = listOf("UNESCO-TUN-737-ARCHIVE", "TUN-NAT-MANUSCRIPT-01"),
            verificationSources = listOf("National Archives of Tunisia", "UNESCO Heritage Documentation Office"),
            linkedAchievementId = "ach_zitouna_legacy",
            verificationTier = RecognitionVerificationTier.INDEPENDENTLY_CERTIFIED,
            awardedDate = "2026-11-20",
            active = true
        ),
        EvidenceBackedTitle(
            id = "title_best_company_africa_2020s",
            title = BiText(
                "أفضل شركة في أفريقيا خلال عقد العشرينيات",
                "Best Company in Africa — 2020s Decade"
            ),
            entityId = "ent_technova_corp",
            entityName = BiText("تيك نوفا العالمية (TechNova)", "TechNova Global"),
            classificationId = "cls_world_companies_21c",
            classificationLabel = BiText(
                "أفضل 100 شركة تقنية في أفريقيا والعالم",
                "Top 100 Technology Companies in Africa & World"
            ),
            spatialScope = BiText("قارة أفريقيا", "Africa"),
            spatialBucket = AchievementSpatialBucket.CONTINENT,
            temporalPeriod = BiText("عقد العشرينيات (2020–2029)", "2020s Decade (2020–2029)"),
            temporalBucket = AchievementTemporalBucket.DECADE,
            evidenceDocuments = listOf("AF-TECH-IMPACT-2026", "ISO-SILICON-2NM-AUDIT"),
            verificationSources = listOf("African Innovation Council", "Global Industrial Audit Bureau"),
            linkedAchievementId = null,
            verificationTier = RecognitionVerificationTier.VERIFIED,
            awardedDate = "2026-11-23",
            active = true
        ),
        EvidenceBackedTitle(
            id = "title_best_doctor_khartoum_2026",
            title = BiText(
                "أفضل طبيب في مدينة الخرطوم لعام 2026",
                "Best Doctor in Khartoum City — 2026"
            ),
            entityId = "ent_dr_tarig_khartoum",
            entityName = BiText("بروفيسور طارق المأمون", "Prof. Tarig Al-Mamoun"),
            classificationId = "cls_doctors_global",
            classificationLabel = BiText(
                "أفضل 100 طبيب في مدينة الخرطوم",
                "Top 100 Doctors in Khartoum City"
            ),
            spatialScope = BiText("مدينة الخرطوم · السودان", "Khartoum City · Sudan"),
            spatialBucket = AchievementSpatialBucket.CITY,
            temporalPeriod = BiText("عام 2026", "Year 2026"),
            temporalBucket = AchievementTemporalBucket.YEAR,
            evidenceDocuments = listOf("KRT-MED-SURG-2026-46", "PUBMED-INDEX-TARIG-26"),
            verificationSources = listOf("Sudan Medical Council", "Pan-African Cardiac Board"),
            linkedAchievementId = "ach_dr_tarig_cardiac",
            verificationTier = RecognitionVerificationTier.VERIFIED,
            awardedDate = "2026-11-18",
            active = true
        )
    )

    fun populateEngine(engine: AchievementsRecognitionEngine) {
        initialAchievements.forEach { engine.registerAchievement(it, preAuditedImport = true) }
        initialHistoricalRecords.forEach { engine.registerHistoricalRecord(it, preAuditedImport = true) }
        initialVerifiedTitles.forEach { engine.grantEvidenceBackedTitle(it) }
    }
}
