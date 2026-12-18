package com.hezhi.assistant.life.pangguai

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PangguaiFlowTest {
    @Test
    fun sessionFinishedOnlyAcceptsServerStatusFive() {
        assertTrue(PangguaiRepository.isSessionFinished(PangguaiSync(status = 5, identify = "order")))
        assertFalse(PangguaiRepository.isSessionFinished(PangguaiSync(status = 1, identify = "order")))
        assertFalse(PangguaiRepository.isSessionFinished(null))
    }

    @Test
    fun remoteEndAndPaidOrderRules() {
        assertFalse(PangguaiRepository.shouldRequestRemoteEnd(false))
        assertTrue(PangguaiRepository.shouldRequestRemoteEnd(true))
        assertTrue(PangguaiRepository.shouldRequestRemoteEnd(null))
        assertFalse(PangguaiRepository.isOrderPaid("0"))
        assertTrue(PangguaiRepository.isOrderPaid("2"))
        assertTrue(PangguaiRepository.isOrderPaid("3"))
    }
}

class QiekjOfficialRechargeTest {
    @org.junit.Test
    fun buildsOfficialRechargeAndHomeDeepLinks() {
        val link = QiekjOfficialRecharge.deepLink("shop-123")
        org.junit.Assert.assertTrue(link.startsWith("alipays://platformapi/startapp?appId=2018072460764274&page="))
        org.junit.Assert.assertTrue(link.contains("shopId%3Dshop-123"))
        val home = QiekjOfficialRecharge.deepLink("")
        org.junit.Assert.assertFalse(home.contains("&page="))
    }
}
