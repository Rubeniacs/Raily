package com.example.data.repository

import com.example.BuildConfig
import com.example.data.local.AlertRuleEntity
import com.example.data.local.ApiCacheEntity
import com.example.data.local.EditionHistoryEntity
import com.example.data.local.InterestPrefEntity
import com.example.data.local.MeridianDao
import com.example.data.local.ResearchNoteEntity
import com.example.data.local.SavedBookEntity
import com.example.data.local.SavedQuestionEntity
import com.example.data.local.UserPrefEntity
import com.example.data.remote.ArticleReaderExtractor
import com.example.data.remote.ExtractedReaderArticle
import com.example.data.remote.FeedSourceId
import com.example.data.remote.FeedState
import com.example.data.remote.FeedStatus
import com.example.data.remote.IntelligenceV2Fetcher
import com.example.data.remote.LiveEditorialFetcher
import com.example.data.remote.LiveNewsArticle
import com.example.data.remote.LiveOpenLibraryBook
import com.example.data.remote.OpenSourceApiClient
import com.example.data.remote.OpenSourceBundle
import com.example.data.remote.RailyBackendClient
import com.example.domain.AlertDomain
import com.example.domain.AlertEngine
import com.example.domain.AlertRuleConfig
import com.example.domain.AlertSeverity
import com.example.domain.V2DailyEdition
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.map

class MeridianRepository(private val dao: MeridianDao) {

    val savedQuestionIds: Flow<Set<Int>> = dao.observeSavedQuestionIds().map { it.toSet() }
    val savedBookIds: Flow<Set<String>> = dao.observeSavedBookIds().map { it.toSet() }

    private val _openSourceBundle = MutableStateFlow(OpenSourceBundle())
    val openSourceBundle: StateFlow<OpenSourceBundle> = _openSourceBundle.asStateFlow()

    private val _v2Edition = MutableStateFlow(V2DailyEdition())
    val v2Edition: StateFlow<V2DailyEdition> = _v2Edition.asStateFlow()

    private val _v2Loading = MutableStateFlow(false)
    val v2Loading: StateFlow<Boolean> = _v2Loading.asStateFlow()

    val researchNotes: Flow<Map<String, ResearchNoteEntity>> = dao.observeResearchNotes().map { list ->
        list.associateBy { it.itemId }
    }

    val alertRules: Flow<List<AlertRuleConfig>> = dao.observeAlertRules().map { entities ->
        if (entities.isEmpty()) {
            AlertEngine.defaultRules
        } else {
            val mapped = entities.associate { entity ->
                val domain = runCatching { AlertDomain.valueOf(entity.domainName) }.getOrNull()
                val severity = runCatching { AlertSeverity.valueOf(entity.minSeverityName) }
                    .getOrDefault(AlertSeverity.MODERATE)
                domain to AlertRuleConfig(
                    domain = domain ?: AlertDomain.SAFETY,
                    enabled = entity.enabled,
                    absoluteThresholdPct = entity.absoluteThresholdPct,
                    historicalZScoreThreshold = entity.historicalZScoreThreshold,
                    minPersistenceDays = entity.minPersistenceDays,
                    minSeverity = severity,
                    includeIndonesia = entity.includeIndonesia,
                    includeInternational = entity.includeInternational,
                    minConfidencePct = entity.minConfidencePct
                )
            }.filterKeys { it != null }
            AlertEngine.defaultRules.map { default -> mapped[default.domain] ?: default }
        }
    }

    val interestEnabledMap: Flow<Map<String, Boolean>> = dao.observeInterestPrefs().map { list ->
        list.associate { it.topicId to it.enabled }
    }

    val userPrefsMap: Flow<Map<String, String>> = dao.observeUserPrefs().map { list ->
        list.associate { it.prefKey to it.prefValue }
    }

    val editionHistory: Flow<List<EditionHistoryEntity>> = dao.observeEditionHistory()

