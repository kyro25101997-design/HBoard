package com.hboard.unicode

/**
 * Stable canonical-order pass for one Myanmar syllable.
 *
 * Expected input order is kinzi, consonant/subjoined-consonant sequence,
 * medials (ျ ြ ွ ှ), vowel E (ေ), then vowel/tone marks.
 * Call this at a composition boundary, not after every keystroke.
 *
 * Spelling validation is intentionally outside this class.
 */
class MyanmarUnicodeNormalizer {
    fun normalizeSyllable(input: String): String {
        if (input.isEmpty()) return input

        val points = input.codePoints().toArray()
        val prefix = StringBuilder()
        val body = StringBuilder()
        val medials = ArrayList<Int>()
        val vowelE = ArrayList<Int>()
        val vowelAndToneMarks = ArrayList<Int>()

        var index = 0
        var hasKinzi = false
        while (index < points.size) {
            val current = points[index]
            if (!hasKinzi &&
                current == MyanmarUnicodeData.KINZI_NGA &&
                index + 2 < points.size &&
                points[index + 1] == MyanmarUnicodeData.ASAT &&
                points[index + 2] == MyanmarUnicodeData.VIRAMA
            ) {
                prefix.appendCodePoint(current)
                prefix.appendCodePoint(points[index + 1])
                prefix.appendCodePoint(points[index + 2])
                hasKinzi = true
                index += 3
                continue
            }

            when {
                MyanmarUnicodeData.isMedial(current) -> medials.add(current)
                current == MyanmarUnicodeData.VOWEL_E -> vowelE.add(current)
                MyanmarUnicodeData.isVowelOrToneMark(current) ->
                    vowelAndToneMarks.add(current)
                else -> body.appendCodePoint(current)
            }
            index++
        }

        medials.sortBy(::medialOrder)
        vowelAndToneMarks.sortBy(::vowelAndToneOrder)

        val result = StringBuilder(input.length)
            .append(prefix)
            .append(body)
        medials.forEach(result::appendCodePoint)
        vowelE.forEach(result::appendCodePoint)
        vowelAndToneMarks.forEach(result::appendCodePoint)
        return result.toString()
    }

    private fun medialOrder(codePoint: Int): Int = when (codePoint) {
        MyanmarUnicodeData.MEDIAL_YA -> 0
        MyanmarUnicodeData.MEDIAL_RA -> 1
        MyanmarUnicodeData.MEDIAL_WA -> 2
        MyanmarUnicodeData.MEDIAL_HA -> 3
        else -> 4
    }

    private fun vowelAndToneOrder(codePoint: Int): Int = when (codePoint) {
        0x102B -> 0
        0x102C -> 1
        0x102D -> 2
        0x102E -> 3
        0x102F -> 4
        0x1030 -> 5
        0x1032 -> 6
        0x1036 -> 7
        0x1037 -> 8
        0x1038 -> 9
        MyanmarUnicodeData.ASAT -> 10
        else -> 11
    }
}
