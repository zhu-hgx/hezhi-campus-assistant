package com.hezhi.assistant.learning

import com.hezhi.assistant.data.TodoTask

/**
 * 学习通通知型待办在用户打开后本地记为已查看，避免返回时仍挂在待办列表里。
 * 作业/考试任务不参与这个过滤，它们仍以服务端返回的提交状态为准。
 */
fun filterLocalReadNotices(tasks: List<TodoTask>, readIds: Set<String>): List<TodoTask> {
    if (readIds.isEmpty()) return tasks
    return tasks.filterNot { it.id.startsWith("notice-") && it.id in readIds }
}
