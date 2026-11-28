package com.example.data.local.entity

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import com.example.core.model.AdmitCardStatus
import com.example.core.model.ApplicationStatus
import com.example.core.model.JobCategory
import java.util.UUID

@Entity(
    tableName = "job_circulars",
    indices = [Index(value = ["syncUuid"], unique = true)]
)
data class JobCircularEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0L,
    val syncUuid: String = UUID.randomUUID().toString(),
    val organizationName: String,
    val positionTitle: String,
    val category: String = JobCategory.GOVERNMENT.key,
    val circularNumber: String = "",
    val circularPublicationDate: String = "",
    val applicationStartDate: String = "",
    val applicationDeadline: String,
    val applicationUrl: String = "",
    val applicationFee: String = "",
    val circularNotes: String = "",
    val circularAttachmentUri: String = "",
    val circularAttachmentName: String = "",
    val circularAttachmentMime: String = "",
    // Application Tracking
    val applicationStatus: String = ApplicationStatus.NOT_APPLIED.key,
    val applicationDate: String = "",
    val applicantId: String = "",
    val trackingNumber: String = "",
    val paymentTransactionId: String = "",
    val applicationNotes: String = "",
    val isCompleted: Boolean = false,
    // Admit Card Management
    val admitCardAvailableDate: String = "",
    val admitCardStartDate: String = "",
    val admitCardDeadline: String = "",
    val admitCardUrl: String = "",
    val admitCardStatus: String = AdmitCardStatus.NOT_AVAILABLE.key,
    val admitCardAttachmentUri: String = "",
    val admitCardAttachmentName: String = "",
    val admitCardAttachmentMime: String = "",
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
)
