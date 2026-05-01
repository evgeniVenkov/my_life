package com.example.my_life_game

import android.Manifest
import android.net.Uri
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Savings
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Task
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.my_life_game.data.DebtEntity
import com.example.my_life_game.data.ExpenseRowEntity
import com.example.my_life_game.data.GoalEntity
import com.example.my_life_game.data.IncomeRowEntity
import com.example.my_life_game.data.MainRowEntity
import com.example.my_life_game.data.MonthEntity
import com.example.my_life_game.data.MonthlyPaymentEntity
import com.example.my_life_game.data.PlannerRowEntity
import com.example.my_life_game.data.TodoTaskEntity
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.YearMonth
import java.util.Locale
import kotlin.math.min

enum class BottomTab(val title: String) {
    HOME("Основное"),
    FINANCE("Финансы"),
    TASKS("Задачи"),
    TIME("Время"),
    WIM_HOF("Вим Хоф"),
    ACHIEVEMENTS("Достижения"),
    GOALS("Мечты и цели"),
    ME("Я"),
    AI_ADVICE("Советы AI"),
    TOOLS("Сервис")
}

private enum class FinanceSubScreen {
    MAIN,
    HISTORY,
    HISTORY_EDIT,
    CATEGORIES,
    DEBTS,
    CALENDAR,
    ANALYTICS,
    ANALYTICS_CATEGORIES,
    PROJECTS
}

private enum class FinanceAddPanel {
    NONE,
    INCOME,
    EXPENSE
}

private enum class AnalyticsPeriod(val title: String, val months: Int?) {
    LAST_3("3 месяца", 3),
    LAST_6("6 месяцев", 6),
    LAST_12("12 месяцев", 12),
    ALL("Все время", null)
}

private val categoryTypeOptions = listOf(
    LifeGameViewModel.CATEGORY_INCOME,
    LifeGameViewModel.CATEGORY_EXPENSE,
    LifeGameViewModel.CATEGORY_BOTH,
    LifeGameViewModel.CATEGORY_DEBT,
    LifeGameViewModel.CATEGORY_CREDIT,
    LifeGameViewModel.CATEGORY_SAVINGS
)

private fun categoryTypeLabel(type: String): String = when (type) {
    LifeGameViewModel.CATEGORY_INCOME -> "Доход"
    LifeGameViewModel.CATEGORY_EXPENSE -> "Расход"
    LifeGameViewModel.CATEGORY_BOTH -> "Доход и расход"
    LifeGameViewModel.CATEGORY_DEBT -> "Долг"
    LifeGameViewModel.CATEGORY_CREDIT -> "Кредит"
    LifeGameViewModel.CATEGORY_SAVINGS -> "Накопления"
    else -> "Доход и расход"
}

private fun sortCategoriesByUsage(
    categories: List<String>,
    usageByCategory: Map<String, Int>
): List<String> {
    return categories
        .map { it.trim() }
        .filter { it.isNotBlank() }
        .distinct()
        .sortedWith(
            compareByDescending<String> { usageByCategory[it.lowercase(Locale.ROOT)] ?: 0 }
                .thenBy { it.lowercase(Locale.ROOT) }
        )
}

@Composable
fun LifeGameTheme(content: @Composable () -> Unit) {
    val colors = darkColorScheme(
        primary = Color(0xFF6BEAA9),
        onPrimary = Color(0xFF071A13),
        secondary = Color(0xFF7EC9FF),
        onSecondary = Color(0xFF0A1721),
        background = Color(0xFF0B1015),
        onBackground = Color(0xFFF2F2F2),
        surface = Color(0xFF131A22),
        onSurface = Color(0xFFF2F2F2),
        surfaceVariant = Color(0xFF1E2834),
        onSurfaceVariant = Color(0xFFC2D3E8),
        error = Color(0xFFE04B4B),
        onError = Color.White
    )
    MaterialTheme(colorScheme = colors, content = content)
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LifeGameApp(viewModel: LifeGameViewModel) {
    val state by viewModel.uiState.collectAsState()
    var tab by rememberSaveable { mutableStateOf(BottomTab.HOME) }
    var financeSubScreen by rememberSaveable { mutableStateOf(FinanceSubScreen.MAIN) }
    var editingIncomeId by rememberSaveable { mutableStateOf<Long?>(null) }
    var editingExpenseId by rememberSaveable { mutableStateOf<Long?>(null) }
    val host = remember { SnackbarHostState() }
    val ctx = androidx.compose.ui.platform.LocalContext.current

    val importLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri: Uri? ->
        if (uri != null) viewModel.importExcel(ctx, uri)
    }
    val exportLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet")
    ) { uri: Uri? -> if (uri != null) viewModel.exportExcel(ctx, uri) }
    val importBackupLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri: Uri? ->
        if (uri != null) viewModel.importDatabaseBackup(ctx, uri)
    }
    val exportBackupLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/zip")
    ) { uri: Uri? -> if (uri != null) viewModel.exportDatabaseBackup(ctx, uri) }
    val permissionLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {}

    LaunchedEffect(state.message) {
        if (state.message.isNotBlank()) {
            host.showSnackbar(state.message)
            viewModel.clearMessage()
        }
    }
    LaunchedEffect(tab) {
        if (tab != BottomTab.FINANCE) {
            financeSubScreen = FinanceSubScreen.MAIN
            editingIncomeId = null
            editingExpenseId = null
        }
    }
    LaunchedEffect(Unit) {
        viewModel.ensureDailyTimePrompt()
    }

    Scaffold(
        snackbarHost = { SnackbarHost(host) },
        containerColor = Color(0xFF0B1015),
        bottomBar = { BottomMenu(tab) { tab = it } }
    ) { p ->
        Column(
            Modifier
                .padding(p)
                .fillMaxSize()
                .background(
                    brush = Brush.verticalGradient(
                        listOf(
                            Color(0xFF0B1015),
                            Color(0xFF0F1620),
                            Color(0xFF0A1219)
                        )
                    )
                )
                .padding(12.dp)
        ) {
            when (tab) {
                BottomTab.HOME -> TabScreenShell("Основное", "Твой быстрый обзор месяца") {
                    MainScreen(state, viewModel)
                }
                BottomTab.FINANCE -> TabScreenShell("Финансы", financeScreenSubtitle(financeSubScreen)) {
                    when (financeSubScreen) {
                        FinanceSubScreen.MAIN -> FinanceScreen(
                            state = state,
                            vm = viewModel,
                            onOpenHistory = { financeSubScreen = FinanceSubScreen.HISTORY },
                            onOpenCategories = { financeSubScreen = FinanceSubScreen.CATEGORIES },
                            onOpenDebts = { financeSubScreen = FinanceSubScreen.DEBTS },
                            onOpenCalendar = { financeSubScreen = FinanceSubScreen.CALENDAR },
                            onOpenAnalytics = { financeSubScreen = FinanceSubScreen.ANALYTICS },
                            onOpenProjects = { financeSubScreen = FinanceSubScreen.PROJECTS }
                        )
                        FinanceSubScreen.HISTORY -> FinanceHistoryScreen(
                            state = state,
                            vm = viewModel,
                            onBackToFinance = { financeSubScreen = FinanceSubScreen.MAIN },
                            onOpenIncomeEdit = { incomeId ->
                                editingIncomeId = incomeId
                                editingExpenseId = null
                                financeSubScreen = FinanceSubScreen.HISTORY_EDIT
                            },
                            onOpenExpenseEdit = { expenseId ->
                                editingExpenseId = expenseId
                                editingIncomeId = null
                                financeSubScreen = FinanceSubScreen.HISTORY_EDIT
                            }
                        )
                        FinanceSubScreen.HISTORY_EDIT -> FinanceHistoryEditScreen(
                            state = state,
                            vm = viewModel,
                            incomeId = editingIncomeId,
                            expenseId = editingExpenseId,
                            onBackToHistory = { financeSubScreen = FinanceSubScreen.HISTORY }
                        )
                        FinanceSubScreen.CATEGORIES -> CategoriesScreen(
                            state = state,
                            vm = viewModel,
                            onBackToFinance = { financeSubScreen = FinanceSubScreen.MAIN }
                        )
                        FinanceSubScreen.DEBTS -> DebtsScreen(
                            state = state,
                            vm = viewModel,
                            onBackToFinance = { financeSubScreen = FinanceSubScreen.MAIN }
                        )
                        FinanceSubScreen.CALENDAR -> CalendarScreen(
                            state = state,
                            vm = viewModel,
                            onBackToFinance = { financeSubScreen = FinanceSubScreen.MAIN }
                        )
                        FinanceSubScreen.ANALYTICS -> FinanceAnalyticsScreen(
                            state = state,
                            vm = viewModel,
                            onOpenCategoryTotals = { financeSubScreen = FinanceSubScreen.ANALYTICS_CATEGORIES },
                            onBackToFinance = { financeSubScreen = FinanceSubScreen.MAIN }
                        )
                        FinanceSubScreen.ANALYTICS_CATEGORIES -> FinanceCategoryTotalsScreen(
                            state = state,
                            vm = viewModel,
                            onBackToFinance = { financeSubScreen = FinanceSubScreen.MAIN }
                        )
                        FinanceSubScreen.PROJECTS -> FinanceProjectsScreen(
                            state = state,
                            vm = viewModel,
                            onBackToFinance = { financeSubScreen = FinanceSubScreen.MAIN }
                        )
                    }
                }
                BottomTab.TASKS -> TabScreenShell("Задачи", "План, фокус и ритм дня") {
                    TasksScreen(state, viewModel)
                }
                BottomTab.TIME -> TabScreenShell("Время", "Чем занимаешься и сколько часов уходит") {
                    TimeScreen(state, viewModel)
                }
                BottomTab.WIM_HOF -> TabScreenShell("Вим Хоф", "Дыхание и холод для энергии") {
                    WimHofScreen(state, viewModel)
                }
                BottomTab.ACHIEVEMENTS -> TabScreenShell("Достижения", "Победы, прогресс и личные рекорды") {
                    AchievementsScreen(state, viewModel)
                }
                BottomTab.GOALS -> TabScreenShell("Мечты и цели", "Двигаемся от желания к результату") {
                    GoalsScreen(state, viewModel)
                }
                BottomTab.ME -> TabScreenShell("Я", "Идентичность, будущее и личная история") {
                    MeScreen(state, viewModel)
                }
                BottomTab.AI_ADVICE -> TabScreenShell("Советы AI", "Промпты и ответы по кнопке") {
                    AiAdviceDraftScreen(state, viewModel)
                }
                BottomTab.TOOLS -> TabScreenShell("Сервис", "Импорт, экспорт и доступы") {
                    ToolsScreen(
                        state = state,
                        vm = viewModel,
                        onImport = importLauncher::launch,
                        onExport = exportLauncher::launch,
                        onImportBackup = importBackupLauncher::launch,
                        onExportBackup = exportBackupLauncher::launch,
                        onPermission = permissionLauncher::launch
                    )
                }
            }
        }
    }

    val dailyPrompt = state.dailyTimePrompt
    if (dailyPrompt != null) {
        DailyTimePromptDialog(
            prompt = dailyPrompt,
            onDismiss = { viewModel.dismissDailyTimePrompt() },
            onSubmit = { wakeUpTodayMinute, sleepYesterdayMinute, gapDrafts ->
                viewModel.submitDailyTimePrompt(
                    wakeUpTodayMinute = wakeUpTodayMinute,
                    sleepYesterdayMinute = sleepYesterdayMinute,
                    gapDrafts = gapDrafts
                )
                viewModel.dismissDailyTimePrompt()
            }
        )
    }
}

@Composable
private fun BottomMenu(current: BottomTab, onSelect: (BottomTab) -> Unit) {
    Surface(color = Color(0xFF0E151D)) {
        Row(
            Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 10.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            BottomTab.entries.forEach { tab ->
                val isSelected = tab == current
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = if (isSelected) Color(0xFF173A2A) else Color(0xFF1A2531),
                    border = BorderStroke(
                        width = 1.dp,
                        color = if (isSelected) Color(0xFF6BEAA9) else Color(0xFF2B3A4B)
                    ),
                    modifier = Modifier.clickable { onSelect(tab) }
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = when (tab) {
                                BottomTab.HOME -> Icons.Default.Home
                                BottomTab.FINANCE -> Icons.Default.Savings
                                BottomTab.TASKS -> Icons.Default.Task
                                BottomTab.TIME -> Icons.Default.Schedule
                                BottomTab.WIM_HOF -> Icons.Default.Task
                                BottomTab.ACHIEVEMENTS -> Icons.Default.EmojiEvents
                                BottomTab.GOALS -> Icons.Default.Flag
                                BottomTab.ME -> Icons.Default.Person
                                BottomTab.AI_ADVICE -> Icons.Default.Build
                                BottomTab.TOOLS -> Icons.Default.Build
                            },
                            contentDescription = tab.title,
                            tint = if (isSelected) Color(0xFF8BFFC5) else Color(0xFFC4D7EB),
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            tab.title,
                            color = if (isSelected) Color(0xFFDCFFE9) else Color(0xFFD5E0EC),
                            fontSize = 12.sp
                        )
                    }
                }
            }
        }
    }

}

@Composable
private fun TabScreenShell(
    title: String,
    subtitle: String,
    content: @Composable () -> Unit
) {
    Column(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Card(
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(containerColor = Color.Transparent)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        brush = Brush.horizontalGradient(
                            listOf(Color(0xFF18384E), Color(0xFF214631), Color(0xFF2D2E53))
                        )
                    )
                    .padding(horizontal = 14.dp, vertical = 12.dp)
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = title,
                        color = Color(0xFFF3F9FF),
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = subtitle,
                        color = Color(0xFFC9DDF2),
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            }
        }

        Box(
            modifier = Modifier
                .fillMaxSize()
                .clip(RoundedCornerShape(20.dp))
                .border(1.dp, Color(0xFF233446), RoundedCornerShape(20.dp))
                .background(Color(0xFF10171F))
                .padding(10.dp)
        ) {
            content()
        }
    }
}

private fun financeScreenSubtitle(screen: FinanceSubScreen): String = when (screen) {
    FinanceSubScreen.MAIN -> "Бюджет, категории и быстрые действия"
    FinanceSubScreen.HISTORY -> "История операций по месяцу"
    FinanceSubScreen.HISTORY_EDIT -> "Редактирование записи"
    FinanceSubScreen.CATEGORIES -> "Настройка категорий доходов и расходов"
    FinanceSubScreen.DEBTS -> "Долги, кредиты и обязательства"
    FinanceSubScreen.CALENDAR -> "Календарь регулярных платежей"
    FinanceSubScreen.ANALYTICS -> "Аналитика движения денег"
    FinanceSubScreen.ANALYTICS_CATEGORIES -> "Доходы и расходы по категориям"
    FinanceSubScreen.PROJECTS -> "Доходы и расходы по проектам"
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun MonthSelector(months: List<MonthEntity>, selectedId: String, onSelect: (String) -> Unit) {
    val years = months.mapNotNull { it.id.take(4).toIntOrNull() }.distinct().sortedDescending()
    val selectedMonth = months.firstOrNull { it.id == selectedId }
    var year by remember(selectedId, months.size) {
        mutableStateOf(selectedMonth?.id?.take(4)?.toIntOrNull() ?: years.firstOrNull() ?: LocalDate.now().year)
    }
    val monthsInYear = months.filter { it.id.startsWith(year.toString()) }
    var yearExpanded by remember { mutableStateOf(false) }
    var monthExpanded by remember { mutableStateOf(false) }

    ExposedDropdownMenuBox(expanded = yearExpanded, onExpandedChange = { yearExpanded = it }) {
        OutlinedTextField(
            value = year.toString(),
            onValueChange = {},
            readOnly = true,
            label = { Text("Год") },
            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(yearExpanded) },
            modifier = Modifier.menuAnchor().fillMaxWidth()
        )
        ExposedDropdownMenu(expanded = yearExpanded, onDismissRequest = { yearExpanded = false }) {
            years.forEach { y -> DropdownMenuItem(text = { Text(y.toString()) }, onClick = { year = y; yearExpanded = false }) }
        }
    }

    Spacer(Modifier.height(6.dp))

    ExposedDropdownMenuBox(expanded = monthExpanded, onExpandedChange = { monthExpanded = it }) {
        OutlinedTextField(
            value = selectedMonth?.title.orEmpty(),
            onValueChange = {},
            readOnly = true,
            label = { Text("Месяц") },
            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(monthExpanded) },
            modifier = Modifier.menuAnchor().fillMaxWidth()
        )
        ExposedDropdownMenu(expanded = monthExpanded, onDismissRequest = { monthExpanded = false }) {
            monthsInYear.forEach { m -> DropdownMenuItem(text = { Text(m.title) }, onClick = { onSelect(m.id); monthExpanded = false }) }
        }
    }

    if (selectedMonth?.isClosed == true) {
        Spacer(Modifier.height(6.dp))
        Card(colors = CardDefaults.cardColors(containerColor = Color(0xFF3A2727))) {
            Text(
                text = "Месяц закрыт",
                color = Color(0xFFFFDADA),
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)
            )
        }
    }
}

