package com.hezhi.assistant.timetable

import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min

/**
 * OCR 文本行（不依赖 Android API，方便 JVM 单元测试）。
 * 坐标使用 OCR 输入位图的像素坐标。
 */
data class OcrLine(
    val text: String,
    val left: Int,
    val top: Int,
    val right: Int,
    val bottom: Int,
    val confidence: Float = 1f,
) {
    val centerX: Float get() = (left + right) / 2f
    val centerY: Float get() = (top + bottom) / 2f
    val height: Int get() = (bottom - top).coerceAtLeast(1)
}

data class ParsedCourse(
    val name: String,
    val weekday: Int,
    val startPeriod: Int,
    val endPeriod: Int,
    val weeks: String,
    val classroom: String,
    val confidence: Float = 0f,
)

data class TimetableParseResult(
    val courses: List<ParsedCourse>,
    val warnings: List<String>,
    val rawText: String,
    val usedFallback: Boolean = false,
)

/**
 * 周课表版面解析器。
 *
 * 已覆盖的课表形态：
 * - 纵列为星期、左侧为「1-2节」或「第一二节」的常见周课表；
 * - 周次写成「1-16周」「2-15全周」「1-16周(单)」；
 * - 课程名在单元格内换行、教室行与教师名粘连（如「教学楼B-303教室王瑶」）；
 * - 节次行中间夹有「上午 / 下午」分组行；
 * - 同一单元格内有多门课（如第 5-6 节两门课）；
 * - OCR 把相邻两列课程名合并成一行时，按节次后缀/列区间拆回各列。
 */
object TimetableParser {
    private val WEEK_REGEX = Regex(
        """(\d{1,2})(?:\s*[-~—–至]\s*(\d{1,2}))?\s*(?:全)?\s*周(?:\s*[（(]?\s*(单|双|全)\s*周?\s*[)）]?)?"""
    )
    /**
     * ML Kit 在部分截图上会漏掉“周”字，甚至把“周”读成数字 5（如 1-165）。
     * 仅当整行就是周次时才接受这种宽松写法，避免把课程名里的数字范围误判为周次。
     */
    private val LOOSE_WEEK_LINE = Regex(
        """^\s*(?:第)?\s*(\d{1,2})\s*[-~—–至]\s*(\d{1,2})\s*[0-9Ss]?\s*(?:[（(]\s*(单|双|全)\s*[)）])?\s*[0-9Ss]?\s*$"""
    )
    private val PERIOD_REGEX = Regex(
        """第?\s*(\d{1,2})(?:\s*[-~—–至]\s*(\d{1,2}))?\s*节"""
    )
    private val BRACKET_PERIOD_REGEX = Regex(
        """[\[【]\s*(\d{1,2})\s*[-~—–至]\s*(\d{1,2})\s*(?:节)?\s*[\]】]"""
    )
    private val DIGIT_PERIOD_LABEL = Regex(
        """^第?\s*(\d{1,2})\s*(?:[-~—–至、,，]\s*(\d{1,2}))?\s*节$"""
    )
    private val CN_PERIOD_LABEL = Regex(
        """^第?\s*([一二三四五六七八九十]{1,3})\s*(?:[-~—–至、,，]\s*([一二三四五六七八九十]{1,3}))?\s*节$"""
    )
    private val PERIOD_COUNT_TOKEN = Regex("""(?<![\d\-－~—–至])\d{1,2}\s*节""")
    private val DECORATION = Regex("""[◇◆●○■□★☆]""")
    private val CN_DAY_REGEX = Regex("""(?:星期|周|礼拜)\s*([一二三四五六日天1-7])""")
    private val EN_DAY_REGEX = Regex("""\b(MON|TUE|WED|THU|FRI|SAT|SUN)[A-Z]*\b""", RegexOption.IGNORE_CASE)
    private val ROOM_EXPLICIT_REGEX = Regex(
        """(?:教室|地点|上课地点)\s*[:：]\s*([A-Za-z0-9\u4e00-\u9fa5\-－]{1,18})"""
    )
    private val ROOM_BUILDING_CODE_REGEX = Regex(
        """((?:教学楼|实训楼|综合楼|实验楼|图书馆|体育馆|艺术楼|信息楼|机房|语音室|实验室|多媒体教室|操场)[A-Za-z]?[-－]?\d{1,4}(?:教室|室|楼|场)?)"""
    )
    private val ROOM_BUILDING_ONLY_REGEX = Regex(
        """^(?:教学楼|实训楼|综合楼|实验楼|图书馆|体育馆|艺术楼|信息楼|机房|语音室|实验室|多媒体教室|操场)$"""
    )
    private val ROOM_ABBREV_REGEX = Regex(
        """((?:教|实|综|文|理|工)[A-Za-z]?[-－]?\d{1,4}(?:教室|室)?)"""
    )
    /** 单字前缀 + 楼栋编码（如 教B203）；同时兜底 ML Kit 把“教”读成“敦/效/敢”的情况。 */
    private val ROOM_PREFIX_CODE_REGEX = Regex(
        """^([\u4e00-\u9fa5])([A-Za-z]{1,2}[-－]?\d{1,4})(?:教室|室)?$"""
    )
    private val ROOM_PREFIX_OCR_FIX = mapOf(
        "敦" to "教",
        "效" to "教",
        "敢" to "教",
    )
    private val ROOM_CODE_REGEX = Regex("""^[A-Za-z]{0,3}[-－]?\d{1,4}[A-Za-z]?$""")
    private val TITLE_NOISE = listOf(
        "课程表", "学年", "学期", "合肥职业技术学校", "合肥职业技术学院", "节次", "备注", "说明", "统计",
        "样本", "OCR", "个人信息", "课表",
    )

