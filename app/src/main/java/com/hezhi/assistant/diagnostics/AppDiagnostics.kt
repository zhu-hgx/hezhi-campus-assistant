package com.hezhi.assistant.diagnostics

import android.content.Context
import android.os.Build
import android.webkit.WebView
import com.fengkao.timetable.data.pickup.PickupGraph
import com.fengkao.timetable.data.pickup.model.Platform
import com.hezhi.assistant.SampleData
import com.hezhi.assistant.academic.AcademicSessionStore
import com.hezhi.assistant.learning.SessionStore
import com.hezhi.assistant.life.pangguai.PangguaiRepository
import com.hezhi.assistant.life.yunsport.YunSportRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.concurrent.TimeUnit

data class DiagnosticReport(
    val generatedAt: Long,
    val text: String,
)

private data class ProbeResult(
    val label: String,
    val url: String,
    val ok: Boolean,
    val detail: String,
)

/** 一键诊断：收集版本/设备/登录态/网络可达性/最近错误，输出不包含任何密钥的文本报告。 */
object AppDiagnostics {
    private val probeTargets = listOf(
        "基础网络" to "https://www.baidu.com/",
        "学习通主站" to "https://i.chaoxing.com/base",
        "学习通通知页" to "https://notice.chaoxing.com/pc/notice/myNotice",
        "学习通作业域" to "https://mooc1-api.chaoxing.com/",
        "胖乖生活 API" to "https://userapi.qiekj.com/",
        "云运动学校服务" to "https://sports.aiyyd.com:8000/",
    )

    suspend fun run(context: Context): DiagnosticReport = withContext(Dispatchers.IO) {
        DiagLog.init(context)
        val generatedAt = System.currentTimeMillis()
        val probes = probeAll()
        val pkg = packageInfo(context)
        val webView = runCatching { WebView.getCurrentWebViewPackage() }.getOrNull()
        val webViewText = webView?.let { "${it.packageName} ${it.versionName}" } ?: "未检测到系统 WebView"

        SessionStore.init(context)
        val learningMode = SessionStore.mode()
        val learningCookies = SessionStore.loadCookies().size
        val learningLoginCookie = SessionStore.hasLoginCookie()
        val learningLastSync = SessionStore.lastSync()
        val academic = AcademicSessionStore.status(context)
        val pangguai = runCatching { PangguaiRepository.sessionSummary(context) }
            .getOrDefault(false to "")
        val yunSport = runCatching { YunSportRepository.sessionSummary(context) }
            .getOrDefault(false to "")
        val expressPlatforms = runCatching {
            PickupGraph.init(context)
            Platform.entries.count { PickupGraph.credentials.load(it.name) != null }
        }.getOrDefault(0)

        val events = DiagLog.recent(40)
        val suggestions = buildList {
            if (probes.firstOrNull { it.label == "基础网络" }?.ok == false) {
                add("基础网络不可用，请先检查 Wi-Fi/移动网络。")
            }
            if (learningCookies == 0) {
                add("学习通没有保存会话 Cookie，请先在「学习」页重新登录。")
            } else if (!learningLoginCookie) {
                add("学习通有 Cookie 但未找到常见登录 Cookie，会话可能已过期，可尝试重新网页登录。")
            }
            val learningFailed = probes.filter {
                it.label.startsWith("学习通") && !it.ok
            }
            if (learningFailed.isNotEmpty()) {
                add("学习通相关域名不可达：${learningFailed.joinToString("、") { it.label }}；请检查 DNS/网络/证书，或换网络后重试。")
            }
            if (webView == null) {
                add("未检测到系统 WebView；学习通/教务等网页容器可能白屏，请在系统里更新或启用 Android System WebView。")
            }
            if (!pangguai.first) add("胖乖生活未登录；如刚点过获取验证码仍失败，请保留下方「最近事件」里的服务端提示。")
            if (!yunSport.first) add("云运动尚未登录。")
            if (!academic.loggedIn) add("教务尚未登录；课程表读取需要先完成学校统一身份认证。")
            if (suggestionsIsEmpty(this)) {
                add("未发现明显问题；可查看「最近事件」和「网络探测」了解最近一次操作。")
            }
        }

        val report = buildString {
            appendLine("合职助手 · 一键诊断")
            appendLine("生成时间：${timeText(generatedAt)}")
            appendLine("应用：${pkg.first}（versionCode=${pkg.second}）")
            appendLine("设备：${Build.MANUFACTURER} ${Build.MODEL} / Android ${Build.VERSION.RELEASE}（SDK ${Build.VERSION.SDK_INT}）")
            appendLine("WebView：$webViewText")
            appendLine()
            appendLine("【模块状态】")
            appendLine("学习通：模式=$learningMode，Cookie 数=$learningCookies，常见登录 Cookie=$learningLoginCookie，最近同步=${timeTextOrNever(learningLastSync)}")
            appendLine("教务：已建立会话=${academic.loggedIn}，已保存课程数=${academic.lastCourseCount}，最近同步=${timeTextOrNever(academic.lastSyncAt)}")
            appendLine("胖乖生活：已保存登录态=${pangguai.first}，手机号=${maskPhone(pangguai.second)}")
            appendLine("云运动：已保存登录态=${yunSport.first}，学号=${maskStudentId(yunSport.second)}")
            appendLine("快递平台：本机有凭据的平台数=$expressPlatforms/5")
            appendLine()
            appendLine("【网络探测】")
            probes.forEach { p ->
                appendLine("${if (p.ok) "[OK]" else "[FAIL]"} ${p.label} ${p.url} -> ${p.detail}")
            }
            appendLine()
            appendLine("【最近事件】")
            if (events.isEmpty()) appendLine("（无）") else events.forEach { appendLine(it) }
            appendLine()
            appendLine("【建议】")
            suggestions.forEach { appendLine("· $it") }
            appendLine()
            appendLine("提示：本报告不包含 token、密码、验证码或 Cookie 值；最近事件中的敏感字段已替换为 ***。外发前仍请检查是否有不想公开的个人信息。")
        }
        DiagnosticReport(generatedAt, report)
    }

