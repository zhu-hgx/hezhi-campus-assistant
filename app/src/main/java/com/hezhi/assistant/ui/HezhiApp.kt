package com.hezhi.assistant.ui

import android.animation.ValueAnimator
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.compose.animation.core.LinearOutSlowInEasing
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.LocalOverscrollConfiguration
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PagerDefaults
import androidx.compose.foundation.pager.PagerState
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoStories
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Inventory2
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Spa
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.hezhi.assistant.MainViewModel
import com.hezhi.assistant.OfficialLinks
import com.hezhi.assistant.life.pangguai.PangguaiLaundryActivity
import com.hezhi.assistant.ui.screens.LifeScreen
import com.hezhi.assistant.ui.screens.LearningScreen
import com.hezhi.assistant.ui.screens.PickupScreen
import com.hezhi.assistant.ui.PickupCenterActivity
import com.hezhi.assistant.ui.screens.TimetableScreen
import com.hezhi.assistant.ui.liquidglass.LiquidGlassFloatingTabBar
import com.hezhi.assistant.ui.liquidglass.LiquidGlassTabItem
import com.hezhi.assistant.ui.theme.AirBackground
import androidx.compose.runtime.CompositionLocalProvider
import com.hezhi.assistant.ui.theme.HezhiColors
import com.hezhi.assistant.ui.MeScreen
import com.hezhi.assistant.ui.theme.LocalLowDeviceMode
import com.hezhi.assistant.ui.theme.HezhiPageTokens
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.roundToInt

private data class NavItem(
    val label: String,
    val icon: ImageVector,
)

private val navItems = listOf(
    NavItem("课程表", Icons.Rounded.CalendarMonth),
    NavItem("学习", Icons.Rounded.AutoStories),
    NavItem("取件", Icons.Rounded.Inventory2),
    NavItem("生活", Icons.Rounded.Spa),
    NavItem("我的", Icons.Rounded.Person),
)

private val liquidGlassTabs = navItems.map { LiquidGlassTabItem(it.label, it.icon) }

/** 通知点击等外部入口请求切换的底部 Tab；id 用于让重复点击同一 Tab 也能重新触发。 */
data class TabRequest(val tab: Int, val id: Long)

/** 通知/桌面快捷方式/快捷操作中心请求的外部动作。 */
data class QuickActionRequest(val action: String, val id: Long)

/** Page settle used by both finger release and bottom-tab taps. */
private val PageSettleSpec = tween<Float>(durationMillis = 300, easing = LinearOutSlowInEasing)

private class JobSlot {
    var job: Job? = null
}

private sealed interface SettingsOverlay {
    data object Menu : SettingsOverlay
    data object QuickActions : SettingsOverlay
    data object Settings : SettingsOverlay
    data object Widgets : SettingsOverlay
    data object Legal : SettingsOverlay
    data object About : SettingsOverlay
}

private data class SettingsOverlayEntry(
    val id: Int,
    val page: SettingsOverlay,
    val origin: Offset,
)

/**
 * Consumes the horizontal delta the pager could not scroll when the user pulls past
 * the first or last page. The pager's default overscroll effect only receives what is
 * left after parent nested-scroll consumption, so this becomes a hard edge with no
 * stretch/bounce. Vertical leftovers (`available.y`) are passed through untouched so
 * the pages' own lists keep scrolling normally.
 */
