package com.hboard.keymap

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import org.junit.Assert.*
import org.junit.Test
import org.json.JSONObject

class KeyboardLayoutProviderTest {
    @Test fun parsesDefaultAssetAndValidatesRows() {
        val layout = KeyboardLayoutProvider(ApplicationProvider.getApplicationContext<Context>()).loadDefault()
        assertEquals("mm_standard_4row", layout.layoutId)
        assertEquals(4, layout.rowCount)
        assertTrue(layout.rows.all { it.isNotEmpty() && it.sumOf { key -> key.weight.toDouble() } > 0 })
    }

    @Test fun malformedJsonFallsBackToMinimalLayout() {
        val provider = KeyboardLayoutProvider(ApplicationProvider.getApplicationContext())
        val fallback = provider.parse(JSONObject("""{"layoutId":"broken","language":"my_MM","rowCount":1,"rows":[[{"id":"","label":"x"}]]}"""))
        fail("Expected invalid model to be rejected")
    }
}
