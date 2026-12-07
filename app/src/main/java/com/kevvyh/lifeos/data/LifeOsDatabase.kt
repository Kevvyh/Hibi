package com.kevvyh.lifeos.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import com.kevvyh.lifeos.data.university.SubjectEntity
import com.kevvyh.lifeos.data.university.UniversityDao

@Database(
    entities = [SubjectEntity::class],
    version = 1,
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
                ).build().also { instance = it }
            }
    }
}
