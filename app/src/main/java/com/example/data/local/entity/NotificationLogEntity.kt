package com.example.data.local.entity

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "notification_logs",
    indices = [Index(value = ["dedupeKey"], unique = true)]
)
data class NotificationLogEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0L,
    val dedupeKey: String,
    val jobId: Long,
    val examId: Long? = null,
    val eventType: String,
    val title: String,
    val message: String,
    val eventDate: String,
    val daysBefore: Int,
    val triggeredAt: Long = System.currentTimeMillis()
)
