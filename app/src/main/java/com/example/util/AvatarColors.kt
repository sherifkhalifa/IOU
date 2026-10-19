package com.example.util

import androidx.compose.ui.graphics.Color
import kotlin.math.abs

object AvatarColors {
    val PALETTE = listOf(
        Color(0xFF2563EB), // Blue 0
        Color(0xFF0D9488), // Teal 1
        Color(0xFF7C3AED), // Violet 2
        Color(0xFFDB2777), // Pink 3
        Color(0xFFEA580C), // Orange 4
        Color(0xFF059669), // Emerald 5
        Color(0xFF4F46E5), // Indigo 6
        Color(0xFFD97706), // Amber 7
        Color(0xFFE11D48), // Rose 8
        Color(0xFF0284C7), // Sky 9
        Color(0xFF9333EA), // Purple 10
        Color(0xFF475569)  // Slate 11
    )

    fun getColor(index: Int): Color {
        val safeIndex = abs(index) % PALETTE.size
        return PALETTE[safeIndex]
    }

    fun getInitials(name: String, customInitials: String? = null): String {
        if (!customInitials.isNullOrBlank()) {
            return customInitials.trim().take(3).uppercase()
        }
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
