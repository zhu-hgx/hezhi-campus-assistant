package com.hezhi.assistant

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.lifecycle.viewmodel.compose.viewModel
import com.fengkao.timetable.SfKeepAliveScheduler
import com.hezhi.assistant.ui.HezhiApp
import com.hezhi.assistant.ui.theme.HezhiTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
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
                HezhiApp(viewModel)
            }
        }
    }

    override fun onResume() {
        super.onResume()
        runCatching { SfKeepAliveScheduler.touchIfNeeded(this) }
        com.hezhi.assistant.widget.WidgetUpdater.requestUpdateAll(this)
    }
}
