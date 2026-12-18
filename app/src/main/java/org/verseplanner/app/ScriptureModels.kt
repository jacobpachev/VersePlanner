package org.verseplanner.app

data class BookOfMormonBook(
    val name: String,
    val slug: String,
    val chapterCount: Int,
) {
    companion object {
        val all = listOf(
            BookOfMormonBook("1 Nephi", "1-ne", 22),
            BookOfMormonBook("2 Nephi", "2-ne", 33),
            BookOfMormonBook("Jacob", "jacob", 7),
            BookOfMormonBook("Enos", "enos", 1),
            BookOfMormonBook("Jarom", "jarom", 1),
            BookOfMormonBook("Omni", "omni", 1),
            BookOfMormonBook("Words of Mormon", "w-of-m", 1),
            BookOfMormonBook("Mosiah", "mosiah", 29),
            BookOfMormonBook("Alma", "alma", 63),
            BookOfMormonBook("Helaman", "hel", 16),
            BookOfMormonBook("3 Nephi", "3-ne", 30),
            BookOfMormonBook("4 Nephi", "4-ne", 1),
            BookOfMormonBook("Mormon", "morm", 9),
            BookOfMormonBook("Ether", "ether", 15),
            BookOfMormonBook("Moroni", "moro", 10),
        )

        private val byName = all.associateBy { it.name.lowercase() }

        fun fromName(name: String): BookOfMormonBook? = byName[name.trim().lowercase()]

        fun fromSlug(slug: String): BookOfMormonBook? = all.firstOrNull { it.slug == slug }
    }
}

data class ScriptureReference(
    val book: BookOfMormonBook,
    val chapter: Int,
    val verse: Int,
) {
    val label: String get() = "${book.name} $chapter:$verse"

    fun nextChapter(): ScriptureReference? {
        if (chapter < book.chapterCount) return copy(chapter = chapter + 1, verse = 1)
        val nextBook = BookOfMormonBook.all.getOrNull(BookOfMormonBook.all.indexOf(book) + 1)
            ?: return null
        return ScriptureReference(nextBook, chapter = 1, verse = 1)
    }

    companion object {
        private val pattern = Regex("^(.+?)\\s+(\\d+)(?::(\\d+))?$")

        fun parse(input: String): ScriptureReference? {
            val match = pattern.matchEntire(input.trim()) ?: return null
            val book = BookOfMormonBook.fromName(match.groupValues[1]) ?: return null
            val chapter = match.groupValues[2].toIntOrNull()?.takeIf { it > 0 } ?: return null
            val verse = match.groupValues[3].takeIf(String::isNotEmpty)?.toIntOrNull() ?: 1
            if (verse <= 0) return null
            if (chapter > book.chapterCount) return null
            return ScriptureReference(book, chapter, verse)
        }
    }
}

data class ScriptureVerse(
    val reference: ScriptureReference,
    val text: String,
)

data class CountedVerse(
    val verse: ScriptureVerse,
    val wordCount: Int,
)

data class ReaderAssignment(
    val reader: String,
    val countedVerse: CountedVerse,
)

data class LanguageChoice(
    val name: String,
    val websiteCode: String,
    val localeTag: String,
    val videoOnly: Boolean = false,
    val pageLocaleTag: String = localeTag,
)

