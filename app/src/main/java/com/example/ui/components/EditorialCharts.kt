package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.catalog.IndonesiaProvinceTile
import com.example.data.catalog.UsSwingStateMargin
import com.example.domain.ElectionBarItem
import com.example.domain.ObservationSeries
import com.example.domain.VizType
import com.example.ui.theme.LocalRailyPaper
import com.patrykandpatrick.vico.compose.cartesian.CartesianChartHost
import com.patrykandpatrick.vico.compose.cartesian.axis.rememberBottom
import com.patrykandpatrick.vico.compose.cartesian.axis.rememberStart
import com.patrykandpatrick.vico.compose.cartesian.layer.rememberColumnCartesianLayer
import com.patrykandpatrick.vico.compose.cartesian.layer.rememberLine
import com.patrykandpatrick.vico.compose.cartesian.layer.rememberLineCartesianLayer
import com.patrykandpatrick.vico.compose.cartesian.rememberCartesianChart
import com.patrykandpatrick.vico.compose.common.component.rememberLineComponent
import com.patrykandpatrick.vico.compose.common.fill
import com.patrykandpatrick.vico.core.cartesian.axis.HorizontalAxis
import com.patrykandpatrick.vico.core.cartesian.axis.VerticalAxis
import com.patrykandpatrick.vico.core.cartesian.data.CartesianChartModelProducer
import com.patrykandpatrick.vico.core.cartesian.data.CartesianValueFormatter
import com.patrykandpatrick.vico.core.cartesian.data.columnSeries
import com.patrykandpatrick.vico.core.cartesian.data.lineSeries
import com.patrykandpatrick.vico.core.cartesian.layer.ColumnCartesianLayer
import com.patrykandpatrick.vico.core.cartesian.layer.LineCartesianLayer
import java.util.Locale

/**
 * Data-journalism Cartesian chart card powered by patrykandpatrick/vico (v2.1.3).
 * Renders crisp editorial Column or Line charts in the broadsheet newsprint palette,
 * paired with an interactive period strip for inspecting exact tabular readings.
 */
