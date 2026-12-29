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
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONArray
import org.json.JSONObject
import java.util.concurrent.TimeUnit

data class BackendEditionResponse(
    val editionId: String,
    val cycleLabel: String,
    val dateLabel: String,
    val unchangedSuppressedCount: Int,
    val bundle: LiveEditorialBundle
)

/**
 * Phase 6 Production Client connecting Android to Raily's FastAPI backend (/v1/editions/latest).
 * Enforces HTTPS-only connections, optional Bearer authentication, and zero-secret defaults.
 */
object RailyBackendClient {

    private val client: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(10, TimeUnit.SECONDS)
        .readTimeout(18, TimeUnit.SECONDS)
        .callTimeout(22, TimeUnit.SECONDS)
        .build()

    suspend fun fetchLatestEdition(
        baseUrl: String,
        bearerToken: String = ""
    ): BackendEditionResponse = withContext(Dispatchers.IO) {
        val cleanBase = baseUrl.trim().trimEnd('/')
        require(cleanBase.startsWith("https://", ignoreCase = true)) {
            "Raily backend URL must use HTTPS: $cleanBase"
        }
        val reqBuilder = Request.Builder()
            .url("$cleanBase/v1/editions/latest")
            .header("Accept", "application/json")
            .header("User-Agent", "RailyAndroid/1.0")
        if (bearerToken.isNotBlank()) {
            reqBuilder.header("Authorization", "Bearer ${bearerToken.trim()}")
        }
        val rawJson = client.newCall(reqBuilder.build()).execute().use { resp ->
            if (!resp.isSuccessful) {
                throw IllegalStateException("Raily Backend HTTP ${resp.code}")
            }
            resp.body?.string() ?: throw IllegalStateException("Empty response from Raily Backend")
        }
        parseLatestEditionJson(rawJson)
    }

    fun parseLatestEditionJson(rawJson: String): BackendEditionResponse {
        val root = JSONObject(rawJson)
        val now = System.currentTimeMillis()
        val mode = root.optString("edition_mode", "")

        if (mode == "PERSISTED_EDITION") {
            val editionId = root.optString("edition_id", "ed_$now")
            val cycleWib = root.optString("cycle_wib", "06:00 WIB")
            val dateLabel = root.optString("edition_date", "Terbaru")
            val suppressed = root.optInt("unchanged_suppressed_count", 0)
            val general = parsePersistedArticleArray(root.optJSONArray("general_articles"), BriefingEnvironment.GENERAL)
            val personal = parsePersistedArticleArray(root.optJSONArray("personal_articles"), BriefingEnvironment.PERSONAL)
            return BackendEditionResponse(
                editionId = editionId,
                cycleLabel = cycleWib,
                dateLabel = dateLabel,
                unchangedSuppressedCount = suppressed,
                bundle = LiveEditorialBundle(now, general, personal)
            )
        }

        // Handle LIVE_OPEN_SOURCE_DIRECT documents payload
        val docsArr = root.optJSONArray("documents") ?: JSONArray()
        val general = mutableListOf<EditorialArticle>()
        val personal = mutableListOf<EditorialArticle>()
        for (i in 0 until docsArr.length()) {
            val d = docsArr.optJSONObject(i) ?: continue
            val srcId = d.optString("source_id", "")
            val url = d.optString("url", "").trim()
            val title = d.optString("canonical_title", "").trim()
            if (!url.startsWith("https://") || title.isBlank()) continue
            val inst = d.optString("institution_name", "Open Source")
            val excerpt = d.optString("excerpt", title).ifBlank { title }
            val isPersonal = srcId.startsWith("personal_")
            val env = if (isPersonal) BriefingEnvironment.PERSONAL else BriefingEnvironment.GENERAL
            val art = EditorialArticle(
                id = "be_doc_${url.hashCode()}",
                environment = env,
                cadence = if (isPersonal) CadenceFilter.MONTHLY else CadenceFilter.DAILY,
                pillarId = srcId.uppercase().replace('_', ' '),
                pillarEn = srcId.uppercase().replace('_', ' '),
                institutionBadge = inst,
                accentKey = if (isPersonal) "navy" else "red",
                headlineId = title,
                headlineEn = title,
                subheadlineId = excerpt.take(260),
                subheadlineEn = excerpt.take(260),
                leadSummaryId = excerpt,
                leadSummaryEn = excerpt,
                bodyMarkdownId = excerpt,
                bodyMarkdownEn = excerpt,
                evidencePoints = listOf(
                    EvidencePoint(
                        epistemicClass = runCatching { EpistemicClass.valueOf(d.optString("epistemic_default")) }
                            .getOrDefault(EpistemicClass.OFFICIAL_STATEMENT),
                        textId = "$inst: $title",
                        textEn = "$inst: $title",
                        sourceRef = inst
                    )
                ),
                whatToWatchNextId = "Pantau perkembangan pada sumber asli di bawah.",
                whatToWatchNextEn = "Watch updates at the primary source link below.",
                readMinutes = 3,
                isDemonstration = false,
                alternativeLinks = listOf(
                    AlternativeSourceLink(
                        title = title,
                        publisher = inst,
                        url = url,
                        category = SourceCategory.OFFICIAL_INSTITUTION,
                        perspectiveId = "Dokumen sumber primer dari backend Raily ($inst).",
                        perspectiveEn = "Primary source document via Raily backend ($inst)."
                    )
                ),
                sourceUrl = url,
                languageTag = if (d.optString("original_language") == "id") "id" else "both"
            )
            if (isPersonal) personal.add(art) else general.add(art)
        }
        return BackendEditionResponse(
            editionId = "be_live_$now",
            cycleLabel = "LIVE WIB",
            dateLabel = root.optString("retrieved_at_wib", "").take(10).ifBlank { "Hari Ini" },
            unchangedSuppressedCount = 0,
            bundle = LiveEditorialBundle(now, general, personal)
        )
    }

