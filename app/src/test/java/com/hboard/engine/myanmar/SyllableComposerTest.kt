package com.hboard.engine.myanmar

import org.junit.Assert.*
import org.junit.Test

class SyllableComposerTest {
    @Test fun doesNotNormalizeDuringComposition() {
        val c = SyllableComposer()
        assertEquals("ကေျ", c.append("ကေျ"))
        assertEquals("ကျေ", c.flush())
    }
    @Test fun backspaceDeletesMyanmarCluster() {
        val c = SyllableComposer(); c.append("ကိ")
        assertEquals("", c.deleteClusterOrChar())
    }
    @Test fun backspaceDeletesStackedSyllable() {
        val c = SyllableComposer(); c.append("က္က")
        assertEquals("", c.deleteClusterOrChar())
    }
    @Test fun backspaceDeletesKinziCluster() {
        val c = SyllableComposer(); c.append("င်္က")
        assertEquals("", c.deleteClusterOrChar())
    }
    @Test fun emptyBackspaceIsSafe() { assertEquals("", SyllableComposer().deleteClusterOrChar()) }
    @Test fun preservesEnglishAndSpaces() {
        val c = SyllableComposer(); c.append("hello က")
        assertEquals("hello က", c.flush())
    }
}
