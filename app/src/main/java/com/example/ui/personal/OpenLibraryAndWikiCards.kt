package com.example.ui.personal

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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.OpenInNew
import androidx.compose.material.icons.outlined.AutoStories
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.data.remote.LiveOpenLibraryBook
import com.example.data.remote.LiveWikiHistoryItem
import com.example.domain.HistoricalEra
import com.example.ui.OpenLibrarySearchState
import com.example.ui.components.CategoryKicker
import com.example.ui.components.DataOriginInline
import com.example.ui.components.EditorialPaperBox
import com.example.ui.components.HairlineDivider
import com.example.ui.theme.BarlowCondensed
import com.example.ui.theme.LocalRailyPaper

@Composable
fun OpenLibrarySearchCard(
    searchState: OpenLibrarySearchState,
    onQueryChange: (String) -> Unit,
    onSearch: (String) -> Unit,
    onClear: () -> Unit,
    modifier: Modifier = Modifier
) {
    val p = LocalRailyPaper.current
    val uriHandler = LocalUriHandler.current

    EditorialPaperBox(
        modifier = modifier.fillMaxWidth(),
        elevated = true,
        borderColor = p.rule,
        contentPadding = 14.dp
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                CategoryKicker(label = "Bibliographic Wire", squareColor = p.accentLive)
                Text("Open Library Search", style = MaterialTheme.typography.headlineMedium, color = p.inkPrimary)
            }
            DataOriginInline(isLive = true, sourceLabel = "LIVE API")
        }
        Spacer(Modifier.height(4.dp))
        Text(
            text = "Search bibliographic records and archival covers from Internet Archive Open Library.",
            style = MaterialTheme.typography.bodySmall,
            color = p.inkSecondary
        )
        Spacer(Modifier.height(10.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Surface(
                shape = RoundedCornerShape(2.dp),
                color = p.paper,
                border = BorderStroke(0.85.dp, p.ruleStrong.copy(alpha = 0.45f)),
                modifier = Modifier.weight(1f)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 10.dp, vertical = 11.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(Icons.Outlined.Search, contentDescription = null, tint = p.inkMuted, modifier = Modifier.size(17.dp))
                    BasicTextField(
                        value = searchState.query,
                        onValueChange = onQueryChange,
                        singleLine = true,
                        textStyle = MaterialTheme.typography.bodyMedium.copy(color = p.inkPrimary),
                        cursorBrush = SolidColor(p.mastheadRed),
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                        keyboardActions = KeyboardActions(onSearch = {
                            if (searchState.query.isNotBlank()) onSearch(searchState.query)
                        }),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("open_library_input"),
                        decorationBox = { inner ->
                            if (searchState.query.isEmpty()) {
                                Text("Title, author, or topic", style = MaterialTheme.typography.bodySmall, color = p.inkMuted)
                            }
                            inner()
                        }
                    )
                    if (searchState.query.isNotEmpty()) {
                        IconButton(onClick = onClear, modifier = Modifier.size(24.dp)) {
                            Icon(Icons.Outlined.Close, contentDescription = "Clear search", tint = p.inkMuted, modifier = Modifier.size(15.dp))
                        }
                    }
                }
            }
            Button(
                onClick = { if (searchState.query.isNotBlank()) onSearch(searchState.query) },
                enabled = searchState.query.isNotBlank() && !searchState.isLoading,
                shape = RoundedCornerShape(2.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = p.mastheadRed,
                    contentColor = p.onAccent
                ),
                modifier = Modifier
                    .height(44.dp)
                    .testTag("open_library_search_btn")
            ) {
                if (searchState.isLoading) {
                    CircularProgressIndicator(modifier = Modifier.size(15.dp), strokeWidth = 1.8.dp, color = p.onAccent)
                } else {
                    Text("SEARCH", style = MaterialTheme.typography.labelMedium)
                }
            }
        }

        searchState.error?.let { err ->
            Spacer(Modifier.height(8.dp))
            Text(err, style = MaterialTheme.typography.labelSmall, color = p.mastheadRed)
        }

        if (searchState.hasSearched && !searchState.isLoading && searchState.error == null && searchState.results.isEmpty()) {
            Spacer(Modifier.height(10.dp))
            Text("No matching editions found for \"${searchState.query}\".", style = MaterialTheme.typography.bodySmall, color = p.inkMuted)
        }

        if (searchState.results.isNotEmpty()) {
            Spacer(Modifier.height(12.dp))
            HairlineDivider()
            searchState.results.take(6).forEachIndexed { idx, book ->
                OpenLibraryResultRow(
                    book = book,
                    onOpen = { runCatching { uriHandler.openUri(book.openLibraryUrl) } }
                )
                if (idx != minOf(5, searchState.results.lastIndex)) {
                    HairlineDivider()
                }
            }
        }
    }
}