    private data class WeekInfo(val label: String, val start: Int, val end: Int)
    private data class PeriodRange(val start: Int, val end: Int)
    private data class PeriodBand(
        val start: Int,
        val end: Int,
        val centerY: Float,
        val zoneTop: Float,
        val zoneBottom: Float,
    )

    private data class Column(val weekday: Int, val centerX: Float)
    private data class Header(val columns: List<Column>, val bottom: Float)

    fun parse(lines: List<OcrLine>): TimetableParseResult {
        val rawText = lines.map { normalizeWhitespace(it.text) }
            .filter { it.isNotBlank() }
            .joinToString("\n")
        val cleaned = lines
            .map { it.copy(text = normalizeText(it.text)) }
            .filter { it.text.isNotBlank() }
        if (cleaned.isEmpty()) {
            return TimetableParseResult(emptyList(), listOf("OCR 未识别到任何文字"), rawText)
        }

        val header = detectHeader(cleaned)
        if (header == null) {
            return parseFallback(cleaned, rawText)
        }

        val firstCenter = header.columns.first().centerX
        val lastCenter = header.columns.last().centerX
        val avgGap = if (header.columns.size >= 2) {
            (lastCenter - firstCenter) / (header.columns.size - 1)
        } else {
            max(1f, cleaned.maxOf { it.centerX } - firstCenter)
        }
        val headerLineIds = detectHeaderLines(cleaned).map { it.left to it.top }.toSet()
        val content = cleaned.filter { line ->
            line.top > header.bottom + 1 &&
                (line.left to line.top) !in headerLineIds &&
                line.centerX >= firstCenter - avgGap * 0.55f &&
                line.centerX <= lastCenter + avgGap * 0.55f
        }
        if (content.isEmpty()) {
            return TimetableParseResult(emptyList(), listOf("未在表头下方找到课程文字"), rawText)
        }

        val periodBands = detectPeriodBands(cleaned, header, firstCenter, avgGap)
        val splitContent = splitMultiColumnLines(content, header.columns, avgGap)
        val verticalCutoff = if (periodBands.size >= 2) {
            val gaps = periodBands.zipWithNext { a, b -> b.centerY - a.centerY }.filter { it > 0 }
            val spacing = if (gaps.isEmpty()) 0f else gaps.sorted()[gaps.size / 2]
            periodBands.last().centerY + spacing / 2f + 2
        } else {
            Float.MAX_VALUE
        }
        val linesInGrid = splitContent.filter { line ->
            line.centerY <= verticalCutoff && parsePeriodLabel(line.text) == null
        }
        if (linesInGrid.isEmpty()) {
            return TimetableParseResult(emptyList(), listOf("未找到可解析的课程文字块"), rawText)
        }

        val medianHeight = linesInGrid.map { it.height }.sorted()[linesInGrid.size / 2].toFloat()
        val verticalGapThreshold = max(medianHeight * 1.65f, 20f)

        val warnings = mutableListOf<String>()
        val courses = mutableListOf<ParsedCourse>()

        header.columns.forEach { column ->
            val dayLines = linesInGrid.filter { line ->
                abs(line.centerX - column.centerX) <= avgGap * 0.72f &&
                    nearestColumn(header.columns, line.centerX)?.weekday == column.weekday
            }.sortedBy { it.top }
            if (dayLines.isEmpty()) return@forEach

            val clusters = clusterLines(dayLines, verticalGapThreshold)
            clusters.forEach { cluster ->
                courses += parseClusterWithBlocks(
                    cluster = cluster,
                    weekday = column.weekday,
                    periodBands = periodBands,
                    warnings = warnings,
                )
            }
        }

        return finish(courses, warnings, rawText, usedFallback = false)
    }

