import Foundation

/// Bonus themes unlock automatically when both counters reach their limits.
enum Rewards {
    static func isUnlocked(_ theme: MetroTheme, stats: Stats) -> Bool {
        if !theme.isBonus { return true }
        return stats.charsTyped >= theme.requiredChars && stats.wordsReplaced >= theme.requiredReplacements
    }

    static func unlockedCount(_ themes: [MetroTheme], stats: Stats) -> Int {
        themes.filter { isUnlocked($0, stats: stats) }.count
    }

    static func charsProgress(_ theme: MetroTheme, stats: Stats) -> Double {
        guard theme.isBonus, theme.requiredChars > 0 else { return 1 }
        return min(1, max(0, Double(stats.charsTyped) / Double(theme.requiredChars)))
    }

    static func replacementsProgress(_ theme: MetroTheme, stats: Stats) -> Double {
        guard theme.isBonus, theme.requiredReplacements > 0 else { return 1 }
        return min(1, max(0, Double(stats.wordsReplaced) / Double(theme.requiredReplacements)))
    }

    /// Next locked bonus theme in JSON order (easiest first).
    static func nextLockedBonus(_ themes: [MetroTheme], stats: Stats) -> MetroTheme? {
        themes.first { $0.isBonus && !isUnlocked($0, stats: stats) }
    }
}
