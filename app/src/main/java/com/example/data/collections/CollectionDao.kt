package com.example.data.collections

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import kotlinx.coroutines.flow.Flow

@Dao
interface CollectionDao {
    @Transaction
    @Query("SELECT * FROM collections ORDER BY isPinnedToHome DESC, createdAtMillis DESC")
    fun observeCollectionsWithItems(): Flow<List<CollectionWithItems>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertCollection(collection: CollectionEntity): Long

    @Query("UPDATE collections SET name = :newName WHERE id = :id")
    suspend fun renameCollection(id: Long, newName: String)

    @Query("UPDATE collections SET isPinnedToHome = :pinned WHERE id = :id")
    suspend fun setPinned(id: Long, pinned: Boolean)

    @Query("DELETE FROM collections WHERE id = :id")
    suspend fun deleteCollectionById(id: Long)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertCollectionItem(item: CollectionItemEntity)

    @Query("DELETE FROM collection_items WHERE collectionId = :collectionId AND entryId = :entryId")
    suspend fun removeCollectionItem(collectionId: Long, entryId: String)
}
