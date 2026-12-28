package com.hboard.engine.myanmar

import org.junit.Assert.assertEquals
import org.junit.Test

class CursorPositionMapperTest {
    @Test fun keepsCursorAtEndAfterReordering() {
        val before = "ကေျ"
        val mapped = CursorPositionMapper.map(before, before.length, before.length)
        assertEquals(3, mapped.start)
        assertEquals(3, mapped.end)
    }

    @Test fun preservesCursorBeforeUnchangedSuffix() {
        val before = "ကေျ hello"
        val mapped = CursorPositionMapper.map(before, 3, 3)
        assertEquals(3, mapped.start)
        assertEquals(3, mapped.end)
    }

    @Test fun mapsSelectionEndpointsIndependentlyWhenDuplicateMarkIsRemoved() {
        val before = "ကိိ test"
        val mapped = CursorPositionMapper.map(before, 2, 4)
        assertEquals(1, mapped.start)
        assertEquals(3, mapped.end)
    }
}
