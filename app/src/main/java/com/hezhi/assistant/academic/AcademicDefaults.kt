package com.hezhi.assistant.academic

import java.time.LocalDate

/** 一个教务学期。xnm 是学年起始年（2025 表示 2025-2026 学年）。 */
data class AcademicTerm(val year: Int, val term: Int) {
    val label: String get() = "$year-${year + 1} 学年第 $term 学期"
    val shortLabel: String get() = "$year-${(year + 1) % 100} 第$term 学期"
    val key: String get() = "$year-$term"

    /** 新版正方的 xqm 编码：第 1 / 2 / 3 学期 → 3 / 12 / 16。 */
    val xqm: String? get() = AcademicDefaults.TERM_CODE[term]

    companion object {
        fun ofKey(key: String?): AcademicTerm? {
            val parts = key?.split("-") ?: return null
            if (parts.size != 2) return null
            val year = parts[0].toIntOrNull() ?: return null
            val term = parts[1].toIntOrNull() ?: return null
            if (term !in 1..3) return null
            return AcademicTerm(year, term)
        }
    }
}

/**
 * 合肥职业技术学院 / 教务处相关常量。
 *
 * 学校统一身份认证（CAS）在 WebVPN 网关后面。直连模式由 AcademicDirectClient
 * 复刻登录页表单并读取专业管理系统课表；密码只在本次登录中使用、不落盘。
 * WebView 仍作为备用登录与网页读取入口。新版正方接口按开源项目 whliao5am/zfnew
 * 的只读查询端点保留，但学校当前实际使用的是 /edu_major/ 专业管理系统。
 */
object AcademicDefaults {
    /** 学校统一身份认证入口（由用户提供，CAS → 教务服务 /edu_major/）。 */
    const val CAS_URL =
        "https://hfzy.vpn.htc.edu.cn:10443/https/webvpn3fcd2ad6ffa12167dd64a6226077d35a/rod_cas_server/login" +
            "?service=https%3A%2F%2Fzygl.htc.edu.cn%3A9080%2Fedu_major%2F"

    /** 经 WebVPN 登录后回跳的统一认证 service 地址（与 CAS 页面实际跳转一致）。 */
    const val ENLINK_CAS_SERVICE =
        "https://hfzy.vpn.htc.edu.cn:10443/enlink/api/client/callback/cas"

    /** WebVPN 网关源地址；用于清理本校教务登录 Cookie。 */
    const val WEBVPN_ORIGIN = "https://hfzy.vpn.htc.edu.cn:10443"
    const val SCHOOL_NAME = "合肥职业技术学院"
    const val HOME_MARKER = "/edu_major/"
    const val ZF_MARKER = "/jwglxt/"
    const val SERVICE_HOST = "zygl.htc.edu.cn"
    const val SERVICE_PORT = 9080
    /** WebVPN 的 token 明文是 host:port（端口非默认时必须带端口）。 */
    val SERVICE_AUTHORITY: String get() = "$SERVICE_HOST:$SERVICE_PORT"
    const val SERVICE_PATH = "/edu_major/"
    /** 学校「专业管理系统」学生课表/主页入口；实际课表在 排课管理 > 课表 > 学生课表。 */
    const val SERVICE_ENTRY_PATH = "/edu_major/stuMainPage.do"

    /**
     * 教务服务的 WebVPN 入口。
     *
     * 直接打开「CAS → 教务服务」的链接时，CAS 会跳到内网域名 zygl.htc.edu.cn:9080，
     * 手机在校外无法解析；先访问 WebVPN 包装后的教务地址，会先走网关 SSO（仍会跳
     * 转到同一套统一身份认证），登录后网关会话与教务会话一起建立，再进入教务页面。
     */
    val ACADEMIC_ENTRY: String by lazy {
        "$WEBVPN_ORIGIN/https/webvpn${WebVpnToken.forHost(SERVICE_AUTHORITY)}$SERVICE_ENTRY_PATH"
    }

    val TERM_CODE = mapOf(1 to "3", 2 to "12", 3 to "16")

    val SCHEDULE_PATHS = listOf(
        "kbcx/xskbcx_cxXsKb.html",
        "kbcx/xskbcx_cxXsgrkb.html",
        "kbcx/xskbcx_cxxsgrkb.html",
        "kbcx/xskbcx_cxxskb.html",
        "kbcx/xskbcx_cxkbxx.html",
    )

    const val SCORES_PATH = "cjcx/cjcx_cxDgXscj.html"
    const val EXAMS_PATH = "kwgl/kscx_cxXsksxxIndex.html"
    const val MESSAGES_PATH = "xtgl/index_cxDbsy.html"
    const val EMPTY_ROOMS_PATH = "cdjy/cdjy_cxKxcdlb.html"
    const val TERM_START_PATH = "xtgl/index_cxAreaFive.html"

    /** 按当前日期推断默认教务学期（8 月-次年 1 月为第 1 学期，2-7 月为第 2 学期）。 */
    fun currentTerm(today: LocalDate = LocalDate.now()): AcademicTerm {
        val month = today.monthValue
        return when {
            month >= 8 -> AcademicTerm(today.year, 1)
            month == 1 -> AcademicTerm(today.year - 1, 1)
            else -> AcademicTerm(today.year - 1, 2)
        }
    }
}
