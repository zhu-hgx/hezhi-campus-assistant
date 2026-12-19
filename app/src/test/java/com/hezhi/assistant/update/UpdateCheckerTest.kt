package com.hezhi.assistant.update

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class UpdateCheckerTest {
    private val manifest = """
        {
          "versionCode": 50,
          "versionName": "0.13.0",
          "publishedAt": "2026-12-20",
          "notes": ["新增多课表", " ", "自动检查更新"],
          "downloadPageUrl": "https://zhu-hgx.github.io/hezhi-campus-assistant/#download",
          "apkUrl": "https://github.com/zhu-hgx/hezhi-campus-assistant/releases/download/v0.13.0/hezhi-assistant-0.13.0.apk",
          "sha256": "abc123",
          "sizeBytes": 123456
        }
    """.trimIndent()

    @Test
    fun parsesManifestAndKeepsOptionalFields() {
        val info = UpdateChecker.parseManifest(manifest)
        assertNotNull(info)
        info!!
        assertEquals(50, info.versionCode)
        assertEquals("0.13.0", info.versionName)
        assertEquals(listOf("新增多课表", "自动检查更新"), info.notes)
        assertEquals("https://zhu-hgx.github.io/hezhi-campus-assistant/#download", info.downloadPageUrl)
        assertEquals("abc123", info.sha256)
        assertEquals(123456L, info.sizeBytes)
        assertEquals("2026-12-20", info.publishedAt)
        assertTrue(info.apkUrl!!.endsWith("hezhi-assistant-0.13.0.apk"))
    }

    @Test
    fun fallsBackToDownloadPageWhenManifestUrlIsMissingOrUnsafe() {
        val info = UpdateChecker.parseManifest(
            """{"versionCode":2,"versionName":"2.0","downloadPageUrl":"http://example.com"}"""
        )
        assertNotNull(info)
        assertEquals(UpdateChecker.DEFAULT_DOWNLOAD_PAGE, info!!.downloadPageUrl)
        assertNull(info.apkUrl)
        assertNull(info.sha256)
        assertNull(info.sizeBytes)
        assertTrue(info.notes.isEmpty())
    }

    @Test
    fun rejectsInvalidManifest() {
        assertNull(UpdateChecker.parseManifest("not json"))
        assertNull(UpdateChecker.parseManifest("""{"versionCode":0,"versionName":"x"}"""))
        assertNull(UpdateChecker.parseManifest("""{"versionCode":1,"versionName":" "}"""))
    }

    @Test
    fun comparesByVersionCodeOnly() {
        assertTrue(UpdateChecker.isNewer(remoteVersionCode = 41, localVersionCode = 40))
        assertTrue(UpdateChecker.isNewer(42, 41))
        assertFalse(UpdateChecker.isNewer(41, 41))
        assertFalse(UpdateChecker.isNewer(9, 10))
    }
}
