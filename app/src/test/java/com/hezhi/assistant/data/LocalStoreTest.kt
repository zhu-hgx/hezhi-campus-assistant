package com.hezhi.assistant.data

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
}
