package com.kevvyh.lifeos.ui.organization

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
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.RadioButtonUnchecked
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.DatePickerState
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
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
import com.kevvyh.lifeos.data.organization.EventEntity
import com.kevvyh.lifeos.data.organization.OrganizationViewModel
import com.kevvyh.lifeos.data.organization.TaskEntity
import com.kevvyh.lifeos.data.organization.TaskOccurrenceEntity
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter
import java.util.Locale
import java.util.UUID

private enum class OrganizationTab { Tasks, Events }
private data class TaskRow(val task: TaskEntity, val date: LocalDate, val completed: Boolean)
private data class EventRow(val event: EventEntity, val startsAt: java.time.ZonedDateTime)

@Composable
fun OrganizationScreen(viewModel: OrganizationViewModel, contentPadding: PaddingValues) {
    val tasks by viewModel.tasks.collectAsState()
    val completions by viewModel.taskOccurrences.collectAsState()
    val events by viewModel.events.collectAsState()
    var selectedTab by remember { mutableStateOf(OrganizationTab.Tasks) }
    var taskEditor by remember { mutableStateOf<TaskEntity?>(null) }
    var eventEditor by remember { mutableStateOf<EventEntity?>(null) }
    var creatingTask by remember { mutableStateOf(false) }
    var creatingEvent by remember { mutableStateOf(false) }
    var taskToDelete by remember { mutableStateOf<TaskEntity?>(null) }
    var eventToDelete by remember { mutableStateOf<EventEntity?>(null) }
    val today = LocalDate.now()
    val taskRows = remember(tasks, completions, today) { makeTaskRows(tasks, completions, today) }
    val eventRows = remember(events, today) { makeEventRows(events, today) }

    Column(
        modifier = Modifier.fillMaxSize().padding(contentPadding).padding(horizontal = 22.dp, vertical = 24.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Text("Organización", style = MaterialTheme.typography.headlineLarge, fontWeight = FontWeight.Medium)
        Text("Tus pendientes y fechas importantes, en un solo lugar.", color = MaterialTheme.colorScheme.onSurfaceVariant)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            TextButton(onClick = { selectedTab = OrganizationTab.Tasks }) { Text(if (selectedTab == OrganizationTab.Tasks) "● Tareas" else "Tareas") }
            TextButton(onClick = { selectedTab = OrganizationTab.Events }) { Text(if (selectedTab == OrganizationTab.Events) "● Eventos" else "Eventos") }
            Spacer(Modifier.weight(1f))
            Button(onClick = {
                if (selectedTab == OrganizationTab.Tasks) { taskEditor = null; creatingTask = true }
                else { eventEditor = null; creatingEvent = true }
            }) {
                Icon(Icons.Outlined.Add, contentDescription = null)
                Text(if (selectedTab == OrganizationTab.Tasks) " Tarea" else " Evento")
            }
        }

        if (selectedTab == OrganizationTab.Tasks) {
            if (taskRows.isEmpty()) {
                EmptyOrganizationCard("No tienes tareas", "Agrega un pendiente con su fecha y prioridad.")
            } else {
                LazyColumn(Modifier.fillMaxWidth().weight(1f), contentPadding = PaddingValues(bottom = 18.dp), verticalArrangement = Arrangement.spacedBy(9.dp)) {
                    items(taskRows, key = { "${it.task.id}:${it.date.toEpochDay()}" }) { row ->
                        TaskCard(
                            row = row,
                            onToggle = { viewModel.setOccurrence(TaskOccurrenceEntity(row.task.id, row.date.toEpochDay(), !row.completed)) },
                            onEdit = { taskEditor = row.task; creatingTask = true },
                            onDelete = { taskToDelete = row.task }
                        )
                    }
                }
            }
        } else {
            if (eventRows.isEmpty()) {
                EmptyOrganizationCard("No hay eventos próximos", "Agrega una fecha importante a tu calendario.")
            } else {
                LazyColumn(Modifier.fillMaxWidth().weight(1f), contentPadding = PaddingValues(bottom = 18.dp), verticalArrangement = Arrangement.spacedBy(9.dp)) {
                    items(eventRows, key = { "${it.event.id}:${it.startsAt.toInstant().toEpochMilli()}" }) { row ->
                        EventCard(row, onEdit = { eventEditor = row.event; creatingEvent = true }, onDelete = { eventToDelete = row.event })
                    }
                }
            }
        }
    }

    if (creatingTask) TaskEditorDialog(taskEditor, onDismiss = { creatingTask = false }, onSave = { viewModel.saveTask(it); creatingTask = false })
    if (creatingEvent) EventEditorDialog(eventEditor, onDismiss = { creatingEvent = false }, onSave = { viewModel.saveEvent(it); creatingEvent = false })
    taskToDelete?.let { task ->
        AlertDialog(
            onDismissRequest = { taskToDelete = null }, title = { Text("Eliminar tarea") },
            text = { Text("Se eliminará ${task.title} y su historial de completado.") },
            confirmButton = { TextButton(onClick = { viewModel.deleteTask(task); taskToDelete = null }) { Text("Eliminar") } },
            dismissButton = { TextButton(onClick = { taskToDelete = null }) { Text("Cancelar") } }
        )
    }
    eventToDelete?.let { event ->
        AlertDialog(
            onDismissRequest = { eventToDelete = null }, title = { Text("Eliminar evento") },
            text = { Text("Se eliminará ${event.title}.") },
            confirmButton = { TextButton(onClick = { viewModel.deleteEvent(event); eventToDelete = null }) { Text("Eliminar") } },
            dismissButton = { TextButton(onClick = { eventToDelete = null }) { Text("Cancelar") } }
        )
    }
}

