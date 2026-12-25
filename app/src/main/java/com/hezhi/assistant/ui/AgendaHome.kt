package com.hezhi.assistant.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoStories
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Inventory2
import androidx.compose.material.icons.rounded.LocalLaundryService
import androidx.compose.material.icons.rounded.QrCode2
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Place
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import com.hezhi.assistant.data.Course
import com.hezhi.assistant.timetable.CourseOccurrence
import com.hezhi.assistant.timetable.CourseSchedule
import com.hezhi.assistant.timetable.CourseTimeState
import com.hezhi.assistant.timetable.CourseWeeks
import com.hezhi.assistant.timetable.PeriodTime
import com.hezhi.assistant.ui.theme.HezhiAppearance
import com.hezhi.assistant.ui.theme.HezhiColors
import com.hezhi.assistant.ui.theme.HezhiPageTokens
import kotlinx.coroutines.delay
import java.time.Duration
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import java.time.temporal.TemporalAdjusters

private val AGENDA_TIME = DateTimeFormatter.ofPattern("HH:mm")
private val AGENDA_WEEKDAYS = listOf("一", "二", "三", "四", "五", "六", "日")

private fun weekdayFull(dayOfWeek: Int): String = when (dayOfWeek) {
    1 -> "周一"
    2 -> "周二"
    3 -> "周三"
    4 -> "周四"
    5 -> "周五"
    6 -> "周六"
    else -> "周日"
}

/**
 * 课程表首页的「日程」视图：
 * 日期条 → 下一节课主卡 → 四个快捷入口 → 当天课程（已结束自动收起）。
 */
@Composable
fun TimetableAgenda(
    selectedDate: LocalDate,
    today: LocalDate,
    week: Int,
    semesterStart: LocalDate?,
    weekStart: LocalDate,
    courses: List<Course>,
    periodTimes: List<PeriodTime>,
    showOverview: Boolean,
    learningPending: Int?,
    onSelectDate: (LocalDate) -> Unit,
    onOpenCourse: (Course, Offset) -> Unit,
    onQuickAction: (String) -> Unit,
    onDateJump: (Offset) -> Unit,
    modifier: Modifier = Modifier,
) {
    val lifecycleOwner = LocalLifecycleOwner.current
    val now by produceState(initialValue = LocalDateTime.now(), lifecycleOwner) {
        lifecycleOwner.lifecycle.repeatOnLifecycle(Lifecycle.State.RESUMED) {
            while (true) {
                value = LocalDateTime.now()
                delay(30_000L)
            }
        }
    }
    val occurrences = remember(courses, selectedDate, semesterStart, periodTimes, week) {
        val selectedWeek = CourseWeeks.currentWeek(semesterStart, selectedDate) ?: week
        CourseSchedule.occurrences(courses, selectedDate, selectedWeek, periodTimes)
    }
    val weekDates = remember(weekStart) { (0..6).map { weekStart.plusDays(it.toLong()) } }
    val courseDays = remember(courses, weekDates, semesterStart, periodTimes, week) {
        weekDates.associateWith { date ->
            val dateWeek = CourseWeeks.currentWeek(semesterStart, date) ?: week
            CourseSchedule.occurrences(courses, date, dateWeek, periodTimes).isNotEmpty()
        }
    }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        AgendaDateLine(
            selectedDate = selectedDate,
            week = week,
            onDateJump = onDateJump,
        )
        WeekStrip(
            weekDates = weekDates,
            selectedDate = selectedDate,
            today = today,
            courseDays = courseDays,
            onSelectDate = onSelectDate,
        )
        if (showOverview) {
            AgendaHeroCard(
                selectedDate = selectedDate,
                today = today,
                now = now,
                semesterStart = semesterStart,
                courses = courses,
                periodTimes = periodTimes,
                occurrences = occurrences,
                onOpenCourse = onOpenCourse,
            )
            QuickActionRow(
                learningPending = learningPending,
                onQuickAction = onQuickAction,
            )
        }
        AgendaCoursesCard(
            selectedDate = selectedDate,
            today = today,
            now = now,
            occurrences = occurrences,
            onOpenCourse = onOpenCourse,
        )
    }
}

