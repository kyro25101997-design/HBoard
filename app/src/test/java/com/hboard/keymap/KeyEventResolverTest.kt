package com.hboard.keymap

import android.view.inputmethod.EditorInfo
import org.junit.Assert.*
import org.junit.Test

class KeyEventResolverTest {
    private val resolver = KeyEventResolver()
    private val shift = KeySpec("shift", "Shift", type = KeyType.SHIFT)
    @Test fun shiftDoubleTapEnablesCapsLock() {
        resolver.tap(shift, 1000)
        assertEquals(KeyLayer.SHIFT, resolver.layer)
        resolver.tap(shift, 1200)
        assertEquals(KeyLayer.CAPS_LOCK, resolver.layer)
        resolver.tap(shift, 1400)
        assertEquals(KeyLayer.NORMAL, resolver.layer)
    }
    @Test fun popupSelectionReturnsExactCommitText() {
        val popup = PopupOption("ြ", "ြ")
        val key = KeySpec("ya", "ျ", longPressPopup = listOf(popup))
        assertEquals(KeyResolution.Popup(listOf(popup)), resolver.longPress(key))
        assertEquals(KeyResolution.Commit("ြ"), resolver.selectPopup(popup))
    }
    @Test fun enterUsesEditorActionOverride() {
        val info = EditorInfo().apply { imeOptions = EditorInfo.IME_ACTION_SEARCH }
        assertEquals(KeyResolution.EditorAction(EditorInfo.IME_ACTION_SEARCH), resolver.tap(KeySpec("enter","Enter",type=KeyType.ENTER), 0, info))
    }
    @Test fun backspaceLongPressRepeats() {
        val key = KeySpec("backspace","⌫",type=KeyType.BACKSPACE,isRepeatable=true)
        assertEquals(KeyResolution.Repeat(KeyType.BACKSPACE), resolver.longPress(key))
    }
}
