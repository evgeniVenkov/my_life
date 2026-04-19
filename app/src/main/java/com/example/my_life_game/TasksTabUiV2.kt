package com.example.my_life_game


import android.app.DatePickerDialog
import android.app.TimePickerDialog
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.example.my_life_game.data.HabitEntity
import com.example.my_life_game.data.HabitLogEntity
import com.example.my_life_game.data.TaskCategoryEntity
import com.example.my_life_game.data.TodoTaskEntity
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import kotlin.math.max
import kotlin.math.roundToInt

private enum class TaskFilterV2 { ALL, OPEN, DONE, OVERDUE }
private enum class HabitCalendarModeV2 { WEEK, MONTH }
private enum class TasksWindowV2 { TASKS, HABITS, ALL_TASKS }
private const val UNCATEGORIZED_TASK_FILTER_ID = -1L
private val deadlineFormatter: DateTimeFormatter = DateTimeFormatter.ofPattern("dd.MM.yyyy HH:mm")
private val categoryPalette = listOf("#1DB954", "#57C7FF", "#FFB020", "#FF6B6B", "#B388FF", "#4DB6AC")

@Composable
fun TasksModernScreenV2(state: UiState, vm: LifeGameViewModel) {
    val categoryById = remember(state.taskCategories) { state.taskCategories.associateBy { it.id } }
    val today = LocalDate.now()
    val todayKey = today.toString()
    val doneTodayByHabitId = remember(state.habitLogs, todayKey) { state.habitLogs.filter { it.doneDate == todayKey }.associateBy { it.habitId } }

    var tasksWindow by rememberSaveable { mutableStateOf(TasksWindowV2.TASKS) }
    var filter by rememberSaveable { mutableStateOf(TaskFilterV2.ALL) }
    var categoryFilterId by rememberSaveable { mutableStateOf<Long?>(null) }
    var calendarMode by rememberSaveable { mutableStateOf(HabitCalendarModeV2.WEEK) }
    var showAddTask by rememberSaveable { mutableStateOf(false) }
    var showAddHabit by rememberSaveable { mutableStateOf(false) }
    var showCategoryDialog by rememberSaveable { mutableStateOf(false) }
    var showCharts by rememberSaveable { mutableStateOf(false) }
    var editingTask by remember { mutableStateOf<TodoTaskEntity?>(null) }
    var editingHabit by remember { mutableStateOf<HabitEntity?>(null) }
    var confirmAddTimeTask by remember { mutableStateOf<TodoTaskEntity?>(null) }
    var pickTimeRangeTask by remember { mutableStateOf<TodoTaskEntity?>(null) }
    var completionStartMinute by rememberSaveable { mutableStateOf(9 * 60) }
    var completionEndMinute by rememberSaveable { mutableStateOf(10 * 60) }

    val todayOpenTasks = remember(state.todoTasks, today) {
        state.todoTasks.filter { task ->
            if (task.isDone) return@filter false
            val deadline = task.deadlineAtMillis ?: return@filter false
            val day = Instant.ofEpochMilli(deadline).atZone(ZoneId.systemDefault()).toLocalDate()
            day == today
        }
    }

    val onTaskToggle: (TodoTaskEntity, Boolean) -> Unit = { task, done ->
        if (!done) {
            vm.toggleTodoDone(task.id, false)
        } else {
            vm.toggleTodoDone(task.id, true)
            val now = LocalDateTime.now()
            val end = (now.hour * 60 + now.minute).coerceIn(1, 1440)
            completionEndMinute = end
            completionStartMinute = (end - 60).coerceAtLeast(0)
            confirmAddTimeTask = task
        }
    }

    if (showAddTask) {
        TodoTaskDialog(
            title = "Новая задача",
            categories = state.taskCategories,
            initialTask = null,
            onDismiss = { showAddTask = false },
            onConfirm = { t, n, c, d, r -> vm.addTodoTask(t, n, c, d, r); showAddTask = false }
        )
    }
    if (showAddHabit) {
        HabitDialog(
            title = "Новая привычка",
            initialHabit = null,
            onDismiss = { showAddHabit = false },
            onConfirm = { t, n, f, i, w, rem -> vm.addHabit(t, n, null, f, i, w, rem); showAddHabit = false }
        )
    }
    if (showCategoryDialog) {
        CategoryManagerDialog(
            categories = state.taskCategories,
            onDismiss = { showCategoryDialog = false },
            onAdd = vm::addTaskCategory,
            onSave = vm::saveTaskCategory,
            onDelete = vm::deleteTaskCategory
        )
    }
    editingTask?.let { task ->
        TodoTaskDialog(
            title = "Редактирование задачи",
            categories = state.taskCategories,
            initialTask = task,
            onDismiss = { editingTask = null },
            onConfirm = { t, n, c, d, r ->
                vm.saveTodoTask(task.copy(title = t, note = n, categoryId = c, deadlineAtMillis = d, reminderMinutesBefore = r, reminderSentForDeadlineMillis = null))
                editingTask = null
            }
        )
    }
    editingHabit?.let { habit ->
        HabitDialog(
            title = "Редактирование привычки",
            initialHabit = habit,
            onDismiss = { editingHabit = null },
            onConfirm = { t, n, f, i, w, rem ->
                vm.saveHabit(habit.copy(title = t, note = n, categoryId = null, frequencyType = f, intervalDays = i, daysOfWeekCsv = w, remindersEnabled = rem))
                editingHabit = null
            }
        )
    }

    if (tasksWindow == TasksWindowV2.ALL_TASKS) {
        AllTasksWindowV2(
            tasks = state.todoTasks,
            categoryById = categoryById,
            filter = filter,
            onFilterChange = { filter = it },
            categoryFilterId = categoryFilterId,
            onCategoryFilterChange = { categoryFilterId = it },
            onBack = { tasksWindow = TasksWindowV2.TASKS },
            onEdit = { editingTask = it },
            onToggle = onTaskToggle,
            onDelete = { task -> vm.deleteTodoTask(task.id) }
        )
    } else if (tasksWindow == TasksWindowV2.TASKS) {
        LazyColumn(modifier = Modifier.background(Color(0xFF111111)).fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            item {
                TaskStatsHeader(
                    taskStats = state.taskStats,
                    habitStats = state.habitStats,
                    onTasksClick = {},
                    onHabitsClick = { tasksWindow = TasksWindowV2.HABITS }
                )
            }
            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = Color(0xFF1A1A1A)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { tasksWindow = TasksWindowV2.HABITS }
                ) {
                    Column(Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("Окно задач", color = Color.White, fontWeight = FontWeight.Bold)
                        Text("Тапни по этому окну, чтобы перейти к привычкам", color = Color(0xFF9E9E9E))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(onClick = { showAddTask = true }, modifier = Modifier.weight(1f)) { Text("+ Задача") }
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(onClick = { showCategoryDialog = true }, modifier = Modifier.weight(1f)) { Text("Категории") }
                            Button(onClick = { showCharts = true }, modifier = Modifier.weight(1f)) { Text("Графики") }
                        }
                        Button(onClick = { tasksWindow = TasksWindowV2.ALL_TASKS }, modifier = Modifier.fillMaxWidth()) { Text("Все задачи") }
                    }
                }
            }
            item {
                Card(colors = CardDefaults.cardColors(containerColor = Color(0xFF1A1A1A))) {
                    Column(Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("Задачи на сегодня", color = Color.White, fontWeight = FontWeight.Bold)
                        Text("Показаны только открытые задачи с дедлайном на сегодня.", color = Color(0xFF9E9E9E))
                    }
                }
            }
            if (todayOpenTasks.isEmpty()) {
                item {
                    Card(colors = CardDefaults.cardColors(containerColor = Color(0xFF1A1A1A))) {
                        Column(Modifier.padding(10.dp)) {
                            Text("На сегодня открытых задач нет.", color = Color(0xFFBDBDBD))
                        }
                    }
                }
            }
            items(todayOpenTasks, key = { "task_${it.id}" }) { task ->
                val cat = task.categoryId?.let { categoryById[it] }
                TodoSwipeRow(
                    task = task,
                    categoryName = cat?.name.orEmpty(),
                    categoryColor = cat?.colorHex.orEmpty(),
                    onToggle = { onTaskToggle(task, it) },
                    onEdit = { editingTask = task },
                    onDelete = { vm.deleteTodoTask(task.id) }
                )
            }
        }
    } else {
        LazyColumn(modifier = Modifier.background(Color(0xFF111111)).fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            item {
                TaskStatsHeader(
                    taskStats = state.taskStats,
                    habitStats = state.habitStats,
                    onTasksClick = { tasksWindow = TasksWindowV2.TASKS },
                    onHabitsClick = {}
                )
            }
            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = Color(0xFF1A1A1A)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { tasksWindow = TasksWindowV2.TASKS }
                ) {
                    Column(Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("Окно привычек", color = Color.White, fontWeight = FontWeight.Bold)
                        Text("Тапни по этому окну, чтобы перейти к задачам", color = Color(0xFF9E9E9E))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(onClick = { showAddHabit = true }, modifier = Modifier.weight(1f)) { Text("+ Привычка") }
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(onClick = { showCharts = true }, modifier = Modifier.weight(1f)) { Text("Графики") }
                        }
                    }
                }
            }
            item {
                Card(colors = CardDefaults.cardColors(containerColor = Color(0xFF1A1A1A))) {
                    Column(Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("Календарь привычек", color = Color.White, fontWeight = FontWeight.Bold)
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            FilterChip("Неделя", calendarMode == HabitCalendarModeV2.WEEK) { calendarMode = HabitCalendarModeV2.WEEK }
                            FilterChip("Месяц", calendarMode == HabitCalendarModeV2.MONTH) { calendarMode = HabitCalendarModeV2.MONTH }
                        }
                    }
                }
            }
            item {
                HabitCalendar(
                    habits = state.habits,
                    logs = state.habitLogs,
                    mode = calendarMode,
                    onEditHabit = { editingHabit = it },
                    onDeleteHabit = { vm.deleteHabit(it.id) },
                    onToggleDate = { habit, date, done -> if (done) vm.markHabitDone(habit.id, date) else vm.unmarkHabitDone(habit.id, date) }
                )
            }
            items(state.habits, key = { "habit_${it.id}" }) { habit ->
                HabitRow(
                    habit = habit,
                    doneToday = doneTodayByHabitId[habit.id] != null,
                    dueToday = isHabitDueOnDate(habit, today),
                    streak = calculateHabitStreak(habit.id, state.habitLogs),
                    onToggleToday = { vm.toggleHabitDoneToday(habit.id, it) },
                    onEdit = { editingHabit = habit },
                    onDelete = { vm.deleteHabit(habit.id) }
                )
            }
        }
    }
    if (showCharts) {
        AlertDialog(
            onDismissRequest = { showCharts = false },
            title = { Text("Графики прогресса") },
            text = { ProgressChartsCanvas(state.todoTasks, state.habitLogs) },
            confirmButton = { TextButton(onClick = { showCharts = false }) { Text("Закрыть") } },
            dismissButton = {}
        )
    }

    confirmAddTimeTask?.let { task ->
        AlertDialog(
            onDismissRequest = { confirmAddTimeTask = null },
            title = { Text("Добавить во вкладку Время?") },
            text = { Text("Задача «${task.title}» выполнена. Добавить запись о выполнении во вкладку Время?") },
            confirmButton = {
                Button(onClick = {
                    pickTimeRangeTask = task
                    confirmAddTimeTask = null
                }) { Text("Да") }
            },
            dismissButton = {
                TextButton(onClick = { confirmAddTimeTask = null }) { Text("Нет") }
            }
        )
    }

    pickTimeRangeTask?.let { task ->
        TaskCompletionTimeRangeDialog(
            task = task,
            initialStartMinute = completionStartMinute,
            initialEndMinute = completionEndMinute,
            onDismiss = { pickTimeRangeTask = null },
            onConfirm = { start, end ->
                vm.addTimeEntry(
                    date = LocalDate.now().toString(),
                    startMinute = start,
                    endMinute = end,
                    activity = "Задача: ${task.title}"
                )
                pickTimeRangeTask = null
            }
        )
    }
}

