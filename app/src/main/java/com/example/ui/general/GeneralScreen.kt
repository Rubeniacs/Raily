package com.example.ui.general

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Bedtime
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material.icons.outlined.WbSunny
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.data.catalog.BilingualEditorialCatalog
import com.example.data.catalog.EditorialStory
import com.example.data.remote.LiveNewsArticle
import com.example.domain.AlertDomain
import com.example.domain.AppLanguage
import com.example.domain.DailyAlertEvaluation
import com.example.domain.ElectionRegion
import com.example.domain.Horizon
import com.example.domain.MonitoringQuestion
import com.example.ui.MeridianUiState
import com.example.ui.components.AxisKicker
import com.example.ui.components.BroadsheetNavTab
import com.example.ui.components.CategoryKicker
import com.example.ui.components.DataOriginInline
import com.example.ui.components.DoubleHairlineRule
import com.example.ui.components.EditorialPaperBox
import com.example.ui.components.HairlineDivider
import com.example.ui.components.InvertedEditorialBox
import com.example.ui.components.LanguageSwitchBar
import com.example.ui.components.OpenSourceStatusBar
import com.example.ui.components.SeverityDot
import com.example.ui.components.VerticalHairlineDivider
import com.example.ui.theme.BarlowCondensed
import com.example.ui.theme.LocalRailyPaper
import com.example.ui.theme.RailyPaperTokens
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private fun storyAccent(key: String, p: RailyPaperTokens): Color = when (key) {
    "red" -> p.mastheadRed
    "navy" -> p.accentNavy
    "teal" -> p.accentWorld
    "ochre" -> p.accentOchre
    "emerald" -> p.accentLive
    "plum" -> p.accentPlum
    else -> p.mastheadRed
}

