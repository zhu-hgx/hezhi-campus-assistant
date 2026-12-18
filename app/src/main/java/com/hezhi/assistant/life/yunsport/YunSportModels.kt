package com.hezhi.assistant.life.yunsport

import org.json.JSONArray
import org.json.JSONObject
import java.time.Duration
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter

data class YunSportHome(
    val targetCount: Int? = null,
    val qualifiedCount: Int? = null,
    val todayDistance: Double? = null,
    val isMorning: Boolean? = null,
    val taskName: String? = null,
    val minMileage: Double? = null,
    val maxMileage: Double? = null,
    val week: String? = null,
    val dayStart: String? = null,
    val dayEnd: String? = null,
    val minDislikes: Int? = null,
)

data class YunSportTerm(
    val label: String,
    val tableName: String,
    val period: String? = null,
    val schoolYear: String? = null,
)

data class YunSportRecord(
    val id: String,
    val endTime: String,
    val startTime: String? = null,
    val mileage: Double? = null,
    val pace: Double? = null,
    val cadence: Int? = null,
    val qualified: Boolean? = null,
    val taskName: String? = null,
    val durationSeconds: Int? = null,
)

data class YunSportTermSummary(
    val sumKm: Double? = null,
    val sumNumber: Int? = null,
    val morningNum: Int? = null,
    val isMorning: Boolean? = null,
    val records: List<YunSportRecord> = emptyList(),
)

data class YunSportRow(
    val label: String,
    val value: String,
)

data class YunSportRankName(
    val label: String,
    val key: String,
)

data class YunSportRankEntry(
    val rank: Int?,
    val name: String,
    val value: String,
    val detail: String? = null,
)

data class YunSportRankBoard(
    val label: String,
    val entries: List<YunSportRankEntry> = emptyList(),
    val rawRows: List<YunSportRow> = emptyList(),
)

/** 云运动响应解析与展示字段中文映射；不包含任何跑步提交逻辑。 */
object YunSportParser {
    private val labels = mapOf(
        "isLiveStatus" to "直播状态",
        "isLive" to "直播中",
        "sumKm" to "累计里程",
        "sumNumber" to "跑步次数",
        "morningNum" to "晨跑次数",
        "isMorning" to "晨跑时段",
        "year" to "年份",
        "month" to "月份",
        "monthKm" to "当月里程",
        "recordEndTime" to "完成时间",
        "recordStartTime" to "开始时间",
        "recordMileage" to "里程（公里）",
        "recodePace" to "配速（分钟/公里）",
        "recodeCadence" to "步频",
        "recodeDislikes" to "打卡点数",
        "qualified" to "是否合格",
        "isQualified" to "合格状态",
        "raName" to "任务名称",
        "raType" to "任务类型",
        "raRunArea" to "跑步区域",
        "raSingleMileageMin" to "单次最少里程",
        "raSingleMileageMax" to "单次最多里程",
        "raCadenceMin" to "步频下限",
        "raCadenceMax" to "步频上限",
        "raTargetNum" to "目标次数",
        "qualifiedCount" to "合格次数",
        "distance" to "今日里程",
        "dayKm" to "今日里程",
        "dayStartTime" to "每日开始时间",
        "dayEndTime" to "每日结束时间",
        "raWeekTime" to "本周要求",
        "raMinDislikes" to "最少打卡点数",
        "calorie" to "消耗（千卡）",
        "stepNumber" to "步数",
        "status" to "状态",
        "peScore" to "体育成绩",
        "score" to "分数",
        "totalScore" to "总分",
        "xn" to "学年",
        "week" to "周次",
        "name" to "名称",
        "content" to "内容",
        "title" to "标题",
        "list" to "列表",
        "rows" to "数据",
        "xq" to "学期",
        "sjd" to "时间段",
        "xnYear" to "学年",
        "key" to "名称",
        "value" to "标识",
    )

    fun parseHome(data: Any?): YunSportHome {
        val obj = data as? JSONObject ?: return YunSportHome()
        val task = obj.optJSONArray("cralist")?.optJSONObject(0)
        return YunSportHome(
            targetCount = obj.intOrNull("raTargetNum") ?: task?.intOrNull("raTargetNum"),
            qualifiedCount = obj.intOrNull("qualifiedCount") ?: task?.intOrNull("qualifiedCount"),
            todayDistance = obj.doubleOrNull("distance") ?: task?.doubleOrNull("dayKm"),
            isMorning = obj.boolOrNull("isMorning"),
            taskName = task?.optString("raName")?.takeIf { it.isNotBlank() }
                ?: task?.optString("raRunArea")?.takeIf { it.isNotBlank() },
            minMileage = task?.doubleOrNull("raSingleMileageMin"),
            maxMileage = task?.doubleOrNull("raSingleMileageMax"),
            week = task?.optString("raWeekTime")?.takeIf { it.isNotBlank() },
            dayStart = task?.optString("dayStartTime")?.takeIf { it.isNotBlank() },
            dayEnd = task?.optString("dayEndTime")?.takeIf { it.isNotBlank() },
            minDislikes = task?.intOrNull("raMinDislikes"),
        )
    }

