package com.example.data

import com.example.model.*

object DemoLedgerData {

    val categories: List<CategoryItem> = listOf(
        CategoryItem("doctors", BiText("الأطباء", "Doctors"), BiText("أفضل 100 طبيب", "Top 100 Doctors"), CategoryGroup.HUMAN_INSTITUTIONAL, "local_hospital", true, "54K"),
        CategoryItem("people", BiText("الأشخاص", "People"), BiText("أفضل 100 شخص", "Top 100 People"), CategoryGroup.HUMAN_INSTITUTIONAL, "person", true, "142K"),
        CategoryItem("companies", BiText("الشركات", "Companies"), BiText("أفضل 100 شركة", "Top 100 Companies"), CategoryGroup.HUMAN_INSTITUTIONAL, "apartment", true, "68K"),
        CategoryItem("schools", BiText("المدارس والجامعات", "Schools & Univs"), BiText("أفضل 100 مدرسة", "Top 100 Schools"), CategoryGroup.HUMAN_INSTITUTIONAL, "school", true, "34K"),
        CategoryItem("hospitals", BiText("المستشفيات", "Hospitals"), BiText("أفضل 100 مستشفى", "Top 100 Hospitals"), CategoryGroup.HUMAN_INSTITUTIONAL, "local_hospital", true, "19K"),
        CategoryItem("products", BiText("المنتجات", "Products"), BiText("أفضل 100 منتج", "Top 100 Products"), CategoryGroup.TECH_INDUSTRIAL, "inventory_2", true, "215K"),
        CategoryItem("cars", BiText("السيارات", "Cars"), BiText("أفضل 100 سيارة", "Top 100 Cars"), CategoryGroup.TECH_INDUSTRIAL, "directions_car", true, "12.4K"),
        CategoryItem("phones", BiText("الهواتف", "Phones"), BiText("أفضل 100 هاتف", "Top 100 Phones"), CategoryGroup.TECH_INDUSTRIAL, "smartphone", true, "8.9K"),
        CategoryItem("games", BiText("الألعاب", "Gaming"), BiText("أفضل 100 لاعب", "Top 100 Players"), CategoryGroup.CULTURE_SPORTS, "sports_esports", true, "96K"),
        CategoryItem("institutions", BiText("المؤسسات", "Institutions"), BiText("أفضل 100 مؤسسة", "Top 100 Institutions"), CategoryGroup.HUMAN_INSTITUTIONAL, "account_balance", true, "27K"),
        CategoryItem("animals", BiText("الحيوانات", "Animals"), BiText("أفضل 100 حيوان", "Top 100 Animals"), CategoryGroup.CULTURE_SPORTS, "pets", true, "15K"),
        CategoryItem("stores", BiText("المتاجر", "Stores"), BiText("أفضل 100 متجر", "Top 100 Stores"), CategoryGroup.HUMAN_INSTITUTIONAL, "storefront", false, "41K"),
        CategoryItem("sports", BiText("الرياضة", "Sports"), BiText("أفضل 100 رياضي", "Top 100 Athletes"), CategoryGroup.CULTURE_SPORTS, "sports_soccer", false, "58K"),
        CategoryItem("arts", BiText("الفنون", "Arts"), BiText("أفضل 100 عمل فني", "Top 100 Artworks"), CategoryGroup.CULTURE_SPORTS, "palette", false, "31K"),
        CategoryItem("science", BiText("العلوم", "Science"), BiText("أفضل 100 إنجاز علمي", "Top 100 Discoveries"), CategoryGroup.TECH_INDUSTRIAL, "science", false, "22K"),
        CategoryItem("technology", BiText("التكنولوجيا", "Technology"), BiText("أفضل 100 ابتكار تقني", "Top 100 Tech"), CategoryGroup.TECH_INDUSTRIAL, "memory", false, "49K")
    )

