package com.hezhi.assistant.notify

import com.hezhi.assistant.timetable.CourseOccurrence
import com.hezhi.assistant.timetable.PeriodRule
import java.time.Duration
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter

/**
 * 通知栏常驻倒计时的文案与刷新节奏。
 *
 * 按上午/下午/晚课分段：课前提前量内开始显示，段内课程之间持续显示下节课倒计时，
 * 一段的最后一节下课后继续保留“课后显示时长”，随后自动收起。
 */
internal data class CountdownContent(
    val title: String,
    val text: String,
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
        return when {
            current != null -> {
                val endAt = LocalDateTime.of(current.date, current.end)
                val left = Duration.between(now, endAt).toMinutes().coerceAtLeast(1)
                CountdownContent(
                    title = "正在上课：${current.course.name}",
                    text = withPlace("距下课还剩 $left 分钟", current.course.classroom),
                    refreshMinutes = 2,
                    liveActivity = true,
                    countdownTarget = endAt,
                    nextBoundary = endAt,
                )
            }
            upcoming != null -> {
                val startAt = LocalDateTime.of(upcoming.date, upcoming.start)
                val wait = Duration.between(now, startAt).toMinutes().coerceAtLeast(1)
                CountdownContent(
                    title = "下节 ${upcoming.start.format(hm)}：${upcoming.course.name}",
                    text = withPlace("$wait 分钟后上课", upcoming.course.classroom),
                    refreshMinutes = if (wait <= 20) 2 else 10,
                    liveActivity = true,
                    countdownTarget = startAt,
                    nextBoundary = startAt,
                )
            }
            else -> CountdownContent(
                title = if (block.label == "晚课") "晚课已结束" else "${block.label}课程已结束",
                text = "稍后自动收起",
                refreshMinutes = null,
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

    private fun withPlace(text: String, place: String): String =
        if (place.isBlank()) text else "$text · $place"
}
