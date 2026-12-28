package com.hboard.ime

import android.inputmethodservice.InputMethodService
import android.view.View
import android.view.inputmethod.EditorInfo
import android.view.inputmethod.InputConnection
import com.hboard.core.*
import com.hboard.engine.myanmar.*
import com.hboard.ui.KeyboardView

class HBoardService : InputMethodService() {
    private val state = InputStateController()
    private val composer = SyllableComposer()

    override fun onCreateInputView(): View = KeyboardView(this) { handleKey(it) }
    override fun onStartInput(attribute: EditorInfo?, restarting: Boolean) {
        super.onStartInput(attribute, restarting)
        state.updateEditor(attribute)
        composer.clear()
    }

    override fun onUpdateSelection(os: Int, oe: Int, ns: Int, ne: Int, cs: Int, ce: Int) {
        super.onUpdateSelection(os, oe, ns, ne, cs, ce)
        // Keep our buffer while the editor reports an active composing span.
        if (composer.composing.isNotEmpty() &&
            (cs < 0 || ce < 0 || ns < cs || ne > ce)) {
            composer.clear()
            state.clearComposing()
        }
    }

    private fun handleKey(key: String) {
        val ic = currentInputConnection ?: return
        when (key) {
            "Space" -> { flush(ic); ic.commitText(" ", 1) }
            "Backspace" -> {
                if (composer.composing.isNotEmpty()) {
                    val remaining = composer.deleteClusterOrChar()
                    if (remaining.isEmpty()) {
                        ic.setComposingText("", 1)
                        ic.finishComposingText()
                        state.clearComposing()
                    } else {
                        state.setComposing(remaining)
                        ic.setComposingText(remaining, 1)
                    }
                } else deletePreviousCluster(ic)
            }
            "Enter" -> {
                flush(ic)
                val action = currentInputEditorInfo?.imeOptions?.and(EditorInfo.IME_MASK_ACTION) ?: 0
                if (action != 0) ic.performEditorAction(action) else ic.commitText("\n", 1)
            }
            "မြန်မာ" -> state.setMode(InputMode.MYANMAR_UNICODE)
            "EN" -> state.setMode(InputMode.ENGLISH)
            "?123" -> state.setMode(InputMode.SYMBOLS)
            else -> {
                if (state.sensitiveField) ic.commitText(key, 1)
                else {
                    val text = composer.append(key)
                    state.setComposing(text)
                    ic.setComposingText(text, 1)
                }
            }
        }
    }

    private fun deletePreviousCluster(ic: InputConnection) {
        val before = ic.getTextBeforeCursor(32, 0)?.toString().orEmpty()
        if (before.isEmpty()) return
        var index = before.length
        var cp = before.codePointBefore(index)
        if (!isMyanmarBase(cp) && !isMyanmarMark(cp) && cp != 0x1039 && cp != 0x103A) {
            ic.deleteSurroundingText(Character.charCount(cp), 0)
            return
        }
        while (index > 0) {
            cp = before.codePointBefore(index)
            if (!isMyanmarMark(cp) && cp != 0x1039 && cp != 0x103A) break
            index -= Character.charCount(cp)
        }
        if (index > 0) {
            cp = before.codePointBefore(index)
            if (isMyanmarBase(cp)) index -= Character.charCount(cp)
            while (index > 0 && before.codePointBefore(index) == 0x1039) {
                index--
                if (index > 0) {
                    val stacked = before.codePointBefore(index)
                    if (stacked in 0x1000..0x1021) index -= Character.charCount(stacked)
                }
            }
        }
        ic.deleteSurroundingText(before.length - index, 0)
    }

    private fun isMyanmarBase(cp: Int) = cp in 0x1000..0x1021 || cp in 0x1023..0x102A
    private fun isMyanmarMark(cp: Int) = cp in 0x102B..0x103E || cp in 0x1056..0x1059

    private fun flush(ic: InputConnection) {
        val text = composer.flush()
        state.clearComposing()
        // commitText replaces the current composing span; finishComposingText first
        // would commit the raw span and then append a second normalized copy.
        if (text.isNotEmpty()) ic.commitText(text, 1)
    }

    override fun onFinishInput() {
        composer.clear()
        state.clearComposing()
        super.onFinishInput()
    }
}
