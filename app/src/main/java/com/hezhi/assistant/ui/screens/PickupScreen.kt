package com.hezhi.assistant.ui.screens

import androidx.compose.animation.core.LinearOutSlowInEasing
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.QrCode2
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.hezhi.assistant.ui.TagChip
import com.hezhi.assistant.ui.theme.LocalLowDeviceMode
import com.fengkao.timetable.data.pickup.model.Platform
import com.fengkao.timetable.ui.pickup.BarcodeImage
import com.fengkao.timetable.ui.pickup.ExpressScreen
import com.fengkao.timetable.ui.pickup.ID_CODE_PLATFORMS
import com.fengkao.timetable.ui.pickup.IdCodeUiState
import com.fengkao.timetable.ui.pickup.IdCodeViewModel
import com.fengkao.timetable.ui.pickup.PickupIdCode
import com.fengkao.timetable.ui.theme.PickupCenterTheme
import com.hezhi.assistant.ui.PickupCenterActivity
import com.hezhi.assistant.ui.PickupCenterScreen
import com.hezhi.assistant.ui.RevealLayer
import com.hezhi.assistant.ui.RevealPlacement
import com.hezhi.assistant.ui.ScreenHeader
import com.hezhi.assistant.ui.rememberOriginHandle
import com.hezhi.assistant.ui.trackOrigin
import com.hezhi.assistant.ui.theme.HezhiColors
import com.hezhi.assistant.ui.theme.HezhiPageTokens
import kotlinx.coroutines.launch
import kotlin.math.abs

/**
 * 「取件」主页。
 *
 * 页面结构：固定标题区（右上角身份码/快递账号设置）→ 快递 / 身份码 两个
 * 可左右切换的页签。身份码页与快递平台中心的身份码页共用同一个 ViewModel，
 * 默认选中拼多多，平台切换状态与身份码页保持同步。
 */
@Composable
fun PickupScreen(
    active: Boolean = true,
    onOverlayVisibilityChange: (Boolean) -> Unit = {},
) {
    val context = LocalContext.current
    val idCodeVm: IdCodeViewModel = remember { PickupIdCode.get(context) }
    val idState by idCodeVm.state.collectAsState()
    val identityButtonOrigin = rememberOriginHandle()
    val identityCardOrigin = rememberOriginHandle()
    var centerTab by remember { mutableStateOf<Int?>(null) }
    var centerOrigin by remember { mutableStateOf(Offset.Zero) }
    var centerClosing by remember { mutableStateOf(false) }

    fun openCenter(tab: Int, origin: Offset) {
        centerTab = tab
        centerOrigin = origin
        centerClosing = false
    }

    fun closeCenter() {
        if (centerTab != null) centerClosing = true
    }

    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner, active) {
        if (!active) {
            onDispose { }
        } else {
            val observer = LifecycleEventObserver { _, event ->
                if (event == Lifecycle.Event.ON_RESUME) idCodeVm.refreshAll()
            }
            lifecycleOwner.lifecycle.addObserver(observer)
            idCodeVm.refreshAll()
            onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
        }
    }

    LaunchedEffect(centerTab != null) { onOverlayVisibilityChange(centerTab != null) }
    DisposableEffect(Unit) {
        onDispose { onOverlayVisibilityChange(false) }
    }

    val pagerState = rememberPagerState(initialPage = 0, pageCount = { 2 })
    val scope = rememberCoroutineScope()
    val reduceMotion = LocalLowDeviceMode.current || !android.animation.ValueAnimator.areAnimatorsEnabled()
    val pagePosition = (pagerState.currentPage + pagerState.currentPageOffsetFraction).coerceIn(0f, 1f)
    val pageSpec = if (reduceMotion) snap() else tween<Float>(300, easing = LinearOutSlowInEasing)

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
                    title = "取件码",
                    subtitle = "五平台包裹与取件码聚合",
                    actions = {
                        IdentitySettingsAction(
                            onClick = {
                                openCenter(
                                    PickupCenterActivity.TAB_IDENTITY,
                                    identityButtonOrigin.center(),
                                )
                            },
                            modifier = Modifier.trackOrigin(identityButtonOrigin),
                        )
                    },
                )
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("快递", "身份码").forEachIndexed { index, label ->
                        TagChip(
                            text = label,
                            selected = pagerState.currentPage == index,
                            selection = (1f - abs(pagePosition - index)).coerceIn(0f, 1f),
                            onClick = {
                                scope.launch {
                                    pagerState.animateScrollToPage(
                                        page = index,
                                        animationSpec = pageSpec,
                                    )
                                }
                            },
                        )
                    }
                }
                Spacer(Modifier.height(4.dp))
            }

            HorizontalPager(
                state = pagerState,
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                userScrollEnabled = !reduceMotion,
                beyondViewportPageCount = 1,
                key = { it },
            ) { index ->
                when (index) {
                    0 -> PickupCenterTheme {
                        ExpressScreen(
                            embedded = true,
                            onOpenAccounts = {
                                openCenter(
                                    PickupCenterActivity.TAB_ACCOUNTS,
                                    identityButtonOrigin.center(),
                                )
                            },
                        )
                    }
                    else -> Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .verticalScroll(rememberScrollState())
                            .padding(horizontal = HezhiPageTokens.ContentPadding)
                            .padding(bottom = 116.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Spacer(Modifier.height(6.dp))
                        IdentityBarcodeCard(
                            state = idState,
                            onSelect = idCodeVm::select,
                            onOpen = {
                                openCenter(
                                    PickupCenterActivity.TAB_IDENTITY,
                                    identityCardOrigin.center(),
                                )
                            },
                            modifier = Modifier.trackOrigin(identityCardOrigin),
                        )
                        Spacer(Modifier.height(12.dp))
                    }
                }
            }
        }

        centerTab?.let { tab ->
            RevealLayer(
                origin = centerOrigin,
                closing = centerClosing,
                placement = RevealPlacement.Full,
                isTop = true,
                onDismiss = { closeCenter() },
                onClosed = {
                    centerTab = null
                    centerClosing = false
                },
            ) {
                PickupCenterTheme {
                    PickupCenterScreen(
                        initialTab = tab,
                        onClose = { closeCenter() },
                    )
                }
            }
        }
    }
}

