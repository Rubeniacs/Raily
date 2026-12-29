package com.example.data.remote

import com.example.domain.AlternativeSourceLink
import com.example.domain.BriefingEnvironment
import com.example.domain.CadenceFilter
import com.example.domain.EditionCycle
import com.example.domain.EditorialArticle
import com.example.domain.EpistemicClass
import com.example.domain.EvidencePoint
import com.example.domain.ExecutiveActionTracker
import com.example.domain.LegislativeTracker
import com.example.domain.SourceCategory
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONArray
import org.json.JSONObject
import org.jsoup.Jsoup
import org.jsoup.parser.Parser
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import java.util.concurrent.TimeUnit

data class LiveEditorialBundle(
    val fetchedAtMillis: Long,
    val general: List<EditorialArticle>,
    val personal: List<EditorialArticle>
)

/**
 * 100% Open-Source / Open-Data / Creative Commons / Public Domain live news & document fetcher.
 * Exclusively uses open sources integrated into Raily:
 * - GDELT Project DOC 2.0 (Open Data — ID & Global live news wire)
 * - Global Voices ID & Global (Creative Commons CC-BY 3.0)
 * - Wikinews (Wikimedia — Creative Commons CC-BY 2.5)
 * - US Federal Register API v1 (NARA — US Public Domain)
 * - US Congress.gov Official RSS (Library of Congress — US Public Domain)
 * - The Conversation ID & Global (Creative Commons CC-BY-ND 4.0)
 * - Wikimedia On This Day (Creative Commons CC-BY-SA 4.0)
 *
 * Every feed is isolated so one slow or rate-limited source never blocks the rest.
 */
object LiveEditorialFetcher {

    private val client: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(10, TimeUnit.SECONDS)
        .readTimeout(14, TimeUnit.SECONDS)
        .callTimeout(18, TimeUnit.SECONDS)
        .followRedirects(true)
        .build()

    private const val USER_AGENT = "RailyOpenSourceReader/1.0 (https://github.com/Rubeniacs/Raily)"
    private const val MAX_FEED_BYTES = 2 * 1024 * 1024

    private fun fetchHttpsText(url: String): String {
        require(url.startsWith("https://", ignoreCase = true)) { "Blocked non-HTTPS feed URL: $url" }
        val req = Request.Builder()
            .url(url)
            .header("User-Agent", USER_AGENT)
            .header("Accept", "application/json, application/xml, application/atom+xml, application/rss+xml, text/xml;q=0.9, */*;q=0.8")
            .build()
        client.newCall(req).execute().use { resp ->
            if (!resp.isSuccessful) {
                throw IllegalStateException("HTTP ${resp.code} from $url")
            }
            val body = resp.body ?: throw IllegalStateException("Empty body from $url")
            val source = body.source()
            source.request(MAX_FEED_BYTES.toLong() + 1L)
            if (source.buffer.size > MAX_FEED_BYTES) {
                throw IllegalStateException("Feed exceeded 2 MB safety limit: $url")
            }
            return source.readUtf8()
        }
    }

