package org.example.debt_app

import data.DebtRepository
import data.StorageProvider
import domain.Debt
import domain.Merchant
import util.formatMoney
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

import kotlin.random.Random

enum class DebtFilter(val label: String) { ACTIVE("Por pagar"), SETTLED("Saldadas"), ALL("Todas") }

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun App() {
    MaterialTheme {
        var filter by remember { mutableStateOf(DebtFilter.ACTIVE) }
        var showForm by remember { mutableStateOf(false) }
        var editing by remember { mutableStateOf<Debt?>(null) }
        var toDelete by remember { mutableStateOf<Debt?>(null) }

        val all = DebtRepository.debts
        val active = all.filter { !it.isSettled }
        val visible = when (filter) {
            DebtFilter.ACTIVE -> active
            DebtFilter.SETTLED -> all.filter { it.isSettled }
            DebtFilter.ALL -> all
        }

        Scaffold(
            topBar = {
                TopAppBar(
                    title = { Text("💰 Deudas Familia", fontWeight = FontWeight.Bold) },
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = MaterialTheme.colorScheme.primaryContainer,
                        titleContentColor = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                )
            },
            floatingActionButton = {
                FloatingActionButton(onClick = { editing = null; showForm = true }) {
                    Text("+", fontSize = 26.sp, color = MaterialTheme.colorScheme.onPrimary)
                }
            }
        ) { padding ->
            Column(Modifier.padding(padding).fillMaxSize()) {
                Summary(active)
                Row(
                    Modifier.padding(horizontal = 16.dp, vertical = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    DebtFilter.entries.forEach { f ->
                        FilterChip(
                            selected = filter == f,
                            onClick = { filter = f },
                            label = { Text(f.label) }
                        )
                    }
                }
                if (visible.isEmpty()) {
                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Text("No hay deudas aquí 🎉", style = MaterialTheme.typography.titleMedium)
                    }
                } else {
                    LazyColumn(contentPadding = PaddingValues(bottom = 96.dp)) {
                        items(visible, key = { it.id }) { debt ->
                            DebtCard(
                                debt = debt,
                                onPay = { DebtRepository.pay(debt.id) },
                                onPayAll = { DebtRepository.payAll(debt.id) },
                                onEdit = { editing = debt; showForm = true },
                                onDelete = { toDelete = debt }
                            )
                        }
                    }
                }
            }
        }

        if (showForm) {
            DebtFormDialog(
                initial = editing,
                onDismiss = { showForm = false },
                onSave = { d ->
                    if (editing == null) DebtRepository.add(d) else DebtRepository.update(d)
                    showForm = false
                }
            )
        }

        toDelete?.let { d ->
            AlertDialog(
                onDismissRequest = { toDelete = null },
                title = { Text("¿Borrar \"${d.description}\"?") },
                confirmButton = {
                    TextButton(onClick = { DebtRepository.delete(d.id); toDelete = null }) {
                        Text("Borrar", color = MaterialTheme.colorScheme.error)
                    }
                },
                dismissButton = { TextButton(onClick = { toDelete = null }) { Text("Cancelar") } }
            )
        }
    }
}

