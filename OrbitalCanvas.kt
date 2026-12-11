package com.example.ui.components

import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.BiText
import com.example.model.SpatialLevel
import com.example.ui.theme.*
import kotlin.math.cos
import kotlin.math.sin

/**
 * Animated Orbital Gold Globe backdrop for the Home Hero section,
 * mirroring the uploaded reference Orbital Gold & Deep Obsidian aesthetic.
 */
@Composable
fun OrbitalGlobeHeroCanvas(
    modifier: Modifier = Modifier
) {
    val infiniteTransition = rememberInfiniteTransition(label = "orbital_globe")
    val orbitAngle by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 36000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "orbit_rotation"
    )
    val pulse by infiniteTransition.animateFloat(
        initialValue = 0.55f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2400, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "beacon_pulse"
    )

    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val center = Offset(w * 0.5f, h * 0.44f)
        val radius = minOf(w, h) * 0.44f

        // Deep obsidian atmospheric glow
        drawRect(
            brush = Brush.radialGradient(
                colors = listOf(
                    OrbitalGold.copy(alpha = 0.20f),
                    OrbitalGoldContainer.copy(alpha = 0.14f),
                    SurfaceLowest
                ),
                center = center,
                radius = radius * 2.2f
            )
        )

        // Subtle starfield telemetry specks
        val stars = listOf(
            0.12f to 0.18f, 0.24f to 0.11f, 0.79f to 0.15f, 0.88f to 0.28f,
            0.08f to 0.62f, 0.91f to 0.56f, 0.34f to 0.22f, 0.68f to 0.20f
        )
        stars.forEachIndexed { idx, (sx, sy) ->
            drawCircle(
                color = ImperialCrownGold.copy(alpha = if (idx % 2 == 0) 0.45f * pulse else 0.28f),
                radius = if (idx % 3 == 0) 2.2f else 1.4f,
                center = Offset(w * sx, h * sy)
            )
        }

        // Globe sphere base
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    Color(0xFF2B2412),
                    Color(0xFF151417),
                    SurfaceLowest
                ),
                center = Offset(center.x - radius * 0.22f, center.y - radius * 0.25f),
                radius = radius * 1.3f
            ),
            radius = radius,
            center = center
        )

        // Longitude ellipses
        val meridianFractions = listOf(0.28f, 0.58f, 0.85f)
        meridianFractions.forEach { frac ->
            drawOval(
                color = OrbitalGold.copy(alpha = 0.24f),
                topLeft = Offset(center.x - radius * frac, center.y - radius),
                size = Size(radius * 2f * frac, radius * 2f),
                style = Stroke(width = 1.1f)
            )
        }

        // Latitude arcs
        listOf(-0.55f, -0.25f, 0.0f, 0.25f, 0.55f).forEach { lat ->
            val y = center.y + radius * lat
            val halfChord = radius * kotlin.math.sqrt((1f - lat * lat).coerceAtLeast(0f))
            drawLine(
                color = if (lat == 0f) RedLineGold.copy(alpha = 0.55f) else OrbitalGold.copy(alpha = 0.22f),
                start = Offset(center.x - halfChord, y),
                end = Offset(center.x + halfChord, y),
                strokeWidth = if (lat == 0f) 1.8f else 1f
            )
        }

        // Outer golden rim of the globe
        drawCircle(
            brush = Brush.sweepGradient(
                colors = listOf(
                    OrbitalGold.copy(alpha = 0.25f),
                    ImperialCrownGold.copy(alpha = 0.85f),
                    OrbitalGold.copy(alpha = 0.4f),
                    RedLineGold.copy(alpha = 0.9f),
                    OrbitalGold.copy(alpha = 0.25f)
                ),
                center = center
            ),
            radius = radius,
            center = center,
            style = Stroke(width = 2.4f)
        )

        // Tilted orbital rings
        rotate(degrees = -18f, pivot = center) {
            drawOval(
                color = RedLineGold.copy(alpha = 0.55f),
                topLeft = Offset(center.x - radius * 1.48f, center.y - radius * 0.44f),
                size = Size(radius * 2.96f, radius * 0.88f),
                style = Stroke(width = 1.6f)
            )
            // Orbiting telemetry beacon
            val rad = Math.toRadians(orbitAngle.toDouble())
            val bx = center.x + (radius * 1.48f * cos(rad)).toFloat()
            val by = center.y + (radius * 0.44f * sin(rad)).toFloat()
            drawCircle(
                color = ImperialCrownGold.copy(alpha = 0.35f * pulse),
                radius = 10f,
                center = Offset(bx, by)
            )
            drawCircle(
                color = ImperialCrownGold,
                radius = 3.8f,
                center = Offset(bx, by)
            )
        }

        rotate(degrees = 14f, pivot = center) {
            drawOval(
                color = OrbitalGold.copy(alpha = 0.30f),
                topLeft = Offset(center.x - radius * 1.32f, center.y - radius * 0.36f),
                size = Size(radius * 2.64f, radius * 0.72f),
                style = Stroke(
                    width = 1.2f,
                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 8f))
                )
            )
        }

        // Bottom obsidian fade for text readability
        drawRect(
            brush = Brush.verticalGradient(
                colors = listOf(
                    Color.Transparent,
                    SurfaceLowest.copy(alpha = 0.55f),
                    SurfaceLowest
                ),
                startY = h * 0.55f,
                endY = h
            )
        )
    }
}

