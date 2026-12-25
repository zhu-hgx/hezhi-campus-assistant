package com.hezhi.assistant

import android.app.Application
import com.hezhi.assistant.legal.LegalDocuments
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.hezhi.assistant.academic.AcademicDefaults
import com.hezhi.assistant.academic.AcademicDirectClient
import com.hezhi.assistant.academic.AcademicDirectResult
import com.hezhi.assistant.academic.AcademicDirectStore
import com.hezhi.assistant.academic.AcademicParsers
import com.hezhi.assistant.academic.AcademicSessionStore
import com.hezhi.assistant.academic.AcademicStatus
import com.hezhi.assistant.academic.AcademicTerm
import com.hezhi.assistant.academic.ScheduleReport
import com.hezhi.assistant.data.Course
import com.hezhi.assistant.data.CourseSources
import com.hezhi.assistant.data.LearningProfile
import com.hezhi.assistant.data.LocalStore
import com.hezhi.assistant.data.Timetable
import com.hezhi.assistant.data.TimetableRules
import com.hezhi.assistant.data.TodoTask
import com.hezhi.assistant.data.newId
import com.hezhi.assistant.diagnostics.AppDiagnostics
import com.hezhi.assistant.diagnostics.DiagLog
import com.hezhi.assistant.diagnostics.DiagnosticReport
import com.hezhi.assistant.learning.ChaoxingApi
import com.hezhi.assistant.learning.DemoLearning
import com.hezhi.assistant.learning.LearningNotificationPrefs
import com.hezhi.assistant.learning.SessionStore
import com.hezhi.assistant.learning.filterLocalReadNotices
import com.hezhi.assistant.notify.LearningNotificationScheduler
import com.hezhi.assistant.notify.LearningNotifications
import com.hezhi.assistant.selftest.SelfTestReport
import com.hezhi.assistant.selftest.SelfTestRunner
import com.hezhi.assistant.timetable.TimetableImportOutcome
import com.hezhi.assistant.timetable.TimetableImporter
import com.hezhi.assistant.ui.theme.AccentStyle
import com.hezhi.assistant.ui.theme.HezhiAppearance
import com.hezhi.assistant.update.AppUpdateInfo
import com.hezhi.assistant.update.UpdateChecker
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.File
import java.time.LocalDate

data class SessionUi(
    val mode: String = SessionStore.MODE_NONE,
    val profile: LearningProfile? = null,
)

data class AcademicDirectSyncState(
    val running: Boolean = false,
    val success: Boolean? = null,
    val message: String = "",
)

/** 首次设置步骤数量，需与 OnboardingScreen 中的 GUIDE_STEPS 保持一致。 */
const val ONBOARDING_STEP_COUNT = 5

class MainViewModel(app: Application) : AndroidViewModel(app) {
    private companion object {
        const val KEY_SEMESTER_START = "semester_start"
        const val KEY_SHOW_WEEKEND = "timetable_show_weekend"
        const val KEY_SHOW_EVENING = "timetable_show_evening"
        const val KEY_LOW_DEVICE = "low_device_mode"
        const val KEY_REMIND = "class_remind_enabled"
        const val KEY_REMIND_MINUTES = "class_remind_minutes"
        const val KEY_TAIL_MINUTES = "class_countdown_tail_minutes"
        const val KEY_COUNTDOWN = "class_countdown_enabled"
        const val KEY_MUTED = "class_remind_muted"
        const val KEY_PERIODS = "period_times_json"
        const val KEY_CALENDAR_MONTH = "calendar_month_view"
        const val KEY_SHOW_LUNAR = "calendar_show_lunar"
        const val KEY_DAY_VIEW = "timetable_day_view"
        const val KEY_GUIDE_DONE = "onboarding_done"
        const val KEY_GUIDE_STEP = "onboarding_step"
        const val KEY_LEGAL_ACCEPTED = "legal_accepted_version"
        const val KEY_UPDATE_LAST_CHECK = "update_last_check_at"
        const val UPDATE_CHECK_INTERVAL_MS = 24L * 60L * 60L * 1000L
    }

    private val context = app.applicationContext
    private val store = LocalStore(File(app.filesDir, "store"))
    private val auth = ChaoxingApi(app)
    private val academicDirectStore = AcademicDirectStore(app)
    private val academicDirectClient = AcademicDirectClient(academicDirectStore)

    private val initialTimetables = store.loadTimetables()

    private val _timetables = MutableStateFlow(initialTimetables)
    val timetables: StateFlow<List<Timetable>> = _timetables.asStateFlow()

    private val initialCurrent = initialTimetables.firstOrNull { it.isCurrent }
    private val _courses = MutableStateFlow(initialCurrent?.courses.orEmpty())
    val courses: StateFlow<List<Course>> = _courses.asStateFlow()

    private val _importing = MutableStateFlow(false)
    val importing: StateFlow<Boolean> = _importing.asStateFlow()

    private val _importSheet = MutableStateFlow<TimetableImportOutcome?>(null)
    val importSheet: StateFlow<TimetableImportOutcome?> = _importSheet.asStateFlow()

    private val _semesterStart = MutableStateFlow(
        if (initialCurrent != null) {
            initialCurrent.semesterStart
        } else {
            store.loadSetting(KEY_SEMESTER_START)
        },
    )
    val semesterStart: StateFlow<String?> = _semesterStart.asStateFlow()

    private val _showWeekend = MutableStateFlow(store.loadSetting(KEY_SHOW_WEEKEND) == "1")
    val showWeekend: StateFlow<Boolean> = _showWeekend.asStateFlow()

    private val _showEvening = MutableStateFlow(store.loadSetting(KEY_SHOW_EVENING) != "0")
    val showEvening: StateFlow<Boolean> = _showEvening.asStateFlow()

    private val _lowDeviceMode = MutableStateFlow(store.loadSetting(KEY_LOW_DEVICE) == "1")
    val lowDeviceMode: StateFlow<Boolean> = _lowDeviceMode.asStateFlow()

    private val _darkMode = MutableStateFlow(store.loadSetting(SettingsKeys.DARK_MODE) == "1")
    val darkMode: StateFlow<Boolean> = _darkMode.asStateFlow()

    private val _accentStyle = MutableStateFlow(
        runCatching {
            AccentStyle.valueOf(store.loadSetting(SettingsKeys.ACCENT) ?: AccentStyle.Blue.name)
        }.getOrDefault(AccentStyle.Blue),
    )
    val accentStyle: StateFlow<AccentStyle> = _accentStyle.asStateFlow()

    private val _showOverview = MutableStateFlow(store.loadSetting(SettingsKeys.SHOW_OVERVIEW) != "0")
    val showOverview: StateFlow<Boolean> = _showOverview.asStateFlow()

