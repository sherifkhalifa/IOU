package com.example.data.model

import com.example.util.CurrencyHelper
import com.example.util.CurrencyOption

data class PersonSummary(
    val person: PersonEntity,
    val items: List<DebtPaybackEntity> = emptyList()
) {
    // Active items (excluding recycle bin)
    val activeItems: List<DebtPaybackEntity>
        get() = items.filter { !it.isDeleted }

    // Calculates net balance for primary/overall
    val netBalance: Double
        get() = calculateNet(activeItems)

    val theyOweMe: Double
        get() = if (netBalance > 0) netBalance else 0.0

    val iOweThem: Double
        get() = if (netBalance < 0) -netBalance else 0.0

    // Multi-currency calculation
    val balancesByCurrency: Map<String, Double>
        get() {
            val map = mutableMapOf<String, MutableList<DebtPaybackEntity>>()
            activeItems.forEach { item ->
                val code = item.currencyCode?.ifBlank { null } ?: "DEFAULT"
                map.getOrPut(code) { mutableListOf() }.add(item)
            }
            return map.mapValues { (_, currencyItems) -> calculateNet(currencyItems) }
        }

    val totalSentByCurrency: Map<String, Double>
        get() {
            val map = mutableMapOf<String, Double>()
            activeItems.filter { it.isDebt == 1 || it.amount < 0 }.forEach { item ->
                val code = item.currencyCode?.ifBlank { null } ?: "DEFAULT"
                map[code] = (map[code] ?: 0.0) + kotlin.math.abs(item.amount)
            }
            return map
        }

    val totalReceivedByCurrency: Map<String, Double>
        get() {
            val map = mutableMapOf<String, Double>()
            activeItems.filter { (it.isDebt == 0 && it.amount >= 0) || (it.amount > 0 && it.isDebt != 1) }.forEach { item ->
                val code = item.currencyCode?.ifBlank { null } ?: "DEFAULT"
                map[code] = (map[code] ?: 0.0) + kotlin.math.abs(item.amount)
            }
            return map
        }

    val hasMultipleCurrencies: Boolean
        get() = balancesByCurrency.keys.size > 1

    /**
     * Counts each recurring series as 1 debt (regardless of how many past occurrences exist),
     * plus every standalone regular debt. Balances continue to sum all active items.
     */
    val logicalDebtCount: Int
        get() {
            val seriesKeys = HashSet<Long>()
            var regularCount = 0
            for (item in activeItems) {
                val sid = item.recurrenceSeriesId
                when {
                    sid != null -> seriesKeys.add(sid)
                    item.isRecurring -> seriesKeys.add(item.id)
                    else -> regularCount++
                }
            }
            return regularCount + seriesKeys.size
        }

    val activeRecurringCount: Int
        get() = activeItems
            .filter { it.isRecurring && it.isRecurrenceActive }
            .map { it.recurrenceSeriesId ?: it.id }
            .distinct()
            .size

    val pausedRecurringCount: Int
        get() = activeItems
            .filter { it.isRecurring && !it.isRecurrenceActive }
            .map { it.recurrenceSeriesId ?: it.id }
            .distinct()
            .size

    val recurringCount: Int
        get() = activeRecurringCount + pausedRecurringCount

    fun formatBalancesSummary(defaultCurrency: CurrencyOption): String {
        if (!hasMultipleCurrencies) {
            val code = balancesByCurrency.keys.firstOrNull() ?: "DEFAULT"
            val net = balancesByCurrency[code] ?: netBalance
            val sign = if (net > 0) "+" else if (net < 0) "-" else ""
            val curr = if (code != "DEFAULT") CurrencyHelper.getOptionByCode(code) else defaultCurrency
            return "$sign${CurrencyHelper.formatAmount(kotlin.math.abs(net), curr)}"
        }

        // Multi currency: list each
        return balancesByCurrency.entries.joinToString(" • ") { (code, net) ->
            val curr = if (code != "DEFAULT") CurrencyHelper.getOptionByCode(code) else defaultCurrency
            val sign = if (net > 0) "+" else if (net < 0) "-" else ""
            "$sign${CurrencyHelper.formatAmount(kotlin.math.abs(net), curr)}"
        }
    }

    private fun calculateNet(list: List<DebtPaybackEntity>): Double {
        var net = 0.0
        list.forEach { item ->
            val signed = if (item.amount < 0) {
                item.amount
            } else if (item.isDebt == 1) {
                -kotlin.math.abs(item.amount)
            } else {
                kotlin.math.abs(item.amount)
            }
            net += signed
        }
        return net
    }
}
