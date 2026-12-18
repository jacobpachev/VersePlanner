package org.verseplanner.app

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.jsoup.Jsoup
import java.io.File

class ScriptureRepository(
    private val cacheDirectory: File,
    private val fetchHtml: (String) -> String = { url ->
        Jsoup.connect(url).userAgent("VersePlanner/1.0").timeout(20_000).get().html()
    },
) {
    init {
        cacheDirectory.mkdirs()
    }

    suspend fun languages(): List<LanguageChoice> = withContext(Dispatchers.IO) {
        val cacheFile = File(cacheDirectory, "bom-language-catalog.html")
        val fresh = runCatching {
            fetchHtml(LANGUAGE_CATALOG_URL).also { storeCache(cacheFile, it) }
        }.getOrNull()
        val html = fresh ?: if (cacheFile.exists()) cacheFile.readText() else null
        val parsed = html?.let(LanguageCatalogParser::parse).orEmpty()
        if (parsed.isEmpty()) throw ScriptureLoadException(
            "Could not load the Book of Mormon language list. Connect to the internet and try again.",
        )
        parsed
    }

    suspend fun passage(
        language: LanguageChoice,
        start: ScriptureReference,
        count: Int,
    ): List<ScriptureVerse> = withContext(Dispatchers.IO) {
        require(count > 0) { "Select at least one reader." }
        if (language.videoOnly) {
            throw ScriptureLoadException("${language.name} is available as video, so its verses cannot be word-counted.")
        }

        val results = mutableListOf<ScriptureVerse>()
        var chapterCursor: ScriptureReference? = start
        var firstChapter = true

        while (results.size < count && chapterCursor != null) {
            val current = chapterCursor
            val verses = chapter(language, current.book, current.chapter)
            if (firstChapter && verses.none { it.reference.verse == start.verse }) {
                throw ScriptureLoadException("${start.label} is not available in ${language.name}.")
            }
            val candidates = verses.filter { !firstChapter || it.reference.verse >= start.verse }
            for (verse in candidates.take(count - results.size)) {
                val previous = results.lastOrNull()?.reference
                val expectedVerse = when {
                    previous == null -> start.verse
                    previous.book == verse.reference.book && previous.chapter == verse.reference.chapter -> previous.verse + 1
                    else -> 1
                }
                if (verse.reference.verse != expectedVerse) {
                    throw ScriptureLoadException(
                        "A consecutive passage from ${start.label} is not available in ${language.name}.",
                    )
                }
                results += verse
            }
            firstChapter = false
            if (results.size < count) chapterCursor = current.nextChapter()
        }

        if (results.size < count) {
            throw ScriptureLoadException(
                "Only ${results.size} verse(s) remain from ${start.label}; choose fewer readers or an earlier verse.",
            )
        }
        results
    }

    private suspend fun chapter(
        language: LanguageChoice,
        book: BookOfMormonBook,
        chapter: Int,
    ): List<ScriptureVerse> = withContext(Dispatchers.IO) {
        val cacheFile = File(cacheDirectory, "${language.websiteCode}-${book.slug}-$chapter.html")
        val pageUrl = "$SCRIPTURE_ROOT/${book.slug}/$chapter?lang=${language.websiteCode}"
        val fresh = runCatching {
            fetchHtml(pageUrl).also { storeCache(cacheFile, it) }
        }.getOrNull()
        val html = fresh ?: if (cacheFile.exists()) cacheFile.readText() else null
            ?: throw ScriptureLoadException("Could not load ${book.name} $chapter. Check your internet connection.")
        val verses = VerseTextParser.parseChapter(html, book, chapter, language.pageLocaleTag)
        if (verses.isEmpty()) {
            throw ScriptureLoadException("${book.name} $chapter is not available in ${language.name}.")
        }
        verses
    }

    private fun storeCache(file: File, html: String) {
        file.writeText(html)
        file.setLastModified(System.currentTimeMillis())
        cacheDirectory.listFiles { candidate ->
            candidate.isFile && candidate.extension == "html" && candidate.name != LANGUAGE_CACHE_NAME
        }
            .orEmpty()
            .sortedByDescending { it.lastModified() }
            .drop(MAX_CACHED_PAGES)
            .forEach { it.delete() }
    }

    companion object {
        const val LANGUAGE_CATALOG_URL =
            "https://www.churchofjesuschrist.org/study/manual/translations-and-downloads/scriptures/book-of-mormon?lang=eng"
        private const val SCRIPTURE_ROOT = "https://www.churchofjesuschrist.org/study/scriptures/bofm"
        private const val MAX_CACHED_PAGES = 25
        private const val LANGUAGE_CACHE_NAME = "bom-language-catalog.html"

    }
}

class ScriptureLoadException(message: String) : Exception(message)

