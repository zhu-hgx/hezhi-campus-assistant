package com.hezhi.assistant.academic

import java.net.URLEncoder

/** 从当前 WebView 地址推导正方教务的上下文根，以及构造只读请求。 */
object AcademicUrls {
    private const val JSON_ACCEPT = "json"
    private const val HTML_ACCEPT = "html"
    private const val SCHEDULE_ACCEPT = "schedule"
    const val ACCEPT_JSON = JSON_ACCEPT
    const val ACCEPT_HTML = HTML_ACCEPT
    const val ACCEPT_SCHEDULE = SCHEDULE_ACCEPT

    /**
     * 由登录后落地的页面推导候选的教务上下文根。
     *
     * 新正方通常部署在 /jwglxt/ 下；本校的教务服务入口是 /edu_major/，可能同时带 /jwglxt/。
     * 因此同时给出两者，交给页面内的 fetch 依次探测。
     */
    fun candidateBases(pageUrl: String): List<String> {
        val clean = pageUrl.substringBefore('#').substringBefore('?')
        val out = LinkedHashSet<String>()
        fun addThrough(marker: String): Boolean {
            val idx = clean.indexOf(marker)
            if (idx < 0) return false
            out += clean.substring(0, idx + marker.length)
            return true
        }
        // 优先 /jwglxt/（接口的实际根），再考虑 /edu_major/。
        addThrough(AcademicDefaults.ZF_MARKER)
        val eduIdx = clean.indexOf(AcademicDefaults.HOME_MARKER)
        if (eduIdx >= 0) {
            val edu = clean.substring(0, eduIdx + AcademicDefaults.HOME_MARKER.length)
            out += edu
            out += edu + "jwglxt/"
        } else if (clean.contains(AcademicDefaults.HOME_MARKER.trimEnd('/'))) {
            val idx = clean.indexOf(AcademicDefaults.HOME_MARKER.trimEnd('/'))
            out += clean.substring(0, idx + AcademicDefaults.HOME_MARKER.length)
        }
        // 落在 xtgl/kbcx 等模块页时，从模块前推导上下文根。
        for (marker in listOf("/xtgl/", "/kbcx/", "/cjcx/", "/kwgl/", "/cdjy/")) {
            val idx = clean.indexOf(marker)
            if (idx > 0) out += clean.substring(0, idx + 1)
        }
        if (out.isEmpty()) {
            val scheme = clean.indexOf("://")
            val slash = clean.lastIndexOf('/')
            if (slash > scheme + 2) out += clean.substring(0, slash + 1)
        }
        return out.map { if (it.endsWith("/")) it else "$it/" }.distinct().toList()
    }

    fun primaryBase(pageUrl: String): String = candidateBases(pageUrl).firstOrNull().orEmpty()

    private fun enc(value: String): String = URLEncoder.encode(value, "UTF-8")

    private fun form(vararg pairs: Pair<String, String>): String =
        pairs.joinToString("&") { "${enc(it.first)}=${enc(it.second)}" }

    /** 正方列表接口通用的分页参数。 */
    private fun gridBody(
        year: Int? = null,
        term: AcademicTerm? = null,
        showCount: Int = 500,
        sortName: String = "",
        sortOrder: String = "asc",
        extra: List<Pair<String, String>> = emptyList(),
    ): String {
        val xqm = term?.xqm
        val pairs = mutableListOf(
            "_search" to "false",
            "nd" to System.currentTimeMillis().toString(),
            "queryModel.showCount" to showCount.toString(),
            "queryModel.currentPage" to "1",
            "queryModel.sortName" to sortName,
            "queryModel.sortOrder" to sortOrder,
            "time" to "0",
        )
        if (year != null && xqm != null) {
            pairs += "xnm" to year.toString()
            pairs += "xqm" to xqm
        }
        pairs += extra
        return form(*pairs.toTypedArray())
    }

    data class FetchCandidate(
        val url: String,
        val method: String,
        val body: String?,
        val accept: String,
    )

    data class RoomQuery(
        val year: Int,
        val term: AcademicTerm,
        val week: Int,
        val weekday: Int,
        val sectionsMask: Int,
        val campusId: String = "",
    )

    fun candidates(
        kind: String,
        bases: List<String>,
        year: Int,
        term: AcademicTerm,
        roomQuery: RoomQuery? = null,
    ): List<FetchCandidate> {
        val out = mutableListOf<FetchCandidate>()
        val xqm = term.xqm ?: return out
        when (kind) {
            AcademicWebActivity.KIND_SCHEDULE -> {
                val body = form("xnm" to year.toString(), "xqm" to xqm, "kzlx" to "ck")
                for (base in bases) {
                    for (path in AcademicDefaults.SCHEDULE_PATHS) {
                        out += FetchCandidate(
                            "${base}${path}?gnmkdm=N2151",
                            "POST",
                            body,
                            ACCEPT_SCHEDULE,
                        )
                    }
                }
            }
            AcademicWebActivity.KIND_SCORES -> {
                val body = gridBody(year, term)
                for (base in bases) {
                    out += FetchCandidate(
                        "${base}${AcademicDefaults.SCORES_PATH}?doType=query&gnmkdm=N305005",
                        "POST",
                        body,
                        ACCEPT_JSON,
                    )
                }
            }
            AcademicWebActivity.KIND_EXAMS -> {
                val body = gridBody(year, term)
                for (base in bases) {
                    out += FetchCandidate(
                        "${base}${AcademicDefaults.EXAMS_PATH}?doType=query&gnmkdm=N358105",
                        "POST",
                        body,
                        ACCEPT_JSON,
                    )
                }
            }
            AcademicWebActivity.KIND_MESSAGES -> {
                val body = gridBody(
                    showCount = 200,
                    sortName = "cjsj",
                    sortOrder = "desc",
                    extra = listOf("sfyy" to "0", "flag" to "1"),
                )
                for (base in bases) {
                    out += FetchCandidate(
                        "${base}${AcademicDefaults.MESSAGES_PATH}?doType=query&gnmkdm=index",
                        "POST",
                        body,
                        ACCEPT_JSON,
                    )
                }
            }
            AcademicWebActivity.KIND_EMPTY_ROOMS -> {
                val q = roomQuery ?: return out
                val weekBit = 1L shl (q.week - 1).coerceIn(0, 30)
                val body = gridBody(
                    year = q.year,
                    term = q.term,
                    showCount = 2000,
                    sortName = "cdbh",
                    sortOrder = "asc",
                    extra = listOf(
                        "fwzt" to "cx",
                        "xqh_id" to q.campusId,
                        "cdlb_id" to "",
                        "cdejlb_id" to "",
                        "qszws" to "",
                        "jszws" to "",
                        "cdmc" to "",
                        "lh" to "",
                        "jyfs" to "0",
                        "cdjylx" to "",
                        "zcd" to weekBit.toString(),
                        "xqj" to q.weekday.toString(),
                        "jcd" to q.sectionsMask.toString(),
                    ),
                )
                for (base in bases) {
                    out += FetchCandidate(
                        "${base}${AcademicDefaults.EMPTY_ROOMS_PATH}?doType=query&gnmkdm=N2155",
                        "POST",
                        body,
                        ACCEPT_JSON,
                    )
                }
            }
            AcademicWebActivity.KIND_TERM_START -> {
                for (base in bases) {
                    out += FetchCandidate(
                        "${base}${AcademicDefaults.TERM_START_PATH}?localeKey=zh_CN",
                        "GET",
                        null,
                        ACCEPT_HTML,
                    )
                }
            }
        }
        return out
    }
}
