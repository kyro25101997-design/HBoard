package com.hboard.layout

import com.google.gson.Gson
import com.google.gson.JsonParseException

class KeyboardLayoutParser(private val gson: Gson = Gson()) {
    fun parse(json: String): KeyboardLayout {
        val layout = try {
            gson.fromJson(json, KeyboardLayout::class.java)
        } catch (error: JsonParseException) {
            throw IllegalArgumentException("Keyboard layout JSON is invalid", error)
        } ?: throw IllegalArgumentException("Keyboard layout is empty")
        validate(layout)
        return layout
    }

    private fun validate(layout: KeyboardLayout) {
        require(layout.schemaVersion == 1) { "Unsupported layout schema: " + layout.schemaVersion }
        require(layout.id.isNotBlank()) { "Layout id must not be blank" }
        require(layout.language.isNotBlank()) { "Layout language must not be blank" }
        require(layout.rows.isNotEmpty()) { "Layout must contain at least one row" }
        val ids = HashSet<String>()
        layout.rows.forEachIndexed { rowIndex, row ->
            require(row.weight > 0f) { "Row " + rowIndex + " has invalid weight" }
            require(row.keys.isNotEmpty()) { "Row " + rowIndex + " must contain keys" }
            row.keys.forEach { key ->
                require(key.id.isNotBlank()) { "Key id must not be blank" }
                require(ids.add(key.id)) { "Duplicate key id: " + key.id }
                require(key.label.isNotEmpty()) { "Key label must not be empty: " + key.id }
                require(key.weight > 0f) { "Invalid key weight: " + key.id }
                if (key.action == KeyAction.INPUT) {
                    require(key.output.isNotEmpty()) { "Input output must not be empty: " + key.id }
                }
                require(key.popup.distinct().size == key.popup.size) {
                    "Duplicate popup choice for key: " + key.id
                }
                require(key.popup.none { it.isEmpty() }) {
                    "Empty popup choice for key: " + key.id
                }
            }
        }
    }
}
