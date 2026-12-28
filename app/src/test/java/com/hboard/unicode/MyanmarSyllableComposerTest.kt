package com.hboard.unicode

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class MyanmarSyllableComposerTest {
    @Test fun doesNotNormalizeDuringCompositionAndNormalizesOnFinish() {
        val composer = MyanmarSyllableComposer()
        val events = composer.type("ကှွျေ")
        assertEquals("ကှွျေ", composer.composingText())
        assertTrue(events.last() is MyanmarSyllableComposer.Event.SetComposing)
        val committed = composer.finish().single() as MyanmarSyllableComposer.Event.Commit
        assertEquals("ကျွှေ", committed.text)
        assertEquals("", composer.composingText())
    }

    @Test fun boundaryCommitsSyllableBeforeSpace() {
        val composer = MyanmarSyllableComposer()
        val events = composer.type("ကေ ")
        assertEquals(
            listOf(
                MyanmarSyllableComposer.Event.SetComposing("က"),
                MyanmarSyllableComposer.Event.SetComposing("ကေ"),
                MyanmarSyllableComposer.Event.Commit("ကေ"),
                MyanmarSyllableComposer.Event.Commit(" ")
            ), events
        )
        assertEquals("", composer.composingText())
    }

    @Test fun backspaceRemovesOneCodePointFromComposition() {
        val composer = MyanmarSyllableComposer()
        composer.type("က😀")
        assertEquals("က", composer.backspace())
        assertEquals("", composer.backspace())
        assertNull(composer.backspace())
    }

    @Test fun finishOnEmptyBufferDoesNothing() {
        assertTrue(MyanmarSyllableComposer().finish().isEmpty())
    }

    @Test fun resetDiscardsOnlyActiveComposition() {
        val composer = MyanmarSyllableComposer()
        composer.type("မြန်")
        composer.reset()
        assertEquals("", composer.composingText())
    }
}
