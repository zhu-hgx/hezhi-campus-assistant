package com.hezhi.assistant.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Checklist
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.FilterList
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.hezhi.assistant.data.Course
import com.hezhi.assistant.data.CourseSlot
import com.hezhi.assistant.data.CourseSources
import com.hezhi.assistant.data.Timetable
import com.hezhi.assistant.data.TimetableRules
import com.hezhi.assistant.timetable.CourseWeeks
import com.hezhi.assistant.timetable.PeriodRule
import com.hezhi.assistant.timetable.PeriodTime
import com.hezhi.assistant.timetable.PeriodTimes
import com.hezhi.assistant.ui.CalloutBox
import com.hezhi.assistant.ui.CalloutTone
import com.hezhi.assistant.ui.EmptyStateCard
import com.hezhi.assistant.ui.GlassCard
import com.hezhi.assistant.ui.GlassIconButton
import com.hezhi.assistant.ui.HezhiSecondaryButton
import com.hezhi.assistant.ui.HezhiTextField
import com.hezhi.assistant.ui.TagChip
import com.hezhi.assistant.ui.courseColorKeyForName
import com.hezhi.assistant.ui.courseColorOptions
import com.hezhi.assistant.ui.coursePalette
import com.hezhi.assistant.ui.rememberOriginHandle
import com.hezhi.assistant.ui.theme.HezhiColors
import com.hezhi.assistant.ui.theme.HezhiPageTokens
import com.hezhi.assistant.ui.trackOrigin
import java.time.LocalDate
import java.time.format.DateTimeFormatter

private val ManageWeekdayNames = listOf("周一", "周二", "周三", "周四", "周五", "周六", "周日")
private val ManageTimeFormat = DateTimeFormatter.ofPattern("HH:mm")

internal data class CourseFormState(
    val timetableId: String,
    val id: String? = null,
    val name: String = "",
    val slots: List<CourseSlot> = listOf(CourseSlot(1, 1, 2)),
    val weeks: String = "",
    val classroom: String = "",
    val teacher: String = "",
    val campus: String = "",
    val color: String = "",
    val source: String = CourseSources.MANUAL,
) {
    companion object {
        fun from(course: Course, timetableId: String = course.timetableId): CourseFormState =
            CourseFormState(
                timetableId = timetableId,
                id = course.id,
                name = course.name,
                slots = course.slots,
                weeks = course.weeks,
                classroom = course.classroom,
                teacher = course.teacher,
                campus = course.campus,
                color = course.color.ifBlank { courseColorKeyForName(course.name) },
                source = course.source,
            )

        fun newFor(timetable: Timetable, slot: CourseSlot): CourseFormState {
            val free = TimetableRules.freeWeeks(
                timetable.courses,
                listOf(slot),
                maxOf(timetable.totalWeeks, 1),
            )
            return CourseFormState(
                timetableId = timetable.id,
                slots = listOf(slot),
                weeks = TimetableRules.compactWeekLabel(free),
                color = nextCourseColor(timetable),
            )
        }
    }

    fun toCourse(): Course {
        val primary = slots.firstOrNull() ?: CourseSlot(1, 1, 2)
        return Course(
            id = id.orEmpty(),
            name = name.trim(),
            weekday = primary.weekday,
            startPeriod = primary.startPeriod,
            endPeriod = primary.endPeriod,
            weeks = weeks.trim(),
            classroom = classroom.trim(),
            source = source,
            teacher = teacher.trim(),
            campus = campus.trim(),
            timetableId = timetableId,
            additionalSlots = slots.drop(1),
            color = color,
        )
    }
}

private fun nextCourseColor(timetable: Timetable): String {
    val used = timetable.courses.map { it.color.ifBlank { courseColorKeyForName(it.name) } }.toSet()
    return courseColorOptions.firstOrNull { it.key !in used }?.key
        ?: courseColorOptions[timetable.courses.size % courseColorOptions.size].key
}

private fun parseIsoDate(raw: String?): LocalDate? =
    raw?.trim()?.takeIf { it.isNotBlank() }?.let {
        runCatching { LocalDate.parse(it) }.getOrNull()
    }

private fun weekdayName(day: Int): String = ManageWeekdayNames.getOrElse(day - 1) { "周?" }