    suspend fun fetchLiveEditorialBundleJson(): String = withContext(Dispatchers.IO) {
        coroutineScope {
            // 1. GDELT Project DOC 2.0 (Open Data — Bahasa Indonesia)
            val gdeltIdJob = async {
                runCatching {
                    val raw = fetchHttpsText(
                        "https://api.gdeltproject.org/api/v2/doc/doc?query=(ekonomi%20OR%20pemerintah%20OR%20kebijakan%20OR%20Indonesia%20OR%20dunia)%20sourcelang:indonesian&mode=ArtList&maxrecords=8&sort=DateDesc&format=json"
                    )
                    parseGdeltJsonToEditorial(
                        rawJson = raw,
                        pillarId = "GDELT 2.0 · INDONESIA",
                        pillarEn = "GDELT 2.0 · INDONESIA",
                        accentKey = "red",
                        languageTag = "id",
                        limit = 5
                    )
                }.getOrDefault(emptyList())
            }

            // 2. GDELT Project DOC 2.0 (Open Data — Global English)
            val gdeltGlobalJob = async {
                runCatching {
                    val raw = fetchHttpsText(
                        "https://api.gdeltproject.org/api/v2/doc/doc?query=(economy%20OR%20geopolitics%20OR%20parliament%20OR%20%22central%20bank%22%20OR%20policy)%20sourcelang:eng&mode=ArtList&maxrecords=8&sort=DateDesc&format=json"
                    )
                    parseGdeltJsonToEditorial(
                        rawJson = raw,
                        pillarId = "GDELT 2.0 · DUNIA",
                        pillarEn = "GDELT 2.0 · GLOBAL",
                        accentKey = "teal",
                        languageTag = "en",
                        limit = 5
                    )
                }.getOrDefault(emptyList())
            }

            // 3. Global Voices Indonesia (Creative Commons CC-BY 3.0)
            val globalVoicesIdJob = async {
                runCatching {
                    parseRssFeed(
                        xml = fetchHttpsText("https://id.globalvoices.org/feed/"),
                        environment = BriefingEnvironment.GENERAL,
                        cadence = CadenceFilter.DAILY,
                        pillarId = "GLOBAL VOICES · ID (CC-BY)",
                        pillarEn = "GLOBAL VOICES · ID (CC-BY)",
                        publisher = "Global Voices Indonesia (CC-BY 3.0)",
                        accentKey = "emerald",
                        languageTag = "id",
                        sourceCategory = SourceCategory.JOURNALISM,
                        epistemicClass = EpistemicClass.VERIFIED_FACT,
                        limit = 5
                    )
                }.getOrDefault(emptyList())
            }

            // 4. Global Voices International (Creative Commons CC-BY 3.0)
            val globalVoicesGlobalJob = async {
                runCatching {
                    parseRssFeed(
                        xml = fetchHttpsText("https://globalvoices.org/feed/"),
                        environment = BriefingEnvironment.GENERAL,
                        cadence = CadenceFilter.DAILY,
                        pillarId = "GLOBAL VOICES · DUNIA (CC-BY)",
                        pillarEn = "GLOBAL VOICES · WORLD (CC-BY)",
                        publisher = "Global Voices (CC-BY 3.0)",
                        accentKey = "navy",
                        languageTag = "en",
                        sourceCategory = SourceCategory.JOURNALISM,
                        epistemicClass = EpistemicClass.VERIFIED_FACT,
                        limit = 5
                    )
                }.getOrDefault(emptyList())
            }

            // 5. Wikinews (Wikimedia Foundation — CC-BY 2.5)
            val wikinewsJob = async {
                runCatching {
                    parseRssFeed(
                        xml = fetchHttpsText(
                            "https://en.wikinews.org/w/index.php?title=Special:NewsFeed&feed=rss&categories=Published&namespace=0&count=10&ordermethod=categoryadd"
                        ),
                        environment = BriefingEnvironment.GENERAL,
                        cadence = CadenceFilter.DAILY,
                        pillarId = "WIKINEWS · OPEN SOURCE",
                        pillarEn = "WIKINEWS · OPEN SOURCE",
                        publisher = "Wikinews (CC-BY 2.5)",
                        accentKey = "plum",
                        languageTag = "both",
                        sourceCategory = SourceCategory.JOURNALISM,
                        epistemicClass = EpistemicClass.VERIFIED_FACT,
                        limit = 4
                    )
                }.getOrDefault(emptyList())
            }

            // 6. US Federal Register API v1 (NARA — US Public Domain)
            val federalRegisterJob = async {
                runCatching {
                    parseFederalRegisterJson(
                        fetchHttpsText("https://www.federalregister.gov/api/v1/documents.json?per_page=5&order=newest")
                    )
                }.getOrDefault(emptyList())
            }

            // 7. US Congress.gov Official RSS (Library of Congress — US Public Domain)
            val congressJob = async {
                runCatching {
                    parseCongressBillsRss(
                        fetchHttpsText("https://www.congress.gov/rss/most-viewed-bills.xml")
                    )
                }.getOrDefault(emptyList())
            }

            // 8. Personal: The Conversation Indonesia (Creative Commons CC-BY-ND 4.0)
            val convIdJob = async {
                runCatching {
                    parseAtomFeed(
                        xml = fetchHttpsText("https://theconversation.com/id/articles.atom"),
                        environment = BriefingEnvironment.PERSONAL,
                        cadence = CadenceFilter.MONTHLY,
                        pillarId = "THE CONVERSATION · ID (CC-BY-ND)",
                        pillarEn = "THE CONVERSATION · ID (CC-BY-ND)",
                        publisher = "The Conversation Indonesia (CC-BY-ND)",
                        accentKey = "navy",
                        languageTag = "id",
                        sourceCategory = SourceCategory.ACADEMIC,
                        epistemicClass = EpistemicClass.ACADEMIC_FINDING,
                        limit = 6
                    )
                }.getOrDefault(emptyList())
            }

            // 9. Personal: The Conversation Global (Creative Commons CC-BY-ND 4.0)
            val convGlobalJob = async {
                runCatching {
                    parseAtomFeed(
                        xml = fetchHttpsText("https://theconversation.com/global/home-page.atom"),
                        environment = BriefingEnvironment.PERSONAL,
                        cadence = CadenceFilter.MONTHLY,
                        pillarId = "THE CONVERSATION · GLOBAL (CC-BY-ND)",
                        pillarEn = "THE CONVERSATION · GLOBAL (CC-BY-ND)",
                        publisher = "The Conversation Global (CC-BY-ND)",
                        accentKey = "teal",
                        languageTag = "en",
                        sourceCategory = SourceCategory.ACADEMIC,
                        epistemicClass = EpistemicClass.ACADEMIC_FINDING,
                        limit = 6
                    )
                }.getOrDefault(emptyList())
            }

            // 10. Personal: Wikimedia On This Day (Creative Commons CC-BY-SA 4.0)
            val wikiHistoryJob = async {
                runCatching {
                    val cal = Calendar.getInstance(TimeZone.getTimeZone("Asia/Jakarta"))
                    val mm = String.format(Locale.US, "%02d", cal.get(Calendar.MONTH) + 1)
                    val dd = String.format(Locale.US, "%02d", cal.get(Calendar.DAY_OF_MONTH))
                    val raw = fetchHttpsText("https://api.wikimedia.org/feed/v1/wikipedia/en/onthisday/selected/$mm/$dd")
                    parseWikimediaHistoryToEditorial(raw, limit = 3)
                }.getOrDefault(emptyList())
            }

            val generalRaw = interleaveLists(
                listOf(
                    gdeltIdJob.await(),
                    globalVoicesIdJob.await(),
                    federalRegisterJob.await(),
                    congressJob.await(),
                    gdeltGlobalJob.await(),
                    globalVoicesGlobalJob.await(),
                    wikinewsJob.await()
                )
            ).distinctBy { it.sourceUrl ?: it.id }.take(18)

            val personalRaw = interleaveLists(
                listOf(
                    convIdJob.await(),
                    convGlobalJob.await(),
                    wikiHistoryJob.await()
                )
            ).distinctBy { it.sourceUrl ?: it.id }.take(14)

            if (generalRaw.isEmpty() && personalRaw.isEmpty()) {
                throw IllegalStateException("Tidak ada sumber berita open-source yang dapat dijangkau saat ini.")
            }

            serializeBundle(
                LiveEditorialBundle(
                    fetchedAtMillis = System.currentTimeMillis(),
                    general = generalRaw,
                    personal = personalRaw
                )
            )
        }
    }

