package com.chate.thesis

import java.util.Locale

enum class VerifierMode {
    ACTIVE,
    PAUSED,
    OFF,
}

enum class PauseInterval(
    val label: String,
    val durationMs: Long,
) {
    MIN_5("5 min", 5 * 60_000L),
    MIN_10("10 min", 10 * 60_000L),
    MIN_15("15 min", 15 * 60_000L),
    MIN_30("30 min", 30 * 60_000L),
    HOUR_1("1 hr", 60 * 60_000L),
    HOUR_2("2 hr", 120 * 60_000L),
    HOUR_8("8 hr", 480 * 60_000L),
}

data class VerifierSnapshot(
    val mode: VerifierMode,
    val pauseUntilEpochMs: Long,
    val remainingMs: Long,
    val autoResumed: Boolean,
)

fun resolveVerifierState(
    storedMode: VerifierMode,
    pauseUntilEpochMs: Long,
    nowMs: Long,
): VerifierSnapshot =
    when (storedMode) {
        VerifierMode.ACTIVE ->
            VerifierSnapshot(
                mode = VerifierMode.ACTIVE,
                pauseUntilEpochMs = 0L,
                remainingMs = 0L,
                autoResumed = false,
            )
        VerifierMode.OFF ->
            VerifierSnapshot(
                mode = VerifierMode.OFF,
                pauseUntilEpochMs = 0L,
                remainingMs = 0L,
                autoResumed = false,
            )
        VerifierMode.PAUSED -> {
            val remaining = pauseUntilEpochMs - nowMs
            if (pauseUntilEpochMs <= 0L || remaining <= 0L) {
                VerifierSnapshot(
                    mode = VerifierMode.ACTIVE,
                    pauseUntilEpochMs = 0L,
                    remainingMs = 0L,
                    autoResumed = true,
                )
            } else {
                VerifierSnapshot(
                    mode = VerifierMode.PAUSED,
                    pauseUntilEpochMs = pauseUntilEpochMs,
                    remainingMs = remaining,
                    autoResumed = false,
                )
            }
        }
    }

fun formatRemainingDuration(remainingMs: Long): String {
    if (remainingMs <= 0L) return "00:00"
    val totalSeconds = (remainingMs + 999L) / 1000L
    val hours = totalSeconds / 3600L
    val minutes = (totalSeconds % 3600L) / 60L
    val seconds = totalSeconds % 60L
    return if (hours > 0L) {
        String.format(Locale.US, "%d:%02d:%02d", hours, minutes, seconds)
    } else {
        String.format(Locale.US, "%02d:%02d", minutes, seconds)
    }
}

fun shouldPromptKeyboardSwitch(
    previousMode: VerifierMode,
    newMode: VerifierMode,
    promptSettingEnabled: Boolean,
    isThesisKeyboardSelected: Boolean,
): Boolean =
    promptSettingEnabled &&
        isThesisKeyboardSelected &&
        newMode == VerifierMode.OFF &&
        previousMode != VerifierMode.OFF

fun shouldOpenPauseSheetOnPrimaryClick(snapshot: VerifierSnapshot): Boolean =
    snapshot.mode == VerifierMode.ACTIVE && !snapshot.autoResumed

fun shouldResetHeroBadgeToAllow(currentLabel: String): Boolean =
    currentLabel == "STANDBY" || currentLabel == "PAUSED"
