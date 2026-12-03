package com.chate.thesis

import android.content.Context
import android.content.SharedPreferences

/**
 * Persists user consent for the AuthentiKey Data Privacy Agreement and Terms of Usage.
 */
class PrivacyConsentPreferences(private val prefs: SharedPreferences) {
    constructor(context: Context) : this(
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE),
    )

    companion object {
        const val PREFS_NAME = "thesis_privacy_consent_prefs"
        const val KEY_ACCEPTED = "privacy_consent_accepted"
        const val KEY_ACCEPTED_VERSION = "privacy_consent_version"
        const val KEY_ACCEPTED_TIMESTAMP = "privacy_consent_timestamp_ms"
        const val CURRENT_CONSENT_VERSION = 1
    }

    fun hasAcceptedConsent(): Boolean {
        return prefs.getBoolean(KEY_ACCEPTED, false) &&
            prefs.getInt(KEY_ACCEPTED_VERSION, 0) >= CURRENT_CONSENT_VERSION
    }

    fun getAcceptedTimestamp(): Long = prefs.getLong(KEY_ACCEPTED_TIMESTAMP, 0L)

    fun getAcceptedVersion(): Int = prefs.getInt(KEY_ACCEPTED_VERSION, 0)

    fun acceptConsent(timestampMs: Long = System.currentTimeMillis()) {
        prefs.edit()
            .putBoolean(KEY_ACCEPTED, true)
            .putInt(KEY_ACCEPTED_VERSION, CURRENT_CONSENT_VERSION)
            .putLong(KEY_ACCEPTED_TIMESTAMP, timestampMs)
            .apply()
    }

    fun revokeConsent() {
        prefs.edit()
            .putBoolean(KEY_ACCEPTED, false)
            .putInt(KEY_ACCEPTED_VERSION, 0)
            .putLong(KEY_ACCEPTED_TIMESTAMP, 0L)
            .apply()
    }
}
