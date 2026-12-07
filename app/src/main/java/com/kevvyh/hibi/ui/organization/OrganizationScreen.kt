package com.kevvyh.hibi.ui.organization

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.kevvyh.hibi.data.organization.*
import java.time.*
import java.time.format.DateTimeFormatter
import java.util.Locale
import java.util.UUID

private enum class AgendaFilter { ALL, PENDING, DONE, LATE }
private data class EventRow(val event: EventEntity, val start: ZonedDateTime)

@Composable
fun OrganizationScreen(viewModel: OrganizationViewModel, contentPadding: PaddingValues) {
    val tasks by viewModel.tasks.collectAsState(); val archived by viewModel.archivedTasks.collectAsState()
    val completions by viewModel.taskOccurrences.collectAsState(); val events by viewModel.events.collectAsState()
    val reminders by viewModel.reminders.collectAsState(); val today = LocalDate.now()
    var selected by remember { mutableStateOf(today) }; var month by remember { mutableStateOf(YearMonth.from(today)) }
    var week by remember { mutableStateOf(false) }; var filter by remember { mutableStateOf(AgendaFilter.ALL) }
    var taskEditor by remember { mutableStateOf<TaskEntity?>(null) }; var eventEditor by remember { mutableStateOf<EventEntity?>(null) }
    var showTask by remember { mutableStateOf(false) }; var showEvent by remember { mutableStateOf(false) }
    var reminderTarget by remember { mutableStateOf<Pair<String, String>?>(null) }
    var deleteTask by remember { mutableStateOf<TaskEntity?>(null) }; var deleteEvent by remember { mutableStateOf<EventEntity?>(null) }
    val rows = remember(tasks, completions, selected) { OrganizationRules.taskOccurrences(tasks, completions, selected, selected) }
    val oldDone = remember(archived, completions, selected) { archived.flatMap { t -> completions.filter { it.taskId == t.id && it.completed && it.occurrenceDateEpochDay == selected.toEpochDay() }.map { TaskOccurrenceRow(t, selected, true) } } }
    val dayEvents = remember(events, selected) { events.flatMap { e -> OrganizationRules.eventOccurrences(e, selected, selected, ZoneId.systemDefault()).map { EventRow(e, it) } }.sortedBy { it.start } }
    val metrics = remember(tasks, completions, today) { OrganizationRules.summaryCounts(tasks, completions, today) }
    val todayTasks = remember(tasks, completions, today) { OrganizationRules.taskOccurrences(tasks, completions, today, today) }
    val nextEvent = remember(events, today) { events.flatMap { e -> OrganizationRules.eventOccurrences(e, today, today.plusDays(30), ZoneId.systemDefault()).map { EventRow(e, it) } }.minByOrNull { it.start } }
    val context = LocalContext.current
    val permissionLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { }
    fun requestNotification() { if (Build.VERSION.SDK_INT >= 33 && ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS) }
    val markedTaskDates = remember(tasks, completions, month) { OrganizationRules.taskOccurrences(tasks, completions, month.atDay(1).minusDays(7), month.atEndOfMonth().plusDays(7)).map { it.date }.toSet() }
    val markedEventDates = remember(events, month) { events.flatMap { OrganizationRules.eventOccurrences(it, month.atDay(1).minusDays(7), month.atEndOfMonth().plusDays(7), ZoneId.systemDefault()).map { row -> row.toLocalDate() } }.toSet() }

    LazyColumn(Modifier.fillMaxSize().padding(contentPadding), contentPadding = PaddingValues(20.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
        item { Column { Text("Organizar", style = MaterialTheme.typography.headlineLarge, fontWeight = FontWeight.Medium); Text("Un ritmo claro para tus días.", color = MaterialTheme.colorScheme.onSurfaceVariant) } }
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Metric("Pendientes", metrics.pending.toString(), Modifier.weight(1f)); Metric("Atrasadas", metrics.overdue.toString(), Modifier.weight(1f), if (metrics.overdue > 0) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurface)
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Metric("Completadas", metrics.completed.toString(), Modifier.weight(1f)); Metric("Hoy", todayTasks.count { !it.completed }.toString(), Modifier.weight(1f))
                }
                nextEvent?.let { Card(Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) { Row(Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) { Icon(Icons.Outlined.CalendarMonth, null, tint = MaterialTheme.colorScheme.primary); Column(Modifier.padding(start = 10.dp)) { Text("Próximo evento", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant); Text("${it.event.title} · ${timeLabel(it.start)}") } } } }
            }
        }
        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("Calendario", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.SemiBold); Spacer(Modifier.weight(1f))
                TextButton(onClick = { week = false }) { Text(if (!week) "• Mes" else "Mes") }; TextButton(onClick = { week = true }) { Text(if (week) "• Semana" else "Semana") }
            }
            CalendarPanel(month, selected, week, markedTaskDates, markedEventDates,
                onPrev = { if (week) selected = selected.minusWeeks(1) else month = month.minusMonths(1) },
                onNext = { if (week) selected = selected.plusWeeks(1) else month = month.plusMonths(1) },
                onSelect = { selected = it; month = YearMonth.from(it) })
        }
        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) { Text(if (selected == today) "Hoy" else dateLabel(selected), style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.SemiBold); Text("Tareas y eventos del día", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant) }
                IconButton(onClick = { taskEditor = null; showTask = true }) { Icon(Icons.Outlined.Add, "Nueva tarea") }
                IconButton(onClick = { eventEditor = null; showEvent = true }) { Icon(Icons.Outlined.Event, "Nuevo evento") }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(1.dp)) {
                listOf(AgendaFilter.ALL to "Todo", AgendaFilter.PENDING to "Pendientes", AgendaFilter.DONE to "Completadas", AgendaFilter.LATE to "Atrasadas").forEach { (key, label) -> TextButton(onClick = { filter = key }) { Text(if (filter == key) "• $label" else label) } }
            }
        }
        val visible = when (filter) {
            AgendaFilter.ALL -> rows + oldDone
            AgendaFilter.PENDING -> rows.filterNot { it.completed }
            AgendaFilter.DONE -> rows.filter { it.completed } + oldDone
            AgendaFilter.LATE -> OrganizationRules.overdueOccurrences(tasks, completions, today).filter { it.date == selected }
        }
        items(visible, key = { "t:${it.task.id}:${it.date.toEpochDay()}" }) { row -> TaskCard(row, reminders.count { it.targetType == "TASK" && it.targetId == row.task.id }, { viewModel.setOccurrence(TaskOccurrenceEntity(row.task.id, row.date.toEpochDay(), !row.completed)) }, { taskEditor = row.task; showTask = true }, { reminderTarget = "TASK" to row.task.id; requestNotification() }, { deleteTask = row.task }) }
        items(dayEvents, key = { "e:${it.event.id}:${it.start.toInstant().toEpochMilli()}" }) { row -> EventCard(row, reminders.count { it.targetType == "EVENT" && it.targetId == row.event.id }, { eventEditor = row.event; showEvent = true }, { reminderTarget = "EVENT" to row.event.id; requestNotification() }, { deleteEvent = row.event }) }
        if (visible.isEmpty() && dayEvents.isEmpty()) item { EmptyCard(if (filter == AgendaFilter.LATE) "Nada atrasado en esta fecha" else "Día despejado", "Agrega una tarea o un evento cuando quieras.") }
    }
    if (showTask) TaskEditor(taskEditor, { showTask = false }, { viewModel.saveTask(it); showTask = false })
    if (showEvent) EventEditor(eventEditor, { showEvent = false }, { viewModel.saveEvent(it); showEvent = false })
    reminderTarget?.let { (type, id) ->
        val target = if (type == "TASK") tasks.firstOrNull { it.id == id } else events.firstOrNull { it.id == id }
        val title = if (type == "TASK") tasks.firstOrNull { it.id == id }?.title.orEmpty() else events.firstOrNull { it.id == id }?.title.orEmpty()
        target?.let { ReminderEditor(type, id, title, reminders.filter { it.targetType == type && it.targetId == id }, { reminderTarget = null }, { r -> if (type == "TASK") viewModel.saveTaskReminder(it as TaskEntity, r) else viewModel.saveEventReminder(it as EventEntity, r) }, viewModel::deleteReminder) }
    }
    deleteTask?.let { t -> AlertDialog(onDismissRequest = { deleteTask = null }, title = { Text("Eliminar tarea") }, text = { Text("Se quitará de pendientes, se cancelarán sus avisos y se conservará su historial.") }, confirmButton = { TextButton(onClick = { viewModel.deleteTask(t); deleteTask = null }) { Text("Eliminar") } }, dismissButton = { TextButton(onClick = { deleteTask = null }) { Text("Cancelar") } }) }
    deleteEvent?.let { e -> AlertDialog(onDismissRequest = { deleteEvent = null }, title = { Text("Eliminar evento") }, text = { Text("Se eliminará el evento y se cancelarán sus avisos.") }, confirmButton = { TextButton(onClick = { viewModel.deleteEvent(e); deleteEvent = null }) { Text("Eliminar") } }, dismissButton = { TextButton(onClick = { deleteEvent = null }) { Text("Cancelar") } }) }
}

