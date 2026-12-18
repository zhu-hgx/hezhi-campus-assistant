package com.hezhi.assistant.ui.screens

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.QrCode2
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.fengkao.timetable.ui.pickup.ExpressScreen
import com.fengkao.timetable.ui.theme.PickupCenterTheme
import com.hezhi.assistant.ui.GlassIconButton
import com.hezhi.assistant.ui.PickupCenterActivity
import com.hezhi.assistant.ui.ScreenHeader
import com.hezhi.assistant.ui.theme.HezhiPageTokens

/**
 * 「取件」主页。
 *
 * 页面结构：固定标题区 →「身份码取件」快捷按钮 → 内嵌的快递平台快递页。
 * 旧的「解析取件信息」输入卡（短信/JSON 切换、输入框、示例、解析并保存）和
 * 「已保存的取件码」列表（待取/已取统计、标签、列表、存储读取）已整体删除；
 * 本页不再持有解析结果、取件码列表等任何状态，包裹与取件码由内嵌的
 * ExpressScreen 及其 ViewModel 管理。
 *
 * 标题区固定在滚动内容之外并先应用 [statusBarsPadding]，标题只由 [ScreenHeader]
 * 绘制一次；没有额外的 overlay、重复 Text 或固定高度裁切。
 */
@Composable
fun PickupScreen() {
    val context = LocalContext.current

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
                actions = {},
            )
            Spacer(Modifier.height(12.dp))
            IdentityPickupButton(
                onClick = {
                    context.startActivity(
                        PickupCenterActivity.intent(context, PickupCenterActivity.TAB_IDENTITY),
                    )
                },
                modifier = Modifier.fillMaxWidth(),
            )
            Spacer(Modifier.height(8.dp))
        }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
        ) {
            PickupCenterTheme {
                ExpressScreen(
                    embedded = true,
                    onOpenAccounts = {
                        context.startActivity(
                            PickupCenterActivity.intent(context, PickupCenterActivity.TAB_ACCOUNTS),
                        )
                    },
                )
            }
        }
    }
}

/**
 * 「身份码取件」：直接打开快递平台中心的「身份码」页（第二个 Tab），
 * 由平台会话实时生成并刷新身份码；不再进入旧的本地手动登记页。
 * 颜色、圆角、内边距全部来自 [HezhiPageTokens]，与内嵌快递页的 MaterialTheme 同源。
 */
@Composable
private fun IdentityPickupButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Button(
        onClick = onClick,
        modifier = modifier.heightIn(min = HezhiPageTokens.ButtonHeight),
        shape = HezhiPageTokens.ButtonShape,
        colors = ButtonDefaults.buttonColors(
            containerColor = HezhiPageTokens.PrimaryButton,
            contentColor = HezhiPageTokens.PrimaryButtonContent,
            disabledContainerColor = HezhiPageTokens.DisabledButton,
            disabledContentColor = HezhiPageTokens.DisabledButtonContent,
        ),
        contentPadding = PaddingValues(
            horizontal = HezhiPageTokens.ButtonHorizontalPadding,
            vertical = HezhiPageTokens.ButtonVerticalPadding,
        ),
        elevation = ButtonDefaults.buttonElevation(
            defaultElevation = 0.dp,
            pressedElevation = 0.dp,
            disabledElevation = 0.dp,
        ),
    ) {
        Icon(
            imageVector = Icons.Rounded.QrCode2,
            contentDescription = null,
            modifier = Modifier.size(HezhiPageTokens.ButtonIconSize),
        )
        Spacer(Modifier.width(7.dp))
        Text(
            text = "身份码取件",
            style = MaterialTheme.typography.labelLarge,
            maxLines = 2,
        )
    }
}
