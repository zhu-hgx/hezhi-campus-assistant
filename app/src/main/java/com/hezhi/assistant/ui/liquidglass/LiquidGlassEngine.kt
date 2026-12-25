package com.hezhi.assistant.ui.liquidglass

import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.max
import kotlin.math.min

/**
 * 运动参数直接取自 Stringers 的 Liquid Glass Floating Tab Bar 参考实现
 * （https://stringers.io/motion/code/expo/liquid-glass-floating-tabbar.tsx，
 * 本地快照：reference/stringers-motion/liquid-glass-floating-tabbar.tsx）。
 *
 * 参考实现是 Expo/Reanimated，它没有用 withSpring/withTiming，而是在
 * useFrameCallback 里手写半隐式欧拉弹簧积分。这里保留相同的刚度、阻尼、
 * 子步长、时间夹取、自动演示时序与 smooth 缓动，方便逐项对照。
 */
object LiquidGlassMotion {
    const val LOOP_SECONDS = 5.5f
    const val START_DELAY_SECONDS = 0.5f
    const val PAGE_HEIGHT = 960f
    const val IDLE_RESUME_SECONDS = 3.5f
    const val DT_CLAMP_SECONDS = 0.1f
    const val SUBSTEPS_PER_SECOND = 240f

    // Reference makeEngine()/fire()/touchDown() 中的弹簧与阻尼系数。
    const val SELECTION_STIFFNESS = 230f
    const val SELECTION_DAMPING = 22f
    const val DRAG_STIFFNESS = 420f
    const val DRAG_DAMPING = 30f
    const val LIFT_STIFFNESS = 340f
    const val LIFT_DAMPING = 27f
    const val OPEN_STIFFNESS = 150f
    const val OPEN_DAMPING_OPEN = 14.5f
    const val OPEN_DAMPING_CLOSE = 19f
    const val OPEN_DAMPING_DEFAULT = 15f
    const val PRESS_STIFFNESS = 520f
    const val PRESS_DAMPING = 30f
    const val TITLE_STIFFNESS = 130f
    const val TITLE_DAMPING = 23f
    const val TILE_STIFFNESS = 420f
    const val TILE_DAMPING = 30f

    /** Reference fire() 的自动演示 (time, code) 表，code 1..8 原样保留。 */
    val EVENT_TIMES = floatArrayOf(0.3f, 1.66f, 2.12f, 2.3f, 2.7f, 2.88f, 3.16f, 3.28f, 4.42f, 4.54f)
    val EVENT_CODES = intArrayOf(1, 2, 3, 4, 5, 4, 6, 7, 6, 8)

    fun smooth(v: Float): Float {
        val t = min(1f, max(0f, v))
        return t * t * (3f - 2f * t)
    }

    fun clamp01(v: Float): Float = min(1f, max(0f, v))
}

/** 参考实现 makeLayout() 中与引擎交互相关的几何尺寸（单位：画布像素）。 */
data class LiquidGlassLayout(
    val barX: Float,
    val barY: Float,
    val barW: Float,
    val barH: Float,
    val tabPad: Float,
    val tabW: Float,
    val hasPlus: Boolean = false,
    val plusX: Float = 0f,
    val plusY: Float = 0f,
    val plusR: Float = 0f,
    val panelH: Float = 0f,
    val panelTopPad: Float = 0f,
    val rowH: Float = 0f,
    val pfX: Float = 0f,
    val pfY: Float = 0f,
    val tilePadX: Float = 0f,
    val tileColW: Float = 0f,
)

/**
 * 参考实现 makeEngine() 的原样移植。字段名保持原缩写，便于对照上游 update()。
 * 生产底栏只使用 selected/lift 弹簧；plus、抽屉、标题、瓦片弹簧仍然保留，
 * 供完整的参考演示场景/后续扩展复用。
 */
