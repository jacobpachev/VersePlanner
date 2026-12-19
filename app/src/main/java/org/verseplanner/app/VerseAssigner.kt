package org.verseplanner.app

object VerseAssigner {
    fun assign(
        weakestToStrongestReaders: List<String>,
        verses: List<ScriptureVerse>,
        localeTag: String,
    ): List<ReaderAssignment> {
        require(weakestToStrongestReaders.isNotEmpty()) { "Select at least one reader." }
        require(verses.size >= weakestToStrongestReaders.size) { "There are not enough verses for the selected readers." }

        val sortedVerses = verses.take(weakestToStrongestReaders.size)
            .map { CountedVerse(it, VerseWordCounter.count(it.text, localeTag)) }
            .withIndex()
            .sortedWith(compareBy<IndexedValue<CountedVerse>> { it.value.wordCount }.thenBy { it.index })
            .map { it.value }

        return weakestToStrongestReaders.mapIndexed { index, reader ->
            ReaderAssignment(reader, sortedVerses[index])
        }.sortedBy { assignment ->
            verses.indexOfFirst { it.reference == assignment.countedVerse.verse.reference }
        }
    }
}

