package dev.homedroid

/**
 * Whether this is Android 7.0/7.1 (API 24/25), read without linking against Android classes so
 * it also works in JVM unit tests, where the Android stubs report SDK_INT 0 and the JVM's own
 * java.lang.Process and java.nio.file are complete.
 */
object LegacyAndroid {
    val sdk: Int = try {
        Class.forName("android.os.Build\$VERSION").getField("SDK_INT").getInt(null)
    } catch (_: Throwable) { 0 }

    val active: Boolean get() = sdk in 1..25
}
