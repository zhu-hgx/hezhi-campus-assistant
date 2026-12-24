package com.hezhi.assistant.ui

import android.animation.ValueAnimator
import android.os.Build
import android.view.animation.AccelerateDecelerateInterpolator
import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Easing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import com.hezhi.assistant.ui.theme.HezhiColors
import com.hezhi.assistant.ui.theme.LocalLowDeviceMode
import kotlin.math.sqrt

private const val REVEAL_DURATION_MS = 350

private val RevealEasing = Easing { linear ->
    AccelerateDecelerateInterpolator().getInterpolation(linear)
}

enum class RevealPlacement { Full, Dialog }

class OriginHandle {
    var coordinates: LayoutCoordinates? = null

    fun center(): Offset {
        val c = coordinates ?: return Offset.Zero
        return c.localToRoot(Offset(c.size.width / 2f, c.size.height / 2f))
    }
}

@Composable
fun rememberOriginHandle(): OriginHandle = remember { OriginHandle() }

fun Modifier.trackOrigin(handle: OriginHandle): Modifier =
    onGloballyPositioned { handle.coordinates = it }

/**
 * 从点击位置向外圆形展开的覆盖层；关闭时反向收缩。
 * placement=Dialog 时只用覆盖弹窗内容所需的最小半径，避免放大到全屏对角线。
 */
@Composable
fun RevealLayer(
    origin: Offset,
    closing: Boolean,
    placement: RevealPlacement,
    isTop: Boolean,
    onDismiss: () -> Unit,
    onClosed: () -> Unit,
    content: @Composable () -> Unit,
) {
    val lowDevice = LocalLowDeviceMode.current
    // 圆扩散依赖的真实绘制能力在 Android 5.0 才可靠；低设备模式/系统关闭动画时直接显示。
    val animateReveal = Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP &&
        !lowDevice && ValueAnimator.areAnimatorsEnabled()
    val duration = if (animateReveal) REVEAL_DURATION_MS else 0
    val progress = remember { Animatable(if (closing || duration == 0) 1f else 0f) }
    var contentReady by remember { mutableStateOf(false) }
    LaunchedEffect(closing, contentReady, duration) {
        if (closing) {
            progress.animateTo(0f, tween(duration, easing = RevealEasing))
            onClosed()
        } else if (contentReady) {
            // 内容完成首次布局后再启动扩散，避免圆形刚出现就消失。
            progress.animateTo(1f, tween(duration, easing = RevealEasing))
        }
    }
    // 收起动画期间也拦截返回键，避免动画中按返回把 Activity 退出。
    BackHandler(enabled = isTop) { if (!closing) onDismiss() }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val screenWidth = constraints.maxWidth.toFloat()
        val screenHeight = constraints.maxHeight.toFloat()
        val availableWidth = maxWidth
        val availableHeight = maxHeight
        var contentSize by remember { mutableStateOf(IntSize.Zero) }
        val radius = when (placement) {
            RevealPlacement.Dialog -> {
                if (contentSize.width > 0 && contentSize.height > 0) {
                    // 弹窗居中显示；用“点击点到弹窗四角的最远距离”作为最小完全覆盖半径，
                    // 既从点击位置扩散，也不会像全屏页面那样放大到屏幕对角线。
                    val left = (screenWidth - contentSize.width) / 2f
                    val top = (screenHeight - contentSize.height) / 2f
                    val right = left + contentSize.width
                    val bottom = top + contentSize.height
                    listOf(
                        Offset(left, top), Offset(right, top),
                        Offset(left, bottom), Offset(right, bottom),
                    ).maxOf { corner -> (corner - origin).getDistance() }
                } else {
                    1f
                }
            }
            else -> {
                // 二级/三级全屏页：最终半径覆盖整个屏幕对角线，任何起点都能盖住四角。
                sqrt(screenWidth * screenWidth + screenHeight * screenHeight)
            }
        }
        // 遮罩与展开动画同步渐变，最大 70%，并拦截背景点击。
        Box(
            modifier = Modifier
                .fillMaxSize()
                .drawBehind { drawRect(Color.Black.copy(alpha = 0.88f * progress.value)) }
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = onDismiss,
                ),
        )
        Box(modifier = Modifier.fillMaxSize()) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .drawWithContent {
                        val t = progress.value
                        if (t <= 0f) return@drawWithContent
                        if (t >= 1f) {
                            drawContent()
                            return@drawWithContent
                        }
                        val r = radius * t
                        val path = Path().apply {
                            addOval(Rect(origin.x - r, origin.y - r, origin.x + r, origin.y + r))
                        }
                        clipPath(path) { this@drawWithContent.drawContent() }
                    },
                contentAlignment = Alignment.Center,
            ) {
                val shape = RoundedCornerShape(26.dp)
                Box(
                    modifier = Modifier
                        .then(
                            when (placement) {
                                RevealPlacement.Full -> Modifier.fillMaxSize()
                                RevealPlacement.Dialog -> Modifier
                                    .widthIn(max = availableWidth * 0.88f)
                                    .heightIn(max = availableHeight * 0.86f)
                                    .padding(horizontal = 8.dp)
                            },
                        )
                        .then(
                            when (placement) {
                                RevealPlacement.Full -> Modifier
                                RevealPlacement.Dialog -> Modifier
                                    .clip(shape)
                                    .background(HezhiColors.Paper)
                            },
                        )
                        .onSizeChanged {
                            contentSize = it
                            if (it.width > 0 && it.height > 0) contentReady = true
                        }
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                        ) { /* 拦截弹层内部空白点击，不让遮罩误关 */ },
                ) {
                    content()
                }
            }
        }
    }
}
