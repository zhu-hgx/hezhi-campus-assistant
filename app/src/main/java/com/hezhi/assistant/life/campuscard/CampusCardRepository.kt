package com.hezhi.assistant.life.campuscard

import android.content.Context
import com.hezhi.assistant.life.SecureSessionStore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

data class CampusCardSession(
    val token: String,
    val account: String,
    val userName: String,
)

class CampusCardAuthExpiredException(message: String) : Exception(message)

class CampusCardDisabledException(message: String) : Exception(message)

/**
 * 一卡通付款码的登录态。
 *
 * 只持久化 token、学工号和姓名；密码只用于本次登录，不保存。持久化内容
 * 使用 Android Keystore 加密的 EncryptedSharedPreferences。
 */
class CampusCardRepository(context: Context) {
    private val store = SecureSessionStore(context.applicationContext, SESSION_FILE)

    var session: CampusCardSession? = loadSession()
        private set

    val lastAccount: String
        get() = store.get(KEY_ACCOUNT).orEmpty()

    private var verifiedToken: String? = null

    suspend fun login(account: String, password: String): CampusCardSession = io {
        val user = CampusCardApi.login(account, password)
        val saved = CampusCardSession(
            token = user.token,
            account = user.workNo,
            userName = user.userName,
        )
        store.put(KEY_TOKEN, saved.token)
        store.put(KEY_ACCOUNT, saved.account)
        store.put(KEY_USER_NAME, saved.userName)
        session = saved
        verifiedToken = null
        saved
    }

    /**
     * 取一版校园付款码图片（data:image/...）。
     * 首次使用本 token 时先按官方 H5 的方式检查账号状态；code 300 表示登录失效。
     */
    suspend fun fetchQrCode(): String = io {
        val current = session
            ?: throw CampusCardAuthExpiredException("登录已失效，请重新输入学工号和密码")
        try {
            if (verifiedToken != current.token) {
                val status = CampusCardApi.fetchUserStatus(current.token)
                if (status != 0) {
                    throw CampusCardDisabledException("当前用户为禁用状态，付款码禁止使用")
                }
                verifiedToken = current.token
            }
            CampusCardApi.fetchSchoolCode(current.token)
        } catch (e: CampusCardApiException) {
            if (e.code == 300) {
                logout()
                throw CampusCardAuthExpiredException("登录已失效，请重新输入学工号和密码")
            }
            throw e
        }
    }

    fun logout() {
        // 保留学工号用于下次预填；登录凭证和姓名删除。
        store.put(KEY_TOKEN, null)
        store.put(KEY_USER_NAME, null)
        session = null
        verifiedToken = null
    }

    private fun loadSession(): CampusCardSession? {
        val token = store.get(KEY_TOKEN) ?: return null
        val account = store.get(KEY_ACCOUNT) ?: return null
        return CampusCardSession(
            token = token,
            account = account,
            userName = store.get(KEY_USER_NAME).orEmpty(),
        )
    }

    private suspend fun <T> io(block: () -> T): T = withContext(Dispatchers.IO) { block() }

    private companion object {
        const val SESSION_FILE = "campus_card_session"
        const val KEY_TOKEN = "token"
        const val KEY_ACCOUNT = "account"
        const val KEY_USER_NAME = "user_name"
    }
}
