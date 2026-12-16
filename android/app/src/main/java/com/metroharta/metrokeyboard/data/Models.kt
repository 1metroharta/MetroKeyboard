package com.metroharta.metrokeyboard.data

data class Stats(
    val charsTyped: Long = 0L,
    val wordsReplaced: Long = 0L,
    val autocorrectAccepted: Long = 0L,
)

data class KeyboardLayout(
    val id: String,
    val name: String,
    val native: String,
    val language: String,
    val group: String,
    val locale: String,
    val autocorrect: Boolean,
    val rows: List<String>,
) {
    val hasCase: Boolean by lazy {
        rows.any { row -> row.any { ch -> ch.isLetter() && ch.uppercaseChar() != ch } }
    }

    val sample: String get() = rows.getOrElse(1) { rows.first() }

    fun displayRows(uppercase: Boolean): List<String> {
        if (!uppercase) return rows
        return rows.map { row ->
            buildString {
                row.forEach { ch ->
                    append(if (ch.isLetter()) ch.uppercaseChar() else ch)
                }
            }
        }
    }
}

data class ThemeSpec(
    val id: String,
    val name: String,
    val description: String,
    val isBonus: Boolean,
    val requiredChars: Int,
    val requiredReplacements: Int,
    val isDark: Boolean,
    val ornament: String = "none",
    val backgroundStart: String = "#0B1026",
    val backgroundEnd: String = "#12304A",
    val backgroundAccent: String = "#5BE7E0",
    val keyboardBackground: String = "#0E1730",
    val keyBackground: String = "#1E2B4D",
    val keyPressed: String = "#5BE7E0",
    val keyText: String = "#F4F7FF",
    val accent: String = "#5BE7E0",
    val accentText: String = "#04222A",
    val specialKey: String = "#16213D",
    val specialKeyText: String = "#A9BCEB",
    val suggestionBackground: String = "#152342",
    val suggestionText: String = "#D7E4FF",
)

data class DictionaryData(
    val words: List<String>,
    val corrections: Map<String, String>,
) {
    val wordSet: Set<String> by lazy { words.toHashSet() }
}
