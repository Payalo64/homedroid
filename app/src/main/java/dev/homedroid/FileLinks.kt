package dev.homedroid

import java.nio.file.Files
import java.nio.file.LinkOption
import java.nio.file.Paths
import java.nio.file.attribute.PosixFilePermission

/**
 * Symlink and POSIX permission-bit operations.
 *
 * java.nio.file implements them on Android 8+ and on the JVM (unit tests). On Android 7.0/7.1
 * java.nio.file is backported by library desugaring, which cannot create symlinks or read and
 * write permission bits (it throws or returns null), so there [LegacyFs] does them with
 * android.system.Os. Everything else in java.nio.file, including Files.isSymbolicLink and
 * NOFOLLOW_LINKS checks, works under desugaring and keeps using it directly.
 */
object FileLinks {
    interface Ops {
        /** Creates the symlink [link] pointing to [target]. */
        fun symlink(target: String, link: String)

        /** The target [path] points to; throws if it is not a symlink. */
        fun readlink(path: String): String

        /** Permission bits (0..0777) of [path] itself, not following a final symlink; -1 if unknown. */
        fun mode(path: String): Int

        /** Sets the permission bits (0..0777) of [path]. */
        fun chmod(path: String, mode: Int)
    }

    /** The java.nio.file implementation: Android 8+ and the JVM. */
    object Nio : Ops {
        override fun symlink(target: String, link: String) {
            Files.createSymbolicLink(Paths.get(link), Paths.get(target))
        }

        override fun readlink(path: String): String = Files.readSymbolicLink(Paths.get(path)).toString()

        override fun mode(path: String): Int = try {
            Files.getPosixFilePermissions(Paths.get(path), LinkOption.NOFOLLOW_LINKS).sumOf { bit(it) }
        } catch (_: Exception) { -1 }

        override fun chmod(path: String, mode: Int) {
            Files.setPosixFilePermissions(Paths.get(path), PosixFilePermission.values().filter { mode and bit(it) != 0 }.toSet())
        }

        /** OWNER_READ is 0400 down to OTHERS_EXECUTE 0001, in the enum's declaration order. */
        private fun bit(p: PosixFilePermission) = 1 shl (8 - p.ordinal)
    }

    /** Android's SDK level, or 0 on the JVM, read without linking against Android classes. */
    private val sdk: Int = try {
        Class.forName("android.os.Build\$VERSION").getField("SDK_INT").getInt(null)
    } catch (_: Throwable) { 0 }

    /** True on Android 7.0/7.1, where java.nio.file is desugared. */
    val legacy: Boolean get() = sdk in 1..25

    @Volatile
    var ops: Ops = if (legacy) LegacyFs else Nio
}
