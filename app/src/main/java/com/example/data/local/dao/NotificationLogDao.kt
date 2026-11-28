package com.example.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.example.data.local.entity.NotificationLogEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface NotificationLogDao {

    @Query("SELECT * FROM notification_logs ORDER BY triggeredAt DESC")
    fun observeAllLogs(): Flow<List<NotificationLogEntity>>

    @Query("SELECT EXISTS(SELECT 1 FROM notification_logs WHERE dedupeKey = :dedupeKey)")
    suspend fun hasBeenSent(dedupeKey: String): Boolean

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertLog(log: NotificationLogEntity): Long

    @Query("DELETE FROM notification_logs WHERE jobId = :jobId")
    suspend fun deleteLogsForJob(jobId: Long)

    @Query("DELETE FROM notification_logs")
    suspend fun clearAllLogs()
}
