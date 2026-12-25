package com.hezhi.assistant.widget

import com.hezhi.assistant.data.Course
import com.hezhi.assistant.timetable.PeriodTimes
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.LocalTime

class WidgetDemoTest {
    @Test
    fun demoSnapshotHasFourSampleCoursesForPreview() {
        val snapshot = WidgetData.demoSnapshot()
        assertEquals("今天 / 周五", snapshot.board.headerLeft)
        assertEquals(4, snapshot.board.courses.size)
        assertEquals(4, snapshot.todayTotal)
        assertTrue(snapshot.board.courses.all { it.key.startsWith("demo-") })
    }

    @Test
    fun snapshotKeepsTodayTotalAndNextCourseDuringClassDay() {
        val date = LocalDate.of(2026, 9, 1)
        val course = Course(
            id = "course-1",
            name = "高等数学",
            weekday = date.dayOfWeek.value,
            startPeriod = 1,
            endPeriod = 2,
            weeks = "1-20",
            classroom = "3-101",
        )
        val snapshot = WidgetData.build(
            courses = listOf(course),
            termStart = date,
            periods = PeriodTimes.defaults(),
            today = date,
            now = LocalTime.of(8, 0),
        )

        assertEquals(1, snapshot.todayTotal)
        assertEquals(1, snapshot.board.courses.size)
        assertEquals("高等数学", snapshot.board.courses.first().name)
        assertEquals("3-101", snapshot.board.courses.first().place)
        assertEquals("今天 / 周二", snapshot.board.headerLeft)
    }

    @Test
    fun snapshotCountsTodayTotalAfterClassesEndedAndShowsEmptyText() {
        val date = LocalDate.of(2026, 9, 1)
        val course = Course(
            id = "course-1",
            name = "高等数学",
            weekday = date.dayOfWeek.value,
            startPeriod = 1,
            endPeriod = 2,
            weeks = "1-20",
            classroom = "3-101",
        )
        val snapshot = WidgetData.build(
            courses = listOf(course),
            termStart = date,
            periods = PeriodTimes.defaults(),
            today = date,
            now = LocalTime.of(23, 0),
        )

        assertEquals(1, snapshot.todayTotal)
        assertTrue(snapshot.board.courses.isEmpty())
        assertEquals("今日课程已上完", snapshot.board.emptyText)
    }
}
