package com.example.engine

import com.example.model.BiText
import com.example.model.EntityType

/**
 * Selects the specialized visual & structural profile template rendered for an entity.
 */
enum class EntityProfileTemplateKind {
    PERSON,
    COMPANY,
    SCHOOL,
    UNIVERSITY,
    CAR,
    HOSPITAL,
    PRODUCT,
    GENERIC_EXTENSIBLE
}

/**
 * Unified descriptor for any built-in or future custom entity type inside AL RED LINE.
 * Bridges the extensible 18+ entity type system with the legacy EntityType enum for
 * seamless compatibility with Phase 2 Firestore rules and Phase 3 ranking rubrics.
 */
data class EntityTypeDescriptor(
    val typeId: String,
    val codePrefix: String,
    val label: BiText,
    val legacyEntityType: EntityType,
    val defaultCategoryId: String,
    val templateKind: EntityProfileTemplateKind,
    val isBuiltIn: Boolean = true
)

/**
 * Extensible registry supporting all 17 explicit AL RED LINE entity types plus
 * unlimited future custom entity types registered dynamically at runtime.
 */
class EntityTypeRegistry(
    initialTypes: List<EntityTypeDescriptor> = BuiltInEntityTypes.all
) {
    private val typesById: MutableMap<String, EntityTypeDescriptor> = linkedMapOf()

    init {
        initialTypes.forEach { typesById[it.typeId] = it }
    }

    fun get(typeId: String): EntityTypeDescriptor? = typesById[typeId.lowercase().trim()]

    fun getOrDefault(typeId: String): EntityTypeDescriptor {
        return get(typeId) ?: BuiltInEntityTypes.INSTITUTION
    }

    fun allTypes(): List<EntityTypeDescriptor> = typesById.values.toList()

    fun builtInCount(): Int = typesById.values.count { it.isBuiltIn }

    fun customTypes(): List<EntityTypeDescriptor> = typesById.values.filter { !it.isBuiltIn }

    /**
     * Registers a brand-new entity type dynamically (type #18+ and future extensions)
     * without requiring schema migrations or code recompilation.
     */
    fun registerCustomType(
        typeId: String,
        label: BiText,
        codePrefix: String? = null,
        templateKind: EntityProfileTemplateKind = EntityProfileTemplateKind.GENERIC_EXTENSIBLE,
        defaultCategoryId: String = "institutions"
    ): EntityTypeDescriptor {
        val normalizedId = typeId.lowercase().trim().replace(Regex("[^a-z0-9_]+"), "_")
            .ifBlank { "custom_${typesById.size + 1}" }
        val existing = typesById[normalizedId]
        if (existing != null) return existing

        val derivedPrefix = (codePrefix ?: normalizedId.take(3))
            .uppercase()
            .replace(Regex("[^A-Z0-9]"), "")
            .padEnd(3, 'X')
            .take(4)

        val descriptor = EntityTypeDescriptor(
            typeId = normalizedId,
            codePrefix = derivedPrefix,
            label = label,
            legacyEntityType = when (templateKind) {
                EntityProfileTemplateKind.PERSON -> EntityType.PERSON
                EntityProfileTemplateKind.COMPANY -> EntityType.COMPANY
                EntityProfileTemplateKind.SCHOOL, EntityProfileTemplateKind.UNIVERSITY -> EntityType.SCHOOL
                EntityProfileTemplateKind.CAR -> EntityType.CAR
                EntityProfileTemplateKind.HOSPITAL -> EntityType.HOSPITAL
                EntityProfileTemplateKind.PRODUCT -> EntityType.PRODUCT
                EntityProfileTemplateKind.GENERIC_EXTENSIBLE -> EntityType.INSTITUTION
            },
            defaultCategoryId = defaultCategoryId,
            templateKind = templateKind,
            isBuiltIn = false
        )
        typesById[normalizedId] = descriptor
        return descriptor
    }
}

