package com.example.data.remote

import com.example.domain.DataPoint
import com.example.domain.HistoricalEra
import com.example.domain.ObservationSeries
import com.example.domain.ObservationStatus
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONArray
import org.json.JSONObject
import java.net.URLEncoder
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import java.util.concurrent.TimeUnit

/**
 * Fetches real, open-source, no-API-key data feeds using OkHttp and org.json.
 * Every parser handles missing/null fields defensively and preserves source attribution.
 */
object OpenSourceApiClient {

    private val client: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(10, TimeUnit.SECONDS)
        .readTimeout(15, TimeUnit.SECONDS)
        .callTimeout(20, TimeUnit.SECONDS)
        .build()

    private const val USER_AGENT = "RailyAndroid/1.0 (Open-Source Monitoring Reader)"

    private fun getRaw(url: String): String {
        val req = Request.Builder()
            .url(url)
            .header("User-Agent", USER_AGENT)
            .header("Accept", "application/json")
            .build()
        client.newCall(req).execute().use { resp ->
            if (!resp.isSuccessful) {
                throw IllegalStateException("HTTP ${resp.code} from $url")
            }
            return resp.body?.string() ?: throw IllegalStateException("Empty body from $url")
        }
    }

    // ==================== 0. GDELT PROJECT DOC 2.0 (BILINGUAL ID & EN LIVE NEWS) ====================

    suspend fun fetchGdeltDocBundleJson(): String = withContext(Dispatchers.IO) {
        coroutineScope {
            // Bahasa Indonesia live news (ekonomi, politik, kebijakan, dunia, teknologi — tanpa cuaca)
            val idLangUrl =
                "https://api.gdeltproject.org/api/v2/doc/doc?query=(ekonomi%20OR%20rupiah%20OR%20pemerintah%20OR%20kebijakan%20OR%20teknologi%20OR%20dunia)%20sourcelang:indonesian&mode=ArtList&maxrecords=12&sort=DateDesc&format=json"
            // English Indonesia & ASEAN news
            val enIdnUrl =
                "https://api.gdeltproject.org/api/v2/doc/doc?query=(Indonesia%20OR%20Jakarta%20OR%20rupiah%20OR%20ASEAN)%20sourcelang:eng&mode=ArtList&maxrecords=8&sort=DateDesc&format=json"
            // English Global macro, geopolitics, policy & tech news
            val enGlobalUrl =
                "https://api.gdeltproject.org/api/v2/doc/doc?query=(economy%20OR%20geopolitics%20OR%20%22central%20bank%22%20OR%20technology%20OR%20election)%20sourcelang:eng&mode=ArtList&maxrecords=8&sort=DateDesc&format=json"

            val idLangJob = async { runCatching { JSONObject(getRaw(idLangUrl)) }.getOrNull() }
            val enIdnJob = async { runCatching { JSONObject(getRaw(enIdnUrl)) }.getOrNull() }
            val enGlobalJob = async { runCatching { JSONObject(getRaw(enGlobalUrl)) }.getOrNull() }

            val idLangObj = idLangJob.await()
            val enIdnObj = enIdnJob.await()
            val enGlobalObj = enGlobalJob.await()
            if (idLangObj == null && enIdnObj == null && enGlobalObj == null) {
                throw IllegalStateException("Unable to reach GDELT DOC 2.0 API")
            }

            JSONObject()
                .put("id_lang", idLangObj ?: JSONObject().put("articles", JSONArray()))
                .put("idn", enIdnObj ?: JSONObject().put("articles", JSONArray()))
                .put("global", enGlobalObj ?: JSONObject().put("articles", JSONArray()))
                .toString()
        }
    }

    fun parseGdeltDocBundle(rawJson: String): List<LiveNewsArticle> {
        val root = JSONObject(rawJson)
        val idnList = parseGdeltArray(root.optJSONObject("idn")?.optJSONArray("articles"), isIndonesia = true)
        val globalList = parseGdeltArray(root.optJSONObject("global")?.optJSONArray("articles"), isIndonesia = false)

        return interleaveAndDeduplicate(idnList, globalList, limit = 14)
    }

