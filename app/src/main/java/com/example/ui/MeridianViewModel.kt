package com.example.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.catalog.IndicatorCatalog
import com.example.data.catalog.PersonalCatalog
import com.example.data.local.EditionHistoryEntity
import com.example.data.local.MeridianDatabase
import com.example.data.local.ResearchNoteEntity
import com.example.data.remote.ExtractedReaderArticle
import com.example.data.remote.FeedStatus
import com.example.data.remote.LiveNewsArticle
import com.example.data.remote.LiveOpenLibraryBook
import com.example.data.remote.OpenSourceBundle
import com.example.data.repository.MeridianRepository
import com.example.domain.AlertDomain
import com.example.domain.AlertEngine
import com.example.domain.AlertRuleConfig
import com.example.domain.AlertSeverity
import com.example.domain.AppDestination
import com.example.domain.AppLanguage
import com.example.domain.BriefingEnvironment
import com.example.domain.CadenceFilter
import com.example.domain.CandidateSignal
import com.example.domain.DailyAlertEvaluation
import com.example.domain.EditorialArticle
import com.example.domain.ElectionRegion
import com.example.domain.HistoricalEra
import com.example.domain.Horizon
import com.example.domain.InfoForm
import com.example.domain.InterestTopic
import com.example.domain.MonitoringQuestion
import com.example.domain.ObservationSeries
import com.example.domain.ObservationStatus
import com.example.domain.PrimaryTab
import com.example.domain.V2BriefingItem
import com.example.domain.V2DailyEdition
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.abs

data class OpenLibrarySearchState(
    val query: String = "",
    val isLoading: Boolean = false,
    val results: List<LiveOpenLibraryBook> = emptyList(),
    val error: String? = null,
    val hasSearched: Boolean = false
)

data class ArticleReaderUiState(
    val article: LiveNewsArticle? = null,
    val isLoading: Boolean = false,
    val extracted: ExtractedReaderArticle? = null,
    val error: String? = null,
    val fontScaleStep: Int = 0
)

data class MeridianUiState(
    val language: AppLanguage = AppLanguage.ID,
    val destination: AppDestination = AppDestination.BRIEFING,
    val briefingEnvironment: BriefingEnvironment = BriefingEnvironment.GENERAL,
    val selectedCadence: CadenceFilter? = null,
    val inspectedEditorialArticle: EditorialArticle? = null,
    val activeTab: PrimaryTab = PrimaryTab.GENERAL,
    val selectedHorizon: Horizon = Horizon.DAILY,
    val showPriorityOnly: Boolean = true,
    val selectedFormFilter: InfoForm? = null,
    val selectedElectionRegion: ElectionRegion = ElectionRegion.ALL,
    val selectedEra: HistoricalEra = HistoricalEra.ALL,
    val showBestsellersView: Boolean = false,
    val savedQuestionIds: Set<Int> = emptySet(),
    val savedBookIds: Set<String> = emptySet(),
    val alertRules: List<AlertRuleConfig> = AlertEngine.defaultRules,
    val alertEvaluations: List<DailyAlertEvaluation> = AlertEngine.evaluate(AlertEngine.defaultRules),
    val interests: List<InterestTopic> = PersonalCatalog.defaultInterests,
    val searchQuery: String = "",
    val inspectedQuestion: MonitoringQuestion? = null,
    val showAlertSettings: Boolean = false,
    val showProfileSheet: Boolean = false,
    val showSourcesSheet: Boolean = false,
    val openSource: OpenSourceBundle = OpenSourceBundle(),
    val mergedQuestions: List<MonitoringQuestion> = IndicatorCatalog.allQuestions,
    val liveQuestionIds: Set<Int> = emptySet(),
    val openLibrarySearch: OpenLibrarySearchState = OpenLibrarySearchState(),
    val articleReader: ArticleReaderUiState = ArticleReaderUiState(),
    val syncedEditionHistory: List<EditionHistoryEntity> = emptyList(),
    val v2Edition: V2DailyEdition = V2DailyEdition(),
    val isV2Loading: Boolean = false,
    val inspectedV2Item: V2BriefingItem? = null,
    val researchNotes: Map<String, ResearchNoteEntity> = emptyMap()
) {
    val activeAlertsCount: Int
        get() = alertEvaluations.sumOf { it.triggeredSignals.size }

    val isRefreshingFeeds: Boolean
        get() = isV2Loading || openSource.feedStates.values.any { it.status == FeedStatus.LOADING }

    val liveFeedCount: Int
        get() = openSource.feedStates.values.count { it.status == FeedStatus.LIVE || it.status == FeedStatus.CACHED }

    val filteredQuestions: List<MonitoringQuestion>
        get() {
            val base = mergedQuestions.filter { q ->
                if (searchQuery.isNotBlank()) {
                    q.indonesiaQuestion.contains(searchQuery, ignoreCase = true) ||
                        q.internationalQuestion.contains(searchQuery, ignoreCase = true) ||
                        q.indonesiaSource.contains(searchQuery, ignoreCase = true) ||
                        q.internationalSource.contains(searchQuery, ignoreCase = true)
                } else {
                    q.horizon == selectedHorizon &&
                        (!showPriorityOnly || q.isPriority) &&
                        (selectedFormFilter == null || q.infoForm == selectedFormFilter)
                }
            }
            return base
        }

    val savedQuestions: List<MonitoringQuestion>
        get() = mergedQuestions.filter { savedQuestionIds.contains(it.id) }

    val savedEditorialIds: Set<String>
        get() = savedBookIds
}

