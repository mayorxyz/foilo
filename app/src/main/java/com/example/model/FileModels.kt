package com.example.model

enum class FileCategory(val label: String) {
    FOLDER("Folders"),
    DOCUMENT("Docs"),
    IMAGE("Images"),
    VIDEO("Video"),
    AUDIO("Audio"),
    ARCHIVE("Archives"),
    CODE("Code"),
    APPS("Apps"),
    OTHER("Other")
}

enum class SortOption(val label: String) {
    NAME_ASC("Name (A–Z)"),
    NAME_DESC("Name (Z–A)"),
    DATE_DESC("Newest first"),
    SIZE_DESC("Largest first"),
    TYPE_ASC("Type")
}

enum class DateRangeFilter(val label: String) {
    ANY("Any time"),
    TODAY("Today"),
    LAST_7_DAYS("Last 7d"),
    LAST_30_DAYS("Last 30d"),
    OLDER_THAN_30_DAYS("> 30d old")
}

enum class SizeRangeFilter(val label: String) {
    ANY("Any size"),
    UNDER_1MB("< 1 MB"),
    ONE_TO_50MB("1–50 MB"),
    OVER_50MB("> 50 MB")
}

enum class ViewMode {
    LIST,
    GRID
}

enum class ThemeMode(val label: String) {
    SYSTEM("System"),
    LIGHT("Light"),
    DARK("Dark")
}

enum class VaultAuthMode(val label: String) {
    PIN("PIN"),
    PATTERN("Pattern")
}

enum class ClipboardAction {
    COPY,
    MOVE
}

data class MountedRoot(
    val id: String,
    val label: String,
    val isSaf: Boolean,
    val treeUriString: String? = null
)

data class BreadcrumbItem(
    val label: String,
    val pathOrUri: String,
    val isSaf: Boolean,
    val treeUriString: String? = null
)

data class FileEntry(
    val id: String,
    val name: String,
    val pathOrUri: String,
    val isDirectory: Boolean,
    val sizeBytes: Long,
    val lastModifiedMillis: Long,
    val mimeType: String,
    val category: FileCategory,
    val isSaf: Boolean = false,
    val treeUriString: String? = null,
    val childCount: Int? = null,
    val extension: String = ""
)

data class ClipboardState(
    val action: ClipboardAction,
    val items: List<FileEntry>
)

data class ExternalVolumeStat(
    val id: String,
    val description: String,
    val isRemovable: Boolean,
    val isPrimary: Boolean,
    val state: String,
    val totalBytes: Long,
    val freeBytes: Long,
    val usedBytes: Long
)

data class StorageOverview(
    val deviceTotalBytes: Long = 0L,
    val deviceFreeBytes: Long = 0L,
    val deviceUsedBytes: Long = 0L,
    val workspaceTotalBytes: Long = 0L,
    val trashTotalBytes: Long = 0L,
    val vaultTotalBytes: Long = 0L,
    val categoryBreakdown: Map<FileCategory, Long> = emptyMap(),
    val fileCount: Int = 0,
    val folderCount: Int = 0,
    val externalVolumes: List<ExternalVolumeStat> = emptyList()
)

data class DuplicateGroup(
    val sha256: String,
    val sizeBytes: Long,
    val files: List<FileEntry>
) {
    val wastedBytes: Long
        get() = if (files.size > 1) sizeBytes * (files.size - 1) else 0L
}

enum class JunkCategory(val label: String) {
    TEMP_BACKUP("Temp & Backup (.tmp, .bak)"),
    CACHE_LOGS("Cache & Logs (.cache, .log)"),
    THUMBNAILS_APP_CACHE("Thumbnails & Preview Cache")
}

data class JunkGroup(
    val category: JunkCategory,
    val items: List<FileEntry>
) {
    val totalBytes: Long get() = items.sumOf { it.sizeBytes }
}

enum class MediaCleanupCategory(val label: String) {
    SCREENSHOTS("Screenshots"),
    MESSAGING_MEDIA("Messaging Media"),
    OLD_DOWNLOADS("Old Downloads (> 30d)")
}

data class MediaCleanupGroup(
    val category: MediaCleanupCategory,
    val items: List<FileEntry>
) {
    val totalBytes: Long get() = items.sumOf { it.sizeBytes }
}

data class BlurryPhotoCandidate(
    val entry: FileEntry,
    val laplacianVariance: Double
)

data class UnusedAppInfo(
    val packageName: String,
    val appName: String,
    val lastUsedMillis: Long,
    val daysSinceUsed: Int,
    val appSizeBytes: Long
)

data class TrashItem(
    val id: String,
    val originalName: String,
    val originalPath: String,
    val trashFilePath: String,
    val sizeBytes: Long,
    val deletedAtMillis: Long,
    val mimeType: String,
    val isDirectory: Boolean
)

data class VaultItem(
    val id: String,
    val originalName: String,
    val encryptedFilePath: String,
    val sizeBytes: Long,
    val lockedAtMillis: Long,
    val mimeType: String,
    val originalPath: String
)

data class ZipEntryInfo(
    val name: String,
    val compressedSize: Long,
    val uncompressedSize: Long,
    val isDirectory: Boolean,
    val lastModifiedMillis: Long
)

data class FileChecksums(
    val md5: String,
    val sha256: String,
    val lineCount: Int? = null,
    val wordCount: Int? = null
)

data class RecentActivity(
    val id: String,
    val title: String,
    val action: String,
    val timestampMillis: Long,
    val pathOrUri: String,
    val category: FileCategory,
    val isSaf: Boolean = false
)

data class BatchRenamePreview(
    val entry: FileEntry,
    val newName: String
)
