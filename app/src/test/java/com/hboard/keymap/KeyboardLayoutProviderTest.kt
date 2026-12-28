package com.hboard.keymap

import org.json.JSONObject
import org.junit.Assert.*
import org.junit.Test

class KeyboardLayoutProviderTest {
    private val provider = KeyboardLayoutProvider(null)

    @Test fun parsesJsonAndValidatesRowWeights() {
        val layout = provider.parse(JSONObject("""{"layoutId":"test","language":"my_MM","rowCount":1,"rows":[[{"id":"a","label":"က","commitText":"က","weight":1.5}]]}"""))
        assertEquals("test", layout.layoutId)
        assertEquals(1, layout.rowCount)
        assertEquals(1.5f, layout.rows[0][0].weight)
    }

    @Test(expected = IllegalArgumentException::class)
    fun rejectsEmptyIds() {
        provider.parse(JSONObject("""{"layoutId":"bad","language":"my_MM","rowCount":1,"rows":[[{"id":"","label":"x"}]]}"""))
    }

    @Test fun missingAssetReturnsMinimalFallback() {
        val fallback = provider.load("not_present.json")
        assertEquals(1, fallback.rowCount)
        assertTrue(fallback.layoutId.startsWith("fallback_"))
    }
}
