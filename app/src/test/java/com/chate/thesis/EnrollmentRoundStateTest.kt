package com.chate.thesis

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class EnrollmentRoundStateTest {
    @Test
    fun round1OvershootCapsRoundAndOverallProgress() {
        val start = EnrollmentRoundSnapshot(1, 140, false, 140, "PENDING")
        val after = applyEnrollmentWindow(start, windowKeystrokes = 20, totalVectorCount = 8)

        assertEquals(1, after.currentRound)
        assertEquals(160, after.roundKeystrokes)
        assertTrue(after.awaitingNextRound)
        assertEquals("PENDING", after.status)
        assertEquals(100.0, calculateRoundProgressPct(after.roundKeystrokes, after.awaitingNextRound), 0.01)
        assertEquals(
            33.33,
            calculateOverallProgressPct(after.currentRound, after.roundKeystrokes, after.awaitingNextRound, after.status),
            0.05,
        )
        assertEquals("R1 DONE", formatImeEnrollmentBadge(after.currentRound, after.roundKeystrokes, after.awaitingNextRound))
    }

    @Test
    fun incomingWindowIgnoredWhileAwaitingNextRound() {
        val paused = EnrollmentRoundSnapshot(1, 160, true, 160, "PENDING")
        val after = applyEnrollmentWindow(paused, windowKeystrokes = 20, totalVectorCount = 9)

        assertEquals(paused, after)
    }

    @Test
    fun advanceRoundResetsRoundKeystrokesAndIsIdempotent() {
        val paused = EnrollmentRoundSnapshot(1, 160, true, 160, "PENDING")
        val round2 = advanceEnrollmentRound(paused)

        assertEquals(2, round2.currentRound)
        assertEquals(0, round2.roundKeystrokes)
        assertFalse(round2.awaitingNextRound)
        assertEquals("R2 • 0%", formatImeEnrollmentBadge(round2.currentRound, round2.roundKeystrokes, round2.awaitingNextRound))

        // Spurious second call while active must be a no-op
        assertEquals(round2, advanceEnrollmentRound(round2))
    }

    @Test
    fun round3CompletesProfileOnlyWhenVectorMinimumMet() {
        val r3LowVectors = EnrollmentRoundSnapshot(3, 140, false, 440, "PENDING")
        val stillPending = applyEnrollmentWindow(r3LowVectors, windowKeystrokes = 20, totalVectorCount = 4)
        assertEquals("PENDING", stillPending.status)
        assertFalse(stillPending.awaitingNextRound)

        val ready = applyEnrollmentWindow(r3LowVectors, windowKeystrokes = 20, totalVectorCount = 24)
        assertEquals("READY", ready.status)
        assertFalse(ready.awaitingNextRound)
        assertEquals(
            100.0,
            calculateOverallProgressPct(ready.currentRound, ready.roundKeystrokes, ready.awaitingNextRound, ready.status),
            0.01,
        )
    }

    @Test
    fun legacyMigrationPreservesReadyAndMapsPendingRows() {
        val ready = migrateLegacyEnrollmentState("READY", 250)
        assertEquals("READY", ready.status)
        assertEquals(3, ready.currentRound)
        assertFalse(ready.awaitingNextRound)

        val pendingMidRound1 = migrateLegacyEnrollmentState("PENDING", 80)
        assertEquals(1, pendingMidRound1.currentRound)
        assertEquals(80, pendingMidRound1.roundKeystrokes)
        assertFalse(pendingMidRound1.awaitingNextRound)

        val pendingPastRound1 = migrateLegacyEnrollmentState("PENDING", 160)
        assertEquals(1, pendingPastRound1.currentRound)
        assertEquals(160, pendingPastRound1.roundKeystrokes)
        assertTrue(pendingPastRound1.awaitingNextRound)
    }

    @Test
    fun roundCuesCoverAllThreeRoundsAndClampOutOfRange() {
        assertEquals(1, roundCueFor(1).round)
        assertEquals(2, roundCueFor(2).round)
        assertEquals(3, roundCueFor(3).round)
        assertTrue(roundCueFor(1).instruction.isNotBlank())
        assertTrue(roundCueFor(2).instruction.isNotBlank())
        assertTrue(roundCueFor(3).instruction.isNotBlank())
        assertEquals(roundCueFor(1), roundCueFor(0))
        assertEquals(roundCueFor(3), roundCueFor(99))
    }
}
