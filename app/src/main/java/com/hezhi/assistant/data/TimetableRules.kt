package com.hezhi.assistant.data

import com.hezhi.assistant.timetable.CourseWeeks

/** 课表与课程的纯规则，供 ViewModel 和单元测试共用。 */
object TimetableRules {
    const val DEFAULT_TOTAL_WEEKS = 20
    const val MAX_WEEK = 60
    const val MAX_PERIOD = 20

    /** 选填的最大周次就是总周数；空课表给 20 周兜底。 */
    fun totalWeeks(courses: List<Course>): Int {
        val max = CourseWeeks.maxWeek(courses.map { it.weeks })
        return if (max > 0) max else DEFAULT_TOTAL_WEEKS
    }

    /**
     * 校验课程名称、时间段、周次、同一课程内部时段以及与该课表其他课程的冲突。
     * 返回 null 表示可以保存。
     */
    fun validateCourse(course: Course, others: List<Course>): String? {
        if (course.name.isBlank()) return "请填写课程名称"
        val slots = course.slots
        if (slots.isEmpty()) return "至少需要填写一个上课时间段"
        slots.forEach { slot ->
            if (slot.weekday !in 1..7) return "星期设置不正确"
            if (slot.startPeriod !in 1..MAX_PERIOD || slot.endPeriod !in 1..MAX_PERIOD) {
                return "节次超出范围"
            }
            if (slot.endPeriod < slot.startPeriod) return "结束节次不能早于开始节次"
        }
        for (i in slots.indices) {
            for (j in i + 1 until slots.size) {
                if (overlaps(slots[i], slots[j])) {
                    return "同一课程的时间段不能重叠"
                }
            }
        }
        validateWeeks(course.weeks)?.let { return it }
        val weeks = weekSet(course)
        val otherCourses = others.filter { it.id != course.id }
        for (other in otherCourses) {
            if (weeks.none { it in weekSet(other) }) continue
            val hit = other.slots.firstOrNull { otherSlot ->
                slots.any { ourSlot -> overlaps(ourSlot, otherSlot) }
            }
            if (hit != null) {
                return "与「${other.name.ifBlank { "未命名课程" }}」" +
                    "${weekdayLabel(hit.weekday)} ${hit.startPeriod}-${hit.endPeriod}节时间冲突"
            }
        }
        return null
    }

    /** 校验周次语法和范围；空周次不允许。 */
    fun validateWeeks(label: String): String? {
        val text = label.trim()
        if (text.isEmpty()) return "请填写上课周数"
        val weeks = CourseWeeks.parse(text) ?: return "周次格式不正确，例如：1-16周、1-16周(单)"
        if (weeks.isEmpty()) return "周次格式不正确，例如：1-16周、1-16周(单)"
        val numbers = Regex("""\d+""").findAll(text).mapNotNull { it.value.toIntOrNull() }.toList()
        if (numbers.any { it !in 1..MAX_WEEK }) return "周次范围应在 1-$MAX_WEEK 周之间"
        return null
    }

    /** 当前时段尚未占用的周次，用于新建课程表单预填。 */
    fun freeWeeks(
        courses: List<Course>,
        slots: List<CourseSlot>,
        totalWeeks: Int,
    ): Set<Int> {
        if (totalWeeks <= 0 || slots.isEmpty()) return emptySet()
        val occupied = sortedSetOf<Int>()
        courses.forEach { course ->
            if (course.slots.none { existing -> slots.any { candidate -> overlaps(existing, candidate) } }) {
                return@forEach
            }
            occupied += weekSet(course).filter { it in 1..totalWeeks }
        }
        return (1..totalWeeks).filterTo(sortedSetOf()) { it !in occupied }
    }

    fun compactWeekLabel(weeks: Set<Int>): String {
        val sorted = weeks.filter { it in 1..MAX_WEEK }.distinct().sorted()
        if (sorted.isEmpty()) return ""
        val segments = mutableListOf<String>()
        var start = sorted.first()
        var prev = start
        for (week in sorted.drop(1)) {
            if (week == prev + 1) {
                prev = week
                continue
            }
            segments += if (start == prev) "$start" else "$start-$prev"
            start = week
            prev = week
        }
        segments += if (start == prev) "$start" else "$start-$prev"
        return "第" + segments.joinToString("、") + "周"
    }

    private fun weekSet(course: Course): Set<Int> =
        CourseWeeks.parse(course.weeks) ?: (1..MAX_WEEK).toSet()

    private fun overlaps(a: CourseSlot, b: CourseSlot): Boolean =
        a.weekday == b.weekday &&
            a.startPeriod <= b.endPeriod &&
            b.startPeriod <= a.endPeriod

    private fun weekdayLabel(day: Int): String = when (day) {
        1 -> "周一"
        2 -> "周二"
        3 -> "周三"
        4 -> "周四"
        5 -> "周五"
        6 -> "周六"
        7 -> "周日"
        else -> "周?"
    }
}
