package com.hezhi.assistant.learning

import com.hezhi.assistant.data.LearningProfile
import org.json.JSONArray
import org.json.JSONObject
import java.net.URLDecoder
import java.time.Duration
import java.time.LocalDateTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.format.DateTimeParseException
import kotlin.math.abs

data class XCourse(
    val name: String,
    val teacher: String,
    val courseId: String,
    val clazzId: String,
    val cpi: String,
)

data class XHomeworkItem(
    val index: Int,
    val title: String,
    val status: String,
    val url: String,
)

data class XHomeworkList(
    val progress: Pair<Int, Int>?,
    val items: List<XHomeworkItem>,
)

data class XHomeworkDetail(
    val title: String = "",
    val deadline: String = "",
    val startTime: String = "",
    val score: String = "",
)

data class XExamRow(
    val name: String,
    val timeText: String,
    val start: LocalDateTime?,
    val end: LocalDateTime?,
    val duration: String,
    val status: String,
    val answer: String,
    val score: String,
    val mode: String,
)

data class XNotice(
    val id: String,
    val title: String,
    val content: String,
    val sender: String,
    val timeText: String,
    val timeMillis: Long?,
    val isRead: Boolean,
    val attachmentName: String = "",
    val attachmentUrl: String = "",
)

/**
 * 学习通页面/JSON 的解析函数（纯逻辑，便于 JUnit 测试）。
 * 接口协议参考 xuexitong-cli（MIT）；页面结构可能随平台改版变化，
 * 解析失败时应由上层降级提示，而不是让整个待办列表崩溃。
 */
