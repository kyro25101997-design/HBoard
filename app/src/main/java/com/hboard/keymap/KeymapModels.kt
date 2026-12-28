package com.hboard.keymap

enum class KeyType { CHARACTER, COMBINING_MARK, SHIFT, BACKSPACE, SPACE, ENTER, MODE_SWITCH, LANG_SWITCH, PANEL_TOGGLE }
enum class KeyLayer { NORMAL, SHIFT, CAPS_LOCK, ALT_SYMBOLS }
enum class KeyVisualRole { KEY, ACTION, ACCENT, SPACE, DISABLED }

data class PopupOption(
    val label: String,
    val commitText: String,
    val codePoint: Int? = null,
    val visualRole: KeyVisualRole = KeyVisualRole.KEY
)

data class KeySpec(
    val id: String,
    val label: String,
    val commitText: String? = null,
    val codePoint: Int? = null,
    val keyCode: Int? = null,
    val type: KeyType = KeyType.CHARACTER,
    val weight: Float = 1f,
    val longPressPopup: List<PopupOption> = emptyList(),
    val isRepeatable: Boolean = false,
    val isActionKey: Boolean = false,
    val visualRole: KeyVisualRole = when (type) {
        KeyType.SHIFT, KeyType.BACKSPACE, KeyType.ENTER, KeyType.MODE_SWITCH,
        KeyType.LANG_SWITCH, KeyType.PANEL_TOGGLE -> KeyVisualRole.ACTION
        KeyType.SPACE -> KeyVisualRole.SPACE
        else -> KeyVisualRole.KEY
    }
) {
    val outputText: String get() = commitText ?: codePoint?.let { String(Character.toChars(it)) } ?: label
}

data class LayoutDefinition(
    val layoutId: String,
    val language: String,
    val rowCount: Int,
    val rows: List<List<KeySpec>>,
    val layers: Map<KeyLayer, List<List<KeySpec>>> = emptyMap()
) {
    fun rowsFor(layer: KeyLayer): List<List<KeySpec>> {
        layers[layer]?.let { return it }
        if (layer == KeyLayer.NORMAL || !language.equals("en_US", ignoreCase = true)) return rows
        return rows.map { row -> row.map { key ->
            if (key.type == KeyType.CHARACTER) key.copy(
                label = key.label.uppercase(),
                commitText = key.commitText?.uppercase()
            ) else key
        } }
    }
}
