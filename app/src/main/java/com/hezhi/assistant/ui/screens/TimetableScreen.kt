package com.hezhi.assistant.ui.screens

import android.app.DatePickerDialog
import android.content.Intent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import com.hezhi.assistant.ui.theme.HezhiPageTokens
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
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
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.rounded.Sync
import androidx.compose.material3.DatePicker
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.foundation.border
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.hezhi.assistant.MainViewModel

import com.hezhi.assistant.academic.AcademicDefaults
import com.hezhi.assistant.academic.AcademicStatus
import com.hezhi.assistant.academic.AcademicTerm
import com.hezhi.assistant.academic.AcademicTermCard
import com.hezhi.assistant.academic.AcademicWebActivity
import com.hezhi.assistant.data.Course
import com.hezhi.assistant.timetable.CourseWeeks
import com.hezhi.assistant.timetable.PeriodRule
import com.hezhi.assistant.timetable.PeriodTime
import com.hezhi.assistant.timetable.PeriodTimes
import com.hezhi.assistant.timetable.ParsedCourse
import com.hezhi.assistant.timetable.TimetableImportOutcome
import com.hezhi.assistant.ui.CalendarSection
import com.hezhi.assistant.ui.DateJumpSheet
import com.hezhi.assistant.ui.AcademicDirectLoginCard
import com.hezhi.assistant.ui.CalloutBox
import com.hezhi.assistant.ui.CalloutTone
import com.hezhi.assistant.ui.EmptyStateCard
import com.hezhi.assistant.ui.GlassCard
import com.hezhi.assistant.ui.GlassIconButton
import com.hezhi.assistant.ui.GlassSurface
import com.hezhi.assistant.ui.HezhiPrimaryButton
import com.hezhi.assistant.ui.HezhiSecondaryButton
import com.hezhi.assistant.ui.HezhiTextField
import com.hezhi.assistant.ui.RevealDialogScaffold
import com.hezhi.assistant.ui.RevealLayer
import com.hezhi.assistant.ui.RevealPageScaffold
import com.hezhi.assistant.ui.RevealPlacement
import com.hezhi.assistant.ui.ScreenHeader
import com.hezhi.assistant.ui.SectionHeading
import com.hezhi.assistant.ui.rememberOriginHandle
import com.hezhi.assistant.ui.trackOrigin
import com.hezhi.assistant.ui.TagChip
import com.hezhi.assistant.ui.TodayCoursesCard
import com.hezhi.assistant.ui.coursePalette
import com.hezhi.assistant.ui.theme.HezhiColors
import org.json.JSONObject
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.max

private data class CourseFormState(
    val id: String? = null,
    val name: String = "",
    val weekday: Int = 1,
    val startPeriod: Int = 1,
    val endPeriod: Int = 2,
    val weeks: String = "1-16周",
    val classroom: String = "",
    val teacher: String = "",
    val campus: String = "",
    val source: String = "manual",
) {
    companion object {
        fun from(course: Course) = CourseFormState(
            id = course.id,
            name = course.name,
            weekday = course.weekday,
            startPeriod = course.startPeriod,
            endPeriod = course.endPeriod,
            weeks = course.weeks,
            classroom = course.classroom,
            teacher = course.teacher,
            campus = course.campus,
            source = course.source,
        )
    }
}

private sealed interface TimetableOverlay {
    data object Menu : TimetableOverlay
    data object Periods : TimetableOverlay
    data class PeriodEdit(val period: Int) : TimetableOverlay
    data object Manage : TimetableOverlay
    data object CourseEditor : TimetableOverlay
    data object CourseDelete : TimetableOverlay
    data class ManageDelete(val ids: Set<String>) : TimetableOverlay
    data object DirectSync : TimetableOverlay
    data object Sync : TimetableOverlay
    data object Import : TimetableOverlay
    data object Semester : TimetableOverlay
    data object DateJump : TimetableOverlay
}

private data class OverlayEntry(
    val id: Int,
    val page: TimetableOverlay,
    val origin: Offset,
)

