package com.hezhi.assistant.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import com.hezhi.assistant.data.Course
import com.hezhi.assistant.timetable.CourseOccurrence
import com.hezhi.assistant.timetable.CourseSchedule
import com.hezhi.assistant.timetable.CourseTimeState
import com.hezhi.assistant.timetable.PeriodTime
import com.hezhi.assistant.ui.theme.HezhiColors
import kotlinx.coroutines.delay
import java.time.Duration
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.format.DateTimeFormatter

private val HM = DateTimeFormatter.ofPattern("HH:mm")

/**
 * 今日课程卡片：按当前时间区分未开始 / 进行中 / 已结束，并实时跨过开课、下课节点。
 */
@Composable
fun TodayCoursesCard(
    date: LocalDate,
    week: Int,
    courses: List<Course>,
    periodTimes: List<PeriodTime>,
    modifier: Modifier = Modifier,
) {
    val occurrences = remember(courses, date, week, periodTimes) {
        CourseSchedule.occurrences(courses, date, week, periodTimes)
    }
    var now by remember { mutableStateOf(LocalDateTime.now()) }
    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) now = LocalDateTime.now()
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }
    LaunchedEffect(occurrences, date) {
        while (true) {
            now = LocalDateTime.now()
            val boundary = CourseSchedule.nextBoundaryAt(occurrences, now)
            val wait = if (boundary != null) {
                Duration.between(now, boundary).toMillis().coerceAtLeast(1_000L)
            } else {
                30_000L
            }
            delay(wait.coerceAtMost(60_000L))
        }
    }

    val isToday = date == now.toLocalDate()
    val states = occurrences.map { occurrence ->
        if (isToday) CourseSchedule.state(occurrence, now.toLocalTime()) else CourseTimeState.UPCOMING
    }
    val ended = states.count { it == CourseTimeState.ENDED }
    val ongoing = states.count { it == CourseTimeState.ONGOING }
    val heading = if (isToday) "今日" else "${date.monthValue}月${date.dayOfMonth}日"
    val summary = buildString {
        append("$heading ${occurrences.size} 门课 · 已结束 $ended 门课")
        if (ongoing > 0) append(" · 进行中 $ongoing 门")
    }

    Column(modifier = modifier.fillMaxWidth()) {
        Text(
            text = summary,
            style = MaterialTheme.typography.titleMedium,
            color = HezhiColors.Ink,
        )
        Spacer(Modifier.height(8.dp))
        if (occurrences.isEmpty()) {
            Text(
                text = "这天没有课",
                style = MaterialTheme.typography.bodyMedium,
                color = HezhiColors.Titanium,
                modifier = Modifier.padding(vertical = 6.dp),
            )
        } else {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                occurrences.forEachIndexed { index, occurrence ->
                    CourseRow(
                        occurrence = occurrence,
                        state = states[index],
                    )
                }
            }
        }
    }
}

@Composable
private fun CourseRow(
    occurrence: CourseOccurrence,
    state: CourseTimeState,
) {
    val palette = coursePalette(occurrence.course)
    val ended = state == CourseTimeState.ENDED
    val ongoing = state == CourseTimeState.ONGOING
    val background = when {
        ended -> HezhiColors.Tile
        ongoing -> {
            val dark = com.hezhi.assistant.ui.theme.HezhiAppearance.darkMode
            if (dark) androidx.compose.ui.graphics.lerp(palette.background, androidx.compose.ui.graphics.Color(0xFF10151D), 0.72f)
            else palette.background.copy(alpha = 0.55f)
        }
        else -> HezhiColors.Paper
    }
    val textColor = if (ended) HezhiColors.Titanium2 else HezhiColors.Ink
    val subColor = if (ended) HezhiColors.Titanium2 else HezhiColors.Titanium
    val barColor = if (ended) Color(0xFFB6BCC6) else palette.accent
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(IntrinsicSize.Min)
            .clip(RoundedCornerShape(14.dp))
            .background(background)
            .then(
                if (ongoing) Modifier.border(1.5.dp, palette.accent, RoundedCornerShape(14.dp)) else Modifier
            )
            .alpha(if (ended) 0.72f else 1f),
    ) {
        Box(
            modifier = Modifier
                .width(4.dp)
                .fillMaxHeight()
                .background(barColor),
        )
        Column(
            modifier = Modifier
                .weight(1f)
                .padding(horizontal = 12.dp, vertical = 10.dp),
        ) {
            Text(
                text = occurrence.course.name,
                style = MaterialTheme.typography.titleSmall,
                color = textColor,
                fontWeight = if (ongoing) FontWeight.SemiBold else FontWeight.Medium,
            )
            Spacer(Modifier.height(3.dp))
            val detail = buildList {
                add("${occurrence.start.format(HM)} - ${occurrence.end.format(HM)}")
                add(occurrence.course.classroom.ifBlank { "教室未填" })
                add(occurrence.course.teacher.ifBlank { "教师未填" })
            }.joinToString(" ｜ ")
            Text(
                text = detail,
                style = MaterialTheme.typography.bodySmall,
                color = subColor,
                softWrap = true,
            )
        }
    }
}
