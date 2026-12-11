package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.engine.EntityClaimType
import com.example.engine.UserAccountProfile
import com.example.model.AppLanguage
import com.example.model.BiText
import com.example.model.EntityRecord
import com.example.ui.theme.*

@Composable
fun EditProfileDialog(
    profile: UserAccountProfile,
    language: AppLanguage,
    onDismiss: () -> Unit,
    onPickPhoto: () -> Unit,
    onSaveProfile: (
        displayName: String,
        bio: String,
        organization: String,
        locationLabel: String,
        notificationsEnabled: Boolean
    ) -> Unit,
    onMarkEmailVerified: () -> Unit,
    onPickCoverPhoto: (() -> Unit)? = null,
    onOpenPlacesAndFamily: (() -> Unit)? = null,
    onOpenPrivacySafety: (() -> Unit)? = null,
    onOpenVerificationHub: (() -> Unit)? = null,
    onOpenEntityClaim: (() -> Unit)? = null,
    onOpenStoryArchive: (() -> Unit)? = null,
    onToggleLanguage: (() -> Unit)? = null,
    onSignOut: (() -> Unit)? = null
) {
    var displayName by remember(profile.displayName) { mutableStateOf(profile.displayName) }
    var bio by remember(profile.bio) { mutableStateOf(profile.bio) }
    var organization by remember(profile.organization) { mutableStateOf(profile.organization) }
    var locationLabel by remember(profile.locationLabel) { mutableStateOf(profile.locationLabel) }
    var notificationsEnabled by remember(profile.notificationsEnabled) { mutableStateOf(profile.notificationsEnabled) }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            color = SurfaceBase,
            shape = RoundedCornerShape(24.dp),
            border = BorderStroke(1.dp, OrbitalGold.copy(alpha = 0.45f)),
            modifier = Modifier
                .padding(horizontal = 18.dp, vertical = 24.dp)
                .fillMaxWidth()
                .widthIn(max = 520.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = BiText("تعديل الملف الشخصي والصورة", "Edit Profile & Photo").get(language),
                    style = MaterialTheme.typography.titleLarge,
                    color = ImperialCrownGold
                )

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 420.dp)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = onPickPhoto,
                        border = BorderStroke(1.dp, OrbitalGold),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("edit_profile_pick_photo_btn")
                    ) {
                        Icon(Icons.Rounded.PhotoLibrary, contentDescription = null, tint = RedLineGold, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = BiText("رفع صورة شخصية من منتقي الصور", "Upload Profile Photo").get(language),
                            color = ImperialCrownGold
                        )
                    }

                    if (onPickCoverPhoto != null) {
                        OutlinedButton(
                            onClick = onPickCoverPhoto,
                            border = BorderStroke(1.dp, VerifiedEmerald.copy(alpha = 0.65f)),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("edit_profile_pick_cover_btn")
                        ) {
                            Icon(Icons.Rounded.Image, contentDescription = null, tint = VerifiedEmerald, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = BiText("تحديث صورة الغلاف", "Update Cover Photo").get(language),
                                color = OnObsidian
                            )
                        }
                    }

                    OutlinedTextField(
                        value = displayName,
                        onValueChange = { displayName = it },
                        label = { Text(BiText("الاسم الكامل", "Full Name").get(language)) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )

                    OutlinedTextField(
                        value = organization,
                        onValueChange = { organization = it },
                        label = { Text(BiText("الشركة أو المؤسسة", "Organization / Affiliation").get(language)) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )

                    OutlinedTextField(
                        value = locationLabel,
                        onValueChange = { locationLabel = it },
                        label = { Text(BiText("المدينة / الدولة", "City / Country").get(language)) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )

                    OutlinedTextField(
                        value = bio,
                        onValueChange = { bio = it },
                        label = { Text(BiText("نبذة مهنية", "Bio").get(language)) },
                        minLines = 2,
                        maxLines = 3,
                        modifier = Modifier.fillMaxWidth()
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = BiText("تفعيل تنبيهات وإشعارات الحساب", "Enable Account Notifications").get(language),
                            style = MaterialTheme.typography.bodyMedium,
                            color = OnObsidian,
                            modifier = Modifier.weight(1f)
                        )
                        Switch(
                            checked = notificationsEnabled,
                            onCheckedChange = { notificationsEnabled = it },
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = OnOrbitalGold,
                                checkedTrackColor = OrbitalGold
                            )
                        )
                    }

                    if (!profile.emailVerified) {
                        Surface(
                            color = OrbitalGoldContainer,
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, OrbitalGold)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(10.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = BiText("البريد غير موثّق بعد", "Email not verified yet").get(language),
                                    style = MaterialTheme.typography.labelMedium,
                                    color = ImperialCrownGold,
                                    modifier = Modifier.weight(1f)
                                )
                                TextButton(onClick = onMarkEmailVerified) {
                                    Text(BiText("توثيق الآن", "Verify Now").get(language), color = VerifiedEmerald)
                                }
                            }
                        }
                    }

                    val hasManagementActions = onOpenPlacesAndFamily != null ||
                        onOpenPrivacySafety != null ||
                        onOpenVerificationHub != null ||
                        onOpenEntityClaim != null ||
                        onOpenStoryArchive != null ||
                        onToggleLanguage != null ||
                        onSignOut != null

                    if (hasManagementActions) {
                        HorizontalDivider(
                            color = OrbitalGold.copy(alpha = 0.25f),
                            modifier = Modifier.padding(vertical = 6.dp)
                        )
                        Text(
                            text = BiText("إدارة الحساب والخصوصية", "Account, Privacy & Settings").get(language),
                            style = MaterialTheme.typography.titleSmall,
                            color = ImperialCrownGold
                        )

                        if (onOpenPlacesAndFamily != null) {
                            OutlinedButton(
                                onClick = {
                                    onDismiss()
                                    onOpenPlacesAndFamily()
                                },
                                border = BorderStroke(1.dp, OrbitalGold.copy(alpha = 0.55f)),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 46.dp)
                                    .testTag("edit_profile_places_family_btn")
                            ) {
                                Icon(Icons.Rounded.LocationOn, contentDescription = null, tint = RedLineGold, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    text = BiText("اختصارات المكان واسم العائلة", "Place Shortcuts & Family Name").get(language),
                                    color = OnObsidian
                                )
                            }
                        }

                        if (onOpenVerificationHub != null) {
                            OutlinedButton(
                                onClick = {
                                    onDismiss()
                                    onOpenVerificationHub()
                                },
                                border = BorderStroke(1.dp, VerifiedEmerald.copy(alpha = 0.55f)),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 46.dp)
                                    .testTag("edit_profile_verification_hub_btn")
                            ) {
                                Icon(Icons.Rounded.Verified, contentDescription = null, tint = VerifiedEmerald, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    text = BiText("مركز التوثيق وطلبات الألقاب", "Verification & Titles Hub").get(language),
                                    color = OnObsidian
                                )
                            }
                        }

                        if (onOpenEntityClaim != null) {
                            OutlinedButton(
                                onClick = {
                                    onDismiss()
                                    onOpenEntityClaim()
                                },
                                border = BorderStroke(1.dp, OrbitalGold.copy(alpha = 0.45f)),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 46.dp)
                                    .testTag("edit_profile_entity_claim_btn")
                            ) {
                                Icon(Icons.Rounded.Business, contentDescription = null, tint = RedLineGold, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    text = BiText("ربط وتوثيق كيان أو شركة", "Claim & Verify Entity").get(language),
                                    color = OnObsidian
                                )
                            }
                        }

                        if (onOpenPrivacySafety != null) {
                            OutlinedButton(
                                onClick = {
                                    onDismiss()
                                    onOpenPrivacySafety()
                                },
                                border = BorderStroke(1.dp, MetallicGrey.copy(alpha = 0.45f)),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 46.dp)
                                    .testTag("edit_profile_privacy_btn")
                            ) {
                                Icon(Icons.Rounded.Shield, contentDescription = null, tint = ImperialCrownGold, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    text = BiText("الخصوصية والأمان والحظر", "Privacy, Safety & Blocks").get(language),
                                    color = OnObsidian
                                )
                            }
                        }

                        if (onOpenStoryArchive != null) {
                            OutlinedButton(
                                onClick = {
                                    onDismiss()
                                    onOpenStoryArchive()
                                },
                                border = BorderStroke(1.dp, MetallicGrey.copy(alpha = 0.45f)),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 46.dp)
                                    .testTag("edit_profile_story_archive_btn")
                            ) {
                                Icon(Icons.Rounded.History, contentDescription = null, tint = ImperialCrownGold, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    text = BiText("أرشيف القصص", "Story Archive").get(language),
                                    color = OnObsidian
                                )
                            }
                        }

                        if (onToggleLanguage != null) {
                            OutlinedButton(
                                onClick = onToggleLanguage,
                                border = BorderStroke(1.dp, MetallicGrey.copy(alpha = 0.45f)),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 46.dp)
                                    .testTag("edit_profile_language_btn")
                            ) {
                                Icon(Icons.Rounded.Language, contentDescription = null, tint = ImperialCrownGold, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    text = BiText("تبديل اللغة (العربية / English)", "Switch Language (Arabic / English)").get(language),
                                    color = OnObsidian
                                )
                            }
                        }

                        if (onSignOut != null) {
                            OutlinedButton(
                                onClick = {
                                    onDismiss()
                                    onSignOut()
                                },
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.65f)),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 46.dp)
                                    .testTag("edit_profile_signout_btn")
                            ) {
                                Icon(Icons.Rounded.Logout, contentDescription = null, tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    text = BiText("تسجيل الخروج", "Sign Out").get(language),
                                    color = MaterialTheme.colorScheme.error
                                )
                            }
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TextButton(onClick = onDismiss) {
                        Text(BiText("إلغاء", "Cancel").get(language), color = MetallicGrey)
                    }
                    Spacer(Modifier.width(8.dp))
                    Button(
                        onClick = {
                            onSaveProfile(
                                displayName.trim(),
                                bio.trim(),
                                organization.trim(),
                                locationLabel.trim(),
                                notificationsEnabled
                            )
                            onDismiss()
                        },
                        enabled = displayName.isNotBlank(),
                        colors = ButtonDefaults.buttonColors(containerColor = OrbitalGold, contentColor = OnOrbitalGold),
                        modifier = Modifier.testTag("edit_profile_save_btn")
                    ) {
                        Text(BiText("حفظ التغييرات", "Save Changes").get(language))
                    }
                }
            }
        }
    }
}

