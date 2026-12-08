package com.kevvyh.hibi.ui.today

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.Canvas
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.kevvyh.hibi.data.checkin.CheckInRules
import com.kevvyh.hibi.data.checkin.CheckInSlot
import com.kevvyh.hibi.data.checkin.CheckInViewModel
import com.kevvyh.hibi.data.checkin.DailyCheckInEntity
import com.kevvyh.hibi.data.checkin.SlotStatus
import com.kevvyh.hibi.data.finance.FinanceViewModel
import com.kevvyh.hibi.data.organization.*
import com.kevvyh.hibi.data.physical.PhysicalViewModel
import com.kevvyh.hibi.data.university.UniversityViewModel
import com.kevvyh.hibi.domain.organization.TodayAgendaEntry
import com.kevvyh.hibi.domain.organization.TodayAgendaRules
import com.kevvyh.hibi.domain.organization.TodayEvent
import com.kevvyh.hibi.domain.organization.TodayTask
import kotlinx.coroutines.delay
import java.time.Duration
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import java.time.ZoneOffset
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter
import java.util.Locale
import java.text.NumberFormat
import java.util.UUID

@Composable
fun TodayDashboardScreen(contentPadding: PaddingValues, university: UniversityViewModel, organization: OrganizationViewModel, finance: FinanceViewModel, physical: PhysicalViewModel, checkIn: CheckInViewModel, onOpenSettings: () -> Unit, onOpenCheckIn: (Long, CheckInSlot) -> Unit, onOpenModule: (Int) -> Unit) {
    val tasks by organization.tasks.collectAsState(); val occurrences by organization.taskOccurrences.collectAsState(); val events by organization.events.collectAsState(); val reminders by organization.reminders.collectAsState()
    val subjects by university.subjects.collectAsState(); val assessments by university.allComponents.collectAsState()
    val wallets by finance.wallets.collectAsState(); val movements by finance.movements.collectAsState(); val goals by finance.goals.collectAsState(); val contributions by finance.goalContributions.collectAsState()
    val routines by physical.routines.collectAsState(); val sessions by physical.sessions.collectAsState()
    val checkIns by checkIn.checkIns.collectAsState()
    var now by remember { mutableStateOf(ZonedDateTime.now()) }
    LaunchedEffect(Unit) { while (true) { delay(30_000); now = ZonedDateTime.now() } }
    val today = now.toLocalDate(); val zone = now.zone
    val todayTasks = remember(tasks, occurrences, today) { TodayAgendaRules.tasksForDay(tasks, occurrences, today) }
    val lateTasks = remember(tasks, occurrences, today) { TodayAgendaRules.overdueTasks(tasks, occurrences, today) }
    val todayEvents = remember(events, today, zone) { TodayAgendaRules.eventsForDay(events, today, zone) }
    val progress = remember(todayTasks) { TodayAgendaRules.progress(todayTasks) }
    val agenda = remember(todayTasks, todayEvents, zone) { TodayAgendaRules.timedAgenda(todayTasks, todayEvents, zone) }
    val next = remember(tasks, occurrences, events, now) { TodayAgendaRules.nextInNextWeek(tasks, occurrences, events, now) }

    var taskEdit by remember { mutableStateOf<TaskEntity?>(null) }; var eventEdit by remember { mutableStateOf<EventEntity?>(null) }
    var taskDialog by remember { mutableStateOf(false) }; var eventDialog by remember { mutableStateOf(false) }
    var selected by remember { mutableStateOf<TodayAgendaEntry?>(null) }; var selectedLate by remember { mutableStateOf<TodayTask?>(null) }
    var deleteTask by remember { mutableStateOf<TaskEntity?>(null) }; var deleteEvent by remember { mutableStateOf<EventEntity?>(null) }

    val completedMovements = movements.filter { it.state == "COMPLETED" }
    val balance = completedMovements.sumOf { if (it.kind == "INCOME") it.amountMinor else -it.amountMinor }
    val activeGoals = goals.filter { it.state == "ACTIVE" }; val saved = activeGoals.sumOf { g -> contributions.filter { it.goalId == g.id }.sumOf { it.amountMinor } }
    val todayRoutines = routines.filter { it.weekdaysCsv.split(",").mapNotNull(String::toIntOrNull).contains(today.dayOfWeek.value) }
    val sessionCount = sessions.count { it.dateEpochDay == today.toEpochDay() && it.state == "COMPLETED" }
    val nextAssessment = assessments.asSequence().filter { !it.isApprovalExam && it.evaluationDateEpochDay != null && it.evaluationDateEpochDay >= today.toEpochDay() && it.evaluationDateEpochDay <= today.plusDays(30).toEpochDay() }.mapNotNull { a -> subjects.firstOrNull { it.id == a.subjectId }?.let { a to it } }.minByOrNull { it.first.evaluationDateEpochDay!! }
    val clp = NumberFormat.getCurrencyInstance(Locale.forLanguageTag("es-CL"))

    LazyColumn(Modifier.fillMaxSize().padding(contentPadding), contentPadding = PaddingValues(horizontal = 20.dp, vertical = 22.dp), verticalArrangement = Arrangement.spacedBy(15.dp)) {
        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(greeting(now.hour), style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.SemiBold)
                    Text("Hoy, a tu ritmo.", style = MaterialTheme.typography.headlineLarge, fontWeight = FontWeight.Medium)
                    Text(now.format(DateTimeFormatter.ofPattern("EEEE d 'de' MMMM", Locale.forLanguageTag("es-CL"))).replaceFirstChar { it.uppercase() }, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                IconButton(onClick = { now = ZonedDateTime.now() }) { Icon(Icons.Outlined.CalendarMonth, "Volver a hoy", tint = MaterialTheme.colorScheme.primary) }
                IconButton(onClick = onOpenSettings) { Icon(Icons.Outlined.Settings, "Ajustes", tint = MaterialTheme.colorScheme.onSurfaceVariant) }
            }
        }
        item {
            Card(Modifier.fillMaxWidth(), shape = RoundedCornerShape(19.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                Column(Modifier.padding(17.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) { Text("Tu día", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.SemiBold); Text(if (progress.total == 0) "Sin tareas programadas" else "${progress.completed} de ${progress.total} tareas completadas", color = MaterialTheme.colorScheme.onSurfaceVariant) }
                        Text("${progress.percent}%", style = MaterialTheme.typography.headlineSmall, color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.SemiBold)
                    }
                    val trackColor = MaterialTheme.colorScheme.surfaceVariant
                    val progressColor = MaterialTheme.colorScheme.primary
                    Canvas(Modifier.fillMaxWidth().height(6.dp)) {
                        val centerY = size.height / 2
                        drawLine(trackColor, Offset(0f, centerY), Offset(size.width, centerY), size.height, cap = StrokeCap.Round)
                        val end = size.width * (progress.percent / 100f)
                        if (end > 0f) drawLine(progressColor, Offset(0f, centerY), Offset(end, centerY), size.height, cap = StrokeCap.Round)
                    }
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) { SmallMetric("${todayTasks.size} programadas"); SmallMetric("${progress.pending} pendientes"); SmallMetric("${lateTasks.size} atrasadas", if (lateTasks.isNotEmpty()) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant) }
                    Text(when { progress.total == 0 -> "Puedes dejar espacio para lo que venga."; progress.pending == 0 -> "Terminaste tus tareas de hoy."; progress.completed == 0 -> "Empieza por lo que más importa."; else -> "Vas avanzando. Sigue a tu ritmo." }, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
        item { CheckInCard(now, checkIns.filter { it.dateEpochDay == today.toEpochDay() }, { slot -> onOpenCheckIn(today.toEpochDay(), slot) }) }
        item { Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) { Text("Agenda", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.SemiBold); Text("${todayTasks.size} tareas · ${todayEvents.size} eventos", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant) }
            FilledTonalIconButton(onClick = { taskEdit = null; taskDialog = true }) { Icon(Icons.Outlined.Add, "Nueva tarea") }; Spacer(Modifier.width(6.dp)); FilledTonalIconButton(onClick = { eventEdit = null; eventDialog = true }) { Icon(Icons.Outlined.Event, "Nuevo evento") }
        } }
        if (next != null) item {
            val remaining = next.startMillis - now.toInstant().toEpochMilli()
            val remainingHours = Duration.ofMillis(remaining).toHours()
            val eta = when {
                remaining < 60_000 -> "Ahora"
                remaining < 3_600_000 -> "En ${remaining / 60_000} min"
                entryDate(next, zone) == today -> "En ${remainingHours} h ${(remaining % 3_600_000) / 60_000} min"
                entryDate(next, zone) == today.plusDays(1) -> "Mañana · en ${remainingHours} h"
                else -> "En ${Duration.ofMillis(remaining).toDays()} días · ${clock(next.startMillis, zone)}"
            }
            Card(Modifier.fillMaxWidth().clickable { selected = next }, shape = RoundedCornerShape(16.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)) {
                Row(Modifier.padding(horizontal = 15.dp, vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                    Icon(if (next is TodayAgendaEntry.EventEntry) Icons.Outlined.Event else Icons.Outlined.Alarm, null, tint = MaterialTheme.colorScheme.onPrimaryContainer)
                    Column(Modifier.padding(start = 10.dp).weight(1f)) { Text("A continuación · $eta", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onPrimaryContainer); Text(entryTitle(next), fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.onPrimaryContainer) }
                    Text(clock(next.startMillis, zone), color = MaterialTheme.colorScheme.onPrimaryContainer)
                }
            }
        }
        if (agenda.isEmpty()) item { EmptyState("Sin actividades con horario", "Tus tareas sin hora aparecen más abajo.") }
        items(agenda, key = { entryKey(it) }) { entry ->
            AgendaRow(entry, reminders.count { r -> r.targetId == entryId(entry) && r.targetType == if (entry is TodayAgendaEntry.EventEntry) "EVENT" else "TASK" }, { selected = entry },
                { organization.setOccurrence(TaskOccurrenceEntity(it.row.task.id, today.toEpochDay(), true)) },
                { item -> when (item) { is TodayAgendaEntry.TaskEntry -> { taskEdit = item.row.task; taskDialog = true }; is TodayAgendaEntry.EventEntry -> { eventEdit = item.row.event; eventDialog = true } } })
        }
        val untimed = todayTasks.filter { it.task.dueTimeMinutes == null }
        if (untimed.isNotEmpty()) item { Text("Sin horario", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold) }
        items(untimed, key = { "untimed:${it.task.id}:${it.date.toEpochDay()}" }) { row -> TaskRow(row, reminders.count { it.targetType == "TASK" && it.targetId == row.task.id }, { selected = TodayAgendaEntry.TaskEntry(row, Long.MAX_VALUE) }, { organization.setOccurrence(TaskOccurrenceEntity(row.task.id, today.toEpochDay(), !row.completed)) }, { taskEdit = row.task; taskDialog = true }) }
        if (lateTasks.isNotEmpty()) item { Text("Atrasadas", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.error) }
        items(lateTasks, key = { "late:${it.task.id}:${it.date.toEpochDay()}" }) { row -> TaskRow(row, reminders.count { it.targetType == "TASK" && it.targetId == row.task.id }, { selectedLate = row }, { organization.setOccurrence(TaskOccurrenceEntity(row.task.id, row.date.toEpochDay(), true)) }, { taskEdit = row.task; taskDialog = true }, overdue = true) }
        item {
            Column(verticalArrangement = Arrangement.spacedBy(9.dp)) {
                Text("Tus espacios", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.SemiBold)
                SummaryRow("Universidad", if (subjects.isEmpty()) "Sin asignaturas todavía" else "${subjects.size} ${if (subjects.size == 1) "asignatura" else "asignaturas"}", nextAssessment?.let { "Próxima: ${it.first.name} · ${LocalDate.ofEpochDay(it.first.evaluationDateEpochDay!!).format(DateTimeFormatter.ofPattern("d MMM", Locale.forLanguageTag("es-CL")))}" } ?: "Sin evaluaciones próximas", { onOpenModule(0) })
                SummaryRow("Finanzas", clp.format(balance), if (activeGoals.isEmpty()) "${wallets.size} cuentas · Sin objetivos" else "${activeGoals.size} objetivos · ${clp.format(saved)} ahorrados", { onOpenModule(1) })
                SummaryRow("Progreso físico", if (todayRoutines.isEmpty()) "Descanso" else todayRoutines.joinToString(" · ") { it.name }, if (todayRoutines.isEmpty()) "Sin rutinas programadas" else if (sessionCount > 0) "$sessionCount sesión(es) completada(s) hoy" else "Rutina para hoy", { onOpenModule(4) })
                SummaryRow("Organizar", "Calendario y pendientes", "Ver o planificar otros días", { onOpenModule(3) })
            }
        }
    }
    if (taskDialog) TaskEditor(taskEdit, today, { taskDialog = false }, { organization.saveTask(it); taskDialog = false })
    if (eventDialog) EventEditor(eventEdit, today, now, { eventDialog = false }, { organization.saveEvent(it); eventDialog = false })
    selected?.let { item -> Details(item, reminders.count { it.targetId == entryId(item) && it.targetType == if (item is TodayAgendaEntry.EventEntry) "EVENT" else "TASK" }, { selected = null }, {
        when (item) { is TodayAgendaEntry.TaskEntry -> { taskEdit = item.row.task; taskDialog = true }; is TodayAgendaEntry.EventEntry -> { eventEdit = item.row.event; eventDialog = true } }; selected = null
    }, { when (item) { is TodayAgendaEntry.TaskEntry -> deleteTask = item.row.task; is TodayAgendaEntry.EventEntry -> deleteEvent = item.row.event }; selected = null }, {
        if (item is TodayAgendaEntry.TaskEntry) organization.setOccurrence(TaskOccurrenceEntity(item.row.task.id, item.row.date.toEpochDay(), !item.row.completed)); selected = null
    }) }
    selectedLate?.let { row -> AlertDialog(onDismissRequest = { selectedLate = null }, title = { Text(row.task.title) }, text = { Text("Vencía el ${dayLabel(row.date)}${if (row.task.description.isNotBlank()) "\n\n${row.task.description}" else ""}") }, confirmButton = { TextButton(onClick = { taskEdit = row.task; taskDialog = true; selectedLate = null }) { Text("Editar") } }, dismissButton = { TextButton(onClick = { selectedLate = null }) { Text("Cerrar") } }) }
    deleteTask?.let { task -> AlertDialog(onDismissRequest = { deleteTask = null }, title = { Text("Eliminar tarea") }, text = { Text("Se quitará de tus pendientes y su historial se conservará.") }, confirmButton = { TextButton(onClick = { organization.deleteTask(task); deleteTask = null }) { Text("Eliminar") } }, dismissButton = { TextButton(onClick = { deleteTask = null }) { Text("Cancelar") } }) }
    deleteEvent?.let { event -> AlertDialog(onDismissRequest = { deleteEvent = null }, title = { Text("Eliminar evento") }, text = { Text("Se eliminará el evento y se cancelarán sus recordatorios.") }, confirmButton = { TextButton(onClick = { organization.deleteEvent(event); deleteEvent = null }) { Text("Eliminar") } }, dismissButton = { TextButton(onClick = { deleteEvent = null }) { Text("Cancelar") } }) }
}

@Composable private fun SmallMetric(text: String, color: Color = MaterialTheme.colorScheme.onSurfaceVariant) { Text(text, style = MaterialTheme.typography.labelSmall, color = color) }

@Composable private fun AgendaRow(entry: TodayAgendaEntry, reminders: Int, click: () -> Unit, complete: (TodayAgendaEntry.TaskEntry) -> Unit, edit: (TodayAgendaEntry) -> Unit) {
    when (entry) {
        is TodayAgendaEntry.TaskEntry -> TaskRow(entry.row, reminders, click, { complete(entry) }, { edit(entry) })
        is TodayAgendaEntry.EventEntry -> EventRow(entry.row, reminders, click, { edit(entry) })
    }
}

@Composable private fun TaskRow(row: TodayTask, reminders: Int, click: () -> Unit, complete: () -> Unit, edit: () -> Unit, overdue: Boolean = false) {
    Card(Modifier.fillMaxWidth(), shape = RoundedCornerShape(16.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
        Row(Modifier.padding(horizontal = 4.dp, vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = complete) { Icon(if (row.completed) Icons.Outlined.CheckCircle else Icons.Outlined.RadioButtonUnchecked, if (row.completed) "Completada" else "Completar", tint = if (row.completed) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant) }
            Column(Modifier.weight(1f).clickable(onClick = click).padding(vertical = 5.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) { Box(Modifier.size(6.dp).background(if (overdue) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary, CircleShape)); Text(row.task.title, fontWeight = FontWeight.SemiBold, color = if (row.completed) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface) }
                Text(buildString { if (row.task.dueTimeMinutes != null) append("${row.task.dueTimeMinutes / 60}:${"%02d".format(row.task.dueTimeMinutes % 60)} · "); append(priorityName(row.task.priority)); if (overdue) append(" · Vencida ${dayLabel(row.date)}"); if (row.completed) append(" · Completada") }, style = MaterialTheme.typography.bodySmall, color = if (overdue) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant)
                if (row.task.description.isNotBlank()) Text(row.task.description, maxLines = 1, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            if (reminders > 0) Icon(Icons.Outlined.Alarm, "$reminders recordatorios", Modifier.padding(end = 5.dp), tint = MaterialTheme.colorScheme.primary)
            IconButton(onClick = edit) { Icon(Icons.Outlined.Edit, "Editar") }
        }
    }
}

@Composable private fun EventRow(row: TodayEvent, reminders: Int, click: () -> Unit, edit: () -> Unit) {
    Card(Modifier.fillMaxWidth().clickable(onClick = click), shape = RoundedCornerShape(16.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = .55f))) {
        Row(Modifier.padding(start = 13.dp, end = 5.dp, top = 10.dp, bottom = 10.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.padding(end = 10.dp).size(4.dp, 40.dp).background(MaterialTheme.colorScheme.tertiary, RoundedCornerShape(4.dp)))
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text(row.event.title, fontWeight = FontWeight.SemiBold)
                Text(if (row.endsAt == null) clock(row.startsAt.toInstant().toEpochMilli(), row.startsAt.zone) else "${clock(row.startsAt.toInstant().toEpochMilli(), row.startsAt.zone)}–${clock(row.endsAt.toInstant().toEpochMilli(), row.endsAt.zone)}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.tertiary)
                if (row.event.description.isNotBlank()) Text(row.event.description, maxLines = 1, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                if (reminders > 0) Text(if (reminders == 1) "Recordatorio asociado" else "$reminders recordatorios", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
            }
            IconButton(onClick = edit) { Icon(Icons.Outlined.Edit, "Editar evento") }
        }
    }
}

@Composable private fun SummaryRow(title: String, value: String, detail: String, onClick: () -> Unit) {
    Card(Modifier.fillMaxWidth().clickable(onClick = onClick), shape = RoundedCornerShape(15.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
        Row(Modifier.padding(horizontal = 15.dp, vertical = 11.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) { Text(title, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary); Text(value, fontWeight = FontWeight.SemiBold); Text(detail, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1) }
            Icon(Icons.Outlined.ChevronRight, null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable private fun EmptyState(title: String, detail: String) {
    Card(Modifier.fillMaxWidth(), shape = RoundedCornerShape(17.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) { Column(Modifier.padding(17.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) { Text(title, fontWeight = FontWeight.SemiBold); Text(detail, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant) } }
}

@Composable private fun Details(entry: TodayAgendaEntry, reminderCount: Int, dismiss: () -> Unit, edit: () -> Unit, delete: () -> Unit, toggle: () -> Unit) {
    val task = entry as? TodayAgendaEntry.TaskEntry
    val description = when (entry) { is TodayAgendaEntry.TaskEntry -> entry.row.task.description; is TodayAgendaEntry.EventEntry -> entry.row.event.description }
    val metadata = when (entry) {
        is TodayAgendaEntry.TaskEntry -> "${dayLabel(entry.row.date)}${entry.row.task.dueTimeMinutes?.let { " · %02d:%02d".format(it / 60, it % 60) } ?: " · Sin horario"} · ${priorityName(entry.row.task.priority)}"
        is TodayAgendaEntry.EventEntry -> "${dayLabel(entry.row.startsAt.toLocalDate())} · ${clock(entry.startMillis, entry.row.startsAt.zone)}${entry.row.endsAt?.let { "–${clock(it.toInstant().toEpochMilli(), it.zone)}" } ?: ""}"
    }
    AlertDialog(onDismissRequest = dismiss, title = { Text(entryTitle(entry)) }, text = { Column(verticalArrangement = Arrangement.spacedBy(8.dp)) { Text(metadata, color = MaterialTheme.colorScheme.primary); if (description.isNotBlank()) Text(description); if (reminderCount > 0) Text("$reminderCount recordatorio(s) asociado(s)", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant); if (task?.row?.completed == true) Text("Completada", color = MaterialTheme.colorScheme.primary) } }, confirmButton = { TextButton(onClick = edit) { Text("Editar") } }, dismissButton = { Row { if (task != null) TextButton(onClick = toggle) { Text(if (task.row.completed) "Reabrir" else "Completar") }; TextButton(onClick = delete) { Text("Eliminar") }; TextButton(onClick = dismiss) { Text("Cerrar") } } })
}

@Composable private fun TaskEditor(task: TaskEntity?, today: LocalDate, dismiss: () -> Unit, save: (TaskEntity) -> Unit) {
    var title by remember(task?.id) { mutableStateOf(task?.title.orEmpty()) }; var description by remember(task?.id) { mutableStateOf(task?.description.orEmpty()) }
    var date by remember(task?.id) { mutableStateOf(task?.dueDateEpochDay?.let(LocalDate::ofEpochDay) ?: today) }
    var time by remember(task?.id) { mutableStateOf(task?.dueTimeMinutes?.let { "%02d:%02d".format(it / 60, it % 60) }.orEmpty()) }
    var priority by remember(task?.id) { mutableIntStateOf(task?.priority ?: 1) }; var repeat by remember(task?.id) { mutableStateOf(task?.repeatWeekly ?: false) }
    var showDate by remember { mutableStateOf(false) }; var showPriority by remember { mutableStateOf(false) }; val validTime = time.isBlank() || runCatching { LocalTime.parse(time) }.isSuccess
    AlertDialog(onDismissRequest = dismiss, title = { Text(if (task == null) "Nueva tarea" else "Editar tarea") }, text = { Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
        OutlinedTextField(title, { title = it }, label = { Text("Título") }, singleLine = true); OutlinedTextField(description, { description = it }, label = { Text("Descripción opcional") }, minLines = 2)
        OutlinedButton(onClick = { showDate = true }) { Text("Fecha límite: ${dayLabel(date)}") }; OutlinedTextField(time, { time = it }, label = { Text("Hora opcional (HH:mm)") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), singleLine = true, isError = !validTime)
        TextButton(onClick = { showPriority = true }) { Text("Prioridad: ${priorityName(priority)}") }; DropdownMenu(showPriority, { showPriority = false }) { listOf(2 to "Alta", 1 to "Media", 0 to "Baja").forEach { (p, name) -> DropdownMenuItem(text = { Text(name) }, onClick = { priority = p; showPriority = false }) } }
        Row(verticalAlignment = Alignment.CenterVertically) { Checkbox(repeat, { repeat = it }); Text("Repetir cada semana") }
    } }, confirmButton = { TextButton(enabled = title.isNotBlank() && validTime, onClick = { val minutes = time.takeIf(String::isNotBlank)?.let { LocalTime.parse(it).let { t -> t.hour * 60 + t.minute } }; save(TaskEntity(task?.id ?: UUID.randomUUID().toString(), title.trim(), description.trim(), date.toEpochDay(), priority, repeat, task?.createdAtMillis ?: System.currentTimeMillis(), minutes, task?.archived ?: false)); dismiss() }) { Text("Guardar") } }, dismissButton = { TextButton(onClick = dismiss) { Text("Cancelar") } })
    if (showDate) DateDialog(date, { showDate = false }) { date = it; showDate = false }
}

@Composable private fun EventEditor(event: EventEntity?, today: LocalDate, now: ZonedDateTime, dismiss: () -> Unit, save: (EventEntity) -> Unit) {
    val zone = now.zone; val oldStart = event?.startsAtMillis?.let { Instant.ofEpochMilli(it).atZone(zone) }
    var title by remember(event?.id) { mutableStateOf(event?.title.orEmpty()) }; var description by remember(event?.id) { mutableStateOf(event?.description.orEmpty()) }; var location by remember(event?.id) { mutableStateOf(event?.location.orEmpty()) }
    var date by remember(event?.id) { mutableStateOf(oldStart?.toLocalDate() ?: today) }; var time by remember(event?.id) { mutableStateOf(oldStart?.toLocalTime()?.format(DateTimeFormatter.ofPattern("HH:mm")) ?: now.toLocalTime().withSecond(0).withNano(0).format(DateTimeFormatter.ofPattern("HH:mm"))) }
    var endDate by remember(event?.id) { mutableStateOf(event?.endsAtMillis?.let { Instant.ofEpochMilli(it).atZone(zone).toLocalDate() } ?: oldStart?.toLocalDate() ?: today) }
    var endTime by remember(event?.id) { mutableStateOf(event?.endsAtMillis?.let { Instant.ofEpochMilli(it).atZone(zone).toLocalTime().format(DateTimeFormatter.ofPattern("HH:mm")) }.orEmpty()) }
    var repeat by remember(event?.id) { mutableStateOf(event?.repeatWeekly ?: false) }; var showDate by remember { mutableStateOf(false) }; var showEndDate by remember { mutableStateOf(false) }
    val valid = runCatching { val start = date.atTime(LocalTime.parse(time)); if (endTime.isNotBlank() && endDate.atTime(LocalTime.parse(endTime)).isBefore(start)) error("Término anterior al inicio") }.isSuccess
    AlertDialog(onDismissRequest = dismiss, title = { Text(if (event == null) "Nuevo evento" else "Editar evento") }, text = { Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
        OutlinedTextField(title, { title = it }, label = { Text("Título") }, singleLine = true); OutlinedTextField(description, { description = it }, label = { Text("Descripción opcional") }, minLines = 2); OutlinedTextField(location, { location = it }, label = { Text("Lugar opcional") }, singleLine = true)
        OutlinedButton(onClick = { showDate = true }) { Text("Inicio: ${dayLabel(date)}") }; OutlinedTextField(time, { time = it }, label = { Text("Hora de inicio (HH:mm)") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), singleLine = true, isError = !valid)
        OutlinedButton(onClick = { showEndDate = true }) { Text("Fecha de término: ${dayLabel(endDate)}") }; OutlinedTextField(endTime, { endTime = it }, label = { Text("Hora de término opcional") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), singleLine = true, isError = !valid)
        Row(verticalAlignment = Alignment.CenterVertically) { Checkbox(repeat, { repeat = it }); Text("Repetir cada semana") }
    } }, confirmButton = { TextButton(enabled = title.isNotBlank() && valid, onClick = { val start = date.atTime(LocalTime.parse(time)).atZone(zone).toInstant().toEpochMilli(); val end = endTime.takeIf(String::isNotBlank)?.let { endDate.atTime(LocalTime.parse(it)).atZone(zone).toInstant().toEpochMilli() }; save(EventEntity(event?.id ?: UUID.randomUUID().toString(), title.trim(), description.trim(), location.trim(), start, repeat, event?.createdAtMillis ?: System.currentTimeMillis(), end)); dismiss() }) { Text("Guardar") } }, dismissButton = { TextButton(onClick = dismiss) { Text("Cancelar") } })
    if (showDate) DateDialog(date, { showDate = false }) { date = it; showDate = false }
    if (showEndDate) DateDialog(endDate, { showEndDate = false }) { endDate = it; showEndDate = false }
}

@Composable private fun DateDialog(initial: LocalDate, dismiss: () -> Unit, select: (LocalDate) -> Unit) {
    val state = rememberDatePickerState(initialSelectedDateMillis = initial.atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli())
    DatePickerDialog(onDismissRequest = dismiss, confirmButton = { TextButton(onClick = { state.selectedDateMillis?.let { select(Instant.ofEpochMilli(it).atZone(ZoneOffset.UTC).toLocalDate()) } ?: dismiss() }) { Text("Elegir") } }, dismissButton = { TextButton(onClick = dismiss) { Text("Cancelar") } }) { DatePicker(state) }
}

private fun entryId(entry: TodayAgendaEntry) = when (entry) { is TodayAgendaEntry.TaskEntry -> entry.row.task.id; is TodayAgendaEntry.EventEntry -> entry.row.event.id }
private fun entryKey(entry: TodayAgendaEntry) = "${if (entry is TodayAgendaEntry.TaskEntry) "task" else "event"}:${entryId(entry)}:${entry.startMillis}"
private fun entryTitle(entry: TodayAgendaEntry) = when (entry) { is TodayAgendaEntry.TaskEntry -> entry.row.task.title; is TodayAgendaEntry.EventEntry -> entry.row.event.title }
private fun entryDate(entry: TodayAgendaEntry, zone: ZoneId) = when (entry) { is TodayAgendaEntry.TaskEntry -> entry.row.date; is TodayAgendaEntry.EventEntry -> entry.startMillis.let { Instant.ofEpochMilli(it).atZone(zone).toLocalDate() } }
private fun clock(millis: Long, zone: ZoneId) = Instant.ofEpochMilli(millis).atZone(zone).format(DateTimeFormatter.ofPattern("HH:mm"))
private fun dayLabel(date: LocalDate) = date.format(DateTimeFormatter.ofPattern("d MMM", Locale.forLanguageTag("es-CL"))).replaceFirstChar { it.uppercase() }
private fun priorityName(p: Int) = when (p) { 2 -> "Prioridad alta"; 0 -> "Prioridad baja"; else -> "Prioridad media" }
private fun greeting(hour: Int) = when (hour) { in 5..11 -> "BUENOS DÍAS"; in 12..19 -> "BUENAS TARDES"; else -> "BUENAS NOCHES" }

@Composable private fun CheckInCard(now: ZonedDateTime, todays: List<DailyCheckInEntity>, onOpen: (CheckInSlot) -> Unit) {
    Card(Modifier.fillMaxWidth(), shape = RoundedCornerShape(19.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
        Column(Modifier.padding(horizontal = 17.dp, vertical = 12.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text("Registro diario", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.SemiBold)
            CheckInSlot.entries.forEach { slot ->
                val entry = todays.firstOrNull { it.slot == slot.key }
                val status = CheckInRules.status(now, slot, entry?.answer)
                val label = when (status) {
                    SlotStatus.ANSWERED_YES -> if (entry?.linkedId != null) "Sí · registrado" else "Sí"
                    SlotStatus.ANSWERED_NO -> "No"
                    SlotStatus.DUE -> "Pendiente de responder"
                    SlotStatus.UPCOMING -> "Aviso a las ${slot.clock}"
                }
                Row(Modifier.fillMaxWidth().clickable(enabled = status != SlotStatus.UPCOMING) { onOpen(slot) }.padding(vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        if (status == SlotStatus.ANSWERED_YES || status == SlotStatus.ANSWERED_NO) Icons.Outlined.CheckCircle else Icons.Outlined.RadioButtonUnchecked, null,
                        tint = if (status == SlotStatus.DUE) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Column(Modifier.padding(start = 12.dp).weight(1f)) {
                        Text(slot.clock, fontWeight = FontWeight.SemiBold)
                        Text(label, style = MaterialTheme.typography.bodySmall, color = if (status == SlotStatus.DUE) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    if (status != SlotStatus.UPCOMING) Icon(Icons.Outlined.ChevronRight, null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
    }
}
