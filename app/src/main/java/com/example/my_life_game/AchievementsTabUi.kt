package com.example.my_life_game

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.my_life_game.data.AchievementEntity
import com.example.my_life_game.data.HabitEntity
import java.io.File
import java.io.FileOutputStream
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter

private const val TRACKING_MODE_MANUAL = "MANUAL"
private const val TRACKING_MODE_HABIT = "HABIT"
private const val TRACKING_MODE_SAVINGS = "SAVINGS"

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AchievementsScreen(state: UiState, vm: LifeGameViewModel) {
    val context = LocalContext.current
    var showAddForm by rememberSaveable { mutableStateOf(false) }
    var selectedAchievementId by rememberSaveable { mutableStateOf<Long?>(null) }

    var title by rememberSaveable { mutableStateOf("") }
    var description by rememberSaveable { mutableStateOf("") }
    var iconUri by rememberSaveable { mutableStateOf("") }
    var frameStyle by rememberSaveable { mutableStateOf(LifeGameViewModel.ACHIEVEMENT_FRAME_BRONZE) }
    var trackingMode by rememberSaveable { mutableStateOf(TRACKING_MODE_MANUAL) }
    var selectedHabitId by rememberSaveable { mutableStateOf<Long?>(null) }
    var targetDaysText by rememberSaveable { mutableStateOf("100") }
    var targetSavingsText by rememberSaveable { mutableStateOf("100000") }
    var habitMenuExpanded by rememberSaveable { mutableStateOf(false) }
    var pendingCropBitmap by remember { mutableStateOf<Bitmap?>(null) }

    val pickIconLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri: Uri? ->
        if (uri != null) {
            pendingCropBitmap = loadRawBitmap(context, uri)
        }
    }

    val habitOptions = remember(state.habits) { state.habits.sortedBy { it.title.lowercase() } }
    val selectedHabitTitle = habitOptions.firstOrNull { it.id == selectedHabitId }?.title ?: "Выбери привычку"
    val parsedTargetDays = targetDaysText.toIntOrNull()?.coerceAtLeast(1)
    val parsedTargetSavings = parsePositiveAmount(targetSavingsText)
    val canSave = title.trim().isNotBlank() && when (trackingMode) {
        TRACKING_MODE_HABIT -> selectedHabitId != null && parsedTargetDays != null
        TRACKING_MODE_SAVINGS -> parsedTargetSavings != null
        else -> true
    }
    val doneDaysByHabit = remember(state.habitLogs) {
        state.habitLogs
            .groupBy { it.habitId }
            .mapValues { (_, rows) -> rows.map { it.doneDate }.distinct().size }
    }
    val sortedAchievements = remember(state.achievements) {
        state.achievements.sortedWith(
            compareBy<AchievementEntity> { it.achievedAtMillis == null }
                .thenByDescending { it.achievedAtMillis ?: 0L }
                .thenByDescending { it.createdAtMillis }
        )
    }

    Column(verticalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxSize()) {
        Card(colors = CardDefaults.cardColors(containerColor = Color(0xFF1A1A1A))) {
            Column(Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(onClick = { showAddForm = !showAddForm }, modifier = Modifier.fillMaxWidth()) {
                    Text(if (showAddForm) "Скрыть форму достижения" else "Добавить достижение")
                }
                if (showAddForm) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 420.dp)
                            .verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedTextField(
                            value = title,
                            onValueChange = { title = it },
                            label = { Text("Название") },
                            modifier = Modifier.fillMaxWidth()
                        )
                        OutlinedTextField(
                            value = description,
                            onValueChange = { description = it },
                            label = { Text("Описание") },
                            modifier = Modifier.fillMaxWidth()
                        )
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            AchievementIcon(
                                iconUri = iconUri,
                                frameStyle = frameStyle,
                                achieved = true,
                                sizeDp = 64,
                                fallbackText = "🏆"
                            )
                            Button(onClick = { pickIconLauncher.launch(arrayOf("image/*")) }) {
                                Text("Выбрать иконку с телефона")
                            }
                        }
                        FrameStyleRow(frameStyle = frameStyle, onSelect = { frameStyle = it })
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(
                                onClick = { trackingMode = TRACKING_MODE_MANUAL; selectedHabitId = null },
                                modifier = Modifier.weight(1f)
                            ) {
                                Text(if (trackingMode == TRACKING_MODE_MANUAL) "Ручное: вкл" else "Ручное")
                            }
                            Button(
                                onClick = {
                                    trackingMode = TRACKING_MODE_HABIT
                                    if (selectedHabitId == null) selectedHabitId = habitOptions.firstOrNull()?.id
                                },
                                modifier = Modifier.weight(1f)
                            ) {
                                Text(if (trackingMode == TRACKING_MODE_HABIT) "По привычке: вкл" else "По привычке")
                            }
                            Button(
                                onClick = {
                                    trackingMode = TRACKING_MODE_SAVINGS
                                    selectedHabitId = null
                                },
                                modifier = Modifier.weight(1f)
                            ) {
                                Text(if (trackingMode == TRACKING_MODE_SAVINGS) "По накоплениям: вкл" else "По накоплениям")
                            }
                        }
                        if (trackingMode == TRACKING_MODE_HABIT) {
                            ExposedDropdownMenuBox(
                                expanded = habitMenuExpanded,
                                onExpandedChange = { habitMenuExpanded = !habitMenuExpanded }
                            ) {
                                OutlinedTextField(
                                    value = selectedHabitTitle,
                                    onValueChange = {},
                                    readOnly = true,
                                    label = { Text("Привычка") },
                                    trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = habitMenuExpanded) },
                                    modifier = Modifier.menuAnchor().fillMaxWidth()
                                )
                                ExposedDropdownMenu(
                                    expanded = habitMenuExpanded,
                                    onDismissRequest = { habitMenuExpanded = false },
                                    modifier = Modifier.heightIn(max = 280.dp)
                                ) {
                                    habitOptions.forEach { habit ->
                                        DropdownMenuItem(
                                            text = { Text(habit.title) },
                                            onClick = {
                                                selectedHabitId = habit.id
                                                habitMenuExpanded = false
                                            }
                                        )
                                    }
                                }
                            }
                            OutlinedTextField(
                                value = targetDaysText,
                                onValueChange = { targetDaysText = it.filter(Char::isDigit) },
                                label = { Text("Цель в днях (например 100)") },
                                modifier = Modifier.fillMaxWidth()
                            )
                        } else if (trackingMode == TRACKING_MODE_SAVINGS) {
                            OutlinedTextField(
                                value = targetSavingsText,
                                onValueChange = { targetSavingsText = it.filter { ch -> ch.isDigit() || ch == '.' || ch == ',' } },
                                label = { Text("Цель по накоплениям (₽)") },
                                modifier = Modifier.fillMaxWidth()
                            )
                            Text("Сейчас накоплено: %.2f ₽".format(state.totalSavings), color = Color(0xFF9BE7B1))
                        }
                        Button(
                            enabled = canSave,
                            onClick = {
                                vm.addAchievement(
                                    title = title,
                                    description = description,
                                    iconUri = iconUri,
                                    frameStyle = frameStyle,
                                    trackedHabitId = if (trackingMode == TRACKING_MODE_HABIT) selectedHabitId else null,
                                    targetDays = if (trackingMode == TRACKING_MODE_HABIT) parsedTargetDays ?: 0 else 0,
                                    trackedSavingsTarget = if (trackingMode == TRACKING_MODE_SAVINGS) parsedTargetSavings ?: 0.0 else 0.0
                                )
                                title = ""
                                description = ""
                                iconUri = ""
                                frameStyle = LifeGameViewModel.ACHIEVEMENT_FRAME_BRONZE
                                trackingMode = TRACKING_MODE_MANUAL
                                selectedHabitId = null
                                targetDaysText = "100"
                                targetSavingsText = "100000"
                                showAddForm = false
                            },
                            modifier = Modifier.fillMaxWidth()
                        ) { Text("Сохранить") }
                    }
                }
            }
        }

        if (sortedAchievements.isEmpty()) {
            Card(colors = CardDefaults.cardColors(containerColor = Color(0xFF1A1A1A)), modifier = Modifier.fillMaxWidth()) {
                Text("Достижений пока нет", color = Color(0xFFBDBDBD), modifier = Modifier.padding(10.dp))
            }
        } else {
            LazyVerticalGrid(
                columns = GridCells.Fixed(3),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxSize()
            ) {
                items(sortedAchievements, key = { "achievement_grid_${it.id}" }) { achievement ->
                    AchievementGridCard(
                        achievement = achievement,
                        doneDaysByHabit = doneDaysByHabit,
                        totalSavings = state.totalSavings,
                        appUsageDays = state.appUsageDays,
                        onClick = { selectedAchievementId = achievement.id }
                    )
                }
            }
        }
    }

    val selectedAchievement = state.achievements.firstOrNull { it.id == selectedAchievementId }
    if (selectedAchievement != null) {
        AchievementDetailsDialog(
            achievement = selectedAchievement,
            habits = state.habits,
            doneDaysByHabit = doneDaysByHabit,
            totalSavings = state.totalSavings,
            onDismiss = { selectedAchievementId = null },
            onSave = { vm.saveAchievement(it); selectedAchievementId = null },
            onDelete = { vm.deleteAchievement(selectedAchievement.id); selectedAchievementId = null },
            onToggleManual = { achieved -> vm.toggleManualAchievement(selectedAchievement.id, achieved) }
        )
    }

    pendingCropBitmap?.let { rawBitmap ->
        IconCropDialog(
            sourceBitmap = rawBitmap,
            onCancel = { pendingCropBitmap = null },
            onApply = { cropped ->
                iconUri = saveAchievementIcon(context, cropped)
                pendingCropBitmap = null
            }
        )
    }
}