private class HardEdgeNestedScrollConnection(
    private val pagerState: PagerState,
    private val pageCount: Int,
) : NestedScrollConnection {
    override fun onPostScroll(
        consumed: Offset,
        available: Offset,
        source: NestedScrollSource,
    ): Offset {
        if (available.x == 0f) return Offset.Zero
        val atStart = pagerState.currentPage == 0 && pagerState.currentPageOffsetFraction == 0f
        val atEnd = pagerState.currentPage == pageCount - 1 && pagerState.currentPageOffsetFraction == 0f
        return if (atStart || atEnd) Offset(available.x, 0f) else Offset.Zero
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun HezhiApp(
    viewModel: MainViewModel,
    tabRequest: TabRequest? = null,
    quickActionRequest: QuickActionRequest? = null,
) {
    val legalAccepted by viewModel.legalAccepted.collectAsState()
    if (!legalAccepted) {
        LegalAgreementScreen(onAgree = viewModel::acceptLegalAgreement)
        return
    }
    val guideDone by viewModel.guideDone.collectAsState()
    if (!guideDone) {
        OnboardingScreen(viewModel)
        return
    }
    val updateInfo by viewModel.updateInfo.collectAsState()
    LaunchedEffect(viewModel) {
        viewModel.maybeAutoCheckForUpdates()
    }
    val pageCount = navItems.size
    val pagerState = rememberPagerState(
        initialPage = (tabRequest?.tab ?: 0).coerceIn(0, pageCount - 1),
        pageCount = { pageCount },
    )
    val scope = rememberCoroutineScope()
    val settleJob = remember { JobSlot() }
    val edgeConnection = remember(pagerState, pageCount) {
        HardEdgeNestedScrollConnection(pagerState, pageCount)
    }
    // PagerState is the single source of truth. currentIndex is derived from it for
    // navigation semantics and for the selected page's business UI.
    val currentIndex by remember(pagerState) {
        derivedStateOf { pagerState.currentPage.coerceIn(0, pageCount - 1) }
    }
    val currentPosition = (pagerState.currentPage + pagerState.currentPageOffsetFraction)
        .coerceIn(0f, (pageCount - 1).toFloat())
    // A tab tap/drag already moved the bar's lens to the target. While the pager
    // catches up, keep that target authoritative instead of letting intermediate
    // pager frames pull the lens back to the old page and replay the slide.
    var tabSwitchTarget by remember { mutableStateOf<Int?>(null) }
    var tabSwitchGeneration by remember { mutableIntStateOf(0) }
    var campusCardRequestId by remember { mutableLongStateOf(0L) }
    val barSelected = tabSwitchTarget ?: currentIndex
    val barSelectedPosition = tabSwitchTarget?.toFloat() ?: currentPosition
    val lowDevice by viewModel.lowDeviceMode.collectAsState()
    val reduceMotion = lowDevice || !ValueAnimator.areAnimatorsEnabled()
    val settleSpec = if (reduceMotion) snap() else PageSettleSpec
    val openTab: (Int) -> Unit = { target ->
        val page = target.coerceIn(0, pageCount - 1)
        settleJob.job?.cancel()
        if (page != pagerState.currentPage || pagerState.currentPageOffsetFraction != 0f) {
            val generation = tabSwitchGeneration + 1
            tabSwitchGeneration = generation
            tabSwitchTarget = page
            settleJob.job = scope.launch {
                try {
                    pagerState.animateScrollToPage(page = page, animationSpec = settleSpec)
                } finally {
                    if (tabSwitchGeneration == generation) tabSwitchTarget = null
                }
            }
        } else {
            tabSwitchTarget = null
        }
    }
    LaunchedEffect(tabRequest?.id) {
        tabRequest?.let { openTab(it.tab) }
    }
    val launchContext = LocalContext.current
    val handleQuickAction: (String) -> Unit = { action ->
        when (action) {
            "campus_card" -> {
                campusCardRequestId = System.nanoTime()
                openTab(3)
            }
            "laundry" -> {
                openTab(3)
                runCatching {
                    launchContext.startActivity(
                        Intent(launchContext, PangguaiLaundryActivity::class.java)
                            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP),
                    )
                }
            }
            "identity_code" -> {
                openTab(2)
                runCatching {
                    launchContext.startActivity(
                        PickupCenterActivity.intent(launchContext, PickupCenterActivity.TAB_IDENTITY)
                            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP),
                    )
                }
            }
            "pickup" -> openTab(2)
            "learning" -> openTab(1)
            else -> openTab(0)
        }
    }
    LaunchedEffect(quickActionRequest?.id) {
        quickActionRequest?.let { handleQuickAction(it.action) }
    }
    val message by viewModel.message.collectAsState()
    var timetableOverlayVisible by remember { mutableStateOf(false) }
    var pickupOverlayVisible by remember { mutableStateOf(false) }
    var lifeOverlayVisible by remember { mutableStateOf(false) }
    val settingsOverlayStack = remember { mutableStateListOf<SettingsOverlayEntry>() }
    val settingsClosing = remember { mutableStateListOf<Int>() }
    var nextSettingsOverlayId by remember { mutableIntStateOf(1) }
    fun pushSettingsOverlay(page: SettingsOverlay, origin: Offset) {
        settingsOverlayStack.add(SettingsOverlayEntry(nextSettingsOverlayId, page, origin))
        nextSettingsOverlayId += 1
    }
    fun closeTopSettingsOverlay() {
        settingsOverlayStack.lastOrNull()?.let { entry ->
            if (entry.id !in settingsClosing) settingsClosing.add(entry.id)
        }
    }
    fun removeSettingsOverlay(id: Int) {
        settingsOverlayStack.removeAll { it.id == id }
        settingsClosing.remove(id)
    }
    // Low-device mode and the system "remove animations" setting both drop the glass bar
    // and the page-slide animation. The four pages stay composed either way.

    CompositionLocalProvider(
        LocalLowDeviceMode provides lowDevice,
        LocalOverscrollConfiguration provides null,
    ) {
    Box(modifier = Modifier.fillMaxSize()) {
        AirBackground(Modifier.fillMaxSize())
        HorizontalPager(
            state = pagerState,
            modifier = Modifier
                .fillMaxSize()
                .clipToBounds()
                .nestedScroll(edgeConnection),
            // There are only four root pages. Keeping all of them beyond the viewport
            // prevents Compose from disposing/recreating a page while switching tabs,
            // preserving each page's scroll, input and loaded state.
            beyondViewportPageCount = pageCount - 1,
            userScrollEnabled = !reduceMotion && !timetableOverlayVisible && !pickupOverlayVisible &&
                !lifeOverlayVisible,
            pageSpacing = 0.dp,
            key = { it },
            // Vertical drags stay with each page's own list. Only a clearly horizontal
            // drag becomes a page gesture, so scrolling a list does not start a page swipe.
            pageNestedScrollConnection = PagerDefaults.pageNestedScrollConnection(
                pagerState,
                Orientation.Horizontal,
            ),
            flingBehavior = PagerDefaults.flingBehavior(
                state = pagerState,
                snapAnimationSpec = settleSpec,
            ),
        ) { index ->
            when (index) {
                0 -> TimetableScreen(
                    viewModel = viewModel,
                    onOverlayVisibilityChange = { timetableOverlayVisible = it },
                    onQuickAction = handleQuickAction,
                )
                1 -> LearningScreen(viewModel)
                2 -> PickupScreen(
                    active = currentIndex == 2,
                    onOverlayVisibilityChange = { pickupOverlayVisible = it },
                )
                3 -> LifeScreen(
                    onOverlayVisibilityChange = { lifeOverlayVisible = it },
                    campusCardRequestId = campusCardRequestId,
                    active = currentIndex == 3,
                )
                else -> MeScreen(
                    viewModel = viewModel,
                    active = currentIndex == 4,
                    onQuickAction = handleQuickAction,
                    onOpenQuickActions = { origin ->
                        pushSettingsOverlay(SettingsOverlay.QuickActions, origin)
                    },
                    onOpenWidgets = { origin ->
                        pushSettingsOverlay(SettingsOverlay.Widgets, origin)
                    },
                    onOpenSettings = { origin ->
                        pushSettingsOverlay(SettingsOverlay.Settings, origin)
                    },
                    onOpenAbout = { origin ->
                        pushSettingsOverlay(SettingsOverlay.About, origin)
                    },
                )
            }
        }
        if (!timetableOverlayVisible && !pickupOverlayVisible && !lifeOverlayVisible) {
        Row(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .padding(horizontal = 16.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.Bottom,
        ) {
        if (!reduceMotion) {
            LiquidGlassFloatingTabBar(
                items = liquidGlassTabs,
                selected = barSelected,
                selectedPosition = barSelectedPosition,
                followPagerPosition = tabSwitchTarget == null,
                onSelect = openTab,
                modifier = Modifier.weight(1f),
            )
        } else {
            GlassBottomBar(
                selectedPosition = barSelectedPosition,
                solid = lowDevice,
                onSelect = openTab,
                modifier = Modifier.weight(1f),
            )
        }
        }
        }
        if (!timetableOverlayVisible && !pickupOverlayVisible && !lifeOverlayVisible && !message.isNullOrBlank()) {
            Box(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .navigationBarsPadding()
                    .padding(start = 22.dp, end = 22.dp, bottom = 112.dp),
            ) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .background(HezhiColors.Ink)
                        .padding(horizontal = 17.dp, vertical = 10.dp),
                ) {
                    Text(
                        text = message!!,
                        style = MaterialTheme.typography.bodyMedium,
                        color = HezhiColors.Air,
                    )
                }
            }
        }
        settingsOverlayStack.forEach { entry ->
            key(entry.id) {
                RevealLayer(
                    origin = entry.origin,
                    closing = entry.id in settingsClosing,
                    placement = RevealPlacement.Full,
                    isTop = entry.id == settingsOverlayStack.lastOrNull()?.id,
                    onDismiss = { closeTopSettingsOverlay() },
                    onClosed = { removeSettingsOverlay(entry.id) },
                ) {
                    when (entry.page) {
                        SettingsOverlay.Menu -> SettingsMenuSheet(
                            onDismiss = { closeTopSettingsOverlay() },
                            onOpenQuickActions = { origin ->
                                pushSettingsOverlay(SettingsOverlay.QuickActions, origin)
                            },
                            onOpenSettings = { origin -> pushSettingsOverlay(SettingsOverlay.Settings, origin) },
                            onOpenAbout = { origin -> pushSettingsOverlay(SettingsOverlay.About, origin) },
                        )
                        SettingsOverlay.QuickActions -> QuickActionsSheet(
                            onDismiss = { closeTopSettingsOverlay() },
                            onAction = { action ->
                                settingsOverlayStack.clear()
                                settingsClosing.clear()
                                handleQuickAction(action)
                            },
                        )
                        SettingsOverlay.Settings -> SettingsSheet(
                            viewModel = viewModel,
                            onDismiss = { closeTopSettingsOverlay() },
                            onOpenWidgets = { origin -> pushSettingsOverlay(SettingsOverlay.Widgets, origin) },
                            onOpenLegal = { origin -> pushSettingsOverlay(SettingsOverlay.Legal, origin) },
                        )
                        SettingsOverlay.Widgets -> WidgetCenterPage(
                            onDismiss = { closeTopSettingsOverlay() },
                        )
                        SettingsOverlay.Legal -> LegalReaderSheet(
                            onClose = { closeTopSettingsOverlay() },
                        )
                        SettingsOverlay.About -> AboutSheet(
                            viewModel = viewModel,
                            onDismiss = { closeTopSettingsOverlay() },
                        )
                    }
                }
            }
        }
        updateInfo?.let { update ->
            UpdateAvailableDialog(
                update = update,
                onDismiss = viewModel::dismissUpdate,
            )
        }
    }
    }
}

