package com.hezhi.assistant.academic

import org.json.JSONArray
import org.json.JSONObject
import org.jsoup.Jsoup
import org.jsoup.nodes.Element
import java.time.LocalDate

/**
 * 新版正方教务只读接口的结果解析（参考 whliao5am/zfnew，并兼容旧版 HTML 课表）。
 * 只在本地做字符串/JSON/HTML 解析；不做任何写回操作。
 */
object AcademicParsers {
    private val WEEK_DAY_RE = Regex("""(?:星期|周|礼拜)\s*([一二三四五六日天1-7])""")
    private val DIVIDER_RE = Regex("""^[-—=*]{4,}$""")
    private val ROOM_GUESS_RE = Regex("""楼|室|馆|场|区|厅|栋|中心|教[A-Za-z]?\d|实验""")
    private val TEACHER_RE = Regex("""^[\u4e00-\u9fa5·]{2,8}$""")
    private val DAY_MAP = mapOf(
        "一" to 1, "二" to 2, "三" to 3, "四" to 4, "五" to 5,
        "六" to 6, "日" to 7, "天" to 7,
        "1" to 1, "2" to 2, "3" to 3, "4" to 4, "5" to 5, "6" to 6, "7" to 7,
    )

    // ------------------------------------------------------------------ 周次 / 节次

    fun parseWeeks(raw: String?): List<Int> {
        val text = raw?.trim().orEmpty()
        if (text.isEmpty()) return emptyList()
        if (Regex("""[01]{8,}""").matches(text)) {
            return text.mapIndexedNotNull { index, ch -> if (ch == '1') index + 1 else null }
        }
        val normalized = text
            .replace('（', '(')
            .replace('）', ')')
            .replace('，', ',')
            .replace('；', ';')
            .replace('、', ',')
            .replace('　', ' ')
        val out = sortedSetOf<Int>()
        normalized.split(Regex("""[,;\s]+"""))
            .filter { it.isNotBlank() }
            .forEach { token ->
                val odd = token.contains("(单") || token.contains("单周") || token.contains("单")
                val even = token.contains("(双") || token.contains("双周") || token.contains("双")
                val range = Regex("""(\d{1,2})\s*(?:[-~—–至]\s*(\d{1,2}))?""").find(token) ?: return@forEach
                val a = range.groupValues[1].toIntOrNull() ?: return@forEach
                val b = range.groupValues[2].toIntOrNull() ?: a
                var from = minOf(a, b).coerceAtLeast(1)
                val to = maxOf(a, b).coerceAtMost(60)
                if (from > to) return@forEach
                if (odd != even) {
                    val wantOdd = odd
                    if ((from % 2 == 1) != wantOdd) from += 1
                    var week = from
                    while (week <= to) {
                        out += week
                        week += 2
                    }
                } else {
                    for (week in from..to) out += week
                }
            }
        return out.toList()
    }

    fun weeksLabel(weeks: List<Int>): String {
        val sorted = weeks.filter { it > 0 }.distinct().sorted()
        if (sorted.isEmpty()) return ""
        if (sorted.size == 1) return "${sorted[0]}周"
        if (sorted.zipWithNext().all { (a, b) -> b == a + 1 }) {
            return "${sorted.first()}-${sorted.last()}周"
        }
        if (sorted.size >= 2 && sorted.zipWithNext().all { (a, b) -> b == a + 2 }) {
            val parity = if (sorted.first() % 2 == 1) "单" else "双"
            return "${sorted.first()}-${sorted.last()}周($parity)"
        }
        // 每段都带“周”，保证 CourseWeeks 的 OCR 周次解析器能逐段读取。
        return sorted.joinToString(",") { "${it}周" }
    }

    fun parseSection(raw: String?): Pair<Int, Int>? {
        val text = raw?.trim().orEmpty()
        if (text.isEmpty()) return null
        val digitOnly = text.all { it.isDigit() }
        if (digitOnly && text.length == 4) {
            val a = text.substring(0, 2).toIntOrNull() ?: return null
            val b = text.substring(2, 4).toIntOrNull() ?: return null
            if (a in 1..14 && b in 1..14) return minOf(a, b) to maxOf(a, b)
        }
        val numbers = Regex("""\d+""").findAll(text).mapNotNull { it.value.toIntOrNull() }.toList()
        if (numbers.isEmpty()) return null
        val a = numbers.first().coerceIn(1, 14)
        val b = numbers.last().coerceIn(1, 14)
        return minOf(a, b) to maxOf(a, b)
    }

