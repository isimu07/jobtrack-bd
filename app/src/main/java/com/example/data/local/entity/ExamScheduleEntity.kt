package com.example.data.local.entity

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import com.example.core.model.ExamType
import java.util.UUID

@Entity(
    tableName = "exam_schedules",
    foreignKeys = [
        ForeignKey(
            entity = JobCircularEntity::class,
            parentColumns = ["id"],
            childColumns = ["jobId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [
        Index(value = ["jobId"]),
        Index(value = ["syncUuid"], unique = true)
    ]
)
data class ExamScheduleEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0L,
    val syncUuid: String = UUID.randomUUID().toString(),
    val jobId: Long,
    val examType: String = ExamType.PRELIMINARY.key,
    val examDate: String,
    val examStartTime: String = "10:00",
    val examEndTime: String = "",
    val examVenue: String = "",
    val examInstructions: String = "",
    val examNoticeUrl: String = "",
    val admitCardRequired: Boolean = true,
    val isCompleted: Boolean = false,
    val createdAt: Long = System.currentTimeMillis()
)
