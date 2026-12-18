package com.hezhi.assistant.academic

import okhttp3.FormBody
import okhttp3.HttpUrl
import okhttp3.HttpUrl.Companion.toHttpUrl
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.Response
import org.jsoup.Jsoup
import java.io.IOException
import java.util.concurrent.TimeUnit

sealed interface AcademicDirectResult {
    data class Success(val report: ScheduleReport) : AcademicDirectResult
    data class Failure(val message: String) : AcademicDirectResult
}

/**
 * Read-only direct client for the school's 专业管理系统.
 *
 * Flow: WebVPN entry -> WebVPN/CAS form login -> 学生课表 menu -> HTML timetable.
 * It never submits selection/drop/score operations. Call from an IO dispatcher.
 */
class AcademicDirectClient(private val store: AcademicDirectSession) {
    private val cookieJar = AcademicDirectCookieJar(store)
    private val http = OkHttpClient.Builder()
        .cookieJar(cookieJar)
        .connectTimeout(20, TimeUnit.SECONDS)
        .readTimeout(30, TimeUnit.SECONDS)
        .writeTimeout(20, TimeUnit.SECONDS)
        .followRedirects(true)
        .followSslRedirects(true)
        .build()

    private data class Page(
        val url: HttpUrl,
        val body: String,
        val code: Int,
    )

    fun clearSession() {
        cookieJar.clearSession()
    }

    fun sync(
        account: String,
        password: String,
        year: Int,
        term: Int,
    ): AcademicDirectResult {
        val cleanAccount = account.trim().ifBlank { store.account() }
        if (cleanAccount.isBlank()) return AcademicDirectResult.Failure("请输入学号")
        val termValue = AcademicDirectProtocol.termValue(year, term)
            ?: return AcademicDirectResult.Failure("直连同步暂只支持第一/第二学期，请改用网页登录获取课表")

        val storedAccount = store.account()
        if (storedAccount.isNotBlank() && storedAccount != cleanAccount) {
            if (password.isBlank()) {
                return AcademicDirectResult.Failure("已保存的登录会话属于其他账号，请输入密码重新登录")
            }
            cookieJar.clearSession()
            store.clearPassword()
        } else if (storedAccount.isBlank() && password.isNotBlank()) {
            // There is an old session marker without an owner; never reuse it implicitly.
            cookieJar.clearSession()
            store.clearPassword()
        }
        if (password.isNotBlank()) {
            // A newly entered password is verified with a fresh login, so a later
            // password change can be saved and used by automatic login.
            cookieJar.clearSession()
        }
        val effectivePassword = password.ifBlank { store.password() }

        return try {
            var page = get(AcademicDefaults.ACADEMIC_ENTRY)
            if (isCasLoginPage(page.body)) {
                if (effectivePassword.isBlank()) {
                    cookieJar.clearSession()
                    return AcademicDirectResult.Failure("教务会话已过期，请输入密码，或改用网页登录获取课表")
                }
                page = login(cleanAccount, effectivePassword, page)
                store.savePassword(effectivePassword)
            }
            if (!isProfessionalHome(page.body)) {
                store.clearAuthenticated()
                return AcademicDirectResult.Failure("登录成功，但没有进入专业管理系统，请稍后重试")
            }
            store.saveAccount(cleanAccount)
            store.markAuthenticated()

            val report = fetchTimetable(page, year, term, termValue)
                ?: return AcademicDirectResult.Failure("未读取到课表，可能是该学期暂无数据或页面结构已变化；可改用网页登录获取课表")
            if (report.courses.isEmpty()) {
                return AcademicDirectResult.Failure("该学期暂无课程，或课表页面结构已变化；可改用网页登录获取课表")
            }
            AcademicDirectResult.Success(report.copy(year = year, term = term))
        } catch (e: IOException) {
            AcademicDirectResult.Failure("无法连接学校教务：${e.message ?: "网络异常"}；也可改用网页登录获取课表")
        } catch (e: IllegalStateException) {
            AcademicDirectResult.Failure(e.message ?: "直连教务失败，请改用网页登录获取课表")
        } catch (e: Exception) {
            AcademicDirectResult.Failure("直连教务失败：${e.message ?: "未知错误"}；可改用网页登录获取课表")
        }
    }

    private fun login(account: String, password: String, loginPage: Page): Page {
        val doc = Jsoup.parse(loginPage.body, loginPage.url.toString())
        val execution = doc.selectFirst("input[name=execution]")?.attr("value").orEmpty()
        if (execution.isBlank()) {
            throw IllegalStateException("未获取到学校统一认证参数，请稍后重试或改用网页登录获取课表")
        }
        val service = loginPage.url.queryParameter("service").orEmpty()
            .ifBlank { AcademicDefaults.ENLINK_CAS_SERVICE }
        val form = FormBody.Builder()
            .add("username", account)
            .add("password", AcademicDirectProtocol.passwordField(password))
            .add("execution", execution)
            .add("_eventId", "submit")
            .add("geolocation", "")
            .add("clientUrl", service)
            .add("prams", "SSSSSSSS")
            .add("loginType", "00")
            .add("submit", "登录")
            .build()
        val request = Request.Builder()
            .url(loginPage.url)
            .header("User-Agent", USER_AGENT)
            .header("Accept-Language", "zh-CN,zh;q=0.9")
            .header("Origin", AcademicDefaults.WEBVPN_ORIGIN)
            .header("Referer", loginPage.url.toString())
            .post(form)
            .build()
        val page = execute(request)
        if (isCasLoginPage(page.body)) {
            cookieJar.clearSession()
            val error = Jsoup.parse(page.body).selectFirst("#myError")?.text().orEmpty()
            throw IllegalStateException(
                when {
                    error.contains("用户名或密码") -> "学号或密码不正确（学校统一认证）"
                    error.isNotBlank() -> error
                    else -> "学校统一认证登录失败，请确认账号密码或改用网页登录获取课表"
                },
            )
        }
        return page
    }