    private val _avatarPath = MutableStateFlow(store.loadSetting(SettingsKeys.AVATAR_PATH).orEmpty())
    val avatarPath: StateFlow<String> = _avatarPath.asStateFlow()

    private val _pickupNotify = MutableStateFlow(store.loadSetting(SettingsKeys.PICKUP_NOTIFY) != "0")
    val pickupNotifyEnabled: StateFlow<Boolean> = _pickupNotify.asStateFlow()

    private val _classRemind = MutableStateFlow(store.loadSetting(KEY_REMIND) == "1")
    val classRemindEnabled: StateFlow<Boolean> = _classRemind.asStateFlow()
    private val _remindMinutes = MutableStateFlow(
        store.loadSetting(KEY_REMIND_MINUTES)?.toIntOrNull()?.coerceIn(1, 180) ?: 15,
    )
    val classRemindMinutes: StateFlow<Int> = _remindMinutes.asStateFlow()
    private val _tailMinutes = MutableStateFlow(
        store.loadSetting(KEY_TAIL_MINUTES)?.toIntOrNull()?.coerceIn(0, 180) ?: 15,
    )
    val classTailMinutes: StateFlow<Int> = _tailMinutes.asStateFlow()
    private val _countdown = MutableStateFlow(store.loadSetting(KEY_COUNTDOWN) == "1")
    val countdownEnabled: StateFlow<Boolean> = _countdown.asStateFlow()
    private val _muted = MutableStateFlow(store.loadSetting(KEY_MUTED).orEmpty().split('|').filter { it.isNotBlank() }.toSet())
    val mutedCourses: StateFlow<Set<String>> = _muted.asStateFlow()
    private val initialPeriodRaw = store.loadSetting(KEY_PERIODS)
    init {
        com.hezhi.assistant.timetable.PeriodTimes.migrateLegacyDefault(initialPeriodRaw)?.let { migrated ->
            store.saveSetting(KEY_PERIODS, migrated)
        }
        // 旧版本只有一份全局作息：迁移时复制到每张已有课表，之后每张课表各自维护。
        val fallbackSchedule = store.loadSetting(KEY_PERIODS) ?: defaultPeriodSchedule()
        val filledTimetables = _timetables.value.map { table ->
            if (table.periodSchedule.isNullOrBlank()) table.copy(periodSchedule = fallbackSchedule) else table
        }
        if (filledTimetables != _timetables.value) {
            store.saveTimetables(filledTimetables)
            _timetables.value = filledTimetables
            _courses.value = filledTimetables.firstOrNull { it.isCurrent }?.courses.orEmpty()
        }
        val currentSchedule = filledTimetables.firstOrNull { it.isCurrent }?.periodSchedule
        if (!currentSchedule.isNullOrBlank() && store.loadSetting(KEY_PERIODS) != currentSchedule) {
            store.saveSetting(KEY_PERIODS, currentSchedule)
        }
        if (store.loadSetting(KEY_GUIDE_DONE) == null) {
            val guideStarted = store.loadSetting(KEY_GUIDE_STEP) != null
            if (!guideStarted) {
                val hasExistingData = store.loadCourses().isNotEmpty() ||
                    store.loadSetting(KEY_SEMESTER_START) != null ||
                    store.loadSetting(KEY_PERIODS) != null ||
                    store.loadSetting(KEY_CALENDAR_MONTH) != null ||
                    store.loadSetting(KEY_LOW_DEVICE) != null ||
                    SessionStore.mode() != SessionStore.MODE_NONE
                if (hasExistingData) store.saveSetting(KEY_GUIDE_DONE, "1")
                else store.saveSetting(KEY_GUIDE_STEP, "0")
            }
        }
    }
    private val _periods = MutableStateFlow(com.hezhi.assistant.timetable.PeriodTimes.parse(store.loadSetting(KEY_PERIODS)))
    val periodTimes: StateFlow<List<com.hezhi.assistant.timetable.PeriodTime>> = _periods.asStateFlow()
    private val _periodRule = MutableStateFlow(
        com.hezhi.assistant.timetable.PeriodTimes.ruleOf(store.loadSetting(KEY_PERIODS)),
    )
    val periodRule: StateFlow<com.hezhi.assistant.timetable.PeriodRule> = _periodRule.asStateFlow()
    private val _monthView = MutableStateFlow(store.loadSetting(KEY_CALENDAR_MONTH) == "1")
    val calendarMonthView: StateFlow<Boolean> = _monthView.asStateFlow()
    private val _showLunar = MutableStateFlow(store.loadSetting(KEY_SHOW_LUNAR) != "0")
    val showLunar: StateFlow<Boolean> = _showLunar.asStateFlow()
    private val _dayView = MutableStateFlow(store.loadSetting(KEY_DAY_VIEW) == "1")
    val dayView: StateFlow<Boolean> = _dayView.asStateFlow()
    private val _guideDone = MutableStateFlow(store.loadSetting(KEY_GUIDE_DONE) == "1")
    val guideDone: StateFlow<Boolean> = _guideDone.asStateFlow()
    private val _guideStep = MutableStateFlow(store.loadSetting(KEY_GUIDE_STEP)?.toIntOrNull()?.coerceIn(0, ONBOARDING_STEP_COUNT - 1) ?: 0)
    val guideStep: StateFlow<Int> = _guideStep.asStateFlow()

    private val _legalAccepted = MutableStateFlow(
        store.loadSetting(KEY_LEGAL_ACCEPTED) == LegalDocuments.versionHash,
    )
    val legalAccepted: StateFlow<Boolean> = _legalAccepted.asStateFlow()

    private val _academicStatus = MutableStateFlow(AcademicSessionStore.status(context))
    val academicStatus: StateFlow<AcademicStatus> = _academicStatus.asStateFlow()

    private val _academicDirectAccount = MutableStateFlow(academicDirectStore.account())
    val academicDirectAccount: StateFlow<String> = _academicDirectAccount.asStateFlow()

    private val _academicDirectSync = MutableStateFlow(AcademicDirectSyncState())
    val academicDirectSync: StateFlow<AcademicDirectSyncState> = _academicDirectSync.asStateFlow()

    private val _session = MutableStateFlow(SessionUi())
    val session: StateFlow<SessionUi> = _session.asStateFlow()

    private val _learningTasks = MutableStateFlow<List<TodoTask>>(emptyList())
    val learningTasks: StateFlow<List<TodoTask>> = _learningTasks.asStateFlow()

    private val _learningBusy = MutableStateFlow(false)
    val learningBusy: StateFlow<Boolean> = _learningBusy.asStateFlow()

    private val _learningError = MutableStateFlow<String?>(null)
    val learningError: StateFlow<String?> = _learningError.asStateFlow()

