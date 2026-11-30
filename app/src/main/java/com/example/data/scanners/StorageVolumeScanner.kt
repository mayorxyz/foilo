package com.example.data.scanners

import android.app.usage.StorageStatsManager
import android.content.Context
import android.os.Build
import android.os.Environment
import android.os.StatFs
import android.os.storage.StorageManager
import android.os.storage.StorageVolume
import com.example.model.ExternalVolumeStat
import java.io.File
import java.util.UUID

object StorageVolumeScanner {

    fun getStorageVolumesStats(context: Context): List<ExternalVolumeStat> {
        val storageManager = context.getSystemService(Context.STORAGE_SERVICE) as? StorageManager
            ?: return emptyList()
        val statsManager = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            context.getSystemService(Context.STORAGE_STATS_SERVICE) as? StorageStatsManager
        } else null

        val volumes = storageManager.storageVolumes
        return volumes.mapIndexed { index, volume ->
            val description = runCatching { volume.getDescription(context) }
                .getOrNull()
                ?.takeIf { it.isNotBlank() }
                ?: if (volume.isPrimary) "Internal Shared Storage" else "External Volume ${index + 1}"

            val uuid = parseVolumeUuid(volume)
            val (totalBytes, freeBytes) = resolveTotalAndFreeBytes(volume, uuid, statsManager)
            val usedBytes = (totalBytes - freeBytes).coerceAtLeast(0L)

            ExternalVolumeStat(
                id = volume.uuid ?: "vol_${index}_${volume.isPrimary}",
                description = description,
                isRemovable = volume.isRemovable,
                isPrimary = volume.isPrimary,
                state = volume.state,
                totalBytes = totalBytes,
                freeBytes = freeBytes,
                usedBytes = usedBytes
            )
        }
    }

    internal fun parseVolumeUuid(volume: StorageVolume): UUID? {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            volume.storageUuid?.let { return it }
        }
        val raw = volume.uuid
        return when {
            volume.isPrimary -> StorageManager.UUID_DEFAULT
            raw.isNullOrBlank() -> null
            else -> runCatching { UUID.fromString(raw) }.getOrNull()
        }
    }

    private fun resolveTotalAndFreeBytes(
        volume: StorageVolume,
        uuid: UUID?,
        statsManager: StorageStatsManager?
    ): Pair<Long, Long> {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && statsManager != null && uuid != null) {
            runCatching {
                val total = statsManager.getTotalBytes(uuid)
                val free = statsManager.getFreeBytes(uuid)
                if (total > 0L) return total to free
            }
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            val dir = volume.directory
            if (dir != null && dir.exists()) {
                runCatching {
                    val stat = StatFs(dir.path)
                    return stat.totalBytes to stat.availableBytes
                }
            }
        }
        if (volume.isPrimary) {
            val dataDir: File = Environment.getDataDirectory()
            val stat = StatFs(dataDir.path)
            return stat.totalBytes to stat.availableBytes
        }
        return 0L to 0L
    }
}
