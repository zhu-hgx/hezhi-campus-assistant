package com.hezhi.assistant.life.pangguai

import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Color as AndroidColor
import android.net.Uri
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import androidx.core.content.FileProvider
import androidx.lifecycle.viewmodel.compose.viewModel
import com.google.zxing.BarcodeFormat
import com.google.zxing.EncodeHintType
import com.google.zxing.qrcode.QRCodeWriter
import com.hezhi.assistant.ui.CalloutBox
import com.hezhi.assistant.ui.CalloutTone
import com.hezhi.assistant.ui.GlassCard
import com.hezhi.assistant.ui.GlassIconButton
import com.hezhi.assistant.ui.HezhiSecondaryButton
import com.hezhi.assistant.ui.HezhiTextField
import com.hezhi.assistant.ui.theme.HezhiAppearance
import com.hezhi.assistant.ui.theme.HezhiColors
import com.hezhi.assistant.ui.theme.HezhiTheme
import java.io.File

/**
 * 原生胖乖洗衣机：扫码/输入机器码 → 选套餐 → 下单 → 余额/支付宝/微信支付 → 查支付/撤销。
 * 扫码使用系统相机拍照，再由本地 ZXing 解码（不需要新增相机权限）。
 */
class PangguaiLaundryActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val darkBars = HezhiAppearance.darkMode
        enableEdgeToEdge(
            statusBarStyle = if (darkBars) {
                SystemBarStyle.dark(AndroidColor.TRANSPARENT)
            } else {
                SystemBarStyle.light(AndroidColor.TRANSPARENT, AndroidColor.TRANSPARENT)
            },
            navigationBarStyle = if (darkBars) {
                SystemBarStyle.dark(AndroidColor.TRANSPARENT)
            } else {
                SystemBarStyle.light(AndroidColor.TRANSPARENT, AndroidColor.TRANSPARENT)
            },
        )
        setContent {
            HezhiTheme {
                BackHandler { finish() }
                val vm: PangguaiLaundryViewModel = viewModel()
                LaundryScreen(vm = vm, onClose = { finish() })
            }
        }
    }
}

