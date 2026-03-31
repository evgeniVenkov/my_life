package com.example.my_life_game

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.example.my_life_game.data.LifeGameDatabase
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.concurrent.TimeUnit

object NotificationSupport {
    fun createChannels(context: Context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        manager.createNotificationChannel(NotificationChannel("daily_tasks", "Ежедневные задачи", NotificationManager.IMPORTANCE_DEFAULT))
        manager.createNotificationChannel(NotificationChannel("credit_payment", "Оплата кредита", NotificationManager.IMPORTANCE_HIGH))
        manager.createNotificationChannel(NotificationChannel("month_close", "Закрытие месяца", NotificationManager.IMPORTANCE_DEFAULT))
        manager.createNotificationChannel(NotificationChannel("task_deadline", "Дедлайны задач", NotificationManager.IMPORTANCE_HIGH))
        manager.createNotificationChannel(NotificationChannel("habit_reminders", "Привычки", NotificationManager.IMPORTANCE_DEFAULT))
    }

    fun schedule(context: Context) {
        val wm = WorkManager.getInstance(context)
        wm.enqueueUniquePeriodicWork(
            "daily_tasks",
            ExistingPeriodicWorkPolicy.UPDATE,
            PeriodicWorkRequestBuilder<DailyTaskReminderWorker>(1, TimeUnit.DAYS).build()
        )
        wm.enqueueUniquePeriodicWork(
            "credit_payment",
            ExistingPeriodicWorkPolicy.UPDATE,
            PeriodicWorkRequestBuilder<CreditReminderWorker>(7, TimeUnit.DAYS).build()
        )
        wm.enqueueUniquePeriodicWork(
            "month_close",
            ExistingPeriodicWorkPolicy.UPDATE,
            PeriodicWorkRequestBuilder<MonthCloseReminderWorker>(1, TimeUnit.DAYS).build()
        )
        wm.enqueueUniquePeriodicWork(
            "task_deadline_and_habits",
            ExistingPeriodicWorkPolicy.UPDATE,
            PeriodicWorkRequestBuilder<TaskDeadlineReminderWorker>(3, TimeUnit.HOURS).build()
        )
    }
}

abstract class BaseReminderWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {
    protected fun notify(channel: String, title: String, text: String, icon: Int) {
        if (
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            applicationContext.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) return
        val n = NotificationCompat.Builder(applicationContext, channel)
            .setSmallIcon(icon)
            .setContentTitle(title)
            .setContentText(text)
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .build()
        NotificationManagerCompat.from(applicationContext).notify((channel + title + text).hashCode(), n)
    }
}

class DailyTaskReminderWorker(context: Context, params: WorkerParameters) : BaseReminderWorker(context, params) {
    override suspend fun doWork(): Result {
        notify("daily_tasks", "Задачи дня", "Проверь список задач и отметь выполненное", android.R.drawable.ic_dialog_info)
        return Result.success()
    }
}

class CreditReminderWorker(context: Context, params: WorkerParameters) : BaseReminderWorker(context, params) {
    override suspend fun doWork(): Result {
        val today = LocalDate.now()
        if (today.dayOfMonth <= 5) {
            notify("credit_payment", "Кредит", "Проверь плановый платеж по кредиту", android.R.drawable.ic_dialog_alert)
        }
        return Result.success()
    }
}

class MonthCloseReminderWorker(context: Context, params: WorkerParameters) : BaseReminderWorker(context, params) {
    override suspend fun doWork(): Result {
        val today = LocalDate.now()
        if (today.plusDays(1).month != today.month) {
            notify("month_close", "Закрытие месяца", "Завтра новый месяц. Закрой текущий месяц.", android.R.drawable.ic_menu_my_calendar)
        }
        return Result.success()
    }
}

class TaskDeadlineReminderWorker(context: Context, params: WorkerParameters) : BaseReminderWorker(context, params) {
    private val dao = LifeGameDatabase.get(context).dao()
    private val dateTimeFormatter = DateTimeFormatter.ofPattern("dd.MM.yyyy HH:mm")

    override suspend fun doWork(): Result {
        notifyTaskDeadlines()
        notifyHabits()
        return Result.success()
    }

    private suspend fun notifyTaskDeadlines() {
        val now = System.currentTimeMillis()
        val tasks = dao.getOpenTodoTasksSnapshot()
        tasks.forEach { task ->
            val deadline = task.deadlineAtMillis ?: return@forEach
            val reminderMoment = deadline - task.reminderMinutesBefore.coerceAtLeast(5) * 60_000L
            val alreadyNotified = task.reminderSentForDeadlineMillis == deadline
            if (!alreadyNotified && now in reminderMoment..(deadline + 20 * 60_000L)) {
                val deadlineText = Instant.ofEpochMilli(deadline)
                    .atZone(ZoneId.systemDefault())
                    .toLocalDateTime()
                    .format(dateTimeFormatter)
                notify(
                    "task_deadline",
                    "Скоро дедлайн",
                    "${task.title} до $deadlineText",
                    android.R.drawable.ic_dialog_alert
                )
                dao.markTodoReminderSent(task.id, deadline)
            }
        }
    }

    private suspend fun notifyHabits() {
        val today = LocalDate.now()
        val todayKey = today.toString()
        val doneHabitIds = dao.getHabitLogsByDate(todayKey).map { it.habitId }.toSet()
        dao.getActiveHabitsSnapshot()
            .filter {
                it.remindersEnabled &&
                    it.id !in doneHabitIds &&
                    isHabitDueOnDate(it, today) &&
                    it.lastReminderDate != todayKey
            }
            .forEach { habit ->
                notify(
                    "habit_reminders",
                    "Привычка на сегодня",
                    habit.title,
                    android.R.drawable.ic_popup_reminder
                )
                dao.markHabitReminderSent(habit.id, todayKey)
            }
    }
}
