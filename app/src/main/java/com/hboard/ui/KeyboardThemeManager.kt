package com.hboard.ui

import android.content.res.Configuration
import com.hboard.keymap.KeyVisualRole

enum class KeyboardTheme { SYSTEM, LIGHT, DARK }

data class KeyboardPalette(
    val background: Int,
    val key: Int,
    val action: Int,
    val accent: Int,
    val space: Int,
    val disabled: Int,
    val foreground: Int
)

class KeyboardThemeManager(private val theme: KeyboardTheme = KeyboardTheme.SYSTEM) {
    fun palette(systemNightMode: Int): KeyboardPalette {
        val dark = when (theme) {
            KeyboardTheme.DARK -> true
            KeyboardTheme.LIGHT -> false
            KeyboardTheme.SYSTEM -> systemNightMode and Configuration.UI_MODE_NIGHT_MASK == Configuration.UI_MODE_NIGHT_YES
        }
        return if (dark) KeyboardPalette(
            0xFF181D24.toInt(), 0xFF303944.toInt(), 0xFF242C36.toInt(),
            0xFF3070D2.toInt(), 0xFF2A323D.toInt(), 0xFF1C2026.toInt(), 0xFFFFFFFF.toInt()
        ) else KeyboardPalette(
            0xFFF0F2F5.toInt(), 0xFFFFFFFF.toInt(), 0xFFE1E6ED.toInt(),
            0xFF2563EB.toInt(), 0xFFE7EBF0.toInt(), 0xFFD5DAE1.toInt(), 0xFF17202A.toInt()
        )
    }

    fun colorFor(role: KeyVisualRole, palette: KeyboardPalette): Int = when (role) {
        KeyVisualRole.KEY -> palette.key
        KeyVisualRole.ACTION -> palette.action
        KeyVisualRole.ACCENT -> palette.accent
        KeyVisualRole.SPACE -> palette.space
        KeyVisualRole.DISABLED -> palette.disabled
    }
}
