package com.hboard.theme

import android.graphics.Color

enum class KeyboardTheme(
    val id: String,
    val bgColor: Int,
    val keyNormalColor: Int,
    val keyPressedColor: Int,
    val keySpecialColor: Int,
    val keySpecialPressedColor: Int,
    val keyShadowColor: Int,
    val keyBorderColor: Int,
    val textColor: Int,
    val isGlass: Boolean = false
) {
    IOS_LIGHT("ios_light", Color.parseColor("#D1D3D9"), Color.parseColor("#FFFFFF"),
        Color.parseColor("#ACB3BF"), Color.parseColor("#ACB3BF"), Color.parseColor("#FFFFFF"),
        Color.parseColor("#898A8D"), Color.TRANSPARENT, Color.parseColor("#000000")),
    IOS_DARK("ios_dark", Color.parseColor("#1B1B1B"), Color.parseColor("#4A4A4C"),
        Color.parseColor("#6E6E70"), Color.parseColor("#2C2C2E"), Color.parseColor("#4A4A4C"),
        Color.parseColor("#121212"), Color.TRANSPARENT, Color.parseColor("#FFFFFF")),
    LIQUID_GLASS("liquid_glass", Color.parseColor("#CC141A26"), Color.parseColor("#38FFFFFF"),
        Color.parseColor("#66FFFFFF"), Color.parseColor("#1F94A3B8"), Color.parseColor("#4D94A3B8"),
        Color.parseColor("#40000000"), Color.parseColor("#59FFFFFF"), Color.parseColor("#FFFFFF"), true);

    fun next(): KeyboardTheme = entries[(ordinal + 1) % entries.size]

    companion object {
        fun fromId(id: String?): KeyboardTheme =
            entries.firstOrNull { it.id == id } ?: IOS_LIGHT
    }
}