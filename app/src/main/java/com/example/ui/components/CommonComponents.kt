package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.LineBreak
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextIndent
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.domain.AlertSeverity
import com.example.domain.AppLanguage
import com.example.domain.ObservationStatus
import com.example.ui.theme.BarlowCondensed
import com.example.ui.theme.LocalRailyPaper
import com.example.ui.theme.NewsreaderSerif
import com.example.ui.theme.PublicSans
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * Builds a closed unusual wave-modulated geometric circle path using multi-harmonic polar waves:
 * r(theta) = baseRadius + amp1 * sin(lobes * theta + phase) + amp2 * cos((lobes - 2) * theta - phase * 0.7)
 */
private fun buildWaveCirclePath(
    center: Offset,
    baseRadius: Float,
    waveAmplitude: Float,
    lobes: Int,
    phaseRad: Float,
    steps: Int = 96
): Path {
    val path = Path()
    val twoPi = (2.0 * PI).toFloat()
    val secondaryLobes = (lobes - 2).coerceAtLeast(3)
    for (i in 0..steps) {
        val theta = (i.toFloat() / steps.toFloat()) * twoPi
        val modulation =
            waveAmplitude * sin(lobes * theta + phaseRad) +
                (waveAmplitude * 0.42f) * cos(secondaryLobes * theta - phaseRad * 0.65f)
        val r = (baseRadius + modulation).coerceAtLeast(4f)
        val x = center.x + r * cos(theta)
        val y = center.y + r * sin(theta)
        if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
    }
    path.close()
    return path
}

/**
 * Tactile archival broadsheet canvas layered with a dramatic risograph-inspired collision
 * of TWO opposing geometric wave-circle color fields (Vermilion Crimson vs Deep Editorial Cobalt/Teal).
 * Uses drawWithCache so all complex polar wave paths and brushes are precomputed once per layout size.
 */
