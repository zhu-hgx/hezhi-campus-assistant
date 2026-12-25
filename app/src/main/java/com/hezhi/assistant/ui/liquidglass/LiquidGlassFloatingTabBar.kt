package com.hezhi.assistant.ui.liquidglass

import android.view.HapticFeedbackConstants
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.hezhi.assistant.ui.theme.HezhiColors
import com.hezhi.assistant.ui.theme.HezhiPageTokens
import kotlinx.coroutines.Job
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min

data class LiquidGlassTabItem(
    val label: String,
    val icon: ImageVector,
)

private val BarHeight = 64.dp
private val LiftRoom = 22.dp
private val BarTotalHeight = BarHeight + LiftRoom
private val TabPad = 6.dp
private val IconSize = 21.dp
private val IconLabelGap = 2.dp

private val LabelStyle = TextStyle(
    fontSize = 10.sp,
    fontWeight = FontWeight.Medium,
    letterSpacing = 0.1.sp,
)
private val LabelSelectedStyle = LabelStyle.copy(fontWeight = FontWeight.SemiBold)

private val GlassBlue = Color(0xFF9AC8FF)
private val GlassMint = Color(0xFF8FE5C5)
private val GlassWarm = Color(0xFFFFD0A6)

/** Keeps the frame job in a plain holder so scheduling a frame does not recompose the bar. */
private class FrameRunner {
    var job: Job? = null
}

/**
 * Native Jetpack Compose implementation of the Stringers "Liquid Glass Floating Tab Bar".
 *
 * The visual is rebuilt from multiple translucent/refracting layers because this is a
 * Jetpack Compose app and the reference's Skia/Reanimated/Skia-runtime dependencies are not
 * present in this project. All spring stiffness/damping constants, sub-step integration,
 * auto-demo timestamps and the smooth() easing are ported verbatim in [LiquidGlassEngine].
 * The production bar only runs the selection/lift springs; it stops its frame callback when
 * everything settles. Pass [autoDemo] = true to replay the reference's 5.5 s auto loop.
 */
