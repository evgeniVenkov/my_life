package com.example.my_life_game

import android.media.AudioManager
import android.media.ToneGenerator
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.my_life_game.data.ColdShowerLogEntity
import com.example.my_life_game.data.WimHofSessionEntity
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import kotlin.math.max

private enum class WimHofPhase {
    IDLE,
    BREATHING,
    HOLD,
    RECOVERY,
    FINISHED
}

private data class WimHofDayResult(
    val date: String,
    val coldShowerSeconds: Int,
    val cyclesCompleted: Int,
    val maxHoldSeconds: Int,
    val totalBreathingSeconds: Int
)

@Composable
fun WimHofScreen(state: UiState, vm: LifeGameViewModel) {
    var breathingSecondsText by rememberSaveable { mutableStateOf("40") }
    var cyclesText by rememberSaveable { mutableStateOf("3") }
    var showResults by rememberSaveable { mutableStateOf(false) }

    var phase by rememberSaveable { mutableStateOf(WimHofPhase.IDLE) }
    var isSessionActive by rememberSaveable { mutableStateOf(false) }
    var cyclesPlanned by rememberSaveable { mutableStateOf(3) }
    var currentCycle by rememberSaveable { mutableStateOf(1) }
    var breathingRemaining by rememberSaveable { mutableStateOf(40) }
    var holdElapsed by rememberSaveable { mutableStateOf(0) }
    var recoveryRemaining by rememberSaveable { mutableStateOf(15) }
    var maxHoldSeconds by rememberSaveable { mutableStateOf(0) }
    var completedCycles by rememberSaveable { mutableStateOf(0) }
    var sessionStartMillis by rememberSaveable { mutableStateOf(0L) }

    var showerRunning by rememberSaveable { mutableStateOf(false) }
    var showerElapsedSeconds by rememberSaveable { mutableStateOf(0) }
    var showerManualMinutes by rememberSaveable { mutableStateOf("") }
    var showerManualSeconds by rememberSaveable { mutableStateOf("") }

    val parsedBreathingSeconds = breathingSecondsText.toIntOrNull()?.coerceAtLeast(1)
    val parsedCycles = cyclesText.toIntOrNull()?.coerceIn(1, 30)

    val toneGenerator = remember { ToneGenerator(AudioManager.STREAM_NOTIFICATION, 100) }
    DisposableEffect(Unit) {
        onDispose { toneGenerator.release() }
    }

    fun startSession() {
        cyclesPlanned = parsedCycles ?: 3
        currentCycle = 1
        completedCycles = 0
        maxHoldSeconds = 0
        holdElapsed = 0
        recoveryRemaining = 15
        breathingRemaining = parsedBreathingSeconds ?: 40
        sessionStartMillis = System.currentTimeMillis()
        phase = WimHofPhase.BREATHING
        isSessionActive = true
    }

    fun resetSessionState() {
        isSessionActive = false
        phase = WimHofPhase.IDLE
        currentCycle = 1
        holdElapsed = 0
        recoveryRemaining = 15
        maxHoldSeconds = 0
        completedCycles = 0
        sessionStartMillis = 0L
        breathingRemaining = parsedBreathingSeconds ?: 40
    }

    fun endHoldAndGoRecovery() {
        maxHoldSeconds = max(maxHoldSeconds, holdElapsed)
        recoveryRemaining = 15
        phase = WimHofPhase.RECOVERY
    }

    fun finishSession(saveProgress: Boolean) {
        isSessionActive = false
        phase = WimHofPhase.FINISHED
        if (saveProgress && completedCycles > 0 && sessionStartMillis > 0L) {
            val total = ((System.currentTimeMillis() - sessionStartMillis) / 1000L).toInt().coerceAtLeast(0)
            vm.saveWimHofSession(
                breathingSeconds = parsedBreathingSeconds ?: 40,
                cyclesPlanned = cyclesPlanned,
                cyclesCompleted = completedCycles,
                maxHoldSeconds = maxHoldSeconds,
                totalDurationSeconds = total
            )
        }
    }

    LaunchedEffect(isSessionActive, phase, currentCycle) {
        while (isSessionActive) {
            kotlinx.coroutines.delay(1000)
            when (phase) {
                WimHofPhase.BREATHING -> {
                    if (breathingRemaining == 15) {
                        toneGenerator.startTone(ToneGenerator.TONE_PROP_BEEP, 180)
                    }
                    if (breathingRemaining > 1) {
                        breathingRemaining -= 1
                    } else {
                        phase = WimHofPhase.HOLD
                        holdElapsed = 0
                    }
                }

                WimHofPhase.HOLD -> {
                    holdElapsed += 1
                }

                WimHofPhase.RECOVERY -> {
                    if (recoveryRemaining > 1) {
                        recoveryRemaining -= 1
                    } else {
                        completedCycles = currentCycle
                        if (currentCycle >= cyclesPlanned) {
                            finishSession(saveProgress = true)
                        } else {
                            currentCycle += 1
                            breathingRemaining = parsedBreathingSeconds ?: 40
                            phase = WimHofPhase.BREATHING
                        }
                    }
                }

                WimHofPhase.IDLE,
                WimHofPhase.FINISHED -> Unit
            }
        }
    }

    LaunchedEffect(showerRunning) {
        while (showerRunning) {
            kotlinx.coroutines.delay(1000)
            showerElapsedSeconds += 1
        }
    }

    val dailyResults = remember(state.wimHofSessions, state.coldShowerLogs) {
        buildWimHofResults(state.wimHofSessions, state.coldShowerLogs)
    }

    val centerButtonLabel = when {
        !isSessionActive -> "НАЧАТЬ"
        phase == WimHofPhase.HOLD -> "ЗАКОНЧИТЬ\nЗАДЕРЖКУ"
        phase == WimHofPhase.BREATHING -> "ДЫШИ"
        phase == WimHofPhase.RECOVERY -> "15 СЕК"
        else -> "ЖДИ"
    }

    LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        item {
            Card(colors = CardDefaults.cardColors(containerColor = Color(0xFF1A2430))) {
                Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Дыхательная практика Вима Хофа", color = Color.White, fontWeight = FontWeight.Bold)
                    OutlinedTextField(
                        value = breathingSecondsText,
                        onValueChange = { breathingSecondsText = it.filter(Char::isDigit) },
                        label = { Text("Время дыхания в цикле (сек)") },
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = cyclesText,
                        onValueChange = { cyclesText = it.filter(Char::isDigit) },
                        label = { Text("Количество циклов") },
                        modifier = Modifier.fillMaxWidth()
                    )

                    Text(
                        text = when (phase) {
                            WimHofPhase.IDLE -> "Нажми большую кнопку для старта"
                            WimHofPhase.BREATHING -> "Цикл $currentCycle/$cyclesPlanned: дыхание ${formatSeconds(breathingRemaining)}"
                            WimHofPhase.HOLD -> "Цикл $currentCycle/$cyclesPlanned: задержка ${formatSeconds(holdElapsed)}"
                            WimHofPhase.RECOVERY -> "Цикл $currentCycle/$cyclesPlanned: дополнительная задержка ${formatSeconds(recoveryRemaining)}"
                            WimHofPhase.FINISHED -> "Сессия завершена"
                        },
                        color = Color(0xFFDCEBFF)
                    )
                    Text(
                        text = "Подходов выполнено: $completedCycles | Лучшая задержка: ${formatSeconds(maxHoldSeconds)}",
                        color = Color(0xFFB7C6D9)
                    )

                    Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                        Button(
                            enabled = (!isSessionActive && parsedBreathingSeconds != null && parsedCycles != null) || phase == WimHofPhase.HOLD,
                            onClick = {
                                when {
                                    !isSessionActive -> startSession()
                                    phase == WimHofPhase.HOLD -> endHoldAndGoRecovery()
                                }
                            },
                            modifier = Modifier.size(190.dp),
                            shape = CircleShape
                        ) {
                            Text(
                                text = centerButtonLabel,
                                textAlign = TextAlign.Center,
                                fontSize = 21.sp,
                                fontWeight = FontWeight.Bold,
                                lineHeight = 24.sp
                            )
                        }
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(
                            enabled = isSessionActive,
                            onClick = { finishSession(saveProgress = true) },
                            modifier = Modifier.weight(1f)
                        ) { Text("Остановить и сохранить") }
                        Button(
                            enabled = !isSessionActive,
                            onClick = { resetSessionState() },
                            modifier = Modifier.weight(1f)
                        ) { Text("Сброс") }
                    }
                }
            }
        }

        item {
            Card(colors = CardDefaults.cardColors(containerColor = Color(0xFF1F2C24))) {
                Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Холодный душ", color = Color.White, fontWeight = FontWeight.Bold)
                    Text("Секундомер: ${formatSeconds(showerElapsedSeconds)}", color = Color(0xFFCDEAD5))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(
                            enabled = !showerRunning,
                            onClick = {
                                showerElapsedSeconds = 0
                                showerRunning = true
                            },
                            modifier = Modifier.weight(1f)
                        ) { Text("Старт") }
                        Button(
                            enabled = showerRunning,
                            onClick = {
                                showerRunning = false
                                vm.saveColdShowerLog(showerElapsedSeconds)
                            },
                            modifier = Modifier.weight(1f)
                        ) { Text("Стоп и сохранить") }
                    }

                    Text("Или просто запиши время с часов", color = Color(0xFFCDEAD5))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                        OutlinedTextField(
                            value = showerManualMinutes,
                            onValueChange = { showerManualMinutes = it.filter(Char::isDigit) },
                            label = { Text("Мин") },
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = showerManualSeconds,
                            onValueChange = { showerManualSeconds = it.filter(Char::isDigit) },
                            label = { Text("Сек") },
                            modifier = Modifier.weight(1f)
                        )
                    }

                    val manualMinutes = showerManualMinutes.toIntOrNull()?.coerceAtLeast(0) ?: 0
                    val manualSeconds = showerManualSeconds.toIntOrNull()?.coerceIn(0, 59) ?: 0
                    val manualTotal = manualMinutes * 60 + manualSeconds

                    Button(
                        enabled = manualTotal > 0,
                        onClick = {
                            vm.saveColdShowerLog(manualTotal)
                            showerManualMinutes = ""
                            showerManualSeconds = ""
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) { Text("Сохранить введенное время") }
                }
            }
        }

        item {
            Button(onClick = { showResults = !showResults }, modifier = Modifier.fillMaxWidth()) {
                Text(if (showResults) "Скрыть результаты" else "Показать результаты")
            }
        }

        if (showResults) {
            if (dailyResults.isEmpty()) {
                item {
                    Card(colors = CardDefaults.cardColors(containerColor = Color(0xFF1A1A1A))) {
                        Text("Пока нет записей", color = Color(0xFFBDBDBD), modifier = Modifier.padding(10.dp))
                    }
                }
            } else {
                item { WimHofResultsHeaderRow() }
                items(dailyResults, key = { it.date }) { row ->
                    WimHofResultsRow(row)
                }
            }
        }
    }
}