@Composable
private fun AchievementGridCard(
    achievement: AchievementEntity,
    doneDaysByHabit: Map<Long, Int>,
    totalSavings: Double,
    appUsageDays: Int,
    onClick: () -> Unit
) {
    val isAchieved = achievement.achievedAtMillis != null
    val habitProgress = achievement.trackedHabitId?.let { doneDaysByHabit[it] ?: 0 }
    val targetDays = achievement.targetDays.coerceAtLeast(0)
    val appUsageTargetDays = if (targetDays > 0) {
        targetDays
    } else {
        achievement.title
            .takeIf { it.contains("дней с приложением", ignoreCase = true) }
            ?.substringBefore(' ')
            ?.toIntOrNull()
            ?.coerceAtLeast(0)
            ?: 0
    }
    val savingsTarget = achievement.trackedSavingsTarget.coerceAtLeast(0.0)
    val hasSavingsTracking = achievement.trackedHabitId == null && savingsTarget > 0.0
    val hasAppUsageTracking = achievement.trackedHabitId == null && savingsTarget <= 0.0 && appUsageTargetDays > 0
    val progressFraction = when {
        isAchieved -> null
        habitProgress != null && targetDays > 0 -> (habitProgress.toFloat() / targetDays.toFloat()).coerceIn(0f, 1f)
        hasSavingsTracking && savingsTarget > 0.0 -> (totalSavings / savingsTarget).toFloat().coerceIn(0f, 1f)
        hasAppUsageTracking -> (appUsageDays.toFloat() / appUsageTargetDays.toFloat()).coerceIn(0f, 1f)
        else -> null
    }
    Card(
        colors = CardDefaults.cardColors(containerColor = if (isAchieved) Color(0xFF163125) else Color(0xFF1A1A1A)),
        modifier = Modifier
            .fillMaxWidth()
            .aspectRatio(0.85f)
            .clickable(onClick = onClick)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            AchievementIcon(
                iconUri = achievement.iconUri,
                frameStyle = achievement.frameStyle,
                achieved = isAchieved,
                sizeDp = 60,
                progressFraction = progressFraction,
                fallbackText = achievement.iconEmoji.ifBlank { "🏆" }
            )
            Text(
                text = achievement.title,
                color = if (isAchieved) Color.White else Color(0xFF9E9E9E),
                fontWeight = FontWeight.SemiBold,
                textAlign = TextAlign.Center,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier
                    .padding(top = 8.dp)
                    .fillMaxWidth()
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AchievementDetailsDialog(
    achievement: AchievementEntity,
    habits: List<HabitEntity>,
    doneDaysByHabit: Map<Long, Int>,
    totalSavings: Double,
    onDismiss: () -> Unit,
    onSave: (AchievementEntity) -> Unit,
    onDelete: () -> Unit,
    onToggleManual: (Boolean) -> Unit
) {
    val context = LocalContext.current
    var title by rememberSaveable(achievement.id) { mutableStateOf(achievement.title) }
    var description by rememberSaveable(achievement.id) { mutableStateOf(achievement.description) }
    var iconUri by rememberSaveable(achievement.id) { mutableStateOf(achievement.iconUri) }
    var frameStyle by rememberSaveable(achievement.id) { mutableStateOf(achievement.frameStyle) }
    var trackedHabitId by rememberSaveable(achievement.id) { mutableStateOf(achievement.trackedHabitId) }
    var trackingMode by rememberSaveable(achievement.id) {
        mutableStateOf(
            when {
                achievement.trackedHabitId != null -> TRACKING_MODE_HABIT
                achievement.trackedSavingsTarget > 0.0 -> TRACKING_MODE_SAVINGS
                else -> TRACKING_MODE_MANUAL
            }
        )
    }
    var targetDaysText by rememberSaveable(achievement.id) {
        mutableStateOf(if (achievement.targetDays > 0) achievement.targetDays.toString() else "100")
    }
    var targetSavingsText by rememberSaveable(achievement.id) {
        mutableStateOf(if (achievement.trackedSavingsTarget > 0.0) achievement.trackedSavingsTarget.toString() else "100000")
    }
    var habitMenuExpanded by rememberSaveable(achievement.id) { mutableStateOf(false) }
    var pendingCropBitmap by remember(achievement.id) { mutableStateOf<Bitmap?>(null) }

    val pickIconLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri: Uri? ->
        if (uri != null) {
            pendingCropBitmap = loadRawBitmap(context, uri)
        }
    }

    val sortedHabits = remember(habits) { habits.sortedBy { it.title.lowercase() } }
    val selectedHabitTitle = sortedHabits.firstOrNull { it.id == trackedHabitId }?.title ?: "Без автотрекинга"
    val parsedTargetDays = targetDaysText.toIntOrNull()?.coerceAtLeast(1)
    val parsedTargetSavings = parsePositiveAmount(targetSavingsText)
    val isAuto = trackingMode != TRACKING_MODE_MANUAL
    val isAchieved = achievement.achievedAtMillis != null
    val progress = trackedHabitId?.let { doneDaysByHabit[it] ?: 0 } ?: 0
    val targetDays = parsedTargetDays ?: 0
    val remainingDays = (targetDays - progress).coerceAtLeast(0)
    val savingsTarget = parsedTargetSavings ?: 0.0
    val remainingSavings = (savingsTarget - totalSavings).coerceAtLeast(0.0)
    val iconProgressFraction = when {
        isAchieved -> null
        trackingMode == TRACKING_MODE_HABIT && targetDays > 0 -> (progress.toFloat() / targetDays.toFloat()).coerceIn(0f, 1f)
        trackingMode == TRACKING_MODE_SAVINGS && savingsTarget > 0.0 -> (totalSavings / savingsTarget).toFloat().coerceIn(0f, 1f)
        else -> null
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Достижение") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    AchievementIcon(
                        iconUri = iconUri,
                        frameStyle = frameStyle,
                        achieved = true,
                        sizeDp = 70,
                        progressFraction = iconProgressFraction,
                        fallbackText = "🏆"
                    )
                    Button(onClick = { pickIconLauncher.launch(arrayOf("image/*")) }) { Text("Сменить иконку") }
                }
                FrameStyleRow(frameStyle = frameStyle, onSelect = { frameStyle = it })
                OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Название") }, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = description, onValueChange = { description = it }, label = { Text("Описание") }, modifier = Modifier.fillMaxWidth())

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = {
                            trackingMode = TRACKING_MODE_MANUAL
                            trackedHabitId = null
                        },
                        modifier = Modifier.weight(1f)
                    ) { Text(if (!isAuto) "Ручное: вкл" else "Ручное") }
                    Button(
                        onClick = {
                            trackingMode = TRACKING_MODE_HABIT
                            if (trackedHabitId == null) trackedHabitId = sortedHabits.firstOrNull()?.id
                        },
                        modifier = Modifier.weight(1f)
                    ) {
                        Text(if (trackingMode == TRACKING_MODE_HABIT) "По привычке: вкл" else "По привычке")
                    }
                    Button(
                        onClick = {
                            trackingMode = TRACKING_MODE_SAVINGS
                            trackedHabitId = null
                        },
                        modifier = Modifier.weight(1f)
                    ) {
                        Text(if (trackingMode == TRACKING_MODE_SAVINGS) "По накоплениям: вкл" else "По накоплениям")
                    }
                }

                if (trackingMode == TRACKING_MODE_HABIT) {
                    ExposedDropdownMenuBox(
                        expanded = habitMenuExpanded,
                        onExpandedChange = { habitMenuExpanded = !habitMenuExpanded }
                    ) {
                        OutlinedTextField(
                            value = selectedHabitTitle,
                            onValueChange = {},
                            readOnly = true,
                            label = { Text("Привычка") },
                            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = habitMenuExpanded) },
                            modifier = Modifier.menuAnchor().fillMaxWidth()
                        )
                        ExposedDropdownMenu(
                            expanded = habitMenuExpanded,
                            onDismissRequest = { habitMenuExpanded = false },
                            modifier = Modifier.heightIn(max = 280.dp)
                        ) {
                            sortedHabits.forEach { habit ->
                                DropdownMenuItem(
                                    text = { Text(habit.title) },
                                    onClick = {
                                        trackedHabitId = habit.id
                                        habitMenuExpanded = false
                                    }
                                )
                            }
                        }
                    }
                    OutlinedTextField(
                        value = targetDaysText,
                        onValueChange = { targetDaysText = it.filter(Char::isDigit) },
                        label = { Text("Цель в днях") },
                        modifier = Modifier.fillMaxWidth()
                    )
                    Text("Выполнено: $progress дн.", color = Color(0xFFB9D8FF))
                    Text(
                        "Осталось: $remainingDays дн. из $targetDays",
                        color = if (remainingDays == 0) Color(0xFF9BE7B1) else Color(0xFFBDBDBD)
                    )
                } else if (trackingMode == TRACKING_MODE_SAVINGS) {
                    OutlinedTextField(
                        value = targetSavingsText,
                        onValueChange = { targetSavingsText = it.filter { ch -> ch.isDigit() || ch == '.' || ch == ',' } },
                        label = { Text("Цель по накоплениям (₽)") },
                        modifier = Modifier.fillMaxWidth()
                    )
                    Text("Накоплено: %.2f ₽".format(totalSavings), color = Color(0xFFB9D8FF))
                    Text(
                        "Осталось: %.2f ₽ из %.2f ₽".format(remainingSavings, savingsTarget),
                        color = if (remainingSavings == 0.0) Color(0xFF9BE7B1) else Color(0xFFBDBDBD)
                    )
                } else {
                    Button(onClick = { onToggleManual(!isAchieved) }, modifier = Modifier.fillMaxWidth()) {
                        Text(if (isAchieved) "Снять получение" else "Отметить полученным")
                    }
                }

                Text(
                    if (isAchieved) "Получено: ${formatAchievementDate(achievement.achievedAtMillis)}" else "Статус: в процессе",
                    color = if (isAchieved) Color(0xFF9BE7B1) else Color(0xFFBDBDBD)
                )
            }
        },
        confirmButton = {
            Button(
                enabled = title.trim().isNotBlank() && when (trackingMode) {
                    TRACKING_MODE_HABIT -> trackedHabitId != null && parsedTargetDays != null
                    TRACKING_MODE_SAVINGS -> parsedTargetSavings != null
                    else -> true
                },
                onClick = {
                    onSave(
                        achievement.copy(
                            title = title.trim(),
                            description = description.trim(),
                            iconUri = iconUri,
                            frameStyle = frameStyle,
                            trackedHabitId = if (trackingMode == TRACKING_MODE_HABIT) trackedHabitId else null,
                            targetDays = if (trackingMode == TRACKING_MODE_HABIT) parsedTargetDays ?: 1 else 0,
                            trackedSavingsTarget = if (trackingMode == TRACKING_MODE_SAVINGS) parsedTargetSavings ?: 0.0 else 0.0
                        )
                    )
                }
            ) { Text("Сохранить") }
        },
        dismissButton = {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                TextButton(onClick = onDelete) {
                    Icon(Icons.Default.Delete, contentDescription = "delete achievement", tint = Color(0xFFE04B4B))
                    Text("Удалить", color = Color(0xFFE04B4B), modifier = Modifier.padding(start = 4.dp))
                }
                TextButton(onClick = onDismiss) { Text("Закрыть") }
            }
        }
    )

    pendingCropBitmap?.let { rawBitmap ->
        IconCropDialog(
            sourceBitmap = rawBitmap,
            onCancel = { pendingCropBitmap = null },
            onApply = { cropped ->
                iconUri = saveAchievementIcon(context, cropped)
                pendingCropBitmap = null
            }
        )
    }
}