@Composable
fun AgendaModeToggle(
    agendaMode: Boolean,
    onAgendaChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier.width(112.dp),
        shape = RoundedCornerShape(50),
        color = HezhiColors.Tile,
    ) {
        Row(
            modifier = Modifier.padding(3.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            AgendaModeOption(
                label = "日程",
                selected = agendaMode,
                onClick = { onAgendaChange(true) },
                modifier = Modifier.weight(1f),
            )
            AgendaModeOption(
                label = "周表",
                selected = !agendaMode,
                onClick = { onAgendaChange(false) },
                modifier = Modifier.weight(1f),
            )
        }
    }
}

@Composable
private fun AgendaModeOption(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(50))
            .background(if (selected) HezhiColors.Paper else Color.Transparent)
            .clickable(onClick = onClick)
            .padding(vertical = 7.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = if (selected) HezhiPageTokens.PrimaryButton else HezhiColors.Titanium,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
        )
    }
}

@Composable
private fun AgendaDateLine(
    selectedDate: LocalDate,
    week: Int,
    onDateJump: (Offset) -> Unit,
) {
    val handle = rememberOriginHandle()
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .trackOrigin(handle)
            .clip(RoundedCornerShape(10.dp))
            .clickable { onDateJump(handle.center()) }
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = "${selectedDate.monthValue} 月 ${selectedDate.dayOfMonth} 日 · ${weekdayFull(selectedDate.dayOfWeek.value)} · 第 $week 周",
            style = MaterialTheme.typography.bodyMedium,
            color = HezhiColors.Titanium,
            modifier = Modifier.weight(1f),
        )
        Icon(
            imageVector = Icons.Rounded.ExpandMore,
            contentDescription = "选择日期",
            tint = HezhiColors.Titanium,
            modifier = Modifier.size(18.dp),
        )
    }
}

@Composable
private fun WeekStrip(
    weekDates: List<LocalDate>,
    selectedDate: LocalDate,
    today: LocalDate,
    courseDays: Map<LocalDate, Boolean>,
    onSelectDate: (LocalDate) -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(3.dp),
    ) {
        weekDates.forEach { date ->
            val selected = date == selectedDate
            val isToday = date == today
            Column(
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(16.dp))
                    .background(if (selected) HezhiPageTokens.PrimaryButton else Color.Transparent)
                    .clickable { onSelectDate(date) }
                    .padding(vertical = 8.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text(
                    text = AGENDA_WEEKDAYS[date.dayOfWeek.value - 1],
                    style = MaterialTheme.typography.labelSmall,
                    color = if (selected) HezhiPageTokens.PrimaryButtonContent else HezhiColors.Titanium,
                )
                Spacer(Modifier.height(3.dp))
                Text(
                    text = date.dayOfMonth.toString(),
                    style = MaterialTheme.typography.titleMedium,
                    color = if (selected) HezhiPageTokens.PrimaryButtonContent else if (isToday) HezhiPageTokens.PrimaryButton else HezhiColors.Ink,
                    fontWeight = if (selected || isToday) FontWeight.SemiBold else FontWeight.Medium,
                )
                Spacer(Modifier.height(3.dp))
                Box(
                    modifier = Modifier
                        .size(4.dp)
                        .background(
                            if (courseDays[date] == true) {
                                if (selected) HezhiPageTokens.PrimaryButtonContent.copy(alpha = 0.9f) else HezhiColors.Jade
                            } else {
                                Color.Transparent
                            },
                            CircleShape,
                        ),
                )
            }
        }
    }
}