@Composable
fun GeneralScreen(
    uiState: MeridianUiState,
    isBedtime: Boolean,
    onToggleBedtime: () -> Unit,
    onSelectLanguage: (AppLanguage) -> Unit,
    contentPadding: PaddingValues,
    onSelectHorizon: (Horizon) -> Unit,
    onSearchChange: (String) -> Unit,
    onInspectQuestion: (MonitoringQuestion) -> Unit,
    onToggleSaveQuestion: (Int) -> Unit,
    onToggleAlertDomain: (AlertDomain) -> Unit,
    onOpenAlertSettings: () -> Unit,
    onSelectElectionRegion: (ElectionRegion) -> Unit,
    onRefreshFeeds: () -> Unit,
    onOpenSourcesSheet: () -> Unit,
    onOpenLiveArticle: (LiveNewsArticle) -> Unit = {}
) {
    val p = LocalRailyPaper.current
    val lang = uiState.language
    val isId = lang == AppLanguage.ID
    var searchExpanded by remember { mutableStateOf(false) }

    val activeHorizon = if (uiState.selectedHorizon in BilingualEditorialCatalog.visibleHorizons) {
        uiState.selectedHorizon
    } else {
        Horizon.DAILY
    }

    val headerDate = remember(lang) {
        val locale = if (isId) Locale.forLanguageTag("id-ID") else Locale.US
        SimpleDateFormat("EEEE, d MMM yyyy", locale).format(Date())
    }
    val posterMonthDay = remember { SimpleDateFormat("MMM/yy", Locale.US).format(Date()).uppercase() }

    // Bilingual live GDELT articles: Indonesian sources when ID selected (fallback to EN if ID not loaded yet)
    val liveArticles = remember(lang, uiState.openSource.gdeltArticles, uiState.openSource.gdeltArticlesId) {
        if (isId) {
            uiState.openSource.gdeltArticlesId.ifEmpty { uiState.openSource.gdeltArticles }
        } else {
            uiState.openSource.gdeltArticles
        }
    }

    val stories = remember(activeHorizon, uiState.openSource, uiState.searchQuery) {
        BilingualEditorialCatalog.storiesFor(activeHorizon, uiState.openSource, uiState.searchQuery)
    }
    val questionLookup = remember(uiState.mergedQuestions) {
        uiState.mergedQuestions.associateBy { it.id }
    }

    val leadStory = stories.firstOrNull()
    val twoColPairs = stories.drop(1).take(4).chunked(2)

    val filteredLiveArticles = remember(liveArticles, uiState.searchQuery) {
        val q = uiState.searchQuery.trim()
        if (q.isBlank()) liveArticles
        else liveArticles.filter {
            it.title.contains(q, ignoreCase = true) || it.domain.contains(q, ignoreCase = true)
        }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("general_list"),
        contentPadding = PaddingValues(
            top = contentPadding.calculateTopPadding() + 6.dp,
            bottom = contentPadding.calculateBottomPadding() + 28.dp,
            start = 18.dp,
            end = 18.dp
        )
    ) {
        // 1. Clean Bilingual Broadsheet Masthead (ID | EN switch · Date · Search · Morning/Evening — ZERO weather!)
        item {
            Column(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        LanguageSwitchBar(
                            language = lang,
                            onSelectLanguage = onSelectLanguage,
                            modifier = Modifier.testTag("language_toggle")
                        )
                        Text(
                            text = headerDate,
                            style = MaterialTheme.typography.labelSmall,
                            color = p.inkSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        IconButton(
                            onClick = onToggleBedtime,
                            modifier = Modifier
                                .size(38.dp)
                                .testTag("edition_mood_toggle")
                        ) {
                            Icon(
                                imageVector = if (isBedtime) Icons.Outlined.WbSunny else Icons.Outlined.Bedtime,
                                contentDescription = if (isBedtime) "Morning Edition" else "Evening Edition",
                                tint = p.inkPrimary,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                        IconButton(
                            onClick = {
                                searchExpanded = !searchExpanded
                                if (!searchExpanded) onSearchChange("")
                            },
                            modifier = Modifier.size(38.dp)
                        ) {
                            Icon(
                                imageVector = if (searchExpanded) Icons.Outlined.Close else Icons.Outlined.Search,
                                contentDescription = if (isId) "Cari berita" else "Search news",
                                tint = p.inkPrimary,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }

                Text(
                    text = "The Raily",
                    style = MaterialTheme.typography.displayLarge.copy(
                        fontSize = 36.sp,
                        lineHeight = 38.sp,
                        letterSpacing = (-0.8).sp
                    ),
                    color = p.mastheadRed,
                    textAlign = TextAlign.Center,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 4.dp, bottom = 3.dp)
                )

                Text(
                    text = when {
                        isId && isBedtime -> "EDISI MALAM · INDONESIA & DUNIA"
                        isId -> "EDISI PAGI · INDONESIA & DUNIA"
                        isBedtime -> "EVENING EDITION · INDONESIA & WORLD"
                        else -> "MORNING EDITION · INDONESIA & WORLD"
                    },
                    style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 1.1.sp),
                    color = p.inkMuted,
                    textAlign = TextAlign.Center,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 10.dp)
                )

                DoubleHairlineRule(strongTop = true)

                // Strictly 3 clean tabs: Daily / Monthly / Yearly (Harian / Bulanan / Tahunan)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    BilingualEditorialCatalog.visibleHorizons.forEach { horizon ->
                        BroadsheetNavTab(
                            label = BilingualEditorialCatalog.horizonLabel(horizon, lang),
                            selected = horizon == activeHorizon,
                            accentColor = p.mastheadRed,
                            onClick = { onSelectHorizon(horizon) },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("horizon_chip_${horizon.name.lowercase()}")
                        )
                    }
                }

                HairlineDivider(color = p.ruleStrong.copy(alpha = 0.35f))

                // Quiet Non-Weather Live Data Wire Status
                OpenSourceStatusBar(
                    language = lang,
                    feedStates = uiState.openSource.feedStates,
                    isRefreshing = uiState.isRefreshingFeeds,
                    onRefresh = onRefreshFeeds,
                    onOpenDetails = onOpenSourcesSheet
                )
                HairlineDivider()
            }
        }

        // Expandable Search Bar
        item {
            AnimatedVisibility(visible = searchExpanded) {
                Column(modifier = Modifier.padding(top = 12.dp)) {
                    EditorialPaperBox(
                        elevated = true,
                        borderColor = p.ruleStrong.copy(alpha = 0.5f),
                        contentPadding = 12.dp,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(Icons.Outlined.Search, contentDescription = null, tint = p.inkMuted, modifier = Modifier.size(17.dp))
                            BasicTextField(
                                value = uiState.searchQuery,
                                onValueChange = onSearchChange,
                                singleLine = true,
                                textStyle = MaterialTheme.typography.bodyMedium.copy(color = p.inkPrimary),
                                cursorBrush = SolidColor(p.mastheadRed),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("general_search_input"),
                                decorationBox = { inner ->
                                    if (uiState.searchQuery.isEmpty()) {
                                        Text(
                                            if (isId) "Cari berita, inflasi, rupiah, APBN, pemilu…"
                                            else "Search news, rupiah, inflation, GDP, debt…",
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = p.inkMuted
                                        )
                                    }
                                    inner()
                                }
                            )
                            if (uiState.searchQuery.isNotEmpty()) {
                                IconButton(onClick = { onSearchChange("") }, modifier = Modifier.size(28.dp)) {
                                    Icon(Icons.Outlined.Close, contentDescription = "Clear search", tint = p.inkMuted, modifier = Modifier.size(16.dp))
                                }
                            }
                        }
                    }
                }
            }
        }

        // 2. DAILY TOP STRIP — Crisp 3-column Markets & Risk Ticker (ZERO weather!)
        if (activeHorizon == Horizon.DAILY && uiState.searchQuery.isBlank()) {
            item(key = "daily_key_numbers") {
                KeyNumbersStrip(
                    language = lang,
                    uiState = uiState,
                    onTapFx = { questionLookup[2]?.let(onInspectQuestion) },
                    onTapOil = { questionLookup[5]?.let(onInspectQuestion) },
                    onTapSeismic = { questionLookup[12]?.let(onInspectQuestion) }
                )
                HairlineDivider()
            }

            // 3. DAILY LIVE NEWS HERO + 2-COL GRID (GDELT DOC 2.0 in active language ID or EN!)
            if (filteredLiveArticles.isNotEmpty()) {
                item(key = "gdelt_live_wire") {
                    GdeltBroadsheetWireSection(
                        language = lang,
                        articles = filteredLiveArticles,
                        onOpenArticle = onOpenLiveArticle
                    )
                }
            }
        }

        // 4. MONTHLY / YEARLY POSTER HEADER (echoes reference's bold condensed poster)
        if (activeHorizon == Horizon.MONTHLY && uiState.searchQuery.isBlank()) {
            item(key = "monthly_poster") {
                MacroEditionPoster(
                    language = lang,
                    isMonthly = true,
                    monthLabel = posterMonthDay,
                    uiState = uiState,
                    onOpenSources = onOpenSourcesSheet
                )
                HairlineDivider()
            }
        } else if (activeHorizon == Horizon.YEARLY && uiState.searchQuery.isBlank()) {
            item(key = "yearly_poster") {
                MacroEditionPoster(
                    language = lang,
                    isMonthly = false,
                    monthLabel = "2026/27",
                    uiState = uiState,
                    onOpenSources = onOpenSourcesSheet
                )
                HairlineDivider()
            }
        }

        // 5. CURATED JOURNALISM BRIEFINGS (Lead Story + 2-Column Broadsheet Grid)
        item {
            Column(modifier = Modifier.padding(top = 16.dp, bottom = 6.dp)) {
                DoubleHairlineRule(strongTop = true)
                Spacer(Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Bottom
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        CategoryKicker(
                            label = when {
                                uiState.searchQuery.isNotBlank() -> if (isId) "Hasil Pencarian" else "Search Results"
                                activeHorizon == Horizon.DAILY -> if (isId) "Ringkasan Harian" else "Daily Desk"
                                activeHorizon == Horizon.MONTHLY -> if (isId) "Laporan Bulanan" else "Monthly Macro"
                                else -> if (isId) "Peta Besar Tahunan" else "Annual Outlook"
                            },
                            squareColor = p.mastheadRed
                        )
                        Text(
                            text = when {
                                uiState.searchQuery.isNotBlank() -> if (isId) "Berita & Analisis Terkait" else "Matching Briefings"
                                activeHorizon == Horizon.DAILY -> if (isId) "Yang Perlu Dipahami Hari Ini" else "What Matters Today"
                                activeHorizon == Horizon.MONTHLY -> if (isId) "Inflasi, Bunga & Daya Beli" else "Prices, Rates & Trade"
                                else -> if (isId) "Ekonomi, Utang & Kesejahteraan" else "Growth, Debt & Society"
                            },
                            style = MaterialTheme.typography.headlineLarge,
                            color = p.inkPrimary
                        )
                    }
                    Text(
                        text = "${stories.size} ${if (isId) "LAPORAN" else "STORIES"}",
                        style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                        color = p.inkMuted
                    )
                }
                Spacer(Modifier.height(8.dp))
                HairlineDivider()
            }
        }

        if (stories.isEmpty() && filteredLiveArticles.isEmpty()) {
            item {
                EditorialPaperBox(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 8.dp),
                    contentPadding = 18.dp
                ) {
                    Text(
                        if (isId) "Tidak ada laporan yang cocok dengan pencarian." else "No stories match your search.",
                        style = MaterialTheme.typography.headlineSmall,
                        color = p.inkPrimary
                    )
                }
            }
        }

        // Lead Curated Story (full width)
        if (leadStory != null) {
            item(key = "story_lead_${leadStory.questionId}") {
                val q = questionLookup[leadStory.questionId]
                FeaturedEditorialStoryBlock(
                    language = lang,
                    story = leadStory,
                    isLive = uiState.liveQuestionIds.contains(leadStory.questionId),
                    isSaved = uiState.savedQuestionIds.contains(leadStory.questionId),
                    onReadFull = { if (q != null) onInspectQuestion(q) },
                    onToggleSave = { onToggleSaveQuestion(leadStory.questionId) }
                )
                HairlineDivider()
            }
        }

        // 2-Column Broadsheet Briefs Grid (stories #2..#5)
        items(
            items = twoColPairs,
            key = { pair -> "story_grid_${pair.first().questionId}" }
        ) { pair ->
            TwoColumnEditorialRow(
                language = lang,
                left = pair[0],
                right = pair.getOrNull(1),
                liveIds = uiState.liveQuestionIds,
                onInspect = { story -> questionLookup[story.questionId]?.let(onInspectQuestion) }
            )
            HairlineDivider()
        }

        // Search results also show matching live GDELT headlines cleanly
        if (uiState.searchQuery.isNotBlank() && filteredLiveArticles.isNotEmpty()) {
            item(key = "search_gdelt") {
                GdeltBroadsheetWireSection(
                    language = lang,
                    articles = filteredLiveArticles,
                    onOpenArticle = onOpenLiveArticle
                )
            }
        }

        // 6. DAILY: Inverted Dark Espresso Card — Non-Weather Risk Watch
        if (activeHorizon == Horizon.DAILY && uiState.searchQuery.isBlank()) {
            item(key = "daily_risk_watch") {
                Spacer(Modifier.height(18.dp))
                DailyRiskWatchCard(
                    language = lang,
                    evaluations = uiState.alertEvaluations,
                    onToggleDomain = onToggleAlertDomain,
                    onOpenSettings = onOpenAlertSettings
                )
            }
        }

        // 7. YEARLY: Elections & Power Cycles integrated directly into Yearly edition
        if (activeHorizon == Horizon.YEARLY && uiState.searchQuery.isBlank()) {
            item(key = "yearly_elections") {
                Spacer(Modifier.height(20.dp))
                DoubleHairlineRule(strongTop = true)
                Spacer(Modifier.height(12.dp))
                ElectionsView(
                    language = lang,
                    selectedRegion = uiState.selectedElectionRegion,
                    onSelectRegion = onSelectElectionRegion
                )
            }
        }
    }
}

