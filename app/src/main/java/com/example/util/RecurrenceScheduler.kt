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
        timeZone: TimeZone = TimeZone.getDefault(),
        allowFillBeforeExistingMax: Boolean = false
    ): RecurrencePlanResult {
        val parsed = RecurrenceHelper.parseInterval(interval)
        val anchorDay = toDayKey(anchorMillis, timeZone)
        val todayDay = toDayKey(nowMillis, timeZone)
        val baseHighWater = if (allowFillBeforeExistingMax) {
            maxOf(anchorDay, savedLastGeneratedDay ?: anchorDay)
        } else {
            maxOf(
                anchorDay,
                savedLastGeneratedDay ?: anchorDay,
                existingDays.maxOrNull() ?: anchorDay
            )
        }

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
     * Lightweight snapshot for pure JVM-testable series matching and split-series reconciliation.
     */
    data class SeriesCandidateSnapshot(
        val id: Long,
        val isDeleted: Boolean,
        val isRecurring: Boolean,
        val isDebt: Int,
        val amount: Double,
        val dateMillis: Long,
        val currencyCode: String?,
        val recurrenceSeriesId: Long?,
        val recurrenceInterval: String? = null,
        val note: String? = null
    )

    private fun normalizeNote(note: String?): String = note?.trim()?.lowercase().orEmpty()

    private fun normalizeInterval(interval: String?): String = interval?.trim()?.uppercase().orEmpty()

    private fun normalizeCurrency(currency: String?): String = currency?.trim()?.uppercase().orEmpty()

    /**
     * Notes are compatible when either side is blank or when trimmed lowercase text matches.
     */
    fun notesCompatibleForSeries(noteA: String?, noteB: String?): Boolean {
        val a = normalizeNote(noteA)
        val b = normalizeNote(noteB)
        return a.isEmpty() || b.isEmpty() || a == b
    }

    /**
     * Intervals are compatible for merging split series only when both sides specify
     * the same non-empty normalized interval (prevents accidentally merging unrelated schedules).
     */
    fun intervalsCompatibleForMerge(intervalA: String?, intervalB: String?): Boolean {
        val a = normalizeInterval(intervalA)
        val b = normalizeInterval(intervalB)
        return a.isNotEmpty() && b.isNotEmpty() && a == b
    }

    private fun amountsMatch(a: Double, b: Double): Boolean = kotlin.math.abs(a - b) < 0.0001

    /**
     * Determines which existing entries for the same contact should be adopted into the same
     * recurring series when turning recurring ON (or modifying schedule) on [editedId].
     *
     * Rules:
     * 1. Existing non-deleted siblings already in [existingSeriesId] are always retained in
     *    the series (even if amount/date was edited or one of them was already recurring).
     * 2. Unlinked rows (`recurrenceSeriesId == null`) on exact scheduled days after either
     *    [editedDateMillis] or [originalDateMillis] are adopted if they match `isDebt`,
     *    `currencyCode`, either [editedAmount] or [originalAmount], and compatible `note`.
     * 3. Split series created by earlier builds (different non-null `recurrenceSeriesId`) are
     *    merged ONLY when they match `isDebt`, `currencyCode`, amount, compatible `note`,
     *    identical non-empty `recurrenceInterval`, AND share at least one scheduled/anchor day.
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
        timeZone: TimeZone = TimeZone.getDefault(),
        editedNote: String? = null
    ): Map<Long, Long> {
        val result = LinkedHashMap<Long, Long>()
        val adoptedDays = HashSet<Long>()
        val effectiveCurrency = normalizeCurrency(editedCurrencyCode)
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
        val editedDay = toDayKey(editedDateMillis, timeZone)
        val originalDay = originalDateMillis?.let { toDayKey(it, timeZone) }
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
        if (originalDay != null && originalDay != editedDay) {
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

        // 3. Merge split series that clearly represent the same recurring schedule
        val anchorAndExpectedDays = HashSet<Long>(expectedDays).apply {
            add(editedDay)
            if (originalDay != null) add(originalDay)
            addAll(adoptedDays)
        }
        val otherSeriesGroups = samePersonItems
            .filter {
                !it.isDeleted &&
                    it.id != editedId &&
                    it.id !in result.keys &&
                    it.recurrenceSeriesId != null &&
                    it.recurrenceSeriesId != existingSeriesId
            }
            .groupBy { it.recurrenceSeriesId!! }

        for ((_, groupItems) in otherSeriesGroups) {
            val groupInterval = groupItems
                .sortedWith(compareByDescending<SeriesCandidateSnapshot> { it.isRecurring }.thenByDescending { it.dateMillis }.thenByDescending { it.id })
                .firstNotNullOfOrNull { it.recurrenceInterval?.takeIf { s -> s.isNotBlank() } }
            if (!intervalsCompatibleForMerge(interval, groupInterval)) continue

            val hasCompatibleAnchor = groupItems.any { other ->
                val day = toDayKey(other.dateMillis, timeZone)
                day in anchorAndExpectedDays &&
                    other.isDebt == editedIsDebt &&
                    normalizeCurrency(other.currencyCode) == effectiveCurrency &&
                    (
                        amountsMatch(other.amount, editedAmount) ||
                            (originalAmount != null && amountsMatch(other.amount, originalAmount))
                    ) &&
                    notesCompatibleForSeries(editedNote, other.note)
            }
            if (hasCompatibleAnchor) {
                groupItems.forEach { member ->
                    val day = toDayKey(member.dateMillis, timeZone)
                    result[member.id] = day
                    adoptedDays.add(day)
                }
            }
        }

        val adoptableUnlinkedDays = HashSet<Long>(expectedDays).apply {
            add(editedDay)
            if (originalDay != null) add(originalDay)
        }

        // 4. Adopt ALL matching unlinked entries on the anchor day or scheduled days
        //    (including exact duplicates on the same day) so they share one unique series code
        //    and show "Past repeat" instead of being orphaned or duplicated.
        val unlinkedMatches = samePersonItems
            .filter { other ->
                other.id != editedId &&
                    !other.isDeleted &&
                    other.id !in result.keys &&
                    other.recurrenceSeriesId == null &&
                    other.isDebt == editedIsDebt &&
                    normalizeCurrency(other.currencyCode) == effectiveCurrency &&
                    (
                        amountsMatch(other.amount, editedAmount) ||
                            (originalAmount != null && amountsMatch(other.amount, originalAmount))
                    ) &&
                    notesCompatibleForSeries(editedNote, other.note)
            }
            .sortedWith(
                compareBy<SeriesCandidateSnapshot> {
                    if (amountsMatch(it.amount, editedAmount)) 0 else 1
                }
                    .thenBy { it.dateMillis }
                    .thenBy { it.id }
            )

        for (candidate in unlinkedMatches) {
            val candidateDay = toDayKey(candidate.dateMillis, timeZone)
            if (candidateDay in adoptableUnlinkedDays) {
                result[candidate.id] = candidateDay
                adoptedDays.add(candidateDay)
            }
        }

        return result
    }

    /**
     * Identifies split recurring series for the same contact that overlap on at least one exact
     * calendar dayKey and share identical `isDebt`, `currencyCode`, `amount`, compatible `note`,
     * and identical non-empty `recurrenceInterval`.
     *
     * Returns `(sourceSeriesId, targetSeriesId)` pairs to merge non-destructively (no debt rows
     * are ever deleted). Target prefers the larger group, breaking ties by lowest seriesId.
     */
    fun findSplitSeriesIdsToMerge(
        samePersonSeriesItems: List<SeriesCandidateSnapshot>,
        timeZone: TimeZone = TimeZone.getDefault()
    ): List<Pair<Long, Long>> {
        val grouped = samePersonSeriesItems
            .filter { !it.isDeleted }
            .groupBy { it.recurrenceSeriesId ?: it.id }
        if (grouped.size < 2) return emptyList()

        data class SeriesSignature(
            val seriesId: Long,
            val size: Int,
            val hasRecurringHead: Boolean,
            val isDebt: Int,
            val amount: Double,
            val currency: String,
            val interval: String?,
            val notes: Set<String>,
            val dayKeys: Set<Long>
        )

        val signatures = grouped.map { (seriesId, items) ->
            val effectiveInterval = items
                .sortedWith(compareByDescending<SeriesCandidateSnapshot> { it.isRecurring }.thenByDescending { it.dateMillis }.thenByDescending { it.id })
                .firstNotNullOfOrNull { it.recurrenceInterval?.takeIf { s -> s.isNotBlank() } }
                ?.let(::normalizeInterval)

            val rep = items.maxWith(
                compareBy<SeriesCandidateSnapshot> { it.isRecurring }
                    .thenBy { it.dateMillis }
                    .thenBy { it.id }
            )
            SeriesSignature(
                seriesId = seriesId,
                size = items.size,
                hasRecurringHead = items.any { it.isRecurring },
                isDebt = rep.isDebt,
                amount = rep.amount,
                currency = normalizeCurrency(rep.currencyCode),
                interval = effectiveInterval,
                notes = items.map { normalizeNote(it.note) }.filter { it.isNotEmpty() }.toSet(),
                dayKeys = items.map { toDayKey(it.dateMillis, timeZone) }.toSet()
            )
        }
        if (signatures.size < 2) return emptyList()

        val parent = signatures.associate { it.seriesId to it.seriesId }.toMutableMap()
        val sigById = signatures.associateBy { it.seriesId }

        fun find(x: Long): Long {
            var cur = x
            while (parent[cur] != cur) {
                parent[cur] = parent[parent[cur]!!]!!
                cur = parent[cur]!!
            }
            return cur
        }

        fun union(a: Long, b: Long) {
            val ra = find(a)
            val rb = find(b)
            if (ra == rb) return
            val sa = sigById[ra]!!
            val sb = sigById[rb]!!
            val aWins = when {
                sa.hasRecurringHead != sb.hasRecurringHead -> sa.hasRecurringHead
                sa.size != sb.size -> sa.size > sb.size
                else -> ra < rb
            }
            if (aWins) {
                parent[rb] = ra
            } else {
                parent[ra] = rb
            }
        }

        for (i in 0 until signatures.size) {
            val a = signatures[i]
            for (j in i + 1 until signatures.size) {
                val b = signatures[j]
                if (a.isDebt != b.isDebt) continue
                if (a.currency != b.currency) continue
                if (!amountsMatch(a.amount, b.amount)) continue
                val intervalsMatch = when {
                    a.interval != null && b.interval != null -> a.interval == b.interval
                    a.interval != null && !b.hasRecurringHead -> true
                    b.interval != null && !a.hasRecurringHead -> true
                    else -> false
                }
                if (!intervalsMatch) continue
                if (a.notes.isNotEmpty() && b.notes.isNotEmpty() && a.notes.intersect(b.notes).isEmpty()) continue
                if (a.dayKeys.intersect(b.dayKeys).isEmpty()) continue
                union(a.seriesId, b.seriesId)
            }
        }

        return signatures.mapNotNull { sig ->
            val root = find(sig.seriesId)
            if (root != sig.seriesId) sig.seriesId to root else null
        }.sortedBy { it.first }
    }
}