@Composable
private fun CalendarScreen(state: UiState, vm: LifeGameViewModel, onBackToFinance: () -> Unit) {
    val ym = state.currentMonthId.takeIf { it.isNotBlank() }?.let { runCatching { YearMonth.parse(it) }.getOrNull() } ?: YearMonth.now()
    val categoryOptions = state.categories.map { it.name }.sorted()
    var category by remember(categoryOptions) { mutableStateOf(categoryOptions.firstOrNull().orEmpty()) }
    var amount by remember { mutableStateOf("") }
    var dayOfMonth by remember { mutableStateOf(LocalDate.now().dayOfMonth.toString()) }
    var showAddPaymentForm by rememberSaveable { mutableStateOf(false) }
    val parsedAmount = amount.replace(',', '.').toDoubleOrNull()
    val parsedDay = dayOfMonth.toIntOrNull()
    val canAdd = category.isNotBlank() && parsedAmount != null && parsedDay != null

    val paymentsForMonth = state.monthlyPayments
        .sortedWith(compareBy<MonthlyPaymentEntity> { it.dayOfMonth }.thenBy { paymentCategoryKey(it).lowercase(Locale.getDefault()) })

    val mandatoryPlannedByCategory = remember(paymentsForMonth) {
        paymentsForMonth
            .groupBy { paymentCategoryKey(it).lowercase(Locale.getDefault()) }
            .mapValues { (_, rows) -> rows.sumOf { it.amount } }
    }
    val mandatoryPaidByCategory = remember(state.expenses, mandatoryPlannedByCategory) {
        val actualByCategory = state.expenses
            .groupBy { it.category.trim().lowercase(Locale.getDefault()) }
            .mapValues { (_, rows) -> rows.sumOf { it.amount } }
        mandatoryPlannedByCategory.mapValues { (cat, planned) ->
            min(planned, actualByCategory[cat] ?: 0.0).coerceAtLeast(0.0)
        }
    }
    val mandatoryPlannedTotal = remember(mandatoryPlannedByCategory) { mandatoryPlannedByCategory.values.sum() }
    val mandatoryPaidTotal = remember(mandatoryPaidByCategory) { mandatoryPaidByCategory.values.sum() }
    val mandatoryRemainingTotal = (mandatoryPlannedTotal - mandatoryPaidTotal).coerceAtLeast(0.0)
    val mandatoryCategoryRows = remember(paymentsForMonth, mandatoryPlannedByCategory, mandatoryPaidByCategory) {
        val titleByCategory = paymentsForMonth
            .groupBy { paymentCategoryKey(it).lowercase(Locale.getDefault()) }
            .mapValues { (_, rows) -> rows.firstOrNull()?.let { paymentCategoryKey(it) }.orEmpty() }
        mandatoryPlannedByCategory
            .map { (catKey, planned) ->
                val paid = mandatoryPaidByCategory[catKey] ?: 0.0
                Triple(titleByCategory[catKey].orEmpty(), planned, (planned - paid).coerceAtLeast(0.0))
            }
            .sortedByDescending { it.third }
    }

    LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        item { Button(onClick = onBackToFinance) { Text("Назад в финансы") } }
        item { MonthSelector(state.months, state.currentMonthId, vm::selectMonth) }
        item {
            Card(colors = CardDefaults.cardColors(containerColor = Color(0xFF1A1A1A))) {
                Column(Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Добавить ежемесячный платеж", color = Color.White, style = MaterialTheme.typography.titleMedium)
                    Button(
                        onClick = { showAddPaymentForm = !showAddPaymentForm }
                    ) { Text(if (showAddPaymentForm) "Скрыть форму" else "Добавить платеж") }
                    if (showAddPaymentForm) {
                        CategoryPicker(
                            label = "Категория",
                            selected = category,
                            options = categoryOptions,
                            onSelect = { category = it }
                        )
                        OutlinedTextField(
                            value = amount,
                            onValueChange = { amount = it },
                            label = { Text("Сумма") },
                            modifier = Modifier.fillMaxWidth()
                        )
                        OutlinedTextField(
                            value = dayOfMonth,
                            onValueChange = { dayOfMonth = it.filter(Char::isDigit) },
                            label = { Text("День месяца (1-31)") },
                            modifier = Modifier.fillMaxWidth()
                        )
                        Button(
                            enabled = canAdd,
                            onClick = {
                                vm.addMonthlyPayment(
                                    categoryName = category,
                                    amount = parsedAmount ?: 0.0,
                                    dayOfMonth = parsedDay ?: 1
                                )
                                amount = ""
                                dayOfMonth = LocalDate.now().dayOfMonth.toString()
                                showAddPaymentForm = false
                            }
                        ) { Text("Добавить в календарь") }
                    }
                }
            }
        }
        item {
            Card(colors = CardDefaults.cardColors(containerColor = Color(0xFF1A1A1A))) {
                Column(Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("Календарь оплат", color = Color.White, style = MaterialTheme.typography.titleMedium)
                    Text(
                        "Месяц: ${ym.month.getDisplayName(java.time.format.TextStyle.FULL, Locale("ru"))} ${ym.year}",
                        color = Color(0xFFBDBDBD)
                    )
                    PaymentCalendar(ym = ym, payments = paymentsForMonth)
                }
            }
        }
        item {
            Card(colors = CardDefaults.cardColors(containerColor = Color(0xFF1A1A1A))) {
                Column(Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("Обязательные платежи в месяце", color = Color.White, style = MaterialTheme.typography.titleMedium)
                    Text("План: %.2f ₽".format(mandatoryPlannedTotal), color = Color(0xFFD0D0D0))
                    Text("Оплачено: %.2f ₽".format(mandatoryPaidTotal), color = Color(0xFF9BE7B1))
                    Text("Остаток: %.2f ₽".format(mandatoryRemainingTotal), color = Color(0xFFFFC36D))
                    if (mandatoryCategoryRows.isNotEmpty()) {
                        Spacer(Modifier.height(4.dp))
                        mandatoryCategoryRows.forEach { (categoryTitle, planned, remaining) ->
                            Text(
                                "${categoryTitle.ifBlank { "(без категории)" }}: план %.2f ₽, осталось %.2f ₽".format(planned, remaining),
                                color = Color(0xFFBDBDBD)
                            )
                        }
                    }
                }
            }
        }
        item {
            Card(colors = CardDefaults.cardColors(containerColor = Color(0xFF1A1A1A))) {
                Column(Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("Платежи месяца", color = Color.White, style = MaterialTheme.typography.titleMedium)
                    if (paymentsForMonth.isEmpty()) {
                        Text("Платежей пока нет", color = Color(0xFFBDBDBD))
                    } else {
                        paymentsForMonth.forEach { payment ->
                            val day = payment.dayOfMonth.coerceIn(1, ym.lengthOfMonth())
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    "$day.${ym.monthValue}: ${paymentCategoryKey(payment)} - %.2f ₽".format(payment.amount),
                                    color = Color.White,
                                    modifier = Modifier.weight(1f)
                                )
                                IconButton(onClick = { vm.deleteMonthlyPayment(payment.id) }) {
                                    Icon(Icons.Default.Delete, contentDescription = "delete monthly payment", tint = Color(0xFFE04B4B))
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
private fun PaymentCalendar(ym: YearMonth, payments: List<MonthlyPaymentEntity>) {
    val startOffset = ym.atDay(1).dayOfWeek.value - 1
    val daysInMonth = ym.lengthOfMonth()
    val paymentMap = payments.groupBy { it.dayOfMonth.coerceIn(1, daysInMonth) }
    val cells = buildList<Int?> {
        repeat(startOffset) { add(null) }
        for (day in 1..daysInMonth) add(day)
        while (size % 7 != 0) add(null)
    }
    val weekdays = listOf("Пн", "Вт", "Ср", "Чт", "Пт", "Сб", "Вс")

    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            weekdays.forEach { label ->
                Text(
                    text = label,
                    color = Color(0xFFBDBDBD),
                    modifier = Modifier.weight(1f)
                )
            }
        }
        cells.chunked(7).forEach { week ->
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                week.forEach { day ->
                    Card(
                        modifier = Modifier.weight(1f),
                        colors = CardDefaults.cardColors(
                            containerColor = if (day != null && paymentMap.containsKey(day)) Color(0xFF244129) else Color(0xFF2A2A2A)
                        )
                    ) {
                        Column(Modifier.padding(6.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text((day ?: "").toString(), color = Color.White)
                            val dayPayments = if (day == null) emptyList() else paymentMap[day].orEmpty()
                            if (dayPayments.isNotEmpty()) {
                                Text("${dayPayments.size} плат.", color = Color(0xFF9AE6A7), fontSize = 10.sp)
                            } else {
                                Spacer(Modifier.height(14.dp))
                            }
                        }
                    }
                }
            }
        }
    }
}

private fun paymentCategoryKey(payment: MonthlyPaymentEntity): String {
    val category = payment.categoryName.trim()
    return if (category.isNotBlank()) category else payment.title.trim()
}

private fun calculateRemainingMandatoryPayments(
    state: UiState,
    yearMonth: YearMonth
): Pair<Double, List<Triple<LocalDate, String, Double>>> {
    val expenseByCategoryRemainingPool = state.expenses
        .groupBy { it.category.trim().lowercase(Locale.getDefault()) }
        .mapValues { (_, rows) -> rows.sumOf { it.amount }.coerceAtLeast(0.0) }
        .toMutableMap()

    val rows = state.monthlyPayments
        .sortedWith(compareBy<MonthlyPaymentEntity> { it.dayOfMonth }.thenBy { paymentCategoryKey(it).lowercase(Locale.getDefault()) })
        .map { payment ->
            val categoryLabel = paymentCategoryKey(payment)
            val categoryKey = categoryLabel.trim().lowercase(Locale.getDefault())
            val paidPool = expenseByCategoryRemainingPool[categoryKey] ?: 0.0
            val covered = min(payment.amount.coerceAtLeast(0.0), paidPool)
            val remaining = (payment.amount - covered).coerceAtLeast(0.0)
            expenseByCategoryRemainingPool[categoryKey] = (paidPool - covered).coerceAtLeast(0.0)

            Triple(
                yearMonth.atDay(payment.dayOfMonth.coerceIn(1, yearMonth.lengthOfMonth())),
                categoryLabel,
                remaining
            )
        }
        .filter { it.third > 0.0 }

    return rows.sumOf { it.third } to rows
}

@Composable
private fun MainScreen(state: UiState, vm: LifeGameViewModel) {
    val month = state.months.firstOrNull { it.id == state.currentMonthId }
    val fallbackMonthId = state.months.lastOrNull()?.id
    LaunchedEffect(state.currentMonthId, fallbackMonthId, state.months.size) {
        val currentIsMissing = state.currentMonthId.isBlank() || state.months.none { it.id == state.currentMonthId }
        if (currentIsMissing && fallbackMonthId != null) {
            vm.selectMonth(fallbackMonthId)
        }
    }
    if (month == null) {
        Column(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Card(colors = CardDefaults.cardColors(containerColor = Color(0xFF2A1F1F))) {
                Text(
                    text = "Не найден текущий месяц. Попробуй открыть раздел Финансы и выбрать месяц.",
                    color = Color(0xFFFFDADA),
                    modifier = Modifier.padding(12.dp)
                )
            }
        }
        return
    }
    val income = state.incomes.filterNot { it.skipInIncome }.sumOf { it.amount }
    val expense = state.expenses.sumOf { it.amount }
    val saved = state.totalSavings
    val debt = state.debts.sumOf { it.amount }
    val cash = month.carryFromPrev + income - expense
    val hasPushups = state.mainRows.any { it.title.contains("отжим", ignoreCase = true) }
    val customRows = state.mainRows.filterNot { isProtectedMainRow(it) }

    LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        item { MonthSelector(state.months, state.currentMonthId, vm::selectMonth) }
        item { DashboardCard(income, expense, cash, saved, debt, month.pushupsFact, month.pushupsPlan, hasPushups, customRows) }
        item { Button(onClick = vm::closeCurrentMonth) { Text("Закрыть месяц") } }
        items(state.mainRows) {
            EditableMainRow(
                row = it,
                onSave = vm::saveMainRow,
                onDelete = vm::deleteMainRow,
                isProtected = isProtectedMainRow(it)
            )
        }
        item {
            var title by remember { mutableStateOf("") }
            Row(verticalAlignment = Alignment.CenterVertically) {
                OutlinedTextField(title, { title = it }, label = { Text("Новая строка") }, modifier = Modifier.weight(1f))
                Spacer(Modifier.width(8.dp))
                Button(onClick = { vm.addMainRow(state.currentMonthId, title); title = "" }) { Text("+") }
            }
        }
    }
}

@Composable
private fun DashboardCard(
    income: Double,
    expense: Double,
    cash: Double,
    saved: Double,
    debt: Double,
    pushFact: Int,
    pushPlan: Int,
    hasPushups: Boolean,
    customRows: List<MainRowEntity>
) {
    val progress = if (pushPlan == 0) 0f else (pushFact.toFloat() / pushPlan).coerceIn(0f, 1f)
    Card(colors = CardDefaults.cardColors(containerColor = Color(0xFF1A1A1A))) {
        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text("Заработок: %.2f ₽".format(income), color = Color(0xFF4CD964))
            Text("Расход: %.2f ₽".format(expense), color = Color(0xFFE04B4B))
            Text("Денег в наличии: %.2f ₽".format(cash), color = Color.White)
            Text("Отложено: %.2f ₽".format(saved), color = Color.White)
            Text("Остаток долгов: %.2f ₽".format(debt), color = Color(0xFFE04B4B))
            if (hasPushups) {
                Canvas(modifier = Modifier.fillMaxWidth().height(8.dp)) {
                    drawLine(Color(0xFF2A2A2A), Offset(0f, center.y), Offset(size.width, center.y), strokeWidth = 18f, cap = StrokeCap.Round)
                    drawLine(Color(0xFF1DB954), Offset(0f, center.y), Offset(size.width * progress, center.y), strokeWidth = 18f, cap = StrokeCap.Round)
                }
                Text("Отжимания: $pushFact/$pushPlan", color = Color.White)
            }
            customRows.forEach { row ->
                Text("${row.title}: ${"%.2f".format(row.factValue)} / ${"%.2f".format(row.planValue)}", color = Color.White)
            }
        }
    }
}

@Composable
private fun EditableMainRow(
    row: MainRowEntity,
    onSave: (MainRowEntity) -> Unit,
    onDelete: (Long) -> Unit,
    isProtected: Boolean
) {
    var planText by remember(row.id, row.planValue) { mutableStateOf(row.planValue.toString()) }
    var factText by remember(row.id, row.factValue) { mutableStateOf(row.factValue.toString()) }

    val lightColors = OutlinedTextFieldDefaults.colors(
        focusedTextColor = Color.White,
        unfocusedTextColor = Color.White,
        disabledTextColor = Color.White,
        focusedLabelColor = Color(0xFFBDBDBD),
        unfocusedLabelColor = Color(0xFFBDBDBD),
        disabledLabelColor = Color(0xFFBDBDBD),
        focusedBorderColor = Color(0xFF4A4A4A),
        unfocusedBorderColor = Color(0xFF3A3A3A)
    )

    Card(colors = CardDefaults.cardColors(containerColor = Color(0xFF1A1A1A))) {
        Column(Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            OutlinedTextField(
                value = row.title,
                onValueChange = {},
                label = { Text("Название") },
                readOnly = true,
                colors = lightColors,
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = planText,
                onValueChange = {
                    planText = it
                    val parsed = it.replace(',', '.').toDoubleOrNull()
                    if (parsed != null) onSave(row.copy(planValue = parsed))
                },
                label = { Text("План") },
                readOnly = false,
                colors = lightColors,
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = factText,
                onValueChange = {
                    factText = it
                    if (!isProtected) {
                        val parsed = it.replace(',', '.').toDoubleOrNull()
                        if (parsed != null) onSave(row.copy(factValue = parsed))
                    }
                },
                label = { Text("Факт") },
                readOnly = isProtected,
                colors = lightColors,
                modifier = Modifier.fillMaxWidth()
            )

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                if (!isProtected) {
                    IconButton(onClick = { onDelete(row.id) }) {
                        Icon(Icons.Default.Delete, contentDescription = "delete", tint = Color(0xFFE04B4B))
                    }
                }
            }
        }
    }
}

private fun isProtectedMainRow(row: MainRowEntity): Boolean {
    val title = row.title.lowercase(Locale.getDefault())
    return row.sortOrder in 1..5 ||
        "заработ" in title ||
        "расход" in title ||
        "долг" in title ||
        "накоп" in title ||
        "факт" in title
}

@Composable
private fun FinanceScreen(
    state: UiState,
    vm: LifeGameViewModel,
    onOpenHistory: () -> Unit,
    onOpenCategories: () -> Unit,
    onOpenDebts: () -> Unit,
    onOpenCalendar: () -> Unit,
    onOpenAnalytics: () -> Unit,
    onOpenProjects: () -> Unit
) {
    var addPanel by rememberSaveable { mutableStateOf(FinanceAddPanel.NONE) }
    val month = state.months.firstOrNull { it.id == state.currentMonthId } ?: return
    val income = state.incomes.filterNot { it.skipInIncome }.sumOf { it.amount }
    val expense = state.expenses.sumOf { it.amount }
    val cashOnHand = month.carryFromPrev + income - expense
    val incomeCategories = state.categories
        .filter {
            it.type == LifeGameViewModel.CATEGORY_INCOME ||
                it.type == LifeGameViewModel.CATEGORY_BOTH ||
                it.type == LifeGameViewModel.CATEGORY_DEBT ||
                it.type == LifeGameViewModel.CATEGORY_CREDIT
        }
        .map { it.name }
        .let { sortCategoriesByUsage(it, state.categoryUsage) }
    val expenseCategories = state.categories
        .filter {
            it.type == LifeGameViewModel.CATEGORY_EXPENSE ||
                it.type == LifeGameViewModel.CATEGORY_BOTH ||
                it.type == LifeGameViewModel.CATEGORY_DEBT ||
                it.type == LifeGameViewModel.CATEGORY_CREDIT ||
                it.type == LifeGameViewModel.CATEGORY_SAVINGS
        }
        .map { it.name }
        .let { sortCategoriesByUsage(it, state.categoryUsage) }
    val expenseBucketsByCategory = state.expenses.associate { it.category.trim() to it.bucket.trim() }

    LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        item { MonthSelector(state.months, state.currentMonthId, vm::selectMonth) }
        item { Text("Остаток с прошлого месяца: %.2f ₽".format(month.carryFromPrev), color = Color.White) }
        item { Text("Доход: %.2f ₽   Расход: %.2f ₽".format(income, expense), color = Color.White) }
        item { Text("Денег в наличии: %.2f ₽".format(cashOnHand), color = Color.White) }
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(onClick = onOpenHistory, modifier = Modifier.weight(1f)) { Text("История") }
                    Button(onClick = onOpenCategories, modifier = Modifier.weight(1f)) { Text("Категории") }
                }
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(onClick = onOpenDebts, modifier = Modifier.weight(1f)) { Text("Долги и накопления") }
                    Button(onClick = onOpenCalendar, modifier = Modifier.weight(1f)) { Text("Календарь") }
                }
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(onClick = onOpenAnalytics, modifier = Modifier.weight(1f)) { Text("Аналитика") }
                    Button(onClick = onOpenProjects, modifier = Modifier.weight(1f)) { Text("Проекты") }
                }
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = {
                            addPanel = if (addPanel == FinanceAddPanel.INCOME) FinanceAddPanel.NONE else FinanceAddPanel.INCOME
                        },
                        modifier = Modifier.weight(1f)
                    ) { Text("Добавить доход") }
                    Button(
                        onClick = {
                            addPanel = if (addPanel == FinanceAddPanel.EXPENSE) FinanceAddPanel.NONE else FinanceAddPanel.EXPENSE
                        },
                        modifier = Modifier.weight(1f)
                    ) { Text("Добавить расход") }
                }
            }
        }
        if (addPanel == FinanceAddPanel.INCOME) {
            item {
                Card(colors = CardDefaults.cardColors(containerColor = Color(0xFF1A1A1A))) {
                    Column(Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("Добавление дохода", color = Color.White, style = MaterialTheme.typography.titleMedium)
                        AddIncomeRow(state.currentMonthId, incomeCategories, vm)
                    }
                }
            }
        }
        if (addPanel == FinanceAddPanel.EXPENSE) {
            item {
                Card(colors = CardDefaults.cardColors(containerColor = Color(0xFF1A1A1A))) {
                    Column(Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("Добавление расхода", color = Color.White, style = MaterialTheme.typography.titleMedium)
                        AddExpenseRow(state.currentMonthId, expenseCategories, expenseBucketsByCategory, vm)
                    }
                }
            }
        }
    }
}