@Composable
fun LiquidGlassFloatingTabBar(
    items: List<LiquidGlassTabItem>,
    selected: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
    autoDemo: Boolean = false,
    selectedPosition: Float = selected.toFloat(),
    followPagerPosition: Boolean = true,
) {
    require(items.isNotEmpty()) { "LiquidGlassFloatingTabBar requires at least one tab" }
    val density = LocalDensity.current
    val scope = rememberCoroutineScope()
    val view = LocalView.current
    val labelMeasure = rememberTextMeasurer()
    val engine = remember(items.size) { LiquidGlassEngine(initialSelected = selected, autoMode = autoDemo, tabCount = items.size) }
    val frameTick = remember { mutableIntStateOf(0) }
    val runner = remember { FrameRunner() }
    val latestOnSelect = rememberUpdatedState(onSelect)
    val latestSelected = rememberUpdatedState(selected)

    val iconPainters: List<Painter> = items.map { rememberVectorPainter(it.icon) }
    val labels: List<TextLayoutResult> = remember(items, labelMeasure, density) {
        items.map {
            labelMeasure.measure(
                text = AnnotatedString(it.label),
                style = LabelStyle,
                maxLines = 1,
                softWrap = false,
            )
        }
    }
    val selectedLabels: List<TextLayoutResult> = remember(items, labelMeasure, density) {
        items.map {
            labelMeasure.measure(
                text = AnnotatedString(it.label),
                style = LabelSelectedStyle,
                maxLines = 1,
                softWrap = false,
            )
        }
    }

    fun kickFrames() {
        if (runner.job?.isActive == true) return
        runner.job = scope.launch {
            var previousFrame = 0L
            var lastNotified = latestSelected.value
            while (isActive) {
                withFrameNanosCompat { frameNanos ->
                    if (previousFrame != 0L) {
                        engine.update((frameNanos - previousFrame) / 1_000_000_000f)
                        if (autoDemo && engine.selected != lastNotified) {
                            lastNotified = engine.selected
                            latestOnSelect.value(lastNotified)
                        }
                        frameTick.intValue += 1
                    }
                    previousFrame = frameNanos
                }
                if (!engine.isAnimating()) break
            }
            runner.job = null
        }
    }

    LaunchedEffect(selected) {
        if (engine.selected != selected) {
            engine.select(selected)
            kickFrames()
        }
    }

    // While the pager is dragged or settling, follow the continuous page position so the
    // selection capsule and tab tint move in step with the page transition instead of
    // jumping only when the page index changes.
    LaunchedEffect(selectedPosition, followPagerPosition) {
        if (!autoDemo && followPagerPosition && !engine.touching) {
            engine.track(selectedPosition)
            frameTick.intValue += 1
        }
    }

    LaunchedEffect(autoDemo) {
        if (autoDemo) {
            engine.autoMode = true
            engine.auto = true
            kickFrames()
        } else {
            engine.autoMode = false
            engine.auto = false
        }
    }

    val barShape = RoundedCornerShape(percent = 50)
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(BarTotalHeight),
    ) {
        // The shadow/base layer is Compose native; the Canvas above adds the refraction
        // field, lens, icons and labels. The bottom alignment keeps the lift room free.
        Box(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .height(BarHeight)
                .shadow(16.dp, barShape, clip = false)
                .clip(barShape)
                .background(
                    Brush.verticalGradient(
                        listOf(
                            HezhiColors.Paper.copy(alpha = 0.78f),
                            HezhiColors.Paper.copy(alpha = 0.52f),
                            HezhiColors.Paper.copy(alpha = 0.46f),
                        ),
                    ),
                ),
        )

        Canvas(modifier = Modifier.fillMaxSize()) {
            // Reading a snapshot state in the draw phase makes the frame loop invalidate
            // only this Canvas. Do not move this read into composition.
            @Suppress("UNUSED_VARIABLE")
            val animationTick = frameTick.intValue
            val tabPadPx = TabPad.toPx()
            val layout = LiquidGlassLayout(
                barX = 0f,
                barY = LiftRoom.toPx(),
                barW = size.width,
                barH = BarHeight.toPx(),
                tabPad = tabPadPx,
                tabW = (size.width - tabPadPx * 2f) / items.size,
            )
            drawLiquidGlass(
                engine = engine,
                selected = selected,
                layout = layout,
                iconPainters = iconPainters,
                labels = labels,
                selectedLabels = selectedLabels,
            )
        }

        // The touch surface is limited to the bar itself; the transparent lift room above
        // must let page content (and its scroll/click handling) keep receiving touches.
        Box(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .height(BarHeight)
                .pointerInput(engine, density) {
                    val barH = with(density) { BarHeight.toPx() }
                    val tabPad = with(density) { TabPad.toPx() }
                    val touchLayout = LiquidGlassLayout(
                        barX = 0f,
                        barY = 0f,
                        barW = size.width.toFloat(),
                        barH = barH,
                        tabPad = tabPad,
                        tabW = (size.width - tabPad * 2f) / items.size,
                    )
                    awaitEachGesture {
                        val down = awaitFirstDown(requireUnconsumed = false)
                        down.consume()
                        val before = engine.selected
                        engine.touchDown(touchLayout, down.position.x, down.position.y)
                        kickFrames()
                        try {
                            while (true) {
                                val event = awaitPointerEvent()
                                val change = event.changes.firstOrNull { it.id == down.id } ?: break
                                if (!change.pressed) {
                                    change.consume()
                                    break
                                }
                                engine.touchMove(touchLayout, change.position.x)
                                change.consume()
                            }
                        } finally {
                            val committed = engine.touchUp()
                            if (engine.selected != before) {
                                latestOnSelect.value(engine.selected)
                            }
                            if (committed) {
                                view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                            }
                            kickFrames()
                        }
                    }
                },
        ) {
            // Invisible semantics targets: TalkBack gets one proper tab node per item while the
            // actual drawing and drag physics stay on the canvas above/below.
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = TabPad),
            ) {
                items.forEachIndexed { index, item ->
                    val isSelected = index == selected
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .semantics {
                                role = Role.Tab
                                contentDescription = item.label
                                this.selected = isSelected
                                onClick(label = "打开${item.label}") {
                                    latestOnSelect.value(index)
                                    true
                                }
                            },
                    )
                }
            }
        }
    }
}

