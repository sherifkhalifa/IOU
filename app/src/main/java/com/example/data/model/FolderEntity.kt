package com.example.data.model

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "iou_folder")
data class FolderEntity(
    @PrimaryKey(autoGenerate = true)
    @ColumnInfo(name = "id")
    val id: Long = 0,

    @ColumnInfo(name = "name")
    val name: String,

    @ColumnInfo(name = "color_index")
    val colorIndex: Int = 0,

    @ColumnInfo(name = "icon_index", defaultValue = "0")
    val iconIndex: Int = 0,

    @ColumnInfo(name = "parent_folder_id")
    val parentFolderId: Long? = null,

    @ColumnInfo(name = "person_id", defaultValue = "0")
    val personId: Long = 0L,

    @ColumnInfo(name = "is_pinned", defaultValue = "0")
    val isPinned: Boolean = false,

    @ColumnInfo(name = "is_pinned_bottom", defaultValue = "0")
    val isPinnedBottom: Boolean = false,

    @ColumnInfo(name = "is_archived", defaultValue = "0")
    val isArchived: Boolean = false,

    @ColumnInfo(name = "is_deleted", defaultValue = "0")
    val isDeleted: Boolean = false,

    @ColumnInfo(name = "deleted_timestamp", defaultValue = "0")
    val deletedTimestamp: Long = 0L
)