@Composable
fun NewsprintBackdrop(
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit
) {
    val p = LocalRailyPaper.current
    val isDark = p.isDark
    val paperTop = if (isDark) Color(0xFF11100E) else Color(0xFFFCF8EE)
    val paperMid = p.paper
    val paperBottom = if (isDark) Color(0xFF181512) else Color(0xFFF1E8D5)

    // Two colliding chromatic wave fields (risograph editorial ink contrast)
    val waveColorA = if (isDark) Color(0xFFE05752) else Color(0xFFC82E29) // Vermilion Crimson
    val waveColorB = if (isDark) Color(0xFF4CA8B8) else Color(0xFF1F4E8C) // Deep Editorial Cobalt / Teal
    val clashColor = if (isDark) Color(0xFF9C5FA3) else Color(0xFF6B3A75) // Chromatic collision plum
    val grainInk = if (isDark) Color(0xFFF3EEE3).copy(alpha = 0.028f) else Color(0xFF3E3529).copy(alpha = 0.032f)

    Box(
        modifier = modifier
            .fillMaxSize()
            .drawWithCache {
                val w = size.width
                val h = size.height
                val minDim = minOf(w, h).coerceAtLeast(1f)

                val basePaperBrush = Brush.verticalGradient(
                    colorStops = arrayOf(
                        0.0f to paperTop,
                        0.48f to paperMid,
                        1.0f to paperBottom
                    )
                )

                // Epicenter A (Upper-Right): Vermilion Crimson wave-circle cluster
                val centerA = Offset(w * 0.90f, h * 0.16f)
                // Epicenter B (Lower-Left): Deep Cobalt/Teal wave-circle cluster colliding diagonally
                val centerB = Offset(w * 0.08f, h * 0.68f)
                // Secondary Interference Node (Center-Right lower)
                val clashCenter = Offset(w * 0.48f, h * 0.43f)

                val glowA = Brush.radialGradient(
                    colors = listOf(
                        waveColorA.copy(alpha = if (isDark) 0.24f else 0.17f),
                        waveColorA.copy(alpha = if (isDark) 0.09f else 0.06f),
                        Color.Transparent
                    ),
                    center = centerA,
                    radius = minDim * 0.95f
                )
                val glowB = Brush.radialGradient(
                    colors = listOf(
                        waveColorB.copy(alpha = if (isDark) 0.25f else 0.18f),
                        waveColorB.copy(alpha = if (isDark) 0.09f else 0.06f),
                        Color.Transparent
                    ),
                    center = centerB,
                    radius = minDim * 1.02f
                )
                val clashGlow = Brush.radialGradient(
                    colors = listOf(
                        clashColor.copy(alpha = if (isDark) 0.16f else 0.10f),
                        Color.Transparent
                    ),
                    center = clashCenter,
                    radius = minDim * 0.58f
                )

                // Precompute unusual multi-harmonic wave-circle paths for Field A (Crimson)
                val fieldARings = listOf(
                    buildWaveCirclePath(centerA, minDim * 0.28f, minDim * 0.032f, lobes = 5, phaseRad = 0.2f),
                    buildWaveCirclePath(centerA, minDim * 0.46f, minDim * 0.044f, lobes = 7, phaseRad = 0.85f),
                    buildWaveCirclePath(centerA, minDim * 0.66f, minDim * 0.052f, lobes = 6, phaseRad = 1.6f),
                    buildWaveCirclePath(centerA, minDim * 0.88f, minDim * 0.060f, lobes = 8, phaseRad = 2.3f),
                    buildWaveCirclePath(centerA, minDim * 1.10f, minDim * 0.055f, lobes = 5, phaseRad = 3.1f)
                )

                // Precompute unusual multi-harmonic wave-circle paths for Field B (Cobalt/Teal)
                val fieldBRings = listOf(
                    buildWaveCirclePath(centerB, minDim * 0.30f, minDim * 0.034f, lobes = 6, phaseRad = 0.5f),
                    buildWaveCirclePath(centerB, minDim * 0.50f, minDim * 0.048f, lobes = 5, phaseRad = 1.3f),
                    buildWaveCirclePath(centerB, minDim * 0.72f, minDim * 0.056f, lobes = 7, phaseRad = 2.0f),
                    buildWaveCirclePath(centerB, minDim * 0.94f, minDim * 0.062f, lobes = 6, phaseRad = 2.9f),
                    buildWaveCirclePath(centerB, minDim * 1.16f, minDim * 0.058f, lobes = 8, phaseRad = 3.7f)
                )

                // Sculpted solid-wash organic wave shapes at the two collision cores
                val fillCoreA = buildWaveCirclePath(centerA, minDim * 0.52f, minDim * 0.055f, lobes = 5, phaseRad = 0.55f)
                val fillCoreB = buildWaveCirclePath(centerB, minDim * 0.56f, minDim * 0.060f, lobes = 6, phaseRad = 1.15f)
                val clashRipple = buildWaveCirclePath(clashCenter, minDim * 0.34f, minDim * 0.042f, lobes = 7, phaseRad = 0.4f)

                val strokeThin = Stroke(width = 1.1.dp.toPx())
                val strokeBold = Stroke(width = 1.8.dp.toPx())
                val strokeFine = Stroke(width = 0.75.dp.toPx())
                val blend = if (isDark) BlendMode.Screen else BlendMode.Multiply

                onDrawBehind {
                    if (w <= 0f || h <= 0f) return@onDrawBehind

                    // 1. Warm archival paper base
                    drawRect(brush = basePaperBrush)

                    // 2. Soft atmospheric chromatic radial collision fields
                    drawRect(brush = glowA)
                    drawRect(brush = glowB)
                    drawRect(brush = clashGlow)

                    // 3. Two colliding sculpted wave-circle color washes (overlapping in the center!)
                    drawPath(
                        path = fillCoreA,
                        color = waveColorA.copy(alpha = if (isDark) 0.14f else 0.11f),
                        blendMode = blend
                    )
                    drawPath(
                        path = fillCoreB,
                        color = waveColorB.copy(alpha = if (isDark) 0.15f else 0.11f),
                        blendMode = blend
                    )
                    drawPath(
                        path = clashRipple,
                        color = clashColor.copy(alpha = if (isDark) 0.10f else 0.07f),
                        blendMode = blend
                    )

                    // 4. Concentric deformed wave-circle linework — Field A (Crimson) colliding with Field B (Cobalt)
                    fieldARings.forEachIndexed { idx, path ->
                        val alpha = if (isDark) (0.28f - idx * 0.035f) else (0.24f - idx * 0.03f)
                        drawPath(
                            path = path,
                            color = waveColorA.copy(alpha = alpha.coerceAtLeast(0.08f)),
                            style = if (idx == 1) strokeBold else strokeThin
                        )
                    }
                    fieldBRings.forEachIndexed { idx, path ->
                        val alpha = if (isDark) (0.30f - idx * 0.035f) else (0.24f - idx * 0.03f)
                        drawPath(
                            path = path,
                            color = waveColorB.copy(alpha = alpha.coerceAtLeast(0.08f)),
                            style = if (idx == 1) strokeBold else strokeThin
                        )
                    }
                    // Chromatic collision contour ring where both waves meet
                    drawPath(
                        path = clashRipple,
                        color = clashColor.copy(alpha = if (isDark) 0.24f else 0.19f),
                        style = strokeFine
                    )

                    // 5. Subtle tactile archival paper grain over the geometry
                    val stepY = 52.dp.toPx()
                    val stepX = 46.dp.toPx()
                    var row = 0
                    var y = 14f
                    while (y < h) {
                        var col = 0
                        var x = ((row * 19) % 31).toFloat()
                        while (x < w) {
                            val hash = (row * 73 + col * 137) and 0xFF
                            if ((hash and 3) == 0) {
                                drawCircle(
                                    color = grainInk,
                                    radius = if ((hash and 4) == 0) 1.0f else 1.4f,
                                    center = Offset(x + (hash % 11), y + ((hash shr 3) % 9))
                                )
                            }
                            x += stepX
                            col++
                        }
                        y += stepY
                        row++
                    }
                }
            },
        content = content
    )
}

