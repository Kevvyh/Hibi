package com.kevvyh.lifeos.ui.university

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.animation.core.tween
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Assessment
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.School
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.DialogProperties
import com.kevvyh.lifeos.data.university.SubjectEntity
import com.kevvyh.lifeos.data.university.UniversityViewModel
import java.util.UUID

private val roundingOptions = listOf(
    "HALF_UP" to "Redondeo normal",
    "HALF_EVEN" to "Redondeo al par",
    "DOWN" to "Truncar decimales"
)

@Composable
fun UniversityScreen(viewModel: UniversityViewModel, contentPadding: PaddingValues) {
    val subjects by viewModel.subjects.collectAsState()
    var editorSubject by remember { mutableStateOf<SubjectEntity?>(null) }
    var showEditor by remember { mutableStateOf(false) }
    var deleteCandidate by remember { mutableStateOf<SubjectEntity?>(null) }
    var selectedSubject by remember { mutableStateOf<SubjectEntity?>(null) }

    AnimatedContent(
        targetState = selectedSubject,
        transitionSpec = {
            if (targetState == null) {
                (fadeIn(tween(220)) + slideInHorizontally(tween(250)) { -it / 18 }) togetherWith
                    (fadeOut(tween(150)) + slideOutHorizontally(tween(210)) { it / 14 })
            } else {
                (fadeIn(tween(230)) + slideInHorizontally(tween(260)) { it / 14 }) togetherWith
                    (fadeOut(tween(160)) + slideOutHorizontally(tween(210)) { -it / 18 })
            }
        },
        label = "university-subject-navigation"
    ) { visibleSubject ->
        if (visibleSubject == null) {
            Column(
                modifier = Modifier.fillMaxSize().padding(contentPadding).padding(horizontal = 22.dp, vertical = 24.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Text("Universidad", style = MaterialTheme.typography.headlineLarge, fontWeight = FontWeight.Medium)
                Text("Cada ramo conserva sus propias reglas.", color = MaterialTheme.colorScheme.onSurfaceVariant)
                Button(onClick = { editorSubject = null; showEditor = true }) {
                    Icon(Icons.Outlined.School, contentDescription = null)
                    Spacer(Modifier.padding(horizontal = 4.dp))
                    Text("Nueva asignatura")
                }
                if (subjects.isEmpty()) {
                    EmptyUniversityState()
                } else {
                    LazyColumn(
                        modifier = Modifier.fillMaxWidth().weight(1f),
                        contentPadding = PaddingValues(bottom = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        items(subjects, key = { it.id }) { subject ->
                            SubjectCard(
                                subject = subject,
                                onEdit = { editorSubject = subject; showEditor = true },
                                onDelete = { deleteCandidate = subject },
                                onOpen = { selectedSubject = subject }
                            )
                        }
                    }
                }
            }
        } else {
            SubjectDetailScreen(visibleSubject, viewModel, contentPadding) { selectedSubject = null }
        }
    }

    if (showEditor) {
        SubjectEditorDialog(
            subject = editorSubject,
            onDismiss = { showEditor = false },
            onSave = { viewModel.saveSubject(it); selectedSubject = it; showEditor = false }
        )
    }
    deleteCandidate?.let { subject ->
        AlertDialog(
            onDismissRequest = { deleteCandidate = null },
            title = { Text("Eliminar asignatura") },
            text = { Text("Se eliminará ${subject.name} de este dispositivo.") },
            confirmButton = {
                TextButton(onClick = { viewModel.deleteSubject(subject); deleteCandidate = null }) { Text("Eliminar") }
            },
            dismissButton = { TextButton(onClick = { deleteCandidate = null }) { Text("Cancelar") } }
        )
    }
}

@Composable
private fun EmptyUniversityState() {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("Tu espacio académico", fontWeight = FontWeight.SemiBold)
            Text(
                "Agrega una asignatura para definir aprobación, eximición y asistencia según sus reglas.",
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun SubjectCard(subject: SubjectEntity, onEdit: () -> Unit, onDelete: () -> Unit, onOpen: () -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(Modifier.fillMaxWidth().padding(start = 16.dp, top = 14.dp, end = 8.dp, bottom = 14.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(subject.name, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                    if (subject.semesterLabel.isNotBlank()) {
                        Text(subject.semesterLabel, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
                IconButton(onClick = onEdit) { Icon(Icons.Outlined.Edit, contentDescription = "Editar ${subject.name}") }
                IconButton(onClick = onOpen) { Icon(Icons.Outlined.Assessment, contentDescription = "Abrir ${subject.name}") }
                IconButton(onClick = onDelete) { Icon(Icons.Outlined.DeleteOutline, contentDescription = "Eliminar ${subject.name}") }
            }
            Spacer(Modifier.height(8.dp))
        }
    }
}

@Composable
private fun SubjectEditorDialog(
    subject: SubjectEntity?,
    onDismiss: () -> Unit,
    onSave: (SubjectEntity) -> Unit
) {
    var name by remember(subject?.id) { mutableStateOf(subject?.name.orEmpty()) }
    var semester by remember(subject?.id) { mutableStateOf(subject?.semesterLabel.orEmpty()) }
    var passing by remember(subject?.id) { mutableStateOf(subject?.passingGrade?.toString().orEmpty()) }
    var exemption by remember(subject?.id) { mutableStateOf(subject?.exemptionGrade?.toString().orEmpty()) }
    var attendanceRequired by remember(subject?.id) { mutableStateOf(subject?.attendanceRequiredPercent?.toString().orEmpty()) }
    var attendanceCurrent by remember(subject?.id) { mutableStateOf(subject?.attendanceCurrentPercent?.toString().orEmpty()) }
    var decimals by remember(subject?.id) { mutableStateOf((subject?.decimalPlaces ?: 1).toString()) }
    var roundingMode by remember(subject?.id) { mutableStateOf(subject?.roundingMode ?: "HALF_UP") }
    var roundingExpanded by remember { mutableStateOf(false) }

    val passingValue = parseDecimal(passing)
    val exemptionValue = parseDecimal(exemption)
    val requiredValue = parseOptionalDecimal(attendanceRequired)
    val currentValue = parseOptionalDecimal(attendanceCurrent)
    val decimalPlaces = decimals.toIntOrNull()
    val valid = name.isNotBlank() &&
        (passingValue?.let { it in 1.0..7.0 } == true) &&
        (exemptionValue?.let { it in 1.0..7.0 } == true) &&
        (attendanceRequired.isBlank() || requiredValue?.let { it in 0.0..100.0 } == true) &&
        (attendanceCurrent.isBlank() || currentValue?.let { it in 0.0..100.0 } == true) &&
        (decimalPlaces?.let { it in 0..2 } == true)

    AlertDialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = true),
        title = { Text(if (subject == null) "Nueva asignatura" else "Editar asignatura") },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth().heightIn(max = 540.dp).verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(name, { name = it }, label = { Text("Nombre *") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(semester, { semester = it }, label = { Text("Semestre o período") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(
                    passing, { passing = it }, label = { Text("Nota mínima de aprobación *") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), singleLine = true, modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    exemption, { exemption = it }, label = { Text("Nota de eximición *") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), singleLine = true, modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    attendanceRequired, { attendanceRequired = it }, label = { Text("Asistencia mínima % (opcional)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), singleLine = true, modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    attendanceCurrent, { attendanceCurrent = it }, label = { Text("Asistencia actual % (manual)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), singleLine = true, modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    decimals, { decimals = it }, label = { Text("Decimales para mostrar (0–2)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), singleLine = true, modifier = Modifier.fillMaxWidth()
                )
                Column {
                    Text("Redondeo", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    TextButton(onClick = { roundingExpanded = true }) {
                        Text(roundingOptions.firstOrNull { it.first == roundingMode }?.second ?: "Redondeo normal")
                    }
                    DropdownMenu(expanded = roundingExpanded, onDismissRequest = { roundingExpanded = false }) {
                        roundingOptions.forEach { (value, label) ->
                            DropdownMenuItem(
                                text = { Text(label) },
                                onClick = { roundingMode = value; roundingExpanded = false }
                            )
                        }
                    }
                }
                Text("* Obligatorio. Las notas deben estar entre 1,0 y 7,0.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        },
        confirmButton = {
            TextButton(
                enabled = valid,
                onClick = {
                    onSave(
                        SubjectEntity(
                            id = subject?.id ?: UUID.randomUUID().toString(),
                            name = name.trim(),
                            semesterLabel = semester.trim(),
                            passingGrade = passingValue!!,
                            exemptionGrade = exemptionValue!!,
                            attendanceRequiredPercent = requiredValue,
                            attendanceCurrentPercent = currentValue,
                            decimalPlaces = decimalPlaces!!,
                            roundingMode = roundingMode,
                            createdAtMillis = subject?.createdAtMillis ?: System.currentTimeMillis()
                        )
                    )
                }
            ) { Text("Guardar") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancelar") } }
    )
}

private fun parseDecimal(text: String): Double? = text.trim().replace(',', '.').toDoubleOrNull()

private fun parseOptionalDecimal(text: String): Double? = if (text.isBlank()) null else parseDecimal(text)


