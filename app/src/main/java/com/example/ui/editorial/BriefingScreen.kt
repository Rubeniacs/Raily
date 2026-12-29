package com.example.ui.editorial

import androidx.compose.animation.AnimatedVisibility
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
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.OpenInNew
import androidx.compose.material.icons.outlined.Bedtime
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.PlayCircle
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.WbSunny
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.data.remote.FeedSourceId
import com.example.data.remote.FeedStatus
import com.example.data.remote.LiveNewsArticle
import com.example.domain.AppLanguage
import com.example.domain.BriefingEnvironment
import com.example.domain.CadenceFilter
import com.example.domain.EditionCycle
import com.example.domain.EditorialArticle
import com.example.domain.EditorialVideoBriefing
import com.example.domain.ObservationSeries
import com.example.domain.ObservationStatus
import com.example.ui.MeridianUiState
import com.example.ui.components.BroadsheetNavTab
import com.example.ui.components.CategoryKicker
import com.example.ui.components.DoubleHairlineRule
import com.example.ui.components.EditorialDropCapText
import com.example.ui.components.EditorialFilterChip
import com.example.ui.components.EditorialFolioBand
import com.example.ui.components.EditorialIndexNumber
import com.example.ui.components.EditorialStamp
import com.example.ui.components.FullBleedInkBand
import com.example.ui.components.HairlineDivider
import com.example.ui.components.LanguageSwitchBar
import com.example.ui.components.OpenSourceStatusBar
import com.example.ui.components.VerifiedSeriesChartCard
import com.example.ui.components.VerticalHairlineDivider
import com.example.ui.theme.LocalRailyPaper
import com.example.ui.theme.NewsreaderSerif
import com.example.ui.theme.RailyPaperTokens
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

private fun accentColorFor(key: String, p: RailyPaperTokens): Color = when (key) {
    "red" -> p.mastheadRed
    "navy" -> p.accentNavy
    "teal" -> p.accentWorld
    "ochre" -> p.accentOchre
    "emerald" -> p.accentLive
    "plum" -> p.accentPlum
    else -> p.mastheadRed
}

/**
 * Primary Destination 1: BRIEFING
 * True editorial broadsheet layout — zero card-stack UI.
 * Alternates full-bleed tinted folio masthead, full-bleed editorial photography lead with drop-cap,
 * hairline-divided 2-column print spreads, tinted numbered dispatch bands, open Vico charts,
 * and full-bleed deep espresso ink feature spreads directly on textured archival newsprint.
 */
