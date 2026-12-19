package com.hezhi.assistant.timetable

import com.hezhi.assistant.data.Course
import java.time.Duration
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime

enum class CourseTimeState { UPCOMING, ONGOING, ENDED }

data class CourseOccurrence(
    val course: Course,
    val date: LocalDate,
    val start: LocalTime,
    val end: LocalTime,
    val startPeriod: Int,
    val endPeriod: Int,
) {
    val periodText: String get() = if (startPeriod == endPeriod) "第${startPeriod}节" else "${startPeriod}-${endPeriod}节"
}

/** 今日课程卡片和课前提醒共用的一套时间判定。 */
object CourseSchedule {
    fun occurrences(
        courses: List<Course>,
        date: LocalDate,
        week: Int?,
        periods: List<PeriodTime>,
    ): List<CourseOccurrence> {
        if (week == null) return emptyList()
        return courses
            .filter { CourseWeeks.includes(it.weeks, week) }
            .flatMap { course ->
                course.slots.mapNotNull { slot ->
                    if (slot.weekday != date.dayOfWeek.value) return@mapNotNull null
                    val range = PeriodTimes.range(periods, slot.startPeriod, slot.endPeriod)
                        ?: return@mapNotNull null
                    CourseOccurrence(course, date, range.first, range.second, slot.startPeriod, slot.endPeriod)
                }
            }
            .sortedBy { it.start }
    }

    fun occurrencesOn(
        courses: List<Course>,
        date: LocalDate,
        termStart: LocalDate?,
        periods: List<PeriodTime>,
    ): List<CourseOccurrence> {
        val week = CourseWeeks.currentWeek(termStart, date) ?: return emptyList()
        return occurrences(courses, date, week, periods)
    }

    fun state(occurrence: CourseOccurrence, now: LocalTime): CourseTimeState = when {
        now.isBefore(occurrence.start) -> CourseTimeState.UPCOMING
        now.isAfter(occurrence.end) -> CourseTimeState.ENDED
        else -> CourseTimeState.ONGOING
    }

    fun current(occurrences: List<CourseOccurrence>, now: LocalTime): CourseOccurrence? =
        occurrences.firstOrNull { state(it, now) == CourseTimeState.ONGOING }

    fun next(occurrences: List<CourseOccurrence>, now: LocalTime): CourseOccurrence? =
        occurrences.firstOrNull { state(it, now) == CourseTimeState.UPCOMING }

    /** 下一个会改变状态的时间点（开课或下课），用于卡片精确刷新。 */
    fun nextBoundary(occurrences: List<CourseOccurrence>, now: LocalTime): Duration? {
        val candidates = occurrences.flatMap { listOf(it.start, it.end) }.filter { it.isAfter(now) }
        val next = candidates.minOrNull() ?: return null
        return Duration.between(now, next)
    }

    fun nextBoundaryAt(occurrences: List<CourseOccurrence>, now: LocalDateTime): LocalDateTime? {
        val today = occurrences.filter { it.date == now.toLocalDate() }
        val future = today.flatMap { listOf(it.start, it.end) }
            .map { LocalDateTime.of(now.toLocalDate(), it) }
            .filter { it.isAfter(now) }
            .minOrNull() ?: return null
        return future
    }
}
