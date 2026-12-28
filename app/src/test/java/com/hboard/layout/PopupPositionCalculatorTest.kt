package com.hboard.layout

import org.junit.Assert.assertEquals
import org.junit.Test

class PopupPositionCalculatorTest {
    private val frame = PopupRect(0, 24, 1080, 2200)

    @Test fun centersPopupOverKey() {
        val point = PopupPositionCalculator.calculate(
            keyX = 400, keyY = 900, keyWidth = 100, keyHeight = 90,
            popupWidth = 220, popupHeight = 48, visibleFrame = frame, margin = 8
        )
        assertEquals(340, point.x)
        assertEquals(844, point.y)
    }

    @Test fun clampsPopupToLeftAndRightEdges() {
        val left = PopupPositionCalculator.calculate(
            keyX = 0, keyY = 900, keyWidth = 80, keyHeight = 80,
            popupWidth = 300, popupHeight = 50, visibleFrame = frame, margin = 8
        )
        val right = PopupPositionCalculator.calculate(
            keyX = 1040, keyY = 900, keyWidth = 80, keyHeight = 80,
            popupWidth = 300, popupHeight = 50, visibleFrame = frame, margin = 8
        )
        assertEquals(0, left.x)
        assertEquals(780, right.x)
    }

    @Test fun movesBelowWhenThereIsNoRoomAbove() {
        val point = PopupPositionCalculator.calculate(
            keyX = 400, keyY = 30, keyWidth = 100, keyHeight = 40,
            popupWidth = 200, popupHeight = 50, visibleFrame = frame, margin = 8
        )
        assertEquals(78, point.y)
    }

    @Test fun clampsWhenNeitherPreferredPlacementFits() {
        val point = PopupPositionCalculator.calculate(
            keyX = 400, keyY = 2210, keyWidth = 100, keyHeight = 60,
            popupWidth = 200, popupHeight = 50, visibleFrame = frame, margin = 8
        )
        assertEquals(2150, point.y)
    }
}
