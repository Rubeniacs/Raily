package com.example.ui.editorial

import android.content.Intent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
 * - Renders multi-paragraph justified prose with first-line paragraph indents.
 * - Automatically loads full webpage text in place when a feed summary is short.
 * - Displays clean, human-readable verification context (Peer-Reviewed vs Preprint for science;
 *   development stage & corporate-disclosure reminder for tech announcements) — zero robot codes.
 * - Supports A-/A+ font scaling, native Share, Bookmark, and Personal Notes with linked stories.
 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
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
    val estimatedMinutes = remember(activeArticleProse) {
        val words = activeArticleProse.split(Regex("\\s+")).count { it.isNotBlank() }
        (words / 200).coerceAtLeast(1)
    }
    val humanDate = remember(item.publishedDate, language) {
        IntelligenceV2Fetcher.formatHumanDate(item.publishedDate, language)
    }

    var noteExpanded by remember(item.id) {
        mutableStateOf(!existingNote?.noteText.isNullOrBlank())
    }
    var noteText by remember(item.id, existingNote?.noteText) {
        mutableStateOf(existingNote?.noteText.orEmpty())
    }
    var linkedIds by remember(item.id, existingNote?.linkedItemIdsCsv) {
        mutableStateOf(
            existingNote?.linkedItemIdsCsv
                ?.split(",")
                ?.map { it.trim() }
                ?.filter { it.isNotBlank() }
                ?.toSet()
                ?: emptySet()
        )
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
                    Text(
                        text = buildString {
                            if (humanDate.isNotBlank()) append(humanDate)
                            if (isNotEmpty()) append("  ·  ")
                            append(if (isId) "$estimatedMinutes mnt baca" else "$estimatedMinutes min read")
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = p.inkSecondary
                    )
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

                // Clean human epistemic note for Scientific Papers (Peer-Reviewed vs Preprint)
                item.scientificDossier?.let { sci ->
                    val accent = if (sci.isPeerReviewed) p.accentLive else p.accentOchre
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(accent.copy(alpha = 0.08f), RoundedCornerShape(4.dp))
                            .border(0.75.dp, accent.copy(alpha = 0.35f), RoundedCornerShape(4.dp))
                            .padding(horizontal = 12.dp, vertical = 9.dp),
                        verticalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        Text(
                            text = if (sci.isPeerReviewed) {
                                if (isId) "Jurnal Peer-Reviewed · ${sci.institutionLab}" else "Peer-Reviewed Journal · ${sci.institutionLab}"
                            } else {
                                if (isId) "Riset Awal (Preprint) · Belum melalui tinjauan sejawat" else "Preprint Manuscript · Not yet peer-reviewed"
                            },
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                            color = accent
                        )
                        if (sci.authors.isNotBlank()) {
                            Text(
                                text = sci.authors,
                                style = MaterialTheme.typography.bodySmall,
                                color = p.inkSecondary
                            )
                        }
                    }
                }

                // Clean human epistemic note for Technology Company Disclosures
                item.companyProjectDossier?.let { proj ->
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(p.accentNavy.copy(alpha = 0.07f), RoundedCornerShape(4.dp))
                            .border(0.75.dp, p.accentNavy.copy(alpha = 0.35f), RoundedCornerShape(4.dp))
                            .padding(horizontal = 12.dp, vertical = 9.dp),
                        verticalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        Text(
                            text = "${proj.companyName}  ·  ${proj.stage.label(language)}",
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                            color = p.accentNavy
                        )
                        Text(
                            text = if (isId) "Rilis resmi perusahaan — bedakan klaim internal dari validasi independen."
                            else "Official company release — distinguish corporate claims from independent verification.",
                            style = MaterialTheme.typography.bodySmall,
                            color = p.inkSecondary
                        )
                    }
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

                        if (relatedItems.isNotEmpty()) {
                            Text(
                                text = if (isId) "Tautkan dengan kiriman terkait:" else "Link with related stories:",
                                style = MaterialTheme.typography.labelSmall,
                                color = p.inkSecondary
                            )
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                relatedItems.take(4).forEach { rel ->
                                    val selected = linkedIds.contains(rel.id)
                                    Text(
                                        text = rel.headline(language).take(30) + "…",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (selected) p.paper else p.inkPrimary,
                                        modifier = Modifier
                                            .background(
                                                if (selected) p.accentWorld else p.paper,
                                                RoundedCornerShape(14.dp)
                                            )
                                            .border(0.75.dp, p.rule, RoundedCornerShape(14.dp))
                                            .clickable {
                                                linkedIds = if (selected) linkedIds - rel.id else linkedIds + rel.id
                                                noteSavedFeedback = false
                                            }
                                            .padding(horizontal = 10.dp, vertical = 5.dp)
                                    )
                                }
                            }
                        }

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
                                    onSaveNote(noteText, linkedIds.toList())
                                    if (!isSaved && (noteText.isNotBlank() || linkedIds.isNotEmpty())) onToggleSave()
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