    fun parseTerms(data: Any?): List<YunSportTerm> {
        val array = when (data) {
            is JSONArray -> data
            is JSONObject -> firstArray(data, "list", "rows", "terms", "data")
            else -> null
        } ?: return emptyList()
        val out = mutableListOf<YunSportTerm>()
        for (i in 0 until array.length()) {
            val item = array.optJSONObject(i) ?: continue
            val table = item.optString("value").ifBlank { item.optString("tableName") }
            if (table.isBlank()) continue
            val year = item.optString("xnYear").takeIf { it.isNotBlank() }
            val term = item.optString("xq").takeIf { it.isNotBlank() }
            val label = item.optString("key").takeIf { it.isNotBlank() }
                ?: listOfNotNull(year, term?.let { "第 ${it.toIntOrNull() ?: it} 学期" })
                    .joinToString(" ")
                    .ifBlank { table }
            out.add(
                YunSportTerm(
                    label = label,
                    tableName = table,
                    period = item.optString("sjd").takeIf { it.isNotBlank() },
                    schoolYear = year,
                ),
            )
        }
        return out
    }

    fun parseTermSummary(data: Any?): YunSportTermSummary {
        val obj = data as? JSONObject ?: return YunSportTermSummary()
        val rank = obj.optJSONArray("rank")
        val records = mutableListOf<YunSportRecord>()
        if (rank != null) {
            for (i in 0 until rank.length()) {
                val group = rank.optJSONObject(i) ?: continue
                val list = group.optJSONArray("rankList") ?: continue
                for (j in 0 until list.length()) {
                    val item = list.optJSONObject(j) ?: continue
                    records.add(parseRecord(item))
                }
            }
        }
        return YunSportTermSummary(
            sumKm = obj.doubleOrNull("sumKm"),
            sumNumber = obj.intOrNull("sumNumber"),
            morningNum = obj.intOrNull("morningNum"),
            isMorning = obj.boolOrNull("isMorning"),
            records = records.sortedByDescending { it.endTime },
        )
    }

    fun parseRecord(item: JSONObject): YunSportRecord {
        val qualifiedRaw = item.optString("isQualified").ifBlank { item.optString("qualified") }
        val mileage = item.doubleOrNull("recordMileage")
        val startText = item.optString("recordStartTime").ifBlank { item.optString("startTime") }
        val endText = item.optString("recordEndTime").ifBlank { item.optString("endTime") }
        val duration = item.intOrNull("duration")?.takeIf { it > 0 }
            ?: item.intOrNull("recordDuration")?.takeIf { it > 0 }
            ?: durationBetween(startText, endText)
        val rawPace = item.doubleOrNull("recodePace")?.takeIf { it > 0 }
            ?: item.doubleOrNull("pace")?.takeIf { it > 0 }
        val computedPace = if (rawPace == null && mileage != null && mileage > 0 && duration != null && duration > 0) {
            duration / 60.0 / mileage
        } else null
        return YunSportRecord(
            id = item.optString("id"),
            endTime = endText,
            startTime = startText.takeIf { it.isNotBlank() },
            mileage = mileage,
            pace = rawPace ?: computedPace,
            cadence = item.intOrNull("recodeCadence"),
            qualified = when {
                qualifiedRaw == "1" || qualifiedRaw.equals("Y", true) ||
                    qualifiedRaw.equals("true", true) -> true
                qualifiedRaw == "0" || qualifiedRaw.equals("N", true) ||
                    qualifiedRaw.equals("false", true) -> false
                else -> null
            },
            taskName = item.optString("raName").takeIf { it.isNotBlank() },
            durationSeconds = duration,
        )
    }

    fun parseRankNames(data: Any?): List<YunSportRankName> {
        val array = when (data) {
            is JSONArray -> data
            is JSONObject -> firstArray(data, "rankNameList", "names", "list", "rows", "data")
            else -> null
        } ?: return emptyList()
        val out = mutableListOf<YunSportRankName>()
        for (i in 0 until array.length()) {
            val value = array.opt(i)
            if (value is String && value.isNotBlank()) {
                out += YunSportRankName(value.trim(), value.trim())
            } else if (value is JSONObject) {
                val label = firstString(value, "rankName", "name", "title", "label", "key")
                val key = firstString(value, "value", "key", "rankName", "name", "type", "id")
                if (label != null || key != null) {
                    out += YunSportRankName(label ?: key!!, key ?: label!!)
                }
            }
        }
        return out.distinctBy { it.key }
    }