    suspend fun loadCachedOpenSourceData() {
        var bundle = _openSourceBundle.value
        val states = bundle.feedStates.toMutableMap()

        dao.getApiCache("V2_INTELLIGENCE_FEED_V3")?.let { cached ->
            runCatching { IntelligenceV2Fetcher.deserializeEdition(cached.rawJson) }
                .onSuccess { restored -> _v2Edition.value = restored }
        }

        dao.getApiCache("LIVE_EDITORIAL_V2")?.let { cached ->
            runCatching { LiveEditorialFetcher.parseLiveEditorialBundle(cached.rawJson) }
                .onSuccess { live ->
                    bundle = bundle.copy(
                        liveGeneralArticles = live.general,
                        livePersonalArticles = live.personal,
                        liveEditionFetchedAtMillis = cached.fetchedAtMillis
                    )
                    states[FeedSourceId.LIVE_EDITORIAL] = FeedState(
                        FeedSourceId.LIVE_EDITORIAL, FeedStatus.CACHED, cached.fetchedAtMillis
                    )
                }
        }
        dao.getApiCache(FeedSourceId.GDELT_NEWS.name)?.let { cached ->
            runCatching {
                val enArticles = OpenSourceApiClient.parseGdeltDocBundle(cached.rawJson)
                val idArticles = OpenSourceApiClient.parseGdeltIndonesianBundle(cached.rawJson)
                enArticles to idArticles
            }
                .onSuccess { (enArticles, idArticles) ->
                    bundle = bundle.copy(gdeltArticles = enArticles, gdeltArticlesId = idArticles)
                    states[FeedSourceId.GDELT_NEWS] = FeedState(
                        FeedSourceId.GDELT_NEWS, FeedStatus.CACHED, cached.fetchedAtMillis
                    )
                }
        }
        dao.getApiCache(FeedSourceId.FRANKFURTER_FX.name)?.let { cached ->
            runCatching { OpenSourceApiClient.parseFrankfurterBundle(cached.rawJson) }
                .onSuccess { fx ->
                    bundle = bundle.copy(fx = fx)
                    states[FeedSourceId.FRANKFURTER_FX] = FeedState(
                        FeedSourceId.FRANKFURTER_FX, FeedStatus.CACHED, cached.fetchedAtMillis
                    )
                }
        }
        dao.getApiCache(FeedSourceId.WORLD_BANK.name)?.let { cached ->
            runCatching { OpenSourceApiClient.parseWorldBankBundle(cached.rawJson) }
                .onSuccess { (series, peers) ->
                    bundle = bundle.copy(worldBankSeries = series, worldBankPeerLabels = peers)
                    states[FeedSourceId.WORLD_BANK] = FeedState(
                        FeedSourceId.WORLD_BANK, FeedStatus.CACHED, cached.fetchedAtMillis
                    )
                }
        }
        dao.getApiCache(FeedSourceId.USGS_QUAKES.name)?.let { cached ->
            runCatching { OpenSourceApiClient.parseUsgsBundle(cached.rawJson) }
                .onSuccess { quakes ->
                    bundle = bundle.copy(earthquakes = quakes)
                    states[FeedSourceId.USGS_QUAKES] = FeedState(
                        FeedSourceId.USGS_QUAKES, FeedStatus.CACHED, cached.fetchedAtMillis
                    )
                }
        }
        dao.getApiCache(FeedSourceId.WIKIMEDIA.name)?.let { cached ->
            runCatching { OpenSourceApiClient.parseWikimediaToday(cached.rawJson) }
                .onSuccess { (label, events) ->
                    bundle = bundle.copy(wikiDateLabel = label, wikiEvents = events)
                    states[FeedSourceId.WIKIMEDIA] = FeedState(
                        FeedSourceId.WIKIMEDIA, FeedStatus.CACHED, cached.fetchedAtMillis
                    )
                }
        }

        _openSourceBundle.value = bundle.copy(feedStates = states)
    }

