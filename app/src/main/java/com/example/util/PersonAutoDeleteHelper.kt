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

    const val MERGED_DEBT_PREFIX = "Old Debts"
    private val MERGED_RANGE_REGEX = Regex("""From\s+(\d{2}/\d{2}/\d{4})\s+to\s+(\d{2}/\d{2}/\d{4})""", RegexOption.IGNORE_CASE)

    data class MergeItemSnapshot(
        val id: Long,
        val folderId: Long,
        val dateMillis: Long,
        val amount: Double,
        val currencyCode: String?,
        val isDebt: Int,
        val note: String?,
        val isDeleted: Boolean,
        val isRecurring: Boolean,
        val isRecurrenceActive: Boolean,
        val recurrenceSeriesId: Long?
    )

    data class CurrencyMergePlan(
        val currencyCode: String,
        val existingMergedId: Long?,
        val folderId: Long,
        val netAmount: Double,
        val oldestDateMillis: Long,
        val newestDateMillis: Long,
        val note: String,
        val idsToDeletePermanently: List<Long>,
        val idsToSoftDeleteForRecurrence: List<Long>,
        val mergedCount: Int
    )

    fun isMergedOldDebtNote(note: String?): Boolean {
        val trimmed = note?.trimStart() ?: return false
        return trimmed.startsWith(MERGED_DEBT_PREFIX, ignoreCase = true)
    }

    private fun formatRangeDate(millis: Long, timeZone: TimeZone): String {
        val sdf = java.text.SimpleDateFormat("dd/MM/yyyy", java.util.Locale.US)
        sdf.timeZone = timeZone
        return sdf.format(java.util.Date(millis))
    }

    private fun parseRangeDate(dateStr: String, timeZone: TimeZone): Long? {
        return try {
            val sdf = java.text.SimpleDateFormat("dd/MM/yyyy", java.util.Locale.US)
            sdf.isLenient = false
            sdf.timeZone = timeZone
            sdf.parse(dateStr)?.time
        } catch (_: Exception) {
            null
        }
    }

    fun formatMergedNote(oldestDateMillis: Long, newestDateMillis: Long, timeZone: TimeZone = TimeZone.getDefault()): String {
        val safeOldest = minOf(oldestDateMillis, newestDateMillis)
        val safeNewest = maxOf(oldestDateMillis, newestDateMillis)
        return "$MERGED_DEBT_PREFIX — From ${formatRangeDate(safeOldest, timeZone)} to ${formatRangeDate(safeNewest, timeZone)}"
    }

    /**
     * Plans per-currency merges for non-deleted debts older than [mergeDays] days relative to [nowMillis].
     * - Groups by normalized currency code so different currencies are never mixed.
     * - Folds newly aged debts into the existing "Old Debts" entry of the same currency when present.
     * - Always preserves the oldest merged date as the entry date and updates the "From ... to ..." note.
     * - Marks active recurring heads for soft-delete (keeping their recurrenceSeriesId alive) and
     *   non-recurring merged entries for direct deletion so Recycle Bin restores cannot double-count.
     */
    fun planOldDebtMerges(
        mergeDays: Int,
        personItems: List<MergeItemSnapshot>,
        defaultCurrencyCode: String,
        nowMillis: Long,
        timeZone: TimeZone = TimeZone.getDefault()
    ): List<CurrencyMergePlan> {
        if (mergeDays <= 0) return emptyList()
        val cutoffMillis = nowMillis - mergeDays.toLong() * DAY_MILLIS
        val fallbackCurrency = defaultCurrencyCode.trim().uppercase(java.util.Locale.US).ifBlank { "EGP" }

        val liveItems = personItems.filter { !it.isDeleted && it.dateMillis > 0L }
        if (liveItems.isEmpty()) return emptyList()

        val byCurrency = liveItems.groupBy { item ->
            item.currencyCode?.trim()?.uppercase(java.util.Locale.US)?.ifBlank { fallbackCurrency } ?: fallbackCurrency
        }

        val plans = mutableListOf<CurrencyMergePlan>()
        byCurrency.forEach { (currencyCode, items) ->
            val existingMergedCandidates = items.filter { it.isDebt == 1 && isMergedOldDebtNote(it.note) }
            val primaryMerged = existingMergedCandidates.minWithOrNull(
                compareBy<MergeItemSnapshot> { it.dateMillis }.thenBy { it.id }
            )
            val extraMergedIds = existingMergedCandidates.filter { it.id != primaryMerged?.id }

            val newlyAged = items.filter { item ->
                item.id != primaryMerged?.id &&
                    extraMergedIds.none { it.id == item.id } &&
                    item.dateMillis < cutoffMillis
            }

            // Skip when there are no new old debts (and no duplicate merged entries to consolidate)
            if (newlyAged.isEmpty() && extraMergedIds.isEmpty()) return@forEach

            val allFolded = newlyAged + extraMergedIds
            var sum = java.math.BigDecimal.ZERO
            if (primaryMerged != null) {
                sum = sum.add(java.math.BigDecimal.valueOf(primaryMerged.amount))
            }
            allFolded.forEach { item ->
                sum = sum.add(java.math.BigDecimal.valueOf(item.amount))
            }
            val netAmount = sum.setScale(2, java.math.RoundingMode.HALF_UP).toDouble()

            var oldestDate = primaryMerged?.dateMillis ?: allFolded.minOf { it.dateMillis }
            var newestDate = primaryMerged?.dateMillis ?: allFolded.maxOf { it.dateMillis }

            // Preserve any previously tracked end date from existing merged note(s)
            // without overwriting the exact timestamp (hour/minute) on the same calendar day.
            existingMergedCandidates.forEach { merged ->
                val match = merged.note?.let { MERGED_RANGE_REGEX.find(it) }
                if (match != null) {
                    parseRangeDate(match.groupValues[1], timeZone)?.let { parsedStart ->
                        if (RecurrenceScheduler.toDayKey(parsedStart, timeZone) < RecurrenceScheduler.toDayKey(oldestDate, timeZone)) {
                            oldestDate = parsedStart
                        }
                    }
                    parseRangeDate(match.groupValues[2], timeZone)?.let { parsedEnd ->
                        if (RecurrenceScheduler.toDayKey(parsedEnd, timeZone) > RecurrenceScheduler.toDayKey(newestDate, timeZone)) {
                            newestDate = parsedEnd
                        }
                    }
                }
            }

            val foldedMin = allFolded.minOf { it.dateMillis }
            val foldedMax = allFolded.maxOf { it.dateMillis }
            if (foldedMin < oldestDate) oldestDate = foldedMin
            if (foldedMax > newestDate) newestDate = foldedMax

            val idsToSoftDelete = mutableListOf<Long>()
            val idsToHardDelete = mutableListOf<Long>()
            allFolded.forEach { item ->
                if (item.isRecurring && item.isRecurrenceActive) {
                    idsToSoftDelete.add(item.id)
                } else {
                    idsToHardDelete.add(item.id)
                }
            }

            plans.add(
                CurrencyMergePlan(
                    currencyCode = currencyCode,
                    existingMergedId = primaryMerged?.id,
                    folderId = primaryMerged?.folderId ?: allFolded.first().folderId,
                    netAmount = netAmount,
                    oldestDateMillis = oldestDate,
                    newestDateMillis = newestDate,
                    note = formatMergedNote(oldestDate, newestDate, timeZone),
                    idsToDeletePermanently = idsToHardDelete,
                    idsToSoftDeleteForRecurrence = idsToSoftDelete,
                    mergedCount = allFolded.size
                )
            )
        }
        return plans
    }
}
