package org.verseplanner.app

import org.jsoup.Jsoup
import java.util.Locale

object LanguageCatalogParser {
    private val codeOverrides = mapOf(
        "cmn-hans" to "zhs",
        "cmn-hant" to "zho",
        "zh-hans" to "zhs",
        "zh-hant" to "zho",
    )

    fun parse(html: String): List<LanguageChoice> {
        val document = Jsoup.parse(html)
        return document.select("table tr").mapNotNull { row ->
            val name = row.selectFirst("th a[href*='/languages/']")?.text()?.trim()
                ?: return@mapNotNull null
            val title = row.selectFirst("td span.language[lang]") ?: return@mapNotNull null
            val localeTag = title.attr("lang").trim()
            val code = toWebsiteCode(localeTag, name) ?: return@mapNotNull null
            LanguageChoice(
                name = name,
                websiteCode = code,
                localeTag = localeTagFor(name, localeTag),
                videoOnly = name.contains("sign language", ignoreCase = true),
                pageLocaleTag = pageLocaleTagFor(name, localeTag),
            )
        }
            .distinctBy { it.websiteCode }
            .sortedBy { it.name.lowercase(Locale.ROOT) }
    }

    fun toWebsiteCode(localeTag: String, languageName: String = ""): String? {
        val normalized = localeTag.trim().replace('_', '-')
        if (normalized.isBlank()) return null
        when (languageName.lowercase(Locale.ROOT)) {
            "armenian-western" -> return "hyw"
            "armenian east" -> return "hye"
            "macedonian" -> return "mkd"
        }
        codeOverrides[normalized.lowercase(Locale.ROOT)]?.let { return it }

        val languagePart = normalized.substringBefore('-')
        if (languagePart.length == 3) return languagePart.lowercase(Locale.ROOT)
        if (languagePart.length !in 2..3) return null

        return runCatching {
            Locale.forLanguageTag(languagePart).getISO3Language().lowercase(Locale.ROOT)
        }.getOrNull()?.takeIf { it.length == 3 && it != "und" }
    }

    private fun localeTagFor(languageName: String, fallback: String): String =
        when (languageName.lowercase(Locale.ROOT)) {
            "armenian-western" -> "hyw"
            "armenian east" -> "hye"
            "macedonian" -> "mk"
            else -> fallback
        }

    private fun pageLocaleTagFor(languageName: String, fallback: String): String =
        when (languageName.lowercase(Locale.ROOT)) {
            "macedonian" -> "mk"
            else -> fallback
        }
}

