package com.hezhi.assistant.timetable

import java.time.DayOfWeek
import java.time.LocalDate
import java.time.temporal.ChronoUnit
import java.time.temporal.TemporalAdjusters
import kotlin.math.max

/**
 * 课表周次过滤与学期周计算（参考 nigong-HAUTers 的按周课表能力，按本项目的
 * 纯文本 weeks 字段重新实现，便于 OCR/手动录入的容错）。
 */
object CourseWeeks {
    private val WEEK_TOKEN = Regex(
        """(\d{1,2})(?:\s*[-~—–至]\s*(\d{1,2}))?\s*(?:全)?\s*周(?:\s*[（(]?\s*(单|双|全)\s*周?\s*[)）]?)?"""
    )
    private val PLAIN_TOKEN = Regex(
        """^(\d{1,2})(?:\s*[-~—–至]\s*(\d{1,2}))?\s*(单|双)?$"""
    )
    private val SEPARATOR = Regex("""[,，、;；/／]+""")

    /** 未填写/无法识别时返回 null；调用方应将该课程视为“每周都显示”。 */
    fun parse(label: String): Set<Int>? {
        val text = normalizeDelimitedWeeks(label).trim()
        if (text.isEmpty()) return null
        val withSuffix = WEEK_TOKEN.findAll(text).toList()
        if (withSuffix.isNotEmpty()) {
            val weeks = sortedSetOf<Int>()
            withSuffix.forEach { m ->
                val a = m.groupValues[1].toIntOrNull() ?: return@forEach
                val b = m.groupValues.getOrNull(2)?.toIntOrNull()
                var start = minOf(a, b ?: a).coerceAtLeast(1)
                var end = maxOf(a, b ?: a).coerceAtMost(60)
                if (start > end) return@forEach
                val parity = m.groupValues.getOrNull(3).orEmpty()
                if (parity != "单" && parity != "双") {
                    for (week in start..end) weeks += week
                } else {
                    if ((parity == "单") != (start % 2 == 1)) start += 1
                    var week = start
                    while (week <= end) {
                        weeks += week
                        week += 2
                    }
                }
            }
            return weeks.takeIf { it.isNotEmpty() }
        }
        // 兼容手输入的 “1-16” / “1-8,10-16”
        val parts = text.split(SEPARATOR).map { it.trim() }.filter { it.isNotEmpty() }
        if (parts.isEmpty()) return null
        val weeks = sortedSetOf<Int>()
        parts.forEach { part ->
            val m = PLAIN_TOKEN.matchEntire(part) ?: return@forEach
            val a = m.groupValues[1].toIntOrNull() ?: return@forEach
            val b = m.groupValues.getOrNull(2)?.toIntOrNull()
            val parity = m.groupValues.getOrNull(3).orEmpty()
            var start = minOf(a, b ?: a).coerceAtLeast(1)
            val end = maxOf(a, b ?: a).coerceAtMost(60)
            if (start > end) return@forEach
            if (parity == "单" || parity == "双") {
                if ((parity == "单") != (start % 2 == 1)) start += 1
                var week = start
                while (week <= end) {
                    weeks += week
                    week += 2
                }
            } else {
                for (week in start..end) weeks += week
            }
            return@forEach
        }
        return weeks.takeIf { it.isNotEmpty() }
    }

    /**
     * 兼容“第1、6-19周”这类只在末尾写“周”的写法：把“、,，;；/／”分开的
     * 每一段补成独立段，避免现有逐段解析漏掉前面没有“周”的周次。
     */
    private fun normalizeDelimitedWeeks(label: String): String {
        if (label.none { it == '、' || it == ',' || it == '，' || it == ';' || it == '；' || it == '/' || it == '／' }) {
            return label
        }
        val parts = label
            .replace('，', ',')
            .replace('；', ';')
            .split(Regex("""[,;、/／]+"""))
            .map { it.trim() }
            .filter { it.isNotEmpty() }
        if (parts.size <= 1) return label
        return parts.joinToString(",") { part ->
            if (part.contains('周') || part.contains('(') || part.contains('单') || part.contains('双')) {
                part
            } else {
                "${part}周"
            }
        }
    }

    /** 无法解析的周次按“每周都有课”处理，避免误把课程隐藏。 */
    fun includes(label: String, week: Int): Boolean = parse(label)?.contains(week) ?: true

    fun maxWeek(labels: Iterable<String>): Int =
        labels.mapNotNull { parse(it)?.maxOrNull() }.maxOrNull() ?: 0

    /** 开学日期所在周的周一视为第 1 周。 */
    fun firstMonday(start: LocalDate): LocalDate =
        start.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))

    fun currentWeek(semesterStart: LocalDate?, today: LocalDate): Int? {
        if (semesterStart == null) return null
        val first = firstMonday(semesterStart)
        val days = ChronoUnit.DAYS.between(first, today)
        if (days < 0) return null
        return (days / 7 + 1).toInt()
    }

    fun weekStart(semesterStart: LocalDate?, week: Int): LocalDate? {
        if (semesterStart == null) return null
        return firstMonday(semesterStart).plusDays(max(0, week - 1) * 7L)
    }
}
