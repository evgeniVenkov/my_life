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
        ProjectTransactionEntity::class
    ],
    version = 8,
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

        @Volatile
        private var INSTANCE: LifeGameDatabase? = null

        fun get(context: Context): LifeGameDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    LifeGameDatabase::class.java,
                    "life_game.db"
                ).addMigrations(MIGRATION_2_3, MIGRATION_3_4, MIGRATION_4_5, MIGRATION_5_6, MIGRATION_6_7, MIGRATION_7_8)
                    .fallbackToDestructiveMigration()
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}
