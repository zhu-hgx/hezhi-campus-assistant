package com.hezhi.assistant.life.pangguai

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.hezhi.assistant.diagnostics.DiagLog
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

data class PangguaiUiState(
    val loggedIn: Boolean = false,
    val phone: String = "",
    val balance: PangguaiBalance? = null,
    val devices: List<PangguaiDevice> = emptyList(),
    val sendingCode: Boolean = false,
    val loggingIn: Boolean = false,
    val refreshing: Boolean = false,
    val confirmDevice: PangguaiDevice? = null,
    val unlocking: Boolean = false,
    val unlockStep: String? = null,
    val usePoints: Boolean = true,
    val stopping: Boolean = false,
    val lastOrder: PangguaiOrderResult? = null,
    val serverOrders: List<PangguaiServerOrder> = emptyList(),
    val loadingServerOrders: Boolean = false,
    val serverOrdersLoaded: Boolean = false,
    val serverOrderDetail: PangguaiOrderResult? = null,
    val rechargingSmallTicket: Boolean = false,
    val message: String? = null,
    val error: String? = null,
)

/**
 * 胖乖生活页状态：手机号 + 短信验证码登录，余额与最近设备只读展示；
 * 「启动设备」需要二次确认，启动后轮询设备状态并读取本次后付订单。
 */
class PangguaiViewModel(application: Application) : AndroidViewModel(application) {
    private val repository = PangguaiRepository(application)
    private var stopSignal: PangguaiStopSignal? = null

    private val _state = MutableStateFlow(
        PangguaiUiState(
            loggedIn = repository.isLoggedIn,
            phone = repository.phone.orEmpty(),
        ),
    )
    val state: StateFlow<PangguaiUiState> = _state.asStateFlow()

    private var lastRefreshAt = 0L

    /** 进入「生活」页时才刷新，并做 60 秒节流，避免 App 启动时后台请求。 */
    fun refreshIfStale() {
        if (!repository.isLoggedIn) return
        if (System.currentTimeMillis() - lastRefreshAt < 60_000L) return
        refresh()
    }

    fun sendCode(phone: String) {
        val value = phone.trim()
        if (!phonePattern.matches(value)) {
            _state.value = _state.value.copy(error = "请输入 11 位手机号")
            return
        }
        if (_state.value.sendingCode) return
        viewModelScope.launch {
            _state.value = _state.value.copy(sendingCode = true, error = null, message = null)
            runCatching { repository.sendCode(value) }
                .onSuccess {
                    _state.value = _state.value.copy(
                        sendingCode = false,
                        message = "验证码已发送，请查收短信",
                    )
                }
                .onFailure { fail(it, sendingCode = false) }
        }
    }

    fun login(phone: String, code: String) {
        val phoneValue = phone.trim()
        val codeValue = code.trim()
        if (!phonePattern.matches(phoneValue) || codeValue.isBlank()) {
            _state.value = _state.value.copy(error = "请输入手机号和短信验证码")
            return
        }
        if (_state.value.loggingIn) return
        viewModelScope.launch {
            _state.value = _state.value.copy(loggingIn = true, error = null, message = null)
            runCatching { repository.login(phoneValue, codeValue) }
                .onSuccess {
                    _state.value = _state.value.copy(
                        loggedIn = true,
                        phone = phoneValue,
                        loggingIn = false,
                        message = "登录成功",
                    )
                    refresh()
                }
                .onFailure { fail(it, loggingIn = false) }
        }
    }

    fun refresh() {
        if (!repository.isLoggedIn) {
            _state.value = _state.value.copy(loggedIn = false)
            return
        }
        if (_state.value.refreshing) return
        viewModelScope.launch {
            _state.value = _state.value.copy(refreshing = true, error = null)
            runCatching { repository.loadSummary() }
                .onSuccess { (balance, devices) ->
                    _state.value = _state.value.copy(
                        loggedIn = true,
                        phone = repository.phone.orEmpty(),
                        balance = balance,
                        devices = devices,
                        refreshing = false,
                    )
                    lastRefreshAt = System.currentTimeMillis()
                }
                .onFailure { fail(it, refreshing = false) }
        }
    }

    fun logout() {
        repository.logout()
        _state.value = PangguaiUiState()
    }

    fun requestUnlock(device: PangguaiDevice) {
        if (_state.value.unlocking) return
        _state.value = _state.value.copy(confirmDevice = device, error = null, message = null)
    }

    fun dismissConfirm() {
        if (_state.value.unlocking) return
        _state.value = _state.value.copy(confirmDevice = null)
    }

