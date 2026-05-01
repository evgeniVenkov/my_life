package com.example.my_life_game

import android.app.DatePickerDialog
import android.app.TimePickerDialog
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Surface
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
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.my_life_game.data.TimeEntryEntity
import java.time.LocalDate
import java.time.temporal.ChronoUnit
import kotlin.math.roundToInt

private enum class TimeDayFilter { TODAY, YESTERDAY }
private enum class AnalyticsPeriodTab { DAY, WEEK, MONTH, CUSTOM }
private enum class TimeActivityCategory { USEFUL, USELESS, HARMFUL }

private data class AnalyticsActivityRow(
    val activity: String,
    val totalMinutes: Int,
    val categoryTag: String,
    val isLiked: Boolean
)

private data class SleepAwakeStats(
    val daysWithData: Int,
    val awakeTotalMinutes: Int,
    val sleepTotalMinutes: Int
) {
    val avgAwakeMinutes: Int
        get() = if (daysWithData == 0) 0 else awakeTotalMinutes / daysWithData
    val avgSleepMinutes: Int
        get() = if (daysWithData == 0) 0 else sleepTotalMinutes / daysWithData
}

private val donutColors = listOf(
    Color(0xFF58A6FF),
    Color(0xFF7EE787),
    Color(0xFFFFC857),
    Color(0xFFFF8A65),
    Color(0xFFB39DDB),
    Color(0xFF4DD0E1),
    Color(0xFFAED581)
)

