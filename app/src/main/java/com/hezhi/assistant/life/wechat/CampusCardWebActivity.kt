package com.hezhi.assistant.life.wechat

import android.annotation.SuppressLint
import android.content.Context
import android.content.Intent
import android.graphics.Color as AndroidColor
import android.net.Uri
import android.os.Bundle
import android.webkit.WebChromeClient
import android.webkit.WebResourceError
import android.webkit.WebResourceRequest
import android.webkit.WebResourceResponse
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
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.OpenInBrowser
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import com.hezhi.assistant.diagnostics.DiagLog
import com.hezhi.assistant.ui.GlassIconButton
import com.hezhi.assistant.ui.theme.HezhiAppearance
import com.hezhi.assistant.ui.theme.HezhiColors
import com.hezhi.assistant.ui.theme.HezhiPageTokens
import com.hezhi.assistant.ui.theme.HezhiTheme

/**
 * 银通物联官方网页版容器。
 *
 * 使用一卡通官方 H5（etslinkh5.etslink.net）完成登录、充值、付款码和电费缴纳。
 * 登录由用户在官方页面完成，App 不接触密码。首次打开先进入登录页，登录成功后自动
 * 跳到目标页面；“扫码用水”是 H5 内的入口，进入首页后再由用户点击，它会尝试调起
 * 微信小程序。所有支付/充值操作都在银通物联官方页面内完成。
 */
class CampusCardWebActivity : ComponentActivity() {
    private var webViewRef: WebView? = null
    private var targetHandled = false
    private var hintShown = false

    private val pageTitle: String by lazy {
        intent.getStringExtra(EXTRA_TITLE) ?: "银通物联"
    }
    private val targetPath: String by lazy {
        intent.getStringExtra(EXTRA_TARGET_PATH) ?: CampusCardWebPages.INDEX_PATH
    }
    private val hint: String by lazy {
        intent.getStringExtra(EXTRA_HINT).orEmpty()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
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
                BackHandler {
                    val webView = webViewRef
                    if (webView != null && webView.canGoBack()) {
                        webView.goBack()
                    } else {
                        finish()
                    }
                }
                CampusCardWebScreen(
                    title = pageTitle,
                    subtitle = hint.ifBlank {
                        "请用一卡通学号/密码登录，登录后自动进入；本应用不接触密码"
                    },
                    onClose = { finish() },
                    onRefresh = { webViewRef?.reload() },
                    onOpenExternal = {
                        webViewRef?.url?.let { link ->
                            runCatching {
                                startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(link)))
                            }
                        }
                    },
                    onPageFinished = ::handlePageFinished,
                    onWebViewCreated = { webViewRef = it },
                )
            }
        }
    }

    private fun handlePageFinished(view: WebView, url: String) {
        val path = Uri.parse(url).path.orEmpty()
        DiagLog.record(
            "银通网页",
            "页面加载完成 url=${DiagLog.safeUrl(url)} title=${view.title.orEmpty()}",
        )
        if (path == CampusCardWebPages.INDEX_PATH || path.startsWith("${CampusCardWebPages.INDEX_PATH}/")) {
            if (targetPath != CampusCardWebPages.INDEX_PATH && !targetHandled) {
                targetHandled = true
                view.post { view.loadUrl(CampusCardWebPages.url(targetPath)) }
            } else if (targetPath == CampusCardWebPages.INDEX_PATH && !hintShown) {
                hintShown = true
                Toast.makeText(this, "登录后请在页面内点击「扫码用水」", Toast.LENGTH_LONG).show()
            }
        }
    }

    companion object {
        private const val EXTRA_TITLE = "campus_card_web_title"
        private const val EXTRA_TARGET_PATH = "campus_card_web_target_path"
        private const val EXTRA_HINT = "campus_card_web_hint"

        fun intent(context: Context, page: WeChatMiniProgramPage): Intent {
            return Intent(context, CampusCardWebActivity::class.java).apply {
                putExtra(EXTRA_TITLE, "${page.title} · 网页版")
                putExtra(EXTRA_TARGET_PATH, page.webPath)
                putExtra(EXTRA_HINT, page.webHint)
            }
        }
    }
}

@SuppressLint("SetJavaScriptEnabled")
@Composable
private fun CampusCardWebScreen(
    title: String,
    subtitle: String,
    onClose: () -> Unit,
    onRefresh: () -> Unit,
    onOpenExternal: () -> Unit,
    onPageFinished: (WebView, String) -> Unit,
    onWebViewCreated: (WebView) -> Unit,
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
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = HezhiColors.Titanium,
                    maxLines = 2,
                )
            }
            GlassIconButton(
                icon = Icons.Rounded.Refresh,
                contentDescription = "刷新",
                onClick = onRefresh,
            )
            Spacer(Modifier.width(4.dp))
            GlassIconButton(
                icon = Icons.Rounded.OpenInBrowser,
                contentDescription = "在浏览器打开",
                onClick = onOpenExternal,
            )
        }
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(HezhiPageTokens.PrimaryButtonContainer)
                .padding(horizontal = 16.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                imageVector = Icons.Rounded.Info,
                contentDescription = null,
                tint = HezhiPageTokens.PrimaryButton,
                modifier = Modifier.size(16.dp),
            )
            Spacer(Modifier.width(6.dp))
            Text(
                text = "一卡通密码一般为身份证号后六位",
                style = MaterialTheme.typography.labelMedium,
                color = HezhiPageTokens.PrimaryButton,
            )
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
                            if (target.startsWith("http://") || target.startsWith("https://")) {
                                return false
                            }
                            runCatching {
                                view?.context?.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(target)))
                            }
                            return true
                        }

                        override fun onPageFinished(view: WebView?, url: String?) {
                            super.onPageFinished(view, url)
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
                                    "银通网页",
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
                                    "银通网页",
                                    "主页面 HTTP ${errorResponse?.statusCode} url=${request.url?.let { DiagLog.safeUrl(it.toString()) }}",
                                )
                            }
                        }
                    }
                    loadUrl(CampusCardWebPages.LOGIN_URL)
                    onWebViewCreated(this)
                }
            },
            update = { },
        )
    }
}
