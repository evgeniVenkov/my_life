package com.example.my_life_game

import android.Manifest
import android.net.Uri
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Savings
import androidx.compose.material.icons.filled.Task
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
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
import com.example.my_life_game.data.TraitEntity
import java.time.LocalDate
import java.time.YearMonth
import java.util.Locale

enum class BottomTab(val title: String) {
    HOME("Основное"),
    FINANCE("Финансы"),
    TASKS("Задачи"),
    WIM_HOF("Вим Хоф"),
    GOALS("Мечты и цели"),
    ME("Я"),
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

@Composable
fun LifeGameTheme(content: @Composable () -> Unit) {
    val colors = darkColorScheme(
        primary = Color(0xFF1DB954),
        onPrimary = Color(0xFF0C0C0C),
        secondary = Color(0xFF57C7FF),
        onSecondary = Color(0xFF0C0C0C),
        background = Color(0xFF111111),
        onBackground = Color(0xFFF2F2F2),
        surface = Color(0xFF1A1A1A),
        onSurface = Color(0xFFF2F2F2),
        surfaceVariant = Color(0xFF2A2A2A),
        onSurfaceVariant = Color(0xFFD4D4D4),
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

    Scaffold(
        snackbarHost = { SnackbarHost(host) },
        containerColor = Color(0xFF111111),
        bottomBar = { BottomMenu(tab) { tab = it } }
    ) { p ->
        Column(
            Modifier
                .padding(p)
                .fillMaxSize()
                .background(Color(0xFF111111))
                .padding(12.dp)
        ) {
            when (tab) {
                BottomTab.HOME -> MainScreen(state, viewModel)
                BottomTab.FINANCE -> {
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
                            onBackToFinance = { financeSubScreen = FinanceSubScreen.MAIN }
                        )
                        FinanceSubScreen.PROJECTS -> FinanceProjectsScreen(
                            state = state,
                            vm = viewModel,
                            onBackToFinance = { financeSubScreen = FinanceSubScreen.MAIN }
                        )
                    }
                }
                BottomTab.TASKS -> TasksScreen(state, viewModel)
                BottomTab.WIM_HOF -> WimHofScreen(state, viewModel)
                BottomTab.GOALS -> GoalsScreen(state, viewModel)
                BottomTab.ME -> MeScreen(state, viewModel)
                BottomTab.TOOLS -> ToolsScreen(importLauncher::launch, exportLauncher::launch, permissionLauncher::launch)
            }
        }
    }
}

