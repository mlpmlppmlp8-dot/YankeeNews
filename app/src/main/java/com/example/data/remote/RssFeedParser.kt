package com.example.data.remote

import android.util.Xml
import androidx.core.text.HtmlCompat
import com.example.data.local.NewsArticleEntity
import com.example.data.model.NewsFeedSource
import org.xmlpull.v1.XmlPullParser
import java.io.StringReader
import java.security.MessageDigest
import java.text.SimpleDateFormat
import java.util.Locale
import java.util.TimeZone

object RssFeedParser {

    private val imgSrcRegex = Regex(
        pattern = """<img[^>]+src\s*=\s*["']([^"']+)["']""",
        option = RegexOption.IGNORE_CASE
    )
    private val whitespaceCollapseRegex = Regex("""[ \t]+""")
    private val multiNewlineRegex = Regex("""\n{3,}""")

    private val datePatterns = listOf(
        "EEE, dd MMM yyyy HH:mm:ss Z",
        "EEE, dd MMM yyyy HH:mm:ss z",
        "EEE, d MMM yyyy HH:mm:ss Z",
        "EEE, d MMM yyyy HH:mm:ss z",
        "yyyy-MM-dd'T'HH:mm:ssXXX",
        "yyyy-MM-dd'T'HH:mm:ss.SSSXXX",
        "yyyy-MM-dd'T'HH:mm:ss'Z'",
        "yyyy-MM-dd'T'HH:mm:ssZ",
        "yyyy-MM-dd HH:mm:ss"
    )

    fun parse(
        xmlContent: String,
        metroId: String,
        source: NewsFeedSource,
        maxItems: Int = 22
    ): List<NewsArticleEntity> {
        val articles = mutableListOf<NewsArticleEntity>()
        val parser = Xml.newPullParser()
        parser.setFeature(XmlPullParser.FEATURE_PROCESS_NAMESPACES, false)
        parser.setInput(StringReader(xmlContent))

        var eventType = parser.eventType
        var insideItem = false

        var title = ""
        var link = ""
        var description = ""
        var contentEncoded = ""
        var pubDate = ""
        var author = ""
        var imageUrl: String? = null

        fun flushItem() {
            val cleanTitle = cleanHtmlToPlainText(title)
            val cleanLink = link.trim()
            if (cleanTitle.length >= 8 && cleanLink.startsWith("http")) {
                val rawBodyHtml = if (contentEncoded.length > description.length) {
                    contentEncoded
                } else {
                    description
                }

                if (imageUrl == null) {
                    imageUrl = extractImageFromHtml(contentEncoded)
                        ?: extractImageFromHtml(description)
                }

                val safeImage = sanitizeImageUrl(imageUrl)
                val cleanBody = extractFormattedParagraphs(rawBodyHtml)
                val cleanSummary = buildSummary(cleanHtmlToPlainText(description), cleanBody)
                val publishedMillis = parseDateMillis(pubDate)
                val wordCount = cleanBody.split(' ').count { it.isNotBlank() }
                val readMinutes = (wordCount / 180).coerceIn(1, 12)

                val uniqueId = sha256Short("${source.id}|$cleanLink")
                articles.add(
                    NewsArticleEntity(
                        id = uniqueId,
                        metroId = if (source.isHyperlocal) metroId else "national",
                        title = cleanTitle,
                        summary = cleanSummary,
                        bodyText = cleanBody.ifBlank { cleanSummary },
                        link = cleanLink,
                        imageUrl = safeImage,
                        sourceName = source.name,
                        sourceCode = source.shortCode,
                        author = cleanHtmlToPlainText(author).takeIf { it.isNotBlank() && it.length < 70 },
                        category = source.category.id,
                        isHyperlocal = source.isHyperlocal,
                        publishedAtMillis = publishedMillis,
                        readTimeMinutes = readMinutes
                    )
                )
            }
            title = ""
            link = ""
            description = ""
            contentEncoded = ""
            pubDate = ""
            author = ""
            imageUrl = null
        }

        while (eventType != XmlPullParser.END_DOCUMENT && articles.size < maxItems) {
            when (eventType) {
                XmlPullParser.START_TAG -> {
                    val tag = parser.name?.lowercase(Locale.US).orEmpty()
                    when (tag) {
                        "item", "entry" -> {
                            insideItem = true
                            title = ""
                            link = ""
                            description = ""
                            contentEncoded = ""
                            pubDate = ""
                            author = ""
                            imageUrl = null
                        }
                        else -> if (insideItem) {
                            when (tag) {
                                "title" -> title = safeNextText(parser)
                                "link" -> {
                                    val href = parser.getAttributeValue(null, "href")
                                    val rel = parser.getAttributeValue(null, "rel")
                                    val type = parser.getAttributeValue(null, "type")
                                    if (!href.isNullOrBlank()) {
                                        if (type?.startsWith("image/") == true && imageUrl == null) {
                                            imageUrl = href
                                        } else if (rel == null || rel == "alternate") {
                                            link = href
                                        }
                                    } else {
                                        val textLink = safeNextText(parser)
                                        if (textLink.isNotBlank()) link = textLink
                                    }
                                }
                                "description", "summary" -> {
                                    val text = safeNextText(parser)
                                    if (text.length > description.length) description = text
                                }
                                "content:encoded", "content" -> {
                                    val text = safeNextText(parser)
                                    if (text.length > contentEncoded.length) contentEncoded = text
                                }
                                "pubdate", "published", "updated", "dc:date" -> {
                                    val text = safeNextText(parser)
                                    if (pubDate.isBlank() && text.isNotBlank()) pubDate = text
                                }
                                "dc:creator", "author" -> {
                                    if (tag == "dc:creator") {
                                        author = safeNextText(parser)
                                    }
                                }
                                "name" -> {
                                    if (author.isBlank()) {
                                        author = safeNextText(parser)
                                    }
                                }
                                "media:content", "media:thumbnail", "enclosure" -> {
                                    val urlAttr = parser.getAttributeValue(null, "url")
                                    val typeAttr = parser.getAttributeValue(null, "type")
                                    val mediumAttr = parser.getAttributeValue(null, "medium")
                                    val isImage = mediumAttr == "image" ||
                                        typeAttr == null ||
                                        typeAttr.startsWith("image/")
                                    if (isImage && !urlAttr.isNullOrBlank() && imageUrl == null) {
                                        imageUrl = urlAttr
                                    }
                                }
                            }
                        }
                    }
                }
                XmlPullParser.END_TAG -> {
                    val tag = parser.name?.lowercase(Locale.US).orEmpty()
                    if (tag == "item" || tag == "entry") {
                        if (insideItem) {
                            flushItem()
                            insideItem = false
                        }
                    }
                }
            }
            eventType = parser.next()
        }

        return articles
    }

