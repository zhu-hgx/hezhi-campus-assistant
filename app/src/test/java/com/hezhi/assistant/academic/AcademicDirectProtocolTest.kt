package com.hezhi.assistant.academic

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class AcademicDirectProtocolTest {
    @Test
    fun passwordFieldInsertsSixNoiseCharsAfterTheFirstSixMd5Chars() {
        val field = AcademicDirectProtocol.passwordField("test", "xyz123")
        assertEquals(38, field.length)
        assertEquals(
            "098f6b" + "xyz123" + "cd4621d373cade4e832627b4f6",
            field,
        )
    }

    @Test
    fun randomPasswordFieldKeepsTheSameUnderlyingMd5() {
        val field = AcademicDirectProtocol.passwordField("test")
        assertEquals(38, field.length)
        assertEquals(
            "098f6bcd4621d373cade4e832627b4f6",
            field.removeRange(6, 12),
        )
        assertTrue(field.substring(6, 12).all { it in "abcdefhijkmnprstwxyz123456789" })
    }

    @Test
    fun professionalSystemTermValuesAreMappedToItsSelectOptions() {
        assertEquals("2026:AUTUMN_TERM", AcademicDirectProtocol.termValue(2026, 1))
        assertEquals("2026:SPRING_TERM", AcademicDirectProtocol.termValue(2026, 2))
        assertNull(AcademicDirectProtocol.termValue(2026, 3))
    }
}
