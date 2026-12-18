package com.hezhi.assistant.legal

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class LegalDocumentsTest {
    @Test
    fun documentsDescribeThisAppNotTheReferenceSchool() {
        assertTrue(LegalDocuments.privacyText.contains("DSH-Go"))
        assertTrue(LegalDocuments.privacyText.contains("CainiaoNotificationListenerService"))
        assertTrue(LegalDocuments.privacyText.contains("学习通"))
        assertFalse(LegalDocuments.privacyText.contains("河南工业大学"))
        assertTrue(LegalDocuments.disclaimerText.contains("非学校官方产品"))
        assertTrue(LegalDocuments.disclaimerText.contains("GitHub Issues"))
    }

    @Test
    fun versionHashIsStableNonEmptyAndContentAddressed() {
        val first = LegalDocuments.versionHash
        val second = LegalDocuments.versionHash
        assertEquals(first, second)
        assertEquals(64, first.length)
        assertTrue(first.matches(Regex("[0-9a-f]{64}")))
    }
}
