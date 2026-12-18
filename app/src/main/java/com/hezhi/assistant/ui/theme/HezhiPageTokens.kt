package com.hezhi.assistant.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

/**
 * 全 App 统一设计变量（取件页 / 课程表 / 学习 / 身份码 / 关于）。
 *
 * 页面标题区、主按钮和 ExpressScreen 内部的 MaterialTheme 都从这里取值，
 * 不再在各处散落写死颜色/圆角/阴影。核心视觉保留平台中心的藏青主色，
 * 其余层次映射到合职助手的 Air / 墨色 token。
 */
val LocalLowDeviceMode = compositionLocalOf { false }

object HezhiPageTokens {
    // ---- 颜色 ----
    val PageBackground = HezhiColors.Air
    val CardBackground = Color.White
    val PrimaryText = HezhiColors.Ink
    val SecondaryText = HezhiColors.Titanium
    val Border = HezhiColors.Hairline
    val SurfaceVariant = HezhiColors.Tile
    val PrimaryButton = Color(0xFF174B8E)
    val PrimaryButtonContent = Color.White
    val PrimaryButtonContainer = Color(0xFFE8EDF4)
    val DisabledButton = Color(0xFFB9C3D6)
    val DisabledButtonContent = Color(0xCCFFFFFF)
    val Error = HezhiColors.Ember
    val ErrorContainer = Color(0xFFFDE8E7)
    val OnErrorContainer = Color(0xFFB3261E)

    // ---- 形状 / 间距 ----
    val CardShape = RoundedCornerShape(18.dp)
    val ControlShape = RoundedCornerShape(12.dp)
    val ButtonShape = RoundedCornerShape(12.dp)
    val ContentPadding = 20.dp
    val ItemSpacing = 16.dp
    val CardPadding = 16.dp
    val CardElevation = 2.dp
    val StrokeWidth = 1.dp
    val ButtonHeight = 46.dp
    val ButtonHorizontalPadding = 20.dp
    val ButtonVerticalPadding = 10.dp
    val ButtonIconSize = 18.dp
}
