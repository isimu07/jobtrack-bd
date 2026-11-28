package com.example.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.example.data.local.entity.ExamScheduleEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface ExamScheduleDao {

    @Query("SELECT * FROM exam_schedules WHERE jobId = :jobId ORDER BY examDate ASC, examStartTime ASC")
    fun observeExamsForJob(jobId: Long): Flow<List<ExamScheduleEntity>>

    @Query("SELECT * FROM exam_schedules ORDER BY examDate ASC, examStartTime ASC")
    fun observeAllExams(): Flow<List<ExamScheduleEntity>>

    @Query("SELECT * FROM exam_schedules ORDER BY examDate ASC, examStartTime ASC")
    suspend fun getAllExamsOnce(): List<ExamScheduleEntity>

    @Query("SELECT * FROM exam_schedules WHERE id = :examId")
    suspend fun getExamById(examId: Long): ExamScheduleEntity?

    @Query("SELECT * FROM exam_schedules WHERE syncUuid = :syncUuid LIMIT 1")
    suspend fun getBySyncUuid(syncUuid: String): ExamScheduleEntity?

    @Query(
        """
        SELECT * FROM exam_schedules
        WHERE jobId = :jobId AND examType = :examType AND examDate = :examDate AND examStartTime = :examStartTime
        LIMIT 1
        """
    )
    suspend fun findByNaturalKey(
        jobId: Long,
        examType: String,
        examDate: String,
        examStartTime: String
    ): ExamScheduleEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertExam(exam: ExamScheduleEntity): Long

    @Update
    suspend fun updateExam(exam: ExamScheduleEntity)

    @Query("DELETE FROM exam_schedules WHERE id = :examId")
    suspend fun deleteExamById(examId: Long)
}
