package com.example.ui.personal

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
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
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.domain.AppLanguage
import com.example.domain.BookPick
import com.example.domain.HistoricalEvent
import com.example.domain.InterestTopic
import com.example.ui.components.CategoryKicker
import com.example.ui.components.DoubleHairlineRule
import com.example.ui.components.EditorialFilterChip
import com.example.ui.components.EditorialPaperBox
import com.example.ui.components.HairlineDivider
import com.example.ui.theme.LocalRailyPaper
import com.example.ui.theme.NewsreaderSerif
import com.example.ui.theme.PublicSans
import com.mikepenz.markdown.m3.Markdown
import com.mikepenz.markdown.m3.markdownColor
import com.mikepenz.markdown.m3.markdownTypography

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BookDetailSheet(
    book: BookPick,
    isSaved: Boolean,
    onToggleSave: () -> Unit,
    onDismiss: () -> Unit
) {
    val p = LocalRailyPaper.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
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
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                CategoryKicker(label = "Book Review · ${book.monographCode}", squareColor = p.mastheadRed)
                IconButton(onClick = onDismiss, modifier = Modifier.size(34.dp)) {
                    Icon(Icons.Outlined.Close, contentDescription = "Close book sheet", tint = p.inkPrimary, modifier = Modifier.size(19.dp))
                }
            }

            Text(
                book.title,
                style = MaterialTheme.typography.displayMedium.copy(fontSize = 26.sp, lineHeight = 31.sp),
                color = p.inkPrimary
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    "${book.author} · ${book.publisher} (${book.publicationDate})",
                    style = MaterialTheme.typography.labelSmall,
                    color = p.inkSecondary,
                    modifier = Modifier.weight(1f)
                )
                Row(
                    modifier = Modifier
                        .clickable(onClick = onToggleSave)
                        .padding(horizontal = 6.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        if (isSaved) "Saved" else "Save",
                        style = MaterialTheme.typography.labelMedium,
                        color = if (isSaved) p.mastheadRed else p.inkSecondary
                    )
                    Icon(
                        imageVector = if (isSaved) Icons.Rounded.Bookmark else Icons.Outlined.BookmarkBorder,
                        contentDescription = "Save book",
                        tint = if (isSaved) p.mastheadRed else p.inkSecondary,
                        modifier = Modifier.size(17.dp)
                    )
                }
            }

            DoubleHairlineRule(strongTop = true)

            EditorialPaperBox(modifier = Modifier.fillMaxWidth(), elevated = true, contentPadding = 14.dp) {
                CategoryKicker(label = "Why It Is Worth Reading", squareColor = p.accentOchre)
                Spacer(Modifier.height(6.dp))
                Markdown(
                    content = "> ${book.whyWorthReading}",
                    colors = markdownColor(text = p.inkPrimary, dividerColor = p.rule),
                    typography = markdownTypography(
                        quote = MaterialTheme.typography.bodyLarge.copy(
                            fontFamily = NewsreaderSerif
                        )
                    ),
                    modifier = Modifier.fillMaxWidth()
                )
            }

            Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                CategoryKicker(label = "Overview", squareColor = p.accentNavy)
                Markdown(
                    content = book.description,
                    colors = markdownColor(text = p.inkSecondary, dividerColor = p.rule),
                    typography = markdownTypography(
                        paragraph = MaterialTheme.typography.bodyMedium.copy(fontFamily = PublicSans)
                    ),
                    modifier = Modifier.fillMaxWidth()
                )
            }

            HairlineDivider()

            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text("INTELLECTUAL FIT", style = MaterialTheme.typography.labelSmall, color = p.inkMuted)
                Text(book.whyFitsInterests, style = MaterialTheme.typography.bodySmall, color = p.inkSecondary)
                Text("Subject: ${book.genre}", style = MaterialTheme.typography.labelSmall, color = p.inkMuted)
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HistoryDetailSheet(
    event: HistoricalEvent,
    onDismiss: () -> Unit
) {
    val p = LocalRailyPaper.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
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
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                CategoryKicker(
                    label = "${event.year} · ${event.era.label}",
                    squareColor = p.mastheadRed,
                    trailingText = event.location,
                    modifier = Modifier.weight(1f)
                )
                IconButton(onClick = onDismiss, modifier = Modifier.size(34.dp)) {
                    Icon(Icons.Outlined.Close, contentDescription = "Close history sheet", tint = p.inkPrimary, modifier = Modifier.size(19.dp))
                }
            }

            Text(
                event.title,
                style = MaterialTheme.typography.displayMedium.copy(fontSize = 25.sp, lineHeight = 30.sp),
                color = p.inkPrimary
            )
            Text(event.dateDisplay, style = MaterialTheme.typography.labelSmall, color = p.inkMuted)

            DoubleHairlineRule(strongTop = true)

            Text(event.summary, style = MaterialTheme.typography.bodyLarge, color = p.inkPrimary)
            Text(event.historicalContext, style = MaterialTheme.typography.bodyMedium, color = p.inkSecondary)

            EditorialPaperBox(modifier = Modifier.fillMaxWidth(), elevated = true, contentPadding = 14.dp) {
                CategoryKicker(label = "Why It Mattered", squareColor = p.accentOchre)
                Spacer(Modifier.height(6.dp))
                Text(event.whyItMattered, style = MaterialTheme.typography.bodyMedium, color = p.inkPrimary)
                Spacer(Modifier.height(6.dp))
                Text(event.longTermSignificance, style = MaterialTheme.typography.bodySmall, color = p.inkSecondary)
            }

            Text(
                "Sources: ${event.sources.joinToString(" · ")}",
                style = MaterialTheme.typography.labelSmall,
                color = p.inkMuted
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun InterestProfileSheet(
    language: AppLanguage,
    interests: List<InterestTopic>,
    onToggleInterest: (String, Boolean) -> Unit,
    onDismiss: () -> Unit
) {
    val p = LocalRailyPaper.current
    val isId = language == AppLanguage.ID
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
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
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    CategoryKicker(label = if (isId) "Profil Bacaan" else "Editorial Profile", squareColor = p.mastheadRed)
                    Text(if (isId) "Minat Bacaan" else "Reading Interests", style = MaterialTheme.typography.headlineLarge, color = p.inkPrimary)
                    Text(
                        if (isId) "Pilih topik yang ingin diprioritaskan di Ulasan Raily."
                        else "Select subjects to prioritize in Raily Review.",
                        style = MaterialTheme.typography.bodySmall,
                        color = p.inkSecondary
                    )
                }
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Outlined.Close, contentDescription = "Close interests sheet", tint = p.inkPrimary)
                }
            }

            DoubleHairlineRule(strongTop = true)

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(7.dp),
                verticalArrangement = Arrangement.spacedBy(7.dp)
            ) {
                interests.forEach { topic ->
                    EditorialFilterChip(
                        label = topic.name,
                        selected = topic.enabled,
                        accentColor = p.mastheadRed,
                        onClick = { onToggleInterest(topic.id, !topic.enabled) }
                    )
                }
            }

            Spacer(Modifier.height(6.dp))
            Button(
                onClick = onDismiss,
                shape = RoundedCornerShape(2.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = p.mastheadRed,
                    contentColor = p.onAccent
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(46.dp)
            ) {
                Text(if (isId) "SIMPAN PREFERENSI" else "SAVE PREFERENCES", style = MaterialTheme.typography.labelLarge)
            }
        }
    }
}
