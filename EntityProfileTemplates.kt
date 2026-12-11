package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.engine.*
import com.example.model.*
import com.example.ui.theme.*

@Composable
fun SchoolTemplateSection(
    details: EntityTemplateDetails.School,
    students: List<ResolvedEntityRelation>,
    teachers: List<ResolvedEntityRelation>,
    principals: List<ResolvedEntityRelation>,
    language: AppLanguage,
    onOpenLinkedEntity: (String) -> Unit
) {
    var selectedTab by remember { mutableIntStateOf(0) }
    val tabs = listOf(
        BiText("أفضل 100 طالب (${students.size})", "Top 100 Students (${students.size})"),
        BiText("أفضل المعلمين (${teachers.size})", "Top Teachers (${teachers.size})"),
        BiText("أفضل المديرين (${principals.size})", "Top Principals (${principals.size})")
    )

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        SectionHeaderAccent(
            title = BiText("ملف المدرسة المتخصص", "Specialized School Profile").get(language),
            trailingText = "EST. ${details.foundedYear}"
        )
        InfoSurfaceCard {
            KeyValueRow(BiText("الموقع:", "Location:").get(language), details.location.get(language))
            KeyValueRow(BiText("تاريخ التأسيس:", "Founded:").get(language), details.foundedYear, isMono = true)
            KeyValueRow(BiText("الإدارة:", "Administration:").get(language), details.administration.get(language))
            KeyValueRow(BiText("المدير الحالي:", "Principal:").get(language), details.principalName.get(language))
            if (details.awards.isNotEmpty()) {
                HorizontalDivider(color = OutlineHairline)
                Text(BiText("الجوائز والتصنيفات:", "Awards & Rankings:").get(language), style = MaterialTheme.typography.labelMedium, color = RedLineGold)
                (details.awards + details.rankingsSummary).forEach { item ->
                    VerifiedBulletRow(item.get(language))
                }
            }
        }

        SubTabChipRow(
            tabs = tabs,
            selectedIndex = selectedTab,
            onSelect = { selectedTab = it },
            language = language,
            tagPrefix = "school_tab"
        )

        val activeList = when (selectedTab) {
            0 -> students
            1 -> teachers
            else -> principals
        }
        LinkedEntitiesListCard(
            relations = activeList,
            emptyMessage = BiText("لا توجد كيانات مرتبطة في هذا التبويب بعد.", "No linked profiles in this roster yet.").get(language),
            language = language,
            onOpenLinkedEntity = onOpenLinkedEntity
        )
    }
}

@Composable
fun UniversityTemplateSection(
    details: EntityTemplateDetails.University,
    faculties: List<ResolvedEntityRelation>,
    professors: List<ResolvedEntityRelation>,
    students: List<ResolvedEntityRelation>,
    language: AppLanguage,
    onOpenLinkedEntity: (String) -> Unit
) {
    var selectedTab by remember { mutableIntStateOf(0) }
    val tabs = listOf(
        BiText("الكليات (${faculties.size})", "Faculties (${faculties.size})"),
        BiText("الأساتذة (${professors.size})", "Professors (${professors.size})"),
        BiText("الطلاب (${students.size})", "Students (${students.size})")
    )

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        SectionHeaderAccent(
            title = BiText("ملف الجامعة المتخصص", "Specialized University Profile").get(language),
            trailingText = "EST. ${details.foundedYear}"
        )
        InfoSurfaceCard {
            KeyValueRow(BiText("الموقع:", "Location:").get(language), details.location.get(language))
            KeyValueRow(BiText("تاريخ التأسيس:", "Founded:").get(language), details.foundedYear, isMono = true)
            KeyValueRow(BiText("رئاسة الجامعة:", "Chancellery:").get(language), details.chancellor.get(language))
            if (details.accreditations.isNotEmpty()) {
                HorizontalDivider(color = OutlineHairline)
                (details.accreditations + details.rankingsSummary).forEach { item ->
                    VerifiedBulletRow(item.get(language))
                }
            }
        }

        SubTabChipRow(
            tabs = tabs,
            selectedIndex = selectedTab,
            onSelect = { selectedTab = it },
            language = language,
            tagPrefix = "university_tab"
        )

        val activeList = when (selectedTab) {
            0 -> faculties
            1 -> professors
            else -> students
        }
        LinkedEntitiesListCard(
            relations = activeList,
            emptyMessage = BiText("لا توجد سجلات مرتبطة في هذا القسم بعد.", "No linked entities in this section yet.").get(language),
            language = language,
            onOpenLinkedEntity = onOpenLinkedEntity
        )
    }
}

