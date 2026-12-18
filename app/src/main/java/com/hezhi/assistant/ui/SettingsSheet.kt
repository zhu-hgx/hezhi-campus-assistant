package com.hezhi.assistant.ui

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.hezhi.assistant.MainViewModel
import com.hezhi.assistant.ui.theme.HezhiColors

@Composable
fun SettingsSheet(
    viewModel: MainViewModel,
    onDismiss: () -> Unit,
) {
    val lowDevice by viewModel.lowDeviceMode.collectAsState()
    RevealPageScaffold(title = "设置", onClose = onDismiss) {
            GlassCard {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            "低设备模式",
                            style = MaterialTheme.typography.titleMedium,
                            color = HezhiColors.Ink,
                        )
                        Spacer(Modifier.height(3.dp))
                        Text(
                            "低端机 / 省性能。底栏改为纯色，页面直接切换，去掉阴影和多余动画。功能不变。",
                            style = MaterialTheme.typography.bodySmall,
                            color = HezhiColors.Titanium,
                        )
                    }
                    Switch(
                        checked = lowDevice,
                        onCheckedChange = viewModel::setLowDeviceMode,
                    )
                }
            }
            Spacer(Modifier.height(16.dp))
            Text(
                "自检与诊断",
                style = MaterialTheme.typography.titleMedium,
                color = HezhiColors.Ink,
            )
            Spacer(Modifier.height(8.dp))
            DiagnosticsGroup(viewModel)
        }
}
