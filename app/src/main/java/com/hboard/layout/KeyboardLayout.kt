package com.hboard.layout

enum class KeyAction { INPUT, SHIFT, BACKSPACE, SPACE, ENTER, MODE_SWITCH, LANGUAGE_SWITCH, SYMBOL_SWITCH, ALPHA_SWITCH, EMOJI }

data class KeyboardLayout(
    val schemaVersion: Int,
    val id: String,
    val language: String,
    val rows: List<KeyboardRow>,
    val shiftRows: List<KeyboardRow> = emptyList()
)
data class KeyboardRow(val weight: Float = 1f, val keys: List<KeyboardKey>)
data class KeyboardKey(
    val id: String,
    val label: String,
    val output: String = label,
    val action: KeyAction = KeyAction.INPUT,
    val weight: Float = 1f,
    val popup: List<String> = emptyList()
)
