package com.example.ui.personal

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Bedtime
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.outlined.ChevronRight
import androidx.compose.material.icons.outlined.Tune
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.catalog.PersonalCatalog
import com.example.domain.AppLanguage
import com.example.domain.BookPick
import com.example.domain.HistoricalEra
import com.example.domain.HistoricalEvent
import com.example.domain.MonitoringQuestion
import com.example.ui.MeridianUiState
import com.example.ui.components.BroadsheetNavTab
import com.example.ui.components.BroadsheetSectionHeader
import com.example.ui.components.CategoryKicker
import com.example.ui.components.DataOriginInline
import com.example.ui.components.DoubleHairlineRule
import com.example.ui.components.EditorialFilterChip
import com.example.ui.components.HairlineDivider
import com.example.ui.components.InvertedEditorialBox
import com.example.ui.components.LanguageSwitchBar
import com.example.ui.theme.BarlowCondensed
import com.example.ui.theme.LocalRailyPaper
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun PersonalScreen(
    state: MeridianUiState,
    isBedtime: Boolean,
    onToggleBedtime: () -> Unit,
    onSelectLanguage: (AppLanguage) -> Unit,
    contentPadding: PaddingValues,
    onSetShowBestsellers: (Boolean) -> Unit,
    onSelectEra: (HistoricalEra) -> Unit,
    onToggleSaveBook: (String) -> Unit,
    onInspectQuestion: (MonitoringQuestion) -> Unit,
    onToggleSaveQuestion: (Int) -> Unit,
    onOpenProfile: () -> Unit,
    onOpenLibraryQueryChange: (String) -> Unit,
    onOpenLibrarySearch: (String) -> Unit,
    onOpenLibraryClear: () -> Unit
) {
    val p = LocalRailyPaper.current
    val lang = state.language
    val isId = lang == AppLanguage.ID
    var selectedBook by remember { mutableStateOf<BookPick?>(null) }
    var selectedHistory by remember { mutableStateOf<HistoricalEvent?>(null) }
    val headerDate = remember(lang) {
        val locale = if (isId) Locale.forLanguageTag("id-ID") else Locale.US
        SimpleDateFormat("EEEE, d MMM yyyy", locale).format(Date())
    }

    val primaryBook = PersonalCatalog.editorialBooks.first()
    val booksPreview = if (state.showBestsellersView) emptyList() else PersonalCatalog.editorialBooks.drop(1)
    val curatedHistory = remember(state.selectedEra) {
        if (state.selectedEra == HistoricalEra.ALL) {
            PersonalCatalog.historicalEvents
        } else {
            PersonalCatalog.historicalEvents.filter { it.era == state.selectedEra }
        }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("personal_list"),
        contentPadding = PaddingValues(
            top = contentPadding.calculateTopPadding() + 6.dp,
            bottom = contentPadding.calculateBottomPadding() + 28.dp,
            start = 18.dp,
            end = 18.dp
        )
    ) {
        // 1. Centered Broadsheet Magazine Supplement Masthead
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
                            onSelectLanguage = onSelectLanguage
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
                            modifier = Modifier.size(38.dp)
                        ) {
                            Icon(
                                imageVector = if (isBedtime) Icons.Outlined.WbSunny else Icons.Outlined.Bedtime,
                                contentDescription = if (isBedtime) "Switch to Morning Edition" else "Switch to Evening Edition",
                                tint = p.inkPrimary,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                        IconButton(
                            onClick = onOpenProfile,
                            modifier = Modifier
                                .size(38.dp)
                                .testTag("open_interests_button")
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Tune,
                                contentDescription = "Reading interests",
                                tint = p.inkPrimary,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }

                Text(
                    text = if (isId) "Ulasan Raily" else "Raily Review",
                    style = MaterialTheme.typography.displayLarge.copy(
                        fontSize = 35.sp,
                        lineHeight = 38.sp,
                        letterSpacing = (-0.7).sp
                    ),
                    color = p.mastheadRed,
                    textAlign = TextAlign.Center,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 4.dp, bottom = 3.dp)
                )
                Text(
                    text = if (isId) "BUKU, SEJARAH, SINEMA & REFLEKSI MALAM" else "BOOKS, HISTORY, CINEMA & EVENING INQUIRY",
                    style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 1.1.sp),
                    color = p.inkMuted,
                    textAlign = TextAlign.Center,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 10.dp)
                )

                DoubleHairlineRule(strongTop = true)
            }
        }

        // 2. Poster-Style Featured Book Showcase (mirrors "THIS MONTH STORY" + cover beside it)
        item {
            FeaturedBookPosterSection(
                language = lang,
                book = primaryBook,
                showBestsellers = state.showBestsellersView,
                onInspectBook = { selectedBook = primaryBook },
                onSetShowBestsellers = onSetShowBestsellers
            )
            HairlineDivider()
        }

        // 3. Curated Book Alternatives OR Segregated NYT Hardcover Reference Index
        if (state.showBestsellersView) {
            item {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 14.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            CategoryKicker(label = "Bestseller Reference", squareColor = p.accentOchre)
                            Text("NYT Hardcover Index", style = MaterialTheme.typography.headlineMedium, color = p.inkPrimary)
                        }
                        DataOriginInline(isLive = false, sourceLabel = "3 JAN 2027")
                    }
                    Spacer(Modifier.height(10.dp))
                    PersonalCatalog.nytBestsellersRef.forEachIndexed { idx, entry ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 8.dp),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = String.format(Locale.US, "%02d", entry.rank),
                                style = MaterialTheme.typography.titleLarge.copy(
                                    fontFamily = BarlowCondensed,
                                    fontSize = 22.sp,
                                    fontFeatureSettings = "tnum"
                                ),
                                color = p.mastheadRed
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(entry.title, style = MaterialTheme.typography.headlineSmall, color = p.inkPrimary)
                                Text(
                                    "${entry.author} · ${entry.category.uppercase()}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = p.inkMuted
                                )
                            }
                        }
                        if (idx != PersonalCatalog.nytBestsellersRef.lastIndex) HairlineDivider()
                    }
                }
                HairlineDivider()
            }
        } else {
            items(booksPreview, key = { it.id }) { book ->
                val isSaved = state.savedBookIds.contains(book.id)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { selectedBook = book }
                        .padding(vertical = 12.dp),
                    verticalAlignment = Alignment.Top,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = book.monographCode,
                        style = MaterialTheme.typography.headlineMedium.copy(
                            fontFamily = BarlowCondensed,
                            fontSize = 24.sp,
                            fontFeatureSettings = "tnum"
                        ),
                        color = p.mastheadRed,
                        modifier = Modifier.padding(top = 2.dp)
                    )
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        CategoryKicker(label = book.coverTag, squareColor = p.accentOchre)
                        Text(book.title, style = MaterialTheme.typography.headlineSmall, color = p.inkPrimary)
                        Text(
                            "${book.author} · ${book.publicationDate}",
                            style = MaterialTheme.typography.labelSmall,
                            color = p.inkSecondary
                        )
                        Text(
                            book.whyWorthReading,
                            style = MaterialTheme.typography.bodySmall,
                            color = p.inkSecondary,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    IconButton(
                        onClick = { onToggleSaveBook(book.id) },
                        modifier = Modifier.size(34.dp)
                    ) {
                        Icon(
                            imageVector = if (isSaved) Icons.Rounded.Bookmark else Icons.Outlined.BookmarkBorder,
                            contentDescription = "Save book",
                            tint = if (isSaved) p.mastheadRed else p.inkMuted,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
                HairlineDivider()
            }
        }

        // 4. Live Open Library Catalog Search
        item {
            Spacer(Modifier.height(14.dp))
            OpenLibrarySearchCard(
                searchState = state.openLibrarySearch,
                onQueryChange = onOpenLibraryQueryChange,
                onSearch = onOpenLibrarySearch,
                onClear = onOpenLibraryClear
            )
            Spacer(Modifier.height(14.dp))
        }

        // 5. Bookmarked Dispatches Shelf (Room synced)
        if (state.savedQuestions.isNotEmpty()) {
            item {
                BroadsheetSectionHeader(
                    kicker = "Saved Shelf",
                    title = "Bookmarked Dispatches",
                    kickerColor = p.accentOchre,
                    trailing = {
                        Text(
                            "${state.savedQuestions.size} SAVED",
                            style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                            color = p.inkMuted
                        )
                    }
                )
                Spacer(Modifier.height(8.dp))
                HairlineDivider()
            }
            items(state.savedQuestions, key = { "saved_${it.id}" }) { q ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onInspectQuestion(q) }
                        .padding(vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            "Q${q.id} · ${q.horizon.label.uppercase()}",
                            style = MaterialTheme.typography.labelSmall,
                            color = p.mastheadRed
                        )
                        Text(
                            q.sampleHeadlineIdn,
                            style = MaterialTheme.typography.headlineSmall,
                            color = p.inkPrimary,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    IconButton(onClick = { onToggleSaveQuestion(q.id) }) {
                        Icon(
                            Icons.Rounded.Bookmark,
                            contentDescription = "Remove bookmark",
                            tint = p.mastheadRed,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
                HairlineDivider()
            }
            item { Spacer(Modifier.height(14.dp)) }
        }

        // 6. History Section — Live Wikimedia + Curated Era Archive (wires up onSelectEra & HistoryDetailSheet!)
        item {
            BroadsheetSectionHeader(
                kicker = if (isId) "Almanak Sejarah" else "Historical Almanac",
                title = if (isId) "Hari Ini dalam Sejarah" else "On This Day & Archive",
                kickerColor = p.accentNavy,
                trailing = {
                    DataOriginInline(
                        isLive = state.openSource.wikiEvents.isNotEmpty(),
                        sourceLabel = if (state.openSource.wikiEvents.isNotEmpty()) "WIKIMEDIA + ARSIP" else "ARSIP"
                    )
                }
            )
            Spacer(Modifier.height(8.dp))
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
                        accentColor = if (era == HistoricalEra.INDONESIA) p.mastheadRed else p.accentNavy,
                        onClick = { onSelectEra(era) }
                    )
                }
            }
            HairlineDivider()
        }

        // Curated interactive historical events filtered by era (tap to open HistoryDetailSheet)
        items(curatedHistory, key = { it.id }) { ev ->
            val isIdn = ev.era == HistoricalEra.INDONESIA
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { selectedHistory = ev }
                    .padding(vertical = 11.dp),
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
                    color = if (isIdn) p.mastheadRed else p.accentNavy,
                    modifier = Modifier.width(54.dp)
                )
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    CategoryKicker(
                        label = ev.era.label,
                        squareColor = if (isIdn) p.mastheadRed else p.accentNavy,
                        trailingText = ev.location
                    )
                    Text(ev.title, style = MaterialTheme.typography.headlineSmall, color = p.inkPrimary)
                    Text(
                        ev.summary,
                        style = MaterialTheme.typography.bodySmall,
                        color = p.inkSecondary,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Icon(
                    Icons.Outlined.ChevronRight,
                    contentDescription = "Read historical note",
                    tint = p.inkMuted,
                    modifier = Modifier
                        .padding(top = 6.dp)
                        .size(17.dp)
                )
            }
            HairlineDivider()
        }

        // Live Wikimedia On This Day wire
        item {
            Spacer(Modifier.height(12.dp))
            WikiLiveHistorySection(
                dateLabel = state.openSource.wikiDateLabel,
                events = state.openSource.wikiEvents
            )
            Spacer(Modifier.height(18.dp))
        }

        // 7. Unexpected Discoveries (Editorial Curiosities Column)
        item {
            BroadsheetSectionHeader(
                kicker = if (isId) "Wawasan & Sistem" else "Curiosities & Systems",
                title = if (isId) "Temuan Tak Terduga" else "Unexpected Discoveries",
                kickerColor = p.accentWorld
            )
            Spacer(Modifier.height(8.dp))
            HairlineDivider()
            PersonalCatalog.unexpectedDiscoveries.forEachIndexed { idx, item ->
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    CategoryKicker(label = item.discipline, squareColor = p.accentWorld)
                    Text(item.title, style = MaterialTheme.typography.headlineMedium, color = p.inkPrimary)
                    Text(
                        item.subtitle,
                        style = MaterialTheme.typography.bodySmall.copy(fontStyle = FontStyle.Italic),
                        color = p.inkMuted
                    )
                    Text(item.explanation, style = MaterialTheme.typography.bodySmall, color = p.inkSecondary)
                    Text("Source: ${item.source}", style = MaterialTheme.typography.labelSmall, color = p.inkMuted)
                }
                if (idx != PersonalCatalog.unexpectedDiscoveries.lastIndex) {
                    HairlineDivider()
                }
            }
            Spacer(Modifier.height(18.dp))
        }

        // 8. Cinema Notes — Broadsheet Film Criticism Column
        item {
            BroadsheetSectionHeader(
                kicker = if (isId) "Seni & Film" else "Arts & Film",
                title = if (isId) "Catatan Sinema" else "Cinema Notes",
                kickerColor = p.accentPlum,
                trailing = {
                    DataOriginInline(isLive = false, sourceLabel = if (isId) "KURASI" else "CURATED")
                }
            )
            Spacer(Modifier.height(8.dp))
            HairlineDivider()
            PersonalCatalog.cinemaPicks.forEachIndexed { idx, film ->
                val isIdn = film.era == HistoricalEra.INDONESIA
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 11.dp),
                    verticalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        CategoryKicker(
                            label = "${film.year} · ${film.era.label}",
                            squareColor = if (isIdn) p.mastheadRed else p.accentWorld
                        )
                        Text(film.country, style = MaterialTheme.typography.labelSmall, color = p.inkMuted)
                    }
                    Text(film.title, style = MaterialTheme.typography.headlineSmall, color = p.inkPrimary)
                    Text("Dir. ${film.director}", style = MaterialTheme.typography.labelSmall, color = p.inkSecondary)
                    Text(film.editorialReason, style = MaterialTheme.typography.bodySmall, color = p.inkSecondary)
                }
                if (idx != PersonalCatalog.cinemaPicks.lastIndex) HairlineDivider()
            }
            Spacer(Modifier.height(18.dp))
        }

        // 9. Inverted Dark Espresso Contemplative Footer — Question for Tonight
        item {
            InvertedEditorialBox(
                modifier = Modifier.fillMaxWidth(),
                onClick = onOpenProfile,
                contentPadding = 20.dp
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    CategoryKicker(
                        label = if (isId) "Pertanyaan Malam Ini" else "Question for Tonight",
                        squareColor = p.accentOchre
                    )
                    Box(
                        modifier = Modifier
                            .size(8.dp)
                            .clip(CircleShape)
                            .background(p.mastheadRed)
                    )
                }
                Spacer(Modifier.height(10.dp))
                Text(
                    text = if (isId) {
                        "Penemuan apa di masa hidupmu yang menurutmu masih akan dibicarakan orang 100 tahun lagi?"
                    } else {
                        PersonalCatalog.QUESTION_FOR_TONIGHT
                    },
                    style = MaterialTheme.typography.headlineLarge.copy(lineHeight = 31.sp),
                    color = p.invertedInk
                )
                Spacer(Modifier.height(14.dp))
                HairlineDivider(color = p.invertedRule)
                Spacer(Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = if (isId) "ATUR MINAT BACAAN" else "ADJUST READING INTERESTS",
                        style = MaterialTheme.typography.labelMedium.copy(letterSpacing = 0.8.sp),
                        color = p.accentOchre
                    )
                    Icon(
                        Icons.Outlined.ChevronRight,
                        contentDescription = null,
                        tint = p.accentOchre,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
        }
    }

    selectedBook?.let { book ->
        BookDetailSheet(
            book = book,
            isSaved = state.savedBookIds.contains(book.id),
            onToggleSave = { onToggleSaveBook(book.id) },
            onDismiss = { selectedBook = null }
        )
    }

    selectedHistory?.let { ev ->
        HistoryDetailSheet(
            event = ev,
            onDismiss = { selectedHistory = null }
        )
    }
}

