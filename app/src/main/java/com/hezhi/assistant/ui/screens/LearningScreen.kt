package com.hezhi.assistant.ui.screens

import android.app.Activity
import android.content.Intent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.fillMaxSize
import com.hezhi.assistant.ui.theme.HezhiPageTokens
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Assignment
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Event
import androidx.compose.material.icons.rounded.HowToReg
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Login
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.OpenInBrowser
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.School
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.Switch
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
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
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.hezhi.assistant.MainViewModel
import com.hezhi.assistant.data.TodoTask
import com.hezhi.assistant.diagnostics.DiagLog
import com.hezhi.assistant.learning.ChaoxingWebActivity
import com.hezhi.assistant.learning.SessionStore
import com.hezhi.assistant.system.SystemPermissionSupport
import com.hezhi.assistant.ui.CalloutBox
import com.hezhi.assistant.ui.CalloutTone
import com.hezhi.assistant.ui.EmptyStateCard
import com.hezhi.assistant.ui.GlassCard
import com.hezhi.assistant.ui.GlassIconButton
import com.hezhi.assistant.ui.GlassSurface
import com.hezhi.assistant.ui.HezhiPrimaryButton
import com.hezhi.assistant.ui.HezhiSecondaryButton
import com.hezhi.assistant.ui.HezhiTextField
import com.hezhi.assistant.ui.ScreenHeader
import com.hezhi.assistant.ui.TagChip
import com.hezhi.assistant.ui.theme.HezhiColors