object ChaoxingParsers {
    private val ZONE = ZoneId.of("Asia/Shanghai")
    private val SCRIPT_STYLE = Regex("""<script[\s\S]*?</script>|<style[\s\S]*?</style>""", RegexOption.IGNORE_CASE)
    private val TAG = Regex("""<[^>]+>""")
    private val SPACE = Regex("""\s+""")
    private val COURSE_LINK = Regex("""stucoursemiddle\?courseid=(\d+)&clazzid=(\d+)&cpi=(\d+)""")
    private val COURSE_NAME_ATTR = Regex("""course-name[^>]*title="([^"]+)"""")
    private val COURSE_NAME_TEXT = Regex("""course-name[^>]*>\s*([^<]+)""")
    private val TEACHER = Regex("""line2 color3[^>]*title="([^"]+)"""")
    private val HOMEWORK_PROGRESS = Regex("""<span>(\d+)/(\d+)</span>\s*</div>\s*</div>""")
    private val HOMEWORK_ITEM = Regex(
        """<li onclick="goTask\(this\);" data="([^"]+)"[\s\S]*?<p class="overHidden2 fl">([^<]+)</p>[\s\S]*?<p class="status fl">([^<]*)</p>"""
    )
    private val EXAM_ROW = Regex("""<tr[^>]*class="[^"]*dataTr[^"]*"[^>]*>([\s\S]*?)</tr>""")
    private val TD = Regex("""<td[^>]*>([\s\S]*?)</td>""")
    private val DONE_MARKS = listOf("已完成", "已提交", "待批阅", "已批阅", "已批改")
    private val FULL_DATE_TIME = Regex("""(\d{4}-\d{2}-\d{2})\s+(\d{1,2}:\d{2})""")
    private val MONTH_DAY_TIME = Regex("""(\d{1,2})-(\d{1,2})\s+(\d{1,2}):(\d{2})""")
    private val WEEK_LABEL = Regex("""(?:星期|周)([一二三四五六日天])""")
    private val YMD_HMS = Regex("""(\d{4}-\d{2}-\d{2})\s+(\d{1,2}:\d{2})(?::(\d{2}))?""")

    fun stripHtml(html: String): String {
        var text = SCRIPT_STYLE.replace(html, " ")
        text = TAG.replace(text, " ")
        text = decodeEntities(text)
        return SPACE.replace(text, " ").trim()
    }

    fun decodeEntities(input: String): String {
        var text = input
        text = Regex("""&#(\d+);""").replace(text) { m ->
            val code = m.groupValues[1].toIntOrNull()
            if (code != null) String(Character.toChars(code)) else m.value
        }
        text = Regex("""&#x([0-9a-fA-F]+);""").replace(text) { m ->
            val code = m.groupValues[1].toIntOrNull(16)
            if (code != null) String(Character.toChars(code)) else m.value
        }
        val named = mapOf(
            "&nbsp;" to " ", "&amp;" to "&", "&quot;" to "\"", "&#39;" to "'",
            "&apos;" to "'", "&lt;" to "<", "&gt;" to ">", "&ldquo;" to "“",
            "&rdquo;" to "”", "&hellip;" to "…", "&mdash;" to "—",
        )
        named.forEach { (k, v) -> text = text.replace(k, v) }
        return text
    }

    fun hiddenValue(html: String, id: String): String {
        val patternA = Regex("""id="$id"[^>]*value="([^"]*)"""")
        val patternB = Regex("""value="([^"]*)"[^>]*id="$id"""")
        return patternA.find(html)?.groupValues?.get(1)
            ?: patternB.find(html)?.groupValues?.get(1)
            ?: ""
    }

    fun parseFid(html: String): String? {
        val quoted = Regex(""""fid"\s*:\s*"?(\d+)"?""").find(html)
        val varFid = Regex("""var\s+fid\s*=\s*'(\d+)'""").find(html)
        return quoted?.groupValues?.get(1) ?: varFid?.groupValues?.get(1)
    }

    fun parseProfile(html: String): LearningProfile {
        val name = Regex("""aria-label="账号：([^"<]{1,20})"""").find(html)?.groupValues?.get(1)
            ?: Regex("""账号：([^<\s]{1,20})""").find(html)?.groupValues?.get(1)
            ?: ""
        val school = Regex("""id="siteName"[^>]*title="([^"]+)"""").find(html)?.groupValues?.get(1) ?: ""
        return LearningProfile(name = decodeEntities(name), school = decodeEntities(school))
    }

    fun parseCourses(html: String): List<XCourse> {
        val courses = mutableListOf<XCourse>()
        val seen = mutableSetOf<String>()
        COURSE_LINK.findAll(html).forEach { match ->
            val (courseId, clazzId, cpi) = match.destructured
            val key = "$courseId|$clazzId|$cpi"
            if (!seen.add(key)) return@forEach
            val start = (match.range.last + 1).coerceAtMost(html.length)
            val segment = html.substring(start, minOf(html.length, start + 2500))
            val rawName = COURSE_NAME_ATTR.find(segment)?.groupValues?.get(1)
                ?: COURSE_NAME_TEXT.find(segment)?.groupValues?.get(1)
                ?: "?"
            val teacher = TEACHER.find(segment)?.groupValues?.get(1).orEmpty()
            courses += XCourse(
                name = decodeEntities(rawName).trim(),
                teacher = decodeEntities(teacher).trim(),
                courseId = courseId,
                clazzId = clazzId,
                cpi = cpi,
            )
        }
        return courses
    }

    fun parseHomeworkList(html: String): XHomeworkList {
        val progress = HOMEWORK_PROGRESS.find(html)?.let {
            val done = it.groupValues[1].toIntOrNull() ?: 0
            val total = it.groupValues[2].toIntOrNull() ?: 0
            done to total
        }
        val items = HOMEWORK_ITEM.findAll(html).mapIndexed { index, match ->
            val rawUrl = match.groupValues[1]
            val decoded = runCatching { URLDecoder.decode(rawUrl, "UTF-8") }.getOrDefault(rawUrl)
            XHomeworkItem(
                index = index + 1,
                title = decodeEntities(match.groupValues[2]).trim(),
                status = decodeEntities(match.groupValues[3]).trim(),
                url = decoded,
            )
        }.toList()
        return XHomeworkList(progress, items)
    }

    fun parseHomeworkDetail(html: String): XHomeworkDetail {
        val text = stripHtml(html)
        var title = ""
        val countIdx = text.indexOf("题量:").let { if (it < 0) text.indexOf("题量：") else it }
        if (countIdx >= 0) {
            val head = text.substring(0, countIdx)
            val marker = head.lastIndexOf("作业详情")
            if (marker >= 0) title = head.substring(marker + 4).trim()
        }
        val timeMatch = Regex("""作答时间[:：]\s*(\d{1,2}-\d{1,2}\s+\d{1,2}:\d{2})\s*至\s*(\d{1,2}-\d{1,2}\s+\d{1,2}:\d{2})""")
            .find(text)
        val scoreMatch = Regex("""智能分析\s*(\d+(?:\.\d+)?)\s*分""").find(text)
            ?: Regex("""(?:得分|总评|成绩|批阅)[:：]?\s*(\d+(?:\.\d+)?)\s*分""").find(text)
        return XHomeworkDetail(
            title = title,
            startTime = timeMatch?.groupValues?.get(1).orEmpty(),
            deadline = timeMatch?.groupValues?.get(2).orEmpty(),
            score = scoreMatch?.groupValues?.get(1).orEmpty(),
        )
    }

    fun parseExamRows(html: String, now: LocalDateTime = LocalDateTime.now(ZONE)): List<XExamRow> {
        val result = mutableListOf<XExamRow>()
        EXAM_ROW.findAll(html).forEach { rowMatch ->
            val cells = TD.findAll(rowMatch.groupValues[1]).map { stripHtml(it.groupValues[1]) }.toList()
            if (cells.size < 8) return@forEach
            val name = cells[1].trim()
            val timeText = cells[2].trim()
            val startMatch = FULL_DATE_TIME.find(timeText) ?: return@forEach
            val startTimeText = startMatch.groupValues[1] + " " + startMatch.groupValues[2]
            val endRegex = Regex("""至\s*(\d{4}-\d{2}-\d{2})\s+(\d{1,2}:\d{2})""").find(timeText)
            val start = parseDateTime(startTimeText)
            val end = endRegex?.let { parseDateTime(it.groupValues[1] + " " + it.groupValues[2]) } ?: start
            if (start == null) return@forEach
            result += XExamRow(
                name = name,
                timeText = timeText,
                start = start,
                end = end,
                duration = cells[3].trim(),
                status = cells[4].trim(),
                answer = cells[5].trim(),
                score = cells[6].trim(),
                mode = cells[7].trim(),
            )
        }
        return result
    }

    fun parseNotices(jsonText: String): List<XNotice> {
        val root = runCatching { JSONObject(jsonText) }.getOrNull() ?: return emptyList()
        if (!root.optBoolean("status", false)) return emptyList()
        val notices = root.optJSONObject("notices") ?: return emptyList()
        val list = notices.optJSONArray("list") ?: return emptyList()
        return buildList {
            for (i in 0 until list.length()) {
                val obj = list.optJSONObject(i) ?: continue
                val title = decodeEntities(obj.optString("title")).trim()
                val content = stripHtml(obj.optString("content"))
                val sender = decodeEntities(obj.optString("createrName").ifBlank { obj.optString("sender") }).trim()
                val timeText = obj.optString("completeTime").ifBlank {
                    obj.optString("sendTime").ifBlank { obj.optString("timeText") }
                }.trim()
                val id = obj.optString("id").ifBlank {
                    obj.optString("uuid").ifBlank { title.hashCode().toString() }
                }
                val readRaw = obj.opt("isread")?.toString()?.trim()
                val read = readRaw == "1" || readRaw.equals("true", true)
                val attachment = parseNoticeAttachment(obj.opt("attachment"))
                add(
                    XNotice(
                        id = id,
                        title = title,
                        content = content,
                        sender = sender,
                        timeText = timeText,
                        timeMillis = parseAnyDateTime(timeText),
                        isRead = read,
                        attachmentName = attachment?.first.orEmpty(),
                        attachmentUrl = attachment?.second.orEmpty(),
                    )
                )
            }
        }
    }

    /**
     * 学习通通知的 attachment 字段可能是 JSON 数组/对象字符串，里面带
     * att_web.url（作业/考试的直达页）。解析失败时返回 null，由调用方回退到通知中心。
     */
    private fun parseNoticeAttachment(raw: Any?): Pair<String, String>? {
        val text = when (raw) {
            null, JSONObject.NULL -> return null
            is String -> raw
            else -> raw.toString()
        }.trim()
        if (text.isBlank() || text == "[]" || text == "null") return null
        val decoded = decodeEntities(text)
        val first = parseAttachmentObject(text) ?: parseAttachmentObject(decoded) ?: return null
        val web = first.optJSONObject("att_web") ?: first.optJSONObject("attWeb")
            ?: return null
        val url = decodeEntities(web.optString("url")).trim()
            .let { if (it.startsWith("/")) "https://mooc1.chaoxing.com$it" else it }
        if (url.isBlank() || !url.startsWith("http")) return null
        val name = decodeEntities(
            web.optString("title").ifBlank { web.optString("atypeName") },
        ).trim()
        return name to url
    }

    private fun parseAttachmentObject(text: String): JSONObject? = runCatching {
        when {
            text.startsWith("[") -> JSONArray(text).optJSONObject(0)
            else -> JSONObject(text)
        }
    }.getOrNull()

    fun isHomeworkPending(status: String): Boolean = DONE_MARKS.none { status.contains(it) }

    fun parseDateTime(text: String): LocalDateTime? {
        val cleaned = text.trim()
        val m = YMD_HMS.find(cleaned) ?: return null
        val date = m.groupValues[1]
        val hm = m.groupValues[2]
        val sec = m.groupValues.getOrNull(3).orEmpty()
        val full = if (sec.isNotBlank()) "$date $hm:$sec" else "$date $hm"
        val formatter = if (sec.isNotBlank()) DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss")
        else DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm")
        return try {
            LocalDateTime.parse(full, formatter)
        } catch (e: DateTimeParseException) {
            null
        }
    }

    fun parseAnyDateTime(text: String): Long? {
        val cleaned = text.trim()
        if (cleaned.isBlank()) return null
        return parseDateTime(cleaned)?.atZone(ZONE)?.toInstant()?.toEpochMilli()
    }

    fun nearestDateTime(monthDayTime: String, now: LocalDateTime = LocalDateTime.now(ZONE)): Long? {
        val m = MONTH_DAY_TIME.find(monthDayTime) ?: return null
        val month = m.groupValues[1].toIntOrNull() ?: return null
        val day = m.groupValues[2].toIntOrNull() ?: return null
        val hour = m.groupValues[3].toIntOrNull() ?: return null
        val minute = m.groupValues[4].toIntOrNull() ?: return null
        var best: LocalDateTime? = null
        var bestDiff = Long.MAX_VALUE
        for (year in now.year - 1..now.year + 1) {
            val candidate = runCatching { LocalDateTime.of(year, month, day, hour, minute) }.getOrNull() ?: continue
            val diff = abs(Duration.between(now, candidate).toMillis())
            if (diff < bestDiff) {
                bestDiff = diff
                best = candidate
            }
        }
        return best?.atZone(ZONE)?.toInstant()?.toEpochMilli()
    }
}
