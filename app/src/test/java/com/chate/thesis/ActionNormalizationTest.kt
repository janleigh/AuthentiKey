package com.chate.thesis

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ActionNormalizationTest {
    @Test
    fun testFromAndNormalizeAllow() {
        assertEquals(Action.ALLOW, Action.from("ALLOW"))
        assertEquals(Action.ALLOW, Action.from("Allow"))
        assertEquals(Action.ALLOW, Action.from("allow"))
        assertEquals("ALLOW", Action.normalize("ALLOW"))
        assertEquals("ALLOW", Action.normalize("Allow"))
    }

    @Test
    fun testFromAndNormalizeWarn() {
        assertEquals(Action.WARN, Action.from("WARN"))
        assertEquals(Action.WARN, Action.from("Warn"))
        assertEquals(Action.WARN, Action.from("warn"))
        assertEquals("WARN", Action.normalize("WARN"))
        assertEquals("WARN", Action.normalize("Warn"))
    }

    @Test
    fun testFromAndNormalizeStepUp() {
        assertEquals(Action.STEP_UP_AUTH, Action.from("STEP_UP_AUTH"))
        assertEquals(Action.STEP_UP_AUTH, Action.from("STEP_UP"))
        assertEquals(Action.STEP_UP_AUTH, Action.from("Step-Up Authentication"))
        assertEquals(Action.STEP_UP_AUTH, Action.from("step-up auth"))
        assertEquals("STEP_UP_AUTH", Action.normalize("STEP_UP_AUTH"))
        assertEquals("STEP_UP_AUTH", Action.normalize("STEP_UP"))
        assertEquals("STEP_UP_AUTH", Action.normalize("Step-Up Authentication"))
    }

    @Test
    fun testFromAndNormalizeBlock() {
        assertEquals(Action.BLOCK_SESSION, Action.from("BLOCK_SESSION"))
        assertEquals(Action.BLOCK_SESSION, Action.from("BLOCK"))
        assertEquals(Action.BLOCK_SESSION, Action.from("Block Session"))
        assertEquals(Action.BLOCK_SESSION, Action.from("block session"))
        assertEquals("BLOCK_SESSION", Action.normalize("BLOCK_SESSION"))
        assertEquals("BLOCK_SESSION", Action.normalize("BLOCK"))
        assertEquals("BLOCK_SESSION", Action.normalize("Block Session"))
    }

    @Test
    fun testUnknownAndNull() {
        assertNull(Action.from(null))
        assertNull(Action.from("CUSTOM_LOG"))
        assertEquals("UNKNOWN", Action.normalize(null))
        assertEquals("CUSTOM_LOG", Action.normalize("CUSTOM_LOG"))
    }
}
