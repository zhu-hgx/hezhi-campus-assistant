package com.hezhi.assistant.academic

import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class AcademicParsersTest {
    private val term = AcademicTerm(2025, 1)

    @Test
    fun parsesScheduleJsonMergesSameSlotWeeks() {
        val raw = """
            {
              "xsxx": {"XM": "张三", "BJMC": "24计算机网络技术1班"},
              "kbList": [
                {"kcmc":"高等数学","xqj":"1","jcs":"1-2","zcd":"1-16周","xm":"李老师","cdmc":"教A101","xqmc":"汇心湖校区"},
                {"kcmc":"高等数学","xqj":"1","jcs":"1-2","zcd":"1-15周(单)","xm":"李老师","cdmc":"教A101","xqmc":"汇心湖校区"},
                {"kcmc":"大学英语","xqj":"3","jc":"3,4","zcd":"1-8周,10-16周","xm":"王老师","cdmc":"教B203"},
                {"kcmc":"体育","xqj":"5","jcs":"1-2","zcd":["1-8周"],"xm":"赵老师","cdmc":"体育馆","xqmc":"汇心湖校区"}
              ]
            }
        """.trimIndent()
        val report = AcademicParsers.parseSchedule(raw, 2025, term)
        assertNotNull(report)
        report!!
        assertEquals("张三", report.username)
        assertEquals("24计算机网络技术1班", report.className)
        assertEquals(3, report.courses.size)
        val math = report.courses.first { it.name == "高等数学" }
        assertEquals(1, math.weekday)
        assertEquals(1, math.startPeriod)
        assertEquals(2, math.endPeriod)
        assertEquals((1..16).toList(), math.weeks)
        assertEquals("李老师", math.teacher)
        assertEquals("教A101", math.classroom)
        assertEquals("汇心湖校区", math.campus)
        val english = report.courses.first { it.name == "大学英语" }
        assertEquals(3, english.startPeriod)
        assertEquals(4, english.endPeriod)
        assertEquals((1..8).toList() + (10..16).toList(), english.weeks)
        assertEquals((1..8).toList(), report.courses.first { it.name == "体育" }.weeks)
    }

    @Test
    fun parsesLegacyScheduleHtml() {
        val html = """
            <html><body>
            <table id="kbtable">
              <tr><th>节次</th><th>星期一</th><th>星期二</th><th>星期三</th><th>星期四</th><th>星期五</th></tr>
              <tr>
                <td>1-2</td>
                <td><div class="kbcontent">高等数学<br>1-16周<br>李老师<br>教A101</div></td>
                <td></td><td></td><td></td><td></td>
              </tr>
            </table>
            </body></html>
        """.trimIndent()
        val report = AcademicParsers.parseSchedule(html, 2025, term)
        assertNotNull(report)
        val course = report!!.courses.single()
        assertEquals("高等数学", course.name)
        assertEquals(1, course.weekday)
        assertEquals(1, course.startPeriod)
        assertEquals(2, course.endPeriod)
        assertEquals((1..16).toList(), course.weeks)
        assertEquals("教A101", course.classroom)
        assertEquals("李老师", course.teacher)
    }

    @Test
    fun parsesProfessionalManagementTimetableHtml() {
        val html = """
            <html><body>
            <table><tr><td>
            <table>
              <tr><td colspan="6">学生姓名</td></tr>
              <tr><th>节次</th><th>星期一</th><th>星期二</th><th>星期三</th><th>星期四</th><th>星期五</th></tr>
              <tr>
                <td>1</td>
                <td><div>大学美育</div><div>2-15周</div><div>全周</div><div>G教学楼C-206教室</div><div>张鹏</div></td>
                <td></td><td></td>
                <td><div>建筑工程</div><div>构造与识</div><div>图</div><div>2-19周</div><div>全周</div>
                    <div>G教学楼</div><div>C-206教</div><div>室</div><div>贾晨琛</div></td>
                <td></td>
              </tr>
              <tr>
                <td>2</td>
                <td><div>大学美育</div><div>2-15周</div><div>全周</div><div>G教学楼C-206教室</div><div>张鹏</div></td>
                <td></td><td></td><td></td><td></td>
              </tr>
            </table>
            </td></tr></table>
            </body></html>
        """.trimIndent()
        val report = AcademicParsers.parseSchedule(html, 2026, AcademicTerm(2026, 1))
        assertNotNull(report)
        assertEquals(2, report!!.courses.size)
        val art = report.courses.first { it.name == "大学美育" }
        assertEquals((2..15).toList(), art.weeks)
        assertEquals("G教学楼C-206教室", art.classroom)
        assertEquals("张鹏", art.teacher)
        assertEquals(1, art.startPeriod)
        assertEquals(2, art.endPeriod)
        val building = report.courses.first { it.name == "建筑工程构造与识图" }
        assertEquals((2..19).toList(), building.weeks)
        assertEquals("G教学楼C-206教室", building.classroom)
        assertEquals("贾晨琛", building.teacher)
        assertEquals(4, building.weekday)
    }

    @Test
    fun parsesWeekFormats() {
        assertEquals((1..15 step 2).toList(), AcademicParsers.parseWeeks("1-16周(单)"))
        assertEquals((1..8).toList() + (10..16).toList(), AcademicParsers.parseWeeks("1-8周,10-16周"))
        assertEquals(listOf(1, 3, 5, 7, 9), AcademicParsers.parseWeeks("1010101010"))
        assertEquals(listOf(1, 3, 5), AcademicParsers.parseWeeks("1,3,5周"))
        assertEquals("1-15周(单)", AcademicParsers.weeksLabel((1..15 step 2).toList()))
        assertEquals("1-16周", AcademicParsers.weeksLabel((1..16).toList()))
        assertEquals("1-16周", AcademicParsers.parseScheduleJsonTestLabel((1..16).toList()))
    }

    @Test
    fun parsesSectionFormats() {
        assertEquals(1 to 2, AcademicParsers.parseSection("1-2"))
        assertEquals(1 to 2, AcademicParsers.parseSection("0102"))
        assertEquals(3 to 3, AcademicParsers.parseSection("3"))
        assertEquals(3 to 4, AcademicParsers.parseSection("3,4"))
        assertNull(AcademicParsers.parseSection(""))
    }

    @Test
    fun parsesScoresAndSummary() {
        val raw = """
            {"items":[
              {"kcmc":"高等数学","kch":"MATH1","kcxzmc":"必修","kclbmc":"公共基础","jsxm":"李老师",
               "jxbmc":"24网络1班","khfsmc":"考试","ksxz":"正常考试","cj":"92.5","xf":"4","jd":"4.0",
               "kkbmmc":"基础部","bzxx":"","tjsj":"2026-01-10"},
              {"kcmc":"体育","cj":"良好","xf":"1","jd":"3.0"},
              {"kcmc":"英语","cj":"55","xf":"2","jd":"0"}
            ]}
        """.trimIndent()
        val report = AcademicParsers.parseScores(raw, term)
        assertNotNull(report)
        report!!
        assertEquals(3, report.items.size)
        assertEquals(92.5, report.items[0].scoreNumeric!!, 0.001)
        assertNull(report.items[1].scoreNumeric)
        assertEquals(55.0, report.items[2].scoreNumeric!!, 0.001)
        assertEquals(3, report.summary.count)
        assertEquals(7.0, report.summary.creditTotal, 0.001)
        assertEquals((92.5 + 55.0) / 2, report.summary.averageScore!!, 0.001)
        assertEquals((4.0 * 4 + 3.0 * 1 + 0.0 * 2) / 7.0, report.summary.averagePoint!!, 0.001)
        val roundTrip = ScoreReport.fromJson(report.toJson())
        assertEquals(report.items.size, roundTrip.items.size)
        assertEquals(report.summary.averagePoint!!, roundTrip.summary.averagePoint!!, 0.001)
    }

    @Test
    fun parsesExamsMessagesRoomsAndTermStart() {
        val term = AcademicTerm(2026, 1)
        val exams = AcademicParsers.parseExams(
            """{"items":[
              {"kcmc":"高等数学","ksmc":"期末考试","kssj":"2026-12-10(16:20-18:20)",
               "cdmc":"教A101","xqmc":"汇心湖校区","zwh":"12","khfs":"闭卷","jsxx":"教务处/李老师",
               "jxbmc":"24网络1班","xf":"4","cxbj":"否"},
              {"kcmc":"大学英语","kssj":"时间待定"}
            ]}""",
            term,
        )
        assertNotNull(exams)
        assertEquals(2, exams!!.items.size)
        assertEquals("2026-12-10", exams.items[0].date)
        assertEquals("16:20", exams.items[0].start)
        assertEquals("李老师", exams.items[0].teacher)
        assertFalse(exams.items[0].retake)
        assertEquals("时间待定", exams.items[1].timeRaw)

        val messages = AcademicParsers.parseMessages(
            """{"items":[{"cjsj":"2026-12-01 10:00","xxbt":"调课通知","xxnr":"周三英语改到周四","clzt":"0"}]}"""
        )
        assertEquals(1, messages!!.items.size)
        assertTrue(messages.items.single().unread)

        val rooms = AcademicParsers.parseEmptyRooms(
            """{"items":[{"cd_id":"1","cdbh":"A101","cdmc":"教A101","cdjc":"A101","lh":"A",
                "jxlmc":"教学楼A","xqh_id":"1","xqmc":"汇心湖校区","cdlb_id":"01","cdlbmc":"普通教室",
                "zws":"60","sfkjy":"是"}]}""",
            AcademicUrls.RoomQuery(2026, term, 3, 2, 3, "1"),
        )
        assertEquals(1, rooms!!.items.size)
        assertEquals(60, rooms.items[0].seats)
        assertTrue(rooms.items[0].borrowable)
        assertEquals(3, rooms.week)

        val start = AcademicParsers.parseTermStart(
            "2026-2027学年 第1学期(2026-09-07至2027-01-17)",
            2026,
            AcademicTerm(2026, 1),
        )
        assertEquals("2026-09-07", start)
        assertEquals("", AcademicParsers.parseTermStart(
            "2026-2027学年 第2学期(2027-02-22至2027-07-01)",
            2026,
            AcademicTerm(2026, 1),
        ))
    }

    @Test
    fun derivesAcademicBasesAndTerm() {
        val vpn = "https://hfzy.vpn.htc.edu.cn:10443/https/webvpnabc"
        val bases = AcademicUrls.candidateBases("$vpn/edu_major/xtgl/index_initMenu.html?x=1")
        assertEquals("$vpn/edu_major/", bases.first())
        assertTrue(bases.contains("$vpn/edu_major/jwglxt/"))
        val jw = AcademicUrls.candidateBases("$vpn/edu_major/jwglxt/xtgl/index_initMenu.html")
        assertEquals("$vpn/edu_major/jwglxt/", jw.first())
        val fromKbcx = AcademicUrls.candidateBases("$vpn/edu_major/kbcx/xskbcx_cxXsKb.html?gnmkdm=N2151")
        assertEquals("$vpn/edu_major/", fromKbcx.first())

        assertEquals(AcademicTerm(2026, 1), AcademicDefaults.currentTerm(LocalDate.of(2026, 9, 1)))
        assertEquals(AcademicTerm(2025, 1), AcademicDefaults.currentTerm(LocalDate.of(2026, 1, 15)))
        assertEquals(AcademicTerm(2025, 2), AcademicDefaults.currentTerm(LocalDate.of(2026, 3, 1)))
        assertEquals("3", AcademicTerm(2025, 1).xqm)
        assertEquals("12", AcademicTerm(2025, 2).xqm)
        assertEquals("16", AcademicTerm(2025, 3).xqm)
    }

    @Test
    fun webVpnTokenMatchesGatewayBundle() {
        // 这些值来自学校 WebVPN 页面里实际出现的链接（已在本机用 curl 验证）
        assertEquals("3fcd2ad6ffa12167dd64a6226077d35a", WebVpnToken.forHost("dl.htc.edu.cn"))
        assertEquals("dc12acf8a7e7203311731541e54a194e", WebVpnToken.forHost("tyht.htc.edu.cn"))
        assertEquals("485c369d7b5cc56ea1d925b375b91fec", WebVpnToken.forHost("zygl.htc.edu.cn"))
        assertEquals(
            "572a7565034aef8be495b150587afe12da814daa4ece43cdcce97b0975014de5",
            WebVpnToken.forHost("zygl.htc.edu.cn:9080"),
        )
        assertEquals("8e065214303dc75579c07a61403e5ce6", WebVpnToken.forHost("res.wx.qq.com"))
        assertEquals(
            "https://hfzy.vpn.htc.edu.cn:10443/https/webvpn572a7565034aef8be495b150587afe12da814daa4ece43cdcce97b0975014de5/edu_major/stuMainPage.do",
            AcademicDefaults.ACADEMIC_ENTRY,
        )
        assertEquals(
            "https://hfzy.vpn.htc.edu.cn:10443/https/webvpn572a7565034aef8be495b150587afe12da814daa4ece43cdcce97b0975014de5/edu_major/xtgl/index_initMenu.html?a=1#x",
            WebVpnUrls.proxyIfInternal("https://zygl.htc.edu.cn:9080/edu_major/xtgl/index_initMenu.html?a=1#x"),
        )
        assertNull(WebVpnUrls.proxyIfInternal("https://dl.htc.edu.cn/rod_cas_server/login"))
        assertNull(
            WebVpnUrls.proxyIfInternal(
                "https://hfzy.vpn.htc.edu.cn:10443/https/webvpn572a7565034aef8be495b150587afe12da814daa4ece43cdcce97b0975014de5/edu_major/",
            ),
        )
    }
}

/**
 * 只测试模型序列化，避免测试文件里关心 parser 的内部实现细节。
 */
private fun AcademicParsers.parseScheduleJsonTestLabel(weeks: List<Int>): String =
    SyncedCourse(
        name = "测试课程",
        weekday = 1,
        startPeriod = 1,
        endPeriod = 2,
        weeks = weeks,
    ).toJson().optString("weeks")

@Suppress("unused")
private fun unusedJsonObject(): JSONObject = JSONObject()