@Composable
private fun AllTasksWindowV2(
    tasks: List<TodoTaskEntity>,
    categoryById: Map<Long, TaskCategoryEntity>,
    filter: TaskFilterV2,
    onFilterChange: (TaskFilterV2) -> Unit,
    categoryFilterId: Long?,
    onCategoryFilterChange: (Long?) -> Unit,
    onBack: () -> Unit,
    onEdit: (TodoTaskEntity) -> Unit,
    onToggle: (TodoTaskEntity, Boolean) -> Unit,
    onDelete: (TodoTaskEntity) -> Unit
) {
    val categoryOptions = remember(categoryById) {
        categoryById.values.sortedBy { it.name.lowercase() }
    }
    var showFilters by rememberSaveable { mutableStateOf(false) }
    val statusFilterLabel = when (filter) {
        TaskFilterV2.ALL -> "Все"
        TaskFilterV2.OPEN -> "Открытые"
        TaskFilterV2.DONE -> "Выполненные"
        TaskFilterV2.OVERDUE -> "Просроченные"
    }
    val categoryFilterLabel = when (categoryFilterId) {
        null -> "Все категории"
        UNCATEGORIZED_TASK_FILTER_ID -> "Без категории"
        else -> categoryById[categoryFilterId]?.name ?: "Категория"
    }
    val filteredTasks = remember(tasks, filter, categoryFilterId) {
        tasks.filter {
            val matchesStatus = when (filter) {
                TaskFilterV2.ALL -> true
                TaskFilterV2.OPEN -> !it.isDone
                TaskFilterV2.DONE -> it.isDone
                TaskFilterV2.OVERDUE -> !it.isDone && (it.deadlineAtMillis ?: Long.MAX_VALUE) < System.currentTimeMillis()
            }
            val matchesCategory = when (categoryFilterId) {
                null -> true
                UNCATEGORIZED_TASK_FILTER_ID -> it.categoryId == null
                else -> it.categoryId == categoryFilterId
            }
            matchesStatus && matchesCategory
        }
    }
    LazyColumn(
        modifier = Modifier
            .background(Color(0xFF111111))
            .fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            Card(colors = CardDefaults.cardColors(containerColor = Color(0xFF1A1A1A))) {
                Column(Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                        Button(onClick = onBack) { Text("Назад") }
                        Text("Все задачи", color = Color.White, fontWeight = FontWeight.Bold)
                    }
                    Button(onClick = { showFilters = !showFilters }, modifier = Modifier.fillMaxWidth()) {
                        Text(if (showFilters) "Скрыть фильтры" else "Фильтры")
                    }
                    Text(
                        "Сейчас: $statusFilterLabel • $categoryFilterLabel",
                        color = Color(0xFF9E9E9E)
                    )
                    if (showFilters) {
                        Card(colors = CardDefaults.cardColors(containerColor = Color(0xFF202020))) {
                            Column(Modifier.padding(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                LazyRow(
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    contentPadding = PaddingValues(horizontal = 2.dp)
                                ) {
                                    item { FilterChip("Все", filter == TaskFilterV2.ALL) { onFilterChange(TaskFilterV2.ALL) } }
                                    item { FilterChip("Открытые", filter == TaskFilterV2.OPEN) { onFilterChange(TaskFilterV2.OPEN) } }
                                    item { FilterChip("Выполненные", filter == TaskFilterV2.DONE) { onFilterChange(TaskFilterV2.DONE) } }
                                    item { FilterChip("Просроченные", filter == TaskFilterV2.OVERDUE) { onFilterChange(TaskFilterV2.OVERDUE) } }
                                }
                                LazyRow(
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    contentPadding = PaddingValues(horizontal = 2.dp)
                                ) {
                                    item { FilterChip("Все категории", categoryFilterId == null) { onCategoryFilterChange(null) } }
                                    item {
                                        FilterChip(
                                            "Без категории",
                                            categoryFilterId == UNCATEGORIZED_TASK_FILTER_ID
                                        ) { onCategoryFilterChange(UNCATEGORIZED_TASK_FILTER_ID) }
                                    }
                                    items(categoryOptions, key = { "task_category_filter_${it.id}" }) { category ->
                                        FilterChip(
                                            category.name,
                                            categoryFilterId == category.id
                                        ) { onCategoryFilterChange(category.id) }
                                    }
                                }
                            }
                        }
                    }
                    Text("Свайп вправо: выполнить. Свайп влево: удалить.", color = Color(0xFF9E9E9E))
                }
            }
        }
        if (filteredTasks.isEmpty()) {
            item {
                Card(colors = CardDefaults.cardColors(containerColor = Color(0xFF1A1A1A))) {
                    Column(Modifier.padding(10.dp)) { Text("Список пуст.", color = Color(0xFFBDBDBD)) }
                }
            }
        }
        items(filteredTasks, key = { "all_task_${it.id}" }) { task ->
            val cat = task.categoryId?.let { categoryById[it] }
            TodoSwipeRow(
                task = task,
                categoryName = cat?.name.orEmpty(),
                categoryColor = cat?.colorHex.orEmpty(),
                onToggle = { onToggle(task, it) },
                onEdit = { onEdit(task) },
                onDelete = { onDelete(task) }
            )
        }
    }
}

