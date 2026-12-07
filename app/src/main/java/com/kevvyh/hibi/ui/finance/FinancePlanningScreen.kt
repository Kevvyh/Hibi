package com.kevvyh.hibi.ui.finance

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.kevvyh.hibi.data.finance.FinanceBudgetEntity
import com.kevvyh.hibi.data.finance.FinanceViewModel
import com.kevvyh.hibi.data.finance.GoalContributionEntity
import com.kevvyh.hibi.data.finance.SavingsGoalEntity
import java.time.LocalDate
import java.util.UUID

@Composable
fun FinancePlanningScreen(viewModel: FinanceViewModel, contentPadding: PaddingValues, onBack: () -> Unit) {
    val budgets by viewModel.budgets.collectAsState()
    val goals by viewModel.goals.collectAsState()
    val contributions by viewModel.goalContributions.collectAsState()
    val movements by viewModel.movements.collectAsState()
    val categories by viewModel.categories.collectAsState()
    var section by remember { mutableStateOf("Presupuestos") }
    var showBudgetEditor by remember { mutableStateOf(false) }
    var showGoalEditor by remember { mutableStateOf(false) }
    var contributionGoal by remember { mutableStateOf<SavingsGoalEntity?>(null) }
    val monthStart = LocalDate.now().withDayOfMonth(1)
    val monthBudgets = budgets.filter { it.monthEpochDay == monthStart.toEpochDay() }

    Column(Modifier.fillMaxSize().padding(contentPadding).padding(horizontal = 19.dp, vertical = 18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Outlined.ArrowBack, "Volver a Finanzas") }
            Column(Modifier.weight(1f)) {
                Text("Planificación", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.SemiBold)
                Text("Presupuestos y objetivos", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            FilterChip(section == "Presupuestos", { section = "Presupuestos" }, label = { Text("Presupuestos") })
            FilterChip(section == "Objetivos", { section = "Objetivos" }, label = { Text("Objetivos") })
        }
        if (section == "Presupuestos") {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(monthStart.month.getDisplayName(java.time.format.TextStyle.FULL, java.util.Locale.forLanguageTag("es-CL")).replaceFirstChar { it.uppercase() } + " " + monthStart.year,
                        style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Medium)
                    Text("Límites por categoría", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                IconButton(onClick = { showBudgetEditor = true }) { Icon(Icons.Outlined.Add, "Nuevo presupuesto") }
            }
            if (monthBudgets.isEmpty()) {
                PlanningEmptyCard("Sin presupuestos este mes", "Define un límite para una categoría y revisa cuánto llevas gastado.") { showBudgetEditor = true }
            } else LazyColumn(Modifier.fillMaxWidth().weight(1f), verticalArrangement = Arrangement.spacedBy(9.dp), contentPadding = PaddingValues(bottom = 12.dp)) {
                items(monthBudgets, key = { it.id }) { budget ->
                    val budgetCategoryIds = categories.filter { it.name.equals(budget.categoryName, ignoreCase = true) && (it.kind == "EXPENSE" || it.kind == "BOTH") }.map { it.id }.toSet()
                    val spent = movements.filter {
                        it.state == "COMPLETED" && it.kind == "EXPENSE" && it.categoryId != null && it.dateEpochDay >= monthStart.toEpochDay() &&
                            it.dateEpochDay < monthStart.plusMonths(1).toEpochDay() && it.categoryId in budgetCategoryIds
                    }.sumOf { it.amountMinor }
                    BudgetCard(budget, spent) { viewModel.deleteBudget(budget) }
                }
            }
        } else {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text("Tus objetivos", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Medium)
                    Text("Ahorrar también es avanzar.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                IconButton(onClick = { showGoalEditor = true }) { Icon(Icons.Outlined.Add, "Nuevo objetivo") }
            }
            val activeGoals = goals.filter { it.state == "ACTIVE" }
            if (activeGoals.isEmpty()) {
                PlanningEmptyCard("Todavía no hay objetivos", "Crea una meta de ahorro o una compra que quieras alcanzar.") { showGoalEditor = true }
            } else LazyColumn(Modifier.fillMaxWidth().weight(1f), verticalArrangement = Arrangement.spacedBy(9.dp), contentPadding = PaddingValues(bottom = 12.dp)) {
                items(activeGoals, key = { it.id }) { goal ->
                    val saved = contributions.filter { it.goalId == goal.id }.sumOf { it.amountMinor }
                    GoalCard(goal, saved, onContribute = { contributionGoal = goal }, onComplete = {
                        viewModel.saveGoal(goal.copy(state = if (saved >= goal.targetAmountMinor) "COMPLETED" else "CANCELLED"))
                    })
                }
            }
        }
    }
    if (showBudgetEditor) BudgetEditorDialog(monthBudgets, categories.filter { it.kind == "EXPENSE" || it.kind == "BOTH" }.map { it.name }.distinctBy { it.lowercase() }, { showBudgetEditor = false }) { category, amount ->
        viewModel.saveBudget(FinanceBudgetEntity(UUID.randomUUID().toString(), category, amount, monthStart.toEpochDay(), null, System.currentTimeMillis()))
        showBudgetEditor = false
    }
    if (showGoalEditor) GoalEditorDialog({ showGoalEditor = false }) { name, amount ->
        viewModel.saveGoal(SavingsGoalEntity(UUID.randomUUID().toString(), name, amount, null, "ACTIVE", System.currentTimeMillis()))
        showGoalEditor = false
    }
    contributionGoal?.let { goal -> ContributionDialog({ contributionGoal = null }) { amount, note ->
        val saved = contributions.filter { it.goalId == goal.id }.sumOf { it.amountMinor } + amount
        viewModel.saveGoalContribution(GoalContributionEntity(UUID.randomUUID().toString(), goal.id, amount, LocalDate.now().toEpochDay(), note))
        if (saved >= goal.targetAmountMinor) viewModel.saveGoal(goal.copy(state = "COMPLETED"))
        contributionGoal = null
    } }
}