    private fun cleanName(name: String): String =
        name.replace(Regex("""^[（(]\s*\d+\s*[）)]\s*"""), "").trim()

    private fun cleanText(value: String?): String =
        value.orEmpty().replace(Regex("""\s+"""), " ").trim()

    private fun numberOrNull(value: String?): Double? =
        cleanText(value).takeIf { it.isNotEmpty() }?.toDoubleOrNull()

    // ------------------------------------------------------------------ 课表

    fun parseSchedule(raw: String, year: Int, term: AcademicTerm): ScheduleReport? {
        val trimmed = raw.trim()
        if (trimmed.startsWith("{") || trimmed.startsWith("[")) {
            val json = runCatching { JSONObject(trimmed) }.getOrNull()
            if (json != null) return parseScheduleJson(json, year, term)
        }
        val html = runCatching { parseScheduleHtml(raw) }.getOrNull()
        return html?.copy(year = year, term = term.term)
    }

    private fun parseScheduleJson(root: JSONObject, year: Int, term: AcademicTerm): ScheduleReport? {
        val rows = root.optJSONArray("kbList")
        val xsxx = root.optJSONObject("xsxx")
        val courses = mutableListOf<SyncedCourse>()
        if (rows != null) {
            for (i in 0 until rows.length()) {
                val row = rows.optJSONObject(i) ?: continue
                val name = cleanName(row.optString("kcmc").ifBlank { row.optString("kcmcDisplay") })
                if (name.isBlank()) continue
                val weekday = row.optString("xqj").ifBlank { row.optString("xq") }.trim().toIntOrNull() ?: continue
                if (weekday !in 1..7) continue
                val section = parseSection(row.optString("jcs").ifBlank { row.optString("jc") }) ?: continue
                val zcdRaw = when (val zcd = row.opt("zcd")) {
                    is JSONArray -> buildList {
                        for (i in 0 until zcd.length()) add(zcd.optString(i))
                    }.joinToString(",")
                    else -> row.optString("zcd")
                }
                val weeks = parseWeeks(zcdRaw)
                if (weeks.isEmpty()) continue
                courses += SyncedCourse(
                    name = name,
                    teacher = cleanText(row.optString("xm")),
                    classroom = cleanText(row.optString("cdmc")),
                    campus = cleanText(row.optString("xqmc")),
                    weekday = weekday,
                    startPeriod = section.first,
                    endPeriod = section.second,
                    weeks = weeks,
                    weeksRaw = cleanText(zcdRaw),
                )
            }
            return ScheduleReport(
                year = year,
                term = term.term,
                username = cleanText(xsxx?.optString("XM")),
                className = cleanText(xsxx?.optString("BJMC")),
                courses = mergeCourses(courses),
            )
        }
        return null
    }