@Composable
fun BriefingScreen(
    state: MeridianUiState,
    isBedtime: Boolean,
    onToggleBedtime: () -> Unit,
    onSelectLanguage: (AppLanguage) -> Unit,
    contentPadding: PaddingValues,
    onSelectEnvironment: (BriefingEnvironment) -> Unit,
    onToggleCadence: (CadenceFilter) -> Unit,
    onSearchChange: (String) -> Unit,
    onOpenEditorialArticle: (EditorialArticle) -> Unit,
    onToggleSaveEditorial: (String) -> Unit,
    onOpenLiveArticle: (LiveNewsArticle) -> Unit,
    onRefreshFeeds: () -> Unit,
    onOpenSourcesSheet: () -> Unit
) {
    val p = LocalRailyPaper.current
    val lang = state.language
    val isId = lang == AppLanguage.ID
    var searchExpanded by remember { mutableStateOf(false) }

    val currentCycle = remember {
        val hour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
        when {
            hour in 6..13 -> EditionCycle.MORNING_06
            hour in 14..21 -> EditionCycle.AFTERNOON_14
            else -> EditionCycle.EVENING_22
        }
    }
    val nextCycleTime = when (currentCycle) {
        EditionCycle.MORNING_06 -> "14:00 WIB"
        EditionCycle.AFTERNOON_14 -> "22:00 WIB"
        EditionCycle.EVENING_22 -> "06:00 WIB"
    }

    val headerDate = remember(lang) {
        val locale = if (isId) Locale.forLanguageTag("id-ID") else Locale.US
        SimpleDateFormat("EEEE, d MMM yyyy", locale).format(Date())
    }

    val liveEnvArticles = remember(
        state.openSource.liveGeneralArticles,
        state.openSource.livePersonalArticles,
        state.briefingEnvironment,
        lang
    ) {
        val raw = if (state.briefingEnvironment == BriefingEnvironment.GENERAL) {
            state.openSource.liveGeneralArticles
        } else {
            state.openSource.livePersonalArticles
        }
        val preferredTag = if (isId) "id" else "en"
        val preferred = raw.filter { it.languageTag == preferredTag || it.languageTag == "both" }
        val secondary = raw.filter { it.languageTag != preferredTag && it.languageTag != "both" }
        preferred + secondary
    }

    val hasLiveArticles = liveEnvArticles.isNotEmpty()
    val liveFeedStatus = state.openSource.feedStates[FeedSourceId.LIVE_EDITORIAL]?.status ?: FeedStatus.IDLE
    val liveSyncTimeLabel = remember(state.openSource.liveEditionFetchedAtMillis) {
        state.openSource.liveEditionFetchedAtMillis?.let { ts ->
            SimpleDateFormat("HH:mm 'WIB'", Locale.forLanguageTag("id-ID")).format(Date(ts))
        }
    }

    val activeSourceArticles = liveEnvArticles

    val filteredArticles = remember(activeSourceArticles, state.briefingEnvironment, state.selectedCadence, state.searchQuery) {
        val q = state.searchQuery.trim()
        val envFiltered = activeSourceArticles.filter { article ->
            val envMatch = article.environment == state.briefingEnvironment
            val cadenceMatch = state.selectedCadence == null || article.cadence == state.selectedCadence
            val queryMatch = q.isBlank() ||
                article.headlineId.contains(q, ignoreCase = true) ||
                article.headlineEn.contains(q, ignoreCase = true) ||
                article.subheadlineId.contains(q, ignoreCase = true) ||
                article.institutionBadge.contains(q, ignoreCase = true) ||
                article.pillarId.contains(q, ignoreCase = true)
            envMatch && cadenceMatch && queryMatch
        }
        if (envFiltered.isEmpty() && state.selectedCadence != null && q.isBlank() && hasLiveArticles) {
            activeSourceArticles.filter { it.environment == state.briefingEnvironment }
        } else {
            envFiltered
        }
    }

    val totalReadMinutes = remember(filteredArticles) {
        filteredArticles.sumOf { it.readMinutes }.coerceAtLeast(3)
    }

    // Editorial print choreography (100% live open-source articles):
    // 1) Lead Full-Bleed Spread
    // 2) First 4 articles -> 2-column hairline print spread
    // 3) Next 4 articles -> Edge-to-edge tinted parchment Numbered Dispatch Band (01–04)
    // 4) Next 1 article -> Full-bleed Deep Espresso Ink Feature Spread
    // 5) Remaining articles -> Open typographic wire list on paper
    val leadArticle = filteredArticles.firstOrNull()
    val twoColPairs = filteredArticles.drop(1).take(4).chunked(2)
    val bandDispatches = filteredArticles.drop(5).take(4)
    val inkFeatureArticle = filteredArticles.drop(9).firstOrNull()
    val tailDispatches = filteredArticles.drop(10)

    val liveChartSeries: Pair<ObservationSeries, String>? = remember(state.openSource.fx, state.openSource.worldBankSeries, state.briefingEnvironment, isId) {
        val wbCpi = state.openSource.worldBankSeries[27]
        val wbGdp = state.openSource.worldBankSeries[39]
        val fx = state.openSource.fx
        when {
            state.briefingEnvironment == BriefingEnvironment.GENERAL && fx != null && fx.idr30DayPoints.size >= 2 -> {
                val series = ObservationSeries(
                    title = if (isId) "Kurs USD / IDR Harian (ECB)" else "Daily USD / IDR Exchange Rate (ECB)",
                    unit = "IDR",
                    referencePeriod = "${fx.idr30DayPoints.first().label} – ${fx.idr30DayPoints.last().label}",
                    publicationDate = "ECB ${fx.date}",
                    source = "Frankfurter API (ECB)",
                    status = ObservationStatus.OFFICIAL,
                    currentValueDisplay = String.format(Locale.US, "%,.0f", fx.usdToIdr),
                    previousValueDisplay = String.format(Locale.US, "%,.0f", fx.idr30DayPoints[fx.idr30DayPoints.lastIndex - 1].value),
                    baselineLabel = if (isId) "Kurs referensi resmi Bank Sentral Eropa (${fx.date})" else "Official ECB reference cross-rate (${fx.date})",
                    interpretation = if (isId) "Data nilai tukar live yang diambil langsung dari Frankfurter API (ECB)." else "Live official exchange rate series fetched from Frankfurter API (ECB).",
                    methodology = "ECB daily reference rates via api.frankfurter.app.",
                    points = fx.idr30DayPoints
                )
                series to "Frankfurter API (ECB), ${fx.date}"
            }
            wbCpi != null -> wbCpi to "World Bank Open Data v2 (${wbCpi.publicationDate})"
            wbGdp != null -> wbGdp to "World Bank Open Data v2 (${wbGdp.publicationDate})"
            else -> null
        }
    }

    val liveGdeltArticles = remember(lang, state.openSource.gdeltArticles, state.openSource.gdeltArticlesId) {
        if (isId) state.openSource.gdeltArticlesId.ifEmpty { state.openSource.gdeltArticles }
        else state.openSource.gdeltArticles
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("general_list"),
        contentPadding = PaddingValues(
            top = contentPadding.calculateTopPadding(),
            bottom = contentPadding.calculateBottomPadding() + 28.dp
        )
    ) {
        // 1. FULL-BLEED TINTED ARCHIVAL MASTHEAD
        item(key = "masthead") {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(p.paperElevated.copy(alpha = if (p.isDark) 0.72f else 0.65f))
            ) {
                // Top utility folio rail
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 6.dp),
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
                            text = headerDate.uppercase(),
                            style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 0.6.sp),
                            color = p.inkSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(
                            onClick = onToggleBedtime,
                            modifier = Modifier
                                .size(36.dp)
                                .testTag("edition_mood_toggle")
                        ) {
                            Icon(
                                imageVector = if (isBedtime) Icons.Outlined.WbSunny else Icons.Outlined.Bedtime,
                                contentDescription = "Toggle Morning/Evening paper",
                                tint = p.inkPrimary,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                        IconButton(
                            onClick = {
                                searchExpanded = !searchExpanded
                                if (!searchExpanded) onSearchChange("")
                            },
                            modifier = Modifier.size(36.dp)
                        ) {
                            Icon(
                                imageVector = if (searchExpanded) Icons.Outlined.Close else Icons.Outlined.Search,
                                contentDescription = "Search edition",
                                tint = p.inkPrimary,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }

                HairlineDivider(color = p.rule.copy(alpha = 0.7f))

                // Monumental Broadsheet Nameplate
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 10.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = "The Raily",
                        style = MaterialTheme.typography.displayLarge.copy(
                            fontSize = 42.sp,
                            lineHeight = 44.sp,
                            letterSpacing = (-1.1).sp
                        ),
                        color = p.mastheadRed,
                        textAlign = TextAlign.Center
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = "◆  ${if (isId) currentCycle.labelId.uppercase() else currentCycle.labelEn.uppercase()} · ${currentCycle.timeWib} · ~$totalReadMinutes ${if (isId) "MNT BACA" else "MIN READ"}  ◆",
                        style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 1.0.sp),
                        color = p.inkMuted,
                        textAlign = TextAlign.Center
                    )
                }

                // Heavy classic printer's double rule
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(2.5.dp)
                        .background(p.ruleStrong)
                )
                Spacer(Modifier.height(2.5.dp))
                HairlineDivider(color = p.ruleStrong.copy(alpha = 0.45f))

                // Strictly Separated Editorial Environments: General vs Personal
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    BriefingEnvironment.entries.forEach { env ->
                        val title = if (env == BriefingEnvironment.GENERAL) {
                            if (isId) "General · Dunia" else "General · World"
                        } else {
                            if (isId) "Personal · Jurnal" else "Personal · Journal"
                        }
                        BroadsheetNavTab(
                            label = title,
                            selected = env == state.briefingEnvironment,
                            accentColor = p.mastheadRed,
                            onClick = { onSelectEnvironment(env) },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("env_tab_${env.name.lowercase()}")
                        )
                    }
                }

                HairlineDivider(color = p.ruleStrong.copy(alpha = 0.35f))

                // Compact live wire status rail
                OpenSourceStatusBar(
                    language = lang,
                    feedStates = state.openSource.feedStates,
                    isRefreshing = state.isRefreshingFeeds,
                    onRefresh = onRefreshFeeds,
                    onOpenDetails = onOpenSourcesSheet,
                    modifier = Modifier.padding(horizontal = 20.dp)
                )
                HairlineDivider(color = p.ruleStrong.copy(alpha = 0.4f))
            }
        }

        // Expandable Typographic Search Strip (Full-bleed recessed strip, no rounded card)
        item(key = "search_bar") {
            AnimatedVisibility(visible = searchExpanded) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(p.paperDeep.copy(alpha = 0.65f))
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(Icons.Outlined.Search, contentDescription = null, tint = p.mastheadRed, modifier = Modifier.size(18.dp))
                        BasicTextField(
                            value = state.searchQuery,
                            onValueChange = onSearchChange,
                            singleLine = true,
                            textStyle = MaterialTheme.typography.bodyMedium.copy(color = p.inkPrimary),
                            cursorBrush = SolidColor(p.mastheadRed),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("general_search_input"),
                            decorationBox = { inner ->
                                if (state.searchQuery.isEmpty()) {
                                    Text(
                                        if (isId) "Cari Kongres AS, Tiongkok, Indonesia, ekonomi, AI…"
                                        else "Search US Congress, China, Indonesia, economy, AI…",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = p.inkMuted
                                    )
                                }
                                inner()
                            }
                        )
                        if (state.searchQuery.isNotEmpty()) {
                            IconButton(onClick = { onSearchChange("") }, modifier = Modifier.size(28.dp)) {
                                Icon(Icons.Outlined.Close, contentDescription = "Clear", tint = p.inkMuted, modifier = Modifier.size(16.dp))
                            }
                        }
                    }
                    HairlineDivider(color = p.ruleStrong.copy(alpha = 0.4f))
                }
            }
        }

        // 2. Editorial Orientation & Harian / Bulanan Ribbon (Directly on textured paper)
        item(key = "orientation_bar") {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    when {
                        hasLiveArticles && liveFeedStatus == FeedStatus.LIVE -> EditorialStamp(
                            text = if (isId) "EDISI LANGSUNG · ${liveSyncTimeLabel ?: "ONLINE"}"
                            else "LIVE ONLINE · ${liveSyncTimeLabel ?: "SYNCED"}",
                            accentColor = p.accentLive,
                            backgroundColor = p.accentLiveBg
                        )
                        hasLiveArticles -> EditorialStamp(
                            text = if (isId) "ONLINE · CACHE ${liveSyncTimeLabel ?: ""}".trim()
                            else "ONLINE · CACHED ${liveSyncTimeLabel ?: ""}".trim(),
                            accentColor = p.accentWorld,
                            backgroundColor = p.worldBg
                        )
                        liveFeedStatus == FeedStatus.LOADING || state.isRefreshingFeeds -> EditorialStamp(
                            text = if (isId) "MEMUAT BERITA ONLINE…" else "FETCHING LIVE NEWS…",
                            accentColor = p.accentWorld,
                            backgroundColor = p.worldBg
                        )
                        else -> EditorialStamp(
                            text = if (isId) "OFFLINE · KETUK MUAT ULANG" else "OFFLINE · TAP REFRESH",
                            accentColor = p.mastheadRed,
                            backgroundColor = p.mastheadRedBg
                        )
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        CadenceFilter.entries.forEach { cadence ->
                            EditorialFilterChip(
                                label = if (isId) cadence.labelId else cadence.labelEn,
                                selected = state.selectedCadence == cadence,
                                accentColor = p.mastheadRed,
                                onClick = { onToggleCadence(cadence) },
                                modifier = Modifier.testTag("cadence_chip_${cadence.name.lowercase()}")
                            )
                        }
                    }
                }

                Text(
                    text = if (state.briefingEnvironment == BriefingEnvironment.GENERAL) {
                        if (isId) "“Apa yang berubah di dunia hari ini, lembaga mana yang bertindak, bagaimana mekanismenya, dan di mana sumber aslinya.”"
                        else "“What changed in the world today, which institutions acted, how the mechanism works, and where the primary record lives.”"
                    } else {
                        if (isId) "“Esai intelektual dan riset mendalam lintas ekonomi politik, sejarah institusi, filsafat, teknologi, dan kebudayaan.”"
                        else "“In-depth essays and scholarly reporting across political economy, institutional history, philosophy, technology, and culture.”"
                    },
                    style = MaterialTheme.typography.bodySmall.copy(
                        fontFamily = NewsreaderSerif,
                        fontStyle = FontStyle.Italic,
                        lineHeight = 19.sp
                    ),
                    color = p.inkSecondary
                )
            }
            HairlineDivider(modifier = Modifier.padding(horizontal = 20.dp))
        }

        // 2b. Live Loading State or Honest Offline Retry Band (100% Open-Source Only — ZERO Dummy Data!)
        if (!hasLiveArticles) {
            item(key = "live_status_band") {
                EditorialFolioBand(topStrongRule = false, verticalPadding = 24.dp) {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        if (state.isRefreshingFeeds || liveFeedStatus == FeedStatus.LOADING) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(26.dp),
                                strokeWidth = 2.4.dp,
                                color = p.mastheadRed
                            )
                            Text(
                                text = if (isId) "Mengambil berita langsung dari sumber open-source…"
                                else "Fetching live news exclusively from open-source wires…",
                                style = MaterialTheme.typography.headlineSmall,
                                color = p.inkPrimary,
                                textAlign = TextAlign.Center
                            )
                            Text(
                                text = "GDELT DOC 2.0 · Global Voices (CC-BY) · Wikinews · Federal Register · Congress.gov · The Conversation · Wikimedia",
                                style = MaterialTheme.typography.labelSmall,
                                color = p.inkMuted,
                                textAlign = TextAlign.Center
                            )
                        } else {
                            Text(
                                text = if (isId) "Belum berhasil mengambil berita open-source"
                                else "Unable to reach open-source news feeds",
                                style = MaterialTheme.typography.headlineMedium,
                                color = p.inkPrimary,
                                textAlign = TextAlign.Center
                            )
                            Text(
                                text = state.openSource.feedStates[FeedSourceId.LIVE_EDITORIAL]?.message
                                    ?: if (isId) "Raily hanya menampilkan berita nyata dari sumber open-source (tanpa data dummy). Pastikan internet aktif lalu muat ulang."
                                    else "Raily displays only real open-source news (no dummy data). Check your connection and retry.",
                                style = MaterialTheme.typography.bodySmall,
                                color = p.inkSecondary,
                                textAlign = TextAlign.Center
                            )
                            Button(
                                onClick = onRefreshFeeds,
                                shape = RoundedCornerShape(1.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = p.mastheadRed,
                                    contentColor = p.onAccent
                                )
                            ) {
                                Text(
                                    text = if (isId) "MUAT ULANG BERITA OPEN-SOURCE" else "RETRY OPEN-SOURCE FETCH",
                                    style = MaterialTheme.typography.labelLarge
                                )
                            }
                        }
                    }
                }
            }
        }

        // 3. FULL-BLEED EDITORIAL LEAD SPREAD (Edge-to-edge photo + scrim + drop-cap deck, ZERO card border!)
        if (leadArticle != null) {
            item(key = "lead_${leadArticle.id}") {
                FullBleedLeadSpread(
                    language = lang,
                    article = leadArticle,
                    isSaved = state.savedEditorialIds.contains(leadArticle.id),
                    onRead = { onOpenEditorialArticle(leadArticle) },
                    onToggleSave = { onToggleSaveEditorial(leadArticle.id) }
                )
            }
        }

        // 4. OPEN 2-COLUMN BROADSHEET PRINT SPREAD (Directly on textured paper, razor-sharp vertical hairline)
        items(
            items = twoColPairs,
            key = { pair -> "grid_${pair.first().id}" }
        ) { pair ->
            TwoColumnEditorialGridRow(
                language = lang,
                left = pair[0],
                right = pair.getOrNull(1),
                savedIds = state.savedEditorialIds,
                onOpen = onOpenEditorialArticle,
                modifier = Modifier.padding(horizontal = 20.dp)
            )
            HairlineDivider(modifier = Modifier.padding(horizontal = 20.dp))
        }

        // 5. EDGE-TO-EDGE TINTED ARCHIVAL DISPATCH BAND (Giant tabular index numerals 01–04)
        if (bandDispatches.isNotEmpty()) {
            item(key = "numbered_dispatch_band") {
                Spacer(Modifier.height(6.dp))
                EditorialFolioBand(verticalPadding = 20.dp) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.Bottom
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            CategoryKicker(
                                label = if (state.briefingEnvironment == BriefingEnvironment.GENERAL) {
                                    if (isId) "Sorotan Institusi & Dunia" else "Institutional & World Dispatches"
                                } else {
                                    if (isId) "Pilihan Esai & Gagasan" else "Selected Essays & Ideas"
                                },
                                squareColor = p.mastheadRed
                            )
                            Text(
                                text = if (isId) "Indeks Edisi Utama" else "Edition Dispatch Index",
                                style = MaterialTheme.typography.headlineLarge,
                                color = p.inkPrimary
                            )
                        }
                        Text(
                            text = "01–${bandDispatches.size.toString().padStart(2, '0')}",
                            style = MaterialTheme.typography.labelMedium,
                            color = p.inkMuted
                        )
                    }
                    Spacer(Modifier.height(10.dp))
                    DoubleHairlineRule(strongTop = true)

                    bandDispatches.forEachIndexed { idx, article ->
                        NumberedDispatchRow(
                            index = idx + 1,
                            language = lang,
                            article = article,
                            isSaved = state.savedEditorialIds.contains(article.id),
                            onClick = { onOpenEditorialArticle(article) }
                        )
                        if (idx != bandDispatches.lastIndex) {
                            HairlineDivider(color = p.rule.copy(alpha = 0.85f))
                        }
                    }
                }
            }
        }

        // 6. OPEN LIVE VERIFIED DATA JOURNALISM SPREAD (No boxed card wrapper!)
        if (liveChartSeries != null && state.searchQuery.isBlank()) {
            item(key = "viz_spotlight_live") {
                val (series, sourceCaption) = liveChartSeries
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 20.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    CategoryKicker(
                        label = if (isId) "Jurnalisme Data Langsung · Terverifikasi" else "Live Verified Data Journalism",
                        squareColor = p.accentLive,
                        isLiveDot = true
                    )
                    VerifiedSeriesChartCard(
                        series = series,
                        accent = p.mastheadRed,
                        isBarChart = false
                    )
                    Text(
                        text = "${series.interpretation} ($sourceCaption)",
                        style = MaterialTheme.typography.labelSmall,
                        color = p.inkMuted
                    )
                }
            }
        }

        // 7. FULL-BLEED DEEP ESPRESSO INK FEATURE SPREAD (100% Live Open-Source Spotlight!)
        if (inkFeatureArticle != null && state.searchQuery.isBlank()) {
            item(key = "ink_feature_${inkFeatureArticle.id}") {
                FullBleedInkBand(
                    accentBarColor = p.accentOchre,
                    onClick = { onOpenEditorialArticle(inkFeatureArticle) }
                ) {
                    CategoryKicker(
                        label = inkFeatureArticle.pillar(lang),
                        squareColor = p.accentOchre
                    )
                    Spacer(Modifier.height(10.dp))
                    Text(
                        text = inkFeatureArticle.headline(lang),
                        style = MaterialTheme.typography.displayMedium.copy(fontSize = 23.sp, lineHeight = 28.sp),
                        color = p.invertedInk
                    )
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = inkFeatureArticle.institutionBadge,
                        style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 0.7.sp),
                        color = p.accentOchre
                    )
                    Spacer(Modifier.height(10.dp))
                    Text(
                        text = inkFeatureArticle.leadSummary(lang),
                        style = MaterialTheme.typography.bodySmall.copy(lineHeight = 20.sp),
                        color = p.invertedInkSoft,
                        maxLines = 4,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(Modifier.height(12.dp))
                    HairlineDivider(color = p.invertedRule)
                    Spacer(Modifier.height(10.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = if (isId) "SUMBER TERBUKA · BACA LENGKAP" else "OPEN SOURCE · READ FULL DISPATCH",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = p.accentOchre
                        )
                        Icon(Icons.AutoMirrored.Outlined.OpenInNew, contentDescription = null, tint = p.accentOchre, modifier = Modifier.size(16.dp))
                    }
                }
            }
        }

        // 8. REMAINING LIVE DISPATCHES DIRECTLY ON TEXTURED PAPER
        if (tailDispatches.isNotEmpty()) {
            item(key = "tail_heading") {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp)
                        .padding(top = 20.dp, bottom = 6.dp),
                    verticalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    CategoryKicker(
                        label = if (isId) "Laporan Lanjutan · Sumber Terbuka" else "Further Dispatches · Open Wires",
                        squareColor = p.accentNavy
                    )
                    Text(
                        text = if (isId) "Kawat Berita & Riset Tambahan" else "Additional Reporting",
                        style = MaterialTheme.typography.headlineMedium,
                        color = p.inkPrimary
                    )
                    Spacer(Modifier.height(4.dp))
                    HairlineDivider(color = p.ruleStrong.copy(alpha = 0.45f))
                }
            }
            itemsIndexed(
                items = tailDispatches,
                key = { _, art -> "tail_${art.id}" }
            ) { idx, article ->
                Column(modifier = Modifier.padding(horizontal = 20.dp)) {
                    NumberedDispatchRow(
                        index = idx + 5,
                        language = lang,
                        article = article,
                        isSaved = state.savedEditorialIds.contains(article.id),
                        onClick = { onOpenEditorialArticle(article) }
                    )
                    HairlineDivider()
                }
            }
        }

        // 9. Optional Supplementary GDELT Live Wire (only if GDELT responds)
        if (state.briefingEnvironment == BriefingEnvironment.GENERAL && liveGdeltArticles.isNotEmpty() && state.searchQuery.isBlank()) {
            item(key = "live_gdelt_strip") {
                LiveGdeltWireModule(
                    language = lang,
                    articles = liveGdeltArticles.take(4),
                    onOpenArticle = onOpenLiveArticle,
                    modifier = Modifier.padding(horizontal = 20.dp, vertical = 14.dp)
                )
            }
        }

        // 10. CLASSIC BROADSHEET PRINTER'S COLOPHON ("Akhir Edisi" — Zero Infinite Scroll!)
        item(key = "edition_colophon") {
            Spacer(Modifier.height(14.dp))
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(p.paperElevated.copy(alpha = 0.55f))
                    .padding(horizontal = 24.dp, vertical = 22.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                DoubleHairlineRule(strongTop = true)
                Spacer(Modifier.height(4.dp))
                Text(
                    text = "◆  ${if (isId) "AKHIR EDISI" else "END OF EDITION"} · ${currentCycle.timeWib}  ◆",
                    style = MaterialTheme.typography.labelMedium.copy(letterSpacing = 1.4.sp, fontWeight = FontWeight.Bold),
                    color = p.mastheadRed
                )
                Text(
                    text = if (isId) "Anda telah menuntaskan bacaan ${if (state.briefingEnvironment == BriefingEnvironment.GENERAL) "General" else "Personal"}. Pembaruan siklus 8 jam berikutnya dijadwalkan pukul $nextCycleTime."
                    else "You have completed this ${state.briefingEnvironment.labelEn} edition. Next 8-hour publication cycle: $nextCycleTime.",
                    style = MaterialTheme.typography.bodySmall.copy(
                        fontFamily = NewsreaderSerif,
                        fontStyle = FontStyle.Italic,
                        lineHeight = 19.sp
                    ),
                    color = p.inkSecondary,
                    textAlign = TextAlign.Center
                )
                Spacer(Modifier.height(4.dp))
                val otherEnv = if (state.briefingEnvironment == BriefingEnvironment.GENERAL) {
                    BriefingEnvironment.PERSONAL
                } else {
                    BriefingEnvironment.GENERAL
                }
                EditorialFilterChip(
                    label = if (otherEnv == BriefingEnvironment.PERSONAL) {
                        if (isId) "Lanjut ke Personal · Jurnal Intelektual →" else "Continue to Personal Journal →"
                    } else {
                        if (isId) "Kembali ke General · Dunia & Institusi →" else "Return to General Briefing →"
                    },
                    selected = false,
                    accentColor = p.mastheadRed,
                    onClick = { onSelectEnvironment(otherEnv) }
                )
            }
        }
    }
}

