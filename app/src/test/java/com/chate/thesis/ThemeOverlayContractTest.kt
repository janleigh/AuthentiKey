package com.chate.thesis

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class ThemeOverlayContractTest {
    private fun loadProjectFile(relativePath: String): String {
        val candidates =
            listOf(
                File("app/$relativePath"),
                File(relativePath),
                File("/workspaces/thesis-system/app/$relativePath"),
            )
        val file =
            candidates.firstOrNull { it.exists() }
                ?: throw IllegalStateException("$relativePath not found")
        return file.readText()
    }

    @Test
    fun amoledOverlayMustDeclareEmptyParentSoItDoesNotClobberMonetOrPalettes() {
        val xml = loadProjectFile("src/main/res/values/palette_themes.xml")
        assertTrue(
            "Theme.Thesis.Amoled must declare parent=\"\" so Android does not implicitly inherit Theme.Thesis",
            xml.contains("<style name=\"Theme.Thesis.Amoled\" parent=\"\">"),
        )
    }

    @Test
    fun applicationDoesNotRegisterGlobalDynamicColorsCallbackAfterAmoledOverlay() {
        val src = loadProjectFile("src/main/java/com/chate/thesis/ThesisApplication.kt")
        assertFalse(
            "DynamicColors.applyToActivitiesIfAvailable runs in super.onCreate and overwrites AMOLED surfaces",
            src.contains("applyToActivitiesIfAvailable"),
        )
    }
}
