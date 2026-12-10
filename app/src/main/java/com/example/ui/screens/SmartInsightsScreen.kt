package com.example.ui.screens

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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.outlined.AutoGraph
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Lightbulb
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.domain.CurrencyFormatter
import com.example.ui.components.ElevatedSurfaceCard
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.HeroGradientCard
import com.example.ui.components.SectionHeader
import com.example.ui.components.attendanceTierColor
import com.example.ui.theme.LocalSmartColors
import com.example.ui.viewmodel.AppUiState
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SmartInsightsScreen(
    state: AppUiState,
    onBack: () -> Unit
) {
    val report = state.insightsReport
    val smart = LocalSmartColors.current

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Smart Insights") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background
                )
            )
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentAlignment = Alignment.TopCenter
        ) {
            LazyColumn(
                modifier = Modifier
                    .widthIn(max = 720.dp)
                    .fillMaxSize(),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                item {
                    HeroGradientCard {
                        Text(
                            text = "Weekly Performance Report",
                            style = MaterialTheme.typography.headlineMedium,
                            color = smart.onHero
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "Every metric below is calculated strictly from your stored records — never estimated or simulated.",
                            style = MaterialTheme.typography.bodySmall,
                            color = smart.onHeroMuted
                        )
                    }
                }

                if (!report.hasAnyData) {
                    item {
                        EmptyStateCard(
                            icon = Icons.Outlined.AutoGraph,
                            title = "Not enough data for insights yet",
                            subtitle = "Add your expenses, mark attendance, check off routine tasks, or log study sessions to unlock personalized data-driven analytics."
                        )
                    }
                } else {
                    item {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            ElevatedSurfaceCard(modifier = Modifier.weight(1f)) {
                                Text(
                                    "Budget Usage",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(
                                    text = report.budgetUsagePercent?.let { "${it.toInt()}%" } ?: "No budget",
                                    style = MaterialTheme.typography.headlineLarge,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = CurrencyFormatter.format(report.monthlySpent, state.currency) + " spent",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }

                            ElevatedSurfaceCard(modifier = Modifier.weight(1f)) {
                                Text(
                                    "Attendance Health",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(
                                    text = if (report.attendanceSummary.total > 0) {
                                        "${String.format(Locale.US, "%.1f", report.attendanceSummary.percentage)}%"
                                    } else "No logs",
                                    style = MaterialTheme.typography.headlineLarge,
                                    color = attendanceTierColor(report.attendanceSummary.tier)
                                )
                                Text(
                                    text = "${report.atRiskSubjects.size} subject(s) below 75%",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }

                    item {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            ElevatedSurfaceCard(modifier = Modifier.weight(1f)) {
                                Text(
                                    "Top Spend Category",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(
                                    text = report.topExpenseCategory?.label ?: "None",
                                    style = MaterialTheme.typography.titleLarge,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = if (report.topExpenseCategory != null) {
                                        CurrencyFormatter.format(report.topExpenseCategoryAmount, state.currency)
                                    } else "No expenses this month",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.secondary
                                )
                            }

                            ElevatedSurfaceCard(modifier = Modifier.weight(1f)) {
                                Text(
                                    "Study Consistency",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(
                                    text = "${String.format(Locale.US, "%.1f", report.weeklyStudyHours)} hrs",
                                    style = MaterialTheme.typography.headlineLarge,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = "${report.studyDaysActiveLast7}/7 active days",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }

                    item {
                        ElevatedSurfaceCard {
                            Text(
                                "Daily & Weekly Productivity",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column {
                                    Text("Today's Completion", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    Text(
                                        report.todayRoutinePercent?.let { "${it.toInt()}%" } ?: "No tasks",
                                        style = MaterialTheme.typography.titleLarge,
                                        color = MaterialTheme.colorScheme.secondary
                                    )
                                }
                                Column(horizontalAlignment = Alignment.End) {
                                    Text("7-Day Routine Average", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    Text(
                                        report.weeklyRoutineAveragePercent?.let { "${it.toInt()}%" } ?: "No history",
                                        style = MaterialTheme.typography.titleLarge,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                }
                            }
                        }
                    }

                    item { SectionHeader("Personalized Suggestions") }

                    if (report.suggestions.isEmpty()) {
                        item {
                            ElevatedSurfaceCard {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Outlined.Lightbulb, contentDescription = null, tint = MaterialTheme.colorScheme.secondary)
                                    Spacer(modifier = Modifier.width(10.dp))
                                    Text(
                                        "Keep logging your daily routine, expenses, and classes to receive tailored suggestions.",
                                        style = MaterialTheme.typography.bodyMedium
                                    )
                                }
                            }
                        }
                    } else {
                        items(report.suggestions) { suggestion ->
                            ElevatedSurfaceCard {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.Top
                                ) {
                                    Surface(
                                        shape = RoundedCornerShape(10.dp),
                                        color = if (suggestion.isWarning) smart.warningContainer else smart.safeContainer,
                                        modifier = Modifier.size(38.dp)
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Icon(
                                                imageVector = if (suggestion.isWarning) Icons.Outlined.WarningAmber else Icons.Outlined.CheckCircle,
                                                contentDescription = suggestion.category,
                                                tint = if (suggestion.isWarning) smart.warning else smart.safe,
                                                modifier = Modifier.size(20.dp)
                                            )
                                        }
                                    }
                                    Spacer(modifier = Modifier.width(12.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = suggestion.category.uppercase(),
                                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                            color = MaterialTheme.colorScheme.secondary
                                        )
                                        Text(
                                            text = suggestion.title,
                                            style = MaterialTheme.typography.titleMedium,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                        Spacer(modifier = Modifier.height(2.dp))
                                        Text(
                                            text = suggestion.detail,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                item { Spacer(modifier = Modifier.height(16.dp)) }
            }
        }
    }
}
