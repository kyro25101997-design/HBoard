package com.hboard.ime

import org.junit.Assert.assertEquals
import org.junit.Test

class PopupSelectionCalculatorTest {
    @Test fun mapsFingerToItemUsingScreenPosition() {
        assertEquals(0, PopupSelectionCalculator.indexAt(120f, 100, 0, 44, 5))
        assertEquals(2, PopupSelectionCalculator.indexAt(221f, 100, 0, 44, 5))
    }

    @Test fun accountsForHorizontalScrollOffset() {
        assertEquals(3, PopupSelectionCalculator.indexAt(145f, 100, 88, 44, 6))
    }

    @Test fun rejectsTouchesOutsideItemsAndInvalidDimensions() {
        assertEquals(-1, PopupSelectionCalculator.indexAt(99f, 100, 0, 44, 3))
        assertEquals(-1, PopupSelectionCalculator.indexAt(232f, 100, 0, 44, 3))
        assertEquals(-1, PopupSelectionCalculator.indexAt(120f, 100, 0, 0, 3))
        assertEquals(-1, PopupSelectionCalculator.indexAt(120f, 100, 0, 44, 0))
    }
}
