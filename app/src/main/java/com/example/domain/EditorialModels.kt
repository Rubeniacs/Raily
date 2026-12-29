package com.example.domain

/**
 * Primary 3-destination navigation architecture (Section 33).
 */
enum class AppDestination(val labelId: String, val labelEn: String) {
    BRIEFING("Briefing", "Briefing"),
    EXPLORE("Jelajah", "Explore"),
    LIBRARY("Pustaka", "Library")
}

/**
 * Distinct editorial environments inside Briefing — never merged into a single recommendation feed.
 */
enum class BriefingEnvironment(val labelId: String, val labelEn: String) {
    GENERAL("General", "General"),
    PERSONAL("Personal", "Personal")
}

/**
 * Focused time-horizon filter confirmed by user: strictly Daily & Monthly only.
 */
enum class CadenceFilter(val labelId: String, val labelEn: String) {
    DAILY("Harian", "Daily"),
    MONTHLY("Bulanan", "Monthly")
}

/**
 * Eight-hour backend publication cycle (Asia/Jakarta).
 */
enum class EditionCycle(val timeWib: String, val labelId: String, val labelEn: String) {
    MORNING_06("06:00 WIB", "Edisi Pagi", "Morning Edition"),
    AFTERNOON_14("14:00 WIB", "Edisi Siang", "Afternoon Edition"),
    EVENING_22("22:00 WIB", "Edisi Malam", "Evening Edition")
}

/**
 * Epistemic classification distinguishing empirical evidence from official claims and interpretations.
 */
enum class EpistemicClass(val labelId: String, val labelEn: String) {
    VERIFIED_FACT("FAKTA TERVERIFIKASI", "VERIFIED FACT"),
    OFFICIAL_STATEMENT("PERNYATAAN RESMI", "OFFICIAL STATEMENT"),
    STATISTICAL_DATA("DATA STATISTIK", "STATISTICAL DATA"),
    ACADEMIC_FINDING("TEMUAN AKADEMIS", "ACADEMIC FINDING"),
    INTERPRETATION("INTERPRETASI & ANALISIS", "INTERPRETATION"),
    DISPUTED("DIPERDEBATKAN / BELUM FINAL", "DISPUTED / PENDING")
}

enum class SourceCategory(val labelId: String, val labelEn: String) {
    PRIMARY_GOV("Dokumen Resmi Pemerintah", "Primary Gov. Document"),
    OFFICIAL_INSTITUTION("Pernyataan Institusi", "Official Institution"),
    STATISTICAL_DB("Basis Data Statistik", "Statistical Database"),
    ACADEMIC("Riset Akademis", "Academic Research"),
    JOURNALISM("Jurnalisme Terverifikasi", "Established Journalism"),
    COMMENTARY("Analisis & Perspektif", "Expert Analysis")
}

data class EvidencePoint(
    val epistemicClass: EpistemicClass,
    val textId: String,
    val textEn: String,
    val sourceRef: String
) {
    fun text(lang: AppLanguage): String = if (lang == AppLanguage.ID) textId else textEn
}

data class AlternativeSourceLink(
    val title: String,
    val publisher: String,
    val url: String,
    val category: SourceCategory,
    val perspectiveId: String,
    val perspectiveEn: String
) {
    fun perspective(lang: AppLanguage): String = if (lang == AppLanguage.ID) perspectiveId else perspectiveEn
}

/**
 * Tracks US Congressional legislation through institutional stages without conflating bills with enacted law.
 */
data class LegislativeTracker(
    val billNumber: String,
    val congressSession: String,
    val chamber: String,
    val committee: String,
    val sponsor: String,
    val stagesId: List<String>,
    val stagesEn: List<String>,
    val currentStageIndex: Int,
    val isEnactedLaw: Boolean,
    val cboSummaryId: String,
    val cboSummaryEn: String,
    val nextStepId: String,
    val nextStepEn: String
) {
    fun stages(lang: AppLanguage): List<String> = if (lang == AppLanguage.ID) stagesId else stagesEn
    fun cboSummary(lang: AppLanguage): String = if (lang == AppLanguage.ID) cboSummaryId else cboSummaryEn
    fun nextStep(lang: AppLanguage): String = if (lang == AppLanguage.ID) nextStepId else nextStepEn
}

/**
 * Tracks White House / Federal Register actions distinguishing rhetoric, proposed rules, final rules, and court stays.
 */
data class ExecutiveActionTracker(
    val actionTypeId: String,
    val actionTypeEn: String,
    val agency: String,
    val legalAuthority: String,
    val stagesId: List<String>,
    val stagesEn: List<String>,
    val currentStageIndex: Int,
    val courtChallengeId: String,
    val courtChallengeEn: String
) {
    fun actionType(lang: AppLanguage): String = if (lang == AppLanguage.ID) actionTypeId else actionTypeEn
    fun stages(lang: AppLanguage): List<String> = if (lang == AppLanguage.ID) stagesId else stagesEn
    fun courtChallenge(lang: AppLanguage): String = if (lang == AppLanguage.ID) courtChallengeId else courtChallengeEn
}