    // ------------------------------------------------------------------ 表头/节次检测

    private fun detectHeader(lines: List<OcrLine>): Header? {
        val candidates = lines.filter { isDayHeaderLine(it.text) }
        if (candidates.isEmpty()) return null
        val candidatesWithInfo = candidates.mapNotNull { line ->
            val labels = dayLabels(line.text)
            if (labels.isEmpty()) null else line to labels
        }.sortedBy { it.first.centerY }
        if (candidatesWithInfo.isEmpty()) return null

        val heights = candidates.map { it.height }.sorted()
        val medianHeight = heights[heights.size / 2]
        val groupGap = max(medianHeight * 1.2f, 16f)
        val groups = mutableListOf<MutableList<Pair<OcrLine, List<Pair<Int, IntRange>>>>>()
        candidatesWithInfo.forEach { entry ->
            val last = groups.lastOrNull()
            if (last != null &&
                abs(entry.first.centerY - last.map { it.first.centerY }.average()) <= groupGap
            ) {
                last += entry
            } else {
                groups += mutableListOf(entry)
            }
        }
        val best = groups
            .filter { group -> group.flatMap { it.second }.map { it.first }.toSet().size >= 3 }
            .sortedWith(
                compareByDescending<MutableList<Pair<OcrLine, List<Pair<Int, IntRange>>>>> { group ->
                    group.flatMap { it.second }.map { it.first }.toSet().size
                }.thenBy { group -> group.map { it.first.centerY }.average() }
            )
            .firstOrNull() ?: return null

        val byDay = mutableMapOf<Int, MutableList<OcrLine>>()
        best.forEach { (line, labels) ->
            if (labels.map { it.first }.distinct().size == 1) {
                val day = labels.first().first
                byDay.getOrPut(day) { mutableListOf() } += line
            }
        }
        val columns = byDay.map { (day, dayLines) ->
            Column(day, dayLines.map { it.centerX }.average().toFloat())
        }.sortedBy { it.centerX }
        if (columns.size < 3) return null
        val bottom = best.maxOf { it.first.bottom }.toFloat()
        return Header(columns, bottom)
    }

    private fun detectHeaderLines(lines: List<OcrLine>): List<OcrLine> {
        val candidates = lines.filter { isDayHeaderLine(it.text) }
        if (candidates.isEmpty()) return emptyList()
        val heights = candidates.map { it.height }.sorted()
        val medianHeight = heights[heights.size / 2]
        val groupGap = max(medianHeight * 1.2f, 16f)
        val sorted = candidates.sortedBy { it.centerY }
        var start = 0
        var bestRange = 0..-1
        var bestCount = 0
        for (i in sorted.indices) {
            if (i == 0 || abs(sorted[i].centerY - sorted[i - 1].centerY) > groupGap) start = i
            val days = sorted.subList(start, i + 1).flatMap { dayLabels(it.text).map { pair -> pair.first } }.toSet().size
            if (days > bestCount) {
                bestCount = days
                bestRange = start..i
            }
        }
        if (bestCount < 3) return emptyList()
        return sorted.subList(bestRange.first, bestRange.last + 1)
    }

    private fun detectPeriodBands(
        lines: List<OcrLine>,
        header: Header,
        firstCenter: Float,
        avgGap: Float,
    ): List<PeriodBand> {
        val candidates = lines.filter { line ->
            line.centerY > header.bottom &&
                line.centerX < firstCenter - avgGap * 0.32f
        }.mapNotNull { line ->
            val range = parsePeriodLabel(line.text) ?: return@mapNotNull null
            (line to range)
        }.sortedBy { it.first.centerY }
        if (candidates.isEmpty()) return emptyList()
        val centers = candidates.map { it.first.centerY }
        val gaps = centers.zipWithNext { a, b -> b - a }.filter { it > 0 }
        val spacing = if (gaps.isEmpty()) 1f else gaps.sorted()[gaps.size / 2]
        return candidates.mapIndexed { index, (line, range) ->
            val prev = centers.getOrNull(index - 1)
            val next = centers.getOrNull(index + 1)
            val top = if (prev == null) line.centerY - spacing / 2f else (prev + line.centerY) / 2f
            val bottom = if (next == null) line.centerY + spacing / 2f else (line.centerY + next) / 2f
            PeriodBand(
                start = range.start,
                end = range.end,
                centerY = line.centerY,
                zoneTop = top,
                zoneBottom = bottom,
            )
        }
    }

    // ------------------------------------------------------------------ 行拆分 / 聚类

    private data class ColumnZone(val left: Float, val right: Float, val weekday: Int)