@Composable
private fun IdentitySettingsAction(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        onClick = onClick,
        modifier = modifier,
        shape = RoundedCornerShape(50),
        color = HezhiPageTokens.CardBackground,
        contentColor = HezhiPageTokens.PrimaryButton,
        border = BorderStroke(1.dp, HezhiPageTokens.Border),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                imageVector = Icons.Rounded.QrCode2,
                contentDescription = null,
                modifier = Modifier.size(16.dp),
            )
            Spacer(Modifier.width(4.dp))
            Text(
                text = "身份码/快递账号设置",
                fontSize = 10.sp,
                lineHeight = 12.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 2,
                textAlign = TextAlign.Center,
            )
        }
    }
}

@Composable
private fun IdentityBarcodeCard(
    state: IdCodeUiState,
    onSelect: (Platform) -> Unit,
    onOpen: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val selected = state.selected
    val code = state.codes[selected]
    Surface(
        onClick = onOpen,
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(22.dp),
        color = HezhiColors.Paper,
        border = BorderStroke(1.dp, HezhiPageTokens.Border),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                ID_CODE_PLATFORMS.forEach { platform ->
                    val isSelected = platform == selected
                    Surface(
                        onClick = { onSelect(platform) },
                        shape = RoundedCornerShape(50),
                        color = if (isSelected) HezhiPageTokens.PrimaryButton else HezhiColors.Tile,
                        contentColor = if (isSelected) Color.White else HezhiColors.Titanium,
                    ) {
                        Text(
                            text = identitySwitchLabel(platform),
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp),
                            fontSize = 12.sp,
                            fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium,
                        )
                    }
                }
            }
            Spacer(Modifier.height(6.dp))
            Text(
                text = identityTitle(selected),
                style = MaterialTheme.typography.titleSmall,
                color = HezhiColors.Ink,
                fontWeight = FontWeight.SemiBold,
                textAlign = TextAlign.Center,
            )
            Spacer(Modifier.height(4.dp))
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(104.dp),
                contentAlignment = Alignment.Center,
            ) {
                if (code != null) {
                    BarcodeImage(
                        content = code.content,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(104.dp),
                        contentDescription = "${identityTitle(selected)}条形码",
                    )
                } else if (state.loading) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(24.dp),
                        strokeWidth = 2.dp,
                    )
                } else {
                    Text(
                        text = "暂无身份码，点右上角设置登录或刷新",
                        color = HezhiColors.Titanium,
                        fontSize = 13.sp,
                        textAlign = TextAlign.Center,
                    )
                }
            }
            Spacer(Modifier.height(2.dp))
            Text(
                text = if (code != null) {
                    "点击卡片查看完整身份码"
                } else {
                    "身份码 / 快递账号在这里设置"
                },
                color = HezhiColors.Titanium2,
                fontSize = 11.sp,
                textAlign = TextAlign.Center,
            )
        }
    }
}

private fun identityTitle(platform: Platform): String = when (platform) {
    Platform.TAOBAO -> "菜鸟 / 驿站身份码"
    Platform.PDD -> "拼多多身份码"
    else -> "${platform.label}身份码"
}

private fun identitySwitchLabel(platform: Platform): String = when (platform) {
    Platform.TAOBAO -> "菜鸟 / 驿站"
    else -> platform.label
}