@Composable private fun Metric(label: String, value: String, modifier: Modifier, tint: androidx.compose.ui.graphics.Color = MaterialTheme.colorScheme.onSurface) {
    Card(modifier, shape = RoundedCornerShape(16.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) { Column(Modifier.fillMaxWidth().padding(13.dp)) { Text(value, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.SemiBold, color = tint); Text(label, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant) } }
}

@Composable private fun CalendarPanel(month: YearMonth, selected: LocalDate, week: Boolean, taskDates: Set<LocalDate>, eventDates: Set<LocalDate>, onPrev: () -> Unit, onNext: () -> Unit, onSelect: (LocalDate) -> Unit) {
    Card(Modifier.fillMaxWidth(), shape = RoundedCornerShape(20.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(7.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) { IconButton(onClick = onPrev) { Icon(Icons.Outlined.ChevronLeft, "Anterior") }; Text(if (week) "Semana del ${dateLabel(selected.minusDays((selected.dayOfWeek.value - 1).toLong()))}" else month.format(DateTimeFormatter.ofPattern("MMMM yyyy", Locale.forLanguageTag("es-CL"))).replaceFirstChar { it.uppercase() }, Modifier.weight(1f), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold); IconButton(onClick = onNext) { Icon(Icons.Outlined.ChevronRight, "Siguiente") } }
            Row(Modifier.fillMaxWidth()) { listOf("L", "M", "M", "J", "V", "S", "D").forEach { Text(it, Modifier.weight(1f), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant) } }
            val first = month.atDay(1); val begin = first.minusDays((first.dayOfWeek.value - 1).toLong())
            val dates = if (week) { val start = selected.minusDays((selected.dayOfWeek.value - 1).toLong()); (0..6).map { start.plusDays(it.toLong()) } } else (0..41).map { begin.plusDays(it.toLong()) }
            dates.chunked(7).forEach { line -> Row(Modifier.fillMaxWidth()) { line.forEach { date ->
                Column(Modifier.weight(1f).height(43.dp).clickable { onSelect(date) }.padding(vertical = 1.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
                    Box(Modifier.size(28.dp).background(if (date == selected) MaterialTheme.colorScheme.primary else androidx.compose.ui.graphics.Color.Transparent, CircleShape), contentAlignment = Alignment.Center) { Text(date.dayOfMonth.toString(), style = MaterialTheme.typography.labelMedium, color = if (date == selected) MaterialTheme.colorScheme.onPrimary else if (!week && date.monthValue != month.monthValue) MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = .45f) else MaterialTheme.colorScheme.onSurface) }
                    Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) { if (date in taskDates) Box(Modifier.size(4.dp).background(MaterialTheme.colorScheme.primary, CircleShape)); if (date in eventDates) Box(Modifier.size(4.dp).background(MaterialTheme.colorScheme.tertiary, CircleShape)) }
                }
            } }; if (week) return@Column }
            Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) { DotLegend(MaterialTheme.colorScheme.primary, "Tareas"); DotLegend(MaterialTheme.colorScheme.tertiary, "Eventos") }
        }
    }
}
@Composable private fun DotLegend(color: androidx.compose.ui.graphics.Color, label: String) { Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) { Box(Modifier.size(7.dp).background(color, CircleShape)); Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant) } }

