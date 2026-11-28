package com.example.ui.screens.jobs

import androidx.activity.compose.BackHandler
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.core.i18n.LocalAppStrings
import com.example.core.model.AppLanguage
import com.example.core.model.ExamType
import com.example.ui.components.DatePickerField
import com.example.ui.components.TimePickerField

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun ExamFormScreen(
    viewModel: ExamFormViewModel,
    language: AppLanguage,
    isEditMode: Boolean,
    onNavigateBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val strings = LocalAppStrings.current

    BackHandler(onBack = onNavigateBack)

    Scaffold(
        modifier = modifier.fillMaxSize(),
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = if (isEditMode) strings.editExamTitle else strings.addExamTitle,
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
            verticalArrangement = Arrangement.spacedBy(14.dp),
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp)
        ) {
            Text(
                text = strings.examType,
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                ExamType.entries.forEach { type ->
                    FilterChip(
                        selected = state.examType == type,
                        onClick = { viewModel.update { it.copy(examType = type) } },
                        label = { Text(strings.examTypeLabel(type)) }
                    )
                }
            }

            DatePickerField(
                label = strings.examDate,
                valueIso = state.examDate,
                language = language,
                allowClear = false,
                errorText = state.dateError,
                onDateSelected = { d -> viewModel.update { it.copy(examDate = d, dateError = null) } },
                testTag = "input_exam_date"
            )

            TimePickerField(
                label = strings.examStartTime,
                valueTime24 = state.examStartTime,
                language = language,
                onTimeSelected = { t -> viewModel.update { it.copy(examStartTime = t, timeError = null) } },
                testTag = "input_exam_start_time"
            )

            TimePickerField(
                label = strings.examEndTimeOptional,
                valueTime24 = state.examEndTime,
                language = language,
                allowClear = true,
                errorText = state.timeError,
                onTimeSelected = { t -> viewModel.update { it.copy(examEndTime = t, timeError = null) } },
                testTag = "input_exam_end_time"
            )

            OutlinedTextField(
                value = state.examVenue,
                onValueChange = { v -> viewModel.update { it.copy(examVenue = v) } },
                label = { Text(strings.examVenue) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            OutlinedTextField(
                value = state.examNoticeUrl,
                onValueChange = { v -> viewModel.update { it.copy(examNoticeUrl = v) } },
                label = { Text(strings.examNoticeUrl) },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri),
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            OutlinedTextField(
                value = state.examInstructions,
                onValueChange = { v -> viewModel.update { it.copy(examInstructions = v) } },
                label = { Text(strings.examInstructions) },
                minLines = 3,
                maxLines = 5,
                modifier = Modifier.fillMaxWidth()
            )

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(strings.admitCardRequired, style = MaterialTheme.typography.bodyLarge)
                Switch(
                    checked = state.admitCardRequired,
                    onCheckedChange = { checked -> viewModel.update { it.copy(admitCardRequired = checked) } }
                )
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(strings.examCompletedToggle, style = MaterialTheme.typography.bodyLarge)
                Switch(
                    checked = state.isCompleted,
                    onCheckedChange = { checked -> viewModel.update { it.copy(isCompleted = checked) } }
                )
            }

            Spacer(modifier = Modifier.height(6.dp))

            Button(
                onClick = { viewModel.save(strings, onNavigateBack) },
                enabled = !state.isSaving,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("button_save_exam")
            ) {
                Text(strings.saveExam, fontWeight = FontWeight.SemiBold)
            }
        }
    }
}
