package com.example.util

import android.content.Context
import android.content.SharedPreferences
import java.text.DecimalFormat
import java.text.DecimalFormatSymbols
import java.util.Locale

data class CurrencyOption(
    val code: String,
    val symbol: String,
    val name: String,
    val flag: String = ""
)

object CurrencyHelper {
    private const val PREFS_NAME = "debt_manager_prefs"
    private const val KEY_CURRENCY_CODE = "currency_code"
    private const val KEY_CURRENCY_SYMBOL = "currency_symbol"

    val DEFAULT_CURRENCY = CurrencyOption("EGP", "EGP", "Egyptian Pound", "🇪🇬")

    val POPULAR_CURRENCIES = listOf(
        CurrencyOption("EGP", "EGP", "Egyptian Pound", "🇪🇬"),
        CurrencyOption("USD", "$", "US Dollar", "🇺🇸"),
        CurrencyOption("EUR", "€", "Euro", "🇪🇺"),
        CurrencyOption("SAR", "SAR", "Saudi Riyal", "🇸🇦"),
        CurrencyOption("AED", "AED", "UAE Dirham", "🇦🇪"),
        CurrencyOption("GBP", "£", "British Pound", "🇬🇧"),
        CurrencyOption("KWD", "KWD", "Kuwaiti Dinar", "🇰🇼"),
        CurrencyOption("QAR", "QAR", "Qatari Riyal", "🇶🇦")
    )

    private fun getPrefs(context: Context): SharedPreferences {
        return context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    }

    fun getSelectedCurrency(context: Context): CurrencyOption {
        val prefs = getPrefs(context)
        val code = prefs.getString(KEY_CURRENCY_CODE, DEFAULT_CURRENCY.code) ?: DEFAULT_CURRENCY.code
        val symbol = prefs.getString(KEY_CURRENCY_SYMBOL, DEFAULT_CURRENCY.symbol) ?: DEFAULT_CURRENCY.symbol
        val matched = POPULAR_CURRENCIES.find { it.code == code }
        return matched ?: CurrencyOption(code, symbol, code, "")
    }

    fun getOptionByCode(code: String): CurrencyOption {
        return POPULAR_CURRENCIES.find { it.code.equals(code, ignoreCase = true) }
            ?: CurrencyOption(code, code, code, "")
    }

    fun setCurrency(context: Context, option: CurrencyOption) {
        getPrefs(context).edit()
            .putString(KEY_CURRENCY_CODE, option.code)
            .putString(KEY_CURRENCY_SYMBOL, option.symbol)
            .apply()
    }

    fun formatAmount(amount: Double, currency: CurrencyOption): String {
        val symbols = DecimalFormatSymbols(Locale.US)
        val formatter = DecimalFormat("#,##0.00", symbols)
        return "${formatter.format(amount)} ${currency.symbol}"
    }

    fun formatAmountRaw(amount: Double): String {
        val symbols = DecimalFormatSymbols(Locale.US)
        val formatter = DecimalFormat("0.##", symbols)
        return formatter.format(amount)
    }

    fun parseAmount(text: String): Double? {
        val cleaned = text.replace(",", "").replace(" ", "").trim()
        return cleaned.toDoubleOrNull()
    }
}