@Composable
private fun AgendaHeroCard(
    selectedDate: LocalDate,
    today: LocalDate,
    now: LocalDateTime,
    semesterStart: LocalDate?,
    courses: List<Course>,
    periodTimes: List<PeriodTime>,
    occurrences: List<CourseOccurrence>,
    onOpenCourse: (Course, Offset) -> Unit,
) {
    val current = if (selectedDate == today) occurrences.firstOrNull { CourseSchedule.state(it, now.toLocalTime()) == CourseTimeState.ONGOING } else null
    val next = if (selectedDate == today) occurrences.firstOrNull { CourseSchedule.state(it, now.toLocalTime()) == CourseTimeState.UPCOMING } else null
    val ended = occurrences.count { CourseSchedule.state(it, now.toLocalTime()) == CourseTimeState.ENDED }
    val future = if (selectedDate == today && current == null && next == null) findNextOccurrence(courses, semesterStart, periodTimes, selectedDate, now) else null
    val shown = current ?: next ?: occurrences.firstOrNull()
    val showFuture = current == null && next == null && future != null
    val course = if (showFuture) future?.second?.course else shown?.course
    val heroOccurrence = if (showFuture) future?.second else shown
    val label: String
    val subtitle: String
    when {
        selectedDate != today -> {
            label = if (selectedDate == today.plusDays(1)) "明日预告" else "${weekdayFull(selectedDate.dayOfWeek.value)}安排"
            subtitle = if (occurrences.isEmpty()) "当天没有课程" else "当天共 ${occurrences.size} 节课"
        }
        current != null -> {
            label = "正在上课"
            subtitle = "还剩 ${minutesUntil(now, current.end)} 分钟"
        }
        next != null -> {
            label = "下一节"
            val minutes = minutesUntil(now, next.start)
            subtitle = if (minutes <= 0) "即将上课" else "$minutes 分钟后上课"
        }
        future != null -> {
            label = if (future.first == today.plusDays(1)) "明日预告" else "${weekdayFull(future.first.dayOfWeek.value)}预告"
            subtitle = if (occurrences.isEmpty()) "今天没有课程" else "今日课程已结束"
        }
        else -> {
            label = "今日课程"
            subtitle = if (ended > 0) "今天的课已上完" else "近期没有安排课程"
        }
    }
    val handle = rememberOriginHandle()
    val dark = HezhiAppearance.darkMode
    val shape = RoundedCornerShape(26.dp)
    val heroBrush = if (dark) {
        Brush.linearGradient(listOf(Color(0xFF172B46), Color(0xFF1B3347), Color(0xFF143B38)))
    } else {
        Brush.linearGradient(listOf(Color(0xFFE3EFFF), Color(0xFFE6F1FF), Color(0xFFDCEEFD)))
    }
    val borderColor = if (dark) Color(0xFF2E4A63) else Color(0xFFD2E4F9)
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(heroBrush)
            .border(1.dp, borderColor, shape)
            .trackOrigin(handle)
            .clickable(enabled = course != null) {
                course?.let { onOpenCourse(it, handle.center()) }
            },
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 18.dp, top = 16.dp, bottom = 16.dp, end = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Surface(
                    shape = RoundedCornerShape(50),
                    color = if (dark) Color(0xFF29435D) else Color(0xFFFFFFFF).copy(alpha = 0.72f),
                    contentColor = if (dark) Color(0xFFB8D9FF) else HezhiPageTokens.PrimaryButton,
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Box(
                            modifier = Modifier
                                .size(6.dp)
                                .background(if (dark) Color(0xFF9BC9FF) else HezhiPageTokens.PrimaryButton, CircleShape),
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = "$label  ·  $subtitle",
                            style = MaterialTheme.typography.labelMedium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
                Spacer(Modifier.height(10.dp))
                Text(
                    text = course?.name ?: if (selectedDate == today) "近期没有安排课程" else "当天没有课程",
                    style = MaterialTheme.typography.headlineMedium,
                    color = if (dark) Color(0xFFF2F7FF) else Color(0xFF12243B),
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                if (heroOccurrence != null) {
                    Spacer(Modifier.height(10.dp))
                    HeroDetailRow(
                        icon = Icons.Rounded.Schedule,
                        text = "${heroOccurrence.start.format(AGENDA_TIME)} – ${heroOccurrence.end.format(AGENDA_TIME)}",
                        color = if (dark) Color(0xFFB7CBE0) else Color(0xFF52647A),
                    )
                    Spacer(Modifier.height(7.dp))
                    HeroDetailRow(
                        icon = Icons.Rounded.Place,
                        text = heroOccurrence.course.classroom.ifBlank { "教室未填" },
                        color = if (dark) Color(0xFFB7CBE0) else Color(0xFF52647A),
                    )
                }
            }
            CampusIllustration(
                modifier = Modifier
                    .width(124.dp)
                    .height(132.dp),
            )
        }
    }
}

