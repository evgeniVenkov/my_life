package com.example.my_life_game.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [
        MonthEntity::class,
        MainRowEntity::class,
        IncomeRowEntity::class,
        ExpenseRowEntity::class,
        ExpenseSectionEntity::class,
        CategoryEntity::class,
        DebtEntity::class,
        PlannerRowEntity::class,
        DayTaskEntity::class,
        GoalEntity::class,
        QuestionEntity::class,
        IdentityRowEntity::class,
        TraitEntity::class,
        MonthlyPaymentEntity::class,
        ProjectEntity::class,
        ProjectTransactionEntity::class,
        TaskCategoryEntity::class,
        TodoTaskEntity::class,
        HabitEntity::class,
        HabitLogEntity::class,
        TimeEntryEntity::class,
        TimeDayInfoEntity::class,
        WimHofSessionEntity::class,
        ColdShowerLogEntity::class,
        AchievementEntity::class,
        MeVisionEntity::class,
        MeCurrentItemEntity::class,
        MeAchievedItemEntity::class,
        MeFutureLetterEntity::class
    ],
    version = 20,
    exportSchema = false
)
abstract class LifeGameDatabase : RoomDatabase() {
    abstract fun dao(): LifeGameDao

    companion object {
        private val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("CREATE TABLE IF NOT EXISTS `categories` (`name` TEXT NOT NULL, PRIMARY KEY(`name`))")
                db.execSQL("INSERT OR IGNORE INTO `categories`(`name`) SELECT TRIM(`name`) FROM `income_rows` WHERE TRIM(`name`) != ''")
                db.execSQL("INSERT OR IGNORE INTO `categories`(`name`) SELECT TRIM(`category`) FROM `expense_rows` WHERE TRIM(`category`) != ''")
            }
        }
        private val MIGRATION_3_4 = object : Migration(3, 4) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE `categories` ADD COLUMN `type` TEXT NOT NULL DEFAULT 'BOTH'")
            }
        }
        private val MIGRATION_4_5 = object : Migration(4, 5) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE `debts` ADD COLUMN `isCredit` INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE `debts` ADD COLUMN `creditPrincipal` REAL NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE `debts` ADD COLUMN `creditRateAnnual` REAL NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE `debts` ADD COLUMN `creditMonthlyPayment` REAL NOT NULL DEFAULT 0")
            }
        }
        private val MIGRATION_5_6 = object : Migration(5, 6) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE `debts` ADD COLUMN `creditTermMonths` INTEGER NOT NULL DEFAULT 0")
            }
        }
        private val MIGRATION_6_7 = object : Migration(6, 7) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `monthly_payments` (" +
                        "`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                        "`title` TEXT NOT NULL, " +
                        "`amount` REAL NOT NULL, " +
                        "`dayOfMonth` INTEGER NOT NULL, " +
                        "`note` TEXT NOT NULL)"
                )
            }
        }
        private val MIGRATION_7_8 = object : Migration(7, 8) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `projects` (" +
                        "`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                        "`name` TEXT NOT NULL, " +
                        "`createdAt` TEXT NOT NULL)"
                )
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `project_transactions` (" +
                        "`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                        "`projectId` INTEGER NOT NULL, " +
                        "`type` TEXT NOT NULL, " +
                        "`amount` REAL NOT NULL, " +
                        "`date` TEXT NOT NULL, " +
                        "`title` TEXT NOT NULL)"
                )
            }
        }
        private val MIGRATION_8_9 = object : Migration(8, 9) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `task_categories` (" +
                        "`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                        "`name` TEXT NOT NULL, " +
                        "`colorHex` TEXT NOT NULL)"
                )
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `todo_tasks` (" +
                        "`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                        "`title` TEXT NOT NULL, " +
                        "`note` TEXT NOT NULL, " +
                        "`categoryId` INTEGER, " +
                        "`deadlineAtMillis` INTEGER, " +
                        "`reminderMinutesBefore` INTEGER NOT NULL, " +
                        "`isDone` INTEGER NOT NULL, " +
                        "`createdAtMillis` INTEGER NOT NULL, " +
                        "`completedAtMillis` INTEGER, " +
                        "`reminderSentForDeadlineMillis` INTEGER)"
                )
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `habits` (" +
                        "`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                        "`title` TEXT NOT NULL, " +
                        "`note` TEXT NOT NULL, " +
                        "`categoryId` INTEGER, " +
                        "`frequencyType` TEXT NOT NULL, " +
                        "`intervalDays` INTEGER NOT NULL, " +
                        "`daysOfWeekCsv` TEXT NOT NULL, " +
                        "`remindersEnabled` INTEGER NOT NULL, " +
                        "`createdAtMillis` INTEGER NOT NULL, " +
                        "`archived` INTEGER NOT NULL, " +
                        "`lastReminderDate` TEXT NOT NULL)"
                )
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `habit_logs` (" +
                        "`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                        "`habitId` INTEGER NOT NULL, " +
                        "`doneDate` TEXT NOT NULL, " +
                        "`createdAtMillis` INTEGER NOT NULL)"
                )
            }
        }
        private val MIGRATION_9_10 = object : Migration(9, 10) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `wim_hof_sessions` (" +
                        "`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                        "`date` TEXT NOT NULL, " +
                        "`breathingSeconds` INTEGER NOT NULL, " +
                        "`cyclesPlanned` INTEGER NOT NULL, " +
                        "`cyclesCompleted` INTEGER NOT NULL, " +
                        "`maxHoldSeconds` INTEGER NOT NULL, " +
                        "`totalDurationSeconds` INTEGER NOT NULL)"
                )
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `cold_shower_logs` (" +
                        "`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                        "`date` TEXT NOT NULL, " +
                        "`durationSeconds` INTEGER NOT NULL)"
                )
            }
        }
        private val MIGRATION_10_11 = object : Migration(10, 11) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE `goals` ADD COLUMN `sortOrder` INTEGER NOT NULL DEFAULT 0")
                db.execSQL(
                    "UPDATE `goals` " +
                        "SET `sortOrder` = (" +
                        "SELECT COUNT(*) FROM `goals` g2 " +
                        "WHERE g2.section = goals.section AND g2.id <= goals.id" +
                        ") - 1"
                )
            }
        }
        private val MIGRATION_11_12 = object : Migration(11, 12) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE `goals` ADD COLUMN `previousSection` TEXT NOT NULL DEFAULT ''")
            }
        }
        private val MIGRATION_12_13 = object : Migration(12, 13) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `me_vision` (" +
                        "`id` INTEGER NOT NULL, " +
                        "`text` TEXT NOT NULL, " +
                        "`updatedAtMillis` INTEGER NOT NULL, " +
                        "PRIMARY KEY(`id`))"
                )
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `me_current_items` (" +
                        "`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                        "`text` TEXT NOT NULL, " +
                        "`periodicity` TEXT NOT NULL, " +
                        "`isActive` INTEGER NOT NULL, " +
                        "`createdAtMillis` INTEGER NOT NULL, " +
                        "`archivedAtMillis` INTEGER)"
                )
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `me_achieved_items` (" +
                        "`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                        "`text` TEXT NOT NULL, " +
                        "`hasIt` INTEGER NOT NULL, " +
                        "`createdAtMillis` INTEGER NOT NULL, " +
                        "`updatedAtMillis` INTEGER NOT NULL)"
                )
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `me_future_letters` (" +
                        "`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                        "`text` TEXT NOT NULL, " +
                        "`unlockAtMillis` INTEGER NOT NULL, " +
                        "`createdAtMillis` INTEGER NOT NULL, " +
                        "`openedAtMillis` INTEGER)"
                )
            }
        }
        private val MIGRATION_13_14 = object : Migration(13, 14) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE `wim_hof_sessions` ADD COLUMN `holdDurationsCsv` TEXT NOT NULL DEFAULT ''")
            }
        }
        private val MIGRATION_14_15 = object : Migration(14, 15) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `achievements` (" +
                        "`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                        "`title` TEXT NOT NULL, " +
                        "`description` TEXT NOT NULL, " +
                        "`iconEmoji` TEXT NOT NULL, " +
                        "`trackedHabitId` INTEGER, " +
                        "`targetDays` INTEGER NOT NULL, " +
                        "`achievedAtMillis` INTEGER, " +
                        "`createdAtMillis` INTEGER NOT NULL)"
                )
            }
        }
        private val MIGRATION_15_16 = object : Migration(15, 16) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE `achievements` ADD COLUMN `iconUri` TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE `achievements` ADD COLUMN `frameStyle` TEXT NOT NULL DEFAULT 'BRONZE'")
            }
        }
        private val MIGRATION_16_17 = object : Migration(16, 17) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `time_entries` (" +
                        "`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                        "`date` TEXT NOT NULL, " +
                        "`startMinute` INTEGER NOT NULL, " +
                        "`endMinute` INTEGER NOT NULL, " +
                        "`activity` TEXT NOT NULL, " +
                        "`createdAtMillis` INTEGER NOT NULL)"
                )
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `time_day_info` (" +
                        "`date` TEXT NOT NULL, " +
                        "`wakeUpMinute` INTEGER, " +
                        "`sleepMinute` INTEGER, " +
                        "`updatedAtMillis` INTEGER NOT NULL, " +
                        "PRIMARY KEY(`date`))"
                )
            }
        }
        private val MIGRATION_17_18 = object : Migration(17, 18) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE `achievements` ADD COLUMN `trackedSavingsTarget` REAL NOT NULL DEFAULT 0")
            }
        }
        private val MIGRATION_18_19 = object : Migration(18, 19) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE `monthly_payments` ADD COLUMN `categoryName` TEXT NOT NULL DEFAULT ''")
                db.execSQL("UPDATE `monthly_payments` SET `categoryName` = TRIM(`title`) WHERE TRIM(`categoryName`) = ''")
            }
        }
        private val MIGRATION_19_20 = object : Migration(19, 20) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE `time_entries` ADD COLUMN `categoryTag` TEXT NOT NULL DEFAULT 'USEFUL'")
                db.execSQL("ALTER TABLE `time_entries` ADD COLUMN `isLiked` INTEGER NOT NULL DEFAULT 1")
            }
        }

        @Volatile
        private var INSTANCE: LifeGameDatabase? = null

        fun reset() {
            synchronized(this) {
                INSTANCE?.close()
                INSTANCE = null
            }
        }

        fun get(context: Context): LifeGameDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    LifeGameDatabase::class.java,
                    "life_game.db"
                ).addMigrations(
                    MIGRATION_2_3,
                    MIGRATION_3_4,
                    MIGRATION_4_5,
                    MIGRATION_5_6,
                    MIGRATION_6_7,
                    MIGRATION_7_8,
                    MIGRATION_8_9,
                    MIGRATION_9_10,
                    MIGRATION_10_11,
                    MIGRATION_11_12,
                    MIGRATION_12_13,
                    MIGRATION_13_14,
                    MIGRATION_14_15,
                    MIGRATION_15_16,
                    MIGRATION_16_17,
                    MIGRATION_17_18,
                    MIGRATION_18_19,
                    MIGRATION_19_20
                )
                    .fallbackToDestructiveMigration()
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}
