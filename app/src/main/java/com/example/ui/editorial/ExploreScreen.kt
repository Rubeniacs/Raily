package com.example.ui.editorial

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Bedtime
import androidx.compose.material.icons.outlined.WbSunny
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.catalog.DemoEditionCatalog
import com.example.data.remote.IntelligenceV2Fetcher
import com.example.domain.AppLanguage
import com.example.domain.EditorialArticle
import com.example.domain.ElectionRegion
import com.example.domain.HistoricalEra
import com.example.domain.PermanentQuestions150Catalog
import com.example.domain.UsCensusRegion
import com.example.domain.V2BriefingItem
import com.example.ui.MeridianUiState
import com.example.ui.components.BroadsheetNavTab
import com.example.ui.components.CategoryKicker
import com.example.ui.components.DoubleHairlineRule
import com.example.ui.components.EditorialFilterChip
import com.example.ui.components.EditorialFolioBand
import com.example.ui.components.EditorialStamp
import com.example.ui.components.HairlineDivider
import com.example.ui.components.LanguageSwitchBar
import com.example.ui.general.ElectionsView
import com.example.ui.theme.LocalRailyPaper
import com.example.ui.theme.NewsreaderSerif

private enum class ExploreDirectory(val labelId: String, val labelEn: String) {
    QUESTIONS_150("150 Pertanyaan", "150 Questions"),
    TECH_COMPANIES("Perusahaan Tech", "Tech Companies"),
    US_STATES("Negara Bagian AS", "US States"),
    ELECTIONS("Pemilu", "Elections")
}

/**
 * Primary Destination 2: EXPLORE
 * Transparent research universe:
 * - All 150 Permanent Research Questions (A–J × 15) showing live material updates vs quiet background monitoring
 * - 18+ Monitored Technology Companies & active tracked projects
 * - 50 US States geographic diversity coverage
 * - Global Elections calendar
 */
