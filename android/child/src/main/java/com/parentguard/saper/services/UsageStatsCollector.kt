package com.parentguard.saper.services

import android.app.AppOpsManager
import android.app.usage.UsageStatsManager
import android.content.Context
import android.os.Build
import android.os.Process
import com.parentguard.shared.network.ApiClient
import com.parentguard.shared.network.AppUsageItemDto
import com.parentguard.shared.network.AppUsagePostRequest
import com.parentguard.shared.network.SessionManager
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

class UsageStatsCollector(private val context: Context) {

    fun hasUsageAccess(): Boolean {
        val appOps = context.getSystemService(Context.APP_OPS_SERVICE) as AppOpsManager
        val mode = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            appOps.unsafeCheckOpNoThrow(AppOpsManager.OPSTR_GET_USAGE_STATS, Process.myUid(), context.packageName)
        } else {
            @Suppress("DEPRECATION")
            appOps.checkOpNoThrow(AppOpsManager.OPSTR_GET_USAGE_STATS, Process.myUid(), context.packageName)
        }
        return mode == AppOpsManager.MODE_ALLOWED
    }

    fun collectTodayUsage(): List<AppUsageItemDto> {
        if (!hasUsageAccess()) return emptyList()

        val usm = context.getSystemService(Context.USAGE_STATS_SERVICE) as UsageStatsManager
        val cal = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        val start = cal.timeInMillis
        val end = System.currentTimeMillis()

        val stats = usm.queryUsageStats(UsageStatsManager.INTERVAL_DAILY, start, end) ?: return emptyList()
        val pm = context.packageManager

        return stats
            .filter { it.totalTimeInForeground >= 60_000L }
            .groupBy { it.packageName }
            .map { (pkg, entries) ->
                val totalMs = entries.sumOf { it.totalTimeInForeground }
                val label = try {
                    val info = pm.getApplicationInfo(pkg, 0)
                    pm.getApplicationLabel(info).toString()
                } catch (_: Exception) {
                    pkg
                }
                AppUsageItemDto(
                    packageName = pkg,
                    appName = label,
                    durationMinutes = (totalMs / 60_000L).toInt()
                )
            }
            .sortedByDescending { it.durationMinutes }
    }

    suspend fun syncTodayUsage(sessionManager: SessionManager) {
        if (sessionManager.token == null || !hasUsageAccess()) return
        val apps = collectTodayUsage()
        if (apps.isEmpty()) return

        val todayStr = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
        val api = ApiClient.create(sessionManager)
        api.postUsage(AppUsagePostRequest(usageDate = todayStr, apps = apps))
    }
}
