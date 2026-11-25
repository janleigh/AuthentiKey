package com.chate.thesis

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class EnrollmentWordBanksTest {
    @Test
    fun exactlyFourLanguagesSupported() {
        assertEquals(
            listOf(
                EnrollmentLanguage.ENGLISH,
                EnrollmentLanguage.TAGALOG,
                EnrollmentLanguage.HILIGAYNON,
                EnrollmentLanguage.AKLANON,
            ),
            EnrollmentLanguage.entries,
        )
    }

    @Test
    fun everyWordBankHasRichUniqueLowercaseAsciiWords() {
        val asciiWordRegex = Regex("^[a-z]+$")
        for (lang in EnrollmentLanguage.entries) {
            val words = EnrollmentWordBanks.wordsFor(lang)
            assertTrue("${lang.displayName} should have at least 60 words (has ${words.size})", words.size >= 60)
            assertEquals("${lang.displayName} should not contain duplicate words", words.size, words.toSet().size)
            for (word in words) {
                assertTrue(
                    "${lang.displayName} word '$word' must be plain lowercase ASCII letters",
                    asciiWordRegex.matches(word),
                )
            }
        }
    }

    @Test
    fun fromIdResolvesLanguagesAndDefaultsToEnglish() {
        assertEquals(EnrollmentLanguage.ENGLISH, EnrollmentLanguage.fromId("english"))
        assertEquals(EnrollmentLanguage.TAGALOG, EnrollmentLanguage.fromId("tagalog"))
        assertEquals(EnrollmentLanguage.HILIGAYNON, EnrollmentLanguage.fromId("hiligaynon"))
        assertEquals(EnrollmentLanguage.AKLANON, EnrollmentLanguage.fromId("aklanon"))
        assertEquals(EnrollmentLanguage.ENGLISH, EnrollmentLanguage.fromId("unknown"))
        assertEquals(EnrollmentLanguage.ENGLISH, EnrollmentLanguage.fromId(null))
    }
}
