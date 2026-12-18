package com.hezhi.assistant.diagnostics

import android.content.Context
import okhttp3.HttpUrl
import okhttp3.HttpUrl.Companion.toHttpUrl
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * 最近事件的轻量环形日志，供「一键诊断」导出。
 *
 * 只保留最近 160 行，字段会自动脱敏；不要把 token、Cookie、密码、验证码写进来。
 */
object DiagLog {
    private const val MAX_LINES = 160
    private const val FILE_NAME = "diag-events.log"

    @Volatile
    private var file: File? = null
    private val lock = Any()

    fun init(context: Context) {
        if (file == null) {
            synchronized(lock) {
                if (file == null) {
                    file = File(context.applicationContext.filesDir, FILE_NAME)
                }
            }
        }
    }

    fun record(tag: String, message: String) {
        val line = "${now()} [$tag] ${redact(message)}"
        synchronized(lock) {
            val target = file ?: return
            val previous = runCatching {
                if (target.isFile) target.readLines(Charsets.UTF_8) else emptyList()
            }.getOrDefault(emptyList())
            val next = (previous.takeLast(MAX_LINES - 1) + line)
            runCatching {
                target.writeText(next.joinToString("\n"), Charsets.UTF_8)
            }
        }
    }

    fun recent(limit: Int = 40): List<String> {
        synchronized(lock) {
            val target = file ?: return emptyList()
            return runCatching {
                if (target.isFile) target.readLines(Charsets.UTF_8).takeLast(limit) else emptyList()
            }.getOrDefault(emptyList())
        }
    }

    /** 日志里不放 URL 查询串（学习通告链接里的 enc / token 参数可能很敏感）。 */
    fun safeUrl(raw: String): String {
        val url = runCatching { raw.toHttpUrl() }.getOrNull() ?: return redact(raw).take(160)
        return buildString {
            append(url.scheme).append("://").append(url.host)
            val defaultPort = HttpUrl.defaultPort(url.scheme)
            if (url.port != defaultPort) append(':').append(url.port)
            append(url.encodedPath)
        }
    }

    fun redact(text: String): String {
        var value = text
        value = value.replace(
            Regex("(?i)(token|authorization|cookie|sessionid|verify|password|pwd|_uid|uid|ticket)=([^&\\s;]+)"),
            "$1=***",
        )
        value = value.replace(Regex("(?i)(Bearer\\s+)[A-Za-z0-9._~+/-]+=*"), "$1***")
        value = value.replace(Regex("(?<!\\d)1\\d{10}(?!\\d)"), "1**********")
        return value.replace('\n', ' ').take(600)
    }

    private fun now(): String =
        SimpleDateFormat("MM-dd HH:mm:ss", Locale.US).format(Date())
}
