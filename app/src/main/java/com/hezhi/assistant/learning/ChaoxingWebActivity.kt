package com.hezhi.assistant.learning

import android.annotation.SuppressLint
import android.app.Activity
import android.content.Intent
import android.graphics.Color as AndroidColor
import android.net.Uri
import android.os.Bundle
import android.webkit.CookieManager
import android.webkit.WebChromeClient
import android.webkit.WebResourceError
import android.webkit.WebResourceRequest
import android.webkit.WebResourceResponse
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.OpenInBrowser
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import com.hezhi.assistant.ui.GlassIconButton
import com.hezhi.assistant.ui.theme.HezhiAppearance
import com.hezhi.assistant.ui.theme.HezhiColors
import com.hezhi.assistant.ui.theme.HezhiTheme
import com.hezhi.assistant.diagnostics.DiagLog

/**
 * 学习通官方网页容器：
 * - MODE_LOGIN：打开学习通登录页，用户自己在其中完成验证码/扫码；登录成功后
 *   自动同步 Cookie 回 OnHttp 会话并返回。若接口登录要求额外验证，也可走这里。
 * - MODE_TASK：用已保存会话打开学习通任务页面，用户本人在官方页面完成
 *   作业/签到/考试；关闭后回到 App 刷新状态。App 不代替用户提交。
 */
class ChaoxingWebActivity : ComponentActivity() {
    private var webViewRef: WebView? = null
    private var finishedHandled = false

    private val mode: String by lazy { intent.getStringExtra(EXTRA_MODE) ?: MODE_TASK }
    private val pageTitle: String by lazy { intent.getStringExtra(EXTRA_TITLE) ?: "学习通" }
    private val initialUrl: String by lazy {
        if (mode == MODE_LOGIN) "https://i.chaoxing.com/base"
        else intent.getStringExtra(EXTRA_URL) ?: "https://i.chaoxing.com/base"
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        SessionStore.init(this)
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
        setContent {
            HezhiTheme {
                BackHandler { closeAndSync() }
                ChaoxingWebScreen(
                    title = pageTitle,
                    mode = mode,
                    initialUrl = initialUrl,
                    onClose = { closeAndSync() },
                    onOpenExternal = { link ->
                        runCatching {
                            startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(link)))
                        }
                    },
                    onOpenExternalClick = {
                        webViewRef?.url?.let { link ->
                            runCatching {
                                startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(link)))
                            }
                        }
                    },
                    onWebViewCreated = { webView ->
                        webViewRef = webView
                    },
                    onPageFinished = { view, url ->
                        if (mode == MODE_LOGIN && url.startsWith("https://i.chaoxing.com") &&
                            !url.contains("passport", ignoreCase = true)
                        ) {
                            view.postDelayed({
                                if (!finishedHandled) {
                                    CookieManager.getInstance().flush()
                                    SessionStore.syncFromWebView()
                                    if (SessionStore.hasLoginCookie()) {
                                        finishedHandled = true
                                        setResult(Activity.RESULT_OK)
                                        finish()
                                    }
                                }
                            }, 900)
                        }
                    },
                )
            }
        }
    }

    private fun closeAndSync() {
        if (finishedHandled) return
        finishedHandled = true
        CookieManager.getInstance().flush()
        val count = SessionStore.syncFromWebView()
        setResult(
            if (mode == MODE_LOGIN && count == 0) Activity.RESULT_CANCELED else Activity.RESULT_OK
        )
        finish()
    }

    override fun onDestroy() {
        runCatching { webViewRef?.destroy() }
        webViewRef = null
        super.onDestroy()
    }

    companion object {
        const val EXTRA_MODE = "mode"
        const val EXTRA_URL = "url"
        const val EXTRA_TITLE = "title"
        const val MODE_LOGIN = "login"
        const val MODE_TASK = "task"
    }
}

