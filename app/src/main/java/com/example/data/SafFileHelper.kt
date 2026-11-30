package com.example.data

import android.content.Context
import android.net.Uri
import android.provider.DocumentsContract
import android.provider.OpenableColumns
import com.example.model.FileCategory
import com.example.model.FileChecksums
import com.example.model.FileEntry
import com.example.util.FileFormatters
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.InputStream
import java.security.MessageDigest

class SafFileHelper(private val context: Context) {

    private val resolver get() = context.contentResolver

    fun resolveTreeDisplayName(treeUri: Uri): String {
        val docId = DocumentsContract.getTreeDocumentId(treeUri)
        val docUri = DocumentsContract.buildDocumentUriUsingTree(treeUri, docId)
        resolver.query(
            docUri,
            arrayOf(DocumentsContract.Document.COLUMN_DISPLAY_NAME),
            null,
            null,
            null
        )?.use { cursor ->
            if (cursor.moveToFirst()) {
                val name = cursor.getString(0)
                if (!name.isNullOrBlank()) return name
            }
        }
        return docId.substringAfterLast(':').ifBlank { "Mounted Folder" }
    }

    fun getRootDocumentUri(treeUri: Uri): Uri {
        val docId = DocumentsContract.getTreeDocumentId(treeUri)
        return DocumentsContract.buildDocumentUriUsingTree(treeUri, docId)
    }

    suspend fun listChildren(treeUri: Uri, parentDocUri: Uri): List<FileEntry> =
        withContext(Dispatchers.IO) {
            val parentDocId = DocumentsContract.getDocumentId(parentDocUri)
            val childrenUri = DocumentsContract.buildChildDocumentsUriUsingTree(treeUri, parentDocId)
            val projection = arrayOf(
                DocumentsContract.Document.COLUMN_DOCUMENT_ID,
                DocumentsContract.Document.COLUMN_DISPLAY_NAME,
                DocumentsContract.Document.COLUMN_MIME_TYPE,
                DocumentsContract.Document.COLUMN_SIZE,
                DocumentsContract.Document.COLUMN_LAST_MODIFIED
            )
            val entries = mutableListOf<FileEntry>()
            runCatching {
                resolver.query(childrenUri, projection, null, null, null)?.use { cursor ->
                    val idIdx = cursor.getColumnIndex(DocumentsContract.Document.COLUMN_DOCUMENT_ID)
                    val nameIdx = cursor.getColumnIndex(DocumentsContract.Document.COLUMN_DISPLAY_NAME)
                    val mimeIdx = cursor.getColumnIndex(DocumentsContract.Document.COLUMN_MIME_TYPE)
                    val sizeIdx = cursor.getColumnIndex(DocumentsContract.Document.COLUMN_SIZE)
                    val modIdx = cursor.getColumnIndex(DocumentsContract.Document.COLUMN_LAST_MODIFIED)

                    while (cursor.moveToNext()) {
                        val childId = cursor.getString(idIdx) ?: continue
                        val name = cursor.getString(nameIdx) ?: "Unnamed"
                        val mime = cursor.getString(mimeIdx) ?: "application/octet-stream"
                        val size = if (sizeIdx >= 0 && !cursor.isNull(sizeIdx)) cursor.getLong(sizeIdx) else 0L
                        val modified = if (modIdx >= 0 && !cursor.isNull(modIdx)) cursor.getLong(modIdx) else 0L
                        val isDir = mime == DocumentsContract.Document.MIME_TYPE_DIR
                        val childDocUri = DocumentsContract.buildDocumentUriUsingTree(treeUri, childId)
                        val resolvedMime = if (isDir) mime else if (mime == "application/octet-stream") {
                            FileFormatters.guessMimeType(name)
                        } else mime

                        entries.add(
                            FileEntry(
                                id = childDocUri.toString(),
                                name = name,
                                pathOrUri = childDocUri.toString(),
                                isDirectory = isDir,
                                sizeBytes = size,
                                lastModifiedMillis = modified,
                                mimeType = resolvedMime,
                                category = FileFormatters.categorizeFile(name, resolvedMime, isDir),
                                isSaf = true,
                                treeUriString = treeUri.toString(),
                                extension = if (isDir) "" else name.substringAfterLast('.', "")
                            )
                        )
                    }
                }
            }
            entries
        }

    suspend fun createDirectory(treeUri: Uri, parentDocUri: Uri, name: String): FileEntry? =
        withContext(Dispatchers.IO) {
            runCatching {
                val created = DocumentsContract.createDocument(
                    resolver,
                    parentDocUri,
                    DocumentsContract.Document.MIME_TYPE_DIR,
                    name
                ) ?: return@withContext null
                FileEntry(
                    id = created.toString(),
                    name = name,
                    pathOrUri = created.toString(),
                    isDirectory = true,
                    sizeBytes = 0L,
                    lastModifiedMillis = System.currentTimeMillis(),
                    mimeType = DocumentsContract.Document.MIME_TYPE_DIR,
                    category = FileCategory.FOLDER,
                    isSaf = true,
                    treeUriString = treeUri.toString()
                )
            }.getOrNull()
        }

