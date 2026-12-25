package com.hezhi.assistant.academic

import android.annotation.SuppressLint
import android.app.Activity
import android.content.Context
import android.content.Intent
import android.graphics.Color as AndroidColor
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.webkit.CookieManager
import android.webkit.JavascriptInterface
import android.webkit.WebChromeClient
import android.webkit.WebResourceRequest
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import com.hezhi.assistant.ui.GlassIconButton
import com.hezhi.assistant.ui.HezhiPrimaryButton
import com.hezhi.assistant.ui.HezhiSecondaryButton
import com.hezhi.assistant.ui.theme.HezhiAppearance
import com.hezhi.assistant.ui.theme.HezhiColors
import com.hezhi.assistant.ui.theme.HezhiPageTokens
import com.hezhi.assistant.ui.theme.HezhiTheme
import org.json.JSONArray
import org.json.JSONObject

/**
 * 教务系统的 WebView 桥。
 *
 * 设计原则：
 * - 作为网页备选登录入口，登录、验证码、二次校验全部在学校官方网页里完成；
 *   这条网页链路本身不收集账号密码（直连登录由 AcademicDirectClient 单独处理）。
 * - 之后的只读查询在同一 WebView 的页面上下文里用 XMLHttpRequest 发出，
 *   自动带上 WebView 的 Cookie，并由 WebVPN 的前端逻辑改写路径；不把 Cookie
 *   复制出来交给原生网络栈，避免 WebVPN 会话失效/路径二次改写。
 * - 只发送查询请求（课表、成绩、考试、调课消息、空闲教室、校历），不提交选课、
 *   退课或其他写操作。
 */
class AcademicWebActivity : ComponentActivity() {
    private var webView: WebView? = null
    private val handler = Handler(Looper.getMainLooper())

    private lateinit var kind: String
    private var year: Int = 0
    private var termNo: Int = 1
    private var week: Int = 1
    private var weekday: Int = 1
    private var sectionsMask: Int = 0
    private var campusId: String = ""
    private var wantTermStart: Boolean = false
    private var forceLogin: Boolean = false
    private var initialUrl: String = AcademicDefaults.ACADEMIC_ENTRY
    private var lastLoadUrl: String = AcademicDefaults.ACADEMIC_ENTRY

    private var hint by mutableStateOf("请完成学校统一身份认证登录")
    private var overlay by mutableStateOf(false)
    private var pageError by mutableStateOf<String?>(null)
    private var canContinue by mutableStateOf(false)
    private var loginPageShown by mutableStateOf(false)
    private var showExtract by mutableStateOf(false)

    private var finished = false
    private var fetching = false
    private var fetchPhase = PHASE_MAIN
    private var loginRetries = 0
    private var currentPageUrl = ""
    private var checkGeneration = 0
    private var activeRequestId = ""
    private var activeMeta = ""
    private var activeTotal = -1
    private val activeParts = mutableMapOf<Int, String>()
    private var fetchTimeout: Runnable? = null
    private var pendingSchedule: ScheduleReport? = null
    private var professionalMode = false
    private var activeRequestIsPage = false