@Composable
fun LearningScreen(
    viewModel: MainViewModel,
) {
    val context = LocalContext.current
    val session by viewModel.session.collectAsState()
    val tasks by viewModel.learningTasks.collectAsState()
    val busy by viewModel.learningBusy.collectAsState()
    val error by viewModel.learningError.collectAsState()
    val warnings by viewModel.learningWarnings.collectAsState()
    val learningMessage by viewModel.learningMessage.collectAsState()
    val learningNotifyEnabled by viewModel.learningNotifyEnabled.collectAsState()
    val lifecycleOwner = LocalLifecycleOwner.current
    var notificationsAllowed by remember {
        mutableStateOf(SystemPermissionSupport.notificationsEnabled(context))
    }
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                notificationsAllowed = SystemPermissionSupport.notificationsEnabled(context)
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        notificationsAllowed = SystemPermissionSupport.notificationsEnabled(context)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    var filter by rememberSaveable { mutableStateOf("全部") }
    var phone by rememberSaveable { mutableStateOf("") }
    var password by remember { mutableStateOf("") }

    val webLoginLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            viewModel.onWebLoginReturned()
        } else if (SessionStore.hasCookies()) {
            viewModel.onWebLoginReturned()
        }
    }

    val taskLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) {
        viewModel.refreshTodos()
    }

    fun launchWebLogin() {
        webLoginLauncher.launch(
            Intent(context, ChaoxingWebActivity::class.java).apply {
                putExtra(ChaoxingWebActivity.EXTRA_MODE, ChaoxingWebActivity.MODE_LOGIN)
                putExtra(ChaoxingWebActivity.EXTRA_TITLE, "学习通网页登录")
            }
        )
    }

    fun launchTask(task: TodoTask) {
        val target = task.actionUrl.ifBlank { "https://i.chaoxing.com/base" }
        DiagLog.record(
            "学习通",
            "打开任务 type=${task.type} id=${task.id} url=${DiagLog.safeUrl(target)}",
        )
        taskLauncher.launch(
            Intent(context, ChaoxingWebActivity::class.java).apply {
                putExtra(ChaoxingWebActivity.EXTRA_MODE, ChaoxingWebActivity.MODE_TASK)
                putExtra(ChaoxingWebActivity.EXTRA_URL, target)
                putExtra(ChaoxingWebActivity.EXTRA_TITLE, "学习通 · ${task.type}")
            }
        )
    }

    val navBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    val typeOrder = listOf("作业", "考试", "签到", "通知")
    val presentTypes = tasks.map { it.type }.distinct()
        .sortedBy { typeOrder.indexOf(it).let { idx -> if (idx < 0) typeOrder.size else idx } }
    val filterOptions = listOf("全部") + presentTypes
    LaunchedEffect(filterOptions, filter) {
        if (filter !in filterOptions) filter = "全部"
    }
    val visibleTasks = tasks
        .filter { filter == "全部" || it.type == filter }
        .sortedWith(compareBy<TodoTask> { it.completed }.thenBy { it.dueEpochMs == null }
            .thenBy { it.dueEpochMs ?: Long.MAX_VALUE })

    Column(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding(),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = HezhiPageTokens.ContentPadding),
        ) {
            ScreenHeader(
                eyebrow = "合肥职业技术学院",
                title = "学习通待办",
                subtitle = when (session.mode) {
                    SessionStore.MODE_DEMO -> "本地演示模式 · 作业 / 考试 / 签到"
                    SessionStore.MODE_REAL -> "会话已保存在本机 · 只读同步"
                    else -> "作业 / 考试 / 签到 · 只读同步"
                },
                actions = {
                    if (session.mode != SessionStore.MODE_NONE) {
                        GlassIconButton(
                            icon = Icons.Rounded.Refresh,
                            contentDescription = "刷新待办",
                            onClick = viewModel::refreshTodos,
                            enabled = !busy,
                        )
                    }

                },
            )
            Spacer(Modifier.height(10.dp))
        }

        LazyColumn(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            contentPadding = PaddingValues(
                start = HezhiPageTokens.ContentPadding,
                end = HezhiPageTokens.ContentPadding,
                top = 4.dp,
                bottom = navBottom + 110.dp,
            ),
            verticalArrangement = Arrangement.spacedBy(HezhiPageTokens.ItemSpacing),
        ) {
        if (session.mode == SessionStore.MODE_NONE) {
            item {
                GlassCard {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(46.dp)
                                .clip(CircleShape)
                                .background(HezhiColors.JadeWash),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.School,
                                contentDescription = null,
                                tint = HezhiColors.Jade,
                                modifier = Modifier.size(22.dp),
                            )
                        }
                        Spacer(Modifier.width(12.dp))
                        Column {
                            Text(
                                text = "连接学习通",
                                style = MaterialTheme.typography.titleMedium,
                                color = HezhiColors.Ink,
                            )
                            Spacer(Modifier.height(3.dp))
                            Text(
                                text = "登录后只读拉取待办；账号密码不会保存在应用里。",
                                style = MaterialTheme.typography.bodyMedium,
                                color = HezhiColors.Titanium,
                            )
                        }
                    }
                    Spacer(Modifier.height(16.dp))
                    HezhiTextField(
                        value = phone,
                        onValueChange = { phone = it },
                        label = "手机号",
                        placeholder = "学习通绑定手机号",
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                    )
                    Spacer(Modifier.height(10.dp))
                    HezhiTextField(
                        value = password,
                        onValueChange = { password = it },
                        label = "密码",
                        placeholder = "学习通密码",
                        visualTransformation = PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                    )
                    Spacer(Modifier.height(14.dp))
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        HezhiPrimaryButton(
                            text = if (busy) "正在同步…" else "登录并同步",
                            onClick = {
                                if (!busy) viewModel.login(phone, password)
                            },
                            enabled = !busy && phone.isNotBlank() && password.isNotBlank(),
                            icon = Icons.Rounded.Login,
                        )
                        HezhiSecondaryButton(
                            text = "网页登录",
                            onClick = { launchWebLogin() },
                            enabled = !busy,
                            icon = Icons.Rounded.OpenInBrowser,
                        )
                    }
                    if (busy) {
                        Spacer(Modifier.height(12.dp))
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(18.dp),
                                strokeWidth = 2.dp,
                                color = HezhiColors.Jade,
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = "正在登录并读取学习通待办…",
                                style = MaterialTheme.typography.bodySmall,
                                color = HezhiColors.Titanium,
                            )
                        }
                    }
                    if (!error.isNullOrBlank()) {
                        Spacer(Modifier.height(12.dp))
                        CalloutBox(error!!, tone = CalloutTone.Error)
                    }
                    Spacer(Modifier.height(12.dp))
                    TextButton(
                        onClick = viewModel::startDemo,
                        enabled = !busy,
                    ) {
                        Text(
                            text = "先用本地演示体验（非真实学习通数据）",
                            style = MaterialTheme.typography.labelLarge,
                            color = HezhiColors.Jade,
                        )
                    }
                }
            }
            item {
                CalloutBox(
                    text = "密码登录若遇到验证码/二次校验，请点「网页登录」在弹出的学习通官方页面完成验证码或扫码。应用只拉取待办列表；作业、考试、签到由你本人在官方页面完成。",
                    tone = CalloutTone.Info,
                )
            }
        } else {
            item {
                ProfileCard(
                    name = session.profile?.name.orEmpty().ifBlank { "学习通用户" },
                    school = session.profile?.school.orEmpty().ifBlank { "合肥职业技术学院" },
                    demo = session.mode == SessionStore.MODE_DEMO,
                    busy = busy,
                    onLogout = viewModel::logoutLearning,
                )
            }

            if (session.mode == SessionStore.MODE_REAL) {
                item {
                    LearningNotificationCard(
                        enabled = learningNotifyEnabled,
                        notificationsAllowed = notificationsAllowed,
                        onToggle = viewModel::setLearningNotify,
                        onOpenNotifications = {
                            SystemPermissionSupport.openNotificationSettings(context)
                        },
                    )
                }
            }

            if (!learningMessage.isNullOrBlank()) {
                item {
                    CalloutBox(learningMessage!!, tone = CalloutTone.Success)
                }
            }
            if (!error.isNullOrBlank()) {
                item {
                    CalloutBox(error!!, tone = CalloutTone.Error)
                }
            }
            if (warnings.isNotEmpty()) {
                item {
                    CalloutBox(
                        text = "部分数据未拉取成功：\n" + warnings.take(5).joinToString("\n"),
                        tone = CalloutTone.Warning,
                    )
                }
            }
            if (session.mode == SessionStore.MODE_DEMO) {
                item {
                    CalloutBox(
                        text = "当前是本地演示模式：待办数量和「标记完成」只在本机模拟，不代表真实学习通状态。",
                        tone = CalloutTone.Warning,
                    )
                }
            }
            if (busy) {
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center,
                    ) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(18.dp),
                            strokeWidth = 2.dp,
                            color = HezhiColors.Jade,
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = "正在同步学习通…",
                            style = MaterialTheme.typography.bodySmall,
                            color = HezhiColors.Titanium,
                        )
                    }
                }
            }
            if (tasks.isNotEmpty()) {
                item {
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        filterOptions.forEach { option ->
                            val count = if (option == "全部") tasks.size
                            else tasks.count { it.type == option }
                            TagChip(
                                text = if (option == "全部") "全部 $count" else "$option $count",
                                selected = filter == option,
                                onClick = { filter = option },
                            )
                        }
                    }
                }
            }
            if (tasks.isEmpty() && !busy) {
                item {
                    EmptyStateCard(
                        icon = Icons.Rounded.CheckCircle,
                        title = "暂无待办",
                        message = if (session.mode == SessionStore.MODE_DEMO) {
                            "演示任务已全部完成，或可以在详情中退出演示模式。"
                        } else {
                            "当前没有拉取到待办任务，可以点击右上角刷新。"
                        },
                    )
                }
            } else if (visibleTasks.isEmpty()) {
                item {
                    EmptyStateCard(
                        icon = Icons.Rounded.CheckCircle,
                        title = "这个分类下暂无待办",
                        message = "切换上方筛选查看其他类型的任务。",
                    )
                }
            } else {
                items(visibleTasks, key = { it.id }) { task ->
                    TaskCard(
                        task = task,
                        demo = session.mode == SessionStore.MODE_DEMO,
                        onOpen = { launchTask(task) },
                        onCompleteDemo = { viewModel.completeDemoTask(task.id) },
                        onMarkRead = { viewModel.markNoticeTaskRead(task.id) },
                    )
                }
            }
            item {
                Text(
                    text = "学习通接口为只读同步；「去处理」会在应用内打开已登录会话的学习通官方页面，返回后自动刷新。通知类任务可自行点「标记已读」隐藏，不会自动标记。",
                    style = MaterialTheme.typography.bodySmall,
                    color = HezhiColors.Titanium2,
                    modifier = Modifier.padding(horizontal = 4.dp),
                )
            }
        }
    }

    }
}

