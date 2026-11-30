package com.example.data.scanners

import android.app.AppOpsManager
import android.app.usage.StorageStatsManager
import android.app.usage.UsageStatsManager
import android.content.Context
import android.content.Intent
import android.content.pm.ApplicationInfo
import android.content.pm.PackageManager
import android.os.Build
import android.os.Process
import android.os.storage.StorageManager
import com.example.model.UnusedAppInfo
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

object AppUsageAnalyzer {

    private const val THIRTY_DAYS_MS = 30L * 24L * 60L * 60L * 1000L

    fun hasUsageStatsPermission(context: Context): Boolean {
        val appOps = context.getSystemService(Context.APP_OPS_SERVICE) as? AppOpsManager
            ?: return false
        val mode = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            appOps.unsafeCheckOpNoThrow(
                AppOpsManager.OPSTR_GET_USAGE_STATS,
                Process.myUid(),
                context.packageName
            )
        } else {
            @Suppress("DEPRECATION")
            appOps.checkOpNoThrow(
                AppOpsManager.OPSTR_GET_USAGE_STATS,
                Process.myUid(),
                context.packageName
            )
        }
        return mode == AppOpsManager.MODE_ALLOWED
    }

    suspend fun findUnusedApps(
        context: Context,
        unusedDaysThreshold: Int = 30
    ): List<UnusedAppInfo> = withContext(Dispatchers.IO) {
        if (!hasUsageStatsPermission(context)) return@withContext emptyList()

        val usageManager = context.getSystemService(Context.USAGE_STATS_SERVICE) as? UsageStatsManager
            ?: return@withContext emptyList()
        val pm = context.packageManager
        val statsManager = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            context.getSystemService(Context.STORAGE_STATS_SERVICE) as? StorageStatsManager
        } else null

        val now = System.currentTimeMillis()
        val lookbackStart = now - 365L * 24L * 60L * 60L * 1000L
        val usageMap = usageManager.queryUsageStats(
            UsageStatsManager.INTERVAL_MONTHLY,
            lookbackStart,
            now
        )?.groupBy { it.packageName }
            ?.mapValues { (_, stats) -> stats.maxOfOrNull { it.lastTimeUsed } ?: 0L }
            ?: emptyMap()

        val launcherIntent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
        val launchableApps = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            pm.queryIntentActivities(launcherIntent, PackageManager.ResolveInfoFlags.of(0L))
        } else {
            @Suppress("DEPRECATION")
            pm.queryIntentActivities(launcherIntent, 0)
        }

        val seenPackages = HashSet<String>()
        val results = mutableListOf<UnusedAppInfo>()

        for (resolveInfo in launchableApps) {
            val appInfo = resolveInfo.activityInfo?.applicationInfo ?: continue
            val pkg = appInfo.packageName
            if (!seenPackages.add(pkg)) continue
            if (pkg == context.packageName) continue
            // Skip core system apps that cannot be uninstalled by user
            if ((appInfo.flags and ApplicationInfo.FLAG_SYSTEM) != 0) continue

            val pkgInfo = runCatching {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    pm.getPackageInfo(pkg, PackageManager.PackageInfoFlags.of(0L))
                } else {
                    @Suppress("DEPRECATION")
                    pm.getPackageInfo(pkg, 0)
                }
            }.getOrNull()

            val lastUsed = usageMap[pkg] ?: 0L
            val effectiveLastActive = if (lastUsed > 0L) lastUsed else (pkgInfo?.firstInstallTime ?: 0L)
            if (effectiveLastActive <= 0L) continue

            val elapsedMs = now - effectiveLastActive
            val daysUnused = (elapsedMs / (24L * 60L * 60L * 1000L)).toInt()
            if (daysUnused >= unusedDaysThreshold && elapsedMs >= THIRTY_DAYS_MS) {
                val appSize = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && statsManager != null) {
                    runCatching {
                        val s = statsManager.queryStatsForPackage(
                            StorageManager.UUID_DEFAULT,
                            pkg,
                            Process.myUserHandle()
                        )
                        s.appBytes + s.dataBytes + s.cacheBytes
                    }.getOrDefault(0L)
                } else 0L

                results.add(
                    UnusedAppInfo(
                        packageName = pkg,
                        appName = pm.getApplicationLabel(appInfo).toString(),
                        lastUsedMillis = lastUsed,
                        daysSinceUsed = daysUnused,
                        appSizeBytes = appSize
                    )
                )
            }
        }

        results.sortedByDescending { it.daysSinceUsed }
    }
}
