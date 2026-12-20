package com.example.data.model

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "person",
    indices = [
        Index(value = ["phone", "address"], name = "idx_person_search"),
        Index(value = ["name"], name = "name_index"),
        Index(value = ["is_deleted", "folder_id"], name = "idx_person_filter")
    ]
)
data class PersonEntity(
    @PrimaryKey(autoGenerate = true)
    @ColumnInfo(name = "id")
    val id: Long = 0,

    @ColumnInfo(name = "name")
    val name: String,

    @ColumnInfo(name = "profile_img_color_index")
    val profileImgColorIndex: Int = 0,

    @ColumnInfo(name = "address")
    val address: String? = null,

    @ColumnInfo(name = "phone")
    val phone: String? = null,

    @ColumnInfo(name = "folder_id", defaultValue = "0")
    val folderId: Long = 0,

    @ColumnInfo(name = "is_pinned", defaultValue = "0")
    val isPinned: Boolean = false,

    @ColumnInfo(name = "is_pinned_bottom", defaultValue = "0")
    val isPinnedBottom: Boolean = false,

    @ColumnInfo(name = "is_favorite", defaultValue = "0")
    val isFavorite: Boolean = false,

    @ColumnInfo(name = "is_archived", defaultValue = "0")
    val isArchived: Boolean = false,

    @ColumnInfo(name = "is_deleted", defaultValue = "0")
    val isDeleted: Boolean = false,

    @ColumnInfo(name = "deleted_timestamp", defaultValue = "0")
    val deletedTimestamp: Long = 0L,

    @ColumnInfo(name = "created_at", defaultValue = "0")
    val createdAt: Long = 0L,

    @ColumnInfo(name = "auto_delete_days", defaultValue = "0")
    val autoDeleteDays: Int = 0
)
