package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.DirectionsRun
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.example.engine.IdentityCatalog
import com.example.engine.IdentityNumberGenerator
import com.example.engine.IdentityQrMatrixGenerator
import com.example.model.*
import com.example.ui.theme.*
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

fun parseDomainAccent(accentHex: String): Color {
    return try {
        val clean = accentHex.removePrefix("#")
        val value = clean.toLong(16)
        when (clean.length) {
            6 -> Color(0xFF000000L or value)
            8 -> Color(value)
            else -> RedLineCrimson
        }
    } catch (_: Exception) {
        RedLineCrimson
    }
}

fun domainIconForKey(iconKey: String): ImageVector = when (iconKey) {
    "sports" -> Icons.AutoMirrored.Rounded.DirectionsRun
    "gaming" -> Icons.Rounded.SportsEsports
    "programming" -> Icons.Rounded.Code
    "technology" -> Icons.Rounded.Memory
    "medicine" -> Icons.Rounded.MedicalServices
    "engineering" -> Icons.Rounded.Engineering
    "education" -> Icons.Rounded.School
    "sciences" -> Icons.Rounded.Science
    "business" -> Icons.Rounded.AccountBalance
    "arts" -> Icons.Rounded.Palette
    "music" -> Icons.Rounded.MusicNote
    "content_creation" -> Icons.Rounded.VideoLibrary
    "photography" -> Icons.Rounded.PhotoCamera
    "writing" -> Icons.Rounded.EditNote
    "inventions" -> Icons.Rounded.Lightbulb
    "academic" -> Icons.Rounded.WorkspacePremium
    else -> Icons.Rounded.Work
}

fun levelAccentColor(level: DomainExcellenceLevel): Color = when (level) {
    DomainExcellenceLevel.HISTORICAL_ICON -> RedLineGold
    DomainExcellenceLevel.GLOBAL_ACHIEVER -> RedLineCrimsonBright
    DomainExcellenceLevel.CONTINENTAL_ACHIEVER -> VerifiedIdentityBlue
    DomainExcellenceLevel.NATIONAL_ACHIEVER -> VerifiedEmerald
    DomainExcellenceLevel.LOCAL_ACHIEVER -> MetallicGrey
}

fun formatIdentityDate(ms: Long): String {
    if (ms <= 0L) return "2026"
    return SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date(ms))
}

@Composable
fun IdentityQrCanvas(
    payload: String,
    modifier: Modifier = Modifier,
    darkColor: Color = SurfaceLowest,
    lightColor: Color = PureWhite
) {
    val matrix = remember(payload) { IdentityQrMatrixGenerator.generateMatrix(payload, size = 25) }
    Canvas(modifier = modifier) {
        drawRect(color = lightColor, topLeft = Offset.Zero, size = size)
        val count = matrix.size
        val quietZone = 2
        val totalModules = count + quietZone * 2
        val moduleSize = minOf(size.width, size.height) / totalModules.toFloat()
        val offsetX = (size.width - moduleSize * totalModules) / 2f
        val offsetY = (size.height - moduleSize * totalModules) / 2f
        for (r in 0 until count) {
            for (c in 0 until count) {
                if (matrix[r][c]) {
                    drawRect(
                        color = darkColor,
                        topLeft = Offset(
                            x = offsetX + (c + quietZone) * moduleSize,
                            y = offsetY + (r + quietZone) * moduleSize
                        ),
                        size = Size(moduleSize + 0.5f, moduleSize + 0.5f)
                    )
                }
            }
        }
    }
}

/**
 * Section 1 & 6 — Luxury Obsidian & Crimson AL RED LINE IDENTITY CARD
 */
