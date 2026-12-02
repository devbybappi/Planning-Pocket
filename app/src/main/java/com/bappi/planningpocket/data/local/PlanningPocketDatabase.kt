package com.bappi.planningpocket.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import com.bappi.planningpocket.data.local.dao.CategoryDao
import com.bappi.planningpocket.data.local.dao.GoalDao
import com.bappi.planningpocket.data.local.dao.NoteDao
import com.bappi.planningpocket.data.local.entity.NoteEntity
import com.bappi.planningpocket.data.local.entity.GoalEntity
import com.bappi.planningpocket.data.local.dao.MonthlyBudgetDao
import com.bappi.planningpocket.data.local.dao.TransactionDao
import com.bappi.planningpocket.data.local.entity.CategoryEntity
import com.bappi.planningpocket.data.local.entity.MonthlyBudgetEntity
import com.bappi.planningpocket.data.local.entity.TransactionEntity

/**
 * Local schema shared by the legacy database and separate per-account files.
 *
 * Changing any table means: bump [version], write a Migration (or AutoMigration), and keep the
 * exported schema JSON in app/schemas/. We deliberately do NOT use
 * fallbackToDestructiveMigration — upgrading must never wipe a user's records.
 *
 * Budgets, Goals, Notes and Reminders get added as new tables in later versions.
 */
@Database(
    entities = [
        CategoryEntity::class,
        TransactionEntity::class,
        MonthlyBudgetEntity::class,
        GoalEntity::class,
        NoteEntity::class,
        com.bappi.planningpocket.data.local.entity.CategoryBudgetEntity::class,
        com.bappi.planningpocket.data.local.entity.ReminderEntity::class,
    ],
    version = 7,
    exportSchema = true,
)
@TypeConverters(Converters::class)
abstract class PlanningPocketDatabase : RoomDatabase() {

    abstract fun categoryDao(): CategoryDao
    abstract fun transactionDao(): TransactionDao
    abstract fun monthlyBudgetDao(): MonthlyBudgetDao
    abstract fun goalDao(): GoalDao
    abstract fun noteDao(): NoteDao
    abstract fun categoryBudgetDao(): com.bappi.planningpocket.data.local.dao.CategoryBudgetDao
    abstract fun reminderDao(): com.bappi.planningpocket.data.local.dao.ReminderDao

    companion object {
        const val NAME = "planning_pocket.db"

        private val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("CREATE TABLE IF NOT EXISTS monthly_budgets (currencyCode TEXT NOT NULL PRIMARY KEY, amountMinor INTEGER NOT NULL)")
            }
        }

        private val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("CREATE TABLE IF NOT EXISTS goals (id TEXT NOT NULL PRIMARY KEY, name TEXT NOT NULL, targetAmountMinor INTEGER NOT NULL, currentAmountMinor INTEGER NOT NULL, currencyCode TEXT NOT NULL, targetDate INTEGER, note TEXT NOT NULL, iconKey TEXT NOT NULL, createdAt INTEGER NOT NULL, updatedAt INTEGER NOT NULL)")
            }
        }

        private val MIGRATION_3_4 = object : Migration(3, 4) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("CREATE TABLE IF NOT EXISTS notes (id TEXT NOT NULL PRIMARY KEY, title TEXT NOT NULL, body TEXT NOT NULL, createdAt INTEGER NOT NULL, updatedAt INTEGER NOT NULL)")
            }
        }

        private val MIGRATION_4_5 = object : Migration(4, 5) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("CREATE TABLE IF NOT EXISTS category_budgets (id TEXT NOT NULL PRIMARY KEY, categoryId TEXT NOT NULL, currencyCode TEXT NOT NULL, amountMinor INTEGER NOT NULL, alertThreshold INTEGER NOT NULL, FOREIGN KEY(categoryId) REFERENCES categories(id) ON UPDATE NO ACTION ON DELETE RESTRICT)")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_category_budgets_categoryId ON category_budgets(categoryId)")
            }
        }

        private val MIGRATION_5_6 = object : Migration(5, 6) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("CREATE TABLE IF NOT EXISTS reminders (id TEXT NOT NULL PRIMARY KEY, title TEXT NOT NULL, description TEXT NOT NULL, scheduledAt INTEGER NOT NULL, repeatRule TEXT NOT NULL, enabled INTEGER NOT NULL, createdAt INTEGER NOT NULL, updatedAt INTEGER NOT NULL)")
            }
        }

        private val MIGRATION_6_7 = object : Migration(6, 7) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE goals ADD COLUMN reservedMinor INTEGER NOT NULL DEFAULT 0")
            }
        }

        fun create(context: Context, name: String = NAME): PlanningPocketDatabase =
            Room.databaseBuilder(
                context.applicationContext,
                PlanningPocketDatabase::class.java,
                name,
            ).addMigrations(MIGRATION_1_2, MIGRATION_2_3, MIGRATION_3_4, MIGRATION_4_5, MIGRATION_5_6, MIGRATION_6_7).build()
    }
}
