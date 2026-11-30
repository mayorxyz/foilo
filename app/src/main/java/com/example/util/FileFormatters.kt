package com.example.util

import android.webkit.MimeTypeMap
import com.example.model.FileCategory
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.ln
import kotlin.math.pow

object FileFormatters {

    fun formatBytes(bytes: Long): String {
        if (bytes < 0) return "0 B"
        if (bytes < 1024) return "$bytes B"
        val exp = (ln(bytes.toDouble()) / ln(1024.0)).toInt().coerceAtMost(4)
        val unit = listOf("B", "KB", "MB", "GB", "TB")[exp]
        val value = bytes / 1024.0.pow(exp.toDouble())
        return if (value >= 100) {
            String.format(Locale.US, "%.0f %s", value, unit)
        } else if (value >= 10) {
            String.format(Locale.US, "%.1f %s", value, unit)
        } else {
            String.format(Locale.US, "%.2f %s", value, unit)
        }
    }

    fun formatTimestamp(millis: Long): String {
        if (millis <= 0L) return "Unknown"
        val now = System.currentTimeMillis()
        val diff = now - millis
        return when {
            diff in 0 until 60_000 -> "Just now"
            diff in 60_000 until 3_600_000 -> "${diff / 60_000}m ago"
            diff in 3_600_000 until 86_400_000 -> "${diff / 3_600_000}h ago"
            else -> SimpleDateFormat("MMM d, yyyy · HH:mm", Locale.getDefault()).format(Date(millis))
        }
    }

    fun formatShortDate(millis: Long): String {
        if (millis <= 0L) return "—"
        return SimpleDateFormat("MMM d, HH:mm", Locale.getDefault()).format(Date(millis))
    }

    fun guessMimeType(fileName: String): String {
        val ext = fileName.substringAfterLast('.', "").lowercase(Locale.US)
        if (ext.isEmpty()) return "application/octet-stream"
        return when (ext) {
            "md", "markdown" -> "text/markdown"
            "json" -> "application/json"
            "csv" -> "text/csv"
            "kt", "kts" -> "text/x-kotlin"
            "java" -> "text/x-java"
            "xml" -> "application/xml"
            "yaml", "yml" -> "application/yaml"
            "toml" -> "application/toml"
            "py" -> "text/x-python"
            "js", "ts", "tsx", "jsx" -> "text/javascript"
            "sh" -> "text/x-shellscript"
            "log", "txt", "ini", "conf", "env", "gradle", "pro" -> "text/plain"
            "zip" -> "application/zip"
            "pdf" -> "application/pdf"
            else -> MimeTypeMap.getSingleton().getMimeTypeFromExtension(ext)
                ?: "application/octet-stream"
        }
    }

    fun formatDuration(millis: Long): String {
        val totalSeconds = (millis / 1000L).coerceAtLeast(0L)
        val hours = totalSeconds / 3600L
        val minutes = (totalSeconds % 3600L) / 60L
        val seconds = totalSeconds % 60L
        return if (hours > 0) {
            String.format(Locale.US, "%d:%02d:%02d", hours, minutes, seconds)
        } else {
            String.format(Locale.US, "%02d:%02d", minutes, seconds)
        }
    }

    fun categorizeFile(name: String, mimeType: String, isDirectory: Boolean): FileCategory {
        if (isDirectory) return FileCategory.FOLDER
        val ext = name.substringAfterLast('.', "").lowercase(Locale.US)
        val lowerMime = mimeType.lowercase(Locale.US)

        if (ext == "apk" || lowerMime == "application/vnd.android.package-archive") {
            return FileCategory.APPS
        }
        if (ext in CODE_EXTENSIONS) return FileCategory.CODE
        if (ext in ARCHIVE_EXTENSIONS || lowerMime.contains("zip") || lowerMime.contains("archive") || lowerMime.contains("tar") || lowerMime.contains("gzip")) {
            return FileCategory.ARCHIVE
        }
        if (lowerMime.startsWith("image/") || ext in IMAGE_EXTENSIONS) return FileCategory.IMAGE
        if (lowerMime.startsWith("video/") || ext in VIDEO_EXTENSIONS) return FileCategory.VIDEO
        if (lowerMime.startsWith("audio/") || ext in AUDIO_EXTENSIONS) return FileCategory.AUDIO
        if (ext in DOC_EXTENSIONS || lowerMime.startsWith("text/") || lowerMime.contains("pdf") || lowerMime.contains("document") || lowerMime.contains("spreadsheet")) {
            return FileCategory.DOCUMENT
        }
        return FileCategory.OTHER
    }

    fun isTextReadable(name: String, mimeType: String): Boolean {
        val ext = name.substringAfterLast('.', "").lowercase(Locale.US)
        val lowerMime = mimeType.lowercase(Locale.US)
        return lowerMime.startsWith("text/") ||
            lowerMime == "application/json" ||
            lowerMime == "application/xml" ||
            lowerMime == "application/yaml" ||
            ext in CODE_EXTENSIONS ||
            ext in TEXT_DOC_EXTENSIONS
    }

    private val CODE_EXTENSIONS = setOf(
        "kt", "kts", "java", "py", "js", "ts", "tsx", "jsx", "json", "xml",
        "html", "css", "scss", "yaml", "yml", "toml", "sh", "bash", "sql",
        "c", "cpp", "h", "hpp", "rs", "go", "dart", "gradle", "properties", "pro"
    )
    private val TEXT_DOC_EXTENSIONS = setOf("txt", "md", "markdown", "csv", "log", "ini", "conf", "env", "rtf")
    private val DOC_EXTENSIONS = setOf("pdf", "doc", "docx", "xls", "xlsx", "ppt", "pptx", "odt") + TEXT_DOC_EXTENSIONS
    private val IMAGE_EXTENSIONS = setOf("jpg", "jpeg", "png", "webp", "gif", "bmp", "heic", "heif", "svg")
    private val VIDEO_EXTENSIONS = setOf("mp4", "mkv", "webm", "mov", "avi", "3gp", "m4v")
    private val AUDIO_EXTENSIONS = setOf("mp3", "wav", "ogg", "flac", "aac", "m4a", "opus")
    private val ARCHIVE_EXTENSIONS = setOf("zip", "jar", "tar", "gz", "7z", "rar")
}
