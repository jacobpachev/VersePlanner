package org.verseplanner.app

import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class LocaleWordCounterInstrumentedTest {
    @Test
    fun cjkVerseTextHasAWordCount() {
        val count = VerseWordCounter.count("摩爾門經的話", "cmn-Hant")

        assertTrue(count > 0)
    }
}

