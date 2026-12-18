package com.hezhi.assistant.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Alarm
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.School
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.hezhi.assistant.MainViewModel
import com.hezhi.assistant.academic.AcademicDefaults
import com.hezhi.assistant.academic.AcademicWebActivity
import com.hezhi.assistant.timetable.PeriodTimes
import com.hezhi.assistant.ui.theme.AirBackground
import com.hezhi.assistant.ui.theme.HezhiColors
import com.hezhi.assistant.ui.theme.HezhiPageTokens
import java.time.LocalDate

private val GUIDE_STEPS = listOf("介绍", "课表来源", "学期作息", "桌面小组件", "完成")

@Composable
fun OnboardingScreen(viewModel: MainViewModel) {
    val step by viewModel.guideStep.collectAsState()
    val context = LocalContext.current
    val semesterStartRaw by viewModel.semesterStart.collectAsState()
    val periodTimes by viewModel.periodTimes.collectAsState()
    val courses by viewModel.courses.collectAsState()
    val showLunar by viewModel.showLunar.collectAsState()
    var showDatePicker by remember { mutableStateOf(false) }
    var defaultApplied by remember { mutableStateOf(false) }
    val semesterStart = semesterStartRaw?.let { runCatching { LocalDate.parse(it) }.getOrNull() }

    BackHandler(enabled = step > 0) { viewModel.setGuideStep(step - 1) }

    Box(modifier = Modifier.fillMaxSize()) {
        AirBackground(Modifier.fillMaxSize())
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(top = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "首次设置 · ${step + 1}/${GUIDE_STEPS.size}",
                    style = MaterialTheme.typography.labelMedium,
                    color = HezhiColors.Titanium,
                    modifier = Modifier.weight(1f),
                )
                TextButton(onClick = { viewModel.finishGuide() }) {
                    Text("跳过", color = HezhiColors.Titanium)
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                GUIDE_STEPS.forEachIndexed { index, _ ->
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(4.dp)
                            .background(
                                if (index <= step) HezhiPageTokens.PrimaryButton else Color(0xFFDDE2EA),
                                CircleShape,
                            ),
                    )
                }
            }
            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(top = 14.dp),
            ) {
                when (step) {
                    0 -> GuideIntro()
                    1 -> GuideSource(onLogin = {
                        val term = AcademicDefaults.currentTerm()
                        context.startActivity(
                            AcademicWebActivity.intent(
                                context = context,
                                kind = AcademicWebActivity.KIND_SCHEDULE,
                                year = term.year,
                                term = term,
                                wantTermStart = true,
                                forceLogin = false,
                            ),
                        )
                    })
                    2 -> GuidePreferences(
                        semesterStart = semesterStart,
                        onPickDate = { showDatePicker = true },
                        periodTimes = periodTimes,
                        defaultApplied = defaultApplied,
                        onApplyDefault = {
                            viewModel.setPeriodSchedule(PeriodTimes.defaultRule(), PeriodTimes.defaults())
                            defaultApplied = true
                        },
                    )
                    3 -> GuideWidgets()
                    else -> GuideDone(
                        courseCount = courses.size,
                        semesterStart = semesterStart,
                        hasEvening = periodTimes.size > 8,
                    )
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth().padding(vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                if (step > 0) {
                    HezhiSecondaryButton(
                        text = "上一步",
                        onClick = { viewModel.setGuideStep(step - 1) },
                        modifier = Modifier.weight(1f),
                    )
                }
                HezhiPrimaryButton(
                    text = if (step == GUIDE_STEPS.lastIndex) "完成并进入主页" else "下一步",
                    onClick = {
                        if (step == GUIDE_STEPS.lastIndex) viewModel.finishGuide()
                        else viewModel.setGuideStep(step + 1)
                    },
                    modifier = Modifier.weight(1f),
                )
            }
        }
    }
    if (showDatePicker) {
        DateJumpSheet(
            initial = semesterStart ?: LocalDate.now(),
            showLunar = showLunar,
            onShowLunarChange = viewModel::setShowLunar,
            onDismiss = { showDatePicker = false },
            onConfirm = {
                viewModel.setSemesterStart(it)
                showDatePicker = false
            },
        )
    }
}

