package com.kevvyh.hibi.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import com.kevvyh.hibi.data.university.AssessmentComponent
import com.kevvyh.hibi.data.university.SubjectEntity
import com.kevvyh.hibi.data.university.UniversityDao
import com.kevvyh.hibi.data.university.SemesterEntity
import com.kevvyh.hibi.data.university.GradeScaleEntity
import com.kevvyh.hibi.data.organization.EventEntity
import com.kevvyh.hibi.data.organization.OrganizationDao
import com.kevvyh.hibi.data.organization.TaskEntity
import com.kevvyh.hibi.data.organization.TaskOccurrenceEntity
import com.kevvyh.hibi.data.organization.ReminderEntity
import com.kevvyh.hibi.data.finance.FinanceCategoryEntity
import com.kevvyh.hibi.data.finance.FinanceDao
import com.kevvyh.hibi.data.finance.FinancialMovementEntity
import com.kevvyh.hibi.data.finance.FinancialTransferEntity
import com.kevvyh.hibi.data.finance.FinanceBudgetEntity
import com.kevvyh.hibi.data.finance.SavingsGoalEntity
import com.kevvyh.hibi.data.finance.GoalContributionEntity
import com.kevvyh.hibi.data.finance.WalletEntity
import com.kevvyh.hibi.data.physical.BodyMeasurementEntity
import com.kevvyh.hibi.data.physical.ExerciseResultEntity
import com.kevvyh.hibi.data.physical.PhysicalDao
import com.kevvyh.hibi.data.physical.PhysicalProfileEntity
import com.kevvyh.hibi.data.physical.RoutineExerciseEntity
import com.kevvyh.hibi.data.physical.WorkoutRoutineEntity
import com.kevvyh.hibi.data.physical.WorkoutSessionEntity
import com.kevvyh.hibi.data.checkin.CheckInDao
import com.kevvyh.hibi.data.checkin.DailyCheckInEntity
import com.kevvyh.hibi.security.DatabaseBootstrap
import com.kevvyh.hibi.security.DatabaseKeyManager
import net.zetetic.database.sqlcipher.SupportOpenHelperFactory

@Database(
    entities = [SubjectEntity::class, AssessmentComponent::class, TaskEntity::class, TaskOccurrenceEntity::class, EventEntity::class, ReminderEntity::class, SemesterEntity::class, GradeScaleEntity::class, WalletEntity::class, FinanceCategoryEntity::class, FinancialMovementEntity::class, FinancialTransferEntity::class, FinanceBudgetEntity::class, SavingsGoalEntity::class, GoalContributionEntity::class, WorkoutRoutineEntity::class, RoutineExerciseEntity::class, WorkoutSessionEntity::class, ExerciseResultEntity::class, BodyMeasurementEntity::class, PhysicalProfileEntity::class, DailyCheckInEntity::class],
    version = 15,
    exportSchema = true
)
abstract class HibiDatabase : RoomDatabase() {
    abstract fun universityDao(): UniversityDao
    abstract fun organizationDao(): OrganizationDao
    abstract fun financeDao(): FinanceDao
    abstract fun physicalDao(): PhysicalDao
    abstract fun checkInDao(): CheckInDao

