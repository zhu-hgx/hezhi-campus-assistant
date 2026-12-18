package com.hezhi.assistant.learning

import android.content.Context
import android.util.Base64
import com.hezhi.assistant.data.LearningProfile
import com.hezhi.assistant.data.TodoTask
import com.hezhi.assistant.diagnostics.DiagLog
import okhttp3.FormBody
import okhttp3.HttpUrl.Companion.toHttpUrl
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.IOException
import java.net.URLDecoder
import java.nio.charset.StandardCharsets
import java.security.MessageDigest
import java.time.LocalDateTime
import java.time.ZoneId
import java.util.concurrent.TimeUnit
import javax.crypto.Cipher
import javax.crypto.spec.IvParameterSpec
import javax.crypto.spec.SecretKeySpec

data class LoginResult(val ok: Boolean, val message: String)

data class FetchTodosResult(
    val tasks: List<TodoTask>,
    val warnings: List<String>,
    val profile: LearningProfile? = null,
)

/**
 * 学习通只读接口客户端。
 *
 * 登录、课表/作业/考试/通知接口协议参考 xuexitong-cli（MIT）。
 * 这里只做读操作；不提供自动答题、代签到、自动提交作业。
 * 用户需要在学习通官方页面自行完成任务，再回到本 App 刷新状态。
 */
class ChaoxingApi(context: Context) {
    private val client: OkHttpClient = OkHttpClient.Builder()
        .cookieJar(PersistentCookieJar())
        .connectTimeout(12, TimeUnit.SECONDS)
        .readTimeout(25, TimeUnit.SECONDS)
        .writeTimeout(20, TimeUnit.SECONDS)
        .followRedirects(true)
        .build()

    private var baseHtmlCache: String? = null
    private var urlCache = mutableMapOf<String, String>()

    init {
        SessionStore.init(context)
    }

    fun login(phone: String, password: String): LoginResult {
        if (phone.isBlank() || password.isBlank()) {
            return LoginResult(false, "请输入手机号和密码")
        }
        val body = FormBody.Builder()
            .add("fid", "-1")
            .add("uname", aesEncrypt(phone))
            .add("password", aesEncrypt(password))
            .add("refer", "https%3A%2F%2Fi.chaoxing.com")
            .add("t", "true")
            .add("forbidotherlogin", "0")
            .add("validate", "")
            .add("doubleFactorLogin", "0")
            .add("independentId", "0")
            .build()
        val request = Request.Builder()
            .url("https://passport2.chaoxing.com/fanyalogin")
            .header("User-Agent", UA)
            .post(body)
            .build()
        return try {
            client.newCall(request).execute().use { response ->
                val text = response.body?.string().orEmpty()
                val json = runCatching { org.json.JSONObject(text) }.getOrNull()
                val ok = json?.optBoolean("status", false) == true
                val msg = json?.optString("msg2").orEmpty().ifBlank {
                    if (ok) "登录成功" else "登录失败（账号密码错误，或需要验证码）"
                }
                if (ok) {
                    baseHtmlCache = null
                    urlCache.clear()
                    SessionStore.markSynced()
                }
                LoginResult(ok, msg)
            }
        } catch (e: Exception) {
            LoginResult(false, "登录请求失败：${e.message ?: "网络错误"}")
        }
    }

    fun fetchProfile(): LearningProfile {
        val html = loadBase()
        val profile = ChaoxingParsers.parseProfile(html)
        if (profile.name.isBlank() && profile.school.isBlank()) {
            // 页面改版时不要因为姓名/学校解析失败就误判登录失败：
            // loadBase() 已检查是否被重定向到登录页。
            return LearningProfile(name = "学习通用户", school = "").also { SessionStore.saveProfile(it) }
        }
        SessionStore.saveProfile(profile)
        return profile
    }

    fun hasSession(): Boolean = SessionStore.hasCookies()