@Composable
fun AlRedLineIdentityCard(
    bundle: UserIdentityBundle,
    domains: List<IdentityDomainDefinition>,
    language: AppLanguage,
    onQrClick: () -> Unit,
    onOverallStatusClick: () -> Unit,
    onTitleClick: (IdentityTitle) -> Unit,
    modifier: Modifier = Modifier
) {
    val profile = bundle.profile
    val qrPayload = remember(profile.identityNumber, profile.qrVerificationHash) {
        IdentityNumberGenerator.qrPayload(profile)
    }

    Card(
        modifier = modifier
            .fillMaxWidth()
            .testTag("al_red_line_identity_card"),
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = SurfaceLowest),
        border = BorderStroke(1.2.dp, RedLineCrimson.copy(alpha = 0.72f))
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.linearGradient(
                        colors = listOf(
                            Color(0xFF1A070A),
                            SurfaceLowest,
                            Color(0xFF14141B),
                            Color(0xFF220A0E)
                        )
                    )
                )
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // Top Passport Crest + QR Quick Button
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(width = 18.dp, height = 4.dp)
                                    .clip(RoundedCornerShape(2.dp))
                                    .background(RedLineCrimsonBright)
                            )
                            Text(
                                text = "AL RED LINE IDENTITY CARD",
                                style = MaterialTheme.typography.labelSmall,
                                color = RedLineCrimsonBright,
                                fontWeight = FontWeight.Black,
                                letterSpacing = 1.4.sp
                            )
                        }
                        Text(
                            text = profile.identityNumber,
                            style = MaterialTheme.typography.labelMedium,
                            fontFamily = FontFamily.Monospace,
                            color = PureWhite,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    Surface(
                        onClick = onQrClick,
                        modifier = Modifier
                            .size(56.dp)
                            .testTag("identity_qr_button"),
                        shape = RoundedCornerShape(12.dp),
                        color = PureWhite,
                        border = BorderStroke(1.5.dp, RedLineCrimson)
                    ) {
                        IdentityQrCanvas(
                            payload = qrPayload,
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(3.dp)
                        )
                    }
                }

                // Showcase Notice if Reference Profile
                if (profile.isReferenceShowcase) {
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = RedLineGold.copy(alpha = 0.14f),
                        border = BorderStroke(1.dp, RedLineGold.copy(alpha = 0.45f))
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                Icons.Rounded.Verified,
                                contentDescription = null,
                                tint = RedLineGold,
                                modifier = Modifier.size(14.dp)
                            )
                            Text(
                                text = if (language == AppLanguage.AR)
                                    "ملف نموذجي مرجعي متعدد المجالات للاستعراض والمقارنة العادلة"
                                else
                                    "Curated multi-domain showcase profile for inspection & comparison",
                                style = MaterialTheme.typography.labelSmall,
                                color = RedLineGold
                            )
                        }
                    }
                }

                // Identity Header: Avatar + Name + Username + Creation Date + Verification Pills
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(62.dp)
                            .clip(CircleShape)
                            .background(SurfaceHigh)
                            .border(2.dp, RedLineCrimsonBright, CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = profile.displayName.take(2).uppercase(),
                            style = MaterialTheme.typography.titleMedium,
                            color = PureWhite,
                            fontWeight = FontWeight.Black
                        )
                    }

                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = profile.displayName,
                                style = MaterialTheme.typography.titleMedium,
                                color = PureWhite,
                                fontWeight = FontWeight.ExtraBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            if (profile.personIdentityVerified) {
                                Icon(
                                    Icons.Rounded.Verified,
                                    contentDescription = if (language == AppLanguage.AR) "هوية شخص موثّقة" else "Verified Person Identity",
                                    tint = VerifiedIdentityBlue,
                                    modifier = Modifier.size(18.dp)
                                )
                            } else if (profile.accountVerified) {
                                Icon(
                                    Icons.Rounded.CheckCircle,
                                    contentDescription = if (language == AppLanguage.AR) "حساب موثّق" else "Verified Account",
                                    tint = VerifiedEmerald,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                        Text(
                            text = "@${profile.username}  •  ${if (language == AppLanguage.AR) "تاريخ الهوية" else "Issued"}: ${formatIdentityDate(profile.identityCreatedAtMs)}",
                            style = MaterialTheme.typography.labelSmall,
                            color = OnObsidianVariant
                        )
                        if (profile.bio.isNotBlank()) {
                            Text(
                                text = profile.bio,
                                style = MaterialTheme.typography.bodySmall,
                                color = PureWhite.copy(alpha = 0.85f),
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }

                // Interactive Overall Identity Status Pill (Section 4)
                val isIncomplete = bundle.overallEvaluation.isIncomplete
                Surface(
                    onClick = onOverallStatusClick,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("identity_overall_status_button"),
                    shape = RoundedCornerShape(14.dp),
                    color = if (isIncomplete) SurfaceBase else RedLineCrimsonContainer.copy(alpha = 0.65f),
                    border = BorderStroke(
                        1.dp,
                        if (isIncomplete) OutlineHairline else RedLineCrimsonBright.copy(alpha = 0.7f)
                    )
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = if (language == AppLanguage.AR) "حالة التميز العام • OVERALL IDENTITY STATUS" else "OVERALL IDENTITY STATUS",
                                style = MaterialTheme.typography.labelSmall,
                                color = if (isIncomplete) OnObsidianVariant else RedLineGold,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = bundle.overallEvaluation.statusLabel.get(language),
                                style = MaterialTheme.typography.titleSmall,
                                color = PureWhite,
                                fontWeight = FontWeight.ExtraBold
                            )
                        }
                        Icon(
                            Icons.Rounded.Info,
                            contentDescription = if (language == AppLanguage.AR) "تفاصيل معايير التقييم" else "Evaluation criteria details",
                            tint = if (isIncomplete) MetallicGrey else RedLineGold,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }

                // 3 Authentic Counters (Achievements / Titles / Active Domains)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    IdentityMetricTile(
                        value = profile.verifiedAchievementsCount.toString(),
                        label = if (language == AppLanguage.AR) "إنجازات موثّقة" else "Verified",
                        modifier = Modifier.weight(1f)
                    )
                    IdentityMetricTile(
                        value = profile.titlesCount.toString(),
                        label = if (language == AppLanguage.AR) "الألقاب الرسمية" else "Titles",
                        modifier = Modifier.weight(1f)
                    )
                    IdentityMetricTile(
                        value = profile.activeDomainsCount.toString(),
                        label = if (language == AppLanguage.AR) "المجالات النشطة" else "Domains",
                        modifier = Modifier.weight(1f)
                    )
                }

                // Top Verified Titles Highlights (Independent, Clickable)
                val topTitles = bundle.activeTitles().take(3)
                if (topTitles.isNotEmpty()) {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = if (language == AppLanguage.AR) "أبرز الألقاب الموثّقة (اضغط للتفاصيل والتصنيف الأصلي)" else "Top Verified Titles (Tap for Official Proof & Ranking)",
                            style = MaterialTheme.typography.labelSmall,
                            color = OnObsidianVariant
                        )
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(topTitles, key = { it.titleId }) { title ->
                                val domain = IdentityCatalog.domainById(title.domainId, domains)
                                CompactVerifiedTitleChip(
                                    title = title,
                                    domain = domain,
                                    language = language,
                                    onClick = { onTitleClick(title) }
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun IdentityMetricTile(
    value: String,
    label: String,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(12.dp),
        color = SurfaceBase.copy(alpha = 0.85f),
        border = BorderStroke(1.dp, OutlineHairline)
    ) {
        Column(
            modifier = Modifier.padding(vertical = 8.dp, horizontal = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = value,
                style = MaterialTheme.typography.titleMedium,
                color = PureWhite,
                fontWeight = FontWeight.Black
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = OnObsidianVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

/**
 * Section 7 — MY DOMAINS Dashboard inside Profile (Strictly Independent Per-Domain Levels)
 */
@Composable
fun MyDomainsDashboardSection(
    bundle: UserIdentityBundle,
    domains: List<IdentityDomainDefinition>,
    language: AppLanguage,
    onDomainClick: (String) -> Unit,
    onSubmitClaimClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .testTag("my_domains_dashboard_section"),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column {
                Text(
                    text = if (language == AppLanguage.AR) "مجالاتي • MY DOMAINS" else "MY DOMAINS",
                    style = MaterialTheme.typography.titleSmall,
                    color = PureWhite,
                    fontWeight = FontWeight.ExtraBold
                )
                Text(
                    text = if (language == AppLanguage.AR)
                        "كل مجال مستقل تماماً — التميز في مجال لا يرفع مجالاً آخر"
                    else
                        "Strictly isolated per domain — excellence never bleeds across fields",
                    style = MaterialTheme.typography.labelSmall,
                    color = OnObsidianVariant
                )
            }
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = RedLineCrimsonContainer,
                border = BorderStroke(1.dp, RedLineCrimson.copy(alpha = 0.6f))
            ) {
                Text(
                    text = "${bundle.domainStandings.size} / ${domains.size}",
                    style = MaterialTheme.typography.labelSmall,
                    color = PureWhite,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                )
            }
        }

        if (bundle.domainStandings.isEmpty()) {
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = SurfaceLow),
                border = BorderStroke(1.dp, OutlineHairline)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            Icons.Rounded.VerifiedUser,
                            contentDescription = null,
                            tint = RedLineCrimsonBright,
                            modifier = Modifier.size(24.dp)
                        )
                        Text(
                            text = if (language == AppLanguage.AR)
                                "لا توجد مجالات موثّقة في هويتك بعد. قدّم أول إنجاز بأدلة رسمية لفتح مجالك الأول."
                            else
                                "No verified domains on your identity yet. Submit an evidence-backed achievement to unlock your first domain.",
                            style = MaterialTheme.typography.bodySmall,
                            color = OnObsidianVariant
                        )
                    }
                    OutlinedButton(
                        onClick = onSubmitClaimClick,
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("empty_domains_submit_claim_btn"),
                        border = BorderStroke(1.dp, RedLineCrimsonBright),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = PureWhite)
                    ) {
                        Icon(Icons.Rounded.UploadFile, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(
                            if (language == AppLanguage.AR) "تقديم إنجاز للتوثيق المستقل" else "Submit Achievement for Verification"
                        )
                    }
                }
            }
        } else {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                bundle.domainStandings.forEach { standing ->
                    val domainDef = IdentityCatalog.domainById(standing.domainId, domains)
                    val accent = parseDomainAccent(domainDef.accentHex)
                    val levelColor = levelAccentColor(standing.level)
                    val domainTitles = bundle.titlesForDomain(standing.domainId)

                    Card(
                        onClick = { onDomainClick(standing.domainId) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("my_domain_card_${standing.domainId}"),
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = SurfaceLow),
                        border = BorderStroke(1.dp, accent.copy(alpha = 0.5f))
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(46.dp)
                                    .clip(RoundedCornerShape(13.dp))
                                    .background(accent.copy(alpha = 0.16f))
                                    .border(1.dp, accent.copy(alpha = 0.65f), RoundedCornerShape(13.dp)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = domainIconForKey(domainDef.iconKey),
                                    contentDescription = domainDef.name.get(language),
                                    tint = accent,
                                    modifier = Modifier.size(24.dp)
                                )
                            }

                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Text(
                                        text = domainDef.name.get(language),
                                        style = MaterialTheme.typography.titleSmall,
                                        color = PureWhite,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = "• #${standing.bestRank}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = RedLineGold,
                                        fontWeight = FontWeight.Black
                                    )
                                }

                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = levelColor.copy(alpha = 0.16f),
                                    border = BorderStroke(1.dp, levelColor.copy(alpha = 0.55f))
                                ) {
                                    Text(
                                        text = standing.level.label.get(language),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = levelColor,
                                        fontWeight = FontWeight.ExtraBold,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                    )
                                }

                                val leadTitle = domainTitles.firstOrNull { it.isCurrent } ?: domainTitles.firstOrNull()
                                if (leadTitle != null) {
                                    Text(
                                        text = leadTitle.label.get(language),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = OnObsidianVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }

                            Icon(
                                Icons.Rounded.ChevronRight,
                                contentDescription = if (language == AppLanguage.AR) "فتح تفاصيل المجال" else "Open domain details",
                                tint = MetallicGrey
                            )
                        }
                    }
                }
            }
        }
    }
}