@Composable
private fun WimHofResultsHeaderRow() {
    val scroll = rememberScrollState()
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(scroll)
            .background(Color(0xFF2A2A2A))
            .padding(vertical = 8.dp, horizontal = 10.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        HeaderCell("Дата", 110.dp)
        HeaderCell("Хол. душ", 100.dp)
        HeaderCell("Подходы", 90.dp)
        HeaderCell("Макс. задержка", 130.dp)
        HeaderCell("Общее время", 120.dp)
    }
}

@Composable
private fun WimHofResultsRow(row: WimHofDayResult) {
    val scroll = rememberScrollState()
    Card(colors = CardDefaults.cardColors(containerColor = Color(0xFF1A1A1A))) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(scroll)
                .padding(vertical = 8.dp, horizontal = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            DataCell(formatDate(row.date), 110.dp)
            DataCell(if (row.coldShowerSeconds > 0) formatSeconds(row.coldShowerSeconds) else "-", 100.dp)
            DataCell(row.cyclesCompleted.toString(), 90.dp)
            DataCell(formatSeconds(row.maxHoldSeconds), 130.dp)
            DataCell(formatSeconds(row.totalBreathingSeconds), 120.dp)
        }
    }
}

@Composable
private fun HeaderCell(text: String, width: androidx.compose.ui.unit.Dp) {
    Text(text = text, color = Color.White, fontWeight = FontWeight.Bold, modifier = Modifier.width(width))
}

