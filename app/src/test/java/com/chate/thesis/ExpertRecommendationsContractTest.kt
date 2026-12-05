package com.chate.thesis

import android.content.SharedPreferences
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class ExpertRecommendationsContractTest {
    private fun readProjectFile(relativePath: String): String {
        val trimmed = relativePath.removePrefix("app/")
        val candidates =
            listOf(
                File(relativePath),
                File(trimmed),
                File("app/$trimmed"),
                File("/workspaces/thesis-system/$relativePath"),
            )
        val file =
            candidates.firstOrNull { it.exists() }
                ?: throw IllegalStateException("$relativePath not found")
        return file.readText()
    }

    @Test
    fun testNumericRowAppearsAboveLetterRows() {
        val xml = readProjectFile("app/src/main/res/layout/keyboard_layout.xml")
        val numberRowIdx = xml.indexOf("@+id/row_numbers")
        val letterRowIdx = xml.indexOf("@+id/row_letters_1")
        assertTrue("row_numbers must exist", numberRowIdx >= 0)
        assertTrue("row_letters_1 must exist", letterRowIdx >= 0)
        assertTrue("Numeric row must appear above letter rows", numberRowIdx < letterRowIdx)

        for (digit in 0..9) {
            assertTrue("key_$digit must exist in keyboard_layout.xml", xml.contains("@+id/key_$digit"))
        }
    }

    @Test
    fun testExpandedTouchTargetsInKeyboardAndStyles() {
        val keyboardXml = readProjectFile("app/src/main/res/layout/keyboard_layout.xml")
        val stylesXml = readProjectFile("app/src/main/res/values/styles.xml")

        assertTrue(
            "status_bar must be 48dp tall",
            keyboardXml.contains("android:id=\"@+id/status_bar\"") && keyboardXml.contains("android:layout_height=\"48dp\""),
        )
        assertTrue("btn_mode_toggle must have 48dp minWidth", keyboardXml.contains("android:minWidth=\"48dp\""))
        assertTrue("spacer_row2_left must exist for edge touch forwarding", keyboardXml.contains("@+id/spacer_row2_left"))
        assertTrue("spacer_row2_right must exist for edge touch forwarding", keyboardXml.contains("@+id/spacer_row2_right"))
        assertFalse("KeyStyle must not use layout_marginHorizontal dead zones", stylesXml.contains("layout_marginHorizontal"))
        assertFalse("KeyStyle must not use layout_marginVertical dead zones", stylesXml.contains("layout_marginVertical"))
    }

    @Test
    fun testPrivacyAgreementLayoutAndSettingsControlsExist() {
        val dialogXml = readProjectFile("app/src/main/res/layout/dialog_privacy_agreement.xml")
        val mainXml = readProjectFile("app/src/main/res/layout/activity_main.xml")

        assertTrue("cbPrivacyAgree checkbox must exist", dialogXml.contains("@+id/cbPrivacyAgree"))
        assertTrue("btnPrivacyAccept button must exist", dialogXml.contains("@+id/btnPrivacyAccept"))
        assertTrue("btnPrivacyDecline button must exist", dialogXml.contains("@+id/btnPrivacyDecline"))
        assertTrue("Privacy dialog must mention RA 10173", dialogXml.contains("10173"))

        assertTrue("switchNumberRow must exist in Settings", mainXml.contains("@+id/switchNumberRow"))
        assertTrue("switchTouchSensitivity must exist in Settings", mainXml.contains("@+id/switchTouchSensitivity"))
        assertTrue("btnViewPrivacyAgreement must exist in Settings", mainXml.contains("@+id/btnViewPrivacyAgreement"))
        assertTrue("tvPrivacyConsentStatus must exist in Settings", mainXml.contains("@+id/tvPrivacyConsentStatus"))
    }

    @Test
    fun testPrivacyConsentPreferencesLifecycle() {
        val fakePrefs = InMemorySharedPreferences()
        val consentPrefs = PrivacyConsentPreferences(fakePrefs)

        assertFalse("Consent should default to not accepted", consentPrefs.hasAcceptedConsent())
        assertEquals(0L, consentPrefs.getAcceptedTimestamp())

        consentPrefs.acceptConsent(timestampMs = 1_700_000_000_000L)
        assertTrue("Consent should be accepted after acceptConsent()", consentPrefs.hasAcceptedConsent())
        assertEquals(1_700_000_000_000L, consentPrefs.getAcceptedTimestamp())
        assertEquals(PrivacyConsentPreferences.CURRENT_CONSENT_VERSION, consentPrefs.getAcceptedVersion())

        consentPrefs.revokeConsent()
        assertFalse("Consent should be false after revokeConsent()", consentPrefs.hasAcceptedConsent())
    }

    private class InMemorySharedPreferences : SharedPreferences {
        private val data = mutableMapOf<String, Any?>()

        override fun getAll(): MutableMap<String, *> = data.toMutableMap()

        override fun getString(
            key: String?,
            defValue: String?,
        ): String? = (data[key] as? String) ?: defValue

        @Suppress("UNCHECKED_CAST")
        override fun getStringSet(
            key: String?,
            defValues: MutableSet<String>?,
        ): MutableSet<String>? = (data[key] as? MutableSet<String>) ?: defValues

        override fun getInt(
            key: String?,
            defValue: Int,
        ): Int = (data[key] as? Int) ?: defValue

        override fun getLong(
            key: String?,
            defValue: Long,
        ): Long = (data[key] as? Long) ?: defValue

        override fun getFloat(
            key: String?,
            defValue: Float,
        ): Float = (data[key] as? Float) ?: defValue

        override fun getBoolean(
            key: String?,
            defValue: Boolean,
        ): Boolean = (data[key] as? Boolean) ?: defValue

        override fun contains(key: String?): Boolean = data.containsKey(key)

        override fun edit(): SharedPreferences.Editor =
            object : SharedPreferences.Editor {
                private val pending = mutableMapOf<String, Any?>()
                private var clearAll = false

                override fun putString(
                    key: String?,
                    value: String?,
                ) = apply { if (key != null) pending[key] = value }

                override fun putStringSet(
                    key: String?,
                    values: MutableSet<String>?,
                ) = apply { if (key != null) pending[key] = values }

                override fun putInt(
                    key: String?,
                    value: Int,
                ) = apply { if (key != null) pending[key] = value }

                override fun putLong(
                    key: String?,
                    value: Long,
                ) = apply { if (key != null) pending[key] = value }

                override fun putFloat(
                    key: String?,
                    value: Float,
                ) = apply { if (key != null) pending[key] = value }

                override fun putBoolean(
                    key: String?,
                    value: Boolean,
                ) = apply { if (key != null) pending[key] = value }

                override fun remove(key: String?) = apply { if (key != null) pending[key] = null }

                override fun clear() = apply { clearAll = true }

                override fun commit(): Boolean {
                    apply()
                    return true
                }

                override fun apply() {
                    if (clearAll) data.clear()
                    pending.forEach { (k, v) -> if (v == null) data.remove(k) else data[k] = v }
                }
            }

        override fun registerOnSharedPreferenceChangeListener(listener: SharedPreferences.OnSharedPreferenceChangeListener?) {}

        override fun unregisterOnSharedPreferenceChangeListener(listener: SharedPreferences.OnSharedPreferenceChangeListener?) {}
    }
}
