package com.hezhi.assistant.notify

import com.hezhi.assistant.data.Course
import com.hezhi.assistant.timetable.CourseOccurrence
import com.hezhi.assistant.timetable.PeriodRule
import com.hezhi.assistant.timetable.PeriodTimes
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime

class CountdownContentTest {
    private val date = LocalDate.of(2026, 12, 19)
    private val rule = PeriodRule()

    @Test
    fun startsBeforeClassAtConfiguredLead() {
        val occurrence = occurrence("高等数学", 1, 2, LocalTime.of(10, 0), LocalTime.of(10, 45))

        assertNull(
            CountdownContentBuilder.active(
                at(9, 44), listOf(occurrence), rule, leadMinutes = 15, tailMinutes = 10,
            )
        )

        val content = CountdownContentBuilder.active(
            at(9, 45), listOf(occurrence), rule, leadMinutes = 15, tailMinutes = 10,
        )

        assertTrue(content!!.liveActivity)
        assertEquals("下节 10:00：高等数学 · 教学楼A101", content.title)
        assertEquals("15 分钟后上课 · 教学楼A101", content.text)
        assertEquals(at(10, 0), content.countdownTarget)
        assertEquals(at(10, 0), content.nextBoundary)
    }

    @Test
    fun betweenClassesInSameBlockKeepsShowingNextClass() {
        val first = occurrence("高等数学", 1, 2, LocalTime.of(8, 20), LocalTime.of(9, 5))
        val second = occurrence("大学物理", 3, 4, LocalTime.of(10, 0), LocalTime.of(10, 45))

        val content = CountdownContentBuilder.active(
            at(9, 30), listOf(first, second), rule, leadMinutes = 15, tailMinutes = 10,
        )

        assertTrue(content!!.liveActivity)
        assertEquals("下节 10:00：大学物理 · 教学楼A101", content.title)
        assertEquals("30 分钟后上课 · 教学楼A101", content.text)
        assertEquals(at(10, 0), content.countdownTarget)
    }

    @Test
    fun multiPeriodClassCountsDownToCurrentPeriodEnd() {
        val periods = PeriodTimes.defaults()
        val start = periods.first { it.period == 1 }.start()
        val end = periods.first { it.period == 2 }.end()
        val occurrence = occurrence("高等数学", 1, 2, start, end, teacher = "张老师")

        val content = CountdownContentBuilder.active(
            at(8, 30),
            listOf(occurrence),
            rule,
            leadMinutes = 15,
            tailMinutes = 10,
            periods = periods,
        )!!

        assertEquals("正在上课：高等数学 · 张老师 · 教学楼A101", content.title)
        assertEquals("距下课还剩 35 分钟 · 张老师 · 教学楼A101", content.text)
        assertEquals("35分钟", content.shortCriticalText)
        assertTrue(content.shortCriticalText.length <= 7)
        assertEquals(at(9, 5), content.countdownTarget)
        assertEquals(at(9, 5), content.nextBoundary)
    }

    @Test
    fun fiveMinuteBreakBetweenPeriodsOfSameCourseShowsBreakCountdown() {
        val periods = PeriodTimes.defaults()
        val start = periods.first { it.period == 1 }.start()
        val end = periods.first { it.period == 2 }.end()
        val occurrence = occurrence("高等数学", 1, 2, start, end, teacher = "张老师")

        val content = CountdownContentBuilder.active(
            at(9, 6),
            listOf(occurrence),
            rule,
            leadMinutes = 15,
            tailMinutes = 10,
            periods = periods,
        )!!

        assertEquals("课间休息：高等数学 · 张老师 · 教学楼A101", content.title)
        assertEquals("4 分钟后继续上课 · 张老师 · 教学楼A101", content.text)
        assertEquals("4分钟", content.shortCriticalText)
        assertTrue(content.shortCriticalText.length <= 7)
        assertEquals(1L, content.refreshMinutes)
        assertEquals(at(9, 10), content.countdownTarget)
        assertEquals(at(9, 10), content.nextBoundary)
    }

    @Test
    fun afterBlockLastClassKeepsShowingForTailThenCloses() {
        val occurrence = occurrence("高等数学", 1, 2, LocalTime.of(8, 20), LocalTime.of(9, 5))

        val content = CountdownContentBuilder.active(
            at(9, 10), listOf(occurrence), rule, leadMinutes = 15, tailMinutes = 15,
        )

        assertTrue(content!!.liveActivity)
        assertEquals("上午课程已结束", content.title)
        assertEquals("稍后自动收起", content.text)
        assertEquals(at(9, 20), content.countdownTarget)
        assertEquals(at(9, 20), content.nextBoundary)
        assertNull(
            CountdownContentBuilder.active(
                at(9, 20), listOf(occurrence), rule, leadMinutes = 15, tailMinutes = 15,
            )
        )
    }

    @Test
    fun nextBlockStartsAgainAtLeadBeforeItsFirstClass() {
        val morning = occurrence("高等数学", 1, 2, LocalTime.of(8, 20), LocalTime.of(9, 5))
        val afternoon = occurrence("大学物理", 5, 6, LocalTime.of(14, 0), LocalTime.of(14, 45))
        val all = listOf(morning, afternoon)

        assertNull(
            CountdownContentBuilder.active(
                at(13, 44), all, rule, leadMinutes = 15, tailMinutes = 15,
            )
        )
        assertEquals(
            at(13, 45),
            CountdownContentBuilder.nextWindowStart(
                at(13, 44), all, rule, leadMinutes = 15, tailMinutes = 15,
            ),
        )

        val content = CountdownContentBuilder.active(
            at(13, 45), all, rule, leadMinutes = 15, tailMinutes = 15,
        )

        assertTrue(content!!.liveActivity)
        assertEquals("下节 14:00：大学物理 · 教学楼A101", content.title)
        assertEquals("15 分钟后上课 · 教学楼A101", content.text)
    }

    @Test
    fun ongoingClassWinsWhenNextBlockPreWindowOverlaps() {
        val morning = occurrence("高等数学", 1, 4, LocalTime.of(8, 20), LocalTime.of(11, 30))
        val afternoon = occurrence("大学物理", 5, 6, LocalTime.of(14, 0), LocalTime.of(14, 45))

        val content = CountdownContentBuilder.active(
            at(11, 15), listOf(morning, afternoon), rule, leadMinutes = 180, tailMinutes = 15,
        )

        assertEquals("正在上课：高等数学 · 教学楼A101", content!!.title)
        assertEquals(at(11, 30), content.nextBoundary)
    }

    @Test
    fun noClassesProducesNoContentOrNextWindow() {
        assertNull(
            CountdownContentBuilder.active(
                at(9, 0), emptyList(), rule, leadMinutes = 15, tailMinutes = 15,
            )
        )
        assertNull(
            CountdownContentBuilder.nextWindowStart(
                at(9, 0), emptyList(), rule, leadMinutes = 15, tailMinutes = 15,
            )
        )
    }

    private fun at(hour: Int, minute: Int): LocalDateTime =
        LocalDateTime.of(date, LocalTime.of(hour, minute))

    private fun occurrence(
        name: String,
        startPeriod: Int,
        endPeriod: Int,
        start: LocalTime,
        end: LocalTime,
        teacher: String = "",
    ): CourseOccurrence {
        val course = Course(
            id = "$name-$startPeriod",
            name = name,
            weekday = 6,
            startPeriod = startPeriod,
            endPeriod = endPeriod,
            weeks = "1-20",
            classroom = "教学楼A101",
            teacher = teacher,
        )
        return CourseOccurrence(course, date, start, end, startPeriod, endPeriod)
    }
}
