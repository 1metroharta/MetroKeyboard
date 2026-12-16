package com.metroharta.metrokeyboard.core

import com.metroharta.metrokeyboard.data.DictionaryData
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class AutocorrectTest {

    private val engine = AutocorrectEngine(
        mapOf(
            "en" to DictionaryData(
                words = listOf("the", "and", "he", "hello", "help", "here", "world", "friend", "because", "don't"),
                corrections = mapOf("teh" to "the", "im" to "I'm", "dont" to "don't"),
            ),
            "ru" to DictionaryData(
                words = listOf("привет", "пока", "спасибо", "сегодня"),
                corrections = mapOf("првиет" to "привет", "превет" to "привет"),
            ),
        )
    )

    @Test
    fun fixesDirectTyposAndKeepsCase() {
        assertEquals("the", engine.bestCorrection("teh", "en"))
        assertEquals("The", engine.bestCorrection("Teh", "en"))
        assertEquals("THE", engine.bestCorrection("TEH", "en"))
        assertEquals("I'm", engine.bestCorrection("im", "en"))
        assertEquals("Don't", engine.bestCorrection("Dont", "en"))
    }

    @Test
    fun fixesAdjacentTransposition() {
        assertEquals("friend", engine.bestCorrection("freind", "en"))
    }

    @Test
    fun fixesRussianTypos() {
        assertEquals("привет", engine.bestCorrection("првиет", "ru"))
        assertEquals("Привет", engine.bestCorrection("Превет", "ru"))
        assertEquals("ПРИВЕТ", engine.bestCorrection("ПРВИЕТ", "ru"))
    }

    @Test
    fun keepsCorrectAndUnknownWords() {
        assertNull(engine.bestCorrection("hello", "en"))
        assertNull(engine.bestCorrection("xyzq", "en"))
        assertNull(engine.bestCorrection("ab", "en"))
        assertNull(engine.bestCorrection("", "en"))
    }

    @Test
    fun suggestsTyposAndCompletions() {
        val partial = engine.suggestions("hel", "en", 3)
        assertEquals(3, partial.size)
        assertTrue(partial.containsAll(listOf("he", "help", "hello")))
        assertEquals(listOf("hello", "help", "here"), engine.suggestions("he", "en", 3))
        val typoSuggestions = engine.suggestions("teh", "en", 3)
        assertEquals("the", typoSuggestions.first())
        assertTrue(typoSuggestions.size <= 3)
    }

    @Test
    fun limitsSuggestions() {
        val suggestions = engine.suggestions("he", "en", 2)
        assertEquals(2, suggestions.size)
    }
}
