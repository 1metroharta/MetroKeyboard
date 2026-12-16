package com.metroharta.metrokeyboard.data

/** Reward rules: bonus themes unlock automatically when both counters reach their limits. */
object Rewards {
    fun isUnlocked(theme: ThemeSpec, stats: Stats): Boolean {
        if (!theme.isBonus) return true
        return stats.charsTyped >= theme.requiredChars.toLong() &&
            stats.wordsReplaced >= theme.requiredReplacements.toLong()
    }

    fun unlockedCount(themes: List<ThemeSpec>, stats: Stats): Int =
        themes.count { isUnlocked(it, stats) }

    fun bonusThemes(themes: List<ThemeSpec>): List<ThemeSpec> = themes.filter { it.isBonus }

    fun charsProgress(theme: ThemeSpec, stats: Stats): Float {
        if (!theme.isBonus || theme.requiredChars <= 0) return 1f
        return (stats.charsTyped.toFloat() / theme.requiredChars.toFloat()).coerceIn(0f, 1f)
    }

    fun replacementsProgress(theme: ThemeSpec, stats: Stats): Float {
        if (!theme.isBonus || theme.requiredReplacements <= 0) return 1f
        return (stats.wordsReplaced.toFloat() / theme.requiredReplacements.toFloat()).coerceIn(0f, 1f)
    }

    /** Next bonus theme that is still locked, in JSON order (easiest first). */
    fun nextLockedBonus(themes: List<ThemeSpec>, stats: Stats): ThemeSpec? =
        themes.firstOrNull { it.isBonus && !isUnlocked(it, stats) }
}
