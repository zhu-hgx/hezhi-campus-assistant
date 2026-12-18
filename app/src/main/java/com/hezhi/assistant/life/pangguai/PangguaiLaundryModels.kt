package com.hezhi.assistant.life.pangguai

import java.net.URLDecoder
import java.net.URLEncoder

data class PangguaiLaundryDevice(
    val goodsId: String,
    val name: String,
    val orgName: String,
    val workStatus: Int?,
)

data class PangguaiLaundryDetail(
    val goodsId: String = "",
    val name: String = "",
    val orgName: String = "",
    val orgId: String = "",
    val shopId: String = "",
    val categoryCode: String = "",
    val brandName: String = "",
    val soldState: Int = 0,
    val serviceTelephone: String = "",
    val imei: String = "",
    val deviceId: String = "",
    val payTypes: List<Int> = emptyList(),
    val deviceErrorCode: String = "",
    val deviceErrorMsg: String = "",
    val announcement: String = "",
) {
    val subtitle: String
        get() = listOf(orgName, brandName).filter { it.isNotBlank() }.joinToString(" · ")
    val disabled: Boolean get() = soldState != 1
    val hasDeviceError: Boolean
        get() = deviceErrorMsg.isNotBlank() ||
            (deviceErrorCode.isNotBlank() && deviceErrorCode != "0" && deviceErrorCode.lowercase() != "null")
    val errorText: String
        get() = deviceErrorMsg.ifBlank {
            if (hasDeviceError) "设备异常（故障码 $deviceErrorCode），请联系商家" else ""
        }
}

data class PangguaiLaundrySku(
    val skuId: String,
    val name: String,
    val feature: String,
    val price: String,
    val unit: String,
    val stockState: Int,
) {
    val available: Boolean get() = stockState == 0 || stockState == 1
    val priceText: String get() = if (price.isBlank()) "—" else "¥$price"
}

data class PangguaiPayOption(
    val type: Int,
    val name: String,
    val isDefault: Boolean,
) {
    val title: String
        get() = name.ifBlank { payTitle(type) }
}

data class PangguaiPrepay(
    val payType: Int,
    val param: String,
    val payTypeList: List<Int>,
    val emptyReason: String = "",
)

data class PangguaiScanResult(
    val goodsId: String,
    val categoryName: String,
    val shopId: String,
    val name: String,
)

fun payTitle(type: Int): String = when (type) {
    2 -> "余额支付"
    13, 15 -> "支付宝"
    24 -> "银联云闪付"
    31, 32 -> "微信支付"
    else -> "支付方式 $type"
}

object PangguaiLaundryScan {
    private val allowed = setOf("NQT", "COMPANY", "COMMUNICATETYPE", "VER", "KEEPUSING")

    fun fields(raw: String): Map<String, String> {
        val text = raw.trim()
        val result = linkedMapOf<String, String>()
        val query = if (text.startsWith("http", ignoreCase = true)) {
            text.substringAfter("?", "")
        } else {
            text
        }
        for (pair in query.split("&", "?", ";", " ")) {
            val key = pair.substringBefore("=", "").trim()
            val value = pair.substringAfter("=", "").trim()
            if (key.isBlank() || value.isBlank()) continue
            val upper = key.uppercase()
            if (upper in allowed && upper !in result) {
                result[upper] = URLDecoder.decode(value, "UTF-8")
            }
        }
        if ("NQT" !in result && text.isNotBlank() && !text.startsWith("http", ignoreCase = true)) {
            return mapOf("NQT" to text)
        }
        return result
    }

    fun machineCode(raw: String): String = fields(raw)["NQT"].orEmpty()
}

object PangguaiLaundryPay {
    private val payParamKeys = listOf(
        "prepayParam", "payParam", "payParams", "payInfo", "payInfoStr", "payInfoJson",
        "orderString", "orderStr", "prepayString", "payParamStr", "payData", "payContent",
        "mweb_url", "mwebUrl", "h5_url", "h5Url", "code_url", "codeUrl", "payUrl", "pay_url",
    )

