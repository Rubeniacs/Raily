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
import org.jsoup.nodes.Document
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
 * Fetches live news and institutional documents exclusively from open sources,
 * while strictly sanitizing HTML, WordPress shortcodes, wiki markup, and raw code artifacts
 * so the user sees only clean editorial journalism — never developer/API plumbing.
 */
object LiveEditorialFetcher {

    private val client: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(10, TimeUnit.SECONDS)
        .readTimeout(14, TimeUnit.SECONDS)
        .callTimeout(18, TimeUnit.SECONDS)
        .followRedirects(true)
        .build()

    private const val USER_AGENT = "RailyReader/1.0 (https://github.com/Rubeniacs/Raily)"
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
                throw IllegalStateException("HTTP ${resp.code}")
            }
            val body = resp.body ?: throw IllegalStateException("Empty response")
            val source = body.source()
            source.request(MAX_FEED_BYTES.toLong() + 1L)
            if (source.buffer.size > MAX_FEED_BYTES) {
                throw IllegalStateException("Response exceeded safety limit")
            }
            return source.readUtf8()
        }
    }

    suspend fun fetchLiveEditorialBundleJson(): String = withContext(Dispatchers.IO) {
        coroutineScope {
            val gdeltIdJob = async {
                runCatching {
                    val raw = fetchHttpsText(
                        "https://api.gdeltproject.org/api/v2/doc/doc?query=(ekonomi%20OR%20pemerintah%20OR%20kebijakan%20OR%20Indonesia%20OR%20dunia)%20sourcelang:indonesian&mode=ArtList&maxrecords=8&sort=DateDesc&format=json"
                    )
                    parseGdeltJsonToEditorial(
                        rawJson = raw,
                        pillarId = "INDONESIA",
                        pillarEn = "INDONESIA",
                        accentKey = "red",
                        languageTag = "id",
                        limit = 5
                    )
                }.getOrDefault(emptyList())
            }

            val gdeltGlobalJob = async {
                runCatching {
                    val raw = fetchHttpsText(
                        "https://api.gdeltproject.org/api/v2/doc/doc?query=(economy%20OR%20geopolitics%20OR%20parliament%20OR%20%22central%20bank%22%20OR%20policy)%20sourcelang:eng&mode=ArtList&maxrecords=8&sort=DateDesc&format=json"
                    )
                    parseGdeltJsonToEditorial(
                        rawJson = raw,
                        pillarId = "DUNIA",
                        pillarEn = "WORLD",
                        accentKey = "teal",
                        languageTag = "en",
                        limit = 5
                    )
                }.getOrDefault(emptyList())
            }

            val globalVoicesIdJob = async {
                runCatching {
                    parseRssFeed(
                        xml = fetchHttpsText("https://id.globalvoices.org/feed/"),
                        environment = BriefingEnvironment.GENERAL,
                        cadence = CadenceFilter.DAILY,
                        pillarId = "INDONESIA & ASIA",
                        pillarEn = "INDONESIA & ASIA",
                        publisher = "Global Voices Indonesia",
                        accentKey = "emerald",
                        languageTag = "id",
                        sourceCategory = SourceCategory.JOURNALISM,
                        epistemicClass = EpistemicClass.VERIFIED_FACT,
                        limit = 5
                    )
                }.getOrDefault(emptyList())
            }

            val globalVoicesGlobalJob = async {
                runCatching {
                    parseRssFeed(
                        xml = fetchHttpsText("https://globalvoices.org/feed/"),
                        environment = BriefingEnvironment.GENERAL,
                        cadence = CadenceFilter.DAILY,
                        pillarId = "INTERNASIONAL",
                        pillarEn = "INTERNATIONAL",
                        publisher = "Global Voices",
                        accentKey = "navy",
                        languageTag = "en",
                        sourceCategory = SourceCategory.JOURNALISM,
                        epistemicClass = EpistemicClass.VERIFIED_FACT,
                        limit = 5
                    )
                }.getOrDefault(emptyList())
            }

            val wikinewsJob = async {
                runCatching {
                    parseRssFeed(
                        xml = fetchHttpsText(
                            "https://en.wikinews.org/w/index.php?title=Special:NewsFeed&feed=rss&categories=Published&namespace=0&count=10&ordermethod=categoryadd"
                        ),
                        environment = BriefingEnvironment.GENERAL,
                        cadence = CadenceFilter.DAILY,
                        pillarId = "BERITA DUNIA",
                        pillarEn = "WORLD NEWS",
                        publisher = "Wikinews",
                        accentKey = "plum",
                        languageTag = "both",
                        sourceCategory = SourceCategory.JOURNALISM,
                        epistemicClass = EpistemicClass.VERIFIED_FACT,
                        limit = 4
                    )
                }.getOrDefault(emptyList())
            }

            val federalRegisterJob = async {
                runCatching {
                    parseFederalRegisterJson(
                        fetchHttpsText("https://www.federalregister.gov/api/v1/documents.json?per_page=5&order=newest")
                    )
                }.getOrDefault(emptyList())
            }

            val congressJob = async {
                runCatching {
                    parseCongressBillsRss(
                        fetchHttpsText("https://www.congress.gov/rss/most-viewed-bills.xml")
                    )
                }.getOrDefault(emptyList())
            }

            val convIdJob = async {
                runCatching {
                    parseAtomFeed(
                        xml = fetchHttpsText("https://theconversation.com/id/articles.atom"),
                        environment = BriefingEnvironment.PERSONAL,
                        cadence = CadenceFilter.MONTHLY,
                        pillarId = "ESAI & RISET",
                        pillarEn = "ESSAYS & RESEARCH",
                        publisher = "The Conversation Indonesia",
                        accentKey = "navy",
                        languageTag = "id",
                        sourceCategory = SourceCategory.ACADEMIC,
                        epistemicClass = EpistemicClass.ACADEMIC_FINDING,
                        limit = 6
                    )
                }.getOrDefault(emptyList())
            }

            val convGlobalJob = async {
                runCatching {
                    parseAtomFeed(
                        xml = fetchHttpsText("https://theconversation.com/global/home-page.atom"),
                        environment = BriefingEnvironment.PERSONAL,
                        cadence = CadenceFilter.MONTHLY,
                        pillarId = "GAGASAN GLOBAL",
                        pillarEn = "GLOBAL IDEAS",
                        publisher = "The Conversation",
                        accentKey = "teal",
                        languageTag = "en",
                        sourceCategory = SourceCategory.ACADEMIC,
                        epistemicClass = EpistemicClass.ACADEMIC_FINDING,
                        limit = 6
                    )
                }.getOrDefault(emptyList())
            }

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
                    globalVoicesIdJob.await(),
                    gdeltIdJob.await(),
                    federalRegisterJob.await(),
                    congressJob.await(),
                    globalVoicesGlobalJob.await(),
                    gdeltGlobalJob.await(),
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
                throw IllegalStateException("Tidak dapat terhubung ke internet saat ini.")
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
            val title = sanitizeEditorialText(obj.optString("title", ""))
            if (!url.startsWith("https://", ignoreCase = true) || title.length < 12 || !seenUrls.add(url)) continue

            val domain = obj.optString("domain", "").trim().ifBlank { extractDomain(url) }
            val imageUrl = obj.optString("socialimage", "").trim().takeIf { it.startsWith("https://", ignoreCase = true) }
            val seenRaw = obj.optString("seendate", "").trim()
            val seenDisplay = formatGdeltDate(seenRaw)
            val country = obj.optString("sourcecountry", if (languageTag == "id") "Indonesia" else "Internasional").trim()

            val leadId = "Laporan dari $domain ($country) — dipublikasikan $seenDisplay."
            val leadEn = "Report from $domain ($country) — published $seenDisplay."
            val bodyId = "Ketuk tombol Baca Artikel Lengkap di atas untuk membaca isi berita secara penuh, atau buka halaman penerbit asli di bawah."
            val bodyEn = "Tap Read Full Article above to view the complete report, or visit the original publisher page below."

            out.add(
                EditorialArticle(
                    id = "live_wire_${url.hashCode()}",
                    environment = BriefingEnvironment.GENERAL,
                    cadence = CadenceFilter.DAILY,
                    pillarId = pillarId,
                    pillarEn = pillarEn,
                    institutionBadge = "$domain · $seenDisplay",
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
                            textId = "Dipublikasikan oleh $domain ($seenDisplay).",
                            textEn = "Published by $domain ($seenDisplay).",
                            sourceRef = domain
                        )
                    ),
                    whatToWatchNextId = "Bandingkan laporan ini dengan pemberitaan dari sumber pembanding di bawah.",
                    whatToWatchNextEn = "Compare this dispatch with original source records below.",
                    readMinutes = 3,
                    editionCycle = cycle,
                    isDemonstration = false,
                    alternativeLinks = listOf(
                        AlternativeSourceLink(
                            title = title,
                            publisher = domain,
                            url = url,
                            category = SourceCategory.JOURNALISM,
                            perspectiveId = "Laporan asli dari redaksi $domain.",
                            perspectiveEn = "Original report from $domain."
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
            val text = sanitizeEditorialText(ev.optString("text", ""))
            if (text.length < 16) continue
            val year = ev.optInt("year", 0)
            val yearLabel = if (year < 0) "${-year} SM" else if (year > 0) "$year" else "Sejarah"
            val pages = ev.optJSONArray("pages")
            val firstPage = if (pages != null && pages.length() > 0) pages.optJSONObject(0) else null
            val pageTitle = sanitizeEditorialText(
                firstPage?.optString("normalizedtitle", firstPage.optString("title", text.take(56))) ?: text.take(56)
            )
            val extract = sanitizeEditorialText(firstPage?.optString("extract", text) ?: text)
            val pageUrl = firstPage?.optJSONObject("content_urls")?.optJSONObject("desktop")?.optString("page", "")?.trim().orEmpty()
            val thumbUrl = firstPage?.optJSONObject("thumbnail")?.optString("source", "")?.trim()
                ?.takeIf { it.startsWith("https://", ignoreCase = true) }
            if (!pageUrl.startsWith("https://", ignoreCase = true)) continue

            out.add(
                EditorialArticle(
                    id = "live_hist_${year}_${pageUrl.hashCode()}",
                    environment = BriefingEnvironment.PERSONAL,
                    cadence = CadenceFilter.MONTHLY,
                    pillarId = "SEJARAH",
                    pillarEn = "HISTORY",
                    institutionBadge = "Almanak Sejarah · $yearLabel",
                    accentKey = "ochre",
                    headlineId = "$yearLabel: $pageTitle",
                    headlineEn = "$yearLabel: $pageTitle",
                    subheadlineId = text,
                    subheadlineEn = text,
                    leadSummaryId = text,
                    leadSummaryEn = text,
                    bodyMarkdownId = extract,
                    bodyMarkdownEn = extract,
                    evidencePoints = listOf(
                        EvidencePoint(
                            epistemicClass = EpistemicClass.ACADEMIC_FINDING,
                            textId = "Catatan sejarah untuk peristiwa tahun $yearLabel.",
                            textEn = "Historical record for the year $yearLabel.",
                            sourceRef = "Wikipedia"
                        )
                    ),
                    whatToWatchNextId = "Telusuri tautan sumber di bawah untuk daftar pustaka sejarah lebih lanjut.",
                    whatToWatchNextEn = "Follow the source link below for historical references and further reading.",
                    readMinutes = 3,
                    editionCycle = cycle,
                    isDemonstration = false,
                    alternativeLinks = listOf(
                        AlternativeSourceLink(
                            title = pageTitle,
                            publisher = "Wikipedia",
                            url = pageUrl,
                            category = SourceCategory.ACADEMIC,
                            perspectiveId = "Entri ensiklopedia lengkap beserta daftar referensi sejarah.",
                            perspectiveEn = "Complete historical encyclopedia entry and bibliography."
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
            val title = sanitizeEditorialText(el.selectFirst("title")?.text().orEmpty())
            val link = el.selectFirst("link")?.text()?.trim().orEmpty()
                .ifBlank { el.selectFirst("guid")?.text()?.trim().orEmpty() }
            if (title.length < 10 || !link.startsWith("https://", ignoreCase = true)) continue

            val rawContent = el.selectFirst("content|encoded")?.text().orEmpty()
                .ifBlank { el.selectFirst("description")?.text().orEmpty() }
            val htmlDoc = cleanHtmlDocument(rawContent)
            val imageUrl = extractImageUrl(el, htmlDoc)

            val paragraphs = extractCleanParagraphs(htmlDoc)
            val summary = paragraphs.firstOrNull { !it.startsWith("#") && !it.startsWith(">") }?.take(320)
                ?: sanitizeEditorialText(htmlDoc.text()).ifBlank { title }.take(320)
            val bodyProse = if (paragraphs.size >= 2) {
                paragraphs.joinToString("\n\n").take(5000)
            } else {
                summary
            }
            val pubDateDisplay = formatPubDate(el.selectFirst("pubDate")?.text().orEmpty())
            val wordCount = bodyProse.split(Regex("\\s+")).count { it.isNotBlank() }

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
                    bodyMarkdownId = bodyProse,
                    bodyMarkdownEn = bodyProse,
                    evidencePoints = listOf(
                        EvidencePoint(
                            epistemicClass = epistemicClass,
                            textId = "Laporan diterbitkan oleh $publisher pada $pubDateDisplay.",
                            textEn = "Report published by $publisher on $pubDateDisplay.",
                            sourceRef = publisher
                        )
                    ),
                    whatToWatchNextId = "Ketuk Baca Artikel Lengkap atau telusuri tautan sumber di bawah untuk versi utuh.",
                    whatToWatchNextEn = "Tap Read Full Article or follow the source link below for the complete dispatch.",
                    readMinutes = (wordCount / 185).coerceIn(2, 10),
                    editionCycle = cycle,
                    isDemonstration = false,
                    alternativeLinks = listOf(
                        AlternativeSourceLink(
                            title = title,
                            publisher = publisher,
                            url = link,
                            category = sourceCategory,
                            perspectiveId = "Laporan asli dari $publisher ($pubDateDisplay).",
                            perspectiveEn = "Original dispatch from $publisher ($pubDateDisplay)."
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
            val title = sanitizeEditorialText(entry.selectFirst("title")?.text().orEmpty())
            val link = entry.select("link[rel=alternate]").firstOrNull()?.attr("href")?.trim().orEmpty()
                .ifBlank { entry.selectFirst("link")?.attr("href")?.trim().orEmpty() }
            if (title.length < 10 || !link.startsWith("https://", ignoreCase = true)) continue

            val author = sanitizeEditorialText(entry.selectFirst("author > name")?.text().orEmpty())
            val pubRaw = entry.selectFirst("published")?.text().orEmpty()
                .ifBlank { entry.selectFirst("updated")?.text().orEmpty() }
            val pubDateDisplay = formatPubDate(pubRaw)

            val rawContentHtml = entry.selectFirst("content")?.text().orEmpty()
                .ifBlank { entry.selectFirst("summary")?.text().orEmpty() }
            val contentDoc = cleanHtmlDocument(rawContentHtml)
            val imageUrl = extractImageUrl(entry, contentDoc)

            val paragraphs = extractCleanParagraphs(contentDoc)
            val summary = paragraphs.firstOrNull { !it.startsWith("#") && !it.startsWith(">") }?.take(300)
                ?: sanitizeEditorialText(contentDoc.text()).take(300)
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
                            textId = if (author.isNotBlank()) "Esai ditulis oleh $author melalui $publisher ($pubDateDisplay)."
                            else "Esai diterbitkan oleh $publisher ($pubDateDisplay).",
                            textEn = if (author.isNotBlank()) "Essay authored by $author via $publisher ($pubDateDisplay)."
                            else "Essay published by $publisher ($pubDateDisplay).",
                            sourceRef = publisher
                        )
                    ),
                    whatToWatchNextId = "Telusuri tautan sumber di bawah untuk daftar referensi akademik dan profil penulis.",
                    whatToWatchNextEn = "Explore the source link below for academic citations and author credentials.",
                    readMinutes = readMins,
                    editionCycle = cycle,
                    isDemonstration = false,
                    alternativeLinks = listOf(
                        AlternativeSourceLink(
                            title = title,
                            publisher = publisher,
                            url = link,
                            category = sourceCategory,
                            perspectiveId = "Naskah lengkap beserta referensi riset di $publisher.",
                            perspectiveEn = "Complete essay with scholarly citations on $publisher."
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
            val title = sanitizeEditorialText(item.optString("title", ""))
            val htmlUrl = item.optString("html_url", "").trim()
            if (title.length < 10 || !htmlUrl.startsWith("https://")) continue

            val rawType = sanitizeEditorialText(item.optString("type", "Notice"))
            val pubDate = item.optString("publication_date", "Terbaru")
            val docNum = item.optString("document_number", "")
            val abstractText = sanitizeEditorialText(item.optString("abstract", ""))
                .ifBlank { "Dokumen resmi Federal Register ($rawType) nomor $docNum." }

            val agenciesArr = item.optJSONArray("agencies")
            val agencies = buildList {
                if (agenciesArr != null) {
                    for (j in 0 until agenciesArr.length()) {
                        val name = sanitizeEditorialText(agenciesArr.optJSONObject(j)?.optString("name", "").orEmpty())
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
                append(abstractText)
                append("\n\n")
                append("Lembaga penanggung jawab: $agencies. ")
                append("Status dokumen: $stageLabelId ($rawType), diterbitkan pada $pubDate")
                if (docNum.isNotBlank()) append(" dengan nomor berkas $docNum.") else append(".")
            }
            val bodyEn = buildString {
                append(abstractText)
                append("\n\n")
                append("Responsible agency: $agencies. Filing type: $rawType, published $pubDate")
                if (docNum.isNotBlank()) append(" (Document $docNum).") else append(".")
            }

            out.add(
                EditorialArticle(
                    id = "live_fedreg_${docNum.ifBlank { htmlUrl.hashCode().toString() }}",
                    environment = BriefingEnvironment.GENERAL,
                    cadence = CadenceFilter.DAILY,
                    pillarId = "REGULASI & EKSEKUTIF AS",
                    pillarEn = "US EXECUTIVE & POLICY",
                    institutionBadge = "$agencies · $pubDate",
                    accentKey = "navy",
                    headlineId = title,
                    headlineEn = title,
                    subheadlineId = abstractText.take(260),
                    subheadlineEn = abstractText.take(260),
                    leadSummaryId = abstractText,
                    leadSummaryEn = abstractText,
                    bodyMarkdownId = bodyId,
                    bodyMarkdownEn = bodyEn,
                    evidencePoints = listOf(
                        EvidencePoint(
                            epistemicClass = EpistemicClass.VERIFIED_FACT,
                            textId = "Tercatat resmi di Federal Register ($rawType, $pubDate) oleh $agencies.",
                            textEn = "Officially filed in the Federal Register ($rawType, $pubDate) by $agencies.",
                            sourceRef = "Federal Register"
                        )
                    ),
                    whatToWatchNextId = "Pantau masa komentar publik, tanggal berlaku efektif, dan potensi tinjauan pengadilan federal.",
                    whatToWatchNextEn = "Watch public comment periods, effective dates, and potential federal court review.",
                    readMinutes = 3,
                    editionCycle = cycle,
                    isDemonstration = false,
                    executiveTracker = ExecutiveActionTracker(
                        actionTypeId = stageLabelId,
                        actionTypeEn = rawType,
                        agency = agencies,
                        legalAuthority = if (docNum.isNotBlank()) "Federal Register No. $docNum" else "Federal Register",
                        stagesId = listOf("Usulan / Notice", "Komentar Publik", "Aturan Final / Arahan", "Implementasi"),
                        stagesEn = listOf("Proposed / Notice", "Public Comment", "Final Rule / Directive", "Implementation"),
                        currentStageIndex = stageIdx,
                        courtChallengeId = "Periksa berkas asli Federal Register untuk pembaruan tanggal berlaku efektif.",
                        courtChallengeEn = "Check the original Federal Register filing for current effective dates."
                    ),
                    alternativeLinks = listOf(
                        AlternativeSourceLink(
                            title = if (docNum.isNotBlank()) "Federal Register No. $docNum" else title,
                            publisher = "Federal Register",
                            url = htmlUrl,
                            category = SourceCategory.PRIMARY_GOV,
                            perspectiveId = "Teks resmi pemerintah federal Amerika Serikat.",
                            perspectiveEn = "Official primary US federal government filing."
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
            val billNum = sanitizeEditorialText(a.text())
            val fullText = sanitizeEditorialText(li.text())
            if (!href.startsWith("https://") || billNum.isBlank()) null else Triple(billNum, fullText, href)
        }
        if (bills.isEmpty()) return emptyList()

        val top = bills.first()
        val billListMd = bills.joinToString("\n") { (_, text, _) -> "- $text" }

        return listOf(
            EditorialArticle(
                id = "live_congress_top_${top.first.replace(Regex("[^A-Za-z0-9]"), "")}",
                environment = BriefingEnvironment.GENERAL,
                cadence = CadenceFilter.DAILY,
                pillarId = "KONGRES AS",
                pillarEn = "US CONGRESS",
                institutionBadge = "United States Congress · $pubDate",
                accentKey = "red",
                headlineId = "Kongres AS: ${top.second} dan RUU Paling Disorot",
                headlineEn = "US Congress: ${top.second} Among Most-Tracked Bills",
                subheadlineId = "Rancangan undang-undang yang paling banyak ditelusuri di Kongres AS. Seluruh RUU yang tercantum masih dalam proses legislasi dan belum menjadi undang-undang berlaku.",
                subheadlineEn = "Most-tracked active legislation in the US Congress. Introduced or committee-stage bills are not enacted statutes unless signed into law.",
                leadSummaryId = "Daftar rancangan undang-undang yang paling banyak diikuti di Kongres Amerika Serikat pekan ini, dipimpin oleh ${top.second}.",
                leadSummaryEn = "Most-tracked legislative bills in the United States Congress this week, led by ${top.second}.",
                bodyMarkdownId = "## RUU Aktif Terpantau\n\n$billListMd\n\nSuatu RUU harus melewati komite, pemungutan suara di House dan Senate, serta tanda tangan Presiden sebelum menjadi undang-undang berlaku (Public Law).",
                bodyMarkdownEn = "## Active Bills Tracked\n\n$billListMd\n\nA bill must clear committee, pass both the House and Senate, and be signed by the President before becoming Public Law.",
                evidencePoints = listOf(
                    EvidencePoint(
                        epistemicClass = EpistemicClass.VERIFIED_FACT,
                        textId = "Daftar RUU tercatat pada arsip resmi Kongres Amerika Serikat ($pubDate).",
                        textEn = "Bill docket recorded by the United States Congress ($pubDate).",
                        sourceRef = "Congress.gov"
                    )
                ),
                whatToWatchNextId = "Buka catatan resmi tiap RUU untuk memeriksa rujukan komite, jadwal markup, dan estimasi fiskal Congressional Budget Office.",
                whatToWatchNextEn = "Inspect each official bill record for committee referrals, markups, and Congressional Budget Office cost estimates.",
                readMinutes = 3,
                editionCycle = cycle,
                isDemonstration = false,
                legislativeTracker = LegislativeTracker(
                    billNumber = top.first,
                    congressSession = "119th Congress",
                    chamber = if (top.first.startsWith("S")) "U.S. Senate" else "U.S. House of Representatives",
                    committee = "Congressional Legislative Docket",
                    sponsor = "United States Congress",
                    stagesId = listOf("Pengajuan RUU", "Komite & Markup", "Paripurna 1 Kamar", "Kedua Kamar", "Public Law"),
                    stagesEn = listOf("Introduced", "Committee", "Passed 1 Chamber", "Both Chambers", "Public Law"),
                    currentStageIndex = 1,
                    isEnactedLaw = false,
                    cboSummaryId = "Periksa catatan resmi RUU untuk skor fiskal Congressional Budget Office terbaru.",
                    cboSummaryEn = "Inspect the official bill record for the latest Congressional Budget Office score.",
                    nextStepId = "Menunggu aksi komite atau penjadwalan lantai DPR/Senat AS.",
                    nextStepEn = "Awaiting committee action or floor scheduling."
                ),
                alternativeLinks = bills.take(3).map { (num, text, url) ->
                    AlternativeSourceLink(
                        title = "$num — Catatan Resmi Kongres AS",
                        publisher = "Congress.gov",
                        url = url,
                        category = SourceCategory.PRIMARY_GOV,
                        perspectiveId = "Catatan legislasi resmi untuk $text.",
                        perspectiveEn = "Official legislative record for $text."
                    )
                },
                sourceUrl = top.third,
                publishedAtDisplay = pubDate,
                languageTag = "both"
            )
        )
    }

    /**
     * Strips raw HTML tags, scripts, styles, figures, WordPress shortcodes, wiki markup,
     * backticks, and double-encoded HTML entities so zero weird code leaks into readable prose.
     */
    fun sanitizeEditorialText(input: String): String {
        if (input.isBlank()) return ""
        var text = input
        // Strip HTML comments before parsing
        text = text.replace(Regex("<!--.*?-->", RegexOption.DOT_MATCHES_ALL), " ")
        // Two-pass Jsoup unescape handles double-encoded entities (&amp;#8217; / &lt;p&gt;)
        val firstDoc = Jsoup.parseBodyFragment(text)
        firstDoc.select("script, style, noscript, iframe, svg, form, nav, footer, aside, button").remove()
        text = firstDoc.text()
        if (text.contains('<') || text.contains('&')) {
            val secondDoc = Jsoup.parseBodyFragment(text)
            secondDoc.select("script, style, noscript, iframe, svg").remove()
            text = secondDoc.text()
        }
        // Strip WordPress shortcodes ([caption ...], [/caption], [embed], […])
        text = text.replace(Regex("\\[/?[a-zA-Z0-9_-]+(?:\\s+[^\\]]*)?\\]"), " ")
        text = text.replace("[…]", "…").replace("[...]", "…")
        // Strip MediaWiki template/category markup ({{...}}, [[File:...]])
        text = text.replace(Regex("\\{\\{.*?\\}\\}", RegexOption.DOT_MATCHES_ALL), " ")
        text = text.replace(Regex("\\[\\[(?:File|Image|Category):[^\\]]+\\]\\]", RegexOption.IGNORE_CASE), " ")
        // Strip license boilerplate & CC-BY / CC.BY / 3.0 / 4.0 badges & open-source technical mentions
        text = text.replace(Regex("\\(?\\bCC[.\\-_\\s]*BY(?:[.\\-_\\s]*(?:SA|NC|ND))*[.\\-_\\s]*[0-9.oO]*\\)?", RegexOption.IGNORE_CASE), " ")
        text = text.replace(Regex("\\(?Creative\\s+Commons[^).;\\n]*\\)?", RegexOption.IGNORE_CASE), " ")
        text = text.replace(Regex("(?i)\\b(?:dilisensikan di bawah|licensed under|republished from|diterbitkan kembali dari)[^.\\n]*"), " ")
        // Strip inline markdown code backticks
        text = text.replace("`", "")
        text = text.replace(Regex("\\s+"), " ").trim()
        return text
    }

    private fun cleanHtmlDocument(rawHtml: String): Document {
        var html = rawHtml
            .replace(Regex("<!--.*?-->", RegexOption.DOT_MATCHES_ALL), " ")
            .replace(Regex("\\[/?[a-zA-Z0-9_-]+(?:\\s+[^\\]]*)?\\]"), " ")
        val doc = Jsoup.parseBodyFragment(html)
        doc.select("script, style, noscript, iframe, svg, form, nav, footer, aside, button, figure, figcaption, .sharedaddy, .jp-relatedposts").remove()
        return doc
    }

    private fun extractCleanParagraphs(doc: Document): List<String> {
        val rawNodes = doc.select("p, h2, h3, blockquote")
        val result = mutableListOf<String>()
        for (node in rawNodes) {
            val tag = node.tagName().lowercase(Locale.US)
            val txt = sanitizeEditorialText(node.text())
            val minLen = if (tag == "h2" || tag == "h3") 4 else 20
            if (txt.length < minLen) continue
            // Skip boilerplate RSS footers & promotional lines
            val lowered = txt.lowercase(Locale.US)
            if (lowered.startsWith("the post ") && lowered.contains("appeared first on")) continue
            if (lowered.startsWith("written by ") && txt.length < 80) continue
            if (lowered.contains("creative commons") || lowered.contains("cc by") || lowered.contains("cc-by")) continue
            val formatted = when (tag) {
                "h2" -> "## $txt"
                "h3" -> "### $txt"
                "blockquote" -> "> $txt"
                else -> txt
            }
            if (result.lastOrNull() != formatted) {
                result.add(formatted)
            }
            if (result.size >= 18) break
        }
        return result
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

    private fun extractImageUrl(xmlElement: org.jsoup.nodes.Element, htmlDesc: Document): String? {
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
