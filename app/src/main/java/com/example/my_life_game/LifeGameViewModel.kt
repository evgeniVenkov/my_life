package com.example.my_life_game

import android.app.Application
import android.content.Context
import android.content.SharedPreferences
import android.content.Intent
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.my_life_game.data.DayTaskEntity
import com.example.my_life_game.data.DebtEntity
import com.example.my_life_game.data.AchievementEntity
import com.example.my_life_game.data.CategoryEntity
import com.example.my_life_game.data.ColdShowerLogEntity
import com.example.my_life_game.data.ExpenseRowEntity
import com.example.my_life_game.data.ExpenseSectionEntity
import com.example.my_life_game.data.HabitEntity
import com.example.my_life_game.data.HabitLogEntity
import com.example.my_life_game.data.GoalEntity
import com.example.my_life_game.data.IdentityRowEntity
import com.example.my_life_game.data.IncomeRowEntity
import com.example.my_life_game.data.LifeGameDatabase
import com.example.my_life_game.data.MainRowEntity
import com.example.my_life_game.data.MeAchievedItemEntity
import com.example.my_life_game.data.MeCurrentItemEntity
import com.example.my_life_game.data.MeFutureLetterEntity
import com.example.my_life_game.data.MeVisionEntity
import com.example.my_life_game.data.MonthlyPaymentEntity
import com.example.my_life_game.data.MonthEntity
import com.example.my_life_game.data.PlannerRowEntity
import com.example.my_life_game.data.ProjectEntity
import com.example.my_life_game.data.ProjectTransactionEntity
import com.example.my_life_game.data.QuestionEntity
import com.example.my_life_game.data.SavingsByCategoryEntity
import com.example.my_life_game.data.TaskCategoryEntity
import com.example.my_life_game.data.TimeDayInfoEntity
import com.example.my_life_game.data.TimeEntryEntity
import com.example.my_life_game.data.TraitEntity
import com.example.my_life_game.data.TodoTaskEntity
import com.example.my_life_game.data.WimHofSessionEntity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import org.json.JSONArray
import org.json.JSONObject
import java.io.BufferedReader
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.io.InputStreamReader
import java.net.HttpURLConnection
import java.net.URL
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle
import java.util.Locale
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream
import javax.net.ssl.HostnameVerifier
import javax.net.ssl.HttpsURLConnection
import javax.net.ssl.SSLContext
import javax.net.ssl.SSLSocketFactory
import javax.net.ssl.TrustManager
import javax.net.ssl.X509TrustManager
import java.security.SecureRandom
import java.security.cert.X509Certificate
import kotlin.system.exitProcess

data class UiState(
    val months: List<MonthEntity> = emptyList(),
    val currentMonthId: String = "",
    val mainRows: List<MainRowEntity> = emptyList(),
    val incomes: List<IncomeRowEntity> = emptyList(),
    val expenses: List<ExpenseRowEntity> = emptyList(),
    val categories: List<CategoryEntity> = emptyList(),
    val expenseSections: List<ExpenseSectionEntity> = emptyList(),
    val debts: List<DebtEntity> = emptyList(),
    val planner: List<PlannerRowEntity> = emptyList(),
    val tasks: List<DayTaskEntity> = emptyList(),
    val goals: List<GoalEntity> = emptyList(),
    val questions: List<QuestionEntity> = emptyList(),
    val identityRows: List<IdentityRowEntity> = emptyList(),
    val traits: List<TraitEntity> = emptyList(),
    val meVision: MeVisionEntity? = null,
    val meCurrentItems: List<MeCurrentItemEntity> = emptyList(),
    val meAchievedItems: List<MeAchievedItemEntity> = emptyList(),
    val meFutureLetters: List<MeFutureLetterEntity> = emptyList(),
    val monthlyPayments: List<MonthlyPaymentEntity> = emptyList(),
    val projects: List<ProjectEntity> = emptyList(),
    val projectTransactions: List<ProjectTransactionEntity> = emptyList(),
    val taskCategories: List<TaskCategoryEntity> = emptyList(),
    val todoTasks: List<TodoTaskEntity> = emptyList(),
    val habits: List<HabitEntity> = emptyList(),
    val habitLogs: List<HabitLogEntity> = emptyList(),
    val timeEntries: List<TimeEntryEntity> = emptyList(),
    val timeDayInfo: List<TimeDayInfoEntity> = emptyList(),
    val wimHofSessions: List<WimHofSessionEntity> = emptyList(),
    val coldShowerLogs: List<ColdShowerLogEntity> = emptyList(),
    val achievements: List<AchievementEntity> = emptyList(),
    val dailyTimePrompt: DailyTimePrompt? = null,
    val taskStats: TaskStats = TaskStats(),
    val habitStats: HabitStats = HabitStats(),
    val totalSavings: Double = 0.0,
    val savingsByCategory: List<SavingsByCategoryEntity> = emptyList(),
    val categoryUsage: Map<String, Int> = emptyMap(),
    val appUsageDays: Int = 0,
    val openRouterApiKey: String = "",
    val openRouterModel: String = "",
    val aiAdviceResponses: Map<String, String> = emptyMap(),
    val aiAdviceLoadingKeys: Set<String> = emptySet(),
    val message: String = ""
)

data class TimeGap(
    val startMinute: Int,
    val endMinute: Int
)

data class DailyTimePrompt(
    val todayDate: String,
    val yesterdayDate: String,
    val wakeUpTodayMinute: Int?,
    val sleepYesterdayMinute: Int?,
    val yesterdayGaps: List<TimeGap>
)

data class TimeEntryDraft(
    val startMinute: Int,
    val endMinute: Int,
    val activity: String
)

data class TaskStats(
    val total: Int = 0,
    val completed: Int = 0,
    val open: Int = 0,
    val overdue: Int = 0,
    val completionRate: Int = 0
)

data class HabitStats(
    val activeHabits: Int = 0,
    val completedToday: Int = 0,
    val dueToday: Int = 0,
    val logsLast30Days: Int = 0,
    val completionRateToday: Int = 0
)

@OptIn(ExperimentalCoroutinesApi::class)
class LifeGameViewModel(application: Application) : AndroidViewModel(application) {
    private val dao = LifeGameDatabase.get(application).dao()
    private val prefs: SharedPreferences = application.getSharedPreferences("life_game_prefs", Context.MODE_PRIVATE)
    private val selectedMonth = MutableStateFlow("")
    private val message = MutableStateFlow("")
    private val dailyTimePrompt = MutableStateFlow<DailyTimePrompt?>(null)
    private val appUsageDays = MutableStateFlow(0)
    private val openRouterApiKey = MutableStateFlow("")
    private val openRouterModel = MutableStateFlow("")
    private val aiAdviceResponses = MutableStateFlow<Map<String, String>>(emptyMap())
    private val aiAdviceLoadingKeys = MutableStateFlow<Set<String>>(emptySet())

    companion object {
        private const val DB_FILE_NAME = "life_game.db"
        const val CATEGORY_INCOME = "INCOME"
        const val CATEGORY_EXPENSE = "EXPENSE"
        const val CATEGORY_BOTH = "BOTH"
        const val CATEGORY_DEBT = "DEBT"
        const val CATEGORY_CREDIT = "CREDIT"
        const val CATEGORY_SAVINGS = "SAVINGS"
        const val PROJECT_TX_INCOME = "INCOME"
        const val PROJECT_TX_EXPENSE = "EXPENSE"
        const val HABIT_DAILY = "DAILY"
        const val HABIT_WEEKLY = "WEEKLY"
        const val HABIT_INTERVAL = "INTERVAL"
        const val TIME_CATEGORY_USEFUL = "USEFUL"
        const val TIME_CATEGORY_USELESS = "USELESS"
        const val TIME_CATEGORY_HARMFUL = "HARMFUL"
        const val GOAL_SECTION_SMALL = "Мелкие"
        const val GOAL_SECTION_MONTH = "На месяц"
        const val GOAL_SECTION_GLOBAL = "Глобальные"
        const val GOAL_SECTION_WISH = "Желания"
        const val GOAL_SECTION_ARCHIVE = "Архив"
        const val ACHIEVEMENT_FRAME_BRONZE = "BRONZE"
        const val ACHIEVEMENT_FRAME_SILVER = "SILVER"
        const val ACHIEVEMENT_FRAME_GOLD = "GOLD"
        const val ME_VISION_LOCK_MONTHS = 6L
        private const val PREF_DAILY_TIME_PROMPT_SEEN_DATE = "daily_time_prompt_seen_date"
        private const val PREF_APP_USAGE_LAST_OPEN_DATE = "app_usage_last_open_date"
        private const val PREF_APP_USAGE_TOTAL_DAYS = "app_usage_total_days"
        private const val PREF_OPENROUTER_API_KEY = "openrouter_api_key"
        private const val PREF_OPENROUTER_MODEL = "openrouter_model"
        private const val OPENROUTER_URL = "https://openrouter.ai/api/v1/chat/completions"
        private const val DEFAULT_OPENROUTER_API_KEY = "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"
        private const val DEFAULT_OPENROUTER_MODEL = "inclusionai/ling-2.6-flash:free"
        private val APP_USAGE_ACHIEVEMENT_MILESTONES = listOf(100, 500, 1000)
        private const val DEFERRED_STARTUP_SYNC_DELAY_MS = 1200L
    }

    private val insecureTrustManager = object : X509TrustManager {
        override fun checkClientTrusted(chain: Array<out X509Certificate>?, authType: String?) {}
        override fun checkServerTrusted(chain: Array<out X509Certificate>?, authType: String?) {}
        override fun getAcceptedIssuers(): Array<X509Certificate> = emptyArray()
    }

    private val insecureSslSocketFactory: SSLSocketFactory by lazy {
        val context = SSLContext.getInstance("TLS")
        context.init(null, arrayOf<TrustManager>(insecureTrustManager), SecureRandom())
        context.socketFactory
    }

    private val insecureHostnameVerifier = HostnameVerifier { _, _ -> true }

    private val monthFlow = combine(dao.observeMonths(), selectedMonth) { months, selected ->
        val monthId = resolveDefaultMonthId(months, selected)
        months to monthId
    }

