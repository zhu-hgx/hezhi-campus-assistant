package com.hezhi.assistant.ui

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Group
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Widgets
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.hezhi.assistant.MainViewModel
import com.hezhi.assistant.OfficialLinks
import com.hezhi.assistant.SampleData
import com.hezhi.assistant.learning.SessionStore
import com.hezhi.assistant.life.campuscard.CampusCardRepository
import com.hezhi.assistant.ui.theme.HezhiColors
import com.hezhi.assistant.ui.theme.HezhiPageTokens
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream

/**
 * 「我的」页：账号昵称、自定义头像、快捷入口与应用设置。
 * 昵称自动读取学习通（或一卡通）姓名的第一个字，生成「X同学」。
 */
@Composable
fun MeScreen(
    viewModel: MainViewModel,
    active: Boolean,
    onQuickAction: (String) -> Unit,
    onOpenQuickActions: (Offset) -> Unit,
    onOpenWidgets: (Offset) -> Unit,
    onOpenSettings: (Offset) -> Unit,
    onOpenAbout: (Offset) -> Unit,
) {
    val context = LocalContext.current
    val session by viewModel.session.collectAsState()
    val avatarPath by viewModel.avatarPath.collectAsState()
    var campusName by remember { mutableStateOf("") }
    val scope = rememberCoroutineScope()
    val navBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()

    LaunchedEffect(active) {
        if (active) {
            campusName = withContext(Dispatchers.IO) {
                runCatching {
                    CampusCardRepository(context.applicationContext).session?.userName.orEmpty()
                }.getOrDefault("")
            }
        }
    }

    val sourceName = when {
        session.mode == SessionStore.MODE_REAL -> session.profile?.name.orEmpty()
        else -> ""
    }.ifBlank { campusName }.trim()
    val nickname = sourceName.firstOrNull()?.let { "${it}同学" } ?: "合职同学"
    val hasRealName = sourceName.isNotBlank()
    val avatarLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.PickVisualMedia(),
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val path = withContext(Dispatchers.IO) { copyAvatar(context, uri) }
                if (path != null) viewModel.setAvatarPath(path)
            }
        }
    }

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
                title = "我的",
                subtitle = "账号、快捷入口与应用设置",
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
            item {
                AccountCard(
                    nickname = nickname,
                    hasRealName = hasRealName,
                    avatarPath = avatarPath,
                    initial = sourceName.firstOrNull()?.toString() ?: "合",
                    onPickAvatar = {
                        avatarLauncher.launch(
                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly),
                        )
                    },
                    onClearAvatar = { viewModel.setAvatarPath("") },
                    onLoginLearning = { onQuickAction("learning") },
                )
            }
            item {
                SectionHeading(title = "快捷入口")
            }
            item {
                GlassCard(contentPadding = PaddingValues(0.dp)) {
                    MeMenuRow(
                        icon = Icons.Rounded.Widgets,
                        title = "快捷操作中心",
                        subtitle = "付款码、取件码、洗衣扫码与学习待办",
                        onClick = onOpenQuickActions,
                    )
                    MeMenuDivider()
                    MeMenuRow(
                        icon = Icons.Rounded.Language,
                        title = "官网",
                        subtitle = "查看官网、下载页与更新日志",
                        onClick = { _ ->
                            openExternal(context, OfficialLinks.WEBSITE)
                        },
                    )
                    MeMenuDivider()
                    MeMenuRow(
                        icon = Icons.Rounded.Group,
                        title = "一键加群",
                        subtitle = "打开抖音交流群",
                        onClick = { _ ->
                            openExternal(context, OfficialLinks.DOUYIN_GROUP)
                        },
                    )
                }
            }
            item {
                SectionHeading(title = "应用")
            }
            item {
                GlassCard(contentPadding = PaddingValues(0.dp)) {
                    MeMenuRow(
                        icon = Icons.Rounded.Widgets,
                        title = "桌面小组件",
                        subtitle = "常用功能、课表、下一节课与今日概览",
                        onClick = onOpenWidgets,
                    )
                    MeMenuDivider()
                    MeMenuRow(
                        icon = Icons.Rounded.Settings,
                        title = "设置",
                        subtitle = "外观、通知、低设备模式与自检诊断",
                        onClick = onOpenSettings,
                    )
                    MeMenuDivider()
                    MeMenuRow(
                        icon = Icons.Rounded.Shield,
                        title = "关于 / 说明",
                        subtitle = "版本、隐私说明与功能说明",
                        onClick = onOpenAbout,
                    )
                }
            }
            item {
                Text(
                    text = "合职助手 v${SampleData.VERSION} · 本地优先 · 免费开源",
                    style = MaterialTheme.typography.bodySmall,
                    color = HezhiColors.Titanium2,
                    modifier = Modifier.padding(horizontal = 4.dp),
                )
            }
        }
    }
}