@Composable
private fun EmptyOrganizationCard(title: String, detail: String) {
    Card(Modifier.fillMaxWidth(), shape = RoundedCornerShape(20.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
        Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(7.dp)) {
            Icon(Icons.Outlined.CalendarMonth, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
            Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
            Text(detail, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun TaskCard(row: TaskRow, onToggle: () -> Unit, onEdit: () -> Unit, onDelete: () -> Unit) {
    Card(Modifier.fillMaxWidth(), shape = RoundedCornerShape(18.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
        Row(Modifier.fillMaxWidth().padding(start = 7.dp, top = 7.dp, end = 5.dp, bottom = 7.dp), verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onToggle) {
                Icon(if (row.completed) Icons.Outlined.CheckCircle else Icons.Outlined.RadioButtonUnchecked, contentDescription = if (row.completed) "Marcar pendiente" else "Completar tarea", tint = if (row.completed) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Column(Modifier.weight(1f).padding(vertical = 4.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(row.task.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold, color = if (row.completed) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface)
                Text(
                    "${dateLabel(row.date)} · ${priorityLabel(row.task.priority)}${if (row.task.repeatWeekly) " · Cada semana" else ""}",
                    style = MaterialTheme.typography.bodySmall,
                    color = if (row.date.isBefore(LocalDate.now()) && !row.completed) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant
                )
                if (row.task.description.isNotBlank()) Text(row.task.description, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            IconButton(onClick = onEdit) { Icon(Icons.Outlined.Edit, contentDescription = "Editar ${row.task.title}") }
            IconButton(onClick = onDelete) { Icon(Icons.Outlined.DeleteOutline, contentDescription = "Eliminar ${row.task.title}") }
        }
    }
}

@Composable
private fun EventCard(row: EventRow, onEdit: () -> Unit, onDelete: () -> Unit) {
    val event = row.event
    Card(Modifier.fillMaxWidth(), shape = RoundedCornerShape(18.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
        Row(Modifier.fillMaxWidth().padding(start = 16.dp, top = 12.dp, end = 5.dp, bottom = 12.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                Text(event.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                Text(dateTimeLabel(row.startsAt) + if (event.repeatWeekly) " · Cada semana" else "", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary)
                if (event.location.isNotBlank()) Text(event.location, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                if (event.description.isNotBlank()) Text(event.description, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            IconButton(onClick = onEdit) { Icon(Icons.Outlined.Edit, contentDescription = "Editar ${event.title}") }
            IconButton(onClick = onDelete) { Icon(Icons.Outlined.DeleteOutline, contentDescription = "Eliminar ${event.title}") }
        }
    }
}

@Composable
private fun TaskEditorDialog(task: TaskEntity?, onDismiss: () -> Unit, onSave: (TaskEntity) -> Unit) {
    var title by remember(task?.id) { mutableStateOf(task?.title.orEmpty()) }
    var description by remember(task?.id) { mutableStateOf(task?.description.orEmpty()) }
    var dueDate by remember(task?.id) { mutableStateOf(task?.dueDateEpochDay?.let(LocalDate::ofEpochDay) ?: LocalDate.now()) }
    var priority by remember(task?.id) { mutableStateOf(task?.priority ?: 1) }
    var repeatWeekly by remember(task?.id) { mutableStateOf(task?.repeatWeekly ?: false) }
    var showDatePicker by remember { mutableStateOf(false) }
    var priorityMenu by remember { mutableStateOf(false) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (task == null) "Nueva tarea" else "Editar tarea") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(title, { title = it }, label = { Text("Tarea") }, singleLine = true)
                OutlinedTextField(description, { description = it }, label = { Text("Detalle opcional") }, minLines = 2)
                TextButton(onClick = { showDatePicker = true }) { Text("Fecha: ${dateLabel(dueDate)}") }
                TextButton(onClick = { priorityMenu = true }) { Text("Prioridad: ${priorityLabel(priority)}") }
                DropdownMenu(expanded = priorityMenu, onDismissRequest = { priorityMenu = false }) {
                    listOf(2 to "Alta", 1 to "Media", 0 to "Baja").forEach { (value, label) ->
                        DropdownMenuItem(text = { Text(label) }, onClick = { priority = value; priorityMenu = false })
                    }
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(checked = repeatWeekly, onCheckedChange = { repeatWeekly = it })
                    Text("Repetir cada semana")
                }
                if (repeatWeekly) Text("Seguirá repitiéndose hasta que la edites y desactives esta opción.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        },
        confirmButton = { TextButton(enabled = title.isNotBlank(), onClick = { onSave(TaskEntity(task?.id ?: UUID.randomUUID().toString(), title.trim(), description.trim(), dueDate.toEpochDay(), priority, repeatWeekly, task?.createdAtMillis ?: System.currentTimeMillis())) }) { Text("Guardar") } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancelar") } }
    )
    if (showDatePicker) DateSelectionDialog(dueDate, onDismiss = { showDatePicker = false }, onSelect = { dueDate = it; showDatePicker = false })
}

@Composable
private fun EventEditorDialog(event: EventEntity?, onDismiss: () -> Unit, onSave: (EventEntity) -> Unit) {
    val currentTime = event?.startsAtMillis?.let { Instant.ofEpochMilli(it).atZone(ZoneId.systemDefault()) }
    var title by remember(event?.id) { mutableStateOf(event?.title.orEmpty()) }
    var description by remember(event?.id) { mutableStateOf(event?.description.orEmpty()) }
    var location by remember(event?.id) { mutableStateOf(event?.location.orEmpty()) }
    var date by remember(event?.id) { mutableStateOf(currentTime?.toLocalDate() ?: LocalDate.now()) }
    var time by remember(event?.id) { mutableStateOf(currentTime?.toLocalTime()?.format(DateTimeFormatter.ofPattern("HH:mm")) ?: "12:00") }
    var repeatWeekly by remember(event?.id) { mutableStateOf(event?.repeatWeekly ?: false) }
    var showDatePicker by remember { mutableStateOf(false) }
    val timeValid = runCatching { LocalTime.parse(time) }.isSuccess
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (event == null) "Nuevo evento" else "Editar evento") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(title, { title = it }, label = { Text("Evento") }, singleLine = true)
                OutlinedTextField(description, { description = it }, label = { Text("Detalle opcional") }, minLines = 2)
                TextButton(onClick = { showDatePicker = true }) { Text("Fecha: ${dateLabel(date)}") }
                OutlinedTextField(time, { time = it }, label = { Text("Hora (HH:mm)") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), singleLine = true, isError = !timeValid)
                OutlinedTextField(location, { location = it }, label = { Text("Lugar opcional") }, singleLine = true)
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(checked = repeatWeekly, onCheckedChange = { repeatWeekly = it })
                    Text("Repetir cada semana")
                }
            }
        },
        confirmButton = {
            TextButton(enabled = title.isNotBlank() && timeValid, onClick = {
                val localDateTime = date.atTime(LocalTime.parse(time)).atZone(ZoneId.systemDefault())
                onSave(EventEntity(event?.id ?: UUID.randomUUID().toString(), title.trim(), description.trim(), location.trim(), localDateTime.toInstant().toEpochMilli(), repeatWeekly, event?.createdAtMillis ?: System.currentTimeMillis()))
            }) { Text("Guardar") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancelar") } }
    )
    if (showDatePicker) DateSelectionDialog(date, onDismiss = { showDatePicker = false }, onSelect = { date = it; showDatePicker = false })
}

@Composable
private fun DateSelectionDialog(initialDate: LocalDate, onDismiss: () -> Unit, onSelect: (LocalDate) -> Unit) {
    val initialMillis = initialDate.atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()
    val state: DatePickerState = rememberDatePickerState(initialSelectedDateMillis = initialMillis)
    DatePickerDialog(
        onDismissRequest = onDismiss,
        confirmButton = {
            TextButton(onClick = { state.selectedDateMillis?.let { onSelect(Instant.ofEpochMilli(it).atZone(ZoneOffset.UTC).toLocalDate()) } ?: onDismiss() }) { Text("Elegir") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancelar") } }
    ) { DatePicker(state = state) }
}

private fun makeTaskRows(tasks: List<TaskEntity>, occurrences: List<TaskOccurrenceEntity>, today: LocalDate): List<TaskRow> {
    val completed = occurrences.associate { (it.taskId to it.occurrenceDateEpochDay) to it.completed }
    val earliest = today.minusDays(7)
    val latest = today.plusDays(21)
    return buildList {
        tasks.forEach { task ->
            val originalDate = LocalDate.ofEpochDay(task.dueDateEpochDay)
            var date = originalDate
            if (task.repeatWeekly) {
                while (date.isBefore(earliest)) date = date.plusWeeks(1)
            }
            while (true) {
                if (!date.isAfter(latest)) add(TaskRow(task, date, completed[task.id to date.toEpochDay()] == true)) else break
                if (!task.repeatWeekly) break
                date = date.plusWeeks(1)
            }
        }
    }.sortedWith(compareBy<TaskRow> { it.date }.thenByDescending { it.task.priority })
}

private fun makeEventRows(events: List<EventEntity>, today: LocalDate): List<EventRow> {
    val zone = ZoneId.systemDefault()
    val lowerBound = today.minusDays(1)
    val upperBound = today.plusDays(30)
    return buildList {
        events.forEach { event ->
            val original = Instant.ofEpochMilli(event.startsAtMillis).atZone(zone)
            var occurrence = original
            if (event.repeatWeekly) {
                while (occurrence.toLocalDate().isBefore(lowerBound)) occurrence = occurrence.plusWeeks(1)
            }
            while (!occurrence.toLocalDate().isAfter(upperBound)) {
                if (!occurrence.toLocalDate().isBefore(lowerBound)) add(EventRow(event, occurrence))
                if (!event.repeatWeekly) break
                occurrence = occurrence.plusWeeks(1)
            }
        }
    }.sortedBy { it.startsAt }
}

private fun dateLabel(date: LocalDate): String = date.format(DateTimeFormatter.ofPattern("EEE d MMM", Locale.forLanguageTag("es-CL")))
private fun dateTimeLabel(date: java.time.ZonedDateTime): String = date.format(DateTimeFormatter.ofPattern("EEE d MMM · HH:mm", Locale.forLanguageTag("es-CL")))
private fun priorityLabel(priority: Int): String = when (priority) { 2 -> "Alta"; 0 -> "Baja"; else -> "Media" }
