package com.hezhi.assistant.notify

import android.Manifest
import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.hezhi.assistant.MainActivity
import com.hezhi.assistant.R
import com.hezhi.assistant.data.Course
import com.hezhi.assistant.data.LocalStore
import com.hezhi.assistant.timetable.CourseOccurrence
import com.hezhi.assistant.timetable.CourseSchedule
import com.hezhi.assistant.timetable.CourseTimeState
import com.hezhi.assistant.timetable.PeriodRule
import com.hezhi.assistant.timetable.PeriodTimes
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.io.File
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter

/**
 * 课前提醒与通知栏常驻倒计时。课前判定与今日课程卡片共用 CourseSchedule.state。
 */
object ClassReminders {
    const val CHANNEL_REMIND = "class_reminders"
    const val CHANNEL_COUNTDOWN = "class_ongoing_countdown"
    const val ACTION_REMIND = "com.hezhi.assistant.CLASS_REMIND_TICK"
    const val ACTION_COUNTDOWN = "com.hezhi.assistant.CLASS_COUNTDOWN_TICK"
    const val ACTION_COUNTDOWN_BOUNDARY = "com.hezhi.assistant.CLASS_COUNTDOWN_BOUNDARY"
    const val ACTION_TEST_END = "com.hezhi.assistant.CLASS_TEST_END"

    private const val KEY_NOTIFIED = "class_remind_notified"
    private const val RC_REMIND = 8401
    private const val RC_COUNTDOWN = 8402
    private const val RC_COUNTDOWN_BOUNDARY = 8404
    private const val RC_TEST_END = 8403
    private const val ID_REMIND = 8411
    private const val ID_COUNTDOWN = 8412
    private const val ID_TEST = 8413
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val mutex = Mutex()
    private val hm = DateTimeFormatter.ofPattern("HH:mm")

    fun rescheduleSoon(context: Context) {
        val app = context.applicationContext
        scope.launch { runCatching { reschedule(app) } }
    }

    suspend fun reschedule(context: Context) = mutex.withLock {
        val store = LocalStore(File(context.filesDir, "store"))
        val table = store.loadTimetables().firstOrNull { it.isCurrent }
        val courses = table?.courses.orEmpty()
        val start = table?.semesterStart?.let { runCatching { LocalDate.parse(it) }.getOrNull() }
        val periods = PeriodTimes.parse(store.loadSetting("period_times_json"))
        val rule = PeriodTimes.ruleOf(store.loadSetting("period_times_json"))
        val remind = store.loadSetting("class_remind_enabled") == "1"
        val minutes = store.loadSetting("class_remind_minutes")?.toIntOrNull()?.coerceIn(1, 180) ?: 15
        val tailMinutes = store.loadSetting("class_countdown_tail_minutes")?.toIntOrNull()?.coerceIn(0, 180) ?: 15
        val countdown = store.loadSetting("class_countdown_enabled") == "1"
        val muted = store.loadSetting("class_remind_muted").orEmpty().split('|').filter { it.isNotBlank() }.toSet()
        scheduleNext(context, store, courses, start, periods, remind, minutes, muted)
        updateCountdown(context, courses, start, periods, rule, countdown, minutes, tailMinutes)
    }

    private fun reminderKey(course: Course, date: LocalDate, start: LocalTime) =
        "${course.id}@$date@${start.format(hm)}"

    private fun loadNotified(store: LocalStore): MutableSet<String> =
        store.loadSetting(KEY_NOTIFIED).orEmpty().split('|').filter { it.isNotBlank() }.toMutableSet()

    private fun saveNotified(store: LocalStore, set: Set<String>) {
        store.saveSetting(KEY_NOTIFIED, set.joinToString("|"))
    }