    private val monthScopedFlow = monthFlow.flatMapLatest { (months, monthId) ->
        val baseMonthFlow = combine(
            dao.observeMainRows(monthId),
            dao.observeIncomeRows(monthId),
            dao.observeExpenseRows(monthId),
            dao.observeCategories(),
            dao.observeExpenseSections()
        ) { mainRows, incomes, expenses, categories, sections ->
            MonthScopedBase(mainRows, incomes, expenses, categories, sections)
        }
        combine(
            baseMonthFlow,
            dao.observeTotalSavedUpToMonth(monthId),
            dao.observeSavingsByCategoryUpToMonth(monthId)
        ) { base, totalSavings, savingsByCategory ->
            val mainRows = base.mainRows
            val incomes = base.incomes
            val expenses = base.expenses
            val categories = base.categories
            val sections = base.sections
            val incomeFact = incomes.filterNot { it.skipInIncome }.sumOf { it.amount }
            val expenseFact = expenses.sumOf { it.amount }
            val carry = months.firstOrNull { it.id == monthId }?.carryFromPrev ?: 0.0
            val cashOnHand = carry + incomeFact - expenseFact
            val saved = expenses.filter { it.bucket == "В накопления" }.sumOf { it.amount }
            val debtLeft = daoDebtSum(months, monthId, incomes, expenses)

            val autoMainRows = mainRows.map { row ->
                when (row.sortOrder) {
                    1 -> row.copy(factValue = incomeFact)
                    2 -> row.copy(factValue = expenseFact)
                    3 -> row.copy(factValue = cashOnHand)
                    4 -> row.copy(factValue = saved)
                    5 -> row.copy(factValue = debtLeft)
                    else -> row
                }
            }
            MonthScopedBlock(months, monthId, autoMainRows, incomes, expenses, categories, sections, totalSavings, savingsByCategory)
        }
    }

    private val globalABase = combine(
        dao.observeDebts(),
        dao.observePlannerRows(),
        dao.observeTasks(),
        dao.observeGoals(),
        dao.observeQuestions()
    ) { debts, planner, tasks, goals, questions ->
        GlobalBaseA(debts, planner, tasks, goals, questions)
    }

    private val globalA = combine(globalABase, dao.observeMonthlyPayments()) { base, monthlyPayments ->
        GlobalBlockA(base.debts, base.planner, base.tasks, base.goals, base.questions, monthlyPayments)
    }

    private val globalB = combine(dao.observeIdentityRows(), dao.observeTraits()) { identityRows, traits ->
        GlobalBlockB(identityRows, traits)
    }

    private val meFlow = combine(
        dao.observeMeVision(),
        dao.observeMeCurrentItems(),
        dao.observeMeAchievedItems(),
        dao.observeMeFutureLetters()
    ) { meVision, meCurrentItems, meAchievedItems, meFutureLetters ->
        MeBlock(meVision, meCurrentItems, meAchievedItems, meFutureLetters)
    }

    private val projectFlow = combine(dao.observeProjects(), dao.observeProjectTransactions()) { projects, projectTransactions ->
        ProjectBlock(projects, projectTransactions)
    }

    private val tasksHabitsFlow = combine(
        dao.observeTaskCategories(),
        dao.observeTodoTasks(),
        dao.observeHabits(),
        dao.observeHabitLogs()
    ) { taskCategories, todoTasks, habits, habitLogs ->
        val taskStats = buildTaskStats(todoTasks)
        val habitStats = buildHabitStats(habits, habitLogs)
        TasksHabitsBlock(taskCategories, todoTasks, habits, habitLogs, taskStats, habitStats)
    }

    private val wimHofFlow = combine(
        dao.observeWimHofSessions(),
        dao.observeColdShowerLogs()
    ) { sessions, coldShowerLogs ->
        WimHofBlock(sessions, coldShowerLogs)
    }

    private val timeFlow = combine(
        dao.observeTimeEntries(),
        dao.observeTimeDayInfo()
    ) { entries, dayInfo ->
        TimeTrackingBlock(entries, dayInfo)
    }

    private val achievementsFlow = dao.observeAchievements()

    private val categoryUsageFlow = dao.observeCategoryUsage()

    private val baseUiStateNoMeBaseFlow = combine(
        monthScopedFlow,
        globalA,
        globalB,
        projectFlow,
        tasksHabitsFlow
    ) { m, a, b, p, th ->
        if (selectedMonth.value.isEmpty() && m.months.isNotEmpty()) {
            selectedMonth.value = resolveDefaultMonthId(m.months, selectedMonth.value)
        }
        UiState(
            months = m.months,
            currentMonthId = m.monthId,
            mainRows = m.mainRows,
            incomes = m.incomes,
            expenses = m.expenses,
            categories = m.categories,
            expenseSections = m.sections,
            debts = a.debts,
            planner = a.planner,
            tasks = a.tasks,
            goals = a.goals,
            questions = a.questions,
            monthlyPayments = a.monthlyPayments,
            projects = p.projects,
            projectTransactions = p.projectTransactions,
            taskCategories = th.taskCategories,
            todoTasks = th.todoTasks,
            habits = th.habits,
            habitLogs = th.habitLogs,
            taskStats = th.taskStats,
            habitStats = th.habitStats,
            identityRows = b.identityRows,
            traits = b.traits,
            totalSavings = m.totalSavings,
            savingsByCategory = m.savingsByCategory
        )
    }

    private val baseUiStateNoMeFlow = combine(baseUiStateNoMeBaseFlow, achievementsFlow) { base, achievements ->
        base.copy(achievements = achievements)
    }

    private val baseUiStateWithCategoryUsageFlow = combine(baseUiStateNoMeFlow, categoryUsageFlow) { base, categoryUsageRows ->
        val categoryUsage = categoryUsageRows.associate { row ->
            row.name.trim().lowercase(Locale.ROOT) to row.usageCount
        }
        base.copy(categoryUsage = categoryUsage)
    }

    private val baseUiStateFlow = combine(baseUiStateWithCategoryUsageFlow, meFlow) { base, me ->
        base.copy(
            meVision = me.vision,
            meCurrentItems = me.currentItems,
            meAchievedItems = me.achievedItems,
            meFutureLetters = me.futureLetters
        )
    }

    private val fullUiStateBaseFlow = combine(baseUiStateFlow, wimHofFlow, timeFlow) { base, wh, time ->
        base.copy(
            wimHofSessions = wh.sessions,
            coldShowerLogs = wh.coldShowerLogs,
            timeEntries = time.entries,
            timeDayInfo = time.dayInfo
        )
    }

    private val uiStateCoreFlow = combine(
        fullUiStateBaseFlow,
        dailyTimePrompt,
        message,
        appUsageDays
    ) { base, prompt, msg, usageDays ->
        base.copy(
            dailyTimePrompt = prompt,
            appUsageDays = usageDays,
            message = msg
        )
    }

    val uiState: StateFlow<UiState> = combine(
        uiStateCoreFlow,
        openRouterApiKey,
        openRouterModel,
        aiAdviceResponses,
        aiAdviceLoadingKeys
    ) { base, apiKey, model, responses, loadingKeys ->
        base.copy(
            openRouterApiKey = apiKey,
            openRouterModel = model,
            aiAdviceResponses = responses,
            aiAdviceLoadingKeys = loadingKeys
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), UiState())

    init {
        launchIO {
            seedIfNeeded()
            syncCategoriesFromRows()
            loadAiSettings()
            syncAppUsageDays()
        }
        launchIO {
            // Let the first screen render first, then run non-critical syncs.
            delay(DEFERRED_STARTUP_SYNC_DELAY_MS)
            syncTrackedAchievements()
            syncAppUsageMilestoneAchievements()
        }
    }

    fun selectMonth(monthId: String) { selectedMonth.value = monthId }

    fun saveMainRow(row: MainRowEntity) = launchIO {
        if (!ensureMonthEditable(row.monthId)) return@launchIO
        if (isProtectedMainRow(row)) {
            message.value = "Эту строку можно менять только через Финансы"
            return@launchIO
        }
        dao.upsertMainRow(row)
    }

    fun deleteMainRow(id: Long) = launchIO {
        val row = uiState.value.mainRows.firstOrNull { it.id == id } ?: return@launchIO
        if (!ensureMonthEditable(row.monthId)) return@launchIO
        if (isProtectedMainRow(row)) {
            message.value = "Эту основную строку нельзя удалить"
            return@launchIO
        }
        dao.deleteMainRow(id)
    }

    fun saveIncome(row: IncomeRowEntity) = launchIO {
        if (!ensureMonthEditable(row.monthId)) return@launchIO
        val category = row.name.trim()
        if (category.isBlank()) return@launchIO
        ensureCategoryForIncome(category)
        dao.upsertIncomeRow(row.copy(name = category))
    }
    fun deleteIncome(id: Long) = launchIO {
        if (!ensureMonthEditable(uiState.value.currentMonthId)) return@launchIO
        dao.deleteIncome(id)
    }
    fun saveExpense(row: ExpenseRowEntity) = launchIO {
        if (!ensureMonthEditable(row.monthId)) return@launchIO
        val category = row.category.trim()
        if (category.isBlank()) return@launchIO
        ensureCategoryForExpense(category)
        dao.upsertExpenseRow(row.copy(category = category))
    }
    fun deleteExpense(id: Long) = launchIO {
        if (!ensureMonthEditable(uiState.value.currentMonthId)) return@launchIO
        dao.deleteExpense(id)
    }
    fun saveDebt(row: DebtEntity) = launchIO { dao.upsertDebt(row) }
    fun deleteDebt(id: Long) = launchIO { dao.deleteDebt(id) }
    fun deleteSavingsByCategory(category: String) = launchIO { dao.deleteSavingsByCategory(category.trim()) }
    fun savePlanner(row: PlannerRowEntity) = launchIO { dao.upsertPlannerRow(row) }
    fun deletePlannerRow(id: Long) = launchIO { dao.deletePlannerRow(id) }
    fun saveTask(row: DayTaskEntity) = launchIO { dao.upsertTask(row) }
    fun addTaskCategory(name: String, colorHex: String = "#1DB954") = launchIO {
        val trimmed = name.trim()
        if (trimmed.isBlank()) return@launchIO
        dao.upsertTaskCategory(TaskCategoryEntity(name = trimmed, colorHex = colorHex))
    }

    fun saveTaskCategory(category: TaskCategoryEntity) = launchIO {
        val trimmed = category.name.trim()
        if (trimmed.isBlank()) return@launchIO
        dao.upsertTaskCategory(category.copy(name = trimmed))
    }

    fun deleteTaskCategory(categoryId: Long) = launchIO {
        dao.detachTasksFromCategory(categoryId)
        dao.detachHabitsFromCategory(categoryId)
        dao.deleteTaskCategory(categoryId)
    }