    private fun parseScheduleHtml(html: String): ScheduleReport? {
        val doc = Jsoup.parse(html)
        val tables = doc.select("table")
        if (tables.isEmpty()) return null
        // 一些老系统用外层 table 做布局、内层 table 才放课表。外层表的 text() 也会
        // 包含内层星期表头，不能仅按 text 打分。优先选择“自身直接行里有 >=5 个星期表头”
        // 的表，否则退回原打分。
        val dayTables = tables.filter { table ->
            table.select("tr").any { tr ->
                nearestTable(tr) == table && dayHeaderCount(tr) >= 5
            }
        }
        val candidates = dayTables.ifEmpty { tables }
        val best = candidates.maxByOrNull { table ->
            var score = 0
            val text = table.text()
            for (d in listOf("一", "二", "三", "四", "五")) {
                if (text.contains("星期$d") || text.contains("周$d")) score += 3
            }
            val inner = table.html()
            if (inner.contains("kbcontent")) score += 4
            if (table.id() == "kbtable" || table.id() == "kblist_table") score += 4
            score
        } ?: return null
        if ((best.html().contains("kbcontent").not()) &&
            best.text().let { text -> listOf("一", "二", "三", "四", "五").none { text.contains("星期$it") || text.contains("周$it") } }
        ) {
            return null
        }

        // 只取属于该表自身的行，避免把单元格里嵌的小表格当课程行。
        val rows = best.select("tr").filter { nearestTable(it) == best }
        if (rows.isEmpty()) return null

        val grid = mutableListOf<MutableList<Element?>>()
        val occupied = mutableSetOf<Pair<Int, Int>>()
        for ((r, tr) in rows.withIndex()) {
            val line = mutableListOf<Element?>()
            var c = 0
            for (td in tr.children().filter { it.tagName() == "td" || it.tagName() == "th" }) {
                while ((r to c) in occupied) c++
                val rowspan = td.attr("rowspan").toIntOrNull()?.coerceAtLeast(1) ?: 1
                val colspan = td.attr("colspan").toIntOrNull()?.coerceAtLeast(1) ?: 1
                for (i in 0 until rowspan.coerceAtMost(40)) {
                    for (j in 0 until colspan.coerceAtMost(20)) occupied += (r + i) to (c + j)
                }
                while (line.size <= c) line.add(null)
                line[c] = td
                c += colspan
            }
            grid += line
        }

        var headerRow = -1
        var dayMap: Map<Int, Int> = emptyMap()
        for ((r, line) in grid.withIndex()) {
            val found = mutableMapOf<Int, Int>()
            for ((c, td) in line.withIndex()) {
                if (td == null) continue
                val m = WEEK_DAY_RE.find(td.text().replace(" ", "")) ?: continue
                val day = DAY_MAP[m.groupValues[1]] ?: continue
                found[c] = day
            }
            if (found.size >= 5) {
                headerRow = r
                dayMap = found
                break
            }
        }
        if (headerRow < 0) return null
        val firstDayCol = dayMap.keys.minOrNull() ?: return null

        val courses = mutableListOf<SyncedCourse>()
        var previousFrom: Int? = null
        var previousTo: Int? = null
        for (r in (headerRow + 1) until grid.size) {
            var from: Int? = null
            var to: Int? = null
            for (c in 0 until minOf(firstDayCol, grid[r].size)) {
                val td = grid[r][c] ?: continue
                val numbers = Regex("""\d{1,2}""").findAll(td.text())
                    .mapNotNull { it.value.toIntOrNull() }
                    .filter { it in 1..30 }
                    .toList()
                if (numbers.isNotEmpty()) {
                    from = numbers.first()
                    to = numbers.last()
                    break
                }
            }
            if (from == null) {
                from = (previousTo ?: previousFrom ?: 0) + 1
                to = from
            }
            if (to == null || to < from) to = from
            previousFrom = from
            previousTo = to

            for (c in firstDayCol until grid[r].size) {
                val day = dayMap[c] ?: continue
                val cell = grid[r][c] ?: continue
                if (cell.text().isBlank()) continue
                val rowspan = cell.attr("rowspan").toIntOrNull()?.coerceAtLeast(1) ?: 1
                val endPeriod = maxOf(to, from + rowspan - 1)
                val blocks = cell.select("[class*=kbcontent]")
                if (blocks.isNotEmpty()) {
                    for (block in blocks) {
                        parseCellBlock(block, day, from, endPeriod)?.let { courses += it }
                    }
                } else {
                    parseCellBlock(cell, day, from, endPeriod)?.let { courses += it }
                }
            }
        }
        return ScheduleReport(
            year = 0,
            term = 0,
            courses = mergeAdjacentPeriods(mergeCourses(courses)),
        )
    }

    private fun nearestTable(element: Element): Element? {
        var parent = element.parent()
        while (parent != null && parent.tagName() != "table") parent = parent.parent()
        return parent
    }

    private fun dayHeaderCount(row: Element): Int {
        var count = 0
        for (cell in row.children()) {
            if (cell.tagName() != "td" && cell.tagName() != "th") continue
            val m = WEEK_DAY_RE.find(cell.text().replace(" ", "")) ?: continue
            if (DAY_MAP[m.groupValues[1]] != null) count++
        }
        return count
    }