@Composable
private fun IconCropDialog(
    sourceBitmap: Bitmap,
    onCancel: () -> Unit,
    onApply: (Bitmap) -> Unit
) {
    var zoom by rememberSaveable { mutableStateOf(1.2f) }
    var offsetX by rememberSaveable { mutableStateOf(0f) }
    var offsetY by rememberSaveable { mutableStateOf(0f) }
    val preview = remember(sourceBitmap) { sourceBitmap.asImageBitmap() }

    AlertDialog(
        onDismissRequest = onCancel,
        title = { Text("Кадрирование иконки") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .aspectRatio(1f)
                        .clip(RoundedCornerShape(12.dp))
                        .background(Color(0xFF111111)),
                    contentAlignment = Alignment.Center
                ) {
                    Image(
                        bitmap = preview,
                        contentDescription = "crop preview",
                        modifier = Modifier
                            .fillMaxSize()
                            .graphicsLayer(
                                scaleX = zoom,
                                scaleY = zoom,
                                translationX = offsetX * 150f,
                                translationY = offsetY * 150f
                            ),
                        contentScale = ContentScale.Crop
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(18.dp)
                            .clip(CircleShape)
                            .border(2.dp, Color.White, CircleShape)
                    )
                }
                Text("Масштаб", color = Color(0xFFD0D0D0))
                Slider(value = zoom, onValueChange = { zoom = it }, valueRange = 1f..3f)
                Text("Смещение по X", color = Color(0xFFD0D0D0))
                Slider(value = offsetX, onValueChange = { offsetX = it }, valueRange = -1f..1f)
                Text("Смещение по Y", color = Color(0xFFD0D0D0))
                Slider(value = offsetY, onValueChange = { offsetY = it }, valueRange = -1f..1f)
            }
        },
        confirmButton = {
            Button(onClick = { onApply(cropIconBitmap(sourceBitmap, zoom, offsetX, offsetY)) }) {
                Text("Применить")
            }
        },
        dismissButton = { TextButton(onClick = onCancel) { Text("Отмена") } }
    )
}

