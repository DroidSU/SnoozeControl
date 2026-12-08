package com.snoozecontrol.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Alarm
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.EventBusy
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.FileUpload
import androidx.compose.material.icons.filled.FitnessCenter
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.PersonOutline
import androidx.compose.material.icons.filled.Repeat
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.ShoppingBag
import androidx.compose.material.icons.filled.TaskAlt
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.WorkOutline
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.snoozecontrol.model.AlarmItem
import com.snoozecontrol.model.CalendarSourceEntity
import com.snoozecontrol.model.DailyTaskItem
import com.snoozecontrol.model.TaskCategory
import com.snoozecontrol.model.TaskPriority
import com.snoozecontrol.model.TaskRepeatRule
import com.snoozecontrol.ui.theme.LocalAppDarkTheme
import com.snoozecontrol.ui.theme.SnoozeControlTheme
import com.snoozecontrol.viewmodel.PendingIcsImport
import com.snoozecontrol.viewmodel.TaskStatusFilter
import com.snoozecontrol.viewmodel.TasksUiState
import java.time.LocalDate
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle
import java.util.Locale

@Composable
fun TasksScreen(
    uiState: TasksUiState,
    onSelectDate: (LocalDate) -> Unit,
    onToggleTask: (DailyTaskItem) -> Unit,
    onQuickAddTask: (title: String, category: TaskCategory) -> Unit = { _, _ -> },
    onStatusFilterChange: (TaskStatusFilter) -> Unit = {},
    onCategoryFilterChange: (TaskCategory?) -> Unit = {},
    onImportIcsClick: () -> Unit,
    onConfirmPendingImport: (replaceExisting: Boolean) -> Unit,
    onDismissPendingImport: () -> Unit,
    onSaveManualTask: (
        taskId: Long?,
        title: String,
        description: String,
        date: LocalDate,
        startTimeMinutes: Int?,
        endTimeMinutes: Int?,
        isAllDay: Boolean,
        category: TaskCategory,
        priority: TaskPriority,
        repeatRule: TaskRepeatRule,
        linkedAlarmIds: Set<Int>
    ) -> Unit,
    onSkipTaskOccurrence: (DailyTaskItem) -> Unit = {},
    onDeleteTask: (Long) -> Unit,
    onUpdateTaskAlarmLinks: (Long, Set<Int>) -> Unit,
    onUpdateCalendarAlarmLinks: (Long, Set<Int>) -> Unit,
    onDeleteCalendarSource: (Long) -> Unit
) {
    var showTaskEditor by remember { mutableStateOf(false) }
    var editingTask by remember { mutableStateOf<DailyTaskItem?>(null) }
    var prefillTitleForEditor by remember { mutableStateOf("") }
    var linkingTask by remember { mutableStateOf<DailyTaskItem?>(null) }
    var deletingRecurringTask by remember { mutableStateOf<DailyTaskItem?>(null) }
    var showSchedulesSheet by remember { mutableStateOf(false) }
    var quickAddText by remember { mutableStateOf("") }

    val today = remember { LocalDate.now() }
    var weekAnchorDate by remember(uiState.selectedDate) {
        mutableStateOf(
            if (uiState.selectedDate.isBefore(today)) uiState.selectedDate else today
        )
    }

    Scaffold(
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        topBar = {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                color = MaterialTheme.colorScheme.surface.copy(alpha = 0.96f),
                shadowElevation = 4.dp,
                tonalElevation = 2.dp
            ) {
                Column(modifier = Modifier.statusBarsPadding()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Tasks",
                                style = MaterialTheme.typography.titleLarge.copy(
                                    fontWeight = FontWeight.Black,
                                    letterSpacing = (-0.5).sp
                                ),
                                color = MaterialTheme.colorScheme.onBackground
                            )
                            Text(
                                text = formatHeaderDate(uiState.selectedDate, today),
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.primary,
                                fontWeight = FontWeight.SemiBold
                            )
                        }

                        if (uiState.calendarSources.isNotEmpty()) {
                            Surface(
                                onClick = { showSchedulesSheet = true },
                                shape = RoundedCornerShape(12.dp),
                                color = MaterialTheme.colorScheme.secondaryContainer
                            ) {
                                Row(
                                    modifier = Modifier.padding(
                                        horizontal = 10.dp,
                                        vertical = 7.dp
                                    ),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.CalendarMonth,
                                        contentDescription = "Manage imported schedules",
                                        tint = MaterialTheme.colorScheme.onSecondaryContainer,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(
                                        text = "${uiState.calendarSources.size}",
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onSecondaryContainer
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.width(8.dp))
                        }

                        Surface(
                            onClick = onImportIcsClick,
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.primaryContainer
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                if (uiState.isImporting) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(14.dp),
                                        strokeWidth = 2.dp
                                    )
                                } else {
                                    Icon(
                                        imageVector = Icons.Default.FileUpload,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                                Spacer(modifier = Modifier.width(5.dp))
                                Text(
                                    text = "Import .ics",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                            }
                        }
                    }
                }
            }
        },
        floatingActionButton = {
            FloatingActionButton(
                onClick = {
                    editingTask = null
                    prefillTitleForEditor = ""
                    showTaskEditor = true
                },
                shape = RoundedCornerShape(24.dp),
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
                modifier = Modifier
                    .padding(12.dp)
                    .shadow(
                        elevation = 14.dp,
                        shape = RoundedCornerShape(24.dp),
                        ambientColor = MaterialTheme.colorScheme.primary,
                        spotColor = MaterialTheme.colorScheme.primary
                    )
            ) {
                Icon(
                    imageVector = Icons.Default.Add,
                    contentDescription = "New Task",
                    modifier = Modifier.size(30.dp)
                )
            }
        },
        containerColor = Color.Transparent
    ) { innerPadding ->
        val isDark = LocalAppDarkTheme.current
        val primaryContainer = MaterialTheme.colorScheme.primaryContainer
        val background = MaterialTheme.colorScheme.background
        val backgroundBrush = remember(primaryContainer, background, isDark) {
            Brush.verticalGradient(
                colors = listOf(
                    primaryContainer.copy(alpha = if (isDark) 0.65f else 0.70f),
                    primaryContainer.copy(alpha = if (isDark) 0.25f else 0.30f),
                    background
                )
            )
        }
        val alarmMap = remember(uiState.alarms) {
            uiState.alarms.associateBy { it.id }
        }
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(backgroundBrush)
        ) {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .consumeWindowInsets(innerPadding),
                contentPadding = PaddingValues(
                    start = 18.dp,
                    end = 18.dp,
                    top = innerPadding.calculateTopPadding() + 14.dp,
                    bottom = innerPadding.calculateBottomPadding() + 96.dp
                ),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                item(key = "date_strip", contentType = "date_strip") {
                    DateStripCard(
                        selectedDate = uiState.selectedDate,
                        today = today,
                        weekStartDate = weekAnchorDate,
                        datesWithTasks = uiState.datesWithTasks,
                        onSelectDate = onSelectDate,
                        onShiftWeek = { deltaDays ->
                            weekAnchorDate = weekAnchorDate.plusDays(deltaDays)
                        },
                        onJumpToday = {
                            weekAnchorDate = today
                            onSelectDate(today)
                        }
                    )
                }

                item(key = "quick_add", contentType = "quick_add") {
                    QuickAddTaskBar(
                        value = quickAddText,
                        onValueChange = { quickAddText = it },
                        placeholderDateLabel = when (uiState.selectedDate) {
                            today -> "today"
                            today.plusDays(1) -> "tomorrow"
                            else -> formatShortMonthDay(uiState.selectedDate)
                        },
                        onQuickSubmit = {
                            val trimmed = quickAddText.trim()
                            if (trimmed.isNotEmpty()) {
                                onQuickAddTask(
                                    trimmed,
                                    uiState.categoryFilter ?: TaskCategory.GENERAL
                                )
                                quickAddText = ""
                            }
                        },
                        onOpenDetailedEditor = {
                            editingTask = null
                            prefillTitleForEditor = quickAddText.trim()
                            quickAddText = ""
                            showTaskEditor = true
                        }
                    )
                }

                if (uiState.totalCount > 0) {
                    item(key = "progress_filter", contentType = "progress_filter") {
                        DayProgressAndFilterCard(
                            completedCount = uiState.completedCount,
                            pendingCount = uiState.pendingCount,
                            totalCount = uiState.totalCount,
                            statusFilter = uiState.statusFilter,
                            availableCategories = uiState.availableCategories,
                            selectedCategory = uiState.categoryFilter,
                            onStatusFilterChange = onStatusFilterChange,
                            onCategoryFilterChange = onCategoryFilterChange
                        )
                    }

                    val displayedTasks = uiState.filteredTasks
                    if (displayedTasks.isEmpty()) {
                        item(key = "filtered_empty", contentType = "filtered_empty") {
                            FilteredEmptyCard(
                                onResetFilters = {
                                    onStatusFilterChange(TaskStatusFilter.ALL)
                                    onCategoryFilterChange(null)
                                }
                            )
                        }
                    } else {
                        items(
                            items = displayedTasks,
                            key = { "${it.id}_${it.occurrenceDate}" },
                            contentType = { "task_card" }
                        ) { task ->
                            DailyTaskCard(
                                modifier = Modifier.animateItem(),
                                task = task,
                                alarmMap = alarmMap,
                                onToggleComplete = { onToggleTask(task) },
                                onEditClick = {
                                    editingTask = task
                                    prefillTitleForEditor = ""
                                    showTaskEditor = true
                                },
                                onLinkAlarmsClick = { linkingTask = task },
                                onSkipOccurrenceClick = { onSkipTaskOccurrence(task) },
                                onDeleteClick = {
                                    if (task.rrule != null && task.isManual) {
                                        deletingRecurringTask = task
                                    } else {
                                        onDeleteTask(task.id)
                                    }
                                }
                            )
                        }
                    }
                } else {
                    item(key = "empty_state", contentType = "empty_state") {
                        TasksEmptyStateCard(
                            hasImportedSchedules = uiState.calendarSources.isNotEmpty(),
                            isToday = uiState.selectedDate == today,
                            onImportIcsClick = onImportIcsClick
                        )
                    }
                }
            }
        }
    }

    if (uiState.pendingIcsImport != null) {
        ReplaceOrKeepScheduleDialog(
            pending = uiState.pendingIcsImport,
            onReplace = { onConfirmPendingImport(true) },
            onKeepBoth = { onConfirmPendingImport(false) },
            onDismiss = onDismissPendingImport
        )
    }

    if (showTaskEditor) {
        ManualTaskEditorSheet(
            initialTask = editingTask,
            initialTitle = prefillTitleForEditor,
            initialDate = editingTask?.occurrenceDate ?: uiState.selectedDate,
            alarms = uiState.alarms,
            onDismiss = {
                showTaskEditor = false
                prefillTitleForEditor = ""
            },
            onSave = { title, description, date, startMin, endMin, isAllDay, category, priority, repeatRule, linkedAlarms ->
                onSaveManualTask(
                    editingTask?.id,
                    title,
                    description,
                    date,
                    startMin,
                    endMin,
                    isAllDay,
                    category,
                    priority,
                    repeatRule,
                    linkedAlarms
                )
                showTaskEditor = false
                prefillTitleForEditor = ""
            }
        )
    }

    if (linkingTask != null) {
        val target = linkingTask!!
        LinkTaskAlarmsDialog(
            taskTitle = target.title,
            alarms = uiState.alarms,
            initialSelectedAlarmIds = target.linkedAlarmIds,
            onDismiss = { linkingTask = null },
            onConfirm = { selectedIds ->
                onUpdateTaskAlarmLinks(target.id, selectedIds)
                linkingTask = null
            }
        )
    }

    if (deletingRecurringTask != null) {
        val target = deletingRecurringTask!!
        RecurringTaskDeleteDialog(
            taskTitle = target.title,
            onSkipOnlyToday = {
                onSkipTaskOccurrence(target)
                deletingRecurringTask = null
            },
            onDeleteSeries = {
                onDeleteTask(target.id)
                deletingRecurringTask = null
            },
            onDismiss = { deletingRecurringTask = null }
        )
    }

    if (showSchedulesSheet) {
        ManageSchedulesSheet(
            sources = uiState.calendarSources,
            alarms = uiState.alarms,
            calendarAlarmLinks = uiState.calendarAlarmLinks,
            onUpdateCalendarLinks = onUpdateCalendarAlarmLinks,
            onDeleteSource = onDeleteCalendarSource,
            onImportMore = {
                showSchedulesSheet = false
                onImportIcsClick()
            },
            onDismiss = { showSchedulesSheet = false }
        )
    }
}

