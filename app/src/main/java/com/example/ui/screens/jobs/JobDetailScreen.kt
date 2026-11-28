package com.example.ui.screens.jobs

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Badge
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.DownloadDone
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.OpenInNew
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.ScrollableTabRow
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.core.i18n.LocalAppStrings
import com.example.core.model.AdmitCardStatus
import com.example.core.model.AppLanguage
import com.example.core.model.ApplicationStatus
import com.example.core.model.ExamType
import com.example.core.model.JobCategory
import com.example.core.model.UrgencyLevel
import com.example.core.util.AttachmentStorage
import com.example.core.util.DateUtils
import com.example.data.local.entity.ExamScheduleEntity
import com.example.data.local.entity.JobCircularEntity
import com.example.ui.components.AttachmentPreviewCard
import com.example.ui.components.CategoryBadge
import com.example.ui.components.UrgencyBadge
import kotlinx.coroutines.launch
import kotlin.math.abs

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun JobDetailScreen(
    viewModel: JobDetailViewModel,
    language: AppLanguage,
    onNavigateBack: () -> Unit,
    onEditJob: (Long) -> Unit,
    onAddExam: (Long) -> Unit,
    onEditExam: (Long, Long) -> Unit,
    modifier: Modifier = Modifier
) {
    val item by viewModel.jobWithExams.collectAsStateWithLifecycle()
    val strings = LocalAppStrings.current
    val context = LocalContext.current
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    BackHandler(onBack = onNavigateBack)

    var selectedTab by remember { mutableIntStateOf(0) }
    var showDeleteDialog by remember { mutableStateOf(false) }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = item?.job?.organizationName ?: strings.appName,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        fontWeight = FontWeight.Bold
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = strings.cancel
                        )
                    }
                },
                actions = {
                    val currentJob = item?.job
                    if (currentJob != null) {
                        IconButton(
                            onClick = { onEditJob(currentJob.id) },
                            modifier = Modifier.testTag("action_edit_job")
                        ) {
                            Icon(Icons.Filled.Edit, contentDescription = strings.actionEdit)
                        }
                        IconButton(
                            onClick = { showDeleteDialog = true },
                            modifier = Modifier.testTag("action_delete_job")
                        ) {
                            Icon(
                                Icons.Filled.Delete,
                                contentDescription = strings.actionDeleteJob,
                                tint = MaterialTheme.colorScheme.error
                            )
                        }
                    }
                }
            )
        }
    ) { innerPadding ->
        val data = item
        if (data == null) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
                contentAlignment = Alignment.Center
            ) {
                CircularProgressIndicator()
            }
            return@Scaffold
        }

        val job = data.job
        val exams = data.exams.sortedWith(compareBy<ExamScheduleEntity> { it.examDate }.thenBy { it.examStartTime })
        val appStatus = ApplicationStatus.fromKey(job.applicationStatus)
        val admitStatus = AdmitCardStatus.fromKey(job.admitCardStatus)
        val category = JobCategory.fromKey(job.category)
        val today = DateUtils.todayIso()
        val appDone = job.isCompleted || appStatus.isSubmittedOrComplete() || appStatus.isTerminalCancelled()
        val urgency = DateUtils.classifyUrgency(job.applicationDeadline, appDone, today)
        val diff = DateUtils.daysUntil(job.applicationDeadline, today) ?: 0L
        val urgencyLabel = when (urgency) {
            UrgencyLevel.COMPLETED -> strings.urgencyCompleted
            UrgencyLevel.OVERDUE -> strings.daysOverdue(abs(diff))
            UrgencyLevel.DUE_SOON, UrgencyLevel.UPCOMING -> strings.daysLeft(diff)
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            // Summary Banner
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
                shape = RoundedCornerShape(18.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        CategoryBadge(category = category)
                        UrgencyBadge(level = urgency, label = urgencyLabel)
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = job.positionTitle,
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = job.organizationName,
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(10.dp))

                    // Quick Actions FlowRow
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        if (job.applicationUrl.isNotBlank()) {
                            AssistChip(
                                onClick = {
                                    if (!openExternalUrl(context, job.applicationUrl)) {
                                        scope.launch { snackbarHostState.showSnackbar(strings.invalidUrlMsg) }
                                    }
                                },
                                label = { Text(strings.actionOpenWebsite) },
                                leadingIcon = {
                                    Icon(Icons.Filled.Language, contentDescription = null)
                                }
                            )
                        }
                        if (job.admitCardUrl.isNotBlank()) {
                            AssistChip(
                                onClick = {
                                    if (!openExternalUrl(context, job.admitCardUrl)) {
                                        scope.launch { snackbarHostState.showSnackbar(strings.invalidUrlMsg) }
                                    }
                                },
                                label = { Text(strings.actionDownloadAdmit) },
                                leadingIcon = {
                                    Icon(Icons.Filled.Badge, contentDescription = null)
                                }
                            )
                        }
                        AssistChip(
                            onClick = { onAddExam(job.id) },
                            label = { Text(strings.actionAddExam) },
                            leadingIcon = {
                                Icon(Icons.Filled.Add, contentDescription = null)
                            },
                            modifier = Modifier.testTag("chip_add_exam")
                        )
                        if (!job.isCompleted) {
                            AssistChip(
                                onClick = {
                                    viewModel.markApplicationCompleted()
                                    scope.launch { snackbarHostState.showSnackbar(strings.markedCompletedMsg) }
                                },
                                label = { Text(strings.actionMarkCompleted) },
                                leadingIcon = {
                                    Icon(Icons.Filled.CheckCircle, contentDescription = null)
                                },
                                modifier = Modifier.testTag("chip_mark_completed")
                            )
                        }
                    }
                }
            }

            val tabs = listOf(
                strings.tabCircular,
                strings.tabApplication,
                strings.tabAdmitCard,
                strings.tabExams,
                strings.tabNotes
            )

            ScrollableTabRow(
                selectedTabIndex = selectedTab,
                edgePadding = 12.dp
            ) {
                tabs.forEachIndexed { index, title ->
                    Tab(
                        selected = selectedTab == index,
                        onClick = { selectedTab = index },
                        text = { Text(title, fontWeight = FontWeight.SemiBold) },
                        modifier = Modifier.testTag("detail_tab_$index")
                    )
                }
            }

            Column(
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(16.dp)
            ) {
                when (selectedTab) {
                    0 -> CircularDetailsTab(job = job, language = language)
                    1 -> ApplicationDetailsTab(job = job, language = language)
                    2 -> AdmitCardTab(
                        job = job,
                        admitStatus = admitStatus,
                        language = language,
                        onDownloadUrl = {
                            if (!openExternalUrl(context, job.admitCardUrl)) {
                                scope.launch { snackbarHostState.showSnackbar(strings.invalidUrlMsg) }
                            }
                        },
                        onMarkDownloaded = {
                            viewModel.markAdmitCardDownloaded()
                            scope.launch { snackbarHostState.showSnackbar(strings.markedAdmitDownloadedMsg) }
                        }
                    )
                    3 -> ExamsScheduleTab(
                        exams = exams,
                        language = language,
                        onAddExam = { onAddExam(job.id) },
                        onEditExam = { examId -> onEditExam(job.id, examId) },
                        onToggleCompleted = { examId, done -> viewModel.toggleExamCompleted(examId, done) },
                        onDeleteExam = { examId -> viewModel.deleteExam(examId) },
                        onOpenNoticeUrl = { url ->
                            if (!openExternalUrl(context, url)) {
                                scope.launch { snackbarHostState.showSnackbar(strings.invalidUrlMsg) }
                            }
                        }
                    )
                    4 -> NotesAndAttachmentsTab(job = job)
                }
            }
        }
    }

    if (showDeleteDialog) {
        AlertDialog(
            onDismissRequest = { showDeleteDialog = false },
            title = { Text(strings.confirmDeleteJobTitle) },
            text = { Text(strings.confirmDeleteJobMsg) },
            confirmButton = {
                TextButton(
                    onClick = {
                        showDeleteDialog = false
                        viewModel.deleteJob(onNavigateBack)
                    },
                    colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error)
                ) {
                    Text(strings.delete)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteDialog = false }) {
                    Text(strings.cancel)
                }
            }
        )
    }
}

