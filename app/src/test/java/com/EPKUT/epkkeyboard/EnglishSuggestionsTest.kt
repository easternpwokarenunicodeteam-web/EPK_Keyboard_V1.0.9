package com.EPKUT.epkkeyboard

import com.EPKUT.epkkeyboard.suggestions.EnglishSuggestions
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

class EnglishSuggestionsTest {

    @Before
    fun setUp() {
        EnglishSuggestions.clearCustomSuggestions()
    }

    @Test
    fun testDefaultSuggestions_whenInputIsEmpty() {
        val suggestions = EnglishSuggestions.getSuggestionsForInput("")
        assertTrue("Suggestions should not be empty for empty input", suggestions.isNotEmpty())
        assertEquals("I", suggestions.first())
    }

    @Test
    fun testPrefixMatching_lowercase() {
        val suggestions = EnglishSuggestions.getSuggestionsForInput("he")
        assertTrue("Suggestions should contain words starting with 'he'", suggestions.isNotEmpty())
        for (item in suggestions) {
            assertTrue("Item '$item' should start with or contain 'he'", item.lowercase().contains("he"))
        }
        assertTrue("Should contain 'hello'", suggestions.contains("hello"))
    }

    @Test
    fun testPrefixMatching_titlecase() {
        val suggestions = EnglishSuggestions.getSuggestionsForInput("He")
        assertTrue("Suggestions should match 'He'", suggestions.isNotEmpty())
        assertTrue("Should contain capitalized 'Hello'", suggestions.contains("Hello"))
    }

    @Test
    fun testPrefixMatching_uppercase() {
        val suggestions = EnglishSuggestions.getSuggestionsForInput("HE")
        assertTrue("Suggestions should match 'HE'", suggestions.isNotEmpty())
        assertTrue("Should contain uppercase 'HELLO'", suggestions.contains("HELLO"))
    }

    @Test
    fun testContractionsMatching() {
        val suggestions = EnglishSuggestions.getSuggestionsForInput("don")
        assertTrue("Suggestions should contain 'don't'", suggestions.contains("don't"))
    }

    @Test
    fun testCustomSuggestionAddition() {
        val customWord = "epkkeyboard"
        EnglishSuggestions.addCustomSuggestion(customWord)

        val suggestions = EnglishSuggestions.getSuggestionsForInput("epk")
        assertTrue("Suggestions should contain newly added custom word", suggestions.contains(customWord))
    }

    @Test
    fun testPeriodKeyAccents() {
        val accents = com.EPKUT.epkkeyboard.ui.Accents.getAccents(".")
        org.junit.Assert.assertNotNull("Accents for '.' should not be null", accents)
        assertTrue("Accents for '.' should contain ','", accents!!.contains(","))
        assertTrue("Accents for '.' should contain '\''", accents.contains("'"))
    }
}