    private fun suggestionsIsEmpty(list: List<String>): Boolean = list.isEmpty()

    private suspend fun probeAll(): List<ProbeResult> = coroutineScope {
        val client = OkHttpClient.Builder()
            .connectTimeout(4, TimeUnit.SECONDS)
            .readTimeout(4, TimeUnit.SECONDS)
            .writeTimeout(4, TimeUnit.SECONDS)
            .callTimeout(6, TimeUnit.SECONDS)
            .build()
        probeTargets.map { (label, url) ->
            async { probe(client, label, url) }
        }.awaitAll()
    }

    private fun probe(client: OkHttpClient, label: String, url: String): ProbeResult {
        val started = System.currentTimeMillis()
        return try {
            val request = Request.Builder()
                .url(url)
                .header("User-Agent", "HezhiAssistant-Diagnostic/${SampleData.VERSION}")
                .get()
                .build()
            client.newCall(request).execute().use { response ->
                ProbeResult(
                    label = label,
                    url = DiagLog.safeUrl(url),
                    ok = response.isSuccessful || response.code in 300..499,
                    detail = "HTTP ${response.code}，${System.currentTimeMillis() - started} ms",
                )
            }
        } catch (e: Exception) {
            ProbeResult(
                label = label,
                url = DiagLog.safeUrl(url),
                ok = false,
                detail = "${e.javaClass.simpleName}: ${DiagLog.redact(e.message.orEmpty()).take(160)}",
            )
        }
    }

    @Suppress("DEPRECATION")
    private fun packageInfo(context: Context): Pair<String, String> {
        return runCatching {
            val info = context.packageManager.getPackageInfo(context.packageName, 0)
            val versionCode = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                info.longVersionCode
            } else {
                info.versionCode.toLong()
            }
            info.versionName.orEmpty() to versionCode.toString()
        }.getOrDefault("$SampleData.APP_NAME ${SampleData.VERSION}" to "?")
    }

    private fun timeText(value: Long): String =
        SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.US).format(Date(value))

    private fun timeTextOrNever(value: Long): String = if (value <= 0L) "无" else timeText(value)

    private fun maskPhone(phone: String): String =
        if (phone.length == 11) phone.replaceRange(3, 7, "****")
        else phone.ifBlank { "未保存" }

    private fun maskStudentId(value: String): String = when {
        value.isBlank() -> "未保存"
        value.length <= 4 -> "***"
        else -> value.take(2) + "***" + value.takeLast(2)
    }
}
