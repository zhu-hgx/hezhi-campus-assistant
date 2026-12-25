package com.hezhi.assistant.academic

import android.graphics.Color as AndroidColor
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowBack
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.hezhi.assistant.data.LocalStore
import com.hezhi.assistant.timetable.CourseWeeks
import com.hezhi.assistant.ui.CalloutBox
import com.hezhi.assistant.ui.CalloutTone
import com.hezhi.assistant.ui.GlassCard
import com.hezhi.assistant.ui.GlassIconButton
import com.hezhi.assistant.ui.GlassSurface
import com.hezhi.assistant.ui.HezhiPrimaryButton
import com.hezhi.assistant.ui.HezhiTextField
import com.hezhi.assistant.ui.TagChip
import com.hezhi.assistant.ui.theme.HezhiAppearance
import com.hezhi.assistant.ui.theme.HezhiColors
import com.hezhi.assistant.ui.theme.HezhiPageTokens
import com.hezhi.assistant.ui.theme.HezhiTheme
import org.json.JSONObject
import java.io.File
import java.time.LocalDate
import java.util.Locale

/**
 * 教务中心：成绩、考试安排、调课消息、空闲教室。全部只读，数据只在本次页面内存中展示。
 * 每次查询通过 [AcademicWebActivity] 复用学校统一认证后的 WebView 会话。
 */
class AcademicCenterActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val darkBars = HezhiAppearance.darkMode
        enableEdgeToEdge(
            statusBarStyle = if (darkBars) {
                SystemBarStyle.dark(AndroidColor.TRANSPARENT)
            } else {
                SystemBarStyle.light(AndroidColor.TRANSPARENT, AndroidColor.TRANSPARENT)
            },
            navigationBarStyle = if (darkBars) {
                SystemBarStyle.dark(AndroidColor.TRANSPARENT)
            } else {
                SystemBarStyle.light(AndroidColor.TRANSPARENT, AndroidColor.TRANSPARENT)
            },
        )
        setContent {
            HezhiTheme {
                AcademicCenterScreen(onBack = { finish() })
            }
        }
    }
}

private data class CenterTab(
    val kind: String,
    val label: String,
    val action: String,
)

private val CENTER_TABS = listOf(
    CenterTab(AcademicWebActivity.KIND_SCORES, "成绩", "查询成绩"),
    CenterTab(AcademicWebActivity.KIND_EXAMS, "考试", "查询考试安排"),
    CenterTab(AcademicWebActivity.KIND_MESSAGES, "调课消息", "刷新教务消息"),
    CenterTab(AcademicWebActivity.KIND_EMPTY_ROOMS, "空闲教室", "查询空闲教室"),
)