private class PeriodEditorState(
    initial: List<PeriodTime>,
    initialRule: PeriodRule,
) {
    private val first = initial.minByOrNull { it.period }
    var rule by mutableStateOf(
        initialRule.copy(
            firstHour = first?.startHour ?: initialRule.firstHour,
            firstMinute = first?.startMinute ?: initialRule.firstMinute,
        ),
    )
    var draft by mutableStateOf(initial)
    var notice by mutableStateOf<String?>(null)
    var error by mutableStateOf<String?>(null)

    fun rebuild() {
        draft = PeriodTimes.generate(rule)
        notice = null
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TimetableScreen(
    viewModel: MainViewModel,
    onOverlayVisibilityChange: (Boolean) -> Unit = {},
) {
    val courses by viewModel.courses.collectAsState()
    val importing by viewModel.importing.collectAsState()
    val importSheet by viewModel.importSheet.collectAsState()
    var courseEditor by remember { mutableStateOf<CourseFormState?>(null) }
    var manageSelection by remember { mutableStateOf(setOf<String>()) }
    val overlayStack = remember { mutableStateListOf<OverlayEntry>() }
    val closingOverlays = remember { mutableStateListOf<Int>() }
    var nextOverlayId by remember { mutableIntStateOf(1) }
    var periodEditorState by remember { mutableStateOf<PeriodEditorState?>(null) }
    var importOverlayOutcome by remember { mutableStateOf<TimetableImportOutcome?>(null) }
    var pendingImportOrigin by remember { mutableStateOf(Offset.Zero) }
    val menuButtonOrigin = rememberOriginHandle()
    fun pushOverlay(page: TimetableOverlay, origin: Offset) {
        overlayStack.add(OverlayEntry(nextOverlayId, page, origin))
        nextOverlayId += 1
    }
    fun closeTopOverlay(count: Int = 1) {
        overlayStack.takeLast(count.coerceAtLeast(1)).forEach { entry ->
            if (entry.id !in closingOverlays) closingOverlays.add(entry.id)
        }
    }
    fun removeOverlay(id: Int) {
        val entry = overlayStack.firstOrNull { it.id == id }
        overlayStack.removeAll { it.id == id }
        closingOverlays.remove(id)
        when (entry?.page) {
            TimetableOverlay.Periods -> periodEditorState = null
            is TimetableOverlay.PeriodEdit -> periodEditorState?.error = null
            TimetableOverlay.Manage -> manageSelection = emptySet()
            TimetableOverlay.CourseEditor -> courseEditor = null
            TimetableOverlay.Import -> {
                viewModel.dismissImportSheet()
                importOverlayOutcome = null
            }
            else -> Unit
        }
    }
    fun clearAllOverlays() {
        overlayStack.clear()
        closingOverlays.clear()
        periodEditorState = null
        courseEditor = null
        manageSelection = emptySet()
        importOverlayOutcome = null
        viewModel.dismissImportSheet()
    }
    LaunchedEffect(overlayStack.isNotEmpty()) {
        onOverlayVisibilityChange(overlayStack.isNotEmpty())
    }
    DisposableEffect(Unit) {
        onDispose { onOverlayVisibilityChange(false) }
    }
    val showLunar by viewModel.showLunar.collectAsState()
    val dayView by viewModel.dayView.collectAsState()
    val remindEnabled by viewModel.classRemindEnabled.collectAsState()
    val remindMinutes by viewModel.classRemindMinutes.collectAsState()
    val countdownEnabled by viewModel.countdownEnabled.collectAsState()
    val periodTimes by viewModel.periodTimes.collectAsState()
    val academicStatus by viewModel.academicStatus.collectAsState()
    val showWeekend by viewModel.showWeekend.collectAsState()
    val showEvening by viewModel.showEvening.collectAsState()
    val periodRule = remember(periodTimes) { viewModel.periodRule() }
    val visiblePeriodTimes = remember(periodTimes, showEvening) {
        if (showEvening) periodTimes else periodTimes.filter { it.period <= 8 }
    }

    val imagePicker = rememberLauncherForActivityResult(
        ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) viewModel.importFromUri(uri)
    }

    LaunchedEffect(importSheet) {
        val outcome = importSheet
        if (outcome != null && overlayStack.none { it.page == TimetableOverlay.Import }) {
            importOverlayOutcome = outcome
            pushOverlay(TimetableOverlay.Import, pendingImportOrigin)
        }
    }

    val navBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    val timetableListState = rememberLazyListState()
    val sortedCourses = courses.sortedWith(
        compareBy<Course> { it.weekday }.thenBy { it.startPeriod }.thenBy { it.name }
    )
    val context = LocalContext.current
    val semesterStartRaw by viewModel.semesterStart.collectAsState()
    val semesterStart = remember(semesterStartRaw) {
        semesterStartRaw?.let { runCatching { LocalDate.parse(it) }.getOrNull() }
    }
    val today = LocalDate.now()
    val currentWeek = CourseWeeks.currentWeek(semesterStart, today)
    val maxWeek = maxOf(20, CourseWeeks.maxWeek(courses.map { it.weeks }), currentWeek ?: 1, 1)
    var selectedDate by rememberSaveable { mutableStateOf(today.toString()) }
    val picked = runCatching { LocalDate.parse(selectedDate) }.getOrDefault(today)
    val selectedWeek = CourseWeeks.currentWeek(semesterStart, picked) ?: (currentWeek ?: 1)
    val week = selectedWeek.coerceIn(1, maxWeek)
    val weekStart = CourseWeeks.weekStart(semesterStart, week) ?: picked.with(java.time.temporal.TemporalAdjusters.previousOrSame(java.time.DayOfWeek.MONDAY))
    val weekCourses = remember(courses, week) {
        sortedCourses.filter { CourseWeeks.includes(it.weeks, week) }
    }

    val syncLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        viewModel.refreshAcademicStatus()
        val raw = result.data?.getStringExtra(AcademicWebActivity.EXTRA_RESULT)
        if (result.resultCode != android.app.Activity.RESULT_OK || raw.isNullOrBlank()) {
            viewModel.showMessage("已取消教务同步")
            return@rememberLauncherForActivityResult
        }
        val json = runCatching { JSONObject(raw) }.getOrNull()
        if (json == null) {
            viewModel.showMessage("教务返回数据无法解析")
            return@rememberLauncherForActivityResult
        }
        if (!json.optBoolean("ok")) {
            viewModel.showMessage(json.optString("message").ifBlank { "教务同步失败" })
            return@rememberLauncherForActivityResult
        }
        val applied = viewModel.applyAcademicSchedule(json)
        if (applied) {
            val termStart = json.optJSONObject("data")?.optString("termStart").orEmpty()
            val parsed = termStart.takeIf { it.isNotBlank() }
                ?.let { runCatching { LocalDate.parse(it) }.getOrNull() }
            if (parsed != null) {
                selectedDate = LocalDate.now().toString()
            } else {
                // 专业管理系统的页面不提供校历第一周日期。没有 termStart 时，
                // 选到最早出现课程的那一周，避免默认第 1 周看不到 2 周后才开始的课。
                var minWeek: Int? = null
                val arr = json.optJSONObject("data")?.optJSONArray("courses")
                if (arr != null) {
                    for (i in 0 until arr.length()) {
                        val label = arr.optJSONObject(i)?.optString("weeks").orEmpty()
                        val weeks = CourseWeeks.parse(label) ?: continue
                        val first = weeks.minOrNull() ?: continue
                        if (minWeek == null || first < minWeek) minWeek = first
                    }
                }
                if (minWeek != null && semesterStart != null) {
                    selectedDate = CourseWeeks.weekStart(semesterStart, minWeek)?.toString() ?: selectedDate
                }
            }
        }
    }

    fun launchSync(year: Int, termNo: Int, wantTermStart: Boolean, forceLogin: Boolean) {
        syncLauncher.launch(
            AcademicWebActivity.intent(
                context = context,
                kind = AcademicWebActivity.KIND_SCHEDULE,
                year = year,
                term = AcademicTerm(year, termNo.coerceIn(1, 3)),
                wantTermStart = wantTermStart,
                forceLogin = forceLogin,
            )
        )
    }

    fun pickSemesterStart() {
        val initial = semesterStart ?: today
        DatePickerDialog(
            context,
            { _, year, month, day ->
                val picked = LocalDate.of(year, month + 1, day)
                viewModel.setSemesterStart(picked)
                selectedDate = LocalDate.now().toString()
            },
            initial.year,
            initial.monthValue - 1,
            initial.dayOfMonth,
        ).show()
    }

    Box(modifier = Modifier.fillMaxSize()) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding(),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = HezhiPageTokens.ContentPadding),
        ) {
            ScreenHeader(
                eyebrow = "合肥职业技术学院",
                title = "课程表",
                subtitle = when {
                    courses.isEmpty() && academicStatus.loggedIn ->
                        "已登录教务系统 · 点击右上角「+」获取课表"
                    courses.isEmpty() -> "通过学校教务同步或图片导入课程表"
                    else -> "已保存 ${courses.size} 门课程 · 第 $week 周 · 点击课程可校正"
                },
                actions = {
                    GlassIconButton(
                        icon = Icons.Rounded.Add,
                        contentDescription = "课程操作",
                        onClick = { pushOverlay(TimetableOverlay.Menu, menuButtonOrigin.center()) },
                        modifier = Modifier.trackOrigin(menuButtonOrigin),
                    )
                },
            )
            Spacer(Modifier.height(10.dp))
        }

        LazyColumn(
            state = timetableListState,
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            contentPadding = PaddingValues(
                start = HezhiPageTokens.ContentPadding,
                end = HezhiPageTokens.ContentPadding,
                top = 4.dp,
                bottom = navBottom + 110.dp,
            ),
            verticalArrangement = Arrangement.spacedBy(HezhiPageTokens.ItemSpacing),
        ) {
        if (courses.isEmpty()) {
            item {
                EmptyStateCard(
                    icon = Icons.Rounded.CalendarMonth,
                    title = "还没有课程",
                    message = "登录教务系统一键同步，或选择一张课表图片 / 点右上角 + 手动添加。课表只保存在本机。",
                )
            }
        } else {
            item {
                CalendarSection(
                    selectedDate = picked,
                    today = today,
                    week = week,
                    semesterStart = semesterStart,
                    courses = courses,
                    periodTimes = periodTimes,
                    monthView = viewModel.calendarMonthView.collectAsState().value,
                    onMonthViewChange = viewModel::setCalendarMonthView,
                    onSelectDate = { selectedDate = it.toString() },
                    onShiftWeek = { delta ->
                        selectedDate = picked.plusWeeks(delta.toLong()).toString()
                    },
                    onShiftMonth = { delta ->
                        val first = picked.withDayOfMonth(1).plusMonths(delta.toLong())
                        val targetDay = minOf(picked.dayOfMonth, first.lengthOfMonth())
                        selectedDate = first.withDayOfMonth(targetDay).toString()
                    },
                    showLunar = showLunar,
                    onTitleClick = { origin -> pushOverlay(TimetableOverlay.DateJump, origin) },
                    weekGridView = !dayView,
                    onToggleView = { viewModel.setDayView(!dayView) },
                    onMore = { origin -> pushOverlay(TimetableOverlay.Menu, origin) },
                )
            }
            if (!dayView) {
                item {
                    SectionHeading(title = "周课表", trailing = "第 $week 周")
                }
            }
            item {
                if (dayView) {
                    SingleDaySchedule(
                        date = picked,
                        week = CourseWeeks.currentWeek(semesterStart, picked) ?: week,
                        courses = courses,
                        periods = visiblePeriodTimes,
                        rule = periodRule,
                        onCourseClick = { course, origin ->
                            courseEditor = CourseFormState.from(course)
                            pushOverlay(TimetableOverlay.CourseEditor, origin)
                        },
                    )
                } else {
                    WeekScheduleGrid(
                        courses = weekCourses,
                        week = week,
                        weekStartDate = weekStart,
                        selectedDate = picked,
                        today = today,
                        showWeekend = showWeekend,
                        periods = visiblePeriodTimes,
                        rule = periodRule,
                        onCourseClick = { course, origin ->
                            courseEditor = CourseFormState.from(course)
                            pushOverlay(TimetableOverlay.CourseEditor, origin)
                        },
                    )
                }
            }
            item {
                Text(
                    text = "提示：教务同步会替换上次的教务课程，图片导入和手动添加的课程会保留。",
                    style = MaterialTheme.typography.bodySmall,
                    color = HezhiColors.Titanium2,
                    modifier = Modifier.padding(horizontal = 4.dp),
                )
            }
        }
    }

    }


    overlayStack.forEach { entry ->
        val page = entry.page
        key(entry.id) {
            RevealLayer(
                origin = entry.origin,
                closing = entry.id in closingOverlays,
                placement = when (page) {
                    is TimetableOverlay.PeriodEdit -> RevealPlacement.Dialog
                    TimetableOverlay.CourseDelete -> RevealPlacement.Dialog
                    is TimetableOverlay.ManageDelete -> RevealPlacement.Dialog
                    else -> RevealPlacement.Full
                },
                isTop = entry.id == overlayStack.lastOrNull()?.id,
                onDismiss = { closeTopOverlay() },
                onClosed = { removeOverlay(entry.id) },
            ) {
                when (page) {
                    TimetableOverlay.Menu -> CourseActionSheet(
                        onDismiss = { closeTopOverlay() },
                        onAdd = { origin ->
                            courseEditor = CourseFormState()
                            pushOverlay(TimetableOverlay.CourseEditor, origin)
                        },
                        onDirectSync = { origin ->
                            viewModel.clearAcademicDirectSyncState()
                            pushOverlay(TimetableOverlay.DirectSync, origin)
                        },
                        onSync = { origin -> pushOverlay(TimetableOverlay.Sync, origin) },
                        onImport = { origin ->
                            pendingImportOrigin = origin
                            imagePicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                        },
                        onSample = { origin ->
                            pendingImportOrigin = origin
                            viewModel.importSample()
                        },
                        onManage = { origin -> pushOverlay(TimetableOverlay.Manage, origin) },
                        onSemester = { origin -> pushOverlay(TimetableOverlay.Semester, origin) },
                        onPeriods = { origin ->
                            periodEditorState = PeriodEditorState(periodTimes, periodRule)
                            pushOverlay(TimetableOverlay.Periods, origin)
                        },
                        remind = remindEnabled,
                        remindMinutes = remindMinutes,
                        countdown = countdownEnabled,
                        showWeekend = showWeekend,
                        showEvening = showEvening,
                        onRemind = viewModel::setClassRemind,
                        onMinutes = viewModel::setRemindMinutes,
                        onCountdown = viewModel::setCountdownEnabled,
                        onWeekend = { viewModel.setTimetableDisplay(it, showEvening) },
                        onEvening = { viewModel.setTimetableDisplay(showWeekend, it) },
                    )

                    TimetableOverlay.Periods -> periodEditorState?.let { state ->
                        PeriodEditorSheet(
                            state = state,
                            onDismiss = { closeTopOverlay() },
                            onSave = { rule, times ->
                                if (viewModel.setPeriodSchedule(rule, times) == null) closeTopOverlay()
                            },
                            onEditPeriod = { periodNo, origin ->
                                pushOverlay(TimetableOverlay.PeriodEdit(periodNo), origin)
                            },
                        )
                    }

                    is TimetableOverlay.PeriodEdit -> periodEditorState?.let { state ->
                        PeriodEditDialogContent(
                            state = state,
                            periodNo = page.period,
                            onClose = { closeTopOverlay() },
                        )
                    }

                    TimetableOverlay.Manage -> ManageCoursesSheet(
                        courses = sortedCourses,
                        onDismiss = { closeTopOverlay() },
                        selected = manageSelection,
                        onSelectionChange = { manageSelection = it },
                        onDeleteRequest = { ids, origin ->
                            manageSelection = ids
                            pushOverlay(TimetableOverlay.ManageDelete(ids), origin)
                        },
                        onEdit = { course, origin ->
                            courseEditor = CourseFormState.from(course)
                            pushOverlay(TimetableOverlay.CourseEditor, origin)
                        },
                    )

                    TimetableOverlay.CourseEditor -> courseEditor?.let { form ->
                        CourseEditorSheet(
                            initial = form,
                            onDismiss = { closeTopOverlay() },
                            onSave = { newForm ->
                                val ok = if (newForm.id == null) {
                                    viewModel.addCourse(
                                        name = newForm.name,
                                        weekday = newForm.weekday,
                                        startPeriod = newForm.startPeriod,
                                        endPeriod = newForm.endPeriod,
                                        weeks = newForm.weeks,
                                        classroom = newForm.classroom,
                                        teacher = newForm.teacher,
                                        campus = newForm.campus,
                                    )
                                } else {
                                    val original = courses.firstOrNull { it.id == newForm.id }
                                    if (original == null) {
                                        viewModel.showMessage("没有找到要修改的课程")
                                        false
                                    } else {
                                        viewModel.updateCourse(
                                            original.copy(
                                                name = newForm.name.trim(),
                                                weekday = newForm.weekday,
                                                startPeriod = newForm.startPeriod,
                                                endPeriod = newForm.endPeriod,
                                                weeks = newForm.weeks.trim(),
                                                classroom = newForm.classroom.trim(),
                                                teacher = newForm.teacher.trim(),
                                                campus = newForm.campus.trim(),
                                            ),
                                        )
                                    }
                                }
                                if (ok) {
                                    viewModel.showMessage(if (newForm.id == null) "课程已添加" else "课程已更新")
                                    closeTopOverlay()
                                }
                                ok
                            },
                            onDelete = { origin ->
                                val id = courseEditor?.id
                                if (id == null) closeTopOverlay() else pushOverlay(TimetableOverlay.CourseDelete, origin)
                            },
                        )
                    }

                    TimetableOverlay.CourseDelete -> courseEditor?.let { form ->
                        ConfirmOverlayContent(
                            title = "删除这门课程？",
                            message = "只会删除本机课表中的这条记录，不会影响学校系统。",
                            confirmText = "删除",
                            onDismiss = { closeTopOverlay() },
                            onConfirm = {
                                form.id?.let { viewModel.deleteCourse(it) }
                                closeTopOverlay(2)
                            },
                        )
                    }

                    is TimetableOverlay.ManageDelete -> ConfirmOverlayContent(
                        title = "确认删除",
                        message = "将删除 ${page.ids.size} 门课程，且无法从本机撤销。学校系统不受影响。",
                        confirmText = "删除",
                        onDismiss = { closeTopOverlay() },
                        onConfirm = {
                            viewModel.deleteCourses(page.ids)
                            manageSelection = emptySet()
                            closeTopOverlay()
                        },
                    )

                    TimetableOverlay.Sync -> AcademicSyncSheet(
                        status = academicStatus,
                        onDismiss = { closeTopOverlay() },
                        onSync = { year, termNo, wantTermStart, forceLogin ->
                            clearAllOverlays()
                            launchSync(year, termNo, wantTermStart, forceLogin)
                        },
                        onLogout = {
                            viewModel.logoutAcademic()
                            closeTopOverlay()
                        },
                    )

                    TimetableOverlay.DirectSync -> AcademicDirectSyncSheet(
                        viewModel = viewModel,
                        status = academicStatus,
                        onDismiss = { closeTopOverlay() },
                        onWebSync = { year, termNo ->
                            viewModel.clearAcademicDirectSyncState()
                            clearAllOverlays()
                            launchSync(year, termNo, wantTermStart = true, forceLogin = false)
                        },
                    )

                    TimetableOverlay.Import -> importOverlayOutcome?.let { outcome ->
                        ImportResultSheet(
                            outcome = outcome,
                            existingCount = courses.size,
                            onDismiss = {
                                viewModel.dismissImportSheet()
                                closeTopOverlay()
                            },
                            onSaveReplace = {
                                val ok = viewModel.confirmImport(true)
                                if (ok) closeTopOverlay()
                                ok
                            },
                            onSaveAppend = {
                                val ok = viewModel.confirmImport(false)
                                if (ok) closeTopOverlay()
                                ok
                            },
                            onManualAdd = { origin ->
                                viewModel.dismissImportSheet()
                                courseEditor = CourseFormState()
                                pushOverlay(TimetableOverlay.CourseEditor, origin)
                            },
                        )
                    }

                    TimetableOverlay.Semester -> SemesterStartOverlay(
                        initial = semesterStart,
                        onDismiss = { closeTopOverlay() },
                        onSave = {
                            viewModel.setSemesterStart(it)
                            closeTopOverlay()
                        },
                    )

                    TimetableOverlay.DateJump -> DateJumpSheet(
                        initial = picked,
                        showLunar = showLunar,
                        onShowLunarChange = viewModel::setShowLunar,
                        onDismiss = { closeTopOverlay() },
                        onConfirm = {
                            selectedDate = it.toString()
                            closeTopOverlay()
                        },
                    )
                }
            }
        }
    }


    }
}

