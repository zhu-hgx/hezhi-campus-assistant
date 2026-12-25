package com.hezhi.assistant.life.campuscard

import android.graphics.BitmapFactory
import android.util.Base64
import android.view.WindowManager
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogWindowProvider
import androidx.compose.ui.window.DialogProperties
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import com.hezhi.assistant.ui.GlassCard
import com.hezhi.assistant.ui.HezhiPrimaryButton
import com.hezhi.assistant.ui.HezhiTextField
import com.hezhi.assistant.ui.RevealPageScaffold
import com.hezhi.assistant.ui.theme.HezhiColors
import com.hezhi.assistant.ui.theme.HezhiPageTokens
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * 银通物联一卡通付款码原生页。
 *
 * 首次登录后只保存加密 token、学工号和姓名，密码不落盘。
 * 登录成功后点击「出示付款码」会弹出校园付款码，并每 30 秒向官方接口刷新一次。
 */
@Composable
fun CampusCardPaymentScreen(
    modifier: Modifier = Modifier,
    onClose: () -> Unit,
) {
    val context = LocalContext.current
    val repository = remember { CampusCardRepository(context) }
    var session by remember { mutableStateOf(repository.session) }
    var account by remember { mutableStateOf(session?.account ?: repository.lastAccount) }
    var password by remember { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    var showQr by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    val keyboard = LocalSoftwareKeyboardController.current

    fun loginAndShow() {
        if (busy) return
        val workNo = account.trim()
        when {
            workNo.isBlank() -> {
                error = "请输入学工号"
                return
            }
            password.isBlank() -> {
                error = "请输入一卡通密码"
                return
            }
        }
        keyboard?.hide()
        busy = true
        error = null
        scope.launch {
            try {
                val saved = repository.login(workNo, password)
                session = saved
                account = saved.account
                password = ""
                showQr = true
            } catch (e: Exception) {
                error = describeCampusCardError(e)
            } finally {
                busy = false
            }
        }
    }

    fun switchAccount() {
        account = session?.account ?: account
        repository.logout()
        session = null
        password = ""
        error = null
        showQr = false
        keyboard?.hide()
    }

    RevealPageScaffold(
        modifier = modifier,
        title = "一卡通付款码",
        onClose = onClose,
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        GlassCard {
            Text(
                text = "银通物联 · 原生付款码",
                style = MaterialTheme.typography.titleMedium,
                color = HezhiColors.Ink,
                fontWeight = FontWeight.SemiBold,
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = "直接通过银通物联官方接口登录并获取一卡通付款码，每 30 秒自动刷新。密码只用于本次登录、不会保存；登录凭证加密保存在本机。",
                style = MaterialTheme.typography.bodySmall,
                color = HezhiColors.Titanium,
            )
        }

        if (session == null) {
            GlassCard(contentPadding = PaddingValues(16.dp)) {
                HezhiTextField(
                    value = account,
                    onValueChange = { text ->
                        if (!busy) {
                            account = text.take(32)
                            error = null
                        }
                    },
                    label = "学工号",
                    placeholder = "请输入一卡通学工号",
                    enabled = !busy,
                    leadingIcon = Icons.Rounded.Person,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Text),
                )
                Spacer(Modifier.height(10.dp))
                HezhiTextField(
                    value = password,
                    onValueChange = { text ->
                        if (!busy) {
                            password = text.take(64)
                            error = null
                        }
                    },
                    label = "一卡通密码",
                    placeholder = "请输入一卡通密码",
                    enabled = !busy,
                    leadingIcon = Icons.Rounded.Lock,
                    visualTransformation = PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                )
                Spacer(Modifier.height(7.dp))
                Text(
                    text = "提示：一卡通密码一般为身份证号后六位。",
                    style = MaterialTheme.typography.bodySmall,
                    color = HezhiColors.Titanium2,
                )
                error?.let {
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = it,
                        style = MaterialTheme.typography.bodySmall,
                        color = HezhiColors.Ember,
                    )
                }
                Spacer(Modifier.height(14.dp))
                HezhiPrimaryButton(
                    text = if (busy) "正在登录…" else "出示付款码",
                    onClick = ::loginAndShow,
                    enabled = !busy,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        } else {
            GlassCard(contentPadding = PaddingValues(16.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Rounded.CheckCircle,
                        contentDescription = null,
                        tint = HezhiColors.Jade,
                        modifier = Modifier.size(22.dp),
                    )
                    Spacer(Modifier.size(8.dp))
                    Column {
                        Text(
                            text = "已登录",
                            style = MaterialTheme.typography.titleSmall,
                            color = HezhiColors.Ink,
                            fontWeight = FontWeight.SemiBold,
                        )
                        Text(
                            text = listOf(session!!.userName, session!!.account)
                                .filter { it.isNotBlank() }
                                .joinToString(" · "),
                            style = MaterialTheme.typography.bodySmall,
                            color = HezhiColors.Titanium,
                        )
                    }
                }
                Spacer(Modifier.height(8.dp))
                Text(
                    text = "密码未保存；登录凭证使用 Android Keystore 加密保存在本机。",
                    style = MaterialTheme.typography.bodySmall,
                    color = HezhiColors.Titanium2,
                )
                error?.let {
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = it,
                        style = MaterialTheme.typography.bodySmall,
                        color = HezhiColors.Ember,
                    )
                }
                Spacer(Modifier.height(14.dp))
                HezhiPrimaryButton(
                    text = "出示付款码",
                    onClick = {
                        keyboard?.hide()
                        error = null
                        showQr = true
                    },
                    modifier = Modifier.fillMaxWidth(),
                )
                Spacer(Modifier.height(4.dp))
                TextButton(
                    onClick = ::switchAccount,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(
                        text = "切换账号",
                        style = MaterialTheme.typography.labelMedium,
                        color = HezhiColors.Titanium,
                    )
                }
            }
        }

        Text(
            text = "付款码由银通物联官方接口生成，仅限本人使用。",
            style = MaterialTheme.typography.bodySmall,
            color = HezhiColors.Titanium2,
        )
    }

    if (showQr && session != null) {
        CampusCardQrDialog(
            repository = repository,
            session = session!!,
            onClose = { showQr = false },
            onAuthExpired = { message ->
                account = session?.account ?: account
                session = null
                password = ""
                showQr = false
                error = message
            },
            onUnavailable = { message ->
                showQr = false
                error = message
            },
        )
    }
}