@Composable
private fun FinanceHistoryScreen(
    state: UiState,
    vm: LifeGameViewModel,
    onBackToFinance: () -> Unit,
    onOpenIncomeEdit: (Long) -> Unit,
    onOpenExpenseEdit: (Long) -> Unit
) {
    val historyRows = remember(state.incomes, state.expenses) {
        val incomeRows = state.incomes.map {
            FinanceHistoryRow(
                key = "income_${it.id}",
                id = it.id,
                date = it.date,
                title = it.name,
                amount = it.amount,
                type = FinanceHistoryType.INCOME
            )
        }
        val expenseRows = state.expenses.map {
            FinanceHistoryRow(
                key = "expense_${it.id}",
                id = it.id,
                date = it.date,
                title = it.category,
                amount = it.amount,
                type = FinanceHistoryType.EXPENSE
            )
        }
        (incomeRows + expenseRows).sortedWith(
            compareByDescending<FinanceHistoryRow> { it.date }
                .thenByDescending { it.id }
        )
    }

    LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        item { MonthSelector(state.months, state.currentMonthId, vm::selectMonth) }
        item { Button(onClick = onBackToFinance) { Text("Назад в финансы") } }
        item {
            Card(colors = CardDefaults.cardColors(containerColor = Color(0xFF171F28))) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        "Доход: %.2f ₽".format(historyRows.filter { it.type == FinanceHistoryType.INCOME }.sumOf { it.amount }),
                        color = Color(0xFF4CD964)
                    )
                    Text(
                        "Расход: %.2f ₽".format(historyRows.filter { it.type == FinanceHistoryType.EXPENSE }.sumOf { it.amount }),
                        color = Color(0xFFE04B4B)
                    )
                }
            }
        }
        item { FinanceHistoryTableHeader() }
        if (historyRows.isEmpty()) {
            item { Text("История пуста", color = Color.White) }
        } else {
            itemsIndexed(historyRows, key = { _, row -> row.key }) { index, row ->
                FinanceHistoryTableRow(
                    row = row,
                    index = index,
                    onClick = {
                        when (row.type) {
                            FinanceHistoryType.INCOME -> onOpenIncomeEdit(row.id)
                            FinanceHistoryType.EXPENSE -> onOpenExpenseEdit(row.id)
                        }
                    }
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun FinanceAnalyticsScreen(
    state: UiState,
    vm: LifeGameViewModel,
    onOpenCategoryTotals: () -> Unit,
    onBackToFinance: () -> Unit
) {
    var period by rememberSaveable { mutableStateOf(AnalyticsPeriod.LAST_6) }
    var periodExpanded by remember { mutableStateOf(false) }
    val selectedMonthId = state.currentMonthId
    val selectedIndex = state.months.indexOfFirst { it.id == selectedMonthId }.takeIf { it >= 0 } ?: (state.months.size - 1)
    val allUntilCurrent = if (selectedIndex >= 0) state.months.take(selectedIndex + 1) else emptyList()
    val periodMonths = period.months
    val filteredMonths = if (periodMonths == null) {
        allUntilCurrent
    } else {
        allUntilCurrent.takeLast(periodMonths)
    }

    val incomePoints = filteredMonths.map { month ->
        if (month.id == selectedMonthId) state.incomes.filterNot { it.skipInIncome }.sumOf { it.amount } else month.incomeFact
    }
    val expensePoints = filteredMonths.map { month ->
        if (month.id == selectedMonthId) state.expenses.sumOf { it.amount } else month.expenseFact
    }
    val cashPoints = filteredMonths.mapIndexed { index, month ->
        if (month.id == selectedMonthId) {
            val income = incomePoints[index]
            val expense = expensePoints[index]
            month.carryFromPrev + income - expense
        } else {
            month.cashOnHand.takeIf { it != 0.0 } ?: (month.carryFromPrev + month.incomeFact - month.expenseFact)
        }
    }
    val savingsPoints = filteredMonths.map { month ->
        if (month.id == selectedMonthId) state.totalSavings else month.savedMoney
    }
    val debtPoints = filteredMonths.map { month ->
        if (month.id == selectedMonthId) state.debts.sumOf { it.amount } else month.debtLeft
    }

    LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        item { Button(onClick = onBackToFinance) { Text("Назад в финансы") } }
        item { Button(onClick = onOpenCategoryTotals) { Text("Доходы и расходы по категориям") } }
        item { MonthSelector(state.months, state.currentMonthId, vm::selectMonth) }
        item {
            Card(colors = CardDefaults.cardColors(containerColor = Color(0xFF1A1A1A))) {
                Column(Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Период", color = Color.White, style = MaterialTheme.typography.titleMedium)
                    ExposedDropdownMenuBox(
                        expanded = periodExpanded,
                        onExpandedChange = { periodExpanded = it }
                    ) {
                        OutlinedTextField(
                            value = period.title,
                            onValueChange = {},
                            readOnly = true,
                            label = { Text("Выберите период") },
                            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = periodExpanded) },
                            modifier = Modifier.menuAnchor().fillMaxWidth()
                        )
                        ExposedDropdownMenu(expanded = periodExpanded, onDismissRequest = { periodExpanded = false }) {
                        AnalyticsPeriod.entries.forEach { option ->
                                DropdownMenuItem(
                                    text = { Text(option.title) },
                                    onClick = {
                                        period = option
                                        periodExpanded = false
                                    }
                                )
                            }
                        }
                    }
                }
            }
        }
        item { AnalyticsChartCard("Доход", incomePoints, Color(0xFF4CD964)) }
        item { AnalyticsChartCard("Расход", expensePoints, Color(0xFFE04B4B)) }
        item { AnalyticsChartCard("Денег в наличии", cashPoints, Color(0xFF57C7FF)) }
        item { AnalyticsChartCard("Накопления", savingsPoints, Color(0xFF9AE6A7)) }
        item { AnalyticsChartCard("Долги", debtPoints, Color(0xFFFF9B9B)) }
    }
}

private data class CategoryTotalRow(
    val category: String,
    val amount: Double
)

@Composable
private fun FinanceCategoryTotalsScreen(state: UiState, vm: LifeGameViewModel, onBackToFinance: () -> Unit) {
    val expenseTotals = remember(state.expenses) {
        state.expenses
            .groupBy { it.category.trim().ifBlank { "(без категории)" } }
            .map { (category, rows) -> CategoryTotalRow(category = category, amount = rows.sumOf { it.amount }) }
            .sortedByDescending { it.amount }
    }
    val incomeTotals = remember(state.incomes) {
        state.incomes
            .groupBy { it.name.trim().ifBlank { "(без категории)" } }
            .map { (category, rows) -> CategoryTotalRow(category = category, amount = rows.sumOf { it.amount }) }
            .sortedByDescending { it.amount }
    }

    LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        item { MonthSelector(state.months, state.currentMonthId, vm::selectMonth) }
        item { Button(onClick = onBackToFinance) { Text("Назад в финансы") } }
        item { CategoryTotalsTable(title = "Расходы по категориям", rows = expenseTotals, amountColor = Color(0xFFE04B4B)) }
        item { CategoryTotalsTable(title = "Доходы по категориям", rows = incomeTotals, amountColor = Color(0xFF4CD964)) }
    }
}

@Composable
private fun CategoryTotalsTable(title: String, rows: List<CategoryTotalRow>, amountColor: Color) {
    Card(colors = CardDefaults.cardColors(containerColor = Color(0xFF1A1A1A))) {
        Column(Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(title, color = Color.White, style = MaterialTheme.typography.titleMedium)
            CategoryTotalsTableHeader()
            if (rows.isEmpty()) {
                Text("Нет данных", color = Color(0xFFBDBDBD))
            } else {
                rows.forEachIndexed { index, row ->
                    CategoryTotalsTableRow(row = row, index = index, amountColor = amountColor)
                }
                Text(
                    "Итого: %.2f ₽".format(rows.sumOf { it.amount }),
                    color = amountColor,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }
    }
}

@Composable
private fun CategoryTotalsTableHeader() {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 8.dp, vertical = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Text("Категория", color = Color(0xFFC8D8EA), fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
        Text("Общая сумма", color = Color(0xFFC8D8EA), fontWeight = FontWeight.SemiBold, modifier = Modifier.width(128.dp))
    }
}

@Composable
private fun CategoryTotalsTableRow(row: CategoryTotalRow, index: Int, amountColor: Color) {
    val bg = if (index % 2 == 0) Color(0xFF151D26) else Color(0xFF111922)
    Card(colors = CardDefaults.cardColors(containerColor = bg)) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(row.category, color = Color.White, modifier = Modifier.weight(1f))
            Text(
                "%.2f ₽".format(row.amount),
                color = amountColor,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.width(128.dp)
            )
        }
    }
}

