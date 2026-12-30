package com.example.data.remote

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import net.dankito.readability4j.Readability4J
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import org.jsoup.nodes.Element
import org.jsoup.nodes.Node
import org.jsoup.nodes.TextNode
import java.util.concurrent.TimeUnit

/**
 * ReadYou-inspired clean article extractor powered by dankito/Readability4J.
 * Fetches webpage HTML, strips ads/chrome via Mozilla Readability heuristics,
 * and converts the cleaned DOM into Markdown for native Compose rendering.
 */
object ArticleReaderExtractor {

    private val client: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(12, TimeUnit.SECONDS)
        .readTimeout(18, TimeUnit.SECONDS)
        .callTimeout(24, TimeUnit.SECONDS)
        .followRedirects(true)
        .build()

    private const val READER_UA =
        "Mozilla/5.0 (Linux; Android 14; Pixel 8) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/126.0.0.0 Mobile Safari/537.36"

    // Strict 2 MB cap prevents OOM on abnormally large or malformed web pages
    private const val MAX_HTML_BYTES = 2 * 1024 * 1024

    suspend fun fetchAndExtract(article: LiveNewsArticle): ExtractedReaderArticle = withContext(Dispatchers.IO) {
        require(article.url.startsWith("https://", ignoreCase = true)) {
            "Blocked non-HTTPS article URL for security"
        }
        val req = Request.Builder()
            .url(article.url)
            .header("User-Agent", READER_UA)
            .header("Accept", "text/html,application/xhtml+xml,application/xml;q=0.9,*/*;q=0.8")
            .build()

        val html = client.newCall(req).execute().use { resp ->
            if (!resp.isSuccessful) {
                throw IllegalStateException("HTTP ${resp.code} while fetching article")
            }
            val body = resp.body ?: throw IllegalStateException("Empty HTML body")
            val contentLength = body.contentLength()
            if (contentLength > MAX_HTML_BYTES) {
                throw IllegalStateException("Article page exceeds 2 MB reader safety limit")
            }
            val source = body.source()
            source.request(MAX_HTML_BYTES.toLong() + 1L)
            if (source.buffer.size > MAX_HTML_BYTES) {
                throw IllegalStateException("Article page exceeds 2 MB reader safety limit")
            }
            source.readUtf8()
        }

        extractFromHtml(
            url = article.url,
            html = html,
            fallbackTitle = article.title,
            domain = article.domain,
            imageUrl = article.imageUrl
        )
    }

    fun extractFromHtml(
        url: String,
        html: String,
        fallbackTitle: String,
        domain: String,
        imageUrl: String?
    ): ExtractedReaderArticle {
        val parsed = Readability4J(url, html).parse()
        val resolvedTitle = LiveEditorialFetcher.sanitizeEditorialText(parsed.title.orEmpty())
            .ifBlank { LiveEditorialFetcher.sanitizeEditorialText(fallbackTitle) }
        val byline = parsed.byline?.let { LiveEditorialFetcher.sanitizeEditorialText(it) }
            ?.takeIf { it.isNotBlank() }

        val rawMarkdown = parsed.articleContent?.let { domElement ->
            convertElementToMarkdown(domElement).trim()
        }.takeIf { !it.isNullOrBlank() }
            ?: parsed.textContent?.trim()?.let { plain ->
                plain.split(Regex("\\n{2,}"))
                    .map { LiveEditorialFetcher.sanitizeEditorialText(it) }
                    .filter { it.isNotBlank() }
                    .joinToString("\n\n")
            }
            ?: "Teks lengkap belum dapat dimuat dari $domain. Ketuk Buka Asli di bawah untuk membaca langsung di halaman penerbit."

        val markdown = rawMarkdown
            .split(Regex("\\n{2,}"))
            .map { block ->
                val trimmed = block.trim()
                val prefix = when {
                    trimmed.startsWith("### ") -> "### "
                    trimmed.startsWith("## ") -> "## "
                    trimmed.startsWith("> ") -> "> "
                    else -> ""
                }
                val cleanBody = LiveEditorialFetcher.sanitizeEditorialText(trimmed.removePrefix(prefix))
                if (cleanBody.isBlank()) "" else "$prefix$cleanBody"
            }
            .filter { block ->
                val low = block.lowercase()
                block.isNotBlank() &&
                    !low.contains("creative commons") &&
                    !low.contains("cc by") &&
                    !low.contains("cc-by") &&
                    !low.contains("cc.by") &&
                    !low.contains("republished from") &&
                    !low.contains("diterbitkan kembali dari") &&
                    !low.contains("dilisensikan di bawah") &&
                    !low.contains("licensed under")
            }
            .joinToString("\n\n")
            .trim()

        val wordCount = markdown.split(Regex("\\s+")).count { it.isNotBlank() }
        val readMinutes = (wordCount / 210).coerceAtLeast(1)

        return ExtractedReaderArticle(
            url = url,
            title = resolvedTitle,
            byline = byline,
            domain = domain,
            imageUrl = imageUrl,
            markdownContent = markdown,
            estimatedReadMinutes = readMinutes,
            isFromCache = false
        )
    }