@Composable
private fun HeroDetailRow(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    text: String,
    color: Color,
) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(icon, contentDescription = null, tint = color, modifier = Modifier.size(17.dp))
        Spacer(Modifier.width(7.dp))
        Text(
            text = text,
            style = MaterialTheme.typography.bodyLarge,
            color = color,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun CampusIllustration(modifier: Modifier = Modifier) {
    val dark = HezhiAppearance.darkMode
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val sun = if (dark) Color(0xFFB8934C) else Color(0xFFF7D89F)
        val cloud = if (dark) Color(0xFF5C7895).copy(alpha = 0.55f) else Color.White.copy(alpha = 0.8f)
        val hill = if (dark) Color(0xFF2B4B5F) else Color(0xFFD4E5F5)
        val building = if (dark) Color(0xFFAAC4E1) else Color(0xFFF4FAFF)
        val shade = if (dark) Color(0xFF7396BD) else Color(0xFF94B8DE)
        val roof = if (dark) Color(0xFF6389B7) else Color(0xFFABC9E9)
        val tree = if (dark) Color(0xFF4E9C96) else Color(0xFFA8D9DA)

        drawCircle(sun, radius = w * 0.10f, center = Offset(w * 0.82f, h * 0.18f))
        // Clouds
        drawRoundRect(cloud, Offset(w * 0.06f, h * 0.18f), Size(w * 0.26f, h * 0.035f), CornerRadius(h * 0.02f))
        drawRoundRect(cloud, Offset(w * 0.58f, h * 0.30f), Size(w * 0.22f, h * 0.03f), CornerRadius(h * 0.015f))
        // Ground
        val ground = Path().apply {
            moveTo(0f, h * 0.84f)
            lineTo(w * 0.20f, h * 0.74f)
            lineTo(w * 0.40f, h * 0.76f)
            lineTo(w * 0.57f, h * 0.60f)
            lineTo(w * 0.75f, h * 0.66f)
            lineTo(w, h * 0.58f)
            lineTo(w, h)
            lineTo(0f, h)
            close()
        }
        drawPath(ground, hill)
        // Building
        val bx = w * 0.33f
        val by = h * 0.44f
        drawRoundRect(building, Offset(bx, by), Size(w * 0.34f, h * 0.38f), CornerRadius(w * 0.025f))
        drawRect(roof, Offset(bx - w * 0.035f, by - h * 0.055f), Size(w * 0.41f, h * 0.065f))
        drawRect(shade, Offset(bx + w * 0.25f, by), Size(w * 0.09f, h * 0.38f))
        drawCircle(Color.White.copy(alpha = 0.95f), radius = w * 0.045f, center = Offset(w * 0.50f, by + h * 0.035f))
        drawCircle(if (dark) Color(0xFF4F78A8) else Color(0xFF7BA4D3), radius = w * 0.031f, center = Offset(w * 0.50f, by + h * 0.035f))
        // Windows / columns
        val col = if (dark) Color(0xFF315577) else Color(0xFFB7D5F1)
        val gap = w * 0.055f
        repeat(4) { i ->
            val x = bx + w * 0.055f + gap * i
            drawRect(col, Offset(x, by + h * 0.16f), Size(w * 0.028f, h * 0.22f))
        }
        // Door
        drawRoundRect(if (dark) Color(0xFF42678E) else Color(0xFF7BA7D5), Offset(w * 0.44f, by + h * 0.26f), Size(w * 0.12f, h * 0.17f), CornerRadius(w * 0.018f))
        // Trees
        listOf(0.16f to 0.88f, 0.25f to 0.84f, 0.78f to 0.82f, 0.89f to 0.78f).forEachIndexed { index, (tx, ty) ->
            val x = w * tx
            val y = h * ty
            val r = w * (0.065f + (index % 2) * 0.012f)
            drawRoundRect(if (dark) Color(0xFF6C8FA3) else Color(0xFF84B8C8), Offset(x - w * 0.008f, y - r * 1.2f), Size(w * 0.016f, r * 2f), CornerRadius(w * 0.008f))
            drawCircle(tree, radius = r, center = Offset(x, y - r * 0.95f))
            drawCircle(tree.copy(alpha = 0.8f), radius = r * 0.75f, center = Offset(x - r * 0.55f, y - r * 0.55f))
            drawCircle(tree.copy(alpha = 0.7f), radius = r * 0.8f, center = Offset(x + r * 0.5f, y - r * 0.55f))
        }
    }
}

