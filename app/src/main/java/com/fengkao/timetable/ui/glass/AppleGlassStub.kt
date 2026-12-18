package com.fengkao.timetable.ui.glass

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.fengkao.timetable.ui.theme.CardWhite
import com.fengkao.timetable.ui.theme.glassRim

/**
 * nigong-HAUTers 快递界面使用的轻量卡片修饰符。这里用合职助手的细亮边 +
 * 白底实现，避免引入其完整 Liquid Glass 运行时依赖。
 */
fun Modifier.appleGlassCard(
    corner: Dp = 18.dp,
    bgColor: Color = CardWhite,
): Modifier {
    val shape = RoundedCornerShape(corner)
    return this
        .clip(shape)
        .background(bgColor)
        .border(0.75.dp, glassRim(), shape)
}