@Composable
private fun BudgetCard(budget: FinanceBudgetEntity, spent: Long, onDelete: () -> Unit) {
    val progress = (spent.toFloat() / budget.limitAmountMinor.toFloat()).coerceIn(0f, 1f)
    Card(Modifier.fillMaxWidth(), shape = RoundedCornerShape(18.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
        Column(Modifier.padding(15.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(budget.categoryName, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                    Text("${formatCLP(spent)} de ${formatCLP(budget.limitAmountMinor)}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                IconButton(onClick = onDelete) { Icon(Icons.Outlined.DeleteOutline, "Eliminar presupuesto") }
            }
            LinearProgressIndicator(progress = { progress }, modifier = Modifier.fillMaxWidth(), color = if (spent > budget.limitAmountMinor) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary)
            if (spent > budget.limitAmountMinor) Text("Superaste el límite en ${formatCLP(spent - budget.limitAmountMinor)}", color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
        }
    }
}

@Composable
private fun GoalCard(goal: SavingsGoalEntity, saved: Long, onContribute: () -> Unit, onComplete: () -> Unit) {
    val progress = (saved.toFloat() / goal.targetAmountMinor.toFloat()).coerceIn(0f, 1f)
    Card(Modifier.fillMaxWidth(), shape = RoundedCornerShape(18.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
        Column(Modifier.padding(15.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(goal.name, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
            Text("${formatCLP(saved)} reunidos · meta ${formatCLP(goal.targetAmountMinor)}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            LinearProgressIndicator(progress = { progress }, modifier = Modifier.fillMaxWidth())
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(onClick = onContribute) { Text("Registrar aporte") }
                TextButton(onClick = onComplete) { Text(if (saved >= goal.targetAmountMinor) "Completar" else "Cancelar objetivo") }
            }
        }
    }
}

@Composable
private fun PlanningEmptyCard(title: String, detail: String, onAdd: () -> Unit) {
    Card(Modifier.fillMaxWidth(), shape = RoundedCornerShape(18.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(7.dp)) {
            Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
            Text(detail, color = MaterialTheme.colorScheme.onSurfaceVariant)
            OutlinedButton(onClick = onAdd) { Icon(Icons.Outlined.Add, null); Text(" Crear") }
        }
    }
}

@Composable
private fun BudgetEditorDialog(existingBudgets: List<FinanceBudgetEntity>, existingCategories: List<String>, onDismiss: () -> Unit, onSave: (String, Long) -> Unit) {
    var category by remember { mutableStateOf("") }
    var amount by remember { mutableStateOf("") }
    var categoryMenu by remember { mutableStateOf(false) }
    var createNewCategory by remember { mutableStateOf(false) }
    val value = amount.filter(Char::isDigit).toLongOrNull()
    val duplicate = existingBudgets.any { it.categoryName.trim().equals(category.trim(), ignoreCase = true) }
    AlertDialog(onDismissRequest = onDismiss, title = { Text("Nuevo presupuesto") },
        text = { Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            if (existingCategories.isNotEmpty() && !createNewCategory) Box {
                OutlinedButton(onClick = { categoryMenu = true }, modifier = Modifier.fillMaxWidth()) {
                    Text(if (category.isBlank()) "Elegir categoría" else category, maxLines = 1)
                }
                DropdownMenu(categoryMenu, { categoryMenu = false }) {
                    existingCategories.forEach { item -> DropdownMenuItem(text = { Text(item) }, onClick = { category = item; categoryMenu = false }) }
                    DropdownMenuItem(text = { Text("+ Crear categoría nueva") }, onClick = { category = ""; createNewCategory = true; categoryMenu = false })
                }
            } else {
                OutlinedTextField(category, { category = it }, label = { Text("Nueva categoría") }, isError = duplicate && category.isNotBlank(), singleLine = true)
                if (existingCategories.isNotEmpty()) TextButton(onClick = { createNewCategory = false; category = "" }) { Text("Elegir categoría existente") }
            }
            if (duplicate && category.isNotBlank()) Text("Ya hay un presupuesto para esa categoría este mes.", color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
            OutlinedTextField(amount, { amount = it.filter(Char::isDigit) }, label = { Text("Límite mensual en pesos") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), singleLine = true)
        } },
        confirmButton = { TextButton(enabled = category.isNotBlank() && !duplicate && value != null && value > 0, onClick = { onSave(category.trim(), value!!) }) { Text("Guardar") } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancelar") } })
}

@Composable
private fun GoalEditorDialog(onDismiss: () -> Unit, onSave: (String, Long) -> Unit) {
    var name by remember { mutableStateOf("") }
    var amount by remember { mutableStateOf("") }
    val value = amount.filter(Char::isDigit).toLongOrNull()
    AlertDialog(onDismissRequest = onDismiss, title = { Text("Nuevo objetivo") },
        text = { Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(name, { name = it }, label = { Text("Nombre (ej. audífonos)") }, singleLine = true)
            OutlinedTextField(amount, { amount = it.filter(Char::isDigit) }, label = { Text("Monto objetivo en pesos") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), singleLine = true)
        } },
        confirmButton = { TextButton(enabled = name.isNotBlank() && value != null && value > 0, onClick = { onSave(name.trim(), value!!) }) { Text("Crear objetivo") } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancelar") } })
}

@Composable
private fun ContributionDialog(onDismiss: () -> Unit, onSave: (Long, String) -> Unit) {
    var amount by remember { mutableStateOf("") }
    var note by remember { mutableStateOf("") }
    val value = amount.filter(Char::isDigit).toLongOrNull()
    AlertDialog(onDismissRequest = onDismiss, title = { Text("Registrar aporte") },
        text = { Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(amount, { amount = it.filter(Char::isDigit) }, label = { Text("Monto en pesos") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), singleLine = true)
            OutlinedTextField(note, { note = it }, label = { Text("Nota opcional") }, singleLine = true)
            Text("El aporte queda separado del saldo y de los gastos de tus cuentas.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        } },
        confirmButton = { TextButton(enabled = value != null && value > 0, onClick = { onSave(value!!, note.trim()) }) { Text("Guardar aporte") } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancelar") } })
}

