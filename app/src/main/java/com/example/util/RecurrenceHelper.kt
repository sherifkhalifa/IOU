package com.example.util

object RecurrenceHelper {
    data class WeekdayOption(
        val code: String,
        val shortEn: String,
        val shortAr: String,
        val shortFr: String,
        val shortEs: String,
        val shortDe: String
    )

    val WEEKDAYS = listOf(
        WeekdayOption("SAT", "Sat", "السبت", "Sam", "Sáb", "Sa"),
        WeekdayOption("SUN", "Sun", "الأحد", "Dim", "Dom", "So"),
        WeekdayOption("MON", "Mon", "الاثنين", "Lun", "Lun", "Mo"),
        WeekdayOption("TUE", "Tue", "الثلاثاء", "Mar", "Mar", "Di"),
        WeekdayOption("WED", "Wed", "الأربعاء", "Mer", "Mié", "Mi"),
        WeekdayOption("THU", "Thu", "الخميس", "Jeu", "Jue", "Do"),
        WeekdayOption("FRI", "Fri", "الجمعة", "Ven", "Vie", "Fr")
    )

    private val VALID_CODES = WEEKDAYS.map { it.code }.toSet()

    data class ParsedRecurrence(
        val baseInterval: String, // "MONTHLY", "WEEKLY", "DAILY", "YEARLY", "CUSTOM"
        val selectedDays: Set<String> = emptySet(),
        val customValue: String = "3",
        val customUnit: String = "Days"
    )

    fun parseInterval(raw: String?): ParsedRecurrence {
        if (raw.isNullOrBlank()) {
            return ParsedRecurrence(baseInterval = "MONTHLY")
        }
        val trimmed = raw.trim()
        if (trimmed == "DAILY") {
            return ParsedRecurrence(baseInterval = "DAILY", selectedDays = emptySet())
        }
        if (trimmed.startsWith("DAILY:")) {
            val daysPart = trimmed.removePrefix("DAILY:")
            val parsedDays = daysPart.split(",")
                .map { it.trim().uppercase() }
                .filter { it in VALID_CODES }
                .toSet()
            return ParsedRecurrence(
                baseInterval = "DAILY",
                selectedDays = if (parsedDays.size == WEEKDAYS.size) emptySet() else parsedDays
            )
        }
        if (trimmed in listOf("WEEKLY", "MONTHLY", "YEARLY")) {
            return ParsedRecurrence(baseInterval = trimmed)
        }
        if (trimmed.startsWith("Every ")) {
            val parts = trimmed.removePrefix("Every ").split(" ")
            val value = parts.getOrNull(0) ?: "3"
            val unit = parts.getOrNull(1) ?: "Days"
            return ParsedRecurrence(
                baseInterval = "CUSTOM",
                customValue = value,
                customUnit = unit
            )
        }
        return ParsedRecurrence(baseInterval = "MONTHLY")
    }

    fun encodeDailyInterval(selectedDays: Set<String>): String {
        val cleaned = selectedDays.map { it.uppercase() }.filter { it in VALID_CODES }.toSet()
        if (cleaned.isEmpty() || cleaned.size >= WEEKDAYS.size) {
            return "DAILY"
        }
        val ordered = WEEKDAYS.map { it.code }.filter { it in cleaned }
        return "DAILY:${ordered.joinToString(",")}"
    }

    fun formatRecurrenceBadge(interval: String?, isRecurrenceActive: Boolean): String {
        if (!isRecurrenceActive) return "Paused"
        val parsed = parseInterval(interval)
        return when (parsed.baseInterval) {
            "DAILY" -> {
                if (parsed.selectedDays.isEmpty()) {
                    "Daily"
                } else {
                    val labels = WEEKDAYS
                        .filter { it.code in parsed.selectedDays }
                        .joinToString(", ") { it.shortEn }
                    "Daily ($labels)"
                }
            }
            "WEEKLY" -> "Weekly"
            "YEARLY" -> "Yearly"
            "CUSTOM" -> interval ?: "Custom"
            else -> "Monthly"
        }
    }
}
