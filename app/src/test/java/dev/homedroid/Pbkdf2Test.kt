package dev.homedroid

import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Test
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.PBEKeySpec

/** Pbkdf2 must produce the same bytes as the provider it replaces, so saved PINs and passwords keep working. */
class Pbkdf2Test {
    private fun provider(password: String, salt: ByteArray, iterations: Int, bits: Int = 256) =
        SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(PBEKeySpec(password.toCharArray(), salt, iterations, bits)).encoded

    @Test fun matchesTheProvider() {
        for ((password, iterations) in listOf("1234" to 1, "84629173" to 1000, "correct horse battery staple" to 3, "пароль-з-юнікодом ✓" to 50)) {
            val salt = password.reversed().toByteArray()
            assertArrayEquals(password, provider(password, salt, iterations), Pbkdf2.sha256(password, salt, iterations))
        }
    }

    @Test fun longerOutputsUseMoreBlocks() {
        val salt = "salt".toByteArray()
        assertArrayEquals(provider("password", salt, 2, 640), Pbkdf2.sha256("password", salt, 2, 80))
    }

    @Test fun rfc7914Vector() {
        // RFC 7914 section 11: PBKDF2-HMAC-SHA256("passwd", "salt", 1, 64).
        val hex = Pbkdf2.sha256("passwd", "salt".toByteArray(), 1, 64).joinToString("") { "%02x".format(it) }
        assertEquals("55ac046e56e3089fec1691c22544b605f94185216dde0465e68b9d57c20dacbc" +
            "49ca9cccf179b645991664b39d77ef317c71b845b1e30bd509112041d3a19783", hex)
    }
}
