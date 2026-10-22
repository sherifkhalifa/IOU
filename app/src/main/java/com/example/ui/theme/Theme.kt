package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import com.example.util.AppThemeOption
import com.example.util.ThemeHelper

@Composable
fun MyApplicationTheme(
    darkMode: String? = null,
    themeOption: AppThemeOption? = null,
    content: @Composable () -> Unit,
) {
    val context = LocalContext.current
    val currentTheme = themeOption ?: ThemeHelper.getSelectedThemeColor(context)
    val darkModePref = darkMode ?: ThemeHelper.getDarkMode(context)
    val isSystemDark = isSystemInDarkTheme()

    val isDark = when (darkModePref) {
        "DARK" -> true
        "LIGHT" -> false
        else -> isSystemDark
    }

    val primary = currentTheme.primaryColor

    val lightScheme = lightColorScheme(
        primary = primary,
        onPrimary = Color.White,
        primaryContainer = primary.copy(alpha = 0.12f),
        onPrimaryContainer = primary,
        secondary = primary.copy(alpha = 0.8f),
        onSecondary = Color.White,
        background = Color(0xFFF8FAFC),
        surface = Color.White,
        surfaceVariant = Color(0xFFF1F5F9),
        onSurface = Color(0xFF0F172A),
        onSurfaceVariant = Color(0xFF64748B)
    )

    val darkScheme = darkColorScheme(
        primary = primary,
        onPrimary = Color.White,
        primaryContainer = primary.copy(alpha = 0.35f),
        onPrimaryContainer = Color.White,
        secondary = primary.copy(alpha = 0.8f),
        onSecondary = Color.White,
        background = Color(0xFF090D16),
        surface = Color(0xFF131B2E),
        surfaceVariant = Color(0xFF1E293B),
        onSurface = Color(0xFFF1F5F9),
        onSurfaceVariant = Color(0xFF94A3B8)
    )

    val colorScheme = if (isDark) darkScheme else lightScheme

    MaterialTheme(
        colorScheme = colorScheme,
        typography = Typography,
        content = content
    )
}
