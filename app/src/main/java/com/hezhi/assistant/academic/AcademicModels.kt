package com.hezhi.assistant.academic

import org.json.JSONArray
import org.json.JSONObject

data class SyncedCourse(
    val name: String,
    val teacher: String = "",
    val classroom: String = "",
    val campus: String = "",
    val weekday: Int,
    val startPeriod: Int,
    val endPeriod: Int,
    val weeks: List<Int>,
    val weeksRaw: String = "",
) {
    fun toJson(): JSONObject = JSONObject().apply {
        put("name", name)
        put("teacher", teacher)
        put("classroom", classroom)
        put("campus", campus)
        put("weekday", weekday)
        put("startPeriod", startPeriod)
        put("endPeriod", endPeriod)
        put("weeks", AcademicParsers.weeksLabel(weeks))
        put("weeksRaw", weeksRaw)
    }

    companion object {
        fun fromJson(o: JSONObject): SyncedCourse? {
            val name = o.optString("name").trim()
            if (name.isBlank()) return null
            val weeksText = o.optString("weeks").ifBlank { o.optString("weeksRaw") }
            return SyncedCourse(
                name = name,
                teacher = o.optString("teacher"),
                classroom = o.optString("classroom"),
                campus = o.optString("campus"),
                weekday = o.optInt("weekday", 1).coerceIn(1, 7),
                startPeriod = o.optInt("startPeriod", 1).coerceIn(1, 14),
                endPeriod = o.optInt("endPeriod", 2).coerceIn(1, 14),
                weeks = AcademicParsers.parseWeeks(weeksText),
                weeksRaw = o.optString("weeksRaw").ifBlank { weeksText },
            )
        }
    }
}

data class ScheduleReport(
    val year: Int,
    val term: Int,
    val termStart: String = "",
    val username: String = "",
    val className: String = "",
    val courses: List<SyncedCourse> = emptyList(),
) {
    fun toJson(): JSONObject = JSONObject().apply {
        put("year", year)
        put("term", term)
        put("termStart", termStart)
        put("username", username)
        put("className", className)
        put("courses", JSONArray().apply { courses.forEach { put(it.toJson()) } })
    }

    companion object {
        fun fromJson(o: JSONObject): ScheduleReport {
            val arr = o.optJSONArray("courses") ?: JSONArray()
            return ScheduleReport(
                year = o.optInt("year"),
                term = o.optInt("term"),
                termStart = o.optString("termStart"),
                username = o.optString("username"),
                className = o.optString("className"),
                courses = buildList {
                    for (i in 0 until arr.length()) {
                        arr.optJSONObject(i)?.let { SyncedCourse.fromJson(it) }?.let { add(it) }
                    }
                },
            )
        }
    }
}

data class ScoreItem(
    val course: String,
    val code: String = "",
    val nature: String = "",
    val category: String = "",
    val teacher: String = "",
    val className: String = "",
    val method: String = "",
    val examNature: String = "",
    val score: String = "",
    val scoreNumeric: Double? = null,
    val credit: Double? = null,
    val point: Double? = null,
    val department: String = "",
    val note: String = "",
    val submittedAt: String = "",
) {
    fun toJson(): JSONObject = JSONObject().apply {
        put("course", course)
        put("code", code)
        put("nature", nature)
        put("category", category)
        put("teacher", teacher)
        put("className", className)
        put("method", method)
        put("examNature", examNature)
        put("score", score)
        putNumber("scoreNumeric", scoreNumeric)
        putNumber("credit", credit)
        putNumber("point", point)
        put("department", department)
        put("note", note)
        put("submittedAt", submittedAt)
    }

    companion object {
        fun fromJson(o: JSONObject): ScoreItem = ScoreItem(
            course = o.optString("course"),
            code = o.optString("code"),
            nature = o.optString("nature"),
            category = o.optString("category"),
            teacher = o.optString("teacher"),
            className = o.optString("className"),
            method = o.optString("method"),
            examNature = o.optString("examNature"),
            score = o.optString("score"),
            scoreNumeric = o.optDoubleOrNull("scoreNumeric"),
            credit = o.optDoubleOrNull("credit"),
            point = o.optDoubleOrNull("point"),
            department = o.optString("department"),
            note = o.optString("note"),
            submittedAt = o.optString("submittedAt"),
        )
    }
}

