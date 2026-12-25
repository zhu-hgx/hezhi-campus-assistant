package com.hezhi.assistant.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material.icons.outlined.Widgets
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import com.hezhi.assistant.MainViewModel
import com.hezhi.assistant.ui.theme.AccentStyle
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
    val darkMode by viewModel.darkMode.collectAsState()
    val accent by viewModel.accentStyle.collectAsState()
    val showOverview by viewModel.showOverview.collectAsState()
    val remind by viewModel.classRemindEnabled.collectAsState()
    val countdown by viewModel.countdownEnabled.collectAsState()
    val learningNotify by viewModel.learningNotifyEnabled.collectAsState()
    val pickupNotify by viewModel.pickupNotifyEnabled.collectAsState()

    RevealPageScaffold(title = "设置", onClose = onDismiss) {
        Text(
            "外观与个性化",
            style = MaterialTheme.typography.titleMedium,
            color = HezhiColors.Ink,
        )
        Spacer(Modifier.height(8.dp))
        GlassCard(contentPadding = PaddingValues(0.dp)) {
            SettingsSwitchRow(
                title = "深色模式",
                subtitle = "夜间或暗光环境使用，切换后立即生效",
                checked = darkMode,
                onChange = viewModel::setDarkMode,
            )
            SettingsDivider()
            SettingsSwitchRow(
                title = "首页显示今日概览",
                subtitle = "在课程表顶部显示今日课程、下一节与学习通待办数量",
                checked = showOverview,
                onChange = viewModel::setShowOverview,
            )
            SettingsDivider()
            SettingsSwitchRow(
                title = "低设备模式",
                subtitle = "低端机 / 省性能：底栏改为纯色，页面直接切换，去掉阴影和多余动画",
                checked = lowDevice,
                onChange = viewModel::setLowDeviceMode,
            )
            SettingsDivider()
            Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 13.dp)) {
                Text(
                    "主题强调色",
                    style = MaterialTheme.typography.titleMedium,
                    color = HezhiColors.Ink,
                )
                Spacer(Modifier.height(3.dp))
                Text(
                    "用于主按钮、选中标签等强调位置",
                    style = MaterialTheme.typography.bodySmall,
                    color = HezhiColors.Titanium,
                )
                Spacer(Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    AccentStyle.entries.forEach { style ->
                        AccentOptionChip(
                            style = style,
                            selected = accent == style,
                            onClick = { viewModel.setAccentStyle(style) },
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
            }
        }

        Spacer(Modifier.height(16.dp))
        Text(
            "通知与提醒",
            style = MaterialTheme.typography.titleMedium,
            color = HezhiColors.Ink,
        )
        Spacer(Modifier.height(8.dp))
        GlassCard(contentPadding = PaddingValues(0.dp)) {
            SettingsSwitchRow(
                title = "课前上课提醒",
                subtitle = "按当前课表在上课前发出提醒",
                checked = remind,
                onChange = viewModel::setClassRemind,
            )
            SettingsDivider()
            SettingsSwitchRow(
                title = "通知栏实时活动",
                subtitle = "上课倒计时上流体云 / 灵动岛；关闭后退回普通提醒",
                checked = countdown,
                onChange = viewModel::setCountdownEnabled,
            )
            SettingsDivider()
            SettingsSwitchRow(
                title = "学习通新待办通知",
                subtitle = "约每 30 分钟由系统定时检查，发现新待办时本地通知",
                checked = learningNotify,
                onChange = viewModel::setLearningNotify,
            )
            SettingsDivider()
            SettingsSwitchRow(
                title = "取件码本地通知",
                subtitle = "开启通知使用权后，识别到快递通知里的新取件码时提醒",
                checked = pickupNotify,
                onChange = viewModel::setPickupNotifyEnabled,
            )
        }
        Spacer(Modifier.height(6.dp))
        Text(
            "本地通知需要系统通知权限；部分机型还需允许自启动或后台运行，否则可能延后或不提醒。",
            style = MaterialTheme.typography.bodySmall,
            color = HezhiColors.Titanium2,
            modifier = Modifier.padding(horizontal = 4.dp),
        )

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
                subtitle = "把常用功能 4×2、课表 2×2 / 4×2 等添加到桌面",
                onClick = onOpenWidgets,
            )
            SettingsDivider()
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
private fun AccentOptionChip(
    style: AccentStyle,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val swatch = when (style) {
        AccentStyle.Blue -> Color(0xFF174B8E)
        AccentStyle.Jade -> Color(0xFF167A58)
        AccentStyle.Amber -> Color(0xFF9A6800)
    }
    Surface(
        onClick = onClick,
        modifier = modifier,
        shape = RoundedCornerShape(50),
        color = if (selected) HezhiPageTokens.PrimaryButtonContainer else HezhiPageTokens.CardBackground,
        contentColor = if (selected) HezhiPageTokens.PrimaryButton else HezhiColors.Titanium,
        border = if (selected) null else BorderStroke(HezhiPageTokens.StrokeWidth, HezhiPageTokens.Border),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .size(12.dp)
                    .clip(CircleShape)
                    .background(swatch),
            )
            Spacer(Modifier.size(6.dp))
            Text(
                text = style.label,
                style = MaterialTheme.typography.labelMedium,
                maxLines = 1,
            )
        }
    }
}

@Composable
private fun SettingsSwitchRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onChange: (Boolean) -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = HezhiColors.Ink,
            )
            Spacer(Modifier.height(2.dp))
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = HezhiColors.Titanium,
            )
        }
        Spacer(Modifier.size(10.dp))
        Switch(
            checked = checked,
            onCheckedChange = onChange,
        )
    }
}

@Composable
private fun SettingsDivider() {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 14.dp)
            .height(1.dp)
            .background(HezhiColors.Hairline),
    )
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