    fun addTodoTask(
        title: String,
        note: String = "",
        categoryId: Long? = null,
        deadlineAtMillis: Long? = null,
        reminderMinutesBefore: Int = 60
    ) = launchIO {
        val trimmed = title.trim()
        if (trimmed.isBlank()) return@launchIO
        dao.upsertTodoTask(
            TodoTaskEntity(
                title = trimmed,
                note = note.trim(),
                categoryId = categoryId,
                deadlineAtMillis = deadlineAtMillis,
                reminderMinutesBefore = reminderMinutesBefore.coerceAtLeast(5),
                reminderSentForDeadlineMillis = null
            )
        )
    }

    fun saveTodoTask(task: TodoTaskEntity) = launchIO {
        val trimmed = task.title.trim()
        if (trimmed.isBlank()) return@launchIO
        dao.upsertTodoTask(task.copy(title = trimmed, note = task.note.trim()))
    }

    fun toggleTodoDone(taskId: Long, done: Boolean) = launchIO {
        val task = uiState.value.todoTasks.firstOrNull { it.id == taskId } ?: return@launchIO
        dao.upsertTodoTask(
            task.copy(
                isDone = done,
                completedAtMillis = if (done) System.currentTimeMillis() else null
            )
        )
    }

    fun deleteTodoTask(taskId: Long) = launchIO { dao.deleteTodoTask(taskId) }

    fun addHabit(
        title: String,
        note: String = "",
        categoryId: Long? = null,
        frequencyType: String = HABIT_DAILY,
        intervalDays: Int = 1,
        daysOfWeekCsv: String = "",
        remindersEnabled: Boolean = true
    ) = launchIO {
        val trimmed = title.trim()
        if (trimmed.isBlank()) return@launchIO
        dao.upsertHabit(
            HabitEntity(
                title = trimmed,
                note = note.trim(),
                categoryId = categoryId,
                frequencyType = frequencyType,
                intervalDays = intervalDays.coerceAtLeast(1),
                daysOfWeekCsv = daysOfWeekCsv,
                remindersEnabled = remindersEnabled
            )
        )
    }

    fun saveHabit(habit: HabitEntity) = launchIO {
        val trimmed = habit.title.trim()
        if (trimmed.isBlank()) return@launchIO
        dao.upsertHabit(habit.copy(title = trimmed, note = habit.note.trim(), intervalDays = habit.intervalDays.coerceAtLeast(1)))
    }

    fun deleteHabit(habitId: Long) = launchIO {
        dao.deleteHabitLogsByHabitId(habitId)
        dao.deleteHabit(habitId)
        dao.detachAchievementsFromHabit(habitId)
        syncTrackedAchievements()
    }

    fun toggleHabitDoneToday(habitId: Long, done: Boolean) = launchIO {
        val date = LocalDate.now().toString()
        if (done) {
            if (dao.habitDoneCountForDate(habitId, date) == 0) {
                dao.upsertHabitLog(HabitLogEntity(habitId = habitId, doneDate = date))
            }
        } else {
            dao.deleteHabitLogByDate(habitId, date)
        }
        syncTrackedAchievements()
    }

    fun markHabitDone(habitId: Long, date: LocalDate) = launchIO {
        val key = date.toString()
        if (dao.habitDoneCountForDate(habitId, key) == 0) {
            dao.upsertHabitLog(HabitLogEntity(habitId = habitId, doneDate = key))
        }
        syncTrackedAchievements()
    }

    fun unmarkHabitDone(habitId: Long, date: LocalDate) = launchIO {
        dao.deleteHabitLogByDate(habitId, date.toString())
        syncTrackedAchievements()
    }

    fun addTimeEntry(
        date: String,
        startMinute: Int,
        endMinute: Int,
        activity: String,
        categoryTag: String = TIME_CATEGORY_USEFUL,
        isLiked: Boolean = true
    ) = launchIO {
        val normalizedActivity = activity.trim()
        if (normalizedActivity.isBlank()) return@launchIO
        val normalizedStart = startMinute.coerceIn(0, 1439)
        val normalizedEnd = endMinute.coerceIn(1, 1440)
        if (normalizedEnd <= normalizedStart) {
            message.value = "Конец интервала должен быть позже начала"
            return@launchIO
        }
        val dayEntries = dao.getTimeEntriesByDate(date)
        if (hasTimeOverlap(dayEntries, normalizedStart, normalizedEnd)) {
            message.value = "Этот интервал пересекается с уже заполненным"
            return@launchIO
        }
        dao.upsertTimeEntry(
            TimeEntryEntity(
                date = date,
                startMinute = normalizedStart,
                endMinute = normalizedEnd,
                activity = normalizedActivity,
                categoryTag = normalizeTimeCategory(categoryTag),
                isLiked = isLiked
            )
        )
        refreshDailyTimePromptForToday()
    }

    fun deleteTimeEntry(id: Long) = launchIO {
        dao.deleteTimeEntry(id)
        refreshDailyTimePromptForToday()
    }

    fun updateTimeEntry(
        id: Long,
        date: String,
        startMinute: Int,
        endMinute: Int,
        activity: String,
        categoryTag: String = TIME_CATEGORY_USEFUL,
        isLiked: Boolean = true
    ) = launchIO {
        val normalizedActivity = activity.trim()
        if (normalizedActivity.isBlank()) {
            message.value = "Укажи активность"
            return@launchIO
        }
        val normalizedStart = startMinute.coerceIn(0, 1439)
        val normalizedEnd = endMinute.coerceIn(1, 1440)
        if (normalizedEnd <= normalizedStart) {
            message.value = "Конец интервала должен быть позже начала"
            return@launchIO
        }
        val dayEntries = dao.getTimeEntriesByDate(date).filter { it.id != id }
        if (hasTimeOverlap(dayEntries, normalizedStart, normalizedEnd)) {
            message.value = "Этот интервал пересекается с уже заполненным"
            return@launchIO
        }
        dao.upsertTimeEntry(
            TimeEntryEntity(
                id = id,
                date = date,
                startMinute = normalizedStart,
                endMinute = normalizedEnd,
                activity = normalizedActivity,
                categoryTag = normalizeTimeCategory(categoryTag),
                isLiked = isLiked
            )
        )
        refreshDailyTimePromptForToday()
    }

    fun updateTimeActivityMeta(
        activity: String,
        categoryTag: String,
        isLiked: Boolean
    ) = launchIO {
        val normalizedActivity = activity.trim()
        if (normalizedActivity.isBlank()) return@launchIO
        val normalizedCategory = normalizeTimeCategory(categoryTag)
        dao.getTimeEntriesByActivity(normalizedActivity).forEach { entry ->
            dao.upsertTimeEntry(
                entry.copy(
                    categoryTag = normalizedCategory,
                    isLiked = isLiked
                )
            )
        }
    }

    fun saveWakeUpTime(date: String, wakeUpMinute: Int) = launchIO {
        val existing = dao.getTimeDayInfo(date)
        dao.upsertTimeDayInfo(
            TimeDayInfoEntity(
                date = date,
                wakeUpMinute = wakeUpMinute.coerceIn(0, 1439),
                sleepMinute = existing?.sleepMinute,
                updatedAtMillis = System.currentTimeMillis()
            )
        )
        refreshDailyTimePromptForToday()
    }

    fun saveSleepTime(date: String, sleepMinute: Int) = launchIO {
        val existing = dao.getTimeDayInfo(date)
        dao.upsertTimeDayInfo(
            TimeDayInfoEntity(
                date = date,
                wakeUpMinute = existing?.wakeUpMinute,
                sleepMinute = sleepMinute.coerceIn(0, 1439),
                updatedAtMillis = System.currentTimeMillis()
            )
        )
        refreshDailyTimePromptForToday()
    }

    fun ensureDailyTimePrompt() = launchIO {
        val today = LocalDate.now()
        val todayKey = today.toString()
        val seenDate = prefs.getString(PREF_DAILY_TIME_PROMPT_SEEN_DATE, "") ?: ""
        if (seenDate == todayKey) return@launchIO

        prefs.edit().putString(PREF_DAILY_TIME_PROMPT_SEEN_DATE, todayKey).apply()
        dailyTimePrompt.value = buildDailyTimePrompt(today)
    }

    fun dismissDailyTimePrompt() {
        dailyTimePrompt.value = null
    }

    fun submitDailyTimePrompt(
        wakeUpTodayMinute: Int?,
        sleepYesterdayMinute: Int?,
        gapDrafts: List<TimeEntryDraft> = emptyList()
    ) = launchIO {
        val today = LocalDate.now()
        val yesterday = today.minusDays(1)
        val todayKey = today.toString()
        val yesterdayKey = yesterday.toString()

        if (wakeUpTodayMinute != null) {
            val existingToday = dao.getTimeDayInfo(todayKey)
            dao.upsertTimeDayInfo(
                TimeDayInfoEntity(
                    date = todayKey,
                    wakeUpMinute = wakeUpTodayMinute.coerceIn(0, 1439),
                    sleepMinute = existingToday?.sleepMinute,
                    updatedAtMillis = System.currentTimeMillis()
                )
            )
        }

        if (sleepYesterdayMinute != null) {
            val existingYesterday = dao.getTimeDayInfo(yesterdayKey)
            dao.upsertTimeDayInfo(
                TimeDayInfoEntity(
                    date = yesterdayKey,
                    wakeUpMinute = existingYesterday?.wakeUpMinute,
                    sleepMinute = sleepYesterdayMinute.coerceIn(0, 1439),
                    updatedAtMillis = System.currentTimeMillis()
                )
            )
        }

        val existingEntries = dao.getTimeEntriesByDate(yesterdayKey).toMutableList()
        gapDrafts.forEach { draft ->
            val normalizedActivity = draft.activity.trim()
            val normalizedStart = draft.startMinute.coerceIn(0, 1439)
            val normalizedEnd = draft.endMinute.coerceIn(1, 1440)
            if (normalizedActivity.isBlank() || normalizedEnd <= normalizedStart) return@forEach
            if (hasTimeOverlap(existingEntries, normalizedStart, normalizedEnd)) return@forEach
            val row = TimeEntryEntity(
                date = yesterdayKey,
                startMinute = normalizedStart,
                endMinute = normalizedEnd,
                activity = normalizedActivity,
                categoryTag = TIME_CATEGORY_USEFUL,
                isLiked = true
            )
            dao.upsertTimeEntry(row)
            existingEntries += row
        }

        dailyTimePrompt.value = null
    }

