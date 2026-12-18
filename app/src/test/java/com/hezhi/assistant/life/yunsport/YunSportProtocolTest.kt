package com.hezhi.assistant.life.yunsport

import org.json.JSONArray
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Base64

class YunSportProtocolTest {
    @Test
    fun md5SignMatchesKnownRequest() {
        assertEquals(
            "645e48a9626f604cc80382780b5d05f6",
            YunSportProtocol.md5Sign("1797461408", "ABCDEF00-1234-5678-9012-ABCDEF123456"),
        )
    }

    @Test
    fun sm4EncryptAndDecryptRoundTripMatchesReferenceFixture() {
        val plain = """{"tableName":"crs_run_record122"}""".toByteArray()
        val cipher = YunSportCrypto.encrypt(plain)
        assertEquals(
            "Kd2S/OxiNbzmhr+GZgrZsrYPGEkkqyHQOJIHdo0o+bZBJwpdP0N5HVCVJuvuj+Eu",
            Base64.getEncoder().encodeToString(cipher),
        )
        assertTrue(YunSportCrypto.decrypt(cipher).contentEquals(plain))
    }

    @Test
    fun decodeGzipEncryptedResponse() {
        val fixture = "tsrEicHIhENTcLOvPwwdvEMpaRCFvH/rGejQ6Xju8CUcDQm/teq89JhtvJI0E8RL"
        val decoded = YunSportCrypto.decryptEnvelopeContent(fixture).toString(Charsets.UTF_8)
        assertEquals("""{"sumKm":2.24,"sumNumber":"1"}""", decoded)
    }

    @Test
    fun parsesHomeTargetsAndCurrentTask() {
        val data = JSONObject(
            """
            {
              "raTargetNum": 30,
              "qualifiedCount": 5,
              "distance": "1.2",
              "isMorning": "Y",
              "cralist": [
                {
                  "raName": "校园健康跑",
                  "raSingleMileageMin": "2.0",
                  "raSingleMileageMax": "5.0",
                  "raWeekTime": "每周至少 3 次",
                  "dayStartTime": "06:00",
                  "dayEndTime": "22:00",
                  "raMinDislikes": 3,
                  "raTargetNum": 30
                }
              ]
            }
            """.trimIndent(),
        )
        val home = YunSportParser.parseHome(data)
        assertEquals(30, home.targetCount)
        assertEquals(5, home.qualifiedCount)
        assertEquals(1.2, home.todayDistance!!, 0.001)
        assertEquals(true, home.isMorning)
        assertEquals("校园健康跑", home.taskName)
        assertEquals(2.0, home.minMileage!!, 0.001)
        assertEquals("06:00", home.dayStart)
        assertEquals(3, home.minDislikes)
    }

    @Test
    fun parsesTermsAndRecordsWithQualification() {
        val terms = YunSportParser.parseTerms(
            JSONArray(
                """[{"xq":"1","sjd":"2026.09.01-2027.01.31","value":"crs_run_record122_20261","key":"2026-2027 学年 第一学期","xnYear":"2026-2027"}]""",
            ),
        )
        assertEquals(1, terms.size)
        assertEquals("crs_run_record122_20261", terms[0].tableName)
        assertEquals("2026-2027 学年 第一学期", terms[0].label)

        val summary = YunSportParser.parseTermSummary(
            JSONObject(
                """
                {
                  "sumKm": 5.2,
                  "sumNumber": "3",
                  "morningNum": "1",
                  "isMorning": "Y",
                  "rank": [
                    {"year":"2026","month":"10","monthKm":5.2,"rankList":[
                      {"id":"1","recordEndTime":"2026-10-20 07:00:00","recordMileage":2.0,"recodePace":5.5,"recodeCadence":170,"isQualified":"1","raName":"校园健康跑"},
                      {"id":"2","recordEndTime":"2026-10-22 08:00:00","recordMileage":3.2,"isQualified":"0"}
                    ]}
                  ]
                }
                """.trimIndent(),
            ),
        )
        assertEquals(3, summary.sumNumber)
        assertEquals(5.2, summary.sumKm!!, 0.001)
        assertEquals(1, summary.morningNum)
        assertEquals(2, summary.records.size)
        assertEquals("1", summary.records.last().id)
        assertEquals(true, summary.records.last().qualified)
        assertEquals(false, summary.records.first().qualified)
    }

    @Test
    fun derivesPaceWhenListReturnsZeroAndDetailHasDuration() {
        val detail = YunSportParser.parseRecord(
            JSONObject(
                """{"id":"1","recordStartTime":"2026-12-03 15:53:00","recordEndTime":"2026-12-03 16:03:43","recordMileage":2.24,"recodePace":0,"duration":636}""",
            ),
        )
        assertNotNull(detail.pace)
        assertEquals(4.732, detail.pace!!, 0.01)
        assertEquals(636, detail.durationSeconds)

        val listOnly = YunSportParser.parseRecord(
            JSONObject("""{"id":"2","recordEndTime":"2026-12-03 16:03:43","recordMileage":2.0,"recodePace":0,"duration":0}"""),
        )
        assertNull(listOnly.pace)
    }

    @Test
    fun parsesRankNamesAndBoardEntries() {
        val names = YunSportParser.parseRankNames(
            JSONArray(
                """[{"rankName":"学校排行榜","value":"school"},{"rankName":"班级排行榜","value":"class"}]""",
            ),
        )
        assertEquals(2, names.size)
        assertEquals("school", names[0].key)
        assertEquals("学校排行榜", names[0].label)

        val board = YunSportParser.parseRankBoard(
            JSONObject("""{"rankList":[{"rank":1,"realName":"张三","className":"24计算机1班","sumKm":12.3}]}"""),
            "学校排行榜",
        )
        assertEquals(1, board.entries.size)
        assertEquals(1, board.entries[0].rank)
        assertEquals("张三", board.entries[0].name)
        assertEquals("12.3", board.entries[0].value)
    }

    @Test
    fun flattensUnknownSummaryAndScoreFields() {
        val rows = YunSportParser.flattenRows(
            JSONObject(
                """{"peScore":"88","list":[{"score":"90","name":"体育"}]}""",
            ),
        )
        assertTrue(rows.any { it.label == "体育成绩" && it.value == "88" })
        assertNotNull(rows.firstOrNull { it.value == "90" })
        assertTrue(rows.any { it.value == "体育" })
    }
}