    private val _learningWarnings = MutableStateFlow<List<String>>(emptyList())
    val learningWarnings: StateFlow<List<String>> = _learningWarnings.asStateFlow()

    private val _learningMessage = MutableStateFlow<String?>(null)
    val learningMessage: StateFlow<String?> = _learningMessage.asStateFlow()
    private val _learningNotify = MutableStateFlow(
        store.loadSetting(LearningNotificationPrefs.KEY_ENABLED) == "1",
    )
    val learningNotifyEnabled: StateFlow<Boolean> = _learningNotify.asStateFlow()

    private val _message = MutableStateFlow<String?>(null)
    val message: StateFlow<String?> = _message.asStateFlow()
    private var messageJob: Job? = null

    private val _updateInfo = MutableStateFlow<AppUpdateInfo?>(null)
    val updateInfo: StateFlow<AppUpdateInfo?> = _updateInfo.asStateFlow()
    private val _updateChecking = MutableStateFlow(false)
    val updateChecking: StateFlow<Boolean> = _updateChecking.asStateFlow()
    private val _updateCheckMessage = MutableStateFlow<String?>(null)
    val updateCheckMessage: StateFlow<String?> = _updateCheckMessage.asStateFlow()
    private val _updateCheckError = MutableStateFlow(false)
    val updateCheckError: StateFlow<Boolean> = _updateCheckError.asStateFlow()

    private val _selfTestBusy = MutableStateFlow(false)
    val selfTestBusy: StateFlow<Boolean> = _selfTestBusy.asStateFlow()

    private val _selfTestReport = MutableStateFlow<SelfTestReport?>(null)
    val selfTestReport: StateFlow<SelfTestReport?> = _selfTestReport.asStateFlow()

    private val _selfTestError = MutableStateFlow<String?>(null)
    val selfTestError: StateFlow<String?> = _selfTestError.asStateFlow()

    private val _diagBusy = MutableStateFlow(false)
    val diagBusy: StateFlow<Boolean> = _diagBusy.asStateFlow()

    private val _diagReport = MutableStateFlow<DiagnosticReport?>(null)
    val diagReport: StateFlow<DiagnosticReport?> = _diagReport.asStateFlow()

    private val _diagError = MutableStateFlow<String?>(null)
    val diagError: StateFlow<String?> = _diagError.asStateFlow()

    init {
        restoreSession()
        refreshAcademicStatus()
    }

    fun showMessage(text: String) {
        messageJob?.cancel()
        messageJob = viewModelScope.launch {
            _message.value = text
            delay(2400)
            if (_message.value == text) _message.value = null
        }
    }

    fun dismissUpdate() {
        _updateInfo.value = null
    }

    /**
     * Daily, non-blocking update check. It only runs after the user reaches the main UI.
     * Failures are deliberately silent; the About page has an explicit retry button.
     */
    fun maybeAutoCheckForUpdates() {
        if (_updateChecking.value) return
        val now = System.currentTimeMillis()
        val last = store.loadSetting(KEY_UPDATE_LAST_CHECK)?.toLongOrNull() ?: 0L
        if (last > 0L && now - last < UPDATE_CHECK_INTERVAL_MS) return
        checkForUpdates(manual = false)
    }

    fun checkForUpdates(manual: Boolean) {
        if (_updateChecking.value) return
        val now = System.currentTimeMillis()
        if (!manual) {
            val last = store.loadSetting(KEY_UPDATE_LAST_CHECK)?.toLongOrNull() ?: 0L
            if (last > 0L && now - last < UPDATE_CHECK_INTERVAL_MS) return
        }
        _updateChecking.value = true
        _updateCheckMessage.value = null
        _updateCheckError.value = false
        store.saveSetting(KEY_UPDATE_LAST_CHECK, now.toString())
        viewModelScope.launch {
            try {
                val remote = UpdateChecker.fetchLatest()
                val localCode = UpdateChecker.localVersionCode(context)
                if (UpdateChecker.isNewer(remote.versionCode, localCode)) {
                    _updateInfo.value = remote
                    if (manual) {
                        _updateCheckMessage.value = "发现新版本 v${remote.versionName}，可前往下载页更新。"
                    }
                } else {
                    if (manual) {
                        _updateCheckMessage.value = "当前已是最新版本（v${SampleData.VERSION}）。"
                        _updateCheckError.value = false
                    }
                }
            } catch (e: Exception) {
                if (manual) {
                    _updateCheckMessage.value = "检查更新失败：${e.message ?: "网络不可用"}"
                    _updateCheckError.value = true
                }
            } finally {
                _updateChecking.value = false
            }
        }
    }

    // ------------------------------------------------------------------ 课表

    fun importFromUri(uri: Uri) {
        if (_importing.value) return
        viewModelScope.launch {
            _importing.value = true
            val outcome = runCatching {
                withContext(Dispatchers.Default) { TimetableImporter.importFromUri(context, uri) }
            }.getOrElse { error ->
                TimetableImportOutcome(
                    parse = com.hezhi.assistant.timetable.TimetableParseResult(
                        emptyList(),
                        listOf("导入异常：${error.message ?: "未知错误"}"),
                        "",
                    ),
                    rawText = "",
                    preprocessed = false,
                    imageWidth = 0,
                    imageHeight = 0,
                    error = "导入图片时发生错误：${error.message ?: "未知错误"}",
                )
            }
            _importing.value = false
            _importSheet.value = outcome
        }
    }

    fun importSample() {
        if (_importing.value) return
        viewModelScope.launch {
            _importing.value = true
            val outcome = runCatching {
                withContext(Dispatchers.Default) { TimetableImporter.importSample(context) }
            }.getOrElse { error ->
                TimetableImportOutcome(
                    parse = com.hezhi.assistant.timetable.TimetableParseResult(
                        emptyList(),
                        listOf("示例导入异常：${error.message ?: "未知错误"}"),
                        "",
                    ),
                    rawText = "",
                    preprocessed = false,
                    imageWidth = 0,
                    imageHeight = 0,
                    error = "示例导入失败：${error.message ?: "未知错误"}",
                )
            }
            _importing.value = false
            _importSheet.value = outcome
        }
    }

    fun dismissImportSheet() {
        _importSheet.value = null
    }

