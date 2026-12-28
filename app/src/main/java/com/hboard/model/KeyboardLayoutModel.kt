package com.hboard.model

import android.content.Context
import android.graphics.RectF
import org.json.JSONObject

data class KeySpec(
    val label: String,
    val commit: String?,
    val shift: String?,
    val code: Int,
    val weight: Float,
    val isSpecial: Boolean,
    val rect: RectF = RectF()
)

data class KeyboardLayoutSpec(
    val id: String,
    val locale: String,
    val rows: List<List<KeySpec>>
)

object LayoutJsonLoader {
    // U+1000..U+1021 inclusive: 34 Myanmar consonant letters, including ဉ and ည.
    val MYANMAR_34_CONSONANTS: Set<String> =
        (0x1000..0x1021).map { it.toChar().toString() }.toSet()

    fun loadFromAssets(context: Context, assetPath: String): KeyboardLayoutSpec {
        val rawJson = context.assets.open(assetPath).bufferedReader(Charsets.UTF_8).use { it.readText() }
        return parseAndValidate(rawJson)
    }

    fun parseAndValidate(rawJson: String): KeyboardLayoutSpec {
        val root = JSONObject(rawJson)
        val id = root.optString("id").takeIf { it.isNotBlank() }
            ?: throw IllegalArgumentException("Layout 'id' must not be blank")
        val locale = root.optString("locale").takeIf { it.isNotBlank() }
            ?: throw IllegalArgumentException("Layout 'locale' must not be blank")
        val rowsArray = root.getJSONArray("rows")
        require(rowsArray.length() > 0) { "Layout must contain at least one row" }

        val rows = mutableListOf<List<KeySpec>>()
        for (r in 0 until rowsArray.length()) {
            val rowJson = rowsArray.getJSONArray(r)
            require(rowJson.length() > 0) { "Row $r must not be empty" }
            val keys = mutableListOf<KeySpec>()
            for (k in 0 until rowJson.length()) {
                val keyObj = rowJson.getJSONObject(k)
                val label = keyObj.optString("label").takeIf { it.isNotBlank() }
                    ?: throw IllegalArgumentException("Key label must not be blank at row $r, key $k")
                val commit = keyObj.optString("commit").takeIf { keyObj.has("commit") && !keyObj.isNull("commit") }
                val shift = keyObj.optString("shift").takeIf { keyObj.has("shift") && !keyObj.isNull("shift") }
                val code = keyObj.optInt("code", 0)
                val weight = keyObj.optDouble("weight", 1.0).toFloat()
                require(weight.isFinite() && weight > 0f) { "Key weight must be positive at row $r, key $k" }
                val isSpecial = keyObj.optBoolean("isSpecial", false)
                require(commit != null || code != 0) { "Key must define commit or non-zero code: $label" }
                keys.add(KeySpec(label, commit, shift, code, weight, isSpecial))
            }
            rows.add(keys)
        }
        val spec = KeyboardLayoutSpec(id, locale, rows)
        if (locale == "my_MM") validateMyanmar34NoDuplicates(spec)
        return spec
    }

    fun validateMyanmar34NoDuplicates(spec: KeyboardLayoutSpec) {
        require(spec.locale == "my_MM") { "Myanmar validation requires locale my_MM" }
        val consonants = spec.rows.flatten().mapNotNull { it.commit }
            .filter { it in MYANMAR_34_CONSONANTS }
        val duplicates = consonants.groupingBy { it }.eachCount().filterValues { it > 1 }
        require(duplicates.isEmpty()) { "Duplicate Myanmar consonants found: ${duplicates.keys}" }
        val missing = MYANMAR_34_CONSONANTS - consonants.toSet()
        require(missing.isEmpty()) { "Missing Myanmar consonants: $missing" }
        require(consonants.size == 34) { "Expected exactly 34 Myanmar consonants, found ${consonants.size}" }
    }
}