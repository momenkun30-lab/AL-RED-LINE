package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.PushPin
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.example.engine.SocialMediaHelper
import com.example.model.*
import com.example.ui.theme.*
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Reusable Base64 circular avatar with initials fallback (Obsidian + Crimson identity).
 */
@Composable
fun Base64Avatar(
    base64: String,
    fallbackName: String,
    size: Dp,
    modifier: Modifier = Modifier
) {
    val bmp = remember(base64) { SocialMediaHelper.decodeBase64Bitmap(base64) }
    val initials = remember(fallbackName) {
        fallbackName.split(" ").filter { it.isNotBlank() }.take(2)
            .joinToString("") { it.first().uppercase() }.ifBlank { "AL" }
    }
    Box(
        modifier = modifier
            .size(size)
            .clip(CircleShape)
            .background(ObsidianElevated)
            .border(1.2.dp, RedLineCrimson.copy(alpha = 0.65f), CircleShape),
        contentAlignment = Alignment.Center
    ) {
        if (bmp != null) {
            Image(
                bitmap = bmp.asImageBitmap(),
                contentDescription = fallbackName,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        } else {
            Text(
                text = initials,
                color = PureWhite,
                fontWeight = FontWeight.Bold,
                fontSize = (size.value * 0.34f).sp
            )
        }
    }
}

/**
 * Reusable Base64 image renderer for Stories, Covers, and compressed media previews.
 */
@Composable
fun Base64Image(
    base64: String,
    contentDescription: String?,
    contentScale: ContentScale = ContentScale.Crop,
    modifier: Modifier = Modifier
) {
    val bmp = remember(base64) { SocialMediaHelper.decodeBase64Bitmap(base64) }
    if (bmp != null) {
        Image(
            bitmap = bmp.asImageBitmap(),
            contentDescription = contentDescription,
            contentScale = contentScale,
            modifier = modifier
        )
    } else {
        Box(modifier = modifier.background(ObsidianElevated))
    }
}

/**
 * Identity Verification Badge (Section 7).
 * Strictly distinct in color and meaning from AL RED LINE Ranking Titles / Achievement Badges.
 */
@Composable
fun IdentityVerifiedBadge(
    modifier: Modifier = Modifier,
    sizeDp: Int = 16,
    contentDescription: String = "Verified Identity"
) {
    Icon(
        imageVector = Icons.Filled.Verified,
        contentDescription = contentDescription,
        tint = VerifiedIdentityBlue,
        modifier = modifier.size(sizeDp.dp)
    )
}

/**
 * Visual color palette for each official AL RED LINE ranking badge tier.
 * Gold (#1), Silver (#2), Bronze (#3), Crimson Elite (Top 10/100).
 */
private data class BadgeTierStyle(
    val borderColor: Color,
    val glowBrush: Brush,
    val accentColor: Color,
    val chipBg: Color
)

private fun styleForTitleTier(tier: TitleVisualTier, isHistorical: Boolean): BadgeTierStyle {
    val alphaFactor = if (isHistorical) 0.72f else 1.0f
    return when (tier) {
        TitleVisualTier.GOLD_1ST -> BadgeTierStyle(
            borderColor = OrbitalGold.copy(alpha = 0.85f * alphaFactor),
            glowBrush = Brush.linearGradient(
                listOf(
                    Color(0xFF2B2108),
                    Color(0xFF17130A),
                    Color(0xFF281709)
                )
            ),
            accentColor = OrbitalGoldBright,
            chipBg = OrbitalGold.copy(alpha = 0.20f)
        )
        TitleVisualTier.SILVER_2ND -> BadgeTierStyle(
            borderColor = RankSilver.copy(alpha = 0.82f * alphaFactor),
            glowBrush = Brush.linearGradient(
                listOf(
                    Color(0xFF20242C),
                    Color(0xFF12141A),
                    Color(0xFF1C2029)
                )
            ),
            accentColor = RankSilver,
            chipBg = RankSilver.copy(alpha = 0.18f)
        )
        TitleVisualTier.BRONZE_3RD -> BadgeTierStyle(
            borderColor = RankBronze.copy(alpha = 0.82f * alphaFactor),
            glowBrush = Brush.linearGradient(
                listOf(
                    Color(0xFF27180E),
                    Color(0xFF15100D),
                    Color(0xFF22140B)
                )
            ),
            accentColor = RankBronze,
            chipBg = RankBronze.copy(alpha = 0.20f)
        )
        TitleVisualTier.CRIMSON_ELITE -> BadgeTierStyle(
            borderColor = RedLineCrimson.copy(alpha = 0.82f * alphaFactor),
            glowBrush = Brush.linearGradient(
                listOf(
                    Color(0xFF2B0B10),
                    Color(0xFF140A0D),
                    Color(0xFF24090E)
                )
            ),
            accentColor = RedLineCrimsonLight,
            chipBg = RedLineCrimson.copy(alpha = 0.22f)
        )
    }
}

/**
 * Compact clickable verified title chip displayed gracefully beside author names in
 * Community Posts, Comments, Replies, Reels, Stories, and Messenger chats.
 * STRICT RULE: Never renders unverified titles.
 */
@Composable
fun CompactTitleChip(
    title: ProfileRankingTitle?,
    language: AppLanguage,
    onClick: (ProfileRankingTitle) -> Unit,
    modifier: Modifier = Modifier,
    darkOverlay: Boolean = false
) {
    if (title == null || !title.verified) return
    val style = styleForTitleTier(title.visualTier, title.lifecycleStatus == TitleLifecycleStatus.HISTORICAL)
    val bgColor = if (darkOverlay) Color(0xCC0D0D12) else style.chipBg
    Surface(
        shape = RoundedCornerShape(999.dp),
        color = bgColor,
        border = BorderStroke(1.dp, style.borderColor),
        modifier = modifier
            .testTag("compact_title_chip_${title.id}")
            .clickable { onClick(title) }
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(text = title.rankIconEmoji, fontSize = 11.sp)
            Text(
                text = title.displayShortBadge(language),
                color = if (darkOverlay) PureWhite else style.accentColor,
                fontSize = 10.5.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.widthIn(max = 185.dp)
            )
            if (title.lifecycleStatus == TitleLifecycleStatus.HISTORICAL) {
                Icon(
                    imageVector = Icons.Filled.History,
                    contentDescription = "Historical",
                    tint = MetallicSilver,
                    modifier = Modifier.size(11.dp)
                )
            }
        }
    }
}

