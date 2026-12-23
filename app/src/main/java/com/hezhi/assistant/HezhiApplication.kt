package com.hezhi.assistant

import android.app.Application
import com.fengkao.timetable.SfKeepAliveScheduler
import com.fengkao.timetable.data.pickup.PickupGraph
import com.fengkao.timetable.util.AppLog
import com.hezhi.assistant.diagnostics.DiagLog
import com.hezhi.assistant.learning.SessionStore

class HezhiApplication : Application() {
    override fun onCreate() {
        super.onCreate()
        SessionStore.init(this)
        DiagLog.init(this)
        AppLog.init(this)
        PickupGraph.init(this)
        // 读取加密凭据/初始化 WorkManager 放到后台，避免拖慢冷启动；
        // 保活只是顺丰登录后的增强项，失败不应影响主界面启动。
        com.hezhi.assistant.notify.ClassReminders.rescheduleSoon(this)
        com.hezhi.assistant.widget.WidgetUpdater.requestUpdateAll(this)
        Thread {
            runCatching { SfKeepAliveScheduler.ensure(this) }
            runCatching { com.hezhi.assistant.notify.LearningNotificationScheduler.ensure(this) }
        }.start()
    }
}
