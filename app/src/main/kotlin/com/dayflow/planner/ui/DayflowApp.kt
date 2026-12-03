package com.dayflow.planner.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.CalendarToday
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.DragHandle
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.FitnessCenter
import androidx.compose.material.icons.filled.Laptop
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material.icons.filled.Place
import androidx.compose.material.icons.filled.TaskAlt
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import com.dayflow.planner.data.PlannerTask
import com.dayflow.planner.data.TaskRepository
import com.dayflow.planner.data.formatClock
import com.dayflow.planner.data.formatDuration
import kotlinx.coroutines.delay
import java.time.LocalDate
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.roundToInt

private sealed interface TimelineEntry {
    data class TaskEntry(val task: PlannerTask) : TimelineEntry
    data object CurrentTime : TimelineEntry
}

private val Night = Color(0xFF030305)
private val White = Color(0xFFF7F5FC)
private val Muted = Color(0xFFAAA6BD)
private val Violet = Color(0xFF943BFF)
private val VioletCard = Color(0xFF120B20)
private val VioletSoft = Color(0xFF28183B)
private val Mint = Color(0xFF16D6A0)
private val MintCard = Color(0xFF031C17)
private val MintSoft = Color(0xFF103A30)
private val Track = Color(0xFF393442)

@Composable
fun DayflowTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = darkColorScheme(
            primary = Violet,
            onPrimary = White,
            background = Night,
            onBackground = White,
            surface = Color(0xFF111014),
            onSurface = White,
            surfaceVariant = Color(0xFF211E29),
            onSurfaceVariant = Muted,
            error = Color(0xFFFF6B82)
        ),
        content = content
    )
}