@Composable
private fun DateStripCard(
    selectedDate: LocalDate,
    today: LocalDate,
    weekStartDate: LocalDate,
    datesWithTasks: Set<LocalDate>,
    onSelectDate: (LocalDate) -> Unit,
    onShiftWeek: (Long) -> Unit,
    onJumpToday: () -> Unit
) {
    val days = remember(weekStartDate) {
        (0L..6L).map { weekStartDate.plusDays(it) }
    }

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(22.dp),
        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.96f),
        tonalElevation = 4.dp,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.14f))
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(
                        "Today" to (selectedDate == today),
                        "Tomorrow" to (selectedDate == today.plusDays(1))
                    ).forEach { (label, isSelected) ->
                        Surface(
                            onClick = {
                                if (label == "Today") onJumpToday()
                                else onSelectDate(today.plusDays(1))
                            },
                            shape = RoundedCornerShape(10.dp),
                            color = if (isSelected) MaterialTheme.colorScheme.primaryContainer
                            else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
                            border = BorderStroke(
                                1.dp,
                                if (isSelected) MaterialTheme.colorScheme.primary.copy(alpha = 0.4f)
                                else MaterialTheme.colorScheme.outline.copy(alpha = 0.2f)
                            )
                        ) {
                            Text(
                                text = label,
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.SemiBold,
                                color = if (isSelected) MaterialTheme.colorScheme.onPrimaryContainer
                                else MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                            )
                        }
                    }
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = { onShiftWeek(-7L) }) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                            contentDescription = "Previous week"
                        )
                    }
                    IconButton(onClick = { onShiftWeek(7L) }) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                            contentDescription = "Next week"
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(6.dp))

            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(
                    items = days,
                    key = { it.toEpochDay() },
                    contentType = { "day_pill" }
                ) { date ->
                    val isSelected = date == selectedDate
                    val isToday = date == today
                    val hasTasks = date in datesWithTasks
                    Surface(
                        onClick = { onSelectDate(date) },
                        shape = RoundedCornerShape(14.dp),
                        color = when {
                            isSelected -> MaterialTheme.colorScheme.primary
                            isToday -> MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f)
                            else -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
                        },
                        modifier = Modifier.width(50.dp)
                    ) {
                        Column(
                            modifier = Modifier.padding(vertical = 8.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(
                                text = formatShortDayOfWeek(date),
                                style = MaterialTheme.typography.labelSmall,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (isSelected) MaterialTheme.colorScheme.onPrimary
                                else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = date.dayOfMonth.toString(),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.ExtraBold,
                                color = if (isSelected) MaterialTheme.colorScheme.onPrimary
                                else MaterialTheme.colorScheme.onSurface
                            )
                            Spacer(modifier = Modifier.height(3.dp))
                            Box(
                                modifier = Modifier
                                    .size(5.dp)
                                    .clip(CircleShape)
                                    .background(
                                        when {
                                            !hasTasks -> Color.Transparent
                                            isSelected -> MaterialTheme.colorScheme.onPrimary
                                            else -> MaterialTheme.colorScheme.primary
                                        }
                                    )
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun QuickAddTaskBar(
    value: String,
    onValueChange: (String) -> Unit,
    placeholderDateLabel: String,
    onQuickSubmit: () -> Unit,
    onOpenDetailedEditor: () -> Unit
) {
    val focusManager = LocalFocusManager.current
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.96f),
        tonalElevation = 3.dp,
        border = BorderStroke(0.5.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.16f))
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 14.dp, end = 8.dp, top = 4.dp, bottom = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            OutlinedTextField(
                value = value,
                onValueChange = onValueChange,
                placeholder = {
                    Text(
                        text = "Quick add task for $placeholderDateLabel...",
                        style = MaterialTheme.typography.bodyMedium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                },
                singleLine = true,
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                keyboardActions = KeyboardActions(
                    onDone = {
                        onQuickSubmit()
                        focusManager.clearFocus()
                    }
                ),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = Color.Transparent,
                    unfocusedBorderColor = Color.Transparent,
                    focusedContainerColor = Color.Transparent,
                    unfocusedContainerColor = Color.Transparent
                ),
                modifier = Modifier.weight(1f)
            )

            IconButton(onClick = onOpenDetailedEditor) {
                Icon(
                    imageVector = Icons.Default.Tune,
                    contentDescription = "More task options",
                    tint = MaterialTheme.colorScheme.primary
                )
            }

            AnimatedVisibility(visible = value.isNotBlank()) {
                Surface(
                    onClick = {
                        onQuickSubmit()
                        focusManager.clearFocus()
                    },
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(36.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Default.Add,
                            contentDescription = "Add quick task",
                            tint = MaterialTheme.colorScheme.onPrimary,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun DayProgressAndFilterCard(
    completedCount: Int,
    pendingCount: Int,
    totalCount: Int,
    statusFilter: TaskStatusFilter,
    availableCategories: List<TaskCategory>,
    selectedCategory: TaskCategory?,
    onStatusFilterChange: (TaskStatusFilter) -> Unit,
    onCategoryFilterChange: (TaskCategory?) -> Unit
) {
    val targetProgress = if (totalCount > 0) completedCount.toFloat() / totalCount.toFloat() else 0f
    val animatedProgress by animateFloatAsState(
        targetValue = targetProgress,
        animationSpec = tween(durationMillis = 350),
        label = "dayProgress"
    )
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .animateContentSize(),
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.94f),
        border = BorderStroke(0.5.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.14f))
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = if (pendingCount == 0) "All tasks completed!" else "$pendingCount remaining today",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = "$completedCount / $totalCount",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.ExtraBold,
                    color = MaterialTheme.colorScheme.primary
                )
            }

            LinearProgressIndicator(
                progress = { animatedProgress },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(7.dp)
                    .clip(CircleShape),
                color = MaterialTheme.colorScheme.primary,
                trackColor = MaterialTheme.colorScheme.surfaceVariant
            )

            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                items(
                    items = TaskStatusFilter.entries,
                    key = { it.name },
                    contentType = { "status_chip" }
                ) { filter ->
                    val isSelected = statusFilter == filter
                    val count = when (filter) {
                        TaskStatusFilter.ALL -> totalCount
                        TaskStatusFilter.PENDING -> pendingCount
                        TaskStatusFilter.COMPLETED -> completedCount
                    }
                    FilterChip(
                        selected = isSelected,
                        onClick = { onStatusFilterChange(filter) },
                        label = {
                            Text(
                                text = "${filter.label} ($count)",
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                            )
                        }
                    )
                }

                if (availableCategories.size > 1) {
                    items(
                        items = availableCategories,
                        key = { it.name },
                        contentType = { "category_chip" }
                    ) { category ->
                        val isSelected = selectedCategory == category
                        FilterChip(
                            selected = isSelected,
                            onClick = { onCategoryFilterChange(category) },
                            leadingIcon = {
                                Icon(
                                    imageVector = categoryIcon(category),
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                            },
                            label = {
                                Text(
                                    text = category.label,
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                                )
                            }
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun DailyTaskCard(
    task: DailyTaskItem,
    alarmMap: Map<Int, AlarmItem>,
    onToggleComplete: () -> Unit,
    onEditClick: () -> Unit,
    onLinkAlarmsClick: () -> Unit,
    onSkipOccurrenceClick: () -> Unit,
    onDeleteClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    var expanded by remember(task.id) { mutableStateOf(false) }
    val contentAlpha by animateFloatAsState(
        targetValue = if (task.isCompleted) 0.72f else 1f,
        label = "taskAlpha"
    )

    val priorityColor = when (task.priority) {
        TaskPriority.HIGH -> MaterialTheme.colorScheme.error
        TaskPriority.MEDIUM -> MaterialTheme.colorScheme.primary
        TaskPriority.LOW -> MaterialTheme.colorScheme.outline
    }

    Card(
        modifier = modifier
            .fillMaxWidth()
            .shadow(
                elevation = if (task.isCompleted) 1.dp else 5.dp,
                shape = RoundedCornerShape(22.dp)
            ),
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface
        ),
        border = BorderStroke(0.5.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.14f)),
        onClick = { expanded = !expanded }
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(IntrinsicSize.Min)
                .animateContentSize()
        ) {
            Box(
                modifier = Modifier
                    .width(5.dp)
                    .fillMaxHeight()
                    .background(
                        if (task.isCompleted) {
                            MaterialTheme.colorScheme.outline.copy(alpha = 0.3f)
                        } else {
                            priorityColor
                        }
                    )
            )

            Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(start = 10.dp, end = 14.dp, top = 14.dp, bottom = 14.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.Top
                ) {
                    Checkbox(
                        checked = task.isCompleted,
                        onCheckedChange = { onToggleComplete() },
                        modifier = Modifier.padding(top = 2.dp)
                    )

                    Spacer(modifier = Modifier.width(6.dp))

                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .graphicsLayer { alpha = contentAlpha }
                    ) {
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            // Category chip
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.75f)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        imageVector = categoryIcon(task.category),
                                        contentDescription = null,
                                        modifier = Modifier.size(12.dp),
                                        tint = MaterialTheme.colorScheme.onSecondaryContainer
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(
                                        text = task.category.label,
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onSecondaryContainer
                                    )
                                }
                            }

                            // Time badge
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = if (task.isAllDay) {
                                    MaterialTheme.colorScheme.surfaceVariant
                                } else {
                                    MaterialTheme.colorScheme.primaryContainer
                                }
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Schedule,
                                        contentDescription = null,
                                        modifier = Modifier.size(12.dp),
                                        tint = if (task.isAllDay) {
                                            MaterialTheme.colorScheme.onSurfaceVariant
                                        } else {
                                            MaterialTheme.colorScheme.onPrimaryContainer
                                        }
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(
                                        text = task.formattedTimeRange(),
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = if (task.isAllDay) {
                                            MaterialTheme.colorScheme.onSurfaceVariant
                                        } else {
                                            MaterialTheme.colorScheme.onPrimaryContainer
                                        }
                                    )
                                }
                            }

                            // Repeat badge
                            if (!task.repeatSummary.isNullOrBlank()) {
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = MaterialTheme.colorScheme.surfaceVariant
                                ) {
                                    Row(
                                        modifier = Modifier.padding(
                                            horizontal = 8.dp,
                                            vertical = 3.dp
                                        ),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Repeat,
                                            contentDescription = null,
                                            modifier = Modifier.size(12.dp),
                                            tint = MaterialTheme.colorScheme.primary
                                        )
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text(
                                            text = task.repeatSummary!!,
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.SemiBold,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                    }
                                }
                            }

                            // High priority badge
                            if (task.priority == TaskPriority.HIGH && !task.isCompleted) {
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = MaterialTheme.colorScheme.errorContainer
                                ) {
                                    Row(
                                        modifier = Modifier.padding(
                                            horizontal = 8.dp,
                                            vertical = 3.dp
                                        ),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Flag,
                                            contentDescription = null,
                                            modifier = Modifier.size(12.dp),
                                            tint = MaterialTheme.colorScheme.onErrorContainer
                                        )
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text(
                                            text = "High",
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.onErrorContainer
                                        )
                                    }
                                }
                            }

                            // Calendar source badge (only for imported .ics items)
                            if (!task.sourceName.isNullOrBlank()) {
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = MaterialTheme.colorScheme.surfaceVariant
                                ) {
                                    Text(
                                        text = task.sourceName,
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.SemiBold,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.padding(
                                            horizontal = 8.dp,
                                            vertical = 3.dp
                                        )
                                    )
                                }
                            }

                            // Linked alarm badge
                            if (task.linkedAlarmIds.isNotEmpty()) {
                                val alarmLabel = task.linkedAlarmIds
                                    .mapNotNull { alarmMap[it]?.displayTime }
                                    .joinToString(", ")
                                    .ifBlank { "${task.linkedAlarmIds.size} alarm" }
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = MaterialTheme.colorScheme.tertiaryContainer
                                ) {
                                    Row(
                                        modifier = Modifier.padding(
                                            horizontal = 8.dp,
                                            vertical = 3.dp
                                        ),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Alarm,
                                            contentDescription = null,
                                            modifier = Modifier.size(12.dp),
                                            tint = MaterialTheme.colorScheme.onTertiaryContainer
                                        )
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text(
                                            text = alarmLabel,
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.onTertiaryContainer
                                        )
                                    }
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(6.dp))

                        Text(
                            text = task.title,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            textDecoration = if (task.isCompleted) TextDecoration.LineThrough else TextDecoration.None,
                            color = MaterialTheme.colorScheme.onSurface
                        )

                        if (!expanded && task.description.isNotBlank()) {
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = task.description.lineSequence().firstOrNull().orEmpty(),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    Icon(
                        imageVector = if (expanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                        contentDescription = if (expanded) "Collapse" else "Expand",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(top = 8.dp)
                    )
                }

                AnimatedVisibility(visible = expanded) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 48.dp, end = 2.dp, top = 8.dp)
                    ) {
                        if (!task.location.isNullOrBlank()) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Default.LocationOn,
                                    contentDescription = null,
                                    modifier = Modifier.size(14.dp),
                                    tint = MaterialTheme.colorScheme.primary
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = task.location,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.primary,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                            Spacer(modifier = Modifier.height(6.dp))
                        }

                        if (task.description.isNotBlank()) {
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = task.description,
                                    style = MaterialTheme.typography.bodySmall.copy(lineHeight = 19.sp),
                                    color = MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.padding(12.dp)
                                )
                            }
                            Spacer(modifier = Modifier.height(10.dp))
                        }

                        FlowRow(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.End,
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            if (alarmMap.isNotEmpty()) {
                                TextButton(onClick = onLinkAlarmsClick) {
                                    Icon(
                                        imageVector = Icons.Default.Link,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("Link Alarm")
                                }
                            }

                            if (task.isManual) {
                                TextButton(onClick = onEditClick) {
                                    Icon(
                                        imageVector = Icons.Default.Edit,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("Edit")
                                }
                            }

                            if (task.rrule != null) {
                                TextButton(onClick = onSkipOccurrenceClick) {
                                    Icon(
                                        imageVector = Icons.Default.EventBusy,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("Skip Day")
                                }
                            }

                            TextButton(onClick = onDeleteClick) {
                                Icon(
                                    imageVector = Icons.Default.Delete,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp),
                                    tint = MaterialTheme.colorScheme.error
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Delete", color = MaterialTheme.colorScheme.error)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun FilteredEmptyCard(
    onResetFilters: () -> Unit
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(22.dp),
        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.94f),
        border = BorderStroke(0.5.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.14f))
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp, vertical = 26.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = "No tasks match the active filter",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = "Clear filters to view everything scheduled for this day.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(14.dp))
            OutlinedButton(onClick = onResetFilters) {
                Text("Show All Tasks")
            }
        }
    }
}

