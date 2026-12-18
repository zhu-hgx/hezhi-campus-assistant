package com.hezhi.assistant.widget

import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Context
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

object WidgetUpdater {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    fun requestUpdateAll(context: Context) {
        val app = context.applicationContext
        scope.launch { runCatching { updateAll(app) } }
    }

    fun updateAll(context: Context) {
        val mgr = AppWidgetManager.getInstance(context) ?: return
        val snap = WidgetData.load(context)

        val ids2x2 = mgr.getAppWidgetIds(ComponentName(context, WidgetSchedule2x2Provider::class.java))
        if (ids2x2.isNotEmpty()) {
            val views = WidgetRenderer.renderSchedule2x2(context, snap)
            ids2x2.forEach { mgr.updateAppWidget(it, views) }
        }
        val ids4x2 = mgr.getAppWidgetIds(ComponentName(context, WidgetSchedule4x2Provider::class.java))
        if (ids4x2.isNotEmpty()) {
            val views = WidgetRenderer.renderSchedule4x2(context, snap)
            ids4x2.forEach { mgr.updateAppWidget(it, views) }
        }
        WidgetAlarm.scheduleNext(context, snap)
    }
}
