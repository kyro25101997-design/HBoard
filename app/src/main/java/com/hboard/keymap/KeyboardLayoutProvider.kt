package com.hboard.keymap

import android.content.Context
import com.hboard.engine.myanmar.UnicodeNormalizer
import org.json.JSONArray
import org.json.JSONObject
import java.util.concurrent.ConcurrentHashMap

class KeyboardLayoutProvider(private val context: Context) {
    private val cache = ConcurrentHashMap<String, LayoutDefinition>()

    fun load(layoutFile: String): LayoutDefinition = cache.getOrPut(layoutFile) {
        try {
            val json = context.assets.open("layouts/$layoutFile").bufferedReader().use { it.readText() }
            parse(JSONObject(json))
        } catch (_: Exception) {
            minimalFallback(layoutFile.substringBefore('.'))
        }
    }

    fun clearCache() = cache.clear()

    fun loadDefault(): LayoutDefinition = load("myanmar_standard_4row.json")
    fun loadMyanmarQwerty(): LayoutDefinition = load("myanmar_qwerty_mapped.json")
    fun loadEnglishQwerty(): LayoutDefinition = load("en_qwerty.json")
    fun loadSymbols(): LayoutDefinition = load("symbols_1.json")

    internal fun parse(root: JSONObject): LayoutDefinition {
        val id = root.getString("layoutId")
        val language = root.optString("language", "und")
        val rows = parseRows(root.getJSONArray("rows"))
        val layers = mutableMapOf<KeyLayer, List<List<KeySpec>>>()
        val layerJson = root.optJSONObject("layers")
        if (layerJson != null) {
            KeyLayer.values().filter { it != KeyLayer.NORMAL }.forEach { layer ->
                layerJson.optJSONArray(layer.name)?.let { layers[layer] = parseRows(it) }
            }
        }
        val rowCount = root.optInt("rowCount", rows.size)
        require(id.isNotBlank() && language.isNotBlank())
        require(rowCount == rows.size) { "rowCount does not match rows" }
        require(rows.isNotEmpty() && rows.all { it.isNotEmpty() })
        (rows + layers.values.flatten()).forEach { row ->
            require(row.all { it.id.isNotBlank() && it.label.isNotEmpty() })
            val sum = row.sumOf { it.weight.toDouble() }
            require(sum.isFinite() && sum > 0.0 && row.all { it.weight.isFinite() && it.weight > 0f }) {
                "Invalid key weights"
            }
            row.forEach { key ->
                key.commitText?.let { require(normalizeMyanmar(it) == it) { "Non-normalized commitText for ${key.id}" } }
                key.longPressPopup.forEach { option ->
                    require(option.label.isNotEmpty() && option.commitText.isNotEmpty())
                    require(normalizeMyanmar(option.commitText) == option.commitText) { "Non-normalized popup text" }
                }
            }
        }
        return LayoutDefinition(id, language, rowCount, rows, layers)
    }

    private fun parseRows(array: JSONArray): List<List<KeySpec>> =
        (0 until array.length()).map { rowIndex ->
            val row = array.getJSONArray(rowIndex)
            (0 until row.length()).map { parseKey(row.getJSONObject(it)) }
        }

    private fun parseKey(json: JSONObject): KeySpec {
        val popups = json.optJSONArray("longPressPopup")?.let { array ->
            (0 until array.length()).map { i ->
                val item = array.getJSONObject(i)
                PopupOption(
                    label = item.getString("label"),
                    commitText = item.optString("commitText", item.getString("label")),
                    codePoint = if (item.has("codePoint")) item.optInt("codePoint") else null,
                    visualRole = enumValue(item.optString("visualRole"), KeyVisualRole.KEY)
                )
            }
        }.orEmpty()
        val type = enumValue(json.optString("type"), KeyType.CHARACTER)
        return KeySpec(
            id = json.getString("id"),
            label = json.getString("label"),
            commitText = json.optString("commitText").takeIf { json.has("commitText") && it.isNotEmpty() },
            codePoint = if (json.has("codePoint")) json.optInt("codePoint") else null,
            keyCode = if (json.has("keyCode")) json.optInt("keyCode") else null,
            type = type,
            weight = json.optDouble("weight", 1.0).toFloat(),
            longPressPopup = popups,
            isRepeatable = json.optBoolean("isRepeatable", type == KeyType.BACKSPACE),
            isActionKey = json.optBoolean("isActionKey", type !in setOf(KeyType.CHARACTER, KeyType.COMBINING_MARK)),
            visualRole = enumValue(json.optString("visualRole"), defaultRole(type))
        )
    }

    private inline fun <reified T : Enum<T>> enumValue(raw: String, fallback: T): T =
        runCatching { enumValueOf<T>(raw.uppercase()) }.getOrDefault(fallback)

    private fun defaultRole(type: KeyType) = when (type) {
        KeyType.ENTER -> KeyVisualRole.ACCENT
        KeyType.SPACE -> KeyVisualRole.SPACE
        KeyType.CHARACTER, KeyType.COMBINING_MARK -> KeyVisualRole.KEY
        else -> KeyVisualRole.ACTION
    }

    private fun normalizeMyanmar(text: String): String =
        if (text.any { it.code in 0x1000..0x109F }) UnicodeNormalizer.normalize(text) else text

    private fun minimalFallback(id: String) = LayoutDefinition(
        layoutId = "fallback_$id",
        language = "my_MM",
        rowCount = 1,
        rows = listOf(listOf(
            KeySpec("fallback_a", "က", type = KeyType.CHARACTER),
            KeySpec("fallback_space", "Space", type = KeyType.SPACE, visualRole = KeyVisualRole.SPACE),
            KeySpec("fallback_enter", "Enter", type = KeyType.ENTER, isActionKey = true, visualRole = KeyVisualRole.ACCENT)
        ))
    )
}
