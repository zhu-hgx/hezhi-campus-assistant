package com.hezhi.assistant.system

import android.Manifest
import android.app.Activity
import android.app.AlarmManager
import android.app.NotificationManager
import android.content.ComponentName
import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.PowerManager
import android.provider.Settings
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.fengkao.timetable.data.pickup.sms.CainiaoNotificationListenerService
import com.hezhi.assistant.widget.WidgetPinSupport
import com.hezhi.assistant.widget.WidgetVendor

/**
 * 首次设置 / 权限引导用到的系统状态检测与设置页跳转。
 *
 * 国产 ROM 的自启动入口没有统一 API，且不同系统版本组件名会变化，
 * 这里按品牌准备多组候选，逐个尝试，全部失败时由调用方退回应用信息页。
 */
object SystemPermissionSupport {

    fun notificationsEnabled(context: Context): Boolean {
        val runtimeGranted = Build.VERSION.SDK_INT < 33 ||
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS,
            ) == PackageManager.PERMISSION_GRANTED
        return runtimeGranted && NotificationManagerCompat.from(context).areNotificationsEnabled()
    }

    fun exactAlarmEnabled(context: Context): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) return true
        val manager = context.getSystemService(AlarmManager::class.java) ?: return false
        return manager.canScheduleExactAlarms()
    }

    fun smsPermissionGranted(context: Context): Boolean =
        ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.READ_SMS,
        ) == PackageManager.PERMISSION_GRANTED

    fun notificationListenerEnabled(context: Context): Boolean =
        CainiaoNotificationListenerService.isEnabled(context)

    fun batteryOptimizationIgnored(context: Context): Boolean =
        context.getSystemService(PowerManager::class.java)
            ?.isIgnoringBatteryOptimizations(context.packageName) == true

    fun liveActivitySupported(): Boolean = Build.VERSION.SDK_INT >= 36

    fun liveActivityEnabled(context: Context): Boolean {
        if (Build.VERSION.SDK_INT < 36) return false
        val manager = context.getSystemService(NotificationManager::class.java) ?: return false
        return manager.canPostPromotedNotifications()
    }

    fun openNotificationSettings(context: Context): Boolean {
        val intent = Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS)
            .putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
        return context.launchSystemIntent(intent) || openAppDetails(context)
    }

    fun openExactAlarmSettings(context: Context): Boolean {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val intent = Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM)
                .setData(Uri.parse("package:${context.packageName}"))
            if (context.launchSystemIntent(intent)) return true
        }
        return openAppDetails(context)
    }

    fun openNotificationListenerSettings(context: Context): Boolean {
        val intent = Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS)
        return context.launchSystemIntent(intent) || openAppDetails(context)
    }

    fun openLiveActivitySettings(context: Context): Boolean {
        if (Build.VERSION.SDK_INT >= 36) {
            val intent = Intent(Settings.ACTION_APP_NOTIFICATION_PROMOTION_SETTINGS)
                .putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
            if (context.launchSystemIntent(intent)) return true
        }
        return openNotificationSettings(context)
    }

    fun openBatteryOptimizationSettings(context: Context): Boolean {
        val direct = Intent(
            Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS,
            Uri.parse("package:${context.packageName}"),
        )
        if (context.launchSystemIntent(direct)) return true
        val list = Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS)
        return context.launchSystemIntent(list) || openAppDetails(context)
    }

    /**
     * 打开各品牌的自启动 / 应用启动管理页面。
     * 该接口不存在公开 API，也无法可靠读取当前是否已开启；返回 false 表示本机没有可匹配入口。
     */
    fun openAutoStartSettings(context: Context): Boolean {
        for (intent in autoStartIntents(context)) {
            if (context.launchSystemIntent(intent)) return true
        }
        return false
    }

    fun openAppDetails(context: Context): Boolean {
        val intent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS)
            .setData(Uri.parse("package:${context.packageName}"))
        return context.launchSystemIntent(intent)
    }

    private fun autoStartIntents(context: Context): List<Intent> {
        val xiaomi = listOf(
            component(
                "com.miui.securitycenter",
                "com.miui.permcenter.autostart.AutoStartManagementActivity",
            ),
        )
        // ColorOS / Realme UI / 较新的 OnePlus 系统
        val colorOs = listOf(
            component(
                "com.oplus.battery",
                "com.oplus.startupapp.view.StartupAppListActivity",
            ),
            component(
                "com.oplus.battery",
                "com.oplus.startupapp.view.OptimizationAutoStartActivity",
            ),
            component(
                "com.coloros.safecenter",
                "com.coloros.safecenter.permission.startup.StartupAppListActivity",
            ),
            component(
                "com.coloros.safecenter",
                "com.coloros.safecenter.startupapp.StartupAppListActivity",
            ),
            component(
                "com.oplus.safecenter",
                "com.oplus.safecenter.permission.startup.StartupAppListActivity",
            ),
            component(
                "com.oplus.safecenter",
                "com.oplus.safecenter.startupapp.StartupAppListActivity",
            ),
            component(
                "com.oplus.safe",
                "com.oplus.safe.permission.startup.StartupAppListActivity",
            ),
            component(
                "com.oppo.safe",
                "com.oppo.safe.permission.startup.StartupAppListActivity",
            ),
            component(
                "com.oneplus.security",
                "com.oneplus.security.chainlaunch.view.ChainLaunchAppListActivity",
            ),
        )
        val huawei = listOf(
            component(
                "com.huawei.systemmanager",
                "com.huawei.systemmanager.startupmgr.ui.StartupNormalAppListActivity",
            ),
            component(
                "com.huawei.systemmanager",
                "com.huawei.systemmanager.startupmgr.ui.StartupAppListActivity",
            ),
            component(
                "com.huawei.systemmanager",
                "com.huawei.systemmanager.appcontrol.activity.StartupAppControlActivity",
            ),
            component(
                "com.huawei.systemmanager",
                "com.huawei.systemmanager.optimize.process.ProtectActivity",
            ),
        )
        val honor = listOf(
            component(
                "com.hihonor.systemmanager",
                "com.hihonor.systemmanager.startupmgr.ui.StartupNormalAppListActivity",
            ),
            component(
                "com.hihonor.systemmanager",
                "com.hihonor.systemmanager.startupmgr.ui.StartupAppListActivity",
            ),
            component(
                "com.hihonor.systemmanager",
                "com.hihonor.systemmanager.appcontrol.activity.StartupAppControlActivity",
            ),
            component(
                "com.hihonor.systemmanager",
                "com.hihonor.systemmanager.optimize.process.ProtectActivity",
            ),
        )
        val vivo = listOf(
            component(
                "com.iqoo.secure",
                "com.iqoo.secure.safeguard.PurviewTabActivity",
            ),
            component(
                "com.iqoo.secure",
                "com.iqoo.secure.ui.phoneoptimize.AddWhiteListActivity",
            ),
            component(
                "com.iqoo.secure",
                "com.iqoo.secure.ui.phoneoptimize.BgStartUpManager",
            ),
            component(
                "com.vivo.permissionmanager",
                "com.vivo.permissionmanager.activity.BgStartUpManagerActivity",
            ),
        )
        val samsung = listOf(
            component(
                "com.samsung.android.lool",
                "com.samsung.android.lool.activity.SmartManagerActivity",
            ),
        )
        val meizu = listOf(
            component(
                "com.meizu.safe",
                "com.meizu.safe.permission.SmartBGActivity",
            ),
        )
        val lenovo = listOf(
            component(
                "com.lenovo.security",
                "com.lenovo.security.onekeyclean.OneKeyCleanActivity",
            ),
            component(
                "com.letv.android.manager",
                "com.letv.android.manager.PermissionManagerActivity",
            ),
        )
        val asus = listOf(
            component(
                "com.asus.mobilemanager",
                "com.asus.mobilemanager.autostart.AutoStartActivity",
            ),
        )
        return when (WidgetPinSupport.vendor(context)) {
            WidgetVendor.XIAOMI -> xiaomi
            WidgetVendor.OPPO -> colorOs
            WidgetVendor.VIVO -> vivo
            WidgetVendor.HONOR -> honor + huawei
            WidgetVendor.HUAWEI -> huawei + honor
            WidgetVendor.SAMSUNG -> samsung
            WidgetVendor.OTHER -> xiaomi + colorOs + huawei + honor + vivo + samsung + meizu + lenovo + asus
        }
    }

    private fun component(packageName: String, className: String): Intent =
        Intent().setComponent(ComponentName(packageName, className))

    private fun Context.launchSystemIntent(intent: Intent): Boolean {
        val safeIntent = Intent(intent)
        if (findActivity() == null) {
            safeIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        return runCatching {
            startActivity(safeIntent)
            true
        }.getOrDefault(false)
    }

    private tailrec fun Context.findActivity(): Activity? = when (this) {
        is Activity -> this
        is ContextWrapper -> baseContext.findActivity()
        else -> null
    }
}
