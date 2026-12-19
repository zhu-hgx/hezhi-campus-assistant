package com.hezhi.assistant.timetable

import org.json.JSONArray
import org.json.JSONObject
import java.time.LocalTime

data class PeriodTime(
    val period: Int,
    val startHour: Int,
    val startMinute: Int,
    val endHour: Int,
    val endMinute: Int,
) {
    fun start(): LocalTime = LocalTime.of(startHour.coerceIn(0, 23), startMinute.coerceIn(0, 59))
    fun end(): LocalTime = LocalTime.of(endHour.coerceIn(0, 23), endMinute.coerceIn(0, 59))
    fun startText(): String = "%02d:%02d".format(startHour, startMinute)
    fun endText(): String = "%02d:%02d".format(endHour, endMinute)
}

data class PeriodRule(
    val lessonMinutes: Int = 45,
    val breakMinutes: Int = 5,
    val morningCount: Int = 4,
    val afternoonCount: Int = 4,
    val eveningCount: Int = 0,
    val firstHour: Int = 8,
    val firstMinute: Int = 20,
    val afternoonHour: Int = 14,
    val afternoonMinute: Int = 0,
    val eveningHour: Int = 19,
    val eveningMinute: Int = 0,
    val bigBreak1After: Int = 2,
    val bigBreak1Minutes: Int = 20,
    val bigBreak2After: Int = 6,
    val bigBreak2Minutes: Int = 10,
)

object PeriodTimes {
    fun defaultRule() = PeriodRule()

    private fun gapAfter(rule: PeriodRule, period: Int): Int = when {
        rule.bigBreak1After > 0 && period == rule.bigBreak1After -> rule.bigBreak1Minutes
        rule.bigBreak2After > 0 && period == rule.bigBreak2After -> rule.bigBreak2Minutes
        else -> rule.breakMinutes
    }

    fun generate(rule: PeriodRule): List<PeriodTime> {
        val out = mutableListOf<PeriodTime>()
        fun block(count: Int, start: LocalTime) {
            var cursor = start
            repeat(count.coerceAtLeast(0)) { index ->
                val period = out.size + 1
                val end = cursor.plusMinutes(rule.lessonMinutes.toLong())
                out += PeriodTime(period, cursor.hour, cursor.minute, end.hour, end.minute)
                if (index < count - 1) cursor = end.plusMinutes(gapAfter(rule, period).toLong())
            }
        }
        block(rule.morningCount, LocalTime.of(rule.firstHour, rule.firstMinute))
        block(rule.afternoonCount, LocalTime.of(rule.afternoonHour, rule.afternoonMinute))
        block(rule.eveningCount, LocalTime.of(rule.eveningHour, rule.eveningMinute))
        return out
    }

    fun defaults(): List<PeriodTime> = generate(defaultRule())

    fun parse(raw: String?): List<PeriodTime> {
        val decoded = decodeDetailed(raw)
        val times = decoded.times.sortedBy { it.period }
        // 新版保存格式里的 periods 是用户逐节修改后的结果，必须原样保留；
        // normalize 只用于修复旧版数组或缺少大课间字段的存量数据。
        return if (decoded.explicitTimes && validate(times) == null) {
            times
        } else {
            normalize(decoded.rule, times)
        }
    }

    fun ruleOf(raw: String?): PeriodRule = decodeDetailed(raw).rule

    fun encode(rule: PeriodRule, times: List<PeriodTime>): String = JSONObject().apply {
        put("rule", JSONObject().apply {
            put("lesson", rule.lessonMinutes)
            put("break", rule.breakMinutes)
            put("morning", rule.morningCount)
            put("afternoon", rule.afternoonCount)
            put("evening", rule.eveningCount)
            put("firstH", rule.firstHour); put("firstM", rule.firstMinute)
            put("afterH", rule.afternoonHour); put("afterM", rule.afternoonMinute)
            put("eveH", rule.eveningHour); put("eveM", rule.eveningMinute)
            put("big1After", rule.bigBreak1After); put("big1Min", rule.bigBreak1Minutes)
            put("big2After", rule.bigBreak2After); put("big2Min", rule.bigBreak2Minutes)
        })
        put("periods", JSONArray().apply {
            times.forEach { p ->
                put(JSONObject().apply {
                    put("period", p.period)
                    put("startHour", p.startHour); put("startMinute", p.startMinute)
                    put("endHour", p.endHour); put("endMinute", p.endMinute)
                })
            }
        })
    }.toString()