    fun confirmImport(): Boolean {
        val outcome = _importSheet.value ?: return false
        val parsed = outcome.parse.courses
        if (parsed.isEmpty()) {
            showMessage("没有可保存的课程，请先手动添加或校正")
            return false
        }
        val now = System.currentTimeMillis()
        val imported = parsed.map { course ->
            val start = course.startPeriod.coerceIn(1, 14).let { if (it == 0) 1 else it }
            Course(
                id = newId("course"),
                name = course.name,
                weekday = course.weekday.coerceIn(1, 7),
                startPeriod = start,
                endPeriod = course.endPeriod.coerceIn(start, 14),
                weeks = course.weeks,
                classroom = course.classroom,
                source = CourseSources.OCR,
                createdAt = now,
            )
        }
        val hadCurrent = _timetables.value.any { it.isCurrent }
        val table = createImportedTimetable(CourseSources.OCR, imported, null, now)
        _importSheet.value = null
        showMessage(
            if (hadCurrent) "已新建课表「${table.name}」，当前课表未切换"
            else "已新建当前课表「${table.name}」"
        )
        return true
    }

    @Deprecated("导入现在总是新建独立课表，参数不再生效")
    fun confirmImport(replaceExisting: Boolean): Boolean = confirmImport()

    /** 没有当前课表时创建一个默认课表；用于导入失败后手动添加课程的兜底。 */
    fun ensureCurrentTimetable(): String {
        _timetables.value.firstOrNull { it.isCurrent }?.let { return it.id }
        val now = System.currentTimeMillis()
        val table = Timetable(
            id = newId("timetable"),
            name = nextTimetableName(_timetables.value),
            semesterStart = inheritedSemesterStart(),
            totalWeeks = TimetableRules.DEFAULT_TOTAL_WEEKS,
            isCurrent = true,
            source = CourseSources.MANUAL,
            createdAt = now,
            updatedAt = now,
            periodSchedule = defaultPeriodSchedule(),
        )
        commitTimetables(_timetables.value + table)
        return table.id
    }

    /**
     * 保存课程。返回具体校验错误文案；null 表示成功。
     * 新建课程固定为“手动添加”来源，编辑时保留原来源。
     */
    fun saveCourse(timetableId: String, course: Course, isNew: Boolean): String? {
        val table = _timetables.value.firstOrNull { it.id == timetableId }
            ?: return "课表不存在"
        if (course.slots.isEmpty()) return "至少需要填写一个上课时间段"
        val primary = course.slots.first()
        val normalized = course.copy(
            timetableId = table.id,
            name = course.name.trim(),
            weekday = primary.weekday,
            startPeriod = primary.startPeriod,
            endPeriod = primary.endPeriod,
            additionalSlots = course.slots.drop(1),
            weeks = course.weeks.trim(),
            classroom = course.classroom.trim(),
            teacher = course.teacher.trim(),
            campus = course.campus.trim(),
        )
        val finalCourse = if (isNew) {
            normalized.copy(
                id = if (normalized.id.isBlank()) newId("course") else normalized.id,
                source = CourseSources.MANUAL,
                createdAt = System.currentTimeMillis(),
            )
        } else {
            val original = table.courses.firstOrNull { it.id == normalized.id }
                ?: return "没有找到要修改的课程"
            normalized.copy(
                source = original.source,
                createdAt = original.createdAt,
            )
        }
        TimetableRules.validateCourse(
            finalCourse,
            table.courses.filterNot { it.id == finalCourse.id },
        )?.let { return it }
        val now = System.currentTimeMillis()
        val nextCourses = if (isNew) {
            table.courses + finalCourse
        } else {
            table.courses.map { if (it.id == finalCourse.id) finalCourse else it }
        }
        commitTimetables(
            _timetables.value.map {
                if (it.id == table.id) it.copy(courses = nextCourses, updatedAt = now) else it
            }
        )
        showMessage(if (isNew) "课程已添加" else "课程已更新")
        return null
    }

    /** 保留旧调用入口；新表单使用 saveCourse。 */
    fun addCourse(
        name: String,
        weekday: Int,
        startPeriod: Int,
        endPeriod: Int,
        weeks: String,
        classroom: String,
        source: String = "manual",
        teacher: String = "",
        campus: String = "",
    ): Boolean {
        val tableId = ensureCurrentTimetable()
        val course = Course(
            id = newId("course"),
            name = name,
            weekday = weekday,
            startPeriod = startPeriod,
            endPeriod = endPeriod,
            weeks = weeks,
            classroom = classroom,
            source = source,
            teacher = teacher,
            campus = campus,
        )
        val error = saveCourse(tableId, course, isNew = true)
        if (error != null) showMessage(error)
        return error == null
    }

    /** 保留旧调用入口；新表单使用 saveCourse。 */
    fun updateCourse(course: Course): Boolean {
        val table = _timetables.value.firstOrNull { t -> t.courses.any { it.id == course.id } }
            ?: return false
        val error = saveCourse(table.id, course, isNew = false)
        if (error != null) showMessage(error)
        return error == null
    }

    fun deleteCourse(id: String) {
        val tables = _timetables.value
        val owner = tables.firstOrNull { table -> table.courses.any { it.id == id } } ?: return
        val now = System.currentTimeMillis()
        val next = tables.map {
            if (it.id == owner.id) {
                it.copy(courses = it.courses.filterNot { course -> course.id == id }, updatedAt = now)
            } else {
                it
            }
        }
        commitTimetables(next)
        showMessage("已删除课程")
    }

    /** 兼容旧批量入口；新的课程管理不再提供勾选式批量删除。 */
    fun deleteCourses(ids: Set<String>) {
        if (ids.isEmpty()) return
        var removed = 0
        val now = System.currentTimeMillis()
        val next = _timetables.value.map { table ->
            val remain = table.courses.filterNot { it.id in ids }
            removed += table.courses.size - remain.size
            if (remain.size == table.courses.size) table
            else table.copy(courses = remain, updatedAt = now)
        }
        if (removed > 0) {
            commitTimetables(next)
            showMessage("已删除 $removed 门课程")
        }
    }

    fun setCurrentTimetable(id: String) {
        val tables = _timetables.value
        if (tables.none { it.id == id }) return
        if (tables.firstOrNull { it.isCurrent }?.id == id) return
        commitTimetables(
            tables.map { table ->
                if (table.id == id) table.copy(isCurrent = true, updatedAt = System.currentTimeMillis())
                else if (table.isCurrent) table.copy(isCurrent = false)
                else table
            }
        )
        showMessage("已切换当前课表")
    }

    fun renameTimetable(id: String, name: String): String? {
        val trimmed = name.trim()
        if (trimmed.isEmpty()) return "请填写课表名称"
        val tables = _timetables.value
        val target = tables.firstOrNull { it.id == id } ?: return "课表不存在"
        if (target.name == trimmed) return null
        commitTimetables(
            tables.map {
                if (it.id == id) it.copy(name = trimmed, updatedAt = System.currentTimeMillis()) else it
            }
        )
        return null
    }

