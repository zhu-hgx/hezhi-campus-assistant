package com.hezhi.assistant.timetable

import java.time.LocalDate

/** 24 节气（21 世纪常用近似公式），用于日历小字。 */
object SolarTerms {
    private val names = listOf(
        "小寒", "大寒", "立春", "雨水", "惊蛰", "春分", "清明", "谷雨",
        "立夏", "小满", "芒种", "夏至", "小暑", "大暑", "立秋", "处暑",
        "白露", "秋分", "寒露", "霜降", "立冬", "小雪", "大雪", "冬至",
    )

    private val c21 = listOf(
        5.4055, 20.12, 3.87, 18.73, 5.63, 20.646, 4.81, 20.1,
        5.52, 21.04, 5.678, 21.37, 7.108, 22.83, 7.5, 23.13,
        7.646, 23.042, 8.318, 23.438, 7.438, 22.36, 7.18, 21.94,
    )
    private val c20 = listOf(
        6.11, 20.84, 4.6295, 19.4599, 6.3826, 21.4155, 5.59, 20.888,
        6.318, 21.86, 6.5, 22.20, 7.928, 23.65, 8.35, 23.95,
        8.44, 23.822, 9.098, 24.218, 8.218, 23.08, 7.9, 22.60,
    )

    fun on(date: LocalDate): String? {
        val year = date.year
        val y = year % 100
        val c = if (year >= 2000) c21 else c20
        names.forEachIndexed { index, name ->
            val day = (y * 0.2422 + c[index]).toInt() - (if (year >= 2000) y / 4 else (y - 1) / 4)
            if (day == date.dayOfMonth) return name
        }
        return null
    }
}
