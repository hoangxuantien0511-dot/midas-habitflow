package com.midas.habitflow.domain.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class HabitAppearanceTest {

    @Test
    fun `preset keywords pick matching icon and color`() {
        assertEquals("water", HabitAppearance.suggestIconKey("Drink water"))
        assertEquals("sky", HabitAppearance.suggestColorKey("Drink water"))
        assertEquals("book", HabitAppearance.suggestIconKey("Read 10 pages"))
        assertEquals("amber", HabitAppearance.suggestColorKey("Read 10 pages"))
        assertEquals("walk", HabitAppearance.suggestIconKey("Walk 10 minutes"))
        assertEquals("forest", HabitAppearance.suggestColorKey("Walk 10 minutes"))
        assertEquals("no_phone", HabitAppearance.suggestIconKey("No doomscrolling"))
        assertEquals("leaf", HabitAppearance.suggestIconKey("Meditate 5 min"))
        assertEquals("bolt", HabitAppearance.suggestIconKey("Morning run"))
    }

    @Test
    fun `unknown name gets deterministic valid keys`() {
        val icon = HabitAppearance.suggestIconKey("Practice guitar")
        val color = HabitAppearance.suggestColorKey("Practice guitar")

        assertTrue(HabitAppearance.isValidIconKey(icon))
        assertTrue(HabitAppearance.isValidColorKey(color))
        assertEquals(icon, HabitAppearance.suggestIconKey("  practice GUITAR  "))
        assertEquals(color, HabitAppearance.suggestColorKey("  practice GUITAR  "))
    }

    @Test
    fun `resolve keeps valid keys and falls back for invalid ones`() {
        assertEquals("bolt", HabitAppearance.resolveIconKey("bolt", "Drink water"))
        assertEquals("rose", HabitAppearance.resolveColorKey("rose", "Drink water"))
        assertEquals("water", HabitAppearance.resolveIconKey("not-an-icon", "Drink water"))
        assertEquals("sky", HabitAppearance.resolveColorKey(null, "Drink water"))
        assertEquals("water", HabitAppearance.resolveIconKey("", "Drink water"))
    }

    @Test
    fun `validity rejects empty and unknown keys`() {
        assertFalse(HabitAppearance.isValidIconKey(null))
        assertFalse(HabitAppearance.isValidIconKey(""))
        assertFalse(HabitAppearance.isValidIconKey("rocket"))
        assertFalse(HabitAppearance.isValidColorKey("black"))
        assertTrue(HabitAppearance.isValidIconKey(HabitAppearance.ICON_KEYS.last()))
        assertTrue(HabitAppearance.isValidColorKey(HabitAppearance.COLOR_KEYS.last()))
    }
}
