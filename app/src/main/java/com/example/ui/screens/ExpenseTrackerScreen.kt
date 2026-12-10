package com.example.ui.screens

import androidx.compose.foundation.background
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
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
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.local.ExpenseEntity
import com.example.data.model.CurrencyOption
import com.example.data.model.ExpenseCategory
import com.example.data.model.PaymentMethod
import com.example.domain.CurrencyFormatter
import com.example.domain.DateTimeUtils
import com.example.ui.components.BarChartPoint
import com.example.ui.components.CategoryDonutChart
import com.example.ui.components.DonutSlice
import com.example.ui.components.ElevatedSurfaceCard
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.HeroGradientCard
import com.example.ui.components.InteractiveBarChart
import com.example.ui.components.SectionHeader
import com.example.ui.components.categoryColor
import com.example.ui.components.categoryIcon
import com.example.ui.theme.LocalSmartColors
import com.example.ui.viewmodel.AppUiState
import java.util.Calendar

@Composable
fun ExpenseTrackerScreen(
    state: AppUiState,
    selectedMonth: Pair<Int, Int>,
    selectedCategory: ExpenseCategory?,
    searchQuery: String,
    onShiftMonth: (Int) -> Unit,
    onSelectCategory: (ExpenseCategory?) -> Unit,
    onSearchChange: (String) -> Unit,
    onSaveExpense: (ExpenseEntity) -> Unit,
    onDeleteExpense: (ExpenseEntity) -> Unit,
    onUpdateBudget: (Double) -> Unit
) {
    var showExpenseDialog by remember { mutableStateOf(false) }
    var editingExpense by remember { mutableStateOf<ExpenseEntity?>(null) }
    var showBudgetDialog by remember { mutableStateOf(false) }

    val smart = LocalSmartColors.current
    val (year, month) = selectedMonth
    val (monthStart, monthEnd) = DateTimeUtils.monthBoundsMillis(year, month)
    val monthExpenses = state.expenses.filter { it.timestampMillis in monthStart until monthEnd }
    val monthTotal = monthExpenses.sumOf { it.amount }
    val budget = state.monthlyBudget
    val remaining = budget - monthTotal
    val usageRatio = if (budget > 0.0) (monthTotal / budget).toFloat().coerceIn(0f, 1f) else 0f

    val todayStart = DateTimeUtils.todayStartMillis()
    val weekStart = DateTimeUtils.currentWeekStartMillis()
    val todaySpend = state.expenses.filter { it.timestampMillis >= todayStart }.sumOf { it.amount }
    val weekSpend = state.expenses.filter { it.timestampMillis >= weekStart }.sumOf { it.amount }

    val filteredExpenses = monthExpenses.filter { e ->
        val matchesCategory = selectedCategory == null || ExpenseCategory.fromName(e.category) == selectedCategory
        val matchesSearch = searchQuery.isBlank() ||
            e.title.contains(searchQuery, ignoreCase = true) ||
            e.notes.contains(searchQuery, ignoreCase = true)
        matchesCategory && matchesSearch
    }

    val categorySlices = ExpenseCategory.entries.mapNotNull { cat ->
        val sum = monthExpenses.filter { ExpenseCategory.fromName(it.category) == cat }.sumOf { it.amount }
        if (sum > 0.0) {
            DonutSlice(
                label = cat.label,
                value = sum,
                color = categoryColor(cat),
                formattedValue = CurrencyFormatter.format(sum, state.currency)
            )
        } else null
    }.sortedByDescending { it.value }

    // 4-week breakdown inside selected month
    val weekPoints = (0..3).map { weekIdx ->
        val dayStart = weekIdx * 7 + 1
        val dayEnd = if (weekIdx == 3) 31 else (weekIdx + 1) * 7
        val sum = monthExpenses.filter { e ->
            val cal = Calendar.getInstance().apply { timeInMillis = e.timestampMillis }
            val dom = cal.get(Calendar.DAY_OF_MONTH)
            dom in dayStart..dayEnd
        }.sumOf { it.amount }
        BarChartPoint(
            label = "W${weekIdx + 1}",
            value = sum.toFloat(),
            detailText = CurrencyFormatter.format(sum, state.currency)
        )
    }

    Scaffold(
        floatingActionButton = {
            FloatingActionButton(
                onClick = {
                    editingExpense = null
                    showExpenseDialog = true
                },
                containerColor = MaterialTheme.colorScheme.secondary,
                contentColor = Color.White,
                modifier = Modifier.testTag("add_expense_fab")
            ) {
                Icon(Icons.Filled.Add, contentDescription = "Add expense")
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
                            IconButton(onClick = { onShiftMonth(-1) }) {
                                Icon(
                                    Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                                    contentDescription = "Previous month",
                                    tint = smart.onHero
                                )
                            }
                            Text(
                                text = DateTimeUtils.formatMonthYear(year, month),
                                style = MaterialTheme.typography.titleLarge,
                                color = smart.onHero
                            )
                            IconButton(onClick = { onShiftMonth(1) }) {
                                Icon(
                                    Icons.AutoMirrored.Filled.KeyboardArrowRight,
                                    contentDescription = "Next month",
                                    tint = smart.onHero
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = "Monthly Spending",
                            style = MaterialTheme.typography.labelLarge,
                            color = smart.onHeroMuted
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.Bottom,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = CurrencyFormatter.format(monthTotal, state.currency),
                                style = MaterialTheme.typography.displayMedium,
                                color = smart.onHero
                            )
                            TextButton(onClick = { showBudgetDialog = true }) {
                                Text(
                                    text = if (budget > 0) "Budget: ${CurrencyFormatter.format(budget, state.currency)}" else "Set Budget",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = Color.White
                                )
                            }
                        }

                        if (budget > 0) {
                            Spacer(modifier = Modifier.height(8.dp))
                            LinearProgressIndicator(
                                progress = { usageRatio },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(8.dp)
                                    .clip(RoundedCornerShape(50)),
                                color = when {
                                    monthTotal > budget -> smart.danger
                                    usageRatio >= 0.8f -> smart.warning
                                    else -> Color.White
                                },
                                trackColor = Color.White.copy(alpha = 0.22f),
                                strokeCap = StrokeCap.Round
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = if (remaining >= 0) {
                                    "Remaining balance: ${CurrencyFormatter.format(remaining, state.currency)}"
                                } else {
                                    "Budget exceeded by ${CurrencyFormatter.format(-remaining, state.currency)}"
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = smart.onHeroMuted
                            )
                        }

                        Spacer(modifier = Modifier.height(14.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Surface(
                                modifier = Modifier.weight(1f),
                                color = Color.White.copy(alpha = 0.14f),
                                shape = RoundedCornerShape(14.dp)
                            ) {
                                Column(modifier = Modifier.padding(10.dp)) {
                                    Text("Today", style = MaterialTheme.typography.labelSmall, color = smart.onHeroMuted)
                                    Text(
                                        CurrencyFormatter.format(todaySpend, state.currency),
                                        style = MaterialTheme.typography.titleMedium,
                                        color = Color.White
                                    )
                                }
                            }
                            Surface(
                                modifier = Modifier.weight(1f),
                                color = Color.White.copy(alpha = 0.14f),
                                shape = RoundedCornerShape(14.dp)
                            ) {
                                Column(modifier = Modifier.padding(10.dp)) {
                                    Text("This Week", style = MaterialTheme.typography.labelSmall, color = smart.onHeroMuted)
                                    Text(
                                        CurrencyFormatter.format(weekSpend, state.currency),
                                        style = MaterialTheme.typography.titleMedium,
                                        color = Color.White
                                    )
                                }
                            }
                        }
                    }
                }

                // Budget Warning Banner
                if (budget > 0 && usageRatio >= 0.8f) {
                    item {
                        val exceeded = monthTotal > budget
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = if (exceeded) smart.dangerContainer else smart.warningContainer,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.WarningAmber,
                                    contentDescription = "Budget warning",
                                    tint = if (exceeded) smart.danger else smart.warning
                                )
                                Spacer(modifier = Modifier.width(10.dp))
                                Text(
                                    text = if (exceeded) {
                                        "You have exceeded your monthly budget by ${CurrencyFormatter.format(monthTotal - budget, state.currency)}."
                                    } else {
                                        "Heads up: You have used ${(usageRatio * 100).toInt()}% of your monthly budget."
                                    },
                                    style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                                    color = if (exceeded) smart.danger else smart.warning
                                )
                            }
                        }
                    }
                }

                // Category Donut & Monthly Weekly Chart
                if (monthExpenses.isNotEmpty()) {
                    item {
                        ElevatedSurfaceCard {
                            Text(
                                text = "Category-Wise Spending",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Spacer(modifier = Modifier.height(14.dp))
                            CategoryDonutChart(
                                slices = categorySlices,
                                centerTitle = CurrencyFormatter.format(monthTotal, state.currency),
                                centerSubtitle = "${monthExpenses.size} items"
                            )
                        }
                    }

                    item {
                        ElevatedSurfaceCard {
                            Text(
                                text = "Weekly Spending Trend",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Spacer(modifier = Modifier.height(10.dp))
                            InteractiveBarChart(
                                points = weekPoints,
                                barColor = MaterialTheme.colorScheme.secondary,
                                highlightColor = MaterialTheme.colorScheme.primary,
                                height = 132.dp
                            )
                        }
                    }
                }

                // Search & Category Filter
                item {
                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = onSearchChange,
                        placeholder = { Text("Search expenses or notes...") },
                        leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null) },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                item {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        item {
                            FilterChip(
                                selected = selectedCategory == null,
                                onClick = { onSelectCategory(null) },
                                label = { Text("All") }
                            )
                        }
                        items(ExpenseCategory.entries) { cat ->
                            FilterChip(
                                selected = selectedCategory == cat,
                                onClick = {
                                    onSelectCategory(if (selectedCategory == cat) null else cat)
                                },
                                label = { Text(cat.label) }
                            )
                        }
                    }
                }

                item {
                    SectionHeader(title = "Transactions (${filteredExpenses.size})")
                }

                if (filteredExpenses.isEmpty()) {
                    item {
                        EmptyStateCard(
                            icon = Icons.Outlined.AccountBalanceWallet,
                            title = if (monthExpenses.isEmpty()) "No expenses recorded this month" else "No matching expenses",
                            subtitle = if (monthExpenses.isEmpty()) {
                                "Tap the + button to log food, travel, books, hostel rent, or college fees."
                            } else {
                                "Try clearing your search or category filter."
                            },
                            actionLabel = "Add Expense",
                            onActionClick = {
                                editingExpense = null
                                showExpenseDialog = true
                            }
                        )
                    }
                } else {
                    items(filteredExpenses, key = { it.id }) { expense ->
                        val cat = ExpenseCategory.fromName(expense.category)
                        val pay = PaymentMethod.fromName(expense.paymentMethod)
                        val cColor = categoryColor(cat)
                        ElevatedSurfaceCard(
                            onClick = {
                                editingExpense = expense
                                showExpenseDialog = true
                            }
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Surface(
                                    shape = CircleShape,
                                    color = cColor.copy(alpha = 0.14f),
                                    modifier = Modifier.size(44.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = categoryIcon(cat),
                                            contentDescription = cat.label,
                                            tint = cColor,
                                            modifier = Modifier.size(22.dp)
                                        )
                                    }
                                }
                                Spacer(modifier = Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = expense.title,
                                        style = MaterialTheme.typography.titleMedium,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = "${cat.label} • ${pay.label} • ${DateTimeUtils.formatDateTime(expense.timestampMillis)}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    if (expense.notes.isNotBlank()) {
                                        Text(
                                            text = expense.notes,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                                Column(horizontalAlignment = Alignment.End) {
                                    Text(
                                        text = CurrencyFormatter.format(expense.amount, state.currency),
                                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Row {
                                        IconButton(
                                            onClick = {
                                                editingExpense = expense
                                                showExpenseDialog = true
                                            },
                                            modifier = Modifier.size(34.dp)
                                        ) {
                                            Icon(
                                                Icons.Outlined.Edit,
                                                contentDescription = "Edit expense",
                                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                                modifier = Modifier.size(18.dp)
                                            )
                                        }
                                        IconButton(
                                            onClick = { onDeleteExpense(expense) },
                                            modifier = Modifier.size(34.dp)
                                        ) {
                                            Icon(
                                                Icons.Outlined.DeleteOutline,
                                                contentDescription = "Delete expense",
                                                tint = smart.danger,
                                                modifier = Modifier.size(18.dp)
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

    if (showExpenseDialog) {
        ExpenseEditorDialog(
            initial = editingExpense,
            currency = state.currency,
            onDismiss = { showExpenseDialog = false },
            onSave = { expense ->
                onSaveExpense(expense)
                showExpenseDialog = false
            }
        )
    }

    if (showBudgetDialog) {
        BudgetEditDialog(
            currentBudget = budget,
            currency = state.currency,
            onDismiss = { showBudgetDialog = false },
            onSave = { newBudget ->
                onUpdateBudget(newBudget)
                showBudgetDialog = false
            }
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ExpenseEditorDialog(
    initial: ExpenseEntity?,
    currency: CurrencyOption,
    onDismiss: () -> Unit,
    onSave: (ExpenseEntity) -> Unit
) {
    var title by remember { mutableStateOf(initial?.title ?: "") }
    var amountText by remember { mutableStateOf(initial?.amount?.toString() ?: "") }
    var category by remember {
        mutableStateOf(ExpenseCategory.fromName(initial?.category ?: ExpenseCategory.FOOD.name))
    }
    var paymentMethod by remember {
        mutableStateOf(PaymentMethod.fromName(initial?.paymentMethod ?: PaymentMethod.UPI.name))
    }
    var notes by remember { mutableStateOf(initial?.notes ?: "") }
    var daysBack by remember { mutableIntStateOf(0) }
    var errorText by remember { mutableStateOf<String?>(null) }

    val baseMillis = initial?.timestampMillis ?: System.currentTimeMillis()
    val effectiveMillis = baseMillis - daysBack * 24L * 60L * 60L * 1000L

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (initial == null) "Add Expense" else "Edit Expense") },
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
                    label = { Text("Expense Title *") },
                    placeholder = { Text("e.g., Canteen Lunch") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("expense_title_input")
                )
                OutlinedTextField(
                    value = amountText,
                    onValueChange = {
                        amountText = it
                        errorText = null
                    },
                    label = { Text("Amount (${currency.symbol}) *") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("expense_amount_input")
                )

                Text("Category", style = MaterialTheme.typography.labelLarge)
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    ExpenseCategory.entries.forEach { cat ->
                        FilterChip(
                            selected = category == cat,
                            onClick = { category = cat },
                            label = { Text(cat.label, style = MaterialTheme.typography.labelSmall) }
                        )
                    }
                }

                Text("Payment Method", style = MaterialTheme.typography.labelLarge)
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    PaymentMethod.entries.forEach { pm ->
                        FilterChip(
                            selected = paymentMethod == pm,
                            onClick = { paymentMethod = pm },
                            label = { Text(pm.label, style = MaterialTheme.typography.labelSmall) }
                        )
                    }
                }

                if (initial == null) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "Date: ${DateTimeUtils.formatDateTime(effectiveMillis)}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            OutlinedButton(
                                onClick = { daysBack = (daysBack + 1).coerceAtMost(60) },
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                                modifier = Modifier.height(32.dp)
                            ) { Text("-1d", style = MaterialTheme.typography.labelSmall) }
                            OutlinedButton(
                                onClick = { daysBack = (daysBack - 1).coerceAtLeast(0) },
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                                modifier = Modifier.height(32.dp)
                            ) { Text("+1d", style = MaterialTheme.typography.labelSmall) }
                        }
                    }
                }

                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = { Text("Notes (optional)") },
                    maxLines = 2,
                    modifier = Modifier.fillMaxWidth()
                )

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
                    val amount = amountText.trim().toDoubleOrNull()
                    when {
                        title.trim().isEmpty() -> errorText = "Please enter an expense title"
                        amount == null || amount <= 0.0 -> errorText = "Enter a valid amount greater than 0"
                        else -> onSave(
                            ExpenseEntity(
                                id = initial?.id ?: 0L,
                                title = title.trim(),
                                amount = amount,
                                category = category.name,
                                timestampMillis = effectiveMillis,
                                paymentMethod = paymentMethod.name,
                                notes = notes.trim()
                            )
                        )
                    }
                },
                modifier = Modifier.testTag("expense_save_button")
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
private fun BudgetEditDialog(
    currentBudget: Double,
    currency: CurrencyOption,
    onDismiss: () -> Unit,
    onSave: (Double) -> Unit
) {
    var budgetText by remember { mutableStateOf(if (currentBudget > 0) currentBudget.toString() else "") }
    var error by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Set Monthly Budget") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = budgetText,
                    onValueChange = {
                        budgetText = it
                        error = null
                    },
                    label = { Text("Monthly Budget (${currency.symbol})") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    isError = error != null,
                    supportingText = error?.let { msg -> { Text(msg) } },
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(onClick = {
                val parsed = budgetText.trim().toDoubleOrNull()
                if (parsed == null || parsed < 0.0) {
                    error = "Enter a valid non-negative amount"
                } else {
                    onSave(parsed)
                }
            }) { Text("Save") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}
