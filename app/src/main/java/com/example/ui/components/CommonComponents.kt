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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.domain.AlertSeverity
import com.example.domain.AppLanguage
import com.example.domain.ObservationStatus
import com.example.ui.theme.LocalRailyPaper
import com.example.ui.theme.PublicSans

/**
 * Pure flat archival newsprint canvas — zero glassmorphism, zero floating orbs.
 */
@Composable
fun NewsprintBackdrop(
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit
) {
    val p = LocalRailyPaper.current
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(p.paper),
        content = content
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
