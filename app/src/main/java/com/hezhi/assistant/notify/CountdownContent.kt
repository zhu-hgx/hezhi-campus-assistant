package com.hezhi.assistant.notify

import com.hezhi.assistant.timetable.CourseOccurrence
import com.hezhi.assistant.timetable.PeriodRule
import com.hezhi.assistant.timetable.PeriodTime
import java.time.Duration
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter

/**
 * 通知栏常驻倒计时的文案与刷新节奏。
 *
 * 按上午/下午/晚课分段：课前提前量内开始显示，段内课程之间持续显示下节课倒计时，
 * 一段的最后一段下课后继续保留“课后显示时长”，随后自动收起。
 *
 * ColorOS 等系统的实时活动卡片只显示通知标题和计时，不显示正文，因此教室、老师
 * 也放进标题；状态胶囊只显示倒计时分钟数。
 */
internal data class CountdownContent(
    val title: String,
    val text: String,
    /** 状态胶囊文本（例如“12分钟”），建议不超过 7 个字符。 */
    val shortCriticalText: String,
    val refreshMinutes: Long?,
    val liveActivity: Boolean,
    val countdownTarget: LocalDateTime,
    val nextBoundary: LocalDateTime,
)

internal object CountdownContentBuilder {
    private val hm = DateTimeFormatter.ofPattern("HH:mm")

    private data class ClassBlock(
        val label: String,
        val occurrences: List<CourseOccurrence>,
        val windowStart: LocalDateTime,
        val windowEnd: LocalDateTime,
    )

    private data class ActivePhase(
        val inPeriod: Boolean,
        val boundary: LocalDateTime,
    )

    private fun blockIndex(occurrence: CourseOccurrence, rule: PeriodRule): Int = when {
        occurrence.startPeriod <= rule.morningCount -> 0
        occurrence.startPeriod <= rule.morningCount + rule.afternoonCount -> 1
        else -> 2
    }

    private fun blockLabel(index: Int): String = when (index) {
        0 -> "上午"
        1 -> "下午"
        else -> "晚课"
    }

    private fun blocks(
        occurrences: List<CourseOccurrence>,
        rule: PeriodRule,
        leadMinutes: Int,
        tailMinutes: Int,
    ): List<ClassBlock> =
        occurrences.groupBy { it.date }.flatMap { (date, dayOccurrences) ->
            dayOccurrences.groupBy { blockIndex(it, rule) }.map { (index, blockOccurrences) ->
                val sorted = blockOccurrences.sortedBy { it.start }
                val first = sorted.first()
                val last = sorted.maxBy { it.end }
                ClassBlock(
                    label = blockLabel(index),
                    occurrences = sorted,
                    windowStart = LocalDateTime.of(date, first.start).minusMinutes(leadMinutes.toLong()),
                    windowEnd = LocalDateTime.of(date, last.end).plusMinutes(tailMinutes.toLong()),
                )
            }
        }

