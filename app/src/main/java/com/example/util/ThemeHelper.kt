package com.example.util

import android.content.Context
import androidx.compose.ui.graphics.Color

data class AppThemeOption(
    val name: String,
    val primaryColor: Color,
    val hexString: String
)

object ThemeHelper {
    private const val PREFS_NAME = "iou_theme_prefs"
    private const val KEY_THEME_COLOR = "theme_color"
    private const val KEY_DARK_MODE = "dark_mode" // "LIGHT", "DARK", "SYSTEM"
    private const val KEY_DEFAULT_DEBT_TYPE = "default_debt_type" // "I_OWE", "THEY_OWE"

    val THEME_BLUE = AppThemeOption("Classic Blue", Color(0xFF2055B8), "#2055B8")
    val THEME_EMERALD = AppThemeOption("Emerald Green", Color(0xFF0D9488), "#0D9488")
    val THEME_NAVY = AppThemeOption("Deep Navy", Color(0xFF1E3A8A), "#1E3A8A")
    val THEME_PURPLE = AppThemeOption("Royal Purple", Color(0xFF7C3AED), "#7C3AED")
    val THEME_CHARCOAL = AppThemeOption("Charcoal Slate", Color(0xFF334155), "#334155")

    val ALL_THEMES = listOf(THEME_BLUE, THEME_EMERALD, THEME_NAVY, THEME_PURPLE, THEME_CHARCOAL)

    private fun getPrefs(context: Context) = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun getSelectedThemeColor(context: Context): AppThemeOption {
        val hex = getPrefs(context).getString(KEY_THEME_COLOR, THEME_BLUE.hexString)
        return ALL_THEMES.find { it.hexString == hex } ?: THEME_BLUE
    }

    fun setSelectedThemeColor(context: Context, theme: AppThemeOption) {
        getPrefs(context).edit().putString(KEY_THEME_COLOR, theme.hexString).apply()
    }

    fun getDarkMode(context: Context): String {
        return getPrefs(context).getString(KEY_DARK_MODE, "LIGHT") ?: "LIGHT"
    }

    fun setDarkMode(context: Context, mode: String) {
        getPrefs(context).edit().putString(KEY_DARK_MODE, mode).apply()
    }

    fun getDefaultDebtType(context: Context): String {
        // User requested: "make the default i owe and a setting to change the default"
        return getPrefs(context).getString(KEY_DEFAULT_DEBT_TYPE, "I_OWE") ?: "I_OWE"
    }

    fun setDefaultDebtType(context: Context, type: String) {
        getPrefs(context).edit().putString(KEY_DEFAULT_DEBT_TYPE, type).apply()
    }

    private const val KEY_SHOW_BALANCE_SUMMARY = "show_balance_summary"

    fun getShowBalanceSummary(context: Context): Boolean {
        // User requested: "dont want net balance or total they owe or total i owe or at least show an x on top and a setting to restore"
        return getPrefs(context).getBoolean(KEY_SHOW_BALANCE_SUMMARY, false)
    }

    fun setShowBalanceSummary(context: Context, show: Boolean) {
        getPrefs(context).edit().putBoolean(KEY_SHOW_BALANCE_SUMMARY, show).apply()
    }
}