    fun parseGdeltIndonesianBundle(rawJson: String): List<LiveNewsArticle> {
        val root = JSONObject(rawJson)
        val idLangList = parseGdeltArray(root.optJSONObject("id_lang")?.optJSONArray("articles"), isIndonesia = true)
        return interleaveAndDeduplicate(idLangList, emptyList(), limit = 12)
    }

    private fun interleaveAndDeduplicate(
        first: List<LiveNewsArticle>,
        second: List<LiveNewsArticle>,
        limit: Int
    ): List<LiveNewsArticle> {
        val seenUrls = mutableSetOf<String>()
        val seenTitles = mutableSetOf<String>()
        val combined = mutableListOf<LiveNewsArticle>()
        val maxLen = maxOf(first.size, second.size)

        for (i in 0 until maxLen) {
            listOfNotNull(first.getOrNull(i), second.getOrNull(i)).forEach { item ->
                val normTitle = item.title.lowercase(Locale.US).replace(Regex("[^a-z0-9]"), "").take(48)
                if (seenUrls.add(item.url) && seenTitles.add(normTitle)) {
                    combined.add(item)
                }
            }
        }
        return combined.take(limit)
    }

    private fun parseGdeltArray(arr: JSONArray?, isIndonesia: Boolean): List<LiveNewsArticle> {
        if (arr == null) return emptyList()
        val items = mutableListOf<LiveNewsArticle>()
        for (i in 0 until arr.length()) {
            val obj = arr.optJSONObject(i) ?: continue
            val url = obj.optString("url", "").trim()
            val title = obj.optString("title", "").trim()
            if (url.isBlank() || title.length < 12) continue

            val domain = obj.optString("domain", "").trim().ifBlank {
                url.substringAfter("://").substringBefore("/").removePrefix("www.")
            }
            val rawDate = obj.optString("seendate", "").trim()
            val rawImage = obj.optString("socialimage", "").trim()
            val validImage = rawImage.takeIf { it.startsWith("https://") }
            val country = obj.optString("sourcecountry", if (isIndonesia) "Indonesia" else "International").trim()
            val lang = obj.optString("language", "English").trim()

            items.add(
                LiveNewsArticle(
                    id = "gdelt_${url.hashCode()}",
                    title = title,
                    url = url,
                    domain = domain,
                    seenDateDisplay = formatGdeltSeenDate(rawDate),
                    seenDateRaw = rawDate,
                    imageUrl = validImage,
                    sourceCountry = country,
                    language = lang,
                    isIndonesia = isIndonesia || country.equals("Indonesia", ignoreCase = true)
                )
            )
        }
        return items
    }

    private fun formatGdeltSeenDate(raw: String): String {
        // Expected format: YYYYMMDDTHHMMSSZ (e.g., 20261228T083000Z)
        if (raw.length < 15) return "Just in"
        return runCatching {
            val parser = SimpleDateFormat("yyyyMMdd'T'HHmmss'Z'", Locale.US).apply {
                timeZone = TimeZone.getTimeZone("UTC")
            }
            val parsed = parser.parse(raw) ?: return "Just in"
            val out = SimpleDateFormat("d MMM · HH:mm 'UTC'", Locale.US).apply {
                timeZone = TimeZone.getTimeZone("UTC")
            }
            out.format(parsed)
        }.getOrDefault("Just in")
    }

    // ==================== 1. FRANKFURTER (ECB FX RATES) ====================

    suspend fun fetchFrankfurterBundleJson(): String = withContext(Dispatchers.IO) {
        val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.US).apply {
            timeZone = TimeZone.getTimeZone("UTC")
        }
        val cal = Calendar.getInstance(TimeZone.getTimeZone("UTC"))
        val endStr = sdf.format(cal.time)
        cal.add(Calendar.DAY_OF_YEAR, -35)
        val startStr = sdf.format(cal.time)

