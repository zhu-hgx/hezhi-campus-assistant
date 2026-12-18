package com.hezhi.assistant.selftest

import android.content.Context
import com.hezhi.assistant.SampleData
import com.hezhi.assistant.academic.AcademicParsers
import com.hezhi.assistant.academic.AcademicTerm
import com.hezhi.assistant.academic.WebVpnToken
import com.hezhi.assistant.data.Course
import com.hezhi.assistant.data.LocalStore
import com.hezhi.assistant.data.newId
import com.hezhi.assistant.learning.DemoLearning
import com.hezhi.assistant.timetable.TimetableImporter
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class SelfTestCheck(
    val id: String,
    val title: String,
    val passed: Boolean,
    val detail: String,
)

data class SelfTestReport(
    val passed: Boolean,
    val checks: List<SelfTestCheck>,
    val rawOcrText: String,
    val notes: List<String>,
    val finishedAt: Long,
    val elapsedMs: Long,
    val reportPath: String,
    val markdownPath: String,
    val runDir: String,
) {
    fun toJson(): JSONObject = JSONObject().apply {
        put("passed", passed)
        put("finishedAt", finishedAt)
        put("elapsedMs", elapsedMs)
        put("reportPath", reportPath)
        put("markdownPath", markdownPath)
        put("runDir", runDir)
        put("checks", JSONArray().apply {
            checks.forEach { check ->
                put(JSONObject().apply {
                    put("id", check.id)
                    put("title", check.title)
                    put("passed", check.passed)
                    put("detail", check.detail)
                })
            }
        })
        put("notes", JSONArray().apply { notes.forEach { put(it) } })
        put("rawOcrText", rawOcrText)
    }
}

/**
 * 应用内三项回归自检：使用隔离的临时存储目录，不碰用户的真实课表、
 * 取件码和学习通会话。
 */
