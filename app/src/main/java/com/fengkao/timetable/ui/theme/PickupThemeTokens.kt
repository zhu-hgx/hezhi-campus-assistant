package com.fengkao.timetable.ui.theme

import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import com.hezhi.assistant.ui.theme.HezhiAppearance
import com.hezhi.assistant.ui.theme.HezhiColors
import com.hezhi.assistant.ui.theme.HezhiShapes
import com.hezhi.assistant.ui.theme.HezhiTypography
import com.hezhi.assistant.ui.theme.HezhiPageTokens

/**
 * 为移植自 nigong-HAUTers（MIT）的快递/身份码界面提供的主题适配层。
 * 统一映射到合职助手的 Stringers / Apple Liquid Glass 颜色 token。
 */
val IsDark: Boolean get() = HezhiAppearance.darkMode

val BrandGreen: Color get() = HezhiPageTokens.PrimaryButton
val CardWhite: Color get() = HezhiPageTokens.CardBackground
val GlassControlColor: Color get() = HezhiColors.Paper.copy(alpha = 0.56f)
val GlassSelectedColor: Color get() = HezhiColors.Paper.copy(alpha = 0.92f)
val InkDark: Color get() = HezhiPageTokens.PrimaryText
val InkMid: Color get() = HezhiPageTokens.SecondaryText
val InkGray: Color get() = HezhiPageTokens.SecondaryText.copy(alpha = 0.65f)

fun glassRim(): Brush = Brush.verticalGradient(
    listOf(
        HezhiColors.Paper.copy(alpha = 0.96f),
        HezhiColors.Paper.copy(alpha = 0.30f),
        HezhiColors.Paper.copy(alpha = 0.62f),
    )
)

/**
 * 快递平台中心的容器主题，沿用 nigong-HAUTers 的深藏青主色与白色卡片层次，
 * 让整套照搬过来的 ExpressScreen / IdCodeScreen / PickupAccountScreen 保持原样。
 */
private fun pickupColorScheme(dark: Boolean) = if (dark) {
    darkColorScheme(
        primary = HezhiPageTokens.PrimaryButton,
        onPrimary = HezhiPageTokens.PrimaryButtonContent,
        primaryContainer = HezhiPageTokens.PrimaryButtonContainer,
        onPrimaryContainer = HezhiPageTokens.PrimaryButton,
        secondary = HezhiPageTokens.SecondaryText,
        onSecondary = Color(0xFF06140F),
        background = HezhiPageTokens.PageBackground,
        onBackground = HezhiPageTokens.PrimaryText,
        surface = HezhiPageTokens.CardBackground,
        onSurface = HezhiPageTokens.PrimaryText,
        surfaceVariant = HezhiPageTokens.SurfaceVariant,
        onSurfaceVariant = HezhiPageTokens.SecondaryText,
        outline = HezhiPageTokens.SecondaryText,
        outlineVariant = HezhiPageTokens.Border,
        error = HezhiPageTokens.Error,
        onError = Color(0xFF2A0B00),
        errorContainer = HezhiPageTokens.ErrorContainer,
        onErrorContainer = HezhiPageTokens.OnErrorContainer,
    )
} else {
    lightColorScheme(
        primary = HezhiPageTokens.PrimaryButton,
        onPrimary = HezhiPageTokens.PrimaryButtonContent,
        primaryContainer = HezhiPageTokens.PrimaryButtonContainer,
        onPrimaryContainer = HezhiPageTokens.PrimaryButton,
        secondary = HezhiPageTokens.SecondaryText,
        onSecondary = Color.White,
        background = HezhiPageTokens.PageBackground,
        onBackground = HezhiPageTokens.PrimaryText,
        surface = HezhiPageTokens.CardBackground,
        onSurface = HezhiPageTokens.PrimaryText,
        surfaceVariant = HezhiPageTokens.SurfaceVariant,
        onSurfaceVariant = HezhiPageTokens.SecondaryText,
        outline = HezhiPageTokens.SecondaryText,
        outlineVariant = HezhiPageTokens.Border,
        error = HezhiPageTokens.Error,
        onError = Color.White,
        errorContainer = HezhiPageTokens.ErrorContainer,
        onErrorContainer = HezhiPageTokens.OnErrorContainer,
    )
}

@Composable
fun PickupCenterTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = pickupColorScheme(HezhiAppearance.darkMode),
        typography = HezhiTypography,
        shapes = HezhiShapes,
        content = content,
    )
}