@Composable private fun TaskCard(row: TaskOccurrenceRow, reminderCount: Int, toggle: () -> Unit, edit: () -> Unit, remind: () -> Unit, delete: () -> Unit) {
    Card(Modifier.fillMaxWidth(), shape = RoundedCornerShape(17.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) { Row(Modifier.padding(horizontal = 3.dp, vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
        IconButton(onClick = toggle) { Icon(if (row.completed) Icons.Outlined.CheckCircle else Icons.Outlined.RadioButtonUnchecked, if (row.completed) "Marcar pendiente" else "Completar", tint = if (row.completed) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant) }
        Column(Modifier.weight(1f).padding(vertical = 5.dp)) { Text(row.task.title, fontWeight = FontWeight.SemiBold); Text("${dateLabel(row.date)}${row.task.dueTimeMinutes?.let { " · %02d:%02d".format(it / 60, it % 60) } ?: ""} · ${priority(row.task.priority)}${if (row.task.repeatWeekly) " · Semanal" else ""}", style = MaterialTheme.typography.bodySmall, color = if (row.date.isBefore(LocalDate.now()) && !row.completed) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant); if (row.task.description.isNotBlank()) Text(row.task.description, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant) }
        IconButton(onClick = remind) { Icon(Icons.Outlined.Alarm, "Recordatorios: $reminderCount") }; IconButton(onClick = edit) { Icon(Icons.Outlined.Edit, "Editar") }; IconButton(onClick = delete) { Icon(Icons.Outlined.DeleteOutline, "Eliminar") }
    } }
}

@Composable private fun EventCard(row: EventRow, reminderCount: Int, edit: () -> Unit, remind: () -> Unit, delete: () -> Unit) {
    Card(Modifier.fillMaxWidth(), shape = RoundedCornerShape(17.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = .55f))) { Row(Modifier.padding(start = 12.dp, end = 2.dp, top = 8.dp, bottom = 8.dp), verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.padding(end = 10.dp).size(4.dp, 40.dp).background(MaterialTheme.colorScheme.tertiary, RoundedCornerShape(4.dp)))
        Column(Modifier.weight(1f)) { Text(row.event.title, fontWeight = FontWeight.SemiBold); Text(timeLabel(row.start) + if (row.event.repeatWeekly) " · Semanal" else "", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.tertiary); row.event.endsAtMillis?.let { Text("Termina ${timeLabel(Instant.ofEpochMilli(it).atZone(ZoneId.systemDefault()))}", style = MaterialTheme.typography.bodySmall) }; if (row.event.description.isNotBlank()) Text(row.event.description, style = MaterialTheme.typography.bodySmall) }
        IconButton(onClick = remind) { Icon(Icons.Outlined.Alarm, "Recordatorios: $reminderCount") }; IconButton(onClick = edit) { Icon(Icons.Outlined.Edit, "Editar") }; IconButton(onClick = delete) { Icon(Icons.Outlined.DeleteOutline, "Eliminar") }
    } }
}