    fun addAchievement(
        title: String,
        description: String = "",
        iconUri: String = "",
        frameStyle: String = ACHIEVEMENT_FRAME_BRONZE,
        trackedHabitId: Long? = null,
        targetDays: Int = 0,
        trackedSavingsTarget: Double = 0.0
    ) = launchIO {
        val trimmedTitle = title.trim()
        if (trimmedTitle.isBlank()) return@launchIO
        val normalizedFrame = normalizeAchievementFrame(frameStyle)
        val normalizedHabitId = trackedHabitId?.takeIf { trackedSavingsTarget <= 0.0 }
        val normalizedTarget = if (normalizedHabitId != null) targetDays.coerceAtLeast(1) else 0
        val normalizedSavingsTarget = if (normalizedHabitId == null) trackedSavingsTarget.coerceAtLeast(0.0) else 0.0
        dao.upsertAchievement(
            AchievementEntity(
                title = trimmedTitle,
                description = description.trim(),
                iconEmoji = "🏆",
                iconUri = iconUri.trim(),
                frameStyle = normalizedFrame,
                trackedHabitId = normalizedHabitId,
                targetDays = normalizedTarget,
                trackedSavingsTarget = normalizedSavingsTarget
            )
        )
        syncTrackedAchievements()
    }

    fun saveAchievement(achievement: AchievementEntity) = launchIO {
        val trimmedTitle = achievement.title.trim()
        if (trimmedTitle.isBlank()) return@launchIO
        val normalizedHabitId = achievement.trackedHabitId?.takeIf { achievement.trackedSavingsTarget <= 0.0 }
        val normalizedSavingsTarget = if (normalizedHabitId == null) {
            achievement.trackedSavingsTarget.coerceAtLeast(0.0)
        } else {
            0.0
        }
        val normalized = achievement.copy(
            title = trimmedTitle,
            description = achievement.description.trim(),
            frameStyle = normalizeAchievementFrame(achievement.frameStyle),
            trackedHabitId = normalizedHabitId,
            targetDays = if (normalizedHabitId != null) {
                achievement.targetDays.coerceAtLeast(1)
            } else {
                0
            },
            trackedSavingsTarget = normalizedSavingsTarget
        )
        dao.upsertAchievement(normalized)
        syncTrackedAchievements()
    }

    fun deleteAchievement(achievementId: Long) = launchIO {
        dao.deleteAchievement(achievementId)
    }

    fun toggleManualAchievement(achievementId: Long, achieved: Boolean) = launchIO {
        val row = uiState.value.achievements.firstOrNull { it.id == achievementId } ?: return@launchIO
        if (row.trackedHabitId != null || row.trackedSavingsTarget > 0.0) return@launchIO
        dao.upsertAchievement(
            row.copy(achievedAtMillis = if (achieved) System.currentTimeMillis() else null)
        )
    }

    fun saveGoal(row: GoalEntity) = launchIO { dao.upsertGoal(row) }
    fun deleteGoal(id: Long) = launchIO { dao.deleteGoal(id) }
    fun archiveGoal(goalId: Long) = launchIO {
        val goal = uiState.value.goals.firstOrNull { it.id == goalId } ?: return@launchIO
        val currentSection = normalizeGoalSection(goal.section)
        if (currentSection == GOAL_SECTION_ARCHIVE) return@launchIO
        dao.upsertGoal(
            goal.copy(
                section = GOAL_SECTION_ARCHIVE,
                previousSection = currentSection,
                done = true
            )
        )
    }
    fun restoreGoalFromArchive(goalId: Long) = launchIO {
        val goal = uiState.value.goals.firstOrNull { it.id == goalId } ?: return@launchIO
        if (normalizeGoalSection(goal.section) != GOAL_SECTION_ARCHIVE) return@launchIO
        val restoredSection = normalizeGoalSection(goal.previousSection).takeIf {
            it != GOAL_SECTION_ARCHIVE
        } ?: GOAL_SECTION_GLOBAL
        val nextSortOrder = dao.getMaxGoalSortOrder(restoredSection) + 1
        dao.upsertGoal(
            goal.copy(
                section = restoredSection,
                done = false,
                sortOrder = nextSortOrder
            )
        )
    }
    fun reorderGoalsInSection(section: String, orderedIds: List<Long>) = launchIO {
        val normalizedSection = normalizeGoalSection(section)
        val goalsInSection = uiState.value.goals
            .map { it.copy(section = normalizeGoalSection(it.section)) }
            .filter { it.section == normalizedSection }
        if (goalsInSection.isEmpty()) return@launchIO

        val byId = goalsInSection.associateBy { it.id }
        orderedIds.forEachIndexed { index, goalId ->
            val goal = byId[goalId] ?: return@forEachIndexed
            if (goal.sortOrder != index || goal.section != normalizedSection) {
                dao.upsertGoal(goal.copy(section = normalizedSection, sortOrder = index))
            }
        }
    }
    fun moveGoalToSection(goalId: Long, targetSection: String) = launchIO {
        val goal = uiState.value.goals.firstOrNull { it.id == goalId } ?: return@launchIO
        val currentSection = normalizeGoalSection(goal.section)
        val normalizedTarget = normalizeGoalSection(targetSection)
        if (currentSection == normalizedTarget) return@launchIO
        val nextSortOrder = dao.getMaxGoalSortOrder(normalizedTarget) + 1
        val previous = if (normalizedTarget == GOAL_SECTION_MONTH) currentSection else goal.previousSection
        dao.upsertGoal(
            goal.copy(
                section = normalizedTarget,
                previousSection = previous,
                sortOrder = nextSortOrder
            )
        )
    }
    fun moveGoalBackFromMonth(goalId: Long) = launchIO {
        val goal = uiState.value.goals.firstOrNull { it.id == goalId } ?: return@launchIO
        if (normalizeGoalSection(goal.section) != GOAL_SECTION_MONTH) return@launchIO
        val target = normalizeGoalSection(goal.previousSection).takeIf { it != GOAL_SECTION_MONTH } ?: GOAL_SECTION_GLOBAL
        val nextSortOrder = dao.getMaxGoalSortOrder(target) + 1
        dao.upsertGoal(
            goal.copy(
                section = target,
                previousSection = "",
                sortOrder = nextSortOrder
            )
        )
    }
    fun saveQuestion(row: QuestionEntity) = launchIO { dao.upsertQuestion(row) }
    fun saveIdentity(row: IdentityRowEntity) = launchIO { dao.upsertIdentityRow(row) }
    fun saveTrait(row: TraitEntity) = launchIO { dao.upsertTrait(row) }
    fun saveMeVision(text: String) = launchIO {
        val now = System.currentTimeMillis()
        val existing = uiState.value.meVision
        if (existing != null) {
            val unlockAt = Instant.ofEpochMilli(existing.updatedAtMillis)
                .atZone(ZoneId.systemDefault())
                .plusMonths(ME_VISION_LOCK_MONTHS)
                .toInstant()
                .toEpochMilli()
            if (now < unlockAt) {
                message.value = "Редактирование желаемого будущего доступно после ${formatDateFromMillis(unlockAt)}"
                return@launchIO
            }
        }
        dao.upsertMeVision(
            MeVisionEntity(
                id = 1,
                text = text.trim(),
                updatedAtMillis = now
            )
        )
    }

    fun addMeCurrentItem(text: String) = launchIO {
        val content = text.trim()
        if (content.isBlank()) return@launchIO
        dao.upsertMeCurrentItem(
            MeCurrentItemEntity(
                text = content,
                periodicity = "",
                isActive = true,
                createdAtMillis = System.currentTimeMillis(),
                archivedAtMillis = null
            )
        )
    }

    fun archiveMeCurrentItem(id: Long) = launchIO {
        dao.archiveMeCurrentItem(id = id, archivedAtMillis = System.currentTimeMillis())
    }

    fun addMeAchievedItem(text: String) = launchIO {
        val content = text.trim()
        if (content.isBlank()) return@launchIO
        dao.upsertMeAchievedItem(
            MeAchievedItemEntity(
                text = content,
                hasIt = false,
                createdAtMillis = System.currentTimeMillis(),
                updatedAtMillis = System.currentTimeMillis()
            )
        )
    }

    fun toggleMeAchievedItem(id: Long, hasIt: Boolean) = launchIO {
        val row = uiState.value.meAchievedItems.firstOrNull { it.id == id } ?: return@launchIO
        dao.upsertMeAchievedItem(
            row.copy(
                hasIt = hasIt,
                updatedAtMillis = System.currentTimeMillis()
            )
        )
    }

    fun deleteMeAchievedItem(id: Long) = launchIO {
        dao.deleteMeAchievedItem(id)
    }

    fun addFutureLetter(text: String, unlockAtMillis: Long) = launchIO {
        val content = text.trim()
        if (content.isBlank()) return@launchIO
        dao.upsertMeFutureLetter(
            MeFutureLetterEntity(
                text = content,
                unlockAtMillis = unlockAtMillis,
                createdAtMillis = System.currentTimeMillis()
            )
        )
    }

    fun openFutureLetter(id: Long) = launchIO {
        val letter = uiState.value.meFutureLetters.firstOrNull { it.id == id } ?: return@launchIO
        if (System.currentTimeMillis() < letter.unlockAtMillis) return@launchIO
        if (letter.openedAtMillis != null) return@launchIO
        dao.markFutureLetterOpened(id = id, openedAtMillis = System.currentTimeMillis())
    }

    fun addExpenseSection(name: String) = launchIO {
        if (name.isNotBlank()) dao.upsertExpenseSection(ExpenseSectionEntity(name.trim()))
    }

    fun deleteExpenseSection(name: String) = launchIO { dao.deleteExpenseSection(name) }

    fun addCategory(
        name: String,
        type: String,
        creditPrincipal: Double = 0.0,
        creditRateAnnual: Double = 0.0,
        creditMonthlyPayment: Double = 0.0,
        creditTermMonths: Int = 0
    ) = launchIO {
        val trimmed = name.trim()
        if (trimmed.isBlank()) return@launchIO
        dao.upsertCategory(CategoryEntity(trimmed, type))
        val debtTypes = setOf(CATEGORY_DEBT, CATEGORY_CREDIT)
        if (type in debtTypes && uiState.value.debts.none { it.name.equals(trimmed, ignoreCase = true) }) {
            val isCredit = type == CATEGORY_CREDIT
            val principal = if (isCredit) creditPrincipal.coerceAtLeast(0.0) else 0.0
            dao.upsertDebt(
                DebtEntity(
                    name = trimmed,
                    amount = principal,
                    isCredit = isCredit,
                    creditPrincipal = principal,
                    creditRateAnnual = if (isCredit) creditRateAnnual.coerceAtLeast(0.0) else 0.0,
                    creditMonthlyPayment = if (isCredit) creditMonthlyPayment.coerceAtLeast(0.0) else 0.0,
                    creditTermMonths = if (isCredit) creditTermMonths.coerceAtLeast(0) else 0
                )
            )
        }
    }

