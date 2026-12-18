package com.hezhi.assistant.life.pangguai

import android.app.Application
import android.graphics.BitmapFactory
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.google.zxing.BinaryBitmap
import com.google.zxing.DecodeHintType
import com.google.zxing.MultiFormatReader
import com.google.zxing.RGBLuminanceSource
import com.google.zxing.common.HybridBinarizer
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

data class PangguaiPendingPayment(
    val orderId: String,
    val payType: Int,
    val channelTitle: String,
    val param: String,
    val qrContent: String,
    val directLink: String?,
    val amount: String,
)

data class PangguaiLaundryUiState(
    val devices: List<PangguaiLaundryDevice> = emptyList(),
    val loadingDevices: Boolean = false,
    val loading: Boolean = false,
    val busyText: String? = null,
    val machineInput: String = "",
    val detail: PangguaiLaundryDetail? = null,
    val skus: List<PangguaiLaundrySku> = emptyList(),
    val selectedSku: PangguaiLaundrySku? = null,
    val payOptions: List<PangguaiPayOption> = emptyList(),
    val orderId: String? = null,
    val pendingPayment: PangguaiPendingPayment? = null,
    val checkingPay: Boolean = false,
    val message: String? = null,
    val error: String? = null,
)

/**
 * 原生洗衣机流程：扫码/输入机器码 → 选套餐 → 下单 → 余额 / 支付宝 / 微信支付 → 查支付状态 / 撤销。
 * 协议参考 233576/pangguai-ios，只负责洗衣机（categoryCode=wash）。
 */
class PangguaiLaundryViewModel(application: Application) : AndroidViewModel(application) {
    private val repository = PangguaiRepository(application)

    private val _state = MutableStateFlow(PangguaiLaundryUiState())
    val state: StateFlow<PangguaiLaundryUiState> = _state.asStateFlow()

    init {
        refreshDevices()
    }

    fun updateMachineInput(value: String) {
        _state.value = _state.value.copy(machineInput = value)
    }

    fun refreshDevices() {
        if (!repository.isLoggedIn) {
            _state.value = _state.value.copy(error = "请先在胖乖生活登录")
            return
        }
        if (_state.value.loadingDevices) return
        viewModelScope.launch {
            _state.value = _state.value.copy(loadingDevices = true, error = null)
            runCatching { repository.latestLaundryDevices() }
                .onSuccess { devices ->
                    _state.value = _state.value.copy(devices = devices, loadingDevices = false)
                }
                .onFailure { fail(it, loadingDevices = false) }
        }
    }

    fun queryCode(raw: String) {
        val text = raw.trim()
        if (text.isBlank()) {
            _state.value = _state.value.copy(error = "请扫码或输入机器码")
            return
        }
        if (_state.value.loading) return
        _state.value = _state.value.copy(loading = true, busyText = "查询洗衣机…", error = null, message = null)
        viewModelScope.launch {
            runCatching { repository.scanLaundry(text) }
                .onSuccess { result ->
                    if (result.categoryName.isNotBlank() && !result.categoryName.contains("洗")) {
                        _state.value = _state.value.copy(
                            loading = false,
                            busyText = null,
                            error = "这台设备是「${result.categoryName}」，只支持洗衣机",
                        )
                    } else {
                        loadDevice(result.goodsId)
                    }
                }
                .onFailure { fail(it, loading = false, busyText = null) }
        }
    }

    fun scanImage(uri: Uri) {
        if (_state.value.loading) return
        _state.value = _state.value.copy(loading = true, busyText = "识别二维码…", error = null, message = null)
        viewModelScope.launch {
            val raw = withContext(Dispatchers.IO) { decodeQr(uri) }
            if (raw.isNullOrBlank()) {
                _state.value = _state.value.copy(
                    loading = false,
                    busyText = null,
                    error = "照片里没有识别到二维码，请靠近一些重拍或手动输入机器码",
                )
            } else {
                _state.value = _state.value.copy(loading = false, busyText = null)
                queryCode(raw)
            }
        }
    }

