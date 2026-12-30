package com.example.data.remote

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
 * Curates a continuous, clean, interleaved vertical intelligence feed across government,
 * economics, scientific research, and technology engineering — using the 150-question relevance
 * engine silently under the hood while outputting pure, natural editorial prose (zero robot codes,
 * zero HTML/shortcode/markup leaks, zero licensing boilerplate).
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
            val gvIdJob = async {
                runCatching {
                    fetchGenericRssCandidates(
                        url = "https://id.globalvoices.org/feed/",
                        sourceName = "Global Voices Indonesia",
                        categoryHint = "C",
                        defaultSection = BriefingSection.WORLD_TODAY,
                        todayIso = todayIso,
                        limit = 8
                    )
                }.getOrDefault(emptyList())
            }
            val convIdJob = async {
                runCatching {
                    fetchAtomCandidates(
                        url = "https://theconversation.com/id/articles.atom",
                        sourceName = "The Conversation Indonesia",
                        categoryHint = "D",
                        defaultSection = BriefingSection.RESEARCH_DESK,
                        todayIso = todayIso,
                        cadence = CadenceFilter.MONTHLY,
                        limit = 8
                    )
                }.getOrDefault(emptyList())
            }
            val convGlobalJob = async {
                runCatching {
                    fetchAtomCandidates(
                        url = "https://theconversation.com/global/articles.atom",
                        sourceName = "The Conversation",
                        categoryHint = "F",
                        defaultSection = BriefingSection.GLOBAL_DEV,
                        todayIso = todayIso,
                        cadence = CadenceFilter.MONTHLY,
                        limit = 6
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
                        limit = 4
                    )
                }.getOrDefault(emptyList())
            }
            val arxivJob = async { runCatching { fetchArxivCandidates(todayIso) }.getOrDefault(emptyList()) }
            val openAlexJob = async { runCatching { fetchOpenAlexCandidates(todayIso) }.getOrDefault(emptyList()) }
            val techJob = async { runCatching { fetchTechCompanyCandidates(todayIso) }.getOrDefault(emptyList()) }
            val gvGlobalJob = async {
                runCatching {
                    fetchGenericRssCandidates(
                        url = "https://globalvoices.org/feed/",
                        sourceName = "Global Voices",
                        categoryHint = "F",
                        defaultSection = BriefingSection.GLOBAL_DEV,
                        todayIso = todayIso,
                        limit = 6
                    )
                }.getOrDefault(emptyList())
            }
            val wikinewsJob = async {
                runCatching {
                    fetchGenericRssCandidates(
                        url = "https://en.wikinews.org/w/index.php?title=Special:NewsFeed&feed=rss&categories=Published&namespace=0&count=8&ordermethod=categoryadd",
                        sourceName = "Wikinews",
                        categoryHint = "F",
                        defaultSection = BriefingSection.GLOBAL_DEV,
                        todayIso = todayIso,
                        limit = 5
                    )
                }.getOrDefault(emptyList())
            }

            gvIdJob.await() +
                convIdJob.await() +
                techJob.await() +
                arxivJob.await() +
                openAlexJob.await() +
                fedRegJob.await() +
                congressJob.await() +
                fedReserveJob.await() +
                wtoJob.await() +
                convGlobalJob.await() +
                gvGlobalJob.await() +
                wikinewsJob.await()
        }

        buildCuratedEdition(rawCandidates, todayIso, maxItems = 48)
    }

    /**
     * Deduplicates, filters out noise/VOC/gossip, and interleaves diverse sources so the single
     * scrolling feed feels fresh and varied rather than grouping 8 posts from the same publisher.
     */
    fun buildCuratedEdition(
        candidates: List<V2BriefingItem>,
        todayIso: String = todayIsoDate(),
        maxItems: Int = 48
    ): V2DailyEdition {
        val seenUrls = mutableSetOf<String>()
        val seenTitles = mutableSetOf<String>()
        var duplicates = 0
        val unique = mutableListOf<V2BriefingItem>()

        for (item in candidates.sortedByDescending { it.relevanceScore }) {
            val normUrl = item.sourceUrl.trim().lowercase()
            val normTitle = item.headlineEn.lowercase().replace(Regex("[^a-z0-9]"), "").take(48)
            if (normUrl in seenUrls || (normTitle.length > 12 && normTitle in seenTitles)) {
                duplicates++
                continue
            }
            val checkBlob = "${item.headlineEn} ${item.whatHappenedEn}".lowercase()
            if (listOf("voc ", "dutch east india", "celebrity", "gossip", "horoscope").any { checkBlob.contains(it) }) {
                continue
            }
            seenUrls.add(normUrl)
            if (normTitle.isNotBlank()) seenTitles.add(normTitle)
            unique.add(item)
        }

        // Round-robin interleaving across publishers so consecutive scroll items feel organic and varied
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

        val mustKnowTarget = when {
            interleaved.size >= 10 -> 5
            interleaved.size >= 4 -> 3
            else -> interleaved.size.coerceAtMost(3)
        }
        val mustKnowIds = interleaved
            .filter { it.verificationStatus != VerificationStatus.SPECULATIVE }
            .take(mustKnowTarget)
            .map { it.id }
            .toSet()

        val finalItems = interleaved.map { item ->
            if (item.id in mustKnowIds) {
                item.copy(tier = EditorialTier.MUST_KNOW)
            } else {
                item
            }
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

    private fun extractImageFromEntry(el: Element, rawHtmlFallback: String = ""): String? {
        val mediaUrl = el.selectFirst("media|content[url], media|thumbnail[url], enclosure[url]")
            ?.attr("url")
            ?.trim()
            ?.takeIf { it.startsWith("https://") && !it.endsWith(".mp3") && !it.endsWith(".pdf") }
        if (mediaUrl != null) return mediaUrl

        if (rawHtmlFallback.contains("<img", ignoreCase = true)) {
            val imgSrc = Jsoup.parse(rawHtmlFallback)
                .selectFirst("img[src]")
                ?.attr("src")
                ?.trim()
                ?.takeIf { it.startsWith("https://") && !it.contains("pixel") && !it.contains("avatar") && !it.contains("1x1") }
            if (imgSrc != null) return imgSrc
        }
        return null
    }

    private fun fetchCongressCandidates(todayIso: String): List<V2BriefingItem> {
        val xml = fetchHttpsText("https://www.congress.gov/rss/most-viewed-bills.xml")
        val doc = Jsoup.parse(xml, "", Parser.xmlParser())
        return doc.select("item").take(5).mapNotNull { item ->
            val title = sanitizeClean(item.selectFirst("title")?.text().orEmpty())
            val link = item.selectFirst("link")?.text()?.trim().orEmpty()
            val desc = sanitizeClean(item.selectFirst("description")?.text().orEmpty())
            val pub = parseDateToIso(item.selectFirst("pubDate")?.text().orEmpty(), todayIso)
            if (title.isBlank() || !link.startsWith("https://")) return@mapNotNull null
            buildNaturalItem(
                title = title,
                bodyId = desc.ifBlank { "Rancangan undang-undang yang sedang aktif ditinjau di Kongres Amerika Serikat." },
                bodyEn = desc.ifBlank { "Active legislative measure currently under consideration in the United States Congress." },
                sourceName = "US Congress",
                sourceUrl = link,
                publishedDate = pub,
                categoryHint = "A",
                defaultSection = BriefingSection.LEGISLATIVE_WATCH,
                verification = VerificationStatus.PROPOSED,
                statusId = "Legislasi",
                statusEn = "Legislation",
                baseScore = 84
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
                    bodyId = abstractText.ifBlank { "Dokumen kebijakan resmi yang diterbitkan oleh $agency di Federal Register." },
                    bodyEn = abstractText.ifBlank { "Official policy document published by $agency in the Federal Register." },
                    sourceName = agency,
                    sourceUrl = url,
                    publishedDate = pubDate,
                    categoryHint = "B",
                    defaultSection = BriefingSection.LEGISLATIVE_WATCH,
                    verification = if (isFinal) VerificationStatus.CONFIRMED else VerificationStatus.PROPOSED,
                    statusId = if (isFinal) "Kebijakan Resmi" else "Usulan Regulasi",
                    statusEn = if (isFinal) "Official Rule" else "Proposed Rule",
                    baseScore = if (isFinal) 86 else 78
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
                whatChangedId = "Ditulis oleh $authors.",
                whatChangedEn = "Authored by $authors.",
                whyItMattersId = "Naskah riset awal (preprint) yang menyajikan bukti eksperimental atau model teoretis baru.",
                whyItMattersEn = "Early research manuscript (preprint) presenting new experimental evidence or theoretical modeling.",
                mechanismId = "Sebagai naskah preprint, temuan ini belum melalui peninjauan sejawat (peer-review) dan memerlukan replikasi independen.",
                mechanismEn = "As a preprint manuscript, these findings have not yet undergone formal peer review and await independent replication.",
                actors = listOf(authors, "arXiv"),
                sourceName = "arXiv Research",
                sourceUrl = url,
                eventDate = pub,
                publishedDate = pub,
                statusLabelId = "Riset Awal",
                statusLabelEn = "Preprint",
                relevanceScore = (77 + (matchScore * 2).toInt()).coerceAtMost(93),
                scientificDossier = ScientificDossier(
                    authors = authors,
                    institutionLab = "arXiv",
                    publishedDate = pub,
                    methodologyId = "Dijelaskan lengkap pada naskah ilmiah asli.",
                    methodologyEn = "Documented in full in the original manuscript.",
                    evidenceId = summary.take(500),
                    evidenceEn = summary.take(500),
                    isPeerReviewed = false,
                    isReplicated = false,
                    verificationTier = "PREPRINT",
                    limitationsId = "Belum melalui proses peer-review jurnal.",
                    limitationsEn = "Not yet peer-reviewed.",
                    implicationsId = "Membuka arah pengujian ilmiah dan pengembangan lanjutan.",
                    implicationsEn = "Opens pathways for follow-up scientific validation and research.",
                    paperUrl = url
                )
            )
        }
    }

    private fun fetchOpenAlexCandidates(todayIso: String): List<V2BriefingItem> {
        val raw = fetchHttpsText(
            "https://api.openalex.org/works?filter=is_oa:true,type:article&search=institutional+economics+OR+public+finance+OR+semiconductor+OR+neuroscience&sort=publication_date:desc&per-page=5"
        )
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
            if (title.isBlank() || !url.startsWith("https://")) continue
            val journal = sanitizeClean(primaryLoc?.optJSONObject("source")?.optString("display_name").orEmpty())
                .ifBlank { "Academic Journal" }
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
            val authorsStr = authorList.joinToString(", ").ifBlank { "Researchers" }
            val (q, matchScore) = PermanentQuestions150Catalog.matchBestQuestion("$title $journal", "J")
            val cat = PermanentQuestions150Catalog.categoryByCode(q.categoryCode)
            val summaryId = "Studi ilmiah peer-reviewed oleh $authorsStr ($instName), diterbitkan dalam jurnal $journal dan tersedia secara akses terbuka."
            val summaryEn = "Peer-reviewed study by $authorsStr ($instName), published open-access in $journal."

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
                    whyItMattersId = "Publikasi akademik yang telah melalui penelaahan sejawat (peer-reviewed).",
                    whyItMattersEn = "Peer-reviewed academic research publication.",
                    mechanismId = "Dapat dibaca penuh melalui tautan jurnal asli di bawah.",
                    mechanismEn = "Available in full via the original journal link below.",
                    actors = listOf(authorsStr, instName),
                    sourceName = journal,
                    sourceUrl = url,
                    eventDate = pub,
                    publishedDate = pub,
                    statusLabelId = "Jurnal Ilmiah",
                    statusLabelEn = "Peer-Reviewed",
                    relevanceScore = (80 + (matchScore * 2).toInt()).coerceAtMost(94),
                    cadence = CadenceFilter.MONTHLY,
                    scientificDossier = ScientificDossier(
                        authors = authorsStr,
                        institutionLab = instName,
                        publishedDate = pub,
                        methodologyId = "Artikel jurnal peer-reviewed di $journal.",
                        methodologyEn = "Peer-reviewed journal article in $journal.",
                        evidenceId = summaryId,
                        evidenceEn = summaryEn,
                        isPeerReviewed = true,
                        isReplicated = false,
                        verificationTier = "PEER_REVIEWED",
                        limitationsId = "Lihat naskah lengkap untuk batas metodologi.",
                        limitationsEn = "Refer to the full paper for methodological scope.",
                        implicationsId = "Kontribusi ilmiah terverifikasi pada bidang terkait.",
                        implicationsEn = "Verified scholarly contribution in its field.",
                        paperUrl = url
                    )
                )
            )
        }
        return out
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
                for (entry in doc.select("item").take(2)) {
                    val title = sanitizeClean(entry.selectFirst("title")?.text().orEmpty())
                    val link = entry.selectFirst("link")?.text()?.trim().orEmpty()
                    val rawDesc = entry.selectFirst("description")?.text().orEmpty()
                    val desc = sanitizeClean(rawDesc)
                    val pub = parseDateToIso(entry.selectFirst("pubDate")?.text().orEmpty(), todayIso)
                    val img = extractImageFromEntry(entry, rawDesc)
                    if (title.isBlank() || !link.startsWith("https://")) continue

                    val stage = PermanentQuestions150Catalog.classifyTechStage(title, desc)
                    val (q, matchScore) = PermanentQuestions150Catalog.matchBestQuestion("$company $title $desc", "G")
                    val cat = PermanentQuestions150Catalog.categoryByCode("G")
                    val cleanBody = desc.ifBlank { "Rilis riset dan rekayasa terbaru dari $company." }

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
                            whatHappenedId = cleanBody,
                            whatHappenedEn = cleanBody,
                            whatChangedId = "$company · ${stage.labelId}",
                            whatChangedEn = "$company · ${stage.labelEn}",
                            whyItMattersId = "Pembaruan langsung dari kanal riset dan teknik resmi $company.",
                            whyItMattersEn = "Direct update from $company's official engineering and research channel.",
                            mechanismId = "Merupakan publikasi resmi perusahaan; evaluasi independen diperlukan untuk memvalidasi klaim performa di lapangan.",
                            mechanismEn = "Official company release; independent benchmarks are needed to validate real-world performance claims.",
                            actors = listOf(company),
                            sourceName = company,
                            sourceUrl = link,
                            eventDate = pub,
                            publishedDate = pub,
                            statusLabelId = stage.labelId,
                            statusLabelEn = stage.labelEn,
                            relevanceScore = (81 + (matchScore * 2).toInt()).coerceAtMost(94),
                            imageUrl = img,
                            companyProjectDossier = CompanyProjectDossier(
                                companyName = company,
                                projectName = title,
                                intendedPurposeId = cleanBody.take(380),
                                intendedPurposeEn = cleanBody.take(380),
                                stage = stage,
                                technicalNoveltyId = "Rilis teknis resmi $company.",
                                technicalNoveltyEn = "Official technical release by $company.",
                                infrastructureOrCapex = company,
                                commercialApplicationId = "Ekosistem produk, AI, dan infrastruktur komputasi.",
                                commercialApplicationEn = "Product ecosystem, AI, and computing infrastructure.",
                                competitiveImplicationsId = "Memperkuat posisi produk dan riset $company.",
                                competitiveImplicationsEn = "Advances $company's technical and product roadmap.",
                                claimVsEvidenceId = "Rilis resmi perusahaan; bedakan klaim internal dari pengujian independen.",
                                claimVsEvidenceEn = "Official corporate disclosure; distinguish internal claims from independent testing.",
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
        limit: Int
    ): List<V2BriefingItem> {
        val xml = fetchHttpsText(url)
        val doc = Jsoup.parse(xml, "", Parser.xmlParser())
        return doc.select("item").take(limit).mapNotNull { item ->
            val title = sanitizeClean(item.selectFirst("title")?.text().orEmpty())
            val link = item.selectFirst("link")?.text()?.trim().orEmpty()
            val rawDesc = item.selectFirst("content|encoded, description")?.text().orEmpty()
            val desc = sanitizeClean(rawDesc).take(650)
            val pub = parseDateToIso(item.selectFirst("pubDate")?.text().orEmpty(), todayIso)
            val img = extractImageFromEntry(item, rawDesc)
            if (title.isBlank() || !link.startsWith("https://")) return@mapNotNull null
            buildNaturalItem(
                title = title,
                bodyId = desc.ifBlank { title },
                bodyEn = desc.ifBlank { title },
                sourceName = sourceName,
                sourceUrl = link,
                publishedDate = pub,
                categoryHint = categoryHint,
                defaultSection = defaultSection,
                verification = VerificationStatus.CONFIRMED,
                statusId = "",
                statusEn = "",
                baseScore = 80,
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
        cadence: CadenceFilter = CadenceFilter.DAILY,
        limit: Int
    ): List<V2BriefingItem> {
        val xml = fetchHttpsText(url)
        val doc = Jsoup.parse(xml, "", Parser.xmlParser())
        return doc.select("entry").take(limit).mapNotNull { entry ->
            val title = sanitizeClean(entry.selectFirst("title")?.text().orEmpty())
            val link = entry.selectFirst("link[rel=alternate][href], link[href]")?.attr("href")?.trim().orEmpty()
            val rawContent = entry.selectFirst("content, summary")?.text().orEmpty()
            val summary = sanitizeClean(rawContent).take(680)
            val pub = entry.selectFirst("published, updated")?.text()?.take(10)?.ifBlank { todayIso } ?: todayIso
            val img = extractImageFromEntry(entry, rawContent)
            if (title.isBlank() || !link.startsWith("https://")) return@mapNotNull null
            buildNaturalItem(
                title = title,
                bodyId = summary.ifBlank { title },
                bodyEn = summary.ifBlank { title },
                sourceName = sourceName,
                sourceUrl = link,
                publishedDate = pub,
                categoryHint = categoryHint,
                defaultSection = defaultSection,
                verification = VerificationStatus.CONFIRMED,
                statusId = "Analisis",
                statusEn = "Analysis",
                baseScore = 81,
                cadence = cadence,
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
            imageUrl = imageUrl
        )
    }

    fun sanitizeClean(raw: String): String {
        if (raw.isBlank()) return ""
        val decoded = Jsoup.parse(raw).text()
        return Jsoup.parse(decoded).text()
            .replace(Regex("\\[/?[a-zA-Z0-9_-]+(?:\\s+[^\\]]*)?\\]"), " ")
            .replace(Regex("\\{\\{[^}]*\\}\\}"), " ")
            .replace("`", "")
            .replace(Regex("(?i)CC[- ]?BY(?:[- ]?(?:SA|NC|ND))?(?:\\s*\\d\\.\\d)?"), "")
            .replace(Regex("(?i)Creative\\s+Commons(?:\\s+Attribution)?[^.,;\\n]*"), "")
            .replace(Regex("(?i)The post .* appeared first on .*"), "")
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
            whatHappenedId = sanitizeClean(obj.optString("what_happened_id")),
            whatHappenedEn = sanitizeClean(obj.optString("what_happened_en")),
            whatChangedId = sanitizeClean(obj.optString("what_changed_id")),
            whatChangedEn = sanitizeClean(obj.optString("what_changed_en")),
            whyItMattersId = sanitizeClean(obj.optString("why_it_matters_id")),
            whyItMattersEn = sanitizeClean(obj.optString("why_it_matters_en")),
            mechanismId = sanitizeClean(obj.optString("mechanism_id")),
            mechanismEn = sanitizeClean(obj.optString("mechanism_en")),
            actors = actors.ifEmpty { listOf(obj.optString("source_name", "Raily")) },
            sourceName = sanitizeClean(obj.optString("source_name")),
            sourceUrl = url,
            eventDate = obj.optString("event_date", todayIsoDate()),
            publishedDate = obj.optString("published_date", todayIsoDate()),
            statusLabelId = sanitizeClean(obj.optString("status_label_id")),
            statusLabelEn = sanitizeClean(obj.optString("status_label_en")),
            relevanceScore = obj.optInt("relevance_score", 75),
            cadence = runCatching { CadenceFilter.valueOf(obj.optString("cadence")) }.getOrDefault(CadenceFilter.DAILY),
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