@Composable
fun VerifiedSeriesChartCard(
    series: ObservationSeries,
    accent: Color,
    isBarChart: Boolean,
    capValue: Double? = null,
    capLabel: String? = null,
    modifier: Modifier = Modifier
) {
    val p = LocalRailyPaper.current
    var selectedIdx by remember(series.title) { mutableIntStateOf(series.points.lastIndex.coerceAtLeast(0)) }
    val selected = series.points.getOrNull(selectedIdx)
    val modelProducer = remember(series.title) { CartesianChartModelProducer() }

    LaunchedEffect(series.points, isBarChart) {
        if (series.points.isNotEmpty()) {
            val values = series.points.map { it.value }
            modelProducer.runTransaction {
                if (isBarChart) {
                    columnSeries { series(values) }
                } else {
                    lineSeries { series(values) }
                }
            }
        }
    }

    val xAxisFormatter = remember(series.points) {
        CartesianValueFormatter { _, x, _ ->
            series.points.getOrNull(x.toInt())?.label ?: ""
        }
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(1.5.dp)
                .background(p.ruleStrong.copy(alpha = 0.6f))
        )
        Spacer(Modifier.height(10.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = series.title.uppercase(),
                style = MaterialTheme.typography.labelMedium,
                color = p.inkSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            Spacer(Modifier.width(8.dp))
            StatusStamp(status = series.status)
        }

        Spacer(Modifier.height(8.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.Bottom
        ) {
            Column {
                Text(
                    text = if (selected != null) formatPointValue(selected.value, series.unit) else series.currentValueDisplay,
                    style = MaterialTheme.typography.displayMedium.copy(
                        fontFeatureSettings = "tnum",
                        fontSize = 30.sp,
                        lineHeight = 34.sp
                    ),
                    color = p.inkPrimary
                )
                Text(
                    text = selected?.let { "${it.label} · ${it.note ?: series.unit}" } ?: series.unit,
                    style = MaterialTheme.typography.labelSmall,
                    color = accent
                )
            }
            Column(horizontalAlignment = Alignment.End) {
                Text("PREVIOUS", style = MaterialTheme.typography.labelSmall, color = p.inkMuted)
                Text(
                    text = series.previousValueDisplay,
                    style = MaterialTheme.typography.labelMedium.copy(fontFeatureSettings = "tnum"),
                    color = p.inkSecondary
                )
            }
        }

        Spacer(Modifier.height(12.dp))

        if (series.points.isNotEmpty()) {
            val gridLine = rememberLineComponent(fill = fill(p.rule), thickness = 0.75.dp)
            val axisLine = rememberLineComponent(fill = fill(p.ruleStrong), thickness = 1.dp)

            if (isBarChart) {
                CartesianChartHost(
                    chart = rememberCartesianChart(
                        rememberColumnCartesianLayer(
                            columnProvider = ColumnCartesianLayer.ColumnProvider.series(
                                rememberLineComponent(
                                    fill = fill(accent),
                                    thickness = 16.dp
                                )
                            )
                        ),
                        startAxis = VerticalAxis.rememberStart(
                            line = null,
                            guideline = gridLine
                        ),
                        bottomAxis = HorizontalAxis.rememberBottom(
                            line = axisLine,
                            guideline = null,
                            valueFormatter = xAxisFormatter
                        )
                    ),
                    modelProducer = modelProducer,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(165.dp)
                )
            } else {
                CartesianChartHost(
                    chart = rememberCartesianChart(
                        rememberLineCartesianLayer(
                            lineProvider = LineCartesianLayer.LineProvider.series(
                                LineCartesianLayer.rememberLine(
                                    fill = LineCartesianLayer.LineFill.single(fill(accent))
                                )
                            )
                        ),
                        startAxis = VerticalAxis.rememberStart(
                            line = null,
                            guideline = gridLine
                        ),
                        bottomAxis = HorizontalAxis.rememberBottom(
                            line = axisLine,
                            guideline = null,
                            valueFormatter = xAxisFormatter
                        )
                    ),
                    modelProducer = modelProducer,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(165.dp)
                )
            }

            Spacer(Modifier.height(10.dp))

            // Interactive tabular period selector strip
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                series.points.forEachIndexed { idx, pt ->
                    val isSel = idx == selectedIdx
                    Column(
                        modifier = Modifier
                            .clip(RoundedCornerShape(2.dp))
                            .background(if (isSel) accent.copy(alpha = 0.12f) else p.paper)
                            .border(
                                width = 0.75.dp,
                                color = if (isSel) accent else p.rule,
                                shape = RoundedCornerShape(2.dp)
                            )
                            .clickable { selectedIdx = idx }
                            .padding(horizontal = 8.dp, vertical = 5.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = formatPointValue(pt.value, series.unit),
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontWeight = if (isSel) FontWeight.Bold else FontWeight.Normal,
                                fontFeatureSettings = "tnum"
                            ),
                            color = if (isSel) p.inkPrimary else p.inkSecondary,
                            maxLines = 1
                        )
                        Text(
                            text = pt.label,
                            style = MaterialTheme.typography.labelSmall,
                            color = if (isSel) accent else p.inkMuted,
                            maxLines = 1
                        )
                    }
                }
            }

            if (capLabel != null || capValue != null) {
                Spacer(Modifier.height(6.dp))
                Text(
                    text = "Reference ceiling: ${capLabel ?: capValue}",
                    style = MaterialTheme.typography.labelSmall,
                    color = p.mastheadRed
                )
            }
        }

        Spacer(Modifier.height(10.dp))
        HairlineDivider()
        Spacer(Modifier.height(8.dp))
        Text(
            text = series.interpretation,
            style = MaterialTheme.typography.bodySmall,
            color = p.inkSecondary
        )
        Spacer(Modifier.height(4.dp))
        Text(
            text = "Source: ${series.source} · ${series.publicationDate}",
            style = MaterialTheme.typography.labelSmall,
            color = p.inkMuted
        )
    }
}

private fun formatPointValue(value: Double, unit: String): String {
    return when {
        unit.equals("IDR", ignoreCase = true) -> String.format(Locale.US, "%,.0f", value)
        unit.contains("USD bn") -> String.format(Locale.US, "$%.1fB", value)
        unit.contains("USD") -> String.format(Locale.US, "$%.2f", value)
        unit.equals("index", ignoreCase = true) -> String.format(Locale.US, "%.1f", value)
        unit.contains("%") -> String.format(Locale.US, "%.2f%%", value)
        else -> String.format(Locale.US, "%.2f %s", value, unit)
    }
}

