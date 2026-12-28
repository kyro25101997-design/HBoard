package com.hboard.engine.myanmar

import org.junit.Assert.*
import org.junit.Test

class UnicodeNormalizerTest {
    @Test fun reordersMedialBeforeE() { assertEquals("ကျေ", UnicodeNormalizer.normalize("ကေျ")) }
    @Test fun reordersVowelsAndTones() { assertEquals("ကိ့း", UnicodeNormalizer.normalize("ကး့ိ")) }
    @Test fun preservesStackedConsonants() { assertEquals("က္က", UnicodeNormalizer.normalize("က္က")) }
    @Test fun preservesKinzi() { assertEquals("င်္က", UnicodeNormalizer.normalize("င်္က")) }
    @Test fun removesRepeatedMarks() { assertEquals("ကိ", UnicodeNormalizer.normalize("ကိိ")) }
    @Test fun preservesLatinDigitsPunctuationAndJoiners() {
        val input = "hello 123, က\u200Dျ!"
        assertEquals(input, UnicodeNormalizer.normalize(input))
    }
    @Test fun conversionIsOptIn() {
        val input = "legacy"
        assertEquals(input, MyanmarTextImport.importText(input).text)
    }
    @Test fun converterAdapterIsExplicit() {
        val detector = ZawgyiDetector { true }
        val converter = object : ZawgyiConverter {
            override fun toUnicode(input: String) = Result("မြန်မာ", true)
        }
        val result = MyanmarTextImport.importText("legacy", true, detector, converter)
        assertEquals("မြန်မာ", result.text)
        assertTrue(result.converted)
    }
}
