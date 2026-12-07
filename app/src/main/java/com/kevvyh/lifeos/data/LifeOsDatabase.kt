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

@Database(
    entities = [SubjectEntity::class, AssessmentComponent::class],
    version = 3,
    exportSchema = true
)
abstract class LifeOsDatabase : RoomDatabase() {
    abstract fun universityDao(): UniversityDao

    companion object {
        @Volatile
        private var instance: LifeOsDatabase? = null

        fun getInstance(context: Context): LifeOsDatabase =
            instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext,
                    LifeOsDatabase::class.java,
                    "lifeos.db"
                ).addMigrations(MIGRATION_1_2, MIGRATION_2_3).build().also { instance = it }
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
    }
}