    private fun parsePersistedArticleArray(
        arr: JSONArray?,
        fallbackEnv: BriefingEnvironment
    ): List<EditorialArticle> {
        if (arr == null) return emptyList()
        val out = mutableListOf<EditorialArticle>()
        for (i in 0 until arr.length()) {
            val a = arr.optJSONObject(i) ?: continue
            val evidences = buildList {
                val evArr = a.optJSONArray("evidences")
                if (evArr != null) {
                    for (j in 0 until evArr.length()) {
                        val e = evArr.optJSONObject(j) ?: continue
                        add(
                            EvidencePoint(
                                epistemicClass = runCatching { EpistemicClass.valueOf(e.optString("epistemic_class")) }
                                    .getOrDefault(EpistemicClass.VERIFIED_FACT),
                                textId = e.optString("statement_id"),
                                textEn = e.optString("statement_en", e.optString("statement_id")),
                                sourceRef = e.optString("source_ref")
                            )
                        )
                    }
                }
            }
            val citations = buildList {
                val cArr = a.optJSONArray("citations")
                if (cArr != null) {
                    for (j in 0 until cArr.length()) {
                        val c = cArr.optJSONObject(j) ?: continue
                        val url = c.optString("url", "")
                        if (!url.startsWith("https://")) continue
                        add(
                            AlternativeSourceLink(
                                title = c.optString("title"),
                                publisher = c.optString("publisher"),
                                url = url,
                                category = runCatching { SourceCategory.valueOf(c.optString("source_category")) }
                                    .getOrDefault(SourceCategory.JOURNALISM),
                                perspectiveId = c.optString("perspective_id"),
                                perspectiveEn = c.optString("perspective_en", c.optString("perspective_id"))
                            )
                        )
                    }
                }
            }
            val legObj = a.optJSONObject("legislative_record")
            val legTracker = legObj?.let { l ->
                LegislativeTracker(
                    billNumber = l.optString("bill_number", ""),
                    congressSession = l.optString("congress_session", "119th Congress"),
                    chamber = l.optString("chamber", "United States Congress"),
                    committee = l.optString("committee", ""),
                    sponsor = "Congress.gov",
                    stagesId = listOf("Pengajuan", "Komite", "1 Kamar", "2 Kamar", "Public Law"),
                    stagesEn = listOf("Introduced", "Committee", "1 Chamber", "Both Chambers", "Public Law"),
                    currentStageIndex = if (l.optBoolean("is_enacted_law", false)) 4 else 1,
                    isEnactedLaw = l.optBoolean("is_enacted_law", false),
                    cboSummaryId = l.optString("cbo_summary_id", ""),
                    cboSummaryEn = l.optString("cbo_summary_id", ""),
                    nextStepId = l.optString("stage", ""),
                    nextStepEn = l.optString("stage", "")
                )
            }
            val execObj = a.optJSONObject("executive_action")
            val execTracker = execObj?.let { x ->
                ExecutiveActionTracker(
                    actionTypeId = x.optString("action_type", ""),
                    actionTypeEn = x.optString("action_type", ""),
                    agency = x.optString("agency", ""),
                    legalAuthority = x.optString("legal_authority", ""),
                    stagesId = listOf("Usulan", "Komentar Publik", "Aturan Final", "Implementasi"),
                    stagesEn = listOf("Proposed", "Public Comment", "Final Rule", "Implementation"),
                    currentStageIndex = 1,
                    courtChallengeId = x.optString("court_challenge_status", "Belum ada catatan gugatan."),
                    courtChallengeEn = x.optString("court_challenge_status", "No court stay recorded.")
                )
            }

            out.add(
                EditorialArticle(
                    id = a.getString("id"),
                    environment = runCatching { BriefingEnvironment.valueOf(a.optString("environment")) }
                        .getOrDefault(fallbackEnv),
                    cadence = runCatching { CadenceFilter.valueOf(a.optString("cadence")) }
                        .getOrDefault(CadenceFilter.DAILY),
                    pillarId = a.optString("pillar_id"),
                    pillarEn = a.optString("pillar_en", a.optString("pillar_id")),
                    institutionBadge = a.optString("institution_badge"),
                    accentKey = if (fallbackEnv == BriefingEnvironment.GENERAL) "red" else "navy",
                    headlineId = a.optString("headline_id"),
                    headlineEn = a.optString("headline_en", a.optString("headline_id")),
                    subheadlineId = a.optString("subheadline_id"),
                    subheadlineEn = a.optString("subheadline_en", a.optString("subheadline_id")),
                    leadSummaryId = a.optString("subheadline_id"),
                    leadSummaryEn = a.optString("subheadline_en", a.optString("subheadline_id")),
                    bodyMarkdownId = a.optString("body_markdown_id"),
                    bodyMarkdownEn = a.optString("body_markdown_en", a.optString("body_markdown_id")),
                    evidencePoints = evidences,
                    whatToWatchNextId = a.optString("what_to_watch_next_id"),
                    whatToWatchNextEn = a.optString("what_to_watch_next_en", a.optString("what_to_watch_next_id")),
                    readMinutes = a.optInt("read_minutes", 3).coerceAtLeast(1),
                    editionCycle = EditionCycle.MORNING_06,
                    isDemonstration = a.optBoolean("is_demonstration", false),
                    usStateCode = a.optString("us_state_code", "").ifBlank { null },
                    legislativeTracker = legTracker,
                    executiveTracker = execTracker,
                    alternativeLinks = citations,
                    sourceUrl = citations.firstOrNull()?.url,
                    languageTag = "both"
                )
            )
        }
        return out
    }
}
