package com.hezhi.assistant.learning

import com.hezhi.assistant.data.LocalStore
import com.hezhi.assistant.data.TodoTask

/**
 * 学习通本地通知的设置与去重记录。
 *
 * 只保存"上次看到过哪些待办 ID"以及用户已读的通知 ID，不缓存待办正文。
 * 从未建立过基线时返回 null，首次检查只记录当前列表、不弹旧通知。
 */
internal object LearningNotificationPrefs {
    const val KEY_ENABLED = "learning_notify_enabled"
    const val KEY_SEEN = "learning_notify_seen_ids"
    const val KEY_READ_NOTICES = "learning_read_notice_tasks"
    private const val SEEN_PREFIX = "v1:"
    private const val MAX_SEEN = 500

    fun enabled(store: LocalStore): Boolean = store.loadSetting(KEY_ENABLED) == "1"

    fun loadSeen(store: LocalStore): Set<String>? {
        val raw = store.loadSetting(KEY_SEEN) ?: return null
        if (!raw.startsWith(SEEN_PREFIX)) return null
        return raw.removePrefix(SEEN_PREFIX)
            .split(',')
            .asSequence()
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .toSet()
    }

    fun saveSeen(store: LocalStore, tasks: List<TodoTask>) {
        val ids = tasks.asSequence()
            .map { it.id }
            .distinct()
            .take(MAX_SEEN)
            .joinToString(",")
        store.saveSetting(KEY_SEEN, SEEN_PREFIX + ids)
    }

    /**
     * 部分课程拉取失败时只增不减：保留旧 ID，避免恢复网络后把漏掉的
     * 待办误判成“新待办”而重复提醒。
     */
    fun mergeSeen(store: LocalStore, tasks: List<TodoTask>) {
        val previous = loadSeen(store).orEmpty()
        val ids = (tasks.map { it.id } + previous)
            .distinct()
            .take(MAX_SEEN)
            .joinToString(",")
        store.saveSetting(KEY_SEEN, SEEN_PREFIX + ids)
    }

    fun clearSeen(store: LocalStore) {
        store.saveSetting(KEY_SEEN, null)
    }

    fun newTasks(tasks: List<TodoTask>, seen: Set<String>): List<TodoTask> =
        tasks.filter { it.id !in seen }

    fun readNoticeIds(store: LocalStore): Set<String> =
        store.loadSetting(KEY_READ_NOTICES).orEmpty()
            .split(',')
            .asSequence()
            .map { it.trim() }
            .filter { it.isNotBlank() }
            .toSet()
}
