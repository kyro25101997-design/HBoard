package com.hboard.engine.myanmar

import android.text.Spannable
import android.view.inputmethod.BaseInputConnection
import android.widget.EditText
import android.text.InputType

/** EditText guard: never rewrites active IME composition or sensitive fields. */
object AndroidInputGuard {
    fun isSensitiveInput(inputType: Int): Boolean {
        val klass = inputType and InputType.TYPE_MASK_CLASS
        val variation = inputType and InputType.TYPE_MASK_VARIATION
        return (klass == InputType.TYPE_CLASS_TEXT && variation in setOf(
            InputType.TYPE_TEXT_VARIATION_PASSWORD,
            InputType.TYPE_TEXT_VARIATION_VISIBLE_PASSWORD,
            InputType.TYPE_TEXT_VARIATION_WEB_PASSWORD
        )) || (klass == InputType.TYPE_CLASS_NUMBER &&
            variation == InputType.TYPE_NUMBER_VARIATION_PASSWORD)
    }

    /** Callers must use this gate before recording history, diagnostics or text logs. */
    fun historyAndLoggingAllowed(inputType: Int): Boolean = !isSensitiveInput(inputType)

    /** Full normalization is deferred until composition has ended or focus is lost. */
    fun normalizeWhenCommitted(editText: EditText): Boolean {
        if (isSensitiveInput(editText.inputType)) return false
        val editable = editText.text ?: return false
        if (editable is Spannable &&
            (BaseInputConnection.getComposingSpanStart(editable) >= 0 ||
             BaseInputConnection.getComposingSpanEnd(editable) >= 0)) return false

        val before = editable.toString()
        val after = UnicodeNormalizer.normalize(before)
        if (before == after) return false

        val oldStart = editText.selectionStart.coerceIn(0, before.length)
        val oldEnd = editText.selectionEnd.coerceIn(0, before.length)
        // Map each cursor endpoint through the normalized prefix, rather than
        // applying one global length delta (which jumps cursors before edits).
        val newStart = UnicodeNormalizer.normalize(before.substring(0, oldStart)).length
        val newEnd = UnicodeNormalizer.normalize(before.substring(0, oldEnd)).length
        editText.setText(after)
        editText.setSelection(newStart.coerceIn(0, after.length), newEnd.coerceIn(0, after.length))
        return true
    }

    fun attach(editText: EditText) {
        if (isSensitiveInput(editText.inputType)) return
        editText.setOnFocusChangeListener { view, hasFocus ->
            if (!hasFocus && view is EditText) normalizeWhenCommitted(view)
        }
    }
}
