package com.example.domain

enum class AppLanguage(val code: String, val label: String) {
    ID("ID", "Bahasa Indonesia"),
    EN("EN", "English")
}

enum class PrimaryTab(val label: String) {
    GENERAL("GENERAL"),
    PERSONAL("PERSONAL")
}

enum class Horizon(val label: String, val shortLabel: String) {
    DAILY("Daily", "D"),
    WEEKLY("Weekly", "W"),
    MONTHLY("Monthly", "M"),
    QUARTERLY("Quarterly", "Q"),
    YEARLY("Yearly", "Y"),
    ELECTIONS("Elections", "E")
}

enum class InfoForm(val label: String) {
    INFO_ONLY("Information only"),
    CHART_PLUS_INFO("Chart + information"),
    MAP_PLUS_INFO("Map + information"),
    TIMELINE_PLUS_INFO("Timeline + information"),
    TABLE_PLUS_INFO("Table + information")
}

enum class VizType(val label: String) {
    NEWS_CARDS("News cards"),
    LINE("Line chart"),
    LINE_PLUS_NEWS("Line + news"),
    PRICE_TILES("Price tiles + sparklines"),
    PLUS_MINUS_BARS("+/- bars"),
    HEATMAP("Heatmap"),
    RANKED_BARS("Ranked bars"),
    MAP_PLUS_NEWS("Map + news"),
    ALERT_MAP("Alert map"),
    SCORECARD("Scorecard"),
    MAP("Map"),
    SUMMARY_CARDS("Summary cards"),
    TIMELINE("Timeline"),
    TABLE_PLUS_MAP("Table + map"),
    CALENDAR("Calendar"),
    LINE_PLUS_STACKED_BARS("Line + stacked bars"),
    STEP_LINE("Step line"),
    PROGRESS_BARS("Progress bars"),
    LINE_50_MARK("Line (50 mark)"),
    SMALL_MULTIPLES("Small multiples"),
    TWO_LINES("Two lines"),
    LINE_PLUS_RANGE("Line + range"),
    COLUMNS("Column chart"),
    STACKED_BARS("Stacked bars"),
    LINE_PLUS_CAP("Line + cap"),
    STACKED_AREA("Stacked area"),
    BARS_BY_GROUP("Bars by group"),
    COMPARE_BARS("Compare bars"),
    BULLET_CHART("Bullet chart")
}

enum class ObservationStatus(val label: String) {
    OFFICIAL("Official"),
    PRELIMINARY("Preliminary"),
    REVISED("Revised"),
    ESTIMATE("Estimate"),
    NOWCAST("Nowcast"),
    FORECAST("Forecast"),
    VERIFIED_SNAPSHOT("Checked snapshot"),
    AWAITING_FEED("Awaiting live feed")
}

data class DataPoint(
    val label: String,
    val value: Double,
    val note: String? = null
)

data class ObservationSeries(
    val title: String,
    val unit: String,
    val referencePeriod: String,
    val publicationDate: String,
    val source: String,
    val status: ObservationStatus,
    val currentValueDisplay: String,
    val previousValueDisplay: String,
    val baselineLabel: String,
    val interpretation: String,
    val methodology: String,
    val points: List<DataPoint>
)

data class MonitoringQuestion(
    val id: Int,
    val horizon: Horizon,
    val isPriority: Boolean,
    val infoForm: InfoForm,
    val vizType: VizType,
    val indonesiaQuestion: String,
    val internationalQuestion: String,
    val indonesiaSource: String,
    val internationalSource: String,
    val comparabilityNote: String,
    val methodologyNote: String,
    val updateCadence: String,
    val status: ObservationStatus = ObservationStatus.AWAITING_FEED,
    val verifiedSeries: ObservationSeries? = null,
    val sampleHeadlineIdn: String,
    val sampleHeadlineIntl: String
)

data class SnapshotMetric(
    val id: String,
    val title: String,
    val valueDisplay: String,
    val previousDisplay: String,
    val deltaLabel: String,
    val deltaPercent: Double,
    val referencePeriod: String,
    val source: String,
    val status: ObservationStatus,
    val isIndonesia: Boolean
)

