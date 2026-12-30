package com.example.ui.editorial

import android.content.Intent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Article
import androidx.compose.material.icons.automirrored.outlined.OpenInNew
import androidx.compose.material.icons.outlined.Bedtime
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.EditNote
import androidx.compose.material.icons.outlined.Refresh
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
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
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
import com.example.domain.V2BriefingItem
import com.example.ui.MeridianUiState
import com.example.ui.components.BroadsheetNavTab
import com.example.ui.components.DoubleHairlineRule
import com.example.ui.components.EditorialFilterChip
import com.example.ui.components.HairlineDivider
import com.example.ui.components.LanguageSwitchBar
import com.example.ui.theme.LocalRailyPaper
import com.example.ui.theme.NewsreaderSerif
import com.example.ui.theme.PublicSans
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

/**
 * Single-Page Continuous Scrolling Feed (v2.0.0 body) paired with the upgraded
 * classic crimson serif `The Raily` masthead (`ID | EN`, date, theme/search icons,
 * `◆ EDISI PAGI · 06:00 WIB ◆` with zero reading-duration text, and `General · Dunia` |
 * `Personal · Jurnal` tabs — zero open-source bar, zero bottom tabs).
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
    val uriHandler = LocalUriHandler.current
    val context = LocalContext.current

    var searchExpanded by remember { mutableStateOf(false) }
    var showSavedDrawer by remember { mutableStateOf(false) }
    val expandedCaptions = remember { mutableStateMapOf<String, Boolean>() }

    val currentCycle = remember {
        val hour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
        when {
            hour in 6..13 -> EditionCycle.MORNING_06
            hour in 14..21 -> EditionCycle.AFTERNOON_14
            else -> EditionCycle.EVENING_22
        }
    }

    val headerDate = remember(lang) {
        val locale = if (isId) Locale.forLanguageTag("id-ID") else Locale.US
        SimpleDateFormat("EEEE, d MMM yyyy", locale).format(Date()).uppercase(locale)
    }

    // Use strictly the sanitized V2 stream — never merge legacy cached objects
    val allCombinedItems = state.v2Edition.items

    // Native language stream: ID shows Bahasa Indonesia posts; EN shows English posts
    val languageMatchedItems = remember(allCombinedItems, lang) {
        val targetLang = if (isId) "id" else "en"
        val exactLang = allCombinedItems.filter {
            it.contentLang.equals(targetLang, ignoreCase = true) ||
                it.contentLang.equals("both", ignoreCase = true)
        }
        if (exactLang.isNotEmpty()) exactLang else allCombinedItems
    }

    // Separate General · Dunia (World, Government, Economy, Tech) vs Personal · Jurnal (Science, Research, Essays)
    val environmentItems = remember(languageMatchedItems, state.briefingEnvironment) {
        val personalSections = setOf(BriefingSection.SCIENCE_TODAY, BriefingSection.RESEARCH_DESK)
        val matched = if (state.briefingEnvironment == BriefingEnvironment.GENERAL) {
            languageMatchedItems.filter { it.section !in personalSections && it.categoryCode !in setOf("H", "J") }
        } else {
            languageMatchedItems.filter { it.section in personalSections || it.categoryCode in setOf("H", "J") }
        }
        if (matched.size >= 3) matched else languageMatchedItems
    }

    val query = state.searchQuery.trim()
    val filteredStream = remember(environmentItems, allCombinedItems, state.selectedCadence, query) {
        val pool = if (query.isNotBlank()) allCombinedItems else environmentItems
        pool.filter { item ->
            val cadenceMatch = state.selectedCadence == null || item.cadence == state.selectedCadence
            val queryMatch = query.isBlank() ||
                item.headlineId.contains(query, ignoreCase = true) ||
                item.headlineEn.contains(query, ignoreCase = true) ||
                item.sourceName.contains(query, ignoreCase = true) ||
                item.whatHappenedId.contains(query, ignoreCase = true) ||
                item.whatHappenedEn.contains(query, ignoreCase = true)
            cadenceMatch && queryMatch
        }
    }

    var visibleCount by remember(filteredStream.size, state.selectedCadence, state.briefingEnvironment, query, lang) {
        mutableIntStateOf(12.coerceAtMost(filteredStream.size.coerceAtLeast(12)))
    }
    val visibleItems = remember(filteredStream, visibleCount) {
        filteredStream.take(visibleCount)
    }

    val savedPosts = remember(allCombinedItems, state.savedEditorialIds, state.researchNotes) {
        allCombinedItems.filter {
            state.savedEditorialIds.contains(it.id) || state.researchNotes.containsKey(it.id)
        }
    }

    fun shareItem(item: V2BriefingItem) {
        val shareText = "${item.headline(lang)}\n\n${item.sourceName}\n${item.sourceUrl}"
        val sendIntent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_SUBJECT, item.headline(lang))
            putExtra(Intent.EXTRA_TEXT, shareText)
        }
        runCatching {
            context.startActivity(Intent.createChooser(sendIntent, null))
        }
    }

    // PULL-TO-REFRESH + UNIFIED CONTINUOUS VERTICAL FEED (exact v2.0.0 body under the new masthead)
    PullToRefreshBox(
        isRefreshing = state.isRefreshingFeeds && visibleItems.isNotEmpty(),
        onRefresh = onRefreshFeeds,
        modifier = Modifier
            .fillMaxSize()
            .padding(top = contentPadding.calculateTopPadding())
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .navigationBarsPadding()
                .testTag("briefing_list"),
            contentPadding = PaddingValues(bottom = 32.dp)
        ) {
            // UPGRADED TOP MASTHEAD (Matches user's chosen header — ZERO reading-duration text & ZERO 5/6 bar!)
            item(key = "raily_masthead_top") {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(p.paperElevated.copy(alpha = if (p.isDark) 0.86f else 0.82f))
                ) {
                    // Top Utility Row: [ID | EN]  RABU, 30 DES 2026   [Saved] [Theme] [Search]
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
                            IconButton(
                                onClick = { showSavedDrawer = true },
                                modifier = Modifier.size(32.dp)
                            ) {
                                Icon(
                                    imageVector = if (savedPosts.isNotEmpty()) Icons.Rounded.Bookmark else Icons.Outlined.BookmarkBorder,
                                    contentDescription = if (isId) "Tersimpan" else "Saved",
                                    tint = if (savedPosts.isNotEmpty()) p.mastheadRed else p.inkPrimary,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                            IconButton(
                                onClick = onToggleBedtime,
                                modifier = Modifier.size(32.dp)
                            ) {
                                Icon(
                                    imageVector = if (isBedtime) Icons.Outlined.WbSunny else Icons.Outlined.Bedtime,
                                    contentDescription = if (isId) "Tema" else "Theme",
                                    tint = p.inkPrimary,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                            IconButton(
                                onClick = { searchExpanded = !searchExpanded },
                                modifier = Modifier.size(32.dp)
                            ) {
                                Icon(
                                    imageVector = if (searchExpanded) Icons.Outlined.Close else Icons.Outlined.Search,
                                    contentDescription = if (isId) "Cari" else "Search",
                                    tint = p.inkPrimary,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }

                    // Crimson Serif Masthead: The Raily + ◆ EDISI PAGI · 06:00 WIB ◆ (no reading duration!)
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

                    // Environment Switcher: General · Dunia  |  Personal · Jurnal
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

                    // Horizon Filter Chips (Semua | Harian | Bulanan — exact v2.0.0)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 9.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        EditorialFilterChip(
                            label = if (isId) "Semua" else "All",
                            selected = state.selectedCadence == null,
                            onClick = { state.selectedCadence?.let { onToggleCadence(it) } }
                        )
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

                    // Expandable Search Bar
                    AnimatedVisibility(visible = searchExpanded) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(start = 16.dp, end = 16.dp, bottom = 10.dp)
                                .background(p.paper, RoundedCornerShape(6.dp))
                                .border(0.75.dp, p.rule, RoundedCornerShape(6.dp))
                                .padding(horizontal = 12.dp, vertical = 9.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Search,
                                contentDescription = null,
                                tint = p.inkMuted,
                                modifier = Modifier.size(16.dp)
                            )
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
                                            text = if (isId) "Cari berita, riset, atau perusahaan..."
                                            else "Search stories, research, or companies...",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = p.inkMuted
                                        )
                                    }
                                    inner()
                                }
                            )
                            if (state.searchQuery.isNotEmpty()) {
                                Icon(
                                    imageVector = Icons.Outlined.Close,
                                    contentDescription = null,
                                    tint = p.inkMuted,
                                    modifier = Modifier
                                        .size(16.dp)
                                        .clickable { onSearchChange("") }
                                )
                            }
                        }
                    }

                    HairlineDivider()
                }
            }

            // EXACT v2.0.0 BODY: CONTINUOUS IG-STYLE EDITORIAL SCROLLING FEED
            if (visibleItems.isEmpty()) {
                item {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 28.dp, vertical = 72.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        if (state.isRefreshingFeeds) {
                            CircularProgressIndicator(
                                color = p.mastheadRed,
                                strokeWidth = 2.dp,
                                modifier = Modifier.size(28.dp)
                            )
                            Text(
                                text = if (isId) "Menyiapkan feed terbaru..." else "Preparing your latest feed...",
                                style = MaterialTheme.typography.bodyMedium,
                                color = p.inkSecondary
                            )
                        } else {
                            Text(
                                text = if (isId) "Belum ada kiriman yang cocok" else "No matching stories found",
                                style = MaterialTheme.typography.headlineSmall.copy(fontFamily = NewsreaderSerif),
                                color = p.inkPrimary,
                                textAlign = TextAlign.Center
                            )
                            Button(
                                onClick = onRefreshFeeds,
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = p.mastheadRed,
                                    contentColor = Color.White
                                ),
                                shape = RoundedCornerShape(4.dp)
                            ) {
                                Text(
                                    text = if (isId) "Muat Ulang" else "Reload Feed",
                                    style = MaterialTheme.typography.labelLarge
                                )
                            }
                        }
                    }
                }
            } else {
                itemsIndexed(visibleItems, key = { idx, it -> "${it.id}_$idx" }) { index, item ->
                    if (index >= visibleItems.size - 3 && visibleCount < filteredStream.size) {
                        LaunchedEffect(visibleCount, filteredStream.size) {
                            visibleCount = (visibleCount + 10).coerceAtMost(filteredStream.size)
                        }
                    }

                    val isExpanded = expandedCaptions[item.id] == true
                    IgEditorialFeedPost(
                        item = item,
                        language = lang,
                        postIndex = index,
                        isSaved = state.savedEditorialIds.contains(item.id),
                        hasNote = state.researchNotes[item.id]?.noteText?.isNotBlank() == true,
                        isCaptionExpanded = isExpanded,
                        onToggleExpandCaption = { expandedCaptions[item.id] = !isExpanded },
                        onOpenPost = { onOpenV2Item(item) },
                        onToggleSave = { onToggleSaveEditorial(item.id) },
                        onShare = { shareItem(item) },
                        onOpenSource = { runCatching { uriHandler.openUri(item.sourceUrl) } }
                    )
                }

                item {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 24.dp, vertical = 24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Button(
                            onClick = onRefreshFeeds,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = p.inkPrimary,
                                contentColor = p.paper
                            ),
                            shape = RoundedCornerShape(20.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Refresh,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = if (isId) "Segarkan Kiriman" else "Refresh Feed",
                                style = MaterialTheme.typography.labelLarge
                            )
                        }
                    }
                }
            }
        }
    }

    // Saved Posts Bottom Sheet (single-page architecture — exact v2.0.0)
    if (showSavedDrawer) {
        ModalBottomSheet(
            onDismissRequest = { showSavedDrawer = false },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
            containerColor = p.paper
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = if (isId) "Tersimpan (${savedPosts.size})" else "Saved (${savedPosts.size})",
                        style = MaterialTheme.typography.headlineSmall.copy(fontFamily = NewsreaderSerif),
                        color = p.inkPrimary
                    )
                    IconButton(onClick = { showSavedDrawer = false }) {
                        Icon(Icons.Outlined.Close, contentDescription = null, tint = p.inkPrimary)
                    }
                }
                HairlineDivider()
                if (savedPosts.isEmpty()) {
                    Text(
                        text = if (isId) "Ketuk ikon markah pada kiriman mana saja di feed untuk menyimpannya di sini."
                        else "Tap the bookmark icon on any post in your feed to save it here.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = p.inkSecondary,
                        modifier = Modifier.padding(vertical = 24.dp)
                    )
                } else {
                    LazyColumn(
                        modifier = Modifier.fillMaxWidth(),
                        contentPadding = PaddingValues(bottom = 28.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        itemsIndexed(savedPosts, key = { _, it -> "saved_sheet_${it.id}" }) { _, saved ->
                            val note = state.researchNotes[saved.id]?.noteText
                            val humanDate = remember(saved.publishedDate, lang) {
                                IntelligenceV2Fetcher.formatHumanDate(saved.publishedDate, lang)
                            }
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        showSavedDrawer = false
                                        onOpenV2Item(saved)
                                    }
                                    .padding(vertical = 6.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Text(
                                    text = listOf(saved.sourceName, humanDate).filter { it.isNotBlank() }.joinToString("  ·  "),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = p.mastheadRed
                                )
                                Text(
                                    text = saved.headline(lang),
                                    style = MaterialTheme.typography.titleMedium.copy(fontFamily = NewsreaderSerif),
                                    color = p.inkPrimary
                                )
                                if (!note.isNullOrBlank()) {
                                    Text(
                                        text = "\"$note\"",
                                        style = MaterialTheme.typography.bodySmall.copy(fontStyle = FontStyle.Italic),
                                        color = p.accentWorld
                                    )
                                }
                                HairlineDivider(modifier = Modifier.padding(top = 6.dp))
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun IgEditorialFeedPost(
    item: V2BriefingItem,
    language: AppLanguage,
    postIndex: Int,
    isSaved: Boolean,
    hasNote: Boolean,
    isCaptionExpanded: Boolean,
    onToggleExpandCaption: () -> Unit,
    onOpenPost: () -> Unit,
    onToggleSave: () -> Unit,
    onShare: () -> Unit,
    onOpenSource: () -> Unit
) {
    val p = LocalRailyPaper.current
    val isId = language == AppLanguage.ID
    var imageFailed by remember(item.imageUrl) { mutableStateOf(false) }
    val showPhoto = !item.imageUrl.isNullOrBlank() && !imageFailed

    val accent = when (postIndex % 4) {
        0 -> p.mastheadRed
        1 -> p.accentNavy
        2 -> p.accentWorld
        else -> p.accentPlum
    }

    val cleanBadge = item.statusLabel(language).trim()
    val humanDate = remember(item.publishedDate, language) {
        IntelligenceV2Fetcher.formatHumanDate(item.publishedDate, language)
    }

    val paragraphs = remember(item.id, language) {
        item.whatHappened(language)
            .split(Regex("\\n{2,}"))
            .map { it.trim() }
            .filter { it.isNotBlank() && !it.equals(item.headline(language), ignoreCase = true) }
    }
    val previewLead = paragraphs.firstOrNull().orEmpty()
    val hasMoreContent = paragraphs.size > 1 || previewLead.length > 210

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 10.dp)
            .background(p.paperElevated.copy(alpha = if (p.isDark) 0.80f else 0.76f))
    ) {
        // 1. IG-STYLE PUBLISHER HEADER ROW
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 11.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.weight(1f)
            ) {
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(CircleShape)
                        .background(accent.copy(alpha = 0.14f))
                        .border(1.2.dp, accent.copy(alpha = 0.75f), CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = publisherInitials(item.sourceName),
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                        color = accent
                    )
                }

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = item.sourceName,
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                        color = p.inkPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (humanDate.isNotBlank()) {
                        Text(
                            text = humanDate,
                            style = MaterialTheme.typography.labelSmall,
                            color = p.inkMuted
                        )
                    }
                }
            }

            if (cleanBadge.isNotBlank()) {
                Text(
                    text = cleanBadge,
                    style = MaterialTheme.typography.labelSmall,
                    color = accent,
                    modifier = Modifier
                        .border(0.75.dp, accent.copy(alpha = 0.45f), RoundedCornerShape(12.dp))
                        .padding(horizontal = 9.dp, vertical = 3.dp)
                )
            }
        }

        // 2. VISUAL FRAME: Real Photo (with automatic fallback on error!) OR Editorial Poster Canvas
        if (showPhoto) {
            AsyncImage(
                model = item.imageUrl,
                contentDescription = item.headline(language),
                contentScale = ContentScale.Crop,
                onError = { imageFailed = true },
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(4f / 3f)
                    .background(p.paperDeep)
                    .clickable(onClick = onOpenPost)
            )
        } else {
            EditorialPosterCanvas(
                headline = item.headline(language),
                publisher = item.sourceName,
                accent = accent,
                isDark = p.isDark,
                onClick = onOpenPost
            )
        }

        // 3. IG-STYLE ACTION ROW (Read, Note, Share, Source + Bookmark)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 5.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(16.dp))
                        .clickable(onClick = onOpenPost)
                        .padding(horizontal = 8.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Outlined.Article,
                        contentDescription = null,
                        tint = p.inkPrimary,
                        modifier = Modifier.size(19.dp)
                    )
                    Text(
                        text = if (isId) "Baca" else "Read",
                        style = MaterialTheme.typography.labelMedium,
                        color = p.inkPrimary
                    )
                }

                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(16.dp))
                        .clickable(onClick = onOpenPost)
                        .padding(horizontal = 8.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.EditNote,
                        contentDescription = null,
                        tint = if (hasNote) p.accentWorld else p.inkPrimary,
                        modifier = Modifier.size(20.dp)
                    )
                    Text(
                        text = if (isId) "Catatan" else "Note",
                        style = MaterialTheme.typography.labelMedium,
                        color = if (hasNote) p.accentWorld else p.inkPrimary
                    )
                }

                IconButton(
                    onClick = onShare,
                    modifier = Modifier.size(34.dp)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Share,
                        contentDescription = if (isId) "Bagikan" else "Share",
                        tint = p.inkPrimary,
                        modifier = Modifier.size(18.dp)
                    )
                }

                IconButton(
                    onClick = onOpenSource,
                    modifier = Modifier.size(34.dp)
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Outlined.OpenInNew,
                        contentDescription = if (isId) "Situs Asli" else "Original Site",
                        tint = p.inkSecondary,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }

            IconButton(
                onClick = onToggleSave,
                modifier = Modifier.size(36.dp)
            ) {
                Icon(
                    imageVector = if (isSaved) Icons.Rounded.Bookmark else Icons.Outlined.BookmarkBorder,
                    contentDescription = if (isId) "Simpan" else "Save",
                    tint = if (isSaved) p.mastheadRed else p.inkPrimary,
                    modifier = Modifier.size(22.dp)
                )
            }
        }

        // 4. HEADLINE (when photo is shown above) + JUSTIFIED INDENTED PROSE
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clickable(onClick = { if (hasMoreContent) onToggleExpandCaption() else onOpenPost() })
                .padding(start = 16.dp, end = 16.dp, bottom = 16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            if (showPhoto) {
                Text(
                    text = item.headline(language),
                    style = MaterialTheme.typography.headlineSmall.copy(
                        fontFamily = NewsreaderSerif,
                        fontWeight = FontWeight.SemiBold,
                        lineHeight = 26.sp
                    ),
                    color = p.inkPrimary
                )
            }

            if (paragraphs.isNotEmpty()) {
                if (isCaptionExpanded) {
                    paragraphs.take(6).forEach { para ->
                        Text(
                            text = para,
                            style = MaterialTheme.typography.bodyMedium.copy(
                                fontFamily = PublicSans,
                                fontSize = 14.5.sp,
                                lineHeight = 22.sp,
                                textAlign = TextAlign.Justify,
                                textIndent = TextIndent(firstLine = 22.sp),
                                lineBreak = LineBreak.Paragraph
                            ),
                            color = p.inkPrimary
                        )
                    }
                } else {
                    Text(
                        text = previewLead,
                        style = MaterialTheme.typography.bodyMedium.copy(
                            fontFamily = PublicSans,
                            fontSize = 14.5.sp,
                            lineHeight = 22.sp,
                            textAlign = TextAlign.Justify,
                            textIndent = TextIndent(firstLine = 22.sp),
                            lineBreak = LineBreak.Paragraph
                        ),
                        color = p.inkPrimary,
                        maxLines = 4,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                if (hasMoreContent) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = if (isCaptionExpanded) {
                                if (isId) "Ringkas" else "Show less"
                            } else {
                                if (isId) "Selengkapnya..." else "more..."
                            },
                            style = MaterialTheme.typography.labelMedium,
                            color = p.inkMuted
                        )
                        if (isCaptionExpanded) {
                            Text(
                                text = if (isId) "Buka layar baca penuh →" else "Open full reader →",
                                style = MaterialTheme.typography.labelMedium,
                                color = p.mastheadRed,
                                modifier = Modifier.clickable(onClick = onOpenPost)
                            )
                        }
                    }
                }
            }
        }

        HairlineDivider()
    }
}

@Composable
private fun EditorialPosterCanvas(
    headline: String,
    publisher: String,
    accent: Color,
    isDark: Boolean,
    onClick: () -> Unit
) {
    val p = LocalRailyPaper.current
    val bgTop = if (isDark) p.invertedBg else p.paperDeep.copy(alpha = 0.74f)
    val bgBottom = if (isDark) p.invertedSurface else p.paperElevated.copy(alpha = 0.94f)
    val textInk = if (isDark) p.invertedInk else p.inkPrimary

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .background(Brush.verticalGradient(listOf(bgTop, bgBottom)))
            .padding(horizontal = 22.dp, vertical = 28.dp)
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Box(
                modifier = Modifier
                    .width(38.dp)
                    .height(3.dp)
                    .background(accent)
            )
            Text(
                text = headline,
                style = MaterialTheme.typography.headlineMedium.copy(
                    fontFamily = NewsreaderSerif,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 23.sp,
                    lineHeight = 31.sp
                ),
                color = textInk
            )
            Text(
                text = publisher.uppercase(),
                style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 1.4.sp),
                color = accent
            )
        }
    }
}

private fun publisherInitials(name: String): String {
    val words = name.trim().split(Regex("\\s+")).filter { it.isNotBlank() }
    return when {
        words.isEmpty() -> "R"
        words.size == 1 -> words[0].take(2).uppercase()
        else -> "${words[0].first()}${words[1].first()}".uppercase()
    }
}
