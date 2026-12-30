package com.paymentpage.msdk.ui.presentation.main.screens.aps

import com.paymentpage.msdk.core.domain.interactors.pay.aps.ApsPageResult
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive

internal fun parseApsPostMessage(json: String): ApsPageResult? {
    val message = try {
        val payload = Json.parseToJsonElement(json)
        // PP can send the object as a JSON-encoded string.
        val body = if (payload is JsonPrimitive && payload.isString) {
            Json.parseToJsonElement(payload.content)
        } else {
            payload
        }
        (body as? JsonObject)?.get("message") as? JsonPrimitive
    } catch (_: SerializationException) {
        return null
    }
    return when (message?.content) {
        "epframe.payment.success" -> ApsPageResult.SUCCESS
        "epframe.payment.fail" -> ApsPageResult.FAIL
        "epframe.payment.try_again" -> ApsPageResult.TRY_AGAIN
        else -> null
    }
}
