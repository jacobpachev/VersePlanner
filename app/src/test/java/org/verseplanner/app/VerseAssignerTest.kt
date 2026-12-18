package org.verseplanner.app

import org.junit.Assert.assertEquals
import org.junit.Test

class VerseAssignerTest {
    @Test
    fun shortestGoesToLeastExperiencedAndTiesKeepScriptureOrder() {
        val alma = BookOfMormonBook.fromName("Alma")!!
        val verses = listOf(
            ScriptureVerse(ScriptureReference(alma, 32, 28), "alpha beta"),
            ScriptureVerse(ScriptureReference(alma, 32, 29), "short"),
            ScriptureVerse(ScriptureReference(alma, 32, 30), "one two"),
        )

        val result = VerseAssigner.assign(listOf("MoMo", "Jakey", "Dad"), verses, "en")

        assertEquals(listOf("Alma 32:29", "Alma 32:28", "Alma 32:30"), result.map { it.countedVerse.verse.reference.label })
        assertEquals(listOf(1, 2, 2), result.map { it.countedVerse.wordCount })
    }

    @Test(expected = IllegalArgumentException::class)
    fun requiresOneVersePerReader() {
        VerseAssigner.assign(listOf("Dad", "Mom"), emptyList(), "en")
    }
}

