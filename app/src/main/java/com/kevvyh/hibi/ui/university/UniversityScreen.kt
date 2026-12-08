package com.kevvyh.hibi.ui.university

import com.kevvyh.hibi.util.toFiniteDoubleOrNull

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.animation.core.tween
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Assessment
import androidx.compose.material.icons.outlined.Calculate
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.GridView
import androidx.compose.material.icons.outlined.List
import androidx.compose.material.icons.outlined.School
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.DialogProperties
import com.kevvyh.hibi.data.university.*
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale
import java.util.UUID

private sealed interface UniversityRoute {
    data object Overview : UniversityRoute
    data object QuickCalculator : UniversityRoute
    data class Course(val subject: SubjectEntity) : UniversityRoute
}

private val roundingOptions = listOf("HALF_UP" to "Redondeo normal", "HALF_EVEN" to "Redondeo al par", "DOWN" to "Truncar decimales")

@Composable
fun UniversityScreen(viewModel: UniversityViewModel, contentPadding: PaddingValues) {
    val subjects by viewModel.subjects.collectAsState()
    val semesters by viewModel.semesters.collectAsState()
    val currentSemester by viewModel.currentSemester.collectAsState()
    val allComponents by viewModel.allComponents.collectAsState()
    var semesterId by rememberSaveable { mutableStateOf<String?>(null) }
    var route by remember { mutableStateOf<UniversityRoute>(UniversityRoute.Overview) }
    var showSemesterEditor by remember { mutableStateOf(false) }
    var showDeleteSemester by remember { mutableStateOf(false) }
    var showCourseEditor by remember { mutableStateOf(false) }
    var editingSubject by remember { mutableStateOf<SubjectEntity?>(null) }
    var gridMode by rememberSaveable { mutableStateOf(true) }

    LaunchedEffect(currentSemester, semesters) {
        if (semesterId == null || semesters.none { it.id == semesterId }) semesterId = currentSemester?.id ?: semesters.firstOrNull()?.id
    }
    val selectedSemester = semesters.firstOrNull { it.id == semesterId }
    val semesterCourses = subjects.filter { it.semesterId == selectedSemester?.id }
    val semesterComponents = allComponents.filter { c -> semesterCourses.any { it.id == c.subjectId } }
    val semesterAverage = semesterWeightedAverage(semesterCourses, semesterComponents)
    val lastUpdateMillis = (semesterCourses.map { it.updatedAtMillis.takeIf { u -> u > 0 } ?: it.createdAtMillis } + semesterComponents.map { it.createdAtMillis }).maxOrNull()

    AnimatedContent(
        targetState = route,
        transitionSpec = { (fadeIn(tween(210)) + slideInHorizontally(tween(250)) { it / 20 }) togetherWith (fadeOut(tween(150)) + slideOutHorizontally(tween(210)) { -it / 24 }) },
        label = "hibi-university-navigation"
    ) { target ->
        when (target) {
            UniversityRoute.Overview -> SemesterOverview(
                semester = selectedSemester, semesters = semesters, selectedSemesterId = semesterId, courses = semesterCourses, components = semesterComponents,
                semesterAverage = semesterAverage, lastUpdateMillis = lastUpdateMillis, gridMode = gridMode,
                onGridModeChange = { gridMode = it }, onSelectSemester = { semesterId = it; viewModel.selectSemester(it) },
                onAddSemester = { showSemesterEditor = true }, onDeleteSemester = { showDeleteSemester = true },
                onAddCourse = { editingSubject = null; showCourseEditor = true }, onOpenCourse = { route = UniversityRoute.Course(it) },
                onQuickCalculator = { route = UniversityRoute.QuickCalculator }, modifier = Modifier.fillMaxSize().padding(contentPadding)
            )
            UniversityRoute.QuickCalculator -> QuickCalculatorScreen(contentPadding) { route = UniversityRoute.Overview }
            is UniversityRoute.Course -> {
                val subject = subjects.firstOrNull { it.id == target.subject.id } ?: target.subject
                CourseDetailScreen(
                    subject = subject, semester = semesters.firstOrNull { it.id == subject.semesterId },
                    components = allComponents.filter { it.subjectId == subject.id }, viewModel = viewModel,
                    contentPadding = contentPadding, onBack = { route = UniversityRoute.Overview },
                    onEditCourse = { editingSubject = subject; showCourseEditor = true },
                    onDeleteCourse = { viewModel.deleteSubject(subject); route = UniversityRoute.Overview }
                )
            }
        }
    }

    if (showSemesterEditor) SemesterEditorDialog(
        semesters = semesters,
        onDismiss = { showSemesterEditor = false },
        onSave = { name ->
            val s = SemesterEntity(UUID.randomUUID().toString(), name, true, System.currentTimeMillis())
            viewModel.saveSemester(s, true); semesterId = s.id; showSemesterEditor = false
        }
    )
    if (showDeleteSemester && selectedSemester != null) {
        val semesterToDelete = selectedSemester
        val nextSemester = semesters.firstOrNull { it.id != semesterToDelete.id }
        AlertDialog(
            onDismissRequest = { showDeleteSemester = false },
            title = { Text(if (semesterCourses.isEmpty()) "Eliminar semestre" else "No se puede eliminar todavía") },
            text = {
                Text(if (semesterCourses.isEmpty()) "¿Eliminar «${semesterToDelete.name}»? Esta acción no se puede deshacer."
                else "«${semesterToDelete.name}» todavía tiene ${semesterCourses.size} cursos. Para proteger tus notas, primero elimina o cambia de semestre esos cursos.")
            },
            confirmButton = {
                if (semesterCourses.isEmpty()) TextButton(onClick = {
                    viewModel.deleteSemester(semesterToDelete.id, nextSemester?.id) { deleted ->
                        if (deleted) semesterId = nextSemester?.id
                    }
                    showDeleteSemester = false
                }) { Text("Eliminar") }
                else TextButton(onClick = { showDeleteSemester = false }) { Text("Entendido") }
            },
            dismissButton = { if (semesterCourses.isEmpty()) TextButton(onClick = { showDeleteSemester = false }) { Text("Cancelar") } }
        )
    }
    if (showCourseEditor && selectedSemester != null) CourseEditorDialog(
        current = editingSubject, semester = selectedSemester,
        onDismiss = { showCourseEditor = false },
        onSave = { s -> viewModel.saveSubject(s); route = UniversityRoute.Course(s); showCourseEditor = false }
    )
}

