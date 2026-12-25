package com.hezhi.assistant.ui.screens

import android.Manifest
import android.app.DatePickerDialog
import android.app.NotificationManager
import android.content.Intent
import android.content.Context
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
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
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.animation.core.LinearOutSlowInEasing
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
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
import androidx.compose.material3.AlertDialog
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
import androidx.compose.runtime.rememberCoroutineScope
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
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.hezhi.assistant.MainViewModel
import com.hezhi.assistant.system.SystemPermissionSupport

import com.hezhi.assistant.academic.AcademicDefaults
import com.hezhi.assistant.academic.AcademicStatus
import com.hezhi.assistant.academic.AcademicTerm
import com.hezhi.assistant.academic.AcademicTermCard
import com.hezhi.assistant.academic.AcademicWebActivity
import com.hezhi.assistant.learning.SessionStore
import com.hezhi.assistant.data.Course
import com.hezhi.assistant.data.CourseSlot
import com.hezhi.assistant.data.CourseSources
import com.hezhi.assistant.data.Timetable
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
import com.hezhi.assistant.ui.SectionHeading
import com.hezhi.assistant.ui.rememberOriginHandle
import com.hezhi.assistant.ui.trackOrigin
import com.hezhi.assistant.ui.TagChip
import com.hezhi.assistant.ui.TimetableAgenda
import com.hezhi.assistant.ui.AgendaModeToggle
import com.hezhi.assistant.ui.TodayCoursesCard
import com.hezhi.assistant.ui.WheelTimePicker
import com.hezhi.assistant.ui.coursePalette
import com.hezhi.assistant.ui.theme.HezhiColors
import com.hezhi.assistant.ui.theme.LocalLowDeviceMode
import org.json.JSONObject
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneOffset
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.max
import kotlinx.coroutines.launch

private data class CourseDetailTarget(
    val timetableId: String,
    val courseId: String,
    val origin: Offset,
)

private sealed interface TimetableOverlay {
    data object Menu : TimetableOverlay
    data object Periods : TimetableOverlay
    data class PeriodEdit(val period: Int) : TimetableOverlay
    data object Manage : TimetableOverlay
    data class EditTimetable(val timetableId: String) : TimetableOverlay
    data object CourseEditor : TimetableOverlay
    data object CourseDelete : TimetableOverlay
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
    val timetableId: String?,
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

private enum class LiveActivityIssue {
    Notifications,
    LiveActivity,
    ExactAlarm,
    Background,
    Unsupported,
}

private fun detectLiveActivityIssue(context: Context): LiveActivityIssue? {
    val notificationsAllowed = NotificationManagerCompat.from(context).areNotificationsEnabled() &&
        (Build.VERSION.SDK_INT < 33 ||
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS,
            ) == PackageManager.PERMISSION_GRANTED)
    if (!notificationsAllowed) return LiveActivityIssue.Notifications
    if (Build.VERSION.SDK_INT < 36) return LiveActivityIssue.Unsupported
    val manager = context.getSystemService(NotificationManager::class.java)
        ?: return LiveActivityIssue.Unsupported
    if (!manager.canPostPromotedNotifications()) return LiveActivityIssue.LiveActivity
    if (!SystemPermissionSupport.exactAlarmEnabled(context)) return LiveActivityIssue.ExactAlarm
    if (!SystemPermissionSupport.batteryOptimizationIgnored(context)) return LiveActivityIssue.Background
    return null
}

private fun appNotificationSettingsIntent(context: Context): Intent =
    Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS)
        .putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)