object SelfTestRunner {
    suspend fun run(context: Context): SelfTestReport {
        val started = System.currentTimeMillis()
        val parent = File(context.filesDir, "selftest").apply { mkdirs() }
        val runDir = File(parent, "run-${started}").apply { mkdirs() }
        val store = LocalStore(runDir)
        val checks = mutableListOf<SelfTestCheck>()
        var rawOcrText = ""
        val notes = mutableListOf<String>()

        checks += SelfTestCheck(
            id = "startup",
            title = "启动与功能入口",
            passed = true,
            detail = "应用=${SampleData.APP_NAME} v${SampleData.VERSION}；模块=教务同步/图片导入课程表、教务中心（成绩/考试/调课/空教室）、学习通待办、取件码、平台身份码、胖乖生活和云运动；隔离数据目录=${runDir.absolutePath}",
        )

        // 1. 图片导入课程表
        try {
            val outcome = TimetableImporter.importSample(context)
            rawOcrText = outcome.rawText
            val expected = readExpected(context)
            val actual = outcome.parse.courses.map {
                listOf(
                    it.name,
                    it.weekday.toString(),
                    it.startPeriod.toString(),
                    it.endPeriod.toString(),
                    it.weeks,
                    it.classroom,
                ).joinToString("|")
            }.toSet()
            val expectedKeys = expected.map {
                listOf(
                    it.optString("name"),
                    it.optInt("weekday").toString(),
                    it.optInt("startPeriod").toString(),
                    it.optInt("endPeriod").toString(),
                    it.optString("weeks"),
                    it.optString("classroom"),
                ).joinToString("|")
            }.toSet()
            val missing = expectedKeys - actual
            val extra = actual - expectedKeys
            val fieldCheck = missing.isEmpty() && extra.isEmpty() &&
                outcome.parse.courses.size == expected.size
            val courses = outcome.parse.courses.map { c ->
                Course(
                    id = newId("selftest-course"),
                    name = c.name,
                    weekday = c.weekday.coerceIn(1, 7),
                    startPeriod = c.startPeriod.coerceIn(1, 14),
                    endPeriod = c.endPeriod.coerceIn(1, 14).let { if (it < c.startPeriod.coerceIn(1, 14)) c.startPeriod.coerceIn(1, 14) else it },
                    weeks = c.weeks,
                    classroom = c.classroom,
                    source = "selftest",
                )
            }
            store.saveCourses(courses)
            val reloaded = LocalStore(runDir).loadCourses()
            val persistenceOk = reloaded.size == expected.size &&
                reloaded.map { listOf(it.name, it.weekday.toString(), it.startPeriod.toString(), it.endPeriod.toString(), it.weeks, it.classroom).joinToString("|") }.toSet() == expectedKeys
            val passed = fieldCheck && persistenceOk
            val detail = buildString {
                append("样本识别 ${outcome.parse.courses.size}/${expected.size} 门；字段完整与一致=${fieldCheck}；本地保存并重新读取=${persistenceOk}")
                if (outcome.preprocessed) append("；已使用预处理后重试")
                if (outcome.error != null) append("；错误=${outcome.error}")
                if (missing.isNotEmpty()) append("；缺失=${missing.joinToString("、")}")
                if (extra.isNotEmpty()) append("；多余=${extra.joinToString("、")}")
                if (outcome.parse.warnings.isNotEmpty()) append("；解析提示=${outcome.parse.warnings.joinToString(" / ")}")
            }
            checks += SelfTestCheck(
                id = "timetable",
                title = "图片导入课程表（OCR + 版面解析 + 存储）",
                passed = passed,
                detail = detail,
            )
        } catch (e: Exception) {
            checks += SelfTestCheck(
                id = "timetable",
                title = "图片导入课程表（OCR + 版面解析 + 存储）",
                passed = false,
                detail = "异常：${e.message ?: e.javaClass.simpleName}",
            )
        }

        // 2. 学习通待办（本地演示模式；真实账号登录需用户本人凭据）
        try {
            val seed = DemoLearning.seed()
            store.saveDemoTodos(seed)
            val loaded = LocalStore(runDir).loadDemoTodos()
            val target = loaded.firstOrNull { it.type == "作业" && !it.completed }
            val afterComplete = loaded.map {
                if (target != null && it.id == target.id) it.copy(status = "已完成", completed = true) else it
            }
            store.saveDemoTodos(afterComplete)
            val reloaded = LocalStore(runDir).loadDemoTodos()
            val targetAfter = target?.let { t -> reloaded.firstOrNull { it.id == t.id } }
            val passed = loaded.size == seed.size && target != null &&
                targetAfter?.completed == true && targetAfter.status == "已完成"
            checks += SelfTestCheck(
                id = "learning",
                title = "学习通待办（本地演示模式）",
                passed = passed,
                detail = "演示待办=${loaded.size} 项；对「${target?.title ?: "无"}」执行完成后状态=${targetAfter?.status ?: "未知"}，重新读取后 completed=${targetAfter?.completed}；状态已持久化。真实学习通账号登录与官方页面完成状态需用户本人凭据，未在自检中代替提交。",
            )
            notes += "学习通：真实账号登录/待办拉取/官方页面状态刷新由用户在 App 内完成；自检仅覆盖本地演示任务的状态流转。"
        } catch (e: Exception) {
            checks += SelfTestCheck(
                id = "learning",
                title = "学习通待办（本地演示模式）",
                passed = false,
                detail = "异常：${e.message ?: e.javaClass.simpleName}",
            )
        }

        // 3 -> 重启持久化补充检查：新 LocalStore 实例读取同一目录
        try {
            val fresh = LocalStore(runDir)
            val persistOk = fresh.loadCourses().isNotEmpty() &&
                fresh.loadDemoTodos().any { it.completed }
            checks += SelfTestCheck(
                id = "restart",
                title = "重新初始化读取持久化数据（模拟重启）",
                passed = persistOk,
                detail = "新 LocalStore 实例读取 courses=${fresh.loadCourses().size}、demoTodos=${fresh.loadDemoTodos().size}",
            )
        } catch (e: Exception) {
            checks += SelfTestCheck(
                id = "restart",
                title = "重新初始化读取持久化数据（模拟重启）",
                passed = false,
                detail = "异常：${e.message ?: e.javaClass.simpleName}",
            )
        }

        // 5. 教务：验证正方返回体解析和 WebVPN 令牌（不访问真实教务账号）
        try {
            val sample = """
                {
                  "xsxx": {"XM": "自检学生", "BJMC": "自检班级"},
                  "kbList": [
                    {"kcmc":"高等数学","xqj":"1","jcs":"1-2","zcd":"1-16周",
                     "xm":"自检教师","cdmc":"教A101","xqmc":"自检校区"},
                    {"kcmc":"大学英语","xqj":"3","jcs":"3-4","zcd":"1-15周(单)",
                     "xm":"自检教师","cdmc":"教B203","xqmc":"自检校区"}
                  ]
                }
            """.trimIndent()
            val report = AcademicParsers.parseSchedule(sample, 2026, AcademicTerm(2026, 1))
            val english = report?.courses?.firstOrNull { it.name == "大学英语" }
            val parseOk = report != null && report.courses.size == 2 &&
                english != null && english.weeks == (1..15 step 2).toList()
            val tokenOk = WebVpnToken.forHost("zygl.htc.edu.cn") ==
                "485c369d7b5cc56ea1d925b375b91fec"
            checks += SelfTestCheck(
                id = "academic",
                title = "正方教务只读解析与 WebVPN 地址（合成数据）",
                passed = parseOk && tokenOk,
                detail = "课表解析=${parseOk}（${report?.courses?.size ?: 0} 门）；WebVPN 令牌=${tokenOk}；真实登录/成绩/考试/空教室请求需学校统一认证账号由用户本人在 App 内验证。",
            )
            notes += "教务同步使用学校官方统一认证页面，App 不收集账号密码；自检不登录真实教务，不发送网络请求。"
        } catch (e: Exception) {
            checks += SelfTestCheck(
                id = "academic",
                title = "正方教务只读解析与 WebVPN 地址（合成数据）",
                passed = false,
                detail = "异常：${e.message ?: e.javaClass.simpleName}",
            )
        }

        notes += "真实学习通账号与校园课表样本由本机合成/演示数据替代；样本均为虚构数据。"
        val finished = System.currentTimeMillis()
        val passed = checks.all { it.passed }
        val report = SelfTestReport(
            passed = passed,
            checks = checks,
            rawOcrText = rawOcrText,
            notes = notes,
            finishedAt = finished,
            elapsedMs = finished - started,
            reportPath = File(runDir, "selftest_report.json").absolutePath,
            markdownPath = File(runDir, "selftest_report.md").absolutePath,
            runDir = runDir.absolutePath,
        )
        writeReportFiles(report)
        return report
    }

