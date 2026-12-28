package com.hboard.layout

import com.google.gson.Gson
import com.google.gson.JsonParseException
import com.google.gson.JsonParser

class KeyboardLayoutParser(private val gson: Gson = Gson()) {
    fun parse(json: String): KeyboardLayout {
        val layout = try {
            val root = JsonParser.parseString(json).asJsonObject
            val rows = root.getAsJsonArray("rows")
                ?: throw IllegalArgumentException("Layout must contain rows")
            rows.forEach { rowElement ->
                val row = rowElement.asJsonObject
                if (!row.has("weight") || row.get("weight").isJsonNull) {
                    row.addProperty("weight", 1.0f)
                }
                val keys = row.getAsJsonArray("keys")
                    ?: throw IllegalArgumentException("Every row must contain keys")
                keys.forEach { keyElement ->
                    val key = keyElement.asJsonObject
                    if (!key.has("output") || key.get("output").isJsonNull) {
                        key.add("output", key.get("label")?.deepCopy())
                    }
                    if (!key.has("action") || key.get("action").isJsonNull) {
                        key.addProperty("action", "INPUT")
                    }
                    if (!key.has("weight") || key.get("weight").isJsonNull) {
                        key.addProperty("weight", 1.0f)
                    }
                    if (!key.has("popup") || key.get("popup").isJsonNull) {
                        key.add("popup", com.google.gson.JsonArray())
                    }
                }
            }
            gson.fromJson(root, KeyboardLayout::class.java)
        } catch (error: JsonParseException) {
            throw IllegalArgumentException("Keyboard layout JSON is invalid", error)
        } catch (error: IllegalStateException) {
            throw IllegalArgumentException("Keyboard layout JSON has an invalid shape", error)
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
