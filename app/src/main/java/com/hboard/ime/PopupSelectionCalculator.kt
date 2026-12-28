package com.hboard.ime

/** Maps a screen-space finger position to a popup item, accounting for horizontal scrolling. */
object PopupSelectionCalculator {
    fun indexAt(
        rawX: Float,
        scrollLeftOnScreen: Int,
        scrollX: Int,
        itemWidth: Int,
        itemCount: Int
    ): Int {
        if (itemWidth <= 0 || itemCount <= 0) return -1
        val contentX = rawX - scrollLeftOnScreen + scrollX
        if (contentX < 0f) return -1
        val index = (contentX / itemWidth).toInt()
        return index.takeIf { it in 0 until itemCount } ?: -1
    }
}
