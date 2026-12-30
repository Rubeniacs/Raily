package com.example.ui.editorial

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.OpenInNew
import androidx.compose.material.icons.outlined.Bedtime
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
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.remote.IntelligenceV2Fetcher
import com.example.domain.AppLanguage
import com.example.domain.EditorialArticle
import com.example.domain.V2BriefingItem
import com.example.ui.MeridianUiState
import com.example.ui.components.BroadsheetNavTab
import com.example.ui.components.CategoryKicker
import com.example.ui.components.DoubleHairlineRule
import com.example.ui.components.EditorialFolioBand
import com.example.ui.components.EditorialStamp
import com.example.ui.components.HairlineDivider
import com.example.ui.components.LanguageSwitchBar
import com.example.ui.theme.LocalRailyPaper
import com.example.ui.theme.NewsreaderSerif

private enum class LibraryShelf(val labelId: String, val labelEn: String) {
    SAVED_NOTES("Tersimpan & Catatan", "Saved & Notes"),
    EDITIONS("Arsip Edisi", "Editions"),
    PRIMARY_DOCS("Dokumen Primer", "Primary Docs")
}

/**
 * Primary Destination 3: LIBRARY
 * Personal research archive containing saved briefings, personal research notes & item links,
 * daily/monthly edition history, and direct primary-source document links.
 */
