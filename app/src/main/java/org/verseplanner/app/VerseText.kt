package org.verseplanner.app

import org.jsoup.Jsoup
import java.text.BreakIterator
import java.util.Locale

object VerseTextParser {
    fun parseChapter(
        html: String,
        book: BookOfMormonBook,
        chapter: Int,
        expectedLocaleTag: String? = null,
    ): List<ScriptureVerse> {
        val document = Jsoup.parse(html)
        val pageLocaleTag = document.selectFirst("html")?.attr("lang").orEmpty()
        if (expectedLocaleTag != null &&
            (pageLocaleTag.isBlank() || !sameLanguage(pageLocaleTag, expectedLocaleTag))
        ) return emptyList()

        return document.select("p.verse[id^=p]").mapNotNull { paragraph ->
            val verseNumber = paragraph.id().removePrefix("p").toIntOrNull() ?: return@mapNotNull null
            val cleanParagraph = paragraph.clone()
            cleanParagraph.select(".verse-number, sup.marker").remove()
            val text = normalizeWhitespace(cleanParagraph.text())
            if (text.isBlank()) return@mapNotNull null
            ScriptureVerse(ScriptureReference(book, chapter, verseNumber), text)
        }.sortedBy { it.reference.verse }
    }

    private fun normalizeWhitespace(value: String): String =
        value.replace('\u00a0', ' ').replace(Regex("\\s+"), " ").trim()

    private fun sameLanguage(pageTag: String, expectedTag: String): Boolean {
        val pageLocale = Locale.forLanguageTag(pageTag)
        val expectedLocale = Locale.forLanguageTag(expectedTag)
        val pageLanguage = pageLocale.language.lowercase(Locale.ROOT).let(::normalizeLanguageCode)
        val expectedLanguage = expectedLocale.language.lowercase(Locale.ROOT).let(::normalizeLanguageCode)
        if (pageLanguage != expectedLanguage) return false
        val expectedScript = expectedLocale.script
        return expectedScript.isBlank() || expectedScript == pageLocale.script
    }

    private fun normalizeLanguageCode(language: String): String =
        when (language) {
            "hye", "hyw" -> "hy"
            else -> language
        }
}

object VerseWordCounter {
    fun count(text: String, localeTag: String): Int {
        val locale = Locale.forLanguageTag(localeTag)
        val iterator = BreakIterator.getWordInstance(locale)
        iterator.setText(text)
        var count = 0
        var start = iterator.first()
        var end = iterator.next()
        while (end != BreakIterator.DONE) {
            val segment = text.substring(start, end)
            if (segment.codePoints().anyMatch { Character.isLetterOrDigit(it) }) count++
            start = end
            end = iterator.next()
        }
        return count
    }
}

fun buildVerseLink(languageCode: String, reference: ScriptureReference): String =
    "https://www.churchofjesuschrist.org/study/scriptures/bofm/" +
        "${reference.book.slug}/${reference.chapter}?lang=$languageCode&id=p${reference.verse}#p${reference.verse}"

