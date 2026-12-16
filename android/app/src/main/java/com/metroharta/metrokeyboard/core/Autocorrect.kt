package com.metroharta.metrokeyboard.core

import com.metroharta.metrokeyboard.data.DictionaryData
import kotlin.math.abs

/**
 * Lightweight offline autocorrect / word prediction engine.
 * Pure Kotlin, so it is covered by local JVM tests.
 */
class AutocorrectEngine(private val dictionaries: Map<String, DictionaryData>) {

    private fun dictionary(locale: String): DictionaryData? =
        dictionaries[locale.take(2).lowercase()] ?: dictionaries["en"]

    /** Best correction used when the user presses space or punctuation. Null means "leave as typed". */
    fun bestCorrection(input: String, locale: String): String? {
        if (input.isEmpty()) return null
        val dict = dictionary(locale) ?: return null
        val lower = input.lowercase()

        dict.corrections[lower]?.let { return matchCase(input, it) }
        if (lower in dict.wordSet) return null
        // Do not touch short fragments or mixed tokens (URLs, e-mails, numbers).
        if (lower.length < 3 || !lower.all { it.isLetter() }) return null

        var bestWord: String? = null
        for (word in dict.words) {
            if (abs(word.length - lower.length) > 1) continue
            if (distance(lower, word, 1) <= 1) {
                bestWord = word
                break // dictionary is frequency-ordered, first hit is the most likely word
            }
        }
        return bestWord?.let { matchCase(input, it) }
    }

    /** Up to [limit] suggestions for the strip: fixes for typos or completions for valid prefixes. */
    fun suggestions(input: String, locale: String, limit: Int = 3): List<String> {
        if (input.isEmpty()) return emptyList()
        val dict = dictionary(locale) ?: return emptyList()
        val lower = input.lowercase()
        val out = LinkedHashSet<String>()

        dict.corrections[lower]?.let { out.add(matchCase(input, it)) }

        if (lower in dict.wordSet) {
            for (word in dict.words) {
                if (word != lower && word.startsWith(lower)) {
                    out.add(matchCase(input, word))
                    if (out.size >= limit) break
                }
            }
            return out.take(limit)
        }

        val candidates = ArrayList<Pair<Int, Int>>()
        for ((index, word) in dict.words.withIndex()) {
            if (abs(word.length - lower.length) > 2) continue
            val d = distance(lower, word, 2)
            // Distance-2 suggestions are useful only when the first letter is already right.
            if (d <= 1 || (d == 2 && word.firstOrNull() == lower.firstOrNull())) candidates.add(d to index)
        }
        candidates.sortWith(compareBy<Pair<Int, Int>> { it.first }.thenBy { it.second })
        for ((_, index) in candidates) {
            out.add(matchCase(input, dict.words[index]))
            if (out.size >= limit) break
        }
        return out.take(limit)
    }

    private fun matchCase(original: String, replacement: String): String {
        if (original.length > 1 && original.all { it.isUpperCase() }) return replacement.uppercase()
        if (original.firstOrNull()?.isUpperCase() == true) {
            return replacement.replaceFirstChar { if (it.isLowerCase()) it.uppercaseChar() else it }
        }
        return replacement
    }

    /** Optimal string alignment distance, capped at [max]. */
    private fun distance(a: String, b: String, max: Int): Int {
        val m = a.length
        val n = b.length
        if (abs(m - n) > max) return max + 1
        val d = Array(m + 1) { IntArray(n + 1) }
        for (i in 0..m) d[i][0] = i
        for (j in 0..n) d[0][j] = j
        for (i in 1..m) {
            for (j in 1..n) {
                val cost = if (a[i - 1] == b[j - 1]) 0 else 1
                var value = minOf(d[i - 1][j] + 1, d[i][j - 1] + 1, d[i - 1][j - 1] + cost)
                if (i > 1 && j > 1 && a[i - 1] == b[j - 2] && a[i - 2] == b[j - 1]) {
                    value = minOf(value, d[i - 2][j - 2] + 1)
                }
                d[i][j] = value
            }
        }
        return d[m][n]
    }
}