@Composable
private fun AcademicCenterScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    val localStore = remember { LocalStore(File(context.filesDir, "store")) }
    val semesterStart = remember {
        localStore.loadTimetables().firstOrNull { it.isCurrent }?.semesterStart
            ?.let { runCatching { LocalDate.parse(it) }.getOrNull() }
    }
    val currentWeek = remember(semesterStart) {
        CourseWeeks.currentWeek(semesterStart, LocalDate.now())?.coerceAtLeast(1) ?: 1
    }
    val defaultTerm = remember {
        AcademicSessionStore.lastTerm(context) ?: AcademicDefaults.currentTerm()
    }

    var selectedKind by rememberSaveable { mutableStateOf(AcademicWebActivity.KIND_SCORES) }
    var year by rememberSaveable { mutableIntStateOf(defaultTerm.year) }
    var termNo by rememberSaveable { mutableIntStateOf(defaultTerm.term) }
    var loggedIn by remember { mutableStateOf(AcademicSessionStore.isLoggedIn(context)) }
    var roomWeek by rememberSaveable { mutableIntStateOf(currentWeek) }
    var roomWeekday by rememberSaveable { mutableIntStateOf(LocalDate.now().dayOfWeek.value) }
    var selectedPeriods by remember { mutableStateOf(setOf(1, 2)) }
    var campusId by rememberSaveable { mutableStateOf("") }

    val results = remember { mutableStateMapOf<String, JSONObject>() }
    val errors = remember { mutableStateMapOf<String, String>() }
    var loading by remember { mutableStateOf(false) }
    var pendingKey by remember { mutableStateOf("") }
    var localError by remember { mutableStateOf<String?>(null) }

    val term = AcademicTerm(year, termNo)
    val mask = selectedPeriods.fold(0) { acc, p -> acc or (1 shl (p - 1)) }
    fun keyFor(
        kind: String,
        y: Int = year,
        t: Int = termNo,
        w: Int = roomWeek,
        d: Int = roomWeekday,
        m: Int = mask,
        c: String = campusId,
    ): String = when (kind) {
        AcademicWebActivity.KIND_MESSAGES -> "messages"
        AcademicWebActivity.KIND_EMPTY_ROOMS -> "rooms-$y-$t-$w-$d-$m-$c"
        else -> "$kind-$y-$t"
    }
    val currentKey = keyFor(selectedKind)
    val showFilters = selectedKind != AcademicWebActivity.KIND_MESSAGES
    val showRoomFilters = selectedKind == AcademicWebActivity.KIND_EMPTY_ROOMS
    val currentData = results[currentKey]
    val currentError = errors[currentKey]
    val scoreReport = remember(currentData, selectedKind) {
        if (selectedKind == AcademicWebActivity.KIND_SCORES && currentData != null) {
            ScoreReport.fromJson(currentData)
        } else {
            null
        }
    }
    val examReport = remember(currentData, selectedKind) {
        if (selectedKind == AcademicWebActivity.KIND_EXAMS && currentData != null) {
            ExamReport.fromJson(currentData)
        } else {
            null
        }
    }
    val messageReport = remember(currentData, selectedKind) {
        if (selectedKind == AcademicWebActivity.KIND_MESSAGES && currentData != null) {
            MessageReport.fromJson(currentData)
        } else {
            null
        }
    }
    val roomReport = remember(currentData, selectedKind) {
        if (selectedKind == AcademicWebActivity.KIND_EMPTY_ROOMS && currentData != null) {
            EmptyRoomReport.fromJson(currentData)
        } else {
            null
        }
    }

    val launcher = rememberLauncherForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        loading = false
        loggedIn = AcademicSessionStore.isLoggedIn(context)
        val raw = result.data?.getStringExtra(AcademicWebActivity.EXTRA_RESULT)
        if (result.resultCode != android.app.Activity.RESULT_OK || raw.isNullOrBlank()) {
            if (pendingKey.isNotBlank()) errors[pendingKey] = "已取消本次教务查询"
            pendingKey = ""
            return@rememberLauncherForActivityResult
        }
        val json = runCatching { JSONObject(raw) }.getOrNull()
        if (json == null) {
            if (pendingKey.isNotBlank()) errors[pendingKey] = "教务返回数据无法解析"
            pendingKey = ""
            return@rememberLauncherForActivityResult
        }
        val key = pendingKey
        pendingKey = ""
        if (key.isBlank()) return@rememberLauncherForActivityResult
        if (json.optBoolean("ok")) {
            json.optJSONObject("data")?.let {
                results[key] = it
                errors.remove(key)
            }
        } else {
            errors[key] = json.optString("message").ifBlank { "教务查询失败" }
        }
    }

    fun query() {
        localError = null
        if (showRoomFilters && selectedPeriods.isEmpty()) {
            localError = "请至少选择一个节次"
            return
        }
        if (showRoomFilters && (roomWeek !in 1..30 || roomWeekday !in 1..7)) {
            localError = "周次或星期不正确"
            return
        }
        val key = currentKey
        pendingKey = key
        loading = true
        errors.remove(key)
        val intent = AcademicWebActivity.intent(
            context = context,
            kind = selectedKind,
            year = year,
            term = term,
            week = roomWeek,
            weekday = roomWeekday,
            sectionsMask = mask,
            campusId = campusId.trim(),
        )
        launcher.launch(intent)
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(HezhiColors.Air)
            .statusBarsPadding(),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            GlassIconButton(
                icon = Icons.Rounded.ArrowBack,
                contentDescription = "返回",
                onClick = onBack,
            )
            Spacer(Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "教务中心",
                    style = MaterialTheme.typography.titleLarge,
                    color = HezhiColors.Ink,
                )
                Text(
                    text = if (loggedIn) {
                        "已复用学校统一认证登录 · 只读查询"
                    } else {
                        "未登录 · 查询时会打开学校统一认证"
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = HezhiColors.Titanium,
                )
            }
        }

        LazyColumn(
            modifier = Modifier.fillMaxWidth().weight(1f),
            contentPadding = PaddingValues(
                start = HezhiPageTokens.ContentPadding,
                end = HezhiPageTokens.ContentPadding,
                top = 4.dp,
                bottom = 36.dp,
            ),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            item {
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    CENTER_TABS.forEach { tab ->
                        TagChip(
                            text = tab.label,
                            selected = selectedKind == tab.kind,
                            onClick = {
                                localError = null
                                selectedKind = tab.kind
                            },
                        )
                    }
                }
            }

            if (showFilters) {
                item {
                    AcademicTermCard(
                        year = year,
                        termNo = termNo,
                        onYearChange = { year = it },
                        onTermChange = { termNo = it },
                    )
                }
            }

            if (showRoomFilters) {
                item {
                    EmptyRoomFilterCard(
                        week = roomWeek,
                        weekday = roomWeekday,
                        selectedPeriods = selectedPeriods,
                        campusId = campusId,
                        onWeekChange = { roomWeek = it.coerceIn(1, 30) },
                        onWeekdayChange = { roomWeekday = it },
                        onTogglePeriod = { period ->
                            selectedPeriods = if (period in selectedPeriods) {
                                selectedPeriods - period
                            } else {
                                selectedPeriods + period
                            }
                        },
                        onCampusChange = { campusId = it },
                    )
                }
            }

            item {
                val action = CENTER_TABS.firstOrNull { it.kind == selectedKind }?.action ?: "查询"
                Column {
                    HezhiPrimaryButton(
                        text = if (loading) "正在读取教务系统…" else action,
                        onClick = { if (!loading) query() },
                        enabled = !loading,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    localError?.let { message ->
                        Spacer(Modifier.height(8.dp))
                        CalloutBox(message, tone = CalloutTone.Warning)
                    }
                }
            }

            item {
                CalloutBox(
                    text = "只读取教务数据，不提交选课/退课等任何修改；结果仅在本页内存中显示，不写入本机文件。",
                    tone = CalloutTone.Info,
                )
            }

            if (currentError != null) {
                item {
                    CalloutBox(currentError, tone = CalloutTone.Error)
                }
            }

            if (currentData != null && currentError == null) {
                when (selectedKind) {
                    AcademicWebActivity.KIND_SCORES -> {
                        val report = scoreReport
                        if (report != null) {
                            item { ScoreSummaryCard(report) }
                            if (report.items.isEmpty()) {
                                item { EmptyResult("该学期没有成绩记录") }
                            } else {
                                items(report.items) { item -> ScoreRow(item) }
                            }
                        }
                    }
                    AcademicWebActivity.KIND_EXAMS -> {
                        val report = examReport
                        if (report != null) {
                            if (report.items.isEmpty()) {
                                item { EmptyResult("该学期没有考试安排") }
                            } else {
                                items(report.items) { item -> ExamRow(item) }
                            }
                        }
                    }
                    AcademicWebActivity.KIND_MESSAGES -> {
                        val report = messageReport
                        if (report != null) {
                            if (report.items.isEmpty()) {
                                item { EmptyResult("没有教务调课/改课消息") }
                            } else {
                                items(report.items) { item -> MessageRow(item) }
                            }
                        }
                    }
                    AcademicWebActivity.KIND_EMPTY_ROOMS -> {
                        val report = roomReport
                        if (report != null) {
                            item {
                                Text(
                                    text = "第 ${report.week} 周 · ${weekdayName(report.weekday)} · ${periodLabel(report.sectionsMask)} · " +
                                        "共 ${report.items.size} 间",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = HezhiColors.Titanium,
                                )
                            }
                            if (report.items.isEmpty()) {
                                item { EmptyResult("没有找到符合条件的空闲教室") }
                            } else {
                                items(report.items) { item -> EmptyRoomRow(item) }
                            }
                        }
                    }
                }
            } else if (currentError == null) {
                item {
                    EmptyResult(
                        if (loading) "正在读取教务数据，请稍候…" else "选择条件后点击上方按钮开始查询"
                    )
                }
            }
        }
    }
}

