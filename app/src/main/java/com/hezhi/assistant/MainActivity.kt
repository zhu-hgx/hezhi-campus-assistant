package com.hezhi.assistant

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.mutableStateOf
import androidx.lifecycle.viewmodel.compose.viewModel
import com.fengkao.timetable.SfKeepAliveScheduler
import com.hezhi.assistant.ui.HezhiApp
import com.hezhi.assistant.ui.QuickActionRequest
import com.hezhi.assistant.ui.TabRequest
import com.hezhi.assistant.ui.theme.HezhiAppearance
import com.hezhi.assistant.ui.theme.HezhiTheme

class MainActivity : ComponentActivity() {
    private val tabRequest = mutableStateOf<TabRequest?>(null)
    private val quickActionRequest = mutableStateOf<QuickActionRequest?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        tabRequest.value = intent.toTabRequest()
        quickActionRequest.value = intent.toQuickActionRequest()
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
            val dark = HezhiAppearance.darkMode
            SideEffect {
                enableEdgeToEdge(
                    statusBarStyle = if (dark) {
                        SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
                    } else {
                        SystemBarStyle.light(
                            android.graphics.Color.TRANSPARENT,
                            android.graphics.Color.TRANSPARENT,
                        )
                    },
                    navigationBarStyle = if (dark) {
                        SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
                    } else {
                        SystemBarStyle.light(
                            android.graphics.Color.TRANSPARENT,
                            android.graphics.Color.TRANSPARENT,
                        )
                    },
                )
            }
            HezhiTheme {
                val viewModel: MainViewModel = viewModel()
                HezhiApp(
                    viewModel,
                    tabRequest = tabRequest.value,
                    quickActionRequest = quickActionRequest.value,
                )
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        tabRequest.value = intent.toTabRequest()
        quickActionRequest.value = intent.toQuickActionRequest()
    }

    override fun onResume() {
        super.onResume()
        runCatching { SfKeepAliveScheduler.touchIfNeeded(this) }
        com.hezhi.assistant.widget.WidgetUpdater.requestUpdateAll(this)
        // 回到前台时立即校正通知栏倒计时，不依赖后台闹钟的下一次触发。
        com.hezhi.assistant.notify.ClassReminders.rescheduleSoon(this)
    }

    private fun Intent.toTabRequest(): TabRequest? {
        val raw = extras?.get(EXTRA_OPEN_TAB) ?: return null
        val tab = when (raw) {
            is Number -> raw.toInt()
            is String -> raw.toIntOrNull()
            else -> null
        } ?: return null
        return TabRequest(tab, System.nanoTime())
    }

    private fun Intent.toQuickActionRequest(): QuickActionRequest? {
        val action = getStringExtra(EXTRA_QUICK_ACTION)?.takeIf { it.isNotBlank() } ?: return null
        return QuickActionRequest(action, System.nanoTime())
    }

    companion object {
        const val EXTRA_OPEN_TAB = "open_tab"
        const val EXTRA_QUICK_ACTION = "quick_action"
    }
}
