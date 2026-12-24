package com.hezhi.assistant.ui.theme

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/**
 * 视觉规范来自开源项目 komako-workshop/stringers 的 design-md/apple/DESIGN.md
 * （“iOS 26 Liquid Glass”）并做了 Android / 中文校园场景适配：
 * - Air 网格底：冷白 + 浅冰蓝 + 暖银 + 薄荷；
 * - 内容层为近白卡片，玻璃只用于底栏、圆形按钮等薄控制层；
 * - 主色是墨色，玉绿色只表示“已完成/正向状态”；
 * - 26dp 卡片圆角、胶囊按钮、系统字体。
 */
enum class AccentStyle(val label: String) {
    Blue("默认蓝"),
    Jade("玉绿"),
    Amber("琥珀"),
}

/**
 * 外观设置。使用 Compose 快照状态，切换后所有读取 HezhiColors/HezhiPageTokens 的界面
 * 会自动重组；MainViewModel 负责持久化，HezhiApplication 在首帧前恢复。
 */
object HezhiAppearance {
    var darkMode by mutableStateOf(false)
    var accent by mutableStateOf(AccentStyle.Blue)
}

object HezhiColors {
    private val dark: Boolean get() = HezhiAppearance.darkMode

    val Air: Color get() = if (dark) Color(0xFF0E1014) else Color(0xFFF3F4F6)
    val AirIce: Color get() = if (dark) Color(0xFF16202C) else Color(0xFFE4ECF4)
    val AirSilver: Color get() = if (dark) Color(0xFF1F1D1B) else Color(0xFFF1EEEA)
    val AirMint: Color get() = if (dark) Color(0xFF10241F) else Color(0xFFE3F0EA)
    val Ink: Color get() = if (dark) Color(0xFFF2F3F5) else Color(0xFF111114)
    val Titanium: Color get() = if (dark) Color(0xFFB3B5BD) else Color(0xFF63636A)
    val Titanium2: Color get() = if (dark) Color(0xFF7E818A) else Color(0xFF9C9CA3)
    val Hairline: Color get() = if (dark) Color(0x26FFFFFF) else Color(0x12111114)
    val Jade: Color get() = if (dark) Color(0xFF4ED8A0) else Color(0xFF1A9E6F)
    val JadeWash: Color get() = if (dark) Color(0x334ED8A0) else Color(0x1F1A9E6F)
    val Ember: Color get() = if (dark) Color(0xFFFF8A5B) else Color(0xFFD9480F)
    val EmberWash: Color get() = if (dark) Color(0x33FF8A5B) else Color(0x1AD9480F)
    val Amber: Color get() = if (dark) Color(0xFFF5C451) else Color(0xFF9A6800)
    val AmberWash: Color get() = if (dark) Color(0x33F5C451) else Color(0x1A9A6800)
    val Tile: Color get() = if (dark) Color(0xFF1A1D23) else Color(0xFFF4F4F6)
    val Paper: Color get() = if (dark) Color(0xFF171A20) else Color(0xFFFFFFFF)
}

val HezhiShapes = Shapes(
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(26.dp),
)

val HezhiTypography = Typography(
    displayLarge = TextStyle(
        fontFamily = FontFamily.Default,
        fontWeight = FontWeight.SemiBold,
        fontSize = 30.sp,
        lineHeight = 36.sp,
        letterSpacing = (-0.3).sp,
    ),
    headlineLarge = TextStyle(
        fontFamily = FontFamily.Default,
        fontWeight = FontWeight.SemiBold,
        fontSize = 26.sp,
        lineHeight = 32.sp,
    ),
    headlineMedium = TextStyle(
        fontFamily = FontFamily.Default,
        fontWeight = FontWeight.SemiBold,
        fontSize = 22.sp,
        lineHeight = 28.sp,
    ),
    titleLarge = TextStyle(
        fontFamily = FontFamily.Default,
        fontWeight = FontWeight.SemiBold,
        fontSize = 20.sp,
        lineHeight = 26.sp,
    ),
    titleMedium = TextStyle(
        fontFamily = FontFamily.Default,
        fontWeight = FontWeight.SemiBold,
        fontSize = 17.sp,
        lineHeight = 23.sp,
    ),
    titleSmall = TextStyle(
        fontFamily = FontFamily.Default,
        fontWeight = FontWeight.SemiBold,
        fontSize = 15.sp,
        lineHeight = 21.sp,
    ),
    bodyLarge = TextStyle(
        fontFamily = FontFamily.Default,
        fontWeight = FontWeight.Normal,
        fontSize = 15.sp,
        lineHeight = 22.sp,
    ),
    bodyMedium = TextStyle(
        fontFamily = FontFamily.Default,
        fontWeight = FontWeight.Normal,
        fontSize = 13.sp,
        lineHeight = 19.sp,
    ),
    bodySmall = TextStyle(
        fontFamily = FontFamily.Default,
        fontWeight = FontWeight.Normal,
        fontSize = 12.sp,
        lineHeight = 17.sp,
    ),
    labelLarge = TextStyle(
        fontFamily = FontFamily.Default,
        fontWeight = FontWeight.SemiBold,
        fontSize = 14.sp,
        lineHeight = 18.sp,
    ),
    labelMedium = TextStyle(
        fontFamily = FontFamily.Default,
        fontWeight = FontWeight.Medium,
        fontSize = 12.sp,
        lineHeight = 16.sp,
    ),
    labelSmall = TextStyle(
        fontFamily = FontFamily.Default,
        fontWeight = FontWeight.Medium,
        fontSize = 11.sp,
        lineHeight = 14.sp,
    ),
)