/**
 * Full-bleed editorial lead spread — NO card box.
 * Uses edge-to-edge photography with dramatic ink scrim when an image exists, or an authoritative
 * crimson-ruled typographic broadsheet centerpiece, followed by a classic print drop-cap deck.
 */
@Composable
private fun FullBleedLeadSpread(
    language: AppLanguage,
    article: EditorialArticle,
    isSaved: Boolean,
    onRead: () -> Unit,
    onToggleSave: () -> Unit
) {
    val p = LocalRailyPaper.current
    val isId = language == AppLanguage.ID
    val accent = accentColorFor(article.accentKey, p)

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onRead)
    ) {
        if (!article.imageUrl.isNullOrBlank()) {
            // Edge-to-edge full-bleed hero photograph with dramatic bottom editorial scrim
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(16f / 10.5f)
                    .background(p.invertedBg)
            ) {
                AsyncImage(
                    model = article.imageUrl,
                    contentDescription = article.headline(language),
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                colorStops = arrayOf(
                                    0.0f to Color.Black.copy(alpha = 0.10f),
                                    0.42f to Color.Black.copy(alpha = 0.28f),
                                    1.0f to Color(0xFF14110E).copy(alpha = 0.92f)
                                )
                            )
                        )
                )
                // Top-right bookmark button subtly floating on hero plate
                IconButton(
                    onClick = onToggleSave,
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(10.dp)
                        .size(36.dp)
                        .clip(RoundedCornerShape(1.dp))
                        .background(Color(0xFF14110E).copy(alpha = 0.55f))
                ) {
                    Icon(
                        imageVector = if (isSaved) Icons.Rounded.Bookmark else Icons.Outlined.BookmarkBorder,
                        contentDescription = "Save article",
                        tint = if (isSaved) Color(0xFFE05752) else Color(0xFFFAF5E8),
                        modifier = Modifier.size(18.dp)
                    )
                }
                // Bottom overlaid editorial title block
                Column(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .width(18.dp)
                                .height(2.dp)
                                .background(Color(0xFFE05752))
                        )
                        Text(
                            text = "${article.pillar(language).uppercase()} · ${article.readMinutes} ${if (isId) "MNT" else "MIN"}",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 1.0.sp
                            ),
                            color = Color(0xFFEBD9C0)
                        )
                    }
                    Text(
                        text = article.headline(language),
                        style = MaterialTheme.typography.displayMedium.copy(
                            fontSize = 26.sp,
                            lineHeight = 31.sp
                        ),
                        color = Color(0xFFFAF5E8)
                    )
                }
            }

            // Editorial Drop-Cap deck & dateline directly on the archival paper below the plate
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                EditorialDropCapText(
                    text = article.leadSummary(language),
                    accentDropCap = p.mastheadRed
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = article.institutionBadge,
                        style = MaterialTheme.typography.labelSmall,
                        color = p.inkMuted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    Spacer(Modifier.width(10.dp))
                    Text(
                        text = if (isId) "BACA LENGKAP →" else "READ DISPATCH →",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold, letterSpacing = 0.7.sp),
                        color = p.mastheadRed
                    )
                }
            }
        } else {
            // Authoritative Typographic Broadsheet Centerpiece (when official filing has no photo)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 18.dp)
                    .height(IntrinsicSize.Min),
                horizontalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Box(
                    modifier = Modifier
                        .width(3.dp)
                        .fillMaxHeight()
                        .background(accent)
                )
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        CategoryKicker(
                            label = article.pillar(language),
                            squareColor = accent,
                            trailingText = "${article.readMinutes} ${if (isId) "mnt" else "min"}",
                            modifier = Modifier.weight(1f)
                        )
                        IconButton(onClick = onToggleSave, modifier = Modifier.size(32.dp)) {
                            Icon(
                                imageVector = if (isSaved) Icons.Rounded.Bookmark else Icons.Outlined.BookmarkBorder,
                                contentDescription = "Save article",
                                tint = if (isSaved) p.mastheadRed else p.inkMuted,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                    Text(
                        text = article.headline(language),
                        style = MaterialTheme.typography.displayMedium.copy(
                            fontSize = 28.sp,
                            lineHeight = 33.sp
                        ),
                        color = p.inkPrimary
                    )
                    EditorialDropCapText(
                        text = article.leadSummary(language),
                        accentDropCap = accent
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = article.institutionBadge,
                            style = MaterialTheme.typography.labelSmall,
                            color = p.inkMuted,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = if (isId) "BACA LENGKAP →" else "READ FULL →",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = p.mastheadRed
                        )
                    }
                }
            }
        }

        HairlineDivider(
            color = p.ruleStrong.copy(alpha = 0.45f),
            modifier = Modifier.padding(horizontal = 20.dp)
        )
    }
}

