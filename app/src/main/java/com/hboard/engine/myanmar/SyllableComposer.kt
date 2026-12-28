package com.hboard.engine.myanmar

/** Raw Unicode buffer; normalization is deferred until commit/flush. */
class SyllableComposer {
    private val buffer = StringBuilder()
    val composing: String get() = buffer.toString()
    fun append(text: String): String { buffer.append(text); return buffer.toString() }
    fun replace(text: String) { buffer.setLength(0); buffer.append(text) }
    fun flush(): String {
        val result = UnicodeNormalizer.normalize(buffer.toString())
        buffer.setLength(0)
        return result
    }
    fun clear() = buffer.setLength(0)
    /** Delete one Myanmar syllable cluster or one non-Myanmar code point. */
    fun deleteClusterOrChar(): String {
        if (buffer.isEmpty()) return ""
        var start = buffer.length - 1
        if (Character.isLowSurrogate(buffer[start]) && start > 0 &&
            Character.isHighSurrogate(buffer[start - 1])) start--
        val last = buffer.codePointAt(start)
        if (isMark(last) || last == 0x1039 || last == 0x103A) {
            while (start > 0) {
                val cp = buffer.codePointBefore(start)
                if (!isMark(cp) && cp != 0x1039 && cp != 0x103A) break
                start -= Character.charCount(cp)
            }
            if (start > 0) {
                val base = buffer.codePointBefore(start)
                if (isBase(base)) start -= Character.charCount(base)
                while (start > 0 && buffer.codePointBefore(start) == 0x1039) {
                    start--
                    if (start > 0 && buffer.codePointBefore(start) in 0x1000..0x1021) start--
                }
            }
        } else start -= Character.charCount(last)
        buffer.delete(start, buffer.length)
        return buffer.toString()
    }
    private fun isBase(cp: Int) = cp in 0x1000..0x1021 || cp in 0x1023..0x102A
    private fun isMark(cp: Int) = cp in 0x102B..0x103E || cp in 0x1056..0x1059
}