private fun timetableDateLine(timetable: Timetable): String {
    val date = parseIsoDate(timetable.semesterStart)
    val start = date?.let { "${it.monthValue}月${it.dayOfMonth}日开学" } ?: "未设置开学日期"
    return "$start | 共${timetable.totalWeeks}周"
}

private fun slotLabel(slot: CourseSlot): String =
    "${weekdayName(slot.weekday)} 第${slot.startPeriod}-${slot.endPeriod}节"

private fun slotTimeRange(periods: List<PeriodTime>, slot: CourseSlot): String? {
    val range = PeriodTimes.range(periods, slot.startPeriod, slot.endPeriod) ?: return null
    return "${range.first.format(ManageTimeFormat)} - ${range.second.format(ManageTimeFormat)}"
}

private fun weekLabel(weeks: String): String {
    val text = weeks.trim()
    return when {
        text.isBlank() -> "未设置上课周数"
        text.startsWith("第") -> text
        else -> "第$text"
    }
}

@Composable
private fun PageTopBar(
    title: String,
    subtitle: String? = null,
    onBack: () -> Unit,
    action: (@Composable () -> Unit)? = null,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .statusBarsPadding()
            .padding(start = 20.dp, end = 12.dp, top = 8.dp, bottom = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        GlassIconButton(
            icon = Icons.AutoMirrored.Rounded.ArrowBack,
            contentDescription = "返回",
            onClick = onBack,
        )
        Spacer(Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleLarge,
                color = HezhiColors.Ink,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            if (!subtitle.isNullOrBlank()) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = HezhiColors.Titanium,
                )
            }
        }
        action?.invoke()
    }
}

