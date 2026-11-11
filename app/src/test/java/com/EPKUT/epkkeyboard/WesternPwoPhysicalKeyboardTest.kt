package com.EPKUT.epkkeyboard

import com.EPKUT.epkkeyboard.ui.KeyboardLanguage
import org.junit.Assert.assertEquals
import org.junit.Test

class WesternPwoPhysicalKeyboardTest {

    @Test
    fun testWesternPwoPhysicalKeyboardMapping() {
        val service = EPKInputMethodService()

        // ~ should produce ွ့
        assertEquals("ွ့", service.mapPhysicalKeyToLanguage('~', null, KeyboardLanguage.WESTERN_PWO, isShiftPressed = true))

        // ` should produce ဖျိၩ
        assertEquals("ဖျိၩ", service.mapPhysicalKeyToLanguage('`', null, KeyboardLanguage.WESTERN_PWO, isShiftPressed = false))

        // _ should produce ဒ္ဓ
        assertEquals("ဒ္ဓ", service.mapPhysicalKeyToLanguage('_', null, KeyboardLanguage.WESTERN_PWO, isShiftPressed = true))
    }
}
