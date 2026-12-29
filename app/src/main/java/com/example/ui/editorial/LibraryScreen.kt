package com.example.ui.editorial

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.domain.AppLanguage
import com.example.domain.EditorialArticle
import com.example.ui.MeridianUiState
import com.example.ui.components.BroadsheetNavTab
import com.example.ui.components.CategoryKicker
import com.example.ui.components.DoubleHairlineRule
import com.example.ui.components.EditorialFilterChip
import com.example.ui.components.EditorialFolioBand
import com.example.ui.components.EditorialStamp
import com.example.ui.components.HairlineDivider
import com.example.ui.components.LanguageSwitchBar
import com.example.ui.components.OpenSourceStatusBar
import com.example.ui.theme.LocalRailyPaper

private enum class LibraryShelf(val labelId: String, val labelEn: String) {
    SAVED("Tersimpan", "Saved"),
    EDITIONS("Edisi Lampau", "Editions"),
    DOCS_VIDEO("Dokumen & Video", "Docs & Video"),
    INTERESTS("Minat", "Interests")
}

/**
 * Primary Destination 3: LIBRARY
 * Personal archive of saved articles, historical 8-hour editions (with duplicate suppression audit),
 * primary source registry & video briefings, and intellectual interest profile (excluding coursework).
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun LibraryScreen(
    state: MeridianUiState,
    isBedtime: Boolean,
    onToggleBedtime: () -> Unit,
    onSelectLanguage: (AppLanguage) -> Unit,
    contentPadding: PaddingValues,
    onOpenEditorialArticle: (EditorialArticle) -> Unit,
    onToggleSaveEditorial: (String) -> Unit,
    onToggleInterest: (String, Boolean) -> Unit,
    onRefreshFeeds: () -> Unit,
    onOpenSourcesSheet: () -> Unit
) {
    val p = LocalRailyPaper.current
    val lang = state.language
    val isId = lang == AppLanguage.ID
    val uriHandler = LocalUriHandler.current

    var activeShelf by remember { mutableStateOf(LibraryShelf.SAVED) }
    val allCombinedArticles = remember(state.openSource) {
        (state.openSource.liveGeneralArticles + state.openSource.livePersonalArticles).distinctBy { it.id }
    }
    val savedArticles = remember(allCombinedArticles, state.savedEditorialIds) {
        allCombinedArticles.filter { state.savedEditorialIds.contains(it.id) }
    }
    val allPrimaryDocs = remember(allCombinedArticles) {
        allCombinedArticles.flatMap { it.alternativeLinks }.distinctBy { it.url }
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
        // Full-Bleed Tinted Library Masthead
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
                    text = if (isId) "Pustaka Pribadi" else "Personal Library",
                    style = MaterialTheme.typography.displayLarge.copy(fontSize = 36.sp, lineHeight = 38.sp),
                    color = p.mastheadRed,
                    textAlign = TextAlign.Center,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 8.dp, bottom = 3.dp)
                )
                Text(
                    text = "◆  ${if (isId) "ARSIP TERSIMPAN · RIWAYAT EDISI 8 JAM · DOKUMEN PRIMER" else "SAVED ARCHIVE · 8-HOUR EDITION HISTORY · PRIMARY DOCUMENTS"}  ◆",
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
                    LibraryShelf.entries.forEach { shelf ->
                        BroadsheetNavTab(
                            label = if (isId) shelf.labelId else shelf.labelEn,
                            selected = shelf == activeShelf,
                            accentColor = p.mastheadRed,
                            onClick = { activeShelf = shelf }
                        )
                    }
                }
                HairlineDivider(color = p.ruleStrong.copy(alpha = 0.4f))
            }
        }

        when (activeShelf) {
            LibraryShelf.SAVED -> {
                if (savedArticles.isEmpty()) {
                    item {
                        EditorialFolioBand(topStrongRule = false, verticalPadding = 22.dp) {
                            CategoryKicker(label = if (isId) "Arsip Bacaan" else "Saved Shelf", squareColor = p.accentOchre)
                            Spacer(Modifier.height(6.dp))
                            Text(
                                text = if (isId) "Belum ada artikel yang disimpan." else "No saved articles yet.",
                                style = MaterialTheme.typography.headlineMedium,
                                color = p.inkPrimary
                            )
                            Spacer(Modifier.height(4.dp))
                            Text(
                                text = if (isId) "Ketuk ikon marka buku pada artikel General atau Personal di tab Briefing untuk menyimpannya di sini."
                                else "Tap the bookmark icon on any General or Personal article in Briefing to archive it here.",
                                style = MaterialTheme.typography.bodySmall,
                                color = p.inkSecondary
                            )
                        }
                    }
                } else {
                    items(savedArticles, key = { "saved_art_${it.id}" }) { article ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onOpenEditorialArticle(article) }
                                .padding(horizontal = 20.dp, vertical = 12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                CategoryKicker(label = article.pillar(lang), squareColor = p.mastheadRed)
                                Text(article.headline(lang), style = MaterialTheme.typography.headlineSmall, color = p.inkPrimary)
                                Text(article.institutionBadge, style = MaterialTheme.typography.labelSmall, color = p.inkMuted)
                            }
                            IconButton(onClick = { onToggleSaveEditorial(article.id) }) {
                                Icon(Icons.Rounded.Bookmark, contentDescription = "Remove bookmark", tint = p.mastheadRed, modifier = Modifier.size(18.dp))
                            }
                        }
                        HairlineDivider(modifier = Modifier.padding(horizontal = 20.dp))
                    }
                }
            }

            LibraryShelf.EDITIONS -> {
                item {
                    EditorialFolioBand(topStrongRule = false, verticalPadding = 16.dp) {
                        CategoryKicker(
                            label = if (isId) "Siklus Publikasi 8 Jam · WIB" else "8-Hour Edition Cycle · Asia/Jakarta",
                            squareColor = p.mastheadRed
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = if (isId) "Edisi diterbitkan pukul 06:00, 14:00, dan 22:00 WIB. Topik yang tidak mengalami perubahan material tidak diterbitkan ulang."
                            else "Editions publish at 06:00, 14:00, and 22:00 WIB. Unchanged stories are suppressed rather than republished as new.",
                            style = MaterialTheme.typography.bodySmall,
                            color = p.inkSecondary
                        )
                    }
                }

                if (state.syncedEditionHistory.isEmpty()) {
                    item {
                        EditorialFolioBand(topStrongRule = false, verticalPadding = 20.dp) {
                            Text(
                                text = if (isId) "Belum ada riwayat edisi tersinkronisasi." else "No synced edition history yet.",
                                style = MaterialTheme.typography.headlineSmall,
                                color = p.inkPrimary
                            )
                            Spacer(Modifier.height(4.dp))
                            Text(
                                text = if (isId) "Setiap kali Raily menyinkronkan edisi 8 jam dari sumber open-source atau backend, catatan edisinya akan tersimpan otomatis di sini."
                                else "Each 8-hour sync from open-source wires or the Raily backend is permanently archived here.",
                                style = MaterialTheme.typography.bodySmall,
                                color = p.inkSecondary
                            )
                        }
                    }
                } else {
                    items(state.syncedEditionHistory, key = { it.editionId }) { ed ->
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 20.dp, vertical = 13.dp),
                            verticalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                CategoryKicker(
                                    label = "${ed.dateLabel} · ${ed.cycleLabel}",
                                    squareColor = p.mastheadRed
                                )
                                EditorialStamp(
                                    text = "${ed.articleCount} ${if (isId) "ARTIKEL" else "ARTICLES"}",
                                    accentColor = p.accentNavy,
                                    backgroundColor = p.accentNavyBg
                                )
                            }
                            Text(
                                text = if (ed.sourceMode == "RAILY_BACKEND") {
                                    if (isId) "Edisi Backend Raily (Terverifikasi QA)" else "Raily Backend Edition (QA Verified)"
                                } else {
                                    if (isId) "Edisi Open-Source Langsung" else "Direct Open-Source Edition"
                                },
                                style = MaterialTheme.typography.headlineSmall,
                                color = p.inkPrimary
                            )
                            if (ed.suppressedCount > 0) {
                                Text(
                                    text = if (isId) "Anti-duplikasi aktif: ${ed.suppressedCount} topik tanpa perubahan material ditahan."
                                    else "Duplicate suppression active: ${ed.suppressedCount} unchanged developments withheld.",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = p.accentLive
                                )
                            }
                        }
                        HairlineDivider(modifier = Modifier.padding(horizontal = 20.dp))
                    }
                }
            }

            LibraryShelf.DOCS_VIDEO -> {
                item {
                    EditorialFolioBand(topStrongRule = false, verticalPadding = 16.dp) {
                        CategoryKicker(
                            label = if (isId) "Registri Sumber Open-Source Aktif" else "Active Open-Source Document Registry",
                            squareColor = p.accentNavy
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = if (isId) "Seluruh tautan di bawah berasal langsung dari sumber open-source & domain publik yang sedang aktif (GDELT 2.0, Global Voices CC-BY, Wikinews, Federal Register, Congress.gov, The Conversation, Wikimedia)."
                            else "Every link below comes directly from active open-source & public-domain feeds (GDELT 2.0, Global Voices CC-BY, Wikinews, Federal Register, Congress.gov, The Conversation, Wikimedia).",
                            style = MaterialTheme.typography.bodySmall,
                            color = p.inkSecondary
                        )
                    }
                }

                items(allPrimaryDocs, key = { it.url }) { doc ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { runCatching { uriHandler.openUri(doc.url) } }
                            .padding(horizontal = 20.dp, vertical = 11.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                "${doc.publisher} · ${if (isId) doc.category.labelId else doc.category.labelEn}",
                                style = MaterialTheme.typography.labelSmall,
                                color = p.accentNavy
                            )
                            Text(doc.title, style = MaterialTheme.typography.titleSmall, color = p.inkPrimary)
                            Text(doc.perspective(lang), style = MaterialTheme.typography.bodySmall, color = p.inkSecondary)
                        }
                        Icon(Icons.AutoMirrored.Outlined.OpenInNew, contentDescription = null, tint = p.mastheadRed, modifier = Modifier.size(16.dp))
                    }
                    HairlineDivider(modifier = Modifier.padding(horizontal = 20.dp))
                }
            }

            LibraryShelf.INTERESTS -> {
                item {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp, vertical = 16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        CategoryKicker(
                            label = if (isId) "Profil Intelektual Personal" else "Personal Intellectual Profile",
                            squareColor = p.mastheadRed
                        )
                        Text(
                            text = if (isId) "Pilih disiplin ilmu dan minat rasa ingin tahu untuk kurasi edisi Personal (secara eksplisit mengecualikan tugas kuliah atau aktivitas kampus)."
                            else "Select recurring intellectual domains for Personal curation (explicitly excluding university coursework and student assignments).",
                            style = MaterialTheme.typography.bodySmall,
                            color = p.inkSecondary
                        )
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(7.dp),
                            verticalArrangement = Arrangement.spacedBy(7.dp)
                        ) {
                            state.interests.forEach { topic ->
                                EditorialFilterChip(
                                    label = topic.name,
                                    selected = topic.enabled,
                                    accentColor = p.mastheadRed,
                                    onClick = { onToggleInterest(topic.id, !topic.enabled) }
                                )
                            }
                        }
                        Spacer(Modifier.height(8.dp))
                        HairlineDivider()
                        OpenSourceStatusBar(
                            language = lang,
                            feedStates = state.openSource.feedStates,
                            isRefreshing = state.isRefreshingFeeds,
                            onRefresh = onRefreshFeeds,
                            onOpenDetails = onOpenSourcesSheet
                        )
                    }
                }
            }
        }
    }
}