@Composable
private fun QuickActionRow(
    learningPending: Int?,
    onQuickAction: (String) -> Unit,
) {
    GlassCard(contentPadding = PaddingValues(horizontal = 6.dp, vertical = 12.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            QuickActionTile(
                label = "付款码",
                icon = Icons.Rounded.QrCode2,
                accent = HezhiPageTokens.PrimaryButton,
                well = HezhiPageTokens.PrimaryButtonContainer,
                onClick = { onQuickAction("campus_card") },
                modifier = Modifier.weight(1f),
            )
            QuickActionTile(
                label = "取件码",
                icon = Icons.Rounded.Inventory2,
                accent = HezhiColors.Amber,
                well = HezhiColors.AmberWash,
                onClick = { onQuickAction("pickup") },
                modifier = Modifier.weight(1f),
            )
            QuickActionTile(
                label = "洗衣扫码",
                icon = Icons.Rounded.LocalLaundryService,
                accent = HezhiColors.Jade,
                well = HezhiColors.JadeWash,
                onClick = { onQuickAction("laundry") },
                modifier = Modifier.weight(1f),
            )
            QuickActionTile(
                label = "学习待办",
                icon = Icons.Rounded.AutoStories,
                accent = if (HezhiAppearance.darkMode) Color(0xFFB7A8FF) else Color(0xFF6C5DA5),
                well = if (HezhiAppearance.darkMode) Color(0xFF2C2650) else Color(0xFFECE8F6),
                onClick = { onQuickAction("learning") },
                badge = learningPending?.takeIf { it > 0 }?.let { if (it > 99) "99+" else it.toString() },
                modifier = Modifier.weight(1f),
            )
        }
    }
}