@Composable
private fun FilterChip(text: String, active: Boolean, onClick: () -> Unit) {
    TextButton(onClick = onClick, modifier = Modifier.background(if (active) Color(0xFF1DB954) else Color(0xFF2A2A2A))) {
        Text(text, color = if (active) Color.Black else Color(0xFFD0D0D0))
    }
}

@Composable
private fun TaskStatsHeader(
    taskStats: TaskStats,
    habitStats: HabitStats,
    onTasksClick: () -> Unit,
    onHabitsClick: () -> Unit
) {
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Card(
            colors = CardDefaults.cardColors(containerColor = Color(0xFF1A2A1D)),
            modifier = Modifier
                .weight(1f)
                .clickable(onClick = onTasksClick)
        ) {
            Column(Modifier.padding(10.dp)) {
                Text("Задачи", color = Color(0xFF9FE8B5), fontWeight = FontWeight.Bold)
                Text("${taskStats.completed}/${taskStats.total}", color = Color.White)
                Text("Открыто ${taskStats.open}", color = Color(0xFFD0D0D0))
                Text("Просрочено ${taskStats.overdue}", color = Color(0xFFFF8A8A))
            }
        }
        Card(
            colors = CardDefaults.cardColors(containerColor = Color(0xFF1A2132)),
            modifier = Modifier
                .weight(1f)
                .clickable(onClick = onHabitsClick)
        ) {
            Column(Modifier.padding(10.dp)) {
                Text("Привычки", color = Color(0xFFA8CCFF), fontWeight = FontWeight.Bold)
                Text("Сегодня ${habitStats.completedToday}/${habitStats.dueToday}", color = Color.White)
                Text("Активные ${habitStats.activeHabits}", color = Color(0xFFD0D0D0))
                Text("30 дней ${habitStats.logsLast30Days}", color = Color(0xFFD0D0D0))
            }
        }
    }
}