    suspend fun refreshAllOpenSourceFeeds() = coroutineScope {
        _v2Loading.value = true
        val current = _openSourceBundle.value
        val loadingStates = current.feedStates.toMutableMap().apply {
            listOf(
                FeedSourceId.LIVE_EDITORIAL,
                FeedSourceId.FRANKFURTER_FX,
                FeedSourceId.WORLD_BANK,
                FeedSourceId.USGS_QUAKES,
                FeedSourceId.WIKIMEDIA,
                FeedSourceId.GDELT_NEWS
            ).forEach { id ->
                this[id] = (this[id] ?: FeedState(id)).copy(status = FeedStatus.LOADING, message = null)
            }
        }
        _openSourceBundle.value = current.copy(feedStates = loadingStates)

        val now = System.currentTimeMillis()
        val v2Job = async {
            runCatching {
                val backendBase = BuildConfig.RAILY_BACKEND_BASE_URL.trim()
                val fromBackend = if (backendBase.startsWith("https://", ignoreCase = true)) {
                    runCatching {
                        IntelligenceV2Fetcher.fetchFromBackend(
                            baseUrl = backendBase,
                            bearerToken = BuildConfig.RAILY_BACKEND_TOKEN
                        )
                    }.getOrNull()
                } else null

                val edition = if (fromBackend != null && fromBackend.items.isNotEmpty()) {
                    fromBackend
                } else {
                    IntelligenceV2Fetcher.fetchStandaloneV2Edition()
                }
                if (edition.items.isNotEmpty() || _v2Edition.value.items.isEmpty()) {
                    _v2Edition.value = edition
                    dao.upsertApiCache(
                        ApiCacheEntity(
                            sourceKey = "V2_INTELLIGENCE_FEED_V3",
                            rawJson = IntelligenceV2Fetcher.serializeEdition(edition),
                            fetchedAtMillis = now
                        )
                    )
                    dao.upsertEditionHistory(
                        EditionHistoryEntity(
                            editionId = edition.editionId,
                            dateLabel = edition.editionDateLabel,
                            cycleLabel = edition.cycleLabel,
                            articleCount = edition.selectedCount,
                            suppressedCount = edition.suppressedDuplicates,
                            sourceMode = if (fromBackend != null) "BACKEND" else "DIRECT",
                            syncedAtMillis = now
                        )
                    )
                }
            }
            _v2Loading.value = false
        }
        val liveEditorialJob = async {
            runCatching {
                val backendBase = BuildConfig.RAILY_BACKEND_BASE_URL.trim()
                val backendResult = if (backendBase.startsWith("https://", ignoreCase = true)) {
                    runCatching {
                        RailyBackendClient.fetchLatestEdition(
                            baseUrl = backendBase,
                            bearerToken = BuildConfig.RAILY_BACKEND_TOKEN
                        )
                    }.getOrNull()
                } else null

                if (backendResult != null && (backendResult.bundle.general.isNotEmpty() || backendResult.bundle.personal.isNotEmpty())) {
                    val serialized = LiveEditorialFetcher.serializeBundle(backendResult.bundle)
                    dao.upsertApiCache(ApiCacheEntity("LIVE_EDITORIAL_V2", serialized, now))
                    dao.upsertEditionHistory(
                        EditionHistoryEntity(
                            editionId = backendResult.editionId,
                            dateLabel = backendResult.dateLabel,
                            cycleLabel = backendResult.cycleLabel,
                            articleCount = backendResult.bundle.general.size + backendResult.bundle.personal.size,
                            suppressedCount = backendResult.unchangedSuppressedCount,
                            sourceMode = "RAILY_BACKEND",
                            syncedAtMillis = now
                        )
                    )
                    backendResult.bundle
                } else {
                    val raw = LiveEditorialFetcher.fetchLiveEditorialBundleJson()
                    val parsed = LiveEditorialFetcher.parseLiveEditorialBundle(raw)
                    dao.upsertApiCache(ApiCacheEntity("LIVE_EDITORIAL_V2", raw, now))
                    val cal = java.util.Calendar.getInstance(java.util.TimeZone.getTimeZone("Asia/Jakarta"))
                    val hr = cal.get(java.util.Calendar.HOUR_OF_DAY)
                    val cycle = when {
                        hr in 6..13 -> "06:00 WIB"
                        hr in 14..21 -> "14:00 WIB"
                        else -> "22:00 WIB"
                    }
                    val dateStr = java.text.SimpleDateFormat("d MMM yyyy", java.util.Locale.forLanguageTag("id-ID")).apply {
                        timeZone = java.util.TimeZone.getTimeZone("Asia/Jakarta")
                    }.format(java.util.Date(now))
                    dao.upsertEditionHistory(
                        EditionHistoryEntity(
                            editionId = "open_${dateStr.replace(' ', '_')}_${cycle.take(2)}",
                            dateLabel = dateStr,
                            cycleLabel = cycle,
                            articleCount = parsed.general.size + parsed.personal.size,
                            suppressedCount = 0,
                            sourceMode = "DIRECT_OPEN_SOURCE",
                            syncedAtMillis = now
                        )
                    )
                    parsed
                }
            }
        }
        val gdeltJob = async {
            runCatching {
                val raw = OpenSourceApiClient.fetchGdeltDocBundleJson()
                val enArticles = OpenSourceApiClient.parseGdeltDocBundle(raw)
                val idArticles = OpenSourceApiClient.parseGdeltIndonesianBundle(raw)
                dao.upsertApiCache(ApiCacheEntity(FeedSourceId.GDELT_NEWS.name, raw, now))
                enArticles to idArticles
            }
        }
        val fxJob = async {
            runCatching {
                val raw = OpenSourceApiClient.fetchFrankfurterBundleJson()
                val parsed = OpenSourceApiClient.parseFrankfurterBundle(raw)
                dao.upsertApiCache(ApiCacheEntity(FeedSourceId.FRANKFURTER_FX.name, raw, now))
                parsed
            }
        }
        val wbJob = async {
            runCatching {
                val raw = OpenSourceApiClient.fetchWorldBankBundleJson()
                val parsed = OpenSourceApiClient.parseWorldBankBundle(raw)
                dao.upsertApiCache(ApiCacheEntity(FeedSourceId.WORLD_BANK.name, raw, now))
                parsed
            }
        }
        val usgsJob = async {
            runCatching {
                val raw = OpenSourceApiClient.fetchUsgsBundleJson()
                val parsed = OpenSourceApiClient.parseUsgsBundle(raw)
                dao.upsertApiCache(ApiCacheEntity(FeedSourceId.USGS_QUAKES.name, raw, now))
                parsed
            }
        }
        val wikiJob = async {
            runCatching {
                val raw = OpenSourceApiClient.fetchWikimediaTodayJson()
                val parsed = OpenSourceApiClient.parseWikimediaToday(raw)
                dao.upsertApiCache(ApiCacheEntity(FeedSourceId.WIKIMEDIA.name, raw, now))
                parsed
            }
        }

        v2Job.await()
        val liveEditorialRes = liveEditorialJob.await()
        val gdeltRes = gdeltJob.await()
        val fxRes = fxJob.await()
        val wbRes = wbJob.await()
        val usgsRes = usgsJob.await()
        val wikiRes = wikiJob.await()

        val base = _openSourceBundle.value
        val nextStates = base.feedStates.toMutableMap()

        val (nextLiveGeneral, nextLivePersonal, nextLiveFetchedAt) = liveEditorialRes.fold(
            onSuccess = { live ->
                nextStates[FeedSourceId.LIVE_EDITORIAL] = FeedState(FeedSourceId.LIVE_EDITORIAL, FeedStatus.LIVE, now)
                Triple(live.general, live.personal, now)
            },
            onFailure = { err ->
                val hasCache = base.liveGeneralArticles.isNotEmpty() || base.livePersonalArticles.isNotEmpty()
                nextStates[FeedSourceId.LIVE_EDITORIAL] = FeedState(
                    FeedSourceId.LIVE_EDITORIAL,
                    if (hasCache) FeedStatus.CACHED else FeedStatus.ERROR,
                    nextStates[FeedSourceId.LIVE_EDITORIAL]?.lastUpdatedMillis,
                    err.message
                )
                Triple(base.liveGeneralArticles, base.livePersonalArticles, base.liveEditionFetchedAtMillis)
            }
        )

        val (nextGdeltEn, nextGdeltId) = gdeltRes.fold(
            onSuccess = {
                nextStates[FeedSourceId.GDELT_NEWS] = FeedState(FeedSourceId.GDELT_NEWS, FeedStatus.LIVE, now)
                it
            },
            onFailure = { err ->
                nextStates[FeedSourceId.GDELT_NEWS] = FeedState(
                    FeedSourceId.GDELT_NEWS,
                    if (base.gdeltArticles.isNotEmpty() || base.gdeltArticlesId.isNotEmpty()) FeedStatus.CACHED else FeedStatus.ERROR,
                    nextStates[FeedSourceId.GDELT_NEWS]?.lastUpdatedMillis,
                    err.message
                )
                base.gdeltArticles to base.gdeltArticlesId
            }
        )

        val nextFx = fxRes.fold(
            onSuccess = {
                nextStates[FeedSourceId.FRANKFURTER_FX] = FeedState(FeedSourceId.FRANKFURTER_FX, FeedStatus.LIVE, now)
                it
            },
            onFailure = { err ->
                nextStates[FeedSourceId.FRANKFURTER_FX] = FeedState(
                    FeedSourceId.FRANKFURTER_FX,
                    if (base.fx != null) FeedStatus.CACHED else FeedStatus.ERROR,
                    nextStates[FeedSourceId.FRANKFURTER_FX]?.lastUpdatedMillis,
                    err.message
                )
                base.fx
            }
        )

        val (nextWbSeries, nextWbPeers) = wbRes.fold(
            onSuccess = {
                nextStates[FeedSourceId.WORLD_BANK] = FeedState(FeedSourceId.WORLD_BANK, FeedStatus.LIVE, now)
                it
            },
            onFailure = { err ->
                nextStates[FeedSourceId.WORLD_BANK] = FeedState(
                    FeedSourceId.WORLD_BANK,
                    if (base.worldBankSeries.isNotEmpty()) FeedStatus.CACHED else FeedStatus.ERROR,
                    nextStates[FeedSourceId.WORLD_BANK]?.lastUpdatedMillis,
                    err.message
                )
                base.worldBankSeries to base.worldBankPeerLabels
            }
        )

        val nextQuakes = usgsRes.fold(
            onSuccess = {
                nextStates[FeedSourceId.USGS_QUAKES] = FeedState(FeedSourceId.USGS_QUAKES, FeedStatus.LIVE, now)
                it
            },
            onFailure = { err ->
                nextStates[FeedSourceId.USGS_QUAKES] = FeedState(
                    FeedSourceId.USGS_QUAKES,
                    if (base.earthquakes.isNotEmpty()) FeedStatus.CACHED else FeedStatus.ERROR,
                    nextStates[FeedSourceId.USGS_QUAKES]?.lastUpdatedMillis,
                    err.message
                )
                base.earthquakes
            }
        )

        val (nextWikiDate, nextWikiEvents) = wikiRes.fold(
            onSuccess = {
                nextStates[FeedSourceId.WIKIMEDIA] = FeedState(FeedSourceId.WIKIMEDIA, FeedStatus.LIVE, now)
                it
            },
            onFailure = { err ->
                nextStates[FeedSourceId.WIKIMEDIA] = FeedState(
                    FeedSourceId.WIKIMEDIA,
                    if (base.wikiEvents.isNotEmpty()) FeedStatus.CACHED else FeedStatus.ERROR,
                    nextStates[FeedSourceId.WIKIMEDIA]?.lastUpdatedMillis,
                    err.message
                )
                base.wikiDateLabel to base.wikiEvents
            }
        )

        _openSourceBundle.value = OpenSourceBundle(
            liveGeneralArticles = nextLiveGeneral,
            livePersonalArticles = nextLivePersonal,
            liveEditionFetchedAtMillis = nextLiveFetchedAt,
            gdeltArticles = nextGdeltEn,
            gdeltArticlesId = nextGdeltId,
            fx = nextFx,
            worldBankSeries = nextWbSeries,
            worldBankPeerLabels = nextWbPeers,
            earthquakes = nextQuakes,
            weatherCities = emptyList(),
            wikiEvents = nextWikiEvents,
            wikiDateLabel = nextWikiDate,
            feedStates = nextStates
        )
    }

