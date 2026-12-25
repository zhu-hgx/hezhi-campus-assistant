package com.hezhi.assistant.widget

import android.content.Context
import com.hezhi.assistant.data.Course
import com.hezhi.assistant.data.LocalStore
import com.hezhi.assistant.timetable.CourseSchedule
import com.hezhi.assistant.timetable.CourseTimeState
import com.hezhi.assistant.timetable.CourseWeeks
import com.hezhi.assistant.timetable.PeriodTimes
import java.io.File
import java.time.Duration
import java.time.LocalDate
import java.time.LocalTime

private val WEEKDAY_SHORT = listOf("周一", "周二", "周三", "周四", "周五", "周六", "周日")

data class WidgetCourse(
    val key: String,
    val name: String,
    val place: String,
    val teacher: String,
    val startPeriod: Int,
    val endPeriod: Int,
    val start: LocalTime,
    val end: LocalTime,
    val state: Int,
    val colorIndex: Int,
) {
    val periodText: String
        get() = if (endPeriod <= startPeriod) "第${startPeriod}节" else "第${startPeriod}-${endPeriod}节"

    companion object {
        const val PAST = 0
        const val CURRENT = 1
        const val UPCOMING = 2
    }
}

data class WidgetDayBoard(
    val headerLeft: String,
    val headerLeftShort: String,
    val headerRight: String,
    val courses: List<WidgetCourse>,
    val emptyText: String,
)

data class WidgetSnapshot(
    val board: WidgetDayBoard,
    val refreshMinutes: Int = 30,
    val todayTotal: Int = 0,
)

object WidgetData {
    /** 首次设置或桌面上还没有课程时，在小部件中心展示的示例样式。 */
    fun demoSnapshot(): WidgetSnapshot {
        val courses = listOf(
            WidgetCourse(
                key = "demo-1",
                name = "计算机网络基础",
                place = "G教学楼C-206教室",
                teacher = "王老师",
                startPeriod = 1,
                endPeriod = 2,
                start = LocalTime.of(8, 20),
                end = LocalTime.of(9, 55),
                state = WidgetCourse.UPCOMING,
                colorIndex = 0,
            ),
            WidgetCourse(
                key = "demo-2",
                name = "高等数学",
                place = "G教学楼C-305教室",
                teacher = "李老师",
                startPeriod = 3,
                endPeriod = 4,
                start = LocalTime.of(10, 15),
                end = LocalTime.of(11, 50),
                state = WidgetCourse.UPCOMING,
                colorIndex = 1,
            ),
            WidgetCourse(
                key = "demo-3",
                name = "大学英语",
                place = "G教学楼C-206教室",
                teacher = "王老师",
                startPeriod = 5,
                endPeriod = 6,
                start = LocalTime.of(14, 0),
                end = LocalTime.of(15, 35),
                state = WidgetCourse.UPCOMING,
                colorIndex = 2,
            ),
            WidgetCourse(
                key = "demo-4",
                name = "体育",
                place = "操场",
                teacher = "赵老师",
                startPeriod = 7,
                endPeriod = 8,
                start = LocalTime.of(15, 50),
                end = LocalTime.of(17, 25),
                state = WidgetCourse.UPCOMING,
                colorIndex = 3,
            ),
        )
        return WidgetSnapshot(
            board = WidgetDayBoard("今天 / 周五", "今天 / 周五", "第 16 周", courses, ""),
            refreshMinutes = 30,
            todayTotal = courses.size,
        )
    }

    fun load(context: Context): WidgetSnapshot {
        val store = LocalStore(File(context.filesDir, "store"))
        val table = store.loadTimetables().firstOrNull { it.isCurrent }
        val courses = table?.courses.orEmpty()
        val termStart = table?.semesterStart?.let { runCatching { LocalDate.parse(it) }.getOrNull() }
        val periods = PeriodTimes.parse(store.loadSetting("period_times_json"))
        return build(courses, termStart, periods, LocalDate.now(), LocalTime.now())
    }