    fun parseGdeltJsonToEditorial(
        rawJson: String,
        pillarId: String,
        pillarEn: String,
        accentKey: String,
        languageTag: String,
        limit: Int
    ): List<EditorialArticle> {
        val root = JSONObject(rawJson)
        val arr = root.optJSONArray("articles") ?: return emptyList()
        val cycle = currentCycleWib()
        val out = mutableListOf<EditorialArticle>()
        val seenUrls = mutableSetOf<String>()

        for (i in 0 until arr.length()) {
            if (out.size >= limit) break
            val obj = arr.optJSONObject(i) ?: continue
            val url = obj.optString("url", "").trim()
            val title = cleanText(obj.optString("title", ""))
            if (!url.startsWith("https://", ignoreCase = true) || title.length < 12 || !seenUrls.add(url)) continue

            val domain = obj.optString("domain", "").trim().ifBlank { extractDomain(url) }
            val imageUrl = obj.optString("socialimage", "").trim().takeIf { it.startsWith("https://", ignoreCase = true) }
            val seenRaw = obj.optString("seendate", "").trim()
            val seenDisplay = formatGdeltDate(seenRaw)
            val country = obj.optString("sourcecountry", if (languageTag == "id") "Indonesia" else "International").trim()

            val leadId = "Terindeks real-time oleh GDELT Project DOC 2.0 (Open Data) dari $domain ($country) pada $seenDisplay."
            val leadEn = "Indexed in real time by GDELT Project DOC 2.0 (Open Data) from $domain ($country) at $seenDisplay."
            val bodyId = "$leadId\n\n---\n\nKetuk tombol **Baca Teks Penuh Tanpa Iklan (Readability4J)** di atas untuk mengekstrak naskah lengkap artikel langsung dari sumbernya, atau buka tautan asli di bawah."
            val bodyEn = "$leadEn\n\n---\n\nTap **Read Full Ad-Free Article (Readability4J)** above to extract the complete article text cleanly, or open the original link below."

            out.add(
                EditorialArticle(
                    id = "live_gdelt_${url.hashCode()}",
                    environment = BriefingEnvironment.GENERAL,
                    cadence = CadenceFilter.DAILY,
                    pillarId = pillarId,
                    pillarEn = pillarEn,
                    institutionBadge = "GDELT 2.0 · $domain · $seenDisplay",
                    accentKey = accentKey,
                    headlineId = title,
                    headlineEn = title,
                    subheadlineId = leadId,
                    subheadlineEn = leadEn,
                    leadSummaryId = leadId,
                    leadSummaryEn = leadEn,
                    bodyMarkdownId = bodyId,
                    bodyMarkdownEn = bodyEn,
                    evidencePoints = listOf(
                        EvidencePoint(
                            epistemicClass = EpistemicClass.VERIFIED_FACT,
                            textId = "Terindeks oleh GDELT Project DOC 2.0 (Open Data) dari domain $domain ($seenDisplay).",
                            textEn = "Indexed by GDELT Project DOC 2.0 (Open Data) from $domain ($seenDisplay).",
                            sourceRef = "GDELT Project DOC 2.0"
                        )
                    ),
                    whatToWatchNextId = "Gunakan Mode Baca Readability4J untuk menelaah teks penuh, lalu verifikasi pada sumber pembanding.",
                    whatToWatchNextEn = "Use Readability4J Reader Mode for full text extraction and cross-check primary records.",
                    readMinutes = 3,
                    editionCycle = cycle,
                    isDemonstration = false,
                    alternativeLinks = listOf(
                        AlternativeSourceLink(
                            title = title,
                            publisher = "$domain (via GDELT DOC 2.0)",
                            url = url,
                            category = SourceCategory.JOURNALISM,
                            perspectiveId = "Tautan berita asli yang diindeks secara terbuka oleh GDELT Project DOC 2.0.",
                            perspectiveEn = "Original article URL indexed openly by GDELT Project DOC 2.0."
                        )
                    ),
                    imageUrl = imageUrl,
                    sourceUrl = url,
                    publishedAtDisplay = seenDisplay,
                    languageTag = languageTag
                )
            )
        }
        return out
    }

    fun parseWikimediaHistoryToEditorial(rawJson: String, limit: Int): List<EditorialArticle> {
        val root = JSONObject(rawJson)
        val arr = root.optJSONArray("selected") ?: root.optJSONArray("events") ?: return emptyList()
        val cycle = currentCycleWib()
        val out = mutableListOf<EditorialArticle>()

        for (i in 0 until arr.length()) {
            if (out.size >= limit) break
            val ev = arr.optJSONObject(i) ?: continue
            val text = cleanText(ev.optString("text", ""))
            if (text.length < 16) continue
            val year = ev.optInt("year", 0)
            val yearLabel = if (year < 0) "${-year} BCE" else if (year > 0) "$year" else "Sejarah"
            val pages = ev.optJSONArray("pages")
            val firstPage = if (pages != null && pages.length() > 0) pages.optJSONObject(0) else null
            val pageTitle = firstPage?.optString("normalizedtitle", firstPage.optString("title", text.take(56))) ?: text.take(56)
            val extract = cleanText(firstPage?.optString("extract", text) ?: text)
            val pageUrl = firstPage?.optJSONObject("content_urls")?.optJSONObject("desktop")?.optString("page", "")?.trim().orEmpty()
            val thumbUrl = firstPage?.optJSONObject("thumbnail")?.optString("source", "")?.trim()
                ?.takeIf { it.startsWith("https://", ignoreCase = true) }
            if (!pageUrl.startsWith("https://", ignoreCase = true)) continue

            out.add(
                EditorialArticle(
                    id = "live_wiki_${year}_${pageUrl.hashCode()}",
                    environment = BriefingEnvironment.PERSONAL,
                    cadence = CadenceFilter.MONTHLY,
                    pillarId = "WIKIMEDIA · SEJARAH (CC-BY-SA)",
                    pillarEn = "WIKIMEDIA · HISTORY (CC-BY-SA)",
                    institutionBadge = "Wikimedia On This Day · $yearLabel",
                    accentKey = "ochre",
                    headlineId = "$yearLabel: $pageTitle",
                    headlineEn = "$yearLabel: $pageTitle",
                    subheadlineId = text,
                    subheadlineEn = text,
                    leadSummaryId = text,
                    leadSummaryEn = text,
                    bodyMarkdownId = "### Arsip Sejarah Terbuka ($yearLabel)\n\n$extract\n\n*Sumber terbuka berlisensi Creative Commons CC-BY-SA 4.0 melalui Wikimedia REST API.*",
                    bodyMarkdownEn = "### Open Historical Record ($yearLabel)\n\n$extract\n\n*Openly licensed under Creative Commons CC-BY-SA 4.0 via Wikimedia REST API.*",
                    evidencePoints = listOf(
                        EvidencePoint(
                            epistemicClass = EpistemicClass.ACADEMIC_FINDING,
                            textId = "Catatan sejarah harian dari Wikimedia Foundation (CC-BY-SA 4.0) untuk tahun $yearLabel.",
                            textEn = "Historical record from Wikimedia Foundation (CC-BY-SA 4.0) for year $yearLabel.",
                            sourceRef = "Wikimedia On This Day API"
                        )
                    ),
                    whatToWatchNextId = "Telusuri tautan Wikimedia di bawah untuk daftar pustaka sejarah primer.",
                    whatToWatchNextEn = "Follow the Wikimedia link below for primary historical bibliography.",
                    readMinutes = 3,
                    editionCycle = cycle,
                    isDemonstration = false,
                    alternativeLinks = listOf(
                        AlternativeSourceLink(
                            title = "$pageTitle — Wikipedia (CC-BY-SA)",
                            publisher = "Wikimedia Foundation",
                            url = pageUrl,
                            category = SourceCategory.ACADEMIC,
                            perspectiveId = "Entri ensiklopedia terbuka beserta rujukan sejarah primer.",
                            perspectiveEn = "Open-source encyclopedia entry with primary historical references."
                        )
                    ),
                    imageUrl = thumbUrl,
                    sourceUrl = pageUrl,
                    publishedAtDisplay = yearLabel,
                    languageTag = "both"
                )
            )
        }
        return out
    }

