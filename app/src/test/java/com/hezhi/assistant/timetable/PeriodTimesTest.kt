package com.hezhi.assistant.timetable

import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.LocalTime

class PeriodTimesTest {
    private val rule = PeriodRule(eveningCount = 2)

    @Test
    fun changingFirstPeriodReflowsMorningAndKeepsAfternoonAndEveningAnchors() {
        val next = PeriodTimes.adjustStart(rule, PeriodTimes.generate(rule), 1, LocalTime.of(8, 10))
        assertEquals("08:10", next.first { it.period == 1 }.startText())
        assertEquals("09:00", next.first { it.period == 2 }.startText())
        assertEquals("10:05", next.first { it.period == 3 }.startText())
        assertEquals("14:00", next.first { it.period == 5 }.startText())
        assertEquals("19:00", next.first { it.period == 9 }.startText())
    }

    @Test
    fun changingMorningPeriodKeepsAfternoonAnchor() {
        val next = PeriodTimes.adjustStart(rule, PeriodTimes.generate(rule), 4, LocalTime.of(11, 0))
        assertEquals("11:00", next.first { it.period == 4 }.startText())
        assertEquals("14:00", next.first { it.period == 5 }.startText())
        assertEquals("19:00", next.first { it.period == 9 }.startText())
    }

    @Test
    fun changingAfternoonPeriodKeepsEveningAnchor() {
        val next = PeriodTimes.adjustStart(rule, PeriodTimes.generate(rule), 6, LocalTime.of(15, 0))
        assertEquals("15:00", next.first { it.period == 6 }.startText())
        assertEquals("19:00", next.first { it.period == 9 }.startText())
    }

    @Test
    fun customMiddlePeriodSurvivesSaveAndReload() {
        val dailyRule = PeriodTimes.defaultRule()
        val edited = PeriodTimes.adjustStart(
            dailyRule,
            PeriodTimes.generate(dailyRule),
            3,
            LocalTime.of(10, 20),
        )

        val restored = PeriodTimes.parse(PeriodTimes.encode(dailyRule, edited))

        assertEquals("10:20", restored.first { it.period == 3 }.startText())
        assertEquals("11:05", restored.first { it.period == 3 }.endText())
        assertEquals("11:10", restored.first { it.period == 4 }.startText())
        assertEquals(edited, restored)
    }

    @Test
    fun customFirstAndAfternoonAnchorsAlsoSurviveSaveAndReload() {
        val dailyRule = PeriodTimes.defaultRule()
        val edited = PeriodTimes.adjustStart(
            dailyRule,
            PeriodTimes.generate(dailyRule),
            1,
            LocalTime.of(8, 30),
        )
        val encodedRule = dailyRule.copy(firstHour = 8, firstMinute = 30)

        val restored = PeriodTimes.parse(PeriodTimes.encode(encodedRule, edited))

        assertEquals(edited, restored)
    }
}
