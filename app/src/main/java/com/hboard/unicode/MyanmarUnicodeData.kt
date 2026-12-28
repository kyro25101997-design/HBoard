package com.hboard.unicode

/**
 * Unicode facts used by the Myanmar input pipeline.
 *
 * This is deliberately not a spelling dictionary. Code-point validity,
 * canonical ordering, and spelling correctness are separate concerns.
 */
object MyanmarUnicodeData {
    const val KINZI_NGA = 0x1004
    const val ASAT = 0x103A
    const val VIRAMA = 0x1039
    const val MEDIAL_YA = 0x103B
    const val MEDIAL_RA = 0x103C
    const val MEDIAL_WA = 0x103D
    const val MEDIAL_HA = 0x103E
    const val VOWEL_E = 0x1031

    fun isMyanmarCodePoint(codePoint: Int): Boolean =
        codePoint in 0x1000..0x109F ||
            codePoint in 0xAA60..0xAA7F ||
            codePoint in 0xA9E0..0xA9FF

    fun isMedial(codePoint: Int): Boolean =
        codePoint in MEDIAL_YA..MEDIAL_HA

    fun isVowelOrToneMark(codePoint: Int): Boolean =
        codePoint == 0x102B ||
            codePoint == 0x102C ||
            codePoint in 0x102D..0x1030 ||
            codePoint in 0x1032..0x1038 ||
            codePoint == ASAT
}
