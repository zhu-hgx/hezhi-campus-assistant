package com.hezhi.assistant.life.pangguai

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import java.net.URLEncoder

/**
 * 胖乖生活官方支付宝小程序（小票充值）。
 *
 * 优先用从最近饮水设备详情里读到的 shopId 进入官方 buyGold 页面；
 * 如果读不到 shopId，只打开官方小程序首页让用户自己选择商户。
 * 不写死任何学校/商户号。
 */
object QiekjOfficialRecharge {
    const val MINI_APP_ID = "2018072460764274"

    fun deepLink(shopId: String): String {
        val page = if (shopId.isBlank()) {
            null
        } else {
            "user/recharge/buyGold/buyGold?__appxPageId=7&shopId=$shopId"
        }
        val encodedPage = page?.let { URLEncoder.encode(it, "UTF-8") }
        return buildString {
            append("alipays://platformapi/startapp?appId=")
            append(MINI_APP_ID)
            if (encodedPage != null) append("&page=").append(encodedPage)
        }
    }

    fun open(context: Context, shopId: String = ""): Boolean {
        return try {
            context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(deepLink(shopId))))
            true
        } catch (_: ActivityNotFoundException) {
            false
        } catch (_: Throwable) {
            false
        }
    }
}
