package com.example

import com.example.util.PersonAutoDeleteHelper
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Calendar
import java.util.TimeZone

class PersonAutoDeleteHelperTest {

    private val utc = TimeZone.getTimeZone("UTC")

    private fun millis(year: Int, month1Based: Int, day: Int, hour: Int, minute: Int = 0): Long {
        val cal = Calendar.getInstance(utc).apply {
            set(year, month1Based - 1, day, hour, minute, 0)
            set(Calendar.MILLISECOND, 0)
        }
        return cal.timeInMillis
    }

    @Test
    fun findExcessRecycledPerDay_keepsNewestTwoPerDay_byDefault() {
        val entries = listOf(
            PersonAutoDeleteHelper.RecycledEntryRef("d1_08", millis(2026, 12, 20, 8), "b1"),
            PersonAutoDeleteHelper.RecycledEntryRef("d1_10", millis(2026, 12, 20, 10), "b2"),
            PersonAutoDeleteHelper.RecycledEntryRef("d1_14", millis(2026, 12, 20, 14), "b3"),
            PersonAutoDeleteHelper.RecycledEntryRef("d1_18", millis(2026, 12, 20, 18), "b4"),
            PersonAutoDeleteHelper.RecycledEntryRef("d2_09", millis(2026, 12, 19, 9), "b5"),
            PersonAutoDeleteHelper.RecycledEntryRef("d2_12", millis(2026, 12, 19, 12), "b6"),
            PersonAutoDeleteHelper.RecycledEntryRef("d2_20", millis(2026, 12, 19, 20), "b7"),
            PersonAutoDeleteHelper.RecycledEntryRef("d3_11", millis(2026, 12, 18, 11), "b8")
        )

        val excess = PersonAutoDeleteHelper.findExcessRecycledPerDay(
            entries = entries,
            maxPerDay = PersonAutoDeleteHelper.DEFAULT_BACKUP_RECYCLE_MAX_PER_DAY,
            timeZone = utc
        )

        assertEquals(setOf("d1_08", "d1_10", "d2_09"), excess.toSet())
    }

    @Test
    fun findExcessRecycledPerDay_respectsCustomMaxPerDay() {
        val entries = listOf(
            PersonAutoDeleteHelper.RecycledEntryRef("a", millis(2026, 12, 20, 8), "a"),
            PersonAutoDeleteHelper.RecycledEntryRef("b", millis(2026, 12, 20, 9), "b"),
            PersonAutoDeleteHelper.RecycledEntryRef("c", millis(2026, 12, 20, 10), "c")
        )

        assertEquals(
            setOf("a", "b"),
            PersonAutoDeleteHelper.findExcessRecycledPerDay(entries, maxPerDay = 1, timeZone = utc).toSet()
        )
        assertTrue(
            PersonAutoDeleteHelper.findExcessRecycledPerDay(entries, maxPerDay = 3, timeZone = utc).isEmpty()
        )
    }

    @Test
    fun findOldDebtIdsToAutoDelete_returnsOnlyLiveDebtsOlderThanCutoff() {
        val now = millis(2026, 12, 20, 12)
        val day = PersonAutoDeleteHelper.DAY_MILLIS
        val items = listOf(
            // 90 days old, active plain debt -> should delete
            PersonAutoDeleteHelper.AutoDeleteItemSnapshot(1L, now - 90 * day, false, false, false, null),
            // 61 days old, active recurring head -> should delete (series code preserved by repository)
            PersonAutoDeleteHelper.AutoDeleteItemSnapshot(2L, now - 61 * day, false, true, true, 2L),
            // Exactly 60 days old -> not strictly older than 60 days
            PersonAutoDeleteHelper.AutoDeleteItemSnapshot(3L, now - 60 * day, false, false, false, null),
            // 10 days old -> keep
            PersonAutoDeleteHelper.AutoDeleteItemSnapshot(4L, now - 10 * day, false, false, false, null),
            // Already deleted 120 days ago -> skip
            PersonAutoDeleteHelper.AutoDeleteItemSnapshot(5L, now - 120 * day, true, true, true, 5L),
            // Invalid timestamp 0 -> skip
            PersonAutoDeleteHelper.AutoDeleteItemSnapshot(6L, 0L, false, false, false, null)
        )

        val toDelete = PersonAutoDeleteHelper.findOldDebtIdsToAutoDelete(
            autoDeleteDays = 60,
            personItems = items,
            nowMillis = now
        )

        assertEquals(listOf(1L, 2L), toDelete)
    }

    @Test
    fun findOldDebtIdsToAutoDelete_disabledWhenDaysZeroOrNegative() {
        val now = millis(2026, 12, 20, 12)
        val items = listOf(
            PersonAutoDeleteHelper.AutoDeleteItemSnapshot(1L, now - 365 * PersonAutoDeleteHelper.DAY_MILLIS, false, false, false, null)
        )

        assertTrue(PersonAutoDeleteHelper.findOldDebtIdsToAutoDelete(0, items, now).isEmpty())
        assertTrue(PersonAutoDeleteHelper.findOldDebtIdsToAutoDelete(-5, items, now).isEmpty())
    }

