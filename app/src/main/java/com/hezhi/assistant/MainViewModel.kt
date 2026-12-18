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
import com.hezhi.assistant.data.LearningProfile
import com.hezhi.assistant.data.LocalStore
import com.hezhi.assistant.data.TodoTask
import com.hezhi.assistant.data.newId
import com.hezhi.assistant.diagnostics.AppDiagnostics
import com.hezhi.assistant.diagnostics.DiagLog
import com.hezhi.assistant.diagnostics.DiagnosticReport
import com.hezhi.assistant.learning.ChaoxingApi
import com.hezhi.assistant.learning.DemoLearning
import com.hezhi.assistant.learning.SessionStore
import com.hezhi.assistant.learning.filterLocalReadNotices
import com.hezhi.assistant.selftest.SelfTestReport
import com.hezhi.assistant.selftest.SelfTestRunner
import com.hezhi.assistant.timetable.TimetableImportOutcome
import com.hezhi.assistant.timetable.TimetableImporter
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
        const val KEY_LEARNING_READ_NOTICES = "learning_read_notice_tasks"
        const val KEY_LOW_DEVICE = "low_device_mode"
        const val KEY_REMIND = "class_remind_enabled"
        const val KEY_REMIND_MINUTES = "class_remind_minutes"
        const val KEY_COUNTDOWN = "class_countdown_enabled"
        const val KEY_MUTED = "class_remind_muted"
        const val KEY_PERIODS = "period_times_json"
        const val KEY_CALENDAR_MONTH = "calendar_month_view"
        const val KEY_SHOW_LUNAR = "calendar_show_lunar"
        const val KEY_DAY_VIEW = "timetable_day_view"
        const val KEY_GUIDE_DONE = "onboarding_done"
        const val KEY_GUIDE_STEP = "onboarding_step"
        const val KEY_LEGAL_ACCEPTED = "legal_accepted_version"
    }

    private val context = app.applicationContext
    private val store = LocalStore(File(app.filesDir, "store"))
    private val auth = ChaoxingApi(app)
    private val academicDirectStore = AcademicDirectStore(app)
    private val academicDirectClient = AcademicDirectClient(academicDirectStore)

    private val _courses = MutableStateFlow(store.loadCourses())
    val courses: StateFlow<List<Course>> = _courses.asStateFlow()

    private val _importing = MutableStateFlow(false)
    val importing: StateFlow<Boolean> = _importing.asStateFlow()

    private val _importSheet = MutableStateFlow<TimetableImportOutcome?>(null)
    val importSheet: StateFlow<TimetableImportOutcome?> = _importSheet.asStateFlow()

    private val _semesterStart = MutableStateFlow(store.loadSetting(KEY_SEMESTER_START))
    val semesterStart: StateFlow<String?> = _semesterStart.asStateFlow()

    private val _showWeekend = MutableStateFlow(store.loadSetting(KEY_SHOW_WEEKEND) == "1")
    val showWeekend: StateFlow<Boolean> = _showWeekend.asStateFlow()

    private val _showEvening = MutableStateFlow(store.loadSetting(KEY_SHOW_EVENING) != "0")
    val showEvening: StateFlow<Boolean> = _showEvening.asStateFlow()

    private val _lowDeviceMode = MutableStateFlow(store.loadSetting(KEY_LOW_DEVICE) == "1")
    val lowDeviceMode: StateFlow<Boolean> = _lowDeviceMode.asStateFlow()

    private val _classRemind = MutableStateFlow(store.loadSetting(KEY_REMIND) == "1")
    val classRemindEnabled: StateFlow<Boolean> = _classRemind.asStateFlow()
    private val _remindMinutes = MutableStateFlow(store.loadSetting(KEY_REMIND_MINUTES)?.toIntOrNull() ?: 15)
    val classRemindMinutes: StateFlow<Int> = _remindMinutes.asStateFlow()
    private val _countdown = MutableStateFlow(store.loadSetting(KEY_COUNTDOWN) == "1")
    val countdownEnabled: StateFlow<Boolean> = _countdown.asStateFlow()
    private val _muted = MutableStateFlow(store.loadSetting(KEY_MUTED).orEmpty().split('|').filter { it.isNotBlank() }.toSet())
    val mutedCourses: StateFlow<Set<String>> = _muted.asStateFlow()
    private val initialPeriodRaw = store.loadSetting(KEY_PERIODS)
    init {
        com.hezhi.assistant.timetable.PeriodTimes.migrateLegacyDefault(initialPeriodRaw)?.let { migrated ->
            store.saveSetting(KEY_PERIODS, migrated)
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

    private val _message = MutableStateFlow<String?>(null)
    val message: StateFlow<String?> = _message.asStateFlow()
    private var messageJob: Job? = null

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

    fun confirmImport(replaceExisting: Boolean): Boolean {
        val outcome = _importSheet.value ?: return false
        val parsed = outcome.parse.courses
        if (parsed.isEmpty()) {
            showMessage("没有可保存的课程，请先手动添加或校正")
            return false
        }
        val now = System.currentTimeMillis()
        val imported = parsed.map { course ->
            Course(
                id = newId("course"),
                name = course.name,
                weekday = course.weekday.coerceIn(1, 7),
                startPeriod = course.startPeriod.coerceIn(1, 14).let { if (it == 0) 1 else it },
                endPeriod = course.endPeriod.coerceIn(1, 14),
                weeks = course.weeks,
                classroom = course.classroom,
                source = "ocr",
                createdAt = now,
            ).let { if (it.endPeriod < it.startPeriod) it.copy(endPeriod = it.startPeriod) else it }
        }
        val next = if (replaceExisting) imported else _courses.value + imported
        store.saveCourses(next)
        _courses.value = next
        _importSheet.value = null
        com.hezhi.assistant.widget.WidgetUpdater.requestUpdateAll(context)
        showMessage(
            if (replaceExisting) "已保存 ${imported.size} 门课程（替换）"
            else "已追加 ${imported.size} 门课程"
        )
        return true
    }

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
        if (name.isBlank()) {
            showMessage("请填写课程名称")
            return false
        }
        if (weekday !in 1..7 || startPeriod !in 1..14 || endPeriod !in 1..14 || endPeriod < startPeriod) {
            showMessage("星期或节次范围不正确")
            return false
        }
        val course = Course(
            id = newId("course"),
            name = name.trim(),
            weekday = weekday,
            startPeriod = startPeriod,
            endPeriod = endPeriod,
            weeks = weeks.trim(),
            classroom = classroom.trim(),
            source = source,
            teacher = teacher.trim(),
            campus = campus.trim(),
        )
        val next = _courses.value + course
        store.saveCourses(next)
        _courses.value = next
        com.hezhi.assistant.widget.WidgetUpdater.requestUpdateAll(context)
        return true
    }

    fun updateCourse(course: Course): Boolean {
        if (course.name.isBlank()) {
            showMessage("请填写课程名称")
            return false
        }
        val next = _courses.value.map { if (it.id == course.id) course else it }
        store.saveCourses(next)
        _courses.value = next
        com.hezhi.assistant.widget.WidgetUpdater.requestUpdateAll(context)
        return true
    }

    fun deleteCourse(id: String) {
        val next = _courses.value.filterNot { it.id == id }
        store.saveCourses(next)
        _courses.value = next
        com.hezhi.assistant.widget.WidgetUpdater.requestUpdateAll(context)
        showMessage("已删除课程")
    }

    /** 批量删除。教务同步、图片导入、手动添加都按 id 删除，登录态不动。 */
    fun deleteCourses(ids: Set<String>) {
        if (ids.isEmpty()) return
        val next = _courses.value.filterNot { it.id in ids }
        store.saveCourses(next)
        _courses.value = next
        com.hezhi.assistant.widget.WidgetUpdater.requestUpdateAll(context)
        showMessage("已删除 ${ids.size} 门课程")
        com.hezhi.assistant.notify.ClassReminders.rescheduleSoon(context)
    }

    fun setClassRemind(enabled: Boolean) {
        store.saveSetting(KEY_REMIND, if (enabled) "1" else "0")
        _classRemind.value = enabled
        com.hezhi.assistant.notify.ClassReminders.rescheduleSoon(context)
    }

    fun setRemindMinutes(minutes: Int) {
        val value = minutes.coerceIn(5, 60)
        store.saveSetting(KEY_REMIND_MINUTES, value.toString())
        _remindMinutes.value = value
        com.hezhi.assistant.notify.ClassReminders.rescheduleSoon(context)
    }

    fun setCountdownEnabled(enabled: Boolean) {
        store.saveSetting(KEY_COUNTDOWN, if (enabled) "1" else "0")
        _countdown.value = enabled
        com.hezhi.assistant.notify.ClassReminders.rescheduleSoon(context)
    }

    fun setCourseMuted(name: String, muted: Boolean) {
        val next = if (muted) _muted.value + name else _muted.value - name
        store.saveSetting(KEY_MUTED, next.joinToString("|"))
        _muted.value = next
        com.hezhi.assistant.notify.ClassReminders.rescheduleSoon(context)
    }

    fun periodRule(): com.hezhi.assistant.timetable.PeriodRule =
        com.hezhi.assistant.timetable.PeriodTimes.ruleOf(store.loadSetting(KEY_PERIODS))

    fun setPeriodSchedule(
        rule: com.hezhi.assistant.timetable.PeriodRule,
        times: List<com.hezhi.assistant.timetable.PeriodTime>,
    ): String? {
        val error = com.hezhi.assistant.timetable.PeriodTimes.validate(times)
        if (error != null) {
            showMessage(error)
            return error
        }
        store.saveSetting(KEY_PERIODS, com.hezhi.assistant.timetable.PeriodTimes.encode(rule, times))
        _periods.value = times
        com.hezhi.assistant.widget.WidgetUpdater.requestUpdateAll(context)
        com.hezhi.assistant.notify.ClassReminders.rescheduleSoon(context)
        showMessage("上课时间已更新")
        return null
    }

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
        store.saveSetting(KEY_SEMESTER_START, iso)
        _semesterStart.value = iso
        com.hezhi.assistant.widget.WidgetUpdater.requestUpdateAll(context)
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
                        val applied = applyAcademicSchedule(payload)
                        if (applied) {
                            _academicDirectSync.value = AcademicDirectSyncState(
                                success = true,
                                message = "已读取 ${result.report.courses.size} 门课程",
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
     * 应用一次教务课表同步结果。只替换 source = zf 的课程，图片导入/手动添加的课程保留。
     * 返回是否真正写入了课程。
     */
    fun applyAcademicSchedule(result: JSONObject): Boolean {
        val data = result.optJSONObject("data") ?: run {
            showMessage("教务返回数据缺失")
            return false
        }
        val report = ScheduleReport.fromJson(data)
        if (report.courses.isEmpty()) {
            showMessage("该学期没有可同步的课程，本地课表未改动")
            return false
        }
        val synced = report.courses.map { item ->
            Course(
                id = newId("course"),
                name = item.name.trim(),
                weekday = item.weekday.coerceIn(1, 7),
                startPeriod = item.startPeriod.coerceIn(1, 14),
                endPeriod = item.endPeriod.coerceIn(item.startPeriod.coerceIn(1, 14), 14),
                weeks = AcademicParsers.weeksLabel(item.weeks).ifBlank { item.weeksRaw },
                classroom = item.classroom.trim(),
                source = "zf",
                teacher = item.teacher.trim(),
                campus = item.campus.trim(),
            )
        }
        val kept = _courses.value.filter { it.source != "zf" }
        val next = kept + synced
        store.saveCourses(next)
        _courses.value = next
        com.hezhi.assistant.widget.WidgetUpdater.requestUpdateAll(context)
        val term = AcademicTerm(report.year, report.term)
        AcademicSessionStore.saveLastSync(context, term, synced.size)
        if (report.termStart.isNotBlank()) {
            val parsed = runCatching { LocalDate.parse(report.termStart) }.getOrNull()
            if (parsed != null) {
                store.saveSetting(KEY_SEMESTER_START, parsed.toString())
                _semesterStart.value = parsed.toString()
                AcademicSessionStore.saveTermStart(context, parsed.toString())
            }
        }
        refreshAcademicStatus()
        val keptText = if (kept.isNotEmpty()) "，保留本地 ${kept.size} 门" else ""
        val dateText = if (
            report.termStart.isBlank() && _semesterStart.value.isNullOrBlank()
        ) {
            "；开学日期未获取，可手动设置"
        } else {
            ""
        }
        showMessage("已同步 ${synced.size} 门教务课程$keptText$dateText")
        return true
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
        store.saveSetting(KEY_LEARNING_READ_NOTICES, null)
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
        store.saveSetting(KEY_LEARNING_READ_NOTICES, ids.joinToString(","))
        DiagLog.record("学习通", "本地标记通知已读 id=$taskId")
        _learningTasks.value = filterLocalReadNotices(
            _learningTasks.value,
            readNoticeTaskIds(),
        )
    }

    private fun readNoticeTaskIds(): Set<String> =
        store.loadSetting(KEY_LEARNING_READ_NOTICES).orEmpty()
            .split(',')
            .asSequence()
            .map { it.trim() }
            .filter { it.isNotBlank() }
            .toSet()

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
