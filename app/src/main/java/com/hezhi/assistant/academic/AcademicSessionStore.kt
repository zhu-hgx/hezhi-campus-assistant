package com.hezhi.assistant.academic

import android.content.Context
import android.webkit.CookieManager

data class AcademicStatus(
    val loggedIn: Boolean = false,
    val webLoggedIn: Boolean = false,
    val directLoggedIn: Boolean = false,
    val directPasswordSaved: Boolean = false,
    val baseUrl: String = "",
    val lastSyncAt: Long = 0L,
    val lastTerm: AcademicTerm? = null,
    val lastCourseCount: Int = 0,
    val termStart: String = "",
)

/**
 * 教务登录状态。
 *
 * 这里只保存 WebView 模式的「登录是否已建立」和本次同步的学期信息，不保存账号密码。
 * WebView 模式的会话 Cookie 由系统 WebView 的 CookieManager 保存；直连模式的 Cookie
 * 由 [AcademicDirectStore] 使用 Android Keystore 加密保存。
 */
object AcademicSessionStore {
    private const val PREFS = "academic_session"
    private const val K_BASE = "base_url"
    private const val K_HOME = "home_url"
    private const val K_SAVED_AT = "saved_at"
    private const val K_LAST_SYNC = "last_sync_at"
    private const val K_LAST_TERM = "last_sync_term"
    private const val K_LAST_COUNT = "last_sync_count"
    private const val K_TERM_START = "last_term_start"

    private fun prefs(context: Context) =
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    fun isLoggedIn(context: Context): Boolean = baseUrl(context).isNotBlank()

    fun baseUrl(context: Context): String =
        prefs(context).getString(K_BASE, "").orEmpty()

    fun homeUrl(context: Context): String =
        prefs(context).getString(K_HOME, "").orEmpty().ifBlank { baseUrl(context) }

    fun lastTerm(context: Context): AcademicTerm? =
        AcademicTerm.ofKey(prefs(context).getString(K_LAST_TERM, ""))

    fun lastSyncAt(context: Context): Long =
        prefs(context).getLong(K_LAST_SYNC, 0L)

    fun lastCourseCount(context: Context): Int =
        prefs(context).getInt(K_LAST_COUNT, 0)

    fun termStart(context: Context): String =
        prefs(context).getString(K_TERM_START, "").orEmpty()

    fun status(context: Context): AcademicStatus {
        val webLoggedIn = isLoggedIn(context)
        val directStore = runCatching { AcademicDirectStore(context) }.getOrNull()
        val directLoggedIn = directStore?.hasSession() == true
        return AcademicStatus(
            loggedIn = webLoggedIn || directLoggedIn,
            webLoggedIn = webLoggedIn,
            directLoggedIn = directLoggedIn,
            directPasswordSaved = directStore?.password()?.isNotBlank() == true,
            baseUrl = baseUrl(context),
            lastSyncAt = lastSyncAt(context),
            lastTerm = lastTerm(context),
            lastCourseCount = lastCourseCount(context),
            termStart = termStart(context),
        )
    }

    fun saveSession(context: Context, baseUrl: String, homeUrl: String) {
        if (baseUrl.isBlank()) return
        prefs(context).edit()
            .putString(K_BASE, baseUrl)
            .putString(K_HOME, homeUrl.ifBlank { baseUrl })
            .putLong(K_SAVED_AT, System.currentTimeMillis())
            .apply()
    }

    fun saveLastSync(context: Context, term: AcademicTerm, courseCount: Int) {
        prefs(context).edit()
            .putLong(K_LAST_SYNC, System.currentTimeMillis())
            .putString(K_LAST_TERM, term.key)
            .putInt(K_LAST_COUNT, courseCount)
            .apply()
    }

    fun saveTermStart(context: Context, isoDate: String) {
        if (isoDate.isBlank()) return
        prefs(context).edit().putString(K_TERM_START, isoDate).apply()
    }

    /** 只清除教务会话标记。WebView Cookie 由 [clearCookies] 在用户主动退出时清理。 */
    fun clearSession(context: Context) {
        prefs(context).edit()
            .remove(K_BASE)
            .remove(K_HOME)
            .remove(K_SAVED_AT)
            .apply()
    }

    /**
     * 尽力清除 WebView 中本校网关/教务域的 Cookie（不碰学习通、快递平台的 WebView 会话）。
     * CookieManager 没有按域删除接口，这里逐个 Cookie 名覆盖为过期；路径不同的 Cookie
     * 可能残留，因此下次打开时仍可能需要重新登录。
     */
    fun clearCookies(context: Context) {
        val manager = runCatching { CookieManager.getInstance() }.getOrNull() ?: return
        val urls = listOf(
            AcademicDefaults.WEBVPN_ORIGIN + "/",
            baseUrl(context),
        ).filter { it.isNotBlank() }.distinct()
        for (url in urls) {
            val cookie = runCatching { manager.getCookie(url) }.getOrNull().orEmpty()
            if (cookie.isBlank()) continue
            cookie.split(';').forEach { part ->
                val name = part.substringBefore('=').trim()
                if (name.isNotEmpty()) {
                    runCatching {
                        manager.setCookie(url, "$name=; Max-Age=0; Path=/")
                    }
                }
            }
        }
        runCatching { manager.flush() }
        clearSession(context)
    }
}