    fun alipayQrContent(param: String): String {
        if (param.startsWith("alipays://", ignoreCase = true)) return param
        return "alipays://platformapi/startapp?appId=20000125&orderSuffix=" +
            URLEncoder.encode(param, "UTF-8")
    }

    /** 尽量从微信支付串里找出可直接扫的链接；找不到就原样返回。 */
    fun wechatQrContent(param: String): String {
        if (param.startsWith("weixin://", ignoreCase = true) ||
            param.startsWith("http://", ignoreCase = true) ||
            param.startsWith("https://", ignoreCase = true)
        ) return param
        val normalized = param.replace("\\/", "/")
        val fields = payFields(normalized)
        for (key in listOf("code_url", "mweb_url", "h5_url", "codeUrl", "mwebUrl", "h5Url")) {
            val value = fields[key].orEmpty()
            if (value.isNotBlank()) return value
        }
        return normalized
    }

    fun payFields(raw: String): Map<String, String> {
        val result = linkedMapOf<String, String>()
        val normalized = raw.replace("\\/", "/")
        val json = runCatching { org.json.JSONObject(normalized) }.getOrNull()
        if (json != null) {
            for (key in json.keys()) {
                val value = json.opt(key)?.toString().orEmpty()
                if (value.isNotBlank()) result[key] = value
            }
            return result
        }
        for (pair in normalized.split("&", ";", ",")) {
            val key = pair.substringBefore("=", "").trim().trim('"', '{', '}')
            val value = pair.substringAfter("=", "").trim().trim('"', '}')
            if (key.isNotBlank() && value.isNotBlank() && key.length < 40) {
                result[key] = runCatching { URLDecoder.decode(value, "UTF-8") }.getOrDefault(value)
            }
        }
        return result
    }

    fun wechatScheme(param: String): String? {
        val fields = payFields(param)
        val packageValue = fields["package"] ?: fields["packageValue"] ?: ""
        var prepay = fields["prepayid"] ?: fields["prepayId"] ?: fields["prepay_id"] ?: ""
        if (prepay.isBlank() && packageValue.startsWith("prepay_id=")) {
            prepay = packageValue.removePrefix("prepay_id=")
        }
        val sign = fields["sign"] ?: fields["paySign"] ?: fields["pay_sign"] ?: ""
        if (prepay.isBlank() || sign.isBlank()) return null
        val appid = fields["appid"] ?: fields["appId"] ?: fields["app_id"] ?: "wxd1eab8ed00ec3c5b"
        val nonce = fields["noncestr"] ?: fields["nonceStr"] ?: fields["nonce_str"] ?: ""
        val stamp = fields["timestamp"] ?: fields["timeStamp"] ?: fields["time_stamp"] ?: ""
        val partner = fields["partnerid"] ?: fields["partnerId"] ?: fields["mch_id"] ?: ""
        val pkg = packageValue.ifBlank { "Sign=WXPay" }
        val query = listOf(
            "appid" to appid,
            "noncestr" to nonce,
            "package" to pkg,
            "prepayid" to prepay,
            "timestamp" to stamp,
            "sign" to sign,
            "partnerid" to partner,
        ).filter { it.second.isNotBlank() }
            .joinToString("&") { "${it.first}=${URLEncoder.encode(it.second, "UTF-8")}" }
        return "weixin://wap/pay?$query"
    }

    fun extractParam(value: Any?): String {
        if (value == null) return ""
        if (value is String) return value.trim().takeIf { it.isNotEmpty() && it != "111111" }.orEmpty()
        if (value is org.json.JSONArray) {
            for (i in 0 until value.length()) {
                val found = extractParam(value.opt(i))
                if (found.isNotBlank()) return found
            }
            return ""
        }
        if (value is org.json.JSONObject) {
            for (key in payParamKeys) {
                if (value.has(key)) {
                    val found = extractParam(value.opt(key))
                    if (found.isNotBlank()) return found
                }
            }
            for (key in value.keys()) {
                val item = value.opt(key)
                if (item is org.json.JSONObject || item is org.json.JSONArray) {
                    val found = extractParam(item)
                    if (found.isNotBlank()) return found
                }
            }
        }
        return ""
    }
}
