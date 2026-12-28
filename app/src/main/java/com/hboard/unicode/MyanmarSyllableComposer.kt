package com.hboard.unicode

/**
 * Buffers composing text without reordering it during live input. Canonical
 * ordering is applied only when the composition is committed.
 */
class MyanmarSyllableComposer(
    private val normalizer: MyanmarUnicodeNormalizer = MyanmarUnicodeNormalizer()
) {
    sealed interface Event {
        data class SetComposing(val text: String) : Event
        data class Commit(val text: String) : Event
    }

    private val buffer = StringBuilder()

    fun composingText(): String = buffer.toString()

    fun type(text: String): List<Event> {
        if (text.isEmpty()) return emptyList()
        val events = ArrayList<Event>()
        text.codePoints().forEach { codePoint ->
            val value = String(Character.toChars(codePoint))
            if (isBoundary(codePoint)) {
                finish().forEach(events::add)
                events.add(Event.Commit(value))
            } else {
                buffer.append(value)
                events.add(Event.SetComposing(buffer.toString()))
            }
        }
        return events
    }

    /** Removes one Unicode code point from the active composing buffer. */
    fun backspace(): String? {
        if (buffer.isEmpty()) return null
        val start = buffer.offsetByCodePoints(buffer.length, -1)
        buffer.delete(start, buffer.length)
        return buffer.toString()
    }

    fun finish(): List<Event> {
        if (buffer.isEmpty()) return emptyList()
        val committed = normalizer.normalizeSyllable(buffer.toString())
        buffer.setLength(0)
        return listOf(Event.Commit(committed))
    }

    fun reset() {
        buffer.setLength(0)
    }

    private fun isBoundary(codePoint: Int): Boolean {
        if (Character.isWhitespace(codePoint)) return true
        if (codePoint == 0x104A || codePoint == 0x104B) return true
        return when (Character.getType(codePoint)) {
            Character.CONNECTOR_PUNCTUATION.toInt(),
            Character.DASH_PUNCTUATION.toInt(),
            Character.START_PUNCTUATION.toInt(),
            Character.END_PUNCTUATION.toInt(),
            Character.INITIAL_QUOTE_PUNCTUATION.toInt(),
            Character.FINAL_QUOTE_PUNCTUATION.toInt(),
            Character.OTHER_PUNCTUATION.toInt() -> true
            else -> codePoint in 0x21..0x2F ||
                codePoint in 0x3A..0x40 ||
                codePoint in 0x5B..0x60 ||
                codePoint in 0x7B..0x7E
        }
    }
}
