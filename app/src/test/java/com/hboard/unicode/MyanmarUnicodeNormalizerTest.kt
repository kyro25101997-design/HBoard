package com.hboard.unicode

import org.junit.Assert.assertEquals
import org.junit.Test

class MyanmarUnicodeNormalizerTest {
    private val normalizer = MyanmarUnicodeNormalizer()

    @Test
    fun ordersMedialsBeforeVowelE() {
        assertEquals("ကျွှေ", normalizer.normalizeSyllable("ကှွျေ"))
    }

    @Test
    fun movesKinziBeforeBaseAndKeepsSubjoinedSequence() {
        assertEquals("င်္က္က", normalizer.normalizeSyllable("က္ကင်္"))
    }

    @Test
    fun ordersUAndUUWithoutDroppingEither() {
        assertEquals("ကိီုူ", normalizer.normalizeSyllable("ကူိုီ"))
    }

    @Test
    fun leavesNonMyanmarTextUntouched() {
        assertEquals("HBoard 123!", normalizer.normalizeSyllable("HBoard 123!"))
    }

    @Test
    fun emptyInputStaysEmpty() {
        assertEquals("", normalizer.normalizeSyllable(""))
    }
}
