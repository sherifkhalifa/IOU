package com.example.util

import java.util.Calendar
import java.util.TimeZone

data class PlannedOccurrence(
    val timestampMillis: Long,
    val dayKey: Long
)

data class RecurrencePlanResult(
    val occurrencesToCreate: List<PlannedOccurrence>,
    val newHighWaterDay: Long,
    val reachedEnd: Boolean
)

object RecurrenceScheduler {
    private const val MAX_STEPS_SAFETY_CAP = 3650

    fun toDayKey(millis: Long, timeZone: TimeZone = TimeZone.getDefault()): Long {
        val cal = Calendar.getInstance(timeZone).apply { timeInMillis = millis }
        val y = cal.get(Calendar.YEAR).toLong()
        val m = (cal.get(Calendar.MONTH) + 1).toLong()
        val d = cal.get(Calendar.DAY_OF_MONTH).toLong()
        return y * 10000L + m * 100L + d
    }

    private fun weekdayCodeForCalendar(cal: Calendar): String {
        return when (cal.get(Calendar.DAY_OF_WEEK)) {
            Calendar.SATURDAY -> "SAT"
            Calendar.SUNDAY -> "SUN"
            Calendar.MONDAY -> "MON"
            Calendar.TUESDAY -> "TUE"
            Calendar.WEDNESDAY -> "WED"
            Calendar.THURSDAY -> "THU"
            Calendar.FRIDAY -> "FRI"
            else -> ""
        }
    }

    private fun computeCalendarForStep(
        anchorMillis: Long,
        parsed: RecurrenceHelper.ParsedRecurrence,
        stepIndex: Int,
        timeZone: TimeZone
    ): Calendar {
        val cal = Calendar.getInstance(timeZone).apply { timeInMillis = anchorMillis }
        when (parsed.baseInterval) {
            "DAILY" -> cal.add(Calendar.DAY_OF_YEAR, stepIndex)
            "WEEKLY" -> cal.add(Calendar.WEEK_OF_YEAR, stepIndex)
            "MONTHLY" -> cal.add(Calendar.MONTH, stepIndex)
            "YEARLY" -> cal.add(Calendar.YEAR, stepIndex)
            "CUSTOM" -> {
                val n = parsed.customValue.trim().toIntOrNull()?.coerceAtLeast(1) ?: 1
                val unit = parsed.customUnit.trim().lowercase()
                when {
                    unit.startsWith("week") -> cal.add(Calendar.WEEK_OF_YEAR, stepIndex * n)
                    unit.startsWith("month") -> cal.add(Calendar.MONTH, stepIndex * n)
                    unit.startsWith("year") -> cal.add(Calendar.YEAR, stepIndex * n)
                    else -> cal.add(Calendar.DAY_OF_YEAR, stepIndex * n)
                }
            }
            else -> cal.add(Calendar.MONTH, stepIndex)
        }
        return cal
    }