@Composable
private fun CircularDetailsTab(job: JobCircularEntity, language: AppLanguage) {
    val strings = LocalAppStrings.current
    DetailCard {
        DetailRow(strings.organizationName.removeSuffix(" *"), job.organizationName)
        DetailRow(strings.jobPosition.removeSuffix(" *"), job.positionTitle)
        DetailRow(strings.jobCategory, strings.categoryLabel(JobCategory.fromKey(job.category)))
        DetailRow(strings.circularNumberOptional, job.circularNumber.ifBlank { "-" })
        DetailRow(strings.circularPubDate, DateUtils.formatDisplayDate(job.circularPublicationDate, language))
        DetailRow(strings.appStartDate, DateUtils.formatDisplayDate(job.applicationStartDate, language))
        DetailRow(strings.appDeadline.removeSuffix(" *"), DateUtils.formatDisplayDate(job.applicationDeadline, language))
        DetailRow(strings.appFee, if (job.applicationFee.isBlank()) "-" else "৳ ${job.applicationFee}")
        DetailRow(strings.appWebsiteUrl, job.applicationUrl.ifBlank { "-" })
    }
}

@Composable
private fun ApplicationDetailsTab(job: JobCircularEntity, language: AppLanguage) {
    val strings = LocalAppStrings.current
    val status = ApplicationStatus.fromKey(job.applicationStatus)
    DetailCard {
        DetailRow(strings.appStatus, strings.applicationStatusLabel(status))
        DetailRow(strings.appDate, DateUtils.formatDisplayDate(job.applicationDate, language))
        DetailRow(strings.applicantId, job.applicantId.ifBlank { "-" })
        DetailRow(strings.trackingNumber, job.trackingNumber.ifBlank { "-" })
        DetailRow(strings.paymentTrxId, job.paymentTransactionId.ifBlank { "-" })
        DetailRow(strings.urgencyCompleted, if (job.isCompleted) strings.yes else strings.no)
    }
}