@Composable
fun DayflowApp() {
    val context = LocalContext.current
    val repository = remember(context) { TaskRepository(context.applicationContext) }
    val dragStepPixels = with(LocalDensity.current) { 32.dp.toPx() }
    var tasks by remember { mutableStateOf(repository.load(LocalDate.now())) }
    var selectedDate by remember { mutableStateOf(LocalDate.now()) }
    var isLocked by remember { mutableStateOf(true) }
    var editorVisible by remember { mutableStateOf(false) }
    var editingTask by remember { mutableStateOf<PlannerTask?>(null) }
    var currentTime by remember { mutableStateOf(LocalTime.now()) }

    LaunchedEffect(tasks) {
        repository.save(tasks)
    }
    LaunchedEffect(Unit) {
        while (true) {
            delay(30_000L)
            currentTime = LocalTime.now()
        }
    }

    val today = LocalDate.now()
    val dayTasks = remember(tasks, selectedDate) {
        tasks.filter { it.date == selectedDate.toString() }.sortedBy { it.startMinutes }
    }
    val nowMinutes = currentTime.hour * 60 + currentTime.minute
    val nowIndex = if (selectedDate == today) {
        dayTasks.indexOfFirst { it.startMinutes >= nowMinutes }.let { if (it < 0) dayTasks.size else it }
    } else {
        -1
    }

    Scaffold(
        modifier = Modifier.pointerInput(selectedDate) {
            var horizontalTravel = 0f
            detectHorizontalDragGestures(
                onHorizontalDrag = { change, dragAmount ->
                    horizontalTravel += dragAmount
                    change.consume()
                },
                onDragEnd = {
                    when {
                        horizontalTravel <= -85.dp.toPx() -> selectedDate = selectedDate.plusDays(1)
                        horizontalTravel >= 85.dp.toPx() -> selectedDate = selectedDate.minusDays(1)
                    }
                    horizontalTravel = 0f
                },
                onDragCancel = { horizontalTravel = 0f }
            )
        },
        containerColor = Night,
        floatingActionButton = {
            if (!isLocked) {
                FloatingActionButton(
                    onClick = {
                        editingTask = null
                        editorVisible = true
                    },
                    containerColor = Violet,
                    contentColor = White,
                    shape = CircleShape
                ) {
                    Icon(Icons.Filled.Add, contentDescription = "Add task", modifier = Modifier.size(28.dp))
                }
            }
        }
    ) { insets ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(insets)
                .padding(horizontal = 20.dp)
        ) {
            Spacer(Modifier.height(25.dp))
            DayHeader(
                selectedDate = selectedDate,
                today = today,
                isLocked = isLocked,
                onToggleLock = { isLocked = !isLocked }
            )
            Spacer(Modifier.height(35.dp))

                    LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(top = 4.dp, bottom = 108.dp),
                verticalArrangement = Arrangement.spacedBy(24.dp)
            ) {
                if (dayTasks.isEmpty()) {
                    if (selectedDate == today) {
                        item(key = "now-marker") { NowTimeIndicator() }
                    }
                    item(key = "empty-state") {
                        EmptyDayState(isLocked = isLocked)
                    }
                } else {
                    val timelineEntries = buildList {
                        dayTasks.forEachIndexed { index, task ->
                            if (selectedDate == today && index == nowIndex) {
                                add(TimelineEntry.CurrentTime)
                            }
                            add(TimelineEntry.TaskEntry(task))
                        }
                        if (selectedDate == today && nowIndex == dayTasks.size) {
                            add(TimelineEntry.CurrentTime)
                        }
                    }
                    items(
                        items = timelineEntries,
                        key = { entry ->
                            when (entry) {
                                is TimelineEntry.TaskEntry -> entry.task.id
                                TimelineEntry.CurrentTime -> "now-marker"
                            }
                        }
                    ) { entry ->
                        when (entry) {
                            TimelineEntry.CurrentTime -> NowTimeIndicator()
                            is TimelineEntry.TaskEntry -> {
                                val task = entry.task
                                TimelineTaskRow(
                                    task = task,
                                    canEdit = !isLocked,
                                    onEdit = {
                                        editingTask = task
                                        editorVisible = true
                                    },
                                    onDragShift = { dragDistance ->
                                        val quarterHours = (dragDistance / dragStepPixels).roundToInt()
                                        if (quarterHours != 0) {
                                            tasks = tasks.map { current ->
                                                if (current.id == task.id) {
                                                    current.copy(
                                                        startMinutes = (current.startMinutes + quarterHours * 15)
                                                            .coerceIn(0, 23 * 60 + 45)
                                                    )
                                                } else current
                                            }
                                        }
                                    }
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (editorVisible) {
        TaskEditorDialog(
            task = editingTask,
            date = selectedDate,
            defaultAccentIndex = tasks.size % 2,
            onDismiss = { editorVisible = false },
            onSave = { updated ->
                tasks = if (tasks.any { it.id == updated.id }) {
                    tasks.map { if (it.id == updated.id) updated else it }
                } else {
                    tasks + updated
                }
                editorVisible = false
            },
            onDelete = { deleted ->
                tasks = tasks.filterNot { it.id == deleted.id }
                editorVisible = false
            }
        )
    }
}

@Composable
private fun DayHeader(
    selectedDate: LocalDate,
    today: LocalDate,
    isLocked: Boolean,
    onToggleLock: () -> Unit
) {
    val title = when (selectedDate) {
        today -> "Today"
        today.minusDays(1) -> "Yesterday"
        today.plusDays(1) -> "Tomorrow"
        else -> selectedDate.format(DateTimeFormatter.ofPattern("d MMM", Locale.ENGLISH))
    }
    val dateText = selectedDate.format(DateTimeFormatter.ofPattern("EEEE, d MMMM", Locale.ENGLISH))

    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.Top,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = title,
                    color = White,
                    fontSize = 39.sp,
                    lineHeight = 46.sp,
                    fontWeight = FontWeight.ExtraBold,
                    letterSpacing = (-1.2).sp
                )
                Spacer(Modifier.width(10.dp))
                Box(
                    modifier = Modifier
                        .padding(top = 7.dp)
                        .size(9.dp)
                        .background(Violet, CircleShape)
                )
            }
            Spacer(Modifier.height(13.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Filled.CalendarToday,
                    contentDescription = "Date",
                    tint = Muted,
                    modifier = Modifier.size(21.dp)
                )
                Spacer(Modifier.width(11.dp))
                Text(
                    text = dateText,
                    color = Muted,
                    fontSize = 16.sp,
                    lineHeight = 21.sp,
                    fontWeight = FontWeight.Medium
                )
            }
        }

        Box(
            modifier = Modifier
                .padding(top = 2.dp)
                .size(58.dp)
                .clip(CircleShape)
                .background(Color(0xFF100B19))
                .border(1.dp, Violet.copy(alpha = 0.42f), CircleShape)
                .clickable(onClick = onToggleLock),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = if (isLocked) Icons.Filled.Lock else Icons.Filled.LockOpen,
                contentDescription = if (isLocked) "Unlock editing" else "Lock editing",
                tint = White,
                modifier = Modifier.size(27.dp)
            )
            Icon(
                imageVector = Icons.Filled.Edit,
                contentDescription = null,
                tint = White,
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(end = 7.dp, bottom = 7.dp)
                    .size(14.dp)
            )
        }
    }
}

@Composable
private fun NowTimeIndicator() {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(28.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier.width(78.dp),
            contentAlignment = Alignment.CenterEnd
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Surface(
                    color = Violet,
                    shape = RoundedCornerShape(50)
                ) {
                    Text(
                        text = "NOW",
                        color = White,
                        fontSize = 11.sp,
                        lineHeight = 14.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                    )
                }
                Spacer(Modifier.width(8.dp))
                Box(Modifier.size(10.dp).background(Violet, CircleShape))
            }
        }
        Spacer(Modifier.width(10.dp))
        Box(
            modifier = Modifier
                .weight(1f)
                .height(1.dp)
                .background(Violet.copy(alpha = 0.32f))
        )
    }
}

