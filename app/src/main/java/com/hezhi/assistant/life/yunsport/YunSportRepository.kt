package com.hezhi.assistant.life.yunsport

import android.content.Context
import com.hezhi.assistant.life.SecureSessionStore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** 云运动会话与只读查询仓库。只保存 token、学号和本机设备标识，不保存密码。 */
class YunSportRepository(context: Context) {
    private val store = SecureSessionStore(context, "yunsport_session")
    private val deviceId: String = store.get(KEY_DEVICE_ID) ?: newDeviceId().also {
        store.put(KEY_DEVICE_ID, it)
    }
    private val client = YunSportClient(deviceId).also { it.token = store.get(KEY_TOKEN) }

    val userName: String get() = store.get(KEY_USER_NAME).orEmpty()
    val isLoggedIn: Boolean get() = store.get(KEY_TOKEN) != null

    suspend fun login(userName: String, password: String): String = io {
        val token = client.login(userName.trim(), password)
        store.put(KEY_TOKEN, token)
        store.put(KEY_USER_NAME, userName.trim())
        token
    }

    fun logout() {
        store.put(KEY_TOKEN, null)
        store.put(KEY_USER_NAME, null)
        client.token = null
    }

    suspend fun home(): YunSportHome = io { client.fetchHome() }
    suspend fun terms(): List<YunSportTerm> = io { client.fetchTerms() }
    suspend fun records(tableName: String): YunSportTermSummary = io { client.fetchRecords(tableName) }
    suspend fun recordDetail(tableName: String, id: String): YunSportRecord = io { client.fetchRecordDetail(tableName, id) }
    suspend fun rankNames(): List<YunSportRankName> = io { client.fetchRankNames() }
    suspend fun rank(rankName: String): YunSportRankBoard = io {
        try {
            val first = client.fetchRank(rankName)
            if (first.entries.isNotEmpty() || first.rawRows.isNotEmpty()) return@io first
        } catch (e: YunSportUnauthorizedException) {
            throw e
        } catch (_: Exception) {
        }
        try {
            client.fetchRankLegacy(rankName)
        } catch (e: YunSportUnauthorizedException) {
            throw e
        }
    }
    suspend fun summary(): List<YunSportRow> = io { client.fetchSummary() }
    suspend fun scores(): List<YunSportRow> = io { client.fetchScores() }

    private suspend fun <T> io(block: () -> T): T = withContext(Dispatchers.IO) { block() }

    private fun newDeviceId(): String =
        java.util.UUID.randomUUID().toString().replace("-", "").take(16)

    companion object {
        private const val KEY_TOKEN = "token"
        private const val KEY_USER_NAME = "user_name"
        private const val KEY_DEVICE_ID = "device_id"

        /** 供一键诊断使用：只返回是否已保存登录态与学号，不返回 token。 */
        fun sessionSummary(context: Context): Pair<Boolean, String> {
            val store = SecureSessionStore(context, "yunsport_session")
            return (store.get(KEY_TOKEN) != null) to store.get(KEY_USER_NAME).orEmpty()
        }
    }
}
