package com.example.data.remote

import com.example.domain.DataPoint
import com.example.domain.EditorialArticle
import com.example.domain.HistoricalEra
import com.example.domain.ObservationSeries

enum class FeedSourceId(val label: String, val provider: String, val license: String, val baseUrl: String) {
    LIVE_EDITORIAL(
        label = "Berita",
        provider = "Global Voices, The Conversation, Federal Register, Congress.gov, Wikinews, Wikipedia",
        license = "Arsip Berita & Dokumen Resmi",
        baseUrl = "https://www.federalregister.gov"
    ),
    GDELT_NEWS(
        label = "Berita Global",
        provider = "Indeks Berita Global",
        license = "Pembaruan Berkala",
        baseUrl = "https://api.gdeltproject.org"
    ),
    FRANKFURTER_FX(
        label = "Kurs (ECB)",
        provider = "Kurs Referensi Bank Sentral Eropa",
        license = "Data Kurs Harian",
        baseUrl = "https://api.frankfurter.app"
    ),
    WORLD_BANK(
        label = "Bank Dunia",
        provider = "Indikator Ekonomi Bank Dunia",
        license = "Data Statistik Resmi",
        baseUrl = "https://api.worldbank.org/v2"
    ),
    USGS_QUAKES(
        label = "Seismik USGS",
        provider = "Pemantauan Gempa Bumi USGS",
        license = "Data Resmi",
        baseUrl = "https://earthquake.usgs.gov"
    ),
    WIKIMEDIA(
        label = "Sejarah",
        provider = "Almanak Sejarah Harian",
        license = "Ensiklopedia Sejarah",
        baseUrl = "https://api.wikimedia.org"
    ),
    OPEN_LIBRARY(
        label = "Katalog Buku",
        provider = "Arsip Katalog Buku Internasional",
        license = "Katalog Bibliografi",
        baseUrl = "https://openlibrary.org"
    ),
    OPEN_METEO_WEATHER(
        label = "Arsip",
        provider = "Tidak Aktif",
        license = "Nonaktif",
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
