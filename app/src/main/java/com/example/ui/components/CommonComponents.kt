package com.example.ui.components

import android.net.Uri
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccessTime
import androidx.compose.material.icons.filled.AttachFile
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.OpenInNew
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.core.i18n.LocalAppStrings
import com.example.core.model.AppLanguage
import com.example.core.model.JobCategory
import com.example.core.model.UrgencyLevel
import com.example.core.util.DateUtils
import com.example.ui.theme.LocalSemanticColors

@Composable
fun urgencyColors(level: UrgencyLevel): Pair<Color, Color> {
    val sem = LocalSemanticColors.current
    return when (level) {
        UrgencyLevel.COMPLETED -> sem.completed to sem.completedContainer
        UrgencyLevel.UPCOMING -> sem.upcoming to sem.upcomingContainer
        UrgencyLevel.DUE_SOON -> sem.dueSoon to sem.dueSoonContainer
        UrgencyLevel.OVERDUE -> sem.overdue to sem.overdueContainer
    }
}

@Composable
fun UrgencyBadge(
    level: UrgencyLevel,
    label: String,
    modifier: Modifier = Modifier
) {
    val (fg, bg) = urgencyColors(level)
    Surface(
        color = bg,
        shape = RoundedCornerShape(999.dp),
        modifier = modifier
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(7.dp)
                    .clip(CircleShape)
                    .background(fg)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = fg,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
fun CategoryBadge(
    category: JobCategory,
    modifier: Modifier = Modifier
) {
    val strings = LocalAppStrings.current
    val (fg, bg) = when (category) {
        JobCategory.GOVERNMENT -> MaterialTheme.colorScheme.primary to MaterialTheme.colorScheme.primaryContainer
        JobCategory.BANK -> MaterialTheme.colorScheme.secondary to MaterialTheme.colorScheme.secondaryContainer
        JobCategory.PRIVATE -> MaterialTheme.colorScheme.tertiary to MaterialTheme.colorScheme.tertiaryContainer
        JobCategory.OTHER -> MaterialTheme.colorScheme.onSurfaceVariant to MaterialTheme.colorScheme.surfaceVariant
    }
    Surface(
        color = bg,
        shape = RoundedCornerShape(8.dp),
        modifier = modifier
    ) {
        Text(
            text = strings.categoryLabel(category),
            style = MaterialTheme.typography.labelSmall,
            color = fg,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DatePickerField(
    label: String,
    valueIso: String,
    language: AppLanguage,
    onDateSelected: (String) -> Unit,
    modifier: Modifier = Modifier,
    allowClear: Boolean = true,
    errorText: String? = null,
    testTag: String = ""
) {
    val strings = LocalAppStrings.current
    var showDialog by remember { mutableStateOf(false) }

    val displayText = if (valueIso.isNotBlank()) {
        DateUtils.formatDisplayDate(valueIso, language)
    } else {
        ""
    }

    Box(modifier = modifier) {
        OutlinedTextField(
            value = displayText,
            onValueChange = {},
            readOnly = true,
            label = { Text(label) },
            placeholder = { Text(strings.selectDate) },
            isError = errorText != null,
            supportingText = if (errorText != null) {
                { Text(errorText) }
            } else null,
            trailingIcon = {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (allowClear && valueIso.isNotBlank()) {
                        IconButton(onClick = { onDateSelected("") }) {
                            Icon(
                                imageVector = Icons.Filled.Clear,
                                contentDescription = strings.clear
                            )
                        }
                    }
                    IconButton(onClick = { showDialog = true }) {
                        Icon(
                            imageVector = Icons.Filled.CalendarMonth,
                            contentDescription = strings.selectDate
                        )
                    }
                }
            },
            modifier = Modifier
                .fillMaxWidth()
                .then(if (testTag.isNotBlank()) Modifier.testTag(testTag) else Modifier)
        )
        Box(
            modifier = Modifier
                .matchParentSize()
                .padding(end = if (allowClear && valueIso.isNotBlank()) 96.dp else 48.dp)
                .clickable { showDialog = true }
        )
    }

    if (showDialog) {
        val initialMillis = DateUtils.toUtcMidnightMillis(valueIso)
            ?: DateUtils.toUtcMidnightMillis(DateUtils.todayIso())
        val pickerState = rememberDatePickerState(initialSelectedDateMillis = initialMillis)
        DatePickerDialog(
            onDismissRequest = { showDialog = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        pickerState.selectedDateMillis?.let { millis ->
                            onDateSelected(DateUtils.utcPickerMillisToIso(millis))
                        }
                        showDialog = false
                    }
                ) {
                    Text(strings.ok)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDialog = false }) {
                    Text(strings.cancel)
                }
            }
        ) {
            DatePicker(state = pickerState)
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TimePickerField(
    label: String,
    valueTime24: String,
    language: AppLanguage,
    onTimeSelected: (String) -> Unit,
    modifier: Modifier = Modifier,
    allowClear: Boolean = false,
    errorText: String? = null,
    testTag: String = ""
) {
    val strings = LocalAppStrings.current
    var showDialog by remember { mutableStateOf(false) }

    val displayText = if (valueTime24.isNotBlank()) {
        DateUtils.formatDisplayTime(valueTime24, language)
    } else {
        ""
    }

    Box(modifier = modifier) {
        OutlinedTextField(
            value = displayText,
            onValueChange = {},
            readOnly = true,
            label = { Text(label) },
            placeholder = { Text(strings.selectTime) },
            isError = errorText != null,
            supportingText = if (errorText != null) {
                { Text(errorText) }
            } else null,
            trailingIcon = {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (allowClear && valueTime24.isNotBlank()) {
                        IconButton(onClick = { onTimeSelected("") }) {
                            Icon(
                                imageVector = Icons.Filled.Clear,
                                contentDescription = strings.clear
                            )
                        }
                    }
                    IconButton(onClick = { showDialog = true }) {
                        Icon(
                            imageVector = Icons.Filled.AccessTime,
                            contentDescription = strings.selectTime
                        )
                    }
                }
            },
            modifier = Modifier
                .fillMaxWidth()
                .then(if (testTag.isNotBlank()) Modifier.testTag(testTag) else Modifier)
        )
        Box(
            modifier = Modifier
                .matchParentSize()
                .padding(end = if (allowClear && valueTime24.isNotBlank()) 96.dp else 48.dp)
                .clickable { showDialog = true }
        )
    }

    if (showDialog) {
        val parsed = DateUtils.parseTime24(valueTime24) ?: (10 to 0)
        val timePickerState = rememberTimePickerState(
            initialHour = parsed.first,
            initialMinute = parsed.second,
            is24Hour = false
        )
        AlertDialog(
            onDismissRequest = { showDialog = false },
            title = { Text(strings.selectTime) },
            text = {
                Box(
                    modifier = Modifier.fillMaxWidth(),
                    contentAlignment = Alignment.Center
                ) {
                    TimePicker(state = timePickerState)
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        val formatted = String.format(
                            java.util.Locale.US,
                            "%02d:%02d",
                            timePickerState.hour,
                            timePickerState.minute
                        )
                        onTimeSelected(formatted)
                        showDialog = false
                    }
                ) {
                    Text(strings.ok)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDialog = false }) {
                    Text(strings.cancel)
                }
            }
        )
    }
}

@Composable
fun AttachmentPreviewCard(
    title: String,
    uriString: String,
    fileName: String,
    mimeType: String,
    onOpen: () -> Unit,
    onRemove: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val strings = LocalAppStrings.current
    val isImage = mimeType.startsWith("image/")

    Card(
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)
        ),
        shape = RoundedCornerShape(14.dp),
        modifier = modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(
                    imageVector = if (mimeType.contains("pdf")) Icons.Filled.Description else Icons.Filled.AttachFile,
                    contentDescription = title,
                    tint = MaterialTheme.colorScheme.primary
                )
                Spacer(modifier = Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = fileName.ifBlank { strings.viewAttachment },
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Medium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                IconButton(onClick = onOpen) {
                    Icon(
                        imageVector = Icons.Filled.OpenInNew,
                        contentDescription = strings.viewAttachment,
                        tint = MaterialTheme.colorScheme.primary
                    )
                }
                if (onRemove != null) {
                    IconButton(onClick = onRemove) {
                        Icon(
                            imageVector = Icons.Filled.Delete,
                            contentDescription = strings.removeAttachment,
                            tint = MaterialTheme.colorScheme.error
                        )
                    }
                }
            }
            if (isImage && uriString.isNotBlank()) {
                Spacer(modifier = Modifier.height(8.dp))
                AsyncImage(
                    model = Uri.parse(uriString),
                    contentDescription = fileName,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(140.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .clickable { onOpen() }
                )
            }
        }
    }
}

@Composable
fun EmptyStateIllustration(
    title: String,
    body: String,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
        modifier = modifier
            .fillMaxWidth()
            .padding(24.dp)
    ) {
        Image(
            painter = painterResource(id = R.drawable.img_empty_jobs),
            contentDescription = title,
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .size(width = 220.dp, height = 165.dp)
                .clip(RoundedCornerShape(20.dp))
        )
        Spacer(modifier = Modifier.height(16.dp))
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.SemiBold,
            textAlign = TextAlign.Center
        )
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = body,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center
        )
        if (actionLabel != null && onAction != null) {
            Spacer(modifier = Modifier.height(16.dp))
            Button(
                onClick = onAction,
                modifier = Modifier.testTag("empty_state_action_button")
            ) {
                Text(actionLabel)
            }
        }
    }
}