@Composable
private fun LearningNotificationCard(
    enabled: Boolean,
    notificationsAllowed: Boolean,
    onToggle: (Boolean) -> Unit,
    onOpenNotifications: () -> Unit,
) {
    GlassCard(contentPadding = PaddingValues(16.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "学习通新待办通知",
                    style = MaterialTheme.typography.titleMedium,
                    color = HezhiColors.Ink,
                )
                Spacer(Modifier.height(3.dp))
                Text(
                    text = "约每 30 分钟由系统定时检查一次；发现新作业、考试、签到或通知时弹出本地通知。实际时间可能受系统省电策略影响，不需要 App 常驻后台。",
                    style = MaterialTheme.typography.bodySmall,
                    color = HezhiColors.Titanium,
                )
            }
            Switch(checked = enabled, onCheckedChange = onToggle)
        }
        if (enabled && !notificationsAllowed) {
            Spacer(Modifier.height(6.dp))
            TextButton(onClick = onOpenNotifications) {
                Text(
                    text = "系统通知权限未开启，点此去开启",
                    style = MaterialTheme.typography.labelLarge,
                    color = HezhiColors.Jade,
                )
            }
        }
    }
}

@Composable
private fun ProfileCard(
    name: String,
    school: String,
    demo: Boolean,
    busy: Boolean,
    onLogout: () -> Unit,
) {
    GlassCard(contentPadding = PaddingValues(16.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(CircleShape)
                    .background(if (demo) HezhiColors.AmberWash else HezhiColors.JadeWash),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = name.take(1),
                    style = MaterialTheme.typography.titleLarge,
                    color = if (demo) HezhiColors.Amber else HezhiColors.Jade,
                )
            }
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = name,
                        style = MaterialTheme.typography.titleMedium,
                        color = HezhiColors.Ink,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false),
                    )
                    Spacer(Modifier.width(8.dp))
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = if (demo) HezhiColors.AmberWash else HezhiColors.JadeWash,
                        contentColor = if (demo) HezhiColors.Amber else HezhiColors.Jade,
                    ) {
                        Text(
                            text = if (demo) "本地演示" else "已连接",
                            style = MaterialTheme.typography.labelSmall,
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
                        )
                    }
                }
                Spacer(Modifier.height(3.dp))
                Text(
                    text = school,
                    style = MaterialTheme.typography.bodySmall,
                    color = HezhiColors.Titanium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            TextButton(onClick = onLogout, enabled = !busy) {
                Text(
                    text = if (demo) "退出演示" else "退出",
                    style = MaterialTheme.typography.labelMedium,
                    color = HezhiColors.Titanium,
                )
            }
        }
    }
}

