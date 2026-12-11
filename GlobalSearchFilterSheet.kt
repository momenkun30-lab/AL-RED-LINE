package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.FilterAltOff
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.engine.*
import com.example.model.AppLanguage
import com.example.model.BiText
import com.example.model.CategoryItem
import com.example.ui.theme.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GlobalSearchFilterSheet(
    currentFilters: GlobalSearchFilters,
    spatialEngine: SpatialEngine,
    categories: List<CategoryItem>,
    language: AppLanguage,
    onApplyFilters: (GlobalSearchFilters) -> Unit,
    onResetFilters: () -> Unit,
    onDismiss: () -> Unit
) {
    var draft by remember(currentFilters) { mutableStateOf(currentFilters) }

    val continents = remember(spatialEngine) { spatialEngine.nodesByTier(GeoTier.CONTINENT) }
    val countries = remember(spatialEngine, draft.continentId) {
        val allCountries = spatialEngine.nodesByTier(GeoTier.COUNTRY)
        if (draft.continentId == null) allCountries else allCountries.filter { it.parentId == draft.continentId }
    }
    val cities = remember(spatialEngine, draft.countryId, draft.continentId) {
        val allCities = spatialEngine.nodesByTier(GeoTier.CITY)
        when {
            draft.countryId != null -> allCities.filter { city ->
                spatialEngine.ancestryPath(city.id).any { it.id == draft.countryId }
            }
            draft.continentId != null -> allCities.filter { city ->
                spatialEngine.ancestryPath(city.id).any { it.id == draft.continentId }
            }
            else -> allCities
        }
    }

    val entityTypeOptions = remember {
        listOf(
            "human" to BiText("شخص / بشر", "Person / Human"),
            "company" to BiText("شركة", "Company"),
            "school" to BiText("مدرسة", "School"),
            "university" to BiText("جامعة", "University"),
            "hospital" to BiText("مستشفى", "Hospital"),
            "car" to BiText("سيارة", "Car"),
            "phone" to BiText("هاتف", "Phone"),
            "product" to BiText("منتج", "Product"),
            "game" to BiText("لعبة / لاعب", "Game / Player"),
            "institution" to BiText("مؤسسة", "Institution"),
            "animal" to BiText("حيوان", "Animal")
        )
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = SurfaceBase,
        dragHandle = { BottomSheetDefaults.DragHandle(color = OrbitalGold) }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = BiText("الفلاتر المتقدمة (7 أبعاد)", "Advanced 7-Dimension Filters").get(language),
                        style = MaterialTheme.typography.titleLarge,
                        color = ImperialCrownGold
                    )
                    Text(
                        text = BiText("نوع الكيان · القارة · الدولة · المدينة · الزمن · المجال · التوثيق", "Type · Continent · Country · City · Time · Domain · Verification").get(language),
                        style = MaterialTheme.typography.labelSmall,
                        color = OnObsidianVariant
                    )
                }
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Rounded.Close, contentDescription = null, tint = MetallicGrey)
                }
            }

            Column(
                modifier = Modifier
                    .weight(1f, fill = false)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // 1. Entity Type
                FilterChipGroupSection(
                    title = BiText("1. نوع الكيان", "1. Entity Type").get(language),
                    selectedKey = draft.entityTypeId,
                    allLabel = BiText("الكل", "All").get(language),
                    options = entityTypeOptions.map { it.first to it.second.get(language) },
                    onSelect = { draft = draft.copy(entityTypeId = it) }
                )

                // 2. Continent
                FilterChipGroupSection(
                    title = BiText("2. القارة", "2. Continent").get(language),
                    selectedKey = draft.continentId,
                    allLabel = BiText("كل القارات", "All Continents").get(language),
                    options = continents.map { it.id to it.name.get(language) },
                    onSelect = { nextContinent ->
                        draft = draft.copy(
                            continentId = nextContinent,
                            countryId = null,
                            cityId = null
                        )
                    }
                )

                // 3. Country
                FilterChipGroupSection(
                    title = BiText("3. الدولة", "3. Country").get(language),
                    selectedKey = draft.countryId,
                    allLabel = BiText("كل الدول", "All Countries").get(language),
                    options = countries.map { it.id to it.name.get(language) },
                    onSelect = { nextCountry ->
                        draft = draft.copy(
                            countryId = nextCountry,
                            cityId = null
                        )
                    }
                )

                // 4. City
                FilterChipGroupSection(
                    title = BiText("4. المدينة", "4. City").get(language),
                    selectedKey = draft.cityId,
                    allLabel = BiText("كل المدن", "All Cities").get(language),
                    options = cities.map { it.id to it.name.get(language) },
                    onSelect = { nextCity -> draft = draft.copy(cityId = nextCity) }
                )

                // 5. Temporal Period
                FilterChipGroupSection(
                    title = BiText("5. الفترة الزمنية", "5. Temporal Period").get(language),
                    selectedKey = draft.temporalFilter.name,
                    allLabel = null,
                    options = SearchTemporalFilter.entries.map { it.name to it.label.get(language) },
                    onSelect = { key ->
                        val parsed = SearchTemporalFilter.entries.firstOrNull { it.name == key } ?: SearchTemporalFilter.ALL
                        draft = draft.copy(temporalFilter = parsed)
                    }
                )

                // 6. Domain / Category
                FilterChipGroupSection(
                    title = BiText("6. المجال والتصنيف", "6. Domain / Field").get(language),
                    selectedKey = draft.domainId,
                    allLabel = BiText("كل المجالات", "All Domains").get(language),
                    options = categories.map { it.id to it.title.get(language) },
                    onSelect = { draft = draft.copy(domainId = it) }
                )

                // 7. Verification Status
                FilterChipGroupSection(
                    title = BiText("7. حالة التوثيق", "7. Verification Status").get(language),
                    selectedKey = draft.verificationFilter.name,
                    allLabel = null,
                    options = SearchVerificationFilter.entries.map { it.name to it.label.get(language) },
                    onSelect = { key ->
                        val parsed = SearchVerificationFilter.entries.firstOrNull { it.name == key } ?: SearchVerificationFilter.ALL
                        draft = draft.copy(verificationFilter = parsed)
                    }
                )
            }

            HorizontalDivider(color = OutlineHairline)

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = {
                        draft = GlobalSearchFilters()
                        onResetFilters()
                        onDismiss()
                    },
                    border = BorderStroke(1.dp, OutlineHairline),
                    shape = RoundedCornerShape(999.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("search_filters_reset_btn")
                ) {
                    Icon(Icons.Rounded.FilterAltOff, contentDescription = null, tint = MetallicGrey, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(BiText("مسح الكل", "Reset All").get(language), color = OnObsidian)
                }

                Button(
                    onClick = {
                        onApplyFilters(draft)
                        onDismiss()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = OrbitalGold, contentColor = OnOrbitalGold),
                    shape = RoundedCornerShape(999.dp),
                    modifier = Modifier
                        .weight(1.4f)
                        .height(48.dp)
                        .testTag("search_filters_apply_btn")
                ) {
                    Text(
                        text = BiText(
                            "تطبيق الفلاتر (${draft.activeFilterCount})",
                            "Apply Filters (${draft.activeFilterCount})"
                        ).get(language)
                    )
                }
            }
        }
    }
}

