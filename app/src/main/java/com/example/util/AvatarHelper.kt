package com.example.util

import androidx.compose.ui.graphics.Color
import kotlin.math.abs

object AvatarHelper {
    private val palette = listOf(
        Color(0xFF0D9488), // Teal
        Color(0xFF2563EB), // Blue
        Color(0xFF7C3AED), // Violet
        Color(0xFFDB2777), // Pink
        Color(0xFFEA580C), // Orange
        Color(0xFF059669), // Emerald
        Color(0xFF4F46E5), // Indigo
        Color(0xFFD97706), // Amber
        Color(0xFFE11D48), // Rose
        Color(0xFF0284C7), // Sky
        Color(0xFF9333EA), // Purple
        Color(0xFF16A34A)  // Green
    )

    fun getColorForName(name: String): Color {
        if (name.isBlank()) return palette[0]
        val index = abs(name.trim().lowercase().hashCode()) % palette.size
        return palette[index]
    }

    fun getInitials(name: String): String {
        val trimmed = name.trim()
        if (trimmed.isEmpty()) return "?"
        val parts = trimmed.split("\\s+".toRegex()).filter { it.isNotEmpty() }
        return when {
            parts.size >= 2 -> {
                val first = parts[0].first().uppercaseChar()
                val second = parts[1].first().uppercaseChar()
                "$first$second"
            }
            parts.size == 1 -> {
                val first = parts[0].first().uppercaseChar()
                if (parts[0].length > 1) {
                    val second = parts[0][1].uppercaseChar()
                    "$first$second"
                } else {
                    first.toString()
                }
            }
            else -> "?"
        }
    }
}
