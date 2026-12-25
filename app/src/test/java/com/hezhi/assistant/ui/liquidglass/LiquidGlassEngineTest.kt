package com.hezhi.assistant.ui.liquidglass

import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class LiquidGlassEngineTest {
    @Test
    fun referenceSpringAndTimingConstantsArePreserved() {
        assertEquals(5.5f, LiquidGlassMotion.LOOP_SECONDS, 0f)
        assertEquals(0.5f, LiquidGlassMotion.START_DELAY_SECONDS, 0f)
        assertEquals(960f, LiquidGlassMotion.PAGE_HEIGHT, 0f)
        assertEquals(3.5f, LiquidGlassMotion.IDLE_RESUME_SECONDS, 0f)
        assertEquals(0.1f, LiquidGlassMotion.DT_CLAMP_SECONDS, 0f)
        assertEquals(240f, LiquidGlassMotion.SUBSTEPS_PER_SECOND, 0f)

        assertEquals(230f, LiquidGlassMotion.SELECTION_STIFFNESS, 0f)
        assertEquals(22f, LiquidGlassMotion.SELECTION_DAMPING, 0f)
        assertEquals(420f, LiquidGlassMotion.DRAG_STIFFNESS, 0f)
        assertEquals(30f, LiquidGlassMotion.DRAG_DAMPING, 0f)
        assertEquals(340f, LiquidGlassMotion.LIFT_STIFFNESS, 0f)
        assertEquals(27f, LiquidGlassMotion.LIFT_DAMPING, 0f)
        assertEquals(150f, LiquidGlassMotion.OPEN_STIFFNESS, 0f)
        assertEquals(14.5f, LiquidGlassMotion.OPEN_DAMPING_OPEN, 0f)
        assertEquals(19f, LiquidGlassMotion.OPEN_DAMPING_CLOSE, 0f)
        assertEquals(15f, LiquidGlassMotion.OPEN_DAMPING_DEFAULT, 0f)
        assertEquals(520f, LiquidGlassMotion.PRESS_STIFFNESS, 0f)
        assertEquals(30f, LiquidGlassMotion.PRESS_DAMPING, 0f)
        assertEquals(130f, LiquidGlassMotion.TITLE_STIFFNESS, 0f)
        assertEquals(23f, LiquidGlassMotion.TITLE_DAMPING, 0f)
        assertEquals(420f, LiquidGlassMotion.TILE_STIFFNESS, 0f)
        assertEquals(30f, LiquidGlassMotion.TILE_DAMPING, 0f)

        assertArrayEquals(
            floatArrayOf(0.3f, 1.66f, 2.12f, 2.3f, 2.7f, 2.88f, 3.16f, 3.28f, 4.42f, 4.54f),
            LiquidGlassMotion.EVENT_TIMES,
            0f,
        )
        assertArrayEquals(
            intArrayOf(1, 2, 3, 4, 5, 4, 6, 7, 6, 8),
            LiquidGlassMotion.EVENT_CODES,
        )
        assertEquals(0.5f, LiquidGlassMotion.smooth(0.5f), 0f)
        assertEquals(1f, LiquidGlassMotion.smooth(2f), 0f)
        assertEquals(0f, LiquidGlassMotion.smooth(-1f), 0f)
    }

    @Test
    fun selectionSpringSettlesOnTheChosenTab() {
        val engine = LiquidGlassEngine(initialSelected = 0)
        engine.select(2)
        repeat(240) { engine.update(1f / 60f) }
        assertEquals(2, engine.selected)
        assertEquals(2f, engine.selx, 0.002f)
        assertTrue(kotlin.math.abs(engine.selv) < 0.005f)
        assertFalse(engine.isAnimating())
    }

    @Test
    fun dragReleaseSelectsTheNearestTabWithReferenceGestureMath() {
        val layout = LiquidGlassLayout(
            barX = 0f, barY = 0f, barW = 400f, barH = 64f,
            tabPad = 6f, tabW = (400f - 2f * 6f) / 4f,
        )
        val engine = LiquidGlassEngine(initialSelected = 0)
        val tabTwo = layout.tabPad + layout.tabW * 2.5f
        engine.touchDown(layout, tabTwo, 32f)
        assertTrue(engine.touching)
        assertEquals(2f, engine.selt, 0.001f)
        engine.touchMove(layout, layout.tabPad + layout.tabW * 3.4f)
        assertTrue(engine.touchUp())
        assertEquals(3, engine.selected)
        assertFalse(engine.touching)
        assertEquals(230f, engine.selk, 0f)
        assertEquals(22f, engine.selc, 0f)
    }

    @Test
    fun fiveTabBarCanTrackAndSelectTheLastTab() {
        val layout = LiquidGlassLayout(
            barX = 0f, barY = 0f, barW = 400f, barH = 64f,
            tabPad = 6f, tabW = (400f - 2f * 6f) / 5f,
        )
        val engine = LiquidGlassEngine(initialSelected = 0, tabCount = 5)
        engine.track(4.2f)
        assertEquals(4, engine.selected)
        assertEquals(4f, engine.selx, 0.001f)
        engine.touchDown(layout, layout.tabPad + layout.tabW * 4.5f, 32f)
        assertEquals(4f, engine.selt, 0.001f)
        engine.touchMove(layout, layout.tabPad + layout.tabW * 4.9f)
        assertTrue(engine.touchUp())
        assertEquals(4, engine.selected)
    }

    @Test
    fun autoDemoUsesTheReferenceLoopAndStopsForTouches() {
        val engine = LiquidGlassEngine(initialSelected = 0, autoMode = true)
        engine.update(0.1f)
        assertTrue(engine.auto)
        // 5.5 s + start delay is enough for the first complete event schedule.
        repeat(70) { engine.update(0.1f) }
        assertTrue(engine.selected in 0..3)
        assertTrue(engine.isAnimating())
        engine.touchDown(
            LiquidGlassLayout(
                barX = 0f, barY = 0f, barW = 400f, barH = 64f,
                tabPad = 6f, tabW = (400f - 2f * 6f) / 4f,
            ),
            50f,
            32f,
        )
        engine.touchUp()
        assertFalse(engine.auto)
        assertTrue(engine.isAnimating()) // demo keeps the frame clock alive for idle resume
    }
}
