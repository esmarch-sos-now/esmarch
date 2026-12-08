package vn.esmarch.shared

import android.annotation.SuppressLint
import android.os.Handler
import android.os.Looper
import android.webkit.JavascriptInterface
import android.webkit.WebResourceRequest
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import org.jetbrains.compose.resources.ExperimentalResourceApi
import vn.esmarch.shared.resources.Res

/** Stage color of the 3D guides (--bg in the guide pages). */
private val GuideStage = Color(0xFFE6EBF0)

/** Receives the guide's messages on a WebView thread and hands them to the UI thread. */
private class GuideBridge(private val onMessage: (GuideMessage) -> Unit) {
    private val main = Handler(Looper.getMainLooper())

    @JavascriptInterface fun post(json: String) {
        val message = GuideMessage.parse(json) ?: return
        main.post { onMessage(message) }
    }
}

@OptIn(ExperimentalResourceApi::class)
@SuppressLint("SetJavaScriptEnabled", "JavascriptInterface")
@Composable actual fun GuideWebView(
    file: String,
    title: String,
    channel: GuidePageChannel,
    onStepShown: (Int) -> Unit,
    onNarration: (Boolean) -> Unit,
    modifier: Modifier,
) {
    val stepShown by rememberUpdatedState(onStepShown)
    val narration by rememberUpdatedState(onNarration)
    var webView by remember { mutableStateOf<WebView?>(null) }
    // file:///android_asset/composeResources/<package>/files/guides/: the folder of the bundled guide pages
    val base = remember { Res.getUri("files/guides/$file").substringBeforeLast('/') + "/" }
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    AndroidView(
        factory = { ctx ->
            WebView(ctx).apply {
                setBackgroundColor(GuideStage.toArgb())
                with(settings) {
                    // The guides are interactive three.js pages: JavaScript is required. Only bundled assets load:
                    // network loads are blocked and file/content access is off (android_asset stays readable).
                    javaScriptEnabled = true
                    mediaPlaybackRequiresUserGesture = false // step 1 is narrated as soon as the guide opens
                    blockNetworkLoads = true
                    allowFileAccess = false
                    allowContentAccess = false
                    denyFileUrlAccess()
                }
                // The guide never navigates; nothing may replace the page
                webViewClient = object : WebViewClient() {
                    override fun shouldOverrideUrlLoading(view: WebView, request: WebResourceRequest) = true
                }
                // Only our bundled host page and guide run in this WebView (no remote content), so exposing the
                // bridge to them is safe; it accepts two message types and parses them defensively.
                addJavascriptInterface(GuideBridge { message ->
                    when (message) {
                        is GuideMessage.StepShown -> stepShown(message.index)
                        is GuideMessage.Narration -> narration(message.active)
                    }
                }, "EsmarchGuide")
                loadDataWithBaseURL(base, guideHostPage(file, title, "(json) => EsmarchGuide.post(json)"), "text/html", "utf-8", null)
                webView = this
                channel.stepSender = { index -> evaluateJavascript("sendStep($index)", null) }
            }
        },
        modifier = modifier,
        onRelease = { view -> channel.stepSender = null; webView = null; view.stopLoading(); view.destroy() },
    )
    // Pause the page (narration, animation) while the app is in the background
    DisposableEffect(lifecycle, webView) {
        val view = webView ?: return@DisposableEffect onDispose {}
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_PAUSE) view.onPause()
            if (event == Lifecycle.Event.ON_RESUME) view.onResume()
        }
        lifecycle.addObserver(observer)
        onDispose { lifecycle.removeObserver(observer) }
    }
}

/** No cross-file access for scripts of file:// pages (already the default since API 30). */
@Suppress("DEPRECATION")
private fun android.webkit.WebSettings.denyFileUrlAccess() {
    allowFileAccessFromFileURLs = false
    allowUniversalAccessFromFileURLs = false
}