@Composable
internal fun AcademicTermCard(
    year: Int,
    termNo: Int,
    onYearChange: (Int) -> Unit,
    onTermChange: (Int) -> Unit,
) {
    GlassCard(contentPadding = PaddingValues(14.dp)) {
        Text(
            text = "查询学期",
            style = MaterialTheme.typography.labelMedium,
            color = HezhiColors.Titanium,
        )
        Spacer(Modifier.height(6.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            GlassIconButton(
                icon = Icons.Rounded.ChevronLeft,
                contentDescription = "上一年",
                onClick = { onYearChange((year - 1).coerceAtLeast(2000)) },
            )
            Text(
                text = "$year-${year + 1} 学年",
                style = MaterialTheme.typography.titleMedium,
                color = HezhiColors.Ink,
                modifier = Modifier.weight(1f),
                textAlign = androidx.compose.ui.text.style.TextAlign.Center,
            )
            GlassIconButton(
                icon = Icons.Rounded.ChevronRight,
                contentDescription = "下一年",
                onClick = { onYearChange((year + 1).coerceAtMost(2100)) },
            )
        }
        Spacer(Modifier.height(6.dp))
        Row(
            modifier = Modifier.horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            (1..3).forEach { no ->
                TagChip(
                    text = "第$no 学期",
                    selected = termNo == no,
                    onClick = { onTermChange(no) },
                )
            }
        }
    }
}

@Composable
private fun EmptyRoomFilterCard(
    week: Int,
    weekday: Int,
    selectedPeriods: Set<Int>,
    campusId: String,
    onWeekChange: (Int) -> Unit,
    onWeekdayChange: (Int) -> Unit,
    onTogglePeriod: (Int) -> Unit,
    onCampusChange: (String) -> Unit,
) {
    GlassCard(contentPadding = PaddingValues(14.dp)) {
        Text("周次", style = MaterialTheme.typography.labelMedium, color = HezhiColors.Titanium)
        Spacer(Modifier.height(4.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            GlassIconButton(
                icon = Icons.Rounded.ChevronLeft,
                contentDescription = "上一周",
                onClick = { onWeekChange(week - 1) },
                enabled = week > 1,
            )
            Text(
                text = "第 $week 周",
                style = MaterialTheme.typography.titleMedium,
                color = HezhiColors.Ink,
                modifier = Modifier.weight(1f),
                textAlign = androidx.compose.ui.text.style.TextAlign.Center,
            )
            GlassIconButton(
                icon = Icons.Rounded.ChevronRight,
                contentDescription = "下一周",
                onClick = { onWeekChange(week + 1) },
                enabled = week < 30,
            )
        }
        Spacer(Modifier.height(6.dp))
        Text("星期", style = MaterialTheme.typography.labelMedium, color = HezhiColors.Titanium)
        Spacer(Modifier.height(4.dp))
        Row(
            modifier = Modifier.horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            (1..7).forEach { day ->
                TagChip(
                    text = weekdayShort(day),
                    selected = weekday == day,
                    onClick = { onWeekdayChange(day) },
                )
            }
        }
        Spacer(Modifier.height(6.dp))
        Text("节次（可多选）", style = MaterialTheme.typography.labelMedium, color = HezhiColors.Titanium)
        Spacer(Modifier.height(4.dp))
        Row(
            modifier = Modifier.horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            listOf(1 to 2, 3 to 4, 5 to 6, 7 to 8, 9 to 10).forEach { (a, b) ->
                val selected = a in selectedPeriods || b in selectedPeriods
                TagChip(
                    text = "$a-$b 节",
                    selected = selected,
                    onClick = {
                        if (selected) {
                            onTogglePeriod(a)
                            onTogglePeriod(b)
                        } else {
                            onTogglePeriod(a)
                            onTogglePeriod(b)
                        }
                    },
                )
            }
        }
        Spacer(Modifier.height(6.dp))
        HezhiTextField(
            value = campusId,
            onValueChange = onCampusChange,
            label = "校区编号（可选）",
            placeholder = "留空查询全部校区，例如 1",
        )
    }
}

@Composable
private fun EmptyResult(text: String) {
    GlassSurface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        contentPadding = PaddingValues(18.dp),
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.bodyMedium,
            color = HezhiColors.Titanium,
        )
    }
}

