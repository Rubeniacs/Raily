package com.example.ui.editorial

import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Bedtime
import androidx.compose.material.icons.outlined.ChevronRight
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.catalog.DemoEditionCatalog
import com.example.data.catalog.PersonalCatalog
import com.example.domain.AppLanguage
import com.example.domain.EditorialArticle
import com.example.domain.ElectionRegion
import com.example.domain.HistoricalEra
import com.example.domain.HistoricalEvent
import com.example.domain.UsCensusRegion
import com.example.ui.MeridianUiState
import com.example.ui.components.BroadsheetNavTab
import com.example.ui.components.CategoryKicker
import com.example.ui.components.DoubleHairlineRule
import com.example.ui.components.EditorialFilterChip
import com.example.ui.components.EditorialFolioBand
import com.example.ui.components.EditorialIndexNumber
import com.example.ui.components.EditorialStamp
import com.example.ui.components.HairlineDivider
import com.example.ui.components.LanguageSwitchBar
import com.example.ui.general.ElectionsView
import com.example.ui.personal.HistoryDetailSheet
import com.example.ui.personal.OpenLibrarySearchCard
import com.example.ui.personal.WikiLiveHistorySection
import com.example.ui.theme.BarlowCondensed
import com.example.ui.theme.LocalRailyPaper

private enum class ExploreSection(val labelId: String, val labelEn: String) {
    INSTITUTIONS("Institusi", "Institutions"),
    US_STATES("Negara Bagian AS", "US States"),
    BOOKS_HISTORY("Buku & Sejarah", "Books & History"),
    ELECTIONS("Pemilu", "Elections")
}

/**
 * Primary Destination 2: EXPLORE
 * Structured research directory for institutions, 50 US States geographic diversity tracking,
 * books/history almanac, and elections — NOT an algorithmic recommendation feed.
 */