    private fun columnZones(columns: List<Column>, avgGap: Float): List<ColumnZone> {
        if (columns.isEmpty()) return emptyList()
        val centers = columns.map { it.centerX }
        return columns.mapIndexed { index, column ->
            val left = if (index == 0) centers[0] - avgGap / 2f else (centers[index - 1] + centers[index]) / 2f
            val right = if (index == centers.lastIndex) centers[index] + avgGap / 2f else (centers[index] + centers[index + 1]) / 2f
            ColumnZone(left, right, column.weekday)
        }
    }

    /**
     * OCR 偶尔会把相邻两列的课程名合并成一行。常见导出课表每一门课后面
     * 带一个「2节」后缀，若该后缀数量与跨过的列数一致，则按每段后缀拆回各列。
     */
    private fun splitMultiColumnLines(
        lines: List<OcrLine>,
        columns: List<Column>,
        avgGap: Float,
    ): List<OcrLine> {
        if (columns.size < 2) return lines
        val zones = columnZones(columns, avgGap)
        val minOverlap = max(8f, avgGap * 0.12f)
        val result = mutableListOf<OcrLine>()
        for (line in lines) {
            val width = (line.right - line.left).toFloat()
            if (width < avgGap * 1.25f || findWeeks(line.text) != null) {
                result += line
                continue
            }
            val significant = zones.filter { zone ->
                subsetOverlap(line.left.toFloat(), line.right.toFloat(), zone.left, zone.right) > minOverlap
            }
            if (significant.size < 2) {
                result += line
                continue
            }
            val tokens = PERIOD_COUNT_TOKEN.findAll(line.text).toList()
            if (tokens.size != significant.size) {
                result += line
                continue
            }
            val chunks = mutableListOf<String>()
            var start = 0
            tokens.forEach { token ->
                val end = token.range.last + 1
                val chunk = line.text.substring(start, end).trim()
                if (chunk.isNotBlank()) chunks += chunk
                start = end
            }
            val tail = line.text.substring(start).trim()
            if (tail.isNotBlank()) chunks += tail
            if (chunks.size != significant.size) {
                result += line
                continue
            }
            chunks.forEachIndexed { index, text ->
                val zone = significant[index]
                result += line.copy(
                    text = text,
                    left = zone.left.toInt(),
                    right = zone.right.toInt(),
                )
            }
        }
        return result
    }

    private fun subsetOverlap(aLeft: Float, aRight: Float, bLeft: Float, bRight: Float): Float =
        max(0f, min(aRight, bRight) - max(aLeft, bLeft))

    private fun clusterLines(lines: List<OcrLine>, threshold: Float): List<List<OcrLine>> {
        val sorted = lines.sortedBy { it.top }
        val clusters = mutableListOf<MutableList<OcrLine>>()
        var current = mutableListOf<OcrLine>()
        var currentBottom = 0
        sorted.forEach { line ->
            if (current.isNotEmpty() && line.top - currentBottom > threshold) {
                clusters += current
                current = mutableListOf()
                currentBottom = 0
            }
            current += line
            currentBottom = max(currentBottom, line.bottom)
        }
        if (current.isNotEmpty()) clusters += current
        return clusters
    }

    // ------------------------------------------------------------------ 课程块与字段抽取

    private fun parseClusterWithBlocks(
        cluster: List<OcrLine>,
        weekday: Int,
        periodBands: List<PeriodBand>,
        warnings: MutableList<String>,
    ): List<ParsedCourse> {
        val weekIndices = cluster.indices.filter { findWeeks(cluster[it].text) != null }
        if (weekIndices.size <= 1) {
            return listOfNotNull(parseBlock(cluster, weekday, periodBands, warnings))
        }
        val starts = weekIndices.map { idx -> findBlockNameStart(cluster, idx, weekIndices) }
        val blocks = mutableListOf<List<OcrLine>>()
        for (k in weekIndices.indices) {
            val start = starts[k]
            val end = if (k + 1 < weekIndices.size) starts[k + 1] else cluster.size
            if (start < end) blocks += cluster.subList(start, end)
        }
        return blocks.mapNotNull { parseBlock(it, weekday, periodBands, warnings) }
    }

    private fun findBlockNameStart(
        cluster: List<OcrLine>,
        weekIdx: Int,
        allWeekIndices: List<Int>,
    ): Int {
        var start = weekIdx
        var j = weekIdx - 1
        while (j >= 0) {
            val line = cluster[j]
            if (findWeeks(line.text) != null) break
            if (roomCandidate(line.text) != null) break
            if (isPureMetaLine(line.text)) break
            // 前一块的教师名通常紧跟在教室行之后、且位于上一周次块之后；
            // 当前周次行前面的第一行一定是课程名，不参与这个判断。
            if (j < weekIdx - 1 && looksLikePreviousTeacher(cluster, j, allWeekIndices)) break
            start = j
            j--
        }
        return start
    }

