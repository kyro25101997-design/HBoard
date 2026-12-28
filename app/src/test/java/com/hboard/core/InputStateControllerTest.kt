package com.hboard.core
import android.text.InputType
import android.view.inputmethod.EditorInfo
import org.junit.Assert.*
import org.junit.Test
class InputStateControllerTest{
 @Test fun passwordDisablesHooks(){val e=EditorInfo().apply{inputType=InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_VARIATION_PASSWORD};val s=InputStateController();s.updateEditor(e);assertTrue(s.sensitiveField);assertFalse(s.loggingAllowed);assertFalse(s.clipboardHistoryAllowed);assertFalse(s.voiceAllowed)}
 @Test fun normalTextAllowed(){val e=EditorInfo().apply{inputType=InputType.TYPE_CLASS_TEXT};assertFalse(InputStateController.isSensitiveField(e))}
}
