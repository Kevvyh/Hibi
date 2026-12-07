package com.kevvyh.lifeos.ui.university

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.kevvyh.lifeos.data.university.AssessmentComponent
import com.kevvyh.lifeos.data.university.SubjectEntity
import com.kevvyh.lifeos.data.university.UniversityViewModel
import java.util.Locale
import java.util.UUID
import java.math.BigDecimal
import java.math.RoundingMode

private data class ComponentRow(val component: AssessmentComponent, val depth: Int)

@Composable
fun SubjectDetailScreen(
    subject: SubjectEntity,
    viewModel: UniversityViewModel,
    contentPadding: PaddingValues,
    onBack: () -> Unit
) {
    val components by remember(subject.id) { viewModel.observeComponents(subject.id) }.collectAsState(emptyList())
    var showEditor by remember { mutableStateOf(false) }
    var editorComponent by remember { mutableStateOf<AssessmentComponent?>(null) }
    var deleteTarget by remember { mutableStateOf<AssessmentComponent?>(null) }
    val hierarchy = remember(components) {
        val byParent = components.groupBy { it.parentId }
        buildList {
            fun append(parentId: String?, depth: Int) {
                byParent[parentId].orEmpty().forEach { component ->
                    add(ComponentRow(component, depth))
                    if (component.isGroup) append(component.id, depth + 1)
                }
            }
            append(null, 0)
        }
    }
    val average = remember(components) { weightedAverage(components, null) }

    Column(
        modifier = Modifier.fillMaxSize().padding(contentPadding).padding(horizontal = 18.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
            IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = "Volver a asignaturas") }
            Text("Mis asignaturas", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Text(subject.name, style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.SemiBold)
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(22.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh)
        ) {
            Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(9.dp)) {
                Text("PROMEDIO ACTUAL", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                Text(average?.let { formatGrade(it, subject) } ?: "—", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold, color = average?.let { gradeColor(it, subject) } ?: MaterialTheme.colorScheme.onSurfaceVariant)
                Text("Aprobación ${formatGrade(subject.passingGrade, subject)}  ·  Eximición ${formatGrade(subject.exemptionGrade, subject)}", style = MaterialTheme.typography.bodyMedium)
                val attendance = if (subject.attendanceRequiredPercent == null) "Sin mínimo de asistencia" else {
                    val current = subject.attendanceCurrentPercent?.let { " · actual ${percentLabel(it)}" } ?: " · actual pendiente"
                    "Mínimo ${percentLabel(subject.attendanceRequiredPercent)}$current"
                }
                Text(attendance, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Column {
                Text("Evaluaciones", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.SemiBold)
                Text("Las notas pendientes no se cuentan.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Button(onClick = { editorComponent = null; showEditor = true }) {
                Icon(Icons.Outlined.Add, contentDescription = null)
                Text(" Agregar")
            }
        }
        if (hierarchy.isEmpty()) {
            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                Text("Agrega una prueba o un grupo para organizar tus ponderaciones.", Modifier.padding(18.dp), color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxWidth().weight(1f),
                contentPadding = PaddingValues(bottom = 18.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(hierarchy, key = { it.component.id }) { row ->
                    ComponentLine(
                        row = row,
                        subject = subject,
                        displayedGrade = row.component.grade ?: if (row.component.isGroup) weightedAverage(components, row.component.id) else null,
                        onEdit = { editorComponent = row.component; showEditor = true },
                        onDelete = { deleteTarget = row.component }
                    )
                }
            }
        }
    }

    if (showEditor) {
        ComponentEditorDialog(
            current = editorComponent,
            groups = components.filter { it.isGroup && it.id != editorComponent?.id },
            existing = components,
            subject = subject,
            onDismiss = { showEditor = false },
            onSave = { viewModel.saveComponent(it); showEditor = false }
        )
    }
    deleteTarget?.let { component ->
        AlertDialog(
            onDismissRequest = { deleteTarget = null },
            title = { Text("Eliminar evaluación") },
            text = { Text("Se eliminará ${component.name} y su contenido.") },
            confirmButton = { TextButton(onClick = { viewModel.deleteComponent(component.id); deleteTarget = null }) { Text("Eliminar") } },
            dismissButton = { TextButton(onClick = { deleteTarget = null }) { Text("Cancelar") } }
        )
    }
}

@Composable
private fun ComponentLine(row: ComponentRow, subject: SubjectEntity, displayedGrade: Double?, onEdit: () -> Unit, onDelete: () -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth().padding(start = (row.depth * 14).dp),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Row(Modifier.fillMaxWidth().padding(start = 14.dp, top = 9.dp, end = 6.dp, bottom = 9.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f).clickable(onClick = onEdit).padding(vertical = 4.dp)) {
                Text(row.component.name, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Medium)
                Text("${if (row.component.isGroup) "Grupo" else "Ponderación"} · ${percentLabel(row.component.weightPercent)}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Text(displayedGrade?.let { formatGrade(it, subject) } ?: "—", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.SemiBold, color = displayedGrade?.let { gradeColor(it, subject) } ?: MaterialTheme.colorScheme.onSurfaceVariant)
            Spacer(Modifier.width(2.dp))
            IconButton(onClick = onEdit) { Icon(Icons.Outlined.Edit, contentDescription = "Editar ${row.component.name}") }
            IconButton(onClick = onDelete) { Icon(Icons.Outlined.DeleteOutline, contentDescription = "Eliminar ${row.component.name}") }
        }
    }
}

@Composable
private fun ComponentEditorDialog(
    current: AssessmentComponent?, groups: List<AssessmentComponent>, existing: List<AssessmentComponent>, subject: SubjectEntity,
    onDismiss: () -> Unit, onSave: (AssessmentComponent) -> Unit
) {
    var name by remember(current?.id) { mutableStateOf(current?.name.orEmpty()) }
    var weight by remember(current?.id) { mutableStateOf(current?.weightPercent?.toString().orEmpty()) }
    var isGroup by remember(current?.id) { mutableStateOf(current?.isGroup ?: false) }
    var parentId by remember(current?.id) { mutableStateOf(current?.parentId) }
    var grade by remember(current?.id) { mutableStateOf(current?.grade?.toString().orEmpty()) }
    var parentMenu by remember { mutableStateOf(false) }
    val weightValue = decimal(weight)
    val gradeValue = if (grade.isBlank()) null else decimal(grade)
    val siblingWeight = existing.filter { it.parentId == parentId && it.id != current?.id }.sumOf { it.weightPercent }
    val valid = name.isNotBlank() && weightValue != null && weightValue in 0.0..100.0 && siblingWeight + (weightValue ?: 0.0) <= 100.0001 &&
        (grade.isBlank() || gradeValue?.let { it in 1.0..7.0 } == true) && (parentId == null || groups.any { it.id == parentId })
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (current == null) "Nueva evaluación" else "Editar evaluación") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(name, { name = it }, label = { Text("Nombre o número de prueba") }, singleLine = true)
                OutlinedTextField(weight, { weight = it }, label = { Text("Porcentaje") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), singleLine = true)
                Row(verticalAlignment = Alignment.CenterVertically) {
                    TextButton(onClick = { isGroup = false }) { Text(if (!isGroup) "● Directa" else "Directa") }
                    TextButton(onClick = { isGroup = true }) { Text(if (isGroup) "● Grupo" else "Grupo") }
                }
                if (groups.isNotEmpty()) {
                    TextButton(onClick = { parentMenu = true }) { Text("Dentro de: ${groups.firstOrNull { it.id == parentId }?.name ?: "Asignatura"}") }
                    DropdownMenu(expanded = parentMenu, onDismissRequest = { parentMenu = false }) {
                        DropdownMenuItem(text = { Text("Asignatura") }, onClick = { parentId = null; parentMenu = false })
                        groups.filter { current == null || !isDescendant(it.id, current.id, existing) }.forEach { group ->
                            DropdownMenuItem(text = { Text(group.name) }, onClick = { parentId = group.id; parentMenu = false })
                        }
                    }
                }
                if (!isGroup) {
                    OutlinedTextField(grade, { grade = it }, label = { Text("Nota (opcional)") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), singleLine = true)
                }
                Text("Puedes guardar la evaluación antes de tener la nota. Las ponderaciones hermanas no pueden superar el 100%.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        },
        confirmButton = {
            TextButton(enabled = valid, onClick = {
                val componentId = current?.id ?: UUID.randomUUID().toString()
                onSave(AssessmentComponent(componentId, subject.id, parentId, name.trim(), weightValue!!, isGroup, if (isGroup) null else gradeValue, current?.createdAtMillis ?: System.currentTimeMillis()))
            }) { Text("Guardar") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancelar") } }
    )
}

private fun weightedAverage(components: List<AssessmentComponent>, parentId: String?): Double? {
    val grades = components.asSequence().filter { it.parentId == parentId }.mapNotNull { component ->
        val grade = if (component.isGroup) weightedAverage(components, component.id) else component.grade
        grade?.let { component.weightPercent to it }
    }.toList()
    val totalWeight = grades.sumOf { it.first }
    if (totalWeight <= 0.0) return null
    return grades.sumOf { (weight, grade) -> weight * grade } / totalWeight
}

private fun isDescendant(candidateId: String, ancestorId: String, components: List<AssessmentComponent>): Boolean {
    val byId = components.associateBy { it.id }
    var cursor = byId[candidateId]?.parentId
    while (cursor != null) {
        if (cursor == ancestorId) return true
        cursor = byId[cursor]?.parentId
    }
    return false
}

private fun decimal(value: String): Double? = value.trim().replace(',', '.').toDoubleOrNull()
private fun formatGrade(value: Double, subject: SubjectEntity): String {
    val rounded = roundedGrade(value, subject)
    return String.format(Locale.forLanguageTag("es-CL"), "%." + subject.decimalPlaces + "f", rounded.toDouble())
}
private fun roundedGrade(value: Double, subject: SubjectEntity): BigDecimal {
    val mode = when (subject.roundingMode) {
        "HALF_EVEN" -> RoundingMode.HALF_EVEN
        "DOWN" -> RoundingMode.DOWN
        else -> RoundingMode.HALF_UP
    }
    return BigDecimal.valueOf(value).setScale(subject.decimalPlaces, mode)
}
private fun percentLabel(value: Double): String = String.format(Locale.forLanguageTag("es-CL"), "%.1f%%", value)
private fun gradeColor(value: Double, subject: SubjectEntity): Color = if (roundedGrade(value, subject).toDouble() <= 3.9) Color(0xFFFF6B6B) else Color(0xFF71D69A)