    fun parseRankBoard(data: Any?, label: String): YunSportRankBoard {
        val entries = mutableListOf<YunSportRankEntry>()
        fun addItem(item: JSONObject) {
            val name = firstString(item, "realName", "studentName", "userName", "nickName", "name", "title")
            val value = firstString(
                item, "sumKm", "sumNumber", "mileage", "distance", "totalKm", "score", "value", "num", "totalScore",
            )
            val rank = item.intOrNull("rank") ?: item.intOrNull("ranking")
                ?: item.intOrNull("rankNo") ?: item.intOrNull("sort")
            if (name == null && value == null) return
            val detail = buildList {
                firstString(item, "className", "class_name")?.let { add(it) }
                firstString(item, "schoolName", "school_name")?.let { add(it) }
                item.intOrNull("sumNumber")?.let { add("$it 次") }
            }.joinToString(" · ").takeIf { it.isNotBlank() }
            entries += YunSportRankEntry(rank, name ?: "—", value ?: "—", detail)
        }
        fun walk(value: Any?, depth: Int) {
            if (depth > 5) return
            when (value) {
                is JSONArray -> for (i in 0 until value.length()) {
                    val child = value.opt(i)
                    if (child is JSONObject) addItem(child) else walk(child, depth + 1)
                }
                is JSONObject -> for (key in listOf("rankList", "list", "rows", "items", "result", "data", "rank")) {
                    if (value.has(key)) walk(value.opt(key), depth + 1)
                }
                else -> Unit
            }
        }
        walk(data, 0)
        val rawRows = if (entries.isEmpty()) flattenRows(data).take(30) else emptyList()
        return YunSportRankBoard(label, entries.distinctBy { it.name to it.value }, rawRows)
    }

    private fun firstString(obj: JSONObject, vararg keys: String): String? {
        for (key in keys) {
            if (!obj.hasValue(key)) continue
            val value = obj.opt(key)?.toString()?.trim()
            if (!value.isNullOrBlank() && value != "null") return value
        }
        return null
    }

    private fun durationBetween(startText: String, endText: String): Int? {
        val start = parseDateTime(startText) ?: return null
        val end = parseDateTime(endText) ?: return null
        return Duration.between(start, end).seconds.toInt().takeIf { it > 0 }
    }

    private fun parseDateTime(text: String): LocalDateTime? {
        val cleaned = text.trim()
        if (cleaned.isBlank()) return null
        val formatters = listOf(
            DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss"),
            DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm"),
            DateTimeFormatter.ISO_LOCAL_DATE_TIME,
        )
        return formatters.firstNotNullOfOrNull { fmt ->
            runCatching { LocalDateTime.parse(cleaned, fmt) }.getOrNull()
        }
    }

    /** 把未知结构的汇总/成绩接口转成可读的键值行。 */
    fun flattenRows(data: Any?): List<YunSportRow> {
        if (data == null || data == JSONObject.NULL) return emptyList()
        val out = mutableListOf<YunSportRow>()
        fun walk(value: Any?, path: String, lastKey: String) {
            when (value) {
                null, JSONObject.NULL -> out.add(YunSportRow(path.ifBlank { lastKey }, "—"))
                is JSONObject -> {
                    for (key in value.keys()) {
                        val childPath = if (path.isBlank()) key else "$path.$key"
                        walk(value.opt(key), childPath, key)
                    }
                }
                is JSONArray -> {
                    for (i in 0 until value.length()) {
                        val childPath = if (path.isBlank()) "[${i + 1}]" else "$path[${i + 1}]"
                        val child = value.opt(i)
                        val key = if (child is JSONObject) "" else lastKey
                        walk(child, childPath, key)
                    }
                }
                else -> {
                    val label = labels[lastKey] ?: lastKey
                    val shown = if (path.isBlank() || path == lastKey) label else "$path · $label"
                    out.add(YunSportRow(shown, value.toString()))
                }
            }
        }
        walk(data, "", "")
        return out.filter { it.value.isNotBlank() }
    }

    private fun firstArray(obj: JSONObject, vararg keys: String): JSONArray? {
        for (key in keys) obj.optJSONArray(key)?.let { return it }
        return null
    }

    private fun JSONObject.hasValue(key: String): Boolean = has(key) && !isNull(key)

    private fun JSONObject.intOrNull(key: String): Int? {
        if (!hasValue(key)) return null
        return opt(key)?.toString()?.trim()?.toIntOrNull()
            ?: doubleOrNull(key)?.toInt()
    }

    private fun JSONObject.doubleOrNull(key: String): Double? {
        if (!hasValue(key)) return null
        return when (val v = opt(key)) {
            is Number -> v.toDouble()
            else -> v?.toString()?.trim()?.toDoubleOrNull()
        }
    }

    private fun JSONObject.boolOrNull(key: String): Boolean? {
        if (!hasValue(key)) return null
        return when (val v = opt(key)?.toString()?.trim()) {
            "1", "Y", "y", "true", "TRUE", "是" -> true
            "0", "N", "n", "false", "FALSE", "否" -> false
            else -> null
        }
    }
}
