package com.example.ui.screens.dashboard

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Assignment
import androidx.compose.material.icons.filled.Badge
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.EventAvailable
import androidx.compose.material.icons.filled.PendingActions
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material.icons.filled.WorkOutline
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.core.i18n.LocalAppStrings
import com.example.core.model.AppLanguage
import com.example.core.model.ReminderEventType
import com.example.core.model.UrgencyLevel
import com.example.core.util.DateUtils
import com.example.ui.components.CategoryBadge
import com.example.ui.components.EmptyStateIllustration
import com.example.ui.components.UrgencyBadge
import com.example.ui.components.urgencyColors
import com.example.ui.theme.LocalSemanticColors
import kotlin.math.abs

@Composable
fun DashboardScreen(
    viewModel: DashboardViewModel,
    language: AppLanguage,
    onAddCircular: () -> Unit,
    onOpenJobDetail: (Long) -> Unit,
    onOpenAllJobs: () -> Unit,
    modifier: Modifier = Modifier
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val strings = LocalAppStrings.current
    val sem = LocalSemanticColors.current

    Scaffold(
        modifier = modifier.fillMaxSize(),
        floatingActionButton = {
            FloatingActionButton(
                onClick = onAddCircular,
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
                modifier = Modifier.testTag("fab_add_circular_home")
            ) {
                Icon(Icons.Filled.Add, contentDescription = strings.addCircular)
            }
        }
    ) { innerPadding ->
        LazyColumn(
            contentPadding = PaddingValues(
                start = 16.dp,
                end = 16.dp,
                top = innerPadding.calculateTopPadding() + 12.dp,
                bottom = innerPadding.calculateBottomPadding() + 88.dp
            ),
            verticalArrangement = Arrangement.spacedBy(14.dp),
            modifier = Modifier.fillMaxSize()
        ) {
            item {
                DashboardHeroHeader(
                    title = strings.dashboardTitle,
                    subtitle = strings.dashboardSubtitle,
                    totalCount = uiState.totalApplications,
                    language = language,
                    onClickTotal = onOpenAllJobs
                )
            }

            item {
                val metrics = listOf(
                    KpiMetric(
                        label = strings.totalApplications,
                        count = uiState.totalApplications,
                        icon = Icons.Filled.WorkOutline,
                        accent = MaterialTheme.colorScheme.primary,
                        container = MaterialTheme.colorScheme.primaryContainer
                    ),
                    KpiMetric(
                        label = strings.inProgress,
                        count = uiState.inProgress,
                        icon = Icons.Filled.PendingActions,
                        accent = MaterialTheme.colorScheme.secondary,
                        container = MaterialTheme.colorScheme.secondaryContainer
                    ),
                    KpiMetric(
                        label = strings.upcomingAppDeadlines,
                        count = uiState.upcomingAppDeadlines,
                        icon = Icons.Filled.Assignment,
                        accent = sem.upcoming,
                        container = sem.upcomingContainer
                    ),
                    KpiMetric(
                        label = strings.upcomingAdmitDeadlines,
                        count = uiState.upcomingAdmitDeadlines,
                        icon = Icons.Filled.Badge,
                        accent = sem.dueSoon,
                        container = sem.dueSoonContainer
                    ),
                    KpiMetric(
                        label = strings.upcomingExams,
                        count = uiState.upcomingExams,
                        icon = Icons.Filled.School,
                        accent = sem.upcoming,
                        container = sem.upcomingContainer
                    ),
                    KpiMetric(
                        label = strings.completedExams,
                        count = uiState.completedExams,
                        icon = Icons.Filled.CheckCircle,
                        accent = sem.completed,
                        container = sem.completedContainer
                    ),
                    KpiMetric(
                        label = strings.overdueTasks,
                        count = uiState.overdueTasks,
                        icon = Icons.Filled.Warning,
                        accent = sem.overdue,
                        container = sem.overdueContainer
                    )
                )

                BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                    val columns = if (maxWidth >= 600.dp) 4 else 2
                    val rows = metrics.chunked(columns)
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        rows.forEach { rowItems ->
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                rowItems.forEach { metric ->
                                    KpiStatCard(
                                        metric = metric,
                                        language = language,
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                                repeat(columns - rowItems.size) {
                                    Spacer(modifier = Modifier.weight(1f))
                                }
                            }
                        }
                    }
                }
            }

            item {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 6.dp)
                ) {
                    Text(
                        text = strings.upcomingDeadlinesSection,
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )
                    UrgencyLegendRow()
                }
            }

            if (uiState.isEmpty) {
                item {
                    EmptyStateIllustration(
                        title = strings.noJobsYetTitle,
                        body = strings.noJobsYetBody,
                        actionLabel = strings.addFirstCircularCta,
                        onAction = onAddCircular
                    )
                }
            } else if (uiState.upcomingDeadlines.isEmpty()) {
                item {
                    Card(
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.surface
                        ),
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(16.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.EventAvailable,
                                contentDescription = null,
                                tint = sem.completed
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                            Text(
                                text = strings.noUpcomingDeadlines,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            } else {
                items(
                    items = uiState.upcomingDeadlines,
                    key = { it.uniqueKey }
                ) { item ->
                    DeadlineTimelineCard(
                        item = item,
                        language = language,
                        onClick = { onOpenJobDetail(item.jobId) }
                    )
                }
            }
        }
    }
}

