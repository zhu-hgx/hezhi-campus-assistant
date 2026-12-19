package com.hezhi.assistant.update

import android.content.Context
import androidx.core.content.pm.PackageInfoCompat
import com.hezhi.assistant.SampleData
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.CacheControl
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import java.io.IOException
import java.util.concurrent.TimeUnit

data class AppUpdateInfo(
    val versionCode: Int,
    val versionName: String,
    val notes: List<String>,
    val downloadPageUrl: String,
    val apkUrl: String?,
    val sha256: String?,
    val sizeBytes: Long?,
    val publishedAt: String?,
)

/**
 * Reads the public static update manifest hosted on the project's GitHub Pages site.
 *
 * The app only sends an anonymous GET request for this small JSON file. No account,
 * course, session or device identifier is included. The app never installs an APK
 * silently: after the user opens the download page, Android's own installer remains
 * in control.
 */
object UpdateChecker {
    const val MANIFEST_URL = "https://zhu-hgx.github.io/hezhi-campus-assistant/update.json"
    const val DEFAULT_DOWNLOAD_PAGE = "https://zhu-hgx.github.io/hezhi-campus-assistant/#download"

    private val http = OkHttpClient.Builder()
        .connectTimeout(8, TimeUnit.SECONDS)
        .readTimeout(8, TimeUnit.SECONDS)
        .callTimeout(20, TimeUnit.SECONDS)
        .build()

    fun localVersionCode(context: Context): Int {
        val info = context.packageManager.getPackageInfo(context.packageName, 0)
        return PackageInfoCompat.getLongVersionCode(info)
            .coerceAtMost(Int.MAX_VALUE.toLong())
            .toInt()
    }

    fun isNewer(remoteVersionCode: Int, localVersionCode: Int): Boolean =
        remoteVersionCode > localVersionCode

    fun parseManifest(raw: String): AppUpdateInfo? = runCatching {
        val obj = JSONObject(raw.trim().removePrefix("\uFEFF"))
        val versionCode = obj.optInt("versionCode", 0)
        val versionName = obj.optString("versionName", "").trim()
        if (versionCode <= 0 || versionName.isBlank()) return null
        val notesArray = obj.optJSONArray("notes")
        val notes = buildList {
            if (notesArray != null) {
                for (i in 0 until notesArray.length()) {
                    val note = notesArray.optString(i, "").trim()
                    if (note.isNotEmpty()) add(note)
                }
            }
        }
        val page = obj.optString("downloadPageUrl", "").trim()
            .takeIf { it.startsWith("https://") }
            ?: DEFAULT_DOWNLOAD_PAGE
        val apk = obj.optString("apkUrl", "").trim().takeIf { it.startsWith("https://") }
        val sha = obj.optString("sha256", "").trim().takeIf { it.isNotEmpty() }
        val size = obj.optLong("sizeBytes", 0L).takeIf { it > 0L }
        val published = obj.optString("publishedAt", "").trim().takeIf { it.isNotEmpty() }
        AppUpdateInfo(
            versionCode = versionCode,
            versionName = versionName,
            notes = notes,
            downloadPageUrl = page,
            apkUrl = apk,
            sha256 = sha,
            sizeBytes = size,
            publishedAt = published,
        )
    }.getOrNull()

    /** Throws IOException on network or format failure so manual checks can explain it. */
    suspend fun fetchLatest(manifestUrl: String = MANIFEST_URL): AppUpdateInfo {
        val request = Request.Builder()
            .url(manifestUrl)
            .header("User-Agent", "HezhiAssistant/${SampleData.VERSION}")
            .cacheControl(CacheControl.Builder().noCache().build())
            .build()
        return withContext(Dispatchers.IO) {
            http.newCall(request).execute().use { response ->
                if (!response.isSuccessful) throw IOException("HTTP ${response.code}")
                val body = response.body?.string().orEmpty()
                parseManifest(body) ?: throw IOException("版本信息格式不正确")
            }
        }
    }
}
