package com.kevvyh.hibi.ui.checkin

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.kevvyh.hibi.data.checkin.CheckInRepository
import com.kevvyh.hibi.data.checkin.CheckInRules
import com.kevvyh.hibi.data.checkin.CheckInSlot
import com.kevvyh.hibi.data.checkin.DailyCheckInEntity
import com.kevvyh.hibi.data.finance.WalletEntity
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

private enum class Step { ASK, CHOOSE, EXPENSE, ACTIVITY, NOTE }

/** Flujo breve: ¿Sí o No? Si es Sí, se registra un gasto, una actividad o solo una nota. */
@Composable
fun CheckInDialog(
    day: LocalDate,
    slot: CheckInSlot,
    existing: DailyCheckInEntity?,
    wallets: List<WalletEntity>,
    onDismiss: () -> Unit,
    onNo: () -> Unit,
    onNote: (String) -> Unit,
    onExpense: (name: String, amount: Long, walletId: String) -> Unit,
    onActivity: (String) -> Unit
) {
    var step by remember { mutableStateOf(Step.ASK) }
    val title = "Registro diario · ${slot.clock}"
    when (step) {
        Step.ASK -> AlertDialog(
            onDismissRequest = onDismiss,
            title = { Text(title) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(slot.question)
                    Text(
                        day.format(DateTimeFormatter.ofPattern("EEEE d 'de' MMMM", Locale.forLanguageTag("es-CL"))).replaceFirstChar { it.uppercase() },
                        style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    existing?.let {
                        Text("Respuesta actual: ${if (it.answer == CheckInRules.YES) "Sí" else "No"}. Puedes cambiarla; no se duplicarán registros.",
                            style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary)
                    }
                }
            },
            confirmButton = { TextButton(onClick = { step = Step.CHOOSE }) { Text("Sí") } },
            dismissButton = { TextButton(onClick = { onNo(); onDismiss() }) { Text("No") } }
        )

        Step.CHOOSE -> AlertDialog(
            onDismissRequest = onDismiss,
            title = { Text("¿Qué quieres registrar?") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    OutlinedButton(onClick = { step = Step.EXPENSE }, modifier = Modifier.fillMaxWidth()) { Text("Un gasto") }
                    OutlinedButton(onClick = { step = Step.ACTIVITY }, modifier = Modifier.fillMaxWidth()) { Text("Una actividad") }
                    OutlinedButton(onClick = { step = Step.NOTE }, modifier = Modifier.fillMaxWidth()) { Text("Solo anotar algo") }
                }
            },
            confirmButton = { TextButton(onClick = { step = Step.ASK }) { Text("Atrás") } }
        )

        Step.EXPENSE -> {
            var name by remember { mutableStateOf("") }
            var amountText by remember { mutableStateOf("") }
            var wallet by remember { mutableStateOf(wallets.firstOrNull()) }
            var menu by remember { mutableStateOf(false) }
            val amount = amountText.filter(Char::isDigit).toLongOrNull()
            AlertDialog(
                onDismissRequest = onDismiss,
                title = { Text("Registrar gasto") },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        if (wallets.isEmpty()) {
                            Text("Primero crea una cuenta en Dinero para registrar gastos.", color = MaterialTheme.colorScheme.error)
                        } else {
                            OutlinedTextField(name, { name = it.take(CheckInRepository.MAX_TEXT) }, label = { Text("¿En qué gastaste?") }, singleLine = true)
                            OutlinedTextField(amountText, { amountText = it.filter(Char::isDigit).take(12) }, label = { Text("Monto (CLP)") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), singleLine = true)
                            OutlinedButton(onClick = { menu = true }) { Text("Cuenta: ${wallet?.name ?: "—"}") }
                            DropdownMenu(menu, { menu = false }) {
                                wallets.forEach { w -> DropdownMenuItem(text = { Text(w.name) }, onClick = { wallet = w; menu = false }) }
                            }
                        }
                    }
                },
                confirmButton = {
                    TextButton(
                        enabled = name.isNotBlank() && (amount ?: 0L) > 0L && wallet != null,
                        onClick = { onExpense(name, amount!!, wallet!!.id); onDismiss() }
                    ) { Text("Guardar") }
                },
                dismissButton = { TextButton(onClick = { step = Step.CHOOSE }) { Text("Atrás") } }
            )
        }

        Step.ACTIVITY -> {
            var text by remember { mutableStateOf("") }
            AlertDialog(
                onDismissRequest = onDismiss,
                title = { Text("Registrar actividad") },
                text = { OutlinedTextField(text, { text = it.take(CheckInRepository.MAX_TEXT) }, label = { Text("¿Qué hiciste?") }, singleLine = true) },
                confirmButton = { TextButton(enabled = text.isNotBlank(), onClick = { onActivity(text); onDismiss() }) { Text("Guardar") } },
                dismissButton = { TextButton(onClick = { step = Step.CHOOSE }) { Text("Atrás") } }
            )
        }

        Step.NOTE -> {
            var text by remember { mutableStateOf("") }
            AlertDialog(
                onDismissRequest = onDismiss,
                title = { Text("Anotar") },
                text = { OutlinedTextField(text, { text = it.take(CheckInRepository.MAX_TEXT) }, label = { Text("Nota breve") }, minLines = 2) },
                confirmButton = { TextButton(onClick = { onNote(text); onDismiss() }) { Text("Guardar") } },
                dismissButton = { TextButton(onClick = { step = Step.CHOOSE }) { Text("Atrás") } }
            )
        }
    }
}