@Composable
private fun LaundryScreen(vm: PangguaiLaundryViewModel, onClose: () -> Unit) {
    val state by vm.state.collectAsState()
    val context = LocalContext.current
    var scanUri by remember { mutableStateOf<Uri?>(null) }
    val takePicture = rememberLauncherForActivityResult(ActivityResultContracts.TakePicture()) { ok ->
        if (ok) scanUri?.let(vm::scanImage)
    }
    val navBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(HezhiColors.Air),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(horizontal = 16.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            GlassIconButton(
                icon = Icons.Rounded.Close,
                contentDescription = "关闭",
                onClick = onClose,
            )
            Spacer(Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    "洗衣机",
                    style = MaterialTheme.typography.titleMedium,
                    color = HezhiColors.Ink,
                )
                Text(
                    "扫码/输入机器码 → 选套餐 → 下单 → 支付；待支付订单可撤销",
                    style = MaterialTheme.typography.bodySmall,
                    color = HezhiColors.Titanium,
                    maxLines = 2,
                )
            }
        }
        LazyColumn(
            modifier = Modifier.fillMaxWidth().weight(1f),
            contentPadding = PaddingValues(
                start = 20.dp,
                end = 20.dp,
                top = 4.dp,
                bottom = navBottom + 24.dp,
            ),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item {
                GlassCard {
                    Text(
                        "扫码或输入机器码",
                        style = MaterialTheme.typography.titleMedium,
                        color = HezhiColors.Ink,
                    )
                    Spacer(Modifier.height(6.dp))
                    Text(
                        "扫描洗衣机上的二维码，或粘贴官方二维码链接/机器码。只在登录胖乖生活后使用。",
                        style = MaterialTheme.typography.bodySmall,
                        color = HezhiColors.Titanium,
                    )
                    Spacer(Modifier.height(8.dp))
                    HezhiTextField(
                        value = state.machineInput,
                        onValueChange = vm::updateMachineInput,
                        label = "机器码 / 二维码内容",
                        placeholder = "例如 NQT=...",
                        enabled = !state.loading,
                    )
                    Spacer(Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        HezhiSecondaryButton(
                            text = "拍照扫码",
                            onClick = {
                                val file = File(context.cacheDir, "qk_scan/scan_${System.currentTimeMillis()}.jpg")
                                file.parentFile?.mkdirs()
                                try {
                                    val uri = FileProvider.getUriForFile(
                                        context,
                                        "${context.packageName}.fileprovider",
                                        file,
                                    )
                                    scanUri = uri
                                    takePicture.launch(uri)
                                } catch (_: Throwable) {
                                    Toast.makeText(context, "无法打开系统相机", Toast.LENGTH_SHORT).show()
                                }
                            },
                            enabled = !state.loading,
                            modifier = Modifier.weight(1f),
                        )
                        HezhiSecondaryButton(
                            text = "查询",
                            onClick = { vm.queryCode(state.machineInput) },
                            enabled = !state.loading && state.machineInput.isNotBlank(),
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
            }
            if (state.loadingDevices) {
                item {
                    GlassCard {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                            Spacer(Modifier.width(10.dp))
                            Text("正在读取最近洗衣机…", style = MaterialTheme.typography.bodySmall)
                        }
                    }
                }
            }
            if (state.devices.isNotEmpty()) {
                item {
                    Text(
                        "最近洗衣机",
                        style = MaterialTheme.typography.titleMedium,
                        color = HezhiColors.Ink,
                    )
                }
                items(state.devices, key = { it.goodsId }) { device ->
                    GlassCard(contentPadding = PaddingValues(14.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Column(Modifier.weight(1f)) {
                                Text(
                                    device.name.ifBlank { "未命名洗衣机" },
                                    style = MaterialTheme.typography.bodyLarge,
                                    color = HezhiColors.Ink,
                                )
                                Text(
                                    "${device.orgName.ifBlank { "—" }} · ${laundryStatus(device.workStatus)}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = HezhiColors.Titanium,
                                )
                            }
                            TextButton(onClick = { vm.selectDevice(device) }, enabled = !state.loading) {
                                Text("选择")
                            }
                        }
                    }
                }
            }
            state.detail?.let { detail ->
                item {
                    GlassCard {
                        Text(
                            detail.name.ifBlank { "洗衣机详情" },
                            style = MaterialTheme.typography.titleMedium,
                            color = HezhiColors.Ink,
                        )
                        if (detail.subtitle.isNotBlank()) {
                            Text(
                                detail.subtitle,
                                style = MaterialTheme.typography.bodySmall,
                                color = HezhiColors.Titanium,
                            )
                        }
                        if (detail.hasDeviceError) {
                            Spacer(Modifier.height(6.dp))
                            Text(detail.errorText, style = MaterialTheme.typography.bodySmall, color = HezhiColors.Titanium)
                        }
                        if (detail.announcement.isNotBlank()) {
                            Spacer(Modifier.height(6.dp))
                            Text(detail.announcement, style = MaterialTheme.typography.bodySmall, color = HezhiColors.Titanium)
                        }
                        if (detail.disabled) {
                            Spacer(Modifier.height(6.dp))
                            Text("当前设备不可下单（soldState=${detail.soldState}）", style = MaterialTheme.typography.bodySmall, color = HezhiColors.Titanium)
                        }
                    }
                }
                if (state.skus.isNotEmpty()) {
                    item {
                        Text(
                            "选择套餐",
                            style = MaterialTheme.typography.titleMedium,
                            color = HezhiColors.Ink,
                        )
                    }
                    items(state.skus, key = { it.skuId }) { sku ->
                        GlassCard(contentPadding = PaddingValues(14.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Column(Modifier.weight(1f)) {
                                    Text(
                                        sku.name.ifBlank { "套餐 ${sku.skuId.takeLast(6)}" },
                                        style = MaterialTheme.typography.bodyLarge,
                                        color = HezhiColors.Ink,
                                    )
                                    Text(
                                        listOf(sku.feature, sku.priceText, sku.unit).filter { it.isNotBlank() }.joinToString(" · "),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = HezhiColors.Titanium,
                                    )
                                }
                                TextButton(
                                    onClick = { vm.selectSku(sku) },
                                    enabled = !state.loading && sku.available,
                                ) {
                                    Text(if (state.selectedSku?.skuId == sku.skuId) "已选择" else "选择")
                                }
                            }
                        }
                    }
                }
                item {
                    HezhiSecondaryButton(
                        text = if (state.orderId != null) "订单已创建" else "下单",
                        onClick = vm::placeOrder,
                        enabled = !state.loading && state.selectedSku != null && state.orderId == null,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }
            if (state.orderId != null && state.pendingPayment == null) {
                item {
                    GlassCard {
                        Text("订单已创建", style = MaterialTheme.typography.titleMedium, color = HezhiColors.Ink)
                        Text(
                            "订单号：${state.orderId}",
                            style = MaterialTheme.typography.bodySmall,
                            color = HezhiColors.Titanium,
                            fontFamily = FontFamily.Monospace,
                        )
                        Spacer(Modifier.height(8.dp))
                        Text("选择支付方式", style = MaterialTheme.typography.bodyMedium, color = HezhiColors.Ink)
                        Spacer(Modifier.height(4.dp))
                        if (state.payOptions.isEmpty()) {
                            Text("没有读取到支付方式，请返回重试或在官方 App 查看订单。", style = MaterialTheme.typography.bodySmall, color = HezhiColors.Titanium)
                        } else {
                            state.payOptions.forEach { option ->
                                Spacer(Modifier.height(6.dp))
                                HezhiSecondaryButton(
                                    text = option.title,
                                    onClick = { vm.pay(option.type) },
                                    enabled = !state.loading,
                                    modifier = Modifier.fillMaxWidth(),
                                )
                            }
                        }
                        Spacer(Modifier.height(6.dp))
                        TextButton(onClick = vm::cancelOrder, enabled = !state.loading) {
                            Text("撤销订单")
                        }
                    }
                }
            }
            state.pendingPayment?.let { pending ->
                item {
                    GlassCard {
                        Text("等待支付", style = MaterialTheme.typography.titleMedium, color = HezhiColors.Ink)
                        Text(
                            "${pending.channelTitle} · 订单 ${pending.orderId}",
                            style = MaterialTheme.typography.bodySmall,
                            color = HezhiColors.Titanium,
                            fontFamily = FontFamily.Monospace,
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            "用另一台手机扫下面的二维码完成支付；本机也可以尝试直接打开${pending.channelTitle}。",
                            style = MaterialTheme.typography.bodySmall,
                            color = HezhiColors.Titanium,
                        )
                        Spacer(Modifier.height(10.dp))
                        Box(
                            modifier = Modifier.fillMaxWidth(),
                            contentAlignment = Alignment.Center,
                        ) {
                            QrImage(pending.qrContent, 220)
                        }
                        Spacer(Modifier.height(10.dp))
                        if (!pending.directLink.isNullOrBlank()) {
                            HezhiSecondaryButton(
                                text = "打开${pending.channelTitle}",
                                onClick = {
                                    try {
                                        context.startActivity(
                                            Intent(Intent.ACTION_VIEW, Uri.parse(pending.directLink)),
                                        )
                                    } catch (_: Throwable) {
                                        Toast.makeText(
                                            context,
                                            "无法直接打开${pending.channelTitle}，请用另一台手机扫码",
                                            Toast.LENGTH_LONG,
                                        ).show()
                                    }
                                },
                                modifier = Modifier.fillMaxWidth(),
                            )
                            Spacer(Modifier.height(6.dp))
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            HezhiSecondaryButton(
                                text = if (state.checkingPay) "查询中…" else "我已支付",
                                onClick = vm::checkPaid,
                                enabled = !state.checkingPay,
                                modifier = Modifier.weight(1f),
                            )
                            HezhiSecondaryButton(
                                text = "撤销订单",
                                onClick = vm::cancelOrder,
                                enabled = !state.loading,
                                modifier = Modifier.weight(1f),
                            )
                        }
                    }
                }
            }
            state.busyText?.let { busy ->
                item {
                    GlassCard {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                            Spacer(Modifier.width(10.dp))
                            Text(busy, style = MaterialTheme.typography.bodySmall)
                        }
                    }
                }
            }
            state.message?.let { message ->
                item { CalloutBox(message, tone = CalloutTone.Success) }
            }
            state.error?.let { error ->
                item { CalloutBox(error, tone = CalloutTone.Error) }
            }
            if (state.message != null || state.error != null) {
                item {
                    TextButton(onClick = vm::clearMessages) { Text("清除提示") }
                }
            }
        }
    }
}

private fun laundryStatus(status: Int?): String = when (status) {
    10 -> "空闲"
    20 -> "使用中"
    null -> "状态未知"
    else -> "状态 $status"
}

@Composable
private fun QrImage(content: String, sizeDp: Int) {
    val bitmap = remember(content) { runCatching { renderQr(content, 600) }.getOrNull() }
    if (bitmap != null) {
        Image(
            bitmap = bitmap.asImageBitmap(),
            contentDescription = "支付二维码",
            contentScale = ContentScale.Fit,
            modifier = Modifier.size(sizeDp.dp).background(androidx.compose.ui.graphics.Color.White),
        )
    } else {
        Text("二维码渲染失败", style = MaterialTheme.typography.bodySmall, color = HezhiColors.Titanium)
    }
}

private fun renderQr(content: String, size: Int): Bitmap {
    val matrix = QRCodeWriter().encode(
        content,
        BarcodeFormat.QR_CODE,
        size,
        size,
        mapOf(EncodeHintType.MARGIN to 2),
    )
    val bitmap = Bitmap.createBitmap(size, size, Bitmap.Config.RGB_565)
    for (x in 0 until size) {
        for (y in 0 until size) {
            bitmap.setPixel(x, y, if (matrix[x, y]) AndroidColor.BLACK else AndroidColor.WHITE)
        }
    }
    return bitmap
}
