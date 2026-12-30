package com.example.ui.editorial

import android.content.Intent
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
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.OpenInNew
import androidx.compose.material.icons.outlined.Bedtime
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.WbSunny
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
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
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.LineBreak
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextIndent
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.data.remote.IntelligenceV2Fetcher
import com.example.data.remote.LiveNewsArticle
import com.example.domain.AppLanguage
import com.example.domain.BriefingEnvironment
import com.example.domain.BriefingSection
import com.example.domain.CadenceFilter
import com.example.domain.EditionCycle
import com.example.domain.EditorialArticle
import com.example.domain.ObservationSeries
import com.example.domain.ObservationStatus
import com.example.domain.V2BriefingItem
import com.example.ui.MeridianUiState
import com.example.ui.components.BroadsheetNavTab
import com.example.ui.components.CategoryKicker
import com.example.ui.components.DoubleHairlineRule
import com.example.ui.components.EditorialDropCapText
import com.example.ui.components.EditorialFilterChip
import com.example.ui.components.EditorialFolioBand
import com.example.ui.components.EditorialIndexNumber
import com.example.ui.components.FullBleedInkBand
import com.example.ui.components.HairlineDivider
import com.example.ui.components.LanguageSwitchBar
import com.example.ui.components.VerifiedSeriesChartCard
import com.example.ui.components.VerticalHairlineDivider
import com.example.ui.theme.LocalRailyPaper
import com.example.ui.theme.NewsreaderSerif
import com.example.ui.theme.PublicSans
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

/**
 * Primary Destination 1: BRIEFING — Hybrid Broadsheet Magazine Edition
 * Combines the iconic broadsheet editorial layout (Hero photo spread with Drop-Cap,
 * 2-column hairline spreads, numbered index 01–04, live Vico FX chart, deep espresso ink
 * feature spread, numbered additional dispatches) with our clean V2 intelligence engine.
 * - Zero open-source status bars, zero CC-BY 3.0, zero GDELT/Frankfurter/PUBLIC DOMAIN labels.
 * - Strictly sorted newest-first with clean non-truncating human dates on every headline & article.
 * - Pull-to-refresh + native ID/EN streams + justified first-line-indented prose.
 */