@Composable
private fun TimelineTaskRow(
    task: PlannerTask,
    canEdit: Boolean,
    onEdit: () -> Unit,
    onDragShift: (Float) -> Unit
) {
    val accent = if (task.accentIndex % 2 == 0) Mint else Violet
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(IntrinsicSize.Min),
        verticalAlignment = Alignment.Top
    ) {
        Box(
            modifier = Modifier
                .width(78.dp)
                .fillMaxHeight()
        ) {
            Text(
                text = formatClock(task.startMinutes),
                color = White,
                fontSize = 15.sp,
                lineHeight = 19.sp,
                fontWeight = FontWeight.Medium,
                modifier = Modifier.align(Alignment.TopStart).padding(top = 3.dp)
            )
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(top = 14.dp, bottom = 9.dp)
                    .width(1.dp)
                    .fillMaxHeight()
                    .background(Track)
            )
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(top = 9.dp)
                    .size(10.dp)
                    .background(Track, CircleShape)
                    .border(1.dp, Color(0xFF777184), CircleShape)
            )
        }

        Spacer(Modifier.width(10.dp))
        TaskCard(
            task = task,
            accent = accent,
            canEdit = canEdit,
            onEdit = onEdit,
            onDragShift = onDragShift,
            modifier = Modifier.weight(1f)
        )
    }
}

