package com.example.ui.screens.jobs

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.core.i18n.AppStrings
import com.example.core.model.AdmitCardStatus
import com.example.core.model.ApplicationStatus
import com.example.core.model.JobCategory
import com.example.core.util.DateUtils
import com.example.data.local.entity.JobCircularEntity
import com.example.data.repository.JobRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class JobFormState(
    val id: Long = 0L,
    val syncUuid: String? = null,
    val createdAt: Long = 0L,
    val isCompleted: Boolean = false,
    // Circular
    val organizationName: String = "",
    val positionTitle: String = "",
    val category: JobCategory = JobCategory.GOVERNMENT,
    val circularNumber: String = "",
    val circularPublicationDate: String = "",
    val applicationStartDate: String = "",
    val applicationDeadline: String = "",
    val applicationUrl: String = "",
    val applicationFee: String = "",
    val circularNotes: String = "",
    val circularAttachmentUri: String = "",
    val circularAttachmentName: String = "",
    val circularAttachmentMime: String = "",
    // Application Tracking
    val applicationStatus: ApplicationStatus = ApplicationStatus.NOT_APPLIED,
    val applicationDate: String = "",
    val applicantId: String = "",
    val trackingNumber: String = "",
    val paymentTransactionId: String = "",
    val applicationNotes: String = "",
    // Admit Card
    val admitCardAvailableDate: String = "",
    val admitCardStartDate: String = "",
    val admitCardDeadline: String = "",
    val admitCardUrl: String = "",
    val admitCardStatus: AdmitCardStatus = AdmitCardStatus.NOT_AVAILABLE,
    val admitCardAttachmentUri: String = "",
    val admitCardAttachmentName: String = "",
    val admitCardAttachmentMime: String = "",
    // Validation & UI
    val orgError: String? = null,
    val positionError: String? = null,
    val deadlineError: String? = null,
    val pubDateError: String? = null,
    val startDateError: String? = null,
    val admitAvailError: String? = null,
    val admitStartError: String? = null,
    val isSaving: Boolean = false,
    val loaded: Boolean = false
)

