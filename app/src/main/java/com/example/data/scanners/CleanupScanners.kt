package com.example.data.scanners

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import com.example.data.SafFileHelper
import com.example.model.BlurryPhotoCandidate
import com.example.model.FileCategory
import com.example.model.FileEntry
import com.example.model.JunkCategory
import com.example.model.JunkGroup
import com.example.model.MediaCleanupCategory
import com.example.model.MediaCleanupGroup
import com.example.model.MountedRoot
import com.example.util.FileFormatters
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.File
import java.util.Locale
import kotlin.math.roundToInt

object CleanupScanners {

    const val THIRTY_DAYS_MILLIS: Long = 30L * 24L * 60L * 60L * 1000L

    private val TEMP_BACKUP_EXTS = setOf("tmp", "temp", "bak", "old", "swp", "swo")
    private val CACHE_LOG_EXTS = setOf("cache", "log", "dmp")
    private val MESSAGING_FOLDER_HINTS = listOf(
        "whatsapp", "telegram", "signal", "messenger", "viber", "discord", "wechat"
    )
    private val SCREENSHOT_HINTS = listOf("screenshot", "screen_shot", "screencap", "screen-")

    fun classifyJunkCategory(
        fileName: String,
        relativePath: String,
        isPreviewCache: Boolean = false
    ): JunkCategory? {
        if (isPreviewCache) return JunkCategory.THUMBNAILS_APP_CACHE
        val lowerName = fileName.lowercase(Locale.US)
        val lowerPath = relativePath.lowercase(Locale.US)
        val ext = lowerName.substringAfterLast('.', "")
        return when {
            lowerPath.contains(".thumbnails") ||
                lowerName.startsWith(".thumbdata") ||
                lowerName.contains("thumbcache") -> JunkCategory.THUMBNAILS_APP_CACHE
            ext in TEMP_BACKUP_EXTS -> JunkCategory.TEMP_BACKUP
            ext in CACHE_LOG_EXTS -> JunkCategory.CACHE_LOGS
            else -> null
        }
    }

    fun classifyMediaCleanup(
        fileName: String,
        folderPath: String,
        category: FileCategory,
        lastModifiedMillis: Long,
        nowMillis: Long,
        isDownloadFolder: Boolean
    ): MediaCleanupCategory? {
        val lowerName = fileName.lowercase(Locale.US)
        val lowerPath = folderPath.lowercase(Locale.US)

        if (category == FileCategory.IMAGE &&
            (SCREENSHOT_HINTS.any { lowerName.contains(it) || lowerPath.contains(it) })
        ) {
            return MediaCleanupCategory.SCREENSHOTS
        }

        val isMessagingFolder = MESSAGING_FOLDER_HINTS.any { lowerPath.contains(it) }
        val isWhatsAppMediaName = Regex("^(img|vid|aud|ptt)-\\d{8}-wa\\d+.*").matches(lowerName)
        if ((category == FileCategory.IMAGE || category == FileCategory.VIDEO || category == FileCategory.AUDIO) &&
            (isMessagingFolder || isWhatsAppMediaName || lowerName.contains("meme"))
        ) {
            return MediaCleanupCategory.MESSAGING_MEDIA
        }

        if (isDownloadFolder && lastModifiedMillis > 0L && (nowMillis - lastModifiedMillis) >= THIRTY_DAYS_MILLIS) {
            return MediaCleanupCategory.OLD_DOWNLOADS
        }

        return null
    }

