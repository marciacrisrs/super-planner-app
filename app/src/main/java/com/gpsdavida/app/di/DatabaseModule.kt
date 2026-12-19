package com.superplanner.app.di

import android.content.Context
import androidx.room.Room
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import com.superplanner.app.data.local.*
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

private val MIGRATION_14_15 = object : Migration(14, 15) {
    override fun migrate(database: SupportSQLiteDatabase) {
        database.execSQL("ALTER TABLE tasks ADD COLUMN fixedStartEpochMilli INTEGER")
    }
}

internal val MIGRATION_15_16 = object : Migration(15, 16) {
    override fun migrate(database: SupportSQLiteDatabase) {
        MIGRATION_15_16_SQL.forEach(database::execSQL)
    }
}

/** Adds the life area intent/order/archive and the goal details introduced for #389. */
internal val MIGRATION_15_16_SQL = listOf(
    "ALTER TABLE life_areas ADD COLUMN intent TEXT NOT NULL DEFAULT 'MAINTAIN'",
    "ALTER TABLE life_areas ADD COLUMN sortOrder INTEGER NOT NULL DEFAULT 0",
    "ALTER TABLE life_areas ADD COLUMN archived INTEGER NOT NULL DEFAULT 0",
    "ALTER TABLE goals ADD COLUMN description TEXT NOT NULL DEFAULT ''",
    "ALTER TABLE goals ADD COLUMN areaId TEXT",
    "ALTER TABLE goals ADD COLUMN horizon TEXT",
    "ALTER TABLE goals ADD COLUMN dueEpochDay INTEGER",
    "ALTER TABLE goals ADD COLUMN priority TEXT NOT NULL DEFAULT 'IMPORTANT'",
    "ALTER TABLE goals ADD COLUMN progress INTEGER NOT NULL DEFAULT 0",
)

internal val MIGRATION_16_17 = object : Migration(16, 17) {
    override fun migrate(database: SupportSQLiteDatabase) {
        MIGRATION_16_17_SQL.forEach(database::execSQL)
    }
}

/** Adds measured habits (#391): area, unit, daily target, active flag and the entries table. */
internal val MIGRATION_16_17_SQL = listOf(
    "ALTER TABLE habits ADD COLUMN areaId TEXT",
    "ALTER TABLE habits ADD COLUMN unit TEXT",
    "ALTER TABLE habits ADD COLUMN dailyTarget TEXT",
    "ALTER TABLE habits ADD COLUMN active INTEGER NOT NULL DEFAULT 1",
    "CREATE TABLE IF NOT EXISTS `habit_entries` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
        "`habitId` TEXT NOT NULL, `epochDay` INTEGER NOT NULL, `value` TEXT NOT NULL, `createdAtEpochMilli` INTEGER NOT NULL)",
    "CREATE INDEX IF NOT EXISTS `index_habit_entries_habitId_epochDay` ON `habit_entries` (`habitId`, `epochDay`)",
)

@Module
@InstallIn(SingletonComponent::class)
object DatabaseModule {
    @Provides
    @Singleton
    fun provideDatabase(@ApplicationContext context: Context): SuperPlannerDatabase =
        Room.databaseBuilder(context, SuperPlannerDatabase::class.java, "gps-da-vida.db")
            .addMigrations(MIGRATION_14_15, MIGRATION_15_16, MIGRATION_16_17)
            .fallbackToDestructiveMigration(true)
            .build()

    @Provides fun provideAppMetaDao(database: SuperPlannerDatabase): AppMetaDao = database.appMetaDao()
    @Provides fun provideEventDao(database: SuperPlannerDatabase): EventDao = database.eventDao()
    @Provides fun provideTaskDao(database: SuperPlannerDatabase): TaskDao = database.taskDao()
    @Provides fun provideHabitDao(database: SuperPlannerDatabase): HabitDao = database.habitDao()
    @Provides fun provideHabitCompletionDao(database: SuperPlannerDatabase): HabitCompletionDao = database.habitCompletionDao()
    @Provides fun provideHabitEntryDao(database: SuperPlannerDatabase): HabitEntryDao = database.habitEntryDao()
    @Provides fun provideRoutineDao(database: SuperPlannerDatabase): RoutineDao = database.routineDao()
    @Provides fun provideAvailabilityDao(database: SuperPlannerDatabase): AvailabilityDao = database.availabilityDao()
    @Provides fun provideActivityExecutionDao(database: SuperPlannerDatabase): ActivityExecutionDao = database.activityExecutionDao()
    @Provides fun provideGoalDao(database: SuperPlannerDatabase): GoalDao = database.goalDao()
    @Provides fun provideProjectDao(database: SuperPlannerDatabase): ProjectDao = database.projectDao()
    @Provides fun provideInboxItemDao(database: SuperPlannerDatabase): InboxItemDao = database.inboxItemDao()
    @Provides fun provideMilestoneDao(database: SuperPlannerDatabase): MilestoneDao = database.milestoneDao()
    @Provides fun provideFinanceDao(database: SuperPlannerDatabase): FinanceDao = database.financeDao()
    @Provides fun provideLifeAreaDao(database: SuperPlannerDatabase): LifeAreaDao = database.lifeAreaDao()
    @Provides fun providePlanDao(database: SuperPlannerDatabase): PlanDao = database.planDao()
    @Provides fun provideLeisureDao(database: SuperPlannerDatabase): LeisureDao = database.leisureDao()
}
