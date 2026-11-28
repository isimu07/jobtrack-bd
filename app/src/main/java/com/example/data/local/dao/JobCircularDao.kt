package com.example.data.local.dao

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import com.example.data.local.entity.JobCircularEntity
import com.example.data.local.entity.JobWithExams
import kotlinx.coroutines.flow.Flow

@Dao
interface JobCircularDao {

    @Transaction
    @Query("SELECT * FROM job_circulars ORDER BY applicationDeadline ASC")
    fun observeAllJobsWithExams(): Flow<List<JobWithExams>>

    @Transaction
    @Query("SELECT * FROM job_circulars ORDER BY applicationDeadline ASC")
    suspend fun getAllJobsWithExamsOnce(): List<JobWithExams>

    @Transaction
    @Query("SELECT * FROM job_circulars WHERE id = :jobId")
    fun observeJobWithExams(jobId: Long): Flow<JobWithExams?>

    @Transaction
    @Query("SELECT * FROM job_circulars WHERE id = :jobId")
    suspend fun getJobWithExamsOnce(jobId: Long): JobWithExams?

    @Query("SELECT * FROM job_circulars WHERE id = :jobId")
    suspend fun getJobById(jobId: Long): JobCircularEntity?

    @Query("SELECT * FROM job_circulars WHERE syncUuid = :syncUuid LIMIT 1")
    suspend fun getBySyncUuid(syncUuid: String): JobCircularEntity?

    @Query(
        """
        SELECT * FROM job_circulars
        WHERE LOWER(TRIM(organizationName)) = LOWER(TRIM(:org))
          AND LOWER(TRIM(positionTitle)) = LOWER(TRIM(:pos))
          AND applicationDeadline = :deadline
          AND LOWER(TRIM(circularNumber)) = LOWER(TRIM(:circularNumber))
        LIMIT 1
        """
    )
    suspend fun findByNaturalKey(
        org: String,
        pos: String,
        deadline: String,
        circularNumber: String
    ): JobCircularEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertJob(job: JobCircularEntity): Long

    @Update
    suspend fun updateJob(job: JobCircularEntity)

    @Delete
    suspend fun deleteJob(job: JobCircularEntity)

    @Query("DELETE FROM job_circulars WHERE id = :jobId")
    suspend fun deleteJobById(jobId: Long)
}
