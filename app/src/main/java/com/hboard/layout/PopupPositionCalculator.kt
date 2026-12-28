package com.hboard.layout

/** Screen-space rectangle used to keep long-press popups inside the visible IME window. */
data class PopupRect(val left: Int, val top: Int, val right: Int, val bottom: Int) {
    val width: Int get() = (right - left).coerceAtLeast(0)
    val height: Int get() = (bottom - top).coerceAtLeast(0)
}

data class PopupPoint(val x: Int, val y: Int)

object PopupPositionCalculator {
    /**
     * Centers the popup over the key. It prefers above-key placement, falls below
     * only when there is insufficient room, and clamps both axes to visible bounds.
     */
    fun calculate(
        keyX: Int,
        keyY: Int,
        keyWidth: Int,
        keyHeight: Int,
        popupWidth: Int,
        popupHeight: Int,
        visibleFrame: PopupRect,
        margin: Int
    ): PopupPoint {
        val safeWidth = popupWidth.coerceAtMost(visibleFrame.width)
        val safeHeight = popupHeight.coerceAtMost(visibleFrame.height)
        val desiredX = keyX + keyWidth / 2 - safeWidth / 2
        val maxX = (visibleFrame.right - safeWidth).coerceAtLeast(visibleFrame.left)
        val x = desiredX.coerceIn(visibleFrame.left, maxX)

        val aboveY = keyY - safeHeight - margin
        val belowY = keyY + keyHeight + margin
        val desiredY = if (aboveY >= visibleFrame.top) aboveY else belowY
        val maxY = (visibleFrame.bottom - safeHeight).coerceAtLeast(visibleFrame.top)
        val y = desiredY.coerceIn(visibleFrame.top, maxY)
        return PopupPoint(x, y)
    }
}
