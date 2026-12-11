package com.example

import com.example.engine.*
import com.example.model.TemporalLevel
import com.example.viewmodel.MainViewModel
import org.junit.Assert.*
import org.junit.Test

class GlobalSearchEngineTest {

    @Test
    fun parsesAllFourCanonicalArabicRankingQueries_andProducesLiveRankings() {
        val vm = MainViewModel()

        // 1. أفضل 100 طبيب في أفريقيا عام 2026
        vm.updateGlobalSearchQuery("أفضل 100 طبيب في أفريقيا عام 2026")
        val q1 = vm.uiState.value.globalSearchOutput.parsedRanking
        assertNotNull("Expected parsed ranking for Africa doctors 2026", q1)
        assertEquals("doctors", q1!!.categoryId)
        assertEquals("continent:af", q1.spatialNodeId)
        assertEquals(TemporalScope.Year(2026), q1.temporalScope)
        assertEquals(100, q1.capacityLimit)
        assertTrue("Expected African doctors in live preview", q1.liveRankedPreview.isNotEmpty())

        // 2. أفضل مدرسة في تاريخ تونس
        vm.updateGlobalSearchQuery("أفضل مدرسة في تاريخ تونس")
        val q2 = vm.uiState.value.globalSearchOutput.parsedRanking
        assertNotNull("Expected parsed ranking for Tunisia schools full history", q2)
        assertEquals("schools", q2!!.categoryId)
        assertEquals("country:tn", q2.spatialNodeId)
        assertEquals(TemporalScope.FullHistory, q2.temporalScope)
        assertTrue("Expected Tunisian schools in live preview", q2.liveRankedPreview.isNotEmpty())

        // 3. أفضل لاعب Free Fire في أوروبا خلال عام 2026
        vm.updateGlobalSearchQuery("أفضل لاعب Free Fire في أوروبا خلال عام 2026")
        val q3 = vm.uiState.value.globalSearchOutput.parsedRanking
        assertNotNull("Expected parsed ranking for Europe Free Fire 2026", q3)
        assertEquals("games", q3!!.categoryId)
        assertEquals("continent:eu", q3.spatialNodeId)
        assertEquals(TemporalScope.Year(2026), q3.temporalScope)
        assertTrue("Expected Alex Falco in live EU Free Fire preview", q3.liveRankedPreview.any { it.id == "ent_alex_falco" })

        // 4. أفضل شركة في السودان خلال العقد الحالي
        vm.updateGlobalSearchQuery("أفضل شركة في السودان خلال العقد الحالي")
        val q4 = vm.uiState.value.globalSearchOutput.parsedRanking
        assertNotNull("Expected parsed ranking for Sudan companies current decade", q4)
        assertEquals("companies", q4!!.categoryId)
        assertEquals("country:sd", q4.spatialNodeId)
        assertEquals(TemporalScope.FullDecade(2020), q4.temporalScope)
        assertTrue("Expected Sudan companies in live preview", q4.liveRankedPreview.any { it.id == "ent_nile_grid_sd" })
    }

    @Test
    fun bilingualNormalization_transliterationAliases_andFuzzyTypos_findTargetEntities() {
        val vm = MainViewModel()

        // Arabic without hamza & ta-marbuta variant -> Sadiki College
        vm.updateGlobalSearchQuery("المدرسه الصادقيه")
        assertTrue(vm.uiState.value.globalSearchOutput.entities.any { it.item.id == "ent_sadiki_college" })

        // English transliteration -> Sadiki College
        vm.updateGlobalSearchQuery("Sadiki")
        assertTrue(vm.uiState.value.globalSearchOutput.entities.any { it.item.id == "ent_sadiki_college" })

        // Typo tolerance in English -> TechNova
        vm.updateGlobalSearchQuery("Technvoa")
        assertTrue(vm.uiState.value.globalSearchOutput.entities.any { it.item.id == "ent_technova_corp" })

        // Arabic alias -> Free Fire player Alex Falco
        vm.updateGlobalSearchQuery("فري فاير")
        assertTrue(vm.uiState.value.globalSearchOutput.entities.any { it.item.id == "ent_alex_falco" })

        // Arabic without hamza -> Alex Falco
        vm.updateGlobalSearchQuery("اليكس فالكو")
        assertTrue(vm.uiState.value.globalSearchOutput.entities.any { it.item.id == "ent_alex_falco" })
    }

