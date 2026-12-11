package com.example

import com.example.data.DemoLedgerData
import com.example.data.Phase4EntityGraphSeed
import com.example.engine.*
import com.example.model.BiText
import com.example.model.EntityTemplateDetails
import org.junit.Assert.*
import org.junit.Test

class EntityIdentitySystemTest {

    private fun buildPopulatedRegistry(): EntityIdentityRegistry {
        val registry = EntityIdentityRegistry()
        Phase4EntityGraphSeed.populateRegistry(registry, DemoLedgerData.entities)
        return registry
    }

    @Test
    fun supportsAllSeventeenBuiltInTypesPlusDynamicFutureCustomTypesWithUniqueCanonicalIds() {
        val registry = EntityIdentityRegistry()
        val typeRegistry = registry.typeRegistry

        // All 17 explicit AL RED LINE Phase 4 entity types exist out of the box
        val requiredBuiltInIds = listOf(
            "person", "company", "institution", "school", "university",
            "hospital", "store", "product", "car", "phone", "animal",
            "game", "sports_team", "building", "invention", "artwork",
            "government_institution"
        )
        assertEquals(17, typeRegistry.builtInCount())
        requiredBuiltInIds.forEach { id ->
            assertNotNull("Missing built-in type: $id", typeRegistry.get(id))
        }

        // Dynamically register brand-new future custom entity types (#18+)
        val observatoryType = typeRegistry.registerCustomType(
            typeId = "space_observatory",
            label = BiText("مرصد فضائي", "Space Observatory"),
            codePrefix = "OBS"
        )
        val libraryType = typeRegistry.registerCustomType(
            typeId = "historical_library",
            label = BiText("مكتبة تاريخية", "Historical Library"),
            codePrefix = "LIB"
        )
        assertEquals(19, typeRegistry.allTypes().size)
        assertFalse(observatoryType.isBuiltIn)
        assertFalse(libraryType.isBuiltIn)

        // Create standalone entities across built-in and future custom types and verify unique canonical IDs
        val createdIds = hashSetOf<String>()
        val allTypeIds = requiredBuiltInIds + listOf("space_observatory", "historical_library")
        allTypeIds.forEachIndexed { idx, typeId ->
            val entity = registry.createAndRegisterEntity(
                name = BiText("كيان اختباري $idx", "Test Entity $idx"),
                typeId = typeId,
                locationLabel = BiText("العالم", "Global"),
                foundedOrReleaseYear = 2026,
                summary = BiText("ملف مستقل موحد", "Unified standalone profile")
            )
            assertTrue("Canonical ID must start with ARL-", entity.canonicalId.startsWith("ARL-"))
            assertTrue("Canonical ID must be unique: ${entity.canonicalId}", createdIds.add(entity.canonicalId))
            assertNotNull(registry.getEntity(entity.id))
        }
        assertEquals(19, createdIds.size)
    }

