package com.hezhi.assistant.notify

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.hezhi.assistant.data.LocalStore
import com.hezhi.assistant.diagnostics.DiagLog
import com.hezhi.assistant.learning.ChaoxingApi
import com.hezhi.assistant.learning.LearningNotificationPrefs
import com.hezhi.assistant.learning.SessionStore
import com.hezhi.assistant.learning.filterLocalReadNotices
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

/**
 * 系统定时唤醒后只读检查学习通待办。
 *
 * 第一次成功检查只建立基线，不把已有待办当成新消息通知；
 * 之后仅对新增待办发一条本地通知。
 */
class LearningNotificationWorker(
    context: Context,
    params: WorkerParameters,
) : CoroutineWorker(context, params) {

    override suspend fun doWork(): Result = withContext(Dispatchers.IO) {
        val app = applicationContext
        val store = LocalStore(File(app.filesDir, "store"))
        try {
            if (!LearningNotificationPrefs.enabled(store)) return@withContext Result.success()
            if (SessionStore.mode() != SessionStore.MODE_REAL || !SessionStore.hasCookies()) {
                return@withContext Result.success()
            }
            if (!LearningNotifications.notificationsAllowed(app)) return@withContext Result.success()

            val fetched = ChaoxingApi(app).fetchTodos()
            val visible = filterLocalReadNotices(
                fetched.tasks,
                LearningNotificationPrefs.readNoticeIds(store),
            )
            val seen = LearningNotificationPrefs.loadSeen(store)
            if (seen == null) {
                LearningNotificationPrefs.saveSeen(store, visible)
                DiagLog.record("学习通通知", "首次检查建立基线，共 ${visible.size} 项")
                return@withContext Result.success()
            }
            val fresh = LearningNotificationPrefs.newTasks(visible, seen)
            LearningNotificationPrefs.saveSeen(store, visible)
            if (fresh.isNotEmpty()) {
                LearningNotifications.postNewTasks(app, fresh)
                DiagLog.record("学习通通知", "发现 ${fresh.size} 项新待办并生成本地通知")
            }
            Result.success()
        } catch (e: Exception) {
            DiagLog.record("学习通通知", "定时检查失败：${e.message ?: e.javaClass.simpleName}")
            Result.success()
        }
    }
}
