package com.example.ui.general

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.RestartAlt
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.catalog.BilingualEditorialCatalog
import com.example.data.remote.OpenSourceBundle
import com.example.domain.AlertDomain
import com.example.domain.AlertRuleConfig
import com.example.domain.AppLanguage
import com.example.domain.MonitoringQuestion
import com.example.ui.components.AxisKicker
import com.example.ui.components.CategoryKicker
import com.example.ui.components.DataOriginInline
import com.example.ui.components.DoubleHairlineRule
import com.example.ui.components.EditorialPaperBox
import com.example.ui.components.HairlineDivider
import com.example.ui.components.IllustrativeFormDiagram
import com.example.ui.components.VerifiedSeriesChartCard
import com.example.ui.theme.LocalRailyPaper
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun QuestionDetailSheet(
    language: AppLanguage,
    question: MonitoringQuestion,
    openSource: OpenSourceBundle,
    isLive: Boolean,
    isSaved: Boolean,
    onToggleSave: () -> Unit,
    onDismiss: () -> Unit
) {
    val p = LocalRailyPaper.current
    val isId = language == AppLanguage.ID
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    // Pull curated bilingual story so zero developer placeholder text ever shows up
    val story = remember(question.id, openSource) {
        BilingualEditorialCatalog.visibleHorizons
            .flatMap { BilingualEditorialCatalog.storiesFor(it, openSource) }
            .firstOrNull { it.questionId == question.id }
    }

    val headline = story?.headline(language) ?: question.indonesiaQuestion
    val deck = story?.deck(language) ?: question.sampleHeadlineIdn
    val worldAngle = story?.worldAngle(language) ?: question.sampleHeadlineIntl
    val kicker = story?.category(language) ?: BilingualEditorialCatalog.horizonLabel(question.horizon, language)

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
                .padding(bottom = 36.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                CategoryKicker(
                    label = kicker,
                    squareColor = p.mastheadRed,
                    isLiveDot = isLive,
                    modifier = Modifier.weight(1f)
                )
                IconButton(onClick = onDismiss, modifier = Modifier.size(34.dp)) {
                    Icon(Icons.Outlined.Close, contentDescription = "Close article", tint = p.inkPrimary, modifier = Modifier.size(19.dp))
                }
            }

            Text(
                text = headline,
                style = MaterialTheme.typography.displayMedium.copy(
                    fontSize = 25.sp,
                    lineHeight = 30.sp
                ),
                color = p.inkPrimary
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = question.updateCadence,
                        style = MaterialTheme.typography.labelSmall,
                        color = p.inkMuted
                    )
                    DataOriginInline(
                        isLive = isLive,
                        sourceLabel = if (isLive) (if (isId) "DATA TERBUKA LANGSUNG" else "LIVE OPEN-SOURCE WIRE")
                        else (if (isId) "ANALISIS & DATA TERVERIFIKASI" else "VERIFIED BRIEFING")
                    )
                }
                Row(
                    modifier = Modifier
                        .clickable(onClick = onToggleSave)
                        .padding(horizontal = 6.dp, vertical = 6.dp)
                        .testTag("sheet_save_question"),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Text(
                        text = if (isSaved) (if (isId) "Tersimpan" else "Saved") else (if (isId) "Simpan" else "Save"),
                        style = MaterialTheme.typography.labelMedium,
                        color = if (isSaved) p.mastheadRed else p.inkSecondary
                    )
                    Icon(
                        imageVector = if (isSaved) Icons.Rounded.Bookmark else Icons.Outlined.BookmarkBorder,
                        contentDescription = "Save story",
                        tint = if (isSaved) p.mastheadRed else p.inkSecondary,
                        modifier = Modifier.size(17.dp)
                    )
                }
            }

            DoubleHairlineRule(strongTop = true)

            if (question.verifiedSeries != null) {
                VerifiedSeriesChartCard(
                    series = question.verifiedSeries,
                    accent = if (isLive) p.accentLive else p.mastheadRed,
                    isBarChart = question.id in listOf(39, 44, 46, 47)
                )
            } else {
                IllustrativeFormDiagram(vizType = question.vizType, accent = p.mastheadRed)
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 4.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                AxisKicker(isIndonesia = true)
                Text(
                    text = deck,
                    style = MaterialTheme.typography.bodyLarge.copy(lineHeight = 24.sp),
                    color = p.inkPrimary
                )
                Text(
                    text = "${if (isId) "Sumber" else "Source"}: ${question.indonesiaSource}",
                    style = MaterialTheme.typography.labelSmall,
                    color = p.inkMuted
                )
            }

            HairlineDivider()

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 4.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                AxisKicker(isIndonesia = false)
                Text(
                    text = worldAngle,
                    style = MaterialTheme.typography.bodyLarge.copy(lineHeight = 24.sp),
                    color = p.inkPrimary
                )
                Text(
                    text = "${if (isId) "Sumber" else "Source"}: ${question.internationalSource}",
                    style = MaterialTheme.typography.labelSmall,
                    color = p.inkMuted
                )
            }

            EditorialPaperBox(
                modifier = Modifier.fillMaxWidth(),
                elevated = true,
                borderColor = p.rule,
                contentPadding = 14.dp
            ) {
                CategoryKicker(
                    label = if (isId) "Catatan Redaksi & Konteks" else "Editor's Note & Context",
                    squareColor = p.accentOchre
                )
                Spacer(Modifier.height(6.dp))
                Text(
                    text = question.comparabilityNote,
                    style = MaterialTheme.typography.bodyMedium,
                    color = p.inkPrimary
                )
                Spacer(Modifier.height(6.dp))
                Text(
                    "${if (isId) "Metodologi" else "Method"}: ${question.methodologyNote}",
                    style = MaterialTheme.typography.labelSmall,
                    color = p.inkSecondary
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AlertEngineSheet(
    language: AppLanguage,
    rules: List<AlertRuleConfig>,
    onUpdateRule: (AlertRuleConfig) -> Unit,
    onResetRules: () -> Unit,
    onDismiss: () -> Unit
) {
    val p = LocalRailyPaper.current
    val isId = language == AppLanguage.ID
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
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
                .padding(bottom = 32.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    CategoryKicker(
                        label = if (isId) "Pengaturan Sinyal" else "Signal Settings",
                        squareColor = p.accentOchre
                    )
                    Text(
                        if (isId) "Ambang Pantauan Harian" else "Daily Risk Thresholds",
                        style = MaterialTheme.typography.headlineLarge,
                        color = p.inkPrimary
                    )
                    Text(
                        if (isId) "Atur seberapa besar pergerakan yang muncul di Lima Sinyal Penting."
                        else "Adjust which changes surface inside Five Daily Signals.",
                        style = MaterialTheme.typography.bodySmall,
                        color = p.inkSecondary
                    )
                }
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Outlined.Close, contentDescription = "Close preferences", tint = p.inkSecondary)
                }
            }

            DoubleHairlineRule(strongTop = true)

            rules.forEachIndexed { idx, rule ->
                val title = when (rule.domain) {
                    AlertDomain.SAFETY -> if (isId) "Keamanan & Seismik" else "Safety & Seismic"
                    AlertDomain.COST_OF_LIVING -> if (isId) "Biaya Hidup & Kurs" else "Cost of Living & FX"
                    AlertDomain.DECISIONS -> if (isId) "Keputusan Kebijakan" else "Policy Decisions"
                    AlertDomain.POWER -> if (isId) "Kekuasaan & Institusi" else "Power & Institutions"
                    AlertDomain.SPILLOVER -> if (isId) "Dampak Global" else "Global Spillover"
                }
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 4.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(title, style = MaterialTheme.typography.titleSmall, color = p.inkPrimary)
                            Text(
                                "${if (isId) "Ambang" else "Threshold"}: ${String.format(Locale.US, "%.1f%%", rule.absoluteThresholdPct)}",
                                style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                                color = p.inkMuted
                            )
                        }
                        Switch(
                            checked = rule.enabled,
                            onCheckedChange = { onUpdateRule(rule.copy(enabled = it)) },
                            colors = SwitchDefaults.colors(
                                checkedTrackColor = p.mastheadRed,
                                checkedThumbColor = p.onAccent
                            )
                        )
                    }
                    if (rule.enabled) {
                        Slider(
                            value = rule.absoluteThresholdPct.toFloat(),
                            onValueChange = { onUpdateRule(rule.copy(absoluteThresholdPct = it.toDouble())) },
                            valueRange = 0.5f..8.0f,
                            colors = SliderDefaults.colors(thumbColor = p.mastheadRed, activeTrackColor = p.mastheadRed)
                        )
                    }
                }
                if (idx != rules.lastIndex) HairlineDivider()
            }

            Spacer(Modifier.height(6.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedButton(
                    onClick = onResetRules,
                    shape = RoundedCornerShape(2.dp),
                    border = BorderStroke(0.85.dp, p.ruleStrong),
                    modifier = Modifier
                        .weight(1f)
                        .height(44.dp)
                ) {
                    Icon(Icons.Outlined.RestartAlt, contentDescription = null, tint = p.inkPrimary, modifier = Modifier.width(17.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(if (isId) "ATUR ULANG" else "RESET", style = MaterialTheme.typography.labelMedium, color = p.inkPrimary)
                }
                Button(
                    onClick = onDismiss,
                    shape = RoundedCornerShape(2.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = p.mastheadRed,
                        contentColor = p.onAccent
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .height(44.dp)
                ) {
                    Text(if (isId) "SELESAI" else "DONE", style = MaterialTheme.typography.labelMedium)
                }
            }
        }
    }
}
