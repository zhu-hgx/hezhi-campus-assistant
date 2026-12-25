package com.hezhi.assistant.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import com.hezhi.assistant.data.Course
import com.hezhi.assistant.timetable.CourseOccurrence
import com.hezhi.assistant.timetable.CourseSchedule
import com.hezhi.assistant.timetable.CourseWeeks
import com.hezhi.assistant.timetable.PeriodTime
import com.hezhi.assistant.ui.theme.HezhiColors
import kotlinx.coroutines.delay
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.format.DateTimeFormatter

private val hm = DateTimeFormatter.ofPattern("HH:mm")

/**
 * 今日概览：今日课程、下一节、学习通待办数量和常用快捷操作。
 * 可折叠，是否显示由设置页的「首页显示今日概览」控制。
 */
@Composable
fun TodayOverviewCard(
    courses: List<Course>,
    semesterStart: LocalDate?,
    periods: List<PeriodTime>,
    learningPending: Int,
    onQuickAction: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    var expanded by rememberSaveable { mutableStateOf(true) }
    val lifecycleOwner = LocalLifecycleOwner.current
    val now by produceState(initialValue = LocalDateTime.now(), lifecycleOwner) {
        lifecycleOwner.lifecycle.repeatOnLifecycle(Lifecycle.State.RESUMED) {
            while (true) {
                value = LocalDateTime.now()
                delay(30_000)
            }
        }
    }
    val today = now.toLocalDate()
    val currentWeek = CourseWeeks.currentWeek(semesterStart, today)
    val todayOccurrences = CourseSchedule.occurrencesOn(courses, today, semesterStart, periods)
    val nextText = nextClassText(courses, semesterStart, periods, now)
    val currentText = currentClassText(todayOccurrences, now.toLocalTime())

    GlassCard(modifier = modifier, contentPadding = androidx.compose.foundation.layout.PaddingValues(16.dp)) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable { expanded = !expanded },
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "今日概览",
                    style = MaterialTheme.typography.titleMedium,
                    color = HezhiColors.Ink,
                )
                Text(
                    text = buildString {
                        append(today.monthValue)
                        append(" 月 ")
                        append(today.dayOfMonth)
                        append(" 日 · ")
                        append(weekdayLabel(today.dayOfWeek.value))
                        currentWeek?.let { append(" · 第 $it 周") }
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = HezhiColors.Titanium,
                )
            }
            Icon(
                imageVector = if (expanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                contentDescription = if (expanded) "收起今日概览" else "展开今日概览",
                tint = HezhiColors.Titanium,
            )
        }
        if (expanded) {
            Spacer(Modifier.height(12.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                OverviewMetric(
                    label = "今日课程",
                    value = "${todayOccurrences.size} 节",
                    modifier = Modifier.weight(1f),
                )
                OverviewMetric(
                    label = "学习通待办",
                    value = "$learningPending 项",
                    modifier = Modifier.weight(1f),
                )
            }
            Spacer(Modifier.height(10.dp))
            Text(
                text = currentText ?: nextText,
                style = MaterialTheme.typography.bodyMedium,
                color = HezhiColors.Titanium,
            )
            Spacer(Modifier.height(12.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                TagChip(
                    text = "付款码",
                    selected = false,
                    onClick = { onQuickAction("campus_card") },
                )
                TagChip(
                    text = "取件码",
                    selected = false,
                    onClick = { onQuickAction("pickup") },
                )
                TagChip(
                    text = "学习待办",
                    selected = false,
                    onClick = { onQuickAction("learning") },
                )
            }
        }
    }
}

@Composable
private fun OverviewMetric(label: String, value: String, modifier: Modifier = Modifier) {
    Column(modifier = modifier) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = HezhiColors.Titanium2,
        )
        Text(
            text = value,
            style = MaterialTheme.typography.titleLarge,
            color = HezhiColors.Ink,
            fontWeight = FontWeight.SemiBold,
        )
    }
}

private fun currentClassText(occurrences: List<CourseOccurrence>, now: LocalTime): String? {
    val current = occurrences.firstOrNull { !now.isBefore(it.start) && now.isBefore(it.end) }
        ?: return null
    return buildString {
        append("正在上课：")
        append(current.course.name)
        append(" · ")
        append(current.start.format(hm))
        append("–")
        append(current.end.format(hm))
        if (current.course.classroom.isNotBlank()) append(" · ${current.course.classroom}")
    }
}

private fun nextClassText(
    courses: List<Course>,
    semesterStart: LocalDate?,
    periods: List<PeriodTime>,
    now: LocalDateTime,
): String {
    val today = now.toLocalDate()
    val time = now.toLocalTime()
    val todayOccurrences = CourseSchedule.occurrencesOn(courses, today, semesterStart, periods)
    val upcoming = todayOccurrences.firstOrNull { it.start.isAfter(time) }
    if (upcoming != null) return describeNext(upcoming, prefix = "下一节")
    for (offset in 1L..7L) {
        val date = today.plusDays(offset)
        val next = CourseSchedule.occurrencesOn(courses, date, semesterStart, periods).firstOrNull()
        if (next != null) {
            val dayLabel = if (offset == 1L) "明天" else weekdayLabel(date.dayOfWeek.value)
            return describeNext(next, prefix = "$dayLabel ")
        }
    }
    return "近期没有安排课程"
}

private fun describeNext(occurrence: CourseOccurrence, prefix: String): String = buildString {
    append(prefix)
    append(" ")
    append(occurrence.start.format(hm))
    append("：")
    append(occurrence.course.name)
    if (occurrence.course.classroom.isNotBlank()) append(" · ${occurrence.course.classroom}")
}

private fun weekdayLabel(dayOfWeek: Int): String = when (dayOfWeek) {
    1 -> "周一"
    2 -> "周二"
    3 -> "周三"
    4 -> "周四"
    5 -> "周五"
    6 -> "周六"
    else -> "周日"
}
