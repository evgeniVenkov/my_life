package com.example.my_life_game

import android.media.AudioManager
import android.media.AudioAttributes
import android.media.ToneGenerator
import android.os.Bundle
import android.speech.tts.TextToSpeech
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.my_life_game.data.WimHofSessionEntity
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.max

private enum class WimHofPhase {
    IDLE,
    BREATHING,
    HOLD,
    RECOVERY,
    FINISHED
}

@Composable
fun WimHofScreen(state: UiState, vm: LifeGameViewModel) {
    val context = LocalContext.current
    var breathingSecondsText by rememberSaveable { mutableStateOf("330") }
    var cyclesText by rememberSaveable { mutableStateOf("3") }
    var showResults by rememberSaveable { mutableStateOf(false) }

    var phase by rememberSaveable { mutableStateOf(WimHofPhase.IDLE) }
    var isSessionActive by rememberSaveable { mutableStateOf(false) }
    var cyclesPlanned by rememberSaveable { mutableStateOf(3) }
    var currentCycle by rememberSaveable { mutableStateOf(1) }
    var breathingRemaining by rememberSaveable { mutableStateOf(330) }
    var holdElapsed by rememberSaveable { mutableStateOf(0) }
    var holdDurations by rememberSaveable { mutableStateOf(listOf<Int>()) }
    var recoveryRemaining by rememberSaveable { mutableStateOf(15) }
    var maxHoldSeconds by rememberSaveable { mutableStateOf(0) }
    var completedCycles by rememberSaveable { mutableStateOf(0) }
    var sessionStartMillis by rememberSaveable { mutableStateOf(0L) }

    var showerRunning by rememberSaveable { mutableStateOf(false) }
    var showerElapsedSeconds by rememberSaveable { mutableStateOf(0) }
    var showerManualMinutes by rememberSaveable { mutableStateOf("") }
    var showerManualSeconds by rememberSaveable { mutableStateOf("") }
    var selectedSessionId by rememberSaveable { mutableStateOf<Long?>(null) }

    val parsedBreathingSeconds = breathingSecondsText.toIntOrNull()?.coerceAtLeast(1)
    val parsedCycles = cyclesText.toIntOrNull()?.coerceIn(1, 30)
    val coldShowerByDate = remember(state.coldShowerLogs) {
        state.coldShowerLogs
            .groupBy { it.date }
            .mapValues { (_, rows) -> rows.sumOf { it.durationSeconds } }
    }

    val toneGenerator = remember { ToneGenerator(AudioManager.STREAM_ALARM, 100) }
    DisposableEffect(Unit) {
        onDispose { toneGenerator.release() }
    }
    fun playLoudSignal() {
        toneGenerator.startTone(ToneGenerator.TONE_CDMA_ALERT_CALL_GUARD, 850)
    }

    var ttsReady by remember { mutableStateOf(false) }
    var textToSpeech by remember { mutableStateOf<TextToSpeech?>(null) }
    DisposableEffect(context) {
        var initializedTts: TextToSpeech? = null
        val tts = TextToSpeech(context) { status ->
            val currentTts = initializedTts
            if (status == TextToSpeech.SUCCESS) {
                if (currentTts != null) {
                    val result = currentTts.setLanguage(Locale("ru", "RU"))
                    ttsReady = result != TextToSpeech.LANG_MISSING_DATA && result != TextToSpeech.LANG_NOT_SUPPORTED
                    currentTts.setSpeechRate(1.0f)
                    currentTts.setAudioAttributes(
                        AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_ALARM)
                            .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                            .build()
                    )
                } else {
                    ttsReady = false
                }
            } else {
                ttsReady = false
            }
        }
        initializedTts = tts
        textToSpeech = tts
        onDispose {
            tts.stop()
            tts.shutdown()
            textToSpeech = null
            ttsReady = false
        }
    }
    fun speakBreathingWarning(secondsLeft: Int) {
        val speech = when (secondsLeft) {
            60 -> "Осталось одна минута"
            30 -> "Осталось 30 секунд"
            else -> null
        } ?: return
        val tts = textToSpeech
        if (ttsReady && tts != null) {
            val params = Bundle().apply {
                putFloat(TextToSpeech.Engine.KEY_PARAM_VOLUME, 1.0f)
            }
            tts.speak(speech, TextToSpeech.QUEUE_FLUSH, params, "wim_hof_warning_$secondsLeft")
        } else {
            playLoudSignal()
        }
    }

    fun startSession() {
        cyclesPlanned = parsedCycles ?: 3
        currentCycle = 1
        completedCycles = 0
        maxHoldSeconds = 0
        holdElapsed = 0
        holdDurations = emptyList()
        recoveryRemaining = 15
        breathingRemaining = parsedBreathingSeconds ?: 330
        sessionStartMillis = System.currentTimeMillis()
        phase = WimHofPhase.BREATHING
        isSessionActive = true
    }

    fun resetSessionState() {
        isSessionActive = false
        phase = WimHofPhase.IDLE
        currentCycle = 1
        holdElapsed = 0
        holdDurations = emptyList()
        recoveryRemaining = 15
        maxHoldSeconds = 0
        completedCycles = 0
        sessionStartMillis = 0L
        breathingRemaining = parsedBreathingSeconds ?: 330
    }

    fun endHoldAndGoRecovery() {
        if (phase != WimHofPhase.HOLD) return
        playLoudSignal()
        if (holdElapsed > 0) {
            holdDurations = holdDurations + holdElapsed
        }
        maxHoldSeconds = max(maxHoldSeconds, holdElapsed)
        recoveryRemaining = 15
        phase = WimHofPhase.RECOVERY
    }

    fun finishSession(saveProgress: Boolean) {
        val wasInHold = phase == WimHofPhase.HOLD
        isSessionActive = false
        phase = WimHofPhase.FINISHED
        if (saveProgress && completedCycles > 0 && sessionStartMillis > 0L) {
            val finalHoldDurations = if (wasInHold && holdElapsed > 0) {
                holdDurations + holdElapsed
            } else {
                holdDurations
            }
            val finalMaxHoldSeconds = finalHoldDurations.maxOrNull() ?: maxHoldSeconds
            val total = ((System.currentTimeMillis() - sessionStartMillis) / 1000L).toInt().coerceAtLeast(0)
            vm.saveWimHofSession(
                breathingSeconds = parsedBreathingSeconds ?: 330,
                cyclesPlanned = cyclesPlanned,
                cyclesCompleted = completedCycles,
                maxHoldSeconds = finalMaxHoldSeconds,
                totalDurationSeconds = total,
                holdDurationsCsv = finalHoldDurations.joinToString(",")
            )
        }
    }

    LaunchedEffect(isSessionActive, phase, currentCycle) {
        while (isSessionActive) {
            kotlinx.coroutines.delay(1000)
            when (phase) {
                WimHofPhase.BREATHING -> {
                    if (breathingRemaining == 60 || breathingRemaining == 30) {
                        speakBreathingWarning(breathingRemaining)
                    } else if (breathingRemaining == 3) {
                        playLoudSignal()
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
                        playLoudSignal()
                        completedCycles = currentCycle
                        if (currentCycle >= cyclesPlanned) {
                            finishSession(saveProgress = true)
                        } else {
                            currentCycle += 1
                            breathingRemaining = parsedBreathingSeconds ?: 330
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

    val centerButtonLabel = when {
        !isSessionActive -> "НАЧАТЬ"
        phase == WimHofPhase.HOLD -> "ЗАКОНЧИТЬ\nЗАДЕРЖКУ"
        phase == WimHofPhase.BREATHING -> "ДЫШИ"
        phase == WimHofPhase.RECOVERY -> "15 СЕК"
        else -> "ЖДИ"
    }
    val holdTapEnabled = isSessionActive && phase == WimHofPhase.HOLD
    val holdTapInteraction = remember { MutableInteractionSource() }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .clickable(
                enabled = holdTapEnabled,
                interactionSource = holdTapInteraction,
                indication = null,
                onClick = { endHoldAndGoRecovery() }
            ),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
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
                    Text(
                        text = "Все задержки: ${formatHoldDurations(holdDurations)}",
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
                            modifier = if (phase == WimHofPhase.HOLD) {
                                Modifier
                                    .fillMaxWidth()
                                    .height(240.dp)
                            } else {
                                Modifier.size(190.dp)
                            },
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
            item { Text("Сессии (нажми строку для редактирования)", color = Color(0xFFDCEBFF), fontWeight = FontWeight.SemiBold) }
            if (state.wimHofSessions.isEmpty()) {
                item {
                    Card(colors = CardDefaults.cardColors(containerColor = Color(0xFF1A1A1A))) {
                        Text("Нет сессий для редактирования", color = Color(0xFFBDBDBD), modifier = Modifier.padding(10.dp))
                    }
                }
            } else {
                item { WimHofSessionHeaderRow() }
                items(state.wimHofSessions.take(30), key = { it.id }) { session ->
                    WimHofSessionRow(
                        row = session,
                        coldShowerSeconds = coldShowerByDate[session.date] ?: 0,
                        onClick = { selectedSessionId = session.id }
                    )
                }
            }
        }
    }

    val selectedSession = state.wimHofSessions.firstOrNull { it.id == selectedSessionId }
    if (selectedSession != null) {
        WimHofSessionEditDialog(
            row = selectedSession,
            onDismiss = { selectedSessionId = null },
            onSave = { updated ->
                vm.updateWimHofSession(updated)
                selectedSessionId = null
            }
        )
    }
}

@Composable
private fun WimHofSessionEditDialog(
    row: WimHofSessionEntity,
    onDismiss: () -> Unit,
    onSave: (WimHofSessionEntity) -> Unit
) {
    var breathingSeconds by remember(row.id) { mutableStateOf(row.breathingSeconds.toString()) }
    var cyclesPlanned by remember(row.id) { mutableStateOf(row.cyclesPlanned.toString()) }
    var cyclesCompleted by remember(row.id) { mutableStateOf(row.cyclesCompleted.toString()) }
    var maxHoldSeconds by remember(row.id) { mutableStateOf(row.maxHoldSeconds.toString()) }
    var totalDurationSeconds by remember(row.id) { mutableStateOf(row.totalDurationSeconds.toString()) }
    var holdDurationsCsv by remember(row.id) { mutableStateOf(row.holdDurationsCsv) }

    val parsedBreathing = breathingSeconds.toIntOrNull()?.coerceAtLeast(1)
    val parsedCyclesPlanned = cyclesPlanned.toIntOrNull()?.coerceAtLeast(1)
    val parsedCyclesCompleted = cyclesCompleted.toIntOrNull()?.coerceAtLeast(0)
    val parsedMaxHold = maxHoldSeconds.toIntOrNull()?.coerceAtLeast(0)
    val parsedTotal = totalDurationSeconds.toIntOrNull()?.coerceAtLeast(0)
    val canSave = parsedBreathing != null &&
        parsedCyclesPlanned != null &&
        parsedCyclesCompleted != null &&
        parsedMaxHold != null &&
        parsedTotal != null &&
        parsedCyclesCompleted <= parsedCyclesPlanned

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Редактирование сессии ${formatDate(row.date)}") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = breathingSeconds,
                    onValueChange = { breathingSeconds = it.filter(Char::isDigit) },
                    label = { Text("Дыхание в цикле (сек)") },
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = cyclesPlanned,
                    onValueChange = { cyclesPlanned = it.filter(Char::isDigit) },
                    label = { Text("Циклов запланировано") },
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = cyclesCompleted,
                    onValueChange = { cyclesCompleted = it.filter(Char::isDigit) },
                    label = { Text("Циклов выполнено") },
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = maxHoldSeconds,
                    onValueChange = { maxHoldSeconds = it.filter(Char::isDigit) },
                    label = { Text("Максимальная задержка (сек)") },
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = totalDurationSeconds,
                    onValueChange = { totalDurationSeconds = it.filter(Char::isDigit) },
                    label = { Text("Общее время сессии (сек)") },
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = holdDurationsCsv,
                    onValueChange = { holdDurationsCsv = it.filter { ch -> ch.isDigit() || ch == ',' || ch == ';' || ch == ' ' } },
                    label = { Text("Все задержки (сек, через запятую)") },
                    modifier = Modifier.fillMaxWidth()
                )
                if (!canSave) {
                    Text(
                        text = "Проверь поля: выполненные циклы не могут быть больше запланированных",
                        color = Color(0xFFFFCE7A)
                    )
                }
            }
        },
        confirmButton = {
            Button(
                enabled = canSave,
                onClick = {
                    onSave(
                        row.copy(
                            breathingSeconds = parsedBreathing ?: row.breathingSeconds,
                            cyclesPlanned = parsedCyclesPlanned ?: row.cyclesPlanned,
                            cyclesCompleted = parsedCyclesCompleted ?: row.cyclesCompleted,
                            maxHoldSeconds = parsedMaxHold ?: row.maxHoldSeconds,
                            totalDurationSeconds = parsedTotal ?: row.totalDurationSeconds,
                            holdDurationsCsv = holdDurationsCsv
                        )
                    )
                }
            ) { Text("Сохранить") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Отмена") }
        }
    )
}

@Composable
private fun WimHofSessionHeaderRow() {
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
        HeaderCell("Хол.душ", 90.dp)
        HeaderCell("Дых.цикл", 90.dp)
        HeaderCell("План", 70.dp)
        HeaderCell("Вып", 60.dp)
        HeaderCell("Макс.зад", 90.dp)
        HeaderCell("Задержки", 220.dp)
        HeaderCell("Общее", 90.dp)
    }
}

