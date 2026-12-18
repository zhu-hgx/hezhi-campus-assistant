package com.hezhi.assistant.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material.icons.outlined.Widgets
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import com.hezhi.assistant.MainViewModel
import com.hezhi.assistant.ui.theme.HezhiColors
import com.hezhi.assistant.ui.theme.HezhiPageTokens

@Composable
fun SettingsSheet(
    viewModel: MainViewModel,
    onDismiss: () -> Unit,
    onOpenWidgets: (Offset) -> Unit,
    onOpenLegal: (Offset) -> Unit,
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
            "桌面与说明",
            style = MaterialTheme.typography.titleMedium,
            color = HezhiColors.Ink,
        )
        Spacer(Modifier.height(8.dp))
        GlassCard(contentPadding = PaddingValues(0.dp)) {
            SettingsLinkRow(
                icon = Icons.Outlined.Widgets,
                title = "添加桌面小组件",
                subtitle = "把课表 2×2 / 4×2 添加到桌面，兼容主流手机系统",
                onClick = onOpenWidgets,
            )
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp)
                    .height(1.dp)
                    .background(HezhiColors.Hairline),
            )
            SettingsLinkRow(
                icon = Icons.Outlined.Shield,
                title = "隐私说明与免责声明",
                subtitle = "查看当前内置版本和同意说明",
                onClick = onOpenLegal,
            )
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

@Composable
private fun SettingsLinkRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    onClick: (Offset) -> Unit,
) {
    val origin = rememberOriginHandle()
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .trackOrigin(origin)
            .clickable { onClick(origin.center()) }
            .padding(horizontal = 14.dp, vertical = 13.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .size(36.dp)
                .clip(RoundedCornerShape(11.dp))
                .background(HezhiPageTokens.PrimaryButtonContainer),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = HezhiPageTokens.PrimaryButton,
                modifier = Modifier.size(19.dp),
            )
        }
        Spacer(Modifier.size(11.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = HezhiColors.Ink,
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = HezhiColors.Titanium,
            )
        }
        Icon(
            imageVector = Icons.Rounded.ChevronRight,
            contentDescription = null,
            tint = HezhiColors.Titanium2,
            modifier = Modifier.size(20.dp),
        )
    }
}
