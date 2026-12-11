package com.example.model

enum class AppLanguage {
    AR, EN
}

data class BiText(
    val ar: String,
    val en: String
) {
    fun get(lang: AppLanguage): String = if (lang == AppLanguage.AR) ar else en
}

enum class CategoryGroup(val label: BiText) {
    ALL(BiText("الكل", "All")),
    HUMAN_INSTITUTIONAL(BiText("بشري ومؤسسي", "Human & Institutional")),
    TECH_INDUSTRIAL(BiText("تقني وصناعي", "Tech & Industrial")),
    CULTURE_SPORTS(BiText("ثقافة ورياضة", "Culture & Sports"))
}

enum class EntityType(val label: BiText) {
    PERSON(BiText("شخص", "Person")),
    COMPANY(BiText("شركة", "Company")),
    INSTITUTION(BiText("مؤسسة", "Institution")),
    SCHOOL(BiText("مدرسة وجامعة", "School / University")),
    HOSPITAL(BiText("مستشفى", "Hospital")),
    CAR(BiText("سيارة", "Car")),
    PHONE(BiText("هاتف", "Phone")),
    PRODUCT(BiText("منتج", "Product")),
    GAME_PLAYER(BiText("لاعب / ألعاب", "Esports / Game")),
    ANIMAL(BiText("حيوان", "Animal"))
}

enum class SearchFilterType(val label: BiText) {
    ALL(BiText("الكل", "All")),
    PERSON(BiText("شخص", "Person")),
    COMPANY(BiText("شركة", "Company")),
    SCHOOL(BiText("مدرسة", "School")),
    HOSPITAL(BiText("مستشفى", "Hospital")),
    CAR(BiText("سيارة", "Car")),
    PHONE(BiText("هاتف", "Phone")),
    PRODUCT(BiText("منتج", "Product")),
    GAME(BiText("لعبة", "Game")),
    RANKING(BiText("تصنيف", "Ranking")),
    ACHIEVEMENT(BiText("إنجاز", "Achievement")),
    RECORD(BiText("رقم قياسي", "World Record"))
}

data class CategoryItem(
    val id: String,
    val title: BiText,
    val top100Title: BiText,
    val group: CategoryGroup,
    val iconKey: String,
    val isFeaturedTop100: Boolean,
    val entityCountLabel: String,
    val isEnabled: Boolean = true
)

enum class SpatialLevel(
    val levelIndex: Int,
    val code: String,
    val label: BiText,
    val defaultSelection: BiText,
    val regionOptions: List<BiText>
) {
    CITY(
        1, "LVL 01 · CITY",
        BiText("المدينة", "City"),
        BiText("باريس", "Paris"),
        listOf(BiText("مدينة الخرطوم", "Khartoum"), BiText("باريس", "Paris"), BiText("تونس العاصمة", "Tunis"), BiText("الرياض", "Riyadh"), BiText("طوكيو", "Tokyo"), BiText("إسطنبول", "Istanbul"), BiText("زيورخ", "Zurich"))
    ),
    STATE(
        2, "LVL 02 · STATE",
        BiText("الولاية / المحافظة", "State / Province"),
        BiText("إيل دو فرانس", "Île-de-France"),
        listOf(BiText("ولاية الخرطوم", "Khartoum State"), BiText("إيل دو فرانس", "Île-de-France"), BiText("ولاية تونس", "Tunis Governorate"), BiText("كاليفورنيا", "California"), BiText("بافاريا", "Bavaria"))
    ),
    COUNTRY(
        3, "LVL 03 · COUNTRY",
        BiText("الدولة", "Country"),
        BiText("فرنسا", "France"),
        listOf(BiText("السودان", "Sudan"), BiText("تونس", "Tunisia"), BiText("فرنسا", "France"), BiText("ألمانيا", "Germany"), BiText("السعودية", "Saudi Arabia"), BiText("اليابان", "Japan"), BiText("سويسرا", "Switzerland"))
    ),
    CONTINENT(
        4, "LVL 04 · EU",
        BiText("القارة", "Continent"),
        BiText("أوروبا", "Europe"),
        listOf(BiText("أوروبا", "Europe"), BiText("آسيا", "Asia"), BiText("أفريقيا", "Africa"), BiText("أمريكا الشمالية", "North America"))
    ),
    QUAD_NE(
        5, "LVL 05 · NE",
        BiText("الربع الشمالي الشرقي", "Northeast Quadrant"),
        BiText("الربع الشمالي الشرقي", "Northeast Quadrant"),
        listOf(BiText("الربع الشمالي الشرقي", "Northeast Quadrant"))
    ),
    QUAD_NW(
        6, "LVL 06 · NW",
        BiText("الربع الشمالي الغربي", "Northwest Quadrant"),
        BiText("الربع الشمالي الغربي", "Northwest Quadrant"),
        listOf(BiText("الربع الشمالي الغربي", "Northwest Quadrant"))
    ),
    QUAD_SE(
        7, "LVL 07 · SE",
        BiText("الربع الجنوبي الشرقي", "Southeast Quadrant"),
        BiText("الربع الجنوبي الشرقي", "Southeast Quadrant"),
        listOf(BiText("الربع الجنوبي الشرقي", "Southeast Quadrant"))
    ),
    QUAD_SW(
        8, "LVL 08 · SW",
        BiText("الربع الجنوبي الغربي", "Southwest Quadrant"),
        BiText("الربع الجنوبي الغربي", "Southwest Quadrant"),
        listOf(BiText("الربع الجنوبي الغربي", "Southwest Quadrant"))
    ),
    HEMI_EAST(
        9, "LVL 09 · EAST",
        BiText("النصف الشرقي", "Eastern Hemisphere"),
        BiText("النصف الشرقي", "Eastern Hemisphere"),
        listOf(BiText("النصف الشرقي", "Eastern Hemisphere"))
    ),
    HEMI_WEST(
        10, "LVL 10 · WEST",
        BiText("النصف الغربي", "Western Hemisphere"),
        BiText("النصف الغربي", "Western Hemisphere"),
        listOf(BiText("النصف الغربي", "Western Hemisphere"))
    ),
    WORLD(
        11, "LVL 11 · GLOBAL",
        BiText("العالم", "World"),
        BiText("العالم — النطاق الكوني", "World — Global Scope"),
        listOf(BiText("العالم", "World"))
    )
}