@Composable
private fun GlassBottomBar(
    selectedPosition: Float,
    solid: Boolean,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val shape = RoundedCornerShape(50)
    Box(
        modifier = modifier
            .fillMaxWidth()
            .then(if (solid) Modifier else Modifier.shadow(16.dp, shape, clip = false))
            .clip(shape)
            .background(
                brush = if (solid) {
                    Brush.verticalGradient(listOf(HezhiColors.Paper, HezhiColors.Paper))
                } else {
                    Brush.verticalGradient(
                        listOf(
                            HezhiColors.Paper.copy(alpha = 0.88f),
                            HezhiColors.Paper.copy(alpha = 0.66f),
                        )
                    )
                }
            )
            .border(
                width = 1.dp,
                brush = Brush.verticalGradient(
                    listOf(HezhiColors.Paper.copy(alpha = 0.98f), HezhiColors.Paper.copy(alpha = 0.30f))
                ),
                shape = shape,
            )
            .padding(6.dp),
    ) {
        // One sliding capsule, driven by the same continuous page position as the pager.
        // Tinting each tab by its distance to the capsule keeps the selected label and
        // icon in step with the page transition.
        BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
            val capsuleWidth = maxWidth / navItems.size
            var rowHeight by remember { mutableIntStateOf(0) }
            Box(
                modifier = Modifier
                    .offset {
                        IntOffset(
                            x = (capsuleWidth.toPx() * selectedPosition.coerceIn(0f, (navItems.size - 1).toFloat()))
                                .roundToInt(),
                            y = 0,
                        )
                    }
                    .width(capsuleWidth)
                    .height(with(LocalDensity.current) { rowHeight.toDp() })
                    .clip(RoundedCornerShape(50))
                    .background(HezhiPageTokens.PrimaryButton),
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .onSizeChanged { rowHeight = it.height },
                verticalAlignment = Alignment.CenterVertically,
            ) {
                navItems.forEachIndexed { index, item ->
                    val selectionWeight = (1f - abs(selectedPosition - index)).coerceIn(0f, 1f)
                    val tint = lerp(
                        HezhiColors.Titanium,
                        Color.White,
                        selectionWeight,
                    )
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(50))
                            .clickable { onSelect(index) }
                            .padding(vertical = 8.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Icon(
                            imageVector = item.icon,
                            contentDescription = item.label,
                            tint = tint,
                            modifier = Modifier.size(21.dp),
                        )
                        Spacer(Modifier.width(2.dp))
                        Text(
                            text = item.label,
                            color = tint,
                            fontSize = 10.sp,
                            fontWeight = if (selectionWeight >= 0.5f) FontWeight.SemiBold else FontWeight.Medium,
                            lineHeight = 12.sp,
                            maxLines = 1,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SettingsMenuSheet(
    onDismiss: () -> Unit,
    onOpenQuickActions: (Offset) -> Unit,
    onOpenSettings: (Offset) -> Unit,
    onOpenAbout: (Offset) -> Unit,
) {
    val context = LocalContext.current
    RevealPageScaffold(
        title = "更多",
        onClose = onDismiss,
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        MenuRow("快捷操作中心", "付款码、取件码、学习待办一键直达", onOpenQuickActions)
        MenuRow("官网", "立即打开合职助手官网与下载页") {
            openExternalLink(context, OfficialLinks.WEBSITE)
        }
        MenuRow("一键加群", "立即打开抖音交流群") {
            openExternalLink(context, OfficialLinks.DOUYIN_GROUP)
        }
        MenuRow("设置", "低设备模式、小组件与自检诊断", onOpenSettings)
        MenuRow("关于 / 说明", "功能说明与数据保存方式", onOpenAbout)
    }
}

@Composable
private fun QuickActionsSheet(
    onDismiss: () -> Unit,
    onAction: (String) -> Unit,
) {
    RevealPageScaffold(
        title = "快捷操作中心",
        onClose = onDismiss,
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        MenuRow("一卡通付款码", "直接打开付款码页（需先登录一卡通）") {
            onAction("campus_card")
        }
        MenuRow("取件码", "查看快递与待取包裹") {
            onAction("pickup")
        }
        MenuRow("洗衣机扫码", "直接打开原生洗衣机扫码页") {
            onAction("laundry")
        }
        MenuRow("身份码", "直接打开快递平台中心的身份码页") {
            onAction("identity_code")
        }
        MenuRow("学习通待办", "查看作业、考试、签到与通知") {
            onAction("learning")
        }
        MenuRow("今日课程", "返回课程表与今日概览") {
            onAction("timetable")
        }
    }
}

private fun openExternalLink(context: Context, url: String) {
    runCatching {
        context.startActivity(
            Intent(Intent.ACTION_VIEW, Uri.parse(url))
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
        )
    }.onFailure {
        Toast.makeText(context, "无法打开链接", Toast.LENGTH_SHORT).show()
    }
}

@Composable
private fun MenuRow(title: String, subtitle: String, onClick: (Offset) -> Unit) {
    val handle = rememberOriginHandle()
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .trackOrigin(handle)
            .clip(RoundedCornerShape(16.dp))
            .background(HezhiColors.Paper)
            .clickable { onClick(handle.center()) }
            .padding(horizontal = 16.dp, vertical = 14.dp),
    ) {
        Text(title, style = MaterialTheme.typography.titleMedium, color = HezhiColors.Ink)
        Text(subtitle, style = MaterialTheme.typography.bodySmall, color = HezhiColors.Titanium)
    }
}