    fun parseRssFeed(
        xml: String,
        environment: BriefingEnvironment,
        cadence: CadenceFilter,
        pillarId: String,
        pillarEn: String,
        publisher: String,
        accentKey: String,
        languageTag: String,
        sourceCategory: SourceCategory,
        epistemicClass: EpistemicClass,
        limit: Int
    ): List<EditorialArticle> {
        val doc = Jsoup.parse(xml, "", Parser.xmlParser())
        val items = doc.select("item")
        val cycle = currentCycleWib()
        val out = mutableListOf<EditorialArticle>()

        for (el in items) {
            if (out.size >= limit) break
            val title = cleanText(el.selectFirst("title")?.text().orEmpty())
            val link = el.selectFirst("link")?.text()?.trim().orEmpty()
                .ifBlank { el.selectFirst("guid")?.text()?.trim().orEmpty() }
            if (title.length < 10 || !link.startsWith("https://", ignoreCase = true)) continue

            val rawDesc = el.selectFirst("description")?.text().orEmpty()
            val descDoc = Jsoup.parseBodyFragment(rawDesc)
            val summary = cleanText(descDoc.text()).ifBlank { title }.take(340)
            val pubDateDisplay = formatPubDate(el.selectFirst("pubDate")?.text().orEmpty())

            val imageUrl = extractImageUrl(el, descDoc)
            val domain = extractDomain(link)
            val bodyMd = buildString {
                append(summary)
                append("\n\n---\n\n")
                append(
                    if (languageTag == "id") {
                        "**Sumber Open-Source:** Artikel ini bersumber langsung dari **$publisher** (`$domain`). Ketuk tombol **Baca Teks Penuh Tanpa Iklan (Readability4J)** di atas untuk membaca naskah lengkapnya."
                    } else {
                        "**Open-Source Publication:** Retrieved directly from **$publisher** (`$domain`). Tap **Read Full Ad-Free Article (Readability4J)** above to read the complete text."
                    }
                )
            }

            out.add(
                EditorialArticle(
                    id = "live_${publisher.lowercase(Locale.US).replace(Regex("[^a-z0-9]"), "")}_${link.hashCode()}",
                    environment = environment,
                    cadence = cadence,
                    pillarId = pillarId,
                    pillarEn = pillarEn,
                    institutionBadge = "$publisher · $pubDateDisplay",
                    accentKey = accentKey,
                    headlineId = title,
                    headlineEn = title,
                    subheadlineId = summary,
                    subheadlineEn = summary,
                    leadSummaryId = summary,
                    leadSummaryEn = summary,
                    bodyMarkdownId = bodyMd,
                    bodyMarkdownEn = bodyMd,
                    evidencePoints = listOf(
                        EvidencePoint(
                            epistemicClass = epistemicClass,
                            textId = "Dipublikasikan secara terbuka oleh $publisher ($pubDateDisplay).",
                            textEn = "Openly published by $publisher ($pubDateDisplay).",
                            sourceRef = "$publisher ($domain)"
                        )
                    ),
                    whatToWatchNextId = "Ketuk 'Baca Teks Penuh' untuk mengekstrak seluruh artikel lewat Readability4J, atau buka sumber asli.",
                    whatToWatchNextEn = "Tap 'Read Full Text' to extract the full article via Readability4J, or open the original source.",
                    readMinutes = ((summary.split(Regex("\\s+")).size / 180) + 2).coerceIn(2, 6),
                    editionCycle = cycle,
                    isDemonstration = false,
                    alternativeLinks = listOf(
                        AlternativeSourceLink(
                            title = title,
                            publisher = publisher,
                            url = link,
                            category = sourceCategory,
                            perspectiveId = "Laporan berlisensi terbuka langsung dari $publisher ($pubDateDisplay).",
                            perspectiveEn = "Openly licensed dispatch directly from $publisher ($pubDateDisplay)."
                        )
                    ),
                    imageUrl = imageUrl,
                    sourceUrl = link,
                    publishedAtDisplay = pubDateDisplay,
                    languageTag = languageTag
                )
            )
        }
        return out
    }