/**
 * Frame clock bridge: keeps the file's only suspend helper in one place, making the
 * coroutine frame loop obvious to readers.
 */
private suspend fun withFrameNanosCompat(block: (Long) -> Unit) {
    androidx.compose.runtime.withFrameNanos(block)
}

private fun DrawScope.drawLiquidGlass(
    engine: LiquidGlassEngine,
    selected: Int,
    layout: LiquidGlassLayout,
    iconPainters: List<Painter>,
    labels: List<TextLayoutResult>,
    selectedLabels: List<TextLayoutResult>,
) {
    val barX = layout.barX
    val barY = layout.barY
    val barW = layout.barW
    val barH = layout.barH
    val radius = barH / 2f
    val barPath = Path().apply {
        addRoundRect(RoundRect(Rect(barX, barY, barX + barW, barY + barH), CornerRadius(radius)))
    }
    val iconSize = IconSize.toPx()
    val iconGap = IconLabelGap.toPx()
    val labelHeight = labels.first().size.height.toFloat()
    val contentHeight = iconSize + iconGap + labelHeight
    val contentTop = barY + barH / 2f - contentHeight / 2f
    val iconCenterY = contentTop + iconSize / 2f
    val labelTop = contentTop + iconSize + iconGap

    // Liquid glass body: a subtle iridescent field + soft white speculars.
    clipPath(barPath) {
        drawLiquidField(layout, engine)
        // glossy top light and a diagonal specular brush
        drawRoundRect(
            brush = Brush.verticalGradient(
                colors = listOf(
                    HezhiColors.Paper.copy(alpha = 0.34f),
                    HezhiColors.Paper.copy(alpha = 0.04f),
                    Color.Transparent,
                ),
                startY = barY,
                endY = barY + barH * 0.62f,
            ),
            topLeft = Offset(barX, barY),
            size = Size(barW, barH),
            cornerRadius = CornerRadius(radius),
        )
        drawRoundRect(
            brush = Brush.linearGradient(
                colors = listOf(
                    Color.Transparent,
                    HezhiColors.Paper.copy(alpha = 0.24f),
                    Color.Transparent,
                ),
                start = Offset(barX + barW * 0.12f, barY),
                end = Offset(barX + barW * 0.56f, barY + barH),
            ),
            topLeft = Offset(barX, barY),
            size = Size(barW, barH),
            cornerRadius = CornerRadius(radius),
        )
    }

    // outer rim: a crisp glass edge with a slightly darker outer line for definition on
    // very light pages.
    drawRoundRect(
        color = HezhiColors.Ink.copy(alpha = 0.055f),
        topLeft = Offset(barX + 0.5f, barY + 1.0f),
        size = Size(barW - 1f, barH - 1f),
        cornerRadius = CornerRadius(radius),
        style = Stroke(width = 1.1.dp.toPx()),
    )
    drawRoundRect(
        brush = Brush.verticalGradient(
            colors = listOf(
                HezhiColors.Paper.copy(alpha = 0.96f),
                HezhiColors.Paper.copy(alpha = 0.30f),
                HezhiColors.Paper.copy(alpha = 0.58f),
            ),
            startY = barY,
            endY = barY + barH,
        ),
        topLeft = Offset(barX + 0.5f, barY + 0.5f),
        size = Size(barW - 1f, barH - 1f),
        cornerRadius = CornerRadius(radius),
        style = Stroke(width = 1.0.dp.toPx()),
    )

    val lift = min(1.15f, max(0f, engine.liftx))
    val velocity = engine.selv
    val stretch = 1f + min(0.5f, abs(velocity) * 0.055f)
    val squashY = 1f - min(0.14f, abs(velocity) * 0.014f)
    val lensWidth = (layout.tabW - 4f.dp.toPx()) * (1f + 0.34f * lift) * stretch
    val lensHeight = (barH - 11f.dp.toPx()) * (1f + 0.52f * lift) * squashY
    val lead = max(-1f, min(1f, velocity * 0.02f)) * 3f.dp.toPx()
    val lensCenterX = barX + layout.tabPad + layout.tabW * (engine.selx + 0.5f) + lead
    val lensCenterY = barY + barH / 2f - lift * 1.5f.dp.toPx()
    val lensLeft = lensCenterX - lensWidth / 2f
    val lensTop = lensCenterY - lensHeight / 2f
    val lensRadius = min(lensWidth, lensHeight) / 2f
    val lensPath = Path().apply {
        addRoundRect(
            RoundRect(
                Rect(lensLeft, lensTop, lensLeft + lensWidth, lensTop + lensHeight),
                CornerRadius(lensRadius),
            ),
        )
    }

    // Resting selection capsule: fades as the magnifier lifts.
    val restAlpha = (1f - lift).coerceIn(0f, 1f)
    if (restAlpha > 0.01f) {
        drawRoundRect(
            color = Color(0xFF13233A).copy(alpha = 0.045f * restAlpha),
            topLeft = Offset(lensLeft, lensTop + 2.0.dp.toPx()),
            size = Size(lensWidth, lensHeight),
            cornerRadius = CornerRadius(lensRadius),
        )
        drawRoundRect(
            brush = Brush.verticalGradient(
                colors = listOf(
                    HezhiColors.Paper.copy(alpha = 0.66f * restAlpha),
                    HezhiColors.Paper.copy(alpha = 0.32f * restAlpha),
                ),
                startY = lensTop,
                endY = lensTop + lensHeight,
            ),
            topLeft = Offset(lensLeft, lensTop),
            size = Size(lensWidth, lensHeight),
            cornerRadius = CornerRadius(lensRadius),
        )
        drawRoundRect(
            brush = Brush.verticalGradient(
                colors = listOf(
                    HezhiColors.Paper.copy(alpha = 0.88f * restAlpha),
                    HezhiColors.Paper.copy(alpha = 0.30f * restAlpha),
                ),
                startY = lensTop,
                endY = lensTop + lensHeight,
            ),
            topLeft = Offset(lensLeft + 0.5f, lensTop + 0.5f),
            size = Size(lensWidth - 1f, lensHeight - 1f),
            cornerRadius = CornerRadius(lensRadius),
            style = Stroke(width = 1.0.dp.toPx()),
        )
    }

    // Tab icons and labels. The reference scales the icon nearest to the lens by up to 6%.
    clipRect(
        left = barX + layout.tabPad,
        top = barY,
        right = barX + layout.tabPad + layout.tabW * iconPainters.size,
        bottom = barY + barH,
    ) {
        drawTabContents(
            engine = engine,
            selected = selected,
            layout = layout,
            iconPainters = iconPainters,
            labels = labels,
            selectedLabels = selectedLabels,
            iconSize = iconSize,
            iconCenterY = iconCenterY,
            labelTop = labelTop,
        )
    }

    // Lifted magnifier lens. The same content is redrawn at 1.3x around the lens centre,
    // clipped to the capsule; this is the native replacement for the reference's recursive
    // layer1() lens sampling.
    if (lift > 0.01f) {
        val lensAlpha = lift.coerceIn(0f, 1f)
        val magnify = 1f + 0.3f * lift
        val shadowY = 4.dp.toPx()
        drawRoundRect(
            color = Color(0xFF07121F).copy(alpha = 0.10f * lensAlpha),
            topLeft = Offset(lensLeft, lensTop + shadowY),
            size = Size(lensWidth, lensHeight),
            cornerRadius = CornerRadius(lensRadius),
        )
        drawRoundRect(
            color = Color(0xFF07121F).copy(alpha = 0.055f * lensAlpha),
            topLeft = Offset(lensLeft - 1.5.dp.toPx(), lensTop + shadowY * 1.8f),
            size = Size(lensWidth + 3.dp.toPx(), lensHeight),
            cornerRadius = CornerRadius(lensRadius),
        )
        clipPath(lensPath) {
            drawRect(HezhiColors.Paper.copy(alpha = 0.08f * lensAlpha))
            withTransform({
                scale(scaleX = magnify, scaleY = magnify, pivot = Offset(lensCenterX, lensCenterY))
            }) {
                drawLiquidField(layout, engine)
                drawTabContents(
                    engine = engine,
                    selected = selected,
                    layout = layout,
                    iconPainters = iconPainters,
                    labels = labels,
                    selectedLabels = selectedLabels,
                    iconSize = iconSize,
                    iconCenterY = iconCenterY,
                    labelTop = labelTop,
                )
            }
            // lens glass milkiness + a specular highlight
            drawRoundRect(
                brush = Brush.linearGradient(
                    colors = listOf(
                        HezhiColors.Paper.copy(alpha = 0.22f * lensAlpha),
                        HezhiColors.Paper.copy(alpha = 0.03f * lensAlpha),
                    ),
                    start = Offset(lensLeft, lensTop),
                    end = Offset(lensLeft + lensWidth, lensTop + lensHeight),
                ),
                topLeft = Offset(lensLeft, lensTop),
                size = Size(lensWidth, lensHeight),
                cornerRadius = CornerRadius(lensRadius),
            )
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        HezhiColors.Paper.copy(alpha = 0.42f * lensAlpha),
                        Color.Transparent,
                    ),
                    center = Offset(lensLeft + lensWidth * 0.34f, lensTop + lensHeight * 0.16f),
                    radius = lensHeight * 0.52f,
                ),
                radius = lensHeight * 0.52f,
                center = Offset(lensLeft + lensWidth * 0.34f, lensTop + lensHeight * 0.16f),
            )
        }

        // Chromatic dispersion at the lens edge: red/cyan fringes with a white rim.
        val fringe = 0.55.dp.toPx() * lensAlpha
        drawRoundRect(
            color = Color(0xFFFF5B7A).copy(alpha = 0.13f * lensAlpha),
            topLeft = Offset(lensLeft + fringe, lensTop + fringe * 0.4f),
            size = Size(lensWidth - fringe * 2f, lensHeight - fringe * 0.8f),
            cornerRadius = CornerRadius(lensRadius),
            style = Stroke(width = 0.8.dp.toPx()),
        )
        drawRoundRect(
            color = Color(0xFF31C8FF).copy(alpha = 0.11f * lensAlpha),
            topLeft = Offset(lensLeft - fringe, lensTop - fringe * 0.4f),
            size = Size(lensWidth + fringe * 2f, lensHeight + fringe * 0.8f),
            cornerRadius = CornerRadius(lensRadius),
            style = Stroke(width = 0.8.dp.toPx()),
        )
        drawRoundRect(
            brush = Brush.verticalGradient(
                colors = listOf(
                    HezhiColors.Paper.copy(alpha = 0.94f * lensAlpha),
                    HezhiColors.Paper.copy(alpha = 0.32f * lensAlpha),
                    HezhiColors.Paper.copy(alpha = 0.74f * lensAlpha),
                ),
                startY = lensTop,
                endY = lensTop + lensHeight,
            ),
            topLeft = Offset(lensLeft + 0.5f, lensTop + 0.5f),
            size = Size(lensWidth - 1f, lensHeight - 1f),
            cornerRadius = CornerRadius(lensRadius),
            style = Stroke(width = 1.1.dp.toPx()),
        )
    }
}