@Composable
private fun TwoColumnEditorialGridRow(
    language: AppLanguage,
    left: EditorialArticle,
    right: EditorialArticle?,
    savedIds: Set<String>,
    onOpen: (EditorialArticle) -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .height(IntrinsicSize.Min)
    ) {
        CompactArticleColumnCell(
            language = language,
            article = left,
            isSaved = savedIds.contains(left.id),
            onClick = { onOpen(left) },
            modifier = Modifier
                .weight(1f)
                .fillMaxHeight()
                .padding(top = 14.dp, bottom = 14.dp, end = 12.dp)
        )

        VerticalHairlineDivider(modifier = Modifier.padding(vertical = 12.dp))

        if (right != null) {
            CompactArticleColumnCell(
                language = language,
                article = right,
                isSaved = savedIds.contains(right.id),
                onClick = { onOpen(right) },
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .padding(top = 14.dp, bottom = 14.dp, start = 12.dp)
            )
        } else {
            Spacer(Modifier.weight(1f))
        }
    }
}

@Composable
private fun CompactArticleColumnCell(
    language: AppLanguage,
    article: EditorialArticle,
    isSaved: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val p = LocalRailyPaper.current
    val isId = language == AppLanguage.ID
    val accent = accentColorFor(article.accentKey, p)

    Column(
        modifier = modifier.clickable(onClick = onClick),
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            CategoryKicker(label = article.pillar(language), squareColor = accent)
            if (!article.imageUrl.isNullOrBlank()) {
                AsyncImage(
                    model = article.imageUrl,
                    contentDescription = article.headline(language),
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .fillMaxWidth()
                        .aspectRatio(16f / 10f)
                        .background(p.paperElevated)
                        .border(0.6.dp, p.rule)
                )
            }
            Text(
                text = article.headline(language),
                style = MaterialTheme.typography.headlineSmall.copy(
                    fontSize = 15.5.sp,
                    lineHeight = 20.sp
                ),
                color = p.inkPrimary,
                maxLines = 4,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = article.subheadline(language),
                style = MaterialTheme.typography.bodySmall,
                color = p.inkSecondary,
                maxLines = 3,
                overflow = TextOverflow.Ellipsis
            )
        }
        Spacer(Modifier.height(8.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = article.publishedAtDisplay ?: "${article.readMinutes} ${if (isId) "mnt" else "min"}",
                style = MaterialTheme.typography.labelSmall,
                color = p.inkMuted,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            if (isSaved) {
                Icon(Icons.Rounded.Bookmark, contentDescription = null, tint = p.mastheadRed, modifier = Modifier.size(13.dp))
            }
        }
    }
}