    private fun scheduleNext(
        context: Context,
        store: LocalStore,
        courses: List<Course>,
        termStart: LocalDate?,
        periods: List<com.hezhi.assistant.timetable.PeriodTime>,
        enabled: Boolean,
        lead: Int,
        muted: Set<String>,
    ) {
        val am = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
        am.cancel(pending(context, ACTION_REMIND, RC_REMIND))
        if (!enabled) return
        val now = LocalDateTime.now()
        val today = now.toLocalDate()
        val notified = loadNotified(store).filterTo(mutableSetOf()) { key ->
            val date = key.split('@').getOrNull(1)?.let { runCatching { LocalDate.parse(it) }.getOrNull() }
            date != null && !date.isBefore(today)
        }
        var hit: Triple<CourseOccurrence, LocalDateTime, LocalTime>? = null
        for (offset in 0L..7L) {
            val day = today.plusDays(offset)
            CourseSchedule.occurrencesOn(courses, day, termStart, periods)
                .filter { it.course.name !in muted }
                .forEach { occurrence ->
                    if (hit != null) return@forEach
                    val key = reminderKey(occurrence.course, day, occurrence.start)
                    if (key in notified) return@forEach
                    val startAt = LocalDateTime.of(day, occurrence.start)
                    // 已经开始或已经结束的课不再补发。
                    if (!startAt.isAfter(now)) return@forEach
                    val trigger = startAt.minusMinutes(lead.toLong())
                    val at = if (trigger.isAfter(now.plusSeconds(5))) trigger else now.plusSeconds(1)
                    if (at.isBefore(startAt)) {
                        hit = Triple(occurrence, at, occurrence.end)
                    }
                }
            if (hit != null) break
        }
        val next = hit ?: run { saveNotified(store, notified); return }
        saveNotified(store, notified)
        val occurrence = next.first
        val course = occurrence.course
        val intent = Intent(context, ClassReminderReceiver::class.java).apply {
            action = ACTION_REMIND
            putExtra("id", course.id)
            putExtra("name", course.name)
            putExtra("place", course.classroom)
            putExtra("teacher", course.teacher)
            putExtra("time", occurrence.periodText)
            putExtra("start", occurrence.start.format(hm))
            putExtra("end", occurrence.end.format(hm))
            putExtra("date", occurrence.date.toString())
            putExtra("key", reminderKey(course, occurrence.date, occurrence.start))
            putExtra("lead", lead)
        }
        setExact(am, next.second.atZone(ZoneId.systemDefault()).toInstant().toEpochMilli(), PendingIntent.getBroadcast(context, RC_REMIND, intent, flags()))
    }

    private fun updateCountdown(
        context: Context,
        courses: List<Course>,
        termStart: LocalDate?,
        periods: List<com.hezhi.assistant.timetable.PeriodTime>,
        rule: PeriodRule,
        enabled: Boolean,
        leadMinutes: Int,
        tailMinutes: Int,
    ) {
        val nm = NotificationManagerCompat.from(context)
        val am = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager
        val tick = pending(context, ACTION_COUNTDOWN, RC_COUNTDOWN)
        val boundaryTick = pending(context, ACTION_COUNTDOWN_BOUNDARY, RC_COUNTDOWN_BOUNDARY)
        am?.cancel(tick)
        am?.cancel(boundaryTick)
        if (!enabled) {
            nm.cancel(ID_COUNTDOWN)
            return
        }
        if (!canNotify(context)) return
        ensureChannels(context)
        val now = LocalDateTime.now()
        val occurrences = (0L..7L).flatMap { offset ->
            CourseSchedule.occurrencesOn(courses, now.toLocalDate().plusDays(offset), termStart, periods)
        }
        val content = CountdownContentBuilder.active(
            now,
            occurrences,
            rule,
            leadMinutes,
            tailMinutes,
            periods,
        )
        if (content == null) {
            nm.cancel(ID_COUNTDOWN)
            val nextWakeAt = CountdownContentBuilder.nextWindowStart(
                now, occurrences, rule, leadMinutes, tailMinutes,
            ) ?: now.plusDays(1)
            scheduleAlarm(am, nextWakeAt, tick)
            scheduleAlarm(am, nextWakeAt, boundaryTick)
            return
        }
        val open = PendingIntent.getActivity(context, 8415, Intent(context, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP), flags())
        val promote = content.liveActivity && canPostPromotedNotifications(context)
        val builder = NotificationCompat.Builder(context, CHANNEL_COUNTDOWN)
            .setSmallIcon(R.drawable.ic_stat_class)
            .setContentTitle(content.title)
            .setContentText(content.text)
            .setStyle(NotificationCompat.BigTextStyle().bigText(content.text))
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setSilent(true)
            .setContentIntent(open)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .setRequestPromotedOngoing(promote)
            .setWhen(content.countdownTarget.atZone(ZoneId.systemDefault()).toInstant().toEpochMilli())
            .setShowWhen(true)
            .setUsesChronometer(true)
            .setChronometerCountDown(true)
            .apply {
                if (Build.VERSION.SDK_INT >= 36) {
                    setShortCriticalText(content.shortCriticalText)
                }
            }
        runCatching { nm.notify(ID_COUNTDOWN, builder.build()) }
        val refreshAt = content.refreshMinutes?.let { now.plusMinutes(it) }
        val nextWakeAt = listOfNotNull(refreshAt, content.nextBoundary).minOrNull() ?: now.plusDays(1)
        scheduleAlarm(am, nextWakeAt, tick)
        // 独立边界闹钟：即使每分钟刷新链被系统延迟，上课/下课/课间切换也能按时触发。
        scheduleAlarm(am, content.nextBoundary, boundaryTick)
    }