@Composable
private fun ConfirmOverlayContent(
    title: String,
    message: String,
    confirmText: String,
    onDismiss: () -> Unit,
    onConfirm: () -> Unit,
) {
    RevealDialogScaffold(title = title, onClose = onDismiss) {
        Text(message, style = MaterialTheme.typography.bodyMedium, color = HezhiColors.Titanium)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.End,
        ) {
            TextButton(onClick = onDismiss) { Text("取消", color = HezhiColors.Titanium) }
            TextButton(onClick = onConfirm) { Text(confirmText, color = HezhiColors.Ember) }
        }
    }
}

@Composable
private fun CourseActionSheet(
    onDismiss: () -> Unit,
    onAdd: (Offset) -> Unit,
    onDirectSync: (Offset) -> Unit,
    onSync: (Offset) -> Unit,
    onImport: (Offset) -> Unit,
    onSample: (Offset) -> Unit,
    onManage: (Offset) -> Unit,
    onSemester: (Offset) -> Unit,
    onPeriods: (Offset) -> Unit,
    remind: Boolean,
    remindMinutes: Int,
    countdown: Boolean,
    showWeekend: Boolean,
    showEvening: Boolean,
    onRemind: (Boolean) -> Unit,
    onMinutes: (Int) -> Unit,
    onCountdown: (Boolean) -> Unit,
    onWeekend: (Boolean) -> Unit,
    onEvening: (Boolean) -> Unit,
) {
    RevealPageScaffold(
        title = "课程操作",
        onClose = onDismiss,
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Text("课程", style = MaterialTheme.typography.labelMedium, color = HezhiColors.Titanium)
        ActionRow("添加课程", "名称、星期、节次、周次、教室、教师、校区", onAdd)
        ActionRow("学号密码获取课表", "直接登录学校系统并读取当前学期课表", onDirectSync)
        ActionRow("网页登录获取课表", "打开学校统一身份认证页面，读取课表（备用）", onSync)
        Column(
            modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(Color.White),
        ) {
            ActionRow("图片导入", "从相册选择课表图片，识别在本机完成", onImport)
            val sampleOrigin = rememberOriginHandle()
            TextButton(
                onClick = { onSample(sampleOrigin.center()) },
                modifier = Modifier.trackOrigin(sampleOrigin).padding(start = 8.dp, bottom = 4.dp),
            ) {
                Text("试用示例", color = HezhiPageTokens.PrimaryButton)
            }
        }
        ActionRow("管理已添加课程", "查看、修改、勾选删除或一键清空", onManage)
        Text("课表", style = MaterialTheme.typography.labelMedium, color = HezhiColors.Titanium)
        ActionRow("修改开学日期", "用来计算当前是第几周", onSemester)
        ActionRow("上课时间", "设置每节上下课时间和课间", onPeriods)
        SwitchRow("课前上课提醒", "提前 $remindMinutes 分钟，范围 5–60", remind, onRemind)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf(5, 15, 30).forEach { minutes ->
                TagChip("$minutes 分钟", remindMinutes == minutes, onClick = { onMinutes(minutes) })
            }
        }
        SwitchRow("通知栏常驻倒计时", "静默显示正在上课或距下节课", countdown, onCountdown)
        SwitchRow("显示周末", "周课表显示周六、周日", showWeekend, onWeekend)
        SwitchRow("显示晚课", "显示第 9–10 节", showEvening, onEvening)
    }
}

@Composable
private fun SwitchRow(title: String, subtitle: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(androidx.compose.ui.graphics.Color.White)
            .padding(horizontal = 16.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleMedium, color = HezhiColors.Ink)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = HezhiColors.Titanium)
        }
        androidx.compose.material3.Switch(checked = checked, onCheckedChange = onChange)
    }
}

@Composable
private fun ActionRow(title: String, subtitle: String, onClick: (Offset) -> Unit) {
    val handle = rememberOriginHandle()
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .trackOrigin(handle)
            .clip(RoundedCornerShape(16.dp))
            .background(androidx.compose.ui.graphics.Color.White)
            .clickable { onClick(handle.center()) }
            .padding(horizontal = 16.dp, vertical = 14.dp),
    ) {
        Text(title, style = MaterialTheme.typography.titleMedium, color = HezhiColors.Ink)
        Text(subtitle, style = MaterialTheme.typography.bodySmall, color = HezhiColors.Titanium)
    }
}