data class EditorialVisualization(
    val titleId: String,
    val titleEn: String,
    val unit: String,
    val timePeriod: String,
    val sourceName: String,
    val dataDate: String,
    val measuresId: String,
    val measuresEn: String,
    val captionId: String,
    val captionEn: String,
    val limitationsId: String,
    val limitationsEn: String,
    val isBarChart: Boolean,
    val isDemonstration: Boolean,
    val series: ObservationSeries
) {
    fun title(lang: AppLanguage): String = if (lang == AppLanguage.ID) titleId else titleEn
    fun measures(lang: AppLanguage): String = if (lang == AppLanguage.ID) measuresId else measuresEn
    fun caption(lang: AppLanguage): String = if (lang == AppLanguage.ID) captionId else captionEn
    fun limitations(lang: AppLanguage): String = if (lang == AppLanguage.ID) limitationsId else limitationsEn
}

data class EditorialVideoBriefing(
    val id: String,
    val titleId: String,
    val titleEn: String,
    val publisher: String,
    val publishedDate: String,
    val durationLabel: String,
    val url: String,
    val relevanceId: String,
    val relevanceEn: String,
    val explanationId: String,
    val explanationEn: String,
    val transcriptNoteId: String,
    val transcriptNoteEn: String,
    val isDemonstration: Boolean = true
) {
    fun title(lang: AppLanguage): String = if (lang == AppLanguage.ID) titleId else titleEn
    fun relevance(lang: AppLanguage): String = if (lang == AppLanguage.ID) relevanceId else relevanceEn
    fun explanation(lang: AppLanguage): String = if (lang == AppLanguage.ID) explanationId else explanationEn
    fun transcriptNote(lang: AppLanguage): String = if (lang == AppLanguage.ID) transcriptNoteId else transcriptNoteEn
}

data class EditorialArticle(
    val id: String,
    val environment: BriefingEnvironment,
    val cadence: CadenceFilter,
    val pillarId: String,
    val pillarEn: String,
    val institutionBadge: String,
    val accentKey: String,
    val headlineId: String,
    val headlineEn: String,
    val subheadlineId: String,
    val subheadlineEn: String,
    val leadSummaryId: String,
    val leadSummaryEn: String,
    val bodyMarkdownId: String,
    val bodyMarkdownEn: String,
    val evidencePoints: List<EvidencePoint>,
    val whatToWatchNextId: String,
    val whatToWatchNextEn: String,
    val readMinutes: Int,
    val editionCycle: EditionCycle = EditionCycle.MORNING_06,
    val isDemonstration: Boolean = true,
    val linkedQuestionId: Int? = null,
    val usStateCode: String? = null,
    val legislativeTracker: LegislativeTracker? = null,
    val executiveTracker: ExecutiveActionTracker? = null,
    val visualization: EditorialVisualization? = null,
    val alternativeLinks: List<AlternativeSourceLink> = emptyList(),
    val imageUrl: String? = null,
    val sourceUrl: String? = null,
    val publishedAtDisplay: String? = null,
    val languageTag: String = "both"
) {
    fun pillar(lang: AppLanguage): String = if (lang == AppLanguage.ID) pillarId else pillarEn
    fun headline(lang: AppLanguage): String = if (lang == AppLanguage.ID) headlineId else headlineEn
    fun subheadline(lang: AppLanguage): String = if (lang == AppLanguage.ID) subheadlineId else subheadlineEn
    fun leadSummary(lang: AppLanguage): String = if (lang == AppLanguage.ID) leadSummaryId else leadSummaryEn
    fun bodyMarkdown(lang: AppLanguage): String = if (lang == AppLanguage.ID) bodyMarkdownId else bodyMarkdownEn
    fun whatToWatchNext(lang: AppLanguage): String = if (lang == AppLanguage.ID) whatToWatchNextId else whatToWatchNextEn
}

enum class UsCensusRegion(val labelId: String, val labelEn: String) {
    NORTHEAST("Timur Laut", "Northeast"),
    MIDWEST("Midwest", "Midwest"),
    SOUTH("Selatan", "South"),
    WEST("Barat", "West")
}

data class UsStateCoverageRecord(
    val code: String,
    val name: String,
    val region: UsCensusRegion,
    val coverageCount30d: Int,
    val focusTopicId: String,
    val focusTopicEn: String,
    val isUnderrepresented: Boolean
) {
    fun focusTopic(lang: AppLanguage): String = if (lang == AppLanguage.ID) focusTopicId else focusTopicEn
}

data class HistoricalEditionRecord(
    val id: String,
    val dateLabel: String,
    val cycle: EditionCycle,
    val articleCount: Int,
    val changeSummaryId: String,
    val changeSummaryEn: String,
    val unchangedSuppressedCount: Int,
    val isDemonstration: Boolean = true
) {
    fun changeSummary(lang: AppLanguage): String = if (lang == AppLanguage.ID) changeSummaryId else changeSummaryEn
}