enum class AlertDomain(val code: String, val title: String, val infoForm: InfoForm) {
    SAFETY("A", "SAFETY", InfoForm.MAP_PLUS_INFO),
    COST_OF_LIVING("B", "COST OF LIVING", InfoForm.CHART_PLUS_INFO),
    DECISIONS("C", "DECISIONS", InfoForm.INFO_ONLY),
    POWER("D", "POWER", InfoForm.TIMELINE_PLUS_INFO),
    SPILLOVER("E", "SPILLOVER", InfoForm.MAP_PLUS_INFO)
}

enum class AlertSeverity(val rank: Int, val label: String) {
    LOW(1, "Low"),
    MODERATE(2, "Moderate"),
    HIGH(3, "High"),
    CRITICAL(4, "Critical")
}

data class AlertRuleConfig(
    val domain: AlertDomain,
    val enabled: Boolean = true,
    val absoluteThresholdPct: Double,
    val historicalZScoreThreshold: Double,
    val minPersistenceDays: Int,
    val minSeverity: AlertSeverity,
    val includeIndonesia: Boolean = true,
    val includeInternational: Boolean = true,
    val minConfidencePct: Int
)

data class CandidateSignal(
    val id: String,
    val domain: AlertDomain,
    val isIndonesia: Boolean,
    val whatChanged: String,
    val magnitudeDisplay: String,
    val absoluteMovePct: Double,
    val zScore: Double,
    val persistenceDays: Int,
    val baseline: String,
    val occurredAt: String,
    val whyItMatters: String,
    val source: String,
    val confidencePct: Int,
    val severity: AlertSeverity,
    val isIllustrative: Boolean = false
)

data class DailyAlertEvaluation(
    val domain: AlertDomain,
    val indonesiaCheckQuestion: String,
    val internationalCheckQuestion: String,
    val triggeredSignals: List<CandidateSignal>,
    val isCalm: Boolean = triggeredSignals.isEmpty()
)

enum class ElectionRegion(val label: String) {
    ALL("All"),
    USA("USA"),
    EUROPE("Europe"),
    INDONESIA("Indonesia"),
    GLOBAL("Global")
}

enum class ElectionResultStatus(val label: String) {
    OFFICIAL("Official"),
    PROJECTED("Projected"),
    PARTIAL("Partial count"),
    POLLING("Polling estimate"),
    UPCOMING("Upcoming")
}

data class ElectionBarItem(
    val label: String,
    val value: Double,
    val valueDisplay: String,
    val axisColorTag: String // "idn", "intl", "neutral"
)

data class ElectionCalendarItem(
    val country: String,
    val electionType: String,
    val dateLabel: String,
    val systemNote: String,
    val chartNote: String,
    val status: ElectionResultStatus
)

data class BookPick(
    val id: String,
    val title: String,
    val author: String,
    val publicationDate: String,
    val genre: String,
    val publisher: String,
    val sourceUrl: String,
    val description: String,
    val whyWorthReading: String,
    val whyFitsInterests: String,
    val isPrimary: Boolean = false,
    val accentHex: Long = 0xFFEF554C,
    val monographCode: String = "01",
    val coverTag: String
)

data class BestsellerEntry(
    val rank: Int,
    val title: String,
    val author: String,
    val category: String
)

enum class HistoricalEra(val label: String, val span: String) {
    ALL("All Eras", "400 CE – Present"),
    ANCIENT("Ancient", "Before 500 CE"),
    MEDIEVAL("Medieval", "500 – 1500"),
    EARLY_MODERN("Early Modern", "1500 – 1800"),
    MODERN("Modern", "1800 – Present"),
    INDONESIA("Indonesia", "Archipelago & Republic")
}

data class HistoricalEvent(
    val id: String,
    val era: HistoricalEra,
    val year: String,
    val dateDisplay: String,
    val location: String,
    val title: String,
    val summary: String,
    val historicalContext: String,
    val whyItMattered: String,
    val longTermSignificance: String,
    val sources: List<String>
)

data class CinemaPick(
    val id: String,
    val title: String,
    val year: Int,
    val director: String,
    val country: String,
    val era: HistoricalEra,
    val productionNote: String,
    val techNote: String,
    val editorialReason: String
)

data class DiscoveryItem(
    val id: String,
    val discipline: String,
    val title: String,
    val subtitle: String,
    val explanation: String,
    val source: String
)

data class InterestTopic(
    val id: String,
    val name: String,
    val domainGroup: String,
    val description: String,
    val enabled: Boolean = true
)
