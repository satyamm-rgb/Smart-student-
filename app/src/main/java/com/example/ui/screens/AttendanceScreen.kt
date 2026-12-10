package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.EventAvailable
import androidx.compose.material.icons.outlined.SwapHoriz
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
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
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.data.local.AttendanceRecordEntity
import com.example.data.local.SubjectEntity
import com.example.data.model.AttendanceStatus
import com.example.data.model.AttendanceTier
import com.example.domain.DateTimeUtils
import com.example.ui.components.AnimatedCircularProgressRing
import com.example.ui.components.ElevatedSurfaceCard
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.HeroGradientCard
import com.example.ui.components.SectionHeader
import com.example.ui.components.attendanceTierColor
import com.example.ui.components.attendanceTierContainer
import com.example.ui.theme.LocalSmartColors
import com.example.ui.viewmodel.AppUiState
import java.util.Locale

@Composable
fun AttendanceScreen(
    state: AppUiState,
    selectedMonth: Pair<Int, Int>,
    selectedDateIso: String,
    onShiftMonth: (Int) -> Unit,
    onSelectDate: (String) -> Unit,
    onSaveSubject: (SubjectEntity) -> Unit,
    onDeleteSubject: (SubjectEntity) -> Unit,
    onMarkAttendance: (Long, String, AttendanceStatus) -> Unit,
    onToggleRecord: (AttendanceRecordEntity) -> Unit,
    onDeleteRecord: (AttendanceRecordEntity) -> Unit
) {
    var tabIndex by remember { mutableIntStateOf(0) } // 0 = Subjects, 1 = Calendar & History
    var showSubjectDialog by remember { mutableStateOf(false) }
    var editingSubject by remember { mutableStateOf<SubjectEntity?>(null) }

    val smart = LocalSmartColors.current
    val overall = state.overallAttendance
    val subjectItems = state.subjectAttendanceItems
    val subjectsById = state.subjects.associateBy { it.id }

    Scaffold(
        floatingActionButton = {
            FloatingActionButton(
                onClick = {
                    editingSubject = null
                    showSubjectDialog = true
                },
                containerColor = MaterialTheme.colorScheme.secondary,
                contentColor = Color.White,
                modifier = Modifier.testTag("add_subject_fab")
            ) {
                Icon(Icons.Filled.Add, contentDescription = "Add subject")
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
                // Overall Attendance Hero
                item {
                    HeroGradientCard {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "College Attendance",
                                    style = MaterialTheme.typography.headlineLarge,
                                    color = smart.onHero
                                )
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(
                                    text = "Attended: ${overall.attended}  •  Missed: ${overall.missed}",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = smart.onHeroMuted
                                )
                                Text(
                                    text = "Total Conducted: ${overall.total} classes",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = smart.onHeroMuted
                                )
                                if (overall.total > 0) {
                                    Spacer(modifier = Modifier.height(8.dp))
                                    val statusText = when (overall.tier) {
                                        AttendanceTier.SAFE -> "Safe zone (≥75%)"
                                        AttendanceTier.WARNING -> "Attend ${overall.classesNeededFor75} more to reach 75%"
                                        AttendanceTier.DANGER -> "Critical (<65%): Need ${overall.classesNeededFor75} classes"
                                        AttendanceTier.NONE -> ""
                                    }
                                    Surface(
                                        color = Color.White.copy(alpha = 0.16f),
                                        shape = RoundedCornerShape(8.dp)
                                    ) {
                                        Text(
                                            text = statusText,
                                            style = MaterialTheme.typography.labelMedium,
                                            color = Color.White,
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                        )
                                    }
                                }
                            }
                            Spacer(modifier = Modifier.width(12.dp))
                            AnimatedCircularProgressRing(
                                progress = if (overall.total > 0) (overall.percentage / 100.0).toFloat() else 0f,
                                color = if (overall.total > 0) attendanceTierColor(overall.tier) else Color.White,
                                trackColor = Color.White.copy(alpha = 0.22f),
                                size = 82.dp,
                                strokeWidth = 8.dp,
                                centerLabel = if (overall.total > 0) {
                                    "${String.format(Locale.US, "%.1f", overall.percentage)}%"
                                } else "--"
                            )
                        }
                    }
                }

                // Segmented View Switch
                item {
                    SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                        SegmentedButton(
                            selected = tabIndex == 0,
                            onClick = { tabIndex = 0 },
                            shape = SegmentedButtonDefaults.itemShape(0, 2),
                            modifier = Modifier.testTag("attendance_subjects_tab")
                        ) {
                            Text("Subjects (${subjectItems.size})")
                        }
                        SegmentedButton(
                            selected = tabIndex == 1,
                            onClick = { tabIndex = 1 },
                            shape = SegmentedButtonDefaults.itemShape(1, 2),
                            modifier = Modifier.testTag("attendance_calendar_tab")
                        ) {
                            Text("Calendar & History")
                        }
                    }
                }

                if (tabIndex == 0) {
                    // Date banner for marking attendance
                    item {
                        ElevatedSurfaceCard {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column {
                                    Text(
                                        text = "Marking Date",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Text(
                                        text = DateTimeUtils.formatShortDate(selectedDateIso) +
                                            if (selectedDateIso == DateTimeUtils.todayIso()) " (Today)" else "",
                                        style = MaterialTheme.typography.titleMedium,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                }
                                TextButton(onClick = { tabIndex = 1 }) {
                                    Text("Change Date")
                                }
                            }
                        }
                    }

                    if (subjectItems.isEmpty()) {
                        item {
                            EmptyStateCard(
                                icon = Icons.Outlined.EventAvailable,
                                title = "No college subjects added yet",
                                subtitle = "Add your semester subjects to mark Present/Absent daily and track the 75% attendance target.",
                                actionLabel = "Add First Subject",
                                onActionClick = {
                                    editingSubject = null
                                    showSubjectDialog = true
                                }
                            )
                        }
                    } else {
                        items(subjectItems, key = { it.subject.id }) { item ->
                            val s = item.summary
                            val tierColor = attendanceTierColor(s.tier)
                            val tierBg = attendanceTierContainer(s.tier)

                            ElevatedSurfaceCard {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.Top
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = item.subject.name,
                                            style = MaterialTheme.typography.titleLarge,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                        if (item.subject.code.isNotBlank()) {
                                            Text(
                                                text = item.subject.code,
                                                style = MaterialTheme.typography.labelMedium,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Surface(
                                            color = tierBg,
                                            shape = RoundedCornerShape(10.dp)
                                        ) {
                                            Text(
                                                text = if (s.total > 0) {
                                                    "${String.format(Locale.US, "%.1f", s.percentage)}%"
                                                } else "New",
                                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                                color = tierColor,
                                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                            )
                                        }
                                        IconButton(
                                            onClick = {
                                                editingSubject = item.subject
                                                showSubjectDialog = true
                                            }
                                        ) {
                                            Icon(
                                                Icons.Outlined.Edit,
                                                contentDescription = "Edit subject",
                                                modifier = Modifier.size(18.dp)
                                            )
                                        }
                                        IconButton(onClick = { onDeleteSubject(item.subject) }) {
                                            Icon(
                                                Icons.Outlined.DeleteOutline,
                                                contentDescription = "Delete subject",
                                                tint = smart.danger,
                                                modifier = Modifier.size(18.dp)
                                            )
                                        }
                                    }
                                }

                                Spacer(modifier = Modifier.height(8.dp))
                                LinearProgressIndicator(
                                    progress = { if (s.total > 0) (s.percentage / 100.0).toFloat().coerceIn(0f, 1f) else 0f },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(8.dp)
                                        .clip(RoundedCornerShape(50)),
                                    color = tierColor,
                                    trackColor = MaterialTheme.colorScheme.surfaceVariant,
                                    strokeCap = StrokeCap.Round
                                )
                                Spacer(modifier = Modifier.height(8.dp))
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = "Present: ${s.attended}  •  Absent: ${s.missed}  •  Total: ${s.total}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }

                                if (s.total > 0) {
                                    Spacer(modifier = Modifier.height(6.dp))
                                    val advice = if (s.percentage < 75.0) {
                                        "Attend next ${s.classesNeededFor75} class${if (s.classesNeededFor75 == 1) "" else "es"} in a row to reach 75%"
                                    } else if (s.safeToMissFor75 > 0) {
                                        "On track! Safe margin: ${s.safeToMissFor75} class${if (s.safeToMissFor75 == 1) "" else "es"} above 75%"
                                    } else {
                                        "Right on the 75% threshold — attend the next class to stay safe"
                                    }
                                    Text(
                                        text = advice,
                                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Medium),
                                        color = tierColor
                                    )
                                }

                                Spacer(modifier = Modifier.height(12.dp))
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Button(
                                        onClick = {
                                            onMarkAttendance(item.subject.id, selectedDateIso, AttendanceStatus.PRESENT)
                                        },
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = smart.safe,
                                            contentColor = Color.White
                                        ),
                                        shape = RoundedCornerShape(12.dp),
                                        modifier = Modifier
                                            .weight(1f)
                                            .testTag("mark_present_${item.subject.id}")
                                    ) {
                                        Icon(Icons.Filled.Check, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text("Present")
                                    }
                                    OutlinedButton(
                                        onClick = {
                                            onMarkAttendance(item.subject.id, selectedDateIso, AttendanceStatus.ABSENT)
                                        },
                                        shape = RoundedCornerShape(12.dp),
                                        modifier = Modifier
                                            .weight(1f)
                                            .testTag("mark_absent_${item.subject.id}")
                                    ) {
                                        Icon(
                                            Icons.Filled.Close,
                                            contentDescription = null,
                                            tint = smart.danger,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text("Absent", color = smart.danger)
                                    }
                                }
                            }
                        }
                    }
                } else {
                    // Monthly Attendance Calendar
                    item {
                        AttendanceCalendarCard(
                            year = selectedMonth.first,
                            monthZeroBased = selectedMonth.second,
                            selectedDateIso = selectedDateIso,
                            records = state.attendanceRecords,
                            onShiftMonth = onShiftMonth,
                            onSelectDate = onSelectDate
                        )
                    }

                    val recordsForDate = state.attendanceRecords.filter { it.dateIso == selectedDateIso }
                    item {
                        SectionHeader(
                            title = "History for ${DateTimeUtils.formatShortDate(selectedDateIso)} (${recordsForDate.size})"
                        )
                    }

                    if (recordsForDate.isEmpty()) {
                        item {
                            EmptyStateCard(
                                icon = Icons.Outlined.EventAvailable,
                                title = "No attendance marked on this date",
                                subtitle = "Switch to the Subjects tab to mark Present or Absent for ${DateTimeUtils.formatShortDate(selectedDateIso)}.",
                                actionLabel = "Go to Subjects",
                                onActionClick = { tabIndex = 0 }
                            )
                        }
                    } else {
                        items(recordsForDate, key = { it.id }) { record ->
                            val subjectName = subjectsById[record.subjectId]?.name ?: "Subject"
                            val isPresent = AttendanceStatus.fromName(record.status) == AttendanceStatus.PRESENT
                            ElevatedSurfaceCard {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = subjectName,
                                            style = MaterialTheme.typography.titleMedium,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                        Text(
                                            text = if (isPresent) "Present" else "Absent",
                                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                            color = if (isPresent) smart.safe else smart.danger
                                        )
                                    }
                                    Row {
                                        IconButton(onClick = { onToggleRecord(record) }) {
                                            Icon(
                                                Icons.Outlined.SwapHoriz,
                                                contentDescription = "Toggle Present/Absent",
                                                tint = MaterialTheme.colorScheme.secondary
                                            )
                                        }
                                        IconButton(onClick = { onDeleteRecord(record) }) {
                                            Icon(
                                                Icons.Outlined.DeleteOutline,
                                                contentDescription = "Delete record",
                                                tint = smart.danger
                                            )
                                        }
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

    if (showSubjectDialog) {
        SubjectEditorDialog(
            initial = editingSubject,
            onDismiss = { showSubjectDialog = false },
            onSave = { subject ->
                onSaveSubject(subject)
                showSubjectDialog = false
            }
        )
    }
}

@Composable
private fun AttendanceCalendarCard(
    year: Int,
    monthZeroBased: Int,
    selectedDateIso: String,
    records: List<AttendanceRecordEntity>,
    onShiftMonth: (Int) -> Unit,
    onSelectDate: (String) -> Unit
) {
    val smart = LocalSmartColors.current
    val daysCount = DateTimeUtils.daysInMonth(year, monthZeroBased)
    val startOffset = DateTimeUtils.firstDayOfWeekOffset(year, monthZeroBased)
    val recordsByDate = records.groupBy { it.dateIso }
    val headers = listOf("Mon", "Tue", "Wed", "Thu", "Fri", "Sat", "Sun")

    ElevatedSurfaceCard {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            IconButton(onClick = { onShiftMonth(-1) }) {
                Icon(Icons.AutoMirrored.Filled.KeyboardArrowLeft, contentDescription = "Previous month")
            }
            Text(
                text = DateTimeUtils.formatMonthYear(year, monthZeroBased),
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
            IconButton(onClick = { onShiftMonth(1) }) {
                Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = "Next month")
            }
        }
        Spacer(modifier = Modifier.height(8.dp))
        Row(modifier = Modifier.fillMaxWidth()) {
            headers.forEach { day ->
                Text(
                    text = day,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.weight(1f)
                )
            }
        }
        Spacer(modifier = Modifier.height(6.dp))

        val totalCells = startOffset + daysCount
        val rows = (totalCells + 6) / 7
        for (r in 0 until rows) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                for (c in 0 until 7) {
                    val cellIndex = r * 7 + c
                    val dayNum = cellIndex - startOffset + 1
                    if (dayNum in 1..daysCount) {
                        val iso = DateTimeUtils.isoForDate(year, monthZeroBased, dayNum)
                        val isSelected = iso == selectedDateIso
                        val dayRecs = recordsByDate[iso].orEmpty()
                        val hasPresent = dayRecs.any { AttendanceStatus.fromName(it.status) == AttendanceStatus.PRESENT }
                        val hasAbsent = dayRecs.any { AttendanceStatus.fromName(it.status) == AttendanceStatus.ABSENT }
                        val dotColor = when {
                            hasPresent && hasAbsent -> smart.warning
                            hasPresent -> smart.safe
                            hasAbsent -> smart.danger
                            else -> Color.Transparent
                        }
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .aspectRatio(1f)
                                .clip(RoundedCornerShape(10.dp))
                                .background(
                                    if (isSelected) MaterialTheme.colorScheme.secondary
                                    else Color.Transparent
                                )
                                .clickable { onSelectDate(iso) },
                            contentAlignment = Alignment.Center
                        ) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text(
                                    text = dayNum.toString(),
                                    style = MaterialTheme.typography.bodySmall.copy(
                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal
                                    ),
                                    color = if (isSelected) Color.White else MaterialTheme.colorScheme.onSurface
                                )
                                Box(
                                    modifier = Modifier
                                        .size(5.dp)
                                        .clip(CircleShape)
                                        .background(if (isSelected && dotColor != Color.Transparent) Color.White else dotColor)
                                )
                            }
                        }
                    } else {
                        Spacer(modifier = Modifier.weight(1f).aspectRatio(1f))
                    }
                }
            }
        }
    }
}

