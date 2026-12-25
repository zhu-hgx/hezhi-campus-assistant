package com.hezhi.assistant.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.key
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.hezhi.assistant.data.Course
import com.hezhi.assistant.timetable.CourseOccurrence
import com.hezhi.assistant.timetable.CourseSchedule
import com.hezhi.assistant.timetable.PeriodRule
import com.hezhi.assistant.timetable.PeriodTime
import com.hezhi.assistant.ui.coursePalette
import com.hezhi.assistant.ui.rememberOriginHandle
import com.hezhi.assistant.ui.theme.HezhiAppearance
import com.hezhi.assistant.ui.theme.HezhiColors
import com.hezhi.assistant.ui.trackOrigin
import java.time.LocalDate

private val WEEKDAY_LABELS = listOf("周一", "周二", "周三", "周四", "周五", "周六", "周日")
private val EMPTY_CELL: Color get() = if (HezhiAppearance.darkMode) Color(0xFF1B1F27) else Color(0xFFF2F4F7)
private val SEPARATOR_BG: Color get() = if (HezhiAppearance.darkMode) Color(0xFF232833) else Color(0xFFE9EDF3)

private data class Separator(val afterPeriod: Int, val label: String)

private data class GridMetrics(
    val tops: Map<Int, Dp>,
    val separators: List<Pair<Separator, Dp>>,
    val totalHeight: Dp,
    val rowHeight: Dp,
    val separatorHeight: Dp,
)

private fun metrics(periods: List<PeriodTime>, rule: PeriodRule): GridMetrics {
    val rowHeight = 64.dp
    val separatorHeight = 22.dp
    val tops = mutableMapOf<Int, Dp>()
    val separators = mutableListOf<Pair<Separator, Dp>>()
    var cursor = 0.dp
    val maxPeriod = periods.maxOfOrNull { it.period } ?: 0
    periods.sortedBy { it.period }.forEach { period ->
        tops[period.period] = cursor
        cursor += rowHeight
        if (period.period == rule.morningCount && maxPeriod > period.period) {
            separators += Separator(period.period, "午休") to cursor
            cursor += separatorHeight
        }
        if (rule.eveningCount > 0 && period.period == rule.morningCount + rule.afternoonCount && maxPeriod > period.period) {
            separators += Separator(period.period, "晚休") to cursor
            cursor += separatorHeight
        }
    }
    return GridMetrics(tops, separators, cursor, rowHeight, separatorHeight)
}

