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
    fun historyAndLoggingAllowed(inputType: Int) = !isSensitiveInput(inputType)
    fun normalizeWhenCommitted(editText: EditText): Boolean {
        if (isSensitiveInput(editText.inputType)) return false
        val editable = editText.text ?: return false
        if (editable is Spannable &&
            (BaseInputConnection.getComposingSpanStart(editable) >= 0 ||
             BaseInputConnection.getComposingSpanEnd(editable) >= 0)) return false
        val before = editable.toString()
        val after = UnicodeNormalizer.normalize(before)
        if (before == after) return false
        val start = editText.selectionStart.coerceAtLeast(0)
        val end = editText.selectionEnd.coerceAtLeast(0)
        val delta = after.length - before.length
        editText.setText(after)
        editText.setSelection((start + delta).coerceIn(0, after.length),
            (end + delta).coerceIn(0, after.length))
        return true
    }
    fun attach(editText: EditText) {
        if (isSensitiveInput(editText.inputType)) return
        editText.setOnFocusChangeListener { view, hasFocus ->
            if (!hasFocus && view is EditText) normalizeWhenCommitted(view)
        }
    }
}