/**
 * Full-bleed translucent archival paper band — lets the colliding wave-circle geometry breathe through
 * while keeping dense editorial text razor-sharp and readable.
 */
@Composable
fun EditorialFolioBand(
    modifier: Modifier = Modifier,
    topStrongRule: Boolean = true,
    bottomRule: Boolean = true,
    horizontalPadding: Dp = 20.dp,
    verticalPadding: Dp = 18.dp,
    content: @Composable ColumnScope.() -> Unit
) {
    val p = LocalRailyPaper.current
    val tint = if (p.isDark) p.paperElevated.copy(alpha = 0.72f) else p.paperElevated.copy(alpha = 0.62f)
    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(tint)
    ) {
        if (topStrongRule) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(1.5.dp)
                    .background(p.ruleStrong.copy(alpha = 0.55f))
            )
        }
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = horizontalPadding, vertical = verticalPadding),
            content = content
        )
        if (bottomRule) {
            HairlineDivider(color = p.ruleStrong.copy(alpha = 0.35f))
        }
    }
}

/**
 * Edge-to-edge deep espresso / obsidian ink feature spread — dramatic print magazine section break.
 */
@Composable
fun FullBleedInkBand(
    modifier: Modifier = Modifier,
    accentBarColor: Color? = null,
    onClick: (() -> Unit)? = null,
    horizontalPadding: Dp = 20.dp,
    verticalPadding: Dp = 22.dp,
    content: @Composable ColumnScope.() -> Unit
) {
    val p = LocalRailyPaper.current
    val topBar = accentBarColor ?: p.mastheadRed
    val stripeTint = Color.White.copy(alpha = 0.025f)
    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        p.invertedBg,
                        p.invertedSurface
                    )
                )
            )
            .drawBehind {
                val step = 18.dp.toPx()
                var y = 0f
                while (y < size.height) {
                    drawLine(
                        color = stripeTint,
                        start = Offset(0f, y),
                        end = Offset(size.width, y),
                        strokeWidth = 0.6f
                    )
                    y += step
                }
            }
            .let { if (onClick != null) it.clickable(onClick = onClick) else it }
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(3.dp)
                .background(topBar)
        )
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = horizontalPadding, vertical = verticalPadding),
            content = content
        )
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(1.dp)
                .background(p.invertedRule)
        )
    }
}

/**
 * Classic broadsheet paragraph with oversized serif opening drop-cap character.
 */
@Composable
fun EditorialDropCapText(
    text: String,
    modifier: Modifier = Modifier,
    accentDropCap: Color? = null
) {
    val p = LocalRailyPaper.current
    val trimmed = text.trim()
    if (trimmed.length < 2) {
        Text(text = trimmed, style = MaterialTheme.typography.bodyMedium, color = p.inkSecondary, modifier = modifier)
        return
    }
    val annotated = buildAnnotatedString {
        withStyle(
            SpanStyle(
                fontFamily = NewsreaderSerif,
                fontWeight = FontWeight.Bold,
                fontSize = 27.sp,
                color = accentDropCap ?: p.mastheadRed
            )
        ) {
            append(trimmed.first())
        }
        append(trimmed.drop(1))
    }
    Text(
        text = annotated,
        style = MaterialTheme.typography.bodyMedium.copy(
            lineHeight = 22.sp,
            fontSize = 14.5.sp,
            textAlign = TextAlign.Justify,
            textIndent = TextIndent(firstLine = 22.sp),
            lineBreak = LineBreak.Paragraph
        ),
        color = p.inkSecondary,
        modifier = modifier
    )
}

