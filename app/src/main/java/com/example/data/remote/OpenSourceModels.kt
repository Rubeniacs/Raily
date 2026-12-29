package com.example.data.remote

import com.example.domain.DataPoint
import com.example.domain.EditorialArticle
import com.example.domain.HistoricalEra
import com.example.domain.ObservationSeries

enum class FeedSourceId(val label: String, val provider: String, val license: String, val baseUrl: String) {
    LIVE_EDITORIAL(
        label = "Open News",
        provider = "Open-Source News Wires (GDELT DOC 2.0, Global Voices CC-BY, Wikinews, Federal Register, Congress.gov, The Conversation CC-BY-ND, Wikimedia)",
        license = "Open Data · CC-BY · Public Domain · No key",
        baseUrl = "https://api.gdeltproject.org"
    ),
    GDELT_NEWS(
        label = "GDELT 2.0",
        provider = "GDELT Project DOC 2.0 Global News API",
        license = "Open Data · No key",
        baseUrl = "https://api.gdeltproject.org"
    ),
    FRANKFURTER_FX(
        label = "FX (ECB)",
        provider = "Frankfurter API (ECB reference rates)",
        license = "Open source · MIT",
        baseUrl = "https://api.frankfurter.app"
    ),
    WORLD_BANK(
        label = "World Bank",
        provider = "World Bank Open Data API v2",
        license = "CC-BY 4.0",
        baseUrl = "https://api.worldbank.org/v2"
    ),
    USGS_QUAKES(
        label = "USGS Quakes",
        provider = "USGS Earthquake Hazards GeoJSON",
        license = "Public Domain",
        baseUrl = "https://earthquake.usgs.gov"
    ),
    WIKIMEDIA(
        label = "Wikimedia",
        provider = "Wikimedia On This Day API",
        license = "CC-BY-SA 4.0",
        baseUrl = "https://api.wikimedia.org"
    ),
    OPEN_LIBRARY(
        label = "Open Library",
        provider = "Internet Archive Open Library API",
        license = "Open Data",
        baseUrl = "https://openlibrary.org"
    ),
    OPEN_METEO_WEATHER(
        label = "Open-Meteo",
        provider = "Open-Meteo Global Weather API",
        license = "CC-BY 4.0 · No key",
        baseUrl = "https://api.open-meteo.com"
    )
}

enum class FeedStatus {
    IDLE,
    LOADING,
    LIVE,
    CACHED,
    ERROR
}

data class FeedState(
    val id: FeedSourceId,
    val status: FeedStatus = FeedStatus.IDLE,
    val lastUpdatedMillis: Long? = null,
    val message: String? = null
)

data class LiveNewsArticle(
    val id: String,
    val title: String,
    val url: String,
    val domain: String,
    val seenDateDisplay: String,
    val seenDateRaw: String,
    val imageUrl: String?,
    val sourceCountry: String,
    val language: String,
    val isIndonesia: Boolean
)

data class ExtractedReaderArticle(
    val url: String,
    val title: String,
    val byline: String?,
    val domain: String,
    val imageUrl: String?,
    val markdownContent: String,
    val estimatedReadMinutes: Int,
    val isFromCache: Boolean = false
)

data class LiveFxData(
    val date: String,
    val usdToIdr: Double,
    val peerRatesPerUsd: Map<String, Double>,
    val idr30DayPoints: List<DataPoint>,
    val idrWeeklyChangePct: Double?,
    val idrLatestChangePct: Double?
)

data class LiveEarthquake(
    val id: String,
    val magnitude: Double,
    val place: String,
    val timeMillis: Long,
    val depthKm: Double,
    val isIndonesia: Boolean,
    val url: String
)

data class LiveCityWeather(
    val city: String,
    val country: String,
    val isIndonesia: Boolean,
    val tempCelsius: Double,
    val humidityPct: Int,
    val windKmh: Double,
    val weatherCode: Int,
    val conditionLabel: String,
    val isDay: Boolean,
    val observationTime: String
)

data class LiveWikiHistoryItem(
    val year: String,
    val text: String,
    val title: String,
    val extract: String,
    val url: String,
    val era: HistoricalEra
)

data class LiveOpenLibraryBook(
    val key: String,
    val title: String,
    val author: String,
    val firstPublishYear: String,
    val publisher: String,
    val coverUrl: String?,
    val openLibraryUrl: String
)

data class OpenSourceBundle(
    val liveGeneralArticles: List<EditorialArticle> = emptyList(),
    val livePersonalArticles: List<EditorialArticle> = emptyList(),
    val liveEditionFetchedAtMillis: Long? = null,
    val gdeltArticles: List<LiveNewsArticle> = emptyList(),
    val gdeltArticlesId: List<LiveNewsArticle> = emptyList(),
    val fx: LiveFxData? = null,
    val worldBankSeries: Map<Int, ObservationSeries> = emptyMap(),
    val worldBankPeerLabels: Map<Int, String> = emptyMap(),
    val earthquakes: List<LiveEarthquake> = emptyList(),
    val weatherCities: List<LiveCityWeather> = emptyList(),
    val wikiEvents: List<LiveWikiHistoryItem> = emptyList(),
    val wikiDateLabel: String? = null,
    val feedStates: Map<FeedSourceId, FeedState> = FeedSourceId.entries.associateWith { FeedState(it) }
)