@Composable
fun SeatBalanceBar(
    chamberTitle: String,
    totalSeats: Int,
    majorityMark: Int,
    items: List<ElectionBarItem>,
    modifier: Modifier = Modifier
) {
    val p = LocalRailyPaper.current
    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(chamberTitle, style = MaterialTheme.typography.titleSmall, color = p.inkPrimary)
            Text(
                text = "Majority $majorityMark / $totalSeats",
                style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                color = p.inkMuted
            )
        }
        Spacer(Modifier.height(6.dp))
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(20.dp)
                .clip(RoundedCornerShape(1.dp))
                .background(p.paperElevated)
        ) {
            Row(modifier = Modifier.fillMaxWidth().fillMaxHeight()) {
                items.forEach { item ->
                    val weight = (item.value / totalSeats).toFloat().coerceAtLeast(0.01f)
                    val color = when (item.axisColorTag) {
                        "idn" -> p.mastheadRed
                        "intl" -> p.accentNavy
                        else -> p.inkMuted
                    }
                    Box(modifier = Modifier.weight(weight).fillMaxHeight().background(color))
                }
            }
            val markFrac = majorityMark.toFloat() / totalSeats.toFloat()
            Canvas(modifier = Modifier.fillMaxWidth().fillMaxHeight()) {
                val mx = size.width * markFrac
                drawLine(color = p.paper, start = Offset(mx, 0f), end = Offset(mx, size.height), strokeWidth = 2.5.dp.toPx())
            }
        }
        Spacer(Modifier.height(6.dp))
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            items.forEach { item ->
                val color = when (item.axisColorTag) {
                    "idn" -> p.mastheadRed
                    "intl" -> p.accentNavy
                    else -> p.inkMuted
                }
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                    Box(modifier = Modifier.size(6.dp).clip(RoundedCornerShape(1.dp)).background(color))
                    Text(
                        text = "${item.label} ${item.valueDisplay}",
                        style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                        color = p.inkSecondary
                    )
                }
            }
        }
    }
}

@Composable
fun ElectionHorizontalBars(
    items: List<ElectionBarItem>,
    maxValue: Double,
    modifier: Modifier = Modifier
) {
    val p = LocalRailyPaper.current
    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        items.forEach { item ->
            val color = when (item.axisColorTag) {
                "idn" -> p.mastheadRed
                "intl" -> p.accentWorld
                else -> p.inkMuted
            }
            val frac = (item.value / maxValue).toFloat().coerceIn(0.03f, 1f)
            Column(modifier = Modifier.fillMaxWidth()) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text(
                        text = item.label,
                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                        color = p.inkPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = item.valueDisplay,
                        style = MaterialTheme.typography.labelMedium.copy(fontFeatureSettings = "tnum"),
                        color = color
                    )
                }
                Spacer(Modifier.height(4.dp))
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(8.dp)
                        .background(p.paperElevated)
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(frac)
                            .fillMaxHeight()
                            .background(color)
                    )
                }
            }
        }
    }
}

@Composable
fun UsSwingTileStrip(
    states: List<UsSwingStateMargin>,
    modifier: Modifier = Modifier
) {
    val p = LocalRailyPaper.current
    var selected by remember { mutableStateOf(states.first()) }
    Column(modifier = modifier.fillMaxWidth()) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(3.dp)) {
            states.forEach { st ->
                val intensity = (0.52f + (st.marginPoints / 6.0).toFloat() * 0.48f).coerceIn(0.52f, 1f)
                val isSel = st.code == selected.code
                val tileShape = RoundedCornerShape(1.dp)
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .aspectRatio(1f)
                        .clip(tileShape)
                        .background(p.mastheadRed.copy(alpha = intensity))
                        .border(if (isSel) 2.dp else 0.dp, if (isSel) p.inkPrimary else Color.Transparent, tileShape)
                        .clickable { selected = st },
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(st.code, style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = Color.White)
                        Text("+${st.marginPoints}", style = MaterialTheme.typography.labelSmall.copy(fontSize = 8.5.sp, fontFeatureSettings = "tnum"), color = Color.White)
                    }
                }
            }
        }
        Spacer(Modifier.height(6.dp))
        Text("${selected.state}: ${selected.winnerLabel}", style = MaterialTheme.typography.bodySmall, color = p.inkSecondary)
    }
}