@Composable
private fun ManageCoursesSheet(
    courses: List<Course>,
    onDismiss: () -> Unit,
    selected: Set<String>,
    onSelectionChange: (Set<String>) -> Unit,
    onDeleteRequest: (Set<String>, Offset) -> Unit,
    onEdit: (Course, Offset) -> Unit,
) {
    val listState = rememberLazyListState()
    val weekdays = listOf("一", "二", "三", "四", "五", "六", "日")
    RevealPageScaffold(
        title = "管理导入课程",
        onClose = onDismiss,
        scrollable = false,
    ) {
        Text(
            "已选 ${selected.size} / ${courses.size}。删除只影响本机课表。",
            style = MaterialTheme.typography.bodySmall,
            color = HezhiColors.Titanium,
            modifier = Modifier.padding(horizontal = 20.dp, vertical = 10.dp),
        )
        LazyColumn(
            state = listState,
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .padding(horizontal = 20.dp),
            contentPadding = PaddingValues(bottom = 8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            items(courses, key = { it.id }) { course ->
                val editOrigin = rememberOriginHandle()
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(Color.White)
                        .clickable {
                            onSelectionChange(
                                if (course.id in selected) selected - course.id else selected + course.id,
                            )
                        }
                        .padding(horizontal = 8.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Checkbox(
                        checked = course.id in selected,
                        onCheckedChange = {
                            onSelectionChange(if (it) selected + course.id else selected - course.id)
                        },
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(course.name, style = MaterialTheme.typography.titleSmall, color = HezhiColors.Ink)
                        Text(
                            "周${weekdays.getOrElse(course.weekday - 1) { "?" }} · ${course.startPeriod}-${course.endPeriod}节 · ${course.weeks} · ${course.classroom.ifBlank { "未填教室" }} · ${course.teacher.ifBlank { "未填教师" }} · ${course.campus.ifBlank { "未填校区" }} · ${sourceLabel(course.source)}",
                            style = MaterialTheme.typography.bodySmall,
                            color = HezhiColors.Titanium,
                            maxLines = 2,
                        )
                    }
                    TextButton(
                        onClick = { onEdit(course, editOrigin.center()) },
                        modifier = Modifier.trackOrigin(editOrigin),
                    ) { Text("修改") }
                }
            }
        }
        // 固定在底部的操作栏，列表在它上方滚动，不透出下层页面。
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(Color(0xFFF7F8FA))
                .padding(horizontal = 20.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            val clearOrigin = rememberOriginHandle()
            val deleteOrigin = rememberOriginHandle()
            HezhiSecondaryButton(
                text = "一键清空",
                onClick = {
                    val all = courses.map { it.id }.toSet()
                    onDeleteRequest(all, clearOrigin.center())
                },
                enabled = courses.isNotEmpty(),
                modifier = Modifier.weight(1f).trackOrigin(clearOrigin),
            )
            HezhiPrimaryButton(
                text = "删除所选",
                onClick = { onDeleteRequest(selected, deleteOrigin.center()) },
                enabled = selected.isNotEmpty(),
                modifier = Modifier.weight(1f).trackOrigin(deleteOrigin),
            )
        }
    }
}

@Composable
private fun PeriodEditorSheet(
    state: PeriodEditorState,
    onDismiss: () -> Unit,
    onSave: (PeriodRule, List<PeriodTime>) -> Unit,
    onEditPeriod: (Int, Offset) -> Unit,
) {
    RevealPageScaffold(
        title = "上课时间",
        onClose = onDismiss,
        verticalArrangement = Arrangement.spacedBy(8.dp),
        actions = {
            TextButton(onClick = {
                state.error = PeriodTimes.validate(state.draft)
                if (state.error == null) onSave(state.rule, state.draft)
            }) {
                Text("保存", color = HezhiPageTokens.PrimaryButton, style = MaterialTheme.typography.labelLarge)
            }
        },
    ) {
        CountRow("单节时长", state.rule.lessonMinutes, 30, 90) {
            val (nextRule, nextTimes) = PeriodTimes.changeLessonMinutes(state.rule, state.draft, it)
            state.rule = nextRule
            state.draft = nextTimes
            state.notice = null
        }
        CountRow("课间休息", state.rule.breakMinutes, 0, 30) {
            state.rule = state.rule.copy(breakMinutes = it); state.rebuild()
        }
        CountRow("上午节数", state.rule.morningCount, 1, 6) {
            state.rule = state.rule.copy(morningCount = it); state.rebuild()
        }
        CountRow("下午节数", state.rule.afternoonCount, 1, 6) {
            state.rule = state.rule.copy(afternoonCount = it); state.rebuild()
        }
        CountRow("晚课节数", state.rule.eveningCount, 0, 4) {
            state.rule = state.rule.copy(eveningCount = it); state.rebuild()
        }
        CountRow("大课间1位置（第几节后，0关闭）", state.rule.bigBreak1After, 0, 8) {
            state.rule = state.rule.copy(bigBreak1After = it); state.rebuild()
        }
        CountRow("大课间1分钟", state.rule.bigBreak1Minutes, 0, 60) {
            state.rule = state.rule.copy(bigBreak1Minutes = it); state.rebuild()
        }
        CountRow("大课间2位置（第几节后，0关闭）", state.rule.bigBreak2After, 0, 8) {
            state.rule = state.rule.copy(bigBreak2After = it); state.rebuild()
        }
        CountRow("大课间2分钟", state.rule.bigBreak2Minutes, 0, 60) {
            state.rule = state.rule.copy(bigBreak2Minutes = it); state.rebuild()
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            RuleTimeField("第1节开始", state.rule.firstHour, state.rule.firstMinute, { h, m ->
                state.rule = state.rule.copy(firstHour = h, firstMinute = m)
                state.rebuild()
            }, modifier = Modifier.weight(1f))
            RuleTimeField("下午起始", state.rule.afternoonHour, state.rule.afternoonMinute, { h, m ->
                state.rule = state.rule.copy(afternoonHour = h, afternoonMinute = m)
                state.rebuild()
            }, modifier = Modifier.weight(1f))
            RuleTimeField("晚课起始", state.rule.eveningHour, state.rule.eveningMinute, { h, m ->
                state.rule = state.rule.copy(eveningHour = h, eveningMinute = m)
                state.rebuild()
            }, modifier = Modifier.weight(1f))
        }
        state.draft.forEach { period ->
            key(period.period) {
                val handle = rememberOriginHandle()
                Row(
                    modifier = Modifier
                        .trackOrigin(handle)
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(Color.White)
                        .clickable { onEditPeriod(period.period, handle.center()) }
                        .padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text("第 ${period.period} 节", modifier = Modifier.width(64.dp), color = HezhiColors.Ink)
                    Text("${period.startText()} – ${period.endText()}", modifier = Modifier.weight(1f), color = HezhiColors.Titanium)
                    Text("修改", color = HezhiPageTokens.PrimaryButton, style = MaterialTheme.typography.labelMedium)
                }
            }
        }
        state.notice?.let { Text(it, color = HezhiColors.Jade, style = MaterialTheme.typography.bodySmall) }
        state.error?.let { Text(it, color = HezhiColors.Ember, style = MaterialTheme.typography.bodySmall) }
    }
}

@Composable
private fun PeriodEditDialogContent(
    state: PeriodEditorState,
    periodNo: Int,
    onClose: () -> Unit,
) {
    val current = state.draft.firstOrNull { it.period == periodNo } ?: return
    var startText by remember(periodNo) { mutableStateOf(current.startText()) }
    var endText by remember(periodNo) { mutableStateOf(current.endText()) }
    var lastEdited by remember(periodNo) { mutableStateOf("start") }
    RevealDialogScaffold(
        title = "修改第 $periodNo 节",
        onClose = {
            state.error = null
            onClose()
        },
    ) {
        HezhiTextField(startText, {
            startText = it
            lastEdited = "start"
            runCatching { java.time.LocalTime.parse(it.trim()) }.getOrNull()?.let { start ->
                val end = start.plusMinutes(state.rule.lessonMinutes.toLong())
                endText = "%02d:%02d".format(end.hour, end.minute)
            }
        }, label = "开始 HH:mm")
        HezhiTextField(endText, {
            endText = it
            lastEdited = "end"
            runCatching { java.time.LocalTime.parse(it.trim()) }.getOrNull()?.let { end ->
                val start = end.minusMinutes(state.rule.lessonMinutes.toLong())
                startText = "%02d:%02d".format(start.hour, start.minute)
            }
        }, label = "结束 HH:mm")
        state.error?.let { Text(it, color = HezhiColors.Ember, style = MaterialTheme.typography.bodySmall) }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.End,
        ) {
            TextButton(onClick = {
                state.error = null
                onClose()
            }) { Text("取消", color = HezhiColors.Titanium) }
            TextButton(onClick = {
                val start = runCatching { java.time.LocalTime.parse(startText.trim()) }.getOrNull()
                val end = runCatching { java.time.LocalTime.parse(endText.trim()) }.getOrNull()
                if (start == null || end == null || !end.isAfter(start)) {
                    state.error = "时间格式应为 HH:mm，且下课要晚于上课"
                    return@TextButton
                }
                val next = if (lastEdited == "start") {
                    PeriodTimes.adjustStart(state.rule, state.draft, periodNo, start)
                } else {
                    PeriodTimes.adjustEnd(state.rule, state.draft, periodNo, end)
                }
                val nextError = PeriodTimes.validate(next)
                if (nextError != null) {
                    state.error = nextError
                    return@TextButton
                }
                val newStart = next.firstOrNull { it.period == periodNo }?.start() ?: start
                state.rule = when (periodNo) {
                    1 -> state.rule.copy(firstHour = newStart.hour, firstMinute = newStart.minute)
                    state.rule.morningCount + 1 -> state.rule.copy(afternoonHour = newStart.hour, afternoonMinute = newStart.minute)
                    state.rule.morningCount + state.rule.afternoonCount + 1 -> state.rule.copy(eveningHour = newStart.hour, eveningMinute = newStart.minute)
                    else -> state.rule
                }
                state.draft = next
                state.notice = "已为您自动调整第 $periodNo 节课后的时长"
                state.error = null
                onClose()
            }) { Text("确定", color = HezhiPageTokens.PrimaryButton) }
        }
    }
}

