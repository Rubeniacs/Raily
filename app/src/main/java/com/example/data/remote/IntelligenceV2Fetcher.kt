package com.example.data.remote

import com.example.domain.AppLanguage
import com.example.domain.BriefingSection
import com.example.domain.CadenceFilter
import com.example.domain.CompanyProjectDossier
import com.example.domain.EditorialTier
import com.example.domain.PermanentQuestions150Catalog
import com.example.domain.ScientificDossier
import com.example.domain.TechProjectStage
import com.example.domain.V2BriefingItem
import com.example.domain.V2DailyEdition
import com.example.domain.VerificationStatus
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONArray
import org.json.JSONObject
import org.jsoup.Jsoup
import org.jsoup.nodes.Element
import org.jsoup.parser.Parser
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import java.util.concurrent.TimeUnit

/**
 * Curates a rich, interleaved, single-page scrolling editorial feed with authentic
 * Bahasa Indonesia (`contentLang = "id"`) and English (`contentLang = "en"`) streams,
 * multi-paragraph clean prose extraction, automatic image discovery, and human-friendly dates.
 */
object IntelligenceV2Fetcher {

    private val client: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(9, TimeUnit.SECONDS)
        .readTimeout(14, TimeUnit.SECONDS)
        .callTimeout(18, TimeUnit.SECONDS)
        .followRedirects(true)
        .build()

    private const val USER_AGENT = "RailyReader/2.0 (https://github.com/Rubeniacs/Raily)"
    private const val MAX_BYTES = 2 * 1024 * 1024

    private fun fetchHttpsText(url: String, bearerToken: String = ""): String {
        require(url.startsWith("https://", ignoreCase = true)) { "Blocked non-HTTPS URL" }
        val builder = Request.Builder()
            .url(url)
            .header("User-Agent", USER_AGENT)
            .header("Accept", "application/json, application/atom+xml, application/rss+xml, application/xml, text/xml;q=0.9, */*;q=0.8")
        if (bearerToken.isNotBlank()) {
            builder.header("Authorization", "Bearer ${bearerToken.trim()}")
        }
        client.newCall(builder.build()).execute().use { resp ->
            if (!resp.isSuccessful) throw IllegalStateException("HTTP ${resp.code}")
            val body = resp.body ?: throw IllegalStateException("Empty body")
            val source = body.source()
            source.request(MAX_BYTES.toLong() + 1L)
            if (source.buffer.size > MAX_BYTES) throw IllegalStateException("Payload cap exceeded")
            return source.readUtf8()
        }
    }

    suspend fun fetchFromBackend(baseUrl: String, bearerToken: String = ""): V2DailyEdition =
        withContext(Dispatchers.IO) {
            val cleanBase = baseUrl.trim().trimEnd('/')
            val raw = fetchHttpsText("$cleanBase/v1/briefing/today", bearerToken)
            parseBackendV2Json(raw)
        }

    fun parseBackendV2Json(rawJson: String): V2DailyEdition {
        val root = JSONObject(rawJson)
        val arr = root.optJSONArray("items") ?: JSONArray()
        val items = mutableListOf<V2BriefingItem>()
        for (i in 0 until arr.length()) {
            val obj = arr.optJSONObject(i) ?: continue
            parseBriefingItemJson(obj)?.let { items.add(it) }
        }
        return V2DailyEdition(
            editionId = root.optString("edition_id", "v2_${System.currentTimeMillis()}"),
            editionDateLabel = root.optString("edition_date", todayIsoDate()),
            cycleLabel = root.optString("cycle_wib", currentCycleLabel()),
            monitoredQuestions = root.optInt("monitored_questions", 150),
            suppressedDuplicates = root.optInt("suppressed_duplicates", 0),
            fetchedAtMillis = System.currentTimeMillis(),
            items = items
        )
    }

