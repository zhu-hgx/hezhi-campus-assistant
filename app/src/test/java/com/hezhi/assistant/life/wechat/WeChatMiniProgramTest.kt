package com.hezhi.assistant.life.wechat

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class WeChatMiniProgramTest {
    @Test
    fun exposesFourCardPagesAndLinkFormats() {
        val pages = WeChatMiniProgramPages.pages
        assertEquals(4, pages.size)
        assertEquals(
            listOf("一卡通充值", "二维码支付", "电费缴纳", "洗澡扫码"),
            pages.map { it.title },
        )
        assertEquals(
            "weixin://dl/business/?t=mE1FMorv2L0TiAk",
            WeChatMiniProgramPages.scheme(pages[0].token),
        )
        assertTrue(
            WeChatMiniProgramPages.shareLink(pages[3].token)
                .startsWith("#小程序://银通物联CARD/"),
        )
        assertEquals("/Recharge", pages[0].webPath)
        assertEquals("/Myqrcode", pages[1].webPath)
        assertEquals("/selPayType?type=2", pages[2].webPath)
        assertEquals("https://s.c1ns.cn/unHQ3", pages[0].copyLink)
        assertEquals("https://s.c1ns.cn/LLlzL", pages[1].copyLink)
        assertEquals("https://s.c1ns.cn/lZBrd", pages[2].copyLink)
        assertEquals("https://s.c1ns.cn/VxFlt", pages[3].copyLink)
        assertEquals("pages/life/inAccount/index", pages[0].nativePath)
        assertEquals("pages/qrcode/qrcode", pages[1].nativePath)
        assertEquals("name=undefined", pages[1].nativeQuery)
        assertEquals("pages/life/lifePay/selPayType/selPayType", pages[2].nativePath)
        assertEquals("type=2", pages[2].nativeQuery)
        assertEquals("pages/life/bluetooth/bluetooth", pages[3].nativePath)
        assertEquals(
            "weixin://dl/business/?appid=wxb6971b2438919f1e&path=pages/life/inAccount/index&env_version=release",
            WeChatMiniProgramPages.plainScheme(pages[0].nativePath!!, pages[0].nativeQuery),
        )
        assertEquals(
            "https://etslinkh5.etslink.net/User_login?school_no=220725034875",
            CampusCardWebPages.LOGIN_URL,
        )
    }
}