@OptIn(ExperimentalMaterial3Api::class)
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
    onOpenV2Item: (V2BriefingItem) -> Unit,
    onToggleSaveEditorial: (String) -> Unit,
    onOpenLiveArticle: (LiveNewsArticle) -> Unit,
    onRefreshFeeds: () -> Unit,
    onOpenSourcesSheet: () -> Unit
) {
    val p = LocalRailyPaper.current
    val lang = state.language
    val isId = lang == AppLanguage.ID
    val context = LocalContext.current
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
        SimpleDateFormat("EEEE, d MMM yyyy", locale).format(Date()).uppercase(locale)
    }

    // Native language filtering: ID shows Indonesian stream; EN shows English stream
    val languageItems = remember(state.v2Edition.items, lang) {
        val target = if (isId) "id" else "en"
        val matched = state.v2Edition.items.filter {
            it.contentLang.equals(target, ignoreCase = true) ||
                it.contentLang.equals("both", ignoreCase = true)
        }
        if (matched.isNotEmpty()) matched else state.v2Edition.items
    }

    // Separate General (World, Government, Economy, Tech) vs Personal (Science, Deep Research, Essays)
    val envItems = remember(languageItems, state.briefingEnvironment) {
        val personalSections = setOf(BriefingSection.SCIENCE_TODAY, BriefingSection.RESEARCH_DESK)
        val filtered = if (state.briefingEnvironment == BriefingEnvironment.GENERAL) {
            languageItems.filter { it.section !in personalSections && it.categoryCode !in setOf("H", "J") }
        } else {
            languageItems.filter { it.section in personalSections || it.categoryCode in setOf("H", "J") }
        }
        // If one environment is thin in a language, gracefully borrow the freshest complementary items
        if (filtered.size >= 4) filtered else languageItems
    }

    val query = state.searchQuery.trim()
    val displayItems = remember(envItems, state.v2Edition.items, state.selectedCadence, query) {
        val base = if (query.isNotBlank()) state.v2Edition.items else envItems
        val filtered = base.filter { item ->
            val cadenceOk = state.selectedCadence == null || item.cadence == state.selectedCadence
            val queryOk = query.isBlank() ||
                item.headlineId.contains(query, ignoreCase = true) ||
                item.headlineEn.contains(query, ignoreCase = true) ||
                item.sourceName.contains(query, ignoreCase = true) ||
                item.whatHappenedId.contains(query, ignoreCase = true) ||
                item.whatHappenedEn.contains(query, ignoreCase = true)
            cadenceOk && queryOk
        }
        if (filtered.isEmpty() && state.selectedCadence != null && query.isBlank()) base else filtered
    }

    // Select the freshest photo-rich lead item for the Hero Headline Spread
    val heroItem = remember(displayItems) {
        displayItems.take(6).firstOrNull { !it.imageUrl.isNullOrBlank() } ?: displayItems.firstOrNull()
    }
    val remainingAfterHero = remember(displayItems, heroItem) {
        if (heroItem == null) emptyList() else displayItems.filter { it.id != heroItem.id }
    }
    val twoColItems = remember(remainingAfterHero) { remainingAfterHero.take(4) }
    val indexPrimaryItems = remember(remainingAfterHero) { remainingAfterHero.drop(4).take(4) }
    val espressoFeatureItem = remember(remainingAfterHero) { remainingAfterHero.drop(8).firstOrNull() }
    val additionalItems = remember(remainingAfterHero) { remainingAfterHero.drop(9).take(8) }

    // Clean live USD/IDR Vico chart series (zero "Frankfurter API" label!)
    val liveFxChartSeries = remember(state.openSource.fx, lang) {
        val fx = state.openSource.fx ?: return@remember null
        if (fx.idr30DayPoints.isEmpty()) return@remember null
        val prevVal = fx.idr30DayPoints.getOrNull(fx.idr30DayPoints.lastIndex - 1)?.value ?: fx.usdToIdr
        val formattedDate = IntelligenceV2Fetcher.formatCompactDate(fx.date, lang)
        ObservationSeries(
            title = if (isId) "Kurs USD / IDR Harian (ECB)" else "Daily USD / IDR Rate (ECB)",
            unit = "IDR",
            referencePeriod = "${fx.idr30DayPoints.first().label} – ${fx.idr30DayPoints.last().label}",
            publicationDate = formattedDate,
            source = if (isId) "Bank Sentral Eropa (ECB)" else "European Central Bank (ECB)",
            status = ObservationStatus.OFFICIAL,
            currentValueDisplay = String.format(Locale.US, "%,.0f", fx.usdToIdr),
            previousValueDisplay = String.format(Locale.US, "%,.0f", prevVal),
            baselineLabel = if (isId) "Kurs referensi harian ECB ($formattedDate)" else "ECB daily reference rate ($formattedDate)",
            interpretation = if (isId) "Pergerakan nilai tukar harian rupiah terhadap dolar AS berdasarkan kurs referensi Bank Sentral Eropa."
            else "Daily Indonesian Rupiah exchange rate movement against the US Dollar based on ECB reference data.",
            methodology = if (isId) "Kurs referensi harian resmi Bank Sentral Eropa ($formattedDate)."
            else "Official European Central Bank daily reference cross-rate ($formattedDate).",
            points = fx.idr30DayPoints
        )
    }

    fun shareItem(item: V2BriefingItem) {
        val shareText = "${item.headline(lang)}\n\n${item.sourceName}\n${item.sourceUrl}"
        val sendIntent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_SUBJECT, item.headline(lang))
            putExtra(Intent.EXTRA_TEXT, shareText)
        }
        runCatching { context.startActivity(Intent.createChooser(sendIntent, null)) }
    }

    PullToRefreshBox(
        isRefreshing = state.isRefreshingFeeds && displayItems.isNotEmpty(),
        onRefresh = onRefreshFeeds,
        modifier = Modifier
            .fillMaxSize()
            .padding(top = contentPadding.calculateTopPadding())
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .testTag("briefing_list"),
            contentPadding = PaddingValues(bottom = contentPadding.calculateBottomPadding() + 28.dp)
        ) {
            // 1. BROADSHEET MASTHEAD (NO 5/6 open-source bar!)
            item {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(p.paperElevated.copy(alpha = if (p.isDark) 0.78f else 0.72f))
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 18.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            LanguageSwitchBar(language = lang, onSelectLanguage = onSelectLanguage)
                            Text(
                                text = headerDate,
                                style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 0.6.sp),
                                color = p.inkSecondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            IconButton(onClick = onToggleBedtime, modifier = Modifier.size(32.dp)) {
                                Icon(
                                    imageVector = if (isBedtime) Icons.Outlined.WbSunny else Icons.Outlined.Bedtime,
                                    contentDescription = if (isId) "Mode Baca" else "Reading Theme",
                                    tint = p.inkPrimary,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                            IconButton(onClick = { searchExpanded = !searchExpanded }, modifier = Modifier.size(32.dp)) {
                                Icon(
                                    imageVector = if (searchExpanded) Icons.Outlined.Close else Icons.Outlined.Search,
                                    contentDescription = if (isId) "Cari" else "Search",
                                    tint = p.inkPrimary,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }

                    // Iconic Crimson Serif Masthead
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp, vertical = 4.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = "The Raily",
                            style = MaterialTheme.typography.displayLarge.copy(
                                fontFamily = NewsreaderSerif,
                                fontSize = 38.sp,
                                letterSpacing = 0.6.sp
                            ),
                            color = p.mastheadRed
                        )
                        Spacer(Modifier.height(3.dp))
                        Text(
                            text = "◆  ${if (isId) currentCycle.labelId.uppercase() else currentCycle.labelEn.uppercase()}  ·  ${currentCycle.timeWib}  ◆",
                            style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 1.4.sp),
                            color = p.inkMuted
                        )
                    }

                    Spacer(Modifier.height(8.dp))
                    DoubleHairlineRule(modifier = Modifier.padding(horizontal = 18.dp))

                    // General · Dunia  |  Personal · Jurnal
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp),
                        horizontalArrangement = Arrangement.SpaceEvenly
                    ) {
                        BroadsheetNavTab(
                            label = if (isId) "General · Dunia" else "General · World",
                            selected = state.briefingEnvironment == BriefingEnvironment.GENERAL,
                            accentColor = p.mastheadRed,
                            onClick = { onSelectEnvironment(BriefingEnvironment.GENERAL) },
                            modifier = Modifier.weight(1f)
                        )
                        BroadsheetNavTab(
                            label = if (isId) "Personal · Jurnal" else "Personal · Journal",
                            selected = state.briefingEnvironment == BriefingEnvironment.PERSONAL,
                            accentColor = p.accentWorld,
                            onClick = { onSelectEnvironment(BriefingEnvironment.PERSONAL) },
                            modifier = Modifier.weight(1f)
                        )
                    }
                    HairlineDivider()

                    // Expandable Search Bar
                    AnimatedVisibility(visible = searchExpanded) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 18.dp, vertical = 10.dp)
                                .background(p.paper, RoundedCornerShape(4.dp))
                                .border(0.75.dp, p.rule, RoundedCornerShape(4.dp))
                                .padding(horizontal = 12.dp, vertical = 9.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(Icons.Outlined.Search, contentDescription = null, tint = p.inkMuted, modifier = Modifier.size(16.dp))
                            BasicTextField(
                                value = state.searchQuery,
                                onValueChange = onSearchChange,
                                singleLine = true,
                                textStyle = MaterialTheme.typography.bodyMedium.copy(color = p.inkPrimary),
                                cursorBrush = SolidColor(p.mastheadRed),
                                modifier = Modifier.weight(1f),
                                decorationBox = { inner ->
                                    if (state.searchQuery.isEmpty()) {
                                        Text(
                                            text = if (isId) "Cari berita, riset, atau institusi..." else "Search stories, research, or institutions...",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = p.inkMuted
                                        )
                                    }
                                    inner()
                                }
                            )
                            if (state.searchQuery.isNotEmpty()) {
                                Icon(
                                    Icons.Outlined.Close,
                                    contentDescription = null,
                                    tint = p.inkMuted,
                                    modifier = Modifier.size(16.dp).clickable { onSearchChange("") }
                                )
                            }
                        }
                    }

                    // Horizon Filter Strip + Editorial Orientation Quote
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 18.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = if (isId) "EDISI TERBARU" else "LATEST EDITION",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 1.0.sp
                            ),
                            color = p.accentLive,
                            modifier = Modifier
                                .border(0.85.dp, p.accentLive.copy(alpha = 0.55f), RoundedCornerShape(2.dp))
                                .padding(horizontal = 9.dp, vertical = 4.dp)
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            EditorialFilterChip(
                                label = if (isId) "Harian" else "Daily",
                                selected = state.selectedCadence == CadenceFilter.DAILY,
                                onClick = { onToggleCadence(CadenceFilter.DAILY) }
                            )
                            EditorialFilterChip(
                                label = if (isId) "Bulanan" else "Monthly",
                                selected = state.selectedCadence == CadenceFilter.MONTHLY,
                                onClick = { onToggleCadence(CadenceFilter.MONTHLY) }
                            )
                        }
                    }

                    Text(
                        text = if (state.briefingEnvironment == BriefingEnvironment.GENERAL) {
                            if (isId) "\"Apa yang berubah di dunia hari ini, lembaga mana yang bertindak, bagaimana mekanismenya, dan di mana sumber aslinya.\""
                            else "\"What changed in the world today, which institutions acted, how the mechanism works, and where the primary evidence lives.\""
                        } else {
                            if (isId) "\"Penemuan ilmiah, analisis mendalam, dan riset ekonomi-politik yang layak dipahami secara utuh hari ini.\""
                            else "\"Scientific discoveries, deep institutional essays, and research worth understanding clearly today.\""
                        },
                        style = MaterialTheme.typography.bodySmall.copy(
                            fontFamily = NewsreaderSerif,
                            fontStyle = FontStyle.Italic,
                            lineHeight = 19.sp
                        ),
                        color = p.inkSecondary,
                        modifier = Modifier.padding(start = 18.dp, end = 18.dp, bottom = 12.dp)
                    )
                }
            }

            // EMPTY / LOADING STATE
            if (heroItem == null) {
                item {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 28.dp, vertical = 64.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        if (state.isRefreshingFeeds) {
                            CircularProgressIndicator(color = p.mastheadRed, strokeWidth = 2.dp, modifier = Modifier.size(28.dp))
                            Text(
                                text = if (isId) "Menyiapkan edisi terbaru..." else "Preparing your latest edition...",
                                style = MaterialTheme.typography.bodyMedium,
                                color = p.inkSecondary
                            )
                        } else {
                            Text(
                                text = if (isId) "Belum ada artikel yang cocok" else "No matching articles found",
                                style = MaterialTheme.typography.headlineSmall.copy(fontFamily = NewsreaderSerif),
                                color = p.inkPrimary,
                                textAlign = TextAlign.Center
                            )
                            Button(
                                onClick = onRefreshFeeds,
                                colors = ButtonDefaults.buttonColors(containerColor = p.mastheadRed, contentColor = Color.White),
                                shape = RoundedCornerShape(3.dp)
                            ) {
                                Text(if (isId) "Muat Ulang Edisi" else "Refresh Edition", style = MaterialTheme.typography.labelLarge)
                            }
                        }
                    }
                }
            }

            // 2. FLAGSHIP HERO HEADLINE SPREAD (Refined high-contrast scrim, crisp full date, drop-cap lead)
            if (heroItem != null) {
                item(key = "hero_${heroItem.id}") {
                    FlagshipHeroHeadlineSpread(
                        item = heroItem,
                        language = lang,
                        isSaved = state.savedEditorialIds.contains(heroItem.id),
                        onOpen = { onOpenV2Item(heroItem) },
                        onToggleSave = { onToggleSaveEditorial(heroItem.id) },
                        onShare = { shareItem(heroItem) }
                    )
                }
            }

            // 3. TWO-COLUMN BROADSHEET SPREADS (2 rows x 2 columns)
            if (twoColItems.isNotEmpty()) {
                val pairs = twoColItems.chunked(2)
                itemsIndexed(pairs, key = { idx, pair -> "twocol_${idx}_${pair.first().id}" }) { _, pair ->
                    BroadsheetTwoColumnSpread(
                        left = pair[0],
                        right = pair.getOrNull(1),
                        language = lang,
                        onOpen = onOpenV2Item
                    )
                }
            }

            // 4. INDEKS EDISI UTAMA (01 – 04)
            if (indexPrimaryItems.isNotEmpty()) {
                item(key = "index_primary_band") {
                    EditorialFolioBand(verticalPadding = 16.dp) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.Bottom
                        ) {
                            Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                CategoryKicker(
                                    label = if (isId) "SOROTAN INSTITUSI & DUNIA" else "KEY DEVELOPMENTS",
                                    squareColor = p.mastheadRed
                                )
                                Text(
                                    text = if (isId) "Indeks Edisi Utama" else "Main Edition Index",
                                    style = MaterialTheme.typography.headlineLarge.copy(fontFamily = NewsreaderSerif),
                                    color = p.inkPrimary
                                )
                            }
                            Text(
                                text = "01–${indexPrimaryItems.size.toString().padStart(2, '0')}",
                                style = MaterialTheme.typography.labelSmall,
                                color = p.inkMuted
                            )
                        }
                        Spacer(Modifier.height(10.dp))
                        HairlineDivider()

                        indexPrimaryItems.forEachIndexed { idx, item ->
                            BroadsheetNumberedIndexRow(
                                number = idx + 1,
                                item = item,
                                language = lang,
                                accent = if (idx % 2 == 0) p.accentWorld else p.accentNavy,
                                onOpen = { onOpenV2Item(item) }
                            )
                            if (idx < indexPrimaryItems.lastIndex) {
                                HairlineDivider()
                            }
                        }
                    }
                }
            }

            // 5. LIVE DATA JOURNALISM CHART BAND (Vico USD/IDR — zero "Frankfurter API" text!)
            if (liveFxChartSeries != null && query.isBlank()) {
                item(key = "live_fx_chart_band") {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp, vertical = 16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        CategoryKicker(
                            label = if (isId) "JURNALISME DATA LANGSUNG · TERVERIFIKASI" else "LIVE VERIFIED DATA JOURNALISM",
                            squareColor = p.accentLive,
                            isLiveDot = true
                        )
                        VerifiedSeriesChartCard(
                            series = liveFxChartSeries,
                            accent = p.mastheadRed,
                            isBarChart = false
                        )
                    }
                }
            }

            // 6. FULL-BLEED DEEP ESPRESSO INK FEATURE SPREAD
            if (espressoFeatureItem != null) {
                item(key = "espresso_${espressoFeatureItem.id}") {
                    EspressoInkFeatureSpread(
                        item = espressoFeatureItem,
                        language = lang,
                        onOpen = { onOpenV2Item(espressoFeatureItem) },
                        onShare = { shareItem(espressoFeatureItem) }
                    )
                }
            }

            // 7. LAPORAN LANJUTAN (05 – 12)
            if (additionalItems.isNotEmpty()) {
                item(key = "additional_band") {
                    EditorialFolioBand(verticalPadding = 16.dp) {
                        Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            CategoryKicker(
                                label = if (isId) "LAPORAN LANJUTAN" else "ADDITIONAL DISPATCHES",
                                squareColor = p.accentNavy
                            )
                            Text(
                                text = if (isId) "Berita & Riset Tambahan" else "Further Reading & Research",
                                style = MaterialTheme.typography.headlineLarge.copy(fontFamily = NewsreaderSerif),
                                color = p.inkPrimary
                            )
                        }
                        Spacer(Modifier.height(10.dp))
                        HairlineDivider()

                        val startNum = indexPrimaryItems.size + 1
                        additionalItems.forEachIndexed { idx, item ->
                            BroadsheetNumberedIndexRow(
                                number = startNum + idx,
                                item = item,
                                language = lang,
                                accent = if (idx % 2 == 0) p.accentNavy else p.accentWorld,
                                onOpen = { onOpenV2Item(item) }
                            )
                            if (idx < additionalItems.lastIndex) {
                                HairlineDivider()
                            }
                        }
                    }
                }
            }

            // 8. CLEAN FINITE EDITION FOOTER
            if (heroItem != null) {
                item(key = "edition_footer") {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 24.dp, vertical = 28.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        DoubleHairlineRule()
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = "◆  ${if (isId) "AKHIR EDISI" else "END OF EDITION"} · ${currentCycle.timeWib}  ◆",
                            style = MaterialTheme.typography.labelMedium.copy(letterSpacing = 1.4.sp),
                            color = p.mastheadRed
                        )
                        Text(
                            text = if (isId) {
                                "Anda telah menuntaskan edisi ${if (state.briefingEnvironment == BriefingEnvironment.GENERAL) "General" else "Personal"}. Pembaruan siklus berikutnya dijadwalkan pukul $nextCycleTime."
                            } else {
                                "You have finished the ${if (state.briefingEnvironment == BriefingEnvironment.GENERAL) "General" else "Personal"} edition. Next scheduled cycle is at $nextCycleTime."
                            },
                            style = MaterialTheme.typography.bodySmall.copy(
                                fontFamily = NewsreaderSerif,
                                fontStyle = FontStyle.Italic,
                                textAlign = TextAlign.Center,
                                lineHeight = 19.sp
                            ),
                            color = p.inkSecondary
                        )
                        Spacer(Modifier.height(4.dp))
                        val nextEnv = if (state.briefingEnvironment == BriefingEnvironment.GENERAL) {
                            BriefingEnvironment.PERSONAL
                        } else {
                            BriefingEnvironment.GENERAL
                        }
                        OutlinedButton(
                            onClick = { onSelectEnvironment(nextEnv) },
                            shape = RoundedCornerShape(3.dp),
                            border = BorderStroke(0.85.dp, p.ruleStrong)
                        ) {
                            Text(
                                text = if (nextEnv == BriefingEnvironment.PERSONAL) {
                                    if (isId) "Lanjut ke Personal · Jurnal Intelektual →" else "Continue to Personal · Journal →"
                                } else {
                                    if (isId) "Kembali ke General · Dunia →" else "Return to General · World →"
                                },
                                style = MaterialTheme.typography.labelMedium,
                                color = p.inkPrimary
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun FlagshipHeroHeadlineSpread(
    item: V2BriefingItem,
    language: AppLanguage,
    isSaved: Boolean,
    onOpen: () -> Unit,
    onToggleSave: () -> Unit,
    onShare: () -> Unit
) {
    val p = LocalRailyPaper.current
    val isId = language == AppLanguage.ID
    var photoFailed by remember(item.imageUrl) { mutableStateOf(false) }
    val showPhoto = !item.imageUrl.isNullOrBlank() && !photoFailed
    val fullDate = remember(item.publishedDate, language) {
        IntelligenceV2Fetcher.formatHumanDate(item.publishedDate, language)
    }
    val leadParagraph = remember(item.id, language) {
        item.whatHappened(language)
            .split(Regex("\\n{2,}"))
            .firstOrNull { it.isNotBlank() && !it.equals(item.headline(language), ignoreCase = true) }
            .orEmpty()
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onOpen)
    ) {
        // Hero Photo / Typographic Cover with High-Contrast Multi-Stop Editorial Scrim
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(4f / 3f)
                .background(p.invertedBg)
        ) {
            if (showPhoto) {
                AsyncImage(
                    model = item.imageUrl,
                    contentDescription = item.headline(language),
                    contentScale = ContentScale.Crop,
                    onError = { photoFailed = true },
                    modifier = Modifier.fillMaxSize()
                )
            } else {
                // Rich editorial gradient fallback if hero story has no photo
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.linearGradient(
                                listOf(
                                    p.invertedBg,
                                    Color(0xFF2B1C1E),
                                    Color(0xFF142230)
                                )
                            )
                        )
                )
            }

            // Deep multi-stop editorial scrim ensuring razor-sharp headline legibility over any image
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            colorStops = arrayOf(
                                0.0f to Color.Black.copy(alpha = 0.20f),
                                0.36f to Color.Black.copy(alpha = 0.50f),
                                0.72f to Color.Black.copy(alpha = 0.86f),
                                1.0f to Color.Black.copy(alpha = 0.95f)
                            )
                        )
                    )
            )

            // Top-right action pills (Share + Bookmark)
            Row(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(12.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(RoundedCornerShape(4.dp))
                        .background(Color.Black.copy(alpha = 0.52f))
                        .clickable(onClick = onShare),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Share,
                        contentDescription = if (isId) "Bagikan" else "Share",
                        tint = Color.White,
                        modifier = Modifier.size(18.dp)
                    )
                }
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(RoundedCornerShape(4.dp))
                        .background(Color.Black.copy(alpha = 0.52f))
                        .clickable(onClick = onToggleSave),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = if (isSaved) Icons.Rounded.Bookmark else Icons.Outlined.BookmarkBorder,
                        contentDescription = if (isId) "Simpan" else "Save",
                        tint = if (isSaved) p.mastheadRed else Color.White,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }

            // Bottom Overlay Headline Block
            Column(
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 18.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .width(20.dp)
                            .height(2.5.dp)
                            .background(p.mastheadRed)
                    )
                    Text(
                        text = item.sourceName.uppercase(),
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 1.1.sp
                        ),
                        color = Color(0xFFF6EFE4),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                }

                Text(
                    text = item.headline(language),
                    style = MaterialTheme.typography.headlineLarge.copy(
                        fontFamily = NewsreaderSerif,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 27.sp,
                        lineHeight = 33.sp
                    ),
                    color = Color.White,
                    maxLines = 4,
                    overflow = TextOverflow.Ellipsis
                )

                if (fullDate.isNotBlank()) {
                    Text(
                        text = fullDate,
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontWeight = FontWeight.Medium,
                            letterSpacing = 0.4.sp
                        ),
                        color = Color(0xFFE0B475)
                    )
                }
            }
        }

        // Drop-Cap Justified Editorial Lead + Clean Footer Bar
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(p.paperElevated.copy(alpha = if (p.isDark) 0.70f else 0.64f))
                .padding(horizontal = 20.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (leadParagraph.isNotBlank()) {
                EditorialDropCapText(text = leadParagraph)
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = fullDate.ifBlank { item.sourceName },
                    style = MaterialTheme.typography.labelSmall,
                    color = p.inkSecondary
                )
                Text(
                    text = if (isId) "BACA LENGKAP  →" else "READ FULL STORY  →",
                    style = MaterialTheme.typography.labelMedium.copy(
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 0.6.sp
                    ),
                    color = p.mastheadRed
                )
            }
        }
        HairlineDivider()
    }
}

