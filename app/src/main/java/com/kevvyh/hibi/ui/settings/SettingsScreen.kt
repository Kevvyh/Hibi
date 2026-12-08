package com.kevvyh.hibi.ui.settings

import android.content.Intent
import android.net.Uri
import android.provider.Settings
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import android.Manifest
import android.os.Build
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import com.kevvyh.hibi.data.backup.BackupManager
import com.kevvyh.hibi.data.backup.BackupOutcome
import com.kevvyh.hibi.data.backup.DataWiper
import com.kevvyh.hibi.data.checkin.CheckInScheduler
import com.kevvyh.hibi.data.checkin.CheckInSlot
import com.kevvyh.hibi.data.settings.HibiSettings
import com.kevvyh.hibi.notifications.Notifications
import kotlinx.coroutines.launch
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

private sealed interface Pending {
    data object None : Pending
    data object ConfirmImportJson : Pending
    data object ExportPassword : Pending
    data class RestorePassword(val uri: Uri) : Pending
    data object ConfirmRestoreDb : Pending
    data object ConfirmWipe : Pending
    data object NeedScreenLock : Pending
}

@Composable
fun SettingsScreen(
    settings: HibiSettings,
    backup: BackupManager,
    authAvailable: () -> Boolean,
    authenticate: (title: String, onSuccess: () -> Unit) -> Unit,
    beforeExternalUi: () -> Unit,
    onBack: () -> Unit
) {
    BackHandler(onBack = onBack)
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val state by settings.state.collectAsState()

    var pending by remember { mutableStateOf<Pending>(Pending.None) }
    var busy by remember { mutableStateOf(false) }
    var outcome by remember { mutableStateOf<BackupOutcome?>(null) }
    var exportPassword by remember { mutableStateOf("") }
    var notificationsGranted by remember { mutableStateOf(Notifications.canPost(context)) }
    val today = LocalDate.now()

    fun run(block: suspend () -> BackupOutcome) {
        scope.launch {
            busy = true
            outcome = block()
            busy = false
        }
    }

    val notificationPermission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { notificationsGranted = it }
    val exportJson = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri ->
        if (uri != null) run { backup.exportJson(uri) }
    }
    val importJson = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) run { backup.importJson(uri) }
    }
    val exportDb = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/octet-stream")) { uri ->
        val password = exportPassword
        exportPassword = ""
        if (uri != null) run { backup.exportEncrypted(uri, password) }
    }
    val restoreDb = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) pending = Pending.RestorePassword(uri)
    }

    Scaffold(containerColor = MaterialTheme.colorScheme.background) { padding ->
        LazyColumn(
            Modifier.padding(padding),
            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Outlined.ArrowBack, "Volver") }
                    Text("Ajustes", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Medium)
                }
            }

            item {
                SettingsCard("Seguridad") {
                    Text(
                        "Tus datos están cifrados en este teléfono (SQLCipher) y Hibi no usa Internet: nada sale de aquí.",
                        style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    SwitchRow("Bloquear Hibi", "Pide huella, rostro o el bloqueo de pantalla del teléfono.", state.lockEnabled) { enable ->
                        if (enable) {
                            if (!authAvailable()) pending = Pending.NeedScreenLock
                            else authenticate("Activar el bloqueo de Hibi") { settings.setLockEnabled(true) }
                        } else {
                            authenticate("Desactivar el bloqueo de Hibi") { settings.setLockEnabled(false) }
                        }
                    }
                    if (state.lockEnabled) {
                        TimeoutRow(state.lockTimeoutSeconds) { settings.setLockTimeout(it) }
                    }
                    SwitchRow("Ocultar contenido en recientes", "También bloquea las capturas de pantalla dentro de Hibi.", state.secureWindow) { settings.setSecureWindow(it) }
                }
            }

            item {
                SettingsCard("Notificaciones y registro diario") {
                    if (!notificationsGranted) {
                        Text("Las notificaciones están desactivadas: no recibirás recordatorios ni avisos del registro diario.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            if (Build.VERSION.SDK_INT >= 33) OutlinedButton(onClick = { notificationPermission.launch(Manifest.permission.POST_NOTIFICATIONS) }) { Text("Permitir") }
                            OutlinedButton(onClick = {
                                context.startActivity(
                                    Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
                                        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                )
                            }) { Text("Ajustes del sistema") }
                        }
                    }
                    Text("Avisos del registro diario", fontWeight = FontWeight.SemiBold)
                    CheckInSlot.entries.forEach { slot ->
                        SwitchRow("${slot.clock} · ${slot.period.replaceFirstChar { it.uppercase() }}", "Pregunta si hiciste algún gasto o actividad.", slot in state.checkInSlots) { enabled ->
                            settings.setCheckInEnabled(slot, enabled)
                            CheckInScheduler(context).let { if (enabled) it.schedule(slot) else it.cancel(slot) }
                        }
                    }
                    Text(
                        "Los avisos pueden llegar con unos minutos de diferencia: Android ahorra batería agrupando alarmas.",
                        style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            item {
                SettingsCard("Respaldo y datos") {
                    val last = state.lastBackupMillis
                    Text(
                        if (last == null) "Aún no has hecho un respaldo. Si pierdes o reseteas el teléfono, tus datos no se pueden recuperar sin uno."
                        else "Último respaldo: " + Instant.ofEpochMilli(last).atZone(ZoneId.systemDefault())
                            .format(DateTimeFormatter.ofPattern("d MMM yyyy, HH:mm", Locale.forLanguageTag("es-CL"))),
                        style = MaterialTheme.typography.bodySmall,
                        color = if (last == null) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text("Copia protegida (recomendada)", fontWeight = FontWeight.SemiBold)
                    Text("Archivo .hibidb cifrado con una contraseña que tú eliges. Sirve para pasar tus datos a otro teléfono.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(enabled = !busy, onClick = { exportPassword = ""; pending = Pending.ExportPassword }) { Text("Crear copia") }
                        OutlinedButton(enabled = !busy, onClick = { pending = Pending.ConfirmRestoreDb }) { Text("Restaurar") }
                    }
                    HorizontalDivider()
                    Text("Exportar en JSON", fontWeight = FontWeight.SemiBold)
                    Text("Formato legible para revisar o llevar tus datos a otra herramienta. NO está cifrado: guárdalo en un lugar seguro.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(enabled = !busy, onClick = { beforeExternalUi(); exportJson.launch("hibi-respaldo-$today.json") }) { Text("Exportar") }
                        OutlinedButton(enabled = !busy, onClick = { pending = Pending.ConfirmImportJson }) { Text("Importar") }
                    }
                    if (busy) Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        CircularProgressIndicator(Modifier.padding(2.dp), strokeWidth = 2.dp)
                        Text("Trabajando…", style = MaterialTheme.typography.bodySmall)
                    }
                }
            }

            item {
                SettingsCard("Zona de riesgo") {
                    Text("Borra todas tus asignaturas, finanzas, tareas, eventos, rutinas y registros diarios de este teléfono.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    OutlinedButton(enabled = !busy, onClick = { pending = Pending.ConfirmWipe }) { Text("Borrar todos los datos", color = MaterialTheme.colorScheme.error) }
                }
            }

            item {
                SettingsCard("Acerca de Hibi") {
                    val version = remember { runCatching { context.packageManager.getPackageInfo(context.packageName, 0).versionName }.getOrNull() ?: "—" }
                    Text("Versión $version", fontWeight = FontWeight.SemiBold)
                    Text("Hibi guarda todo solo en este dispositivo. No tiene cuentas, publicidad ni analítica, y no pide permiso de Internet.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
    }

    // ---- diálogos ------------------------------------------------------------------------------

    when (val p = pending) {
        Pending.None -> Unit

        Pending.NeedScreenLock -> AlertDialog(
            onDismissRequest = { pending = Pending.None },
            title = { Text("Falta un bloqueo de pantalla") },
            text = { Text("Para proteger Hibi, primero configura una huella, un rostro, un PIN o un patrón en los ajustes de tu teléfono.") },
            confirmButton = { TextButton(onClick = { pending = Pending.None }) { Text("Entendido") } }
        )

        Pending.ConfirmImportJson -> AlertDialog(
            onDismissRequest = { pending = Pending.None },
            title = { Text("Importar respaldo JSON") },
            text = { Text("Se reemplazarán TODOS tus datos actuales por los del archivo. Si el archivo no es válido, no se cambia nada.") },
            confirmButton = { TextButton(onClick = { pending = Pending.None; beforeExternalUi(); importJson.launch(arrayOf("*/*")) }) { Text("Elegir archivo") } },
            dismissButton = { TextButton(onClick = { pending = Pending.None }) { Text("Cancelar") } }
        )

        Pending.ConfirmRestoreDb -> AlertDialog(
            onDismissRequest = { pending = Pending.None },
            title = { Text("Restaurar copia protegida") },
            text = { Text("Se reemplazarán TODOS tus datos actuales por los de la copia. Te pediremos su contraseña.") },
            confirmButton = { TextButton(onClick = { pending = Pending.None; beforeExternalUi(); restoreDb.launch(arrayOf("*/*")) }) { Text("Elegir archivo") } },
            dismissButton = { TextButton(onClick = { pending = Pending.None }) { Text("Cancelar") } }
        )

        Pending.ExportPassword -> {
            var password by remember { mutableStateOf("") }
            var confirm by remember { mutableStateOf("") }
            val valid = password.length >= BackupManager.MIN_PASSWORD && password == confirm
            AlertDialog(
                onDismissRequest = { pending = Pending.None },
                title = { Text("Contraseña de la copia") },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("Mínimo ${BackupManager.MIN_PASSWORD} caracteres. Si la olvidas, la copia no se puede abrir: no hay forma de recuperarla.", style = MaterialTheme.typography.bodySmall)
                        OutlinedTextField(password, { password = it }, label = { Text("Contraseña") }, singleLine = true, visualTransformation = PasswordVisualTransformation(), keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password))
                        OutlinedTextField(confirm, { confirm = it }, label = { Text("Repite la contraseña") }, singleLine = true, visualTransformation = PasswordVisualTransformation(), keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password), isError = confirm.isNotEmpty() && confirm != password)
                    }
                },
                confirmButton = {
                    TextButton(enabled = valid, onClick = {
                        exportPassword = password
                        pending = Pending.None
                        beforeExternalUi()
                        exportDb.launch("hibi-copia-$today.hibidb")
                    }) { Text("Continuar") }
                },
                dismissButton = { TextButton(onClick = { pending = Pending.None }) { Text("Cancelar") } }
            )
        }

        is Pending.RestorePassword -> {
            var password by remember { mutableStateOf("") }
            AlertDialog(
                onDismissRequest = { pending = Pending.None },
                title = { Text("Contraseña de la copia") },
                text = { OutlinedTextField(password, { password = it }, label = { Text("Contraseña") }, singleLine = true, visualTransformation = PasswordVisualTransformation(), keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password)) },
                confirmButton = {
                    TextButton(enabled = password.isNotEmpty(), onClick = {
                        val uri = p.uri
                        pending = Pending.None
                        run { backup.restoreEncrypted(uri, password) }
                    }) { Text("Restaurar") }
                },
                dismissButton = { TextButton(onClick = { pending = Pending.None }) { Text("Cancelar") } }
            )
        }

        Pending.ConfirmWipe -> {
            var typed by remember { mutableStateOf("") }
            AlertDialog(
                onDismissRequest = { pending = Pending.None },
                title = { Text("Borrar todos los datos") },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("Esta acción no se puede deshacer. Si quieres conservar algo, crea un respaldo antes.")
                        OutlinedTextField(typed, { typed = it }, label = { Text("Escribe BORRAR para confirmar") }, singleLine = true)
                    }
                },
                confirmButton = {
                    TextButton(enabled = typed.trim() == "BORRAR", onClick = {
                        pending = Pending.None
                        scope.launch {
                            busy = true
                            outcome = try {
                                DataWiper.wipeAll(context)
                                BackupOutcome.Success("Se borraron todos tus datos.")
                            } catch (e: Exception) {
                                BackupOutcome.Failure("No se pudieron borrar los datos.")
                            }
                            busy = false
                        }
                    }) { Text("Borrar todo", color = MaterialTheme.colorScheme.error) }
                },
                dismissButton = { TextButton(onClick = { pending = Pending.None }) { Text("Cancelar") } }
            )
        }
    }

    outcome?.let { result ->
        AlertDialog(
            onDismissRequest = { outcome = null },
            title = { Text(if (result is BackupOutcome.Success) "Listo" else "No se pudo completar") },
            text = { Text(when (result) { is BackupOutcome.Success -> result.message; is BackupOutcome.Failure -> result.message }) },
            confirmButton = { TextButton(onClick = { outcome = null }) { Text("Aceptar") } }
        )
    }
}

