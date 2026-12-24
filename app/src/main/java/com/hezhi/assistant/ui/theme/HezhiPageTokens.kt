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
    private val dark: Boolean get() = HezhiAppearance.darkMode

    val PageBackground: Color get() = HezhiColors.Air
    val CardBackground: Color get() = HezhiColors.Paper
    val PrimaryText: Color get() = HezhiColors.Ink
    val SecondaryText: Color get() = HezhiColors.Titanium
    val Border: Color get() = HezhiColors.Hairline
    val SurfaceVariant: Color get() = HezhiColors.Tile
    val PrimaryButton: Color
        get() = when (HezhiAppearance.accent) {
            AccentStyle.Blue -> if (dark) Color(0xFF4F8FE0) else Color(0xFF174B8E)
            AccentStyle.Jade -> if (dark) Color(0xFF2AAE80) else Color(0xFF167A58)
            AccentStyle.Amber -> if (dark) Color(0xFFC08A1E) else Color(0xFF9A6800)
        }
    val PrimaryButtonContent: Color get() = Color.White
    val PrimaryButtonContainer: Color
        get() = when (HezhiAppearance.accent) {
            AccentStyle.Blue -> if (dark) Color(0xFF1A2B42) else Color(0xFFE8EDF4)
            AccentStyle.Jade -> if (dark) Color(0xFF12291F) else Color(0xFFE1F2EA)
            AccentStyle.Amber -> if (dark) Color(0xFF2B2414) else Color(0xFFF7EEDB)
        }
    val DisabledButton: Color get() = if (dark) Color(0xFF3A3F4A) else Color(0xFFB9C3D6)
    val DisabledButtonContent: Color get() = Color(0xCCFFFFFF)
    val Error: Color get() = HezhiColors.Ember
    val ErrorContainer: Color get() = if (dark) Color(0xFF2B1612) else Color(0xFFFDE8E7)
    val OnErrorContainer: Color get() = if (dark) Color(0xFFFF8A5B) else Color(0xFFB3261E)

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