private fun liveActivitySettingsIntent(context: Context, issue: LiveActivityIssue): Intent =
    when (issue) {
        LiveActivityIssue.LiveActivity -> if (Build.VERSION.SDK_INT >= 36) {
            Intent(Settings.ACTION_APP_NOTIFICATION_PROMOTION_SETTINGS)
                .putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
        } else {
            appNotificationSettingsIntent(context)
        }
        LiveActivityIssue.ExactAlarm ->
            Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM)
                .setData(Uri.parse("package:${context.packageName}"))
        LiveActivityIssue.Background ->
            Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS)
                .setData(Uri.parse("package:${context.packageName}"))
        else -> appNotificationSettingsIntent(context)
    }

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TimetableScreen(
    viewModel: MainViewModel,
    onOverlayVisibilityChange: (Boolean) -> Unit = {},
    onQuickAction: (String) -> Unit = {},
) {
    val courses by viewModel.courses.collectAsState()
    val learningTasks by viewModel.learningTasks.collectAsState()
    val showOverview by viewModel.showOverview.collectAsState()
    val timetables by viewModel.timetables.collectAsState()
    val importing by viewModel.importing.collectAsState()
    val importSheet by viewModel.importSheet.collectAsState()
    var courseEditor by remember { mutableStateOf<CourseFormState?>(null) }
    var courseDetailTarget by remember { mutableStateOf<CourseDetailTarget?>(null) }
    val overlayStack = remember { mutableStateListOf<OverlayEntry>() }
    val closingOverlays = remember { mutableStateListOf<Int>() }
    var nextOverlayId by remember { mutableIntStateOf(1) }
    var periodEditorState by remember { mutableStateOf<PeriodEditorState?>(null) }
    var importOverlayOutcome by remember { mutableStateOf<TimetableImportOutcome?>(null) }
    var semesterTarget by remember { mutableStateOf<Timetable?>(null) }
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
    fun openCourseDetail(course: Course, origin: Offset) {
        val tableId = course.timetableId.ifBlank {
            timetables.firstOrNull { it.isCurrent }?.id.orEmpty()
        }
        if (tableId.isBlank()) return
        courseDetailTarget = CourseDetailTarget(tableId, course.id, origin)
    }
    fun openNewCourseForm(table: Timetable, slot: CourseSlot, origin: Offset) {
        courseDetailTarget = null
        courseEditor = CourseFormState.newFor(table, slot)
        pushOverlay(TimetableOverlay.CourseEditor, origin)
    }
    fun openNewCourseForCurrent(origin: Offset) {
        val id = viewModel.ensureCurrentTimetable()
        val table = viewModel.timetables.value.firstOrNull { it.id == id } ?: return
        openNewCourseForm(table, CourseSlot(1, 1, 2), origin)
    }
    fun openCourseEdit(course: Course, origin: Offset) {
        val tableId = course.timetableId.ifBlank {
            timetables.firstOrNull { it.isCurrent }?.id.orEmpty()
        }
        if (tableId.isBlank()) return
        courseDetailTarget = null
        courseEditor = CourseFormState.from(course, tableId)
        pushOverlay(TimetableOverlay.CourseEditor, origin)
    }
    fun removeOverlay(id: Int) {
        val entry = overlayStack.firstOrNull { it.id == id }
        overlayStack.removeAll { it.id == id }
        closingOverlays.remove(id)
        when (entry?.page) {
            TimetableOverlay.Periods -> periodEditorState = null
            is TimetableOverlay.PeriodEdit -> periodEditorState?.error = null
            TimetableOverlay.CourseEditor -> courseEditor = null
            TimetableOverlay.Import -> {
                viewModel.dismissImportSheet()
                importOverlayOutcome = null
            }
            TimetableOverlay.Semester -> semesterTarget = null
            else -> Unit
        }
    }
    fun clearAllOverlays() {
        overlayStack.clear()
        closingOverlays.clear()
        periodEditorState = null
        courseEditor = null
        courseDetailTarget = null
        importOverlayOutcome = null
        semesterTarget = null
        viewModel.dismissImportSheet()
    }
    LaunchedEffect(overlayStack.isNotEmpty(), courseDetailTarget != null) {
        onOverlayVisibilityChange(overlayStack.isNotEmpty() || courseDetailTarget != null)
    }
    DisposableEffect(Unit) {
        onDispose { onOverlayVisibilityChange(false) }
    }
    val showLunar by viewModel.showLunar.collectAsState()
    val session by viewModel.session.collectAsState()
    val agendaPagerState = rememberPagerState(initialPage = 0, pageCount = { 2 })
    val agendaScope = rememberCoroutineScope()
    val agendaMode = agendaPagerState.currentPage == 0
    val agendaSpec = if (LocalLowDeviceMode.current) snap() else tween<Float>(300, easing = LinearOutSlowInEasing)
    fun selectAgenda(agenda: Boolean) {
        agendaScope.launch {
            agendaPagerState.animateScrollToPage(
                page = if (agenda) 0 else 1,
                animationSpec = agendaSpec,
            )
        }
    }
    val learningPending = if (session.mode == SessionStore.MODE_NONE) {
        null
    } else {
        learningTasks.count { !it.completed }
    }
    val remindEnabled by viewModel.classRemindEnabled.collectAsState()
    val remindMinutes by viewModel.classRemindMinutes.collectAsState()
    val countdownEnabled by viewModel.countdownEnabled.collectAsState()
    var liveActivityIssue by remember { mutableStateOf<LiveActivityIssue?>(null) }
    var lastSettingsIssue by remember { mutableStateOf<LiveActivityIssue?>(null) }
    val tailMinutes by viewModel.classTailMinutes.collectAsState()
    val periodTimes by viewModel.periodTimes.collectAsState()
    val academicStatus by viewModel.academicStatus.collectAsState()
    val showWeekend by viewModel.showWeekend.collectAsState()
    val showEvening by viewModel.showEvening.collectAsState()
    val periodRule by viewModel.periodRule.collectAsState()
    fun openPeriodSettings(
        origin: Offset,
        timetableId: String?,
        times: List<PeriodTime>,
        rule: PeriodRule,
    ) {
        periodEditorState = PeriodEditorState(timetableId, times, rule)
        pushOverlay(TimetableOverlay.Periods, origin)
    }
    fun openCurrentPeriodSettings(origin: Offset) {
        openPeriodSettings(
            origin = origin,
            timetableId = timetables.firstOrNull { it.isCurrent }?.id,
            times = periodTimes,
            rule = periodRule,
        )
    }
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
    val agendaListState = rememberLazyListState()
    val weekListState = rememberLazyListState()
    val sortedCourses = courses.sortedWith(
        compareBy<Course> { it.weekday }.thenBy { it.startPeriod }.thenBy { it.name }
    )
    val context = LocalContext.current
    val liveActivitySettingsLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.StartActivityForResult(),
    ) {
        if (countdownEnabled) {
            // Returning from system settings: permissions may now be granted.
            viewModel.setCountdownEnabled(true)
            val remaining = detectLiveActivityIssue(context)
            liveActivityIssue = if (remaining != null && remaining != lastSettingsIssue) {
                remaining
            } else {
                null
            }
        }
        lastSettingsIssue = null
    }
    fun openLiveActivitySettings(issue: LiveActivityIssue) {
        lastSettingsIssue = issue
        liveActivityIssue = null
        runCatching {
            liveActivitySettingsLauncher.launch(liveActivitySettingsIntent(context, issue))
        }.onFailure {
            runCatching {
                liveActivitySettingsLauncher.launch(appNotificationSettingsIntent(context))
            }.onFailure {
                viewModel.showMessage("无法打开系统设置")
            }
        }
    }
    LaunchedEffect(countdownEnabled) {
        if (countdownEnabled) {
            val issue = detectLiveActivityIssue(context)
            if (issue == LiveActivityIssue.ExactAlarm || issue == LiveActivityIssue.Background) {
                liveActivityIssue = issue
            }
        }
    }
    val semesterStartRaw by viewModel.semesterStart.collectAsState()
    val semesterStart = remember(semesterStartRaw) {
        semesterStartRaw?.let { runCatching { LocalDate.parse(it) }.getOrNull() }
    }
    val currentTimetable = timetables.firstOrNull { it.isCurrent }
    val today = LocalDate.now()
    val currentWeek = CourseWeeks.currentWeek(semesterStart, today)
    val maxWeek = maxOf(
        currentTimetable?.totalWeeks ?: 20,
        CourseWeeks.maxWeek(courses.map { it.weeks }),
        currentWeek ?: 1,
        1,
    )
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
        val created = viewModel.applyAcademicSchedule(json, CourseSources.WEB)
        if (created != null && created.isCurrent) {
            val createdStart = created.semesterStart
                ?.let { runCatching { LocalDate.parse(it) }.getOrNull() }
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
                if (minWeek != null && createdStart != null) {
                    selectedDate = CourseWeeks.weekStart(createdStart, minWeek)?.toString() ?: selectedDate
                }
            }
        }
        if (created != null) {
            pushOverlay(TimetableOverlay.Manage, menuButtonOrigin.center())
            if (created.isCurrent && created.semesterStart.isNullOrBlank()) {
                semesterTarget = created
                pushOverlay(TimetableOverlay.Semester, menuButtonOrigin.center())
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
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "课程表",
                        style = MaterialTheme.typography.displayLarge,
                        color = HezhiColors.Ink,
                    )
                    Text(
                        text = when {
                            currentTimetable == null ->
                                "从右上角「+」导入或新建课表"
                            courses.isEmpty() && academicStatus.loggedIn ->
                                "「${currentTimetable.name}」暂无课程 · 点击右上角「+」获取课表"
                            courses.isEmpty() ->
                                "「${currentTimetable.name}」暂无课程 · 右上角「+」导入，或到课表管理添加"
                            else -> "「${currentTimetable.name}」· 已保存 ${courses.size} 门课程 · 第 $week 周"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = HezhiColors.Titanium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                AgendaModeToggle(
                    agendaMode = agendaMode,
                    onAgendaChange = { selectAgenda(it) },
                )
                Spacer(Modifier.width(8.dp))
                GlassIconButton(
                    icon = Icons.Rounded.Add,
                    contentDescription = "课程操作",
                    onClick = { pushOverlay(TimetableOverlay.Menu, menuButtonOrigin.center()) },
                    modifier = Modifier.trackOrigin(menuButtonOrigin),
                )
            }
            Spacer(Modifier.height(6.dp))
        }

        HorizontalPager(
            state = agendaPagerState,
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            userScrollEnabled = false,
            beyondViewportPageCount = 1,
            key = { it },
        ) { page ->
            if (page == 0) {
                LazyColumn(
                    state = agendaListState,
                    modifier = Modifier.fillMaxSize(),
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
                                message = "从右上角 + 导入课表；已有课表时可在「课表管理 → 编辑」点击空白格手动添加。每次导入都会新建独立课表。",
                            )
                        }
                    } else {
                        item {
                            TimetableAgenda(
                                selectedDate = picked,
                                today = today,
                                week = week,
                                semesterStart = semesterStart,
                                weekStart = weekStart,
                                courses = courses,
                                periodTimes = periodTimes,
                                showOverview = showOverview,
                                learningPending = learningPending,
                                onSelectDate = { selectedDate = it.toString() },
                                onOpenCourse = { course, origin -> openCourseDetail(course, origin) },
                                onQuickAction = onQuickAction,
                                onDateJump = { origin -> pushOverlay(TimetableOverlay.DateJump, origin) },
                            )
                        }
                        item {
                            Text(
                                text = "提示：学号密码、网页登录或图片导入都会新建独立课表；可在「课表管理」切换当前或编辑课程。",
                                style = MaterialTheme.typography.bodySmall,
                                color = HezhiColors.Titanium2,
                                modifier = Modifier.padding(horizontal = 4.dp),
                            )
                        }
                    }
                }
            } else {
                LazyColumn(
                    state = weekListState,
                    modifier = Modifier.fillMaxSize(),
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
                                message = "从右上角 + 导入课表；已有课表时可在「课表管理 → 编辑」点击空白格手动添加。每次导入都会新建独立课表。",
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
                                weekGridView = true,
                                onToggleView = { selectAgenda(true) },
                                onMore = { origin -> pushOverlay(TimetableOverlay.Menu, origin) },
                            )
                        }
                        item {
                            SectionHeading(title = "周课表", trailing = "第 $week 周")
                        }
                        item {
                            WeekScheduleGrid(
                                courses = weekCourses,
                                week = week,
                                weekStartDate = weekStart,
                                selectedDate = picked,
                                today = today,
                                showWeekend = showWeekend,
                                periods = visiblePeriodTimes,
                                rule = periodRule,
                                onPeriodClick = { origin -> openCurrentPeriodSettings(origin) },
                                onCourseClick = { course, origin ->
                                    openCourseDetail(course, origin)
                                },
                            )
                        }
                        item {
                            Text(
                                text = "提示：学号密码、网页登录或图片导入都会新建独立课表；可在「课表管理」切换当前或编辑课程。",
                                style = MaterialTheme.typography.bodySmall,
                                color = HezhiColors.Titanium2,
                                modifier = Modifier.padding(horizontal = 4.dp),
                            )
                        }
                    }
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
                    else -> RevealPlacement.Full
                },
                isTop = entry.id == overlayStack.lastOrNull()?.id,
                onDismiss = { closeTopOverlay() },
                onClosed = { removeOverlay(entry.id) },
            ) {
                when (page) {
                    TimetableOverlay.Menu -> CourseActionSheet(
                        onDismiss = { closeTopOverlay() },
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
                        remind = remindEnabled,
                        remindMinutes = remindMinutes,
                        tailMinutes = tailMinutes,
                        countdown = countdownEnabled,
                        showWeekend = showWeekend,
                        showEvening = showEvening,
                        onRemind = viewModel::setClassRemind,
                        onMinutes = viewModel::setRemindMinutes,
                        onTailMinutes = viewModel::setTailMinutes,
                        onCountdown = { enabled ->
                            viewModel.setCountdownEnabled(enabled)
                            liveActivityIssue = if (enabled) detectLiveActivityIssue(context) else null
                        },
                        onTestIsland = { viewModel.testIslandNotification() },
                        onWeekend = { viewModel.setTimetableDisplay(it, showEvening) },
                        onEvening = { viewModel.setTimetableDisplay(showWeekend, it) },
                    )

                    TimetableOverlay.Periods -> periodEditorState?.let { state ->
                        PeriodEditorSheet(
                            state = state,
                            onDismiss = { closeTopOverlay() },
                            onSave = { rule, times ->
                                if (viewModel.setPeriodSchedule(state.timetableId, rule, times) == null) closeTopOverlay()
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

                    TimetableOverlay.Manage -> TimetableManagePage(
                        timetables = timetables,
                        onBack = { closeTopOverlay() },
                        onEdit = { table, origin ->
                            pushOverlay(TimetableOverlay.EditTimetable(table.id), origin)
                        },
                        onSetCurrent = { table, origin ->
                            val needsSemester = table.semesterStart.isNullOrBlank()
                            viewModel.setCurrentTimetable(table.id)
                            if (needsSemester) {
                                semesterTarget = table
                                pushOverlay(TimetableOverlay.Semester, origin)
                            }
                        },
                        onSetSemester = { table, origin ->
                            if (!table.isCurrent) viewModel.setCurrentTimetable(table.id)
                            semesterTarget = table
                            pushOverlay(TimetableOverlay.Semester, origin)
                        },
                        onRename = { table, name -> viewModel.renameTimetable(table.id, name) },
                        onDelete = { table -> viewModel.deleteTimetable(table.id) },
                    )

                    is TimetableOverlay.EditTimetable -> {
                        val table = timetables.firstOrNull { it.id == page.timetableId }
                        if (table == null) {
                            LaunchedEffect(page.timetableId) { closeTopOverlay() }
                        } else {
                            val editSchedule = table.periodSchedule
                            val editPeriods = remember(editSchedule, periodTimes) {
                                if (editSchedule.isNullOrBlank()) periodTimes else PeriodTimes.parse(editSchedule)
                            }
                            val editRule = remember(editSchedule, periodRule) {
                                if (editSchedule.isNullOrBlank()) periodRule else PeriodTimes.ruleOf(editSchedule)
                            }
                            TimetableEditPage(
                                timetable = table,
                                periods = editPeriods,
                                rule = editRule,
                                showWeekend = showWeekend,
                                onBack = { closeTopOverlay() },
                                onCourseClick = { course, origin -> openCourseDetail(course, origin) },
                                onNewCourse = { slot, origin -> openNewCourseForm(table, slot, origin) },
                                onPeriodClick = { origin ->
                                    openPeriodSettings(origin, table.id, editPeriods, editRule)
                                },
                            )
                        }
                    }

                    TimetableOverlay.CourseEditor -> courseEditor?.let { form ->
                        val editorSchedule = timetables.firstOrNull { it.id == form.timetableId }?.periodSchedule
                        val editorPeriods = remember(editorSchedule, periodTimes) {
                            if (editorSchedule.isNullOrBlank()) periodTimes else PeriodTimes.parse(editorSchedule)
                        }
                        CourseFormPage(
                            initial = form,
                            periods = editorPeriods,
                            onCancel = { closeTopOverlay() },
                            onDone = { newForm ->
                                val error = viewModel.saveCourse(
                                    timetableId = newForm.timetableId,
                                    course = newForm.toCourse(),
                                    isNew = newForm.id == null,
                                )
                                if (error == null) {
                                    closeTopOverlay()
                                }
                                error
                            },
                            onDelete = if (form.id == null) null else { origin ->
                                pushOverlay(TimetableOverlay.CourseDelete, origin)
                            },
                        )
                    }

                    TimetableOverlay.CourseDelete -> courseEditor?.let { form ->
                        ConfirmOverlayContent(
                            title = "删除这门课程？",
                            message = "只会删除这张课表中的这条记录，不会影响学校系统，也不会删除其他课表。",
                            confirmText = "删除",
                            onDismiss = { closeTopOverlay() },
                            onConfirm = {
                                form.id?.let { viewModel.deleteCourse(it) }
                                closeTopOverlay(2)
                            },
                        )
                    }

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
                        onDismiss = {
                            val success = viewModel.academicDirectSync.value.success == true
                            clearAllOverlays()
                            viewModel.clearAcademicDirectSyncState()
                            if (success) {
                                pushOverlay(TimetableOverlay.Manage, menuButtonOrigin.center())
                                val current = viewModel.timetables.value.firstOrNull { it.isCurrent }
                                if (current != null && current.semesterStart.isNullOrBlank()) {
                                    semesterTarget = current
                                    pushOverlay(TimetableOverlay.Semester, menuButtonOrigin.center())
                                }
                            }
                        },
                        onWebSync = { year, termNo ->
                            viewModel.clearAcademicDirectSyncState()
                            clearAllOverlays()
                            launchSync(year, termNo, wantTermStart = true, forceLogin = false)
                        },
                    )

                    TimetableOverlay.Import -> importOverlayOutcome?.let { outcome ->
                        ImportResultSheet(
                            outcome = outcome,
                            onDismiss = {
                                viewModel.dismissImportSheet()
                                closeTopOverlay()
                            },
                            onSaveNew = {
                                val ok = viewModel.confirmImport()
                                if (ok) {
                                    clearAllOverlays()
                                    pushOverlay(TimetableOverlay.Manage, menuButtonOrigin.center())
                                    val newest = viewModel.timetables.value.maxByOrNull { it.createdAt }
                                    if (newest?.isCurrent == true && newest.semesterStart.isNullOrBlank()) {
                                        semesterTarget = newest
                                        pushOverlay(TimetableOverlay.Semester, menuButtonOrigin.center())
                                    }
                                }
                                ok
                            },
                            onManualAdd = { origin ->
                                viewModel.dismissImportSheet()
                                closeTopOverlay()
                                openNewCourseForCurrent(origin)
                            },
                        )
                    }

                    TimetableOverlay.Semester -> SemesterStartOverlay(
                        initial = semesterTarget?.semesterStart
                            ?.let { runCatching { LocalDate.parse(it) }.getOrNull() }
                            ?: semesterStart,
                        onDismiss = { closeTopOverlay() },
                        onSave = {
                            semesterTarget?.let { target ->
                                if (!target.isCurrent) viewModel.setCurrentTimetable(target.id)
                            }
                            viewModel.setSemesterStart(it)
                            semesterTarget = null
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

    val detailTarget = courseDetailTarget
    if (detailTarget != null) {
        val table = timetables.firstOrNull { it.id == detailTarget.timetableId }
        val course = table?.courses?.firstOrNull { it.id == detailTarget.courseId }
        if (table != null && course != null) {
            val detailPeriods = remember(table.periodSchedule, periodTimes) {
                val schedule = table.periodSchedule
                if (schedule.isNullOrBlank()) periodTimes else PeriodTimes.parse(schedule)
            }
            CourseDetailSheet(
                course = course,
                periods = detailPeriods,
                onDismiss = { courseDetailTarget = null },
                onEdit = { openCourseEdit(course, detailTarget.origin) },
                onAdd = {
                    openNewCourseForm(
                        table = table,
                        slot = course.slots.firstOrNull() ?: CourseSlot(1, 1, 2),
                        origin = detailTarget.origin,
                    )
                },
            )
        } else {
            LaunchedEffect(detailTarget) { courseDetailTarget = null }
        }
    }

    liveActivityIssue?.let { issue ->
        LiveActivityPermissionDialog(
            issue = issue,
            onDismiss = { liveActivityIssue = null },
            onOpenSettings = { openLiveActivitySettings(issue) },
        )
    }

    }
}

@Composable
private fun LiveActivityPermissionDialog(
    issue: LiveActivityIssue,
    onDismiss: () -> Unit,
    onOpenSettings: () -> Unit,
) {
    val unsupported = issue == LiveActivityIssue.Unsupported
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                when (issue) {
                    LiveActivityIssue.Notifications -> "需要通知权限"
                    LiveActivityIssue.LiveActivity -> "需要开启实时活动"
                    LiveActivityIssue.ExactAlarm -> "需要精确闹钟权限"
                    LiveActivityIssue.Background -> "需要允许后台运行"
                    LiveActivityIssue.Unsupported -> "系统暂不支持实时活动"
                }
            )
        },
        text = {
            Text(
                when (issue) {
                    LiveActivityIssue.Notifications ->
                        "开启通知栏实时活动需要先允许合职助手发送通知，否则系统无法显示任何通知。"
                    LiveActivityIssue.LiveActivity ->
                        "系统还没有允许合职助手显示实时活动（流体云/灵动岛）。开启后才能上岛；未开启时会退回普通通知栏。"
                    LiveActivityIssue.ExactAlarm ->
                        "通知栏实时活动需要精确闹钟，才能在课间、下课和下一节开始时自动刷新。未开启时，灵动岛可能停在“正在上课 00:00”很久，直到手动打开合职助手才恢复。"
                    LiveActivityIssue.Background ->
                        "系统可能限制后台刷新，导致灵动岛不能按时切换。请允许合职助手忽略电池优化；如果系统里还有“自启动/允许后台运行”开关，也请一并打开。"
                    LiveActivityIssue.Unsupported ->
                        "当前系统低于 Android 16，无法显示流体云/灵动岛实时活动，会继续使用普通通知栏提醒。"
                }
            )
        },
        confirmButton = {
            if (unsupported) {
                TextButton(onClick = onDismiss) { Text("知道了") }
            } else {
                TextButton(onClick = onOpenSettings) { Text("去开启") }
            }
        },
        dismissButton = if (unsupported) {
            null
        } else {
            {
                TextButton(onClick = onDismiss) {
                    Text("取消", color = HezhiColors.Titanium)
                }
            }
        },
    )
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
    onDirectSync: (Offset) -> Unit,
    onSync: (Offset) -> Unit,
    onImport: (Offset) -> Unit,
    onSample: (Offset) -> Unit,
    onManage: (Offset) -> Unit,
    remind: Boolean,
    remindMinutes: Int,
    tailMinutes: Int,
    countdown: Boolean,
    showWeekend: Boolean,
    showEvening: Boolean,
    onRemind: (Boolean) -> Unit,
    onMinutes: (Int) -> Unit,
    onTailMinutes: (Int) -> Unit,
    onCountdown: (Boolean) -> Unit,
    onTestIsland: (Offset) -> Unit,
    onWeekend: (Boolean) -> Unit,
    onEvening: (Boolean) -> Unit,
) {
    RevealPageScaffold(
        title = "课程操作",
        onClose = onDismiss,
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Text("课程", style = MaterialTheme.typography.labelMedium, color = HezhiColors.Titanium)
        ActionRow("学号密码获取课表", "直接登录学校系统；每次成功读取都新建独立课表", onDirectSync)
        ActionRow("网页登录获取课表", "打开学校统一身份认证页面；每次成功读取都新建独立课表（备用）", onSync)
        Column(
            modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(HezhiColors.Paper),
        ) {
            ActionRow("图片导入", "从相册选择课表图片，识别后新建独立课表", onImport)
            val sampleOrigin = rememberOriginHandle()
            TextButton(
                onClick = { onSample(sampleOrigin.center()) },
                modifier = Modifier.trackOrigin(sampleOrigin).padding(start = 8.dp, bottom = 4.dp),
            ) {
                Text("试用示例", color = HezhiPageTokens.PrimaryButton)
            }
        }
        ActionRow("课表管理", "切换当前课表、修改开学时间、编辑课程", onManage)
        Text("课表", style = MaterialTheme.typography.labelMedium, color = HezhiColors.Titanium)
        SwitchRow("课前上课提醒", "提前 $remindMinutes 分钟发出提醒", remind, onRemind)
        MinuteInputRow(
            title = "课前提前量",
            value = remindMinutes,
            range = 1..180,
            onChange = onMinutes,
        )
        Text(
            text = "课前提醒和通知栏实时活动共用这个提前量。",
            style = MaterialTheme.typography.bodySmall,
            color = HezhiColors.Titanium2,
            modifier = Modifier.padding(horizontal = 4.dp),
        )
        SwitchRow(
            "通知栏实时活动",
            "课前 $remindMinutes 分钟开始，本时段下课后保留 $tailMinutes 分钟",
            countdown,
            onCountdown,
        )
        MinuteInputRow(
            title = "下课后继续显示",
            value = tailMinutes,
            range = 0..180,
            onChange = onTailMinutes,
        )
        ActionRow("测试上岛", "发送 60 秒测试通知，检查状态栏、流体云或灵动岛是否显示", onTestIsland)
        SwitchRow("显示周末", "周课表显示周六、周日", showWeekend, onWeekend)
        SwitchRow("显示晚课", "显示第 9–10 节", showEvening, onEvening)
    }
}

@Composable
private fun MinuteInputRow(
    title: String,
    value: Int,
    range: IntRange,
    onChange: (Int) -> Unit,
) {
    var text by remember { mutableStateOf(value.toString()) }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(HezhiColors.Paper)
            .padding(horizontal = 16.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleMedium, color = HezhiColors.Ink)
            Text(
                "范围 ${range.first}–${range.last} 分钟",
                style = MaterialTheme.typography.bodySmall,
                color = HezhiColors.Titanium,
            )
        }
        Box(modifier = Modifier.width(96.dp)) {
            HezhiTextField(
                value = text,
                onValueChange = { raw ->
                    val digits = raw.filter { it.isDigit() }.take(3)
                    text = digits
                    digits.toIntOrNull()?.let { onChange(it.coerceIn(range.first, range.last)) }
                },
                label = "分钟",
                keyboardOptions = KeyboardOptions(
                    keyboardType = KeyboardType.Number,
                    imeAction = ImeAction.Done,
                ),
            )
        }
    }
}