@Composable
private fun ScoreSummaryCard(report: ScoreReport) {
    val s = report.summary
    GlassCard(contentPadding = PaddingValues(16.dp)) {
        Text(
            text = report.label.ifBlank { "成绩统计" },
            style = MaterialTheme.typography.labelMedium,
            color = HezhiColors.Titanium,
        )
        Spacer(Modifier.height(8.dp))
        Row(modifier = Modifier.fillMaxWidth()) {
            SummaryMetric("课程", s.count.toString(), Modifier.weight(1f))
            SummaryMetric("学分", formatDouble(s.creditTotal, 1), Modifier.weight(1f))
            SummaryMetric("平均分", formatDouble(s.averageScore, 1), Modifier.weight(1f))
            SummaryMetric("加权绩点", formatDouble(s.averagePoint, 2), Modifier.weight(1f))
        }
    }
}

@Composable
private fun SummaryMetric(label: String, value: String, modifier: Modifier = Modifier) {
    Column(modifier = modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = value,
            style = MaterialTheme.typography.titleMedium,
            color = HezhiColors.Ink,
            fontWeight = FontWeight.SemiBold,
        )
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = HezhiColors.Titanium2,
        )
    }
}

@Composable
private fun ScoreRow(item: ScoreItem) {
    GlassSurface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        contentPadding = PaddingValues(14.dp),
    ) {
        Column {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = item.course,
                    style = MaterialTheme.typography.titleSmall,
                    color = HezhiColors.Ink,
                    modifier = Modifier.weight(1f),
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    text = item.score.ifBlank { "—" },
                    style = MaterialTheme.typography.titleMedium,
                    color = when {
                        item.scoreNumeric != null && item.scoreNumeric < 60 -> HezhiColors.Ember
                        item.scoreNumeric != null -> HezhiColors.Jade
                        else -> HezhiColors.Titanium
                    },
                    fontWeight = FontWeight.SemiBold,
                )
            }
            Spacer(Modifier.height(4.dp))
            Text(
                text = buildList {
                    item.credit?.let { add("${formatDouble(it, 1)} 学分") }
                    item.point?.let { add("绩点 ${formatDouble(it, 2)}") }
                    if (item.nature.isNotBlank()) add(item.nature)
                    if (item.teacher.isNotBlank()) add(item.teacher)
                }.joinToString(" · "),
                style = MaterialTheme.typography.bodySmall,
                color = HezhiColors.Titanium,
            )
        }
    }
}