    /**
     * Computes all missing due occurrences strictly after the anchor up through [nowMillis]
     * in local calendar day order, supporting both retrograde backfill and future rollovers.
     *
     * Rules:
     * - Anchor counts as scheduled occurrence #1 for OCCURRENCES stop mode.
     * - Always computes step timestamps directly from [anchorMillis] so month-end dates
     *   (e.g. Jan 31 -> Feb 28 -> Mar 31) and DST boundaries never drift.
     * - Compares dates by canonical YYYYMMDD local day key so time-of-day differences never
     *   skip or duplicate occurrences.
     * - Never generates any occurrence on or before [savedLastGeneratedDay] or present in
     *   [existingDays].
     */
    fun planSeriesOccurrences(
        anchorMillis: Long,
        interval: String?,
        endType: String?,
        endDateMillis: Long?,
        maxCount: Int?,
        existingDays: Set<Long>,
        savedLastGeneratedDay: Long?,
        nowMillis: Long,
        timeZone: TimeZone = TimeZone.getDefault()
    ): RecurrencePlanResult {
        val parsed = RecurrenceHelper.parseInterval(interval)
        val anchorDay = toDayKey(anchorMillis, timeZone)
        val todayDay = toDayKey(nowMillis, timeZone)
        val baseHighWater = maxOf(
            anchorDay,
            savedLastGeneratedDay ?: anchorDay,
            existingDays.maxOrNull() ?: anchorDay
        )

        val normalizedEndType = endType?.trim()?.uppercase() ?: "INDEFINITE"
        val untilDay = if (normalizedEndType == "UNTIL_DATE" && endDateMillis != null) {
            toDayKey(endDateMillis, timeZone)
        } else null
        val targetMaxCount = if (normalizedEndType == "OCCURRENCES") {
            (maxCount ?: 1).coerceAtLeast(1)
        } else null

        if (untilDay != null && anchorDay > untilDay) {
            return RecurrencePlanResult(
                occurrencesToCreate = emptyList(),
                newHighWaterDay = baseHighWater,
                reachedEnd = true
            )
        }
        if (targetMaxCount != null && targetMaxCount <= 1) {
            return RecurrencePlanResult(
                occurrencesToCreate = emptyList(),
                newHighWaterDay = baseHighWater,
                reachedEnd = anchorDay <= todayDay
            )
        }

        val toCreate = mutableListOf<PlannedOccurrence>()
        var latestDay = baseHighWater
        var reachedEnd = false
        var scheduledCount = 1 // Anchor counts as #1
        var stepIndex = 1
        var iterations = 0

        while (iterations < MAX_STEPS_SAFETY_CAP) {
            iterations++
            val candidateCal = computeCalendarForStep(anchorMillis, parsed, stepIndex, timeZone)
            val candidateDay = toDayKey(candidateCal.timeInMillis, timeZone)
            stepIndex++

            // If DAILY with specific weekday filter, skip non-matching weekdays
            if (parsed.baseInterval == "DAILY" && parsed.selectedDays.isNotEmpty()) {
                val code = weekdayCodeForCalendar(candidateCal)
                if (code !in parsed.selectedDays) {
                    if (untilDay != null && candidateDay > untilDay) {
                        reachedEnd = true
                        break
                    }
                    if (candidateDay > todayDay) {
                        break
                    }
                    continue
                }
            }

            if (untilDay != null && candidateDay > untilDay) {
                reachedEnd = true
                break
            }

            if (candidateDay > todayDay) {
                break
            }

            scheduledCount++
            if (candidateDay > baseHighWater && candidateDay !in existingDays) {
                toCreate.add(
                    PlannedOccurrence(
                        timestampMillis = candidateCal.timeInMillis,
                        dayKey = candidateDay
                    )
                )
            }
            if (candidateDay > latestDay) {
                latestDay = candidateDay
            }

            if (targetMaxCount != null && scheduledCount >= targetMaxCount) {
                reachedEnd = true
                break
            }
        }

        return RecurrencePlanResult(
            occurrencesToCreate = toCreate,
            newHighWaterDay = latestDay,
            reachedEnd = reachedEnd
        )
    }

    /**
     * Computes all scheduled occurrence YYYYMMDD day keys strictly after [anchorMillis]
     * up through [upToMillis] (respecting interval, selected weekdays, UNTIL_DATE, and OCCURRENCES).
     * Used when turning an existing entry into a recurring head so already-existing matching
     * entries on later scheduled dates are adopted into the series instead of duplicated.
     */
    fun computeScheduledDayKeysAfterAnchor(
        anchorMillis: Long,
        interval: String?,
        endType: String?,
        endDateMillis: Long?,
        maxCount: Int?,
        upToMillis: Long,
        timeZone: TimeZone = TimeZone.getDefault()
    ): Set<Long> {
        val parsed = RecurrenceHelper.parseInterval(interval)
        val anchorDay = toDayKey(anchorMillis, timeZone)
        val maxDay = toDayKey(upToMillis, timeZone)
        val normalizedEndType = endType?.trim()?.uppercase() ?: "INDEFINITE"
        val untilDay = if (normalizedEndType == "UNTIL_DATE" && endDateMillis != null) {
            toDayKey(endDateMillis, timeZone)
        } else null
        val targetMaxCount = if (normalizedEndType == "OCCURRENCES") {
            (maxCount ?: 1).coerceAtLeast(1)
        } else null

        if (untilDay != null && anchorDay > untilDay) return emptySet()
        if (targetMaxCount != null && targetMaxCount <= 1) return emptySet()

        val days = LinkedHashSet<Long>()
        var scheduledCount = 1
        var stepIndex = 1
        var iterations = 0

        while (iterations < MAX_STEPS_SAFETY_CAP) {
            iterations++
            val candidateCal = computeCalendarForStep(anchorMillis, parsed, stepIndex, timeZone)
            val candidateDay = toDayKey(candidateCal.timeInMillis, timeZone)
            stepIndex++

            if (parsed.baseInterval == "DAILY" && parsed.selectedDays.isNotEmpty()) {
                val code = weekdayCodeForCalendar(candidateCal)
                if (code !in parsed.selectedDays) {
                    if ((untilDay != null && candidateDay > untilDay) || candidateDay > maxDay) {
                        break
                    }
                    continue
                }
            }
            if ((untilDay != null && candidateDay > untilDay) || candidateDay > maxDay) {
                break
            }

            scheduledCount++
            days.add(candidateDay)

            if (targetMaxCount != null && scheduledCount >= targetMaxCount) {
                break
            }
        }
        return days
    }

