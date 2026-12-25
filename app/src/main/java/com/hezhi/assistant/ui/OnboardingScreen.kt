package com.hezhi.assistant.ui

import android.Manifest
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Alarm
import androidx.compose.material.icons.rounded.BatteryChargingFull
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.rounded.Sms
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.hezhi.assistant.MainViewModel
import com.hezhi.assistant.academic.AcademicDefaults
import com.hezhi.assistant.timetable.PeriodTimes
import com.hezhi.assistant.system.SystemPermissionSupport
import com.hezhi.assistant.ui.theme.AirBackground
import com.hezhi.assistant.ui.theme.HezhiColors
import com.hezhi.assistant.ui.theme.HezhiPageTokens
import java.time.LocalDate

private val GUIDE_STEPS = listOf("介绍", "学号密码", "学期作息", "桌面小组件", "完成")

@Composable
fun OnboardingScreen(viewModel: MainViewModel) {
    val step by viewModel.guideStep.collectAsState()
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
                    1 -> GuideSource(viewModel)
                    2 -> GuidePreferences(
                        semesterStart = semesterStart,
                        onPickDate = { showDatePicker = true },
                        periodTimes = periodTimes,
                        defaultApplied = defaultApplied,
                        onApplyDefault = {
                            viewModel.setPeriodSchedule(null, PeriodTimes.defaultRule(), PeriodTimes.defaults())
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
        GuideLine(Icons.Rounded.School, "数据只保存在本机；直连教务的学号、密码会加密保存；学习通只保存会话。")
    }
    Spacer(Modifier.height(16.dp))
    Text(
        "权限与后台",
        style = MaterialTheme.typography.titleMedium,
        color = HezhiColors.Ink,
        fontWeight = FontWeight.SemiBold,
    )
    Spacer(Modifier.height(4.dp))
    Text(
        "点右侧按钮前往系统授权，所有权限只在本机使用；未授权时相关功能会降级。",
        style = MaterialTheme.typography.bodySmall,
        color = HezhiColors.Titanium,
    )
    Spacer(Modifier.height(8.dp))
    PermissionGuideCard()
    Spacer(Modifier.height(10.dp))
    AutoStartReasonCard()
}

@Composable
private fun PermissionGuideCard() {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    var refreshTicket by remember { mutableIntStateOf(0) }
    var smsRequested by rememberSaveable { mutableStateOf(false) }
    val smsLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission(),
    ) {
        smsRequested = true
        refreshTicket++
    }
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) refreshTicket++
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val notifications = remember(refreshTicket) {
        SystemPermissionSupport.notificationsEnabled(context)
    }
    val liveSupported = remember { SystemPermissionSupport.liveActivitySupported() }
    val liveActivity = remember(refreshTicket) {
        SystemPermissionSupport.liveActivityEnabled(context)
    }
    val exactAlarm = remember(refreshTicket) {
        SystemPermissionSupport.exactAlarmEnabled(context)
    }
    val batteryUnrestricted = remember(refreshTicket) {
        SystemPermissionSupport.batteryOptimizationIgnored(context)
    }
    val listenerEnabled = remember(refreshTicket) {
        SystemPermissionSupport.notificationListenerEnabled(context)
    }
    val smsGranted = remember(refreshTicket) {
        SystemPermissionSupport.smsPermissionGranted(context)
    }

    GlassCard(contentPadding = PaddingValues(0.dp)) {
        PermissionRow(
            icon = Icons.Rounded.Notifications,
            title = "通知权限",
            description = "课前提醒、上课倒计时和通知栏实时活动",
            granted = notifications,
            actionText = "去开启",
            onAction = { SystemPermissionSupport.openNotificationSettings(context) },
        )
        if (liveSupported) {
            PermissionSeparator()
            PermissionRow(
                icon = Icons.Rounded.Bolt,
                title = "实时活动",
                description = "允许在流体云 / 灵动岛显示上课倒计时",
                granted = liveActivity,
                actionText = "去开启",
                onAction = { SystemPermissionSupport.openLiveActivitySettings(context) },
            )
        }
        PermissionSeparator()
        PermissionRow(
            icon = Icons.Rounded.Alarm,
            title = "闹钟权限",
            description = "精确提醒上课；未开启时会降级为普通提醒",
            granted = exactAlarm,
            actionText = "去开启",
            onAction = { SystemPermissionSupport.openExactAlarmSettings(context) },
        )
        PermissionSeparator()
        PermissionRow(
            icon = Icons.Rounded.BatteryChargingFull,
            title = "后台运行（电池优化）",
            description = "避免提醒、桌面小组件和快递同步被后台冻结",
            granted = batteryUnrestricted,
            actionText = "去设置",
            onAction = { SystemPermissionSupport.openBatteryOptimizationSettings(context) },
        )
        PermissionSeparator()
        PermissionRow(
            icon = Icons.Rounded.RestartAlt,
            title = "自启动",
            description = "重启后恢复提醒、桌面小组件和后台任务",
            granted = null,
            actionText = "去设置",
            onAction = {
                if (!SystemPermissionSupport.openAutoStartSettings(context)) {
                    Toast.makeText(
                        context,
                        "未找到本机自启动设置，请到系统设置搜索「自启动」",
                        Toast.LENGTH_LONG,
                    ).show()
                    SystemPermissionSupport.openAppDetails(context)
                }
            },
        )
        PermissionSeparator()
        PermissionRow(
            icon = Icons.Rounded.NotificationsActive,
            title = "通知使用权",
            description = "识别菜鸟等快递通知里的取件码",
            granted = listenerEnabled,
            optional = true,
            actionText = "去开启",
            onAction = { SystemPermissionSupport.openNotificationListenerSettings(context) },
        )
        PermissionSeparator()
        PermissionRow(
            icon = Icons.Rounded.Sms,
            title = "短信权限",
            description = "扫描取件短信里的取件码",
            granted = smsGranted,
            optional = true,
            actionText = if (smsRequested) "去设置" else "去开启",
            onAction = {
                if (!smsGranted && !smsRequested) {
                    smsLauncher.launch(Manifest.permission.READ_SMS)
                } else {
                    SystemPermissionSupport.openAppDetails(context)
                }
            },
        )
    }
}

