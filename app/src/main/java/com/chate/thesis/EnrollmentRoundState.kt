package com.chate.thesis

const val ENROLLMENT_ROUNDS = 3
const val KEYSTROKES_PER_ROUND = 150
const val TOTAL_ENROLLMENT_KEYSTROKES = ENROLLMENT_ROUNDS * KEYSTROKES_PER_ROUND
const val MIN_ENROLLMENT_VECTORS = 5

data class EnrollmentRoundCue(
    val round: Int,
    val paceTitle: String,
    val instruction: String,
)

data class EnrollmentRoundSnapshot(
    val currentRound: Int,
    val roundKeystrokes: Int,
    val awaitingNextRound: Boolean,
    val totalKeystrokes: Int,
    val status: String,
)

fun roundCueFor(round: Int): EnrollmentRoundCue {
    return when (round.coerceIn(1, ENROLLMENT_ROUNDS)) {
        1 ->
            EnrollmentRoundCue(
                round = 1,
                paceTitle = "Natural Typing",
                instruction = "Type at your normal everyday pace.",
            )
        2 ->
            EnrollmentRoundCue(
                round = 2,
                paceTitle = "Natural Typing",
                instruction = "Take a brief pause if needed, then type naturally again.",
            )
        else ->
            EnrollmentRoundCue(
                round = 3,
                paceTitle = "Final Calibration",
                instruction = "One last natural typing round to lock in your rhythm.",
            )
    }
}

fun calculateRoundProgressPct(
    roundKeystrokes: Int,
    awaitingNextRound: Boolean,
): Double {
    if (awaitingNextRound) return 100.0
    return (roundKeystrokes.toDouble() / KEYSTROKES_PER_ROUND * 100.0).coerceIn(0.0, 100.0)
}

fun calculateOverallProgressPct(
    currentRound: Int,
    roundKeystrokes: Int,
    awaitingNextRound: Boolean,
    status: String,
): Double {
    if (status == "READY" || status == "ACTIVE") return 100.0
    val completedRounds = (currentRound - 1).coerceIn(0, ENROLLMENT_ROUNDS - 1)
    val effectiveRoundKs =
        if (awaitingNextRound) {
            KEYSTROKES_PER_ROUND
        } else {
            roundKeystrokes.coerceIn(0, KEYSTROKES_PER_ROUND)
        }
    val totalEffective = completedRounds * KEYSTROKES_PER_ROUND + effectiveRoundKs
    return (totalEffective.toDouble() / TOTAL_ENROLLMENT_KEYSTROKES * 100.0).coerceIn(0.0, 100.0)
}

fun formatImeEnrollmentBadge(
    currentRound: Int,
    roundKeystrokes: Int,
    awaitingNextRound: Boolean,
): String {
    val round = currentRound.coerceIn(1, ENROLLMENT_ROUNDS)
    if (awaitingNextRound) return "R$round DONE"
    val pct = calculateRoundProgressPct(roundKeystrokes, false).toInt()
    return "R$round • $pct%"
}

fun applyEnrollmentWindow(
    state: EnrollmentRoundSnapshot,
    windowKeystrokes: Int,
    totalVectorCount: Int,
): EnrollmentRoundSnapshot {
    if (state.status != "PENDING" || state.awaitingNextRound) return state

    val safeDelta = windowKeystrokes.coerceAtLeast(0)
    val nextRoundKs = state.roundKeystrokes + safeDelta
    val nextTotalKs = state.totalKeystrokes + safeDelta
    val round = state.currentRound.coerceIn(1, ENROLLMENT_ROUNDS)

    return if (nextRoundKs >= KEYSTROKES_PER_ROUND) {
        if (round < ENROLLMENT_ROUNDS) {
            state.copy(
                currentRound = round,
                roundKeystrokes = nextRoundKs,
                awaitingNextRound = true,
                totalKeystrokes = nextTotalKs,
                status = "PENDING",
            )
        } else if (totalVectorCount >= MIN_ENROLLMENT_VECTORS) {
            state.copy(
                currentRound = ENROLLMENT_ROUNDS,
                roundKeystrokes = nextRoundKs,
                awaitingNextRound = false,
                totalKeystrokes = nextTotalKs,
                status = "READY",
            )
        } else {
            state.copy(
                currentRound = ENROLLMENT_ROUNDS,
                roundKeystrokes = nextRoundKs,
                awaitingNextRound = false,
                totalKeystrokes = nextTotalKs,
                status = "PENDING",
            )
        }
    } else {
        state.copy(
            currentRound = round,
            roundKeystrokes = nextRoundKs,
            awaitingNextRound = false,
            totalKeystrokes = nextTotalKs,
            status = "PENDING",
        )
    }
}

fun advanceEnrollmentRound(state: EnrollmentRoundSnapshot): EnrollmentRoundSnapshot {
    if (state.status != "PENDING" || !state.awaitingNextRound || state.currentRound >= ENROLLMENT_ROUNDS) {
        return state
    }
    return state.copy(
        currentRound = state.currentRound + 1,
        roundKeystrokes = 0,
        awaitingNextRound = false,
    )
}

fun migrateLegacyEnrollmentState(
    status: String,
    keystrokeCount: Int,
): EnrollmentRoundSnapshot {
    val safeKs = keystrokeCount.coerceAtLeast(0)
    if (status == "READY" || status == "ACTIVE") {
        return EnrollmentRoundSnapshot(
            currentRound = ENROLLMENT_ROUNDS,
            roundKeystrokes = KEYSTROKES_PER_ROUND,
            awaitingNextRound = false,
            totalKeystrokes = safeKs,
            status = status,
        )
    }
    return when {
        safeKs < KEYSTROKES_PER_ROUND ->
            EnrollmentRoundSnapshot(
                currentRound = 1,
                roundKeystrokes = safeKs,
                awaitingNextRound = false,
                totalKeystrokes = safeKs,
                status = "PENDING",
            )
        safeKs < 2 * KEYSTROKES_PER_ROUND ->
            EnrollmentRoundSnapshot(
                currentRound = 1,
                roundKeystrokes = safeKs,
                awaitingNextRound = true,
                totalKeystrokes = safeKs,
                status = "PENDING",
            )
        else ->
            EnrollmentRoundSnapshot(
                currentRound = 2,
                roundKeystrokes = KEYSTROKES_PER_ROUND,
                awaitingNextRound = true,
                totalKeystrokes = safeKs,
                status = "PENDING",
            )
    }
}