    @Test
    fun specializedProfileTemplatesAndSchoolTop100StudentsRoster() {
        val registry = buildPopulatedRegistry()

        // 1. School Template (Sadiki College)
        val school = registry.getEntity("ent_sadiki_college")
        assertNotNull(school)
        val schoolTemplate = school!!.templateDetails as? EntityTemplateDetails.School
        assertNotNull("School must use specialized School template", schoolTemplate)
        assertEquals("1875", schoolTemplate!!.foundedYear)
        assertTrue(schoolTemplate.awards.isNotEmpty())
        assertTrue(schoolTemplate.rankingsSummary.isNotEmpty())

        // Verify Top 100 Students in School History scaling (add 115 extra students -> top 100 capped cleanly)
        for (i in 4..118) {
            val stu = registry.createAndRegisterEntity(
                name = BiText("طالب رقم $i", "Student #$i"),
                typeId = BuiltInEntityTypes.PERSON.typeId,
                locationLabel = BiText("تونس", "Tunis"),
                foundedOrReleaseYear = 2024,
                summary = BiText("طالب متفوق", "Honors student")
            )
            registry.relationshipGraph.link(
                fromEntityId = stu.id,
                toEntityId = "ent_sadiki_college",
                relationType = EntityRelationType.STUDIED_AT,
                internalRank = i,
                scoreInRelation = 97.0 - (i * 0.1)
            )
        }
        val top100Students = registry.getTopResolvedRelations("ent_sadiki_college", EntityRelationType.HAS_STUDENT, limit = 100)
        assertEquals(100, top100Students.size)
        assertEquals("ent_student_youssef", top100Students.first().targetEntity.id)
        assertEquals(1, top100Students.first().edge.internalRank)
        assertEquals(100, top100Students.last().edge.internalRank)

        // 2. University Template (University of Khartoum)
        val uni = registry.getEntity("ent_uni_khartoum")!!
        val uniTemplate = uni.templateDetails as? EntityTemplateDetails.University
        assertNotNull("University must use specialized University template", uniTemplate)
        assertEquals("1902", uniTemplate!!.foundedYear)
        assertEquals(2, registry.getResolvedRelations("ent_uni_khartoum", EntityRelationType.HAS_FACULTY).size)
        assertEquals(2, registry.getResolvedRelations("ent_uni_khartoum", EntityRelationType.HAS_PROFESSOR).size)
        assertEquals(2, registry.getResolvedRelations("ent_uni_khartoum", EntityRelationType.HAS_STUDENT).size)

        // 3. Company Template (TechNova Global)
        val company = registry.getEntity("ent_technova_corp")!!
        assertTrue(company.templateDetails is EntityTemplateDetails.Company)
        assertTrue(registry.getResolvedRelations("ent_technova_corp", EntityRelationType.HAS_EMPLOYEE).isNotEmpty())
        assertTrue(registry.getResolvedRelations("ent_technova_corp", EntityRelationType.HAS_ENGINEER).isNotEmpty())
        assertTrue(registry.getResolvedRelations("ent_technova_corp", EntityRelationType.HAS_EXECUTIVE).isNotEmpty())
        assertEquals(2, registry.getResolvedRelations("ent_technova_corp", EntityRelationType.MANUFACTURES_PRODUCT).size)

        // 4. Car Template (Apex GT-R Electric)
        val car = registry.getEntity("ent_apex_gt")!!
        val carTemplate = car.templateDetails as? EntityTemplateDetails.Car
        assertNotNull("Car must use specialized Car template", carTemplate)
        assertEquals("ent_apex_motors", carTemplate!!.manufacturerEntityId)
        assertEquals("2026", carTemplate.productionYear)
        assertEquals(3, carTemplate.releaseHistory.size)
    }

    @Test
    fun bidirectionalEntityGraphNavigationWorksInBothDirections() {
        val registry = buildPopulatedRegistry()

        // School -> Student -> Back to School & University
        val sadikiStudents = registry.getResolvedRelations("ent_sadiki_college", EntityRelationType.HAS_STUDENT)
        assertTrue(sadikiStudents.any { it.targetEntity.id == "ent_student_youssef" })

        val youssefSchoolsAndUnis = registry.getResolvedRelations("ent_student_youssef", EntityRelationType.STUDIED_AT)
        val attendedIds = youssefSchoolsAndUnis.map { it.targetEntity.id }.toSet()
        assertTrue("Student profile must list Sadiki College", "ent_sadiki_college" in attendedIds)
        assertTrue("Student profile must list University of Khartoum", "ent_uni_khartoum" in attendedIds)

        // School -> Teacher & Principal -> Back to School
        assertTrue(registry.getResolvedRelations("ent_sadiki_college", EntityRelationType.HAS_TEACHER).any { it.targetEntity.id == "ent_teacher_mansour" })
        assertTrue(registry.getResolvedRelations("ent_teacher_mansour", EntityRelationType.TAUGHT_AT).any { it.targetEntity.id == "ent_sadiki_college" })
        assertTrue(registry.getResolvedRelations("ent_principal_hadi", EntityRelationType.PRINCIPAL_OF).any { it.targetEntity.id == "ent_sadiki_college" })

        // University -> Professor (Dr. Tarig) -> Back to University
        assertTrue(registry.getResolvedRelations("ent_uni_khartoum", EntityRelationType.HAS_PROFESSOR).any { it.targetEntity.id == "ent_dr_tarig_khartoum" })
        assertTrue(registry.getResolvedRelations("ent_dr_tarig_khartoum", EntityRelationType.PROFESSOR_AT).any { it.targetEntity.id == "ent_uni_khartoum" })

        // Company -> Engineer & Product -> Back to Company
        assertTrue(registry.getResolvedRelations("ent_technova_corp", EntityRelationType.HAS_ENGINEER).any { it.targetEntity.id == "ent_eng_kenji" })
        assertTrue(registry.getResolvedRelations("ent_eng_kenji", EntityRelationType.ENGINEERED_AT).any { it.targetEntity.id == "ent_technova_corp" })
        assertTrue(registry.getResolvedRelations("ent_novacore_q9", EntityRelationType.MANUFACTURED_BY).any { it.targetEntity.id == "ent_technova_corp" })

        // Car -> Manufacturer Company -> Back to Car
        assertTrue(registry.getResolvedRelations("ent_apex_gt", EntityRelationType.MANUFACTURED_BY).any { it.targetEntity.id == "ent_apex_motors" })
        assertTrue(registry.getResolvedRelations("ent_apex_motors", EntityRelationType.MANUFACTURES_PRODUCT).any { it.targetEntity.id == "ent_apex_gt" })
    }

