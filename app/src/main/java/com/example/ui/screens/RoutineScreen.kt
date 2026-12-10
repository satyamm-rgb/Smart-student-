package com.example.ui.screens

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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.PlaylistAddCheck
import androidx.compose.material.icons.outlined.RadioButtonUnchecked
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import com.example.data.local.RoutineTaskEntity
import com.example.data.model.TaskPriority
import com.example.domain.DateTimeUtils
import com.example.ui.components.AnimatedCircularProgressRing
import com.example.ui.components.ElevatedSurfaceCard
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.HeroGradientCard
import com.example.ui.components.priorityColor
import com.example.ui.theme.LocalSmartColors
import com.example.ui.viewmodel.AppUiState
import java.util.Calendar

@Composable
fun RoutineScreen(
    state: AppUiState,
    selectedDateIso: String,
    onSelectDate: (String) -> Unit,
    onSaveTask: (RoutineTaskEntity) -> Unit,
    onDeleteTask: (RoutineTaskEntity) -> Unit,
    onToggleCompletion: (Long, String, Boolean) -> Unit,
    onLoadStarterRoutine: () -> Unit
) {
    var viewMode by remember { mutableIntStateOf(0) } // 0 = Today, 1 = Weekly
    var editingTask by remember { mutableStateOf<RoutineTaskEntity?>(null) }
    var showAddDialog by remember { mutableStateOf(false) }

    val activeDate = if (viewMode == 0) DateTimeUtils.todayIso() else selectedDateIso
    val itemsForDate = state.routineItemsForDate(activeDate)
    val completedCount = itemsForDate.count { it.isCompleted }
    val progress = if (itemsForDate.isEmpty()) 0f else completedCount.toFloat() / itemsForDate.size.toFloat()
    val smart = LocalSmartColors.current

    val currentWeekDays = remember {
        val cal = Calendar.getInstance().apply {
            firstDayOfWeek = Calendar.MONDAY
            set(Calendar.DAY_OF_WEEK, Calendar.MONDAY)
        }
        (0..6).map { offset ->
            val copy = (cal.clone() as Calendar).apply { add(Calendar.DAY_OF_YEAR, offset) }
            val iso = DateTimeUtils.millisToIso(copy.timeInMillis)
            val label = DateTimeUtils.dayOfWeekShortLabel(iso)
            val dayNum = copy.get(Calendar.DAY_OF_MONTH).toString()
            Triple(iso, label, dayNum)
        }
    }

    Scaffold(
        floatingActionButton = {
            FloatingActionButton(
                onClick = {
                    editingTask = null
                    showAddDialog = true
                },
                containerColor = MaterialTheme.colorScheme.secondary,
                contentColor = Color.White,
                modifier = Modifier.testTag("add_routine_fab")
            ) {
                Icon(Icons.Filled.Add, contentDescription = "Add routine task")
            }
        },
        containerColor = Color.Transparent
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(bottom = innerPadding.calculateBottomPadding()),
            contentAlignment = Alignment.TopCenter
        ) {
            LazyColumn(
                modifier = Modifier
                    .widthIn(max = 720.dp)
                    .fillMaxSize(),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                item {
                    HeroGradientCard {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = if (viewMode == 0) "Daily Routine" else "Weekly Planner",
                                    style = MaterialTheme.typography.headlineLarge,
                                    color = smart.onHero
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = DateTimeUtils.formatShortDate(activeDate) +
                                        " • $completedCount/${itemsForDate.size} completed",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = smart.onHeroMuted
                                )
                            }
                            AnimatedCircularProgressRing(
                                progress = progress,
                                color = Color.White,
                                trackColor = Color.White.copy(alpha = 0.22f),
                                size = 68.dp,
                                strokeWidth = 7.dp,
                                centerLabel = "${(progress * 100).toInt()}%"
                            )
                        }
                    }
                }

                item {
                    SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                        SegmentedButton(
                            selected = viewMode == 0,
                            onClick = {
                                viewMode = 0
                                onSelectDate(DateTimeUtils.todayIso())
                            },
                            shape = SegmentedButtonDefaults.itemShape(0, 2),
                            modifier = Modifier.testTag("routine_today_tab")
                        ) {
                            Text("Today's Timeline")
                        }
                        SegmentedButton(
                            selected = viewMode == 1,
                            onClick = { viewMode = 1 },
                            shape = SegmentedButtonDefaults.itemShape(1, 2),
                            modifier = Modifier.testTag("routine_weekly_tab")
                        ) {
                            Text("Weekly Planner")
                        }
                    }
                }

                if (viewMode == 1) {
                    item {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            currentWeekDays.forEach { (iso, dayLabel, dayNum) ->
                                val isSelected = iso == activeDate
                                Surface(
                                    modifier = Modifier
                                        .weight(1f)
                                        .clip(RoundedCornerShape(14.dp))
                                        .clickable { onSelectDate(iso) },
                                    color = if (isSelected) MaterialTheme.colorScheme.secondary
                                    else MaterialTheme.colorScheme.surface,
                                    shape = RoundedCornerShape(14.dp),
                                    tonalElevation = if (isSelected) 2.dp else 0.dp
                                ) {
                                    Column(
                                        modifier = Modifier.padding(vertical = 10.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally
                                    ) {
                                        Text(
                                            text = dayLabel,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = if (isSelected) Color.White
                                            else MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        Spacer(modifier = Modifier.height(2.dp))
                                        Text(
                                            text = dayNum,
                                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                            color = if (isSelected) Color.White
                                            else MaterialTheme.colorScheme.onSurface
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                if (itemsForDate.isEmpty()) {
                    item {
                        EmptyStateCard(
                            icon = Icons.Outlined.PlaylistAddCheck,
                            title = "No routine activities scheduled",
                            subtitle = "Add your daily blocks or load the 8 starter student routine blocks (Wake Up to Sleep).",
                            actionLabel = if (state.routineTasks.isEmpty()) "Load Starter Routine" else "Add Activity",
                            onActionClick = {
                                if (state.routineTasks.isEmpty()) {
                                    onLoadStarterRoutine()
                                } else {
                                    editingTask = null
                                    showAddDialog = true
                                }
                            }
                        )
                    }
                } else {
                    items(itemsForDate, key = { it.task.id }) { item ->
                        val priority = TaskPriority.fromName(item.task.priority)
                        val pColor = priorityColor(priority)
                        ElevatedSurfaceCard(
                            onClick = { onToggleCompletion(item.task.id, activeDate, !item.isCompleted) }
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.Top
                            ) {
                                IconButton(
                                    onClick = {
                                        onToggleCompletion(item.task.id, activeDate, !item.isCompleted)
                                    },
                                    modifier = Modifier.size(44.dp)
                                ) {
                                    Icon(
                                        imageVector = if (item.isCompleted) Icons.Filled.CheckCircle
                                        else Icons.Outlined.RadioButtonUnchecked,
                                        contentDescription = "Toggle task completion",
                                        tint = if (item.isCompleted) smart.safe
                                        else MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Column(
                                    modifier = Modifier
                                        .weight(1f)
                                        .padding(top = 4.dp)
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Text(
                                            text = item.task.title,
                                            style = MaterialTheme.typography.titleMedium.copy(
                                                textDecoration = if (item.isCompleted) TextDecoration.LineThrough
                                                else TextDecoration.None
                                            ),
                                            color = if (item.isCompleted) MaterialTheme.colorScheme.onSurfaceVariant
                                            else MaterialTheme.colorScheme.onSurface
                                        )
                                        Surface(
                                            color = pColor.copy(alpha = 0.14f),
                                            shape = RoundedCornerShape(6.dp)
                                        ) {
                                            Text(
                                                text = priority.label,
                                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                                color = pColor,
                                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                            )
                                        }
                                    }
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(
                                            imageVector = Icons.Outlined.Schedule,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.secondary,
                                            modifier = Modifier.size(14.dp)
                                        )
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text(
                                            text = "${DateTimeUtils.formatMinuteOfDay(item.task.startMinute)} – ${DateTimeUtils.formatMinuteOfDay(item.task.endMinute)}",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = MaterialTheme.colorScheme.secondary
                                        )
                                    }
                                    if (item.task.description.isNotBlank()) {
                                        Spacer(modifier = Modifier.height(4.dp))
                                        Text(
                                            text = item.task.description,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                                Column {
                                    IconButton(
                                        onClick = {
                                            editingTask = item.task
                                            showAddDialog = true
                                        }
                                    ) {
                                        Icon(
                                            imageVector = Icons.Outlined.Edit,
                                            contentDescription = "Edit task",
                                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }
                                    IconButton(onClick = { onDeleteTask(item.task) }) {
                                        Icon(
                                            imageVector = Icons.Outlined.DeleteOutline,
                                            contentDescription = "Delete task",
                                            tint = smart.danger,
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                item { Spacer(modifier = Modifier.height(76.dp)) }
            }
        }
    }

    if (showAddDialog) {
        RoutineTaskDialog(
            initial = editingTask,
            onDismiss = { showAddDialog = false },
            onSave = { task ->
                onSaveTask(task)
                showAddDialog = false
            }
        )
    }
}

@Composable
private fun RoutineTaskDialog(
    initial: RoutineTaskEntity?,
    onDismiss: () -> Unit,
    onSave: (RoutineTaskEntity) -> Unit
) {
    var title by remember { mutableStateOf(initial?.title ?: "") }
    var description by remember { mutableStateOf(initial?.description ?: "") }
    var startHour by remember { mutableIntStateOf((initial?.startMinute ?: 540) / 60) }
    var startMin by remember { mutableIntStateOf((initial?.startMinute ?: 540) % 60) }
    var endHour by remember { mutableIntStateOf((initial?.endMinute ?: 600) / 60) }
    var endMin by remember { mutableIntStateOf((initial?.endMinute ?: 600) % 60) }
    var priority by remember {
        mutableStateOf(TaskPriority.fromName(initial?.priority ?: TaskPriority.MEDIUM.name))
    }
    var daysMask by remember { mutableIntStateOf(initial?.daysMask ?: 127) }
    var errorText by remember { mutableStateOf<String?>(null) }

    val dayLabels = listOf("M", "T", "W", "T", "F", "S", "S")

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (initial == null) "Add Daily Activity" else "Edit Activity") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = title,
                    onValueChange = {
                        title = it
                        errorText = null
                    },
                    label = { Text("Activity Title *") },
                    placeholder = { Text("e.g., Self Study") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("routine_title_input")
                )
                OutlinedTextField(
                    value = description,
                    onValueChange = { description = it },
                    label = { Text("Description (optional)") },
                    maxLines = 2,
                    modifier = Modifier.fillMaxWidth()
                )

                Text("Time Range", style = MaterialTheme.typography.labelLarge)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    TimeStepperCard(
                        label = "Start",
                        minuteOfDay = startHour * 60 + startMin,
                        onStep = { delta ->
                            val next = (startHour * 60 + startMin + delta).coerceIn(0, 1425)
                            startHour = next / 60
                            startMin = next % 60
                            errorText = null
                        },
                        modifier = Modifier.weight(1f)
                    )
                    TimeStepperCard(
                        label = "End",
                        minuteOfDay = endHour * 60 + endMin,
                        onStep = { delta ->
                            val next = (endHour * 60 + endMin + delta).coerceIn(15, 1439)
                            endHour = next / 60
                            endMin = next % 60
                            errorText = null
                        },
                        modifier = Modifier.weight(1f)
                    )
                }

                Text("Priority", style = MaterialTheme.typography.labelLarge)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    TaskPriority.entries.forEach { p ->
                        FilterChip(
                            selected = priority == p,
                            onClick = { priority = p },
                            label = { Text(p.label) }
                        )
                    }
                }

                Text("Repeat Days", style = MaterialTheme.typography.labelLarge)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    dayLabels.forEachIndexed { idx, label ->
                        val bit = 1 shl idx
                        val selected = (daysMask and bit) != 0
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .clip(CircleShape)
                                .background(
                                    if (selected) MaterialTheme.colorScheme.secondary
                                    else MaterialTheme.colorScheme.surfaceVariant
                                )
                                .clickable {
                                    val toggled = daysMask xor bit
                                    if (toggled != 0) daysMask = toggled
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = label,
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                color = if (selected) Color.White else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }

                if (errorText != null) {
                    Text(
                        text = errorText!!,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val startTotal = startHour * 60 + startMin
                    val endTotal = endHour * 60 + endMin
                    when {
                        title.trim().isEmpty() -> errorText = "Please enter an activity title"
                        endTotal <= startTotal -> errorText = "End time must be after start time"
                        else -> onSave(
                            RoutineTaskEntity(
                                id = initial?.id ?: 0L,
                                title = title.trim(),
                                description = description.trim(),
                                startMinute = startTotal,
                                endMinute = endTotal,
                                priority = priority.name,
                                daysMask = daysMask
                            )
                        )
                    }
                },
                modifier = Modifier.testTag("routine_save_button")
            ) {
                Text("Save")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

@Composable
private fun TimeStepperCard(
    label: String,
    minuteOfDay: Int,
    onStep: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f)
    ) {
        Column(
            modifier = Modifier.padding(8.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(
                text = DateTimeUtils.formatMinuteOfDay(minuteOfDay),
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.onSurface
            )
            Spacer(modifier = Modifier.height(4.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                OutlinedButton(
                    onClick = { onStep(-15) },
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                    modifier = Modifier.height(32.dp)
                ) { Text("-15m", style = MaterialTheme.typography.labelSmall) }
                OutlinedButton(
                    onClick = { onStep(15) },
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                    modifier = Modifier.height(32.dp)
                ) { Text("+15m", style = MaterialTheme.typography.labelSmall) }
            }
        }
    }
}
