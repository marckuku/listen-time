package io.github.marckuku.listentime.core.book

import io.github.marckuku.listentime.core.book.engine.*
import io.github.marckuku.listentime.core.book.model.*
import kotlin.coroutines.coroutineContext
import kotlinx.coroutines.ensureActive
import org.jsoup.Jsoup
import org.jsoup.parser.Parser

object RssReader {
    data class Page(val items: List<RssArticle>, val next: String? = null)

    fun fromWebsite(url: String, html: String): RssSource {
        val doc = Jsoup.parse(html, url, Parser.xmlParser())
        val feed = doc.selectFirst("rss, feed, channel") != null
        require(feed || doc.selectFirst("html, body, head") != null)
        return RssSource(url, doc.selectFirst("title")?.text()?.ifBlank { null } ?: url, singleUrl = !feed)
    }

    private fun absolute(base: String, link: String): String = when {
        link.isBlank() || SourceLink.parse(link) != null -> link
        else -> BookNetworkUtils.getAbsoluteURL(base, link)
    }

    private suspend fun resolve(source: RssSource, value: String): String {
        if (!value.startsWith("@js:") && !value.startsWith("<js>")) return value
        return AnalyzeRule(RuleData(), source).setBaseUrl(source.sourceUrl).setCoroutineContext(coroutineContext)
            .evalJS(value.drop(4).removeSuffix("</js>"))?.toString().orEmpty()
    }

    suspend fun categories(source: RssSource): List<Pair<String, String>> {
        val raw = resolve(source, source.sortUrl.orEmpty().trim())
        return raw.split("&&", "\n").mapNotNull { row ->
            val url = row.substringAfter("::", if (source.singleUrl) row else "").trim()
            if (url.isEmpty()) null else row.substringBefore("::", "").trim() to url
        }.ifEmpty { listOf("" to source.sourceUrl) }
    }

    private suspend fun request(source: RssSource, url: String, data: RuleData, page: Int? = null, key: String? = null): StrResponse {
        val request = AnalyzeUrl(url, key = key, page = page, baseUrl = source.sourceUrl,
            source = source, ruleData = data, coroutineContext = coroutineContext)
        val response = request.getStrResponseAwait()
        val result = source.loginCheckJs?.takeIf { it.isNotBlank() }?.let {
            request.evalJS(it, response) as? StrResponse
        } ?: response
        check(result.code in 200..299 && !result.body.isNullOrBlank())
        return result
    }

    suspend fun page(source: RssSource, url: String, page: Int, search: String): Page {
        val data = RuleData()
        if (search.isNotBlank()) {
            data.putVariable("key", search)
            data.putVariable("searchKey", search)
        }
        val response = request(source, url, data, page, search)
        val body = response.body.orEmpty()
        val listRule = source.ruleArticles
        if (listRule.isNullOrBlank()) return xml(source.sourceUrl, response.url, body)
        val rule = AnalyzeRule(data, source).setCoroutineContext(coroutineContext)
            .setContent(body, response.url).setRedirectUrl(response.url)
        val elements = rule.getElements(listRule.removePrefix("-"))
        val next = when {
            source.ruleNextPage.isNullOrBlank() -> null
            source.ruleNextPage.equals("PAGE", true) -> url
            else -> absolute(response.url, rule.getString(source.ruleNextPage)).ifBlank { null }
        }
        val items = elements.mapNotNull { item ->
            coroutineContext.ensureActive()
            val row = RuleData().apply { variableMap.putAll(data.variableMap) }
            rule.setRuleData(row).setContent(item)
            val title = rule.getString(source.ruleTitle)
            val date = rule.getString(source.rulePubDate)
            val description = rule.getString(source.ruleDescription)
            val image = absolute(response.url, rule.getString(source.ruleImage))
            val link = absolute(response.url, rule.getString(source.ruleLink))
            if (title.isBlank() || (link.isBlank() && description.isBlank())) null
            else RssArticle(source.sourceUrl, title, link.ifBlank { source.sourceUrl }, description, date, image, row.variableMap)
        }
        return Page(if (listRule.startsWith("-")) items.reversed() else items, next)
    }

    internal fun xml(origin: String, base: String, body: String): Page {
        val doc = Jsoup.parse(body, base, Parser.xmlParser())
        require(doc.selectFirst("rss, feed, channel, item, entry") != null)
        val items = doc.select("item, entry").mapNotNull { item ->
            fun field(vararg names: String) = names.firstNotNullOfOrNull { name ->
                item.children().firstOrNull { it.tagName().equals(name, true) }
            }
            val title = field("title")?.text().orEmpty()
            val anchor = item.selectFirst("link[rel=alternate]") ?: field("link")
            val link = anchor?.let { it.attr("href").ifEmpty { it.text() } }.orEmpty()
            val content = field("content:encoded", "content", "description", "summary")
            val html = if (content?.children()?.isNotEmpty() == true) content.html() else content?.wholeText().orEmpty()
            if (title.isBlank() || (link.isBlank() && html.isBlank())) return@mapNotNull null
            val image = field("media:thumbnail", "media:content", "enclosure")?.attr("url").orEmpty()
            RssArticle(origin, title, absolute(base, link).ifEmpty { origin }, html,
                field("pubDate", "published", "updated")?.text().orEmpty(), absolute(base, image))
        }
        return Page(items)
    }

    suspend fun content(source: RssSource, article: RssArticle): String? {
        if (article.start) return resolve(source, source.startHtml.orEmpty()).also { check(it.isNotBlank()) }
        if (article.body.isNotBlank()) return article.body
        if (source.ruleContent.isNullOrBlank()) return null
        val data = RuleData().apply { variableMap.putAll(article.variables) }
        val response = request(source, article.link, data)
        return AnalyzeRule(data, source).setCoroutineContext(coroutineContext)
            .setContent(response.body, response.url).setRedirectUrl(response.url)
            .getString(source.ruleContent, unescape = false).ifBlank { null }
    }
}