private data class LocalUiFlags(
    val language: AppLanguage = AppLanguage.ID,
    val destination: AppDestination = AppDestination.BRIEFING,
    val briefingEnvironment: BriefingEnvironment = BriefingEnvironment.GENERAL,
    val selectedCadence: CadenceFilter? = null,
    val inspectedEditorialArticle: EditorialArticle? = null,
    val activeTab: PrimaryTab = PrimaryTab.GENERAL,
    val selectedHorizon: Horizon = Horizon.DAILY,
    val showPriorityOnly: Boolean = true,
    val selectedFormFilter: InfoForm? = null,
    val selectedElectionRegion: ElectionRegion = ElectionRegion.ALL,
    val selectedEra: HistoricalEra = HistoricalEra.ALL,
    val showBestsellersView: Boolean = false,
    val searchQuery: String = "",
    val inspectedQuestionId: Int? = null,
    val showAlertSettings: Boolean = false,
    val showProfileSheet: Boolean = false,
    val showSourcesSheet: Boolean = false,
    val inspectedV2Item: V2BriefingItem? = null
)

class MeridianViewModel(application: Application) : AndroidViewModel(application) {

    private val repository = MeridianRepository(
        MeridianDatabase.getInstance(application).meridianDao()
    )

    private val uiFlags = MutableStateFlow(LocalUiFlags())
    private val openLibState = MutableStateFlow(OpenLibrarySearchState())
    private val readerState = MutableStateFlow(ArticleReaderUiState())

    init {
        viewModelScope.launch {
            repository.userPrefsMap.collect { prefs ->
                val savedLang = prefs["language"]?.let { runCatching { AppLanguage.valueOf(it) }.getOrNull() }
                val savedFont = prefs["reader_font_scale"]?.toIntOrNull()?.coerceIn(-1, 2)
                if (savedLang != null && savedLang != uiFlags.value.language) {
                    uiFlags.value = uiFlags.value.copy(language = savedLang)
                }
                if (savedFont != null && savedFont != readerState.value.fontScaleStep) {
                    readerState.value = readerState.value.copy(fontScaleStep = savedFont)
                }
            }
        }
        viewModelScope.launch {
            repository.loadCachedOpenSourceData()
            repository.refreshAllOpenSourceFeeds()
        }
    }

    private val combinedStateBase = combine(
        uiFlags,
        repository.savedQuestionIds,
        repository.savedBookIds,
        repository.alertRules,
        repository.interestEnabledMap
    ) { flags, savedQuestions, savedBooks, rules, interestMap ->
        arrayOf(flags, savedQuestions, savedBooks, rules, interestMap)
    }

    private val v2StreamBundle = combine(
        repository.v2Edition,
        repository.v2Loading,
        repository.researchNotes,
        repository.editionHistory
    ) { v2Ed, v2Load, notes, editionHist ->
        arrayOf(v2Ed, v2Load, notes, editionHist)
    }

