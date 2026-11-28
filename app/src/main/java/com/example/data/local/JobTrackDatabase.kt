package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import com.example.data.local.dao.ExamScheduleDao
import com.example.data.local.dao.JobCircularDao
import com.example.data.local.dao.NotificationLogDao
import com.example.data.local.entity.ExamScheduleEntity
import com.example.data.local.entity.JobCircularEntity
import com.example.data.local.entity.NotificationLogEntity

@Database(
    entities = [
        JobCircularEntity::class,
        ExamScheduleEntity::class,
        NotificationLogEntity::class
    ],
    version = 1,
    exportSchema = false
)
abstract class JobTrackDatabase : RoomDatabase() {
    abstract fun jobCircularDao(): JobCircularDao
    abstract fun examScheduleDao(): ExamScheduleDao
    abstract fun notificationLogDao(): NotificationLogDao

    companion object {
        @Volatile
        private var INSTANCE: JobTrackDatabase? = null

        fun getInstance(context: Context): JobTrackDatabase =
            INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    JobTrackDatabase::class.java,
                    "jobtrack_bd.db"
                ).build().also { INSTANCE = it }
            }
    }
}