@Composable
fun ExploreScreen(
    state: MeridianUiState,
    isBedtime: Boolean,
    onToggleBedtime: () -> Unit,
    onSelectLanguage: (AppLanguage) -> Unit,
    contentPadding: PaddingValues,
    onOpenEditorialArticle: (EditorialArticle) -> Unit,
    onSelectElectionRegion: (ElectionRegion) -> Unit,
    onSelectEra: (HistoricalEra) -> Unit,
    onOpenLibraryQueryChange: (String) -> Unit,
    onOpenLibrarySearch: (String) -> Unit,
    onOpenLibraryClear: () -> Unit
) {
    val p = LocalRailyPaper.current
    val lang = state.language
    val isId = lang == AppLanguage.ID

    var activeSection by remember { mutableStateOf(ExploreSection.INSTITUTIONS) }
    var selectedUsRegion by remember { mutableStateOf<UsCensusRegion?>(null) }
    var selectedHistory by remember { mutableStateOf<HistoricalEvent?>(null) }

    val demoArticles = remember(state.openSource) {
        state.openSource.liveGeneralArticles + state.openSource.livePersonalArticles
    }
    val filteredStates = remember(selectedUsRegion) {
        if (selectedUsRegion == null) DemoEditionCatalog.usStatesCoverage
        else DemoEditionCatalog.usStatesCoverage.filter { it.region == selectedUsRegion }
    }
    val curatedHistory = remember(state.selectedEra) {
        if (state.selectedEra == HistoricalEra.ALL) PersonalCatalog.historicalEvents
        else PersonalCatalog.historicalEvents.filter { it.era == state.selectedEra }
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
        // Full-Bleed Tinted Research Masthead
        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(p.paperElevated.copy(alpha = if (p.isDark) 0.72f else 0.65f))
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    LanguageSwitchBar(language = lang, onSelectLanguage = onSelectLanguage)
                    IconButton(onClick = onToggleBedtime, modifier = Modifier.size(36.dp)) {
                        Icon(
                            imageVector = if (isBedtime) Icons.Outlined.WbSunny else Icons.Outlined.Bedtime,
                            contentDescription = "Toggle theme",
                            tint = p.inkPrimary,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
                HairlineDivider(color = p.rule.copy(alpha = 0.7f))
                Text(
                    text = if (isId) "Jelajah Riset" else "Explore Research",
                    style = MaterialTheme.typography.displayLarge.copy(fontSize = 36.sp, lineHeight = 38.sp),
                    color = p.mastheadRed,
                    textAlign = TextAlign.Center,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 8.dp, bottom = 3.dp)
                )
                Text(
                    text = "◆  ${if (isId) "INSTITUSI · 50 NEGARA BAGIAN AS · BUKU · SEJARAH · PEMILU" else "INSTITUTIONS · 50 US STATES · BOOKS · HISTORY · ELECTIONS"}  ◆",
                    style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 0.9.sp),
                    color = p.inkMuted,
                    textAlign = TextAlign.Center,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp)
                        .padding(bottom = 10.dp)
                )
                Box(modifier = Modifier.fillMaxWidth().height(2.5.dp).background(p.ruleStrong))
                Spacer(Modifier.height(2.5.dp))
                HairlineDivider(color = p.ruleStrong.copy(alpha = 0.45f))

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                        .padding(horizontal = 12.dp),
                    horizontalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    ExploreSection.entries.forEach { sec ->
                        BroadsheetNavTab(
                            label = if (isId) sec.labelId else sec.labelEn,
                            selected = sec == activeSection,
                            accentColor = p.mastheadRed,
                            onClick = { activeSection = sec }
                        )
                    }
                }
                HairlineDivider(color = p.ruleStrong.copy(alpha = 0.4f))
            }
        }

        when (activeSection) {
            ExploreSection.INSTITUTIONS -> {
                item {
                    EditorialFolioBand(topStrongRule = false, verticalPadding = 14.dp) {
                        CategoryKicker(
                            label = if (isId) "Direktori Institusi & Laporan Live" else "Live Institutional Directory",
                            squareColor = p.accentNavy
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = if (isId) "Lacak lembaga yang membuat hukum, regulasi, dan kebijakan ekonomi—langsung dari sumber primer online."
                            else "Inspect institutions enacting statutes, regulations, and fiscal policy directly from live primary sources.",
                            style = MaterialTheme.typography.bodySmall,
                            color = p.inkSecondary
                        )
                    }
                }

                itemsIndexed(demoArticles, key = { _, it -> "inst_${it.id}" }) { idx, article ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onOpenEditorialArticle(article) }
                            .padding(horizontal = 20.dp, vertical = 13.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.Top
                    ) {
                        EditorialIndexNumber(
                            index = idx + 1,
                            color = if (article.environment.name == "GENERAL") p.mastheadRed else p.accentNavy,
                            modifier = Modifier.width(32.dp)
                        )
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            CategoryKicker(
                                label = article.institutionBadge,
                                squareColor = if (article.environment.name == "GENERAL") p.mastheadRed else p.accentNavy
                            )
                            Text(article.headline(lang), style = MaterialTheme.typography.headlineSmall, color = p.inkPrimary)
                            Text(
                                "${article.pillar(lang)} · ${article.alternativeLinks.size} ${if (isId) "sumber primer" else "primary links"}",
                                style = MaterialTheme.typography.labelSmall,
                                color = p.inkMuted
                            )
                        }
                        Icon(Icons.Outlined.ChevronRight, contentDescription = null, tint = p.inkMuted, modifier = Modifier.size(18.dp))
                    }
                    HairlineDivider(modifier = Modifier.padding(horizontal = 20.dp))
                }
            }

            ExploreSection.US_STATES -> {
                item {
                    EditorialFolioBand(topStrongRule = false, verticalPadding = 16.dp) {
                        CategoryKicker(
                            label = if (isId) "Diversitas Geografis AS" else "US Geographic Diversity Monitor",
                            squareColor = p.accentLive
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = if (isId) "Di Luar Washington, NY & California" else "Beyond Washington, NY & California",
                            style = MaterialTheme.typography.headlineLarge,
                            color = p.inkPrimary
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = if (isId) "Raily melacak frekuensi liputan lintas 4 kawasan Sensus AS agar negara bagian yang jarang diliput (seperti Maine, Montana, Vermont, Louisiana) mendapat porsi yang adil."
                            else "Raily tracks coverage across all 4 US Census regions to surface underrepresented states alongside major coastal hubs.",
                            style = MaterialTheme.typography.bodySmall,
                            color = p.inkSecondary
                        )
                        Spacer(Modifier.height(10.dp))
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            EditorialFilterChip(
                                label = if (isId) "Semua Kawasan" else "All Regions",
                                selected = selectedUsRegion == null,
                                accentColor = p.mastheadRed,
                                onClick = { selectedUsRegion = null }
                            )
                            UsCensusRegion.entries.forEach { reg ->
                                EditorialFilterChip(
                                    label = if (isId) reg.labelId else reg.labelEn,
                                    selected = selectedUsRegion == reg,
                                    accentColor = p.inkPrimary,
                                    onClick = { selectedUsRegion = reg }
                                )
                            }
                        }
                    }
                }

                items(filteredStates, key = { it.code }) { st ->
                    val linkedArticle = demoArticles.firstOrNull { it.usStateCode == st.code }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .let { m -> if (linkedArticle != null) m.clickable { onOpenEditorialArticle(linkedArticle) } else m }
                            .padding(horizontal = 20.dp, vertical = 11.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = st.code,
                            style = MaterialTheme.typography.headlineMedium.copy(
                                fontFamily = BarlowCondensed,
                                fontWeight = FontWeight.Bold
                            ),
                            color = if (st.isUnderrepresented) p.accentLive else p.inkMuted,
                            modifier = Modifier.width(34.dp)
                        )
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(st.name, style = MaterialTheme.typography.titleSmall, color = p.inkPrimary)
                                if (st.isUnderrepresented) {
                                    EditorialStamp(
                                        text = if (isId) "PRIORITAS DIVERSITAS" else "UNDERREPRESENTED",
                                        accentColor = p.accentLive,
                                        backgroundColor = p.accentLiveBg
                                    )
                                }
                            }
                            Text(st.focusTopic(lang), style = MaterialTheme.typography.bodySmall, color = p.inkSecondary)
                            Text(
                                "${if (isId) st.region.labelId else st.region.labelEn} · ${st.coverageCount30d} ${if (isId) "liputan / 30 hari" else "articles / 30d"}",
                                style = MaterialTheme.typography.labelSmall,
                                color = p.inkMuted
                            )
                        }
                        if (linkedArticle != null) {
                            Icon(Icons.Outlined.ChevronRight, contentDescription = "Open state essay", tint = p.mastheadRed, modifier = Modifier.size(18.dp))
                        }
                    }
                    HairlineDivider(modifier = Modifier.padding(horizontal = 20.dp))
                }
            }

            ExploreSection.BOOKS_HISTORY -> {
                item {
                    Column(modifier = Modifier.padding(horizontal = 20.dp)) {
                        Spacer(Modifier.height(14.dp))
                        OpenLibrarySearchCard(
                            searchState = state.openLibrarySearch,
                            onQueryChange = onOpenLibraryQueryChange,
                            onSearch = onOpenLibrarySearch,
                            onClear = onOpenLibraryClear
                        )
                        Spacer(Modifier.height(16.dp))
                        DoubleHairlineRule(strongTop = true)
                        Spacer(Modifier.height(10.dp))
                        CategoryKicker(
                            label = if (isId) "Almanak Sejarah" else "Historical Almanac",
                            squareColor = p.accentNavy
                        )
                        Text(
                            text = if (isId) "Hari Ini dalam Sejarah" else "On This Day in History",
                            style = MaterialTheme.typography.headlineLarge,
                            color = p.inkPrimary
                        )
                        Spacer(Modifier.height(6.dp))
                        HairlineDivider()
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            HistoricalEra.entries.forEach { era ->
                                BroadsheetNavTab(
                                    label = era.label,
                                    selected = state.selectedEra == era,
                                    accentColor = p.accentNavy,
                                    onClick = { onSelectEra(era) }
                                )
                            }
                        }
                        HairlineDivider()
                    }
                }

                items(curatedHistory, key = { it.id }) { ev ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { selectedHistory = ev }
                            .padding(horizontal = 20.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.Top
                    ) {
                        Text(
                            text = ev.year,
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontFamily = BarlowCondensed,
                                fontSize = 20.sp,
                                fontFeatureSettings = "tnum"
                            ),
                            color = p.mastheadRed,
                            modifier = Modifier.width(52.dp)
                        )
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(ev.title, style = MaterialTheme.typography.headlineSmall, color = p.inkPrimary)
                            Text(
                                ev.summary,
                                style = MaterialTheme.typography.bodySmall,
                                color = p.inkSecondary,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Icon(Icons.Outlined.ChevronRight, contentDescription = null, tint = p.inkMuted, modifier = Modifier.size(16.dp))
                    }
                    HairlineDivider(modifier = Modifier.padding(horizontal = 20.dp))
                }

                item {
                    Column(modifier = Modifier.padding(horizontal = 20.dp)) {
                        Spacer(Modifier.height(12.dp))
                        WikiLiveHistorySection(
                            dateLabel = state.openSource.wikiDateLabel,
                            events = state.openSource.wikiEvents
                        )
                    }
                }
            }

            ExploreSection.ELECTIONS -> {
                item {
                    Column(modifier = Modifier.padding(horizontal = 20.dp)) {
                        Spacer(Modifier.height(14.dp))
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

    selectedHistory?.let { ev ->
        HistoryDetailSheet(
            event = ev,
            onDismiss = { selectedHistory = null }
        )
    }
}