    private val jsBridge = object : Any() {
        @JavascriptInterface
        fun onChunk(requestId: String, meta: String, seq: Int, total: Int, text: String) {
            runOnUiThread {
                if (!finished) handleChunk(requestId, meta, seq, total, text)
            }
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        kind = intent.getStringExtra(EXTRA_KIND) ?: KIND_SCHEDULE
        year = intent.getIntExtra(EXTRA_YEAR, AcademicDefaults.currentTerm().year)
        termNo = intent.getIntExtra(EXTRA_TERM, AcademicDefaults.currentTerm().term).coerceIn(1, 3)
        week = intent.getIntExtra(EXTRA_WEEK, 1).coerceIn(1, 30)
        weekday = intent.getIntExtra(EXTRA_WEEKDAY, 1).coerceIn(1, 7)
        sectionsMask = intent.getIntExtra(EXTRA_SECTIONS_MASK, 0)
        campusId = intent.getStringExtra(EXTRA_CAMPUS_ID).orEmpty()
        wantTermStart = intent.getBooleanExtra(EXTRA_WANT_TERM_START, false)
        forceLogin = intent.getBooleanExtra(EXTRA_FORCE_LOGIN, false)

        val darkBars = HezhiAppearance.darkMode
        enableEdgeToEdge(
            statusBarStyle = if (darkBars) {
                SystemBarStyle.dark(AndroidColor.TRANSPARENT)
            } else {
                SystemBarStyle.light(AndroidColor.TRANSPARENT, AndroidColor.TRANSPARENT)
            },
            navigationBarStyle = if (darkBars) {
                SystemBarStyle.dark(AndroidColor.TRANSPARENT)
            } else {
                SystemBarStyle.light(AndroidColor.TRANSPARENT, AndroidColor.TRANSPARENT)
            },
        )

        val expectedToken = WebVpnToken.forHost(AcademicDefaults.SERVICE_AUTHORITY)
        val savedBase = AcademicSessionStore.baseUrl(this)
        if (savedBase.isNotBlank() && !savedBase.contains(expectedToken)) {
            // 旧版本用 host（丢了 :9080）计算网关 token，页面会 ERR_CONNECTION_ABORTED。
            // 只清本地会话标记，保留 WebView Cookie；新入口会用现有网关/ CAS 会话自动重进。
            AcademicSessionStore.clearSession(this)
        }
        if (forceLogin) AcademicSessionStore.clearCookies(this)
        val loggedIn = AcademicSessionStore.isLoggedIn(this)
        initialUrl = if (!loggedIn) {
            AcademicDefaults.ACADEMIC_ENTRY
        } else {
            AcademicSessionStore.homeUrl(this)
        }
        lastLoadUrl = initialUrl
        overlay = loggedIn
        hint = if (overlay) "正在进入教务系统…" else "请在学校官方页面完成登录"

        setContent {
            HezhiTheme {
                BackHandler {
                    val view = webView
                    if (view != null && view.canGoBack()) {
                        view.goBack()
                    } else {
                        closeCanceled()
                    }
                }
                AcademicWebScreen(
                    title = when (kind) {
                        KIND_SCORES -> "教务 · 成绩"
                        KIND_EXAMS -> "教务 · 考试安排"
                        KIND_MESSAGES -> "教务 · 调课消息"
                        KIND_EMPTY_ROOMS -> "教务 · 空闲教室"
                        else -> "教务 · 课程表"
                    },
                    hint = hint,
                    overlay = overlay,
                    pageError = pageError,
                    canContinue = canContinue,
                    showReload = loginPageShown,
                    showExtract = showExtract,
                    onClose = { closeCanceled() },
                    onContinue = {
                        val url = webView?.url ?: currentPageUrl
                        if (url.isNotBlank()) handleLoggedInPage(url)
                    },
                    onExtract = { extractCurrentPage() },
                    onReload = {
                        val url = webView?.url ?: currentPageUrl.ifBlank { initialUrl }
                        if (url.isNotBlank()) webView?.loadUrl(url)
                    },
                    onRetry = {
                        pageError = null
                        fetching = false
                        overlay = false
                        canContinue = false
                        webView?.loadUrl(lastLoadUrl)
                    },
                    onErrorClose = { finishWithError(pageError ?: "无法打开教务页面") },
                    onCreateWebView = { context ->
                        createWebView(context)
                    },
                )
            }
        }
    }

    private fun createWebView(context: Context): WebView {
        val view = WebView(context)
        view.setBackgroundColor(AndroidColor.WHITE)
        view.settings.apply {
            javaScriptEnabled = true
            domStorageEnabled = true
            databaseEnabled = true
            useWideViewPort = true
            loadWithOverviewMode = true
            mixedContentMode = WebSettings.MIXED_CONTENT_COMPATIBILITY_MODE
            javaScriptCanOpenWindowsAutomatically = true
            setSupportMultipleWindows(false)
            allowFileAccess = false
            allowContentAccess = false
        }
        val ua = view.settings.userAgentString
        if (ua.contains("; wv")) view.settings.userAgentString = ua.replace("; wv", "")
        CookieManager.getInstance().apply {
            setAcceptCookie(true)
            setAcceptThirdPartyCookies(view, true)
        }
        view.addJavascriptInterface(jsBridge, JS_BRIDGE_NAME)
        view.webChromeClient = object : WebChromeClient() {
            override fun onJsAlert(
                view: WebView?,
                url: String?,
                message: String?,
                result: android.webkit.JsResult?,
            ): Boolean {
                Toast.makeText(this@AcademicWebActivity, message.orEmpty(), Toast.LENGTH_SHORT).show()
                result?.confirm()
                return true
            }

            override fun onConsoleMessage(message: android.webkit.ConsoleMessage?): Boolean = true
        }
        view.webViewClient = object : WebViewClient() {
            override fun shouldOverrideUrlLoading(
                view: WebView?,
                request: WebResourceRequest?,
            ): Boolean {
                val target = request?.url?.toString() ?: return false
                val proxied = WebVpnUrls.proxyIfInternal(target)
                if (proxied != null) {
                    lastLoadUrl = proxied
                    view?.loadUrl(proxied)
                    return true
                }
                if (!(target.startsWith("http://") || target.startsWith("https://"))) return true
                // 只允许学校域名（含 WebVPN 域名）做顶层导航，避免把 JS 接口暴露给任意网页。
                val host = request?.url?.host.orEmpty().lowercase()
                return !host.endsWith("htc.edu.cn")
            }

            override fun onPageFinished(view: WebView?, url: String?) {
                super.onPageFinished(view, url)
                if (url != null) onPageLoaded(url)
            }

            override fun onReceivedError(
                view: WebView?,
                request: WebResourceRequest?,
                error: android.webkit.WebResourceError?,
            ) {
                super.onReceivedError(view, request, error)
                if (request?.isForMainFrame != true) return
                val description = error?.description?.toString().orEmpty()
                if (description.contains("ERR_ABORTED")) return
                // 校内教务域名（如 zygl.htc.edu.cn）在校外不可解析；如果页面被
                // CAS/教务重定向到这个域名，这里改成 WebVPN 包装地址继续。
                val failedUrl = request?.url?.toString().orEmpty()
                val proxied = WebVpnUrls.proxyIfInternal(failedUrl)
                if (proxied != null) {
                    lastLoadUrl = proxied
                    view?.loadUrl(proxied)
                    return
                }
                pageError = "无法打开教务页面：$description"
                overlay = false
                canContinue = false
            }
        }
        webView = view
        view.loadUrl(initialUrl)
        return view
    }

    private fun onPageLoaded(url: String) {
        if (finished || pageError != null) return
        currentPageUrl = url
        val generation = ++checkGeneration
        // 等页面把 JS/跳转做完，再判断是登录页还是教务页。
        handler.postDelayed({
            if (finished || generation != checkGeneration) return@postDelayed
            val view = webView ?: return@postDelayed
            view.evaluateJavascript(CHECK_PAGE_JS) { raw ->
                if (finished || generation != checkGeneration) return@evaluateJavascript
                val info = runCatching { JSONObject(raw) }.getOrNull() ?: return@evaluateJavascript
                handlePageInfo(info)
            }
        }, 700)
    }

    private fun handlePageInfo(info: JSONObject) {
        val url = info.optString("url").ifBlank { currentPageUrl }
        val title = info.optString("title")
        val isLogin = info.optBoolean("login")
        val edu = info.optBoolean("edu")
        if (isLogin) {
            handleLoginPage(url, title)
        } else if (professionalMode) {
            handleProfessionalPage(url)
        } else if (edu || looksLikeAcademic(url)) {
            canContinue = false
            handleLoggedInPage(url)
        } else {
            // 非登录页、但页面还没出现登录后的教务特征：留给用户手动点「继续读取」。
            canContinue = true
            loginPageShown = false
            overlay = false
        }
    }

    private fun handleLoginPage(url: String, title: String) {
        if (finished) return
        fetching = false
        overlay = false
        canContinue = false
        loginPageShown = true
        showExtract = false
        professionalMode = false
        val casPage = url.contains("rod_cas_server") ||
            title.contains("统一认证") ||
            title.contains("统一身份认证")
        hint = if (casPage) {
            "请在学校统一认证页面完成登录（验证码也在该页面输入）"
        } else {
            "请在学校官方登录页面完成登录；完成后会自动进入教务系统"
        }
        if (AcademicSessionStore.isLoggedIn(this)) {
            AcademicSessionStore.clearSession(this)
        }
        // 学校 CAS 的登录框在高版本 WebView 里偶尔会被 100% 高度容器裁掉
        // （只看到背景 Logo）。注入一层只影响布局的兼容样式；若仍不可见，
        // 会退到把登录框改为普通文档流，保证输入框和登录按钮能滚动到。
        webView?.evaluateJavascript(LOGIN_LAYOUT_FIX_JS, null)
    }

    private fun looksLikeAcademic(url: String): Boolean {
        val lower = url.lowercase()
        return listOf(
            "/edu_major", "/jwglxt", "/xtgl/", "/kbcx/", "/cjcx/", "/kwgl/", "/cdjy/",
        ).any { lower.contains(it) }
    }

    private fun handleLoggedInPage(url: String) {
        if (finished || fetching) return
        loginPageShown = false
        if (professionalMode) {
            handleProfessionalPage(url)
            return
        }
        if (!looksLikeAcademic(url) && !isTrustedSchoolHost(url)) return
        val primary = AcademicUrls.primaryBase(url)
        if (primary.isBlank()) {
            finishWithError("已登录，但没有找到教务系统的上下文地址")
            return
        }
        AcademicSessionStore.saveSession(this, primary, url)
        if (isProfessionalSystem(url)) {
            enterProfessionalMode()
            return
        }
        fetching = true
        overlay = true
        canContinue = false
        hint = "已登录，正在读取教务数据…"
        pendingSchedule = null
        fetchPhase = PHASE_MAIN
        startFetch(primary, url, AcademicUrls.candidateBases(url).ifEmpty { listOf(primary) })
    }

    private fun isTrustedSchoolHost(url: String): Boolean =
        url.startsWith(AcademicDefaults.WEBVPN_ORIGIN) || url.contains(".vpn.htc.edu.cn")

    /**
     * 学校当前的教务是「专业管理系统」（/edu_major 下的 .do 页面，如 stuMainPage.do），
     * 不是参考项目里的新版正方 /jwglxt 接口。这类页面不自动套用正方接口，
     * 而是让用户在 WebView 里打开官方「排课管理 > 课表 > 学生课表」后再读取当前页。
     */
    private fun isProfessionalSystem(url: String): Boolean {
        val lower = url.lowercase()
        if (!lower.contains("/edu_major")) return false
        val zhengfangMarkers = listOf("/jwglxt", "/xtgl/", "/kbcx/", "/cjcx/", "/kwgl/", "/cdjy/")
        return zhengfangMarkers.none { lower.contains(it) }
    }

    private fun professionalHint(): String = if (kind == KIND_SCHEDULE) {
        "已登录专业管理系统；请打开「排课管理 > 课表 > 学生课表」，到课表页后点右上角「读取本页」"
    } else {
        "当前教务是专业管理系统；该查询暂未适配，请在页面中直接查看，关闭后返回"
    }

    private fun enterProfessionalMode() {
        professionalMode = true
        fetching = false
        overlay = false
        canContinue = false
        loginPageShown = false
        showExtract = kind == KIND_SCHEDULE
        hint = professionalHint()
    }

    private fun handleProfessionalPage(url: String) {
        if (finished || fetching) return
        val primary = AcademicUrls.primaryBase(url)
        if (primary.isNotBlank()) {
            AcademicSessionStore.saveSession(this, primary, url)
        }
        fetching = false
        overlay = false
        canContinue = false
        loginPageShown = false
        showExtract = kind == KIND_SCHEDULE
        hint = professionalHint()
    }

    private fun startFetch(base: String, pageUrl: String, bases: List<String>) {
        val term = AcademicTerm(year, termNo)
        val allBases = LinkedHashSet<String>().apply {
            addAll(bases)
            add(base)
            val saved = AcademicSessionStore.baseUrl(this@AcademicWebActivity)
            if (saved.isNotBlank()) add(saved)
        }.map { if (it.endsWith("/")) it else "$it/" }
        val candidates = when (fetchPhase) {
            PHASE_TERM_START -> AcademicUrls.candidates(
                KIND_TERM_START, allBases, year, term,
            )
            else -> AcademicUrls.candidates(
                kind,
                allBases,
                year,
                term,
                if (kind == KIND_EMPTY_ROOMS) {
                    AcademicUrls.RoomQuery(year, term, week, weekday, sectionsMask, campusId)
                } else {
                    null
                },
            )
        }
        if (candidates.isEmpty()) {
            if (fetchPhase == PHASE_TERM_START) {
                finishScheduleWithoutTermStart()
            } else {
                finishWithError("没有可用的教务查询接口（请确认教务版本）")
            }
            return
        }
        val requestId = "acad-${System.nanoTime()}"
        activeRequestIsPage = false
        activeRequestId = requestId
        activeMeta = ""
        activeTotal = -1
        activeParts.clear()
        val array = JSONArray()
        for (candidate in candidates) {
            array.put(JSONObject().apply {
                put("url", candidate.url)
                put("method", candidate.method)
                put("body", candidate.body ?: JSONObject.NULL)
                put("accept", candidate.accept)
            })
        }
        val js = FETCH_JS
            .replace("__REQUEST_ID__", JSONObject.quote(requestId))
            .replace("__CANDIDATES__", array.toString())
        fetchTimeout?.let { handler.removeCallbacks(it) }
        val timeout = Runnable {
            if (fetching && !finished) onRequestTimeout()
        }
        fetchTimeout = timeout
        handler.postDelayed(timeout, 50_000)
        webView?.evaluateJavascript(js, null)
    }

    private fun handleChunk(requestId: String, meta: String, seq: Int, total: Int, text: String) {
        if (requestId != activeRequestId || total <= 0 || total > 2000) return
        if (activeTotal < 0) activeTotal = total
        if (activeTotal != total || seq !in 0 until total) return
        activeMeta = meta
        activeParts[seq] = text
        if (activeParts.size != total) return
        val joined = buildString {
            for (i in 0 until total) append(activeParts[i].orEmpty())
        }
        val metaObject = runCatching { JSONObject(meta) }.getOrNull() ?: JSONObject()
        val isPage = activeRequestIsPage
        activeRequestIsPage = false
        activeRequestId = ""
        activeParts.clear()
        activeTotal = -1
        if (isPage) {
            onPageHtml(metaObject, joined)
        } else {
            onFetchText(metaObject, joined)
        }
    }

    private fun extractCurrentPage() {
        if (finished || fetching || !professionalMode) return
        val view = webView ?: return
        hint = "正在读取当前页面…"
        overlay = true
        canContinue = false
        showExtract = false
        fetching = true
        activeRequestIsPage = true
        val requestId = "page-${System.nanoTime()}"
        activeRequestId = requestId
        activeMeta = ""
        activeTotal = -1
        activeParts.clear()
        val js = EXTRACT_PAGE_JS.replace("__REQUEST_ID__", JSONObject.quote(requestId))
        fetchTimeout?.let { handler.removeCallbacks(it) }
        val timeout = Runnable {
            if (fetching && !finished) onRequestTimeout()
        }
        fetchTimeout = timeout
        handler.postDelayed(timeout, 30_000)
        view.evaluateJavascript(js, null)
    }

    private fun onPageHtml(meta: JSONObject, html: String) {
        if (finished) return
        fetching = false
        overlay = false
        activeRequestIsPage = false
        fetchTimeout?.let { handler.removeCallbacks(it) }
        val term = AcademicTerm(year, termNo)
        // 读取本页时同时留一份本地结构快照（已去掉脚本/隐藏字段和查询参数值），
        // 便于识别失败或字段偏差时按学校实际页面适配；不联网。
        val saved = AcademicDebug.saveSnapshot(this, meta, html)
        val report = runCatching { AcademicParsers.parseSchedule(html, year, term) }.getOrNull()
        if (report != null && report.courses.isNotEmpty()) {
            finishSchedule(report)
            return
        }
        professionalMode = true
        showExtract = kind == KIND_SCHEDULE
        hint = if (kind == KIND_SCHEDULE) {
            "未识别到课表；请确认已打开「排课管理 > 课表 > 学生课表」再点右上角「读取本页」"
        } else {
            "当前教务是专业管理系统；该查询暂未适配，请在页面中直接查看"
        }
        Toast.makeText(
            this,
            if (saved != null) "未识别到课表，已保存当前页快照：$saved"
            else "未识别到课表，请确认在课表页后重试",
            Toast.LENGTH_LONG,
        ).show()
    }

    private fun onRequestTimeout() {
        if (finished) return
        if (!activeRequestIsPage) {
            finishWithError("读取教务数据超时，请稍后重试")
            return
        }
        fetching = false
        overlay = false
        activeRequestIsPage = false
        activeRequestId = ""
        activeParts.clear()
        activeTotal = -1
        fetchTimeout?.let { handler.removeCallbacks(it) }
        showExtract = kind == KIND_SCHEDULE
        hint = "读取当前页面超时，请重试"
        Toast.makeText(this, "读取当前页面超时，请重试", Toast.LENGTH_SHORT).show()
    }

    private fun onFetchText(meta: JSONObject, text: String) {
        if (finished) return
        val status = meta.optInt("status")
        val expired = meta.optBoolean("expired")
        if (fetchPhase == PHASE_TERM_START) {
            if (expired) {
                AcademicSessionStore.clearSession(this)
                finishScheduleWithoutTermStart()
                return
            }
            val term = AcademicTerm(year, termNo)
            val termStart = if (status in 200..299) {
                AcademicParsers.parseTermStart(text, year, term)
            } else {
                ""
            }
            val report = pendingSchedule
            if (report == null) {
                finishWithError("校历读取结果无法合并")
                return
            }
            finishSchedule(report.copy(termStart = termStart))
            return
        }
        if (expired) {
            handleSessionExpired()
            return
        }
        val term = AcademicTerm(year, termNo)
        when (kind) {
            KIND_SCHEDULE -> {
                val report = AcademicParsers.parseSchedule(text, year, term)
                if (report == null || report.courses.isEmpty()) {
                    finishWithError(parseFailure("课表", status, text, meta))
                    return
                }
                pendingSchedule = report
                if (wantTermStart) {
                    fetchPhase = PHASE_TERM_START
                    val successfulUrl = meta.optString("finalUrl").ifBlank { meta.optString("url") }
                    val bases = AcademicUrls.candidateBases(successfulUrl).ifEmpty {
                        AcademicUrls.candidateBases(currentPageUrl)
                    }
                    hint = "课表已读取，正在获取校历开学日期…"
                    startFetch(
                        AcademicSessionStore.baseUrl(this).ifBlank { bases.firstOrNull().orEmpty() },
                        currentPageUrl,
                        bases,
                    )
                } else {
                    finishSchedule(report)
                }
            }
            KIND_SCORES -> {
                val report = AcademicParsers.parseScores(text, term)
                if (report == null) {
                    finishWithError(parseFailure("成绩", status, text, meta))
                } else {
                    finishSuccess(report.toJson(), "已获取 ${report.items.size} 条成绩")
                }
            }
            KIND_EXAMS -> {
                val report = AcademicParsers.parseExams(text, term)
                if (report == null) {
                    finishWithError(parseFailure("考试安排", status, text, meta))
                } else {
                    finishSuccess(report.toJson(), "已获取 ${report.items.size} 条考试安排")
                }
            }
            KIND_MESSAGES -> {
                val report = AcademicParsers.parseMessages(text)
                if (report == null) {
                    finishWithError(parseFailure("教务消息", status, text, meta))
                } else {
                    finishSuccess(report.toJson(), "已获取 ${report.items.size} 条教务消息")
                }
            }
            KIND_EMPTY_ROOMS -> {
                val report = AcademicParsers.parseEmptyRooms(
                    text,
                    AcademicUrls.RoomQuery(year, term, week, weekday, sectionsMask, campusId),
                )
                if (report == null) {
                    finishWithError(parseFailure("空闲教室", status, text, meta))
                } else {
                    finishSuccess(report.toJson(), "找到 ${report.items.size} 间空闲教室")
                }
            }
            else -> finishWithError("不支持的教务查询类型")
        }
    }

    private fun parseFailure(what: String, status: Int, text: String, meta: JSONObject): String {
        val preview = text
            .replace(Regex("""<script[\s\S]*?</script>""", RegexOption.IGNORE_CASE), " ")
            .replace(Regex("""<style[\s\S]*?</style>""", RegexOption.IGNORE_CASE), " ")
            .replace(Regex("""<[^>]+>"""), " ")
            .replace(Regex("""\s+"""), " ")
            .trim()
            .take(120)
        val error = meta.optString("error")
        return buildString {
            append("${what}接口没有返回可识别的数据")
            if (status > 0) append("（HTTP $status）")
            if (error.isNotBlank()) append("：$error")
            if (preview.isNotBlank()) append("：$preview")
        }
    }

    private fun handleSessionExpired() {
        fetching = false
        overlay = false
        canContinue = false
        activeRequestId = ""
        activeParts.clear()
        activeTotal = -1
        fetchTimeout?.let { handler.removeCallbacks(it) }
        AcademicSessionStore.clearSession(this)
        loginRetries += 1
        if (loginRetries > 1) {
            finishWithError("教务登录态仍然无效，请退出重试或稍后再试")
            return
        }
        hint = "登录已过期，请重新完成学校统一身份认证"
        lastLoadUrl = AcademicDefaults.ACADEMIC_ENTRY
        webView?.loadUrl(AcademicDefaults.ACADEMIC_ENTRY)
    }

    private fun finishSchedule(report: ScheduleReport) {
        val json = report.toJson()
        val message = buildString {
            append("已同步 ${report.courses.size} 门课程")
            if (report.termStart.isNotBlank()) append("，开学日期 ${report.termStart}")
        }
        finishSuccess(json, message)
    }

    private fun finishScheduleWithoutTermStart() {
        val report = pendingSchedule
        if (report == null) {
            finishWithError("课表数据丢失，请重试")
        } else {
            finishSchedule(report)
        }
    }

    private fun finishSuccess(data: JSONObject, message: String) {
        val result = JSONObject().apply {
            put("ok", true)
            put("kind", kind)
            put("message", message)
            put("data", data)
        }
        finishWithResult(result)
    }

    private fun finishWithError(message: String) {
        val result = JSONObject().apply {
            put("ok", false)
            put("kind", kind)
            put("message", message)
        }
        finishWithResult(result)
    }

    private fun finishWithResult(result: JSONObject) {
        if (finished) return
        finished = true
        fetching = false
        fetchTimeout?.let { handler.removeCallbacks(it) }
        handler.removeCallbacksAndMessages(null)
        setResult(Activity.RESULT_OK, Intent().putExtra(EXTRA_RESULT, result.toString()))
        finish()
    }

    private fun closeCanceled() {
        if (finished) return
        finished = true
        handler.removeCallbacksAndMessages(null)
        setResult(Activity.RESULT_CANCELED)
        finish()
    }

    override fun onDestroy() {
        finished = true
        handler.removeCallbacksAndMessages(null)
        runCatching {
            webView?.removeJavascriptInterface(JS_BRIDGE_NAME)
            webView?.stopLoading()
            webView?.destroy()
        }
        webView = null
        super.onDestroy()
    }

    companion object {
        const val EXTRA_RESULT = "academic_result"
        const val EXTRA_KIND = "kind"
        const val EXTRA_YEAR = "year"
        const val EXTRA_TERM = "term"
        const val EXTRA_WEEK = "week"
        const val EXTRA_WEEKDAY = "weekday"
        const val EXTRA_SECTIONS_MASK = "sections_mask"
        const val EXTRA_CAMPUS_ID = "campus_id"
        const val EXTRA_WANT_TERM_START = "want_term_start"
        const val EXTRA_FORCE_LOGIN = "force_login"

        const val KIND_SCHEDULE = "schedule"
        const val KIND_SCORES = "scores"
        const val KIND_EXAMS = "exams"
        const val KIND_MESSAGES = "messages"
        const val KIND_EMPTY_ROOMS = "empty_rooms"
        const val KIND_TERM_START = "term_start"

        private const val PHASE_MAIN = "main"
        private const val PHASE_TERM_START = "term_start"
        private const val JS_BRIDGE_NAME = "HezhiAcademic"

        fun intent(
            context: Context,
            kind: String,
            year: Int,
            term: AcademicTerm,
            week: Int = 1,
            weekday: Int = 1,
            sectionsMask: Int = 0,
            campusId: String = "",
            wantTermStart: Boolean = false,
            forceLogin: Boolean = false,
        ): Intent = Intent(context, AcademicWebActivity::class.java).apply {
            putExtra(EXTRA_KIND, kind)
            putExtra(EXTRA_YEAR, year)
            putExtra(EXTRA_TERM, term.term)
            putExtra(EXTRA_WEEK, week)
            putExtra(EXTRA_WEEKDAY, weekday)
            putExtra(EXTRA_SECTIONS_MASK, sectionsMask)
            putExtra(EXTRA_CAMPUS_ID, campusId)
            putExtra(EXTRA_WANT_TERM_START, wantTermStart)
            putExtra(EXTRA_FORCE_LOGIN, forceLogin)
        }

        private val CHECK_PAGE_JS = """
            (function(){
              try {
                var url = location.href;
                var title = document.title || '';
                var body = (document.body && (document.body.innerText || document.body.textContent)) || '';
                // 只把“可见的密码框”当作通用登录页信号。专业管理系统的主页面/弹窗里
                // 可能藏着修改密码的 input[type=password]，不能因此误判成登录页。
                var passwordInputs = document.querySelectorAll('input[type="password"]');
                var hasVisiblePassword = false;
                for (var pi = 0; pi < passwordInputs.length; pi++) {
                  var pel = passwordInputs[pi];
                  var pstyle = window.getComputedStyle(pel);
                  if (pel.offsetParent !== null && pstyle.display !== 'none' &&
                      pstyle.visibility !== 'hidden' && pstyle.opacity !== '0') {
                    hasVisiblePassword = true;
                    break;
                  }
                }
                var zfLogin = !!document.querySelector('#yhm') || url.indexOf('login_slogin') >= 0;
                var casLogin = url.indexOf('rod_cas_server') >= 0 ||
                  !!document.querySelector('#com_from') ||
                  !!document.querySelector('input[name="execution"]');
                var loginHint = /login|signin/i.test(url) || /登录|认证/.test(title);
                var edu = /edu_major|jwglxt|xtgl|kbcx/.test(url) ||
                  title.indexOf('教务') >= 0 ||
                  body.indexOf('教务系统') >= 0 ||
                  body.indexOf('教务管理') >= 0;
                return {
                  url: url, title: title,
                  login: !!(zfLogin || casLogin || (hasVisiblePassword && loginHint)),
                  edu: edu,
                  text: body.substring(0, 80)
                };
              } catch (e) {
                return {url: location.href, title: '', login: false, edu: true, error: String(e)};
              }
            })()
        """.trimIndent()

        /** 读取当前页面（含同源 iframe）的 HTML，供「读取本页」解析或保存诊断快照。 */
        private val EXTRACT_PAGE_JS = """
            (function(){
              var reqId = __REQUEST_ID__;
              try {
                var html = document.documentElement ? document.documentElement.outerHTML : '';
                var frames = document.querySelectorAll('iframe, frame');
                for (var i = 0; i < frames.length; i++) {
                  try {
                    var doc = frames[i].contentDocument;
                    if (doc && doc.documentElement) {
                      html += '\n<!--HEZHI-IFRAME-START ' + (frames[i].src || '') + '-->\n' +
                        doc.documentElement.outerHTML + '\n<!--HEZHI-IFRAME-END-->\n';
                    }
                  } catch (e) {}
                }
                var meta = JSON.stringify({
                  status: 200, kind: 'page',
                  url: location.href, title: document.title || ''
                });
                var chunkSize = 100000;
                var total = Math.max(1, Math.ceil(html.length / chunkSize));
                for (var j = 0; j < total; j++) {
                  try {
                    HezhiAcademic.onChunk(
                      reqId, meta, j, total,
                      html.substring(j * chunkSize, (j + 1) * chunkSize)
                    );
                  } catch (e) {}
                }
              } catch (e) {
                try {
                  HezhiAcademic.onChunk(
                    reqId,
                    JSON.stringify({status: 0, kind: 'page', error: String(e)}),
                    0, 1, ''
                  );
                } catch (x) {}
              }
            })()
        """.trimIndent()

        /**
         * 学校 CAS 登录页（rod_cas_server）在部分 Android WebView 中会出现：
         * body 的 100% 高度没有撑开，.bg 高度为 0、overflow:hidden 把 .loginbox 裁掉，
         * 用户只看到 #ebebeb 背景和学校 Logo。先只修正高度；若 500ms 后
         * #com_from 仍不可见，再把登录框改为普通文档流并强制用户名表单显示。
         * 只影响带 #com_from/.loginbox 的页面（CAS），修改页面布局不改登录逻辑。
         */
        private val LOGIN_LAYOUT_FIX_JS = """
            (function(){
              try {
                if (window.__hezhitongAcademicLoginFix) return;
                if (!document.querySelector('#com_from') && !document.querySelector('.loginbox')) return;
                window.__hezhitongAcademicLoginFix = true;
                var style = document.getElementById('hezhitong-academic-login-fix');
                if (!style) {
                  style = document.createElement('style');
                  style.id = 'hezhitong-academic-login-fix';
                  (document.head || document.documentElement).appendChild(style);
                }
                var base = 'html,body{height:100%!important;min-height:100%!important;}' +
                  '.bg{height:100vh!important;min-height:100vh!important;overflow-y:auto!important;}' +
                  '.loginbox{display:block!important;visibility:visible!important;opacity:1!important;}';
                style.textContent = base;
                function formVisible() {
                  var form = document.querySelector('#com_from');
                  if (!form) return false;
                  var computed = window.getComputedStyle(form);
                  if (computed.display === 'none' || computed.visibility === 'hidden' ||
                      parseFloat(computed.opacity || '1') < 0.05) return false;
                  var rect = form.getBoundingClientRect();
                  var height = window.innerHeight || document.documentElement.clientHeight;
                  var bg = document.querySelector('.bg');
                  if (bg) {
                    var bgRect = bg.getBoundingClientRect();
                    if (bgRect.height < 100) return false;
                  }
                  var visibleTop = Math.max(rect.top, 0);
                  var visibleBottom = Math.min(rect.bottom, height);
                  return rect.width > 80 && rect.height > 80 &&
                    (visibleBottom - visibleTop) > 80;
                }
                setTimeout(function(){
                  if (formVisible()) return;
                  style.textContent = base +
                    'html,body{height:auto!important;min-height:100%!important;overflow-y:auto!important;}' +
                    '.bg{height:auto!important;min-height:100vh!important;overflow:visible!important;padding:16px 0!important;}' +
                    '.loginbox{position:relative!important;top:auto!important;left:auto!important;transform:none!important;margin:16px auto!important;width:92%!important;height:auto!important;min-height:0!important;overflow:visible!important;display:block!important;visibility:visible!important;opacity:1!important;}' +
                    '.loginbox .left{display:none!important;}' +
                    '.loginbox .right{display:block!important;position:static!important;float:none!important;width:100%!important;height:auto!important;opacity:1!important;transform:none!important;background:rgba(0,0,0,.82)!important;}' +
                    '.loginbox .right_mobile{display:none!important;}' +
                    '.loginbox .mmm{display:none!important;}' +
                    '.loginbox #com_from{display:block!important;margin:16px!important;}' +
                    '.loginbox #com_from h3{color:#fff!important;}' +
                    '.loginbox .forget{position:static!important;display:block!important;margin:8px 16px 16px!important;color:#9fd3a8!important;}' +
                    '.mobile{display:none!important;}';
                }, 500);
              } catch (e) {}
            })()
        """.trimIndent()

        /**
         * 在已登录页面里依次尝试候选接口。用 XMLHttpRequest（而不是 fetch）是因为
         * 学校 WebVPN 的前端脚本会改写 XHR 路径，和教务系统自己的 jQuery 请求走同一条路。
         * 结果通过 JS 接口分块回传，避免大课表 JSON 超过 WebView 单次回传上限。
         */
        private val FETCH_JS = """
            (function(){
              var reqId = __REQUEST_ID__;
              var candidates = __CANDIDATES__;
              function send(meta, text) {
                text = text || '';
                var chunkSize = 100000;
                var total = Math.max(1, Math.ceil(text.length / chunkSize));
                var metaText = JSON.stringify(meta);
                for (var i = 0; i < total; i++) {
                  try {
                    HezhiAcademic.onChunk(
                      reqId, metaText, i, total,
                      text.substring(i * chunkSize, (i + 1) * chunkSize)
                    );
                  } catch (e) {}
                }
              }
              function request(c) {
                return new Promise(function(resolve) {
                  try {
                    var xhr = new XMLHttpRequest();
                    xhr.open(c.method, c.url, true);
                    xhr.withCredentials = true;
                    xhr.timeout = 20000;
                    xhr.setRequestHeader('X-Requested-With', 'XMLHttpRequest');
                    xhr.setRequestHeader('Accept', 'application/json, text/javascript, */*; q=0.01');
                    if (c.method !== 'GET' && c.body) {
                      xhr.setRequestHeader('Content-Type', 'application/x-www-form-urlencoded;charset=UTF-8');
                    }
                    xhr.onreadystatechange = function() {
                      if (xhr.readyState === 4) {
                        resolve({
                          status: xhr.status,
                          text: xhr.responseText || '',
                          url: c.url,
                          finalUrl: xhr.responseURL || c.url
                        });
                      }
                    };
                    xhr.onerror = function() {
                      resolve({status: 0, text: '', url: c.url, finalUrl: c.url, error: '网络错误'});
                    };
                    xhr.ontimeout = function() {
                      resolve({status: 0, text: '', url: c.url, finalUrl: c.url, error: '请求超时'});
                    };
                    xhr.send(c.method === 'GET' ? null : (c.body || null));
                  } catch (e) {
                    resolve({status: 0, text: '', url: c.url, finalUrl: c.url, error: String(e)});
                  }
                });
              }
              (async function() {
                var lastMeta = {status: 0, url: '', finalUrl: '', error: '没有可用的教务接口'};
                var lastText = '';
                for (var i = 0; i < candidates.length; i++) {
                  var c = candidates[i];
                  var r = await request(c);
                  var text = r.text || '';
                  var meta = {
                    status: r.status || 0,
                    url: r.url || c.url,
                    finalUrl: r.finalUrl || c.url
                  };
                  if (r.error) meta.error = r.error;
                  if (/id="yhm"|login_slogin|name="execution"/.test(text)) {
                    meta.expired = true;
                    send(meta, text);
                    return;
                  }
                  var ok = false;
                  if (c.accept === 'schedule') {
                    ok = text.indexOf('kbList') >= 0 ||
                      (text.indexOf('<table') >= 0 && text.indexOf('kbcontent') >= 0);
                  } else if (c.accept === 'json') {
                    var trimmed = text.replace(/^\s+/, '');
                    ok = trimmed.charAt(0) === '{' || trimmed.charAt(0) === '[';
                  } else if (c.accept === 'html') {
                    ok = text.length > 20 && /<[a-zA-Z]/.test(text);
                  }
                  if (ok) {
                    send(meta, text);
                    return;
                  }
                  lastMeta = meta;
                  lastText = text;
                }
                send(lastMeta, lastText);
              })();
            })();
        """.trimIndent()
    }
}

@SuppressLint("SetJavaScriptEnabled")
@Composable
private fun AcademicWebScreen(
    title: String,
    hint: String,
    overlay: Boolean,
    pageError: String?,
    canContinue: Boolean,
    showReload: Boolean,
    showExtract: Boolean,
    onClose: () -> Unit,
    onContinue: () -> Unit,
    onReload: () -> Unit,
    onExtract: () -> Unit,
    onRetry: () -> Unit,
    onErrorClose: () -> Unit,
    onCreateWebView: (Context) -> WebView,
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(HezhiColors.Air)
            .statusBarsPadding(),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            GlassIconButton(
                icon = Icons.Rounded.Close,
                contentDescription = "关闭",
                onClick = onClose,
            )
            Spacer(Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    color = HezhiColors.Ink,
                )
                Text(
                    text = hint,
                    style = MaterialTheme.typography.bodySmall,
                    color = HezhiColors.Titanium,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            if (showExtract) {
                TextButton(onClick = onExtract) {
                    Text(
                        text = "读取本页",
                        style = MaterialTheme.typography.labelMedium,
                        color = HezhiColors.Ink,
                    )
                }
            } else if (showReload) {
                TextButton(onClick = onReload) {
                    Text(
                        text = "刷新",
                        style = MaterialTheme.typography.labelMedium,
                        color = HezhiColors.Ink,
                    )
                }
            } else if (canContinue) {
                TextButton(onClick = onContinue) {
                    Text(
                        text = "继续读取",
                        style = MaterialTheme.typography.labelMedium,
                        color = HezhiColors.Ink,
                    )
                }
            }
        }
        Box(modifier = Modifier.fillMaxWidth().weight(1f)) {
            AndroidView(
                modifier = Modifier.fillMaxSize(),
                factory = { context -> onCreateWebView(context) },
                update = { },
            )
            if (overlay) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(HezhiColors.Paper.copy(alpha = 0.94f)),
                    contentAlignment = Alignment.Center,
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        CircularProgressIndicator(
                            color = HezhiPageTokens.PrimaryButton,
                            strokeWidth = 3.dp,
                        )
                        Spacer(Modifier.height(14.dp))
                        Text(
                            text = hint,
                            style = MaterialTheme.typography.bodyMedium,
                            color = HezhiColors.Titanium,
                        )
                    }
                }
            }
            if (pageError != null) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(HezhiColors.Air),
                    contentAlignment = Alignment.Center,
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 28.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Text(
                            text = "教务页面没有打开",
                            style = MaterialTheme.typography.titleLarge,
                            color = HezhiColors.Ink,
                        )
                        Spacer(Modifier.height(8.dp))
                        Text(
                            text = pageError,
                            style = MaterialTheme.typography.bodyMedium,
                            color = HezhiColors.Titanium,
                        )
                        Spacer(Modifier.height(18.dp))
                        Row {
                            HezhiPrimaryButton(text = "重试", onClick = onRetry)
                            Spacer(Modifier.width(10.dp))
                            HezhiSecondaryButton(text = "关闭", onClick = onErrorClose)
                        }
                    }
                }
            }
        }
    }
}