@Composable
private fun TodoSwipeRow(task: TodoTaskEntity, categoryName: String, categoryColor: String, onToggle: (Boolean) -> Unit, onEdit: () -> Unit, onDelete: () -> Unit) {
    var offsetX by remember(task.id, task.isDone) { mutableStateOf(0f) }
    val threshold = 120f

    Box(Modifier.fillMaxWidth()) {
        val bg = when {
            offsetX > 0f -> Color(0xFF1DB954)
            offsetX < 0f -> Color(0xFFE04B4B)
            else -> Color(0xFF1A1A1A)
        }
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(bg)
                .padding(horizontal = 16.dp, vertical = 12.dp)
        ) {
            if (offsetX > 12f) {
                Text(
                    text = if (task.isDone) "Открыть" else "Выполнить",
                    color = Color.Black,
                    modifier = Modifier.align(Alignment.CenterStart)
                )
            }
            if (offsetX < -12f) {
                Text(
                    text = "Удалить",
                    color = Color.White,
                    modifier = Modifier.align(Alignment.CenterEnd)
                )
            }
        }
        Box(
            modifier = Modifier
                .offset { IntOffset(offsetX.roundToInt(), 0) }
                .pointerInput(task.id, task.isDone) {
                    detectHorizontalDragGestures(
                        onHorizontalDrag = { change, dragAmount ->
                            change.consume()
                            offsetX = (offsetX + dragAmount).coerceIn(-320f, 320f)
                        },
                        onDragEnd = {
                            when {
                                offsetX > threshold -> onToggle(!task.isDone)
                                offsetX < -threshold -> onDelete()
                            }
                            offsetX = 0f
                        },
                        onDragCancel = { offsetX = 0f }
                    )
                }
        ) {
        TodoTaskCard(task, categoryName, categoryColor, onToggle, onEdit, onDelete)
        }
    }
}

@Composable
private fun TodoTaskCard(task: TodoTaskEntity, categoryName: String, categoryColor: String, onToggle: (Boolean) -> Unit, onEdit: () -> Unit, onDelete: () -> Unit) {
    val deadlineText = task.deadlineAtMillis?.let { runCatching { deadlineFormatter.format(Instant.ofEpochMilli(it).atZone(ZoneId.systemDefault()).toLocalDateTime()) }.getOrNull() }.orEmpty()
    val overdue = !task.isDone && (task.deadlineAtMillis ?: Long.MAX_VALUE) < System.currentTimeMillis()
    Card(colors = CardDefaults.cardColors(containerColor = Color(0xFF1A1A1A))) {
        Column(Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Checkbox(task.isDone, onCheckedChange = onToggle)
                Column(Modifier.weight(1f)) {
                    Text(task.title, color = Color.White, fontWeight = FontWeight.SemiBold)
                    if (task.note.isNotBlank()) Text(task.note, color = Color(0xFFD0D0D0))
                }
                TextButton(onClick = onEdit) { Text("Изм.") }
                IconButton(onClick = onDelete) { Icon(Icons.Default.Delete, null, tint = Color(0xFFE04B4B)) }
            }
            if (categoryName.isNotBlank()) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    ColorDot(categoryColor)
                    Spacer(Modifier.width(6.dp))
                    Text("Категория: $categoryName", color = Color(0xFFBDBDBD))
                }
            }
            if (deadlineText.isNotBlank()) Text("Дедлайн: $deadlineText", color = if (overdue) Color(0xFFFF8A8A) else Color(0xFFA8CCFF))
        }
    }
}

@Composable
private fun HabitRow(habit: HabitEntity, doneToday: Boolean, dueToday: Boolean, streak: Int, onToggleToday: (Boolean) -> Unit, onEdit: () -> Unit, onDelete: () -> Unit) {
    Card(colors = CardDefaults.cardColors(containerColor = Color(0xFF1A1A1A))) {
        Column(Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Checkbox(doneToday, onCheckedChange = onToggleToday)
                Column(Modifier.weight(1f)) {
                    Text(habit.title, color = Color.White, fontWeight = FontWeight.SemiBold)
                    if (habit.note.isNotBlank()) Text(habit.note, color = Color(0xFFD0D0D0))
                }
                TextButton(onClick = onEdit) { Text("Изм.") }
                IconButton(onClick = onDelete) { Icon(Icons.Default.Delete, null, tint = Color(0xFFE04B4B)) }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Text("Серия: $streak", color = Color(0xFFA8CCFF))
                Text(if (dueToday) "Нужно сегодня" else "Не запланировано сегодня", color = if (dueToday) Color(0xFFFFD166) else Color(0xFFBDBDBD))
            }
            Text("Периодичность: ${habitFrequencyLabel(habit)}", color = Color(0xFFBDBDBD))
        }
    }
}