@Composable
private fun AccountCard(
    nickname: String,
    hasRealName: Boolean,
    avatarPath: String,
    initial: String,
    onPickAvatar: () -> Unit,
    onClearAvatar: () -> Unit,
    onLoginLearning: () -> Unit,
) {
    val file = remember(avatarPath) { avatarPath.takeIf { it.isNotBlank() }?.let(::File) }
    val hasAvatar = file?.exists() == true
    GlassCard(contentPadding = PaddingValues(18.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            ProfileAvatar(
                initial = initial,
                file = file?.takeIf { hasAvatar },
                onClick = onPickAvatar,
            )
            Spacer(Modifier.width(14.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "账号",
                    style = MaterialTheme.typography.labelSmall,
                    color = HezhiColors.Titanium2,
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    text = nickname,
                    style = MaterialTheme.typography.headlineMedium,
                    color = HezhiColors.Ink,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(Modifier.height(3.dp))
                Text(
                    text = if (hasRealName) "姓名首字已自动读取" else "学习通登录后自动生成",
                    style = MaterialTheme.typography.bodySmall,
                    color = HezhiColors.Titanium,
                )
            }
        }
        Spacer(Modifier.height(10.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                text = if (hasAvatar) "点击头像可更换，保存在本机" else "点击头像设置自定义头像",
                style = MaterialTheme.typography.bodySmall,
                color = HezhiColors.Titanium2,
                modifier = Modifier.weight(1f),
            )
            if (hasAvatar) {
                TextButton(onClick = onClearAvatar) {
                    Text("恢复默认", color = HezhiColors.Titanium)
                }
            }
        }
        if (!hasRealName) {
            TextButton(
                onClick = onLoginLearning,
                modifier = Modifier.padding(top = 0.dp),
            ) {
                Text("去登录学习通，自动生成昵称", color = HezhiPageTokens.PrimaryButton)
            }
        }
    }
}

@Composable
private fun ProfileAvatar(
    initial: String,
    file: File?,
    onClick: () -> Unit,
) {
    val ring = Brush.linearGradient(
        listOf(HezhiPageTokens.PrimaryButton, HezhiColors.Jade),
    )
    Box(
        modifier = Modifier
            .size(84.dp)
            .clip(CircleShape)
            .border(3.dp, ring, CircleShape)
            .padding(4.dp)
            .clip(CircleShape)
            .background(HezhiPageTokens.PrimaryButtonContainer)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        if (file != null) {
            AsyncImage(
                model = file,
                contentDescription = "自定义头像",
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxSize()
                    .clip(CircleShape),
            )
        } else {
            Text(
                text = initial,
                style = MaterialTheme.typography.headlineMedium,
                color = HezhiPageTokens.PrimaryButton,
                fontWeight = FontWeight.SemiBold,
            )
        }
        Box(
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .size(26.dp)
                .clip(CircleShape)
                .background(HezhiPageTokens.PrimaryButton)
                .border(2.dp, HezhiColors.Paper, CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = Icons.Rounded.CameraAlt,
                contentDescription = "更换头像",
                tint = HezhiPageTokens.PrimaryButtonContent,
                modifier = Modifier.size(14.dp),
            )
        }
    }
}

@Composable
private fun MeMenuRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    onClick: (Offset) -> Unit,
) {
    val handle = rememberOriginHandle()
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .trackOrigin(handle)
            .clickable { onClick(handle.center()) }
            .padding(horizontal = 16.dp, vertical = 13.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .size(38.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(HezhiPageTokens.PrimaryButtonContainer),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = HezhiPageTokens.PrimaryButton,
                modifier = Modifier.size(20.dp),
            )
        }
        Spacer(Modifier.width(11.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = HezhiColors.Ink,
            )
            Spacer(Modifier.height(2.dp))
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = HezhiColors.Titanium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        Icon(
            imageVector = Icons.Rounded.ChevronRight,
            contentDescription = null,
            tint = HezhiColors.Titanium2,
            modifier = Modifier.size(20.dp),
        )
    }
}

@Composable
private fun MeMenuDivider() {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 14.dp)
            .height(1.dp)
            .background(HezhiColors.Hairline),
    )
}

private fun openExternal(context: Context, url: String) {
    runCatching {
        context.startActivity(
            Intent(Intent.ACTION_VIEW, Uri.parse(url))
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
        )
    }
}

private fun copyAvatar(context: Context, uri: Uri): String? = runCatching {
    val targetDir = File(context.filesDir, "avatars").apply { mkdirs() }
    val target = File(targetDir, "avatar_${System.currentTimeMillis()}.jpg")
    val bitmap = context.contentResolver.openInputStream(uri)?.use { input ->
        BitmapFactory.decodeStream(input)
    } ?: return@runCatching null
    val maxSide = 512
    val scale = minOf(1f, maxSide.toFloat() / maxOf(bitmap.width, bitmap.height))
    val output = if (scale < 1f) {
        Bitmap.createScaledBitmap(
            bitmap,
            (bitmap.width * scale).toInt().coerceAtLeast(1),
            (bitmap.height * scale).toInt().coerceAtLeast(1),
            true,
        )
    } else {
        bitmap
    }
    FileOutputStream(target).use { out ->
        output.compress(Bitmap.CompressFormat.JPEG, 88, out)
    }
    if (output !== bitmap) output.recycle()
    bitmap.recycle()
    target.absolutePath
}.getOrNull()
