package com.hezhi.assistant.notify

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import com.fengkao.timetable.data.pickup.sms.SmsCodeExtractor
import com.hezhi.assistant.MainActivity
import com.hezhi.assistant.R
import com.hezhi.assistant.SettingsKeys
import com.hezhi.assistant.data.LocalStore
import com.hezhi.assistant.system.SystemPermissionSupport
import java.io.File

/**
 * 通知栏识别到新取件码后，再生成一条本应用自己的本地通知。
 *
 * 只在取件码监听服务里确认是新条目后调用；不读短信、不上传。
 */
object PickupCodeNotifier {
    private const val CHANNEL_ID = "pickup_code_updates"
    private const val ID_BASE = 8600

    fun notify(context: Context, item: SmsCodeExtractor.SmsPickup) {
        if (!SystemPermissionSupport.notificationsEnabled(context)) return
        val store = LocalStore(File(context.filesDir, "store"))
        if (store.loadSetting(SettingsKeys.PICKUP_NOTIFY) == "0") return
        ensureChannel(context)
        val detail = listOf(item.carrier, item.station)
            .filter { it.isNotBlank() }
            .joinToString(" · ")
            .ifBlank { "点击查看取件信息" }
        val open = PendingIntent.getActivity(
            context,
            8434,
            Intent(context, MainActivity::class.java)
                .putExtra(MainActivity.EXTRA_OPEN_TAB, 2)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )
        val body = buildString {
            append(detail)
            if (item.content.isNotBlank()) {
                append("\n")
                append(item.content.take(160))
            }
        }
        val builder = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_stat_pickup)
            .setContentTitle("取件码：${item.code}")
            .setContentText(detail)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setCategory(NotificationCompat.CATEGORY_REMINDER)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .setContentIntent(open)
            .setWhen(item.receivedAt)
        val id = ID_BASE + (item.id.hashCode() and 0xFFFF)
        runCatching { NotificationManagerCompat.from(context).notify(id, builder.build()) }
    }

    private fun ensureChannel(context: Context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val manager = context.getSystemService(NotificationManager::class.java) ?: return
        if (manager.getNotificationChannel(CHANNEL_ID) == null) {
            manager.createNotificationChannel(
                NotificationChannel(
                    CHANNEL_ID,
                    "取件码提醒",
                    NotificationManager.IMPORTANCE_HIGH,
                ).apply {
                    description = "识别到快递通知中的新取件码时提醒"
                    setShowBadge(true)
                },
            )
        }
    }

    fun cancelAll(context: Context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.M) return
        val manager = context.getSystemService(NotificationManager::class.java) ?: return
        manager.activeNotifications
            .filter { it.notification.channelId == CHANNEL_ID }
            .forEach { runCatching { manager.cancel(it.key, it.id) } }
    }
}