private enum class TimetableSort(val label: String) {
    ORIGINAL("默认顺序"),
    RECENT("最近获取"),
    NAME("名称排序"),
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun TimetableManagePage(
    timetables: List<Timetable>,
    onBack: () -> Unit,
    onEdit: (Timetable, Offset) -> Unit,
    onSetCurrent: (Timetable, Offset) -> Unit,
    onSetSemester: (Timetable, Offset) -> Unit,
    onRename: (Timetable, String) -> String?,
    onDelete: (Timetable) -> Unit,
) {
    var sort by rememberSaveable { mutableStateOf(TimetableSort.ORIGINAL.name) }
    var sourceFilter by rememberSaveable { mutableStateOf("all") }
    var menuOpen by remember { mutableStateOf(false) }
    var renameTarget by remember { mutableStateOf<Timetable?>(null) }
    var renameText by remember { mutableStateOf("") }
    var renameError by remember { mutableStateOf<String?>(null) }
    var deleteTarget by remember { mutableStateOf<Timetable?>(null) }
    val listState = rememberLazyListState()
    val visible = remember(timetables, sort, sourceFilter) {
        val base = timetables.filter { sourceFilter == "all" || it.source == sourceFilter }
        val sortMode = runCatching { TimetableSort.valueOf(sort) }.getOrDefault(TimetableSort.ORIGINAL)
        when (sortMode) {
            TimetableSort.ORIGINAL -> base
            TimetableSort.RECENT -> base.sortedByDescending { it.createdAt }
            TimetableSort.NAME -> base.sortedBy { it.name }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(HezhiColors.Air),
    ) {
        PageTopBar(
            title = "课表管理",
            onBack = onBack,
            action = {
                Box {
                    GlassIconButton(
                        icon = Icons.Rounded.Checklist,
                        contentDescription = "筛选或排序",
                        onClick = { menuOpen = true },
                    )
                    DropdownMenu(
                        expanded = menuOpen,
                        onDismissRequest = { menuOpen = false },
                    ) {
                        DropdownMenuItem(
                            text = { Text("排序方式", color = HezhiColors.Titanium, style = MaterialTheme.typography.labelSmall) },
                            enabled = false,
                            onClick = {},
                        )
                        TimetableSort.entries.forEach { mode ->
                            MenuOption(
                                text = mode.label,
                                selected = sort == mode.name,
                                onClick = {
                                    sort = mode.name
                                    menuOpen = false
                                },
                            )
                        }
                        DropdownMenuItem(
                            text = { Text("按来源筛选", color = HezhiColors.Titanium, style = MaterialTheme.typography.labelSmall) },
                            enabled = false,
                            onClick = {},
                        )
                        MenuOption(
                            text = "全部来源",
                            selected = sourceFilter == "all",
                            onClick = {
                                sourceFilter = "all"
                                menuOpen = false
                            },
                        )
                        listOf(
                            CourseSources.ACADEMIC,
                            CourseSources.WEB,
                            CourseSources.OCR,
                            CourseSources.MANUAL,
                            CourseSources.LEGACY,
                        ).forEach { source ->
                            MenuOption(
                                text = CourseSources.label(source),
                                selected = sourceFilter == source,
                                onClick = {
                                    sourceFilter = source
                                    menuOpen = false
                                },
                            )
                        }
                    }
                }
            },
        )
        Text(
            text = "提示：点击每张课表右上角「⋮」可修改开学时间、重命名或删除；首次切换到未设置开学日期的课表时会提示设置。",
            style = MaterialTheme.typography.bodySmall,
            color = HezhiColors.Titanium2,
            modifier = Modifier.padding(horizontal = 20.dp, vertical = 4.dp),
        )
        LazyColumn(
            state = listState,
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .navigationBarsPadding(),
            contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 8.dp, bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            if (timetables.isEmpty()) {
                item {
                    EmptyStateCard(
                        icon = Icons.Rounded.CalendarMonth,
                        title = "还没有课表",
                        message = "可以从课程操作导入图片或登录学校系统生成课表；已有课表不会被新导入覆盖。",
                    )
                }
            } else if (visible.isEmpty()) {
                item {
                    EmptyStateCard(
                        icon = Icons.Rounded.FilterList,
                        title = "没有符合条件的课表",
                        message = "可点击右上角筛选/排序图标切换来源或排序方式。",
                    )
                }
            } else {
                items(visible, key = { it.id }) { table ->
                    TimetableManageCard(
                        timetable = table,
                        onEdit = onEdit,
                        onSetCurrent = onSetCurrent,
                        onSetSemester = onSetSemester,
                        onRename = { target ->
                            renameTarget = target
                            renameText = target.name
                            renameError = null
                        },
                        onDelete = { target -> deleteTarget = target },
                    )
                }
            }
            item {
                HezhiSecondaryButton(
                    text = "新建课表（暂未开放）",
                    onClick = {},
                    enabled = false,
                    icon = Icons.Rounded.Add,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }
    }

    renameTarget?.let { target ->
        AlertDialog(
            onDismissRequest = { renameTarget = null },
            title = { Text("重命名课表") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    HezhiTextField(
                        value = renameText,
                        onValueChange = {
                            renameText = it
                            renameError = null
                        },
                        label = "课表名称",
                        placeholder = "例如：课程表",
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                    )
                    renameError?.let {
                        Text(it, color = HezhiColors.Ember, style = MaterialTheme.typography.bodySmall)
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    val error = onRename(target, renameText)
                    if (error == null) renameTarget = null else renameError = error
                }) { Text("确定") }
            },
            dismissButton = {
                TextButton(onClick = { renameTarget = null }) { Text("取消") }
            },
        )
    }

    deleteTarget?.let { target ->
        AlertDialog(
            onDismissRequest = { deleteTarget = null },
            title = { Text("删除课表？") },
            text = {
                Text(
                    "将删除「${target.name}」及其 ${target.courses.size} 门课程。" +
                        if (target.isCurrent) "它是当前课表，删除后会自动切换到其余课表中最近获取的一张。" else "",
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    onDelete(target)
                    deleteTarget = null
                }) { Text("删除", color = HezhiColors.Ember) }
            },
            dismissButton = {
                TextButton(onClick = { deleteTarget = null }) { Text("取消") }
            },
        )
    }
}

@Composable
private fun MenuOption(
    text: String,
    selected: Boolean,
    onClick: () -> Unit,
) {
    DropdownMenuItem(
        text = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = text,
                    color = if (selected) HezhiPageTokens.PrimaryButton else HezhiColors.Ink,
                    fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                )
                if (selected) {
                    Spacer(Modifier.width(8.dp))
                    Icon(
                        imageVector = Icons.Rounded.Check,
                        contentDescription = null,
                        tint = HezhiPageTokens.PrimaryButton,
                        modifier = Modifier.size(16.dp),
                    )
                }
            }
        },
        onClick = onClick,
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun TimetableManageCard(
    timetable: Timetable,
    onEdit: (Timetable, Offset) -> Unit,
    onSetCurrent: (Timetable, Offset) -> Unit,
    onSetSemester: (Timetable, Offset) -> Unit,
    onRename: (Timetable) -> Unit,
    onDelete: (Timetable) -> Unit,
) {
    var menuOpen by remember { mutableStateOf(false) }
    val editHandle = rememberOriginHandle()
    val setCurrentHandle = rememberOriginHandle()
    val menuHandle = rememberOriginHandle()
    GlassCard(
        shape = RoundedCornerShape(24.dp),
        contentPadding = PaddingValues(16.dp),
        containerColor = if (timetable.isCurrent) HezhiPageTokens.PrimaryButtonContainer else HezhiColors.Paper,
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = timetable.name,
                style = MaterialTheme.typography.titleMedium,
                color = HezhiColors.Ink,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
            Spacer(Modifier.width(8.dp))
            if (timetable.isCurrent) {
                CurrentBadge()
            } else {
                SetCurrentButton(
                    onClick = { onSetCurrent(timetable, setCurrentHandle.center()) },
                    modifier = Modifier.trackOrigin(setCurrentHandle),
                )
            }
            Box(modifier = Modifier.trackOrigin(menuHandle)) {
                IconButton(
                    onClick = { menuOpen = true },
                    modifier = Modifier.size(34.dp),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.MoreVert,
                        contentDescription = "更多操作",
                        tint = HezhiColors.Titanium,
                    )
                }
                DropdownMenu(
                    expanded = menuOpen,
                    onDismissRequest = { menuOpen = false },
                ) {
                    DropdownMenuItem(
                        text = {
                            Text(
                                if (timetable.isCurrent) "修改当前课表开学时间"
                                else "设为当前并修改开学时间",
                            )
                        },
                        onClick = {
                            menuOpen = false
                            onSetSemester(timetable, menuHandle.center())
                        },
                    )
                    DropdownMenuItem(
                        text = { Text("重命名") },
                        onClick = {
                            menuOpen = false
                            onRename(timetable)
                        },
                    )
                    DropdownMenuItem(
                        text = { Text("删除", color = HezhiColors.Ember) },
                        onClick = {
                            menuOpen = false
                            onDelete(timetable)
                        },
                    )
                }
            }
        }
        Spacer(Modifier.height(8.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = timetableDateLine(timetable),
                style = MaterialTheme.typography.bodyMedium,
                color = HezhiColors.Titanium,
                modifier = Modifier.weight(1f),
            )
            Spacer(Modifier.width(10.dp))
            Box(modifier = Modifier.trackOrigin(editHandle)) {
                BluePillButton(
                    text = "编辑",
                    onClick = { onEdit(timetable, editHandle.center()) },
                    modifier = Modifier.width(72.dp),
                )
            }
        }
    }
}

