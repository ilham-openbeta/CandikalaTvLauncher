package id.web.ilham.tvlauncher

import android.app.AppOpsManager
import android.app.usage.UsageStatsManager
import android.content.Context
import android.os.Build
import android.os.Process

data class RecentApp(val app: App, val lastUsed: Long)

/**
 * The apps opened lately, newest first, from Android's usage records. The owner has to allow "usage access"
 * first; no root is involved.
 */
object Recent {
    private const val DAYS = 3L
    private const val SHOWN = 8

    fun allowed(context: Context): Boolean {
        val ops = context.getSystemService(AppOpsManager::class.java) ?: return false
        val mode = if (Build.VERSION.SDK_INT >= 29) {
            ops.unsafeCheckOpNoThrow(AppOpsManager.OPSTR_GET_USAGE_STATS, Process.myUid(), context.packageName)
        } else {
            @Suppress("DEPRECATION")
            ops.checkOpNoThrow(AppOpsManager.OPSTR_GET_USAGE_STATS, Process.myUid(), context.packageName)
        }
        return mode == AppOpsManager.MODE_ALLOWED
    }

    /** Only apps in [apps] are listed, which leaves out system screens; this launcher is left out too. */
    fun load(context: Context, apps: List<App>): List<RecentApp> = runCatching {
        val now = System.currentTimeMillis()
        val usage = context.getSystemService(UsageStatsManager::class.java)
            .queryAndAggregateUsageStats(now - DAYS * 24 * 60 * 60 * 1000, now)
        apps.filter { it.packageName != context.packageName }
            .mapNotNull { app -> usage[app.packageName]?.lastTimeUsed?.takeIf { it > 0 }?.let { RecentApp(app, it) } }
            .sortedByDescending { it.lastUsed }
            .take(SHOWN)
    }.getOrDefault(emptyList())
}