@Composable
private fun TaskCard(
    task: PlannerTask,
    accent: Color,
    canEdit: Boolean,
    onEdit: () -> Unit,
    onDragShift: (Float) -> Unit,
    modifier: Modifier = Modifier
) {
    var dragOffset by remember(task.id) { mutableFloatStateOf(0f) }
    val dragGesture = if (canEdit) {
        Modifier.pointerInput(task.id, canEdit) {
            var totalDrag = 0f
            detectDragGesturesAfterLongPress(
                onDragStart = { totalDrag = 0f },
                onDragEnd = {
                    onDragShift(totalDrag)
                    dragOffset = 0f
                },
                onDragCancel = {
                    dragOffset = 0f
                },
                onDrag = { change, dragAmount ->
                    change.consume()
                    totalDrag += dragAmount.y
                    dragOffset = totalDrag
                }
            )
        }
    } else {
        Modifier
    }

    val cardBackground = if (accent == Mint) MintCard else VioletCard
    val iconBackground = if (accent == Mint) MintSoft else VioletSoft

    Card(
        modifier = modifier
            .graphicsLayer { translationY = dragOffset }
            .then(dragGesture)
            .clickable(enabled = canEdit, onClick = onEdit),
        shape = RoundedCornerShape(31.dp),
        colors = CardDefaults.cardColors(containerColor = cardBackground),
        border = BorderStroke(1.dp, accent.copy(alpha = 0.34f)),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .drawBehind {
                    drawRoundRect(
                        color = accent,
                        size = Size(width = 5.dp.toPx(), height = size.height),
                        cornerRadius = CornerRadius(31.dp.toPx(), 31.dp.toPx())
                    )
                }
                .padding(start = 18.dp, end = 16.dp, top = 18.dp, bottom = 18.dp),
            verticalAlignment = Alignment.Top
        ) {
            Box(
                modifier = Modifier
                    .size(62.dp)
                    .clip(CircleShape)
                    .background(iconBackground),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = taskIcon(task.title),
                    contentDescription = null,
                    tint = White,
                    modifier = Modifier.size(32.dp)
                )
            }

            Spacer(Modifier.width(15.dp))

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(13.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.Top
                ) {
                    Text(
                        text = task.title,
                        color = White,
                        fontSize = 17.sp,
                        lineHeight = 23.sp,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.weight(1f)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = formatDuration(task.durationMinutes),
                        color = Muted,
                        fontSize = 14.sp,
                        lineHeight = 20.sp,
                        fontWeight = FontWeight.Medium
                    )
                }

                val hasLocation = task.location.isNotBlank()
                val hasEquipment = task.equipment.isNotBlank()
                if (hasLocation || hasEquipment) {
                    FlowRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        if (hasLocation) {
                            TaskTag(text = task.location, icon = Icons.Filled.Place, accent = accent)
                        }
                        if (hasEquipment) {
                            TaskTag(text = task.equipment, icon = Icons.Filled.Build, accent = accent)
                        }
                    }
                }

                if (canEdit) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Filled.DragHandle,
                            contentDescription = "Drag to move time",
                            tint = accent.copy(alpha = 0.76f),
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(Modifier.width(4.dp))
                        Text(
                            text = "Hold and drag to move",
                            color = Muted.copy(alpha = 0.82f),
                            fontSize = 10.sp,
                            lineHeight = 14.sp
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun TaskTag(text: String, icon: ImageVector, accent: Color) {
    Surface(
        modifier = Modifier.widthIn(max = 245.dp),
        color = accent.copy(alpha = 0.11f),
        contentColor = White,
        shape = RoundedCornerShape(50),
        border = BorderStroke(1.dp, accent.copy(alpha = 0.16f)),
        shadowElevation = 0.dp
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 11.dp, vertical = 7.dp),
            horizontalArrangement = Arrangement.spacedBy(7.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = White,
                modifier = Modifier.size(16.dp)
            )
            Text(
                text = text,
                color = White,
                fontSize = 12.sp,
                lineHeight = 16.sp,
                fontWeight = FontWeight.Medium,
                softWrap = true
            )
        }
    }
}

private fun taskIcon(title: String): ImageVector {
    val lower = title.lowercase(Locale.ROOT)
    return when {
        listOf("workout", "gym", "exercise", "training", "ورزش").any(lower::contains) -> Icons.Filled.FitnessCenter
        listOf("class", "lesson", "online", "course", "درس").any(lower::contains) -> Icons.Filled.Laptop
        else -> Icons.Filled.TaskAlt
    }
}

@Composable
private fun EmptyDayState(isLocked: Boolean) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 18.dp)
            .clip(RoundedCornerShape(26.dp))
            .background(Color(0xFF111014))
            .border(1.dp, Color(0xFF292531), RoundedCornerShape(26.dp))
            .padding(horizontal = 22.dp, vertical = 25.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Icon(
            imageVector = Icons.Filled.CalendarToday,
            contentDescription = null,
            tint = Muted,
            modifier = Modifier.size(28.dp)
        )
        Text(
            text = "A little breathing room",
            color = White,
            fontSize = 17.sp,
            fontWeight = FontWeight.SemiBold
        )
        Text(
            text = if (isLocked) "Unlock editing to add a task to this day." else "Tap the + button to add your first task.",
            color = Muted,
            fontSize = 13.sp,
            lineHeight = 19.sp,
            textAlign = TextAlign.Center
        )
    }
}