@Composable
private fun hezhiColorScheme(dark: Boolean) = if (dark) {
    darkColorScheme(
        primary = HezhiColors.Ink,
        onPrimary = HezhiColors.Air,
        primaryContainer = HezhiColors.Tile,
        onPrimaryContainer = HezhiColors.Ink,
        secondary = HezhiColors.Jade,
        onSecondary = Color(0xFF06140F),
        secondaryContainer = HezhiColors.JadeWash,
        onSecondaryContainer = HezhiColors.Jade,
        background = HezhiColors.Air,
        onBackground = HezhiColors.Ink,
        surface = HezhiColors.Paper,
        onSurface = HezhiColors.Ink,
        surfaceVariant = HezhiColors.Tile,
        onSurfaceVariant = HezhiColors.Titanium,
        outline = HezhiColors.Titanium2,
        outlineVariant = HezhiColors.Hairline,
        error = HezhiColors.Ember,
        onError = Color(0xFF2A0B00),
        errorContainer = HezhiColors.EmberWash,
        onErrorContainer = HezhiColors.Ember,
    )
} else {
    lightColorScheme(
        primary = HezhiColors.Ink,
        onPrimary = Color.White,
        primaryContainer = HezhiColors.Tile,
        onPrimaryContainer = HezhiColors.Ink,
        secondary = HezhiColors.Jade,
        onSecondary = Color.White,
        secondaryContainer = HezhiColors.JadeWash,
        onSecondaryContainer = HezhiColors.Jade,
        background = HezhiColors.Air,
        onBackground = HezhiColors.Ink,
        surface = HezhiColors.Paper,
        onSurface = HezhiColors.Ink,
        surfaceVariant = HezhiColors.Tile,
        onSurfaceVariant = HezhiColors.Titanium,
        outline = HezhiColors.Titanium2,
        outlineVariant = HezhiColors.Hairline,
        error = HezhiColors.Ember,
        onError = Color.White,
        errorContainer = HezhiColors.EmberWash,
        onErrorContainer = HezhiColors.Ember,
    )
}

@Composable
fun HezhiTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = hezhiColorScheme(HezhiAppearance.darkMode),
        typography = HezhiTypography,
        shapes = HezhiShapes,
        content = content,
    )
}

@Composable
fun AirBackground(modifier: Modifier = Modifier) {
    val dark = HezhiAppearance.darkMode
    Box(
        modifier = modifier
            .background(HezhiColors.Air)
            .drawBehind {
                val w = size.width
                val h = size.height
                drawRect(
                    brush = Brush.verticalGradient(
                        if (dark) {
                            listOf(Color(0xFF0A0C10), HezhiColors.Air, Color(0xFF11151B))
                        } else {
                            listOf(Color(0xFFF6F7F9), HezhiColors.Air, Color(0xFFF0F2F4))
                        }
                    )
                )
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(HezhiColors.AirIce.copy(alpha = 0.85f), Color.Transparent),
                        center = Offset(w * 0.92f, h * 0.06f),
                        radius = w * 0.85f,
                    ),
                    radius = w * 0.85f,
                    center = Offset(w * 0.92f, h * 0.06f),
                )
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(HezhiColors.AirSilver.copy(alpha = 0.85f), Color.Transparent),
                        center = Offset(w * 0.06f, h * 0.38f),
                        radius = w * 0.70f,
                    ),
                    radius = w * 0.70f,
                    center = Offset(w * 0.06f, h * 0.38f),
                )
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(HezhiColors.AirMint.copy(alpha = 0.75f), Color.Transparent),
                        center = Offset(w * 0.85f, h * 0.96f),
                        radius = w * 0.85f,
                    ),
                    radius = w * 0.85f,
                    center = Offset(w * 0.85f, h * 0.96f),
                )
            }
    )
}
