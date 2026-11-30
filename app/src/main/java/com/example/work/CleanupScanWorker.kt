package com.example.work

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.example.MainActivity
import com.example.R
import com.example.data.FileOperationsRepository
import com.example.data.FolioPreferences
import com.example.data.SafFileHelper
import com.example.data.VaultCryptoManager
import com.example.data.scanners.CleanupScanners
import com.example.util.FileFormatters
import kotlinx.coroutines.flow.first
import java.io.File
import java.util.concurrent.TimeUnit

object CleanupNotificationHelper {
    const val CHANNEL_ID = "folio_cleanup_channel"
    private const val NOTIFICATION_ID = 4102
    private const val PERIODIC_WORK_NAME = "folio_weekly_cleanup_scan"
    const val DEFAULT_THRESHOLD_BYTES: Long = 50L * 1024L * 1024L // 50 MB

    fun ensureChannel(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val mgr = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            if (mgr.getNotificationChannel(CHANNEL_ID) == null) {
                val channel = NotificationChannel(
                    CHANNEL_ID,
                    context.getString(R.string.cleanup_channel_name),
                    NotificationManager.IMPORTANCE_DEFAULT
                ).apply {
                    description = context.getString(R.string.cleanup_channel_desc)
                }
                mgr.createNotificationChannel(channel)
            }
        }
    }

    fun scheduleWeeklyCleanup(context: Context) {
        ensureChannel(context)
        val constraints = Constraints.Builder()
            .setRequiresBatteryNotLow(true)
            .build()
        val request = PeriodicWorkRequestBuilder<CleanupScanWorker>(7, TimeUnit.DAYS)
            .setConstraints(constraints)
            .build()
        WorkManager.getInstance(context).enqueueUniquePeriodicWork(
            PERIODIC_WORK_NAME,
            ExistingPeriodicWorkPolicy.UPDATE,
            request
        )
    }

    fun cancelWeeklyCleanup(context: Context) {
        WorkManager.getInstance(context).cancelUniqueWork(PERIODIC_WORK_NAME)
    }

    fun postCleanupAlert(context: Context, reclaimableBytes: Long) {
        ensureChannel(context)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) return
        }

        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val pendingIntent = PendingIntent.getActivity(
            context,
            0,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val formatted = FileFormatters.formatBytes(reclaimableBytes)
        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_launcher_foreground)
            .setContentTitle(context.getString(R.string.cleanup_notif_title))
            .setContentText(context.getString(R.string.cleanup_notif_body, formatted))
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setAutoCancel(true)
            .setContentIntent(pendingIntent)
            .build()

        NotificationManagerCompat.from(context).notify(NOTIFICATION_ID, notification)
    }
}

class CleanupScanWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        val prefs = FolioPreferences(applicationContext)
        if (!prefs.cleanupNotificationsEnabled.first()) {
            return Result.success()
        }

        val safHelper = SafFileHelper(applicationContext)
        val repo = FileOperationsRepository(applicationContext, safHelper, VaultCryptoManager())
        val mountedRoots = prefs.mountedSafRoots.first()
        val previewCache = File(applicationContext.cacheDir, "folio_preview")

        val junkBytes = CleanupScanners.scanJunkGroups(
            workspaceRoot = repo.workspaceRoot,
            previewCacheDir = previewCache,
            mountedSafRoots = mountedRoots,
            safHelper = safHelper
        ).sumOf { it.totalBytes }

        val dupBytes = repo.findDuplicates().sumOf { it.wastedBytes }
        val mediaCleanupBytes = CleanupScanners.scanMediaAndOldDownloads(
            workspaceRoot = repo.workspaceRoot,
            mountedSafRoots = mountedRoots,
            safHelper = safHelper
        ).sumOf { it.totalBytes }

        val totalReclaimable = junkBytes + dupBytes + mediaCleanupBytes
        val threshold = inputData.getLong(
            "threshold_bytes",
            CleanupNotificationHelper.DEFAULT_THRESHOLD_BYTES
        )
        if (totalReclaimable >= threshold) {
            CleanupNotificationHelper.postCleanupAlert(applicationContext, totalReclaimable)
        }
        return Result.success()
    }
}