    suspend fun fetchStandaloneV2Edition(): V2DailyEdition = withContext(Dispatchers.IO) {
        val todayIso = todayIsoDate()
        val rawCandidates = coroutineScope {
            // --- BAHASA INDONESIA NATIVE STREAM ---
            val convIdJob = async {
                runCatching {
                    fetchAtomCandidates(
                        url = "https://theconversation.com/id/articles.atom",
                        sourceName = "The Conversation Indonesia",
                        categoryHint = "D",
                        defaultSection = BriefingSection.RESEARCH_DESK,
                        todayIso = todayIso,
                        contentLang = "id",
                        cadence = CadenceFilter.MONTHLY,
                        limit = 16
                    )
                }.getOrDefault(emptyList())
            }
            val gvIdJob = async {
                runCatching {
                    fetchGenericRssCandidates(
                        url = "https://id.globalvoices.org/feed/",
                        sourceName = "Laporan Internasional",
                        categoryHint = "C",
                        defaultSection = BriefingSection.WORLD_TODAY,
                        todayIso = todayIso,
                        contentLang = "id",
                        limit = 12
                    )
                }.getOrDefault(emptyList())
            }
            val wikinewsIdJob = async {
                runCatching {
                    fetchGenericRssCandidates(
                        url = "https://id.wikinews.org/w/index.php?title=Istimewa:Umpan_berita&feed=rss&categories=Diterbitkan&namespace=0&count=12&ordermethod=categoryadd",
                        sourceName = "Warta Nusantara",
                        categoryHint = "C",
                        defaultSection = BriefingSection.WORLD_TODAY,
                        todayIso = todayIso,
                        contentLang = "id",
                        limit = 8
                    )
                }.getOrDefault(emptyList())
            }
            val openAlexIdJob = async {
                runCatching {
                    fetchOpenAlexCandidates(
                        todayIso = todayIso,
                        queryUrl = "https://api.openalex.org/works?filter=is_oa:true,language:id,type:article&sort=publication_date:desc&per-page=6",
                        contentLang = "id"
                    )
                }.getOrDefault(emptyList())
            }

            // --- ENGLISH NATIVE STREAM ---
            val convGlobalJob = async {
                runCatching {
                    fetchAtomCandidates(
                        url = "https://theconversation.com/global/articles.atom",
                        sourceName = "The Conversation",
                        categoryHint = "F",
                        defaultSection = BriefingSection.GLOBAL_DEV,
                        todayIso = todayIso,
                        contentLang = "en",
                        cadence = CadenceFilter.MONTHLY,
                        limit = 8
                    )
                }.getOrDefault(emptyList())
            }
            val congressJob = async { runCatching { fetchCongressCandidates(todayIso) }.getOrDefault(emptyList()) }
            val fedRegJob = async { runCatching { fetchFederalRegisterCandidates(todayIso) }.getOrDefault(emptyList()) }
            val fedReserveJob = async {
                runCatching {
                    fetchGenericRssCandidates(
                        url = "https://www.federalreserve.gov/feeds/press_monetary.xml",
                        sourceName = "Federal Reserve",
                        categoryHint = "B",
                        defaultSection = BriefingSection.ECONOMY_CAPITAL,
                        todayIso = todayIso,
                        contentLang = "en",
                        limit = 4
                    )
                }.getOrDefault(emptyList())
            }
            val wtoJob = async {
                runCatching {
                    fetchGenericRssCandidates(
                        url = "https://www.wto.org/library/rss/latest_news_e.xml",
                        sourceName = "World Trade Organization",
                        categoryHint = "F",
                        defaultSection = BriefingSection.GLOBAL_DEV,
                        todayIso = todayIso,
                        contentLang = "en",
                        limit = 4
                    )
                }.getOrDefault(emptyList())
            }
            val bisJob = async {
                runCatching {
                    fetchGenericRssCandidates(
                        url = "https://www.bis.org/doclist/bis_fsi_publs.rss",
                        sourceName = "Bank for International Settlements",
                        categoryHint = "F",
                        defaultSection = BriefingSection.ECONOMY_CAPITAL,
                        todayIso = todayIso,
                        contentLang = "en",
                        limit = 3
                    )
                }.getOrDefault(emptyList())
            }
            val boeJob = async {
                runCatching {
                    fetchGenericRssCandidates(
                        url = "https://www.bankofengland.co.uk/rss/news",
                        sourceName = "Bank of England",
                        categoryHint = "F",
                        defaultSection = BriefingSection.ECONOMY_CAPITAL,
                        todayIso = todayIso,
                        contentLang = "en",
                        limit = 3
                    )
                }.getOrDefault(emptyList())
            }
            val chinaJob = async {
                runCatching {
                    fetchGenericRssCandidates(
                        url = "https://english.www.gov.cn/rss/policies.xml",
                        sourceName = "State Council of China",
                        categoryHint = "E",
                        defaultSection = BriefingSection.LEGISLATIVE_WATCH,
                        todayIso = todayIso,
                        contentLang = "en",
                        limit = 4
                    )
                }.getOrDefault(emptyList())
            }
            val natureJob = async {
                runCatching { fetchNatureScienceCandidates(todayIso) }.getOrDefault(emptyList())
            }
            val nasaJob = async {
                runCatching {
                    fetchGenericRssCandidates(
                        url = "https://www.nasa.gov/news-release/feed/",
                        sourceName = "NASA",
                        categoryHint = "H",
                        defaultSection = BriefingSection.SCIENCE_TODAY,
                        todayIso = todayIso,
                        contentLang = "en",
                        limit = 4
                    )
                }.getOrDefault(emptyList())
            }
            val arxivJob = async { runCatching { fetchArxivCandidates(todayIso) }.getOrDefault(emptyList()) }
            val openAlexEnJob = async {
                runCatching {
                    fetchOpenAlexCandidates(
                        todayIso = todayIso,
                        queryUrl = "https://api.openalex.org/works?filter=is_oa:true,type:article&search=institutional+economics+OR+public+finance+OR+semiconductor+OR+neuroscience&sort=publication_date:desc&per-page=6",
                        contentLang = "en"
                    )
                }.getOrDefault(emptyList())
            }
            val techJob = async { runCatching { fetchTechCompanyCandidates(todayIso) }.getOrDefault(emptyList()) }
            val gvGlobalJob = async {
                runCatching {
                    fetchGenericRssCandidates(
                        url = "https://globalvoices.org/feed/",
                        sourceName = "World Dispatch",
                        categoryHint = "F",
                        defaultSection = BriefingSection.GLOBAL_DEV,
                        todayIso = todayIso,
                        contentLang = "en",
                        limit = 8
                    )
                }.getOrDefault(emptyList())
            }
            val wikinewsEnJob = async {
                runCatching {
                    fetchGenericRssCandidates(
                        url = "https://en.wikinews.org/w/index.php?title=Special:NewsFeed&feed=rss&categories=Published&namespace=0&count=8&ordermethod=categoryadd",
                        sourceName = "International Wire",
                        categoryHint = "F",
                        defaultSection = BriefingSection.GLOBAL_DEV,
                        todayIso = todayIso,
                        contentLang = "en",
                        limit = 5
                    )
                }.getOrDefault(emptyList())
            }

            convIdJob.await() +
                gvIdJob.await() +
                wikinewsIdJob.await() +
                openAlexIdJob.await() +
                techJob.await() +
                arxivJob.await() +
                openAlexEnJob.await() +
                fedRegJob.await() +
                congressJob.await() +
                fedReserveJob.await() +
                bisJob.await() +
                boeJob.await() +
                chinaJob.await() +
                natureJob.await() +
                nasaJob.await() +
                wtoJob.await() +
                convGlobalJob.await() +
                gvGlobalJob.await() +
                wikinewsEnJob.await()
        }

        buildCuratedEdition(rawCandidates, todayIso, maxItems = 96)
    }

    private fun fetchNatureScienceCandidates(todayIso: String): List<V2BriefingItem> {
        val xml = fetchHttpsText("https://www.nature.com/nature.rss")
        val doc = Jsoup.parse(xml, "", Parser.xmlParser())
        return doc.select("item").take(5).mapNotNull { item ->
            val title = sanitizeClean(item.selectFirst("title")?.text().orEmpty())
            val link = item.selectFirst("link")?.text()?.trim().orEmpty()
            val rawDesc = item.selectFirst("description")?.text().orEmpty()
            val prose = extractCleanParagraphProse(rawDesc)
            val pub = parseDateToIso(item.selectFirst("dc|date, pubDate")?.text().orEmpty(), todayIso)
            val img = extractImageFromEntry(item, rawDesc)
            if (title.isBlank() || !link.startsWith("https://")) return@mapNotNull null

            val (q, matchScore) = PermanentQuestions150Catalog.matchBestQuestion("$title $prose", "H")
            val cat = PermanentQuestions150Catalog.categoryByCode(q.categoryCode)
            V2BriefingItem(
                id = "v2_nature_${link.hashCode()}",
                questionCode = q.code,
                categoryCode = q.categoryCode,
                categoryId = cat.labelId,
                categoryEn = cat.labelEn,
                questionId = q.questionId,
                questionEn = q.questionEn,
                section = BriefingSection.SCIENCE_TODAY,
                tier = EditorialTier.WORTH_UNDERSTANDING,
                verificationStatus = VerificationStatus.CONFIRMED,
                changeType = "NEW_EVIDENCE",
                headlineId = title,
                headlineEn = title,
                whatHappenedId = prose.ifBlank { title },
                whatHappenedEn = prose.ifBlank { title },
                whatChangedId = "Nature",
                whatChangedEn = "Nature",
                whyItMattersId = "",
                whyItMattersEn = "",
                mechanismId = "",
                mechanismEn = "",
                actors = listOf("Nature"),
                sourceName = "Nature",
                sourceUrl = link,
                eventDate = pub,
                publishedDate = pub,
                statusLabelId = "Jurnal Ilmiah",
                statusLabelEn = "Peer-Reviewed",
                relevanceScore = (86 + (matchScore * 2).toInt()).coerceAtMost(96),
                contentLang = "en",
                imageUrl = img,
                scientificDossier = ScientificDossier(
                    authors = "Nature Journal",
                    institutionLab = "Nature",
                    publishedDate = pub,
                    methodologyId = "Artikel ilmiah peer-reviewed yang diterbitkan di Nature.",
                    methodologyEn = "Peer-reviewed scientific publication in Nature.",
                    evidenceId = prose.take(500),
                    evidenceEn = prose.take(500),
                    isPeerReviewed = true,
                    isReplicated = false,
                    verificationTier = "PEER_REVIEWED",
                    limitationsId = "Rujuk makalah lengkap untuk detail metode.",
                    limitationsEn = "See full paper for methodological scope.",
                    implicationsId = "Publikasi sains terverifikasi.",
                    implicationsEn = "Verified scientific publication.",
                    paperUrl = link
                )
            )
        }
    }

