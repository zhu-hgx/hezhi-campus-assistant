package com.hezhi.assistant.life.wechat

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import java.net.URLEncoder

data class WeChatMiniProgramPage(
    val title: String,
    val subtitle: String,
    val token: String,
    val webPath: String,
    val webHint: String = "",
    val nativePath: String? = null,
    val nativeQuery: String? = null,
    val copyLink: String? = null,
)

object WeChatMiniProgramPages {
    const val CARD_NAME = "银通物联CARD"
    const val APP_ID = "wxb6971b2438919f1e"
    const val SCAN_TOKEN = "BqwJJmV5xusse4o"
    const val SCAN_LINK = "#小程序://$CARD_NAME/$SCAN_TOKEN"
    const val HOME_PATH = "pages/logs/logs"

    val pages = listOf(
        WeChatMiniProgramPage(
            "一卡通充值", "校园卡在线充值", "mE1FMorv2L0TiAk",
            webPath = "/Recharge",
            nativePath = "pages/life/inAccount/index",
            copyLink = "https://s.c1ns.cn/unHQ3",
        ),
        WeChatMiniProgramPage(
            "二维码支付", "网页版二维码支付", "BqwJJmV5xusse4o",
            webPath = "/Myqrcode",
            nativePath = "pages/qrcode/qrcode",
            nativeQuery = "name=undefined",
            copyLink = "https://s.c1ns.cn/LLlzL",
        ),
        WeChatMiniProgramPage(
            "电费缴纳", "宿舍水电费缴纳", "kk0wpmhI9IloRFy",
            webPath = "/selPayType?type=2",
            nativePath = "pages/life/lifePay/selPayType/selPayType",
            nativeQuery = "type=2",
            copyLink = "https://s.c1ns.cn/lZBrd",
        ),
        WeChatMiniProgramPage(
            "洗澡扫码", "蓝牙扫码洗澡/用水", "pUAg9Q6TQzUMuyk",
            webPath = "/Index",
            webHint = "登录后请在网页内点击「扫码用水」，该入口会调起微信小程序",
            nativePath = "pages/life/bluetooth/bluetooth",
            copyLink = "https://s.c1ns.cn/VxFlt",
        ),
    )

    val scanPage: WeChatMiniProgramPage
        get() = pages[1]

    /** 尝试用微信 URL Scheme 打开短链 token；不是官方保证可用的 scheme，需以微信实际返回为准。 */
    fun scheme(token: String): String = "weixin://dl/business/?t=$token"

    /**
     * 微信明文 URL Scheme：需要小程序管理员在小程序后台开启「明文Scheme拉起此小程序」。
     * appid/path/query 来自你给的 c1ns 短链落地页里的 wx-open-launch-weapp 参数。
     */
    fun plainScheme(path: String, query: String? = null): String {
        val queryPart = if (query.isNullOrBlank()) {
            ""
        } else {
            "&query=" + URLEncoder.encode(query, "UTF-8")
        }
        return "weixin://dl/business/?appid=$APP_ID&path=$path$queryPart&env_version=release"
    }

    /** 微信内识别的小程序分享链接：无法直接由外部 App 打开，可作为复制兜底。 */
    fun shareLink(token: String): String = "#小程序://$CARD_NAME/$token"
}

object WeChatMiniProgramLauncher {
    private const val WECHAT_PACKAGE = "com.tencent.mm"

    fun openMiniProgram(context: Context, token: String): Boolean {
        return openMiniProgram(context, token, null, null)
    }

    fun openMiniProgram(context: Context, page: WeChatMiniProgramPage): Boolean {
        return openMiniProgram(context, page.token, page.nativePath, page.nativeQuery)
    }

    private fun openMiniProgram(
        context: Context,
        token: String,
        nativePath: String?,
        nativeQuery: String?,
    ): Boolean {
        return runCatching {
            val link = if (!nativePath.isNullOrBlank()) {
                WeChatMiniProgramPages.plainScheme(nativePath, nativeQuery)
            } else {
                WeChatMiniProgramPages.scheme(token)
            }
            val intent = Intent(
                Intent.ACTION_VIEW,
                Uri.parse(link),
            ).apply {
                setPackage(WECHAT_PACKAGE)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
            true
        }.getOrDefault(false)
    }

    fun copyShareLink(context: Context, token: String): Boolean {
        return runCatching {
            val manager = context.getSystemService(ClipboardManager::class.java) ?: return@runCatching false
            manager.setPrimaryClip(
                ClipData.newPlainText(
                    "微信小程序链接",
                    WeChatMiniProgramPages.shareLink(token),
                ),
            )
            true
        }.getOrDefault(false)
    }

    fun openWeChat(context: Context): Boolean {
        return runCatching {
            val intent = context.packageManager.getLaunchIntentForPackage(WECHAT_PACKAGE)
                ?: return false
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            context.startActivity(intent)
            true
        }.getOrDefault(false)
    }

    /** 复制 c1ns 短链并打开微信；用户在微信里粘贴/搜索进入。 */
    fun copyLinkAndOpenWeChat(context: Context, link: String) {
        val copied = runCatching {
            val manager = context.getSystemService(ClipboardManager::class.java) ?: return@runCatching false
            manager.setPrimaryClip(ClipData.newPlainText("小程序链接", link))
            true
        }.getOrDefault(false)
        val opened = openWeChat(context)
        val message = when {
            copied && opened -> "已复制链接并打开微信；直接打开搜索页面，搜索即可进入"
            copied -> "已复制链接；未检测到微信，请安装微信后在搜索页面搜索进入"
            opened -> "已打开微信；复制链接失败，请检查剪贴板权限"
            else -> "无法打开微信，请确认已安装微信"
        }
        Toast.makeText(context, message, Toast.LENGTH_LONG).show()
    }

    /** 自动唤起失败时：复制微信小程序链接并打开微信，让用户粘到聊天里点开。 */
    fun fallbackCopyAndOpenWeChat(context: Context, token: String) {
        val copied = copyShareLink(context, token)
        val opened = openWeChat(context)
        val message = when {
            copied && opened -> "已复制小程序链接并打开微信，请在聊天或文件传输助手里粘贴后点击打开"
            copied -> "已复制小程序链接；未检测到微信，请安装微信后在聊天里粘贴打开"
            opened -> "已打开微信；复制链接失败，请检查剪贴板权限"
            else -> "无法打开微信，请确认已安装微信"
        }
        Toast.makeText(context, message, Toast.LENGTH_LONG).show()
    }
}


object CampusCardWebPages {
    const val BASE_URL = "https://etslinkh5.etslink.net"
    const val SCHOOL_NO = "220725034875"
    const val SCHOOL_NAME = "合肥职业技术学院"
    const val LOGIN_URL = "$BASE_URL/User_login?school_no=$SCHOOL_NO"
    const val INDEX_PATH = "/Index"

    fun url(path: String): String = BASE_URL + path
}
