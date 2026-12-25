package com.hezhi.assistant.ui.screens

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.animation.core.LinearOutSlowInEasing
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.CreditCard
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.QrCode2
import androidx.compose.material.icons.rounded.WaterDrop
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.core.content.ContextCompat
import com.hezhi.assistant.life.pangguai.PangguaiDevice
import com.hezhi.assistant.life.pangguai.PangguaiLaundryActivity
import com.hezhi.assistant.life.pangguai.PangguaiServerOrder
import com.hezhi.assistant.life.pangguai.PangguaiViewModel
import com.hezhi.assistant.life.pangguai.PangguaiUiState
import com.hezhi.assistant.life.pangguai.QiekjOfficialRecharge
import com.hezhi.assistant.life.campuscard.CampusCardPaymentScreen
import com.hezhi.assistant.life.yunsport.YunSportRankBoard
import com.hezhi.assistant.life.yunsport.YunSportTerm
import com.hezhi.assistant.life.yunsport.YunSportViewModel
import com.hezhi.assistant.life.yunsport.YunSportUiState
import com.hezhi.assistant.life.wechat.WeChatMiniProgramLauncher
import com.hezhi.assistant.life.wechat.WeChatMiniProgramPage
import com.hezhi.assistant.life.wechat.WeChatMiniProgramPages
import com.hezhi.assistant.ui.CalloutBox
import com.hezhi.assistant.ui.CalloutTone
import com.hezhi.assistant.ui.GlassCard
import com.hezhi.assistant.ui.GlassIconButton
import com.hezhi.assistant.ui.HezhiPrimaryButton
import com.hezhi.assistant.ui.HezhiSecondaryButton
import com.hezhi.assistant.ui.HezhiTextField
import com.hezhi.assistant.ui.OriginHandle
import com.hezhi.assistant.ui.RevealLayer
import com.hezhi.assistant.ui.RevealPlacement
import com.hezhi.assistant.ui.ScreenHeader
import com.hezhi.assistant.ui.TagChip
import com.hezhi.assistant.ui.rememberOriginHandle
import com.hezhi.assistant.ui.trackOrigin
import com.hezhi.assistant.ui.theme.HezhiColors
import com.hezhi.assistant.ui.theme.LocalLowDeviceMode
import kotlinx.coroutines.launch
import com.hezhi.assistant.ui.theme.HezhiPageTokens
import java.util.Locale

/**
 * 「生活」页：胖乖生活、云运动与银通物联小程序快捷入口。
 *
 * 胖乖生活可以查看余额/最近设备并启动饮水设备（需二次确认，可能产生费用）；
 * 云运动严格只读，用于查看目标次数、合格次数、跑步记录和成绩。
 */
@Composable
fun LifeScreen(
    onOverlayVisibilityChange: (Boolean) -> Unit = {},
    campusCardRequestId: Long = 0L,
    active: Boolean = true,
) {
    val pagerState = rememberPagerState(initialPage = 0, pageCount = { 3 })
    val scope = rememberCoroutineScope()
    val section = pagerState.currentPage
    val sectionPosition = (pagerState.currentPage + pagerState.currentPageOffsetFraction).coerceIn(0f, 2f)
    val sectionSpec = if (LocalLowDeviceMode.current) snap() else tween<Float>(300, easing = LinearOutSlowInEasing)
    val pangguaiVm: PangguaiViewModel = viewModel()
    val yunSportVm: YunSportViewModel = viewModel()
    var campusCardOpen by remember { mutableStateOf(false) }
    var campusCardClosing by remember { mutableStateOf(false) }
    val campusCardOrigin = rememberOriginHandle()

    fun closeCampusCard() {
        if (campusCardOpen) campusCardClosing = true
    }

    LaunchedEffect(active) {
        if (active) {
            pangguaiVm.refreshIfStale()
            yunSportVm.refreshIfStale()
        }
    }
    LaunchedEffect(campusCardOpen) { onOverlayVisibilityChange(campusCardOpen) }
    LaunchedEffect(campusCardRequestId) {
        if (campusCardRequestId > 0L) {
            campusCardClosing = false
            campusCardOpen = true
            runCatching { pagerState.scrollToPage(2) }
        }
    }
    DisposableEffect(Unit) {
        onDispose { onOverlayVisibilityChange(false) }
    }

    Box(modifier = Modifier.fillMaxSize()) {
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
                    title = "校园生活",
                    subtitle = "胖乖生活 · 云运动 · 银通物联",
                    actions = {},
                )
                Spacer(Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("胖乖生活", "云运动", "银通物联").forEachIndexed { index, label ->
                        TagChip(
                            text = label,
                            selected = section == index,
                            selection = (1f - kotlin.math.abs(sectionPosition - index)).coerceIn(0f, 1f),
                            onClick = {
                                scope.launch { pagerState.animateScrollToPage(index, animationSpec = sectionSpec) }
                            },
                        )
                    }
                }
                Spacer(Modifier.height(4.dp))
            }
            HorizontalPager(
                state = pagerState,
                modifier = Modifier.weight(1f),
                userScrollEnabled = false,
                beyondViewportPageCount = 2,
                key = { it },
            ) { index ->
                when (index) {
                    0 -> PangguaiPanel(pangguaiVm, Modifier.fillMaxSize())
                    1 -> YunSportPanel(yunSportVm, Modifier.fillMaxSize())
                    else -> CampusCardPanel(
                        modifier = Modifier.fillMaxSize(),
                        qrOrigin = campusCardOrigin,
                        onOpenQr = {
                            campusCardClosing = false
                            campusCardOpen = true
                        },
                    )
                }
            }
        }

        if (campusCardOpen) {
            RevealLayer(
                origin = campusCardOrigin.center(),
                closing = campusCardClosing,
                placement = RevealPlacement.Full,
                isTop = true,
                onDismiss = { closeCampusCard() },
                onClosed = {
                    campusCardOpen = false
                    campusCardClosing = false
                },
            ) {
                CampusCardPaymentScreen(onClose = { closeCampusCard() })
            }
        }
    }
}

