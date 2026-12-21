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
    val THEME_CORAL = AppThemeOption("Coral Red", Color(0xFFFF5252), "#FF5252")
    val THEME_AMOLED = AppThemeOption("Dark AMOLED", Color(0xFF121212), "#121212")

    val ALL_THEMES = listOf(THEME_BLUE, THEME_EMERALD, THEME_NAVY, THEME_PURPLE, THEME_CHARCOAL, THEME_CORAL, THEME_AMOLED)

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
        return getPrefs(context).getString(KEY_DEFAULT_DEBT_TYPE, "I_OWE") ?: "I_OWE"
    }

    fun setDefaultDebtType(context: Context, type: String) {
        getPrefs(context).edit().putString(KEY_DEFAULT_DEBT_TYPE, type).apply()
    }

    private const val KEY_SHOW_BALANCE_SUMMARY = "show_balance_summary"

    fun getShowBalanceSummary(context: Context): Boolean {
        return getPrefs(context).getBoolean(KEY_SHOW_BALANCE_SUMMARY, false)
    }

    fun setShowBalanceSummary(context: Context, show: Boolean) {
        getPrefs(context).edit().putBoolean(KEY_SHOW_BALANCE_SUMMARY, show).apply()
    }

    // --- Default Start Tab (0: Favorites, 1: People, 2: Debts) ---
    private const val KEY_DEFAULT_START_TAB = "default_start_tab"
    private const val KEY_DEFAULT_START_TAB_V2 = "default_start_tab_v2"

    fun getDefaultStartTab(context: Context): Int {
        val prefs = getPrefs(context)
        if (!prefs.contains(KEY_DEFAULT_START_TAB_V2)) {
            val migrated = if (prefs.contains(KEY_DEFAULT_START_TAB)) {
                when (prefs.getInt(KEY_DEFAULT_START_TAB, 0)) {
                    0 -> 1 // Previous People -> Middle (1)
                    1 -> 0 // Previous Favorites -> Left (0)
                    2 -> 2 // Debts -> Right (2)
                    else -> 1
                }
            } else {
                1 // Default to People (Middle)
            }
            prefs.edit().putInt(KEY_DEFAULT_START_TAB_V2, migrated).apply()
            return migrated
        }
        return prefs.getInt(KEY_DEFAULT_START_TAB_V2, 1)
    }

    fun setDefaultStartTab(context: Context, tabIndex: Int) {
        getPrefs(context).edit().putInt(KEY_DEFAULT_START_TAB_V2, tabIndex).apply()
    }

    private const val KEY_CUSTOM_BACKUP_URI = "custom_backup_uri"

    fun getCustomBackupUri(context: Context): String? {
        return getPrefs(context).getString(KEY_CUSTOM_BACKUP_URI, null)
    }

    fun setCustomBackupUri(context: Context, uriString: String?) {
        getPrefs(context).edit().putString(KEY_CUSTOM_BACKUP_URI, uriString).apply()
    }

    // --- View Mode (Square Grid, Dialer Rounded, List View) ---
    private const val KEY_VIEW_MODE = "contact_view_mode"
    const val VIEW_MODE_SQUARE = "SQUARE"
    const val VIEW_MODE_DIALER = "DIALER"
    const val VIEW_MODE_LIST = "LIST"

    fun getViewMode(context: Context): String {
        return getPrefs(context).getString(KEY_VIEW_MODE, VIEW_MODE_DIALER) ?: VIEW_MODE_DIALER
    }

    fun setViewMode(context: Context, mode: String) {
        getPrefs(context).edit().putString(KEY_VIEW_MODE, mode).apply()
    }

    // --- Folder Position in List ---
    // "AFTER_PINNED" (default), "VERY_TOP", "MIXED"
    private const val KEY_FOLDER_POSITION = "folder_position_in_list"
    const val FOLDER_POS_AFTER_PINNED = "AFTER_PINNED"
    const val FOLDER_POS_VERY_TOP = "VERY_TOP"
    const val FOLDER_POS_MIXED = "MIXED"

    fun getFolderPosition(context: Context): String {
        return getPrefs(context).getString(KEY_FOLDER_POSITION, FOLDER_POS_AFTER_PINNED) ?: FOLDER_POS_AFTER_PINNED
    }

    fun setFolderPosition(context: Context, pos: String) {
        getPrefs(context).edit().putString(KEY_FOLDER_POSITION, pos).apply()
    }

    // --- Swipe Actions ---
    private const val KEY_SWIPE_ACTIONS = "swipe_actions_enabled"

    fun isSwipeActionsEnabled(context: Context): Boolean {
        return getPrefs(context).getBoolean(KEY_SWIPE_ACTIONS, false)
    }

    fun setSwipeActionsEnabled(context: Context, enabled: Boolean) {
        getPrefs(context).edit().putBoolean(KEY_SWIPE_ACTIONS, enabled).apply()
    }

    // --- App Lock & Biometrics ---
    private const val KEY_APP_LOCK_ENABLED = "app_lock_enabled"
    private const val KEY_APP_LOCK_PIN = "app_lock_pin"
    private const val KEY_BIOMETRIC_ENABLED = "biometric_enabled"

    fun isAppLockEnabled(context: Context): Boolean {
        return getPrefs(context).getBoolean(KEY_APP_LOCK_ENABLED, false)
    }

    fun setAppLockEnabled(context: Context, enabled: Boolean) {
        getPrefs(context).edit().putBoolean(KEY_APP_LOCK_ENABLED, enabled).apply()
    }

    fun getAppLockPin(context: Context): String {
        return getPrefs(context).getString(KEY_APP_LOCK_PIN, "1234") ?: "1234"
    }

    fun setAppLockPin(context: Context, pin: String) {
        getPrefs(context).edit().putString(KEY_APP_LOCK_PIN, pin).apply()
    }

    fun isBiometricEnabled(context: Context): Boolean {
        return getPrefs(context).getBoolean(KEY_BIOMETRIC_ENABLED, true)
    }

    fun setBiometricEnabled(context: Context, enabled: Boolean) {
        getPrefs(context).edit().putBoolean(KEY_BIOMETRIC_ENABLED, enabled).apply()
    }

    // --- Sync Settings ---
    private const val KEY_SYNC_APP_START = "sync_on_app_start"
    private const val KEY_SYNC_DAILY = "sync_daily"

    fun isSyncOnAppStart(context: Context): Boolean {
        return getPrefs(context).getBoolean(KEY_SYNC_APP_START, true)
    }

    fun setSyncOnAppStart(context: Context, enabled: Boolean) {
        getPrefs(context).edit().putBoolean(KEY_SYNC_APP_START, enabled).apply()
    }

    fun isDailySync(context: Context): Boolean {
        return getPrefs(context).getBoolean(KEY_SYNC_DAILY, true)
    }

    fun setDailySync(context: Context, enabled: Boolean) {
        getPrefs(context).edit().putBoolean(KEY_SYNC_DAILY, enabled).apply()
    }

    // --- Backup Settings Option ---
    private const val KEY_INCLUDE_SETTINGS_BACKUP = "include_settings_in_backup"

    fun isIncludeSettingsInBackup(context: Context): Boolean {
        return getPrefs(context).getBoolean(KEY_INCLUDE_SETTINGS_BACKUP, true)
    }

    fun setIncludeSettingsInBackup(context: Context, include: Boolean) {
        getPrefs(context).edit().putBoolean(KEY_INCLUDE_SETTINGS_BACKUP, include).apply()
    }

    // --- Retention: Maximum Backups (Default: 3) ---
    private const val KEY_MAX_RETAINED_BACKUPS = "max_retained_backups"

    fun getMaxRetainedBackups(context: Context): Int {
        return getPrefs(context).getInt(KEY_MAX_RETAINED_BACKUPS, 3)
    }

    fun setMaxRetainedBackups(context: Context, max: Int) {
        getPrefs(context).edit().putInt(KEY_MAX_RETAINED_BACKUPS, max).commit()
    }

    // --- Backup Recycle Bin Retention Days (Default: 30 days) ---
    private const val KEY_BACKUP_RECYCLE_DAYS = "backup_recycle_bin_days"

    fun getBackupRecycleBinDays(context: Context): Int {
        return getPrefs(context).getInt(KEY_BACKUP_RECYCLE_DAYS, 30).coerceAtLeast(1)
    }

    fun setBackupRecycleBinDays(context: Context, days: Int) {
        getPrefs(context).edit().putInt(KEY_BACKUP_RECYCLE_DAYS, days.coerceAtLeast(1)).commit()
    }

    // --- Backup Recycle Bin Daily Limit (Default: Enabled, 2 per day -> 60 max with 30 days) ---
    private const val KEY_BACKUP_RECYCLE_DAILY_LIMIT_ENABLED = "backup_recycle_daily_limit_enabled"
    private const val KEY_BACKUP_RECYCLE_MAX_PER_DAY = "backup_recycle_max_per_day"

    fun isBackupRecycleDailyLimitEnabled(context: Context): Boolean {
        return getPrefs(context).getBoolean(KEY_BACKUP_RECYCLE_DAILY_LIMIT_ENABLED, true)
    }

    fun setBackupRecycleDailyLimitEnabled(context: Context, enabled: Boolean) {
        getPrefs(context).edit().putBoolean(KEY_BACKUP_RECYCLE_DAILY_LIMIT_ENABLED, enabled).commit()
    }

    fun getBackupRecycleMaxPerDay(context: Context): Int {
        return getPrefs(context).getInt(KEY_BACKUP_RECYCLE_MAX_PER_DAY, 2).coerceAtLeast(1)
    }

    fun setBackupRecycleMaxPerDay(context: Context, maxPerDay: Int) {
        getPrefs(context).edit().putInt(KEY_BACKUP_RECYCLE_MAX_PER_DAY, maxPerDay.coerceAtLeast(1)).commit()
    }

    // --- Custom Local Folder Path (Defaults to Documents/IOU_Backups) ---
    private const val KEY_CUSTOM_BACKUP_FOLDER = "custom_backup_folder_path"

    fun getCustomBackupFolderPath(context: Context): String? {
        return getPrefs(context).getString(KEY_CUSTOM_BACKUP_FOLDER, null)
    }

    fun setCustomBackupFolderPath(context: Context, path: String?) {
        getPrefs(context).edit().putString(KEY_CUSTOM_BACKUP_FOLDER, path).apply()
    }

    // --- Sync Frequency & Background Options ---
    // Options: "APP_OPEN", "EVERYDAY", "12_HOURS", "MANUAL"
    private const val KEY_SYNC_FREQUENCY = "sync_frequency_mode"

    fun getSyncFrequency(context: Context): String {
        return getPrefs(context).getString(KEY_SYNC_FREQUENCY, "EVERYDAY") ?: "EVERYDAY"
    }

    fun setSyncFrequency(context: Context, freq: String) {
        getPrefs(context).edit().putString(KEY_SYNC_FREQUENCY, freq).apply()
    }

    // --- Last Local Backup Timestamp ---
    private const val KEY_LAST_LOCAL_BACKUP_TIME = "last_local_backup_time"

    fun getLastLocalBackupTime(context: Context): Long {
        return getPrefs(context).getLong(KEY_LAST_LOCAL_BACKUP_TIME, 0L)
    }

    fun getSyncIntervalMillis(context: Context): Long {
        return when (getSyncFrequency(context)) {
            "12_HOURS" -> 12L * 3600L * 1000L
            "EVERYDAY", "DAILY_AND_APP_OPEN" -> 24L * 3600L * 1000L
            "APP_OPEN" -> 0L
            "MANUAL" -> Long.MAX_VALUE
            else -> 24L * 3600L * 1000L
        }
    }

    fun isSyncOver24Hours(context: Context): Boolean {
        val now = System.currentTimeMillis()
        val twentyFourHoursMillis = 24L * 3600L * 1000L
        val lastLocal = getLastLocalBackupTime(context)
        val localStale = (lastLocal <= 0L) || ((now - lastLocal) >= twentyFourHoursMillis)
        val cloudStale = if (WebDavSyncHelper.isWebDavEnabled(context)) {
            val lastCloud = WebDavSyncHelper.getLastSyncTime(context)
            (lastCloud <= 0L) || ((now - lastCloud) >= twentyFourHoursMillis)
        } else {
            false
        }
        return localStale || cloudStale
    }

    fun setLastLocalBackupTime(context: Context, time: Long) {
        getPrefs(context).edit().putLong(KEY_LAST_LOCAL_BACKUP_TIME, time).apply()
    }

    fun getLastLocalBackupTimeString(context: Context): String {
        val time = getLastLocalBackupTime(context)
        if (time <= 0L) return "Never"
        val diff = System.currentTimeMillis() - time
        return when {
            diff < 60_000 -> "Just now"
            diff < 3600_000 -> "${diff / 60_000}m ago"
            diff < 24 * 3600_000 -> "${diff / 3600_000}h ago"
            else -> IouDatePickerDefaults.sanitizeMonthText(
                java.text.SimpleDateFormat("dd MMM", java.util.Locale.getDefault()).format(java.util.Date(time))
            )
        }
    }

    // --- App Language ("system", "en", "ar") ---
    private const val KEY_APP_LANGUAGE = "app_language"

    fun getAppLanguage(context: Context): String {
        return getPrefs(context).getString(KEY_APP_LANGUAGE, "system") ?: "system"
    }

    fun setAppLanguage(context: Context, lang: String) {
        getPrefs(context).edit().putString(KEY_APP_LANGUAGE, lang).apply()
    }

    // --- Date Format ("dd/MM/yyyy", "dd-MM-yyyy", "dd MMM yyyy", "MM/dd/yyyy", "yyyy-MM-dd") ---
    private const val KEY_DATE_FORMAT = "date_format"
    const val DEFAULT_DATE_FORMAT = "dd/MM/yyyy"

    val AVAILABLE_DATE_FORMATS = listOf(
        "dd/MM/yyyy",
        "dd-MM-yyyy",
        "dd MMM yyyy",
        "MM/dd/yyyy",
        "yyyy-MM-dd"
    )

    fun getDateFormat(context: Context): String {
        return getPrefs(context).getString(KEY_DATE_FORMAT, DEFAULT_DATE_FORMAT) ?: DEFAULT_DATE_FORMAT
    }

    fun setDateFormat(context: Context, format: String) {
        getPrefs(context).edit().putString(KEY_DATE_FORMAT, format).apply()
    }

    fun formatDate(timestamp: Long, formatPattern: String = DEFAULT_DATE_FORMAT): String {
        return try {
            val formatted = java.text.SimpleDateFormat(formatPattern, java.util.Locale.US).format(java.util.Date(timestamp))
            IouDatePickerDefaults.sanitizeMonthText(formatted)
        } catch (_: Exception) {
            java.text.SimpleDateFormat(DEFAULT_DATE_FORMAT, java.util.Locale.US).format(java.util.Date(timestamp))
        }
    }

    fun formatDateTime(timestamp: Long, formatPattern: String = DEFAULT_DATE_FORMAT): String {
        return try {
            val timePattern = if (formatPattern.contains("yyyy-MM-dd")) "yyyy-MM-dd HH:mm" else "$formatPattern, hh:mm a"
            val formatted = java.text.SimpleDateFormat(timePattern, java.util.Locale.US).format(java.util.Date(timestamp))
            IouDatePickerDefaults.sanitizeMonthText(formatted)
        } catch (_: Exception) {
            java.text.SimpleDateFormat("$DEFAULT_DATE_FORMAT, hh:mm a", java.util.Locale.US).format(java.util.Date(timestamp))
        }
    }

    private const val NS_THEME = "theme::"
    private const val NS_CURRENCY = "currency::"
    private const val NS_WEBDAV = "webdav::"
    private const val NS_GDRIVE = "gdrive::"

    private const val PREFS_THEME = "iou_theme_prefs"
    private const val PREFS_CURRENCY = "debt_manager_prefs"
    private const val PREFS_WEBDAV = "iou_webdav_prefs"
    private const val PREFS_GDRIVE = "google_drive_prefs"

    private fun encodePrefValue(value: Any?): String? {
        return when (value) {
            is Boolean -> "B:$value"
            is Int -> "I:$value"
            is Long -> "L:$value"
            is Float -> "F:$value"
            is String -> "S:$value"
            is Set<*> -> {
                val arr = org.json.JSONArray()
                value.forEach { if (it is String) arr.put(it) }
                "SS:$arr"
            }
            else -> null
        }
    }

    private fun applyTypedPref(editor: android.content.SharedPreferences.Editor, key: String, encoded: String) {
        when {
            encoded.startsWith("B:") -> editor.putBoolean(key, encoded.substring(2).toBooleanStrictOrNull() ?: false)
            encoded.startsWith("I:") -> encoded.substring(2).toIntOrNull()?.let { editor.putInt(key, it) }
            encoded.startsWith("L:") -> encoded.substring(2).toLongOrNull()?.let { editor.putLong(key, it) }
            encoded.startsWith("F:") -> encoded.substring(2).toFloatOrNull()?.let { editor.putFloat(key, it) }
            encoded.startsWith("S:") -> editor.putString(key, encoded.substring(2))
            encoded.startsWith("SS:") -> {
                try {
                    val arr = org.json.JSONArray(encoded.substring(3))
                    val set = mutableSetOf<String>()
                    for (i in 0 until arr.length()) {
                        set.add(arr.getString(i))
                    }
                    editor.putStringSet(key, set)
                } catch (_: Exception) {}
            }
            else -> editor.putString(key, encoded)
        }
    }

    // Collect ALL settings across ALL 4 SharedPreferences files with exact types (nothing excluded)
    fun getAllSettingsMap(context: Context): Map<String, String> {
        val map = LinkedHashMap<String, String>()
        val namespaces = listOf(
            NS_THEME to PREFS_THEME,
            NS_CURRENCY to PREFS_CURRENCY,
            NS_WEBDAV to PREFS_WEBDAV,
            NS_GDRIVE to PREFS_GDRIVE
        )
        namespaces.forEach { (prefix, prefsName) ->
            val prefs = context.getSharedPreferences(prefsName, Context.MODE_PRIVATE)
            prefs.all.forEach { (k, v) ->
                val encoded = encodePrefValue(v)
                if (encoded != null) {
                    map["$prefix$k"] = encoded
                }
            }
        }
        // Guarantee currency code & symbol are always recorded even if still on default
        val selectedCurrency = CurrencyHelper.getSelectedCurrency(context)
        map.putIfAbsent("${NS_CURRENCY}currency_code", "S:${selectedCurrency.code}")
        map.putIfAbsent("${NS_CURRENCY}currency_symbol", "S:${selectedCurrency.symbol}")
        return map
    }

    // Restore settings synchronously (commit) with exact type fidelity.
    // Supports both full namespaced+typed backups and legacy un-namespaced backups.
    // Returns number of settings entries restored.
    fun restoreSettingsFromMap(
        context: Context,
        map: Map<String, String>,
        replaceAll: Boolean = false
    ): Int {
        if (map.isEmpty()) return 0

        val hasNamespacedKeys = map.keys.any {
            it.startsWith(NS_THEME) || it.startsWith(NS_CURRENCY) ||
                it.startsWith(NS_WEBDAV) || it.startsWith(NS_GDRIVE)
        }

        if (hasNamespacedKeys) {
            val grouped = mapOf(
                PREFS_THEME to map.filterKeys { it.startsWith(NS_THEME) }.mapKeys { it.key.removePrefix(NS_THEME) },
                PREFS_CURRENCY to map.filterKeys { it.startsWith(NS_CURRENCY) }.mapKeys { it.key.removePrefix(NS_CURRENCY) },
                PREFS_WEBDAV to map.filterKeys { it.startsWith(NS_WEBDAV) }.mapKeys { it.key.removePrefix(NS_WEBDAV) },
                PREFS_GDRIVE to map.filterKeys { it.startsWith(NS_GDRIVE) }.mapKeys { it.key.removePrefix(NS_GDRIVE) }
            )
            var count = 0
            grouped.forEach { (prefsName, entries) ->
                if (entries.isNotEmpty() || replaceAll) {
                    val editor = context.getSharedPreferences(prefsName, Context.MODE_PRIVATE).edit()
                    if (replaceAll && entries.isNotEmpty()) {
                        editor.clear()
                    }
                    entries.forEach { (k, v) ->
                        applyTypedPref(editor, k, v)
                        count++
                    }
                    editor.commit()
                }
            }
            return count
        }

        // Legacy un-namespaced backup format support (overlay only, never wipe)
        val editor = getPrefs(context).edit()
        var count = 0
        map.forEach { (k, v) ->
            when (k) {
                KEY_SHOW_BALANCE_SUMMARY, KEY_APP_LOCK_ENABLED, KEY_BIOMETRIC_ENABLED,
                KEY_SYNC_APP_START, KEY_SYNC_DAILY, KEY_INCLUDE_SETTINGS_BACKUP,
                KEY_SWIPE_ACTIONS, KEY_PDF_INCLUDE_BALANCE, KEY_PDF_INCLUDE_HEADER_FOOTER,
                KEY_BACKUP_RECYCLE_DAILY_LIMIT_ENABLED -> {
                    editor.putBoolean(k, v.toBoolean())
                    count++
                }
                KEY_DEFAULT_START_TAB, KEY_DEFAULT_START_TAB_V2, KEY_MAX_RETAINED_BACKUPS,
                KEY_LATE_CUSTOMER_DAYS, KEY_BACKUP_RECYCLE_DAYS, KEY_BACKUP_RECYCLE_MAX_PER_DAY -> {
                    v.toIntOrNull()?.let {
                        editor.putInt(k, it)
                        count++
                    }
                }
                KEY_LAST_LOCAL_BACKUP_TIME -> {
                    v.toLongOrNull()?.let {
                        editor.putLong(k, it)
                        count++
                    }
                }
                "currency_code" -> {
                    val curr = CurrencyHelper.POPULAR_CURRENCIES.find { it.code.equals(v, ignoreCase = true) }
                        ?: CurrencyOption(v, v, v)
                    context.getSharedPreferences(PREFS_CURRENCY, Context.MODE_PRIVATE).edit()
                        .putString("currency_code", curr.code)
                        .putString("currency_symbol", curr.symbol)
                        .commit()
                    count++
                }
                else -> {
                    editor.putString(k, v)
                    count++
                }
            }
        }
        editor.commit()
        return count
    }

    // --- Late Customer Days (e.g. 30 days) ---
    private const val KEY_LATE_CUSTOMER_DAYS = "late_customer_days"

    fun getLateCustomerDays(context: Context): Int {
        return getPrefs(context).getInt(KEY_LATE_CUSTOMER_DAYS, 0)
    }

    fun setLateCustomerDays(context: Context, days: Int) {
        getPrefs(context).edit().putInt(KEY_LATE_CUSTOMER_DAYS, days).apply()
    }

    // --- PDF Format Settings ---
    private const val KEY_PDF_INCLUDE_BALANCE = "pdf_include_balance"
    private const val KEY_PDF_INCLUDE_HEADER_FOOTER = "pdf_include_header_footer"

    fun isPdfIncludeBalance(context: Context): Boolean {
        return getPrefs(context).getBoolean(KEY_PDF_INCLUDE_BALANCE, true)
    }

    fun setPdfIncludeBalance(context: Context, include: Boolean) {
        getPrefs(context).edit().putBoolean(KEY_PDF_INCLUDE_BALANCE, include).apply()
    }

    fun isPdfIncludeHeaderFooter(context: Context): Boolean {
        return getPrefs(context).getBoolean(KEY_PDF_INCLUDE_HEADER_FOOTER, true)
    }

    fun setPdfIncludeHeaderFooter(context: Context, include: Boolean) {
        getPrefs(context).edit().putBoolean(KEY_PDF_INCLUDE_HEADER_FOOTER, include).apply()
    }

    // --- Sort Order Persistence ---
    private const val KEY_HOME_SORT_OPTION = "home_sort_option"
    private const val KEY_CONTACT_SORT_OPTION = "contact_sort_option"

    fun getSortOption(context: Context): String {
        return getPrefs(context).getString(KEY_HOME_SORT_OPTION, "DATE_DESC") ?: "DATE_DESC"
    }

    fun setSortOption(context: Context, sortName: String) {
        getPrefs(context).edit().putString(KEY_HOME_SORT_OPTION, sortName).apply()
    }

    fun getContactSortOption(context: Context): String {
        return getPrefs(context).getString(KEY_CONTACT_SORT_OPTION, "DATE_DESC") ?: "DATE_DESC"
    }

    fun setContactSortOption(context: Context, sortName: String) {
        getPrefs(context).edit().putString(KEY_CONTACT_SORT_OPTION, sortName).apply()
    }
}