@Composable private fun TaskEditor(task: TaskEntity?, dismiss: () -> Unit, save: (TaskEntity) -> Unit) {
    var title by remember(task?.id) { mutableStateOf(task?.title.orEmpty()) }; var description by remember(task?.id) { mutableStateOf(task?.description.orEmpty()) }
    var date by remember(task?.id) { mutableStateOf(task?.dueDateEpochDay?.let(LocalDate::ofEpochDay) ?: LocalDate.now()) }; var time by remember(task?.id) { mutableStateOf(task?.dueTimeMinutes?.let { "%02d:%02d".format(it / 60, it % 60) }.orEmpty()) }
    var priority by remember(task?.id) { mutableIntStateOf(task?.priority ?: 1) }; var repeat by remember(task?.id) { mutableStateOf(task?.repeatWeekly ?: false) }
    var showDate by remember { mutableStateOf(false) }; var showPriority by remember { mutableStateOf(false) }
    val valid = time.isBlank() || runCatching { LocalTime.parse(time) }.isSuccess
    AlertDialog(onDismissRequest = dismiss, title = { Text(if (task == null) "Nueva tarea" else "Editar tarea") }, text = { Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        OutlinedTextField(title, { title = it }, label = { Text("Título") }, singleLine = true); OutlinedTextField(description, { description = it }, label = { Text("Descripción opcional") }, minLines = 2)
        OutlinedButton(onClick = { showDate = true }) { Text("Fecha límite: ${dateLabel(date)}") }; OutlinedTextField(time, { time = it }, label = { Text("Hora opcional (HH:mm)") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), singleLine = true, isError = !valid)
        TextButton(onClick = { showPriority = true }) { Text("Prioridad: ${priority(priority)}") }; DropdownMenu(showPriority, { showPriority = false }) { listOf(2 to "Alta", 1 to "Media", 0 to "Baja").forEach { (p, n) -> DropdownMenuItem(text = { Text(n) }, onClick = { priority = p; showPriority = false }) } }
        Row(verticalAlignment = Alignment.CenterVertically) { Checkbox(repeat, { repeat = it }); Text("Repetir cada semana") }
    } }, confirmButton = { TextButton(enabled = title.isNotBlank() && valid, onClick = { val minutes = time.takeIf(String::isNotBlank)?.let { LocalTime.parse(it).let { t -> t.hour * 60 + t.minute } }; save(TaskEntity(task?.id ?: UUID.randomUUID().toString(), title.trim(), description.trim(), date.toEpochDay(), priority, repeat, task?.createdAtMillis ?: System.currentTimeMillis(), minutes, task?.archived ?: false)) }) { Text("Guardar") } }, dismissButton = { TextButton(onClick = dismiss) { Text("Cancelar") } })
    if (showDate) DateDialog(date, { showDate = false }) { date = it; showDate = false }
}