@Composable
private fun CampusCardPanel(
    modifier: Modifier = Modifier,
    qrOrigin: OriginHandle,
    onOpenQr: () -> Unit,
) {
    val context = LocalContext.current
    val navBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    LazyColumn(
        modifier = modifier.fillMaxWidth(),
        contentPadding = PaddingValues(
            start = HezhiPageTokens.ContentPadding,
            end = HezhiPageTokens.ContentPadding,
            top = 4.dp,
            bottom = navBottom + 110.dp,
        ),
        verticalArrangement = Arrangement.spacedBy(HezhiPageTokens.ItemSpacing),
    ) {
        item {
            GlassCard {
                Text(
                    "银通物联CARD",
                    style = MaterialTheme.typography.titleMedium,
                    color = HezhiColors.Ink,
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    "二维码支付已改为 App 内原生付款码，登录后可出示一卡通付款码；一卡通充值、电费缴纳、洗澡扫码仍复制 c1ns 短链并打开微信。",
                    style = MaterialTheme.typography.bodySmall,
                    color = HezhiColors.Titanium,
                )
            }
        }
        items(WeChatMiniProgramPages.pages) { page ->
            MiniProgramCard(
                page = page,
                context = context,
                qrOrigin = qrOrigin,
                onOpenQr = onOpenQr,
            )
        }
        item {
            CalloutBox(
                text = "除二维码支付外，其他入口复制的是 https://s.c1ns.cn/... 短链；在微信搜索页面粘贴搜索即可进入。",
                tone = CalloutTone.Info,
            )
        }
    }
}