private data class KpiMetric(
    val label: String,
    val count: Int,
    val icon: ImageVector,
    val accent: Color,
    val container: Color
)

@Composable
private fun DashboardHeroHeader(
    title: String,
    subtitle: String,
    totalCount: Int,
    language: AppLanguage,
    onClickTotal: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(22.dp))
            .clickable { onClickTotal() }
    ) {
        Image(
            painter = painterResource(id = R.drawable.img_dashboard_banner),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .matchParentSize()
        )
        Box(
            modifier = Modifier
                .matchParentSize()
                .background(
                    Brush.linearGradient(
                        listOf(
                            Color(0xD9073B2C),
                            Color(0xB30D5C46)
                        )
                    )
                )
        )
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(20.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.headlineMedium,
                        color = Color.White,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodyMedium,
                        color = Color.White.copy(alpha = 0.88f)
                    )
                }
                Spacer(modifier = Modifier.width(12.dp))
                Surface(
                    color = Color.White.copy(alpha = 0.18f),
                    shape = RoundedCornerShape(16.dp)
                ) {
                    Text(
                        text = DateUtils.formatNumber(totalCount, language),
                        style = MaterialTheme.typography.headlineMedium,
                        color = Color.White,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun KpiStatCard(
    metric: KpiMetric,
    language: AppLanguage,
    modifier: Modifier = Modifier
) {
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
        shape = RoundedCornerShape(16.dp),
        modifier = modifier
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(14.dp)
        ) {
            Surface(
                color = metric.container,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.size(40.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = metric.icon,
                        contentDescription = metric.label,
                        tint = metric.accent,
                        modifier = Modifier.size(22.dp)
                    )
                }
            }
            Spacer(modifier = Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = DateUtils.formatNumber(metric.count, language),
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = metric.label,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun UrgencyLegendRow() {
    val sem = LocalSemanticColors.current
    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
        LegendDot(sem.completed)
        LegendDot(sem.upcoming)
        LegendDot(sem.dueSoon)
        LegendDot(sem.overdue)
    }
}

@Composable
private fun LegendDot(color: Color) {
    Box(
        modifier = Modifier
            .size(9.dp)
            .clip(RoundedCornerShape(50))
            .background(color)
    )
}

@Composable
private fun DeadlineTimelineCard(
    item: DashboardDeadlineItem,
    language: AppLanguage,
    onClick: () -> Unit
) {
    val strings = LocalAppStrings.current
    val (accent, _) = urgencyColors(item.urgency)

    val eventLabel = when (item.eventType) {
        ReminderEventType.APPLICATION_DEADLINE -> strings.eventTypeAppDeadline
        ReminderEventType.ADMIT_CARD_DEADLINE -> strings.eventTypeAdmitDeadline
        ReminderEventType.EXAM_DATE -> {
            val typeStr = item.examType?.let { strings.examTypeLabel(it) } ?: ""
            if (typeStr.isNotBlank()) "${strings.eventTypeExamDate}: $typeStr" else strings.eventTypeExamDate
        }
    }

    val urgencyText = when (item.urgency) {
        UrgencyLevel.COMPLETED -> strings.urgencyCompleted
        UrgencyLevel.OVERDUE -> strings.daysOverdue(abs(item.daysDiff))
        UrgencyLevel.DUE_SOON, UrgencyLevel.UPCOMING -> strings.daysLeft(item.daysDiff)
    }

    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
        shape = RoundedCornerShape(16.dp),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("deadline_card_${item.uniqueKey}")
            .clickable { onClick() }
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .width(5.dp)
                    .height(54.dp)
                    .clip(RoundedCornerShape(4.dp))
                    .background(accent)
            )
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    CategoryBadge(category = item.category)
                    Text(
                        text = eventLabel,
                        style = MaterialTheme.typography.labelMedium,
                        color = accent,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = item.organizationName,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = item.positionTitle,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Spacer(modifier = Modifier.width(8.dp))
            Column(horizontalAlignment = Alignment.End) {
                UrgencyBadge(level = item.urgency, label = urgencyText)
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = DateUtils.formatDisplayDate(item.dateIso, language),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                if (item.subtitleExtra.isNotBlank()) {
                    Text(
                        text = DateUtils.formatDisplayTime(item.subtitleExtra, language),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}