    /**
     * ReadYou-style offline-first article reader extraction backed by Readability4J + Room cache.
     */
    suspend fun loadReaderArticle(article: LiveNewsArticle): Result<ExtractedReaderArticle> {
        val cacheKey = "READER_${article.url.hashCode()}"
        dao.getApiCache(cacheKey)?.let { cached ->
            val restored = runCatching { ArticleReaderExtractor.deserializeFromJson(cached.rawJson) }.getOrNull()
            if (restored != null) {
                return Result.success(restored)
            }
        }
        return runCatching {
            val extracted = ArticleReaderExtractor.fetchAndExtract(article)
            dao.upsertApiCache(
                ApiCacheEntity(
                    sourceKey = cacheKey,
                    rawJson = ArticleReaderExtractor.serializeToJson(extracted),
                    fetchedAtMillis = System.currentTimeMillis()
                )
            )
            extracted
        }
    }

    suspend fun searchOpenLibrary(query: String): Result<List<LiveOpenLibraryBook>> {
        return runCatching { OpenSourceApiClient.searchOpenLibrary(query) }
    }

    suspend fun toggleSavedQuestion(questionId: Int, currentlySaved: Boolean) {
        if (currentlySaved) dao.deleteSavedQuestion(questionId)
        else dao.saveQuestion(SavedQuestionEntity(questionId = questionId))
    }