/**
 * Poster-style Featured Book block directly inspired by the reference's "THIS MONTH STORY" + red magazine cover.
 */
@Composable
private fun FeaturedBookPosterSection(
    language: AppLanguage,
    book: BookPick,
    showBestsellers: Boolean,
    onInspectBook: () -> Unit,
    onSetShowBestsellers: (Boolean) -> Unit
) {
    val p = LocalRailyPaper.current
    val isId = language == AppLanguage.ID
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 16.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable(onClick = onInspectBook),
            horizontalArrangement = Arrangement.spacedBy(14.dp),
            verticalAlignment = Alignment.Top
        ) {
            Column(modifier = Modifier.weight(0.95f)) {
                Text(
                    text = if (isId) "BUKU" else "THIS",
                    style = MaterialTheme.typography.displayLarge.copy(
                        fontFamily = BarlowCondensed,
                        fontWeight = FontWeight.Bold,
                        fontSize = 36.sp,
                        lineHeight = 34.sp
                    ),
                    color = p.inkPrimary
                )
                Text(
                    text = if (isId) "PILIHAN" else "EDITION",
                    style = MaterialTheme.typography.displayLarge.copy(
                        fontFamily = BarlowCondensed,
                        fontWeight = FontWeight.Bold,
                        fontSize = 36.sp,
                        lineHeight = 34.sp
                    ),
                    color = p.inkPrimary
                )
                Text(
                    text = if (isId) "EDISI" else "BOOK",
                    style = MaterialTheme.typography.displayLarge.copy(
                        fontFamily = BarlowCondensed,
                        fontWeight = FontWeight.Bold,
                        fontSize = 36.sp,
                        lineHeight = 34.sp
                    ),
                    color = p.inkPrimary
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    text = "NO/01",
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

            // Right classic crimson editorial monograph jacket (inspired by reference magazine cover)
            Box(
                modifier = Modifier
                    .weight(1.1f)
                    .aspectRatio(0.78f)
                    .clip(RoundedCornerShape(2.dp))
                    .background(p.mastheadRed)
                    .border(BorderStroke(1.dp, p.inkPrimary.copy(alpha = 0.25f)), RoundedCornerShape(2.dp))
                    .padding(12.dp)
            ) {
                Column(
                    modifier = Modifier.fillMaxSize(),
                    verticalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "MONOGRAPH",
                            style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 1.sp),
                            color = Color(0xFFFAF5E8).copy(alpha = 0.85f)
                        )
                        Text(
                            text = book.publicationDate,
                            style = MaterialTheme.typography.labelSmall,
                            color = Color(0xFFFAF5E8)
                        )
                    }

                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(1.dp)
                                .background(Color(0xFFFAF5E8).copy(alpha = 0.45f))
                        )
                        Spacer(Modifier.height(2.dp))
                        Text(
                            text = book.title,
                            style = MaterialTheme.typography.headlineMedium.copy(
                                fontSize = 20.sp,
                                lineHeight = 23.sp
                            ),
                            color = Color(0xFFFAF5E8)
                        )
                        Text(
                            text = book.author,
                            style = MaterialTheme.typography.labelMedium,
                            color = Color(0xFFFAF5E8).copy(alpha = 0.90f)
                        )
                    }

                    Text(
                        text = book.publisher.uppercase(),
                        style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 0.8.sp),
                        color = Color(0xFFFAF5E8).copy(alpha = 0.80f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }

        Spacer(Modifier.height(12.dp))

        Text(
            text = book.whyWorthReading,
            style = MaterialTheme.typography.bodyMedium.copy(lineHeight = 21.sp),
            color = p.inkSecondary,
            modifier = Modifier.clickable(onClick = onInspectBook)
        )

        Spacer(Modifier.height(12.dp))

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            EditorialFilterChip(
                label = if (isId) "Pilihan Redaksi" else "Editorial Picks",
                selected = !showBestsellers,
                accentColor = p.mastheadRed,
                onClick = { onSetShowBestsellers(false) }
            )
            EditorialFilterChip(
                label = if (isId) "Daftar NYT" else "NYT Reference",
                selected = showBestsellers,
                accentColor = p.inkPrimary,
                onClick = { onSetShowBestsellers(true) }
            )
        }
    }
}