/**
 * Section 9 — Compact Clickable Verified Title Badge for Posts, Comments, Reels, Stories, Search, Followers, Messenger.
 */
@Composable
fun CompactVerifiedTitleChip(
    title: IdentityTitle,
    domain: IdentityDomainDefinition,
    language: AppLanguage,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val accent = parseDomainAccent(domain.accentHex)
    Surface(
        onClick = onClick,
        modifier = modifier.testTag("verified_title_chip_${title.titleId}"),
        shape = RoundedCornerShape(999.dp),
        color = accent.copy(alpha = 0.16f),
        border = BorderStroke(1.dp, accent.copy(alpha = 0.6f))
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Icon(
                imageVector = domainIconForKey(domain.iconKey),
                contentDescription = domain.name.get(language),
                tint = accent,
                modifier = Modifier.size(13.dp)
            )
            Text(
                text = title.label.get(language),
                style = MaterialTheme.typography.labelSmall,
                color = PureWhite,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (!title.isCurrent || title.periodType == IdentityTitlePeriodType.HISTORICAL) {
                Text(
                    text = if (language == AppLanguage.AR) "تاريخي" else "HIST",
                    style = MaterialTheme.typography.labelSmall,
                    color = RedLineGold,
                    fontWeight = FontWeight.Black,
                    fontSize = 9.sp
                )
            }
        }
    }
}

