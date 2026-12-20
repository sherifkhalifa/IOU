package com.example

import com.example.util.RecurrenceHelper
import com.example.util.RecurrenceScheduler
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Calendar
import java.util.TimeZone

class RecurrenceSchedulerTest {
    private val utc: TimeZone = TimeZone.getTimeZone("UTC")

    private fun millis(year: Int, month1Based: Int, day: Int, hour: Int = 10, minute: Int = 30): Long {
        return Calendar.getInstance(utc).apply {
            clear()
            set(Calendar.YEAR, year)
            set(Calendar.MONTH, month1Based - 1)
            set(Calendar.DAY_OF_MONTH, day)
            set(Calendar.HOUR_OF_DAY, hour)
            set(Calendar.MINUTE, minute)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis
    }

    @Test
    fun retrogradeWeeklyBackfill_generatesExactDatesWithoutDuplicates() {
        val anchor = millis(2026, 11, 2, 23, 50) // Late night Nov 2
        val now = millis(2026, 11, 23, 8, 0) // Morning Nov 23 (exact same day as 3rd occurrence!)

        val plan = RecurrenceScheduler.planSeriesOccurrences(
            anchorMillis = anchor,
            interval = "WEEKLY",
            endType = "INDEFINITE",
            endDateMillis = null,
            maxCount = null,
            existingDays = setOf(20261102L),
            savedLastGeneratedDay = null,
            nowMillis = now,
            timeZone = utc
        )

        assertEquals(listOf(20261109L, 20261116L, 20261123L), plan.occurrencesToCreate.map { it.dayKey })
        assertEquals(20261123L, plan.newHighWaterDay)
        assertFalse(plan.reachedEnd)

        // Running again with updated existingDays + savedLastGeneratedDay generates 0 items
        val secondRun = RecurrenceScheduler.planSeriesOccurrences(
            anchorMillis = anchor,
            interval = "WEEKLY",
            endType = "INDEFINITE",
            endDateMillis = null,
            maxCount = null,
            existingDays = setOf(20261102L, 20261109L, 20261116L, 20261123L),
            savedLastGeneratedDay = plan.newHighWaterDay,
            nowMillis = now,
            timeZone = utc
        )
        assertTrue(secondRun.occurrencesToCreate.isEmpty())
    }

    @Test
    fun monthlyAnchorOn31st_preservesOriginalDayWithoutDrift() {
        val anchor = millis(2026, 1, 31)
        val now = millis(2026, 5, 1)

        val plan = RecurrenceScheduler.planSeriesOccurrences(
            anchorMillis = anchor,
            interval = "MONTHLY",
            endType = "INDEFINITE",
            endDateMillis = null,
            maxCount = null,
            existingDays = setOf(20260131L),
            savedLastGeneratedDay = null,
            nowMillis = now,
            timeZone = utc
        )

        assertEquals(
            listOf(20260228L, 20260331L, 20260430L),
            plan.occurrencesToCreate.map { it.dayKey }
        )
    }

    @Test
    fun yearlyLeapDayAnchor_preservesFeb29InNextLeapYear() {
        val anchor = millis(2024, 2, 29)
        val now = millis(2028, 3, 1)

        val plan = RecurrenceScheduler.planSeriesOccurrences(
            anchorMillis = anchor,
            interval = "YEARLY",
            endType = "INDEFINITE",
            endDateMillis = null,
            maxCount = null,
            existingDays = setOf(20240229L),
            savedLastGeneratedDay = null,
            nowMillis = now,
            timeZone = utc
        )

        assertEquals(
            listOf(20250228L, 20260228L, 20270228L, 20280229L),
            plan.occurrencesToCreate.map { it.dayKey }
        )
    }

    @Test
    fun dailyWithSelectedWeekdays_filtersOnlySelectedDays() {
        // 2026-11-02 is Monday; filter MON,WED,FRI up to 2026-11-11 (Wednesday)
        val anchor = millis(2026, 11, 2)
        val now = millis(2026, 11, 11)
        val interval = RecurrenceHelper.encodeDailyInterval(setOf("MON", "WED", "FRI"))

        val plan = RecurrenceScheduler.planSeriesOccurrences(
            anchorMillis = anchor,
            interval = interval,
            endType = "INDEFINITE",
            endDateMillis = null,
            maxCount = null,
            existingDays = setOf(20261102L),
            savedLastGeneratedDay = null,
            nowMillis = now,
            timeZone = utc
        )

        assertEquals(
            listOf(20261104L, 20261106L, 20261109L, 20261111L),
            plan.occurrencesToCreate.map { it.dayKey }
        )
    }

    @Test
    fun customIntervals_every3DaysAndEvery2WeeksAndEvery2Months() {
        val anchor = millis(2026, 10, 1)
        val now = millis(2026, 10, 10)
        val daysPlan = RecurrenceScheduler.planSeriesOccurrences(
            anchorMillis = anchor,
            interval = "Every 3 Days",
            endType = "INDEFINITE",
            endDateMillis = null,
            maxCount = null,
            existingDays = setOf(20261001L),
            savedLastGeneratedDay = null,
            nowMillis = now,
            timeZone = utc
        )
        assertEquals(listOf(20261004L, 20261007L, 20261010L), daysPlan.occurrencesToCreate.map { it.dayKey })

        val weeksPlan = RecurrenceScheduler.planSeriesOccurrences(
            anchorMillis = anchor,
            interval = "Every 2 Weeks",
            endType = "INDEFINITE",
            endDateMillis = null,
            maxCount = null,
            existingDays = setOf(20261001L),
            savedLastGeneratedDay = null,
            nowMillis = millis(2026, 11, 1),
            timeZone = utc
        )
        assertEquals(listOf(20261015L, 20261029L), weeksPlan.occurrencesToCreate.map { it.dayKey })

        val monthsPlan = RecurrenceScheduler.planSeriesOccurrences(
            anchorMillis = anchor,
            interval = "Every 2 Months",
            endType = "INDEFINITE",
            endDateMillis = null,
            maxCount = null,
            existingDays = setOf(20261001L),
            savedLastGeneratedDay = null,
            nowMillis = millis(2027, 2, 1),
            timeZone = utc
        )
        assertEquals(listOf(20261201L, 20270201L), monthsPlan.occurrencesToCreate.map { it.dayKey })
    }

    @Test
    fun stopCondition_untilDate_stopsInclusivelyAndMarksReachedEnd() {
        val anchor = millis(2026, 11, 1)
        val endDate = millis(2026, 11, 15, 0, 0)

        // Before end date reaches final event: reachedEnd stays false
        val midPlan = RecurrenceScheduler.planSeriesOccurrences(
            anchorMillis = anchor,
            interval = "WEEKLY",
            endType = "UNTIL_DATE",
            endDateMillis = endDate,
            maxCount = null,
            existingDays = setOf(20261101L),
            savedLastGeneratedDay = null,
            nowMillis = millis(2026, 11, 10),
            timeZone = utc
        )
        assertEquals(listOf(20261108L), midPlan.occurrencesToCreate.map { it.dayKey })
        assertFalse(midPlan.reachedEnd)

        // On/after end date: Nov 15 generates (even though endDate time is 00:00 and anchor is 10:30) and reachedEnd = true
        val finalPlan = RecurrenceScheduler.planSeriesOccurrences(
            anchorMillis = anchor,
            interval = "WEEKLY",
            endType = "UNTIL_DATE",
            endDateMillis = endDate,
            maxCount = null,
            existingDays = setOf(20261101L, 20261108L),
            savedLastGeneratedDay = midPlan.newHighWaterDay,
            nowMillis = millis(2026, 11, 20),
            timeZone = utc
        )
        assertEquals(listOf(20261115L), finalPlan.occurrencesToCreate.map { it.dayKey })
        assertTrue(finalPlan.reachedEnd)
    }

    @Test
    fun stopCondition_maxOccurrences_countsAnchorAsFirstAndMarksReachedEnd() {
        val anchor = millis(2026, 11, 1)

        // With maxCount = 3 and now = Nov 10: anchor (#1 Nov 1) + #2 (Nov 8), #3 (Nov 15) is still in future
        val partialPlan = RecurrenceScheduler.planSeriesOccurrences(
            anchorMillis = anchor,
            interval = "WEEKLY",
            endType = "OCCURRENCES",
            endDateMillis = null,
            maxCount = 3,
            existingDays = setOf(20261101L),
            savedLastGeneratedDay = null,
            nowMillis = millis(2026, 11, 10),
            timeZone = utc
        )
        assertEquals(listOf(20261108L), partialPlan.occurrencesToCreate.map { it.dayKey })
        assertFalse(partialPlan.reachedEnd)

        // Now = Nov 30: #3 (Nov 15) generates, total = 3 -> reachedEnd = true, Nov 22 is NOT created
        val completedPlan = RecurrenceScheduler.planSeriesOccurrences(
            anchorMillis = anchor,
            interval = "WEEKLY",
            endType = "OCCURRENCES",
            endDateMillis = null,
            maxCount = 3,
            existingDays = setOf(20261101L, 20261108L),
            savedLastGeneratedDay = partialPlan.newHighWaterDay,
            nowMillis = millis(2026, 11, 30),
            timeZone = utc
        )
        assertEquals(listOf(20261115L), completedPlan.occurrencesToCreate.map { it.dayKey })
        assertTrue(completedPlan.reachedEnd)
    }

    @Test
    fun deletedSingleOccurrence_neverRegeneratesEvenIfRemovedFromExistingDaysBecauseOfHighWater() {
        val anchor = millis(2026, 11, 1)
        // Nov 8 & Nov 15 were generated previously (highWaterDay = 20261115), then user deleted Nov 15 permanently
        val plan = RecurrenceScheduler.planSeriesOccurrences(
            anchorMillis = anchor,
            interval = "WEEKLY",
            endType = "INDEFINITE",
            endDateMillis = null,
            maxCount = null,
            existingDays = setOf(20261101L, 20261108L),
            savedLastGeneratedDay = 20261115L,
            nowMillis = millis(2026, 11, 22),
            timeZone = utc
        )
        assertEquals(listOf(20261122L), plan.occurrencesToCreate.map { it.dayKey })
    }

    @Test
    fun futureStartAnchor_generatesNothingPrematurely() {
        val anchor = millis(2026, 12, 15)
        val now = millis(2026, 12, 1)

        val plan = RecurrenceScheduler.planSeriesOccurrences(
            anchorMillis = anchor,
            interval = "DAILY",
            endType = "INDEFINITE",
            endDateMillis = null,
            maxCount = null,
            existingDays = setOf(20261215L),
            savedLastGeneratedDay = null,
            nowMillis = now,
            timeZone = utc
        )
        assertTrue(plan.occurrencesToCreate.isEmpty())
        assertFalse(plan.reachedEnd)
    }

    @Test
    fun dstSpringForwardAndFallBack_preservesEveryDailyAndWeeklyOccurrence() {
        val ny = TimeZone.getTimeZone("America/New_York")
        // Spring forward in US is March 8, 2026
        val springAnchor = Calendar.getInstance(ny).apply {
            clear()
            set(Calendar.YEAR, 2026)
            set(Calendar.MONTH, Calendar.MARCH)
            set(Calendar.DAY_OF_MONTH, 7)
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 30)
        }.timeInMillis
        val springNow = Calendar.getInstance(ny).apply {
            clear()
            set(Calendar.YEAR, 2026)
            set(Calendar.MONTH, Calendar.MARCH)
            set(Calendar.DAY_OF_MONTH, 10)
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 5) // Earlier in the day than anchor!
        }.timeInMillis