@Composable
private fun BottomMenu(current: BottomTab, onSelect: (BottomTab) -> Unit) {
    Surface(color = Color(0xFF1A1A1A)) {
        Row(
            Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 8.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            BottomTab.entries.forEach { tab ->
                TextButton(onClick = { onSelect(tab) }) {
                    Icon(
                        imageVector = when (tab) {
                            BottomTab.HOME -> Icons.Default.Home
                            BottomTab.FINANCE -> Icons.Default.Savings
                            BottomTab.TASKS -> Icons.Default.Task
                            BottomTab.WIM_HOF -> Icons.Default.Task
                            BottomTab.GOALS -> Icons.Default.Flag
                            BottomTab.ME -> Icons.Default.Person
                            BottomTab.TOOLS -> Icons.Default.Build
                        },
                        contentDescription = tab.title,
                        tint = if (tab == current) Color(0xFF1DB954) else Color.White,
                        modifier = Modifier.size(28.dp)
                    )
                    Spacer(Modifier.width(4.dp))
                    Text(tab.title, color = if (tab == current) Color(0xFF1DB954) else Color.White, fontSize = 13.sp)
                }
            }
        }
    }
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
    val parsedAmount = amount.replace(',', '.').toDoubleOrNull()
    val parsedDay = dayOfMonth.toIntOrNull()
    val canAdd = category.isNotBlank() && parsedAmount != null && parsedDay != null

    val paymentsForMonth = state.monthlyPayments
        .sortedWith(compareBy<MonthlyPaymentEntity> { it.dayOfMonth }.thenBy { it.title.lowercase(Locale.getDefault()) })

    LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        item { Button(onClick = onBackToFinance) { Text("Назад в финансы") } }
        item { MonthSelector(state.months, state.currentMonthId, vm::selectMonth) }
        item {
            Card(colors = CardDefaults.cardColors(containerColor = Color(0xFF1A1A1A))) {
                Column(Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Добавить ежемесячный платеж", color = Color.White, style = MaterialTheme.typography.titleMedium)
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
                                title = category,
                                amount = parsedAmount ?: 0.0,
                                dayOfMonth = parsedDay ?: 1
                            )
                            amount = ""
                            dayOfMonth = LocalDate.now().dayOfMonth.toString()
                        }
                    ) { Text("Добавить в календарь") }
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
                                    "$day.${ym.monthValue}: ${payment.title} - %.2f ₽".format(payment.amount),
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

@Composable
private fun MainScreen(state: UiState, vm: LifeGameViewModel) {
    val month = state.months.firstOrNull { it.id == state.currentMonthId } ?: return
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
    val expenseCategories = state.categories
        .filter {
            it.type == LifeGameViewModel.CATEGORY_EXPENSE ||
                it.type == LifeGameViewModel.CATEGORY_BOTH ||
                it.type == LifeGameViewModel.CATEGORY_DEBT ||
                it.type == LifeGameViewModel.CATEGORY_CREDIT ||
                it.type == LifeGameViewModel.CATEGORY_SAVINGS
        }
        .map { it.name }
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
    val incomes = state.incomes.sortedByDescending { it.date }
    val expenses = state.expenses.sortedByDescending { it.date }
    val maxRows = maxOf(incomes.size, expenses.size)

    LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        item { MonthSelector(state.months, state.currentMonthId, vm::selectMonth) }
        item { Button(onClick = onBackToFinance) { Text("Назад в финансы") } }
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Card(
                    modifier = Modifier.weight(1f),
                    colors = CardDefaults.cardColors(containerColor = Color(0xFF1A1A1A))
                ) {
                    Column(Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("Заработок", color = Color.White, style = MaterialTheme.typography.titleMedium)
                        Text("Дата | Наименование | Сумма", color = Color(0xFFBDBDBD), fontSize = 12.sp)
                    }
                }
                Card(
                    modifier = Modifier.weight(1f),
                    colors = CardDefaults.cardColors(containerColor = Color(0xFF1A1A1A))
                ) {
                    Column(Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("Расход", color = Color.White, style = MaterialTheme.typography.titleMedium)
                        Text("Дата | Наименование | Сумма", color = Color(0xFFBDBDBD), fontSize = 12.sp)
                    }
                }
            }
        }
        if (maxRows == 0) {
            item { Text("История пуста", color = Color.White) }
        } else {
            items(maxRows) { i ->
                val income = incomes.getOrNull(i)
                val expense = expenses.getOrNull(i)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    HistoryCell(
                        modifier = Modifier.weight(1f),
                        date = income?.date.orEmpty(),
                        name = income?.name.orEmpty(),
                        amount = income?.amount,
                        onClick = income?.id?.let { { onOpenIncomeEdit(it) } }
                    )
                    HistoryCell(
                        modifier = Modifier.weight(1f),
                        date = expense?.date.orEmpty(),
                        name = expense?.category.orEmpty(),
                        amount = expense?.amount,
                        onClick = expense?.id?.let { { onOpenExpenseEdit(it) } }
                    )
                }
            }
        }
    }
}