@Composable
private fun SwitchRow(title: String, subtitle: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(HezhiColors.Paper)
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
            .background(HezhiColors.Paper)
            .clickable { onClick(handle.center()) }
            .padding(horizontal = 16.dp, vertical = 14.dp),
    ) {
        Text(title, style = MaterialTheme.typography.titleMedium, color = HezhiColors.Ink)
        Text(subtitle, style = MaterialTheme.typography.bodySmall, color = HezhiColors.Titanium)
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
                        .background(HezhiColors.Paper)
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
    var startTime by remember(periodNo) { mutableStateOf(current.start()) }
    var endTime by remember(periodNo) { mutableStateOf(current.end()) }
    fun setStart(next: LocalTime) {
        startTime = next
        endTime = next.plusMinutes(state.rule.lessonMinutes.toLong())
    }
    fun setEnd(next: LocalTime) {
        endTime = next
        startTime = next.minusMinutes(state.rule.lessonMinutes.toLong())
    }
    RevealDialogScaffold(
        title = "修改第 $periodNo 节",
        onClose = {
            state.error = null
            onClose()
        },
    ) {
        Text("开始", style = MaterialTheme.typography.labelMedium, color = HezhiColors.Titanium)
        WheelTimePicker(
            hour = startTime.hour,
            minute = startTime.minute,
            onHourChange = { setStart(startTime.withHour(it)) },
            onMinuteChange = { setStart(startTime.withMinute(it)) },
            modifier = Modifier.fillMaxWidth(),
        )
        Text("结束", style = MaterialTheme.typography.labelMedium, color = HezhiColors.Titanium)
        WheelTimePicker(
            hour = endTime.hour,
            minute = endTime.minute,
            onHourChange = { setEnd(endTime.withHour(it)) },
            onMinuteChange = { setEnd(endTime.withMinute(it)) },
            modifier = Modifier.fillMaxWidth(),
        )
        Text(
            "修改开始或结束会自动按单节 ${state.rule.lessonMinutes} 分钟同步另一端。",
            style = MaterialTheme.typography.bodySmall,
            color = HezhiColors.Titanium2,
        )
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
                if (!endTime.isAfter(startTime)) {
                    state.error = "下课要晚于上课"
                    return@TextButton
                }
                val next = PeriodTimes.adjustStart(state.rule, state.draft, periodNo, startTime)
                val nextError = PeriodTimes.validate(next)
                if (nextError != null) {
                    state.error = nextError
                    return@TextButton
                }
                val newStart = next.firstOrNull { it.period == periodNo }?.start() ?: startTime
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
    var editing by remember { mutableStateOf(false) }
    var draftHour by remember(hour, minute) { mutableStateOf(hour) }
    var draftMinute by remember(hour, minute) { mutableStateOf(minute) }
    Column(modifier = modifier) {
        Text(label, style = MaterialTheme.typography.labelSmall, color = HezhiColors.Titanium)
        Spacer(Modifier.height(4.dp))
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .background(HezhiColors.Paper)
                .border(1.dp, HezhiColors.Hairline, RoundedCornerShape(12.dp))
                .clickable {
                    draftHour = hour
                    draftMinute = minute
                    editing = true
                }
                .padding(horizontal = 10.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                "%02d:%02d".format(hour, minute),
                style = MaterialTheme.typography.titleMedium,
                color = HezhiColors.Ink,
                modifier = Modifier.weight(1f),
            )
            Text("选择", style = MaterialTheme.typography.labelSmall, color = HezhiPageTokens.PrimaryButton)
        }
    }
    if (editing) {
        AlertDialog(
            onDismissRequest = { editing = false },
            title = { Text(label) },
            text = {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    WheelTimePicker(
                        hour = draftHour,
                        minute = draftMinute,
                        onHourChange = { draftHour = it },
                        onMinuteChange = { draftMinute = it },
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    onChanged(draftHour, draftMinute)
                    editing = false
                }) { Text("确定") }
            },
            dismissButton = {
                TextButton(onClick = { editing = false }) {
                    Text("取消", color = HezhiColors.Titanium)
                }
            },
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
                val palette = coursePalette(course)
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
            text = "直接登录学校统一身份认证并读取当前学期课表，不需要打开网页。每次读取成功都会新建独立课表，不会合并或覆盖已有课表。",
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
                "将复用网页登录建立的教务会话；如果会话过期，会自动打开学校统一认证页面。读取成功后会新建独立课表，不改动已有课表。"
            } else {
                "通过学校官方统一身份认证页面登录后读取课表，作为学号密码直连失败时的备用方式。读取成功后会新建独立课表，不改动已有课表。"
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
                    semesterStart == null -> "可在「课表管理」中修改开学时间"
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
    val palette = coursePalette(course)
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
    val palette = coursePalette(course)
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
    onDismiss: () -> Unit,
    onSaveNew: () -> Boolean,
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
                    text = "以下字段由 OCR 与版面解析自动抽取，保存后可在课表中继续编辑。保存会新建一张独立课表，不会合并、替换或覆盖已有课表。",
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
                Text(
                    text = "没有当前课表时会自动设为当前；已有当前课表时不会切换。",
                    style = MaterialTheme.typography.bodySmall,
                    color = HezhiColors.Titanium2,
                )
                Spacer(Modifier.height(10.dp))
                HezhiPrimaryButton(
                    text = "保存为新课程表",
                    onClick = { onSaveNew() },
                    modifier = Modifier.fillMaxWidth(),
                )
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