enum class TemporalLevel(
    val shortUnit: String,
    val badge: String,
    val label: BiText,
    val fullDisplay: BiText,
    val timelineFraction: Float
) {
    H1_DECADE("5Y", "H1 DECADE", BiText("النصف الأول من العقد", "1st Half of Decade"), BiText("النصف الأول من العقد (2020–2024)", "1st Half of Decade (2020–2024)"), 0.35f),
    H2_DECADE("5Y", "H2 DECADE", BiText("النصف الثاني من العقد", "2nd Half of Decade"), BiText("النصف الثاني من العقد (2025–2029)", "2nd Half of Decade (2025–2029)"), 0.72f),
    FULL_DECADE("10Y", "DECADE", BiText("العقد الكامل", "Full Decade"), BiText("العقد الكامل (2020–2029)", "Full Decade (2020–2029)"), 0.55f),
    H1_CENTURY("50Y", "H1 CENTURY", BiText("النصف الأول من القرن", "1st Half of Century"), BiText("النصف الأول من القرن (2000–2049)", "1st Half of Century (2000–2049)"), 0.45f),
    H2_CENTURY("50Y", "H2 CENTURY", BiText("النصف الثاني من القرن", "2nd Half of Century"), BiText("النصف الثاني من القرن (2050–2099)", "2nd Half of Century (2050–2099)"), 0.85f),
    FULL_CENTURY("100Y", "CENTURY", BiText("القرن الكامل", "Full Century"), BiText("القرن الكامل (القرن 21)", "Full Century (21st Century)"), 0.60f),
    H1_MILLENNIUM("500Y", "H1 MILLENNIUM", BiText("النصف الأول من الألفية", "1st Half of Millennium"), BiText("النصف الأول من الألفية الثالثة", "1st Half of 3rd Millennium"), 0.25f),
    H2_MILLENNIUM("500Y", "H2 MILLENNIUM", BiText("النصف الثاني من الألفية", "2nd Half of Millennium"), BiText("النصف الثاني من الألفية الثالثة", "2nd Half of 3rd Millennium"), 0.80f),
    FULL_MILLENNIUM("1000Y", "MILLENNIUM", BiText("الألفية الكاملة", "Full Millennium"), BiText("الألفية الكاملة (الألفية الثالثة)", "Full 3rd Millennium"), 0.90f),
    FULL_HISTORY("ALL", "ALL HISTORY", BiText("التاريخ الكامل", "All History"), BiText("التاريخ الكامل الموثق", "Complete Recorded History"), 1.0f)
}

data class HistoricalMilestone(
    val year: String,
    val title: BiText,
    val scope: BiText,
    val proofId: String,
    val isProjected: Boolean = false
)

data class CompanyTalentMember(
    val name: BiText,
    val role: BiText,
    val rankCode: String
)

data class VehicleReleaseVersion(
    val year: String,
    val generation: BiText,
    val highlight: BiText
)

sealed interface EntityTemplateDetails {
    data class Person(
        val bio: BiText,
        val nationality: BiText,
        val peakRankTitle: BiText,
        val certificates: List<BiText>
    ) : EntityTemplateDetails