@Composable
private fun DataCell(text: String, width: androidx.compose.ui.unit.Dp) {
    Text(text = text, color = Color(0xFFD7EEDC), modifier = Modifier.width(width))
}

private fun buildWimHofResults(
    sessions: List<WimHofSessionEntity>,
    coldShowerLogs: List<ColdShowerLogEntity>
): List<WimHofDayResult> {
    val groupedSessions = sessions.groupBy { it.date }
    val groupedShowers = coldShowerLogs.groupBy { it.date }
    val allDates = (groupedSessions.keys + groupedShowers.keys).toSet().sortedDescending()

    return allDates.map { date ->
        val daySessions = groupedSessions[date].orEmpty()
        val dayShowers = groupedShowers[date].orEmpty()
        WimHofDayResult(
            date = date,
            coldShowerSeconds = dayShowers.sumOf { it.durationSeconds },
            cyclesCompleted = daySessions.sumOf { it.cyclesCompleted },
            maxHoldSeconds = daySessions.maxOfOrNull { it.maxHoldSeconds } ?: 0,
            totalBreathingSeconds = daySessions.sumOf { it.totalDurationSeconds }
        )
    }
}

private fun formatSeconds(totalSeconds: Int): String {
    val safe = totalSeconds.coerceAtLeast(0)
    val minutes = safe / 60
    val seconds = safe % 60
    return "%02d:%02d".format(minutes, seconds)
}

private fun formatDate(raw: String): String {
    return runCatching {
        val parsed = LocalDate.parse(raw)
        parsed.format(DateTimeFormatter.ofPattern("dd.MM.yyyy"))
    }.getOrElse { raw }
}
