package com.hboard

import com.hboard.model.LayoutJsonLoader
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class MyanmarLayoutValidationTest {
    private fun asset(name: String): File =
        File("src/main/assets/layouts/$name").also { require(it.isFile) { "Missing layout asset: ${it.path}" } }

    @Test
    fun myanmarLayout_containsAll34Consonants_withoutDuplicates() {
        val spec = LayoutJsonLoader.parseAndValidate(asset("my_mm_ios.json").readText(Charsets.UTF_8))
        val consonants = spec.rows.flatten().mapNotNull { it.commit }
            .filter { it in LayoutJsonLoader.MYANMAR_34_CONSONANTS }
        assertEquals("my_MM", spec.locale)
        assertEquals(34, consonants.size)
        assertEquals(34, consonants.toSet().size)
        assertEquals(LayoutJsonLoader.MYANMAR_34_CONSONANTS, consonants.toSet())
    }

    @Test
    fun englishLayout_parsesAsEnglishQwerty() {
        val spec = LayoutJsonLoader.parseAndValidate(asset("en_us_ios.json").readText(Charsets.UTF_8))
        assertEquals("en_US", spec.locale)
        assertEquals("en_us_ios", spec.id)
        assertTrue(spec.rows.flatten().any { it.commit == "q" })
    }
}