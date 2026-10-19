package com.example.data.model

data class PersonSummary(
    val person: PersonEntity,
    val items: List<DebtPaybackEntity> = emptyList()
) {
    // Calculates net balance:
    // Debts (isDebt == 1) add to debt.
    // Paybacks (isDebt == 0) offset the debt.
    val netBalance: Double
        get() {
            var net = 0.0
            items.forEach { item ->
                if (item.isDebt == 1) {
                    net += item.amount
                } else {
                    // Payback / Settlement
                    // If note is settlement, it brings net balance towards 0
                    if (item.amount > 0 && net > 0) {
                        net -= item.amount
                    } else if (item.amount > 0 && net < 0) {
                        net += item.amount
                    } else if (item.amount < 0) {
                        net += item.amount
                    } else {
                        net -= item.amount
                    }
                }
            }
            return net
        }

    val theyOweMe: Double
        get() = if (netBalance > 0) netBalance else 0.0

    val iOweThem: Double
        get() = if (netBalance < 0) -netBalance else 0.0
}