    fun selectDevice(device: PangguaiLaundryDevice) {
        if (_state.value.loading) return
        _state.value = _state.value.copy(loading = true, busyText = "载入设备…", error = null, message = null)
        viewModelScope.launch { loadDevice(device.goodsId) }
    }

    private suspend fun loadDevice(goodsId: String) {
        runCatching {
            val detail = repository.laundryDetail(goodsId)
            val skus = repository.laundrySkus(goodsId)
            val payOptions = runCatching { repository.laundryPayTypes(detail) }.getOrElse { emptyList() }
            detail to (skus to payOptions)
        }.onSuccess { (detail, rest) ->
            val (skus, payOptions) = rest
            _state.value = _state.value.copy(
                loading = false,
                busyText = null,
                detail = detail,
                skus = skus,
                selectedSku = skus.firstOrNull { it.available } ?: skus.firstOrNull(),
                payOptions = payOptions,
                orderId = null,
                pendingPayment = null,
                message = "已载入 ${detail.name.ifBlank { "洗衣机" }}",
            )
        }.onFailure { fail(it, loading = false, busyText = null) }
    }

    fun selectSku(sku: PangguaiLaundrySku) {
        if (_state.value.loading) return
        _state.value = _state.value.copy(selectedSku = sku)
    }

    fun placeOrder() {
        val detail = _state.value.detail ?: return
        val sku = _state.value.selectedSku ?: return
        if (_state.value.loading) return
        if (detail.disabled) {
            _state.value = _state.value.copy(error = "这台洗衣机当前不可用（soldState=${detail.soldState}）")
            return
        }
        if (detail.hasDeviceError) {
            _state.value = _state.value.copy(error = detail.errorText)
            return
        }
        _state.value = _state.value.copy(
            loading = true,
            busyText = "正在下单…",
            error = null,
            message = null,
            pendingPayment = null,
        )
        viewModelScope.launch {
            runCatching {
                val orderId = repository.createLaundryOrder(detail, sku.skuId)
                val options = _state.value.payOptions.ifEmpty {
                    runCatching { repository.laundryPayTypes(detail) }.getOrElse { emptyList() }
                }
                orderId to options
            }.onSuccess { (orderId, options) ->
                _state.value = _state.value.copy(
                    loading = false,
                    busyText = null,
                    orderId = orderId,
                    payOptions = options.ifEmpty { fallbackPayOptions() },
                    message = "订单已创建：$orderId",
                )
            }.onFailure { error ->
                if (error is PangguaiBusinessException && error.code == 2128) {
                    val blocked = error.data?.optString("incompleteOrderId").orEmpty()
                    _state.value = _state.value.copy(
                        loading = false,
                        busyText = null,
                        error = "有未支付订单${if (blocked.isNotBlank()) "（$blocked）" else ""}，请先撤销后再下单",
                    )
                } else {
                    fail(error, loading = false, busyText = null)
                }
            }
        }
    }

    fun pay(payType: Int) {
        val orderId = _state.value.orderId ?: return
        if (_state.value.loading) return
        _state.value = _state.value.copy(loading = true, busyText = "正在获取支付信息…", error = null, message = null)
        viewModelScope.launch {
            if (payType == 2) {
                runCatching { repository.laundryWalletPay(orderId) }
                    .onSuccess {
                        _state.value = _state.value.copy(
                            loading = false,
                            busyText = null,
                            pendingPayment = null,
                            message = "余额支付成功（$orderId）",
                        )
                    }
                    .onFailure { fail(it, loading = false, busyText = null) }
                return@launch
            }
            runCatching {
                var result = repository.laundryPrepay(orderId, payType)
                if (result.param.isBlank() && (payType == 31 || payType == 32)) {
                    result = repository.laundryPrepay(orderId, if (payType == 31) 32 else 31)
                }
                result
            }.onSuccess { result ->
                if (result.param.isBlank()) {
                    _state.value = _state.value.copy(
                        loading = false,
                        busyText = null,
                        error = result.emptyReason.ifBlank { "没有获取到支付串" },
                    )
                    return@onSuccess
                }
                val qr = when (result.payType) {
                    13, 15 -> PangguaiLaundryPay.alipayQrContent(result.param)
                    31, 32 -> PangguaiLaundryPay.wechatScheme(result.param)
                        ?: PangguaiLaundryPay.wechatQrContent(result.param)
                    else -> result.param
                }
                val direct = when (result.payType) {
                    13, 15 -> PangguaiLaundryPay.alipayQrContent(result.param)
                    31, 32 -> PangguaiLaundryPay.wechatScheme(result.param)
                    else -> null
                }
                _state.value = _state.value.copy(
                    loading = false,
                    busyText = null,
                    pendingPayment = PangguaiPendingPayment(
                        orderId = orderId,
                        payType = result.payType,
                        channelTitle = payTitle(result.payType),
                        param = result.param,
                        qrContent = qr,
                        directLink = direct,
                        amount = _state.value.selectedSku?.price.orEmpty(),
                    ),
                    message = "请用另一台手机扫二维码，或点「打开${payTitle(result.payType)}」",
                )
            }.onFailure { fail(it, loading = false, busyText = null) }
        }
    }

