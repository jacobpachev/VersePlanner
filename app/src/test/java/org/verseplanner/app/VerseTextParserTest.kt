package org.verseplanner.app

import org.junit.Assert.assertEquals
import org.junit.Test

class VerseTextParserTest {
    @Test
    fun removesVerseNumberAndFootnoteMarkerButKeepsLinkedWord() {
        val html = """
            <html><body>
              <h2>Chapter 32</h2>
              <p class="verse" id="p28"><span class="verse-number">28 </span>
                I saw <a class="study-note-ref"><sup class="marker">a</sup>word</a> today.
              </p>
              <p class="verse" id="p29"><span class="verse-number">29 </span>Next verse.</p>
              <p class="verse" id="p30-not-a-verse">Not a verse.</p>
            </body></html>
        """.trimIndent()

        val verses = VerseTextParser.parseChapter(html, BookOfMormonBook.fromName("Alma")!!, 32)

        assertEquals(listOf(28, 29), verses.map { it.reference.verse })
        assertEquals("I saw word today.", verses.first().text)
        assertEquals("Alma 32:28", verses.first().reference.label)
    }

    @Test
    fun wordCounterUsesLocaleBoundariesAndIgnoresPunctuation() {
        assertEquals(4, VerseWordCounter.count("Faith, hope, and love!", "en"))
        assertEquals(3, VerseWordCounter.count("Слово Божье истинно.", "ru"))
        assertEquals(0, VerseWordCounter.count("— … !", "en"))
    }
}