    @Test
    fun searchesAllEightCoreEntityTypes_andPhase5RecognitionLedger() {
        val vm = MainViewModel()

        val typeQueries = mapOf(
            "human" to "طارق",
            "company" to "تيك نوفا",
            "school" to "الصادقية",
            "hospital" to "مستشفى",
            "car" to "أبيكس",
            "phone" to "هاتف",
            "product" to "نوفاكور",
            "game" to "Free Fire"
        )

        typeQueries.forEach { (typeId, q) ->
            vm.updateGlobalSearchFilters(GlobalSearchFilters(entityTypeId = typeId))
            vm.updateGlobalSearchQuery(q)
            assertTrue(
                "Expected at least one entity match for type=$typeId query=$q",
                vm.uiState.value.globalSearchOutput.entities.isNotEmpty()
            )
        }

        // Phase 5 Achievements, Historical Records & Evidence-Backed Titles indexed
        vm.resetGlobalSearchFilters()
        vm.updateGlobalSearchQuery("أوروبا")
        val out = vm.uiState.value.globalSearchOutput
        assertTrue(out.recognizedAchievements.isNotEmpty())
        assertTrue(out.verifiedTitles.isNotEmpty())
    }

    @Test
    fun sevenDimensionFilters_cascadeSpatially_andFilterVerificationTiers() {
        val vm = MainViewModel()

        // Continent filter: Africa -> includes Khartoum, Tunis, Cairo; excludes Berlin/Paris
        vm.updateGlobalSearchQuery("")
        vm.updateGlobalSearchFilters(GlobalSearchFilters(continentId = "continent:af"))
        val afEntities = vm.uiState.value.globalSearchOutput.entities.map { it.item.id }
        assertTrue("ent_dr_tarig_khartoum" in afEntities)
        assertTrue("ent_sadiki_college" in afEntities)
        assertFalse("ent_marcus_red" in afEntities)

        // Country + Domain + Temporal filter: Sudan + companies + Current Decade
        vm.updateGlobalSearchFilters(
            GlobalSearchFilters(
                countryId = "country:sd",
                domainId = "companies",
                temporalFilter = SearchTemporalFilter.CURRENT_DECADE
            )
        )
        val sdCompanies = vm.uiState.value.globalSearchOutput.entities.map { it.item.id }
        assertTrue("ent_nile_grid_sd" in sdCompanies)
        assertTrue("ent_sudatech_cloud_sd" in sdCompanies)
        assertFalse("ent_technova_corp" in sdCompanies)

        // City filter: Khartoum
        vm.updateGlobalSearchFilters(GlobalSearchFilters(cityId = "city:sd:khartoum"))
        val khartoumIds = vm.uiState.value.globalSearchOutput.entities.map { it.item.id }
        assertTrue("ent_dr_tarig_khartoum" in khartoumIds)
        assertFalse("ent_sadiki_college" in khartoumIds)

        // Verification Status filter: Pending / Unverified vs Independently Certified
        vm.updateGlobalSearchFilters(GlobalSearchFilters(verificationFilter = SearchVerificationFilter.PENDING_OR_UNVERIFIED))
        val pendingAchs = vm.uiState.value.globalSearchOutput.recognizedAchievements
        assertTrue(pendingAchs.isNotEmpty())
        assertTrue(pendingAchs.all { !it.item.isDisplayedAsVerified })

        vm.updateGlobalSearchFilters(GlobalSearchFilters(verificationFilter = SearchVerificationFilter.INDEPENDENTLY_CERTIFIED))
        val certAchs = vm.uiState.value.globalSearchOutput.recognizedAchievements
        assertTrue(certAchs.isNotEmpty())
        assertTrue(certAchs.all { it.item.verificationTier == RecognitionVerificationTier.INDEPENDENTLY_CERTIFIED })
    }

    @Test
    fun autocompleteSuggestions_andApplyParsedRankingToResults_workEndToEnd() {
        val vm = MainViewModel()

        // Partial typing produces instant autocomplete suggestions
        vm.updateGlobalSearchQuery("أفضل 100 طبيب")
        val suggestions = vm.uiState.value.globalSearchOutput.suggestions
        assertTrue("Expected instant autocomplete suggestions while typing", suggestions.isNotEmpty())
        assertTrue(suggestions.any { it.kind == SearchSuggestionKind.RANKING_QUERY })

        // Applying a parsed ranking syncs MainViewModel ranking parameters
        vm.updateGlobalSearchQuery("أفضل شركة في السودان خلال العقد الحالي")
        val intent = vm.uiState.value.globalSearchOutput.parsedRanking!!
        vm.applyParsedRankingToResults(intent)
        assertEquals("companies", vm.uiState.value.selectedCategoryId)
        assertEquals("country:sd", vm.uiState.value.selectedSpatialNodeId)
        assertEquals(TemporalLevel.FULL_DECADE, vm.uiState.value.selectedTemporalLevel)
        assertNotNull(vm.uiState.value.globalRankingOutput)
    }
}