@Composable
fun ExploreScreen(
    state: MeridianUiState,
    isBedtime: Boolean,
    onToggleBedtime: () -> Unit,
    onSelectLanguage: (AppLanguage) -> Unit,
    contentPadding: PaddingValues,
    onOpenEditorialArticle: (EditorialArticle) -> Unit,
    onOpenV2Item: (V2BriefingItem) -> Unit,
    onSelectElectionRegion: (ElectionRegion) -> Unit,
    onSelectEra: (HistoricalEra) -> Unit,
    onOpenLibraryQueryChange: (String) -> Unit,
    onOpenLibrarySearch: (String) -> Unit,
    onOpenLibraryClear: () -> Unit
) {
    val p = LocalRailyPaper.current
    val lang = state.language
    val isId = lang == AppLanguage.ID

    var activeDirectory by remember { mutableStateOf(ExploreDirectory.QUESTIONS_150) }
    var selectedCategoryCode by remember { mutableStateOf("A") }
    var selectedUsRegion by remember { mutableStateOf<UsCensusRegion?>(null) }

    val activeItemsByQuestion = remember(state.v2Edition.items) {
        state.v2Edition.items.associateBy { it.questionCode }
    }
    val questionsInCategory = remember(selectedCategoryCode) {
        PermanentQuestions150Catalog.all150.filter { it.categoryCode == selectedCategoryCode }
    }
    val techItemsToday = remember(state.v2Edition.items) {
        state.v2Edition.items.filter { it.companyProjectDossier != null || it.categoryCode == "G" }
    }
    val filteredStates = remember(selectedUsRegion) {
        if (selectedUsRegion == null) DemoEditionCatalog.usStatesCoverage
        else DemoEditionCatalog.usStatesCoverage.filter { it.region == selectedUsRegion }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("explore_list"),
        contentPadding = PaddingValues(
            top = contentPadding.calculateTopPadding(),
            bottom = contentPadding.calculateBottomPadding() + 28.dp
        )
    ) {
        // Masthead
        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(p.paperElevated.copy(alpha = if (p.isDark) 0.74f else 0.68f))
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = if (isId) "SEMESTA PEMANTAUAN · 150 PERTANYAAN" else "MONITORING UNIVERSE · 150 QUESTIONS",
                        style = MaterialTheme.typography.labelSmall,
                        color = p.inkSecondary
                    )
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        LanguageSwitchBar(language = lang, onSelectLanguage = onSelectLanguage)
                        IconButton(onClick = onToggleBedtime, modifier = Modifier.size(30.dp)) {
                            Icon(
                                imageVector = if (isBedtime) Icons.Outlined.WbSunny else Icons.Outlined.Bedtime,
                                contentDescription = null,
                                tint = p.inkPrimary,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                }
                Text(
                    text = if (isId) "Jelajah Intelijen" else "Intelligence Directory",
                    style = MaterialTheme.typography.displayMedium.copy(fontFamily = NewsreaderSerif),
                    color = p.inkPrimary,
                    textAlign = TextAlign.Center,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 6.dp)
                )
                DoubleHairlineRule(modifier = Modifier.padding(horizontal = 20.dp))

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                        .padding(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    ExploreDirectory.entries.forEach { tab ->
                        BroadsheetNavTab(
                            label = if (isId) tab.labelId else tab.labelEn,
                            selected = activeDirectory == tab,
                            onClick = { activeDirectory = tab }
                        )
                    }
                }
                HairlineDivider()
            }
        }

        when (activeDirectory) {
            ExploreDirectory.QUESTIONS_150 -> {
                item {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp, vertical = 14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = if (isId) "Seluruh 150 pertanyaan permanen dipantau di latar belakang. Hanya yang memiliki perubahan material muncul di layar Briefing utama."
                            else "All 150 permanent questions are monitored in the background. Only those with material updates appear on your main Briefing.",
                            style = MaterialTheme.typography.bodySmall.copy(fontStyle = FontStyle.Italic),
                            color = p.inkSecondary
                        )
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            PermanentQuestions150Catalog.categories.forEach { cat ->
                                EditorialFilterChip(
                                    label = "${cat.code} · ${if (isId) cat.labelId.substringBefore(" —") else cat.labelEn.substringBefore(" —")}",
                                    selected = selectedCategoryCode == cat.code,
                                    onClick = { selectedCategoryCode = cat.code }
                                )
                            }
                        }
                    }
                }

                val selectedCat = PermanentQuestions150Catalog.categoryByCode(selectedCategoryCode)
                item {
                    EditorialFolioBand(verticalPadding = 10.dp) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "${selectedCat.code} · ${if (isId) selectedCat.labelId else selectedCat.labelEn}",
                                style = MaterialTheme.typography.labelLarge,
                                color = p.mastheadRed
                            )
                            Text(
                                text = "15 ${if (isId) "PERTANYAAN" else "QUESTIONS"}",
                                style = MaterialTheme.typography.labelSmall,
                                color = p.inkSecondary
                            )
                        }
                    }
                }

                items(questionsInCategory, key = { it.code }) { q ->
                    val matchedItem = activeItemsByQuestion[q.code]
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable(enabled = matchedItem != null) {
                                matchedItem?.let { onOpenV2Item(it) }
                            }
                            .padding(horizontal = 20.dp, vertical = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "#${q.number.toString().padStart(2, '0')}",
                                style = MaterialTheme.typography.labelLarge,
                                color = if (matchedItem != null) p.mastheadRed else p.inkSecondary
                            )
                            if (matchedItem != null) {
                                EditorialStamp(
                                    text = if (isId) "PEMBARUAN HARI INI" else "MATERIAL UPDATE TODAY",
                                    accentColor = p.accentLive
                                )
                            } else {
                                Text(
                                    text = if (isId) "Dipantau · Tidak ada perubahan material"
                                    else "Monitored · No material update today",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = p.inkMuted
                                )
                            }
                        }
                        Text(
                            text = q.text(lang),
                            style = MaterialTheme.typography.bodyLarge.copy(
                                fontFamily = NewsreaderSerif,
                                fontWeight = if (matchedItem != null) FontWeight.SemiBold else FontWeight.Normal,
                                lineHeight = 22.sp
                            ),
                            color = p.inkPrimary
                        )
                        if (matchedItem != null) {
                            Text(
                                text = "→ ${matchedItem.headline(lang)}",
                                style = MaterialTheme.typography.bodySmall,
                                color = p.mastheadRed
                            )
                        }
                        HairlineDivider(modifier = Modifier.padding(top = 6.dp))
                    }
                }
            }

            ExploreDirectory.TECH_COMPANIES -> {
                item {
                    EditorialFolioBand(verticalPadding = 10.dp) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = if (isId) "PELACAK PERUSAHAAN TEKNOLOGI" else "TECHNOLOGY COMPANY TRACKER",
                                style = MaterialTheme.typography.labelLarge,
                                color = p.accentNavy
                            )
                            Text(
                                text = "${PermanentQuestions150Catalog.monitoredTechCompanies.size} ${if (isId) "ENTITAS" else "ENTITIES"}",
                                style = MaterialTheme.typography.labelSmall,
                                color = p.inkSecondary
                            )
                        }
                    }
                }
                if (techItemsToday.isNotEmpty()) {
                    items(techItemsToday, key = { "tech_ex_${it.id}" }) { item ->
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onOpenV2Item(item) }
                                .padding(horizontal = 20.dp, vertical = 12.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                CategoryKicker(
                                    label = item.companyProjectDossier?.companyName ?: item.sourceName,
                                    squareColor = p.accentNavy
                                )
                                EditorialStamp(
                                    text = item.companyProjectDossier?.stage?.label(lang) ?: item.statusLabel(lang),
                                    accentColor = p.mastheadRed
                                )
                            }
                            Text(
                                text = item.headline(lang),
                                style = MaterialTheme.typography.headlineSmall.copy(fontFamily = NewsreaderSerif),
                                color = p.inkPrimary
                            )
                            Text(
                                text = item.whatChanged(lang),
                                style = MaterialTheme.typography.bodySmall,
                                color = p.inkSecondary
                            )
                            val techDate = IntelligenceV2Fetcher.formatCompactDate(item.publishedDate, lang)
                            if (techDate.isNotBlank()) {
                                Text(
                                    text = techDate,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = p.inkMuted
                                )
                            }
                            HairlineDivider(modifier = Modifier.padding(top = 6.dp))
                        }
                    }
                }

                item {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp, vertical = 14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        CategoryKicker(
                            label = if (isId) "DAFTAR PERUSAHAAN YANG DIPANTAU PERMANEN" else "PERMANENTLY MONITORED COMPANIES",
                            squareColor = p.inkSecondary
                        )
                        PermanentQuestions150Catalog.monitoredTechCompanies.chunked(3).forEach { rowCompanies ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                rowCompanies.forEach { comp ->
                                    val hasToday = techItemsToday.any {
                                        it.headlineEn.contains(comp, ignoreCase = true) ||
                                            it.sourceName.contains(comp, ignoreCase = true)
                                    }
                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .border(
                                                0.75.dp,
                                                if (hasToday) p.accentLive else p.rule,
                                                RoundedCornerShape(2.dp)
                                            )
                                            .background(p.paperElevated.copy(alpha = 0.72f))
                                            .padding(horizontal = 10.dp, vertical = 8.dp)
                                    ) {
                                        Text(
                                            text = comp,
                                            style = MaterialTheme.typography.labelMedium,
                                            color = if (hasToday) p.accentLive else p.inkPrimary
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            ExploreDirectory.US_STATES -> {
                item {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState())
                            .padding(horizontal = 20.dp, vertical = 12.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        EditorialFilterChip(
                            label = if (isId) "Semua Wilayah" else "All Regions",
                            selected = selectedUsRegion == null,
                            onClick = { selectedUsRegion = null }
                        )
                        UsCensusRegion.entries.forEach { region ->
                            EditorialFilterChip(
                                label = if (isId) region.labelId else region.labelEn,
                                selected = selectedUsRegion == region,
                                onClick = { selectedUsRegion = region }
                            )
                        }
                    }
                }
                items(filteredStates, key = { it.code }) { rec ->
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp, vertical = 10.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "${rec.name} (${rec.code})",
                                style = MaterialTheme.typography.titleMedium.copy(fontFamily = NewsreaderSerif),
                                color = p.inkPrimary
                            )
                            Text(
                                text = if (isId) rec.region.labelId else rec.region.labelEn,
                                style = MaterialTheme.typography.labelSmall,
                                color = p.inkSecondary
                            )
                        }
                        Text(
                            text = rec.focusTopic(lang),
                            style = MaterialTheme.typography.bodySmall,
                            color = p.inkSecondary
                        )
                        HairlineDivider(modifier = Modifier.padding(top = 6.dp))
                    }
                }
            }

            ExploreDirectory.ELECTIONS -> {
                item {
                    Box(modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)) {
                        ElectionsView(
                            language = lang,
                            selectedRegion = state.selectedElectionRegion,
                            onSelectRegion = onSelectElectionRegion
                        )
                    }
                }
            }
        }
    }
}
