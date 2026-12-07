package com.kevvyh.lifeos.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import com.kevvyh.lifeos.data.university.AssessmentComponent
import com.kevvyh.lifeos.data.university.SubjectEntity
import com.kevvyh.lifeos.data.university.UniversityDao
import com.kevvyh.lifeos.data.organization.EventEntity
import com.kevvyh.lifeos.data.organization.OrganizationDao
import com.kevvyh.lifeos.data.organization.TaskEntity
import com.kevvyh.lifeos.data.organization.TaskOccurrenceEntity

@Database(
    entities = [SubjectEntity::class, AssessmentComponent::class, TaskEntity::class, TaskOccurrenceEntity::class, EventEntity::class],
    version = 6,
    exportSchema = true
)
abstract class LifeOsDatabase : RoomDatabase() {
    abstract fun universityDao(): UniversityDao
    abstract fun organizationDao(): OrganizationDao

    companion object {
        @Volatile
        private var instance: LifeOsDatabase? = null

        fun getInstance(context: Context): LifeOsDatabase =
            instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext,
                    LifeOsDatabase::class.java,
                    "lifeos.db"
                ).addMigrations(MIGRATION_1_2, MIGRATION_2_3, MIGRATION_3_4, MIGRATION_4_5, MIGRATION_5_6).build().also { instance = it }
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
    }
}
