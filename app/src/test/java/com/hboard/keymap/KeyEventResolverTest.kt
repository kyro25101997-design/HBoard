package com.hboard.keymap

import android.view.inputmethod.EditorInfo
import org.junit.Assert.*
import org.junit.Test

class KeyEventResolverTest {
    @Test fun shiftDoubleTapEnablesCapsLockAndThirdTapResets() {
        val resolver = KeyEventResolver()
        val shift = KeySpec("shift", "Shift", type = KeyType.SHIFT)
        resolver.tap(shift, 1000)
        assertEquals(KeyLayer.SHIFT, resolver.layer)
        resolver.tap(shift, 1200)
        assertEquals(KeyLayer.CAPS_LOCK, resolver.layer)
        resolver.tap(shift, 1400)
        assertEquals(KeyLayer.NORMAL, resolver.layer)
    }

    @Test fun popupSelectionPreservesCombiningMarkText() {
        val resolver = KeyEventResolver()
        val popup = PopupOption("ြ", "ြ")
        val key = KeySpec("medial_ya", "ျ", type = KeyType.COMBINING_MARK, longPressPopup = listOf(popup))
        assertEquals(KeyResolution.Popup(listOf(popup)), resolver.longPress(key))
        assertEquals(KeyResolution.Commit("ြ"), resolver.selectPopup(popup))
    }

    @Test fun enterUsesSupportedEditorActionOverride() {
        val resolver = KeyEventResolver()
        val info = EditorInfo().apply { imeOptions = EditorInfo.IME_ACTION_SEARCH }
        assertEquals(KeyResolution.EditorAction(EditorInfo.IME_ACTION_SEARCH),
            resolver.tap(KeySpec("enter", "Enter", type = KeyType.ENTER), 0, info))
    }

    @Test fun backspaceLongPressRepeats() {
        val resolver = KeyEventResolver()
        val key = KeySpec("backspace", "⌫", type = KeyType.BACKSPACE, isRepeatable = true)
        assertEquals(KeyResolution.Repeat(KeyType.BACKSPACE), resolver.longPress(key))
    }
}