    suspend fun scanJunkGroups(
        workspaceRoot: File,
        previewCacheDir: File,
        mountedSafRoots: List<MountedRoot>,
        safHelper: SafFileHelper,
        onProgress: (String) -> Unit = {}
    ): List<JunkGroup> = withContext(Dispatchers.IO) {
        val buckets = linkedMapOf<JunkCategory, MutableList<FileEntry>>(
            JunkCategory.TEMP_BACKUP to mutableListOf(),
            JunkCategory.CACHE_LOGS to mutableListOf(),
            JunkCategory.THUMBNAILS_APP_CACHE to mutableListOf()
        )

        onProgress("Scanning Workspace for temporary & cache files...")
        workspaceRoot.walkTopDown().forEach { file ->
            currentCoroutineContext().ensureActive()
            if (file.isFile) {
                val rel = file.relativeTo(workspaceRoot).path
                val cat = classifyJunkCategory(file.name, rel)
                if (cat != null) {
                    buckets[cat]?.add(file.toLocalEntry())
                }
            }
        }

        if (previewCacheDir.exists()) {
            previewCacheDir.walkTopDown().forEach { file ->
                currentCoroutineContext().ensureActive()
                if (file.isFile) {
                    buckets[JunkCategory.THUMBNAILS_APP_CACHE]?.add(file.toLocalEntry())
                }
            }
        }

        for (root in mountedSafRoots) {
            val treeStr = root.treeUriString ?: continue
            onProgress("Scanning ${root.label}...")
            val treeUri = Uri.parse(treeStr)
            walkSafTree(
                safHelper = safHelper,
                treeUri = treeUri,
                docUri = safHelper.getRootDocumentUri(treeUri),
                parentPath = root.label,
                maxDepth = 3
            ) { entry, folderPath ->
                if (!entry.isDirectory) {
                    val cat = classifyJunkCategory(entry.name, "$folderPath/${entry.name}")
                    if (cat != null) {
                        buckets[cat]?.add(entry)
                    }
                }
            }
        }

        buckets.entries
            .filter { it.value.isNotEmpty() }
            .map { JunkGroup(category = it.key, items = it.value.sortedByDescending { e -> e.sizeBytes }) }
    }

    suspend fun scanMediaAndOldDownloads(
        workspaceRoot: File,
        mountedSafRoots: List<MountedRoot>,
        safHelper: SafFileHelper,
        nowMillis: Long = System.currentTimeMillis(),
        onProgress: (String) -> Unit = {}
    ): List<MediaCleanupGroup> = withContext(Dispatchers.IO) {
        val buckets = linkedMapOf<MediaCleanupCategory, MutableList<FileEntry>>(
            MediaCleanupCategory.SCREENSHOTS to mutableListOf(),
            MediaCleanupCategory.MESSAGING_MEDIA to mutableListOf(),
            MediaCleanupCategory.OLD_DOWNLOADS to mutableListOf()
        )

        onProgress("Scanning Workspace for screenshots & old downloads...")
        workspaceRoot.walkTopDown().forEach { file ->
            currentCoroutineContext().ensureActive()
            if (file.isFile && !file.name.startsWith(".")) {
                val relParent = file.parentFile?.relativeToOrSelf(workspaceRoot)?.path ?: ""
                val isDownload = relParent.lowercase(Locale.US).split(File.separatorChar)
                    .any { it == "download" || it == "downloads" }
                val entry = file.toLocalEntry()
                val cat = classifyMediaCleanup(
                    fileName = entry.name,
                    folderPath = relParent,
                    category = entry.category,
                    lastModifiedMillis = entry.lastModifiedMillis,
                    nowMillis = nowMillis,
                    isDownloadFolder = isDownload
                )
                if (cat != null) {
                    buckets[cat]?.add(entry)
                }
            }
        }

        for (root in mountedSafRoots) {
            val treeStr = root.treeUriString ?: continue
            onProgress("Scanning ${root.label} for screenshots & downloads...")
            val treeUri = Uri.parse(treeStr)
            walkSafTree(
                safHelper = safHelper,
                treeUri = treeUri,
                docUri = safHelper.getRootDocumentUri(treeUri),
                parentPath = root.label,
                maxDepth = 3
            ) { entry, folderPath ->
                if (!entry.isDirectory) {
                    val isDownload = folderPath.lowercase(Locale.US).split('/')
                        .any { it == "download" || it == "downloads" }
                    val cat = classifyMediaCleanup(
                        fileName = entry.name,
                        folderPath = folderPath,
                        category = entry.category,
                        lastModifiedMillis = entry.lastModifiedMillis,
                        nowMillis = nowMillis,
                        isDownloadFolder = isDownload
                    )
                    if (cat != null) {
                        buckets[cat]?.add(entry)
                    }
                }
            }
        }

        buckets.entries
            .filter { it.value.isNotEmpty() }
            .map { MediaCleanupGroup(category = it.key, items = it.value.sortedByDescending { e -> e.lastModifiedMillis }) }
    }

