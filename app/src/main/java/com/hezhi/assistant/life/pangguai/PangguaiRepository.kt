package com.hezhi.assistant.life.pangguai

import android.content.Context
import com.hezhi.assistant.life.SecureSessionStore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import java.util.UUID
import java.util.concurrent.atomic.AtomicBoolean

/** 用户在「出水中」点击结束用水时的取消信号。 */
class PangguaiStopSignal {
    private val requested = AtomicBoolean(false)
    fun request() {
        requested.set(true)
    }
    val isRequested: Boolean get() = requested.get()
}

/**
 * 胖乖生活会话与设备启动编排。
 *
 * 会话只保存 token 和手机号，密码、短信验证码不进本机存储。
 * 设备启动顺序沿用社区客户端验证过的后付流程；每一步都会上报给 UI，
 * 启动前必须由用户确认。
 */
class PangguaiRepository(context: Context) {
    private val store = SecureSessionStore(context, "pangguai_session")
    private val deviceId: String = store.get(KEY_DEVICE_ID) ?: newDeviceId().also {
        store.put(KEY_DEVICE_ID, it)
    }
    private val client = PangguaiClient(deviceId)
    private var homeToken: String? = null

    val token: String? get() = store.get(KEY_TOKEN)
    val phone: String? get() = store.get(KEY_PHONE)
    val isLoggedIn: Boolean get() = !token.isNullOrBlank()

    suspend fun sendCode(phone: String) = io {
        client.sendCode(phone.trim())
    }

    suspend fun login(phone: String, verify: String) = io {
        val newToken = client.login(phone.trim(), verify.trim())
        store.put(KEY_TOKEN, newToken)
        store.put(KEY_PHONE, phone.trim())
        homeToken = null
        ensureHome(newToken)
    }

    suspend fun loadSummary(): Pair<PangguaiBalance, List<PangguaiDevice>> = io {
        val token = ensureHome(requireToken())
        client.balance(token) to client.latestDevices(token)
    }

    fun logout() {
        store.put(KEY_TOKEN, null)
        store.put(KEY_PHONE, null)
        homeToken = null
    }

    suspend fun refreshBalance(): PangguaiBalance = io {
        val token = requireToken()
        client.balance(token)
    }

    suspend fun refreshDevices(): List<PangguaiDevice> = io {
        val token = requireToken()
        client.latestDevices(token)
    }

    /** 尝试从最近饮水设备详情读取充值所需商户号；读不到返回空串。 */
    suspend fun waterShopId(): String = io {
        val token = requireToken()
        val devices = client.latestDevices(token)
        for (device in devices) {
            val goodsId = device.goodsId.ifBlank { device.id }
            if (goodsId.isBlank()) continue
            val shopId = runCatching { client.deviceDetail(token, goodsId).shopId }.getOrNull().orEmpty()
            if (shopId.isNotBlank()) return@io shopId
        }
        ""
    }