    fun renameCategory(oldName: String, newName: String, type: String) = launchIO {
        val oldTrimmed = oldName.trim()
        val newTrimmed = newName.trim()
        if (oldTrimmed.isBlank() || newTrimmed.isBlank()) return@launchIO
        if (oldTrimmed == newTrimmed && uiState.value.categories.firstOrNull { it.name == oldTrimmed }?.type == type) return@launchIO

        dao.renameIncomeCategory(oldTrimmed, newTrimmed)
        dao.renameExpenseCategory(oldTrimmed, newTrimmed)
        dao.deleteCategory(oldTrimmed)
        dao.upsertCategory(CategoryEntity(newTrimmed, type))
        val debtTypes = setOf(CATEGORY_DEBT, CATEGORY_CREDIT)
        if (type in debtTypes) {
            val debt = uiState.value.debts.firstOrNull { it.name.equals(oldTrimmed, ignoreCase = true) }
            if (debt != null) {
                dao.upsertDebt(debt.copy(name = newTrimmed, isCredit = type == CATEGORY_CREDIT))
            } else if (uiState.value.debts.none { it.name.equals(newTrimmed, ignoreCase = true) }) {
                dao.upsertDebt(DebtEntity(name = newTrimmed, amount = 0.0, isCredit = type == CATEGORY_CREDIT))
            }
        }
    }

    fun deleteCategory(name: String) = launchIO {
        val trimmed = name.trim()
        if (trimmed.isBlank()) return@launchIO
        if (dao.categoryUsageCount(trimmed) > 0) {
            message.value = "Категория используется в операциях, сначала измените их категорию"
            return@launchIO
        }
        dao.deleteCategory(trimmed)
    }

    fun addMonth() = launchIO {
        val months = uiState.value.months
        val last = months.lastOrNull() ?: return@launchIO
        val next = YearMonth.parse(last.id).plusMonths(1)
        val lastIncomeFact = dao.getIncomeFactForMonth(last.id)
        val lastExpenseFact = dao.getExpenseFactForMonth(last.id)
        val lastCashOnHand = last.carryFromPrev + lastIncomeFact - lastExpenseFact
        val lastTotalSaved = dao.getTotalSavedUpToMonth(last.id)
        dao.upsertMonth(
            MonthEntity(
                id = next.toString(),
                title = next.month.getDisplayName(TextStyle.FULL, Locale("ru")) + " ${next.year}",
                orderIndex = months.size,
                carryFromPrev = lastCashOnHand,
                debtLeft = last.debtLeft,
                savedMoney = lastTotalSaved
            )
        )
        message.value = "Месяц добавлен"
    }

    fun addMainRow(monthId: String, title: String) = launchIO {
        if (!ensureMonthEditable(monthId)) return@launchIO
        if (title.isBlank()) return@launchIO
        dao.upsertMainRow(MainRowEntity(monthId = monthId, title = title.trim(), sortOrder = uiState.value.mainRows.size + 1))
    }

    fun addIncome(monthId: String, name: String, amount: Double, addToCategories: Boolean = true) = launchIO {
        if (!ensureMonthEditable(monthId)) return@launchIO
        val category = name.trim()
        if (category.isBlank()) return@launchIO
        if (addToCategories) ensureCategoryForIncome(category)
        dao.upsertIncomeRow(IncomeRowEntity(monthId = monthId, date = LocalDate.now().toString(), name = category, amount = amount))
        adjustDebtByCategory(category, amount)
    }

    fun addExpense(monthId: String, category: String, amount: Double, bucket: String, addToCategories: Boolean = true) = launchIO {
        if (!ensureMonthEditable(monthId)) return@launchIO
        val cat = category.trim()
        if (cat.isBlank()) return@launchIO
        if (addToCategories) ensureCategoryForExpense(cat)
        val categoryType = uiState.value.categories.firstOrNull { it.name.equals(cat, ignoreCase = true) }?.type
        val resolvedBucket = if (categoryType == CATEGORY_SAVINGS) "В накопления" else bucket
        dao.upsertExpenseRow(
            ExpenseRowEntity(
                monthId = monthId,
                date = LocalDate.now().toString(),
                category = cat,
                amount = amount,
                bucket = resolvedBucket
            )
        )
        adjustDebtByCategory(cat, -amount)
    }

    fun addDebt(name: String) = launchIO {
        val trimmed = name.trim()
        if (trimmed.isBlank()) return@launchIO
        dao.upsertDebt(DebtEntity(name = trimmed, amount = 0.0))
        dao.upsertCategory(CategoryEntity(trimmed, CATEGORY_DEBT))
    }

    fun addPlannerRow() = launchIO {
        val debtLeft = uiState.value.planner.lastOrNull()?.debtLeft ?: uiState.value.debts.sumOf { it.amount }
        dao.upsertPlannerRow(PlannerRowEntity(date = LocalDate.now().toString(), earned = 0.0, creditPaid = 0.0, saved = 0.0, debtLeft = debtLeft))
    }

    fun addTask() = launchIO {
        dao.upsertTodoTask(
            TodoTaskEntity(
                title = "Новая задача",
                deadlineAtMillis = LocalDate.now().plusDays(1).atStartOfDay(ZoneId.systemDefault()).toInstant().toEpochMilli(),
                reminderMinutesBefore = 180
            )
        )
    }
    fun addGoal(section: String, text: String, reward: String = "") = launchIO {
        val normalizedSection = normalizeGoalSection(section)
        val nextSortOrder = dao.getMaxGoalSortOrder(normalizedSection) + 1
        dao.upsertGoal(
            GoalEntity(
                section = normalizedSection,
                text = text.trim(),
                reward = reward.trim(),
                sortOrder = nextSortOrder
            )
        )
    }
    fun addQuestion() = launchIO { dao.upsertQuestion(QuestionEntity(question = "Новый вопрос")) }
    fun addIdentity(section: String) = launchIO { dao.upsertIdentityRow(IdentityRowEntity(section = section, text = "")) }
    fun addTrait(state: String) = launchIO { dao.upsertTrait(TraitEntity(state = state, text = "")) }
    fun addMonthlyPayment(categoryName: String, amount: Double, dayOfMonth: Int) = launchIO {
        val trimmedCategory = categoryName.trim()
        if (trimmedCategory.isBlank()) return@launchIO
        val day = dayOfMonth.coerceIn(1, 31)
        dao.upsertMonthlyPayment(
            MonthlyPaymentEntity(
                title = trimmedCategory,
                categoryName = trimmedCategory,
                amount = amount.coerceAtLeast(0.0),
                dayOfMonth = day,
                note = ""
            )
        )
        message.value = "Ежемесячный платеж добавлен"
    }
    fun deleteMonthlyPayment(id: Long) = launchIO { dao.deleteMonthlyPayment(id) }

    fun saveWimHofSession(
        breathingSeconds: Int,
        cyclesPlanned: Int,
        cyclesCompleted: Int,
        maxHoldSeconds: Int,
        totalDurationSeconds: Int,
        holdDurationsCsv: String = ""
    ) = launchIO {
        val completed = cyclesCompleted.coerceAtLeast(0)
        if (completed == 0) return@launchIO
        val normalizedHoldDurations = normalizeHoldDurationsCsv(holdDurationsCsv)
        dao.upsertWimHofSession(
            WimHofSessionEntity(
                date = LocalDate.now().toString(),
                breathingSeconds = breathingSeconds.coerceAtLeast(1),
                cyclesPlanned = cyclesPlanned.coerceAtLeast(completed),
                cyclesCompleted = completed,
                maxHoldSeconds = maxHoldSeconds.coerceAtLeast(0),
                totalDurationSeconds = totalDurationSeconds.coerceAtLeast(0),
                holdDurationsCsv = normalizedHoldDurations
            )
        )
        message.value = "Тренировка Вима Хофа сохранена"
    }

    fun updateWimHofSession(row: WimHofSessionEntity) = launchIO {
        val normalizedHoldDurations = normalizeHoldDurationsCsv(row.holdDurationsCsv)
        dao.upsertWimHofSession(
            row.copy(
                breathingSeconds = row.breathingSeconds.coerceAtLeast(1),
                cyclesPlanned = row.cyclesPlanned.coerceAtLeast(1),
                cyclesCompleted = row.cyclesCompleted.coerceIn(0, row.cyclesPlanned.coerceAtLeast(1)),
                maxHoldSeconds = row.maxHoldSeconds.coerceAtLeast(0),
                totalDurationSeconds = row.totalDurationSeconds.coerceAtLeast(0),
                holdDurationsCsv = normalizedHoldDurations
            )
        )
        message.value = "Результат Вима Хофа обновлен"
    }

    fun saveColdShowerLog(durationSeconds: Int) = launchIO {
        val duration = durationSeconds.coerceAtLeast(0)
        if (duration == 0) return@launchIO
        dao.upsertColdShowerLog(
            ColdShowerLogEntity(
                date = LocalDate.now().toString(),
                durationSeconds = duration
            )
        )
        message.value = "Время холодного душа сохранено"
    }

    fun addProject(name: String) = launchIO {
        val trimmed = name.trim()
        if (trimmed.isBlank()) return@launchIO
        dao.upsertProject(ProjectEntity(name = trimmed, createdAt = LocalDate.now().toString()))
        message.value = "Проект добавлен"
    }

    fun deleteProject(projectId: Long) = launchIO {
        dao.deleteProjectTransactionsByProjectId(projectId)
        dao.deleteProject(projectId)
        message.value = "Проект удален"
    }

    fun addProjectIncome(projectId: Long, amount: Double, title: String = "") = launchIO {
        dao.upsertProjectTransaction(
            ProjectTransactionEntity(
                projectId = projectId,
                type = PROJECT_TX_INCOME,
                amount = amount.coerceAtLeast(0.0),
                date = LocalDate.now().toString(),
                title = title.trim()
            )
        )
    }