    companion object {
        const val DB_NAME = "lifeos.db"

        @Volatile
        private var instance: HibiDatabase? = null

        /**
         * Abre la base cifrada con SQLCipher. Lanza [com.kevvyh.hibi.security.DatabaseUnavailableException]
         * si la clave se perdió o la migración desde la base sin cifrar falló.
         */
        fun getInstance(context: Context): HibiDatabase =
            instance ?: synchronized(this) {
                instance ?: build(context.applicationContext).also { instance = it }
            }

        private fun build(app: Context): HibiDatabase {
            System.loadLibrary("sqlcipher")
            val passphrase = DatabaseKeyManager.passphrase(app, app.getDatabasePath(DB_NAME))
            DatabaseBootstrap.prepare(app, passphrase)
            return Room.databaseBuilder(app, HibiDatabase::class.java, DB_NAME)
                .openHelperFactory(SupportOpenHelperFactory(passphrase.toByteArray(Charsets.US_ASCII)))
                .addMigrations(MIGRATION_1_2, MIGRATION_2_3, MIGRATION_3_4, MIGRATION_4_5, MIGRATION_5_6, MIGRATION_6_7, MIGRATION_7_8, MIGRATION_8_9, MIGRATION_9_10, MIGRATION_10_11, MIGRATION_11_12, MIGRATION_12_13, MIGRATION_13_14, MIGRATION_14_15)
                .build()
        }

        /** Cierra y olvida la instancia (antes de borrar archivos). */
        fun closeInstance() = synchronized(this) {
            instance?.close()
            instance = null
        }

        private val MIGRATION_14_15 = object : Migration(14, 15) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("CREATE TABLE IF NOT EXISTS `daily_check_ins` (`id` TEXT NOT NULL, `dateEpochDay` INTEGER NOT NULL, `slot` TEXT NOT NULL, `answer` TEXT NOT NULL, `linkedType` TEXT NOT NULL, `linkedId` TEXT, `note` TEXT NOT NULL, `answeredAtMillis` INTEGER NOT NULL, PRIMARY KEY(`id`))")
                db.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS `index_daily_check_ins_dateEpochDay_slot` ON `daily_check_ins` (`dateEpochDay`, `slot`)")
            }
        }

        private val MIGRATION_13_14 = object : Migration(13, 14) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE `tasks` ADD COLUMN `dueTimeMinutes` INTEGER")
                db.execSQL("ALTER TABLE `tasks` ADD COLUMN `archived` INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE `events` ADD COLUMN `endsAtMillis` INTEGER")
                db.execSQL("CREATE TABLE IF NOT EXISTS `organization_reminders` (`id` TEXT NOT NULL, `targetType` TEXT NOT NULL, `targetId` TEXT NOT NULL, `triggerAtMillis` INTEGER NOT NULL, `offsetMinutes` INTEGER NOT NULL, `createdAtMillis` INTEGER NOT NULL, PRIMARY KEY(`id`))")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_organization_reminders_targetType_targetId` ON `organization_reminders` (`targetType`, `targetId`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_organization_reminders_triggerAtMillis` ON `organization_reminders` (`triggerAtMillis`)")
            }
        }

        private val MIGRATION_12_13 = object : Migration(12, 13) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE `routine_exercises` ADD COLUMN `targetWeightKg` REAL")
                db.execSQL("CREATE TABLE IF NOT EXISTS `physical_profile` (`id` TEXT NOT NULL, `heightCm` REAL NOT NULL, `updatedAtMillis` INTEGER NOT NULL, PRIMARY KEY(`id`))")
            }
        }

        private val MIGRATION_11_12 = object : Migration(11, 12) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("CREATE TABLE IF NOT EXISTS `workout_routines` (`id` TEXT NOT NULL, `name` TEXT NOT NULL, `description` TEXT NOT NULL, `weekdaysCsv` TEXT NOT NULL, `active` INTEGER NOT NULL, `createdAtMillis` INTEGER NOT NULL, PRIMARY KEY(`id`))")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_workout_routines_active` ON `workout_routines` (`active`)")
                db.execSQL("CREATE TABLE IF NOT EXISTS `routine_exercises` (`id` TEXT NOT NULL, `routineId` TEXT NOT NULL, `name` TEXT NOT NULL, `position` INTEGER NOT NULL, `targetSets` INTEGER NOT NULL, `targetRepetitions` INTEGER NOT NULL, PRIMARY KEY(`id`))")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_routine_exercises_routineId_position` ON `routine_exercises` (`routineId`, `position`)")
                db.execSQL("CREATE TABLE IF NOT EXISTS `workout_sessions` (`id` TEXT NOT NULL, `routineId` TEXT, `routineName` TEXT NOT NULL, `dateEpochDay` INTEGER NOT NULL, `state` TEXT NOT NULL, `note` TEXT NOT NULL, `createdAtMillis` INTEGER NOT NULL, PRIMARY KEY(`id`))")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_workout_sessions_routineId` ON `workout_sessions` (`routineId`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_workout_sessions_dateEpochDay` ON `workout_sessions` (`dateEpochDay`)")
                db.execSQL("CREATE TABLE IF NOT EXISTS `exercise_results` (`id` TEXT NOT NULL, `sessionId` TEXT NOT NULL, `exerciseName` TEXT NOT NULL, `sets` INTEGER NOT NULL, `repetitions` INTEGER NOT NULL, `weightKg` REAL, PRIMARY KEY(`id`))")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_exercise_results_sessionId` ON `exercise_results` (`sessionId`)")
                db.execSQL("CREATE TABLE IF NOT EXISTS `body_measurements` (`id` TEXT NOT NULL, `dateEpochDay` INTEGER NOT NULL, `weightKg` REAL, `waistCm` REAL, `hipCm` REAL, `chestCm` REAL, `note` TEXT NOT NULL, PRIMARY KEY(`id`))")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_body_measurements_dateEpochDay` ON `body_measurements` (`dateEpochDay`)")
            }
        }

        private val MIGRATION_10_11 = object : Migration(10, 11) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("UPDATE `finance_categories` SET `archived` = 1 WHERE `kind` IN ('INCOME', 'EXPENSE', 'BOTH')")
            }
        }

        private val MIGRATION_9_10 = object : Migration(9, 10) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE `finance_categories` ADD COLUMN `archived` INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE `savings_goals` ADD COLUMN `categoryId` TEXT")
                db.execSQL("ALTER TABLE `goal_contributions` ADD COLUMN `walletId` TEXT")
            }
        }

        private val MIGRATION_8_9 = object : Migration(8, 9) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("CREATE TABLE IF NOT EXISTS `financial_transfers` (`id` TEXT NOT NULL, `sourceWalletId` TEXT NOT NULL, `destinationWalletId` TEXT NOT NULL, `amountMinor` INTEGER NOT NULL, `dateEpochDay` INTEGER NOT NULL, `note` TEXT NOT NULL, `createdAtMillis` INTEGER NOT NULL, PRIMARY KEY(`id`))")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_financial_transfers_sourceWalletId` ON `financial_transfers` (`sourceWalletId`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_financial_transfers_destinationWalletId` ON `financial_transfers` (`destinationWalletId`)")
                db.execSQL("CREATE TABLE IF NOT EXISTS `finance_budgets` (`id` TEXT NOT NULL, `categoryName` TEXT NOT NULL, `limitAmountMinor` INTEGER NOT NULL, `monthEpochDay` INTEGER NOT NULL, `walletId` TEXT, `createdAtMillis` INTEGER NOT NULL, PRIMARY KEY(`id`))")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_finance_budgets_monthEpochDay` ON `finance_budgets` (`monthEpochDay`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_finance_budgets_walletId` ON `finance_budgets` (`walletId`)")
                db.execSQL("CREATE TABLE IF NOT EXISTS `savings_goals` (`id` TEXT NOT NULL, `name` TEXT NOT NULL, `targetAmountMinor` INTEGER NOT NULL, `targetDateEpochDay` INTEGER, `state` TEXT NOT NULL, `createdAtMillis` INTEGER NOT NULL, PRIMARY KEY(`id`))")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_savings_goals_state` ON `savings_goals` (`state`)")
                db.execSQL("CREATE TABLE IF NOT EXISTS `goal_contributions` (`id` TEXT NOT NULL, `goalId` TEXT NOT NULL, `amountMinor` INTEGER NOT NULL, `dateEpochDay` INTEGER NOT NULL, `note` TEXT NOT NULL, PRIMARY KEY(`id`))")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_goal_contributions_goalId` ON `goal_contributions` (`goalId`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_goal_contributions_dateEpochDay` ON `goal_contributions` (`dateEpochDay`)")
            }
        }

        private val MIGRATION_7_8 = object : Migration(7, 8) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("CREATE TABLE IF NOT EXISTS `wallets` (`id` TEXT NOT NULL, `name` TEXT NOT NULL, `currencyCode` TEXT NOT NULL, `archived` INTEGER NOT NULL, `createdAtMillis` INTEGER NOT NULL, PRIMARY KEY(`id`))")
                db.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS `index_wallets_name` ON `wallets` (`name`)")
                db.execSQL("CREATE TABLE IF NOT EXISTS `finance_categories` (`id` TEXT NOT NULL, `name` TEXT NOT NULL, `kind` TEXT NOT NULL, `createdAtMillis` INTEGER NOT NULL, PRIMARY KEY(`id`))")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_finance_categories_name` ON `finance_categories` (`name`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_finance_categories_kind` ON `finance_categories` (`kind`)")
                db.execSQL("CREATE TABLE IF NOT EXISTS `financial_movements` (`id` TEXT NOT NULL, `kind` TEXT NOT NULL, `state` TEXT NOT NULL, `amountMinor` INTEGER NOT NULL, `walletId` TEXT NOT NULL, `categoryId` TEXT, `description` TEXT NOT NULL, `dateEpochDay` INTEGER NOT NULL, `note` TEXT NOT NULL, `createdAtMillis` INTEGER NOT NULL, PRIMARY KEY(`id`))")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_financial_movements_walletId_dateEpochDay` ON `financial_movements` (`walletId`, `dateEpochDay`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_financial_movements_categoryId` ON `financial_movements` (`categoryId`)")
            }
        }

        private val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("CREATE TABLE IF NOT EXISTS `assessment_components` (`id` TEXT NOT NULL, `subjectId` TEXT NOT NULL, `parentId` TEXT, `name` TEXT NOT NULL, `weightPercent` REAL NOT NULL, `isGroup` INTEGER NOT NULL, `createdAtMillis` INTEGER NOT NULL, PRIMARY KEY(`id`))")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_assessment_components_subjectId` ON `assessment_components` (`subjectId`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_assessment_components_parentId` ON `assessment_components` (`parentId`)")
                db.execSQL("CREATE TABLE IF NOT EXISTS `grade_attempts` (`id` TEXT NOT NULL, `componentId` TEXT NOT NULL, `grade` REAL NOT NULL, `recordedAtMillis` INTEGER NOT NULL, `note` TEXT NOT NULL, `selectedAsCurrent` INTEGER NOT NULL, PRIMARY KEY(`id`))")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_grade_attempts_componentId` ON `grade_attempts` (`componentId`)")
            }
        }

        private val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE `assessment_components` ADD COLUMN `grade` REAL")
                db.execSQL("UPDATE `assessment_components` SET `grade` = (SELECT `grade_attempts`.`grade` FROM `grade_attempts` WHERE `grade_attempts`.`componentId` = `assessment_components`.`id` ORDER BY `grade_attempts`.`selectedAsCurrent` DESC, `grade_attempts`.`recordedAtMillis` DESC LIMIT 1)")
                db.execSQL("DROP TABLE IF EXISTS `grade_attempts`")
                db.execSQL("DROP INDEX IF EXISTS `index_grade_attempts_componentId`")
            }
        }

        private val MIGRATION_3_4 = object : Migration(3, 4) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("CREATE TABLE `assessment_components_new` (`id` TEXT NOT NULL, `subjectId` TEXT NOT NULL, `name` TEXT NOT NULL, `weightPercent` REAL NOT NULL, `grade` REAL, `createdAtMillis` INTEGER NOT NULL, PRIMARY KEY(`id`))")
                db.execSQL("WITH RECURSIVE flattened(`id`, `subjectId`, `name`, `weightPercent`, `grade`, `createdAtMillis`, `isGroup`) AS (SELECT `id`, `subjectId`, `name`, `weightPercent`, `grade`, `createdAtMillis`, `isGroup` FROM `assessment_components` WHERE `parentId` IS NULL UNION ALL SELECT child.`id`, child.`subjectId`, child.`name`, parent.`weightPercent` * child.`weightPercent` / 100.0, child.`grade`, child.`createdAtMillis`, child.`isGroup` FROM `assessment_components` child JOIN flattened parent ON child.`parentId` = parent.`id` WHERE parent.`isGroup` = 1) INSERT INTO `assessment_components_new` (`id`, `subjectId`, `name`, `weightPercent`, `grade`, `createdAtMillis`) SELECT `id`, `subjectId`, `name`, `weightPercent`, `grade`, `createdAtMillis` FROM flattened WHERE `isGroup` = 0")
                db.execSQL("DROP TABLE `assessment_components`")
                db.execSQL("ALTER TABLE `assessment_components_new` RENAME TO `assessment_components`")
                db.execSQL("CREATE INDEX `index_assessment_components_subjectId` ON `assessment_components` (`subjectId`)")
            }
        }

        private val MIGRATION_4_5 = object : Migration(4, 5) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE `assessment_components` ADD COLUMN `isApprovalExam` INTEGER NOT NULL DEFAULT 0")
            }
        }

        private val MIGRATION_5_6 = object : Migration(5, 6) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("CREATE TABLE IF NOT EXISTS `tasks` (`id` TEXT NOT NULL, `title` TEXT NOT NULL, `description` TEXT NOT NULL, `dueDateEpochDay` INTEGER NOT NULL, `priority` INTEGER NOT NULL, `repeatWeekly` INTEGER NOT NULL, `createdAtMillis` INTEGER NOT NULL, PRIMARY KEY(`id`))")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_tasks_dueDateEpochDay` ON `tasks` (`dueDateEpochDay`)")
                db.execSQL("CREATE TABLE IF NOT EXISTS `task_occurrences` (`taskId` TEXT NOT NULL, `occurrenceDateEpochDay` INTEGER NOT NULL, `completed` INTEGER NOT NULL, PRIMARY KEY(`taskId`, `occurrenceDateEpochDay`), FOREIGN KEY(`taskId`) REFERENCES `tasks`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_task_occurrences_taskId` ON `task_occurrences` (`taskId`)")
                db.execSQL("CREATE TABLE IF NOT EXISTS `events` (`id` TEXT NOT NULL, `title` TEXT NOT NULL, `description` TEXT NOT NULL, `location` TEXT NOT NULL, `startsAtMillis` INTEGER NOT NULL, `repeatWeekly` INTEGER NOT NULL, `createdAtMillis` INTEGER NOT NULL, PRIMARY KEY(`id`))")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_events_startsAtMillis` ON `events` (`startsAtMillis`)")
            }
        }

        private val MIGRATION_6_7 = object : Migration(6, 7) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("CREATE TABLE IF NOT EXISTS `semesters` (`id` TEXT NOT NULL, `name` TEXT NOT NULL, `isCurrent` INTEGER NOT NULL, `createdAtMillis` INTEGER NOT NULL, PRIMARY KEY(`id`))")
                db.execSQL("INSERT INTO `semesters` (`id`, `name`, `isCurrent`, `createdAtMillis`) SELECT lower(hex(randomblob(16))), CASE WHEN trim(`semesterLabel`) = '' THEN 'Semestre actual' ELSE trim(`semesterLabel`) END, 0, CAST(strftime('%s','now') AS INTEGER) * 1000 FROM `subjects` GROUP BY CASE WHEN trim(`semesterLabel`) = '' THEN 'Semestre actual' ELSE trim(`semesterLabel`) END")
                db.execSQL("INSERT INTO `semesters` (`id`, `name`, `isCurrent`, `createdAtMillis`) SELECT lower(hex(randomblob(16))), 'Semestre actual', 1, CAST(strftime('%s','now') AS INTEGER) * 1000 WHERE NOT EXISTS (SELECT 1 FROM `semesters`)")
                db.execSQL("UPDATE `semesters` SET `isCurrent` = 1 WHERE `id` = (SELECT `id` FROM `semesters` ORDER BY `createdAtMillis`, `name` LIMIT 1)")
                db.execSQL("ALTER TABLE `subjects` ADD COLUMN `semesterId` TEXT")
                db.execSQL("ALTER TABLE `subjects` ADD COLUMN `credits` REAL")
                db.execSQL("ALTER TABLE `subjects` ADD COLUMN `updatedAtMillis` INTEGER NOT NULL DEFAULT 0")
                db.execSQL("UPDATE `subjects` SET `semesterId` = (SELECT `id` FROM `semesters` WHERE `name` = CASE WHEN trim(`subjects`.`semesterLabel`) = '' THEN 'Semestre actual' ELSE trim(`subjects`.`semesterLabel`) END LIMIT 1), `updatedAtMillis` = `createdAtMillis`")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_subjects_semesterId` ON `subjects` (`semesterId`)")
                db.execSQL("ALTER TABLE `assessment_components` ADD COLUMN `evaluationDateEpochDay` INTEGER")
                db.execSQL("CREATE TABLE IF NOT EXISTS `grade_scales` (`id` TEXT NOT NULL, `subjectId` TEXT NOT NULL, `name` TEXT NOT NULL, `totalScore` REAL NOT NULL, `minimumGrade` REAL NOT NULL, `maximumGrade` REAL NOT NULL, `passingGrade` REAL NOT NULL, `exigencyPercent` REAL NOT NULL, `increment` REAL NOT NULL, `formula` TEXT NOT NULL, PRIMARY KEY(`id`))")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_grade_scales_subjectId` ON `grade_scales` (`subjectId`)")
            }
        }
    }
}
