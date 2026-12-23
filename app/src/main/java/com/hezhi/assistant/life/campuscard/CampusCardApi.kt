package com.hezhi.assistant.life.campuscard

import com.hezhi.assistant.life.wechat.CampusCardWebPages
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONObject
import java.util.concurrent.TimeUnit

data class CampusCardUser(
    val token: String,
    val workNo: String,
    val userName: String,
)

class CampusCardApiException(
    val code: Int,
    message: String,
) : Exception(message)

/**
 * 银通物联一卡通付款码接口（与 etslinkh5.etslink.net 的 H5 使用同一套接口）。
 *
 * - 登录：POST /user/loginWithOpenId
 * - 状态：POST /user/getUserInfo（data.status == 0 才可以使用校园码）
 * - 取码：POST /user/schoolcode（data.code_info 为 data:image/jpeg;base64 图片）
 *
 * 请求体外层固定带 appid / from / data / token。本类只保存当前调用的 token，
 * 不持久化密码，也不会打印账号、密码或 token。
 */
object CampusCardApi {
    private const val BASE_URL = "https://api.etslink.net/api"
    private const val APP_ID = "a5314c58c7e042e1be30a79ebdf41c2c"
    private const val FROM = "4"
    private const val REFERER =
        "https://etslinkh5.etslink.net/User_login?school_no=${CampusCardWebPages.SCHOOL_NO}"
    private val SUCCESS_CODES = setOf("200", "0", "000000")
    private val JSON = "application/json;charset=UTF-8".toMediaType()

    private val http = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(25, TimeUnit.SECONDS)
        .writeTimeout(15, TimeUnit.SECONDS)
        .build()

    fun login(account: String, password: String): CampusCardUser {
        val data = JSONObject()
            .put("userId", JSONObject.NULL)
            .put("school_no", CampusCardWebPages.SCHOOL_NO)
            .put("work_no", account)
            .put("password", password)
            .put("openid", JSONObject.NULL)
        val response = request("/user/loginWithOpenId", data, token = "")
        val dataObject = response.optJSONObject("data")
            ?: throw CampusCardApiException(-1, "登录返回数据为空")
        val token = dataObject.optString("token")
        if (token.isBlank()) {
            throw CampusCardApiException(-1, "登录成功但未返回登录凭证")
        }
        return CampusCardUser(
            token = token,
            workNo = dataObject.optString("work_no").ifBlank { account },
            userName = dataObject.optString("user_name"),
        )
    }

    fun fetchUserStatus(token: String): Int {
        val response = request("/user/getUserInfo", JSONObject(), token)
        return response.optJSONObject("data")?.optInt("status", 0) ?: 0
    }

    fun fetchSchoolCode(token: String): String {
        val response = request("/user/schoolcode", JSONObject(), token)
        val codeInfo = response.optJSONObject("data")?.optString("code_info").orEmpty()
        if (codeInfo.isBlank()) {
            throw CampusCardApiException(-1, "未获取到付款码")
        }
        return codeInfo
    }

    private fun request(path: String, data: JSONObject, token: String): JSONObject {
        val payload = JSONObject()
            .put("appid", APP_ID)
            .put("from", FROM)
            .put("data", data)
            .put("token", token)
        val request = Request.Builder()
            .url(BASE_URL + path)
            .header("Accept", "application/json, text/plain, */*")
            .header("Origin", "https://etslinkh5.etslink.net")
            .header("Referer", REFERER)
            .header(
                "User-Agent",
                "Mozilla/5.0 (Linux; Android 14) AppleWebKit/537.36 (KHTML, like Gecko) Mobile Safari/537.36",
            )
            .post(payload.toString().toRequestBody(JSON))
            .build()

        http.newCall(request).execute().use { response ->
            val raw = response.body?.string().orEmpty()
            val parsed = runCatching { JSONObject(raw) }.getOrNull()
            if (!response.isSuccessful) {
                val code = parsed?.optInt("code", response.code) ?: response.code
                val message = parsed?.optString("msg").orEmpty()
                    .ifBlank { "HTTP ${response.code}" }
                throw CampusCardApiException(code, message)
            }
            val obj = parsed ?: throw CampusCardApiException(-1, "服务器返回格式不正确")
            val code = obj.opt("code")?.toString() ?: ""
            if (code !in SUCCESS_CODES) {
                throw CampusCardApiException(
                    obj.optInt("code", -1),
                    obj.optString("msg").ifBlank { "请求失败（code=$code）" },
                )
            }
            return obj
        }
    }
}
