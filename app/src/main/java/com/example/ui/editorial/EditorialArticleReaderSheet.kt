package com.example.ui.editorial

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Article
import androidx.compose.material.icons.automirrored.outlined.OpenInNew
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.LineBreak
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextIndent
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.data.remote.LiveNewsArticle
import com.example.domain.AppLanguage
import com.example.domain.EditorialArticle
import com.example.domain.EpistemicClass
import com.example.domain.ExecutiveActionTracker
import com.example.domain.LegislativeTracker
import com.example.ui.components.CategoryKicker
import com.example.ui.components.DoubleHairlineRule
import com.example.ui.components.EditorialPaperBox
import com.example.ui.components.EditorialStamp
import com.example.ui.components.HairlineDivider
import com.example.ui.components.VerifiedSeriesChartCard
import com.example.ui.theme.LocalRailyPaper
import com.example.ui.theme.NewsreaderSerif
import com.example.ui.theme.PublicSans

/**
 * Clean native editorial prose renderer — prevents raw markdown symbols, backticks,
 * code blocks, or stray markup from ever leaking visually into reading copy.
 */
@Composable
fun CleanEditorialProse(
    rawText: String,
    bodyFontSize: androidx.compose.ui.unit.TextUnit,
    bodyLineHeight: androidx.compose.ui.unit.TextUnit,
    modifier: Modifier = Modifier
) {
    val p = LocalRailyPaper.current
    val blocks = rawText
        .replace("`", "")
        .split(Regex("\\n{2,}"))
        .map { it.trim() }
        .filter { it.isNotBlank() && it != "---" }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        blocks.forEach { block ->
            when {
                block.startsWith("### ") -> {
                    Text(
                        text = stripInlineMarkdown(block.removePrefix("### ").trim()),
                        style = MaterialTheme.typography.headlineSmall.copy(
                            fontFamily = NewsreaderSerif,
                            fontWeight = FontWeight.SemiBold
                        ),
                        color = p.inkPrimary
                    )
                }
                block.startsWith("## ") -> {
                    Text(
                        text = stripInlineMarkdown(block.removePrefix("## ").trim()),
                        style = MaterialTheme.typography.headlineMedium.copy(
                            fontFamily = NewsreaderSerif,
                            fontWeight = FontWeight.SemiBold
                        ),
                        color = p.inkPrimary
                    )
                }
                block.startsWith("# ") -> {
                    Text(
                        text = stripInlineMarkdown(block.removePrefix("# ").trim()),
                        style = MaterialTheme.typography.headlineLarge.copy(fontFamily = NewsreaderSerif),
                        color = p.inkPrimary
                    )
                }
                block.startsWith("> ") -> {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 2.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .width(2.5.dp)
                                .height(40.dp)
                                .background(p.mastheadRed)
                        )
                        Text(
                            text = stripInlineMarkdown(block.removePrefix("> ").trim()),
                            style = MaterialTheme.typography.bodyLarge.copy(
                                fontFamily = NewsreaderSerif,
                                fontStyle = FontStyle.Italic,
                                fontSize = bodyFontSize,
                                lineHeight = bodyLineHeight
                            ),
                            color = p.inkSecondary,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
                block.lines().all { it.trim().startsWith("- ") || it.trim().startsWith("• ") } -> {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        block.lines().forEach { line ->
                            val cleanItem = stripInlineMarkdown(
                                line.trim().removePrefix("- ").removePrefix("• ").trim()
                            )
                            if (cleanItem.isNotBlank()) {
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Text("•", style = MaterialTheme.typography.bodyLarge, color = p.mastheadRed)
                                    Text(
                                        text = cleanItem,
                                        style = MaterialTheme.typography.bodyLarge.copy(
                                            fontFamily = PublicSans,
                                            fontSize = bodyFontSize,
                                            lineHeight = bodyLineHeight
                                        ),
                                        color = p.inkPrimary,
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                            }
                        }
                    }
                }
                else -> {
                    Text(
                        text = stripInlineMarkdown(block),
                        style = MaterialTheme.typography.bodyLarge.copy(
                            fontFamily = PublicSans,
                            fontSize = bodyFontSize,
                            lineHeight = bodyLineHeight,
                            textAlign = TextAlign.Justify,
                            textIndent = TextIndent(firstLine = 24.sp),
                            lineBreak = LineBreak.Paragraph
                        ),
                        color = p.inkPrimary
                    )
                }
            }
        }
    }
}