@Composable
private fun NumberedDispatchRow(
    index: Int,
    language: AppLanguage,
    article: EditorialArticle,
    isSaved: Boolean,
    onClick: () -> Unit
) {
    val p = LocalRailyPaper.current
    val accent = accentColorFor(article.accentKey, p)

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(vertical = 13.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.Top
    ) {
        EditorialIndexNumber(
            index = index,
            color = accent.copy(alpha = 0.85f),
            modifier = Modifier.width(34.dp)
        )
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            CategoryKicker(label = article.pillar(language), squareColor = accent)
            Text(
                text = article.headline(language),
                style = MaterialTheme.typography.headlineSmall.copy(
                    fontSize = 16.5.sp,
                    lineHeight = 21.sp
                ),
                color = p.inkPrimary,
                maxLines = 3,
                overflow = TextOverflow.Ellipsis
            )
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = article.institutionBadge,
                    style = MaterialTheme.typography.labelSmall,
                    color = p.inkMuted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false)
                )
                if (isSaved) {
                    Icon(Icons.Rounded.Bookmark, contentDescription = null, tint = p.mastheadRed, modifier = Modifier.size(13.dp))
                }
            }
        }
        if (!article.imageUrl.isNullOrBlank()) {
            AsyncImage(
                model = article.imageUrl,
                contentDescription = article.headline(language),
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .width(74.dp)
                    .aspectRatio(4f / 3f)
                    .background(p.paperDeep)
                    .border(0.6.dp, p.rule)
            )
        }
    }
}

