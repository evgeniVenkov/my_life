package com.example.my_life_game

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Mail
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.my_life_game.data.MeAchievedItemEntity
import com.example.my_life_game.data.MeCurrentItemEntity
import com.example.my_life_game.data.MeFutureLetterEntity
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.max

private val meDateFormatter: DateTimeFormatter = DateTimeFormatter.ofPattern("dd MMM yyyy, HH:mm", Locale("ru"))
private const val ME_VISION_LOCK_MONTHS = 6L

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MeModernScreen(state: UiState, vm: LifeGameViewModel) {
    var visionDraft by rememberSaveable(state.meVision?.updatedAtMillis) { mutableStateOf(state.meVision?.text.orEmpty()) }
    var visionExpanded by rememberSaveable { mutableStateOf(false) }
    var newCurrentText by rememberSaveable { mutableStateOf("") }
    var newAchievedText by rememberSaveable { mutableStateOf("") }
    var newLetterText by rememberSaveable { mutableStateOf("") }
    var unlockAfterDays by rememberSaveable { mutableStateOf("30") }

    val today = remember { LocalDate.now() }
    val nowMillis = System.currentTimeMillis()
    val visionUnlockAtMillis = remember(state.meVision?.updatedAtMillis) {
        state.meVision?.updatedAtMillis?.let(::meVisionUnlockAtMillis)
    }
    val visionLocked = visionUnlockAtMillis?.let { nowMillis < it } ?: false
    val visionLockText = visionUnlockAtMillis?.let {
        if (visionLocked) "Доступно через: ${formatDateTime(it)}" else "Можно редактировать"
    } ?: "После сохранения редактирование блокируется на 6 месяцев"
    val activeCurrentItems = remember(state.meCurrentItems) {
        state.meCurrentItems.filter { millisToLocalDate(it.createdAtMillis) == today }
    }
    val archivedCurrentItems = remember(state.meCurrentItems) {
        state.meCurrentItems.filter { millisToLocalDate(it.createdAtMillis) != today }
    }

    LazyColumn(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = Color.Transparent),
                shape = RoundedCornerShape(22.dp)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(
                            brush = Brush.linearGradient(
                                listOf(Color(0xFF113A2D), Color(0xFF1D5C46), Color(0xFF1A2C59))
                            )
                        )
                        .padding(14.dp)
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Желаемое будущее",
                                color = Color.White,
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold
                            )
                            TextButton(onClick = { visionExpanded = !visionExpanded }) {
                                Text(if (visionExpanded) "Свернуть" else "Развернуть")
                            }
                        }
                        Text(
                            text = "Опиши свою большую картину жизни. Это главный ориентир.",
                            color = Color(0xFFD3F7E5),
                            style = MaterialTheme.typography.bodyMedium
                        )
                        Text(
                            text = visionLockText,
                            color = if (visionLocked) Color(0xFFFFD79A) else Color(0xFFD2DFFF),
                            style = MaterialTheme.typography.bodySmall
                        )
                        if (visionExpanded) {
                            OutlinedTextField(
                                value = visionDraft,
                                onValueChange = { visionDraft = it },
                                label = { Text("Я в будущем") },
                                minLines = 5,
                                enabled = !visionLocked,
                                modifier = Modifier.fillMaxWidth()
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Button(
                                    enabled = !visionLocked && visionDraft.isNotBlank(),
                                    onClick = { vm.saveMeVision(visionDraft) },
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = Color(0xFF7CF2B0),
                                        contentColor = Color(0xFF062016)
                                    )
                                ) {
                                    Icon(Icons.Default.Check, contentDescription = null)
                                    Spacer(Modifier.width(6.dp))
                                    Text("Сохранить")
                                }
                                if (state.meVision?.updatedAtMillis != null) {
                                    Text(
                                        text = "Обновлено: ${formatDateTime(state.meVision.updatedAtMillis)}",
                                        color = Color(0xFFD2DFFF),
                                        style = MaterialTheme.typography.bodySmall,
                                        modifier = Modifier.align(Alignment.CenterVertically)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        item {
            SectionCard(title = "Что у меня есть сейчас", subtitle = "Показывается только в день добавления") {
                OutlinedTextField(
                    value = newCurrentText,
                    onValueChange = { newCurrentText = it },
                    label = { Text("Например: стабильный доход, тренировка, энергия") },
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(8.dp))
                Button(
                    enabled = newCurrentText.isNotBlank(),
                    onClick = {
                        vm.addMeCurrentItem(newCurrentText)
                        newCurrentText = ""
                    }
                ) {
                    Text("Добавить")
                }
                Spacer(Modifier.height(10.dp))
                if (activeCurrentItems.isEmpty()) {
                    Text("Сегодня пока пусто", color = Color(0xFF9D9D9D))
                } else {
                    activeCurrentItems.forEach { item ->
                        CurrentItemRow(item = item)
                    }
                }
            }
        }

        item {
            SectionCard(title = "Тот я, который добился цели", subtitle = "Отмечай зелёным, что уже есть") {
                OutlinedTextField(
                    value = newAchievedText,
                    onValueChange = { newAchievedText = it },
                    label = { Text("Добавить качество/результат") },
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(8.dp))
                Button(
                    enabled = newAchievedText.isNotBlank(),
                    onClick = {
                        vm.addMeAchievedItem(newAchievedText)
                        newAchievedText = ""
                    }
                ) {
                    Text("Добавить в чеклист")
                }
                Spacer(Modifier.height(10.dp))
                if (state.meAchievedItems.isEmpty()) {
                    Text("Чеклист пока пуст", color = Color(0xFF9D9D9D))
                } else {
                    state.meAchievedItems.forEach { row ->
                        AchievedItemRow(
                            row = row,
                            onToggle = { checked -> vm.toggleMeAchievedItem(row.id, checked) },
                            onDelete = { vm.deleteMeAchievedItem(row.id) }
                        )
                    }
                }
            }
        }

        item {
            SectionCard(title = "Письмо себе в будущее", subtitle = "Письмо откроется только через выбранное время") {
                OutlinedTextField(
                    value = newLetterText,
                    onValueChange = { newLetterText = it },
                    label = { Text("Текст письма") },
                    minLines = 4,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    value = unlockAfterDays,
                    onValueChange = { unlockAfterDays = it.filter(Char::isDigit) },
                    label = { Text("Открыть через дней") },
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(8.dp))
                val unlockDays = unlockAfterDays.toIntOrNull()?.coerceAtLeast(1) ?: 30
                Button(
                    enabled = newLetterText.isNotBlank(),
                    onClick = {
                        val unlockAt = System.currentTimeMillis() + unlockDays * 24L * 60L * 60L * 1000L
                        vm.addFutureLetter(newLetterText, unlockAt)
                        newLetterText = ""
                    }
                ) {
                    Icon(Icons.Default.Mail, contentDescription = null)
                    Spacer(Modifier.width(6.dp))
                    Text("Отправить себе")
                }
                Spacer(Modifier.height(10.dp))
                if (state.meFutureLetters.isEmpty()) {
                    Text("Писем пока нет", color = Color(0xFF9D9D9D))
                } else {
                    state.meFutureLetters.forEach { letter ->
                        FutureLetterCard(letter = letter, onOpen = { vm.openFutureLetter(letter.id) })
                    }
                }
            }
        }

        item {
            SectionCard(title = "История", subtitle = "Твоя переписка с собой и то, что у тебя было") {
                Text("История писем", color = Color(0xFFCFE1FF), style = MaterialTheme.typography.titleSmall)
                Spacer(Modifier.height(6.dp))
                if (state.meFutureLetters.isEmpty()) {
                    Text("Нет писем", color = Color(0xFF9D9D9D))
                } else {
                    state.meFutureLetters.forEach { letter ->
                        Text(
                            text = "• ${formatDateTime(letter.createdAtMillis)} -> открыть ${formatDateTime(letter.unlockAtMillis)}",
                            color = Color(0xFFE2E2E2),
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                }
                Spacer(Modifier.height(12.dp))
                Text("Что было у меня", color = Color(0xFFCFE1FF), style = MaterialTheme.typography.titleSmall)
                Spacer(Modifier.height(6.dp))
                if (archivedCurrentItems.isEmpty()) {
                    Text("Пока нет архивных записей", color = Color(0xFF9D9D9D))
                } else {
                    archivedCurrentItems.forEach { item ->
                        Text(
                            text = "• ${formatDate(item.createdAtMillis)} у меня было: ${item.text}",
                            color = Color(0xFFE2E2E2),
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                }
            }
        }

        item { Spacer(Modifier.height(18.dp)) }
    }
}

@Composable
private fun SectionCard(title: String, subtitle: String, content: @Composable () -> Unit) {
    Card(
        colors = CardDefaults.cardColors(containerColor = Color(0xFF171C23)),
        shape = RoundedCornerShape(20.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(title, color = Color.White, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
            Text(subtitle, color = Color(0xFF9FB5D4), style = MaterialTheme.typography.bodySmall)
            Spacer(Modifier.height(6.dp))
            content()
        }
    }
}

@Composable
private fun CurrentItemRow(item: MeCurrentItemEntity) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp)
            .background(Color(0xFF212A36), RoundedCornerShape(12.dp))
            .padding(horizontal = 10.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(item.text, color = Color.White)
            Text("Добавлено сегодня", color = Color(0xFF9FB5D4), style = MaterialTheme.typography.bodySmall)
        }
    }
}

@Composable
private fun AchievedItemRow(row: MeAchievedItemEntity, onToggle: (Boolean) -> Unit, onDelete: () -> Unit) {
    val bg = if (row.hasIt) Color(0xFF163526) else Color(0xFF222222)
    val textColor = if (row.hasIt) Color(0xFF8AF7B6) else Color.White
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp)
            .background(bg, RoundedCornerShape(12.dp))
            .padding(horizontal = 8.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Checkbox(checked = row.hasIt, onCheckedChange = onToggle)
        Text(text = row.text, color = textColor, modifier = Modifier.weight(1f))
        IconButton(onClick = onDelete) {
            Icon(Icons.Default.Delete, contentDescription = "Удалить", tint = Color(0xFFE67B7B))
        }
    }
}

@Composable
private fun FutureLetterCard(letter: MeFutureLetterEntity, onOpen: () -> Unit) {
    val now = System.currentTimeMillis()
    val unlocked = now >= letter.unlockAtMillis
    val opened = letter.openedAtMillis != null

    Card(colors = CardDefaults.cardColors(containerColor = Color(0xFF1F2630)), shape = RoundedCornerShape(16.dp)) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(
                    imageVector = if (unlocked) Icons.Default.Mail else Icons.Default.Lock,
                    contentDescription = null,
                    tint = if (unlocked) Color(0xFF87E9B3) else Color(0xFFFFCE7A),
                    modifier = Modifier.size(18.dp)
                )
                Text(
                    text = if (unlocked) "Письмо доступно" else "Письмо закрыто",
                    color = Color.White,
                    style = MaterialTheme.typography.titleSmall
                )
            }
            Text("Написано: ${formatDateTime(letter.createdAtMillis)}", color = Color(0xFFABC4E8), style = MaterialTheme.typography.bodySmall)
            Text("Открыть: ${formatDateTime(letter.unlockAtMillis)}", color = Color(0xFFABC4E8), style = MaterialTheme.typography.bodySmall)

            if (!unlocked) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.Schedule, contentDescription = null, tint = Color(0xFFFFCE7A), modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text(
                        text = "Осталось: ${formatRemaining(letter.unlockAtMillis - now)}",
                        color = Color(0xFFFFCE7A),
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            }

            if (unlocked && !opened) {
                Button(onClick = onOpen) { Text("Открыть письмо") }
            }

            if (opened) {
                Text(letter.text, color = Color(0xFFE8F2FF), style = MaterialTheme.typography.bodyMedium)
            }
        }
    }
}