    private suspend fun walkSafTree(
        safHelper: SafFileHelper,
        treeUri: Uri,
        docUri: Uri,
        parentPath: String,
        maxDepth: Int,
        currentDepth: Int = 0,
        onEntry: (FileEntry, String) -> Unit
    ) {
        currentCoroutineContext().ensureActive()
        val children = safHelper.listChildren(treeUri, docUri)
        for (child in children) {
            currentCoroutineContext().ensureActive()
            onEntry(child, parentPath)
            if (child.isDirectory && currentDepth < maxDepth) {
                walkSafTree(
                    safHelper = safHelper,
                    treeUri = treeUri,
                    docUri = Uri.parse(child.pathOrUri),
                    parentPath = "$parentPath/${child.name}",
                    maxDepth = maxDepth,
                    currentDepth = currentDepth + 1,
                    onEntry = onEntry
                )
            }
        }
    }

    private fun File.toLocalEntry(): FileEntry {
        val mime = FileFormatters.guessMimeType(name)
        return FileEntry(
            id = absolutePath,
            name = name,
            pathOrUri = absolutePath,
            isDirectory = false,
            sizeBytes = length(),
            lastModifiedMillis = lastModified(),
            mimeType = mime,
            category = FileFormatters.categorizeFile(name, mime, isDirectory = false),
            isSaf = false,
            extension = extension
        )
    }
}

object BlurDetector {

    private val memoryCache = mutableMapOf<String, Double>()

    /**
     * Computes discrete 3x3 Laplacian variance on grayscale luminance values.
     * Lower variance indicates fewer high-frequency edges (blurrier image).
     */
    fun computeLaplacianVariance(bitmap: Bitmap): Double {
        val maxDim = 160
        val w = bitmap.width
        val h = bitmap.height
        if (w < 3 || h < 3) return 0.0

        val scaled = if (w > maxDim || h > maxDim) {
            val scale = maxDim.toFloat() / maxOf(w, h).toFloat()
            val nw = (w * scale).roundToInt().coerceAtLeast(3)
            val nh = (h * scale).roundToInt().coerceAtLeast(3)
            Bitmap.createScaledBitmap(bitmap, nw, nh, true)
        } else bitmap

        val sw = scaled.width
        val sh = scaled.height
        val pixels = IntArray(sw * sh)
        scaled.getPixels(pixels, 0, sw, 0, 0, sw, sh)
        if (scaled !== bitmap) scaled.recycle()

        val gray = DoubleArray(sw * sh)
        for (i in pixels.indices) {
            val p = pixels[i]
            val r = (p shr 16) and 0xFF
            val g = (p shr 8) and 0xFF
            val b = p and 0xFF
            gray[i] = 0.299 * r + 0.587 * g + 0.114 * b
        }

        val count = (sw - 2) * (sh - 2)
        if (count <= 0) return 0.0

        val responses = DoubleArray(count)
        var sum = 0.0
        var idx = 0
        for (y in 1 until sh - 1) {
            val rowOffset = y * sw
            for (x in 1 until sw - 1) {
                val center = gray[rowOffset + x]
                val lap = gray[rowOffset - sw + x] +
                    gray[rowOffset + sw + x] +
                    gray[rowOffset + x - 1] +
                    gray[rowOffset + x + 1] -
                    4.0 * center
                responses[idx++] = lap
                sum += lap
            }
        }
        val mean = sum / count.toDouble()
        var sqDiffSum = 0.0
        for (v in responses) {
            val diff = v - mean
            sqDiffSum += diff * diff
        }
        return sqDiffSum / count.toDouble()
    }

