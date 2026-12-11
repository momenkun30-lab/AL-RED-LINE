package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.MenuBook
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.engine.*
import com.example.model.AppLanguage
import com.example.model.BiText
import com.example.ui.theme.*
import java.util.Locale

@Composable
fun AdminReleaseQaPanel(
    report: ReleaseQaReport?,
    isRunning: Boolean,
    language: AppLanguage,
    onRunFullAudit: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // 1. Executive Launch Readiness Hero Card
        Surface(
            color = SurfaceBase,
            shape = RoundedCornerShape(16.dp),
            border = BorderStroke(
                1.5.dp,
                when {
                    report == null -> OrbitalGold
                    report.allPassed -> VerifiedEmerald
                    else -> AlertCrimson
                }
            ),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(
                            imageVector = when {
                                report == null -> Icons.Rounded.VerifiedUser
                                report.allPassed -> Icons.Rounded.TaskAlt
                                else -> Icons.Rounded.GppMaybe
                            },
                            contentDescription = null,
                            tint = when {
                                report == null -> OrbitalGold
                                report.allPassed -> VerifiedEmerald
                                else -> AlertCrimson
                            },
                            modifier = Modifier.size(28.dp)
                        )
                        Column {
                            Text(
                                text = BiText(
                                    "بوابة الجودة والاختبار الشامل قبل الإطلاق",
                                    "Phase 10 Release QA & Launch Gate"
                                ).get(language),
                                style = MaterialTheme.typography.titleMedium,
                                color = OnObsidian
                            )
                            Text(
                                text = report?.executedAtLabel ?: BiText(
                                    "اختبارات حية للتصنيف والملفات والأمان والأداء والتحمل",
                                    "Live classification, profile, security & load verification"
                                ).get(language),
                                style = MonoSmStyle,
                                color = MetallicGrey
                            )
                        }
                    }

                    val badgeBg = when {
                        report == null -> OrbitalGoldContainer
                        report.allPassed -> VerifiedEmerald.copy(alpha = 0.16f)
                        else -> AlertCrimson.copy(alpha = 0.16f)
                    }
                    val badgeFg = when {
                        report == null -> ImperialCrownGold
                        report.allPassed -> VerifiedEmerald
                        else -> AlertCrimson
                    }
                    Surface(
                        color = badgeBg,
                        shape = RoundedCornerShape(999.dp),
                        border = BorderStroke(1.dp, badgeFg)
                    ) {
                        Text(
                            text = when {
                                report == null -> BiText("جاهز للفحص", "READY").get(language)
                                report.allPassed -> BiText("جاهز للإطلاق", "LAUNCH READY").get(language)
                                else -> BiText("يتطلب معالجة", "ACTION NEEDED").get(language)
                            },
                            style = MonoSmStyle,
                            color = badgeFg,
                            modifier = Modifier
                                .padding(horizontal = 10.dp, vertical = 4.dp)
                                .testTag("qa_launch_status_badge")
                        )
                    }
                }

                // Live Viewport Adaptive Telemetry Strip
                BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                    val viewportWidthDp = maxWidth
                    val isWideViewport = viewportWidthDp >= 600.dp
                    Surface(
                        color = SurfaceHigh,
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, OutlineHairline),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = if (isWideViewport) Icons.Rounded.LaptopMac else Icons.Rounded.Smartphone,
                                    contentDescription = null,
                                    tint = RedLineGold,
                                    modifier = Modifier.size(18.dp)
                                )
                                Text(
                                    text = if (isWideViewport) {
                                        BiText("وضع الشاشة الحالي: كمبيوتر / تابلت (NavigationRail)", "Active Viewport: Tablet / Desktop (NavigationRail)").get(language)
                                    } else {
                                        BiText("وضع الشاشة الحالي: هاتف محمول (BottomBar)", "Active Viewport: Mobile Phone (BottomBar)").get(language)
                                    },
                                    style = MaterialTheme.typography.labelMedium,
                                    color = OnObsidian
                                )
                            }
                            Text(
                                text = "${viewportWidthDp.value.toInt()}dp",
                                style = MonoSmStyle,
                                color = ImperialCrownGold
                            )
                        }
                    }
                }

                if (report != null) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        QaMetricPill(
                            label = BiText("الاختبارات الناجحة", "Passed Checks").get(language),
                            value = "${report.passedCount}/${report.totalCount}",
                            accent = if (report.allPassed) VerifiedEmerald else AlertCrimson,
                            modifier = Modifier.weight(1f)
                        )
                        QaMetricPill(
                            label = BiText("اختبار التحمّل", "Stress Scale").get(language),
                            value = "${report.stressEntityCount} E",
                            accent = ImperialCrownGold,
                            modifier = Modifier.weight(1f)
                        )
                        QaMetricPill(
                            label = BiText("الزمن الكلي", "Total Time").get(language),
                            value = String.format(Locale.US, "%.0f ms", report.totalDurationMs),
                            accent = RedLineGold,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                Button(
                    onClick = onRunFullAudit,
                    enabled = !isRunning,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = OrbitalGold,
                        contentColor = OnOrbitalGold
                    ),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag("run_full_qa_button")
                ) {
                    if (isRunning) {
                        CircularProgressIndicator(
                            color = OnOrbitalGold,
                            strokeWidth = 2.dp,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(
                            text = BiText("جاري تنفيذ 23 اختباراً فعلياً...", "Running 23 live QA checks...").get(language),
                            style = MaterialTheme.typography.labelLarge
                        )
                    } else {
                        Icon(Icons.Rounded.PlayArrow, contentDescription = null)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = if (report == null) {
                                BiText("تشغيل الفحص الشامل الآن (23 اختباراً)", "Run Full QA Audit Now (23 Checks)").get(language)
                            } else {
                                BiText("إعادة تشغيل الفحص الشامل", "Re-Run Full QA Audit").get(language)
                            },
                            style = MaterialTheme.typography.labelLarge
                        )
                    }
                }
            }
        }

        // 2. Live Results Grouped by All 4 QA Suites
        if (report != null) {
            QaSuiteCategory.entries.forEach { category ->
                val suiteChecks = report.checksByCategory(category)
                val suitePassed = suiteChecks.count { it.passed }
                val allOk = suitePassed == suiteChecks.size
                Surface(
                    color = SurfaceBase,
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(
                        1.dp,
                        if (allOk) VerifiedEmerald.copy(alpha = 0.45f) else AlertCrimson.copy(alpha = 0.7f)
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("qa_suite_${category.name.lowercase()}")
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
                            Text(
                                text = category.label.get(language),
                                style = MaterialTheme.typography.titleSmall,
                                color = OnObsidian
                            )
                            Surface(
                                color = if (allOk) VerifiedEmerald.copy(alpha = 0.16f) else AlertCrimson.copy(alpha = 0.16f),
                                shape = RoundedCornerShape(999.dp)
                            ) {
                                Text(
                                    text = "$suitePassed/${suiteChecks.size}",
                                    style = MonoSmStyle,
                                    color = if (allOk) VerifiedEmerald else AlertCrimson,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp)
                                )
                            }
                        }

                        suiteChecks.forEach { check ->
                            Surface(
                                color = SurfaceHigh,
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(10.dp),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    verticalAlignment = Alignment.Top
                                ) {
                                    Icon(
                                        imageVector = if (check.passed) Icons.Rounded.CheckCircle else Icons.Rounded.Error,
                                        contentDescription = null,
                                        tint = if (check.passed) VerifiedEmerald else AlertCrimson,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Column(
                                        modifier = Modifier.weight(1f),
                                        verticalArrangement = Arrangement.spacedBy(3.dp)
                                    ) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text(
                                                text = check.title.get(language),
                                                style = MaterialTheme.typography.labelLarge,
                                                color = OnObsidian,
                                                modifier = Modifier.weight(1f)
                                            )
                                            Text(
                                                text = String.format(Locale.US, "%.1f ms", check.durationMs),
                                                style = MonoSmStyle,
                                                color = MetallicGrey
                                            )
                                        }
                                        Text(
                                            text = check.detail.get(language),
                                            style = MaterialTheme.typography.bodySmall,
                                            color = OnObsidianVariant
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // 3. 8-Point Release Delivery Checklist
            Surface(
                color = SurfaceBase,
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.dp, OrbitalGold.copy(alpha = 0.5f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("qa_delivery_checklist_card")
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    SectionHeaderAccent(
                        title = BiText("شروط التسليم الثمانية للإطلاق", "8-Point Launch Delivery Gate").get(language),
                        trailingText = "${report.deliveryCriteria.count { it.passed }}/8",
                        accentColor = ImperialCrownGold
                    )
                    report.deliveryCriteria.forEach { item ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.Top
                        ) {
                            Icon(
                                imageVector = if (item.passed) Icons.Rounded.Verified else Icons.Rounded.Cancel,
                                contentDescription = null,
                                tint = if (item.passed) VerifiedEmerald else AlertCrimson,
                                modifier = Modifier.size(18.dp)
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "${item.number}. ${item.title.get(language)}",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = OnObsidian
                                )
                                Text(
                                    text = item.evidence.get(language),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = OnObsidianVariant
                                )
                            }
                        }
                    }
                }
            }
        }

        // 4. Launch & Deployment Documentation Quick Reference Card
        Surface(
            color = SurfaceBase,
            shape = RoundedCornerShape(14.dp),
            border = BorderStroke(1.dp, OutlineHairline),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(Icons.AutoMirrored.Rounded.MenuBook, contentDescription = null, tint = RedLineGold, modifier = Modifier.size(20.dp))
                    Text(
                        text = BiText("دليل التشغيل والاختبار والنشر", "Run, Test & Deployment Guide").get(language),
                        style = MaterialTheme.typography.titleSmall,
                        color = OnObsidian
                    )
                }
                Text(
                    text = BiText(
                        "• اختبارات الوحدة والواجهات المتجاوبة: gradle :app:testDebugUnitTest\n• اختبارات قواعد أمان Firestore: node --test firestore.test.js\n• بناء حزمة الإصدار (APK / AAB): gradle :app:assembleRelease / bundleRelease\n• الدليل الكامل موثّق في: docs/RELEASE_AND_DEPLOYMENT_GUIDE.md",
                        "• Unit & Adaptive UI Tests: gradle :app:testDebugUnitTest\n• Firestore Security Rules Suite: node --test firestore.test.js\n• Release Package (APK / AAB): gradle :app:assembleRelease / bundleRelease\n• Full Guide Published At: docs/RELEASE_AND_DEPLOYMENT_GUIDE.md"
                    ).get(language),
                    style = MaterialTheme.typography.bodySmall,
                    color = OnObsidianVariant
                )
            }
        }
    }
}

@Composable
private fun QaMetricPill(
    label: String,
    value: String,
    accent: androidx.compose.ui.graphics.Color,
    modifier: Modifier = Modifier
) {
    Surface(
        color = SurfaceHigh,
        shape = RoundedCornerShape(10.dp),
        border = BorderStroke(1.dp, accent.copy(alpha = 0.45f)),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = value,
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                color = accent
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MetallicGrey,
                maxLines = 1
            )
        }
    }
}