    val entities: List<EntityRecord> = listOf(
        // Esports / Free Fire Europe 2026 Top 6 (Matches uploaded RankingResults.html)
        EntityRecord(
            id = "ent_alex_falco",
            rank = 1,
            categoryId = "games",
            type = EntityType.GAME_PLAYER,
            name = BiText("أليكس فالكو (Alex Falco)", "Alex Falco"),
            initials = "AF",
            countryOrOrigin = BiText("المملكة المتحدة · أوروبا", "United Kingdom · Europe"),
            score = 99.4,
            highlightMetric = BiText("بطل السلسلة الأوروبية · 4 بطولات كبرى", "EU Series Champion · 4 Major Titles"),
            summary = BiText("أعلى لاعب Free Fire تصنيفاً في أوروبا لعام 2026 بمعدل دقة قياسي وسجل خالٍ من الهزائم في النهائيات.", "Highest-ranked Free Fire competitor in Europe for 2026 with record accuracy and undefeated finals streak."),
            proofCode = "#EU-2026-01",
            proofAuthority = BiText("لجنة الرياضات الإلكترونية الأوروبية الموثقة", "European Verified Esports Ledger"),
            verifiedDate = "2026-11-24",
            badges = listOf(BiText("تاج المركز الأول", "Rank #1 Crown"), BiText("إثبات رسمي", "Official Proof"), BiText("أوروبا 2026", "Europe 2026")),
            history = listOf(
                HistoricalMilestone("2026", BiText("المركز #01 في تصنيف أوروبا Free Fire", "Rank #01 Europe Free Fire Leaderboard"), BiText("أوروبا", "Europe"), "#EU-2026-01"),
                HistoricalMilestone("2025", BiText("أفضل معدل إقصاء في بطولة برلين", "Highest Elimination Ratio — Berlin Open"), BiText("ألمانيا", "Germany"), "#DE-2025-44"),
                HistoricalMilestone("2024", BiText("الصعود لأفضل 10 لاعبين عالمياً", "Entered Global Top 10 Roster"), BiText("العالم", "World"), "#GL-2024-09")
            ),
            templateDetails = EntityTemplateDetails.Person(
                bio = BiText("قائد تكتيكي محترف في منافسات Free Fire الأوروبية، حقق 4 ألقاب كبرى متتالية موثقة في السجل التاريخي لنظام AL RED LINE.", "Professional tactical captain in European Free Fire tournaments with 4 consecutive major titles verified in AL RED LINE."),
                nationality = BiText("المملكة المتحدة", "United Kingdom"),
                peakRankTitle = BiText("#01 أوروبا · #03 العالم", "#01 Europe · #03 World"),
                certificates = listOf(
                    BiText("شهادة البطولة الأوروبية الرسمية #EU-2026-01", "Official EU Championship Certificate #EU-2026-01"),
                    BiText("وثيقة النزاهة التنافسية ومكافحة التلاعب #AT-992", "Competitive Integrity Audit #AT-992")
                )
            ),
            geoNodeId = "city:gb:london",
            latitude = 51.5072,
            longitude = -0.1276,
            eventYear = 2026,
            eventMonth = 11,
            eventDay = 24,
            isProjected = false,
            classificationIds = listOf("cls_free_fire_players")
        ),
        EntityRecord(
            id = "ent_marcus_red",
            rank = 2,
            categoryId = "games",
            type = EntityType.GAME_PLAYER,
            name = BiText("ماركوس ريد", "Marcus Red"),
            initials = "MR",
            countryOrOrigin = BiText("ألمانيا · أوروبا", "Germany · Europe"),
            score = 96.8,
            highlightMetric = BiText("324 إقصاء موثق", "324 Verified Eliminations"),
            summary = BiText("صاحب أعلى رصيد إقصاء فردي في جولات التأهيل الأوروبية خلال عام 2026.", "Holder of the highest individual elimination tally across 2026 European qualifiers."),
            proofCode = "#EU-2026-02",
            proofAuthority = BiText("سجل الاتحاد الأوروبي للألعاب التنافسية", "EU Competitive Gaming Registry"),
            verifiedDate = "2026-11-20",
            badges = listOf(BiText("وصيف أوروبا", "Europe Runner-Up"), BiText("إثبات موثق", "Verified Proof")),
            history = listOf(
                HistoricalMilestone("2026", BiText("المركز #02 في أوروبا — 324 إقصاء", "Rank #02 Europe — 324 Eliminations"), BiText("أوروبا", "Europe"), "#EU-2026-02"),
                HistoricalMilestone("2025", BiText("بطل ألمانيا الوطني", "Germany National Champion"), BiText("ألمانيا", "Germany"), "#DE-2025-01")
            ),
            templateDetails = EntityTemplateDetails.Person(
                bio = BiText("نجم هجومي ألماني يتميز بسرعة الاستجابة وتصدر إحصاءات الإقصاء في البطولات المعتمدة.", "German offensive specialist recognized for lightning reflexes and leading tournament elimination charts."),
                nationality = BiText("ألمانيا", "Germany"),
                peakRankTitle = BiText("#01 ألمانيا · #02 أوروبا", "#01 Germany · #02 Europe"),
                certificates = listOf(BiText("سجل الإقصاءات الموثق #EU-2026-02", "Verified Elimination Ledger #EU-2026-02"))
            ),
            geoNodeId = "city:de:berlin",
            latitude = 52.5200,
            longitude = 13.4050,
            eventYear = 2026,
            eventMonth = 11,
            eventDay = 20,
            isProjected = false,
            classificationIds = listOf("cls_free_fire_players")
        ),
        EntityRecord(
            id = "ent_elena_nova",
            rank = 3,
            categoryId = "games",
            type = EntityType.GAME_PLAYER,
            name = BiText("إيلينا نوفا", "Elena Nova"),
            initials = "EN",
            countryOrOrigin = BiText("فرنسا · أوروبا", "France · Europe"),
            score = 94.2,
            highlightMetric = BiText("أعلى نسبة فوز 68.4%", "Top Win Rate 68.4%"),
            summary = BiText("متخصصة استراتيجية حققت أعلى نسبة فوز صافية في بطولات الفرق الأوروبية.", "Strategic specialist achieving the highest net win ratio across European squad championships."),
            proofCode = "#EU-2026-03",
            proofAuthority = BiText("هيئة التوثيق الرياضي بباريس", "Paris Esports Verification Board"),
            verifiedDate = "2026-11-18",
            badges = listOf(BiText("المركز الثالث", "Rank #03 Podium"), BiText("أعلى نسبة فوز", "Top Win Ratio")),
            history = listOf(
                HistoricalMilestone("2026", BiText("المركز #03 في التصنيف الأوروبي", "Rank #03 European Standing"), BiText("أوروبا", "Europe"), "#EU-2026-03")
            ),
            templateDetails = EntityTemplateDetails.Person(
                bio = BiText("لاعبة فرنسية متميزة في قيادة الفرق وتحليل الخرائط التكتيكية بدقة عالية.", "French squad strategist celebrated for endgame positioning and high win consistency."),
                nationality = BiText("فرنسا", "France"),
                peakRankTitle = BiText("#01 فرنسا · #03 أوروبا", "#01 France · #03 Europe"),
                certificates = listOf(BiText("تقرير نسبة الفوز المعتمد #EU-2026-03", "Certified Win Rate Audit #EU-2026-03"))
            ),
            geoNodeId = "city:fr:paris",
            latitude = 48.8566,
            longitude = 2.3522,
            eventYear = 2026,
            eventMonth = 11,
            eventDay = 18,
            isProjected = false,
            classificationIds = listOf("cls_free_fire_players")
        ),
        EntityRecord(
            id = "ent_tareq_zain",
            rank = 4,
            categoryId = "games",
            type = EntityType.GAME_PLAYER,
            name = BiText("طارق زين", "Tareq Zain"),
            initials = "TZ",
            countryOrOrigin = BiText("إسبانيا · أوروبا", "Spain · Europe"),
            score = 91.7,
            highlightMetric = BiText("إثبات موثق · 19 جولة نهائية", "Verified Proof · 19 Finals"),
            summary = BiText("ثبات استثنائي عبر 19 بطولة أوروبية متتالية.", "Exceptional consistency across 19 consecutive European finals."),
            proofCode = "#EU-2026-04",
            proofAuthority = BiText("سجل مدريد التنافسي", "Madrid Competitive Ledger"),
            verifiedDate = "2026-11-15",
            badges = listOf(BiText("إثبات موثق", "Verified")),
            history = listOf(HistoricalMilestone("2026", BiText("المركز #04 أوروبياً", "Rank #04 Europe"), BiText("إسبانيا", "Spain"), "#EU-2026-04")),
            templateDetails = EntityTemplateDetails.Person(
                bio = BiText("محترف ألعاب إلكترونية في إسبانيا يتمتع بأعلى سجل ثبات في المراكز الخمسة الأولى.", "Spanish esports pro with unmatched top-five tournament consistency."),
                nationality = BiText("إسبانيا", "Spain"),
                peakRankTitle = BiText("#01 إسبانيا · #04 أوروبا", "#01 Spain · #04 Europe"),
                certificates = listOf(BiText("شهادة السجل الأوروبي #EU-2026-04", "EU Ledger Record #EU-2026-04"))
            ),
            geoNodeId = "city:es:madrid",
            latitude = 40.4168,
            longitude = -3.7038,
            eventYear = 2026,
            eventMonth = 11,
            eventDay = 15,
            isProjected = false,
            classificationIds = listOf("cls_free_fire_players")
        ),
        EntityRecord(
            id = "ent_lucas_kane",
            rank = 5,
            categoryId = "games",
            type = EntityType.GAME_PLAYER,
            name = BiText("لوكاس كين", "Lucas Kane"),
            initials = "LK",
            countryOrOrigin = BiText("إيطاليا · أوروبا", "Italy · Europe"),
            score = 89.5,
            highlightMetric = BiText("أفضل قناص موثق", "Verified Top Sniper"),
            summary = BiText("متصدر دقة التصويب بعيد المدى لعام 2026.", "Leader in long-range precision metrics for 2026."),
            proofCode = "#EU-2026-05",
            proofAuthority = BiText("لجنة ميلانو للتحقق", "Milan Verification Committee"),
            verifiedDate = "2026-11-12",
            badges = listOf(BiText("دقة عالية", "Precision")),
            history = listOf(HistoricalMilestone("2026", BiText("المركز #05 أوروبياً", "Rank #05 Europe"), BiText("إيطاليا", "Italy"), "#EU-2026-05")),
            templateDetails = EntityTemplateDetails.Person(
                bio = BiText("لاعب إيطالي متخصص في المواجهات بعيدة المدى والبطولات الإقليمية.", "Italian marksman specializing in long-range tactical engagements."),
                nationality = BiText("إيطاليا", "Italy"),
                peakRankTitle = BiText("#01 إيطاليا · #05 أوروبا", "#01 Italy · #05 Europe"),
                certificates = listOf(BiText("شهادة دقة التصويب #EU-2026-05", "Precision Audit #EU-2026-05"))
            ),
            geoNodeId = "city:it:milan",
            latitude = 45.4642,
            longitude = 9.1900,
            eventYear = 2026,
            eventMonth = 11,
            eventDay = 12,
            isProjected = false,
            classificationIds = listOf("cls_free_fire_players")
        ),
        EntityRecord(
            id = "ent_sofia_art",
            rank = 6,
            categoryId = "games",
            type = EntityType.GAME_PLAYER,
            name = BiText("صوفيا أرت", "Sofia Art"),
            initials = "SA",
            countryOrOrigin = BiText("السويد · أوروبا", "Sweden · Europe"),
            score = 88.1,
            highlightMetric = BiText("أفضل دعم تكتيكي", "Top Tactical Support"),
            summary = BiText("أعلى تقييم دعم جماعي في دوري الشمال الأوروبي.", "Highest team support rating in the Nordic League."),
            proofCode = "#EU-2026-06",
            proofAuthority = BiText("سجل ستوكهولم للألعاب", "Stockholm Gaming Registry"),
            verifiedDate = "2026-11-10",
            badges = listOf(BiText("بطلة الشمال", "Nordic Leader")),
            history = listOf(HistoricalMilestone("2026", BiText("المركز #06 أوروبياً", "Rank #06 Europe"), BiText("السويد", "Sweden"), "#EU-2026-06")),
            templateDetails = EntityTemplateDetails.Person(
                bio = BiText("قائدة دعم تكتيكي من السويد حاصلة على أعلى نقاط تعاون جماعي موثقة.", "Swedish tactical support leader with the highest verified assist index."),
                nationality = BiText("السويد", "Sweden"),
                peakRankTitle = BiText("#01 السويد · #06 أوروبا", "#01 Sweden · #06 Europe"),
                certificates = listOf(BiText("شهادة دوري الشمال #EU-2026-06", "Nordic League Proof #EU-2026-06"))
            ),
            geoNodeId = "city:se:stockholm",
            latitude = 59.3293,
            longitude = 18.0686,
            eventYear = 2026,
            eventMonth = 11,
            eventDay = 10,
            isProjected = false,
            classificationIds = listOf("cls_free_fire_players")
        ),
        EntityRecord(
            id = "ent_viktor_2027",
            rank = 7,
            categoryId = "games",
            type = EntityType.GAME_PLAYER,
            name = BiText("فيكتور كروز (توقع 2027)", "Viktor Cruz (2027 Forecast)"),
            initials = "VC",
            countryOrOrigin = BiText("باريس · فرنسا · أوروبا", "Paris · France · Europe"),
            score = 95.6,
            highlightMetric = BiText("إنجاز متوقع لموسم أوروبا 2027", "Projected EU 2027 Season Leader"),
            summary = BiText("تصنيف مستقبلي متوقع بناءً على منحنى الصعود التنافسي في التصفيات الأوروبية.", "Projected 2027 ranking milestone based on verified competitive trajectory across European qualifiers."),
            proofCode = "#EU-2027-PROJ",
            proofAuthority = BiText("نموذج التنبؤ الموثق — AL RED LINE", "AL RED LINE Verified Forecast Model"),
            verifiedDate = "2027-06-01",
            badges = listOf(BiText("إنجاز متوقع 2027", "Projected 2027"), BiText("أوروبا", "Europe")),
            history = listOf(
                HistoricalMilestone("2027", BiText("توقع تصدر سلسلة باريس الأوروبية", "Projected Paris EU Series Leader"), BiText("باريس · أوروبا", "Paris · Europe"), "#EU-2027-PROJ", isProjected = true)
            ),
            templateDetails = EntityTemplateDetails.Person(
                bio = BiText("موهبة أوروبية صاعدة مرشحة لتصدر تصنيفات 2027 وفق معيار الأداء المتصاعد.", "Rising European contender forecast for 2027 podium standings."),
                nationality = BiText("فرنسا", "France"),
                peakRankTitle = BiText("توقع #01 باريس · #02 أوروبا", "Projected #01 Paris · #02 Europe"),
                certificates = listOf(BiText("مؤشر التوقع التنافسي #EU-2027-PROJ", "Competitive Forecast Index #EU-2027-PROJ"))
            ),
            geoNodeId = "city:fr:paris",
            latitude = 48.8566,
            longitude = 2.3522,
            eventYear = 2027,
            eventMonth = 6,
            eventDay = 15,
            isProjected = true,
            classificationIds = listOf("cls_free_fire_players")
        ),

        // Home Elite Spotlight & Multi-Category Entities (Company, People, Institution, Car, Phone, Hospital, School)
        EntityRecord(
            id = "ent_saad_siddiq",
            rank = 1,
            categoryId = "people",
            type = EntityType.PERSON,
            name = BiText("سعد صديق", "Saad Siddiq"),
            initials = "SS",
            countryOrOrigin = BiText("مؤسس ورؤيوي · العالم", "Founder & Visionary · Global"),
            score = 99.8,
            highlightMetric = BiText("معمارية التصنيف المكاني والزماني", "Spatiotemporal Architecture Pioneer"),
            summary = BiText("رائد في تصميم أنظمة التصنيف العالمية والهوية الرقمية التوثيقية.", "Pioneer in global spatiotemporal ranking architectures and verifiable digital distinction."),
            proofCode = "#GL-2026-SD01",
            proofAuthority = BiText("السجل التأسيسي لـ SD GENESIS", "SD GENESIS Founding Registry"),
            verifiedDate = "2026-11-24",
            badges = listOf(BiText("النخبة العالمية #01", "Global Elite #01"), BiText("توثيق تأسيسي", "Founding Seal")),
            history = listOf(
                HistoricalMilestone("2026", BiText("إطلاق الرؤية البصرية لنظام AL RED LINE", "Launched AL RED LINE Visual Architecture"), BiText("العالم", "World"), "#GL-2026-SD01"),
                HistoricalMilestone("2025", BiText("تطوير معيار التصنيف ثنائي المحور (زمان × مكان)", "Designed Dual-Axis Spatiotemporal Standard"), BiText("النصف الشرقي", "Eastern Hemisphere"), "#GL-2025-88")
            ),
            templateDetails = EntityTemplateDetails.Person(
                bio = BiText("مصمم أنظمة ورائد منتجات رقمية يركز على توثيق الإنجازات البشرية والمؤسسية بمعايير موضوعية خالدة.", "Systems architect and digital product visionary focused on objective historical recognition across space and time."),
                nationality = BiText("عالمي", "International"),
                peakRankTitle = BiText("#01 نخبة المبتكرين 2026", "#01 Global Innovators 2026"),
                certificates = listOf(
                    BiText("شهادة السجل التأسيسي #GL-2026-SD01", "Founding Registry Certificate #GL-2026-SD01"),
                    BiText("وسام التميز المعماري الرقمي", "Digital Architectural Distinction Seal")
                )
            ),
            geoNodeId = "city:tn:tunis",
            latitude = 36.8065,
            longitude = 10.1815,
            eventYear = 2026,
            eventMonth = 11,
            eventDay = 24,
            isProjected = false,
            classificationIds = listOf("cls_people_innovators")
        ),
        EntityRecord(
            id = "ent_lina_k",
            rank = 2,
            categoryId = "people",
            type = EntityType.PERSON,
            name = BiText("د. لينا الحسن", "Dr. Lina Al-Hassan"),
            initials = "LH",
            countryOrOrigin = BiText("الإمارات · آسيا", "UAE · Asia"),
            score = 97.6,
            highlightMetric = BiText("18 براءة اختراع طبية", "18 Medical Patents"),
            summary = BiText("باحثة رائدة في الهندسة الحيوية والتشخيص المبكر الدقيق.", "Leading researcher in biomedical engineering and precision early diagnostics."),
            proofCode = "#AS-2026-102",
            proofAuthority = BiText("مجمع التوثيق العلمي الدولي", "International Science Verification Guild"),
            verifiedDate = "2026-11-22",
            badges = listOf(BiText("نخبة العلوم", "Science Laureate"), BiText("موثق دولياً", "Global Proof")),
            history = listOf(
                HistoricalMilestone("2026", BiText("المركز #02 في قائمة أبرز المبتكرين", "Rank #02 Global Innovators Ledger"), BiText("العالم", "World"), "#AS-2026-102")
            ),
            templateDetails = EntityTemplateDetails.Person(
                bio = BiText("أستاذة وباحثة دولية ساهمت أبحاثها في رفع دقة التشخيص المبكر عالمياً.", "International professor and biomedical inventor advancing global diagnostic accuracy."),
                nationality = BiText("الإمارات العربية المتحدة", "United Arab Emirates"),
                peakRankTitle = BiText("#01 آسيا · #02 العالم", "#01 Asia · #02 World"),
                certificates = listOf(BiText("اعتماد براءات الاختراع #AS-2026-102", "Patent Verification Seal #AS-2026-102"))
            ),
            geoNodeId = "city:ae:dubai",
            latitude = 25.2048,
            longitude = 55.2708,
            eventYear = 2026,
            eventMonth = 11,
            eventDay = 22,
            isProjected = false,
            classificationIds = listOf("cls_people_innovators")
        ),
        EntityRecord(
            id = "ent_omar_f",
            rank = 3,
            categoryId = "people",
            type = EntityType.PERSON,
            name = BiText("عمر المنصور", "Omar Al-Mansour"),
            initials = "OM",
            countryOrOrigin = BiText("السعودية · الشرق الأوسط", "Saudi Arabia · MENA"),
            score = 95.9,
            highlightMetric = BiText("قيادة 14 مشروعاً فضائياً", "Led 14 Orbital Projects"),
            summary = BiText("مهندس أنظمة مدارية حائز على جوائز دولية في هندسة الأقمار الدقيقة.", "Orbital systems engineer awarded internationally for micro-satellite engineering."),
            proofCode = "#ME-2026-309",
            proofAuthority = BiText("مجلس الهندسة والابتكار العالمي", "Global Engineering Verification Council"),
            verifiedDate = "2026-11-19",
            badges = listOf(BiText("المركز الثالث", "Rank #03"), BiText("هندسة مدارية", "Orbital Eng.")),
            history = listOf(
                HistoricalMilestone("2026", BiText("إطلاق كوكبة الاستشعار الدقيق", "Launched Precision Telemetry Constellation"), BiText("العالم", "World"), "#ME-2026-309")
            ),
            templateDetails = EntityTemplateDetails.Person(
                bio = BiText("مهندس أنظمة فضائية قاد فرقاً دولية لبناء شبكات استشعار منخفضة المدار.", "Aerospace systems engineer who led international teams building low-orbit telemetry grids."),
                nationality = BiText("المملكة العربية السعودية", "Saudi Arabia"),
                peakRankTitle = BiText("#01 الشرق الأوسط · #03 العالم", "#01 MENA · #03 World"),
                certificates = listOf(BiText("سجل الإنجاز الفضائي #ME-2026-309", "Orbital Achievement Record #ME-2026-309"))
            ),
            geoNodeId = "city:sa:riyadh",
            latitude = 24.7136,
            longitude = 46.6753,
            eventYear = 2026,
            eventMonth = 11,
            eventDay = 19,
            isProjected = false,
            classificationIds = listOf("cls_people_innovators")
        ),
        EntityRecord(
            id = "ent_technova_corp",
            rank = 1,
            categoryId = "companies",
            type = EntityType.COMPANY,
            name = BiText("تيك نوفا العالمية (TechNova)", "TechNova Global"),
            initials = "TN",
            countryOrOrigin = BiText("زيورخ · سويسرا", "Zurich · Switzerland"),
            score = 98.7,
            highlightMetric = BiText("أعلى مؤشر ابتكار صناعي 2026", "Top Industrial Innovation Index 2026"),
            summary = BiText("شركة تقنية عالمية رائدة في أشباه الموصلات الدقيقة وأنظمة الطاقة النظيفة، نموذج عرض متكامل لملف الشركة.", "Global leader in precision semiconductors and clean energy infrastructure; full showcase of the Company Profile template."),
            proofCode = "#CORP-2026-01",
            proofAuthority = BiText("هيئة التدقيق المؤسسي العالمية", "Global Corporate Verification Audit"),
            verifiedDate = "2026-11-23",
            badges = listOf(BiText("#01 شركات التقنية", "#01 Tech Companies"), BiText("سجل مؤسسي موثق", "Audited Ledger")),
            history = listOf(
                HistoricalMilestone("2026", BiText("تصدر قائمة أفضل 100 شركة تقنية عالمياً", "Ranked #01 in Global Top 100 Tech Companies"), BiText("العالم", "World"), "#CORP-2026-01"),
                HistoricalMilestone("2023", BiText("افتتاح مختبر المعالجات الكمية بزيورخ", "Opened Zurich Quantum Foundry"), BiText("أوروبا", "Europe"), "#CORP-2023-17"),
                HistoricalMilestone("2018", BiText("تأسيس تيك نوفا وإطلاق الجيل الأول", "Founded TechNova & Shipped Gen-1 Core"), BiText("سويسرا", "Switzerland"), "#CORP-2018-01")
            ),
            templateDetails = EntityTemplateDetails.Company(
                foundedYear = "2018",
                sector = BiText("أشباه الموصلات والأنظمة الذكية", "Semiconductors & Precision Systems"),
                headquarters = BiText("زيورخ، سويسرا", "Zurich, Switzerland"),
                topEmployees = listOf(
                    CompanyTalentMember(BiText("سارة العلي", "Sara Al-Ali"), BiText("أفضل موظفة ابتكار 2026", "Top Innovation Employee 2026"), "#01"),
                    CompanyTalentMember(BiText("ديفيد لورينت", "David Laurent"), BiText("قائد جودة التصنيع", "Manufacturing Excellence Lead"), "#02")
                ),
                topExecutives = listOf(
                    CompanyTalentMember(BiText("كريم المنصوري", "Karim Al-Mansouri"), BiText("الرئيس التنفيذي — #01 أوروبا", "CEO — #01 Europe"), "#01"),
                    CompanyTalentMember(BiText("كلارا شتاين", "Clara Stein"), BiText("مديرة العمليات العالمية", "Global Chief Operating Officer"), "#02")
                ),
                topEngineers = listOf(
                    CompanyTalentMember(BiText("كينجي ساتو", "Kenji Sato"), BiText("كبير مهندسي الشرائح (2nm)", "Principal 2nm Chip Architect"), "#01"),
                    CompanyTalentMember(BiText("نادية رحمن", "Nadia Rahman"), BiText("مهندسة الأنظمة الحرارية", "Lead Thermal Systems Engineer"), "#02")
                ),
                flagshipProducts = listOf(
                    BiText("معالج NovaCore Q9 — المركز #01 عالمياً", "NovaCore Q9 Processor — #01 Global"),
                    BiText("بطارية HelioCell الصلبة — المركز #02", "HelioCell Solid-State Pack — #02"),
                    BiText("منصة قياس Aether Grid", "Aether Grid Telemetry Suite")
                )
            ),
            geoNodeId = "city:ch:zurich",
            latitude = 47.3769,
            longitude = 8.5417,
            eventYear = 2026,
            eventMonth = 11,
            eventDay = 23,
            isProjected = false,
            classificationIds = listOf("cls_global_companies", "cls_sustainable_corps")
        ),
        EntityRecord(
            id = "ent_aether_robotics",
            rank = 2,
            categoryId = "companies",
            type = EntityType.COMPANY,
            name = BiText("إيثر للروبوتات الدقيقة", "Aether Precision Robotics"),
            initials = "AR",
            countryOrOrigin = BiText("طوكيو · اليابان", "Tokyo · Japan"),
            score = 97.5,
            highlightMetric = BiText("ريادة الروبوتات الجراحية — القرن 21", "21st Century Surgical Robotics Leader"),
            summary = BiText("شركة يابانية عالمية متخصصة في الروبوتات الجراحية الدقيقة والأتمتة الصناعية الموثقة.", "Japanese global robotics leader specializing in certified surgical automation and industrial precision."),
            proofCode = "#CORP-2024-02",
            proofAuthority = BiText("مجلس التقييم الصناعي الآسيوي", "Asian Industrial Verification Council"),
            verifiedDate = "2024-09-18",
            badges = listOf(BiText("#01 اليابان وآسيا", "#01 Japan & Asia"), BiText("القرن 21", "21st Century")),
            history = listOf(
                HistoricalMilestone("2024", BiText("اعتماد الجيل الرابع من الأذرع الجراحية", "Certified Gen-4 Micro-Surgical Arms"), BiText("طوكيو · العالم", "Tokyo · World"), "#CORP-2024-02")
            ),
            templateDetails = EntityTemplateDetails.InstitutionOrAsset(
                establishedOrRelease = "2008",
                classification = BiText("شركة روبوتات وأتمتة", "Robotics & Automation"),
                locationOrOrigin = BiText("طوكيو، اليابان", "Tokyo, Japan"),
                keySpecs = listOf(
                    BiText("الدقة الميكانيكية", "Precision") to BiText("0.01 مم", "0.01 mm"),
                    BiText("المستشفيات المعتمدة", "Deployments") to BiText("420 مركزاً", "420 Centers")
                ),
                certifications = listOf(BiText("شهادة الاعتماد الصناعي #CORP-2024-02", "Industrial Audit Seal #CORP-2024-02"))
            ),
            geoNodeId = "city:jp:tokyo",
            latitude = 35.6762,
            longitude = 139.6503,
            eventYear = 2024,
            eventMonth = 9,
            eventDay = 18,
            isProjected = false,
            classificationIds = listOf("cls_global_companies")
        ),
        EntityRecord(
            id = "ent_helios_quantum",
            rank = 3,
            categoryId = "companies",
            type = EntityType.COMPANY,
            name = BiText("هيليوس للأنظمة الكمية (توقع 2027)", "Helios Quantum Systems (2027 Forecast)"),
            initials = "HQ",
            countryOrOrigin = BiText("سان فرانسيسكو · الولايات المتحدة", "San Francisco · USA"),
            score = 96.9,
            highlightMetric = BiText("توقع تشغيل أول مركز حوسبة كمية تجاري", "Projected Commercial Quantum Grid 2027"),
            summary = BiText("شركة تقنية رائدة يُتوقع أن تحقق إنجازاً قياسياً في الحوسبة الكمية المستدامة خلال عام 2027.", "Pioneering deep-tech firm projected to deliver milestone sustainable quantum infrastructure in 2027."),
            proofCode = "#CORP-2027-PROJ",
            proofAuthority = BiText("مؤشر التوقعات التقنية العالمية", "Global Deep-Tech Forecast Council"),
            verifiedDate = "2027-08-01",
            badges = listOf(BiText("إنجاز متوقع 2027", "Projected 2027"), BiText("طاقة نظيفة", "Clean Tech")),
            history = listOf(
                HistoricalMilestone("2027", BiText("توقع تشغيل شبكة 10,000 كيوبت مستقر", "Projected 10,000-Qubit Stable Grid"), BiText("أمريكا الشمالية · العالم", "North America · World"), "#CORP-2027-PROJ", isProjected = true)
            ),
            templateDetails = EntityTemplateDetails.InstitutionOrAsset(
                establishedOrRelease = "2019",
                classification = BiText("حوسبة كمية وطاقة نظيفة", "Quantum & Clean Energy"),
                locationOrOrigin = BiText("سان فرانسيسكو، كاليفورنيا", "San Francisco, CA"),
                keySpecs = listOf(
                    BiText("القدرة المتوقعة", "Target Scale") to BiText("10,000 Qubits", "10,000 Qubits")
                ),
                certifications = listOf(BiText("توثيق خارطة الطريق #CORP-2027-PROJ", "Roadmap Audit #CORP-2027-PROJ"))
            ),
            geoNodeId = "city:us:sf",
            latitude = 37.7749,
            longitude = -122.4194,
            eventYear = 2027,
            eventMonth = 8,
            eventDay = 1,
            isProjected = true,
            classificationIds = listOf("cls_global_companies", "cls_sustainable_corps")
        ),
        EntityRecord(
            id = "ent_apex_gt",
            rank = 1,
            categoryId = "cars",
            type = EntityType.CAR,
            name = BiText("أبيكس GT-R الكهربائية", "Apex GT-R Electric"),
            initials = "AG",
            countryOrOrigin = BiText("شتوتغارت · ألمانيا", "Stuttgart · Germany"),
            score = 97.9,
            highlightMetric = BiText("0–100 كم/س خلال 1.89 ثانية", "0–100 km/h in 1.89s"),
            summary = BiText("أسرع سيارة كهربائية إنتاجية موثقة في حلبات الاختبار الأوروبية لعام 2026.", "Fastest verified production electric grand tourer on European circuits in 2026."),
            proofCode = "#AUTO-2026-01",
            proofAuthority = BiText("مختبر القياس الميكانيكي الأوروبي", "European Automotive Telemetry Lab"),
            verifiedDate = "2026-11-21",
            badges = listOf(BiText("#01 السيارات 2026", "#01 Cars 2026"), BiText("رقم قياسي", "Track Record")),
            history = listOf(
                HistoricalMilestone("2026", BiText("كسر حاجز 1.9 ثانية للتسارع الموثق", "Broke 1.9s Certified 0–100 Sprint"), BiText("أوروبا", "Europe"), "#AUTO-2026-01")
            ),
            templateDetails = EntityTemplateDetails.InstitutionOrAsset(
                establishedOrRelease = "2026",
                classification = BiText("سيارة رياضية كهربائية خارقة", "Electric Performance Grand Tourer"),
                locationOrOrigin = BiText("ألمانيا", "Germany"),
                keySpecs = listOf(
                    BiText("المدى الموثق", "Certified Range") to BiText("780 كم", "780 km"),
                    BiText("القوة الحصانية", "Output") to BiText("1,420 حصان", "1,420 HP"),
                    BiText("معامل السحب", "Drag Coeff.") to BiText("0.19 Cd", "0.19 Cd")
                ),
                certifications = listOf(BiText("شهادة الحلبة المعتمدة #AUTO-2026-01", "Certified Circuit Telemetry #AUTO-2026-01"))
            ),
            geoNodeId = "city:de:stuttgart",
            latitude = 48.7758,
            longitude = 9.1829,
            eventYear = 2026,
            eventMonth = 11,
            eventDay = 21,
            isProjected = false,
            classificationIds = listOf("cls_cars_performance")
        ),
        EntityRecord(
            id = "ent_obsidian_phone",
            rank = 1,
            categoryId = "phones",
            type = EntityType.PHONE,
            name = BiText("هاتف Aurum Pro Ultra", "Aurum Pro Ultra"),
            initials = "AP",
            countryOrOrigin = BiText("سيول · كوريا الجنوبية", "Seoul · South Korea"),
            score = 96.4,
            highlightMetric = BiText("أعلى تقييم بصري وأداء حراري", "Top Optics & Thermal Benchmark"),
            summary = BiText("هاتف رائد حقق المركز الأول في اختبارات التصوير الليلي واستدامة الأداء لعام 2026.", "Flagship smartphone ranked #01 in 2026 low-light optics and sustained thermal benchmarks."),
            proofCode = "#TECH-2026-77",
            proofAuthority = BiText("مختبر قياس الأجهزة المحمولة العالمي", "Global Mobile Benchmark Consortium"),
            verifiedDate = "2026-11-17",
            badges = listOf(BiText("#01 الهواتف", "#01 Phones"), BiText("اختبار مستقل", "Independent Lab")),
            history = listOf(
                HistoricalMilestone("2026", BiText("المركز #01 في مؤشر الهواتف الرائدة", "Rank #01 Flagship Phone Index"), BiText("العالم", "World"), "#TECH-2026-77")
            ),
            templateDetails = EntityTemplateDetails.InstitutionOrAsset(
                establishedOrRelease = "2026",
                classification = BiText("هاتف ذكي رائد", "Flagship Smartphone"),
                locationOrOrigin = BiText("كوريا الجنوبية", "South Korea"),
                keySpecs = listOf(
                    BiText("المعالج", "Chipset") to BiText("2nm Octa-Core", "2nm Octa-Core"),
                    BiText("الكاميرا", "Optics") to BiText("200MP 1-inch", "200MP 1-inch"),
                    BiText("البطارية", "Battery") to BiText("6,200 mAh", "6,200 mAh")
                ),
                certifications = listOf(BiText("تقرير الأداء الحراري #TECH-2026-77", "Thermal Benchmark Seal #TECH-2026-77"))
            ),
            geoNodeId = "city:kr:seoul",
            latitude = 37.5665,
            longitude = 126.9780,
            eventYear = 2026,
            eventMonth = 11,
            eventDay = 17,
            isProjected = false,
            classificationIds = listOf("cls_phones_flagship")
        ),
        EntityRecord(
            id = "ent_zenith_hospital",
            rank = 1,
            categoryId = "hospitals",
            type = EntityType.HOSPITAL,
            name = BiText("المركز الطبي المداري التخصصي", "Orbital Specialty Medical Center"),
            initials = "OM",
            countryOrOrigin = BiText("الرياض · المملكة العربية السعودية", "Riyadh · Saudi Arabia"),
            score = 98.2,
            highlightMetric = BiText("99.1% نجاح الجراحات الدقيقة", "99.1% Precision Surgery Success"),
            summary = BiText("صرح طبي متقدم في الجراحة الروبوتية والبحث السريري الموثق.", "Advanced medical institution leading in robotic surgery and audited clinical outcomes."),
            proofCode = "#MED-2026-01",
            proofAuthority = BiText("هيئة الاعتماد الصحي العالمية", "Global Clinical Accreditation Body"),
            verifiedDate = "2026-11-16",
            badges = listOf(BiText("#01 المستشفيات", "#01 Hospitals"), BiText("اعتماد سريري", "Clinical Seal")),
            history = listOf(
                HistoricalMilestone("2026", BiText("أعلى معدل أمان جراحي موثق إقليمياً", "Highest Regional Surgical Safety Index"), BiText("آسيا", "Asia"), "#MED-2026-01")
            ),
            templateDetails = EntityTemplateDetails.InstitutionOrAsset(
                establishedOrRelease = "2012",
                classification = BiText("مستشفى بحثي وتخصصي", "Specialty Research Hospital"),
                locationOrOrigin = BiText("الرياض، السعودية", "Riyadh, Saudi Arabia"),
                keySpecs = listOf(
                    BiText("الأسرّة الذكية", "Smart Beds") to BiText("1,250", "1,250"),
                    BiText("الأقسام التخصصية", "Departments") to BiText("42 قسماً", "42 Units")
                ),
                certifications = listOf(BiText("شهادة التميز السريري #MED-2026-01", "Clinical Excellence Certificate #MED-2026-01"))
            ),
            geoNodeId = "city:sa:riyadh",
            latitude = 24.7136,
            longitude = 46.6753,
            eventYear = 2026,
            eventMonth = 11,
            eventDay = 16,
            isProjected = false,
            classificationIds = listOf("cls_hospitals_clinical")
        ),
        EntityRecord(
            id = "ent_lumina_academy",
            rank = 1,
            categoryId = "schools",
            type = EntityType.SCHOOL,
            name = BiText("أكاديمية النخبة للعلوم والهندسة", "Apex Academy of Science & Engineering"),
            initials = "AA",
            countryOrOrigin = BiText("كامبريدج · المملكة المتحدة", "Cambridge · United Kingdom"),
            score = 97.4,
            highlightMetric = BiText("48 ميدالية أولمبياد علمي", "48 Science Olympiad Medals"),
            summary = BiText("مؤسسة تعليمية رائدة في تخريج علماء الرياضيات والهندسة.", "Leading academic institution producing global science and mathematics laureates."),
            proofCode = "#EDU-2026-01",
            proofAuthority = BiText("المجلس الدولي لتقييم التعليم", "International Education Ledger"),
            verifiedDate = "2026-11-14",
            badges = listOf(BiText("#01 المدارس", "#01 Schools"), BiText("تفوق بحثي", "Research Honors")),
            history = listOf(
                HistoricalMilestone("2026", BiText("المركز #01 في مؤشر الأولمبياد العلمي", "Rank #01 Science Olympiad Standing"), BiText("أوروبا", "Europe"), "#EDU-2026-01")
            ),
            templateDetails = EntityTemplateDetails.InstitutionOrAsset(
                establishedOrRelease = "1964",
                classification = BiText("أكاديمية علمية متقدمة", "Advanced STEM Academy"),
                locationOrOrigin = BiText("كامبريدج، المملكة المتحدة", "Cambridge, UK"),
                keySpecs = listOf(
                    BiText("نسبة القبول البحثي", "Research Placement") to BiText("98.6%", "98.6%"),
                    BiText("المختبرات", "Laboratories") to BiText("36 مختبراً", "36 Labs")
                ),
                certifications = listOf(BiText("اعتماد التميز الأكاديمي #EDU-2026-01", "Academic Excellence Seal #EDU-2026-01"))
            ),
            geoNodeId = "city:gb:cambridge",
            latitude = 52.2053,
            longitude = 0.1218,
            eventYear = 2026,
            eventMonth = 11,
            eventDay = 14,
            isProjected = false,
            classificationIds = listOf("cls_schools_excellence")
        ),
        // Historical & Modern Schools of Tunisia (Direct coverage for "Top 100 Schools in the History of Tunisia")
        EntityRecord(
            id = "ent_zitouna_academy",
            rank = 1,
            categoryId = "schools",
            type = EntityType.SCHOOL,
            name = BiText("جامع وجامعة الزيتونة التاريخية", "Ez-Zitouna Historical Academy"),
            initials = "EZ",
            countryOrOrigin = BiText("تونس العاصمة · تونس · أفريقيا", "Tunis · Tunisia · Africa"),
            score = 99.6,
            highlightMetric = BiText("أعرق منارة علمية متواصلة منذ عام 737م", "Historic Center of Learning Since 737 CE"),
            summary = BiText("صرح تعليمي وتاريخي عالمي تأسس في تونس العاصمة، حافظ على إشعاعه العلمي عبر القرون.", "Iconic Tunisian institution of learning founded in Tunis with continuous scholarly heritage across centuries."),
            proofCode = "#TN-HIST-0737",
            proofAuthority = BiText("أرشيف التراث التعليمي التونسي والعالمي", "Tunisian & World Educational Heritage Archive"),
            verifiedDate = "2026-11-20",
            badges = listOf(BiText("#01 تاريخ تونس", "#01 Tunisia History"), BiText("تراث علمي خالد", "Timeless Heritage")),
            history = listOf(
                HistoricalMilestone("737", BiText("التأسيس التاريخي لمنارة الزيتونة العلمية", "Founding of Ez-Zitouna Seat of Learning"), BiText("تونس · التاريخ الكامل", "Tunisia · All History"), "#TN-HIST-0737")
            ),
            templateDetails = EntityTemplateDetails.InstitutionOrAsset(
                establishedOrRelease = "737",
                classification = BiText("مؤسسة تعليمية تاريخية عريقة", "Historic Educational Institution"),
                locationOrOrigin = BiText("تونس العاصمة، تونس", "Tunis, Tunisia"),
                keySpecs = listOf(
                    BiText("سنة التأسيس", "Founded") to BiText("737 م", "737 CE"),
                    BiText("الامتداد التاريخي", "Span") to BiText("أكثر من 12 قرناً", "12+ Centuries")
                ),
                certifications = listOf(BiText("سجل التوثيق التاريخي #TN-HIST-0737", "Historical Registry #TN-HIST-0737"))
            ),
            geoNodeId = "city:tn:tunis",
            latitude = 36.7972,
            longitude = 10.1711,
            eventYear = 737,
            eventMonth = 1,
            eventDay = 1,
            isProjected = false,
            classificationIds = listOf("cls_schools_excellence", "cls_historical_pioneers")
        ),
        EntityRecord(
            id = "ent_sadiki_college",
            rank = 2,
            categoryId = "schools",
            type = EntityType.SCHOOL,
            name = BiText("المدرسة الصادقية بتونس", "Sadiki College Tunis"),
            initials = "SC",
            countryOrOrigin = BiText("تونس العاصمة · تونس · أفريقيا", "Tunis · Tunisia · Africa"),
            score = 99.1,
            highlightMetric = BiText("رائدة التعليم الحديث في تونس منذ 1875", "Pioneer of Modern Tunisian Education (1875)"),
            summary = BiText("أول مدرسة ثانوية حديثة في تونس، خرّجت أجيالاً من العلماء والمفكرين ورجال الدولة.", "Tunisia's foundational modern secondary school founded in 1875, educating generations of scholars and leaders."),
            proofCode = "#TN-HIST-1875",
            proofAuthority = BiText("السجل التربوي التاريخي التونسي", "Tunisian Historical Education Registry"),
            verifiedDate = "2026-11-18",
            badges = listOf(BiText("تاريخ تونس #02", "Tunisia History #02"), BiText("تأسيس 1875", "Est. 1875")),
            history = listOf(
                HistoricalMilestone("1875", BiText("تأسيس المدرسة الصادقية بالقصبة", "Founding of Sadiki College in Kasbah"), BiText("تونس العاصمة", "Tunis"), "#TN-HIST-1875")
            ),
            templateDetails = EntityTemplateDetails.InstitutionOrAsset(
                establishedOrRelease = "1875",
                classification = BiText("معهد ثانوي تاريخي رائد", "Historic Secondary College"),
                locationOrOrigin = BiText("تونس العاصمة، تونس", "Tunis, Tunisia"),
                keySpecs = listOf(
                    BiText("سنة التأسيس", "Founded") to BiText("1875", "1875"),
                    BiText("الإرث", "Legacy") to BiText("150+ عاماً", "150+ Years")
                ),
                certifications = listOf(BiText("وثيقة التراث التربوي #TN-HIST-1875", "Educational Heritage Seal #TN-HIST-1875"))
            ),
            geoNodeId = "city:tn:tunis",
            latitude = 36.7985,
            longitude = 10.1680,
            eventYear = 1875,
            eventMonth = 1,
            eventDay = 13,
            isProjected = false,
            classificationIds = listOf("cls_schools_excellence", "cls_historical_pioneers")
        ),
        EntityRecord(
            id = "ent_pioneer_sfax",
            rank = 3,
            categoryId = "schools",
            type = EntityType.SCHOOL,
            name = BiText("المعهد النموذجي بصفاقس", "Pioneer High School of Sfax"),
            initials = "PS",
            countryOrOrigin = BiText("صفاقس · تونس · أفريقيا", "Sfax · Tunisia · Africa"),
            score = 96.4,
            highlightMetric = BiText("أعلى معدلات البكالوريا والأولمبياد الرياضي", "Top National Baccalaureate & Olympiad Record"),
            summary = BiText("صرح تعليمي نموذجي متصدر وطنياً في الرياضيات والعلوم التجريبية بتونس.", "Premier Tunisian STEM high school consistently leading national mathematics and science examinations."),
            proofCode = "#TN-EDU-2025",
            proofAuthority = BiText("سجل التميز التربوي التونسي", "Tunisia Academic Distinction Ledger"),
            verifiedDate = "2025-07-05",
            badges = listOf(BiText("#01 صفاقس", "#01 Sfax"), BiText("التميز العلمي", "STEM Leader")),
            history = listOf(
                HistoricalMilestone("2025", BiText("المركز #01 في مؤشر التفوق العلمي بصفاقس", "Rank #01 Sfax Academic Excellence"), BiText("صفاقس · تونس", "Sfax · Tunisia"), "#TN-EDU-2025")
            ),
            templateDetails = EntityTemplateDetails.InstitutionOrAsset(
                establishedOrRelease = "1995",
                classification = BiText("معهد نموذجي للعلوم", "Pioneer STEM High School"),
                locationOrOrigin = BiText("صفاقس، تونس", "Sfax, Tunisia"),
                keySpecs = listOf(
                    BiText("نسبة النجاح", "Pass Rate") to BiText("100%", "100%")
                ),
                certifications = listOf(BiText("اعتماد التميز التربوي #TN-EDU-2025", "Academic Distinction Seal #TN-EDU-2025"))
            ),
            geoNodeId = "city:tn:sfax",
            latitude = 34.7406,
            longitude = 10.7603,
            eventYear = 2025,
            eventMonth = 7,
            eventDay = 5,
            isProjected = false,
            classificationIds = listOf("cls_schools_excellence")
        ),
        // Products category entities (completing all 8 core categories in seeded ledger)
        EntityRecord(
            id = "ent_novacore_q9",
            rank = 1,
            categoryId = "products",
            type = EntityType.PRODUCT,
            name = BiText("معالج NovaCore Q9", "NovaCore Q9 Processor"),
            initials = "NQ",
            countryOrOrigin = BiText("زيورخ · سويسرا · أوروبا", "Zurich · Switzerland · Europe"),
            score = 98.4,
            highlightMetric = BiText("معمارية 2 نانومتر · كفاءة طاقة +42%", "2nm Architecture · +42% Power Efficiency"),
            summary = BiText("منتج هندسي رائد حائز على أعلى تصنيف في الكفاءة الحرارية ومعالجة البيانات لعام 2026.", "Flagship silicon engineering product ranked #01 globally for thermal and compute efficiency in 2026."),
            proofCode = "#PROD-2026-01",
            proofAuthority = BiText("مختبر المعايير الهندسية الدولي", "International Silicon Standards Lab"),
            verifiedDate = "2026-10-15",
            badges = listOf(BiText("#01 المنتجات 2026", "#01 Products 2026"), BiText("2nm موثق", "2nm Audited")),
            history = listOf(
                HistoricalMilestone("2026", BiText("اعتماد المركز #01 في كفاءة المعالجات", "Certified #01 Processor Efficiency"), BiText("العالم", "World"), "#PROD-2026-01")
            ),
            templateDetails = EntityTemplateDetails.InstitutionOrAsset(
                establishedOrRelease = "2026",
                classification = BiText("معالج أشباه موصلات", "Semiconductor Processor"),
                locationOrOrigin = BiText("زيورخ، سويسرا", "Zurich, Switzerland"),
                keySpecs = listOf(
                    BiText("دقة التصنيع", "Node") to BiText("2 nm", "2 nm"),
                    BiText("الكفاءة", "Efficiency") to BiText("+42%", "+42%")
                ),
                certifications = listOf(BiText("تقرير المختبر الدولي #PROD-2026-01", "Lab Benchmark #PROD-2026-01"))
            ),
            geoNodeId = "city:ch:zurich",
            latitude = 47.3769,
            longitude = 8.5417,
            eventYear = 2026,
            eventMonth = 10,
            eventDay = 15,
            isProjected = false,
            classificationIds = listOf("cls_products_flagship")
        ),
        EntityRecord(
            id = "ent_heliocell_2028",
            rank = 2,
            categoryId = "products",
            type = EntityType.PRODUCT,
            name = BiText("بطارية HelioCell الصلبة (توقع 2028)", "HelioCell Solid-State Pack (2028 Forecast)"),
            initials = "HC",
            countryOrOrigin = BiText("طوكيو · اليابان · آسيا", "Tokyo · Japan · Asia"),
            score = 97.2,
            highlightMetric = BiText("كثافة طاقة متوقعة 650 Wh/kg في 2028", "Projected 650 Wh/kg Density in 2028"),
            summary = BiText("جيل قادم من بطاريات الحالة الصلبة متوقع دخوله الخدمة القياسية خلال عام 2028.", "Next-generation solid-state battery pack projected to reach benchmark production density in 2028."),
            proofCode = "#PROD-2028-PROJ",
            proofAuthority = BiText("مؤشر توقعات الطاقة النظيفة", "Clean Energy Forecast Board"),
            verifiedDate = "2028-04-01",
            badges = listOf(BiText("إنجاز متوقع 2028", "Projected 2028"), BiText("طاقة نظيفة", "Clean Energy")),
            history = listOf(
                HistoricalMilestone("2028", BiText("توقع تجاوز حاجز 650 Wh/kg تجارياً", "Projected 650 Wh/kg Commercial Milestone"), BiText("طوكيو · العالم", "Tokyo · World"), "#PROD-2028-PROJ", isProjected = true)
            ),
            templateDetails = EntityTemplateDetails.InstitutionOrAsset(
                establishedOrRelease = "2028",
                classification = BiText("بطارية حالة صلبة", "Solid-State Battery"),
                locationOrOrigin = BiText("طوكيو، اليابان", "Tokyo, Japan"),
                keySpecs = listOf(
                    BiText("الكثافة المتوقعة", "Projected Density") to BiText("650 Wh/kg", "650 Wh/kg")
                ),
                certifications = listOf(BiText("سجل التوقع المخبري #PROD-2028-PROJ", "Lab Forecast Record #PROD-2028-PROJ"))
            ),
            geoNodeId = "city:jp:tokyo",
            latitude = 35.6762,
            longitude = 139.6503,
            eventYear = 2028,
            eventMonth = 4,
            eventDay = 1,
            isProjected = true,
            classificationIds = listOf("cls_products_flagship")
        ),
        // Doctors across Khartoum City -> Khartoum State -> Sudan -> Africa -> World (Phase 3 Canonical Showcase)
        EntityRecord(
            id = "ent_dr_tarig_khartoum",
            rank = 1,
            categoryId = "doctors",
            type = EntityType.PERSON,
            name = BiText("بروفيسور طارق المأمون", "Prof. Tarig Al-Mamoun"),
            initials = "TM",
            countryOrOrigin = BiText("الخرطوم · السودان · أفريقيا", "Khartoum · Sudan · Africa"),
            score = 96.4,
            highlightMetric = BiText("28 عاماً خبرة · 46 بحثاً دولياً في جراحة القلب", "28 Yrs Exp · 46 Peer-Reviewed Cardiac Studies"),
            summary = BiText("استشاري جراحة قلب وأوعية دموية في الخرطوم، قاد برامج بحثية وجراحية رائدة موثقة دولياً.", "Senior cardiovascular surgeon in Khartoum leading internationally audited surgical and clinical research programs."),
            proofCode = "#SD-MED-2026-01",
            proofAuthority = BiText("المجلس الطبي السوداني والجمعية الأفريقية للقلب", "Sudan Medical Council & Pan-African Cardiology Board"),
            verifiedDate = "2026-11-18",
            badges = listOf(BiText("#01 أطباء الخرطوم", "#01 Khartoum Doctors"), BiText("46 بحثاً محكماً", "46 Published Studies")),
            history = listOf(
                HistoricalMilestone("2026", BiText("جائزة التميز الجراحي الأفريقي", "Pan-African Surgical Excellence Award"), BiText("الخرطوم · السودان", "Khartoum · Sudan"), "#SD-MED-2026-01")
            ),
            templateDetails = EntityTemplateDetails.Person(
                bio = BiText("أستاذ واستشاري جراحة القلب بالخرطوم، مؤسس وحدة القسطرة الدقيقة وحاصل على 6 اعتمادات دولية.", "Professor of cardiac surgery in Khartoum with 6 international fellowships and pioneering micro-catheter procedures."),
                nationality = BiText("السودان", "Sudan"),
                peakRankTitle = BiText("#01 الخرطوم · #01 السودان", "#01 Khartoum · #01 Sudan"),
                certificates = listOf(
                    BiText("زمالة الكلية الملكية للجراحين #FRCS-882", "FRCS Fellowship #FRCS-882"),
                    BiText("توثيق المجلس الطبي السوداني #SD-MED-2026-01", "Sudan Medical Council Proof #SD-MED-2026-01")
                )
            ),
            geoNodeId = "city:sd:khartoum",
            latitude = 15.5007,
            longitude = 32.5599,
            eventYear = 2026,
            eventMonth = 11,
            eventDay = 18,
            isProjected = false,
            classificationIds = listOf("cls_doctors_excellence")
        ),
        EntityRecord(
            id = "ent_dr_salma_khartoum",
            rank = 2,
            categoryId = "doctors",
            type = EntityType.PERSON,
            name = BiText("د. سلمى النور الهادي", "Dr. Salma Al-Nour"),
            initials = "SN",
            countryOrOrigin = BiText("الخرطوم · السودان · أفريقيا", "Khartoum · Sudan · Africa"),
            score = 94.8,
            highlightMetric = BiText("رائدة طب الأعصاب السريري · 34 بحثاً محكماً", "Clinical Neurology Pioneer · 34 Peer-Reviewed Papers"),
            summary = BiText("استشارية طب الأعصاب والبحوث العصبية في الخرطوم، طورت بروتوكولات تشخيص مبكر معتمدة.", "Consultant neurologist in Khartoum recognized for certified early neuro-diagnostic clinical protocols."),
            proofCode = "#SD-MED-2026-02",
            proofAuthority = BiText("هيئة التوثيق الطبي الأفريقية", "African Clinical Verification Board"),
            verifiedDate = "2026-11-10",
            badges = listOf(BiText("الخرطوم #02", "Khartoum #02"), BiText("أبحاث عصبية", "Neuro Research")),
            history = listOf(
                HistoricalMilestone("2026", BiText("نشر دراسة مرجعية حول التشخيص العصبي المبكر", "Published Landmark Early Neuro-Diagnostics Study"), BiText("الخرطوم · أفريقيا", "Khartoum · Africa"), "#SD-MED-2026-02")
            ),
            templateDetails = EntityTemplateDetails.Person(
                bio = BiText("باحثة واستشارية أعصاب في الخرطوم، تجمع بين الخبرة الإكلينيكية والأبحاث السريرية المنشورة.", "Clinical neurologist and researcher bridging frontline patient care with peer-reviewed neurological studies."),
                nationality = BiText("السودان", "Sudan"),
                peakRankTitle = BiText("#02 الخرطوم · #02 السودان", "#02 Khartoum · #02 Sudan"),
                certificates = listOf(BiText("اعتماد الأبحاث السريرية #SD-MED-2026-02", "Clinical Research Seal #SD-MED-2026-02"))
            ),
            geoNodeId = "city:sd:khartoum",
            latitude = 15.5120,
            longitude = 32.5510,
            eventYear = 2026,
            eventMonth = 11,
            eventDay = 10,
            isProjected = false,
            classificationIds = listOf("cls_doctors_excellence")
        ),
        EntityRecord(
            id = "ent_dr_khalid_omdurman",
            rank = 3,
            categoryId = "doctors",
            type = EntityType.PERSON,
            name = BiText("د. خالد البشير عثمان", "Dr. Khalid Al-Bashir"),
            initials = "KB",
            countryOrOrigin = BiText("أم درمان · ولاية الخرطوم · السودان", "Omdurman · Khartoum State · Sudan"),
            score = 92.6,
            highlightMetric = BiText("استشاري جراحة العظام الدقيقة · 22 عاماً خبرة", "Precision Orthopedic Surgeon · 22 Yrs Experience"),
            summary = BiText("رئيس قسم جراحة العظام والترميم بولاية الخرطوم، سجل نسبة نجاح سريرية استثنائية.", "Head of reconstructive orthopedics in Omdurman, Khartoum State with audited clinical outcomes."),
            proofCode = "#SD-MED-2026-03",
            proofAuthority = BiText("المجلس الطبي السوداني", "Sudan Medical Council"),
            verifiedDate = "2026-10-22",
            badges = listOf(BiText("ولاية الخرطوم #03", "Khartoum State #03"), BiText("توثيق رسمي", "Verified")),
            history = listOf(
                HistoricalMilestone("2026", BiText("إتمام 1,200 جراحة ترميم دقيقة موثقة", "Completed 1,200 Audited Orthopedic Procedures"), BiText("ولاية الخرطوم", "Khartoum State"), "#SD-MED-2026-03")
            ),
            templateDetails = EntityTemplateDetails.Person(
                bio = BiText("جراح عظام وترميم في أم درمان بولاية الخرطوم بخبرة تفوق عقدين.", "Reconstructive orthopedic surgeon in Omdurman, Khartoum State with over two decades of clinical leadership."),
                nationality = BiText("السودان", "Sudan"),
                peakRankTitle = BiText("#01 أم درمان · #03 ولاية الخرطوم", "#01 Omdurman · #03 Khartoum State"),
                certificates = listOf(BiText("شهادة التميز الجراحي #SD-MED-2026-03", "Surgical Distinction #SD-MED-2026-03"))
            ),
            geoNodeId = "city:sd:omdurman",
            latitude = 15.6445,
            longitude = 32.4777,
            eventYear = 2026,
            eventMonth = 10,
            eventDay = 22,
            isProjected = false,
            classificationIds = listOf("cls_doctors_excellence")
        ),
        EntityRecord(
            id = "ent_dr_amina_wadmadani",
            rank = 4,
            categoryId = "doctors",
            type = EntityType.PERSON,
            name = BiText("د. آمنة الفاضل", "Dr. Amina Al-Fadil"),
            initials = "AF",
            countryOrOrigin = BiText("ود مدني · السودان · أفريقيا", "Wad Madani · Sudan · Africa"),
            score = 93.4,
            highlightMetric = BiText("أبحاث الأورام السريرية · 29 بحثاً موثقاً", "Clinical Oncology · 29 Peer-Reviewed Papers"),
            summary = BiText("باحثة رائدة في علاج الأورام والطب الدقيق بولاية الجزيرة في السودان.", "Leading clinical oncologist and medical researcher in Wad Madani, Sudan."),
            proofCode = "#SD-MED-2026-04",
            proofAuthority = BiText("المعهد القومي للأورام الموثق", "National Oncology Verification Board"),
            verifiedDate = "2026-09-14",
            badges = listOf(BiText("#01 ولاية الجزيرة", "#01 Al Jazirah"), BiText("أبحاث أورام", "Oncology")),
            history = listOf(
                HistoricalMilestone("2026", BiText("بروتوكول تشخيص مبكر للأورام معتمد وطنياً", "Nationally Certified Early Oncology Protocol"), BiText("السودان", "Sudan"), "#SD-MED-2026-04")
            ),
            templateDetails = EntityTemplateDetails.Person(
                bio = BiText("استشارية وباحثة أورام في ود مدني ذات إسهامات علمية معتمدة على مستوى السودان وأفريقيا.", "Oncology specialist in Wad Madani with widely cited regional clinical research."),
                nationality = BiText("السودان", "Sudan"),
                peakRankTitle = BiText("#01 ود مدني · #03 السودان", "#01 Wad Madani · #03 Sudan"),
                certificates = listOf(BiText("اعتماد أبحاث الأورام #SD-MED-2026-04", "Oncology Audit #SD-MED-2026-04"))
            ),
            geoNodeId = "city:sd:wadmadani",
            latitude = 14.4012,
            longitude = 33.5199,
            eventYear = 2026,
            eventMonth = 9,
            eventDay = 14,
            isProjected = false,
            classificationIds = listOf("cls_doctors_excellence")
        ),
        EntityRecord(
            id = "ent_dr_magdi_cairo",
            rank = 5,
            categoryId = "doctors",
            type = EntityType.PERSON,
            name = BiText("بروفيسور مجدي منصور", "Prof. Magdi Mansour"),
            initials = "MM",
            countryOrOrigin = BiText("القاهرة · مصر · أفريقيا", "Cairo · Egypt · Africa"),
            score = 97.9,
            highlightMetric = BiText("35 عاماً خبرة · 82 بحثاً عالمياً في زراعة الأعضاء", "35 Yrs Exp · 82 Global Transplant Studies"),
            summary = BiText("أستاذ جراحة وزراعة أعضاء بالقاهرة حائز على جوائز طبية دولية كبرى.", "Renowned transplant surgery professor in Cairo with 82 globally cited peer-reviewed studies."),
            proofCode = "#EG-MED-2026-01",
            proofAuthority = BiText("الجمعية العالمية لجراحة الأعضاء", "World Transplant Surgery Registry"),
            verifiedDate = "2026-10-02",
            badges = listOf(BiText("#01 أفريقيا", "#01 Africa"), BiText("82 بحثاً عالمياً", "82 Global Papers")),
            history = listOf(
                HistoricalMilestone("2026", BiText("جائزة الإنجاز الطبي القاري", "Continental Medical Achievement Prize"), BiText("أفريقيا", "Africa"), "#EG-MED-2026-01")
            ),
            templateDetails = EntityTemplateDetails.Person(
                bio = BiText("جراح وأستاذ جامعي رائد على مستوى قارة أفريقيا في جراحات زراعة الأعضاء الدقيقة.", "Leading African transplant surgeon and academic mentor."),
                nationality = BiText("مصر", "Egypt"),
                peakRankTitle = BiText("#01 مصر · #01 أفريقيا", "#01 Egypt · #01 Africa"),
                certificates = listOf(BiText("وسام الجراحة العالمي #EG-MED-2026-01", "Global Surgery Medal #EG-MED-2026-01"))
            ),
            geoNodeId = "city:eg:cairo",
            latitude = 30.0444,
            longitude = 31.2357,
            eventYear = 2026,
            eventMonth = 10,
            eventDay = 2,
            isProjected = false,
            classificationIds = listOf("cls_doctors_excellence")
        ),
        EntityRecord(
            id = "ent_dr_helena_london",
            rank = 6,
            categoryId = "doctors",
            type = EntityType.PERSON,
            name = BiText("د. هيلينا فانس", "Dr. Helena Vance"),
            initials = "HV",
            countryOrOrigin = BiText("لندن · المملكة المتحدة · العالم", "London · United Kingdom · World"),
            score = 98.6,
            highlightMetric = BiText("94 بحثاً في الطب الجيني · جوائز طبية عالمية", "94 Genomic Medicine Papers · Global Laureate"),
            summary = BiText("باحثة وطبيبة رائدة في الطب الجيني والعلاج المناعي الموثق في لندن.", "Global pioneer in genomic medicine and precision immunotherapy based in London."),
            proofCode = "#GB-MED-2026-01",
            proofAuthority = BiText("المجلس الطبي الملكي الدولي", "Royal International Medical Registry"),
            verifiedDate = "2026-11-05",
            badges = listOf(BiText("#01 العالم — الأطباء", "#01 World Doctors"), BiText("طب جيني", "Genomics")),
            history = listOf(
                HistoricalMilestone("2026", BiText("اعتماد علاج مناعي جيني متقدم عالمياً", "Global Certification of Genomic Immunotherapy"), BiText("العالم", "World"), "#GB-MED-2026-01")
            ),
            templateDetails = EntityTemplateDetails.Person(
                bio = BiText("استشارية الطب الجيني في لندن، متصدرة المؤشر العالمي للأطباء الباحثين لعام 2026.", "Genomic medicine specialist in London leading the 2026 Global Doctors Index."),
                nationality = BiText("المملكة المتحدة", "United Kingdom"),
                peakRankTitle = BiText("#01 لندن · #01 العالم", "#01 London · #01 World"),
                certificates = listOf(BiText("شهادة الطب الجيني #GB-MED-2026-01", "Genomic Medicine Seal #GB-MED-2026-01"))
            ),
            geoNodeId = "city:gb:london",
            latitude = 51.5072,
            longitude = -0.1276,
            eventYear = 2026,
            eventMonth = 11,
            eventDay = 5,
            isProjected = false,
            classificationIds = listOf("cls_doctors_excellence")
        )
    )

