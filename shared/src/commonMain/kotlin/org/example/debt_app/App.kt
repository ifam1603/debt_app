package org.example.debt_app

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenu
import androidx.compose.material3.ExposedDropdownMenuAnchorType
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import data.DebtRepository
import data.StorageProvider
import domain.Debt
import util.formatMoney
import kotlin.random.Random

enum class DebtFilter(val label: String) { ACTIVE("Por pagar"), SETTLED("Saldadas"), ALL("Todas") }

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun App() {
    MaterialTheme {
        var filter by remember { mutableStateOf(DebtFilter.ACTIVE) }
        var selectedPerson by remember { mutableStateOf<String?>(null) }
        var showForm by remember { mutableStateOf(false) }
        var editing by remember { mutableStateOf<Debt?>(null) }
        var toDelete by remember { mutableStateOf<Debt?>(null) }

        val all = DebtRepository.debts
        val active = all.filter { !it.isSettled }
        val visible = when (filter) {
            DebtFilter.ACTIVE -> active
            DebtFilter.SETTLED -> all.filter { it.isSettled }
            DebtFilter.ALL -> all
        }.let { list ->
            if (selectedPerson != null) list.filter { it.person == selectedPerson } else list
        }

        val people = DebtRepository.getPeople()
        val expenseTypes = DebtRepository.getExpenseTypes()

        Scaffold(
            topBar = {
                TopAppBar(
                    title = { Text("Finanzas ", fontWeight = FontWeight.Bold) },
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
                Summary(active, selectedPerson)

                if (people.isNotEmpty()) {
                    Row(
                        Modifier.padding(horizontal = 16.dp, vertical = 4.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        FilterChip(
                            selected = selectedPerson == null,
                            onClick = { selectedPerson = null },
                            label = { Text("Todos") }
                        )
                        people.forEach { person ->
                            FilterChip(
                                selected = selectedPerson == person,
                                onClick = { selectedPerson = if (selectedPerson == person) null else person },
                                label = { Text(person) }
                            )
                        }
                    }
                }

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
                                onPayInstallment = { DebtRepository.payInstallment(debt.id) },
                                onPayAmount = { amount -> DebtRepository.payAmount(debt.id, amount) },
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
                people = people,
                expenseTypes = expenseTypes,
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
                text = { Text("De ${d.person}") },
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
private fun Summary(active: List<Debt>, selectedPerson: String?) {
    val filtered = if (selectedPerson != null) active.filter { it.person == selectedPerson } else active
    val totalPending = filtered.sumOf { it.remainingAmount }
    val monthlyPayment = filtered.sumOf { if (it.interestFree) it.perInstallment else 0.0 }
    val settledCount = DebtRepository.debts.count { it.isSettled && (selectedPerson == null || it.person == selectedPerson) }

    Row(Modifier.fillMaxWidth().padding(16.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        SummaryCard("Por pagar", "$" + formatMoney(totalPending), Modifier.weight(1f))
        SummaryCard("Pago mensual", "$" + formatMoney(monthlyPayment), Modifier.weight(1f))
        SummaryCard("Saldadas", settledCount.toString(), Modifier.weight(1f))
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
    val color = if (settled) MaterialTheme.colorScheme.tertiaryContainer
    else MaterialTheme.colorScheme.errorContainer
    val textColor = if (settled) MaterialTheme.colorScheme.onTertiaryContainer
    else MaterialTheme.colorScheme.onErrorContainer

    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(50))
            .background(color)
            .padding(horizontal = 10.dp, vertical = 4.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = if (settled) "Saldada ✅" else "Vigente",
            style = MaterialTheme.typography.labelMedium,
            color = textColor
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun DebtCard(
    debt: Debt,
    onPayInstallment: () -> Unit,
    onPayAmount: (Double) -> Unit,
    onPayAll: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    var amountInput by remember { mutableStateOf("") }

    Card(
        Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 6.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(debt.description, style = MaterialTheme.typography.titleMedium)
                    Text("${debt.person} • ${debt.expenseType}", style = MaterialTheme.typography.bodySmall)
                }
                StatusChip(debt.isSettled)
            }

            LinearProgressIndicator(
                progress = { debt.progress },
                modifier = Modifier.fillMaxWidth().height(10.dp).clip(RoundedCornerShape(5.dp))
            )

            if (debt.interestFree) {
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
                    "${debt.installmentsPaid}/${debt.installments} pagos • inicia ${debt.startMonth} • MSI",
                    style = MaterialTheme.typography.bodySmall
                )
            } else {
                Text(
                    "Pagado: $" + formatMoney(debt.amountPaid) + " / $" + formatMoney(debt.totalAmount),
                    style = MaterialTheme.typography.bodyMedium
                )
                Text(
                    if (debt.isSettled) "¡Completamente saldada! 🎉"
                    else "Falta: $" + formatMoney(debt.remainingAmount),
                    style = MaterialTheme.typography.bodyMedium
                )
                Text(
                    "Inicia ${debt.startMonth}",
                    style = MaterialTheme.typography.bodySmall
                )
            }

            if (!debt.isSettled) {
                HorizontalDivider()

                if (debt.interestFree) {
                    // MSI: puede abonar por cuota O por monto exacto
                    Text("Abonar:", style = MaterialTheme.typography.labelMedium)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(onClick = onPayInstallment) {
                            Text("1 cuota ($" + formatMoney(debt.perInstallment) + ")")
                        }

                        OutlinedTextField(
                            value = amountInput,
                            onValueChange = { amountInput = it.filter { c -> c.isDigit() || c == '.' || c == ',' } },
                            label = { Text("Monto") },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            modifier = Modifier.weight(1f).height(56.dp)
                        )
                        Button(
                            onClick = {
                                val amount = amountInput.replace(",", ".").toDoubleOrNull()
                                if (amount != null && amount > 0) {
                                    onPayAmount(amount)
                                    amountInput = ""
                                }
                            },
                            enabled = amountInput.replace(",", ".").toDoubleOrNull()?.let { it > 0 } == true
                        ) { Text("Abonar") }
                    }
                } else {
                    // Deuda normal: solo por monto
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = amountInput,
                            onValueChange = { amountInput = it.filter { c -> c.isDigit() || c == '.' || c == ',' } },
                            label = { Text("Monto a abonar") },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            modifier = Modifier.weight(1f).height(56.dp)
                        )
                        Button(
                            onClick = {
                                val amount = amountInput.replace(",", ".").toDoubleOrNull()
                                if (amount != null && amount > 0) {
                                    onPayAmount(amount)
                                    amountInput = ""
                                }
                            },
                            enabled = amountInput.replace(",", ".").toDoubleOrNull()?.let { it > 0 } == true
                        ) { Text("Abonar") }
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    TextButton(onClick = onPayAll) { Text("Pagar todo") }
                    Spacer(Modifier.weight(1f))
                    TextButton(onClick = onEdit) { Text("Editar") }
                    TextButton(onClick = onDelete) { Text("Borrar", color = MaterialTheme.colorScheme.error) }
                }
            } else {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Spacer(Modifier.weight(1f))
                    TextButton(onClick = onEdit) { Text("Editar") }
                    TextButton(onClick = onDelete) { Text("Borrar", color = MaterialTheme.colorScheme.error) }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun DebtFormDialog(
    initial: Debt?,
    people: List<String>,
    expenseTypes: List<String>,
    onDismiss: () -> Unit,
    onSave: (Debt) -> Unit
) {
    var description by remember { mutableStateOf(initial?.description ?: "") }
    var person by remember { mutableStateOf(initial?.person ?: "") }
    var expenseType by remember { mutableStateOf(initial?.expenseType ?: "") }
    var amount by remember { mutableStateOf(initial?.totalAmount?.toString() ?: "") }
    var installments by remember { mutableStateOf(initial?.installments?.toString() ?: "") }
    var startMonth by remember { mutableStateOf(initial?.startMonth ?: StorageProvider.currentMonth()) }
    var interestFree by remember { mutableStateOf(initial?.interestFree ?: true) }

    var personMenuOpen by remember { mutableStateOf(false) }
    var personInput by remember { mutableStateOf("") }

    var expenseMenuOpen by remember { mutableStateOf(false) }
    var addingNewExpense by remember { mutableStateOf(false) }
    var expenseInput by remember { mutableStateOf("") }

    val amountValue = amount.replace(",", ".").toDoubleOrNull()
    val installmentsValue = installments.toIntOrNull()
    val effectiveExpense = expenseType.trim().ifBlank { expenseInput.trim() }
    val valid = description.isNotBlank() &&
            person.trim().length >= 2 &&
            effectiveExpense.length >= 2 &&
            amountValue != null && amountValue > 0 &&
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

                // ---- Selector de persona ----
                ExposedDropdownMenuBox(
                    expanded = personMenuOpen,
                    onExpandedChange = { personMenuOpen = !personMenuOpen }
                ) {
                    OutlinedTextField(
                        value = person.ifEmpty { "Seleccionar persona" },
                        onValueChange = {},
                        readOnly = true,
                        label = { Text("Persona") },
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = personMenuOpen) },
                        modifier = Modifier.fillMaxWidth()
                            .menuAnchor(ExposedDropdownMenuAnchorType.PrimaryNotEditable)
                    )
                    ExposedDropdownMenu(
                        expanded = personMenuOpen,
                        onDismissRequest = { personMenuOpen = false }
                    ) {
                        people.forEach { p ->
                            DropdownMenuItem(
                                text = { Text(p) },
                                onClick = { person = p; personMenuOpen = false }
                            )
                        }
                        HorizontalDivider()
                        DropdownMenuItem(
                            text = { Text("+ Agregar nueva") },
                            onClick = { person = ""; personMenuOpen = false }
                        )
                    }
                }

                if (person.isEmpty() || !people.contains(person)) {
                    OutlinedTextField(
                        personInput, { personInput = it },
                        label = { Text("Nombre de la persona (mín. 2 caracteres)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    TextButton(onClick = {
                        if (personInput.trim().length >= 2) {
                            person = personInput.trim()
                            personInput = ""
                        }
                    }, enabled = personInput.trim().length >= 2) {
                        Text("Guardar persona")
                    }
                }

                // ---- Selector de tipo de gasto ----
                ExposedDropdownMenuBox(
                    expanded = expenseMenuOpen,
                    onExpandedChange = { expenseMenuOpen = !expenseMenuOpen }
                ) {
                    OutlinedTextField(
                        value = expenseType.ifEmpty { "Seleccionar gasto" },
                        onValueChange = {},
                        readOnly = true,
                        label = { Text("Tipo de gasto") },
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expenseMenuOpen) },
                        modifier = Modifier.fillMaxWidth()
                            .menuAnchor(ExposedDropdownMenuAnchorType.PrimaryNotEditable)
                    )
                    ExposedDropdownMenu(
                        expanded = expenseMenuOpen,
                        onDismissRequest = { expenseMenuOpen = false }
                    ) {
                        expenseTypes.forEach { e ->
                            DropdownMenuItem(
                                text = { Text(e) },
                                onClick = {
                                    expenseType = e
                                    addingNewExpense = false
                                    expenseInput = ""
                                    expenseMenuOpen = false
                                }
                            )
                        }
                        HorizontalDivider()
                        DropdownMenuItem(
                            text = { Text("+ Agregar nuevo") },
                            onClick = {
                                addingNewExpense = true
                                expenseType = ""
                                expenseInput = ""
                                expenseMenuOpen = false
                            }
                        )
                    }
                }

                if (addingNewExpense || expenseType.isEmpty()) {
                    OutlinedTextField(
                        expenseInput, { expenseInput = it },
                        label = { Text("Tipo de gasto (ej. Amazon, Berta, Luz)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    TextButton(onClick = {
                        if (expenseInput.trim().length >= 2) {
                            expenseType = expenseInput.trim()
                            expenseInput = ""
                            addingNewExpense = false
                        }
                    }, enabled = expenseInput.trim().length >= 2) {
                        Text("Guardar gasto")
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
                    description = "", person = "", totalAmount = 0.0, installments = 1
                )
                onSave(
                    base.copy(
                        description = description.trim(),
                        person = person.trim(),
                        expenseType = effectiveExpense,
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