    fun fetchTodos(): FetchTodosResult {
        val base = loadBase()
        val fid = ChaoxingParsers.parseFid(base)
            ?: throw IOException("无法解析学习通 fid，登录态可能已失效")
        val warnings = mutableListOf<String>()
        val tasks = mutableListOf<TodoTask>()

        val courses = try {
            fetchCourses(fid)
        } catch (e: Exception) {
            warnings += "课程列表获取失败：${e.message ?: "未知错误"}"
            emptyList()
        }
        if (courses.isEmpty() && warnings.isEmpty()) {
            warnings += "没有获取到已加入的课程"
        }

        courses.forEach { course ->
            try {
                val page = httpGet(
                    "https://mooc1.chaoxing.com/visit/stucoursemiddle".toHttpUrl().newBuilder()
                        .addQueryParameter("courseid", course.courseId)
                        .addQueryParameter("clazzid", course.clazzId)
                        .addQueryParameter("cpi", course.cpi)
                        .addQueryParameter("ismooc2", "1")
                        .addQueryParameter("v", "2")
                        .build().toString()
                )
                val workEnc = ChaoxingParsers.hiddenValue(page, "workEnc")
                if (workEnc.isBlank()) {
                    return@forEach
                }
                val openc = ChaoxingParsers.hiddenValue(page, "openc")
                val pageEnc = ChaoxingParsers.hiddenValue(page, "enc")
                val workUrl = "https://mooc1.chaoxing.com/mooc2/work/list".toHttpUrl().newBuilder()
                    .addQueryParameter("courseId", course.courseId)
                    .addQueryParameter("classId", course.clazzId)
                    .addQueryParameter("cpi", course.cpi)
                    .addQueryParameter("ut", "s")
                    .addQueryParameter("openc", openc)
                    .addQueryParameter("enc", workEnc)
                    .addQueryParameter("t", System.currentTimeMillis().toString())
                    .addQueryParameter("stuenc", pageEnc)
                    .addQueryParameter("isdisplaytable", "2")
                    .build()
                val html = httpGet(workUrl.toString(), referer = "https://mooc1.chaoxing.com/")
                if (html.contains("没有此页面访问权限")) {
                    throw IOException("作业页签名校验失败")
                }
                val list = ChaoxingParsers.parseHomeworkList(html)
                list.items.filter { ChaoxingParsers.isHomeworkPending(it.status) }.forEach { item ->
                    var deadlineText = ""
                    var deadlineEpoch: Long? = null
                    var score = ""
                    var title = item.title
                    if (item.url.startsWith("http")) {
                        runCatching {
                            val detailHtml = httpGet(item.url, referer = "https://mooc1.chaoxing.com/")
                            val detail = ChaoxingParsers.parseHomeworkDetail(detailHtml)
                            if (detail.title.isNotBlank()) title = detail.title
                            deadlineText = detail.deadline
                            score = detail.score
                            if (detail.deadline.isNotBlank()) {
                                val now = LocalDateTime.now(ZoneId.of("Asia/Shanghai"))
                                deadlineEpoch = ChaoxingParsers.nearestDateTime(detail.deadline, now)
                            }
                        }
                    }
                    val dueDisplay = when {
                        deadlineText.isBlank() -> "截止时间未知"
                        else -> "截止 $deadlineText"
                    }
                    tasks += TodoTask(
                        id = stableId("hw", "${course.courseId}|${item.url}|${item.title}"),
                        type = "作业",
                        title = title,
                        course = course.name,
                        dueText = dueDisplay,
                        dueEpochMs = deadlineEpoch,
                        status = item.status.ifBlank { "未提交" },
                        actionUrl = item.url.ifBlank { "https://i.chaoxing.com/base" },
                        detail = buildString {
                            append("提交状态：${item.status.ifBlank { "未知" }}")
                            if (score.isNotBlank()) append(" · 得分 $score")
                        },
                        completed = false,
                        source = "real",
                    )
                }
            } catch (e: Exception) {
                warnings += "《${course.name}》作业获取失败：${e.message ?: "未知错误"}"
            }
        }

        try {
            val examRows = fetchExams()
            val now = LocalDateTime.now(ZoneId.of("Asia/Shanghai"))
            examRows.forEach { exam ->
                val end = exam.end ?: exam.start
                val expired = end != null && end.isBefore(now.minusHours(6))
                if (!expired) {
                    val startEpoch = exam.start?.atZone(ZoneId.of("Asia/Shanghai"))?.toInstant()?.toEpochMilli()
                    tasks += TodoTask(
                        id = stableId("exam", "${exam.name}|${exam.timeText}"),
                        type = "考试",
                        title = exam.name,
                        course = "",
                        dueText = exam.timeText,
                        dueEpochMs = startEpoch,
                        status = listOf(exam.status, exam.answer).filter { it.isNotBlank() }.joinToString(" · ")
                            .ifBlank { "待查看" },
                        actionUrl = EXAM_LIST_URL,
                        detail = listOf(
                            "时长 ${exam.duration}",
                            "方式 ${exam.mode}",
                            "考试状态 ${exam.status}",
                            "作答状态 ${exam.answer}",
                            if (exam.score.isNotBlank()) "分数 ${exam.score}" else "",
                        ).filter { it.isNotBlank() }.joinToString(" · "),
                        completed = false,
                        source = "real",
                    )
                }
            }
        } catch (e: Exception) {
            warnings += "考试安排获取失败：${e.message ?: "未知错误"}"
        }

        try {
            val notices = fetchNotices(limit = 30)
            val now = System.currentTimeMillis()
            val keywords = listOf("签到", "作业", "考试", "测验", "截止", "提交", "问卷", "讨论")
            val candidateNotices = notices.filter { notice ->
                val text = notice.title + " " + notice.content
                keywords.any { it in text } &&
                    (notice.timeMillis == null || now - notice.timeMillis <= 14L * 24 * 3600 * 1000)
            }
            DiagLog.record(
                "学习通",
                "通知中心 ${notices.size} 条，关键词候选 ${candidateNotices.size} 条，" +
                    "签到 ${candidateNotices.count { "签到" in (it.title + " " + it.content) }} 条",
            )
            candidateNotices.take(12).forEach { notice ->
                val text = notice.title + " " + notice.content
                val type = if ("签到" in text) "签到" else "通知"
                tasks += TodoTask(
                    id = stableId("notice", notice.id),
                    type = type,
                    title = notice.title.ifBlank { "学习通通知" },
                    course = "",
                    dueText = notice.timeText,
                    dueEpochMs = null,
                    status = "待查看",
                    actionUrl = notice.attachmentUrl.ifBlank { NOTICE_URL },
                    detail = listOf(
                        notice.sender,
                        notice.content.take(180),
                        notice.attachmentName.takeIf { it.isNotBlank() }?.let { "附件：$it" }.orEmpty(),
                    ).filter { it.isNotBlank() }
                        .joinToString(" · "),
                    completed = false,
                    source = "real",
                )
            }
        } catch (e: Exception) {
            warnings += "通知中心获取失败：${e.message ?: "未知错误"}"
        }

        val sorted = tasks.sortedWith(
            compareBy<TodoTask> { it.dueEpochMs == null }
                .thenBy { it.dueEpochMs ?: Long.MAX_VALUE }
        )
        return FetchTodosResult(sorted, warnings.distinct(), null)
    }

