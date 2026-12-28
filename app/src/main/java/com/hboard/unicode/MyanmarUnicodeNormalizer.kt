package com.hboard.unicode

/**
 * Orders Myanmar combining marks inside each base/subjoined-consonant cluster.
 * A boundary is kept between successive base consonants, so marks from one
 * syllable can never drift to the end of an entire word or sentence.
 */
class MyanmarUnicodeNormalizer {
    fun normalizeSyllable(input: String): String {
        if (input.isEmpty()) return input
        val points = input.codePoints().toArray()
        val output = StringBuilder(input.length)
        val cluster = ArrayList<Int>()
        val pending = ArrayList<Int>()
        var hasBase = false
        var expectsSubjoined = false
        var pendingKinzi = false

        fun flushCluster() {
            if (cluster.isEmpty()) return
            val prefix = ArrayList<Int>()
            val bases = ArrayList<Int>()
            val medials = ArrayList<Int>()
            val vowelE = ArrayList<Int>()
            val vowels = ArrayList<Int>()
            cluster.forEach { cp ->
                when {
                    cp == MyanmarUnicodeData.VIRAMA -> bases.add(cp)
                    MyanmarUnicodeData.isMedial(cp) -> medials.add(cp)
                    cp == MyanmarUnicodeData.VOWEL_E -> vowelE.add(cp)
                    MyanmarUnicodeData.isVowelOrToneMark(cp) -> vowels.add(cp)
                    else -> bases.add(cp)
                }
            }
            medials.sortBy(::medialOrder)
            vowels.sortBy(::vowelAndToneOrder)
            if (pendingKinzi) {
                prefix.add(MyanmarUnicodeData.KINZI_NGA)
                prefix.add(MyanmarUnicodeData.ASAT)
                prefix.add(MyanmarUnicodeData.VIRAMA)
                pendingKinzi = false
            }
            prefix.forEach(output::appendCodePoint)
            bases.forEach(output::appendCodePoint)
            medials.forEach(output::appendCodePoint)
            vowelE.forEach(output::appendCodePoint)
            vowels.forEach(output::appendCodePoint)
            cluster.clear()
            hasBase = false
            expectsSubjoined = false
        }

        var i = 0
        while (i < points.size) {
            val cp = points[i]
            if (cp == MyanmarUnicodeData.KINZI_NGA &&
                i + 2 < points.size &&
                points[i + 1] == MyanmarUnicodeData.ASAT &&
                points[i + 2] == MyanmarUnicodeData.VIRAMA
            ) {
                pendingKinzi = true
                i += 3
                continue
            }

            when {
                isBase(cp) -> {
                    if (hasBase && !expectsSubjoined) flushCluster()
                    if (pending.isNotEmpty()) {
                        cluster.addAll(pending)
                        pending.clear()
                    }
                    cluster.add(cp)
                    hasBase = true
                    expectsSubjoined = false
                }
                isCombining(cp) -> {
                    if (cluster.isEmpty()) pending.add(cp) else cluster.add(cp)
                    if (cp == MyanmarUnicodeData.VIRAMA) expectsSubjoined = true
                }
                else -> {
                    flushCluster()
                    if (pending.isNotEmpty()) {
                        pending.forEach(output::appendCodePoint)
                        pending.clear()
                    }
                    output.appendCodePoint(cp)
                }
            }
            i++
        }
        flushCluster()
        if (pendingKinzi) {
            output.appendCodePoint(MyanmarUnicodeData.KINZI_NGA)
            output.appendCodePoint(MyanmarUnicodeData.ASAT)
            output.appendCodePoint(MyanmarUnicodeData.VIRAMA)
        }
        pending.forEach(output::appendCodePoint)
        return output.toString()
    }

    private fun isBase(cp: Int): Boolean =
        cp in 0x1000..0x1021 || cp in 0x1023..0x1029 ||
            cp == 0x102A || cp == 0x103F ||
            cp in 0xAA60..0xAA76 || cp in 0xA9E0..0xA9EF

    private fun isCombining(cp: Int): Boolean =
        MyanmarUnicodeData.isMedial(cp) || cp == MyanmarUnicodeData.VOWEL_E ||
            MyanmarUnicodeData.isVowelOrToneMark(cp) || cp == MyanmarUnicodeData.VIRAMA

    private fun medialOrder(cp: Int): Int = when (cp) {
        MyanmarUnicodeData.MEDIAL_YA -> 0
        MyanmarUnicodeData.MEDIAL_RA -> 1
        MyanmarUnicodeData.MEDIAL_WA -> 2
        MyanmarUnicodeData.MEDIAL_HA -> 3
        else -> 4
    }

    private fun vowelAndToneOrder(cp: Int): Int = when (cp) {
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
