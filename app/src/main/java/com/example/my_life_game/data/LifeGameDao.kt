package com.example.my_life_game.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface LifeGameDao {
    @Query("SELECT * FROM months ORDER BY orderIndex")
    fun observeMonths(): Flow<List<MonthEntity>>

    @Query("SELECT * FROM main_rows WHERE monthId = :monthId ORDER BY sortOrder")
    fun observeMainRows(monthId: String): Flow<List<MainRowEntity>>

    @Query("SELECT * FROM income_rows WHERE monthId = :monthId ORDER BY date")
    fun observeIncomeRows(monthId: String): Flow<List<IncomeRowEntity>>

    @Query("SELECT * FROM expense_rows WHERE monthId = :monthId ORDER BY date")
    fun observeExpenseRows(monthId: String): Flow<List<ExpenseRowEntity>>

    @Query("SELECT COALESCE(SUM(amount), 0) FROM expense_rows WHERE monthId <= :monthId AND bucket = 'В накопления'")
    fun observeTotalSavedUpToMonth(monthId: String): Flow<Double>

    @Query(
        "SELECT category, COALESCE(SUM(amount), 0) AS amount " +
            "FROM expense_rows " +
            "WHERE monthId <= :monthId AND bucket = 'В накопления' " +
            "GROUP BY category " +
            "ORDER BY amount DESC"
    )
    fun observeSavingsByCategoryUpToMonth(monthId: String): Flow<List<SavingsByCategoryEntity>>

    @Query("SELECT * FROM expense_sections ORDER BY name")
    fun observeExpenseSections(): Flow<List<ExpenseSectionEntity>>

    @Query("SELECT * FROM categories ORDER BY name")
    fun observeCategories(): Flow<List<CategoryEntity>>

    @Query(
        "SELECT name, COUNT(*) AS usageCount FROM (" +
            "SELECT TRIM(name) AS name FROM income_rows WHERE TRIM(name) != '' " +
            "UNION ALL " +
            "SELECT TRIM(category) AS name FROM expense_rows WHERE TRIM(category) != ''" +
            ") GROUP BY name ORDER BY usageCount DESC, name COLLATE NOCASE ASC"
    )
    fun observeCategoryUsage(): Flow<List<CategoryUsageEntity>>

    @Query("SELECT * FROM debts ORDER BY id")
    fun observeDebts(): Flow<List<DebtEntity>>

    @Query("SELECT * FROM debts ORDER BY id")
    suspend fun getDebtsSnapshot(): List<DebtEntity>

    @Query("SELECT * FROM planner_rows ORDER BY date")
    fun observePlannerRows(): Flow<List<PlannerRowEntity>>

    @Query("SELECT * FROM day_tasks ORDER BY startHour")
    fun observeTasks(): Flow<List<DayTaskEntity>>

    @Query("SELECT * FROM goals ORDER BY section, sortOrder, id")
    fun observeGoals(): Flow<List<GoalEntity>>

    @Query("SELECT * FROM questions ORDER BY id")
    fun observeQuestions(): Flow<List<QuestionEntity>>

    @Query("SELECT * FROM identity_rows ORDER BY section, id")
    fun observeIdentityRows(): Flow<List<IdentityRowEntity>>

    @Query("SELECT * FROM traits ORDER BY state, id")
    fun observeTraits(): Flow<List<TraitEntity>>

    @Query("SELECT * FROM monthly_payments ORDER BY dayOfMonth, id")
    fun observeMonthlyPayments(): Flow<List<MonthlyPaymentEntity>>

    @Query("SELECT * FROM projects ORDER BY createdAt DESC, id DESC")
    fun observeProjects(): Flow<List<ProjectEntity>>

    @Query("SELECT * FROM project_transactions ORDER BY date DESC, id DESC")
    fun observeProjectTransactions(): Flow<List<ProjectTransactionEntity>>

    @Query("SELECT * FROM task_categories ORDER BY name")
    fun observeTaskCategories(): Flow<List<TaskCategoryEntity>>

    @Query("SELECT * FROM todo_tasks ORDER BY isDone ASC, CASE WHEN deadlineAtMillis IS NULL THEN 1 ELSE 0 END ASC, deadlineAtMillis ASC, createdAtMillis DESC")
    fun observeTodoTasks(): Flow<List<TodoTaskEntity>>

    @Query("SELECT * FROM habits WHERE archived = 0 ORDER BY title")
    fun observeHabits(): Flow<List<HabitEntity>>

    @Query("SELECT * FROM habit_logs ORDER BY doneDate DESC, id DESC")
    fun observeHabitLogs(): Flow<List<HabitLogEntity>>

    @Query("SELECT * FROM time_entries ORDER BY date DESC, startMinute ASC, endMinute ASC, id ASC")
    fun observeTimeEntries(): Flow<List<TimeEntryEntity>>

    @Query("SELECT * FROM time_day_info ORDER BY date DESC")
    fun observeTimeDayInfo(): Flow<List<TimeDayInfoEntity>>

    @Query("SELECT * FROM wim_hof_sessions ORDER BY date DESC, id DESC")
    fun observeWimHofSessions(): Flow<List<WimHofSessionEntity>>

    @Query("SELECT * FROM cold_shower_logs ORDER BY date DESC, id DESC")
    fun observeColdShowerLogs(): Flow<List<ColdShowerLogEntity>>

    @Query("SELECT * FROM achievements ORDER BY CASE WHEN achievedAtMillis IS NULL THEN 1 ELSE 0 END, achievedAtMillis DESC, createdAtMillis DESC, id DESC")
    fun observeAchievements(): Flow<List<AchievementEntity>>

    @Query("SELECT * FROM achievements WHERE LOWER(TRIM(title)) = LOWER(TRIM(:title)) LIMIT 1")
    suspend fun getAchievementByTitle(title: String): AchievementEntity?

    @Query("SELECT * FROM me_vision WHERE id = 1")
    fun observeMeVision(): Flow<MeVisionEntity?>

    @Query("SELECT * FROM me_current_items ORDER BY isActive DESC, createdAtMillis DESC, id DESC")
    fun observeMeCurrentItems(): Flow<List<MeCurrentItemEntity>>

    @Query("SELECT * FROM me_achieved_items ORDER BY hasIt DESC, updatedAtMillis DESC, id DESC")
    fun observeMeAchievedItems(): Flow<List<MeAchievedItemEntity>>

    @Query("SELECT * FROM me_future_letters ORDER BY createdAtMillis DESC, id DESC")
    fun observeMeFutureLetters(): Flow<List<MeFutureLetterEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertMonth(month: MonthEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertMainRow(row: MainRowEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertIncomeRow(row: IncomeRowEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertExpenseRow(row: ExpenseRowEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertExpenseSection(row: ExpenseSectionEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertCategory(row: CategoryEntity)

    @Query("INSERT OR IGNORE INTO categories(name, type) VALUES(:name, :type)")
    suspend fun insertCategoryIfMissing(name: String, type: String)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertDebt(row: DebtEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertPlannerRow(row: PlannerRowEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertTask(row: DayTaskEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertGoal(row: GoalEntity)

    @Query("SELECT COALESCE(MAX(sortOrder), -1) FROM goals WHERE section = :section")
    suspend fun getMaxGoalSortOrder(section: String): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertQuestion(row: QuestionEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertIdentityRow(row: IdentityRowEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertTrait(row: TraitEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertMonthlyPayment(row: MonthlyPaymentEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertProject(row: ProjectEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertProjectTransaction(row: ProjectTransactionEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertTaskCategory(row: TaskCategoryEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertTodoTask(row: TodoTaskEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertHabit(row: HabitEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertHabitLog(row: HabitLogEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertTimeEntry(row: TimeEntryEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertTimeDayInfo(row: TimeDayInfoEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertWimHofSession(row: WimHofSessionEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertColdShowerLog(row: ColdShowerLogEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAchievement(row: AchievementEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertMeVision(row: MeVisionEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertMeCurrentItem(row: MeCurrentItemEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertMeAchievedItem(row: MeAchievedItemEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertMeFutureLetter(row: MeFutureLetterEntity)

    @Query("DELETE FROM main_rows WHERE id = :id")
    suspend fun deleteMainRow(id: Long)

    @Query("DELETE FROM debts WHERE id = :id")
    suspend fun deleteDebt(id: Long)

    @Query("DELETE FROM income_rows WHERE id = :id")
    suspend fun deleteIncome(id: Long)

    @Query("DELETE FROM expense_rows WHERE id = :id")
    suspend fun deleteExpense(id: Long)

    @Query("DELETE FROM expense_rows WHERE bucket = 'В накопления' AND category = :category")
    suspend fun deleteSavingsByCategory(category: String)

    @Query("DELETE FROM planner_rows WHERE id = :id")
    suspend fun deletePlannerRow(id: Long)

    @Query("DELETE FROM expense_sections WHERE name = :name")
    suspend fun deleteExpenseSection(name: String)

    @Query("DELETE FROM categories WHERE name = :name")
    suspend fun deleteCategory(name: String)

    @Query("UPDATE income_rows SET name = :newName WHERE name = :oldName")
    suspend fun renameIncomeCategory(oldName: String, newName: String)

    @Query("UPDATE expense_rows SET category = :newName WHERE category = :oldName")
    suspend fun renameExpenseCategory(oldName: String, newName: String)

    @Query("SELECT (SELECT COUNT(*) FROM income_rows WHERE name = :name) + (SELECT COUNT(*) FROM expense_rows WHERE category = :name)")
    suspend fun categoryUsageCount(name: String): Int

    @Query(
        "SELECT DISTINCT value FROM (" +
            "SELECT TRIM(name) AS value FROM income_rows WHERE TRIM(name) != '' " +
            "UNION " +
            "SELECT TRIM(category) AS value FROM expense_rows WHERE TRIM(category) != ''" +
            ") ORDER BY value"
    )
    suspend fun fetchDistinctUsedCategories(): List<String>

    @Query("SELECT COUNT(*) FROM months")
    suspend fun monthCount(): Int

    @Query("SELECT COALESCE(SUM(amount), 0) FROM income_rows WHERE monthId = :monthId AND skipInIncome = 0")
    suspend fun getIncomeFactForMonth(monthId: String): Double

    @Query("SELECT COALESCE(SUM(amount), 0) FROM expense_rows WHERE monthId = :monthId")
    suspend fun getExpenseFactForMonth(monthId: String): Double

    @Query("SELECT COALESCE(SUM(amount), 0) FROM expense_rows WHERE monthId = :monthId AND bucket = 'В накопления'")
    suspend fun getSavedMoneyForMonth(monthId: String): Double

    @Query("SELECT COALESCE(SUM(amount), 0) FROM expense_rows WHERE monthId <= :monthId AND bucket = 'В накопления'")
    suspend fun getTotalSavedUpToMonth(monthId: String): Double

    @Query("DELETE FROM months")
    suspend fun clearMonths()

    @Query("DELETE FROM main_rows")
    suspend fun clearMainRows()

    @Query("DELETE FROM income_rows")
    suspend fun clearIncome()

    @Query("DELETE FROM expense_rows")
    suspend fun clearExpenses()

    @Query("DELETE FROM expense_sections")
    suspend fun clearExpenseSections()

    @Query("DELETE FROM categories")
    suspend fun clearCategories()

    @Query("DELETE FROM debts")
    suspend fun clearDebts()

    @Query("DELETE FROM planner_rows")
    suspend fun clearPlanner()

    @Query("DELETE FROM day_tasks")
    suspend fun clearTasks()

    @Query("DELETE FROM goals")
    suspend fun clearGoals()

    @Query("DELETE FROM goals WHERE id = :id")
    suspend fun deleteGoal(id: Long)

    @Query("DELETE FROM questions")
    suspend fun clearQuestions()

    @Query("DELETE FROM identity_rows")
    suspend fun clearIdentityRows()

    @Query("DELETE FROM traits")
    suspend fun clearTraits()

    @Query("DELETE FROM monthly_payments WHERE id = :id")
    suspend fun deleteMonthlyPayment(id: Long)

    @Query("DELETE FROM monthly_payments")
    suspend fun clearMonthlyPayments()

    @Query("DELETE FROM projects WHERE id = :id")
    suspend fun deleteProject(id: Long)

    @Query("DELETE FROM project_transactions WHERE id = :id")
    suspend fun deleteProjectTransaction(id: Long)

    @Query("DELETE FROM project_transactions WHERE projectId = :projectId")
    suspend fun deleteProjectTransactionsByProjectId(projectId: Long)

    @Query("DELETE FROM task_categories WHERE id = :id")
    suspend fun deleteTaskCategory(id: Long)

    @Query("UPDATE todo_tasks SET categoryId = NULL WHERE categoryId = :categoryId")
    suspend fun detachTasksFromCategory(categoryId: Long)

    @Query("UPDATE habits SET categoryId = NULL WHERE categoryId = :categoryId")
    suspend fun detachHabitsFromCategory(categoryId: Long)

    @Query("DELETE FROM todo_tasks WHERE id = :id")
    suspend fun deleteTodoTask(id: Long)

    @Query("DELETE FROM habits WHERE id = :id")
    suspend fun deleteHabit(id: Long)

    @Query("UPDATE achievements SET trackedHabitId = NULL, targetDays = 0 WHERE trackedHabitId = :habitId")
    suspend fun detachAchievementsFromHabit(habitId: Long)

    @Query("DELETE FROM achievements WHERE id = :id")
    suspend fun deleteAchievement(id: Long)

    @Query("DELETE FROM time_entries WHERE id = :id")
    suspend fun deleteTimeEntry(id: Long)

    @Query("DELETE FROM habit_logs WHERE id = :id")
    suspend fun deleteHabitLog(id: Long)

    @Query("DELETE FROM habit_logs WHERE habitId = :habitId")
    suspend fun deleteHabitLogsByHabitId(habitId: Long)

    @Query("SELECT COUNT(*) FROM habit_logs WHERE habitId = :habitId AND doneDate = :doneDate")
    suspend fun habitDoneCountForDate(habitId: Long, doneDate: String): Int

    @Query("DELETE FROM habit_logs WHERE habitId = :habitId AND doneDate = :doneDate")
    suspend fun deleteHabitLogByDate(habitId: Long, doneDate: String)

    @Query("SELECT * FROM todo_tasks WHERE isDone = 0")
    suspend fun getOpenTodoTasksSnapshot(): List<TodoTaskEntity>

    @Query("SELECT * FROM habits WHERE archived = 0")
    suspend fun getActiveHabitsSnapshot(): List<HabitEntity>

    @Query("SELECT * FROM habit_logs WHERE doneDate = :doneDate")
    suspend fun getHabitLogsByDate(doneDate: String): List<HabitLogEntity>

    @Query("SELECT * FROM time_entries WHERE date = :date ORDER BY startMinute ASC, endMinute ASC, id ASC")
    suspend fun getTimeEntriesByDate(date: String): List<TimeEntryEntity>

    @Query("SELECT * FROM time_entries WHERE LOWER(TRIM(activity)) = LOWER(TRIM(:activity))")
    suspend fun getTimeEntriesByActivity(activity: String): List<TimeEntryEntity>

    @Query("SELECT * FROM time_day_info WHERE date = :date LIMIT 1")
    suspend fun getTimeDayInfo(date: String): TimeDayInfoEntity?

    @Query("UPDATE todo_tasks SET reminderSentForDeadlineMillis = :deadlineMillis WHERE id = :id")
    suspend fun markTodoReminderSent(id: Long, deadlineMillis: Long)

    @Query("UPDATE habits SET lastReminderDate = :date WHERE id = :id")
    suspend fun markHabitReminderSent(id: Long, date: String)

    @Query("DELETE FROM projects")
    suspend fun clearProjects()

    @Query("DELETE FROM project_transactions")
    suspend fun clearProjectTransactions()

    @Query("DELETE FROM task_categories")
    suspend fun clearTaskCategories()

    @Query("DELETE FROM todo_tasks")
    suspend fun clearTodoTasks()

    @Query("DELETE FROM habits")
    suspend fun clearHabits()

    @Query("DELETE FROM habit_logs")
    suspend fun clearHabitLogs()

    @Query("DELETE FROM wim_hof_sessions")
    suspend fun clearWimHofSessions()

    @Query("DELETE FROM cold_shower_logs")
    suspend fun clearColdShowerLogs()

    @Query("DELETE FROM achievements")
    suspend fun clearAchievements()

    @Query("DELETE FROM time_entries")
    suspend fun clearTimeEntries()

    @Query("DELETE FROM time_day_info")
    suspend fun clearTimeDayInfo()

    @Query("UPDATE me_current_items SET isActive = 0, archivedAtMillis = :archivedAtMillis WHERE id = :id")
    suspend fun archiveMeCurrentItem(id: Long, archivedAtMillis: Long)

    @Query("DELETE FROM me_current_items WHERE id = :id")
    suspend fun deleteMeCurrentItem(id: Long)

    @Query("DELETE FROM me_achieved_items WHERE id = :id")
    suspend fun deleteMeAchievedItem(id: Long)

    @Query("UPDATE me_future_letters SET openedAtMillis = :openedAtMillis WHERE id = :id")
    suspend fun markFutureLetterOpened(id: Long, openedAtMillis: Long)

    @Query("DELETE FROM me_future_letters WHERE id = :id")
    suspend fun deleteMeFutureLetter(id: Long)

    @Query("DELETE FROM me_vision")
    suspend fun clearMeVision()

    @Query("DELETE FROM me_current_items")
    suspend fun clearMeCurrentItems()

    @Query("DELETE FROM me_achieved_items")
    suspend fun clearMeAchievedItems()

    @Query("DELETE FROM me_future_letters")
    suspend fun clearMeFutureLetters()
}