@Composable
private fun OpenLibraryResultRow(
    book: LiveOpenLibraryBook,
    onOpen: () -> Unit
) {
    val p = LocalRailyPaper.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onOpen)
            .padding(vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        if (book.coverUrl != null) {
            AsyncImage(
                model = book.coverUrl,
                contentDescription = book.title,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .width(42.dp)
                    .aspectRatio(2f / 3f)
                    .clip(RoundedCornerShape(1.dp))
                    .border(0.75.dp, p.rule, RoundedCornerShape(1.dp))
                    .background(p.paper)
            )
        } else {
            Box(
                modifier = Modifier
                    .width(42.dp)
                    .aspectRatio(2f / 3f)
                    .clip(RoundedCornerShape(1.dp))
                    .border(0.75.dp, p.rule, RoundedCornerShape(1.dp))
                    .background(p.paper),
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Outlined.AutoStories, contentDescription = null, tint = p.inkMuted, modifier = Modifier.size(16.dp))
            }
        }
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(book.title, style = MaterialTheme.typography.headlineSmall, color = p.inkPrimary, maxLines = 2, overflow = TextOverflow.Ellipsis)
            Text("${book.author} · ${book.firstPublishYear}", style = MaterialTheme.typography.labelSmall, color = p.inkSecondary, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(book.publisher, style = MaterialTheme.typography.labelSmall, color = p.inkMuted, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        Icon(Icons.AutoMirrored.Outlined.OpenInNew, contentDescription = "Open on Open Library", tint = p.mastheadRed, modifier = Modifier.size(15.dp))
    }
}

@Composable
fun WikiLiveHistorySection(
    dateLabel: String?,
    events: List<LiveWikiHistoryItem>,
    modifier: Modifier = Modifier
) {
    val p = LocalRailyPaper.current
    val uriHandler = LocalUriHandler.current

    EditorialPaperBox(
        modifier = modifier.fillMaxWidth(),
        elevated = true,
        borderColor = p.rule,
        contentPadding = 14.dp
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                CategoryKicker(label = "Live Feed · Wikimedia", squareColor = p.accentLive)
                Text(
                    text = "Today's Wire${dateLabel?.let { " · $it" } ?: ""}",
                    style = MaterialTheme.typography.headlineSmall,
                    color = p.inkPrimary
                )
            }
            DataOriginInline(
                isLive = events.isNotEmpty(),
                sourceLabel = if (events.isNotEmpty()) "LIVE" else "SYNCING"
            )
        }
        Spacer(Modifier.height(8.dp))
        if (events.isEmpty()) {
            Text("Retrieving historical entries from Wikimedia…", style = MaterialTheme.typography.bodySmall, color = p.inkMuted)
        } else {
            HairlineDivider()
            events.take(5).forEachIndexed { idx, ev ->
                val isIdn = ev.era == HistoricalEra.INDONESIA
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .minimumInteractiveComponentSize()
                        .let { mod ->
                            if (ev.url.isNotBlank()) mod.clickable { runCatching { uriHandler.openUri(ev.url) } } else mod
                        }
                        .padding(vertical = 9.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.Top
                ) {
                    Text(
                        text = ev.year,
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontFamily = BarlowCondensed,
                            fontWeight = FontWeight.Bold,
                            fontFeatureSettings = "tnum"
                        ),
                        color = if (isIdn) p.mastheadRed else p.accentWorld,
                        modifier = Modifier.width(44.dp)
                    )
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        Text(
                            text = ev.title,
                            style = MaterialTheme.typography.titleSmall,
                            color = p.inkPrimary,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = ev.text,
                            style = MaterialTheme.typography.bodySmall,
                            color = p.inkSecondary,
                            maxLines = 3,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (ev.url.isNotBlank()) {
                            Text(
                                text = "READ WIKIMEDIA ENTRY →",
                                style = MaterialTheme.typography.labelSmall,
                                color = p.mastheadRed
                            )
                        }
                    }
                }
                if (idx != minOf(4, events.lastIndex)) {
                    HairlineDivider()
                }
            }
        }
    }
}
