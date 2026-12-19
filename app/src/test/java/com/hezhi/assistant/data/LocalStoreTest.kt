package com.hezhi.assistant.data

import com.hezhi.assistant.timetable.PeriodTimes
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

class LocalStoreTest {
    @get:Rule
    val temp = TemporaryFolder()

    @Test
    fun persistsRemainingDataTypesAcrossInstances() {
        val dir = temp.newFolder("store")
        val store = LocalStore(dir)

        val course = Course(
            id = "course-1",
            name = "高等数学",
            weekday = 1,
            startPeriod = 1,
            endPeriod = 2,
            weeks = "1-16周",
            classroom = "教A101",
            source = "zf",
            teacher = "李老师",
            campus = "汇心湖校区",
        )
        store.saveCourses(listOf(course))

        val demo = TodoTask(
            id = "demo-1",
            type = "作业",
            title = "演示作业",
            status = "未提交",
            source = "demo",
        )
        store.saveDemoTodos(listOf(demo))

        // 模拟重启：用新的 LocalStore 实例读取同一个目录
        val reopened = LocalStore(dir)
        assertEquals(listOf(course), reopened.loadCourses())
        assertEquals(listOf(demo), reopened.loadDemoTodos())
    }

    @Test
    fun persistsSettingsAcrossInstances() {
        val dir = temp.newFolder("store-settings")
        LocalStore(dir).saveSetting("semester_start", "2026-08-31")
        assertEquals("2026-08-31", LocalStore(dir).loadSetting("semester_start"))
        LocalStore(dir).saveSetting("semester_start", null)
        assertNull(LocalStore(dir).loadSetting("semester_start"))
    }

    @Test
    fun emptyStoreReturnsEmptyLists() {
        val dir = temp.newFolder("store3")
        val store = LocalStore(dir)
        assertTrue(store.loadCourses().isEmpty())
        assertTrue(store.loadDemoTodos().isEmpty())
        assertFalse(dir.exists().not())
        assertNotNull(dir)
    }

    @Test
    fun migratesLegacyCoursesIntoCurrentTimetable() {
        val dir = temp.newFolder("store-migrate")
        val store = LocalStore(dir)
        store.saveSetting("semester_start", "2026-08-31")
        val legacy = Course(
            id = "legacy-course",
            name = "高等数学",
            weekday = 1,
            startPeriod = 1,
            endPeriod = 2,
            weeks = "1-16周",
            classroom = "教A101",
            source = "ocr",
        )
        store.saveCourses(listOf(legacy))

        val tables = LocalStore(dir).loadTimetables()
        assertEquals(1, tables.size)
        val table = tables.single()
        assertEquals("课程表", table.name)
        assertEquals("2026-08-31", table.semesterStart)
        assertTrue(table.isCurrent)
        assertEquals(CourseSources.LEGACY, table.source)
        assertEquals(16, table.totalWeeks)
        assertEquals(listOf(legacy.id), table.courses.map { it.id })
        assertEquals(table.id, table.courses.single().timetableId)
        assertEquals(1, LocalStore(dir).loadCourses().size)
    }

    @Test
    fun persistsTimetablesWithMultipleSlotsAndKeepsSingleCurrent() {
        val dir = temp.newFolder("store-timetables")
        val store = LocalStore(dir)
        val first = Course(
            id = "course-1",
            name = "高等数学",
            weekday = 1,
            startPeriod = 1,
            endPeriod = 2,
            weeks = "1-19周",
            classroom = "教A101",
            source = CourseSources.OCR,
            additionalSlots = listOf(CourseSlot(3, 3, 4)),
            color = "blue",
        )
        val second = Course(
            id = "course-2",
            name = "大学英语",
            weekday = 2,
            startPeriod = 3,
            endPeriod = 4,
            weeks = "1-16周",
            classroom = "教B203",
            source = CourseSources.WEB,
        )
        store.saveTimetables(
            listOf(
                Timetable(
                    id = "table-1",
                    name = "课程表",
                    isCurrent = true,
                    source = CourseSources.OCR,
                    courses = listOf(first),
                ),
                Timetable(
                    id = "table-2",
                    name = "课程表 2",
                    isCurrent = true,
                    source = CourseSources.WEB,
                    courses = listOf(second),
                ),
            )
        )

        val tables = LocalStore(dir).loadTimetables()
        assertEquals(2, tables.size)
        assertEquals(1, tables.count { it.isCurrent })
        val loadedFirst = tables.first { it.id == "table-1" }
        assertEquals("table-1", loadedFirst.courses.single().timetableId)
        assertEquals(listOf(CourseSlot(3, 3, 4)), loadedFirst.courses.single().additionalSlots)
        assertEquals("blue", loadedFirst.courses.single().color)
        assertEquals(19, loadedFirst.totalWeeks)
    }

    @Test
    fun persistsIndependentPeriodScheduleForEachTimetable() {
        val dir = temp.newFolder("store-timetable-schedules")
        val store = LocalStore(dir)
        val defaultSchedule = PeriodTimes.encode(
            PeriodTimes.defaultRule(),
            PeriodTimes.defaults(),
        )
        val customRule = PeriodTimes.defaultRule().copy(firstHour = 8, firstMinute = 30)
        val customSchedule = PeriodTimes.encode(customRule, PeriodTimes.generate(customRule))

        store.saveTimetables(
            listOf(
                Timetable(
                    id = "table-a",
                    name = "A",
                    isCurrent = true,
                    periodSchedule = defaultSchedule,
                ),
                Timetable(
                    id = "table-b",
                    name = "B",
                    periodSchedule = customSchedule,
                ),
            )
        )

        val loaded = LocalStore(dir).loadTimetables().associateBy { it.id }

        assertEquals(defaultSchedule, loaded.getValue("table-a").periodSchedule)
        assertEquals(customSchedule, loaded.getValue("table-b").periodSchedule)
        assertEquals(
            "08:30",
            PeriodTimes.parse(loaded.getValue("table-b").periodSchedule).first().startText(),
        )
    }
}
