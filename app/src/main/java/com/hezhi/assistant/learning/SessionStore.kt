package com.hezhi.assistant.learning

import android.content.Context
import android.content.SharedPreferences
import android.webkit.CookieManager
import com.hezhi.assistant.data.LearningProfile
import okhttp3.Cookie
import okhttp3.CookieJar
import okhttp3.HttpUrl
import okhttp3.HttpUrl.Companion.toHttpUrl
import org.json.JSONArray
import org.json.JSONObject

/**
 * 学习通登录态的本机存储。
 *
 * - 只保存会话 Cookie 和展示用的姓名/学校，不保存账号密码；
 * - 所有 Cookie 都在应用私有 SharedPreferences 中，不上传到任何自建服务器；
 * - CookieJar 每次从内存中的 prefs 读取，WebView 登录完成后写入的 Cookie
 *   能立刻被 OkHttp 客户端看到。
 */
object SessionStore {
    const val MODE_NONE = "none"
    const val MODE_REAL = "real"
    const val MODE_DEMO = "demo"

    private const val PREFS = "hezhi_session"
    private const val KEY_COOKIES = "cookies"
    private const val KEY_MODE = "mode"
    private const val KEY_NAME = "profile_name"
    private const val KEY_SCHOOL = "profile_school"
    private const val KEY_LAST_SYNC = "last_sync"

    private var prefs: SharedPreferences? = null

    fun init(context: Context) {
        if (prefs == null) {
            prefs = context.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        }
    }

    private fun p(): SharedPreferences = prefs
        ?: error("SessionStore 尚未初始化（应在 Application.onCreate 调用 init）")

    fun mode(): String = p().getString(KEY_MODE, MODE_NONE) ?: MODE_NONE

    fun setMode(mode: String) {
        p().edit().putString(KEY_MODE, mode).apply()
    }

    fun profile(): LearningProfile? {
        val name = p().getString(KEY_NAME, null)
        if (name.isNullOrBlank()) return null
        return LearningProfile(name, p().getString(KEY_SCHOOL, "").orEmpty())
    }

    fun saveProfile(profile: LearningProfile) {
        p().edit()
            .putString(KEY_NAME, profile.name)
            .putString(KEY_SCHOOL, profile.school)
            .apply()
    }

    fun clearProfile() {
        p().edit().remove(KEY_NAME).remove(KEY_SCHOOL).apply()
    }

    fun saveCookies(cookies: List<Cookie>) {
        if (cookies.isEmpty()) return
        val now = System.currentTimeMillis()
        val existing = loadCookies().filter { it.expiresAt > now }.toMutableList()
        cookies.forEach { incoming ->
            if (incoming.expiresAt <= now) {
                existing.removeAll {
                    it.name == incoming.name && it.domain == incoming.domain && it.path == incoming.path
                }
            } else {
                existing.removeAll {
                    it.name == incoming.name && it.domain == incoming.domain && it.path == incoming.path
                }
                existing += incoming
            }
        }
        val arr = JSONArray()
        existing.forEach { arr.put(cookieToJson(it)) }
        p().edit().putString(KEY_COOKIES, arr.toString()).apply()
    }

    fun loadCookies(): List<Cookie> {
        val raw = p().getString(KEY_COOKIES, "[]") ?: "[]"
        val arr = runCatching { JSONArray(raw) }.getOrNull() ?: return emptyList()
        return buildList {
            for (i in 0 until arr.length()) {
                arr.optJSONObject(i)?.let { obj -> jsonToCookie(obj)?.let { add(it) } }
            }
        }
    }

    fun hasCookies(): Boolean = loadCookies().isNotEmpty()

    /** 是否包含学习通常见的“已登录”Cookie。用于网页登录后的自动返回判断。 */
    fun hasLoginCookie(): Boolean {
        val names = loadCookies().map { it.name }
        return names.any {
            it == "_uid" || it == "UID" || it == "UNAME" || it == "CASTGC" || it == "uf"
        }
    }

    fun clearCookies() {
        p().edit().remove(KEY_COOKIES).apply()
    }

    fun markSynced() {
        p().edit().putLong(KEY_LAST_SYNC, System.currentTimeMillis()).apply()
    }

    fun lastSync(): Long = p().getLong(KEY_LAST_SYNC, 0L)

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

    private fun jsonToCookie(o: JSONObject): Cookie? = runCatching {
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

    // ---------------------------------------------------------------- WebView <-> OkHttp

    private val knownHosts = listOf(
        "i.chaoxing.com",
        "passport2.chaoxing.com",
        "mooc1.chaoxing.com",
        "mooc1-1.chaoxing.com",
        "mooc2-ans.chaoxing.com",
        "mooc1-api.chaoxing.com",
        "notice.chaoxing.com",
        "kb.chaoxing.com",
        "reserve.chaoxing.com",
        "office.chaoxing.com",
        "pan-yz.cldisk.com",
        "mobilelearn.chaoxing.com",
    )

    /**
     * 从 WebView 的 CookieManager 读取登录后 Cookie，转存到 OkHttp 的 Cookie 存储。
     * 由于 CookieManager.getCookie 只返回 name=value，拿到后对每个学习通域名都
     * 作为 host-only Cookie 保存一份，保证 OkHttp 的各个接口域名能带上。
     */
    fun syncFromWebView(): Int {
        val cm = CookieManager.getInstance()
        var count = 0
        knownHosts.forEach { host ->
            val header = runCatching { cm.getCookie("https://$host/") }.getOrNull()
            if (!header.isNullOrBlank()) {
                val cookies = header.split(";").mapNotNull { pair ->
                    val idx = pair.indexOf('=')
                    if (idx <= 0) return@mapNotNull null
                    val name = pair.substring(0, idx).trim()
                    val value = pair.substring(idx + 1).trim()
                    if (name.isBlank()) return@mapNotNull null
                    runCatching {
                        Cookie.Builder()
                            .name(name)
                            .value(value)
                            .hostOnlyDomain(host)
                            .path("/")
                            .build()
                    }.getOrNull()
                }
                if (cookies.isNotEmpty()) {
                    saveCookies(cookies)
                    count += cookies.size
                }
            }
        }
        if (count > 0) markSynced()
        return count
    }

    /** 把 OkHttp 中的 Cookie 注入 WebView，用于在学习通原生页面中完成任务。 */
    fun injectIntoWebView(webView: android.webkit.WebView, url: String) {
        val cm = CookieManager.getInstance()
        cm.setAcceptCookie(true)
        cm.setAcceptThirdPartyCookies(webView, true)
        val cookies = loadCookies()
        if (cookies.isEmpty()) return
        val targetHost = runCatching { url.toHttpUrl().host }.getOrNull()
        val hosts = knownHosts.toMutableSet()
        if (!targetHost.isNullOrBlank()) hosts += targetHost
        hosts.forEach { host ->
            val httpUrl = runCatching { "https://$host/".toHttpUrl() }.getOrNull() ?: return@forEach
            cookies.filter { it.matches(httpUrl) }.forEach { cookie ->
                cm.setCookie(httpUrl.toString(), "${cookie.name}=${cookie.value}; path=/")
            }
        }
        cm.flush()
    }
}

class PersistentCookieJar : CookieJar {
    override fun saveFromResponse(url: HttpUrl, cookies: List<Cookie>) {
        SessionStore.saveCookies(cookies)
    }

    override fun loadForRequest(url: HttpUrl): List<Cookie> =
        SessionStore.loadCookies().filter { it.matches(url) && it.expiresAt > System.currentTimeMillis() }
}