@Composable
private fun ColorDot(hex: String) {
    val color = parseColorOrDefault(hex)
    Canvas(Modifier.size(12.dp)) { drawCircle(color = color) }
}

@Composable
private fun HabitCalendar(habits: List<HabitEntity>, logs: List<HabitLogEntity>, mode: HabitCalendarModeV2, onEditHabit: (HabitEntity) -> Unit, onDeleteHabit: (HabitEntity) -> Unit, onToggleDate: (HabitEntity, LocalDate, Boolean) -> Unit) {
    val today = LocalDate.now()
    val rows = remember(mode, today) { habitCalendarRows(mode, today) }
    val doneSet = remember(logs) { logs.mapNotNull { runCatching { it.habitId to LocalDate.parse(it.doneDate) }.getOrNull() }.toSet() }
    val cellSize = 34.dp
    val cellGap = 4.dp
    Card(colors = CardDefaults.cardColors(containerColor = Color(0xFF1A1A1A))) {
        Column(Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            if (habits.isEmpty()) { Text("Нет привычек для календаря", color = Color(0xFFBDBDBD)); return@Column }
            rows.forEach { line ->
                Row(horizontalArrangement = Arrangement.spacedBy(cellGap)) {
                    line.forEach { date ->
                        Box(modifier = Modifier.width(cellSize), contentAlignment = Alignment.Center) {
                            if (date != null) {
                                Text(
                                    text = date.dayOfMonth.toString(),
                                    color = if (date == today) Color(0xFF57C7FF) else Color(0xFF8F8F8F)
                                )
                            }
                        }
                    }
                }
            }
            habits.forEach { habit ->
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(habit.title, color = Color.White, modifier = Modifier.weight(1f))
                        TextButton(onClick = { onEditHabit(habit) }) { Text("Изм.") }
                        IconButton(onClick = { onDeleteHabit(habit) }) { Icon(Icons.Default.Delete, null, tint = Color(0xFFE04B4B)) }
                    }
                    rows.forEach { line ->
                        Row(horizontalArrangement = Arrangement.spacedBy(cellGap)) {
                            line.forEach { date ->
                                if (date == null) {
                                    Box(
                                        modifier = Modifier
                                            .size(cellSize)
                                            .background(Color(0xFF161616))
                                    )
                                } else {
                                    val done = habit.id to date in doneSet
                                    val due = isHabitDueOnDate(habit, date)
                                    val bg = when { done -> Color(0xFF1DB954); due -> Color(0xFF3A2E12); else -> Color(0xFF222222) }
                                    Box(
                                        modifier = Modifier
                                            .size(cellSize)
                                            .background(bg)
                                            .clickable { onToggleDate(habit, date, !done) },
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = if (done) "✓" else if (due) "•" else " ",
                                            color = if (done) Color.Black else Color(0xFFD0D0D0)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ProgressChartsCanvas(tasks: List<TodoTaskEntity>, logs: List<HabitLogEntity>) {
    val scrollState = rememberScrollState()
    Card(colors = CardDefaults.cardColors(containerColor = Color(0xFF1A1A1A))) {
        Column(
            Modifier
                .padding(10.dp)
                .verticalScroll(scrollState),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text("Графики прогресса", color = Color.White, fontWeight = FontWeight.Bold)
            BarChart("Задачи по неделям", taskProgressByWeek(tasks, 8), Color(0xFF9FE8B5))
            BarChart("Задачи по месяцам", taskProgressByMonth(tasks, 6), Color(0xFF7AD892))
            BarChart("Привычки по неделям", habitProgressByWeek(logs, 8), Color(0xFFA8CCFF))
            BarChart("Привычки по месяцам", habitProgressByMonth(logs, 6), Color(0xFF7CB7FF))
        }
    }
}

@Composable
private fun BarChart(title: String, points: List<ChartPoint>, color: Color) {
    Text(title, color = Color.White)
    if (points.isEmpty()) return
    val maxValue = max(1, points.maxOf { it.value })
    Canvas(Modifier.fillMaxWidth().height(120.dp).background(Color(0xFF202020))) {
        val barWidth = size.width / (points.size * 1.6f)
        val gap = barWidth * 0.6f
        points.forEachIndexed { index, p ->
            val h = (p.value.toFloat() / maxValue.toFloat()) * size.height
            val x = index * (barWidth + gap) + gap
            drawRect(color = color, topLeft = Offset(x, size.height - h), size = Size(barWidth, h))
        }
    }
}

@Composable
private fun CategoryManagerDialog(categories: List<TaskCategoryEntity>, onDismiss: () -> Unit, onAdd: (String, String) -> Unit, onSave: (TaskCategoryEntity) -> Unit, onDelete: (Long) -> Unit) {
    var newName by rememberSaveable { mutableStateOf("") }
    var newColor by rememberSaveable { mutableStateOf(categoryPalette.first()) }
    var editingCategory by remember { mutableStateOf<TaskCategoryEntity?>(null) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Категории задач") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(newName, { newName = it }, label = { Text("Новая категория") }, modifier = Modifier.fillMaxWidth())
                CategoryColorPicker(newColor, { newColor = it })
                Button(enabled = newName.isNotBlank(), onClick = { onAdd(newName.trim(), newColor); newName = "" }) { Text("Добавить") }
                categories.forEach { cat ->
                    CategoryListRow(item = cat, onClick = { editingCategory = cat })
                }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text("Готово") } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Закрыть") } }
    )

    editingCategory?.let { category ->
        EditCategoryDialog(
            initial = category,
            onDismiss = { editingCategory = null },
            onSave = {
                onSave(it)
                editingCategory = null
            },
            onDelete = {
                onDelete(category.id)
                editingCategory = null
            }
        )
    }
}

@Composable
private fun CategoryListRow(item: TaskCategoryEntity, onClick: () -> Unit) {
    Card(
        colors = CardDefaults.cardColors(containerColor = Color(0xFF232323)),
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            ColorDot(item.colorHex)
            Text(item.name, color = Color.White, modifier = Modifier.weight(1f))
            Text("Изм.", color = Color(0xFF9FE8B5))
        }
    }
}

@Composable
private fun CategoryColorPicker(selected: String, onSelect: (String) -> Unit) {
    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        categoryPalette.forEach { hex ->
            TextButton(onClick = { onSelect(hex) }, modifier = Modifier.background(if (selected == hex) Color(0xFF3A3A3A) else Color.Transparent)) {
                Canvas(Modifier.size(16.dp)) { drawCircle(parseColorOrDefault(hex)) }
            }
        }
    }
}

@Composable
private fun EditCategoryDialog(
    initial: TaskCategoryEntity,
    onDismiss: () -> Unit,
    onSave: (TaskCategoryEntity) -> Unit,
    onDelete: () -> Unit
) {
    var name by rememberSaveable(initial.id) { mutableStateOf(initial.name) }
    var color by rememberSaveable(initial.id) { mutableStateOf(initial.colorHex) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Редактировать категорию") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Название") },
                    modifier = Modifier.fillMaxWidth()
                )
                CategoryColorPicker(selected = color, onSelect = { color = it })
            }
        },
        confirmButton = {
            Button(
                enabled = name.isNotBlank(),
                onClick = { onSave(initial.copy(name = name.trim(), colorHex = color)) }
            ) { Text("Сохранить") }
        },
        dismissButton = {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onDelete) { Icon(Icons.Default.Delete, null, tint = Color(0xFFE04B4B)) }
                TextButton(onClick = onDismiss) { Text("Отмена") }
            }
        }
    )
}

