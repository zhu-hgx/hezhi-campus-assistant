package com.hezhi.assistant.ui

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInParent
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.hezhi.assistant.legal.LegalDocuments
import com.hezhi.assistant.ui.theme.AirBackground
import com.hezhi.assistant.ui.theme.HezhiColors
import com.hezhi.assistant.ui.theme.HezhiPageTokens
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private const val REQUIRED_READ_SECONDS = 5

/**
 * 首次启动时的隐私说明与免责声明同意页。
 *
 * 必须同时满足“阅读倒计时结束”和“内容滚动到最底部”才能点击我同意。
 * 系统返回键被屏蔽，避免绕过同意页。
 */
@Composable
fun LegalAgreementScreen(
    onAgree: () -> Unit,
) {
    BackHandler(enabled = true) {}
    val context = LocalContext.current
    val scrollState = rememberScrollState()
    val scope = rememberCoroutineScope()
    val density = LocalDensity.current
    val bottomTolerancePx = remember(density) { with(density) { 16.dp.roundToPx() } }

    var remainingSeconds by remember { mutableIntStateOf(REQUIRED_READ_SECONDS) }
    var reachedBottom by remember { mutableStateOf(false) }
    var contentLaidOut by remember { mutableStateOf(false) }
    var privacyTopY by remember { mutableIntStateOf(0) }
    var disclaimerTopY by remember { mutableIntStateOf(0) }

    LaunchedEffect(Unit) {
        while (remainingSeconds > 0) {
            delay(1000L)
            remainingSeconds -= 1
        }
    }

    LaunchedEffect(contentLaidOut, scrollState, bottomTolerancePx) {
        snapshotFlow { Triple(contentLaidOut, scrollState.value, scrollState.maxValue) }
            .collect { (laidOut, value, maxValue) ->
                if (!laidOut || maxValue == Int.MAX_VALUE) return@collect
                if (maxValue == 0 || value >= maxValue - bottomTolerancePx) {
                    reachedBottom = true
                }
            }
    }

    val rawProgress = remember(
        contentLaidOut,
        scrollState.value,
        scrollState.maxValue,
        reachedBottom,
    ) {
        when {
            reachedBottom -> 1f
            !contentLaidOut || scrollState.maxValue == Int.MAX_VALUE || scrollState.maxValue <= 0 -> 0f
            else -> (scrollState.value.toFloat() / scrollState.maxValue.toFloat())
                .coerceIn(0f, 1f)
        }
    }
    val progress by animateFloatAsState(
        targetValue = rawProgress,
        animationSpec = tween(160),
        label = "legal-reading-progress",
    )
    val canAgree = remainingSeconds == 0 && reachedBottom

    Box(modifier = Modifier.fillMaxSize()) {
        AirBackground(Modifier.fillMaxSize())
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding(),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .padding(top = 16.dp, bottom = 12.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(11.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .background(HezhiPageTokens.PrimaryButtonContainer),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Shield,
                            contentDescription = null,
                            tint = HezhiPageTokens.PrimaryButton,
                            modifier = Modifier.size(22.dp),
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "隐私说明与免责声明",
                            style = MaterialTheme.typography.titleLarge,
                            color = HezhiColors.Ink,
                        )
                        Text(
                            text = "使用合职助手前，请完整阅读以下两份说明并滑至最底部",
                            style = MaterialTheme.typography.bodySmall,
                            color = HezhiColors.Titanium,
                            modifier = Modifier.padding(top = 2.dp),
                        )
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    LegalAnchorChip(
                        label = LegalDocuments.PRIVACY_TITLE,
                        icon = Icons.Outlined.Shield,
                    ) {
                        scope.launch {
                            scrollState.animateScrollTo(
                                privacyTopY.coerceIn(0, scrollState.maxValue),
                            )
                        }
                    }
                    LegalAnchorChip(
                        label = LegalDocuments.DISCLAIMER_TITLE,
                        icon = Icons.Outlined.Description,
                    ) {
                        scope.launch {
                            scrollState.animateScrollTo(
                                disclaimerTopY.coerceIn(0, scrollState.maxValue),
                            )
                        }
                    }
                }

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(4.dp)
                        .clip(CircleShape)
                        .background(HezhiColors.Hairline),
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(progress.coerceAtLeast(0.03f))
                            .fillMaxHeight()
                            .clip(CircleShape)
                            .background(HezhiPageTokens.PrimaryButton),
                    )
                }
            }

            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .verticalScroll(scrollState)
                    .padding(horizontal = 20.dp)
                    .padding(top = 4.dp, bottom = 16.dp)
                    .onGloballyPositioned { contentLaidOut = true },
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                LegalDocumentCard(
                    title = LegalDocuments.PRIVACY_TITLE,
                    body = LegalDocuments.privacyText,
                    icon = Icons.Outlined.Shield,
                    tag = "内置版本",
                    modifier = Modifier.onGloballyPositioned {
                        privacyTopY = it.positionInParent().y.toInt()
                    },
                )
                LegalDocumentCard(
                    title = LegalDocuments.DISCLAIMER_TITLE,
                    body = LegalDocuments.disclaimerText,
                    icon = Icons.Outlined.Description,
                    tag = "内置版本",
                    modifier = Modifier.onGloballyPositioned {
                        disclaimerTopY = it.positionInParent().y.toInt()
                    },
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 6.dp),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    if (reachedBottom) {
                        Icon(
                            imageVector = Icons.Outlined.CheckCircle,
                            contentDescription = null,
                            tint = HezhiColors.Jade,
                            modifier = Modifier.size(16.dp),
                        )
                        Spacer(Modifier.size(6.dp))
                    }
                    Text(
                        text = if (reachedBottom) "— 已阅读至说明末尾 —" else "— 请继续向下滑动阅读 —",
                        style = MaterialTheme.typography.bodySmall,
                        color = if (reachedBottom) HezhiColors.Jade else HezhiColors.Titanium2,
                    )
                }
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(HezhiColors.Paper.copy(alpha = 0.90f))
                    .padding(horizontal = 20.dp)
                    .padding(top = 10.dp, bottom = 6.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Text(
                    text = agreementHint(remainingSeconds, reachedBottom),
                    style = MaterialTheme.typography.bodySmall,
                    color = if (canAgree) HezhiColors.Jade else HezhiColors.Titanium,
                    fontWeight = if (canAgree) FontWeight.Medium else FontWeight.Normal,
                )
                Button(
                    onClick = onAgree,
                    enabled = canAgree,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp),
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = HezhiPageTokens.PrimaryButton,
                        contentColor = Color.White,
                        disabledContainerColor = HezhiPageTokens.PrimaryButton.copy(alpha = 0.28f),
                        disabledContentColor = HezhiColors.Titanium,
                    ),
                ) {
                    Text(
                        text = agreementButtonText(remainingSeconds, reachedBottom),
                        fontSize = 16.sp,
                        fontWeight = FontWeight.SemiBold,
                    )
                }
                TextButton(
                    onClick = { context.findActivity()?.finishAffinity() },
                ) {
                    Text(
                        text = "不同意并退出",
                        color = HezhiColors.Titanium,
                        fontSize = 13.5.sp,
                    )
                }
            }
        }
    }
}