@Composable
private fun GuideIntro() {
    Text("欢迎使用合职助手", style = MaterialTheme.typography.headlineMedium, color = HezhiColors.Ink, fontWeight = FontWeight.SemiBold)
    Spacer(Modifier.height(8.dp))
    Text(
        "一个本地优先的合肥职业技术学院校园助手：课程表、学习通待办、快递取件和校园生活。",
        style = MaterialTheme.typography.bodyLarge,
        color = HezhiColors.Titanium,
    )
    Spacer(Modifier.height(14.dp))
    GlassCard(contentPadding = androidx.compose.foundation.layout.PaddingValues(16.dp)) {
        GuideLine(Icons.Rounded.Notifications, "通知权限：用于课前提醒和通知栏上课倒计时，可稍后开启。")
        Spacer(Modifier.height(10.dp))
        GuideLine(Icons.Rounded.Alarm, "闹钟权限：用于按时提醒上课，未授权时降级为普通提醒。")
        Spacer(Modifier.height(10.dp))
        GuideLine(Icons.Rounded.School, "数据只保存在本机；学习通只保存会话，不保存密码。")
    }
}

@Composable
private fun GuideSource(onLogin: () -> Unit) {
    Text("课表从哪里来", style = MaterialTheme.typography.headlineMedium, color = HezhiColors.Ink, fontWeight = FontWeight.SemiBold)
    Spacer(Modifier.height(8.dp))
    Text("可以先选择任意一种，之后都能在课程表右上角「+」里重新操作。", style = MaterialTheme.typography.bodyMedium, color = HezhiColors.Titanium)
    Spacer(Modifier.height(14.dp))
    GlassCard(contentPadding = androidx.compose.foundation.layout.PaddingValues(16.dp)) {
        Text("教务同步", style = MaterialTheme.typography.titleMedium, color = HezhiColors.Ink)
        Text("打开学校统一身份认证并读取课表，登录可选。", style = MaterialTheme.typography.bodySmall, color = HezhiColors.Titanium)
        Spacer(Modifier.height(8.dp))
        HezhiSecondaryButton("去教务登录", onClick = onLogin, modifier = Modifier.fillMaxWidth())
    }
    Spacer(Modifier.height(10.dp))
    GlassCard(contentPadding = androidx.compose.foundation.layout.PaddingValues(16.dp)) {
        Text("图片导入 / 手动添加", style = MaterialTheme.typography.titleMedium, color = HezhiColors.Ink)
        Text("选择课表图片在本机 OCR 识别，或手动添加课程。", style = MaterialTheme.typography.bodySmall, color = HezhiColors.Titanium)
        Spacer(Modifier.height(8.dp))
        Text("完成后可在「课程表 → 右上角 +」找到这些入口。", style = MaterialTheme.typography.bodySmall, color = HezhiColors.Titanium2)
    }
}

