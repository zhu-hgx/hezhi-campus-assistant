package com.hezhi.assistant.life.pangguai

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class PangguaiLaundryTest {
    @Test
    fun parsesOfficialQrLinkAndBareMachineCode() {
        val fields = PangguaiLaundryScan.fields(
            "https://h5.qiekj.com/skip?Company=qiekj&CommunicateType=1&Ver=4&NQT=abc-123",
        )
        assertEquals("abc-123", fields["NQT"])
        assertEquals("qiekj", fields["COMPANY"])
        assertEquals("abc-123", PangguaiLaundryScan.machineCode("https://h5.qiekj.com/skip?NQT=abc-123"))
        assertEquals(
            "bare-machine",
            PangguaiLaundryScan.machineCode("bare-machine"),
        )
    }

    @Test
    fun buildsAlipayAndWechatPaymentPayloads() {
        val alipay = PangguaiLaundryPay.alipayQrContent("tradeNo=1")
        assertTrue(alipay.startsWith("alipays://platformapi/startapp?appId=20000125&orderSuffix="))
        val wechat = PangguaiLaundryPay.wechatScheme(
            """{"appid":"wx1","prepayid":"wxprepay","package":"Sign=WXPay","timestamp":"1","noncestr":"n","sign":"s"}""",
        )
        assertTrue(wechat != null && wechat.startsWith("weixin://wap/pay?"))
        assertEquals(
            "https://pay.example/code",
            PangguaiLaundryPay.wechatQrContent("""{"code_url":"https://pay.example/code"}"""),
        )
    }
}
