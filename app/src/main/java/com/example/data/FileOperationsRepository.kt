package com.example.data

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.net.Uri
import android.os.Environment
import android.os.StatFs
import androidx.core.content.FileProvider
import com.example.data.scanners.StorageVolumeScanner
import com.example.model.BatchRenamePreview
import com.example.model.DateRangeFilter
import com.example.model.DuplicateGroup
import com.example.model.FileCategory
import com.example.model.FileChecksums
import com.example.model.FileEntry
import com.example.model.SizeRangeFilter
import com.example.model.SortOption
import com.example.model.StorageOverview
import com.example.model.TrashItem
import com.example.model.VaultItem
import com.example.model.ZipEntryInfo
import com.example.util.FileFormatters
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.security.MessageDigest
import java.util.UUID
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream

class FileOperationsRepository(
    private val context: Context,
    val safHelper: SafFileHelper,
    private val cryptoManager: VaultCryptoManager
) {
    val workspaceRoot: File = File(context.filesDir, "workspace").apply { mkdirs() }
    private val trashDir: File = File(context.filesDir, "trash").apply { mkdirs() }
    private val trashIndexFile: File = File(trashDir, ".trash_index.json")
    private val vaultDir: File = File(context.filesDir, "vault").apply { mkdirs() }
    private val vaultIndexFile: File = File(vaultDir, ".vault_index.json")
    private val previewCacheDir: File = File(context.cacheDir, "folio_preview").apply { mkdirs() }

    suspend fun listLocalDirectory(
        dir: File,
        showHidden: Boolean,
        sortOption: SortOption,
        query: String,
        categoryFilter: FileCategory?,
        dateFilter: DateRangeFilter = DateRangeFilter.ANY,
        sizeFilter: SizeRangeFilter = SizeRangeFilter.ANY
    ): List<FileEntry> = withContext(Dispatchers.IO) {
        val children = dir.listFiles()?.toList().orEmpty()
        val mapped = children.mapNotNull { file ->
            if (!showHidden && file.name.startsWith(".")) return@mapNotNull null
            file.toFileEntry()
        }
        filterAndSort(mapped, query, categoryFilter, sortOption, dateFilter, sizeFilter)
    }

    suspend fun listSafDirectory(
        treeUri: Uri,
        parentDocUri: Uri,
        showHidden: Boolean,
        sortOption: SortOption,
        query: String,
        categoryFilter: FileCategory?,
        dateFilter: DateRangeFilter = DateRangeFilter.ANY,
        sizeFilter: SizeRangeFilter = SizeRangeFilter.ANY
    ): List<FileEntry> {
        val raw = safHelper.listChildren(treeUri, parentDocUri)
            .filter { showHidden || !it.name.startsWith(".") }
        return filterAndSort(raw, query, categoryFilter, sortOption, dateFilter, sizeFilter)
    }

    private fun filterAndSort(
        items: List<FileEntry>,
        query: String,
        categoryFilter: FileCategory?,
        sortOption: SortOption,
        dateFilter: DateRangeFilter = DateRangeFilter.ANY,
        sizeFilter: SizeRangeFilter = SizeRangeFilter.ANY
    ): List<FileEntry> {
        val now = System.currentTimeMillis()
        val filtered = items.filter { entry ->
            val matchesQuery = query.isBlank() || entry.name.contains(query, ignoreCase = true)
            val matchesCategory = categoryFilter == null || entry.category == categoryFilter
            val matchesDate = when (dateFilter) {
                DateRangeFilter.ANY -> true
                DateRangeFilter.TODAY -> (now - entry.lastModifiedMillis) <= 24L * 60L * 60L * 1000L
                DateRangeFilter.LAST_7_DAYS -> (now - entry.lastModifiedMillis) <= 7L * 24L * 60L * 60L * 1000L
                DateRangeFilter.LAST_30_DAYS -> (now - entry.lastModifiedMillis) <= 30L * 24L * 60L * 60L * 1000L
                DateRangeFilter.OLDER_THAN_30_DAYS -> entry.lastModifiedMillis > 0L &&
                    (now - entry.lastModifiedMillis) > 30L * 24L * 60L * 60L * 1000L
            }
            val matchesSize = if (entry.isDirectory) {
                sizeFilter == SizeRangeFilter.ANY
            } else {
                when (sizeFilter) {
                    SizeRangeFilter.ANY -> true
                    SizeRangeFilter.UNDER_1MB -> entry.sizeBytes < 1024L * 1024L
                    SizeRangeFilter.ONE_TO_50MB -> entry.sizeBytes in (1024L * 1024L)..(50L * 1024L * 1024L)
                    SizeRangeFilter.OVER_50MB -> entry.sizeBytes > 50L * 1024L * 1024L
                }
            }
            matchesQuery && matchesCategory && matchesDate && matchesSize
        }
        val comparator = when (sortOption) {
            SortOption.NAME_ASC -> compareBy<FileEntry>({ !it.isDirectory }, { it.name.lowercase() })
            SortOption.NAME_DESC -> compareBy<FileEntry>({ !it.isDirectory })
                .thenByDescending { it.name.lowercase() }
            SortOption.DATE_DESC -> compareBy<FileEntry>({ !it.isDirectory })
                .thenByDescending { it.lastModifiedMillis }
            SortOption.SIZE_DESC -> compareBy<FileEntry>({ !it.isDirectory })
                .thenByDescending { it.sizeBytes }
            SortOption.TYPE_ASC -> compareBy<FileEntry>({ !it.isDirectory }, { it.extension.lowercase() }, { it.name.lowercase() })
        }
        return filtered.sortedWith(comparator)
    }

    fun getOrCreateWorkspaceDownloadsDir(): File {
        return File(workspaceRoot, "Downloads").apply { mkdirs() }
    }

    suspend fun createLocalFolder(parentDir: File, name: String): Result<FileEntry> =
        withContext(Dispatchers.IO) {
            runCatching {
                val safeName = sanitizeName(name)
                val target = resolveUniqueFile(parentDir, safeName, isDir = true)
                check(target.mkdirs()) { "Could not create folder" }
                target.toFileEntry()
            }
        }

    suspend fun createLocalFile(
        parentDir: File,
        name: String,
        initialContent: String
    ): Result<FileEntry> = withContext(Dispatchers.IO) {
        runCatching {
            val safeName = sanitizeName(name)
            val target = resolveUniqueFile(parentDir, safeName, isDir = false)
            target.writeText(initialContent, Charsets.UTF_8)
            target.toFileEntry()
        }
    }

    suspend fun renameEntry(entry: FileEntry, newName: String): Result<FileEntry> =
        withContext(Dispatchers.IO) {
            runCatching {
                val safeName = sanitizeName(newName)
                if (entry.isSaf) {
                    val renamedUri = safHelper.renameDocument(Uri.parse(entry.pathOrUri), safeName)
                        ?: error("Unable to rename SAF document")
                    entry.copy(
                        id = renamedUri.toString(),
                        name = safeName,
                        pathOrUri = renamedUri.toString(),
                        lastModifiedMillis = System.currentTimeMillis(),
                        extension = if (entry.isDirectory) "" else safeName.substringAfterLast('.', "")
                    )
                } else {
                    val source = File(entry.pathOrUri)
                    val dest = File(source.parentFile ?: workspaceRoot, safeName)
                    check(!dest.exists()) { "A file named \"$safeName\" already exists" }
                    check(source.renameTo(dest)) { "Rename failed" }
                    dest.toFileEntry()
                }
            }
        }

    suspend fun duplicateLocalEntry(entry: FileEntry): Result<FileEntry> =
        withContext(Dispatchers.IO) {
            runCatching {
                require(!entry.isSaf) { "Duplicate is supported in local workspace" }
                val source = File(entry.pathOrUri)
                val parent = source.parentFile ?: workspaceRoot
                val baseName = if (entry.isDirectory) entry.name else source.nameWithoutExtension
                val ext = if (entry.isDirectory || source.extension.isEmpty()) "" else ".${source.extension}"
                val candidate = resolveUniqueFile(parent, "$baseName (copy)$ext", entry.isDirectory)
                if (source.isDirectory) {
                    source.copyRecursively(candidate, overwrite = false)
                } else {
                    source.copyTo(candidate, overwrite = false)
                }
                candidate.toFileEntry()
            }
        }

    suspend fun copyOrMoveItems(
        items: List<FileEntry>,
        destDirPathOrUri: String,
        destIsSaf: Boolean,
        destTreeUriString: String?,
        isMove: Boolean
    ): Result<Int> = withContext(Dispatchers.IO) {
        runCatching {
            var count = 0
            for (item in items) {
                if (!item.isSaf && !destIsSaf) {
                    val src = File(item.pathOrUri)
                    val destParent = File(destDirPathOrUri)
                    if (src.canonicalPath == destParent.canonicalPath ||
                        destParent.canonicalPath.startsWith(src.canonicalPath + File.separator)
                    ) {
                        continue
                    }
                    val target = resolveUniqueFile(destParent, src.name, src.isDirectory)
                    if (isMove) {
                        if (!src.renameTo(target)) {
                            src.copyRecursively(target, overwrite = false)
                            src.deleteRecursively()
                        }
                    } else {
                        src.copyRecursively(target, overwrite = false)
                    }
                    count++
                } else if (item.isSaf && !destIsSaf && !item.isDirectory) {
                    val destParent = File(destDirPathOrUri)
                    val target = resolveUniqueFile(destParent, item.name, isDir = false)
                    if (safHelper.copyUriToFile(Uri.parse(item.pathOrUri), target)) {
                        if (isMove) safHelper.deleteDocument(Uri.parse(item.pathOrUri))
                        count++
                    }
                } else if (!item.isSaf && destIsSaf && destTreeUriString != null && !item.isDirectory) {
                    val src = File(item.pathOrUri)
                    val created = src.inputStream().use { input ->
                        safHelper.copyStreamToSaf(
                            input = input,
                            treeUri = Uri.parse(destTreeUriString),
                            parentDocUri = Uri.parse(destDirPathOrUri),
                            name = item.name,
                            mimeType = item.mimeType
                        )
                    }
                    if (created != null) {
                        if (isMove) src.delete()
                        count++
                    }
                }
            }
            count
        }
    }

    suspend fun importUrisToLocalDir(uris: List<Uri>, destDir: File): Result<Int> =
        withContext(Dispatchers.IO) {
            runCatching {
                var imported = 0
                for (uri in uris) {
                    val (displayName, _) = safHelper.queryDisplayNameAndSize(uri)
                    val safeName = sanitizeName(displayName)
                    val dest = resolveUniqueFile(destDir, safeName, isDir = false)
                    if (safHelper.copyUriToFile(uri, dest)) {
                        imported++
                    }
                }
                imported
            }
        }

    suspend fun readTextFile(entry: FileEntry): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            if (entry.isSaf) {
                safHelper.readText(Uri.parse(entry.pathOrUri))
            } else {
                val file = File(entry.pathOrUri)
                if (file.length() > 1024 * 1024) {
                    file.inputStream().use { input ->
                        val buf = ByteArray(512 * 1024)
                        val n = input.read(buf)
                        if (n <= 0) "" else String(buf, 0, n, Charsets.UTF_8) +
                            "\n\n--- Preview truncated at 512 KB ---"
                    }
                } else {
                    file.readText(Charsets.UTF_8)
                }
            }
        }
    }

    suspend fun saveTextFile(entry: FileEntry, newContent: String): Result<Unit> =
        withContext(Dispatchers.IO) {
            runCatching {
                if (entry.isSaf) {
                    check(safHelper.writeText(Uri.parse(entry.pathOrUri), newContent)) {
                        "Failed to write SAF file"
                    }
                } else {
                    File(entry.pathOrUri).writeText(newContent, Charsets.UTF_8)
                }
            }
        }

    suspend fun computeChecksums(entry: FileEntry): Result<FileChecksums> =
        withContext(Dispatchers.IO) {
            runCatching {
                val isText = FileFormatters.isTextReadable(entry.name, entry.mimeType)
                if (entry.isSaf) {
                    safHelper.computeChecksums(Uri.parse(entry.pathOrUri), isText)
                } else {
                    val file = File(entry.pathOrUri)
                    val md5 = MessageDigest.getInstance("MD5")
                    val sha256 = MessageDigest.getInstance("SHA-256")
                    var lines = 0
                    var words = 0
                    var inWord = false
                    var totalBytes = 0L
                    file.inputStream().use { input ->
                        val buf = ByteArray(8192)
                        while (true) {
                            val n = input.read(buf)
                            if (n <= 0) break
                            md5.update(buf, 0, n)
                            sha256.update(buf, 0, n)
                            totalBytes += n
                            if (isText && totalBytes <= 1024 * 1024) {
                                for (i in 0 until n) {
                                    val b = buf[i].toInt()
                                    if (b == '\n'.code) lines++
                                    val ws = b == ' '.code || b == '\n'.code || b == '\r'.code || b == '\t'.code
                                    if (!ws && !inWord) {
                                        words++
                                        inWord = true
                                    } else if (ws) {
                                        inWord = false
                                    }
                                }
                            }
                        }
                    }
                    FileChecksums(
                        md5 = md5.digest().joinToString("") { "%02x".format(it) },
                        sha256 = sha256.digest().joinToString("") { "%02x".format(it) },
                        lineCount = if (isText) (if (totalBytes > 0) lines + 1 else 0) else null,
                        wordCount = if (isText) words else null
                    )
                }
            }
        }

    // --- Trash / Recycle Bin ---

    suspend fun moveToTrash(entries: List<FileEntry>): Result<Int> = withContext(Dispatchers.IO) {
        runCatching {
            val currentTrash = loadTrashIndex().toMutableList()
            var count = 0
            for (entry in entries) {
                if (entry.isSaf) {
                    if (safHelper.deleteDocument(Uri.parse(entry.pathOrUri))) count++
                    continue
                }
                val src = File(entry.pathOrUri)
                if (!src.exists()) continue
                val id = UUID.randomUUID().toString()
                val trashTarget = File(trashDir, "${id}_${src.name}")
                val size = if (src.isDirectory) folderSize(src) else src.length()
                val moved = src.renameTo(trashTarget)
                if (!moved) {
                    src.copyRecursively(trashTarget, overwrite = true)
                    src.deleteRecursively()
                }
                currentTrash.add(
                    0,
                    TrashItem(
                        id = id,
                        originalName = entry.name,
                        originalPath = src.absolutePath,
                        trashFilePath = trashTarget.absolutePath,
                        sizeBytes = size,
                        deletedAtMillis = System.currentTimeMillis(),
                        mimeType = entry.mimeType,
                        isDirectory = entry.isDirectory
                    )
                )
                count++
            }
            saveTrashIndex(currentTrash)
            count
        }
    }

    suspend fun listTrashItems(): List<TrashItem> = withContext(Dispatchers.IO) {
        loadTrashIndex().filter { File(it.trashFilePath).exists() }
    }

    suspend fun restoreFromTrash(item: TrashItem): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            val trashFile = File(item.trashFilePath)
            check(trashFile.exists()) { "Trashed item no longer exists" }
            val originalParent = File(item.originalPath).parentFile
            val destParent = if (originalParent != null && originalParent.exists()) {
                originalParent
            } else {
                workspaceRoot
            }
            val dest = resolveUniqueFile(destParent, item.originalName, item.isDirectory)
            if (!trashFile.renameTo(dest)) {
                trashFile.copyRecursively(dest, overwrite = false)
                trashFile.deleteRecursively()
            }
            val updated = loadTrashIndex().filterNot { it.id == item.id }
            saveTrashIndex(updated)
        }
    }

    suspend fun deleteTrashItemPermanently(item: TrashItem): Result<Unit> =
        withContext(Dispatchers.IO) {
            runCatching {
                File(item.trashFilePath).deleteRecursively()
                saveTrashIndex(loadTrashIndex().filterNot { it.id == item.id })
            }
        }

    suspend fun emptyTrash(): Result<Int> = withContext(Dispatchers.IO) {
        runCatching {
            val items = loadTrashIndex()
            items.forEach { File(it.trashFilePath).deleteRecursively() }
            saveTrashIndex(emptyList())
            items.size
        }
    }

    // --- Encrypted Safe Vault ---

    suspend fun listVaultItems(): List<VaultItem> = withContext(Dispatchers.IO) {
        loadVaultIndex().filter { File(it.encryptedFilePath).exists() }
    }

    suspend fun lockFileInVault(entry: FileEntry, pinSecret: String): Result<VaultItem> =
        withContext(Dispatchers.IO) {
            runCatching {
                require(!entry.isDirectory) { "Select individual files to lock in Vault" }
                val id = UUID.randomUUID().toString()
                val encryptedFile = File(vaultDir, "$id.fvault")
                var originalSize = entry.sizeBytes

                if (entry.isSaf) {
                    val uri = Uri.parse(entry.pathOrUri)
                    context.contentResolver.openInputStream(uri)?.use { input ->
                        cryptoManager.encryptToFile(input, encryptedFile, pinSecret)
                    } ?: error("Cannot read file")
                    safHelper.deleteDocument(uri)
                } else {
                    val src = File(entry.pathOrUri)
                    originalSize = src.length()
                    src.inputStream().use { input ->
                        cryptoManager.encryptToFile(input, encryptedFile, pinSecret)
                    }
                    src.delete()
                }

                val item = VaultItem(
                    id = id,
                    originalName = entry.name,
                    encryptedFilePath = encryptedFile.absolutePath,
                    sizeBytes = originalSize,
                    lockedAtMillis = System.currentTimeMillis(),
                    mimeType = entry.mimeType,
                    originalPath = entry.pathOrUri
                )
                val updated = listOf(item) + loadVaultIndex()
                saveVaultIndex(updated)
                item
            }
        }

    suspend fun unlockVaultItemToWorkspace(item: VaultItem, pinSecret: String): Result<FileEntry> =
        withContext(Dispatchers.IO) {
            runCatching {
                val encFile = File(item.encryptedFilePath)
                check(encFile.exists()) { "Encrypted vault file not found" }
                val originalParent = File(item.originalPath).parentFile
                val destParent = if (originalParent != null && originalParent.exists() &&
                    originalParent.canonicalPath.startsWith(workspaceRoot.canonicalPath)
                ) originalParent else workspaceRoot
                val destFile = resolveUniqueFile(destParent, item.originalName, isDir = false)
                destFile.outputStream().use { out ->
                    cryptoManager.decryptFromFile(encFile, out, pinSecret)
                }
                encFile.delete()
                saveVaultIndex(loadVaultIndex().filterNot { it.id == item.id })
                destFile.toFileEntry()
            }
        }

    suspend fun decryptVaultItemToPreviewFile(item: VaultItem, pinSecret: String): Result<FileEntry> =
        withContext(Dispatchers.IO) {
            runCatching {
                val encFile = File(item.encryptedFilePath)
                val tempFile = File(previewCacheDir, "vault_${item.id}_${item.originalName}")
                tempFile.outputStream().use { out ->
                    cryptoManager.decryptFromFile(encFile, out, pinSecret)
                }
                tempFile.toFileEntry()
            }
        }

    suspend fun shredVaultItem(item: VaultItem): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            val file = File(item.encryptedFilePath)
            if (file.exists()) {
                val len = file.length().coerceAtMost(4 * 1024 * 1024).toInt()
                if (len > 0) {
                    file.writeBytes(ByteArray(len))
                }
                file.delete()
            }
            saveVaultIndex(loadVaultIndex().filterNot { it.id == item.id })
        }
    }

    // --- ZIP Archive Support ---

    suspend fun createZipArchive(
        entries: List<FileEntry>,
        destDir: File,
        archiveName: String
    ): Result<FileEntry> = withContext(Dispatchers.IO) {
        runCatching {
            val cleanName = sanitizeName(archiveName).let {
                if (it.endsWith(".zip", ignoreCase = true)) it else "$it.zip"
            }
            val zipFile = resolveUniqueFile(destDir, cleanName, isDir = false)
            ZipOutputStream(FileOutputStream(zipFile)).use { zos ->
                for (entry in entries) {
                    if (entry.isSaf) {
                        if (!entry.isDirectory) {
                            zos.putNextEntry(ZipEntry(entry.name))
                            context.contentResolver.openInputStream(Uri.parse(entry.pathOrUri))?.use {
                                it.copyTo(zos)
                            }
                            zos.closeEntry()
                        }
                    } else {
                        val file = File(entry.pathOrUri)
                        addFileToZip(zos, file, file.name)
                    }
                }
            }
            zipFile.toFileEntry()
        }
    }

    private fun addFileToZip(zos: ZipOutputStream, file: File, entryPath: String) {
        if (file.isDirectory) {
            val children = file.listFiles().orEmpty()
            if (children.isEmpty()) {
                zos.putNextEntry(ZipEntry("$entryPath/"))
                zos.closeEntry()
            } else {
                children.forEach { child ->
                    addFileToZip(zos, child, "$entryPath/${child.name}")
                }
            }
        } else {
            zos.putNextEntry(ZipEntry(entryPath))
            FileInputStream(file).use { it.copyTo(zos) }
            zos.closeEntry()
        }
    }

    suspend fun inspectZipArchive(entry: FileEntry): Result<List<ZipEntryInfo>> =
        withContext(Dispatchers.IO) {
            runCatching {
                val list = mutableListOf<ZipEntryInfo>()
                val stream = if (entry.isSaf) {
                    context.contentResolver.openInputStream(Uri.parse(entry.pathOrUri))
                        ?: error("Cannot open ZIP URI")
                } else {
                    FileInputStream(File(entry.pathOrUri))
                }
                ZipInputStream(stream).use { zis ->
                    var ze = zis.nextEntry
                    while (ze != null) {
                        list.add(
                            ZipEntryInfo(
                                name = ze.name,
                                compressedSize = ze.compressedSize.coerceAtLeast(0L),
                                uncompressedSize = ze.size.coerceAtLeast(0L),
                                isDirectory = ze.isDirectory,
                                lastModifiedMillis = ze.time
                            )
                        )
                        zis.closeEntry()
                        ze = zis.nextEntry
                    }
                }
                list
            }
        }

    suspend fun extractZipArchive(entry: FileEntry, destParentDir: File): Result<FileEntry> =
        withContext(Dispatchers.IO) {
            runCatching {
                val folderName = entry.name.substringBeforeLast('.', entry.name).ifBlank { "Extracted" }
                val destDir = resolveUniqueFile(destParentDir, folderName, isDir = true)
                destDir.mkdirs()
                val destCanonical = destDir.canonicalPath + File.separator

                val stream = if (entry.isSaf) {
                    context.contentResolver.openInputStream(Uri.parse(entry.pathOrUri))
                        ?: error("Cannot open ZIP URI")
                } else {
                    FileInputStream(File(entry.pathOrUri))
                }
                ZipInputStream(stream).use { zis ->
                    var ze = zis.nextEntry
                    while (ze != null) {
                        val outFile = File(destDir, ze.name)
                        // Guard against Zip Slip path traversal
                        check(outFile.canonicalPath.startsWith(destCanonical) || outFile.canonicalPath == destDir.canonicalPath) {
                            "Unsafe ZIP entry path: ${ze.name}"
                        }
                        if (ze.isDirectory) {
                            outFile.mkdirs()
                        } else {
                            outFile.parentFile?.mkdirs()
                            outFile.outputStream().use { out -> zis.copyTo(out) }
                        }
                        zis.closeEntry()
                        ze = zis.nextEntry
                    }
                }
                destDir.toFileEntry()
            }
        }

    // --- Storage Analyzer & Duplicate Scanner ---

    suspend fun computeStorageOverview(): StorageOverview = withContext(Dispatchers.IO) {
        val stat = StatFs(Environment.getDataDirectory().path)
        val total = stat.totalBytes
        val free = stat.availableBytes
        val used = (total - free).coerceAtLeast(0L)

        val breakdown = mutableMapOf<FileCategory, Long>()
        var workspaceBytes = 0L
        var fileCount = 0
        var folderCount = 0

        workspaceRoot.walkTopDown().forEach { f ->
            if (f == workspaceRoot || f.name.startsWith(".")) return@forEach
            if (f.isDirectory) {
                folderCount++
            } else {
                fileCount++
                val size = f.length()
                workspaceBytes += size
                val cat = FileFormatters.categorizeFile(
                    f.name,
                    FileFormatters.guessMimeType(f.name),
                    isDirectory = false
                )
                breakdown[cat] = (breakdown[cat] ?: 0L) + size
            }
        }

        val trashBytes = folderSize(trashDir) - (if (trashIndexFile.exists()) trashIndexFile.length() else 0L)
        val vaultBytes = folderSize(vaultDir) - (if (vaultIndexFile.exists()) vaultIndexFile.length() else 0L)
        val volumes = StorageVolumeScanner.getStorageVolumesStats(context)

        StorageOverview(
            deviceTotalBytes = total,
            deviceFreeBytes = free,
            deviceUsedBytes = used,
            workspaceTotalBytes = workspaceBytes,
            trashTotalBytes = trashBytes.coerceAtLeast(0L),
            vaultTotalBytes = vaultBytes.coerceAtLeast(0L),
            categoryBreakdown = breakdown,
            fileCount = fileCount,
            folderCount = folderCount,
            externalVolumes = volumes
        )
    }

    suspend fun findDuplicates(): List<DuplicateGroup> = withContext(Dispatchers.IO) {
        val files = workspaceRoot.walkTopDown()
            .filter { it.isFile && !it.name.startsWith(".") && it.length() > 0L }
            .toList()
        val bySize = files.groupBy { it.length() }.filter { it.value.size > 1 }
        val groups = mutableListOf<DuplicateGroup>()

        for ((size, candidates) in bySize) {
            val byHash = candidates.groupBy { fileSha256(it) }
            for ((hash, matches) in byHash) {
                if (matches.size > 1) {
                    groups.add(
                        DuplicateGroup(
                            sha256 = hash,
                            sizeBytes = size,
                            files = matches.map { it.toFileEntry() }
                                .sortedByDescending { it.lastModifiedMillis }
                        )
                    )
                }
            }
        }
        groups.sortedByDescending { it.wastedBytes }
    }

    suspend fun findLargeFiles(limit: Int = 20): List<FileEntry> = withContext(Dispatchers.IO) {
        workspaceRoot.walkTopDown()
            .filter { it.isFile && !it.name.startsWith(".") }
            .sortedByDescending { it.length() }
            .take(limit)
            .map { it.toFileEntry() }
            .toList()
    }

    suspend fun findEmptyItems(): List<FileEntry> = withContext(Dispatchers.IO) {
        workspaceRoot.walkTopDown()
            .filter { f ->
                f != workspaceRoot && !f.name.startsWith(".") &&
                    ((f.isDirectory && f.listFiles().isNullOrEmpty()) || (f.isFile && f.length() == 0L))
            }
            .map { it.toFileEntry() }
            .toList()
    }

    // --- Batch Rename ---

    fun previewBatchRename(
        entries: List<FileEntry>,
        prefix: String,
        suffix: String,
        findText: String,
        replaceText: String,
        useNumbering: Boolean,
        startNumber: Int
    ): List<BatchRenamePreview> {
        return entries.mapIndexed { index, entry ->
            val ext = if (!entry.isDirectory && entry.name.contains('.')) {
                ".${entry.name.substringAfterLast('.')}"
            } else ""
            val rawBase = if (!entry.isDirectory && entry.name.contains('.')) {
                entry.name.substringBeforeLast('.')
            } else entry.name
            val replaced = if (findText.isNotEmpty()) rawBase.replace(findText, replaceText) else rawBase
            val numStr = if (useNumbering) "_${(startNumber + index).toString().padStart(3, '0')}" else ""
            val newName = sanitizeName("$prefix$replaced$suffix$numStr$ext")
            BatchRenamePreview(entry = entry, newName = newName)
        }
    }

    suspend fun applyBatchRename(previews: List<BatchRenamePreview>): Result<Int> =
        withContext(Dispatchers.IO) {
            runCatching {
                var renamed = 0
                for (item in previews) {
                    if (item.newName != item.entry.name) {
                        if (renameEntry(item.entry, item.newName).isSuccess) {
                            renamed++
                        }
                    }
                }
                renamed
            }
        }

    // --- Share URI Helper ---

    fun getShareableUri(entry: FileEntry): Uri {
        return if (entry.isSaf) {
            Uri.parse(entry.pathOrUri)
        } else {
            FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                File(entry.pathOrUri)
            )
        }
    }

    // --- Explicit User-Triggered Starter Kit Generator ---

    suspend fun createStarterWorkspace(): Result<Int> = withContext(Dispatchers.IO) {
        runCatching {
            val docsDir = File(workspaceRoot, "Documents").apply { mkdirs() }
            val codeDir = File(workspaceRoot, "Projects").apply { mkdirs() }
            val mediaDir = File(workspaceRoot, "Media").apply { mkdirs() }
            val archivesDir = File(workspaceRoot, "Archives").apply { mkdirs() }

            val readme = File(docsDir, "Folio_Guide.md")
            readme.writeText(
                """
                # Folio Workspace Guide
                
                Welcome to your local workspace! Everything here lives in real Android storage.
                
                ## Capabilities You Can Test Right Now
                - Tap any text, Markdown, JSON, CSV, or Kotlin file to view & edit it.
                - Long-press items for batch Copy, Move, Zip, Batch Rename, or Vault Lock.
                - Open **Clean** to scan SHA-256 duplicate files or manage the Trash bin.
                - Mount external device folders (Downloads, Documents) via **+ Mount Folder**.
                """.trimIndent()
            )

            val dataset = File(docsDir, "Q4_Expenses.csv")
            dataset.writeText(
                "Date,Category,Item,Amount_USD\n2026-11-01,Cloud,Compute Node,142.50\n2026-11-08,Hardware,NVMe Enclosure,68.00\n2026-11-15,Software,Domain Renewal,18.99\n"
            )

            val config = File(codeDir, "manifest.json")
            config.writeText(
                """
                {
                  "project": "folio-sync-agent",
                  "version": "2.4.0",
                  "checksumMode": "SHA-256",
                  "compression": "DEFLATE",
                  "features": ["saf-mount", "aes-gcm-vault", "batch-renamer"]
                }
                """.trimIndent()
            )

            val kotlinSample = File(codeDir, "ChecksumUtil.kt")
            kotlinSample.writeText(
                """
                package dev.folio.sample

                import java.security.MessageDigest

                fun sha256(bytes: ByteArray): String {
                    return MessageDigest.getInstance("SHA-256")
                        .digest(bytes)
                        .joinToString("") { "%02x".format(it) }
                }
                """.trimIndent()
            )

            // Create an authentic local PNG artwork file for image viewer testing
            val pngFile = File(mediaDir, "palette_card.png")
            val bmp = Bitmap.createBitmap(640, 400, Bitmap.Config.ARGB_8888)
            val canvas = Canvas(bmp)
            canvas.drawColor(Color.parseColor("#153B82"))
            val paint = Paint(Paint.ANTI_ALIAS_FLAG)
            paint.color = Color.parseColor("#FBBF24")
            canvas.drawCircle(210f, 200f, 90f, paint)
            paint.color = Color.parseColor("#FFFFFF")
            canvas.drawRoundRect(320f, 110f, 520f, 290f, 28f, 28f, paint)
            pngFile.outputStream().use { bmp.compress(Bitmap.CompressFormat.PNG, 100, it) }
            bmp.recycle()

            // Create a duplicate copy in Workspace root to demonstrate the Duplicate Scanner
            val dupCopy = File(workspaceRoot, "Folio_Guide_Backup.md")
            readme.copyTo(dupCopy, overwrite = true)

            // Create an empty temp file to demonstrate Empty Item Cleanup
            File(workspaceRoot, "draft_scratch.tmp").writeText("")

            // Create a real ZIP archive containing the docs & code files
            val bundleZip = File(archivesDir, "project_bundle.zip")
            ZipOutputStream(FileOutputStream(bundleZip)).use { zos ->
                listOf(readme, dataset, config, kotlinSample).forEach { f ->
                    zos.putNextEntry(ZipEntry(f.name))
                    f.inputStream().use { it.copyTo(zos) }
                    zos.closeEntry()
                }
            }
            8
        }
    }

    // --- Internal Helpers ---

    private fun File.toFileEntry(): FileEntry {
        val isDir = isDirectory
        val mime = if (isDir) "vnd.android.document/directory" else FileFormatters.guessMimeType(name)
        val count = if (isDir) listFiles()?.count { !it.name.startsWith(".") } else null
        return FileEntry(
            id = absolutePath,
            name = name,
            pathOrUri = absolutePath,
            isDirectory = isDir,
            sizeBytes = if (isDir) 0L else length(),
            lastModifiedMillis = lastModified(),
            mimeType = mime,
            category = FileFormatters.categorizeFile(name, mime, isDir),
            isSaf = false,
            childCount = count,
            extension = if (isDir) "" else extension
        )
    }

    private fun resolveUniqueFile(parent: File, desiredName: String, isDir: Boolean): File {
        var candidate = File(parent, desiredName)
        if (!candidate.exists()) return candidate
        val base = if (isDir || !desiredName.contains('.')) desiredName else desiredName.substringBeforeLast('.')
        val ext = if (isDir || !desiredName.contains('.')) "" else ".${desiredName.substringAfterLast('.')}"
        var index = 1
        while (candidate.exists()) {
            candidate = File(parent, "$base ($index)$ext")
            index++
        }
        return candidate
    }

    private fun sanitizeName(name: String): String {
        return name.trim().replace(Regex("[/\\\\:*?\"<>|]"), "_").ifBlank { "untitled" }
    }

    private fun folderSize(dir: File): Long {
        if (!dir.exists()) return 0L
        return dir.walkTopDown().filter { it.isFile }.sumOf { it.length() }
    }

    private fun fileSha256(file: File): String {
        val digest = MessageDigest.getInstance("SHA-256")
        file.inputStream().use { input ->
            val buf = ByteArray(8192)
            while (true) {
                val n = input.read(buf)
                if (n <= 0) break
                digest.update(buf, 0, n)
            }
        }
        return digest.digest().joinToString("") { "%02x".format(it) }
    }

    private fun loadTrashIndex(): List<TrashItem> {
        if (!trashIndexFile.exists()) return emptyList()
        return runCatching {
            val arr = JSONArray(trashIndexFile.readText())
            buildList {
                for (i in 0 until arr.length()) {
                    val o = arr.getJSONObject(i)
                    add(
                        TrashItem(
                            id = o.getString("id"),
                            originalName = o.getString("originalName"),
                            originalPath = o.getString("originalPath"),
                            trashFilePath = o.getString("trashFilePath"),
                            sizeBytes = o.getLong("sizeBytes"),
                            deletedAtMillis = o.getLong("deletedAtMillis"),
                            mimeType = o.optString("mimeType", "application/octet-stream"),
                            isDirectory = o.optBoolean("isDirectory", false)
                        )
                    )
                }
            }
        }.getOrDefault(emptyList())
    }

    private fun saveTrashIndex(items: List<TrashItem>) {
        val arr = JSONArray()
        items.forEach { item ->
            arr.put(
                JSONObject().apply {
                    put("id", item.id)
                    put("originalName", item.originalName)
                    put("originalPath", item.originalPath)
                    put("trashFilePath", item.trashFilePath)
                    put("sizeBytes", item.sizeBytes)
                    put("deletedAtMillis", item.deletedAtMillis)
                    put("mimeType", item.mimeType)
                    put("isDirectory", item.isDirectory)
                }
            )
        }
        trashIndexFile.writeText(arr.toString())
    }

    private fun loadVaultIndex(): List<VaultItem> {
        if (!vaultIndexFile.exists()) return emptyList()
        return runCatching {
            val arr = JSONArray(vaultIndexFile.readText())
            buildList {
                for (i in 0 until arr.length()) {
                    val o = arr.getJSONObject(i)
                    add(
                        VaultItem(
                            id = o.getString("id"),
                            originalName = o.getString("originalName"),
                            encryptedFilePath = o.getString("encryptedFilePath"),
                            sizeBytes = o.getLong("sizeBytes"),
                            lockedAtMillis = o.getLong("lockedAtMillis"),
                            mimeType = o.optString("mimeType", "application/octet-stream"),
                            originalPath = o.optString("originalPath", "")
                        )
                    )
                }
            }
        }.getOrDefault(emptyList())
    }

    private fun saveVaultIndex(items: List<VaultItem>) {
        val arr = JSONArray()
        items.forEach { item ->
            arr.put(
                JSONObject().apply {
                    put("id", item.id)
                    put("originalName", item.originalName)
                    put("encryptedFilePath", item.encryptedFilePath)
                    put("sizeBytes", item.sizeBytes)
                    put("lockedAtMillis", item.lockedAtMillis)
                    put("mimeType", item.mimeType)
                    put("originalPath", item.originalPath)
                }
            )
        }
        vaultIndexFile.writeText(arr.toString())
    }
}
