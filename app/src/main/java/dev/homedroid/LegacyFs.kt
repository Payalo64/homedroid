package dev.homedroid

import android.system.Os
import android.system.OsConstants

/**
 * [FileLinks.Ops] for Android 7.0/7.1, where desugared java.nio.file cannot create symlinks or
 * touch permission bits. android.system.Os has had symlink, readlink, lstat and chmod since
 * Android 5, and they behave exactly like the java.nio versions they replace.
 */
object LegacyFs : FileLinks.Ops {
    override fun symlink(target: String, link: String) = Os.symlink(target, link)

    override fun readlink(path: String): String {
        val st = Os.lstat(path)
        if (!OsConstants.S_ISLNK(st.st_mode)) throw java.io.IOException("not a symlink: $path")
        return Os.readlink(path)
    }

    override fun mode(path: String): Int = try { Os.lstat(path).st_mode and 0x1ff } catch (_: Exception) { -1 }

    override fun chmod(path: String, mode: Int) = Os.chmod(path, mode and 0x1ff)
}