    private fun scheduleAlarm(am: AlarmManager?, at: LocalDateTime, tick: PendingIntent) {
        if (am == null) return
        runCatching { setExact(am, at.atZone(ZoneId.systemDefault()).toInstant().toEpochMilli(), tick) }
    }

    private fun canPostPromotedNotifications(context: Context): Boolean {
        if (Build.VERSION.SDK_INT < 36) return false
        val nm = context.getSystemService(NotificationManager::class.java) ?: return false
        return runCatching { nm.canPostPromotedNotifications() }.getOrDefault(false)
    }

    fun fire(context: Context, intent: Intent) {
        val key = intent.getStringExtra("key") ?: return
        val store = LocalStore(File(context.filesDir, "store"))
        val notified = loadNotified(store)
        if (key in notified) return
        val date = intent.getStringExtra("date")?.let { runCatching { LocalDate.parse(it) }.getOrNull() } ?: LocalDate.now()
        val startTime = intent.getStringExtra("start")?.let { runCatching { LocalTime.parse(it) }.getOrNull() }
        val endTime = intent.getStringExtra("end")?.let { runCatching { LocalTime.parse(it) }.getOrNull() }
        val name = intent.getStringExtra("name") ?: return
        val teacher = intent.getStringExtra("teacher").orEmpty()
        val place = intent.getStringExtra("place").orEmpty()
        val period = intent.getStringExtra("time").orEmpty()
        val lead = intent.getIntExtra("lead", 15)
        val now = LocalDateTime.now()
        val startAt = if (startTime != null) LocalDateTime.of(date, startTime) else now
        val endAt = if (endTime != null) LocalDateTime.of(date, endTime) else startAt
        val periods = PeriodTimes.parse(store.loadSetting("period_times_json"))
        val table = store.loadTimetables().firstOrNull { it.isCurrent }
        val courses = table?.courses.orEmpty()
        val termStart = table?.semesterStart?.let { runCatching { LocalDate.parse(it) }.getOrNull() }
        val occurrences = CourseSchedule.occurrencesOn(courses, now.toLocalDate(), termStart, periods)
        val ongoing = CourseSchedule.current(occurrences, now.toLocalTime())
        val target = occurrences.firstOrNull {
            it.course.id == intent.getStringExtra("id") &&
                it.date == date &&
                (startTime == null || it.start == startTime)
        }
        val targetState = target?.let { CourseSchedule.state(it, now.toLocalTime()) }
        val tooEarly = now.isBefore(startAt.minusMinutes(lead.toLong()))
        if (tooEarly) return
        // 已开始、已结束、当前正在上别的课、或目标课已不是“未开始”：都不补发。
        val skip = targetState != null && targetState != CourseTimeState.UPCOMING
        notified += key
        saveNotified(store, notified)
        if (skip || ongoing != null) return
        if (!canNotify(context)) return
        ensureChannels(context)
        val body = listOf(period, place, teacher).filter { it.isNotBlank() }.joinToString(" · ")
        val open = PendingIntent.getActivity(context, 8416, Intent(context, MainActivity::class.java), flags())
        val n = NotificationCompat.Builder(context, CHANNEL_REMIND)
            .setSmallIcon(R.drawable.ic_stat_class)
            .setContentTitle("即将上课：$name")
            .setContentText(body.ifBlank { "准备上课" })
            .setContentIntent(open)
            .setAutoCancel(true)
            .setCategory(NotificationCompat.CATEGORY_REMINDER)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .build()
        runCatching { NotificationManagerCompat.from(context).notify(ID_REMIND, n) }
    }