@Composable
private fun ExamRow(item: ExamItem) {
    GlassSurface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        contentPadding = PaddingValues(14.dp),
    ) {
        Column {
            Text(
                text = item.course.ifBlank { item.examName },
                style = MaterialTheme.typography.titleSmall,
                color = HezhiColors.Ink,
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = buildList {
                    if (item.date.isNotBlank()) {
                        add(item.date + if (item.start.isNotBlank()) " ${item.start}-${item.end}" else "")
                    } else if (item.timeRaw.isNotBlank()) {
                        add(item.timeRaw)
                    } else {
                        add("考试时间待定")
                    }
                    if (item.room.isNotBlank()) add(item.room)
                    if (item.seat.isNotBlank()) add("座位 ${item.seat}")
                }.joinToString(" · "),
                style = MaterialTheme.typography.bodySmall,
                color = HezhiColors.Titanium,
            )
            if (item.method.isNotBlank() || item.examName.isNotBlank()) {
                Spacer(Modifier.height(2.dp))
                Text(
                    text = listOf(item.examName, item.method).filter { it.isNotBlank() }.joinToString(" · "),
                    style = MaterialTheme.typography.bodySmall,
                    color = HezhiColors.Titanium2,
                )
            }
        }
    }
}

@Composable
private fun MessageRow(item: AcademicMessage) {
    GlassSurface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        contentPadding = PaddingValues(14.dp),
    ) {
        Column {
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (item.unread) {
                    Box(
                        modifier = Modifier
                            .size(7.dp)
                            .background(HezhiColors.Ember, RoundedCornerShape(50)),
                    )
                    Spacer(Modifier.width(6.dp))
                }
                Text(
                    text = item.title.ifBlank { "教务消息" },
                    style = MaterialTheme.typography.titleSmall,
                    color = HezhiColors.Ink,
                    modifier = Modifier.weight(1f),
                )
            }
            if (item.time.isNotBlank()) {
                Spacer(Modifier.height(3.dp))
                Text(
                    text = item.time,
                    style = MaterialTheme.typography.bodySmall,
                    color = HezhiColors.Titanium2,
                )
            }
            if (item.content.isNotBlank()) {
                Spacer(Modifier.height(5.dp))
                Text(
                    text = item.content,
                    style = MaterialTheme.typography.bodyMedium,
                    color = HezhiColors.Titanium,
                    maxLines = 6,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

@Composable
private fun EmptyRoomRow(item: EmptyRoom) {
    GlassSurface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        contentPadding = PaddingValues(14.dp),
    ) {
        Column {
            Text(
                text = item.name,
                style = MaterialTheme.typography.titleSmall,
                color = HezhiColors.Ink,
            )
            Spacer(Modifier.height(3.dp))
            Text(
                text = buildList {
                    if (item.campus.isNotBlank()) add(item.campus)
                    if (item.building.isNotBlank()) add(item.building)
                    item.seats?.let { add("$it 座") }
                    if (item.category.isNotBlank()) add(item.category)
                }.joinToString(" · "),
                style = MaterialTheme.typography.bodySmall,
                color = HezhiColors.Titanium,
            )
        }
    }
}

private fun formatDouble(value: Double?, digits: Int): String {
    if (value == null || value.isNaN() || value.isInfinite()) return "—"
    return String.format(Locale.US, "%.${digits}f", value)
}

private fun weekdayShort(day: Int): String = when (day) {
    1 -> "周一"
    2 -> "周二"
    3 -> "周三"
    4 -> "周四"
    5 -> "周五"
    6 -> "周六"
    7 -> "周日"
    else -> "周?"
}

private fun weekdayName(day: Int): String = weekdayShort(day)

private fun periodLabel(mask: Int): String {
    if (mask == 0) return "全部节次"
    val periods = (1..10).filter { mask and (1 shl (it - 1)) != 0 }
    if (periods.isEmpty()) return "节次"
    val grouped = mutableListOf<String>()
    var start = periods.first()
    var last = start
    for (p in periods.drop(1)) {
        if (p == last + 1) {
            last = p
        } else {
            grouped += if (start == last) "$start" else "$start-$last"
            start = p
            last = p
        }
    }
    grouped += if (start == last) "$start" else "$start-$last"
    return grouped.joinToString(",") + " 节"
}