    @Test
    fun planOldDebtMerges_createsOneEntryPerCurrencyAndPreservesRecurringHeads() {
        val day = PersonAutoDeleteHelper.DAY_MILLIS
        val now = millis(2026, 12, 27, 12)
        val oldestEgp = millis(2026, 10, 1, 9)
        val newerOldEgp = millis(2026, 11, 15, 14)
        val oldUsd = millis(2026, 10, 20, 10)
        val recentEgp = now - 5 * day

        val items = listOf(
            PersonAutoDeleteHelper.MergeItemSnapshot(1L, 0L, oldestEgp, 100.0, "EGP", 1, "Lunch", false, false, false, null),
            PersonAutoDeleteHelper.MergeItemSnapshot(2L, 0L, newerOldEgp, -40.0, "EGP", 0, "Part pay", false, false, false, null),
            PersonAutoDeleteHelper.MergeItemSnapshot(3L, 0L, millis(2026, 10, 10, 8), 25.5, null, 1, "Monthly", false, true, true, 3L),
            PersonAutoDeleteHelper.MergeItemSnapshot(4L, 0L, oldUsd, 50.0, "USD", 1, "Flight split", false, false, false, null),
            PersonAutoDeleteHelper.MergeItemSnapshot(5L, 0L, recentEgp, 999.0, "EGP", 1, "Recent", false, false, false, null)
        )

        val plans = PersonAutoDeleteHelper.planOldDebtMerges(
            mergeDays = 30,
            personItems = items,
            defaultCurrencyCode = "EGP",
            nowMillis = now,
            timeZone = utc
        ).associateBy { it.currencyCode }

        assertEquals(setOf("EGP", "USD"), plans.keys)

        val egp = plans["EGP"]!!
        assertEquals(null, egp.existingMergedId)
        assertEquals(85.5, egp.netAmount, 0.001)
        assertEquals(oldestEgp, egp.oldestDateMillis)
        assertEquals("Old Debts — From 01/10/2026 to 15/11/2026", egp.note)
        assertEquals(setOf(1L, 2L), egp.idsToDeletePermanently.toSet())
        assertEquals(listOf(3L), egp.idsToSoftDeleteForRecurrence)
        assertEquals(3, egp.mergedCount)

        val usd = plans["USD"]!!
        assertEquals(50.0, usd.netAmount, 0.001)
        assertEquals(oldUsd, usd.oldestDateMillis)
        assertEquals("Old Debts — From 20/10/2026 to 20/10/2026", usd.note)
    }

    @Test
    fun planOldDebtMerges_foldsIntoExistingOldDebtsAndUpdatesToDate() {
        val now = millis(2026, 12, 27, 12)
        val oldestDate = millis(2026, 9, 5, 9)
        val newlyAgedDate = millis(2026, 11, 20, 12)

        val items = listOf(
            PersonAutoDeleteHelper.MergeItemSnapshot(
                id = 10L,
                folderId = 2L,
                dateMillis = oldestDate,
                amount = 150.0,
                currencyCode = "EGP",
                isDebt = 1,
                note = "Old Debts — From 05/09/2026 to 15/10/2026",
                isDeleted = false,
                isRecurring = false,
                isRecurrenceActive = false,
                recurrenceSeriesId = null
            ),
            PersonAutoDeleteHelper.MergeItemSnapshot(
                id = 11L,
                folderId = 2L,
                dateMillis = newlyAgedDate,
                amount = 50.0,
                currencyCode = "EGP",
                isDebt = 1,
                note = "Taxi",
                isDeleted = false,
                isRecurring = false,
                isRecurrenceActive = false,
                recurrenceSeriesId = null
            )
        )

        val plans = PersonAutoDeleteHelper.planOldDebtMerges(
            mergeDays = 30,
            personItems = items,
            defaultCurrencyCode = "EGP",
            nowMillis = now,
            timeZone = utc
        )

        assertEquals(1, plans.size)
        val egp = plans.first()
        assertEquals(10L, egp.existingMergedId)
        assertEquals(200.0, egp.netAmount, 0.001)
        assertEquals(oldestDate, egp.oldestDateMillis)
        assertEquals("Old Debts — From 05/09/2026 to 20/11/2026", egp.note)
        assertEquals(listOf(11L), egp.idsToDeletePermanently)
        assertEquals(1, egp.mergedCount)
    }

    @Test
    fun planOldDebtMerges_skipsWhenOnlyExistingMergedEntryExists() {
        val now = millis(2026, 12, 27, 12)
        val items = listOf(
            PersonAutoDeleteHelper.MergeItemSnapshot(
                id = 10L,
                folderId = 0L,
                dateMillis = millis(2026, 9, 5, 9),
                amount = 150.0,
                currencyCode = "EGP",
                isDebt = 1,
                note = "Old Debts — From 05/09/2026 to 15/10/2026",
                isDeleted = false,
                isRecurring = false,
                isRecurrenceActive = false,
                recurrenceSeriesId = null
            )
        )

        val plans = PersonAutoDeleteHelper.planOldDebtMerges(
            mergeDays = 30,
            personItems = items,
            defaultCurrencyCode = "EGP",
            nowMillis = now,
            timeZone = utc
        )

        assertTrue(plans.isEmpty())
    }
}
