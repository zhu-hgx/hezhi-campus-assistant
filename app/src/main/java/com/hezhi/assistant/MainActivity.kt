package com.hezhi.assistant

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.mutableStateOf
import androidx.lifecycle.viewmodel.compose.viewModel
import com.fengkao.timetable.SfKeepAliveScheduler
import com.hezhi.assistant.ui.HezhiApp
import com.hezhi.assistant.ui.TabRequest
import com.hezhi.assistant.ui.theme.HezhiTheme

class MainActivity : ComponentActivity() {
    private val tabRequest = mutableStateOf<TabRequest?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        tabRequest.value = intent.toTabRequest()
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.light(
                android.graphics.Color.TRANSPARENT,
                android.graphics.Color.TRANSPARENT,
            ),
            navigationBarStyle = SystemBarStyle.light(
                android.graphics.Color.TRANSPARENT,
                android.graphics.Color.TRANSPARENT,
            ),
        )
        setContent {
            HezhiTheme {
                val viewModel: MainViewModel = viewModel()
                HezhiApp(viewModel, tabRequest = tabRequest.value)
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        tabRequest.value = intent.toTabRequest()
    }

    override fun onResume() {
        super.onResume()
        runCatching { SfKeepAliveScheduler.touchIfNeeded(this) }
        com.hezhi.assistant.widget.WidgetUpdater.requestUpdateAll(this)
        // 回到前台时立即校正通知栏倒计时，不依赖后台闹钟的下一次触发。
        com.hezhi.assistant.notify.ClassReminders.rescheduleSoon(this)
    }

    private fun Intent.toTabRequest(): TabRequest? {
        if (!hasExtra(EXTRA_OPEN_TAB)) return null
        return TabRequest(getIntExtra(EXTRA_OPEN_TAB, 0), System.nanoTime())
    }

    companion object {
        const val EXTRA_OPEN_TAB = "open_tab"
    }
}
