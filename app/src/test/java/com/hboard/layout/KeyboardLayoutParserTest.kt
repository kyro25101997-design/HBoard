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
}
