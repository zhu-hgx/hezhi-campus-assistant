package com.hezhi.assistant.life.pangguai

import okhttp3.FormBody
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONArray
import org.json.JSONObject
import java.security.MessageDigest
import java.util.concurrent.TimeUnit

data class PangguaiDevice(
    val goodsId: String,
    val id: String,
    val goodsName: String,
) {
    val key: String get() = goodsId.ifBlank { id }
}

data class PangguaiBalance(
    val tokenCoin: String,
    val integral: String,
    val integralAmount: String,
)

data class PangguaiSku(
    val skuId: String,
    val skuName: String,
)

data class PangguaiDeviceDetail(
    val imei: String,
    val supportAppUserFinish: Boolean? = null,
    val shopId: String = "",
    val orgId: String = "",
)

data class PangguaiUnlock(
    val msgId: String,
    val orderNo: String,
)

data class PangguaiSync(
    val workStatus: Int? = null,
    val identify: String,
    val status: Int? = null,
    val amount: String = "",
)

data class PangguaiOrderResult(
    val orderNo: String,
    val orderId: String,
    val originPrice: String,
    val ticketCost: String,
    val integralCost: String,
    val otherPromotions: List<String>,
    val completedAt: Long,
    val realPrice: String = "",
    val payTypeName: String = "",
    val tokenCoinDiscount: String = "",
)

data class PangguaiAfterPayResult(
    val orderId: String,
    val orderNo: String,
    val orderStatus: String = "",
    val payType: String = "",
)

data class PangguaiServerOrder(
    val id: String,
    val orderNo: String,
    val machineName: String,
    val shopName: String,
    val markPrice: String,
    val payPrice: String,
    val createTime: String,
    val orderStatus: Int?,
)

data class PangguaiSignInResult(
    val signInText: String,
    val freshSignIn: Boolean,
    val gainedIntegral: String,
    val totalIntegral: String,
    val balance: PangguaiBalance?,
)

open class PangguaiException(message: String) : Exception(message)
class PangguaiUnauthorizedException(message: String) : PangguaiException(message)
class PangguaiBusinessException(
    message: String,
    val code: Int,
    val data: JSONObject?,
) : PangguaiException(message)

/** 胖乖生活请求签名（与当前 Android 客户端一致，SHA-256 小写十六进制）。 */
object PangguaiSign {
    const val VERSION = "1.151.1"
    const val CHANNEL = "android_app"
    const val APP_SECRET = "nFU9pbG8YQoAe1kFh+E7eyrdlSLglwEJeA0wwHB1j5o="
    const val USER_AGENT =
        "QEUser/1.151.1 (com.qiekj.user; build:402; Android 13; userChannel:android_app; version:1.151.1) OkHttp/4.12.0"
    const val APP_ID = "44efec05494c4ca3a4a7ada47722a1a8"

    fun sha256Hex(text: String): String {
        val bytes = MessageDigest.getInstance("SHA-256").digest(text.toByteArray(Charsets.UTF_8))
        return bytes.joinToString("") { "%02x".format(it.toInt() and 0xFF) }
    }

    fun headSign(
        path: String,
        token: String,
        timestamp: String,
        version: String = VERSION,
    ): String {
        val raw = "appSecret=$APP_SECRET&channel=$CHANNEL&timestamp=$timestamp" +
            "&token=$token&version=$version&$path"
        return sha256Hex(raw)
    }
}

/**
 * 胖乖生活接口客户端。
 *
 * 只负责协议请求；登录态按 token 参数传入，不在本类落盘。
 * 设备启动沿用社区客户端验证过的「SKU → 设备详情 → 后付开通 → 位置预检 →
 * 解锁 → 等待同步 → 后付建单 → 订单详情」顺序。启动会真实操作设备，调用方必须
 * 先让用户明确确认。
 */