    fun addProjectExpense(projectId: Long, amount: Double, title: String = "") = launchIO {
        dao.upsertProjectTransaction(
            ProjectTransactionEntity(
                projectId = projectId,
                type = PROJECT_TX_EXPENSE,
                amount = amount.coerceAtLeast(0.0),
                date = LocalDate.now().toString(),
                title = title.trim()
            )
        )
    }

    fun deleteProjectTransaction(transactionId: Long) = launchIO {
        dao.deleteProjectTransaction(transactionId)
    }

    fun closeCurrentMonth() = launchIO {
        val month = uiState.value.months.firstOrNull { it.id == uiState.value.currentMonthId } ?: return@launchIO
        if (month.isClosed) {
            message.value = "Месяц уже закрыт"
            return@launchIO
        }
        val incomeFact = uiState.value.incomes.filterNot { it.skipInIncome }.sumOf { it.amount }
        val expenseFact = uiState.value.expenses.sumOf { it.amount }
        val savedMoney = dao.getTotalSavedUpToMonth(month.id)
        val cashOnHand = month.carryFromPrev + incomeFact - expenseFact
        val nextId = YearMonth.parse(month.id).plusMonths(1).toString()
        val next = uiState.value.months.firstOrNull { it.id == nextId }
        if (next != null) dao.upsertMonth(next.copy(carryFromPrev = cashOnHand, debtLeft = month.debtLeft, savedMoney = savedMoney))
        dao.upsertMonth(
            month.copy(
                incomeFact = incomeFact,
                expenseFact = expenseFact,
                cashOnHand = cashOnHand,
                savedMoney = savedMoney,
                isClosed = true
            )
        )
        message.value = "Месяц закрыт"
    }

    fun payCredit(amount: Double) = launchIO {
        val credit = uiState.value.debts.firstOrNull { it.name.contains("credit", true) || it.name.contains("кредит", true) } ?: return@launchIO
        val newValue = (credit.amount - amount).coerceAtLeast(0.0)
        dao.upsertDebt(credit.copy(amount = newValue))
        dao.upsertPlannerRow(PlannerRowEntity(date = LocalDate.now().toString(), earned = 0.0, creditPaid = amount, saved = 0.0, debtLeft = newValue))
        message.value = "Платеж по кредиту сохранен"
    }

    fun importExcel(context: Context, uri: Uri) = launchIO {
        ExcelService.importFromExcel(context, uri, dao)
        message.value = "Импорт завершен"
    }

    fun exportExcel(context: Context, uri: Uri) = launchIO {
        ExcelService.exportToExcel(context, uri, uiState.value)
        message.value = "Экспорт завершен"
    }

    fun exportDatabaseBackup(context: Context, uri: Uri) = launchIO {
        val dbFile = context.getDatabasePath(DB_FILE_NAME)
        if (!dbFile.exists()) {
            message.value = "База не найдена"
            return@launchIO
        }

        // Flush WAL to make backup more consistent even under active app usage.
        runCatching {
            LifeGameDatabase.get(getApplication()).openHelper.writableDatabase.query("PRAGMA wal_checkpoint(FULL)").close()
        }

        val walFile = File(dbFile.parentFile, "${dbFile.name}-wal")
        val shmFile = File(dbFile.parentFile, "${dbFile.name}-shm")
        context.contentResolver.openOutputStream(uri)?.use { out ->
            ZipOutputStream(out).use { zip ->
                listOf(dbFile, walFile, shmFile)
                    .filter { it.exists() }
                    .forEach { file ->
                        zip.putNextEntry(ZipEntry(file.name))
                        FileInputStream(file).use { input -> input.copyTo(zip) }
                        zip.closeEntry()
                    }
            }
        } ?: run {
            message.value = "Не удалось открыть файл для записи"
            return@launchIO
        }
        message.value = "Бэкап базы экспортирован"
    }

    fun importDatabaseBackup(context: Context, uri: Uri) = launchIO {
        runCatching {
            val dbFile = context.getDatabasePath(DB_FILE_NAME)
            val dbDir = dbFile.parentFile ?: error("Не удалось получить каталог базы")
            if (!dbDir.exists()) dbDir.mkdirs()

            LifeGameDatabase.reset()

            val backupName = context.contentResolver.query(uri, arrayOf(android.provider.OpenableColumns.DISPLAY_NAME), null, null, null)
                ?.use { cursor ->
                    if (cursor.moveToFirst()) cursor.getString(0) else null
                }.orEmpty()
                .lowercase(Locale.ROOT)
            val mime = context.contentResolver.getType(uri).orEmpty().lowercase(Locale.ROOT)
            val isZipByMeta = backupName.endsWith(".zip") || "zip" in mime

            if (isZipByMeta) {
                val restored = restoreFromZip(context, uri, dbDir, dbFile.name)
                if (!restored) error("В zip не найден файл базы данных")
            } else {
                // If extension/MIME is missing, try ZIP first; fallback to single .db file.
                val restoredAsZip = runCatching { restoreFromZip(context, uri, dbDir, dbFile.name) }.getOrDefault(false)
                if (restoredAsZip) return@runCatching
                cleanupDatabaseFiles(dbDir, dbFile.name)
                context.contentResolver.openInputStream(uri)?.use { input ->
                    FileOutputStream(dbFile).use { output -> input.copyTo(output) }
                } ?: error("Не удалось открыть файл бэкапа")
            }
        }.onFailure {
            message.value = "Импорт бэкапа не удался: ${it.message ?: "неизвестная ошибка"}"
            return@launchIO
        }

        restartApplication(context)
    }

    fun clearMessage() { message.value = "" }

    fun saveOpenRouterApiKey(rawKey: String) = launchIO {
        val key = rawKey.trim()
        prefs.edit().putString(PREF_OPENROUTER_API_KEY, key).apply()
        openRouterApiKey.value = key
        message.value = if (key.isBlank()) "API ключ OpenRouter очищен" else "API ключ OpenRouter сохранен"
    }

    fun saveOpenRouterModel(rawModel: String) = launchIO {
        val model = rawModel.trim().ifBlank { DEFAULT_OPENROUTER_MODEL }
        prefs.edit().putString(PREF_OPENROUTER_MODEL, model).apply()
        openRouterModel.value = model
        message.value = "Модель OpenRouter сохранена: $model"
    }

    fun requestAiAdvice(promptKey: String, promptText: String) = launchIO {
        val key = (
            openRouterApiKey.value.ifBlank {
                prefs.getString(PREF_OPENROUTER_API_KEY, DEFAULT_OPENROUTER_API_KEY).orEmpty()
            }
        ).trim()
        if (key.isBlank()) {
            message.value = "Сначала укажи API ключ OpenRouter в разделе Сервис"
            return@launchIO
        }
        val model = openRouterModel.value.ifBlank { prefs.getString(PREF_OPENROUTER_MODEL, DEFAULT_OPENROUTER_MODEL).orEmpty() }
            .ifBlank { DEFAULT_OPENROUTER_MODEL }
        aiAdviceLoadingKeys.value = aiAdviceLoadingKeys.value + promptKey

        runCatching {
            callOpenRouter(
                apiKey = key,
                model = model,
                prompt = promptText
            )
        }.onSuccess { answer ->
            aiAdviceResponses.value = aiAdviceResponses.value + (promptKey to answer)
        }.onFailure { error ->
            message.value = "Не удалось получить ответ AI: ${error.message ?: "неизвестная ошибка"}"
        }

        aiAdviceLoadingKeys.value = aiAdviceLoadingKeys.value - promptKey
    }

    fun setAppUsageDays(days: Int) = launchIO {
        val normalized = days.coerceAtLeast(0)
        val todayKey = LocalDate.now().toString()
        prefs.edit()
            .putInt(PREF_APP_USAGE_TOTAL_DAYS, normalized)
            .putString(PREF_APP_USAGE_LAST_OPEN_DATE, todayKey)
            .apply()
        appUsageDays.value = normalized
        syncAppUsageMilestoneAchievements()
        message.value = "Дни использования обновлены: $normalized"
    }

    private suspend fun syncAppUsageDays() {
        val todayKey = LocalDate.now().toString()
        val lastOpenDate = prefs.getString(PREF_APP_USAGE_LAST_OPEN_DATE, "") ?: ""
        val storedDays = prefs.getInt(PREF_APP_USAGE_TOTAL_DAYS, 0).coerceAtLeast(0)
        val updatedDays = if (lastOpenDate == todayKey) {
            storedDays
        } else {
            val next = storedDays + 1
            prefs.edit()
                .putString(PREF_APP_USAGE_LAST_OPEN_DATE, todayKey)
                .putInt(PREF_APP_USAGE_TOTAL_DAYS, next)
                .apply()
            next
        }
        appUsageDays.value = updatedDays
    }

    private suspend fun syncAppUsageMilestoneAchievements() {
        val totalDays = appUsageDays.value.coerceAtLeast(0)
        if (totalDays <= 0) return

        APP_USAGE_ACHIEVEMENT_MILESTONES.forEachIndexed { index, milestone ->
            val title = "$milestone дней с приложением"
            val description = "Зайти в приложение минимум $milestone разных дней. Сейчас: $totalDays."
            val frame = when (index) {
                0 -> ACHIEVEMENT_FRAME_BRONZE
                1 -> ACHIEVEMENT_FRAME_SILVER
                else -> ACHIEVEMENT_FRAME_GOLD
            }
            val existing = dao.getAchievementByTitle(title)
            val achievedAt = if (totalDays >= milestone) (existing?.achievedAtMillis ?: System.currentTimeMillis()) else existing?.achievedAtMillis

            val base = existing ?: AchievementEntity(
                title = title,
                description = description,
                iconEmoji = "🔥",
                frameStyle = frame
            )
            dao.upsertAchievement(
                base.copy(
                    title = title,
                    description = description,
                    frameStyle = frame,
                    trackedHabitId = null,
                    targetDays = 0,
                    trackedSavingsTarget = 0.0,
                    achievedAtMillis = achievedAt
                )
            )
        }
    }

    private fun loadAiSettings() {
        openRouterApiKey.value = prefs.getString(PREF_OPENROUTER_API_KEY, DEFAULT_OPENROUTER_API_KEY).orEmpty()
        openRouterModel.value = prefs.getString(PREF_OPENROUTER_MODEL, DEFAULT_OPENROUTER_MODEL).orEmpty()
    }

