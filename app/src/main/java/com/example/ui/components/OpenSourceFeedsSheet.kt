package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.OpenInNew
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.remote.FeedSourceId
import com.example.data.remote.FeedState
import com.example.data.remote.FeedStatus
import com.example.domain.AppLanguage
import com.example.ui.theme.LocalRailyPaper
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

// Non-weather public data wires shown in the UI
private val visibleWireSources = listOf(
    FeedSourceId.LIVE_EDITORIAL,
    FeedSourceId.FRANKFURTER_FX,
    FeedSourceId.WORLD_BANK,
    FeedSourceId.USGS_QUAKES,
    FeedSourceId.WIKIMEDIA,
    FeedSourceId.GDELT_NEWS
)

private val sheetWireSources = visibleWireSources + FeedSourceId.OPEN_LIBRARY

/**
 * Compact hairline wire strip under the masthead rule — non-weather public data sources only.
 */
@Composable
fun OpenSourceStatusBar(
    language: AppLanguage,
    feedStates: Map<FeedSourceId, FeedState>,
    isRefreshing: Boolean,
    onRefresh: () -> Unit,
    onOpenDetails: () -> Unit,
    modifier: Modifier = Modifier
) {
    val p = LocalRailyPaper.current
    val isId = language == AppLanguage.ID
    val activeCount = visibleWireSources.count {
        feedStates[it]?.status == FeedStatus.LIVE || feedStates[it]?.status == FeedStatus.CACHED
    }
    val liveCount = visibleWireSources.count { feedStates[it]?.status == FeedStatus.LIVE }
    val dotColor = when {
        liveCount > 0 -> p.accentLive
        activeCount > 0 -> p.accentOchre
        else -> p.inkMuted
    }

    Row(
        modifier = modifier
            .fillMaxWidth()
            .clickable { onOpenDetails() }
            .padding(vertical = 2.dp)
            .testTag("open_source_status_bar"),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            modifier = Modifier.weight(1f)
        ) {
            Box(
                modifier = Modifier
                    .size(6.dp)
                    .clip(CircleShape)
                    .background(dotColor)
            )
            Text(
                text = when {
                    isRefreshing -> if (isId) "MENGAMBIL BERITA OPEN-SOURCE…" else "FETCHING OPEN-SOURCE NEWS…"
                    liveCount > 0 -> if (isId) "$liveCount/${visibleWireSources.size} SUMBER OPEN-SOURCE AKTIF · GDELT · CC-BY · GOV · WB"
                    else "$liveCount/${visibleWireSources.size} OPEN-SOURCE WIRES LIVE · GDELT · CC-BY · GOV · WB"
                    activeCount > 0 -> if (isId) "$activeCount/${visibleWireSources.size} TERSIMPAN OFFLINE · KETUK UNTUK DETAIL"
                    else "$activeCount/${visibleWireSources.size} CACHED OFFLINE · TAP FOR SOURCES"
                    else -> if (isId) "SUMBER OPEN-SOURCE · KETUK UNTUK MUAT ULANG"
                    else "OPEN-SOURCE WIRES · TAP TO REFRESH"
                },
                style = MaterialTheme.typography.labelSmall,
                color = p.inkMuted,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        IconButton(
            onClick = onRefresh,
            enabled = !isRefreshing,
            modifier = Modifier
                .size(34.dp)
                .testTag("refresh_open_source_button")
        ) {
            if (isRefreshing) {
                CircularProgressIndicator(
                    modifier = Modifier.size(14.dp),
                    strokeWidth = 1.6.dp,
                    color = p.mastheadRed
                )
            } else {
                Icon(
                    Icons.Rounded.Refresh,
                    contentDescription = if (isId) "Muat ulang sumber" else "Refresh sources",
                    tint = p.inkSecondary,
                    modifier = Modifier.size(16.dp)
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun OpenSourceFeedsSheet(
    language: AppLanguage,
    feedStates: Map<FeedSourceId, FeedState>,
    isRefreshing: Boolean,
    onRefreshAll: () -> Unit,
    onDismiss: () -> Unit
) {
    val p = LocalRailyPaper.current
    val isId = language == AppLanguage.ID
    val uriHandler = LocalUriHandler.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val sdf = SimpleDateFormat("d MMM HH:mm", Locale.US)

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
                .padding(bottom = 32.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    CategoryKicker(
                        label = if (isId) "Transparansi Data" else "Data Transparency",
                        squareColor = p.accentLive
                    )
                    Text(
                        if (isId) "Sumber Data Terbuka" else "Open-Source Wires",
                        style = MaterialTheme.typography.headlineLarge,
                        color = p.inkPrimary
                    )
                }
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Rounded.Close, contentDescription = "Close sources sheet", tint = p.inkSecondary)
                }
            }
            Text(
                text = if (isId) {
                    "Raily terhubung langsung ke API publik terbuka tanpa kunci API (GDELT DOC 2.0, ECB Frankfurter, World Bank, USGS, Wikimedia, dan Open Library) serta menyimpannya untuk baca offline."
                } else {
                    "Raily connects directly to keyless public APIs (GDELT DOC 2.0, ECB Frankfurter, World Bank, USGS, Wikimedia, and Open Library) and caches responses locally for offline reading."
                },
                style = MaterialTheme.typography.bodySmall,
                color = p.inkSecondary
            )

            DoubleHairlineRule(strongTop = true)

            sheetWireSources.forEachIndexed { idx, id ->
                val state = feedStates[id] ?: FeedState(id)
                val (label, color, bg) = when (state.status) {
                    FeedStatus.LIVE -> Triple(if (isId) "AKTIF" else "LIVE", p.accentLive, p.accentLiveBg)
                    FeedStatus.CACHED -> Triple(if (isId) "CACHE" else "CACHED", p.accentOchre, p.accentOchreBg)
                    FeedStatus.LOADING -> Triple(if (isId) "SINKRON" else "SYNCING", p.accentWorld, p.worldBg)
                    FeedStatus.ERROR -> Triple("OFFLINE", p.mastheadRed, p.mastheadRedBg)
                    FeedStatus.IDLE -> Triple(if (isId) "SIAP" else "ON DEMAND", p.inkMuted, p.paperElevated)
                }
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 6.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            id.provider,
                            style = MaterialTheme.typography.titleSmall,
                            color = p.inkPrimary,
                            modifier = Modifier.weight(1f)
                        )
                        Spacer(Modifier.width(8.dp))
                        EditorialStamp(text = label, accentColor = color, backgroundColor = bg)
                    }
                    Text("${id.license} · ${id.baseUrl}", style = MaterialTheme.typography.labelSmall, color = p.inkMuted)
                    state.lastUpdatedMillis?.let { ts ->
                        Text(
                            (if (isId) "Terakhir diperbarui: " else "Last synced: ") + sdf.format(Date(ts)),
                            style = MaterialTheme.typography.labelSmall,
                            color = p.inkSecondary
                        )
                    }
                    state.message?.let { err ->
                        Text(err, style = MaterialTheme.typography.labelSmall, color = p.mastheadRed)
                    }
                    Row(
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .clickable { runCatching { uriHandler.openUri(id.baseUrl) } },
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            if (isId) "Lihat dokumentasi" else "View documentation",
                            style = MaterialTheme.typography.labelMedium,
                            color = p.mastheadRed
                        )
                        Icon(
                            Icons.AutoMirrored.Outlined.OpenInNew,
                            contentDescription = "Open endpoint",
                            tint = p.mastheadRed,
                            modifier = Modifier.size(13.dp)
                        )
                    }
                }
                if (idx != sheetWireSources.lastIndex) {
                    HairlineDivider()
                }
            }

            Spacer(Modifier.height(4.dp))
            Button(
                onClick = onRefreshAll,
                enabled = !isRefreshing,
                shape = RoundedCornerShape(2.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = p.mastheadRed,
                    contentColor = p.onAccent
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(46.dp)
                    .testTag("sources_sheet_refresh_all")
            ) {
                Text(
                    when {
                        isRefreshing && isId -> "MEMUAT ULANG…"
                        isRefreshing -> "REFRESHING WIRES…"
                        isId -> "MUAT ULANG SEMUA SUMBER"
                        else -> "REFRESH ALL WIRES"
                    },
                    style = MaterialTheme.typography.labelLarge
                )
            }
        }
    }
}