class JobFormViewModel(
    private val repository: JobRepository,
    private val editJobId: Long?
) : ViewModel() {

    private val _state = MutableStateFlow(JobFormState())
    val state: StateFlow<JobFormState> = _state.asStateFlow()

    init {
        if (editJobId != null && editJobId > 0L) {
            viewModelScope.launch {
                val existing = repository.getJobWithExamsOnce(editJobId)?.job
                if (existing != null) {
                    _state.update {
                        it.copy(
                            id = existing.id,
                            syncUuid = existing.syncUuid,
                            createdAt = existing.createdAt,
                            isCompleted = existing.isCompleted,
                            organizationName = existing.organizationName,
                            positionTitle = existing.positionTitle,
                            category = JobCategory.fromKey(existing.category),
                            circularNumber = existing.circularNumber,
                            circularPublicationDate = existing.circularPublicationDate,
                            applicationStartDate = existing.applicationStartDate,
                            applicationDeadline = existing.applicationDeadline,
                            applicationUrl = existing.applicationUrl,
                            applicationFee = existing.applicationFee,
                            circularNotes = existing.circularNotes,
                            circularAttachmentUri = existing.circularAttachmentUri,
                            circularAttachmentName = existing.circularAttachmentName,
                            circularAttachmentMime = existing.circularAttachmentMime,
                            applicationStatus = ApplicationStatus.fromKey(existing.applicationStatus),
                            applicationDate = existing.applicationDate,
                            applicantId = existing.applicantId,
                            trackingNumber = existing.trackingNumber,
                            paymentTransactionId = existing.paymentTransactionId,
                            applicationNotes = existing.applicationNotes,
                            admitCardAvailableDate = existing.admitCardAvailableDate,
                            admitCardStartDate = existing.admitCardStartDate,
                            admitCardDeadline = existing.admitCardDeadline,
                            admitCardUrl = existing.admitCardUrl,
                            admitCardStatus = AdmitCardStatus.fromKey(existing.admitCardStatus),
                            admitCardAttachmentUri = existing.admitCardAttachmentUri,
                            admitCardAttachmentName = existing.admitCardAttachmentName,
                            admitCardAttachmentMime = existing.admitCardAttachmentMime,
                            loaded = true
                        )
                    }
                } else {
                    _state.update { it.copy(loaded = true) }
                }
            }
        } else {
            _state.update { it.copy(loaded = true) }
        }
    }

    fun update(transform: (JobFormState) -> JobFormState) {
        _state.update(transform)
    }

    fun save(strings: AppStrings, onSaved: (Long) -> Unit) {
        val current = _state.value
        val orgErr = if (current.organizationName.isBlank()) strings.errOrgRequired else null
        val posErr = if (current.positionTitle.isBlank()) strings.errPositionRequired else null
        val deadlineErr = if (!DateUtils.isValidIsoDate(current.applicationDeadline)) strings.errDeadlineRequired else null

        val pubVsStartErr = if (!DateUtils.validateDateOrder(current.circularPublicationDate, current.applicationStartDate)) {
            strings.errPubAfterStart
        } else if (!DateUtils.validateDateOrder(current.circularPublicationDate, current.applicationDeadline)) {
            strings.errPubAfterDeadline
        } else null

        val startVsDeadlineErr = if (!DateUtils.validateDateOrder(current.applicationStartDate, current.applicationDeadline)) {
            strings.errStartAfterDeadline
        } else null

        val admitStartErr = if (!DateUtils.validateDateOrder(current.admitCardStartDate, current.admitCardDeadline)) {
            strings.errAdmitStartAfterDeadline
        } else null

        val admitAvailErr = if (!DateUtils.validateDateOrder(current.admitCardAvailableDate, current.admitCardDeadline)) {
            strings.errAdmitAvailAfterDeadline
        } else null

        val hasError = listOf(
            orgErr, posErr, deadlineErr, pubVsStartErr, startVsDeadlineErr, admitStartErr, admitAvailErr
        ).any { it != null }

        if (hasError) {
            _state.update {
                it.copy(
                    orgError = orgErr,
                    positionError = posErr,
                    deadlineError = deadlineErr,
                    pubDateError = pubVsStartErr,
                    startDateError = startVsDeadlineErr,
                    admitStartError = admitStartErr,
                    admitAvailError = admitAvailErr
                )
            }
            return
        }

        _state.update { it.copy(isSaving = true) }
        viewModelScope.launch {
            val baseEntity = JobCircularEntity(
                id = current.id,
                organizationName = current.organizationName.trim(),
                positionTitle = current.positionTitle.trim(),
                category = current.category.key,
                circularNumber = current.circularNumber.trim(),
                circularPublicationDate = current.circularPublicationDate.trim(),
                applicationStartDate = current.applicationStartDate.trim(),
                applicationDeadline = current.applicationDeadline.trim(),
                applicationUrl = current.applicationUrl.trim(),
                applicationFee = current.applicationFee.trim(),
                circularNotes = current.circularNotes.trim(),
                circularAttachmentUri = current.circularAttachmentUri,
                circularAttachmentName = current.circularAttachmentName,
                circularAttachmentMime = current.circularAttachmentMime,
                applicationStatus = current.applicationStatus.key,
                applicationDate = current.applicationDate.trim(),
                applicantId = current.applicantId.trim(),
                trackingNumber = current.trackingNumber.trim(),
                paymentTransactionId = current.paymentTransactionId.trim(),
                applicationNotes = current.applicationNotes.trim(),
                isCompleted = current.isCompleted,
                admitCardAvailableDate = current.admitCardAvailableDate.trim(),
                admitCardStartDate = current.admitCardStartDate.trim(),
                admitCardDeadline = current.admitCardDeadline.trim(),
                admitCardUrl = current.admitCardUrl.trim(),
                admitCardStatus = current.admitCardStatus.key,
                admitCardAttachmentUri = current.admitCardAttachmentUri,
                admitCardAttachmentName = current.admitCardAttachmentName,
                admitCardAttachmentMime = current.admitCardAttachmentMime
            )
            val finalEntity = if (current.syncUuid != null) {
                baseEntity.copy(syncUuid = current.syncUuid, createdAt = current.createdAt)
            } else {
                baseEntity
            }
            val savedId = repository.saveJob(finalEntity)
            _state.update { it.copy(isSaving = false) }
            onSaved(savedId)
        }
    }
}
