package com.hezhi.assistant.widget

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class WidgetDemoTest {
    @Test
    fun demoSnapshotHasFourSampleCoursesForPreview() {
        val snapshot = WidgetData.demoSnapshot()
        assertEquals("今天 / 周五", snapshot.board.headerLeft)
        assertEquals(4, snapshot.board.courses.size)
        assertTrue(snapshot.board.courses.all { it.key.startsWith("demo-") })
    }
}