private fun formatDateTime(millis: Long?): String {
    if (millis == null) return "-"
    return Instant.ofEpochMilli(millis)
        .atZone(ZoneId.systemDefault())
        .toLocalDateTime()
        .format(meDateFormatter)
}

private fun formatDate(millis: Long): String {
    return Instant.ofEpochMilli(millis)
        .atZone(ZoneId.systemDefault())
        .toLocalDate()
        .format(DateTimeFormatter.ofPattern("dd.MM.yyyy"))
}

private fun millisToLocalDate(millis: Long): LocalDate {
    return Instant.ofEpochMilli(millis)
        .atZone(ZoneId.systemDefault())
        .toLocalDate()
}

private fun formatRemaining(ms: Long): String {
    val safe = max(ms, 0L)
    val totalMinutes = safe / 60_000L
    val days = totalMinutes / (60L * 24L)
    val hours = (totalMinutes % (60L * 24L)) / 60L
    val minutes = totalMinutes % 60L
    return "${days}д ${hours}ч ${minutes}м"
}

private fun meVisionUnlockAtMillis(updatedAtMillis: Long): Long {
    return Instant.ofEpochMilli(updatedAtMillis)
        .atZone(ZoneId.systemDefault())
        .plusMonths(ME_VISION_LOCK_MONTHS)
        .toInstant()
        .toEpochMilli()
}