    /**
     * Deduplicates, filters out noise/VOC/fandom/entertainment fluff & stale items,
     * and orders strictly newest-first with smart publisher interleaving so Hero Headlines
     * and Daily slots ALWAYS feature genuinely recent, high-impact stories.
     */
    fun buildCuratedEdition(
        candidates: List<V2BriefingItem>,
        todayIso: String = todayIsoDate(),
        maxItems: Int = 96
    ): V2DailyEdition {
        val seenUrls = mutableSetOf<String>()
        val seenTitles = mutableSetOf<String>()
        var duplicates = 0
        val unique = mutableListOf<V2BriefingItem>()
        val todayDays = isoDateToEpochDays(todayIso)

        val blockedFluff = listOf(
            "voc ", "dutch east india", "celebrity", "gossip", "horoscope",
            "halaman utama", "main page", "romance author", "fandom",
            "film dokumenter", "sutradara film", "box office", "k-pop"
        )

        val normalizedCandidates = candidates.map { item ->
            val cleanDate = normalizeToIsoDate(item.publishedDate, todayIso)
            val ageDays = if (todayDays != null) {
                val itemDays = isoDateToEpochDays(cleanDate)
                if (itemDays != null) (todayDays - itemDays).coerceAtLeast(0) else 0
            } else 0
            // Automatically tag older (>21 days) items as MONTHLY archive so Daily/Hero stays strictly fresh
            val effectiveCadence = if (ageDays > 21) CadenceFilter.MONTHLY else item.cadence
            Triple(item.copy(publishedDate = cleanDate, eventDate = cleanDate, cadence = effectiveCadence), cleanDate, ageDays)
        }.sortedWith(
            compareBy<Triple<V2BriefingItem, String, Long>> { it.third / 3L } // bucket by 3-day freshness windows
                .thenByDescending { it.second } // exact newest ISO date first
                .thenByDescending { it.first.relevanceScore }
        )

        for ((item, _, ageDays) in normalizedCandidates) {
            // Reject stale >90 day items (fixes June/September stale articles hijacking December edition!)
            if (ageDays > 90) continue
            val normUrl = item.sourceUrl.trim().lowercase()
            val normTitle = item.headlineEn.lowercase().replace(Regex("[^a-z0-9]"), "").take(48)
            if (normUrl in seenUrls || (normTitle.length > 12 && normTitle in seenTitles)) {
                duplicates++
                continue
            }
            val checkBlob = "${item.headlineEn} ${item.headlineId} ${item.whatHappenedEn}".lowercase()
            if (blockedFluff.any { checkBlob.contains(it) }) {
                continue
            }
            seenUrls.add(normUrl)
            if (normTitle.isNotBlank()) seenTitles.add(normTitle)
            unique.add(item)
        }

        // Interleave publishers within freshness buckets so the edition feels varied and fresh
        val byPublisher = unique.groupBy { it.sourceName }.mapValues { it.value.toMutableList() }
        val interleaved = mutableListOf<V2BriefingItem>()
        var addedInPass = true
        while (addedInPass && interleaved.size < maxItems) {
            addedInPass = false
            for ((_, queue) in byPublisher) {
                if (queue.isNotEmpty() && interleaved.size < maxItems) {
                    interleaved.add(queue.removeAt(0))
                    addedInPass = true
                }
            }
        }

        // Keep newest dates near the top of the final interleaved stream
        val finalSorted = interleaved.sortedWith(
            compareByDescending<V2BriefingItem> { it.publishedDate }
                .thenByDescending { it.relevanceScore }
        )

        val mustKnowTarget = when {
            finalSorted.size >= 10 -> 5
            finalSorted.size >= 4 -> 3
            else -> finalSorted.size.coerceAtMost(3)
        }
        val mustKnowIds = finalSorted
            .filter { it.verificationStatus != VerificationStatus.SPECULATIVE }
            .take(mustKnowTarget)
            .map { it.id }
            .toSet()

        val finalItems = finalSorted.map { item ->
            if (item.id in mustKnowIds) item.copy(tier = EditorialTier.MUST_KNOW) else item
        }

        return V2DailyEdition(
            editionId = "v2_feed_${todayIso}_${finalItems.size}",
            editionDateLabel = todayIso,
            cycleLabel = currentCycleLabel(),
            monitoredQuestions = 150,
            suppressedDuplicates = duplicates,
            fetchedAtMillis = System.currentTimeMillis(),
            items = finalItems
        )
    }