    private fun looksLikePreviousTeacher(
        cluster: List<OcrLine>,
        index: Int,
        allWeekIndices: List<Int>,
    ): Boolean {
        if (allWeekIndices.any { it == index }) return false
        if (index <= 0) return false
        val text = cluster[index].text.trim()
        if (text.isEmpty() || text.length > 4) return false
        if (!text.all { it in '\u4e00'..'\u9fff' }) return false
        return roomCandidate(cluster[index - 1].text) != null
    }

    private fun parseBlock(
        block: List<OcrLine>,
        weekday: Int,
        periodBands: List<PeriodBand>,
        warnings: MutableList<String>,
    ): ParsedCourse? {
        val blockText = block.joinToString("\n") { it.text }
        val weekInfo = findWeeks(blockText)
        val weekIndex = block.indexOfFirst { findWeeks(it.text) != null }

        val roomCandidates = block.mapNotNull { roomCandidate(it.text) }
        val classroom = roomCandidates
            .sortedWith(compareByDescending<Pair<String, Int>> { it.second }.thenByDescending { it.first.length })
            .firstOrNull()?.first
            .orEmpty()

        val nameSource = if (weekIndex > 0) {
            block.subList(0, weekIndex)
        } else {
            block
        }
        val nameParts = nameSource
            .filterNot { isPureMetaLine(it.text) }
            .filter { roomCandidate(it.text) == null }
            .map { cleanNameLine(it.text) }
            .filter { it.isNotBlank() }
        val fallbackNameSource = block
            .filterNot { isPureMetaLine(it.text) }
            .filter { roomCandidate(it.text) == null }
            .map { cleanNameLine(it.text) }
            .filter { it.isNotBlank() }
        val name = smartJoin(if (nameParts.isNotEmpty()) nameParts else fallbackNameSource)
        if (name.isBlank()) return null
        if (TITLE_NOISE.any { noise -> name.contains(noise) }) return null

        val metaLines = if (weekIndex >= 0) block.drop(weekIndex) else block
        val explicitPeriod = bestPeriodFromLines(metaLines)
        val geometryPeriod = periodFromGeometry(block, periodBands)
        val periods = when {
            explicitPeriod != null && explicitPeriod.start != explicitPeriod.end -> explicitPeriod
            geometryPeriod != null -> geometryPeriod
            else -> explicitPeriod
        }

        // 噪声块（例如页脚说明）通常既没有周次也没有教室。若名称完整但没有
        // 任何课程元数据，则直接丢弃，避免把标题/备注写进课表。
        if (weekInfo == null && classroom.isBlank() && explicitPeriod == null) {
            return null
        }
        if (periods == null) {
            warnings += "课程「$name」未识别到节次"
        }
        if (weekInfo == null) {
            warnings += "课程「$name」未识别到周次"
        }
        if (classroom.isBlank()) {
            warnings += "课程「$name」未识别到教室"
        }
        val start = periods?.start ?: 0
        val end = periods?.end ?: 0
        if (start < 1 || end < start || end > 14) {
            warnings += "课程「$name」节次范围异常"
        }
        val confidence = block.map { it.confidence }.average().toFloat().coerceIn(0f, 1f)
        return ParsedCourse(
            name = name,
            weekday = weekday.coerceIn(1, 7),
            startPeriod = start.coerceIn(0, 14),
            endPeriod = end.coerceIn(0, 14),
            weeks = weekInfo?.label.orEmpty(),
            classroom = classroom,
            confidence = confidence,
        )
    }

    private fun bestPeriodFromLines(lines: List<OcrLine>): PeriodRange? {
        val ranges = mutableListOf<PeriodRange>()
        val singles = mutableListOf<PeriodRange>()
        lines.forEach { line ->
            val text = line.text
            BRACKET_PERIOD_REGEX.findAll(text).forEach { m ->
                val a = m.groupValues[1].toIntOrNull() ?: return@forEach
                val b = m.groupValues[2].toIntOrNull() ?: return@forEach
                ranges += PeriodRange(min(a, b), max(a, b))
            }
            PERIOD_REGEX.findAll(text).forEach { m ->
                val a = m.groupValues[1].toIntOrNull() ?: return@forEach
                val b = m.groupValues.getOrNull(2)?.toIntOrNull()
                val start = minOf(a, b ?: a)
                val end = maxOf(a, b ?: a)
                val range = PeriodRange(start, end)
                if (start != end) ranges += range else singles += range
            }
        }
        return ranges.firstOrNull() ?: singles.firstOrNull()
    }

