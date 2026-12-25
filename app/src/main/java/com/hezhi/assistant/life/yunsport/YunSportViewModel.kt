package com.hezhi.assistant.life.yunsport

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.hezhi.assistant.diagnostics.DiagLog
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit

data class YunSportUiState(
    val loggedIn: Boolean = false,
    val userName: String = "",
    val busy: Boolean = false,
    val loadingLabel: String? = null,
    val home: YunSportHome? = null,
    val terms: List<YunSportTerm> = emptyList(),
    val selectedTerm: YunSportTerm? = null,
    val termSummary: YunSportTermSummary? = null,
    val summaryRows: List<YunSportRow> = emptyList(),
    val scoreRows: List<YunSportRow> = emptyList(),
    val schoolRank: YunSportRankBoard? = null,
    val classRank: YunSportRankBoard? = null,
    val error: String? = null,
    val message: String? = null,
)

/**
 * 云运动只读页状态。
 *
 * 登录、目标（当前任务/目标次数/合格次数）、学期跑步记录、个人汇总和成绩全部来自
 * 查询接口；本类不暴露任何开始或提交跑步的方法。
 */
class YunSportViewModel(application: Application) : AndroidViewModel(application) {
    private val repository = YunSportRepository(application)

    private val _state = MutableStateFlow(
        YunSportUiState(
            loggedIn = repository.isLoggedIn,
            userName = repository.userName,
        ),
    )
    val state: StateFlow<YunSportUiState> = _state.asStateFlow()

    private var lastRefreshAt = 0L

    /** 进入「生活」页时才刷新，并做 60 秒节流，避免 App 启动时后台请求。 */
    fun refreshIfStale() {
        if (!repository.isLoggedIn) return
        if (System.currentTimeMillis() - lastRefreshAt < 60_000L) return
        refresh()
    }

    fun login(userName: String, password: String) {
        val user = userName.trim()
        if (user.isBlank() || password.isBlank()) {
            _state.value = _state.value.copy(error = "请输入学号和密码")
            return
        }
        if (_state.value.busy) return
        viewModelScope.launch {
            _state.value = _state.value.copy(
                busy = true,
                loadingLabel = "正在登录云运动…",
                error = null,
                message = null,
            )
            runCatching { repository.login(user, password) }
                .onSuccess {
                    _state.value = _state.value.copy(
                        loggedIn = true,
                        userName = user,
                        busy = false,
                        loadingLabel = null,
                        message = "登录成功，开始读取只读数据",
                    )
                    refresh()
                }
                .onFailure { failure(it, busy = false, label = null) }
        }
    }

    fun refresh() {
        if (!repository.isLoggedIn) {
            _state.value = _state.value.copy(loggedIn = false)
            return
        }
        if (_state.value.busy) return
        viewModelScope.launch {
            _state.value = _state.value.copy(
                loggedIn = true,
                userName = repository.userName,
                busy = true,
                loadingLabel = "正在读取云运动数据…",
                error = null,
                message = null,
            )
            val errors = mutableListOf<String>()
            try {
                val home = part("目标", errors) { repository.home() }
                val terms = part("学期", errors) { repository.terms() } ?: emptyList()
                val summary = part("个人汇总", errors) { repository.summary() } ?: emptyList()
                val scores = part("成绩", errors) { repository.scores() } ?: emptyList()
                val selected = terms.firstOrNull()
                val rawRecord = selected?.let { term ->
                    part("记录 ${term.label}", errors) { repository.records(term.tableName) }
                }
                val record = rawRecord?.let { enrichRecords(selected?.tableName.orEmpty(), it) }
                val rankNames = part("排行榜类型", errors) { repository.rankNames() } ?: emptyList()
                val schoolKey = rankKey(rankNames, "学校", "学校")
                val classKey = rankKey(rankNames, "班级", "班级")
                val schoolRank = part("学校排行榜", errors) { repository.rank(schoolKey) }
                val classRank = part("班级排行榜", errors) { repository.rank(classKey) }
                _state.value = _state.value.copy(
                    loggedIn = true,
                    busy = false,
                    loadingLabel = null,
                    home = home,
                    terms = terms,
                    selectedTerm = selected,
                    termSummary = record,
                    summaryRows = summary,
                    scoreRows = scores,
                    schoolRank = schoolRank,
                    classRank = classRank,
                    error = errors.takeIf { it.isNotEmpty() }?.joinToString("；"),
                    message = if (home != null || record != null) "已读取当前数据" else "未读取到数据",
                )
                lastRefreshAt = System.currentTimeMillis()
            } catch (e: Exception) {
                failure(e, busy = false, label = null)
            }
        }
    }

    fun selectTerm(term: YunSportTerm) {
        if (_state.value.busy || term == _state.value.selectedTerm) return
        viewModelScope.launch {
            _state.value = _state.value.copy(
                selectedTerm = term,
                termSummary = null,
                busy = true,
                loadingLabel = "正在读取「${term.label}」…",
                error = null,
            )
            try {
                val record = enrichRecords(term.tableName, repository.records(term.tableName))
                _state.value = _state.value.copy(
                    busy = false,
                    loadingLabel = null,
                    termSummary = record,
                )
            } catch (e: Exception) {
                failure(e, busy = false, label = null)
            }
        }
    }

    fun logout() {
        repository.logout()
        _state.value = YunSportUiState()
    }

    fun clearError() {
        _state.value = _state.value.copy(error = null, message = null)
    }

    private suspend fun enrichRecords(tableName: String, summary: YunSportTermSummary): YunSportTermSummary {
        if (tableName.isBlank()) return summary
        val missing = summary.records.filter { it.pace == null || it.pace <= 0.0 }
        if (missing.isEmpty()) return summary
        val semaphore = Semaphore(4)
        val details = coroutineScope {
            missing.map { record ->
                async {
                    semaphore.withPermit {
                        runCatching { repository.recordDetail(tableName, record.id) }.getOrNull()
                    }
                }
            }.awaitAll()
        }
        val byId = details.filterNotNull().associateBy { it.id }
        val merged = summary.records.map { record ->
            val detail = byId[record.id] ?: return@map record
            record.copy(
                pace = record.pace?.takeIf { it > 0.0 } ?: detail.pace,
                durationSeconds = record.durationSeconds?.takeIf { it > 0 } ?: detail.durationSeconds,
                startTime = record.startTime ?: detail.startTime,
                endTime = record.endTime.ifBlank { detail.endTime },
            )
        }
        return summary.copy(records = merged)
    }

    private fun rankKey(names: List<YunSportRankName>, keyword: String, fallback: String): String =
        names.firstOrNull { it.label.contains(keyword) || it.key.contains(keyword) }?.key ?: fallback

    private suspend fun <T> part(
        label: String,
        errors: MutableList<String>,
        block: suspend () -> T,
    ): T? {
        return try {
            block()
        } catch (e: YunSportUnauthorizedException) {
            throw e
        } catch (e: Exception) {
            errors.add("$label：${e.message ?: "读取失败"}")
            null
        }
    }

    private fun failure(error: Throwable, busy: Boolean, label: String?) {
        DiagLog.record("云运动", error.message ?: "读取失败")
        if (error is YunSportUnauthorizedException) {
            repository.logout()
            _state.value = YunSportUiState(
                loggedIn = false,
                error = error.message ?: "登录已失效，请重新登录",
            )
            return
        }
        _state.value = _state.value.copy(
            busy = busy,
            loadingLabel = label,
            error = error.message ?: "操作失败",
        )
    }
}