@Composable
private fun TasksEmptyStateCard(
    hasImportedSchedules: Boolean,
    isToday: Boolean,
    onImportIcsClick: () -> Unit
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 6.dp),
        shape = RoundedCornerShape(24.dp),
        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.94f),
        border = BorderStroke(0.5.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.14f))
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp, vertical = 30.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Surface(
                modifier = Modifier.size(72.dp),
                shape = CircleShape,
                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f)
            ) {
                Icon(
                    imageVector = Icons.Default.TaskAlt,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.padding(18.dp)
                )
            }
            Spacer(modifier = Modifier.height(16.dp))
            Text(
                text = when {
                    hasImportedSchedules -> "No tasks scheduled for this day"
                    isToday -> "Your day is clear"
                    else -> "Nothing scheduled yet"
                },
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = if (hasImportedSchedules) {
                    "Add a task above, set a recurring habit, or check another date."
                } else {
                    "Add to-dos, work deadlines, study goals, daily habits, or import an .ics calendar schedule."
                },
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(20.dp))
            OutlinedButton(onClick = onImportIcsClick) {
                Icon(
                    imageVector = Icons.Default.FileUpload,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text("Import .ics")
            }
        }
    }
}

@Composable
private fun ReplaceOrKeepScheduleDialog(
    pending: PendingIcsImport,
    onReplace: () -> Unit,
    onKeepBoth: () -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Schedule Already Exists") },
        text = {
            Text(
                "“${pending.calendarName}” (${pending.eventCount} events) is ready to import. " +
                        "Do you want to replace your existing imported schedule or keep both?"
            )
        },
        confirmButton = {
            Button(onClick = onReplace) {
                Text("Replace Existing")
            }
        },
        dismissButton = {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                TextButton(onClick = onDismiss) {
                    Text("Cancel")
                }
                OutlinedButton(onClick = onKeepBoth) {
                    Text("Keep Both")
                }
            }
        }
    )
}