/**
 * Full-bleed deep espresso / midnight ink Video Briefing spread — breaks the paper canvas dramatically.
 */
@Composable
fun VideoBriefingCard(
    language: AppLanguage,
    video: EditorialVideoBriefing,
    modifier: Modifier = Modifier
) {
    val p = LocalRailyPaper.current
    val isId = language == AppLanguage.ID
    val uriHandler = LocalUriHandler.current

    FullBleedInkBand(
        modifier = modifier,
        accentBarColor = p.accentOchre,
        onClick = { runCatching { uriHandler.openUri(video.url) } }
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            CategoryKicker(
                label = if (isId) "Video & Rekaman Resmi" else "Video & Official Briefing",
                squareColor = p.accentOchre
            )
            Icon(Icons.Outlined.PlayCircle, contentDescription = null, tint = p.accentOchre, modifier = Modifier.size(22.dp))
        }
        Spacer(Modifier.height(10.dp))
        Text(
            text = video.title(language),
            style = MaterialTheme.typography.displayMedium.copy(fontSize = 23.sp, lineHeight = 28.sp),
            color = p.invertedInk
        )
        Spacer(Modifier.height(5.dp))
        Text(
            text = "${video.publisher.uppercase()}  ·  ${video.durationLabel}",
            style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 0.8.sp),
            color = p.accentOchre
        )
        Spacer(Modifier.height(10.dp))
        Text(
            text = video.explanation(language),
            style = MaterialTheme.typography.bodySmall.copy(lineHeight = 20.sp),
            color = p.invertedInkSoft
        )
        Spacer(Modifier.height(12.dp))
        HairlineDivider(color = p.invertedRule)
        Spacer(Modifier.height(10.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = video.transcriptNote(language),
                style = MaterialTheme.typography.labelSmall,
                color = p.invertedInkSoft,
                modifier = Modifier.weight(1f)
            )
            Spacer(Modifier.width(8.dp))
            Icon(Icons.AutoMirrored.Outlined.OpenInNew, contentDescription = "Watch official video", tint = p.accentOchre, modifier = Modifier.size(16.dp))
        }
    }
}

