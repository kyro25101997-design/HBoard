package com.hboard.ime

import android.inputmethodservice.InputMethodService
import android.view.View
import android.view.inputmethod.EditorInfo
import android.view.inputmethod.InputConnection
import android.inputmethodservice.InputMethodService.Insets
import com.hboard.core.*
import com.hboard.engine.myanmar.SyllableComposer
import com.hboard.engine.myanmar.UnicodeNormalizer
import com.hboard.keymap.*
import com.hboard.ui.KeyboardView

class HBoardService : InputMethodService() {
    private val state = InputStateController()
    private val composer = SyllableComposer()
    private val resolver = KeyEventResolver()
    private lateinit var layouts: KeyboardLayoutProvider
    private lateinit var activeLayout: LayoutDefinition
    private var lastTextLayout: LayoutDefinition? = null
    private var keyboard: KeyboardView? = null

    override fun onCreateInputView(): View {
        layouts = KeyboardLayoutProvider(this)
        activeLayout = layouts.loadDefault()
        lastTextLayout = activeLayout
        return KeyboardView(this, activeLayout) { handleKey(it) }.also { keyboard = it }
    }

    override fun onComputeInsets(outInsets: Insets) {
        super.onComputeInsets(outInsets)
        val view = keyboard ?: return
        val location = IntArray(2)
        view.getLocationInWindow(location)
        val top = location[1].coerceAtLeast(0)
        outInsets.contentTopInsets = top
        outInsets.visibleTopInsets = top
    }

    override fun onStartInput(attribute: EditorInfo?, restarting: Boolean) {
        super.onStartInput(attribute, restarting)
        state.updateEditor(attribute)
        composer.clear()
        resolver.resetShift()
        keyboard?.showLayer(KeyLayer.NORMAL)
    }

    override fun onUpdateSelection(os: Int, oe: Int, ns: Int, ne: Int, cs: Int, ce: Int) {
        super.onUpdateSelection(os, oe, ns, ne, cs, ce)
        if (composer.composing.isNotEmpty() && (cs < 0 || ce < 0 || ns < cs || ne > ce)) {
            composer.clear()
            state.clearComposing()
        }
    }

    private fun handleKey(key: KeySpec) {
        val ic = currentInputConnection ?: return
        when (val result = resolver.tap(key, editorInfo = currentInputEditorInfo)) {
            is KeyResolution.Commit -> commitKeyText(result.text, ic)
            is KeyResolution.EditorAction -> { flush(ic); ic.performEditorAction(result.actionId) }
            is KeyResolution.Action -> when (result.type) {
                KeyType.BACKSPACE -> backspace(ic)
                KeyType.SPACE -> { flush(ic); ic.commitText(" ", 1) }
                KeyType.MODE_SWITCH -> switchLayout(if (activeLayout.layoutId == "symbols_1") lastTextLayout ?: layouts.loadDefault() else layouts.loadSymbols(), ic)
                KeyType.LANG_SWITCH -> switchLayout(if (activeLayout.language == "en_US") lastTextLayout ?: layouts.loadDefault() else if (activeLayout.layoutId == "symbols_1") lastTextLayout ?: layouts.loadDefault() else layouts.loadEnglishQwerty(), ic)
                KeyType.PANEL_TOGGLE -> flush(ic)
                else -> Unit
            }
            is KeyResolution.Repeat -> backspace(ic)
            is KeyResolution.Popup -> Unit
            KeyResolution.NoOp -> keyboard?.showLayer(resolver.layer)
        }
        keyboard?.showLayer(resolver.layer)
    }

    private fun commitKeyText(text: String, ic: InputConnection) {
        if (state.sensitiveField || activeLayout.language == "en_US" || activeLayout.language == "und" ||
            state.mode != InputMode.MYANMAR_UNICODE) {
            flush(ic)
            ic.commitText(text, 1)
        } else {
            val composing = composer.append(text)
            state.setComposing(composing)
            ic.setComposingText(composing, 1)
        }
    }

    fun selectLayout(layoutId: String) {
        if (!::layouts.isInitialized) layouts = KeyboardLayoutProvider(this)
        val next = when (layoutId) {
            "mm_standard_4row" -> layouts.loadDefault()
            "mm_qwerty_mapped" -> layouts.loadMyanmarQwerty()
            "en_qwerty" -> layouts.loadEnglishQwerty()
            "symbols_1" -> layouts.loadSymbols()
            else -> return
        }
        currentInputConnection?.let { switchLayout(next, it) }
    }

    private fun switchLayout(next: LayoutDefinition, ic: InputConnection) {
        flush(ic)
        if (next.layoutId != "symbols_1") lastTextLayout = next
        activeLayout = next
        state.setMode(if (next.language == "en_US") InputMode.ENGLISH else if (next.layoutId == "symbols_1") InputMode.SYMBOLS else InputMode.MYANMAR_UNICODE)
        keyboard?.showLayout(next, resolver.layer)
    }

    private fun backspace(ic: InputConnection) {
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

    private fun deletePreviousCluster(ic: InputConnection) {
        val before = ic.getTextBeforeCursor(64, 0)?.toString().orEmpty()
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
            if (index >= 2 && before.substring(index - 2, index) == "\u1004\u103A") index -= 2
        }
        ic.deleteSurroundingText(before.length - index, 0)
    }

    private fun isMyanmarBase(cp: Int) = cp in 0x1000..0x1021 || cp in 0x1023..0x102A
    private fun isMyanmarMark(cp: Int) = cp in 0x102B..0x103E || cp in 0x1056..0x1059

    private fun flush(ic: InputConnection) {
        val raw = composer.composing
        if (raw.isEmpty()) return
        val normalized = UnicodeNormalizer.normalize(raw)
        composer.clear()
        state.clearComposing()
        ic.commitText(normalized, 1)
    }

    override fun onFinishInput() {
        currentInputConnection?.let { flush(it) }
        composer.clear()
        state.clearComposing()
        super.onFinishInput()
    }
}