    private fun fetchTimetable(
        mainPage: Page,
        year: Int,
        term: Int,
        termValue: String,
    ): ScheduleReport? {
        val base = academicBase(mainPage.url)
        val menuPath = findStudentTimetablePath(mainPage.body)
            ?: DEFAULT_STUDENT_TIMETABLE_MENU
        val menuUrl = base.resolve(menuPath.removePrefix("/edu_major/")) ?: run {
            throw IllegalStateException("没有找到学生课表入口，请改用网页登录获取课表")
        }
        val menuPage = get(menuUrl.toString(), referer = mainPage.url.toString())
        if (isCasLoginPage(menuPage.body)) {
            throw IllegalStateException("教务登录会话已过期，请重新输入密码，或改用网页登录获取课表")
        }
        val form = Jsoup.parse(menuPage.body).selectFirst("form#classQuery")
            ?: throw IllegalStateException("没有找到学生课表查询页，请改用网页登录获取课表")
        val fields = linkedMapOf<String, String>()
        form.select("input[name]").forEach { input ->
            fields[input.attr("name")] = input.attr("value")
        }
        form.select("select[name]").forEach { select ->
            val selected = select.selectFirst("option[selected]") ?: select.selectFirst("option")
            fields[select.attr("name")] = selected?.attr("value").orEmpty()
        }
        fields["yearSemester"] = termValue
        fields["beginWeek"] = ""
        fields["format"] = ""
        fields["browserVersion"] = "Mozilla/5.0"

        val queryUrl = base.newBuilder()
            .addPathSegments("acm/studenttimetable/opt-query/timetableList.do")
            .build()
        val queryForm = FormBody.Builder().apply {
            fields.forEach { (key, value) -> add(key, value) }
        }.build()
        val queryRequest = Request.Builder()
            .url(queryUrl)
            .header("User-Agent", USER_AGENT)
            .header("Accept-Language", "zh-CN,zh;q=0.9")
            .header("Referer", menuPage.url.toString())
            .post(queryForm)
            .build()
        val result = execute(queryRequest)
        if (isCasLoginPage(result.body)) {
            throw IllegalStateException("教务登录会话已过期，请重新输入密码，或改用网页登录获取课表")
        }
        return AcademicParsers.parseSchedule(result.body, year, AcademicTerm(year, term))
    }

    private fun findStudentTimetablePath(homeHtml: String): String? {
        val doc = Jsoup.parse(homeHtml)
        val link = doc.select("a[onclick]").firstOrNull { anchor ->
            anchor.text().contains("学生课表") &&
                anchor.attr("onclick").contains("menuDispatchUrl")
        } ?: return null
        val match = Regex(
            """menuDispatchUrl\s*\(\s*['"]([^'"]+)['"]\s*\)""",
        ).find(link.attr("onclick")) ?: return null
        return match.groupValues[1]
    }

    private fun academicBase(url: HttpUrl): HttpUrl {
        val text = url.toString()
        val marker = "/edu_major/"
        val index = text.indexOf(marker)
        val base = if (index >= 0) {
            text.substring(0, index + marker.length)
        } else {
            AcademicDefaults.ACADEMIC_ENTRY.substringBefore(marker) + marker
        }
        return base.toHttpUrl()
    }

    private fun get(url: String, referer: String? = null): Page {
        val builder = Request.Builder()
            .url(url)
            .header("User-Agent", USER_AGENT)
            .header("Accept-Language", "zh-CN,zh;q=0.9")
            .get()
        if (referer != null) builder.header("Referer", referer)
        return execute(builder.build())
    }

    private fun execute(request: Request): Page {
        http.newCall(request).execute().use { response ->
            return response.toPage()
        }
    }

    private fun Response.toPage(): Page {
        val responseBody = body?.string().orEmpty()
        return Page(
            url = request.url,
            body = responseBody,
            code = code,
        )
    }

    private fun isCasLoginPage(body: String): Boolean {
        return body.contains("id=\"com_from\"") &&
            (body.contains("rod_cas_server") || body.contains("统一认证平台"))
    }

    private fun isProfessionalHome(body: String): Boolean {
        return body.contains("专业管理系统") &&
            (body.contains("排课管理") || body.contains("学生课表"))
    }

    private companion object {
        const val USER_AGENT =
            "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 " +
                "(KHTML, like Gecko) Chrome/125.0 Safari/537.36"
        const val DEFAULT_STUDENT_TIMETABLE_MENU =
            "/edu_major/security/menuDispatch.do?menuId=4028940b44d473330144d49cac5d0002"
    }
}
