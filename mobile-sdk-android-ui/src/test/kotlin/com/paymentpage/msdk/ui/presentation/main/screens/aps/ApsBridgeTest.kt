package com.paymentpage.msdk.ui.presentation.main.screens.aps

import android.webkit.WebView
import com.paymentpage.msdk.core.domain.interactors.pay.aps.ApsPageResult
import io.mockk.every
import io.mockk.mockk
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ApsBridgeTest {
    private val url = "https://pp.example.com/pay"
    private val view = mockk<WebView>()
    private val results = mutableListOf<ApsPageResult>()
    private val bridge = ApsBridge(view, url) { results.add(it) }
    private val message = """{"message":"epframe.payment.success"}"""

    @Test
    fun `only first valid notification completes the page`() {
        val tasks = mutableListOf<Runnable>()
        every { view.post(capture(tasks)) } returns true
        every { view.isAttachedToWindow } returns true
        every { view.url } returns "https://pp.example.com:443/result"

        bridge.postMessage(null)
        bridge.postMessage("{}")
        bridge.postMessage(message)
        bridge.postMessage(message)
        tasks.forEach { it.run() }

        assertEquals(listOf(ApsPageResult.SUCCESS), results)
        assertTrue(bridge.completed)
    }

    @Test
    fun `ignores queued messages after redirect or removal`() {
        val tasks = mutableListOf<Runnable>()
        every { view.post(capture(tasks)) } returns true
        every { view.isAttachedToWindow } returnsMany listOf(true, false)
        every { view.url } returns "https://pp.example.com.other.test/pay"

        bridge.postMessage(message)
        bridge.postMessage(message)
        tasks.forEach { it.run() }

        assertTrue(results.isEmpty())
        assertFalse(bridge.completed)
        assertFalse(bridge.accepts("http://pp.example.com/pay"))
        assertFalse(bridge.accepts("https://pp.example.com:444/pay"))
        assertFalse(bridge.accepts(null))
    }
}
