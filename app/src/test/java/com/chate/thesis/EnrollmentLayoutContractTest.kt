package com.chate.thesis

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class EnrollmentLayoutContractTest {
    private fun loadLayoutXml(): String {
        val candidates =
            listOf(
                File("app/src/main/res/layout/activity_main.xml"),
                File("src/main/res/layout/activity_main.xml"),
                File("/workspaces/thesis-system/app/src/main/res/layout/activity_main.xml"),
            )
        val file =
            candidates.firstOrNull { it.exists() }
                ?: throw IllegalStateException("activity_main.xml not found")
        return file.readText()
    }

    @Test
    fun step3ContainsRoundHeaderAndTransitionCardIds() {
        val xml = loadLayoutXml()
        val requiredIds =
            listOf(
                "@+id/enrollRoundHeaderCard",
                "@+id/enrollRoundBadge",
                "@+id/enrollRoundInstruction",
                "@+id/monkeytypeArenaCard",
                "@+id/enrollRoundTransitionCard",
                "@+id/enrollTransitionTitle",
                "@+id/enrollTransitionNextPace",
                "@+id/enrollTransitionNextInstruction",
                "@+id/btnStartNextRound",
                "@+id/enrollLanguageChipGroup",
                "@+id/chipLangEnglish",
                "@+id/chipLangTagalog",
                "@+id/chipLangHiligaynon",
                "@+id/chipLangAklanon",
            )
        for (id in requiredIds) {
            assertTrue("Missing required Step 3 view id: $id", xml.contains(id))
        }
        assertFalse("Legacy pace label 'Natural Typing' must be removed", xml.contains("Natural Typing"))
        assertFalse("Legacy 250 keystroke placeholder must be removed", xml.contains("Keystrokes: 0 / 250"))
        assertFalse("Legacy ~250 keys onboarding copy must be updated", xml.contains("~250 keys"))
    }
}
