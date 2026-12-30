package com.paymentpage.msdk.ui.presentation.main.screens.aps

import android.webkit.JavascriptInterface
import android.webkit.WebView
import com.paymentpage.msdk.core.domain.interactors.pay.aps.ApsPageResult
import java.net.URI

internal class ApsBridge(
    private val view: WebView,
    paymentUrl: String,
    private val onResult: (ApsPageResult) -> Unit
) {
    private val origin = paymentOrigin(paymentUrl)
    var completed = false
        private set

    fun accepts(url: String?): Boolean = origin != null && origin == paymentOrigin(url)

    @JavascriptInterface
    fun postMessage(json: String?) {
        val result = json?.let(::parseApsPostMessage) ?: return
        view.post {
            if (completed || !view.isAttachedToWindow || !accepts(view.url)) return@post
            completed = true
            onResult(result)
        }
    }
}

private fun paymentOrigin(url: String?): Pair<String, Int>? {
    val uri = try {
        URI(url ?: return null)
    } catch (_: java.net.URISyntaxException) {
        return null
    }
    if (!uri.scheme.equals("https", ignoreCase = true)) return null
    val host = uri.host ?: return null
    return host.lowercase() to if (uri.port == -1) 443 else uri.port
}

internal const val FORWARD_APS_MESSAGES = """
    (function() {
        if (window.__msdkApsListener) return;
        window.__msdkApsListener = true;
        window.addEventListener('message', function(event) {
            if (event.origin !== window.location.origin || !event.data) return;
            var msg = typeof event.data === 'string' ? event.data : JSON.stringify(event.data);
            window.EcpMobileSDK.postMessage(msg);
        });
    })();
"""
