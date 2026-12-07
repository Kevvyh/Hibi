package com.kevvyh.lifeos.ui.university

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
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
import androidx.compose.material3.RadioButton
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
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.DialogProperties
import com.kevvyh.lifeos.data.university.AssessmentComponent
import com.kevvyh.lifeos.data.university.GradeAttempt
import com.kevvyh.lifeos.data.university.SubjectEntity
import com.kevvyh.lifeos.data.university.UniversityViewModel
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID

private data class ComponentRow(val component: AssessmentComponent, val depth: Int)

@Composable
fun EvaluationManagerDialog(subject: SubjectEntity, viewModel: UniversityViewModel, onDismiss: () -> Unit) {
    val components by remember(subject.id) { viewModel.observeComponents(subject.id) }.collectAsState(emptyList())
    val componentIds = remember(components) { components.map { it.id } }
    val attempts by remember(componentIds) { viewModel.observeAttempts(componentIds) }.collectAsState(emptyList())
    var editingComponent by remember { mutableStateOf<AssessmentComponent?>(null) }
    var creatingComponent by remember { mutableStateOf(false) }
    var gradeTarget by remember { mutableStateOf<AssessmentComponent?>(null) }
    var editingAttempt by remember { mutableStateOf<GradeAttempt?>(null) }
    var deletingComponent by remember { mutableStateOf<AssessmentComponent?>(null) }
    val hierarchy = remember(components) {
        val byParent = components.groupBy { it.parentId }
        buildList {
            fun addChildren(parent: String?, depth: Int) {
                byParent[parent].orEmpty().forEach { component ->
                    add(ComponentRow(component, depth))
                    if (component.isGroup) addChildren(component.id, depth + 1)
                }
            }
            addChildren(null, 0)
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
        title = { Text(subject.name, fontWeight = FontWeight.SemiBold) },
        text = {
            Column(Modifier.fillMaxWidth().heightIn(max = 610.dp)) {
                Text("Evaluaciones · cada porcentaje se aplica dentro de su grupo.", color = MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(Modifier.padding(vertical = 4.dp))
                Button(onClick = { editingComponent = null; creatingComponent = true }) {
                    Icon(Icons.Outlined.Add, contentDescription = null)
                    Text(" Nueva evaluación o grupo")
                }
                if (hierarchy.isEmpty()) {
                    Text("Aún no hay evaluaciones. Puedes agregar notas directas o crear un grupo, como Controles.", modifier = Modifier.padding(top = 10.dp), color = MaterialTheme.colorScheme.onSurfaceVariant)
                } else {
                    LazyColumn(contentPadding = PaddingValues(top = 8.dp, bottom = 8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(hierarchy, key = { it.component.id }) { row ->
                            val component = row.component
                            val componentAttempts = attempts.filter { it.componentId == component.id }.sortedByDescending { it.recordedAtMillis }
                            ComponentCard(
                                row = row,
                                attempts = componentAttempts,
                                onAddGrade = { gradeTarget = component; editingAttempt = null },
                                onEdit = { editingComponent = component; creatingComponent = true },
                                onDelete = { deletingComponent = component },
                                onEditAttempt = { gradeTarget = component; editingAttempt = it },
                                onDeleteAttempt = viewModel::deleteAttempt,
                                onSelectAttempt = { viewModel.saveAttempt(it.copy(selectedAsCurrent = true)) }
                            )
                        }
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text("Listo") } }
    )

    if (creatingComponent) {
        ComponentEditorDialog(
            current = editingComponent,
            groups = components.filter { it.isGroup && it.id != editingComponent?.id },
            existing = components,
            subject = subject,
            onDismiss = { creatingComponent = false },
            onSave = { viewModel.saveComponent(it); creatingComponent = false }
        )
    }
    gradeTarget?.let { component ->
        AttemptEditorDialog(
            component = component,
            current = editingAttempt,
            makeCurrentByDefault = attempts.none { it.componentId == component.id && it.selectedAsCurrent },
            onDismiss = { gradeTarget = null; editingAttempt = null },
            onSave = { viewModel.saveAttempt(it); gradeTarget = null; editingAttempt = null }
        )
    }
    deletingComponent?.let { component ->
        AlertDialog(
            onDismissRequest = { deletingComponent = null },
            title = { Text("Eliminar componente") },
            text = { Text("Se eliminará ${component.name}, sus componentes y sus intentos de nota.") },
            confirmButton = {
                TextButton(onClick = { viewModel.deleteComponent(component.id); deletingComponent = null }) { Text("Eliminar") }
            },
            dismissButton = { TextButton(onClick = { deletingComponent = null }) { Text("Cancelar") } }
        )
    }
}

@Composable
private fun ComponentCard(
    row: ComponentRow,
    attempts: List<GradeAttempt>,
    onAddGrade: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    onEditAttempt: (GradeAttempt) -> Unit,
    onDeleteAttempt: (GradeAttempt) -> Unit,
    onSelectAttempt: (GradeAttempt) -> Unit
) {
    val component = row.component
    Card(
        modifier = Modifier.fillMaxWidth().padding(start = (row.depth * 12).dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(component.name, fontWeight = FontWeight.SemiBold)
                    Text("${if (component.isGroup) "Grupo" else "Evaluación directa"} · ${fmt(component.weightPercent)}%", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                if (!component.isGroup) {
                    IconButton(onClick = onAddGrade) { Icon(Icons.Outlined.Add, contentDescription = "Agregar intento") }
                }
                IconButton(onClick = onEdit) { Icon(Icons.Outlined.Edit, contentDescription = "Editar ${component.name}") }
                IconButton(onClick = onDelete) { Icon(Icons.Outlined.DeleteOutline, contentDescription = "Eliminar ${component.name}") }
            }
            if (!component.isGroup && attempts.isEmpty()) {
                Text("Sin nota registrada", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            if (!component.isGroup) attempts.forEach { attempt ->
                Row(verticalAlignment = Alignment.CenterVertically) {
                    RadioButton(selected = attempt.selectedAsCurrent, onClick = { onSelectAttempt(attempt.copy(selectedAsCurrent = true)) })
                    Column(Modifier.weight(1f)) {
                        Text("${fmt(attempt.grade)}${if (attempt.selectedAsCurrent) " · cuenta" else ""}", fontWeight = if (attempt.selectedAsCurrent) FontWeight.SemiBold else FontWeight.Normal)
                        Text(dateText(attempt.recordedAtMillis) + if (attempt.note.isBlank()) "" else " · ${attempt.note}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    IconButton(onClick = { onEditAttempt(attempt) }) { Icon(Icons.Outlined.Edit, contentDescription = "Corregir nota") }
                    IconButton(onClick = { onDeleteAttempt(attempt) }) { Icon(Icons.Outlined.DeleteOutline, contentDescription = "Borrar intento") }
                }
            }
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
    var parentMenu by remember { mutableStateOf(false) }
    val weightValue = decimal(weight)
    val siblingWeight = existing.filter { it.parentId == parentId && it.id != current?.id }.sumOf { it.weightPercent }
    val valid = name.isNotBlank() && weightValue != null && weightValue in 0.0..100.0 && siblingWeight + (weightValue ?: 0.0) <= 100.0001 && (parentId == null || groups.any { it.id == parentId })
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (current == null) "Nuevo componente" else "Editar componente") },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(name, { name = it }, label = { Text("Nombre") }, singleLine = true)
                OutlinedTextField(weight, { weight = it }, label = { Text("Porcentaje dentro del grupo") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), singleLine = true)
                Row(verticalAlignment = Alignment.CenterVertically) {
                    RadioButton(selected = !isGroup, onClick = { isGroup = false }); Text("Directa")
                    RadioButton(selected = isGroup, onClick = { isGroup = true }); Text("Grupo")
                }
                TextButton(onClick = { parentMenu = true }) { Text("Dentro de: ${groups.firstOrNull { it.id == parentId }?.name ?: "Asignatura"}") }
                DropdownMenu(expanded = parentMenu, onDismissRequest = { parentMenu = false }) {
                    DropdownMenuItem(text = { Text("Asignatura") }, onClick = { parentId = null; parentMenu = false })
                    groups.filter { group -> current == null || !isDescendant(group.id, current.id, existing) }.forEach { group ->
                        DropdownMenuItem(text = { Text(group.name) }, onClick = { parentId = group.id; parentMenu = false })
                    }
                }
                Text("Los componentes hermanos no pueden superar el 100%. Las notas aceptan 1,0 a 7,0.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        },
        confirmButton = {
            TextButton(enabled = valid, onClick = {
                val id = current?.id ?: UUID.randomUUID().toString()
                onSave(AssessmentComponent(id, subject.id, parentId, name.trim(), weightValue!!, isGroup, current?.createdAtMillis ?: System.currentTimeMillis()))
            }) { Text("Guardar") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancelar") } }
    )
}

@Composable
private fun AttemptEditorDialog(component: AssessmentComponent, current: GradeAttempt?, makeCurrentByDefault: Boolean, onDismiss: () -> Unit, onSave: (GradeAttempt) -> Unit) {
    var grade by remember(current?.id) { mutableStateOf(current?.grade?.toString().orEmpty()) }
    var note by remember(current?.id) { mutableStateOf(current?.note.orEmpty()) }
    var selected by remember(current?.id) { mutableStateOf(current?.selectedAsCurrent ?: makeCurrentByDefault) }
    val value = decimal(grade)
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (current == null) "Agregar nota · ${component.name}" else "Corregir intento") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(grade, { grade = it }, label = { Text("Nota (1,0 a 7,0)") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), singleLine = true)
                OutlinedTextField(note, { note = it }, label = { Text("Comentario opcional") }, singleLine = true)
                Row(verticalAlignment = Alignment.CenterVertically) {
                    RadioButton(selected = selected, onClick = { selected = !selected })
                    Text("Este intento cuenta actualmente")
                }
            }
        },
        confirmButton = {
            TextButton(enabled = value?.let { it in 1.0..7.0 } == true, onClick = {
                onSave(GradeAttempt(current?.id ?: UUID.randomUUID().toString(), component.id, value!!, current?.recordedAtMillis ?: System.currentTimeMillis(), note.trim(), selected))
            }) { Text("Guardar") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancelar") } }
    )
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
private fun fmt(value: Double): String = String.format(Locale.forLanguageTag("es-CL"), "%.1f", value)
private fun dateText(value: Long): String = SimpleDateFormat("dd/MM/yy HH:mm", Locale.forLanguageTag("es-CL")).format(Date(value))