@Composable
private fun TodoTaskDialog(title: String, categories: List<TaskCategoryEntity>, initialTask: TodoTaskEntity?, onDismiss: () -> Unit, onConfirm: (String, String, Long?, Long?, Int) -> Unit) {
    val context = LocalContext.current
    var taskTitle by rememberSaveable(initialTask?.id) { mutableStateOf(initialTask?.title.orEmpty()) }
    var note by rememberSaveable(initialTask?.id) { mutableStateOf(initialTask?.note.orEmpty()) }
    var selectedCategoryId by rememberSaveable(initialTask?.id) { mutableStateOf(initialTask?.categoryId) }
    var deadlineMillis by rememberSaveable(initialTask?.id) { mutableStateOf(initialTask?.deadlineAtMillis) }
    var reminderMinutes by rememberSaveable(initialTask?.id) { mutableStateOf((initialTask?.reminderMinutesBefore ?: 60).toString()) }
    val reminder = reminderMinutes.toIntOrNull()
    val deadlineText = deadlineMillis?.let { runCatching { deadlineFormatter.format(Instant.ofEpochMilli(it).atZone(ZoneId.systemDefault()).toLocalDateTime()) }.getOrNull() }.orEmpty()
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(taskTitle, { taskTitle = it }, label = { Text("Название") }, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(note, { note = it }, label = { Text("Описание (необязательно)") }, modifier = Modifier.fillMaxWidth())
                TaskCategoryPicker(categories, selectedCategoryId, { selectedCategoryId = it }, "Категория")
                OutlinedTextField(reminderMinutes, { reminderMinutes = it.filter(Char::isDigit) }, label = { Text("Напомнить за N минут") }, modifier = Modifier.fillMaxWidth())
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(onClick = {
                        val current = deadlineMillis?.let { Instant.ofEpochMilli(it).atZone(ZoneId.systemDefault()).toLocalDateTime() } ?: LocalDateTime.now()
                        DatePickerDialog(context, { _, y, m, d ->
                            val date = LocalDate.of(y, m + 1, d)
                            TimePickerDialog(context, { _, h, min -> deadlineMillis = date.atTime(h, min).atZone(ZoneId.systemDefault()).toInstant().toEpochMilli() }, current.hour, current.minute, true).show()
                        }, current.year, current.monthValue - 1, current.dayOfMonth).show()
                    }) { Text("Выбрать дедлайн") }
                    TextButton(onClick = { deadlineMillis = null }) { Text("Очистить") }
                }
                if (deadlineText.isNotBlank()) Text(deadlineText, color = Color(0xFFA8CCFF))
            }
        },
        confirmButton = { Button(enabled = taskTitle.isNotBlank() && reminder != null, onClick = { onConfirm(taskTitle.trim(), note.trim(), selectedCategoryId, deadlineMillis, reminder ?: 60) }) { Text("Сохранить") } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Отмена") } }
    )
}