/**
 * Scannable Verification QR Modal Dialog (Section 1 + User Visual Choice)
 */
@Composable
fun IdentityQrVerificationDialog(
    bundle: UserIdentityBundle,
    language: AppLanguage,
    onDismiss: () -> Unit
) {
    val profile = bundle.profile
    val qrPayload = remember(profile.identityNumber, profile.qrVerificationHash) {
        IdentityNumberGenerator.qrPayload(profile)
    }

    Dialog(onDismissRequest = onDismiss) {
        Card(
            shape = RoundedCornerShape(24.dp),
            colors = CardDefaults.cardColors(containerColor = SurfaceLow),
            border = BorderStroke(1.5.dp, RedLineCrimson)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(20.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = "AL RED LINE IDENTITY QR",
                    style = MaterialTheme.typography.labelLarge,
                    color = RedLineCrimsonBright,
                    fontWeight = FontWeight.Black,
                    letterSpacing = 1.2.sp
                )
                Text(
                    text = profile.displayName,
                    style = MaterialTheme.typography.titleMedium,
                    color = PureWhite,
                    fontWeight = FontWeight.ExtraBold
                )
                Text(
                    text = profile.identityNumber,
                    style = MaterialTheme.typography.labelMedium,
                    fontFamily = FontFamily.Monospace,
                    color = RedLineGold
                )

                Surface(
                    modifier = Modifier.size(210.dp),
                    shape = RoundedCornerShape(18.dp),
                    color = PureWhite,
                    border = BorderStroke(2.dp, RedLineCrimson)
                ) {
                    IdentityQrCanvas(
                        payload = qrPayload,
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(10.dp)
                    )
                }

                Text(
                    text = "${if (language == AppLanguage.AR) "بصمة التحقق" else "Verification Hash"}: ${profile.qrVerificationHash}",
                    style = MaterialTheme.typography.labelSmall,
                    fontFamily = FontFamily.Monospace,
                    color = OnObsidianVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )

                // 5-Layer Compact Verification Summary
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(SurfaceBase)
                        .padding(10.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    VerificationLayerMiniRow(
                        label = if (language == AppLanguage.AR) "توثيق الحساب" else "Account Verification",
                        verified = profile.accountVerified
                    )
                    VerificationLayerMiniRow(
                        label = if (language == AppLanguage.AR) "توثيق هوية الشخص" else "Person Identity",
                        verified = profile.personIdentityVerified
                    )
                    VerificationLayerMiniRow(
                        label = if (language == AppLanguage.AR) "إنجازات موثّقة (${profile.verifiedAchievementsCount})" else "Verified Achievements (${profile.verifiedAchievementsCount})",
                        verified = profile.verifiedAchievementsCount > 0
                    )
                }

                Button(
                    onClick = onDismiss,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag("qr_dialog_close_btn"),
                    colors = ButtonDefaults.buttonColors(containerColor = RedLineCrimson)
                ) {
                    Text(if (language == AppLanguage.AR) "إغلاق" else "Close")
                }
            }
        }
    }
}

