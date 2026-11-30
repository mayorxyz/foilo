package com.example.data.collections

import androidx.room.Embedded
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import androidx.room.Relation

@Entity(tableName = "collections")
data class CollectionEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val name: String,
    val colorHex: Long = 0xFF1A47B8L,
    val isPinnedToHome: Boolean = false,
    val createdAtMillis: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "collection_items",
    primaryKeys = ["collectionId", "entryId"],
    foreignKeys = [
        ForeignKey(
            entity = CollectionEntity::class,
            parentColumns = ["id"],
            childColumns = ["collectionId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("collectionId")]
)
data class CollectionItemEntity(
    val collectionId: Long,
    val entryId: String,
    val name: String,
    val pathOrUri: String,
    val isDirectory: Boolean,
    val isSaf: Boolean,
    val treeUriString: String?,
    val mimeType: String,
    val categoryName: String,
    val sizeBytes: Long,
    val lastModifiedMillis: Long,
    val addedAtMillis: Long = System.currentTimeMillis()
)

data class CollectionWithItems(
    @Embedded val collection: CollectionEntity,
    @Relation(
        parentColumn = "id",
        entityColumn = "collectionId"
    )
    val items: List<CollectionItemEntity>
)