        val latestJson = getRaw("https://api.frankfurter.app/latest?from=USD&to=IDR,SGD,MYR,THB,PHP,CNY,EUR,JPY")
        val seriesJson = getRaw("https://api.frankfurter.app/$startStr..$endStr?from=USD&to=IDR")
        JSONObject()
            .put("latest", JSONObject(latestJson))
            .put("series", JSONObject(seriesJson))
            .toString()
    }

    fun parseFrankfurterBundle(rawJson: String): LiveFxData {
        val root = JSONObject(rawJson)
        val latestObj = root.getJSONObject("latest")
        val date = latestObj.optString("date", "")
        val ratesObj = latestObj.getJSONObject("rates")
        val peers = linkedMapOf<String, Double>()
        listOf("IDR", "SGD", "MYR", "THB", "PHP", "CNY", "EUR", "JPY").forEach { code ->
            if (ratesObj.has(code) && !ratesObj.isNull(code)) {
                peers[code] = ratesObj.getDouble(code)
            }
        }
        val usdToIdr = peers["IDR"] ?: throw IllegalStateException("IDR rate missing")

        val seriesObj = root.getJSONObject("series")
        val tsRates = seriesObj.getJSONObject("rates")
        val sortedDates = mutableListOf<String>()
        val keys = tsRates.keys()
        while (keys.hasNext()) sortedDates.add(keys.next())
        sortedDates.sort()

        val points = sortedDates.mapNotNull { d ->
            val dayObj = tsRates.optJSONObject(d) ?: return@mapNotNull null
            if (!dayObj.has("IDR") || dayObj.isNull("IDR")) return@mapNotNull null
            val shortLabel = if (d.length >= 10) "${d.substring(8, 10)}/${d.substring(5, 7)}" else d
            DataPoint(label = shortLabel, value = dayObj.getDouble("IDR"), note = "ECB daily ref ($d)")
        }.takeLast(14)

        val latestMovePct = if (points.size >= 2) {
            val prev = points[points.lastIndex - 1].value
            val curr = points.last().value
            if (prev > 0) ((curr - prev) / prev) * 100.0 else null
        } else null

        val weeklyMovePct = if (points.size >= 6) {
            val prevWk = points[points.lastIndex - 5].value
            val curr = points.last().value
            if (prevWk > 0) ((curr - prevWk) / prevWk) * 100.0 else null
        } else null

        return LiveFxData(
            date = date,
            usdToIdr = usdToIdr,
            peerRatesPerUsd = peers,
            idr30DayPoints = points,
            idrWeeklyChangePct = weeklyMovePct,
            idrLatestChangePct = latestMovePct
        )
    }

    // ==================== 2. WORLD BANK OPEN DATA v2 ====================

    private data class WbSpec(
        val questionId: Int,
        val country: String,
        val indicator: String,
        val title: String,
        val unit: String,
        val baselineLabel: String,
        val interpretationHint: String,
        val peerCountry: String? = null,
        val peerPrefix: String? = null
    )

    private val wbSpecs = listOf(
        WbSpec(
            questionId = 27,
            country = "IDN",
            indicator = "FP.CPI.TOTL.ZG",
            title = "Indonesia CPI Inflation (Annual)",
            unit = "% YoY",
            baselineLabel = "World Bank WDI annual consumer price series",
            interpretationHint = "Tracks headline annual consumer price inflation from official national accounts compiled by World Bank.",
            peerCountry = "WLD",
            peerPrefix = "World median"
        ),
        WbSpec(
            questionId = 31,
            country = "IDN",
            indicator = "FI.RES.TOTL.CD",
            title = "Indonesia Total FX Reserves (incl. gold)",
            unit = "USD bn",
            baselineLabel = "IMF / World Bank international reserve stock",
            interpretationHint = "Measured in USD billions; pair with import-cover months when evaluating external buffers."
        ),
        WbSpec(
            questionId = 39,
            country = "IDN",
            indicator = "NY.GDP.MKTP.KD.ZG",
            title = "Indonesia Real GDP Growth (Annual)",
            unit = "% YoY",
            baselineLabel = "World Bank WDI annual real GDP series",
            interpretationHint = "Annual official series complements quarterly BPS releases (5.47% in Q3 2026 checked snapshot).",
            peerCountry = "WLD",
            peerPrefix = "World"
        ),
        WbSpec(
            questionId = 41,
            country = "IDN",
            indicator = "GC.DOD.TOTL.GD.ZS",
            title = "Central Gov't Debt (% of GDP)",
            unit = "% of GDP",
            baselineLabel = "Statutory ceiling: 60.0% of GDP (State Finance Law)",
            interpretationHint = "World Bank series may lag the latest Ministry of Finance monthly disclosure (40.30% Sep 2026 snapshot)."
        ),
        WbSpec(
            questionId = 44,
            country = "IDN",
            indicator = "BN.CAB.XOKA.GD.ZS",
            title = "Current Account Balance (% of GDP)",
            unit = "% of GDP",
            baselineLabel = "Zero line separates surplus (+) vs deficit (−)",
            interpretationHint = "Positive values reflect net external surplus; negative values reflect net external borrowing needs."
        ),
        WbSpec(
            questionId = 46,
            country = "IDN",
            indicator = "SL.UEM.TOTL.ZS",
            title = "Unemployment (% of Labor Force)",
            unit = "%",
            baselineLabel = "ILO-modeled national estimate (World Bank)",
            interpretationHint = "Headline rate does not capture informal-sector share; pair with BPS Sakernas formal/informal split."
        ),
        WbSpec(
            questionId = 47,
            country = "IDN",
            indicator = "SI.POV.GINI",
            title = "Income Inequality (Gini Index)",
            unit = "index",
            baselineLabel = "0 = perfect equality · 100 = max inequality",
            interpretationHint = "World Bank consumption-based Gini; methodology differs slightly from BPS domestic Susenas releases."
        )
    )

    suspend fun fetchWorldBankBundleJson(): String = withContext(Dispatchers.IO) {
        val pairs = coroutineScope {
            wbSpecs.flatMap { spec ->
                buildList {
                    add(async {
                        runCatching {
                            val url = "https://api.worldbank.org/v2/country/${spec.country}/indicator/${spec.indicator}?format=json&per_page=10"
                            "q${spec.questionId}_main" to JSONArray(getRaw(url))
                        }.getOrNull()
                    })
                    if (spec.peerCountry != null) {
                        add(async {
                            runCatching {
                                val peerUrl = "https://api.worldbank.org/v2/country/${spec.peerCountry}/indicator/${spec.indicator}?format=json&per_page=5"
                                "q${spec.questionId}_peer" to JSONArray(getRaw(peerUrl))
                            }.getOrNull()
                        })
                    }
                }
            }.awaitAll().filterNotNull()
        }
        val out = JSONObject()
        pairs.forEach { (k, v) -> out.put(k, v) }
        out.toString()
    }

    fun parseWorldBankBundle(rawJson: String): Pair<Map<Int, ObservationSeries>, Map<Int, String>> {
        val root = JSONObject(rawJson)
        val seriesMap = mutableMapOf<Int, ObservationSeries>()
        val peerMap = mutableMapOf<Int, String>()

        wbSpecs.forEach { spec ->
            val arr = root.optJSONArray("q${spec.questionId}_main") ?: return@forEach
            if (arr.length() < 2) return@forEach
            val meta = arr.optJSONObject(0)
            val updated = meta?.optString("lastupdated", "Latest") ?: "Latest"
            val rows = arr.optJSONArray(1) ?: return@forEach

            val rawPts = mutableListOf<DataPoint>()
            for (i in 0 until rows.length()) {
                val row = rows.optJSONObject(i) ?: continue
                if (row.isNull("value")) continue
                val yr = row.optString("date", "")
                val rawVal = row.optDouble("value", Double.NaN)
                if (rawVal.isNaN() || yr.isBlank()) continue
                val scaledVal = if (spec.unit == "USD bn") rawVal / 1_000_000_000.0 else rawVal
                rawPts.add(DataPoint(label = yr, value = scaledVal, note = "World Bank ($yr)"))
            }
            if (rawPts.isEmpty()) return@forEach
            val points = rawPts.sortedBy { it.label }.takeLast(6)
            val latest = points.last()
            val prev = if (points.size >= 2) points[points.lastIndex - 1] else null

            val peerArr = root.optJSONArray("q${spec.questionId}_peer")
            val peerNote = if (peerArr != null && peerArr.length() >= 2) {
                val pRows = peerArr.optJSONArray(1)
                var found: String? = null
                if (pRows != null) {
                    for (i in 0 until pRows.length()) {
                        val pr = pRows.optJSONObject(i) ?: continue
                        if (!pr.isNull("value")) {
                            found = "${spec.peerPrefix ?: spec.peerCountry}: ${formatWb(pr.getDouble("value"), spec.unit)} (${pr.optString("date")})"
                            break
                        }
                    }
                }
                found
            } else null

            if (peerNote != null) peerMap[spec.questionId] = peerNote

            seriesMap[spec.questionId] = ObservationSeries(
                title = spec.title,
                unit = spec.unit,
                referencePeriod = "${points.first().label} – ${latest.label}",
                publicationDate = "WB updated $updated",
                source = "World Bank Open Data (${spec.indicator})",
                status = ObservationStatus.OFFICIAL,
                currentValueDisplay = formatWb(latest.value, spec.unit),
                previousValueDisplay = prev?.let { "${formatWb(it.value, spec.unit)} (${it.label})" } ?: "—",
                baselineLabel = peerNote ?: spec.baselineLabel,
                interpretation = spec.interpretationHint,
                methodology = "Official annual series fetched live from api.worldbank.org/v2 (CC-BY 4.0).",
                points = points
            )
        }

        return seriesMap to peerMap
    }

    private fun formatWb(value: Double, unit: String): String {
        return when (unit) {
            "USD bn" -> String.format("$%.1fB", value)
            "index" -> String.format("%.1f", value)
            else -> String.format("%.2f%%", value)
        }
    }

    // ==================== 3. USGS EARTHQUAKES (PUBLIC DOMAIN) ====================

    suspend fun fetchUsgsBundleJson(): String = withContext(Dispatchers.IO) {
        val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.US).apply {
            timeZone = TimeZone.getTimeZone("UTC")
        }
        val cal = Calendar.getInstance(TimeZone.getTimeZone("UTC"))
        cal.add(Calendar.DAY_OF_YEAR, -10)
        val start = sdf.format(cal.time)

        val idnUrl = "https://earthquake.usgs.gov/fdsnws/event/1/query?format=geojson&starttime=$start&minmagnitude=4.5&minlatitude=-12&maxlatitude=7&minlongitude=94&maxlongitude=142&orderby=time&limit=8"
        val globalUrl = "https://earthquake.usgs.gov/fdsnws/event/1/query?format=geojson&starttime=$start&minmagnitude=6.0&orderby=time&limit=6"

        JSONObject()
            .put("idn", JSONObject(getRaw(idnUrl)))
            .put("global", JSONObject(getRaw(globalUrl)))
            .toString()
    }

    fun parseUsgsBundle(rawJson: String): List<LiveEarthquake> {
        val root = JSONObject(rawJson)
        val result = mutableListOf<LiveEarthquake>()
        val seenIds = mutableSetOf<String>()

        fun appendFeatures(obj: JSONObject?, isIndonesia: Boolean) {
            val features = obj?.optJSONArray("features") ?: return
            for (i in 0 until features.length()) {
                val f = features.optJSONObject(i) ?: continue
                val id = f.optString("id", "")
                if (id.isBlank() || !seenIds.add(id)) continue
                val props = f.optJSONObject("properties") ?: continue
                val geom = f.optJSONObject("geometry")
                val coords = geom?.optJSONArray("coordinates")
                val depth = if (coords != null && coords.length() >= 3) coords.optDouble(2, 0.0) else 0.0
                val mag = props.optDouble("mag", 0.0)
                if (mag <= 0.0) continue
                result.add(
                    LiveEarthquake(
                        id = id,
                        magnitude = mag,
                        place = props.optString("place", "Unknown region"),
                        timeMillis = props.optLong("time", System.currentTimeMillis()),
                        depthKm = depth,
                        isIndonesia = isIndonesia,
                        url = props.optString("url", "https://earthquake.usgs.gov")
                    )
                )
            }
        }

        appendFeatures(root.optJSONObject("idn"), isIndonesia = true)
        appendFeatures(root.optJSONObject("global"), isIndonesia = false)
        return result.sortedByDescending { it.timeMillis }
    }

    // ==================== 4. WIKIMEDIA ON THIS DAY (CC-BY-SA) ====================

    suspend fun fetchWikimediaTodayJson(): String = withContext(Dispatchers.IO) {
        val cal = Calendar.getInstance()
        val month = String.format(Locale.US, "%02d", cal.get(Calendar.MONTH) + 1)
        val day = String.format(Locale.US, "%02d", cal.get(Calendar.DAY_OF_MONTH))
        val url = "https://api.wikimedia.org/feed/v1/wikipedia/en/onthisday/selected/$month/$day"
        val body = getRaw(url)
        val dateLabel = SimpleDateFormat("d MMMM", Locale.US).format(Date())
        JSONObject()
            .put("dateLabel", dateLabel)
            .put("payload", JSONObject(body))
            .toString()
    }

    fun parseWikimediaToday(rawJson: String): Pair<String, List<LiveWikiHistoryItem>> {
        val root = JSONObject(rawJson)
        val dateLabel = root.optString("dateLabel", "Today")
        val payload = root.optJSONObject("payload") ?: return dateLabel to emptyList()
        val arr = payload.optJSONArray("selected") ?: payload.optJSONArray("events") ?: return dateLabel to emptyList()

        val items = mutableListOf<LiveWikiHistoryItem>()
        for (i in 0 until arr.length()) {
            val ev = arr.optJSONObject(i) ?: continue
            val text = ev.optString("text", "").trim()
            if (text.isBlank()) continue
            val yearInt = ev.optInt("year", 0)
            val yearLabel = if (yearInt < 0) "${-yearInt} BCE" else if (yearInt > 0) "$yearInt" else "—"
            val pages = ev.optJSONArray("pages")
            val firstPage = if (pages != null && pages.length() > 0) pages.optJSONObject(0) else null
            val title = firstPage?.optString("normalizedtitle", firstPage.optString("title", text.take(48))) ?: text.take(48)
            val extract = firstPage?.optString("extract", text) ?: text
            val pageUrl = firstPage?.optJSONObject("content_urls")?.optJSONObject("desktop")?.optString("page", "") ?: ""

            val era = when {
                text.contains("Indonesia", ignoreCase = true) || text.contains("Java", ignoreCase = true) ||
                    text.contains("Jakarta", ignoreCase = true) || text.contains("Sumatra", ignoreCase = true) -> HistoricalEra.INDONESIA
                yearInt in -5000..500 -> HistoricalEra.ANCIENT
                yearInt in 501..1500 -> HistoricalEra.MEDIEVAL
                yearInt in 1501..1800 -> HistoricalEra.EARLY_MODERN
                else -> HistoricalEra.MODERN
            }
            items.add(
                LiveWikiHistoryItem(
                    year = yearLabel,
                    text = text,
                    title = title,
                    extract = extract,
                    url = pageUrl,
                    era = era
                )
            )
        }
        return dateLabel to items.take(10)
    }

    // ==================== 5. OPEN LIBRARY LIVE BOOK SEARCH ====================

    suspend fun searchOpenLibrary(query: String): List<LiveOpenLibraryBook> = withContext(Dispatchers.IO) {
        val trimmed = query.trim()
        if (trimmed.isBlank()) return@withContext emptyList()
        val enc = URLEncoder.encode(trimmed, "UTF-8")
        val url = "https://openlibrary.org/search.json?q=$enc&limit=10&fields=key,title,author_name,first_publish_year,publisher,cover_i"
        val json = JSONObject(getRaw(url))
        val docs = json.optJSONArray("docs") ?: return@withContext emptyList()
        val books = mutableListOf<LiveOpenLibraryBook>()
        for (i in 0 until docs.length()) {
            val d = docs.optJSONObject(i) ?: continue
            val key = d.optString("key", "")
            val title = d.optString("title", "").trim()
            if (key.isBlank() || title.isBlank()) continue
            val authors = d.optJSONArray("author_name")
            val author = if (authors != null && authors.length() > 0) authors.optString(0, "Unknown author") else "Unknown author"
            val year = if (d.has("first_publish_year") && !d.isNull("first_publish_year")) d.optInt("first_publish_year").toString() else "Year N/A"
            val pubs = d.optJSONArray("publisher")
            val pub = if (pubs != null && pubs.length() > 0) pubs.optString(0, "Open Library record") else "Open Library record"
            val coverId = if (d.has("cover_i") && !d.isNull("cover_i")) d.optInt("cover_i", 0) else 0
            val coverUrl = if (coverId > 0) "https://covers.openlibrary.org/b/id/$coverId-M.jpg" else null
            books.add(
                LiveOpenLibraryBook(
                    key = key,
                    title = title,
                    author = author,
                    firstPublishYear = year,
                    publisher = pub,
                    coverUrl = coverUrl,
                    openLibraryUrl = "https://openlibrary.org$key"
                )
            )
        }
        books
    }

    // ==================== 6. OPEN-METEO LIVE WEATHER (CC-BY 4.0, NO KEY) ====================

    private data class CityCoord(val city: String, val country: String, val isIndonesia: Boolean, val lat: Double, val lon: Double)

    private val weatherCitiesList = listOf(
        CityCoord("Jakarta", "Indonesia", true, -6.2088, 106.8456),
        CityCoord("Tokyo", "Japan", false, 35.6762, 139.6503),
        CityCoord("London", "UK", false, 51.5072, -0.1276),
        CityCoord("New York", "USA", false, 40.7128, -74.0060)
    )

    suspend fun fetchOpenMeteoWeatherJson(): String = withContext(Dispatchers.IO) {
        val lats = weatherCitiesList.joinToString(",") { it.lat.toString() }
        val lons = weatherCitiesList.joinToString(",") { it.lon.toString() }
        val url = "https://api.open-meteo.com/v1/forecast?latitude=$lats&longitude=$lons&current=temperature_2m,relative_humidity_2m,is_day,weather_code,wind_speed_10m&timezone=auto"
        getRaw(url)
    }

    fun parseOpenMeteoWeather(rawJson: String): List<LiveCityWeather> {
        val trimmed = rawJson.trim()
        val arr = if (trimmed.startsWith("[")) JSONArray(trimmed) else JSONArray().put(JSONObject(trimmed))
        val results = mutableListOf<LiveCityWeather>()
        val count = minOf(arr.length(), weatherCitiesList.size)
        for (i in 0 until count) {
            val city = weatherCitiesList[i]
            val obj = arr.optJSONObject(i) ?: continue
            val current = obj.optJSONObject("current") ?: continue
            val temp = current.optDouble("temperature_2m", Double.NaN)
            if (temp.isNaN()) continue
            val humidity = current.optInt("relative_humidity_2m", 0)
            val wind = current.optDouble("wind_speed_10m", 0.0)
            val code = current.optInt("weather_code", 0)
            val isDay = current.optInt("is_day", 1) == 1
            val obsTime = current.optString("time", "")
            results.add(
                LiveCityWeather(
                    city = city.city,
                    country = city.country,
                    isIndonesia = city.isIndonesia,
                    tempCelsius = temp,
                    humidityPct = humidity,
                    windKmh = wind,
                    weatherCode = code,
                    conditionLabel = wmoWeatherLabel(code),
                    isDay = isDay,
                    observationTime = obsTime
                )
            )
        }
        return results
    }

    private fun wmoWeatherLabel(code: Int): String = when (code) {
        0 -> "Clear Sky"
        1 -> "Mostly Clear"
        2 -> "Partly Cloudy"
        3 -> "Cloudy"
        45, 48 -> "Foggy"
        51, 53, 55, 56, 57 -> "Light Drizzle"
        61, 63, 65, 66, 67 -> "Rain"
        71, 73, 75, 77 -> "Snow"
        80, 81, 82 -> "Rain Showers"
        85, 86 -> "Snow Showers"
        95, 96, 99 -> "Thunderstorm"
        else -> "Variable Sky"
    }
}