@Composable
private fun AdmitCardTab(
    job: JobCircularEntity,
    admitStatus: AdmitCardStatus,
    language: AppLanguage,
    onDownloadUrl: () -> Unit,
    onMarkDownloaded: () -> Unit
) {
    val strings = LocalAppStrings.current
    DetailCard {
        DetailRow(strings.admitStatus, strings.admitStatusLabel(admitStatus))
        DetailRow(strings.admitAvailableDate, DateUtils.formatDisplayDate(job.admitCardAvailableDate, language))
        DetailRow(strings.admitStartDate, DateUtils.formatDisplayDate(job.admitCardStartDate, language))
        DetailRow(strings.admitDeadline, DateUtils.formatDisplayDate(job.admitCardDeadline, language))
        DetailRow(strings.admitDownloadUrl, job.admitCardUrl.ifBlank { "-" })

        Spacer(modifier = Modifier.height(8.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
            if (job.admitCardUrl.isNotBlank()) {
                OutlinedButton(onClick = onDownloadUrl, modifier = Modifier.weight(1f)) {
                    Icon(Icons.Filled.OpenInNew, contentDescription = null)
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(strings.actionDownloadAdmit)
                }
            }
            if (admitStatus != AdmitCardStatus.DOWNLOADED) {
                Button(
                    onClick = onMarkDownloaded,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("button_mark_admit_downloaded")
                ) {
                    Icon(Icons.Filled.DownloadDone, contentDescription = null)
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(strings.actionMarkAdmitDownloaded)
                }
            }
        }
    }
}

@Composable
private fun ExamsScheduleTab(
    exams: List<ExamScheduleEntity>,
    language: AppLanguage,
    onAddExam: () -> Unit,
    onEditExam: (Long) -> Unit,
    onToggleCompleted: (Long, Boolean) -> Unit,
    onDeleteExam: (Long) -> Unit,
    onOpenNoticeUrl: (String) -> Unit
) {
    val strings = LocalAppStrings.current
    Button(
        onClick = onAddExam,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("button_add_exam_tab")
    ) {
        Icon(Icons.Filled.Add, contentDescription = null)
        Spacer(modifier = Modifier.width(8.dp))
        Text(strings.actionAddExam)
    }

    if (exams.isEmpty()) {
        DetailCard {
            Text(
                text = strings.noExamsForJob,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    } else {
        exams.forEach { exam ->
            val type = ExamType.fromKey(exam.examType)
            val today = DateUtils.todayIso()
            val urgency = DateUtils.classifyUrgency(exam.examDate, exam.isCompleted, today)
            val diff = DateUtils.daysUntil(exam.examDate, today) ?: 0L
            val badgeLabel = when (urgency) {
                UrgencyLevel.COMPLETED -> strings.urgencyCompleted
                UrgencyLevel.OVERDUE -> strings.daysOverdue(abs(diff))
                UrgencyLevel.DUE_SOON, UrgencyLevel.UPCOMING -> strings.daysLeft(diff)
            }

            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = strings.examTypeLabel(type),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        UrgencyBadge(level = urgency, label = badgeLabel)
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    DetailRow(strings.examDate.removeSuffix(" *"), DateUtils.formatDisplayDate(exam.examDate, language))
                    val timeRange = buildString {
                        append(DateUtils.formatDisplayTime(exam.examStartTime, language))
                        if (exam.examEndTime.isNotBlank()) {
                            append(" – ")
                            append(DateUtils.formatDisplayTime(exam.examEndTime, language))
                        }
                    }
                    DetailRow(strings.examStartTime, timeRange)
                    if (exam.examVenue.isNotBlank()) DetailRow(strings.examVenue, exam.examVenue)
                    DetailRow(strings.admitCardRequired, if (exam.admitCardRequired) strings.yes else strings.no)
                    if (exam.examInstructions.isNotBlank()) DetailRow(strings.examInstructions, exam.examInstructions)

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 8.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Checkbox(
                                checked = exam.isCompleted,
                                onCheckedChange = { checked -> onToggleCompleted(exam.id, checked) }
                            )
                            Text(
                                text = strings.examCompletedToggle,
                                style = MaterialTheme.typography.bodyMedium
                            )
                        }
                        Row {
                            if (exam.examNoticeUrl.isNotBlank()) {
                                IconButton(onClick = { onOpenNoticeUrl(exam.examNoticeUrl) }) {
                                    Icon(Icons.Filled.OpenInNew, contentDescription = strings.examNoticeUrl)
                                }
                            }
                            IconButton(onClick = { onEditExam(exam.id) }) {
                                Icon(Icons.Filled.Edit, contentDescription = strings.actionEdit)
                            }
                            IconButton(onClick = { onDeleteExam(exam.id) }) {
                                Icon(
                                    Icons.Filled.Delete,
                                    contentDescription = strings.delete,
                                    tint = MaterialTheme.colorScheme.error
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun NotesAndAttachmentsTab(job: JobCircularEntity) {
    val strings = LocalAppStrings.current
    val context = LocalContext.current

    DetailCard {
        DetailRow(strings.circularNotes, job.circularNotes.ifBlank { "-" })
        DetailRow(strings.appNotes, job.applicationNotes.ifBlank { "-" })
    }

    if (job.circularAttachmentUri.isNotBlank()) {
        AttachmentPreviewCard(
            title = strings.circularAttachment,
            uriString = job.circularAttachmentUri,
            fileName = job.circularAttachmentName,
            mimeType = job.circularAttachmentMime,
            onOpen = {
                AttachmentStorage.openAttachment(
                    context,
                    job.circularAttachmentUri,
                    job.circularAttachmentMime
                )
            }
        )
    } else {
        DetailCard {
            DetailRow(strings.circularAttachment, strings.noAttachmentSaved)
        }
    }

    if (job.admitCardAttachmentUri.isNotBlank()) {
        AttachmentPreviewCard(
            title = strings.admitAttachment,
            uriString = job.admitCardAttachmentUri,
            fileName = job.admitCardAttachmentName,
            mimeType = job.admitCardAttachmentMime,
            onOpen = {
                AttachmentStorage.openAttachment(
                    context,
                    job.admitCardAttachmentUri,
                    job.admitCardAttachmentMime
                )
            }
        )
    } else {
        DetailCard {
            DetailRow(strings.admitAttachment, strings.noAttachmentSaved)
        }
    }
}

@Composable
private fun DetailCard(content: @Composable () -> Unit) {
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
        shape = RoundedCornerShape(16.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.padding(16.dp)
        ) {
            content()
        }
    }
}

@Composable
private fun DetailRow(label: String, value: String) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = value,
            style = MaterialTheme.typography.bodyLarge
        )
        HorizontalDivider(
            modifier = Modifier.padding(top = 6.dp),
            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
        )
    }
}

private fun openExternalUrl(context: Context, rawUrl: String): Boolean {
    val trimmed = rawUrl.trim()
    if (trimmed.isBlank()) return false
    val normalized = if (trimmed.startsWith("http://") || trimmed.startsWith("https://")) {
        trimmed
    } else {
        "https://$trimmed"
    }
    return try {
        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(normalized)).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(intent)
        true
    } catch (_: Exception) {
        false
    }
}
