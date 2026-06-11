package com.pip.workout.platform

import android.annotation.SuppressLint
import android.webkit.WebResourceError
import android.webkit.WebResourceRequest
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.viewinterop.AndroidView
import com.pip.workout.domain.YouTubeLink

@SuppressLint("SetJavaScriptEnabled")
@Composable
actual fun VideoEmbed(
    videoId: String,
    modifier: Modifier,
    onError: () -> Unit,
) {
    val currentOnError by rememberUpdatedState(onError)

    AndroidView(
        modifier = modifier,
        factory = { context ->
            WebView(context).apply {
                settings.javaScriptEnabled = true
                settings.mediaPlaybackRequiresUserGesture = true
                webViewClient = object : WebViewClient() {
                    override fun onReceivedError(
                        view: WebView?,
                        request: WebResourceRequest?,
                        error: WebResourceError?,
                    ) {
                        if (request?.isForMainFrame == true) currentOnError()
                    }
                }
            }
        },
        update = { webView ->
            val url = YouTubeLink.embedUrl(videoId)
            if (webView.url != url) webView.loadUrl(url)
        },
    )
}