private fun agreementHint(remainingSeconds: Int, reachedBottom: Boolean): String = when {
    !reachedBottom && remainingSeconds > 0 -> "请先阅读说明并滑至最底部（还需阅读 ${remainingSeconds} 秒）"
    reachedBottom && remainingSeconds > 0 -> "已滑至底部，请继续阅读 ${remainingSeconds} 秒"
    !reachedBottom -> "倒计时已完成，请向下滑动至最底部"
    else -> "已阅读完整说明，点击「我同意」即可继续使用"
}

private fun agreementButtonText(remainingSeconds: Int, reachedBottom: Boolean): String = when {
    !reachedBottom && remainingSeconds > 0 -> "请滑到底部并阅读（${remainingSeconds}s）"
    reachedBottom && remainingSeconds > 0 -> "我同意（${remainingSeconds}s）"
    !reachedBottom -> "请滑动至最底部"
    else -> "我同意"
}

@Composable
private fun LegalAnchorChip(
    label: String,
    icon: ImageVector,
    onClick: () -> Unit,
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(50),
        color = HezhiPageTokens.CardBackground,
        border = BorderStroke(HezhiPageTokens.StrokeWidth, HezhiPageTokens.Border),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = HezhiPageTokens.PrimaryButton,
                modifier = Modifier.size(16.dp),
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = HezhiColors.Ink,
            )
        }
    }
}

@Composable
internal fun LegalDocumentCard(
    title: String,
    body: String,
    icon: ImageVector,
    tag: String,
    modifier: Modifier = Modifier,
) {
    GlassCard(
        modifier = modifier,
        contentPadding = PaddingValues(16.dp),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = HezhiPageTokens.PrimaryButton,
                modifier = Modifier.size(18.dp),
            )
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = HezhiColors.Ink,
                modifier = Modifier.weight(1f),
            )
            Surface(
                shape = RoundedCornerShape(50),
                color = HezhiPageTokens.PrimaryButtonContainer,
            ) {
                Text(
                    text = tag,
                    style = MaterialTheme.typography.labelSmall,
                    color = HezhiPageTokens.PrimaryButton,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                )
            }
        }
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 10.dp)
                .height(1.dp)
                .background(HezhiColors.Hairline),
        )
        Text(
            text = body,
            style = MaterialTheme.typography.bodySmall,
            color = HezhiColors.Titanium,
            lineHeight = 21.sp,
        )
    }
}

/** 设置页里重新查看隐私说明与免责声明，不要求重新滑到底部。 */
@Composable
fun LegalReaderSheet(
    onClose: () -> Unit,
) {
    RevealPageScaffold(title = "隐私说明与免责声明", onClose = onClose) {
        Text(
            text = "更新日期：${LegalDocuments.UPDATED_AT}",
            style = MaterialTheme.typography.bodySmall,
            color = HezhiColors.Titanium2,
        )
        Spacer(Modifier.height(12.dp))
        LegalDocumentCard(
            title = LegalDocuments.PRIVACY_TITLE,
            body = LegalDocuments.privacyText,
            icon = Icons.Outlined.Shield,
            tag = "内置版本",
        )
        Spacer(Modifier.height(12.dp))
        LegalDocumentCard(
            title = LegalDocuments.DISCLAIMER_TITLE,
            body = LegalDocuments.disclaimerText,
            icon = Icons.Outlined.Description,
            tag = "内置版本",
        )
        Spacer(Modifier.height(14.dp))
        Text(
            text = "反馈与联系：${LegalDocuments.CONTACT_URL}",
            style = MaterialTheme.typography.bodySmall,
            color = HezhiColors.Titanium2,
        )
    }
}

private fun Context.findActivity(): Activity? {
    var current: Context = this
    while (current is ContextWrapper) {
        if (current is Activity) return current
        current = current.baseContext
    }
    return null
}
