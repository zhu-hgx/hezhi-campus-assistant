package com.hezhi.assistant.widget

import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import com.hezhi.assistant.MainActivity

/** 小组件点击：直接回到合职助手课程表页。 */
object WidgetClicks {
    private const val RC_OPEN_APP = 1001
    private val FLAGS = PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT

    fun openApp(context: Context): PendingIntent =
        PendingIntent.getActivity(
            context,
            RC_OPEN_APP,
            Intent(context, MainActivity::class.java)
                .setAction(Intent.ACTION_MAIN)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
            FLAGS,
        )
}