data class ScoreSummary(
    val count: Int = 0,
    val creditTotal: Double = 0.0,
    val averageScore: Double? = null,
    val averagePoint: Double? = null,
) {
    fun toJson(): JSONObject = JSONObject().apply {
        put("count", count)
        put("creditTotal", creditTotal)
        putNumber("averageScore", averageScore)
        putNumber("averagePoint", averagePoint)
    }

    companion object {
        fun fromJson(o: JSONObject): ScoreSummary = ScoreSummary(
            count = o.optInt("count"),
            creditTotal = o.optDouble("creditTotal", 0.0),
            averageScore = o.optDoubleOrNull("averageScore"),
            averagePoint = o.optDoubleOrNull("averagePoint"),
        )
    }
}

data class ScoreReport(
    val label: String = "",
    val items: List<ScoreItem> = emptyList(),
    val summary: ScoreSummary = ScoreSummary(),
) {
    fun toJson(): JSONObject = JSONObject().apply {
        put("label", label)
        put("items", JSONArray().apply { items.forEach { put(it.toJson()) } })
        put("summary", summary.toJson())
    }

    companion object {
        fun fromJson(o: JSONObject): ScoreReport {
            val arr = o.optJSONArray("items") ?: JSONArray()
            return ScoreReport(
                label = o.optString("label"),
                items = buildList {
                    for (i in 0 until arr.length()) arr.optJSONObject(i)?.let { add(ScoreItem.fromJson(it)) }
                },
                summary = o.optJSONObject("summary")?.let { ScoreSummary.fromJson(it) } ?: ScoreSummary(),
            )
        }
    }
}

data class ExamItem(
    val course: String,
    val examName: String = "",
    val date: String = "",
    val start: String = "",
    val end: String = "",
    val timeRaw: String = "",
    val room: String = "",
    val campus: String = "",
    val seat: String = "",
    val method: String = "",
    val teacher: String = "",
    val className: String = "",
    val credit: String = "",
    val retake: Boolean = false,
) {
    fun toJson(): JSONObject = JSONObject().apply {
        put("course", course)
        put("examName", examName)
        put("date", date)
        put("start", start)
        put("end", end)
        put("timeRaw", timeRaw)
        put("room", room)
        put("campus", campus)
        put("seat", seat)
        put("method", method)
        put("teacher", teacher)
        put("className", className)
        put("credit", credit)
        put("retake", retake)
    }

    companion object {
        fun fromJson(o: JSONObject): ExamItem = ExamItem(
            course = o.optString("course"),
            examName = o.optString("examName"),
            date = o.optString("date"),
            start = o.optString("start"),
            end = o.optString("end"),
            timeRaw = o.optString("timeRaw"),
            room = o.optString("room"),
            campus = o.optString("campus"),
            seat = o.optString("seat"),
            method = o.optString("method"),
            teacher = o.optString("teacher"),
            className = o.optString("className"),
            credit = o.optString("credit"),
            retake = o.optBoolean("retake"),
        )
    }
}

data class ExamReport(
    val label: String = "",
    val items: List<ExamItem> = emptyList(),
) {
    fun toJson(): JSONObject = JSONObject().apply {
        put("label", label)
        put("items", JSONArray().apply { items.forEach { put(it.toJson()) } })
    }

    companion object {
        fun fromJson(o: JSONObject): ExamReport {
            val arr = o.optJSONArray("items") ?: JSONArray()
            return ExamReport(
                label = o.optString("label"),
                items = buildList {
                    for (i in 0 until arr.length()) arr.optJSONObject(i)?.let { add(ExamItem.fromJson(it)) }
                },
            )
        }
    }
}

