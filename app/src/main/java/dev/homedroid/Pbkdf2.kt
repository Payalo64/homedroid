package dev.homedroid

import javax.crypto.Mac
import javax.crypto.spec.SecretKeySpec

/**
 * PBKDF2-HMAC-SHA256 (RFC 8018). The provider algorithm "PBKDF2WithHmacSHA256" only exists from
 * Android 8; HmacSHA256 exists on every version. The password is encoded as UTF-8, as the
 * provider does, so hashes are byte-for-byte the same as those saved by earlier versions.
 */
object Pbkdf2 {
    fun sha256(password: String, salt: ByteArray, iterations: Int, bytes: Int = 32): ByteArray {
        require(iterations > 0 && bytes > 0) { "Iterations and length must be positive" }
        val mac = Mac.getInstance("HmacSHA256")
        val key = password.toByteArray(Charsets.UTF_8)
        // An empty key is not allowed by SecretKeySpec; HMAC treats it like a single zero byte block.
        mac.init(SecretKeySpec(if (key.isEmpty()) ByteArray(1) else key, "HmacSHA256"))
        val hLen = mac.macLength
        val out = ByteArray(bytes)
        var block = 1
        var offset = 0
        while (offset < bytes) {
            mac.update(salt)
            mac.update(byteArrayOf((block ushr 24).toByte(), (block ushr 16).toByte(), (block ushr 8).toByte(), block.toByte()))
            var u = mac.doFinal()
            val t = u.copyOf()
            for (i in 1 until iterations) {
                u = mac.doFinal(u)
                for (j in t.indices) t[j] = (t[j].toInt() xor u[j].toInt()).toByte()
            }
            val n = minOf(hLen, bytes - offset)
            System.arraycopy(t, 0, out, offset, n)
            offset += n
            block++
        }
        return out
    }
}
