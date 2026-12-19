package com.hezhi.assistant.data

import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID

fun newId(prefix: String): String = "$prefix-${UUID.randomUUID()}"

/** 同一课程的一个上课时间段。 */
data class CourseSlot(
    val weekday: Int,
    val startPeriod: Int,
    val endPeriod: Int,
) {
    fun toJson(): JSONObject = JSONObject().apply {
        put("weekday", weekday)
        put("startPeriod", startPeriod)
        put("endPeriod", endPeriod)
    }

    companion object {
        fun fromJson(o: JSONObject): CourseSlot = CourseSlot(
            weekday = o.optInt("weekday", 1).coerceIn(1, 7),
            startPeriod = o.optInt("startPeriod", 1).coerceIn(1, 60),
            endPeriod = o.optInt("endPeriod", 2).coerceIn(1, 60),
        )
    }
}

private fun JSONArray.courseSlots(): List<CourseSlot> = buildList {
    for (i in 0 until length()) {
        optJSONObject(i)?.let { add(CourseSlot.fromJson(it)) }
    }
}

/** 本地课表课程。 */
data class Course(
    val id: String,
    val name: String,
    val weekday: Int,
    val startPeriod: Int,
    val endPeriod: Int,
    val weeks: String,
    val classroom: String,
    val source: String = "ocr",
    val createdAt: Long = System.currentTimeMillis(),
    val teacher: String = "",
    val campus: String = "",
    val timetableId: String = "",
    /**
     * 第一时段仍使用 weekday/startPeriod/endPeriod，保持旧字段和旧 JSON
     * 兼容；额外的多个时间段放在这里。
     */
    val additionalSlots: List<CourseSlot> = emptyList(),
    /** 现有课程色板标识；为空时继续按课程名称生成配色。 */
    val color: String = "",
) {
    val slots: List<CourseSlot>
        get() = listOf(CourseSlot(weekday, startPeriod, endPeriod)) + additionalSlots

    fun toJson(): JSONObject = JSONObject().apply {
        put("id", id)
        put("name", name)
        put("weekday", weekday)
        put("startPeriod", startPeriod)
        put("endPeriod", endPeriod)
        put("weeks", weeks)
        put("classroom", classroom)
        put("source", source)
        put("createdAt", createdAt)
        put("teacher", teacher)
        put("campus", campus)
        put("timetableId", timetableId)
        put("additionalSlots", JSONArray().apply { additionalSlots.forEach { put(it.toJson()) } })
        put("color", color)
    }

    companion object {
        fun fromJson(o: JSONObject): Course = Course(
            id = o.optString("id").ifBlank { newId("course") },
            name = o.optString("name"),
            weekday = o.optInt("weekday", 1),
            startPeriod = o.optInt("startPeriod", 1),
            endPeriod = o.optInt("endPeriod", 2),
            weeks = o.optString("weeks"),
            classroom = o.optString("classroom"),
            source = o.optString("source", "ocr"),
            createdAt = o.optLong("createdAt", System.currentTimeMillis()),
            teacher = o.optString("teacher"),
            campus = o.optString("campus"),
            timetableId = o.optString("timetableId"),
            additionalSlots = o.optJSONArray("additionalSlots")?.courseSlots().orEmpty(),
            color = o.optString("color"),
        )
    }
}

object CourseSources {
    const val ACADEMIC = "zf"
    const val WEB = "web"
    const val OCR = "ocr"
    const val MANUAL = "manual"
    const val LEGACY = "legacy"

    fun label(source: String): String = when (source) {
        ACADEMIC -> "教务同步"
        WEB -> "网页登录"
        OCR -> "图片导入"
        MANUAL -> "手动添加"
        LEGACY -> "旧版课表"
        else -> "图片导入"
    }
}

/** 一张独立课表；课程列表按 timetableId 聚合后供 UI 使用。 */
data class Timetable(
    val id: String,
    val name: String,
    val semesterStart: String? = null,
    val totalWeeks: Int = TimetableRules.DEFAULT_TOTAL_WEEKS,
    val isCurrent: Boolean = false,
    val source: String = CourseSources.MANUAL,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = createdAt,
    /** 该课表自己的作息（PeriodTimes.encode 的 JSON）；为空时由旧版全局作息迁移。 */
    val periodSchedule: String? = null,
    val courses: List<Course> = emptyList(),
) {
    fun toJson(): JSONObject = JSONObject().apply {
        put("id", id)
        put("name", name)
        put("semesterStart", semesterStart ?: JSONObject.NULL)
        put("totalWeeks", totalWeeks)
        put("isCurrent", isCurrent)
        put("source", source)
        put("createdAt", createdAt)
        put("updatedAt", updatedAt)
        put("periodSchedule", periodSchedule ?: JSONObject.NULL)
        put("courses", JSONArray().apply { courses.forEach { put(it.toJson()) } })
    }

    companion object {
        fun fromJson(o: JSONObject): Timetable {
            val id = o.optString("id").ifBlank { newId("timetable") }
            val coursesArray = o.optJSONArray("courses")
            val courses = buildList {
                if (coursesArray != null) {
                    for (i in 0 until coursesArray.length()) {
                        coursesArray.optJSONObject(i)?.let { Course.fromJson(it) }?.let {
                            add(it.copy(timetableId = id))
                        }
                    }
                }
            }
            return Timetable(
                id = id,
                name = o.optString("name").ifBlank { "课程表" },
                semesterStart = if (o.isNull("semesterStart")) null else o.optString("semesterStart").takeIf { it.isNotBlank() },
                totalWeeks = o.optInt("totalWeeks", TimetableRules.DEFAULT_TOTAL_WEEKS),
                isCurrent = o.optBoolean("isCurrent", false),
                source = o.optString("source", CourseSources.MANUAL),
                createdAt = o.optLong("createdAt", System.currentTimeMillis()),
                updatedAt = o.optLong("updatedAt", o.optLong("createdAt", System.currentTimeMillis())),
                periodSchedule = if (o.isNull("periodSchedule")) {
                    null
                } else {
                    o.optString("periodSchedule").takeIf { it.isNotBlank() }
                },
                courses = courses,
            )
        }
    }
}

/** 学习通待办（真实抓取数据与本地演示数据共用）。 */
data class TodoTask(
    val id: String,
    val type: String,
    val title: String,
    val course: String = "",
    val dueText: String = "",
    val dueEpochMs: Long? = null,
    val status: String = "待处理",
    val actionUrl: String = "",
    val detail: String = "",
    val completed: Boolean = false,
    val source: String = "real",
) {
    fun toJson(): JSONObject = JSONObject().apply {
        put("id", id)
        put("type", type)
        put("title", title)
        put("course", course)
        put("dueText", dueText)
        put("dueEpochMs", dueEpochMs ?: JSONObject.NULL)
        put("status", status)
        put("actionUrl", actionUrl)
        put("detail", detail)
        put("completed", completed)
        put("source", source)
    }

    companion object {
        fun fromJson(o: JSONObject): TodoTask = TodoTask(
            id = o.optString("id"),
            type = o.optString("type", "通知"),
            title = o.optString("title"),
            course = o.optString("course"),
            dueText = o.optString("dueText"),
            dueEpochMs = if (o.isNull("dueEpochMs")) null else o.optLong("dueEpochMs"),
            status = o.optString("status", "待处理"),
            actionUrl = o.optString("actionUrl"),
            detail = o.optString("detail"),
            completed = o.optBoolean("completed", false),
            source = o.optString("source", "real"),
        )
    }
}

data class LearningProfile(
    val name: String,
    val school: String,
)
