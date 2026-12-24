package com.hezhi.assistant.notify

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import com.hezhi.assistant.MainActivity
import com.hezhi.assistant.R
import com.hezhi.assistant.data.TodoTask
import com.hezhi.assistant.system.SystemPermissionSupport

/**
 * 学习通新待办的本地通知。
 *
 * 由 WorkManager 大约每 30 分钟检查一次；只有发现新任务时才由本机发出通知。
 */
object LearningNotifications {
    private const val CHANNEL_ID = "learning_todo_updates"
    private const val NOTIFICATION_ID = 8431

    fun notificationsAllowed(context: Context): Boolean =
        SystemPermissionSupport.notificationsEnabled(context)

    fun ensureChannel(context: Context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val manager = context.getSystemService(NotificationManager::class.java) ?: return
        if (manager.getNotificationChannel(CHANNEL_ID) == null) {
            manager.createNotificationChannel(
                NotificationChannel(
                    CHANNEL_ID,
                    "学习通新待办",
                    NotificationManager.IMPORTANCE_HIGH,
                ).apply {
                    description = "约每 30 分钟检查一次学习通，发现新作业、考试、签到或通知时提醒"
                    setShowBadge(true)
                },
            )
        }
    }

    fun postNewTasks(context: Context, tasks: List<TodoTask>) {
        if (tasks.isEmpty() || !notificationsAllowed(context)) return
        ensureChannel(context)
        val lines = tasks.take(5).map { "${it.type} · ${it.title}" }
        if (lines.isEmpty()) return
        val title = if (tasks.size == 1) {
            "学习通有新${tasks.first().type}"
        } else {
            "学习通有 ${tasks.size} 个新待办"
        }
        val open = PendingIntent.getActivity(
            context,
            8433,
            Intent(context, MainActivity::class.java)
                .putExtra(MainActivity.EXTRA_OPEN_TAB, 1)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )
        val inbox = NotificationCompat.InboxStyle()
            .setBigContentTitle(title)
        lines.forEach { inbox.addLine("• $it") }
        if (tasks.size > lines.size) {
            inbox.setSummaryText("还有 ${tasks.size - lines.size} 项")
        } else {
            inbox.setSummaryText("共 ${tasks.size} 项")
        }
        val builder = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_stat_learning)
            .setContentTitle(title)
            .setContentText(lines.first())
            .setStyle(inbox)
            .setNumber(tasks.size)
            .setCategory(NotificationCompat.CATEGORY_REMINDER)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .setContentIntent(open)
            .setOnlyAlertOnce(false)
        runCatching { NotificationManagerCompat.from(context).notify(NOTIFICATION_ID, builder.build()) }
    }

    fun cancel(context: Context) {
        runCatching { NotificationManagerCompat.from(context).cancel(NOTIFICATION_ID) }
    }
}