    fun deleteTimetable(id: String) {
        val tables = _timetables.value
        val target = tables.firstOrNull { it.id == id } ?: return
        val remaining = tables.filterNot { it.id == id }
        val next = if (target.isCurrent && remaining.none { it.isCurrent }) {
            val replacement = remaining.maxByOrNull { it.createdAt }
            remaining.map { it.copy(isCurrent = it.id == replacement?.id) }
        } else {
            remaining
        }
        commitTimetables(next)
        showMessage("已删除课表「${target.name}」")
    }

    private fun currentTimetableOrNull(): Timetable? =
        _timetables.value.firstOrNull { it.isCurrent }

    private fun nextTimetableName(tables: List<Timetable>): String {
        val names = tables.map { it.name }.toSet()
        if ("课程表" !in names) return "课程表"
        var suffix = 2
        while ("课程表 $suffix" in names) suffix += 1
        return "课程表 $suffix"
    }

    private fun inheritedSemesterStart(): String? {
        val current = currentTimetableOrNull()
        if (current != null) return current.semesterStart?.takeIf { it.isNotBlank() }
        return _semesterStart.value?.takeIf { it.isNotBlank() }
            ?: store.loadSetting(KEY_SEMESTER_START)?.takeIf { it.isNotBlank() }
    }

    private fun validDateOrNull(raw: String?): String? =
        raw?.trim()?.takeIf { it.isNotBlank() }?.let {
            runCatching { LocalDate.parse(it).toString() }.getOrNull()
        }

    private fun createImportedTimetable(
        source: String,
        courses: List<Course>,
        semesterStartHint: String?,
        createdAt: Long,
    ): Timetable {
        val existing = _timetables.value
        val id = newId("timetable")
        val imported = courses.map { it.copy(timetableId = id) }
        val table = Timetable(
            id = id,
            name = nextTimetableName(existing),
            semesterStart = validDateOrNull(semesterStartHint) ?: inheritedSemesterStart(),
            totalWeeks = TimetableRules.totalWeeks(imported),
            isCurrent = existing.none { it.isCurrent },
            source = source,
            createdAt = createdAt,
            updatedAt = createdAt,
            periodSchedule = defaultPeriodSchedule(),
            courses = imported,
        )
        commitTimetables(existing + table)
        return _timetables.value.first { it.id == id }
    }

    private fun normalizeTimetables(tables: List<Timetable>): List<Timetable> {
        if (tables.isEmpty()) return emptyList()
        val fallbackSchedule = tables.firstOrNull { it.isCurrent }?.periodSchedule?.takeIf { it.isNotBlank() }
            ?: tables.firstOrNull { !it.periodSchedule.isNullOrBlank() }?.periodSchedule
            ?: store.loadSetting(KEY_PERIODS)?.takeIf { it.isNotBlank() }
            ?: defaultPeriodSchedule()
        var currentFound = false
        val normalized = tables.map { table ->
            val id = table.id.ifBlank { newId("timetable") }
            val courses = table.courses.map { it.copy(timetableId = id) }
            val current = if (!currentFound && table.isCurrent) {
                currentFound = true
                true
            } else {
                false
            }
            table.copy(
                id = id,
                courses = courses,
                totalWeeks = TimetableRules.totalWeeks(courses),
                isCurrent = current,
                periodSchedule = table.periodSchedule?.takeIf { it.isNotBlank() } ?: fallbackSchedule,
            )
        }
        return if (currentFound) normalized else normalized.mapIndexed { index, table ->
            if (index == 0) table.copy(isCurrent = true) else table
        }
    }

    private fun commitTimetables(next: List<Timetable>) {
        val normalized = normalizeTimetables(next)
        store.saveTimetables(normalized)
        _timetables.value = normalized
        val current = normalized.firstOrNull { it.isCurrent }
        _courses.value = current?.courses.orEmpty()
        _semesterStart.value = current?.semesterStart
        store.saveSetting(KEY_SEMESTER_START, current?.semesterStart)
        val currentSchedule = current?.periodSchedule?.takeIf { it.isNotBlank() }
        if (currentSchedule != null) {
            if (store.loadSetting(KEY_PERIODS) != currentSchedule) {
                store.saveSetting(KEY_PERIODS, currentSchedule)
            }
            val parsed = com.hezhi.assistant.timetable.PeriodTimes.parse(currentSchedule)
            if (_periods.value != parsed) _periods.value = parsed
            _periodRule.value = com.hezhi.assistant.timetable.PeriodTimes.ruleOf(currentSchedule)
        }
        com.hezhi.assistant.widget.WidgetUpdater.requestUpdateAll(context)
        com.hezhi.assistant.notify.ClassReminders.rescheduleSoon(context)
    }

    fun setClassRemind(enabled: Boolean) {
        store.saveSetting(KEY_REMIND, if (enabled) "1" else "0")
        _classRemind.value = enabled
        com.hezhi.assistant.notify.ClassReminders.rescheduleSoon(context)
    }

    fun setRemindMinutes(minutes: Int) {
        val value = minutes.coerceIn(1, 180)
        store.saveSetting(KEY_REMIND_MINUTES, value.toString())
        _remindMinutes.value = value
        com.hezhi.assistant.notify.ClassReminders.rescheduleSoon(context)
    }

    fun setTailMinutes(minutes: Int) {
        val value = minutes.coerceIn(0, 180)
        store.saveSetting(KEY_TAIL_MINUTES, value.toString())
        _tailMinutes.value = value
        com.hezhi.assistant.notify.ClassReminders.rescheduleSoon(context)
    }

    fun setCountdownEnabled(enabled: Boolean) {
        store.saveSetting(KEY_COUNTDOWN, if (enabled) "1" else "0")
        _countdown.value = enabled
        com.hezhi.assistant.notify.ClassReminders.rescheduleSoon(context)
    }

    fun setDarkMode(enabled: Boolean) {
        store.saveSetting(SettingsKeys.DARK_MODE, if (enabled) "1" else "0")
        _darkMode.value = enabled
        HezhiAppearance.darkMode = enabled
    }

    fun setAccentStyle(style: AccentStyle) {
        store.saveSetting(SettingsKeys.ACCENT, style.name)
        _accentStyle.value = style
        HezhiAppearance.accent = style
    }

    fun setShowOverview(enabled: Boolean) {
        store.saveSetting(SettingsKeys.SHOW_OVERVIEW, if (enabled) "1" else "0")
        _showOverview.value = enabled
    }

    fun setAvatarPath(path: String) {
        val old = _avatarPath.value
        store.saveSetting(SettingsKeys.AVATAR_PATH, path)
        _avatarPath.value = path
        if (old.isNotBlank() && old != path) {
            runCatching { File(old).delete() }
        }
    }

