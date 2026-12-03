package com.dayflow.planner.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CalendarToday
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.FitnessCenter
import androidx.compose.material.icons.filled.Laptop
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material.icons.filled.TaskAlt
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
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
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.dayflow.planner.data.PlannerTask
import com.dayflow.planner.data.TaskRepository
import com.dayflow.planner.data.formatClock
import com.dayflow.planner.data.formatDuration
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import java.time.LocalDate
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.roundToInt

private const val MIN_DURATION_MINUTES = 5
private const val MAX_DURATION_MINUTES = 360
private const val DURATION_STEP_MINUTES = 5
private const val MOVE_STEP_MINUTES = 15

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

    val repository = remember(context) {
        TaskRepository(context.applicationContext)
    }

    val density = LocalDensity.current

    val moveStepPixels = with(density) {
        32.dp.toPx()
    }

    var tasks by remember {
        mutableStateOf(repository.load(LocalDate.now()))
    }

    var selectedDate by remember {
        mutableStateOf(LocalDate.now())
    }

    var isLocked by remember {
        mutableStateOf(true)
    }

    var editorVisible by remember {
        mutableStateOf(false)
    }

    var editingTask by remember {
        mutableStateOf<PlannerTask?>(null)
    }

    var currentTime by remember {
        mutableStateOf(LocalTime.now())
    }

    // Debounce writes while dragging/resizing.
    // JSON preparation runs off the UI thread.

    LaunchedEffect(tasks) {

        val snapshot = tasks.toList()

        delay(400L)

        withContext(Dispatchers.IO) {
            repository.save(snapshot)
        }
    }

    // Update the current-time marker once per minute.

    LaunchedEffect(Unit) {

        while (true) {

            delay(60_000L)

            currentTime = LocalTime.now()
        }
    }

    val today = LocalDate.now()

    val dayTasks = remember(tasks, selectedDate) {

        tasks
            .filter { it.date == selectedDate.toString() }
            .sortedBy { it.startMinutes }
    }

    val nowMinutes =
        currentTime.hour * 60 + currentTime.minute

    val nowIndex = if (selectedDate == today) {

        dayTasks.indexOfFirst {
            it.startMinutes >= nowMinutes
        }.let { index ->
            if (index < 0) dayTasks.size else index
        }

    } else {
        -1
    }

    val timelineEntries = remember(
        dayTasks,
        selectedDate,
        today,
        nowIndex
    ) {

        buildList {

            dayTasks.forEachIndexed { index, task ->

                if (selectedDate == today && index == nowIndex) {
                    add(TimelineEntry.CurrentTime)
                }

                add(TimelineEntry.TaskEntry(task))
            }

            if (
                selectedDate == today &&
                nowIndex == dayTasks.size
            ) {
                add(TimelineEntry.CurrentTime)
            }
        }
    }

    // Automatically select a starting time for new tasks.

    val defaultStartMinutes = remember(
        dayTasks,
        selectedDate,
        today,
        currentTime
    ) {

        val currentRoundedUp = (
            (
                (
                    currentTime.hour * 60 +
                    currentTime.minute + 14
                ) / MOVE_STEP_MINUTES
            ) * MOVE_STEP_MINUTES
        ).coerceIn(0, 23 * 60 + 45)

        val fallback = if (selectedDate == today) {
            currentRoundedUp
        } else {
            9 * 60
        }

        val afterExistingTasks = dayTasks.maxOfOrNull { task ->

            val end = task.startMinutes + task.durationMinutes

            (
                (end + MOVE_STEP_MINUTES - 1) /
                    MOVE_STEP_MINUTES
            ) * MOVE_STEP_MINUTES
        }

        maxOf(
            fallback,
            afterExistingTasks ?: fallback
        ).coerceIn(0, 23 * 60 + 45)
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

                        horizontalTravel <= -85.dp.toPx() -> {
                            selectedDate = selectedDate.plusDays(1)
                        }

                        horizontalTravel >= 85.dp.toPx() -> {
                            selectedDate = selectedDate.minusDays(1)
                        }
                    }

                    horizontalTravel = 0f
                },

                onDragCancel = {
                    horizontalTravel = 0f
                }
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

                    Icon(
                        imageVector = Icons.Filled.Add,
                        contentDescription = "Add task",
                        modifier = Modifier.size(28.dp)
                    )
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
                onToggleLock = {
                    isLocked = !isLocked
                }
            )

            Spacer(Modifier.height(35.dp))

            LazyColumn(

                modifier = Modifier.fillMaxSize(),

                contentPadding = PaddingValues(
                    top = 4.dp,
                    bottom = 108.dp
                ),

                verticalArrangement = Arrangement.spacedBy(18.dp)

            ) {

                if (dayTasks.isEmpty()) {

                    if (selectedDate == today) {

                        item(
                            key = "now-marker",
                            contentType = "now"
                        ) {
                            NowTimeIndicator()
                        }
                    }

                    item(
                        key = "empty-state",
                        contentType = "empty"
                    ) {
                        EmptyDayState(isLocked = isLocked)
                    }

                } else {

                    items(

                        items = timelineEntries,

                        key = { entry ->

                            when (entry) {

                                is TimelineEntry.TaskEntry ->
                                    entry.task.id

                                TimelineEntry.CurrentTime ->
                                    "now-marker"
                            }
                        },

                        contentType = { entry ->

                            when (entry) {

                                is TimelineEntry.TaskEntry -> "task"

                                TimelineEntry.CurrentTime -> "now"
                            }
                        }

                    ) { entry ->

                        when (entry) {

                            TimelineEntry.CurrentTime -> {
                                NowTimeIndicator()
                            }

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

                                        val steps = (
                                            dragDistance / moveStepPixels
                                        ).roundToInt()

                                        if (steps != 0) {

                                            val newStart = (
                                                task.startMinutes +
                                                steps * MOVE_STEP_MINUTES
                                            ).coerceIn(0, 23 * 60 + 45)

                                            tasks = tasks.map { current ->

                                                if (current.id == task.id) {
                                                    current.copy(
                                                        startMinutes = newStart
                                                    )
                                                } else {
                                                    current
                                                }
                                            }
                                        }
                                    },

                                    onDurationChange = { newDuration ->

                                        tasks = tasks.map { current ->

                                            if (current.id == task.id) {
                                                current.copy(
                                                    durationMinutes = newDuration
                                                )
                                            } else {
                                                current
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

            defaultStartMinutes = defaultStartMinutes,

            defaultAccentIndex = tasks.size % 2,

            onDismiss = {
                editorVisible = false
            },

            onSave = { updated ->

                tasks = if (tasks.any { it.id == updated.id }) {

                    tasks.map { current ->
                        if (current.id == updated.id) updated else current
                    }

                } else {

                    tasks + updated
                }

                editorVisible = false
            },

            onDelete = { deleted ->

                tasks = tasks.filterNot {
                    it.id == deleted.id
                }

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

        else -> selectedDate.format(
            DateTimeFormatter.ofPattern(
                "d MMM",
                Locale.ENGLISH
            )
        )
    }

    val dateText = selectedDate.format(
        DateTimeFormatter.ofPattern(
            "EEEE, d MMMM",
            Locale.ENGLISH
        )
    )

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
                    fontWeight = FontWeight.ExtraBold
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
                .border(
                    1.dp,
                    Violet.copy(alpha = 0.42f),
                    CircleShape
                )
                .clickable(onClick = onToggleLock),

            contentAlignment = Alignment.Center

        ) {

            Icon(
                imageVector = if (isLocked) {
                    Icons.Filled.Lock
                } else {
                    Icons.Filled.LockOpen
                },
                contentDescription = if (isLocked) {
                    "Unlock editing"
                } else {
                    "Lock editing"
                },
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
                        modifier = Modifier.padding(
                            horizontal = 10.dp,
                            vertical = 5.dp
                        )
                    )
                }

                Spacer(Modifier.width(8.dp))

                Box(
                    Modifier
                        .size(10.dp)
                        .background(Violet, CircleShape)
                )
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
    onDragShift: (Float) -> Unit,
    onDurationChange: (Int) -> Unit
) {

    val accent = if (task.accentIndex % 2 == 0) {
        Mint
    } else {
        Violet
    }

    Row(

        modifier = Modifier.fillMaxWidth(),

        verticalAlignment = Alignment.Top

    ) {

        Column(

            modifier = Modifier.width(78.dp),

            horizontalAlignment = Alignment.Start

        ) {

            Text(
                text = formatClock(task.startMinutes),
                color = White,
                fontSize = 15.sp,
                lineHeight = 19.sp,
                fontWeight = FontWeight.Medium,
                modifier = Modifier.padding(top = 3.dp)
            )

            Spacer(Modifier.height(12.dp))

            Box(
                modifier = Modifier
                    .align(Alignment.End)
                    .padding(end = 3.dp)
                    .size(10.dp)
                    .background(Track, CircleShape)
                    .border(
                        1.dp,
                        Color(0xFF777184),
                        CircleShape
                    )
            )
        }

        Spacer(Modifier.width(10.dp))

        TaskCard(

            task = task,

            accent = accent,

            canEdit = canEdit,

            onEdit = onEdit,

            onDragShift = onDragShift,

            onDurationChange = onDurationChange,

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
    onDurationChange: (Int) -> Unit,
    modifier: Modifier = Modifier
) {

    var dragOffset by remember(task.id) {
        mutableFloatStateOf(0f)
    }

    val dragGesture = if (canEdit) {

        Modifier.pointerInput(task.id, canEdit) {

            var totalDrag = 0f

            detectDragGesturesAfterLongPress(

                onDragStart = {
                    totalDrag = 0f
                },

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

    // Shorter duration means smaller typography and spacing.
    // Text is never restricted to a fixed number of lines.

    val scale = when {

        task.durationMinutes <= 15 -> 0.76f

        task.durationMinutes <= 30 -> 0.82f

        task.durationMinutes <= 45 -> 0.87f

        task.durationMinutes <= 60 -> 0.91f

        task.durationMinutes <= 90 -> 0.96f

        else -> 1f
    }

    val titleSize = (
        17f * scale
    ).coerceAtLeast(12.5f).sp

    val tagSize = (
        12.5f * scale
    ).coerceAtLeast(10f).sp

    val contentSpacing = (
        10f * scale
    ).coerceAtLeast(6f).dp

    val verticalPadding = (
        15f * scale
    ).coerceAtLeast(9f).dp

    val iconSize = (
        50f * scale
    ).coerceAtLeast(38f).dp

    val cardBackground = if (accent == Mint) {
        MintCard
    } else {
        VioletCard
    }

    val iconBackground = if (accent == Mint) {
        MintSoft
    } else {
        VioletSoft
    }

    val cardShape = RoundedCornerShape(27.dp)

    Column(

        modifier = modifier
            .graphicsLayer {
                translationY = dragOffset
            }
            .then(dragGesture)
            .clickable(
                enabled = canEdit,
                onClick = onEdit
            )
            .clip(cardShape)
            .background(cardBackground)
            .border(
                1.dp,
                accent.copy(alpha = 0.34f),
                cardShape
            )
            .drawBehind {

                drawRoundRect(
                    color = accent,
                    size = Size(
                        width = 5.dp.toPx(),
                        height = size.height
                    ),
                    cornerRadius = CornerRadius(
                        27.dp.toPx(),
                        27.dp.toPx()
                    )
                )
            }
            .heightIn(min = 88.dp)
            .padding(
                start = 15.dp,
                end = 13.dp,
                top = verticalPadding,
                bottom = verticalPadding
            ),

        verticalArrangement = Arrangement.spacedBy(contentSpacing)

    ) {

        // Task title and icon.

        Row(

            modifier = Modifier.fillMaxWidth(),

            verticalAlignment = Alignment.Top

        ) {

            Box(

                modifier = Modifier
                    .size(iconSize)
                    .clip(RoundedCornerShape(15.dp))
                    .background(iconBackground),

                contentAlignment = Alignment.Center

            ) {

                Icon(
                    imageVector = taskIcon(task.title),
                    contentDescription = null,
                    tint = White,
                    modifier = Modifier.size(
                        (iconSize.value * 0.52f).dp
                    )
                )
            }

            Spacer(Modifier.width(12.dp))

            Text(

                text = task.title,

                modifier = Modifier.weight(1f),

                color = White,

                fontSize = titleSize,

                lineHeight = (titleSize.value * 1.28f).sp,

                fontWeight = FontWeight.SemiBold,

                softWrap = true
            )
        }

        // Location tag.

        if (task.location.isNotBlank()) {

            TaskTag(
                label = "WHERE",
                value = task.location,
                accent = accent,
                fontSize = tagSize
            )
        }

        // Equipment tag.

        if (task.equipment.isNotBlank()) {

            TaskTag(
                label = "NEEDS",
                value = task.equipment,
                accent = accent,
                fontSize = tagSize
            )
        }

        // Duration and resize handle.

        Row(

            modifier = Modifier.fillMaxWidth(),

            verticalAlignment = Alignment.CenterVertically

        ) {

            Text(
                text = formatDuration(task.durationMinutes),
                color = accent,
                fontSize = tagSize,
                fontWeight = FontWeight.Bold
            )

            if (canEdit) {

                Spacer(Modifier.width(10.dp))

                DurationHandle(

                    taskId = task.id,

                    durationMinutes = task.durationMinutes,

                    accent = accent,

                    onDurationChange = onDurationChange,

                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}


@Composable
private fun TaskTag(
    label: String,
    value: String,
    accent: Color,
    fontSize: androidx.compose.ui.unit.TextUnit
) {

    val shape = RoundedCornerShape(11.dp)

    Row(

        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(accent.copy(alpha = 0.09f))
            .border(
                1.dp,
                accent.copy(alpha = 0.18f),
                shape
            )
            .padding(
                horizontal = 10.dp,
                vertical = 7.dp
            ),

        verticalAlignment = Alignment.Top

    ) {

        Text(
            text = label,
            color = accent,
            fontSize = (
                fontSize.value * 0.72f
            ).coerceAtLeast(8f).sp,
            fontWeight = FontWeight.Bold
        )

        Spacer(Modifier.width(9.dp))

        Text(

            text = value,

            modifier = Modifier.weight(1f),

            color = White,

            fontSize = fontSize,

            lineHeight = (fontSize.value * 1.3f).sp,

            fontWeight = FontWeight.Medium,

            softWrap = true
        )
    }
}


@Composable
private fun DurationHandle(
    taskId: String,
    durationMinutes: Int,
    accent: Color,
    onDurationChange: (Int) -> Unit,
    modifier: Modifier = Modifier
) {

    val density = LocalDensity.current

    val latestDuration = rememberUpdatedState(durationMinutes)

    val latestOnChange = rememberUpdatedState(onDurationChange)

    BoxWithConstraints(

        modifier = modifier
            .fillMaxWidth()
            .height(34.dp)

    ) {

        val thumbSize = 18.dp

        val travel = (
            maxWidth - thumbSize
        ).coerceAtLeast(0.dp)

        val travelPx = with(density) {
            travel.toPx()
        }

        val totalSteps = (
            (
                MAX_DURATION_MINUTES - MIN_DURATION_MINUTES
            ) / DURATION_STEP_MINUTES
        ).toFloat()

        val fraction = (

            (
                durationMinutes - MIN_DURATION_MINUTES
            ).toFloat() /

            (
                MAX_DURATION_MINUTES - MIN_DURATION_MINUTES
            ).toFloat()

        ).coerceIn(0f, 1f)

        // Large touch area for easier adjustment.

        Box(

            modifier = Modifier
                .fillMaxSize()
                .pointerInput(taskId, travelPx) {

                    var totalDrag = 0f

                    var startingDuration = latestDuration.value

                    detectHorizontalDragGestures(

                        onDragStart = {

                            totalDrag = 0f

                            startingDuration = latestDuration.value
                        },

                        onHorizontalDrag = { change, dragAmount ->

                            change.consume()

                            totalDrag += dragAmount

                            val pixelsPerStep = (
                                travelPx / totalSteps
                            ).coerceAtLeast(1f)

                            val steps = (
                                totalDrag / pixelsPerStep
                            ).roundToInt()

                            val newDuration = (
                                startingDuration +
                                steps * DURATION_STEP_MINUTES
                            ).coerceIn(
                                MIN_DURATION_MINUTES,
                                MAX_DURATION_MINUTES
                            )

                            latestOnChange.value(newDuration)
                        },

                        onDragEnd = {
                            totalDrag = 0f
                        },

                        onDragCancel = {
                            totalDrag = 0f
                        }
                    )
                }
        )

        // Background track.

        Box(

            modifier = Modifier
                .align(Alignment.CenterStart)
                .padding(horizontal = thumbSize / 2)
                .fillMaxWidth()
                .height(4.dp)
                .clip(CircleShape)
                .background(accent.copy(alpha = 0.24f))
        )

        // Active track.

        Box(

            modifier = Modifier
                .align(Alignment.CenterStart)
                .padding(start = thumbSize / 2)
                .width(travel * fraction)
                .height(4.dp)
                .clip(CircleShape)
                .background(accent)
        )

        // Draggable thumb.

        Box(

            modifier = Modifier
                .align(Alignment.CenterStart)
                .offset(x = travel * fraction)
                .size(thumbSize)
                .clip(CircleShape)
                .background(accent)
                .border(
                    2.dp,
                    White.copy(alpha = 0.85f),
                    CircleShape
                )
        )
    }
}


private fun taskIcon(title: String): ImageVector {

    val lower = title.lowercase(Locale.ROOT)

    return when {

        lower.contains("workout") ||
        lower.contains("gym") ||
        lower.contains("exercise") ||
        lower.contains("training") ||
        lower.contains("ورزش") -> Icons.Filled.FitnessCenter

        lower.contains("class") ||
        lower.contains("lesson") ||
        lower.contains("online") ||
        lower.contains("course") ||
        lower.contains("درس") -> Icons.Filled.Laptop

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
            .border(
                1.dp,
                Color(0xFF292531),
                RoundedCornerShape(26.dp)
            )
            .padding(
                horizontal = 22.dp,
                vertical = 25.dp
            ),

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
            text = if (isLocked) {
                "Unlock editing to add a task to this day."
            } else {
                "Tap the + button to add your first task."
            },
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
    defaultStartMinutes: Int,
    defaultAccentIndex: Int,
    onDismiss: () -> Unit,
    onSave: (PlannerTask) -> Unit,
    onDelete: (PlannerTask) -> Unit
) {

    var title by remember(task?.id) {
        mutableStateOf(task?.title.orEmpty())
    }

    var location by remember(task?.id) {
        mutableStateOf(task?.location.orEmpty())
    }

    var equipment by remember(task?.id) {
        mutableStateOf(task?.equipment.orEmpty())
    }

    var error by remember(task?.id) {
        mutableStateOf<String?>(null)
    }

    AlertDialog(

        onDismissRequest = onDismiss,

        containerColor = Color(0xFF17131D),

        titleContentColor = White,

        textContentColor = Muted,

        title = {

            Text(
                text = if (task == null) {
                    "New task"
                } else {
                    "Edit task"
                },
                fontWeight = FontWeight.Bold,
                fontSize = 21.sp
            )
        },

        text = {

            Column(

                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 470.dp)
                    .verticalScroll(rememberScrollState()),

                verticalArrangement = Arrangement.spacedBy(12.dp)

            ) {

                EditorField(
                    value = title,
                    onValueChange = { title = it },
                    label = "Task title"
                )

                EditorField(
                    value = location,
                    onValueChange = { location = it },
                    label = "Where?  (optional)"
                )

                EditorField(
                    value = equipment,
                    onValueChange = { equipment = it },
                    label = "What do you need?  (optional)"
                )

                Text(

                    text = "The start time is placed automatically. Long-press a card to move it, and use the handle at the bottom of the card to change its duration.",

                    color = Muted,

                    fontSize = 11.sp,

                    lineHeight = 16.sp
                )

                error?.let { message ->

                    Text(
                        text = message,
                        color = Color(0xFFFF8094),
                        fontSize = 12.sp,
                        lineHeight = 17.sp
                    )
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

                    TextButton(
                        onClick = {
                            onDelete(task)
                        }
                    ) {

                        Icon(
                            Icons.Filled.DeleteOutline,
                            contentDescription = "Delete task",
                            tint = Color(0xFFFF8094)
                        )
                    }

                } else {

                    Spacer(Modifier.width(4.dp))
                }

                Row(verticalAlignment = Alignment.CenterVertically) {

                    TextButton(onClick = onDismiss) {

                        Text(
                            "Cancel",
                            color = Muted
                        )
                    }

                    Button(

                        onClick = {

                            if (title.isBlank()) {

                                error = "Please enter a task title."

                            } else {

                                onSave(

                                    PlannerTask(

                                        id = task?.id
                                            ?: java.util.UUID.randomUUID().toString(),

                                        date = task?.date
                                            ?: date.toString(),

                                        title = title.trim(),

                                        startMinutes = task?.startMinutes
                                            ?: defaultStartMinutes,

                                        durationMinutes = task?.durationMinutes
                                            ?: 30,

                                        location = location.trim(),

                                        equipment = equipment.trim(),

                                        accentIndex = task?.accentIndex
                                            ?: defaultAccentIndex
                                    )
                                )
                            }
                        },

                        colors = ButtonDefaults.buttonColors(
                            containerColor = Violet,
                            contentColor = White
                        )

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
    label: String
) {

    OutlinedTextField(

        value = value,

        onValueChange = onValueChange,

        modifier = Modifier.fillMaxWidth(),

        label = {
            Text(label)
        },

        keyboardOptions = KeyboardOptions(
            keyboardType = KeyboardType.Text
        ),

        singleLine = false,

        minLines = 2,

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