    private fun callOpenRouter(apiKey: String, model: String, prompt: String): String {
        val payload = JSONObject().apply {
            put("model", model)
            put(
                "messages",
                JSONArray().put(
                    JSONObject().apply {
                        put("role", "user")
                        put("content", prompt)
                    }
                )
            )
        }

        val conn = (URL(OPENROUTER_URL).openConnection() as HttpURLConnection).apply {
            requestMethod = "POST"
            setRequestProperty("Authorization", "Bearer $apiKey")
            setRequestProperty("Content-Type", "application/json")
            setRequestProperty("HTTP-Referer", "https://local.my-life-game")
            setRequestProperty("X-Title", "My Life Game")
            doOutput = true
            connectTimeout = 20_000
            readTimeout = 60_000
        }

        if (conn is HttpsURLConnection) {
            conn.sslSocketFactory = insecureSslSocketFactory
            conn.hostnameVerifier = insecureHostnameVerifier
        }

        return try {
            conn.outputStream.use { out ->
                out.write(payload.toString().toByteArray(Charsets.UTF_8))
            }
            val stream = if (conn.responseCode in 200..299) conn.inputStream else conn.errorStream
            val responseText = stream?.use { input ->
                BufferedReader(InputStreamReader(input)).use { reader ->
                    buildString {
                        while (true) {
                            val line = reader.readLine() ?: break
                            append(line)
                        }
                    }
                }
            }.orEmpty()

            if (conn.responseCode !in 200..299) {
                val error = runCatching {
                    JSONObject(responseText).optJSONObject("error")?.optString("message").orEmpty()
                }.getOrDefault("")
                throw IllegalStateException(
                    if (error.isNotBlank()) "HTTP ${conn.responseCode}: $error" else "HTTP ${conn.responseCode}"
                )
            }

            val root = JSONObject(responseText)
            val content = root
                .optJSONArray("choices")
                ?.optJSONObject(0)
                ?.optJSONObject("message")
                ?.optString("content")
                .orEmpty()
                .trim()
            if (content.isBlank()) {
                throw IllegalStateException("Пустой ответ модели")
            }
            content
        } finally {
            conn.disconnect()
        }
    }

    private fun restoreFromZip(context: Context, uri: Uri, dbDir: File, targetDbFileName: String): Boolean {
        context.contentResolver.openInputStream(uri)?.use { input ->
            val tempDir = File(dbDir, "restore_tmp_${System.currentTimeMillis()}")
            if (!tempDir.exists()) tempDir.mkdirs()
            ZipInputStream(input).use { zip ->
                var entry = zip.nextEntry
                while (entry != null) {
                    val name = File(entry.name).name
                    val lower = name.lowercase(Locale.ROOT)
                    if (!entry.isDirectory && (lower.endsWith(".db") || lower.endsWith(".db-wal") || lower.endsWith(".db-shm"))) {
                        val outFile = File(tempDir, name)
                        FileOutputStream(outFile).use { output -> zip.copyTo(output) }
                    }
                    zip.closeEntry()
                    entry = zip.nextEntry
                }
            }
            val extracted = tempDir.listFiles().orEmpty()
            val sourceDb = extracted.firstOrNull { it.name.equals(targetDbFileName, ignoreCase = true) }
                ?: extracted.firstOrNull { it.name.lowercase(Locale.ROOT).endsWith(".db") }
                ?: run {
                    tempDir.deleteRecursively()
                    return false
                }

            cleanupDatabaseFiles(dbDir, targetDbFileName)

            val targetDb = File(dbDir, targetDbFileName)
            sourceDb.copyTo(targetDb, overwrite = true)

            val sourceWal = extracted.firstOrNull { it.name.equals("${sourceDb.name}-wal", ignoreCase = true) }
            val sourceShm = extracted.firstOrNull { it.name.equals("${sourceDb.name}-shm", ignoreCase = true) }
            if (sourceWal != null) {
                sourceWal.copyTo(File(dbDir, "$targetDbFileName-wal"), overwrite = true)
            }
            if (sourceShm != null) {
                sourceShm.copyTo(File(dbDir, "$targetDbFileName-shm"), overwrite = true)
            }
            tempDir.deleteRecursively()
        } ?: run {
            throw IllegalStateException("Не удалось открыть zip бэкап")
        }
        return true
    }

    private fun cleanupDatabaseFiles(dbDir: File, dbFileName: String) {
        listOf(
            File(dbDir, dbFileName),
            File(dbDir, "$dbFileName-wal"),
            File(dbDir, "$dbFileName-shm")
        ).forEach { file ->
            if (file.exists() && !file.delete()) {
                throw IllegalStateException("Не удалось удалить файл ${file.name} перед восстановлением")
            }
        }
    }

    private fun restartApplication(context: Context) {
        val launchIntent = context.packageManager.getLaunchIntentForPackage(context.packageName)?.apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK)
        }
        if (launchIntent != null) {
            context.startActivity(launchIntent)
        }
        exitProcess(0)
    }

    private suspend fun seedIfNeeded() {
        if (dao.monthCount() > 0) return
        var idx = 0
        var ym = YearMonth.of(2025, 6)
        val end = YearMonth.of(2030, 12)
        while (!ym.isAfter(end)) {
            val id = ym.toString()
            dao.upsertMonth(
                MonthEntity(
                    id = id,
                    title = ym.month.getDisplayName(TextStyle.FULL, Locale("ru")) + " ${ym.year}",
                    orderIndex = idx,
                    debtLeft = if (idx == 0) 428_100.0 else 0.0
                )
            )
            listOf("Отжимания", "Заработок", "Расход", "Денег в наличии", "Отложено денег", "Остаток долгов")
                .forEachIndexed { order, title ->
                    dao.upsertMainRow(MainRowEntity(monthId = id, title = title, sortOrder = order))
                }
            idx++
            ym = ym.plusMonths(1)
        }

        dao.upsertExpenseSection(ExpenseSectionEntity("Обычные"))
        dao.upsertExpenseSection(ExpenseSectionEntity("Развлечения"))
        dao.upsertExpenseSection(ExpenseSectionEntity("В накопления"))

        dao.upsertDebt(DebtEntity(name = "Валера", amount = 0.0))
        dao.upsertDebt(DebtEntity(name = "Кредиты", amount = 428_100.0))
        dao.upsertDebt(DebtEntity(name = "Мама", amount = 0.0))
    }

    private suspend fun syncCategoriesFromRows() {
        dao.fetchDistinctUsedCategories().forEach { cat ->
            val trimmed = cat.trim()
            if (trimmed.isNotBlank()) {
                dao.insertCategoryIfMissing(trimmed, CATEGORY_BOTH)
            }
        }
        dao.getDebtsSnapshot().forEach { debt ->
            val debtName = debt.name.trim()
            if (debtName.isBlank()) return@forEach
            dao.insertCategoryIfMissing(debtName, CATEGORY_DEBT)
        }
    }

    private suspend fun adjustDebtByCategory(categoryName: String, delta: Double) {
        val trimmed = categoryName.trim()
        if (trimmed.isBlank()) return
        val categoryType = uiState.value.categories.firstOrNull { it.name.equals(trimmed, ignoreCase = true) }?.type
        if (categoryType != CATEGORY_DEBT && categoryType != CATEGORY_CREDIT) return

        val debt = uiState.value.debts.firstOrNull { it.name.trim().equals(trimmed, ignoreCase = true) }
        if (debt == null) {
            dao.upsertDebt(DebtEntity(name = trimmed, amount = delta.coerceAtLeast(0.0)))
            return
        }
        val next = (debt.amount + delta).coerceAtLeast(0.0)
        dao.upsertDebt(debt.copy(amount = next))
    }

    private suspend fun ensureCategoryForIncome(name: String) {
        val existing = uiState.value.categories.firstOrNull { it.name == name }
        val nextType = when (existing?.type) {
            CATEGORY_EXPENSE -> CATEGORY_BOTH
            null -> CATEGORY_INCOME
            else -> existing.type
        }
        dao.upsertCategory(CategoryEntity(name, nextType))
    }

    private suspend fun ensureCategoryForExpense(name: String) {
        val existing = uiState.value.categories.firstOrNull { it.name == name }
        val nextType = when (existing?.type) {
            CATEGORY_INCOME -> CATEGORY_BOTH
            null -> CATEGORY_EXPENSE
            else -> existing.type
        }
        dao.upsertCategory(CategoryEntity(name, nextType))
    }

    private fun daoDebtSum(
        months: List<MonthEntity>,
        monthId: String,
        incomes: List<IncomeRowEntity>,
        expenses: List<ExpenseRowEntity>
    ): Double {
        val plannerDebt = uiState.value.planner.lastOrNull()?.debtLeft
        return plannerDebt ?: uiState.value.debts.sumOf { it.amount }.takeIf { it > 0 }
            ?: (months.firstOrNull { it.id == monthId }?.debtLeft ?: 0.0)
    }

    private fun launchIO(block: suspend () -> Unit) {
        viewModelScope.launch(Dispatchers.IO) { block() }
    }

    private fun formatDateFromMillis(millis: Long): String {
        return Instant.ofEpochMilli(millis)
            .atZone(ZoneId.systemDefault())
            .toLocalDate()
            .format(DateTimeFormatter.ofPattern("dd.MM.yyyy"))
    }

    private fun normalizeHoldDurationsCsv(raw: String): String {
        return raw
            .split(',', ';', ' ')
            .mapNotNull { token -> token.trim().toIntOrNull()?.coerceAtLeast(0) }
            .joinToString(",")
    }

    private fun normalizeAchievementFrame(raw: String): String {
        return when (raw.trim().uppercase(Locale.ROOT)) {
            ACHIEVEMENT_FRAME_SILVER -> ACHIEVEMENT_FRAME_SILVER
            ACHIEVEMENT_FRAME_GOLD -> ACHIEVEMENT_FRAME_GOLD
            else -> ACHIEVEMENT_FRAME_BRONZE
        }
    }

    private fun normalizeTimeCategory(raw: String): String {
        return when (raw.trim().uppercase(Locale.ROOT)) {
            TIME_CATEGORY_USELESS -> TIME_CATEGORY_USELESS
            TIME_CATEGORY_HARMFUL -> TIME_CATEGORY_HARMFUL
            else -> TIME_CATEGORY_USEFUL
        }
    }

    private suspend fun refreshDailyTimePromptForToday() {
        val today = LocalDate.now()
        val seenDate = prefs.getString(PREF_DAILY_TIME_PROMPT_SEEN_DATE, "") ?: ""
        if (seenDate == today.toString() && dailyTimePrompt.value != null) {
            dailyTimePrompt.value = buildDailyTimePrompt(today)
        }
    }

    private suspend fun buildDailyTimePrompt(today: LocalDate): DailyTimePrompt? {
        val yesterday = today.minusDays(1)
        val todayKey = today.toString()
        val yesterdayKey = yesterday.toString()
        val todayInfo = dao.getTimeDayInfo(todayKey)
        val yesterdayInfo = dao.getTimeDayInfo(yesterdayKey)
        val yesterdayEntries = dao.getTimeEntriesByDate(yesterdayKey)
        val yesterdayGaps = calculateTimeGaps(
            entries = yesterdayEntries,
            dayStartMinute = yesterdayInfo?.wakeUpMinute ?: 0,
            dayEndMinute = yesterdayInfo?.sleepMinute ?: 1440
        )
        val hasAnythingMissing = todayInfo?.wakeUpMinute == null ||
            yesterdayInfo?.sleepMinute == null ||
            yesterdayGaps.isNotEmpty()
        if (!hasAnythingMissing) return null
        return DailyTimePrompt(
            todayDate = todayKey,
            yesterdayDate = yesterdayKey,
            wakeUpTodayMinute = todayInfo?.wakeUpMinute,
            sleepYesterdayMinute = yesterdayInfo?.sleepMinute,
            yesterdayGaps = yesterdayGaps
        )
    }

    private fun hasTimeOverlap(
        existing: List<TimeEntryEntity>,
        startMinute: Int,
        endMinute: Int
    ): Boolean {
        return existing.any { row ->
            startMinute < row.endMinute && endMinute > row.startMinute
        }
    }

    private suspend fun syncTrackedAchievements() {
        val currentAchievements = uiState.value.achievements
        if (currentAchievements.isEmpty()) return
        val habitLogs = uiState.value.habitLogs
        val doneDaysByHabit = habitLogs
            .groupBy { it.habitId }
            .mapValues { (_, rows) -> rows.map { it.doneDate }.distinct().size }

        var unlockedAny = false
        currentAchievements
            .filter { it.trackedHabitId != null && it.targetDays > 0 && it.achievedAtMillis == null }
            .forEach { achievement ->
                val habitId = achievement.trackedHabitId ?: return@forEach
                val progressDays = doneDaysByHabit[habitId] ?: 0
                if (progressDays >= achievement.targetDays) {
                    dao.upsertAchievement(achievement.copy(achievedAtMillis = System.currentTimeMillis()))
                    unlockedAny = true
                }
            }
        val totalSavings = uiState.value.totalSavings
        currentAchievements
            .filter { it.trackedHabitId == null && it.trackedSavingsTarget > 0.0 && it.achievedAtMillis == null }
            .forEach { achievement ->
                if (totalSavings >= achievement.trackedSavingsTarget) {
                    dao.upsertAchievement(achievement.copy(achievedAtMillis = System.currentTimeMillis()))
                    unlockedAny = true
                }
            }
        if (unlockedAny) {
            message.value = "Новое достижение получено"
        }
    }

    private fun buildTaskStats(tasks: List<TodoTaskEntity>): TaskStats {
        val now = System.currentTimeMillis()
        val total = tasks.size
        val completed = tasks.count { it.isDone }
        val open = total - completed
        val overdue = tasks.count { !it.isDone && (it.deadlineAtMillis ?: Long.MAX_VALUE) < now }
        val completionRate = if (total == 0) 0 else ((completed * 100.0) / total).toInt()
        return TaskStats(total = total, completed = completed, open = open, overdue = overdue, completionRate = completionRate)
    }

    private fun buildHabitStats(habits: List<HabitEntity>, logs: List<HabitLogEntity>): HabitStats {
        val active = habits.filter { !it.archived }
        val today = LocalDate.now()
        val todayKey = today.toString()
        val doneTodaySet = logs.asSequence()
            .filter { it.doneDate == todayKey }
            .map { it.habitId }
            .toSet()
        val dueToday = active.count { isHabitDueOnDate(it, today) }
        val completedToday = active.count { it.id in doneTodaySet }
        val completionRateToday = if (dueToday == 0) 0 else ((completedToday * 100.0) / dueToday).toInt()
        val fromDate = today.minusDays(29).toString()
        val logsLast30Days = logs.count { it.doneDate >= fromDate }
        return HabitStats(
            activeHabits = active.size,
            completedToday = completedToday,
            dueToday = dueToday,
            logsLast30Days = logsLast30Days,
            completionRateToday = completionRateToday
        )
    }

    private fun ensureMonthEditable(monthId: String): Boolean {
        val month = uiState.value.months.firstOrNull { it.id == monthId } ?: return true
        if (month.isClosed) {
            message.value = "Месяц закрыт. Редактирование недоступно"
            return false
        }
        return true
    }

    private fun resolveDefaultMonthId(months: List<MonthEntity>, selected: String): String {
        if (selected.isNotBlank()) return selected
        if (months.isEmpty()) return ""
        val currentMonthId = YearMonth.now().toString()
        return if (months.any { it.id == currentMonthId }) currentMonthId else months.last().id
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

    class Factory(private val application: Application) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T = LifeGameViewModel(application) as T
    }

    private fun normalizeGoalSection(section: String): String {
        val key = section.trim().lowercase(Locale.getDefault())
        return when {
            "жел" in key || "wish" in key -> GOAL_SECTION_WISH
            "арх" in key || "archive" in key -> GOAL_SECTION_ARCHIVE
            "мел" in key || "small" in key -> GOAL_SECTION_SMALL
            "месяц" in key || "month" in key -> GOAL_SECTION_MONTH
            "глоб" in key || "global" in key -> GOAL_SECTION_GLOBAL
            key.isBlank() -> GOAL_SECTION_GLOBAL
            else -> GOAL_SECTION_GLOBAL
        }
    }
}

