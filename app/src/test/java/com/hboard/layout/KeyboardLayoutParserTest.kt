package com.hboard.layout

import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test

class KeyboardLayoutParserTest {
    private val parser = KeyboardLayoutParser()

    @Test fun parsesMyanmarUnicodeWithoutChangingCodePoints() {
        val json = """{"schemaVersion":1,"id":"my","language":"my_MM","rows":[{"keys":[{"id":"ka","label":"က","output":"က"},{"id":"e","label":"ေ","output":"ေ"}]}]}"""
        val layout = parser.parse(json)
        assertEquals("က", layout.rows[0].keys[0].output)
        assertEquals("ေ", layout.rows[0].keys[1].output)
    }

    @Test fun parsesPerKeyPopupOptions() {
        val json = """{"schemaVersion":1,"id":"my","language":"my_MM","rows":[{"keys":[{"id":"ka","label":"က","popup":["က","က္က","ကျ"]}]}]}"""
        val layout = parser.parse(json)
        assertEquals(listOf("က", "က္က", "ကျ"), layout.rows[0].keys[0].popup)
    }

    @Test fun parsesDedicatedShiftLayerWithoutChangingNormalLayer() {
        val json = """{"schemaVersion":1,"id":"my","language":"my_MM","rows":[{"keys":[{"id":"ka","label":"က"}]}],"shiftRows":[{"keys":[{"id":"jha","label":"ဈ"}]}]}"""
        val layout = parser.parse(json)
        assertEquals("က", layout.rows[0].keys[0].output)
        assertEquals("ဈ", layout.shiftRows[0].keys[0].output)
    }

    @Test fun allowsLegacyLayoutsWithoutShiftRows() {
        val json = """{"schemaVersion":1,"id":"en","language":"en_US","rows":[{"keys":[{"id":"a","label":"a"}]}]}"""
        assertTrue(parser.parse(json).shiftRows.isEmpty())
    }

    @Test fun parsesSymbolAndEmojiControlActions() {
        val json = """{"schemaVersion":1,"id":"symbols","language":"en_US","rows":[{"keys":[{"id":"symbols","label":"?123","action":"SYMBOL_SWITCH"},{"id":"alpha","label":"ABC","action":"ALPHA_SWITCH"},{"id":"emoji","label":"😍","action":"EMOJI"}]}]}"""
        val layout = parser.parse(json)
        assertEquals(KeyAction.SYMBOL_SWITCH, layout.rows[0].keys[0].action)
        assertEquals(KeyAction.ALPHA_SWITCH, layout.rows[0].keys[1].action)
        assertEquals(KeyAction.EMOJI, layout.rows[0].keys[2].action)
    }

    @Test fun rejectsDuplicatePopupChoices() {
        val json = """{"schemaVersion":1,"id":"my","language":"my_MM","rows":[{"keys":[{"id":"ka","label":"က","popup":["က","က"]}]}]}"""
        assertThrows(IllegalArgumentException::class.java) { parser.parse(json) }
    }

    @Test fun rejectsDuplicateKeyIds() {
        val json = """{"schemaVersion":1,"id":"bad","language":"my_MM","rows":[{"keys":[{"id":"x","label":"က"},{"id":"x","label":"ခ"}]}]}"""
        assertThrows(IllegalArgumentException::class.java) { parser.parse(json) }
    }

    @Test fun rejectsUnsupportedSchema() {
        val json = """{"schemaVersion":2,"id":"bad","language":"my_MM","rows":[{"keys":[{"id":"x","label":"က"}]}]}"""
        assertThrows(IllegalArgumentException::class.java) { parser.parse(json) }
    }
    @Test fun parsesTenDistinctMyanmarShiftCharactersIncludingMultiCodePointOutputs() {
        val characters = listOf("ဣ", "၎င်း", "ဩ", "ဪ", "ဿ", "၏", "ဏ္ဍ", "ဤ", "၌", "၍")
        val shiftKeys = characters.mapIndexed { index, value ->
            """{"id":"shift_$index","label":"$value","output":"$value"}"""
        }.joinToString(",")
        val json = """{"schemaVersion":1,"id":"my","language":"my_MM","rows":[{"keys":[{"id":"normal_e","label":"ေ","output":"ေ"},{"id":"normal_i","label":"ိ","output":"ိ"}]}],"shiftRows":[{"keys":[$shiftKeys]}]}"""
        val layout = parser.parse(json)
        assertEquals(characters, layout.shiftRows.single().keys.map { it.output })
        assertEquals("၎င်း", layout.shiftRows.single().keys[1].output)
        assertEquals("ဏ္ဍ", layout.shiftRows.single().keys[6].output)
        assertTrue(layout.shiftRows.single().keys.map { it.output }.none { it in layout.rows.flatMap { row -> row.keys }.map { key -> key.output } })
    }

}
