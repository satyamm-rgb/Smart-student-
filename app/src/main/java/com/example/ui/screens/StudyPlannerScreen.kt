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
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.outlined.Assignment
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Flag
import androidx.compose.material.icons.outlined.MenuBook
import androidx.compose.material.icons.outlined.RadioButtonUnchecked
import androidx.compose.material.icons.outlined.Timer
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import com.example.data.local.AssignmentEntity
import com.example.data.local.ExamEntity
import com.example.data.local.StudyGoalEntity
import com.example.data.local.StudySessionEntity
import com.example.domain.DateTimeUtils
import com.example.ui.components.BarChartPoint
import com.example.ui.components.ElevatedSurfaceCard
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.HeroGradientCard
import com.example.ui.components.InteractiveBarChart
import com.example.ui.components.SectionHeader
import com.example.ui.theme.LocalSmartColors
import com.example.ui.viewmodel.AppUiState
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StudyPlannerScreen(
    state: AppUiState,
    onBack: () -> Unit,
    onUpdateDailyTarget: (Double) -> Unit,
    onLogSession: (subject: String, minutes: Int, dateIso: String, notes: String) -> Unit,
    onDeleteSession: (StudySessionEntity) -> Unit,
    onSaveGoal: (StudyGoalEntity) -> Unit,
    onToggleGoal: (StudyGoalEntity) -> Unit,
    onDeleteGoal: (StudyGoalEntity) -> Unit,
    onSaveAssignment: (AssignmentEntity) -> Unit,
    onToggleAssignment: (AssignmentEntity) -> Unit,
    onDeleteAssignment: (AssignmentEntity) -> Unit,
    onSaveExam: (ExamEntity) -> Unit,
    onDeleteExam: (ExamEntity) -> Unit
) {
    var activeTab by remember { mutableIntStateOf(0) } // 0=Sessions, 1=Goals, 2=Assignments, 3=Exams
    var showAddDialog by remember { mutableStateOf(false) }
    var showTargetDialog by remember { mutableStateOf(false) }

    val smart = LocalSmartColors.current
    val todayIso = DateTimeUtils.todayIso()
    val dailyTarget = state.profile?.dailyStudyTargetHours ?: 3.0
    val todayHours = state.studySessions.filter { it.dateIso == todayIso }.sumOf { it.durationMinutes } / 60.0
    val last7 = DateTimeUtils.lastNDaysIso(7)
    val weeklyPoints = last7.map { iso ->
        val hrs = state.studySessions.filter { it.dateIso == iso }.sumOf { it.durationMinutes } / 60f
        BarChartPoint(
            label = DateTimeUtils.dayOfWeekShortLabel(iso),
            value = hrs,
            detailText = "${String.format(Locale.US, "%.1f", hrs)} hrs"
        )
    }
    val weeklyTotalHrs = weeklyPoints.sumOf { it.value.toDouble() }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Study Planner") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background
                )
            )
        },
        floatingActionButton = {
            FloatingActionButton(
                onClick = { showAddDialog = true },
                containerColor = MaterialTheme.colorScheme.secondary,
                contentColor = Color.White,
                modifier = Modifier.testTag("study_add_fab")
            ) {
                Icon(Icons.Filled.Add, contentDescription = "Add study entry")
            }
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
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text(
                                    text = "Today's Study Focus",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = smart.onHeroMuted
                                )
                                Text(
                                    text = "${String.format(Locale.US, "%.1f", todayHours)} / ${String.format(Locale.US, "%.1f", dailyTarget)} hrs",
                                    style = MaterialTheme.typography.displayMedium,
                                    color = smart.onHero
                                )
                            }
                            TextButton(onClick = { showTargetDialog = true }) {
                                Text("Edit Target", color = Color.White)
                            }
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        LinearProgressIndicator(
                            progress = { (todayHours / dailyTarget.coerceAtLeast(0.5)).toFloat().coerceIn(0f, 1f) },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(8.dp)
                                .clip(RoundedCornerShape(50)),
                            color = Color.White,
                            trackColor = Color.White.copy(alpha = 0.24f),
                            strokeCap = StrokeCap.Round
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = "Weekly total: ${String.format(Locale.US, "%.1f", weeklyTotalHrs)} hrs logged across last 7 days",
                            style = MaterialTheme.typography.bodySmall,
                            color = smart.onHeroMuted
                        )
                    }
                }

                item {
                    SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                        listOf("Study", "Goals", "Tasks", "Exams").forEachIndexed { idx, label ->
                            SegmentedButton(
                                selected = activeTab == idx,
                                onClick = { activeTab = idx },
                                shape = SegmentedButtonDefaults.itemShape(idx, 4)
                            ) {
                                Text(label, style = MaterialTheme.typography.labelMedium)
                            }
                        }
                    }
                }

                when (activeTab) {
                    0 -> {
                        item {
                            ElevatedSurfaceCard {
                                Text("Weekly Study Statistics", style = MaterialTheme.typography.titleMedium)
                                Spacer(modifier = Modifier.height(10.dp))
                                if (weeklyTotalHrs <= 0.0) {
                                    Text(
                                        text = "Log your first study session to see real weekly hours here.",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                } else {
                                    InteractiveBarChart(points = weeklyPoints, height = 132.dp)
                                }
                            }
                        }

                        if (state.subjects.isNotEmpty()) {
                            item { SectionHeader("Subject-Wise Study Progress") }
                            items(state.subjects, key = { "sub_${it.id}" }) { subject ->
                                val loggedHrs = state.studySessions
                                    .filter { it.subjectName.equals(subject.name, ignoreCase = true) }
                                    .sumOf { it.durationMinutes } / 60.0
                                val ratio = (loggedHrs / subject.targetStudyHours.coerceAtLeast(1.0)).toFloat().coerceIn(0f, 1f)
                                ElevatedSurfaceCard {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text(subject.name, style = MaterialTheme.typography.titleMedium)
                                        Text(
                                            "${String.format(Locale.US, "%.1f", loggedHrs)} / ${subject.targetStudyHours.toInt()} hrs",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = MaterialTheme.colorScheme.secondary
                                        )
                                    }
                                    Spacer(modifier = Modifier.height(6.dp))
                                    LinearProgressIndicator(
                                        progress = { ratio },
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(7.dp)
                                            .clip(RoundedCornerShape(50)),
                                        color = MaterialTheme.colorScheme.secondary,
                                        trackColor = MaterialTheme.colorScheme.surfaceVariant,
                                        strokeCap = StrokeCap.Round
                                    )
                                }
                            }
                        }

                        item { SectionHeader("Logged Study Sessions (${state.studySessions.size})") }
                        if (state.studySessions.isEmpty()) {
                            item {
                                EmptyStateCard(
                                    icon = Icons.Outlined.Timer,
                                    title = "No study sessions logged",
                                    subtitle = "Tap + to record your completed study hours by subject.",
                                    actionLabel = "Log Study Session",
                                    onActionClick = { showAddDialog = true }
                                )
                            }
                        } else {
                            items(state.studySessions, key = { "sess_${it.id}" }) { session ->
                                ElevatedSurfaceCard {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(session.subjectName, style = MaterialTheme.typography.titleMedium)
                                            Text(
                                                "${session.durationMinutes} mins • ${DateTimeUtils.formatShortDate(session.dateIso)}",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.secondary
                                            )
                                            if (session.notes.isNotBlank()) {
                                                Text(
                                                    session.notes,
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            }
                                        }
                                        IconButton(onClick = { onDeleteSession(session) }) {
                                            Icon(Icons.Outlined.DeleteOutline, contentDescription = "Delete session", tint = smart.danger)
                                        }
                                    }
                                }
                            }
                        }
                    }

                    1 -> {
                        if (state.studyGoals.isEmpty()) {
                            item {
                                EmptyStateCard(
                                    icon = Icons.Outlined.Flag,
                                    title = "No study goals yet",
                                    subtitle = "Set clear syllabus milestones and target hours for each subject.",
                                    actionLabel = "Add Study Goal",
                                    onActionClick = { showAddDialog = true }
                                )
                            }
                        } else {
                            items(state.studyGoals, key = { "goal_${it.id}" }) { goal ->
                                ElevatedSurfaceCard(onClick = { onToggleGoal(goal) }) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(
                                            imageVector = if (goal.isCompleted) Icons.Filled.CheckCircle else Icons.Outlined.RadioButtonUnchecked,
                                            contentDescription = "Toggle goal",
                                            tint = if (goal.isCompleted) smart.safe else MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        Spacer(modifier = Modifier.width(12.dp))
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = goal.title,
                                                style = MaterialTheme.typography.titleMedium.copy(
                                                    textDecoration = if (goal.isCompleted) TextDecoration.LineThrough else TextDecoration.None
                                                )
                                            )
                                            Text(
                                                text = "${goal.subjectName} • Target: ${goal.targetHours} hrs",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                        IconButton(onClick = { onDeleteGoal(goal) }) {
                                            Icon(Icons.Outlined.DeleteOutline, contentDescription = "Delete goal", tint = smart.danger)
                                        }
                                    }
                                }
                            }
                        }
                    }

                    2 -> {
                        if (state.assignments.isEmpty()) {
                            item {
                                EmptyStateCard(
                                    icon = Icons.Outlined.Assignment,
                                    title = "No assignments tracked",
                                    subtitle = "Keep all lab records and project deadlines organized in one place.",
                                    actionLabel = "Add Assignment",
                                    onActionClick = { showAddDialog = true }
                                )
                            }
                        } else {
                            items(state.assignments, key = { "asg_${it.id}" }) { assignment ->
                                val daysLeft = DateTimeUtils.daysUntil(assignment.dueDateIso)
                                val urgencyColor = when {
                                    assignment.isCompleted -> smart.safe
                                    daysLeft != null && daysLeft < 0 -> smart.danger
                                    daysLeft != null && daysLeft <= 2 -> smart.warning
                                    else -> MaterialTheme.colorScheme.secondary
                                }
                                ElevatedSurfaceCard(onClick = { onToggleAssignment(assignment) }) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(
                                            imageVector = if (assignment.isCompleted) Icons.Filled.CheckCircle else Icons.Outlined.RadioButtonUnchecked,
                                            contentDescription = "Toggle assignment",
                                            tint = if (assignment.isCompleted) smart.safe else MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        Spacer(modifier = Modifier.width(12.dp))
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = assignment.title,
                                                style = MaterialTheme.typography.titleMedium.copy(
                                                    textDecoration = if (assignment.isCompleted) TextDecoration.LineThrough else TextDecoration.None
                                                )
                                            )
                                            Text(
                                                text = "${assignment.subjectName} • Due ${DateTimeUtils.formatShortDate(assignment.dueDateIso)}",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = urgencyColor
                                            )
                                            if (assignment.description.isNotBlank()) {
                                                Text(
                                                    text = assignment.description,
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            }
                                        }
                                        IconButton(onClick = { onDeleteAssignment(assignment) }) {
                                            Icon(Icons.Outlined.DeleteOutline, contentDescription = "Delete assignment", tint = smart.danger)
                                        }
                                    }
                                }
                            }
                        }
                    }

                    3 -> {
                        if (state.exams.isEmpty()) {
                            item {
                                EmptyStateCard(
                                    icon = Icons.Outlined.MenuBook,
                                    title = "No exams scheduled",
                                    subtitle = "Add upcoming mid-sems, finals, or practicals to track preparation readiness.",
                                    actionLabel = "Add Exam",
                                    onActionClick = { showAddDialog = true }
                                )
                            }
                        } else {
                            items(state.exams, key = { "exam_${it.id}" }) { exam ->
                                val daysLeft = DateTimeUtils.daysUntil(exam.examDateIso)
                                val countdown = when {
                                    daysLeft == null -> exam.examDateIso
                                    daysLeft < 0 -> "Completed"
                                    daysLeft == 0 -> "Today!"
                                    else -> "In $daysLeft day${if (daysLeft == 1) "" else "s"}"
                                }
                                ElevatedSurfaceCard {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(exam.title, style = MaterialTheme.typography.titleMedium)
                                            Text(
                                                "${exam.subjectName} • ${DateTimeUtils.formatShortDate(exam.examDateIso)}",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Surface(
                                                color = MaterialTheme.colorScheme.primaryContainer,
                                                shape = RoundedCornerShape(8.dp)
                                            ) {
                                                Text(
                                                    text = countdown,
                                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                                    color = MaterialTheme.colorScheme.secondary,
                                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                                )
                                            }
                                            IconButton(onClick = { onDeleteExam(exam) }) {
                                                Icon(Icons.Outlined.DeleteOutline, contentDescription = "Delete exam", tint = smart.danger)
                                            }
                                        }
                                    }
                                    if (exam.syllabusNotes.isNotBlank()) {
                                        Spacer(modifier = Modifier.height(4.dp))
                                        Text(
                                            exam.syllabusNotes,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    Spacer(modifier = Modifier.height(8.dp))
                                    Text(
                                        "Preparation: ${exam.preparationProgress}%",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.secondary
                                    )
                                    Slider(
                                        value = exam.preparationProgress.toFloat(),
                                        onValueChange = { newVal ->
                                            onSaveExam(exam.copy(preparationProgress = newVal.toInt()))
                                        },
                                        valueRange = 0f..100f
                                    )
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
        when (activeTab) {
            0 -> LogStudySessionDialog(
                suggestedSubjects = state.subjects.map { it.name },
                onDismiss = { showAddDialog = false },
                onSave = { subj, mins, notes ->
                    onLogSession(subj, mins, DateTimeUtils.todayIso(), notes)
                    showAddDialog = false
                }
            )
            1 -> AddStudyGoalDialog(
                onDismiss = { showAddDialog = false },
                onSave = { goal ->
                    onSaveGoal(goal)
                    showAddDialog = false
                }
            )
            2 -> AddAssignmentDialog(
                onDismiss = { showAddDialog = false },
                onSave = { assignment ->
                    onSaveAssignment(assignment)
                    showAddDialog = false
                }
            )
            else -> AddExamDialog(
                onDismiss = { showAddDialog = false },
                onSave = { exam ->
                    onSaveExam(exam)
                    showAddDialog = false
                }
            )
        }
    }

    if (showTargetDialog) {
        var targetText by remember { mutableStateOf(dailyTarget.toString()) }
        AlertDialog(
            onDismissRequest = { showTargetDialog = false },
            title = { Text("Daily Study Target") },
            text = {
                OutlinedTextField(
                    value = targetText,
                    onValueChange = { targetText = it },
                    label = { Text("Hours per day") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                Button(onClick = {
                    val hrs = targetText.toDoubleOrNull()
                    if (hrs != null && hrs > 0.0) {
                        onUpdateDailyTarget(hrs)
                        showTargetDialog = false
                    }
                }) { Text("Save") }
            },
            dismissButton = { TextButton(onClick = { showTargetDialog = false }) { Text("Cancel") } }
        )
    }
}

@Composable
private fun LogStudySessionDialog(
    suggestedSubjects: List<String>,
    onDismiss: () -> Unit,
    onSave: (String, Int, String) -> Unit
) {
    var subject by remember { mutableStateOf(suggestedSubjects.firstOrNull() ?: "") }
    var minutesText by remember { mutableStateOf("60") }
    var notes by remember { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Log Study Session") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = subject,
                    onValueChange = { subject = it; error = null },
                    label = { Text("Subject *") },
                    placeholder = { Text("e.g., Operating Systems") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = minutesText,
                    onValueChange = { minutesText = it; error = null },
                    label = { Text("Duration (minutes) *") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = { Text("Topics covered (optional)") },
                    modifier = Modifier.fillMaxWidth()
                )
                error?.let { Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall) }
            }
        },
        confirmButton = {
            Button(onClick = {
                val mins = minutesText.toIntOrNull()
                when {
                    subject.trim().isEmpty() -> error = "Enter a subject"
                    mins == null || mins <= 0 -> error = "Enter valid duration in minutes"
                    else -> onSave(subject.trim(), mins, notes.trim())
                }
            }) { Text("Log") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

@Composable
private fun AddStudyGoalDialog(
    onDismiss: () -> Unit,
    onSave: (StudyGoalEntity) -> Unit
) {
    var subject by remember { mutableStateOf("") }
    var title by remember { mutableStateOf("") }
    var hoursText by remember { mutableStateOf("5") }
    var error by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("New Study Goal") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it; error = null },
                    label = { Text("Goal Title *") },
                    placeholder = { Text("e.g., Complete Unit 3 Trees & Graphs") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = subject,
                    onValueChange = { subject = it },
                    label = { Text("Subject *") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = hoursText,
                    onValueChange = { hoursText = it },
                    label = { Text("Target Hours") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier.fillMaxWidth()
                )
                error?.let { Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall) }
            }
        },
        confirmButton = {
            Button(onClick = {
                val hrs = hoursText.toDoubleOrNull() ?: 5.0
                if (title.trim().isEmpty() || subject.trim().isEmpty()) {
                    error = "Enter both goal title and subject"
                } else {
                    onSave(
                        StudyGoalEntity(
                            subjectName = subject.trim(),
                            title = title.trim(),
                            targetHours = hrs.coerceAtLeast(0.5)
                        )
                    )
                }
            }) { Text("Save") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

@Composable
private fun AddAssignmentDialog(
    onDismiss: () -> Unit,
    onSave: (AssignmentEntity) -> Unit
) {
    var title by remember { mutableStateOf("") }
    var subject by remember { mutableStateOf("") }
    var dueDate by remember { mutableStateOf(DateTimeUtils.todayIso()) }
    var description by remember { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Add Assignment Deadline") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it; error = null },
                    label = { Text("Assignment Title *") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = subject,
                    onValueChange = { subject = it; error = null },
                    label = { Text("Subject *") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = dueDate,
                    onValueChange = { dueDate = it; error = null },
                    label = { Text("Due Date (YYYY-MM-DD) *") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = description,
                    onValueChange = { description = it },
                    label = { Text("Details (optional)") },
                    modifier = Modifier.fillMaxWidth()
                )
                error?.let { Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall) }
            }
        },
        confirmButton = {
            Button(onClick = {
                when {
                    title.trim().isEmpty() || subject.trim().isEmpty() -> error = "Title and subject are required"
                    DateTimeUtils.parseIsoDate(dueDate.trim()) == null -> error = "Use YYYY-MM-DD format"
                    else -> onSave(
                        AssignmentEntity(
                            subjectName = subject.trim(),
                            title = title.trim(),
                            description = description.trim(),
                            dueDateIso = dueDate.trim()
                        )
                    )
                }
            }) { Text("Save") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

@Composable
private fun AddExamDialog(
    onDismiss: () -> Unit,
    onSave: (ExamEntity) -> Unit
) {
    var title by remember { mutableStateOf("") }
    var subject by remember { mutableStateOf("") }
    var examDate by remember { mutableStateOf(DateTimeUtils.todayIso()) }
    var syllabus by remember { mutableStateOf("") }
    var prep by remember { mutableFloatStateOf(0f) }
    var error by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Schedule Exam Preparation") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it; error = null },
                    label = { Text("Exam Name *") },
                    placeholder = { Text("e.g., Mid-Semester Exam") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = subject,
                    onValueChange = { subject = it; error = null },
                    label = { Text("Subject *") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = examDate,
                    onValueChange = { examDate = it; error = null },
                    label = { Text("Exam Date (YYYY-MM-DD) *") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = syllabus,
                    onValueChange = { syllabus = it },
                    label = { Text("Syllabus / Topics") },
                    modifier = Modifier.fillMaxWidth()
                )
                Text("Current Preparation: ${prep.toInt()}%", style = MaterialTheme.typography.labelMedium)
                Slider(value = prep, onValueChange = { prep = it }, valueRange = 0f..100f)
                error?.let { Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall) }
            }
        },
        confirmButton = {
            Button(onClick = {
                when {
                    title.trim().isEmpty() || subject.trim().isEmpty() -> error = "Exam name and subject are required"
                    DateTimeUtils.parseIsoDate(examDate.trim()) == null -> error = "Use YYYY-MM-DD format"
                    else -> onSave(
                        ExamEntity(
                            subjectName = subject.trim(),
                            title = title.trim(),
                            examDateIso = examDate.trim(),
                            syllabusNotes = syllabus.trim(),
                            preparationProgress = prep.toInt()
                        )
                    )
                }
            }) { Text("Save") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}