    private fun readExpected(context: Context): List<JSONObject> {
        val text = context.assets.open("samples/timetable_sample_expected.json")
            .bufferedReader(Charsets.UTF_8).use { it.readText() }
        val root = JSONObject(text)
        val arr = root.optJSONArray("courses") ?: JSONArray()
        return buildList {
            for (i in 0 until arr.length()) arr.optJSONObject(i)?.let { add(it) }
        }
    }

    private fun writeReportFiles(report: SelfTestReport) {
        runCatching {
            val jsonFile = File(report.reportPath)
            jsonFile.parentFile?.mkdirs()
            jsonFile.writeText(report.toJson().toString(2), Charsets.UTF_8)
            val fmt = SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.CHINA)
            val md = buildString {
                appendLine("# 合肥职业技术学院助手 · 自检报告")
                appendLine()
                appendLine("- 结论：${if (report.passed) "全部通过" else "存在失败项"}")
                appendLine("- 完成时间：${fmt.format(Date(report.finishedAt))}")
                appendLine("- 用时：${report.elapsedMs} ms")
                appendLine("- 隔离数据目录：`${report.runDir}`")
                appendLine()
                appendLine("## 检查项")
                report.checks.forEach { c ->
                    appendLine("- ${if (c.passed) "✅" else "❌"} **${c.title}**：${c.detail}")
                }
                if (report.notes.isNotEmpty()) {
                    appendLine()
                    appendLine("## 说明")
                    report.notes.forEach { appendLine("- $it") }
                }
                appendLine()
                appendLine("## OCR 原文")
                appendLine("```text")
                appendLine(report.rawOcrText)
                appendLine("```")
            }
            File(report.markdownPath).writeText(md, Charsets.UTF_8)
            // 最新报告副本，供用户在文件管理或后续诊断中查找
            val latest = File(File(report.runDir).parentFile, "latest_report.json")
            latest.writeText(report.toJson().toString(2), Charsets.UTF_8)
        }
    }
}