    fun parseAtomFeed(
        xml: String,
        environment: BriefingEnvironment,
        cadence: CadenceFilter,
        pillarId: String,
        pillarEn: String,
        publisher: String,
        accentKey: String,
        languageTag: String,
        sourceCategory: SourceCategory,
        epistemicClass: EpistemicClass,
        limit: Int
    ): List<EditorialArticle> {
        val doc = Jsoup.parse(xml, "", Parser.xmlParser())
        val entries = doc.select("entry")
        val cycle = currentCycleWib()
        val out = mutableListOf<EditorialArticle>()

        for (entry in entries) {
            if (out.size >= limit) break
            val title = cleanText(entry.selectFirst("title")?.text().orEmpty())
            val link = entry.select("link[rel=alternate]").firstOrNull()?.attr("href")?.trim().orEmpty()
                .ifBlank { entry.selectFirst("link")?.attr("href")?.trim().orEmpty() }
            if (title.length < 10 || !link.startsWith("https://", ignoreCase = true)) continue

            val author = cleanText(entry.selectFirst("author > name")?.text().orEmpty())
            val pubRaw = entry.selectFirst("published")?.text().orEmpty()
                .ifBlank { entry.selectFirst("updated")?.text().orEmpty() }
            val pubDateDisplay = formatPubDate(pubRaw)

            val rawContentHtml = entry.selectFirst("content")?.text().orEmpty()
                .ifBlank { entry.selectFirst("summary")?.text().orEmpty() }
            val contentDoc = Jsoup.parseBodyFragment(rawContentHtml)
            val imageUrl = extractImageUrl(entry, contentDoc)

            val paragraphs = contentDoc.select("p, h2, h3, blockquote")
                .map { node ->
                    val txt = cleanText(node.text())
                    when (node.tagName().lowercase(Locale.US)) {
                        "h2" -> if (txt.isNotBlank()) "## $txt" else ""
                        "h3" -> if (txt.isNotBlank()) "### $txt" else ""
                        "blockquote" -> if (txt.isNotBlank()) "> $txt" else ""
                        else -> txt
                    }
                }
                .filter { it.length > 20 }
                .take(18)

            val summary = paragraphs.firstOrNull { !it.startsWith("#") }?.take(300)
                ?: cleanText(contentDoc.text()).take(300)
            val fullMarkdown = if (paragraphs.size >= 2) {
                paragraphs.joinToString("\n\n").take(5500)
            } else {
                summary
            }

            val wordCount = fullMarkdown.split(Regex("\\s+")).count { it.isNotBlank() }
            val readMins = (wordCount / 190).coerceIn(3, 12)
            val badge = listOf(publisher, author.takeIf { it.isNotBlank() }, pubDateDisplay)
                .filterNotNull()
                .joinToString(" · ")

            out.add(
                EditorialArticle(
                    id = "live_atom_${link.hashCode()}",
                    environment = environment,
                    cadence = cadence,
                    pillarId = pillarId,
                    pillarEn = pillarEn,
                    institutionBadge = badge,
                    accentKey = accentKey,
                    headlineId = title,
                    headlineEn = title,
                    subheadlineId = summary,
                    subheadlineEn = summary,
                    leadSummaryId = summary,
                    leadSummaryEn = summary,
                    bodyMarkdownId = fullMarkdown,
                    bodyMarkdownEn = fullMarkdown,
                    evidencePoints = listOf(
                        EvidencePoint(
                            epistemicClass = epistemicClass,
                            textId = if (author.isNotBlank()) "Esai riset akses terbuka oleh $author melalui $publisher ($pubDateDisplay)."
                            else "Esai riset akses terbuka oleh $publisher ($pubDateDisplay).",
                            textEn = if (author.isNotBlank()) "Open-access research essay by $author via $publisher ($pubDateDisplay)."
                            else "Open-access research essay via $publisher ($pubDateDisplay).",
                            sourceRef = publisher
                        )
                    ),
                    whatToWatchNextId = "Telusuri tautan sumber asli di bawah untuk daftar referensi akademik dan profil penulis.",
                    whatToWatchNextEn = "Explore the original publication link below for academic references and author credentials.",
                    readMinutes = readMins,
                    editionCycle = cycle,
                    isDemonstration = false,
                    alternativeLinks = listOf(
                        AlternativeSourceLink(
                            title = title,
                            publisher = publisher,
                            url = link,
                            category = sourceCategory,
                            perspectiveId = "Naskah lengkap berlisensi Creative Commons beserta tautan riset di $publisher.",
                            perspectiveEn = "Full Creative Commons essay with academic citations on $publisher."
                        )
                    ),
                    imageUrl = imageUrl,
                    sourceUrl = link,
                    publishedAtDisplay = pubDateDisplay,
                    languageTag = languageTag
                )
            )
        }
        return out
    }

