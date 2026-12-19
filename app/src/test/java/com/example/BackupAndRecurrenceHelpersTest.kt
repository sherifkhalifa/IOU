package com.example

import com.example.util.RecurrenceScheduler
import com.example.util.SqliteBackupHelper
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Calendar
import java.util.TimeZone

class BackupAndRecurrenceHelpersTest {

    private val utc: TimeZone = TimeZone.getTimeZone("UTC")

    private fun millis(year: Int, month: Int, day: Int): Long {
        return Calendar.getInstance(utc).apply {
            clear()
            set(year, month - 1, day, 12, 0, 0)
        }.timeInMillis
    }

    @Test
    fun weeklyMiddleEditComputesFutureOccurrenceDaysForAdoptionWithoutDuplication() {
        // User had regular weekly entries on Dec 1, Dec 8, Dec 15, Dec 22.
        // User edits Dec 8 (middle entry) and enables WEEKLY recurring.
        val dec8 = millis(2026, 12, 8)
        val dec22 = millis(2026, 12, 22)

        val expectedDays = RecurrenceScheduler.computeScheduledDayKeysAfterAnchor(
            anchorMillis = dec8,
            interval = "WEEKLY",
            endType = "INDEFINITE",
            endDateMillis = null,
            maxCount = null,
            upToMillis = dec22,
            timeZone = utc
        )

        assertEquals(setOf(20261215L, 20261222L), expectedDays)

        // Once Dec 15 & Dec 22 are adopted into the series, planning up to Dec 22 creates ZERO duplicates!
        val plan = RecurrenceScheduler.planSeriesOccurrences(
            anchorMillis = dec8,
            interval = "WEEKLY",
            endType = "INDEFINITE",
            endDateMillis = null,
            maxCount = null,
            existingDays = setOf(20261208L, 20261215L, 20261222L),
            savedLastGeneratedDay = null,
            nowMillis = dec22,
            timeZone = utc
        )

        assertTrue(plan.occurrencesToCreate.isEmpty())
        assertEquals(20261222L, plan.newHighWaterDay)
    }

    @Test
    fun weeklyMiddleEditRespectsOccurrencesCap() {
        val dec1 = millis(2026, 12, 1)
        val dec29 = millis(2026, 12, 29)

        val expectedDays = RecurrenceScheduler.computeScheduledDayKeysAfterAnchor(
            anchorMillis = dec1,
            interval = "WEEKLY",
            endType = "OCCURRENCES",
            endDateMillis = null,
            maxCount = 3,
            upToMillis = dec29,
            timeZone = utc
        )

        // Anchor (Dec 1) is #1, so only #2 (Dec 8) and #3 (Dec 15) should be matched
        assertEquals(setOf(20261208L, 20261215L), expectedDays)
    }

    @Test
    fun recycledFilenameRoundTripPreventsDoublePrefix() {
        val original = "iou_backup_2026-12-19_15-30-00.sqlite"
        val ts = 1766185862000L
        val recycled = SqliteBackupHelper.buildRecycledFileName(original, ts)
        assertEquals("recycled_${ts}_$original", recycled)

        val parsed = SqliteBackupHelper.parseRecycledFileName(recycled)
        assertEquals(ts to original, parsed)

        // Re-recycling never double-prefixes
        val recycledAgain = SqliteBackupHelper.buildRecycledFileName(recycled, ts + 5000L)
        assertEquals("recycled_${ts + 5000L}_$original", recycledAgain)

        assertNull(SqliteBackupHelper.parseRecycledFileName(original))
    }

    @Test
    fun debtRecordExportWarningListsAllOmittedFeatures() {
        val warnings = SqliteBackupHelper.getDebtRecordExportWarningList(hasMultipleCurrencies = true)
        val joined = warnings.joinToString("\n").lowercase()
        assertTrue(joined.contains("folder"))
        assertTrue(joined.contains("pin"))
        assertTrue(joined.contains("favorite"))
        assertTrue(joined.contains("recurring"))
        assertTrue(joined.contains("archive"))
        assertTrue(joined.contains("recycle bin"))
        assertTrue(joined.contains("currenc"))
        assertTrue(joined.contains("setting"))
    }
}
