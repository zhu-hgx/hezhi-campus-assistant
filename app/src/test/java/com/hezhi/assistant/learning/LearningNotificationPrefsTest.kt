package com.hezhi.assistant.learning

import com.hezhi.assistant.data.LocalStore
import com.hezhi.assistant.data.TodoTask
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

class LearningNotificationPrefsTest {
    @get:Rule
    val temp = TemporaryFolder()

    @Test
    fun firstRunHasNoBaselineAndEmptyBaselineRoundTrips() {
        val store = LocalStore(temp.newFolder("store-empty"))
        assertNull(LearningNotificationPrefs.loadSeen(store))

        LearningNotificationPrefs.saveSeen(store, emptyList())

        assertEquals(emptySet<String>(), LearningNotificationPrefs.loadSeen(store))
    }

    @Test
    fun detectsOnlyNewTasksAndPersistsReadNoticesSeparately() {
        val store = LocalStore(temp.newFolder("store-seen"))
        val tasks = listOf(
            TodoTask(id = "hw-1", type = "作业", title = "作业一"),
            TodoTask(id = "notice-2", type = "通知", title = "通知二"),
        )
        LearningNotificationPrefs.saveSeen(store, tasks)

        assertEquals(
            listOf("notice-2"),
            LearningNotificationPrefs.newTasks(tasks, setOf("hw-1")).map { it.id },
        )
        LearningNotificationPrefs.saveSeen(store, tasks)
        assertEquals(
            setOf("hw-1", "notice-2"),
            LearningNotificationPrefs.loadSeen(store),
        )

        store.saveSetting(
            LearningNotificationPrefs.KEY_READ_NOTICES,
            "notice-2,notice-3,",
        )
        assertEquals(
            setOf("notice-2", "notice-3"),
            LearningNotificationPrefs.readNoticeIds(store),
        )
    }
}