        val plan = RecurrenceScheduler.planSeriesOccurrences(
            anchorMillis = springAnchor,
            interval = "DAILY",
            endType = "INDEFINITE",
            endDateMillis = null,
            maxCount = null,
            existingDays = setOf(20260307L),
            savedLastGeneratedDay = null,
            nowMillis = springNow,
            timeZone = ny
        )
        assertEquals(listOf(20260308L, 20260309L, 20260310L), plan.occurrencesToCreate.map { it.dayKey })
    }

    @Test
    fun recurrenceHelper_roundTripsDailyAndCustomIntervals() {
        val encoded = RecurrenceHelper.encodeDailyInterval(setOf("FRI", "SAT", "MON"))
        val parsed = RecurrenceHelper.parseInterval(encoded)
        assertEquals("DAILY", parsed.baseInterval)
        assertEquals(setOf("SAT", "MON", "FRI"), parsed.selectedDays)

        val custom = RecurrenceHelper.parseInterval("Every 2 Weeks")
        assertEquals("CUSTOM", custom.baseInterval)
        assertEquals("2", custom.customValue)
        assertEquals("Weeks", custom.customUnit)
    }

    @Test
    fun findSeriesCandidateIdsToAdopt_keepsExistingSeriesSiblingsIncludingActiveHead() {
        val items = listOf(
            RecurrenceScheduler.SeriesCandidateSnapshot(1L, false, false, 1, -100.0, millis(2026, 11, 2), null, 1L),
            RecurrenceScheduler.SeriesCandidateSnapshot(2L, false, false, 1, -100.0, millis(2026, 11, 9), null, 1L),
            RecurrenceScheduler.SeriesCandidateSnapshot(3L, false, true, 1, -100.0, millis(2026, 11, 16), null, 1L),
            RecurrenceScheduler.SeriesCandidateSnapshot(99L, false, true, 1, -100.0, millis(2026, 11, 16), null, 99L)
        )

        val adopted = RecurrenceScheduler.findSeriesCandidateIdsToAdopt(
            editedId = 2L,
            editedIsDebt = 1,
            editedAmount = -120.0, // Even if user changed amount!
            originalAmount = -100.0,
            editedCurrencyCode = null,
            editedDateMillis = millis(2026, 11, 9),
            originalDateMillis = millis(2026, 11, 9),
            existingSeriesId = 1L,
            interval = "WEEKLY",
            endType = "INDEFINITE",
            endDateMillis = null,
            maxCount = null,
            samePersonItems = items,
            nowMillis = millis(2026, 11, 18),
            timeZone = utc
        )

        assertEquals(setOf(1L, 3L), adopted.keys)
        assertFalse(99L in adopted.keys) // Unrelated series untouched
    }

    @Test
    fun findSeriesCandidateIdsToAdopt_adoptsUnlinkedFutureMatchingRowsOnAmountEditAndDateShift() {
        val items = listOf(
            RecurrenceScheduler.SeriesCandidateSnapshot(10L, false, false, 1, -100.0, millis(2026, 11, 2), null, null),
            RecurrenceScheduler.SeriesCandidateSnapshot(11L, false, false, 1, -100.0, millis(2026, 11, 9), null, null),
            RecurrenceScheduler.SeriesCandidateSnapshot(12L, false, false, 1, -100.0, millis(2026, 11, 16), null, null),
            RecurrenceScheduler.SeriesCandidateSnapshot(13L, false, false, 1, -50.0, millis(2026, 11, 16), null, null), // Different amount
            RecurrenceScheduler.SeriesCandidateSnapshot(14L, false, false, 1, -100.0, millis(2026, 11, 16), "EUR", null) // Different currency
        )

        val adopted = RecurrenceScheduler.findSeriesCandidateIdsToAdopt(
            editedId = 11L,
            editedIsDebt = 1,
            editedAmount = -125.0, // Edited amount
            originalAmount = -100.0, // Original amount
            editedCurrencyCode = null,
            editedDateMillis = millis(2026, 11, 10), // Shifted by 1 day
            originalDateMillis = millis(2026, 11, 9), // Original anchor still catches Nov 16
            existingSeriesId = null,
            interval = "WEEKLY",
            endType = "INDEFINITE",
            endDateMillis = null,
            maxCount = null,
            samePersonItems = items,
            nowMillis = millis(2026, 11, 20),
            timeZone = utc
        )

        assertEquals(mapOf(12L to 20261116L), adopted)
    }

    @Test
    fun findSeriesCandidateIdsToAdopt_respectsOccurrencesCapAndIgnoresDeletedRows() {
        val items = listOf(
            RecurrenceScheduler.SeriesCandidateSnapshot(20L, false, false, 0, 50.0, millis(2026, 11, 1), null, null),
            RecurrenceScheduler.SeriesCandidateSnapshot(21L, true, false, 0, 50.0, millis(2026, 11, 8), null, null), // Deleted
            RecurrenceScheduler.SeriesCandidateSnapshot(22L, false, false, 0, 50.0, millis(2026, 11, 8), null, null), // Live
            RecurrenceScheduler.SeriesCandidateSnapshot(23L, false, false, 0, 50.0, millis(2026, 11, 15), null, null) // Beyond OCCURRENCES=2
        )

        val adopted = RecurrenceScheduler.findSeriesCandidateIdsToAdopt(
            editedId = 20L,
            editedIsDebt = 0,
            editedAmount = 50.0,
            originalAmount = 50.0,
            editedCurrencyCode = null,
            editedDateMillis = millis(2026, 11, 1),
            originalDateMillis = millis(2026, 11, 1),
            existingSeriesId = null,
            interval = "WEEKLY",
            endType = "OCCURRENCES",
            endDateMillis = null,
            maxCount = 2,
            samePersonItems = items,
            nowMillis = millis(2026, 11, 20),
            timeZone = utc
        )

        assertEquals(mapOf(22L to 20261108L), adopted)
    }

    @Test
    fun findSplitSeriesIdsToMerge_reconcilesScreenshotSplitSeriesWithoutDroppingRows() {
        val items = listOf(
            // Series 10 (X): 05/12, 12/12 (dup), 19/12 — all demoted Past repeat with WEEKLY interval
            RecurrenceScheduler.SeriesCandidateSnapshot(10L, false, false, 0, 1.0, millis(2026, 12, 5, 14, 3), "EGP", 10L, "WEEKLY", "Payment"),
            RecurrenceScheduler.SeriesCandidateSnapshot(11L, false, false, 0, 1.0, millis(2026, 12, 12, 14, 3), "EGP", 10L, "WEEKLY", "Payment"),
            RecurrenceScheduler.SeriesCandidateSnapshot(12L, false, false, 0, 1.0, millis(2026, 12, 19, 14, 3), "EGP", 10L, "WEEKLY", "Payment"),
            // Series 20 (Y): middle 12/12 split off as active WEEKLY
            RecurrenceScheduler.SeriesCandidateSnapshot(20L, false, true, 0, 1.0, millis(2026, 12, 12, 14, 3), "EGP", 20L, "WEEKLY", "Payment")
        )

        val merges = RecurrenceScheduler.findSplitSeriesIdsToMerge(items, utc)
        assertEquals(listOf(10L to 20L), merges)
    }

    @Test
    fun findSeriesCandidateIdsToAdopt_mergesSplitSeriesOnMiddleEdit() {
        val items = listOf(
            RecurrenceScheduler.SeriesCandidateSnapshot(10L, false, false, 0, 1.0, millis(2026, 12, 5, 14, 3), "EGP", 10L, "WEEKLY", "Payment"),
            RecurrenceScheduler.SeriesCandidateSnapshot(11L, false, false, 0, 1.0, millis(2026, 12, 12, 14, 3), "EGP", 10L, "WEEKLY", "Payment"),
            RecurrenceScheduler.SeriesCandidateSnapshot(12L, false, true, 0, 1.0, millis(2026, 12, 19, 14, 3), "EGP", 10L, "WEEKLY", "Payment"),
            RecurrenceScheduler.SeriesCandidateSnapshot(20L, false, false, 0, 1.0, millis(2026, 12, 12, 14, 3), "EGP", null, null, "Payment")
        )

        val adopted = RecurrenceScheduler.findSeriesCandidateIdsToAdopt(
            editedId = 20L,
            editedIsDebt = 0,
            editedAmount = 1.0,
            originalAmount = 1.0,
            editedCurrencyCode = "EGP",
            editedDateMillis = millis(2026, 12, 12, 14, 3),
            originalDateMillis = millis(2026, 12, 12, 14, 3),
            existingSeriesId = null,
            interval = "WEEKLY",
            endType = "INDEFINITE",
            endDateMillis = null,
            maxCount = null,
            samePersonItems = items,
            nowMillis = millis(2026, 12, 20, 10, 0),
            timeZone = utc,
            editedNote = "Payment"
        )

        assertEquals(setOf(10L, 11L, 12L), adopted.keys)
    }

    @Test
    fun findSplitSeriesIdsToMerge_doesNotMergeUnrelatedSeries() {
        val items = listOf(
            // Base series: 100 EGP WEEKLY "Rent" on Dec 5 & Dec 12
            RecurrenceScheduler.SeriesCandidateSnapshot(1L, false, true, 1, -100.0, millis(2026, 12, 5), "EGP", 1L, "WEEKLY", "Rent"),
            RecurrenceScheduler.SeriesCandidateSnapshot(2L, false, false, 1, -100.0, millis(2026, 12, 12), "EGP", 1L, "WEEKLY", "Rent"),
            // Different note
            RecurrenceScheduler.SeriesCandidateSnapshot(3L, false, true, 1, -100.0, millis(2026, 12, 12), "EGP", 3L, "WEEKLY", "Internet"),
            // Different interval
            RecurrenceScheduler.SeriesCandidateSnapshot(4L, false, true, 1, -100.0, millis(2026, 12, 12), "EGP", 4L, "MONTHLY", "Rent"),
            // Different currency
            RecurrenceScheduler.SeriesCandidateSnapshot(5L, false, true, 1, -100.0, millis(2026, 12, 12), "USD", 5L, "WEEKLY", "Rent"),
            // Different amount
            RecurrenceScheduler.SeriesCandidateSnapshot(6L, false, true, 1, -200.0, millis(2026, 12, 12), "EGP", 6L, "WEEKLY", "Rent"),
            // Non-overlapping weekday (Dec 13 instead of Dec 12)
            RecurrenceScheduler.SeriesCandidateSnapshot(7L, false, true, 1, -100.0, millis(2026, 12, 13), "EGP", 7L, "WEEKLY", "Rent")
        )

        val merges = RecurrenceScheduler.findSplitSeriesIdsToMerge(items, utc)
        assertTrue(merges.isEmpty())
    }

    @Test
    fun sanitizeMonthText_replacesPlaceholderMonthsWithoutCorruptingM10ToM12() {
        assertEquals(
            "20 Dec 2026, 03:02 AM",
            com.example.util.IouDatePickerDefaults.sanitizeMonthText("20 M12 2026, 03:02 AM")
        )
        assertEquals(
            "05 Nov 2026",
            com.example.util.IouDatePickerDefaults.sanitizeMonthText("05 M11 2026")
        )
        assertEquals(
            "01 Oct 2026",
            com.example.util.IouDatePickerDefaults.sanitizeMonthText("01 M10 2026")
        )
        assertEquals(
            "15 Jan 2026",
            com.example.util.IouDatePickerDefaults.sanitizeMonthText("15 M01 2026")
        )
        assertEquals(
            "15 Jan 2026",
            com.example.util.IouDatePickerDefaults.sanitizeMonthText("15 M1 2026")
        )
    }

    @Test
    fun findSplitSeriesIdsToMerge_mergesDemotedNullIntervalShellIntoActiveWeeklySeries() {
        val items = listOf(
            // Series 10: demoted Past repeat shell whose interval was previously cleared to null
            RecurrenceScheduler.SeriesCandidateSnapshot(10L, false, false, 0, 1.0, millis(2026, 12, 5, 14, 3), "EGP", 10L, null, "Payment"),
            RecurrenceScheduler.SeriesCandidateSnapshot(11L, false, false, 0, 1.0, millis(2026, 12, 12, 14, 3), "EGP", 10L, null, "Payment"),
            RecurrenceScheduler.SeriesCandidateSnapshot(12L, false, false, 0, 1.0, millis(2026, 12, 19, 14, 3), "EGP", 10L, null, "Payment"),
            // Series 20: active WEEKLY recurring row on overlapping 12/12
            RecurrenceScheduler.SeriesCandidateSnapshot(20L, false, true, 0, 1.0, millis(2026, 12, 12, 14, 3), "EGP", 20L, "WEEKLY", "Payment")
        )

        val merges = RecurrenceScheduler.findSplitSeriesIdsToMerge(items, utc)
        // Active series 20 wins as target, merging shell 10 into it
        assertEquals(listOf(10L to 20L), merges)
    }

    @Test
    fun findSplitSeriesIdsToMerge_doesNotMergeTwoNullIntervalShells() {
        val items = listOf(
            RecurrenceScheduler.SeriesCandidateSnapshot(10L, false, false, 0, 1.0, millis(2026, 12, 12, 14, 3), "EGP", 10L, null, "Payment"),
            RecurrenceScheduler.SeriesCandidateSnapshot(20L, false, false, 0, 1.0, millis(2026, 12, 12, 14, 3), "EGP", 20L, null, "Payment")
        )

        val merges = RecurrenceScheduler.findSplitSeriesIdsToMerge(items, utc)
        assertTrue(merges.isEmpty())
    }

    @Test
    fun personSummary_countsSevenRecurringOccurrencesAsOneLogicalDebt() {
        val person = com.example.data.model.PersonEntity(id = 1L, name = "Test")
        val recurringDays = (1..7).map { day ->
            com.example.data.model.DebtPaybackEntity(
                id = day.toLong(),
                personId = 1L,
                amount = 10.0,
                date = millis(2026, 12, day),
                isDebt = 0,
                note = "Daily",
                isRecurring = (day == 7),
                recurrenceInterval = "DAILY",
                isRecurrenceActive = true,
                recurrenceSeriesId = 100L
            )
        }
        val regularDebt = com.example.data.model.DebtPaybackEntity(
            id = 50L,
            personId = 1L,
            amount = 25.0,
            date = millis(2026, 12, 10),
            isDebt = 0,
            note = "One-off"
        )

        val seriesOnly = com.example.data.model.PersonSummary(person, recurringDays)
        assertEquals(1, seriesOnly.logicalDebtCount)
        assertEquals(1, seriesOnly.activeRecurringCount)
        assertEquals(70.0, seriesOnly.netBalance, 0.0001)

        val withRegular = com.example.data.model.PersonSummary(person, recurringDays + regularDebt)
        assertEquals(2, withRegular.logicalDebtCount)
        assertEquals(1, withRegular.activeRecurringCount)
        assertEquals(95.0, withRegular.netBalance, 0.0001)
    }

    @Test
    fun middleRowSetToDaily_adoptsDuplicateAndFutureMatchAndFillsGapsWithoutDuplicating() {
        val items = listOf(
            RecurrenceScheduler.SeriesCandidateSnapshot(1L, false, false, 0, 1.0, millis(2026, 11, 28, 14, 3), "EGP", null, null, "Payment"),
            RecurrenceScheduler.SeriesCandidateSnapshot(2L, false, false, 0, 1.0, millis(2026, 12, 5, 14, 3), "EGP", null, null, "Payment"),
            RecurrenceScheduler.SeriesCandidateSnapshot(3L, false, false, 0, 1.0, millis(2026, 12, 12, 14, 3), "EGP", null, null, "Payment"),
            RecurrenceScheduler.SeriesCandidateSnapshot(4L, false, false, 0, 1.0, millis(2026, 12, 12, 14, 3), "EGP", null, null, "Payment"),
            RecurrenceScheduler.SeriesCandidateSnapshot(5L, false, false, 0, 1.0, millis(2026, 12, 19, 14, 3), "EGP", null, null, "Payment")
        )
        val now = millis(2026, 12, 20, 10, 0)

        // User clicks middle 12/12 (#3) and makes it recurring DAILY
        val adopted = RecurrenceScheduler.findSeriesCandidateIdsToAdopt(
            editedId = 3L,
            editedIsDebt = 0,
            editedAmount = 1.0,
            originalAmount = 1.0,
            editedCurrencyCode = "EGP",
            editedDateMillis = millis(2026, 12, 12, 14, 3),
            originalDateMillis = millis(2026, 12, 12, 14, 3),
            existingSeriesId = null,
            interval = "DAILY",
            endType = "INDEFINITE",
            endDateMillis = null,
            maxCount = null,
            samePersonItems = items,
            nowMillis = now,
            timeZone = utc,
            editedNote = "Payment"
        )

        // Duplicate 12/12 (#4) AND scheduled 19/12 (#5) are adopted into series 3;
        // earlier weekly entries 28/11 (#1) and 05/12 (#2) stay untouched regular entries.
        assertEquals(mapOf(4L to 20261212L, 5L to 20261219L), adopted)

        // With allowFillBeforeExistingMax = true on initial schedule activation,
        // missing daily gaps 13..18 AND today (20) are generated, while 19/12 is NOT duplicated.
        val plan = RecurrenceScheduler.planSeriesOccurrences(
            anchorMillis = millis(2026, 12, 12, 14, 3),
            interval = "DAILY",
            endType = "INDEFINITE",
            endDateMillis = null,
            maxCount = null,
            existingDays = setOf(20261212L, 20261219L),
            savedLastGeneratedDay = null,
            nowMillis = now,
            timeZone = utc,
            allowFillBeforeExistingMax = true
        )
        assertEquals(
            listOf(20261213L, 20261214L, 20261215L, 20261216L, 20261217L, 20261218L, 20261220L),
            plan.occurrencesToCreate.map { it.dayKey }
        )
        assertEquals(20261220L, plan.newHighWaterDay)
        assertFalse(plan.reachedEnd)

        // Once savedLastGeneratedDay is 20261220L, deleting a past entry (e.g. 15/12) never regenerates it.
        val nextRun = RecurrenceScheduler.planSeriesOccurrences(
            anchorMillis = millis(2026, 12, 12, 14, 3),
            interval = "DAILY",
            endType = "INDEFINITE",
            endDateMillis = null,
            maxCount = null,
            existingDays = setOf(20261212L, 20261213L, 20261214L, 20261216L, 20261217L, 20261218L, 20261219L, 20261220L),
            savedLastGeneratedDay = 20261220L,
            nowMillis = now,
            timeZone = utc,
            allowFillBeforeExistingMax = false
        )
        assertTrue(nextRun.occurrencesToCreate.isEmpty())
    }

    @Test
    fun findSeriesCandidateIdsToAdopt_adoptsMultipleDuplicatesOnScheduledDay() {
        val items = listOf(
            RecurrenceScheduler.SeriesCandidateSnapshot(1L, false, false, 0, 1.0, millis(2026, 12, 12, 14, 3), "EGP", null, null, "Payment"),
            RecurrenceScheduler.SeriesCandidateSnapshot(2L, false, false, 0, 1.0, millis(2026, 12, 19, 14, 3), "EGP", null, null, "Payment"),
            RecurrenceScheduler.SeriesCandidateSnapshot(3L, false, false, 0, 1.0, millis(2026, 12, 19, 14, 3), "EGP", null, null, "Payment"),
            RecurrenceScheduler.SeriesCandidateSnapshot(4L, false, false, 0, 2.0, millis(2026, 12, 19, 14, 3), "EGP", null, null, "Payment")
        )
        val adopted = RecurrenceScheduler.findSeriesCandidateIdsToAdopt(
            editedId = 1L,
            editedIsDebt = 0,
            editedAmount = 1.0,
            originalAmount = 1.0,
            editedCurrencyCode = "EGP",
            editedDateMillis = millis(2026, 12, 12, 14, 3),
            originalDateMillis = millis(2026, 12, 12, 14, 3),
            existingSeriesId = null,
            interval = "WEEKLY",
            endType = "INDEFINITE",
            endDateMillis = null,
            maxCount = null,
            samePersonItems = items,
            nowMillis = millis(2026, 12, 20, 10, 0),
            timeZone = utc,
            editedNote = "Payment"
        )
        assertEquals(mapOf(2L to 20261219L, 3L to 20261219L), adopted)
    }
}