@Composable
private fun MiniProgramCard(
    page: WeChatMiniProgramPage,
    context: android.content.Context,
    qrOrigin: OriginHandle,
    onOpenQr: () -> Unit,
) {
    GlassCard {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .size(42.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(HezhiColors.JadeWash),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = miniProgramIcon(page.token),
                    contentDescription = null,
                    tint = HezhiColors.Jade,
                    modifier = Modifier.size(22.dp),
                )
            }
            Spacer(Modifier.width(10.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    page.title,
                    style = MaterialTheme.typography.titleMedium,
                    color = HezhiColors.Ink,
                )
                Text(
                    page.subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = HezhiColors.Titanium,
                )
            }
        }
        Spacer(Modifier.height(10.dp))
        val isQrPayment = page.token == WeChatMiniProgramPages.SCAN_TOKEN
        if (isQrPayment) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                HezhiSecondaryButton(
                    text = "打开付款码",
                    onClick = onOpenQr,
                    modifier = Modifier
                        .weight(1f)
                        .trackOrigin(qrOrigin),
                )
                TextButton(
                    onClick = {
                        WeChatMiniProgramLauncher.copyLinkAndOpenWeChat(
                            context,
                            page.copyLink ?: WeChatMiniProgramPages.shareLink(page.token),
                        )
                    },
                ) {
                    Text(
                        "复制链接",
                        style = MaterialTheme.typography.labelMedium,
                        color = HezhiColors.Titanium,
                    )
                }
            }
        } else {
            HezhiSecondaryButton(
                text = "复制并开微信",
                onClick = {
                    WeChatMiniProgramLauncher.copyLinkAndOpenWeChat(
                        context,
                        page.copyLink ?: WeChatMiniProgramPages.shareLink(page.token),
                    )
                },
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}

private fun miniProgramIcon(token: String): ImageVector = when (token) {
    "mE1FMorv2L0TiAk" -> Icons.Rounded.CreditCard
    "BqwJJmV5xusse4o" -> Icons.Rounded.QrCode2
    "kk0wpmhI9IloRFy" -> Icons.Rounded.Bolt
    "pUAg9Q6TQzUMuyk" -> Icons.Rounded.WaterDrop
    else -> Icons.Rounded.CreditCard
}

private fun pangguaiOrderStatus(status: Int?): String = when (status) {
    0 -> "待支付"
    1 -> "订单超时"
    2 -> "已支付"
    3 -> "已完成"
    4 -> "已取消"
    5 -> "退款中"
    6 -> "已退款"
    else -> "状态 ${status ?: "—"}"
}

@Composable
private fun PangguaiPanel(vm: PangguaiViewModel, modifier: Modifier = Modifier) {
    val state by vm.state.collectAsState()
    val context = LocalContext.current
    var phone by rememberSaveable { mutableStateOf(state.phone) }
    var code by rememberSaveable { mutableStateOf("") }
    var pendingDevice by remember { mutableStateOf<PangguaiDevice?>(null) }
    var showOrders by rememberSaveable { mutableStateOf(false) }
    var cancelOrderTarget by remember { mutableStateOf<PangguaiServerOrder?>(null) }
    val notificationPermission = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission(),
    ) {
        pendingDevice?.let { vm.requestUnlock(it) }
        pendingDevice = null
    }
    fun startDevice(device: PangguaiDevice) {
        val needsPermission = Build.VERSION.SDK_INT >= 33 &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) !=
            PackageManager.PERMISSION_GRANTED
        if (needsPermission) {
            pendingDevice = device
            notificationPermission.launch(Manifest.permission.POST_NOTIFICATIONS)
        } else {
            vm.requestUnlock(device)
        }
    }
    val navBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()

    LaunchedEffect(state.phone) {
        if (state.phone.isNotBlank()) phone = state.phone
    }
    LaunchedEffect(state.loggedIn) {
        if (state.loggedIn) code = ""
    }

    LazyColumn(
        modifier = modifier.fillMaxWidth(),
        contentPadding = PaddingValues(
            start = HezhiPageTokens.ContentPadding,
            end = HezhiPageTokens.ContentPadding,
            top = 4.dp,
            bottom = navBottom + 110.dp,
        ),
        verticalArrangement = Arrangement.spacedBy(HezhiPageTokens.ItemSpacing),
    ) {
        if (!state.loggedIn) {
            item {
                GlassCard {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(44.dp)
                                .clip(CircleShape)
                                .background(HezhiColors.JadeWash),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                "水",
                                color = HezhiColors.Jade,
                                fontWeight = FontWeight.SemiBold,
                            )
                        }
                        Spacer(Modifier.width(10.dp))
                        Column {
                            Text(
                                "胖乖生活",
                                style = MaterialTheme.typography.titleMedium,
                                color = HezhiColors.Ink,
                            )
                            Text(
                                "手机号 + 短信验证码登录",
                                style = MaterialTheme.typography.bodySmall,
                                color = HezhiColors.Titanium,
                            )
                        }
                    }
                    Spacer(Modifier.height(12.dp))
                    HezhiTextField(
                        value = phone,
                        onValueChange = { phone = it.filter(Char::isDigit).take(11) },
                        label = "手机号",
                        placeholder = "11 位手机号",
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                    )
                    Spacer(Modifier.height(10.dp))
                    HezhiTextField(
                        value = code,
                        onValueChange = { code = it.filter(Char::isDigit).take(8) },
                        label = "短信验证码",
                        placeholder = "验证码",
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    )
                    Spacer(Modifier.height(10.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        HezhiSecondaryButton(
                            text = if (state.sendingCode) "发送中…" else "发送验证码",
                            onClick = { vm.sendCode(phone) },
                            enabled = !state.sendingCode && !state.loggingIn &&
                                phone.length == 11,
                            modifier = Modifier.weight(1f),
                        )
                        HezhiPrimaryButton(
                            text = if (state.loggingIn) "登录中…" else "登录",
                            onClick = { vm.login(phone, code) },
                            enabled = !state.loggingIn && !state.sendingCode &&
                                phone.isNotBlank() && code.isNotBlank(),
                            modifier = Modifier.weight(1f),
                        )
                    }
                    Spacer(Modifier.height(10.dp))
                    CalloutBox(
                        text = "登录后会保存胖乖生活 token 到本机加密存储；不保存验证码或密码。设备启动可能扣减小票、积分或产生后付，只在你确认后执行。",
                        tone = CalloutTone.Info,
                    )
                }
            }
        } else {
            item {
                GlassCard {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text(
                                "胖乖生活已登录",
                                style = MaterialTheme.typography.titleMedium,
                                color = HezhiColors.Ink,
                            )
                            Text(
                                maskPhone(state.phone),
                                style = MaterialTheme.typography.bodySmall,
                                color = HezhiColors.Titanium,
                            )
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            HezhiSecondaryButton(
                                text = "刷新",
                                onClick = vm::refresh,
                                enabled = !state.refreshing && !state.unlocking,
                            )
                            HezhiSecondaryButton(
                                text = "退出",
                                onClick = vm::logout,
                                enabled = !state.unlocking,
                            )
                        }
                    }
                    Spacer(Modifier.height(12.dp))
                    val balance = state.balance
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        MetricTile(
                            label = "小票余额",
                            value = formatTokenCoin(balance?.tokenCoin),
                            modifier = Modifier.weight(1f),
                        )
                        MetricTile(
                            label = "积分",
                            value = balance?.integral?.takeIf { it.isNotBlank() } ?: "—",
                            modifier = Modifier.weight(1f),
                        )
                        MetricTile(
                            label = "积分抵扣",
                            value = balance?.integralAmount?.takeIf { it.isNotBlank() } ?: "—",
                            modifier = Modifier.weight(1f),
                        )
                    }
                    if (state.refreshing) {
                        Spacer(Modifier.height(8.dp))
                        Text(
                            "正在刷新余额和设备…",
                            style = MaterialTheme.typography.bodySmall,
                            color = HezhiColors.Titanium,
                        )
                    }
                    Spacer(Modifier.height(6.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = "启动时使用积分抵扣（当前${if (state.usePoints) "已开启" else "已关闭"}）",
                            style = MaterialTheme.typography.bodySmall,
                            color = HezhiColors.Titanium,
                            modifier = Modifier.weight(1f),
                        )
                        TextButton(
                            onClick = vm::toggleUsePoints,
                            enabled = !state.unlocking,
                        ) {
                            Text(if (state.usePoints) "关闭" else "开启")
                        }
                    }
                    Spacer(Modifier.height(4.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        HezhiSecondaryButton(
                            text = "我的订单",
                            onClick = {
                                showOrders = true
                                vm.loadServerOrders(force = true)
                            },
                            enabled = !state.unlocking,
                            modifier = Modifier.weight(1f),
                        )
                        HezhiSecondaryButton(
                            text = if (state.rechargingSmallTicket) "读取商户…" else "小票充值",
                            onClick = {
                                vm.rechargeSmallTicket { shopId ->
                                    val opened = QiekjOfficialRecharge.open(context, shopId)
                                    if (!opened) {
                                        Toast.makeText(
                                            context,
                                            "未安装支付宝，无法打开胖乖官方小票充值",
                                            Toast.LENGTH_LONG,
                                        ).show()
                                    } else if (shopId.isBlank()) {
                                        Toast.makeText(
                                            context,
                                            "未读到设备商户号，已打开胖乖官方小程序首页，请自行选择商户",
                                            Toast.LENGTH_LONG,
                                        ).show()
                                    }
                                }
                            },
                            enabled = !state.unlocking && !state.rechargingSmallTicket,
                            modifier = Modifier.weight(1f),
                        )
                    }
                    Spacer(Modifier.height(8.dp))
                    HezhiSecondaryButton(
                        text = "洗衣机（原生扫码 / 套餐 / 支付 / 撤销）",
                        onClick = {
                            context.startActivity(Intent(context, PangguaiLaundryActivity::class.java))
                        },
                        enabled = !state.unlocking,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }
            item {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        "最近饮水设备",
                        style = MaterialTheme.typography.titleMedium,
                        color = HezhiColors.Ink,
                        modifier = Modifier.weight(1f),
                    )
                    Text(
                        "${state.devices.size} 台",
                        style = MaterialTheme.typography.bodySmall,
                        color = HezhiColors.Titanium,
                    )
                }
            }
            if (state.devices.isEmpty()) {
                item {
                    GlassCard {
                        Text(
                            if (state.refreshing) "正在读取设备列表…"
                            else "暂无最近使用的饮水设备。请先在官方「胖乖生活」App 扫码使用一次饮水设备，再回到这里刷新。",
                            style = MaterialTheme.typography.bodyMedium,
                            color = HezhiColors.Titanium,
                        )
                    }
                }
            } else {
                items(state.devices) { device ->
                    GlassCard {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                modifier = Modifier
                                    .size(42.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(HezhiColors.JadeWash),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(
                                    "水",
                                    color = HezhiColors.Jade,
                                    fontWeight = FontWeight.SemiBold,
                                )
                            }
                            Spacer(Modifier.width(10.dp))
                            Column(Modifier.weight(1f)) {
                                Text(
                                    device.goodsName.ifBlank { "未命名设备" },
                                    style = MaterialTheme.typography.titleMedium,
                                    color = HezhiColors.Ink,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Text(
                                    "ID ${device.key.takeLast(12)}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = HezhiColors.Titanium2,
                                    fontFamily = FontFamily.Monospace,
                                )
                            }
                            Spacer(Modifier.width(8.dp))
                            HezhiSecondaryButton(
                                text = if (state.unlocking) "启动中…" else "启动",
                                onClick = { startDevice(device) },
                                enabled = !state.unlocking,
                            )
                        }
                    }
                }
            }
            if (state.unlocking) {
                item {
                    GlassCard {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(22.dp),
                                strokeWidth = 2.dp,
                                color = HezhiColors.Jade,
                            )
                            Spacer(Modifier.width(10.dp))
                            Text(
                                state.unlockStep ?: "正在启动设备…",
                                style = MaterialTheme.typography.bodyMedium,
                                color = HezhiColors.Ink,
                            )
                        }
                        Spacer(Modifier.height(8.dp))
                        HezhiSecondaryButton(
                            text = if (state.stopping) "正在结束…" else "结束用水",
                            onClick = vm::endSession,
                            enabled = !state.stopping,
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                }
            }
            state.lastOrder?.let { order ->
                item {
                    GlassCard {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                "本次订单",
                                style = MaterialTheme.typography.titleMedium,
                                color = HezhiColors.Ink,
                                modifier = Modifier.weight(1f),
                            )
                            TextButton(onClick = vm::clearOrder) { Text("关闭") }
                        }
                        Text(
                            "订单号：${order.orderNo}",
                            style = MaterialTheme.typography.bodySmall,
                            color = HezhiColors.Titanium,
                            fontFamily = FontFamily.Monospace,
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            "原价 ${order.originPrice.ifBlank { "—" }} · 小票 ${order.ticketCost.ifBlank { "—" }} · 积分 ${order.integralCost.ifBlank { "—" }}",
                            style = MaterialTheme.typography.bodyMedium,
                            color = HezhiColors.Ink,
                        )
                        if (order.otherPromotions.isNotEmpty()) {
                            Spacer(Modifier.height(4.dp))
                            Text(
                                order.otherPromotions.joinToString("；"),
                                style = MaterialTheme.typography.bodySmall,
                                color = HezhiColors.Titanium,
                            )
                        }
                    }
                }
            }
            item {
                CalloutBox(
                    text = "启动设备会真实操作胖乖生活账号：可能使用小票、积分或后付，请站在设备旁并确认后操作。当前支持最近使用的饮水设备；洗衣机、淋浴或扫码添加新设备请使用官方 App。",
                    tone = CalloutTone.Warning,
                )
            }
        }
        if (!state.message.isNullOrBlank()) {
            item {
                CalloutBox(state.message!!, tone = CalloutTone.Success)
            }
        }
        if (!state.error.isNullOrBlank()) {
            item {
                CalloutBox(state.error!!, tone = CalloutTone.Error)
            }
        }
    }

    if (showOrders) {
        AlertDialog(
            onDismissRequest = { showOrders = false },
            title = { Text("我的订单") },
            text = {
                Column(
                    modifier = Modifier
                        .heightIn(max = 420.dp)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Text(
                        "胖乖生活账号下的服务端账单。点一条读取详情。",
                        style = MaterialTheme.typography.bodySmall,
                        color = HezhiColors.Titanium,
                    )
                    if (state.loadingServerOrders && state.serverOrders.isEmpty()) {
                        Text("正在读取账单…", color = HezhiColors.Titanium)
                    } else if (state.serverOrders.isEmpty()) {
                        Text("暂无账单", color = HezhiColors.Titanium)
                    } else {
                        state.serverOrders.forEach { order ->
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                TextButton(
                                    onClick = { vm.openServerOrder(order) },
                                    modifier = Modifier.weight(1f),
                                ) {
                                    Column(Modifier.fillMaxWidth()) {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Text(
                                                order.machineName.ifBlank { "胖乖生活订单" },
                                                style = MaterialTheme.typography.bodyMedium,
                                                color = HezhiColors.Ink,
                                                modifier = Modifier.weight(1f),
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                            )
                                            Text(
                                                "¥${order.payPrice.ifBlank { order.markPrice.ifBlank { "—" } }}",
                                                style = MaterialTheme.typography.bodyMedium,
                                                color = HezhiColors.Ink,
                                            )
                                        }
                                        Text(
                                            "${order.createTime.ifBlank { "时间未知" }} · ${pangguaiOrderStatus(order.orderStatus)}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = HezhiColors.Titanium,
                                        )
                                    }
                                }
                                if (order.orderStatus == 0) {
                                    TextButton(onClick = { cancelOrderTarget = order }) {
                                        Text("撤销")
                                    }
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showOrders = false }) { Text("关闭") }
            },
        )
    }

    cancelOrderTarget?.let { order ->
        AlertDialog(
            onDismissRequest = { cancelOrderTarget = null },
            title = { Text("撤销订单？") },
            text = {
                Text(
                    "将撤销未支付订单「${order.machineName.ifBlank { order.orderNo }}」。撤销后需要重新下单。",
                    style = MaterialTheme.typography.bodyMedium,
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        vm.cancelServerOrder(order)
                        cancelOrderTarget = null
                    },
                ) { Text("撤销") }
            },
            dismissButton = {
                TextButton(onClick = { cancelOrderTarget = null }) { Text("取消") }
            },
        )
    }

    state.serverOrderDetail?.let { detail ->
        AlertDialog(
            onDismissRequest = vm::dismissServerOrderDetail,
            title = { Text("订单详情") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text("订单号：${detail.orderNo}", style = MaterialTheme.typography.bodySmall)
                    Text("订单 ID：${detail.orderId}", style = MaterialTheme.typography.bodySmall)
                    Text("原价：${detail.originPrice.ifBlank { "—" }}", style = MaterialTheme.typography.bodySmall)
                    Text("小票抵扣：${detail.ticketCost.ifBlank { "—" }}", style = MaterialTheme.typography.bodySmall)
                    Text("积分抵扣：${detail.integralCost.ifBlank { "—" }}", style = MaterialTheme.typography.bodySmall)
                    if (detail.realPrice.isNotBlank()) {
                        Text("现金实付：${detail.realPrice}", style = MaterialTheme.typography.bodySmall)
                    }
                    if (detail.payTypeName.isNotBlank()) {
                        Text("支付方式：${detail.payTypeName}", style = MaterialTheme.typography.bodySmall)
                    }
                    if (detail.tokenCoinDiscount.isNotBlank()) {
                        Text("小票余额支付：${detail.tokenCoinDiscount}", style = MaterialTheme.typography.bodySmall)
                    }
                    if (detail.otherPromotions.isNotEmpty()) {
                        Text(
                            detail.otherPromotions.joinToString("；"),
                            style = MaterialTheme.typography.bodySmall,
                            color = HezhiColors.Titanium,
                        )
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = vm::dismissServerOrderDetail) { Text("关闭") }
            },
        )
    }

    state.confirmDevice?.let { device ->
        AlertDialog(
            onDismissRequest = vm::dismissConfirm,
            title = { Text("启动设备？") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        "将启动「${device.goodsName.ifBlank { "该设备" }}」，并按照胖乖生活当前套餐开始计费。",
                        style = MaterialTheme.typography.bodyMedium,
                    )
                    Text(
                        "启动会扣减小票/积分或产生后付订单；本应用不会自动替你在官方 App 中确认付款。请确认你已在设备旁。",
                        style = MaterialTheme.typography.bodySmall,
                        color = HezhiColors.Titanium,
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = vm::confirmUnlock) { Text("确认启动") }
            },
            dismissButton = {
                TextButton(onClick = vm::dismissConfirm) { Text("取消") }
            },
        )
    }
}