    fun confirmUnlock() {
        val device = _state.value.confirmDevice ?: return
        if (_state.value.unlocking) return
        val signal = PangguaiStopSignal()
        stopSignal = signal
        viewModelScope.launch {
            _state.value = _state.value.copy(
                unlocking = true,
                unlockStep = "准备启动设备",
                confirmDevice = null,
                stopping = false,
                error = null,
                message = null,
            )
            runCatching {
                repository.unlockDevice(
                    device = device,
                    usePoints = _state.value.usePoints,
                    stopSignal = signal,
                ) { step ->
                    _state.value = _state.value.copy(unlockStep = step)
                }
            }.onSuccess { order ->
                _state.value = _state.value.copy(
                    unlocking = false,
                    unlockStep = null,
                    stopping = false,
                    confirmDevice = null,
                    lastOrder = order,
                    message = "设备已启动并完成结算单读取",
                )
                stopSignal = null
                PangguaiNotifications.notifyWaterFinished(
                    getApplication(),
                    true,
                    order.orderNo,
                )
                refresh()
            }.onFailure {
                stopSignal = null
                PangguaiNotifications.notifyWaterFinished(
                    getApplication(),
                    false,
                    it.message ?: "启动失败",
                )
                fail(it, unlocking = false, clearStep = true)
            }
        }
    }

    /** 出水中点击「结束用水」：通知仓库请求远程关阀；不支持时由仓库提示按设备结束。 */
    fun endSession() {
        if (!_state.value.unlocking || _state.value.stopping) return
        stopSignal?.request()
        _state.value = _state.value.copy(
            stopping = true,
            unlockStep = "正在结束用水…",
        )
    }

    fun toggleUsePoints() {
        if (_state.value.unlocking) return
        _state.value = _state.value.copy(usePoints = !_state.value.usePoints)
    }

    /** 读取最近饮水设备的商户号后打开官方支付宝小程序充值；读不到则打开官方首页。 */
    fun rechargeSmallTicket(onReady: (String) -> Unit) {
        if (_state.value.rechargingSmallTicket) return
        viewModelScope.launch {
            _state.value = _state.value.copy(
                rechargingSmallTicket = true,
                error = null,
                message = null,
            )
            runCatching { repository.waterShopId() }
                .onSuccess { shopId ->
                    _state.value = _state.value.copy(rechargingSmallTicket = false)
                    onReady(shopId)
                }
                .onFailure {
                    _state.value = _state.value.copy(rechargingSmallTicket = false)
                    fail(it, clearStep = false)
                }
        }
    }

    fun loadServerOrders(force: Boolean = false) {
        if (!repository.isLoggedIn) return
        if (_state.value.loadingServerOrders) return
        if (!force && _state.value.serverOrdersLoaded) return
        viewModelScope.launch {
            _state.value = _state.value.copy(loadingServerOrders = true)
            runCatching { repository.serverOrders() }
                .onSuccess { orders ->
                    _state.value = _state.value.copy(
                        serverOrders = orders,
                        loadingServerOrders = false,
                        serverOrdersLoaded = true,
                    )
                }
                .onFailure {
                    _state.value = _state.value.copy(loadingServerOrders = false)
                    fail(it, clearStep = false)
                }
        }
    }

    fun openServerOrder(item: PangguaiServerOrder) {
        viewModelScope.launch {
            runCatching { repository.serverOrderDetail(item) }
                .onSuccess { _state.value = _state.value.copy(serverOrderDetail = it) }
                .onFailure { fail(it, clearStep = false) }
        }
    }

    fun cancelServerOrder(item: PangguaiServerOrder) {
        val orderId = item.id.ifBlank { item.orderNo }
        if (orderId.isBlank()) return
        viewModelScope.launch {
            _state.value = _state.value.copy(loadingServerOrders = true, error = null, message = null)
            runCatching { repository.cancelOrder(orderId) }
                .onSuccess {
                    _state.value = _state.value.copy(
                        loadingServerOrders = false,
                        serverOrdersLoaded = false,
                        message = "已撤销订单 ${item.orderNo.ifBlank { orderId }}",
                    )
                    loadServerOrders(force = true)
                }
                .onFailure {
                    _state.value = _state.value.copy(loadingServerOrders = false)
                    fail(it, clearStep = false)
                }
        }
    }

    fun dismissServerOrderDetail() {
        _state.value = _state.value.copy(serverOrderDetail = null)
    }

    fun clearOrder() {
        _state.value = _state.value.copy(lastOrder = null)
    }

    fun clearMessage() {
        _state.value = _state.value.copy(message = null, error = null)
    }

    private fun fail(
        error: Throwable,
        sendingCode: Boolean? = null,
        loggingIn: Boolean? = null,
        refreshing: Boolean? = null,
        unlocking: Boolean? = null,
        clearStep: Boolean = false,
    ) {
        val unauthorized = error is PangguaiUnauthorizedException
        DiagLog.record("胖乖生活", error.message ?: "操作失败")
        if (unauthorized) repository.logout()
        val base = _state.value
        _state.value = base.copy(
            loggedIn = if (unauthorized) false else base.loggedIn,
            balance = if (unauthorized) null else base.balance,
            devices = if (unauthorized) emptyList() else base.devices,
            sendingCode = sendingCode ?: base.sendingCode,
            loggingIn = loggingIn ?: base.loggingIn,
            refreshing = refreshing ?: base.refreshing,
            unlocking = unlocking ?: base.unlocking,
            stopping = if (unlocking == false) false else base.stopping,
            unlockStep = if (clearStep) null else base.unlockStep,
            error = error.message ?: "操作失败",
        )
    }

    private companion object {
        val phonePattern = Regex("^1\\d{10}$")
    }
}
