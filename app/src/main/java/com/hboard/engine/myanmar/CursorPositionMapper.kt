package com.hboard.engine.myanmar

/** Maps selection offsets through normalization without applying a global length delta. */
object CursorPositionMapper {
    data class Selection(val start: Int, val end: Int)

    fun map(before: String, selectionStart: Int, selectionEnd: Int): Selection {
        val start = selectionStart.coerceIn(0, before.length)
        val end = selectionEnd.coerceIn(0, before.length)
        return Selection(
            UnicodeNormalizer.normalize(before.substring(0, start)).length,
            UnicodeNormalizer.normalize(before.substring(0, end)).length
        )
    }
}