@Composable
private fun FrameStyleRow(frameStyle: String, onSelect: (String) -> Unit) {
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        FrameStyleChip("Бронза", LifeGameViewModel.ACHIEVEMENT_FRAME_BRONZE, frameStyle, onSelect)
        FrameStyleChip("Серебро", LifeGameViewModel.ACHIEVEMENT_FRAME_SILVER, frameStyle, onSelect)
        FrameStyleChip("Золото", LifeGameViewModel.ACHIEVEMENT_FRAME_GOLD, frameStyle, onSelect)
    }
}

@Composable
private fun FrameStyleChip(title: String, value: String, current: String, onSelect: (String) -> Unit) {
    val active = current == value
    Button(
        onClick = { onSelect(value) },
        modifier = Modifier.height(38.dp),
        colors = ButtonDefaults.buttonColors(containerColor = if (active) Color(0xFF2F4A3A) else Color(0xFF2A2A2A))
    ) {
        Text(title)
    }
}

@Composable
private fun AchievementIcon(
    iconUri: String,
    frameStyle: String,
    achieved: Boolean,
    sizeDp: Int,
    progressFraction: Float? = null,
    fallbackText: String
) {
    val context = LocalContext.current
    val density = LocalDensity.current
    val image = remember(iconUri) { loadAchievementBitmap(context, iconUri) }
    val borderColor = when (frameStyle) {
        LifeGameViewModel.ACHIEVEMENT_FRAME_SILVER -> Color(0xFFC0C0C0)
        LifeGameViewModel.ACHIEVEMENT_FRAME_GOLD -> Color(0xFFFFD54F)
        else -> Color(0xFFB87333)
    }
    val ringProgress = progressFraction?.coerceIn(0f, 1f)
    val ringTrackColor = Color(0xFF3A3A3A)
    val ringColor = if (achieved || ringProgress == 1f) Color(0xFF4CD964) else Color(0xFFFFB74D)
    val ringThicknessDp = 5.dp

    Box(
        modifier = Modifier
            .size(sizeDp.dp)
            .background(Color.Transparent),
        contentAlignment = Alignment.Center
    ) {
        if (ringProgress != null) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val strokeWidth = with(density) { ringThicknessDp.toPx() }
                drawArc(
                    color = ringTrackColor,
                    startAngle = -90f,
                    sweepAngle = 360f,
                    useCenter = false,
                    style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
                )
                drawArc(
                    color = ringColor,
                    startAngle = -90f,
                    sweepAngle = 360f * ringProgress,
                    useCenter = false,
                    style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
                )
            }
        }

        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(ringThicknessDp + 1.dp)
                .clip(CircleShape)
                .border(3.dp, borderColor, CircleShape)
                .background(Color(0xFF222222)),
            contentAlignment = Alignment.Center
        ) {
        if (image != null) {
            val grayscaleFilter = if (!achieved) {
                ColorFilter.colorMatrix(ColorMatrix().apply { setToSaturation(0f) })
            } else {
                null
            }
            Image(
                bitmap = image,
                contentDescription = "achievement icon",
                modifier = Modifier.fillMaxSize(),
                contentScale = ContentScale.Crop,
                colorFilter = grayscaleFilter
            )
        } else {
            Text(fallbackText, color = if (achieved) Color.White else Color(0xFF9E9E9E))
        }
        }
    }
}

