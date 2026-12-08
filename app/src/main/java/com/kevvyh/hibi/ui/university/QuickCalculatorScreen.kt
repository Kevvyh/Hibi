package com.kevvyh.hibi.ui.university

import com.kevvyh.hibi.util.toFiniteDoubleOrNull

import android.content.Context
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import java.util.Locale
import java.util.UUID

private data class CalculatorEntry(val id: String, val grade: String, val percent: String, val isExam: Boolean = false)

@Composable
fun QuickCalculatorScreen(contentPadding: PaddingValues, onBack: () -> Unit) {
    val context = LocalContext.current
    val preferences = remember { context.getSharedPreferences("hibi_quick_calculator", Context.MODE_PRIVATE) }
    var rows by remember { mutableStateOf(listOf(CalculatorEntry(UUID.randomUUID().toString(), "", ""))) }
    var isPinned by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        val saved = preferences.getString("rows", null)
        if (!saved.isNullOrBlank()) {
            val loaded = saved.split(";").mapNotNull { item ->
                val fields = item.split("|")
                if (fields.size == 3) CalculatorEntry(UUID.randomUUID().toString(), fields[0], fields[1], fields[2] == "1") else null
            }
            if (loaded.isNotEmpty()) rows = loaded
            isPinned = true
        }
    }
    val totalWeight = rows.sumOf { it.percent.toNumber() ?: 0.0 }
    val scored = rows.mapNotNull { row ->
        val grade = row.grade.toNumber()
        val percent = row.percent.toNumber()
        if (grade != null && percent != null && grade in 1.0..7.0 && percent > 0.0) grade to percent else null
    }
    val average = scored.sumOf { it.first * it.second }.takeIf { scored.isNotEmpty() }?.div(scored.sumOf { it.second })

    Scaffold(
        modifier = Modifier.fillMaxSize().padding(contentPadding),
        bottomBar = {
            Surface(color = MaterialTheme.colorScheme.surface, tonalElevation = 4.dp) {
                Column(Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 8.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Column {
                            Text("PROMEDIO", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text(average?.let { String.format(Locale.forLanguageTag("es-CL"), "%.2f", it) } ?: "—", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            Text("PONDERACIÓN TOTAL", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text(String.format(Locale.forLanguageTag("es-CL"), "%.1f%%", totalWeight), style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                        }
                    }
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(onClick = {
                            val value = rows.joinToString(";") { listOf(it.grade, it.percent, if (it.isExam) "1" else "0").joinToString("|") }
                            preferences.edit().putString("rows", value).apply()
                            isPinned = true
                        }, modifier = Modifier.weight(1f)) { Text(if (isPinned) "Fijado ✓" else "Guardar / fijar") }
                        TextButton(onClick = {
                            rows = listOf(CalculatorEntry(UUID.randomUUID().toString(), "", ""))
                            preferences.edit().remove("rows").apply()
                            isPinned = false
                        }) { Text("Limpiar") }
                    }
                }
            }
        }
    ) { innerPadding ->
        Column(Modifier.fillMaxSize().padding(innerPadding).padding(horizontal = 18.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Box(Modifier.fillMaxWidth().height(64.dp), contentAlignment = Alignment.Center) {
                IconButton(onClick = onBack, modifier = Modifier.align(Alignment.CenterStart)) { Icon(Icons.AutoMirrored.Outlined.ArrowBack, "Volver") }
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("Calculadora rápida", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.SemiBold, textAlign = androidx.compose.ui.text.style.TextAlign.Center)
                    Text("Prueba distintas notas y ponderaciones.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = androidx.compose.ui.text.style.TextAlign.Center)
                }
            }
            Row(Modifier.fillMaxWidth().padding(horizontal = 4.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                Text("Nota", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text("Ponderación (%)", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(Modifier.width(42.dp))
            }
            LazyColumn(Modifier.fillMaxWidth().weight(1f), contentPadding = PaddingValues(bottom = 10.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                itemsIndexed(rows, key = { _, row -> row.id }) { index, row ->
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        OutlinedTextField(
                            value = row.grade, onValueChange = { value -> rows = rows.toMutableList().also { it[index] = row.copy(grade = value) } },
                            label = { Text(if (row.isExam) "Examen" else "Nota") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            singleLine = true, modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = row.percent, onValueChange = { value -> rows = rows.toMutableList().also { it[index] = row.copy(percent = value) } },
                            label = { Text("%") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            singleLine = true, modifier = Modifier.weight(0.8f)
                        )
                        IconButton(onClick = {
                            rows = rows.toMutableList().also { it.removeAt(index) }
                            if (rows.isEmpty()) rows = listOf(CalculatorEntry(UUID.randomUUID().toString(), "", ""))
                            isPinned = false
                        }) { Icon(Icons.Outlined.DeleteOutline, "Quitar fila") }
                    }
                }
                item {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(onClick = { rows = rows + CalculatorEntry(UUID.randomUUID().toString(), "", "") }, modifier = Modifier.weight(1f)) {
                            Icon(Icons.Outlined.Add, null); Text(" Nueva nota")
                        }
                        OutlinedButton(onClick = { rows = rows + CalculatorEntry(UUID.randomUUID().toString(), "", "", true) }, modifier = Modifier.weight(1f)) {
                            Icon(Icons.Outlined.Add, null); Text(" Agregar examen")
                        }
                    }
                }
            }
        }
    }
}

private fun String.toNumber(): Double? = trim().replace(',', '.').toFiniteDoubleOrNull()
