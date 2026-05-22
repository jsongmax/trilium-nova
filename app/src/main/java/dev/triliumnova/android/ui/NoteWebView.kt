package dev.triliumnova.android.ui

import android.annotation.SuppressLint
import android.content.Intent
import android.net.Uri
import android.view.ViewGroup
import android.webkit.WebResourceRequest
import android.webkit.WebResourceResponse
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.net.toUri
import dev.triliumnova.android.data.model.AttachmentResource
import dev.triliumnova.android.data.model.TriliumSession
import java.io.ByteArrayInputStream
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout

@SuppressLint("SetJavaScriptEnabled")
@Composable
fun NoteWebView(
    html: String,
    session: TriliumSession,
    editable: Boolean,
    loadAttachment: suspend (String) -> AttachmentResource,
    modifier: Modifier = Modifier,
    onWebViewReady: (WebView) -> Unit = {},
) {
    val serverUri = remember(session.serverUrl) { "${session.serverUrl.trimEnd('/')}/".toUri() }
    val webViewClient = remember(session.serverUrl, session.token) {
        object : WebViewClient() {
            override fun shouldInterceptRequest(view: WebView?, request: WebResourceRequest?): WebResourceResponse? {
                val attachmentId = request?.url?.attachmentIdFor(serverUri) ?: return null
                return runCatching {
                    val resource = runBlocking {
                        withTimeout(ATTACHMENT_LOAD_TIMEOUT_MS) {
                            loadAttachment(attachmentId)
                        }
                    }
                    WebResourceResponse(
                        resource.mime,
                        null,
                        ByteArrayInputStream(resource.bytes),
                    )
                }.getOrNull()
            }

            override fun shouldOverrideUrlLoading(view: WebView?, request: WebResourceRequest?): Boolean {
                val uri = request?.url ?: return true
                if (request.isForMainFrame && uri.isHttpLike()) {
                    runCatching {
                        view?.context?.startActivity(Intent(Intent.ACTION_VIEW, uri))
                    }
                }
                return request.isForMainFrame
            }
        }
    }

    AndroidView(
        modifier = modifier,
        factory = { context ->
            WebView(context).apply {
                layoutParams = ViewGroup.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.MATCH_PARENT,
                )
                settings.javaScriptEnabled = false
                settings.domStorageEnabled = false
                settings.allowFileAccess = false
                settings.allowContentAccess = false
                settings.cacheMode = WebSettings.LOAD_NO_CACHE
                settings.mixedContentMode = WebSettings.MIXED_CONTENT_NEVER_ALLOW
                settings.safeBrowsingEnabled = true
                settings.loadWithOverviewMode = true
                settings.useWideViewPort = true
                setBackgroundColor(android.graphics.Color.TRANSPARENT)
                this.webViewClient = webViewClient
                onWebViewReady(this)
            }
        },
        update = { webView ->
            webView.webViewClient = webViewClient
            webView.settings.javaScriptEnabled = editable
            webView.settings.domStorageEnabled = editable
            val fullHtml = if (editable) buildEditableHtml(html, session) else buildReadableHtml(html, session)
            webView.loadDataWithBaseURL(
                session.serverUrl.trimEnd('/') + "/",
                fullHtml,
                "text/html",
                "UTF-8",
                null,
            )
            onWebViewReady(webView)
        },
    )
}

private const val ATTACHMENT_LOAD_TIMEOUT_MS = 10_000L
private val ATTACHMENT_ID_PATTERN = Regex("""[A-Za-z0-9_-]+""")

private fun Uri.attachmentIdFor(serverUri: Uri): String? {
    if (!hasSameOriginAs(serverUri)) return null
    val segments = pathSegments
    val etapiIndex = segments.indexOf("etapi").takeIf { it >= 0 } ?: return null
    if (segments.getOrNull(etapiIndex + 1) != "attachments") return null
    val attachmentId = segments.getOrNull(etapiIndex + 2) ?: return null
    if (segments.getOrNull(etapiIndex + 3) != "content") return null
    return attachmentId.takeIf { ATTACHMENT_ID_PATTERN.matches(it) }
}

private fun Uri.hasSameOriginAs(other: Uri): Boolean =
    scheme.equals(other.scheme, ignoreCase = true) &&
        host.equals(other.host, ignoreCase = true) &&
        effectivePort() == other.effectivePort()

private fun Uri.effectivePort(): Int =
    when {
        port != -1 -> port
        scheme.equals("https", ignoreCase = true) -> 443
        scheme.equals("http", ignoreCase = true) -> 80
        else -> -1
    }

private fun Uri.isHttpLike(): Boolean =
    scheme.equals("http", ignoreCase = true) || scheme.equals("https", ignoreCase = true)