    suspend fun unlockDevice(
        device: PangguaiDevice,
        usePoints: Boolean = true,
        stopSignal: PangguaiStopSignal? = null,
        onStep: (String) -> Unit,
    ): PangguaiOrderResult {
        val token = requireToken()
        val goodsId = device.goodsId.ifBlank { device.id }
        require(goodsId.isNotBlank()) { "设备缺少 goodsId" }

        onStep("正在获取设备套餐")
        val skuId = io { client.skus(token, goodsId).firstOrNull()?.skuId }
            ?: error("未获取到可用套餐")
        // 预检失败不阻断流程，后续 unlock 或轮询会给出更准确的错误。
        onStep("正在检测设备状态")
        io { runCatching { client.syncWater(token, skuId) } }
        onStep("正在读取设备信息")
        val detail = io { client.deviceDetail(token, goodsId) }
        val imei = detail.imei.takeIf { it.isNotBlank() }
            ?: error("设备详情未返回 imei")
        val appEndSupported = detail.supportAppUserFinish

        onStep("正在检查账号风险")
        io { client.checkUserRisk(token) }
        onStep("正在开通后付渠道")
        io { client.enableAfterPay(token) }
        onStep("正在检查设备位置")
        io { client.checkLocation(token, imei) }

        onStep("正在启动出水")
        val promotions = if (usePoints) PROMOTIONS_WITH_POINTS else PROMOTIONS_WITHOUT_POINTS
        val unlocked = io { client.unlockWater(token, skuId, promotions) }
        val orderNo = unlocked.orderNo.takeIf { it.isNotBlank() }
            ?: error("设备已响应但未返回订单号")

        onStep("设备已启动，等待使用结束")
        delay(2_000)

        var lastStatus: PangguaiSync? = null
        var everWorked = false
        var attempts = 0
        var emptyStreak = 0
        var remoteEndAttempted = false
        var remoteEndOk = false
        var remoteEndDeadline = 0L
        var endWaitStep: String? = null
        val idleStep = if (shouldRequestRemoteEnd(appEndSupported)) {
            "设备工作中，正在等待完成"
        } else {
            "设备工作中；如需结束，请在设备上点击『结束』"
        }

        while (true) {
            val sync = io { runCatching { client.syncWater(token, skuId) }.getOrNull() }
            attempts++
            if (sync == null) {
                emptyStreak++
                if (!everWorked && emptyStreak >= EMPTY_DATA_ABORT_STREAK) {
                    error("设备未启动或未响应，可能已离线")
                }
                if (attempts >= MAX_POLL_ATTEMPTS) error("设备使用超时（${MAX_POLL_ATTEMPTS} 秒）")
                delay(1_000)
                continue
            }
            emptyStreak = 0
            lastStatus = sync
            if (sync.workStatus == 2) everWorked = true
            if (attempts >= MAX_POLL_ATTEMPTS) error("设备使用超时（${MAX_POLL_ATTEMPTS} 秒）")

            if (stopSignal?.isRequested == true) {
                if (!remoteEndAttempted) {
                    remoteEndAttempted = true
                    if (shouldRequestRemoteEnd(appEndSupported)) {
                        onStep("正在结束用水，等待设备回报")
                        remoteEndOk = try {
                            io { client.endWater(token, goodsId) }
                            true
                        } catch (e: PangguaiUnauthorizedException) {
                            throw e
                        } catch (_: Throwable) {
                            false
                        }
                        endWaitStep = if (remoteEndOk) {
                            remoteEndDeadline = System.currentTimeMillis() + REMOTE_END_WAIT_MS
                            "正在结束用水，等待设备回报"
                        } else {
                            "结束请求未被平台受理：请在设备上点击『结束』，等待设备回报"
                        }
                    } else {
                        endWaitStep = "该机型不支持 App 结束：请在设备上点击『结束』，等待设备回报"
                    }
                }
                if (isSessionFinished(sync)) break
                if (remoteEndOk && System.currentTimeMillis() >= remoteEndDeadline) {
                    error("已请求结束用水，设备未回报结束，账单以平台为准")
                }
            } else if (isSessionFinished(sync)) {
                break
            }
            onStep(endWaitStep ?: idleStep)
            delay(1_000)
        }

        if (!everWorked) {
            error("设备未启动或未响应，可能已离线")
        }

        val initialOrderNo = lastStatus?.identify?.takeIf { it.isNotBlank() } ?: orderNo
        onStep("正在结算本次用水")
        val created = io { client.createAfterPay(token, initialOrderNo) }
        val orderId = created.orderId
        val finalOrderNo = created.orderNo.ifBlank { initialOrderNo }
        val orderStatus = created.orderStatus
        val payType = created.payType.ifBlank { "15" }
        if (!isOrderPaid(orderStatus)) {
            onStep("正在完成支付")
            syncOrderPayment(token, finalOrderNo, payType)
        }
        onStep("正在读取订单详情")
        val result = io { client.orderDetail(token, orderId, finalOrderNo) }
        return result
    }

    private suspend fun syncOrderPayment(token: String, orderNo: String, payType: String) {
        repeat(ORDER_SYNC_ATTEMPTS) { attempt ->
            val synced = try {
                io { client.orderSync(token, orderNo, payType) }
            } catch (e: PangguaiUnauthorizedException) {
                throw e
            } catch (_: Throwable) {
                false
            }
            if (synced) return
            if (attempt < ORDER_SYNC_ATTEMPTS - 1) delay(ORDER_SYNC_RETRY_MS)
        }
    }

    suspend fun serverOrders(page: Int = 1, pageSize: Int = 20): List<PangguaiServerOrder> = io {
        client.orderList(requireToken(), page, pageSize)
    }

    suspend fun serverOrderDetail(item: PangguaiServerOrder): PangguaiOrderResult {
        val token = requireToken()
        val orderId = item.id.ifBlank { item.orderNo }
        require(orderId.isNotBlank()) { "账单缺少订单标识" }
        return io {
            client.orderDetail(
                token = token,
                orderId = orderId,
                orderNo = item.orderNo.ifBlank { orderId },
            )
        }
    }