    private fun parseCellBlock(
        block: Element,
        weekday: Int,
        startPeriod: Int,
        endPeriod: Int,
    ): SyncedCourse? {
        fun fontText(prefix: String): String =
            cleanText(block.selectFirst("""font[title^="$prefix"]""")?.text())

        val rawLines = blockLines(block)
        val lines = rawLines.filterNot { isParityLine(it) }
        if (lines.isEmpty()) return null
        // 专业管理系统的课程单元格通常按“课程名 / 周次 / 全周 / 教室 / 教师”逐行展示；
        // 窄屏时课程名和教室可能被 HTML 换行拆成多行，这里按周次行切分并重新拼接。
        val weeksIndex = lines.indexOfFirst { it.contains('周') && it.any(Char::isDigit) }
        val nameText = if (weeksIndex > 0) {
            lines.subList(0, weeksIndex).joinToString("")
        } else {
            lines.firstOrNull().orEmpty()
        }
        val name = cleanName(nameText)
        if (name.isBlank() || DIVIDER_RE.matches(name)) return null

        var weeksText = fontText("周次").ifBlank {
            if (weeksIndex >= 0) lines[weeksIndex] else ""
        }
        var classroom = fontText("教室")
        var teacher = fontText("老师")
        val afterWeeks = if (weeksIndex >= 0) lines.drop(weeksIndex + 1) else lines.drop(1)
        val teacherIndex = afterWeeks.indexOfLast {
            TEACHER_RE.matches(it) && !it.contains('周')
        }
        if (teacher.isBlank() && teacherIndex >= 0) {
            teacher = afterWeeks[teacherIndex]
        }
        if (classroom.isBlank()) {
            val roomIndex = afterWeeks.indexOfFirst {
                ROOM_GUESS_RE.containsMatchIn(it) && !it.contains('周')
            }
            if (roomIndex >= 0) {
                val roomEnd = if (teacherIndex > roomIndex) teacherIndex else afterWeeks.size
                classroom = afterWeeks.subList(roomIndex, roomEnd)
                    .joinToString("")
                    .trim()
            }
        }
        val weeks = parseWeeks(weeksText)
        if (weeks.isEmpty()) return null
        return SyncedCourse(
            name = name,
            teacher = teacher,
            classroom = classroom,
            weekday = weekday,
            startPeriod = startPeriod.coerceIn(1, 14),
            endPeriod = endPeriod.coerceIn(1, 14),
            weeks = weeks,
            weeksRaw = weeksText,
        )
    }

    private fun blockLines(block: Element): List<String> {
        val html = block.html()
            .replace(Regex("""(?i)<br\s*/?>"""), "\n")
            .replace(Regex("""(?i)</(?:div|p|li|tr|td|th)>"""), "\n")
        return html.split('\n')
            .map { line -> Jsoup.parseBodyFragment(line).text().trim() }
            .filter { it.isNotEmpty() }
    }

    private fun isParityLine(line: String): Boolean =
        line.trim() in setOf("全周", "单周", "双周", "单周课", "双周课")

    /**
     * 有些课表按节次逐行返回同一门课（没有 rowspan），把相邻节次合并成一条课程。
     */
    fun mergeAdjacentPeriods(courses: List<SyncedCourse>): List<SyncedCourse> {
        val grouped = LinkedHashMap<String, MutableList<SyncedCourse>>()
        for (course in courses) {
            val key = listOf(
                course.name,
                course.weekday,
                course.classroom,
                course.teacher,
                course.campus,
                course.weeks.sorted().joinToString(","),
            ).joinToString("|")
            grouped.getOrPut(key) { mutableListOf() }.add(course)
        }
        val out = mutableListOf<SyncedCourse>()
        for (group in grouped.values) {
            var current: SyncedCourse? = null
            for (course in group.sortedBy { it.startPeriod }) {
                val existing = current
                if (existing != null && course.startPeriod <= existing.endPeriod + 1) {
                    current = existing.copy(
                        endPeriod = maxOf(existing.endPeriod, course.endPeriod),
                        weeksRaw = existing.weeksRaw.ifBlank { course.weeksRaw },
                    )
                } else {
                    existing?.let { out += it }
                    current = course
                }
            }
            current?.let { out += it }
        }
        return out.sortedWith(
            compareBy<SyncedCourse> { it.weekday }.thenBy { it.startPeriod }.thenBy { it.name }
        )
    }