/**
 * Giant condensed numeral used for magazine numbered dispatch indexes ("01", "02", "03").
 */
@Composable
fun EditorialIndexNumber(
    index: Int,
    color: Color? = null,
    modifier: Modifier = Modifier
) {
    val p = LocalRailyPaper.current
    Text(
        text = index.toString().padStart(2, '0'),
        style = MaterialTheme.typography.displayMedium.copy(
            fontFamily = BarlowCondensed,
            fontWeight = FontWeight.Bold,
            fontSize = 30.sp,
            lineHeight = 30.sp,
            fontFeatureSettings = "tnum"
        ),
        color = color ?: p.mastheadRed.copy(alpha = 0.85f),
        modifier = modifier
    )
}

/**
 * Classic 1px-feel horizontal hairline rule.
 */
@Composable
fun HairlineDivider(
    modifier: Modifier = Modifier,
    color: Color? = null,
    thickness: Dp = 0.85.dp
) {
    val p = LocalRailyPaper.current
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(thickness)
            .background(color ?: p.rule)
    )
}

/**
 * Iconic newspaper double hairline rule (used around mastheads and major section dividers).
 */
@Composable
fun DoubleHairlineRule(
    modifier: Modifier = Modifier,
    strongTop: Boolean = true
) {
    val p = LocalRailyPaper.current
    Column(modifier = modifier.fillMaxWidth()) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(if (strongTop) 1.5.dp else 0.85.dp)
                .background(if (strongTop) p.ruleStrong else p.rule)
        )
        Spacer(modifier = Modifier.height(2.5.dp))
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(0.75.dp)
                .background(p.rule)
        )
    }
}

/**
 * Vertical hairline rule for 2-column broadsheet splits.
 */
@Composable
fun VerticalHairlineDivider(
    modifier: Modifier = Modifier,
    color: Color? = null
) {
    val p = LocalRailyPaper.current
    Box(
        modifier = modifier
            .fillMaxHeight()
            .width(0.85.dp)
            .background(color ?: p.rule)
    )
}

/**
 * Signature reference category kicker: crisp 5.5dp colored square + uppercase bold sans label.
 * Replaces heavy pill boxes with scannable broadsheet hierarchy.
 */