@Composable
private fun FinanceAnalyticsScreen(state: UiState, vm: LifeGameViewModel, onBackToFinance: () -> Unit) {
    var period by rememberSaveable { mutableStateOf(AnalyticsPeriod.LAST_6) }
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
        item { MonthSelector(state.months, state.currentMonthId, vm::selectMonth) }
        item {
            Card(colors = CardDefaults.cardColors(containerColor = Color(0xFF1A1A1A))) {
                Column(Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Период", color = Color.White, style = MaterialTheme.typography.titleMedium)
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        AnalyticsPeriod.entries.forEach { option ->
                            Button(
                                onClick = { period = option },
                                modifier = Modifier.weight(1f)
                            ) { Text(option.title) }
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

@Composable
private fun HistoryCell(
    modifier: Modifier,
    date: String,
    name: String,
    amount: Double?,
    onClick: (() -> Unit)?
) {
    Card(
        modifier = if (onClick != null) modifier.clickable(onClick = onClick) else modifier,
        colors = CardDefaults.cardColors(containerColor = Color(0xFF1A1A1A))
    ) {
        if (date.isBlank() && name.isBlank() && amount == null) {
            Spacer(Modifier.height(56.dp))
        } else {
            Column(Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(date, color = Color(0xFFBDBDBD), fontSize = 12.sp)
                Text(name, color = Color.White)
                Text("%.2f ₽".format(amount ?: 0.0), color = Color.White)
            }
        }
    }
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
    var amount by remember { mutableStateOf("") }
    val parsedAmount = amount.replace(',', '.').toDoubleOrNull()

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        CategoryPicker(label = "Категория", selected = category, options = categories, onSelect = { category = it })
        OutlinedTextField(
            value = amount,
            onValueChange = { amount = it },
            label = { Text("Сумма") },
            modifier = Modifier.fillMaxWidth()
        )
        Button(
            enabled = category.isNotBlank() && parsedAmount != null,
            onClick = {
                vm.addIncome(monthId, category, parsedAmount ?: 0.0)
                amount = ""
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
    var amount by remember { mutableStateOf("") }
    val parsedAmount = amount.replace(',', '.').toDoubleOrNull()
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        CategoryPicker(label = "Категория", selected = category, options = categories, onSelect = { category = it })
        OutlinedTextField(
            value = amount,
            onValueChange = { amount = it },
            label = { Text("Сумма") },
            modifier = Modifier.fillMaxWidth()
        )
        Button(onClick = {
            val bucket = bucketsByCategory[category].orEmpty().ifBlank { "Прочее" }
            vm.addExpense(monthId, category, parsedAmount ?: 0.0, bucket)
            amount = ""
        }, enabled = category.isNotBlank() && parsedAmount != null) { Text("Добавить расход") }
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
    WISHES("Желания")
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
    var selectedGoalSection by rememberSaveable { mutableStateOf(LifeGameViewModel.GOAL_SECTION_MONTH) }
    var newGoalText by rememberSaveable { mutableStateOf("") }
    var newGoalReward by rememberSaveable { mutableStateOf("") }
    var selectedWishId by rememberSaveable { mutableStateOf<Long?>(null) }
    var rewardMenuExpanded by rememberSaveable { mutableStateOf(false) }
    var newWishText by rememberSaveable { mutableStateOf("") }
    val scroll = rememberScrollState()

    val normalizedGoals = state.goals.map { goal ->
        goal.copy(section = normalizeGoalSection(goal.section))
    }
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
            Card(colors = CardDefaults.cardColors(containerColor = Color(0xFF1A1A1A))) {
                Column(Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Новая цель", color = Color.White, style = MaterialTheme.typography.titleMedium)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        goalGroups.forEach { group ->
                            TextButton(onClick = { selectedGoalSection = group.section }) {
                                Text(
                                    text = group.title,
                                    color = if (selectedGoalSection == group.section) Color(0xFF1DB954) else Color(0xFFBDBDBD)
                                )
                            }
                        }
                    }
                    OutlinedTextField(
                        value = newGoalText,
                        onValueChange = { newGoalText = it },
                        label = { Text("Текст цели") },
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = newGoalReward,
                        onValueChange = { newGoalReward = it },
                        label = { Text("Награда (опционально)") },
                        modifier = Modifier.fillMaxWidth()
                    )
                    ExposedDropdownMenuBox(
                        expanded = rewardMenuExpanded,
                        onExpandedChange = { rewardMenuExpanded = it }
                    ) {
                        OutlinedTextField(
                            value = selectedWish?.text ?: "Выбрать награду из желаний",
                            onValueChange = {},
                            readOnly = true,
                            label = { Text("Из желаний (опционально)") },
                            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = rewardMenuExpanded) },
                            modifier = Modifier.menuAnchor().fillMaxWidth()
                        )
                        ExposedDropdownMenu(expanded = rewardMenuExpanded, onDismissRequest = { rewardMenuExpanded = false }) {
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
                    Button(
                        enabled = newGoalText.isNotBlank(),
                        onClick = {
                            vm.addGoal(
                                section = selectedGoalSection,
                                text = newGoalText,
                                reward = newGoalReward
                            )
                            newGoalText = ""
                            newGoalReward = ""
                            selectedWishId = null
                            rewardMenuExpanded = false
                        }
                    ) { Text("Добавить цель") }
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
                    onToggleDone = { goal, done ->
                        vm.saveGoal(goal.copy(done = done, section = group.section))
                    },
                    onDelete = vm::deleteGoal,
                    onReorder = vm::reorderGoalsInSection,
                    onMoveToMonth = vm::moveGoalToSection,
                    onMoveBackFromMonth = vm::moveGoalBackFromMonth
                )
            }
        } else {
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
                                    vm.saveGoal(wish.copy(done = done, section = LifeGameViewModel.GOAL_SECTION_WISH))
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
        }
    }
}

@Composable
private fun GoalGroupBlock(
    title: String,
    section: String,
    goals: List<GoalEntity>,
    onToggleDone: (GoalEntity, Boolean) -> Unit,
    onDelete: (Long) -> Unit,
    onReorder: (String, List<Long>) -> Unit,
    onMoveToMonth: (Long, String) -> Unit,
    onMoveBackFromMonth: (Long) -> Unit
) {
    var orderedIds by remember(goals) { mutableStateOf(goals.map { it.id }) }
    val goalById = remember(goals) { goals.associateBy { it.id } }
    val orderedGoals = orderedIds.mapNotNull { goalById[it] }
    val originalIds = remember(goals) { goals.map { it.id } }

    Card(colors = CardDefaults.cardColors(containerColor = Color(0xFF1A1A1A))) {
        Column(Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(title, color = Color.White, style = MaterialTheme.typography.titleMedium)
            if (orderedGoals.isEmpty()) {
                Text("Пока пусто", color = Color(0xFFBDBDBD))
            } else {
                orderedGoals.forEach { goal ->
                    var dragAccumulator by remember(goal.id) { mutableStateOf(0f) }
                    val dragState = rememberDraggableState { delta ->
                        dragAccumulator += delta
                        val currentIndex = orderedIds.indexOf(goal.id)
                        if (currentIndex < 0) return@rememberDraggableState
                        if (dragAccumulator > 36f && currentIndex < orderedIds.lastIndex) {
                            orderedIds = swapIds(orderedIds, currentIndex, currentIndex + 1)
                            dragAccumulator = 0f
                        } else if (dragAccumulator < -36f && currentIndex > 0) {
                            orderedIds = swapIds(orderedIds, currentIndex, currentIndex - 1)
                            dragAccumulator = 0f
                        }
                    }
                    Card(
                        colors = CardDefaults.cardColors(containerColor = Color(0xFF232323)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Checkbox(checked = goal.done, onCheckedChange = { done -> onToggleDone(goal, done) })
                            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(
                                    text = goal.text,
                                    color = if (goal.done) Color(0xFF8F8F8F) else Color.White
                                )
                                if (goal.reward.isNotBlank()) {
                                    Text("Награда: ${goal.reward}", color = Color(0xFF1DB954), fontSize = 12.sp)
                                }
                                Text("Тяни за значок справа", color = Color(0xFF8F8F8F), fontSize = 11.sp)
                            }
                            Text(
                                text = "\u2630",
                                color = Color(0xFFBDBDBD),
                                fontSize = 18.sp,
                                modifier = Modifier
                                    .draggable(
                                        state = dragState,
                                        orientation = Orientation.Vertical,
                                        onDragStopped = {
                                            if (orderedIds != originalIds) onReorder(section, orderedIds)
                                            dragAccumulator = 0f
                                        }
                                    )
                                    .padding(horizontal = 4.dp)
                            )
                            if (section != LifeGameViewModel.GOAL_SECTION_MONTH && section != LifeGameViewModel.GOAL_SECTION_WISH) {
                                Text(
                                    text = "В месяц",
                                    color = Color(0xFF1DB954),
                                    fontSize = 10.sp,
                                    modifier = Modifier
                                        .clickable { onMoveToMonth(goal.id, LifeGameViewModel.GOAL_SECTION_MONTH) }
                                        .padding(horizontal = 4.dp, vertical = 2.dp)
                                )
                            }
                            if (section == LifeGameViewModel.GOAL_SECTION_MONTH) {
                                Text(
                                    text = "Назад",
                                    color = Color(0xFF57C7FF),
                                    fontSize = 10.sp,
                                    modifier = Modifier
                                        .clickable { onMoveBackFromMonth(goal.id) }
                                        .padding(horizontal = 4.dp, vertical = 2.dp)
                                )
                            }
                            IconButton(onClick = { onDelete(goal.id) }) {
                                Icon(Icons.Default.Delete, contentDescription = "delete goal", tint = Color(0xFFE04B4B))
                            }
                        }
                    }
                }
            }
        }
    }
}

private fun swapIds(ids: List<Long>, from: Int, to: Int): List<Long> {
    if (from == to || from !in ids.indices || to !in ids.indices) return ids
    val mutable = ids.toMutableList()
    val item = mutable.removeAt(from)
    mutable.add(to, item)
    return mutable
}

private fun normalizeGoalSection(section: String): String {
    val key = section.trim().lowercase(Locale.getDefault())
    return when {
        "жел" in key || "wish" in key -> LifeGameViewModel.GOAL_SECTION_WISH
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
    else -> "глобальные"
}

@Composable
private fun MeScreen(state: UiState, vm: LifeGameViewModel) {
    LazyColumn { items(state.traits) { t: TraitEntity -> Text("${t.state}: ${t.text}", color = Color.White) } }
}

@Composable
private fun ToolsScreen(onImport: (Array<String>) -> Unit, onExport: (String) -> Unit, onPermission: (String) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Button(onClick = { onImport(arrayOf("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet")) }) { Text("Импорт Excel") }
        Button(onClick = { onExport("моя-игра-в-жизнь-${LocalDate.now()}.xlsx") }) { Text("Экспорт Excel") }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            Button(onClick = { onPermission(Manifest.permission.POST_NOTIFICATIONS) }) { Text("Разрешить уведомления") }
        }
    }
}