/**
 * Luxury Metallic Achievement Title Badge Card rendered in Profile Achievement Showcase
 * and My Titles sections. Tapping opens the official TitleVerificationDetailDialog.
 */
@Composable
fun AchievementTitleBadgeCard(
    title: ProfileRankingTitle,
    language: AppLanguage,
    isPinned: Boolean = false,
    canPin: Boolean = false,
    onTogglePin: (() -> Unit)? = null,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    if (!title.verified) return
    val isHistorical = title.lifecycleStatus == TitleLifecycleStatus.HISTORICAL
    val style = styleForTitleTier(title.visualTier, isHistorical)

    Box(
        modifier = modifier
            .testTag("achievement_badge_${title.id}")
            .clip(RoundedCornerShape(18.dp))
            .background(style.glowBrush)
            .border(1.3.dp, style.borderColor, RoundedCornerShape(18.dp))
            .clickable { onClick() }
            .padding(horizontal = 14.dp, vertical = 12.dp)
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(28.dp)
                            .clip(CircleShape)
                            .background(style.chipBg)
                            .border(1.dp, style.borderColor, CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(text = title.rankIconEmoji, fontSize = 14.sp)
                    }
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = style.chipBg
                    ) {
                        Text(
                            text = "#${title.rankPosition} · ${title.geographicTier.let { if (language == AppLanguage.AR) it.labelAr else it.labelEn }}",
                            color = style.accentColor,
                            fontSize = 10.5.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                        )
                    }
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = if (isHistorical) Color(0x339498A3) else Color(0x3310B981)
                    ) {
                        Text(
                            text = if (language == AppLanguage.AR) title.lifecycleStatus.labelAr else title.lifecycleStatus.labelEn,
                            color = if (isHistorical) MetallicSilver else EmeraldVerify,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                        )
                    }
                }
                if (canPin && onTogglePin != null) {
                    IconButton(
                        onClick = onTogglePin,
                        modifier = Modifier
                            .size(32.dp)
                            .testTag("pin_title_btn_${title.id}")
                    ) {
                        Icon(
                            imageVector = if (isPinned) Icons.Filled.PushPin else Icons.Outlined.PushPin,
                            contentDescription = if (language == AppLanguage.AR) "تثبيت اللقب" else "Pin Title",
                            tint = if (isPinned) style.accentColor else MetallicGrey,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            }

            Text(
                text = title.displayTitle(language),
                color = PureWhite,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.ExtraBold,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "${title.displayScope(language)} · ${title.displayPeriod(language)}",
                    color = MetallicSilver,
                    style = MaterialTheme.typography.labelSmall,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.OpenInNew,
                    contentDescription = if (language == AppLanguage.AR) "فتح التصنيف الأصلي" else "Open Original Ranking",
                    tint = style.accentColor,
                    modifier = Modifier.size(14.dp)
                )
            }
        }
    }
}

/**
 * Interactive Title Verification Modal (Section 5.3).
 * Displays all official AL RED LINE ranking provenance and links directly to the original live ranking.
 */