@Composable
private fun RuleTimeField(label: String, hour: Int, minute: Int, onChanged: (Int, Int) -> Unit, modifier: Modifier = Modifier) {
    var text by remember(hour, minute) { mutableStateOf("%02d:%02d".format(hour, minute)) }
    Column(modifier = modifier) {
        HezhiTextField(
            value = text,
            onValueChange = {
                text = it
                val parsed = runCatching { java.time.LocalTime.parse(it.trim()) }.getOrNull()
                if (parsed != null) onChanged(parsed.hour, parsed.minute)
            },
            label = label,
        )
    }
}

@Composable
private fun CountRow(label: String, value: Int, min: Int, max: Int, onChange: (Int) -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
        Text(label, modifier = Modifier.weight(1f), color = HezhiColors.Ink)
        TextButton(onClick = { onChange((value - 1).coerceAtLeast(min)) }, enabled = value > min) { Text("−") }
        Text(value.toString(), color = HezhiColors.Ink, modifier = Modifier.width(28.dp))
        TextButton(onClick = { onChange((value + 1).coerceAtMost(max)) }, enabled = value < max) { Text("+") }
    }
}

@Composable
private fun MonthMorphCalendar(
    weekStart: LocalDate,
    selected: LocalDate,
    week: Int,
    currentWeek: Int?,
    expanded: Boolean,
    courses: List<Course>,
    onExpanded: (Boolean) -> Unit,
    onSelect: (LocalDate) -> Unit,
    onShiftWeek: (Int) -> Unit,
) {
    val start = weekStart
    val monthStart = start.withDayOfMonth(1)
    val first = monthStart.with(java.time.temporal.TemporalAdjusters.previousOrSame(java.time.DayOfWeek.MONDAY))
    val weekRow = java.time.temporal.ChronoUnit.WEEKS.between(first, start).toInt().coerceIn(0, 4)
    val progress = remember { androidx.compose.animation.core.Animatable(if (expanded) 1f else 0f) }
    LaunchedEffect(expanded) {
        // stringers MORPH: response 0.42, dampingFraction 0.84 → stiffness 223.7, damping 25.1
        progress.animateTo(if (expanded) 1f else 0f, androidx.compose.animation.core.spring(223.7f, 25.1f))
    }
    val t = progress.value
    GlassCard {
        Row(verticalAlignment = Alignment.CenterVertically) {
            GlassIconButton(Icons.Rounded.ChevronLeft, "上一周", onClick = { onShiftWeek(-1) })
            Column(modifier = Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                Text("第 $week 周", style = MaterialTheme.typography.titleMedium, color = HezhiColors.Ink)
                Text(
                    if (currentWeek == week) "本周" else "本周是第 ${currentWeek ?: "—"} 周",
                    style = MaterialTheme.typography.bodySmall,
                    color = HezhiColors.Titanium,
                )
            }
            GlassIconButton(Icons.Rounded.ChevronRight, "下一周", onClick = { onShiftWeek(1) })
            TagChip(if (expanded) "月" else "周", selected = expanded, onClick = { onExpanded(!expanded) })
        }
        Spacer(Modifier.height(8.dp))
        Column {
            (0..4).forEach { row ->
                val delay = kotlin.math.abs(row - weekRow)
                val rowT = (t * 1.2f - delay * 0.04f).coerceIn(0f, 1f)
                val visible = row == weekRow || rowT > 0.02f
                if (visible) {
                    Row(modifier = Modifier.fillMaxWidth().height((32 + (if (row == weekRow) 0 else 8) * rowT).dp)) {
                        (0..6).forEach { col ->
                            val date = first.plusDays((row * 7 + col).toLong())
                            val inMonth = date.month == start.month
                            val picked = date == selected
                            Box(
                                modifier = Modifier.weight(1f).clickable { onSelect(date) },
                                contentAlignment = Alignment.Center,
                            ) {
                                if (picked) {
                                    Box(Modifier.size(30.dp).clip(CircleShape).background(HezhiPageTokens.PrimaryButton))
                                    Box(Modifier.size(36.dp).border(1.dp, HezhiPageTokens.PrimaryButton.copy(alpha = 0.45f), CircleShape))
                                }
                                Text(
                                    date.dayOfMonth.toString(),
                                    color = if (picked) Color.White else if (inMonth) HezhiColors.Ink else HezhiColors.Titanium2,
                                    style = MaterialTheme.typography.labelMedium,
                                )
                            }
                        }
                    }
                }
            }
        }
        val agendaHeight = (26 + 28 * t).dp
        Column(modifier = Modifier.height(agendaHeight).clip(RoundedCornerShape(12.dp))) {
            val dayWeek = CourseWeeks.currentWeek(start, selected) ?: week
            val dayCourses = courses.filter { it.weekday == selected.dayOfWeek.value && CourseWeeks.includes(it.weeks, dayWeek) }
            Text(
                if (dayCourses.isEmpty()) "这天没有课" else dayCourses.joinToString(" · ") { it.name },
                style = MaterialTheme.typography.bodySmall,
                color = HezhiColors.Titanium,
                maxLines = if (t > 0.5f) 3 else 1,
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SemesterStartOverlay(
    initial: LocalDate?,
    onDismiss: () -> Unit,
    onSave: (LocalDate) -> Unit,
) {
    val initialMillis = initial?.atStartOfDay()?.toInstant(ZoneOffset.UTC)?.toEpochMilli()
    val pickerState = rememberDatePickerState(initialSelectedDateMillis = initialMillis)
    RevealPageScaffold(
        title = "修改开学日期",
        onClose = onDismiss,
        scrollable = false,
    ) {
        Text(
            "开学日期所在周的周一视为第 1 周。保存后周次、日期范围、日历和周课表会一起刷新。",
            style = MaterialTheme.typography.bodySmall,
            color = HezhiColors.Titanium,
            modifier = Modifier.padding(horizontal = 20.dp, vertical = 12.dp),
        )
        DatePicker(
            state = pickerState,
            modifier = Modifier.fillMaxWidth().weight(1f),
        )
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            HezhiSecondaryButton(
                text = "取消",
                onClick = onDismiss,
                modifier = Modifier.weight(1f),
            )
            HezhiPrimaryButton(
                text = "保存",
                onClick = {
                    pickerState.selectedDateMillis?.let { millis ->
                        onSave(Instant.ofEpochMilli(millis).atZone(ZoneOffset.UTC).toLocalDate())
                    }
                },
                enabled = pickerState.selectedDateMillis != null,
                modifier = Modifier.weight(1f),
            )
        }
    }
}

private fun sourceLabel(source: String) = when (source) {
    "zf" -> "教务同步"
    "manual" -> "手动添加"
    "ocr" -> "图片导入"
    else -> "图片导入"
}

@Composable
private fun AcademicSyncCard(
    status: AcademicStatus,
    onSync: () -> Unit,
    onCenter: () -> Unit,
) {
    GlassCard(contentPadding = PaddingValues(18.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .size(50.dp)
                    .clip(CircleShape)
                    .background(HezhiColors.JadeWash),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Rounded.School,
                    contentDescription = null,
                    tint = HezhiColors.Jade,
                    modifier = Modifier.size(24.dp),
                )
            }
            Spacer(Modifier.width(13.dp))
            Column {
                Text(
                    text = "教务同步",
                    style = MaterialTheme.typography.titleMedium,
                    color = HezhiColors.Ink,
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = if (status.loggedIn) {
                        "已保存教务登录会话，可只读同步专业管理系统课表；也保留网页登录备用入口。"
                    } else {
                        "支持学号密码直连，也保留学校官方网页登录；只读同步课表。"
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = HezhiColors.Titanium,
                )
            }
        }
        if (status.loggedIn && (status.lastSyncAt > 0 || status.lastTerm != null)) {
            Spacer(Modifier.height(10.dp))
            Text(
                text = buildList {
                    add("上次同步")
                    status.lastTerm?.shortLabel?.let { add(it) }
                    if (status.lastSyncAt > 0) add(formatSyncTime(status.lastSyncAt))
                    if (status.lastCourseCount > 0) add("${status.lastCourseCount} 门课程")
                }.joinToString(" · "),
                style = MaterialTheme.typography.bodySmall,
                color = HezhiColors.Titanium2,
            )
        }
        Spacer(Modifier.height(14.dp))
        Row(
            modifier = Modifier.horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            HezhiPrimaryButton(
                text = "获取课表",
                onClick = onSync,
                icon = Icons.Rounded.Sync,
            )
            HezhiSecondaryButton(
                text = "教务中心",
                onClick = onCenter,
                icon = Icons.Rounded.School,
            )
        }
        Spacer(Modifier.height(12.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
                imageVector = Icons.Rounded.Lock,
                contentDescription = null,
                tint = HezhiColors.Titanium2,
                modifier = Modifier.size(13.dp),
            )
            Spacer(Modifier.width(5.dp))
            Text(
                text = "直连登录的学号、密码和会话 Cookie 使用 Android Keystore 加密保存；只发送查询请求，不修改教务数据。",
                style = MaterialTheme.typography.bodySmall,
                color = HezhiColors.Titanium2,
            )
        }
    }
}

@Composable
private fun TodayCard(
    courses: List<Course>,
    today: LocalDate,
    currentWeek: Int,
) {
    val dayOfWeek = today.dayOfWeek.value
    val todayCourses = remember(courses, dayOfWeek, currentWeek) {
        courses
            .filter { it.weekday == dayOfWeek && CourseWeeks.includes(it.weeks, currentWeek) }
            .sortedWith(compareBy<Course> { it.startPeriod }.thenBy { it.name })
    }
    GlassCard(contentPadding = PaddingValues(16.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "今天 · ${weekdayShort(dayOfWeek)}",
                    style = MaterialTheme.typography.titleMedium,
                    color = HezhiColors.Ink,
                )
                Text(
                    text = "${today.monthValue} 月 ${today.dayOfMonth} 日 · 第 $currentWeek 周",
                    style = MaterialTheme.typography.bodySmall,
                    color = HezhiColors.Titanium,
                )
            }
            if (todayCourses.isNotEmpty()) {
                Text(
                    text = "${todayCourses.size} 门课",
                    style = MaterialTheme.typography.labelMedium,
                    color = HezhiColors.Jade,
                )
            }
        }
        Spacer(Modifier.height(10.dp))
        if (todayCourses.isEmpty()) {
            Text(
                text = "今天没有课，可以切换到其他周查看。",
                style = MaterialTheme.typography.bodyMedium,
                color = HezhiColors.Titanium,
            )
        } else {
            todayCourses.take(3).forEach { course ->
                val palette = coursePalette(course.name)
                Row(
                    modifier = Modifier.padding(vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(
                        modifier = Modifier
                            .size(8.dp)
                            .background(palette.accent, CircleShape),
                    )
                    Spacer(Modifier.width(8.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = course.name,
                            style = MaterialTheme.typography.bodyMedium,
                            color = HezhiColors.Ink,
                        )
                        Text(
                            text = buildList {
                                add("${course.startPeriod}-${course.endPeriod} 节")
                                if (course.classroom.isNotBlank()) add(course.classroom)
                                if (course.teacher.isNotBlank()) add(course.teacher)
                            }.joinToString(" · "),
                            style = MaterialTheme.typography.bodySmall,
                            color = HezhiColors.Titanium,
                        )
                    }
                }
            }
            if (todayCourses.size > 3) {
                Text(
                    text = "还有 ${todayCourses.size - 3} 门课",
                    style = MaterialTheme.typography.bodySmall,
                    color = HezhiColors.Titanium2,
                )
            }
        }
    }
}

@Composable
private fun AcademicDirectSyncSheet(
    viewModel: MainViewModel,
    status: AcademicStatus,
    onDismiss: () -> Unit,
    onWebSync: (Int, Int) -> Unit,
) {
    val defaultTerm = remember { AcademicDefaults.currentTerm() }
    val savedAccount by viewModel.academicDirectAccount.collectAsState()
    val syncState by viewModel.academicDirectSync.collectAsState()
    var year by rememberSaveable { mutableIntStateOf(defaultTerm.year) }
    var termNo by rememberSaveable { mutableIntStateOf(defaultTerm.term) }
    var account by remember(savedAccount) { mutableStateOf(savedAccount) }
    var password by remember { mutableStateOf("") }

    LaunchedEffect(syncState.success) {
        if (syncState.success == true) onDismiss()
    }

    RevealPageScaffold(
        title = "学号密码获取课表",
        onClose = onDismiss,
    ) {
        Text(
            text = "直接登录学校统一身份认证并读取当前学期课表，不需要打开网页。",
            style = MaterialTheme.typography.bodyMedium,
            color = HezhiColors.Titanium,
        )
        Spacer(Modifier.height(14.dp))
        AcademicTermCard(
            year = year,
            termNo = termNo,
            onYearChange = { year = it.coerceIn(2000, 2100) },
            onTermChange = { termNo = it.coerceIn(1, 3) },
        )
        Spacer(Modifier.height(12.dp))
        if (status.directLoggedIn) {
            Text(
                text = "已保存教务会话和加密密码：密码可以留空直接同步，输入新密码时会重新登录验证。",
                style = MaterialTheme.typography.bodySmall,
                color = HezhiColors.Jade,
            )
            Spacer(Modifier.height(8.dp))
        } else if (status.directPasswordSaved) {
            Text(
                text = "已加密保存密码：会话失效时会自动用保存的密码重新登录，密码可以留空。",
                style = MaterialTheme.typography.bodySmall,
                color = HezhiColors.Jade,
            )
            Spacer(Modifier.height(8.dp))
        }
        AcademicDirectLoginCard(
            account = account,
            onAccountChange = {
                account = it
                viewModel.clearAcademicDirectSyncState()
            },
            password = password,
            onPasswordChange = {
                password = it
                viewModel.clearAcademicDirectSyncState()
            },
            busy = syncState.running,
            success = syncState.success,
            message = syncState.message,
            onSubmit = {
                viewModel.syncAcademicDirect(account.trim(), password, year, termNo)
            },
            buttonText = "学号密码获取课表",
            busyText = "正在登录并读取课表…",
            helperText = if (status.directLoggedIn || status.directPasswordSaved) {
                "学号、密码和会话 Cookie 使用 Android Keystore 加密保存在本机；清除教务登录会话时会一并删除。直连暂时只支持第一、第二学期。"
            } else {
                "登录成功后学号、密码和会话 Cookie 会使用 Android Keystore 加密保存在本机。直连暂时只支持第一、第二学期。"
            },
        )
        Spacer(Modifier.height(8.dp))
        TextButton(
            onClick = { onWebSync(year, termNo) },
            modifier = Modifier.align(Alignment.CenterHorizontally),
        ) {
            Text(
                text = "直连失败？改用网页登录获取课表",
                color = HezhiColors.Ink,
                style = MaterialTheme.typography.labelMedium,
            )
        }
        if (status.directLoggedIn || status.directPasswordSaved) {
            TextButton(
                onClick = {
                    viewModel.logoutAcademic()
                    onDismiss()
                },
                modifier = Modifier.align(Alignment.CenterHorizontally),
            ) {
                Text(
                    text = "清除教务登录会话与保存的密码",
                    color = HezhiColors.Titanium,
                    style = MaterialTheme.typography.labelSmall,
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AcademicSyncSheet(
    status: AcademicStatus,
    onDismiss: () -> Unit,
    onSync: (Int, Int, Boolean, Boolean) -> Unit,
    onLogout: () -> Unit,
) {
    val defaultTerm = remember { AcademicDefaults.currentTerm() }
    var year by rememberSaveable { mutableIntStateOf(defaultTerm.year) }
    var termNo by rememberSaveable { mutableIntStateOf(defaultTerm.term) }
    var wantTermStart by rememberSaveable { mutableStateOf(true) }

    RevealPageScaffold(
        title = "网页登录获取课表",
        onClose = onDismiss,
    ) {
        Text(
            text = if (status.webLoggedIn) {
                "将复用网页登录建立的教务会话；如果会话过期，会自动打开学校统一认证页面。"
            } else {
                "通过学校官方统一身份认证页面登录后读取课表，作为学号密码直连失败时的备用方式。"
            },
            style = MaterialTheme.typography.bodyMedium,
            color = HezhiColors.Titanium,
        )
        Spacer(Modifier.height(14.dp))
        AcademicTermCard(
            year = year,
            termNo = termNo,
            onYearChange = { year = it.coerceIn(2000, 2100) },
            onTermChange = { termNo = it.coerceIn(1, 3) },
        )
        Spacer(Modifier.height(12.dp))
        Row(
            modifier = Modifier.horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            TagChip(
                text = "同步校历并设置开学日期",
                selected = wantTermStart,
                onClick = { wantTermStart = !wantTermStart },
            )
        }
        Spacer(Modifier.height(16.dp))
        HezhiPrimaryButton(
            text = if (status.webLoggedIn) "网页登录并同步" else "打开网页登录并同步",
            onClick = { onSync(year, termNo, wantTermStart, false) },
            icon = Icons.Rounded.Sync,
            modifier = Modifier.fillMaxWidth(),
        )
        if (status.webLoggedIn) {
            TextButton(
                onClick = { onSync(year, termNo, wantTermStart, true) },
                modifier = Modifier.align(Alignment.CenterHorizontally),
            ) {
                Text(
                    text = "使用其他账号重新登录",
                    color = HezhiColors.Ink,
                    style = MaterialTheme.typography.labelMedium,
                )
            }
            TextButton(
                onClick = onLogout,
                modifier = Modifier.align(Alignment.CenterHorizontally),
            ) {
                Text(
                    text = "清除教务登录会话与密码",
                    color = HezhiColors.Titanium,
                    style = MaterialTheme.typography.labelSmall,
                )
            }
        }
        Spacer(Modifier.height(8.dp))
        Text(
            text = "同步会替换上次从教务同步的课程，图片导入和手动添加的课程会保留。",
            style = MaterialTheme.typography.bodySmall,
            color = HezhiColors.Titanium2,
        )
    }
}

private fun formatSyncTime(millis: Long): String =
    runCatching { SimpleDateFormat("MM-dd HH:mm", Locale.getDefault()).format(Date(millis)) }
        .getOrDefault("")

@Composable
private fun ImportHero(
    importing: Boolean,
    onPickImage: () -> Unit,
    onSample: () -> Unit,
) {
    GlassCard(contentPadding = PaddingValues(18.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .size(50.dp)
                    .clip(CircleShape)
                    .background(HezhiColors.JadeWash),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Rounded.PhotoLibrary,
                    contentDescription = null,
                    tint = HezhiColors.Jade,
                    modifier = Modifier.size(24.dp),
                )
            }
            Spacer(Modifier.width(13.dp))
            Column {
                Text(
                    text = "从图片导入课表",
                    style = MaterialTheme.typography.titleMedium,
                    color = HezhiColors.Ink,
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = "识别课程名、周次、星期、节次和教室，写入本机课表。",
                    style = MaterialTheme.typography.bodyMedium,
                    color = HezhiColors.Titanium,
                )
            }
        }
        Spacer(Modifier.height(15.dp))
        Row(
            modifier = Modifier.horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            HezhiPrimaryButton(
                text = if (importing) "正在识别…" else "选择课程表图片",
                onClick = onPickImage,
                enabled = !importing,
                icon = if (importing) null else Icons.Rounded.PhotoLibrary,
            )
            HezhiSecondaryButton(
                text = "试用示例",
                onClick = onSample,
                enabled = !importing,
            )
            if (importing) {
                CircularProgressIndicator(
                    modifier = Modifier.size(20.dp),
                    strokeWidth = 2.dp,
                    color = HezhiColors.Jade,
                )
            }
        }
        Spacer(Modifier.height(12.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
                imageVector = Icons.Rounded.Lock,
                contentDescription = null,
                tint = HezhiColors.Titanium2,
                modifier = Modifier.size(13.dp),
            )
            Spacer(Modifier.width(5.dp))
            Text(
                text = "文字识别在本机完成，图片不会上传到服务器。",
                style = MaterialTheme.typography.bodySmall,
                color = HezhiColors.Titanium2,
            )
        }
    }
}

@Composable
private fun WeekNavCard(
    week: Int,
    maxWeek: Int,
    currentWeek: Int?,
    semesterStart: LocalDate?,
    weekStart: LocalDate?,
    showWeekend: Boolean,
    showEvening: Boolean,
    onWeekChange: (Int) -> Unit,
    onBackToCurrent: () -> Unit,
    onPickSemesterStart: () -> Unit,
    onToggleWeekend: () -> Unit,
    onToggleEvening: () -> Unit,
) {
    val dateRange = weekStart?.let { start ->
        val end = start.plusDays(6)
        "${start.monthValue}/${start.dayOfMonth} - ${end.monthValue}/${end.dayOfMonth}"
    }
    GlassCard(contentPadding = PaddingValues(14.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            GlassIconButton(
                icon = Icons.Rounded.ChevronLeft,
                contentDescription = "上一周",
                onClick = { onWeekChange(week - 1) },
                enabled = week > 1,
            )
            Column(
                modifier = Modifier.weight(1f),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text(
                    text = "第 $week 周",
                    style = MaterialTheme.typography.titleLarge,
                    color = HezhiColors.Ink,
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    text = dateRange ?: "按周次查看课表",
                    style = MaterialTheme.typography.bodySmall,
                    color = if (dateRange != null) HezhiColors.Titanium else HezhiColors.Titanium2,
                )
            }
            GlassIconButton(
                icon = Icons.Rounded.ChevronRight,
                contentDescription = "下一周",
                onClick = { onWeekChange(week + 1) },
                enabled = week < maxWeek,
            )
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = when {
                    semesterStart == null -> "开学日期在右上角 +"
                    currentWeek == null -> "开学日期在当前日期之后"
                    else -> "本周是第 $currentWeek 周"
                },
                style = MaterialTheme.typography.bodySmall,
                color = HezhiColors.Titanium2,
                modifier = Modifier.weight(1f),
            )
            if (currentWeek != null && week != currentWeek) {
                TextButton(onClick = onBackToCurrent) { Text("回到本周") }
            }
        }
    }
}

@Composable
private fun WeekGridCard(
    courses: List<Course>,
    week: Int,
    weekStartDate: LocalDate?,
    today: LocalDate,
    showWeekend: Boolean,
    showEvening: Boolean,
    onCourseClick: (Course) -> Unit,
) {
    val visibleDays = if (showWeekend) (1..7).toList() else (1..5).toList()
    val maxPeriod = if (showEvening) {
        max(10, courses.maxOfOrNull { it.endPeriod.coerceIn(1, 14) } ?: 10)
    } else {
        8
    }
    val gridCourses = courses.filter { it.weekday in visibleDays && it.startPeriod <= maxPeriod }
    val rowHeight = 44.dp
    val dayWidth = 88.dp
    val timeWidth = 34.dp

    GlassSurface(
        modifier = Modifier.fillMaxWidth(),
        contentPadding = PaddingValues(12.dp),
    ) {
        Column {
            Text(
                text = "周课表 · 第 $week 周 · ${courses.size} 门课程",
                style = MaterialTheme.typography.bodySmall,
                color = HezhiColors.Titanium2,
                modifier = Modifier.padding(start = 6.dp, bottom = 8.dp),
            )
            if (gridCourses.isEmpty()) {
                Text(
                    text = if (courses.isEmpty()) {
                        "第 $week 周暂无课程，可切换到其他周查看。"
                    } else {
                        "已隐藏周末或晚课中的课程，可在「显示」中重新打开。"
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = HezhiColors.Titanium2,
                    modifier = Modifier.padding(start = 6.dp, bottom = 8.dp),
                )
            }
            Column(modifier = Modifier.horizontalScroll(rememberScrollState())) {
                Row(verticalAlignment = Alignment.Top) {
                    Box(
                        modifier = Modifier.width(timeWidth),
                        contentAlignment = Alignment.TopCenter,
                    ) {
                        if (weekStartDate != null) {
                            Text(
                                text = "${weekStartDate.monthValue}月",
                                style = MaterialTheme.typography.labelSmall,
                                color = HezhiColors.Jade,
                                fontWeight = FontWeight.SemiBold,
                            )
                        }
                    }
                    visibleDays.forEach { day ->
                        val label = weekdayShort(day)
                        val date = weekStartDate?.plusDays((day - 1).toLong())
                        val isToday = if (date != null) date == today else today.dayOfWeek.value == day
                        Column(
                            modifier = Modifier.width(dayWidth),
                            horizontalAlignment = Alignment.CenterHorizontally,
                        ) {
                            Text(
                                text = label,
                                style = MaterialTheme.typography.labelMedium,
                                color = if (isToday) HezhiColors.Ink else HezhiColors.Titanium,
                                fontWeight = if (isToday) FontWeight.SemiBold else FontWeight.Medium,
                            )
                            if (date != null) {
                                Spacer(Modifier.height(1.dp))
                                Text(
                                    text = "${date.monthValue}/${date.dayOfMonth}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (isToday) HezhiColors.Ink else HezhiColors.Titanium2,
                                )
                            }
                            Spacer(Modifier.height(3.dp))
                            Box(
                                modifier = Modifier
                                    .size(4.dp)
                                    .background(
                                        if (isToday) HezhiColors.Jade else Color.Transparent,
                                        CircleShape,
                                    )
                            )
                        }
                    }
                }
                Spacer(Modifier.height(10.dp))
                Row {
                    Column(modifier = Modifier.width(timeWidth)) {
                        for (period in 1..maxPeriod) {
                            Box(
                                modifier = Modifier
                                    .width(timeWidth)
                                    .height(rowHeight),
                                contentAlignment = Alignment.TopCenter,
                            ) {
                                Text(
                                    text = period.toString(),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = HezhiColors.Titanium2,
                                )
                            }
                        }
                    }
                    for (day in visibleDays) {
                        val dayCourses = gridCourses.filter { it.weekday == day }
                        Box(
                            modifier = Modifier
                                .width(dayWidth)
                                .height(rowHeight * maxPeriod)
                                .border(
                                    width = 0.5.dp,
                                    color = HezhiColors.Hairline,
                                    shape = RoundedCornerShape(8.dp),
                                ),
                        ) {
                            dayCourses.forEach { course ->
                                val start = max(1, course.startPeriod)
                                val end = max(start, course.endPeriod.coerceAtMost(maxPeriod))
                                val blockHeight = rowHeight * (end - start + 1) - 4.dp
                                CourseGridBlock(
                                    course = course,
                                    modifier = Modifier
                                        .offset(y = rowHeight * (start - 1) + 2.dp)
                                        .padding(horizontal = 2.dp)
                                        .fillMaxWidth()
                                        .height(blockHeight),
                                    onClick = { onCourseClick(course) },
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CourseGridBlock(
    course: Course,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    val palette = coursePalette(course.name)
    val shape = RoundedCornerShape(11.dp)
    Row(
        modifier = modifier
            .clip(shape)
            .background(palette.background)
            .border(1.dp, Color.White.copy(alpha = 0.65f), shape)
            .clickable(onClick = onClick)
            .padding(start = 5.dp, top = 5.dp, bottom = 4.dp, end = 4.dp),
        verticalAlignment = Alignment.Top,
    ) {
        Box(
            modifier = Modifier
                .width(3.dp)
                .fillMaxHeight()
                .clip(CircleShape)
                .background(palette.accent)
        )
        Spacer(Modifier.width(5.dp))
        Column(
            modifier = Modifier.weight(1f),
        ) {
            Text(
                text = course.name,
                style = MaterialTheme.typography.labelMedium,
                color = HezhiColors.Ink,
                fontWeight = FontWeight.SemiBold,
                maxLines = 3,
                overflow = TextOverflow.Ellipsis,
                lineHeight = 14.sp,
            )
            if (course.endPeriod - course.startPeriod >= 1) {
                if (course.classroom.isNotBlank()) {
                    Text(
                        text = course.classroom,
                        style = MaterialTheme.typography.labelSmall,
                        color = HezhiColors.Titanium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(top = 2.dp),
                    )
                }
                if (course.weeks.isNotBlank()) {
                    Text(
                        text = course.weeks,
                        style = MaterialTheme.typography.labelSmall,
                        color = HezhiColors.Titanium2,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}

@Composable
private fun CourseRowCard(
    course: Course,
    onClick: () -> Unit,
) {
    val palette = coursePalette(course.name)
    GlassSurface(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(20.dp),
        contentPadding = PaddingValues(14.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .width(5.dp)
                    .height(42.dp)
                    .clip(CircleShape)
                    .background(palette.accent)
            )
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = course.name,
                    style = MaterialTheme.typography.titleSmall,
                    color = HezhiColors.Ink,
                )
                Spacer(Modifier.height(3.dp))
                Text(
                    text = buildString {
                        append(weekdayShort(course.weekday))
                        append(" · ")
                        append("${course.startPeriod}-${course.endPeriod}节")
                        if (course.weeks.isNotBlank()) append(" · ${course.weeks}")
                        if (course.classroom.isNotBlank()) append(" · ${course.classroom}")
                        if (course.teacher.isNotBlank()) append(" · ${course.teacher}")
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = HezhiColors.Titanium,
                )
                if (course.campus.isNotBlank() || course.source == "zf") {
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = buildList {
                            if (course.campus.isNotBlank()) add(course.campus)
                            if (course.source == "zf") add("教务同步")
                        }.joinToString(" · "),
                        style = MaterialTheme.typography.labelSmall,
                        color = HezhiColors.Titanium2,
                    )
                }
            }
            Icon(
                imageVector = Icons.Rounded.ChevronRight,
                contentDescription = null,
                tint = HezhiColors.Titanium2,
                modifier = Modifier.size(18.dp),
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ImportResultSheet(
    outcome: TimetableImportOutcome,
    existingCount: Int,
    onDismiss: () -> Unit,
    onSaveReplace: () -> Boolean,
    onSaveAppend: () -> Boolean,
    onManualAdd: (Offset) -> Unit,
) {
    var showRaw by remember(outcome) { mutableStateOf(false) }
    val parsed = outcome.parse.courses
    RevealPageScaffold(
        title = if (parsed.isEmpty()) "识别结果" else "识别到 ${parsed.size} 门课程",
        onClose = onDismiss,
    ) {
            Text(
                text = if (outcome.preprocessed) "已自动预处理后重试" else "OCR 完成",
                style = MaterialTheme.typography.bodySmall,
                color = HezhiColors.Titanium,
            )
            Spacer(Modifier.height(14.dp))
            if (!outcome.error.isNullOrBlank()) {
                CalloutBox(outcome.error, tone = CalloutTone.Error)
                Spacer(Modifier.height(10.dp))
            }
            if (outcome.parse.warnings.isNotEmpty()) {
                CalloutBox(
                    text = outcome.parse.warnings.joinToString("\n"),
                    tone = if (parsed.isEmpty()) CalloutTone.Warning else CalloutTone.Warning,
                )
                Spacer(Modifier.height(10.dp))
            }
            if (parsed.isNotEmpty()) {
                Text(
                    text = "以下字段由 OCR 与版面解析自动抽取，保存后可在课程列表中继续校正。",
                    style = MaterialTheme.typography.bodySmall,
                    color = HezhiColors.Titanium,
                )
                Spacer(Modifier.height(10.dp))
                parsed.forEach { course ->
                    ParsedCoursePreview(course)
                    Spacer(Modifier.height(8.dp))
                }
                if (showRaw) {
                    RawTextCard(outcome.rawText)
                    Spacer(Modifier.height(10.dp))
                }
                TextButton(onClick = { showRaw = !showRaw }) {
                    Text(
                        text = if (showRaw) "收起 OCR 原文" else "查看 OCR 原文",
                        style = MaterialTheme.typography.labelLarge,
                        color = HezhiColors.Ink,
                    )
                }
                Spacer(Modifier.height(6.dp))
                if (existingCount > 0) {
                    Text(
                        text = "当前已有 $existingCount 门课程。替换会覆盖它们；追加会保留并合并。",
                        style = MaterialTheme.typography.bodySmall,
                        color = HezhiColors.Titanium2,
                    )
                    Spacer(Modifier.height(10.dp))
                }
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    HezhiPrimaryButton(
                        text = "保存并替换",
                        onClick = { onSaveReplace() },
                        modifier = Modifier.weight(1f),
                    )
                    HezhiSecondaryButton(
                        text = "追加",
                        onClick = { onSaveAppend() },
                        modifier = Modifier.weight(1f),
                    )
                }
            } else {
                CalloutBox(
                    text = "没能从这张图片中完整解析出课程。可以查看 OCR 原文，然后手动录入。",
                    tone = CalloutTone.Warning,
                )
                Spacer(Modifier.height(10.dp))
                RawTextCard(outcome.rawText.ifBlank { "（OCR 未返回任何文字）" })
                Spacer(Modifier.height(14.dp))
                val manualOrigin = rememberOriginHandle()
                HezhiPrimaryButton(
                    text = "手动添加课程",
                    onClick = { onManualAdd(manualOrigin.center()) },
                    icon = Icons.Rounded.Add,
                    modifier = Modifier.fillMaxWidth().trackOrigin(manualOrigin),
                )
            }
        }
}

@Composable
private fun ParsedCoursePreview(course: ParsedCourse) {
    val palette = coursePalette(course.name)
    GlassSurface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        contentPadding = PaddingValues(13.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .width(5.dp)
                    .height(38.dp)
                    .clip(CircleShape)
                    .background(palette.accent)
            )
            Spacer(Modifier.width(11.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = course.name,
                    style = MaterialTheme.typography.titleSmall,
                    color = HezhiColors.Ink,
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    text = "${weekdayShort(course.weekday)} · ${course.startPeriod}-${course.endPeriod}节 · ${course.weeks.ifBlank { "周次未知" }} · ${course.classroom.ifBlank { "教室未知" }}",
                    style = MaterialTheme.typography.bodySmall,
                    color = HezhiColors.Titanium,
                )
            }
        }
    }
}

@Composable
private fun RawTextCard(text: String) {
    GlassSurface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        contentPadding = PaddingValues(13.dp),
    ) {
        Column {
            Text(
                text = "OCR 原文",
                style = MaterialTheme.typography.labelMedium,
                color = HezhiColors.Titanium2,
            )
            Spacer(Modifier.height(6.dp))
            Text(
                text = text,
                style = MaterialTheme.typography.bodySmall,
                color = HezhiColors.Titanium,
                fontFamily = FontFamily.Default,
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun CourseEditorSheet(
    initial: CourseFormState,
    onDismiss: () -> Unit,
    onSave: (CourseFormState) -> Boolean,
    onDelete: (Offset) -> Unit,
) {
    var form by remember(initial) { mutableStateOf(initial) }
    RevealPageScaffold(
        title = if (form.id == null) "添加课程" else "校正课程",
        onClose = onDismiss,
    ) {
            HezhiTextField(
                value = form.name,
                onValueChange = { form = form.copy(name = it) },
                label = "课程名称",
                placeholder = "例如：计算机网络基础",
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
            )
            Spacer(Modifier.height(10.dp))
            Text("星期", style = MaterialTheme.typography.labelMedium, color = HezhiColors.Titanium)
            Spacer(Modifier.height(6.dp))
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(7.dp),
            ) {
                (1..7).forEach { day ->
                    TagChip(
                        text = weekdayShort(day),
                        selected = form.weekday == day,
                        onClick = { form = form.copy(weekday = day) },
                    )
                }
            }
            Spacer(Modifier.height(10.dp))
            Text("开始节次", style = MaterialTheme.typography.labelMedium, color = HezhiColors.Titanium)
            Spacer(Modifier.height(6.dp))
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(7.dp),
            ) {
                (1..12).forEach { period ->
                    TagChip(
                        text = "$period",
                        selected = form.startPeriod == period,
                        onClick = {
                            form = form.copy(
                                startPeriod = period,
                                endPeriod = maxOf(period, form.endPeriod),
                            )
                        },
                    )
                }
            }
            Spacer(Modifier.height(10.dp))
            Text("结束节次", style = MaterialTheme.typography.labelMedium, color = HezhiColors.Titanium)
            Spacer(Modifier.height(6.dp))
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(7.dp),
            ) {
                (1..12).forEach { period ->
                    TagChip(
                        text = "$period",
                        selected = form.endPeriod == period,
                        onClick = {
                            form = form.copy(
                                endPeriod = period,
                                startPeriod = minOf(period, form.startPeriod),
                            )
                        },
                    )
                }
            }
            Spacer(Modifier.height(10.dp))
            HezhiTextField(
                value = form.weeks,
                onValueChange = { form = form.copy(weeks = it) },
                label = "周次",
                placeholder = "例如：1-16周、1-16周(单)",
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
            )
            Spacer(Modifier.height(10.dp))
            HezhiTextField(
                value = form.classroom,
                onValueChange = { form = form.copy(classroom = it) },
                label = "教室",
                placeholder = "例如：教A101、实训楼302",
            )
            Spacer(Modifier.height(10.dp))
            HezhiTextField(
                value = form.teacher,
                onValueChange = { form = form.copy(teacher = it) },
                label = "教师",
                placeholder = "选填，例如：王老师",
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
            )
            Spacer(Modifier.height(10.dp))
            HezhiTextField(
                value = form.campus,
                onValueChange = { form = form.copy(campus = it) },
                label = "校区",
                placeholder = "选填，例如：汇心湖校区",
            )
            Spacer(Modifier.height(18.dp))
            HezhiPrimaryButton(
                text = if (form.id == null) "保存课程" else "保存修改",
                onClick = {
                    // 空名称/非法节次由 ViewModel 统一校验并给出提示。
                    onSave(form)
                },
                modifier = Modifier.fillMaxWidth(),
            )
            if (form.id != null) {
                Spacer(Modifier.height(4.dp))
                val deleteOrigin = rememberOriginHandle()
                TextButton(
                    onClick = { onDelete(deleteOrigin.center()) },
                    modifier = Modifier
                        .trackOrigin(deleteOrigin)
                        .align(Alignment.CenterHorizontally),
                ) {
                    Text("删除这门课程", color = HezhiColors.Ember, style = MaterialTheme.typography.labelLarge)
                }
            }
        }
}

private fun weekdayShort(day: Int): String = when (day) {
    1 -> "周一"
    2 -> "周二"
    3 -> "周三"
    4 -> "周四"
    5 -> "周五"
    6 -> "周六"
    7 -> "周日"
    else -> "周?"
}