@Composable
private fun YunSportPanel(vm: YunSportViewModel, modifier: Modifier = Modifier) {
    val state by vm.state.collectAsState()
    var user by rememberSaveable { mutableStateOf(state.userName) }
    var password by remember { mutableStateOf("") }
    val navBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()

    LaunchedEffect(state.userName) {
        if (state.userName.isNotBlank()) user = state.userName
    }
    LaunchedEffect(state.loggedIn) {
        if (state.loggedIn) password = ""
    }

    LazyColumn(
        modifier = modifier.fillMaxWidth(),
        contentPadding = PaddingValues(
            start = HezhiPageTokens.ContentPadding,
            end = HezhiPageTokens.ContentPadding,
            top = 4.dp,
            bottom = navBottom + 110.dp,
        ),
        verticalArrangement = Arrangement.spacedBy(HezhiPageTokens.ItemSpacing),
    ) {
        if (!state.loggedIn) {
            item {
                GlassCard {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(44.dp)
                                .clip(CircleShape)
                                .background(HezhiColors.JadeWash),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                "跑",
                                color = HezhiColors.Jade,
                                fontWeight = FontWeight.SemiBold,
                            )
                        }
                        Spacer(Modifier.width(10.dp))
                        Column {
                            Text(
                                "云运动（只读）",
                                style = MaterialTheme.typography.titleMedium,
                                color = HezhiColors.Ink,
                            )
                            Text(
                                "合肥职业技术学院 · 学号登录",
                                style = MaterialTheme.typography.bodySmall,
                                color = HezhiColors.Titanium,
                            )
                        }
                    }
                    Spacer(Modifier.height(12.dp))
                    HezhiTextField(
                        value = user,
                        onValueChange = { user = it.trim() },
                        label = "学号",
                        placeholder = "云运动登录学号",
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Ascii),
                    )
                    Spacer(Modifier.height(10.dp))
                    HezhiTextField(
                        value = password,
                        onValueChange = { password = it },
                        label = "密码",
                        placeholder = "云运动登录密码",
                        visualTransformation = PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                    )
                    Spacer(Modifier.height(10.dp))
                    HezhiPrimaryButton(
                        text = if (state.busy) "正在登录…" else "登录并读取",
                        onClick = { vm.login(user, password) },
                        enabled = !state.busy && user.isNotBlank() && password.isNotBlank(),
                        modifier = Modifier.fillMaxWidth(),
                    )
                    Spacer(Modifier.height(10.dp))
                    CalloutBox(
                        text = "只调用查询接口：当前目标、合格次数、学期记录、个人汇总和成绩。不会开始、上传或结束跑步。密码仅用于本次登录，不保存；保存的是 token 和学号。",
                        tone = CalloutTone.Info,
                    )
                }
            }
        } else {
            item {
                GlassCard {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text(
                                "云运动 · ${state.userName}",
                                style = MaterialTheme.typography.titleMedium,
                                color = HezhiColors.Ink,
                            )
                            Text(
                                "只读查询 · 合肥职业技术学院",
                                style = MaterialTheme.typography.bodySmall,
                                color = HezhiColors.Titanium,
                            )
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            HezhiSecondaryButton(
                                text = "刷新",
                                onClick = vm::refresh,
                                enabled = !state.busy,
                            )
                            HezhiSecondaryButton(
                                text = "退出",
                                onClick = vm::logout,
                                enabled = !state.busy,
                            )
                        }
                    }
                    if (state.busy) {
                        Spacer(Modifier.height(10.dp))
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(20.dp),
                                strokeWidth = 2.dp,
                                color = HezhiColors.Jade,
                            )
                            Spacer(Modifier.width(10.dp))
                            Text(
                                state.loadingLabel ?: "正在读取…",
                                style = MaterialTheme.typography.bodySmall,
                                color = HezhiColors.Titanium,
                            )
                        }
                    }
                }
            }
            item { TargetCard(state) }
            item { TermCard(state, vm) }
            item { RankCard(state) }
            if (state.summaryRows.isNotEmpty()) {
                item {
                    RowsCard(
                        title = "个人汇总",
                        rows = state.summaryRows,
                        initialVisible = 15,
                    )
                }
            }
            item {
                RowsCard(
                    title = "成绩",
                    rows = state.scoreRows,
                    initialVisible = 20,
                    emptyText = "本次没有读取到成绩字段（可能接口返回结构变化或该学年暂无成绩）",
                )
            }
            item {
                CalloutBox(
                    text = "以上数据来自云运动学校服务端的查询接口（schoolId 122）；成绩与汇总字段按接口返回原样展示。当前应用不会提交任何跑步记录。",
                    tone = CalloutTone.Info,
                )
            }
        }
        if (!state.message.isNullOrBlank()) {
            item { CalloutBox(state.message!!, tone = CalloutTone.Success) }
        }
        if (!state.error.isNullOrBlank()) {
            item { CalloutBox(state.error!!, tone = CalloutTone.Error) }
        }
    }
}