@Composable
private fun FilterChipGroupSection(
    title: String,
    selectedKey: String?,
    allLabel: String?,
    options: List<Pair<String, String>>,
    onSelect: (String?) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(
            text = title,
            style = MaterialTheme.typography.labelLarge,
            color = RedLineGold
        )
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            if (allLabel != null) {
                val isAll = selectedKey == null
                Surface(
                    onClick = { onSelect(null) },
                    color = if (isAll) OrbitalGold else SurfaceLow,
                    shape = RoundedCornerShape(999.dp),
                    border = BorderStroke(1.dp, if (isAll) ImperialCrownGold else OutlineHairline)
                ) {
                    Text(
                        text = allLabel,
                        style = MaterialTheme.typography.labelMedium,
                        color = if (isAll) OnOrbitalGold else OnObsidian,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                    )
                }
            }
            options.forEach { (key, label) ->
                val active = selectedKey == key
                Surface(
                    onClick = { onSelect(if (active && allLabel != null) null else key) },
                    color = if (active) OrbitalGold else SurfaceLow,
                    shape = RoundedCornerShape(999.dp),
                    border = BorderStroke(1.dp, if (active) ImperialCrownGold else OutlineHairline)
                ) {
                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelMedium,
                        color = if (active) OnOrbitalGold else OnObsidian,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                    )
                }
            }
        }
    }
}