@Composable
private fun HabitDialog(title: String, initialHabit: HabitEntity?, onDismiss: () -> Unit, onConfirm: (String, String, String, Int, String, Boolean) -> Unit) {
    var habitTitle by rememberSaveable(initialHabit?.id) { mutableStateOf(initialHabit?.title.orEmpty()) }
    var note by rememberSaveable(initialHabit?.id) { mutableStateOf(initialHabit?.note.orEmpty()) }
    var frequency by rememberSaveable(initialHabit?.id) { mutableStateOf(initialHabit?.frequencyType ?: LifeGameViewModel.HABIT_DAILY) }
    var intervalDays by rememberSaveable(initialHabit?.id) { mutableStateOf((initialHabit?.intervalDays ?: 1).toString()) }
    var selectedWeekDays by rememberSaveable(initialHabit?.id) { mutableStateOf(initialHabit?.daysOfWeekCsv?.split(",")?.mapNotNull { it.trim().toIntOrNull() }?.toSet().orEmpty().ifEmpty { setOf(1, 2, 3, 4, 5, 6, 7) }) }
    var remindersEnabled by rememberSaveable(initialHabit?.id) { mutableStateOf(initialHabit?.remindersEnabled ?: true) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(habitTitle, { habitTitle = it }, label = { Text("Название") }, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(note, { note = it }, label = { Text("Описание (необязательно)") }, modifier = Modifier.fillMaxWidth())
                HabitFrequencyPicker(frequency, { frequency = it })
                if (frequency == LifeGameViewModel.HABIT_WEEKLY) WeekDaysSelector(selectedWeekDays) { d -> selectedWeekDays = if (d in selectedWeekDays) selectedWeekDays - d else selectedWeekDays + d }
                if (frequency == LifeGameViewModel.HABIT_INTERVAL) OutlinedTextField(intervalDays, { intervalDays = it.filter(Char::isDigit) }, label = { Text("Период в днях") }, modifier = Modifier.fillMaxWidth())
                Row(verticalAlignment = Alignment.CenterVertically) { Checkbox(remindersEnabled, { remindersEnabled = it }); Text("Включить напоминания", color = Color(0xFFD0D0D0)) }
            }
        },
        confirmButton = {
            Button(enabled = habitTitle.isNotBlank() && (frequency != LifeGameViewModel.HABIT_WEEKLY || selectedWeekDays.isNotEmpty()), onClick = {
                onConfirm(habitTitle.trim(), note.trim(), frequency, intervalDays.toIntOrNull()?.coerceAtLeast(1) ?: 1, selectedWeekDays.sorted().joinToString(","), remindersEnabled)
            }) { Text("Сохранить") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Отмена") } }
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun TaskCategoryPicker(categories: List<TaskCategoryEntity>, selectedCategoryId: Long?, onSelect: (Long?) -> Unit, label: String) {
    var expanded by remember { mutableStateOf(false) }
    val selected = categories.firstOrNull { it.id == selectedCategoryId }?.name ?: "Без категории"
    ExposedDropdownMenuBox(expanded = expanded, onExpandedChange = { expanded = it }) {
        OutlinedTextField(value = selected, onValueChange = {}, readOnly = true, label = { Text(label) }, trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded) }, modifier = Modifier.menuAnchor().fillMaxWidth())
        ExposedDropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            DropdownMenuItem(text = { Text("Без категории") }, onClick = { onSelect(null); expanded = false })
            categories.forEach { item -> DropdownMenuItem(text = { Text(item.name) }, onClick = { onSelect(item.id); expanded = false }) }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun HabitFrequencyPicker(selected: String, onSelect: (String) -> Unit) {
    var expanded by remember { mutableStateOf(false) }
    val options = listOf(LifeGameViewModel.HABIT_DAILY, LifeGameViewModel.HABIT_WEEKLY, LifeGameViewModel.HABIT_INTERVAL)
    ExposedDropdownMenuBox(expanded = expanded, onExpandedChange = { expanded = it }) {
        OutlinedTextField(value = when (selected) {
            LifeGameViewModel.HABIT_DAILY -> "Каждый день"
            LifeGameViewModel.HABIT_WEEKLY -> "По дням недели"
            LifeGameViewModel.HABIT_INTERVAL -> "Каждые N дней"
            else -> "Каждый день"
        }, onValueChange = {}, readOnly = true, label = { Text("Периодичность") }, trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded) }, modifier = Modifier.menuAnchor().fillMaxWidth())
        ExposedDropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) { options.forEach { option -> DropdownMenuItem(text = { Text(if (option == LifeGameViewModel.HABIT_DAILY) "Каждый день" else if (option == LifeGameViewModel.HABIT_WEEKLY) "По дням недели" else "Каждые N дней") }, onClick = { onSelect(option); expanded = false }) } }
    }
}

@Composable
private fun WeekDaysSelector(selectedDays: Set<Int>, onToggle: (Int) -> Unit) {
    val labels = listOf(1 to "Пн", 2 to "Вт", 3 to "Ср", 4 to "Чт", 5 to "Пт", 6 to "Сб", 7 to "Вс")
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text("Дни недели", color = Color(0xFFD0D0D0))
        labels.chunked(4).forEach { line ->
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                line.forEach { (d, t) -> TextButton(onClick = { onToggle(d) }, modifier = Modifier.background(if (d in selectedDays) Color(0xFF1DB954) else Color(0xFF2C2C2C))) { Text(t, color = if (d in selectedDays) Color.Black else Color(0xFFBDBDBD)) } }
            }
        }
    }
}