@Composable private fun EventEditor(event: EventEntity?, dismiss: () -> Unit, save: (EventEntity) -> Unit) {
    val zone = ZoneId.systemDefault(); val old = event?.startsAtMillis?.let { Instant.ofEpochMilli(it).atZone(zone) }
    var title by remember(event?.id) { mutableStateOf(event?.title.orEmpty()) }; var description by remember(event?.id) { mutableStateOf(event?.description.orEmpty()) }; var location by remember(event?.id) { mutableStateOf(event?.location.orEmpty()) }
    var date by remember(event?.id) { mutableStateOf(old?.toLocalDate() ?: LocalDate.now()) }; var time by remember(event?.id) { mutableStateOf(old?.toLocalTime()?.format(DateTimeFormatter.ofPattern("HH:mm")) ?: "12:00") }
    var endDate by remember(event?.id) { mutableStateOf(event?.endsAtMillis?.let { Instant.ofEpochMilli(it).atZone(zone).toLocalDate() } ?: old?.toLocalDate() ?: LocalDate.now()) }
    var end by remember(event?.id) { mutableStateOf(event?.endsAtMillis?.let { Instant.ofEpochMilli(it).atZone(zone).toLocalTime().format(DateTimeFormatter.ofPattern("HH:mm")) }.orEmpty()) }
    var repeat by remember(event?.id) { mutableStateOf(event?.repeatWeekly ?: false) }; var showDate by remember { mutableStateOf(false) }; var showEndDate by remember { mutableStateOf(false) }
    val valid = runCatching { val startTime = LocalTime.parse(time); if (end.isNotBlank() && endDate.atTime(LocalTime.parse(end)).isBefore(date.atTime(startTime))) error("El término debe ser posterior al inicio") }.isSuccess
    AlertDialog(onDismissRequest = dismiss, title = { Text(if (event == null) "Nuevo evento" else "Editar evento") }, text = { Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        OutlinedTextField(title, { title = it }, label = { Text("Título") }, singleLine = true); OutlinedTextField(description, { description = it }, label = { Text("Descripción opcional") }, minLines = 2); OutlinedTextField(location, { location = it }, label = { Text("Lugar opcional") }, singleLine = true)
        OutlinedButton(onClick = { showDate = true }) { Text("Inicio: ${dateLabel(date)}") }; OutlinedTextField(time, { time = it }, label = { Text("Hora de inicio (HH:mm)") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), singleLine = true, isError = !valid)
        OutlinedButton(onClick = { showEndDate = true }) { Text("Fecha de término: ${dateLabel(endDate)}") }; OutlinedTextField(end, { end = it }, label = { Text("Hora de término opcional (HH:mm)") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), singleLine = true, isError = !valid)
        Row(verticalAlignment = Alignment.CenterVertically) { Checkbox(repeat, { repeat = it }); Text("Repetir cada semana") }
    } }, confirmButton = { TextButton(enabled = title.isNotBlank() && valid, onClick = { val startAt = date.atTime(LocalTime.parse(time)).atZone(zone).toInstant().toEpochMilli(); val endAt = end.takeIf(String::isNotBlank)?.let { endDate.atTime(LocalTime.parse(it)).atZone(zone).toInstant().toEpochMilli() }; save(EventEntity(event?.id ?: UUID.randomUUID().toString(), title.trim(), description.trim(), location.trim(), startAt, repeat, event?.createdAtMillis ?: System.currentTimeMillis(), endAt)) }) { Text("Guardar") } }, dismissButton = { TextButton(onClick = dismiss) { Text("Cancelar") } })
    if (showDate) DateDialog(date, { showDate = false }) { date = it; showDate = false }
    if (showEndDate) DateDialog(endDate, { showEndDate = false }) { endDate = it; showEndDate = false }
}