    fun parseFederalRegisterJson(rawJson: String): List<EditorialArticle> {
        val root = JSONObject(rawJson)
        val results = root.optJSONArray("results") ?: return emptyList()
        val cycle = currentCycleWib()
        val out = mutableListOf<EditorialArticle>()

        for (i in 0 until minOf(results.length(), 4)) {
            val item = results.optJSONObject(i) ?: continue
            val title = cleanText(item.optString("title", ""))
            val htmlUrl = item.optString("html_url", "").trim()
            if (title.length < 10 || !htmlUrl.startsWith("https://")) continue

            val rawType = item.optString("type", "Notice")
            val pubDate = item.optString("publication_date", "Terbaru")
            val docNum = item.optString("document_number", "")
            val abstractText = cleanText(item.optString("abstract", ""))
                .ifBlank { "Dokumen resmi Federal Register ($rawType) nomor $docNum." }

            val agenciesArr = item.optJSONArray("agencies")
            val agencies = buildList {
                if (agenciesArr != null) {
                    for (j in 0 until agenciesArr.length()) {
                        val name = agenciesArr.optJSONObject(j)?.optString("name", "")?.trim().orEmpty()
                        if (name.isNotBlank()) add(name)
                    }
                }
            }.joinToString(", ").ifBlank { "White House / Federal Agency" }

            val stageIdx = when {
                rawType.contains("Presidential", ignoreCase = true) -> 2
                rawType.contains("Proposed", ignoreCase = true) -> 0
                rawType.contains("Rule", ignoreCase = true) -> 2
                else -> 1
            }
            val stageLabelId = when {
                rawType.contains("Presidential", ignoreCase = true) -> "Dokumen Presidensial / Perintah Eksekutif"
                rawType.contains("Proposed", ignoreCase = true) -> "Rancangan Regulasi (Belum Final)"
                rawType.contains("Rule", ignoreCase = true) -> "Regulasi Final Federal Register"
                else -> "Pemberitahuan Resmi Lembaga Federal"
            }

            val bodyId = buildString {
                append("### Dokumen Domain Publik — Federal Register API v1\n\n")
                append(abstractText)
                append("\n\n**Lembaga Bertanggung Jawab:** $agencies  \n")
                append("**Jenis & Status Hukum:** $stageLabelId (`$rawType`)  \n")
                if (docNum.isNotBlank()) append("**Nomor Dokumen:** `$docNum` · Tanggal Publikasi: `$pubDate`\n\n")
                append("Bersumber langsung dari **Federal Register Open API v1 (NARA · Public Domain)**.")
            }
            val bodyEn = buildString {
                append("### Public Domain Filing — Federal Register API v1\n\n")
                append(abstractText)
                append("\n\n**Responsible Agency:** $agencies  \n")
                append("**Filing Type:** `$rawType` · Published: `$pubDate`")
                if (docNum.isNotBlank()) append(" · Doc No. `$docNum`")
            }

            out.add(
                EditorialArticle(
                    id = "live_fedreg_${docNum.ifBlank { htmlUrl.hashCode().toString() }}",
                    environment = BriefingEnvironment.GENERAL,
                    cadence = CadenceFilter.DAILY,
                    pillarId = "FEDERAL REGISTER · PUBLIC DOMAIN",
                    pillarEn = "FEDERAL REGISTER · PUBLIC DOMAIN",
                    institutionBadge = "$agencies · $pubDate",
                    accentKey = "navy",
                    headlineId = "Federal Register ($rawType): $title",
                    headlineEn = "$rawType: $title",
                    subheadlineId = abstractText.take(260),
                    subheadlineEn = abstractText.take(260),
                    leadSummaryId = abstractText,
                    leadSummaryEn = abstractText,
                    bodyMarkdownId = bodyId,
                    bodyMarkdownEn = bodyEn,
                    evidencePoints = listOf(
                        EvidencePoint(
                            epistemicClass = EpistemicClass.VERIFIED_FACT,
                            textId = "Tercatat resmi pada Federal Register API v1 ($rawType, $pubDate) oleh $agencies.",
                            textEn = "Officially published in Federal Register API v1 ($rawType, $pubDate) by $agencies.",
                            sourceRef = "Federal Register (NARA · Public Domain)"
                        )
                    ),
                    whatToWatchNextId = "Pantau masa komentar publik (Regulations.gov), tanggal berlaku efektif, dan potensi gugatan pengadilan federal.",
                    whatToWatchNextEn = "Watch public comment periods (Regulations.gov), effective dates, and potential federal court challenges.",
                    readMinutes = 3,
                    editionCycle = cycle,
                    isDemonstration = false,
                    executiveTracker = ExecutiveActionTracker(
                        actionTypeId = stageLabelId,
                        actionTypeEn = rawType,
                        agency = agencies,
                        legalAuthority = "Federal Register Filing $docNum",
                        stagesId = listOf("Usulan / Notice", "Komentar Publik", "Aturan Final / Arahan", "Implementasi"),
                        stagesEn = listOf("Proposed / Notice", "Public Comment", "Final Rule / Directive", "Implementation"),
                        currentStageIndex = stageIdx,
                        courtChallengeId = "Periksa tautan Federal Register asli untuk catatan status implementasi terkini.",
                        courtChallengeEn = "Check the official Federal Register link for current effective date and judicial updates."
                    ),
                    alternativeLinks = listOf(
                        AlternativeSourceLink(
                            title = "Federal Register Document $docNum",
                            publisher = "Federal Register (NARA · Public Domain)",
                            url = htmlUrl,
                            category = SourceCategory.PRIMARY_GOV,
                            perspectiveId = "Teks hukum domain publik resmi pemerintah federal Amerika Serikat.",
                            perspectiveEn = "Official US Public Domain primary federal government filing."
                        )
                    ),
                    sourceUrl = htmlUrl,
                    publishedAtDisplay = pubDate,
                    languageTag = "both"
                )
            )
        }
        return out
    }

    fun parseCongressBillsRss(xml: String): List<EditorialArticle> {
        val doc = Jsoup.parse(xml, "", Parser.xmlParser())
        val firstItem = doc.selectFirst("item") ?: return emptyList()
        val pubDate = formatPubDate(firstItem.selectFirst("pubDate")?.text().orEmpty())
        val descHtml = firstItem.selectFirst("description")?.text().orEmpty()
        val frag = Jsoup.parseBodyFragment(descHtml)
        val listItems = frag.select("li")
        if (listItems.isEmpty()) return emptyList()

        val cycle = currentCycleWib()
        val bills = listItems.take(5).mapNotNull { li ->
            val a = li.selectFirst("a") ?: return@mapNotNull null
            val href = a.attr("href").trim()
            val billNum = a.text().trim()
            val fullText = cleanText(li.text())
            if (!href.startsWith("https://") || billNum.isBlank()) null else Triple(billNum, fullText, href)
        }
        if (bills.isEmpty()) return emptyList()

        val top = bills.first()
        val billListMd = bills.joinToString("\n") { (num, text, url) -> "- **[$num]($url)** — $text" }

        return listOf(
            EditorialArticle(
                id = "live_congress_top_${top.first.replace(Regex("[^A-Za-z0-9]"), "")}",
                environment = BriefingEnvironment.GENERAL,
                cadence = CadenceFilter.DAILY,
                pillarId = "CONGRESS.GOV · PUBLIC DOMAIN",
                pillarEn = "CONGRESS.GOV · PUBLIC DOMAIN",
                institutionBadge = "Library of Congress · Congress.gov ($pubDate)",
                accentKey = "red",
                headlineId = "Kongres AS: ${top.second} dan RUU Aktif Terpantau",
                headlineEn = "US Congress: ${top.second} Among Most-Tracked Bills",
                subheadlineId = "Data legislasi domain publik resmi dari Congress.gov. Seluruh RUU yang tercantum masih dalam tahap legislasi dan belum menjadi Public Law.",
                subheadlineEn = "Official US Public Domain legislative feed from Congress.gov. Active bills remain in legislative stages unless signed into Public Law.",
                leadSummaryId = "Daftar RUU yang paling banyak ditelusuri pada arsip terbuka Library of Congress (Congress.gov), dipimpin oleh ${top.second}.",
                leadSummaryEn = "Most-tracked legislative bills on the open Library of Congress archive (Congress.gov), led by ${top.second}.",
                bodyMarkdownId = "### RUU Aktif Terpantau di Congress.gov\n\n$billListMd\n\n> **Disiplin Status Legislatif:** Suatu RUU (*Bill*) harus melewati komite, pemungutan suara di House dan Senate, serta tanda tangan Presiden sebelum menjadi *Public Law*.",
                bodyMarkdownEn = "### Active Bills Tracked on Congress.gov\n\n$billListMd\n\n> **Legislative Status Discipline:** Introduced or committee-stage bills are not enacted statutes until passed by both chambers and signed into Public Law.",
                evidencePoints = listOf(
                    EvidencePoint(
                        epistemicClass = EpistemicClass.VERIFIED_FACT,
                        textId = "Data daftar RUU diambil langsung dari umpan XML domain publik Congress.gov ($pubDate).",
                        textEn = "Bill list retrieved directly from official Congress.gov public-domain XML feed ($pubDate).",
                        sourceRef = "Congress.gov (Library of Congress)"
                    )
                ),
                whatToWatchNextId = "Buka tautan Congress.gov masing-masing RUU untuk memeriksa rujukan komite, jadwal markup, dan skor fiskal Congressional Budget Office.",
                whatToWatchNextEn = "Open each Congress.gov bill record to inspect committee referrals, markups, and Congressional Budget Office fiscal scores.",
                readMinutes = 3,
                editionCycle = cycle,
                isDemonstration = false,
                legislativeTracker = LegislativeTracker(
                    billNumber = top.first,
                    congressSession = "119th Congress",
                    chamber = if (top.first.startsWith("S")) "U.S. Senate" else "U.S. House of Representatives",
                    committee = "Congress.gov Live Legislative Docket",
                    sponsor = "Lihat catatan resmi Congress.gov",
                    stagesId = listOf("Pengajuan RUU", "Komite & Markup", "Paripurna 1 Kamar", "Kedua Kamar", "Public Law"),
                    stagesEn = listOf("Introduced", "Committee", "Passed 1 Chamber", "Both Chambers", "Public Law"),
                    currentStageIndex = 1,
                    isEnactedLaw = false,
                    cboSummaryId = "Periksa halaman resmi RUU di Congress.gov untuk estimasi biaya CBO terbaru.",
                    cboSummaryEn = "Inspect the official Congress.gov bill page for the latest CBO cost estimate.",
                    nextStepId = "Menunggu aksi komite atau penjadwalan lantai DPR/Senat AS.",
                    nextStepEn = "Awaiting committee action or floor scheduling."
                ),
                alternativeLinks = bills.take(3).map { (num, text, url) ->
                    AlternativeSourceLink(
                        title = "$num — Congress.gov Official Record",
                        publisher = "Congress.gov (Public Domain)",
                        url = url,
                        category = SourceCategory.PRIMARY_GOV,
                        perspectiveId = "Catatan legislasi primer domain publik untuk $text.",
                        perspectiveEn = "Official primary public-domain legislative record for $text."
                    )
                },
                sourceUrl = top.third,
                publishedAtDisplay = pubDate,
                languageTag = "both"
            )
        )
    }

