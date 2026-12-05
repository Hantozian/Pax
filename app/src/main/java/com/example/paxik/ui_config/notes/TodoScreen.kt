package com.example.paxik.ui_config.notes

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.CalendarToday
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.NotificationsActive
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDefaults
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.TimePicker
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.compose.ui.platform.LocalContext
import com.example.paxik.data.Space
import com.example.paxik.data.TodoTask
import com.example.paxik.data.canScheduleReminder
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.TimeZone

private enum class TodoFilter(val label: String) {
    ACTIVE("Активные"),
    ALL("Все"),
    COMPLETED("Готовые")
}

@Composable
fun TodoRoute(
    viewModel: TodoViewModel,
    spaces: List<Space>,
    activeSpaceId: Long,
    onBack: () -> Unit
) {
    val tasks by viewModel.tasks.collectAsState()
    val context = LocalContext.current
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    var taskPendingPermission by remember { mutableStateOf<TodoTask?>(null) }

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        val pendingTask = taskPendingPermission
        taskPendingPermission = null
        if (pendingTask != null) {
            viewModel.saveTask(pendingTask.copy(reminderEnabled = granted))
            if (!granted) {
                scope.launch {
                    snackbarHostState.showSnackbar(
                        "Задача сохранена без напоминания: разрешение на уведомления не выдано"
                    )
                }
            }
        }
    }

    val saveTask: (TodoTask) -> Unit = { task ->
        val needsPermission = task.reminderEnabled &&
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) != PackageManager.PERMISSION_GRANTED

        if (needsPermission) {
            taskPendingPermission = task
            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        } else {
            viewModel.saveTask(task)
        }
    }

    TodoScreen(
        tasks = tasks,
        spaces = spaces,
        activeSpaceId = activeSpaceId,
        snackbarHostState = snackbarHostState,
        onBack = onBack,
        onSaveTask = saveTask,
        onToggleCompleted = viewModel::toggleCompleted,
        onDeleteTask = viewModel::deleteTask
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun TodoScreen(
    tasks: List<TodoTask>,
    spaces: List<Space>,
    activeSpaceId: Long,
    snackbarHostState: SnackbarHostState,
    onBack: () -> Unit,
    onSaveTask: (TodoTask) -> Unit,
    onToggleCompleted: (TodoTask) -> Unit,
    onDeleteTask: (TodoTask) -> Unit
) {
    var filter by rememberSaveable { mutableStateOf(TodoFilter.ACTIVE) }
    var editorVisible by remember { mutableStateOf(false) }
    var taskToEdit by remember { mutableStateOf<TodoTask?>(null) }
    var taskToDelete by remember { mutableStateOf<TodoTask?>(null) }

    val filteredTasks = when (filter) {
        TodoFilter.ACTIVE -> tasks.filterNot { it.isCompleted }
        TodoFilter.ALL -> tasks
        TodoFilter.COMPLETED -> tasks.filter { it.isCompleted }
    }
    val activeCount = tasks.count { !it.isCompleted }
    val completedCount = tasks.count { it.isCompleted }

    Scaffold(
        containerColor = Color(0xFF090A0B),
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text("Задачи", color = Color(0xFFF0F1F2))
                        Text(
                            "$activeCount активных · $completedCount выполнено",
                            color = Color(0xFF858B91),
                            style = MaterialTheme.typography.labelSmall
                        )
                    }
                },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = "Назад")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = Color(0xFF090A0B),
                    titleContentColor = Color(0xFFF0F1F2),
                    navigationIconContentColor = Color(0xFFD8DBDE)
                )
            )
        },
        floatingActionButton = {
            FloatingActionButton(
                onClick = {
                    taskToEdit = null
                    editorVisible = true
                },
                containerColor = Color(0xFFBFC2C5),
                contentColor = Color(0xFF17191B),
                shape = RoundedCornerShape(17.dp)
            ) {
                Icon(Icons.Outlined.Add, contentDescription = "Новая задача")
            }
        },
        snackbarHost = { SnackbarHost(snackbarHostState) }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(horizontal = 18.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(top = 8.dp, bottom = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                TodoFilter.entries.forEach { item ->
                    FilterChip(
                        selected = filter == item,
                        onClick = { filter = item },
                        label = { Text(item.label) },
                        colors = androidx.compose.material3.FilterChipDefaults.filterChipColors(
                            selectedContainerColor = Color(0xFF34393E),
                            selectedLabelColor = Color(0xFFF0F1F2),
                            labelColor = Color(0xFFB4BAC0)
                        ),
                        border = androidx.compose.material3.FilterChipDefaults.filterChipBorder(
                            enabled = true,
                            selected = filter == item,
                            borderColor = Color(0xFF30353A),
                            selectedBorderColor = Color(0xFF555D65)
                        )
                    )
                }
            }

            if (filteredTasks.isEmpty()) {
                TodoEmptyState(
                    isCompletedFilter = filter == TodoFilter.COMPLETED,
                    hasTasks = tasks.isNotEmpty(),
                    modifier = Modifier.weight(1f)
                )
            } else {
                LazyColumn(
                    modifier = Modifier.weight(1f),
                    contentPadding = PaddingValues(bottom = 92.dp),
                    verticalArrangement = Arrangement.spacedBy(9.dp)
                ) {
                    items(filteredTasks, key = { it.id }) { task ->
                        TodoTaskCard(
                            task = task,
                            space = spaces.firstOrNull { it.id == task.spaceId },
                            onClick = {
                                taskToEdit = task
                                editorVisible = true
                            },
                            onToggleCompleted = { onToggleCompleted(task) },
                            onDelete = { taskToDelete = task }
                        )
                    }
                }
            }
        }
    }

    if (editorVisible) {
        TodoTaskEditorSheet(
            task = taskToEdit,
            spaces = spaces,
            activeSpaceId = activeSpaceId,
            onDismiss = { editorVisible = false },
            onSave = { task ->
                editorVisible = false
                onSaveTask(task)
            }
        )
    }

    taskToDelete?.let { task ->
        AlertDialog(
            onDismissRequest = { taskToDelete = null },
            title = { Text("Удалить задачу?") },
            text = { Text("«${task.title}» будет удалена без возможности восстановления.") },
            confirmButton = {
                TextButton(onClick = {
                    onDeleteTask(task)
                    taskToDelete = null
                }) {
                    Text("Удалить", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { taskToDelete = null }) { Text("Отмена") }
            },
            containerColor = Color(0xFF1A1D20),
            titleContentColor = Color(0xFFF0F1F2),
            textContentColor = Color(0xFFADB3B9)
        )
    }
}

