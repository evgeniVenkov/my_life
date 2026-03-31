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
import java.time.LocalDate
import java.util.concurrent.TimeUnit

object NotificationSupport {
    fun createChannels(context: Context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        manager.createNotificationChannel(NotificationChannel("daily_tasks", "Ежедневные задачи", NotificationManager.IMPORTANCE_DEFAULT))
        manager.createNotificationChannel(NotificationChannel("credit_payment", "Оплата кредита", NotificationManager.IMPORTANCE_HIGH))
        manager.createNotificationChannel(NotificationChannel("month_close", "Закрытие месяца", NotificationManager.IMPORTANCE_DEFAULT))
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
    }
}

abstract class BaseReminderWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {
    protected fun notify(channel: String, title: String, text: String, icon: Int) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            applicationContext.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) return
        val n = NotificationCompat.Builder(applicationContext, channel)
            .setSmallIcon(icon)
            .setContentTitle(title)
            .setContentText(text)
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .build()
        NotificationManagerCompat.from(applicationContext).notify(channel.hashCode(), n)
    }
}

class DailyTaskReminderWorker(context: Context, params: WorkerParameters) : BaseReminderWorker(context, params) {
    override suspend fun doWork(): Result {
        notify("daily_tasks", "Задачи дня", "Проверь тайм-блокер и отметь выполненные блоки", android.R.drawable.ic_dialog_info)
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