    private fun parseFallback(lines: List<OcrLine>, rawText: String): TimetableParseResult {
        val warnings = mutableListOf<String>()
        val heights = lines.map { it.height }.sorted()
        val medianHeight = heights[heights.size / 2]
        val threshold = max(medianHeight * 1.65f, 20f)
        val clusters = clusterLines(lines, threshold)
        val courses = mutableListOf<ParsedCourse>()
        clusters.forEach { cluster ->
            val text = cluster.joinToString("\n") { it.text }
            val labels = dayLabels(text)
            val weekday = labels.firstOrNull()?.first ?: return@forEach
            val week = findWeeks(text) ?: return@forEach
            val period = bestPeriodFromLines(cluster) ?: findPeriod(text) ?: return@forEach
            val room = cluster.mapNotNull { roomCandidate(it.text) }
                .sortedByDescending { it.second }
                .firstOrNull()?.first
                .orEmpty()
            val nameLines = cluster.map { it.text }
                .filterNot { isPureMetaLine(it) }
                .filter { roomCandidate(it) == null }
                .map { cleanNameLine(it) }
                .filter { it.isNotBlank() }
            val name = smartJoin(nameLines).ifBlank { return@forEach }
            if (TITLE_NOISE.any { name.contains(it) }) return@forEach
            if (weekday !in 1..7 || period.start !in 1..14) {
                warnings += "课程「$name」星期或节次无效"
                return@forEach
            }
            courses += ParsedCourse(
                name = name,
                weekday = weekday,
                startPeriod = period.start,
                endPeriod = period.end,
                weeks = week.label,
                classroom = room,
                confidence = cluster.map { it.confidence }.average().toFloat().coerceIn(0f, 1f),
            )
        }
        if (courses.isEmpty()) {
            warnings += "未检测到完整课表（可能缺少表头或字段不完整）"
        }
        return finish(courses, warnings, rawText, usedFallback = true)
    }

    private fun finish(
        courses: List<ParsedCourse>,
        warnings: MutableList<String>,
        rawText: String,
        usedFallback: Boolean,
    ): TimetableParseResult {
        val deduped = courses
            .groupBy { listOf(it.name, it.weekday, it.startPeriod, it.endPeriod, it.weeks, it.classroom).joinToString("|") }
            .values
            .map { group ->
                group.maxByOrNull { it.confidence } ?: group.first()
            }
            .sortedWith(
                compareBy<ParsedCourse> { it.weekday }
                    .thenBy { it.startPeriod }
                    .thenBy { it.name }
            )
        if (deduped.isEmpty() && warnings.none { it.contains("完整课表") || it.contains("未识别到") }) {
            warnings += "未检测到完整课程信息"
        }
        if (!usedFallback && deduped.isEmpty()) {
            warnings += "未能从版面中解析出课程，请检查图片是否清晰或使用人工校正"
        }
        return TimetableParseResult(
            courses = deduped,
            warnings = warnings.distinct(),
            rawText = rawText,
            usedFallback = usedFallback,
        )
    }

    // ------------------------------------------------------------------ 通用文本解析

    private fun normalizeWhitespace(text: String): String =
        text.replace('\u3000', ' ')
            .replace(Regex("""\s+"""), " ")
            .trim()

    private fun normalizeText(text: String): String =
        normalizeWhitespace(DECORATION.replace(text, " "))

    private fun dayLabels(text: String): List<Pair<Int, IntRange>> {
        val found = mutableListOf<Pair<Int, IntRange>>()
        CN_DAY_REGEX.findAll(text).forEach { match ->
            val day = cnDay(match.groupValues[1])
            if (day != null) found += day to match.range
        }
        EN_DAY_REGEX.findAll(text).forEach { match ->
            val day = enDay(match.groupValues[1])
            if (day != null) found += day to match.range
        }
        return found.sortedBy { it.second.first }
    }

    private fun cnDay(raw: String): Int? = when (raw) {
        "一", "1" -> 1
        "二", "2" -> 2
        "三", "3" -> 3
        "四", "4" -> 4
        "五", "5" -> 5
        "六", "6" -> 6
        "日", "天", "7" -> 7
        else -> null
    }

    private fun enDay(raw: String): Int? = when (raw.uppercase()) {
        "MON" -> 1
        "TUE" -> 2
        "WED" -> 3
        "THU" -> 4
        "FRI" -> 5
        "SAT" -> 6
        "SUN" -> 7
        else -> null
    }

