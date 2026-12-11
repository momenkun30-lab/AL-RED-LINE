package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.engine.*
import com.example.model.AppLanguage
import com.example.model.BiText
import com.example.model.VerificationStatus
import com.example.ui.theme.*

@Composable
fun AdminAccountsRbacPanel(
    currentProfile: UserAccountProfile,
    entityClaims: List<EntityOwnershipClaim>,
    permissionMatrix: List<RoleMatrixRow>,
    feedbackMessage: BiText?,
    language: AppLanguage,
    onDismissFeedback: () -> Unit,
    onReviewEntityClaim: (claimId: String, approve: Boolean) -> Unit,
    onOpenEntityProfile: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Active Governance Identity & Anti-Abuse Banner
        Surface(
            color = SurfaceLow,
            shape = RoundedCornerShape(14.dp),
            border = BorderStroke(1.2.dp, OrbitalGold),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = BiText("الدور النشط في الجلسة:", "Active Session Role:").get(language),
                        style = MaterialTheme.typography.labelMedium,
                        color = OnObsidianVariant
                    )
                    Surface(
                        color = if (currentProfile.role.isGovernanceRole) VerifiedEmerald.copy(alpha = 0.16f) else OrbitalGoldContainer,
                        shape = RoundedCornerShape(999.dp),
                        border = BorderStroke(1.dp, if (currentProfile.role.isGovernanceRole) VerifiedEmerald else OrbitalGold)
                    ) {
                        Text(
                            text = "${currentProfile.role.badgeCode} · ${currentProfile.role.label.get(language)}",
                            style = MonoSmStyle,
                            color = if (currentProfile.role.isGovernanceRole) VerifiedEmerald else ImperialCrownGold,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                }
                Text(
                    text = BiText(
                        "فصل المهام مفعّل: امتلاك ملف كيان لا يمنح صلاحية تعديل التصنيفات أو اعتماد إنجازاته ذاتياً. يمكنك تبديل الدور من شاشة «حسابي» لاختبار الحظر الفوري.",
                        "Separation of Duties Active: Entity ownership never grants ranking edits or self-approval. Switch roles in Account to test live RBAC blocks."
                    ).get(language),
                    style = MaterialTheme.typography.bodySmall,
                    color = OnObsidianVariant
                )
            }
        }

        if (feedbackMessage != null) {
            Surface(
                color = AlertCrimson.copy(alpha = 0.14f),
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, AlertCrimson),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("admin_rbac_feedback_banner")
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = feedbackMessage.get(language),
                        style = MaterialTheme.typography.bodySmall,
                        color = OnObsidian,
                        modifier = Modifier.weight(1f)
                    )
                    IconButton(onClick = onDismissFeedback) {
                        Icon(Icons.Rounded.Close, contentDescription = null, tint = MetallicGrey, modifier = Modifier.size(18.dp))
                    }
                }
            }
        }

        // Section 1: Entity Ownership & Identity Claims Review Queue
        SectionHeaderAccent(
            title = BiText("طابور طلبات ملكية وتوثيق الكيانات", "Entity Ownership & Verification Queue").get(language),
            trailingText = "${entityClaims.size}"
        )

        entityClaims.forEach { claim ->
            val statusColor = when (claim.status) {
                VerificationStatus.APPROVED -> VerifiedEmerald
                VerificationStatus.PENDING -> ImperialCrownGold
                VerificationStatus.REJECTED -> AlertCrimson
            }
            val isSelfOwnedConflict = claim.targetEntityId != null && (
                claim.targetEntityId in currentProfile.ownedEntityIds ||
                    claim.targetEntityId == currentProfile.linkedPersonalEntityId
                )
            Surface(
                color = SurfaceBase,
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.dp, statusColor.copy(alpha = 0.55f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("admin_entity_claim_${claim.id}")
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
                        Surface(
                            color = OrbitalGoldContainer,
                            shape = RoundedCornerShape(999.dp)
                        ) {
                            Text(
                                text = claim.claimType.shortLabel.get(language),
                                style = MonoSmStyle,
                                color = ImperialCrownGold,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                            )
                        }
                        Text(
                            text = claim.status.label.get(language),
                            style = MaterialTheme.typography.labelMedium,
                            color = statusColor
                        )
                    }

                    Text(
                        text = claim.targetEntityName.get(language),
                        style = MaterialTheme.typography.titleMedium,
                        color = OnObsidian
                    )

                    Text(
                        text = "${claim.requesterName} (${claim.requesterRole.label.get(language)}) · ${claim.evidenceReference}",
                        style = MonoSmStyle,
                        color = RedLineGold
                    )

                    Text(
                        text = claim.justification.get(language),
                        style = MaterialTheme.typography.bodySmall,
                        color = OnObsidianVariant
                    )

                    if (claim.reviewerNote.get(language).isNotBlank()) {
                        Text(
                            text = claim.reviewerNote.get(language),
                            style = MaterialTheme.typography.labelSmall,
                            color = MetallicGrey
                        )
                    }

                    if (isSelfOwnedConflict) {
                        Text(
                            text = BiText(
                                "تنبيه فصل المهام: هذا الكيان مملوك لحسابك — سيتم حظر الاعتماد الذاتي تلقائياً.",
                                "Separation of Duties Notice: You own this entity — self-approval will be blocked."
                            ).get(language),
                            style = MaterialTheme.typography.labelSmall,
                            color = AlertCrimson
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        if (claim.status == VerificationStatus.PENDING) {
                            Button(
                                onClick = { onReviewEntityClaim(claim.id, true) },
                                colors = ButtonDefaults.buttonColors(containerColor = VerifiedEmerald, contentColor = OnVerifiedEmerald),
                                shape = RoundedCornerShape(999.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("admin_claim_approve_${claim.id}")
                            ) {
                                Text(BiText("اعتماد", "Approve").get(language))
                            }
                            OutlinedButton(
                                onClick = { onReviewEntityClaim(claim.id, false) },
                                border = BorderStroke(1.dp, AlertCrimson),
                                shape = RoundedCornerShape(999.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("admin_claim_reject_${claim.id}")
                            ) {
                                Text(BiText("رفض", "Reject").get(language), color = AlertCrimson)
                            }
                        }
                        if (!claim.targetEntityId.isNullOrBlank()) {
                            OutlinedButton(
                                onClick = { onOpenEntityProfile(claim.targetEntityId) },
                                border = BorderStroke(1.dp, OutlineGoldMuted),
                                shape = RoundedCornerShape(999.dp)
                            ) {
                                Text(BiText("ملف الكيان", "Entity").get(language), color = RedLineGold)
                            }
                        }
                    }
                }
            }
        }

        // Section 2: 8-Role Anti-Abuse RBAC Matrix
        SectionHeaderAccent(
            title = BiText("مصفوفة الصلاحيات للأدوار الثمانية", "8-Role Anti-Abuse RBAC Matrix").get(language),
            trailingText = BiText("0% اعتماد ذاتي", "0% Self-Approval").get(language)
        )

        permissionMatrix.forEach { row ->
            val isCurrent = row.role == currentProfile.role
            Surface(
                color = if (isCurrent) OrbitalGoldContainer else SurfaceBase,
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.dp, if (isCurrent) ImperialCrownGold else OutlineHairline),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = row.role.label.get(language),
                            style = MaterialTheme.typography.titleSmall,
                            color = if (isCurrent) ImperialCrownGold else OnObsidian
                        )
                        Text(
                            text = row.role.badgeCode,
                            style = MonoSmStyle,
                            color = if (row.role.isGovernanceRole) VerifiedEmerald else RedLineGold
                        )
                    }
                    Text(
                        text = row.role.description.get(language),
                        style = MaterialTheme.typography.bodySmall,
                        color = OnObsidianVariant
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        RbacPill(
                            label = BiText("توثيق للغير", "3rd-Party Audit").get(language),
                            allowed = row.canAuditThirdPartyAchievements,
                            modifier = Modifier.weight(1f)
                        )
                        RbacPill(
                            label = BiText("تعديل التصنيف", "Edit Rankings").get(language),
                            allowed = row.canModifyRankings,
                            modifier = Modifier.weight(1f)
                        )
                        RbacPill(
                            label = BiText("اعتماد ذاتي", "Self-Approve").get(language),
                            allowed = row.canSelfApproveOwnEntity,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun RbacPill(
    label: String,
    allowed: Boolean,
    modifier: Modifier = Modifier
) {
    val color = if (allowed) VerifiedEmerald else AlertCrimson
    Surface(
        color = color.copy(alpha = 0.12f),
        shape = RoundedCornerShape(8.dp),
        border = BorderStroke(0.8.dp, color.copy(alpha = 0.5f)),
        modifier = modifier
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            Icon(
                imageVector = if (allowed) Icons.Rounded.CheckCircle else Icons.Rounded.Block,
                contentDescription = null,
                tint = color,
                modifier = Modifier.size(12.dp)
            )
            Spacer(Modifier.width(4.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = color,
                maxLines = 1
            )
        }
    }
}
