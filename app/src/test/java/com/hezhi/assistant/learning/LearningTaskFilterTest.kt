package com.hezhi.assistant.learning

import com.hezhi.assistant.data.TodoTask
import org.junit.Assert.assertEquals
import org.junit.Test

class LearningTaskFilterTest {
    @Test
    fun hidesOnlyLocallyReadNoticeTasks() {
        val tasks = listOf(
            TodoTask(id = "notice-old", type = "通知", title = "旧通知"),
            TodoTask(id = "notice-fresh", type = "通知", title = "新通知"),
            TodoTask(id = "hw-1", type = "作业", title = "作业"),
        )
        val visible = filterLocalReadNotices(tasks, setOf("notice-old"))
        assertEquals(listOf("notice-fresh", "hw-1"), visible.map { it.id })
    }
}
