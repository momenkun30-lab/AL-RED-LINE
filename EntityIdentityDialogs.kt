package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AddCircle
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.engine.*
import com.example.model.AppLanguage
import com.example.model.BiText
import com.example.model.EntityRecord
import com.example.ui.theme.*

/**
 * Interactive dialog to register a brand-new entity of ANY of the 17 built-in types
 * OR define a brand-new future custom entity type (#18+), optionally linked to a parent entity.
 */
@Composable
fun RegisterEntityDialog(
    availableTypes: List<EntityTypeDescriptor>,
    linkableParents: List<EntityRecord>,
    language: AppLanguage,
    onDismiss: () -> Unit,
    onCreateEntity: (
        name: String,
        typeId: String,
        customTypeName: String?,
        location: String,
        foundedYear: Int,
        summary: String,
        parentEntityId: String?,
        relationType: EntityRelationType?
    ) -> Unit
) {
    var selectedTypeId by remember { mutableStateOf(BuiltInEntityTypes.SCHOOL.typeId) }
    var useCustomType by remember { mutableStateOf(false) }
    var customTypeInput by remember { mutableStateOf("") }
    var nameInput by remember { mutableStateOf("") }
    var locationInput by remember { mutableStateOf("") }
    var yearInput by remember { mutableStateOf("2026") }
    var summaryInput by remember { mutableStateOf("") }
    var selectedParentId by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = SurfaceBase,
        titleContentColor = OnObsidian,
        icon = { Icon(Icons.Rounded.AddCircle, contentDescription = null, tint = ImperialCrownGold) },
        title = {
            Text(
                text = BiText("تسجيل كيان جديد وهوية مستقلة", "Register Standalone Entity Identity").get(language),
                style = MaterialTheme.typography.titleLarge
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = BiText("اختر نوع الكيان (18+ نوعاً قابلاً للتوسع):", "Select Entity Type (18+ Extensible Types):").get(language),
                    style = MaterialTheme.typography.labelMedium,
                    color = RedLineGold
                )

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    availableTypes.forEach { desc ->
                        val active = !useCustomType && selectedTypeId == desc.typeId
                        Surface(
                            onClick = {
                                useCustomType = false
                                selectedTypeId = desc.typeId
                            },
                            color = if (active) OrbitalGold else SurfaceHigh,
                            shape = RoundedCornerShape(999.dp),
                            border = BorderStroke(1.dp, if (active) ImperialCrownGold else OutlineHairline)
                        ) {
                            Text(
                                text = desc.label.get(language),
                                style = MaterialTheme.typography.labelSmall,
                                color = if (active) OnOrbitalGold else OnObsidian,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                            )
                        }
                    }
                    Surface(
                        onClick = { useCustomType = true },
                        color = if (useCustomType) OrbitalGold else SurfaceHigh,
                        shape = RoundedCornerShape(999.dp),
                        border = BorderStroke(1.dp, if (useCustomType) ImperialCrownGold else OutlineGoldMuted),
                        modifier = Modifier.testTag("register_custom_type_chip")
                    ) {
                        Text(
                            text = BiText("+ نوع جديد مستقبلي", "+ New Future Type").get(language),
                            style = MaterialTheme.typography.labelSmall,
                            color = if (useCustomType) OnOrbitalGold else ImperialCrownGold,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                        )
                    }
                }

                if (useCustomType) {
                    OutlinedTextField(
                        value = customTypeInput,
                        onValueChange = { customTypeInput = it },
                        label = { Text(BiText("اسم النوع الجديد (مثلاً: مرصد فضائي)", "New Type Name (e.g. Space Observatory)").get(language)) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("register_custom_type_input")
                    )
                }

                OutlinedTextField(
                    value = nameInput,
                    onValueChange = { nameInput = it },
                    label = { Text(BiText("اسم الكيان", "Entity Name").get(language)) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("register_entity_name_input")
                )
                OutlinedTextField(
                    value = locationInput,
                    onValueChange = { locationInput = it },
                    label = { Text(BiText("الموقع / المدينة / الدولة", "Location / City / Country").get(language)) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("register_entity_location_input")
                )
                OutlinedTextField(
                    value = yearInput,
                    onValueChange = { yearInput = it.filter { ch -> ch.isDigit() }.take(4) },
                    label = { Text(BiText("سنة التأسيس أو الإصدار", "Founding / Release Year").get(language)) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = summaryInput,
                    onValueChange = { summaryInput = it },
                    label = { Text(BiText("نبذة تعريفية عن الكيان", "Entity Summary").get(language)) },
                    maxLines = 2,
                    modifier = Modifier.fillMaxWidth()
                )

                Text(
                    text = BiText("ربط بكيان موجود (اختياري — شبكة العلاقات):", "Link to Parent Entity (Optional Knowledge Graph):").get(language),
                    style = MaterialTheme.typography.labelMedium,
                    color = MetallicGrey
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Surface(
                        onClick = { selectedParentId = null },
                        color = if (selectedParentId == null) OrbitalGoldContainer else SurfaceHigh,
                        shape = RoundedCornerShape(999.dp)
                    ) {
                        Text(
                            text = BiText("مستقل", "Standalone").get(language),
                            style = MaterialTheme.typography.labelSmall,
                            color = OnObsidian,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                        )
                    }
                    linkableParents.forEach { parent ->
                        val active = selectedParentId == parent.id
                        Surface(
                            onClick = { selectedParentId = parent.id },
                            color = if (active) OrbitalGold else SurfaceHigh,
                            shape = RoundedCornerShape(999.dp),
                            border = BorderStroke(1.dp, if (active) ImperialCrownGold else OutlineHairline)
                        ) {
                            Text(
                                text = parent.name.get(language),
                                style = MaterialTheme.typography.labelSmall,
                                color = if (active) OnOrbitalGold else OnObsidian,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val cleanName = nameInput.trim()
                    if (cleanName.isNotBlank()) {
                        val effectiveTypeId = if (useCustomType && customTypeInput.isNotBlank()) {
                            customTypeInput.trim().lowercase().replace(Regex("[^a-z0-9_]+"), "_")
                                .ifBlank { "custom_entity" }
                        } else {
                            selectedTypeId
                        }
                        val inferredRelation = when {
                            selectedParentId == null -> null
                            effectiveTypeId == BuiltInEntityTypes.PERSON.typeId &&
                                linkableParents.firstOrNull { it.id == selectedParentId }?.typeId in setOf("school", "university") ->
                                EntityRelationType.STUDIED_AT
                            effectiveTypeId == BuiltInEntityTypes.PERSON.typeId -> EntityRelationType.EMPLOYED_AT
                            effectiveTypeId in setOf("car", "product", "phone") -> EntityRelationType.MANUFACTURED_BY
                            else -> EntityRelationType.AFFILIATED_WITH
                        }
                        onCreateEntity(
                            cleanName,
                            effectiveTypeId,
                            if (useCustomType) customTypeInput.trim().ifBlank { null } else null,
                            locationInput.trim().ifBlank { if (language == AppLanguage.AR) "العالم" else "Global" },
                            yearInput.toIntOrNull() ?: 2026,
                            summaryInput.trim().ifBlank { cleanName },
                            selectedParentId,
                            inferredRelation
                        )
                    }
                },
                colors = ButtonDefaults.buttonColors(containerColor = OrbitalGold, contentColor = OnOrbitalGold),
                modifier = Modifier.testTag("register_entity_submit_btn")
            ) {
                Text(BiText("إنشاء وفتح الملف", "Create & Open").get(language))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(BiText("إلغاء", "Cancel").get(language), color = MetallicGrey)
            }
        }
    )
}

/**
 * Interactive dialog to append a new immutable, provenance-verified achievement
 * (Date + Location + Source Authority + Verification Level) without deleting older milestones.
 */
@Composable
fun AppendAchievementDialog(
    entityName: String,
    language: AppLanguage,
    onDismiss: () -> Unit,
    onAppend: (
        title: String,
        dateIso: String,
        location: String,
        sourceAuthority: String,
        verificationLevel: VerificationLevel
    ) -> Unit
) {
    var titleInput by remember { mutableStateOf("") }
    var dateInput by remember { mutableStateOf("2026-11-26") }
    var locationInput by remember { mutableStateOf("") }
    var sourceInput by remember { mutableStateOf("") }
    var selectedLevel by remember { mutableStateOf(VerificationLevel.INSTITUTIONAL_AUDIT) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = SurfaceBase,
        titleContentColor = OnObsidian,
        icon = { Icon(Icons.Rounded.Verified, contentDescription = null, tint = VerifiedEmerald) },
        title = {
            Text(
                text = BiText("إضافة إنجاز للسجل التاريخي", "Append Historical Achievement").get(language),
                style = MaterialTheme.typography.titleLarge
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = BiText(
                        "الكيان: $entityName · يُضاف للأرشيف التراكمي دون مسح الإنجازات السابقة.",
                        "Entity: $entityName · Appended permanently without deleting prior records."
                    ).get(language),
                    style = MaterialTheme.typography.bodySmall,
                    color = VerifiedEmerald
                )
                OutlinedTextField(
                    value = titleInput,
                    onValueChange = { titleInput = it },
                    label = { Text(BiText("عنوان الإنجاز", "Achievement Title").get(language)) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("append_ach_title_input")
                )
                OutlinedTextField(
                    value = dateInput,
                    onValueChange = { dateInput = it },
                    label = { Text(BiText("التاريخ (YYYY-MM-DD)", "Date (YYYY-MM-DD)").get(language)) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("append_ach_date_input")
                )
                OutlinedTextField(
                    value = locationInput,
                    onValueChange = { locationInput = it },
                    label = { Text(BiText("المكان", "Location").get(language)) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("append_ach_location_input")
                )
                OutlinedTextField(
                    value = sourceInput,
                    onValueChange = { sourceInput = it },
                    label = { Text(BiText("المصدر / الجهة الموثِّقة", "Source / Verifying Authority").get(language)) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("append_ach_source_input")
                )

                Text(
                    text = BiText("مستوى التوثيق:", "Verification Level:").get(language),
                    style = MaterialTheme.typography.labelMedium,
                    color = RedLineGold
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    VerificationLevel.entries.forEach { lvl ->
                        val active = selectedLevel == lvl
                        Surface(
                            onClick = { selectedLevel = lvl },
                            color = if (active) OrbitalGold else SurfaceHigh,
                            shape = RoundedCornerShape(999.dp),
                            border = BorderStroke(1.dp, if (active) ImperialCrownGold else OutlineHairline)
                        ) {
                            Text(
                                text = lvl.label.get(language),
                                style = MaterialTheme.typography.labelSmall,
                                color = if (active) OnOrbitalGold else OnObsidian,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val cleanTitle = titleInput.trim()
                    if (cleanTitle.isNotBlank()) {
                        onAppend(
                            cleanTitle,
                            dateInput.trim().ifBlank { "2026-11-26" },
                            locationInput.trim().ifBlank { if (language == AppLanguage.AR) "العالم" else "Global" },
                            sourceInput.trim().ifBlank { if (language == AppLanguage.AR) "سجل AL RED LINE الرسمي" else "AL RED LINE Official Registry" },
                            selectedLevel
                        )
                    }
                },
                colors = ButtonDefaults.buttonColors(containerColor = VerifiedEmerald, contentColor = OnVerifiedEmerald),
                modifier = Modifier.testTag("append_ach_submit_btn")
            ) {
                Text(BiText("توثيق وإلحاق بالسجل", "Append to Ledger").get(language))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(BiText("إلغاء", "Cancel").get(language), color = MetallicGrey)
            }
        }
    )
}