    private fun isDayHeaderLine(text: String): Boolean {
        val labels = dayLabels(text)
        if (labels.isEmpty()) return false
        var leftover = text
        labels.sortedByDescending { it.second.first }.forEach { (_, range) ->
            leftover = leftover.removeRange(range.first, range.last + 1)
        }
        leftover = leftover.replace(Regex("""[\s:：()（）\[\]【】]"""), "")
        return leftover.length <= 2
    }

    private fun findWeeks(text: String): WeekInfo? {
        val matches = WEEK_REGEX.findAll(text).toList()
        var infos = matches.mapNotNull { m ->
            weekInfoOf(
                startRaw = m.groupValues[1],
                endRaw = m.groupValues.getOrNull(2),
                parityRaw = m.groupValues.getOrNull(3),
            )
        }
        if (infos.isEmpty()) {
            // 逐行匹配：ML Kit 可能把周次拆成独立的 "1-16" 行。
            infos = text.lineSequence().mapNotNull { rawLine ->
                val m = LOOSE_WEEK_LINE.matchEntire(rawLine.trim()) ?: return@mapNotNull null
                weekInfoOf(
                    startRaw = m.groupValues[1],
                    endRaw = m.groupValues.getOrNull(2),
                    parityRaw = m.groupValues.getOrNull(3),
                )
            }.toList()
        }
        if (infos.isEmpty()) return null
        val label = infos.joinToString(",") { it.label }
        return WeekInfo(label, infos.minOf { it.start }, infos.maxOf { it.end })
    }

    private fun weekInfoOf(
        startRaw: String,
        endRaw: String?,
        parityRaw: String?,
    ): WeekInfo? {
        val a = startRaw.toIntOrNull() ?: return null
        val b = endRaw?.toIntOrNull()
        val start = minOf(a, b ?: a)
        val end = maxOf(a, b ?: a)
        if (start < 1 || end < start || end > 60) return null
        val parity = parityRaw.orEmpty().takeIf { it == "单" || it == "双" }.orEmpty()
        val label = if (start != end) "$start-${end}周" else "${start}周"
        return WeekInfo(
            label = if (parity.isNotEmpty()) "$label($parity)" else label,
            start = start,
            end = end,
        )
    }

    private fun findPeriod(text: String): PeriodRange? {
        val match = PERIOD_REGEX.find(text) ?: return null
        val a = match.groupValues[1].toIntOrNull() ?: return null
        val b = match.groupValues.getOrNull(2)?.toIntOrNull()
        val start = minOf(a, b ?: a)
        val end = maxOf(a, b ?: a)
        return PeriodRange(start, end)
    }

    /** 解析「1-2节」「第1-2节」「第一二节」这种纯节次标签。 */
    private fun parsePeriodLabel(text: String): PeriodRange? {
        val t = normalizeWhitespace(DECORATION.replace(text, " "))
        DIGIT_PERIOD_LABEL.matchEntire(t)?.let { m ->
            val a = m.groupValues[1].toIntOrNull() ?: return null
            val b = m.groupValues.getOrNull(2)?.toIntOrNull()
            val start = minOf(a, b ?: a)
            val end = maxOf(a, b ?: a)
            if (start < 1 || end > 20) return null
            return PeriodRange(start, end)
        }
        CN_PERIOD_LABEL.matchEntire(t)?.let { m ->
            val first = parseChinesePeriods(m.groupValues[1]) ?: return null
            val second = m.groupValues.getOrNull(2)?.takeIf { it.isNotBlank() }
                ?.let { parseChinesePeriods(it) }
            return if (second != null) {
                PeriodRange(minOf(first.first, second.first), maxOf(first.second, second.second))
            } else {
                PeriodRange(first.first, first.second)
            }
        }
        return null
    }

    /**
     * 中文节次标签的常见写法：
     * 第一二节 → (1,2)、第节？、第十节 → (10,10)、第十一节 → (11,11)、九十节 → (9,10)。
     */
    private fun parseChinesePeriods(token: String): Pair<Int, Int>? {
        val t = token.trim()
        if (t.isEmpty()) return null
        if (t.length == 1) {
            val n = cnPeriodNumber(t[0]) ?: return null
            return n to n
        }
        if (t.length == 2 && t[0] == '十' && t[1] != '十') {
            val n = cnPeriodNumber(t[1]) ?: return null
            return (10 + n) to (10 + n)
        }
        if (t.length == 2) {
            val a = cnPeriodNumber(t[0]) ?: return null
            val b = cnPeriodNumber(t[1]) ?: return null
            return minOf(a, b) to maxOf(a, b)
        }
        return null
    }

    private fun cnPeriodNumber(ch: Char): Int? = when (ch) {
        '一' -> 1
        '二' -> 2
        '三' -> 3
        '四' -> 4
        '五' -> 5
        '六' -> 6
        '七' -> 7
        '八' -> 8
        '九' -> 9
        '十' -> 10
        else -> null
    }

