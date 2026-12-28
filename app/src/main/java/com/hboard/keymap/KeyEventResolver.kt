package com.hboard.keymap

import android.view.inputmethod.EditorInfo

sealed class KeyResolution {
    data class Commit(val text: String) : KeyResolution()
    data class Popup(val options: List<PopupOption>) : KeyResolution()
    data class Action(val type: KeyType) : KeyResolution()
    data class Repeat(val type: KeyType) : KeyResolution()
    data class EditorAction(val actionId: Int) : KeyResolution()
    object NoOp : KeyResolution()
}

class KeyEventResolver(private val doubleTapWindowMs: Long = 300L) {
    var layer: KeyLayer = KeyLayer.NORMAL
        private set
    private var lastShiftTap = Long.MIN_VALUE

    fun tap(key: KeySpec, eventTimeMs: Long = System.currentTimeMillis(), editorInfo: EditorInfo? = null): KeyResolution {
        return when (key.type) {
            KeyType.SHIFT -> {
                layer = if (layer == KeyLayer.SHIFT && eventTimeMs - lastShiftTap <= doubleTapWindowMs) {
                    KeyLayer.CAPS_LOCK
                } else if (layer == KeyLayer.CAPS_LOCK) KeyLayer.NORMAL else KeyLayer.SHIFT
                lastShiftTap = eventTimeMs
                KeyResolution.NoOp
            }
            KeyType.ENTER -> resolveEnter(editorInfo)
            KeyType.BACKSPACE, KeyType.SPACE, KeyType.MODE_SWITCH, KeyType.LANG_SWITCH, KeyType.PANEL_TOGGLE ->
                KeyResolution.Action(key.type)
            KeyType.CHARACTER, KeyType.COMBINING_MARK -> {
                val output = key.outputText
                if (layer == KeyLayer.SHIFT && key.type == KeyType.CHARACTER) layer = KeyLayer.NORMAL
                lastShiftTap = Long.MIN_VALUE
                KeyResolution.Commit(output)
            }
        }
    }

    fun longPress(key: KeySpec): KeyResolution = when {
        key.longPressPopup.isNotEmpty() -> KeyResolution.Popup(key.longPressPopup)
        key.type == KeyType.BACKSPACE && key.isRepeatable -> KeyResolution.Repeat(KeyType.BACKSPACE)
        else -> KeyResolution.NoOp
    }

    fun selectPopup(option: PopupOption): KeyResolution = KeyResolution.Commit(option.commitText)

    fun repeat(key: KeySpec): KeyResolution =
        if (key.type == KeyType.BACKSPACE && key.isRepeatable) KeyResolution.Repeat(KeyType.BACKSPACE)
        else KeyResolution.NoOp

    fun currentLayerRows(layout: LayoutDefinition) = layout.rowsFor(layer)

    fun resetShift() {
        layer = KeyLayer.NORMAL
        lastShiftTap = Long.MIN_VALUE
    }

    private fun resolveEnter(info: EditorInfo?): KeyResolution {
        val action = info?.imeOptions?.and(EditorInfo.IME_MASK_ACTION) ?: EditorInfo.IME_ACTION_NONE
        val supported = setOf(
            EditorInfo.IME_ACTION_SEND, EditorInfo.IME_ACTION_SEARCH, EditorInfo.IME_ACTION_NEXT,
            EditorInfo.IME_ACTION_DONE, EditorInfo.IME_ACTION_GO
        )
        return if (action in supported) KeyResolution.EditorAction(action)
        else KeyResolution.Commit("\n")
    }
}
