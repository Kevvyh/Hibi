package com.kevvyh.hibi.ui.finance

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.TrendingDown
import androidx.compose.material.icons.outlined.TrendingUp
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.DialogProperties
import com.kevvyh.hibi.data.finance.FinanceCategoryEntity
import com.kevvyh.hibi.data.finance.FinancialMovementEntity
import com.kevvyh.hibi.data.finance.FinancialTransferEntity
import com.kevvyh.hibi.data.finance.FinanceViewModel
import com.kevvyh.hibi.data.finance.WalletEntity
import com.kevvyh.hibi.data.finance.SavingsGoalEntity
import com.kevvyh.hibi.data.finance.GoalContributionEntity
import java.text.NumberFormat
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.time.format.DateTimeParseException
import java.util.Locale
import java.util.UUID

private const val INCOME = "INCOME"
private const val EXPENSE = "EXPENSE"
private const val COMPLETED = "COMPLETED"

@Composable
fun FinanceScreen(viewModel: FinanceViewModel, contentPadding: PaddingValues) {
    val wallets by viewModel.wallets.collectAsState()
    val movements by viewModel.movements.collectAsState()
    val transfers by viewModel.transfers.collectAsState()
    val goals by viewModel.goals.collectAsState()
    var selectedWalletId by remember { mutableStateOf<String?>(null) }
    var showWalletEditor by remember { mutableStateOf(false) }
    var showTransferEditor by remember { mutableStateOf(false) }
    var showHistory by remember { mutableStateOf(false) }
    var showGoalEditor by remember { mutableStateOf(false) }
    var contributionGoal by remember { mutableStateOf<SavingsGoalEntity?>(null) }
    var deleteGoalTarget by remember { mutableStateOf<SavingsGoalEntity?>(null) }
    val goalContributions by viewModel.goalContributions.collectAsState()
    val walletMovements = movements.filter { selectedWalletId == null || it.walletId == selectedWalletId }
    val actualMovements = walletMovements.filter { it.state == COMPLETED }
    val movementBalance = actualMovements.sumOf { if (it.kind == INCOME) it.amountMinor else -it.amountMinor }
    val transferBalance = if (selectedWalletId == null) 0L else transfers.filter { it.sourceWalletId == selectedWalletId || it.destinationWalletId == selectedWalletId }
        .sumOf { if (it.destinationWalletId == selectedWalletId) it.amountMinor else -it.amountMinor }
    val balance = movementBalance + transferBalance
    val walletBalances = wallets.associate { wallet ->
        val fromMovements = movements.filter { it.walletId == wallet.id && it.state == COMPLETED }
            .sumOf { if (it.kind == INCOME) it.amountMinor else -it.amountMinor }
        val fromTransfers = transfers.filter { it.sourceWalletId == wallet.id || it.destinationWalletId == wallet.id }
            .sumOf { if (it.destinationWalletId == wallet.id) it.amountMinor else -it.amountMinor }
        wallet.id to (fromMovements + fromTransfers)
    }
    val today = LocalDate.now()
    val month = actualMovements.filter { LocalDate.ofEpochDay(it.dateEpochDay).withDayOfMonth(1) == today.withDayOfMonth(1) }
    val monthIncome = month.filter { it.kind == INCOME }.sumOf { it.amountMinor }
    val monthExpenses = month.filter { it.kind == EXPENSE }.sumOf { it.amountMinor }

    if (showHistory) {
        MovementHistoryScreen(viewModel, contentPadding) { showHistory = false }
        return
    }

    Column(
        Modifier.fillMaxSize().padding(contentPadding).verticalScroll(rememberScrollState()).padding(horizontal = 20.dp, vertical = 18.dp),
        verticalArrangement = Arrangement.spacedBy(13.dp)
    ) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text("Finanzas", style = MaterialTheme.typography.headlineLarge, fontWeight = FontWeight.Medium)
                Text("Cuentas y objetivos de ahorro.", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }

        Card(Modifier.fillMaxWidth(), shape = RoundedCornerShape(23.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh)) {
            Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(selectedWalletId?.let { id -> "SALDO · ${wallets.firstOrNull { it.id == id }?.name?.uppercase()}" } ?: "SALDO DISPONIBLE", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Text(if (wallets.isEmpty()) "Crea una cuenta para comenzar" else formatCLP(balance), style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                    TextButton(onClick = { showHistory = true }) { Text("Movimientos") }
                }
                HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.35f))
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    SummaryAmount("Ingresos del mes", monthIncome, INCOME)
                    SummaryAmount("Gastos del mes", monthExpenses, EXPENSE, Alignment.End)
                }
                FinanceFlowChart(actualMovements, today, MaterialTheme.colorScheme.primary, MaterialTheme.colorScheme.secondary)
            }
        }

        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text("Cuentas", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.SemiBold)
                Text("${wallets.size} ${if (wallets.size == 1) "cuenta" else "cuentas"}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            TextButton(onClick = { showTransferEditor = true }, enabled = wallets.size >= 2) { Text("Traspasar") }
            IconButton(onClick = { showWalletEditor = true }) { Icon(Icons.Outlined.Add, "Agregar cuenta") }
        }
        if (wallets.isNotEmpty()) {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp), contentPadding = PaddingValues(end = 4.dp)) {
                item { FilterChip(selectedWalletId == null, { selectedWalletId = null }, label = { Text("Todas") }) }
                items(wallets, key = { it.id }) { wallet ->
                    val walletBalance = movements.filter { it.walletId == wallet.id && it.state == COMPLETED }
                        .sumOf { if (it.kind == INCOME) it.amountMinor else -it.amountMinor } +
                        transfers.filter { it.sourceWalletId == wallet.id || it.destinationWalletId == wallet.id }
                            .sumOf { if (it.destinationWalletId == wallet.id) it.amountMinor else -it.amountMinor }
                    FilterChip(selectedWalletId == wallet.id, { selectedWalletId = wallet.id }, label = { Text("${wallet.name} · ${formatCLP(walletBalance)}", maxLines = 1) })
                }
            }
        }

        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text("Objetivos", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
            IconButton(onClick = { showGoalEditor = true }) { Icon(Icons.Outlined.Add, "Crear objetivo") }
        }
        if (goals.isEmpty()) Text("Crea un objetivo de ahorro. Cada aporte se transfiere desde una cuenta.", color = MaterialTheme.colorScheme.onSurfaceVariant)
        else Column(verticalArrangement = Arrangement.spacedBy(9.dp), modifier = Modifier.padding(bottom = 16.dp)) {
            goals.forEach { goal ->
                val saved = goalContributions.filter { it.goalId == goal.id }.sumOf { it.amountMinor }.coerceAtLeast(0L)
                ObjectiveCard(goal, saved, onClick = { contributionGoal = goal }, onDelete = { deleteGoalTarget = goal })
            }
        }
    }

    if (showWalletEditor) WalletEditorDialog(wallets, { showWalletEditor = false }) { name ->
        viewModel.saveWallet(WalletEntity(UUID.randomUUID().toString(), name, createdAtMillis = System.currentTimeMillis()))
        showWalletEditor = false
    }
    if (showTransferEditor && wallets.size >= 2) TransferEditorDialog(wallets, walletBalances, { showTransferEditor = false }) {
        viewModel.saveTransfer(it)
        showTransferEditor = false
    }
    if (showGoalEditor) NewObjectiveDialog(goals, { showGoalEditor = false }) { name, target ->
        val categoryId = UUID.randomUUID().toString()
        viewModel.saveCategory(FinanceCategoryEntity(categoryId, name, "OBJECTIVE", System.currentTimeMillis()))
        viewModel.saveGoal(SavingsGoalEntity(UUID.randomUUID().toString(), name, target, null, "ACTIVE", System.currentTimeMillis(), categoryId))
        showGoalEditor = false
    }
    deleteGoalTarget?.let { goal ->
        val saved = goalContributions.filter { it.goalId == goal.id }.sumOf { it.amountMinor }.coerceAtLeast(0L)
        DeleteObjectiveDialog(goal, saved, wallets, onDismiss = { deleteGoalTarget = null }) { refundWalletId ->
            viewModel.deleteGoal(goal, refundWalletId)
            deleteGoalTarget = null
        }
    }
    contributionGoal?.let { goal ->
        val saved = goalContributions.filter { it.goalId == goal.id }.sumOf { it.amountMinor }.coerceAtLeast(0L)
        ObjectiveContributionDialog(wallets, movements, transfers, saved, { contributionGoal = null }) { amount, walletId, isWithdrawal ->
        val signedAmount = if (isWithdrawal) -amount else amount
        viewModel.saveGoalContribution(GoalContributionEntity(UUID.randomUUID().toString(), goal.id, signedAmount, LocalDate.now().toEpochDay(), note = if (isWithdrawal) "Retiro" else "Aporte", walletId = walletId), goal)
        contributionGoal = null
    } }
}