    private fun isPureMetaLine(text: String): Boolean {
        if (findWeeks(text) != null) return true
        if (parsePeriodLabel(text) != null) return true
        val noWeek = WEEK_REGEX.replace(text, " ")
        val noPeriod = PERIOD_REGEX.replace(noWeek, " ")
        val noBracket = BRACKET_PERIOD_REGEX.replace(noPeriod, " ")
        val leftover = DECORATION.replace(noBracket, " ")
            .replace(Regex("""[\s:：()（）\[\]【】第周全节]"""), "")
        return leftover.isEmpty()
    }

    private fun cleanNameLine(text: String): String {
        var s = DECORATION.replace(text, " ")
        s = WEEK_REGEX.replace(s, " ")
        s = BRACKET_PERIOD_REGEX.replace(s, " ")
        // 常见导出的课程名末尾带「2节」数量后缀；只移除最后一个数字+节，
        // 避免把「形势与政策12节」里属于课程名的 “1”（Ⅰ被 OCR 识别成 1）也吞掉。
        s = s.replace(Regex("""\s*\d\s*节\s*$"""), "")
        return s.replace(Regex("""\s+"""), " ")
            .trim(' ', '，', ',', '；', ';', '｜', '|', '、', '。', '.')
    }

    private fun stripMetadata(text: String): String {
        var s = WEEK_REGEX.replace(text, " ")
        s = BRACKET_PERIOD_REGEX.replace(s, " ")
        s = PERIOD_REGEX.replace(s, " ")
        return cleanNameLine(s)
    }

    /**
     * 教室候选：显式“教室：”标注、楼/馆/室关键词 + 房间号、教A101 或纯房间号。
     * 返回 (教室文本, 可能性评分)。
     */
    private fun roomCandidate(text: String): Pair<String, Int>? {
        val normalized = normalizeText(text).replace(" ", "")
        if (normalized.isBlank()) return null
        val explicit = ROOM_EXPLICIT_REGEX.find(normalized)
        if (explicit != null) {
            cleanRoom(explicit.groupValues[1])?.let { return it to 6 }
        }

        ROOM_BUILDING_CODE_REGEX.find(normalized)?.let { m ->
            cleanRoom(m.groupValues[1])?.let { if (it.isNotBlank()) return it to 5 }
        }
        if (ROOM_BUILDING_ONLY_REGEX.matches(normalized)) {
            return normalized to 3
        }
        ROOM_ABBREV_REGEX.find(normalized)?.let { m ->
            cleanRoom(m.groupValues[1])?.let { if (it.isNotBlank()) return it to 4 }
        }
        ROOM_PREFIX_CODE_REGEX.matchEntire(normalized)?.let { m ->
            val prefix = ROOM_PREFIX_OCR_FIX[m.groupValues[1]] ?: m.groupValues[1]
            return "$prefix${m.groupValues[2]}" to 3
        }
        if (ROOM_CODE_REGEX.matches(normalized) && normalized.any { it.isDigit() }) {
            return normalized to 2
        }
        return null
    }

    private fun cleanRoom(raw: String): String? {
        val s = normalizeText(raw).replace(" ", "")
        if (s.isBlank()) return null
        if (s.contains("周") || s.contains("节")) return null
        return s
    }

    private fun nearestColumn(columns: List<Column>, x: Float): Column? =
        columns.minByOrNull { abs(it.centerX - x) }

    private fun periodFromGeometry(cluster: List<OcrLine>, bands: List<PeriodBand>): PeriodRange? {
        if (bands.isEmpty()) return null
        val top = cluster.minOf { it.top }.toFloat()
        val bottom = cluster.maxOf { it.bottom }.toFloat()
        val overlapping = bands.filter { it.zoneTop <= bottom && it.zoneBottom >= top }
        val candidates = if (overlapping.isNotEmpty()) {
            overlapping
        } else {
            listOf(bands.minByOrNull { abs(it.centerY - (top + bottom) / 2f) }!!)
        }
        val start = candidates.minOf { it.start }
        val end = candidates.maxOf { it.end }
        return if (start in 1..14 && end >= start) PeriodRange(start, end) else null
    }

    private fun smartJoin(parts: List<String>): String {
        val sb = StringBuilder()
        parts.forEach { part ->
            if (sb.isNotEmpty() && sb.last().isLetterOrDigit() && part.firstOrNull()?.isLetterOrDigit() == true &&
                sb.last().code < 128 && part.first().code < 128
            ) {
                sb.append(' ')
            }
            sb.append(part)
        }
        return sb.toString().trim()
    }
}