@Composable
private fun WimHofSessionRow(row: WimHofSessionEntity, coldShowerSeconds: Int, onClick: () -> Unit) {
    val scroll = rememberScrollState()
    Card(colors = CardDefaults.cardColors(containerColor = Color(0xFF1A1A1A))) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(scroll)
                .clickable { onClick() }
                .padding(vertical = 8.dp, horizontal = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            DataCell(formatDate(row.date), 110.dp)
            DataCell(if (coldShowerSeconds > 0) formatSeconds(coldShowerSeconds) else "-", 90.dp)
            DataCell(row.breathingSeconds.toString(), 90.dp)
            DataCell(row.cyclesPlanned.toString(), 70.dp)
            DataCell(row.cyclesCompleted.toString(), 60.dp)
            DataCell(formatSeconds(row.maxHoldSeconds), 90.dp)
            DataCell(formatHoldDurations(row.holdDurationsCsv), 220.dp)
            DataCell(formatSeconds(row.totalDurationSeconds), 90.dp)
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

private fun formatHoldDurations(values: List<Int>): String {
    if (values.isEmpty()) return "-"
    return values.joinToString(" | ") { formatSeconds(it) }
}

private fun formatHoldDurations(rawCsv: String): String {
    val values = rawCsv
        .split(',', ';', ' ')
        .mapNotNull { token -> token.trim().toIntOrNull()?.coerceAtLeast(0) }
    return formatHoldDurations(values)
}
