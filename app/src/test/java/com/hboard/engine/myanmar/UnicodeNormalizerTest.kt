package com.hboard.engine.myanmar

import org.junit.Assert.*
import org.junit.Test

class UnicodeNormalizerTest {
    @Test fun reordersMedialBeforeE() { assertEquals("ကျေ", UnicodeNormalizer.normalize("ကေျ")) }
    @Test fun reordersVowelsAndTones() { assertEquals("ကိ့း", UnicodeNormalizer.normalize("ကး့ိ")) }
    @Test fun movesPreBaseMedialAndEAfterBase() {
        assertEquals("ကျေ", UnicodeNormalizer.normalize("ေျက"))
    }
    @Test fun preservesStackedConsonants() { assertEquals("က္က", UnicodeNormalizer.normalize("က္က")) }
    @Test fun preservesKinziPrefix() { assertEquals("င်္က", UnicodeNormalizer.normalize("င်္က")) }
    @Test fun removesAdjacentRepeatedMarks() { assertEquals("ကိ", UnicodeNormalizer.normalize("ကိိ")) }
    @Test fun preservesLatinDigitsPunctuationAndJoiners() {
        val input = "hello 123, က\u200Dျ!"
        assertEquals(input, UnicodeNormalizer.normalize(input))
    }
    @Test fun leavesUnknownStandaloneMarkNonDestructively() {
        assertEquals("\u1037", UnicodeNormalizer.normalize("\u1037"))
    }
    @Test fun legacyConversionIsOptIn() {
        val input = "အျပည္ျပည္ဆိုင္ရာ လူ႔အခြင့္အေရး ေၾကညာစာတမ္း"
        assertEquals(input, MyanmarTextImport.importText(input).text)
    }
    @Test fun googleDetectorAndConverterHandleDocumentedZawgyiSample() {
        val adapter = GoogleMyanmarToolsAdapter()
        val unicode = "အပြည်ပြည်ဆိုင်ရာ လူ့အခွင့်အရေး ကြေညာစာတမ်း"
        val zawgyi = "အျပည္ျပည္ဆိုင္ရာ လူ႔အခြင့္အေရး ေၾကညာစာတမ္း"
        assertTrue(adapter.probability(zawgyi) > 0.999)
        assertTrue(adapter.probability(unicode) < 0.001)
        val imported = MyanmarTextImport.importText(zawgyi, true, adapter, adapter)
        assertTrue(imported.converted)
        assertEquals(unicode, imported.text)
    }
    @Test fun unicodeZawgyiUnicodeRoundTripUsesVerifiedRules() {
        val adapter = GoogleMyanmarToolsAdapter()
        val unicode = "အပြည်ပြည်ဆိုင်ရာ လူ့အခွင့်အရေး ကြေညာစာတမ်း"
        val zawgyi = adapter.toZawgyi(unicode)
        assertTrue(zawgyi.converted)
        val back = adapter.toUnicode(zawgyi.text)
        assertTrue(back.converted)
        assertEquals(unicode, back.text)
    }
}
