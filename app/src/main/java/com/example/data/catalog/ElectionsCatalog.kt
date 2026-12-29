package com.example.data.catalog

import com.example.domain.ElectionBarItem
import com.example.domain.ElectionCalendarItem
import com.example.domain.ElectionRegion
import com.example.domain.ElectionResultStatus

data class UsSwingStateMargin(
    val code: String,
    val state: String,
    val marginPoints: Double,
    val winnerLabel: String
)

data class IndonesiaProvinceTile(
    val code: String,
    val name: String,
    val islandGroup: String,
    val gridRow: Int,
    val gridCol: Int
)

object ElectionsCatalog {

    val us2024SwingStates: List<UsSwingStateMargin> = listOf(
        UsSwingStateMargin("WI", "Wisconsin", 0.9, "Trump +0.9 pts"),
        UsSwingStateMargin("MI", "Michigan", 1.4, "Trump +1.4 pts"),
        UsSwingStateMargin("PA", "Pennsylvania", 1.7, "Trump +1.7 pts"),
        UsSwingStateMargin("GA", "Georgia", 2.2, "Trump +2.2 pts"),
        UsSwingStateMargin("NV", "Nevada", 3.1, "Trump +3.1 pts"),
        UsSwingStateMargin("NC", "North Carolina", 3.2, "Trump +3.2 pts"),
        UsSwingStateMargin("AZ", "Arizona", 5.5, "Trump +5.5 pts")
    )

    val usHouse2026Seats: List<ElectionBarItem> = listOf(
        ElectionBarItem("Democrats", 260.0, "260", "intl"),
        ElectionBarItem("Republicans", 175.0, "175", "idn")
    )

    val usSenate2026Seats: List<ElectionBarItem> = listOf(
        ElectionBarItem("Democrats (incl. 2 caucusing)", 56.0, "56", "intl"),
        ElectionBarItem("Republicans", 44.0, "44", "idn")
    )

    val indonesia2024Presidential: List<ElectionBarItem> = listOf(
        ElectionBarItem("Prabowo Subianto", 58.6, "58.6%", "idn"),
        ElectionBarItem("Anies Baswedan", 24.9, "24.9%", "intl"),
        ElectionBarItem("Ganjar Pranowo", 16.5, "16.5%", "neutral")
    )

    val europeCalendar2027: List<ElectionCalendarItem> = listOf(
        ElectionCalendarItem(
            country = "France",
            electionType = "Presidential Election",
            dateLabel = "11 & 25 April 2027",
            systemNote = "Two-round majority runoff system. Top two advance to round two.",
            chartNote = "Regional map + two-candidate runoff bar chart once finalists confirmed.",
            status = ElectionResultStatus.UPCOMING
        ),
        ElectionCalendarItem(
            country = "Italy",
            electionType = "General Parliamentary Election",
            dateLabel = "Due in 2027 (date TBA)",
            systemNote = "Mixed proportional / single-member system (Rosatellum).",
            chartNote = "Coalition seat hemicycle + Senate/Chamber majority bar.",
            status = ElectionResultStatus.UPCOMING
        ),
        ElectionCalendarItem(
            country = "Poland",
            electionType = "Parliamentary Election (Sejm & Senate)",
            dateLabel = "By 11 November 2027",
            systemNote = "Proportional representation (D'Hondt) with 5% party threshold.",
            chartNote = "Party seat distribution + coalition threshold indicator.",
            status = ElectionResultStatus.UPCOMING
        )
    )

    val globalCalendar: List<ElectionCalendarItem> = listOf(
        ElectionCalendarItem(
            country = "United States",
            electionType = "Presidential & Congressional Cycle",
            dateLabel = "2026 Midterms (checked) · Next: Nov 2028",
            systemNote = "Electoral College (538 EV, 270 to win); House 435, Senate 100.",
            chartNote = "State cartogram + electoral vote balance bar.",
            status = ElectionResultStatus.PARTIAL
        ),
        ElectionCalendarItem(
            country = "Indonesia",
            electionType = "National Presidential & Legislative (Pemilu)",
            dateLabel = "2024 Official · Next national cycle: 2029",
            systemNote = "Direct presidential two-round (>50% + provincial spread rule); DPR 580 seats.",
            chartNote = "38-province equal-tile cartogram + national vote share bar.",
            status = ElectionResultStatus.OFFICIAL
        ),
        ElectionCalendarItem(
            country = "European Union",
            electionType = "European Parliament",
            dateLabel = "Next cycle: 2029 (national votes throughout 2027)",
            systemNote = "Proportional representation allocated across 27 member states.",
            chartNote = "Political group seat distribution & coalition arithmetic.",
            status = ElectionResultStatus.UPCOMING
        )
    )