private fun DrawScope.drawLiquidField(layout: LiquidGlassLayout, engine: LiquidGlassEngine) {
    val x = layout.barX
    val y = layout.barY
    val w = layout.barW
    val h = layout.barH
    val p = (engine.selx / 3f).coerceIn(0f, 1f)

    // Transparent/colour bands in the glass. The reference refracts a vivid feed; the
    // school app's analogous source is its Air palette (ice blue / mint / silver).
    drawRoundRect(
        brush = Brush.linearGradient(
            colors = listOf(
                Color.Transparent,
                GlassBlue.copy(alpha = 0.34f),
                HezhiColors.Paper.copy(alpha = 0.06f),
                GlassMint.copy(alpha = 0.31f),
                GlassWarm.copy(alpha = 0.26f),
            ),
            start = Offset(x, y),
            end = Offset(x + w, y + h),
        ),
        topLeft = Offset(x, y),
        size = Size(w, h),
        cornerRadius = CornerRadius(h / 2f),
    )

    val blueCenter = Offset(x + w * (0.16f + 0.18f * p), y + h * 0.32f)
    val mintCenter = Offset(x + w * (0.84f - 0.12f * p), y + h * 0.72f)
    val warmCenter = Offset(x + w * (0.53f + 0.06f * p), y + h * 0.94f)
    val blueRadius = h * 1.02f
    val mintRadius = h * 0.94f
    val warmRadius = h * 0.66f
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(GlassBlue.copy(alpha = 0.62f), Color.Transparent),
            center = blueCenter,
            radius = blueRadius,
        ),
        radius = blueRadius,
        center = blueCenter,
    )
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(GlassMint.copy(alpha = 0.55f), Color.Transparent),
            center = mintCenter,
            radius = mintRadius,
        ),
        radius = mintRadius,
        center = mintCenter,
    )
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(GlassWarm.copy(alpha = 0.40f), Color.Transparent),
            center = warmCenter,
            radius = warmRadius,
        ),
        radius = warmRadius,
        center = warmCenter,
    )
    // A soft white caustic along the upper-left edge.
    val highlightCenter = Offset(x + w * (0.32f + 0.06f * p), y + h * 0.16f)
    val highlightRadius = h * 0.78f
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(HezhiColors.Paper.copy(alpha = 0.55f), Color.Transparent),
            center = highlightCenter,
            radius = highlightRadius,
        ),
        radius = highlightRadius,
        center = highlightCenter,
    )
}

