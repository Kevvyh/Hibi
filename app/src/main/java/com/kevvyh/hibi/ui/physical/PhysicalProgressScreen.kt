package com.kevvyh.hibi.ui.physical

import com.kevvyh.hibi.util.toFiniteDoubleOrNull

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.FitnessCenter
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.DialogProperties
import com.kevvyh.hibi.data.physical.*
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.temporal.TemporalAdjusters
import java.time.format.DateTimeFormatter
import java.time.format.DateTimeParseException
import java.util.Locale
import java.util.UUID

private val weekDays = listOf(DayOfWeek.MONDAY to "Lun", DayOfWeek.TUESDAY to "Mar", DayOfWeek.WEDNESDAY to "Mié", DayOfWeek.THURSDAY to "Jue", DayOfWeek.FRIDAY to "Vie", DayOfWeek.SATURDAY to "Sáb", DayOfWeek.SUNDAY to "Dom")
private val esCL = Locale.forLanguageTag("es-CL")

@Composable
fun PhysicalProgressScreen(viewModel: PhysicalViewModel, contentPadding: PaddingValues) {
    val routines by viewModel.routines.collectAsState()
    val routineExercises by viewModel.routineExercises.collectAsState()
    val sessions by viewModel.sessions.collectAsState()
    val exerciseResults by viewModel.exerciseResults.collectAsState()
    val measurements by viewModel.measurements.collectAsState()
    val profile by viewModel.profile.collectAsState()
    var editingRoutine by remember { mutableStateOf<WorkoutRoutineEntity?>(null) }
    var showRoutineEditor by remember { mutableStateOf(false) }
    var exerciseTarget by remember { mutableStateOf<WorkoutRoutineEntity?>(null) }
    var showProfileEditor by remember { mutableStateOf(false) }
    var showHistory by remember { mutableStateOf(false) }
    var routineDeleteTarget by remember { mutableStateOf<WorkoutRoutineEntity?>(null) }
    var sessionDeleteTarget by remember { mutableStateOf<WorkoutSessionEntity?>(null) }
    val today = LocalDate.now()
    val measured = measurements.sortedByDescending { it.dateEpochDay }
    val latestWeight = measured.firstNotNullOfOrNull { it.weightKg }
    val bmi = if (latestWeight != null && profile != null) latestWeight / ((profile!!.heightCm / 100.0) * (profile!!.heightCm / 100.0)) else null

    BackHandler(enabled = showHistory) { showHistory = false }

    if (showHistory) {
        WorkoutHistoryScreen(profile, latestWeight, bmi, sessions, exerciseResults, contentPadding, { showProfileEditor = true }, { showHistory = false }, { sessionDeleteTarget = it })
    } else {
        val monday = today.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))
        Column(Modifier.fillMaxSize().padding(contentPadding).verticalScroll(rememberScrollState()).padding(horizontal = 20.dp, vertical = 18.dp), verticalArrangement = Arrangement.spacedBy(13.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text("Progreso físico", style = MaterialTheme.typography.headlineLarge, fontWeight = FontWeight.Medium)
                    Text("Tu semana de entrenamiento, a simple vista.", color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                TextButton(onClick = { showHistory = true }) { Text("Historial") }
            }
            PhysicalStatsCard(latestWeight, profile?.heightCm, bmi, { showProfileEditor = true })
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text("Esta semana", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.SemiBold)
                    Text("Las rutinas se repiten cada semana hasta que las edites.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                IconButton(onClick = { editingRoutine = null; showRoutineEditor = true }) { Icon(Icons.Outlined.Add, "Crear rutina") }
            }
            (0..6).forEach { offset ->
                val day = monday.plusDays(offset.toLong())
                val dayRoutines = routines.filter { routine -> routine.weekdaysCsv.split(",").mapNotNull(String::toIntOrNull).contains(day.dayOfWeek.value) }
                CalendarDayCard(day, day == today, day.isAfter(today), dayRoutines, routineExercises, sessions,
                    onEditRoutine = { editingRoutine = it; showRoutineEditor = true },
                    onEditExercises = { exerciseTarget = it },
                    onAddRoutine = { editingRoutine = null; showRoutineEditor = true },
                    onComplete = { routine, exercises ->
                        if (sessions.none { it.routineId == routine.id && it.dateEpochDay == day.toEpochDay() && it.state == "COMPLETED" }) {
                            val sessionId = UUID.randomUUID().toString()
                            val session = WorkoutSessionEntity(sessionId, routine.id, routine.name, day.toEpochDay(), "COMPLETED", "", System.currentTimeMillis())
                            val results = exercises.map { exercise -> ExerciseResultEntity(UUID.randomUUID().toString(), sessionId, exercise.name, exercise.targetSets, exercise.targetRepetitions, exercise.targetWeightKg) }
                            viewModel.saveSession(session, results)
                        }
                    })
            }
        }
    }

    if (showRoutineEditor) {
        val existing = editingRoutine?.let { r -> routineExercises.filter { it.routineId == r.id } }.orEmpty()
        RoutineEditorDialog(editingRoutine, onDismiss = { showRoutineEditor = false }) { name, description, days ->
            val current = editingRoutine
            val entity = current?.copy(name = name, description = description, weekdaysCsv = days.sorted().joinToString(","))
                ?: WorkoutRoutineEntity(UUID.randomUUID().toString(), name, description, days.sorted().joinToString(","), createdAtMillis = System.currentTimeMillis())
            viewModel.saveRoutine(entity, existing)
            showRoutineEditor = false
            editingRoutine = null
        }
    }
    exerciseTarget?.let { routine ->
        ExerciseManagerDialog(routine, routineExercises.filter { it.routineId == routine.id },
            onDismiss = { exerciseTarget = null }) { list ->
                viewModel.saveRoutine(routine, list.mapIndexed { i, e -> e.copy(position = i) })
                exerciseTarget = null
            }
    }
    if (showProfileEditor) ProfileEditorDialog(profile, latestWeight, onDismiss = { showProfileEditor = false }) { weight, height ->
        viewModel.saveProfile(PhysicalProfileEntity(heightCm = height, updatedAtMillis = System.currentTimeMillis()))
        viewModel.saveMeasurement(BodyMeasurementEntity(UUID.randomUUID().toString(), today.toEpochDay(), weight, null, null, null))
        showProfileEditor = false
    }
    routineDeleteTarget?.let { routine -> AlertDialog(onDismissRequest = { routineDeleteTarget = null }, title = { Text("Eliminar rutina") }, text = { Text("¿Eliminar «${routine.name}»? Las sesiones anteriores quedarán en el historial.") }, confirmButton = { TextButton(onClick = { viewModel.deleteRoutine(routine); routineDeleteTarget = null }) { Text("Eliminar") } }, dismissButton = { TextButton(onClick = { routineDeleteTarget = null }) { Text("Cancelar") } }) }
    sessionDeleteTarget?.let { session -> AlertDialog(onDismissRequest = { sessionDeleteTarget = null }, title = { Text("Eliminar sesión") }, text = { Text("¿Eliminar «${session.routineName}» del historial?") }, confirmButton = { TextButton(onClick = { viewModel.deleteSession(session); sessionDeleteTarget = null }) { Text("Eliminar") } }, dismissButton = { TextButton(onClick = { sessionDeleteTarget = null }) { Text("Cancelar") } }) }
}

