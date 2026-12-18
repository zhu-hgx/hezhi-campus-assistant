package com.hezhi.assistant.academic

import android.content.Context
import com.hezhi.assistant.life.SecureSessionStore
import okhttp3.Cookie
import okhttp3.CookieJar
import okhttp3.HttpUrl
import org.json.JSONArray
import org.json.JSONObject
import java.security.MessageDigest
import java.security.SecureRandom

/**
 * 直连教务的本地会话存储。
 *
 * 学号、密码和登录后的 WebVPN/CAS Cookie 通过 Android Keystore 加密保存，
 * 用于自动登录与下次预填；可在清除教务登录会话时一并删除。
 */
interface AcademicDirectSession {
    fun account(): String
    fun saveAccount(account: String)
    fun password(): String
    fun savePassword(password: String)
    fun clearPassword()
    fun loadCookies(): List<Cookie>
    fun saveCookies(cookies: List<Cookie>)
    fun markAuthenticated()
    fun clearAuthenticated()
    fun hasSession(): Boolean
    fun clearSession()
}

class AcademicDirectStore(context: Context) : AcademicDirectSession {
    private val prefs = SecureSessionStore(context.applicationContext, "academic_direct_session")

    override fun account(): String = prefs.get(KEY_ACCOUNT).orEmpty()

    override fun saveAccount(account: String) {
        prefs.put(KEY_ACCOUNT, account.trim())
    }

    override fun password(): String = prefs.get(KEY_PASSWORD).orEmpty()

    override fun savePassword(password: String) {
        prefs.put(KEY_PASSWORD, password)
    }

    override fun clearPassword() {
        prefs.put(KEY_PASSWORD, null)
    }

    override fun loadCookies(): List<Cookie> {
        val raw = prefs.get(KEY_COOKIES) ?: return emptyList()
        val arr = runCatching { JSONArray(raw) }.getOrNull() ?: return emptyList()
        return buildList {
            for (i in 0 until arr.length()) {
                arr.optJSONObject(i)?.let { obj -> cookieFromJson(obj)?.let { add(it) } }
            }
        }
    }

    override fun saveCookies(cookies: List<Cookie>) {
        if (cookies.isEmpty()) {
            prefs.put(KEY_COOKIES, null)
            return
        }
        val arr = JSONArray()
        cookies.forEach { arr.put(cookieToJson(it)) }
        prefs.put(KEY_COOKIES, arr.toString())
    }

    override fun markAuthenticated() {
        prefs.put(KEY_AUTHENTICATED, "1")
    }

    override fun clearAuthenticated() {
        prefs.put(KEY_AUTHENTICATED, null)
    }

    override fun hasSession(): Boolean {
        if (prefs.get(KEY_AUTHENTICATED) != "1") return false
        val now = System.currentTimeMillis()
        return loadCookies().any { it.expiresAt > now }
    }

    /** 清除 Cookie 与会话标记，但保留学号，方便下次预填。 */
    override fun clearSession() {
        prefs.put(KEY_COOKIES, null)
        prefs.put(KEY_AUTHENTICATED, null)
    }

    private fun cookieToJson(c: Cookie): JSONObject = JSONObject().apply {
        put("name", c.name)
        put("value", c.value)
        put("domain", c.domain)
        put("path", c.path)
        put("expiresAt", c.expiresAt)
        put("secure", c.secure)
        put("httpOnly", c.httpOnly)
        put("hostOnly", c.hostOnly)
    }

    private fun cookieFromJson(o: JSONObject): Cookie? = runCatching {
        val builder = Cookie.Builder()
            .name(o.getString("name"))
            .value(o.getString("value"))
            .path(o.optString("path", "/"))
        if (o.optBoolean("hostOnly", false)) {
            builder.hostOnlyDomain(o.getString("domain"))
        } else {
            builder.domain(o.getString("domain"))
        }
        if (o.optBoolean("secure", false)) builder.secure()
        if (o.optBoolean("httpOnly", false)) builder.httpOnly()
        val expiresAt = o.optLong("expiresAt", Long.MAX_VALUE)
        if (expiresAt < Long.MAX_VALUE) builder.expiresAt(expiresAt)
        builder.build()
    }.getOrNull()

    private companion object {
        const val KEY_ACCOUNT = "account"
        const val KEY_PASSWORD = "password"
        const val KEY_COOKIES = "cookies"
        const val KEY_AUTHENTICATED = "authenticated"
    }
}

/** OkHttp CookieJar backed by [AcademicDirectStore]. */
class AcademicDirectCookieJar(private val store: AcademicDirectSession) : CookieJar {
    private val cookies = mutableListOf<Cookie>()
    private var loaded = false

    @Synchronized
    private fun ensureLoaded() {
        if (!loaded) {
            cookies += store.loadCookies()
            loaded = true
        }
    }

    @Synchronized
    override fun saveFromResponse(url: HttpUrl, cookies: List<Cookie>) {
        ensureLoaded()
        val now = System.currentTimeMillis()
        val merged = this.cookies.filter { it.expiresAt > now }.toMutableList()
        cookies.forEach { incoming ->
            merged.removeAll {
                it.name == incoming.name && it.domain == incoming.domain && it.path == incoming.path
            }
            if (incoming.expiresAt > now) merged += incoming
        }
        this.cookies.clear()
        this.cookies += merged
        store.saveCookies(merged)
    }

    @Synchronized
    override fun loadForRequest(url: HttpUrl): List<Cookie> {
        ensureLoaded()
        val now = System.currentTimeMillis()
        return cookies.filter { it.matches(url) && it.expiresAt > now }
    }

    @Synchronized
    fun clearSession() {
        cookies.clear()
        loaded = true
        store.clearSession()
    }
}

/**
 * 学校登录页的密码散列与学期映射。
 *
 * 学校 CAS 的 hex_md5 会在标准 MD5 的第 6 位后插入 6 个随机字符，实际提交的是
 * 38 位字符串，服务端会按固定位置去掉随机段。该实现同时按浏览器 MD5 的字符
 * 规则（每个 UTF-16 字符取低 8 位）计算，避免纯 ASCII 密码之外的差异。
 */
object AcademicDirectProtocol {
    private const val NOISE_ALPHABET = "abcdefhijkmnprstwxyz123456789"
    private val random = SecureRandom()

    fun termValue(year: Int, term: Int): String? = when (term) {
        1 -> "$year:AUTUMN_TERM"
        2 -> "$year:SPRING_TERM"
        else -> null
    }

    fun passwordField(password: String, noise: String = randomNoise()): String {
        require(noise.length == 6) { "noise must be 6 chars" }
        val hash = jsMd5Hex(password)
        return hash.substring(0, 6) + noise + hash.substring(6)
    }

    fun jsMd5Hex(value: String): String {
        val bytes = ByteArray(value.length) { index ->
            (value[index].code and 0xFF).toByte()
        }
        val digest = MessageDigest.getInstance("MD5").digest(bytes)
        return digest.joinToString("") { "%02x".format(it.toInt() and 0xFF) }
    }

    private fun randomNoise(): String = buildString {
        repeat(6) {
            append(NOISE_ALPHABET[random.nextInt(NOISE_ALPHABET.length)])
        }
    }
}