    @Suppress("UNCHECKED_CAST")
    val uiState: StateFlow<MeridianUiState> = combine(
        combinedStateBase,
        repository.openSourceBundle,
        openLibState,
        readerState,
        v2StreamBundle
    ) { arr, bundle, openLib, reader, v2Arr ->
        val flags = arr[0] as LocalUiFlags
        val savedQuestions = arr[1] as Set<Int>
        val savedBooks = arr[2] as Set<String>
        val rules = arr[3] as List<AlertRuleConfig>
        val interestMap = arr[4] as Map<String, Boolean>
        val v2Ed = v2Arr[0] as V2DailyEdition
        val v2Load = v2Arr[1] as Boolean
        val notes = v2Arr[2] as Map<String, ResearchNoteEntity>
        val editionHist = v2Arr[3] as List<EditionHistoryEntity>

        val resolvedInterests = PersonalCatalog.defaultInterests.map { topic ->
            topic.copy(enabled = interestMap[topic.id] ?: topic.enabled)
        }
        val (mergedQuestions, liveIds) = mergeOpenSourceIntoCatalog(IndicatorCatalog.allQuestions, bundle)
        val liveSignals = buildAlertSignalsFromLiveFeeds(bundle)
        val evaluations = AlertEngine.evaluate(rules, liveSignals + AlertEngine.snapshotCandidates)

        MeridianUiState(
            language = flags.language,
            destination = flags.destination,
            briefingEnvironment = flags.briefingEnvironment,
            selectedCadence = flags.selectedCadence,
            inspectedEditorialArticle = flags.inspectedEditorialArticle,
            activeTab = flags.activeTab,
            selectedHorizon = flags.selectedHorizon,
            showPriorityOnly = flags.showPriorityOnly,
            selectedFormFilter = flags.selectedFormFilter,
            selectedElectionRegion = flags.selectedElectionRegion,
            selectedEra = flags.selectedEra,
            showBestsellersView = flags.showBestsellersView,
            savedQuestionIds = savedQuestions,
            savedBookIds = savedBooks,
            alertRules = rules,
            alertEvaluations = evaluations,
            interests = resolvedInterests,
            searchQuery = flags.searchQuery,
            inspectedQuestion = flags.inspectedQuestionId?.let { id -> mergedQuestions.firstOrNull { it.id == id } },
            showAlertSettings = flags.showAlertSettings,
            showProfileSheet = flags.showProfileSheet,
            showSourcesSheet = flags.showSourcesSheet,
            openSource = bundle,
            mergedQuestions = mergedQuestions,
            liveQuestionIds = liveIds,
            openLibrarySearch = openLib,
            articleReader = reader,
            syncedEditionHistory = editionHist,
            v2Edition = v2Ed,
            isV2Loading = v2Load,
            inspectedV2Item = flags.inspectedV2Item,
            researchNotes = notes
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = MeridianUiState()
    )

    private fun mergeOpenSourceIntoCatalog(
        base: List<MonitoringQuestion>,
        bundle: OpenSourceBundle
    ): Pair<List<MonitoringQuestion>, Set<Int>> {
        val fx = bundle.fx
        val wbSeries = bundle.worldBankSeries
        val wbPeers = bundle.worldBankPeerLabels
        val quakes = bundle.earthquakes
        val liveIds = mutableSetOf<Int>()

        val merged = base.map { q ->
            when {
                // Q2: Live Frankfurter (ECB) USD/IDR time series
                q.id == 2 && fx != null && fx.idr30DayPoints.isNotEmpty() -> {
                    liveIds.add(2)
                    val moveStr = fx.idrLatestChangePct?.let {
                        String.format(Locale.US, "%+.2f%%", it)
                    } ?: "—"
                    val wkStr = fx.idrWeeklyChangePct?.let {
                        String.format(Locale.US, "%+.2f%% w/w", it)
                    } ?: ""
                    val prevPt = if (fx.idr30DayPoints.size >= 2) fx.idr30DayPoints[fx.idr30DayPoints.lastIndex - 1] else fx.idr30DayPoints.last()
                    val eurVal = fx.peerRatesPerUsd["EUR"]?.let { String.format(Locale.US, "EUR %.4f", it) } ?: ""
                    val jpyVal = fx.peerRatesPerUsd["JPY"]?.let { String.format(Locale.US, "JPY %.2f", it) } ?: ""
                    q.copy(
                        status = ObservationStatus.OFFICIAL,
                        indonesiaSource = "Frankfurter API (ECB daily reference rates)",
                        internationalSource = "Frankfurter API (ECB EUR, JPY, CNY vs USD)",
                        sampleHeadlineIdn = "USD/IDR ${String.format(Locale.US, "%,.0f", fx.usdToIdr)} ($moveStr latest · $wkStr) as of ${fx.date}.",
                        sampleHeadlineIntl = listOf(eurVal, jpyVal).filter { it.isNotBlank() }.joinToString(" · "),
                        verifiedSeries = ObservationSeries(
                            title = "USD / IDR Exchange Rate (ECB Ref.)",
                            unit = "IDR",
                            referencePeriod = "${fx.idr30DayPoints.first().label} – ${fx.idr30DayPoints.last().label}",
                            publicationDate = "ECB date ${fx.date}",
                            source = "api.frankfurter.app (ECB)",
                            status = ObservationStatus.OFFICIAL,
                            currentValueDisplay = String.format(Locale.US, "%,.0f", fx.usdToIdr),
                            previousValueDisplay = String.format(Locale.US, "%,.0f", prevPt.value),
                            baselineLabel = "14-session ECB daily reference range (1 USD = IDR)",
                            interpretation = "Higher USD/IDR means a weaker rupiah relative to the US dollar. Latest move: $moveStr. $wkStr".trim(),
                            methodology = "Official European Central Bank reference cross-rate via open-source Frankfurter API (MIT).",
                            points = fx.idr30DayPoints
                        )
                    )
                }

                // Q17: Live Asian Currency Cross Rates
                q.id == 17 && fx != null -> {
                    liveIds.add(17)
                    val peersText = listOf("SGD", "MYR", "THB", "PHP", "CNY", "JPY")
                        .mapNotNull { code -> fx.peerRatesPerUsd[code]?.let { "$code ${String.format(Locale.US, "%.2f", it)}" } }
                        .joinToString(" · ")
                    q.copy(
                        status = ObservationStatus.OFFICIAL,
                        sampleHeadlineIdn = "1 USD = IDR ${String.format(Locale.US, "%,.0f", fx.usdToIdr)} (${fx.date})",
                        sampleHeadlineIntl = peersText
                    )
                }

                // Q12: Live USGS Earthquakes (Public Domain — zero weather widgets)
                q.id == 12 && quakes.isNotEmpty() -> {
                    liveIds.add(12)
                    val idnLatest = quakes.firstOrNull { it.isIndonesia }
                    val intlLatest = quakes.firstOrNull { !it.isIndonesia }
                    val sdf = SimpleDateFormat("d MMM HH:mm", Locale.US)
                    val idnText = if (idnLatest != null) {
                        "Quake M${String.format(Locale.US, "%.1f", idnLatest.magnitude)} · ${idnLatest.place} (${sdf.format(Date(idnLatest.timeMillis))})"
                    } else {
                        "No M4.5+ earthquakes in Indonesia box in past 10 days (USGS)."
                    }
                    val intlText = if (intlLatest != null) {
                        "Quake M${String.format(Locale.US, "%.1f", intlLatest.magnitude)} · ${intlLatest.place} (${sdf.format(Date(intlLatest.timeMillis))})"
                    } else {
                        "No M6.0+ global earthquakes in past 10 days (USGS)."
                    }

                    q.copy(
                        status = ObservationStatus.OFFICIAL,
                        indonesiaSource = "USGS Earthquake Hazards GeoJSON (M4.5+)",
                        internationalSource = "USGS Global Seismic Feed (M6.0+)",
                        sampleHeadlineIdn = idnText,
                        sampleHeadlineIntl = intlText
                    )
                }

                // World Bank v2 live official series mapped onto Q27, Q31, Q39, Q41, Q44, Q46, Q47
                wbSeries.containsKey(q.id) -> {
                    liveIds.add(q.id)
                    val wb = wbSeries.getValue(q.id)
                    val peer = wbPeers[q.id]
                    q.copy(
                        status = ObservationStatus.OFFICIAL,
                        verifiedSeries = if (q.id == 39 || q.id == 41) {
                            q.verifiedSeries?.copy(
                                baselineLabel = "WB annual ref: ${wb.currentValueDisplay} (${wb.referencePeriod.takeLast(4)})" +
                                    if (peer != null) " · $peer" else ""
                            ) ?: wb
                        } else {
                            wb
                        },
                        sampleHeadlineIdn = "World Bank live: ${wb.currentValueDisplay} (${wb.referencePeriod}).",
                        sampleHeadlineIntl = peer ?: q.sampleHeadlineIntl
                    )
                }

                else -> q
            }
        }
        return merged to liveIds
    }

    private fun buildAlertSignalsFromLiveFeeds(bundle: OpenSourceBundle): List<CandidateSignal> {
        val signals = mutableListOf<CandidateSignal>()
        val sdf = SimpleDateFormat("d MMM HH:mm", Locale.US)

        // Check A: SAFETY — USGS significant quakes (>= M5.2 in Indonesia or >= M6.2 abroad)
        bundle.earthquakes.firstOrNull { it.isIndonesia && it.magnitude >= 5.2 }?.let { eq ->
            signals.add(
                CandidateSignal(
                    id = "usgs_${eq.id}",
                    domain = AlertDomain.SAFETY,
                    isIndonesia = true,
                    whatChanged = "M${String.format(Locale.US, "%.1f", eq.magnitude)} earthquake near ${eq.place}",
                    magnitudeDisplay = "M${String.format(Locale.US, "%.1f", eq.magnitude)} · ${String.format(Locale.US, "%.0f", eq.depthKm)} km depth",
                    absoluteMovePct = eq.magnitude,
                    zScore = 2.2,
                    persistenceDays = 1,
                    baseline = "Monitoring threshold: M5.2+ Indonesia region",
                    occurredAt = sdf.format(Date(eq.timeMillis)),
                    whyItMatters = "Check BMKG tsunami/aftershock bulletins if near populated coastal areas.",
                    source = "USGS Earthquake Hazards",
                    confidencePct = 95,
                    severity = if (eq.magnitude >= 6.0) AlertSeverity.CRITICAL else AlertSeverity.HIGH
                )
            )
        }
        bundle.earthquakes.firstOrNull { !it.isIndonesia && it.magnitude >= 6.2 }?.let { eq ->
            signals.add(
                CandidateSignal(
                    id = "usgs_${eq.id}",
                    domain = AlertDomain.SAFETY,
                    isIndonesia = false,
                    whatChanged = "M${String.format(Locale.US, "%.1f", eq.magnitude)} earthquake: ${eq.place}",
                    magnitudeDisplay = "M${String.format(Locale.US, "%.1f", eq.magnitude)}",
                    absoluteMovePct = eq.magnitude,
                    zScore = 2.4,
                    persistenceDays = 1,
                    baseline = "Monitoring threshold: M6.2+ global seismic alert",
                    occurredAt = sdf.format(Date(eq.timeMillis)),
                    whyItMatters = "Large shallow earthquakes can disrupt regional ports, power grids, and supply chains.",
                    source = "USGS Earthquake Hazards",
                    confidencePct = 95,
                    severity = AlertSeverity.HIGH
                )
            )
        }

        // Check B: COST OF LIVING — Live Frankfurter ECB USD/IDR move
        bundle.fx?.let { fx ->
            val wkPct = fx.idrWeeklyChangePct ?: return@let
            signals.add(
                CandidateSignal(
                    id = "fx_idr_wk_${fx.date}",
                    domain = AlertDomain.COST_OF_LIVING,
                    isIndonesia = true,
                    whatChanged = "USD/IDR moved ${String.format(Locale.US, "%+.2f%%", wkPct)} over 5 ECB sessions to ${String.format(Locale.US, "%,.0f", fx.usdToIdr)}",
                    magnitudeDisplay = String.format(Locale.US, "%+.2f%% w/w", wkPct),
                    absoluteMovePct = abs(wkPct),
                    zScore = (abs(wkPct) / 0.8),
                    persistenceDays = 5,
                    baseline = "5-session prior ECB reference rate",
                    occurredAt = fx.date,
                    whyItMatters = "A sustained weaker rupiah lifts imported food, fuel, and corporate USD debt-service costs.",
                    source = "Frankfurter API (ECB official rates)",
                    confidencePct = 94,
                    severity = if (abs(wkPct) >= 2.0) AlertSeverity.HIGH else AlertSeverity.MODERATE
                )
            )
        }

        // Check A: SAFETY — Open-Meteo active thunderstorm warning
        bundle.weatherCities.firstOrNull { it.weatherCode >= 95 }?.let { city ->
            signals.add(
                CandidateSignal(
                    id = "wx_storm_${city.city}",
                    domain = AlertDomain.SAFETY,
                    isIndonesia = city.isIndonesia,
                    whatChanged = "Thunderstorm reported in ${city.city} (${String.format(Locale.US, "%.1f°C", city.tempCelsius)}, wind ${String.format(Locale.US, "%.0f", city.windKmh)} km/h)",
                    magnitudeDisplay = city.conditionLabel,
                    absoluteMovePct = city.windKmh,
                    zScore = 1.9,
                    persistenceDays = 1,
                    baseline = "WMO weather code ${city.weatherCode} (Open-Meteo)",
                    occurredAt = city.observationTime,
                    whyItMatters = "Stay indoors and watch local weather advisories during lightning or heavy downpours.",
                    source = "USGS Earthquake Hazards",
                    confidencePct = 92,
                    severity = AlertSeverity.MODERATE
                )
            )
        }

        return signals
    }

    fun refreshFeeds() {
        viewModelScope.launch { repository.refreshAllOpenSourceFeeds() }
    }

    fun openLiveArticle(article: LiveNewsArticle) {
        val currentFontScale = readerState.value.fontScaleStep
        readerState.value = ArticleReaderUiState(
            article = article,
            isLoading = true,
            extracted = null,
            error = null,
            fontScaleStep = currentFontScale
        )
        viewModelScope.launch {
            repository.loadReaderArticle(article).fold(
                onSuccess = { extracted ->
                    if (readerState.value.article?.url == article.url) {
                        readerState.value = readerState.value.copy(
                            isLoading = false,
                            extracted = extracted,
                            error = null
                        )
                    }
                },
                onFailure = { err ->
                    if (readerState.value.article?.url == article.url) {
                        readerState.value = readerState.value.copy(
                            isLoading = false,
                            extracted = null,
                            error = err.message ?: "Publisher blocked automated extraction."
                        )
                    }
                }
            )
        }
    }

    fun retryLiveArticle() {
        readerState.value.article?.let { openLiveArticle(it) }
    }

    fun closeLiveArticle() {
        readerState.value = readerState.value.copy(
            article = null,
            isLoading = false,
            extracted = null,
            error = null
        )
    }

    fun adjustReaderFontScale(delta: Int) {
        val next = (readerState.value.fontScaleStep + delta).coerceIn(-1, 2)
        readerState.value = readerState.value.copy(fontScaleStep = next)
        viewModelScope.launch { repository.setUserPref("reader_font_scale", next.toString()) }
    }

    fun searchOpenLibrary(query: String) {
        openLibState.value = openLibState.value.copy(query = query, isLoading = true, error = null, hasSearched = true)
        viewModelScope.launch {
            repository.searchOpenLibrary(query).fold(
                onSuccess = { books ->
                    openLibState.value = openLibState.value.copy(isLoading = false, results = books, error = null)
                },
                onFailure = { err ->
                    openLibState.value = openLibState.value.copy(isLoading = false, results = emptyList(), error = err.message ?: "Unable to reach Open Library")
                }
            )
        }
    }

    fun updateOpenLibraryQuery(query: String) {
        openLibState.value = openLibState.value.copy(query = query)
    }

    fun clearOpenLibrarySearch() {
        openLibState.value = OpenLibrarySearchState()
    }

    fun selectLanguage(language: AppLanguage) {
        uiFlags.value = uiFlags.value.copy(language = language)
        viewModelScope.launch { repository.setUserPref("language", language.name) }
    }

    fun toggleLanguage() {
        val next = if (uiFlags.value.language == AppLanguage.ID) AppLanguage.EN else AppLanguage.ID
        selectLanguage(next)
    }

    fun selectDestination(destination: AppDestination) {
        uiFlags.value = uiFlags.value.copy(destination = destination)
    }

    fun selectBriefingEnvironment(env: BriefingEnvironment) {
        uiFlags.value = uiFlags.value.copy(briefingEnvironment = env)
    }

    fun toggleCadenceFilter(cadence: CadenceFilter) {
        val next = if (uiFlags.value.selectedCadence == cadence) null else cadence
        uiFlags.value = uiFlags.value.copy(selectedCadence = next)
    }

    fun openEditorialArticle(article: EditorialArticle) {
        uiFlags.value = uiFlags.value.copy(inspectedEditorialArticle = article)
    }

    fun closeEditorialArticle() {
        uiFlags.value = uiFlags.value.copy(inspectedEditorialArticle = null)
    }

    fun openV2Item(item: V2BriefingItem) {
        uiFlags.value = uiFlags.value.copy(inspectedV2Item = item)
    }

    fun closeV2Item() {
        uiFlags.value = uiFlags.value.copy(inspectedV2Item = null)
    }

    fun saveResearchNote(itemId: String, noteText: String, linkedItemIds: List<String>) {
        viewModelScope.launch {
            repository.saveResearchNote(itemId, noteText, linkedItemIds)
        }
    }

    fun toggleSavedEditorial(articleId: String) {
        toggleSavedBook(articleId)
    }

    fun selectTab(tab: PrimaryTab) {
        uiFlags.value = uiFlags.value.copy(activeTab = tab)
    }

    fun selectHorizon(horizon: Horizon) {
        uiFlags.value = uiFlags.value.copy(selectedHorizon = horizon, selectedFormFilter = null)
    }

    fun togglePriorityFilter() {
        uiFlags.value = uiFlags.value.copy(showPriorityOnly = !uiFlags.value.showPriorityOnly)
    }

    fun selectFormFilter(form: InfoForm?) {
        val current = uiFlags.value.selectedFormFilter
        uiFlags.value = uiFlags.value.copy(selectedFormFilter = if (current == form) null else form)
    }

    fun selectElectionRegion(region: ElectionRegion) {
        uiFlags.value = uiFlags.value.copy(selectedElectionRegion = region)
    }

    fun selectHistoricalEra(era: HistoricalEra) {
        uiFlags.value = uiFlags.value.copy(selectedEra = era)
    }

    fun setShowBestsellers(show: Boolean) {
        uiFlags.value = uiFlags.value.copy(showBestsellersView = show)
    }

    fun updateSearchQuery(query: String) {
        uiFlags.value = uiFlags.value.copy(searchQuery = query)
    }

    fun inspectQuestion(question: MonitoringQuestion?) {
        uiFlags.value = uiFlags.value.copy(inspectedQuestionId = question?.id)
    }

    fun setShowAlertSettings(show: Boolean) {
        uiFlags.value = uiFlags.value.copy(showAlertSettings = show)
    }

    fun setShowProfileSheet(show: Boolean) {
        uiFlags.value = uiFlags.value.copy(showProfileSheet = show)
    }

    fun setShowSourcesSheet(show: Boolean) {
        uiFlags.value = uiFlags.value.copy(showSourcesSheet = show)
    }

    fun toggleSavedQuestion(questionId: Int) {
        val isSaved = uiState.value.savedQuestionIds.contains(questionId)
        viewModelScope.launch { repository.toggleSavedQuestion(questionId, isSaved) }
    }

    fun toggleSavedBook(bookId: String) {
        val isSaved = uiState.value.savedBookIds.contains(bookId)
        viewModelScope.launch { repository.toggleSavedBook(bookId, isSaved) }
    }

    fun updateAlertRule(rule: AlertRuleConfig) {
        viewModelScope.launch { repository.updateAlertRule(rule) }
    }

    fun resetAlertRules() {
        viewModelScope.launch { repository.resetAlertRules() }
    }

    fun toggleInterest(topicId: String, enabled: Boolean) {
        viewModelScope.launch { repository.setInterestEnabled(topicId, enabled) }
    }

    fun toggleAlertDomainEnabled(domain: AlertDomain) {
        val current = uiState.value.alertRules.firstOrNull { it.domain == domain } ?: return
        updateAlertRule(current.copy(enabled = !current.enabled))
    }
}