class LiquidGlassEngine(
    initialSelected: Int = 0,
    autoMode: Boolean = false,
    tabCount: Int = 4,
) {
    private val maxIndex: Int = (tabCount - 1).coerceAtLeast(0)

    // selection capsule / lens
    var selx: Float = initialSelected.toFloat()
    var selv: Float = 0f
    var selt: Float = initialSelected.toFloat()
    var selk: Float = LiquidGlassMotion.SELECTION_STIFFNESS
    var selc: Float = LiquidGlassMotion.SELECTION_DAMPING

    // magnifier lift
    var liftx: Float = 0f
    var liftv: Float = 0f
    var liftt: Float = 0f

    // plus -> action drawer
    var openx: Float = 0f
    var openv: Float = 0f
    var opent: Float = 0f
    var openc: Float = LiquidGlassMotion.OPEN_DAMPING_DEFAULT
    var ppx: Float = 0f
    var ppv: Float = 0f
    var ppt: Float = 0f

    // page title crossfade
    var ttx: Float = 1f
    var ttv: Float = 0f
    var ttt: Float = 1f

    // 11 drawer tile springs
    val tpx: FloatArray = FloatArray(11)
    val tpv: FloatArray = FloatArray(11)
    val tpt: FloatArray = FloatArray(11)

    var selected: Int = initialSelected
    var titleFrom: Int = initialSelected
    var titleTo: Int = initialSelected
    var drawerOpen: Boolean = false
    var auto: Boolean = autoMode
    var autoMode: Boolean = autoMode
    var cycle: Float = if (autoMode) -LiquidGlassMotion.START_DELAY_SECONDS else 0f
    var clock: Float = if (autoMode) -LiquidGlassMotion.START_DELAY_SECONDS else 0f
    var nextEvent: Int = 0
    var autoDragging: Boolean = false
    var touching: Boolean = false
    var mode: Int = 0
    var modeTile: Int = 0
    var lastUser: Float = -1000f
    var now: Float = 0f

    /**
     * Snap the drawn capsule to [position] for the current frame.
     * Used while a pager drag is already providing the continuous position, so the
     * highlight does not lag one spring step behind the page.
     */
    fun track(position: Float) {
        val clamped = position.coerceIn(0f, maxIndex.toFloat())
        selt = clamped
        selx = clamped
        selv = 0f
        selected = kotlin.math.round(clamped).toInt().coerceIn(0, maxIndex)
    }

    fun select(index: Int) {
        val target = index.coerceIn(0, maxIndex)
        selected = target
        selt = target.toFloat()
        if (titleTo != target) {
            titleFrom = titleTo
            titleTo = target
            ttx = 0f
            ttv = 0f
            ttt = 1f
        }
    }

    fun setOpen(open: Boolean) {
        drawerOpen = open
        opent = if (open) 1f else 0f
        openc = if (open) {
            LiquidGlassMotion.OPEN_DAMPING_OPEN
        } else {
            LiquidGlassMotion.OPEN_DAMPING_CLOSE
        }
    }

    fun fire(code: Int) {
        when (code) {
            1 -> {
                autoDragging = true
                liftt = 1f
                selk = LiquidGlassMotion.DRAG_STIFFNESS
                selc = LiquidGlassMotion.DRAG_DAMPING
            }
            2 -> {
                autoDragging = false
                liftt = 0f
                selk = LiquidGlassMotion.SELECTION_STIFFNESS
                selc = LiquidGlassMotion.SELECTION_DAMPING
                select(2)
            }
            3 -> {
                liftt = 0.6f
                select(3)
            }
            4 -> {
                liftt = 0f
            }
            5 -> {
                liftt = 0.6f
                select(0)
            }
            6 -> {
                ppt = 1f
            }
            7 -> {
                ppt = 0f
                setOpen(true)
            }
            8 -> {
                ppt = 0f
                setOpen(false)
            }
        }
    }

    fun stopAuto() {
        if (auto) {
            auto = false
            autoDragging = false
            liftt = 0f
            ppt = 0f
            selk = LiquidGlassMotion.SELECTION_STIFFNESS
            selc = LiquidGlassMotion.SELECTION_DAMPING
            selt = selected.toFloat()
        }
    }

    fun dragPos(p: Float): Float {
        if (p < 1.12f) {
            return 3f * LiquidGlassMotion.smooth((p - 0.46f) / 0.58f)
        }
        return 3f - LiquidGlassMotion.smooth((p - 1.16f) / 0.36f)
    }

    /**
     * 与参考 update() 相同的半隐式欧拉积分。dt 夹到 0.1s，并按 240Hz 子步积分。
     */
    fun update(dtRaw: Float) {
        if (dtRaw <= 0f) return
        val dt = min(dtRaw, LiquidGlassMotion.DT_CLAMP_SECONDS)
        now += dt
        clock += dt

        if (autoMode && !auto && !touching && now - lastUser > LiquidGlassMotion.IDLE_RESUME_SECONDS) {
            // Resume the show (reference: cycle=-0.9, select(0), close drawer)
            auto = true
            cycle = -0.9f
            nextEvent = 0
            autoDragging = false
            liftt = 0f
            ppt = 0f
            selk = LiquidGlassMotion.SELECTION_STIFFNESS
            selc = LiquidGlassMotion.SELECTION_DAMPING
            select(0)
            setOpen(false)
        }

        if (auto) {
            cycle += dt
            if (cycle >= LiquidGlassMotion.LOOP_SECONDS) {
                while (nextEvent < LiquidGlassMotion.EVENT_TIMES.size) {
                    fire(LiquidGlassMotion.EVENT_CODES[nextEvent])
                    nextEvent += 1
                }
                cycle -= LiquidGlassMotion.LOOP_SECONDS
                nextEvent = 0
            }
            while (nextEvent < LiquidGlassMotion.EVENT_TIMES.size &&
                LiquidGlassMotion.EVENT_TIMES[nextEvent] <= cycle
            ) {
                fire(LiquidGlassMotion.EVENT_CODES[nextEvent])
                nextEvent += 1
            }
            if (autoDragging) {
                selt = dragPos(cycle)
            }
        }

        val n = max(1, ceil(dt * LiquidGlassMotion.SUBSTEPS_PER_SECOND).toInt())
        val h = dt / n
        repeat(n) {
            selv += (-selk * (selx - selt) - selc * selv) * h
            selx += selv * h

            liftv += (-LiquidGlassMotion.LIFT_STIFFNESS * (liftx - liftt) - LiquidGlassMotion.LIFT_DAMPING * liftv) * h
            liftx += liftv * h

            openv += (-LiquidGlassMotion.OPEN_STIFFNESS * (openx - opent) - openc * openv) * h
            openx += openv * h

            ppv += (-LiquidGlassMotion.PRESS_STIFFNESS * (ppx - ppt) - LiquidGlassMotion.PRESS_DAMPING * ppv) * h
            ppx += ppv * h

            ttv += (-LiquidGlassMotion.TITLE_STIFFNESS * (ttx - ttt) - LiquidGlassMotion.TITLE_DAMPING * ttv) * h
            ttx += ttv * h

            for (i in 0..10) {
                tpv[i] += (-LiquidGlassMotion.TILE_STIFFNESS * (tpx[i] - tpt[i]) -
                    LiquidGlassMotion.TILE_DAMPING * tpv[i]) * h
                tpx[i] += tpv[i] * h
            }
        }
    }

    /** 是否还需要继续排帧。参考实现永远排帧；生产底栏在弹簧静止后停止以省电。 */
    fun isAnimating(tolerance: Float = 0.0015f): Boolean {
        // The reference demo always runs a frame callback (including the 3.5s idle
        // resume countdown). For a demo instance we keep doing the same; the
        // production bar uses autoMode=false and stops when all springs settle.
        if (autoMode) return true
        if (touching) return true
        if (abs(selx - selt) > tolerance || abs(selv) > tolerance) return true
        if (abs(liftx - liftt) > tolerance || abs(liftv) > tolerance) return true
        if (abs(openx - opent) > tolerance || abs(openv) > tolerance) return true
        if (abs(ppx - ppt) > tolerance || abs(ppv) > tolerance) return true
        if (abs(ttx - ttt) > tolerance || abs(ttv) > tolerance) return true
        for (i in 0..10) {
            if (abs(tpx[i] - tpt[i]) > tolerance || abs(tpv[i]) > tolerance) return true
        }
        return false
    }

    // ------------------------------------------------------------------ reference touch logic

    private fun tabIndex(layout: LiquidGlassLayout, x: Float): Float =
        (x - layout.barX - layout.tabPad) / layout.tabW - 0.5f

    private fun tileCenter(layout: LiquidGlassLayout, index: Int): Pair<Float, Float> {
        val col = index % 4
        val row = index / 4
        return (layout.pfX + layout.tilePadX + layout.tileColW * (col + 0.5f)) to
            (layout.pfY + layout.panelTopPad + layout.rowH * row + 17f)
    }

    fun touchDown(layout: LiquidGlassLayout, x: Float, y: Float) {
        stopAuto()
        touching = true
        if (layout.hasPlus) {
            val dx = x - layout.plusX
            val dy = y - layout.plusY
            val pr = layout.plusR + 10f
            if (dx * dx + dy * dy < pr * pr) {
                mode = 2
                ppt = 1f
                return
            }
        }
        if (drawerOpen && layout.hasPlus) {
            if (x >= layout.pfX && x <= layout.pfX + layout.barW &&
                y >= layout.pfY && y <= layout.pfY + layout.panelH
            ) {
                var best = -1
                var bestDistance = 30f
                for (i in 0..10) {
                    val center = tileCenter(layout, i)
                    val d = kotlin.math.hypot(
                        (x - center.first).toDouble(),
                        (y - (center.second + 6f)).toDouble(),
                    ).toFloat()
                    if (d < bestDistance) {
                        bestDistance = d
                        best = i
                    }
                }
                if (best >= 0) {
                    mode = 3
                    modeTile = best
                    tpt[best] = 1f
                } else {
                    mode = 0
                }
            } else {
                mode = 4
            }
            return
        }
        if (x >= layout.barX - 8f && x <= layout.barX + layout.barW + 8f &&
            y >= layout.barY - 12f && y <= layout.barY + layout.barH + 12f
        ) {
            mode = 1
            liftt = 1f
            selk = LiquidGlassMotion.DRAG_STIFFNESS
            selc = LiquidGlassMotion.DRAG_DAMPING
            selt = min(maxIndex.toFloat(), max(0f, tabIndex(layout, x)))
        } else {
            mode = 0
        }
    }

    fun touchMove(layout: LiquidGlassLayout, x: Float) {
        if (mode == 1) {
            // Hard edge: the pager has no page before the first or after the last tab,
            // so the drag target must not travel into the reference's rubber-band range.
            selt = min(maxIndex.toFloat(), max(0f, tabIndex(layout, x)))
        }
    }

    /** Returns true when release committed a navigation change (reference haptic tick). */
    fun touchUp(): Boolean {
        touching = false
        lastUser = now
        val currentMode = mode
        mode = 0
        return when (currentMode) {
            1 -> {
                liftt = 0f
                selk = LiquidGlassMotion.SELECTION_STIFFNESS
                selc = LiquidGlassMotion.SELECTION_DAMPING
                select(min(maxIndex, max(0, kotlin.math.round(selt).toInt())))
                true
            }
            2 -> {
                ppt = 0f
                setOpen(!drawerOpen)
                true
            }
            3 -> {
                tpt[modeTile] = 0f
                setOpen(false)
                true
            }
            4 -> {
                setOpen(false)
                false
            }
            else -> false
        }
    }
}