@Composable
private fun PhysicalStatsCard(weightKg: Double?, heightCm: Double?, bmi: Double?, onEdit: () -> Unit) {
    Card(shape = RoundedCornerShape(20.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh)) {
        Column(Modifier.fillMaxWidth().padding(15.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                StatValue("PESO", weightKg?.let { "${fmt(it)} kg" } ?: "—")
                StatValue("ALTURA", heightCm?.let { "${fmt(it)} cm" } ?: "—")
                StatValue("IMC", bmi?.let { fmt(it) } ?: "—")
            }
            if (weightKg == null || heightCm == null) Text("Ingresa tu peso y altura para calcular tu IMC.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            TextButton(onClick = onEdit, modifier = Modifier.align(Alignment.End)) { Text(if (weightKg == null || heightCm == null) "Ingresar datos" else "Actualizar peso o altura") }
        }
    }
}

@Composable
private fun StatValue(label: String, value: String) {
    Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
        Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
        Text(value, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
    }
}

@Composable
private fun WorkoutHistoryScreen(profile: PhysicalProfileEntity?, weightKg: Double?, bmi: Double?, sessions: List<WorkoutSessionEntity>, results: List<ExerciseResultEntity>, contentPadding: PaddingValues, onEditProfile: () -> Unit, onBack: () -> Unit, onDeleteSession: (WorkoutSessionEntity) -> Unit) {
    Column(Modifier.fillMaxSize().padding(contentPadding).verticalScroll(rememberScrollState()).padding(horizontal = 20.dp, vertical = 14.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            TextButton(onClick = onBack) { Text("‹ Semana") }
            Text("Historial", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.SemiBold)
        }
        PhysicalStatsCard(weightKg, profile?.heightCm, bmi, onEditProfile)
        Text("Entrenamientos", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.SemiBold)
        if (sessions.isEmpty()) Text("Las rutinas que marques como realizadas aparecerán aquí.", color = MaterialTheme.colorScheme.onSurfaceVariant)
        sessions.take(100).forEach { session -> SessionCard(session, results.filter { it.sessionId == session.id }) { onDeleteSession(session) } }
    }
}

@Composable
private fun CalendarDayCard(day: LocalDate, isToday: Boolean, isFuture: Boolean, routines: List<WorkoutRoutineEntity>, allExercises: List<RoutineExerciseEntity>, sessions: List<WorkoutSessionEntity>, onEditRoutine: (WorkoutRoutineEntity) -> Unit, onEditExercises: (WorkoutRoutineEntity) -> Unit, onAddRoutine: () -> Unit, onComplete: (WorkoutRoutineEntity, List<RoutineExerciseEntity>) -> Unit) {
    Card(shape = RoundedCornerShape(18.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
        Column(Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(day.format(DateTimeFormatter.ofPattern("EEEE d", esCL)).replaceFirstChar { it.titlecase(esCL) }, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
                if (isToday) Text("HOY", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
            }
            if (routines.isEmpty()) {
                Text("Descanso", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                TextButton(onClick = onAddRoutine) { Icon(Icons.Outlined.Add, null); Text(" Agregar rutina") }
            } else routines.forEach { routine ->
                val exercises = allExercises.filter { it.routineId == routine.id }.sortedBy { it.position }
                val completed = sessions.any { it.routineId == routine.id && it.dateEpochDay == day.toEpochDay() && it.state == "COMPLETED" }
                HorizontalDivider()
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Outlined.FitnessCenter, null, tint = MaterialTheme.colorScheme.primary)
                    Spacer(Modifier.width(7.dp))
                    Text(routine.name, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
                    TextButton(onClick = { onEditRoutine(routine) }) { Text("Editar") }
                }
                if (exercises.isEmpty()) Text("Agrega ejercicios a esta rutina.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                exercises.forEach { exercise ->
                    val load = exercise.targetWeightKg?.let { " · ${fmt(it)} kg" }.orEmpty()
                    Text("• ${exercise.name}  ·  ${exercise.targetSets} series × ${exercise.targetRepetitions}$load", style = MaterialTheme.typography.bodySmall)
                }
                Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                    TextButton(onClick = { onEditExercises(routine) }) { Text("Ejercicios y cargas") }
                    Button(onClick = { onComplete(routine, exercises) }, enabled = exercises.isNotEmpty() && !completed && !isFuture) { Text(if (completed) "Realizada ✓" else if (isFuture) "Programada" else "Marcar realizada") }
                }
            }
        }
    }
}

@Composable
private fun InfoCard(title: String, detail: String) {
    Card(shape = RoundedCornerShape(18.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
            Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
            Text(detail, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun MeasurementCard(item: BodyMeasurementEntity, onDelete: () -> Unit) {
    Card(shape = RoundedCornerShape(16.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
        Row(Modifier.fillMaxWidth().padding(start = 13.dp, end = 4.dp, top = 5.dp, bottom = 5.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text(fmtDate(item.dateEpochDay), style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                val values = listOfNotNull(item.weightKg?.let { "${fmt(it)} kg" }, item.waistCm?.let { "Cintura ${fmt(it)} cm" }, item.hipCm?.let { "Cadera ${fmt(it)} cm" }, item.chestCm?.let { "Pecho ${fmt(it)} cm" })
                Text(values.joinToString(" · "), style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
                if (item.note.isNotBlank()) Text(item.note, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            IconButton(onClick = onDelete) { Icon(Icons.Outlined.DeleteOutline, "Eliminar medición", tint = MaterialTheme.colorScheme.error) }
        }
    }
}

@Composable
private fun SessionCard(session: WorkoutSessionEntity, results: List<ExerciseResultEntity>, onDelete: () -> Unit) {
    Card(shape = RoundedCornerShape(16.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
        Column(Modifier.fillMaxWidth().padding(13.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(session.routineName, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                    Text(fmtDate(session.dateEpochDay), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                IconButton(onClick = onDelete) { Icon(Icons.Outlined.DeleteOutline, "Eliminar sesión", tint = MaterialTheme.colorScheme.error) }
            }
            results.forEach { result ->
                val kg = result.weightKg?.let { " · ${fmt(it)} kg" }.orEmpty()
                Text("${result.exerciseName}: ${result.sets} × ${result.repetitions}$kg", style = MaterialTheme.typography.bodySmall)
            }
            if (session.note.isNotBlank()) Text(session.note, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun ProfileEditorDialog(profile: PhysicalProfileEntity?, currentWeight: Double?, onDismiss: () -> Unit, onSave: (Double, Double) -> Unit) {
    var weightText by remember(profile?.updatedAtMillis, currentWeight) { mutableStateOf(currentWeight?.toString().orEmpty()) }
    var heightText by remember(profile?.updatedAtMillis) { mutableStateOf(profile?.heightCm?.toString().orEmpty()) }
    fun parse(value: String): Double? = value.trim().replace(',', '.').toFiniteDoubleOrNull()
    val weight = parse(weightText)
    val height = parse(heightText)
    val valid = weight != null && weight in 20.0..400.0 && height != null && height in 80.0..250.0
    val previewBmi = if (valid) weight!! / ((height!! / 100.0) * (height / 100.0)) else null
    AlertDialog(onDismissRequest = onDismiss, title = { Text("Datos físicos") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(weightText, { weightText = it.filter { c -> c.isDigit() || c == '.' || c == ',' } }, label = { Text("Peso actual (kg)") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), singleLine = true)
                OutlinedTextField(heightText, { heightText = it.filter { c -> c.isDigit() || c == '.' || c == ',' } }, label = { Text("Altura (cm)") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), singleLine = true)
                if (previewBmi != null) Text("IMC calculado: ${fmt(previewBmi)}", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.primary)
                else Text("Ingresa un peso entre 20 y 400 kg y una altura entre 80 y 250 cm.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        },
        confirmButton = { TextButton(enabled = valid, onClick = { onSave(weight!!, height!!) }) { Text("Guardar datos") } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancelar") } })
}

@Composable
private fun RoutineEditorDialog(routine: WorkoutRoutineEntity?, onDismiss: () -> Unit, onSave: (String, String, Set<Int>) -> Unit) {
    var name by remember(routine?.id) { mutableStateOf(routine?.name.orEmpty()) }
    var description by remember(routine?.id) { mutableStateOf(routine?.description.orEmpty()) }
    val selected = remember(routine?.id) { mutableStateListOf<Int>().apply { addAll(routine?.weekdaysCsv.orEmpty().split(",").mapNotNull(String::toIntOrNull)) } }
    AlertDialog(onDismissRequest = onDismiss, title = { Text(if (routine == null) "Nueva rutina" else "Editar rutina") }, properties = DialogProperties(usePlatformDefaultWidth = false),
        text = { Column(Modifier.fillMaxWidth(0.94f).heightIn(max = 510.dp).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(name, { name = it }, label = { Text("Nombre de la rutina") }, singleLine = true, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(description, { description = it }, label = { Text("Descripción opcional") }, modifier = Modifier.fillMaxWidth())
            Text("Días de repetición semanal", style = MaterialTheme.typography.labelLarge)
            weekDays.chunked(4).forEach { row -> Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) { row.forEach { (day, label) -> FilterChip(day.value in selected, { if (day.value in selected) selected.remove(day.value) else selected.add(day.value) }, label = { Text(label) }) } } }
        } },
        confirmButton = { TextButton(enabled = name.isNotBlank() && selected.isNotEmpty(), onClick = { onSave(name.trim(), description.trim(), selected.toSet()) }) { Text("Guardar rutina") } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancelar") } })
}

@Composable
private fun ExerciseManagerDialog(routine: WorkoutRoutineEntity, existing: List<RoutineExerciseEntity>, onDismiss: () -> Unit, onSave: (List<RoutineExerciseEntity>) -> Unit) {
    var newName by remember(routine.id) { mutableStateOf("") }
    val list = remember(routine.id) { mutableStateListOf<RoutineExerciseEntity>().apply { addAll(existing.sortedBy { it.position }) } }
    val drafts = remember(routine.id) { mutableStateMapOf<String, ExerciseEditDraft>().apply { existing.forEach { put(it.id, ExerciseEditDraft(it.name, it.targetSets.toString(), it.targetRepetitions.toString(), it.targetWeightKg?.toString().orEmpty())) } } }
    AlertDialog(onDismissRequest = onDismiss, title = { Text("Ejercicios · ${routine.name}") }, properties = DialogProperties(usePlatformDefaultWidth = false),
        text = { Column(Modifier.fillMaxWidth(0.94f).heightIn(max = 500.dp).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(7.dp)) {
            Text("Define las series, repeticiones y carga que aparecerán en el calendario.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            list.forEach { exercise ->
                val draft = drafts[exercise.id] ?: ExerciseEditDraft(exercise.name, "3", "10", "")
                Row(verticalAlignment = Alignment.CenterVertically) {
                    OutlinedTextField(draft.name, { drafts[exercise.id] = draft.copy(name = it) }, label = { Text("Ejercicio") }, singleLine = true, modifier = Modifier.weight(1f))
                    IconButton(onClick = { list.remove(exercise); drafts.remove(exercise.id) }) { Icon(Icons.Outlined.DeleteOutline, "Quitar ejercicio", tint = MaterialTheme.colorScheme.error) }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    OutlinedTextField(draft.sets, { drafts[exercise.id] = draft.copy(sets = it.filter(Char::isDigit)) }, label = { Text("Series") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), singleLine = true, modifier = Modifier.weight(1f))
                    OutlinedTextField(draft.reps, { drafts[exercise.id] = draft.copy(reps = it.filter(Char::isDigit)) }, label = { Text("Reps.") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), singleLine = true, modifier = Modifier.weight(1f))
                    OutlinedTextField(draft.kg, { drafts[exercise.id] = draft.copy(kg = it.filter { c -> c.isDigit() || c == '.' || c == ',' }) }, label = { Text("Kg") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), singleLine = true, modifier = Modifier.weight(1f))
                }
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                OutlinedTextField(newName, { newName = it }, label = { Text("Nuevo ejercicio") }, singleLine = true, modifier = Modifier.weight(1f))
                IconButton(onClick = { if (newName.isNotBlank() && list.none { (drafts[it.id]?.name ?: it.name).equals(newName.trim(), true) }) { val id = UUID.randomUUID().toString(); list.add(RoutineExerciseEntity(id, routine.id, newName.trim(), list.size)); drafts[id] = ExerciseEditDraft(newName.trim(), "3", "10", ""); newName = "" } }, enabled = newName.isNotBlank()) { Icon(Icons.Outlined.Add, "Agregar ejercicio") }
            }
        } },
        confirmButton = { TextButton(enabled = list.all { val d = drafts[it.id]; (d?.name?.isNotBlank() == true) && (d.sets.toIntOrNull() ?: 0) > 0 && (d.reps.toIntOrNull() ?: 0) > 0 && (d.kg.isBlank() || (d.kg.replace(',', '.').toFiniteDoubleOrNull() ?: -1.0) >= 0) }, onClick = { onSave(list.mapIndexed { index, item -> val d = drafts[item.id]!!; item.copy(name = d.name.trim(), position = index, targetSets = d.sets.toInt(), targetRepetitions = d.reps.toInt(), targetWeightKg = d.kg.replace(',', '.').toFiniteDoubleOrNull()) }) }) { Text("Guardar ejercicios") } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancelar") } })
}

private data class ExerciseEditDraft(val name: String, val sets: String, val reps: String, val kg: String)

private data class ResultDraft(val sets: String, val reps: String, val kg: String)

@Composable
private fun WorkoutLogDialog(routine: WorkoutRoutineEntity, exercises: List<RoutineExerciseEntity>, onDismiss: () -> Unit, onSave: (List<ExerciseResultEntity>, String) -> Unit) {
    val drafts = remember(routine.id) { mutableStateMapOf<String, ResultDraft>().apply { exercises.forEach { put(it.id, ResultDraft("3", "10", "")) } } }
    var note by remember(routine.id) { mutableStateOf("") }
    val valid = exercises.all { e -> val d = drafts[e.id]; (d?.sets?.toIntOrNull() ?: 0) > 0 && (d?.reps?.toIntOrNull() ?: 0) > 0 && (d?.kg.isNullOrBlank() || (d?.kg?.replace(',', '.')?.toFiniteDoubleOrNull() ?: -1.0) >= 0) }
    AlertDialog(onDismissRequest = onDismiss, title = { Text("Registrar · ${routine.name}") }, properties = DialogProperties(usePlatformDefaultWidth = false),
        text = { Column(Modifier.fillMaxWidth(0.94f).heightIn(max = 530.dp).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            exercises.forEach { e ->
                val d = drafts[e.id] ?: ResultDraft("3", "10", "")
                Text(e.name, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                    OutlinedTextField(d.sets, { drafts[e.id] = d.copy(sets = it.filter(Char::isDigit)) }, label = { Text("Series") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), singleLine = true, modifier = Modifier.weight(1f))
                    OutlinedTextField(d.reps, { drafts[e.id] = d.copy(reps = it.filter(Char::isDigit)) }, label = { Text("Reps.") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), singleLine = true, modifier = Modifier.weight(1f))
                    OutlinedTextField(d.kg, { drafts[e.id] = d.copy(kg = it.filter { c -> c.isDigit() || c == '.' || c == ',' }) }, label = { Text("Kg") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), singleLine = true, modifier = Modifier.weight(1f))
                }
            }
            OutlinedTextField(note, { note = it }, label = { Text("Nota opcional") }, modifier = Modifier.fillMaxWidth())
        } },
        confirmButton = { TextButton(enabled = valid, onClick = { onSave(exercises.map { e -> val d = drafts[e.id]!!; ExerciseResultEntity(UUID.randomUUID().toString(), "", e.name, d.sets.toInt(), d.reps.toInt(), d.kg.replace(',', '.').toFiniteDoubleOrNull()) }, note.trim()) }) { Text("Guardar sesión") } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancelar") } })
}

@Composable
private fun MeasurementEditorDialog(onDismiss: () -> Unit, onSave: (BodyMeasurementEntity) -> Unit) {
    var dateText by remember { mutableStateOf(LocalDate.now().format(DateTimeFormatter.ofPattern("dd/MM/yyyy"))) }
    var weightText by remember { mutableStateOf("") }
    var waistText by remember { mutableStateOf("") }
    var hipText by remember { mutableStateOf("") }
    var chestText by remember { mutableStateOf("") }
    var note by remember { mutableStateOf("") }
    val date = try { LocalDate.parse(dateText, DateTimeFormatter.ofPattern("dd/MM/yyyy")) } catch (_: DateTimeParseException) { null }
    fun parse(text: String) = text.trim().replace(',', '.').toFiniteDoubleOrNull()?.takeIf { it > 0 }
    val values = listOf(weightText, waistText, hipText, chestText)
    val valid = date != null && values.any { it.isNotBlank() } && values.all { it.isBlank() || parse(it) != null }
    AlertDialog(onDismissRequest = onDismiss, title = { Text("Nueva medición") }, properties = DialogProperties(usePlatformDefaultWidth = false),
        text = { Column(Modifier.fillMaxWidth(0.92f).heightIn(max = 520.dp).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(7.dp)) {
            OutlinedTextField(dateText, { dateText = it }, label = { Text("Fecha (dd/mm/aaaa)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(weightText, { weightText = it.filter { c -> c.isDigit() || c == '.' || c == ',' } }, label = { Text("Peso (kg)") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), singleLine = true, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(waistText, { waistText = it.filter { c -> c.isDigit() || c == '.' || c == ',' } }, label = { Text("Cintura (cm)") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), singleLine = true, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(hipText, { hipText = it.filter { c -> c.isDigit() || c == '.' || c == ',' } }, label = { Text("Cadera (cm)") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), singleLine = true, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(chestText, { chestText = it.filter { c -> c.isDigit() || c == '.' || c == ',' } }, label = { Text("Pecho (cm)") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), singleLine = true, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(note, { note = it }, label = { Text("Nota opcional") }, modifier = Modifier.fillMaxWidth())
        } },
        confirmButton = { TextButton(enabled = valid, onClick = { onSave(BodyMeasurementEntity(UUID.randomUUID().toString(), date!!.toEpochDay(), parse(weightText), parse(waistText), parse(hipText), parse(chestText), note.trim())) }) { Text("Guardar") } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancelar") } })
}

private fun weekdayLabels(csv: String) = csv.split(",").mapNotNull(String::toIntOrNull).sorted().mapNotNull { n -> weekDays.firstOrNull { it.first.value == n }?.second }.joinToString(" · ")
private fun fmt(value: Double) = String.format(esCL, "%.1f", value)
private fun fmtDate(epochDay: Long) = LocalDate.ofEpochDay(epochDay).format(DateTimeFormatter.ofPattern("d MMM yyyy", esCL))

