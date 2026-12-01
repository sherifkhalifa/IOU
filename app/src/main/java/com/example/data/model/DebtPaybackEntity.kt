package com.example.data.model

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "debt_payback",
    foreignKeys = [
        ForeignKey(
            entity = PersonEntity::class,
            parentColumns = ["id"],
            childColumns = ["person_id"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [
        Index(value = ["person_id", "is_debt", "date"], name = "idx_debt_payback_perf"),
        Index(value = ["person_id"], name = "idx_debt_payback_person"),
        Index(value = ["is_deleted", "date"], name = "idx_debt_payback_deleted")
    ]
)
data class DebtPaybackEntity(
    @PrimaryKey(autoGenerate = true)
    @ColumnInfo(name = "id")
    val id: Long = 0,

    @ColumnInfo(name = "person_id")
    val personId: Long,

    @ColumnInfo(name = "folder_id", defaultValue = "0")
    val folderId: Long = 0L,

    @ColumnInfo(name = "amount")
    val amount: Double,

    @ColumnInfo(name = "date")
    val date: Long,

    @ColumnInfo(name = "is_debt")
    val isDebt: Int, // 1 for debt, 0 for payback/payment

    @ColumnInfo(name = "note")
    val note: String? = null,

    @ColumnInfo(name = "currency_code")
    val currencyCode: String? = null,

    @ColumnInfo(name = "is_pinned", defaultValue = "0")
    val isPinned: Boolean = false,

    @ColumnInfo(name = "is_pinned_bottom", defaultValue = "0")
    val isPinnedBottom: Boolean = false,

    @ColumnInfo(name = "is_deleted", defaultValue = "0")
    val isDeleted: Boolean = false,

    @ColumnInfo(name = "deleted_timestamp", defaultValue = "0")
    val deletedTimestamp: Long = 0L,

    @ColumnInfo(name = "is_recurring", defaultValue = "0")
    val isRecurring: Boolean = false,

    @ColumnInfo(name = "recurrence_interval")
    val recurrenceInterval: String? = null, // "DAILY", "WEEKLY", "MONTHLY", "YEARLY"

    @ColumnInfo(name = "recurrence_end_type")
    val recurrenceEndType: String? = null, // "INDEFINITE", "UNTIL_DATE", "OCCURRENCES"

    @ColumnInfo(name = "recurrence_end_date")
    val recurrenceEndDate: Long? = null,

    @ColumnInfo(name = "recurrence_max_count")
    val recurrenceMaxCount: Int? = null,

    @ColumnInfo(name = "is_recurrence_active", defaultValue = "1")
    val isRecurrenceActive: Boolean = true,

    @ColumnInfo(name = "recurrence_series_id")
    val recurrenceSeriesId: Long? = null,

    @ColumnInfo(name = "recurrence_instance_day")
    val recurrenceInstanceDay: Long? = null,

    @ColumnInfo(name = "recurrence_last_generated_day")
    val recurrenceLastGeneratedDay: Long? = null
)
