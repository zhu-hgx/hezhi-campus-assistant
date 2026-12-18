package com.hezhi.assistant.timetable

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * 使用用户提供的「26建工转段班课表」图像在宿主上用 RapidOCR 跑出的文本行作为夹具，
 * 验证真实课表中常见的排版：全周周次、中文节次行、同一单元格多门课、
 * 教师行、教室与教师粘连、相邻两列课程名被 OCR 合并、行首装饰符等。
 *
 * 注：夹具文字做了教师姓名脱敏；Android 端实际使用 ML Kit，这个夹具主要回归版面解析。
 */
class RealTimetableParserTest {
    private data class Expected(
        val name: String,
        val weekday: Int,
        val start: Int,
        val end: Int,
        val weeks: String,
        val classroom: String,
    )

    private fun loadFixture(): List<OcrLine> {
        val stream = javaClass.classLoader!!.getResourceAsStream("user_timetable_ocr.tsv")
            ?: error("fixture missing")
        return stream.bufferedReader(Charsets.UTF_8).useLines { lines ->
            lines.filter { it.isNotBlank() }.map { raw ->
                val parts = raw.split('\t')
                val box = parts[0].split(',')
                OcrLine(
                    text = parts[1],
                    left = box[0].toInt(),
                    top = box[1].toInt(),
                    right = box[2].toInt(),
                    bottom = box[3].toInt(),
                    confidence = parts.getOrNull(2)?.toFloatOrNull() ?: 1f,
                )
            }.toList()
        }
    }

    private fun key(e: Expected) =
        "${e.name}|${e.weekday}|${e.start}-${e.end}|${e.weeks}|${e.classroom}"

    @Test
    fun parsesRealHaBasedTimetableLayout() {
        val lines = loadFixture()
        val result = TimetableParser.parse(lines)
        val expected = listOf(
            Expected("大学美育", 1, 1, 2, "2-15周", "教学楼C-206教室"),
            Expected("建筑施工技术", 1, 3, 4, "2-19周", "教学楼C-206教室"),
            Expected("劳动教育I", 1, 5, 6, "6-9周", "教学楼C-206教室"),
            Expected("工程招投标与合同管理", 1, 7, 8, "2-19周", "教学楼C-206教室"),
            Expected("建筑结构", 2, 1, 2, "2-19周", "教学楼C-206教室"),
            Expected("建筑结构", 3, 1, 2, "2-19周", "教学楼C-206教室"),
            Expected("建筑工程监理概论", 3, 3, 4, "2-19周", "教学楼C-206教室"),
            Expected("大学生职业发展与就业指导", 2, 5, 6, "6-11周", "教学楼B-303教室"),
            Expected("大学生心理健康教育", 2, 5, 6, "12-19周", "教学楼B-303教室"),
            Expected("建筑工程构造与识图", 2, 7, 8, "2-19周", "教学楼C-206教室"),
            Expected("建筑工程构造与识图", 4, 1, 2, "2-19周", "教学楼C-206教室"),
            Expected("工程经济学", 4, 3, 4, "2-19周", "教学楼C-206教室"),
            Expected("建筑施工技术", 4, 5, 6, "2-19周", "教学楼C-206教室"),
            Expected("工程岩土", 5, 1, 2, "2-19周", "教学楼C-206教室"),
            Expected("形势与政策1", 5, 3, 4, "2-5周", "教学楼C-206教室"),
        )
        val actual = result.courses.map {
            Expected(it.name, it.weekday, it.startPeriod, it.endPeriod, it.weeks, it.classroom)
        }
        assertEquals(expected.map(::key).toSet(), actual.map(::key).toSet())
        assertEquals(expected.size, actual.size)
        assertTrue(result.warnings.isEmpty())
        // 校验全周周次与多列合并行
        assertTrue(actual.any { it.name == "工程岩土" && it.weekday == 5 && it.weeks == "2-19周" })
        assertTrue(actual.any { it.name == "大学生职业发展与就业指导" && it.weekday == 2 })
        assertTrue(actual.any { it.name == "大学生心理健康教育" && it.weekday == 2 })
    }
}
