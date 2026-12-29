package com.example.ui.general

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.domain.AppLanguage
import com.example.ui.ArticleReaderUiState
import com.example.ui.components.CategoryKicker
import com.example.ui.components.DoubleHairlineRule
import com.example.ui.components.EditorialPaperBox
import com.example.ui.components.EditorialStamp
import com.example.ui.components.HairlineDivider
import com.example.ui.theme.LocalRailyPaper
import com.example.ui.theme.NewsreaderSerif
import com.example.ui.theme.PublicSans
import com.mikepenz.markdown.m3.Markdown
import com.mikepenz.markdown.m3.markdownColor
import com.mikepenz.markdown.m3.markdownTypography

/**
 * ReadYou-inspired distraction-free Broadsheet Reader Sheet.
 * Powered by GDELT DOC 2.0 + dankito/Readability4J extraction + Mike Penz Compose Markdown Renderer.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ArticleReaderSheet(
    language: AppLanguage,
    readerState: ArticleReaderUiState,
    onAdjustFontScale: (Int) -> Unit,
    onRetry: () -> Unit,
    onDismiss: () -> Unit
) {
    val article = readerState.article ?: return
    val p = LocalRailyPaper.current
    val isId = language == AppLanguage.ID
    val uriHandler = LocalUriHandler.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    // Subtle desaturated broadsheet print photo treatment (matches reference)
    val printPhotoFilter = remember {
        val matrix = ColorMatrix().apply { setToSaturation(0.22f) }
        ColorFilter.colorMatrix(matrix)
    }

    val bodyFontSize = when (readerState.fontScaleStep) {
        -1 -> 14.sp
        0 -> 15.5.sp
        1 -> 17.5.sp
        else -> 19.5.sp
    }
    val bodyLineHeight = when (readerState.fontScaleStep) {
        -1 -> 21.5.sp
        0 -> 24.5.sp
        1 -> 27.5.sp
        else -> 30.5.sp
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = p.paper,
        contentColor = p.inkPrimary,
        shape = RoundedCornerShape(topStart = 4.dp, topEnd = 4.dp),
        dragHandle = {
            Box(
                modifier = Modifier
                    .padding(vertical = 12.dp)
                    .width(36.dp)
                    .height(2.5.dp)
                    .background(p.ruleStrong)
            )
        }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 36.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Top Reader Bar: Category Kicker + ReadYou-style A-/A+ font stepper + Open Original + Close
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                CategoryKicker(
                    label = if (article.isIndonesia) (if (isId) "Berita Indonesia" else "Indonesia Wire")
                    else (if (isId) "Berita Dunia" else "Global Wire"),
                    squareColor = if (article.isIndonesia) p.mastheadRed else p.accentWorld,
                    trailingText = article.domain,
                    isLiveDot = true,
                    modifier = Modifier.weight(1f)
                )

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(2.dp),
                        color = p.paperElevated,
                        border = BorderStroke(0.75.dp, p.rule)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = "A−",
                                style = MaterialTheme.typography.labelMedium,
                                color = if (readerState.fontScaleStep > -1) p.inkPrimary else p.inkMuted,
                                modifier = Modifier
                                    .clickable(enabled = readerState.fontScaleStep > -1) { onAdjustFontScale(-1) }
                                    .padding(horizontal = 8.dp, vertical = 5.dp)
                            )
                            Box(
                                modifier = Modifier
                                    .width(0.75.dp)
                                    .height(14.dp)
                                    .background(p.rule)
                            )
                            Text(
                                text = "A+",
                                style = MaterialTheme.typography.labelMedium,
                                color = if (readerState.fontScaleStep < 2) p.inkPrimary else p.inkMuted,
                                modifier = Modifier
                                    .clickable(enabled = readerState.fontScaleStep < 2) { onAdjustFontScale(1) }
                                    .padding(horizontal = 8.dp, vertical = 5.dp)
                            )
                        }
                    }

                    IconButton(
                        onClick = { runCatching { uriHandler.openUri(article.url) } },
                        modifier = Modifier.size(32.dp)
                    ) {
                        Icon(
                            Icons.AutoMirrored.Outlined.OpenInNew,
                            contentDescription = "Open original webpage",
                            tint = p.inkSecondary,
                            modifier = Modifier.size(17.dp)
                        )
                    }
                    IconButton(onClick = onDismiss, modifier = Modifier.size(32.dp)) {
                        Icon(
                            Icons.Outlined.Close,
                            contentDescription = "Close reader",
                            tint = p.inkPrimary,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }

            // Broadsheet Article Headline
            Text(
                text = readerState.extracted?.title ?: article.title,
                style = MaterialTheme.typography.displayMedium.copy(
                    fontSize = 26.sp,
                    lineHeight = 31.sp
                ),
                color = p.inkPrimary
            )

            // Byline + Timestamp + Reading Time + Cache Status
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    val bylineText = readerState.extracted?.byline ?: "${article.domain} · ${article.sourceCountry}"
                    Text(
                        text = bylineText,
                        style = MaterialTheme.typography.labelMedium,
                        color = p.inkSecondary
                    )
                    Text(
                        text = buildString {
                            append(article.seenDateDisplay)
                            readerState.extracted?.let {
                                append(
                                    if (isId) " · ${it.estimatedReadMinutes} mnt baca"
                                    else " · ${it.estimatedReadMinutes} min read"
                                )
                            }
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = p.inkMuted
                    )
                }
                readerState.extracted?.let { ex ->
                    EditorialStamp(
                        text = if (ex.isFromCache) (if (isId) "CACHE OFFLINE" else "OFFLINE CACHE")
                        else (if (isId) "MODE BACA" else "READER MODE"),
                        accentColor = if (ex.isFromCache) p.accentOchre else p.accentLive,
                        backgroundColor = if (ex.isFromCache) p.accentOchreBg else p.accentLiveBg
                    )
                }
            }

            DoubleHairlineRule(strongTop = true)

            // Editorial Lead Photo (if GDELT provided a valid socialimage)
            if (!article.imageUrl.isNullOrBlank()) {
                AsyncImage(
                    model = article.imageUrl,
                    contentDescription = article.title,
                    contentScale = ContentScale.Crop,
                    colorFilter = printPhotoFilter,
                    modifier = Modifier
                        .fillMaxWidth()
                        .aspectRatio(16f / 9f)
                        .clip(RoundedCornerShape(2.dp))
                        .border(0.85.dp, p.rule, RoundedCornerShape(2.dp))
                        .background(p.paperElevated)
                )
            }

            // Reader Body States
            when {
                readerState.isLoading -> {
                    EditorialPaperBox(
                        modifier = Modifier.fillMaxWidth(),
                        elevated = true,
                        contentPadding = 20.dp
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(18.dp),
                                strokeWidth = 2.dp,
                                color = p.mastheadRed
                            )
                            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(
                                    if (isId) "Menyiapkan tampilan baca bersih…" else "Extracting clean reader edition…",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = p.inkPrimary
                                )
                                Text(
                                    if (isId) "Membersihkan iklan & tata letak dengan Readability4J."
                                    else "Stripping ads & layout clutter with Readability4J.",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = p.inkMuted
                                )
                            }
                        }
                    }
                }

                readerState.error != null -> {
                    EditorialPaperBox(
                        modifier = Modifier.fillMaxWidth(),
                        elevated = true,
                        contentPadding = 16.dp
                    ) {
                        CategoryKicker(
                            label = if (isId) "Ekstraksi Dibatasi Penerbit" else "Publisher Extraction Blocked",
                            squareColor = p.accentOchre
                        )
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = if (isId) {
                                "Situs penerbit membatasi mode baca otomatis (${readerState.error}). Kamu bisa membuka artikel lengkap langsung di ${article.domain}."
                            } else {
                                "This publisher restricts automated reader extraction (${readerState.error}). You can open the full dispatch directly on ${article.domain}."
                            },
                            style = MaterialTheme.typography.bodyMedium,
                            color = p.inkSecondary
                        )
                        Spacer(Modifier.height(12.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedButton(
                                onClick = onRetry,
                                shape = RoundedCornerShape(2.dp),
                                border = BorderStroke(0.85.dp, p.ruleStrong),
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Outlined.Refresh, contentDescription = null, tint = p.inkPrimary, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(5.dp))
                                Text(if (isId) "COBA LAGI" else "RETRY", style = MaterialTheme.typography.labelMedium, color = p.inkPrimary)
                            }
                            Button(
                                onClick = { runCatching { uriHandler.openUri(article.url) } },
                                shape = RoundedCornerShape(2.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = p.mastheadRed,
                                    contentColor = p.onAccent
                                ),
                                modifier = Modifier.weight(1.3f)
                            ) {
                                Text(if (isId) "BUKA ASLI" else "OPEN ORIGINAL", style = MaterialTheme.typography.labelMedium)
                            }
                        }
                    }
                }

                readerState.extracted != null -> {
                    Markdown(
                        content = readerState.extracted.markdownContent,
                        colors = markdownColor(
                            text = p.inkPrimary,
                            codeBackground = p.paperElevated,
                            dividerColor = p.rule
                        ),
                        typography = markdownTypography(
                            h1 = MaterialTheme.typography.headlineLarge.copy(fontFamily = NewsreaderSerif),
                            h2 = MaterialTheme.typography.headlineMedium.copy(fontFamily = NewsreaderSerif),
                            h3 = MaterialTheme.typography.headlineSmall.copy(fontFamily = NewsreaderSerif),
                            text = MaterialTheme.typography.bodyLarge.copy(
                                fontFamily = PublicSans,
                                fontSize = bodyFontSize,
                                lineHeight = bodyLineHeight
                            ),
                            paragraph = MaterialTheme.typography.bodyLarge.copy(
                                fontFamily = PublicSans,
                                fontSize = bodyFontSize,
                                lineHeight = bodyLineHeight
                            ),
                            quote = MaterialTheme.typography.bodyLarge.copy(
                                fontFamily = NewsreaderSerif,
                                fontStyle = FontStyle.Italic,
                                fontSize = bodyFontSize,
                                lineHeight = bodyLineHeight
                            )
                        ),
                        modifier = Modifier.fillMaxWidth()
                    )

                    Spacer(Modifier.height(6.dp))
                    HairlineDivider()

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { runCatching { uriHandler.openUri(article.url) } }
                            .padding(vertical = 8.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = if (isId) "SUMBER · GDELT DOC 2.0" else "SOURCE · GDELT DOC 2.0",
                                style = MaterialTheme.typography.labelSmall,
                                color = p.inkMuted
                            )
                            Text(
                                text = if (isId) "Baca artikel asli di ${article.domain}" else "Read original on ${article.domain}",
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                color = p.mastheadRed
                            )
                        }
                        Icon(
                            Icons.AutoMirrored.Outlined.OpenInNew,
                            contentDescription = "Open publisher page",
                            tint = p.mastheadRed,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            }
        }
    }
}
