package com.hezhi.assistant.ui.theme

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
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
object HezhiColors {
    val Air = Color(0xFFF3F4F6)
    val AirIce = Color(0xFFE4ECF4)
    val AirSilver = Color(0xFFF1EEEA)
    val AirMint = Color(0xFFE3F0EA)
    val Ink = Color(0xFF111114)
    val Titanium = Color(0xFF63636A)
    val Titanium2 = Color(0xFF9C9CA3)
    val Hairline = Color(0x12111114)
    val Jade = Color(0xFF1A9E6F)
    val JadeWash = Color(0x1F1A9E6F)
    val Ember = Color(0xFFD9480F)
    val EmberWash = Color(0x1AD9480F)
    val Amber = Color(0xFF9A6800)
    val AmberWash = Color(0x1A9A6800)
    val Tile = Color(0xFFF4F4F6)
    val Paper = Color(0xFFFFFFFF)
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

private val HezhiColorScheme = lightColorScheme(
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
    surface = Color.White,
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

@Composable
fun HezhiTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = HezhiColorScheme,
        typography = HezhiTypography,
        shapes = HezhiShapes,
        content = content,
    )
}

@Composable
fun AirBackground(modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .background(HezhiColors.Air)
            .drawBehind {
                val w = size.width
                val h = size.height
                drawRect(
                    brush = Brush.verticalGradient(
                        listOf(Color(0xFFF6F7F9), HezhiColors.Air, Color(0xFFF0F2F4))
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