@Composable
private fun SubjectEditorDialog(
    initial: SubjectEntity?,
    onDismiss: () -> Unit,
    onSave: (SubjectEntity) -> Unit
) {
    var name by remember { mutableStateOf(initial?.name ?: "") }
    var code by remember { mutableStateOf(initial?.code ?: "") }
    var initialAttendedText by remember { mutableStateOf((initial?.initialAttended ?: 0).toString()) }
    var initialTotalText by remember { mutableStateOf((initial?.initialTotal ?: 0).toString()) }
    var targetHoursText by remember { mutableStateOf((initial?.targetStudyHours ?: 20.0).toInt().toString()) }
    var errorText by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (initial == null) "Add College Subject" else "Edit Subject") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = {
                        name = it
                        errorText = null
                    },
                    label = { Text("Subject Name *") },
                    placeholder = { Text("e.g., Data Structures") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("subject_name_input")
                )
                OutlinedTextField(
                    value = code,
                    onValueChange = { code = it },
                    label = { Text("Subject Code (optional)") },
                    placeholder = { Text("e.g., CS201") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = initialAttendedText,
                        onValueChange = {
                            initialAttendedText = it
                            errorText = null
                        },
                        label = { Text("Past Attended") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = initialTotalText,
                        onValueChange = {
                            initialTotalText = it
                            errorText = null
                        },
                        label = { Text("Past Total") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.weight(1f)
                    )
                }
                OutlinedTextField(
                    value = targetHoursText,
                    onValueChange = { targetHoursText = it },
                    label = { Text("Semester Study Target (hrs)") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier.fillMaxWidth()
                )
                if (errorText != null) {
                    Text(errorText!!, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val att = initialAttendedText.trim().toIntOrNull() ?: 0
                    val tot = initialTotalText.trim().toIntOrNull() ?: 0
                    val hrs = targetHoursText.trim().toDoubleOrNull()?.coerceAtLeast(1.0) ?: 20.0
                    when {
                        name.trim().isEmpty() -> errorText = "Enter a subject name"
                        att < 0 || tot < 0 -> errorText = "Class counts cannot be negative"
                        att > tot -> errorText = "Attended classes cannot exceed total classes"
                        else -> onSave(
                            SubjectEntity(
                                id = initial?.id ?: 0L,
                                name = name.trim(),
                                code = code.trim(),
                                colorIndex = initial?.colorIndex ?: 0,
                                initialAttended = att,
                                initialTotal = tot,
                                targetStudyHours = hrs
                            )
                        )
                    }
                },
                modifier = Modifier.testTag("subject_save_button")
            ) { Text("Save") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}