@Composable
fun CompanyTemplateSection(
    details: EntityTemplateDetails.Company,
    employees: List<ResolvedEntityRelation>,
    engineers: List<ResolvedEntityRelation>,
    executives: List<ResolvedEntityRelation>,
    products: List<ResolvedEntityRelation>,
    language: AppLanguage,
    onOpenLinkedEntity: (String) -> Unit
) {
    var selectedSubTab by remember { mutableIntStateOf(0) }
    val subTabs = listOf(
        BiText("أفضل الموظفين", "Top Employees"),
        BiText("أفضل المهندسين", "Top Engineers"),
        BiText("أفضل المديرين", "Top Executives"),
        BiText("أفضل المنتجات", "Top Products")
    )

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        SectionHeaderAccent(
            title = BiText("ملف الشركة المتخصص", "Specialized Company Profile").get(language),
            trailingText = "EST. ${details.foundedYear}"
        )

        InfoSurfaceCard {
            KeyValueRow(BiText("تاريخ التأسيس:", "Founded:").get(language), details.foundedYear, isMono = true)
            KeyValueRow(BiText("مجال العمل:", "Sector:").get(language), details.sector.get(language))
            KeyValueRow(BiText("المقر الرئيسي:", "Headquarters:").get(language), details.headquarters.get(language))
        }

        SubTabChipRow(
            tabs = subTabs,
            selectedIndex = selectedSubTab,
            onSelect = { selectedSubTab = it },
            language = language,
            tagPrefix = "company_tab"
        )

        val activeRelations = when (selectedSubTab) {
            0 -> employees
            1 -> engineers
            2 -> executives
            else -> products
        }
        if (activeRelations.isNotEmpty()) {
            LinkedEntitiesListCard(
                relations = activeRelations,
                emptyMessage = "",
                language = language,
                onOpenLinkedEntity = onOpenLinkedEntity
            )
        } else {
            // Fallback to static talent items if a company has no graph links yet
            Surface(
                color = SurfaceLow,
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.dp, OrbitalGold.copy(alpha = 0.45f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    when (selectedSubTab) {
                        0 -> details.topEmployees.forEach { StaticTalentRow(it, language) }
                        1 -> details.topEngineers.forEach { StaticTalentRow(it, language) }
                        2 -> details.topExecutives.forEach { StaticTalentRow(it, language) }
                        else -> details.flagshipProducts.forEach { product ->
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                Icon(Icons.Rounded.Inventory2, contentDescription = null, tint = RedLineGold, modifier = Modifier.size(18.dp))
                                Text(product.get(language), style = MaterialTheme.typography.bodyMedium, color = OnObsidian)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun CarTemplateSection(
    details: EntityTemplateDetails.Car,
    language: AppLanguage,
    onOpenLinkedEntity: (String) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        SectionHeaderAccent(
            title = BiText("ملف السيارة المتخصص", "Specialized Vehicle Profile").get(language),
            trailingText = details.productionYear
        )

        // Clickable Manufacturer Card
        Surface(
            onClick = { details.manufacturerEntityId?.let(onOpenLinkedEntity) },
            enabled = details.manufacturerEntityId != null,
            color = SurfaceLow,
            shape = RoundedCornerShape(14.dp),
            border = BorderStroke(1.dp, OrbitalGold.copy(alpha = 0.65f)),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("car_manufacturer_link")
        ) {
            Row(
                modifier = Modifier.padding(14.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(BiText("الشركة المصنّعة (اضغط لفتح الملف)", "Manufacturer (Tap for Profile)").get(language), style = MaterialTheme.typography.labelSmall, color = MetallicGrey)
                    Text(details.manufacturerName.get(language), style = MaterialTheme.typography.titleMedium, color = ImperialCrownGold)
                }
                if (details.manufacturerEntityId != null) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowForward, contentDescription = null, tint = RedLineGold)
                }
            }
        }

        InfoSurfaceCard {
            KeyValueRow(BiText("الموديل:", "Model:").get(language), details.modelName.get(language))
            KeyValueRow(BiText("سنة الإنتاج:", "Production Year:").get(language), details.productionYear, isMono = true)
            HorizontalDivider(color = OutlineHairline)
            details.specs.forEach { (k, v) ->
                KeyValueRow(k.get(language), v.get(language), isMono = true)
            }
            if (details.awards.isNotEmpty()) {
                HorizontalDivider(color = OutlineHairline)
                details.awards.forEach { award -> VerifiedBulletRow(award.get(language)) }
            }
        }

        if (details.releaseHistory.isNotEmpty()) {
            SectionHeaderAccent(
                title = BiText("تاريخ الإصدارات والأجيال", "Release & Generation History").get(language),
                trailingText = "${details.releaseHistory.size}"
            )
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                details.releaseHistory.forEach { ver ->
                    Surface(
                        color = SurfaceBase,
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, OutlineHairline),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Surface(color = OrbitalGoldContainer, shape = RoundedCornerShape(8.dp)) {
                                Text(ver.year, style = MonoSmStyle, color = ImperialCrownGold, modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp))
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(ver.generation.get(language), style = MaterialTheme.typography.titleSmall, color = OnObsidian)
                                Text(ver.highlight.get(language), style = MaterialTheme.typography.bodySmall, color = OnObsidianVariant)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun PersonTemplateSection(
    details: EntityTemplateDetails.Person,
    allRelations: List<ResolvedEntityRelation>,
    language: AppLanguage,
    onOpenLinkedEntity: (String) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        SectionHeaderAccent(
            title = BiText("ملف الشخص — الهوية والانتماءات", "Person Profile — Identity & Affiliations").get(language)
        )
        InfoSurfaceCard {
            Text(details.bio.get(language), style = MaterialTheme.typography.bodyMedium, color = OnObsidian)
            HorizontalDivider(color = OutlineHairline)
            KeyValueRow(BiText("أعلى مركز محقق:", "Peak Standing:").get(language), details.peakRankTitle.get(language), highlightGold = true)
            KeyValueRow(BiText("النطاق / الجنسية:", "Origin:").get(language), details.nationality.get(language))
            if (details.certificates.isNotEmpty()) {
                HorizontalDivider(color = OutlineHairline)
                details.certificates.forEach { cert -> VerifiedBulletRow(cert.get(language)) }
            }
        }

        if (allRelations.isNotEmpty()) {
            SectionHeaderAccent(
                title = BiText("العلاقات المتداخلة (المدارس، الجامعات، الشركات)", "Interconnected Affiliations & Institutions").get(language),
                trailingText = "${allRelations.size}"
            )
            LinkedEntitiesListCard(
                relations = allRelations,
                emptyMessage = "",
                language = language,
                onOpenLinkedEntity = onOpenLinkedEntity
            )
        }
    }
}

@Composable
fun GenericExtensibleTemplateSection(
    typeLabel: BiText,
    established: String,
    locationOrOrigin: BiText,
    attributes: List<Pair<BiText, BiText>>,
    awards: List<BiText>,
    certifications: List<BiText>,
    allRelations: List<ResolvedEntityRelation>,
    language: AppLanguage,
    onOpenLinkedEntity: (String) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        SectionHeaderAccent(
            title = BiText("قالب متخصص: ${typeLabel.ar}", "Specialized Profile: ${typeLabel.en}").get(language),
            trailingText = established
        )
        InfoSurfaceCard {
            KeyValueRow(BiText("النوع:", "Entity Type:").get(language), typeLabel.get(language), highlightGold = true)
            KeyValueRow(BiText("الموقع / المنشأ:", "Location / Origin:").get(language), locationOrOrigin.get(language))
            if (attributes.isNotEmpty()) {
                HorizontalDivider(color = OutlineHairline)
                attributes.forEach { (k, v) -> KeyValueRow(k.get(language), v.get(language), isMono = true) }
            }
            if (awards.isNotEmpty() || certifications.isNotEmpty()) {
                HorizontalDivider(color = OutlineHairline)
                (awards + certifications).forEach { cert -> VerifiedBulletRow(cert.get(language)) }
            }
        }
        if (allRelations.isNotEmpty()) {
            SectionHeaderAccent(
                title = BiText("الكيانات المرتبطة بهذا الملف", "Linked Knowledge Graph Entities").get(language),
                trailingText = "${allRelations.size}"
            )
            LinkedEntitiesListCard(
                relations = allRelations,
                emptyMessage = "",
                language = language,
                onOpenLinkedEntity = onOpenLinkedEntity
            )
        }
    }
}

@Composable
fun ProvenancedTimelineSection(
    achievements: List<ProvenancedAchievement>,
    language: AppLanguage,
    onOpenAddAchievement: () -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            SectionHeaderAccent(
                title = BiText("السجل الزمني للإنجازات (تراكمي لا يُحذف)", "Immutable Achievement Timeline").get(language),
                modifier = Modifier.weight(1f)
            )
            OutlinedButton(
                onClick = onOpenAddAchievement,
                border = BorderStroke(1.dp, OrbitalGold),
                shape = RoundedCornerShape(999.dp),
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                modifier = Modifier
                    .defaultMinSize(minHeight = 48.dp)
                    .testTag("entity_add_achievement_btn")
            ) {
                Icon(Icons.Rounded.Add, contentDescription = null, tint = ImperialCrownGold, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text(BiText("إضافة إنجاز", "Add").get(language), style = MaterialTheme.typography.labelMedium, color = ImperialCrownGold)
            }
        }

        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            achievements.forEach { ach ->
                val verifColor = when (ach.verificationLevel) {
                    VerificationLevel.OFFICIAL_GOVERNMENT_SEAL,
                    VerificationLevel.INSTITUTIONAL_AUDIT,
                    VerificationLevel.PEER_REVIEWED -> VerifiedEmerald
                    VerificationLevel.PRIMARY_DOCUMENT -> ImperialCrownGold
                    VerificationLevel.PENDING_REVIEW -> MetallicGrey
                }
                Surface(
                    color = SurfaceBase,
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, OutlineHairline),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("achievement_card_${ach.id}")
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Surface(color = OrbitalGoldContainer, shape = RoundedCornerShape(8.dp)) {
                                Text(
                                    text = ach.dateIso,
                                    style = MonoSmStyle,
                                    color = ImperialCrownGold,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                )
                            }
                            Surface(
                                color = verifColor.copy(alpha = 0.14f),
                                shape = RoundedCornerShape(999.dp),
                                border = BorderStroke(0.8.dp, verifColor.copy(alpha = 0.65f))
                            ) {
                                Text(
                                    text = ach.verificationLevel.label.get(language),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = verifColor,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                )
                            }
                        }

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = ach.title.get(language),
                                style = MaterialTheme.typography.titleMedium,
                                color = OnObsidian,
                                modifier = Modifier.weight(1f, fill = false)
                            )
                            TemporalStatusPill(
                                status = if (ach.isProjected) AchievementTemporalStatus.PROJECTED else AchievementTemporalStatus.ACHIEVED,
                                language = language
                            )
                        }

                        Text(
                            text = BiText(
                                "المكان: ${ach.location.ar} · المصدر: ${ach.sourceAuthority.ar}",
                                "Location: ${ach.location.en} · Source: ${ach.sourceAuthority.en}"
                            ).get(language),
                            style = MaterialTheme.typography.bodySmall,
                            color = OnObsidianVariant
                        )
                        Text(
                            text = ach.documentCode,
                            style = MonoSmStyle,
                            color = MetallicGrey
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun LinkedEntitiesListCard(
    relations: List<ResolvedEntityRelation>,
    emptyMessage: String,
    language: AppLanguage,
    onOpenLinkedEntity: (String) -> Unit
) {
    Surface(
        color = SurfaceLow,
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.dp, OrbitalGold.copy(alpha = 0.45f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        if (relations.isEmpty()) {
            Text(
                text = emptyMessage,
                style = MaterialTheme.typography.bodyMedium,
                color = MetallicGrey,
                modifier = Modifier.padding(14.dp)
            )
        } else {
            Column {
                relations.forEachIndexed { idx, rel ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .defaultMinSize(minHeight = 56.dp)
                            .testTag("linked_entity_${rel.targetEntity.id}")
                            .clickable { onOpenLinkedEntity(rel.targetEntity.id) }
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            EntityAvatarMonogram(
                                initials = rel.targetEntity.initials,
                                size = 40.dp,
                                borderColor = OrbitalGold,
                                borderWidth = 1.2.dp
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = rel.targetEntity.name.get(language),
                                    style = MaterialTheme.typography.titleMedium,
                                    color = OnObsidian,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "${rel.edge.roleLabel.get(language)} · ${rel.edge.periodLabel}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = OnObsidianVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            rel.edge.internalRank?.let { r ->
                                Surface(color = OrbitalGoldContainer, shape = RoundedCornerShape(999.dp)) {
                                    Text(
                                        text = "#${r.toString().padStart(2, '0')}",
                                        style = MonoSmStyle,
                                        color = ImperialCrownGold,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                    )
                                }
                            }
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                                contentDescription = BiText("فتح الملف", "Open Profile").get(language),
                                tint = RedLineGold,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                    if (idx < relations.lastIndex) {
                        HorizontalDivider(color = OutlineHairline)
                    }
                }
            }
        }
    }
}

@Composable
private fun SubTabChipRow(
    tabs: List<BiText>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    language: AppLanguage,
    tagPrefix: String
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        tabs.forEachIndexed { idx, label ->
            val active = selectedIndex == idx
            Surface(
                onClick = { onSelect(idx) },
                color = if (active) OrbitalGold else SurfaceHigh,
                shape = RoundedCornerShape(999.dp),
                border = BorderStroke(1.dp, if (active) ImperialCrownGold else OutlineHairline),
                modifier = Modifier.testTag("${tagPrefix}_$idx")
            ) {
                Text(
                    text = label.get(language),
                    style = MaterialTheme.typography.labelMedium,
                    color = if (active) OnOrbitalGold else OnObsidian,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                )
            }
        }
    }
}

@Composable
private fun InfoSurfaceCard(content: @Composable ColumnScope.() -> Unit) {
    Surface(
        color = SurfaceBase,
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.dp, OutlineHairline),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
            content = content
        )
    }
}

@Composable
private fun KeyValueRow(
    key: String,
    value: String,
    isMono: Boolean = false,
    highlightGold: Boolean = false
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(key, style = MaterialTheme.typography.labelMedium, color = MetallicGrey)
        Spacer(Modifier.width(12.dp))
        Text(
            text = value,
            style = if (isMono) MonoSmStyle else MaterialTheme.typography.labelMedium,
            color = if (highlightGold || isMono) ImperialCrownGold else OnObsidian
        )
    }
}

@Composable
private fun VerifiedBulletRow(text: String) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Icon(Icons.Rounded.Verified, contentDescription = null, tint = VerifiedEmerald, modifier = Modifier.size(16.dp))
        Text(text, style = MaterialTheme.typography.bodySmall, color = OnObsidianVariant)
    }
}

@Composable
private fun StaticTalentRow(member: CompanyTalentMember, language: AppLanguage) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(member.name.get(language), style = MaterialTheme.typography.titleMedium, color = OnObsidian)
            Text(member.role.get(language), style = MaterialTheme.typography.bodyMedium, color = OnObsidianVariant)
        }
        Surface(color = OrbitalGoldContainer, shape = RoundedCornerShape(999.dp)) {
            Text(member.rankCode, style = MonoSmStyle, color = ImperialCrownGold, modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp))
        }
    }
}

@Composable
internal fun TemporalStatusPill(
    status: AchievementTemporalStatus,
    language: AppLanguage
) {
    val isAchieved = status == AchievementTemporalStatus.ACHIEVED
    val tint = if (isAchieved) VerifiedEmerald else ImperialCrownGold
    Surface(
        shape = RoundedCornerShape(999.dp),
        color = tint.copy(alpha = 0.14f),
        border = BorderStroke(1.dp, tint.copy(alpha = 0.45f))
    ) {
        Text(
            text = status.badgeLabel.get(language),
            style = MaterialTheme.typography.labelSmall,
            color = tint,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
        )
    }
}