    val achievements: List<AchievementRecord> = listOf(
        AchievementRecord(
            id = "ach_istanbul",
            documentCode = "#8841",
            title = BiText("أكثر مدينة تراثية زيارةً بين قارتين", "Most Visited Transcontinental Heritage City"),
            entityName = BiText("إسطنبول", "Istanbul"),
            entityId = "ent_saad_siddiq",
            description = BiText("موثق عبر السجل المكاني العالمي — النصف الأول من العقد الحالي بمعدل نمو ثقافي قياسي.", "Verified via Global Spatial Ledger — First half of the current decade with record cultural visits."),
            dateLabel = "2026-10-12",
            locationTag = BiText("إسطنبول · المدينة", "Istanbul · City"),
            verifyingAuthority = BiText("السجل المكاني العالمي للتراث", "Global Heritage Spatial Ledger"),
            spatialBucket = AchievementSpatialBucket.CITY,
            temporalBucket = AchievementTemporalBucket.DECADE,
            isWorldRecord = true
        ),
        AchievementRecord(
            id = "ach_falco_eu",
            documentCode = "#EU-2026-01",
            title = BiText("أعلى سلسلة انتصارات متتالية في Free Fire أوروبا", "Longest Undefeated Free Fire Streak in Europe"),
            entityName = BiText("أليكس فالكو", "Alex Falco"),
            entityId = "ent_alex_falco",
            description = BiText("4 بطولات أوروبية كبرى متتالية دون خسارة جولة نهائية طوال موسم 2026.", "4 consecutive European major titles without dropping a grand-final round throughout 2026."),
            dateLabel = "2026-11-24",
            locationTag = BiText("أوروبا · القارة", "Europe · Continent"),
            verifyingAuthority = BiText("لجنة الرياضات الإلكترونية الأوروبية", "European Verified Esports Board"),
            spatialBucket = AchievementSpatialBucket.CONTINENT,
            temporalBucket = AchievementTemporalBucket.YEAR,
            isWorldRecord = true
        ),
        AchievementRecord(
            id = "ach_technova_chip",
            documentCode = "#CORP-2026-01",
            title = BiText("أعلى كفاءة طاقة في معالجات 2 نانومتر", "Highest Energy Efficiency in 2nm Silicon"),
            entityName = BiText("تيك نوفا العالمية", "TechNova Global"),
            entityId = "ent_technova_corp",
            description = BiText("تحقيق خفض بنسبة 42% في استهلاك الطاقة الموثق مخبرياً على مستوى العالم.", "Achieved 42% audited power reduction verified across independent global laboratories."),
            dateLabel = "2026-08-30",
            locationTag = BiText("العالم · عالمي", "World · Global"),
            verifyingAuthority = BiText("مختبر المعايير الهندسية الدولي", "International Silicon Standards Lab"),
            spatialBucket = AchievementSpatialBucket.WORLD,
            temporalBucket = AchievementTemporalBucket.CENTURY,
            isWorldRecord = true
        ),
        AchievementRecord(
            id = "ach_apex_track",
            documentCode = "#AUTO-2026-01",
            title = BiText("أسرع تسارع إنتاجي كهربائي معتمد (1.89 ثانية)", "Fastest Certified Electric Production Sprint (1.89s)"),
            entityName = BiText("أبيكس GT-R الكهربائية", "Apex GT-R Electric"),
            entityId = "ent_apex_gt",
            description = BiText("رقم قياسي مسجل بأجهزة قياس ليزرية معتمدة في حلبة الاختبار الألمانية.", "Record logged via certified laser telemetry at the German proving circuit."),
            dateLabel = "2026-09-14",
            locationTag = BiText("ألمانيا · الدولة", "Germany · Country"),
            verifyingAuthority = BiText("هيئة القياس الميكانيكي الأوروبية", "European Automotive Telemetry Lab"),
            spatialBucket = AchievementSpatialBucket.COUNTRY,
            temporalBucket = AchievementTemporalBucket.YEAR,
            isWorldRecord = true
        ),
        AchievementRecord(
            id = "ach_historical_archive",
            documentCode = "#HIST-0001",
            title = BiText("أطول سجل أكاديمي مستمر في التاريخ الموثق", "Longest Continuous Academic Archive in History"),
            entityName = BiText("أكاديمية النخبة والجامعات التاريخية", "Historical Academic Archive"),
            entityId = "ent_lumina_academy",
            description = BiText("توثيق السلسلة المعرفية التاريخية عبر القرون مع مطابقة المخطوطات والسجلات.", "Cross-verified academic lineage spanning centuries with authenticated historical ledgers."),
            dateLabel = "2026-05-01",
            locationTag = BiText("العالم · التاريخ الكامل", "World · All History"),
            verifyingAuthority = BiText("مجلس التوثيق التاريخي العالمي", "World Historical Archive Council"),
            spatialBucket = AchievementSpatialBucket.WORLD,
            temporalBucket = AchievementTemporalBucket.FULL_HISTORY,
            isWorldRecord = false
        )
    )