    suspend fun scanBlurryPhotos(
        context: Context,
        workspaceRoot: File,
        mountedSafRoots: List<MountedRoot>,
        safHelper: SafFileHelper,
        onProgress: (Int, Int) -> Unit = { _, _ -> }
    ): List<BlurryPhotoCandidate> = withContext(Dispatchers.IO) {
        val cacheFile = File(context.cacheDir, "blur_scores_cache.json")
        loadDiskCache(cacheFile)

        val images = mutableListOf<FileEntry>()
        workspaceRoot.walkTopDown().forEach { f ->
            currentCoroutineContext().ensureActive()
            if (f.isFile && !f.name.startsWith(".")) {
                val mime = FileFormatters.guessMimeType(f.name)
                if (FileFormatters.categorizeFile(f.name, mime, false) == FileCategory.IMAGE) {
                    images.add(
                        FileEntry(
                            id = f.absolutePath,
                            name = f.name,
                            pathOrUri = f.absolutePath,
                            isDirectory = false,
                            sizeBytes = f.length(),
                            lastModifiedMillis = f.lastModified(),
                            mimeType = mime,
                            category = FileCategory.IMAGE,
                            isSaf = false,
                            extension = f.extension
                        )
                    )
                }
            }
        }

        for (root in mountedSafRoots) {
            val treeStr = root.treeUriString ?: continue
            val treeUri = Uri.parse(treeStr)
            safHelper.listChildren(treeUri, safHelper.getRootDocumentUri(treeUri))
                .filter { !it.isDirectory && it.category == FileCategory.IMAGE }
                .forEach { images.add(it) }
        }

        val candidates = mutableListOf<BlurryPhotoCandidate>()
        images.forEachIndexed { index, entry ->
            currentCoroutineContext().ensureActive()
            onProgress(index + 1, images.size)
            val cacheKey = "${entry.id}|${entry.lastModifiedMillis}"
            val cachedScore = memoryCache[cacheKey]
            val score = cachedScore ?: decodeDownsampledAndScore(context, entry)?.also {
                memoryCache[cacheKey] = it
            }
            if (score != null) {
                candidates.add(BlurryPhotoCandidate(entry = entry, laplacianVariance = score))
            }
        }

        saveDiskCache(cacheFile)
        candidates.sortedBy { it.laplacianVariance }
    }

    private fun decodeDownsampledAndScore(context: Context, entry: FileEntry): Double? {
        return runCatching {
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            openStream(context, entry)?.use { BitmapFactory.decodeStream(it, null, bounds) }
            if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null

            var sampleSize = 1
            while ((bounds.outWidth / sampleSize) > 320 || (bounds.outHeight / sampleSize) > 320) {
                sampleSize *= 2
            }
            val decodeOpts = BitmapFactory.Options().apply {
                inSampleSize = sampleSize
                inPreferredConfig = Bitmap.Config.ARGB_8888
            }
            val bmp = openStream(context, entry)?.use {
                BitmapFactory.decodeStream(it, null, decodeOpts)
            } ?: return null
            val variance = computeLaplacianVariance(bmp)
            bmp.recycle()
            variance
        }.getOrNull()
    }

    private fun openStream(context: Context, entry: FileEntry) = if (entry.isSaf) {
        context.contentResolver.openInputStream(Uri.parse(entry.pathOrUri))
    } else {
        File(entry.pathOrUri).inputStream()
    }

    private fun loadDiskCache(file: File) {
        if (!file.exists()) return
        runCatching {
            val json = JSONObject(file.readText())
            json.keys().forEach { key ->
                memoryCache.putIfAbsent(key, json.getDouble(key))
            }
        }
    }

    private fun saveDiskCache(file: File) {
        runCatching {
            val json = JSONObject()
            memoryCache.entries.take(500).forEach { (k, v) -> json.put(k, v) }
            file.writeText(json.toString())
        }
    }
}
