package com.hezhi.assistant.learning

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDateTime

class ChaoxingParsersTest {
    @Test
    fun parsesProfileAndFid() {
        val html = """
            <html><body>
            <div aria-label="账号：张三"></div>
            <span id="siteName" title="合肥职业技术学校"></span>
            <script>var fid = '12345';</script>
            </body></html>
        """.trimIndent()
        val profile = ChaoxingParsers.parseProfile(html)
        assertEquals("张三", profile.name)
        assertEquals("合肥职业技术学校", profile.school)
        assertEquals("12345", ChaoxingParsers.parseFid(html))
    }

    @Test
    fun parsesCourses() {
        val html = """
            <a href="stucoursemiddle?courseid=111&clazzid=222&cpi=333&enc=abc">
              <span class="course-name" title="计算机网络基础"></span>
              <p class="line2 color3" title="李老师"></p>
            </a>
            <a href="stucoursemiddle?courseid=444&clazzid=555&cpi=666&enc=def">
              <span class="course-name" title="大学英语"></span>
              <p class="line2 color3" title="王老师"></p>
            </a>
        """.trimIndent()
        val courses = ChaoxingParsers.parseCourses(html)
        assertEquals(2, courses.size)
        assertEquals("计算机网络基础", courses[0].name)
        assertEquals("李老师", courses[0].teacher)
        assertEquals("111", courses[0].courseId)
        assertEquals("222", courses[0].clazzId)
        assertEquals("333", courses[0].cpi)
    }

    @Test
    fun parsesHomeworkListAndDetail() {
        val listHtml = """
            <div><span>1/2</span></div></div>
            <li onclick="goTask(this);" data="https%3A%2F%2Fmooc1.chaoxing.com%2Fmooc-ans%2Fwork%2Ftask%3FworkId%3D9">
              <p class="overHidden2 fl">实验4 整体调试实验报告</p>
              <p class="status fl">未提交</p>
            </li>
        """.trimIndent()
        val list = ChaoxingParsers.parseHomeworkList(listHtml)
        assertEquals(1 to 2, list.progress)
        assertEquals(1, list.items.size)
        assertEquals("实验4 整体调试实验报告", list.items[0].title)
        assertEquals("未提交", list.items[0].status)
        assertTrue(list.items[0].url.startsWith("https://mooc1.chaoxing.com/"))

        val detailHtml = """
            <html><head><title>作业详情</title></head>
            <body>作业详情 实验4 整体调试实验报告 题量: 1 满分: 100
            作答时间: 06-21 18:51 至 07-01 18:51 智能分析 68 分</body></html>
        """.trimIndent()
        val detail = ChaoxingParsers.parseHomeworkDetail(detailHtml)
        assertEquals("实验4 整体调试实验报告", detail.title)
        assertEquals("07-01 18:51", detail.deadline)
        assertEquals("68", detail.score)
        assertFalse(ChaoxingParsers.isHomeworkPending("已完成"))
        assertTrue(ChaoxingParsers.isHomeworkPending("未提交"))
    }

    @Test
    fun parsesExamRows() {
        val html = """
            <table>
            <tr class="dataTr">
              <td>1</td><td>高等数学期中</td><td>2026-12-28 09:00 至 2026-12-28 11:00</td>
              <td>120</td><td>未开始</td><td>未作答</td><td></td><td>闭卷</td>
            </tr>
            </table>
        """.trimIndent()
        val rows = ChaoxingParsers.parseExamRows(html)
        assertEquals(1, rows.size)
        assertEquals("高等数学期中", rows[0].name)
        assertEquals(LocalDateTime.of(2026, 12, 28, 9, 0), rows[0].start)
        assertEquals(LocalDateTime.of(2026, 12, 28, 11, 0), rows[0].end)
        assertEquals("120", rows[0].duration)
        assertEquals("闭卷", rows[0].mode)
    }

    @Test
    fun parsesNoticesJsonAndClassifiesSignIn() {
        val json = """
            {"status":true,"notices":{"list":[
              {"id":"n1","title":"课堂签到通知","content":"请同学们在学习通完成签到","createrName":"李老师",
               "completeTime":"2026-12-17 08:00:00","isread":"0"},
              {"id":"n2","title":"无关通知","content":"校园网维护","createrName":"管理员",
               "completeTime":"2026-12-15 08:00:00","isread":"1"}
            ]}}
        """.trimIndent()
        val notices = ChaoxingParsers.parseNotices(json)
        assertEquals(2, notices.size)
        assertEquals("课堂签到通知", notices[0].title)
        assertFalse(notices[0].isRead)
        assertTrue(notices[0].title.contains("签到"))
        assertNotNull(notices[0].timeMillis)
        assertTrue(notices[1].isRead)
    }

    @Test
    fun parsesNoticeAttachmentWorkUrl() {
        val json = """
            {"status":true,"notices":{"list":[
              {"id":"n1","title":"作业:《建筑施工技术》新建作业6",
               "content":"课程名称：建筑施工技术\n作业名称：新建作业6",
               "createrName":"学习通知","completeTime":"2026-12-09 20:07:19","isread":"0",
               "attachment":"[{\"att_web\":{\"title\":\"新建作业6\",\"url\":\"https://mooc1-api.chaoxing.com/examApi/intoexamorwork?taskrefId=1&courseId=2&classId=3&workOrExam=work&enc=abc\",\"examOrWork\":\"work\"}}]"}
            ]}}
        """.trimIndent()
        val notices = ChaoxingParsers.parseNotices(json)
        assertEquals(1, notices.size)
        assertEquals("新建作业6", notices[0].attachmentName)
        assertTrue(notices[0].attachmentUrl.startsWith("https://mooc1-api.chaoxing.com/examApi/intoexamorwork"))
        assertTrue(notices[0].attachmentUrl.contains("workOrExam=work"))
    }

    @Test
    fun nearestDateTimeHandlesYearBoundary() {
        val now = LocalDateTime.of(2026, 12, 17, 0, 0)
        val deadline = ChaoxingParsers.nearestDateTime("01-02 18:30", now)
        assertNotNull(deadline)
        val resolved = java.time.Instant.ofEpochMilli(deadline!!)
            .atZone(java.time.ZoneId.of("Asia/Shanghai")).toLocalDateTime()
        assertEquals(LocalDateTime.of(2027, 1, 2, 18, 30), resolved)
    }
}
