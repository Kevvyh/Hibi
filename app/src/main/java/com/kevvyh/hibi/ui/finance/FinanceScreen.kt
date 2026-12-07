package com.kevvyh.hibi.ui.finance

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.Canvas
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
private const val PLANNED = "PLANNED"

@Composable
fun FinanceScreen(viewModel: FinanceViewModel, contentPadding: PaddingValues) {
    val wallets by viewModel.wallets.collectAsState()
    val categories by viewModel.categories.collectAsState()
    val movements by viewModel.movements.collectAsState()
    val transfers by viewModel.transfers.collectAsState()
    var selectedWalletId by remember { mutableStateOf<String?>(null) }
    var selectedKind by remember { mutableStateOf("ALL") }
    var showWalletEditor by remember { mutableStateOf(false) }
    var showMovementEditor by remember { mutableStateOf(false) }
    var showPlanning by remember { mutableStateOf(false) }
    var showTransferEditor by remember { mutableStateOf(false) }
    var defaultKind by remember { mutableStateOf(EXPENSE) }
    val visibleWallets = wallets
    val visibleMovements = movements.filter { movement ->
        (selectedWalletId == null || movement.walletId == selectedWalletId) && (selectedKind == "ALL" || movement.kind == selectedKind)
    }
    val walletMovements = movements.filter { selectedWalletId == null || it.walletId == selectedWalletId }
    val actualMovements = walletMovements.filter { it.state == COMPLETED }
    val movementBalance = actualMovements.sumOf { if (it.kind == INCOME) it.amountMinor else -it.amountMinor }
    val transferBalance = if (selectedWalletId == null) 0L else transfers.filter { it.sourceWalletId == selectedWalletId || it.destinationWalletId == selectedWalletId }
        .sumOf { if (it.destinationWalletId == selectedWalletId) it.amountMinor else -it.amountMinor }
    val balance = movementBalance + transferBalance
    val today = LocalDate.now()
    val month = actualMovements.filter { LocalDate.ofEpochDay(it.dateEpochDay).withDayOfMonth(1) == today.withDayOfMonth(1) }
    val monthIncome = month.filter { it.kind == INCOME }.sumOf { it.amountMinor }
    val monthExpenses = month.filter { it.kind == EXPENSE }.sumOf { it.amountMinor }
    val plannedTotal = walletMovements.filter { it.state == PLANNED && it.kind == EXPENSE }.sumOf { it.amountMinor }

    if (showPlanning) {
        FinancePlanningScreen(viewModel, contentPadding) { showPlanning = false }
        return
    }

    Column(
        Modifier.fillMaxSize().padding(contentPadding).padding(horizontal = 20.dp, vertical = 18.dp),
        verticalArrangement = Arrangement.spacedBy(13.dp)
    ) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text("Finanzas", style = MaterialTheme.typography.headlineLarge, fontWeight = FontWeight.Medium)
                Text("Tus cuentas, movimientos y planes en un solo lugar.", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            TextButton(onClick = { showPlanning = true }) { Text("Planificar") }
        }

        Card(Modifier.fillMaxWidth(), shape = RoundedCornerShape(23.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh)) {
            Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(selectedWalletId?.let { id -> "SALDO · ${wallets.firstOrNull { it.id == id }?.name?.uppercase()}" } ?: "SALDO DISPONIBLE", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                Text(if (wallets.isEmpty()) "Crea una cuenta para comenzar" else formatCLP(balance), style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
                HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.35f))
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    SummaryAmount("Ingresos del mes", monthIncome, INCOME)
                    SummaryAmount("Gastos del mes", monthExpenses, EXPENSE, Alignment.End)
                }
                FinanceFlowChart(actualMovements, today, MaterialTheme.colorScheme.primary, MaterialTheme.colorScheme.secondary)
                if (plannedTotal > 0) Text("Gastos planificados: ${formatCLP(plannedTotal)} · no descuentan el saldo", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }

        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text("Cuentas", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.SemiBold)
                Text("${wallets.size} ${if (wallets.size == 1) "cuenta" else "cuentas"}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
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
            Text("Movimientos", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
            TextButton(onClick = { showTransferEditor = true }, enabled = wallets.size >= 2) { Text("Traspasar") }
            TextButton(onClick = { defaultKind = EXPENSE; showMovementEditor = true }, enabled = wallets.isNotEmpty()) {
                Icon(Icons.Outlined.Add, null); Text(" Registrar")
            }
        }
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            item { FilterChip(selectedKind == "ALL", { selectedKind = "ALL" }, label = { Text("Todos") }) }
            item { FilterChip(selectedKind == INCOME, { selectedKind = INCOME }, label = { Text("Ingresos") }) }
            item { FilterChip(selectedKind == EXPENSE, { selectedKind = EXPENSE }, label = { Text("Gastos") }) }
        }

        if (wallets.isEmpty()) {
            EmptyFinanceCard("Agrega tu primera cuenta", "Puedes tener todas las cuentas o billeteras que necesites.", onAdd = { showWalletEditor = true })
        } else if (visibleMovements.isEmpty() && transfers.none { selectedWalletId == null || it.sourceWalletId == selectedWalletId || it.destinationWalletId == selectedWalletId }) {
            EmptyFinanceCard("Aún no hay movimientos", "Registra un ingreso o gasto, realizado o planificado.", onAdd = { defaultKind = EXPENSE; showMovementEditor = true })
        } else {
            LazyColumn(Modifier.fillMaxWidth().weight(1f), contentPadding = PaddingValues(bottom = 12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                items(visibleMovements, key = { it.id }) { movement ->
                    MovementCard(
                        movement = movement,
                        wallet = wallets.firstOrNull { it.id == movement.walletId },
                        category = categories.firstOrNull { it.id == movement.categoryId },
                        onConfirm = { viewModel.saveMovement(movement.copy(state = COMPLETED), categories.firstOrNull { it.id == movement.categoryId }?.name.orEmpty()) },
                        onDelete = { viewModel.deleteMovement(movement) }
                    )
                }
                val visibleTransfers = transfers.filter { selectedWalletId == null || it.sourceWalletId == selectedWalletId || it.destinationWalletId == selectedWalletId }
                if (visibleTransfers.isNotEmpty()) item { Text("Traspasos", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(top = 8.dp)) }
                items(visibleTransfers, key = { "transfer-${it.id}" }) { transfer ->
                    TransferCard(transfer, wallets) { viewModel.deleteTransfer(transfer) }
                }
            }
        }
    }

    if (showWalletEditor) WalletEditorDialog(wallets, { showWalletEditor = false }) { name ->
        viewModel.saveWallet(WalletEntity(UUID.randomUUID().toString(), name, createdAtMillis = System.currentTimeMillis()))
        showWalletEditor = false
    }
    if (showMovementEditor && wallets.isNotEmpty()) MovementEditorDialog(
        wallets = visibleWallets, categories = categories, defaultKind = defaultKind,
        onDismiss = { showMovementEditor = false },
        onSave = { movement, categoryName -> viewModel.saveMovement(movement, categoryName); showMovementEditor = false }
    )
    if (showTransferEditor && wallets.size >= 2) TransferEditorDialog(wallets, { showTransferEditor = false }) {
        viewModel.saveTransfer(it)
        showTransferEditor = false
    }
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
private fun MovementCard(movement: FinancialMovementEntity, wallet: WalletEntity?, category: FinanceCategoryEntity?, onConfirm: () -> Unit, onDelete: () -> Unit) {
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
                Text(listOfNotNull(category?.name, wallet?.name, date, if (movement.state == PLANNED) "Planificado" else null).joinToString(" · "),
                    style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
            }
            Text((if (isIncome) "+" else "−") + formatCLP(movement.amountMinor), fontWeight = FontWeight.SemiBold,
                color = if (isIncome) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface)
            if (movement.state == PLANNED) TextButton(onClick = onConfirm) { Text("Confirmar") }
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
private fun TransferEditorDialog(wallets: List<WalletEntity>, onDismiss: () -> Unit, onSave: (FinancialTransferEntity) -> Unit) {
    var source by remember { mutableStateOf(wallets[0].id) }
    var destination by remember { mutableStateOf(wallets[1].id) }
    var amount by remember { mutableStateOf("") }
    var note by remember { mutableStateOf("") }
    var sourceMenu by remember { mutableStateOf(false) }
    var destinationMenu by remember { mutableStateOf(false) }
    val value = amount.filter(Char::isDigit).toLongOrNull()
    val valid = value != null && value > 0 && source != destination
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
            OutlinedTextField(amount, { amount = it.filter(Char::isDigit) }, label = { Text("Monto en pesos") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), singleLine = true)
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
    wallets: List<WalletEntity>, categories: List<FinanceCategoryEntity>, defaultKind: String,
    onDismiss: () -> Unit, onSave: (FinancialMovementEntity, String) -> Unit
) {
    var kind by remember { mutableStateOf(defaultKind) }
    var state by remember { mutableStateOf(COMPLETED) }
    var amount by remember { mutableStateOf("") }
    var description by remember { mutableStateOf("") }
    var category by remember { mutableStateOf("") }
    var note by remember { mutableStateOf("") }
    var dateText by remember { mutableStateOf(LocalDate.now().format(DateTimeFormatter.ofPattern("dd/MM/yyyy"))) }
    var walletId by remember { mutableStateOf(wallets.first().id) }
    var walletMenu by remember { mutableStateOf(false) }
    var categoryMenu by remember { mutableStateOf(false) }
    var enterNewCategory by remember { mutableStateOf(false) }
    val amountValue = amount.filter(Char::isDigit).toLongOrNull()
    val dateValue = try { LocalDate.parse(dateText, DateTimeFormatter.ofPattern("dd/MM/yyyy")) } catch (_: DateTimeParseException) { null }
    val valid = amountValue != null && amountValue > 0 && description.isNotBlank() && dateValue != null && wallets.any { it.id == walletId }
    AlertDialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
        title = { Text(if (kind == INCOME) "Registrar ingreso" else "Registrar gasto") },
        text = {
            Column(Modifier.fillMaxWidth(0.92f).heightIn(max = 580.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(kind == INCOME, { kind = INCOME }, label = { Text("Ingreso") })
                    FilterChip(kind == EXPENSE, { kind = EXPENSE }, label = { Text("Gasto") })
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(state == COMPLETED, { state = COMPLETED }, label = { Text("Realizado") })
                    FilterChip(state == PLANNED, { state = PLANNED }, label = { Text("Planificado") })
                }
                OutlinedTextField(amount, { amount = it.filter(Char::isDigit) }, label = { Text("Monto en pesos") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(description, { description = it }, label = { Text("Descripción") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                Box {
                    OutlinedButton(onClick = { walletMenu = true }, modifier = Modifier.fillMaxWidth()) { Text("Cuenta: ${wallets.firstOrNull { it.id == walletId }?.name ?: "Elegir"}") }
                    DropdownMenu(expanded = walletMenu, onDismissRequest = { walletMenu = false }) {
                        wallets.forEach { wallet -> DropdownMenuItem(text = { Text(wallet.name) }, onClick = { walletId = wallet.id; walletMenu = false }) }
                    }
                }
                if (!enterNewCategory) Box {
                    OutlinedButton(onClick = { categoryMenu = true }, modifier = Modifier.fillMaxWidth()) {
                        Text(if (category.isBlank()) "Elegir categoría (opcional)" else "Categoría: $category", maxLines = 1)
                    }
                    DropdownMenu(expanded = categoryMenu, onDismissRequest = { categoryMenu = false }) {
                        DropdownMenuItem(text = { Text("Sin categoría") }, onClick = { category = ""; categoryMenu = false })
                        categories.filter { it.kind == kind || it.kind == "BOTH" }.forEach { item ->
                            DropdownMenuItem(text = { Text(item.name) }, onClick = { category = item.name; categoryMenu = false })
                        }
                        DropdownMenuItem(text = { Text("+ Crear categoría") }, onClick = { category = ""; enterNewCategory = true; categoryMenu = false })
                    }
                } else {
                    OutlinedTextField(category, { category = it }, label = { Text("Nombre de categoría") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    TextButton(onClick = { enterNewCategory = false; category = "" }) { Text("Elegir una categoría existente") }
                }
                OutlinedTextField(dateText, { dateText = it }, label = { Text("Fecha (dd/mm/aaaa)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(note, { note = it }, label = { Text("Nota opcional") }, minLines = 2, modifier = Modifier.fillMaxWidth())
            }
        },
        confirmButton = { TextButton(enabled = valid, onClick = {
            onSave(FinancialMovementEntity(UUID.randomUUID().toString(), kind, state, amountValue!!, walletId, null, description.trim(), dateValue!!.toEpochDay(), note.trim(), System.currentTimeMillis()), category.trim())
        }) { Text("Guardar movimiento") } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancelar") } }
    )
}

fun formatCLP(amount: Long): String = NumberFormat.getCurrencyInstance(Locale.forLanguageTag("es-CL")).format(amount)