@Composable
private fun RecurringTaskDeleteDialog(
    taskTitle: String,
    onSkipOnlyToday: () -> Unit,
    onDeleteSeries: () -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Remove Repeating Task") },
        text = {
            Text(
                "“$taskTitle” is a repeating task. Do you want to skip only this date or delete the entire series?"
            )
        },
        confirmButton = {
            Button(onClick = onDeleteSeries) {
                Text("Delete Series")
            }
        },
        dismissButton = {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                TextButton(onClick = onDismiss) {
                    Text("Cancel")
                }
                OutlinedButton(onClick = onSkipOnlyToday) {
                    Text("Skip This Day")
                }
            }
        }
    )
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
private fun ManualTaskEditorSheet(
    initialTask: DailyTaskItem?,
    initialTitle: String,
    initialDate: LocalDate,
    alarms: List<AlarmItem>,
    onDismiss: () -> Unit,
    onSave: (
        title: String,
        description: String,
        date: LocalDate,
        startTimeMinutes: Int?,
        endTimeMinutes: Int?,
        isAllDay: Boolean,
        category: TaskCategory,
        priority: TaskPriority,
        repeatRule: TaskRepeatRule,
        linkedAlarmIds: Set<Int>
    ) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var title by remember { mutableStateOf(initialTask?.title ?: initialTitle) }
    var description by remember { mutableStateOf(initialTask?.description.orEmpty()) }
    var selectedDate by remember { mutableStateOf(initialDate) }
    var selectedCategory by remember {
        mutableStateOf(
            initialTask?.category ?: TaskCategory.GENERAL
        )
    }
    var selectedPriority by remember {
        mutableStateOf(
            initialTask?.priority ?: TaskPriority.MEDIUM
        )
    }
    var selectedRepeat by remember { mutableStateOf(TaskRepeatRule.fromRRule(initialTask?.rrule)) }
    var isAllDay by remember { mutableStateOf(initialTask?.isAllDay ?: true) }
    var startMinutes by remember { mutableStateOf(initialTask?.startTimeMinutes ?: (9 * 60)) }
    var hasEndTime by remember { mutableStateOf(initialTask?.endTimeMinutes != null) }
    var endMinutes by remember { mutableStateOf(initialTask?.endTimeMinutes ?: (10 * 60)) }
    var selectedAlarmIds by remember { mutableStateOf(initialTask?.linkedAlarmIds ?: emptySet()) }
    var pickerTarget by remember { mutableStateOf<TimePickerTarget?>(null) }

    val today = remember { LocalDate.now() }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Text(
                text = if (initialTask == null) "New Task" else "Edit Task",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.ExtraBold
            )

            OutlinedTextField(
                value = title,
                onValueChange = { title = it },
                label = { Text("Task title") },
                placeholder = { Text("e.g., Team standup, Buy groceries, Read 20 pages") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            OutlinedTextField(
                value = description,
                onValueChange = { description = it },
                label = { Text("Notes or details (optional)") },
                minLines = 2,
                maxLines = 5,
                modifier = Modifier.fillMaxWidth()
            )

            // Category selector
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = "Category",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    TaskCategory.entries.forEach { category ->
                        val isSelected = selectedCategory == category
                        FilterChip(
                            selected = isSelected,
                            onClick = { selectedCategory = category },
                            leadingIcon = {
                                Icon(
                                    imageVector = categoryIcon(category),
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                            },
                            label = { Text(category.label) }
                        )
                    }
                }
            }

            // Priority selector
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = "Priority",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f))
                        .padding(4.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    TaskPriority.entries.forEach { priority ->
                        val isSelected = selectedPriority == priority
                        Surface(
                            onClick = { selectedPriority = priority },
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(10.dp),
                            color = if (isSelected) {
                                MaterialTheme.colorScheme.surface
                            } else {
                                Color.Transparent
                            },
                            shadowElevation = if (isSelected) 2.dp else 0.dp
                        ) {
                            Text(
                                text = priority.label,
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                color = when {
                                    isSelected && priority == TaskPriority.HIGH -> MaterialTheme.colorScheme.error
                                    isSelected -> MaterialTheme.colorScheme.onSurface
                                    else -> MaterialTheme.colorScheme.onSurfaceVariant
                                },
                                textAlign = TextAlign.Center,
                                modifier = Modifier.padding(vertical = 9.dp)
                            )
                        }
                    }
                }
            }

            // Date selector row
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = "Start Date",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(
                            selected = selectedDate == today,
                            onClick = { selectedDate = today },
                            label = { Text("Today") }
                        )
                        FilterChip(
                            selected = selectedDate == today.plusDays(1),
                            onClick = { selectedDate = today.plusDays(1) },
                            label = { Text("Tomorrow") }
                        )
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(onClick = { selectedDate = selectedDate.minusDays(1) }) {
                            Icon(
                                Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                                contentDescription = "Previous day"
                            )
                        }
                        Text(
                            text = formatShortMonthDay(selectedDate),
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold
                        )
                        IconButton(onClick = { selectedDate = selectedDate.plusDays(1) }) {
                            Icon(
                                Icons.AutoMirrored.Filled.KeyboardArrowRight,
                                contentDescription = "Next day"
                            )
                        }
                    }
                }
            }

            // Repeat selector
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = "Repeat",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    TaskRepeatRule.entries.forEach { rule ->
                        FilterChip(
                            selected = selectedRepeat == rule,
                            onClick = { selectedRepeat = rule },
                            leadingIcon = if (rule != TaskRepeatRule.ONCE) {
                                {
                                    Icon(
                                        imageVector = Icons.Default.Repeat,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            } else null,
                            label = { Text(rule.label) }
                        )
                    }
                }
            }

            // All-day & Time selector
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column {
                    Text(
                        text = "All Day",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = if (isAllDay) {
                            "No fixed clock time"
                        } else if (hasEndTime && endMinutes > startMinutes) {
                            "${formatMinutesText(startMinutes)} – ${formatMinutesText(endMinutes)}"
                        } else {
                            "Starts at ${formatMinutesText(startMinutes)}"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Switch(
                    checked = isAllDay,
                    onCheckedChange = { isAllDay = it }
                )
            }

            if (!isAllDay) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = { pickerTarget = TimePickerTarget.START },
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(
                            Icons.Default.Schedule,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Start: ${formatMinutesText(startMinutes)}")
                    }

                    OutlinedButton(
                        onClick = {
                            if (!hasEndTime) {
                                endMinutes = (startMinutes + 60).coerceAtMost(23 * 60 + 59)
                                hasEndTime = true
                            }
                            pickerTarget = TimePickerTarget.END
                        },
                        modifier = Modifier.weight(1f)
                    ) {
                        Text(
                            if (hasEndTime) "End: ${formatMinutesText(endMinutes)}" else "+ End Time"
                        )
                    }
                }
            }

            // Optional alarm linking
            if (alarms.isNotEmpty()) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = "Link to Alarms (Optional)",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "Linked tasks are highlighted in that alarm's Morning Briefing.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        alarms.forEach { alarm ->
                            val selected = alarm.id in selectedAlarmIds
                            FilterChip(
                                selected = selected,
                                onClick = {
                                    selectedAlarmIds = if (selected) {
                                        selectedAlarmIds - alarm.id
                                    } else {
                                        selectedAlarmIds + alarm.id
                                    }
                                },
                                leadingIcon = if (selected) {
                                    {
                                        Icon(
                                            Icons.Default.Check,
                                            contentDescription = null,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                } else {
                                    {
                                        Icon(
                                            Icons.Default.Alarm,
                                            contentDescription = null,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                },
                                label = { Text("${alarm.displayTime} (${alarm.getRepeatSummary()})") }
                            )
                        }
                    }
                }
            }

            Button(
                onClick = {
                    val finalEnd =
                        if (!isAllDay && hasEndTime && endMinutes > startMinutes) endMinutes else null
                    onSave(
                        title,
                        description,
                        selectedDate,
                        if (isAllDay) null else startMinutes,
                        finalEnd,
                        isAllDay,
                        selectedCategory,
                        selectedPriority,
                        selectedRepeat,
                        selectedAlarmIds
                    )
                },
                enabled = title.isNotBlank(),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp),
                shape = RoundedCornerShape(16.dp)
            ) {
                Text(
                    text = if (initialTask == null) "Save Task" else "Update Task",
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }

    if (pickerTarget != null) {
        val isStart = pickerTarget == TimePickerTarget.START
        val initialMinutes = if (isStart) startMinutes else endMinutes
        val timeState = rememberTimePickerState(
            initialHour = initialMinutes / 60,
            initialMinute = initialMinutes % 60
        )
        AlertDialog(
            onDismissRequest = { pickerTarget = null },
            title = { Text(if (isStart) "Select Start Time" else "Select End Time") },
            text = { TimePicker(state = timeState) },
            confirmButton = {
                TextButton(
                    onClick = {
                        val picked = timeState.hour * 60 + timeState.minute
                        if (isStart) {
                            startMinutes = picked
                            if (hasEndTime && endMinutes <= picked) {
                                endMinutes = (picked + 30).coerceAtMost(23 * 60 + 59)
                            }
                        } else {
                            hasEndTime = true
                            endMinutes = picked
                        }
                        pickerTarget = null
                    }
                ) { Text("OK") }
            },
            dismissButton = {
                Row {
                    if (!isStart && hasEndTime) {
                        TextButton(
                            onClick = {
                                hasEndTime = false
                                pickerTarget = null
                            }
                        ) { Text("Clear") }
                    }
                    TextButton(onClick = { pickerTarget = null }) { Text("Cancel") }
                }
            }
        )
    }
}

