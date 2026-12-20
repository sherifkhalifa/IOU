package com.example.util

import java.util.TimeZone

/**
 * Pure JVM-testable helpers for:
 * 1) Backup Recycle Bin per-day cap enforcement (local & WebDAV).
 * 2) Per-person auto-delete planning that preserves active recurring series.
 */
object PersonAutoDeleteHelper {
    const val DAY_MILLIS = 86_400_000L
    const val DEFAULT_BACKUP_RECYCLE_MAX_PER_DAY = 2
    const val DEFAULT_PERSON_AUTO_DELETE_DAYS = 60

    data class RecycledEntryRef<T>(
        val item: T,
        val recycledAtMillis: Long,
        val tieBreakerName: String
    )

    /**
     * Given recycled backup entries, groups them by local calendar day key (`YYYYMMDD`)
     * of `recycledAtMillis`. Within each day, keeps the newest [maxPerDay] entries and
     * returns all excess older entries that should be permanently deleted.
     */
    fun <T> findExcessRecycledPerDay(
        entries: List<RecycledEntryRef<T>>,
        maxPerDay: Int,
        timeZone: TimeZone = TimeZone.getDefault()
    ): List<T> {
        val safeMax = maxPerDay.coerceAtLeast(1)
        if (entries.isEmpty()) return emptyList()

        val excess = mutableListOf<T>()
        val groupedByDay = entries.groupBy { entry ->
            if (entry.recycledAtMillis > 0L) {
                RecurrenceScheduler.toDayKey(entry.recycledAtMillis, timeZone)
            } else {
                0L
            }
        }
        groupedByDay.forEach { (_, dayEntries) ->
            if (dayEntries.size > safeMax) {
                val sorted = dayEntries.sortedWith(
                    compareByDescending<RecycledEntryRef<T>> { it.recycledAtMillis }
                        .thenByDescending { it.tieBreakerName.lowercase() }
                )
                for (i in safeMax until sorted.size) {
                    excess.add(sorted[i].item)
                }
            }
        }
        return excess
    }

    data class AutoDeleteItemSnapshot(
        val id: Long,
        val dateMillis: Long,
        val isDeleted: Boolean,
        val isRecurring: Boolean,
        val isRecurrenceActive: Boolean,
        val recurrenceSeriesId: Long?
    )

    /**
     * Returns IDs of non-deleted debts older than `autoDeleteDays` days relative to `nowMillis`.
     * Recurring series metadata is preserved on the deleted rows so active series keep their
     * unique `recurrenceSeriesId` code and continue generating future occurrences normally.
     */
    fun findOldDebtIdsToAutoDelete(
        autoDeleteDays: Int,
        personItems: List<AutoDeleteItemSnapshot>,
        nowMillis: Long
    ): List<Long> {
        if (autoDeleteDays <= 0) return emptyList()
        val cutoffMillis = nowMillis - autoDeleteDays.toLong() * DAY_MILLIS
        return personItems
            .filter { !it.isDeleted && it.dateMillis in 1L until cutoffMillis }
            .map { it.id }
    }
}