    @Test
    fun achievementHistoryIsStrictlyAppendOnlyWithFullProvenanceMetadata() {
        val registry = buildPopulatedRegistry()
        val entityId = "ent_student_youssef"

        val initialTimeline = registry.achievementLedger.getTimeline(entityId)
        val initialCount = initialTimeline.size
        assertTrue("Seeded student should have initial achievements", initialCount >= 2)

        // Append Achievement #1 (Official Government Seal)
        val added1 = registry.appendAchievement(
            entityId = entityId,
            title = BiText("منحة التميز البحثي العالمية", "Global Research Excellence Fellowship"),
            dateIso = "2026-09-10",
            location = BiText("تونس العاصمة، تونس", "Tunis, Tunisia"),
            sourceAuthority = BiText("وزارة التعليم العالي والبحث العلمي", "Ministry of Higher Education"),
            verificationLevel = VerificationLevel.OFFICIAL_GOVERNMENT_SEAL,
            documentCode = "#TN-GOV-2026-501"
        )

        // Append Achievement #2 (Peer-Reviewed)
        val added2 = registry.appendAchievement(
            entityId = entityId,
            title = BiText("نشر ورقة محكّمة في نظرية الأعداد", "Published Peer-Reviewed Paper in Number Theory"),
            dateIso = "2026-11-25",
            location = BiText("الخرطوم / عالمي", "Khartoum / Global"),
            sourceAuthority = BiText("المجلة الدولية للرياضيات التطبيقية", "International Journal of Applied Mathematics"),
            verificationLevel = VerificationLevel.PEER_REVIEWED,
            documentCode = "#IJAM-2026-994"
        )

        val updatedTimeline = registry.achievementLedger.getTimeline(entityId)
        assertEquals(initialCount + 2, updatedTimeline.size)

        // Verify ALL older achievements are preserved intact (never erased!)
        initialTimeline.forEach { oldAch ->
            assertTrue(
                "Older achievement ${oldAch.id} must remain preserved forever",
                updatedTimeline.any { it.id == oldAch.id && it.title == oldAch.title && it.dateIso == oldAch.dateIso }
            )
        }

        // Verify provenance fields (Date, Location, Source, Verification Level) on newly appended records
        val found1 = updatedTimeline.first { it.id == added1.id }
        assertEquals("2026-09-10", found1.dateIso)
        assertEquals("Tunis, Tunisia", found1.location.en)
        assertEquals("Ministry of Higher Education", found1.sourceAuthority.en)
        assertEquals(VerificationLevel.OFFICIAL_GOVERNMENT_SEAL, found1.verificationLevel)

        val found2 = updatedTimeline.first { it.id == added2.id }
        assertEquals(VerificationLevel.PEER_REVIEWED, found2.verificationLevel)
        assertEquals("#IJAM-2026-994", found2.documentCode)
    }

    @Test
    fun dynamicEntityRegistrationAutomaticallyLinksBidirectionallyToParentInstitution() {
        val registry = buildPopulatedRegistry()

        val newStudent = registry.createAndRegisterEntity(
            name = BiText("سلمى التونسي", "Salma Al-Tunisi"),
            typeId = BuiltInEntityTypes.PERSON.typeId,
            locationLabel = BiText("تونس العاصمة", "Tunis"),
            foundedOrReleaseYear = 2026,
            summary = BiText("طالبة ذكاء اصطناعي بالمدرسة الصادقية", "AI honors student at Sadiki College"),
            parentEntityId = "ent_sadiki_college",
            relationToParent = EntityRelationType.STUDIED_AT
        )

        assertTrue(newStudent.canonicalId.startsWith("ARL-PER-"))
        assertTrue(
            registry.getResolvedRelations("ent_sadiki_college", EntityRelationType.HAS_STUDENT)
                .any { it.targetEntity.id == newStudent.id }
        )
        assertTrue(
            registry.getResolvedRelations(newStudent.id, EntityRelationType.STUDIED_AT)
                .any { it.targetEntity.id == "ent_sadiki_college" }
        )
    }
}
