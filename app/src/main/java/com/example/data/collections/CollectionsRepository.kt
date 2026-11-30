package com.example.data.collections

import com.example.model.FileCategory
import com.example.model.FileEntry
import kotlinx.coroutines.flow.Flow

class CollectionsRepository(private val dao: CollectionDao) {

    val collections: Flow<List<CollectionWithItems>> = dao.observeCollectionsWithItems()

    suspend fun createCollection(name: String, pinToHome: Boolean = false): Long {
        val clean = name.trim().ifBlank { "Untitled Collection" }
        return dao.insertCollection(
            CollectionEntity(
                name = clean,
                isPinnedToHome = pinToHome
            )
        )
    }

    suspend fun renameCollection(id: Long, newName: String) {
        val clean = newName.trim()
        if (clean.isNotEmpty()) {
            dao.renameCollection(id, clean)
        }
    }

    suspend fun setPinned(id: Long, pinned: Boolean) {
        dao.setPinned(id, pinned)
    }

    suspend fun deleteCollection(id: Long) {
        dao.deleteCollectionById(id)
    }

    suspend fun addEntriesToCollection(collectionId: Long, entries: List<FileEntry>) {
        entries.forEach { entry ->
            dao.insertCollectionItem(
                CollectionItemEntity(
                    collectionId = collectionId,
                    entryId = entry.id,
                    name = entry.name,
                    pathOrUri = entry.pathOrUri,
                    isDirectory = entry.isDirectory,
                    isSaf = entry.isSaf,
                    treeUriString = entry.treeUriString,
                    mimeType = entry.mimeType,
                    categoryName = entry.category.name,
                    sizeBytes = entry.sizeBytes,
                    lastModifiedMillis = entry.lastModifiedMillis
                )
            )
        }
    }

    suspend fun removeItemFromCollection(collectionId: Long, entryId: String) {
        dao.removeCollectionItem(collectionId, entryId)
    }
}

fun CollectionItemEntity.toFileEntry(): FileEntry {
    val category = FileCategory.entries.find { it.name == categoryName } ?: FileCategory.OTHER
    return FileEntry(
        id = entryId,
        name = name,
        pathOrUri = pathOrUri,
        isDirectory = isDirectory,
        sizeBytes = sizeBytes,
        lastModifiedMillis = lastModifiedMillis,
        mimeType = mimeType,
        category = category,
        isSaf = isSaf,
        treeUriString = treeUriString,
        extension = if (isDirectory) "" else name.substringAfterLast('.', "")
    )
}