private fun DrawScope.drawTabContents(
    engine: LiquidGlassEngine,
    selected: Int,
    layout: LiquidGlassLayout,
    iconPainters: List<Painter>,
    labels: List<TextLayoutResult>,
    selectedLabels: List<TextLayoutResult>,
    iconSize: Float,
    iconCenterY: Float,
    labelTop: Float,
) {
    iconPainters.forEachIndexed { index, painter ->
        val centerX = layout.barX + layout.tabPad + layout.tabW * (index + 0.5f)
        val isSelected = index == selected
        val nearK = (1f - abs(engine.selx - index)).coerceIn(0f, 1f)
        val tint = androidx.compose.ui.graphics.lerp(HezhiColors.Titanium, HezhiPageTokens.PrimaryButton, nearK)
        val iconScale = 1f + 0.06f * nearK
        val iconSide = iconSize * iconScale
        val labelLayout = if (isSelected) selectedLabels[index] else labels[index]
        val iconLeft = centerX - iconSide / 2f
        val iconTop = iconCenterY - iconSide / 2f
        withTransform({ translate(left = iconLeft, top = iconTop) }) {
            with(painter) {
                draw(
                    size = Size(iconSide, iconSide),
                    colorFilter = ColorFilter.tint(tint),
                )
            }
        }
        drawText(
            textLayoutResult = labelLayout,
            color = tint,
            topLeft = Offset(centerX - labelLayout.size.width / 2f, labelTop),
        )
    }
}