    fun mergeCourses(courses: List<SyncedCourse>): List<SyncedCourse> {
        val merged = LinkedHashMap<String, SyncedCourse>()
        for (course in courses) {
            val key = listOf(
                course.name, course.weekday, course.startPeriod, course.endPeriod,
                course.classroom, course.teacher, course.campus,
            ).joinToString("|")
            val previous = merged[key]
            if (previous == null) {
                merged[key] = course
            } else {
                val weeks = (previous.weeks + course.weeks).distinct().sorted()
                merged[key] = previous.copy(
                    weeks = weeks,
                    weeksRaw = previous.weeksRaw.ifBlank { course.weeksRaw },
                )
            }
        }
        return merged.values.sortedWith(
            compareBy<SyncedCourse> { it.weekday }.thenBy { it.startPeriod }.thenBy { it.name }
        )
    }

    // ------------------------------------------------------------------ 成绩

    fun parseScores(raw: String, term: AcademicTerm): ScoreReport? {
        val root = runCatching { JSONObject(raw) }.getOrNull() ?: return null
        val items = root.optJSONArray("items") ?: return null
        val scores = mutableListOf<ScoreItem>()
        for (i in 0 until items.length()) {
            val o = items.optJSONObject(i) ?: continue
            val course = cleanText(o.optString("kcmc"))
            if (course.isBlank()) continue
            val scoreText = cleanText(o.optString("cj"))
            val numeric = numberOrNull(o.optString("cj")) ?: numberOrNull(o.optString("bfzcj"))
            scores += ScoreItem(
                course = course,
                code = cleanText(o.optString("kch")),
                nature = cleanText(o.optString("kcxzmc")),
                category = cleanText(o.optString("kclbmc")),
                teacher = cleanText(o.optString("jsxm")),
                className = cleanText(o.optString("jxbmc")),
                method = cleanText(o.optString("khfsmc")),
                examNature = cleanText(o.optString("ksxz")),
                score = scoreText,
                scoreNumeric = numeric,
                credit = numberOrNull(o.optString("xf")),
                point = numberOrNull(o.optString("jd")),
                department = cleanText(o.optString("kkbmmc")),
                note = cleanText(o.optString("bzxx")),
                submittedAt = cleanText(o.optString("tjsj")),
            )
        }
        val numericScores = scores.mapNotNull { it.scoreNumeric }
        val credits = scores.mapNotNull { it.credit }
        var weightedPoint = 0.0
        var pointWeight = 0.0
        for (item in scores) {
            val credit = item.credit
            val point = item.point
            if (credit != null && point != null && credit > 0) {
                weightedPoint += point * credit
                pointWeight += credit
            }
        }
        val summary = ScoreSummary(
            count = scores.size,
            creditTotal = credits.sum(),
            averageScore = if (numericScores.isEmpty()) null else numericScores.average(),
            averagePoint = if (pointWeight <= 0.0) null else weightedPoint / pointWeight,
        )
        return ScoreReport(
            label = "${term.year}-${term.year + 1} 学年 第 ${term.term} 学期",
            items = scores,
            summary = summary,
        )
    }

    // ------------------------------------------------------------------ 考试

