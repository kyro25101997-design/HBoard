package com.hboard.ime

import android.inputmethodservice.InputMethodService
import android.view.Gravity
import android.view.View
import android.view.inputmethod.EditorInfo
import android.widget.LinearLayout
import android.widget.TextView
import com.hboard.layout.KeyAction
import com.hboard.layout.KeyboardKey
import com.hboard.layout.KeyboardLayout
import com.hboard.layout.KeyboardLayoutParser
import com.hboard.unicode.MyanmarSyllableComposer
import java.util.Locale

/** JSON-driven IME: assets define every row and key; this service dispatches input only. */
class HBoardInputMethodService : InputMethodService() {
    private val parser = KeyboardLayoutParser()
    private val composer = MyanmarSyllableComposer()
    private var layout: KeyboardLayout? = null
    private var layoutId = "myanmar_basic"
    private var shifted = false

    override fun onCreateInputView(): View {
        layout = loadLayout(layoutId)
        return buildKeyboard(layout!!)
    }

    override fun onStartInput(attribute: EditorInfo?, restarting: Boolean) {
        super.onStartInput(attribute, restarting)
        composer.reset()
        shifted = false
    }

    override fun onFinishInputView(finishingInput: Boolean) {
        finishComposition()
        super.onFinishInputView(finishingInput)
    }

    override fun onFinishInput() {
        finishComposition()
        super.onFinishInput()
    }

    private fun loadLayout(id: String): KeyboardLayout {
        val json = assets.open("layouts/$id.json").bufferedReader(Charsets.UTF_8).use { it.readText() }
        return parser.parse(json)
    }

    private fun buildKeyboard(data: KeyboardLayout): View {
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(5), dp(5), dp(5), dp(7))
            setBackgroundColor(0xFF151D27.toInt())
        }
        data.rows.forEach { rowSpec ->
            val row = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER
            }
            rowSpec.keys.forEach { key ->
                val shownLabel = if (shifted && key.action == KeyAction.INPUT) {
                    key.label.uppercase(Locale.ROOT)
                } else key.label
                val keyView = TextView(this).apply {
                    text = shownLabel
                    textSize = 19f
                    gravity = Gravity.CENTER
                    setTextColor(0xFFF1F5F9.toInt())
                    setBackgroundColor(keyColor(key))
                    isFocusable = false
                    setOnClickListener { dispatchKey(key) }
                }
                val params = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.MATCH_PARENT, key.weight)
                params.setMargins(dp(2), dp(2), dp(2), dp(2))
                row.addView(keyView, params)
            }
            root.addView(row, LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, 0, rowSpec.weight
            ))
        }
        return root
    }

    private fun keyColor(key: KeyboardKey): Int = when (key.action) {
        KeyAction.ENTER -> 0xFF2563EB.toInt()
        KeyAction.SHIFT, KeyAction.BACKSPACE, KeyAction.MODE_SWITCH, KeyAction.LANGUAGE_SWITCH ->
            0xFF303B49.toInt()
        else -> 0xFF263241.toInt()
    }

    private fun dispatchKey(key: KeyboardKey) {
        when (key.action) {
            KeyAction.INPUT -> {
                val output = if (shifted) key.output.uppercase(Locale.ROOT) else key.output
                typeText(output)
                if (shifted) {
                    shifted = false
                    refreshKeyboard()
                }
            }
            KeyAction.SHIFT -> {
                shifted = !shifted
                refreshKeyboard()
            }
            KeyAction.BACKSPACE -> backspace()
            KeyAction.SPACE -> typeText(" ")
            KeyAction.ENTER -> performEnter()
            KeyAction.MODE_SWITCH, KeyAction.LANGUAGE_SWITCH -> {
                finishComposition()
                layoutId = if (layoutId == "myanmar_basic") "english_qwerty" else "myanmar_basic"
                layout = loadLayout(layoutId)
                refreshKeyboard()
            }
        }
    }

    private fun typeText(value: String) {
        val connection = currentInputConnection ?: return
        composer.type(value).forEach { event ->
            when (event) {
                is MyanmarSyllableComposer.Event.SetComposing ->
                    connection.setComposingText(event.text, 1)
                is MyanmarSyllableComposer.Event.Commit ->
                    connection.commitText(event.text, 1)
            }
        }
    }

    private fun finishComposition() {
        val connection = currentInputConnection ?: run {
            composer.reset()
            return
        }
        composer.finish().forEach { event ->
            if (event is MyanmarSyllableComposer.Event.Commit) {
                // commitText replaces the active composing span; calling finishComposingText
                // first would finalize it and then insert the same text a second time.
                connection.commitText(event.text, 1)
            }
        }
    }

    private fun backspace() {
        val connection = currentInputConnection ?: return
        val updated = composer.backspace()
        if (updated != null) connection.setComposingText(updated, 1)
        else connection.deleteSurroundingTextInCodePoints(1, 0)
    }

    private fun performEnter() {
        finishComposition()
        val action = currentInputEditorInfo?.imeOptions?.and(EditorInfo.IME_MASK_ACTION)
            ?: EditorInfo.IME_ACTION_UNSPECIFIED
        if (action == EditorInfo.IME_ACTION_UNSPECIFIED || action == EditorInfo.IME_ACTION_NONE ||
            !sendDefaultEditorAction(true)
        ) {
            currentInputConnection?.commitText("\n", 1)
        }
    }

    private fun refreshKeyboard() {
        layout = loadLayout(layoutId)
        inputView = buildKeyboard(layout!!)
    }

    private fun dp(value: Int): Int = (value * resources.displayMetrics.density).toInt()
}