class PangguaiClient(
    private val deviceId: String,
    private val http: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(20, TimeUnit.SECONDS)
        .readTimeout(30, TimeUnit.SECONDS)
        .writeTimeout(20, TimeUnit.SECONDS)
        .build(),
) {
    private val baseUrl = "https://userapi.qiekj.com"

    fun sendCode(phone: String) {
        post(
            "/common/sms/sendCode",
            mapOf("phone" to phone, "template" to "reg"),
            token = null,
        )
    }

    /** 返回登录 token。 */
    fun login(phone: String, verify: String): String {
        val data = post(
            "/user/reg",
            mapOf("channel" to "android_app", "phone" to phone, "verify" to verify),
            token = null,
        ) as? JSONObject ?: throw PangguaiException("登录成功但未返回账号数据")
        val token = data.optString("token").ifBlank {
            data.optString("accessToken").ifBlank { data.optString("Authorization") }
        }
        if (token.isBlank()) throw PangguaiException("登录成功但未返回 token")
        return token
    }

    /** 登录后绑定账号上下文；失败不阻断后续只读查询。 */
    fun userHome(token: String): JSONObject? {
        return post("/user/userHome", emptyMap(), token) as? JSONObject
    }

    fun balance(token: String): PangguaiBalance {
        val data = post("/user/balance", emptyMap(), token) as? JSONObject
            ?: throw PangguaiException("未返回余额数据")
        return PangguaiBalance(
            tokenCoin = data.optString("tokenCoin"),
            integral = data.optString("integral"),
            integralAmount = data.optString("integralAmount"),
        )
    }

    fun latestDevices(token: String): List<PangguaiDevice> {
        val data = post(
            "/goods/latestUsed",
            mapOf("categoryCode" to "5"),
            token,
        )
        return parseDeviceList(data)
    }

    fun skus(token: String, goodsId: String): List<PangguaiSku> {
        val data = post("/goods/normal/skus", mapOf("goodsId" to goodsId), token)
        val array = when (data) {
            is JSONArray -> data
            is JSONObject -> firstArray(data, "list", "rows", "records")
            else -> null
        } ?: return emptyList()
        return buildList {
            for (i in 0 until array.length()) {
                val item = array.optJSONObject(i) ?: continue
                val skuId = item.optString("skuId")
                if (skuId.isNotBlank()) {
                    add(PangguaiSku(skuId, item.optString("skuName").ifBlank { item.optString("name") }))
                }
            }
        }
    }

    fun deviceDetail(token: String, goodsId: String): PangguaiDeviceDetail {
        val data = post("/goods/normal/details", mapOf("goodsId" to goodsId), token) as? JSONObject
            ?: throw PangguaiException("未返回设备详情")
        val supportRaw = data.opt("supportAppUserFinish")
        val support = when (supportRaw) {
            is Boolean -> supportRaw
            else -> supportRaw?.toString()?.toBooleanStrictOrNull()
        }
        return PangguaiDeviceDetail(
            imei = data.optString("imei"),
            supportAppUserFinish = support,
            shopId = data.optString("shopId"),
            orgId = data.optString("orgId"),
        )
    }

    fun checkUserRisk(token: String) {
        post("/userIntegral/checkUserIsRisk", emptyMap(), token)
    }

    fun enableAfterPay(token: String) {
        post("/payChannelRoute/addUserAfterPayChannel", mapOf("method" to "15"), token)
    }

    fun checkLocation(token: String, imei: String) {
        post(
            "/orderRisk/isCheckLocation",
            mapOf("categoryCode" to "04", "imei" to imei),
            token,
        )
    }

    fun unlockWater(
        token: String,
        skuId: String,
        promotions: String,
    ): PangguaiUnlock {
        val data = post(
            "/goods/water/unlock",
            mapOf("skuId" to skuId, "promotions" to promotions),
            token,
        ) as? JSONObject ?: throw PangguaiException("解锁成功但未返回订单信息")
        return PangguaiUnlock(
            msgId = data.optString("msgId"),
            orderNo = data.optString("orderNo"),
        )
    }

    /** 返回 null 表示服务端正常响应但暂无会话快照（`data=null`），不是错误。 */
    fun syncWater(token: String, skuId: String): PangguaiSync? {
        val data = post("/goods/water/sync", mapOf("skuId" to skuId), token) as? JSONObject
            ?: return null
        val workStatus = when (val v = data.opt("workStatus")) {
            is Number -> v.toInt()
            else -> v?.toString()?.toIntOrNull()
        }
        val sessionStatus = when (val v = data.opt("status")) {
            is Number -> v.toInt()
            else -> v?.toString()?.toIntOrNull()
        }
        return PangguaiSync(
            workStatus = workStatus,
            identify = data.optString("identify"),
            status = sessionStatus,
            amount = data.optString("amount"),
        )
    }

    fun createAfterPay(token: String, orderNo: String): PangguaiAfterPayResult {
        val data = post("/order/afterPay/creating", mapOf("orderNo" to orderNo), token) as? JSONObject
            ?: throw PangguaiException("未返回后付订单数据")
        val orderId = data.optString("orderId")
        if (orderId.isBlank()) throw PangguaiException("未返回订单 ID")
        return PangguaiAfterPayResult(
            orderId = orderId,
            orderNo = data.optString("orderNo").ifBlank { orderNo },
            orderStatus = data.optString("orderStatus"),
            payType = data.optString("payType"),
        )
    }

    /** 仅对支持 App 结束用水的机型调用；不支持时平台会返回 4072。 */
    fun endWater(token: String, goodsId: String) {
        post("/goods/endWater", mapOf("goodsId" to goodsId), token)
    }

    /** 后付确认，把订单从待支付推到已完成。data.code 为 "0" 表示成功。 */
    fun orderSync(token: String, orderNo: String, payType: String): Boolean {
        val data = post(
            "/order/sync",
            mapOf("orderNo" to orderNo, "payType" to payType),
            token,
        ) as? JSONObject ?: return false
        return data.optString("code").trim() == "0"
    }

    fun orderList(token: String, page: Int = 1, pageSize: Int = 20): List<PangguaiServerOrder> {
        val data = post(
            "/order/list",
            mapOf("page" to page.toString(), "pageSize" to pageSize.toString()),
            token,
        )
        val array = when (data) {
            is JSONArray -> data
            is JSONObject -> data.optJSONArray("items") ?: firstArray(data, "list", "rows", "records")
            else -> null
        } ?: return emptyList()
        return buildList {
            for (i in 0 until array.length()) {
                val item = array.optJSONObject(i) ?: continue
                val id = item.optString("id")
                val orderNo = item.optString("orderNo")
                if (id.isBlank() && orderNo.isBlank()) continue
                add(
                    PangguaiServerOrder(
                        id = id,
                        orderNo = orderNo,
                        machineName = item.optString("machineName"),
                        shopName = item.optString("shopName"),
                        markPrice = item.optString("markPrice"),
                        payPrice = item.optString("payPrice"),
                        createTime = item.optString("createTime"),
                        orderStatus = item.opt("orderStatus")?.toString()?.toIntOrNull(),
                    ),
                )
            }
        }
    }

    fun orderDetail(token: String, orderId: String, orderNo: String): PangguaiOrderResult {
        val data = post("/order/detail", mapOf("orderId" to orderId), token) as? JSONObject
            ?: throw PangguaiException("未返回订单详情")
        val items = data.optJSONArray("tradeOrderItem")
        val promotions = data.optJSONArray("promotionList")
        val originPrice = if (items != null && items.length() > 0) {
            items.optJSONObject(0)?.optString("originPrice").orEmpty()
        } else {
            ""
        }
        var ticketCost = ""
        var integralCost = ""
        val others = mutableListOf<String>()
        if (promotions != null) {
            for (i in 0 until promotions.length()) {
                val p = promotions.optJSONObject(i) ?: continue
                val type = p.optInt("promotionType", Int.MIN_VALUE)
                val amount = p.optString("discountAmount")
                when (type) {
                    4 -> ticketCost = amount
                    8 -> integralCost = amount
                    else -> if (amount.isNotBlank()) others.add("类型 $type：$amount")
                }
            }
        }
        return PangguaiOrderResult(
            orderNo = orderNo,
            orderId = orderId,
            originPrice = originPrice,
            ticketCost = ticketCost,
            integralCost = integralCost,
            otherPromotions = others,
            completedAt = System.currentTimeMillis(),
            realPrice = items?.optJSONObject(0)?.optString("realPrice")
                ?: data.optString("payPrice"),
            payTypeName = data.optString("payTypeName"),
            tokenCoinDiscount = data.optString("tokenCoinDiscount"),
        )
    }

    // ── 洗衣机（categoryCode=wash，协议参考 pangguai-ios / pangguai-ios 的 PGClient）──

    fun latestLaundryDevices(token: String): List<PangguaiLaundryDevice> {
        val data = post("/goods/latestUsed", mapOf("categoryCode" to "wash"), token)
        val array = when (data) {
            is JSONArray -> data
            is JSONObject -> firstArray(data, "list", "rows", "records", "goodsList")
            else -> null
        } ?: return emptyList()
        return buildList {
            for (i in 0 until array.length()) {
                val item = array.optJSONObject(i) ?: continue
                val goodsId = item.optString("goodsId").ifBlank { item.optString("id") }
                if (goodsId.isBlank()) continue
                add(
                    PangguaiLaundryDevice(
                        goodsId = goodsId,
                        name = item.optString("name").ifBlank {
                            item.optString("goodsName").ifBlank { "未命名洗衣机" }
                        },
                        orgName = item.optString("orgName"),
                        workStatus = item.opt("workStatus")?.toString()?.toIntOrNull(),
                    ),
                )
            }
        }
    }

    fun scanDevice(token: String, raw: String): PangguaiScanResult {
        val fields = PangguaiLaundryScan.fields(raw)
        if (fields.isEmpty()) throw PangguaiException("没有识别到机器码")
        val data = post("/goods/scan/v2", fields, token) as? JSONObject
            ?: throw PangguaiException("扫码没有返回设备")
        val goodsId = data.optString("id").ifBlank { data.optString("goodsId") }
        if (goodsId.isBlank()) throw PangguaiException("机器码没有对应到设备")
        return PangguaiScanResult(
            goodsId = goodsId,
            categoryName = data.optString("categoryName"),
            shopId = data.optString("shopId"),
            name = data.optString("name"),
        )
    }

    fun laundryDetail(token: String, goodsId: String): PangguaiLaundryDetail {
        val data = post("/goods/normal/details", mapOf("goodsId" to goodsId), token) as? JSONObject
            ?: throw PangguaiException("未返回洗衣机详情")
        val payTypes = buildList {
            val array = data.optJSONArray("payTypes") ?: JSONArray()
            for (i in 0 until array.length()) {
                array.opt(i)?.toString()?.toIntOrNull()?.let { add(it) }
            }
        }
        return PangguaiLaundryDetail(
            goodsId = data.optString("goodsId").ifBlank { goodsId },
            name = data.optString("name"),
            orgName = data.optString("orgName"),
            orgId = data.optString("orgId"),
            shopId = data.optString("shopId"),
            categoryCode = data.optString("categoryCode"),
            brandName = data.optString("brandName"),
            soldState = data.optString("soldState").toIntOrNull() ?: 0,
            serviceTelephone = data.optString("serviceTelephone"),
            imei = data.optString("imei"),
            deviceId = data.optString("deviceId"),
            payTypes = payTypes,
            deviceErrorCode = data.optString("deviceErrorCode"),
            deviceErrorMsg = data.optString("deviceErrorMsg"),
            announcement = data.optString("announcementContent"),
        )
    }

    fun laundrySkus(token: String, goodsId: String): List<PangguaiLaundrySku> {
        val data = post("/goods/normal/skus", mapOf("goodsId" to goodsId), token)
        val array = when (data) {
            is JSONArray -> data
            is JSONObject -> firstArray(data, "list", "rows", "records")
            else -> null
        } ?: return emptyList()
        return buildList {
            for (i in 0 until array.length()) {
                val item = array.optJSONObject(i) ?: continue
                val skuId = item.optString("skuId")
                if (skuId.isBlank()) continue
                add(
                    PangguaiLaundrySku(
                        skuId = skuId,
                        name = item.optString("name").ifBlank { item.optString("skuName") },
                        feature = item.optString("feature"),
                        price = item.optString("price"),
                        unit = item.optString("unit"),
                        stockState = item.optString("stockState").toIntOrNull() ?: 0,
                    ),
                )
            }
        }
    }

    fun availablePayTypes(token: String, detail: PangguaiLaundryDetail): List<PangguaiPayOption> {
        val data = post(
            "/pay/ticket/getAvailablePayTypeList",
            mapOf(
                "goodsId" to detail.goodsId,
                "shopId" to detail.shopId,
                "orgId" to detail.orgId,
                "imei" to detail.deviceId.ifBlank { detail.imei },
                "categoryCode" to detail.categoryCode.ifBlank { "wash" },
            ),
            token,
        )
        val array = when (data) {
            is JSONArray -> data
            is JSONObject -> firstArray(data, "list", "rows", "records", "payTypeList")
            else -> null
        } ?: return emptyList()
        return buildList {
            for (i in 0 until array.length()) {
                val item = array.optJSONObject(i) ?: continue
                val type = item.optString("payType").toIntOrNull()
                    ?: item.optString("type").toIntOrNull() ?: continue
                add(
                    PangguaiPayOption(
                        type = type,
                        name = item.optString("payTypeName"),
                        isDefault = item.optString("defaultFlag") == "1",
                    ),
                )
            }
        }
    }

    fun createLaundryTrade(
        token: String,
        detail: PangguaiLaundryDetail,
        skuId: String,
    ): String {
        val promotions = "[{\"assetId\":\"0\",\"oldPromotionId\":\"3482\"," +
            "\"orgId\":\"${detail.orgId}\",\"promotionId\":\"0\",\"promotionType\":\"4\"}]"
        val items = "[{\"amount\":\"1\",\"goodsId\":\"${detail.goodsId}\",\"num\":\"1\"," +
            "\"skuId\":\"$skuId\",\"soldType\":\"1\"}]"
        val data = post(
            "/trade/create",
            mapOf("promotions" to promotions, "items" to items),
            token,
        ) as? JSONObject ?: throw PangguaiException("下单没有返回订单号")
        val orderId = data.optString("orderId").ifBlank { data.optString("tradeNo") }
        if (orderId.isBlank()) throw PangguaiException("下单没有返回订单号")
        return orderId
    }

    fun prePay(token: String, orderNo: String, payType: Int): PangguaiPrepay {
        val data = post(
            "/pay/unify/prePay",
            mapOf("orderNo" to orderNo, "payType" to payType.toString()),
            token,
        )
        val objectData = data as? JSONObject
        val param = PangguaiLaundryPay.extractParam(data)
        val payTypeList = buildList {
            val array = objectData?.optJSONArray("payTypeList")
            if (array != null) {
                for (i in 0 until array.length()) {
                    array.opt(i)?.toString()?.toIntOrNull()?.let { add(it) }
                }
            }
        }
        return PangguaiPrepay(
            payType = payType,
            param = param,
            payTypeList = payTypeList,
            emptyReason = if (param.isBlank()) {
                if (payTypeList.isNotEmpty()) {
                    "该支付方式未开通，可用：${payTypeList.joinToString("/") { payTitle(it) }}"
                } else {
                    "官方没有返回支付串，请换支付方式或到官方 App 查看"
                }
            } else {
                ""
            },
        )
    }

    fun walletPay(token: String, orderNo: String): Boolean {
        post("/pay/unify/pay", mapOf("orderNo" to orderNo, "payType" to "2"), token)
        return true
    }

    fun laundryPayStatus(token: String, orderNo: String, payType: Int): Boolean {
        val data = post(
            "/order/pay_status",
            mapOf("orderNo" to orderNo, "payType" to payType.toString()),
            token,
        )
        return when (data) {
            is Boolean -> data
            is JSONObject -> data.optBoolean("payStatus", data.optBoolean("status", false)) ||
                data.optString("payStatus") == "true"
            else -> data?.toString()?.toBooleanStrictOrNull() ?: false
        }
    }

    fun cancelOrder(token: String, orderId: String) {
        post("/order/cancel", mapOf("orderId" to orderId), token)
    }

    private fun parseDeviceList(data: Any?): List<PangguaiDevice> {
        val array = when (data) {
            is JSONArray -> data
            is JSONObject -> firstArray(data, "list", "rows", "records", "goodsList")
            else -> null
        } ?: return emptyList()
        val result = mutableListOf<PangguaiDevice>()
        for (i in 0 until array.length()) {
            val item = array.optJSONObject(i) ?: continue
            val goodsId = item.optString("goodsId")
            val id = item.optString("id")
            if (goodsId.isBlank() && id.isBlank()) continue
            result.add(
                PangguaiDevice(
                    goodsId = goodsId,
                    id = id,
                    goodsName = item.optString("goodsName").ifBlank { "未命名设备" },
                ),
            )
        }
        return result
    }

    private fun firstArray(obj: JSONObject, vararg keys: String): JSONArray? {
        for (key in keys) {
            obj.optJSONArray(key)?.let { return it }
        }
        return null
    }

    private fun post(
        path: String,
        fields: Map<String, String>,
        token: String?,
    ): Any? {
        val timestamp = System.currentTimeMillis().toString()
        val tokenValue = token.orEmpty()
        val sign = PangguaiSign.headSign(path, tokenValue, timestamp)
        val bodyBuilder = FormBody.Builder()
        fields.forEach { (key, value) -> bodyBuilder.add(key, value) }
        if (!token.isNullOrBlank() && !fields.containsKey("token")) {
            bodyBuilder.add("token", token)
        }
        val request = Request.Builder()
            .url(baseUrl + path)
            .header("Authorization", tokenValue)
            .header("Version", PangguaiSign.VERSION)
            .header("channel", PangguaiSign.CHANNEL)
            .header("phoneBrand", "Redmi")
            .header("deviceId", deviceId)
            .header("timestamp", timestamp)
            .header("sign", sign)
            .header("User-Agent", PangguaiSign.USER_AGENT)
            .header("Content-Type", "application/x-www-form-urlencoded;charset=UTF-8")
            .post(bodyBuilder.build())
            .build()

        http.newCall(request).execute().use { response ->
            val text = response.body?.string().orEmpty()
            if (response.code == 401) {
                throw PangguaiUnauthorizedException("登录态已失效")
            }
            val json = runCatching { JSONObject(text) }.getOrElse {
                throw PangguaiException(
                    if (text.isBlank()) "服务返回为空（HTTP ${response.code}）"
                    else "服务返回无法解析（HTTP ${response.code}）",
                )
            }
            val code = json.opt("code")?.toString()?.toIntOrNull() ?: -1
            val message = json.optString("msg").ifBlank { json.optString("message") }
            if (code == 2 || code == 401) {
                throw PangguaiUnauthorizedException(message.ifBlank { "登录态已失效" })
            }
            if (!response.isSuccessful) {
                throw PangguaiException(message.ifBlank { "请求失败（HTTP ${response.code}）" })
            }
            if (code != 0 && code != 200) {
                throw PangguaiBusinessException(
                    message = message.ifBlank { "请求失败（code=$code）" },
                    code = code,
                    data = json.optJSONObject("data"),
                )
            }
            return json.opt("data")
        }
    }

}