    fun parseExams(raw: String, term: AcademicTerm): ExamReport? {
        val root = runCatching { JSONObject(raw) }.getOrNull() ?: return null
        val items = root.optJSONArray("items") ?: return null
        val exams = mutableListOf<ExamItem>()
        for (i in 0 until items.length()) {
            val o = items.optJSONObject(i) ?: continue
            val timeRaw = cleanText(o.optString("kssj"))
            val m = Regex("""(\d{4}-\d{1,2}-\d{1,2})\D+(\d{1,2}:\d{2})\D+(\d{1,2}:\d{2})""").find(timeRaw)
            val dateOnly = Regex("""(\d{4}-\d{1,2}-\d{1,2})""").find(timeRaw)?.groupValues?.get(1).orEmpty()
            val teacherRaw = cleanText(o.optString("jsxx"))
            exams += ExamItem(
                course = cleanText(o.optString("kcmc")),
                examName = cleanText(o.optString("ksmc")),
                date = m?.groupValues?.get(1) ?: dateOnly,
                start = m?.groupValues?.get(2).orEmpty(),
                end = m?.groupValues?.get(3).orEmpty(),
                timeRaw = timeRaw,
                room = cleanText(o.optString("cdmc")),
                campus = cleanText(o.optString("cdxqmc")).ifBlank { cleanText(o.optString("xqmc")) },
                seat = cleanText(o.optString("zwh")),
                method = cleanText(o.optString("khfs")),
                teacher = if (teacherRaw.contains('/')) teacherRaw.substringAfterLast('/') else teacherRaw,
                className = cleanText(o.optString("jxbmc")),
                credit = cleanText(o.optString("xf")),
                retake = cleanText(o.optString("cxbj")).let { it.isNotBlank() && it != "否" },
            )
        }
        exams.sortWith(compareBy<ExamItem> { it.date.isBlank() }.thenBy { it.date }.thenBy { it.start })
        return ExamReport(
            label = "${term.year}-${term.year + 1} 学年 第 ${term.term} 学期",
            items = exams,
        )
    }

    // ------------------------------------------------------------------ 调课消息

    fun parseMessages(raw: String): MessageReport? {
        val root = runCatching { JSONObject(raw) }.getOrNull() ?: return null
        val items = root.optJSONArray("items") ?: return null
        val messages = mutableListOf<AcademicMessage>()
        for (i in 0 until items.length()) {
            val o = items.optJSONObject(i) ?: continue
            messages += AcademicMessage(
                time = cleanText(o.optString("cjsj")),
                title = cleanText(o.optString("xxbt")),
                content = cleanText(o.optString("xxnr")),
                unread = cleanText(o.optString("clzt")) == "0",
            )
        }
        return MessageReport(messages)
    }

    // ------------------------------------------------------------------ 空闲教室

    fun parseEmptyRooms(raw: String, query: AcademicUrls.RoomQuery?): EmptyRoomReport? {
        val root = runCatching { JSONObject(raw) }.getOrNull() ?: return null
        val items = root.optJSONArray("items") ?: return null
        val rooms = mutableListOf<EmptyRoom>()
        for (i in 0 until items.length()) {
            val o = items.optJSONObject(i) ?: continue
            val name = cleanText(o.optString("cdmc"))
            if (name.isBlank()) continue
            rooms += EmptyRoom(
                id = cleanText(o.optString("cd_id")),
                code = cleanText(o.optString("cdbh")),
                name = name,
                shortName = cleanText(o.optString("cdjc")),
                buildingCode = cleanText(o.optString("lh")),
                building = cleanText(o.optString("jxlmc")),
                campusId = cleanText(o.optString("xqh_id")),
                campus = cleanText(o.optString("xqmc")),
                categoryId = cleanText(o.optString("cdlb_id")),
                category = cleanText(o.optString("cdlbmc")),
                seats = cleanText(o.optString("zws")).toIntOrNull(),
                borrowable = cleanText(o.optString("sfkjy")) == "是",
            )
        }
        return EmptyRoomReport(
            week = query?.week ?: 0,
            weekday = query?.weekday ?: 0,
            sectionsMask = query?.sectionsMask ?: 0,
            items = rooms,
        )
    }

    // ------------------------------------------------------------------ 校历

    private val TERM_START_RE = Regex(
        """(\d{4})-(\d{4})学年\s*(?:第)?\s*(\d+)\s*学期\s*[（(]\s*(\d{4})-(\d{1,2})-(\d{1,2})\s*至"""
    )

    fun parseTermStart(raw: String, year: Int, term: AcademicTerm): String {
        val m = TERM_START_RE.find(raw) ?: return ""
        if (m.groupValues[1].toIntOrNull() != year) return ""
        if (m.groupValues[3].toIntOrNull() != term.term) return ""
        return runCatching {
            LocalDate.of(
                m.groupValues[4].toInt(),
                m.groupValues[5].toInt(),
                m.groupValues[6].toInt(),
            ).toString()
        }.getOrDefault("")
    }
}
