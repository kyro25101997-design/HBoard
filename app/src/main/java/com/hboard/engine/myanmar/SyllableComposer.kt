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

    /** Deletes one full Myanmar cluster (including virama stacks) or one code point. */
    fun deleteClusterOrChar(): String {
        if (buffer.isEmpty()) return ""
        var start = buffer.length
        var cp = buffer.codePointBefore(start)
        if (!isMyanmarBase(cp) && !isMark(cp) && cp != 0x1039 && cp != 0x103A) {
            buffer.delete(start - Character.charCount(cp), start)
            return buffer.toString()
        }
        while (start > 0) {
            cp = buffer.codePointBefore(start)
            if (!isMark(cp) && cp != 0x1039 && cp != 0x103A) break
            start -= Character.charCount(cp)
        }
        if (start > 0) {
            cp = buffer.codePointBefore(start)
            if (isMyanmarBase(cp)) start -= Character.charCount(cp)
            while (start > 0 && buffer.codePointBefore(start) == 0x1039) {
                start -= Character.charCount(0x1039)
                if (start > 0) {
                    val stacked = buffer.codePointBefore(start)
                    if (stacked in 0x1000..0x1021) start -= Character.charCount(stacked)
                }
            }
            // Include leading kinzi if this cluster begins with NGA + ASAT + VIRAMA.
            // The trailing virama has already been included in the deletion range;
            // include the preceding NGA + ASAT that form kinzi as well.
            if (start >= 2 && buffer.substring(start - 2, start) == "\u1004\u103A") start -= 2
        }
        buffer.delete(start, buffer.length)
        return buffer.toString()
    }
    private fun isMyanmarBase(cp: Int) = cp in 0x1000..0x1021 || cp in 0x1023..0x102A
    private fun isMark(cp: Int) = cp in 0x102B..0x103E || cp in 0x1056..0x1059
}