    // ── 洗衣机 ──

    suspend fun latestLaundryDevices(): List<PangguaiLaundryDevice> = io {
        client.latestLaundryDevices(requireToken())
    }

    suspend fun scanLaundry(raw: String): PangguaiScanResult = io {
        client.scanDevice(requireToken(), raw)
    }

    suspend fun laundryDetail(goodsId: String): PangguaiLaundryDetail = io {
        client.laundryDetail(requireToken(), goodsId)
    }

    suspend fun laundrySkus(goodsId: String): List<PangguaiLaundrySku> = io {
        client.laundrySkus(requireToken(), goodsId)
    }

    suspend fun laundryPayTypes(detail: PangguaiLaundryDetail): List<PangguaiPayOption> = io {
        client.availablePayTypes(requireToken(), detail)
    }

    suspend fun createLaundryOrder(detail: PangguaiLaundryDetail, skuId: String): String = io {
        client.createLaundryTrade(requireToken(), detail, skuId)
    }

    suspend fun laundryPrepay(orderNo: String, payType: Int): PangguaiPrepay = io {
        client.prePay(requireToken(), orderNo, payType)
    }

    suspend fun laundryWalletPay(orderNo: String): Boolean = io {
        client.walletPay(requireToken(), orderNo)
    }

    suspend fun laundryPayStatus(orderNo: String, payType: Int): Boolean = io {
        client.laundryPayStatus(requireToken(), orderNo, payType)
    }

    suspend fun cancelOrder(orderId: String) = io {
        client.cancelOrder(requireToken(), orderId)
    }

    private fun requireToken(): String =
        token ?: throw PangguaiUnauthorizedException("请先登录胖乖生活")

    private fun ensureHome(token: String): String {
        if (homeToken == token) return token
        val data = runCatching { client.userHome(token) }.getOrNull()
        val refreshed = data?.optString("token").orEmpty()
        return if (refreshed.isNotBlank()) {
            store.put(KEY_TOKEN, refreshed)
            homeToken = refreshed
            refreshed
        } else {
            // /user/userHome 失败不阻断只读查询与余额；继续按当前 token 请求。
            homeToken = token
            token
        }
    }

    private suspend fun <T> io(block: () -> T): T = withContext(Dispatchers.IO) { block() }

    private fun newDeviceId(): String =
        UUID.randomUUID().toString().replace("-", "").take(16)

    companion object {
        private const val KEY_TOKEN = "token"
        private const val KEY_PHONE = "phone"
        private const val KEY_DEVICE_ID = "device_id"
        private const val MAX_POLL_ATTEMPTS = 300
        private const val EMPTY_DATA_ABORT_STREAK = 20
        private const val REMOTE_END_WAIT_MS = 20_000L
        private const val ORDER_SYNC_ATTEMPTS = 4
        private const val ORDER_SYNC_RETRY_MS = 900L

        const val PROMOTIONS_WITH_POINTS =
            """[{"assetId":"0","oldPromotionId":"","orgId":"0","promotionId":"0","promotionType":"-6"},{"assetId":"0","oldPromotionId":"","orgId":"0","promotionId":"0","promotionType":"-7"},{"assetId":"0","oldPromotionId":"0","orgId":"0","promotionId":"0","promotionType":"8"}]"""
        const val PROMOTIONS_WITHOUT_POINTS =
            """[{"assetId":"0","oldPromotionId":"","orgId":"0","promotionId":"0","promotionType":"-6"},{"assetId":"0","oldPromotionId":"","orgId":"0","promotionId":"0","promotionType":"-7"}]"""

        fun isSessionFinished(sync: PangguaiSync?): Boolean = sync?.status == 5

        fun shouldRequestRemoteEnd(appEndSupported: Boolean?): Boolean = appEndSupported != false

        fun isOrderPaid(orderStatus: String?): Boolean =
            orderStatus?.trim() in setOf("2", "3")

        /** 供一键诊断使用：只返回是否已保存登录态与手机号，不返回 token。 */
        fun sessionSummary(context: Context): Pair<Boolean, String> {
            val store = SecureSessionStore(context, "pangguai_session")
            return (store.get(KEY_TOKEN) != null) to store.get(KEY_PHONE).orEmpty()
        }
    }
}