@Composable
private fun CurrentBadge() {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(50))
            .background(HezhiPageTokens.PrimaryButton)
            .padding(horizontal = 9.dp, vertical = 4.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = "当前",
            color = Color.White,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.SemiBold,
        )
    }
}

@Composable
private fun SetCurrentButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(50))
            .background(HezhiPageTokens.PrimaryButtonContainer)
            .clickable(onClick = onClick)
            .padding(horizontal = 9.dp, vertical = 4.dp),
    ) {
        Text(
            text = "设为当前",
            color = HezhiPageTokens.PrimaryButton,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Medium,
        )
    }
}

@Composable
private fun BluePillButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    Button(
        onClick = onClick,
        enabled = enabled,
        modifier = modifier.height(38.dp),
        shape = RoundedCornerShape(50),
        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 0.dp),
        colors = ButtonDefaults.buttonColors(
            containerColor = HezhiPageTokens.PrimaryButton,
            contentColor = Color.White,
            disabledContainerColor = HezhiPageTokens.DisabledButton,
            disabledContentColor = HezhiPageTokens.DisabledButtonContent,
        ),
        elevation = ButtonDefaults.buttonElevation(0.dp, 0.dp),
    ) {
        Text(text, style = MaterialTheme.typography.labelLarge)
    }
}