private enum class TimePickerTarget {
    START,
    END
}

@Composable
private fun LinkTaskAlarmsDialog(
    taskTitle: String,
    alarms: List<AlarmItem>,
    initialSelectedAlarmIds: Set<Int>,
    onDismiss: () -> Unit,
    onConfirm: (Set<Int>) -> Unit
) {
    var selected by remember { mutableStateOf(initialSelectedAlarmIds) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Link to Alarms") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Choose which alarms should feature “$taskTitle” in their Morning Briefing:",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                alarms.forEach { alarm ->
                    val checked = alarm.id in selected
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .clickable {
                                selected = if (checked) selected - alarm.id else selected + alarm.id
                            }
                            .padding(vertical = 6.dp, horizontal = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Checkbox(
                            checked = checked,
                            onCheckedChange = { isChecked ->
                                selected =
                                    if (isChecked) selected + alarm.id else selected - alarm.id
                            }
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Column {
                            Text(
                                text = alarm.displayTime,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = alarm.getRepeatSummary(),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(onClick = { onConfirm(selected) }) {
                Text("Save Links")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
private fun ManageSchedulesSheet(
    sources: List<CalendarSourceEntity>,
    alarms: List<AlarmItem>,
    calendarAlarmLinks: Map<Long, Set<Int>>,
    onUpdateCalendarLinks: (Long, Set<Int>) -> Unit,
    onDeleteSource: (Long) -> Unit,
    onImportMore: () -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Imported Schedules",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.ExtraBold
                )
                OutlinedButton(onClick = onImportMore) {
                    Icon(
                        Icons.Default.FileUpload,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Import .ics")
                }
            }

            if (sources.isEmpty()) {
                Text(
                    text = "No .ics schedules imported yet.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            } else {
                sources.forEach { source ->
                    val linkedAlarms = calendarAlarmLinks[source.id].orEmpty()
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(18.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                        border = BorderStroke(
                            0.5.dp,
                            MaterialTheme.colorScheme.outline.copy(alpha = 0.16f)
                        )
                    ) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = source.name,
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = "${source.eventCount} events · ${source.fileName}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                IconButton(onClick = { onDeleteSource(source.id) }) {
                                    Icon(
                                        imageVector = Icons.Default.Delete,
                                        contentDescription = "Remove schedule",
                                        tint = MaterialTheme.colorScheme.error
                                    )
                                }
                            }

                            if (alarms.isNotEmpty()) {
                                HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))
                                Text(
                                    text = "Link schedule to alarms:",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Spacer(modifier = Modifier.height(6.dp))
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    alarms.forEach { alarm ->
                                        val isLinked = alarm.id in linkedAlarms
                                        FilterChip(
                                            selected = isLinked,
                                            onClick = {
                                                val updated =
                                                    if (isLinked) linkedAlarms - alarm.id else linkedAlarms + alarm.id
                                                onUpdateCalendarLinks(source.id, updated)
                                            },
                                            leadingIcon = if (isLinked) {
                                                {
                                                    Icon(
                                                        Icons.Default.Check,
                                                        contentDescription = null,
                                                        modifier = Modifier.size(16.dp)
                                                    )
                                                }
                                            } else {
                                                {
                                                    Icon(
                                                        Icons.Default.Alarm,
                                                        contentDescription = null,
                                                        modifier = Modifier.size(16.dp)
                                                    )
                                                }
                                            },
                                            label = { Text(alarm.displayTime) }
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

private fun categoryIcon(category: TaskCategory): ImageVector {
    return when (category) {
        TaskCategory.GENERAL -> Icons.Default.TaskAlt
        TaskCategory.WORK -> Icons.Default.WorkOutline
        TaskCategory.PERSONAL -> Icons.Default.PersonOutline
        TaskCategory.ERRANDS -> Icons.Default.ShoppingBag
        TaskCategory.STUDY -> Icons.AutoMirrored.Filled.MenuBook
        TaskCategory.HEALTH -> Icons.Default.FavoriteBorder
        TaskCategory.FITNESS -> Icons.Default.FitnessCenter
    }
}

private fun formatShortDayOfWeek(date: LocalDate): String {
    val locale = Locale.getDefault()
    return date.dayOfWeek.getDisplayName(TextStyle.SHORT, locale).uppercase(locale)
}

private fun formatShortMonthDay(date: LocalDate): String {
    return date.format(DateTimeFormatter.ofPattern("MMM d", Locale.getDefault()))
}

private fun formatHeaderDate(date: LocalDate, today: LocalDate): String {
    val prefix = when (date) {
        today -> "Today · "
        today.plusDays(1) -> "Tomorrow · "
        today.minusDays(1) -> "Yesterday · "
        else -> ""
    }
    return prefix + date.format(DateTimeFormatter.ofPattern("EEEE, MMM d", Locale.getDefault()))
}

private fun formatMinutesText(minutes: Int): String {
    val clamped = minutes.coerceIn(0, 23 * 60 + 59)
    return LocalTime.of(clamped / 60, clamped % 60)
        .format(DateTimeFormatter.ofPattern("h:mm a", Locale.getDefault()))
}

@Preview(showBackground = true)
@Composable
fun TasksScreenPreview() {
    val today = LocalDate.now()
    val sampleTasks = listOf(
        DailyTaskItem(
            id = 1,
            sourceId = null,
            sourceName = null,
            title = "Finalize Q4 product roadmap",
            description = "Share updated milestone timeline and engineering estimates before lunch.",
            location = "Design Sync Room",
            occurrenceDate = today,
            startTimeMinutes = 10 * 60,
            endTimeMinutes = 11 * 60,
            isAllDay = false,
            isManual = true,
            isCompleted = false,
            linkedAlarmIds = setOf(1),
            category = TaskCategory.WORK,
            priority = TaskPriority.HIGH,
            rrule = null
        ),
        DailyTaskItem(
            id = 2,
            sourceId = null,
            sourceName = null,
            title = "Take morning vitamins & 500ml water",
            description = "Vitamin D3 + Omega-3 after breakfast.",
            location = null,
            occurrenceDate = today,
            startTimeMinutes = null,
            endTimeMinutes = null,
            isAllDay = true,
            isManual = true,
            isCompleted = false,
            linkedAlarmIds = emptySet(),
            category = TaskCategory.HEALTH,
            priority = TaskPriority.MEDIUM,
            rrule = "FREQ=DAILY"
        ),
        DailyTaskItem(
            id = 3,
            sourceId = null,
            sourceName = null,
            title = "Pick up groceries & coffee beans",
            description = "Oats, eggs, spinach, and dark roast.",
            location = null,
            occurrenceDate = today,
            startTimeMinutes = 17 * 60 + 30,
            endTimeMinutes = null,
            isAllDay = false,
            isManual = true,
            isCompleted = true,
            linkedAlarmIds = emptySet(),
            category = TaskCategory.ERRANDS,
            priority = TaskPriority.LOW,
            rrule = null
        )
    )
    SnoozeControlTheme(darkTheme = false) {
        TasksScreen(
            uiState = TasksUiState(
                selectedDate = today,
                tasks = sampleTasks,
                datesWithTasks = setOf(today, today.plusDays(1), today.plusDays(3)),
                alarms = listOf(AlarmItem(id = 1, hour = 7, minute = 0, isEnabled = true))
            ),
            onSelectDate = {},
            onToggleTask = {},
            onImportIcsClick = {},
            onConfirmPendingImport = {},
            onDismissPendingImport = {},
            onSaveManualTask = { _, _, _, _, _, _, _, _, _, _, _ -> },
            onDeleteTask = {},
            onUpdateTaskAlarmLinks = { _, _ -> },
            onUpdateCalendarAlarmLinks = { _, _ -> },
            onDeleteCalendarSource = {}
        )
    }
}

@Preview(showBackground = true)
@Composable
fun TasksScreenDarkPreview() {
    SnoozeControlTheme(darkTheme = true) {
        TasksScreen(
            uiState = TasksUiState(selectedDate = LocalDate.now()),
            onSelectDate = {},
            onToggleTask = {},
            onImportIcsClick = {},
            onConfirmPendingImport = {},
            onDismissPendingImport = {},
            onSaveManualTask = { _, _, _, _, _, _, _, _, _, _, _ -> },
            onDeleteTask = {},
            onUpdateTaskAlarmLinks = { _, _ -> },
            onUpdateCalendarAlarmLinks = { _, _ -> },
            onDeleteCalendarSource = {}
        )
    }
}
