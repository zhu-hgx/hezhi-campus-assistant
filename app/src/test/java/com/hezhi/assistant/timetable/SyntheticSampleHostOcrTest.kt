package com.hezhi.assistant.timetable

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * 对重新生成的（简体 SC 字面）自检合成课表做宿主侧 RapidOCR 夹具回归。
 * 只验证解析器与新样本的版面/字体改动没有破坏识别；ML Kit 真机结果仍由应用内自检验证。
 */
class SyntheticSampleHostOcrTest {
    private data class Expected(
        val name: String,
        val weekday: Int,
        val start: Int,
        val end: Int,
        val weeks: String,
        val classroom: String,
    )

    private fun loadFixture(): List<OcrLine> {
        val stream = javaClass.classLoader!!.getResourceAsStream("synthetic_sample_ocr.tsv")
            ?: error("fixture missing")
        return stream.bufferedReader(Charsets.UTF_8).useLines { rows ->
            rows.filter { it.isNotBlank() }.map { raw ->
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

    @Test
    fun parsesRegeneratedSelfTestSample() {
        val lines = loadFixture()
        val result = TimetableParser.parse(lines)
        val expected = listOf(
            Expected("高等数学", 1, 1, 2, "1-16周", "教A101"),
            Expected("大学英语", 1, 3, 4, "1-16周", "教B203"),
            Expected("计算机应用基础", 2, 1, 2, "1-16周", "实训楼302"),
            Expected("体育与健康", 2, 5, 6, "2-16周", "体育馆"),
            Expected("电工电子技术", 3, 3, 4, "1-8周", "实训楼105"),
            Expected("机械制图", 3, 7, 8, "1-16周(单)", "教C204"),
            Expected("思想政治", 4, 1, 2, "1-16周", "教A205"),
            Expected("数字媒体技术", 4, 5, 6, "1-8周", "机房401"),
            Expected("英语听说", 5, 3, 4, "1-16周", "语音室202"),
            Expected("劳动教育", 5, 7, 8, "1-8周", "教B101"),
        )
        val actual = result.courses.map {
            Expected(it.name, it.weekday, it.startPeriod, it.endPeriod, it.weeks, it.classroom)
        }
        assertEquals(expected, actual)
        assertTrue(result.warnings.isEmpty())
    }

    @Test
    fun normalizesOcrConfusedRoomPrefix() {
        // ML Kit 曾把 教B203 读成 敦B203；教室抽取应纠正为规范写法。
        val lines = loadFixture().map { line ->
            if (line.text == "教B203") line.copy(text = "敦B203") else line
        }
        val result = TimetableParser.parse(lines)
        val english = result.courses.first { it.name == "大学英语" }
        assertEquals("教B203", english.classroom)
    }
}