private data class ChartPoint(val label: String, val value: Int)
private fun taskProgressByWeek(tasks: List<TodoTaskEntity>, count: Int): List<ChartPoint> { val t = LocalDate.now(); val starts = (count - 1 downTo 0).map { startOfWeek(t).minusWeeks(it.toLong()) }; val d = tasks.filter { it.isDone }.map { Instant.ofEpochMilli(it.completedAtMillis ?: it.createdAtMillis).atZone(ZoneId.systemDefault()).toLocalDate() }; return starts.map { s -> val e = s.plusDays(6); ChartPoint("${s.dayOfMonth}.${s.monthValue}", d.count { !it.isBefore(s) && !it.isAfter(e) }) } }
private fun taskProgressByMonth(tasks: List<TodoTaskEntity>, count: Int): List<ChartPoint> { val t = LocalDate.now(); val starts = (count - 1 downTo 0).map { t.withDayOfMonth(1).minusMonths(it.toLong()) }; val d = tasks.filter { it.isDone }.map { Instant.ofEpochMilli(it.completedAtMillis ?: it.createdAtMillis).atZone(ZoneId.systemDefault()).toLocalDate() }; return starts.map { s -> val e = s.plusMonths(1).minusDays(1); ChartPoint("${s.monthValue}.${s.year}", d.count { !it.isBefore(s) && !it.isAfter(e) }) } }
private fun habitProgressByWeek(logs: List<HabitLogEntity>, count: Int): List<ChartPoint> { val t = LocalDate.now(); val starts = (count - 1 downTo 0).map { startOfWeek(t).minusWeeks(it.toLong()) }; val d = logs.mapNotNull { runCatching { LocalDate.parse(it.doneDate) }.getOrNull() }; return starts.map { s -> val e = s.plusDays(6); ChartPoint("${s.dayOfMonth}.${s.monthValue}", d.count { !it.isBefore(s) && !it.isAfter(e) }) } }
private fun habitProgressByMonth(logs: List<HabitLogEntity>, count: Int): List<ChartPoint> { val t = LocalDate.now(); val starts = (count - 1 downTo 0).map { t.withDayOfMonth(1).minusMonths(it.toLong()) }; val d = logs.mapNotNull { runCatching { LocalDate.parse(it.doneDate) }.getOrNull() }; return starts.map { s -> val e = s.plusMonths(1).minusDays(1); ChartPoint("${s.monthValue}.${s.year}", d.count { !it.isBefore(s) && !it.isAfter(e) }) } }
private fun habitCalendarRows(mode: HabitCalendarModeV2, today: LocalDate): List<List<LocalDate?>> {
    return if (mode == HabitCalendarModeV2.WEEK) {
        val start = startOfWeek(today)
        listOf((0..6).map { start.plusDays(it.toLong()) })
    } else {
        val monthStart = today.withDayOfMonth(1)
        val monthEnd = monthStart.plusMonths(1).minusDays(1)
        val leading = List(monthStart.dayOfWeek.value - 1) { null }
        val monthDays = generateSequence(monthStart) { if (it < monthEnd) it.plusDays(1) else null }.toList().map<LocalDate, LocalDate?> { it }
        val base = leading + monthDays
        val trailing = if (base.size % 7 == 0) emptyList() else List(7 - (base.size % 7)) { null }
        (base + trailing).chunked(7)
    }
}
private fun startOfWeek(date: LocalDate): LocalDate = date.minusDays((date.dayOfWeek.value - 1).toLong())
private fun calculateHabitStreak(habitId: Long, logs: List<HabitLogEntity>): Int { val done = logs.filter { it.habitId == habitId }.mapNotNull { runCatching { LocalDate.parse(it.doneDate) }.getOrNull() }.toSet(); var d = LocalDate.now(); var s = 0; while (d in done) { s++; d = d.minusDays(1) }; return s }
private fun habitFrequencyLabel(habit: HabitEntity): String = when (habit.frequencyType) { LifeGameViewModel.HABIT_DAILY -> "Каждый день"; LifeGameViewModel.HABIT_WEEKLY -> "По дням: " + habit.daysOfWeekCsv; LifeGameViewModel.HABIT_INTERVAL -> "Каждые ${habit.intervalDays} дн."; else -> "Каждый день" }
private fun parseColorOrDefault(hex: String): Color = runCatching { Color(android.graphics.Color.parseColor(hex)) }.getOrDefault(Color(0xFF1DB954))

@Composable
private fun TaskCompletionTimeRangeDialog(
    task: TodoTaskEntity,
    initialStartMinute: Int,
    initialEndMinute: Int,
    onDismiss: () -> Unit,
    onConfirm: (Int, Int) -> Unit
) {
    val context = LocalContext.current
    var startMinute by rememberSaveable(task.id, initialStartMinute, initialEndMinute) {
        mutableStateOf(initialStartMinute.coerceIn(0, 1439))
    }
    var endMinute by rememberSaveable(task.id, initialStartMinute, initialEndMinute) {
        mutableStateOf(initialEndMinute.coerceIn(1, 1440))
    }
    var inputError by rememberSaveable(task.id, initialStartMinute, initialEndMinute) { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Какой промежуток добавить?") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Задача: ${task.title}", color = Color(0xFFD0D0D0))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    Button(
                        onClick = {
                            val initialHour = (startMinute / 60).coerceIn(0, 23)
                            val initialMinute = (startMinute % 60).coerceIn(0, 59)
                            TimePickerDialog(
                                context,
                                { _, hourOfDay, minute -> startMinute = hourOfDay * 60 + minute },
                                initialHour,
                                initialMinute,
                                true
                            ).show()
                        },
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("С: ${formatMinuteTasks(startMinute)}")
                    }
                    Button(
                        onClick = {
                            val safeEnd = endMinute.coerceAtMost(1439)
                            val initialHour = (safeEnd / 60).coerceIn(0, 23)
                            val initialMinute = (safeEnd % 60).coerceIn(0, 59)
                            TimePickerDialog(
                                context,
                                { _, hourOfDay, minute -> endMinute = (hourOfDay * 60 + minute).coerceAtLeast(1) },
                                initialHour,
                                initialMinute,
                                true
                            ).show()
                        },
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("По: ${formatMinuteTasks(endMinute)}")
                    }
                }
                if (inputError.isNotBlank()) {
                    Text(inputError, color = Color(0xFFE57373))
                }
            }
        },
        confirmButton = {
            Button(onClick = {
                if (endMinute <= startMinute) {
                    inputError = "Время «По» должно быть позже «С»"
                    return@Button
                }
                inputError = ""
                onConfirm(startMinute, endMinute)
            }) { Text("Добавить") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Отмена") }
        }
    )
}

private fun formatMinuteTasks(minute: Int): String {
    if (minute >= 1440) return "24:00"
    val safe = minute.coerceIn(0, 1439)
    val h = safe / 60
    val m = safe % 60
    return "%02d:%02d".format(h, m)
}