@Composable
private fun SoftPillButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    Button(
        onClick = onClick,
        enabled = enabled,
        modifier = modifier.height(38.dp),
        shape = RoundedCornerShape(50),
        contentPadding = PaddingValues(horizontal = 15.dp, vertical = 0.dp),
        colors = ButtonDefaults.buttonColors(
            containerColor = HezhiColors.Paper,
            contentColor = HezhiColors.Ink,
            disabledContainerColor = HezhiColors.Paper,
            disabledContentColor = HezhiColors.Titanium2,
        ),
        elevation = ButtonDefaults.buttonElevation(0.dp, 0.dp),
    ) {
        Text(text, style = MaterialTheme.typography.labelLarge)
    }
}

@Composable
internal fun TimetableEditPage(
    timetable: Timetable,
    periods: List<PeriodTime>,
    rule: PeriodRule,
    showWeekend: Boolean,
    onBack: () -> Unit,
    onCourseClick: (Course, Offset) -> Unit,
    onNewCourse: (CourseSlot, Offset) -> Unit,
    onPeriodClick: (Offset) -> Unit,
) {
    val today = LocalDate.now()
    val startDate = parseIsoDate(timetable.semesterStart)
    val totalWeeks = maxOf(1, timetable.totalWeeks)
    val currentWeek = CourseWeeks.currentWeek(startDate, today)
    var week by rememberSaveable { mutableIntStateOf((currentWeek ?: 1).coerceIn(1, totalWeeks)) }
    var selectedBlankCell by remember { mutableStateOf<Pair<Int, Int>?>(null) }
    val orderedPeriods = remember(periods) { periods.sortedBy { it.period } }
    val weekCourses = remember(timetable.courses, week) {
        timetable.courses.filter { CourseWeeks.includes(it.weeks, week) }
    }
    val weekStartDate = CourseWeeks.weekStart(startDate, week)

    LaunchedEffect(week) { selectedBlankCell = null }
    LaunchedEffect(totalWeeks) {
        if (week > totalWeeks) week = totalWeeks
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(HezhiColors.Air),
    ) {
        PageTopBar(
            title = timetable.name,
            subtitle = "共 ${timetable.totalWeeks} 周 · 点击空白格添加课程，点左侧节次设置上课时间",
            onBack = onBack,
        )
        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .navigationBarsPadding()
                .padding(horizontal = 20.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                GlassIconButton(
                    icon = Icons.Rounded.ChevronLeft,
                    contentDescription = "上一周",
                    onClick = { week = (week - 1).coerceAtLeast(1) },
                    enabled = week > 1,
                )
                Text(
                    text = "第 $week 周",
                    style = MaterialTheme.typography.titleMedium,
                    color = HezhiColors.Ink,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.weight(1f),
                )
                GlassIconButton(
                    icon = Icons.Rounded.ChevronRight,
                    contentDescription = "下一周",
                    onClick = { week = (week + 1).coerceAtMost(totalWeeks) },
                    enabled = week < totalWeeks,
                )
            }
            Spacer(Modifier.height(8.dp))
            WeekScheduleGrid(
                courses = weekCourses,
                week = week,
                weekStartDate = weekStartDate,
                selectedDate = today,
                today = today,
                showWeekend = showWeekend,
                periods = orderedPeriods,
                rule = rule,
                onPeriodClick = onPeriodClick,
                onCourseClick = { course, origin ->
                    selectedBlankCell = null
                    onCourseClick(course, origin)
                },
                editable = true,
                selectedBlankCell = selectedBlankCell,
                onBlankCellClick = { day, period, origin ->
                    val cell = day to period
                    if (selectedBlankCell == cell) {
                        selectedBlankCell = null
                        onNewCourse(CourseSlot(day, period, period), origin)
                    } else {
                        selectedBlankCell = cell
                    }
                },
            )
            Spacer(Modifier.height(18.dp))
            Text(
                text = "先点空白格显示「＋」，再点「＋」新建课程；点击已有课程可查看详情。",
                style = MaterialTheme.typography.bodySmall,
                color = HezhiColors.Titanium2,
                modifier = Modifier.padding(horizontal = 4.dp),
            )
            Spacer(Modifier.height(26.dp))
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun CourseDetailSheet(
    course: Course,
    periods: List<PeriodTime>,
    onDismiss: () -> Unit,
    onEdit: () -> Unit,
    onAdd: () -> Unit,
) {
    val palette = coursePalette(course)
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = HezhiColors.Air,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        dragHandle = null,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(top = 18.dp, bottom = 24.dp),
        ) {
            Box(modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = "课程详情",
                    style = MaterialTheme.typography.titleLarge,
                    color = HezhiColors.Ink,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.align(Alignment.Center),
                )
                SoftPillButton(
                    text = "添加",
                    onClick = onAdd,
                    modifier = Modifier.align(Alignment.CenterEnd),
                )
            }
            Spacer(Modifier.height(18.dp))
            GlassCard(
                shape = RoundedCornerShape(24.dp),
                contentPadding = PaddingValues(18.dp),
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = course.name,
                        style = MaterialTheme.typography.titleLarge,
                        color = palette.accent,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.weight(1f),
                    )
                    TextButton(onClick = onEdit) {
                        Text("编辑", color = palette.accent, style = MaterialTheme.typography.labelLarge)
                    }
                }
                Spacer(Modifier.height(4.dp))
                Text(
                    text = weekLabel(course.weeks),
                    style = MaterialTheme.typography.bodyMedium,
                    color = HezhiColors.Titanium,
                )
                course.slots.forEach { slot ->
                    val time = slotTimeRange(periods, slot)
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = buildString {
                            append(weekdayName(slot.weekday))
                            append(" | ")
                            append("第${slot.startPeriod}-${slot.endPeriod}节")
                            if (time != null) {
                                append(" | ")
                                append(time)
                            }
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = HezhiColors.Ink,
                    )
                }
                Spacer(Modifier.height(12.dp))
                Row(modifier = Modifier.fillMaxWidth()) {
                    DetailField(
                        label = "教室",
                        value = course.classroom.ifBlank { "未填写" },
                        modifier = Modifier.weight(1f),
                    )
                    Spacer(Modifier.width(12.dp))
                    DetailField(
                        label = "教师",
                        value = course.teacher.ifBlank { "未填写" },
                        modifier = Modifier.weight(1f),
                    )
                }
                if (course.campus.isNotBlank()) {
                    Spacer(Modifier.height(8.dp))
                    DetailField(label = "校区", value = course.campus)
                }
                Spacer(Modifier.height(10.dp))
                Text(
                    text = "来源：${CourseSources.label(course.source)}",
                    style = MaterialTheme.typography.bodySmall,
                    color = HezhiColors.Titanium2,
                )
            }
        }
    }
}