    private fun safeNextText(parser: XmlPullParser): String {
        return try {
            parser.nextText().orEmpty()
        } catch (_: Exception) {
            ""
        }
    }

    private fun extractImageFromHtml(html: String): String? {
        if (html.isBlank()) return null
        val match = imgSrcRegex.find(html) ?: return null
        val candidate = match.groupValues.getOrNull(1)?.trim() ?: return null
        if (candidate.contains("pixel", ignoreCase = true) ||
            candidate.contains("1x1", ignoreCase = true) ||
            candidate.contains("tracker", ignoreCase = true) ||
            candidate.endsWith(".svg", ignoreCase = true)
        ) {
            return null
        }
        return candidate
    }

    private fun sanitizeImageUrl(url: String?): String? {
        val trimmed = url?.trim()?.takeIf { it.isNotBlank() } ?: return null
        return when {
            trimmed.startsWith("https://") -> trimmed
            trimmed.startsWith("http://") -> "https://" + trimmed.removePrefix("http://")
            trimmed.startsWith("//") -> "https:$trimmed"
            else -> null
        }
    }

    private fun cleanHtmlToPlainText(raw: String): String {
        if (raw.isBlank()) return ""
        val decoded = HtmlCompat.fromHtml(raw, HtmlCompat.FROM_HTML_MODE_COMPACT).toString()
        return decoded
            .replace('\uFFFC', ' ')
            .replace('\u00A0', ' ')
            .replace(whitespaceCollapseRegex, " ")
            .replace("\r\n", "\n")
            .trim()
    }

    private fun extractFormattedParagraphs(rawHtml: String): String {
        if (rawHtml.isBlank()) return ""
        val stripped = rawHtml
            .replace(Regex("""<script[\s\S]*?</script>""", RegexOption.IGNORE_CASE), "")
            .replace(Regex("""<style[\s\S]*?</style>""", RegexOption.IGNORE_CASE), "")
            .replace(Regex("""</p>""", RegexOption.IGNORE_CASE), "</p>\n\n")
            .replace(Regex("""<br\s*/?>""", RegexOption.IGNORE_CASE), "\n")
        val text = HtmlCompat.fromHtml(stripped, HtmlCompat.FROM_HTML_MODE_COMPACT)
            .toString()
            .replace('\uFFFC', ' ')
            .replace('\u00A0', ' ')
            .replace("\r\n", "\n")
            .replace(whitespaceCollapseRegex, " ")
            .replace(multiNewlineRegex, "\n\n")
            .lines()
            .map { it.trim() }
            .filter { it.isNotEmpty() && !it.startsWith("Copyright ", ignoreCase = true) }
            .joinToString("\n\n")
        return text.trim()
    }

    private fun buildSummary(plainDesc: String, cleanBody: String): String {
        val base = when {
            plainDesc.length >= 40 -> plainDesc
            cleanBody.isNotBlank() -> cleanBody
            else -> "Tap to open the full dispatch from this local newsroom."
        }
        val singleLine = base.replace('\n', ' ').replace(whitespaceCollapseRegex, " ").trim()
        return if (singleLine.length > 220) {
            singleLine.take(217).substringBeforeLast(' ') + "…"
        } else {
            singleLine
        }
    }

    private fun parseDateMillis(raw: String): Long {
        val cleaned = raw.trim()
        if (cleaned.isBlank()) return System.currentTimeMillis()
        for (pattern in datePatterns) {
            try {
                val sdf = SimpleDateFormat(pattern, Locale.US).apply {
                    isLenient = true
                    timeZone = TimeZone.getTimeZone("UTC")
                }
                val parsed = sdf.parse(cleaned)
                if (parsed != null) return parsed.time
            } catch (_: Exception) {
                // Try next pattern
            }
        }
        return System.currentTimeMillis()
    }

    private fun sha256Short(input: String): String {
        val digest = MessageDigest.getInstance("SHA-256").digest(input.toByteArray())
        return digest.take(12).joinToString("") { "%02x".format(it) }
    }
}
