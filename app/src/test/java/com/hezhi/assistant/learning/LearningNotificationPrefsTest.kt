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

    @Test
    fun mergeSeenKeepsOldIdsWhenFetchIsPartial() {
        val store = LocalStore(temp.newFolder("store-merge"))
        val old = listOf(
            TodoTask(id = "hw-1", type = "作业", title = "作业一"),
            TodoTask(id = "exam-2", type = "考试", title = "考试二"),
        )
        LearningNotificationPrefs.saveSeen(store, old)

        // 这次只拉到了 hw-1 和新出现的 notice-3：exam-2 暂时缺失，不能从去重集合里删除。
        LearningNotificationPrefs.mergeSeen(
            store,
            listOf(
                TodoTask(id = "hw-1", type = "作业", title = "作业一"),
                TodoTask(id = "notice-3", type = "通知", title = "通知三"),
            ),
        )

        assertEquals(
            setOf("hw-1", "exam-2", "notice-3"),
            LearningNotificationPrefs.loadSeen(store),
        )
        // 恢复完整拉取后，exam-2 不应被再次当成新待办。
        assertEquals(
            emptyList<String>(),
            LearningNotificationPrefs.newTasks(
                old + TodoTask(id = "notice-3", type = "通知", title = "通知三"),
                LearningNotificationPrefs.loadSeen(store).orEmpty(),
            ).map { it.id },
        )
    }
}
