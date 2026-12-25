package com.hezhi.assistant.ui

import android.content.Context
import android.content.Intent
import android.os.Bundle
import androidx.compose.animation.core.LinearOutSlowInEasing
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Inventory2
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.fengkao.timetable.ui.pickup.ExpressScreen
import com.fengkao.timetable.ui.pickup.IdCodeScreen
import com.fengkao.timetable.ui.pickup.IdCodeViewModel
import com.fengkao.timetable.ui.pickup.PickupAccountScreen
import com.fengkao.timetable.ui.pickup.PickupIdCode
import com.hezhi.assistant.ui.theme.AirBackground
import com.hezhi.assistant.ui.theme.HezhiAppearance
import com.hezhi.assistant.ui.theme.HezhiColors
import com.hezhi.assistant.ui.theme.HezhiTheme
import com.hezhi.assistant.ui.theme.LocalLowDeviceMode
import com.fengkao.timetable.ui.theme.PickupCenterTheme
import kotlinx.coroutines.launch
import kotlin.math.abs

/**
 * 小区块「快递平台中心」。
 *
 * 承接 nigong-HAUTers 最新开源的快递能力：淘宝 / 拼多多 / 京东 / 顺丰 / 如意邻里
 * 五平台包裹与取件码聚合、短信与通知栏取件码识别、淘宝/拼多多实时身份码、
 * 10 分钟倒计时与全屏亮码。主页右上角的「身份码/快递账号设置」直接打开这里的「身份码」页。
 */
class PickupCenterActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val darkBars = HezhiAppearance.darkMode
        enableEdgeToEdge(
            statusBarStyle = if (darkBars) {
                SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
            } else {
                SystemBarStyle.light(
                    android.graphics.Color.TRANSPARENT,
                    android.graphics.Color.TRANSPARENT,
                )
            },
            navigationBarStyle = if (darkBars) {
                SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
            } else {
                SystemBarStyle.light(
                    android.graphics.Color.TRANSPARENT,
                    android.graphics.Color.TRANSPARENT,
                )
            },
        )
        val initialTab = intent.getIntExtra(EXTRA_TAB, TAB_EXPRESS).coerceIn(0, 2)
        setContent {
            HezhiTheme {
                PickupCenterTheme {
                    PickupCenterScreen(initialTab = initialTab, onClose = { finish() })
                }
            }
        }
    }

    companion object {
        const val EXTRA_TAB = "pickup_center_tab"
        const val TAB_EXPRESS = 0
        const val TAB_IDENTITY = 1
        const val TAB_ACCOUNTS = 2

        fun intent(context: Context, tab: Int): Intent =
            Intent(context, PickupCenterActivity::class.java).putExtra(EXTRA_TAB, tab)
    }
}

@Composable
internal fun PickupCenterScreen(
    initialTab: Int,
    onClose: () -> Unit,
) {
    val tabs = listOf("快递", "身份码", "快递账号")
    val context = LocalContext.current
    val pagerState = rememberPagerState(
        initialPage = initialTab.coerceIn(0, tabs.lastIndex),
        pageCount = { tabs.size },
    )
    val scope = rememberCoroutineScope()
    val tab = pagerState.currentPage
    val tabPosition = (pagerState.currentPage + pagerState.currentPageOffsetFraction)
        .coerceIn(0f, (tabs.size - 1).toFloat())
    val tabSpec = if (LocalLowDeviceMode.current) {
        snap()
    } else {
        tween<Float>(durationMillis = 300, easing = LinearOutSlowInEasing)
    }
    val idCodeVm: IdCodeViewModel = remember { PickupIdCode.get(context) }
    fun selectTab(index: Int) {
        scope.launch {
            pagerState.animateScrollToPage(index.coerceIn(0, tabs.lastIndex), animationSpec = tabSpec)
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        AirBackground(Modifier.fillMaxSize())
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding(),
        ) {
            Column(modifier = Modifier.padding(horizontal = 20.dp)) {
                Spacer(Modifier.size(8.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    GlassIconButton(
                        icon = Icons.Rounded.Close,
                        contentDescription = "关闭",
                        onClick = onClose,
                    )
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        Text(
                            text = "合肥职业技术学院",
                            style = MaterialTheme.typography.labelSmall,
                            color = HezhiColors.Titanium,
                        )
                        Text(
                            text = "快递平台",
                            style = MaterialTheme.typography.headlineMedium,
                            color = HezhiColors.Ink,
                        )
                    }
                }
                Spacer(Modifier.size(10.dp))
                Text(
                    text = "淘宝 / 拼多多 / 京东 / 顺丰 / 如意邻里 · 平台同步",
                    style = MaterialTheme.typography.bodySmall,
                    color = HezhiColors.Titanium,
                )
                Spacer(Modifier.size(12.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    tabs.forEachIndexed { index, label ->
                        TagChip(
                            text = label,
                            selected = tab == index,
                            selection = (1f - abs(tabPosition - index)).coerceIn(0f, 1f),
                            onClick = { selectTab(index) },
                        )
                    }
                }
                Spacer(Modifier.size(6.dp))
            }

            HorizontalPager(
                state = pagerState,
                modifier = Modifier.weight(1f),
                userScrollEnabled = false,
                beyondViewportPageCount = 2,
                key = { it },
            ) { index ->
                when (index) {
                    0 -> ExpressScreen(
                        embedded = true,
                        onOpenAccounts = { selectTab(2) },
                    )
                    1 -> IdCodeScreen(
                        vm = idCodeVm,
                        embedded = true,
                        onOpenAccounts = { selectTab(2) },
                    )
                    else -> Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .verticalScroll(rememberScrollState())
                            .imePadding()
                            .padding(horizontal = 16.dp, vertical = 8.dp),
                    ) {
                        PickupAccountScreen()
                    }
                }
            }
        }
    }
}