@Composable
fun CategoryKicker(
    label: String,
    squareColor: Color,
    modifier: Modifier = Modifier,
    trailingText: String? = null,
    isLiveDot: Boolean = false
) {
    val p = LocalRailyPaper.current
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        Box(
            modifier = Modifier
                .size(5.5.dp)
                .clip(RoundedCornerShape(1.dp))
                .background(squareColor)
        )
        Text(
            text = label.uppercase(),
            style = MaterialTheme.typography.labelMedium.copy(
                fontFamily = PublicSans,
                fontWeight = FontWeight.Bold,
                fontSize = 10.sp,
                letterSpacing = 0.85.sp
            ),
            color = squareColor,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        if (isLiveDot) {
            Box(
                modifier = Modifier
                    .size(5.dp)
                    .clip(CircleShape)
                    .background(p.accentLive)
            )
        }
        if (!trailingText.isNullOrBlank()) {
            Text(
                text = "· $trailingText",
                style = MaterialTheme.typography.labelSmall,
                color = p.inkMuted,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

/**
 * Twin-axis inline kicker (■ IDN or ■ WORLD).
 */
@Composable
fun AxisKicker(
    isIndonesia: Boolean,
    modifier: Modifier = Modifier
) {
    val p = LocalRailyPaper.current
    CategoryKicker(
        label = if (isIndonesia) "IDN" else "WORLD",
        squareColor = if (isIndonesia) p.accentIdn else p.accentWorld,
        modifier = modifier
    )
}

/**
 * Understated inline live/snapshot indicator — crisp editorial stamp without bulky pill borders.
 */
@Composable
fun DataOriginInline(
    isLive: Boolean,
    sourceLabel: String? = null,
    modifier: Modifier = Modifier
) {
    val p = LocalRailyPaper.current
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        if (isLive) {
            Box(
                modifier = Modifier
                    .size(5.5.dp)
                    .clip(CircleShape)
                    .background(p.accentLive)
            )
            Text(
                text = (sourceLabel ?: "LIVE").uppercase(),
                style = MaterialTheme.typography.labelSmall.copy(
                    fontWeight = FontWeight.Medium,
                    letterSpacing = 0.5.sp
                ),
                color = p.accentLive,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        } else {
            Text(
                text = (sourceLabel ?: "SNAPSHOT").uppercase(),
                style = MaterialTheme.typography.labelSmall.copy(
                    letterSpacing = 0.5.sp
                ),
                color = p.inkMuted,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

/**
 * Crisp rectangular editorial stamp (sharp 2dp corner, restrained tint) for chart statuses & feed tags.
 */
@Composable
fun EditorialStamp(
    text: String,
    accentColor: Color,
    backgroundColor: Color = accentColor.copy(alpha = 0.08f),
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(2.dp))
            .background(backgroundColor)
            .border(0.75.dp, accentColor.copy(alpha = 0.30f), RoundedCornerShape(2.dp))
            .padding(horizontal = 6.dp, vertical = 2.dp)
    ) {
        Text(
            text = text.uppercase(),
            style = MaterialTheme.typography.labelSmall.copy(
                fontWeight = FontWeight.Medium,
                letterSpacing = 0.6.sp
            ),
            color = accentColor,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
fun StatusStamp(
    status: ObservationStatus,
    modifier: Modifier = Modifier
) {
    val p = LocalRailyPaper.current
    val (label, color, bg) = when (status) {
        ObservationStatus.OFFICIAL -> Triple("OFFICIAL", p.accentLive, p.accentLiveBg)
        ObservationStatus.VERIFIED_SNAPSHOT -> Triple("CHECKED", p.accentNavy, p.accentNavyBg)
        ObservationStatus.PRELIMINARY -> Triple("PRELIM", p.accentOchre, p.accentOchreBg)
        ObservationStatus.REVISED -> Triple("REVISED", p.accentNavy, p.accentNavyBg)
        ObservationStatus.ESTIMATE -> Triple("ESTIMATE", p.inkSecondary, p.paperElevated)
        ObservationStatus.NOWCAST -> Triple("NOWCAST", p.accentWorld, p.worldBg)
        ObservationStatus.FORECAST -> Triple("FORECAST", p.accentOchre, p.accentOchreBg)
        ObservationStatus.AWAITING_FEED -> Triple("SNAPSHOT", p.inkMuted, p.paperElevated)
    }
    EditorialStamp(
        text = label,
        accentColor = color,
        backgroundColor = bg,
        modifier = modifier
    )
}

@Composable
fun SeverityDot(
    severity: AlertSeverity,
    modifier: Modifier = Modifier
) {
    val p = LocalRailyPaper.current
    val color = when (severity) {
        AlertSeverity.CRITICAL -> p.mastheadRed
        AlertSeverity.HIGH -> p.accentOchre
        AlertSeverity.MODERATE -> p.accentNavy
        AlertSeverity.LOW -> p.accentLive
    }
    Box(
        modifier = modifier
            .size(6.dp)
            .clip(RoundedCornerShape(1.dp))
            .background(color)
    )
}

/**
 * Clean broadsheet section heading with top hairline rule and category square kicker.
 */
@Composable
fun BroadsheetSectionHeader(
    kicker: String,
    title: String,
    modifier: Modifier = Modifier,
    kickerColor: Color? = null,
    showTopRule: Boolean = true,
    trailing: @Composable (() -> Unit)? = null
) {
    val p = LocalRailyPaper.current
    val resolvedColor = kickerColor ?: p.mastheadRed
    Column(modifier = modifier.fillMaxWidth()) {
        if (showTopRule) {
            DoubleHairlineRule(strongTop = true)
            Spacer(Modifier.height(10.dp))
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.Bottom
        ) {
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                CategoryKicker(label = kicker, squareColor = resolvedColor)
                Text(
                    text = title,
                    style = MaterialTheme.typography.headlineLarge,
                    color = p.inkPrimary
                )
            }
            if (trailing != null) {
                Spacer(modifier = Modifier.width(8.dp))
                trailing()
            }
        }
    }
}

/**
 * Flat newsprint inset container for charts, data boxes, and callouts — crisp 1dp hairline border, sharp 2dp corners.
 */
@Composable
fun EditorialPaperBox(
    modifier: Modifier = Modifier,
    elevated: Boolean = true,
    borderColor: Color? = null,
    onClick: (() -> Unit)? = null,
    contentPadding: Dp = 14.dp,
    content: @Composable ColumnScope.() -> Unit
) {
    val p = LocalRailyPaper.current
    val shape = RoundedCornerShape(2.dp)
    val bg = if (elevated) p.paperElevated else p.paper
    val mod = modifier
        .clip(shape)
        .background(bg)
        .border(BorderStroke(0.85.dp, borderColor ?: p.rule), shape)
        .let { if (onClick != null) it.clickable(onClick = onClick) else it }

    Column(
        modifier = mod.padding(contentPadding),
        content = content
    )
}

/**
 * Warm dark espresso broadsheet feature module (inspired by reference bottom-right inverted card).
 */
@Composable
fun InvertedEditorialBox(
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    contentPadding: Dp = 18.dp,
    content: @Composable ColumnScope.() -> Unit
) {
    val p = LocalRailyPaper.current
    val shape = RoundedCornerShape(2.dp)
    val mod = modifier
        .clip(shape)
        .background(p.invertedBg)
        .border(BorderStroke(0.85.dp, p.invertedRule), shape)
        .let { if (onClick != null) it.clickable(onClick = onClick) else it }

    Column(
        modifier = mod.padding(contentPadding),
        content = content
    )
}

/**
 * Text-only broadsheet navigation tab (matches reference top horizontal section bar between hairline rules).
 */
@Composable
fun BroadsheetNavTab(
    label: String,
    selected: Boolean,
    accentColor: Color? = null,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val p = LocalRailyPaper.current
    val resolvedAccent = accentColor ?: p.mastheadRed
    Column(
        modifier = modifier
            .minimumInteractiveComponentSize()
            .clickable(onClick = onClick)
            .padding(horizontal = 8.dp, vertical = 9.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.titleSmall.copy(
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                fontSize = 12.5.sp,
                letterSpacing = 0.2.sp
            ),
            color = if (selected) p.inkPrimary else p.inkSecondary,
            maxLines = 1
        )
        Spacer(Modifier.height(4.dp))
        Box(
            modifier = Modifier
                .width(if (selected) 20.dp else 0.dp)
                .height(2.dp)
                .background(if (selected) resolvedAccent else Color.Transparent)
        )
    }
}

/**
 * Crisp sharp-corner editorial filter toggle for secondary filters (e.g., Core Brief / All 50, InfoForm, Interests).
 */
@Composable
fun EditorialFilterChip(
    label: String,
    selected: Boolean,
    accentColor: Color? = null,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val p = LocalRailyPaper.current
    val resolvedAccent = accentColor ?: p.inkPrimary
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(2.dp),
        color = if (selected) resolvedAccent else Color.Transparent,
        border = BorderStroke(
            width = 0.85.dp,
            color = if (selected) resolvedAccent else p.rule
        ),
        modifier = modifier.minimumInteractiveComponentSize()
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium.copy(
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
                letterSpacing = 0.3.sp
            ),
            color = if (selected) (if (p.isDark) p.paper else p.onAccent) else p.inkSecondary,
            maxLines = 1,
            modifier = Modifier.padding(horizontal = 11.dp, vertical = 6.dp)
        )
    }
}

/**
 * Crisp broadsheet bilingual switcher (ID | EN) for the top masthead utility bar.
 */
@Composable
fun LanguageSwitchBar(
    language: AppLanguage,
    onSelectLanguage: (AppLanguage) -> Unit,
    modifier: Modifier = Modifier
) {
    val p = LocalRailyPaper.current
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(2.dp))
            .border(BorderStroke(0.85.dp, p.ruleStrong.copy(alpha = 0.45f)), RoundedCornerShape(2.dp))
            .background(p.paperElevated),
        verticalAlignment = Alignment.CenterVertically
    ) {
        AppLanguage.entries.forEachIndexed { idx, lang ->
            val selected = lang == language
            Box(
                modifier = Modifier
                    .background(if (selected) p.mastheadRed else Color.Transparent)
                    .clickable { onSelectLanguage(lang) }
                    .padding(horizontal = 8.dp, vertical = 4.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = lang.code,
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                        letterSpacing = 0.6.sp
                    ),
                    color = if (selected) p.onAccent else p.inkSecondary
                )
            }
            if (idx == 0) {
                Box(
                    modifier = Modifier
                        .width(0.75.dp)
                        .height(16.dp)
                        .background(p.rule)
                )
            }
        }
    }
}