    fun active(
        now: LocalDateTime,
        occurrences: List<CourseOccurrence>,
        rule: PeriodRule,
        leadMinutes: Int,
        tailMinutes: Int,
        periods: List<PeriodTime> = emptyList(),
    ): CountdownContent? {
        val candidates = blocks(occurrences, rule, leadMinutes, tailMinutes)
            .filter { !now.isBefore(it.windowStart) && now.isBefore(it.windowEnd) }
            .map { block ->
                val current = block.occurrences.firstOrNull {
                    val startAt = LocalDateTime.of(it.date, it.start)
                    val endAt = LocalDateTime.of(it.date, it.end)
                    !now.isBefore(startAt) && now.isBefore(endAt)
                }
                val upcoming = block.occurrences.firstOrNull {
                    LocalDateTime.of(it.date, it.start).isAfter(now)
                }
                Triple(block, current, upcoming)
            }
        if (candidates.isEmpty()) return null
        val (block, current, upcoming) = candidates.firstOrNull { it.second != null }
            ?: candidates
                .filter { it.third != null }
                .minByOrNull { item ->
                    item.third?.let { LocalDateTime.of(it.date, it.start) } ?: LocalDateTime.MAX
                }
            ?: candidates.maxByOrNull { it.first.windowStart }
            ?: return null
        val phase = current?.let { phaseAt(it, now, periods) }
        return when {
            current != null && phase != null && phase.inPeriod -> {
                val endAt = phase.boundary
                val left = Duration.between(now, endAt).toMinutes().coerceAtLeast(1)
                CountdownContent(
                    title = withDetails(
                        "正在上课：${current.course.name}",
                        current.course.teacher,
                        current.course.classroom,
                    ),
                    text = withDetails(
                        "距下课还剩 $left 分钟",
                        current.course.teacher,
                        current.course.classroom,
                    ),
                    shortCriticalText = countdownChip(now, endAt),
                    refreshMinutes = 1,
                    liveActivity = true,
                    countdownTarget = endAt,
                    nextBoundary = endAt,
                )
            }
            current != null && phase != null && !phase.inPeriod -> {
                val nextAt = phase.boundary
                val left = Duration.between(now, nextAt).toMinutes().coerceAtLeast(1)
                CountdownContent(
                    title = withDetails(
                        "课间休息：${current.course.name}",
                        current.course.teacher,
                        current.course.classroom,
                    ),
                    text = withDetails(
                        "$left 分钟后继续上课",
                        current.course.teacher,
                        current.course.classroom,
                    ),
                    shortCriticalText = countdownChip(now, nextAt),
                    refreshMinutes = 1,
                    liveActivity = true,
                    countdownTarget = nextAt,
                    nextBoundary = nextAt,
                )
            }
            current != null -> {
                // 旧数据没有作息明细，退回按整段课程倒计时。
                val endAt = LocalDateTime.of(current.date, current.end)
                val left = Duration.between(now, endAt).toMinutes().coerceAtLeast(1)
                CountdownContent(
                    title = withDetails(
                        "正在上课：${current.course.name}",
                        current.course.teacher,
                        current.course.classroom,
                    ),
                    text = withDetails(
                        "距下课还剩 $left 分钟",
                        current.course.teacher,
                        current.course.classroom,
                    ),
                    shortCriticalText = countdownChip(now, endAt),
                    refreshMinutes = 1,
                    liveActivity = true,
                    countdownTarget = endAt,
                    nextBoundary = endAt,
                )
            }
            upcoming != null -> {
                val startAt = LocalDateTime.of(upcoming.date, upcoming.start)
                val wait = Duration.between(now, startAt).toMinutes().coerceAtLeast(1)
                CountdownContent(
                    title = withDetails(
                        "下节 ${upcoming.start.format(hm)}：${upcoming.course.name}",
                        upcoming.course.teacher,
                        upcoming.course.classroom,
                    ),
                    text = withDetails(
                        "$wait 分钟后上课",
                        upcoming.course.teacher,
                        upcoming.course.classroom,
                    ),
                    shortCriticalText = countdownChip(now, startAt),
                    refreshMinutes = 1,
                    liveActivity = true,
                    countdownTarget = startAt,
                    nextBoundary = startAt,
                )
            }
            else -> CountdownContent(
                title = if (block.label == "晚课") "晚课已结束" else "${block.label}课程已结束",
                text = "稍后自动收起",
                shortCriticalText = countdownChip(now, block.windowEnd),
                refreshMinutes = 1,
                liveActivity = true,
                countdownTarget = block.windowEnd,
                nextBoundary = block.windowEnd,
            )
        }
    }

    fun nextWindowStart(
        now: LocalDateTime,
        occurrences: List<CourseOccurrence>,
        rule: PeriodRule,
        leadMinutes: Int,
        tailMinutes: Int,
    ): LocalDateTime? = blocks(occurrences, rule, leadMinutes, tailMinutes)
        .map { it.windowStart }
        .filter { it.isAfter(now) }
        .minOrNull()

    /**
     * 一门多节连上的课，中间也有休息。根据当前作息把课程拆成“正在上课 / 课间”，
     * 这样灵动岛能在第 1 节结束后显示 5 分钟课间，而不是一直算到整门课结束。
     */
    private fun phaseAt(
        occurrence: CourseOccurrence,
        now: LocalDateTime,
        periods: List<PeriodTime>,
    ): ActivePhase? {
        val startAt = LocalDateTime.of(occurrence.date, occurrence.start)
        val endAt = LocalDateTime.of(occurrence.date, occurrence.end)
        if (now.isBefore(startAt) || !now.isBefore(endAt)) return null
        if (periods.isEmpty()) return ActivePhase(inPeriod = true, boundary = endAt)
        val segments = periods
            .filter { it.period in occurrence.startPeriod..occurrence.endPeriod }
            .map { period ->
                LocalDateTime.of(occurrence.date, period.start()) to
                    LocalDateTime.of(occurrence.date, period.end())
            }
            .sortedBy { it.first }
        if (segments.isEmpty()) return ActivePhase(inPeriod = true, boundary = endAt)
        segments.firstOrNull { (start, end) ->
            !now.isBefore(start) && now.isBefore(end)
        }?.let { (_, end) ->
            return ActivePhase(inPeriod = true, boundary = end)
        }
        val next = segments.firstOrNull { (start, _) -> start.isAfter(now) } ?: return null
        val hasFinishedPeriod = segments.any { (_, end) -> !end.isAfter(now) }
        if (hasFinishedPeriod && now.isBefore(next.first)) {
            return ActivePhase(inPeriod = false, boundary = next.first)
        }
        return null
    }

    private fun withDetails(text: String, teacher: String, classroom: String): String =
        listOf(text, teacher, classroom)
            .filter { it.isNotBlank() }
            .joinToString(" · ")

    private fun countdownChip(now: LocalDateTime, target: LocalDateTime): String {
        val minutes = Duration.between(now, target).toMinutes().coerceAtLeast(1)
        return "${minutes}分钟"
    }
}