@Composable
private fun SettingsCard(title: String, content: @Composable () -> Unit) {
    Card(Modifier.fillMaxWidth(), shape = RoundedCornerShape(19.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
        Column(Modifier.padding(17.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(title, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.SemiBold)
            content()
        }
    }
}

@Composable
private fun SwitchRow(title: String, subtitle: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(title, fontWeight = FontWeight.Medium)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Switch(checked = checked, onCheckedChange = onChange)
    }
}

@Composable
private fun TimeoutRow(seconds: Int, onSelect: (Int) -> Unit) {
    var open by remember { mutableStateOf(false) }
    fun label(s: Int) = when (s) { 0 -> "Al salir de la app"; 30 -> "30 segundos"; 60 -> "1 minuto"; 300 -> "5 minutos"; else -> "$s segundos" }
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Text("Bloquear después de", Modifier.weight(1f), fontWeight = FontWeight.Medium)
        TextButton(onClick = { open = true }) { Text(label(seconds)) }
        DropdownMenu(open, { open = false }) {
            com.kevvyh.hibi.security.LockPolicy.TIMEOUT_OPTIONS_SECONDS.forEach { option ->
                DropdownMenuItem(text = { Text(label(option)) }, onClick = { onSelect(option); open = false })
            }
        }
    }
}