    fun checkPaid() {
        val pending = _state.value.pendingPayment ?: return
        if (_state.value.checkingPay) return
        _state.value = _state.value.copy(checkingPay = true, error = null, message = null)
        viewModelScope.launch {
            runCatching { repository.laundryPayStatus(pending.orderId, pending.payType) }
                .onSuccess { paid ->
                    _state.value = _state.value.copy(
                        checkingPay = false,
                        pendingPayment = if (paid) null else _state.value.pendingPayment,
                        message = if (paid) "支付成功，订单已完成" else "还没有查到支付成功，请确认后用另一台手机完成支付再试",
                    )
                }
                .onFailure { fail(it, checkingPay = false) }
        }
    }

    fun cancelOrder() {
        val orderId = _state.value.orderId ?: return
        if (_state.value.loading) return
        _state.value = _state.value.copy(loading = true, busyText = "正在撤销订单…", error = null, message = null)
        viewModelScope.launch {
            runCatching { repository.cancelOrder(orderId) }
                .onSuccess {
                    _state.value = _state.value.copy(
                        loading = false,
                        busyText = null,
                        orderId = null,
                        pendingPayment = null,
                        message = "已撤销未支付订单（$orderId）",
                    )
                }
                .onFailure { fail(it, loading = false, busyText = null) }
        }
    }

    fun clearMessages() {
        _state.value = _state.value.copy(message = null, error = null)
    }

    private fun fallbackPayOptions(): List<PangguaiPayOption> {
        val types = _state.value.detail?.payTypes?.takeIf { it.isNotEmpty() } ?: listOf(2, 13, 31)
        return types.map { PangguaiPayOption(type = it, name = "", isDefault = false) }
    }

    private fun fail(
        error: Throwable,
        loading: Boolean? = null,
        loadingDevices: Boolean? = null,
        busyText: String? = null,
        checkingPay: Boolean? = null,
    ) {
        val base = _state.value
        _state.value = base.copy(
            loading = loading ?: base.loading,
            loadingDevices = loadingDevices ?: base.loadingDevices,
            busyText = busyText ?: base.busyText,
            checkingPay = checkingPay ?: base.checkingPay,
            error = error.message ?: "操作失败",
        )
    }

    private fun decodeQr(uri: Uri): String? {
        val resolver = getApplication<Application>().contentResolver
        return runCatching {
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            resolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, bounds) }
            var sample = 1
            val maxSide = maxOf(bounds.outWidth, bounds.outHeight)
            while (maxSide / sample > 1600) sample *= 2
            val bitmap = resolver.openInputStream(uri)?.use {
                BitmapFactory.decodeStream(it, null, BitmapFactory.Options().apply { inSampleSize = sample })
            } ?: return@runCatching null
            val width = bitmap.width
            val height = bitmap.height
            val pixels = IntArray(width * height)
            bitmap.getPixels(pixels, 0, width, 0, 0, width, height)
            bitmap.recycle()
            val source = RGBLuminanceSource(width, height, pixels)
            val binary = BinaryBitmap(HybridBinarizer(source))
            val hints = mapOf(DecodeHintType.TRY_HARDER to true)
            MultiFormatReader().decode(binary, hints).text
        }.getOrNull()
    }
}
