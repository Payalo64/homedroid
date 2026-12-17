package dev.homedroid

/**
 * Base64 (RFC 4648) for every Android version: java.util.Base64 only exists from Android 8, and
 * android.util.Base64 isn't available to the JVM unit tests. Behaves like the java.util codecs
 * it replaces: [decode] rejects anything outside the alphabet, [decodeMime] skips it.
 */
object B64 {
    private const val ALPHABET = "ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz0123456789+/"
    private val VALUES = IntArray(128) { -1 }.also { v -> ALPHABET.forEachIndexed { i, c -> v[c.code] = i } }

    /** Standard alphabet, with '=' padding unless [pad] is false. */
    fun encode(bytes: ByteArray, pad: Boolean = true): String {
        val out = StringBuilder((bytes.size + 2) / 3 * 4)
        var i = 0
        while (i + 3 <= bytes.size) {
            val n = (bytes[i].toInt() and 0xff shl 16) or (bytes[i + 1].toInt() and 0xff shl 8) or (bytes[i + 2].toInt() and 0xff)
            out.append(ALPHABET[n ushr 18]).append(ALPHABET[n ushr 12 and 63]).append(ALPHABET[n ushr 6 and 63]).append(ALPHABET[n and 63])
            i += 3
        }
        when (bytes.size - i) {
            1 -> {
                val n = bytes[i].toInt() and 0xff shl 16
                out.append(ALPHABET[n ushr 18]).append(ALPHABET[n ushr 12 and 63])
                if (pad) out.append("==")
            }
            2 -> {
                val n = (bytes[i].toInt() and 0xff shl 16) or (bytes[i + 1].toInt() and 0xff shl 8)
                out.append(ALPHABET[n ushr 18]).append(ALPHABET[n ushr 12 and 63]).append(ALPHABET[n ushr 6 and 63])
                if (pad) out.append('=')
            }
        }
        return out.toString()
    }

    /**
     * Strict decoding of the standard alphabet. Padding is optional, but if present it must be
     * correct; any other character throws [IllegalArgumentException], as java.util.Base64 does.
     */
    fun decode(text: String): ByteArray {
        var end = text.length
        var padding = 0
        while (end > 0 && text[end - 1] == '=') { end--; padding++ }
        val rest = end % 4
        require(padding <= 2 && rest != 1) { "Invalid base64 length" }
        if (padding > 0) require((end + padding) % 4 == 0 && padding == (4 - rest) % 4) { "Invalid base64 padding" }
        val out = ByteArray(end / 4 * 3 + when (rest) { 2 -> 1; 3 -> 2; else -> 0 })
        var o = 0
        var acc = 0
        var bits = 0
        for (i in 0 until end) {
            val c = text[i].code
            val v = if (c < 128) VALUES[c] else -1
            require(v >= 0) { "Illegal base64 character ${text[i]}" }
            acc = acc shl 6 or v
            bits += 6
            if (bits >= 8) {
                bits -= 8
                out[o++] = (acc ushr bits and 0xff).toByte()
            }
        }
        return out
    }

    /** Lenient decoding for mail (MIME): characters outside the alphabet, such as line breaks, are ignored. */
    fun decodeMime(text: String): ByteArray {
        val clean = StringBuilder(text.length)
        for (ch in text) {
            if (ch == '=') break
            if (ch.code < 128 && VALUES[ch.code] >= 0) clean.append(ch)
        }
        // A trailing lone character carries no full byte; java.util's MIME decoder drops it too.
        if (clean.length % 4 == 1) clean.setLength(clean.length - 1)
        return decode(clean.toString())
    }
}