    private fun isoDateToEpochDays(iso: String): Long? {
        if (iso.length < 10) return null
        return runCatching {
            val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.US).apply {
                timeZone = TimeZone.getTimeZone("Asia/Jakarta")
            }
            val parsed = sdf.parse(iso.take(10)) ?: return null
            parsed.time / 86_400_000L
        }.getOrNull()
    }

    private fun normalizeToIsoDate(raw: String, fallback: String): String {
        val trimmed = raw.trim()
        if (trimmed.length >= 10 && trimmed[4] == '-' && trimmed[7] == '-') {
            val y = trimmed.substring(0, 4).toIntOrNull()
            if (y != null && y in 2020..2035) return trimmed.take(10)
        }
        return parseDateToIso(trimmed, fallback)
    }

    /**
     * Extracts clean multi-paragraph prose from rich HTML RSS/Atom payloads (`<content>`,
     * `<content:encoded>`, `<description>`), preserving natural paragraph breaks (`\n\n`)
     * while stripping tracking pixels, captions, shortcodes, and boilerplate.
     */
    fun extractCleanParagraphProse(rawHtml: String, maxChars: Int = 4200): String {
        if (rawHtml.isBlank()) return ""
        if (!rawHtml.contains("<p", ignoreCase = true) && !rawHtml.contains("<br", ignoreCase = true)) {
            return sanitizeClean(rawHtml).take(maxChars)
        }
        val doc = Jsoup.parse(rawHtml)
        doc.select("script, style, figure, figcaption, aside, nav, footer, form, iframe, table").remove()
        val paras = doc.select("p")
            .map { sanitizeClean(it.text()) }
            .filter { p ->
                val low = p.lowercase()
                p.length >= 35 &&
                    !p.startsWith("Baca juga", ignoreCase = true) &&
                    !p.startsWith("Read more", ignoreCase = true) &&
                    !p.startsWith("Artikel ini", ignoreCase = true) &&
                    !low.contains("theconversation.com/republishing") &&
                    !low.contains("creative commons") &&
                    !low.contains("cc by") &&
                    !low.contains("cc-by") &&
                    !low.contains("cc.by") &&
                    !low.contains("open-source") &&
                    !low.contains("open source") &&
                    !low.contains("diterbitkan kembali") &&
                    !low.contains("republished from") &&
                    !low.contains("licensed under") &&
                    !low.contains("dilisensikan di bawah")
            }
        if (paras.isEmpty()) {
            return sanitizeClean(doc.text()).take(maxChars)
        }
        val sb = StringBuilder()
        for (p in paras) {
            if (sb.length + p.length > maxChars) break
            if (sb.isNotEmpty()) sb.append("\n\n")
            sb.append(p)
        }
        return sb.toString().ifBlank { sanitizeClean(doc.text()).take(maxChars) }
    }

    private fun extractImageFromEntry(el: Element, rawHtmlFallback: String = ""): String? {
        val mediaUrl = el.selectFirst("media|content[url], media|thumbnail[url], enclosure[url]")
            ?.attr("url")
            ?.trim()
            ?.takeIf { isUsableImageUrl(it) }
        if (mediaUrl != null) return mediaUrl

        if (rawHtmlFallback.contains("<img", ignoreCase = true)) {
            val imgs = Jsoup.parse(rawHtmlFallback).select("img[src]")
            for (img in imgs) {
                val src = img.attr("src").trim()
                val w = img.attr("width").toIntOrNull() ?: 999
                val h = img.attr("height").toIntOrNull() ?: 999
                if (w >= 120 && h >= 120 && isUsableImageUrl(src)) {
                    return src
                }
            }
        }
        return null
    }

    private fun isUsableImageUrl(url: String): Boolean {
        val lower = url.lowercase()
        if (!lower.startsWith("https://")) return false
        if (lower.endsWith(".mp3") || lower.endsWith(".pdf") || lower.endsWith(".svg") || lower.endsWith(".gif")) return false
        val blockedFragments = listOf(
            "counter.theconversation.com",
            "pixel",
            "1x1",
            "avatar",
            "gravatar",
            "emoji",
            "feedburner",
            "doubleclick",
            "analytics"
        )
        return blockedFragments.none { lower.contains(it) }
    }

    private fun fetchCongressCandidates(todayIso: String): List<V2BriefingItem> {
        val xml = fetchHttpsText("https://www.congress.gov/rss/most-viewed-bills.xml")
        val doc = Jsoup.parse(xml, "", Parser.xmlParser())
        return doc.select("item").take(5).mapNotNull { item ->
            val title = sanitizeClean(item.selectFirst("title")?.text().orEmpty())
            val link = item.selectFirst("link")?.text()?.trim().orEmpty()
            val desc = extractCleanParagraphProse(item.selectFirst("description")?.text().orEmpty())
            val pub = parseDateToIso(item.selectFirst("pubDate")?.text().orEmpty(), todayIso)
            if (title.isBlank() || !link.startsWith("https://")) return@mapNotNull null
            buildNaturalItem(
                title = title,
                bodyId = desc.ifBlank { "Active legislative measure currently under consideration in the United States Congress." },
                bodyEn = desc.ifBlank { "Active legislative measure currently under consideration in the United States Congress." },
                sourceName = "US Congress",
                sourceUrl = link,
                publishedDate = pub,
                categoryHint = "A",
                defaultSection = BriefingSection.LEGISLATIVE_WATCH,
                verification = VerificationStatus.PROPOSED,
                statusId = "Legislasi",
                statusEn = "Legislation",
                baseScore = 84,
                contentLang = "en"
            )
        }
    }

    private fun fetchFederalRegisterCandidates(todayIso: String): List<V2BriefingItem> {
        val raw = fetchHttpsText("https://www.federalregister.gov/api/v1/documents.json?per_page=5&order=newest")
        val results = JSONObject(raw).optJSONArray("results") ?: return emptyList()
        val out = mutableListOf<V2BriefingItem>()
        for (i in 0 until results.length()) {
            val d = results.optJSONObject(i) ?: continue
            val title = sanitizeClean(d.optString("title"))
            val url = d.optString("html_url").trim()
            val abstractText = sanitizeClean(d.optString("abstract"))
            val pubDate = d.optString("publication_date", todayIso).ifBlank { todayIso }
            val docType = d.optString("type", "Rule")
            val agency = d.optJSONArray("agencies")?.optJSONObject(0)?.optString("name").orEmpty()
                .ifBlank { "Federal Register" }
            if (title.isBlank() || !url.startsWith("https://")) continue
            val isFinal = docType.equals("Rule", ignoreCase = true) || docType.equals("Presidential Document", ignoreCase = true)
            out.add(
                buildNaturalItem(
                    title = title,
                    bodyId = abstractText.ifBlank { "Official policy document published by $agency in the Federal Register." },
                    bodyEn = abstractText.ifBlank { "Official policy document published by $agency in the Federal Register." },
                    sourceName = agency,
                    sourceUrl = url,
                    publishedDate = pubDate,
                    categoryHint = "B",
                    defaultSection = BriefingSection.LEGISLATIVE_WATCH,
                    verification = if (isFinal) VerificationStatus.CONFIRMED else VerificationStatus.PROPOSED,
                    statusId = if (isFinal) "Kebijakan Resmi" else "Usulan Regulasi",
                    statusEn = if (isFinal) "Official Rule" else "Proposed Rule",
                    baseScore = if (isFinal) 86 else 78,
                    contentLang = "en"
                )
            )
        }
        return out
    }

    private fun fetchArxivCandidates(todayIso: String): List<V2BriefingItem> {
        val xml = fetchHttpsText(
            "https://export.arxiv.org/api/query?search_query=cat:physics.gen-ph+OR+cat:quant-ph+OR+cat:cs.AI+OR+cat:q-bio+OR+cat:astro-ph&sortBy=submittedDate&sortOrder=descending&max_results=5"
        )
        val doc = Jsoup.parse(xml, "", Parser.xmlParser())
        return doc.select("entry").take(5).mapNotNull { entry ->
            val title = sanitizeClean(entry.selectFirst("title")?.text().orEmpty())
            val summary = sanitizeClean(entry.selectFirst("summary")?.text().orEmpty())
            val url = entry.selectFirst("id")?.text()?.trim()?.replace("http://", "https://").orEmpty()
            val pub = entry.selectFirst("published")?.text()?.take(10)?.ifBlank { todayIso } ?: todayIso
            val authors = entry.select("author > name").take(3).joinToString(", ") { sanitizeClean(it.text()) }
                .ifBlank { "Research Authors" }
            if (title.isBlank() || !url.startsWith("https://") || summary.isBlank()) return@mapNotNull null

            val (q, matchScore) = PermanentQuestions150Catalog.matchBestQuestion("$title $summary", "H")
            val cat = PermanentQuestions150Catalog.categoryByCode(q.categoryCode)
            V2BriefingItem(
                id = "v2_arxiv_${url.hashCode()}",
                questionCode = q.code,
                categoryCode = q.categoryCode,
                categoryId = cat.labelId,
                categoryEn = cat.labelEn,
                questionId = q.questionId,
                questionEn = q.questionEn,
                section = BriefingSection.SCIENCE_TODAY,
                tier = EditorialTier.WORTH_UNDERSTANDING,
                verificationStatus = VerificationStatus.EXPERIMENTAL,
                changeType = "NEW_EVIDENCE",
                headlineId = title,
                headlineEn = title,
                whatHappenedId = summary,
                whatHappenedEn = summary,
                whatChangedId = authors,
                whatChangedEn = authors,
                whyItMattersId = "Early research manuscript (preprint) by $authors. Not yet peer-reviewed.",
                whyItMattersEn = "Early research manuscript (preprint) by $authors. Not yet peer-reviewed.",
                mechanismId = "",
                mechanismEn = "",
                actors = listOf(authors),
                sourceName = authors,
                sourceUrl = url,
                eventDate = pub,
                publishedDate = pub,
                statusLabelId = "Riset Awal",
                statusLabelEn = "Preprint",
                relevanceScore = (77 + (matchScore * 2).toInt()).coerceAtMost(93),
                contentLang = "en",
                scientificDossier = ScientificDossier(
                    authors = authors,
                    institutionLab = "Research Preprint",
                    publishedDate = pub,
                    methodologyId = "Original scientific manuscript.",
                    methodologyEn = "Original scientific manuscript.",
                    evidenceId = summary.take(500),
                    evidenceEn = summary.take(500),
                    isPeerReviewed = false,
                    isReplicated = false,
                    verificationTier = "PREPRINT",
                    limitationsId = "Not yet peer-reviewed.",
                    limitationsEn = "Not yet peer-reviewed.",
                    implicationsId = "Open-access scientific research.",
                    implicationsEn = "Open-access scientific research.",
                    paperUrl = url
                )
            )
        }
    }

    private fun fetchOpenAlexCandidates(
        todayIso: String,
        queryUrl: String,
        contentLang: String
    ): List<V2BriefingItem> {
        val raw = fetchHttpsText(queryUrl)
        val results = JSONObject(raw).optJSONArray("results") ?: return emptyList()
        val out = mutableListOf<V2BriefingItem>()
        for (i in 0 until results.length()) {
            val w = results.optJSONObject(i) ?: continue
            val title = sanitizeClean(w.optString("display_name"))
            val primaryLoc = w.optJSONObject("primary_location")
            val url = primaryLoc?.optString("landing_page_url").orEmpty()
                .ifBlank { w.optString("doi") }
                .replace("http://", "https://")
                .trim()
            if (title.isBlank() || !url.startsWith("https://") || title.length < 18) continue
            val journal = sanitizeClean(primaryLoc?.optJSONObject("source")?.optString("display_name").orEmpty())
                .ifBlank { if (contentLang == "id") "Jurnal Ilmiah" else "Academic Journal" }
            val pub = w.optString("publication_date", todayIso).take(10).ifBlank { todayIso }
            val authorsArr = w.optJSONArray("authorships")
            val authorList = mutableListOf<String>()
            var instName = journal
            if (authorsArr != null) {
                for (a in 0 until minOf(3, authorsArr.length())) {
                    val ao = authorsArr.optJSONObject(a) ?: continue
                    ao.optJSONObject("author")?.optString("display_name")?.takeIf { it.isNotBlank() }?.let { authorList.add(it) }
                    if (instName == journal) {
                        ao.optJSONArray("institutions")?.optJSONObject(0)?.optString("display_name")
                            ?.takeIf { it.isNotBlank() }?.let { instName = it }
                    }
                }
            }
            val authorsStr = authorList.joinToString(", ").ifBlank { if (contentLang == "id") "Tim Peneliti" else "Researchers" }
            val reconstructedAbstract = reconstructOpenAlexAbstract(w.optJSONObject("abstract_inverted_index"))
            val summaryId = reconstructedAbstract.ifBlank {
                "Penelitian ilmiah peer-reviewed oleh $authorsStr ($instName), diterbitkan dalam $journal dan tersedia secara akses terbuka."
            }
            val summaryEn = reconstructedAbstract.ifBlank {
                "Peer-reviewed research by $authorsStr ($instName), published open-access in $journal."
            }
            val (q, matchScore) = PermanentQuestions150Catalog.matchBestQuestion("$title $journal", "J")
            val cat = PermanentQuestions150Catalog.categoryByCode(q.categoryCode)

            out.add(
                V2BriefingItem(
                    id = "v2_oa_${url.hashCode()}",
                    questionCode = q.code,
                    categoryCode = q.categoryCode,
                    categoryId = cat.labelId,
                    categoryEn = cat.labelEn,
                    questionId = q.questionId,
                    questionEn = q.questionEn,
                    section = BriefingSection.SCIENCE_TODAY,
                    tier = EditorialTier.WORTH_UNDERSTANDING,
                    verificationStatus = VerificationStatus.CONFIRMED,
                    changeType = "NEW_EVIDENCE",
                    headlineId = title,
                    headlineEn = title,
                    whatHappenedId = summaryId,
                    whatHappenedEn = summaryEn,
                    whatChangedId = "$authorsStr · $instName",
                    whatChangedEn = "$authorsStr · $instName",
                    whyItMattersId = "",
                    whyItMattersEn = "",
                    mechanismId = "",
                    mechanismEn = "",
                    actors = listOf(authorsStr, instName),
                    sourceName = journal,
                    sourceUrl = url,
                    eventDate = pub,
                    publishedDate = pub,
                    statusLabelId = "Jurnal Ilmiah",
                    statusLabelEn = "Peer-Reviewed",
                    relevanceScore = (80 + (matchScore * 2).toInt()).coerceAtMost(94),
                    cadence = CadenceFilter.MONTHLY,
                    contentLang = contentLang,
                    scientificDossier = ScientificDossier(
                        authors = authorsStr,
                        institutionLab = instName,
                        publishedDate = pub,
                        methodologyId = "Artikel jurnal peer-reviewed di $journal.",
                        methodologyEn = "Peer-reviewed journal article in $journal.",
                        evidenceId = summaryId.take(500),
                        evidenceEn = summaryEn.take(500),
                        isPeerReviewed = true,
                        isReplicated = false,
                        verificationTier = "PEER_REVIEWED",
                        limitationsId = "Lihat naskah lengkap untuk detail metodologi.",
                        limitationsEn = "See full paper for methodological scope.",
                        implicationsId = "Publikasi ilmiah terverifikasi.",
                        implicationsEn = "Verified academic publication.",
                        paperUrl = url
                    )
                )
            )
        }
        return out
    }

    private fun reconstructOpenAlexAbstract(invertedIndex: JSONObject?): String {
        if (invertedIndex == null || invertedIndex.length() == 0) return ""
        val posMap = HashMap<Int, String>(256)
        var maxPos = -1
        val keys = invertedIndex.keys()
        while (keys.hasNext()) {
            val word = keys.next()
            val arr = invertedIndex.optJSONArray(word) ?: continue
            for (i in 0 until arr.length()) {
                val p = arr.optInt(i, -1)
                if (p in 0..800) {
                    posMap[p] = word
                    if (p > maxPos) maxPos = p
                }
            }
        }
        if (maxPos < 8) return ""
        val words = ArrayList<String>(maxPos + 1)
        for (i in 0..maxPos) {
            posMap[i]?.let { words.add(it) }
        }
        return sanitizeClean(words.joinToString(" "))
    }

    private fun fetchTechCompanyCandidates(todayIso: String): List<V2BriefingItem> {
        val feeds = listOf(
            "OpenAI" to "https://openai.com/news/rss.xml",
            "Google DeepMind" to "https://deepmind.google/blog/rss.xml",
            "NVIDIA" to "https://blogs.nvidia.com/feed/",
            "Microsoft Research" to "https://www.microsoft.com/en-us/research/feed/",
            "Apple ML Research" to "https://machinelearning.apple.com/rss.xml"
        )
        val out = mutableListOf<V2BriefingItem>()
        for ((company, url) in feeds) {
            runCatching {
                val xml = fetchHttpsText(url)
                val doc = Jsoup.parse(xml, "", Parser.xmlParser())
                for (entry in doc.select("item").take(3)) {
                    val title = sanitizeClean(entry.selectFirst("title")?.text().orEmpty())
                    val link = entry.selectFirst("link")?.text()?.trim().orEmpty()
                    val rawBody = entry.selectFirst("content|encoded, description")?.text().orEmpty()
                    val cleanProse = extractCleanParagraphProse(rawBody)
                    val pub = parseDateToIso(entry.selectFirst("pubDate")?.text().orEmpty(), todayIso)
                    val img = extractImageFromEntry(entry, rawBody)
                    if (title.isBlank() || !link.startsWith("https://")) continue

                    val stage = PermanentQuestions150Catalog.classifyTechStage(title, cleanProse)
                    val (q, matchScore) = PermanentQuestions150Catalog.matchBestQuestion("$company $title $cleanProse", "G")
                    val cat = PermanentQuestions150Catalog.categoryByCode("G")
                    val finalBody = cleanProse.ifBlank { "Official engineering and research release published by $company." }

                    out.add(
                        V2BriefingItem(
                            id = "v2_tech_${link.hashCode()}",
                            questionCode = q.code,
                            categoryCode = "G",
                            categoryId = cat.labelId,
                            categoryEn = cat.labelEn,
                            questionId = q.questionId,
                            questionEn = q.questionEn,
                            section = BriefingSection.TECH_BUILDING,
                            tier = EditorialTier.WORTH_UNDERSTANDING,
                            verificationStatus = VerificationStatus.CONFIRMED,
                            changeType = "TECHNICAL_MILESTONE",
                            headlineId = title,
                            headlineEn = title,
                            whatHappenedId = finalBody,
                            whatHappenedEn = finalBody,
                            whatChangedId = company,
                            whatChangedEn = company,
                            whyItMattersId = "",
                            whyItMattersEn = "",
                            mechanismId = "",
                            mechanismEn = "",
                            actors = listOf(company),
                            sourceName = company,
                            sourceUrl = link,
                            eventDate = pub,
                            publishedDate = pub,
                            statusLabelId = stage.labelId,
                            statusLabelEn = stage.labelEn,
                            relevanceScore = (81 + (matchScore * 2).toInt()).coerceAtMost(94),
                            contentLang = "en",
                            imageUrl = img,
                            companyProjectDossier = CompanyProjectDossier(
                                companyName = company,
                                projectName = title,
                                intendedPurposeId = finalBody.take(380),
                                intendedPurposeEn = finalBody.take(380),
                                stage = stage,
                                technicalNoveltyId = "Official technical release by $company.",
                                technicalNoveltyEn = "Official technical release by $company.",
                                infrastructureOrCapex = company,
                                commercialApplicationId = "AI & Computing Infrastructure",
                                commercialApplicationEn = "AI & Computing Infrastructure",
                                competitiveImplicationsId = company,
                                competitiveImplicationsEn = company,
                                claimVsEvidenceId = "Official corporate disclosure.",
                                claimVsEvidenceEn = "Official corporate disclosure.",
                                evidenceUrl = link
                            )
                        )
                    )
                }
            }
        }
        return out
    }

    private fun fetchGenericRssCandidates(
        url: String,
        sourceName: String,
        categoryHint: String,
        defaultSection: BriefingSection,
        todayIso: String,
        contentLang: String,
        limit: Int
    ): List<V2BriefingItem> {
        val xml = fetchHttpsText(url)
        val doc = Jsoup.parse(xml, "", Parser.xmlParser())
        return doc.select("item").take(limit).mapNotNull { item ->
            val title = sanitizeClean(item.selectFirst("title")?.text().orEmpty())
            val link = item.selectFirst("link")?.text()?.trim().orEmpty()
            val rawDesc = item.selectFirst("content|encoded, description")?.text().orEmpty()
            val prose = extractCleanParagraphProse(rawDesc)
            val pub = parseDateToIso(item.selectFirst("pubDate")?.text().orEmpty(), todayIso)
            val img = extractImageFromEntry(item, rawDesc)
            if (title.isBlank() || !link.startsWith("https://")) return@mapNotNull null
            buildNaturalItem(
                title = title,
                bodyId = prose.ifBlank { title },
                bodyEn = prose.ifBlank { title },
                sourceName = sourceName,
                sourceUrl = link,
                publishedDate = pub,
                categoryHint = categoryHint,
                defaultSection = defaultSection,
                verification = VerificationStatus.CONFIRMED,
                statusId = "",
                statusEn = "",
                baseScore = 80,
                contentLang = contentLang,
                imageUrl = img
            )
        }
    }

    private fun fetchAtomCandidates(
        url: String,
        sourceName: String,
        categoryHint: String,
        defaultSection: BriefingSection,
        todayIso: String,
        contentLang: String,
        cadence: CadenceFilter = CadenceFilter.DAILY,
        limit: Int
    ): List<V2BriefingItem> {
        val xml = fetchHttpsText(url)
        val doc = Jsoup.parse(xml, "", Parser.xmlParser())
        return doc.select("entry").take(limit).mapNotNull { entry ->
            val title = sanitizeClean(entry.selectFirst("title")?.text().orEmpty())
            val link = entry.selectFirst("link[rel=alternate][href], link[href]")?.attr("href")?.trim().orEmpty()
            val rawContent = entry.selectFirst("content, summary")?.text().orEmpty()
            val prose = extractCleanParagraphProse(rawContent)
            val pub = entry.selectFirst("published, updated")?.text()?.take(10)?.ifBlank { todayIso } ?: todayIso
            val img = extractImageFromEntry(entry, rawContent)
            if (title.isBlank() || !link.startsWith("https://")) return@mapNotNull null
            buildNaturalItem(
                title = title,
                bodyId = prose.ifBlank { title },
                bodyEn = prose.ifBlank { title },
                sourceName = sourceName,
                sourceUrl = link,
                publishedDate = pub,
                categoryHint = categoryHint,
                defaultSection = defaultSection,
                verification = VerificationStatus.CONFIRMED,
                statusId = "Analisis",
                statusEn = "Analysis",
                baseScore = 82,
                cadence = cadence,
                contentLang = contentLang,
                imageUrl = img
            )
        }
    }

    private fun buildNaturalItem(
        title: String,
        bodyId: String,
        bodyEn: String,
        sourceName: String,
        sourceUrl: String,
        publishedDate: String,
        categoryHint: String,
        defaultSection: BriefingSection,
        verification: VerificationStatus,
        statusId: String,
        statusEn: String,
        baseScore: Int,
        cadence: CadenceFilter = CadenceFilter.DAILY,
        contentLang: String = "en",
        imageUrl: String? = null
    ): V2BriefingItem {
        val (q, matchScore) = PermanentQuestions150Catalog.matchBestQuestion("$title $bodyEn $sourceName", categoryHint)
        val cat = PermanentQuestions150Catalog.categoryByCode(q.categoryCode)
        return V2BriefingItem(
            id = "v2_${sourceUrl.hashCode()}",
            questionCode = q.code,
            categoryCode = q.categoryCode,
            categoryId = cat.labelId,
            categoryEn = cat.labelEn,
            questionId = q.questionId,
            questionEn = q.questionEn,
            section = defaultSection,
            tier = EditorialTier.WORTH_UNDERSTANDING,
            verificationStatus = verification,
            changeType = "NEW_DEVELOPMENT",
            headlineId = title,
            headlineEn = title,
            whatHappenedId = bodyId,
            whatHappenedEn = bodyEn,
            whatChangedId = sourceName,
            whatChangedEn = sourceName,
            whyItMattersId = "",
            whyItMattersEn = "",
            mechanismId = "",
            mechanismEn = "",
            actors = listOf(sourceName),
            sourceName = sourceName,
            sourceUrl = sourceUrl,
            eventDate = publishedDate,
            publishedDate = publishedDate,
            statusLabelId = statusId,
            statusLabelEn = statusEn,
            relevanceScore = (baseScore + (matchScore * 2).toInt()).coerceAtMost(96),
            cadence = cadence,
            contentLang = contentLang,
            imageUrl = imageUrl
        )
    }

    fun formatHumanDate(rawDate: String, language: AppLanguage): String {
        val trimmed = rawDate.trim()
        if (trimmed.isBlank()) return ""
        val isId = language == AppLanguage.ID
        val isoCandidate = when {
            trimmed.length >= 10 && trimmed[4] == '-' && trimmed[7] == '-' -> trimmed.take(10)
            trimmed.length >= 8 && trimmed.take(8).all { it.isDigit() } ->
                "${trimmed.substring(0, 4)}-${trimmed.substring(4, 6)}-${trimmed.substring(6, 8)}"
            else -> parseDateToIso(trimmed, "")
        }
        if (isoCandidate.isBlank()) return ""
        val formattedDate = runCatching {
            val parser = SimpleDateFormat("yyyy-MM-dd", Locale.US)
            val parsed = parser.parse(isoCandidate) ?: return isoCandidate
            val locale = if (isId) Locale.forLanguageTag("id-ID") else Locale.US
            val pattern = if (isId) "d MMM yyyy" else "MMM d, yyyy"
            SimpleDateFormat(pattern, locale).format(parsed)
        }.getOrDefault(isoCandidate)

        val todayDays = isoDateToEpochDays(todayIsoDate())
        val itemDays = isoDateToEpochDays(isoCandidate)
        return when {
            todayDays != null && itemDays == todayDays ->
                if (isId) "Hari ini · $formattedDate" else "Today · $formattedDate"
            todayDays != null && itemDays == todayDays - 1L ->
                if (isId) "Kemarin · $formattedDate" else "Yesterday · $formattedDate"
            else -> formattedDate
        }
    }

    fun formatCompactDate(rawDate: String, language: AppLanguage): String {
        val trimmed = rawDate.trim()
        if (trimmed.isBlank()) return ""
        val isId = language == AppLanguage.ID
        val isoCandidate = when {
            trimmed.length >= 10 && trimmed[4] == '-' && trimmed[7] == '-' -> trimmed.take(10)
            trimmed.length >= 8 && trimmed.take(8).all { it.isDigit() } ->
                "${trimmed.substring(0, 4)}-${trimmed.substring(4, 6)}-${trimmed.substring(6, 8)}"
            else -> parseDateToIso(trimmed, "")
        }
        if (isoCandidate.isBlank()) return ""
        return runCatching {
            val parser = SimpleDateFormat("yyyy-MM-dd", Locale.US)
            val parsed = parser.parse(isoCandidate) ?: return isoCandidate
            val locale = if (isId) Locale.forLanguageTag("id-ID") else Locale.US
            val pattern = if (isId) "d MMM yyyy" else "MMM d, yyyy"
            SimpleDateFormat(pattern, locale).format(parsed)
        }.getOrDefault(isoCandidate)
    }

    fun sanitizeClean(raw: String): String {
        if (raw.isBlank()) return ""
        val decoded = Jsoup.parse(raw).text()
        return Jsoup.parse(decoded).text()
            .replace(Regex("\\[/?[a-zA-Z0-9_-]+(?:\\s+[^\\]]*)?\\]"), " ")
            .replace(Regex("\\{\\{[^}]*\\}\\}"), " ")
            .replace("`", "")
            .replace(Regex("(?i)\\(?\\bCC[\\s.\\-_]*BY(?:[\\s.\\-_]*(?:SA|NC|ND))*[\\s.\\-_]*[0-9.oO]*\\)?"), " ")
            .replace(Regex("(?i)\\(?Creative\\s+Commons[^).;\\n]*\\)?"), " ")
            .replace(Regex("(?i)\\b(?:dilisensikan di bawah|licensed under|republished from|diterbitkan kembali dari)[^.\\n]*"), " ")
            .replace(Regex("(?i)The post .* appeared first on .*"), "")
            .replace(Regex("(?i)Artikel .* pertama kali terbit di .*"), "")
            .replace(Regex("\\s+"), " ")
            .trim()
    }

    fun serializeEdition(edition: V2DailyEdition): String {
        val root = JSONObject()
        root.put("edition_id", edition.editionId)
        root.put("edition_date", edition.editionDateLabel)
        root.put("cycle_wib", edition.cycleLabel)
        root.put("monitored_questions", edition.monitoredQuestions)
        root.put("suppressed_duplicates", edition.suppressedDuplicates)
        root.put("fetched_at", edition.fetchedAtMillis)
        val arr = JSONArray()
        edition.items.forEach { item ->
            val obj = JSONObject()
            obj.put("id", item.id)
            obj.put("question_code", item.questionCode)
            obj.put("category_code", item.categoryCode)
            obj.put("category_id", item.categoryId)
            obj.put("category_en", item.categoryEn)
            obj.put("question_id", item.questionId)
            obj.put("question_en", item.questionEn)
            obj.put("home_section", item.section.name)
            obj.put("editorial_tier", item.tier.name)
            obj.put("epistemic_status", item.verificationStatus.name)
            obj.put("change_type", item.changeType)
            obj.put("headline_id", item.headlineId)
            obj.put("headline_en", item.headlineEn)
            obj.put("what_happened_id", item.whatHappenedId)
            obj.put("what_happened_en", item.whatHappenedEn)
            obj.put("what_changed_id", item.whatChangedId)
            obj.put("what_changed_en", item.whatChangedEn)
            obj.put("why_it_matters_id", item.whyItMattersId)
            obj.put("why_it_matters_en", item.whyItMattersEn)
            obj.put("mechanism_id", item.mechanismId)
            obj.put("mechanism_en", item.mechanismEn)
            obj.put("actors", JSONArray(item.actors))
            obj.put("source_name", item.sourceName)
            obj.put("source_url", item.sourceUrl)
            obj.put("event_date", item.eventDate)
            obj.put("published_date", item.publishedDate)
            obj.put("status_label_id", item.statusLabelId)
            obj.put("status_label_en", item.statusLabelEn)
            obj.put("relevance_score", item.relevanceScore)
            obj.put("cadence", item.cadence.name)
            obj.put("content_lang", item.contentLang)
            item.imageUrl?.let { obj.put("image_url", it) }
            item.scientificDossier?.let { sci ->
                val s = JSONObject()
                s.put("authors", sci.authors)
                s.put("institution_lab", sci.institutionLab)
                s.put("published_date", sci.publishedDate)
                s.put("methodology_id", sci.methodologyId)
                s.put("methodology_en", sci.methodologyEn)
                s.put("evidence_summary_id", sci.evidenceId)
                s.put("evidence_summary_en", sci.evidenceEn)
                s.put("is_peer_reviewed", sci.isPeerReviewed)
                s.put("is_replicated", sci.isReplicated)
                s.put("verification_tier", sci.verificationTier)
                s.put("limitations_id", sci.limitationsId)
                s.put("limitations_en", sci.limitationsEn)
                s.put("implications_id", sci.implicationsId)
                s.put("implications_en", sci.implicationsEn)
                s.put("paper_url", sci.paperUrl)
                obj.put("scientific_paper", s)
            }
            item.companyProjectDossier?.let { proj ->
                val p = JSONObject()
                p.put("company_name", proj.companyName)
                p.put("project_name", proj.projectName)
                p.put("intended_purpose_id", proj.intendedPurposeId)
                p.put("intended_purpose_en", proj.intendedPurposeEn)
                p.put("stage", proj.stage.name)
                proj.previousStage?.let { p.put("previous_stage", it.name) }
                p.put("technical_novelty_id", proj.technicalNoveltyId)
                p.put("technical_novelty_en", proj.technicalNoveltyEn)
                p.put("infrastructure_or_capex", proj.infrastructureOrCapex)
                p.put("commercial_application_id", proj.commercialApplicationId)
                p.put("commercial_application_en", proj.commercialApplicationEn)
                p.put("competitive_implications_id", proj.competitiveImplicationsId)
                p.put("competitive_implications_en", proj.competitiveImplicationsEn)
                p.put("claim_vs_evidence_id", proj.claimVsEvidenceId)
                p.put("claim_vs_evidence_en", proj.claimVsEvidenceEn)
                p.put("evidence_url", proj.evidenceUrl)
                obj.put("company_project", p)
            }
            arr.put(obj)
        }
        root.put("items", arr)
        return root.toString()
    }

    fun deserializeEdition(rawJson: String): V2DailyEdition {
        val parsed = parseBackendV2Json(rawJson)
        val root = JSONObject(rawJson)
        return parsed.copy(fetchedAtMillis = root.optLong("fetched_at", System.currentTimeMillis()))
    }

    private fun parseBriefingItemJson(obj: JSONObject): V2BriefingItem? {
        val id = obj.optString("id").trim()
        val url = obj.optString("source_url").trim()
        val headlineId = sanitizeClean(obj.optString("headline_id"))
        if (id.isBlank() || headlineId.isBlank() || !url.startsWith("http")) return null
        val actorsArr = obj.optJSONArray("actors")
        val actors = mutableListOf<String>()
        if (actorsArr != null) {
            for (i in 0 until actorsArr.length()) {
                actorsArr.optString(i).takeIf { it.isNotBlank() }?.let { actors.add(it) }
            }
        }
        val sciObj = obj.optJSONObject("scientific_paper")
        val sci = sciObj?.let { s ->
            ScientificDossier(
                authors = sanitizeClean(s.optString("authors")),
                institutionLab = sanitizeClean(s.optString("institution_lab")),
                publishedDate = s.optString("published_date", ""),
                methodologyId = sanitizeClean(s.optString("methodology_id")),
                methodologyEn = sanitizeClean(s.optString("methodology_en")),
                evidenceId = sanitizeClean(s.optString("evidence_summary_id")),
                evidenceEn = sanitizeClean(s.optString("evidence_summary_en")),
                isPeerReviewed = s.optBoolean("is_peer_reviewed", false),
                isReplicated = s.optBoolean("is_replicated", false),
                verificationTier = s.optString("verification_tier", "PREPRINT"),
                limitationsId = sanitizeClean(s.optString("limitations_id")),
                limitationsEn = sanitizeClean(s.optString("limitations_en")),
                implicationsId = sanitizeClean(s.optString("implications_id")),
                implicationsEn = sanitizeClean(s.optString("implications_en")),
                paperUrl = s.optString("paper_url", url)
            )
        }
        val projObj = obj.optJSONObject("company_project")
        val proj = projObj?.let { p ->
            CompanyProjectDossier(
                companyName = sanitizeClean(p.optString("company_name")),
                projectName = sanitizeClean(p.optString("project_name")),
                intendedPurposeId = sanitizeClean(p.optString("intended_purpose_id")),
                intendedPurposeEn = sanitizeClean(p.optString("intended_purpose_en")),
                stage = runCatching { TechProjectStage.valueOf(p.optString("stage")) }.getOrDefault(TechProjectStage.ANNOUNCED),
                previousStage = p.optString("previous_stage").takeIf { it.isNotBlank() }?.let {
                    runCatching { TechProjectStage.valueOf(it) }.getOrNull()
                },
                technicalNoveltyId = sanitizeClean(p.optString("technical_novelty_id")),
                technicalNoveltyEn = sanitizeClean(p.optString("technical_novelty_en")),
                infrastructureOrCapex = sanitizeClean(p.optString("infrastructure_or_capex")),
                commercialApplicationId = sanitizeClean(p.optString("commercial_application_id")),
                commercialApplicationEn = sanitizeClean(p.optString("commercial_application_en")),
                competitiveImplicationsId = sanitizeClean(p.optString("competitive_implications_id")),
                competitiveImplicationsEn = sanitizeClean(p.optString("competitive_implications_en")),
                claimVsEvidenceId = sanitizeClean(p.optString("claim_vs_evidence_id")),
                claimVsEvidenceEn = sanitizeClean(p.optString("claim_vs_evidence_en")),
                evidenceUrl = p.optString("evidence_url", url)
            )
        }

        // Preserve paragraph breaks (\n\n) during cache serialization/deserialization
        fun sanitizePreservingParagraphs(raw: String): String =
            raw.split(Regex("\\n{2,}"))
                .map { sanitizeClean(it) }
                .filter { it.isNotBlank() }
                .joinToString("\n\n")

        return V2BriefingItem(
            id = id,
            questionCode = obj.optString("question_code", "Q001"),
            categoryCode = obj.optString("category_code", "A"),
            categoryId = sanitizeClean(obj.optString("category_id")),
            categoryEn = sanitizeClean(obj.optString("category_en")),
            questionId = sanitizeClean(obj.optString("question_id")),
            questionEn = sanitizeClean(obj.optString("question_en")),
            section = runCatching { BriefingSection.valueOf(obj.optString("home_section")) }.getOrDefault(BriefingSection.WORLD_TODAY),
            tier = runCatching { EditorialTier.valueOf(obj.optString("editorial_tier")) }.getOrDefault(EditorialTier.WORTH_UNDERSTANDING),
            verificationStatus = runCatching { VerificationStatus.valueOf(obj.optString("epistemic_status")) }.getOrDefault(VerificationStatus.CONFIRMED),
            changeType = obj.optString("change_type", "NEW_DEVELOPMENT"),
            headlineId = headlineId,
            headlineEn = sanitizeClean(obj.optString("headline_en")).ifBlank { headlineId },
            whatHappenedId = sanitizePreservingParagraphs(obj.optString("what_happened_id")),
            whatHappenedEn = sanitizePreservingParagraphs(obj.optString("what_happened_en")),
            whatChangedId = sanitizeClean(obj.optString("what_changed_id")),
            whatChangedEn = sanitizeClean(obj.optString("what_changed_en")),
            whyItMattersId = sanitizePreservingParagraphs(obj.optString("why_it_matters_id")),
            whyItMattersEn = sanitizePreservingParagraphs(obj.optString("why_it_matters_en")),
            mechanismId = sanitizePreservingParagraphs(obj.optString("mechanism_id")),
            mechanismEn = sanitizePreservingParagraphs(obj.optString("mechanism_en")),
            actors = actors.ifEmpty { listOf(obj.optString("source_name", "Raily")) },
            sourceName = sanitizeClean(obj.optString("source_name")),
            sourceUrl = url,
            eventDate = obj.optString("event_date", todayIsoDate()),
            publishedDate = obj.optString("published_date", todayIsoDate()),
            statusLabelId = sanitizeClean(obj.optString("status_label_id")),
            statusLabelEn = sanitizeClean(obj.optString("status_label_en")),
            relevanceScore = obj.optInt("relevance_score", 75),
            cadence = runCatching { CadenceFilter.valueOf(obj.optString("cadence")) }.getOrDefault(CadenceFilter.DAILY),
            contentLang = obj.optString("content_lang", "both"),
            imageUrl = obj.optString("image_url").takeIf { it.startsWith("https://") },
            scientificDossier = sci,
            companyProjectDossier = proj
        )
    }

    private fun todayIsoDate(): String {
        val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        sdf.timeZone = TimeZone.getTimeZone("Asia/Jakarta")
        return sdf.format(Date())
    }

    private fun currentCycleLabel(): String {
        val hr = Calendar.getInstance(TimeZone.getTimeZone("Asia/Jakarta")).get(Calendar.HOUR_OF_DAY)
        return when {
            hr in 6..13 -> "06:00 WIB"
            hr in 14..21 -> "14:00 WIB"
            else -> "22:00 WIB"
        }
    }

    private fun parseDateToIso(raw: String, fallback: String): String {
        if (raw.isBlank()) return fallback
        if (raw.length >= 10 && raw[4] == '-' && raw[7] == '-') return raw.take(10)
        val formats = listOf(
            "EEE, dd MMM yyyy HH:mm:ss Z",
            "EEE, d MMM yyyy HH:mm:ss Z",
            "yyyy-MM-dd'T'HH:mm:ss"
        )
        for (fmt in formats) {
            runCatching {
                val parsed = SimpleDateFormat(fmt, Locale.US).parse(raw.trim())
                if (parsed != null) {
                    return SimpleDateFormat("yyyy-MM-dd", Locale.US).format(parsed)
                }
            }
        }
        return fallback
    }
}
