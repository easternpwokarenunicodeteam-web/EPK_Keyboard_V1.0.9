package com.EPKUT.epkkeyboard

import com.EPKUT.epkkeyboard.suggestions.EasternPwoKarenSuggestions
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

class EasternPwoKarenSuggestionsTest {

    @Before
    fun setUp() {
        EasternPwoKarenSuggestions.clearCustomSuggestions()
    }

    @Test
    fun testDefaultSuggestions_whenInputIsEmpty() {
        val suggestions = EasternPwoKarenSuggestions.getSuggestionsForInput("")
        assertTrue("Suggestions should not be empty for empty input", suggestions.isNotEmpty())
    }

    @Test
    fun testPrefixMatching_whenInputIsTyped() {
        val normPrefix = EasternPwoKarenSuggestions.normalizeMyanmarUnicode("ဆ်ု")
        val suggestions = EasternPwoKarenSuggestions.getSuggestionsForInput("ဆ်ု")
        assertTrue("Suggestions should contain words starting with ဆ်ု", suggestions.isNotEmpty())
        for (item in suggestions) {
            val normItem = EasternPwoKarenSuggestions.normalizeMyanmarUnicode(item)
            assertTrue("Item $item should start with or contain $normPrefix", normItem.contains(normPrefix))
        }
    }

    @Test
    fun testMatching_whenInputIsTyped() {
        val suggestions = EasternPwoKarenSuggestions.getSuggestionsForInput("က်ု")
        assertTrue("Suggestions should not be empty for က်ု", suggestions.isNotEmpty())
        for (item in suggestions) {
            assertTrue("Item $item should contain က်ု", item.contains("က်ု"))
        }
    }

    @Test
    fun testCustomSuggestionAddition() {
        val customWord = "ဆ်ုဆာ်မုဲး"
        EasternPwoKarenSuggestions.addCustomSuggestion(customWord)
        
        val suggestions = EasternPwoKarenSuggestions.getSuggestionsForInput("ဆ်ုဆာ်")
        assertTrue("Suggestions should contain newly added custom word", suggestions.contains(customWord))
    }

    @Test
    fun testNormalizedSpellingMatching() {
        val suggestions = EasternPwoKarenSuggestions.getSuggestionsForInput("က်ုကျး")
        assertTrue("Suggestions should match က်ုကျး", suggestions.contains("က်ုကျး"))
    }
}
