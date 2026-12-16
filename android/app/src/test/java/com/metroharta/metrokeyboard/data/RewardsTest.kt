package com.metroharta.metrokeyboard.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class RewardsTest {

    private fun theme(id: String, bonus: Boolean, chars: Int = 0, replacements: Int = 0) = ThemeSpec(
        id = id,
        name = id,
        description = "",
        isBonus = bonus,
        requiredChars = chars,
        requiredReplacements = replacements,
        isDark = true,
    )

    private val free = theme("free", bonus = false)
    private val neon = theme("neon", bonus = true, chars = 150, replacements = 3)
    private val galaxy = theme("galaxy", bonus = true, chars = 1000, replacements = 20)
    private val themes = listOf(free, neon, galaxy)

    @Test
    fun freeThemeIsAlwaysUnlocked() {
        assertTrue(Rewards.isUnlocked(free, Stats()))
    }

    @Test
    fun bonusThemeNeedsBothCounters() {
        assertFalse(Rewards.isUnlocked(neon, Stats(charsTyped = 149, wordsReplaced = 3)))
        assertFalse(Rewards.isUnlocked(neon, Stats(charsTyped = 150, wordsReplaced = 2)))
        assertTrue(Rewards.isUnlocked(neon, Stats(charsTyped = 150, wordsReplaced = 3)))
    }

    @Test
    fun countsUnlockedThemes() {
        assertEquals(1, Rewards.unlockedCount(themes, Stats()))
        assertEquals(2, Rewards.unlockedCount(themes, Stats(charsTyped = 150, wordsReplaced = 3)))
        assertEquals(3, Rewards.unlockedCount(themes, Stats(charsTyped = 5000, wordsReplaced = 500)))
    }

    @Test
    fun progressIsClamped() {
        val stats = Stats(charsTyped = 75, wordsReplaced = 1)
        assertEquals(0.5f, Rewards.charsProgress(neon, stats), 0.0001f)
        assertEquals(1f / 3f, Rewards.replacementsProgress(neon, stats), 0.0001f)
        assertEquals(1f, Rewards.charsProgress(neon, Stats(charsTyped = 9999, wordsReplaced = 99)), 0.0001f)
        assertEquals(1f, Rewards.charsProgress(free, Stats()), 0.0001f)
    }

    @Test
    fun findsNextLockedBonus() {
        assertEquals("neon", Rewards.nextLockedBonus(themes, Stats())?.id)
        assertEquals("galaxy", Rewards.nextLockedBonus(themes, Stats(charsTyped = 150, wordsReplaced = 3))?.id)
        assertNull(Rewards.nextLockedBonus(themes, Stats(charsTyped = 1000, wordsReplaced = 20)))
    }
}
