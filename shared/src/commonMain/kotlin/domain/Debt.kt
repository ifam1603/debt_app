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
    val merchant: Merchant = Merchant.OTHER,
    val totalAmount: Double,
    val installments: Int,
    val installmentsPaid: Int = 0,
    val startMonth: String = "",   // "2026-12"
    val interestFree: Boolean = true,
    val createdAt: String = ""
) {
    val perInstallment: Double get() = if (installments > 0) totalAmount / installments else totalAmount
    val remainingInstallments: Int get() = (installments - installmentsPaid).coerceAtLeast(0)
    val remainingAmount: Double get() = remainingInstallments * perInstallment
    val isSettled: Boolean get() = installments > 0 && installmentsPaid >= installments
    val progress: Float get() = if (installments > 0) installmentsPaid.toFloat() / installments else 0f
}