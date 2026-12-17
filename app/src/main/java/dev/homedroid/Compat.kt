package dev.homedroid

import android.annotation.SuppressLint
import android.annotation.TargetApi
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.content.Intent
import android.os.Build
import android.system.Os
import android.system.OsConstants
import java.util.concurrent.TimeUnit

/**
 * Android 7.0/7.1 (API 24/25) shims for the few platform calls that only exist from Android 8.
 * Each one uses the Android 8+ call when it exists and the closest older equivalent otherwise,
 * so behaviour on Android 8 and newer is unchanged.
 */
object Compat {
    /**
     * Starts a service that promotes itself with startForeground. Android 8+ requires
     * startForegroundService from the background; Android 7 has no background start limits, so a
     * plain startService does the same there.
     */
    fun startForegroundService(ctx: Context, intent: Intent) {
        if (Build.VERSION.SDK_INT >= 26) ctx.startForegroundService(intent) else ctx.startService(intent)
    }

    /**
     * Creates the notification channel on Android 8+ (channels don't exist before) and returns a
     * builder posting to it. Below Android 8 the channel's importance becomes the notification's
     * priority, and a quiet channel's notifications make no sound or vibration.
     */
    fun notification(
        ctx: Context,
        channel: String,
        name: String,
        importance: Int,
        quiet: Boolean = false,
        description: String? = null,
    ): Notification.Builder {
        val nm = ctx.getSystemService(NotificationManager::class.java)
        if (Build.VERSION.SDK_INT >= 26) {
            nm?.let { Api26.createChannel(it, channel, name, importance, quiet, description) }
            return Notification.Builder(ctx, channel)
        }
        return legacyBuilder(ctx, importance, quiet)
    }

    @Suppress("DEPRECATION")
    private fun legacyBuilder(ctx: Context, importance: Int, quiet: Boolean): Notification.Builder {
        val builder = Notification.Builder(ctx).setPriority(
            when {
                importance >= NotificationManager.IMPORTANCE_HIGH -> Notification.PRIORITY_HIGH
                importance <= NotificationManager.IMPORTANCE_LOW -> Notification.PRIORITY_LOW
                else -> Notification.PRIORITY_DEFAULT
            }
        )
        // A high-priority notification only pops up (heads-up) on Android 7 if it also makes a sound or vibrates.
        if (!quiet && importance >= NotificationManager.IMPORTANCE_HIGH) builder.setDefaults(Notification.DEFAULT_ALL)
        return builder
    }

    // The Process helpers check LegacyAndroid rather than SDK_INT: JVM unit tests see SDK_INT 0
    // but have the full java.lang.Process, and must exercise the same calls Android 8+ makes.

    /** Process.isAlive (Android 8+); before that, a process is alive while it has no exit value. */
    @SuppressLint("NewApi")
    fun isAlive(p: Process): Boolean {
        if (!LegacyAndroid.active) return p.isAlive
        return try { p.exitValue(); false } catch (_: IllegalThreadStateException) { true }
    }

    /** Process.waitFor(timeout) (Android 8+); before that, polls until the process exits or time runs out. */
    @SuppressLint("NewApi")
    fun waitFor(p: Process, timeout: Long, unit: TimeUnit): Boolean {
        if (!LegacyAndroid.active) return p.waitFor(timeout, unit)
        val deadline = System.nanoTime() + unit.toNanos(timeout)
        while (true) {
            if (!isAlive(p)) return true
            val left = deadline - System.nanoTime()
            if (left <= 0) return false
            Thread.sleep(minOf(TimeUnit.NANOSECONDS.toMillis(left) + 1, 20))
        }
    }

    /**
     * Process.destroyForcibly (Android 8+, SIGKILL). Before that, Process.destroy only sends
     * SIGTERM, so the process's pid is read from the runtime's process class and killed directly.
     */
    @SuppressLint("NewApi")
    fun destroyForcibly(p: Process) {
        if (!LegacyAndroid.active) { p.destroyForcibly(); return }
        val pid = pid(p)
        if (pid > 0) {
            try { Os.kill(pid, OsConstants.SIGKILL); return } catch (_: Exception) {}
        }
        p.destroy()
    }

    private fun pid(p: Process): Int {
        var c: Class<*>? = p.javaClass
        while (c != null) {
            try {
                return c.getDeclaredField("pid").apply { isAccessible = true }.getInt(p)
            } catch (_: Exception) {
                c = c.superclass
            }
        }
        return -1
    }

    /** Whether Homedroid may install its own updates: a per-app switch from Android 8, a system-wide one before. */
    fun canRequestPackageInstalls(ctx: Context): Boolean =
        if (Build.VERSION.SDK_INT >= 26) ctx.packageManager.canRequestPackageInstalls() else true

    /** The settings page that allows installing Homedroid's updates. */
    fun installAccessIntent(ctx: Context): Intent =
        if (Build.VERSION.SDK_INT >= 26) Intent(
            android.provider.Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
            android.net.Uri.parse("package:${ctx.packageName}"),
        ) else Intent(android.provider.Settings.ACTION_SECURITY_SETTINGS)

    /** View tooltips (long-press labels) exist from Android 8; before that the content description still speaks. */
    fun tooltip(v: android.view.View, text: CharSequence?) {
        if (Build.VERSION.SDK_INT >= 26 && v.tooltipText != text) v.tooltipText = text
    }

    /** Excludes a field from autofill (Android 8+; there is no autofill before). */
    fun noAutofill(v: android.view.View) {
        if (Build.VERSION.SDK_INT >= 26) v.importantForAutofill = android.view.View.IMPORTANT_FOR_AUTOFILL_NO
    }

    /** A PendingIntent that starts a foreground service (Android 8+), or a plain service before. */
    fun foregroundServiceIntent(ctx: Context, code: Int, intent: Intent, flags: Int): android.app.PendingIntent =
        if (Build.VERSION.SDK_INT >= 26) android.app.PendingIntent.getForegroundService(ctx, code, intent, flags)
        else android.app.PendingIntent.getService(ctx, code, intent, flags)

    @TargetApi(26)
    private object Api26 {
        fun createChannel(nm: NotificationManager, id: String, name: String, importance: Int, quiet: Boolean, description: String?) {
            nm.createNotificationChannel(NotificationChannel(id, name, importance).apply {
                if (quiet) {
                    setSound(null, null)
                    enableVibration(false)
                }
                description?.let { this.description = it }
            })
        }
    }
}