    fun serializeBundle(bundle: LiveEditorialBundle): String {
        val root = JSONObject()
        root.put("fetchedAtMillis", bundle.fetchedAtMillis)
        root.put("general", JSONArray().apply { bundle.general.forEach { put(articleToJson(it)) } })
        root.put("personal", JSONArray().apply { bundle.personal.forEach { put(articleToJson(it)) } })
        return root.toString()
    }

    fun parseLiveEditorialBundle(rawJson: String): LiveEditorialBundle {
        val root = JSONObject(rawJson)
        val fetchedAt = root.optLong("fetchedAtMillis", System.currentTimeMillis())
        val genArr = root.optJSONArray("general")
        val perArr = root.optJSONArray("personal")
        val general = buildList {
            if (genArr != null) {
                for (i in 0 until genArr.length()) {
                    genArr.optJSONObject(i)?.let { add(jsonToArticle(it)) }
                }
            }
        }
        val personal = buildList {
            if (perArr != null) {
                for (i in 0 until perArr.length()) {
                    perArr.optJSONObject(i)?.let { add(jsonToArticle(it)) }
                }
            }
        }
        return LiveEditorialBundle(fetchedAt, general, personal)
    }

    private fun articleToJson(a: EditorialArticle): JSONObject {
        val obj = JSONObject()
            .put("id", a.id)
            .put("environment", a.environment.name)
            .put("cadence", a.cadence.name)
            .put("pillarId", a.pillarId)
            .put("pillarEn", a.pillarEn)
            .put("institutionBadge", a.institutionBadge)
            .put("accentKey", a.accentKey)
            .put("headlineId", a.headlineId)
            .put("headlineEn", a.headlineEn)
            .put("subheadlineId", a.subheadlineId)
            .put("subheadlineEn", a.subheadlineEn)
            .put("leadSummaryId", a.leadSummaryId)
            .put("leadSummaryEn", a.leadSummaryEn)
            .put("bodyMarkdownId", a.bodyMarkdownId)
            .put("bodyMarkdownEn", a.bodyMarkdownEn)
            .put("whatToWatchNextId", a.whatToWatchNextId)
            .put("whatToWatchNextEn", a.whatToWatchNextEn)
            .put("readMinutes", a.readMinutes)
            .put("editionCycle", a.editionCycle.name)
            .put("imageUrl", a.imageUrl ?: "")
            .put("sourceUrl", a.sourceUrl ?: "")
            .put("publishedAtDisplay", a.publishedAtDisplay ?: "")
            .put("languageTag", a.languageTag)

        obj.put("evidences", JSONArray().apply {
            a.evidencePoints.forEach { ev ->
                put(
                    JSONObject()
                        .put("epistemicClass", ev.epistemicClass.name)
                        .put("textId", ev.textId)
                        .put("textEn", ev.textEn)
                        .put("sourceRef", ev.sourceRef)
                )
            }
        })
        obj.put("links", JSONArray().apply {
            a.alternativeLinks.forEach { lk ->
                put(
                    JSONObject()
                        .put("title", lk.title)
                        .put("publisher", lk.publisher)
                        .put("url", lk.url)
                        .put("category", lk.category.name)
                        .put("perspectiveId", lk.perspectiveId)
                        .put("perspectiveEn", lk.perspectiveEn)
                )
            }
        })
        return obj
    }

