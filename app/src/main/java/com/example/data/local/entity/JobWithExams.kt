package com.example.data.local.entity

import androidx.room.Embedded
import androidx.room.Relation

data class JobWithExams(
    @Embedded val job: JobCircularEntity,
    @Relation(
        parentColumn = "id",
        entityColumn = "jobId"
    )
    val exams: List<ExamScheduleEntity>
)
