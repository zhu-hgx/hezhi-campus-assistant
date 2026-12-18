package com.hezhi.assistant.life.yunsport

import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import org.json.JSONTokener
import java.util.Base64
import java.util.Locale
import java.util.UUID
import java.util.concurrent.TimeUnit

open class YunSportException(message: String) : Exception(message)
class YunSportUnauthorizedException(message: String) : YunSportException(message)

/**
 * 云运动只读客户端（学校固定为合肥职业技术学院，schoolId=122）。
 *
 * 仅实现登录、目标、学期、跑步记录、个人汇总和成绩查询。
 * 该类没有 start/split/finish 方法，避免误把只读查询扩展成提交接口。
 */
class YunSportClient(
    private val deviceId: String,
    private val http: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(20, TimeUnit.SECONDS)
        .readTimeout(30, TimeUnit.SECONDS)
        .writeTimeout(20, TimeUnit.SECONDS)
        .build(),
) {
    var token: String? = null

    fun login(userName: String, password: String): String {
        val payload = JSONObject()
            .put("userName", userName)
            .put("password", password)
            .put("schoolId", YunSportProtocol.SCHOOL_ID)
            .put("type", "1")
        val data = post("/login/appLogin", payload) as? JSONObject
            ?: throw YunSportException("登录成功但未返回账号数据")
        val value = data.optString("token")
        if (value.isBlank()) throw YunSportException("登录成功但未返回 token")
        token = value
        return value
    }

    fun fetchHome(): YunSportHome = YunSportParser.parseHome(post("/run/getHomeRunInfo", ""))

    fun fetchTerms(): List<YunSportTerm> =
        YunSportParser.parseTerms(post("/run/listXnYearXqByStudentId", ""))

    fun fetchRecords(tableName: String): YunSportTermSummary {
        val payload = JSONObject().put("tableName", tableName)
        return YunSportParser.parseTermSummary(post("/run/crsReocordInfoList", payload))
    }

    fun fetchSummary(): List<YunSportRow> =
        YunSportParser.flattenRows(post("/run/myInfoCrsRunInfo", ""))

    fun fetchScores(): List<YunSportRow> =
        YunSportParser.flattenRows(post("/score/list", JSONObject()))

    /** 列表接口的配速/时长可能是 0，详情接口才有开始时间与真实时长。 */
    fun fetchRecordDetail(tableName: String, id: String): YunSportRecord {
        val payload = JSONObject().put("id", id).put("tableName", tableName)
        val data = post("/run/crsReocordInfo", payload) as? JSONObject
            ?: throw YunSportException("记录详情返回为空")
        return YunSportParser.parseRecord(data)
    }

    fun fetchRankNames(): List<YunSportRankName> =
        YunSportParser.parseRankNames(post("/run/getRankNameList", ""))

    fun fetchRank(rankName: String): YunSportRankBoard {
        val payload = if (rankName.isBlank()) "" else JSONObject().put("rankName", rankName)
        return YunSportParser.parseRankBoard(post("/run/getRank", payload), rankName.ifBlank { "排行榜" })
    }

    fun fetchRankLegacy(rankName: String): YunSportRankBoard {
        val payload = if (rankName.isBlank()) "" else JSONObject().put("rankName", rankName)
        return YunSportParser.parseRankBoard(post("/run/rank", payload), rankName.ifBlank { "排行榜" })
    }

    private fun post(path: String, payload: Any?): Any? {
        val contentText = when (payload) {
            null -> ""
            is String -> payload
            else -> payload.toString()
        }
        val content = if (contentText.isEmpty()) "" else {
            val cipher = YunSportCrypto.encrypt(contentText.toByteArray(Charsets.UTF_8))
            Base64.getEncoder().encodeToString(cipher)
        }
        val body = JSONObject()
            .put("cipherKey", YunSportProtocol.CIPHER_KEY)
            .put("content", content)
            .toString()
            .toRequestBody("application/json".toMediaType())

        val utc = (System.currentTimeMillis() / 1000).toString()
        val uuid = UUID.randomUUID().toString().uppercase(Locale.ROOT)
        val currentToken = token.orEmpty()
        val request = Request.Builder()
            .url(YunSportProtocol.BASE_URL + path.trimStart('/'))
            .header("deviceid", deviceId)
            .header("user-agent", YunSportProtocol.USER_AGENT)
            .header("sysversion", YunSportProtocol.SYS_VERSION)
            .header("version", YunSportProtocol.VERSION)
            .header("isapp", "app")
            .header("token", currentToken)
            .header("devicename", YunSportProtocol.DEVICE_NAME)
            .header("platform", YunSportProtocol.PLATFORM)
            .header("uuid", uuid)
            .header("sign", YunSportProtocol.md5Sign(utc, uuid))
            .header("utc", utc)
            .header("Accept", "*/*")
            .post(body)
            .build()

        http.newCall(request).execute().use { response ->
            if (response.code == 401) throw YunSportUnauthorizedException("登录态已失效")
            val raw = response.body?.bytes()
                ?: throw YunSportException("服务返回为空（HTTP ${response.code}）")
            if (!response.isSuccessful) {
                throw YunSportException("请求失败（HTTP ${response.code}）")
            }
            val decoded = decodeValue(raw)
            val obj = decoded as? JSONObject
                ?: throw YunSportException("服务返回结构异常")
            val code = obj.opt("code")?.toString()?.toIntOrNull() ?: -1
            val message = obj.optString("msg").ifBlank { obj.optString("message") }
            if (code == 401 || (message.contains("认证失败") && code != 200)) {
                throw YunSportUnauthorizedException(message.ifBlank { "登录态已失效" })
            }
            if (code != 200) {
                throw YunSportException(message.ifBlank { "云运动请求失败（code=$code）" })
            }
            return obj.opt("data")
        }
    }

    /** 响应可能是明文 JSON、JSON 字符串内的 base64 密文，或密文解压后的 JSON。 */
    private fun decodeValue(raw: ByteArray): Any? {
        val bytes = if (YunSportCrypto.isGzip(raw)) YunSportCrypto.gunzip(raw) else raw
        val text = bytes.toString(Charsets.UTF_8).trim()
        when {
            text.startsWith("{") -> return JSONObject(text)
            text.startsWith("[") -> return JSONArray(text)
        }
        val encoded = if (text.startsWith("\"")) {
            runCatching { JSONTokener(text).nextValue() as? String }.getOrNull()
                ?: text.trim('"')
        } else {
            text.trim('"')
        }
        val plain = YunSportCrypto.decryptEnvelopeContent(encoded)
        val plainText = plain.toString(Charsets.UTF_8)
        return JSONTokener(plainText).nextValue()
    }
}