data class AcademicMessage(
    val time: String = "",
    val title: String = "",
    val content: String = "",
    val unread: Boolean = false,
) {
    fun toJson(): JSONObject = JSONObject().apply {
        put("time", time)
        put("title", title)
        put("content", content)
        put("unread", unread)
    }

    companion object {
        fun fromJson(o: JSONObject): AcademicMessage = AcademicMessage(
            time = o.optString("time"),
            title = o.optString("title"),
            content = o.optString("content"),
            unread = o.optBoolean("unread"),
        )
    }
}

data class MessageReport(
    val items: List<AcademicMessage> = emptyList(),
) {
    fun toJson(): JSONObject = JSONObject().apply {
        put("items", JSONArray().apply { items.forEach { put(it.toJson()) } })
    }

    companion object {
        fun fromJson(o: JSONObject): MessageReport {
            val arr = o.optJSONArray("items") ?: JSONArray()
            return MessageReport(
                buildList {
                    for (i in 0 until arr.length()) arr.optJSONObject(i)?.let { add(AcademicMessage.fromJson(it)) }
                },
            )
        }
    }
}

data class EmptyRoom(
    val id: String = "",
    val code: String = "",
    val name: String,
    val shortName: String = "",
    val buildingCode: String = "",
    val building: String = "",
    val campusId: String = "",
    val campus: String = "",
    val categoryId: String = "",
    val category: String = "",
    val seats: Int? = null,
    val borrowable: Boolean = false,
) {
    fun toJson(): JSONObject = JSONObject().apply {
        put("id", id)
        put("code", code)
        put("name", name)
        put("shortName", shortName)
        put("buildingCode", buildingCode)
        put("building", building)
        put("campusId", campusId)
        put("campus", campus)
        put("categoryId", categoryId)
        put("category", category)
        if (seats != null) put("seats", seats) else put("seats", JSONObject.NULL)
        put("borrowable", borrowable)
    }

    companion object {
        fun fromJson(o: JSONObject): EmptyRoom = EmptyRoom(
            id = o.optString("id"),
            code = o.optString("code"),
            name = o.optString("name"),
            shortName = o.optString("shortName"),
            buildingCode = o.optString("buildingCode"),
            building = o.optString("building"),
            campusId = o.optString("campusId"),
            campus = o.optString("campus"),
            categoryId = o.optString("categoryId"),
            category = o.optString("category"),
            seats = if (o.isNull("seats")) null else o.optInt("seats"),
            borrowable = o.optBoolean("borrowable"),
        )
    }
}

data class EmptyRoomReport(
    val week: Int = 0,
    val weekday: Int = 0,
    val sectionsMask: Int = 0,
    val items: List<EmptyRoom> = emptyList(),
) {
    fun toJson(): JSONObject = JSONObject().apply {
        put("week", week)
        put("weekday", weekday)
        put("sectionsMask", sectionsMask)
        put("items", JSONArray().apply { items.forEach { put(it.toJson()) } })
    }

    companion object {
        fun fromJson(o: JSONObject): EmptyRoomReport {
            val arr = o.optJSONArray("items") ?: JSONArray()
            return EmptyRoomReport(
                week = o.optInt("week"),
                weekday = o.optInt("weekday"),
                sectionsMask = o.optInt("sectionsMask"),
                items = buildList {
                    for (i in 0 until arr.length()) arr.optJSONObject(i)?.let { add(EmptyRoom.fromJson(it)) }
                },
            )
        }
    }
}

private fun JSONObject.putNumber(key: String, value: Double?) {
    if (value == null || value.isNaN() || value.isInfinite()) put(key, JSONObject.NULL) else put(key, value)
}

private fun JSONObject.optDoubleOrNull(key: String): Double? {
    if (!has(key) || isNull(key)) return null
    val value = optDouble(key, Double.NaN)
    return if (value.isNaN() || value.isInfinite()) null else value
}
