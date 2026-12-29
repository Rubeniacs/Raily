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
import com.example.data.catalog.DemoEditionCatalog
import com.example.data.remote.LiveNewsArticle
import com.example.domain.AppLanguage
import com.example.domain.BriefingEnvironment
import com.example.domain.CadenceFilter
import com.example.domain.EditionCycle
import com.example.domain.EditorialArticle
import com.example.domain.EditorialVideoBriefing
import com.example.ui.MeridianUiState
import com.example.ui.components.BroadsheetNavTab
import com.example.ui.components.CategoryKicker
import com.example.ui.components.DoubleHairlineRule
import com.example.ui.components.EditorialFilterChip
import com.example.ui.components.EditorialPaperBox
import com.example.ui.components.EditorialStamp
import com.example.ui.components.HairlineDivider
import com.example.ui.components.InvertedEditorialBox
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
 * Finite morning/8-hour reading experience with strictly separated General & Personal environments,
 * Harian / Bulanan cadence filter, verified Vico visualizations, curated Video Briefing, and finite colophon.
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

    val allDemoArticles = remember(state.openSource) {
        DemoEditionCatalog.buildArticles(state.openSource)
    }

    val filteredArticles = remember(allDemoArticles, state.briefingEnvironment, state.selectedCadence, state.searchQuery) {
        val q = state.searchQuery.trim()
        allDemoArticles.filter { article ->
            val envMatch = article.environment == state.briefingEnvironment
            val cadenceMatch = state.selectedCadence == null || article.cadence == state.selectedCadence
            val queryMatch = q.isBlank() ||
                article.headlineId.contains(q, ignoreCase = true) ||
                article.headlineEn.contains(q, ignoreCase = true) ||
                article.institutionBadge.contains(q, ignoreCase = true) ||
                article.pillarId.contains(q, ignoreCase = true)
            envMatch && cadenceMatch && queryMatch
        }
    }

    val totalReadMinutes = remember(filteredArticles) {
        filteredArticles.sumOf { it.readMinutes }.coerceAtLeast(5)
    }

    val leadArticle = filteredArticles.firstOrNull()
    val twoColPairs = filteredArticles.drop(1).chunked(2)
    val spotlightVizArticle = filteredArticles.firstOrNull { it.visualization != null }
    val featuredVideo = if (state.briefingEnvironment == BriefingEnvironment.GENERAL) {
        DemoEditionCatalog.curatedVideos.first()
    } else {
        DemoEditionCatalog.curatedVideos.last()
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
            top = contentPadding.calculateTopPadding() + 6.dp,
            bottom = contentPadding.calculateBottomPadding() + 28.dp,
            start = 18.dp,
            end = 18.dp
        )
    ) {
        // 1. Broadsheet Newspaper Masthead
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

                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(
                            onClick = onToggleBedtime,
                            modifier = Modifier
                                .size(38.dp)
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
                            modifier = Modifier.size(38.dp)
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
                        .padding(top = 2.dp, bottom = 3.dp)
                )

                Text(
                    text = "${if (isId) currentCycle.labelId.uppercase() else currentCycle.labelEn.uppercase()} · ${currentCycle.timeWib} · ~$totalReadMinutes ${if (isId) "MNT BACA" else "MIN READ"}",
                    style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 0.9.sp),
                    color = p.inkMuted,
                    textAlign = TextAlign.Center,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 8.dp)
                )

                DoubleHairlineRule(strongTop = true)

                // Strictly Separated Editorial Environments: General vs Personal
                Row(
                    modifier = Modifier.fillMaxWidth(),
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

                // Non-weather live data wire bar
                OpenSourceStatusBar(
                    language = lang,
                    feedStates = state.openSource.feedStates,
                    isRefreshing = state.isRefreshingFeeds,
                    onRefresh = onRefreshFeeds,
                    onOpenDetails = onOpenSourcesSheet
                )
                HairlineDivider()
            }
        }

        // Expandable Search Input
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
                                            if (isId) "Cari Kongres AS, Tiongkok, Maine, APBN, buku, AI…"
                                            else "Search US Congress, China, Maine, APBN, books, AI…",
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
                    }
                }
            }
        }

        // 2. Editorial Orientation + Strictly Daily / Monthly Filter Bar
        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 12.dp, bottom = 10.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    EditorialStamp(
                        text = if (isId) "EDISI DEMONSTRASI · FASE 2" else "DEMONSTRATION EDITION · PHASE 2",
                        accentColor = p.accentOchre,
                        backgroundColor = p.accentOchreBg
                    )
                    // Strictly Harian & Bulanan filter chips only (confirmed A3)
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
                        if (isId) "Apa yang terjadi di dunia, institusi mana yang bertanggung jawab, bagaimana mekanismenya, dan mengapa itu penting hari ini."
                        else "What changed in the world, which institutions are responsible, how the mechanism works, and why it matters."
                    } else {
                        if (isId) "Esai intelektual terpilih mengenai ekonomi politik, sejarah institusi, buku, data, teknologi, budaya, dan temuan lintas disiplin."
                        else "Curated intellectual journalism across political economy, institutional history, books, charts, technology, culture, and serendipity."
                    },
                    style = MaterialTheme.typography.bodySmall.copy(
                        fontFamily = NewsreaderSerif,
                        fontStyle = FontStyle.Italic,
                        lineHeight = 19.sp
                    ),
                    color = p.inkSecondary
                )
                HairlineDivider()
            }
        }

        // 3. Lead Feature Article (Full-Width Broadsheet Lead)
        if (leadArticle != null) {
            item(key = "lead_${leadArticle.id}") {
                LeadEditorialCard(
                    language = lang,
                    article = leadArticle,
                    isSaved = state.savedEditorialIds.contains(leadArticle.id),
                    onRead = { onOpenEditorialArticle(leadArticle) },
                    onToggleSave = { onToggleSaveEditorial(leadArticle.id) }
                )
                HairlineDivider()
            }
        }

        // 4. Remaining Curated Articles in 2-Column Broadsheet Grid (Hairline Vertical Divider)
        items(
            items = twoColPairs,
            key = { pair -> "grid_${pair.first().id}" }
        ) { pair ->
            TwoColumnEditorialGridRow(
                language = lang,
                left = pair[0],
                right = pair.getOrNull(1),
                savedIds = state.savedEditorialIds,
                onOpen = onOpenEditorialArticle
            )
            HairlineDivider()
        }

        // 5. Inline Verified Data Journalism Spotlight (Vico Chart)
        if (spotlightVizArticle?.visualization != null && state.searchQuery.isBlank()) {
            item(key = "viz_spotlight_${spotlightVizArticle.id}") {
                val viz = spotlightVizArticle.visualization
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        CategoryKicker(
                            label = if (isId) "Visualisasi Data Terverifikasi" else "Verified Data Journalism",
                            squareColor = p.accentWorld
                        )
                        Text(
                            text = if (isId) "BUKA ESAI →" else "OPEN ESSAY →",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = p.mastheadRed,
                            modifier = Modifier.clickable { onOpenEditorialArticle(spotlightVizArticle) }
                        )
                    }
                    VerifiedSeriesChartCard(
                        series = viz.series,
                        accent = p.mastheadRed,
                        isBarChart = viz.isBarChart
                    )
                    Text(
                        text = "${viz.caption(lang)} (${viz.sourceName}, ${viz.dataDate})",
                        style = MaterialTheme.typography.labelSmall,
                        color = p.inkMuted
                    )
                }
                HairlineDivider()
            }
        }

        // 6. Curated Video Briefing Module (Permission-Safe Official Source Link + Indonesian Context)
        if (state.searchQuery.isBlank()) {
            item(key = "video_${featuredVideo.id}") {
                Spacer(Modifier.height(14.dp))
                VideoBriefingCard(language = lang, video = featuredVideo)
                Spacer(Modifier.height(14.dp))
            }
        }

        // 7. Live Open-Source Wire (GDELT DOC 2.0 — Real Live Headlines with Readability4J Reader)
        if (state.briefingEnvironment == BriefingEnvironment.GENERAL && liveGdeltArticles.isNotEmpty() && state.searchQuery.isBlank()) {
            item(key = "live_gdelt_strip") {
                LiveGdeltWireModule(
                    language = lang,
                    articles = liveGdeltArticles.take(4),
                    onOpenArticle = onOpenLiveArticle
                )
            }
        }

        // 8. Finite Edition Colophon ("Akhir Edisi" — Zero Infinite Scroll!)
        item(key = "edition_colophon") {
            Spacer(Modifier.height(16.dp))
            DoubleHairlineRule(strongTop = true)
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 18.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = if (isId) "AKHIR EDISI · ${currentCycle.timeWib}" else "END OF EDITION · ${currentCycle.timeWib}",
                    style = MaterialTheme.typography.labelMedium.copy(letterSpacing = 1.2.sp),
                    color = p.mastheadRed
                )
                Text(
                    text = if (isId) "Anda telah menyelesaikan bacaan ${if (state.briefingEnvironment == BriefingEnvironment.GENERAL) "General" else "Personal"}. Pembaruan siklus 8 jam berikutnya dijadwalkan pukul $nextCycleTime."
                    else "You have reached the end of this ${state.briefingEnvironment.labelEn} edition. Next 8-hour publication cycle: $nextCycleTime.",
                    style = MaterialTheme.typography.bodySmall,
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

@Composable
private fun LeadEditorialCard(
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
            .padding(vertical = 14.dp)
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
            IconButton(onClick = onToggleSave, modifier = Modifier.size(34.dp)) {
                Icon(
                    imageVector = if (isSaved) Icons.Rounded.Bookmark else Icons.Outlined.BookmarkBorder,
                    contentDescription = "Save article",
                    tint = if (isSaved) p.mastheadRed else p.inkMuted,
                    modifier = Modifier.size(18.dp)
                )
            }
        }

        Spacer(Modifier.height(4.dp))

        Text(
            text = article.headline(language),
            style = MaterialTheme.typography.displayMedium.copy(
                fontSize = 25.sp,
                lineHeight = 30.sp
            ),
            color = p.inkPrimary
        )

        Spacer(Modifier.height(6.dp))

        Text(
            text = article.leadSummary(language),
            style = MaterialTheme.typography.bodyMedium.copy(lineHeight = 21.sp),
            color = p.inkSecondary
        )

        Spacer(Modifier.height(10.dp))

        // Institutional & Legislative/Executive status cue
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
                text = if (isId) "BACA LENGKAP & SUMBER →" else "READ FULL BRIEFING →",
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                color = p.mastheadRed
            )
        }
    }
}