@Composable
private fun TargetCard(state: YunSportUiState) {
    val home = state.home
    GlassCard {
        Text(
            "目标与进度",
            style = MaterialTheme.typography.titleMedium,
            color = HezhiColors.Ink,
        )
        Spacer(Modifier.height(10.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            MetricTile(
                label = "目标次数",
                value = home?.targetCount?.toString() ?: "—",
                modifier = Modifier.weight(1f),
            )
            MetricTile(
                label = "合格次数",
                value = home?.qualifiedCount?.toString() ?: "—",
                modifier = Modifier.weight(1f),
            )
            MetricTile(
                label = "今日里程",
                value = home?.todayDistance?.let { formatDouble(it) } ?: "—",
                modifier = Modifier.weight(1f),
            )
        }
        home?.taskName?.let { name ->
            Spacer(Modifier.height(10.dp))
            Text(
                "当前任务：$name",
                style = MaterialTheme.typography.bodyMedium,
                color = HezhiColors.Ink,
            )
        }
        val rules = buildList {
            home?.minMileage?.let { add("单次 ${formatDouble(it)}–${home.maxMileage?.let { max -> formatDouble(max) } ?: "?"} km") }
            home?.week?.let { add("${it}") }
            home?.dayStart?.let { start -> add("时段 ${start}–${home?.dayEnd ?: "?"}") }
            home?.minDislikes?.let { add("最少打卡点 $it") }
            if (home?.isMorning == true) add("晨跑时段")
        }
        if (rules.isNotEmpty()) {
            Spacer(Modifier.height(4.dp))
            Text(
                rules.joinToString(" · "),
                style = MaterialTheme.typography.bodySmall,
                color = HezhiColors.Titanium,
            )
        }
        if (home == null && !state.busy) {
            Spacer(Modifier.height(4.dp))
            Text(
                "没有读取到目标数据；可退出后重新登录或稍后刷新。",
                style = MaterialTheme.typography.bodySmall,
                color = HezhiColors.Titanium2,
            )
        }
    }
}

@Composable
private fun TermCard(state: YunSportUiState, vm: YunSportViewModel) {
    GlassCard {
        Text(
            "学期跑步记录",
            style = MaterialTheme.typography.titleMedium,
            color = HezhiColors.Ink,
        )
        if (state.terms.isEmpty()) {
            Spacer(Modifier.height(6.dp))
            Text(
                "暂无学期列表。",
                style = MaterialTheme.typography.bodySmall,
                color = HezhiColors.Titanium,
            )
        } else {
            Spacer(Modifier.height(8.dp))
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                state.terms.forEach { term ->
                    TagChip(
                        text = term.label,
                        selected = term.tableName == state.selectedTerm?.tableName,
                        onClick = { vm.selectTerm(term) },
                    )
                }
            }
            val summary = state.termSummary
            if (summary == null) {
                Spacer(Modifier.height(8.dp))
                Text(
                    if (state.busy) "正在读取该学期记录…" else "选择或登录后读取记录。",
                    style = MaterialTheme.typography.bodySmall,
                    color = HezhiColors.Titanium,
                )
            } else {
                Spacer(Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    MetricTile(
                        label = "跑步次数",
                        value = summary.sumNumber?.toString() ?: "—",
                        modifier = Modifier.weight(1f),
                    )
                    MetricTile(
                        label = "累计里程",
                        value = summary.sumKm?.let { formatDouble(it) } ?: "—",
                        modifier = Modifier.weight(1f),
                    )
                    MetricTile(
                        label = "晨跑次数",
                        value = summary.morningNum?.toString() ?: "—",
                        modifier = Modifier.weight(1f),
                    )
                }
                if (summary.records.isEmpty()) {
                    Spacer(Modifier.height(10.dp))
                    Text(
                        "该学期暂无跑步记录。",
                        style = MaterialTheme.typography.bodySmall,
                        color = HezhiColors.Titanium,
                    )
                } else {
                    Spacer(Modifier.height(12.dp))
                    summary.records.forEachIndexed { index, record ->
                        if (index > 0) {
                            Spacer(Modifier.height(8.dp))
                        }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Column(Modifier.weight(1f)) {
                                Text(
                                    record.endTime.ifBlank { record.startTime ?: "未知时间" },
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = HezhiColors.Ink,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Text(
                                    buildString {
                                        if (!record.taskName.isNullOrBlank()) append(record.taskName)
                                        record.mileage?.let {
                                            if (isNotEmpty()) append(" · ")
                                            append(formatDouble(it)).append(" km")
                                        }
                                        record.pace?.let {
                                            if (isNotEmpty()) append(" · ")
                                            append("配速 ").append(formatDouble(it))
                                        }
                                    }.ifBlank { "跑步记录" },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = HezhiColors.Titanium,
                                )
                            }
                            Text(
                                when (record.qualified) {
                                    true -> "合格"
                                    false -> "不合格"
                                    null -> "—"
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = when (record.qualified) {
                                    true -> HezhiColors.Jade
                                    false -> HezhiColors.Ember
                                    null -> HezhiColors.Titanium2
                                },
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun RankCard(state: YunSportUiState) {
    var selectedRank by rememberSaveable { mutableStateOf("school") }
    val board: YunSportRankBoard? = if (selectedRank == "school") state.schoolRank else state.classRank
    GlassCard {
        Text(
            "排行榜",
            style = MaterialTheme.typography.titleMedium,
            color = HezhiColors.Ink,
        )
        Spacer(Modifier.height(8.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            TagChip(
                text = "学校排行榜",
                selected = selectedRank == "school",
                onClick = { selectedRank = "school" },
            )
            TagChip(
                text = "班级排行榜",
                selected = selectedRank == "class",
                onClick = { selectedRank = "class" },
            )
        }
        Spacer(Modifier.height(10.dp))
        if (board == null) {
            Text(
                "暂未读取到排行榜数据。排行榜接口可能未向当前账号开放。",
                style = MaterialTheme.typography.bodySmall,
                color = HezhiColors.Titanium,
            )
        } else if (board.entries.isEmpty() && board.rawRows.isEmpty()) {
            Text(
                "接口未返回排行榜条目。",
                style = MaterialTheme.typography.bodySmall,
                color = HezhiColors.Titanium,
            )
        } else if (board.entries.isNotEmpty()) {
            board.entries.take(20).forEachIndexed { index, entry ->
                if (index > 0) Spacer(Modifier.height(6.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = (entry.rank ?: (index + 1)).toString(),
                        style = MaterialTheme.typography.labelMedium,
                        color = HezhiColors.Titanium,
                        modifier = Modifier.width(28.dp),
                    )
                    Column(Modifier.weight(1f)) {
                        Text(
                            text = entry.name,
                            style = MaterialTheme.typography.bodyMedium,
                            color = HezhiColors.Ink,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        entry.detail?.let {
                            Text(
                                text = it,
                                style = MaterialTheme.typography.bodySmall,
                                color = HezhiColors.Titanium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                    Text(
                        text = entry.value,
                        style = MaterialTheme.typography.bodySmall,
                        color = HezhiColors.Titanium,
                        modifier = Modifier.padding(start = 8.dp),
                    )
                }
            }
        } else {
            board.rawRows.take(15).forEach { row ->
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        row.label,
                        style = MaterialTheme.typography.bodySmall,
                        color = HezhiColors.Titanium,
                        modifier = Modifier.weight(1f),
                    )
                    Text(
                        row.value,
                        style = MaterialTheme.typography.bodySmall,
                        color = HezhiColors.Ink,
                        modifier = Modifier.padding(start = 8.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun RowsCard(
    title: String,
    rows: List<com.hezhi.assistant.life.yunsport.YunSportRow>,
    initialVisible: Int,
    emptyText: String = "暂无数据",
) {
    var expanded by rememberSaveable(title) { mutableStateOf(false) }
    GlassCard {
        Text(
            title,
            style = MaterialTheme.typography.titleMedium,
            color = HezhiColors.Ink,
        )
        if (rows.isEmpty()) {
            Spacer(Modifier.height(6.dp))
            Text(
                emptyText,
                style = MaterialTheme.typography.bodySmall,
                color = HezhiColors.Titanium,
            )
            return@GlassCard
        }
        Spacer(Modifier.height(8.dp))
        val visible = if (expanded) rows else rows.take(initialVisible)
        visible.forEachIndexed { index, row ->
            if (index > 0) Spacer(Modifier.height(6.dp))
            Row(verticalAlignment = Alignment.Top) {
                Text(
                    row.label,
                    style = MaterialTheme.typography.bodySmall,
                    color = HezhiColors.Titanium,
                    modifier = Modifier.weight(0.45f),
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    row.value,
                    style = MaterialTheme.typography.bodySmall,
                    color = HezhiColors.Ink,
                    modifier = Modifier.weight(0.55f),
                )
            }
        }
        if (rows.size > initialVisible) {
            Spacer(Modifier.height(4.dp))
            TextButton(
                onClick = { expanded = !expanded },
                modifier = Modifier.align(Alignment.End),
            ) {
                Text(if (expanded) "收起" else "展开全部 ${rows.size} 项")
            }
        }
    }
}

@Composable
private fun MetricTile(
    label: String,
    value: String,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(HezhiColors.Tile.copy(alpha = 0.6f))
            .padding(horizontal = 10.dp, vertical = 9.dp),
    ) {
        Text(
            label,
            style = MaterialTheme.typography.labelSmall,
            color = HezhiColors.Titanium,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        Spacer(Modifier.height(3.dp))
        Text(
            value,
            style = MaterialTheme.typography.titleMedium,
            color = HezhiColors.Ink,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            fontSize = 16.sp,
        )
    }
}

private fun maskPhone(phone: String): String {
    if (phone.length != 11) return phone
    return phone.replaceRange(3, 7, "****")
}

private fun formatDouble(value: Double): String {
    return if (value == value.toLong().toDouble()) value.toLong().toString()
    else String.format(Locale.US, "%.2f", value)
}

private fun formatTokenCoin(raw: String?): String {
    val value = raw?.toDoubleOrNull() ?: return raw?.takeIf { it.isNotBlank() } ?: "—"
    return String.format(Locale.US, "%.2f", value / 100.0)
}