    private fun setExact(am: AlarmManager, at: Long, pi: PendingIntent) {
        runCatching {
            val exact = Build.VERSION.SDK_INT < Build.VERSION_CODES.S || am.canScheduleExactAlarms()
            if (exact) am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, pi)
            else am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, pi)
        }
    }

    private fun pending(context: Context, action: String, code: Int) = PendingIntent.getBroadcast(
        context, code, Intent(context, ClassReminderReceiver::class.java).setAction(action), flags(),
    )

    private fun flags() = PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT

    fun ensureChannels(context: Context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val nm = context.getSystemService(NotificationManager::class.java) ?: return
        nm.createNotificationChannel(NotificationChannel(CHANNEL_REMIND, "课前上课提醒", NotificationManager.IMPORTANCE_HIGH))
        nm.createNotificationChannel(NotificationChannel(CHANNEL_COUNTDOWN, "常驻上课倒计时", NotificationManager.IMPORTANCE_LOW).apply {
            setShowBadge(false)
        })
    }

    fun canNotify(context: Context): Boolean {
        if (Build.VERSION.SDK_INT >= 33 &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) return false
        return NotificationManagerCompat.from(context).areNotificationsEnabled()
    }

    fun startTestNotification(context: Context): String {
        val app = context.applicationContext
        if (!canNotify(app)) return "请先允许通知后再测试"
        ensureChannels(app)
        val nm = NotificationManagerCompat.from(app)
        val am = app.getSystemService(Context.ALARM_SERVICE) as? AlarmManager
        val end = pending(app, ACTION_TEST_END, RC_TEST_END)
        am?.cancel(end)
        val open = PendingIntent.getActivity(
            app,
            8415,
            Intent(app, MainActivity::class.java).addFlags(
                Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP,
            ),
            flags(),
        )
        val allowed = canPostPromotedNotifications(app)
        val endAt = LocalDateTime.now().plusSeconds(60)
        val notification = NotificationCompat.Builder(app, CHANNEL_COUNTDOWN)
            .setSmallIcon(R.drawable.ic_stat_class)
            .setContentTitle("上岛测试")
            .setContentText("60 秒后自动收起")
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setSilent(true)
            .setContentIntent(open)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .setRequestPromotedOngoing(allowed)
            .setWhen(endAt.atZone(ZoneId.systemDefault()).toInstant().toEpochMilli())
            .setShowWhen(true)
            .setUsesChronometer(true)
            .setChronometerCountDown(true)
            .build()
        runCatching { nm.notify(ID_TEST, notification) }
        scheduleAlarm(am, endAt, end)
        return when {
            Build.VERSION.SDK_INT < 36 -> "当前系统低于 Android 16，已发送普通测试通知"
            allowed -> "已发送 60 秒测试通知，请查看状态栏或流体云"
            else -> "系统未允许实时活动，已发送普通测试通知；请到通知设置开启实时活动"
        }
    }

    fun finishTestNotification(context: Context) {
        NotificationManagerCompat.from(context).cancel(ID_TEST)
    }
}

class ClassReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val pending = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                if (intent.action == ClassReminders.ACTION_REMIND) ClassReminders.fire(context.applicationContext, intent)
                if (intent.action == ClassReminders.ACTION_TEST_END) {
                    ClassReminders.finishTestNotification(context.applicationContext)
                } else {
                    ClassReminders.reschedule(context.applicationContext)
                }
            } finally {
                pending.finish()
            }
        }
    }
}
