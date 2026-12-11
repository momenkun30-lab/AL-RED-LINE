package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.engine.*
import com.example.model.AppLanguage
import com.example.model.BiText
import com.example.ui.theme.*
import kotlin.math.abs
import kotlin.math.roundToInt

@Composable
fun RankMovementPill(
    movementType: RankMovementType,
    rankDelta: Int,
    language: AppLanguage
) {
    val (label, fg, bg) = when (movementType) {
        RankMovementType.ROSE -> Triple(
            "↑ +${abs(rankDelta)}",
            VerifiedEmerald,
            VerifiedEmerald.copy(alpha = 0.14f)
        )
        RankMovementType.FELL -> Triple(
            "↓ -${abs(rankDelta)}",
            AlertCrimson,
            AlertCrimson.copy(alpha = 0.16f)
        )
        RankMovementType.NEW_ENTRY -> Triple(
            if (language == AppLanguage.AR) "جديد" else "NEW",
            ImperialCrownGold,
            OrbitalGoldContainer
        )
        RankMovementType.UNCHANGED -> Triple(
            "—",
            MetallicGrey,
            SurfaceHigh
        )
    }
    Surface(
        color = bg,
        shape = RoundedCornerShape(999.dp),
        border = BorderStroke(0.8.dp, fg.copy(alpha = 0.55f))
    ) {
        Text(
            text = label,
            style = MonoSmStyle,
            color = fg,
            modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
        )
    }
}

@Composable
fun CriteriaBreakdownPanel(
    breakdown: EvaluationScoreBreakdown,
    language: AppLanguage,
    initiallyExpanded: Boolean = false,
    modifier: Modifier = Modifier
) {
    var expanded by remember(breakdown.rubricId) { mutableStateOf(initiallyExpanded) }

    Surface(
        color = SurfaceLow,
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(1.dp, OutlineHairline),
        modifier = modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { expanded = !expanded }
                    .padding(vertical = 2.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Tune,
                        contentDescription = null,
                        tint = RedLineGold,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = breakdown.rubricTitle.get(language),
                        style = MaterialTheme.typography.labelLarge,
                        color = OnObsidian,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = BiText("تفصيل المعايير", "Criteria").get(language),
                        style = MaterialTheme.typography.labelMedium,
                        color = RedLineGold
                    )
                    Icon(
                        imageVector = if (expanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                        contentDescription = null,
                        tint = RedLineGold,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }

            if (expanded) {
                if (breakdown.popularityIgnored) {
                    Text(
                        text = BiText(
                            "معيار جدارة موثّق بالكامل · الشهرة وعدد المتابعين = 0% وزن",
                            "Verified Merit Rubric · Popularity & Follower Count = 0% Weight"
                        ).get(language),
                        style = MaterialTheme.typography.labelSmall,
                        color = VerifiedEmerald
                    )
                }

                breakdown.items.forEach { item ->
                    val weightPct = (item.normalizedWeight * 100.0).roundToInt()
                    val fraction = (item.rawScore / 100.0).toFloat().coerceIn(0f, 1f)
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "${item.label.get(language)} ($weightPct%)",
                                style = MaterialTheme.typography.bodySmall,
                                color = OnObsidianVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                            Text(
                                text = "${item.rawScore} · +${item.weightedContribution}",
                                style = MonoSmStyle,
                                color = ImperialCrownGold
                            )
                        }
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(6.dp)
                                .clip(RoundedCornerShape(999.dp))
                                .background(SurfaceHigh)
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth(fraction)
                                    .fillMaxHeight()
                                    .clip(RoundedCornerShape(999.dp))
                                    .background(OrbitalGold)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun ImmutableRankingHistoryCard(
    revisions: List<RankingRevision>,
    previousChampion: Pair<String, BiText>?,
    language: AppLanguage,
    modifier: Modifier = Modifier
) {
    if (revisions.isEmpty()) return
    var expanded by remember { mutableStateOf(true) }

    Surface(
        color = SurfaceBase,
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.dp, OutlineGoldMuted),
        modifier = modifier
            .fillMaxWidth()
            .testTag("ranking_history_card")
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { expanded = !expanded },
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.History,
                        contentDescription = null,
                        tint = ImperialCrownGold,
                        modifier = Modifier.size(20.dp)
                    )
                    Column {
                        Text(
                            text = BiText("سجل تاريخ التصنيف (غير قابل للحذف)", "Immutable Ranking History").get(language),
                            style = MaterialTheme.typography.titleMedium,
                            color = OnObsidian
                        )
                        Text(
                            text = BiText(
                                "${revisions.size} مراجعات موثّقة في السجل التاريخي",
                                "${revisions.size} Audited Revisions Preserved"
                            ).get(language),
                            style = MaterialTheme.typography.labelSmall,
                            color = MetallicGrey
                        )
                    }
                }
                Icon(
                    imageVector = if (expanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                    contentDescription = null,
                    tint = RedLineGold
                )
            }

            if (previousChampion != null) {
                Surface(
                    color = SurfaceLow,
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, OrbitalGold.copy(alpha = 0.5f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = BiText("المتصدر السابق (#01):", "Previous #01 Champion:").get(language),
                            style = MaterialTheme.typography.labelMedium,
                            color = OnObsidianVariant
                        )
                        Text(
                            text = previousChampion.second.get(language),
                            style = MaterialTheme.typography.labelLarge,
                            color = ImperialCrownGold
                        )
                    }
                }
            }

            if (expanded) {
                revisions.asReversed().forEach { rev ->
                    Surface(
                        color = SurfaceLow,
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, OutlineHairline),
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
                                    text = "REV #${rev.revisionNumber} · ${rev.timestampIso.take(10)}",
                                    style = MonoSmStyle,
                                    color = RedLineGold
                                )
                                rev.championName?.let { champ ->
                                    Text(
                                        text = "#01 ${champ.get(language)}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = ImperialCrownGold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                            Text(
                                text = rev.reason.get(language),
                                style = MaterialTheme.typography.bodySmall,
                                color = OnObsidian
                            )
                            val movers = rev.risers + rev.fallers
                            if (movers.isNotEmpty()) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    rev.risers.take(2).forEach { r ->
                                        Text(
                                            text = "↑ ${r.displayName.get(language)} (#${r.previousRank}→#${r.newRank})",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = VerifiedEmerald,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.weight(1f, fill = false)
                                        )
                                    }
                                    rev.fallers.take(2).forEach { f ->
                                        Text(
                                            text = "↓ ${f.displayName.get(language)} (#${f.previousRank}→#${f.newRank})",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = AlertCrimson,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.weight(1f, fill = false)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
