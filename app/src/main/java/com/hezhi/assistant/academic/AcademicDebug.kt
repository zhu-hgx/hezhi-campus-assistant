package com.hezhi.assistant.academic

import android.content.ContentValues
import android.content.Context
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import org.json.JSONArray
import org.json.JSONObject
import org.jsoup.Jsoup
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * 教务页面识别失败时，把当前页面的结构保存成一个本地 JSON 快照，便于按学校实际页面适配。
 *
 * 快照会去掉 script/style、隐藏 input 的值和 URL 查询参数的值，只保留字段名、
 * 链接路径、表格 HTML 和页面文本。文件写到 Download/DSH-Go/，不联网。
 */
object AcademicDebug {
    fun saveSnapshot(context: Context, meta: JSONObject, html: String): String? {
        val root = JSONObject()
        val url = meta.optString("url")
        val uri = runCatching { java.net.URI(url) }.getOrNull()
        root.put("urlHost", uri?.host.orEmpty())
        root.put("urlPath", uri?.rawPath ?: url.substringBefore('?'))
        root.put("title", meta.optString("title"))
        root.put("savedAt", System.currentTimeMillis())

        val doc = runCatching { Jsoup.parse(html) }.getOrNull()
        if (doc != null) {
            doc.select("script,style,noscript,meta,link").remove()
            doc.select("input[type=hidden]").remove()
            for (element in doc.allElements) {
                val remove = mutableListOf<String>()
                for (attribute in element.attributes()) {
                    val key = attribute.key.lowercase()
                    if (key.startsWith("on")) remove += key
                    if (key == "value" && element.tagName() == "input") remove += key
                }
                remove.forEach { element.removeAttr(it) }
            }
            for (a in doc.select("a[href]")) {
                a.attr("href", safeUrl(a.attr("href")))
            }
            for (form in doc.select("form")) {
                form.attr("action", safeUrl(form.attr("action")))
            }
            root.put("text", doc.body()?.text()?.take(4000).orEmpty())
            val links = JSONArray()
            val seen = mutableSetOf<String>()
            for (a in doc.select("a[href]")) {
                val href = a.attr("href")
                if (href.isBlank() || href in seen) continue
                seen += href
                links.put(JSONObject().apply {
                    put("text", a.text().trim().take(80))
                    put("href", href)
                })
                if (links.length() >= 300) break
            }
            root.put("links", links)
            val tables = JSONArray()
            for (table in doc.select("table").take(30)) {
                tables.put(table.outerHtml().take(300_000))
            }
            root.put("tables", tables)
            val forms = JSONArray()
            for (form in doc.select("form").take(30)) {
                forms.put(JSONObject().apply {
                    put("action", form.attr("action"))
                    put("method", form.attr("method"))
                    val fields = JSONArray()
                    for (field in form.select("input,select,textarea")) {
                        fields.put(JSONObject().apply {
                            put("tag", field.tagName())
                            put("type", field.attr("type"))
                            put("name", field.attr("name"))
                        })
                    }
                    put("fields", fields)
                })
            }
            root.put("forms", forms)
            root.put("bodyHtml", doc.body()?.html()?.take(300_000).orEmpty())
        } else {
            root.put("text", "")
            root.put("rawHtml", html.take(300_000))
        }

        val name = "jiaowu-snapshot-" +
            SimpleDateFormat("yyyyMMdd-HHmmss", Locale.US).format(Date()) + ".json"
        return write(context, name, root.toString())
    }

    /** 只保留路径与查询字段名，去掉可能含票据/令牌的查询值。 */
    private fun safeUrl(raw: String): String {
        val text = raw.trim()
        if (text.isBlank() || text.startsWith("#") ||
            text.startsWith("javascript:", ignoreCase = true)
        ) {
            return ""
        }
        val uri = runCatching { java.net.URI(text) }.getOrNull() ?: return text.substringBefore('?')
        val origin = if (uri.scheme != null && uri.host != null) {
            val port = if (uri.port != -1) ":${uri.port}" else ""
            "${uri.scheme}://${uri.host}$port"
        } else {
            ""
        }
        val path = uri.rawPath ?: if (origin.isEmpty()) text.substringBefore('?') else "/"
        val keys = uri.rawQuery?.split('&')
            ?.mapNotNull { part -> part.substringBefore('=').takeIf { it.isNotBlank() } }
            ?.joinToString("&")
            .orEmpty()
        return origin + path + if (keys.isNotBlank()) "?$keys" else ""
    }

    private fun write(context: Context, name: String, content: String): String? {
        return runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                val values = ContentValues().apply {
                    put(MediaStore.MediaColumns.DISPLAY_NAME, name)
                    put(MediaStore.MediaColumns.MIME_TYPE, "application/json")
                    put(
                        MediaStore.MediaColumns.RELATIVE_PATH,
                        Environment.DIRECTORY_DOWNLOADS + "/DSH-Go",
                    )
                }
                val uri = context.contentResolver.insert(
                    MediaStore.Downloads.EXTERNAL_CONTENT_URI,
                    values,
                ) ?: return null
                context.contentResolver.openOutputStream(uri)?.use { output ->
                    output.write(content.toByteArray(Charsets.UTF_8))
                } ?: return null
                name
            } else {
                val dir = File(
                    context.getExternalFilesDir(Environment.DIRECTORY_DOWNLOADS),
                    "DSH-Go",
                ).apply { mkdirs() }
                val file = File(dir, name)
                file.writeText(content, Charsets.UTF_8)
                file.absolutePath
            }
        }.getOrNull()
    }
}