    fun build(
        courses: List<Course>,
        termStart: LocalDate?,
        periods: List<com.hezhi.assistant.timetable.PeriodTime>,
        today: LocalDate = LocalDate.now(),
        now: LocalTime = LocalTime.now(),
    ): WidgetSnapshot {
        val shortToday = WEEKDAY_SHORT[today.dayOfWeek.value - 1]
        if (courses.isEmpty()) {
            return WidgetSnapshot(
                board = WidgetDayBoard("今天 / $shortToday", "今天 / $shortToday", "", emptyList(), "打开合职助手同步课表"),
                refreshMinutes = 30,
            )
        }
        if (termStart == null) {
            return WidgetSnapshot(
                board = WidgetDayBoard("今天 / $shortToday", "今天 / $shortToday", "", emptyList(), "请在课程表设置开学日期"),
                refreshMinutes = 30,
            )
        }
        val week = CourseWeeks.currentWeek(termStart, today)
        val todayOccurrences = if (week == null) emptyList() else CourseSchedule.occurrences(courses, today, week, periods)
        val todayCourses = todayOccurrences.map { it.toWidget(today, now, today) }
        val remaining = todayCourses.filter { it.state != WidgetCourse.PAST }
        if (remaining.isNotEmpty()) {
            val next = remaining.first()
            val minutes = if (next.state == WidgetCourse.CURRENT) {
                minutesUntil(now, next.end)
            } else {
                minutesUntil(now, next.start)
            }
            val refresh = when {
                next.state == WidgetCourse.CURRENT -> 1
                minutes <= 20 -> 1
                minutes <= 60 -> 5
                else -> 15
            }
            return WidgetSnapshot(
                board = WidgetDayBoard("今天 / $shortToday", "今天 / $shortToday", "第${week}周", remaining, ""),
                refreshMinutes = refresh,
                todayTotal = todayCourses.size,
            )
        }
        val tomorrow = today.plusDays(1)
        val tomorrowWeek = CourseWeeks.currentWeek(termStart, tomorrow)
        val tomorrowCourses = if (tomorrowWeek == null) emptyList() else {
            CourseSchedule.occurrences(courses, tomorrow, tomorrowWeek, periods).map { it.toWidget(tomorrow, now, today) }
        }
        if (tomorrowCourses.isNotEmpty()) {
            val wShort = WEEKDAY_SHORT[tomorrow.dayOfWeek.value - 1]
            return WidgetSnapshot(
                board = WidgetDayBoard("明天课程预告 / $wShort", "明天预告 / $wShort", "第${tomorrowWeek}周", tomorrowCourses, ""),
                refreshMinutes = 30,
                todayTotal = todayCourses.size,
            )
        }
        val emptyText = if (todayCourses.isNotEmpty()) "今日课程已上完" else if (week == null) "当前不在教学周" else "今日暂无课程"
        return WidgetSnapshot(
            board = WidgetDayBoard("今天 / $shortToday", "今天 / $shortToday", if (week != null) "第${week}周" else "", emptyList(), emptyText),
            refreshMinutes = 30,
            todayTotal = todayCourses.size,
        )
    }

    private fun com.hezhi.assistant.timetable.CourseOccurrence.toWidget(day: LocalDate, now: LocalTime, currentDate: LocalDate): WidgetCourse {
        val state = when {
            day != currentDate -> WidgetCourse.UPCOMING
            CourseSchedule.state(this, now) == CourseTimeState.ENDED -> WidgetCourse.PAST
            CourseSchedule.state(this, now) == CourseTimeState.ONGOING -> WidgetCourse.CURRENT
            else -> WidgetCourse.UPCOMING
        }
        return WidgetCourse(
            key = course.id,
            name = course.name,
            place = course.classroom,
            teacher = course.teacher,
            startPeriod = startPeriod,
            endPeriod = endPeriod,
            start = start,
            end = end,
            state = state,
            colorIndex = (course.name.hashCode() and 0x7fffffff) % 6,
        )
    }

    private fun minutesUntil(now: LocalTime, target: LocalTime): Long =
        ((Duration.between(now, target).toMillis() + 59_999) / 60_000).coerceAtLeast(1L)
}