@Composable
fun TimeScreen(state: UiState, vm: LifeGameViewModel) {
    val today = remember { LocalDate.now() }
    val yesterday = remember(today) { today.minusDays(1) }
    var filter by rememberSaveable { mutableStateOf(TimeDayFilter.TODAY) }
    var showDailyFillDialog by rememberSaveable { mutableStateOf(false) }
    var showAnalytics by rememberSaveable { mutableStateOf(false) }
    var analyticsTab by rememberSaveable { mutableStateOf(AnalyticsPeriodTab.DAY) }
    var analyticsMenuExpanded by rememberSaveable { mutableStateOf(false) }
    var customFromDate by rememberSaveable { mutableStateOf(today.minusDays(6)) }
    var customToDate by rememberSaveable { mutableStateOf(today) }

    val selectedDate = if (filter == TimeDayFilter.TODAY) today.toString() else yesterday.toString()
    val selectedEntries = remember(state.timeEntries, selectedDate) {
        state.timeEntries
            .filter { it.date == selectedDate }
            .sortedWith(compareBy<TimeEntryEntity> { it.startMinute }.thenBy { it.endMinute })
    }

    val dayInfoByDate = remember(state.timeDayInfo) { state.timeDayInfo.associateBy { it.date } }
    val yesterdayEntries = remember(state.timeEntries, yesterday) {
        state.timeEntries
            .filter { it.date == yesterday.toString() }
            .sortedWith(compareBy<TimeEntryEntity> { it.startMinute }.thenBy { it.endMinute })
    }
    val yesterdayInfo = dayInfoByDate[yesterday.toString()]
    val yesterdayGaps = remember(yesterdayEntries, yesterdayInfo) {
        calculateTimeGaps(
            entries = yesterdayEntries,
            dayStartMinute = yesterdayInfo?.wakeUpMinute ?: 0,
            dayEndMinute = yesterdayInfo?.sleepMinute ?: 1440
        )
    }

    val promptForDialog = remember(dayInfoByDate, yesterdayGaps, today, yesterday) {
        DailyTimePrompt(
            todayDate = today.toString(),
            yesterdayDate = yesterday.toString(),
            wakeUpTodayMinute = dayInfoByDate[today.toString()]?.wakeUpMinute,
            sleepYesterdayMinute = dayInfoByDate[yesterday.toString()]?.sleepMinute,
            yesterdayGaps = yesterdayGaps
        )
    }

    var activityText by rememberSaveable { mutableStateOf("") }
    var startMinute by rememberSaveable { mutableStateOf(9 * 60) }
    var endMinute by rememberSaveable { mutableStateOf(10 * 60) }
    var inputError by rememberSaveable { mutableStateOf("") }
    var editingEntryId by rememberSaveable { mutableStateOf<Long?>(null) }

    val selectedAnalyticsDate = remember(selectedDate) { LocalDate.parse(selectedDate) }
    val analyticsRange = remember(analyticsTab, customFromDate, customToDate, today, selectedAnalyticsDate) {
        when (analyticsTab) {
            AnalyticsPeriodTab.DAY -> selectedAnalyticsDate to selectedAnalyticsDate
            AnalyticsPeriodTab.WEEK -> today.minusDays(6) to today
            AnalyticsPeriodTab.MONTH -> today.withDayOfMonth(1) to today
            AnalyticsPeriodTab.CUSTOM -> {
                if (customFromDate <= customToDate) customFromDate to customToDate else customToDate to customFromDate
            }
        }
    }
    val analyticsStart = analyticsRange.first
    val analyticsEnd = analyticsRange.second
    val analyticsDays = ChronoUnit.DAYS.between(analyticsStart, analyticsEnd).toInt() + 1
    val entriesInRange = remember(state.timeEntries, analyticsStart, analyticsEnd) {
        state.timeEntries.filter { row ->
            val date = runCatching { LocalDate.parse(row.date) }.getOrNull() ?: return@filter false
            !date.isBefore(analyticsStart) && !date.isAfter(analyticsEnd)
        }
    }
    val analyticsRows = remember(entriesInRange) {
        entriesInRange
            .groupBy { it.activity.trim() }
            .map { (activity, rows) ->
                val latest = rows.maxByOrNull { it.createdAtMillis } ?: rows.first()
                AnalyticsActivityRow(
                    activity = activity,
                    totalMinutes = rows.sumOf { it.endMinute - it.startMinute },
                    categoryTag = latest.categoryTag,
                    isLiked = latest.isLiked
                )
            }
            .sortedByDescending { it.totalMinutes }
    }
    val analyticsTotalLoggedMinutes = remember(entriesInRange) { entriesInRange.sumOf { it.endMinute - it.startMinute } }
    val usefulMinutes = remember(entriesInRange) {
        entriesInRange
            .filter { it.categoryTag.equals(TimeActivityCategory.USEFUL.name, ignoreCase = true) }
            .sumOf { it.endMinute - it.startMinute }
    }
    val uselessMinutes = remember(entriesInRange) {
        entriesInRange
            .filter { it.categoryTag.equals(TimeActivityCategory.USELESS.name, ignoreCase = true) }
            .sumOf { it.endMinute - it.startMinute }
    }
    val harmfulMinutes = remember(entriesInRange) {
        entriesInRange
            .filter { it.categoryTag.equals(TimeActivityCategory.HARMFUL.name, ignoreCase = true) }
            .sumOf { it.endMinute - it.startMinute }
    }
    val likedMinutes = remember(entriesInRange) {
        entriesInRange
            .filter { it.isLiked }
            .sumOf { it.endMinute - it.startMinute }
    }
    val notLikedMinutes = remember(entriesInRange) {
        entriesInRange
            .filter { !it.isLiked }
            .sumOf { it.endMinute - it.startMinute }
    }
    val topActivity = analyticsRows.firstOrNull()
    val sleepAwakeStats = remember(state.timeDayInfo, analyticsStart, analyticsEnd) {
        val infoByDate = state.timeDayInfo.associateBy { it.date }
        var currentDate = analyticsStart
        var daysWithData = 0
        var sleepTotal = 0

        while (!currentDate.isAfter(analyticsEnd)) {
            val wakeToday = infoByDate[currentDate.toString()]?.wakeUpMinute
            val sleepYesterday = infoByDate[currentDate.minusDays(1).toString()]?.sleepMinute
            if (wakeToday != null && sleepYesterday != null) {
                sleepTotal += minutesFromSleepToWake(sleepYesterday, wakeToday)
                daysWithData += 1
            }
            currentDate = currentDate.plusDays(1)
        }

        val awakeTotal = daysWithData * 1440 - sleepTotal
        SleepAwakeStats(
            daysWithData = daysWithData,
            awakeTotalMinutes = awakeTotal.coerceAtLeast(0),
            sleepTotalMinutes = sleepTotal.coerceAtLeast(0)
        )
    }

    LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
        item {
            Card(colors = CardDefaults.cardColors(containerColor = Color(0xFF1A1A1A)), modifier = Modifier.fillMaxWidth()) {
                Column(Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Режим дня", color = Color.White, fontWeight = FontWeight.SemiBold)
                    CompactDayToggle(selected = filter, onSelect = { filter = it })
                    Text("Подъем: ${formatMinute(dayInfoByDate[today.toString()]?.wakeUpMinute).ifBlank { "не указан" }}", color = Color(0xFFD0D0D0))
                    Text("Засыпание (вчера): ${formatMinute(dayInfoByDate[yesterday.toString()]?.sleepMinute).ifBlank { "не указано" }}", color = Color(0xFFD0D0D0))
                    Button(onClick = { showDailyFillDialog = true }, modifier = Modifier.fillMaxWidth()) {
                        Text("Заполнить подъем, засыпание и пропуски")
                    }
                }
            }
        }

        item {
            Card(colors = CardDefaults.cardColors(containerColor = Color(0xFF1A1A1A)), modifier = Modifier.fillMaxWidth()) {
                Column(Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Добавить интервал на $selectedDate", color = Color.White, fontWeight = FontWeight.SemiBold)
                    OutlinedTextField(
                        value = activityText,
                        onValueChange = { activityText = it },
                        label = { Text("Чем занимался") },
                        modifier = Modifier.fillMaxWidth()
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        TimePickerField(
                            label = "С",
                            selectedMinute = startMinute,
                            onMinuteSelected = { startMinute = it },
                            modifier = Modifier.weight(1f)
                        )
                        TimePickerField(
                            label = "По",
                            selectedMinute = endMinute,
                            onMinuteSelected = { endMinute = it },
                            modifier = Modifier.weight(1f)
                        )
                    }
                    if (inputError.isNotBlank()) {
                        Text(inputError, color = Color(0xFFE57373))
                    }
                    Button(
                        onClick = {
                            if (endMinute <= startMinute) {
                                inputError = "Время «По» должно быть позже «С»"
                            } else {
                                inputError = ""
                                vm.addTimeEntry(
                                    date = selectedDate,
                                    startMinute = startMinute,
                                    endMinute = endMinute,
                                    activity = activityText
                                )
                                activityText = ""
                                val nextStart = endMinute.coerceIn(0, 1439)
                                startMinute = nextStart
                                if (endMinute <= nextStart) {
                                    endMinute = (nextStart + 60).coerceAtMost(1440)
                                }
                            }
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Добавить")
                    }
                }
            }
        }

        item {
            Card(colors = CardDefaults.cardColors(containerColor = Color(0xFF1A1A1A)), modifier = Modifier.fillMaxWidth()) {
                Column(Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(onClick = { showAnalytics = !showAnalytics }, modifier = Modifier.fillMaxWidth()) {
                        Text(if (showAnalytics) "Скрыть аналитику" else "Открыть аналитику")
                    }
                }
            }
        }

        if (showAnalytics) item {
            Card(colors = CardDefaults.cardColors(containerColor = Color(0xFF1A1A1A)), modifier = Modifier.fillMaxWidth()) {
                Column(Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Аналитика", color = Color.White, fontWeight = FontWeight.SemiBold)
                    Box(modifier = Modifier.fillMaxWidth()) {
                        Button(onClick = { analyticsMenuExpanded = true }, modifier = Modifier.fillMaxWidth()) {
                            Text("Период: ${analyticsPeriodLabel(analyticsTab)}")
                        }
                        DropdownMenu(
                            expanded = analyticsMenuExpanded,
                            onDismissRequest = { analyticsMenuExpanded = false }
                        ) {
                            DropdownMenuItem(
                                text = { Text("День") },
                                onClick = { analyticsTab = AnalyticsPeriodTab.DAY; analyticsMenuExpanded = false }
                            )
                            DropdownMenuItem(
                                text = { Text("Неделя") },
                                onClick = { analyticsTab = AnalyticsPeriodTab.WEEK; analyticsMenuExpanded = false }
                            )
                            DropdownMenuItem(
                                text = { Text("Месяц") },
                                onClick = { analyticsTab = AnalyticsPeriodTab.MONTH; analyticsMenuExpanded = false }
                            )
                            DropdownMenuItem(
                                text = { Text("Период") },
                                onClick = { analyticsTab = AnalyticsPeriodTab.CUSTOM; analyticsMenuExpanded = false }
                            )
                        }
                    }
                    if (analyticsTab == AnalyticsPeriodTab.CUSTOM) {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                            DatePickerField(
                                label = "С",
                                date = customFromDate,
                                onDateSelected = { customFromDate = it },
                                modifier = Modifier.weight(1f)
                            )
                            DatePickerField(
                                label = "По",
                                date = customToDate,
                                onDateSelected = { customToDate = it },
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                    Text(
                        if (analyticsStart == analyticsEnd) "Период: $analyticsStart"
                        else "Период: ${analyticsStart} - ${analyticsEnd} ($analyticsDays дн.)",
                        color = Color(0xFFD0D0D0)
                    )
                    StatLine(
                        label = "Заполнено времени",
                        value = formatDuration(analyticsTotalLoggedMinutes),
                        accent = Color(0xFFB9D8FF)
                    )
                    StatLine(
                        label = "Полезное",
                        value = formatDuration(usefulMinutes),
                        accent = Color(0xFF7EE787)
                    )
                    StatLine(
                        label = "Бесполезное",
                        value = formatDuration(uselessMinutes),
                        accent = Color(0xFFFFC857)
                    )
                    StatLine(
                        label = "Вредное",
                        value = formatDuration(harmfulMinutes),
                        accent = Color(0xFFFF8A65)
                    )
                    StatLine(
                        label = "Нравится",
                        value = formatDuration(likedMinutes),
                        accent = Color(0xFF4DD0E1)
                    )
                    StatLine(
                        label = "Не нравится",
                        value = formatDuration(notLikedMinutes),
                        accent = Color(0xFFB39DDB)
                    )
                    Text(
                        "Сон: ${formatDuration(sleepAwakeStats.sleepTotalMinutes)} (среднее ${formatDuration(sleepAwakeStats.avgSleepMinutes)}/сут)",
                        color = Color(0xFFD0D0D0)
                    )
                    Text(
                        "Бодрствование: ${formatDuration(sleepAwakeStats.awakeTotalMinutes)} (среднее ${formatDuration(sleepAwakeStats.avgAwakeMinutes)}/сут)",
                        color = Color(0xFFD0D0D0)
                    )
                    Text(
                        "Главная активность: ${topActivity?.activity ?: "нет"}${topActivity?.let { " (${formatDuration(it.totalMinutes)})" } ?: ""}",
                        color = Color(0xFFD0D0D0)
                    )

                    ActivityDonutChart(
                        data = analyticsRows.take(6).map { it.activity to it.totalMinutes },
                        modifier = Modifier.align(Alignment.CenterHorizontally)
                    )

                    if (analyticsRows.isEmpty()) {
                        Text("Нет данных для диаграммы", color = Color(0xFFBDBDBD))
                    } else {
                        val topActivities = analyticsRows.take(6)
                        val totalTopMinutes = topActivities.sumOf { it.totalMinutes }.coerceAtLeast(1)
                        topActivities.forEachIndexed { index, row ->
                            val percent = ((row.totalMinutes * 100.0) / totalTopMinutes).toInt()
                            val hours = (row.totalMinutes / 60f * 10f).roundToInt() / 10f
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .background(Color(0xFF101010))
                                    .padding(8.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(
                                        modifier = Modifier.weight(1f),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Box(modifier = Modifier.size(10.dp).background(donutColors[index % donutColors.size]))
                                        Text(
                                            row.activity,
                                            color = Color(0xFFD0D0D0),
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    Text("$percent% ($hours ч)", color = Color(0xFFB9D8FF))
                                }
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    CategoryPicker(
                                        selected = timeCategoryFromTag(row.categoryTag),
                                        onSelect = { vm.updateTimeActivityMeta(row.activity, it.name, row.isLiked) },
                                        modifier = Modifier.weight(1f)
                                    )
                                    Row(
                                        modifier = Modifier.weight(1f),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text("Нравится", color = Color(0xFFD0D0D0))
                                        Switch(
                                            checked = row.isLiked,
                                            onCheckedChange = { vm.updateTimeActivityMeta(row.activity, row.categoryTag, it) }
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        item {
            Card(colors = CardDefaults.cardColors(containerColor = Color(0xFF1A1A1A)), modifier = Modifier.fillMaxWidth()) {
                Column(Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Интервалы за $selectedDate", color = Color.White, fontWeight = FontWeight.SemiBold)
                    if (selectedEntries.isEmpty()) {
                        Text("Пока пусто", color = Color(0xFFBDBDBD))
                    } else {
                        selectedEntries.forEach { row ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .background(Color(0xFF101010))
                                    .clickable { editingEntryId = row.id }
                                    .padding(8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column {
                                    val minutes = row.endMinute - row.startMinute
                                    Text("${formatMinute(row.startMinute)} - ${formatMinute(row.endMinute)}", color = Color(0xFFB9D8FF))
                                    Text(row.activity, color = Color.White)
                                    Text(formatDuration(minutes), color = Color(0xFFBDBDBD))
                                }
                            }
                        }
                    }
                }
            }
        }

        item {
            Card(colors = CardDefaults.cardColors(containerColor = Color(0xFF1A1A1A)), modifier = Modifier.fillMaxWidth()) {
                Column(Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Пустые промежутки за вчера", color = Color.White, fontWeight = FontWeight.SemiBold)
                    if (yesterdayGaps.isEmpty()) {
                        Text("За вчера всё заполнено", color = Color(0xFF9BE7B1))
                    } else {
                        yesterdayGaps.forEach { gap ->
                            Text(
                                "${formatMinute(gap.startMinute)} - ${formatMinute(gap.endMinute)}",
                                color = Color(0xFFFFC36D)
                            )
                        }
                        Text(
                            "Эти промежутки будут запрошены при первом открытии приложения за день.",
                            color = Color(0xFFBDBDBD)
                        )
                    }
                }
            }
        }

        item {
            Column(modifier = Modifier.heightIn(min = 12.dp)) {}
        }
    }

    if (showDailyFillDialog) {
        DailyTimePromptDialog(
            prompt = promptForDialog,
            onDismiss = { showDailyFillDialog = false },
            onSubmit = { wakeUpTodayMinute, sleepYesterdayMinute, gapDrafts ->
                vm.submitDailyTimePrompt(
                    wakeUpTodayMinute = wakeUpTodayMinute,
                    sleepYesterdayMinute = sleepYesterdayMinute,
                    gapDrafts = gapDrafts
                )
                showDailyFillDialog = false
            }
        )
    }

    val editingEntry = remember(selectedEntries, editingEntryId) {
        selectedEntries.firstOrNull { it.id == editingEntryId }
    }
    if (editingEntry != null) {
        EditTimeEntryDialog(
            entry = editingEntry,
            onDismiss = { editingEntryId = null },
            onSave = { start, end, activity ->
                vm.updateTimeEntry(
                    id = editingEntry.id,
                    date = editingEntry.date,
                    startMinute = start,
                    endMinute = end,
                    activity = activity
                )
                editingEntryId = null
            },
            onDelete = {
                vm.deleteTimeEntry(editingEntry.id)
                editingEntryId = null
            }
        )
    }
}

@Composable
private fun CompactDayToggle(selected: TimeDayFilter, onSelect: (TimeDayFilter) -> Unit) {
    Surface(
        color = Color(0xFF10161E),
        shape = androidx.compose.foundation.shape.RoundedCornerShape(999.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(4.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            ToggleOption(
                text = "Сегодня",
                selected = selected == TimeDayFilter.TODAY,
                onClick = { onSelect(TimeDayFilter.TODAY) },
                modifier = Modifier.weight(1f)
            )
            ToggleOption(
                text = "Вчера",
                selected = selected == TimeDayFilter.YESTERDAY,
                onClick = { onSelect(TimeDayFilter.YESTERDAY) },
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@Composable
private fun analyticsPeriodLabel(tab: AnalyticsPeriodTab): String = when (tab) {
    AnalyticsPeriodTab.DAY -> "День"
    AnalyticsPeriodTab.WEEK -> "Неделя"
    AnalyticsPeriodTab.MONTH -> "Месяц"
    AnalyticsPeriodTab.CUSTOM -> "Период"
}

@Composable
private fun DatePickerField(
    label: String,
    date: LocalDate,
    onDateSelected: (LocalDate) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    Button(
        onClick = {
            DatePickerDialog(
                context,
                { _, year, month, dayOfMonth ->
                    onDateSelected(LocalDate.of(year, month + 1, dayOfMonth))
                },
                date.year,
                date.monthValue - 1,
                date.dayOfMonth
            ).show()
        },
        modifier = modifier.fillMaxWidth()
    ) {
        Text("$label: $date")
    }
}

@Composable
private fun ToggleOption(
    text: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Button(
        onClick = onClick,
        modifier = modifier,
        colors = androidx.compose.material3.ButtonDefaults.buttonColors(
            containerColor = if (selected) Color(0xFF24435A) else Color(0xFF1A2531),
            contentColor = if (selected) Color(0xFFDCFFE9) else Color(0xFFD5E0EC)
        )
    ) {
        Text(text)
    }
}

@Composable
private fun CategoryPicker(
    selected: TimeActivityCategory,
    onSelect: (TimeActivityCategory) -> Unit,
    modifier: Modifier = Modifier
) {
    var expanded by rememberSaveable { mutableStateOf(false) }
    Box(modifier = modifier.fillMaxWidth()) {
        Button(onClick = { expanded = true }, modifier = Modifier.fillMaxWidth()) {
            Text("Категория: ${timeCategoryLabel(selected.name)}")
        }
        DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            TimeActivityCategory.entries.forEach { option ->
                DropdownMenuItem(
                    text = { Text(timeCategoryLabel(option.name)) },
                    onClick = {
                        onSelect(option)
                        expanded = false
                    }
                )
            }
        }
    }
}

@Composable
private fun StatLine(
    label: String,
    value: String,
    accent: Color
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(Color(0xFF101010))
            .padding(horizontal = 10.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(
            modifier = Modifier.weight(1f),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(modifier = Modifier.size(10.dp).background(accent))
            Text(label, color = Color(0xFFD0D0D0))
        }
        Text(value, color = accent)
    }
}

private fun timeCategoryLabel(tag: String): String = when (tag.uppercase()) {
    TimeActivityCategory.USELESS.name -> "Бесполезное"
    TimeActivityCategory.HARMFUL.name -> "Вредное"
    else -> "Полезное"
}

private fun timeCategoryFromTag(tag: String): TimeActivityCategory = when (tag.uppercase()) {
    TimeActivityCategory.USELESS.name -> TimeActivityCategory.USELESS
    TimeActivityCategory.HARMFUL.name -> TimeActivityCategory.HARMFUL
    else -> TimeActivityCategory.USEFUL
}

@Composable
private fun ActivityDonutChart(
    data: List<Pair<String, Int>>,
    modifier: Modifier = Modifier
) {
    val total = data.sumOf { it.second }
    Canvas(modifier = modifier.size(190.dp)) {
        if (total <= 0) {
            drawArc(
                color = Color(0xFF2B3541),
                startAngle = -90f,
                sweepAngle = 360f,
                useCenter = false,
                style = Stroke(width = 34f, cap = StrokeCap.Round),
                size = Size(size.width, size.height)
            )
            return@Canvas
        }

        var start = -90f
        data.forEachIndexed { index, (_, minutes) ->
            val sweep = (minutes.toFloat() / total.toFloat()) * 360f
            drawArc(
                color = donutColors[index % donutColors.size],
                startAngle = start,
                sweepAngle = sweep,
                useCenter = false,
                style = Stroke(width = 34f, cap = StrokeCap.Butt),
                size = Size(size.width, size.height)
            )
            start += sweep
        }
    }
}

@Composable
fun DailyTimePromptDialog(
    prompt: DailyTimePrompt,
    onDismiss: () -> Unit,
    onSubmit: (Int?, Int?, List<TimeEntryDraft>) -> Unit
) {
    var wakeMinute by rememberSaveable(prompt.todayDate, prompt.wakeUpTodayMinute) { mutableStateOf(prompt.wakeUpTodayMinute) }
    var sleepMinute by rememberSaveable(prompt.yesterdayDate, prompt.sleepYesterdayMinute) { mutableStateOf(prompt.sleepYesterdayMinute) }
    var gapActivity by rememberSaveable(prompt.yesterdayDate, prompt.yesterdayGaps.size) { mutableStateOf("") }
    var gapStartMinute by rememberSaveable(prompt.yesterdayDate, prompt.yesterdayGaps.size) {
        mutableStateOf(prompt.yesterdayGaps.firstOrNull()?.startMinute ?: 0)
    }
    var gapEndMinute by rememberSaveable(prompt.yesterdayDate, prompt.yesterdayGaps.size) {
        mutableStateOf(prompt.yesterdayGaps.firstOrNull()?.endMinute ?: 1)
    }
    val gapDrafts = remember(prompt.yesterdayDate, prompt.yesterdayGaps.size) { mutableStateOf(listOf<TimeEntryDraft>()) }
    var inputError by rememberSaveable(prompt.todayDate, prompt.yesterdayDate) { mutableStateOf("") }

    val firstGap = prompt.yesterdayGaps.firstOrNull()

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Заполним время за сутки") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Первый вход за сегодня: нужно заполнить ключевые точки дня.", color = Color(0xFFD0D0D0))
                TimePickerField(
                    label = "Пробуждение сегодня",
                    selectedMinute = wakeMinute,
                    onMinuteSelected = { wakeMinute = it }
                )
                TimePickerField(
                    label = "Засыпание вчера",
                    selectedMinute = sleepMinute,
                    onMinuteSelected = { sleepMinute = it }
                )
                if (firstGap != null) {
                    Text(
                        "Есть пустой промежуток за вчера: ${formatMinute(firstGap.startMinute)} - ${formatMinute(firstGap.endMinute)}",
                        color = Color(0xFFFFC36D)
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        TimePickerField(
                            label = "С",
                            selectedMinute = gapStartMinute,
                            onMinuteSelected = { gapStartMinute = it },
                            modifier = Modifier.weight(1f)
                        )
                        TimePickerField(
                            label = "По",
                            selectedMinute = gapEndMinute,
                            onMinuteSelected = { gapEndMinute = it },
                            modifier = Modifier.weight(1f)
                        )
                    }
                    OutlinedTextField(
                        value = gapActivity,
                        onValueChange = { gapActivity = it },
                        label = { Text("Что делал в этот промежуток") },
                        modifier = Modifier.fillMaxWidth()
                    )
                    Button(
                        onClick = {
                            val activity = gapActivity.trim()
                            if (activity.isBlank()) {
                                inputError = "Укажи активность"
                                return@Button
                            }
                            if (gapEndMinute <= gapStartMinute) {
                                inputError = "Время «По» должно быть позже «С»"
                                return@Button
                            }
                            if (gapStartMinute < firstGap.startMinute || gapEndMinute > firstGap.endMinute) {
                                inputError = "Интервал должен быть внутри пустого промежутка"
                                return@Button
                            }
                            val overlap = gapDrafts.value.any { d ->
                                gapStartMinute < d.endMinute && gapEndMinute > d.startMinute
                            }
                            if (overlap) {
                                inputError = "Этот интервал пересекается с уже добавленным"
                                return@Button
                            }
                            inputError = ""
                            gapDrafts.value = gapDrafts.value + TimeEntryDraft(
                                startMinute = gapStartMinute,
                                endMinute = gapEndMinute,
                                activity = activity
                            )
                            gapActivity = ""
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Добавить действие в промежуток")
                    }
                    if (gapDrafts.value.isNotEmpty()) {
                        Text("Добавлено действий: ${gapDrafts.value.size}", color = Color(0xFFB9D8FF))
                        gapDrafts.value.sortedBy { it.startMinute }.forEach { draft ->
                            Text(
                                "${formatMinute(draft.startMinute)} - ${formatMinute(draft.endMinute)}: ${draft.activity}",
                                color = Color(0xFFD0D0D0)
                            )
                        }
                    }
                }
                if (inputError.isNotBlank()) {
                    Text(inputError, color = Color(0xFFE57373))
                }
            }
        },
        confirmButton = {
            Button(onClick = {
                inputError = ""
                onSubmit(
                    wakeMinute,
                    sleepMinute,
                    gapDrafts.value
                )
            }) {
                Text("Сохранить")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Позже") }
        }
    )
}

@Composable
private fun TimePickerField(
    label: String,
    selectedMinute: Int?,
    onMinuteSelected: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val initialHour = ((selectedMinute ?: 8 * 60) / 60).coerceIn(0, 23)
    val initialMinute = ((selectedMinute ?: 8 * 60) % 60).coerceIn(0, 59)
    Button(
        onClick = {
            TimePickerDialog(
                context,
                { _, hourOfDay, minute ->
                    onMinuteSelected(hourOfDay * 60 + minute)
                },
                initialHour,
                initialMinute,
                true
            ).show()
        },
        modifier = modifier.fillMaxWidth()
    ) {
        Text("$label: ${formatMinute(selectedMinute).ifBlank { "выбрать время" }}")
    }
}

private fun formatMinute(minute: Int?): String {
    if (minute == null) return ""
    if (minute >= 1440) return "24:00"
    val safe = minute.coerceIn(0, 1439)
    val h = safe / 60
    val m = safe % 60
    return "%02d:%02d".format(h, m)
}

private fun formatDuration(minutes: Int): String {
    val safe = minutes.coerceAtLeast(0)
    val hours = safe / 60
    val mins = safe % 60
    val hoursFloat = (safe / 60f * 10f).roundToInt() / 10f
    return if (hours > 0 && mins > 0) {
        "$hours ч $mins мин (~$hoursFloat ч)"
    } else if (hours > 0) {
        "$hours ч"
    } else {
        "$mins мин"
    }
}

@Composable
private fun EditTimeEntryDialog(
    entry: TimeEntryEntity,
    onDismiss: () -> Unit,
    onSave: (Int, Int, String) -> Unit,
    onDelete: () -> Unit
) {
    var activity by rememberSaveable(entry.id) { mutableStateOf(entry.activity) }
    var startMinute by rememberSaveable(entry.id) { mutableStateOf(entry.startMinute) }
    var endMinute by rememberSaveable(entry.id) { mutableStateOf(entry.endMinute) }
    var inputError by rememberSaveable(entry.id) { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Редактировать интервал") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = activity,
                    onValueChange = { activity = it },
                    label = { Text("Чем занимался") },
                    modifier = Modifier.fillMaxWidth()
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    TimePickerField(
                        label = "С",
                        selectedMinute = startMinute,
                        onMinuteSelected = { startMinute = it },
                        modifier = Modifier.weight(1f)
                    )
                    TimePickerField(
                        label = "По",
                        selectedMinute = endMinute,
                        onMinuteSelected = { endMinute = it },
                        modifier = Modifier.weight(1f)
                    )
                }
                if (inputError.isNotBlank()) {
                    Text(inputError, color = Color(0xFFE57373))
                }
            }
        },
        confirmButton = {
            Button(onClick = {
                val normalizedActivity = activity.trim()
                if (normalizedActivity.isBlank()) {
                    inputError = "Укажи активность"
                    return@Button
                }
                if (endMinute <= startMinute) {
                    inputError = "Время «По» должно быть позже «С»"
                    return@Button
                }
                inputError = ""
                onSave(startMinute, endMinute, normalizedActivity)
            }) { Text("Сохранить") }
        },
        dismissButton = {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                TextButton(onClick = onDelete) { Text("Удалить", color = Color(0xFFE04B4B)) }
                TextButton(onClick = onDismiss) { Text("Отмена") }
            }
        }
    )
}

private fun minutesFromSleepToWake(sleepMinute: Int, wakeMinute: Int): Int {
    val safeSleep = sleepMinute.coerceIn(0, 1439)
    val safeWake = wakeMinute.coerceIn(0, 1439)
    return (safeWake - safeSleep + 1440) % 1440
}