@SuppressLint("SetJavaScriptEnabled")
@Composable
private fun ChaoxingWebScreen(
    title: String,
    mode: String,
    initialUrl: String,
    onClose: () -> Unit,
    onOpenExternal: (String) -> Unit,
    onOpenExternalClick: () -> Unit,
    onWebViewCreated: (WebView) -> Unit,
    onPageFinished: (WebView, String) -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(HezhiColors.Air),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(horizontal = 16.dp, vertical = 10.dp),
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
                    text = if (mode == ChaoxingWebActivity.MODE_LOGIN) {
                        "请在学习通官方页面完成登录；成功后会自动返回"
                    } else {
                        "在官方页面完成后关闭返回，App 会刷新待办状态"
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = HezhiColors.Titanium,
                    maxLines = 2,
                )
            }
            if (mode == ChaoxingWebActivity.MODE_LOGIN) {
                TextButton(onClick = onClose) {
                    Text(
                        text = "已完成登录",
                        style = MaterialTheme.typography.labelMedium,
                        color = HezhiColors.Ink,
                    )
                }
            } else {
                GlassIconButton(
                    icon = Icons.Rounded.OpenInBrowser,
                    contentDescription = "在浏览器打开",
                    onClick = onOpenExternalClick,
                )
            }
        }
        AndroidView(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
            factory = { context ->
                WebView(context).apply {
                    setBackgroundColor(AndroidColor.WHITE)
                    settings.javaScriptEnabled = true
                    settings.domStorageEnabled = true
                    settings.databaseEnabled = true
                    settings.useWideViewPort = true
                    settings.loadWithOverviewMode = true
                    settings.mixedContentMode = WebSettings.MIXED_CONTENT_COMPATIBILITY_MODE
                    settings.javaScriptCanOpenWindowsAutomatically = true
                    settings.setSupportMultipleWindows(false)
                    webChromeClient = WebChromeClient()
                    webViewClient = object : WebViewClient() {
                        override fun shouldOverrideUrlLoading(
                            view: WebView?,
                            request: WebResourceRequest?,
                        ): Boolean {
                            val target = request?.url?.toString() ?: return false
                            if (target.startsWith("http://") || target.startsWith("https://")) return false
                            onOpenExternal(target)
                            return true
                        }

                        override fun onPageFinished(view: WebView?, url: String?) {
                            super.onPageFinished(view, url)
                            if (url != null) {
                                DiagLog.record(
                                    "学习通网页",
                                    "页面加载完成 url=${DiagLog.safeUrl(url)} title=${view?.title.orEmpty()}",
                                )
                            }
                            if (view != null && url != null) onPageFinished(view, url)
                        }

                        override fun onReceivedError(
                            view: WebView?,
                            request: WebResourceRequest?,
                            error: WebResourceError?,
                        ) {
                            super.onReceivedError(view, request, error)
                            if (request?.isForMainFrame == true) {
                                DiagLog.record(
                                    "学习通网页",
                                    "主页面加载失败 url=${request.url?.let { DiagLog.safeUrl(it.toString()) }} " +
                                        "code=${error?.errorCode} ${DiagLog.redact(error?.description?.toString().orEmpty())}",
                                )
                            }
                        }

                        override fun onReceivedHttpError(
                            view: WebView?,
                            request: WebResourceRequest?,
                            errorResponse: WebResourceResponse?,
                        ) {
                            super.onReceivedHttpError(view, request, errorResponse)
                            if (request?.isForMainFrame == true) {
                                DiagLog.record(
                                    "学习通网页",
                                    "主页面 HTTP ${errorResponse?.statusCode} url=${request.url?.let { DiagLog.safeUrl(it.toString()) }}",
                                )
                            }
                        }
                    }
                    SessionStore.injectIntoWebView(this, initialUrl)
                    loadUrl(initialUrl)
                    onWebViewCreated(this)
                }
            },
            update = { },
        )
    }
}
