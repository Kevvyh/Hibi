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

@Database(
    entities = [SubjectEntity::class, AssessmentComponent::class, TaskEntity::class, TaskOccurrenceEntity::class, EventEntity::class, SemesterEntity::class, GradeScaleEntity::class],
    version = 7,
    exportSchema = true
)
abstract class HibiDatabase : RoomDatabase() {
    abstract fun universityDao(): UniversityDao
    abstract fun organizationDao(): OrganizationDao

    companion object {
        @Volatile
        private var instance: HibiDatabase? = null

        fun getInstance(context: Context): HibiDatabase =
            instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext,
                    HibiDatabase::class.java,
                    "lifeos.db"
                ).addMigrations(MIGRATION_1_2, MIGRATION_2_3, MIGRATION_3_4, MIGRATION_4_5, MIGRATION_5_6, MIGRATION_6_7).build().also { instance = it }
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