@Composable
fun TitleVerificationDetailDialog(
    title: ProfileRankingTitle,
    language: AppLanguage,
    onDismiss: () -> Unit,
    onOpenOriginalRanking: (ProfileRankingTitle) -> Unit,
    heartCount: Int = 0,
    isHearted: Boolean = false,
    onToggleHeart: (() -> Unit)? = null
) {
    val isAr = language == AppLanguage.AR
    val style = styleForTitleTier(title.visualTier, title.lifecycleStatus == TitleLifecycleStatus.HISTORICAL)
    val dateFormatted = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date(title.earnedAtMillis))

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = ObsidianSurface,
            border = BorderStroke(1.5.dp, style.borderColor),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("title_verification_dialog")
        ) {
            Column(
                modifier = Modifier.padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(52.dp)
                            .clip(CircleShape)
                            .background(style.glowBrush)
                            .border(1.5.dp, style.borderColor, CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(text = title.rankIconEmoji, fontSize = 24.sp)
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (isAr) "وسام تصنيف موثّق · AL RED LINE" else "VERIFIED RANKING TITLE",
                            color = style.accentColor,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = title.displayTitle(language),
                            color = PureWhite,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.ExtraBold
                        )
                    }
                }

                HorizontalDivider(color = ObsidianOutline)

                TitleDetailRow(
                    label = if (isAr) "اسم التصنيف" else "Ranking",
                    value = title.displayRankingName(language)
                )
                TitleDetailRow(
                    label = if (isAr) "المركز المعتمد" else "Verified Rank",
                    value = "#${title.rankPosition}"
                )
                TitleDetailRow(
                    label = if (isAr) "النطاق الجغرافي" else "Geographic Scope",
                    value = "${title.displayScope(language)} (${if (isAr) title.geographicTier.labelAr else title.geographicTier.labelEn})"
                )
                TitleDetailRow(
                    label = if (isAr) "الفترة الزمنية" else "Time Period",
                    value = title.displayPeriod(language)
                )
                TitleDetailRow(
                    label = if (isAr) "حالة اللقب" else "Title Status",
                    value = if (isAr) title.lifecycleStatus.labelAr else title.lifecycleStatus.labelEn,
                    highlightColor = if (title.lifecycleStatus == TitleLifecycleStatus.CURRENT) EmeraldVerify else MetallicSilver
                )
                TitleDetailRow(
                    label = if (isAr) "تاريخ الحصول" else "Earned Date",
                    value = dateFormatted
                )
                TitleDetailRow(
                    label = if (isAr) "حالة التوثيق" else "Verification",
                    value = if (title.verified) {
                        if (isAr) "موثّق رسمياً · ${title.verificationAuthorityAr}" else "Officially Verified · ${title.verificationAuthorityEn}"
                    } else {
                        if (isAr) "غير موثّق" else "Unverified"
                    },
                    highlightColor = EmeraldVerify
                )

                val histNote = if (isAr) title.supersededByNoteAr else title.supersededByNoteEn
                if (histNote.isNotBlank()) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = ObsidianElevated,
                        border = BorderStroke(1.dp, ObsidianOutline)
                    ) {
                        Row(
                            modifier = Modifier.padding(10.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Filled.History,
                                contentDescription = null,
                                tint = MetallicSilver,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = histNote,
                                color = MetallicSilver,
                                style = MaterialTheme.typography.bodySmall
                            )
                        }
                    }
                }

                if (onToggleHeart != null) {
                    OutlinedButton(
                        onClick = onToggleHeart,
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(
                            1.dp,
                            if (isHearted) RedLineCrimson else ObsidianOutline
                        ),
                        colors = ButtonDefaults.outlinedButtonColors(
                            containerColor = if (isHearted) RedLineCrimson.copy(alpha = 0.16f) else ObsidianElevated,
                            contentColor = if (isHearted) RedLineCrimson else PureWhite
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("title_verification_heart_button")
                    ) {
                        Icon(
                            imageVector = if (isHearted) Icons.Filled.Favorite else Icons.Outlined.FavoriteBorder,
                            contentDescription = if (isAr) "إعجاب باللقب" else "Heart title",
                            tint = if (isHearted) RedLineCrimson else MetallicSilver,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = if (isAr) {
                                "قلوب اللقب الموحّدة • $heartCount"
                            } else {
                                "Unified Title Hearts • $heartCount"
                            },
                            fontWeight = FontWeight.Bold
                        )
                    }
                }

                Spacer(modifier = Modifier.height(4.dp))

                Button(
                    onClick = { onOpenOriginalRanking(title) },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = RedLineCrimson,
                        contentColor = PureWhite
                    ),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag("open_original_ranking_button")
                ) {
                    Icon(
                        imageVector = Icons.Filled.EmojiEvents,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = if (isAr) "الانتقال إلى التصنيف الأصلي" else "Open Original Ranking",
                        fontWeight = FontWeight.Bold
                    )
                }

                TextButton(
                    onClick = onDismiss,
                    modifier = Modifier.align(Alignment.CenterHorizontally)
                ) {
                    Text(
                        text = if (isAr) "إغلاق" else "Close",
                        color = MetallicSilver
                    )
                }
            }
        }
    }
}

@Composable
private fun TitleDetailRow(
    label: String,
    value: String,
    highlightColor: Color = PureWhite
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            color = MetallicGrey,
            style = MaterialTheme.typography.labelMedium
        )
        Spacer(modifier = Modifier.width(12.dp))
        Text(
            text = value,
            color = highlightColor,
            style = MaterialTheme.typography.bodySmall,
            fontWeight = FontWeight.SemiBold,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis
        )
    }
}
