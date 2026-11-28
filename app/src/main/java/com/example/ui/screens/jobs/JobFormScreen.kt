package com.example.ui.screens.jobs

import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AttachFile
import androidx.compose.material.icons.filled.Image
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.core.i18n.LocalAppStrings
import com.example.core.model.AdmitCardStatus
import com.example.core.model.AppLanguage
import com.example.core.model.ApplicationStatus
import com.example.core.model.JobCategory
import com.example.core.util.AttachmentStorage
import com.example.ui.components.AttachmentPreviewCard
import com.example.ui.components.DatePickerField

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun JobFormScreen(
    viewModel: JobFormViewModel,
    language: AppLanguage,
    isEditMode: Boolean,
    onNavigateBack: () -> Unit,
    onSaved: (Long) -> Unit,
    modifier: Modifier = Modifier
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val strings = LocalAppStrings.current
    val context = LocalContext.current

    BackHandler(onBack = onNavigateBack)

    var pickingTarget by remember { mutableStateOf("CIRCULAR") }

    val documentPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            val saved = AttachmentStorage.copyUriToInternalStorage(context, uri)
            if (saved != null) {
                if (pickingTarget == "CIRCULAR") {
                    viewModel.update {
                        it.copy(
                            circularAttachmentUri = saved.uriString,
                            circularAttachmentName = saved.displayName,
                            circularAttachmentMime = saved.mimeType
                        )
                    }
                } else {
                    viewModel.update {
                        it.copy(
                            admitCardAttachmentUri = saved.uriString,
                            admitCardAttachmentName = saved.displayName,
                            admitCardAttachmentMime = saved.mimeType
                        )
                    }
                }
            }
        }
    }

    val imagePickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            val saved = AttachmentStorage.copyUriToInternalStorage(context, uri)
            if (saved != null) {
                if (pickingTarget == "CIRCULAR") {
                    viewModel.update {
                        it.copy(
                            circularAttachmentUri = saved.uriString,
                            circularAttachmentName = saved.displayName,
                            circularAttachmentMime = saved.mimeType
                        )
                    }
                } else {
                    viewModel.update {
                        it.copy(
                            admitCardAttachmentUri = saved.uriString,
                            admitCardAttachmentName = saved.displayName,
                            admitCardAttachmentMime = saved.mimeType
                        )
                    }
                }
            }
        }
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = if (isEditMode) strings.editJobTitle else strings.newJobTitle,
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
                }
            )
        }
    ) { innerPadding ->
        Column(
            verticalArrangement = Arrangement.spacedBy(16.dp),
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 12.dp)
        ) {
            // Section 1: Circular Details
            FormSectionCard(title = strings.sectionCircular) {
                OutlinedTextField(
                    value = state.organizationName,
                    onValueChange = { v -> viewModel.update { it.copy(organizationName = v, orgError = null) } },
                    label = { Text(strings.organizationName) },
                    isError = state.orgError != null,
                    supportingText = state.orgError?.let { { Text(it) } },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("input_org_name")
                )

                OutlinedTextField(
                    value = state.positionTitle,
                    onValueChange = { v -> viewModel.update { it.copy(positionTitle = v, positionError = null) } },
                    label = { Text(strings.jobPosition) },
                    isError = state.positionError != null,
                    supportingText = state.positionError?.let { { Text(it) } },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("input_position")
                )

                Text(
                    text = strings.jobCategory,
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    JobCategory.entries.forEach { cat ->
                        FilterChip(
                            selected = state.category == cat,
                            onClick = { viewModel.update { it.copy(category = cat) } },
                            label = { Text(strings.categoryLabel(cat)) }
                        )
                    }
                }

                OutlinedTextField(
                    value = state.circularNumber,
                    onValueChange = { v -> viewModel.update { it.copy(circularNumber = v) } },
                    label = { Text(strings.circularNumberOptional) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                DatePickerField(
                    label = strings.circularPubDate,
                    valueIso = state.circularPublicationDate,
                    language = language,
                    errorText = state.pubDateError,
                    onDateSelected = { d ->
                        viewModel.update { it.copy(circularPublicationDate = d, pubDateError = null) }
                    },
                    testTag = "input_pub_date"
                )

                DatePickerField(
                    label = strings.appStartDate,
                    valueIso = state.applicationStartDate,
                    language = language,
                    errorText = state.startDateError,
                    onDateSelected = { d ->
                        viewModel.update { it.copy(applicationStartDate = d, startDateError = null, pubDateError = null) }
                    },
                    testTag = "input_start_date"
                )

                DatePickerField(
                    label = strings.appDeadline,
                    valueIso = state.applicationDeadline,
                    language = language,
                    allowClear = false,
                    errorText = state.deadlineError,
                    onDateSelected = { d ->
                        viewModel.update { it.copy(applicationDeadline = d, deadlineError = null, startDateError = null) }
                    },
                    testTag = "input_app_deadline"
                )

                OutlinedTextField(
                    value = state.applicationUrl,
                    onValueChange = { v -> viewModel.update { it.copy(applicationUrl = v) } },
                    label = { Text(strings.appWebsiteUrl) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = state.applicationFee,
                    onValueChange = { v -> viewModel.update { it.copy(applicationFee = v) } },
                    label = { Text(strings.appFee) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = state.circularNotes,
                    onValueChange = { v -> viewModel.update { it.copy(circularNotes = v) } },
                    label = { Text(strings.circularNotes) },
                    minLines = 2,
                    maxLines = 4,
                    modifier = Modifier.fillMaxWidth()
                )

                Text(
                    text = strings.circularAttachment,
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                if (state.circularAttachmentUri.isNotBlank()) {
                    AttachmentPreviewCard(
                        title = strings.circularAttachment,
                        uriString = state.circularAttachmentUri,
                        fileName = state.circularAttachmentName,
                        mimeType = state.circularAttachmentMime,
                        onOpen = {
                            AttachmentStorage.openAttachment(
                                context,
                                state.circularAttachmentUri,
                                state.circularAttachmentMime
                            )
                        },
                        onRemove = {
                            viewModel.update {
                                it.copy(
                                    circularAttachmentUri = "",
                                    circularAttachmentName = "",
                                    circularAttachmentMime = ""
                                )
                            }
                        }
                    )
                } else {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(
                            onClick = {
                                pickingTarget = "CIRCULAR"
                                documentPickerLauncher.launch(arrayOf("application/pdf", "image/*"))
                            },
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Filled.AttachFile, contentDescription = null)
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(strings.pickDocument)
                        }
                        OutlinedButton(
                            onClick = {
                                pickingTarget = "CIRCULAR"
                                imagePickerLauncher.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                )
                            },
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Filled.Image, contentDescription = null)
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(strings.pickImage)
                        }
                    }
                }
            }

            // Section 2: Application Tracking
            FormSectionCard(title = strings.sectionApplication) {
                var appStatusMenuExpanded by remember { mutableStateOf(false) }
                ExposedDropdownMenuBox(
                    expanded = appStatusMenuExpanded,
                    onExpandedChange = { appStatusMenuExpanded = it }
                ) {
                    OutlinedTextField(
                        value = strings.applicationStatusLabel(state.applicationStatus),
                        onValueChange = {},
                        readOnly = true,
                        label = { Text(strings.appStatus) },
                        trailingIcon = {
                            ExposedDropdownMenuDefaults.TrailingIcon(expanded = appStatusMenuExpanded)
                        },
                        modifier = Modifier
                            .menuAnchor(MenuAnchorType.PrimaryNotEditable)
                            .fillMaxWidth()
                    )
                    ExposedDropdownMenu(
                        expanded = appStatusMenuExpanded,
                        onDismissRequest = { appStatusMenuExpanded = false }
                    ) {
                        ApplicationStatus.entries.forEach { st ->
                            DropdownMenuItem(
                                text = { Text(strings.applicationStatusLabel(st)) },
                                onClick = {
                                    viewModel.update { it.copy(applicationStatus = st) }
                                    appStatusMenuExpanded = false
                                }
                            )
                        }
                    }
                }

                DatePickerField(
                    label = strings.appDate,
                    valueIso = state.applicationDate,
                    language = language,
                    onDateSelected = { d -> viewModel.update { it.copy(applicationDate = d) } }
                )

                OutlinedTextField(
                    value = state.applicantId,
                    onValueChange = { v -> viewModel.update { it.copy(applicantId = v) } },
                    label = { Text(strings.applicantId) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = state.trackingNumber,
                    onValueChange = { v -> viewModel.update { it.copy(trackingNumber = v) } },
                    label = { Text(strings.trackingNumber) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = state.paymentTransactionId,
                    onValueChange = { v -> viewModel.update { it.copy(paymentTransactionId = v) } },
                    label = { Text(strings.paymentTrxId) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = state.applicationNotes,
                    onValueChange = { v -> viewModel.update { it.copy(applicationNotes = v) } },
                    label = { Text(strings.appNotes) },
                    minLines = 2,
                    maxLines = 4,
                    modifier = Modifier.fillMaxWidth()
                )
            }

            // Section 3: Admit Card Management
            FormSectionCard(title = strings.sectionAdmitCard) {
                var admitMenuExpanded by remember { mutableStateOf(false) }
                ExposedDropdownMenuBox(
                    expanded = admitMenuExpanded,
                    onExpandedChange = { admitMenuExpanded = it }
                ) {
                    OutlinedTextField(
                        value = strings.admitStatusLabel(state.admitCardStatus),
                        onValueChange = {},
                        readOnly = true,
                        label = { Text(strings.admitStatus) },
                        trailingIcon = {
                            ExposedDropdownMenuDefaults.TrailingIcon(expanded = admitMenuExpanded)
                        },
                        modifier = Modifier
                            .menuAnchor(MenuAnchorType.PrimaryNotEditable)
                            .fillMaxWidth()
                    )
                    ExposedDropdownMenu(
                        expanded = admitMenuExpanded,
                        onDismissRequest = { admitMenuExpanded = false }
                    ) {
                        AdmitCardStatus.entries.forEach { st ->
                            DropdownMenuItem(
                                text = { Text(strings.admitStatusLabel(st)) },
                                onClick = {
                                    viewModel.update { it.copy(admitCardStatus = st) }
                                    admitMenuExpanded = false
                                }
                            )
                        }
                    }
                }

                DatePickerField(
                    label = strings.admitAvailableDate,
                    valueIso = state.admitCardAvailableDate,
                    language = language,
                    errorText = state.admitAvailError,
                    onDateSelected = { d ->
                        viewModel.update { it.copy(admitCardAvailableDate = d, admitAvailError = null) }
                    }
                )

                DatePickerField(
                    label = strings.admitStartDate,
                    valueIso = state.admitCardStartDate,
                    language = language,
                    errorText = state.admitStartError,
                    onDateSelected = { d ->
                        viewModel.update { it.copy(admitCardStartDate = d, admitStartError = null) }
                    }
                )

                DatePickerField(
                    label = strings.admitDeadline,
                    valueIso = state.admitCardDeadline,
                    language = language,
                    onDateSelected = { d ->
                        viewModel.update {
                            it.copy(
                                admitCardDeadline = d,
                                admitStartError = null,
                                admitAvailError = null
                            )
                        }
                    }
                )

                OutlinedTextField(
                    value = state.admitCardUrl,
                    onValueChange = { v -> viewModel.update { it.copy(admitCardUrl = v) } },
                    label = { Text(strings.admitDownloadUrl) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                Text(
                    text = strings.admitAttachment,
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                if (state.admitCardAttachmentUri.isNotBlank()) {
                    AttachmentPreviewCard(
                        title = strings.admitAttachment,
                        uriString = state.admitCardAttachmentUri,
                        fileName = state.admitCardAttachmentName,
                        mimeType = state.admitCardAttachmentMime,
                        onOpen = {
                            AttachmentStorage.openAttachment(
                                context,
                                state.admitCardAttachmentUri,
                                state.admitCardAttachmentMime
                            )
                        },
                        onRemove = {
                            viewModel.update {
                                it.copy(
                                    admitCardAttachmentUri = "",
                                    admitCardAttachmentName = "",
                                    admitCardAttachmentMime = ""
                                )
                            }
                        }
                    )
                } else {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(
                            onClick = {
                                pickingTarget = "ADMIT"
                                documentPickerLauncher.launch(arrayOf("application/pdf", "image/*"))
                            },
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Filled.AttachFile, contentDescription = null)
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(strings.pickDocument)
                        }
                        OutlinedButton(
                            onClick = {
                                pickingTarget = "ADMIT"
                                imagePickerLauncher.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                )
                            },
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Filled.Image, contentDescription = null)
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(strings.pickImage)
                        }
                    }
                }
            }

            Button(
                onClick = { viewModel.save(strings, onSaved) },
                enabled = !state.isSaving,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("button_save_circular")
            ) {
                Text(
                    text = if (isEditMode) strings.updateCircular else strings.saveCircular,
                    fontWeight = FontWeight.SemiBold
                )
            }

            Spacer(modifier = Modifier.height(24.dp))
        }
    }
}

@Composable
private fun FormSectionCard(
    title: String,
    content: @Composable () -> Unit
) {
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
        shape = RoundedCornerShape(18.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.padding(16.dp)
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary
            )
            content()
        }
    }
}
