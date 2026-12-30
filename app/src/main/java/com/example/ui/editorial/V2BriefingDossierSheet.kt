package com.example.ui.editorial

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
import androidx.compose.material.icons.automirrored.outlined.Article
import androidx.compose.material.icons.automirrored.outlined.OpenInNew
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.LineBreak
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextIndent
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.data.local.ResearchNoteEntity
import com.example.data.remote.LiveNewsArticle
import com.example.domain.AppLanguage
import com.example.domain.V2BriefingItem
import com.example.ui.components.DoubleHairlineRule
import com.example.ui.components.HairlineDivider
import com.example.ui.theme.LocalRailyPaper
import com.example.ui.theme.NewsreaderSerif
import com.example.ui.theme.PublicSans

/**
 * Clean, human-centered story & note sheet — zero robot codes, zero weird jargon.
 * Renders justified paragraphs with first-line indent, one-tap full article reader,
 * original website link, and personal notes.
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
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    val bodyFontSize = (15.5f + fontScaleStep * 1.5f).sp
    val bodyLineHeight = (24.5f + fontScaleStep * 2.2f).sp

    var noteText by remember(item.id, existingNote?.noteText) {
        mutableStateOf(existingNote?.noteText.orEmpty())
    }
    var noteSavedFeedback by remember(item.id) { mutableStateOf(false) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = p.paper,
        shape = RoundedCornerShape(topStart = 8.dp, topEnd = 8.dp),
        dragHandle = null
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            // Clean Header Bar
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
                        color = p.mastheadRed
                    )
                    if (item.publishedDate.isNotBlank()) {
                        Text(
                            text = item.publishedDate,
                            style = MaterialTheme.typography.labelSmall,
                            color = p.inkSecondary
                        )
                    }
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = "A-",
                        style = MaterialTheme.typography.labelMedium,
                        color = p.inkSecondary,
                        modifier = Modifier
                            .clickable { onAdjustFontScale(-1) }
                            .padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                    Text(
                        text = "A+",
                        style = MaterialTheme.typography.labelMedium,
                        color = p.inkPrimary,
                        modifier = Modifier
                            .clickable { onAdjustFontScale(1) }
                            .padding(horizontal = 8.dp, vertical = 4.dp)
                    )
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

                if (!item.imageUrl.isNullOrBlank()) {
                    AsyncImage(
                        model = item.imageUrl,
                        contentDescription = item.headline(language),
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .fillMaxWidth()
                            .aspectRatio(16f / 10f)
                            .clip(RoundedCornerShape(4.dp))
                    )
                }

                // Clean Justified & First-Line Indented Body Paragraphs
                val paragraphs = buildList {
                    add(item.whatHappened(language))
                    item.whyItMatters(language).takeIf { it.isNotBlank() }?.let { add(it) }
                    item.mechanism(language).takeIf { it.isNotBlank() }?.let { add(it) }
                }.filter { it.isNotBlank() }

                paragraphs.forEach { para ->
                    Text(
                        text = para,
                        style = MaterialTheme.typography.bodyLarge.copy(
                            fontFamily = PublicSans,
                            fontSize = bodyFontSize,
                            lineHeight = bodyLineHeight,
                            textAlign = TextAlign.Justify,
                            textIndent = TextIndent(firstLine = 24.sp),
                            lineBreak = LineBreak.Paragraph
                        ),
                        color = p.inkPrimary
                    )
                }

                // Action Buttons: Full Reader & Original Website
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Button(
                        onClick = {
                            onOpenFullReader(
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
                                    isIndonesia = item.categoryCode in setOf("C", "D")
                                )
                            )
                        },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = p.mastheadRed,
                            contentColor = Color.White
                        ),
                        shape = RoundedCornerShape(4.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Outlined.Article,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = if (isId) "Baca Artikel Penuh" else "Read Full Article",
                            style = MaterialTheme.typography.labelLarge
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

                HairlineDivider()

                // Simple Personal Note Box
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(p.paperDeep, RoundedCornerShape(6.dp))
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = if (isId) "Catatan Saya" else "My Note",
                        style = MaterialTheme.typography.labelLarge,
                        color = p.inkPrimary
                    )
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
                                text = if (isId) "Tersimpan" else "Saved",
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

                Spacer(Modifier.height(24.dp))
            }
        }
    }
}