@Composable
fun LibraryScreen(
    state: MeridianUiState,
    isBedtime: Boolean,
    onToggleBedtime: () -> Unit,
    onSelectLanguage: (AppLanguage) -> Unit,
    contentPadding: PaddingValues,
    onOpenEditorialArticle: (EditorialArticle) -> Unit,
    onOpenV2Item: (V2BriefingItem) -> Unit,
    onToggleSaveEditorial: (String) -> Unit,
    onToggleInterest: (String, Boolean) -> Unit,
    onRefreshFeeds: () -> Unit,
    onOpenSourcesSheet: () -> Unit
) {
    val p = LocalRailyPaper.current
    val lang = state.language
    val isId = lang == AppLanguage.ID
    val uriHandler = LocalUriHandler.current

    var activeShelf by remember { mutableStateOf(LibraryShelf.SAVED_NOTES) }

    val savedV2Items = remember(state.v2Edition.items, state.savedEditorialIds, state.researchNotes) {
        state.v2Edition.items.filter {
            state.savedEditorialIds.contains(it.id) || state.researchNotes.containsKey(it.id)
        }
    }
    val allPrimaryItems = remember(state.v2Edition.items) {
        state.v2Edition.items.distinctBy { it.sourceUrl }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("personal_list"),
        contentPadding = PaddingValues(
            top = contentPadding.calculateTopPadding(),
            bottom = contentPadding.calculateBottomPadding() + 28.dp
        )
    ) {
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
                        text = if (isId) "ARSIP RISET PERSONAL" else "PERSONAL RESEARCH ARCHIVE",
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
                    text = if (isId) "Pustaka Riset" else "Research Library",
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
                    LibraryShelf.entries.forEach { shelf ->
                        BroadsheetNavTab(
                            label = if (isId) shelf.labelId else shelf.labelEn,
                            selected = activeShelf == shelf,
                            onClick = { activeShelf = shelf }
                        )
                    }
                }
                HairlineDivider()
            }
        }

        when (activeShelf) {
            LibraryShelf.SAVED_NOTES -> {
                if (savedV2Items.isEmpty()) {
                    item {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 24.dp, vertical = 48.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = if (isId) "Belum Ada Artikel atau Catatan Tersimpan"
                                else "No Saved Stories or Notes Yet",
                                style = MaterialTheme.typography.headlineSmall.copy(fontFamily = NewsreaderSerif),
                                color = p.inkPrimary,
                                textAlign = TextAlign.Center
                            )
                            Text(
                                text = if (isId) "Simpan perkembangan penting atau tulis catatan pribadi dari halaman Briefing untuk membangun arsip bacaan Anda."
                                else "Bookmark key stories or write personal notes from any Briefing article to build your reading archive.",
                                style = MaterialTheme.typography.bodySmall.copy(textAlign = TextAlign.Center),
                                color = p.inkSecondary
                            )
                        }
                    }
                } else {
                    items(savedV2Items, key = { "saved_${it.id}" }) { item ->
                        val note = state.researchNotes[item.id]
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onOpenV2Item(item) }
                                .padding(horizontal = 20.dp, vertical = 14.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                CategoryKicker(
                                    label = item.sourceName,
                                    squareColor = p.mastheadRed
                                )
                                IconButton(
                                    onClick = { onToggleSaveEditorial(item.id) },
                                    modifier = Modifier.size(28.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Bookmark,
                                        contentDescription = null,
                                        tint = p.mastheadRed,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                            Text(
                                text = item.headline(lang),
                                style = MaterialTheme.typography.headlineSmall.copy(fontFamily = NewsreaderSerif),
                                color = p.inkPrimary
                            )
                            val savedDate = IntelligenceV2Fetcher.formatCompactDate(item.publishedDate, lang)
                            if (savedDate.isNotBlank()) {
                                Text(
                                    text = savedDate,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = p.inkMuted
                                )
                            }
                            if (note != null && note.noteText.isNotBlank()) {
                                Text(
                                    text = "\"${note.noteText}\"",
                                    style = MaterialTheme.typography.bodyMedium.copy(
                                        fontStyle = FontStyle.Italic,
                                        lineHeight = 20.sp
                                    ),
                                    color = p.accentWorld
                                )
                            }
                            val linkedCount = note?.linkedItemIdsCsv?.split(",")?.count { it.isNotBlank() } ?: 0
                            if (linkedCount > 0) {
                                EditorialStamp(
                                    text = if (isId) "TERHUBUNG DENGAN $linkedCount RISET" else "LINKED TO $linkedCount RESEARCH ITEMS",
                                    accentColor = p.accentNavy
                                )
                            }
                            HairlineDivider(modifier = Modifier.padding(top = 6.dp))
                        }
                    }
                }
            }

            LibraryShelf.EDITIONS -> {
                item {
                    EditorialFolioBand(verticalPadding = 10.dp) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = if (isId) "ARSIP EDISI HARIAN & BULANAN" else "DAILY & MONTHLY EDITION ARCHIVE",
                                style = MaterialTheme.typography.labelLarge,
                                color = p.accentNavy
                            )
                            Text(
                                text = "${state.syncedEditionHistory.size}",
                                style = MaterialTheme.typography.labelSmall,
                                color = p.inkSecondary
                            )
                        }
                    }
                }
                if (state.syncedEditionHistory.isEmpty()) {
                    item {
                        Text(
                            text = if (isId) "Riwayat edisi akan tercatat otomatis setiap kali edisi harian diperbarui."
                            else "Historical editions are logged automatically each time a daily edition refreshes.",
                            style = MaterialTheme.typography.bodySmall,
                            color = p.inkSecondary,
                            modifier = Modifier.padding(horizontal = 20.dp, vertical = 20.dp)
                        )
                    }
                } else {
                    items(state.syncedEditionHistory, key = { it.editionId }) { hist ->
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 20.dp, vertical = 12.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = "${hist.dateLabel} · ${hist.cycleLabel}",
                                    style = MaterialTheme.typography.titleMedium.copy(fontFamily = NewsreaderSerif),
                                    color = p.inkPrimary
                                )
                                Text(
                                    text = "${hist.articleCount} ${if (isId) "item" else "items"}",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = p.mastheadRed
                                )
                            }
                            if (hist.suppressedCount > 0) {
                                Text(
                                    text = if (isId) "${hist.suppressedCount} duplikat tanpa perubahan disaring keluar."
                                    else "${hist.suppressedCount} unchanged duplicates suppressed.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = p.inkSecondary
                                )
                            }
                            HairlineDivider(modifier = Modifier.padding(top = 6.dp))
                        }
                    }
                }
            }

            LibraryShelf.PRIMARY_DOCS -> {
                item {
                    EditorialFolioBand(verticalPadding = 10.dp) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = if (isId) "DOKUMEN & TAUTAN PRIMER EDISI INI" else "EDITION PRIMARY DOCUMENTS",
                                style = MaterialTheme.typography.labelLarge,
                                color = p.accentWorld
                            )
                            Text(
                                text = "${allPrimaryItems.size}",
                                style = MaterialTheme.typography.labelSmall,
                                color = p.inkSecondary
                            )
                        }
                    }
                }
                items(allPrimaryItems, key = { "doc_${it.id}" }) { item ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { runCatching { uriHandler.openUri(item.sourceUrl) } }
                            .padding(horizontal = 20.dp, vertical = 12.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            val docDate = IntelligenceV2Fetcher.formatCompactDate(item.publishedDate, lang)
                            Text(
                                text = if (docDate.isNotBlank()) "${item.sourceName}  ·  $docDate" else item.sourceName,
                                style = MaterialTheme.typography.labelSmall,
                                color = p.accentWorld
                            )
                            Text(
                                text = item.headline(lang),
                                style = MaterialTheme.typography.bodyMedium,
                                color = p.inkPrimary
                            )
                        }
                        Icon(
                            imageVector = Icons.AutoMirrored.Outlined.OpenInNew,
                            contentDescription = null,
                            tint = p.inkSecondary,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    HairlineDivider(modifier = Modifier.padding(horizontal = 20.dp))
                }
            }
        }

        item { Spacer(Modifier.height(16.dp)) }
    }
}