@Composable
private fun FinanceProjectsScreen(state: UiState, vm: LifeGameViewModel, onBackToFinance: () -> Unit) {
    var newProjectName by remember { mutableStateOf("") }
    var selectedProjectId by rememberSaveable { mutableStateOf<Long?>(null) }
    var amount by remember { mutableStateOf("") }
    var operationTitle by remember { mutableStateOf("") }
    val parsedAmount = amount.replace(',', '.').toDoubleOrNull()

    LaunchedEffect(state.projects) {
        val selectedExists = state.projects.any { it.id == selectedProjectId }
        if (!selectedExists) selectedProjectId = state.projects.firstOrNull()?.id
    }

    val projectLabels = state.projects.map { "${it.name} (id:${it.id})" }
    val selectedProjectLabel = state.projects.firstOrNull { it.id == selectedProjectId }?.let { "${it.name} (id:${it.id})" }.orEmpty()
    val selectedTransactions = state.projectTransactions
        .filter { it.projectId == selectedProjectId }
        .sortedByDescending { it.date }
    val totalIncome = selectedTransactions.filter { it.type == LifeGameViewModel.PROJECT_TX_INCOME }.sumOf { it.amount }
    val totalExpense = selectedTransactions.filter { it.type == LifeGameViewModel.PROJECT_TX_EXPENSE }.sumOf { it.amount }
    val totalResult = totalIncome - totalExpense

    LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        item { Button(onClick = onBackToFinance) { Text("Назад в финансы") } }
        item {
            Card(colors = CardDefaults.cardColors(containerColor = Color(0xFF1A1A1A))) {
                Column(Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Проекты", color = Color.White, style = MaterialTheme.typography.titleMedium)
                    OutlinedTextField(
                        value = newProjectName,
                        onValueChange = { newProjectName = it },
                        label = { Text("Название нового проекта") },
                        modifier = Modifier.fillMaxWidth()
                    )
                    Button(
                        enabled = newProjectName.isNotBlank(),
                        onClick = {
                            vm.addProject(newProjectName)
                            newProjectName = ""
                        }
                    ) { Text("Создать проект") }
                }
            }
        }
        if (state.projects.isEmpty()) {
            item { Text("Пока нет проектов", color = Color(0xFFBDBDBD)) }
        } else {
            item {
                Card(colors = CardDefaults.cardColors(containerColor = Color(0xFF1A1A1A))) {
                    Column(Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("Текущий проект", color = Color.White, style = MaterialTheme.typography.titleMedium)
                        CategoryPicker(
                            label = "Выбрать проект",
                            selected = selectedProjectLabel,
                            options = projectLabels,
                            onSelect = { label ->
                                selectedProjectId = label.substringAfter("id:").substringBefore(")").toLongOrNull()
                            }
                        )
                        OutlinedTextField(
                            value = operationTitle,
                            onValueChange = { operationTitle = it },
                            label = { Text("Описание операции (необязательно)") },
                            modifier = Modifier.fillMaxWidth()
                        )
                        OutlinedTextField(
                            value = amount,
                            onValueChange = { amount = it },
                            label = { Text("Сумма") },
                            modifier = Modifier.fillMaxWidth()
                        )
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(
                                onClick = {
                                    selectedProjectId?.let { vm.addProjectIncome(it, parsedAmount ?: 0.0, operationTitle) }
                                    amount = ""
                                    operationTitle = ""
                                },
                                enabled = selectedProjectId != null && parsedAmount != null,
                                modifier = Modifier.weight(1f)
                            ) { Text("Добавить доход") }
                            Button(
                                onClick = {
                                    selectedProjectId?.let { vm.addProjectExpense(it, parsedAmount ?: 0.0, operationTitle) }
                                    amount = ""
                                    operationTitle = ""
                                },
                                enabled = selectedProjectId != null && parsedAmount != null,
                                modifier = Modifier.weight(1f)
                            ) { Text("Добавить расход") }
                        }
                        Button(
                            onClick = { selectedProjectId?.let(vm::deleteProject) },
                            enabled = selectedProjectId != null
                        ) { Text("Удалить проект") }
                    }
                }
            }
            item {
                Card(colors = CardDefaults.cardColors(containerColor = Color(0xFF1A1A1A))) {
                    Column(Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("Итог проекта", color = Color.White, style = MaterialTheme.typography.titleMedium)
                        Text("Доход: %.2f ₽".format(totalIncome), color = Color(0xFF4CD964))
                        Text("Расход: %.2f ₽".format(totalExpense), color = Color(0xFFE04B4B))
                        Text("Итог: %.2f ₽".format(totalResult), color = Color.White)
                    }
                }
            }
            item {
                Card(colors = CardDefaults.cardColors(containerColor = Color(0xFF1A1A1A))) {
                    Column(Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("Операции проекта", color = Color.White, style = MaterialTheme.typography.titleMedium)
                        if (selectedTransactions.isEmpty()) {
                            Text("Операций пока нет", color = Color(0xFFBDBDBD))
                        } else {
                            selectedTransactions.forEach { tx ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    val sign = if (tx.type == LifeGameViewModel.PROJECT_TX_INCOME) "+" else "-"
                                    val main = "${tx.date}: $sign%.2f ₽".format(tx.amount)
                                    val details = if (tx.title.isBlank()) main else "$main\n${tx.title}"
                                    Text(details, color = Color.White, modifier = Modifier.weight(1f))
                                    IconButton(onClick = { vm.deleteProjectTransaction(tx.id) }) {
                                        Icon(Icons.Default.Delete, contentDescription = "delete project operation", tint = Color(0xFFE04B4B))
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
private fun AnalyticsChartCard(title: String, points: List<Double>, color: Color) {
    Card(colors = CardDefaults.cardColors(containerColor = Color(0xFF1A1A1A))) {
        Column(Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(title, color = Color.White, style = MaterialTheme.typography.titleMedium)
            if (points.isEmpty()) {
                Text("Нет данных", color = Color(0xFFBDBDBD))
            } else {
                val min = points.minOrNull() ?: 0.0
                val max = points.maxOrNull() ?: 0.0
                val last = points.lastOrNull() ?: 0.0
                Text("Текущее: %.2f ₽".format(last), color = Color.White)
                Text("Мин: %.2f ₽ | Макс: %.2f ₽".format(min, max), color = Color(0xFFBDBDBD), fontSize = 12.sp)
                LineChart(points = points, color = color)
            }
        }
    }
}

@Composable
private fun LineChart(points: List<Double>, color: Color) {
    Canvas(
        modifier = Modifier
            .fillMaxWidth()
            .height(120.dp)
    ) {
        if (points.isEmpty()) return@Canvas
        val max = points.maxOrNull() ?: 0.0
        val min = points.minOrNull() ?: 0.0
        val range = (max - min).takeIf { it > 0.0 } ?: 1.0
        val stepX = if (points.size <= 1) 0f else size.width / (points.size - 1)

        drawLine(
            color = Color(0xFF2A2A2A),
            start = Offset(0f, size.height - 1f),
            end = Offset(size.width, size.height - 1f),
            strokeWidth = 2f
        )

        var prev: Offset? = null
        points.forEachIndexed { index, value ->
            val x = stepX * index
            val normalized = ((value - min) / range).toFloat()
            val y = size.height - (normalized * (size.height - 8f)) - 4f
            val current = Offset(x, y)
            val old = prev
            if (old != null) {
                drawLine(color = color, start = old, end = current, strokeWidth = 4f, cap = StrokeCap.Round)
            }
            drawCircle(color = color, radius = 4f, center = current)
            prev = current
        }
    }
}

@Composable
private fun FinanceHistoryEditScreen(
    state: UiState,
    vm: LifeGameViewModel,
    incomeId: Long?,
    expenseId: Long?,
    onBackToHistory: () -> Unit
) {
    val income = incomeId?.let { id -> state.incomes.firstOrNull { it.id == id } }
    val expense = expenseId?.let { id -> state.expenses.firstOrNull { it.id == id } }

    LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        item { Button(onClick = onBackToHistory) { Text("Назад в историю") } }
        when {
            income != null -> {
                item { Text("Редактирование дохода", color = Color.White, style = MaterialTheme.typography.titleMedium) }
                item { EditableIncomeRow(income, vm::saveIncome, vm::deleteIncome) }
            }
            expense != null -> {
                item { Text("Редактирование расхода", color = Color.White, style = MaterialTheme.typography.titleMedium) }
                item { EditableExpenseRow(expense, vm::saveExpense, vm::deleteExpense) }
            }
            else -> {
                item { Text("Запись не найдена", color = Color.White) }
            }
        }
    }
}

private enum class FinanceHistoryType {
    INCOME,
    EXPENSE
}

private data class FinanceHistoryRow(
    val key: String,
    val id: Long,
    val date: String,
    val title: String,
    val amount: Double,
    val type: FinanceHistoryType
)

@Composable
private fun FinanceHistoryTableHeader() {
    val scroll = rememberScrollState()
    Card(colors = CardDefaults.cardColors(containerColor = Color(0xFF1F2A36))) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(scroll)
                .padding(horizontal = 10.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("Дата", color = Color(0xFFC8D8EA), fontWeight = FontWeight.SemiBold, modifier = Modifier.width(92.dp))
            Text("Тип", color = Color(0xFFC8D8EA), fontWeight = FontWeight.SemiBold, modifier = Modifier.width(70.dp))
            Text("Описание", color = Color(0xFFC8D8EA), fontWeight = FontWeight.SemiBold, modifier = Modifier.width(170.dp))
            Text("Сумма", color = Color(0xFFC8D8EA), fontWeight = FontWeight.SemiBold, modifier = Modifier.width(110.dp))
        }
    }
}

@Composable
private fun FinanceHistoryTableRow(
    row: FinanceHistoryRow,
    index: Int,
    onClick: () -> Unit
) {
    val scroll = rememberScrollState()
    val bg = if (index % 2 == 0) Color(0xFF151D26) else Color(0xFF111922)
    val amountColor = if (row.type == FinanceHistoryType.INCOME) Color(0xFF4CD964) else Color(0xFFE04B4B)
    val typeLabel = if (row.type == FinanceHistoryType.INCOME) "Доход" else "Расход"
    Card(
        colors = CardDefaults.cardColors(containerColor = bg),
        modifier = Modifier.clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(scroll)
                .padding(horizontal = 10.dp, vertical = 9.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(formatDateRu(row.date), color = Color(0xFFB9C6D4), modifier = Modifier.width(92.dp), fontSize = 12.sp)
            Text(typeLabel, color = amountColor, fontWeight = FontWeight.SemiBold, modifier = Modifier.width(70.dp), fontSize = 12.sp)
            Text(row.title.ifBlank { "-" }, color = Color.White, modifier = Modifier.width(170.dp))
            Text(
                text = "${if (row.type == FinanceHistoryType.INCOME) "+" else "-"}%.2f ₽".format(row.amount),
                color = amountColor,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.width(110.dp)
            )
        }
    }
}

private fun formatDateRu(raw: String): String {
    return runCatching {
        LocalDate.parse(raw).format(java.time.format.DateTimeFormatter.ofPattern("dd.MM.yyyy"))
    }.getOrElse { raw }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun CategoryPicker(
    label: String,
    selected: String,
    options: List<String>,
    onSelect: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    var expanded by remember { mutableStateOf(false) }
    ExposedDropdownMenuBox(
        expanded = expanded && options.isNotEmpty(),
        onExpandedChange = { if (options.isNotEmpty()) expanded = it }
    ) {
        OutlinedTextField(
            value = selected,
            onValueChange = {},
            readOnly = true,
            label = { Text(label) },
            placeholder = { Text(if (options.isEmpty()) "Нет доступных категорий" else "Выберите категорию") },
            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded && options.isNotEmpty()) },
            modifier = modifier.menuAnchor().fillMaxWidth()
        )
        ExposedDropdownMenu(expanded = expanded && options.isNotEmpty(), onDismissRequest = { expanded = false }) {
            options.forEach { option ->
                DropdownMenuItem(
                    text = { Text(option) },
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
private fun AddIncomeRow(monthId: String, categories: List<String>, vm: LifeGameViewModel) {
    var category by remember(categories) { mutableStateOf(categories.firstOrNull().orEmpty()) }
    var oneOffText by remember { mutableStateOf("") }
    var useOneOff by rememberSaveable { mutableStateOf(false) }
    var amount by remember { mutableStateOf("") }
    val parsedAmount = amount.replace(',', '.').toDoubleOrNull()
    val finalName = if (useOneOff) oneOffText.trim() else category.trim()
    val isOneOff = useOneOff

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            TextButton(
                onClick = { useOneOff = false },
                modifier = Modifier.weight(1f)
            ) { Text("Из категории", color = if (!useOneOff) Color(0xFF1DB954) else Color(0xFFBDBDBD)) }
            TextButton(
                onClick = { useOneOff = true },
                modifier = Modifier.weight(1f)
            ) { Text("Разовый", color = if (useOneOff) Color(0xFF1DB954) else Color(0xFFBDBDBD)) }
        }
        if (!useOneOff) {
            CategoryPicker(label = "Категория", selected = category, options = categories, onSelect = { category = it })
        } else {
            OutlinedTextField(
                value = oneOffText,
                onValueChange = { oneOffText = it },
                label = { Text("Разовый пункт") },
                modifier = Modifier.fillMaxWidth()
            )
        }
        OutlinedTextField(
            value = amount,
            onValueChange = { amount = it },
            label = { Text("Сумма") },
            modifier = Modifier.fillMaxWidth()
        )
        Button(
            enabled = finalName.isNotBlank() && parsedAmount != null,
            onClick = {
                vm.addIncome(
                    monthId = monthId,
                    name = finalName,
                    amount = parsedAmount ?: 0.0,
                    addToCategories = !isOneOff
                )
                amount = ""
                oneOffText = ""
            }
        ) { Text("Добавить доход") }
    }
}

@Composable
private fun EditableIncomeRow(row: IncomeRowEntity, onSave: (IncomeRowEntity) -> Unit, onDelete: (Long) -> Unit) {
    var name by remember(row.id) { mutableStateOf(row.name) }
    var amount by remember(row.id) { mutableStateOf(row.amount.toString()) }
    var skip by remember(row.id) { mutableStateOf(row.skipInIncome) }
    Card(colors = CardDefaults.cardColors(containerColor = Color(0xFF1A1A1A))) {
        Column(Modifier.padding(10.dp)) {
            OutlinedTextField(name, { name = it }, label = { Text("Название") }, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(amount, { amount = it }, label = { Text("Сумма") }, modifier = Modifier.fillMaxWidth())
            Row(verticalAlignment = Alignment.CenterVertically) {
                Checkbox(skip, { skip = it })
                Text("Не учитывать в заработке", color = Color.White)
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(onClick = {
                    onSave(row.copy(name = name, amount = amount.replace(',', '.').toDoubleOrNull() ?: 0.0, skipInIncome = skip))
                }) { Text("Сохранить") }
                IconButton(onClick = { onDelete(row.id) }) {
                    Icon(Icons.Default.Delete, contentDescription = "delete", tint = Color(0xFFE04B4B))
                }
            }
        }
    }
}

@Composable
private fun AddExpenseRow(
    monthId: String,
    categories: List<String>,
    bucketsByCategory: Map<String, String>,
    vm: LifeGameViewModel
) {
    var category by remember(categories) { mutableStateOf(categories.firstOrNull().orEmpty()) }
    var oneOffText by remember { mutableStateOf("") }
    var useOneOff by rememberSaveable { mutableStateOf(false) }
    var amount by remember { mutableStateOf("") }
    val parsedAmount = amount.replace(',', '.').toDoubleOrNull()
    val finalCategory = if (useOneOff) oneOffText.trim() else category.trim()
    val isOneOff = useOneOff
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            TextButton(
                onClick = { useOneOff = false },
                modifier = Modifier.weight(1f)
            ) { Text("Из категории", color = if (!useOneOff) Color(0xFF1DB954) else Color(0xFFBDBDBD)) }
            TextButton(
                onClick = { useOneOff = true },
                modifier = Modifier.weight(1f)
            ) { Text("Разовый", color = if (useOneOff) Color(0xFF1DB954) else Color(0xFFBDBDBD)) }
        }
        if (!useOneOff) {
            CategoryPicker(label = "Категория", selected = category, options = categories, onSelect = { category = it })
        } else {
            OutlinedTextField(
                value = oneOffText,
                onValueChange = { oneOffText = it },
                label = { Text("Разовый пункт") },
                modifier = Modifier.fillMaxWidth()
            )
        }
        OutlinedTextField(
            value = amount,
            onValueChange = { amount = it },
            label = { Text("Сумма") },
            modifier = Modifier.fillMaxWidth()
        )
        Button(onClick = {
            val bucket = bucketsByCategory[finalCategory].orEmpty().ifBlank { "Прочее" }
            vm.addExpense(
                monthId = monthId,
                category = finalCategory,
                amount = parsedAmount ?: 0.0,
                bucket = bucket,
                addToCategories = !isOneOff
            )
            amount = ""
            oneOffText = ""
        }, enabled = finalCategory.isNotBlank() && parsedAmount != null) { Text("Добавить расход") }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun CategoryTypePicker(selectedType: String, onSelect: (String) -> Unit, label: String = "Тип категории") {
    var expanded by remember { mutableStateOf(false) }
    ExposedDropdownMenuBox(expanded = expanded, onExpandedChange = { expanded = it }) {
        OutlinedTextField(
            value = categoryTypeLabel(selectedType),
            onValueChange = {},
            readOnly = true,
            label = { Text(label) },
            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded) },
            modifier = Modifier.menuAnchor().fillMaxWidth()
        )
        ExposedDropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            categoryTypeOptions.forEach { type ->
                DropdownMenuItem(
                    text = { Text(categoryTypeLabel(type)) },
                    onClick = {
                        onSelect(type)
                        expanded = false
                    }
                )
            }
        }
    }
}

@Composable
private fun CategoriesScreen(state: UiState, vm: LifeGameViewModel, onBackToFinance: () -> Unit) {
    var newCategory by remember { mutableStateOf("") }
    var newCategoryType by remember { mutableStateOf(LifeGameViewModel.CATEGORY_BOTH) }
    var creditPrincipal by remember { mutableStateOf("") }
    var creditRateAnnual by remember { mutableStateOf("") }
    var creditMonthlyPayment by remember { mutableStateOf("") }
    var creditTermMonths by remember { mutableStateOf("") }
    val isCredit = newCategoryType == LifeGameViewModel.CATEGORY_CREDIT
    val parsedPrincipal = creditPrincipal.replace(',', '.').toDoubleOrNull()
    val parsedRateAnnual = creditRateAnnual.replace(',', '.').toDoubleOrNull()
    val parsedMonthlyPayment = creditMonthlyPayment.replace(',', '.').toDoubleOrNull()
    val parsedCreditTermMonths = creditTermMonths.toIntOrNull()
    val canAdd = if (isCredit) {
        newCategory.isNotBlank() &&
            parsedPrincipal != null &&
            parsedRateAnnual != null &&
            parsedMonthlyPayment != null &&
            parsedCreditTermMonths != null
    } else {
        newCategory.isNotBlank()
    }
    LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        item { Button(onClick = onBackToFinance) { Text("Назад в финансы") } }
        item {
            Card(colors = CardDefaults.cardColors(containerColor = Color(0xFF1A1A1A))) {
                Column(Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Категории доходов и расходов", color = Color.White, style = MaterialTheme.typography.titleMedium)
                    OutlinedTextField(
                        value = newCategory,
                        onValueChange = { newCategory = it },
                        label = { Text("Новая категория") },
                        modifier = Modifier.fillMaxWidth()
                    )
                    CategoryTypePicker(selectedType = newCategoryType, onSelect = { newCategoryType = it })
                    if (isCredit) {
                        OutlinedTextField(
                            value = creditPrincipal,
                            onValueChange = { creditPrincipal = it },
                            label = { Text("Сумма кредита") },
                            modifier = Modifier.fillMaxWidth()
                        )
                        OutlinedTextField(
                            value = creditRateAnnual,
                            onValueChange = { creditRateAnnual = it },
                            label = { Text("Процент, % годовых") },
                            modifier = Modifier.fillMaxWidth()
                        )
                        OutlinedTextField(
                            value = creditMonthlyPayment,
                            onValueChange = { creditMonthlyPayment = it },
                            label = { Text("Ежемесячный платеж") },
                            modifier = Modifier.fillMaxWidth()
                        )
                        OutlinedTextField(
                            value = creditTermMonths,
                            onValueChange = { creditTermMonths = it.filter(Char::isDigit) },
                            label = { Text("Количество месяцев") },
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                    Button(
                        enabled = canAdd,
                        onClick = {
                            vm.addCategory(
                                name = newCategory,
                                type = newCategoryType,
                                creditPrincipal = parsedPrincipal ?: 0.0,
                                creditRateAnnual = parsedRateAnnual ?: 0.0,
                                creditMonthlyPayment = parsedMonthlyPayment ?: 0.0,
                                creditTermMonths = parsedCreditTermMonths ?: 0
                            )
                            newCategory = ""
                            newCategoryType = LifeGameViewModel.CATEGORY_BOTH
                            creditPrincipal = ""
                            creditRateAnnual = ""
                            creditMonthlyPayment = ""
                            creditTermMonths = ""
                        }
                    ) { Text("Добавить категорию") }
                }
            }
        }
        if (state.categories.isEmpty()) {
            item { Text("Категорий пока нет", color = Color.White) }
        } else {
            items(state.categories, key = { it.name }) { category ->
                EditableCategoryRow(
                    originalName = category.name,
                    originalType = category.type,
                    onSave = vm::renameCategory,
                    onDelete = vm::deleteCategory
                )
            }
        }
    }
}

@Composable
private fun EditableCategoryRow(
    originalName: String,
    originalType: String,
    onSave: (String, String, String) -> Unit,
    onDelete: (String) -> Unit
) {
    var editedName by remember(originalName) { mutableStateOf(originalName) }
    var editedType by remember(originalName, originalType) { mutableStateOf(originalType) }
    Card(colors = CardDefaults.cardColors(containerColor = Color(0xFF1A1A1A))) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OutlinedTextField(
                value = editedName,
                onValueChange = { editedName = it },
                label = { Text("Категория") },
                modifier = Modifier.fillMaxWidth()
            )
            CategoryTypePicker(selectedType = editedType, onSelect = { editedType = it }, label = "Тип")
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(
                    enabled = editedName.isNotBlank() && (editedName != originalName || editedType != originalType),
                    onClick = { onSave(originalName, editedName, editedType) }
                ) { Text("Сохранить") }
                IconButton(onClick = { onDelete(originalName) }) {
                    Icon(Icons.Default.Delete, contentDescription = "delete", tint = Color(0xFFE04B4B))
                }
            }
        }
    }
}

@Composable
private fun EditableExpenseRow(
    row: ExpenseRowEntity,
    onSave: (ExpenseRowEntity) -> Unit,
    onDelete: (Long) -> Unit
) {
    var category by remember(row.id) { mutableStateOf(row.category) }
    var amount by remember(row.id) { mutableStateOf(row.amount.toString()) }
    var bucket by remember(row.id) { mutableStateOf(row.bucket) }
    Card(colors = CardDefaults.cardColors(containerColor = Color(0xFF1A1A1A))) {
        Column(Modifier.padding(10.dp)) {
            OutlinedTextField(category, { category = it }, label = { Text("Категория") }, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(amount, { amount = it }, label = { Text("Сумма") }, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(bucket, { bucket = it }, label = { Text("Раздел") }, modifier = Modifier.fillMaxWidth())
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(onClick = {
                    onSave(row.copy(category = category, amount = amount.replace(',', '.').toDoubleOrNull() ?: 0.0, bucket = bucket))
                }) { Text("Сохранить") }
                IconButton(onClick = { onDelete(row.id) }) {
                    Icon(Icons.Default.Delete, contentDescription = "delete", tint = Color(0xFFE04B4B))
                }
            }
        }
    }
}

@Composable
private fun DebtsScreen(state: UiState, vm: LifeGameViewModel, onBackToFinance: () -> Unit) {
    val totalDebt = state.debts.sumOf { it.amount }
    val totalCreditCurrent = state.debts.filter { it.isCredit }.sumOf { it.amount }
    val totalCreditWithInterest = state.debts.filter { it.isCredit }.sumOf { creditTotalWithInterest(it) }
    val totalSavings = state.totalSavings
    val savingsByCategory = state.savingsByCategory

    LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        item { Button(onClick = onBackToFinance) { Text("Назад в финансы") } }
        item {
            Card(colors = CardDefaults.cardColors(containerColor = Color(0xFF1A1A1A))) {
                Column(Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("Долги и накопления", color = Color.White, style = MaterialTheme.typography.titleMedium)
                    Text("Общий долг: %.2f ₽".format(totalDebt), color = Color(0xFFE04B4B))
                    Text("Кредиты: текущий остаток %.2f ₽".format(totalCreditCurrent), color = Color(0xFFE04B4B))
                    Text("Кредиты: всего с процентами %.2f ₽".format(totalCreditWithInterest), color = Color(0xFFE04B4B))
                    Text("Накопления: %.2f ₽".format(totalSavings), color = Color(0xFF4CD964))
                }
            }
        }
        item {
            Card(colors = CardDefaults.cardColors(containerColor = Color(0xFF1A1A1A))) {
                Column(Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("Долг по категориям", color = Color.White, style = MaterialTheme.typography.titleMedium)
                    if (state.debts.isEmpty()) {
                        Text("Нет данных", color = Color(0xFFBDBDBD))
                    } else {
                        state.debts.sortedByDescending { it.amount }.forEach { debt ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                val details = if (debt.isCredit) {
                                    "${debt.name}: остаток %.2f ₽ | всего с %% %.2f ₽".format(
                                        debt.amount,
                                        creditTotalWithInterest(debt)
                                    )
                                } else {
                                    "${debt.name}: %.2f ₽".format(debt.amount)
                                }
                                val creditMeta = if (debt.isCredit) {
                                    "Ставка %.2f%% | платёж %.2f ₽ | %d мес.".format(
                                        debt.creditRateAnnual,
                                        debt.creditMonthlyPayment,
                                        debt.creditTermMonths
                                    )
                                } else {
                                    ""
                                }
                                val composed = if (creditMeta.isBlank()) details else "$details\n$creditMeta"
                                Text(composed, color = Color.White, modifier = Modifier.weight(1f))
                                IconButton(onClick = { vm.deleteDebt(debt.id) }) {
                                    Icon(Icons.Default.Delete, contentDescription = "delete debt", tint = Color(0xFFE04B4B))
                                }
                            }
                        }
                    }
                }
            }
        }
        item {
            Card(colors = CardDefaults.cardColors(containerColor = Color(0xFF1A1A1A))) {
                Column(Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("Накопления по категориям", color = Color.White, style = MaterialTheme.typography.titleMedium)
                    if (savingsByCategory.isEmpty()) {
                        Text("Нет данных", color = Color(0xFFBDBDBD))
                    } else {
                        savingsByCategory.forEach { savings ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text("${savings.category}: %.2f ₽".format(savings.amount), color = Color.White, modifier = Modifier.weight(1f))
                                IconButton(onClick = { vm.deleteSavingsByCategory(savings.category) }) {
                                    Icon(Icons.Default.Delete, contentDescription = "delete savings", tint = Color(0xFFE04B4B))
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

private fun creditTotalWithInterest(debt: DebtEntity): Double {
    if (!debt.isCredit) return debt.amount
    if (debt.creditMonthlyPayment > 0.0 && debt.creditTermMonths > 0) {
        return debt.creditMonthlyPayment * debt.creditTermMonths
    }
    if (debt.creditPrincipal > 0.0 && debt.creditRateAnnual > 0.0 && debt.creditTermMonths > 0) {
        val years = debt.creditTermMonths / 12.0
        return debt.creditPrincipal * (1.0 + debt.creditRateAnnual / 100.0 * years)
    }
    return debt.creditPrincipal.takeIf { it > 0.0 } ?: debt.amount
}

@Composable
private fun EditableDebtRow(row: DebtEntity, onSave: (DebtEntity) -> Unit, onDelete: (Long) -> Unit) {
    var name by remember(row.id) { mutableStateOf(row.name) }
    var amount by remember(row.id) { mutableStateOf(row.amount.toString()) }
    Row(verticalAlignment = Alignment.CenterVertically) {
        OutlinedTextField(name, { name = it }, modifier = Modifier.weight(1f), label = { Text("Название") })
        Spacer(Modifier.width(6.dp))
        OutlinedTextField(amount, { amount = it }, modifier = Modifier.width(120.dp), label = { Text("Сумма") })
        TextButton(onClick = { onSave(row.copy(name = name, amount = amount.replace(',', '.').toDoubleOrNull() ?: 0.0)) }) { Text("OK") }
        IconButton(onClick = { onDelete(row.id) }) { Icon(Icons.Default.Delete, contentDescription = "delete", tint = Color(0xFFE04B4B)) }
    }
}

@Composable
private fun EditablePlannerRow(row: PlannerRowEntity, onSave: (PlannerRowEntity) -> Unit, onDelete: (Long) -> Unit) {
    var earned by remember(row.id) { mutableStateOf(row.earned.toString()) }
    var creditPaid by remember(row.id) { mutableStateOf(row.creditPaid.toString()) }
    var saved by remember(row.id) { mutableStateOf(row.saved.toString()) }
    var debtLeft by remember(row.id) { mutableStateOf(row.debtLeft.toString()) }
    Card(colors = CardDefaults.cardColors(containerColor = Color(0xFF1A1A1A))) {
        Column(Modifier.padding(10.dp)) {
            Text(row.date, color = Color.White)
            OutlinedTextField(earned, { earned = it }, label = { Text("Заработано") }, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(creditPaid, { creditPaid = it }, label = { Text("Оплачено") }, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(saved, { saved = it }, label = { Text("Накоплено") }, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(debtLeft, { debtLeft = it }, label = { Text("Остаток долга") }, modifier = Modifier.fillMaxWidth())
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(onClick = {
                    onSave(
                        row.copy(
                            earned = earned.replace(',', '.').toDoubleOrNull() ?: 0.0,
                            creditPaid = creditPaid.replace(',', '.').toDoubleOrNull() ?: 0.0,
                            saved = saved.replace(',', '.').toDoubleOrNull() ?: 0.0,
                            debtLeft = debtLeft.replace(',', '.').toDoubleOrNull() ?: 0.0
                        )
                    )
                }) { Text("Сохранить") }
                IconButton(onClick = { onDelete(row.id) }) { Icon(Icons.Default.Delete, contentDescription = "delete", tint = Color(0xFFE04B4B)) }
            }
        }
    }
}

@Composable
private fun TasksScreen(state: UiState, vm: LifeGameViewModel) {
    TasksModernScreenV2(state = state, vm = vm)
}

private enum class DreamsTab(val title: String) {
    GOALS("Цели"),
    WISHES("Желания"),
    ARCHIVE("Архив")
}

private data class GoalGroupDef(
    val section: String,
    val title: String
)

private val goalGroups = listOf(
    GoalGroupDef(LifeGameViewModel.GOAL_SECTION_SMALL, "Мелкие цели"),
    GoalGroupDef(LifeGameViewModel.GOAL_SECTION_MONTH, "Цели на этот месяц"),
    GoalGroupDef(LifeGameViewModel.GOAL_SECTION_GLOBAL, "Глобальные цели")
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun GoalsScreen(state: UiState, vm: LifeGameViewModel) {
    var tab by rememberSaveable { mutableStateOf(DreamsTab.GOALS) }
    var showAddGoalForm by rememberSaveable { mutableStateOf(false) }
    var showRewardDialog by rememberSaveable { mutableStateOf(false) }
    var showSectionDialog by rememberSaveable { mutableStateOf(false) }
    var newGoalText by rememberSaveable { mutableStateOf("") }
    var newGoalReward by rememberSaveable { mutableStateOf("") }
    var selectedWishId by rememberSaveable { mutableStateOf<Long?>(null) }
    var rewardMenuExpanded by rememberSaveable { mutableStateOf(false) }
    var newWishText by rememberSaveable { mutableStateOf("") }
    val scroll = rememberScrollState()

    val normalizedGoals = state.goals.map { goal ->
        goal.copy(section = normalizeGoalSection(goal.section))
    }
    val archivedGoals = normalizedGoals
        .filter { it.section == LifeGameViewModel.GOAL_SECTION_ARCHIVE }
        .sortedByDescending { it.id }
    val wishes = normalizedGoals
        .filter { it.section == LifeGameViewModel.GOAL_SECTION_WISH }
        .sortedBy { it.sortOrder }
    val wishOptions = wishes.filter { !it.done }
    val selectedWish = wishOptions.firstOrNull { it.id == selectedWishId }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(scroll),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            DreamsTab.entries.forEach { mode ->
                Button(
                    onClick = { tab = mode },
                    colors = androidx.compose.material3.ButtonDefaults.buttonColors(
                        containerColor = if (tab == mode) Color(0xFF1DB954) else Color(0xFF2A2A2A),
                        contentColor = if (tab == mode) Color.Black else Color.White
                    )
                ) { Text(mode.title) }
            }
        }

        if (tab == DreamsTab.GOALS) {
            if (!showAddGoalForm) {
                Button(
                    onClick = { showAddGoalForm = true },
                    modifier = Modifier.fillMaxWidth()
                ) { Text("Добавить новую цель") }
            } else {
                Card(colors = CardDefaults.cardColors(containerColor = Color(0xFF1A1A1A))) {
                    Column(Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("Новая цель", color = Color.White, style = MaterialTheme.typography.titleMedium)
                        OutlinedTextField(
                            value = newGoalText,
                            onValueChange = { newGoalText = it },
                            label = { Text("Текст цели") },
                            modifier = Modifier.fillMaxWidth()
                        )
                        if (newGoalReward.isNotBlank()) {
                            Text("Награда: $newGoalReward", color = Color(0xFF1DB954), fontSize = 12.sp)
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(onClick = { showRewardDialog = true }, modifier = Modifier.weight(1f)) { Text("Награда") }
                            Button(
                                enabled = newGoalText.isNotBlank(),
                                onClick = { showSectionDialog = true },
                                modifier = Modifier.weight(1f)
                            ) { Text("Сохранить цель") }
                        }
                        TextButton(
                            onClick = {
                                showAddGoalForm = false
                                showRewardDialog = false
                                showSectionDialog = false
                                rewardMenuExpanded = false
                                newGoalText = ""
                                newGoalReward = ""
                                selectedWishId = null
                            }
                        ) { Text("Отмена") }
                    }
                }
            }

            goalGroups.forEach { group ->
                val groupGoals = normalizedGoals
                    .filter { it.section == group.section }
                    .sortedWith(compareBy<GoalEntity> { it.sortOrder }.thenBy { it.id })
                GoalGroupBlock(
                    title = group.title,
                    section = group.section,
                    goals = groupGoals,
                    onComplete = { goal -> vm.archiveGoal(goal.id) },
                    onSave = vm::saveGoal,
                    onMoveToMonth = vm::moveGoalToSection,
                    onMoveBackFromMonth = vm::moveGoalBackFromMonth
                )
            }
        } else if (tab == DreamsTab.WISHES) {
            Card(colors = CardDefaults.cardColors(containerColor = Color(0xFF1A1A1A))) {
                Column(Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Новое желание", color = Color.White, style = MaterialTheme.typography.titleMedium)
                    OutlinedTextField(
                        value = newWishText,
                        onValueChange = { newWishText = it },
                        label = { Text("Моё желание") },
                        modifier = Modifier.fillMaxWidth()
                    )
                    Button(
                        enabled = newWishText.isNotBlank(),
                        onClick = {
                            vm.addGoal(LifeGameViewModel.GOAL_SECTION_WISH, newWishText)
                            newWishText = ""
                        }
                    ) { Text("Добавить желание") }
                }
            }

            if (wishes.isEmpty()) {
                Text("Желаний пока нет", color = Color(0xFFBDBDBD))
            } else {
                wishes.forEach { wish ->
                    Card(colors = CardDefaults.cardColors(containerColor = Color(0xFF1A1A1A))) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Checkbox(
                                checked = wish.done,
                                onCheckedChange = { done ->
                                    if (done) {
                                        vm.archiveGoal(wish.id)
                                    } else {
                                        vm.saveGoal(wish.copy(done = false, section = LifeGameViewModel.GOAL_SECTION_WISH))
                                    }
                                }
                            )
                            Text(
                                text = wish.text,
                                color = if (wish.done) Color(0xFF8F8F8F) else Color.White,
                                modifier = Modifier.weight(1f)
                            )
                            IconButton(onClick = { vm.deleteGoal(wish.id) }) {
                                Icon(Icons.Default.Delete, contentDescription = "delete wish", tint = Color(0xFFE04B4B))
                            }
                        }
                    }
                }
            }
        } else {
            Card(colors = CardDefaults.cardColors(containerColor = Color(0xFF1A1A1A))) {
                Column(Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Архив мечт и целей", color = Color.White, style = MaterialTheme.typography.titleMedium)
                    Text("Если отметили случайно, можно вернуть запись обратно.", color = Color(0xFFBDBDBD), fontSize = 12.sp)
                }
            }
            if (archivedGoals.isEmpty()) {
                Text("Архив пока пуст", color = Color(0xFFBDBDBD))
            } else {
                archivedGoals.forEach { goal ->
                    Card(colors = CardDefaults.cardColors(containerColor = Color(0xFF1A1A1A))) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Checkbox(
                                checked = true,
                                onCheckedChange = { checked ->
                                    if (!checked) vm.restoreGoalFromArchive(goal.id)
                                }
                            )
                            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(goal.text, color = Color(0xFF8F8F8F))
                                Text("Из раздела: ${goalSectionTitle(normalizeGoalSection(goal.previousSection))}", color = Color(0xFF7DB1FF), fontSize = 11.sp)
                                if (goal.reward.isNotBlank()) {
                                    Text("Награда: ${goal.reward}", color = Color(0xFF1DB954), fontSize = 12.sp)
                                }
                            }
                            TextButton(onClick = { vm.restoreGoalFromArchive(goal.id) }) {
                                Text("Вернуть")
                            }
                            IconButton(onClick = { vm.deleteGoal(goal.id) }) {
                                Icon(Icons.Default.Delete, contentDescription = "delete archived goal", tint = Color(0xFFE04B4B))
                            }
                        }
                    }
                }
            }
        }
    }

    if (showRewardDialog) {
        AlertDialog(
            onDismissRequest = {
                showRewardDialog = false
                rewardMenuExpanded = false
            },
            title = { Text("Награда для цели") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    ExposedDropdownMenuBox(
                        expanded = rewardMenuExpanded,
                        onExpandedChange = { rewardMenuExpanded = it }
                    ) {
                        OutlinedTextField(
                            value = selectedWish?.text ?: "Выбрать из желаний",
                            onValueChange = {},
                            readOnly = true,
                            label = { Text("Из желаний (опционально)") },
                            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = rewardMenuExpanded) },
                            modifier = Modifier.menuAnchor().fillMaxWidth()
                        )
                        ExposedDropdownMenu(expanded = rewardMenuExpanded, onDismissRequest = { rewardMenuExpanded = false }) {
                            DropdownMenuItem(
                                text = { Text("Без выбора") },
                                onClick = {
                                    selectedWishId = null
                                    rewardMenuExpanded = false
                                }
                            )
                            if (wishOptions.isEmpty()) {
                                DropdownMenuItem(text = { Text("Нет доступных желаний") }, onClick = { rewardMenuExpanded = false })
                            } else {
                                wishOptions.forEach { wish ->
                                    DropdownMenuItem(
                                        text = { Text(wish.text) },
                                        onClick = {
                                            selectedWishId = wish.id
                                            newGoalReward = wish.text
                                            rewardMenuExpanded = false
                                        }
                                    )
                                }
                            }
                        }
                    }
                    OutlinedTextField(
                        value = newGoalReward,
                        onValueChange = {
                            newGoalReward = it
                            if (selectedWish?.text != it) selectedWishId = null
                        },
                        label = { Text("Или вписать награду вручную") },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(onClick = { showRewardDialog = false }) { Text("Готово") }
            },
            dismissButton = {
                TextButton(onClick = {
                    showRewardDialog = false
                    rewardMenuExpanded = false
                }) { Text("Закрыть") }
            }
        )
    }

    if (showSectionDialog) {
        AlertDialog(
            onDismissRequest = { showSectionDialog = false },
            title = { Text("Куда сохранить цель?") },
            text = { Text("Выбери раздел для новой цели.") },
            confirmButton = {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    TextButton(onClick = {
                        vm.addGoal(section = LifeGameViewModel.GOAL_SECTION_SMALL, text = newGoalText, reward = newGoalReward)
                        showSectionDialog = false
                        showAddGoalForm = false
                        rewardMenuExpanded = false
                        newGoalText = ""
                        newGoalReward = ""
                        selectedWishId = null
                    }) { Text("Мелкая") }
                    TextButton(onClick = {
                        vm.addGoal(section = LifeGameViewModel.GOAL_SECTION_MONTH, text = newGoalText, reward = newGoalReward)
                        showSectionDialog = false
                        showAddGoalForm = false
                        rewardMenuExpanded = false
                        newGoalText = ""
                        newGoalReward = ""
                        selectedWishId = null
                    }) { Text("На месяц") }
                    TextButton(onClick = {
                        vm.addGoal(section = LifeGameViewModel.GOAL_SECTION_GLOBAL, text = newGoalText, reward = newGoalReward)
                        showSectionDialog = false
                        showAddGoalForm = false
                        rewardMenuExpanded = false
                        newGoalText = ""
                        newGoalReward = ""
                        selectedWishId = null
                    }) { Text("Глобальная") }
                }
            },
            dismissButton = {
                TextButton(onClick = { showSectionDialog = false }) { Text("Отмена") }
            }
        )
    }
}

@Composable
private fun GoalGroupBlock(
    title: String,
    section: String,
    goals: List<GoalEntity>,
    onComplete: (GoalEntity) -> Unit,
    onSave: (GoalEntity) -> Unit,
    onMoveToMonth: (Long, String) -> Unit,
    onMoveBackFromMonth: (Long) -> Unit
) {
    var actionGoal by remember { mutableStateOf<GoalEntity?>(null) }
    var editingGoal by remember { mutableStateOf<GoalEntity?>(null) }
    var editingText by remember { mutableStateOf("") }

    Card(colors = CardDefaults.cardColors(containerColor = Color(0xFF1A1A1A))) {
        Column(Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(title, color = Color.White, style = MaterialTheme.typography.titleMedium)
            if (goals.isEmpty()) {
                Text("Пока пусто", color = Color(0xFFBDBDBD))
            } else {
                goals.forEach { goal ->
                    Card(
                        colors = CardDefaults.cardColors(containerColor = Color(0xFF232323)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { actionGoal = goal }
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(10.dp),
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Text(goal.text, color = Color.White)
                        }
                    }
                }
            }
        }
    }

    actionGoal?.let { goal ->
        AlertDialog(
            onDismissRequest = { actionGoal = null },
            title = { Text("Действие с целью") },
            text = { Text(goal.text) },
            confirmButton = {
                TextButton(onClick = {
                    editingGoal = goal
                    editingText = goal.text
                    actionGoal = null
                }) { Text("Редактировать") }
            },
            dismissButton = {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    TextButton(onClick = {
                        onComplete(goal)
                        actionGoal = null
                    }) { Text("Выполнить") }
                    TextButton(onClick = { actionGoal = null }) { Text("Отмена") }
                }
            }
        )
    }

    editingGoal?.let { goal ->
        val normalizedSection = normalizeGoalSection(section)
        AlertDialog(
            onDismissRequest = { editingGoal = null },
            title = { Text("Редактирование цели") },
            text = {
                OutlinedTextField(
                    value = editingText,
                    onValueChange = { editingText = it },
                    label = { Text("Текст цели") },
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                Button(
                    enabled = editingText.isNotBlank(),
                    onClick = {
                        onSave(goal.copy(text = editingText.trim()))
                        editingGoal = null
                    }
                ) { Text("Сохранить") }
            },
            dismissButton = {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (normalizedSection != LifeGameViewModel.GOAL_SECTION_MONTH && normalizedSection != LifeGameViewModel.GOAL_SECTION_WISH) {
                        TextButton(onClick = {
                            onMoveToMonth(goal.id, LifeGameViewModel.GOAL_SECTION_MONTH)
                            editingGoal = null
                        }) { Text("В цели на месяц") }
                    }
                    if (normalizedSection == LifeGameViewModel.GOAL_SECTION_MONTH) {
                        TextButton(onClick = {
                            onMoveBackFromMonth(goal.id)
                            editingGoal = null
                        }) { Text("Вернуть обратно") }
                    }
                    TextButton(onClick = { editingGoal = null }) { Text("Отмена") }
                }
            }
        )
    }
}

private fun normalizeGoalSection(section: String): String {
    val key = section.trim().lowercase(Locale.getDefault())
    return when {
        "жел" in key || "wish" in key -> LifeGameViewModel.GOAL_SECTION_WISH
        "арх" in key || "archive" in key -> LifeGameViewModel.GOAL_SECTION_ARCHIVE
        "мел" in key || "small" in key -> LifeGameViewModel.GOAL_SECTION_SMALL
        "месяц" in key || "month" in key -> LifeGameViewModel.GOAL_SECTION_MONTH
        "глоб" in key || "global" in key -> LifeGameViewModel.GOAL_SECTION_GLOBAL
        key.isBlank() -> LifeGameViewModel.GOAL_SECTION_GLOBAL
        else -> LifeGameViewModel.GOAL_SECTION_GLOBAL
    }
}

private fun goalSectionTitle(section: String): String = when (section) {
    LifeGameViewModel.GOAL_SECTION_SMALL -> "мелкие"
    LifeGameViewModel.GOAL_SECTION_MONTH -> "на этот месяц"
    LifeGameViewModel.GOAL_SECTION_GLOBAL -> "глобальные"
    LifeGameViewModel.GOAL_SECTION_WISH -> "желания"
    LifeGameViewModel.GOAL_SECTION_ARCHIVE -> "архив"
    else -> "глобальные"
}

@Composable
private fun MeScreen(state: UiState, vm: LifeGameViewModel) {
    MeModernScreen(state = state, vm = vm)
}

@Composable
private fun AiAdviceDraftScreen(state: UiState, vm: LifeGameViewModel) {
    val promptDrafts = remember(state) { buildAiPromptDrafts(state) }
    val clipboardManager = LocalClipboardManager.current
    var copiedKey by rememberSaveable { mutableStateOf("") }
    var showPrompts by rememberSaveable { mutableStateOf(false) }
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Card(
            colors = CardDefaults.cardColors(containerColor = Color(0xFF1A1A1A)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text("Промпты для модели", color = Color.White, fontWeight = FontWeight.SemiBold)
                Text(
                    "Сначала запускаем аналитические промпты по доменам, затем их ответы вставляем в финальный коуч-промпт.",
                    color = Color(0xFFBDBDBD)
                )
                Button(onClick = { showPrompts = !showPrompts }) {
                    Text(if (showPrompts) "Скрыть промпты" else "Показать промпты")
                }
                Button(
                    onClick = {
                        val all = promptDrafts.joinToString(separator = "\n\n====================\n\n") {
                            "${it.title}\n\n${it.text}"
                        }
                        clipboardManager.setText(AnnotatedString(all))
                        copiedKey = "__all__"
                    }
                ) {
                    Text(if (copiedKey == "__all__") "Все промпты скопированы" else "Скопировать все промпты")
                }
            }
        }
        promptDrafts.forEach { draft ->
            val response = state.aiAdviceResponses[draft.key].orEmpty()
            val loading = state.aiAdviceLoadingKeys.contains(draft.key)
            Card(
                colors = CardDefaults.cardColors(containerColor = Color(0xFF1A1A1A)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(draft.title, color = Color.White, fontWeight = FontWeight.SemiBold)
                    Button(
                        enabled = !loading,
                        onClick = { vm.requestAiAdvice(draft.key, draft.text) }
                    ) {
                        Text(if (loading) "Получаем ответ..." else "Получить ответ")
                    }
                    Button(
                        onClick = {
                            clipboardManager.setText(AnnotatedString(draft.text))
                            copiedKey = draft.title
                        }
                    ) {
                        Text(if (copiedKey == draft.title) "Скопировано" else "Скопировать")
                    }
                    if (response.isNotBlank()) {
                        Text("Ответ модели:", color = Color(0xFF9BE7B1), fontWeight = FontWeight.SemiBold)
                        Text(response, color = Color(0xFFDCE8F5))
                    }
                    if (showPrompts) {
                        Text("Промпт:", color = Color(0xFFBDBDBD))
                        Text(draft.text, color = Color(0xFFDCE8F5))
                    }
                }
            }
        }
    }
}

private data class AiPromptDraft(
    val key: String,
    val title: String,
    val text: String
)

private fun buildAiPromptDrafts(state: UiState): List<AiPromptDraft> = listOf(
    AiPromptDraft("time", "1) Аналитик времени", buildTimeAnalysisPrompt(state)),
    AiPromptDraft("finance", "2) Аналитик финансов", buildFinanceAnalysisPrompt(state)),
    AiPromptDraft("habits", "3) Аналитик привычек", buildHabitsAnalysisPrompt(state)),
    AiPromptDraft("tasks", "4) Аналитик задач", buildTasksAnalysisPrompt(state)),
    AiPromptDraft("final", "5) Финальный коуч", buildAiAdviceDraftPrompt(state))
)

private fun buildTimeAnalysisPrompt(state: UiState): String {
    val today = LocalDate.now()
    val start = today.minusDays(29)
    val entries = state.timeEntries.filter { isDateInRange(it.date, start, today) }
    val totalMinutes = entries.sumOf { (it.endMinute - it.startMinute).coerceAtLeast(0) }
    val byActivity = entries
        .groupBy { it.activity.trim().ifBlank { "(без названия)" } }
        .mapValues { (_, rows) -> rows.sumOf { (it.endMinute - it.startMinute).coerceAtLeast(0) } }
        .toList()
        .sortedByDescending { it.second }
        .take(12)
    val byDay = entries
        .groupBy { it.date }
        .mapValues { (_, rows) -> rows.sumOf { (it.endMinute - it.startMinute).coerceAtLeast(0) } }
    val avgMinutesPerDay = if (byDay.isEmpty()) 0 else byDay.values.sum() / byDay.size
    val activityTimeWindows = entries
        .groupBy { it.activity.trim().ifBlank { "(без названия)" } }
        .mapValues { (_, rows) ->
            val avgStart = rows.map { it.startMinute }.average().toInt().coerceIn(0, 1439)
            val avgEnd = rows.map { it.endMinute }.average().toInt().coerceIn(1, 1440)
            avgStart to avgEnd
        }
    val recentDaysTimeline = entries
        .groupBy { it.date }
        .toList()
        .sortedByDescending { it.first }
        .take(7)
    return buildString {
        appendLine("Ты аналитик времени.")
        appendLine("Задача: по данным ниже собрать \"средний день\", выделить полезные/нейтральные/вредные активности и дать краткую выжимку.")
        appendLine("Нужен структурированный ответ:")
        appendLine("1) Средний день (по блокам времени)")
        appendLine("2) Топ полезных активностей")
        appendLine("3) Топ неэффективных активностей")
        appendLine("4) 3 предложения, как улучшить день без перегруза")
        appendLine()
        appendLine("Данные за последние 30 дней (до ${today}):")
        appendLine("- Заполнено времени: ${formatMinutesAsHours(totalMinutes)}")
        appendLine("- Среднее заполнение в день: ${formatMinutesAsHours(avgMinutesPerDay)}")
        appendLine("- Активности:")
        if (byActivity.isEmpty()) {
            appendLine("  нет данных")
        } else {
            byActivity.forEachIndexed { index, pair ->
                val window = activityTimeWindows[pair.first]
                val windowText = window?.let { "${formatMinuteClock(it.first)}-${formatMinuteClock(it.second)}" } ?: "время не определено"
                appendLine("  ${index + 1}. ${pair.first}: ${formatMinutesAsHours(pair.second)} (чаще: $windowText)")
            }
        }
        appendLine("- Таймлайн последних 7 дней:")
        if (recentDaysTimeline.isEmpty()) {
            appendLine("  нет данных")
        } else {
            recentDaysTimeline.forEach { (date, rows) ->
                val timeline = rows
                    .sortedBy { it.startMinute }
                    .joinToString("; ") { "${formatMinuteClock(it.startMinute)}-${formatMinuteClock(it.endMinute)} ${it.activity.trim().ifBlank { "(без названия)" }}" }
                appendLine("  $date: $timeline")
            }
        }
    }
}

private fun buildFinanceAnalysisPrompt(state: UiState): String {
    val ym = state.currentMonthId
        .takeIf { it.isNotBlank() }
        ?.let { runCatching { YearMonth.parse(it) }.getOrNull() }
        ?: YearMonth.now()
    val income = state.incomes.filterNot { it.skipInIncome }.sumOf { it.amount }
    val expense = state.expenses.sumOf { it.amount }
    val (mandatoryTotal, mandatoryRows) = calculateRemainingMandatoryPayments(state, ym)
    val monthlyHistory = state.months
        .mapNotNull { month ->
            val monthYm = runCatching { YearMonth.parse(month.id) }.getOrNull() ?: return@mapNotNull null
            val monthIncome = if (month.id == state.currentMonthId) income else month.incomeFact
            val monthExpense = if (month.id == state.currentMonthId) expense else month.expenseFact
            if (monthIncome == 0.0 && monthExpense == 0.0) return@mapNotNull null
            Triple(monthYm, monthIncome, monthExpense)
        }
        .sortedByDescending { it.first }
        .take(12)
    val incomeOps = state.incomes
        .filterNot { it.skipInIncome }
        .sortedByDescending { it.date }
        .take(20)
    val expenseOps = state.expenses
        .sortedByDescending { it.date }
        .take(20)
    val today = LocalDate.now()
    val last7Start = today.minusDays(6)
    val prev7Start = today.minusDays(13)
    val prev7End = today.minusDays(7)
    val last30Start = today.minusDays(29)
    val prev30Start = today.minusDays(59)
    val prev30End = today.minusDays(30)
    val income7 = state.incomes.filterNot { it.skipInIncome }.filter { isDateInRange(it.date, last7Start, today) }.sumOf { it.amount }
    val incomePrev7 = state.incomes.filterNot { it.skipInIncome }.filter { isDateInRange(it.date, prev7Start, prev7End) }.sumOf { it.amount }
    val expense7 = state.expenses.filter { isDateInRange(it.date, last7Start, today) }.sumOf { it.amount }
    val expensePrev7 = state.expenses.filter { isDateInRange(it.date, prev7Start, prev7End) }.sumOf { it.amount }
    val income30 = state.incomes.filterNot { it.skipInIncome }.filter { isDateInRange(it.date, last30Start, today) }.sumOf { it.amount }
    val incomePrev30 = state.incomes.filterNot { it.skipInIncome }.filter { isDateInRange(it.date, prev30Start, prev30End) }.sumOf { it.amount }
    val expense30 = state.expenses.filter { isDateInRange(it.date, last30Start, today) }.sumOf { it.amount }
    val expensePrev30 = state.expenses.filter { isDateInRange(it.date, prev30Start, prev30End) }.sumOf { it.amount }
    return buildString {
        appendLine("Ты финансовый аналитик.")
        appendLine("Оцени риск кассового разрыва и обязательные платежи.")
        appendLine("Ответ структурой:")
        appendLine("1) Финансовое состояние и динамика")
        appendLine("2) Критичные даты обязательных платежей")
        appendLine("3) Приоритетный план действий на 7 дней")
        appendLine()
        appendLine("Месяц: ${ym}")
        appendLine("- Доходы: ${"%.2f".format(Locale.US, income)}")
        appendLine("- Расходы: ${"%.2f".format(Locale.US, expense)}")
        appendLine("- Остаток: ${"%.2f".format(Locale.US, income - expense)}")
        appendLine("- История по месяцам (доход/расход):")
        if (monthlyHistory.isEmpty()) {
            appendLine("  нет данных")
        } else {
            monthlyHistory.forEachIndexed { index, row ->
                appendLine("  ${index + 1}. ${row.first}: доход=${"%.2f".format(Locale.US, row.second)}, расход=${"%.2f".format(Locale.US, row.third)}")
            }
        }
        appendLine("- История доходов (операции текущего месяца):")
        if (incomeOps.isEmpty()) {
            appendLine("  нет данных")
        } else {
            incomeOps.forEachIndexed { index, row ->
                appendLine("  ${index + 1}. ${row.date}: ${row.name} -> ${"%.2f".format(Locale.US, row.amount)}")
            }
        }
        appendLine("- История расходов (операции текущего месяца):")
        if (expenseOps.isEmpty()) {
            appendLine("  нет данных")
        } else {
            expenseOps.forEachIndexed { index, row ->
                appendLine("  ${index + 1}. ${row.date}: ${row.category} -> ${"%.2f".format(Locale.US, row.amount)}")
            }
        }
        appendLine("- Динамика по фактическим операциям:")
        appendLine("  7 дней доход: ${"%.2f".format(Locale.US, income7)} (${trendSummary(income7, incomePrev7, higherIsBetter = true)})")
        appendLine("  7 дней расход: ${"%.2f".format(Locale.US, expense7)} (${trendSummary(expense7, expensePrev7, higherIsBetter = false)})")
        appendLine("  30 дней доход: ${"%.2f".format(Locale.US, income30)} (${trendSummary(income30, incomePrev30, higherIsBetter = true)})")
        appendLine("  30 дней расход: ${"%.2f".format(Locale.US, expense30)} (${trendSummary(expense30, expensePrev30, higherIsBetter = false)})")
        appendLine("- Остаток обязательных платежей: ${"%.2f".format(Locale.US, mandatoryTotal)}")
        appendLine("- Что осталось оплатить:")
        if (mandatoryRows.isEmpty()) {
            appendLine("  все обязательные платежи закрыты")
        } else {
            mandatoryRows.forEachIndexed { index, row ->
                appendLine("  ${index + 1}. ${row.first}: ${row.second} -> ${"%.2f".format(Locale.US, row.third)}")
            }
        }
    }
}

private fun buildHabitsAnalysisPrompt(state: UiState): String {
    val today = LocalDate.now()
    val last7Start = today.minusDays(6)
    val prev7Start = today.minusDays(13)
    val prev7End = today.minusDays(7)
    val last30Start = today.minusDays(29)
    val prev30Start = today.minusDays(59)
    val prev30End = today.minusDays(30)
    val logs7 = state.habitLogs.count { isDateInRange(it.doneDate, last7Start, today) }
    val logsPrev7 = state.habitLogs.count { isDateInRange(it.doneDate, prev7Start, prev7End) }
    val logs30 = state.habitLogs.count { isDateInRange(it.doneDate, last30Start, today) }
    val logsPrev30 = state.habitLogs.count { isDateInRange(it.doneDate, prev30Start, prev30End) }
    val wim7 = state.wimHofSessions.count { isDateInRange(it.date, last7Start, today) }
    val wimPrev7 = state.wimHofSessions.count { isDateInRange(it.date, prev7Start, prev7End) }
    val wim30 = state.wimHofSessions.count { isDateInRange(it.date, last30Start, today) }
    val wimPrev30 = state.wimHofSessions.count { isDateInRange(it.date, prev30Start, prev30End) }
    val cold7 = state.coldShowerLogs.count { isDateInRange(it.date, last7Start, today) }
    val coldPrev7 = state.coldShowerLogs.count { isDateInRange(it.date, prev7Start, prev7End) }
    val cold30 = state.coldShowerLogs.count { isDateInRange(it.date, last30Start, today) }
    val coldPrev30 = state.coldShowerLogs.count { isDateInRange(it.date, prev30Start, prev30End) }
    val topHabits = state.habits
        .filter { !it.archived }
        .map { habit ->
            val count7 = state.habitLogs.count { it.habitId == habit.id && isDateInRange(it.doneDate, last7Start, today) }
            val count30 = state.habitLogs.count { it.habitId == habit.id && isDateInRange(it.doneDate, last30Start, today) }
            Triple(habit.title, count7, count30)
        }
        .sortedByDescending { it.third }
        .take(10)
    return buildString {
        appendLine("Ты аналитик привычек и восстановления.")
        appendLine("Определи: где прогресс, где просадки, какие 2 привычки усилить в первую очередь.")
        appendLine("Ответ:")
        appendLine("1) Диагноз привычек")
        appendLine("2) Риски срыва")
        appendLine("3) 2 фокус-привычки с простым протоколом на неделю")
        appendLine()
        appendLine("Данные:")
        appendLine("- Активных привычек: ${state.habits.count { !it.archived }}")
        appendLine("- Логов привычек за 7 дней: $logs7 (${trendSummary(logs7.toDouble(), logsPrev7.toDouble(), higherIsBetter = true)})")
        appendLine("- Логов привычек за 30 дней: $logs30 (${trendSummary(logs30.toDouble(), logsPrev30.toDouble(), higherIsBetter = true)})")
        appendLine("- Wim Hof: 7 дней=$wim7 (${trendSummary(wim7.toDouble(), wimPrev7.toDouble(), higherIsBetter = true)}), 30 дней=$wim30 (${trendSummary(wim30.toDouble(), wimPrev30.toDouble(), higherIsBetter = true)})")
        appendLine("- Холодный душ: 7 дней=$cold7 (${trendSummary(cold7.toDouble(), coldPrev7.toDouble(), higherIsBetter = true)}), 30 дней=$cold30 (${trendSummary(cold30.toDouble(), coldPrev30.toDouble(), higherIsBetter = true)})")
        appendLine("- По привычкам (топ):")
        if (topHabits.isEmpty()) {
            appendLine("  нет данных")
        } else {
            topHabits.forEachIndexed { index, row ->
                appendLine("  ${index + 1}. ${row.first}: 7д=${row.second}, 30д=${row.third}")
            }
        }
        appendLine("- Системная статистика: active=${state.habitStats.activeHabits}, doneToday=${state.habitStats.completedToday}, dueToday=${state.habitStats.dueToday}, completionRateToday=${state.habitStats.completionRateToday}%")
    }
}

private fun buildTasksAnalysisPrompt(state: UiState): String {
    val today = LocalDate.now()
    val last7Start = today.minusDays(6)
    val prev7Start = today.minusDays(13)
    val prev7End = today.minusDays(7)
    val nowMillis = System.currentTimeMillis()
    val completed7 = state.todoTasks.count { it.isDone && isMillisInRange(it.completedAtMillis, last7Start, today) }
    val completedPrev7 = state.todoTasks.count { it.isDone && isMillisInRange(it.completedAtMillis, prev7Start, prev7End) }
    val overdue = state.todoTasks.count { !it.isDone && (it.deadlineAtMillis ?: Long.MAX_VALUE) < nowMillis }
    val categoryById = state.taskCategories.associate { it.id to it.name }
    val recentDoneTasks = state.todoTasks
        .filter { it.isDone && isMillisInRange(it.completedAtMillis, today.minusDays(29), today) }
        .sortedByDescending { it.completedAtMillis ?: 0L }
        .take(30)
    val openTasks = state.todoTasks
        .filterNot { it.isDone }
        .sortedWith(compareBy<TodoTaskEntity> { it.deadlineAtMillis ?: Long.MAX_VALUE }.thenBy { it.createdAtMillis })
        .take(30)
    val completedByCategory = recentDoneTasks.groupBy { categoryById[it.categoryId].orEmpty().ifBlank { "(без категории)" } }
        .mapValues { (_, rows) -> rows.size }
        .toList()
        .sortedByDescending { it.second }
    val openByCategory = openTasks.groupBy { categoryById[it.categoryId].orEmpty().ifBlank { "(без категории)" } }
        .mapValues { (_, rows) -> rows.size }
        .toList()
        .sortedByDescending { it.second }
    val wishGoals = state.goals
        .filter { normalizeGoalSection(it.section) == LifeGameViewModel.GOAL_SECTION_WISH && !it.done }
        .map { it.text.trim() }
        .filter { it.isNotBlank() }
        .take(10)
    return buildString {
        appendLine("Ты аналитик задач и личной продуктивности.")
        appendLine("Найди узкие места в выполнении задач с учетом желаний пользователя и предложи реалистичный план на неделю.")
        appendLine("Ответ:")
        appendLine("1) Узкие места")
        appendLine("2) Что прекратить делать")
        appendLine("3) План выполнения на 7 дней с учетом желаний")
        appendLine()
        appendLine("Данные:")
        appendLine("- Всего задач: ${state.todoTasks.size}")
        appendLine("- Выполнено: ${state.todoTasks.count { it.isDone }}")
        appendLine("- Просрочено: $overdue")
        appendLine("- Выполнено за 7 дней: $completed7 (${trendSummary(completed7.toDouble(), completedPrev7.toDouble(), higherIsBetter = true)})")
        appendLine("- Системная статистика: total=${state.taskStats.total}, completed=${state.taskStats.completed}, open=${state.taskStats.open}, overdue=${state.taskStats.overdue}, completionRate=${state.taskStats.completionRate}%")
        appendLine("- Выполненные задачи (последние 30 дней):")
        if (recentDoneTasks.isEmpty()) {
            appendLine("  нет данных")
        } else {
            recentDoneTasks.forEachIndexed { index, task ->
                val category = categoryById[task.categoryId].orEmpty().ifBlank { "(без категории)" }
                val doneDate = task.completedAtMillis?.let { formatMillisAsDate(it) } ?: "дата неизвестна"
                appendLine("  ${index + 1}. [$category] ${task.title} (выполнено: $doneDate)")
            }
        }
        appendLine("- Выполненные по категориям:")
        if (completedByCategory.isEmpty()) {
            appendLine("  нет данных")
        } else {
            completedByCategory.forEachIndexed { index, row ->
                appendLine("  ${index + 1}. ${row.first}: ${row.second}")
            }
        }
        appendLine("- Открытые задачи (остаток):")
        if (openTasks.isEmpty()) {
            appendLine("  открытых задач нет")
        } else {
            openTasks.forEachIndexed { index, task ->
                val category = categoryById[task.categoryId].orEmpty().ifBlank { "(без категории)" }
                val deadline = task.deadlineAtMillis?.let { formatMillisAsDate(it) } ?: "без дедлайна"
                appendLine("  ${index + 1}. [$category] ${task.title} (дедлайн: $deadline)")
            }
        }
        appendLine("- Открытые по категориям:")
        if (openByCategory.isEmpty()) {
            appendLine("  нет данных")
        } else {
            openByCategory.forEachIndexed { index, row ->
                appendLine("  ${index + 1}. ${row.first}: ${row.second}")
            }
        }
        appendLine("- Желания пользователя:")
        if (wishGoals.isEmpty()) {
            appendLine("  нет заполненных желаний")
        } else {
            wishGoals.forEachIndexed { index, wish ->
                appendLine("  ${index + 1}. $wish")
            }
        }
    }
}

private fun buildAiAdviceDraftPrompt(state: UiState): String {
    val nowMillis = System.currentTimeMillis()
    val today = LocalDate.now()
    val last7Start = today.minusDays(6)
    val prev7Start = today.minusDays(13)
    val prev7End = today.minusDays(7)
    val last30Start = today.minusDays(29)
    val prev30Start = today.minusDays(59)
    val prev30End = today.minusDays(30)
    val completedToday = state.todoTasks.count { it.isDone && isMillisToday(it.completedAtMillis, today) }
    val overdueTasks = state.todoTasks.count {
        !it.isDone && (it.deadlineAtMillis ?: Long.MAX_VALUE) < nowMillis
    }

    val incomeTotal = state.incomes.filterNot { it.skipInIncome }.sumOf { it.amount }
    val expenseTotal = state.expenses.sumOf { it.amount }
    val topExpenseCategories = state.expenses
        .groupBy { it.category.trim().ifBlank { "(без категории)" } }
        .mapValues { (_, rows) -> rows.sumOf { it.amount } }
        .toList()
        .sortedByDescending { it.second }
        .take(5)
    val currentYearMonth = state.currentMonthId
        .takeIf { it.isNotBlank() }
        ?.let { runCatching { YearMonth.parse(it) }.getOrNull() }
        ?: YearMonth.now()
    val expenseByCategoryRemainingPool = state.expenses
        .groupBy { it.category.trim().lowercase(Locale.getDefault()) }
        .mapValues { (_, rows) -> rows.sumOf { it.amount }.coerceAtLeast(0.0) }
        .toMutableMap()
    val mandatoryPaymentRemainingRows = state.monthlyPayments
        .sortedWith(compareBy<MonthlyPaymentEntity> { it.dayOfMonth }.thenBy { paymentCategoryKey(it).lowercase(Locale.getDefault()) })
        .map { payment ->
            val categoryKey = paymentCategoryKey(payment).trim().lowercase(Locale.getDefault())
            val paidPool = expenseByCategoryRemainingPool[categoryKey] ?: 0.0
            val covered = min(payment.amount.coerceAtLeast(0.0), paidPool)
            val remaining = (payment.amount - covered).coerceAtLeast(0.0)
            expenseByCategoryRemainingPool[categoryKey] = (paidPool - covered).coerceAtLeast(0.0)
            Triple(
                currentYearMonth.atDay(payment.dayOfMonth.coerceIn(1, currentYearMonth.lengthOfMonth())),
                paymentCategoryKey(payment),
                remaining
            )
        }
        .filter { it.third > 0.0 }
    val mandatoryRemainingTotal = mandatoryPaymentRemainingRows.sumOf { it.third }

    val timeEntriesLast30 = state.timeEntries.filter { isDateInRange(it.date, last30Start, today) }
    val timeEntriesPrev30 = state.timeEntries.filter { isDateInRange(it.date, prev30Start, prev30End) }
    val timeEntriesLast7 = state.timeEntries.filter { isDateInRange(it.date, last7Start, today) }
    val timeEntriesPrev7 = state.timeEntries.filter { isDateInRange(it.date, prev7Start, prev7End) }
    val timeMinutesLast30 = timeEntriesLast30.sumOf { (it.endMinute - it.startMinute).coerceAtLeast(0) }
    val timeMinutesPrev30 = timeEntriesPrev30.sumOf { (it.endMinute - it.startMinute).coerceAtLeast(0) }
    val timeMinutesLast7 = timeEntriesLast7.sumOf { (it.endMinute - it.startMinute).coerceAtLeast(0) }
    val timeMinutesPrev7 = timeEntriesPrev7.sumOf { (it.endMinute - it.startMinute).coerceAtLeast(0) }
    val topActivities = timeEntriesLast30
        .groupBy { it.activity.trim().ifBlank { "(без названия)" } }
        .mapValues { (_, rows) -> rows.sumOf { (it.endMinute - it.startMinute).coerceAtLeast(0) } }
        .toList()
        .sortedByDescending { it.second }
        .take(6)

    val activeHabits = state.habits.count { !it.archived }
    val habitLogsLast7 = state.habitLogs.count { isDateInRange(it.doneDate, last7Start, today) }
    val habitLogsPrev7 = state.habitLogs.count { isDateInRange(it.doneDate, prev7Start, prev7End) }
    val habitLogsLast30 = state.habitLogs.count { isDateInRange(it.doneDate, last30Start, today) }
    val habitLogsPrev30 = state.habitLogs.count { isDateInRange(it.doneDate, prev30Start, prev30End) }
    val wimHofSessionsLast30 = state.wimHofSessions.count { isDateInRange(it.date, last30Start, today) }
    val wimHofSessionsPrev30 = state.wimHofSessions.count { isDateInRange(it.date, prev30Start, prev30End) }
    val coldShowerLast30 = state.coldShowerLogs.count { isDateInRange(it.date, last30Start, today) }
    val coldShowerPrev30 = state.coldShowerLogs.count { isDateInRange(it.date, prev30Start, prev30End) }
    val goalsOpen = state.goals.count { !it.done }
    val goalsDone = state.goals.count { it.done }
    val openGoalsBySection = state.goals
        .filterNot { it.done }
        .groupBy { normalizeGoalSection(it.section) }
        .mapValues { (_, rows) -> rows.take(4).map { it.text.trim() }.filter { it.isNotBlank() } }

    val completedTasksLast7 = state.todoTasks.count { it.isDone && isMillisInRange(it.completedAtMillis, last7Start, today) }
    val completedTasksPrev7 = state.todoTasks.count { it.isDone && isMillisInRange(it.completedAtMillis, prev7Start, prev7End) }
    val completedTasksLast30 = state.todoTasks.count { it.isDone && isMillisInRange(it.completedAtMillis, last30Start, today) }
    val completedTasksPrev30 = state.todoTasks.count { it.isDone && isMillisInRange(it.completedAtMillis, prev30Start, prev30End) }

    val achievementsLast30 = state.achievements.count { isMillisInRange(it.achievedAtMillis, last30Start, today) }
    val achievementsPrev30 = state.achievements.count { isMillisInRange(it.achievedAtMillis, prev30Start, prev30End) }
    val visionText = state.meVision?.text?.trim().orEmpty()
    val currentIdentityItems = state.meCurrentItems
        .filter { it.isActive }
        .map { it.text.trim() }
        .filter { it.isNotBlank() }
        .take(8)

    return buildString {
        appendLine("Ты персональный AI-коуч по продуктивности и балансу жизни.")
        appendLine("Дай 5 коротких, конкретных советов на сегодня и на ближайшую неделю.")
        appendLine("Каждый совет ОБЯЗАТЕЛЬНО должен опираться на факты ниже и быть связан с целями пользователя.")
        appendLine("Формат каждого совета строго:")
        appendLine("1) Проблема/возможность (ссылка на метрику)")
        appendLine("2) Действие на сегодня (очень конкретно, до 30-60 минут)")
        appendLine("3) Действие на неделю")
        appendLine("4) Как измерить результат (метрика и целевое значение)")
        appendLine("5) С какой целью/мечтой это связано")
        appendLine()
        appendLine("Срез данных пользователя (на ${today}):")
        appendLine()
        appendLine("1) Кто пользователь и чего хочет")
        appendLine("- Дней использования приложения: ${state.appUsageDays}")
        appendLine("- Видение себя/жизни: ${if (visionText.isBlank()) "не заполнено" else visionText}")
        appendLine("- Текущая идентичность и фокус:")
        if (currentIdentityItems.isEmpty()) {
            appendLine("  нет данных")
        } else {
            currentIdentityItems.forEachIndexed { index, item ->
                appendLine("  ${index + 1}. $item")
            }
        }
        appendLine("- Открытые цели по разделам:")
        if (openGoalsBySection.isEmpty()) {
            appendLine("  нет данных")
        } else {
            openGoalsBySection.forEach { (section, goals) ->
                appendLine("  ${goalSectionTitle(section)}:")
                if (goals.isEmpty()) {
                    appendLine("    нет текста целей")
                } else {
                    goals.forEachIndexed { index, text ->
                        appendLine("    ${index + 1}. $text")
                    }
                }
            }
        }
        appendLine()
        appendLine("2) Задачи")
        appendLine("- Всего todo: ${state.todoTasks.size}")
        appendLine("- Выполнено: ${state.todoTasks.count { it.isDone }}")
        appendLine("- Выполнено сегодня: $completedToday")
        appendLine("- Просрочено: $overdueTasks")
        appendLine("- Выполнено за 7 дней: $completedTasksLast7 (${trendSummary(completedTasksLast7.toDouble(), completedTasksPrev7.toDouble(), higherIsBetter = true)})")
        appendLine("- Выполнено за 30 дней: $completedTasksLast30 (${trendSummary(completedTasksLast30.toDouble(), completedTasksPrev30.toDouble(), higherIsBetter = true)})")
        appendLine("- Статистика задач (системная): всего=${state.taskStats.total}, выполнено=${state.taskStats.completed}, открыто=${state.taskStats.open}, просрочено=${state.taskStats.overdue}, completionRate=${state.taskStats.completionRate}%")
        appendLine()
        appendLine("3) Время")
        appendLine("- Заполнено времени: ${formatMinutesAsHours(timeMinutesLast30)}")
        appendLine("- 7 дней: ${formatMinutesAsHours(timeMinutesLast7)} (${trendSummary(timeMinutesLast7.toDouble(), timeMinutesPrev7.toDouble(), higherIsBetter = true)})")
        appendLine("- 30 дней: ${formatMinutesAsHours(timeMinutesLast30)} (${trendSummary(timeMinutesLast30.toDouble(), timeMinutesPrev30.toDouble(), higherIsBetter = true)})")
        appendLine("- Топ активностей:")
        if (topActivities.isEmpty()) {
            appendLine("  нет данных")
        } else {
            topActivities.forEachIndexed { index, pair ->
                appendLine("  ${index + 1}. ${pair.first}: ${formatMinutesAsHours(pair.second)}")
            }
        }
        appendLine()
        appendLine("4) Финансы")
        appendLine("- Доходы: ${"%.2f".format(Locale.US, incomeTotal)}")
        appendLine("- Расходы: ${"%.2f".format(Locale.US, expenseTotal)}")
        appendLine("- Остаток (доход-расход): ${"%.2f".format(Locale.US, incomeTotal - expenseTotal)}")
        appendLine("- Общие накопления: ${"%.2f".format(Locale.US, state.totalSavings)}")
        appendLine("- Остаток обязательных платежей в ${currentYearMonth.month.getDisplayName(java.time.format.TextStyle.FULL, Locale("ru"))} ${currentYearMonth.year}: ${"%.2f".format(Locale.US, mandatoryRemainingTotal)}")
        appendLine("- Обязательные платежи к датам (что осталось оплатить):")
        if (mandatoryPaymentRemainingRows.isEmpty()) {
            appendLine("  все запланированные обязательные платежи в этом месяце закрыты")
        } else {
            mandatoryPaymentRemainingRows.take(12).forEachIndexed { index, (dueDate, categoryName, remaining) ->
                val status = if (dueDate.isBefore(today)) "просрочено" else "до срока"
                appendLine("  ${index + 1}. ${dueDate}: ${categoryName.ifBlank { "(без категории)" }} -> осталось ${"%.2f".format(Locale.US, remaining)} ($status)")
            }
        }
        appendLine("- Топ категорий расходов:")
        if (topExpenseCategories.isEmpty()) {
            appendLine("  нет данных")
        } else {
            topExpenseCategories.forEachIndexed { index, pair ->
                appendLine("  ${index + 1}. ${pair.first}: ${"%.2f".format(Locale.US, pair.second)}")
            }
        }
        appendLine()
        appendLine("5) Привычки и здоровье")
        appendLine("- Активных привычек: $activeHabits")
        appendLine("- Выполнений привычек: 7 дней=$habitLogsLast7 (${trendSummary(habitLogsLast7.toDouble(), habitLogsPrev7.toDouble(), higherIsBetter = true)}), 30 дней=$habitLogsLast30 (${trendSummary(habitLogsLast30.toDouble(), habitLogsPrev30.toDouble(), higherIsBetter = true)})")
        appendLine("- Wim Hof сессий (30 дней): $wimHofSessionsLast30 (${trendSummary(wimHofSessionsLast30.toDouble(), wimHofSessionsPrev30.toDouble(), higherIsBetter = true)})")
        appendLine("- Холодных душей (30 дней): $coldShowerLast30 (${trendSummary(coldShowerLast30.toDouble(), coldShowerPrev30.toDouble(), higherIsBetter = true)})")
        appendLine("- Статистика привычек (системная): active=${state.habitStats.activeHabits}, doneToday=${state.habitStats.completedToday}, dueToday=${state.habitStats.dueToday}, logs30=${state.habitStats.logsLast30Days}, completionRateToday=${state.habitStats.completionRateToday}%")
        appendLine()
        appendLine("6) Цели и достижения")
        appendLine("- Открытых: $goalsOpen")
        appendLine("- Выполненных: $goalsDone")
        appendLine("- Достижений за 30 дней: $achievementsLast30 (${trendSummary(achievementsLast30.toDouble(), achievementsPrev30.toDouble(), higherIsBetter = true)})")
        appendLine()
        appendLine("Важно для ответа:")
        appendLine("- Никакой воды и общих фраз.")
        appendLine("- Если данных не хватает, честно укажи пробел и предложи, что начать логировать.")
        appendLine("- В приоритете советы, которые приближают к мечтам и открытым целям пользователя.")
    }
}

private fun isMillisToday(millis: Long?, today: LocalDate): Boolean {
    if (millis == null) return false
    return runCatching {
        val date = Instant.ofEpochMilli(millis).atZone(ZoneId.systemDefault()).toLocalDate()
        date == today
    }.getOrDefault(false)
}

private fun formatMinutesAsHours(minutes: Int): String {
    val safe = minutes.coerceAtLeast(0)
    val hours = safe / 60.0
    return "%.1f ч".format(Locale.US, hours)
}

private fun formatMinuteClock(minute: Int): String {
    val safe = minute.coerceIn(0, 1440)
    val h = (safe / 60).coerceIn(0, 23)
    val m = safe % 60
    return "%02d:%02d".format(h, m)
}

private fun formatMillisAsDate(millis: Long): String {
    return runCatching {
        Instant.ofEpochMilli(millis)
            .atZone(ZoneId.systemDefault())
            .toLocalDate()
            .toString()
    }.getOrDefault("-")
}

private fun isDateInRange(rawDate: String, start: LocalDate, end: LocalDate): Boolean {
    val date = runCatching { LocalDate.parse(rawDate) }.getOrNull() ?: return false
    return !date.isBefore(start) && !date.isAfter(end)
}

private fun isMillisInRange(millis: Long?, start: LocalDate, end: LocalDate): Boolean {
    if (millis == null) return false
    val date = runCatching { Instant.ofEpochMilli(millis).atZone(ZoneId.systemDefault()).toLocalDate() }.getOrNull() ?: return false
    return !date.isBefore(start) && !date.isAfter(end)
}

private fun trendSummary(current: Double, previous: Double, higherIsBetter: Boolean): String {
    if (previous == 0.0 && current == 0.0) return "без изменений (0 -> 0)"
    if (previous == 0.0 && current > 0.0) return "новая активность (${"%.1f".format(Locale.US, current)})"

    val diff = current - previous
    val diffPct = (diff / previous) * 100.0
    val direction = when {
        diff > 0.0 -> "рост"
        diff < 0.0 -> "спад"
        else -> "без изменений"
    }
    val effect = when {
        diff == 0.0 -> "нейтрально"
        higherIsBetter && diff > 0.0 -> "улучшение"
        higherIsBetter && diff < 0.0 -> "ухудшение"
        !higherIsBetter && diff < 0.0 -> "улучшение"
        else -> "ухудшение"
    }
    return "$direction (${if (diff >= 0.0) "+" else ""}${"%.1f".format(Locale.US, diffPct)}%, $effect; ${"%.1f".format(Locale.US, previous)} -> ${"%.1f".format(Locale.US, current)})"
}

@Composable
private fun ToolsScreen(
    state: UiState,
    vm: LifeGameViewModel,
    onImport: (Array<String>) -> Unit,
    onExport: (String) -> Unit,
    onImportBackup: (Array<String>) -> Unit,
    onExportBackup: (String) -> Unit,
    onPermission: (String) -> Unit
) {
    var appUsageDaysInput by rememberSaveable(state.appUsageDays) { mutableStateOf(state.appUsageDays.toString()) }
    val parsedUsageDays = appUsageDaysInput.toIntOrNull()
    var openRouterApiKeyInput by rememberSaveable(state.openRouterApiKey) { mutableStateOf(state.openRouterApiKey) }
    var openRouterModelInput by rememberSaveable(state.openRouterModel) {
        mutableStateOf(
            if (state.openRouterModel.isBlank()) "inclusionai/ling-2.6-flash:free" else state.openRouterModel
        )
    }
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Button(onClick = { onImport(arrayOf("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet")) }) { Text("Импорт Excel") }
        Button(onClick = { onExport("моя-игра-в-жизнь-${LocalDate.now()}.xlsx") }) { Text("Экспорт Excel") }
        Button(onClick = { onExportBackup("my-life-game-backup-${LocalDate.now()}.zip") }) { Text("Экспорт бэкапа БД") }
        Button(onClick = { onImportBackup(arrayOf("application/zip", "application/octet-stream", "*/*")) }) { Text("Импорт бэкапа БД") }
        Text(
            "После импорта бэкапа приложение перезапустится, это нормально.",
            color = Color(0xFFBDBDBD)
        )
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            Button(onClick = { onPermission(Manifest.permission.POST_NOTIFICATIONS) }) { Text("Разрешить уведомления") }
        }
        Spacer(Modifier.height(4.dp))
        Text("Дней использования приложения: ${state.appUsageDays}", color = Color(0xFFD0D0D0))
        OutlinedTextField(
            value = appUsageDaysInput,
            onValueChange = { appUsageDaysInput = it.filter(Char::isDigit) },
            label = { Text("Установить дни использования") },
            modifier = Modifier.fillMaxWidth()
        )
        Button(
            enabled = parsedUsageDays != null,
            onClick = { vm.setAppUsageDays(parsedUsageDays ?: 0) }
        ) { Text("Применить дни использования") }
        Spacer(Modifier.height(6.dp))
        Text("OpenRouter", color = Color.White, style = MaterialTheme.typography.titleMedium)
        OutlinedTextField(
            value = openRouterApiKeyInput,
            onValueChange = { openRouterApiKeyInput = it.trim() },
            label = { Text("API key OpenRouter") },
            modifier = Modifier.fillMaxWidth()
        )
        Button(onClick = { vm.saveOpenRouterApiKey(openRouterApiKeyInput) }) { Text("Сохранить API key") }
        OutlinedTextField(
            value = openRouterModelInput,
            onValueChange = { openRouterModelInput = it },
            label = { Text("Модель OpenRouter") },
            modifier = Modifier.fillMaxWidth()
        )
        Button(onClick = { vm.saveOpenRouterModel(openRouterModelInput) }) { Text("Сохранить модель") }
    }
}