    /**
     * 改完某一节后，该节之后按课间重排；下午/晚课段首仍用各自起始时间，不用普通课间跨越。
     */
    fun reflowAfter(rule: PeriodRule, edited: List<PeriodTime>, editedPeriod: Int): List<PeriodTime> {
        val sorted = edited.sortedBy { it.period }
        val index = sorted.indexOfFirst { it.period == editedPeriod }
        if (index < 0) return generate(rule)
        val out = sorted.take(index + 1).toMutableList()
        val afternoonStart = rule.morningCount + 1
        val eveningStart = rule.morningCount + rule.afternoonCount + 1
        for (i in index + 1 until sorted.size) {
            val period = sorted[i].period
            val start = when (period) {
                afternoonStart -> LocalTime.of(rule.afternoonHour, rule.afternoonMinute)
                eveningStart -> LocalTime.of(rule.eveningHour, rule.eveningMinute)
                else -> out.last().end().plusMinutes(gapAfter(rule, out.last().period).toLong())
            }
            val end = start.plusMinutes(rule.lessonMinutes.toLong())
            out += PeriodTime(period, start.hour, start.minute, end.hour, end.minute)
        }
        return out
    }

    /**
     * 修复存量时间：保留第一段起始与各段起始，结束统一按单节时长重算，
     * 后续节次按课间顺延。用于修正旧版本遗留的“开始/结束时长不一致”数据。
     */
    fun normalize(rule: PeriodRule, times: List<PeriodTime>): List<PeriodTime> {
        if (times.isEmpty()) return generate(rule)
        val sorted = times.sortedBy { it.period }
        val afternoonStart = rule.morningCount + 1
        val eveningStart = rule.morningCount + rule.afternoonCount + 1
        val out = mutableListOf<PeriodTime>()
        sorted.forEachIndexed { index, p ->
            val start = when {
                index == 0 -> p.start()
                p.period == afternoonStart -> LocalTime.of(rule.afternoonHour, rule.afternoonMinute)
                p.period == eveningStart -> LocalTime.of(rule.eveningHour, rule.eveningMinute)
                else -> out.last().end().plusMinutes(gapAfter(rule, out.last().period).toLong())
            }
            val end = start.plusMinutes(rule.lessonMinutes.toLong())
            out += PeriodTime(p.period, start.hour, start.minute, end.hour, end.minute)
        }
        return out
    }

    /** 改开始时间：结束 = 开始 + 单节时长，后续节次按课间自动顺延。 */
    fun adjustStart(rule: PeriodRule, times: List<PeriodTime>, period: Int, start: LocalTime): List<PeriodTime> {
        val end = start.plusMinutes(rule.lessonMinutes.toLong())
        val edited = times.map {
            if (it.period == period) it.copy(startHour = start.hour, startMinute = start.minute, endHour = end.hour, endMinute = end.minute) else it
        }
        return reflowAfter(rule, edited, period)
    }

    /** 改结束时间：开始 = 结束 − 单节时长，后续节次按课间自动顺延。 */
    fun adjustEnd(rule: PeriodRule, times: List<PeriodTime>, period: Int, end: LocalTime): List<PeriodTime> {
        val start = end.minusMinutes(rule.lessonMinutes.toLong())
        return adjustStart(rule, times, period, start)
    }

    /** 单节时长变化后，所有节次按新时长统一重算。 */
    fun changeLessonMinutes(rule: PeriodRule, times: List<PeriodTime>, minutes: Int): Pair<PeriodRule, List<PeriodTime>> {
        val first = times.minByOrNull { it.period }
        val nextRule = rule.copy(
            lessonMinutes = minutes.coerceIn(30, 90),
            firstHour = first?.startHour ?: rule.firstHour,
            firstMinute = first?.startMinute ?: rule.firstMinute,
        )
        return nextRule to normalize(nextRule, times)
    }

    fun validate(times: List<PeriodTime>): String? {
        if (times.isEmpty()) return "请至少保留一节"
        val sorted = times.sortedBy { it.period }
        sorted.forEach { p ->
            if (p.startHour !in 0..23 || p.endHour !in 0..23 || p.startMinute !in 0..59 || p.endMinute !in 0..59) {
                return "第 ${p.period} 节时间不完整"
            }
            if (!p.end().isAfter(p.start())) return "第 ${p.period} 节下课不能早于或等于上课"
        }
        sorted.zipWithNext { a, b ->
            if (!b.start().isAfter(a.end())) return "第 ${b.period} 节与第 ${a.period} 节时间重叠"
        }
        return null
    }

    fun range(times: List<PeriodTime>, startPeriod: Int, endPeriod: Int): Pair<LocalTime, LocalTime>? {
        val start = times.firstOrNull { it.period == startPeriod }?.start() ?: return null
        val end = times.firstOrNull { it.period == endPeriod }?.end() ?: return null
        return start to end
    }