@Composable
private fun QuickActionTile(
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    accent: Color,
    well: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    badge: String? = null,
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 2.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(modifier = Modifier.size(48.dp)) {
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(RoundedCornerShape(15.dp))
                    .background(well),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = accent,
                    modifier = Modifier.size(23.dp),
                )
            }
            if (badge != null) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .size(18.dp)
                        .clip(CircleShape)
                        .background(HezhiColors.Ember),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = badge,
                        color = Color.White,
                        fontSize = 9.sp,
                        fontWeight = FontWeight.SemiBold,
                    )
                }
            }
        }
        Spacer(Modifier.height(6.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = HezhiColors.Ink,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun AgendaCoursesCard(
    selectedDate: LocalDate,
    today: LocalDate,
    now: LocalDateTime,
    occurrences: List<CourseOccurrence>,
    onOpenCourse: (Course, Offset) -> Unit,
) {
    val isToday = selectedDate == today
    val states = occurrences.map { occurrence ->
        if (isToday) CourseSchedule.state(occurrence, now.toLocalTime()) else CourseTimeState.UPCOMING
    }
    val ended = occurrences.filterIndexed { index, _ -> states[index] == CourseTimeState.ENDED }
    val remaining = occurrences.filterIndexed { index, _ -> states[index] != CourseTimeState.ENDED }
    var showEnded by remember(selectedDate) { mutableStateOf(false) }
    val heading = when {
        isToday && remaining.isNotEmpty() -> "今天还有 ${remaining.size} 堂课"
        isToday && occurrences.isNotEmpty() -> "今天的课已上完"
        isToday -> "今天没有课"
        occurrences.isNotEmpty() -> "当天共有 ${occurrences.size} 堂课"
        else -> "这天没有课"
    }
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = heading,
                style = MaterialTheme.typography.titleLarge,
                color = HezhiColors.Ink,
                modifier = Modifier.weight(1f),
            )
            if (ended.isNotEmpty()) {
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .clickable { showEnded = !showEnded }
                        .padding(horizontal = 4.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "已结束 ${ended.size} 堂",
                        style = MaterialTheme.typography.bodySmall,
                        color = HezhiColors.Titanium,
                    )
                    Icon(
                        imageVector = if (showEnded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                        contentDescription = if (showEnded) "收起已结束课程" else "展开已结束课程",
                        tint = HezhiColors.Titanium,
                        modifier = Modifier.size(18.dp),
                    )
                }
            }
        }
        Spacer(Modifier.height(8.dp))
        GlassCard(contentPadding = PaddingValues(0.dp)) {
            val shown = if (isToday) {
                remaining + if (showEnded) ended else emptyList()
            } else {
                occurrences
            }
            if (shown.isEmpty()) {
                Text(
                    text = if (isToday && ended.isNotEmpty()) "今天的课程已全部结束" else "这天没有课程",
                    style = MaterialTheme.typography.bodyMedium,
                    color = HezhiColors.Titanium,
                    modifier = Modifier.padding(16.dp),
                )
            } else {
                shown.forEachIndexed { index, occurrence ->
                    AgendaCourseRow(
                        occurrence = occurrence,
                        state = if (isToday) CourseSchedule.state(occurrence, now.toLocalTime()) else CourseTimeState.UPCOMING,
                        onOpenCourse = onOpenCourse,
                    )
                    if (index < shown.lastIndex) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(1.dp)
                                .background(HezhiColors.Hairline),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun AgendaCourseRow(
    occurrence: CourseOccurrence,
    state: CourseTimeState,
    onOpenCourse: (Course, Offset) -> Unit,
) {
    val dark = HezhiAppearance.darkMode
    val base = coursePalette(occurrence.course)
    val accent = if (dark) lerp(base.accent, Color.White, 0.35f) else base.accent
    val ended = state == CourseTimeState.ENDED
    val handle = rememberOriginHandle()
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .trackOrigin(handle)
            .clickable { onOpenCourse(occurrence.course, handle.center()) }
            .alpha(if (ended) 0.55f else 1f)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.width(54.dp)) {
            Text(
                text = occurrence.start.format(AGENDA_TIME),
                style = MaterialTheme.typography.bodyLarge,
                color = HezhiColors.Ink,
                fontWeight = FontWeight.SemiBold,
            )
            Spacer(Modifier.height(2.dp))
            Text(
                text = occurrence.end.format(AGENDA_TIME),
                style = MaterialTheme.typography.bodySmall,
                color = HezhiColors.Titanium2,
            )
        }
        Box(
            modifier = Modifier
                .padding(horizontal = 9.dp)
                .width(3.dp)
                .height(38.dp)
                .clip(RoundedCornerShape(50))
                .background(accent),
        )
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = occurrence.course.name,
                style = MaterialTheme.typography.titleMedium,
                color = if (ended) HezhiColors.Titanium else HezhiColors.Ink,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(Modifier.height(3.dp))
            Text(
                text = listOf(
                    occurrence.course.classroom.ifBlank { "教室未填" },
                    occurrence.course.teacher.ifBlank { "教师未填" },
                ).joinToString("  ·  "),
                style = MaterialTheme.typography.bodySmall,
                color = HezhiColors.Titanium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        Icon(
            imageVector = Icons.Rounded.ChevronRight,
            contentDescription = null,
            tint = HezhiColors.Titanium2,
            modifier = Modifier.size(19.dp),
        )
    }
}

private fun minutesUntil(now: LocalDateTime, target: LocalTime): Int {
    val current = now.toLocalTime()
    val targetMinutes = target.hour * 60 + target.minute
    val nowMinutes = current.hour * 60 + current.minute + current.second / 60.0
    return ((targetMinutes - nowMinutes).coerceAtLeast(0.0)).toInt()
}

private fun findNextOccurrence(
    courses: List<Course>,
    semesterStart: LocalDate?,
    periodTimes: List<PeriodTime>,
    today: LocalDate,
    now: LocalDateTime,
): Pair<LocalDate, CourseOccurrence>? {
    for (offset in 1L..7L) {
        val date = today.plusDays(offset)
        val occurrence = CourseSchedule.occurrencesOn(courses, date, semesterStart, periodTimes).firstOrNull()
        if (occurrence != null) return date to occurrence
    }
    return null
}
