package com.kevvyh.hibi.ui.university

import com.kevvyh.hibi.util.toFiniteDoubleOrNull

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
import androidx.compose.material.icons.outlined.Calculate
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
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
import com.kevvyh.hibi.data.university.AssessmentComponent
import com.kevvyh.hibi.data.university.SubjectEntity
import com.kevvyh.hibi.data.university.UniversityViewModel
import java.math.BigDecimal
import java.math.RoundingMode
import java.util.Locale
import java.util.UUID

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
    var showCalculator by remember { mutableStateOf(false) }
    val regularComponents = components.filterNot { it.isApprovalExam }
    val approvalExam = components.firstOrNull { it.isApprovalExam }
    val previousAverage = remember(components) { weightedAverage(regularComponents) }
    val finalGrade = if (approvalExam?.grade != null && previousAverage != null) {
        previousAverage * (100.0 - approvalExam.weightPercent) / 100.0 + approvalExam.grade * approvalExam.weightPercent / 100.0
    } else null

    Column(
        modifier = Modifier.fillMaxSize().padding(contentPadding).padding(horizontal = 18.dp),
        verticalArrangement = Arrangement.spacedBy(11.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
            IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = "Volver a asignaturas") }
            Column {
                Text("Mis asignaturas", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
                if (subject.semesterLabel.isNotBlank()) Text(subject.semesterLabel, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        Text(subject.name, style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.SemiBold)
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(22.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh)
        ) {
            Column(Modifier.padding(horizontal = 18.dp, vertical = 16.dp), verticalArrangement = Arrangement.spacedBy(9.dp)) {
                Text(if (finalGrade == null) "PROMEDIO PREVIO" else "NOTA FINAL CON EXAMEN", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                Text(
                    (finalGrade ?: previousAverage)?.let { formatGrade(it, subject) } ?: "—",
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.Bold,
                    color = (finalGrade ?: previousAverage)?.let { gradeColor(it, subject) } ?: MaterialTheme.colorScheme.onSurfaceVariant
                )
                if (finalGrade != null && approvalExam != null && previousAverage != null) {
                    Text(
                        "${formatGrade(previousAverage, subject)} × ${percentLabel(100.0 - approvalExam.weightPercent)}  +  ${formatGrade(approvalExam.grade!!, subject)} × ${percentLabel(approvalExam.weightPercent)}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Text("Aprobación ${formatGrade(subject.passingGrade, subject)}  ·  Eximición ${formatGrade(subject.exemptionGrade, subject)}", style = MaterialTheme.typography.bodyMedium)
                val attendance = if (subject.attendanceRequiredPercent == null) "Sin mínimo de asistencia" else {
                    val current = subject.attendanceCurrentPercent?.let { " · actual ${percentLabel(it)}" } ?: " · actual pendiente"
                    "Asistencia mínima ${percentLabel(subject.attendanceRequiredPercent)}$current"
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
        TextButton(onClick = { showCalculator = true }) {
            Icon(Icons.Outlined.Calculate, contentDescription = null)
            Text("  Calcular nota para eximirse")
        }
        if (components.isEmpty()) {
            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                Text("Agrega una evaluación directa y su ponderación. La nota puede quedar pendiente.", Modifier.padding(18.dp), color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxWidth().weight(1f),
                contentPadding = PaddingValues(bottom = 18.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(components, key = { it.id }) { component ->
                    ComponentLine(
                        component = component,
                        subject = subject,
                        onEdit = { editorComponent = component; showEditor = true },
                        onDelete = { deleteTarget = component }
                    )
                }
            }
        }
    }

    if (showEditor) {
        ComponentEditorDialog(
            current = editorComponent,
            existing = components,
            subject = subject,
            onDismiss = { showEditor = false },
            onSave = { viewModel.saveComponent(it); showEditor = false }
        )
    }
    if (showCalculator) {
        ExemptionCalculatorDialog(subject, regularComponents, onDismiss = { showCalculator = false })
    }
    deleteTarget?.let { component ->
        AlertDialog(
            onDismissRequest = { deleteTarget = null },
            title = { Text("Eliminar evaluación") },
            text = { Text("Se eliminará ${component.name} y su nota actual.") },
            confirmButton = { TextButton(onClick = { viewModel.deleteComponent(component); deleteTarget = null }) { Text("Eliminar") } },
            dismissButton = { TextButton(onClick = { deleteTarget = null }) { Text("Cancelar") } }
        )
    }
}

@Composable
private fun ComponentLine(component: AssessmentComponent, subject: SubjectEntity, onEdit: () -> Unit, onDelete: () -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Row(Modifier.fillMaxWidth().padding(start = 14.dp, top = 8.dp, end = 5.dp, bottom = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f).clickable(onClick = onEdit).padding(vertical = 4.dp)) {
                Text(component.name, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Medium)
                Text("${if (component.isApprovalExam) "Examen de aprobación" else "Ponderación"} · ${percentLabel(component.weightPercent)}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Text(component.grade?.let { formatGrade(it, subject) } ?: "—", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.SemiBold, color = component.grade?.let { gradeColor(it, subject) } ?: MaterialTheme.colorScheme.onSurfaceVariant)
            Spacer(Modifier.width(2.dp))
            IconButton(onClick = onEdit) { Icon(Icons.Outlined.Edit, contentDescription = "Editar ${component.name}") }
            IconButton(onClick = onDelete) { Icon(Icons.Outlined.DeleteOutline, contentDescription = "Eliminar ${component.name}") }
        }
    }
}

@Composable
private fun ComponentEditorDialog(
    current: AssessmentComponent?, existing: List<AssessmentComponent>, subject: SubjectEntity,
    onDismiss: () -> Unit, onSave: (AssessmentComponent) -> Unit
) {
    var name by remember(current?.id) { mutableStateOf(current?.name.orEmpty()) }
    var weight by remember(current?.id) { mutableStateOf(current?.weightPercent?.toString().orEmpty()) }
    var isApprovalExam by remember(current?.id) { mutableStateOf(current?.isApprovalExam ?: false) }
    var grade by remember(current?.id) { mutableStateOf(current?.grade?.toString().orEmpty()) }
    val weightValue = decimal(weight)
    val gradeValue = if (grade.isBlank()) null else decimal(grade)
    val siblingWeight = existing.filter { !it.isApprovalExam && it.id != current?.id }.sumOf { it.weightPercent }
    val alreadyHasExam = existing.any { it.isApprovalExam && it.id != current?.id }
    val valid = name.isNotBlank() && weightValue != null && weightValue in 0.0..100.0 &&
        (isApprovalExam || siblingWeight + weightValue <= 100.0001) && (isApprovalExam.not() || !alreadyHasExam) &&
        (grade.isBlank() || gradeValue?.let { it in 1.0..7.0 } == true)
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (current == null) "Nueva evaluación" else "Editar evaluación") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(name, { name = it }, label = { Text("Nombre o número de prueba") }, singleLine = true)
                Row(verticalAlignment = Alignment.CenterVertically) {
                    TextButton(onClick = { isApprovalExam = false }) { Text(if (!isApprovalExam) "● Evaluación" else "Evaluación") }
                    TextButton(enabled = !alreadyHasExam || current?.isApprovalExam == true, onClick = { isApprovalExam = true }) { Text(if (isApprovalExam) "● Examen de aprobación" else "Examen") }
                }
                OutlinedTextField(weight, { weight = it }, label = { Text("Porcentaje") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), singleLine = true)
                OutlinedTextField(grade, { grade = it }, label = { Text("Nota (opcional)") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), singleLine = true)
                Text(
                    if (isApprovalExam) "La nota final combina el promedio previo con este examen según su ponderación." else "Puedes guardar la evaluación antes de tener la nota.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                if (isApprovalExam && alreadyHasExam) Text("Esta asignatura ya tiene un examen de aprobación.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
                if (!isApprovalExam && siblingWeight + (weightValue ?: 0.0) > 100.0001) Text("Las evaluaciones no pueden superar el 100%.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
            }
        },
        confirmButton = {
            TextButton(enabled = valid, onClick = {
                onSave(AssessmentComponent(current?.id ?: UUID.randomUUID().toString(), subject.id, name.trim(), weightValue!!, gradeValue, isApprovalExam, current?.createdAtMillis ?: System.currentTimeMillis()))
            }) { Text("Guardar") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancelar") } }
    )
}

@Composable
private fun ExemptionCalculatorDialog(subject: SubjectEntity, components: List<AssessmentComponent>, onDismiss: () -> Unit) {
    val scored = components.filter { it.grade != null }
    val weightedPoints = scored.sumOf { it.grade!! * it.weightPercent }
    val remainingWeight = 100.0 - scored.sumOf { it.weightPercent }
    val needed = if (remainingWeight > 0.0) (subject.exemptionGrade * 100.0 - weightedPoints) / remainingWeight else null
    val average = weightedAverage(components)
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Nota para eximirse") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(9.dp)) {
                Text("Meta: ${formatGrade(subject.exemptionGrade, subject)}. Se calcula considerando el porcentaje aún sin nota.", color = MaterialTheme.colorScheme.onSurfaceVariant)
                when {
                    average != null && remainingWeight <= 0.0 -> Text("El 100% de las evaluaciones ya tiene nota. Tu promedio previo es ${formatGrade(average, subject)}.")
                    needed != null && needed > 7.0 -> Text("Con el porcentaje pendiente, la eximición ya no es alcanzable.")
                    needed != null && needed <= 1.0 -> Text("Ya alcanzaste la nota necesaria para eximirse.")
                    needed != null -> Text("Necesitas promediar", color = MaterialTheme.colorScheme.onSurfaceVariant)
                    else -> Text("Agrega evaluaciones para calcular la nota necesaria.")
                }
                if (needed != null && remainingWeight > 0.0 && needed in 1.0..7.0) {
                    Text(formatGrade(needed, subject), style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold, color = gradeColor(needed, subject))
                    Text("en el ${percentLabel(remainingWeight)} pendiente", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text("Listo") } }
    )
}

private fun weightedAverage(components: List<AssessmentComponent>): Double? {
    val scored = components.filter { it.grade != null && it.weightPercent > 0.0 }
    val totalWeight = scored.sumOf { it.weightPercent }
    if (totalWeight <= 0.0) return null
    return scored.sumOf { it.grade!! * it.weightPercent } / totalWeight
}

private fun decimal(value: String): Double? = value.trim().replace(',', '.').toFiniteDoubleOrNull()
private fun formatGrade(value: Double, subject: SubjectEntity): String = String.format(Locale.forLanguageTag("es-CL"), "%." + subject.decimalPlaces + "f", roundedGrade(value, subject).toDouble())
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
