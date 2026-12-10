package com.example.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.outlined.AutoGraph
import androidx.compose.material.icons.outlined.Backup
import androidx.compose.material.icons.outlined.DeleteForever
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.MenuBook
import androidx.compose.material.icons.outlined.Restore
import androidx.compose.material.icons.outlined.TableChart
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.local.StudentProfileEntity
import com.example.data.model.CurrencyOption
import com.example.data.model.ThemeMode
import com.example.domain.CurrencyFormatter
import com.example.ui.components.ElevatedSurfaceCard
import com.example.ui.components.HeroGradientCard
import com.example.ui.components.SectionHeader
import com.example.ui.theme.LocalSmartColors
import com.example.ui.viewmodel.AppUiState
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ProfileSettingsScreen(
    state: AppUiState,
    onUpdateProfile: (StudentProfileEntity) -> Unit,
    onSetThemeMode: (ThemeMode) -> Unit,
    onSetCurrency: (CurrencyOption) -> Unit,
    onNavigateStudyPlanner: () -> Unit,
    onNavigateInsights: () -> Unit,
    onExportBackupJson: suspend () -> String,
    onImportBackupJson: (String) -> Unit,
    onExportExpensesCsv: suspend () -> String,
    onExportAttendanceCsv: suspend () -> String,
    onResetAllData: () -> Unit,
    onNotify: (String) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val smart = LocalSmartColors.current
    val profile = state.profile ?: StudentProfileEntity()

    var showEditProfileDialog by remember { mutableStateOf(false) }
    var showResetConfirmDialog by remember { mutableStateOf(false) }

    val exportJsonLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val result = runCatching {
                    val json = onExportBackupJson()
                    withContext(Dispatchers.IO) {
                        context.contentResolver.openOutputStream(uri)?.use { out ->
                            out.write(json.toByteArray(Charsets.UTF_8))
                        } ?: error("Unable to open file")
                    }
                }
                onNotify(if (result.isSuccess) "Full JSON backup exported" else "Export failed")
            }
        }
    }

    val importJsonLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val result = runCatching {
                    withContext(Dispatchers.IO) {
                        context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
                            ?: error("Unable to read file")
                    }
                }
                result.onSuccess { json ->
                    onImportBackupJson(json)
                }.onFailure {
                    onNotify("Could not read backup file")
                }
            }
        }
    }

    val exportExpensesCsvLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("text/csv")
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val result = runCatching {
                    val csv = onExportExpensesCsv()
                    withContext(Dispatchers.IO) {
                        context.contentResolver.openOutputStream(uri)?.use { out ->
                            out.write(csv.toByteArray(Charsets.UTF_8))
                        } ?: error("Unable to open file")
                    }
                }
                onNotify(if (result.isSuccess) "Expenses CSV exported" else "CSV export failed")
            }
        }
    }

    val exportAttendanceCsvLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("text/csv")
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val result = runCatching {
                    val csv = onExportAttendanceCsv()
                    withContext(Dispatchers.IO) {
                        context.contentResolver.openOutputStream(uri)?.use { out ->
                            out.write(csv.toByteArray(Charsets.UTF_8))
                        } ?: error("Unable to open file")
                    }
                }
                onNotify(if (result.isSuccess) "Attendance CSV exported" else "CSV export failed")
            }
        }
    }

    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .widthIn(max = 720.dp)
                .fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Profile Hero Card
            item {
                HeroGradientCard {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = Color.White.copy(alpha = 0.2f),
                            modifier = Modifier.size(60.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                val initials = profile.name.trim()
                                    .split(" ")
                                    .filter { it.isNotBlank() }
                                    .take(2)
                                    .joinToString("") { it.first().uppercase() }
                                    .ifEmpty { "S" }
                                Text(
                                    text = initials,
                                    style = MaterialTheme.typography.headlineMedium,
                                    color = Color.White
                                )
                            }
                        }
                        Spacer(modifier = Modifier.width(14.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = profile.name.ifBlank { "Student" },
                                style = MaterialTheme.typography.headlineMedium,
                                color = smart.onHero
                            )
                            if (profile.collegeName.isNotBlank()) {
                                Text(
                                    text = profile.collegeName,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = smart.onHeroMuted
                                )
                            }
                            val academicLine = listOfNotNull(
                                profile.course.takeIf { it.isNotBlank() },
                                profile.semester.takeIf { it.isNotBlank() }
                            ).joinToString(" • ")
                            if (academicLine.isNotBlank()) {
                                Text(
                                    text = academicLine,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = smart.onHeroMuted
                                )
                            }
                        }
                        TextButton(
                            onClick = { showEditProfileDialog = true },
                            modifier = Modifier.testTag("edit_profile_button")
                        ) {
                            Icon(Icons.Outlined.Edit, contentDescription = null, tint = Color.White, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Edit", color = Color.White)
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Surface(
                            modifier = Modifier.weight(1f),
                            color = Color.White.copy(alpha = 0.14f),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Column(modifier = Modifier.padding(10.dp)) {
                                Text("Monthly Budget", style = MaterialTheme.typography.labelSmall, color = smart.onHeroMuted)
                                Text(
                                    text = CurrencyFormatter.format(profile.monthlyBudget, state.currency),
                                    style = MaterialTheme.typography.titleMedium,
                                    color = Color.White
                                )
                            }
                        }
                        Surface(
                            modifier = Modifier.weight(1f),
                            color = Color.White.copy(alpha = 0.14f),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Column(modifier = Modifier.padding(10.dp)) {
                                Text("Daily Study Goal", style = MaterialTheme.typography.labelSmall, color = smart.onHeroMuted)
                                Text(
                                    text = "${profile.dailyStudyTargetHours} hrs/day",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = Color.White
                                )
                            }
                        }
                    }
                }
            }

            // Tools shortcuts
            item { SectionHeader("Academic Tools") }
            item {
                ElevatedSurfaceCard {
                    SettingsRowItem(
                        icon = Icons.Outlined.MenuBook,
                        title = "Study Planner",
                        subtitle = "Subjects, daily targets, assignments & exam schedules",
                        onClick = onNavigateStudyPlanner
                    )
                    HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))
                    SettingsRowItem(
                        icon = Icons.Outlined.AutoGraph,
                        title = "Smart Insights",
                        subtitle = "Real spending, attendance & productivity report",
                        onClick = onNavigateInsights
                    )
                }
            }

            // Appearance & Currency
            item { SectionHeader("Appearance & Preferences") }
            item {
                ElevatedSurfaceCard {
                    Text("Theme Mode", style = MaterialTheme.typography.titleSmall)
                    Spacer(modifier = Modifier.height(8.dp))
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        ThemeMode.entries.forEach { mode ->
                            FilterChip(
                                selected = state.preferences.themeMode == mode,
                                onClick = { onSetThemeMode(mode) },
                                label = { Text(mode.label) },
                                modifier = Modifier.testTag("theme_${mode.name.lowercase()}")
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(14.dp))
                    Text("Currency", style = MaterialTheme.typography.titleSmall)
                    Spacer(modifier = Modifier.height(8.dp))
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        CurrencyOption.entries.forEach { option ->
                            FilterChip(
                                selected = state.currency == option,
                                onClick = { onSetCurrency(option) },
                                label = { Text("${option.symbol} ${option.code}") }
                            )
                        }
                    }
                }
            }

            // Data Backup, Export & Reset
            item { SectionHeader("Local Data & Backup") }
            item {
                ElevatedSurfaceCard {
                    SettingsRowItem(
                        icon = Icons.Outlined.Backup,
                        title = "Export Full Backup (JSON)",
                        subtitle = "Save profile, expenses, attendance, routine & study data",
                        onClick = { exportJsonLauncher.launch("smart_student_backup.json") }
                    )
                    HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))
                    SettingsRowItem(
                        icon = Icons.Outlined.Restore,
                        title = "Restore from Backup (JSON)",
                        subtitle = "Import a previously saved Smart Student backup file",
                        onClick = { importJsonLauncher.launch(arrayOf("application/json", "*/*")) }
                    )
                    HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))
                    SettingsRowItem(
                        icon = Icons.Outlined.TableChart,
                        title = "Export Expenses Report (CSV)",
                        subtitle = "Spreadsheet-ready log of all recorded expenses",
                        onClick = { exportExpensesCsvLauncher.launch("smart_student_expenses.csv") }
                    )
                    HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))
                    SettingsRowItem(
                        icon = Icons.Outlined.Description,
                        title = "Export Attendance Summary (CSV)",
                        subtitle = "Subject-wise attended, missed & 75% recovery table",
                        onClick = { exportAttendanceCsvLauncher.launch("smart_student_attendance.csv") }
                    )
                    HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))
                    SettingsRowItem(
                        icon = Icons.Outlined.DeleteForever,
                        title = "Reset All Local Data",
                        subtitle = "Permanently clears all records on this device",
                        tint = smart.danger,
                        onClick = { showResetConfirmDialog = true }
                    )
                }
            }

            item { Spacer(modifier = Modifier.height(16.dp)) }
        }
    }

    if (showEditProfileDialog) {
        ProfileEditDialog(
            initial = profile,
            currency = state.currency,
            onDismiss = { showEditProfileDialog = false },
            onSave = { updated ->
                onUpdateProfile(updated)
                showEditProfileDialog = false
            }
        )
    }

    if (showResetConfirmDialog) {
        AlertDialog(
            onDismissRequest = { showResetConfirmDialog = false },
            title = { Text("Reset All Data?") },
            text = {
                Text("This will permanently erase your local profile, expenses, attendance logs, daily routines, and study records. Consider exporting a JSON backup first.")
            },
            confirmButton = {
                Button(
                    onClick = {
                        showResetConfirmDialog = false
                        onResetAllData()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = smart.danger, contentColor = Color.White)
                ) { Text("Reset Everything") }
            },
            dismissButton = {
                TextButton(onClick = { showResetConfirmDialog = false }) { Text("Cancel") }
            }
        )
    }
}

