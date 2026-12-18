package com.hezhi.assistant.ui

import android.content.Context
import android.view.Gravity
import android.widget.FrameLayout
import android.widget.RemoteViews
import android.widget.TextView
import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Widgets
import androidx.compose.material.icons.automirrored.rounded.AddToHomeScreen
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import com.hezhi.assistant.ui.theme.HezhiColors
import com.hezhi.assistant.ui.theme.HezhiPageTokens
import com.hezhi.assistant.widget.ShortcutPermissionState
import com.hezhi.assistant.widget.WidgetData
import com.hezhi.assistant.widget.WidgetPinSupport
import com.hezhi.assistant.widget.WidgetRenderer
import com.hezhi.assistant.widget.WidgetSchedule2x2Provider
import com.hezhi.assistant.widget.WidgetSchedule4x2Provider
import com.hezhi.assistant.widget.WidgetSnapshot
import com.hezhi.assistant.widget.WidgetUpdater
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

private data class WidgetPreviewData(
    val snapshot: WidgetSnapshot,
    val fourByTwo: RemoteViews,
    val twoByTwo: RemoteViews,
    val isDemo: Boolean,
)

/** 设置页中的桌面小组件中心。 */
@Composable
fun WidgetCenterPage(
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current
    RevealPageScaffold(title = "桌面小组件", onClose = onDismiss) {
        GlassCard(contentPadding = PaddingValues(16.dp)) {
            Row(verticalAlignment = Alignment.Top) {
                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(HezhiPageTokens.PrimaryButtonContainer),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Widgets,
                        contentDescription = null,
                        tint = HezhiPageTokens.PrimaryButton,
                        modifier = Modifier.size(21.dp),
                    )
                }
                Spacer(Modifier.width(11.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "把课表放到桌面",
                        style = MaterialTheme.typography.titleMedium,
                        color = HezhiColors.Ink,
                    )
                    Text(
                        text = "支持课表 2×2 与 4×2。今日课程结束后会自动显示明日预告；若系统桌面不支持应用内弹窗，会提供对应品牌的手动添加说明。",
                        style = MaterialTheme.typography.bodySmall,
                        color = HezhiColors.Titanium,
                    )
                }
            }
            Spacer(Modifier.height(10.dp))
            Text(
                text = "已覆盖 MIUI / HyperOS、ColorOS、OriginOS / Funtouch OS、MagicOS、HarmonyOS / EMUI、One UI 等常见桌面，以及通用 Android 桌面。当前识别：${WidgetPinSupport.vendor(context).label}。",
                style = MaterialTheme.typography.bodySmall,
                color = HezhiColors.Titanium,
            )
        }
        Spacer(Modifier.height(4.dp))
        WidgetSetupCards()
    }
}

/**
 * 首次设置和小组件中心复用的添加区域。
 * 两个尺寸均显示实时 RemoteViews 预览；没有课程时使用示例预览。
 */