    private fun legacyDefaultRule() = PeriodRule(
        lessonMinutes = 45,
        breakMinutes = 10,
        morningCount = 4,
        afternoonCount = 4,
        eveningCount = 2,
        firstHour = 8,
        firstMinute = 0,
        afternoonHour = 14,
        afternoonMinute = 0,
        eveningHour = 19,
        eveningMinute = 0,
        bigBreak1After = 0,
        bigBreak1Minutes = 0,
        bigBreak2After = 0,
        bigBreak2Minutes = 0,
    )

    private fun legacyDefaultTimes(): List<PeriodTime> = generate(legacyDefaultRule())

    /**
     * 仅当保存的仍是旧版默认作息时返回新版默认配置；自定义作息返回 null。
     */
    fun migrateLegacyDefault(raw: String?): String? {
        if (raw.isNullOrBlank()) return null
        val obj = runCatching { JSONObject(raw) }.getOrNull() ?: return null
        val r = obj.optJSONObject("rule") ?: return null
        if (r.has("big1Min") || r.has("big2Min")) return null
        val storedRule = PeriodRule(
            lessonMinutes = r.optInt("lesson", 45),
            breakMinutes = r.optInt("break", 10),
            morningCount = r.optInt("morning", 4),
            afternoonCount = r.optInt("afternoon", 4),
            eveningCount = r.optInt("evening", 2),
            firstHour = r.optInt("firstH", 8),
            firstMinute = r.optInt("firstM", 0),
            afternoonHour = r.optInt("afterH", 14),
            afternoonMinute = r.optInt("afterM", 0),
            eveningHour = r.optInt("eveH", 19),
            eveningMinute = r.optInt("eveM", 0),
            bigBreak1After = 0,
            bigBreak1Minutes = 0,
            bigBreak2After = 0,
            bigBreak2Minutes = 0,
        )
        val storedTimes = runCatching { readPeriods(obj.optJSONArray("periods") ?: JSONArray()) }.getOrNull()
        val isLegacy = storedRule == legacyDefaultRule() && storedTimes == legacyDefaultTimes()
        return if (isLegacy) encode(defaultRule(), defaults()) else null
    }

    private data class DecodedPeriods(
        val rule: PeriodRule,
        val times: List<PeriodTime>,
        val explicitTimes: Boolean,
    )

    private fun decodeDetailed(raw: String?): DecodedPeriods {
        if (raw.isNullOrBlank()) return DecodedPeriods(defaultRule(), defaults(), false)
        return runCatching {
            if (raw.trim().startsWith("[")) {
                DecodedPeriods(legacyDefaultRule(), readPeriods(JSONArray(raw)), false)
            } else {
                val obj = JSONObject(raw)
                val r = obj.optJSONObject("rule")
                val rule = if (r == null) defaultRule() else PeriodRule(
                    lessonMinutes = r.optInt("lesson", 45),
                    breakMinutes = r.optInt("break", 10),
                    morningCount = r.optInt("morning", 4),
                    afternoonCount = r.optInt("afternoon", 4),
                    eveningCount = r.optInt("evening", 2),
                    firstHour = r.optInt("firstH", 8),
                    firstMinute = r.optInt("firstM", 0),
                    afternoonHour = r.optInt("afterH", 14),
                    afternoonMinute = r.optInt("afterM", 0),
                    eveningHour = r.optInt("eveH", 19),
                    eveningMinute = r.optInt("eveM", 0),
                    // 旧版本没有大课间字段：读成 0，避免升级后擅自插入大课间。
                    bigBreak1After = r.optInt("big1After", 0),
                    bigBreak1Minutes = r.optInt("big1Min", 0),
                    bigBreak2After = r.optInt("big2After", 0),
                    bigBreak2Minutes = r.optInt("big2Min", 0),
                )
                DecodedPeriods(
                    rule = rule,
                    times = readPeriods(obj.optJSONArray("periods") ?: JSONArray()),
                    explicitTimes = r?.has("big1Min") == true || r?.has("big2Min") == true,
                )
            }
        }.getOrElse { DecodedPeriods(defaultRule(), defaults(), false) }
    }

    private fun readPeriods(arr: JSONArray): List<PeriodTime> =
        (0 until arr.length()).map { i ->
            val o = arr.getJSONObject(i)
            PeriodTime(
                o.getInt("period"), o.getInt("startHour"), o.getInt("startMinute"),
                o.getInt("endHour"), o.getInt("endMinute"),
            )
        }.sortedBy { it.period }.ifEmpty { defaults() }
}