    data class Company(
        val foundedYear: String,
        val sector: BiText,
        val headquarters: BiText,
        val topEmployees: List<CompanyTalentMember>,
        val topExecutives: List<CompanyTalentMember>,
        val topEngineers: List<CompanyTalentMember>,
        val flagshipProducts: List<BiText>
    ) : EntityTemplateDetails

    data class School(
        val foundedYear: String,
        val location: BiText,
        val administration: BiText,
        val principalName: BiText,
        val awards: List<BiText>,
        val rankingsSummary: List<BiText>
    ) : EntityTemplateDetails

    data class University(
        val foundedYear: String,
        val location: BiText,
        val chancellor: BiText,
        val accreditations: List<BiText>,
        val rankingsSummary: List<BiText>
    ) : EntityTemplateDetails

    data class Car(
        val manufacturerEntityId: String?,
        val manufacturerName: BiText,
        val modelName: BiText,
        val productionYear: String,
        val specs: List<Pair<BiText, BiText>>,
        val awards: List<BiText>,
        val releaseHistory: List<VehicleReleaseVersion>
    ) : EntityTemplateDetails

    data class GenericExtensible(
        val typeDisplayLabel: BiText,
        val establishedOrRelease: String,
        val locationOrOrigin: BiText,
        val attributes: List<Pair<BiText, BiText>>,
        val awards: List<BiText>,
        val certifications: List<BiText>
    ) : EntityTemplateDetails

    data class InstitutionOrAsset(
        val establishedOrRelease: String,
        val classification: BiText,
        val locationOrOrigin: BiText,
        val keySpecs: List<Pair<BiText, BiText>>,
        val certifications: List<BiText>
    ) : EntityTemplateDetails
}

data class EntityRecord(
    val id: String,
    val rank: Int,
    val categoryId: String,
    val type: EntityType,
    val name: BiText,
    val initials: String,
    val countryOrOrigin: BiText,
    val score: Double,
    val highlightMetric: BiText,
    val summary: BiText,
    val proofCode: String,
    val proofAuthority: BiText,
    val verifiedDate: String,
    val badges: List<BiText>,
    val history: List<HistoricalMilestone>,
    val templateDetails: EntityTemplateDetails,
    val geoNodeId: String = "world",
    val latitude: Double = 0.0,
    val longitude: Double = 0.0,
    val eventYear: Int = 2026,
    val eventMonth: Int = 6,
    val eventDay: Int = 15,
    val isProjected: Boolean = false,
    val classificationIds: List<String> = emptyList(),
    val canonicalId: String = "",
    val typeId: String = ""
)

enum class AchievementSpatialBucket(val label: BiText) {
    ALL(BiText("الكل", "All")),
    CITY(BiText("المدينة", "City")),
    COUNTRY(BiText("الدولة", "Country")),
    CONTINENT(BiText("القارة", "Continent")),
    WORLD(BiText("العالم", "World"))
}

enum class AchievementTemporalBucket(val label: BiText) {
    ALL(BiText("الكل", "All")),
    YEAR(BiText("السنة", "Year")),
    DECADE(BiText("العقد", "Decade")),
    CENTURY(BiText("القرن", "Century")),
    FULL_HISTORY(BiText("التاريخ الكامل", "All History"))
}

data class AchievementRecord(
    val id: String,
    val documentCode: String,
    val title: BiText,
    val entityName: BiText,
    val entityId: String,
    val description: BiText,
    val dateLabel: String,
    val locationTag: BiText,
    val verifyingAuthority: BiText,
    val spatialBucket: AchievementSpatialBucket,
    val temporalBucket: AchievementTemporalBucket,
    val isWorldRecord: Boolean
)

enum class VerificationStatus(val label: BiText) {
    PENDING(BiText("قيد المراجعة", "Pending Review")),
    APPROVED(BiText("موثق ومعتمد", "Verified & Approved")),
    REJECTED(BiText("مرفوض — يتطلب إثباتاً إضافياً", "Rejected — More Proof Needed"))
}

data class VerificationRequest(
    val id: String,
    val applicantName: BiText,
    val title: BiText,
    val categoryName: BiText,
    val spatialScope: BiText,
    val temporalScope: BiText,
    val documentReference: String,
    val submittedDate: String,
    val status: VerificationStatus
)

data class AdminDispute(
    val id: String,
    val entityName: BiText,
    val reason: BiText,
    val filedDate: String,
    val isResolved: Boolean = false
)

data class AntiManipulationAlert(
    val id: String,
    val targetName: BiText,
    val anomalyDetail: BiText,
    val riskScore: Int,
    val isDismissed: Boolean = false
)

data class NotificationItem(
    val id: String,
    val title: BiText,
    val subtitle: BiText,
    val timestamp: String,
    val isUnread: Boolean = true
)
