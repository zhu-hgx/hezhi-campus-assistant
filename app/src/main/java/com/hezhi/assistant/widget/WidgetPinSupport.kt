package com.hezhi.assistant.widget

import android.app.Activity
import android.app.AppOpsManager
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.Process
import android.provider.Settings
import android.widget.RemoteViews

/** 常见国产桌面系统和通用 Android 桌面的区分，仅用于提供更准确的添加指引。 */
enum class WidgetVendor(val label: String) {
    XIAOMI("小米 / Redmi · MIUI / HyperOS"),
    OPPO("OPPO / OnePlus / realme · ColorOS"),
    VIVO("vivo / iQOO · OriginOS / Funtouch OS"),
    HONOR("荣耀 · MagicOS"),
    HUAWEI("华为 · HarmonyOS / EMUI"),
    SAMSUNG("三星 · One UI"),
    OTHER("Android 桌面"),
}

enum class ShortcutPermissionState {
    GRANTED,
    DENIED,
    UNKNOWN,
}

/**
 * 桌面小部件添加的跨厂商兼容层。
 *
 * - 首选系统原生 [AppWidgetManager.requestPinAppWidget]；
 * - 小米/Redmi 在桌面快捷方式权限未开启时会静默失败，这里额外检测 MIUI app-op 并引导到授权页；
 * - OPPO、vivo、荣耀、华为、三星等桌面若不支持原生弹窗或被系统拦截，则展示对应桌面的手动添加路径。
 */
object WidgetPinSupport {
    private const val MIUI_OP_INSTALL_SHORTCUT = 10017

    fun vendor(context: Context): WidgetVendor {
        val brand = Build.BRAND.orEmpty()
        val manufacturer = Build.MANUFACTURER.orEmpty()
        val miui = readSystemProperty("ro.miui.ui.version.name").orEmpty().isNotBlank() ||
            readSystemProperty("ro.mi.os.version.name").orEmpty().isNotBlank()
        if (
            manufacturer.equals("Xiaomi", ignoreCase = true) ||
            brand.equals("Xiaomi", ignoreCase = true) ||
            brand.equals("Redmi", ignoreCase = true) ||
            brand.equals("POCO", ignoreCase = true) ||
            miui
        ) {
            return WidgetVendor.XIAOMI
        }

        val colorOs = readSystemProperty("ro.build.version.opporom").orEmpty().isNotBlank() ||
            readSystemProperty("ro.build.version.oplusrom").orEmpty().isNotBlank() ||
            readSystemProperty("ro.build.version.realme").orEmpty().isNotBlank()
        if (
            manufacturer.equals("OPPO", ignoreCase = true) ||
            manufacturer.equals("OnePlus", ignoreCase = true) ||
            manufacturer.equals("realme", ignoreCase = true) ||
            brand.equals("OPPO", ignoreCase = true) ||
            brand.equals("OnePlus", ignoreCase = true) ||
            brand.equals("realme", ignoreCase = true) ||
            colorOs
        ) {
            return WidgetVendor.OPPO
        }

        val originOs = readSystemProperty("ro.vivo.os.version").orEmpty().isNotBlank() ||
            readSystemProperty("ro.vivo.os.name").orEmpty().isNotBlank() ||
            readSystemProperty("ro.build.version.origin").orEmpty().isNotBlank()
        if (
            manufacturer.equals("vivo", ignoreCase = true) ||
            brand.equals("vivo", ignoreCase = true) ||
            brand.equals("iQOO", ignoreCase = true) ||
            originOs
        ) {
            return WidgetVendor.VIVO
        }

        val magicOs = readSystemProperty("ro.build.version.magic").orEmpty().isNotBlank()
        if (
            manufacturer.equals("HONOR", ignoreCase = true) ||
            brand.equals("HONOR", ignoreCase = true) ||
            magicOs
        ) {
            return WidgetVendor.HONOR
        }

        val emui = readSystemProperty("ro.build.version.emui").orEmpty().isNotBlank() ||
            readSystemProperty("ro.build.version.harmony").orEmpty().isNotBlank()
        if (
            manufacturer.equals("HUAWEI", ignoreCase = true) ||
            brand.equals("HUAWEI", ignoreCase = true) ||
            emui
        ) {
            return WidgetVendor.HUAWEI
        }

        if (
            manufacturer.equals("samsung", ignoreCase = true) ||
            brand.equals("samsung", ignoreCase = true)
        ) {
            return WidgetVendor.SAMSUNG
        }
        return WidgetVendor.OTHER
    }

