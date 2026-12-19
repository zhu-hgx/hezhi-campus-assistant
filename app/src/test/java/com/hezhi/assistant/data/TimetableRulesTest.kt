package com.hezhi.assistant.data

import com.hezhi.assistant.timetable.CourseWeeks
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test

class TimetableRulesTest {
    private fun course(
        id: String = "course-a",
        name: String = "高等数学",
        weekday: Int = 1,
        start: Int = 1,
        end: Int = 2,
        weeks: String = "1-16周",
        extra: List<CourseSlot> = emptyList(),
    ) = Course(
        id = id,
        name = name,
        weekday = weekday,
        startPeriod = start,
        endPeriod = end,
        weeks = weeks,
        classroom = "",
        additionalSlots = extra,
    )

    @Test
    fun validatesNamePeriodAndWeeks() {
        assertNotNull(TimetableRules.validateCourse(course(name = " "), emptyList()))
        assertNotNull(TimetableRules.validateCourse(course(start = 4, end = 2), emptyList()))
        assertNotNull(TimetableRules.validateCourse(course(weeks = ""), emptyList()))
        assertNotNull(TimetableRules.validateCourse(course(weeks = "0-16周"), emptyList()))
        assertNotNull(TimetableRules.validateCourse(course(weeks = "1-61周"), emptyList()))
        assertNull(TimetableRules.validateCourse(course(), emptyList()))
    }

    @Test
    fun rejectsInternalOverlappingSlots() {
        val candidate = course(
            start = 1,
            end = 2,
            extra = listOf(CourseSlot(1, 2, 3)),
        )
        assertNotNull(TimetableRules.validateCourse(candidate, emptyList()))
    }

    @Test
    fun conflictsOnlyWhenWeekAndTimeOverlap() {
        val existing = course(id = "existing", name = "大学英语", weeks = "1-8周")
        assertNotNull(TimetableRules.validateCourse(course(weeks = "8-12周"), listOf(existing)))
        assertNull(TimetableRules.validateCourse(course(weeks = "9-16周"), listOf(existing)))
    }

    @Test
    fun detectsConflictOnAdditionalSlot() {
        val existing = course(
            id = "existing",
            name = "体育",
            weekday = 3,
            start = 3,
            end = 4,
            weeks = "1-16周",
        )
        val candidate = course(
            weekday = 1,
            start = 1,
            end = 2,
            extra = listOf(CourseSlot(3, 3, 4)),
        )
        assertNotNull(TimetableRules.validateCourse(candidate, listOf(existing)))
    }

    @Test
    fun computesFreeWeeksAndLabel() {
        val existing = course(id = "existing", weekday = 1, start = 1, end = 2, weeks = "2-5周")
        val free = TimetableRules.freeWeeks(
            courses = listOf(existing),
            slots = listOf(CourseSlot(1, 1, 2)),
            totalWeeks = 19,
        )
        assertEquals((1..19).toSet() - (2..5).toSet(), free)
        assertEquals("第1、6-19周", TimetableRules.compactWeekLabel(free))
        assertEquals((1..19).toSet() - (2..5).toSet(), CourseWeeks.parse("第1、6-19周"))
        assertNull(TimetableRules.validateWeeks("第1、6-19周"))
    }

    @Test
    fun totalWeeksUsesMaximumCourseWeekAndFallsBackTo20() {
        assertEquals(20, TimetableRules.totalWeeks(emptyList()))
        assertEquals(19, TimetableRules.totalWeeks(listOf(course(weeks = "2-19周"))))
    }
}
