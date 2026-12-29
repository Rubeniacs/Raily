package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

@Immutable
data class RailyPaperTokens(
    val isDark: Boolean,
    val paper: Color,
    val paperElevated: Color,
    val paperDeep: Color,
    val inkPrimary: Color,
    val inkSecondary: Color,
    val inkMuted: Color,
    val rule: Color,
    val ruleStrong: Color,
    val mastheadRed: Color,
    val mastheadRedBg: Color,
    val accentNavy: Color,
    val accentNavyBg: Color,
    val accentIdn: Color,
    val idnBg: Color,
    val accentWorld: Color,
    val worldBg: Color,
    val accentLive: Color,
    val accentLiveBg: Color,
    val accentOchre: Color,
    val accentOchreBg: Color,
    val accentPlum: Color,
    val invertedBg: Color,
    val invertedSurface: Color,
    val invertedInk: Color,
    val invertedInkSoft: Color,
    val invertedRule: Color,
    val onAccent: Color
)

private val MorningPaperTokens = RailyPaperTokens(
    isDark = false,
    paper = NewsprintPaper,
    paperElevated = NewsprintPaperElevated,
    paperDeep = NewsprintPaperDeep,
    inkPrimary = NewsprintInk,
    inkSecondary = NewsprintInkSecondary,
    inkMuted = NewsprintInkMuted,
    rule = NewsprintRule,
    ruleStrong = NewsprintRuleStrong,
    mastheadRed = CrimsonMasthead,
    mastheadRedBg = CrimsonSoftBg,
    accentNavy = EditorialBlue,
    accentNavyBg = EditorialBlueBg,
    accentIdn = CrimsonMasthead,
    idnBg = CrimsonSoftBg,
    accentWorld = EditorialTeal,
    worldBg = EditorialTealBg,
    accentLive = EditorialEmerald,
    accentLiveBg = EditorialEmeraldBg,
    accentOchre = EditorialOchre,
    accentOchreBg = EditorialOchreBg,
    accentPlum = EditorialPlum,
    invertedBg = EditorialEspressoBg,
    invertedSurface = EditorialEspressoSurface,
    invertedInk = EditorialEspressoInk,
    invertedInkSoft = EditorialEspressoInkSoft,
    invertedRule = EditorialEspressoRule,
    onAccent = InkOnAccent
)

private val EveningPaperTokens = RailyPaperTokens(
    isDark = true,
    paper = CharcoalPaper,
    paperElevated = CharcoalPaperElevated,
    paperDeep = CharcoalPaperDeep,
    inkPrimary = CharcoalInk,
    inkSecondary = CharcoalInkSecondary,
    inkMuted = CharcoalInkMuted,
    rule = CharcoalRule,
    ruleStrong = CharcoalRuleStrong,
    mastheadRed = CrimsonMastheadDark,
    mastheadRedBg = CrimsonSoftBgDark,
    accentNavy = EditorialBlueDark,
    accentNavyBg = EditorialBlueBgDark,
    accentIdn = CrimsonMastheadDark,
    idnBg = CrimsonSoftBgDark,
    accentWorld = EditorialTealDark,
    worldBg = EditorialTealBgDark,
    accentLive = EditorialEmeraldDark,
    accentLiveBg = EditorialEmeraldBgDark,
    accentOchre = EditorialOchreDark,
    accentOchreBg = EditorialOchreBgDark,
    accentPlum = EditorialPlumDark,
    invertedBg = CharcoalFeatureBg,
    invertedSurface = CharcoalFeatureSurface,
    invertedInk = CharcoalInk,
    invertedInkSoft = CharcoalInkSecondary,
    invertedRule = CharcoalRuleStrong,
    onAccent = CharcoalPaper
)

val LocalRailyPaper = staticCompositionLocalOf { MorningPaperTokens }

private val RailyMorningColorScheme = lightColorScheme(
    primary = CrimsonMasthead,
    onPrimary = InkOnAccent,
    primaryContainer = CrimsonSoftBg,
    onPrimaryContainer = NewsprintInk,
    secondary = EditorialBlue,
    onSecondary = InkOnAccent,
    secondaryContainer = EditorialBlueBg,
    onSecondaryContainer = NewsprintInk,
    tertiary = EditorialTeal,
    onTertiary = InkOnAccent,
    tertiaryContainer = EditorialTealBg,
    onTertiaryContainer = NewsprintInk,
    background = NewsprintPaper,
    onBackground = NewsprintInk,
    surface = NewsprintPaper,
    onSurface = NewsprintInk,
    surfaceVariant = NewsprintPaperElevated,
    onSurfaceVariant = NewsprintInkSecondary,
    outline = NewsprintRule,
    outlineVariant = NewsprintRuleStrong,
    error = CrimsonMasthead,
    onError = InkOnAccent
)

private val RailyEveningColorScheme = darkColorScheme(
    primary = CrimsonMastheadDark,
    onPrimary = CharcoalPaper,
    primaryContainer = CrimsonSoftBgDark,
    onPrimaryContainer = CharcoalInk,
    secondary = EditorialBlueDark,
    onSecondary = CharcoalPaper,
    secondaryContainer = EditorialBlueBgDark,
    onSecondaryContainer = CharcoalInk,
    tertiary = EditorialTealDark,
    onTertiary = CharcoalPaper,
    tertiaryContainer = EditorialTealBgDark,
    onTertiaryContainer = CharcoalInk,
    background = CharcoalPaper,
    onBackground = CharcoalInk,
    surface = CharcoalPaper,
    onSurface = CharcoalInk,
    surfaceVariant = CharcoalPaperElevated,
    onSurfaceVariant = CharcoalInkSecondary,
    outline = CharcoalRule,
    outlineVariant = CharcoalRuleStrong,
    error = CrimsonMastheadDark,
    onError = CharcoalPaper
)

// Crisp broadsheet geometry — sharp editorial corners (0–4dp)
private val RailyBroadsheetShapes = Shapes(
    extraSmall = RoundedCornerShape(1.dp),
    small = RoundedCornerShape(2.dp),
    medium = RoundedCornerShape(3.dp),
    large = RoundedCornerShape(4.dp),
    extraLarge = RoundedCornerShape(8.dp)
)

@Composable
fun MeridianTheme(
    isBedtime: Boolean = false,
    content: @Composable () -> Unit
) {
    val tokens = if (isBedtime) EveningPaperTokens else MorningPaperTokens
    val scheme = if (isBedtime) RailyEveningColorScheme else RailyMorningColorScheme
    CompositionLocalProvider(LocalRailyPaper provides tokens) {
        MaterialTheme(
            colorScheme = scheme,
            typography = MeridianTypography,
            shapes = RailyBroadsheetShapes,
            content = content
        )
    }
}