    fun checkXiaomiShortcutPermission(context: Context): ShortcutPermissionState {
        if (vendor(context) != WidgetVendor.XIAOMI) return ShortcutPermissionState.GRANTED
        return runCatching {
            val manager = context.getSystemService(Context.APP_OPS_SERVICE) as? AppOpsManager
                ?: return@runCatching ShortcutPermissionState.UNKNOWN
            val method = AppOpsManager::class.java.getMethod(
                "checkOpNoThrow",
                Int::class.javaPrimitiveType,
                Int::class.javaPrimitiveType,
                String::class.java,
            )
            val mode = method.invoke(
                manager,
                MIUI_OP_INSTALL_SHORTCUT,
                Process.myUid(),
                context.packageName,
            ) as Int
            if (mode == AppOpsManager.MODE_ALLOWED) {
                ShortcutPermissionState.GRANTED
            } else {
                ShortcutPermissionState.DENIED
            }
        }.getOrDefault(ShortcutPermissionState.UNKNOWN)
    }

    fun openXiaomiShortcutSettings(context: Context): Boolean {
        val candidates = listOf(
            Intent("miui.intent.action.APP_PERM_EDITOR").apply {
                setClassName(
                    "com.miui.securitycenter",
                    "com.miui.permcenter.permissions.PermissionsEditorActivity",
                )
                putExtra("extra_pkgname", context.packageName)
            },
            Intent("miui.intent.action.APP_PERM_EDITOR").apply {
                putExtra("extra_pkgname", context.packageName)
            },
            Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                data = Uri.fromParts("package", context.packageName, null)
            },
        )
        for (intent in candidates) {
            if (context !is Activity) {
                intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            val launched = runCatching {
                context.startActivity(intent)
                true
            }.getOrDefault(false)
            if (launched) return true
        }
        return false
    }

    fun openAppDetails(context: Context) {
        val intent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
            data = Uri.fromParts("package", context.packageName, null)
            if (context !is Activity) addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        runCatching { context.startActivity(intent) }
    }

    fun requestPin(
        context: Context,
        provider: Class<out AppWidgetProvider>,
        preview: RemoteViews? = null,
    ): Boolean {
        val manager = context.getSystemService(AppWidgetManager::class.java) ?: return false
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O || !manager.isRequestPinAppWidgetSupported) {
            return false
        }
        val extras = preview?.let {
            Bundle().apply {
                putParcelable(AppWidgetManager.EXTRA_APPWIDGET_PREVIEW, it)
            }
        }
        return runCatching {
            manager.requestPinAppWidget(ComponentName(context, provider), extras, null)
        }.getOrDefault(false)
    }

    /** 当前设备桌面不支持应用内弹窗或被系统拦截时，给用户一份可直接照做的手动路径。 */
    fun manualGuide(context: Context): String {
        val steps = when (vendor(context)) {
            WidgetVendor.XIAOMI ->
                "1. 若系统提示，请先开启「桌面快捷方式」权限；也可以到 设置 → 应用设置 → 合职助手 → 权限 → 桌面快捷方式 中开启。\n" +
                    "2. 返回桌面，长按空白处或双指捏合 → 添加小部件 → 找到「合职助手」。"
            WidgetVendor.OPPO ->
                "1. 返回桌面，长按空白处或双指捏合 → 小部件 / 卡片 → 找到「合职助手」。\n" +
                    "2. 如果桌面没有出现入口，请在应用权限中检查「桌面快捷方式」权限，允许后重试。"
            WidgetVendor.VIVO ->
                "1. 返回桌面，长按空白处或双指捏合 → 小部件 / 原子组件 → 找到「合职助手」。\n" +
                    "2. 部分系统版本需要允许创建桌面快捷方式，权限开启后重试。"
            WidgetVendor.HONOR ->
                "1. 返回桌面，长按空白处或双指捏合 → 小部件 / 卡片 / 服务卡片 → 找到「合职助手」。\n" +
                    "2. 如果系统提示权限不足，请允许后重试，或改用桌面编辑模式添加。"
            WidgetVendor.HUAWEI ->
                "1. 返回桌面，长按空白处或双指捏合 → 服务卡片 / 小部件 → 找到「合职助手」。\n" +
                    "2. 如系统限制添加，请在权限设置中允许创建桌面快捷方式后重试。"
            WidgetVendor.SAMSUNG ->
                "1. 返回桌面，长按空白处 → 小组件 → 找到「合职助手」。\n" +
                    "2. 拖放到桌面后即可使用。"
            WidgetVendor.OTHER ->
                "1. 返回桌面，长按空白处或双指捏合，进入小部件 / 小组件 / 卡片入口。\n" +
                    "2. 搜索或找到「合职助手」，把需要的尺寸拖到桌面。"
        }
        return "当前桌面：${vendor(context).label}\n\n$steps\n\n不同系统版本的入口名称可能略有不同。"
    }

    private fun readSystemProperty(name: String): String? = runCatching {
        val clazz = Class.forName("android.os.SystemProperties")
        val getter = clazz.getMethod("get", String::class.java)
        (getter.invoke(null, name) as? String)?.takeIf { it.isNotBlank() }
    }.getOrNull()
}
