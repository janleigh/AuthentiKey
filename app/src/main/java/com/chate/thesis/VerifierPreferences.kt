package com.chate.thesis

import android.content.Context
import android.content.SharedPreferences

interface VerifierStorage {
    fun getModeName(): String?

    fun getPauseUntilEpochMs(): Long

    fun save(
        modeName: String,
        pauseUntilEpochMs: Long,
    )
}

private class SharedPrefsVerifierStorage(
    private val prefs: SharedPreferences,
) : VerifierStorage {
    override fun getModeName(): String? = prefs.getString(VerifierPreferences.KEY_MODE, null)

    override fun getPauseUntilEpochMs(): Long = prefs.getLong(VerifierPreferences.KEY_PAUSE_UNTIL_MS, 0L)

    override fun save(
        modeName: String,
        pauseUntilEpochMs: Long,
    ) {
        prefs.edit()
            .putString(VerifierPreferences.KEY_MODE, modeName)
            .putLong(VerifierPreferences.KEY_PAUSE_UNTIL_MS, pauseUntilEpochMs)
            .apply()
    }
}

class VerifierPreferences(
    private val storage: VerifierStorage,
) {
    constructor(context: Context) : this(
        SharedPrefsVerifierStorage(
            context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE),
        ),
    )

    companion object {
        const val PREFS_NAME = "thesis_verifier_prefs"
        const val KEY_MODE = "verifier_mode"
        const val KEY_PAUSE_UNTIL_MS = "pause_until_epoch_ms"
        const val ACTION_VERIFIER_STATE_CHANGED = "com.chate.thesis.VERIFIER_STATE_CHANGED"
    }

    fun getSnapshot(nowMs: Long = System.currentTimeMillis()): VerifierSnapshot {
        val storedMode =
            storage.getModeName()?.let { name ->
                runCatching { VerifierMode.valueOf(name) }.getOrNull()
            } ?: VerifierMode.ACTIVE
        val snapshot = resolveVerifierState(storedMode, storage.getPauseUntilEpochMs(), nowMs)
        if (snapshot.autoResumed) {
            storage.save(VerifierMode.ACTIVE.name, 0L)
        }
        return snapshot
    }

    fun activate() {
        storage.save(VerifierMode.ACTIVE.name, 0L)
    }

    fun pauseFor(
        interval: PauseInterval,
        nowMs: Long = System.currentTimeMillis(),
    ): VerifierSnapshot {
        val until = nowMs + interval.durationMs
        storage.save(VerifierMode.PAUSED.name, until)
        return VerifierSnapshot(
            mode = VerifierMode.PAUSED,
            pauseUntilEpochMs = until,
            remainingMs = interval.durationMs,
            autoResumed = false,
        )
    }

    fun turnOff() {
        storage.save(VerifierMode.OFF.name, 0L)
    }
}
