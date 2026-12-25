package com.hezhi.assistant.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.ViewDay
import androidx.compose.material.icons.rounded.ViewWeek
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.hezhi.assistant.data.Course
import com.hezhi.assistant.timetable.ChineseLunar
import com.hezhi.assistant.timetable.CourseOccurrence
import com.hezhi.assistant.timetable.CourseSchedule
import com.hezhi.assistant.timetable.CourseWeeks
import com.hezhi.assistant.timetable.PeriodTime
import com.hezhi.assistant.timetable.SolarTerms
import com.hezhi.assistant.ui.rememberOriginHandle
import com.hezhi.assistant.ui.trackOrigin
import com.hezhi.assistant.ui.theme.HezhiColors
import com.hezhi.assistant.ui.theme.HezhiPageTokens
import java.time.LocalDate
import java.time.temporal.ChronoUnit

private val WEEKDAY_LABELS = listOf("日", "一", "二", "三", "四", "五", "六")

@Composable
fun CalendarSection(
    selectedDate: LocalDate,
    today: LocalDate,
    week: Int,
    semesterStart: LocalDate?,
    courses: List<Course>,
    periodTimes: List<PeriodTime>,
    monthView: Boolean,
    onMonthViewChange: (Boolean) -> Unit,
    onSelectDate: (LocalDate) -> Unit,
    onShiftWeek: (Int) -> Unit,
    onShiftMonth: (Int) -> Unit,
    showLunar: Boolean,
    onTitleClick: (Offset) -> Unit,
    weekGridView: Boolean,
    onToggleView: () -> Unit,
    onMore: (Offset) -> Unit,
    modifier: Modifier = Modifier,
) {
    var agendaExpanded by rememberSaveable { mutableStateOf(true) }
    val titleOrigin = rememberOriginHandle()
    val moreOrigin = rememberOriginHandle()
    val lunar = ChineseLunar.solarToLunar(selectedDate)
    val lunarText = ChineseLunar.formatLunarShort(lunar)
    val selectedWeek = CourseWeeks.currentWeek(semesterStart, selectedDate) ?: week

    Column(modifier = modifier.fillMaxWidth()) {
        // 顶栏：可点日期标题 + 上/下月或周 + 视图切换 + 更多
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = "${selectedDate.year}年${selectedDate.monthValue}月 · 第 $week 周",
                style = MaterialTheme.typography.titleMedium,
                color = HezhiColors.Ink,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier
                    .weight(1f)
                    .trackOrigin(titleOrigin)
                    .clickable { onTitleClick(titleOrigin.center()) }
                    .padding(vertical = 6.dp),
            )
            IconButton(onClick = { if (monthView) onShiftMonth(-1) else onShiftWeek(-1) }) {
                Icon(Icons.Rounded.ChevronLeft, contentDescription = if (monthView) "上一月" else "上一周", tint = HezhiColors.Titanium)
            }
            IconButton(onClick = { if (monthView) onShiftMonth(1) else onShiftWeek(1) }) {
                Icon(Icons.Rounded.ChevronRight, contentDescription = if (monthView) "下一月" else "下一周", tint = HezhiColors.Titanium)
            }
            IconButton(onClick = onToggleView) {
                Icon(
                    imageVector = if (weekGridView) Icons.Rounded.ViewWeek else Icons.Rounded.ViewDay,
                    contentDescription = if (weekGridView) "切换到单日视图" else "切换到周网格",
                    tint = HezhiColors.Titanium,
                )
            }
            IconButton(onClick = { onMore(moreOrigin.center()) }, modifier = Modifier.trackOrigin(moreOrigin)) {
                Icon(Icons.Rounded.MoreVert, contentDescription = "更多操作", tint = HezhiColors.Titanium)
            }
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.End,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            TagChip("周", selected = !monthView, onClick = { onMonthViewChange(false) })
            Spacer(Modifier.size(6.dp))
            TagChip("月", selected = monthView, onClick = { onMonthViewChange(true) })
        }
        Spacer(Modifier.height(8.dp))
        Row(modifier = Modifier.fillMaxWidth()) {
            WEEKDAY_LABELS.forEach { label ->
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelSmall,
                    color = HezhiColors.Titanium2,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.weight(1f),
                )
            }
        }
        val monthStart = selectedDate.withDayOfMonth(1)
        val gridStart = if (monthView) {
            monthStart.minusDays((monthStart.dayOfWeek.value % 7).toLong())
        } else {
            selectedDate.minusDays((selectedDate.dayOfWeek.value % 7).toLong())
        }
        val monthEnd = selectedDate.withDayOfMonth(selectedDate.lengthOfMonth())
        val gridEnd = monthEnd.plusDays(((7 - monthEnd.dayOfWeek.value % 7) % 7).toLong())
        val rowCount = if (monthView) {
            ((ChronoUnit.DAYS.between(gridStart, gridEnd).toInt() + 1) / 7)
        } else 1
        Spacer(Modifier.height(2.dp))
        Column {
            repeat(rowCount) { row ->
                Row(modifier = Modifier.fillMaxWidth().height(58.dp)) {
                    repeat(7) { col ->
                        val date = gridStart.plusDays((row * 7 + col).toLong())
                        CalendarDayCell(
                            date = date,
                            selected = date == selectedDate,
                            today = date == today,
                            inMonth = !monthView || (date.month == selectedDate.month && date.year == selectedDate.year),
                            courses = coursesOnDate(courses, date, semesterStart, selectedWeek),
                            onClick = { onSelectDate(date) },
                            showLunar = showLunar,
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
            }
        }
        Spacer(Modifier.height(4.dp))
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable { agendaExpanded = !agendaExpanded }
                .padding(vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = buildString {
                    if (selectedDate == today) append("今天")
                    else append("${selectedDate.monthValue}月${selectedDate.dayOfMonth}日")
                    append(" · $lunarText · ${if (selectedDate == today) "今日安排" else "当天安排"}")
                },
                style = MaterialTheme.typography.bodySmall,
                color = HezhiColors.Titanium,
                modifier = Modifier.weight(1f),
            )
            Icon(
                imageVector = if (agendaExpanded) Icons.Rounded.KeyboardArrowUp else Icons.Rounded.KeyboardArrowDown,
                contentDescription = if (agendaExpanded) "收起今日安排" else "展开今日安排",
                tint = HezhiColors.Titanium,
                modifier = Modifier.size(20.dp),
            )
        }
        if (agendaExpanded) {
            val occurrences = CourseSchedule.occurrences(courses, selectedDate, selectedWeek, periodTimes)
            DayTimeline(occurrences = occurrences)
            Spacer(Modifier.height(10.dp))
            TodayCoursesCard(
                date = selectedDate,
                week = selectedWeek,
                courses = courses,
                periodTimes = periodTimes,
            )
        }
    }
}