@Composable
private fun Summary(active: List<Debt>) {
    Row(Modifier.fillMaxWidth().padding(16.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        SummaryCard("Por pagar", "$" + formatMoney(active.sumOf { it.remainingAmount }), Modifier.weight(1f))
        SummaryCard("Pago mensual", "$" + formatMoney(active.sumOf { it.perInstallment }), Modifier.weight(1f))
        SummaryCard("Saldadas", DebtRepository.debts.count { it.isSettled }.toString(), Modifier.weight(1f))
    }
}

@Composable
private fun SummaryCard(title: String, value: String, modifier: Modifier = Modifier) {
    Card(modifier, colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer)) {
        Column(Modifier.padding(12.dp)) {
            Text(title, style = MaterialTheme.typography.labelSmall)
            Text(value, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
private fun StatusChip(settled: Boolean) {
    Surface(
        color = if (settled)
            MaterialTheme.colorScheme.tertiaryContainer
        else
            MaterialTheme.colorScheme.errorContainer,
        shape = RoundedCornerShape(50)
    ) {
        Text(
            text = if (settled) "Saldada ✅" else "Vigente",
            style = MaterialTheme.typography.labelMedium,
            modifier = Modifier.padding(
                horizontal = 10.dp,
                vertical = 4.dp
            )
        )
    }
}

@Composable
private fun DebtCard(
    debt: Debt,
    onPay: () -> Unit,
    onPayAll: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    Card(
        Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 6.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(debt.description, style = MaterialTheme.typography.titleMedium)
                    Text(debt.merchant.label, style = MaterialTheme.typography.bodySmall)
                }
                StatusChip(debt.isSettled)
            }
            LinearProgressIndicator(
                progress = { debt.progress },
                modifier = Modifier.fillMaxWidth().height(10.dp).clip(RoundedCornerShape(5.dp))
            )
            Text(
                "Cuota: $" + formatMoney(debt.perInstallment) + " / mes",
                style = MaterialTheme.typography.bodyMedium
            )
            Text(
                if (debt.isSettled) "Total pagado: $" + formatMoney(debt.totalAmount) + " 🎉"
                else "Faltan ${debt.remainingInstallments} meses • $" + formatMoney(debt.remainingAmount),
                style = MaterialTheme.typography.bodyMedium
            )
            Text(
                "${debt.installmentsPaid}/${debt.installments} pagos • inicia ${debt.startMonth}" +
                        (if (debt.interestFree) " • MSI" else " • con interés"),
                style = MaterialTheme.typography.bodySmall
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                if (!debt.isSettled) {
                    Button(onClick = onPay) { Text("Abonar") }
                    TextButton(onClick = onPayAll) { Text("Pagar todo") }
                }
                Spacer(Modifier.weight(1f))
                TextButton(onClick = onEdit) { Text("Editar") }
                TextButton(onClick = onDelete) { Text("Borrar", color = MaterialTheme.colorScheme.error) }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun DebtFormDialog(
    initial: Debt?,
    onDismiss: () -> Unit,
    onSave: (Debt) -> Unit
) {
    var description by remember { mutableStateOf(initial?.description ?: "") }
    var merchant by remember { mutableStateOf(initial?.merchant ?: Merchant.MERCADO_LIBRE) }
    var amount by remember { mutableStateOf(initial?.totalAmount?.toString() ?: "") }
    var installments by remember { mutableStateOf(initial?.installments?.toString() ?: "") }
    var startMonth by remember { mutableStateOf(initial?.startMonth ?: StorageProvider.currentMonth()) }
    var interestFree by remember { mutableStateOf(initial?.interestFree ?: true) }
    var menuOpen by remember { mutableStateOf(false) }

    val amountValue = amount.replace(",", ".").toDoubleOrNull()
    val installmentsValue = installments.toIntOrNull()
    val valid = description.isNotBlank() && amountValue != null && amountValue > 0 &&
            installmentsValue != null && installmentsValue >= 1

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (initial == null) "Nueva deuda" else "Editar deuda") },
        text = {
            Column(
                Modifier.fillMaxWidth().verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    description, { description = it },
                    label = { Text("¿Qué compraste?") }, singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                Box {
                    OutlinedTextField(
                        value = merchant.label,
                        onValueChange = {},
                        readOnly = true,
                        label = {
                            Text("Tienda")
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                menuOpen = true
                            }
                    )

                    DropdownMenu(
                        expanded = menuOpen,
                        onDismissRequest = {
                            menuOpen = false
                        }
                    ) {
                        Merchant.entries.forEach { m ->
                            DropdownMenuItem(
                                text = {
                                    Text(m.label)
                                },
                                onClick = {
                                    merchant = m
                                    menuOpen = false
                                }
                            )
                        }
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        amount, { amount = it },
                        label = { Text("Total ($)") }, singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        installments, { installments = it.filter(Char::isDigit) },
                        label = { Text("Meses") }, singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.weight(1f)
                    )
                }
                OutlinedTextField(
                    startMonth, { startMonth = it },
                    label = { Text("Primer pago (AAAA-MM)") }, singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Switch(interestFree, { interestFree = it })
                    Spacer(Modifier.width(8.dp))
                    Text("Meses sin intereses")
                }
            }
        },
        confirmButton = {
            TextButton(enabled = valid, onClick = {
                val base = initial ?: Debt(
                    id = Random.nextLong(1, Long.MAX_VALUE).toString(16),
                    description = "", totalAmount = 0.0, installments = 1
                )
                onSave(
                    base.copy(
                        description = description.trim(),
                        merchant = merchant,
                        totalAmount = amountValue!!,
                        installments = installmentsValue!!,
                        startMonth = startMonth.trim(),
                        interestFree = interestFree,
                        createdAt = initial?.createdAt ?: StorageProvider.currentMonth()
                    )
                )
            }) { Text(if (initial == null) "Guardar" else "Actualizar") }
        },
        dismissButton = { TextButton(onDismiss) { Text("Cancelar") } }
    )
}