@Composable
fun WeekScheduleGrid(
    courses: List<Course>,
    week: Int,
    weekStartDate: LocalDate?,
    selectedDate: LocalDate,
    today: LocalDate,
    showWeekend: Boolean,
    periods: List<PeriodTime>,
    rule: PeriodRule,
    onCourseClick: (Course, Offset) -> Unit,
    onPeriodClick: ((Offset) -> Unit)? = null,
    editable: Boolean = false,
    selectedBlankCell: Pair<Int, Int>? = null,
    onBlankCellClick: ((Int, Int, Offset) -> Unit)? = null,
) {
    val days = if (showWeekend) (1..7).toList() else (1..5).toList()
    val m = metrics(periods, rule)
    val timeWidth = 42.dp
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(modifier = Modifier.fillMaxWidth()) {
            Box(Modifier.width(timeWidth), contentAlignment = Alignment.Center) {
                Text(
                    text = "第${week}周",
                    style = MaterialTheme.typography.labelSmall,
                    color = HezhiColors.Titanium,
                    fontWeight = FontWeight.SemiBold,
                )
            }
            days.forEach { day ->
                val date = weekStartDate?.plusDays((day - 1).toLong())
                val highlight = date == selectedDate || (date == null && selectedDate.dayOfWeek.value == day)
                Column(
                    modifier = Modifier.weight(1f),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Text(
                        text = WEEKDAY_LABELS[day - 1],
                        style = MaterialTheme.typography.labelMedium,
                        color = if (highlight) HezhiColors.Jade else HezhiColors.Titanium,
                        fontWeight = if (highlight) FontWeight.SemiBold else FontWeight.Medium,
                    )
                    if (date != null) {
                        Text(
                            text = "${date.monthValue}/${date.dayOfMonth}",
                            style = MaterialTheme.typography.labelSmall,
                            color = if (highlight) HezhiColors.Jade else HezhiColors.Titanium2,
                        )
                    }
                }
            }
        }
        Spacer(Modifier.height(8.dp))
        Box(modifier = Modifier.fillMaxWidth().height(m.totalHeight)) {
            Row(modifier = Modifier.fillMaxWidth()) {
                // 左侧节次和时间
                Box(Modifier.width(timeWidth).height(m.totalHeight)) {
                    periods.sortedBy { it.period }.forEach { period ->
                        val top = m.tops[period.period] ?: 0.dp
                        val handle = rememberOriginHandle()
                        Column(
                            modifier = Modifier
                                .offset(y = top)
                                .height(m.rowHeight)
                                .fillMaxWidth()
                                .trackOrigin(handle)
                                .clip(RoundedCornerShape(8.dp))
                                .then(
                                    if (onPeriodClick != null) {
                                        Modifier.clickable { onPeriodClick(handle.center()) }
                                    } else {
                                        Modifier
                                    }
                                ),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center,
                        ) {
                            Text(
                                text = period.period.toString(),
                                style = MaterialTheme.typography.labelMedium,
                                color = HezhiColors.Ink,
                                fontWeight = FontWeight.SemiBold,
                            )
                            Text(
                                text = period.startText(),
                                style = MaterialTheme.typography.labelSmall,
                                color = HezhiColors.Titanium2,
                                fontSize = 9.sp,
                            )
                            Text(
                                text = period.endText(),
                                style = MaterialTheme.typography.labelSmall,
                                color = HezhiColors.Titanium2,
                                fontSize = 9.sp,
                            )
                        }
                    }
                }
                // 每日列
                days.forEach { day ->
                    val date = weekStartDate?.plusDays((day - 1).toLong())
                    val highlight = date == selectedDate
                    Box(modifier = Modifier.weight(1f).height(m.totalHeight)) {
                        periods.forEach { period ->
                            key(day, period.period) {
                                val top = m.tops[period.period] ?: 0.dp
                                val selected = selectedBlankCell == (day to period.period)
                                EmptyGridCell(
                                    day = day,
                                    period = period.period,
                                    selected = selected,
                                    highlighted = highlight,
                                    editable = editable,
                                    onClick = onBlankCellClick,
                                    modifier = Modifier
                                        .offset(y = top + 2.dp)
                                        .fillMaxWidth()
                                        .height(m.rowHeight - 4.dp)
                                        .padding(horizontal = 1.dp),
                                )
                            }
                        }
                        courses.forEach { course ->
                            course.slots.forEach { slot ->
                                if (slot.weekday != day) return@forEach
                                val start = maxOf(1, slot.startPeriod)
                                val end = maxOf(start, slot.endPeriod)
                                val top = m.tops[start] ?: return@forEach
                                val endTop = m.tops[end] ?: top
                                val height = endTop + m.rowHeight - top - 4.dp
                                CourseBlock(
                                    course = course,
                                    modifier = Modifier
                                        .offset(y = top + 2.dp)
                                        .fillMaxWidth()
                                        .height(height)
                                        .padding(horizontal = 2.dp),
                                    onClick = { origin -> onCourseClick(course, origin) },
                                )
                            }
                        }
                    }
                }
            }
            // 午休 / 晚休分隔条
            m.separators.forEach { (separator, top) ->
                Box(
                    modifier = Modifier
                        .offset(y = top)
                        .fillMaxWidth()
                        .height(m.separatorHeight)
                        .padding(vertical = 3.dp)
                        .clip(RoundedCornerShape(5.dp))
                        .background(SEPARATOR_BG),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = separator.label,
                        style = MaterialTheme.typography.labelSmall,
                        color = HezhiColors.Titanium,
                    )
                }
            }
        }
    }
}

@Composable
private fun EmptyGridCell(
    day: Int,
    period: Int,
    selected: Boolean,
    highlighted: Boolean,
    editable: Boolean,
    onClick: ((Int, Int, Offset) -> Unit)?,
    modifier: Modifier = Modifier,
) {
    val handle = rememberOriginHandle()
    Box(
        modifier = modifier
            .trackOrigin(handle)
            .clip(RoundedCornerShape(10.dp))
            .background(
                when {
                    selected -> if (HezhiAppearance.darkMode) Color(0xFF243A56) else Color(0xFFDDEBFF)
                    highlighted -> if (HezhiAppearance.darkMode) Color(0xFF17332D) else Color(0xFFE4F1EF)
                    else -> EMPTY_CELL
                }
            )
            .then(
                if (editable) {
                    Modifier.clickable { onClick?.invoke(day, period, handle.center()) }
                } else {
                    Modifier
                }
            ),
        contentAlignment = Alignment.Center,
    ) {
        if (selected) {
            Icon(
                imageVector = Icons.Rounded.Add,
                contentDescription = "在此添加课程",
                tint = Color(0xFF2D7FF9),
                modifier = Modifier.size(24.dp),
            )
        }
    }
}

