package com.kevvyh.hibi.ui.security

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp

/** No compone nada de los módulos: mientras está bloqueada, ningún dato llega a la pantalla. */
@Composable
fun LockScreen(available: Boolean, message: String?, onUnlock: () -> Unit, onDisableLock: () -> Unit) {
    Column(
        Modifier.fillMaxSize().systemBarsPadding().padding(32.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp, Alignment.CenterVertically),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Icon(Icons.Outlined.Lock, null, Modifier.size(44.dp), tint = MaterialTheme.colorScheme.primary)
        Text("Hibi está bloqueada", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Medium)
        if (available) {
            Text("Confirma que eres tú para ver tus datos.", color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.Center)
            message?.let { Text(it, color = MaterialTheme.colorScheme.error, textAlign = TextAlign.Center) }
            Button(onClick = onUnlock) { Text("Desbloquear") }
        } else {
            Text(
                "Este teléfono ya no tiene huella, rostro ni bloqueo de pantalla configurado, así que no se puede verificar tu identidad.",
                color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.Center
            )
            Button(onClick = onDisableLock) { Text("Desactivar el bloqueo de Hibi") }
        }
    }
}

@Composable
fun DatabaseErrorScreen(message: String, keyLost: Boolean, onRetry: () -> Unit, onReset: () -> Unit) {
    var confirm by remember { mutableStateOf(false) }
    Column(
        Modifier.fillMaxSize().systemBarsPadding().padding(32.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp, Alignment.CenterVertically),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Icon(Icons.Outlined.ErrorOutline, null, Modifier.size(44.dp), tint = MaterialTheme.colorScheme.error)
        Text("No se pudo abrir tu información", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Medium, textAlign = TextAlign.Center)
        Text(message, color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.Center)
        if (keyLost) {
            Text(
                "Esto puede pasar si se restauró el teléfono desde una copia o cambió su seguridad. Los datos cifrados no se pueden leer sin su clave: si tienes un respaldo, empieza de cero y restáuralo desde Ajustes.",
                style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.Center
            )
        }
        Button(onClick = onRetry) { Text("Reintentar") }
        if (keyLost) OutlinedButton(onClick = { confirm = true }) { Text("Empezar de cero") }
    }
    if (confirm) AlertDialog(
        onDismissRequest = { confirm = false },
        title = { Text("¿Empezar de cero?") },
        text = { Text("Se eliminarán para siempre los datos cifrados que quedaron en este teléfono. Esta acción no se puede deshacer.") },
        confirmButton = { TextButton(onClick = { confirm = false; onReset() }) { Text("Eliminar y empezar", color = MaterialTheme.colorScheme.error) } },
        dismissButton = { TextButton(onClick = { confirm = false }) { Text("Cancelar") } }
    )
}
