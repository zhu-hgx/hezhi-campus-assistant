package com.hezhi.assistant.diagnostics

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class DiagLogTest {
    @Test
    fun stripsSensitiveQueryFromDiagnosticUrls() {
        val url = "https://mooc1-api.chaoxing.com/examApi/intoexamorwork" +
            "?taskrefId=1&enc=secret&token=abc"
        assertEquals(
            "https://mooc1-api.chaoxing.com/examApi/intoexamorwork",
            DiagLog.safeUrl(url),
        )
        assertEquals(
            "https://sports.aiyyd.com:8000/login",
            DiagLog.safeUrl("https://sports.aiyyd.com:8000/login?token=x#frag"),
        )
    }

    @Test
    fun redactsTokensPasswordsVerifyCodesAndPhoneNumbers() {
        val raw = "token=abc&verify=1234 password=foo cookie=bar 13812345678 Bearer xyz"
        val redacted = DiagLog.redact(raw)
        assertFalse(redacted.contains("abc"))
        assertFalse(redacted.contains("1234"))
        assertFalse(redacted.contains("foo"))
        assertFalse(redacted.contains("bar"))
        assertFalse(redacted.contains("13812345678"))
        assertFalse(redacted.contains("xyz"))
        assertTrue(redacted.contains("token=***"))
        assertTrue(redacted.contains("verify=***"))
    }
}
