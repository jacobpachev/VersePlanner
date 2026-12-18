package org.verseplanner.app

import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.nio.file.Files

class ScriptureRepositoryTest {
    @Test
    fun passageContinuesAcrossChapterBoundaryAndUsesCachedHtmlOffline() = runBlocking {
        val cache = Files.createTempDirectory("verse-planner-test").toFile()
        val requestedUrls = mutableListOf<String>()
        val online = ScriptureRepository(cache) { url ->
            requestedUrls += url
            when {
                url.contains("/alma/32?") -> chapterHtml("en", 2 to "two words", 3 to "three words here")
                url.contains("/alma/33?") -> chapterHtml("en", 1 to "next chapter")
                else -> error("Unexpected URL: $url")
            }
        }

        try {
            val start = ScriptureReference(BookOfMormonBook.fromName("Alma")!!, 32, 2)
            val language = LanguageChoice("English", "eng", "en")
            val firstPassage = online.passage(language, start, 3)

            assertEquals(listOf("Alma 32:2", "Alma 32:3", "Alma 33:1"), firstPassage.map { it.reference.label })
            assertEquals(2, requestedUrls.size)
            assertTrue(requestedUrls.all { it.contains("?lang=eng") })

            val offline = ScriptureRepository(cache) { error("Network should be unavailable") }
            val cachedPassage = offline.passage(language, start, 3)
            assertEquals(firstPassage, cachedPassage)
        } finally {
            cache.deleteRecursively()
        }
    }

    @Test
    fun rejectsGapsInPartialTextInsteadOfAssigningNonconsecutiveVerses() = runBlocking {
        val cache = Files.createTempDirectory("verse-planner-gap-test").toFile()
        try {
            val repository = ScriptureRepository(cache) { url ->
                if (url.contains("/alma/32?")) chapterHtml("en", 2 to "two words", 4 to "four words here")
                else error("Unexpected URL: $url")
            }

            val error = runCatching {
                repository.passage(
                    LanguageChoice("English", "eng", "en"),
                    ScriptureReference(BookOfMormonBook.fromName("Alma")!!, 32, 2),
                    2,
                )
            }.exceptionOrNull()

            assertTrue(error is ScriptureLoadException)
            assertTrue(error?.message.orEmpty().contains("consecutive passage"))
        } finally {
            cache.deleteRecursively()
        }
    }

    private fun chapterHtml(language: String, vararg verses: Pair<Int, String>): String = buildString {
        append("<html lang=\"").append(language).append("\"><body>")
        verses.forEach { (number, text) ->
            append("<p class=\"verse\" id=\"p").append(number).append("\">")
            append("<span class=\"verse-number\">").append(number).append(" </span>")
            append(text).append("</p>")
        }
        append("</body></html>")
    }
}