@Composable
private fun CampusCardQrDialog(
    repository: CampusCardRepository,
    session: CampusCardSession,
    onClose: () -> Unit,
    onAuthExpired: (String) -> Unit,
    onUnavailable: (String) -> Unit,
) {
    var qrBitmap by remember(session.token) { mutableStateOf<ImageBitmap?>(null) }
    var loading by remember { mutableStateOf(true) }
    var message by remember { mutableStateOf<String?>(null) }
    var secondsLeft by remember { mutableIntStateOf(30) }
    var retryNonce by remember { mutableIntStateOf(0) }
    val lifecycleOwner = LocalLifecycleOwner.current

    LaunchedEffect(session.token, retryNonce) {
        lifecycleOwner.lifecycle.repeatOnLifecycle(Lifecycle.State.RESUMED) {
            try {
                while (true) {
                    loading = true
                    message = null
                    val result = withContext(Dispatchers.IO) {
                        runCatching { repository.fetchQrCode() }
                    }
                    val codeInfo = result.getOrNull()
                    if (codeInfo != null) {
                        val decoded = withContext(Dispatchers.IO) {
                            decodeQrImage(codeInfo)
                        }
                        if (decoded != null) {
                            qrBitmap = decoded
                        } else {
                            qrBitmap = null
                            message = "付款码图片解析失败，请刷新重试"
                        }
                        loading = false
                    } else {
                        loading = false
                        // 刷新失败时立即清掉旧二维码，避免继续展示可能已经失效的付款码。
                        qrBitmap = null
                        val error = result.exceptionOrNull() ?: Exception("付款码获取失败")
                        when (error) {
                            is CampusCardAuthExpiredException -> {
                                onAuthExpired(error.message ?: "登录已失效，请重新登录")
                                return@repeatOnLifecycle
                            }
                            is CampusCardDisabledException -> {
                                onUnavailable(error.message ?: "当前账号无法使用付款码")
                                return@repeatOnLifecycle
                            }
                            else -> message = describeCampusCardError(error)
                        }
                    }
                    secondsLeft = 30
                    for (value in 30 downTo 1) {
                        secondsLeft = value
                        delay(1000)
                    }
                }
            } finally {
                // 切到后台或关闭弹窗时隐藏付款码。
                qrBitmap = null
                loading = false
            }
        }
    }

    Dialog(
        onDismissRequest = onClose,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        val dialogView = LocalView.current
        val dialogWindow = (dialogView.parent as? DialogWindowProvider)?.window
        DisposableEffect(dialogWindow) {
            val previousBrightness = dialogWindow?.attributes?.screenBrightness
            if (dialogWindow != null) {
                dialogWindow.addFlags(WindowManager.LayoutParams.FLAG_SECURE)
                dialogWindow.attributes = dialogWindow.attributes.apply {
                    screenBrightness = 1f
                }
            }
            onDispose {
                if (dialogWindow != null) {
                    dialogWindow.clearFlags(WindowManager.LayoutParams.FLAG_SECURE)
                    if (previousBrightness != null) {
                        dialogWindow.attributes = dialogWindow.attributes.apply {
                            screenBrightness = previousBrightness
                        }
                    }
                }
            }
        }
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 22.dp),
            shape = RoundedCornerShape(26.dp),
            color = HezhiColors.Paper,
            shadowElevation = 10.dp,
        ) {
            Column(
                modifier = Modifier.padding(horizontal = 18.dp, vertical = 18.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text(
                    text = "一卡通付款码",
                    style = MaterialTheme.typography.titleLarge,
                    color = HezhiColors.Ink,
                    fontWeight = FontWeight.SemiBold,
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    text = listOf(session.userName, session.account)
                        .filter { it.isNotBlank() }
                        .joinToString(" · "),
                    style = MaterialTheme.typography.bodySmall,
                    color = HezhiColors.Titanium,
                    textAlign = TextAlign.Center,
                )
                Spacer(Modifier.height(10.dp))
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .aspectRatio(1f),
                    contentAlignment = Alignment.Center,
                ) {
                    val bitmap = qrBitmap
                    when {
                        bitmap != null -> Image(
                            bitmap = bitmap,
                            contentDescription = "一卡通付款码",
                            modifier = Modifier.fillMaxWidth(),
                            contentScale = ContentScale.Fit,
                        )
                        loading -> CircularProgressIndicator(
                            color = HezhiPageTokens.PrimaryButton,
                        )
                        else -> Text(
                            text = message ?: "未获取到付款码",
                            style = MaterialTheme.typography.bodySmall,
                            color = HezhiColors.Ember,
                            textAlign = TextAlign.Center,
                        )
                    }
                }
                Spacer(Modifier.height(4.dp))
                if (message != null && qrBitmap != null) {
                    Text(
                        text = message!!,
                        style = MaterialTheme.typography.bodySmall,
                        color = HezhiColors.Ember,
                        textAlign = TextAlign.Center,
                    )
                    Spacer(Modifier.height(4.dp))
                }
                Text(
                    text = when {
                        loading && qrBitmap == null -> "正在获取付款码…"
                        qrBitmap != null -> "每 30 秒自动刷新 · 还剩 $secondsLeft 秒"
                        else -> "获取失败，可点击刷新重试"
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = HezhiColors.Titanium,
                )
                Spacer(Modifier.height(6.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    TextButton(onClick = { retryNonce++ }) {
                        Text("刷新", color = HezhiPageTokens.PrimaryButton)
                    }
                    TextButton(onClick = onClose) {
                        Text("关闭", color = HezhiColors.Titanium)
                    }
                }
                Text(
                    text = "付款码仅限本人使用，请勿截图或转发",
                    style = MaterialTheme.typography.labelSmall,
                    color = HezhiColors.Titanium2,
                )
            }
        }
    }
}

private fun decodeQrImage(codeInfo: String): ImageBitmap? = runCatching {
    val payload = if (codeInfo.startsWith("data:image/")) {
        codeInfo.substringAfter(',', "")
    } else {
        codeInfo
    }
    if (payload.isBlank()) return@runCatching null
    val bytes = Base64.decode(payload, Base64.DEFAULT)
    BitmapFactory.decodeByteArray(bytes, 0, bytes.size)?.asImageBitmap()
}.getOrNull()

private fun describeCampusCardError(error: Throwable): String = when (error) {
    is CampusCardAuthExpiredException ->
        error.message ?: "登录已失效，请重新输入学工号和密码"
    is CampusCardDisabledException ->
        error.message ?: "当前账号无法使用付款码"
    is CampusCardApiException ->
        error.message?.takeIf { it.isNotBlank() } ?: "官方接口返回错误"
    else ->
        "网络连接失败，请检查网络后重试"
}
