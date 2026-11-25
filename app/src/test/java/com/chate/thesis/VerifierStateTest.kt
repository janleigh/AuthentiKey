package com.chate.thesis

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class VerifierStateTest {
    private class FakeStorage : VerifierStorage {
        var storedModeName: String? = null
        var storedPauseUntilMs: Long = 0L

        override fun getModeName(): String? = storedModeName

        override fun getPauseUntilEpochMs(): Long = storedPauseUntilMs

        override fun save(
            modeName: String,
            pauseUntilEpochMs: Long,
        ) {
            this.storedModeName = modeName
            this.storedPauseUntilMs = pauseUntilEpochMs
        }
    }

    @Test
    fun pauseIntervalsMatchSpecOrderAndDurations() {
        val expected =
            listOf(
                "5 min" to 5 * 60_000L,
                "10 min" to 10 * 60_000L,
                "15 min" to 15 * 60_000L,
                "30 min" to 30 * 60_000L,
                "1 hr" to 60 * 60_000L,
                "2 hr" to 120 * 60_000L,
                "8 hr" to 480 * 60_000L,
            )
        assertEquals(expected, PauseInterval.entries.map { it.label to it.durationMs })
    }

    @Test
    fun resolvePausedBeforeExpiryRemainsPaused() {
        val snap = resolveVerifierState(VerifierMode.PAUSED, pauseUntilEpochMs = 10_000L, nowMs = 4_000L)
        assertEquals(VerifierMode.PAUSED, snap.mode)
        assertEquals(6_000L, snap.remainingMs)
        assertFalse(snap.autoResumed)
    }

    @Test
    fun resolvePausedAtExactBoundaryOrCorruptedTimestampAutoResumes() {
        val atBoundary = resolveVerifierState(VerifierMode.PAUSED, pauseUntilEpochMs = 10_000L, nowMs = 10_000L)
        assertEquals(VerifierMode.ACTIVE, atBoundary.mode)
        assertEquals(0L, atBoundary.remainingMs)
        assertTrue(atBoundary.autoResumed)

        val corrupted = resolveVerifierState(VerifierMode.PAUSED, pauseUntilEpochMs = 0L, nowMs = 10_000L)
        assertEquals(VerifierMode.ACTIVE, corrupted.mode)
        assertTrue(corrupted.autoResumed)
    }

    @Test
    fun preferencesAutoResumePersistsActiveAndOverwritesPauseOnChange() {
        val storage = FakeStorage()
        val prefs = VerifierPreferences(storage)

        assertEquals(VerifierMode.ACTIVE, prefs.getSnapshot(nowMs = 1_000L).mode)

        val paused5 = prefs.pauseFor(PauseInterval.MIN_5, nowMs = 1_000L)
        assertEquals(VerifierMode.PAUSED, paused5.mode)
        assertEquals(301_000L, paused5.pauseUntilEpochMs)

        val changed15 = prefs.pauseFor(PauseInterval.MIN_15, nowMs = 2_000L)
        assertEquals(VerifierMode.PAUSED, changed15.mode)
        assertEquals(902_000L, changed15.pauseUntilEpochMs)

        val resumed = prefs.getSnapshot(nowMs = 902_000L)
        assertEquals(VerifierMode.ACTIVE, resumed.mode)
        assertTrue(resumed.autoResumed)
        assertEquals(VerifierMode.ACTIVE.name, storage.storedModeName)
        assertEquals(0L, storage.storedPauseUntilMs)
    }

    @Test
    fun formatRemainingDurationHandlesMinutesHoursAndZero() {
        assertEquals("00:00", formatRemainingDuration(0L))
        assertEquals("00:00", formatRemainingDuration(-500L))
        assertEquals("00:01", formatRemainingDuration(1L))
        assertEquals("01:00", formatRemainingDuration(59_001L))
        assertEquals("14:32", formatRemainingDuration((14 * 60 + 32) * 1_000L))
        assertEquals("1:00:00", formatRemainingDuration(3_600_000L))
        assertEquals("2:05:09", formatRemainingDuration((2 * 3600 + 5 * 60 + 9) * 1_000L))
    }

    @Test
    fun keyboardSwitchPromptGuardsAllEdgeCases() {
        assertTrue(shouldPromptKeyboardSwitch(VerifierMode.ACTIVE, VerifierMode.OFF, true, true))
        assertTrue(shouldPromptKeyboardSwitch(VerifierMode.PAUSED, VerifierMode.OFF, true, true))
        assertFalse(shouldPromptKeyboardSwitch(VerifierMode.OFF, VerifierMode.OFF, true, true))
        assertFalse(shouldPromptKeyboardSwitch(VerifierMode.ACTIVE, VerifierMode.PAUSED, true, true))
        assertFalse(shouldPromptKeyboardSwitch(VerifierMode.PAUSED, VerifierMode.PAUSED, true, true))
        assertFalse(shouldPromptKeyboardSwitch(VerifierMode.ACTIVE, VerifierMode.OFF, false, true))
        assertFalse(shouldPromptKeyboardSwitch(VerifierMode.ACTIVE, VerifierMode.OFF, true, false))
    }

    @Test
    fun primaryClickDoesNotOpenPauseSheetWhenJustAutoResumed() {
        val activeNormal = resolveVerifierState(VerifierMode.ACTIVE, 0L, nowMs = 5_000L)
        assertTrue(shouldOpenPauseSheetOnPrimaryClick(activeNormal))

        val justAutoResumed = resolveVerifierState(VerifierMode.PAUSED, pauseUntilEpochMs = 5_000L, nowMs = 5_000L)
        assertFalse(shouldOpenPauseSheetOnPrimaryClick(justAutoResumed))

        val stillPaused = resolveVerifierState(VerifierMode.PAUSED, pauseUntilEpochMs = 10_000L, nowMs = 5_000L)
        assertFalse(shouldOpenPauseSheetOnPrimaryClick(stillPaused))
    }

    @Test
    fun heroBadgeOnlyResetsToAllowFromNonActiveLabels() {
        assertTrue(shouldResetHeroBadgeToAllow("STANDBY"))
        assertTrue(shouldResetHeroBadgeToAllow("PAUSED"))
        assertFalse(shouldResetHeroBadgeToAllow("ALLOW"))
        assertFalse(shouldResetHeroBadgeToAllow("WARN"))
        assertFalse(shouldResetHeroBadgeToAllow("STEP-UP"))
        assertFalse(shouldResetHeroBadgeToAllow("BLOCK"))
    }
}