@Composable
fun SingleDaySchedule(
    date: LocalDate,
    week: Int,
    courses: List<Course>,
    periods: List<PeriodTime>,
    rule: PeriodRule,
    onCourseClick: (Course, Offset) -> Unit,
    onPeriodClick: ((Offset) -> Unit)? = null,
) {
    val occurrences = CourseSchedule.occurrences(courses, date, week, periods)
    val m = metrics(periods, rule)
    val timeWidth = 46.dp
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "${date.monthValue}月${date.dayOfMonth}日",
                    style = MaterialTheme.typography.displaySmall,
                    color = HezhiColors.Ink,
                    fontWeight = FontWeight.SemiBold,
                )
                Text(
                    text = "${WEEKDAY_LABELS[date.dayOfWeek.value - 1]}，有 ${occurrences.size} 节课",
                    style = MaterialTheme.typography.bodyMedium,
                    color = HezhiColors.Jade,
                )
            }
            Icon(
                imageVector = Icons.Rounded.CalendarMonth,
                contentDescription = null,
                tint = Color(0xFF9AA0AA),
                modifier = Modifier.size(54.dp),
            )
        }
        Spacer(Modifier.height(10.dp))
        Box(modifier = Modifier.fillMaxWidth().height(m.totalHeight)) {
            Row(modifier = Modifier.fillMaxWidth()) {
                Box(Modifier.width(timeWidth).height(m.totalHeight)) {
                    periods.sortedBy { it.period }.forEach { period ->
                        val top = m.tops[period.period] ?: 0.dp
                        val handle = rememberOriginHandle()
                        Column(
                            modifier = Modifier
                                .offset(y = top)
                                .height(m.rowHeight)
                                .fillMaxWidth()
                                .trackOrigin(handle)
                                .clip(RoundedCornerShape(8.dp))
                                .then(
                                    if (onPeriodClick != null) {
                                        Modifier.clickable { onPeriodClick(handle.center()) }
                                    } else {
                                        Modifier
                                    }
                                ),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center,
                        ) {
                            Text(
                                text = period.period.toString(),
                                style = MaterialTheme.typography.labelMedium,
                                color = HezhiColors.Ink,
                                fontWeight = FontWeight.SemiBold,
                            )
                            Text(
                                text = period.startText(),
                                style = MaterialTheme.typography.labelSmall,
                                color = HezhiColors.Titanium2,
                                fontSize = 9.sp,
                            )
                            Text(
                                text = period.endText(),
                                style = MaterialTheme.typography.labelSmall,
                                color = HezhiColors.Titanium2,
                                fontSize = 9.sp,
                            )
                        }
                    }
                }
                Box(modifier = Modifier.weight(1f).height(m.totalHeight)) {
                    periods.forEach { period ->
                        val top = m.tops[period.period] ?: 0.dp
                        Box(
                            modifier = Modifier
                                .offset(y = top + 2.dp)
                                .fillMaxWidth()
                                .height(m.rowHeight - 4.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(EMPTY_CELL),
                        )
                    }
                    occurrences.forEach { occurrence ->
                        val top = m.tops[occurrence.startPeriod] ?: return@forEach
                        val endTop = m.tops[occurrence.endPeriod] ?: top
                        val height = endTop + m.rowHeight - top - 4.dp
                        CourseBlock(
                            course = occurrence.course,
                            modifier = Modifier
                                .offset(y = top + 2.dp)
                                .fillMaxWidth()
                                .height(height),
                            onClick = { origin -> onCourseClick(occurrence.course, origin) },
                        )
                    }
                }
            }
            m.separators.forEach { (separator, top) ->
                Box(
                    modifier = Modifier
                        .offset(y = top)
                        .fillMaxWidth()
                        .height(m.separatorHeight)
                        .padding(vertical = 3.dp)
                        .clip(RoundedCornerShape(5.dp))
                        .background(SEPARATOR_BG),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = separator.label,
                        style = MaterialTheme.typography.labelSmall,
                        color = HezhiColors.Titanium,
                    )
                }
            }
        }
    }
}

@Composable
private fun CourseBlock(
    course: Course,
    modifier: Modifier = Modifier,
    onClick: (Offset) -> Unit,
) {
    val palette = coursePalette(course)
    val dark = HezhiAppearance.darkMode
    val blockBackground = if (dark) androidx.compose.ui.graphics.lerp(palette.background, Color(0xFF10151D), 0.78f) else palette.background
    val blockAccent = if (dark) androidx.compose.ui.graphics.lerp(palette.accent, Color.White, 0.45f) else palette.accent
    val blockBorder = if (dark) Color.White.copy(alpha = 0.12f) else Color.White.copy(alpha = 0.7f)
    val handle = rememberOriginHandle()
    BoxWithConstraints(
        modifier = modifier
            .trackOrigin(handle)
            .clip(RoundedCornerShape(12.dp))
            .background(blockBackground)
            .border(0.5.dp, blockBorder, RoundedCornerShape(12.dp))
            .clickable { onClick(handle.center()) }
            .padding(horizontal = 5.dp, vertical = 4.dp),
    ) {
        val nameSize = (maxWidth.value / 5.2f).coerceIn(8.5f, 14f).sp
        Column(modifier = Modifier.fillMaxWidth()) {
            Text(
                text = course.name,
                color = blockAccent,
                fontSize = nameSize,
                fontWeight = FontWeight.SemiBold,
                lineHeight = (nameSize.value * 1.15f).sp,
                maxLines = 3,
                overflow = TextOverflow.Ellipsis,
            )
            if (course.classroom.isNotBlank()) {
                Text(
                    text = course.classroom,
                    color = HezhiColors.Titanium,
                    fontSize = (nameSize.value * 0.78f).coerceAtLeast(7.5f).sp,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            if (course.teacher.isNotBlank()) {
                Text(
                    text = course.teacher,
                    color = HezhiColors.Titanium,
                    fontSize = (nameSize.value * 0.78f).coerceAtLeast(7.5f).sp,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}
