package dev.homedroid

import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Test
import java.util.Base64
import kotlin.random.Random

/** B64 must behave like java.util.Base64, which it replaces on Android 7. */
class B64Test {
    @Test fun encodingMatchesJavaUtil() {
        val r = Random(7)
        for (size in 0..70) {
            val bytes = r.nextBytes(size)
            assertEquals(Base64.getEncoder().encodeToString(bytes), B64.encode(bytes))
            assertEquals(Base64.getEncoder().withoutPadding().encodeToString(bytes), B64.encode(bytes, pad = false))
            assertArrayEquals(bytes, B64.decode(Base64.getEncoder().encodeToString(bytes)))
            assertArrayEquals(bytes, B64.decode(Base64.getEncoder().withoutPadding().encodeToString(bytes)))
        }
    }

    @Test fun rfc4648Vectors() {
        val vectors = mapOf("" to "", "f" to "Zg==", "fo" to "Zm8=", "foo" to "Zm9v", "foob" to "Zm9vYg==", "fooba" to "Zm9vYmE=", "foobar" to "Zm9vYmFy")
        for ((plain, encoded) in vectors) {
            assertEquals(encoded, B64.encode(plain.toByteArray()))
            assertEquals(plain, String(B64.decode(encoded)))
        }
    }

    @Test fun strictDecodingRejectsWhatJavaUtilRejects() {
        for (bad in listOf("Zm9v!", "Z", "Zm9vY", "Zg===", "Zm8==", "Zm 9v", "Zm9v\n", "=Zm9", "Zg=x")) {
            val javaRejects = runCatching { Base64.getDecoder().decode(bad) }.isFailure
            val oursRejects = runCatching { B64.decode(bad) }.isFailure
            assertEquals("\"$bad\"", javaRejects, oursRejects)
        }
    }

    @Test fun mimeDecodingSkipsLineBreaksLikeJavaUtil() {
        val r = Random(11)
        val bytes = r.nextBytes(200)
        val mime = Base64.getMimeEncoder().encodeToString(bytes)
        assertArrayEquals(Base64.getMimeDecoder().decode(mime), B64.decodeMime(mime))
        assertArrayEquals(bytes, B64.decodeMime(mime))
        assertArrayEquals(Base64.getMimeDecoder().decode("SGVs\r\nbG8*"), B64.decodeMime("SGVs\r\nbG8*"))
    }
}