private fun coursesOnDate(
    courses: List<Course>,
    date: LocalDate,
    semesterStart: LocalDate?,
    fallbackWeek: Int,
): List<Course> {
    val week = CourseWeeks.currentWeek(semesterStart, date) ?: fallbackWeek
    return courses.filter { course ->
        course.slots.any { it.weekday == date.dayOfWeek.value } &&
            CourseWeeks.includes(course.weeks, week)
    }
}

@Composable
private fun CalendarDayCell(
    date: LocalDate,
    selected: Boolean,
    today: Boolean,
    inMonth: Boolean,
    courses: List<Course>,
    onClick: () -> Unit,
    showLunar: Boolean,
    modifier: Modifier = Modifier,
) {
    val lunar = ChineseLunar.solarToLunar(date)
    val small = SolarTerms.on(date) ?: ChineseLunar.shortLabel(lunar)
    Column(
        modifier = modifier
            .fillMaxSize()
            .clickable(onClick = onClick)
            .padding(vertical = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Box(modifier = Modifier.size(30.dp), contentAlignment = Alignment.Center) {
            if (selected) {
                Box(Modifier.size(30.dp).background(HezhiPageTokens.PrimaryButton, CircleShape))
            } else if (today) {
                Box(
                    Modifier
                        .size(30.dp)
                        .border(1.dp, HezhiPageTokens.PrimaryButton.copy(alpha = 0.55f), CircleShape),
                )
            }
            Text(
                text = date.dayOfMonth.toString(),
                style = MaterialTheme.typography.bodyMedium,
                color = when {
                    selected -> Color.White
                    !inMonth -> HezhiColors.Titanium2.copy(alpha = 0.55f)
                    today -> HezhiPageTokens.PrimaryButton
                    else -> HezhiColors.Ink
                },
                fontSize = 14.sp,
            )
        }
        if (showLunar) {
            Text(
                text = small,
                style = MaterialTheme.typography.labelSmall,
                color = if (selected) HezhiPageTokens.PrimaryButton else HezhiColors.Titanium2,
                fontSize = 9.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        Row(
            modifier = Modifier.height(5.dp),
            horizontalArrangement = Arrangement.spacedBy(2.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            courses.take(3).forEach { course ->
                Box(
                    Modifier
                        .size(4.dp)
                        .background(coursePalette(course).accent, CircleShape),
                )
            }
        }
    }
}

@Composable
private fun DayTimeline(
    occurrences: List<CourseOccurrence>,
    modifier: Modifier = Modifier,
) {
    val startHour = 8
    val maxEndHour = occurrences.maxOfOrNull { it.end.hour + if (it.end.minute > 0) 1 else 0 } ?: 18
    val endHour = maxOf(18, maxEndHour)
    val totalMinutes = (endHour - startHour) * 60f
    Column(modifier = modifier.fillMaxWidth()) {
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxWidth()
                .height(42.dp)
                .clip(RoundedCornerShape(8.dp))
                .background(HezhiColors.Tile),
        ) {
            val width = constraints.maxWidth.toFloat()
            Canvas(modifier = Modifier.fillMaxSize()) {
                val h = size.height
                // 小时刻度
                for (hour in startHour..endHour) {
                    val x = (hour - startHour) * 60f / totalMinutes * size.width
                    drawLine(
                        color = HezhiColors.Hairline,
                        start = Offset(x, 0f),
                        end = Offset(x, h),
                        strokeWidth = 1f,
                    )
                }
                // 课程色块
                occurrences.forEach { occurrence ->
                    val startMin = occurrence.start.hour * 60 + occurrence.start.minute
                    val endMin = occurrence.end.hour * 60 + occurrence.end.minute
                    val left = ((startMin - startHour * 60) / totalMinutes).coerceIn(0f, 1f) * width
                    val right = ((endMin - startHour * 60) / totalMinutes).coerceIn(0f, 1f) * width
                    if (right > left) {
                        drawRoundRect(
                            color = coursePalette(occurrence.course).accent,
                            topLeft = Offset(left + 1f, 7f),
                            size = Size((right - left - 2f).coerceAtLeast(2f), h - 14f),
                            cornerRadius = CornerRadius(5.dp.toPx()),
                        )
                    }
                }
            }
        }
        Row(
            modifier = Modifier.fillMaxWidth().padding(top = 2.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            val labels = (startHour..endHour step 2).toList()
            labels.forEach { hour ->
                Text(
                    text = "%02d:00".format(hour),
                    style = MaterialTheme.typography.labelSmall,
                    color = HezhiColors.Titanium2,
                    fontSize = 9.sp,
                )
            }
        }
    }
}