    val initialRequests: List<VerificationRequest> = listOf(
        VerificationRequest(
            id = "req_101",
            applicantName = BiText("سعد صديق", "Saad Siddiq"),
            title = BiText("أفضل تصميم معماري لمنصة تصنيف عالمية 2026", "Best Global Ranking Platform Architecture 2026"),
            categoryName = BiText("التكنولوجيا", "Technology"),
            spatialScope = BiText("العالم", "World"),
            temporalScope = BiText("عام 2026", "Year 2026"),
            documentReference = "DOC-ARL-2026-901",
            submittedDate = "2026-11-23",
            status = VerificationStatus.APPROVED
        ),
        VerificationRequest(
            id = "req_102",
            applicantName = BiText("فريق أليكس فالكو", "Alex Falco Team"),
            title = BiText("توثيق رقم قياسي جديد — 410 إقصاء في موسم أوروبا", "New Record Claim — 410 Eliminations EU Season"),
            categoryName = BiText("الألعاب", "Gaming"),
            spatialScope = BiText("أوروبا", "Europe"),
            temporalScope = BiText("النصف الثاني من العقد", "2nd Half of Decade"),
            documentReference = "DOC-EU-FF-410",
            submittedDate = "2026-11-24",
            status = VerificationStatus.PENDING
        ),
        VerificationRequest(
            id = "req_103",
            applicantName = BiText("تيك نوفا العالمية", "TechNova Global"),
            title = BiText("اعتماد أفضل مهندس شرائح 2026 — كينجي ساتو", "Verify Best Chip Engineer 2026 — Kenji Sato"),
            categoryName = BiText("الشركات", "Companies"),
            spatialScope = BiText("سويسرا", "Switzerland"),
            temporalScope = BiText("عام 2026", "Year 2026"),
            documentReference = "DOC-TN-ENG-08",
            submittedDate = "2026-11-24",
            status = VerificationStatus.PENDING
        )
    )

