package com.hezhi.assistant.data

import org.json.JSONObject
import java.util.UUID

fun newId(prefix: String): String = "$prefix-${UUID.randomUUID()}"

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
) {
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
        )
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