    fun setPickupNotifyEnabled(enabled: Boolean) {
        store.saveSetting(SettingsKeys.PICKUP_NOTIFY, if (enabled) "1" else "0")
        _pickupNotify.value = enabled
        if (!enabled) {
            runCatching { com.hezhi.assistant.notify.PickupCodeNotifier.cancelAll(context) }
        }
    }

    fun testIslandNotification() {
        showMessage(com.hezhi.assistant.notify.ClassReminders.startTestNotification(context))
    }

    fun setCourseMuted(name: String, muted: Boolean) {
        val next = if (muted) _muted.value + name else _muted.value - name
        store.saveSetting(KEY_MUTED, next.joinToString("|"))
        _muted.value = next
        com.hezhi.assistant.notify.ClassReminders.rescheduleSoon(context)
    }

    fun setPeriodSchedule(
        timetableId: String?,
        rule: com.hezhi.assistant.timetable.PeriodRule,
        times: List<com.hezhi.assistant.timetable.PeriodTime>,
    ): String? {
        val error = com.hezhi.assistant.timetable.PeriodTimes.validate(times)
        if (error != null) {
            showMessage(error)
            return error
        }
        val tables = _timetables.value
        val target = if (timetableId == null) {
            tables.firstOrNull { it.isCurrent }
        } else {
            tables.firstOrNull { it.id == timetableId } ?: run {
                showMessage("课表不存在")
                return "课表不存在"
            }
        }
        val encoded = com.hezhi.assistant.timetable.PeriodTimes.encode(rule, times)
        if (target != null) {
            commitTimetables(
                tables.map {
                    if (it.id == target.id) {
                        it.copy(periodSchedule = encoded, updatedAt = System.currentTimeMillis())
                    } else {
                        it
                    }
                }
            )
        } else {
            store.saveSetting(KEY_PERIODS, encoded)
            _periods.value = times
            _periodRule.value = com.hezhi.assistant.timetable.PeriodTimes.ruleOf(encoded)
            com.hezhi.assistant.widget.WidgetUpdater.requestUpdateAll(context)
            com.hezhi.assistant.notify.ClassReminders.rescheduleSoon(context)
        }
        showMessage("上课时间已更新")
        return null
    }

    private fun defaultPeriodSchedule(): String =
        com.hezhi.assistant.timetable.PeriodTimes.encode(
            com.hezhi.assistant.timetable.PeriodTimes.defaultRule(),
            com.hezhi.assistant.timetable.PeriodTimes.defaults(),
        )

    fun setCalendarMonthView(expanded: Boolean) {
        store.saveSetting(KEY_CALENDAR_MONTH, if (expanded) "1" else "0")
        _monthView.value = expanded
    }

    fun setShowLunar(enabled: Boolean) {
        store.saveSetting(KEY_SHOW_LUNAR, if (enabled) "1" else "0")
        _showLunar.value = enabled
    }

    fun setDayView(enabled: Boolean) {
        store.saveSetting(KEY_DAY_VIEW, if (enabled) "1" else "0")
        _dayView.value = enabled
    }

    fun setGuideStep(step: Int) {
        val value = step.coerceIn(0, ONBOARDING_STEP_COUNT - 1)
        store.saveSetting(KEY_GUIDE_STEP, value.toString())
        _guideStep.value = value
    }

    fun acceptLegalAgreement() {
        store.saveSetting(KEY_LEGAL_ACCEPTED, LegalDocuments.versionHash)
        _legalAccepted.value = true
    }

    fun finishGuide() {
        store.saveSetting(KEY_GUIDE_DONE, "1")
        _guideDone.value = true
    }

    fun setLowDeviceMode(enabled: Boolean) {
        store.saveSetting(KEY_LOW_DEVICE, if (enabled) "1" else "0")
        _lowDeviceMode.value = enabled
    }

    fun setSemesterStart(date: LocalDate?) {
        val iso = date?.toString()
        if (iso != null && runCatching { LocalDate.parse(iso) }.isFailure) {
            showMessage("开学日期格式不正确")
            return
        }
        val current = currentTimetableOrNull()
        if (current == null) {
            // 还没有课表时先作为下次建表的默认日期；不会因此创建一个空课表。
            store.saveSetting(KEY_SEMESTER_START, iso)
            _semesterStart.value = iso
            com.hezhi.assistant.widget.WidgetUpdater.requestUpdateAll(context)
            showMessage(if (iso == null) "已清除开学日期" else "开学日期已设为 $iso")
            return
        }
        val now = System.currentTimeMillis()
        commitTimetables(
            _timetables.value.map {
                if (it.id == current.id) it.copy(semesterStart = iso, updatedAt = now) else it
            }
        )
        showMessage(if (iso == null) "已清除开学日期" else "开学日期已设为 $iso")
    }

    fun setTimetableDisplay(showWeekend: Boolean, showEvening: Boolean) {
        store.saveSetting(KEY_SHOW_WEEKEND, if (showWeekend) "1" else "0")
        store.saveSetting(KEY_SHOW_EVENING, if (showEvening) "1" else "0")
        _showWeekend.value = showWeekend
        _showEvening.value = showEvening
    }

    fun refreshAcademicStatus() {
        _academicStatus.value = AcademicSessionStore.status(context)
    }

    fun clearAcademicDirectSyncState() {
        _academicDirectSync.value = AcademicDirectSyncState()
    }

    /**
     * 直接登录学校 WebVPN/统一身份认证并读取学生课表。
     * 学号、密码和会话 Cookie 使用 Android Keystore 加密保存。
     * 填写新密码时会重新登录验证；不填时优先复用会话，会话失效后用已保存密码登录。
     */
    fun syncAcademicDirect(
        account: String,
        password: String,
        year: Int,
        termNo: Int,
    ) {
        if (_academicDirectSync.value.running) return
        val cleanAccount = account.trim()
        if (cleanAccount.isBlank()) {
            _academicDirectSync.value = AcademicDirectSyncState(
                success = false,
                message = "请输入学号",
            )
            return
        }
        if (
            password.isBlank() &&
            !academicDirectStore.hasSession() &&
            academicDirectStore.password().isBlank()
        ) {
            _academicDirectSync.value = AcademicDirectSyncState(
                success = false,
                message = "请输入统一身份认证密码",
            )
            return
        }
        viewModelScope.launch {
            _academicDirectSync.value = AcademicDirectSyncState(
                running = true,
                message = "正在登录学校系统并读取课表…",
            )
            try {
                val result = withContext(Dispatchers.IO) {
                    academicDirectClient.sync(cleanAccount, password, year, termNo.coerceIn(1, 3))
                }
                when (result) {
                    is AcademicDirectResult.Success -> {
                        val payload = JSONObject().apply {
                            put("ok", true)
                            put("data", result.report.toJson())
                        }
                        val created = applyAcademicSchedule(payload, CourseSources.ACADEMIC)
                        if (created != null) {
                            _academicDirectSync.value = AcademicDirectSyncState(
                                success = true,
                                message = buildString {
                                    append("已读取 ${result.report.courses.size} 门课程，")
                                    append("新建课表「${created.name}」")
                                    append(if (created.isCurrent) "，已设为当前" else "，当前课表未切换")
                                },
                            )
                        } else {
                            _academicDirectSync.value = AcademicDirectSyncState(
                                success = false,
                                message = "课表读取成功，但未保存课程，请重试或改用网页登录获取课表",
                            )
                        }
                    }
                    is AcademicDirectResult.Failure -> {
                        _academicDirectSync.value = AcademicDirectSyncState(
                            success = false,
                            message = result.message,
                        )
                    }
                }
            } catch (e: Exception) {
                _academicDirectSync.value = AcademicDirectSyncState(
                    success = false,
                    message = "直连教务失败：${e.message ?: "未知错误"}；可改用网页登录获取课表",
                )
            } finally {
                _academicDirectAccount.value = academicDirectStore.account()
                refreshAcademicStatus()
            }
        }
    }