@Composable
private fun BroadsheetTwoColumnSpread(
    left: V2BriefingItem,
    right: V2BriefingItem?,
    language: AppLanguage,
    onOpen: (V2BriefingItem) -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 18.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(IntrinsicSize.Min)
                .padding(vertical = 14.dp),
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            BroadsheetCompactColumnCell(
                item = left,
                language = language,
                accent = LocalRailyPaper.current.accentNavy,
                onClick = { onOpen(left) },
                modifier = Modifier.weight(1f)
            )
            if (right != null) {
                VerticalHairlineDivider(modifier = Modifier.fillMaxHeight())
                BroadsheetCompactColumnCell(
                    item = right,
                    language = language,
                    accent = LocalRailyPaper.current.mastheadRed,
                    onClick = { onOpen(right) },
                    modifier = Modifier.weight(1f)
                )
            }
        }
        HairlineDivider()
    }
}

@Composable
private fun BroadsheetCompactColumnCell(
    item: V2BriefingItem,
    language: AppLanguage,
    accent: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val p = LocalRailyPaper.current
    var imgFailed by remember(item.imageUrl) { mutableStateOf(false) }
    val showThumb = !item.imageUrl.isNullOrBlank() && !imgFailed
    val cleanDate = remember(item.publishedDate, language) {
        IntelligenceV2Fetcher.formatCompactDate(item.publishedDate, language)
    }
    val snippet = remember(item.id, language) {
        item.whatHappened(language)
            .split(Regex("\\n{2,}"))
            .firstOrNull { it.isNotBlank() }
            .orEmpty()
    }

    Column(
        modifier = modifier.clickable(onClick = onClick),
        verticalArrangement = Arrangement.spacedBy(7.dp)
    ) {
        CategoryKicker(
            label = item.sourceName,
            squareColor = accent
        )
        if (showThumb) {
            AsyncImage(
                model = item.imageUrl,
                contentDescription = item.headline(language),
                contentScale = ContentScale.Crop,
                onError = { imgFailed = true },
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(16f / 10f)
                    .clip(RoundedCornerShape(2.dp))
                    .background(p.paperDeep)
            )
        }
        Text(
            text = item.headline(language),
            style = MaterialTheme.typography.titleLarge.copy(
                fontFamily = NewsreaderSerif,
                lineHeight = 23.sp
            ),
            color = p.inkPrimary,
            maxLines = 4,
            overflow = TextOverflow.Ellipsis
        )
        if (snippet.isNotBlank() && !snippet.equals(item.headline(language), ignoreCase = true)) {
            Text(
                text = snippet,
                style = MaterialTheme.typography.bodySmall.copy(
                    fontFamily = PublicSans,
                    textAlign = TextAlign.Justify,
                    textIndent = TextIndent(firstLine = 16.sp),
                    lineBreak = LineBreak.Paragraph,
                    lineHeight = 18.sp
                ),
                color = p.inkSecondary,
                maxLines = 4,
                overflow = TextOverflow.Ellipsis
            )
        }
        if (cleanDate.isNotBlank()) {
            Text(
                text = cleanDate,
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Medium),
                color = p.inkMuted,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun BroadsheetNumberedIndexRow(
    number: Int,
    item: V2BriefingItem,
    language: AppLanguage,
    accent: Color,
    onOpen: () -> Unit
) {
    val p = LocalRailyPaper.current
    var imgFailed by remember(item.imageUrl) { mutableStateOf(false) }
    val showThumb = !item.imageUrl.isNullOrBlank() && !imgFailed
    val cleanDate = remember(item.publishedDate, language) {
        IntelligenceV2Fetcher.formatCompactDate(item.publishedDate, language)
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onOpen)
            .padding(vertical = 14.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.Top
    ) {
        EditorialIndexNumber(index = number, color = accent.copy(alpha = 0.85f))

        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            CategoryKicker(
                label = item.sourceName,
                squareColor = accent
            )
            Text(
                text = item.headline(language),
                style = MaterialTheme.typography.titleLarge.copy(
                    fontFamily = NewsreaderSerif,
                    lineHeight = 24.sp
                ),
                color = p.inkPrimary,
                maxLines = 3,
                overflow = TextOverflow.Ellipsis
            )
            // Dedicated full non-truncating date + optional clean tag row
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (cleanDate.isNotBlank()) {
                    Text(
                        text = cleanDate,
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Medium),
                        color = p.inkMuted,
                        maxLines = 1
                    )
                }
                val tag = item.statusLabel(language).trim()
                if (tag.isNotBlank()) {
                    Text(
                        text = "·  $tag",
                        style = MaterialTheme.typography.labelSmall,
                        color = accent,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }

        if (showThumb) {
            AsyncImage(
                model = item.imageUrl,
                contentDescription = item.headline(language),
                contentScale = ContentScale.Crop,
                onError = { imgFailed = true },
                modifier = Modifier
                    .size(width = 82.dp, height = 64.dp)
                    .clip(RoundedCornerShape(3.dp))
                    .background(p.paperDeep)
            )
        }
    }
}

@Composable
private fun EspressoInkFeatureSpread(
    item: V2BriefingItem,
    language: AppLanguage,
    onOpen: () -> Unit,
    onShare: () -> Unit
) {
    val isId = language == AppLanguage.ID
    val uriHandler = LocalUriHandler.current
    val fullDate = remember(item.publishedDate, language) {
        IntelligenceV2Fetcher.formatHumanDate(item.publishedDate, language)
    }
    val summary = remember(item.id, language) {
        item.whatHappened(language)
            .split(Regex("\\n{2,}"))
            .firstOrNull { it.isNotBlank() }
            .orEmpty()
    }

    FullBleedInkBand(
        accentBarColor = Color(0xFFD1A054),
        onClick = onOpen
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            CategoryKicker(
                label = item.sourceName.uppercase(),
                squareColor = Color(0xFFD1A054)
            )
            Text(
                text = item.headline(language),
                style = MaterialTheme.typography.headlineLarge.copy(
                    fontFamily = NewsreaderSerif,
                    fontSize = 26.sp,
                    lineHeight = 32.sp
                ),
                color = Color(0xFFF6F1E7)
            )
            if (fullDate.isNotBlank()) {
                Text(
                    text = fullDate,
                    style = MaterialTheme.typography.labelMedium,
                    color = Color(0xFFD1A054)
                )
            }
            if (summary.isNotBlank() && !summary.equals(item.headline(language), ignoreCase = true)) {
                Text(
                    text = summary,
                    style = MaterialTheme.typography.bodyMedium.copy(
                        fontFamily = PublicSans,
                        textAlign = TextAlign.Justify,
                        textIndent = TextIndent(firstLine = 22.sp),
                        lineBreak = LineBreak.Paragraph,
                        lineHeight = 22.sp
                    ),
                    color = Color(0xFFDAD2C6),
                    maxLines = 5,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Spacer(Modifier.height(4.dp))
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(0.75.dp)
                    .background(Color(0x33F3EDE2))
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = if (isId) "BACA LENGKAP  →" else "READ FULL STORY  →",
                    style = MaterialTheme.typography.labelMedium.copy(
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 0.9.sp
                    ),
                    color = Color(0xFFD1A054)
                )
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Icon(
                        imageVector = Icons.Outlined.Share,
                        contentDescription = if (isId) "Bagikan" else "Share",
                        tint = Color(0xFFD1A054),
                        modifier = Modifier.size(18.dp).clickable(onClick = onShare)
                    )
                    Icon(
                        imageVector = Icons.AutoMirrored.Outlined.OpenInNew,
                        contentDescription = if (isId) "Situs Asli" else "Original Site",
                        tint = Color(0xFFD1A054),
                        modifier = Modifier.size(18.dp).clickable { runCatching { uriHandler.openUri(item.sourceUrl) } }
                    )
                }
            }
        }
    }
}