    suspend fun toggleSavedBook(bookId: String, currentlySaved: Boolean) {
        if (currentlySaved) dao.deleteSavedBook(bookId)
        else dao.saveBook(SavedBookEntity(bookId = bookId))
    }

    suspend fun updateAlertRule(rule: AlertRuleConfig) {
        dao.upsertAlertRule(
            AlertRuleEntity(
                domainName = rule.domain.name,
                enabled = rule.enabled,
                absoluteThresholdPct = rule.absoluteThresholdPct,
                historicalZScoreThreshold = rule.historicalZScoreThreshold,
                minPersistenceDays = rule.minPersistenceDays,
                minSeverityName = rule.minSeverity.name,
                includeIndonesia = rule.includeIndonesia,
                includeInternational = rule.includeInternational,
                minConfidencePct = rule.minConfidencePct
            )
        )
    }

    suspend fun resetAlertRules() {
        dao.clearAlertRules()
    }

    suspend fun setInterestEnabled(topicId: String, enabled: Boolean) {
        dao.upsertInterestPref(InterestPrefEntity(topicId = topicId, enabled = enabled))
    }

    suspend fun setUserPref(key: String, value: String) {
        dao.upsertUserPref(UserPrefEntity(prefKey = key, prefValue = value))
    }

    suspend fun saveResearchNote(itemId: String, noteText: String, linkedItemIds: List<String>) {
        val cleaned = noteText.trim()
        if (cleaned.isBlank() && linkedItemIds.isEmpty()) {
            dao.deleteResearchNote(itemId)
        } else {
            dao.upsertResearchNote(
                ResearchNoteEntity(
                    itemId = itemId,
                    noteText = cleaned,
                    linkedItemIdsCsv = linkedItemIds.distinct().joinToString(","),
                    updatedAtMillis = System.currentTimeMillis()
                )
            )
        }
    }
}
