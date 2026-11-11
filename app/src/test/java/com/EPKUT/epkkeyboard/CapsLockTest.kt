package com.EPKUT.epkkeyboard

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class CapsLockTest {

    private class CapsLockState {
        var isShifted = false
        var isCapsLock = false
        var shiftTapCount = 0
        var lastShiftTapTime = 0L

        fun onShiftClick(now: Long) {
            if (isCapsLock) {
                isCapsLock = false
                isShifted = false
                shiftTapCount = 0
            } else {
                if (now - lastShiftTapTime < 500L) {
                    shiftTapCount += 1
                } else {
                    shiftTapCount = 1
                }
                lastShiftTapTime = now

                if (shiftTapCount >= 3) {
                    isCapsLock = true
                    isShifted = true
                    shiftTapCount = 0
                } else {
                    isShifted = !isShifted
                }
            }
        }

        fun onKeyTyped() {
            if (isShifted && !isCapsLock) {
                isShifted = false
                shiftTapCount = 0
            }
        }
    }

    @Test
    fun testTripleTapShift_activatesCapsLock() {
        val state = CapsLockState()
        var time = 1000L

        // Tap 1
        state.onShiftClick(time)
        assertTrue(state.isShifted)
        assertFalse(state.isCapsLock)

        // Tap 2
        time += 100L
        state.onShiftClick(time)
        assertFalse(state.isShifted)
        assertFalse(state.isCapsLock)

        // Tap 3
        time += 100L
        state.onShiftClick(time)
        assertTrue(state.isShifted)
        assertTrue(state.isCapsLock)
    }

    @Test
    fun testCapsLock_remainsActiveAfterTyping() {
        val state = CapsLockState()
        var time = 1000L

        // Triple tap shift
        state.onShiftClick(time)
        state.onShiftClick(time + 100L)
        state.onShiftClick(time + 200L)
        assertTrue(state.isCapsLock)
        assertTrue(state.isShifted)

        // Type characters
        state.onKeyTyped()
        assertTrue("Shift should remain active while Caps Lock is ON", state.isShifted)
        assertTrue("Caps Lock should remain active after typing key", state.isCapsLock)

        state.onKeyTyped()
        assertTrue("Shift should still remain active after multiple keys", state.isShifted)
    }

    @Test
    fun testSingleShiftTap_turnsOffCapsLock() {
        val state = CapsLockState()
        val time = 1000L

        // Triple tap shift to enable caps lock
        state.onShiftClick(time)
        state.onShiftClick(time + 100L)
        state.onShiftClick(time + 200L)
        assertTrue(state.isCapsLock)

        // Single tap shift to disable caps lock
        state.onShiftClick(time + 1000L)
        assertFalse("Caps Lock should turn off", state.isCapsLock)
        assertFalse("Shift should turn off", state.isShifted)
    }
}