@Composable
private fun SettingsRowItem(
    icon: ImageVector,
    title: String,
    subtitle: String,
    tint: Color = MaterialTheme.colorScheme.secondary,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 8.dp, horizontal = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(imageVector = icon, contentDescription = null, tint = tint, modifier = Modifier.size(22.dp))
        Spacer(modifier = Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                color = if (tint == LocalSmartColors.current.danger) tint else MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Icon(
            imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun ProfileEditDialog(
    initial: StudentProfileEntity,
    currency: CurrencyOption,
    onDismiss: () -> Unit,
    onSave: (StudentProfileEntity) -> Unit
) {
    var name by remember { mutableStateOf(initial.name) }
    var college by remember { mutableStateOf(initial.collegeName) }
    var course by remember { mutableStateOf(initial.course) }
    var semester by remember { mutableStateOf(initial.semester) }
    var budgetText by remember { mutableStateOf(initial.monthlyBudget.toString()) }
    var studyTargetText by remember { mutableStateOf(initial.dailyStudyTargetHours.toString()) }
    var error by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Edit Student Profile") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it; error = null },
                    label = { Text("Student Name *") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = college,
                    onValueChange = { college = it },
                    label = { Text("College Name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = course,
                    onValueChange = { course = it },
                    label = { Text("Course") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = semester,
                    onValueChange = { semester = it },
                    label = { Text("Semester") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = budgetText,
                    onValueChange = { budgetText = it; error = null },
                    label = { Text("Monthly Budget (${currency.symbol})") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = studyTargetText,
                    onValueChange = { studyTargetText = it },
                    label = { Text("Daily Study Goal (hrs)") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier.fillMaxWidth()
                )
                error?.let { Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall) }
            }
        },
        confirmButton = {
            Button(onClick = {
                val budget = budgetText.trim().toDoubleOrNull()
                val studyHrs = studyTargetText.trim().toDoubleOrNull() ?: 3.0
                when {
                    name.trim().isEmpty() -> error = "Name cannot be empty"
                    budget == null || budget < 0.0 -> error = "Enter a valid monthly budget"
                    else -> onSave(
                        initial.copy(
                            name = name.trim(),
                            collegeName = college.trim(),
                            course = course.trim(),
                            semester = semester.trim(),
                            monthlyBudget = budget,
                            dailyStudyTargetHours = studyHrs.coerceIn(0.5, 16.0),
                            onboardingCompleted = true
                        )
                    )
                }
            }) { Text("Save") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}
