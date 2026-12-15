package data


import androidx.compose.runtime.mutableStateListOf
import domain.Debt
import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.json.Json

object DebtRepository {
    private val json = Json { prettyPrint = true; ignoreUnknownKeys = true }
    private val serializer = ListSerializer(Debt.serializer())
    private val _debts = mutableStateListOf<Debt>()
    val debts: List<Debt> get() = _debts

    fun load() {
        val raw = StorageProvider.storage?.read() ?: return
        runCatching { json.decodeFromString(serializer, raw) }.getOrNull()?.let {
            _debts.clear(); _debts.addAll(it)
        }
    }

    private fun persist() {
        StorageProvider.storage?.write(json.encodeToString(serializer, _debts.toList()))
    }

    fun add(debt: Debt) { _debts.add(0, debt); persist() }

    fun update(debt: Debt) {
        val i = _debts.indexOfFirst { it.id == debt.id }
        if (i >= 0) { _debts[i] = debt; persist() }
    }

    fun delete(id: String) { if (_debts.removeAll { it.id == id }) persist() }

    fun payInstallment(id: String, count: Int = 1) {
        val i = _debts.indexOfFirst { it.id == id }
        if (i >= 0) {
            val d = _debts[i]
            _debts[i] = d.copy(installmentsPaid = (d.installmentsPaid + count).coerceIn(0, d.installments))
            persist()
        }
    }

    fun payAmount(id: String, amount: Double) {
        val i = _debts.indexOfFirst { it.id == id }
        if (i >= 0) {
            val d = _debts[i]
            _debts[i] = d.copy(amountPaid = (d.amountPaid + amount).coerceAtMost(d.totalAmount))
            persist()
        }
    }

    fun payAll(id: String) {
        val i = _debts.indexOfFirst { it.id == id }
        if (i >= 0) {
            val d = _debts[i]
            _debts[i] = if (d.interestFree) {
                d.copy(installmentsPaid = d.installments)
            } else {
                d.copy(amountPaid = d.totalAmount)
            }
            persist()
        }
    }

    fun getPeople(): List<String> = _debts.map { it.person }.distinct().sorted()

    fun getExpenseTypes(): List<String> =
        _debts.map { it.expenseType }.filter { it.isNotBlank() }.distinct().sorted()
}
