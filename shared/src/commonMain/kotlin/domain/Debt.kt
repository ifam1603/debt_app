package domain

import kotlinx.serialization.Serializable

@Serializable
enum class Merchant(val label: String) {
    MERCADO_LIBRE("Mercado Libre"),
    AMAZON("Amazon"),
    OTHER("Otro")
}

@Serializable
data class Debt(
    val id: String,
    val description: String,
    val person: String,
    //val merchant: Merchant = Merchant.OTHER,
    val expenseType: String = "Otro",
    val totalAmount: Double,
    val installments: Int,
    val installmentsPaid: Int = 0,
    val amountPaid: Double = 0.0,
    val startMonth: String = "",
    val interestFree: Boolean = true,
    val createdAt: String = ""
) {
    val perInstallment: Double get() = if (installments > 0) totalAmount / installments else totalAmount
    val remainingInstallments: Int get() = (installments - installmentsPaid).coerceAtLeast(0)
    val remainingAmount: Double get() = if (interestFree) remainingInstallments * perInstallment else (totalAmount - amountPaid).coerceAtLeast(0.0)
    val isSettled: Boolean get() = if (interestFree) installments > 0 && installmentsPaid >= installments else amountPaid >= totalAmount
    val progress: Float get() = if (interestFree) {
        if (installments > 0) installmentsPaid.toFloat() / installments else 0f
    } else {
        if (totalAmount > 0) (amountPaid / totalAmount).toFloat().coerceIn(0f, 1f) else 0f
    }
}