@Composable
private fun MovementHistoryScreen(viewModel: FinanceViewModel, contentPadding: PaddingValues, onBack: () -> Unit) {
    val wallets by viewModel.wallets.collectAsState()
    val movements by viewModel.movements.collectAsState()
    val transfers by viewModel.transfers.collectAsState()
    var filter by remember { mutableStateOf("ALL") }
    var walletId by remember { mutableStateOf<String?>(null) }
    var showEditor by remember { mutableStateOf(false) }
    var deleteTarget by remember { mutableStateOf<FinancialMovementEntity?>(null) }
    var transferDeleteTarget by remember { mutableStateOf<FinancialTransferEntity?>(null) }
    val rows = movements.filter { it.state == COMPLETED && (filter == "ALL" || it.kind == filter) && (walletId == null || it.walletId == walletId) }
    val walletBalances = wallets.associate { wallet ->
        val fromMovements = movements.filter { it.walletId == wallet.id && it.state == COMPLETED }.sumOf { if (it.kind == INCOME) it.amountMinor else -it.amountMinor }
        val fromTransfers = transfers.filter { it.sourceWalletId == wallet.id || it.destinationWalletId == wallet.id }.sumOf { if (it.destinationWalletId == wallet.id) it.amountMinor else -it.amountMinor }
        wallet.id to (fromMovements + fromTransfers)
    }
    Column(Modifier.fillMaxSize().padding(contentPadding).padding(horizontal = 18.dp, vertical = 14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Outlined.ArrowBack, "Volver a Finanzas") }
            Text("Movimientos", style = MaterialTheme.typography.headlineSmall, modifier = Modifier.weight(1f))
            TextButton(onClick = { showEditor = true }, enabled = wallets.isNotEmpty()) { Icon(Icons.Outlined.Add, null); Text("Agregar") }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(7.dp)) {
            FilterChip(filter == "ALL", { filter = "ALL" }, label = { Text("Todo") })
            FilterChip(filter == INCOME, { filter = INCOME }, label = { Text("Ingresos") })
            FilterChip(filter == EXPENSE, { filter = EXPENSE }, label = { Text("Gastos") })
        }
        LazyRow(horizontalArrangement = Arrangement.spacedBy(7.dp)) {
            item { FilterChip(walletId == null, { walletId = null }, label = { Text("Todas las cuentas") }) }
            items(wallets, key = { it.id }) { item -> FilterChip(walletId == item.id, { walletId = item.id }, label = { Text(item.name) }) }
        }
        if (rows.isEmpty()) Text("Aún no hay movimientos en este filtro.", color = MaterialTheme.colorScheme.onSurfaceVariant)
        else LazyColumn(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp), contentPadding = PaddingValues(bottom = 12.dp)) {
            items(rows, key = { it.id }) { movement ->
                MovementCard(movement, wallets.firstOrNull { it.id == movement.walletId }, null) {
                    deleteTarget = movement
                }
            }
            val shownTransfers = transfers.filter { walletId == null || it.sourceWalletId == walletId || it.destinationWalletId == walletId }
            if (filter == "ALL" && shownTransfers.isNotEmpty()) item { Text("Traspasos", style = MaterialTheme.typography.titleMedium) }
            if (filter == "ALL") items(shownTransfers, key = { "transfer-${it.id}" }) { transfer -> TransferCard(transfer, wallets) { transferDeleteTarget = transfer } }
        }
    }
    if (showEditor && wallets.isNotEmpty()) MovementEditorDialog(wallets, walletBalances,
        onDismiss = { showEditor = false }, onSave = { item, category -> viewModel.saveMovement(item, category); showEditor = false })
    deleteTarget?.let { movement -> AlertDialog(
        onDismissRequest = { deleteTarget = null }, title = { Text("Eliminar movimiento") },
        text = { Text("¿Eliminar «${movement.description}» del historial? Esta acción no se puede deshacer.") },
        confirmButton = { TextButton(onClick = { viewModel.deleteMovement(movement); deleteTarget = null }) { Text("Eliminar") } },
        dismissButton = { TextButton(onClick = { deleteTarget = null }) { Text("Cancelar") } }
    ) }
    transferDeleteTarget?.let { transfer -> AlertDialog(
        onDismissRequest = { transferDeleteTarget = null }, title = { Text("Eliminar traspaso") },
        text = { Text("¿Eliminar este traspaso del historial? Los saldos de las dos cuentas se recalcularán.") },
        confirmButton = { TextButton(onClick = { viewModel.deleteTransfer(transfer); transferDeleteTarget = null }) { Text("Eliminar") } },
        dismissButton = { TextButton(onClick = { transferDeleteTarget = null }) { Text("Cancelar") } }
    ) }
}

