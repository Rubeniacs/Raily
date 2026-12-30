package com.example.ui.editorial

import android.content.Intent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.OpenInNew
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.EditNote
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.data.local.ResearchNoteEntity
import com.example.data.remote.ArticleReaderExtractor
import com.example.data.remote.IntelligenceV2Fetcher
import com.example.data.remote.LiveNewsArticle
import com.example.domain.AppLanguage
import com.example.domain.V2BriefingItem
import com.example.ui.components.DoubleHairlineRule
import com.example.ui.components.HairlineDivider
import com.example.ui.theme.LocalRailyPaper
import com.example.ui.theme.NewsreaderSerif

/**
 * Single Unified Full-Article Reader & Note Sheet.
 * - Immediately renders rich multi-paragraph prose with justified alignment & first-line paragraph indents.
 * - Automatically upgrades short feed abstracts into full multi-paragraph articles in place (no second bottom sheet needed!).
 * - Includes A-/A+ font scaling, reading time estimate, native Share, Bookmark, collapsible Personal Note, and Original Site link.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun V2BriefingDossierSheet(
    language: AppLanguage,
    item: V2BriefingItem,
    isSaved: Boolean,
    existingNote: ResearchNoteEntity?,
    relatedItems: List<V2BriefingItem>,
    fontScaleStep: Int,
    onAdjustFontScale: (Int) -> Unit,
    onToggleSave: () -> Unit,
    onSaveNote: (String, List<String>) -> Unit,
    onDismiss: () -> Unit,
    onOpenFullReader: (LiveNewsArticle) -> Unit
) {
    val p = LocalRailyPaper.current
    val isId = language == AppLanguage.ID
    val uriHandler = LocalUriHandler.current
    val context = LocalContext.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    val bodyFontSize = (15.5f + fontScaleStep * 1.5f).sp
    val bodyLineHeight = (24.5f + fontScaleStep * 2.2f).sp

    val initialText = remember(item.id, language) {
        buildList {
            add(item.whatHappened(language))
            item.whyItMatters(language).takeIf { it.isNotBlank() }?.let { add(it) }
            item.mechanism(language).takeIf { it.isNotBlank() }?.let { add(it) }
        }.filter { it.isNotBlank() }.joinToString("\n\n")
    }

    var fullExtractedMarkdown by remember(item.id) { mutableStateOf<String?>(null) }
    var isFetchingFullArticle by remember(item.id) { mutableStateOf(false) }
    var imageFailed by remember(item.imageUrl) { mutableStateOf(false) }

    // Automatically upgrade short feed summaries (< 750 chars) to full webpage article text seamlessly in-place
    LaunchedEffect(item.id, item.sourceUrl) {
        if (initialText.length < 750 && item.sourceUrl.startsWith("https://") && !item.sourceUrl.contains("arxiv.org/abs/")) {
            isFetchingFullArticle = true
            val extracted = runCatching {
                ArticleReaderExtractor.fetchAndExtract(
                    LiveNewsArticle(
                        id = item.id,
                        title = item.headline(language),
                        url = item.sourceUrl,
                        domain = item.sourceName,
                        seenDateDisplay = item.publishedDate,
                        seenDateRaw = item.publishedDate,
                        imageUrl = item.imageUrl,
                        sourceCountry = "",
                        language = if (isId) "Indonesian" else "English",
                        isIndonesia = item.contentLang == "id"
                    )
                )
            }.getOrNull()
            if (extracted != null && extracted.markdownContent.length > initialText.length + 120) {
                fullExtractedMarkdown = extracted.markdownContent
            }
            isFetchingFullArticle = false
        }
    }

    val activeArticleProse = fullExtractedMarkdown ?: initialText
    val humanDate = remember(item.publishedDate, language) {
        IntelligenceV2Fetcher.formatHumanDate(item.publishedDate, language)
    }

    var noteExpanded by remember(item.id) {
        mutableStateOf(!existingNote?.noteText.isNullOrBlank())
    }
    var noteText by remember(item.id, existingNote?.noteText) {
        mutableStateOf(existingNote?.noteText.orEmpty())
    }
    var noteSavedFeedback by remember(item.id) { mutableStateOf(false) }

    fun shareStory() {
        val shareText = "${item.headline(language)}\n\n${item.sourceName}\n${item.sourceUrl}"
        val sendIntent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_SUBJECT, item.headline(language))
            putExtra(Intent.EXTRA_TEXT, shareText)
        }
        runCatching { context.startActivity(Intent.createChooser(sendIntent, null)) }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = p.paper,
        shape = RoundedCornerShape(topStart = 10.dp, topEnd = 10.dp),
        dragHandle = null
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            // Top Reader Utility Bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = item.sourceName,
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                        color = p.mastheadRed,
                        maxLines = 1
                    )
                    if (humanDate.isNotBlank()) {
                        Text(
                            text = humanDate,
                            style = MaterialTheme.typography.labelSmall,
                            color = p.inkSecondary
                        )
                    }
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = "A−",
                        style = MaterialTheme.typography.labelMedium,
                        color = if (fontScaleStep > -1) p.inkPrimary else p.inkMuted,
                        modifier = Modifier
                            .clickable(enabled = fontScaleStep > -1) { onAdjustFontScale(-1) }
                            .padding(horizontal = 7.dp, vertical = 4.dp)
                    )
                    Text(
                        text = "A+",
                        style = MaterialTheme.typography.labelMedium,
                        color = if (fontScaleStep < 2) p.inkPrimary else p.inkMuted,
                        modifier = Modifier
                            .clickable(enabled = fontScaleStep < 2) { onAdjustFontScale(1) }
                            .padding(horizontal = 7.dp, vertical = 4.dp)
                    )
                    IconButton(onClick = ::shareStory, modifier = Modifier.size(34.dp)) {
                        Icon(
                            imageVector = Icons.Outlined.Share,
                            contentDescription = if (isId) "Bagikan" else "Share",
                            tint = p.inkPrimary,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    IconButton(onClick = onToggleSave, modifier = Modifier.size(34.dp)) {
                        Icon(
                            imageVector = if (isSaved) Icons.Rounded.Bookmark else Icons.Outlined.BookmarkBorder,
                            contentDescription = if (isId) "Simpan" else "Save",
                            tint = if (isSaved) p.mastheadRed else p.inkSecondary,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    IconButton(onClick = onDismiss, modifier = Modifier.size(34.dp)) {
                        Icon(
                            imageVector = Icons.Outlined.Close,
                            contentDescription = if (isId) "Tutup" else "Close",
                            tint = p.inkPrimary,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }
            DoubleHairlineRule(modifier = Modifier.padding(horizontal = 16.dp))

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp, vertical = 16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Text(
                    text = item.headline(language),
                    style = MaterialTheme.typography.headlineLarge.copy(
                        fontFamily = NewsreaderSerif,
                        lineHeight = 33.sp
                    ),
                    color = p.inkPrimary
                )

                val epistemicCaption = remember(item.id, language) {
                    when {
                        item.scientificDossier != null -> {
                            val sci = item.scientificDossier
                            if (sci.isPeerReviewed) {
                                if (isId) "Tinjauan sejawat · Jurnal ilmiah" else "Peer-reviewed · Scientific journal"
                            } else {
                                if (isId) "Pra-cetak ilmiah · Menunggu tinjauan sejawat" else "Scientific preprint · Pending peer review"
                            }
                        }
                        item.companyProjectDossier != null -> {
                            val comp = item.companyProjectDossier
                            if (isId) "${comp.companyName} · ${comp.stage.label(language)}"
                            else "${comp.companyName} · ${comp.stage.label(language)}"
                        }
                        else -> item.statusLabel(language).takeIf { it.isNotBlank() }
                    }
                }
                if (!epistemicCaption.isNullOrBlank()) {
                    Text(
                        text = epistemicCaption,
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontWeight = FontWeight.Medium,
                            letterSpacing = 0.4.sp
                        ),
                        color = p.accentWorld
                    )
                }

                if (!item.imageUrl.isNullOrBlank() && !imageFailed) {
                    AsyncImage(
                        model = item.imageUrl,
                        contentDescription = item.headline(language),
                        contentScale = ContentScale.Crop,
                        onError = { imageFailed = true },
                        modifier = Modifier
                            .fillMaxWidth()
                            .aspectRatio(16f / 10f)
                            .clip(RoundedCornerShape(4.dp))
                            .background(p.paperDeep)
                    )
                }

                // Clean Justified & First-Line Indented Article Body
                CleanEditorialProse(
                    rawText = activeArticleProse,
                    bodyFontSize = bodyFontSize,
                    bodyLineHeight = bodyLineHeight
                )

                if (isFetchingFullArticle) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.padding(vertical = 4.dp)
                    ) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(15.dp),
                            strokeWidth = 1.8.dp,
                            color = p.mastheadRed
                        )
                        Text(
                            text = if (isId) "Memuat teks artikel penuh..." else "Loading full article text...",
                            style = MaterialTheme.typography.labelSmall,
                            color = p.inkMuted
                        )
                    }
                }

                HairlineDivider()

                // Action Row: Toggle Personal Note & Open Original Site
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = { noteExpanded = !noteExpanded },
                        shape = RoundedCornerShape(4.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.EditNote,
                            contentDescription = null,
                            tint = p.inkPrimary,
                            modifier = Modifier.size(17.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = if (isId) "Catatan Saya" else "My Note",
                            style = MaterialTheme.typography.labelLarge,
                            color = p.inkPrimary
                        )
                    }

                    Button(
                        onClick = { runCatching { uriHandler.openUri(item.sourceUrl) } },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = p.inkPrimary,
                            contentColor = p.paper
                        ),
                        shape = RoundedCornerShape(4.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Outlined.OpenInNew,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = if (isId) "Situs Asli" else "Original Site",
                            style = MaterialTheme.typography.labelLarge
                        )
                    }
                }

                AnimatedVisibility(visible = noteExpanded) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(p.paperDeep, RoundedCornerShape(6.dp))
                            .padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OutlinedTextField(
                            value = noteText,
                            onValueChange = {
                                noteText = it
                                noteSavedFeedback = false
                            },
                            placeholder = {
                                Text(
                                    text = if (isId) "Tulis catatan pribadi Anda untuk kiriman ini..."
                                    else "Add a personal note on this story...",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = p.inkMuted
                                )
                            },
                            minLines = 2,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            if (noteSavedFeedback) {
                                Text(
                                    text = if (isId) "Catatan tersimpan" else "Note saved",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = p.accentLive
                                )
                            } else {
                                Spacer(Modifier.width(1.dp))
                            }
                            Button(
                                onClick = {
                                    onSaveNote(noteText, emptyList())
                                    if (!isSaved && noteText.isNotBlank()) onToggleSave()
                                    noteSavedFeedback = true
                                },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = p.accentWorld,
                                    contentColor = Color.White
                                ),
                                shape = RoundedCornerShape(4.dp)
                            ) {
                                Text(
                                    text = if (isId) "Simpan" else "Save",
                                    style = MaterialTheme.typography.labelLarge
                                )
                            }
                        }
                    }
                }

                Spacer(Modifier.height(24.dp))
            }
        }
    }
}