@Composable
private fun TaskEditorDialog(
    task: PlannerTask?,
    date: LocalDate,
    defaultAccentIndex: Int,
    onDismiss: () -> Unit,
    onSave: (PlannerTask) -> Unit,
    onDelete: (PlannerTask) -> Unit
) {
    var title by remember(task?.id) { mutableStateOf(task?.title.orEmpty()) }
    var startTime by remember(task?.id) { mutableStateOf(task?.let { formatClock(it.startMinutes) } ?: "09:00") }
    var duration by remember(task?.id) { mutableStateOf(task?.let { it.durationMinutes.toString() } ?: "30") }
    var location by remember(task?.id) { mutableStateOf(task?.location.orEmpty()) }
    var equipment by remember(task?.id) { mutableStateOf(task?.equipment.orEmpty()) }
    var error by remember(task?.id) { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = Color(0xFF17131D),
        titleContentColor = White,
        textContentColor = Muted,
        title = {
            Text(
                text = if (task == null) "New task" else "Edit task",
                fontWeight = FontWeight.Bold,
                fontSize = 21.sp
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 500.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(11.dp)
            ) {
                EditorField(
                    value = title,
                    onValueChange = { title = it },
                    label = "Task title",
                    singleLine = false
                )
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    EditorField(
                        value = startTime,
                        onValueChange = { startTime = it },
                        label = "Start (HH:mm)",
                        modifier = Modifier.weight(1f),
                        singleLine = true
                    )
                    EditorField(
                        value = duration,
                        onValueChange = { duration = it.filter(Char::isDigit).take(4) },
                        label = "Minutes",
                        modifier = Modifier.weight(0.82f),
                        keyboardType = KeyboardType.Number,
                        singleLine = true
                    )
                }
                EditorField(
                    value = location,
                    onValueChange = { location = it },
                    label = "Where?  (optional)",
                    singleLine = false
                )
                EditorField(
                    value = equipment,
                    onValueChange = { equipment = it },
                    label = "What do you need?  (optional)",
                    singleLine = false
                )
                Text(
                    text = "Leave either tag empty and it will not appear on the card.",
                    color = Muted,
                    fontSize = 11.sp,
                    lineHeight = 15.sp
                )
                error?.let {
                    Text(text = it, color = Color(0xFFFF8094), fontSize = 12.sp, lineHeight = 17.sp)
                }
            }
        },
        confirmButton = {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (task != null) {
                    TextButton(onClick = { onDelete(task) }) {
                        Icon(Icons.Filled.DeleteOutline, contentDescription = null, tint = Color(0xFFFF8094))
                    }
                } else {
                    Spacer(Modifier.width(4.dp))
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    TextButton(onClick = onDismiss) {
                        Text("Cancel", color = Muted)
                    }
                    Button(
                        onClick = {
                            val parsedTime = parseClock(startTime)
                            val parsedDuration = duration.toIntOrNull()
                            when {
                                title.isBlank() -> error = "Please enter a task title."
                                parsedTime == null -> error = "Enter a valid time, for example 09:30."
                                parsedDuration == null || parsedDuration !in 1..1440 -> error = "Duration must be between 1 and 1440 minutes."
                                else -> {
                                    onSave(
                                        PlannerTask(
                                            id = task?.id ?: java.util.UUID.randomUUID().toString(),
                                            date = task?.date ?: date.toString(),
                                            title = title.trim(),
                                            startMinutes = parsedTime,
                                            durationMinutes = parsedDuration,
                                            location = location.trim(),
                                            equipment = equipment.trim(),
                                            accentIndex = task?.accentIndex ?: defaultAccentIndex
                                        )
                                    )
                                }
                            }
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = Violet, contentColor = White)
                    ) {
                        Text("Save")
                    }
                }
            }
        }
    )
}

@Composable
private fun EditorField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    modifier: Modifier = Modifier.fillMaxWidth(),
    keyboardType: KeyboardType = KeyboardType.Text,
    singleLine: Boolean
) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        modifier = modifier,
        label = { Text(label) },
        keyboardOptions = KeyboardOptions(keyboardType = keyboardType),
        singleLine = singleLine,
        minLines = if (singleLine) 1 else 2,
        colors = OutlinedTextFieldDefaults.colors(
            focusedTextColor = White,
            unfocusedTextColor = White,
            focusedBorderColor = Violet,
            unfocusedBorderColor = Color(0xFF4A4354),
            focusedLabelColor = Violet,
            unfocusedLabelColor = Muted,
            cursorColor = Violet
        )
    )
}

private fun parseClock(value: String): Int? {
    val pieces = value.trim().split(":")
    if (pieces.size != 2) return null
    val hour = pieces[0].toIntOrNull() ?: return null
    val minute = pieces[1].toIntOrNull() ?: return null
    if (hour !in 0..23 || minute !in 0..59) return null
    return hour * 60 + minute
}
