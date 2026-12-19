package com.hezhi.assistant.timetable

import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class CourseWeeksTest {
    @Test
    fun parsesRangesParityAndFullWeeks() {
        assertEquals((2..15).toSet(), CourseWeeks.parse("2-15周"))
        assertEquals((2..15).toSet(), CourseWeeks.parse("2-15全周"))
        assertEquals((1..16 step 2).toSet(), CourseWeeks.parse("1-16周(单)"))
        assertEquals((2..16 step 2).toSet(), CourseWeeks.parse("1-16周(双)"))
        assertEquals((1..8).toSet() + (10..12).toSet(), CourseWeeks.parse("1-8周,10-12周"))
        assertEquals(
            setOf(1) + (6..19).toSet(),
            CourseWeeks.parse("第1、6-19周"),
        )
        assertEquals((1..8).toSet(), CourseWeeks.parse("1-8"))
    }

    @Test
    fun unknownWeeksAreTreatedAsEveryWeek() {
        assertNull(CourseWeeks.parse("周次待定"))
        assertTrue(CourseWeeks.includes("", 3))
        assertTrue(CourseWeeks.includes("周次待定", 3))
        assertTrue(CourseWeeks.includes("2-15周", 2))
        assertTrue(!CourseWeeks.includes("2-15周", 1))
    }

    @Test
    fun computesCurrentWeekFromMondayOfSemesterStart() {
        val start = LocalDate.of(2026, 9, 1) // Tuesday -> week starts 2026-08-31
        assertEquals(LocalDate.of(2026, 8, 31), CourseWeeks.firstMonday(start))
        assertEquals(1, CourseWeeks.currentWeek(start, LocalDate.of(2026, 9, 6)))
        assertEquals(2, CourseWeeks.currentWeek(start, LocalDate.of(2026, 9, 7)))
        assertNull(CourseWeeks.currentWeek(start, LocalDate.of(2026, 8, 30)))
        assertEquals(LocalDate.of(2026, 9, 7), CourseWeeks.weekStart(start, 2))
    }
}