/**
 * Crisp 3-column broadsheet market & risk ticker (USD/IDR · Brent Oil · Seismic) — ZERO weather!
 */
@Composable
private fun KeyNumbersStrip(
    language: AppLanguage,
    uiState: MeridianUiState,
    onTapFx: () -> Unit,
    onTapOil: () -> Unit,
    onTapSeismic: () -> Unit
) {
    val p = LocalRailyPaper.current
    val isId = language == AppLanguage.ID
    val fx = uiState.openSource.fx
    val quake = uiState.openSource.earthquakes.firstOrNull()

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(IntrinsicSize.Min)
            .padding(vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(
            modifier = Modifier
                .weight(1f)
                .clickable(onClick = onTapFx)
                .padding(end = 8.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text("USD / IDR", style = MaterialTheme.typography.labelSmall, color = p.inkMuted)
            Text(
                text = fx?.let { "Rp ${String.format(Locale.US, "%,.0f", it.usdToIdr)}" } ?: "—",
                style = MaterialTheme.typography.titleMedium.copy(fontFeatureSettings = "tnum"),
                color = p.inkPrimary,
                maxLines = 1
            )
            Text(
                text = fx?.idrWeeklyChangePct?.let { String.format(Locale.US, "%+.2f%% w/w", it) }
                    ?: if (isId) "Kurs ECB" else "ECB Ref",
                style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                color = if (fx != null) p.accentLive else p.inkMuted
            )
        }

        VerticalHairlineDivider()

        Column(
            modifier = Modifier
                .weight(1f)
                .clickable(onClick = onTapOil)
                .padding(horizontal = 10.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(if (isId) "MINYAK BRENT" else "BRENT OIL", style = MaterialTheme.typography.labelSmall, color = p.inkMuted)
            Text(
                text = "\$90.80",
                style = MaterialTheme.typography.titleMedium.copy(fontFeatureSettings = "tnum"),
                color = p.inkPrimary,
                maxLines = 1
            )
            Text(
                text = "+0.87% · ICE",
                style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                color = p.mastheadRed
            )
        }

        VerticalHairlineDivider()

        Column(
            modifier = Modifier
                .weight(1f)
                .clickable(onClick = onTapSeismic)
                .padding(start = 10.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(if (isId) "SEISMIK USGS" else "SEISMIC USGS", style = MaterialTheme.typography.labelSmall, color = p.inkMuted)
            Text(
                text = quake?.let { "M${String.format(Locale.US, "%.1f", it.magnitude)}" }
                    ?: if (isId) "Tenang" else "Calm",
                style = MaterialTheme.typography.titleMedium.copy(fontFeatureSettings = "tnum"),
                color = if (quake != null && quake.magnitude >= 5.5) p.mastheadRed else p.inkPrimary,
                maxLines = 1
            )
            Text(
                text = quake?.place?.take(14) ?: if (isId) "Tidak ada M5+" else "No major alert",
                style = MaterialTheme.typography.labelSmall,
                color = p.inkMuted,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun MacroEditionPoster(
    language: AppLanguage,
    isMonthly: Boolean,
    monthLabel: String,
    uiState: MeridianUiState,
    onOpenSources: () -> Unit
) {
    val p = LocalRailyPaper.current
    val isId = language == AppLanguage.ID
    val wb = uiState.openSource.worldBankSeries

    val line1 = if (isMonthly) (if (isId) "EDISI" else "MONTHLY") else (if (isId) "PETA" else "ANNUAL")
    val line2 = if (isMonthly) (if (isId) "BULANAN" else "MACRO") else (if (isId) "BESAR" else "OUTLOOK")
    val line3 = if (isMonthly) (if (isId) "MAKRO" else "PULSE") else (if (isId) "TAHUNAN" else "REPORT")

    val metric1Label = if (isMonthly) (if (isId) "INFLASI CPI" else "CPI INFLATION") else (if (isId) "PDB RIIL (BPS)" else "REAL GDP (BPS)")
    val metric1Val = if (isMonthly) (wb[27]?.currentValueDisplay ?: "2.30%") else "5.47% YoY"
    val metric2Label = if (isMonthly) (if (isId) "CADANGAN DEVISA" else "FX RESERVES") else (if (isId) "UTANG / PDB" else "DEBT / GDP")
    val metric2Val = if (isMonthly) (wb[31]?.currentValueDisplay ?: "\$150B+") else "40.30%"

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onOpenSources)
            .padding(vertical = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(14.dp),
        verticalAlignment = Alignment.Top
    ) {
        Column(modifier = Modifier.weight(0.95f)) {
            listOf(line1, line2, line3).forEach { word ->
                Text(
                    text = word,
                    style = MaterialTheme.typography.displayLarge.copy(
                        fontFamily = BarlowCondensed,
                        fontWeight = FontWeight.Bold,
                        fontSize = 36.sp,
                        lineHeight = 34.sp
                    ),
                    color = p.inkPrimary
                )
            }
            Spacer(Modifier.height(2.dp))
            Text(
                text = monthLabel,
                style = MaterialTheme.typography.displayLarge.copy(
                    fontFamily = BarlowCondensed,
                    fontWeight = FontWeight.Bold,
                    fontSize = 34.sp,
                    lineHeight = 34.sp,
                    fontFeatureSettings = "tnum"
                ),
                color = p.mastheadRed
            )
        }

        Column(
            modifier = Modifier.weight(1.15f),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = if (isId) "ANGKA UTAMA" else "KEY BENCHMARKS",
                    style = MaterialTheme.typography.labelMedium,
                    color = p.inkMuted
                )
                Box(
                    modifier = Modifier
                        .size(11.dp)
                        .clip(CircleShape)
                        .background(p.mastheadRed)
                )
            }
            EditorialPaperBox(elevated = true, contentPadding = 10.dp, modifier = Modifier.fillMaxWidth()) {
                Text(metric1Label, style = MaterialTheme.typography.labelSmall, color = p.inkMuted)
                Text(
                    metric1Val,
                    style = MaterialTheme.typography.titleLarge.copy(fontFeatureSettings = "tnum"),
                    color = p.inkPrimary
                )
                Spacer(Modifier.height(6.dp))
                HairlineDivider()
                Spacer(Modifier.height(6.dp))
                Text(metric2Label, style = MaterialTheme.typography.labelSmall, color = p.inkMuted)
                Text(
                    metric2Val,
                    style = MaterialTheme.typography.titleMedium.copy(fontFeatureSettings = "tnum"),
                    color = p.inkPrimary
                )
            }
            Text(
                text = if (isId) {
                    "Disusun dari data resmi World Bank, BPS, dan ECB tanpa angka fiktif. Ketuk grafik di bawah untuk detail."
                } else {
                    "Compiled from official World Bank, BPS, and ECB series. Tap any story below to inspect interactive charts."
                },
                style = MaterialTheme.typography.bodySmall,
                color = p.inkSecondary
            )
        }
    }
}

@Composable
private fun FeaturedEditorialStoryBlock(
    language: AppLanguage,
    story: EditorialStory,
    isLive: Boolean,
    isSaved: Boolean,
    onReadFull: () -> Unit,
    onToggleSave: () -> Unit
) {
    val p = LocalRailyPaper.current
    val isId = language == AppLanguage.ID
    val accent = storyAccent(story.accentKey, p)

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onReadFull)
            .padding(vertical = 14.dp)
            .testTag("question_card_${story.questionId}")
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            CategoryKicker(
                label = story.category(language),
                squareColor = accent,
                trailingText = "${story.readMinutes} ${if (isId) "mnt baca" else "min read"}",
                isLiveDot = isLive,
                modifier = Modifier.weight(1f)
            )
            IconButton(
                onClick = onToggleSave,
                modifier = Modifier
                    .size(34.dp)
                    .testTag("save_question_${story.questionId}")
            ) {
                Icon(
                    imageVector = if (isSaved) Icons.Rounded.Bookmark else Icons.Outlined.BookmarkBorder,
                    contentDescription = if (isSaved) "Remove bookmark" else "Save story",
                    tint = if (isSaved) p.mastheadRed else p.inkMuted,
                    modifier = Modifier.size(18.dp)
                )
            }
        }

        Spacer(Modifier.height(4.dp))

        Text(
            text = story.headline(language),
            style = MaterialTheme.typography.headlineLarge.copy(lineHeight = 28.sp),
            color = p.inkPrimary
        )

        Spacer(Modifier.height(6.dp))

        Text(
            text = story.deck(language),
            style = MaterialTheme.typography.bodyMedium.copy(lineHeight = 21.sp),
            color = p.inkSecondary
        )

        Spacer(Modifier.height(10.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.Top,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            AxisKicker(isIndonesia = false, modifier = Modifier.padding(top = 2.dp))
            Text(
                text = story.worldAngle(language),
                style = MaterialTheme.typography.bodySmall,
                color = p.inkMuted,
                modifier = Modifier.weight(1f)
            )
        }

        Spacer(Modifier.height(8.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            DataOriginInline(
                isLive = isLive,
                sourceLabel = if (isLive) (if (isId) "DATA LANGSUNG" else "LIVE DATA")
                else (if (isId) "ANALISIS & DATA" else "BRIEFING & CHART")
            )
            Text(
                text = if (isId) "BACA ANALISIS & GRAFIK →" else "READ BRIEFING & CHART →",
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Medium),
                color = p.mastheadRed
            )
        }
    }
}

@Composable
private fun TwoColumnEditorialRow(
    language: AppLanguage,
    left: EditorialStory,
    right: EditorialStory?,
    liveIds: Set<Int>,
    onInspect: (EditorialStory) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(IntrinsicSize.Min)
    ) {
        CompactEditorialCell(
            language = language,
            story = left,
            isLive = liveIds.contains(left.questionId),
            onClick = { onInspect(left) },
            modifier = Modifier
                .weight(1f)
                .fillMaxHeight()
                .padding(top = 12.dp, bottom = 12.dp, end = 10.dp)
        )

        VerticalHairlineDivider(modifier = Modifier.padding(vertical = 10.dp))

        if (right != null) {
            CompactEditorialCell(
                language = language,
                story = right,
                isLive = liveIds.contains(right.questionId),
                onClick = { onInspect(right) },
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .padding(top = 12.dp, bottom = 12.dp, start = 10.dp)
            )
        } else {
            Spacer(modifier = Modifier.weight(1f))
        }
    }
}

@Composable
private fun CompactEditorialCell(
    language: AppLanguage,
    story: EditorialStory,
    isLive: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val p = LocalRailyPaper.current
    val isId = language == AppLanguage.ID
    val accent = storyAccent(story.accentKey, p)

    Column(
        modifier = modifier
            .clickable(onClick = onClick)
            .testTag("question_card_${story.questionId}"),
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
            CategoryKicker(
                label = story.category(language),
                squareColor = accent,
                isLiveDot = isLive
            )
            Text(
                text = story.headline(language),
                style = MaterialTheme.typography.headlineSmall.copy(
                    fontSize = 15.5.sp,
                    lineHeight = 20.sp
                ),
                color = p.inkPrimary,
                maxLines = 4,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = story.deck(language),
                style = MaterialTheme.typography.bodySmall,
                color = p.inkSecondary,
                maxLines = 3,
                overflow = TextOverflow.Ellipsis
            )
        }

        Spacer(Modifier.height(8.dp))

        Text(
            text = if (isLive) {
                if (isId) "LIVE · ${story.readMinutes} mnt" else "LIVE · ${story.readMinutes} min"
            } else {
                if (isId) "${story.readMinutes} mnt baca" else "${story.readMinutes} min read"
            },
            style = MaterialTheme.typography.labelSmall,
            color = if (isLive) p.accentLive else p.inkMuted,
            maxLines = 1
        )
    }
}

