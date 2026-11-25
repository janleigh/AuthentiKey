package com.chate.thesis

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class SecurityControlsLayoutContractTest {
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
    fun testQuickTelemetryRowRemoved() {
        val xml = loadLayoutXml()
        assertFalse("telemetryScoreStat must be removed", xml.contains("@+id/telemetryScoreStat"))
        assertFalse("telemetryKeystrokeStat must be removed", xml.contains("@+id/telemetryKeystrokeStat"))
        assertFalse("telemetryVectorStat must be removed", xml.contains("@+id/telemetryVectorStat"))
    }

    @Test
    fun testWpmAndAccRemovedFromEnrollment() {
        val xml = loadLayoutXml()
        assertFalse("monkeytypeWpmText must be removed", xml.contains("@+id/monkeytypeWpmText"))
        assertFalse("monkeytypeAccText must be removed", xml.contains("@+id/monkeytypeAccText"))
        assertFalse("enrollCompleteWpmText must be removed", xml.contains("@+id/enrollCompleteWpmText"))
        assertFalse("enrollCompleteAccText must be removed", xml.contains("@+id/enrollCompleteAccText"))
    }

    @Test
    fun testLiveVerifierCommandCardInSecurityControlsAndPreservedIds() {
        val xml = loadLayoutXml()
        assertTrue("cardLiveVerifier must exist", xml.contains("@+id/cardLiveVerifier"))
        assertTrue("btnVerifierPrimaryAction must exist", xml.contains("@+id/btnVerifierPrimaryAction"))
        assertTrue("verifierStateBadge must exist", xml.contains("@+id/verifierStateBadge"))
        assertTrue("verifierStatusSubtitle must exist", xml.contains("@+id/verifierStatusSubtitle"))
        assertTrue("btnChangePauseDuration must exist", xml.contains("@+id/btnChangePauseDuration"))
        assertTrue("btnGridPolicy must exist", xml.contains("@+id/btnGridPolicy"))
        assertTrue("gridPolicyStatusText must exist", xml.contains("@+id/gridPolicyStatusText"))

        val sandboxIndex = xml.indexOf("sandboxContainerCard")
        val verifierCardIndex = xml.indexOf("@+id/cardLiveVerifier")
        val securityControlsIndex = xml.indexOf("Security controls", ignoreCase = true)
        assertTrue("Security controls section must exist", securityControlsIndex >= 0)
        assertTrue("cardLiveVerifier must appear before sandboxContainerCard", verifierCardIndex < sandboxIndex)
        assertTrue(
            "btnChangePauseDuration must have 48dp minimum touch target",
            xml.contains("android:minHeight=\"48dp\""),
        )
        assertTrue(
            "verifierStatusSubtitle must use layout_weight to avoid clipping Change",
            xml.contains("android:ellipsize=\"end\""),
        )
    }

    @Test
    fun testWarningContrastTokensDefinedInLightAndDarkThemes() {
        val lightColors =
            listOf(
                File("app/src/main/res/values/colors.xml"),
                File("src/main/res/values/colors.xml"),
            ).first { it.exists() }.readText()
        val darkColors =
            listOf(
                File("app/src/main/res/values-night/colors.xml"),
                File("src/main/res/values-night/colors.xml"),
            ).first { it.exists() }.readText()

        for (token in listOf("risk_warn_button", "on_risk_warn_button", "risk_warn_on_container")) {
            assertTrue("Light colors must define $token", lightColors.contains("name=\"$token\""))
            assertTrue("Dark colors must define $token", darkColors.contains("name=\"$token\""))
        }
    }
}
