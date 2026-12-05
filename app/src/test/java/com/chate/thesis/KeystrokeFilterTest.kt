package com.chate.thesis

import android.view.KeyEvent
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class KeystrokeFilterTest {
    @Test
    fun testIsLetterOrDigitKeyCode_letters() {
        // All letters A-Z (key codes 29..54) must be accepted
        for (code in KeyEvent.KEYCODE_A..KeyEvent.KEYCODE_Z) {
            assertTrue("Keycode $code (A-Z) should be valid letter", FeatureExtractor.isLetterOrDigitKeyCode(code))
        }
    }

    @Test
    fun testIsLetterOrDigitKeyCode_numbers() {
        // Standard numbers 0-9 (key codes 7..16)
        for (code in KeyEvent.KEYCODE_0..KeyEvent.KEYCODE_9) {
            assertTrue("Keycode $code (0-9) should be valid digit", FeatureExtractor.isLetterOrDigitKeyCode(code))
        }
        // Numpad numbers 0-9 (key codes 144..153)
        for (code in KeyEvent.KEYCODE_NUMPAD_0..KeyEvent.KEYCODE_NUMPAD_9) {
            assertTrue("Keycode $code (Numpad 0-9) should be valid digit", FeatureExtractor.isLetterOrDigitKeyCode(code))
        }
    }

    @Test
    fun testIsLetterOrDigitKeyCode_nonAlphanumericRejected() {
        // Non-letter and non-number keys must be rejected
        val rejectedKeys =
            listOf(
                KeyEvent.KEYCODE_SPACE,
                KeyEvent.KEYCODE_DEL,
                KeyEvent.KEYCODE_ENTER,
                KeyEvent.KEYCODE_COMMA,
                KeyEvent.KEYCODE_PERIOD,
                KeyEvent.KEYCODE_SEMICOLON,
                KeyEvent.KEYCODE_MINUS,
                KeyEvent.KEYCODE_PLUS,
                KeyEvent.KEYCODE_SLASH,
                KeyEvent.KEYCODE_BACKSLASH,
                KeyEvent.KEYCODE_AT,
                KeyEvent.KEYCODE_POUND,
                KeyEvent.KEYCODE_STAR,
                KeyEvent.KEYCODE_GRAVE,
                KeyEvent.KEYCODE_EQUALS,
                KeyEvent.KEYCODE_SHIFT_LEFT,
                KeyEvent.KEYCODE_SHIFT_RIGHT,
                KeyEvent.KEYCODE_TAB,
            )

        for (code in rejectedKeys) {
            assertFalse("Keycode $code should be rejected as non-alphanumeric", FeatureExtractor.isLetterOrDigitKeyCode(code))
        }
    }

    @Test
    fun testExtractFiltersOutNonLettersAndNumbers() {
        val extractor = FeatureExtractor()

        // Construct a sequence: 'h', 'i', [SPACE], [DEL], '!'
        val events =
            listOf(
                // 'h' (letter - KEYCODE_H = 36)
                KeystrokeEvent(KeyEvent.KEYCODE_H, 0, 100.0),
                KeystrokeEvent(KeyEvent.KEYCODE_H, 1, 180.0),
                // 'i' (letter - KEYCODE_I = 37)
                KeystrokeEvent(KeyEvent.KEYCODE_I, 0, 220.0),
                KeystrokeEvent(KeyEvent.KEYCODE_I, 1, 300.0),
                // [SPACE] (space - KEYCODE_SPACE = 62) -> MUST BE FILTERED OUT
                KeystrokeEvent(KeyEvent.KEYCODE_SPACE, 0, 350.0),
                KeystrokeEvent(KeyEvent.KEYCODE_SPACE, 1, 420.0),
                // [DEL] (delete - KEYCODE_DEL = 67) -> MUST BE FILTERED OUT
                KeystrokeEvent(KeyEvent.KEYCODE_DEL, 0, 480.0),
                KeystrokeEvent(KeyEvent.KEYCODE_DEL, 1, 540.0),
                // ',' (comma - KEYCODE_COMMA = 55) -> MUST BE FILTERED OUT
                KeystrokeEvent(KeyEvent.KEYCODE_COMMA, 0, 580.0),
                KeystrokeEvent(KeyEvent.KEYCODE_COMMA, 1, 640.0),
                // '9' (number - KEYCODE_9 = 16)
                KeystrokeEvent(KeyEvent.KEYCODE_9, 0, 700.0),
                KeystrokeEvent(KeyEvent.KEYCODE_9, 1, 780.0),
            )

        val fv = extractor.extract(events)
        assertNotNull("FeatureVector should be extracted for valid letter/digit events", fv)
        // Only 'h', 'i', and '9' are letters or numbers (3 keys)
        assertEquals(3, fv!!.keystrokeCount)
        assertEquals(3, fv.dwellTimes.size)
    }

    @Test
    fun testExtractReturnsNullWhenOnlyNonAlphanumericEvents() {
        val extractor = FeatureExtractor()

        val events =
            listOf(
                KeystrokeEvent(KeyEvent.KEYCODE_SPACE, 0, 100.0),
                KeystrokeEvent(KeyEvent.KEYCODE_SPACE, 1, 180.0),
                KeystrokeEvent(KeyEvent.KEYCODE_DEL, 0, 220.0),
                KeystrokeEvent(KeyEvent.KEYCODE_DEL, 1, 300.0),
                KeystrokeEvent(KeyEvent.KEYCODE_COMMA, 0, 350.0),
                KeystrokeEvent(KeyEvent.KEYCODE_COMMA, 1, 420.0),
            )

        val fv = extractor.extract(events)
        assertNull("FeatureVector should be null when no letter/digit events are present", fv)
    }
}
