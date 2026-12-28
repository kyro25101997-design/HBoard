package com.hboard.engine.myanmar

/** Explicit opt-in boundary for a maintained, verified converter adapter. */
interface ZawgyiConverter {
    data class Result(val text: String, val converted: Boolean, val warning: String? = null)
    fun toUnicode(input: String): Result
}

/** Advisory only: ambiguous content must never be silently converted. */
fun interface ZawgyiDetector { fun isLikelyZawgyi(input: String): Boolean }

object MyanmarTextImport {
    fun importText(input: String, convertLegacy: Boolean = false,
                   detector: ZawgyiDetector? = null,
                   converter: ZawgyiConverter? = null): ZawgyiConverter.Result {
        if (!convertLegacy) return ZawgyiConverter.Result(input, false, "Legacy conversion disabled")
        if (detector == null || converter == null)
            return ZawgyiConverter.Result(input, false, "Verified detector and converter adapter required")
        if (!detector.isLikelyZawgyi(input))
            return ZawgyiConverter.Result(UnicodeNormalizer.normalize(input), false, "No confident Zawgyi signal; input preserved")
        val converted = converter.toUnicode(input)
        return converted.copy(text = UnicodeNormalizer.normalize(converted.text))
    }
}