@Composable
private fun TwoColumnEditorialGridRow(
    language: AppLanguage,
    left: EditorialArticle,
    right: EditorialArticle?,
    savedIds: Set<String>,
    onOpen: (EditorialArticle) -> Unit
) {
    Row(
        modifier = Modifier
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
                .padding(top = 12.dp, bottom = 12.dp, end = 10.dp)
        )

        VerticalHairlineDivider(modifier = Modifier.padding(vertical = 10.dp))

        if (right != null) {
            CompactArticleColumnCell(
                language = language,
                article = right,
                isSaved = savedIds.contains(right.id),
                onClick = { onOpen(right) },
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
        Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
            CategoryKicker(label = article.pillar(language), squareColor = accent)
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
                text = "${article.readMinutes} ${if (isId) "mnt" else "min"} · ${article.alternativeLinks.size} ${if (isId) "sumber" else "sources"}",
                style = MaterialTheme.typography.labelSmall,
                color = p.inkMuted,
                maxLines = 1
            )
            if (isSaved) {
                Icon(Icons.Rounded.Bookmark, contentDescription = null, tint = p.mastheadRed, modifier = Modifier.size(13.dp))
            }
        }
    }
}

@Composable
fun VideoBriefingCard(
    language: AppLanguage,
    video: EditorialVideoBriefing,
    modifier: Modifier = Modifier
) {
    val p = LocalRailyPaper.current
    val isId = language == AppLanguage.ID
    val uriHandler = LocalUriHandler.current

    InvertedEditorialBox(
        modifier = modifier.fillMaxWidth(),
        onClick = { runCatching { uriHandler.openUri(video.url) } },
        contentPadding = 18.dp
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
            Icon(Icons.Outlined.PlayCircle, contentDescription = null, tint = p.accentOchre, modifier = Modifier.size(20.dp))
        }
        Spacer(Modifier.height(8.dp))
        Text(
            text = video.title(language),
            style = MaterialTheme.typography.headlineMedium,
            color = p.invertedInk
        )
        Spacer(Modifier.height(4.dp))
        Text(
            text = "${video.publisher} · ${video.durationLabel}",
            style = MaterialTheme.typography.labelSmall,
            color = p.accentOchre
        )
        Spacer(Modifier.height(8.dp))
        Text(
            text = video.explanation(language),
            style = MaterialTheme.typography.bodySmall.copy(lineHeight = 19.sp),
            color = p.invertedInkSoft
        )
        Spacer(Modifier.height(8.dp))
        HairlineDivider(color = p.invertedRule)
        Spacer(Modifier.height(8.dp))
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
    onOpenArticle: (LiveNewsArticle) -> Unit
) {
    val p = LocalRailyPaper.current
    val isId = language == AppLanguage.ID
    val printPhotoFilter = remember {
        val matrix = ColorMatrix().apply { setToSaturation(0.22f) }
        ColorFilter.colorMatrix(matrix)
    }

    Column(modifier = Modifier.fillMaxWidth()) {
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
                            .clip(RoundedCornerShape(1.dp))
                            .border(0.75.dp, p.rule, RoundedCornerShape(1.dp))
                            .background(p.paperElevated)
                    )
                }
            }
            if (idx != articles.lastIndex) HairlineDivider()
        }
    }
}