    // ---------------------------------------------------------------- HTTP helpers

    private fun fetchCourses(fid: String): List<XCourse> {
        val url = "https://mooc2-ans.chaoxing.com/mooc2-ans/visit/courselistdata".toHttpUrl().newBuilder()
            .addQueryParameter("courseType", "1")
            .addQueryParameter("courseFid", fid)
            .addQueryParameter("courseTeacherid", "0")
            .addQueryParameter("courseOrderBy", "0")
            .build()
        val html = httpGet(url.toString())
        if (html.contains("passport2.chaoxing.com/login") || html.contains("用户登录")) {
            throw IOException("学习通登录态已失效")
        }
        return ChaoxingParsers.parseCourses(html)
    }

    private fun fetchExams(): List<XExamRow> {
        val html = httpGet(EXAM_LIST_URL, referer = "https://i.chaoxing.com/")
        return ChaoxingParsers.parseExamRows(html)
    }

    private fun fetchNotices(limit: Int): List<XNotice> {
        val body = FormBody.Builder()
            .add("type", "0")
            .add("notice_type", "0")
            .add("lastValue", "")
            .add("sort", "0")
            .add("folderUUID", "")
            .add("kw", "")
            .add("startTime", "")
            .add("endTime", "")
            .add("gKw", "")
            .add("gName", "")
            .add("year", "")
            .add("tag", "")
            .add("fidsCode", "")
            .add("filterSenderPuids", "")
            .add("filterTags", "")
            .build()
        val request = Request.Builder()
            .url(NOTICE_LIST_URL)
            .header("User-Agent", UA)
            .header("Referer", "https://notice.chaoxing.com/pc/notice/myNotice")
            .post(body)
            .build()
        val text = client.newCall(request).execute().use { response ->
            if (!response.isSuccessful) throw IOException("HTTP ${response.code}")
            response.body?.string().orEmpty()
        }
        return ChaoxingParsers.parseNotices(text).take(limit)
    }

    private fun loadBase(): String {
        baseHtmlCache?.let { return it }
        val html = httpGet("https://i.chaoxing.com/base")
        if (html.contains("passport2.chaoxing.com/login") || html.contains("用户登录")) {
            throw IOException("学习通登录态已失效，请重新登录")
        }
        baseHtmlCache = html
        return html
    }

    private fun httpGet(url: String, referer: String? = null): String {
        val builder = Request.Builder()
            .url(url)
            .header("User-Agent", UA)
        if (referer != null) builder.header("Referer", referer)
        client.newCall(builder.build()).execute().use { response ->
            if (!response.isSuccessful) throw IOException("HTTP ${response.code}")
            val body = response.body?.string().orEmpty()
            if (body.contains("passport2.chaoxing.com/login")) {
                throw IOException("学习通登录态已失效，请重新登录")
            }
            return body
        }
    }

    private fun aesEncrypt(text: String): String {
        val key = "u2oh6Vu^HWe4_AES".toByteArray(StandardCharsets.UTF_8)
        val cipher = Cipher.getInstance("AES/CBC/PKCS5Padding")
        cipher.init(
            Cipher.ENCRYPT_MODE,
            SecretKeySpec(key, "AES"),
            IvParameterSpec(key),
        )
        val encrypted = cipher.doFinal(text.toByteArray(StandardCharsets.UTF_8))
        return Base64.encodeToString(encrypted, Base64.NO_WRAP)
    }

    private fun stableId(prefix: String, key: String): String {
        val digest = MessageDigest.getInstance("SHA-1").digest(key.toByteArray(StandardCharsets.UTF_8))
        return prefix + "-" + digest.take(8).joinToString("") { "%02x".format(it) }
    }

    companion object {
        private const val UA =
            "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/118.0.0.0 Safari/537.36"
        private const val EXAM_LIST_URL =
            "https://mooc1-api.chaoxing.com/exam-ans/exam/test/examcode/examlist"
        private const val NOTICE_LIST_URL =
            "https://notice.chaoxing.com/pc/notice/getNoticeList"
        private const val NOTICE_URL =
            "https://notice.chaoxing.com/pc/notice/myNotice"
    }
}
