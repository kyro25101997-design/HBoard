package com.hboard.engine.myanmar

import android.text.InputType
import org.junit.Assert.*
import org.junit.Test

class AndroidInputGuardTest {
    @Test fun detectsTextPasswordVariations() {
        assertTrue(AndroidInputGuard.isSensitiveInput(
            InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_VARIATION_PASSWORD))
        assertTrue(AndroidInputGuard.isSensitiveInput(
            InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_VARIATION_VISIBLE_PASSWORD))
        assertTrue(AndroidInputGuard.isSensitiveInput(
            InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_VARIATION_WEB_PASSWORD))
    }

    @Test fun detectsNumericPasswordVariation() {
        assertTrue(AndroidInputGuard.isSensitiveInput(
            InputType.TYPE_CLASS_NUMBER or InputType.TYPE_NUMBER_VARIATION_PASSWORD))
    }

    @Test fun ordinaryTextAllowsHistoryGate() {
        assertTrue(AndroidInputGuard.historyAndLoggingAllowed(InputType.TYPE_CLASS_TEXT))
    }

    @Test fun passwordDisablesHistoryGate() {
        assertFalse(AndroidInputGuard.historyAndLoggingAllowed(
            InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_VARIATION_PASSWORD))
    }
}
