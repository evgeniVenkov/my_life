package com.example.my_life_game.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "months")
data class MonthEntity(
    @PrimaryKey val id: String,
    val title: String,
    val orderIndex: Int,
    val pushupsPlan: Int = 0,
    val pushupsFact: Int = 0,
    val pushupsStatus: String = "",
    val pushupsComment: String = "",
    val incomePlan: Double = 0.0,
    val incomeFact: Double = 0.0,
    val expenseFact: Double = 0.0,
    val cashOnHand: Double = 0.0,
    val savedMoney: Double = 0.0,
    val debtLeft: Double = 0.0,
    val monthComment: String = "",
    val carryFromPrev: Double = 0.0,
    val isClosed: Boolean = false
)

@Entity(tableName = "main_rows")
data class MainRowEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val monthId: String,
    val title: String,
    val planValue: Double = 0.0,
    val factValue: Double = 0.0,
    val status: String = "",
    val comment: String = "",
    val sortOrder: Int = 0
)

@Entity(tableName = "income_rows")
data class IncomeRowEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val monthId: String,
    val date: String,
    val name: String,
    val amount: Double,
    val skipInIncome: Boolean = false
)

@Entity(tableName = "expense_rows")
data class ExpenseRowEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val monthId: String,
    val date: String,
    val category: String,
    val amount: Double,
    val bucket: String = "Обычные"
)

@Entity(tableName = "expense_sections")
data class ExpenseSectionEntity(
    @PrimaryKey val name: String
)

@Entity(tableName = "categories")
data class CategoryEntity(
    @PrimaryKey val name: String,
    val type: String = "BOTH"
)

@Entity(tableName = "debts")
data class DebtEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val amount: Double,
    val isCredit: Boolean = false,
    val creditPrincipal: Double = 0.0,
    val creditRateAnnual: Double = 0.0,
    val creditMonthlyPayment: Double = 0.0,
    val creditTermMonths: Int = 0
)

@Entity(tableName = "planner_rows")
data class PlannerRowEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val date: String,
    val earned: Double,
    val creditPaid: Double,
    val saved: Double,
    val debtLeft: Double
)

@Entity(tableName = "day_tasks")
data class DayTaskEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val startHour: Int,
    val endHour: Int,
    val title: String,
    val done: Boolean = false
)

@Entity(tableName = "goals")
data class GoalEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val section: String,
    val previousSection: String = "",
    val text: String,
    val done: Boolean = false,
    val reward: String = "",
    val note: String = "",
    val sortOrder: Int = 0
)

@Entity(tableName = "questions")
data class QuestionEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val question: String,
    val answer: String = ""
)

@Entity(tableName = "identity_rows")
data class IdentityRowEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val section: String,
    val text: String
)

@Entity(tableName = "traits")
data class TraitEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val state: String,
    val text: String
)

@Entity(tableName = "monthly_payments")
data class MonthlyPaymentEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val categoryName: String = "",
    val amount: Double,
    val dayOfMonth: Int,
    val note: String = ""
)

@Entity(tableName = "projects")
data class ProjectEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val createdAt: String
)

@Entity(tableName = "project_transactions")
data class ProjectTransactionEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val projectId: Long,
    val type: String,
    val amount: Double,
    val date: String,
    val title: String = ""
)

data class SavingsByCategoryEntity(
    val category: String,
    val amount: Double
)

data class CategoryUsageEntity(
    val name: String,
    val usageCount: Int
)

@Entity(tableName = "task_categories")
data class TaskCategoryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val colorHex: String = "#1DB954"
)

@Entity(tableName = "todo_tasks")
data class TodoTaskEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val note: String = "",
    val categoryId: Long? = null,
    val deadlineAtMillis: Long? = null,
    val reminderMinutesBefore: Int = 60,
    val isDone: Boolean = false,
    val createdAtMillis: Long = System.currentTimeMillis(),
    val completedAtMillis: Long? = null,
    val reminderSentForDeadlineMillis: Long? = null
)

@Entity(tableName = "habits")
data class HabitEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val note: String = "",
    val categoryId: Long? = null,
    val frequencyType: String = "DAILY",
    val intervalDays: Int = 1,
    val daysOfWeekCsv: String = "",
    val remindersEnabled: Boolean = true,
    val createdAtMillis: Long = System.currentTimeMillis(),
    val archived: Boolean = false,
    val lastReminderDate: String = ""
)

@Entity(tableName = "habit_logs")
data class HabitLogEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val habitId: Long,
    val doneDate: String,
    val createdAtMillis: Long = System.currentTimeMillis()
)

@Entity(tableName = "time_entries")
data class TimeEntryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val date: String,
    val startMinute: Int,
    val endMinute: Int,
    val activity: String,
    val categoryTag: String = "USEFUL",
    val isLiked: Boolean = true,
    val createdAtMillis: Long = System.currentTimeMillis()
)

@Entity(tableName = "time_day_info")
data class TimeDayInfoEntity(
    @PrimaryKey val date: String,
    val wakeUpMinute: Int? = null,
    val sleepMinute: Int? = null,
    val updatedAtMillis: Long = System.currentTimeMillis()
)

@Entity(tableName = "wim_hof_sessions")
data class WimHofSessionEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val date: String,
    val breathingSeconds: Int,
    val cyclesPlanned: Int,
    val cyclesCompleted: Int,
    val maxHoldSeconds: Int,
    val totalDurationSeconds: Int,
    val holdDurationsCsv: String = ""
)

@Entity(tableName = "cold_shower_logs")
data class ColdShowerLogEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val date: String,
    val durationSeconds: Int
)

@Entity(tableName = "achievements")
data class AchievementEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val description: String = "",
    val iconEmoji: String = "🏆",
    val iconUri: String = "",
    val frameStyle: String = "BRONZE",
    val trackedHabitId: Long? = null,
    val targetDays: Int = 0,
    val trackedSavingsTarget: Double = 0.0,
    val achievedAtMillis: Long? = null,
    val createdAtMillis: Long = System.currentTimeMillis()
)

@Entity(tableName = "me_vision")
data class MeVisionEntity(
    @PrimaryKey val id: Int = 1,
    val text: String = "",
    val updatedAtMillis: Long = System.currentTimeMillis()
)

@Entity(tableName = "me_current_items")
data class MeCurrentItemEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val text: String,
    val periodicity: String,
    val isActive: Boolean = true,
    val createdAtMillis: Long = System.currentTimeMillis(),
    val archivedAtMillis: Long? = null
)

@Entity(tableName = "me_achieved_items")
data class MeAchievedItemEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val text: String,
    val hasIt: Boolean = false,
    val createdAtMillis: Long = System.currentTimeMillis(),
    val updatedAtMillis: Long = System.currentTimeMillis()
)

@Entity(tableName = "me_future_letters")
data class MeFutureLetterEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val text: String,
    val unlockAtMillis: Long,
    val createdAtMillis: Long = System.currentTimeMillis(),
    val openedAtMillis: Long? = null
)