/**
 * Interactive vector World Map Canvas reacting to all 11 spatial levels
 * and supporting tap-to-focus on continents / hemispheres.
 */
@Composable
fun InteractiveWorldMapCanvas(
    activeLevel: SpatialLevel,
    onRegionTapped: (SpatialLevel, BiText) -> Unit,
    modifier: Modifier = Modifier
) {
    val pulseTransition = rememberInfiniteTransition(label = "map_pulse")
    val pulseRadius by pulseTransition.animateFloat(
        initialValue = 10f,
        targetValue = 26f,
        animationSpec = infiniteRepeatable(
            animation = tween(1600, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "pulse_ring"
    )
    val pulseAlpha by pulseTransition.animateFloat(
        initialValue = 0.85f,
        targetValue = 0.05f,
        animationSpec = infiniteRepeatable(
            animation = tween(1600, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "pulse_alpha"
    )

    Canvas(
        modifier = modifier.pointerInput(Unit) {
            detectTapGestures { offset ->
                val nx = offset.x / size.width.toFloat()
                val ny = offset.y / size.height.toFloat()
                when {
                    nx < 0.36f && ny < 0.52f ->
                        onRegionTapped(SpatialLevel.CONTINENT, BiText("أمريكا الشمالية", "North America"))
                    nx < 0.38f && ny >= 0.52f ->
                        onRegionTapped(SpatialLevel.QUAD_SW, BiText("الربع الجنوبي الغربي", "Southwest Quadrant"))
                    nx in 0.36f..0.60f && ny < 0.45f ->
                        onRegionTapped(SpatialLevel.CONTINENT, BiText("أوروبا", "Europe"))
                    nx in 0.38f..0.60f && ny >= 0.45f ->
                        onRegionTapped(SpatialLevel.CONTINENT, BiText("أفريقيا", "Africa"))
                    nx > 0.60f && ny < 0.58f ->
                        onRegionTapped(SpatialLevel.CONTINENT, BiText("آسيا", "Asia"))
                    else ->
                        onRegionTapped(SpatialLevel.QUAD_SE, BiText("الربع الجنوبي الشرقي", "Southeast Quadrant"))
                }
            }
        }
    ) {
        val w = size.width
        val h = size.height

        // Deep obsidian telemetry backdrop
        drawRect(
            brush = Brush.verticalGradient(
                colors = listOf(Color(0xFF0D0D12), Color(0xFF141318), Color(0xFF0B0B0F))
            )
        )

        // Coordinate grid lines (Lat / Lon)
        for (i in 1..7) {
            val x = w * (i / 8f)
            drawLine(
                color = OutlineHairline.copy(alpha = if (i == 4) 0.9f else 0.45f),
                start = Offset(x, 0f),
                end = Offset(x, h),
                strokeWidth = if (i == 4) 1.5f else 0.8f
            )
        }
        for (j in 1..3) {
            val y = h * (j / 4f)
            drawLine(
                color = OutlineHairline.copy(alpha = if (j == 2) 0.9f else 0.45f),
                start = Offset(0f, y),
                end = Offset(w, y),
                strokeWidth = if (j == 2) 1.5f else 0.8f
            )
        }

        // Stylized continent silhouettes
        val continents = listOf(
            // North America
            listOf(0.08f to 0.18f, 0.28f to 0.15f, 0.32f to 0.32f, 0.25f to 0.45f, 0.16f to 0.42f, 0.10f to 0.30f),
            // South America
            listOf(0.24f to 0.50f, 0.33f to 0.56f, 0.30f to 0.82f, 0.23f to 0.86f, 0.20f to 0.64f),
            // Europe
            listOf(0.43f to 0.17f, 0.56f to 0.15f, 0.59f to 0.31f, 0.51f to 0.38f, 0.42f to 0.34f),
            // Africa
            listOf(0.42f to 0.41f, 0.57f to 0.42f, 0.60f to 0.59f, 0.52f to 0.80f, 0.46f to 0.78f, 0.41f to 0.55f),
            // Asia
            listOf(0.58f to 0.15f, 0.86f to 0.18f, 0.90f to 0.42f, 0.78f to 0.54f, 0.64f to 0.48f, 0.58f to 0.34f),
            // Oceania
            listOf(0.76f to 0.64f, 0.89f to 0.65f, 0.90f to 0.80f, 0.77f to 0.79f)
        )

        continents.forEachIndexed { index, points ->
            val path = Path().apply {
                points.forEachIndexed { idx, (px, py) ->
                    if (idx == 0) moveTo(w * px, h * py) else lineTo(w * px, h * py)
                }
                close()
            }
            val isHighlightedContinent = (activeLevel == SpatialLevel.CONTINENT && index == 2) ||
                activeLevel == SpatialLevel.WORLD
            drawPath(
                path = path,
                color = if (isHighlightedContinent) OrbitalGold.copy(alpha = 0.30f) else Color(0xFF25242B)
            )
            drawPath(
                path = path,
                color = if (isHighlightedContinent) RedLineGold else OutlineGoldMuted.copy(alpha = 0.65f),
                style = Stroke(width = if (isHighlightedContinent) 2.2f else 1.2f)
            )
        }

        // Spatial Level Highlight Overlay (All 11 levels visually distinct!)
        val highlightFill = OrbitalGold.copy(alpha = 0.18f)
        val highlightStroke = RedLineGold

        fun drawFocusZone(rect: Rect) {
            drawRect(color = highlightFill, topLeft = rect.topLeft, size = rect.size)
            drawRect(
                color = highlightStroke,
                topLeft = rect.topLeft,
                size = rect.size,
                style = Stroke(width = 2f)
            )
        }

        val targetPin: Offset = when (activeLevel) {
            SpatialLevel.CITY -> Offset(w * 0.47f, h * 0.28f)
            SpatialLevel.STATE -> Offset(w * 0.48f, h * 0.29f)
            SpatialLevel.COUNTRY -> Offset(w * 0.47f, h * 0.30f)
            SpatialLevel.CONTINENT -> Offset(w * 0.50f, h * 0.26f)
            SpatialLevel.QUAD_NE -> {
                drawFocusZone(Rect(w * 0.5f, 0f, w, h * 0.5f))
                Offset(w * 0.72f, h * 0.28f)
            }
            SpatialLevel.QUAD_NW -> {
                drawFocusZone(Rect(0f, 0f, w * 0.5f, h * 0.5f))
                Offset(w * 0.25f, h * 0.28f)
            }
            SpatialLevel.QUAD_SE -> {
                drawFocusZone(Rect(w * 0.5f, h * 0.5f, w, h))
                Offset(w * 0.76f, h * 0.72f)
            }
            SpatialLevel.QUAD_SW -> {
                drawFocusZone(Rect(0f, h * 0.5f, w * 0.5f, h))
                Offset(w * 0.28f, h * 0.68f)
            }
            SpatialLevel.HEMI_EAST -> {
                drawFocusZone(Rect(w * 0.5f, 0f, w, h))
                Offset(w * 0.70f, h * 0.44f)
            }
            SpatialLevel.HEMI_WEST -> {
                drawFocusZone(Rect(0f, 0f, w * 0.5f, h))
                Offset(w * 0.26f, h * 0.44f)
            }
            SpatialLevel.WORLD -> {
                drawOval(
                    color = RedLineGold.copy(alpha = 0.7f),
                    topLeft = Offset(w * 0.04f, h * 0.06f),
                    size = Size(w * 0.92f, h * 0.88f),
                    style = Stroke(width = 2.2f)
                )
                Offset(w * 0.50f, h * 0.48f)
            }
        }

        // Precision target reticle & animated orbital radar ping
        val ringRadius = when (activeLevel) {
            SpatialLevel.CITY -> 14f
            SpatialLevel.STATE -> 24f
            SpatialLevel.COUNTRY -> 36f
            SpatialLevel.CONTINENT -> 54f
            else -> 32f
        }
        drawCircle(
            color = RedLineGold.copy(alpha = 0.16f),
            radius = ringRadius,
            center = targetPin
        )
        drawCircle(
            color = RedLineGold.copy(alpha = 0.75f),
            radius = ringRadius,
            center = targetPin,
            style = Stroke(width = 1.6f)
        )
        drawCircle(
            color = ImperialCrownGold.copy(alpha = pulseAlpha),
            radius = pulseRadius,
            center = targetPin,
            style = Stroke(width = 2f)
        )
        drawCircle(
            color = ImperialCrownGold,
            radius = 5f,
            center = targetPin
        )
    }
}

/**
 * Luxury Obsidian & Orbital Gold entity medallion avatar — crisp and reliable offline.
 */
@Composable
fun EntityAvatarMonogram(
    initials: String,
    size: Dp = 48.dp,
    borderColor: Color = OrbitalGold,
    borderWidth: Dp = 2.dp,
    isVerified: Boolean = false,
    accentGlow: Boolean = false,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier.size(size),
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .clip(CircleShape)
                .background(
                    brush = Brush.linearGradient(
                        colors = if (accentGlow) {
                            listOf(Color(0xFF47370A), Color(0xFF1A160B), Color(0xFF0E0D11))
                        } else {
                            listOf(Color(0xFF282730), Color(0xFF17171D), Color(0xFF0D0D12))
                        }
                    )
                )
                .border(borderWidth, borderColor, CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = initials.take(2).uppercase(),
                style = MaterialTheme.typography.titleMedium.copy(
                    fontFamily = TitilliumFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = (size.value * 0.34f).sp
                ),
                color = if (accentGlow) ImperialCrownGold else OnObsidian
            )
        }
        if (isVerified) {
            Icon(
                imageVector = Icons.Rounded.Verified,
                contentDescription = null,
                tint = VerifiedEmerald,
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .size(16.dp)
                    .clip(CircleShape)
                    .background(SurfaceLowest)
            )
        }
    }
}

/**
 * Animated Telemetry Chart for the Admin Control Dashboard.
 */
@Composable
fun AdminTelemetryChart(
    values: List<Float>,
    modifier: Modifier = Modifier
) {
    val progress = rememberInfiniteTransition(label = "chart_glow")
    val glowAlpha by progress.animateFloat(
        initialValue = 0.55f,
        targetValue = 0.95f,
        animationSpec = infiniteRepeatable(
            animation = tween(2200, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "glow_alpha"
    )

    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val pad = 12f
        val usableW = w - pad * 2
        val usableH = h - pad * 2

        // Horizontal reference lines
        for (i in 0..3) {
            val y = pad + usableH * (i / 3f)
            drawLine(
                color = OutlineHairline,
                start = Offset(pad, y),
                end = Offset(w - pad, y),
                strokeWidth = 1f
            )
        }

        if (values.size < 2) return@Canvas
        val maxVal = (values.maxOrNull() ?: 1f).coerceAtLeast(1f)
        val stepX = usableW / (values.size - 1)

        val linePath = Path()
        val fillPath = Path()

        values.forEachIndexed { idx, v ->
            val x = pad + idx * stepX
            val y = pad + usableH * (1f - (v / maxVal).coerceIn(0f, 1f))
            if (idx == 0) {
                linePath.moveTo(x, y)
                fillPath.moveTo(x, h - pad)
                fillPath.lineTo(x, y)
            } else {
                linePath.lineTo(x, y)
                fillPath.lineTo(x, y)
            }
        }
        fillPath.lineTo(w - pad, h - pad)
        fillPath.close()

        drawPath(
            path = fillPath,
            brush = Brush.verticalGradient(
                colors = listOf(
                    OrbitalGold.copy(alpha = 0.32f),
                    OrbitalGold.copy(alpha = 0.02f)
                )
            )
        )
        drawPath(
            path = linePath,
            color = RedLineGold,
            style = Stroke(width = 3f)
        )

        values.forEachIndexed { idx, v ->
            val x = pad + idx * stepX
            val y = pad + usableH * (1f - (v / maxVal).coerceIn(0f, 1f))
            drawCircle(
                color = ImperialCrownGold.copy(alpha = glowAlpha),
                radius = 4.5f,
                center = Offset(x, y)
            )
        }
    }
}
