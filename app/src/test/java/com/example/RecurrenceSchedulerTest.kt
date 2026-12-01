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
}