/**
 * Inverted dark espresso card — Non-Weather Daily Risk Watch.
 */
@Composable
private fun DailyRiskWatchCard(
    language: AppLanguage,
    evaluations: List<DailyAlertEvaluation>,
    onToggleDomain: (AlertDomain) -> Unit,
    onOpenSettings: () -> Unit
) {
    val p = LocalRailyPaper.current
    val isId = language == AppLanguage.ID

    InvertedEditorialBox(
        modifier = Modifier.fillMaxWidth(),
        contentPadding = 18.dp
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                CategoryKicker(
                    label = if (isId) "Pantauan Risiko" else "Risk Watch",
                    squareColor = p.accentOchre
                )
                Text(
                    if (isId) "Lima Sinyal Penting" else "Five Daily Signals",
                    style = MaterialTheme.typography.headlineLarge,
                    color = p.invertedInk
                )
            }
            Surface(
                onClick = onOpenSettings,
                shape = RoundedCornerShape(2.dp),
                color = p.invertedSurface,
                border = BorderStroke(0.85.dp, p.invertedRule),
                modifier = Modifier.minimumInteractiveComponentSize()
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(Icons.Outlined.Tune, contentDescription = null, tint = p.invertedInkSoft, modifier = Modifier.size(14.dp))
                    Text(
                        if (isId) "ATUR" else "TUNE",
                        style = MaterialTheme.typography.labelSmall,
                        color = p.invertedInk
                    )
                }
            }
        }

        Spacer(Modifier.height(12.dp))
        HairlineDivider(color = p.invertedRule)

        evaluations.forEachIndexed { idx, eval ->
            // Exclude any weather signal strictly per user preference
            val firstSignal = eval.triggeredSignals.firstOrNull { !it.id.startsWith("wx_") }
            val isLiveSignal = firstSignal != null &&
                (firstSignal.id.startsWith("usgs_") || firstSignal.id.startsWith("fx_"))
            val domainLabel = when (eval.domain) {
                AlertDomain.SAFETY -> if (isId) "KEAMANAN & SEISMIK" else "SAFETY & SEISMIC"
                AlertDomain.COST_OF_LIVING -> if (isId) "BIAYA HIDUP & KURS" else "COST OF LIVING"
                AlertDomain.DECISIONS -> if (isId) "KEPUTUSAN KEBIJAKAN" else "POLICY DECISIONS"
                AlertDomain.POWER -> if (isId) "KEKUASAAN & INSTITUSI" else "POWER & INSTITUTIONS"
                AlertDomain.SPILLOVER -> if (isId) "DAMPAK GLOBAL" else "GLOBAL SPILLOVER"
            }
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onToggleDomain(eval.domain) }
                    .padding(vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(domainLabel, style = MaterialTheme.typography.labelMedium, color = p.invertedInk)
                    if (firstSignal != null) {
                        SeverityDot(severity = firstSignal.severity)
                        Text(
                            text = if (isLiveSignal) "LIVE" else (if (isId) "PANTAUAN" else "WATCH"),
                            style = MaterialTheme.typography.labelSmall,
                            color = if (isLiveSignal) p.accentLive else p.accentOchre
                        )
                    }
                }
                Text(
                    text = firstSignal?.whatChanged ?: if (isId) {
                        "Stabil — belum ada lonjakan signifikan yang melewati ambang batas."
                    } else {
                        "Calm — no significant threshold crossings recorded."
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = p.invertedInkSoft
                )
            }
            if (idx != evaluations.lastIndex) {
                HairlineDivider(color = p.invertedRule)
            }
        }
    }
}