@Composable
private fun TodoEmptyState(
    isCompletedFilter: Boolean,
    hasTasks: Boolean,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier.fillMaxWidth().padding(bottom = 38.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Box(
            modifier = Modifier
                .size(76.dp)
                .clip(RoundedCornerShape(25.dp))
                .background(Color(0xFF191D20)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Outlined.CheckCircle,
                contentDescription = null,
                tint = Color(0xFF9BA3AA),
                modifier = Modifier.size(34.dp)
            )
        }
        Spacer(Modifier.height(17.dp))
        Text(
            when {
                isCompletedFilter -> "Пока нет выполненных задач"
                hasTasks -> "Активных задач нет"
                else -> "Здесь пока пусто"
            },
            color = Color(0xFFE9EAEB),
            style = MaterialTheme.typography.titleMedium
        )
        Text(
            when {
                isCompletedFilter -> "Выполненные задачи появятся здесь"
                hasTasks -> "Можно немного выдохнуть"
                else -> "Добавьте первую задачу, чтобы ничего не забыть"
            },
            color = Color(0xFF818990),
            style = MaterialTheme.typography.bodySmall,
            modifier = Modifier.padding(top = 6.dp)
        )
    }
}

@Composable
private fun TodoTaskCard(
    task: TodoTask,
    space: Space?,
    onClick: () -> Unit,
    onToggleCompleted: () -> Unit,
    onDelete: () -> Unit
) {
    var menuExpanded by remember(task.id) { mutableStateOf(false) }
    val overdue = !task.isCompleted && task.dueAt?.let { it < System.currentTimeMillis() } == true

    Card(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(17.dp),
        colors = CardDefaults.cardColors(containerColor = Color(0xFF171A1D)),
        border = BorderStroke(1.dp, Color(0xFF252A2E))
    ) {
        Row(
            modifier = Modifier.padding(start = 11.dp, end = 7.dp, top = 11.dp, bottom = 11.dp),
            verticalAlignment = Alignment.Top
        ) {
            Checkbox(
                checked = task.isCompleted,
                onCheckedChange = { onToggleCompleted() },
                colors = CheckboxDefaults.colors(
                    checkedColor = Color(0xFFBFC4C8),
                    uncheckedColor = Color(0xFF737B82),
                    checkmarkColor = Color(0xFF151719)
                ),
                modifier = Modifier.padding(top = 1.dp)
            )
            Column(
                modifier = Modifier
                    .weight(1f)
                    .clickable(onClick = onClick)
                    .padding(start = 5.dp, top = 4.dp)
            ) {
                Text(
                    task.title,
                    color = if (task.isCompleted) Color(0xFF858B90) else Color(0xFFE8EAEC),
                    style = MaterialTheme.typography.titleSmall,
                    textDecoration = if (task.isCompleted) TextDecoration.LineThrough else TextDecoration.None,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                if (task.description.isNotBlank()) {
                    Text(
                        task.description,
                        color = Color(0xFF969DA3),
                        style = MaterialTheme.typography.bodySmall,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(top = 4.dp)
                    )
                }
                Row(
                    modifier = Modifier.padding(top = 9.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    if (space != null) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(space.emoji, fontSize = 12.sp)
                            Text(
                                space.name,
                                color = Color(0xFF8F979E),
                                style = MaterialTheme.typography.labelSmall,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.padding(start = 4.dp)
                            )
                        }
                    }
                    task.dueAt?.let { dueAt ->
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                Icons.Outlined.Schedule,
                                contentDescription = null,
                                tint = if (overdue) Color(0xFFE28D8D) else Color(0xFF858E95),
                                modifier = Modifier.size(13.dp)
                            )
                            Text(
                                formatTaskDate(dueAt),
                                color = if (overdue) Color(0xFFE28D8D) else Color(0xFF858E95),
                                style = MaterialTheme.typography.labelSmall,
                                modifier = Modifier.padding(start = 3.dp)
                            )
                        }
                    }
                    if (task.canScheduleReminder(System.currentTimeMillis())) {
                        Icon(
                            Icons.Outlined.NotificationsActive,
                            contentDescription = "Напоминание включено",
                            tint = Color(0xFF9DA9B2),
                            modifier = Modifier.size(14.dp)
                        )
                    }
                }
            }
            Box {
                IconButton(onClick = { menuExpanded = true }, modifier = Modifier.size(34.dp)) {
                    Icon(
                        Icons.Default.MoreVert,
                        contentDescription = "Действия",
                        tint = Color(0xFF848C93)
                    )
                }
                DropdownMenu(
                    expanded = menuExpanded,
                    onDismissRequest = { menuExpanded = false }
                ) {
                    DropdownMenuItem(
                        text = { Text("Изменить") },
                        onClick = { menuExpanded = false; onClick() }
                    )
                    DropdownMenuItem(
                        text = { Text("Удалить", color = MaterialTheme.colorScheme.error) },
                        leadingIcon = {
                            Icon(Icons.Default.Delete, contentDescription = null, tint = MaterialTheme.colorScheme.error)
                        },
                        onClick = { menuExpanded = false; onDelete() }
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun TodoTaskEditorSheet(
    task: TodoTask?,
    spaces: List<Space>,
    activeSpaceId: Long,
    onDismiss: () -> Unit,
    onSave: (TodoTask) -> Unit
) {
    var title by remember(task?.id) { mutableStateOf(task?.title.orEmpty()) }
    var description by remember(task?.id) { mutableStateOf(task?.description.orEmpty()) }
    var selectedSpaceId by remember(task?.id, activeSpaceId) {
        mutableStateOf(task?.spaceId ?: activeSpaceId)
    }
    var dueAt by remember(task?.id) { mutableStateOf(task?.dueAt) }
    var reminderEnabled by remember(task?.id) { mutableStateOf(task?.reminderEnabled == true) }
    var showDatePicker by remember { mutableStateOf(false) }
    var showTimePicker by remember { mutableStateOf(false) }
    var datePickerSeed by remember { mutableStateOf<Long?>(null) }

    val canEnableReminder = task?.isCompleted != true &&
        dueAt?.let { it > System.currentTimeMillis() } == true
    val selectedSpaceExists = spaces.any { it.id == selectedSpaceId }

    fun openDatePicker() {
        val calendar = Calendar.getInstance().apply {
            if (dueAt != null) {
                timeInMillis = dueAt!!
            } else {
                add(Calendar.DAY_OF_YEAR, 1)
                set(Calendar.HOUR_OF_DAY, 9)
                set(Calendar.MINUTE, 0)
            }
        }
        datePickerSeed = localDateToUtcMillis(calendar.timeInMillis)
        showDatePicker = true
    }

    fun openTimePicker() {
        if (dueAt != null) showTimePicker = true
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = Color(0xFF15181B),
        contentColor = Color(0xFFE8EAEC)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 22.dp),
            verticalArrangement = Arrangement.spacedBy(13.dp)
        ) {
            Text(
                if (task == null) "Новая задача" else "Изменить задачу",
                color = Color(0xFFE8EAEC),
                style = MaterialTheme.typography.titleLarge,
                modifier = Modifier.padding(bottom = 2.dp)
            )
            OutlinedTextField(
                value = title,
                onValueChange = { title = it },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
                label = { Text("Название") },
                placeholder = { Text("Что нужно сделать?") },
                shape = RoundedCornerShape(14.dp)
            )
            OutlinedTextField(
                value = description,
                onValueChange = { description = it },
                modifier = Modifier.fillMaxWidth(),
                minLines = 2,
                maxLines = 4,
                label = { Text("Описание") },
                placeholder = { Text("Дополнительные детали (необязательно)") },
                shape = RoundedCornerShape(14.dp)
            )

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Пространство", color = Color(0xFF9AA2A9), style = MaterialTheme.typography.labelLarge)
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    spaces.forEach { space ->
                        FilterChip(
                            selected = selectedSpaceId == space.id,
                            onClick = { selectedSpaceId = space.id },
                            label = { Text("${space.emoji} ${space.name}") }
                        )
                    }
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(7.dp)) {
                Text("Срок выполнения", color = Color(0xFF9AA2A9), style = MaterialTheme.typography.labelLarge)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    OutlinedButton(
                        onClick = { openDatePicker() },
                        shape = RoundedCornerShape(13.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Outlined.CalendarToday, contentDescription = null, modifier = Modifier.size(17.dp))
                        Spacer(Modifier.width(7.dp))
                        Text(dueAt?.let(::formatTaskDate) ?: "Выбрать дату", maxLines = 1)
                    }
                    OutlinedButton(
                        onClick = { openTimePicker() },
                        enabled = dueAt != null,
                        shape = RoundedCornerShape(13.dp)
                    ) {
                        Icon(Icons.Outlined.Schedule, contentDescription = null, modifier = Modifier.size(17.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(dueAt?.let(::formatTaskTime) ?: "Время")
                    }
                }
                if (dueAt != null) {
                    TextButton(
                        onClick = { dueAt = null; reminderEnabled = false },
                        contentPadding = PaddingValues(horizontal = 4.dp, vertical = 0.dp)
                    ) {
                        Text("Убрать срок", color = Color(0xFF929AA1), style = MaterialTheme.typography.labelMedium)
                    }
                }
            }

            Surface(
                color = Color(0xFF1D2226),
                shape = RoundedCornerShape(15.dp),
                border = BorderStroke(1.dp, Color(0xFF2C3339))
            ) {
                Column(Modifier.padding(horizontal = 13.dp, vertical = 11.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            Icons.Outlined.NotificationsActive,
                            contentDescription = null,
                            tint = if (reminderEnabled && canEnableReminder) Color(0xFFC0C8CE) else Color(0xFF7D878F),
                            modifier = Modifier.size(19.dp)
                        )
                        Column(Modifier.weight(1f).padding(start = 10.dp)) {
                            Text("Напоминание", color = Color(0xFFE1E4E6), style = MaterialTheme.typography.bodyMedium)
                            Text(
                                if (dueAt == null) "Сначала укажите срок" else "Уведомить в указанное время",
                                color = Color(0xFF8E979E),
                                style = MaterialTheme.typography.labelSmall
                            )
                        }
                        Switch(
                            checked = reminderEnabled && canEnableReminder,
                            onCheckedChange = { reminderEnabled = it },
                            enabled = canEnableReminder
                        )
                    }
                    if (reminderEnabled && canEnableReminder) {
                        Text(
                            "Время уведомления может немного сдвигаться из-за режима энергосбережения Android.",
                            color = Color(0xFF828C94),
                            style = MaterialTheme.typography.labelSmall,
                            modifier = Modifier.padding(start = 29.dp, top = 5.dp)
                        )
                    }
                }
            }

            Button(
                onClick = {
                    val now = System.currentTimeMillis()
                    onSave(
                        TodoTask(
                            id = task?.id ?: 0L,
                            title = title.trim(),
                            description = description.trim(),
                            spaceId = selectedSpaceId,
                            createdAt = task?.createdAt ?: now,
                            dueAt = dueAt,
                            isCompleted = task?.isCompleted ?: false,
                            reminderEnabled = reminderEnabled && task?.isCompleted != true &&
                                dueAt?.let { it > now } == true
                        )
                    )
                },
                enabled = title.isNotBlank() && selectedSpaceExists,
                modifier = Modifier.fillMaxWidth().height(49.dp),
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = Color(0xFFBFC2C5),
                    contentColor = Color(0xFF17191B),
                    disabledContainerColor = Color(0xFF454A4F),
                    disabledContentColor = Color(0xFF92989E)
                )
            ) {
                Text(if (task == null) "Создать задачу" else "Сохранить")
            }
        }
    }

    if (showDatePicker) {
        val dateState = rememberDatePickerState(initialSelectedDateMillis = datePickerSeed)
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(onClick = {
                    dateState.selectedDateMillis?.let { selectedDate ->
                        dueAt = pickerDateToLocalTimestamp(selectedDate, dueAt)
                    }
                    showDatePicker = false
                }) { Text("Готово") }
            },
            dismissButton = {
                TextButton(onClick = { showDatePicker = false }) { Text("Отмена") }
            },
            colors = DatePickerDefaults.colors(containerColor = Color(0xFF1A1E21))
        ) {
            DatePicker(
                state = dateState,
                showModeToggle = false,
                title = { Text("Срок выполнения", modifier = Modifier.padding(start = 24.dp, top = 16.dp)) }
            )
        }
    }

    if (showTimePicker) {
        val current = Calendar.getInstance().apply { timeInMillis = dueAt ?: System.currentTimeMillis() }
        val timeState = rememberTimePickerState(
            initialHour = current.get(Calendar.HOUR_OF_DAY),
            initialMinute = current.get(Calendar.MINUTE),
            is24Hour = true
        )
        AlertDialog(
            onDismissRequest = { showTimePicker = false },
            title = { Text("Время выполнения") },
            text = { TimePicker(state = timeState) },
            confirmButton = {
                TextButton(onClick = {
                    val calendar = Calendar.getInstance().apply {
                        timeInMillis = dueAt ?: System.currentTimeMillis()
                        set(Calendar.HOUR_OF_DAY, timeState.hour)
                        set(Calendar.MINUTE, timeState.minute)
                        set(Calendar.SECOND, 0)
                        set(Calendar.MILLISECOND, 0)
                    }
                    dueAt = calendar.timeInMillis
                    showTimePicker = false
                }) { Text("Готово") }
            },
            dismissButton = {
                TextButton(onClick = { showTimePicker = false }) { Text("Отмена") }
            },
            titleContentColor = Color(0xFFE8EAEC),
            textContentColor = Color(0xFFE8EAEC)
        )
    }
}

