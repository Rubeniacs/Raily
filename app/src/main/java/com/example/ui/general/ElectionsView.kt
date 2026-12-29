package com.example.ui.general

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.catalog.ElectionsCatalog
import com.example.domain.AppLanguage
import com.example.domain.ElectionRegion
import com.example.ui.components.BroadsheetNavTab
import com.example.ui.components.BroadsheetSectionHeader
import com.example.ui.components.CategoryKicker
import com.example.ui.components.DataOriginInline
import com.example.ui.components.ElectionHorizontalBars
import com.example.ui.components.HairlineDivider
import com.example.ui.components.IndonesiaProvinceTileMap
import com.example.ui.components.SeatBalanceBar
import com.example.ui.components.UsSwingTileStrip
import com.example.ui.theme.LocalRailyPaper

@Composable
fun ElectionsView(
    language: AppLanguage,
    selectedRegion: ElectionRegion,
    onSelectRegion: (ElectionRegion) -> Unit,
    modifier: Modifier = Modifier
) {
    val p = LocalRailyPaper.current
    val isId = language == AppLanguage.ID

    Column(
        modifier = modifier
            .fillMaxWidth()
            .testTag("elections_view"),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        BroadsheetSectionHeader(
            kicker = if (isId) "Siklus Politik & Kekuasaan" else "Political Cycles & Power",
            title = if (isId) "Pemilu & Representasi" else "Elections & Cycles",
            kickerColor = p.mastheadRed,
            showTopRule = false,
            trailing = {
                DataOriginInline(isLive = false, sourceLabel = if (isId) "ARSIP RESMI" else "OFFICIAL ARCHIVE")
            }
        )

        Column(modifier = Modifier.fillMaxWidth()) {
            HairlineDivider()
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                ElectionRegion.entries.forEach { region ->
                    val label = when (region) {
                        ElectionRegion.ALL -> if (isId) "Semua" else "All"
                        ElectionRegion.USA -> if (isId) "AS" else "USA"
                        ElectionRegion.EUROPE -> if (isId) "Eropa" else "Europe"
                        ElectionRegion.INDONESIA -> "Indonesia"
                        ElectionRegion.GLOBAL -> "Global"
                    }
                    BroadsheetNavTab(
                        label = label,
                        selected = region == selectedRegion,
                        accentColor = if (region == ElectionRegion.INDONESIA) p.mastheadRed else p.accentNavy,
                        onClick = { onSelectRegion(region) },
                        modifier = Modifier.testTag("election_region_${region.name.lowercase()}")
                    )
                }
            }
            HairlineDivider()
        }

        if (selectedRegion == ElectionRegion.ALL || selectedRegion == ElectionRegion.INDONESIA) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 4.dp)
            ) {
                CategoryKicker(label = if (isId) "Indonesia · Sertifikasi KPU" else "Indonesia · KPU Certified", squareColor = p.mastheadRed)
                Spacer(Modifier.height(4.dp))
                Text(
                    if (isId) "Hasil Pilpres 2024" else "2024 Presidential Results",
                    style = MaterialTheme.typography.headlineMedium,
                    color = p.inkPrimary
                )
                Text(
                    if (isId) "Perolehan suara nasional resmi KPU Indonesia. Pemilu nasional berikutnya: 2029."
                    else "Official national vote shares certified by KPU Indonesia. Next national vote: 2029.",
                    style = MaterialTheme.typography.bodySmall,
                    color = p.inkSecondary
                )
                Spacer(Modifier.height(12.dp))
                ElectionHorizontalBars(items = ElectionsCatalog.indonesia2024Presidential, maxValue = 100.0)
                Spacer(Modifier.height(14.dp))
                HairlineDivider()
                Spacer(Modifier.height(12.dp))
                Text(
                    if (isId) "Skematik 38 Provinsi Indonesia" else "38-Province Regional Schematic",
                    style = MaterialTheme.typography.titleSmall,
                    color = p.inkPrimary
                )
                Spacer(Modifier.height(6.dp))
                IndonesiaProvinceTileMap(tiles = ElectionsCatalog.indonesia38Tiles)
            }
            HairlineDivider(color = p.ruleStrong.copy(alpha = 0.35f))
        }

        if (selectedRegion == ElectionRegion.ALL || selectedRegion == ElectionRegion.USA) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 4.dp)
            ) {
                CategoryKicker(label = if (isId) "Amerika Serikat · Kongres" else "United States · Congress", squareColor = p.accentNavy)
                Spacer(Modifier.height(4.dp))
                Text(
                    if (isId) "Komposisi Kongres & Swing States" else "Congress Balance & Margins",
                    style = MaterialTheme.typography.headlineMedium,
                    color = p.inkPrimary
                )
                Text(
                    if (isId) "Komposisi kursi Kongres AS (2026) dan selisih suara 7 negara bagian kunci 2024."
                    else "AP checked seat balance (2026) and 2024 swing-state margins.",
                    style = MaterialTheme.typography.bodySmall,
                    color = p.inkSecondary
                )
                Spacer(Modifier.height(12.dp))
                SeatBalanceBar(
                    chamberTitle = if (isId) "DPR AS (House)" else "House of Representatives",
                    totalSeats = 435,
                    majorityMark = 218,
                    items = ElectionsCatalog.usHouse2026Seats
                )
                Spacer(Modifier.height(14.dp))
                SeatBalanceBar(
                    chamberTitle = if (isId) "Senat AS (Senate)" else "U.S. Senate",
                    totalSeats = 100,
                    majorityMark = 51,
                    items = ElectionsCatalog.usSenate2026Seats
                )
                Spacer(Modifier.height(14.dp))
                HairlineDivider()
                Spacer(Modifier.height(12.dp))
                Text(
                    if (isId) "Selisih Suara Swing-State 2024" else "2024 Swing-State Margins",
                    style = MaterialTheme.typography.titleSmall,
                    color = p.inkPrimary
                )
                Spacer(Modifier.height(6.dp))
                UsSwingTileStrip(states = ElectionsCatalog.us2024SwingStates)
            }
            HairlineDivider(color = p.ruleStrong.copy(alpha = 0.35f))
        }

        if (selectedRegion == ElectionRegion.ALL || selectedRegion == ElectionRegion.EUROPE) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 4.dp)
            ) {
                CategoryKicker(label = if (isId) "Eropa · Kalender 2027" else "Europe · 2027 Calendar", squareColor = p.accentWorld)
                Spacer(Modifier.height(4.dp))
                Text(
                    if (isId) "Jadwal Pemilu Eropa 2027" else "2027 Election Schedule",
                    style = MaterialTheme.typography.headlineMedium,
                    color = p.inkPrimary
                )
                Spacer(Modifier.height(10.dp))
                ElectionsCatalog.europeCalendar2027.forEachIndexed { idx, ev ->
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 7.dp),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Text("${ev.country} · ${ev.electionType}", style = MaterialTheme.typography.titleSmall, color = p.inkPrimary)
                        Text(ev.systemNote, style = MaterialTheme.typography.bodySmall, color = p.inkSecondary)
                        Text("${ev.dateLabel} · ${ev.status.label.uppercase()}", style = MaterialTheme.typography.labelSmall, color = p.inkMuted)
                    }
                    if (idx != ElectionsCatalog.europeCalendar2027.lastIndex) HairlineDivider()
                }
            }
            HairlineDivider(color = p.ruleStrong.copy(alpha = 0.35f))
        }

        if (selectedRegion == ElectionRegion.GLOBAL) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 4.dp)
            ) {
                CategoryKicker(label = if (isId) "Global · Siklus Pemilu" else "Global · Cycles", squareColor = p.accentOchre)
                Spacer(Modifier.height(4.dp))
                Text(
                    if (isId) "Kalender Pemilu Dunia" else "Global Election Cycles",
                    style = MaterialTheme.typography.headlineMedium,
                    color = p.inkPrimary
                )
                Spacer(Modifier.height(10.dp))
                ElectionsCatalog.globalCalendar.forEachIndexed { idx, ev ->
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 7.dp),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Text("${ev.country} · ${ev.electionType}", style = MaterialTheme.typography.titleSmall, color = p.inkPrimary)
                        Text(ev.systemNote, style = MaterialTheme.typography.bodySmall, color = p.inkSecondary)
                        Text("${ev.dateLabel} · ${ev.status.label.uppercase()}", style = MaterialTheme.typography.labelSmall, color = p.inkMuted)
                    }
                    if (idx != ElectionsCatalog.globalCalendar.lastIndex) HairlineDivider()
                }
            }
        }
    }
}
