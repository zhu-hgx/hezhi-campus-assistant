package com.hezhi.assistant.life.pangguai

import org.junit.Assert.assertEquals
import org.junit.Test

class PangguaiSignTest {
    @Test
    fun headSignMatchesCapturedClientAlgorithm() {
        val actual = PangguaiSign.headSign(
            path = "/user/balance",
            token = "test-token",
            timestamp = "1797461408000",
            version = "1.151.1",
        )
        assertEquals(
            "2bbe9a6ca3eeb671165924a07b2f41b57f39ab3d448aaa37e35b46e0ecb30bf3",
            actual,
        )
    }
}