@Composable
private fun GuidePreferences(
    semesterStart: LocalDate?,
    onPickDate: () -> Unit,
    periodTimes: List<com.hezhi.assistant.timetable.PeriodTime>,
    defaultApplied: Boolean,
    onApplyDefault: () -> Unit,
) {
    Text("学期与作息", style = MaterialTheme.typography.headlineMedium, color = HezhiColors.Ink, fontWeight = FontWeight.SemiBold)
    Spacer(Modifier.height(8.dp))
    Text("这些都可以跳过，之后可在「+ → 修改开学日期 / 上课时间」里补填。", style = MaterialTheme.typography.bodyMedium, color = HezhiColors.Titanium)
    Spacer(Modifier.height(14.dp))
    Text(
        "当前学期：${AcademicDefaults.currentTerm().label}（按日期自动推断，后续可在课程表教务同步确认）",
        style = MaterialTheme.typography.bodySmall,
        color = HezhiColors.Titanium2,
    )
    Spacer(Modifier.height(8.dp))
    GlassCard(contentPadding = androidx.compose.foundation.layout.PaddingValues(16.dp)) {
        Text("开学日期", style = MaterialTheme.typography.titleMedium, color = HezhiColors.Ink)
        Text(
            semesterStart?.let { "$it（${weekdayLabel(it)}）" } ?: "未设置，默认按第 1 周查看",
            style = MaterialTheme.typography.bodySmall,
            color = HezhiColors.Titanium,
        )
        Spacer(Modifier.height(8.dp))
        HezhiSecondaryButton("选择开学日期", onClick = onPickDate, modifier = Modifier.fillMaxWidth())
    }
    Spacer(Modifier.height(10.dp))
    GlassCard(contentPadding = androidx.compose.foundation.layout.PaddingValues(16.dp)) {
        Text("默认作息", style = MaterialTheme.typography.titleMedium, color = HezhiColors.Ink)
        Text(
            periodTimes.take(4).joinToString("  ") { "${it.period}. ${it.startText()}-${it.endText()}" },
            style = MaterialTheme.typography.bodySmall,
            color = HezhiColors.Titanium,
        )
        Text(
            if (defaultApplied) "已使用默认作息：课间 5 分钟、上午/下午各 4 节、无晚课。" else "课间 5 分钟、上午/下午各 4 节、无晚课。",
            style = MaterialTheme.typography.bodySmall,
            color = HezhiColors.Titanium2,
            modifier = Modifier.padding(top = 4.dp),
        )
        Spacer(Modifier.height(8.dp))
        HezhiSecondaryButton("采用默认作息", onClick = onApplyDefault, modifier = Modifier.fillMaxWidth())
    }
}

@Composable
private fun GuideWidgets() {
    Text(
        "桌面小组件",
        style = MaterialTheme.typography.headlineMedium,
        color = HezhiColors.Ink,
        fontWeight = FontWeight.SemiBold,
    )
    Spacer(Modifier.height(8.dp))
    Text(
        "把课表 4×2 或 2×2 小部件放到桌面，下课抬头就能看到接下来要上的课；今日课程上完后会自动预告明日课程。",
        style = MaterialTheme.typography.bodyLarge,
        color = HezhiColors.Titanium,
    )
    Spacer(Modifier.height(6.dp))
    Text(
        "可以现在添加，也可以稍后在右下角设置 → 桌面小组件里再次添加。部分手机桌面需要手动允许「桌面快捷方式」权限。",
        style = MaterialTheme.typography.bodyMedium,
        color = HezhiColors.Titanium2,
    )
    Spacer(Modifier.height(14.dp))
    WidgetSetupCards()
}

@Composable
private fun GuideDone(courseCount: Int, semesterStart: LocalDate?, hasEvening: Boolean) {
    Text("准备完成", style = MaterialTheme.typography.headlineMedium, color = HezhiColors.Ink, fontWeight = FontWeight.SemiBold)
    Spacer(Modifier.height(8.dp))
    Text("你现在可以进入主页，之后随时在课程表右上角「+」里修改课表来源和作息，也可以在右下角设置 → 桌面小组件里再次添加小部件。", style = MaterialTheme.typography.bodyMedium, color = HezhiColors.Titanium)
    Spacer(Modifier.height(14.dp))
    GlassCard(contentPadding = androidx.compose.foundation.layout.PaddingValues(16.dp)) {
        GuideLine(Icons.Rounded.CheckCircle, "课程表：$courseCount 门课程")
        Spacer(Modifier.height(8.dp))
        GuideLine(Icons.Rounded.CalendarMonth, "开学日期：${semesterStart?.toString() ?: "未设置"}")
        Spacer(Modifier.height(8.dp))
        GuideLine(Icons.Rounded.CheckCircle, if (hasEvening) "作息：包含晚课" else "作息：上午/下午共 8 节，无晚课")
    }
}

@Composable
private fun GuideLine(icon: androidx.compose.ui.graphics.vector.ImageVector, text: String) {
    Row(verticalAlignment = Alignment.Top) {
        Icon(icon, contentDescription = null, tint = HezhiColors.Jade, modifier = Modifier.size(18.dp))
        Spacer(Modifier.size(8.dp))
        Text(text, style = MaterialTheme.typography.bodyMedium, color = HezhiColors.Titanium)
    }
}

private fun weekdayLabel(date: LocalDate): String =
    listOf("周一", "周二", "周三", "周四", "周五", "周六", "周日")[date.dayOfWeek.value - 1]