@Composable
private fun VerificationLayerMiniRow(label: String, verified: Boolean) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(text = label, style = MaterialTheme.typography.labelSmall, color = OnObsidianVariant)
        Icon(
            imageVector = if (verified) Icons.Rounded.Verified else Icons.Rounded.RadioButtonUnchecked,
            contentDescription = null,
            tint = if (verified) VerifiedEmerald else MetallicGrey,
            modifier = Modifier.size(16.dp)
        )
    }
}

/**
 * Section 4 — Transparent 6-Pillar Overall Identity Status Breakdown Dialog
 */
@Composable
fun OverallIdentityStatusDialog(
    bundle: UserIdentityBundle,
    language: AppLanguage,
    onDismiss: () -> Unit
) {
    val eval = bundle.overallEvaluation
    Dialog(onDismissRequest = onDismiss) {
        Card(
            shape = RoundedCornerShape(22.dp),
            colors = CardDefaults.cardColors(containerColor = SurfaceLow),
            border = BorderStroke(1.2.dp, RedLineCrimson.copy(alpha = 0.7f))
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = if (language == AppLanguage.AR) "تحليل حالة التميز العام" else "OVERALL IDENTITY STATUS",
                    style = MaterialTheme.typography.titleMedium,
                    color = PureWhite,
                    fontWeight = FontWeight.ExtraBold
                )
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = if (eval.isIncomplete) SurfaceBase else RedLineCrimsonContainer,
                    border = BorderStroke(1.dp, if (eval.isIncomplete) OutlineHairline else RedLineCrimsonBright)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = eval.statusLabel.get(language),
                            style = MaterialTheme.typography.titleSmall,
                            color = if (eval.isIncomplete) MetallicGrey else RedLineGold,
                            fontWeight = FontWeight.Black
                        )
                        Text(
                            text = eval.explanation.get(language),
                            style = MaterialTheme.typography.bodySmall,
                            color = PureWhite.copy(alpha = 0.9f)
                        )
                    }
                }

                Text(
                    text = if (language == AppLanguage.AR)
                        "تقييم شفاف متعدد المعايير (وليس مجموعاً رقمياً سطحياً):"
                    else
                        "Transparent 6-pillar multi-factor evaluation (never a simplistic point sum):",
                    style = MaterialTheme.typography.labelSmall,
                    color = OnObsidianVariant
                )

                eval.pillars.forEach { pillar ->
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = pillar.title.get(language),
                                style = MaterialTheme.typography.labelMedium,
                                color = PureWhite,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "${(pillar.strengthFraction * 100).toInt()}%",
                                style = MaterialTheme.typography.labelSmall,
                                color = RedLineGold,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        LinearProgressIndicator(
                            progress = { pillar.strengthFraction.coerceIn(0f, 1f) },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(6.dp)
                                .clip(RoundedCornerShape(3.dp)),
                            color = RedLineCrimsonBright,
                            trackColor = SurfaceHighest
                        )
                        Text(
                            text = pillar.detail.get(language),
                            style = MaterialTheme.typography.labelSmall,
                            color = OnObsidianVariant
                        )
                    }
                }

                Button(
                    onClick = onDismiss,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag("overall_status_dialog_close_btn"),
                    colors = ButtonDefaults.buttonColors(containerColor = RedLineCrimson)
                ) {
                    Text(if (language == AppLanguage.AR) "فهمت" else "Got It")
                }
            }
        }
    }
}