    suspend fun createFile(
        treeUri: Uri,
        parentDocUri: Uri,
        name: String,
        mimeType: String,
        content: ByteArray
    ): FileEntry? = withContext(Dispatchers.IO) {
        runCatching {
            val created = DocumentsContract.createDocument(resolver, parentDocUri, mimeType, name)
                ?: return@withContext null
            resolver.openOutputStream(created)?.use { it.write(content) }
            FileEntry(
                id = created.toString(),
                name = name,
                pathOrUri = created.toString(),
                isDirectory = false,
                sizeBytes = content.size.toLong(),
                lastModifiedMillis = System.currentTimeMillis(),
                mimeType = mimeType,
                category = FileFormatters.categorizeFile(name, mimeType, false),
                isSaf = true,
                treeUriString = treeUri.toString(),
                extension = name.substringAfterLast('.', "")
            )
        }.getOrNull()
    }

    suspend fun renameDocument(docUri: Uri, newName: String): Uri? =
        withContext(Dispatchers.IO) {
            runCatching {
                DocumentsContract.renameDocument(resolver, docUri, newName)
            }.getOrNull()
        }

    suspend fun deleteDocument(docUri: Uri): Boolean =
        withContext(Dispatchers.IO) {
            runCatching {
                DocumentsContract.deleteDocument(resolver, docUri)
            }.getOrDefault(false)
        }

    suspend fun readText(docUri: Uri, maxBytes: Int = 512 * 1024): String =
        withContext(Dispatchers.IO) {
            resolver.openInputStream(docUri)?.use { input ->
                val buffer = ByteArray(maxBytes)
                val read = input.read(buffer)
                if (read <= 0) "" else String(buffer, 0, read, Charsets.UTF_8)
            } ?: ""
        }

    suspend fun writeText(docUri: Uri, text: String): Boolean =
        withContext(Dispatchers.IO) {
            runCatching {
                resolver.openOutputStream(docUri, "wt")?.use { out ->
                    out.write(text.toByteArray(Charsets.UTF_8))
                }
                true
            }.getOrDefault(false)
        }

    suspend fun copyUriToFile(sourceUri: Uri, destFile: File): Boolean =
        withContext(Dispatchers.IO) {
            runCatching {
                resolver.openInputStream(sourceUri)?.use { input ->
                    destFile.outputStream().use { output ->
                        input.copyTo(output)
                    }
                } ?: return@withContext false
                true
            }.getOrDefault(false)
        }

    suspend fun copyStreamToSaf(
        input: InputStream,
        treeUri: Uri,
        parentDocUri: Uri,
        name: String,
        mimeType: String
    ): FileEntry? = withContext(Dispatchers.IO) {
        runCatching {
            val created = DocumentsContract.createDocument(resolver, parentDocUri, mimeType, name)
                ?: return@withContext null
            var bytesWritten = 0L
            resolver.openOutputStream(created)?.use { output ->
                bytesWritten = input.copyTo(output)
            }
            FileEntry(
                id = created.toString(),
                name = name,
                pathOrUri = created.toString(),
                isDirectory = false,
                sizeBytes = bytesWritten,
                lastModifiedMillis = System.currentTimeMillis(),
                mimeType = mimeType,
                category = FileFormatters.categorizeFile(name, mimeType, false),
                isSaf = true,
                treeUriString = treeUri.toString(),
                extension = name.substringAfterLast('.', "")
            )
        }.getOrNull()
    }

    fun queryDisplayNameAndSize(uri: Uri): Pair<String, Long> {
        var name = "imported_file"
        var size = 0L
        runCatching {
            resolver.query(uri, null, null, null, null)?.use { cursor ->
                if (cursor.moveToFirst()) {
                    val nameIdx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                    val sizeIdx = cursor.getColumnIndex(OpenableColumns.SIZE)
                    if (nameIdx >= 0) name = cursor.getString(nameIdx) ?: name
                    if (sizeIdx >= 0 && !cursor.isNull(sizeIdx)) size = cursor.getLong(sizeIdx)
                }
            }
        }
        return name to size
    }

    suspend fun computeChecksums(docUri: Uri, isText: Boolean): FileChecksums =
        withContext(Dispatchers.IO) {
            val md5 = MessageDigest.getInstance("MD5")
            val sha256 = MessageDigest.getInstance("SHA-256")
            var lines = 0
            var words = 0
            var inWord = false
            var totalBytes = 0L
            resolver.openInputStream(docUri)?.use { input ->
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