@Composable
fun WidgetSetupCards(
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val preview by produceState<WidgetPreviewData?>(null, context) {
        value = withContext(Dispatchers.IO) {
            runCatching {
                val loaded = WidgetData.load(context)
                val isDemo = loaded.board.emptyText == "打开合职助手同步课表"
                val snapshot = if (isDemo) WidgetData.demoSnapshot() else loaded
                WidgetPreviewData(
                    snapshot = snapshot,
                    fourByTwo = WidgetRenderer.renderSchedule4x2(context, snapshot),
                    twoByTwo = WidgetRenderer.renderSchedule2x2(context, snapshot),
                    isDemo = isDemo,
                )
            }.getOrNull()
        }
    }
    var showManualGuide by remember { mutableStateOf(false) }
    var showXiaomiPermission by remember { mutableStateOf(false) }

    fun tryAdd(provider: Class<out android.appwidget.AppWidgetProvider>, previewViews: RemoteViews?) {
        if (
            WidgetPinSupport.vendor(context) == com.hezhi.assistant.widget.WidgetVendor.XIAOMI &&
            WidgetPinSupport.checkXiaomiShortcutPermission(context) == ShortcutPermissionState.DENIED
        ) {
            showXiaomiPermission = true
            return
        }
        val requested = WidgetPinSupport.requestPin(context, provider, previewViews)
        if (!requested) {
            showManualGuide = true
        } else {
            WidgetUpdater.requestUpdateAll(context)
            Toast.makeText(context, "请在系统弹窗中确认添加到桌面", Toast.LENGTH_SHORT).show()
        }
    }

    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        preview?.let { data ->
            if (data.isDemo) {
                Text(
                    text = "当前为示例预览；导入或添加课程后会显示真实课表。",
                    style = MaterialTheme.typography.bodySmall,
                    color = HezhiColors.Titanium2,
                )
            } else if (data.snapshot.board.courses.isNotEmpty()) {
                Text(
                    text = "当前预览使用本机课表。",
                    style = MaterialTheme.typography.bodySmall,
                    color = HezhiColors.Titanium2,
                )
            }
        }

        WidgetOptionCard(
            title = "课表 4×2",
            badge = "推荐",
            description = "双行显示接下来两节课，今日课程上完后自动切换到明日预告。",
            preview = preview?.fourByTwo,
            previewModifier = Modifier.fillMaxWidth().height(148.dp),
            canAdd = preview != null,
            onAdd = {
                preview?.let { data ->
                    tryAdd(WidgetSchedule4x2Provider::class.java, data.fourByTwo)
                }
            },
        )

        WidgetOptionCard(
            title = "课表 2×2",
            description = "紧凑小方块，只显示下节课的时间、地点和剩余节数。",
            preview = preview?.twoByTwo,
            previewModifier = Modifier.width(172.dp).height(172.dp),
            canAdd = preview != null,
            onAdd = {
                preview?.let { data ->
                    tryAdd(WidgetSchedule2x2Provider::class.java, data.twoByTwo)
                }
            },
        )

        TextButton(onClick = { showManualGuide = true }) {
            Text(
                text = "手动添加说明",
                color = HezhiPageTokens.PrimaryButton,
                fontWeight = FontWeight.Medium,
            )
        }
    }

    if (showManualGuide) {
        AlertDialog(
            onDismissRequest = { showManualGuide = false },
            containerColor = HezhiPageTokens.CardBackground,
            titleContentColor = HezhiColors.Ink,
            textContentColor = HezhiColors.Titanium,
            title = { Text("手动添加桌面小组件", fontWeight = FontWeight.SemiBold) },
            text = {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 360.dp)
                        .verticalScroll(rememberScrollState()),
                ) {
                    Text(
                        text = WidgetPinSupport.manualGuide(context),
                        style = MaterialTheme.typography.bodyMedium,
                        lineHeight = 21.sp,
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = { showManualGuide = false }) {
                    Text("我知道了", color = HezhiPageTokens.PrimaryButton)
                }
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        showManualGuide = false
                        WidgetPinSupport.openAppDetails(context)
                    },
                ) {
                    Text("打开应用设置", color = HezhiColors.Titanium)
                }
            },
        )
    }

    if (showXiaomiPermission) {
        AlertDialog(
            onDismissRequest = { showXiaomiPermission = false },
            containerColor = HezhiPageTokens.CardBackground,
            titleContentColor = HezhiColors.Ink,
            textContentColor = HezhiColors.Titanium,
            title = { Text("需要桌面快捷方式权限", fontWeight = FontWeight.SemiBold) },
            text = {
                Text(
                    text = "小米 / Redmi 系统在未开启「桌面快捷方式」权限时，可能不会弹出添加小部件窗口。请先在系统权限中允许，再返回本页点击「添加到桌面」。",
                    style = MaterialTheme.typography.bodyMedium,
                    lineHeight = 21.sp,
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        showXiaomiPermission = false
                        if (!WidgetPinSupport.openXiaomiShortcutSettings(context)) {
                            showManualGuide = true
                        }
                    },
                ) {
                    Text("去开启", color = HezhiPageTokens.PrimaryButton)
                }
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        showXiaomiPermission = false
                        showManualGuide = true
                    },
                ) {
                    Text("手动添加说明", color = HezhiColors.Titanium)
                }
            },
        )
    }
}

@Composable
private fun WidgetOptionCard(
    title: String,
    description: String,
    preview: RemoteViews?,
    previewModifier: Modifier,
    canAdd: Boolean,
    onAdd: () -> Unit,
    badge: String? = null,
) {
    GlassCard(contentPadding = PaddingValues(14.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = HezhiColors.Ink,
            )
            if (badge != null) {
                Text(
                    text = badge,
                    style = MaterialTheme.typography.labelSmall,
                    color = HezhiColors.Jade,
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(HezhiColors.JadeWash)
                        .padding(horizontal = 7.dp, vertical = 2.dp),
                )
            }
        }
        Spacer(Modifier.height(4.dp))
        Text(
            text = description,
            style = MaterialTheme.typography.bodySmall,
            color = HezhiColors.Titanium,
        )
        Spacer(Modifier.height(9.dp))
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .background(HezhiColors.AirIce)
                .padding(10.dp),
            contentAlignment = Alignment.Center,
        ) {
            if (preview != null) {
                RemoteWidgetPreview(
                    remoteViews = preview,
                    modifier = previewModifier,
                )
            } else {
                Box(
                    modifier = previewModifier,
                    contentAlignment = Alignment.Center,
                ) {
                    CircularProgressIndicator(
                        color = HezhiPageTokens.PrimaryButton,
                        strokeWidth = 2.dp,
                        modifier = Modifier.size(22.dp),
                    )
                }
            }
        }
        Spacer(Modifier.height(10.dp))
        HezhiPrimaryButton(
            text = "添加到桌面",
            onClick = onAdd,
            enabled = canAdd,
            icon = Icons.AutoMirrored.Rounded.AddToHomeScreen,
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

@Composable
private fun RemoteWidgetPreview(
    remoteViews: RemoteViews,
    modifier: Modifier = Modifier,
) {
    AndroidView(
        modifier = modifier,
        factory = { context ->
            FrameLayout(context).apply {
                addWidgetViewSafely(this, remoteViews)
            }
        },
        update = { container ->
            addWidgetViewSafely(container, remoteViews)
        },
    )
}

private fun addWidgetViewSafely(container: FrameLayout, remoteViews: RemoteViews) {
    container.removeAllViews()
    val applied = runCatching {
        remoteViews.apply(container.context, container)
    }.getOrNull()
    if (applied != null) {
        container.addView(applied)
    } else {
        container.addView(
            TextView(container.context).apply {
                text = "预览加载失败，可直接添加到桌面查看"
                textSize = 12f
                gravity = Gravity.CENTER
            },
        )
    }
}