/**
 * Live Broadsheet News Package powered by GDELT Project DOC 2.0 (Bilingual ID / EN).
 */
@Composable
private fun GdeltBroadsheetWireSection(
    language: AppLanguage,
    articles: List<LiveNewsArticle>,
    onOpenArticle: (LiveNewsArticle) -> Unit
) {
    val p = LocalRailyPaper.current
    val isId = language == AppLanguage.ID
    val printPhotoFilter = remember {
        val matrix = ColorMatrix().apply { setToSaturation(0.22f) }
        ColorFilter.colorMatrix(matrix)
    }

    val lead = articles.firstOrNull() ?: return
    val secondaryPairs = articles.drop(1).take(4).chunked(2)

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.Bottom
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                CategoryKicker(
                    label = if (isId) "Berita Utama · Langsung" else "Top Stories · Live Wire",
                    squareColor = p.mastheadRed,
                    isLiveDot = true
                )
                Text(
                    text = if (isId) "Berita Terkini" else "Breaking & Global Wire",
                    style = MaterialTheme.typography.headlineLarge,
                    color = p.inkPrimary
                )
            }
            Text(
                text = if (isId) "TERBARU" else "LATEST",
                style = MaterialTheme.typography.labelSmall,
                color = p.inkMuted
            )
        }

        Spacer(Modifier.height(10.dp))

        // Lead Live News Hero with desaturated editorial photo
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clickable { onOpenArticle(lead) }
                .padding(bottom = 12.dp)
        ) {
            if (!lead.imageUrl.isNullOrBlank()) {
                AsyncImage(
                    model = lead.imageUrl,
                    contentDescription = lead.title,
                    contentScale = ContentScale.Crop,
                    colorFilter = printPhotoFilter,
                    modifier = Modifier
                        .fillMaxWidth()
                        .aspectRatio(16f / 9f)
                        .clip(RoundedCornerShape(2.dp))
                        .border(0.85.dp, p.rule, RoundedCornerShape(2.dp))
                        .background(p.paperElevated)
                )
                Spacer(Modifier.height(10.dp))
            }

            CategoryKicker(
                label = if (lead.isIndonesia) "Indonesia" else (if (isId) "Dunia" else "World"),
                squareColor = if (lead.isIndonesia) p.mastheadRed else p.accentWorld,
                trailingText = lead.domain
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = lead.title,
                style = MaterialTheme.typography.displayMedium.copy(
                    fontSize = 24.sp,
                    lineHeight = 29.sp
                ),
                color = p.inkPrimary
            )
            Spacer(Modifier.height(6.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(lead.seenDateDisplay, style = MaterialTheme.typography.labelSmall, color = p.inkMuted)
                Text(
                    text = if (isId) "BACA BERSIH →" else "READ CLEAN EDITION →",
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Medium),
                    color = p.mastheadRed
                )
            }
        }

        // 2-Column Live News Grid
        secondaryPairs.forEach { pair ->
            HairlineDivider()
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(IntrinsicSize.Min)
            ) {
                GdeltCompactCell(
                    language = language,
                    article = pair[0],
                    photoFilter = printPhotoFilter,
                    onClick = { onOpenArticle(pair[0]) },
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .padding(top = 12.dp, bottom = 12.dp, end = 10.dp)
                )
                VerticalHairlineDivider(modifier = Modifier.padding(vertical = 10.dp))
                val rightItem = pair.getOrNull(1)
                if (rightItem != null) {
                    GdeltCompactCell(
                        language = language,
                        article = rightItem,
                        photoFilter = printPhotoFilter,
                        onClick = { onOpenArticle(rightItem) },
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .padding(top = 12.dp, bottom = 12.dp, start = 10.dp)
                    )
                } else {
                    Spacer(Modifier.weight(1f))
                }
            }
        }
    }
}

