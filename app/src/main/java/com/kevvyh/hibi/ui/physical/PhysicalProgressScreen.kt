package com.kevvyh.hibi.ui.physical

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
    var editingRoutine by remember { mutableStateOf<WorkoutRoutineEntity?>(null) }
    var showRoutineEditor by remember { mutableStateOf(false) }
    var exerciseTarget by remember { mutableStateOf<WorkoutRoutineEntity?>(null) }
    var sessionTarget by remember { mutableStateOf<WorkoutRoutineEntity?>(null) }
    var showMeasurementEditor by remember { mutableStateOf(false) }
    var routineDeleteTarget by remember { mutableStateOf<WorkoutRoutineEntity?>(null) }
    var sessionDeleteTarget by remember { mutableStateOf<WorkoutSessionEntity?>(null) }
    var measurementDeleteTarget by remember { mutableStateOf<BodyMeasurementEntity?>(null)
    }
    val today = LocalDate.now()
    val measured = measurements.sortedByDescending { it.dateEpochDay }
    val latestWeight = measured.firstNotNullOfOrNull { it.weightKg }
    val previousWeight = measured.drop(1).firstNotNullOfOrNull { it.weightKg }

    Column(Modifier.fillMaxSize().padding(contentPadding).verticalScroll(rememberScrollState()).padding(horizontal = 20.dp, vertical = 18.dp), verticalArrangement = Arrangement.spacedBy(13.dp)) {
        Text("Progreso físico", style = MaterialTheme.typography.headlineLarge, fontWeight = FontWeight.Medium)
        Text("Rutinas, sesiones y cambios físicos en un solo lugar.", color = MaterialTheme.colorScheme.onSurfaceVariant)
        Card(shape = RoundedCornerShape(20.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh)) {
            Row(Modifier.fillMaxWidth().padding(16.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text("HOY", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                    val count = sessions.count { it.dateEpochDay == today.toEpochDay() && it.state == "COMPLETED" }
                    Text("$count sesiones completadas", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                    Text("${routines.size} rutinas activas", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text("PESO", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                    Text(latestWeight?.let { "${fmt(it)} kg" } ?: "Sin registro", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                    if (latestWeight != null && previousWeight != null) {
                        val delta = latestWeight - previousWeight
                        Text("${if (delta > 0) "+" else ""}${fmt(delta)} kg desde el registro anterior", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
        }
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text("Rutinas semanales", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.SemiBold)
                Text("Se repiten cada semana hasta que las cambies.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            IconButton(onClick = { editingRoutine = null; showRoutineEditor = true }) { Icon(Icons.Outlined.Add, "Crear rutina") }
        }
        if (routines.isEmpty()) InfoCard("Aún no hay rutinas", "Programa los días en que quieres entrenar.")
        routines.forEach { routine ->
            val exercises = routineExercises.filter { it.routineId == routine.id }.sortedBy { it.position }
            RoutineCard(routine, exercises,
                onEdit = { editingRoutine = routine; showRoutineEditor = true },
                onExercises = { exerciseTarget = routine },
                onSession = { sessionTarget = routine },
                onDelete = { routineDeleteTarget = routine })
        }

        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text("Mediciones", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
            IconButton(onClick = { showMeasurementEditor = true }) { Icon(Icons.Outlined.Add, "Registrar medición") }
        }
        if (measured.isEmpty()) Text("Registra peso o medidas con fecha para ver tu evolución.", color = MaterialTheme.colorScheme.onSurfaceVariant)
        measured.forEach { item -> MeasurementCard(item) { measurementDeleteTarget = item } }

        Text("Historial de entrenamientos", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.SemiBold)
        if (sessions.isEmpty()) Text("Las sesiones completadas aparecerán aquí.", color = MaterialTheme.colorScheme.onSurfaceVariant)
        sessions.take(20).forEach { session ->
            SessionCard(session, exerciseResults.filter { it.sessionId == session.id }) { sessionDeleteTarget = session }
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
    sessionTarget?.let { routine ->
        val exercises = routineExercises.filter { it.routineId == routine.id }.sortedBy { it.position }
        WorkoutLogDialog(routine, exercises, onDismiss = { sessionTarget = null }) { results, note ->
            val id = UUID.randomUUID().toString()
            viewModel.saveSession(WorkoutSessionEntity(id, routine.id, routine.name, today.toEpochDay(), "COMPLETED", note, System.currentTimeMillis()), results.map { it.copy(id = UUID.randomUUID().toString(), sessionId = id) })
            sessionTarget = null
        }
    }
    if (showMeasurementEditor) MeasurementEditorDialog(onDismiss = { showMeasurementEditor = false }) { viewModel.saveMeasurement(it); showMeasurementEditor = false }
    routineDeleteTarget?.let { routine -> AlertDialog(onDismissRequest = { routineDeleteTarget = null }, title = { Text("Eliminar rutina") }, text = { Text("¿Eliminar «${routine.name}»? Las sesiones anteriores quedarán en el historial.") }, confirmButton = { TextButton(onClick = { viewModel.deleteRoutine(routine); routineDeleteTarget = null }) { Text("Eliminar") } }, dismissButton = { TextButton(onClick = { routineDeleteTarget = null }) { Text("Cancelar") } }) }
    sessionDeleteTarget?.let { session -> AlertDialog(onDismissRequest = { sessionDeleteTarget = null }, title = { Text("Eliminar sesión") }, text = { Text("¿Eliminar «${session.routineName}» del historial?") }, confirmButton = { TextButton(onClick = { viewModel.deleteSession(session); sessionDeleteTarget = null }) { Text("Eliminar") } }, dismissButton = { TextButton(onClick = { sessionDeleteTarget = null }) { Text("Cancelar") } }) }
    measurementDeleteTarget?.let { item -> AlertDialog(onDismissRequest = { measurementDeleteTarget = null }, title = { Text("Eliminar medición") }, text = { Text("¿Eliminar esta medición del historial?") }, confirmButton = { TextButton(onClick = { viewModel.deleteMeasurement(item); measurementDeleteTarget = null }) { Text("Eliminar") } }, dismissButton = { TextButton(onClick = { measurementDeleteTarget = null }) { Text("Cancelar") } }) }
}

@Composable
private fun RoutineCard(routine: WorkoutRoutineEntity, exercises: List<RoutineExerciseEntity>, onEdit: () -> Unit, onExercises: () -> Unit, onSession: () -> Unit, onDelete: () -> Unit) {
    Card(shape = RoundedCornerShape(18.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
        Column(Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(7.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Outlined.FitnessCenter, null, tint = MaterialTheme.colorScheme.primary)
                Spacer(Modifier.width(8.dp))
                Text(routine.name, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
                IconButton(onClick = onDelete) { Icon(Icons.Outlined.DeleteOutline, "Eliminar rutina", tint = MaterialTheme.colorScheme.error) }
            }
            if (routine.description.isNotBlank()) Text(routine.description, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(weekdayLabels(routine.weekdaysCsv), style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
            Text("${exercises.size} ejercicios", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Row(horizontalArrangement = Arrangement.spacedBy(0.dp)) {
                TextButton(onClick = onEdit) { Text("Editar") }
                TextButton(onClick = onExercises) { Text("Ejercicios") }
                TextButton(onClick = onSession, enabled = exercises.isNotEmpty()) { Text("Registrar sesión") }
            }
            if (exercises.isEmpty()) Text("Agrega ejercicios para registrar una sesión.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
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
    AlertDialog(onDismissRequest = onDismiss, title = { Text("Ejercicios · ${routine.name}") }, properties = DialogProperties(usePlatformDefaultWidth = false),
        text = { Column(Modifier.fillMaxWidth(0.94f).heightIn(max = 500.dp).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(7.dp)) {
            Text("Al guardar una sesión podrás anotar series, repeticiones y peso.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            list.forEach { exercise -> Row(verticalAlignment = Alignment.CenterVertically) {
                Text(exercise.name, modifier = Modifier.weight(1f))
                IconButton(onClick = { list.remove(exercise) }) { Icon(Icons.Outlined.DeleteOutline, "Quitar ejercicio", tint = MaterialTheme.colorScheme.error) }
            } }
            Row(verticalAlignment = Alignment.CenterVertically) {
                OutlinedTextField(newName, { newName = it }, label = { Text("Nuevo ejercicio") }, singleLine = true, modifier = Modifier.weight(1f))
                IconButton(onClick = { if (newName.isNotBlank() && list.none { it.name.equals(newName.trim(), true) }) { list.add(RoutineExerciseEntity(UUID.randomUUID().toString(), routine.id, newName.trim(), list.size)); newName = "" } }, enabled = newName.isNotBlank()) { Icon(Icons.Outlined.Add, "Agregar ejercicio") }
            }
        } },
        confirmButton = { TextButton(onClick = { onSave(list.toList()) }) { Text("Guardar ejercicios") } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancelar") } })
}

private data class ResultDraft(val sets: String, val reps: String, val kg: String)

@Composable
private fun WorkoutLogDialog(routine: WorkoutRoutineEntity, exercises: List<RoutineExerciseEntity>, onDismiss: () -> Unit, onSave: (List<ExerciseResultEntity>, String) -> Unit) {
    val drafts = remember(routine.id) { mutableStateMapOf<String, ResultDraft>().apply { exercises.forEach { put(it.id, ResultDraft("3", "10", "")) } } }
    var note by remember(routine.id) { mutableStateOf("") }
    val valid = exercises.all { e -> val d = drafts[e.id]; (d?.sets?.toIntOrNull() ?: 0) > 0 && (d?.reps?.toIntOrNull() ?: 0) > 0 && (d?.kg.isNullOrBlank() || (d?.kg?.replace(',', '.')?.toDoubleOrNull() ?: -1.0) >= 0) }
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
        confirmButton = { TextButton(enabled = valid, onClick = { onSave(exercises.map { e -> val d = drafts[e.id]!!; ExerciseResultEntity(UUID.randomUUID().toString(), "", e.name, d.sets.toInt(), d.reps.toInt(), d.kg.replace(',', '.').toDoubleOrNull()) }, note.trim()) }) { Text("Guardar sesión") } },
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
    fun parse(text: String) = text.trim().replace(',', '.').toDoubleOrNull()?.takeIf { it > 0 }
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

