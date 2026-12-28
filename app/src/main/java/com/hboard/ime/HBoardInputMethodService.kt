package com.hboard.ime
import android.inputmethodservice.InputMethodService
import android.view.View
import android.widget.TextView

/** Minimal IME shell; layout and input logic belong in dedicated modules. */
class HBoardInputMethodService : InputMethodService() {
    override fun onCreateInputView(): View =
        TextView(this).apply {
            text = "HBoard"
            textSize = 22f
            setPadding(24, 24, 24, 24)
        }
}