    private fun jsonToArticle(obj: JSONObject): EditorialArticle {
        val evidences = buildList {
            val arr = obj.optJSONArray("evidences")
            if (arr != null) {
                for (i in 0 until arr.length()) {
                    val e = arr.optJSONObject(i) ?: continue
                    add(
                        EvidencePoint(
                            epistemicClass = runCatching { EpistemicClass.valueOf(e.optString("epistemicClass")) }
                                .getOrDefault(EpistemicClass.VERIFIED_FACT),
                            textId = e.optString("textId"),
                            textEn = e.optString("textEn"),
                            sourceRef = e.optString("sourceRef")
                        )
                    )
                }
            }
        }
        val links = buildList {
            val arr = obj.optJSONArray("links")
            if (arr != null) {
                for (i in 0 until arr.length()) {
                    val l = arr.optJSONObject(i) ?: continue
                    add(
                        AlternativeSourceLink(
                            title = l.optString("title"),
                            publisher = l.optString("publisher"),
                            url = l.optString("url"),
                            category = runCatching { SourceCategory.valueOf(l.optString("category")) }
                                .getOrDefault(SourceCategory.JOURNALISM),
                            perspectiveId = l.optString("perspectiveId"),
                            perspectiveEn = l.optString("perspectiveEn")
                        )
                    )
                }
            }
        }
        return EditorialArticle(
            id = obj.getString("id"),
            environment = runCatching { BriefingEnvironment.valueOf(obj.optString("environment")) }
                .getOrDefault(BriefingEnvironment.GENERAL),
            cadence = runCatching { CadenceFilter.valueOf(obj.optString("cadence")) }
                .getOrDefault(CadenceFilter.DAILY),
            pillarId = obj.optString("pillarId"),
            pillarEn = obj.optString("pillarEn"),
            institutionBadge = obj.optString("institutionBadge"),
            accentKey = obj.optString("accentKey", "red"),
            headlineId = obj.optString("headlineId"),
            headlineEn = obj.optString("headlineEn"),
            subheadlineId = obj.optString("subheadlineId"),
            subheadlineEn = obj.optString("subheadlineEn"),
            leadSummaryId = obj.optString("leadSummaryId"),
            leadSummaryEn = obj.optString("leadSummaryEn"),
            bodyMarkdownId = obj.optString("bodyMarkdownId"),
            bodyMarkdownEn = obj.optString("bodyMarkdownEn"),
            evidencePoints = evidences,
            whatToWatchNextId = obj.optString("whatToWatchNextId"),
            whatToWatchNextEn = obj.optString("whatToWatchNextEn"),
            readMinutes = obj.optInt("readMinutes", 3).coerceAtLeast(1),
            editionCycle = runCatching { EditionCycle.valueOf(obj.optString("editionCycle")) }
                .getOrDefault(currentCycleWib()),
            isDemonstration = false,
            alternativeLinks = links,
            imageUrl = obj.optString("imageUrl", "").ifBlank { null },
            sourceUrl = obj.optString("sourceUrl", "").ifBlank { null },
            publishedAtDisplay = obj.optString("publishedAtDisplay", "").ifBlank { null },
            languageTag = obj.optString("languageTag", "both")
        )
    }

    private fun extractImageUrl(xmlElement: org.jsoup.nodes.Element, htmlDesc: org.jsoup.nodes.Document): String? {
        val candidates = listOf(
            xmlElement.selectFirst("media|content")?.attr("url"),
            xmlElement.selectFirst("media|thumbnail")?.attr("url"),
            xmlElement.selectFirst("enclosure[type^=image]")?.attr("url"),
            xmlElement.selectFirst("enclosure")?.attr("url"),
            htmlDesc.selectFirst("img")?.attr("src")
        )
        return candidates
            .mapNotNull { it?.trim() }
            .firstOrNull { it.startsWith("https://", ignoreCase = true) && !it.contains("pixel") && !it.contains("1x1") }
    }

    private fun extractDomain(url: String): String {
        return url.substringAfter("://").substringBefore("/").removePrefix("www.")
    }

    private fun cleanText(input: String): String {
        return Jsoup.parse(input).text().replace(Regex("\\s+"), " ").trim()
    }

    private fun currentCycleWib(): EditionCycle {
        val hour = Calendar.getInstance(TimeZone.getTimeZone("Asia/Jakarta")).get(Calendar.HOUR_OF_DAY)
        return when {
            hour in 6..13 -> EditionCycle.MORNING_06
            hour in 14..21 -> EditionCycle.AFTERNOON_14
            else -> EditionCycle.EVENING_22
        }
    }

    private fun formatGdeltDate(raw: String): String {
        if (raw.length < 15) return "Terkini"
        return runCatching {
            val parser = SimpleDateFormat("yyyyMMdd'T'HHmmss'Z'", Locale.US).apply {
                timeZone = TimeZone.getTimeZone("UTC")
            }
            val parsed = parser.parse(raw) ?: return "Terkini"
            SimpleDateFormat("d MMM · HH:mm 'WIB'", Locale.forLanguageTag("id-ID")).apply {
                timeZone = TimeZone.getTimeZone("Asia/Jakarta")
            }.format(parsed)
        }.getOrDefault("Terkini")
    }

    private fun formatPubDate(raw: String): String {
        val trimmed = raw.trim()
        if (trimmed.isBlank()) return "Terkini"
        val patterns = listOf(
            "EEE, dd MMM yyyy HH:mm:ss Z",
            "EEE, dd MMM yyyy HH:mm:ss zzz",
            "yyyy-MM-dd'T'HH:mm:ss'Z'",
            "yyyy-MM-dd'T'HH:mm:ssXXX",
            "yyyy-MM-dd"
        )
        for (pattern in patterns) {
            val parsed: Date? = runCatching {
                SimpleDateFormat(pattern, Locale.US).parse(trimmed)
            }.getOrNull()
            if (parsed != null) {
                val out = SimpleDateFormat("d MMM · HH:mm 'WIB'", Locale.forLanguageTag("id-ID")).apply {
                    timeZone = TimeZone.getTimeZone("Asia/Jakarta")
                }
                return out.format(parsed)
            }
        }
        return trimmed.take(16)
    }

    private fun <T> interleaveLists(lists: List<List<T>>): List<T> {
        val maxLen = lists.maxOfOrNull { it.size } ?: 0
        val out = mutableListOf<T>()
        for (i in 0 until maxLen) {
            for (list in lists) {
                list.getOrNull(i)?.let { out.add(it) }
            }
        }
        return out
    }
}