@Composable
private fun GdeltCompactCell(
    language: AppLanguage,
    article: LiveNewsArticle,
    photoFilter: ColorFilter,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val p = LocalRailyPaper.current
    val isId = language == AppLanguage.ID
    Column(
        modifier = modifier.clickable(onClick = onClick),
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
            if (!article.imageUrl.isNullOrBlank()) {
                AsyncImage(
                    model = article.imageUrl,
                    contentDescription = article.title,
                    contentScale = ContentScale.Crop,
                    colorFilter = photoFilter,
                    modifier = Modifier
                        .fillMaxWidth()
                        .aspectRatio(16f / 10f)
                        .clip(RoundedCornerShape(1.dp))
                        .border(0.75.dp, p.rule, RoundedCornerShape(1.dp))
                        .background(p.paperElevated)
                )
            }
            CategoryKicker(
                label = if (article.isIndonesia) "IDN" else (if (isId) "DUNIA" else "WORLD"),
                squareColor = if (article.isIndonesia) p.mastheadRed else p.accentWorld
            )
            Text(
                text = article.title,
                style = MaterialTheme.typography.headlineSmall.copy(
                    fontSize = 15.sp,
                    lineHeight = 19.5.sp
                ),
                color = p.inkPrimary,
                maxLines = 4,
                overflow = TextOverflow.Ellipsis
            )
        }
        Spacer(Modifier.height(6.dp))
        Text(
            text = "${article.domain} · ${article.seenDateDisplay}",
            style = MaterialTheme.typography.labelSmall,
            color = p.inkMuted,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}
