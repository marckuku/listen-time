package io.github.marckuku.listentime.core.book.model

import io.github.marckuku.listentime.core.platform.ConcurrentMap
import kotlinx.serialization.Serializable
import kotlinx.serialization.Transient

@Serializable
data class RssSource(
    val sourceUrl: String,
    val sourceName: String,
    val sourceGroup: String? = null,
    val enabled: Boolean = true,
    val singleUrl: Boolean = false,
    val sortUrl: String? = null,
    val ruleArticles: String? = null,
    val ruleNextPage: String? = null,
    val ruleTitle: String? = null,
    val rulePubDate: String? = null,
    val ruleDescription: String? = null,
    val ruleImage: String? = null,
    val ruleLink: String? = null,
    val ruleContent: String? = null,
    val startHtml: String? = null,
    val startStyle: String? = null,
    val startJs: String? = null,
    val style: String? = null,
    val enableJs: Boolean = true,
    val injectJs: String? = null,
    val loadWithBaseUrl: Boolean = true,
    override val header: String? = null,
    override val jsLib: String? = null,
    override val enabledCookieJar: Boolean? = true,
    override val concurrentRate: String? = null,
    override val loginUrl: String? = null,
    override val loginUi: String? = null,
    val loginCheckJs: String? = null,
) : BaseBookSource {
    @Transient private var variable = ""
    @Transient private val values = ConcurrentMap<String, String>()
    override fun getKey() = sourceUrl
    override fun getTag() = sourceName
    override fun getVariable() = variable
    override fun setVariable(variable: String?) { this.variable = variable.orEmpty() }
    override fun get(key: String) = values[key].orEmpty()
    override fun put(key: String, value: String): String { values[key] = value; return value }
    fun groups() = sourceGroup.orEmpty().split(',', '，', ';', '；').map { it.trim() }.filter { it.isNotEmpty() }
}

@Serializable
data class RssArticle(
    val origin: String,
    val title: String,
    val link: String,
    val body: String = "",
    val date: String = "",
    val image: String = "",
    val variables: Map<String, String> = emptyMap(),
    val start: Boolean = false,
) {
    val id get() = origin + "\u0000" + link + if (link == origin) title else ""
}
