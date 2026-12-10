package com.example.ui.screens

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.TrendingUp
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material.icons.outlined.AutoGraph
import androidx.compose.material.icons.outlined.CalendarToday
import androidx.compose.material.icons.outlined.EventAvailable
import androidx.compose.material.icons.outlined.MenuBook
import androidx.compose.material.icons.outlined.RadioButtonUnchecked
import androidx.compose.material.icons.outlined.TaskAlt
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.AttendanceTier
import com.example.domain.CurrencyFormatter
import com.example.domain.DateTimeUtils
import com.example.ui.components.AnimatedCircularProgressRing
import com.example.ui.components.BarChartPoint
import com.example.ui.components.ElevatedSurfaceCard
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.HeroGradientCard
import com.example.ui.components.InteractiveBarChart
import com.example.ui.components.SectionHeader
import com.example.ui.components.attendanceTierColor
import com.example.ui.theme.LocalSmartColors
import com.example.ui.viewmodel.AppUiState
import java.util.Locale

@Composable
fun HomeDashboardScreen(
    state: AppUiState,
    onNavigateExpenses: () -> Unit,
    onNavigateAttendance: () -> Unit,
    onNavigateRoutine: () -> Unit,
    onNavigateStudyPlanner: () -> Unit,
    onNavigateInsights: () -> Unit,
    onToggleRoutineTask: (taskId: Long, completed: Boolean) -> Unit
) {
    val smart = LocalSmartColors.current
    val studentName = state.profile?.name?.ifBlank { "Student" } ?: "Student"
    val greeting = DateTimeUtils.greetingForHour()
    val todayLabel = DateTimeUtils.formatDisplayDate()
    val attendance = state.overallAttendance
    val todayTasks = state.todayRoutineItems
    val completedToday = todayTasks.count { it.isCompleted }
    val routineProgress by animateFloatAsState(
        targetValue = state.todayRoutineProgress,
        animationSpec = spring(),
        label = "routine_bar"
    )

    val budgetUsedRatio = if (state.monthlyBudget > 0.0) {
        (state.currentMonthSpent / state.monthlyBudget).toFloat().coerceIn(0f, 1f)
    } else 0f
    val budgetColor = when {
        state.monthlyBudget <= 0.0 -> MaterialTheme.colorScheme.secondary
        state.currentMonthSpent > state.monthlyBudget -> smart.danger
        budgetUsedRatio >= 0.8f -> smart.warning
        else -> smart.safe
    }

    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .widthIn(max = 720.dp)
                .fillMaxSize()
                .testTag("home_dashboard_list"),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                HeroGradientCard {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "$greeting,",
                                style = MaterialTheme.typography.titleMedium,
                                color = smart.onHeroMuted
                            )
                            Text(
                                text = studentName,
                                style = MaterialTheme.typography.displayMedium,
                                color = smart.onHero,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = Color.White.copy(alpha = 0.14f)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.CalendarToday,
                                    contentDescription = "Today's date",
                                    tint = smart.onHero,
                                    modifier = Modifier.size(14.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = todayLabel,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = smart.onHero
                                )
                            }
                        }
                    }

                    val subtitleParts = listOfNotNull(
                        state.profile?.course?.takeIf { it.isNotBlank() },
                        state.profile?.semester?.takeIf { it.isNotBlank() },
                        state.profile?.collegeName?.takeIf { it.isNotBlank() }
                    )
                    if (subtitleParts.isNotEmpty()) {
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = subtitleParts.joinToString(" • "),
                            style = MaterialTheme.typography.bodySmall,
                            color = smart.onHeroMuted,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Surface(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(14.dp))
                                .clickable(onClick = onNavigateStudyPlanner)
                                .testTag("quick_study_planner"),
                            color = Color.White.copy(alpha = 0.16f),
                            shape = RoundedCornerShape(14.dp)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.MenuBook,
                                    contentDescription = "Open Study Planner",
                                    tint = smart.onHero,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = "Study Planner",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = smart.onHero
                                )
                            }
                        }

                        Surface(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(14.dp))
                                .clickable(onClick = onNavigateInsights)
                                .testTag("quick_smart_insights"),
                            color = Color.White.copy(alpha = 0.16f),
                            shape = RoundedCornerShape(14.dp)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.AutoGraph,
                                    contentDescription = "Open Smart Insights",
                                    tint = smart.onHero,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = "Smart Insights",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = smart.onHero
                                )
                            }
                        }
                    }
                }
            }

            // KPI Row: Expenses & Attendance
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    ElevatedSurfaceCard(
                        modifier = Modifier
                            .weight(1f)
                            .testTag("dashboard_expense_card"),
                        onClick = onNavigateExpenses
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Surface(
                                shape = CircleShape,
                                color = MaterialTheme.colorScheme.primaryContainer,
                                modifier = Modifier.size(34.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Outlined.AccountBalanceWallet,
                                        contentDescription = "Monthly expenses",
                                        tint = MaterialTheme.colorScheme.secondary,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "This Month",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Spacer(modifier = Modifier.height(10.dp))
                        Text(
                            text = CurrencyFormatter.format(state.currentMonthSpent, state.currency),
                            style = MaterialTheme.typography.headlineMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        val remainingLabel = if (state.monthlyBudget > 0.0) {
                            if (state.remainingBudget >= 0) {
                                "Left: ${CurrencyFormatter.format(state.remainingBudget, state.currency)}"
                            } else {
                                "Over by ${CurrencyFormatter.format(-state.remainingBudget, state.currency)}"
                            }
                        } else {
                            "No budget set"
                        }
                        Text(
                            text = remainingLabel,
                            style = MaterialTheme.typography.bodySmall,
                            color = budgetColor,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        LinearProgressIndicator(
                            progress = { budgetUsedRatio },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(7.dp)
                                .clip(RoundedCornerShape(50)),
                            color = budgetColor,
                            trackColor = MaterialTheme.colorScheme.surfaceVariant,
                            strokeCap = StrokeCap.Round
                        )
                    }

                    ElevatedSurfaceCard(
                        modifier = Modifier
                            .weight(1f)
                            .testTag("dashboard_attendance_card"),
                        onClick = onNavigateAttendance
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Surface(
                                shape = CircleShape,
                                color = MaterialTheme.colorScheme.primaryContainer,
                                modifier = Modifier.size(34.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Outlined.EventAvailable,
                                        contentDescription = "Attendance",
                                        tint = MaterialTheme.colorScheme.secondary,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "Attendance",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            AnimatedCircularProgressRing(
                                progress = if (attendance.total > 0) (attendance.percentage / 100.0).toFloat() else 0f,
                                color = attendanceTierColor(attendance.tier),
                                size = 62.dp,
                                strokeWidth = 6.dp,
                                centerLabel = if (attendance.total > 0) {
                                    "${attendance.percentage.toInt()}%"
                                } else "--"
                            )
                            Column(horizontalAlignment = Alignment.End) {
                                Text(
                                    text = "${attendance.attended} Present",
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                    color = smart.safe
                                )
                                Text(
                                    text = "${attendance.missed} Missed",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = smart.danger
                                )
                                Text(
                                    text = "${attendance.total} Total",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }

            // Today's Routine Progress
            item {
                ElevatedSurfaceCard(onClick = onNavigateRoutine) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Outlined.TaskAlt,
                                contentDescription = "Routine progress",
                                tint = MaterialTheme.colorScheme.secondary,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "Today's Routine Progress",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                        Text(
                            text = if (todayTasks.isNotEmpty()) {
                                "${(state.todayRoutineProgress * 100).toInt()}%"
                            } else "0%",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.secondary
                        )
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    LinearProgressIndicator(
                        progress = { routineProgress },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(9.dp)
                            .clip(RoundedCornerShape(50)),
                        color = MaterialTheme.colorScheme.secondary,
                        trackColor = MaterialTheme.colorScheme.surfaceVariant,
                        strokeCap = StrokeCap.Round
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = if (todayTasks.isEmpty()) {
                            "No activities scheduled for today yet"
                        } else {
                            "$completedToday of ${todayTasks.size} planned tasks completed today"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            // Today's Planned Tasks Quick Checklist
            item {
                SectionHeader(
                    title = "Today's Planned Tasks",
                    actionLabel = "Full Schedule",
                    onActionClick = onNavigateRoutine
                )
            }

            item {
                if (todayTasks.isEmpty()) {
                    EmptyStateCard(
                        icon = Icons.Outlined.TaskAlt,
                        title = "No routine tasks yet",
                        subtitle = "Create your daily schedule or load the starter routine in the Routine tab.",
                        actionLabel = "Open Routine Planner",
                        onActionClick = onNavigateRoutine
                    )
                } else {
                    ElevatedSurfaceCard {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            todayTasks.take(5).forEach { item ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(12.dp))
                                        .clickable {
                                            onToggleRoutineTask(item.task.id, !item.isCompleted)
                                        }
                                        .padding(vertical = 6.dp, horizontal = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        imageVector = if (item.isCompleted) Icons.Filled.CheckCircle
                                        else Icons.Outlined.RadioButtonUnchecked,
                                        contentDescription = if (item.isCompleted) "Completed" else "Mark completed",
                                        tint = if (item.isCompleted) smart.safe
                                        else MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(22.dp)
                                    )
                                    Spacer(modifier = Modifier.width(12.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = item.task.title,
                                            style = MaterialTheme.typography.titleSmall.copy(
                                                textDecoration = if (item.isCompleted) TextDecoration.LineThrough
                                                else TextDecoration.None
                                            ),
                                            color = if (item.isCompleted) MaterialTheme.colorScheme.onSurfaceVariant
                                            else MaterialTheme.colorScheme.onSurface
                                        )
                                        Text(
                                            text = "${DateTimeUtils.formatMinuteOfDay(item.task.startMinute)} – ${DateTimeUtils.formatMinuteOfDay(item.task.endMinute)}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                            if (todayTasks.size > 5) {
                                Text(
                                    text = "+${todayTasks.size - 5} more in Routine Planner",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.secondary,
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(8.dp))
                                        .clickable(onClick = onNavigateRoutine)
                                        .padding(vertical = 4.dp)
                                )
                            }
                        }
                    }
                }
            }

            // Weekly Productivity Summary Chart
            item {
                SectionHeader(
                    title = "Weekly Productivity",
                    actionLabel = "Insights",
                    onActionClick = onNavigateInsights
                )
            }

            item {
                val weekly = state.weeklyProductivity
                val hasProductivityData = weekly.any { it.routinePercent > 0f || it.studyHours > 0f }
                ElevatedSurfaceCard {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Outlined.TrendingUp,
                                contentDescription = "Weekly trend",
                                tint = MaterialTheme.colorScheme.secondary,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "7-Day Routine & Study Score",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    if (!hasProductivityData) {
                        Text(
                            text = "Complete daily routine tasks or log study sessions to see your real 7-day productivity chart here.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    } else {
                        val points = weekly.map { day ->
                            BarChartPoint(
                                label = day.dayLabel,
                                value = day.routinePercent.coerceAtLeast(if (day.studyHours > 0f) 15f else 0f),
                                detailText = "${day.routinePercent.toInt()}% routine • ${String.format(Locale.US, "%.1f", day.studyHours)}h study"
                            )
                        }
                        InteractiveBarChart(
                            points = points,
                            barColor = MaterialTheme.colorScheme.secondary,
                            highlightColor = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }

            item { Spacer(modifier = Modifier.height(12.dp)) }
        }
    }
}