    /**
     * Lightweight snapshot for pure JVM-testable series matching during debt updates.
     */
    data class SeriesCandidateSnapshot(
        val id: Long,
        val isDeleted: Boolean,
        val isRecurring: Boolean,
        val isDebt: Int,
        val amount: Double,
        val dateMillis: Long,
        val currencyCode: String?,
        val recurrenceSeriesId: Long?
    )

    /**
     * Determines which existing entries for the same contact should be adopted into the same
     * recurring series when turning recurring ON (or modifying schedule) on [editedId].
     *
     * Rules:
     * - Existing non-deleted siblings already in [existingSeriesId] are always retained in
     *   the series (even if amount/date was edited or one of them was already recurring).
     * - Unlinked rows (`recurrenceSeriesId == null`) on exact scheduled days after either
     *   [editedDateMillis] or [originalDateMillis] are adopted if they match `isDebt`,
     *   `currencyCode`, and either [editedAmount] or [originalAmount].
     * - Never adopts unrelated active series belonging to a different non-null series ID.
     */
    fun findSeriesCandidateIdsToAdopt(
        editedId: Long,
        editedIsDebt: Int,
        editedAmount: Double,
        originalAmount: Double?,
        editedCurrencyCode: String?,
        editedDateMillis: Long,
        originalDateMillis: Long?,
        existingSeriesId: Long?,
        interval: String?,
        endType: String?,
        endDateMillis: Long?,
        maxCount: Int?,
        samePersonItems: List<SeriesCandidateSnapshot>,
        nowMillis: Long,
        timeZone: TimeZone = TimeZone.getDefault()
    ): Map<Long, Long> {
        val result = LinkedHashMap<Long, Long>()
        val adoptedDays = HashSet<Long>()
        val effectiveCurrency = editedCurrencyCode?.trim().orEmpty()
        val maxCandidateMillis = maxOf(
            nowMillis,
            editedDateMillis,
            samePersonItems.filter { !it.isDeleted }.maxOfOrNull { it.dateMillis } ?: nowMillis
        )

        // 1. Always preserve non-deleted siblings already belonging to existingSeriesId
        if (existingSeriesId != null) {
            samePersonItems
                .filter { !it.isDeleted && it.id != editedId && (it.recurrenceSeriesId == existingSeriesId || it.id == existingSeriesId) }
                .forEach { sibling ->
                    val day = toDayKey(sibling.dateMillis, timeZone)
                    result[sibling.id] = day
                    adoptedDays.add(day)
                }
        }

        // 2. Compute expected scheduled days strictly after the edited anchor (and original anchor if shifted)
        val expectedDays = LinkedHashSet<Long>()
        expectedDays.addAll(
            computeScheduledDayKeysAfterAnchor(
                anchorMillis = editedDateMillis,
                interval = interval,
                endType = endType,
                endDateMillis = endDateMillis,
                maxCount = maxCount,
                upToMillis = maxCandidateMillis,
                timeZone = timeZone
            )
        )
        if (originalDateMillis != null && toDayKey(originalDateMillis, timeZone) != toDayKey(editedDateMillis, timeZone)) {
            expectedDays.addAll(
                computeScheduledDayKeysAfterAnchor(
                    anchorMillis = originalDateMillis,
                    interval = interval,
                    endType = endType,
                    endDateMillis = endDateMillis,
                    maxCount = maxCount,
                    upToMillis = maxCandidateMillis,
                    timeZone = timeZone
                )
            )
        }
        if (expectedDays.isEmpty()) return result

        // 3. Adopt matching unlinked entries on those scheduled days (exact edited amount preferred)
        val unlinkedMatches = samePersonItems
            .filter { other ->
                other.id != editedId &&
                    !other.isDeleted &&
                    other.id !in result.keys &&
                    other.recurrenceSeriesId == null &&
                    other.isDebt == editedIsDebt &&
                    other.currencyCode?.trim().orEmpty().equals(effectiveCurrency, ignoreCase = true) &&
                    (
                        kotlin.math.abs(other.amount - editedAmount) < 0.0001 ||
                            (originalAmount != null && kotlin.math.abs(other.amount - originalAmount) < 0.0001)
                    )
            }
            .sortedWith(
                compareBy<SeriesCandidateSnapshot> {
                    if (kotlin.math.abs(it.amount - editedAmount) < 0.0001) 0 else 1
                }
                    .thenBy { it.dateMillis }
                    .thenBy { it.id }
            )

        for (candidate in unlinkedMatches) {
            val candidateDay = toDayKey(candidate.dateMillis, timeZone)
            if (candidateDay in expectedDays && adoptedDays.add(candidateDay)) {
                result[candidate.id] = candidateDay
            }
        }

        return result
    }
}