@Composable
private fun PermissionRow(
    icon: ImageVector,
    title: String,
    description: String,
    granted: Boolean?,
    actionText: String,
    onAction: () -> Unit,
    optional: Boolean = false,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 14.dp, vertical = 11.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .size(34.dp)
                .clip(RoundedCornerShape(11.dp))
                .background(HezhiPageTokens.PrimaryButtonContainer),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = HezhiPageTokens.PrimaryButton,
                modifier = Modifier.size(18.dp),
            )
        }
        Spacer(Modifier.width(10.dp))
        Column(modifier = Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    color = HezhiColors.Ink,
                    fontWeight = FontWeight.Medium,
                )
                if (optional) {
                    Spacer(Modifier.width(5.dp))
                    Text(
                        text = "可选",
                        style = MaterialTheme.typography.labelSmall,
                        color = HezhiColors.Titanium2,
                    )
                }
            }
            Text(
                text = description,
                style = MaterialTheme.typography.bodySmall,
                color = HezhiColors.Titanium,
            )
        }
        Spacer(Modifier.width(6.dp))
        if (granted == true) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Rounded.CheckCircle,
                    contentDescription = null,
                    tint = HezhiColors.Jade,
                    modifier = Modifier.size(14.dp),
                )
                Spacer(Modifier.width(3.dp))
                Text(
                    text = "已开启",
                    style = MaterialTheme.typography.labelSmall,
                    color = HezhiColors.Jade,
                )
            }
        } else {
            TextButton(
                onClick = onAction,
                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp),
            ) {
                Text(
                    text = actionText,
                    style = MaterialTheme.typography.labelMedium,
                    color = HezhiPageTokens.PrimaryButton,
                )
            }
        }
    }
}

@Composable
private fun PermissionSeparator() {
    Box(
        modifier = Modifier
            .padding(horizontal = 14.dp)
            .fillMaxWidth()
            .height(1.dp)
            .background(HezhiColors.Hairline),
    )
}

@Composable
private fun AutoStartReasonCard() {
    GlassCard(contentPadding = PaddingValues(14.dp)) {
        Row(verticalAlignment = Alignment.Top) {
            Icon(
                imageVector = Icons.Rounded.Info,
                contentDescription = null,
                tint = HezhiColors.Jade,
                modifier = Modifier.size(18.dp),
            )
            Spacer(Modifier.width(8.dp))
            Column {
                Text(
                    text = "为什么需要自启动",
                    style = MaterialTheme.typography.titleSmall,
                    color = HezhiColors.Ink,
                    fontWeight = FontWeight.SemiBold,
                )
                Spacer(Modifier.height(3.dp))
                Text(
                    text = "手机重启后，自启动用于恢复课表提醒、上课倒计时和桌面小组件刷新，也能减少快递取件识别等后台任务被系统拦截。未开启时，重启后提醒可能不生效，需要再次打开合职助手才会恢复。不同品牌入口名称不同，如果没有跳到对应页面，请在系统设置里搜索「自启动」或「应用启动管理」。",
                    style = MaterialTheme.typography.bodySmall,
                    color = HezhiColors.Titanium,
                )
            }
        }
    }
}

@Composable
private fun GuideSource(viewModel: MainViewModel) {
    val savedAccount by viewModel.academicDirectAccount.collectAsState()
    val syncState by viewModel.academicDirectSync.collectAsState()
    var account by remember(savedAccount) { mutableStateOf(savedAccount) }
    var password by remember { mutableStateOf("") }
    Text("输入学号和密码", style = MaterialTheme.typography.headlineMedium, color = HezhiColors.Ink, fontWeight = FontWeight.SemiBold)
    Spacer(Modifier.height(8.dp))
    Text(
        "输入学号和学校统一身份认证密码，直接读取当前学期课表，不需要在网页里登录。读取成功后会新建课表。",
        style = MaterialTheme.typography.bodyMedium,
        color = HezhiColors.Titanium,
    )
    Spacer(Modifier.height(14.dp))
    AcademicDirectLoginCard(
        account = account,
        onAccountChange = {
            account = it
            viewModel.clearAcademicDirectSyncState()
        },
        password = password,
        onPasswordChange = {
            password = it
            viewModel.clearAcademicDirectSyncState()
        },
        busy = syncState.running,
        success = syncState.success,
        message = syncState.message,
        onSubmit = {
            val term = AcademicDefaults.currentTerm()
            viewModel.syncAcademicDirect(account.trim(), password, term.year, term.term)
        },
        buttonText = "登录并获取课表",
        busyText = "正在登录并读取课表…",
    )
    Spacer(Modifier.height(10.dp))
    Text(
        "直连失败时，可稍后在课程表右上角「+」里选择「网页登录获取课表」作为备用方式；也可以先跳过，稍后设置。",
        style = MaterialTheme.typography.bodySmall,
        color = HezhiColors.Titanium2,
    )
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
    Text("这些都可以跳过，之后可在「+ → 课表管理」里修改当前课表开学时间，在课表左侧节次里设置上课时间。", style = MaterialTheme.typography.bodyMedium, color = HezhiColors.Titanium)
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
        "把常用功能 4×2、课表 4×2 或 2×2 小部件放到桌面；常用功能里可直接打开二维码支付、洗衣机扫码和身份码。",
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