    /**
     * Compact 38-province equal-tile schematic layout for Indonesia.
     * Demonstrates equal visual weight across provinces rather than land-area distortion.
     */
    val indonesia38Tiles: List<IndonesiaProvinceTile> = listOf(
        // Sumatra (10)
        IndonesiaProvinceTile("AC", "Aceh", "Sumatra", 0, 0),
        IndonesiaProvinceTile("SU", "North Sumatra", "Sumatra", 0, 1),
        IndonesiaProvinceTile("SB", "West Sumatra", "Sumatra", 1, 0),
        IndonesiaProvinceTile("RI", "Riau", "Sumatra", 1, 1),
        IndonesiaProvinceTile("KR", "Riau Islands", "Sumatra", 1, 2),
        IndonesiaProvinceTile("JA", "Jambi", "Sumatra", 2, 1),
        IndonesiaProvinceTile("BE", "Bengkulu", "Sumatra", 2, 0),
        IndonesiaProvinceTile("SS", "South Sumatra", "Sumatra", 3, 1),
        IndonesiaProvinceTile("BB", "Bangka Belitung", "Sumatra", 3, 2),
        IndonesiaProvinceTile("LA", "Lampung", "Sumatra", 4, 1),
        // Java (6)
        IndonesiaProvinceTile("BT", "Banten", "Java", 5, 1),
        IndonesiaProvinceTile("JK", "DKI Jakarta", "Java", 5, 2),
        IndonesiaProvinceTile("JB", "West Java", "Java", 5, 3),
        IndonesiaProvinceTile("JT", "Central Java", "Java", 5, 4),
        IndonesiaProvinceTile("YO", "DI Yogyakarta", "Java", 6, 4),
        IndonesiaProvinceTile("JI", "East Java", "Java", 5, 5),
        // Kalimantan (5)
        IndonesiaProvinceTile("KB", "West Kalimantan", "Kalimantan", 2, 3),
        IndonesiaProvinceTile("KT", "Central Kalimantan", "Kalimantan", 3, 3),
        IndonesiaProvinceTile("KS", "South Kalimantan", "Kalimantan", 3, 4),
        IndonesiaProvinceTile("KI", "East Kalimantan", "Kalimantan", 2, 4),
        IndonesiaProvinceTile("KU", "North Kalimantan", "Kalimantan", 1, 4),
        // Bali & Nusa Tenggara (3)
        IndonesiaProvinceTile("BA", "Bali", "Nusa Tenggara", 5, 6),
        IndonesiaProvinceTile("NB", "West Nusa Tenggara", "Nusa Tenggara", 5, 7),
        IndonesiaProvinceTile("NT", "East Nusa Tenggara", "Nusa Tenggara", 6, 7),
        // Sulawesi (6)
        IndonesiaProvinceTile("SR", "West Sulawesi", "Sulawesi", 2, 5),
        IndonesiaProvinceTile("SN", "South Sulawesi", "Sulawesi", 3, 5),
        IndonesiaProvinceTile("ST", "Central Sulawesi", "Sulawesi", 2, 6),
        IndonesiaProvinceTile("SG", "SE Sulawesi", "Sulawesi", 3, 6),
        IndonesiaProvinceTile("GO", "Gorontalo", "Sulawesi", 1, 6),
        IndonesiaProvinceTile("SA", "North Sulawesi", "Sulawesi", 1, 7),
        // Maluku & Papua (8)
        IndonesiaProvinceTile("MU", "North Maluku", "Maluku", 1, 8),
        IndonesiaProvinceTile("MA", "Maluku", "Maluku", 3, 8),
        IndonesiaProvinceTile("PD", "SW Papua", "Papua", 2, 8),
        IndonesiaProvinceTile("PB", "West Papua", "Papua", 2, 9),
        IndonesiaProvinceTile("PT", "Central Papua", "Papua", 3, 9),
        IndonesiaProvinceTile("PA", "Papua", "Papua", 2, 10),
        IndonesiaProvinceTile("PP", "Highland Papua", "Papua", 3, 10),
        IndonesiaProvinceTile("PS", "South Papua", "Papua", 4, 10)
    )

    fun regionMatches(regionFilter: ElectionRegion, sectionRegion: ElectionRegion): Boolean {
        return regionFilter == ElectionRegion.ALL || regionFilter == sectionRegion
    }
}