object BuiltInEntityTypes {
    val PERSON = EntityTypeDescriptor("person", "PER", BiText("بشر / شخص", "Human / Person"), EntityType.PERSON, "people", EntityProfileTemplateKind.PERSON)
    val COMPANY = EntityTypeDescriptor("company", "CMP", BiText("شركة", "Company"), EntityType.COMPANY, "companies", EntityProfileTemplateKind.COMPANY)
    val INSTITUTION = EntityTypeDescriptor("institution", "INS", BiText("مؤسسة", "Institution"), EntityType.INSTITUTION, "institutions", EntityProfileTemplateKind.GENERIC_EXTENSIBLE)
    val SCHOOL = EntityTypeDescriptor("school", "SCH", BiText("مدرسة", "School"), EntityType.SCHOOL, "schools", EntityProfileTemplateKind.SCHOOL)
    val UNIVERSITY = EntityTypeDescriptor("university", "UNI", BiText("جامعة", "University"), EntityType.SCHOOL, "schools", EntityProfileTemplateKind.UNIVERSITY)
    val HOSPITAL = EntityTypeDescriptor("hospital", "HSP", BiText("مستشفى", "Hospital"), EntityType.HOSPITAL, "hospitals", EntityProfileTemplateKind.HOSPITAL)
    val STORE = EntityTypeDescriptor("store", "STR", BiText("متجر", "Store"), EntityType.INSTITUTION, "stores", EntityProfileTemplateKind.GENERIC_EXTENSIBLE)
    val PRODUCT = EntityTypeDescriptor("product", "PRD", BiText("منتج", "Product"), EntityType.PRODUCT, "products", EntityProfileTemplateKind.PRODUCT)
    val CAR = EntityTypeDescriptor("car", "CAR", BiText("سيارة", "Car"), EntityType.CAR, "cars", EntityProfileTemplateKind.CAR)
    val PHONE = EntityTypeDescriptor("phone", "PHN", BiText("هاتف", "Phone"), EntityType.PHONE, "phones", EntityProfileTemplateKind.PRODUCT)
    val ANIMAL = EntityTypeDescriptor("animal", "ANM", BiText("حيوان", "Animal"), EntityType.ANIMAL, "animals", EntityProfileTemplateKind.GENERIC_EXTENSIBLE)
    val GAME = EntityTypeDescriptor("game", "GAM", BiText("لعبة / رياضة إلكترونية", "Game / Esports"), EntityType.GAME_PLAYER, "games", EntityProfileTemplateKind.PERSON)
    val SPORTS_TEAM = EntityTypeDescriptor("sports_team", "SPT", BiText("فريق رياضي", "Sports Team"), EntityType.INSTITUTION, "sports", EntityProfileTemplateKind.GENERIC_EXTENSIBLE)
    val BUILDING = EntityTypeDescriptor("building", "BLD", BiText("مبنى / معلم", "Building / Landmark"), EntityType.INSTITUTION, "institutions", EntityProfileTemplateKind.GENERIC_EXTENSIBLE)
    val INVENTION = EntityTypeDescriptor("invention", "INV", BiText("اختراع", "Invention"), EntityType.PRODUCT, "science", EntityProfileTemplateKind.GENERIC_EXTENSIBLE)
    val ARTWORK = EntityTypeDescriptor("artwork", "ART", BiText("عمل فني", "Artwork"), EntityType.PRODUCT, "arts", EntityProfileTemplateKind.GENERIC_EXTENSIBLE)
    val GOVERNMENT_INSTITUTION = EntityTypeDescriptor("government_institution", "GOV", BiText("مؤسسة حكومية", "Government Institution"), EntityType.INSTITUTION, "institutions", EntityProfileTemplateKind.GENERIC_EXTENSIBLE)

    /** All 17 explicit foundational entity types required by AL RED LINE Phase 4. */
    val all: List<EntityTypeDescriptor> = listOf(
        PERSON,
        COMPANY,
        INSTITUTION,
        SCHOOL,
        UNIVERSITY,
        HOSPITAL,
        STORE,
        PRODUCT,
        CAR,
        PHONE,
        ANIMAL,
        GAME,
        SPORTS_TEAM,
        BUILDING,
        INVENTION,
        ARTWORK,
        GOVERNMENT_INSTITUTION
    )

    fun inferTypeId(legacyType: EntityType, categoryId: String): String {
        return when {
            categoryId == "universities" -> UNIVERSITY.typeId
            legacyType == EntityType.PERSON -> PERSON.typeId
            legacyType == EntityType.COMPANY -> COMPANY.typeId
            legacyType == EntityType.SCHOOL -> SCHOOL.typeId
            legacyType == EntityType.HOSPITAL -> HOSPITAL.typeId
            legacyType == EntityType.CAR -> CAR.typeId
            legacyType == EntityType.PHONE -> PHONE.typeId
            legacyType == EntityType.PRODUCT -> PRODUCT.typeId
            legacyType == EntityType.GAME_PLAYER -> GAME.typeId
            legacyType == EntityType.ANIMAL -> ANIMAL.typeId
            categoryId == "stores" -> STORE.typeId
            categoryId == "sports" -> SPORTS_TEAM.typeId
            categoryId == "arts" -> ARTWORK.typeId
            categoryId == "science" -> INVENTION.typeId
            else -> INSTITUTION.typeId
        }
    }
}