private fun stripInlineMarkdown(text: String): String {
    return text
        // Convert markdown links [label](url) -> label
        .replace(Regex("\\[([^\\]]+)\\]\\([^)]+\\)"), "$1")
        .replace("**", "")
        .replace("__", "")
        .replace("`", "")
        .replace(Regex("(?<=\\s|^)\\*([^*]+)\\*(?=\\s|$|[.,;:!?])"), "$1")
        .replace(Regex("<[^>]+>"), " ")
        .replace(Regex("\\s+"), " ")
        .trim()
}

/**
 * Full Broadsheet Long-Form Reader for Original Raily Editorial Articles.
 * Enforces:
 * - Explicit demonstration labeling when `article.isDemonstration` is true
 * - Institutional legislative / regulatory stage trackers
 * - Verified Vico visualizations with full units, source, date & limitations
 * - Explicit epistemic separation (Verified Fact vs Official Statement vs Interpretation)
 * - Mandatory "Baca versi lain / Telusuri sumber asli" external links with perspective notes
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EditorialArticleReaderSheet(
    language: AppLanguage,
    article: EditorialArticle,
    isSaved: Boolean,
    fontScaleStep: Int,
    onAdjustFontScale: (Int) -> Unit,
    onToggleSave: () -> Unit,
    onDismiss: () -> Unit,
    onOpenFullReader: ((LiveNewsArticle) -> Unit)? = null
) {
    val p = LocalRailyPaper.current
    val isId = language == AppLanguage.ID
    val uriHandler = LocalUriHandler.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    val bodyFontSize = when (fontScaleStep) {
        -1 -> 14.sp
        0 -> 15.5.sp
        1 -> 17.5.sp
        else -> 19.sp
    }
    val bodyLineHeight = when (fontScaleStep) {
        -1 -> 22.sp
        0 -> 25.sp
        1 -> 28.sp
        else -> 30.sp
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = p.paper,
        contentColor = p.inkPrimary,
        shape = RoundedCornerShape(topStart = 4.dp, topEnd = 4.dp),
        dragHandle = {
            Box(
                modifier = Modifier
                    .padding(vertical = 12.dp)
                    .width(36.dp)
                    .height(2.5.dp)
                    .background(p.ruleStrong)
            )
        }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 40.dp),
            verticalArrangement = Arrangement.spacedBy(13.dp)
        ) {
            // Top bar: Pillar kicker + A-/A+ + Bookmark + Close
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                CategoryKicker(
                    label = article.pillar(language),
                    squareColor = p.mastheadRed,
                    modifier = Modifier.weight(1f)
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(2.dp),
                        color = p.paperElevated,
                        border = BorderStroke(0.75.dp, p.rule)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = "A−",
                                style = MaterialTheme.typography.labelMedium,
                                color = if (fontScaleStep > -1) p.inkPrimary else p.inkMuted,
                                modifier = Modifier
                                    .clickable(enabled = fontScaleStep > -1) { onAdjustFontScale(-1) }
                                    .padding(horizontal = 8.dp, vertical = 5.dp)
                            )
                            Box(modifier = Modifier.width(0.75.dp).height(14.dp).background(p.rule))
                            Text(
                                text = "A+",
                                style = MaterialTheme.typography.labelMedium,
                                color = if (fontScaleStep < 2) p.inkPrimary else p.inkMuted,
                                modifier = Modifier
                                    .clickable(enabled = fontScaleStep < 2) { onAdjustFontScale(1) }
                                    .padding(horizontal = 8.dp, vertical = 5.dp)
                            )
                        }
                    }
                    IconButton(onClick = onToggleSave, modifier = Modifier.size(34.dp)) {
                        Icon(
                            imageVector = if (isSaved) Icons.Rounded.Bookmark else Icons.Outlined.BookmarkBorder,
                            contentDescription = if (isId) "Simpan artikel" else "Save article",
                            tint = if (isSaved) p.mastheadRed else p.inkSecondary,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    IconButton(onClick = onDismiss, modifier = Modifier.size(34.dp)) {
                        Icon(Icons.Outlined.Close, contentDescription = "Close", tint = p.inkPrimary, modifier = Modifier.size(19.dp))
                    }
                }
            }

            if (!article.imageUrl.isNullOrBlank()) {
                AsyncImage(
                    model = article.imageUrl,
                    contentDescription = article.headline(language),
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .fillMaxWidth()
                        .aspectRatio(16f / 9f)
                        .clip(RoundedCornerShape(2.dp))
                        .border(0.75.dp, p.rule, RoundedCornerShape(2.dp))
                        .background(p.paperElevated)
                )
            }

            // Headline & Subheadline
            Text(
                text = article.headline(language),
                style = MaterialTheme.typography.displayMedium.copy(
                    fontSize = 26.sp,
                    lineHeight = 31.sp
                ),
                color = p.inkPrimary
            )
            Text(
                text = article.subheadline(language),
                style = MaterialTheme.typography.bodyLarge.copy(
                    fontFamily = NewsreaderSerif,
                    fontStyle = FontStyle.Italic,
                    lineHeight = 23.sp
                ),
                color = p.inkSecondary
            )

            // Institution Metadata & Reading Time
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = article.institutionBadge,
                        style = MaterialTheme.typography.labelMedium,
                        color = p.inkPrimary
                    )
                    Text(
                        text = "${article.editionCycle.timeWib} · ${article.readMinutes} ${if (isId) "menit baca" else "min read"}",
                        style = MaterialTheme.typography.labelSmall,
                        color = p.inkMuted
                    )
                }
                EditorialStamp(
                    text = if (article.environment.name == "GENERAL") "GENERAL" else "PERSONAL",
                    accentColor = if (article.environment.name == "GENERAL") p.mastheadRed else p.accentNavy,
                    backgroundColor = if (article.environment.name == "GENERAL") p.mastheadRedBg else p.accentNavyBg
                )
            }

            DoubleHairlineRule(strongTop = true)

            // Lead Orientation Paragraph (Justified with classic first-line newspaper indent)
            Text(
                text = article.leadSummary(language),
                style = MaterialTheme.typography.bodyLarge.copy(
                    fontWeight = FontWeight.Medium,
                    fontSize = bodyFontSize,
                    lineHeight = bodyLineHeight,
                    textAlign = TextAlign.Justify,
                    textIndent = TextIndent(firstLine = 24.sp),
                    lineBreak = LineBreak.Paragraph
                ),
                color = p.inkPrimary
            )

            // One-Tap Full-Text Readability4J Extraction for Live Online Articles
            if (!article.isDemonstration && !article.sourceUrl.isNullOrBlank() && onOpenFullReader != null) {
                Button(
                    onClick = {
                        val url = article.sourceUrl
                        val domain = url.substringAfter("://").substringBefore("/").removePrefix("www.")
                        onOpenFullReader(
                            LiveNewsArticle(
                                id = article.id,
                                title = article.headline(language),
                                url = url,
                                domain = domain,
                                seenDateDisplay = article.publishedAtDisplay ?: "Terkini",
                                seenDateRaw = "",
                                imageUrl = article.imageUrl,
                                sourceCountry = if (article.languageTag == "id") "Indonesia" else "International",
                                language = if (article.languageTag == "id") "Indonesian" else "English",
                                isIndonesia = article.languageTag == "id"
                            )
                        )
                    },
                    shape = RoundedCornerShape(2.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = p.mastheadRed,
                        contentColor = p.onAccent
                    ),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.AutoMirrored.Outlined.Article, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = if (isId) "BACA ARTIKEL LENGKAP"
                        else "READ FULL ARTICLE",
                        style = MaterialTheme.typography.labelMedium
                    )
                }
            }

            // Institutional Legislative Stage Tracker (for US Congress)
            article.legislativeTracker?.let { tracker ->
                LegislativeStageCard(language = language, tracker = tracker)
            }

            // Executive / Regulatory Stage Tracker (for White House / Federal Register)
            article.executiveTracker?.let { tracker ->
                ExecutiveStageCard(language = language, tracker = tracker)
            }

            // Embedded Verified Data Visualization (Vico)
            article.visualization?.let { viz ->
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    VerifiedSeriesChartCard(
                        series = viz.series,
                        accent = p.mastheadRed,
                        isBarChart = viz.isBarChart
                    )
                    EditorialPaperBox(elevated = false, contentPadding = 10.dp, modifier = Modifier.fillMaxWidth()) {
                        Text(
                            text = "${if (isId) "Apa yang diukur" else "What it measures"}: ${viz.measures(language)}",
                            style = MaterialTheme.typography.bodySmall,
                            color = p.inkSecondary
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = "${if (isId) "Keterbatasan data" else "Limitations"}: ${viz.limitations(language)}",
                            style = MaterialTheme.typography.labelSmall,
                            color = p.inkMuted
                        )
                    }
                }
            }

            // Clean Native Editorial Prose (Zero raw code / markdown artifacts)
            CleanEditorialProse(
                rawText = article.bodyMarkdown(language),
                bodyFontSize = bodyFontSize,
                bodyLineHeight = bodyLineHeight
            )

            // Epistemic Evidence vs Interpretation Separation (Section 21)
            if (article.evidencePoints.isNotEmpty()) {
                Spacer(Modifier.height(2.dp))
                EditorialPaperBox(elevated = true, contentPadding = 14.dp, modifier = Modifier.fillMaxWidth()) {
                    CategoryKicker(
                        label = if (isId) "Pemisahan Bukti & Interpretasi" else "Evidence vs. Interpretation",
                        squareColor = p.accentNavy
                    )
                    Spacer(Modifier.height(8.dp))
                    article.evidencePoints.forEachIndexed { idx, ev ->
                        val (tagColor, tagBg) = when (ev.epistemicClass) {
                            EpistemicClass.VERIFIED_FACT -> p.accentLive to p.accentLiveBg
                            EpistemicClass.STATISTICAL_DATA -> p.accentWorld to p.worldBg
                            EpistemicClass.OFFICIAL_STATEMENT -> p.accentNavy to p.accentNavyBg
                            EpistemicClass.ACADEMIC_FINDING -> p.accentPlum to p.paper
                            EpistemicClass.INTERPRETATION -> p.accentOchre to p.accentOchreBg
                            EpistemicClass.DISPUTED -> p.mastheadRed to p.mastheadRedBg
                        }
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 6.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            EditorialStamp(
                                text = if (isId) ev.epistemicClass.labelId else ev.epistemicClass.labelEn,
                                accentColor = tagColor,
                                backgroundColor = tagBg
                            )
                            Text(ev.text(language), style = MaterialTheme.typography.bodySmall, color = p.inkPrimary)
                            Text("${if (isId) "Rujukan" else "Reference"}: ${ev.sourceRef}", style = MaterialTheme.typography.labelSmall, color = p.inkMuted)
                        }
                        if (idx != article.evidencePoints.lastIndex) HairlineDivider()
                    }
                }
            }

            // What to Watch Next
            EditorialPaperBox(elevated = false, borderColor = p.ruleStrong.copy(alpha = 0.35f), contentPadding = 12.dp, modifier = Modifier.fillMaxWidth()) {
                CategoryKicker(
                    label = if (isId) "Apa yang Perlu Dipantau Berikutnya" else "What to Watch Next",
                    squareColor = p.mastheadRed
                )
                Spacer(Modifier.height(5.dp))
                Text(article.whatToWatchNext(language), style = MaterialTheme.typography.bodyMedium, color = p.inkPrimary)
            }

            // MANDATORY SECTION 22: "Baca versi lain / Telusuri sumber asli"
            if (article.alternativeLinks.isNotEmpty()) {
                Spacer(Modifier.height(4.dp))
                DoubleHairlineRule(strongTop = true)
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    CategoryKicker(
                        label = if (isId) "Baca Versi Lain · Sumber Asli" else "Read Other Perspectives · Original Sources",
                        squareColor = p.mastheadRed
                    )
                    Text(
                        text = if (isId) "Telusuri laporan asli dan perspektif pembanding berikut:"
                        else "Explore the original reporting and related sources below:",
                        style = MaterialTheme.typography.bodySmall,
                        color = p.inkMuted
                    )
                }

                article.alternativeLinks.forEachIndexed { idx, link ->
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { runCatching { uriHandler.openUri(link.url) } }
                            .padding(vertical = 8.dp),
                        verticalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "${link.publisher} · ${if (isId) link.category.labelId else link.category.labelEn}",
                                style = MaterialTheme.typography.labelSmall,
                                color = p.accentNavy,
                                modifier = Modifier.weight(1f)
                            )
                            Icon(
                                Icons.AutoMirrored.Outlined.OpenInNew,
                                contentDescription = "Open source",
                                tint = p.mastheadRed,
                                modifier = Modifier.size(14.dp)
                            )
                        }
                        Text(link.title, style = MaterialTheme.typography.titleSmall, color = p.inkPrimary)
                        Text(link.perspective(language), style = MaterialTheme.typography.bodySmall, color = p.inkSecondary)
                    }
                    if (idx != article.alternativeLinks.lastIndex) HairlineDivider()
                }
            }
        }
    }
}

@Composable
private fun LegislativeStageCard(
    language: AppLanguage,
    tracker: LegislativeTracker
) {
    val p = LocalRailyPaper.current
    val isId = language == AppLanguage.ID
    val stages = tracker.stages(language)

    EditorialPaperBox(elevated = true, contentPadding = 14.dp, modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            CategoryKicker(label = tracker.billNumber, squareColor = p.accentNavy, modifier = Modifier.weight(1f))
            EditorialStamp(
                text = if (tracker.isEnactedLaw) (if (isId) "UU BERLAKU" else "ENACTED LAW")
                else (if (isId) "BELUM MENJADI UU" else "NOT ENACTED LAW"),
                accentColor = if (tracker.isEnactedLaw) p.accentLive else p.mastheadRed,
                backgroundColor = if (tracker.isEnactedLaw) p.accentLiveBg else p.mastheadRedBg
            )
        }
        Spacer(Modifier.height(6.dp))
        Text("${tracker.chamber} · ${tracker.committee}", style = MaterialTheme.typography.labelSmall, color = p.inkSecondary)
        Spacer(Modifier.height(10.dp))

        // Horizontal institutional stage stepper
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(5.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            stages.forEachIndexed { idx, label ->
                val isCurrent = idx == tracker.currentStageIndex
                val isPassed = idx < tracker.currentStageIndex
                val bg = when {
                    isCurrent -> p.mastheadRed
                    isPassed -> p.inkPrimary
                    else -> p.paper
                }
                val txtColor = when {
                    isCurrent || isPassed -> p.onAccent
                    else -> p.inkMuted
                }
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(2.dp))
                        .background(bg)
                        .border(0.75.dp, if (isCurrent) p.mastheadRed else p.rule, RoundedCornerShape(2.dp))
                        .padding(horizontal = 8.dp, vertical = 4.dp)
                ) {
                    Text(
                        text = "${idx + 1}. $label",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontWeight = if (isCurrent) FontWeight.Bold else FontWeight.Normal
                        ),
                        color = txtColor
                    )
                }
            }
        }

        Spacer(Modifier.height(10.dp))
        HairlineDivider()
        Spacer(Modifier.height(8.dp))
        Text("CBO: ${tracker.cboSummary(language)}", style = MaterialTheme.typography.bodySmall, color = p.inkSecondary)
        Spacer(Modifier.height(4.dp))
        Text(
            "${if (isId) "Tahap berikutnya" else "Next step"}: ${tracker.nextStep(language)}",
            style = MaterialTheme.typography.labelSmall,
            color = p.inkPrimary
        )
    }
}

@Composable
private fun ExecutiveStageCard(
    language: AppLanguage,
    tracker: ExecutiveActionTracker
) {
    val p = LocalRailyPaper.current
    val isId = language == AppLanguage.ID
    val stages = tracker.stages(language)

    EditorialPaperBox(elevated = true, contentPadding = 14.dp, modifier = Modifier.fillMaxWidth()) {
        CategoryKicker(label = tracker.actionType(language), squareColor = p.mastheadRed)
        Spacer(Modifier.height(4.dp))
        Text("${tracker.agency} · ${tracker.legalAuthority}", style = MaterialTheme.typography.labelSmall, color = p.inkSecondary)
        Spacer(Modifier.height(10.dp))

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            stages.forEachIndexed { idx, label ->
                val isCurrent = idx == tracker.currentStageIndex
                val isPassed = idx < tracker.currentStageIndex
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(2.dp))
                        .background(if (isCurrent) p.mastheadRed else if (isPassed) p.inkPrimary else p.paper)
                        .border(0.75.dp, if (isCurrent) p.mastheadRed else p.rule, RoundedCornerShape(2.dp))
                        .padding(horizontal = 8.dp, vertical = 4.dp)
                ) {
                    Text(
                        text = "${idx + 1}. $label",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontWeight = if (isCurrent) FontWeight.Bold else FontWeight.Normal
                        ),
                        color = if (isCurrent || isPassed) p.onAccent else p.inkMuted
                    )
                }
            }
        }

        Spacer(Modifier.height(10.dp))
        HairlineDivider()
        Spacer(Modifier.height(8.dp))
        Text(tracker.courtChallenge(language), style = MaterialTheme.typography.bodySmall, color = p.inkSecondary)
    }
}