/**
 * Section 5 & 9 & 10 — Official Title Verification Details Modal with "Open Original Ranking" & "Share"
 */
@Composable
fun OfficialTitleDetailsDialog(
    title: IdentityTitle,
    domain: IdentityDomainDefinition,
    language: AppLanguage,
    onOpenOriginalRanking: (String) -> Unit,
    onShareTitle: (IdentityTitle) -> Unit,
    onDismiss: () -> Unit,
    heartCount: Int = 0,
    isHearted: Boolean = false,
    onToggleHeart: (() -> Unit)? = null
) {
    val accent = parseDomainAccent(domain.accentHex)
    Dialog(onDismissRequest = onDismiss) {
        Card(
            shape = RoundedCornerShape(22.dp),
            colors = CardDefaults.cardColors(containerColor = SurfaceLow),
            border = BorderStroke(1.5.dp, accent.copy(alpha = 0.8f))
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(domainIconForKey(domain.iconKey), contentDescription = null, tint = accent)
                    Text(
                        text = domain.name.get(language),
                        style = MaterialTheme.typography.labelLarge,
                        color = accent,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(Modifier.weight(1f))
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = if (title.isCurrent) VerifiedEmerald.copy(alpha = 0.16f) else RedLineGold.copy(alpha = 0.16f)
                    ) {
                        Text(
                            text = title.periodType.label.get(language),
                            style = MaterialTheme.typography.labelSmall,
                            color = if (title.isCurrent) VerifiedEmerald else RedLineGold,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }
                }

                Text(
                    text = title.label.get(language),
                    style = MaterialTheme.typography.titleMedium,
                    color = PureWhite,
                    fontWeight = FontWeight.ExtraBold
                )

                HorizontalDivider(color = OutlineHairline)

                TitleMetaRow(if (language == AppLanguage.AR) "الترتيب الرسمي" else "Official Rank", "#${title.rankPosition}")
                TitleMetaRow(if (language == AppLanguage.AR) "النطاق المكاني" else "Spatial Scope", "${title.spatialScope.label.get(language)} (${title.spatialLabel})")
                TitleMetaRow(if (language == AppLanguage.AR) "الفترة الزمنية" else "Temporal Period", title.temporalLabel)
                TitleMetaRow(if (language == AppLanguage.AR) "تاريخ الحصول" else "Earned Date", title.earnedDateIso)
                TitleMetaRow(if (language == AppLanguage.AR) "الجهة المعتمدة" else "Approving Authority", title.approvingAuthority)
                TitleMetaRow(if (language == AppLanguage.AR) "مرجع التصنيف" else "Original Ranking ID", title.rankingId)

                if (title.evidenceDocs.isNotEmpty()) {
                    Text(
                        text = if (language == AppLanguage.AR) "الوثائق والأدلة الموثّقة:" else "Audited Proof Documents:",
                        style = MaterialTheme.typography.labelSmall,
                        color = OnObsidianVariant
                    )
                    title.evidenceDocs.forEach { doc ->
                        Text(
                            text = "• $doc",
                            style = MaterialTheme.typography.labelSmall,
                            color = VerifiedIdentityBlue,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                if (onToggleHeart != null) {
                    OutlinedButton(
                        onClick = onToggleHeart,
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("official_title_heart_btn"),
                        border = BorderStroke(
                            1.dp,
                            if (isHearted) RedLineCrimson else OutlineHairline
                        ),
                        colors = ButtonDefaults.outlinedButtonColors(
                            containerColor = if (isHearted) RedLineCrimson.copy(alpha = 0.16f) else SurfaceHigh,
                            contentColor = if (isHearted) RedLineCrimson else PureWhite
                        )
                    ) {
                        Icon(
                            imageVector = if (isHearted) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                            contentDescription = if (language == AppLanguage.AR) "إعجاب باللقب" else "Heart title",
                            tint = if (isHearted) RedLineCrimson else OnObsidianVariant,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = if (language == AppLanguage.AR) {
                                "قلوب اللقب الموحّدة • $heartCount"
                            } else {
                                "Unified Title Hearts • $heartCount"
                            },
                            fontWeight = FontWeight.Bold
                        )
                    }
                }

                Button(
                    onClick = {
                        onDismiss()
                        onOpenOriginalRanking(title.rankingId)
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag("title_dialog_open_ranking_btn"),
                    colors = ButtonDefaults.buttonColors(containerColor = RedLineCrimson)
                ) {
                    Icon(Icons.Rounded.Leaderboard, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(if (language == AppLanguage.AR) "الانتقال إلى التصنيف الأصلي" else "Open Original Ranking")
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = {
                            onDismiss()
                            onShareTitle(title)
                        },
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("title_dialog_share_btn"),
                        border = BorderStroke(1.dp, OutlineHairline)
                    ) {
                        Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(if (language == AppLanguage.AR) "مشاركة" else "Share")
                    }
                    TextButton(
                        onClick = onDismiss,
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                    ) {
                        Text(if (language == AppLanguage.AR) "إغلاق" else "Close", color = OnObsidianVariant)
                    }
                }
            }
        }
    }
}

@Composable
private fun TitleMetaRow(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(text = label, style = MaterialTheme.typography.labelSmall, color = OnObsidianVariant)
        Text(
            text = value,
            style = MaterialTheme.typography.labelMedium,
            color = PureWhite,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}
