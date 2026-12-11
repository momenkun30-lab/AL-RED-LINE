package com.example.data

import com.example.engine.*
import com.example.model.*

/**
 * Seeds the Phase 4 Global Entity Identity Graph with rich interconnected entities across
 * Schools, Universities, Companies, Cars, People (Students/Teachers/Principals/Engineers/Executives),
 * and representative entities across the 18+ entity types spectrum.
 */
object Phase4EntityGraphSeed {

    fun populateRegistry(
        registry: EntityIdentityRegistry,
        baseEntities: List<EntityRecord>
    ) {
        // 1. Register upgraded specialized templates for existing flagship entities first
        baseEntities.forEach { record ->
            val upgraded = when (record.id) {
                "ent_sadiki_college" -> record.copy(
                    typeId = BuiltInEntityTypes.SCHOOL.typeId,
                    templateDetails = EntityTemplateDetails.School(
                        foundedYear = "1875",
                        location = BiText("القصبة، تونس العاصمة، تونس", "Kasbah, Tunis, Tunisia"),
                        administration = BiText("مجلس إدارة المعهد الصادقي التاريخي", "Sadiki Historical Academic Board"),
                        principalName = BiText("الأستاذ الهادي بن عمار", "Principal Hadi Ben Ammar"),
                        awards = listOf(
                            BiText("وسام التميز التربوي التونسي (150 عاماً)", "Tunisian 150-Year Educational Distinction Medal"),
                            BiText("أفضل مدرسة ثانوية تاريخية في شمال أفريقيا", "Top Historical Secondary School in North Africa")
                        ),
                        rankingsSummary = listOf(
                            BiText("#02 في تاريخ مدارس تونس", "#02 in Tunisia Historical Schools"),
                            BiText("#01 في تخريج رواد العلوم والآداب", "#01 National Laureate Alumni Output")
                        )
                    )
                )
                "ent_apex_gt" -> record.copy(
                    typeId = BuiltInEntityTypes.CAR.typeId,
                    templateDetails = EntityTemplateDetails.Car(
                        manufacturerEntityId = "ent_apex_motors",
                        manufacturerName = BiText("أبيكس موبيليتي الألمانية (Apex Mobility AG)", "Apex Mobility AG"),
                        modelName = BiText("أبيكس GT-R الكهربائية", "Apex GT-R Electric"),
                        productionYear = "2026",
                        specs = listOf(
                            BiText("التسارع 0–100 كم/س", "0–100 km/h Sprint") to BiText("1.89 ثانية", "1.89 sec"),
                            BiText("المدى الموثق", "Certified Range") to BiText("780 كم", "780 km"),
                            BiText("القوة الحصانية", "Power Output") to BiText("1,420 حصان", "1,420 HP"),
                            BiText("معامل السحب الهوائي", "Drag Coefficient") to BiText("0.19 Cd", "0.19 Cd")
                        ),
                        awards = listOf(
                            BiText("سيارة العام الكهربائية الأوروبية 2026", "European Electric Performance Car of the Year 2026"),
                            BiText("رقم قياسي موثق لحلبات الاختبار #AUTO-2026-01", "Certified Circuit Lap Record #AUTO-2026-01")
                        ),
                        releaseHistory = listOf(
                            VehicleReleaseVersion("2022", BiText("الجيل الاختباري (Concept Zero)", "Concept Zero Prototype"), BiText("اختبار بطارية الحالة الصلبة الأولى", "First solid-state track powertrain trial")),
                            VehicleReleaseVersion("2024", BiText("الإصدار الأول (GT-R Gen 1)", "GT-R Generation 1"), BiText("إطلاق تجاري بقوة 1,180 حصان", "Commercial launch with 1,180 HP dual-motor AWD")),
                            VehicleReleaseVersion("2026", BiText("إصدار الحلبات (GT-R Track 2026)", "GT-R 2026 Track Edition"), BiText("كسر حاجز 1.89 ثانية موثق ليزرياً", "Broke 1.89s laser-verified acceleration benchmark"))
                        )
                    )
                )
                else -> record
            }
            registry.registerEntity(upgraded)
        }

        // 2. Register Phase 4 Interconnected Knowledge-Graph Entities (University, Faculties, Students, Teachers, Principals, Company Talent, Car Manufacturer, + 18+ Types Showcase)
        additionalGraphEntities().forEach { extra ->
            registry.registerEntity(extra, extra.typeId)
        }

        // 3. Wire Bidirectional Knowledge-Graph Links
        val g = registry.relationshipGraph

        // School (Sadiki College) <-> Students (Top 100 Roster), Teachers, Principal
        g.link("ent_student_youssef", "ent_sadiki_college", EntityRelationType.STUDIED_AT, BiText("خريج متفوق — المركز #01 بالمدرسة", "Top Alumnus — #01 in School History"), BiText("أفضل طالب #01 · رياضيات وعلوم", "Top Student #01 · STEM Laureate"), "2020–2024", internalRank = 1, scoreInRelation = 99.4)
        g.link("ent_student_amira", "ent_sadiki_college", EntityRelationType.STUDIED_AT, BiText("طالبة أولمبياد الفيزياء — المركز #02", "Physics Olympiad Medalist — #02"), BiText("أفضل طالب #02 · فيزياء", "Top Student #02 · Physics"), "2021–2025", internalRank = 2, scoreInRelation = 98.2)
        g.link("ent_student_tariq", "ent_sadiki_college", EntityRelationType.STUDIED_AT, BiText("قائد نادي الروبوتات — المركز #03", "Robotics Captain — #03"), BiText("أفضل طالب #03 · هندسة", "Top Student #03 · Robotics"), "2022–2026", internalRank = 3, scoreInRelation = 97.1)
        g.link("ent_teacher_mansour", "ent_sadiki_college", EntityRelationType.TAUGHT_AT, BiText("كبير معلمي الرياضيات (26 عاماً)", "Master Mathematics Teacher (26 yrs)"), BiText("أفضل معلم #01 · رياضيات", "Top Teacher #01 · Mathematics"), "2000–2026", internalRank = 1, scoreInRelation = 99.1)
        g.link("ent_teacher_nadia", "ent_sadiki_college", EntityRelationType.TAUGHT_AT, BiText("معلمة الفيزياء التجريبية", "Experimental Physics Mentor"), BiText("أفضل معلم #02 · فيزياء", "Top Teacher #02 · Physics"), "2011–2026", internalRank = 2, scoreInRelation = 97.6)
        g.link("ent_principal_hadi", "ent_sadiki_college", EntityRelationType.PRINCIPAL_OF, BiText("مدير المدرسة الصادقية", "Principal of Sadiki College"), BiText("أفضل مدير #01 · تحديث المناهج", "Top Principal #01 · Curriculum Reform"), "2018–2026", internalRank = 1, scoreInRelation = 98.8)

        // University (University of Khartoum) <-> Faculties, Professors (existing Doctors!), Students
        g.link("ent_faculty_medicine_uofk", "ent_uni_khartoum", EntityRelationType.FACULTY_OF, BiText("كلية الطب — تأسست 1924", "Faculty of Medicine — Est. 1924"), BiText("كلية الطب · المركز #01", "Faculty of Medicine · #01"), "1924–2026", internalRank = 1, scoreInRelation = 98.9)
        g.link("ent_faculty_eng_uofk", "ent_uni_khartoum", EntityRelationType.FACULTY_OF, BiText("كلية الهندسة والعمارة", "Faculty of Engineering"), BiText("كلية الهندسة · المركز #02", "Faculty of Engineering · #02"), "1939–2026", internalRank = 2, scoreInRelation = 97.4)
        g.link("ent_dr_tarig_khartoum", "ent_uni_khartoum", EntityRelationType.PROFESSOR_AT, BiText("أستاذ جراحة القلب بكلية الطب", "Professor of Cardiac Surgery"), BiText("أستاذ متميز #01 · طب وجراحة", "Distinguished Professor #01"), "2006–2026", internalRank = 1, scoreInRelation = 97.8)
        g.link("ent_dr_salma_khartoum", "ent_uni_khartoum", EntityRelationType.PROFESSOR_AT, BiText("أستاذة طب الأعصاب السريري", "Professor of Clinical Neurology"), BiText("أستاذ متميز #02 · أعصاب", "Distinguished Professor #02"), "2012–2026", internalRank = 2, scoreInRelation = 96.2)
        g.link("ent_student_youssef", "ent_uni_khartoum", EntityRelationType.STUDIED_AT, BiText("باحث دراسات عليا زائر", "Visiting Graduate Fellow"), BiText("طالب دراسات عليا #01", "Graduate Scholar #01"), "2024–2026", internalRank = 1, scoreInRelation = 98.6)
        g.link("ent_student_amira", "ent_uni_khartoum", EntityRelationType.STUDIED_AT, BiText("طالبة فيزياء طبية متقدمة", "Medical Physics Scholar"), BiText("طالبة متميزة #02", "Honors Scholar #02"), "2025–2026", internalRank = 2, scoreInRelation = 97.5)

        // Company (TechNova Global) <-> Employees, Engineers, Executives, Products
        g.link("ent_emp_sara", "ent_technova_corp", EntityRelationType.EMPLOYED_AT, BiText("قائدة الابتكار المؤسسي", "Innovation Lead"), BiText("أفضل موظف #01 · ابتكار", "Top Employee #01 · Innovation"), "2020–2026", internalRank = 1, scoreInRelation = 98.4)
        g.link("ent_eng_kenji", "ent_technova_corp", EntityRelationType.ENGINEERED_AT, BiText("كبير مهندسي شرائح 2 نانومتر", "Principal 2nm Chip Architect"), BiText("أفضل مهندس #01 · شرائح 2nm", "Top Engineer #01 · 2nm Silicon"), "2019–2026", internalRank = 1, scoreInRelation = 99.3)
        g.link("ent_exec_karim", "ent_technova_corp", EntityRelationType.EXECUTIVE_AT, BiText("الرئيس التنفيذي العالمي", "Global CEO"), BiText("أفضل مدير #01 · قيادة عالمية", "Top Executive #01 · Global CEO"), "2018–2026", internalRank = 1, scoreInRelation = 99.0)
        g.link("ent_novacore_q9", "ent_technova_corp", EntityRelationType.MANUFACTURED_BY, BiText("معالج رائد من تصنيع تيك نوفا", "Flagship Silicon by TechNova"), BiText("أفضل منتج #01 · NovaCore Q9", "Top Product #01 · NovaCore Q9"), "2026", internalRank = 1, scoreInRelation = 98.9)
        g.link("ent_heliocell_2028", "ent_technova_corp", EntityRelationType.MANUFACTURED_BY, BiText("بطارية صلبة من تطوير تيك نوفا", "Solid-State Pack by TechNova"), BiText("أفضل منتج #02 · HelioCell", "Top Product #02 · HelioCell"), "2026–2028", internalRank = 2, scoreInRelation = 97.4)
        g.link("ent_eng_kenji", "ent_novacore_q9", EntityRelationType.CREATED_WORK, BiText("مصمم معمارية NovaCore Q9", "Lead Architect of NovaCore Q9"), BiText("صممه المهندس كينجي ساتو", "Designed by Kenji Sato"), "2025–2026")

        // Car (Apex GT-R Electric) <-> Manufacturer Company (Apex Mobility AG)
        g.link("ent_apex_gt", "ent_apex_motors", EntityRelationType.MANUFACTURED_BY, BiText("تصنيع أبيكس موبيليتي الألمانية", "Manufactured by Apex Mobility AG"), BiText("السيارة الرائدة #01 · Apex GT-R", "Flagship Car #01 · Apex GT-R"), "2022–2026", internalRank = 1, scoreInRelation = 98.4)

        // 4. Append Rich Provenanced Achievements (Date + Location + Source + VerificationLevel)
        registry.appendAchievement(
            entityId = "ent_sadiki_college",
            title = BiText("تخريج 14 فائزاً بميداليات الأولمبياد الدولي للرياضيات", "Graduated 14 International Mathematical Olympiad Medalists"),
            dateIso = "2026-07-15",
            location = BiText("تونس العاصمة، تونس", "Tunis, Tunisia"),
            sourceAuthority = BiText("وزارة التربية التونسية وهيئة الأولمبياد الدولي", "Tunisian Ministry of Education & IMO Board"),
            verificationLevel = VerificationLevel.OFFICIAL_GOVERNMENT_SEAL,
            documentCode = "#TN-EDU-2026-88"
        )
        registry.appendAchievement(
            entityId = "ent_student_youssef",
            title = BiText("الميدالية الذهبية في الأولمبياد الدولي للرياضيات", "Gold Medal — International Mathematical Olympiad"),
            dateIso = "2024-07-20",
            location = BiText("تونس / باث، المملكة المتحدة", "Tunis / Bath, UK"),
            sourceAuthority = BiText("لجنة الأولمبياد الدولي للرياضيات", "IMO Official Verification Committee"),
            verificationLevel = VerificationLevel.PEER_REVIEWED,
            documentCode = "#IMO-2024-GOLD"
        )
        registry.appendAchievement(
            entityId = "ent_uni_khartoum",
            title = BiText("اعتماد مركز أبحاث القلب والأمراض المدارية كمرجع قاري", "Continental Reference Accreditation for Cardiac & Tropical Research"),
            dateIso = "2026-10-05",
            location = BiText("الخرطوم، السودان", "Khartoum, Sudan"),
            sourceAuthority = BiText("اتحاد الجامعات الأفريقية", "Association of African Universities"),
            verificationLevel = VerificationLevel.INSTITUTIONAL_AUDIT,
            documentCode = "#AAU-2026-SD01"
        )
    }