private fun loadAchievementBitmap(context: Context, iconUri: String): ImageBitmap? {
    if (iconUri.isBlank()) return null
    return runCatching {
        val uri = Uri.parse(iconUri)
        val bitmap = when (uri.scheme) {
            "file" -> BitmapFactory.decodeFile(uri.path)
            else -> context.contentResolver.openInputStream(uri)?.use { stream -> BitmapFactory.decodeStream(stream) }
        }
        bitmap?.asImageBitmap()
    }.getOrNull()
}

private fun loadRawBitmap(context: Context, uri: Uri): Bitmap? {
    return runCatching {
        context.contentResolver.openInputStream(uri)?.use { input ->
            BitmapFactory.decodeStream(input)
        }
    }.getOrNull()
}

private fun cropIconBitmap(source: Bitmap, zoom: Float, offsetX: Float, offsetY: Float): Bitmap {
    val safeZoom = zoom.coerceIn(1f, 3f)
    val minSide = minOf(source.width, source.height).toFloat()
    val cropSize = (minSide / safeZoom).toInt().coerceAtLeast(32)
    val maxLeft = (source.width - cropSize).coerceAtLeast(0)
    val maxTop = (source.height - cropSize).coerceAtLeast(0)
    val left = ((maxLeft / 2f) + (offsetX.coerceIn(-1f, 1f) * maxLeft / 2f)).toInt().coerceIn(0, maxLeft)
    val top = ((maxTop / 2f) + (offsetY.coerceIn(-1f, 1f) * maxTop / 2f)).toInt().coerceIn(0, maxTop)
    val cropped = Bitmap.createBitmap(source, left, top, cropSize, cropSize)
    return Bitmap.createScaledBitmap(cropped, 512, 512, true)
}

private fun saveAchievementIcon(context: Context, bitmap: Bitmap): String {
    val dir = File(context.filesDir, "achievement_icons")
    if (!dir.exists()) dir.mkdirs()
    val file = File(dir, "ach_${System.currentTimeMillis()}.png")
    FileOutputStream(file).use { out ->
        bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
    }
    return Uri.fromFile(file).toString()
}

private fun formatAchievementDate(millis: Long?): String {
    if (millis == null) return ""
    return runCatching {
        Instant.ofEpochMilli(millis)
            .atZone(ZoneId.systemDefault())
            .toLocalDate()
            .format(DateTimeFormatter.ofPattern("dd.MM.yyyy"))
    }.getOrDefault("")
}

private fun parsePositiveAmount(raw: String): Double? {
    val normalized = raw.replace(',', '.')
    return normalized.toDoubleOrNull()?.takeIf { it > 0.0 }
}

