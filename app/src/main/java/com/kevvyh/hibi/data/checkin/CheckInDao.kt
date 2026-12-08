package com.kevvyh.hibi.data.checkin

import androidx.room.Dao
import androidx.room.Query
import androidx.room.Upsert
import kotlinx.coroutines.flow.Flow

@Dao
interface CheckInDao {
    @Query("SELECT * FROM daily_check_ins ORDER BY dateEpochDay DESC, answeredAtMillis DESC")
    fun observeAll(): Flow<List<DailyCheckInEntity>>

    @Query("SELECT * FROM daily_check_ins WHERE dateEpochDay = :day AND slot = :slot LIMIT 1")
    suspend fun find(day: Long, slot: String): DailyCheckInEntity?

    @Upsert
    suspend fun save(checkIn: DailyCheckInEntity)
}
