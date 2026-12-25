package com.hezhi.assistant.widget

import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

abstract class BaseWidgetProvider : AppWidgetProvider() {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun onUpdate(context: Context, appWidgetManager: AppWidgetManager, appWidgetIds: IntArray) {
        refresh(context)
    }

    override fun onAppWidgetOptionsChanged(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetId: Int,
        newOptions: android.os.Bundle,
    ) {
        refresh(context)
    }

    override fun onEnabled(context: Context) {
        refresh(context)
    }

    override fun onReceive(context: Context, intent: Intent) {
        when (intent.action) {
            WidgetAlarm.ACTION_TICK,
            Intent.ACTION_BOOT_COMPLETED,
            Intent.ACTION_TIME_CHANGED,
            Intent.ACTION_DATE_CHANGED,
            Intent.ACTION_TIMEZONE_CHANGED,
            -> refresh(context)
            else -> super.onReceive(context, intent)
        }
    }

    override fun onDisabled(context: Context) {
        if (!anyBound(context)) WidgetAlarm.cancel(context)
    }

    private fun refresh(context: Context) {
        val result = goAsync()
        val app = context.applicationContext
        scope.launch {
            try {
                WidgetUpdater.updateAll(app)
            } finally {
                result.finish()
            }
        }
    }

    companion object {
        val ALL_PROVIDERS: List<Class<out AppWidgetProvider>> = listOf(
            WidgetSchedule2x2Provider::class.java,
            WidgetSchedule4x2Provider::class.java,
            WidgetNextClass2x1Provider::class.java,
            WidgetDaySummary4x1Provider::class.java,
            WidgetQuickActions4x2Provider::class.java,
        )

        fun anyBound(context: Context): Boolean {
            val mgr = AppWidgetManager.getInstance(context) ?: return false
            return ALL_PROVIDERS.any { cls ->
                mgr.getAppWidgetIds(ComponentName(context, cls)).isNotEmpty()
            }
        }
    }
}

/** 课表 2×2：下节课 / 明日预告 */
class WidgetSchedule2x2Provider : BaseWidgetProvider()

/** 课表 4×2：双行课程 / 明日预告 */
class WidgetSchedule4x2Provider : BaseWidgetProvider()

/** 下一节课 2×1：正在上课 / 下一节 / 明日预告 */
class WidgetNextClass2x1Provider : BaseWidgetProvider()

/** 今日概览 4×1：今日课程节数与下一节 */
class WidgetDaySummary4x1Provider : BaseWidgetProvider()

/** 常用功能 4×2：课程信息 + 二维码支付 / 洗衣机扫码 / 身份码。 */
class WidgetQuickActions4x2Provider : BaseWidgetProvider()