    private fun additionalGraphEntities(): List<EntityRecord> = listOf(
        // University Template Showcase
        EntityRecord(
            id = "ent_uni_khartoum",
            typeId = BuiltInEntityTypes.UNIVERSITY.typeId,
            rank = 1,
            categoryId = "schools",
            type = EntityType.SCHOOL,
            name = BiText("جامعة الخرطوم", "University of Khartoum"),
            initials = "UK",
            countryOrOrigin = BiText("الخرطوم · السودان · أفريقيا", "Khartoum · Sudan · Africa"),
            score = 97.8,
            highlightMetric = BiText("أعرق جامعة بحثية في السودان · تأسست 1902", "Premier Research University in Sudan · Est. 1902"),
            summary = BiText("صرح أكاديمي وبحثي رائد يضم كليات الطب والهندسة والعلوم وخرّج أجيالاً من العلماء والأطباء.", "Flagship research university uniting historic faculties of medicine, engineering, and science."),
            proofCode = "#SD-UNI-1902",
            proofAuthority = BiText("اتحاد الجامعات الأفريقية والعربية", "Association of African & Arab Universities"),
            verifiedDate = "2026-10-05",
            badges = listOf(BiText("#01 جامعات السودان", "#01 Sudan Universities"), BiText("إرث منذ 1902", "Est. 1902")),
            history = listOf(
                HistoricalMilestone("1902", BiText("تأسيس كلية غردون التذكارية — نواة الجامعة", "Founded Gordon Memorial College"), BiText("الخرطوم", "Khartoum"), "#SD-UNI-1902"),
                HistoricalMilestone("1956", BiText("التحول الرسمي إلى جامعة الخرطوم المستقلة", "Chartered as University of Khartoum"), BiText("السودان", "Sudan"), "#SD-UNI-1956")
            ),
            templateDetails = EntityTemplateDetails.University(
                foundedYear = "1902",
                location = BiText("شارع النيل، الخرطوم، السودان", "Nile Avenue, Khartoum, Sudan"),
                chancellor = BiText("إدارة ومجلس أمناء جامعة الخرطوم", "Chancellery & Senate of UofK"),
                accreditations = listOf(
                    BiText("اعتماد اتحاد الجامعات الأفريقية #AAU-2026", "AAU Accreditation #AAU-2026"),
                    BiText("اعتماد المجلس الطبي العالمي لكلية الطب", "WFME Medical Faculty Recognition")
                ),
                rankingsSummary = listOf(
                    BiText("#01 جامعات السودان التاريخية", "#01 Historical Universities in Sudan"),
                    BiText("ضمن أفضل 25 جامعة بحثية في أفريقيا", "Top 25 Research Universities in Africa")
                )
            ),
            geoNodeId = "city:sd:khartoum",
            latitude = 15.6122,
            longitude = 32.5422,
            eventYear = 1902,
            classificationIds = listOf("cls_schools_excellence")
        ),
        // University Faculties (Standalone clickable entities)
        EntityRecord(
            id = "ent_faculty_medicine_uofk",
            typeId = BuiltInEntityTypes.INSTITUTION.typeId,
            rank = 1,
            categoryId = "institutions",
            type = EntityType.INSTITUTION,
            name = BiText("كلية الطب — جامعة الخرطوم", "Faculty of Medicine — UofK"),
            initials = "FM",
            countryOrOrigin = BiText("الخرطوم · السودان", "Khartoum · Sudan"),
            score = 98.9,
            highlightMetric = BiText("أول كلية طب حديثة في السودان (1924)", "First Modern Medical School in Sudan (1924)"),
            summary = BiText("مدرسة كتشنر الطبية سابقاً، مركز التميز السريري والأبحاث الطبية في شرق ووسط أفريقيا.", "Historic Kitchener School of Medicine leading clinical training and biomedical research."),
            proofCode = "#UOFK-MED-1924",
            proofAuthority = BiText("المجلس الطبي السوداني", "Sudan Medical Council"),
            verifiedDate = "2026-09-12",
            badges = listOf(BiText("كلية رائدة", "Flagship Faculty")),
            history = listOf(HistoricalMilestone("1924", BiText("تأسيس مدرسة الطب بالخرطوم", "Founding of Khartoum Medical School"), BiText("الخرطوم", "Khartoum"), "#UOFK-MED-1924")),
            templateDetails = EntityTemplateDetails.GenericExtensible(
                typeDisplayLabel = BiText("كلية جامعية", "University Faculty"),
                establishedOrRelease = "1924",
                locationOrOrigin = BiText("الخرطوم، السودان", "Khartoum, Sudan"),
                attributes = listOf(BiText("الأقسام السريرية", "Clinical Depts") to BiText("18 قسماً", "18 Depts")),
                awards = listOf(BiText("اعتماد التعليم الطبي الإقليمي", "Regional Medical Education Award")),
                certifications = listOf(BiText("شهادة الاعتماد الطبي #UOFK-MED-1924", "Medical Seal #UOFK-MED-1924"))
            ),
            geoNodeId = "city:sd:khartoum",
            eventYear = 1924
        ),
        EntityRecord(
            id = "ent_faculty_eng_uofk",
            typeId = BuiltInEntityTypes.INSTITUTION.typeId,
            rank = 2,
            categoryId = "institutions",
            type = EntityType.INSTITUTION,
            name = BiText("كلية الهندسة والعمارة — جامعة الخرطوم", "Faculty of Engineering — UofK"),
            initials = "FE",
            countryOrOrigin = BiText("الخرطوم · السودان", "Khartoum · Sudan"),
            score = 97.4,
            highlightMetric = BiText("ريادة الهندسة المدنية والكهربائية منذ 1939", "Civil & Electrical Engineering Pioneer Since 1939"),
            summary = BiText("كلية هندسية رائدة خرّجت مهندسي البنية التحتية والطاقة في الإقليم.", "Leading engineering faculty producing regional infrastructure and power systems pioneers."),
            proofCode = "#UOFK-ENG-1939",
            proofAuthority = BiText("المجلس الهندسي السوداني", "Sudan Engineering Council"),
            verifiedDate = "2026-08-20",
            badges = listOf(BiText("تميز هندسي", "Engineering Honors")),
            history = listOf(HistoricalMilestone("1939", BiText("إطلاق مدرسة الهندسة بالخرطوم", "Established Engineering School"), BiText("الخرطوم", "Khartoum"), "#UOFK-ENG-1939")),
            templateDetails = EntityTemplateDetails.GenericExtensible(
                typeDisplayLabel = BiText("كلية جامعية", "University Faculty"),
                establishedOrRelease = "1939",
                locationOrOrigin = BiText("الخرطوم، السودان", "Khartoum, Sudan"),
                attributes = listOf(BiText("التخصصات الهندسية", "Disciplines") to BiText("9 تخصصات", "9 Programs")),
                awards = emptyList(),
                certifications = listOf(BiText("اعتماد المجلس الهندسي #UOFK-ENG-1939", "Engineering Council Seal #UOFK-ENG-1939"))
            ),
            geoNodeId = "city:sd:khartoum",
            eventYear = 1939
        ),
        // Students, Teachers, Principal linked to Sadiki College & UofK
        EntityRecord(
            id = "ent_student_youssef",
            typeId = BuiltInEntityTypes.PERSON.typeId,
            rank = 1,
            categoryId = "people",
            type = EntityType.PERSON,
            name = BiText("يوسف بن علي (طالب متفوق)", "Youssef Ben Ali (Top Scholar)"),
            initials = "YB",
            countryOrOrigin = BiText("تونس العاصمة · تونس", "Tunis · Tunisia"),
            score = 99.4,
            highlightMetric = BiText("#01 في تاريخ طلاب المدرسة الصادقية · ذهبية الرياضيات", "#01 Sadiki Student History · IMO Gold"),
            summary = BiText("طالب وباحث شاب في الرياضيات التطبيقية، حائز على الميدالية الذهبية الدولية ودرس بالمدرسة الصادقية وجامعة الخرطوم.", "Applied mathematics scholar and IMO gold medalist who studied at Sadiki College and University of Khartoum."),
            proofCode = "#STU-TN-2024-01",
            proofAuthority = BiText("أرشيف التميز الطلابي الموثق", "Verified Academic Scholars Registry"),
            verifiedDate = "2026-06-18",
            badges = listOf(BiText("أفضل طالب #01", "Top Student #01"), BiText("ذهبية الرياضيات", "IMO Gold")),
            history = listOf(
                HistoricalMilestone("2024", BiText("الميدالية الذهبية بالأولمبياد الدولي للرياضيات", "IMO Gold Medal"), BiText("تونس · العالم", "Tunisia · World"), "#IMO-2024-GOLD"),
                HistoricalMilestone("2022", BiText("المركز #01 في البكالوريا الوطنية بتونس", "Ranked #01 National Baccalaureate"), BiText("تونس العاصمة", "Tunis"), "#TN-BAC-2022")
            ),
            templateDetails = EntityTemplateDetails.Person(
                bio = BiText("نموذج حي لملف الطالب المترابط: يمكنك الانتقال مباشرة من ملفه إلى المدارس والجامعات التي درس فيها والاطلاع على كامل سجله التاريخي.", "Interconnected student profile linking directly to the schools and universities attended alongside immutable achievements."),
                nationality = BiText("تونس", "Tunisia"),
                peakRankTitle = BiText("#01 تاريخ المدرسة الصادقية", "#01 Sadiki College History"),
                certificates = listOf(BiText("شهادة الميدالية الذهبية #IMO-2024-GOLD", "IMO Gold Certificate #IMO-2024-GOLD"))
            ),
            geoNodeId = "city:tn:tunis",
            eventYear = 2024
        ),
        EntityRecord(
            id = "ent_student_amira",
            typeId = BuiltInEntityTypes.PERSON.typeId,
            rank = 2,
            categoryId = "people",
            type = EntityType.PERSON,
            name = BiText("أميرة الساحلي", "Amira Al-Sahli"),
            initials = "AS",
            countryOrOrigin = BiText("تونس · أفريقيا", "Tunisia · Africa"),
            score = 98.2,
            highlightMetric = BiText("#02 طلاب المدرسة الصادقية · أولمبياد الفيزياء", "#02 Sadiki History · Physics Olympiad"),
            summary = BiText("طالبة فيزياء متفوقة مثّلت المدرسة الصادقية وحققت إنجازات بحثية في الفيزياء الطبية.", "Honors physics student representing Sadiki College with verified biomedical physics research."),
            proofCode = "#STU-TN-2025-02",
            proofAuthority = BiText("سجل الأولمبياد العلمي", "Science Olympiad Registry"),
            verifiedDate = "2025-08-10",
            badges = listOf(BiText("أولمبياد الفيزياء", "Physics Medalist")),
            history = listOf(HistoricalMilestone("2025", BiText("الميدالية الفضية في أولمبياد الفيزياء الدولي", "IPhO Silver Medal"), BiText("تونس", "Tunisia"), "#IPHO-2025-02")),
            templateDetails = EntityTemplateDetails.Person(
                bio = BiText("متفوقة في الفيزياء التجريبية والعلوم الدقيقة.", "Distinguished student in experimental and medical physics."),
                nationality = BiText("تونس", "Tunisia"),
                peakRankTitle = BiText("#02 طلاب المدرسة الصادقية", "#02 Sadiki College Students"),
                certificates = listOf(BiText("شهادة أولمبياد الفيزياء #IPHO-2025-02", "Physics Seal #IPHO-2025-02"))
            ),
            geoNodeId = "city:tn:tunis",
            eventYear = 2025
        ),
        EntityRecord(
            id = "ent_student_tariq",
            typeId = BuiltInEntityTypes.PERSON.typeId,
            rank = 3,
            categoryId = "people",
            type = EntityType.PERSON,
            name = BiText("طارق المهدي", "Tariq Al-Mahdi"),
            initials = "TM",
            countryOrOrigin = BiText("تونس · أفريقيا", "Tunisia · Africa"),
            score = 97.1,
            highlightMetric = BiText("#03 طلاب الصادقية · بطل الروبوتات", "#03 Sadiki Students · Robotics Champion"),
            summary = BiText("قائد فريق الروبوتات المدرسي والفائز بجائزة الابتكار الهندسي للشباب.", "Captain of the school robotics squad and youth engineering innovation laureate."),
            proofCode = "#STU-TN-2026-03",
            proofAuthority = BiText("الاتحاد الأفريقي للروبوتات", "African Robotics Federation"),
            verifiedDate = "2026-04-12",
            badges = listOf(BiText("بطل الروبوتات", "Robotics Leader")),
            history = listOf(HistoricalMilestone("2026", BiText("المركز #01 في مسابقة الروبوتات القارية", "1st Place Continental Robotics"), BiText("أفريقيا", "Africa"), "#ARF-2026-01")),
            templateDetails = EntityTemplateDetails.Person(
                bio = BiText("مطور روبوتات تعليمية ومستشعرات ذكية.", "Young robotics builder and embedded systems innovator."),
                nationality = BiText("تونس", "Tunisia"),
                peakRankTitle = BiText("#03 طلاب المدرسة الصادقية", "#03 Sadiki College Students"),
                certificates = listOf(BiText("جائزة الروبوتات #ARF-2026-01", "Robotics Proof #ARF-2026-01"))
            ),
            geoNodeId = "city:tn:tunis",
            eventYear = 2026
        ),
        EntityRecord(
            id = "ent_teacher_mansour",
            typeId = BuiltInEntityTypes.PERSON.typeId,
            rank = 1,
            categoryId = "people",
            type = EntityType.PERSON,
            name = BiText("أ. منصور الشابي (كبير المعلمين)", "Prof. Mansour Al-Chabbi (Master Teacher)"),
            initials = "MC",
            countryOrOrigin = BiText("تونس العاصمة · تونس", "Tunis · Tunisia"),
            score = 99.1,
            highlightMetric = BiText("#01 أفضل المعلمين بالصادقية · 26 عاماً تدريس", "#01 Sadiki Master Teacher · 26 Yrs"),
            summary = BiText("معلم ومؤلف مناهج رياضيات درّب أجيالاً من الفائزين بالأولمبياد العلمي.", "Master mathematics educator who mentored generations of international olympiad laureates."),
            proofCode = "#TCH-TN-2026-01",
            proofAuthority = BiText("المجلس الوطني للمعلمين المتميزين", "National Master Educators Council"),
            verifiedDate = "2026-05-01",
            badges = listOf(BiText("أفضل معلم #01", "Top Teacher #01")),
            history = listOf(HistoricalMilestone("2025", BiText("جائزة أفضل معلم رياضيات مغاربياً", "Maghreb Best Mathematics Teacher Award"), BiText("تونس", "Tunisia"), "#TCH-TN-2025")),
            templateDetails = EntityTemplateDetails.Person(
                bio = BiText("أستاذ أول للرياضيات بالمدرسة الصادقية ومشرف على إعداد المتفوقين.", "Senior mathematics faculty mentor at Sadiki College."),
                nationality = BiText("تونس", "Tunisia"),
                peakRankTitle = BiText("#01 معلمي المدرسة الصادقية", "#01 Sadiki Teachers"),
                certificates = listOf(BiText("وسام التميز التربوي #TCH-TN-2026-01", "Educator Excellence Seal #TCH-TN-2026-01"))
            ),
            geoNodeId = "city:tn:tunis",
            eventYear = 2025
        ),
        EntityRecord(
            id = "ent_teacher_nadia",
            typeId = BuiltInEntityTypes.PERSON.typeId,
            rank = 2,
            categoryId = "people",
            type = EntityType.PERSON,
            name = BiText("أ. نادية القاسمي", "Ms. Nadia Al-Qasimi"),
            initials = "NQ",
            countryOrOrigin = BiText("تونس العاصمة · تونس", "Tunis · Tunisia"),
            score = 97.6,
            highlightMetric = BiText("#02 أفضل المعلمين · الفيزياء التجريبية", "#02 Top Teacher · Experimental Physics"),
            summary = BiText("معلمة فيزياء رائدة أسست مختبر التجارب البصرية بالمدرسة الصادقية.", "Physics educator who built the optics experimentation lab at Sadiki College."),
            proofCode = "#TCH-TN-2026-02",
            proofAuthority = BiText("هيئة التميز التربوي", "Educational Distinction Board"),
            verifiedDate = "2026-05-01",
            badges = listOf(BiText("معلمة متميزة #02", "Top Teacher #02")),
            history = listOf(HistoricalMilestone("2024", BiText("جائزة الابتكار في تدريس العلوم", "Science Pedagogy Innovation Prize"), BiText("تونس", "Tunisia"), "#TCH-TN-2024")),
            templateDetails = EntityTemplateDetails.Person(
                bio = BiText("أستاذة فيزياء تجريبية مشرفة على فرق البحث الطلابي.", "Experimental physics teacher mentoring student research teams."),
                nationality = BiText("تونس", "Tunisia"),
                peakRankTitle = BiText("#02 معلمي المدرسة الصادقية", "#02 Sadiki Teachers"),
                certificates = listOf(BiText("شهادة الابتكار التربوي #TCH-TN-2024", "Pedagogy Seal #TCH-TN-2024"))
            ),
            geoNodeId = "city:tn:tunis",
            eventYear = 2024
        ),
        EntityRecord(
            id = "ent_principal_hadi",
            typeId = BuiltInEntityTypes.PERSON.typeId,
            rank = 1,
            categoryId = "people",
            type = EntityType.PERSON,
            name = BiText("أ. الهادي بن عمار (مدير المدرسة)", "Hadi Ben Ammar (Principal)"),
            initials = "HB",
            countryOrOrigin = BiText("تونس العاصمة · تونس", "Tunis · Tunisia"),
            score = 98.8,
            highlightMetric = BiText("#01 أفضل المديرين · قيادة التحول الأكاديمي", "#01 Top Principal · Academic Modernization"),
            summary = BiText("مدير المدرسة الصادقية وقائد مبادرة رقمنة المختبرات والأرشيف التاريخي.", "Principal of Sadiki College leading lab modernization and historical archive digitization."),
            proofCode = "#PRN-TN-2026-01",
            proofAuthority = BiText("وزارة التربية التونسية", "Tunisian Ministry of Education"),
            verifiedDate = "2026-03-14",
            badges = listOf(BiText("أفضل مدير #01", "Top Principal #01")),
            history = listOf(HistoricalMilestone("2023", BiText("وسام القيادة المدرسية المتميزة", "Distinguished School Leadership Medal"), BiText("تونس", "Tunisia"), "#PRN-TN-2023")),
            templateDetails = EntityTemplateDetails.Person(
                bio = BiText("تربوي ومدير مدرسة متخصص في حوكمة المؤسسات التعليمية العريقة.", "Educational leader specializing in historic school governance."),
                nationality = BiText("تونس", "Tunisia"),
                peakRankTitle = BiText("#01 مديري المدارس في تونس", "#01 School Principals in Tunisia"),
                certificates = listOf(BiText("وسام القيادة التربوية #PRN-TN-2023", "Leadership Seal #PRN-TN-2023"))
            ),
            geoNodeId = "city:tn:tunis",
            eventYear = 2023
        ),
        // Company Talent (Clickable Profiles linked to TechNova Global)
        EntityRecord(
            id = "ent_emp_sara",
            typeId = BuiltInEntityTypes.PERSON.typeId,
            rank = 1,
            categoryId = "people",
            type = EntityType.PERSON,
            name = BiText("سارة العلي", "Sara Al-Ali"),
            initials = "SA",
            countryOrOrigin = BiText("زيورخ · سويسرا", "Zurich · Switzerland"),
            score = 98.4,
            highlightMetric = BiText("#01 أفضل موظفة في تيك نوفا العالمية 2026", "#01 Top Employee at TechNova Global 2026"),
            summary = BiText("قائدة برامج الابتكار والجودة التشغيلية داخل شركة تيك نوفا العالمية.", "Lead operational innovation specialist at TechNova Global."),
            proofCode = "#EMP-TN-2026-01",
            proofAuthority = BiText("سجل التدقيق المؤسسي — تيك نوفا", "TechNova Audited Talent Registry"),
            verifiedDate = "2026-10-18",
            badges = listOf(BiText("أفضل موظف #01", "Top Employee #01")),
            history = listOf(HistoricalMilestone("2026", BiText("جائزة التميز التشغيلي العالمي", "Global Operational Excellence Award"), BiText("زيورخ", "Zurich"), "#EMP-TN-2026-01")),
            templateDetails = EntityTemplateDetails.Person(
                bio = BiText("أفضل موظفة ابتكار في تيك نوفا لعام 2026 مع 7 مبادرات موثقة لخفض الفاقد الصناعي.", "Ranked #01 Innovation Employee at TechNova with 7 audited efficiency initiatives."),
                nationality = BiText("سويسرا / دولي", "Switzerland / International"),
                peakRankTitle = BiText("#01 موظفي تيك نوفا", "#01 TechNova Employees"),
                certificates = listOf(BiText("شهادة التميز المؤسسي #EMP-TN-2026-01", "Corporate Distinction #EMP-TN-2026-01"))
            ),
            geoNodeId = "city:ch:zurich",
            eventYear = 2026
        ),
        EntityRecord(
            id = "ent_eng_kenji",
            typeId = BuiltInEntityTypes.PERSON.typeId,
            rank = 1,
            categoryId = "people",
            type = EntityType.PERSON,
            name = BiText("كينجي ساتو (كبير المهندسين)", "Kenji Sato (Principal Engineer)"),
            initials = "KS",
            countryOrOrigin = BiText("زيورخ / طوكيو", "Zurich / Tokyo"),
            score = 99.3,
            highlightMetric = BiText("#01 أفضل مهندس شرائح 2nm · مصمم NovaCore Q9", "#01 2nm Chip Architect · NovaCore Q9 Creator"),
            summary = BiText("كبير مهندسي أشباه الموصلات في تيك نوفا والمبتكر الرئيسي لمعمارية معالج NovaCore Q9.", "Principal semiconductor architect at TechNova and chief designer of the NovaCore Q9 processor."),
            proofCode = "#ENG-TN-2026-01",
            proofAuthority = BiText("مختبر المعايير الهندسية الدولي", "International Silicon Standards Board"),
            verifiedDate = "2026-10-20",
            badges = listOf(BiText("أفضل مهندس #01", "Top Engineer #01"), BiText("12 براءة شرائح", "12 Silicon Patents")),
            history = listOf(HistoricalMilestone("2026", BiText("قيادة تصميم معالج NovaCore Q9 بدقة 2 نانومتر", "Architected 2nm NovaCore Q9 Silicon"), BiText("زيورخ · العالم", "Zurich · World"), "#ENG-TN-2026-01")),
            templateDetails = EntityTemplateDetails.Person(
                bio = BiText("مهندس معمارية شرائح دولي قاد فريق 2nm في تيك نوفا العالمية.", "International chip architect leading the 2nm foundry team at TechNova Global."),
                nationality = BiText("اليابان", "Japan"),
                peakRankTitle = BiText("#01 مهندسي تيك نوفا", "#01 TechNova Engineers"),
                certificates = listOf(BiText("اعتماد براءات الشرائح #ENG-TN-2026-01", "Silicon Patent Seal #ENG-TN-2026-01"))
            ),
            geoNodeId = "city:ch:zurich",
            eventYear = 2026
        ),
        EntityRecord(
            id = "ent_exec_karim",
            typeId = BuiltInEntityTypes.PERSON.typeId,
            rank = 1,
            categoryId = "people",
            type = EntityType.PERSON,
            name = BiText("كريم المنصوري (الرئيس التنفيذي)", "Karim Al-Mansouri (Global CEO)"),
            initials = "KM",
            countryOrOrigin = BiText("زيورخ · سويسرا", "Zurich · Switzerland"),
            score = 99.0,
            highlightMetric = BiText("#01 أفضل مدير تنفيذي تقني في أوروبا 2026", "#01 European Tech Executive 2026"),
            summary = BiText("الرئيس التنفيذي لشركة تيك نوفا العالمية، قاد التوسع في المعالجات الكمية والطاقة النظيفة.", "Chief Executive Officer of TechNova Global driving quantum silicon and clean energy expansion."),
            proofCode = "#EXEC-TN-2026-01",
            proofAuthority = BiText("مجلس الحوكمة المؤسسية الأوروبي", "European Corporate Governance Council"),
            verifiedDate = "2026-11-01",
            badges = listOf(BiText("أفضل مدير #01", "Top Executive #01")),
            history = listOf(HistoricalMilestone("2026", BiText("قيادة تيك نوفا لصدارة الشركات التقنية العالمية", "Led TechNova to #01 Global Tech Ranking"), BiText("أوروبا · العالم", "Europe · World"), "#EXEC-TN-2026-01")),
            templateDetails = EntityTemplateDetails.Person(
                bio = BiText("قائد تنفيذي عالمي في صناعة التقنيات المتقدمة وأشباه الموصلات.", "Global technology executive specializing in deep-tech scaling."),
                nationality = BiText("دولي", "International"),
                peakRankTitle = BiText("#01 مديري تيك نوفا · #01 أوروبا", "#01 TechNova Executives · #01 Europe"),
                certificates = listOf(BiText("شهادة القيادة التنفيذية #EXEC-TN-2026-01", "Executive Audit #EXEC-TN-2026-01"))
            ),
            geoNodeId = "city:ch:zurich",
            eventYear = 2026
        ),
        // Car Manufacturer Company (linked from Apex GT-R Electric)
        EntityRecord(
            id = "ent_apex_motors",
            typeId = BuiltInEntityTypes.COMPANY.typeId,
            rank = 4,
            categoryId = "companies",
            type = EntityType.COMPANY,
            name = BiText("أبيكس موبيليتي الألمانية (Apex Mobility AG)", "Apex Mobility AG"),
            initials = "AM",
            countryOrOrigin = BiText("شتوتغارت · ألمانيا", "Stuttgart · Germany"),
            score = 96.4,
            highlightMetric = BiText("مصنّع السيارة القياسية Apex GT-R الكهربائية", "Manufacturer of Record-Breaking Apex GT-R Electric"),
            summary = BiText("شركة هندسة سيارات كهربائية عالية الأداء مقرها شتوتغارت، صانعة سلسلة GT-R القياسية.", "High-performance electric automaker headquartered in Stuttgart, maker of the GT-R series."),
            proofCode = "#CORP-DE-2026-04",
            proofAuthority = BiText("اتحاد صناعة السيارات الأوروبي", "European Automotive Engineering Registry"),
            verifiedDate = "2026-11-12",
            badges = listOf(BiText("مصنّع سيارات رائد", "Premier Automaker")),
            history = listOf(HistoricalMilestone("2016", BiText("تأسيس أبيكس موبيليتي في شتوتغارت", "Founded Apex Mobility AG in Stuttgart"), BiText("ألمانيا", "Germany"), "#CORP-DE-2016")),
            templateDetails = EntityTemplateDetails.Company(
                foundedYear = "2016",
                sector = BiText("السيارات الكهربائية عالية الأداء", "High-Performance Electric Mobility"),
                headquarters = BiText("شتوتغارت، ألمانيا", "Stuttgart, Germany"),
                topEmployees = emptyList(),
                topExecutives = emptyList(),
                topEngineers = emptyList(),
                flagshipProducts = listOf(BiText("أبيكس GT-R الكهربائية — #01 السيارات", "Apex GT-R Electric — #01 Cars"))
            ),
            geoNodeId = "city:de:stuttgart",
            eventYear = 2016
        ),
        // Representative Entities across remaining 18+ types (Sports Team, Building, Invention, Artwork, Government Institution)
        EntityRecord(
            id = "ent_team_atlas_fc",
            typeId = BuiltInEntityTypes.SPORTS_TEAM.typeId,
            rank = 1,
            categoryId = "sports",
            type = EntityType.INSTITUTION,
            name = BiText("نادي أطلس الرياضي", "Atlas Athletic Club"),
            initials = "AT",
            countryOrOrigin = BiText("الرباط / أفريقيا", "Rabat · Africa"),
            score = 95.8,
            highlightMetric = BiText("بطل الكأس القارية 3 مرات متتالية", "3x Consecutive Continental Cup Winner"),
            summary = BiText("فريق رياضي محترف بسجل بطولات موثق عبر الأجيال.", "Professional athletic club with an audited multi-decade championship record."),
            proofCode = "#SPT-2026-01",
            proofAuthority = BiText("اتحاد التوثيق الرياضي القاري", "Continental Sports Verification Board"),
            verifiedDate = "2026-09-01",
            badges = listOf(BiText("فريق رياضي #01", "Sports Team #01")),
            history = listOf(HistoricalMilestone("2026", BiText("التتويج بالكأس القارية الثالثة", "Won 3rd Continental Cup"), BiText("أفريقيا", "Africa"), "#SPT-2026-01")),
            templateDetails = EntityTemplateDetails.GenericExtensible(
                typeDisplayLabel = BiText("فريق رياضي", "Sports Team"),
                establishedOrRelease = "1958",
                locationOrOrigin = BiText("شمال أفريقيا", "North Africa"),
                attributes = listOf(BiText("البطولات الرسمية", "Official Trophies") to BiText("24 بطولة", "24 Trophies")),
                awards = listOf(BiText("نادي العقد القاري", "Continental Club of the Decade")),
                certifications = listOf(BiText("سجل الاتحاد الرياضي #SPT-2026-01", "Federation Seal #SPT-2026-01"))
            ),
            geoNodeId = "continent:af",
            eventYear = 1958
        ),
        EntityRecord(
            id = "ent_bld_burj_khalifa",
            typeId = BuiltInEntityTypes.BUILDING.typeId,
            rank = 1,
            categoryId = "institutions",
            type = EntityType.INSTITUTION,
            name = BiText("برج خليفة", "Burj Khalifa"),
            initials = "BK",
            countryOrOrigin = BiText("دبي · الإمارات · آسيا", "Dubai · UAE · Asia"),
            score = 99.5,
            highlightMetric = BiText("أطول مبنى في تاريخ البشرية (828 متراً)", "Tallest Building in Human History (828m)"),
            summary = BiText("أيقونة معمارية وهندسية عالمية تحتفظ بالرقم القياسي العالمي للارتفاع منذ عام 2010.", "Global architectural and structural icon holding the verified world height record since 2010."),
            proofCode = "#BLD-AE-2010-01",
            proofAuthority = BiText("مجلس المباني الشاهقة العالمي", "Council on Tall Buildings & Urban Habitat"),
            verifiedDate = "2010-01-04",
            badges = listOf(BiText("رقم قياسي عالمي", "World Record"), BiText("مبنى تاريخي", "Landmark")),
            history = listOf(HistoricalMilestone("2010", BiText("الافتتاح الرسمي واعتماد ارتفاع 828 متراً", "Inauguration & Certified 828m Height"), BiText("دبي · العالم", "Dubai · World"), "#BLD-AE-2010-01")),
            templateDetails = EntityTemplateDetails.GenericExtensible(
                typeDisplayLabel = BiText("مبنى / معلم معماري", "Building / Architectural Landmark"),
                establishedOrRelease = "2010",
                locationOrOrigin = BiText("دبي، الإمارات العربية المتحدة", "Dubai, UAE"),
                attributes = listOf(
                    BiText("الارتفاع الموثق", "Certified Height") to BiText("828 م", "828 m"),
                    BiText("الطوابق", "Floors") to BiText("163 طابقاً", "163 Floors")
                ),
                awards = listOf(BiText("أيقونة العمارة للقرن الحادي والعشرين", "21st Century Architectural Icon")),
                certifications = listOf(BiText("توثيق مجلس المباني الشاهقة #BLD-AE-2010-01", "CTBUH Certified #BLD-AE-2010-01"))
            ),
            geoNodeId = "city:ae:dubai",
            latitude = 25.1972,
            longitude = 55.2744,
            eventYear = 2010
        ),
        EntityRecord(
            id = "ent_nile_grid_sd",
            typeId = BuiltInEntityTypes.COMPANY.typeId,
            rank = 1,
            categoryId = "companies",
            type = EntityType.COMPANY,
            name = BiText("شركة النيل للطاقة والتقنية (NileGrid)", "NileGrid Energy & Tech"),
            initials = "NG",
            countryOrOrigin = BiText("الخرطوم · السودان · أفريقيا", "Khartoum · Sudan · Africa"),
            score = 96.4,
            highlightMetric = BiText("أكبر شبكة طاقة شمسية ذكية في السودان خلال العقد الحالي", "Largest Smart Solar Microgrid in Sudan (2020–2026)"),
            summary = BiText("شركة هندسية وطاقية رائدة في السودان طوّرت شبكات الطاقة الشمسية الذكية للمستشفيات والمصانع بفعالية موثّقة.", "Leading Sudanese energy and engineering enterprise pioneering verified smart solar microgrids for hospitals and industry."),
            proofCode = "#SD-CORP-2026-01",
            proofAuthority = BiText("هيئة التوثيق الصناعي والطاقة بأفريقيا", "Africa Industrial & Energy Verification Council"),
            verifiedDate = "2026-10-18",
            badges = listOf(BiText("#01 السودان · العقد الحالي", "#01 Sudan · Current Decade"), BiText("موثق رسمياً", "Verified")),
            history = listOf(
                HistoricalMilestone("2026", BiText("تغطية 140 مستشفى ومنشأة بالطاقة النظيفة المستدامة", "Powered 140 Hospitals with Clean Resilient Grids"), BiText("الخرطوم · السودان", "Khartoum · Sudan"), "#SD-CORP-2026-01"),
                HistoricalMilestone("2023", BiText("جائزة الابتكار الصناعي لشرق أفريقيا", "East Africa Industrial Innovation Award"), BiText("أفريقيا", "Africa"), "#AF-IND-2023-14")
            ),
            templateDetails = EntityTemplateDetails.Company(
                foundedYear = "2021",
                sector = BiText("الطاقة النظيفة والبنية الهندسية الذكية", "Clean Energy & Smart Grid Engineering"),
                headquarters = BiText("الخرطوم، السودان", "Khartoum, Sudan"),
                topEmployees = listOf(CompanyTalentMember(BiText("م. عثمان البدوي", "Eng. Osman Al-Badawi"), BiText("رئيس مهندسي الشبكات", "Chief Grid Architect"), "#01")),
                topExecutives = listOf(CompanyTalentMember(BiText("د. مريم الطيب", "Dr. Mariam Al-Tayeb"), BiText("الرئيسة التنفيذية", "Chief Executive Officer"), "#01")),
                topEngineers = listOf(CompanyTalentMember(BiText("م. مهند عبد الله", "Eng. Mohanad Abdalla"), BiText("مهندس أنظمة تخزين الطاقة", "Lead Battery Systems Engineer"), "#01")),
                flagshipProducts = listOf(BiText("منصة النيل الذكية للطاقة الشمسية NG-Solar", "NileGrid Smart Solar OS"))
            ),
            geoNodeId = "city:sd:khartoum",
            latitude = 15.5007,
            longitude = 32.5599,
            eventYear = 2026,
            classificationIds = listOf("cls_global_companies")
        ),
        EntityRecord(
            id = "ent_sudatech_cloud_sd",
            typeId = BuiltInEntityTypes.COMPANY.typeId,
            rank = 2,
            categoryId = "companies",
            type = EntityType.COMPANY,
            name = BiText("مجموعة سوداتك السحابية (SudaTech)", "SudaTech Cloud Group"),
            initials = "ST",
            countryOrOrigin = BiText("الخرطوم · السودان · أفريقيا", "Khartoum · Sudan · Africa"),
            score = 93.8,
            highlightMetric = BiText("بنية سحابية ومدفوعات رقمية بنسبة توفر 99.97%", "Cloud & Digital Fintech Core · 99.97% Uptime"),
            summary = BiText("شركة تقنية سودانية متخصصة في الحوسبة السحابية والبنية الرقمية للمؤسسات التعليمية والصحية خلال العقد الحالي.", "Sudanese technology company specializing in resilient cloud infrastructure and fintech rails for institutions across the current decade."),
            proofCode = "#SD-CORP-2026-02",
            proofAuthority = BiText("سجل التحول الرقمي الأفريقي", "African Digital Infrastructure Ledger"),
            verifiedDate = "2026-09-10",
            badges = listOf(BiText("المركز #02 السودان", "Rank #02 Sudan"), BiText("توثيق تقني", "Tech Verified")),
            history = listOf(
                HistoricalMilestone("2025", BiText("إطلاق سحابة البيانات الصحية الموحدة في الخرطوم", "Launched Unified Health Cloud in Khartoum"), BiText("السودان", "Sudan"), "#SD-CORP-2026-02")
            ),
            templateDetails = EntityTemplateDetails.Company(
                foundedYear = "2022",
                sector = BiText("الحوسبة السحابية والبرمجيات المالية", "Cloud Computing & Fintech Infrastructure"),
                headquarters = BiText("الخرطوم، السودان", "Khartoum, Sudan"),
                topEmployees = listOf(CompanyTalentMember(BiText("آلاء حسن", "Alaa Hassan"), BiText("مديرة هندسة السحابة", "Director of Cloud Reliability"), "#01")),
                topExecutives = listOf(CompanyTalentMember(BiText("وليد التجاني", "Waleed Al-Tijani"), BiText("المؤسس والمدير العام", "Founder & Managing Director"), "#01")),
                topEngineers = listOf(CompanyTalentMember(BiText("حسام الدين نور", "Husameldin Nour"), BiText("كبير مهندسي الأمن السيبراني", "Principal Security Engineer"), "#01")),
                flagshipProducts = listOf(BiText("سحابة سوداتك المؤسسية SudaCloud", "SudaCloud Enterprise"))
            ),
            geoNodeId = "city:sd:khartoum",
            latitude = 15.5120,
            longitude = 32.5510,
            eventYear = 2025,
            classificationIds = listOf("cls_global_companies")
        )
    )
}
