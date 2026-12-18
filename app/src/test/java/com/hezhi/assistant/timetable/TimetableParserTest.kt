package com.hezhi.assistant.timetable

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class TimetableParserTest {
    private val width = 1240
    private val left = 110
    private val days = listOf("星期一", "星期二", "星期三", "星期四", "星期五")
    private val periods = listOf("1-2节", "3-4节", "5-6节", "7-8节", "9-10节")
    private val dayWidth = (width - left - 40) / days.size
    private val gridTop = 310
    private val rowHeight = 202

    private data class Course(
        val day: Int,
        val row: Int,
        val name: String,
        val weeks: String,
        val room: String,
    )

    private val courses = listOf(
        Course(0, 0, "高等数学", "1-16周", "教A101"),
        Course(0, 1, "大学英语", "1-16周", "教B203"),
        Course(1, 0, "计算机应用基础", "1-16周", "实训楼302"),
        Course(1, 2, "体育与健康", "2-16周", "体育馆"),
        Course(2, 1, "电工电子技术", "1-8周", "实训楼105"),
        Course(2, 3, "机械制图", "1-16周(单)", "教C204"),
        Course(3, 0, "思想政治", "1-16周", "教A205"),
        Course(3, 2, "数字媒体技术", "1-8周", "机房401"),
        Course(4, 1, "英语听说", "1-16周", "语音室202"),
        Course(4, 3, "劳动教育", "1-8周", "教B101"),
    )

    private fun line(
        text: String,
        left: Int,
        top: Int,
        width: Int,
        height: Int = 36,
    ): OcrLine = OcrLine(text, left, top, left + width, top + height, 0.94f)

    private fun simulatedOcr(looseWeeks: Boolean = false): List<OcrLine> {
        val out = mutableListOf<OcrLine>()
        // 标题与说明：应被忽略
        out += line("合肥职业技术学校", 60, 44, 420, 50)
        out += line("2026—2027学年 第一学期 课程表", 60, 108, 520, 40)
        out += line("2026.09 — 2027.01", 60, 162, 300, 32)

        // 表头
        out += line("节次", 45, 250, 58, 38)
        days.forEachIndexed { i, day ->
            val center = left + dayWidth * (i + 0.5f)
            out += line(day, (center - 48).toInt(), 250, 96, 38)
        }

        // 左侧节次标签
        periods.forEachIndexed { r, label ->
            val centerY = gridTop + r * rowHeight + rowHeight / 2
            out += line(label, 15, centerY - 18, 82, 36)
        }

        // 课程块
        courses.forEach { c ->
            val x0 = left + c.day * dayWidth + 10
            val x1 = left + (c.day + 1) * dayWidth - 10
            val y0 = gridTop + c.row * rowHeight + 10
            val tx = x0 + 28
            val maxChars = 5
            val nameChunks = if (c.name.length <= maxChars) {
                listOf(c.name)
            } else {
                c.name.chunked(maxChars)
            }
            var ty = y0 + 18
            nameChunks.forEach { part ->
                out += line(part, tx, ty, 30 * part.length, 38)
                ty += 38
            }
            ty += 4
            val weekText = if (looseWeeks) {
                when (c.weeks) {
                    "1-16周" -> "1-165" // 模拟 ML Kit 把“周”读成 5
                    "1-16周(单)" -> "1-165(单)" // 模拟“周”被读成 5
                    else -> c.weeks.removeSuffix("周")
                }
            } else {
                c.weeks
            }
            out += line(weekText, tx, ty, 24 * weekText.length, 30)
            ty += 32
            out += line(c.room, tx, ty, 24 * c.room.length.coerceAtMost(6), 30)
            // 确保内容在块内
            assertTrue(x1 > tx)
        }

        // 页脚：应作为噪声丢弃
        out += line("（样本由 tools/make_sample_timetable.py 合成，仅用于 OCR 回归，不含真实个人信息）", 60, 1364, 1050, 26)
        return out
    }

    @Test
    fun parsesGridTimetableFromGeometry() {
        val result = TimetableParser.parse(simulatedOcr())
        assertEquals(10, result.courses.size)
        result.courses.forEach { parsed ->
            val expected = courses.firstOrNull {
                it.name == parsed.name && it.day + 1 == parsed.weekday
            }
            assertTrue("unexpected course ${parsed.name}", expected != null)
            expected!!
            assertEquals(expected.weeks, parsed.weeks)
            assertEquals(expected.room, parsed.classroom)
            assertEquals(expected.row * 2 + 1, parsed.startPeriod)
            assertEquals(expected.row * 2 + 2, parsed.endPeriod)
            assertTrue(parsed.confidence > 0.9f)
        }
        assertTrue(result.rawText.contains("高等数学"))
        assertTrue(result.rawText.contains("计算机应用") && result.rawText.contains("基础"))
    }

    @Test
    fun weekRangeWithParityIsNormalized() {
        val result = TimetableParser.parse(simulatedOcr())
        val mechanical = result.courses.first { it.name == "机械制图" }
        assertEquals("1-16周(单)", mechanical.weeks)
        assertEquals(3, mechanical.weekday)
        assertEquals(7, mechanical.startPeriod)
        assertEquals(8, mechanical.endPeriod)
    }

    @Test
    fun parsesMlKitLooseWeekLines() {
        val result = TimetableParser.parse(simulatedOcr(looseWeeks = true))
        assertEquals(10, result.courses.size)
        result.courses.forEach { parsed ->
            val expected = courses.firstOrNull {
                it.name == parsed.name && it.day + 1 == parsed.weekday
            }
            assertTrue("unexpected course ${parsed.name}", expected != null)
            expected!!
            assertEquals(expected.weeks, parsed.weeks)
            assertEquals(expected.room, parsed.classroom)
        }
        assertTrue(result.warnings.isEmpty())
    }

    @Test
    fun emptyOcrIsReportedNotCrashed() {
        val result = TimetableParser.parse(emptyList())
        assertTrue(result.courses.isEmpty())
        assertTrue(result.warnings.any { it.contains("OCR") })
    }

    @Test
    fun ignoresVerificationLikeLines() {
        // 没有周次/教室等课程元数据的噪声块不应生成课程
        val noise = listOf(
            line("合肥职业技术学校", 60, 40, 400, 48),
            line("星期一", 200, 250, 80, 36),
            line("星期二", 420, 250, 80, 36),
            line("星期三", 640, 250, 80, 36),
            line("1-2节", 10, 380, 80, 32),
            line("备注：请以教务处通知为准", 300, 500, 300, 30),
        )
        val result = TimetableParser.parse(noise)
        assertTrue(result.courses.isEmpty())
    }
}