    val initialDisputes: List<AdminDispute> = listOf(
        AdminDispute(
            id = "dsp_01",
            entityName = BiText("ماركوس ريد (#02)", "Marcus Red (#02)"),
            reason = BiText("اعتراض على احتساب نقاط الجولة النهائية في بطولة برلين الإقليمية.", "Appeal requesting recount of Berlin Regional final-round tiebreaker points."),
            filedDate = "2026-11-22"
        ),
        AdminDispute(
            id = "dsp_02",
            entityName = BiText("أبيكس GT-R", "Apex GT-R"),
            reason = BiText("طلب مطابقة مستشعر الرياح المعاير في سجل الحلبة #AUTO-2026-01.", "Requesting cross-check of calibrated wind telemetry on proof #AUTO-2026-01."),
            filedDate = "2026-11-21"
        )
    )

    val initialAlerts: List<AntiManipulationAlert> = listOf(
        AntiManipulationAlert(
            id = "alt_01",
            targetName = BiText("تصنيف أفضل 100 متجر — الربع NE", "Top 100 Stores — NE Quadrant"),
            anomalyDetail = BiText("ارتفاع غير طبيعي في تفاعلات التصويت (+410% خلال 12 دقيقة) من نطاق متكرر.", "Abnormal engagement spike (+410% in 12 mins) from clustered signatures."),
            riskScore = 87
        ),
        AntiManipulationAlert(
            id = "alt_02",
            targetName = BiText("طلب وثيقة مكررة #DUP-442", "Duplicate Certificate Claim #DUP-442"),
            anomalyDetail = BiText("تطابق بصمة ملف شهادة مع سجل مؤرشف سابقاً لعام 2024.", "Document hash matches a previously archived 2024 ledger submission."),
            riskScore = 64
        )
    )

    val initialNotifications: List<NotificationItem> = listOf(
        NotificationItem(
            id = "ntf_1",
            title = BiText("تم اعتماد توثيق الإنجاز #8841", "Achievement Proof #8841 Verified"),
            subtitle = BiText("تحديث السجل المكاني العالمي لعام 2026 بنجاح.", "Global Spatial Ledger 2026 updated successfully."),
            timestamp = "10m",
            isUnread = true
        ),
        NotificationItem(
            id = "ntf_2",
            title = BiText("تحديث تصنيف أوروبا Free Fire 2026", "Europe Free Fire 2026 Ranking Updated"),
            subtitle = BiText("أليكس فالكو يحافظ على المركز #01 برصيد 99.4 نقطة.", "Alex Falco holds Rank #01 with 99.4 PTS."),
            timestamp = "1h",
            isUnread = true
        ),
        NotificationItem(
            id = "ntf_3",
            title = BiText("طلبان جديدان في طابور مراجعة الإدارة", "2 New Items in Admin Verification Queue"),
            subtitle = BiText("بانتظار فحص الوثائق والاعتماد الرسمي.", "Awaiting document audit and official approval."),
            timestamp = "3h",
            isUnread = true
        )
    )
}