@Composable
private fun DetailField(
    label: String,
    value: String,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = HezhiColors.Titanium2,
        )
        Spacer(Modifier.height(2.dp))
        Text(
            text = value,
            style = MaterialTheme.typography.bodyMedium,
            color = HezhiColors.Ink,
        )
    }
}

@Composable
internal fun CourseFormPage(
    initial: CourseFormState,
    periods: List<PeriodTime>,
    onCancel: () -> Unit,
    onDone: (CourseFormState) -> String?,
    onDelete: ((Offset) -> Unit)?,
) {
    var form by remember(initial) { mutableStateOf(initial) }
    var error by remember { mutableStateOf<String?>(null) }
    var slotEditorIndex by remember { mutableStateOf<Int?>(null) }
    var slotEditorValue by remember { mutableStateOf<CourseSlot?>(null) }
    val scrollState = rememberScrollState()
    val maxPeriod = remember(periods) {
        periods.maxOfOrNull { it.period }?.coerceAtLeast(1) ?: 20
    }
    val deleteHandle = rememberOriginHandle()

    fun update(next: CourseFormState) {
        form = next
        error = null
    }

    LaunchedEffect(error) {
        if (error != null) scrollState.animateScrollTo(0)
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(HezhiColors.Air)
            .imePadding(),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(horizontal = 20.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            SoftPillButton(
                text = "取消",
                onClick = onCancel,
                modifier = Modifier.width(72.dp),
            )
            Text(
                text = if (form.id == null) "新建课程" else "编辑课程",
                style = MaterialTheme.typography.titleLarge,
                color = HezhiColors.Ink,
                fontWeight = FontWeight.SemiBold,
                textAlign = TextAlign.Center,
                modifier = Modifier.weight(1f),
            )
            BluePillButton(
                text = "完成",
                onClick = { error = onDone(form) },
                modifier = Modifier.width(72.dp),
                enabled = form.name.isNotBlank(),
            )
        }
        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(scrollState)
                .navigationBarsPadding()
                .padding(horizontal = 20.dp)
                .padding(top = 10.dp, bottom = 26.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            error?.let { message ->
                CalloutBox(text = message, tone = CalloutTone.Error)
            }
            GlassCard(
                shape = RoundedCornerShape(22.dp),
                contentPadding = PaddingValues(16.dp),
            ) {
                HezhiTextField(
                    value = form.name,
                    onValueChange = { update(form.copy(name = it)) },
                    label = "课程名称（必填）",
                    placeholder = "请填写课程名称",
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
                )
            }
            GlassCard(
                shape = RoundedCornerShape(22.dp),
                contentPadding = PaddingValues(16.dp),
            ) {
                Text(
                    text = "课程时间",
                    style = MaterialTheme.typography.titleMedium,
                    color = HezhiColors.Ink,
                )
                Spacer(Modifier.height(4.dp))
                form.slots.forEachIndexed { index, slot ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .clickable {
                                slotEditorIndex = index
                                slotEditorValue = slot
                            }
                            .padding(vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = slotLabel(slot),
                            style = MaterialTheme.typography.bodyLarge,
                            color = HezhiColors.Ink,
                            modifier = Modifier.weight(1f),
                        )
                        if (form.slots.size > 1) {
                            IconButton(
                                onClick = {
                                    update(
                                        form.copy(
                                            slots = form.slots.filterIndexed { i, _ -> i != index },
                                        )
                                    )
                                },
                                modifier = Modifier.size(30.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Close,
                                    contentDescription = "删除这个时间段",
                                    tint = HezhiColors.Titanium2,
                                    modifier = Modifier.size(18.dp),
                                )
                            }
                        }
                        Icon(
                            imageVector = Icons.Rounded.ChevronRight,
                            contentDescription = null,
                            tint = HezhiColors.Titanium2,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                }
                TextButton(
                    onClick = {
                        val last = form.slots.lastOrNull() ?: CourseSlot(1, 1, 2)
                        val added = CourseSlot(
                            weekday = (last.weekday % 7) + 1,
                            startPeriod = last.startPeriod,
                            endPeriod = last.endPeriod,
                        )
                        update(form.copy(slots = form.slots + added))
                    },
                ) {
                    Text("添加其他时间段", color = HezhiPageTokens.PrimaryButton)
                }
            }
            GlassCard(
                shape = RoundedCornerShape(22.dp),
                contentPadding = PaddingValues(16.dp),
            ) {
                HezhiTextField(
                    value = form.weeks,
                    onValueChange = { update(form.copy(weeks = it)) },
                    label = "上课周数",
                    placeholder = "例如：1-16周、1-16周(单)",
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
                )
            }
            GlassCard(
                shape = RoundedCornerShape(22.dp),
                contentPadding = PaddingValues(16.dp),
            ) {
                ColorSwatchRow(
                    selected = form.color,
                    onSelect = { update(form.copy(color = it)) },
                )
            }
            GlassCard(
                shape = RoundedCornerShape(22.dp),
                contentPadding = PaddingValues(16.dp),
            ) {
                HezhiTextField(
                    value = form.classroom,
                    onValueChange = { update(form.copy(classroom = it)) },
                    label = "教室",
                    placeholder = "请填写上课教室（选填）",
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
                )
                Spacer(Modifier.height(8.dp))
                HezhiTextField(
                    value = form.teacher,
                    onValueChange = { update(form.copy(teacher = it)) },
                    label = "教师",
                    placeholder = "请填写上课老师（选填）",
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
                )
                Spacer(Modifier.height(8.dp))
                HezhiTextField(
                    value = form.campus,
                    onValueChange = { update(form.copy(campus = it)) },
                    label = "校区",
                    placeholder = "请填写校区（选填）",
                )
            }
            Text(
                text = "来源：${CourseSources.label(form.source)}；编辑课程时保留原来源。",
                style = MaterialTheme.typography.bodySmall,
                color = HezhiColors.Titanium2,
                modifier = Modifier.padding(horizontal = 4.dp),
            )
            if (form.id != null && onDelete != null) {
                HezhiSecondaryButton(
                    text = "删除",
                    onClick = { onDelete(deleteHandle.center()) },
                    icon = Icons.Rounded.DeleteOutline,
                    modifier = Modifier
                        .fillMaxWidth()
                        .trackOrigin(deleteHandle),
                )
            }
        }
    }

    val editingSlot = slotEditorValue
    val editingIndex = slotEditorIndex
    if (editingSlot != null && editingIndex != null) {
        CourseSlotPickerDialog(
            initial = editingSlot,
            maxPeriod = maxPeriod,
            onDismiss = {
                slotEditorValue = null
                slotEditorIndex = null
            },
            onConfirm = { chosen ->
                if (editingIndex in form.slots.indices) {
                    update(
                        form.copy(
                            slots = form.slots.toMutableList().also { it[editingIndex] = chosen },
                        )
                    )
                }
                slotEditorValue = null
                slotEditorIndex = null
            },
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ColorSwatchRow(
    selected: String,
    onSelect: (String) -> Unit,
) {
    Text(
        text = "课程背景色",
        style = MaterialTheme.typography.titleMedium,
        color = HezhiColors.Ink,
    )
    Spacer(Modifier.height(10.dp))
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        courseColorOptions.forEach { option ->
            val isSelected = option.key == selected
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(CircleShape)
                    .background(option.palette.background)
                    .border(
                        width = if (isSelected) 2.dp else 1.dp,
                        color = if (isSelected) option.palette.accent else HezhiColors.Hairline,
                        shape = CircleShape,
                    )
                    .clickable { onSelect(option.key) },
                contentAlignment = Alignment.Center,
            ) {
                if (isSelected) {
                    Icon(
                        imageVector = Icons.Rounded.Check,
                        contentDescription = null,
                        tint = option.palette.accent,
                        modifier = Modifier.size(16.dp),
                    )
                }
            }
        }
    }
    Spacer(Modifier.height(6.dp))
    Text(
        text = courseColorOptions.firstOrNull { it.key == selected }?.label ?: "按课程名自动配色",
        style = MaterialTheme.typography.bodySmall,
        color = HezhiColors.Titanium,
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun CourseSlotPickerDialog(
    initial: CourseSlot,
    maxPeriod: Int,
    onDismiss: () -> Unit,
    onConfirm: (CourseSlot) -> Unit,
) {
    var weekday by remember(initial) { mutableIntStateOf(initial.weekday.coerceIn(1, 7)) }
    var start by remember(initial) {
        mutableIntStateOf(initial.startPeriod.coerceIn(1, maxOf(maxPeriod, 1)))
    }
    var end by remember(initial) {
        mutableIntStateOf(initial.endPeriod.coerceIn(1, maxOf(maxPeriod, 1)).coerceAtLeast(start))
    }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("课程时间") },
        text = {
            Column(
                modifier = Modifier
                    .heightIn(max = 430.dp)
                    .verticalScroll(rememberScrollState()),
            ) {
                Text(
                    text = slotLabel(CourseSlot(weekday, start, end)),
                    style = MaterialTheme.typography.bodyMedium,
                    color = HezhiColors.Titanium,
                )
                Spacer(Modifier.height(10.dp))
                Text("星期", style = MaterialTheme.typography.labelMedium, color = HezhiColors.Titanium)
                Spacer(Modifier.height(6.dp))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    (1..7).forEach { day ->
                        TagChip(
                            text = weekdayName(day),
                            selected = weekday == day,
                            onClick = { weekday = day },
                        )
                    }
                }
                Spacer(Modifier.height(12.dp))
                Text("开始节次", style = MaterialTheme.typography.labelMedium, color = HezhiColors.Titanium)
                Spacer(Modifier.height(6.dp))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    (1..maxPeriod).forEach { period ->
                        TagChip(
                            text = period.toString(),
                            selected = start == period,
                            onClick = {
                                start = period
                                if (end < start) end = start
                            },
                        )
                    }
                }
                Spacer(Modifier.height(12.dp))
                Text("结束节次", style = MaterialTheme.typography.labelMedium, color = HezhiColors.Titanium)
                Spacer(Modifier.height(6.dp))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    (1..maxPeriod).forEach { period ->
                        TagChip(
                            text = period.toString(),
                            selected = end == period,
                            onClick = {
                                end = period
                                if (end < start) start = end
                            },
                        )
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = { onConfirm(CourseSlot(weekday, start, end)) }) {
                Text("完成")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("取消") }
        },
    )
}