    /**
     * 应用一次教务课表同步结果，每次都新建独立课表，绝不修改已有课表。
     * 返回是否创建了课表（兼容旧调用）。
     */
    fun applyAcademicSchedule(result: JSONObject): Boolean =
        applyAcademicSchedule(result, CourseSources.ACADEMIC) != null

    /**
     * 应用一次教务课表同步结果，每次都新建独立课表。
     * 返回新建的课表；失败返回 null。
     */
    fun applyAcademicSchedule(result: JSONObject, source: String): Timetable? {
        val data = result.optJSONObject("data") ?: run {
            showMessage("教务返回数据缺失")
            return null
        }
        val report = ScheduleReport.fromJson(data)
        if (report.courses.isEmpty()) {
            showMessage("该学期没有可同步的课程，本地课表未改动")
            return null
        }
        val synced = report.courses.map { item ->
            val start = item.startPeriod.coerceIn(1, 14)
            Course(
                id = newId("course"),
                name = item.name.trim(),
                weekday = item.weekday.coerceIn(1, 7),
                startPeriod = start,
                endPeriod = item.endPeriod.coerceIn(start, 14),
                weeks = AcademicParsers.weeksLabel(item.weeks).ifBlank { item.weeksRaw },
                classroom = item.classroom.trim(),
                source = source,
                teacher = item.teacher.trim(),
                campus = item.campus.trim(),
            )
        }
        val hadCurrent = _timetables.value.any { it.isCurrent }
        val now = System.currentTimeMillis()
        val table = createImportedTimetable(source, synced, report.termStart, now)
        val term = AcademicTerm(report.year, report.term)
        AcademicSessionStore.saveLastSync(context, term, synced.size)
        validDateOrNull(report.termStart)?.let { AcademicSessionStore.saveTermStart(context, it) }
        refreshAcademicStatus()
        showMessage(
            if (hadCurrent) "已读取 ${synced.size} 门课程，新建课表「${table.name}」；当前课表未切换"
            else "已读取 ${synced.size} 门课程，新建当前课表「${table.name}」"
        )
        return table
    }

    fun logoutAcademic() {
        AcademicSessionStore.clearCookies(context)
        academicDirectClient.clearSession()
        academicDirectStore.clearPassword()
        _academicDirectAccount.value = academicDirectStore.account()
        _academicDirectSync.value = AcademicDirectSyncState()
        refreshAcademicStatus()
        showMessage("已清除教务登录会话")
    }

    // ------------------------------------------------------------------ 学习通

    private fun restoreSession() {
        when (SessionStore.mode()) {
            SessionStore.MODE_DEMO -> {
                val tasks = store.loadDemoTodos().ifEmpty {
                    val seed = DemoLearning.seed()
                    store.saveDemoTodos(seed)
                    seed
                }
                _learningTasks.value = tasks
                _session.value = SessionUi(
                    mode = SessionStore.MODE_DEMO,
                    profile = LearningProfile("本地演示", "合肥职业技术学院"),
                )
            }
            SessionStore.MODE_REAL -> {
                if (SessionStore.hasCookies()) {
                    _session.value = SessionUi(SessionStore.MODE_REAL, SessionStore.profile())
                    refreshTodos()
                } else {
                    SessionStore.setMode(SessionStore.MODE_NONE)
                    _session.value = SessionUi()
                }
            }
            else -> _session.value = SessionUi()
        }
    }

    fun login(phone: String, password: String) {
        if (_learningBusy.value) return
        viewModelScope.launch {
            _learningBusy.value = true
            _learningError.value = null
            _learningWarnings.value = emptyList()
            _learningMessage.value = null
            try {
                val result = withContext(Dispatchers.IO) { auth.login(phone.trim(), password) }
                if (!result.ok) {
                    _learningError.value = result.message
                    DiagLog.record("学习通", "登录失败：${result.message}")
                    return@launch
                }
                val profile = withContext(Dispatchers.IO) { auth.fetchProfile() }
                SessionStore.setMode(SessionStore.MODE_REAL)
                SessionStore.saveProfile(profile)
                _session.value = SessionUi(SessionStore.MODE_REAL, profile)
                val fetched = withContext(Dispatchers.IO) { auth.fetchTodos() }
                _learningTasks.value = filterReadNotices(fetched.tasks)
                _learningWarnings.value = fetched.warnings
                _learningMessage.value = "登录成功，已同步 ${_learningTasks.value.size} 项待办"
                rememberLearningSnapshot()
            } catch (e: Exception) {
                _learningError.value = "登录或同步失败：${e.message ?: "未知错误"}"
                DiagLog.record("学习通", _learningError.value.orEmpty())
            } finally {
                _learningBusy.value = false
            }
        }
    }

    fun startDemo() {
        if (_learningBusy.value) return
        val tasks = store.loadDemoTodos().ifEmpty {
            val seed = DemoLearning.seed()
            store.saveDemoTodos(seed)
            seed
        }
        SessionStore.setMode(SessionStore.MODE_DEMO)
        _session.value = SessionUi(
            mode = SessionStore.MODE_DEMO,
            profile = LearningProfile("本地演示", "合肥职业技术学院"),
        )
        _learningTasks.value = tasks
        _learningError.value = null
        _learningWarnings.value = emptyList()
        _learningMessage.value = "已进入本地演示模式（非真实学习通数据）"
        LearningNotificationScheduler.cancel(context)
    }

