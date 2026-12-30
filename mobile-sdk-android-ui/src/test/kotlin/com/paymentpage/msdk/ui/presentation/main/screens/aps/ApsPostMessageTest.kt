package com.paymentpage.msdk.ui.presentation.main.screens.aps

import com.paymentpage.msdk.core.domain.interactors.pay.aps.ApsPageResult
import kotlinx.serialization.json.JsonPrimitive
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ApsPostMessageTest {
    @Test
    fun `accepts payment events as objects or quoted JSON strings`() {
        val events = mapOf(
            "epframe.payment.success" to ApsPageResult.SUCCESS,
            "epframe.payment.fail" to ApsPageResult.FAIL,
            "epframe.payment.try_again" to ApsPageResult.TRY_AGAIN,
        )
        for ((message, expected) in events) {
            val json = """{"message":"$message","data":{"payment":{"status":"processing"}}}"""
            assertEquals(expected, parseApsPostMessage(json))
            assertEquals(expected, parseApsPostMessage(JsonPrimitive(json).toString()))
        }
    }

    @Test
    fun `ignores invalid and unrelated messages`() {
        for (input in listOf("", "{", "null", "[]", "{}", """{"message":"other"}""", """{"message":{}}""")) {
            assertNull(parseApsPostMessage(input))
        }
    }
}