private fun localDateToUtcMillis(timestamp: Long): Long {
    val local = Calendar.getInstance().apply { timeInMillis = timestamp }
    return Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
        clear()
        set(local.get(Calendar.YEAR), local.get(Calendar.MONTH), local.get(Calendar.DAY_OF_MONTH))
    }.timeInMillis
}

private fun pickerDateToLocalTimestamp(selectedUtcMillis: Long, timeSource: Long?): Long {
    val selectedDate = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
        timeInMillis = selectedUtcMillis
    }
    return Calendar.getInstance().apply {
        if (timeSource != null) {
            timeInMillis = timeSource
        } else {
            add(Calendar.DAY_OF_YEAR, 1)
            set(Calendar.HOUR_OF_DAY, 9)
            set(Calendar.MINUTE, 0)
        }
        set(Calendar.YEAR, selectedDate.get(Calendar.YEAR))
        set(Calendar.MONTH, selectedDate.get(Calendar.MONTH))
        set(Calendar.DAY_OF_MONTH, selectedDate.get(Calendar.DAY_OF_MONTH))
        set(Calendar.SECOND, 0)
        set(Calendar.MILLISECOND, 0)
    }.timeInMillis
}

private fun formatTaskDate(timestamp: Long): String =
    SimpleDateFormat("d MMM, HH:mm", Locale("ru")).format(Date(timestamp))

private fun formatTaskTime(timestamp: Long): String =
    SimpleDateFormat("HH:mm", Locale("ru")).format(Date(timestamp))