fun isHabitDueOnDate(habit: HabitEntity, date: LocalDate): Boolean {
    return when (habit.frequencyType) {
        LifeGameViewModel.HABIT_DAILY -> true
        LifeGameViewModel.HABIT_WEEKLY -> {
            val days = habit.daysOfWeekCsv.split(",")
                .mapNotNull { it.trim().toIntOrNull() }
                .toSet()
            date.dayOfWeek.value in days
        }
        LifeGameViewModel.HABIT_INTERVAL -> {
            val created = runCatching {
                java.time.Instant.ofEpochMilli(habit.createdAtMillis).atZone(ZoneId.systemDefault()).toLocalDate()
            }.getOrDefault(date)
            val delta = java.time.temporal.ChronoUnit.DAYS.between(created, date).toInt()
            delta >= 0 && delta % habit.intervalDays.coerceAtLeast(1) == 0
        }
        else -> true
    }
}

fun calculateTimeGaps(
    entries: List<TimeEntryEntity>,
    dayStartMinute: Int = 0,
    dayEndMinute: Int = 1440
): List<TimeGap> {
    val normalizedStart = dayStartMinute.coerceIn(0, 1439)
    val normalizedEnd = dayEndMinute.coerceIn(1, 1440)
    if (normalizedEnd <= normalizedStart) return emptyList()

    val sorted = entries
        .asSequence()
        .map {
            it.startMinute.coerceIn(0, 1439) to it.endMinute.coerceIn(1, 1440)
        }
        .filter { (start, end) -> end > start }
        .sortedBy { it.first }
        .toList()

    if (sorted.isEmpty()) return listOf(TimeGap(normalizedStart, normalizedEnd))

    val gaps = mutableListOf<TimeGap>()
    var cursor = normalizedStart
    sorted.forEach { (startRaw, endRaw) ->
        val start = startRaw.coerceAtLeast(normalizedStart)
        val end = endRaw.coerceAtMost(normalizedEnd)
        if (end <= normalizedStart || start >= normalizedEnd) return@forEach
        if (start > cursor) {
            gaps += TimeGap(cursor, start)
        }
        if (end > cursor) {
            cursor = end
        }
    }
    if (cursor < normalizedEnd) {
        gaps += TimeGap(cursor, normalizedEnd)
    }
    return gaps
}

private data class MonthScopedBlock(
    val months: List<MonthEntity>,
    val monthId: String,
    val mainRows: List<MainRowEntity>,
    val incomes: List<IncomeRowEntity>,
    val expenses: List<ExpenseRowEntity>,
    val categories: List<CategoryEntity>,
    val sections: List<ExpenseSectionEntity>,
    val totalSavings: Double,
    val savingsByCategory: List<SavingsByCategoryEntity>
)

private data class MonthScopedBase(
    val mainRows: List<MainRowEntity>,
    val incomes: List<IncomeRowEntity>,
    val expenses: List<ExpenseRowEntity>,
    val categories: List<CategoryEntity>,
    val sections: List<ExpenseSectionEntity>
)

private data class GlobalBlockA(
    val debts: List<DebtEntity>,
    val planner: List<PlannerRowEntity>,
    val tasks: List<DayTaskEntity>,
    val goals: List<GoalEntity>,
    val questions: List<QuestionEntity>,
    val monthlyPayments: List<MonthlyPaymentEntity>
)

private data class GlobalBaseA(
    val debts: List<DebtEntity>,
    val planner: List<PlannerRowEntity>,
    val tasks: List<DayTaskEntity>,
    val goals: List<GoalEntity>,
    val questions: List<QuestionEntity>
)

private data class GlobalBlockB(
    val identityRows: List<IdentityRowEntity>,
    val traits: List<TraitEntity>
)

private data class ProjectBlock(
    val projects: List<ProjectEntity>,
    val projectTransactions: List<ProjectTransactionEntity>
)

private data class TasksHabitsBlock(
    val taskCategories: List<TaskCategoryEntity>,
    val todoTasks: List<TodoTaskEntity>,
    val habits: List<HabitEntity>,
    val habitLogs: List<HabitLogEntity>,
    val taskStats: TaskStats,
    val habitStats: HabitStats
)

private data class WimHofBlock(
    val sessions: List<WimHofSessionEntity>,
    val coldShowerLogs: List<ColdShowerLogEntity>
)

private data class TimeTrackingBlock(
    val entries: List<TimeEntryEntity>,
    val dayInfo: List<TimeDayInfoEntity>
)

private data class MeBlock(
    val vision: MeVisionEntity?,
    val currentItems: List<MeCurrentItemEntity>,
    val achievedItems: List<MeAchievedItemEntity>,
    val futureLetters: List<MeFutureLetterEntity>
)