@Composable
fun IndonesiaProvinceTileMap(
    tiles: List<IndonesiaProvinceTile>,
    modifier: Modifier = Modifier
) {
    val p = LocalRailyPaper.current
    var selectedTile by remember { mutableStateOf(tiles.first { it.code == "JK" }) }
    val rows = (tiles.maxOfOrNull { it.gridRow } ?: 0) + 1
    val cols = (tiles.maxOfOrNull { it.gridCol } ?: 0) + 1
    val tileLookup = remember(tiles) { tiles.associateBy { it.gridRow to it.gridCol } }

    Column(modifier = modifier.fillMaxWidth()) {
        Column(modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp), verticalArrangement = Arrangement.spacedBy(2.5.dp)) {
            for (r in 0 until rows) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(2.5.dp)) {
                    for (c in 0 until cols) {
                        val tile = tileLookup[r to c]
                        if (tile != null) {
                            val isSel = tile.code == selectedTile.code
                            val groupColor = when (tile.islandGroup) {
                                "Java" -> p.mastheadRed
                                "Sumatra" -> p.accentOchre
                                "Kalimantan" -> p.accentWorld
                                "Sulawesi" -> p.accentLive
                                "Nusa Tenggara" -> p.accentNavy
                                else -> p.inkMuted
                            }
                            val tileShape = RoundedCornerShape(1.dp)
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .aspectRatio(1.05f)
                                    .clip(tileShape)
                                    .background(groupColor.copy(alpha = if (isSel) 1f else 0.78f))
                                    .border(if (isSel) 1.8.dp else 0.dp, if (isSel) p.inkPrimary else Color.Transparent, tileShape)
                                    .clickable { selectedTile = tile },
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = tile.code,
                                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 7.5.sp, fontWeight = FontWeight.Bold),
                                    color = Color.White,
                                    maxLines = 1,
                                    textAlign = TextAlign.Center
                                )
                            }
                        } else {
                            Spacer(modifier = Modifier.weight(1f).aspectRatio(1.05f))
                        }
                    }
                }
            }
        }
        Spacer(Modifier.height(6.dp))
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Text("${selectedTile.name} · ${selectedTile.islandGroup}", style = MaterialTheme.typography.labelMedium, color = p.inkPrimary)
            Text("38-province schematic", style = MaterialTheme.typography.labelSmall, color = p.inkMuted)
        }
    }
}

@Composable
fun IllustrativeFormDiagram(
    vizType: VizType,
    accent: Color? = null,
    modifier: Modifier = Modifier
) {
    val p = LocalRailyPaper.current
    val resolved = accent ?: p.mastheadRed
    EditorialPaperBox(
        modifier = modifier.fillMaxWidth(),
        elevated = true,
        contentPadding = 12.dp
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(vizType.label.uppercase(), style = MaterialTheme.typography.labelMedium, color = p.inkSecondary)
            EditorialStamp(text = "FORMAT GUIDE", accentColor = p.inkMuted, backgroundColor = p.paper)
        }
        Spacer(Modifier.height(8.dp))
        Canvas(modifier = Modifier.fillMaxWidth().height(38.dp)) {
            val w = size.width
            val h = size.height
            drawLine(p.ruleStrong, Offset(0f, h - 1f), Offset(w, h - 1f), 1.dp.toPx())
            when (vizType) {
                VizType.RANKED_BARS, VizType.COMPARE_BARS, VizType.BARS_BY_GROUP -> {
                    val widths = listOf(0.86f, 0.62f, 0.42f, 0.26f)
                    val bh = (h - 12.dp.toPx()) / widths.size
                    widths.forEachIndexed { i, f ->
                        drawRect(color = if (i == 0) resolved else p.inkMuted.copy(alpha = 0.28f), topLeft = Offset(0f, i * (bh + 3.dp.toPx())), size = Size(w * f, bh))
                    }
                }
                VizType.PLUS_MINUS_BARS -> {
                    val midY = h / 2f
                    val vals = listOf(0.6f, -0.4f, 0.8f, 0.3f, -0.7f, 0.45f, -0.25f)
                    val slot = w / vals.size
                    vals.forEachIndexed { i, v ->
                        val bh = kotlin.math.abs(v) * (midY - 2.dp.toPx())
                        val top = if (v >= 0) midY - bh else midY
                        drawRect(color = if (v >= 0) p.accentLive else p.mastheadRed, topLeft = Offset(i * slot + slot * 0.2f, top), size = Size(slot * 0.6f, bh))
                    }
                }
                VizType.COLUMNS, VizType.STACKED_BARS -> {
                    val heights = listOf(0.45f, 0.62f, 0.52f, 0.84f, 0.68f, 0.75f)
                    val slot = w / heights.size
                    heights.forEachIndexed { i, f ->
                        val bh = f * (h - 4.dp.toPx())
                        drawRect(color = if (i == heights.lastIndex) resolved else p.inkMuted.copy(alpha = 0.28f), topLeft = Offset(i * slot + slot * 0.16f, h - bh), size = Size(slot * 0.68f, bh))
                    }
                }
                else -> {
                    val pts = listOf(0.72f, 0.58f, 0.64f, 0.42f, 0.48f, 0.22f)
                    val path = Path().apply {
                        pts.forEachIndexed { idx, py ->
                            val x = w * idx / pts.lastIndex
                            val y = h * py
                            if (idx == 0) moveTo(x, y) else lineTo(x, y)
                        }
                    }
                    drawPath(path, color = resolved, style = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round))
                }
            }
        }
    }
}