@Composable
private fun LiveGdeltWireModule(
    language: AppLanguage,
    articles: List<LiveNewsArticle>,
    onOpenArticle: (LiveNewsArticle) -> Unit,
    modifier: Modifier = Modifier
) {
    val p = LocalRailyPaper.current
    val isId = language == AppLanguage.ID
    val printPhotoFilter = remember {
        val matrix = ColorMatrix().apply { setToSaturation(0.22f) }
        ColorFilter.colorMatrix(matrix)
    }

    Column(modifier = modifier.fillMaxWidth()) {
        DoubleHairlineRule(strongTop = true)
        Spacer(Modifier.height(10.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.Bottom
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                CategoryKicker(
                    label = if (isId) "Kawat Berita Langsung · GDELT 2.0" else "Live Global Wire · GDELT 2.0",
                    squareColor = p.accentLive,
                    isLiveDot = true
                )
                Text(
                    text = if (isId) "Pemantauan Berita Real-Time" else "Live News Monitoring",
                    style = MaterialTheme.typography.headlineMedium,
                    color = p.inkPrimary
                )
            }
            Text(
                text = if (isId) "MODE BACA" else "READER MODE",
                style = MaterialTheme.typography.labelSmall,
                color = p.inkMuted
            )
        }
        Spacer(Modifier.height(10.dp))

        articles.forEachIndexed { idx, item ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onOpenArticle(item) }
                    .padding(vertical = 10.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.Top
            ) {
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    CategoryKicker(
                        label = if (item.isIndonesia) "IDN" else (if (isId) "DUNIA" else "WORLD"),
                        squareColor = if (item.isIndonesia) p.mastheadRed else p.accentWorld,
                        trailingText = item.domain
                    )
                    Text(
                        text = item.title,
                        style = MaterialTheme.typography.headlineSmall.copy(fontSize = 15.5.sp, lineHeight = 20.sp),
                        color = p.inkPrimary,
                        maxLines = 3,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(item.seenDateDisplay, style = MaterialTheme.typography.labelSmall, color = p.inkMuted)
                }
                if (!item.imageUrl.isNullOrBlank()) {
                    AsyncImage(
                        model = item.imageUrl,
                        contentDescription = item.title,
                        contentScale = ContentScale.Crop,
                        colorFilter = printPhotoFilter,
                        modifier = Modifier
                            .width(76.dp)
                            .aspectRatio(4f / 3f)
                            .border(0.6.dp, p.rule)
                            .background(p.paperElevated)
                    )
                }
            }
            if (idx != articles.lastIndex) HairlineDivider()
        }
    }
}