@Composable private fun ReminderEditor(type: String, id: String, title: String, reminders: List<ReminderEntity>, dismiss: () -> Unit, save: (ReminderEntity) -> Unit, delete: (ReminderEntity) -> Unit) {
    var editing by remember { mutableStateOf<ReminderEntity?>(null) }
    var date by remember(editing?.id) { mutableStateOf(editing?.triggerAtMillis?.let { Instant.ofEpochMilli(it).atZone(ZoneId.systemDefault()).toLocalDate() } ?: LocalDate.now()) }
    var time by remember(editing?.id) { mutableStateOf(editing?.triggerAtMillis?.let { Instant.ofEpochMilli(it).atZone(ZoneId.systemDefault()).toLocalTime().format(DateTimeFormatter.ofPattern("HH:mm")) } ?: "09:00") }
    var showDate by remember { mutableStateOf(false) }; val valid = runCatching { LocalTime.parse(time) }.isSuccess
    AlertDialog(onDismissRequest = dismiss, title = { Text("Recordatorios") }, text = { Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(title, color = MaterialTheme.colorScheme.onSurfaceVariant)
        if (reminders.isEmpty()) Text("Aún no hay avisos configurados.", style = MaterialTheme.typography.bodySmall)
        reminders.forEach { r -> Row(verticalAlignment = Alignment.CenterVertically) { TextButton(onClick = { editing = r }) { Text(Instant.ofEpochMilli(r.triggerAtMillis).atZone(ZoneId.systemDefault()).format(DateTimeFormatter.ofPattern("EEE d MMM · HH:mm", Locale.forLanguageTag("es-CL")))) }; Spacer(Modifier.weight(1f)); IconButton(onClick = { delete(r); if (editing?.id == r.id) editing = null }) { Icon(Icons.Outlined.DeleteOutline, "Eliminar aviso") } } }
        Text(if (editing == null) "Añadir aviso" else "Editar aviso", style = MaterialTheme.typography.labelLarge); OutlinedButton(onClick = { showDate = true }) { Text(dateLabel(date)) }; OutlinedTextField(time, { time = it }, label = { Text("Hora (HH:mm)") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), singleLine = true, isError = !valid)
    } }, confirmButton = { TextButton(enabled = valid, onClick = { val trigger = date.atTime(LocalTime.parse(time)).atZone(ZoneId.systemDefault()).toInstant().toEpochMilli(); save(ReminderEntity(editing?.id ?: UUID.randomUUID().toString(), type, id, trigger, editing?.offsetMinutes ?: 0L, editing?.createdAtMillis ?: System.currentTimeMillis())); editing = null }) { Text(if (editing == null) "Guardar aviso" else "Actualizar aviso") } }, dismissButton = { TextButton(onClick = dismiss) { Text("Cerrar") } })
    if (showDate) DateDialog(date, { showDate = false }) { date = it; showDate = false }
}

@Composable private fun DateDialog(initial: LocalDate, dismiss: () -> Unit, select: (LocalDate) -> Unit) {
    val state = rememberDatePickerState(initialSelectedDateMillis = initial.atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli())
    DatePickerDialog(onDismissRequest = dismiss, confirmButton = { TextButton(onClick = { state.selectedDateMillis?.let { select(Instant.ofEpochMilli(it).atZone(ZoneOffset.UTC).toLocalDate()) } ?: dismiss() }) { Text("Elegir") } }, dismissButton = { TextButton(onClick = dismiss) { Text("Cancelar") } }) { DatePicker(state) }
}
@Composable private fun EmptyCard(title: String, detail: String) { Card(Modifier.fillMaxWidth(), shape = RoundedCornerShape(17.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) { Column(Modifier.padding(18.dp)) { Icon(Icons.Outlined.CalendarMonth, null, tint = MaterialTheme.colorScheme.primary); Text(title, style = MaterialTheme.typography.titleMedium); Text(detail, color = MaterialTheme.colorScheme.onSurfaceVariant) } } }
private fun dateLabel(d: LocalDate) = d.format(DateTimeFormatter.ofPattern("EEE d MMM", Locale.forLanguageTag("es-CL"))).replaceFirstChar { it.uppercase() }
private fun timeLabel(d: ZonedDateTime) = d.format(DateTimeFormatter.ofPattern("EEE d MMM · HH:mm", Locale.forLanguageTag("es-CL"))).replaceFirstChar { it.uppercase() }
private fun priority(p: Int) = when (p) { 2 -> "Alta"; 0 -> "Baja"; else -> "Media" }
