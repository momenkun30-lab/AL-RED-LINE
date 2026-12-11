package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.engine.*
import com.example.model.AppLanguage
import com.example.model.BiText
import com.example.ui.theme.*

/**
 * Admin 5-Tier Verification Gate & Historical Record Lifecycle Audit Panel.
 * Enforces the Phase 5 rule that achievements cannot be promoted to VERIFIED /
 * INDEPENDENTLY_CERTIFIED without evidence documents and verification sources.
 */
@Composable
fun AdminRecognitionAuditPanel(
    achievements: List<RecognizedAchievement>,
    historicalRecords: List<HistoricalRecordEntry>,
    feedbackMessage: BiText?,
    language: AppLanguage,
    onDismissFeedback: () -> Unit,
    onPromoteAchievementTier: (
        achievementId: String,
        targetTier: RecognitionVerificationTier,
        extraEvidence: String?,
        extraSource: String?
    ) -> Unit,
    onUpdateHistoricalRecordStatus: (
        recordId: String,
        newStatus: HistoricalRecordLifecycle
    ) -> Unit,
    onGrantTitleFromAchievement: (RecognizedAchievement) -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        if (feedbackMessage != null) {
            Surface(
                color = OrbitalGoldContainer,
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.dp, ImperialCrownGold),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("admin_recognition_feedback_banner")
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = feedbackMessage.get(language),
                        style = MaterialTheme.typography.bodySmall,
                        color = OnOrbitalGoldContainer,
                        modifier = Modifier.weight(1f)
                    )
                    IconButton(onClick = onDismissFeedback) {
                        Icon(
                            Icons.Rounded.Close,
                            contentDescription = BiText("إغلاق", "Dismiss").get(language),
                            tint = ImperialCrownGold
                        )
                    }
                }
            }
        }

        SectionHeaderAccent(
            title = BiText("بوابة التوثيق الخماسية للإنجازات (L1–L5)", "5-Tier Achievement Verification Gate (L1–L5)").get(language),
            trailingText = "${achievements.size}"
        )

        achievements.forEach { ach ->
            var extraDoc by remember(ach.id) { mutableStateOf("") }
            var extraSource by remember(ach.id) { mutableStateOf("") }

            Surface(
                color = SurfaceBase,
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(
                    1.dp,
                    if (ach.isDisplayedAsVerified) VerifiedEmerald.copy(alpha = 0.6f) else OutlineHairline
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("admin_audit_ach_${ach.id}")
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        VerificationTierBadge(
                            tier = ach.verificationTier,
                            isDisplayedAsVerified = ach.isDisplayedAsVerified,
                            language = language
                        )
                        Text(ach.achievedDate, style = MonoSmStyle, color = MetallicGrey)
                    }

                    Text(ach.title.get(language), style = MaterialTheme.typography.titleMedium, color = OnObsidian)
                    Text(
                        text = "${ach.entityName.get(language)} · ${ach.location.get(language)} · ${ach.temporalPeriod.get(language)}",
                        style = MaterialTheme.typography.bodySmall,
                        color = OnObsidianVariant
                    )

                    Text(
                        text = BiText(
                            "المستندات (${ach.evidenceDocuments.size}): ${ach.evidenceDocuments.joinToString(", ").ifBlank { "لا يوجد" }} | المصادر (${ach.verificationSources.size}): ${ach.verificationSources.joinToString(", ").ifBlank { "لا يوجد" }}",
                            "Docs (${ach.evidenceDocuments.size}): ${ach.evidenceDocuments.joinToString(", ").ifBlank { "None" }} | Sources (${ach.verificationSources.size}): ${ach.verificationSources.joinToString(", ").ifBlank { "None" }}"
                        ).get(language),
                        style = MonoSmStyle,
                        color = if (ach.evidenceDocuments.isNotEmpty() && ach.verificationSources.isNotEmpty()) VerifiedEmerald else Color(0xFFF2C27B)
                    )

                    // Allow auditor to append missing evidence/source before promoting to L4/L5
                    if (ach.evidenceDocuments.isEmpty() || ach.verificationSources.isEmpty()) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedTextField(
                                value = extraDoc,
                                onValueChange = { extraDoc = it },
                                label = { Text(BiText("إرفاق رمز مستند", "Add Doc ID").get(language)) },
                                singleLine = true,
                                modifier = Modifier.weight(1f)
                            )
                            OutlinedTextField(
                                value = extraSource,
                                onValueChange = { extraSource = it },
                                label = { Text(BiText("إرفاق مصدر تحقق", "Add Source").get(language)) },
                                singleLine = true,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }

                    // 5-Tier Selector Pills
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        RecognitionVerificationTier.entries.forEach { targetTier ->
                            val isCurrent = ach.verificationTier == targetTier
                            FilterChip(
                                selected = isCurrent,
                                onClick = {
                                    if (!isCurrent) {
                                        onPromoteAchievementTier(
                                            ach.id,
                                            targetTier,
                                            extraDoc.takeIf { it.isNotBlank() },
                                            extraSource.takeIf { it.isNotBlank() }
                                        )
                                        extraDoc = ""
                                        extraSource = ""
                                    }
                                },
                                label = { Text("L${targetTier.level}: ${targetTier.label.get(language)}") },
                                modifier = Modifier.testTag("admin_promote_${ach.id}_${targetTier.name.lowercase()}")
                            )
                        }
                    }

                    if (ach.isDisplayedAsVerified) {
                        OutlinedButton(
                            onClick = { onGrantTitleFromAchievement(ach) },
                            border = BorderStroke(1.dp, ImperialCrownGold),
                            shape = RoundedCornerShape(999.dp),
                            modifier = Modifier.testTag("admin_grant_title_${ach.id}")
                        ) {
                            Icon(Icons.Rounded.WorkspacePremium, contentDescription = null, tint = ImperialCrownGold, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = BiText("منح لقب رسمي مرتبط بالأدلة", "Grant Evidence-Backed Title").get(language),
                                color = ImperialCrownGold
                            )
                        }
                    }
                }
            }
        }

        SectionHeaderAccent(
            title = BiText("إدارة حالات الأرقام القياسية التاريخية", "Historical Records Lifecycle Control").get(language),
            trailingText = "${historicalRecords.size}"
        )

        historicalRecords.forEach { rec ->
            Surface(
                color = SurfaceBase,
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.dp, OutlineHairline),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("admin_record_card_${rec.id}")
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
                        RecordLifecycleBadge(status = rec.recordStatus, language = language)
                        Text(rec.metricValue.get(language), style = MonoSmStyle, color = ImperialCrownGold)
                    }
                    Text(rec.title.get(language), style = MaterialTheme.typography.titleMedium, color = OnObsidian)
                    Text(rec.entityName.get(language), style = MaterialTheme.typography.bodySmall, color = OnObsidianVariant)

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        HistoricalRecordLifecycle.entries.forEach { st ->
                            val isCurrent = rec.recordStatus == st
                            FilterChip(
                                selected = isCurrent,
                                onClick = {
                                    if (!isCurrent) onUpdateHistoricalRecordStatus(rec.id, st)
                                },
                                label = { Text(st.label.get(language)) },
                                modifier = Modifier.testTag("admin_rec_status_${rec.id}_${st.name.lowercase()}")
                            )
                        }
                    }
                }
            }
        }
    }
}