private data class TypeVisual(
    val icon: ImageVector,
    val background: Color,
    val accent: Color,
)

private fun typeVisual(type: String): TypeVisual = when (type) {
    "作业" -> TypeVisual(Icons.Rounded.Assignment, Color(0xFFE8EEF8), Color(0xFF476BA3))
    "考试" -> TypeVisual(Icons.Rounded.Event, Color(0xFFF7EEE1), Color(0xFF91632F))
    "签到" -> TypeVisual(Icons.Rounded.HowToReg, Color(0xFFE7F1EC), Color(0xFF2F7760))
    else -> TypeVisual(Icons.Rounded.Notifications, Color(0xFFECE8F6), Color(0xFF6C5DA5))
}

@Composable
private fun TaskCard(
    task: TodoTask,
    demo: Boolean,
    onOpen: () -> Unit,
    onCompleteDemo: () -> Unit,
    onMarkRead: () -> Unit,
) {
    val visual = typeVisual(task.type)
    val shape = RoundedCornerShape(22.dp)
    GlassSurface(
        modifier = Modifier.fillMaxWidth(),
        shape = shape,
        contentPadding = PaddingValues(15.dp),
    ) {
        Column {
            Row(verticalAlignment = Alignment.Top) {
                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(visual.background),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = visual.icon,
                        contentDescription = null,
                        tint = visual.accent,
                        modifier = Modifier.size(20.dp),
                    )
                }
                Spacer(Modifier.width(11.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = task.type,
                            style = MaterialTheme.typography.labelSmall,
                            color = visual.accent,
                            fontWeight = FontWeight.SemiBold,
                        )
                        if (task.course.isNotBlank()) {
                            Text(
                                text = " · ${task.course}",
                                style = MaterialTheme.typography.labelSmall,
                                color = HezhiColors.Titanium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                    Spacer(Modifier.height(3.dp))
                    Text(
                        text = task.title,
                        style = MaterialTheme.typography.titleMedium,
                        color = if (task.completed) HezhiColors.Titanium else HezhiColors.Ink,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                    if (task.dueText.isNotBlank()) {
                        Spacer(Modifier.height(6.dp))
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Rounded.Schedule,
                                contentDescription = null,
                                tint = HezhiColors.Titanium2,
                                modifier = Modifier.size(13.dp),
                            )
                            Spacer(Modifier.width(5.dp))
                            Text(
                                text = task.dueText,
                                style = MaterialTheme.typography.bodySmall,
                                color = HezhiColors.Titanium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                    if (task.detail.isNotBlank()) {
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = task.detail,
                            style = MaterialTheme.typography.bodySmall,
                            color = HezhiColors.Titanium2,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
            Spacer(Modifier.height(12.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                val statusColor = if (task.completed) HezhiColors.Jade else visual.accent
                val statusBg = if (task.completed) HezhiColors.JadeWash else visual.background
                Surface(
                    shape = RoundedCornerShape(50),
                    color = statusBg,
                    contentColor = statusColor,
                ) {
                    Text(
                        text = task.status.ifBlank { "待处理" },
                        style = MaterialTheme.typography.labelSmall,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Spacer(Modifier.weight(1f))
                if (demo) {
                    if (task.completed) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Rounded.CheckCircle,
                                contentDescription = null,
                                tint = HezhiColors.Jade,
                                modifier = Modifier.size(18.dp),
                            )
                            Spacer(Modifier.width(5.dp))
                            Text(
                                text = "已完成",
                                style = MaterialTheme.typography.labelLarge,
                                color = HezhiColors.Jade,
                            )
                        }
                    } else {
                        HezhiPrimaryButton(
                            text = "标记完成",
                            onClick = onCompleteDemo,
                            icon = Icons.Rounded.CheckCircle,
                        )
                    }
                } else {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(2.dp),
                    ) {
                        if (task.id.startsWith("notice-")) {
                            TextButton(
                                onClick = onMarkRead,
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp),
                            ) {
                                Text(
                                    text = "标记已读",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = HezhiColors.Titanium,
                                )
                            }
                        }
                        HezhiSecondaryButton(
                            text = "去处理",
                            onClick = onOpen,
                            icon = Icons.Rounded.OpenInBrowser,
                        )
                    }
                }
            }
        }
    }
}