    fun serializeToJson(extracted: ExtractedReaderArticle): String {
        return JSONObject()
            .put("url", extracted.url)
            .put("title", extracted.title)
            .put("byline", extracted.byline ?: "")
            .put("domain", extracted.domain)
            .put("imageUrl", extracted.imageUrl ?: "")
            .put("markdownContent", extracted.markdownContent)
            .put("estimatedReadMinutes", extracted.estimatedReadMinutes)
            .toString()
    }

    fun deserializeFromJson(rawJson: String): ExtractedReaderArticle {
        val obj = JSONObject(rawJson)
        return ExtractedReaderArticle(
            url = obj.getString("url"),
            title = obj.getString("title"),
            byline = obj.optString("byline", "").ifBlank { null },
            domain = obj.optString("domain", ""),
            imageUrl = obj.optString("imageUrl", "").ifBlank { null },
            markdownContent = obj.getString("markdownContent"),
            estimatedReadMinutes = obj.optInt("estimatedReadMinutes", 1).coerceAtLeast(1),
            isFromCache = true
        )
    }

    private fun convertElementToMarkdown(root: Element): String {
        val sb = StringBuilder()
        appendChildrenMarkdown(root, sb)
        return sb.toString()
            .replace(Regex("\\n{3,}"), "\n\n")
            .trim()
    }

    private fun appendChildrenMarkdown(parent: Node, sb: StringBuilder) {
        for (child in parent.childNodes()) {
            when (child) {
                is TextNode -> {
                    val normalized = child.text().replace(Regex("\\s+"), " ")
                    if (normalized.isNotBlank()) {
                        sb.append(normalized)
                    }
                }
                is Element -> {
                    when (child.tagName().lowercase()) {
                        "h1", "h2" -> {
                            val txt = child.text().trim()
                            if (txt.isNotBlank()) sb.append("\n\n## ").append(txt).append("\n\n")
                        }
                        "h3", "h4" -> {
                            val txt = child.text().trim()
                            if (txt.isNotBlank()) sb.append("\n\n### ").append(txt).append("\n\n")
                        }
                        "p" -> {
                            val inner = StringBuilder()
                            appendChildrenMarkdown(child, inner)
                            val cleaned = inner.toString().trim()
                            if (cleaned.isNotBlank()) sb.append("\n\n").append(cleaned).append("\n\n")
                        }
                        "blockquote" -> {
                            val txt = child.text().trim()
                            if (txt.isNotBlank()) sb.append("\n\n> ").append(txt).append("\n\n")
                        }
                        "ul", "ol" -> {
                            sb.append("\n\n")
                            child.children().forEach { li ->
                                val itemText = li.text().trim()
                                if (itemText.isNotBlank()) {
                                    sb.append("- ").append(itemText).append("\n")
                                }
                            }
                            sb.append("\n")
                        }
                        "strong", "b" -> {
                            val txt = child.text().trim()
                            if (txt.isNotBlank()) sb.append(" **").append(txt).append("** ")
                        }
                        "em", "i" -> {
                            val txt = child.text().trim()
                            if (txt.isNotBlank()) sb.append(" *").append(txt).append("* ")
                        }
                        "br" -> sb.append("\n")
                        "hr" -> sb.append("\n\n---\n\n")
                        "script", "style", "noscript", "svg", "button", "form", "nav", "footer", "iframe", "aside", "figure", "figcaption", "code", "pre" -> {
                            // Strip non-editorial chrome and raw code blocks
                        }
                        else -> appendChildrenMarkdown(child, sb)
                    }
                }
            }
        }
    }
}
