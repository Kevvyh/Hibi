package com.kevvyh.hibi.ui.university

import com.kevvyh.hibi.util.toFiniteDoubleOrNull

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.kevvyh.hibi.data.university.*
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter
import java.util.Locale
import java.util.UUID

private val courseTabs = listOf("Evaluaciones", "Escenarios", "Escalas")

@Composable
fun CourseDetailScreen(
    subject: SubjectEntity, semester: SemesterEntity?, components: List<AssessmentComponent>,
    viewModel: UniversityViewModel, contentPadding: PaddingValues, onBack: () -> Unit,
    onEditCourse: () -> Unit, onDeleteCourse: () -> Unit
) {
    val scales by remember(subject.id) { viewModel.scalesForSubject(subject.id) }.collectAsState(emptyList())
    var tab by rememberSaveable(subject.id) { mutableIntStateOf(0) }
    var editing by remember { mutableStateOf<AssessmentComponent?>(null) }
    var isExam by remember { mutableStateOf(false) }
    var showEditor by remember { mutableStateOf(false) }
    var deleteTarget by remember { mutableStateOf<AssessmentComponent?>(null) }
    var confirmDeleteCourse by remember { mutableStateOf(false) }
    val grade = courseFinalGrade(components)
    val percent = evaluatedPercent(components)
    val exam = components.firstOrNull { it.isApprovalExam }
    Column(Modifier.fillMaxSize().padding(contentPadding).padding(horizontal = 18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = "Volver al semestre") }
            Column(Modifier.weight(1f)) {
                Text(semester?.name ?: "Universidad", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text(subject.name, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.SemiBold, maxLines = 1)
            }
            IconButton(onClick = onEditCourse) { Icon(Icons.Outlined.Edit, contentDescription = "Editar curso") }
            IconButton(onClick = { confirmDeleteCourse = true }) { Icon(Icons.Outlined.DeleteOutline, contentDescription = "Eliminar curso") }
        }
        Card(Modifier.fillMaxWidth(), shape = RoundedCornerShape(21.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh)) {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(if (exam?.grade != null) "PROMEDIO FINAL" else "PROMEDIO ACTUAL", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                        Text(grade?.let { formatAcademicGrade(it, subject.decimalPlaces, subject.roundingMode) } ?: "—", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold, color = grade?.let(::gradeColor) ?: MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Text(creditsLabel(subject.credits), style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text(formatPercent(percent) + " evaluado", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text(components.count { !it.isApprovalExam && it.grade != null }.toString() + "/" + components.count { !it.isApprovalExam } + " notas", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                LinearProgressIndicator(progress = { (percent / 100.0).toFloat() }, modifier = Modifier.fillMaxWidth())
                Text("Aprobación " + formatAcademicGrade(subject.passingGrade, subject.decimalPlaces, subject.roundingMode) + " · Eximición " + formatAcademicGrade(subject.exemptionGrade, subject.decimalPlaces, subject.roundingMode), style = MaterialTheme.typography.bodySmall)
                if (subject.attendanceRequiredPercent != null) Text("Asistencia mínima " + subject.attendanceRequiredPercent + "%", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        TabRow(selectedTabIndex = tab) {
            courseTabs.forEachIndexed { index, title ->
                Tab(
                    selected = tab == index,
                    onClick = { tab = index },
                    modifier = Modifier.height(48.dp),
                    text = { Text(title, style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Medium), maxLines = 1) }
                )
            }
        }
        when (tab) {
            0 -> EvaluationsTab(
                components, subject,
                onAdd = { editing = null; isExam = false; showEditor = true },
                onEdit = { editing = it; isExam = false; showEditor = true },
                onExam = { editing = exam; isExam = true; showEditor = true },
                onDelete = { deleteTarget = it }
            )
            1 -> ScenariosTab(subject, components)
            else -> ScalesTab(subject, scales, viewModel)
        }
    }
    if (showEditor) AssessmentEditorDialog(subject, editing, isExam, components, scales, { showEditor = false }) {
        viewModel.saveComponent(it); showEditor = false
    }
    deleteTarget?.let { item ->
        AlertDialog(onDismissRequest = { deleteTarget = null }, title = { Text("Eliminar evaluación") }, text = { Text("Se eliminará " + item.name + " y su nota.") },
            confirmButton = { TextButton(onClick = { viewModel.deleteComponent(item); deleteTarget = null }) { Text("Eliminar") } },
            dismissButton = { TextButton(onClick = { deleteTarget = null }) { Text("Cancelar") } })
    }
    if (confirmDeleteCourse) AlertDialog(onDismissRequest = { confirmDeleteCourse = false }, title = { Text("Eliminar curso") },
        text = { Text("Se eliminarán " + subject.name + ", sus evaluaciones y escalas.") },
        confirmButton = { TextButton(onClick = { confirmDeleteCourse = false; onDeleteCourse() }) { Text("Eliminar") } },
        dismissButton = { TextButton(onClick = { confirmDeleteCourse = false }) { Text("Cancelar") } })
}

@Composable
private fun androidx.compose.foundation.layout.ColumnScope.EvaluationsTab(components: List<AssessmentComponent>, subject: SubjectEntity, onAdd: () -> Unit, onEdit: (AssessmentComponent) -> Unit, onExam: () -> Unit, onDelete: (AssessmentComponent) -> Unit) {
    val normal = components.filterNot { it.isApprovalExam }
    val exam = components.firstOrNull { it.isApprovalExam }
    LazyColumn(Modifier.fillMaxWidth().weight(1f), contentPadding = PaddingValues(bottom = 14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        item {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text("Evaluaciones", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                    Text("Agrega pruebas con nota y ponderación.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Button(onClick = onAdd) { Icon(Icons.Outlined.Add, null); Text(" Agregar") }
            }
        }
        if (normal.isEmpty()) item { Text("Aún no hay evaluaciones. Puedes dejarlas sin nota.", color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(8.dp)) }
        items(normal, key = { it.id }) { item -> EvaluationCard(item, subject, { onEdit(item) }, { onDelete(item) }) }
        item {
            Card(Modifier.fillMaxWidth(), shape = RoundedCornerShape(16.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow)) {
                Row(Modifier.fillMaxWidth().padding(start = 15.dp, top = 10.dp, end = 8.dp, bottom = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f).clickable(onClick = onExam), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text("Examen", fontWeight = FontWeight.SemiBold)
                        Text(exam?.let { "Ponderación " + it.weightPercent + "%" } ?: "Configura porcentaje y nota", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Text(exam?.grade?.let { formatAcademicGrade(it, subject.decimalPlaces, subject.roundingMode) } ?: "—", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.SemiBold, color = exam?.grade?.let(::gradeColor) ?: MaterialTheme.colorScheme.onSurfaceVariant)
                    TextButton(onClick = onExam) { Text(if (exam == null) "Configurar" else "Editar") }
                    if (exam != null) IconButton(onClick = { onDelete(exam) }) { Icon(Icons.Outlined.DeleteOutline, "Eliminar examen") }
                }
            }
        }
    }
}

@Composable
private fun EvaluationCard(item: AssessmentComponent, subject: SubjectEntity, onEdit: () -> Unit, onDelete: () -> Unit) {
    Card(Modifier.fillMaxWidth(), shape = RoundedCornerShape(16.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
        Row(Modifier.fillMaxWidth().clickable(onClick = onEdit).padding(start = 15.dp, top = 11.dp, end = 5.dp, bottom = 11.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(item.name, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Medium)
                val date = item.evaluationDateEpochDay?.let { " · " + dateLabel(LocalDate.ofEpochDay(it)) } ?: ""
                Text(item.weightPercent.toString() + "%" + date, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Text(item.grade?.let { formatAcademicGrade(it, subject.decimalPlaces, subject.roundingMode) } ?: "—", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.SemiBold, color = item.grade?.let(::gradeColor) ?: MaterialTheme.colorScheme.onSurfaceVariant)
            IconButton(onClick = onDelete) { Icon(Icons.Outlined.DeleteOutline, "Eliminar evaluación") }
        }
    }
}

@Composable
private fun AssessmentEditorDialog(subject: SubjectEntity, current: AssessmentComponent?, isExam: Boolean, existing: List<AssessmentComponent>, scales: List<GradeScaleEntity>, onDismiss: () -> Unit, onSave: (AssessmentComponent) -> Unit) {
    var name by remember(current?.id, isExam) { mutableStateOf(if (isExam) "Examen" else current?.name.orEmpty()) }
    var grade by remember(current?.id, isExam) { mutableStateOf(current?.grade?.toString().orEmpty()) }
    var weight by remember(current?.id, isExam) { mutableStateOf(current?.weightPercent?.toString().orEmpty()) }
    var dateDay by remember(current?.id, isExam) { mutableStateOf(current?.evaluationDateEpochDay) }
    var showDate by remember { mutableStateOf(false) }
    var showConverter by remember { mutableStateOf(false) }
    val gradeValue = grade.numberOrNull()
    val weightValue = weight.numberOrNull()
    val usedWeight = existing.filter { !it.isApprovalExam && it.id != current?.id }.sumOf { it.weightPercent }
    val duplicateExam = existing.any { it.isApprovalExam && it.id != current?.id }
    val valid = (isExam || name.isNotBlank()) && weightValue?.let { it in 0.0..100.0 } == true &&
        (grade.isBlank() || gradeValue?.let { it in 1.0..7.0 } == true) &&
        (isExam || usedWeight + (weightValue ?: 0.0) <= 100.0001) && (!isExam || !duplicateExam)
    AlertDialog(onDismissRequest = onDismiss, title = { Text(if (isExam) "Configurar examen" else if (current == null) "Agregar evaluación" else "Editar evaluación") },
        text = {
            Column(Modifier.fillMaxWidth().heightIn(max = 520.dp).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                if (!isExam) OutlinedTextField(name, { name = it }, label = { Text("Nombre de la evaluación") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(grade, { grade = it }, label = { Text("Nota (opcional, 1,0–7,0)") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(weight, { weight = it }, label = { Text("Ponderación (%)") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), singleLine = true, modifier = Modifier.fillMaxWidth())
                if (!isExam) {
                    TextButton(onClick = { showDate = true }) { Text(dateDay?.let { "Fecha: " + dateLabel(LocalDate.ofEpochDay(it)) } ?: "Fecha: Sin fecha · Seleccionar") }
                    if (scales.isNotEmpty()) TextButton(onClick = { showConverter = true }) { Text("Convertir puntaje usando una escala") }
                    Text("Puedes guardar la evaluación antes de que publiquen la nota.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                } else Text("La nota final combina el promedio previo con este porcentaje.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        },
        confirmButton = { TextButton(enabled = valid, onClick = {
            onSave(AssessmentComponent(current?.id ?: UUID.randomUUID().toString(), subject.id, if (isExam) "Examen" else name.trim(), weightValue!!, gradeValue, isExam, System.currentTimeMillis(), dateDay))
        }) { Text(if (isExam) "Guardar examen" else "Guardar evaluación") } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancelar") } })
    if (showDate) EvaluationDateDialog(dateDay, { showDate = false }) { dateDay = it; showDate = false }
    if (showConverter) ScoreConversionDialog(scales, { showConverter = false }) { grade = formatAcademicGrade(it, subject.decimalPlaces, subject.roundingMode); showConverter = false }
}

@Composable
private fun EvaluationDateDialog(epochDay: Long?, onDismiss: () -> Unit, onChoose: (Long?) -> Unit) {
    val date = epochDay?.let(LocalDate::ofEpochDay) ?: LocalDate.now()
    val state = rememberDatePickerState(initialSelectedDateMillis = date.atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli())
    DatePickerDialog(onDismissRequest = onDismiss,
        confirmButton = { TextButton(onClick = { onChoose(state.selectedDateMillis?.let { Instant.ofEpochMilli(it).atZone(ZoneOffset.UTC).toLocalDate().toEpochDay() }) }) { Text("Guardar fecha") } },
        dismissButton = { Row { TextButton(onClick = { onChoose(null) }) { Text("Sin fecha") }; TextButton(onClick = onDismiss) { Text("Cancelar") } } }) { DatePicker(state) }
}

@Composable
private fun ScoreConversionDialog(scales: List<GradeScaleEntity>, onDismiss: () -> Unit, onConvert: (Double) -> Unit) {
    var scale by remember { mutableStateOf(scales.firstOrNull()) }
    var score by remember { mutableStateOf("") }
    var menu by remember { mutableStateOf(false) }
    AlertDialog(onDismissRequest = onDismiss, title = { Text("Convertir puntaje a nota") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                TextButton(onClick = { menu = true }) { Text(scale?.name ?: "Elige una escala") }
                DropdownMenu(expanded = menu, onDismissRequest = { menu = false }) { scales.forEach { s -> DropdownMenuItem(text = { Text(s.name) }, onClick = { scale = s; menu = false }) } }
                OutlinedTextField(score, { score = it }, label = { Text("Puntaje obtenido") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), singleLine = true)
                scale?.let { Text("Puntaje total: " + it.totalScore, style = MaterialTheme.typography.bodySmall) }
            }
        },
        confirmButton = { TextButton(enabled = scale != null && score.numberOrNull()?.let { it >= 0 } == true, onClick = { onConvert(convertScoreToGrade(score.numberOrNull()!!, scale!!)) }) { Text("Usar nota") } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancelar") } })
}

@Composable
private fun androidx.compose.foundation.layout.ColumnScope.ScenariosTab(subject: SubjectEntity, components: List<AssessmentComponent>) {
    val pending = components.filter { !it.isApprovalExam && it.grade == null }
    var selectedId by remember(subject.id, pending) { mutableStateOf(pending.firstOrNull()?.id) }
    var scenarioText by remember(subject.id, selectedId) { mutableStateOf("") }
    var target by rememberSaveable(subject.id) { mutableDoubleStateOf(subject.exemptionGrade) }
    val needed = requiredAverage(target, components)
    val projected = scenarioText.numberOrNull()?.takeIf { it in 1.0..7.0 }?.let { selectedId?.let { id -> simulateCourseAverage(components, id, it) } }
    Column(Modifier.fillMaxWidth().weight(1f).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text("Escenarios y proyecciones", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.SemiBold)
        Card(Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Nota media necesaria", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(target == subject.passingGrade, { target = subject.passingGrade }, label = { Text("Aprobar") })
                    FilterChip(target == subject.exemptionGrade, { target = subject.exemptionGrade }, label = { Text("Eximirse") })
                }
                Text(when { needed == null -> "No queda ponderación pendiente"; needed > 7 -> "La meta ya no es alcanzable"; needed <= 1 -> "Ya alcanzaste la meta"; else -> formatAcademicGrade(needed, subject.decimalPlaces, subject.roundingMode) }, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
            }
        }
        Text("Simular una nota pendiente", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
        if (pending.isEmpty()) Text("No tienes evaluaciones normales pendientes.", color = MaterialTheme.colorScheme.onSurfaceVariant)
        else {
            var menu by remember { mutableStateOf(false) }
            TextButton(onClick = { menu = true }) { Text(pending.firstOrNull { it.id == selectedId }?.name ?: "Elige evaluación") }
            DropdownMenu(expanded = menu, onDismissRequest = { menu = false }) {
                pending.forEach { item -> DropdownMenuItem(text = { Text(item.name) }, onClick = { selectedId = item.id; menu = false }) }
            }
            OutlinedTextField(scenarioText, { scenarioText = it }, label = { Text("Nota simulada (1,0–7,0)") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), singleLine = true)
            Text("Promedio proyectado: " + (projected?.let { formatAcademicGrade(it, subject.decimalPlaces, subject.roundingMode) } ?: "—"), style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.SemiBold)
        }
    }
}

@Composable
private fun androidx.compose.foundation.layout.ColumnScope.ScalesTab(subject: SubjectEntity, scales: List<GradeScaleEntity>, viewModel: UniversityViewModel) {
    var showEditor by remember { mutableStateOf(false) }
    var current by remember { mutableStateOf<GradeScaleEntity?>(null) }
    var deleteTarget by remember { mutableStateOf<GradeScaleEntity?>(null) }
    LazyColumn(Modifier.fillMaxWidth().weight(1f), contentPadding = PaddingValues(bottom = 14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        item {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text("Escalas de notas", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.SemiBold)
                    Text("Escalas guardadas y asociadas a este curso.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Button(onClick = { current = null; showEditor = true }) { Icon(Icons.Outlined.Add, null); Text(" Nueva") }
            }
        }
        if (scales.isEmpty()) item { Text("Aún no hay escalas guardadas.", modifier = Modifier.padding(8.dp), color = MaterialTheme.colorScheme.onSurfaceVariant) }
        items(scales, key = { it.id }) { scale ->
            Card(Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                Row(Modifier.fillMaxWidth().clickable { current = scale; showEditor = true }.padding(start = 15.dp, top = 12.dp, end = 4.dp, bottom = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(scale.name, fontWeight = FontWeight.SemiBold)
                        Text(scale.totalScore.toString() + " pts · Exigencia " + scale.exigencyPercent + "% · " + if (scale.formula == "CHILE") "Estándar (Chile)" else "Lineal", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    IconButton(onClick = { deleteTarget = scale }) { Icon(Icons.Outlined.DeleteOutline, "Eliminar escala") }
                }
            }
        }
    }
    if (showEditor) GradeScaleEditorDialog(subject.id, current, { showEditor = false }) { viewModel.saveGradeScale(it); showEditor = false }
    deleteTarget?.let { scale ->
        AlertDialog(onDismissRequest = { deleteTarget = null }, title = { Text("Eliminar escala") }, text = { Text("Se eliminará " + scale.name + ".") },
            confirmButton = { TextButton(onClick = { viewModel.deleteGradeScale(scale); deleteTarget = null }) { Text("Eliminar") } },
            dismissButton = { TextButton(onClick = { deleteTarget = null }) { Text("Cancelar") } })
    }
}

@Composable
private fun GradeScaleEditorDialog(subjectId: String, current: GradeScaleEntity?, onDismiss: () -> Unit, onSave: (GradeScaleEntity) -> Unit) {
    var name by remember(current?.id) { mutableStateOf(current?.name ?: "Estándar Chile") }
    var total by remember(current?.id) { mutableStateOf(current?.totalScore?.toString().orEmpty()) }
    var min by remember(current?.id) { mutableStateOf(current?.minimumGrade?.toString() ?: "1.0") }
    var max by remember(current?.id) { mutableStateOf(current?.maximumGrade?.toString() ?: "7.0") }
    var passing by remember(current?.id) { mutableStateOf(current?.passingGrade?.toString() ?: "4.0") }
    var exigency by remember(current?.id) { mutableStateOf(current?.exigencyPercent?.toString() ?: "60") }
    var increment by remember(current?.id) { mutableStateOf(current?.increment?.toString() ?: "0.1") }
    var formula by remember(current?.id) { mutableStateOf(current?.formula ?: "CHILE") }
    var formulaMenu by remember { mutableStateOf(false) }
    var score by remember(current?.id) { mutableStateOf("") }
    var result by remember { mutableStateOf<Double?>(null) }
    val totalN = total.numberOrNull(); val minN = min.numberOrNull(); val maxN = max.numberOrNull()
    val passN = passing.numberOrNull(); val exN = exigency.numberOrNull(); val incN = increment.numberOrNull()
    val valid = name.isNotBlank() && totalN?.let { it > 0 } == true && minN != null && maxN != null && passN != null && minN < passN && passN < maxN && exN?.let { it in 1.0..99.0 } == true && incN?.let { it > 0 } == true
    AlertDialog(onDismissRequest = onDismiss, properties = androidx.compose.ui.window.DialogProperties(usePlatformDefaultWidth = true), title = { Text(if (current == null) "Nueva escala" else "Editar escala") },
        text = {
            Column(Modifier.fillMaxWidth().heightIn(max = 570.dp).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(7.dp)) {
                OutlinedTextField(name, { name = it }, label = { Text("Nombre de la escala") }, singleLine = true)
                OutlinedTextField(total, { total = it }, label = { Text("Puntaje total") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), singleLine = true)
                OutlinedTextField(min, { min = it }, label = { Text("Nota mínima") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), singleLine = true)
                OutlinedTextField(max, { max = it }, label = { Text("Nota máxima") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), singleLine = true)
                OutlinedTextField(passing, { passing = it }, label = { Text("Nota aprobatoria") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), singleLine = true)
                OutlinedTextField(exigency, { exigency = it }, label = { Text("Exigencia (%)") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), singleLine = true)
                OutlinedTextField(increment, { increment = it }, label = { Text("Incremento") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), singleLine = true)
                TextButton(onClick = { formulaMenu = true }) { Text("Fórmula: " + if (formula == "CHILE") "Estándar (Chile)" else "Lineal") }
                DropdownMenu(expanded = formulaMenu, onDismissRequest = { formulaMenu = false }) {
                    DropdownMenuItem(text = { Text("Estándar (Chile)") }, onClick = { formula = "CHILE"; formulaMenu = false })
                    DropdownMenuItem(text = { Text("Lineal") }, onClick = { formula = "LINEAR"; formulaMenu = false })
                }
                HorizontalDivider()
                Text("Conversión puntaje → nota", style = MaterialTheme.typography.labelLarge)
                OutlinedTextField(score, { score = it }, label = { Text("Puntaje obtenido") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), singleLine = true)
                Button(enabled = valid && score.numberOrNull() != null, onClick = {
                    result = convertScoreToGrade(score.numberOrNull()!!, GradeScaleEntity(current?.id ?: "preview", subjectId, name, totalN!!, minN!!, maxN!!, passN!!, exN!!, incN!!, formula))
                }) { Text("Calcular") }
                result?.let { Text("Nota: " + String.format(Locale.forLanguageTag("es-CL"), "%.1f", it), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold) }
            }
        },
        confirmButton = { TextButton(enabled = valid, onClick = { onSave(GradeScaleEntity(current?.id ?: UUID.randomUUID().toString(), subjectId, name.trim(), totalN!!, minN!!, maxN!!, passN!!, exN!!, incN!!, formula)) }) { Text("Guardar escala") } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancelar") } })
}

private fun String.numberOrNull(): Double? = trim().replace(',', '.').toFiniteDoubleOrNull()
private fun creditsLabel(value: Double?): String = if (value == null) "Créditos sin definir" else (if (value % 1.0 == 0.0) value.toInt().toString() else value.toString()) + " créditos"
private fun formatPercent(value: Double): String = String.format(Locale.forLanguageTag("es-CL"), "%.1f%%", value)
private fun dateLabel(date: LocalDate): String = date.format(DateTimeFormatter.ofPattern("d MMM yyyy", Locale.forLanguageTag("es-CL")))
private fun gradeColor(value: Double): Color = if (value < 4.0) Color(0xFFFF6B6B) else Color(0xFF71D69A)
