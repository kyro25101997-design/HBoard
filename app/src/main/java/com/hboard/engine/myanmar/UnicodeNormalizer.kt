package com.hboard.engine.myanmar

import java.text.Normalizer

/** Deterministic Myanmar Unicode ordering; spelling correctness is a separate layer. */
object UnicodeNormalizer {
    private val medialOrder = listOf('\u103B', '\u103C', '\u103D', '\u103E')
    private val vowelOrder = listOf('\u1031', '\u102C', '\u102B', '\u102D', '\u102E', '\u102F', '\u1030', '\u1032', '\u1036')
    private val toneOrder = listOf('\u1037', '\u1038')

    fun normalize(input: String): String {
        if (input.isEmpty()) return input
        val value = Normalizer.normalize(input, Normalizer.Form.NFC)
        val out = StringBuilder(value.length)
        var i = 0
        while (i < value.length) {
            val ch = value[i]
            if (!isMyanmarBase(ch) && !isMyanmarMark(ch)) { out.append(ch); i++; continue }
            val start = i
            var previous = '\u0000'
            while (i < value.length) {
                val c = value[i]
                if (isMyanmarBase(c) && i > start && previous != '\u1039') break
                if (!isMyanmarBase(c) && !isMyanmarMark(c) && c != '\u200C' && c != '\u200D') break
                previous = c
                i++
            }
            out.append(normalizeCluster(value.substring(start, i)))
        }
        return out.toString()
    }

    private fun normalizeCluster(cluster: String): String {
        if (cluster.contains('\u200C') || cluster.contains('\u200D')) return deduplicate(cluster)
        var source = deduplicate(cluster)
        val kinzi = "\u1004\u103A\u1039"
        val prefix = if (source.startsWith(kinzi) && source.length > kinzi.length) {
            source = source.substring(kinzi.length); kinzi
        } else ""
        if (source.isEmpty() || !isMyanmarBase(source[0])) return prefix + source

        val base = source[0]
        val medials = StringBuilder(); val stacks = StringBuilder()
        val asat = StringBuilder(); val vowels = StringBuilder()
        val tones = StringBuilder(); val unknown = StringBuilder()
        var p = 1
        while (p < source.length) {
            val c = source[p]
            when {
                c in medialOrder -> { medials.append(c); p++ }
                c == '\u1039' && p + 1 < source.length && isConsonant(source[p + 1]) -> {
                    stacks.append('\u1039').append(source[p + 1]); p += 2
                    if (p < source.length && source[p] == '\u103A') { stacks.append('\u103A'); p++ }
                }
                c == '\u103A' -> { asat.append(c); p++ }
                c in vowelOrder -> { vowels.append(c); p++ }
                c == '\u1037' || c == '\u1038' -> { tones.append(c); p++ }
                else -> { unknown.append(c); p++ }
            }
        }
        fun sorted(value: StringBuilder, order: List<Char>) =
            order.joinToString("") { mark -> mark.toString().repeat(value.count { it == mark }) }
        return prefix + base + sorted(medials, medialOrder) + stacks + asat +
            sorted(vowels, vowelOrder) + sorted(tones, toneOrder) + unknown
    }

    private fun deduplicate(value: String): String {
        val out = StringBuilder(value.length); var previous = '\u0000'
        for (c in value) {
            val mark = isMyanmarMark(c)
            if (!(mark && c == previous)) out.append(c)
            previous = c
        }
        return out.toString()
    }
    private fun isConsonant(c: Char) = c in '\u1000'..'\u1021'
    private fun isMyanmarBase(c: Char) = isConsonant(c) || c in '\u1023'..'\u102A'
    private fun isMyanmarMark(c: Char) = c in '\u102B'..'\u103E' || c in '\u1056'..'\u1059' || c == '\u1039'
}