@Composable
fun EntityClaimRequestDialog(
    initialClaimType: EntityClaimType,
    entities: List<EntityRecord>,
    language: AppLanguage,
    onDismiss: () -> Unit,
    onSubmitClaim: (
        claimType: EntityClaimType,
        targetEntityId: String?,
        targetEntityName: String,
        entityTypeId: String,
        evidenceRef: String,
        justification: String
    ) -> Unit
) {
    var selectedType by remember(initialClaimType) { mutableStateOf(initialClaimType) }
    val matchingEntities = remember(selectedType, entities) {
        when (selectedType) {
            EntityClaimType.CLAIM_COMPANY_OWNERSHIP -> entities.filter { it.typeId == "company" }.ifEmpty { entities }
            EntityClaimType.VERIFY_SCHOOL_PROFILE -> entities.filter { it.typeId in setOf("school", "university", "institution") }.ifEmpty { entities }
            EntityClaimType.VERIFY_PERSONAL_IDENTITY -> entities.filter { it.typeId == "human" }.ifEmpty { entities }
            EntityClaimType.CREATE_ENTITY_PROFILE -> emptyList()
        }
    }
    var selectedEntityId by remember(selectedType) { mutableStateOf(matchingEntities.firstOrNull()?.id) }
    var customEntityName by remember { mutableStateOf("") }
    var evidenceRef by remember { mutableStateOf("") }
    var justification by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = SurfaceBase,
        title = {
            Text(
                text = BiText("إدارة الكيانات وطلبات الملكية والتوثيق", "Entity Ownership & Verification Claim").get(language),
                color = ImperialCrownGold
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                // Claim Type Selector
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    EntityClaimType.entries.forEach { type ->
                        val active = type == selectedType
                        Surface(
                            onClick = { selectedType = type },
                            color = if (active) OrbitalGold else SurfaceHigh,
                            shape = RoundedCornerShape(999.dp),
                            border = BorderStroke(1.dp, if (active) ImperialCrownGold else OutlineHairline)
                        ) {
                            Text(
                                text = type.shortLabel.get(language),
                                style = MaterialTheme.typography.labelMedium,
                                color = if (active) OnOrbitalGold else OnObsidian,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                            )
                        }
                    }
                }

                Text(
                    text = selectedType.label.get(language),
                    style = MaterialTheme.typography.titleSmall,
                    color = RedLineGold
                )

                if (selectedType == EntityClaimType.CREATE_ENTITY_PROFILE) {
                    OutlinedTextField(
                        value = customEntityName,
                        onValueChange = { customEntityName = it },
                        label = { Text(BiText("اسم الكيان الجديد المقترح", "Proposed New Entity Name").get(language)) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                } else {
                    Text(
                        text = BiText("اختر الكيان المستهدف:", "Select Target Entity:").get(language),
                        style = MaterialTheme.typography.labelMedium,
                        color = OnObsidianVariant
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        matchingEntities.take(8).forEach { entity ->
                            val isSelected = selectedEntityId == entity.id
                            Surface(
                                onClick = { selectedEntityId = entity.id },
                                color = if (isSelected) OrbitalGoldContainer else SurfaceLow,
                                shape = RoundedCornerShape(10.dp),
                                border = BorderStroke(1.dp, if (isSelected) ImperialCrownGold else OutlineHairline)
                            ) {
                                Text(
                                    text = entity.name.get(language),
                                    style = MaterialTheme.typography.labelMedium,
                                    color = if (isSelected) ImperialCrownGold else OnObsidian,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp)
                                )
                            }
                        }
                    }
                }

                OutlinedTextField(
                    value = evidenceRef,
                    onValueChange = { evidenceRef = it },
                    label = { Text(BiText("رقم المستند الرسمي / السجل التجاري / الهوية", "Official Document / Registry Ref").get(language)) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = justification,
                    onValueChange = { justification = it },
                    label = { Text(BiText("تفاصيل الطلب وصلتك بالكيان", "Justification & Proof Summary").get(language)) },
                    minLines = 2,
                    maxLines = 4,
                    modifier = Modifier.fillMaxWidth()
                )

                // Mandatory Anti-Abuse Notice
                Surface(
                    color = AlertCrimson.copy(alpha = 0.12f),
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, AlertCrimson.copy(alpha = 0.6f))
                ) {
                    Row(
                        modifier = Modifier.padding(10.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.Top
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.GppGood,
                            contentDescription = null,
                            tint = ImperialCrownGold,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = BiText(
                                "سياسة منع إساءة الاستخدام: إثبات ملكية ملف الكيان يمنحك حق تحديث البيانات ورفع الأدلة فقط، ولا يمنحك أي صلاحية لتغيير التصنيفات أو اعتماد إنجازاتك بنفسك.",
                                "Anti-Abuse Policy: Owning an entity profile lets you update public info and submit evidence only — never modify rankings or self-approve achievements."
                            ).get(language),
                            style = MaterialTheme.typography.bodySmall,
                            color = OnObsidianVariant
                        )
                    }
                }
            }
        },
        confirmButton = {
            val targetEntity = matchingEntities.firstOrNull { it.id == selectedEntityId }
            val resolvedName = if (selectedType == EntityClaimType.CREATE_ENTITY_PROFILE) {
                customEntityName.trim()
            } else {
                targetEntity?.name?.get(language).orEmpty()
            }
            Button(
                onClick = {
                    onSubmitClaim(
                        selectedType,
                        if (selectedType == EntityClaimType.CREATE_ENTITY_PROFILE) null else selectedEntityId,
                        resolvedName,
                        targetEntity?.typeId ?: selectedType.defaultEntityTypeId,
                        evidenceRef.trim(),
                        justification.trim().ifBlank {
                            BiText("طلب رسمي موثق بمستندات إثبات.", "Official request backed by verification documents.").get(language)
                        }
                    )
                    onDismiss()
                },
                enabled = resolvedName.isNotBlank(),
                colors = ButtonDefaults.buttonColors(containerColor = OrbitalGold, contentColor = OnOrbitalGold),
                modifier = Modifier.testTag("entity_claim_submit_btn")
            ) {
                Text(BiText("إرسال الطلب للمراجعة", "Submit Claim").get(language))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(BiText("إلغاء", "Cancel").get(language), color = MetallicGrey)
            }
        }
    )
}
