package com.example.util

import androidx.compose.material3.DatePickerFormatter
import androidx.compose.material3.ExperimentalMaterial3Api
import java.util.Calendar
import java.util.Locale
import java.util.TimeZone

@OptIn(ExperimentalMaterial3Api::class)
object IouDatePickerDefaults {
    private val MONTH_NAMES_EN = arrayOf(
        "January", "February", "March", "April", "May", "June",
        "July", "August", "September", "October", "November", "December"
    )
    private val MONTH_ABBR_EN = arrayOf(
        "Jan", "Feb", "Mar", "Apr", "May", "Jun",
        "Jul", "Aug", "Sep", "Oct", "Nov", "Dec"
    )
    private val DAY_ABBR_EN = arrayOf(
        "Sun", "Mon", "Tue", "Wed", "Thu", "Fri", "Sat"
    )

    private val MONTH_NAMES_AR = arrayOf(
        "يناير", "فبراير", "مارس", "أبريل", "مايو", "يونيو",
        "يوليو", "أغسطس", "سبتمبر", "أكتوبر", "نوفمبر", "ديسمبر"
    )
    private val DAY_ABBR_AR = arrayOf(
        "الأحد", "الاثنين", "الثلاثاء", "الأربعاء", "الخميس", "الجمعة", "السبت"
    )

    val formatter = object : DatePickerFormatter {
        override fun formatMonthYear(monthMillis: Long?, locale: Locale): String? {
            if (monthMillis == null) return null
            val cal = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
                timeInMillis = monthMillis
            }
            val monthIdx = cal.get(Calendar.MONTH)
            val year = cal.get(Calendar.YEAR)
            val isArabic = locale.language == "ar"
            val monthName = if (isArabic) {
                MONTH_NAMES_AR.getOrElse(monthIdx) { MONTH_NAMES_EN.getOrElse(monthIdx) { "" } }
            } else {
                MONTH_NAMES_EN.getOrElse(monthIdx) { "" }
            }
            return "$monthName $year"
        }

        override fun formatDate(dateMillis: Long?, locale: Locale, forContentDescription: Boolean): String? {
            if (dateMillis == null) return null
            val cal = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
                timeInMillis = dateMillis
            }
            val isArabic = locale.language == "ar"
            val monthIdx = cal.get(Calendar.MONTH)
            val day = cal.get(Calendar.DAY_OF_MONTH)
            val year = cal.get(Calendar.YEAR)
            val dayOfWeekIdx = cal.get(Calendar.DAY_OF_WEEK) - 1

            return if (isArabic) {
                val dayName = DAY_ABBR_AR.getOrElse(dayOfWeekIdx) { "" }
                val monthName = MONTH_NAMES_AR.getOrElse(monthIdx) { "" }
                "$dayName، $day $monthName $year"
            } else {
                val dayName = DAY_ABBR_EN.getOrElse(dayOfWeekIdx) { "" }
                val monthName = if (forContentDescription) {
                    MONTH_NAMES_EN.getOrElse(monthIdx) { "" }
                } else {
                    MONTH_ABBR_EN.getOrElse(monthIdx) { "" }
                }
                "$dayName, $monthName $day, $year"
            }
        }
    }

    /**
     * Sanitizes raw ICU strings like "M11" or "2026 M11" into proper human-readable month names.
     */
    fun sanitizeMonthText(text: String): String {
        var res = text
        for (index in MONTH_ABBR_EN.lastIndex downTo 0) {
            val abbr = MONTH_ABBR_EN[index]
            val monthNum = index + 1
            val padded = String.format(Locale.US, "%02d", monthNum)
            res = res.replace(Regex("\\bM$padded\\b"), abbr)
            res = res.replace(Regex("\\bM$monthNum\\b"), abbr)
        }
        return res
    }

    /**
     * Converts a local timestamp into UTC midnight millis expected by Material 3 DatePicker.
     */
    fun localMillisToUtcPickerMillis(localMillis: Long): Long {
        val localCal = Calendar.getInstance().apply { timeInMillis = localMillis }
        val utcCal = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
            clear()
            set(
                localCal.get(Calendar.YEAR),
                localCal.get(Calendar.MONTH),
                localCal.get(Calendar.DAY_OF_MONTH),
                0,
                0,
                0
            )
            set(Calendar.MILLISECOND, 0)
        }
        return utcCal.timeInMillis
    }

    /**
     * Combines the UTC calendar date selected in Material 3 DatePicker with the local time-of-day
     * from [referenceLocalMillis], avoiding timezone day-shifts and midnight timestamp collisions.
     */
    fun combinePickerDateWithTime(
        utcPickerMillis: Long,
        referenceLocalMillis: Long = System.currentTimeMillis()
    ): Long {
        val utcCal = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
            timeInMillis = utcPickerMillis
        }
        val localCal = Calendar.getInstance().apply {
            timeInMillis = referenceLocalMillis
            set(Calendar.YEAR, utcCal.get(Calendar.YEAR))
            set(Calendar.MONTH, utcCal.get(Calendar.MONTH))
            set(Calendar.DAY_OF_MONTH, utcCal.get(Calendar.DAY_OF_MONTH))
        }
        return localCal.timeInMillis
    }
}
