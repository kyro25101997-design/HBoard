package com.hboard.engine.myanmar

import com.google.myanmartools.TransliterateU2Z
import com.google.myanmartools.TransliterateZ2U
import com.google.myanmartools.ZawgyiDetector as GoogleZawgyiDetector

/** Explicit opt-in boundary for verified conversion implementations. */
interface ZawgyiConverter {
    data class Result(val text: String, val converted: Boolean, val warning: String? = null)
    fun toUnicode(input: String): Result
    fun toZawgyi(input: String): Result =
        Result(input, false, "Reverse conversion is not provided by this adapter")
}

/** Advisory only: ambiguous content must never be silently converted. */
fun interface ZawgyiDetector { fun isLikelyZawgyi(input: String): Boolean }

/**
 * Google Myanmar Tools adapter. Detector uses its bundled Markov model;
 * conversion uses its CLDR-derived transliteration rules.
 */
class GoogleMyanmarToolsAdapter(
    private val minimumZawgyiProbability: Double = 0.90
) : ZawgyiDetector, ZawgyiConverter {
    private val detector by lazy(LazyThreadSafetyMode.SYNCHRONIZED) { GoogleZawgyiDetector() }
    private val z2u by lazy(LazyThreadSafetyMode.SYNCHRONIZED) { TransliterateZ2U("HBoard Zawgyi to Unicode") }
    private val u2z by lazy(LazyThreadSafetyMode.SYNCHRONIZED) { TransliterateU2Z("HBoard Unicode to Zawgyi") }

    fun probability(input: String): Double = detector.getZawgyiProbability(input)

    override fun isLikelyZawgyi(input: String): Boolean {
        val probability = probability(input)
        return probability.isFinite() && probability >= minimumZawgyiProbability
    }

    override fun toUnicode(input: String): ZawgyiConverter.Result {
        val probability = probability(input)
        if (!probability.isFinite() || probability < minimumZawgyiProbability) {
            return ZawgyiConverter.Result(input, false, "Zawgyi confidence below configured threshold")
        }
        return ZawgyiConverter.Result(z2u.convert(input), true)
    }

    override fun toZawgyi(input: String): ZawgyiConverter.Result =
        ZawgyiConverter.Result(u2z.convert(input), true)
}

object MyanmarTextImport {
    /** Legacy conversion is opt-in and intended for explicit paste/import actions only. */
    fun importText(
        input: String,
        convertLegacy: Boolean = false,
        detector: ZawgyiDetector? = null,
        converter: ZawgyiConverter? = null
    ): ZawgyiConverter.Result {
        if (!convertLegacy) return ZawgyiConverter.Result(input, false, "Legacy conversion disabled")
        if (detector == null || converter == null) {
            return ZawgyiConverter.Result(input, false, "Verified detector and converter adapter required")
        }
        if (!detector.isLikelyZawgyi(input)) {
            return ZawgyiConverter.Result(UnicodeNormalizer.normalize(input), false, "No confident Zawgyi signal; input preserved")
        }
        val converted = converter.toUnicode(input)
        return converted.copy(text = UnicodeNormalizer.normalize(converted.text))
    }
}
