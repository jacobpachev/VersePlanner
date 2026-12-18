package org.verseplanner.app

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test

class ReferenceAndLanguageTest {
    @Test
    fun parsesEnglishBookMormonReferencesAndRejectsInvalidOnes() {
        assertEquals("Alma 32:28", ScriptureReference.parse("  Alma 32:28 ")?.label)
        assertEquals("Alma 32:1", ScriptureReference.parse("Alma 32")?.label)
        assertEquals("1 Nephi 3:7", ScriptureReference.parse("1 Nephi 3:7")?.label)
        assertNull(ScriptureReference.parse("Genesis 1:1"))
        assertNull(ScriptureReference.parse("Alma 64:1"))
        assertNull(ScriptureReference.parse("Alma 32:0"))
    }

    @Test
    fun incrementsAcrossChapterAndBookBoundaries() {
        val endOfChapter = ScriptureReference(BookOfMormonBook.fromName("Alma")!!, 32, 63)
        val endOfBook = ScriptureReference(BookOfMormonBook.fromName("1 Nephi")!!, 22, 54)

        assertEquals("Alma 33:1", endOfChapter.nextChapter()?.label)
        assertEquals("2 Nephi 1:1", endOfBook.nextChapter()?.label)
        assertNull(ScriptureReference(BookOfMormonBook.fromName("Moroni")!!, 10, 34).nextChapter())
    }

    @Test
    fun mapsCatalogLanguageTagsToChurchLanguageCodesAndMarksVideoOnly() {
        val html = """
            <table><tbody>
              <tr><th><a href="/study/manual/translations-and-downloads/languages/english">English</a></th>
                <td><span class="language" lang="en">Book of Mormon</span></td></tr>
              <tr><th><a href="/study/manual/translations-and-downloads/languages/russian">Russian</a></th>
                <td><span class="language" lang="ru">Книга Мормона</span></td></tr>
              <tr><th><a href="/study/manual/translations-and-downloads/languages/chinese-simplified">Chinese (Simplified)</a></th>
                <td><span class="language" lang="cmn-Hans">摩尔门经</span></td></tr>
              <tr><th><a href="/study/manual/translations-and-downloads/languages/american-sign-language">American Sign Language (ASL)</a></th>
                <td><span class="language" lang="ase">Book of Mormon</span></td></tr>
            </tbody></table>
        """.trimIndent()

        val languages = LanguageCatalogParser.parse(html)

        assertEquals("eng", languages.first { it.name == "English" }.websiteCode)
        assertEquals("rus", languages.first { it.name == "Russian" }.websiteCode)
        assertEquals("zhs", languages.first { it.name == "Chinese (Simplified)" }.websiteCode)
        assertFalse(languages.first { it.name == "English" }.videoOnly)
        assertNotNull(languages.firstOrNull { it.name.startsWith("American Sign Language") && it.videoOnly })
    }
}