    fun refreshTodos() {
        if (_learningBusy.value) return
        when (_session.value.mode) {
            SessionStore.MODE_DEMO -> {
                _learningTasks.value = store.loadDemoTodos()
            }
            SessionStore.MODE_REAL -> {
                if (!SessionStore.hasCookies()) {
                    _learningError.value = "登录态已失效，请重新登录"
                    return
                }
                viewModelScope.launch {
                    _learningBusy.value = true
                    _learningError.value = null
                    _learningMessage.value = null
                    try {
                        val profile = _session.value.profile ?: withContext(Dispatchers.IO) { auth.fetchProfile() }
                        if (_session.value.profile == null) {
                            SessionStore.saveProfile(profile)
                            _session.value = _session.value.copy(profile = profile)
                        }
                        val fetched = withContext(Dispatchers.IO) { auth.fetchTodos() }
                        _learningTasks.value = filterReadNotices(fetched.tasks)
                        _learningWarnings.value = fetched.warnings
                        _learningMessage.value = "已刷新，共 ${_learningTasks.value.size} 项待办"
                        rememberLearningSnapshot()
                    } catch (e: Exception) {
                        _learningError.value = "刷新失败：${e.message ?: "未知错误"}"
                        DiagLog.record("学习通", _learningError.value.orEmpty())
                    } finally {
                        _learningBusy.value = false
                    }
                }
            }
            else -> _learningError.value = "请先登录学习通"
        }
    }

    fun onWebLoginReturned() {
        if (!SessionStore.hasCookies()) {
            showMessage("没有获取到学习通登录态，请重试")
            return
        }
        if (_learningBusy.value) return
        viewModelScope.launch {
            _learningBusy.value = true
            _learningError.value = null
            _learningWarnings.value = emptyList()
            _learningMessage.value = null
            try {
                val profile = withContext(Dispatchers.IO) { auth.fetchProfile() }
                SessionStore.setMode(SessionStore.MODE_REAL)
                SessionStore.saveProfile(profile)
                _session.value = SessionUi(SessionStore.MODE_REAL, profile)
                val fetched = withContext(Dispatchers.IO) { auth.fetchTodos() }
                _learningTasks.value = filterReadNotices(fetched.tasks)
                _learningWarnings.value = fetched.warnings
                _learningMessage.value = "网页登录成功，已同步 ${_learningTasks.value.size} 项待办"
                rememberLearningSnapshot()
            } catch (e: Exception) {
                _learningError.value = "网页登录后的同步失败：${e.message ?: "未知错误"}"
            } finally {
                _learningBusy.value = false
            }
        }
    }

    fun logoutLearning() {
        SessionStore.clearCookies()
        SessionStore.clearProfile()
        SessionStore.setMode(SessionStore.MODE_NONE)
        _session.value = SessionUi()
        _learningTasks.value = emptyList()
        _learningBusy.value = false
        _learningError.value = null
        _learningWarnings.value = emptyList()
        _learningMessage.value = null
        store.saveSetting(LearningNotificationPrefs.KEY_READ_NOTICES, null)
        LearningNotificationPrefs.clearSeen(store)
        LearningNotificationScheduler.cancel(context)
        LearningNotifications.cancel(context)
    }

    /**
     * 通知型待办只有标题/正文，没有可靠的“完成”服务端状态。用户打开并返回后，
     * 本地记为已查看并从待办里隐藏；作业/考试仍以服务端状态为准。
     */
    fun markNoticeTaskRead(taskId: String) {
        if (!taskId.startsWith("notice-")) return
        val ids = LinkedHashSet(readNoticeTaskIds())
        if (!ids.add(taskId)) return
        while (ids.size > 300) ids.remove(ids.first())
        store.saveSetting(LearningNotificationPrefs.KEY_READ_NOTICES, ids.joinToString(","))
        DiagLog.record("学习通", "本地标记通知已读 id=$taskId")
        _learningTasks.value = filterLocalReadNotices(
            _learningTasks.value,
            readNoticeTaskIds(),
        )
    }

    private fun readNoticeTaskIds(): Set<String> =
        LearningNotificationPrefs.readNoticeIds(store)

    private fun rememberLearningSnapshot() {
        LearningNotificationPrefs.saveSeen(store, _learningTasks.value)
        viewModelScope.launch(Dispatchers.IO) {
            runCatching { LearningNotificationScheduler.ensure(context) }
        }
    }

    fun setLearningNotify(enabled: Boolean) {
        store.saveSetting(LearningNotificationPrefs.KEY_ENABLED, if (enabled) "1" else "0")
        _learningNotify.value = enabled
        if (enabled) {
            if (_learningTasks.value.isNotEmpty()) {
                LearningNotificationPrefs.saveSeen(store, _learningTasks.value)
            }
            viewModelScope.launch(Dispatchers.IO) {
                runCatching { LearningNotificationScheduler.ensure(context) }
            }
            showMessage("已开启学习通新待办通知，约每 30 分钟检查一次")
        } else {
            LearningNotificationPrefs.clearSeen(store)
            LearningNotifications.cancel(context)
            viewModelScope.launch(Dispatchers.IO) {
                runCatching { LearningNotificationScheduler.cancel(context) }
            }
            showMessage("已关闭学习通新待办通知")
        }
    }

    private fun filterReadNotices(tasks: List<TodoTask>): List<TodoTask> =
        filterLocalReadNotices(tasks, readNoticeTaskIds())

    fun completeDemoTask(id: String) {
        if (_session.value.mode != SessionStore.MODE_DEMO) return
        val next = _learningTasks.value.map {
            if (it.id == id) {
                it.copy(status = "已完成", completed = true)
            } else it
        }
        store.saveDemoTodos(next)
        _learningTasks.value = next
        showMessage("演示任务已标记为已完成（本地模拟服务端状态）")
    }

    fun clearCurrentMessage() {
        _message.value = null
    }

    // ------------------------------------------------------------------ 自检

    fun runSelfTest() {
        if (_selfTestBusy.value) return
        viewModelScope.launch {
            _selfTestBusy.value = true
            _selfTestError.value = null
            try {
                val report = withContext(Dispatchers.IO) { SelfTestRunner.run(context) }
                _selfTestReport.value = report
            } catch (e: Exception) {
                _selfTestError.value = "自检异常：${e.message ?: e.javaClass.simpleName}"
            } finally {
                _selfTestBusy.value = false
            }
        }
    }

    // ------------------------------------------------------------------ 一键诊断

    fun runDiagnostics() {
        if (_diagBusy.value) return
        viewModelScope.launch {
            _diagBusy.value = true
            _diagError.value = null
            try {
                val report = withContext(Dispatchers.IO) { AppDiagnostics.run(context) }
                _diagReport.value = report
            } catch (e: Exception) {
                _diagError.value = "诊断异常：${e.message ?: e.javaClass.simpleName}"
                DiagLog.record("一键诊断", _diagError.value.orEmpty())
            } finally {
                _diagBusy.value = false
            }
        }
    }
}