@Composable
private fun SemesterOverview(
    semester: SemesterEntity?, semesters: List<SemesterEntity>, selectedSemesterId: String?, courses: List<SubjectEntity>,
    components: List<AssessmentComponent>, semesterAverage: Double?, lastUpdateMillis: Long?,
    gridMode: Boolean, onGridModeChange: (Boolean) -> Unit, onSelectSemester: (String) -> Unit,
    onDeleteSemester: () -> Unit,
    onAddSemester: () -> Unit, onAddCourse: () -> Unit, onOpenCourse: (SubjectEntity) -> Unit,
    onQuickCalculator: () -> Unit, modifier: Modifier
) {
    val semesterListState = rememberLazyListState()
    LaunchedEffect(selectedSemesterId, semesters) {
        val selectedIndex = semesters.indexOfFirst { it.id == selectedSemesterId }
        if (selectedIndex >= 0) semesterListState.animateScrollToItem(selectedIndex)
    }
    Column(modifier.padding(horizontal = 20.dp, vertical = 22.dp), verticalArrangement = Arrangement.spacedBy(13.dp)) {
        Text("Universidad", style = MaterialTheme.typography.headlineLarge, fontWeight = FontWeight.Medium)
        Row(verticalAlignment = Alignment.CenterVertically) {
            LazyRow(
                state = semesterListState, modifier = Modifier.weight(1f),
                horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically
            ) {
                items(semesters, key = { it.id }) { item ->
                    FilterChip(
                        selected = item.id == selectedSemesterId,
                        onClick = { onSelectSemester(item.id) },
                        label = { Text(item.name, maxLines = 1) }
                    )
                }
            }
            IconButton(onClick = onAddSemester) { Icon(Icons.Outlined.Add, contentDescription = "Crear semestre") }
            IconButton(onClick = onDeleteSemester, enabled = semester != null) {
                Icon(Icons.Outlined.DeleteOutline, contentDescription = "Eliminar semestre")
            }
            IconButton(onClick = { onGridModeChange(!gridMode) }) {
                Icon(if (gridMode) Icons.Outlined.List else Icons.Outlined.GridView, contentDescription = if (gridMode) "Ver en lista" else "Ver en cuadrícula")
            }
        }
        Card(Modifier.fillMaxWidth(), shape = RoundedCornerShape(23.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh)) {
            Row(Modifier.fillMaxWidth().padding(18.dp), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                    Text("PROMEDIO PONDERADO DEL SEMESTRE", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                    Text(semesterAverage?.let { formatAcademicGrade(it, 1, "HALF_UP") } ?: "—", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
                    Text(lastUpdateMillis?.let { "Actualizado ${relativeDate(it)}" } ?: "Agrega cursos y evaluaciones para comenzar", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text("${courses.size} cursos · ${components.count { it.grade != null }} notas registradas", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Icon(Icons.Outlined.School, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
            }
        }
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text("Tus cursos", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.SemiBold)
                Text("Abre un curso para ver sus evaluaciones y proyecciones.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            IconButton(onClick = onQuickCalculator) { Icon(Icons.Outlined.Calculate, contentDescription = "Calculadora rápida") }
            Button(onClick = onAddCourse, enabled = semester != null) { Icon(Icons.Outlined.Add, contentDescription = null); Text(" Curso") }
        }
        when {
            semester == null -> EmptyUniversityCard("Crea tu primer semestre", "Usa el botón + junto al selector y luego agrega tus cursos.")
            courses.isEmpty() -> EmptyUniversityCard("Todavía no hay cursos", "Agrega un curso para registrar sus evaluaciones, créditos y escalas.")
            gridMode -> LazyVerticalGrid(
                columns = GridCells.Adaptive(minSize = 165.dp), modifier = Modifier.fillMaxWidth().weight(1f),
                contentPadding = PaddingValues(bottom = 18.dp), verticalArrangement = Arrangement.spacedBy(10.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) { items(courses, key = { it.id }) { c -> CourseCard(c, components.filter { it.subjectId == c.id }) { onOpenCourse(c) } } }
            else -> LazyColumn(Modifier.fillMaxWidth().weight(1f), contentPadding = PaddingValues(bottom = 18.dp), verticalArrangement = Arrangement.spacedBy(9.dp)) {
                items(courses, key = { it.id }) { c -> CourseCard(c, components.filter { it.subjectId == c.id }, compact = true) { onOpenCourse(c) } }
            }
        }
    }
}

@Composable
private fun CourseCard(subject: SubjectEntity, components: List<AssessmentComponent>, compact: Boolean = false, onOpen: () -> Unit) {
    val grade = courseFinalGrade(components)
    val status = when { grade == null -> "Sin notas"; grade >= subject.passingGrade -> "Aprobando"; else -> "En curso" }
    Card(Modifier.fillMaxWidth().clickable(onClick = onOpen), shape = RoundedCornerShape(19.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
        Column(Modifier.padding(if (compact) 16.dp else 14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(subject.name, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold, maxLines = 2)
            Text("${components.count { !it.isApprovalExam }} evaluaciones · $status", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Row(verticalAlignment = Alignment.Bottom) {
                Text(grade?.let { formatAcademicGrade(it, subject.decimalPlaces, subject.roundingMode) } ?: "—", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold, color = grade?.let(::academicGradeColor) ?: MaterialTheme.colorScheme.onSurfaceVariant)
                subject.credits?.let { Text("  ·  ${formatCredits(it)} cr", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(bottom = 4.dp)) }
            }
        }
    }
}

@Composable
private fun EmptyUniversityCard(title: String, detail: String) {
    Card(Modifier.fillMaxWidth(), shape = RoundedCornerShape(20.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
        Column(Modifier.padding(19.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
            Text(detail, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun SemesterEditorDialog(semesters: List<SemesterEntity>, onDismiss: () -> Unit, onSave: (String) -> Unit) {
    var name by remember { mutableStateOf("") }
    val duplicateName = name.isNotBlank() && semesters.any { it.name.trim().equals(name.trim(), ignoreCase = true) }
    AlertDialog(onDismissRequest = onDismiss, title = { Text("Nuevo semestre") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                OutlinedTextField(
                    value = name, onValueChange = { name = it },
                    label = { Text("Nombre (ej. 1er semestre 2027)") },
                    isError = duplicateName, singleLine = true
                )
                if (duplicateName) Text("Ya existe un semestre con ese nombre.", color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
            }
        },
        confirmButton = { TextButton(enabled = name.isNotBlank() && !duplicateName, onClick = { onSave(name.trim()) }) { Text("Crear semestre") } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancelar") } })
}

@Composable
fun CourseEditorDialog(current: SubjectEntity?, semester: SemesterEntity, onDismiss: () -> Unit, onSave: (SubjectEntity) -> Unit) {
    var name by remember(current?.id) { mutableStateOf(current?.name.orEmpty()) }
    var credits by remember(current?.id) { mutableStateOf(current?.credits?.toString().orEmpty()) }
    var passing by remember(current?.id) { mutableStateOf(current?.passingGrade?.toString() ?: "4.0") }
    var exemption by remember(current?.id) { mutableStateOf(current?.exemptionGrade?.toString() ?: "5.5") }
    var attendanceRequired by remember(current?.id) { mutableStateOf(current?.attendanceRequiredPercent?.toString().orEmpty()) }
    var attendanceCurrent by remember(current?.id) { mutableStateOf(current?.attendanceCurrentPercent?.toString().orEmpty()) }
    var decimals by remember(current?.id) { mutableStateOf((current?.decimalPlaces ?: 1).toString()) }
    var rounding by remember(current?.id) { mutableStateOf(current?.roundingMode ?: "HALF_UP") }
    var roundingMenu by remember { mutableStateOf(false) }
    val creditValue = credits.decimalOrNull()
    val passingValue = passing.decimalOrNull()
    val exemptionValue = exemption.decimalOrNull()
    val requiredValue = attendanceRequired.decimalOrNull()
    val currentValue = attendanceCurrent.decimalOrNull()
    val decimalCount = decimals.toIntOrNull()
    val valid = name.isNotBlank() && (credits.isBlank() || creditValue?.let { it > 0 } == true) &&
        passingValue?.let { it in 1.0..7.0 } == true && exemptionValue?.let { it in 1.0..7.0 } == true &&
        (attendanceRequired.isBlank() || requiredValue?.let { it in 0.0..100.0 } == true) &&
        (attendanceCurrent.isBlank() || currentValue?.let { it in 0.0..100.0 } == true) && decimalCount?.let { it in 0..2 } == true
    AlertDialog(
        onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = true),
        title = { Text(if (current == null) "Agregar curso" else "Editar curso") },
        text = {
            Column(Modifier.fillMaxWidth().height(460.dp).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(9.dp)) {
                Text(semester.name, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                OutlinedTextField(name, { name = it }, label = { Text("Nombre del curso") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(credits, { credits = it }, label = { Text("Créditos (opcional)") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(passing, { passing = it }, label = { Text("Nota aprobatoria") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(exemption, { exemption = it }, label = { Text("Nota de eximición") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(attendanceRequired, { attendanceRequired = it }, label = { Text("Asistencia mínima % (opcional)") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(attendanceCurrent, { attendanceCurrent = it }, label = { Text("Asistencia actual %") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(decimals, { decimals = it }, label = { Text("Decimales (0–2)") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), singleLine = true, modifier = Modifier.fillMaxWidth())
                TextButton(onClick = { roundingMenu = true }) { Text("Redondeo: ${roundingOptions.first { it.first == rounding }.second}") }
                DropdownMenu(expanded = roundingMenu, onDismissRequest = { roundingMenu = false }) {
                    roundingOptions.forEach { (value, label) -> DropdownMenuItem(text = { Text(label) }, onClick = { rounding = value; roundingMenu = false }) }
                }
            }
        },
        confirmButton = {
            TextButton(enabled = valid, onClick = {
                val now = System.currentTimeMillis()
                onSave(SubjectEntity(
                    id = current?.id ?: UUID.randomUUID().toString(), name = name.trim(), semesterLabel = semester.name,
                    passingGrade = passingValue!!, exemptionGrade = exemptionValue!!, attendanceRequiredPercent = requiredValue,
                    attendanceCurrentPercent = currentValue, decimalPlaces = decimalCount!!, roundingMode = rounding,
                    createdAtMillis = current?.createdAtMillis ?: now, semesterId = current?.semesterId ?: semester.id,
                    credits = creditValue, updatedAtMillis = now
                ))
            }) { Text("Guardar curso") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancelar") } }
    )
}

private fun String.decimalOrNull(): Double? = trim().replace(',', '.').toFiniteDoubleOrNull()
private fun formatCredits(value: Double): String = if (value % 1.0 == 0.0) value.toInt().toString() else String.format(Locale.forLanguageTag("es-CL"), "%.1f", value)
private fun academicGradeColor(value: Double) = if (value < 4.0) androidx.compose.ui.graphics.Color(0xFFFF6B6B) else androidx.compose.ui.graphics.Color(0xFF71D69A)
private fun relativeDate(millis: Long): String = Instant.ofEpochMilli(millis).atZone(ZoneId.systemDefault()).format(DateTimeFormatter.ofPattern("d MMM, HH:mm", Locale.forLanguageTag("es-CL")))