@Composable
private fun ObjectiveCard(goal: SavingsGoalEntity, saved: Long, onClick: () -> Unit, onDelete: () -> Unit) {
    val progress = (saved.toFloat() / goal.targetAmountMinor.toFloat()).coerceIn(0f, 1f)
    Card(Modifier.fillMaxWidth(), shape = RoundedCornerShape(18.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
        Row(Modifier.fillMaxWidth().padding(15.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f).clickable(onClick = onClick), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(goal.name, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
                    if (goal.state == "COMPLETED") Text("Completado", color = MaterialTheme.colorScheme.primary, style = MaterialTheme.typography.labelMedium)
                }
                Text("${formatCLP(saved)} ahorrados · meta ${formatCLP(goal.targetAmountMinor)}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                LinearProgressIndicator(progress = { progress }, modifier = Modifier.fillMaxWidth())
                Text("${(progress * 100).toInt()}% · Toca para aportar o retirar dinero", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            IconButton(onClick = onDelete) { Icon(Icons.Outlined.DeleteOutline, "Eliminar objetivo", tint = MaterialTheme.colorScheme.error) }
        }
    }
}

@Composable
private fun NewObjectiveDialog(goals: List<SavingsGoalEntity>, onDismiss: () -> Unit, onSave: (String, Long) -> Unit) {
    var name by remember { mutableStateOf("") }
    var target by remember { mutableStateOf("") }
    val amount = target.filter(Char::isDigit).toLongOrNull()
    val duplicate = name.isNotBlank() && goals.any { it.name.trim().equals(name.trim(), ignoreCase = true) }
    AlertDialog(onDismissRequest = onDismiss, title = { Text("Nuevo objetivo") }, text = {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(name, { name = it }, label = { Text("Nombre del objetivo") }, isError = duplicate, singleLine = true)
            if (duplicate) Text("Ya existe un objetivo con ese nombre.", color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
            OutlinedTextField(target, { target = it.filter(Char::isDigit) }, label = { Text("Monto final en pesos") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), singleLine = true)
            Text("El dinero se agrega después desde una de tus cuentas.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }, confirmButton = { TextButton(enabled = name.isNotBlank() && !duplicate && amount != null && amount > 0, onClick = { onSave(name.trim(), amount!!) }) { Text("Crear objetivo") } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancelar") } })
}

@Composable
private fun DeleteObjectiveDialog(goal: SavingsGoalEntity, saved: Long, wallets: List<WalletEntity>, onDismiss: () -> Unit, onConfirm: (String?) -> Unit) {
    var walletId by remember(goal.id) { mutableStateOf(wallets.firstOrNull()?.id.orEmpty()) }
    var walletMenu by remember { mutableStateOf(false) }
    AlertDialog(onDismissRequest = onDismiss, title = { Text("Eliminar objetivo") }, text = {
        Column(verticalArrangement = Arrangement.spacedBy(9.dp)) {
            Text(if (saved > 0L) "¿Eliminar «${goal.name}»? Sus ${formatCLP(saved)} ahorrados se devolverán a la cuenta que elijas." else "¿Eliminar «${goal.name}»? Esta acción no se puede deshacer.")
            if (saved > 0L) {
                Box {
                    OutlinedButton(onClick = { walletMenu = true }, enabled = wallets.isNotEmpty(), modifier = Modifier.fillMaxWidth()) {
                        Text("Devolver a: ${wallets.firstOrNull { it.id == walletId }?.name ?: "Crea una cuenta primero"}")
                    }
                    DropdownMenu(walletMenu, { walletMenu = false }) {
                        wallets.forEach { wallet -> DropdownMenuItem(text = { Text(wallet.name) }, onClick = { walletId = wallet.id; walletMenu = false }) }
                    }
                }
            }
        }
    }, confirmButton = {
        TextButton(enabled = saved <= 0L || walletId.isNotBlank(), onClick = { onConfirm(walletId.takeIf { saved > 0L }) }) {
            Text(if (saved > 0L) "Devolver y eliminar" else "Eliminar objetivo")
        }
    }, dismissButton = { TextButton(onClick = onDismiss) { Text("Cancelar") } })
}

@Composable
private fun ObjectiveContributionDialog(wallets: List<WalletEntity>, movements: List<FinancialMovementEntity>, transfers: List<FinancialTransferEntity>, saved: Long, onDismiss: () -> Unit, onSave: (Long, String, Boolean) -> Unit) {
    var isWithdrawal by remember { mutableStateOf(false) }
    var amountText by remember { mutableStateOf("") }
    var walletId by remember { mutableStateOf(wallets.firstOrNull()?.id.orEmpty()) }
    var walletMenu by remember { mutableStateOf(false) }
    val amount = amountText.filter(Char::isDigit).toLongOrNull()
    val walletBalance = currentWalletBalance(walletId, movements, transfers)
    val invalidAmount = amount != null && if (isWithdrawal) amount > saved else amount > walletBalance
    val actionLabel = if (isWithdrawal) "Retirar del objetivo" else "Agregar al objetivo"
    AlertDialog(onDismissRequest = onDismiss, title = { Text("Gestionar objetivo") }, text = {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(!isWithdrawal, { isWithdrawal = false }, label = { Text("Aportar") })
                FilterChip(isWithdrawal, { isWithdrawal = true }, label = { Text("Retirar") })
            }
            Box {
                OutlinedButton(onClick = { walletMenu = true }, modifier = Modifier.fillMaxWidth()) { Text("${if (isWithdrawal) "Hacia" else "Desde"}: ${wallets.firstOrNull { it.id == walletId }?.name ?: "Elige cuenta"}") }
                DropdownMenu(walletMenu, { walletMenu = false }) { wallets.forEach { item -> DropdownMenuItem(text = { Text(item.name) }, onClick = { walletId = item.id; walletMenu = false }) } }
            }
            Text(if (isWithdrawal) "Disponible en este objetivo: ${formatCLP(saved)}" else "Disponible en esta cuenta: ${formatCLP(walletBalance)}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            OutlinedTextField(amountText, { amountText = it.filter(Char::isDigit) }, label = { Text("Monto en pesos") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), singleLine = true)
            if (invalidAmount) Text(if (isWithdrawal) "El retiro supera lo ahorrado en este objetivo." else "El aporte supera el saldo disponible de esta cuenta.", color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
        }
    }, confirmButton = { TextButton(enabled = amount != null && amount > 0 && !invalidAmount && walletId.isNotBlank(), onClick = { onSave(amount!!, walletId, isWithdrawal) }) { Text(actionLabel) } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancelar") } })
}

private fun currentWalletBalance(walletId: String, movements: List<FinancialMovementEntity>, transfers: List<FinancialTransferEntity>): Long {
    val transactions = movements.filter { it.walletId == walletId && it.state == COMPLETED }.sumOf { if (it.kind == INCOME) it.amountMinor else -it.amountMinor }
    val accountTransfers = transfers.filter { it.sourceWalletId == walletId || it.destinationWalletId == walletId }
        .sumOf { if (it.destinationWalletId == walletId) it.amountMinor else -it.amountMinor }
    return transactions + accountTransfers
}

@Composable
private fun FinanceFlowChart(movements: List<FinancialMovementEntity>, today: LocalDate, incomeColor: Color, expenseColor: Color) {
    val months = remember(today) { (5 downTo 0).map { today.withDayOfMonth(1).minusMonths(it.toLong()) } }
    val values = months.map { month ->
        val monthMovements = movements.filter { YearMonth.from(LocalDate.ofEpochDay(it.dateEpochDay)) == YearMonth.from(month) }
        monthMovements.filter { it.kind == INCOME }.sumOf { it.amountMinor }.toFloat() to
            monthMovements.filter { it.kind == EXPENSE }.sumOf { it.amountMinor }.toFloat()
    }
    val maxValue = values.maxOfOrNull { maxOf(it.first, it.second) }?.coerceAtLeast(1f) ?: 1f
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
            ChartLegend("Ingresos", incomeColor)
            ChartLegend("Gastos", expenseColor)
        }
        Canvas(Modifier.fillMaxWidth().height(78.dp)) {
            val groupWidth = size.width / months.size
            val barWidth = groupWidth * 0.23f
            values.forEachIndexed { index, pair ->
                val centerX = groupWidth * (index + 0.5f)
                val incomeHeight = size.height * pair.first / maxValue
                val expenseHeight = size.height * pair.second / maxValue
                drawRoundRect(incomeColor, Offset(centerX - barWidth - 2.dp.toPx(), size.height - incomeHeight), Size(barWidth, incomeHeight), CornerRadius(4.dp.toPx()))
                drawRoundRect(expenseColor, Offset(centerX + 2.dp.toPx(), size.height - expenseHeight), Size(barWidth, expenseHeight), CornerRadius(4.dp.toPx()))
            }
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceAround) {
            months.forEach { month ->
                Text(month.format(DateTimeFormatter.ofPattern("MMM", Locale.forLanguageTag("es-CL"))), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}

@Composable
private fun ChartLegend(label: String, color: Color) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
        Surface(Modifier.size(8.dp), shape = RoundedCornerShape(50), color = color) {}
        Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
private fun SummaryAmount(label: String, amount: Long, kind: String, alignment: Alignment.Horizontal = Alignment.Start) {
    Column(horizontalAlignment = alignment, verticalArrangement = Arrangement.spacedBy(3.dp)) {
        Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(formatCLP(amount), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold,
            color = if (kind == INCOME) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface)
    }
}

@Composable
private fun MovementCard(movement: FinancialMovementEntity, wallet: WalletEntity?, category: FinanceCategoryEntity?, onDelete: () -> Unit) {
    val isIncome = movement.kind == INCOME
    Card(Modifier.fillMaxWidth(), shape = RoundedCornerShape(17.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
        Row(Modifier.fillMaxWidth().padding(start = 13.dp, top = 9.dp, end = 5.dp, bottom = 9.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(if (isIncome) Icons.Outlined.TrendingUp else Icons.Outlined.TrendingDown, null,
                tint = if (isIncome) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(22.dp))
            Spacer(Modifier.width(10.dp))
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text(movement.description, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Medium, maxLines = 1)
                val date = LocalDate.ofEpochDay(movement.dateEpochDay).format(DateTimeFormatter.ofPattern("d MMM yyyy", Locale.forLanguageTag("es-CL")))
        Text(listOfNotNull(wallet?.name, date).joinToString(" · "),
                    style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
            }
            Text((if (isIncome) "+" else "−") + formatCLP(movement.amountMinor), fontWeight = FontWeight.SemiBold,
                color = if (isIncome) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface)
            IconButton(onClick = onDelete) { Icon(Icons.Outlined.DeleteOutline, "Eliminar movimiento") }
        }
    }
}

@Composable
private fun TransferCard(transfer: FinancialTransferEntity, wallets: List<WalletEntity>, onDelete: () -> Unit) {
    Card(Modifier.fillMaxWidth(), shape = RoundedCornerShape(15.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow)) {
        Row(Modifier.fillMaxWidth().padding(start = 13.dp, top = 6.dp, end = 4.dp, bottom = 6.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Outlined.AccountBalanceWallet, null, tint = MaterialTheme.colorScheme.primary)
            Spacer(Modifier.width(10.dp))
            Column(Modifier.weight(1f)) {
                Text("${wallets.firstOrNull { it.id == transfer.sourceWalletId }?.name ?: "Cuenta"} → ${wallets.firstOrNull { it.id == transfer.destinationWalletId }?.name ?: "Cuenta"}", style = MaterialTheme.typography.titleSmall)
                Text("Traspaso · ${LocalDate.ofEpochDay(transfer.dateEpochDay).format(DateTimeFormatter.ofPattern("d MMM yyyy", Locale.forLanguageTag("es-CL")))}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Text(formatCLP(transfer.amountMinor), fontWeight = FontWeight.SemiBold)
            IconButton(onClick = onDelete) { Icon(Icons.Outlined.DeleteOutline, "Eliminar traspaso") }
        }
    }
}

@Composable
private fun TransferEditorDialog(wallets: List<WalletEntity>, walletBalances: Map<String, Long>, onDismiss: () -> Unit, onSave: (FinancialTransferEntity) -> Unit) {
    var source by remember { mutableStateOf(wallets[0].id) }
    var destination by remember { mutableStateOf(wallets[1].id) }
    var amount by remember { mutableStateOf("") }
    var note by remember { mutableStateOf("") }
    var sourceMenu by remember { mutableStateOf(false) }
    var destinationMenu by remember { mutableStateOf(false) }
    val value = amount.filter(Char::isDigit).toLongOrNull()
    val sourceBalance = walletBalances[source] ?: 0L
    val exceedsBalance = value != null && value > sourceBalance
    val valid = value != null && value > 0 && source != destination && !exceedsBalance
    AlertDialog(onDismissRequest = onDismiss, title = { Text("Traspasar dinero") }, text = {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Box {
                OutlinedButton(onClick = { sourceMenu = true }, modifier = Modifier.fillMaxWidth()) { Text("Desde: ${wallets.first { it.id == source }.name}") }
                DropdownMenu(sourceMenu, { sourceMenu = false }) { wallets.forEach { item -> DropdownMenuItem(text = { Text(item.name) }, onClick = { source = item.id; sourceMenu = false }) } }
            }
            Box {
                OutlinedButton(onClick = { destinationMenu = true }, modifier = Modifier.fillMaxWidth()) { Text("Hacia: ${wallets.first { it.id == destination }.name}") }
                DropdownMenu(destinationMenu, { destinationMenu = false }) { wallets.forEach { item -> DropdownMenuItem(text = { Text(item.name) }, onClick = { destination = item.id; destinationMenu = false }) } }
            }
            Text("Disponible: ${formatCLP(sourceBalance)}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            OutlinedTextField(amount, { amount = it.filter(Char::isDigit) }, label = { Text("Monto en pesos") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), singleLine = true)
            if (exceedsBalance) Text("El traspaso supera el saldo disponible de esta cuenta.", color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
            OutlinedTextField(note, { note = it }, label = { Text("Nota opcional") }, singleLine = true)
            Text("El traspaso ajusta las dos cuentas y no cuenta como ingreso ni gasto.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }, confirmButton = { TextButton(enabled = valid, onClick = {
        onSave(FinancialTransferEntity(UUID.randomUUID().toString(), source, destination, value!!, LocalDate.now().toEpochDay(), note.trim(), System.currentTimeMillis()))
    }) { Text("Guardar traspaso") } }, dismissButton = { TextButton(onClick = onDismiss) { Text("Cancelar") } })
}

@Composable
private fun EmptyFinanceCard(title: String, detail: String, onAdd: () -> Unit) {
    Card(Modifier.fillMaxWidth(), shape = RoundedCornerShape(19.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
        Column(Modifier.fillMaxWidth().padding(17.dp), verticalArrangement = Arrangement.spacedBy(7.dp)) {
            Icon(Icons.Outlined.AccountBalanceWallet, null, tint = MaterialTheme.colorScheme.primary)
            Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
            Text(detail, color = MaterialTheme.colorScheme.onSurfaceVariant)
            OutlinedButton(onClick = onAdd) { Icon(Icons.Outlined.Add, null); Text("Agregar") }
        }
    }
}

@Composable
private fun WalletEditorDialog(wallets: List<WalletEntity>, onDismiss: () -> Unit, onSave: (String) -> Unit) {
    var name by remember { mutableStateOf("") }
    val duplicate = wallets.any { it.name.trim().equals(name.trim(), ignoreCase = true) }
    AlertDialog(onDismissRequest = onDismiss, title = { Text("Nueva cuenta") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                OutlinedTextField(name, { name = it }, label = { Text("Nombre de la cuenta") }, isError = duplicate && name.isNotBlank(), singleLine = true)
                if (duplicate && name.isNotBlank()) Text("Ya existe una cuenta con ese nombre.", color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                Text("Moneda: peso chileno (CLP)", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        },
        confirmButton = { TextButton(enabled = name.isNotBlank() && !duplicate, onClick = { onSave(name.trim()) }) { Text("Crear cuenta") } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancelar") } })
}

@Composable
private fun MovementEditorDialog(
    wallets: List<WalletEntity>, walletBalances: Map<String, Long>,
    onDismiss: () -> Unit, onSave: (FinancialMovementEntity, String) -> Unit
) {
    var kind by remember { mutableStateOf("") }
    var amount by remember { mutableStateOf("") }
    var name by remember { mutableStateOf("") }
    var dateText by remember { mutableStateOf(LocalDate.now().format(DateTimeFormatter.ofPattern("dd/MM/yyyy"))) }
    var walletId by remember { mutableStateOf(wallets.first().id) }
    var walletMenu by remember { mutableStateOf(false) }
    val amountValue = amount.filter(Char::isDigit).toLongOrNull()
    val dateValue = try { LocalDate.parse(dateText, DateTimeFormatter.ofPattern("dd/MM/yyyy")) } catch (_: DateTimeParseException) { null }
    val walletBalance = walletBalances[walletId] ?: 0L
    val valid = kind.isNotBlank() && amountValue != null && amountValue > 0 && name.isNotBlank() && dateValue != null && wallets.any { it.id == walletId } && (kind != EXPENSE || amountValue <= walletBalance)
    AlertDialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
        title = { Text("Nuevo movimiento") },
        text = {
            Column(Modifier.fillMaxWidth(0.92f).heightIn(max = 580.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(kind == INCOME, { kind = INCOME }, label = { Text("Ingreso") })
                    FilterChip(kind == EXPENSE, { kind = EXPENSE }, label = { Text("Gasto") })
                }
                OutlinedTextField(amount, { amount = it.filter(Char::isDigit) }, label = { Text("Monto en pesos") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(name, { name = it }, label = { Text(if (kind == INCOME) "Nombre del ingreso" else "Nombre del gasto") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                Box {
                    OutlinedButton(onClick = { walletMenu = true }, modifier = Modifier.fillMaxWidth()) { Text("Cuenta: ${wallets.firstOrNull { it.id == walletId }?.name ?: "Elegir"}") }
                    DropdownMenu(walletMenu, { walletMenu = false }) { wallets.forEach { item -> DropdownMenuItem(text = { Text(item.name) }, onClick = { walletId = item.id; walletMenu = false }) } }
                }
                if (kind == EXPENSE && amountValue != null && amountValue > walletBalance) Text("El gasto supera el saldo disponible (${formatCLP(walletBalance)}).", color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                OutlinedTextField(dateText, { dateText = it }, label = { Text("Fecha (dd/mm/aaaa)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
            }
        },
        confirmButton = { TextButton(enabled = valid, onClick = {
            onSave(FinancialMovementEntity(UUID.randomUUID().toString(), kind, COMPLETED, amountValue!!, walletId, null, name.trim(), dateValue!!.toEpochDay(), "", System.currentTimeMillis()), name.trim())
        }) { Text("Guardar movimiento") } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancelar") } }
    )
}

fun formatCLP(amount: Long): String = NumberFormat.getCurrencyInstance(Locale.forLanguageTag("es-CL")).format(amount)
