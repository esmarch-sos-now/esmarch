@file:OptIn(ExperimentalForeignApi::class, ExperimentalResourceApi::class, BetaInteropApi::class)

package vn.esmarch.shared

import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.viewinterop.UIKitView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import kotlinx.cinterop.BetaInteropApi
import kotlinx.cinterop.ExperimentalForeignApi
import org.jetbrains.compose.resources.ExperimentalResourceApi
import platform.CoreGraphics.CGRectMake
import platform.Foundation.NSURL
import platform.Foundation.URLByDeletingLastPathComponent
import platform.Foundation.URLByResolvingSymlinksInPath
import platform.UIKit.UIColor
import platform.WebKit.WKAudiovisualMediaTypeNone
import platform.WebKit.WKContentRuleList
import platform.WebKit.WKContentRuleListStore
import platform.WebKit.WKNavigationAction
import platform.WebKit.WKNavigationActionPolicy
import platform.WebKit.WKNavigationDelegateProtocol
import platform.WebKit.WKScriptMessage
import platform.WebKit.WKScriptMessageHandlerProtocol
import platform.WebKit.WKUserContentController
import platform.WebKit.WKWebView
import platform.WebKit.WKWebViewConfiguration
import platform.darwin.NSObject
import vn.esmarch.shared.resources.Res

/** Name of the script message handler: `window.webkit.messageHandlers.esmarchGuide.postMessage(json)`. */
private const val HANDLER = "esmarchGuide"

/** Stage color of the 3D guides (--bg in the guide pages). */
private val stageColor: UIColor get() = UIColor(red = 0xE6 / 255.0, green = 0xEB / 255.0, blue = 0xF0 / 255.0, alpha = 1.0)

/**
 * Content blocker for every network load (the guides are self-contained; only their optional web font is remote),
 * like `blockNetworkLoads` on Android. The url-filter regex has no alternation, hence one rule per scheme family.
 */
private const val BLOCK_NETWORK_RULES =
    """[{"trigger":{"url-filter":"^https?://"},"action":{"type":"block"}},{"trigger":{"url-filter":"^wss?://"},"action":{"type":"block"}}]"""

/** Compiled once per process; null until compiled or when WebKit refused the rules. */
private var networkBlocker: WKContentRuleList? = null

/** Receives the guide's messages (main thread) and hands the valid ones on. */
private class GuideScriptHandler(private val onMessage: (GuideMessage) -> Unit) : NSObject(), WKScriptMessageHandlerProtocol {
    override fun userContentController(userContentController: WKUserContentController, didReceiveScriptMessage: WKScriptMessage) {
        val json = didReceiveScriptMessage.body as? String ?: return
        GuideMessage.parse(json)?.let(onMessage)
    }
}

/** Lets only the host page and the bundled guide pages load; the guide never navigates elsewhere. */
private class GuideNavigationDelegate(private val folderPaths: List<String>) : NSObject(), WKNavigationDelegateProtocol {
    override fun webView(
        webView: WKWebView,
        decidePolicyForNavigationAction: WKNavigationAction,
        decisionHandler: (WKNavigationActionPolicy) -> Unit,
    ) {
        val url = decidePolicyForNavigationAction.request.URL
        val scheme = url?.scheme?.lowercase()
        val path = url?.path.orEmpty()
        val allowed = decidePolicyForNavigationAction.targetFrame != null && when (scheme) {
            "about" -> true // about:blank / about:srcdoc of the frames
            "file" -> folderPaths.any { folder -> path == folder.trimEnd('/') || path.startsWith(folder) }
            else -> false
        }
        decisionHandler(if (allowed) WKNavigationActionPolicy.WKNavigationActionPolicyAllow else WKNavigationActionPolicy.WKNavigationActionPolicyCancel)
    }

    /** iOS may kill the web content process under memory pressure: reload instead of leaving a blank stage. */
    override fun webViewWebContentProcessDidTerminate(webView: WKWebView) {
        webView.reload()
    }
}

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
    // file:///…/compose-resources/composeResources/<package>/files/guides/<file> inside the app bundle
    val folder = remember(file) { NSURL.URLWithString(Res.getUri("files/guides/$file"))?.URLByDeletingLastPathComponent }
    val handler = remember {
        GuideScriptHandler { message ->
            when (message) {
                is GuideMessage.StepShown -> stepShown(message.index)
                is GuideMessage.Narration -> narration(message.active)
            }
        }
    }
    val navigation = remember(folder) {
        val paths = listOfNotNull(folder?.path, folder?.URLByResolvingSymlinksInPath?.path)
            .map { it.trimEnd('/') + "/" }.distinct()
        GuideNavigationDelegate(paths)
    }
    var webView by remember { mutableStateOf<WKWebView?>(null) }
    val lifecycle = LocalLifecycleOwner.current.lifecycle

    UIKitView(
        factory = {
            val configuration = WKWebViewConfiguration()
            configuration.allowsInlineMediaPlayback = true
            // Step 1 is narrated as soon as the guide opens
            configuration.mediaTypesRequiringUserActionForPlayback = WKAudiovisualMediaTypeNone
            configuration.userContentController.addScriptMessageHandler(handler, name = HANDLER)
            val view = WKWebView(frame = CGRectMake(0.0, 0.0, 0.0, 0.0), configuration = configuration)
            view.navigationDelegate = navigation
            view.opaque = false
            view.backgroundColor = stageColor
            view.scrollView.backgroundColor = stageColor
            view.scrollView.scrollEnabled = false
            view.scrollView.bounces = false
            val page = guideHostPage(file, title, "(json) => window.webkit.messageHandlers.$HANDLER.postMessage(json)")
            webView = view
            channel.stepSender = { index -> view.evaluateJavaScript("sendStep($index)", completionHandler = null) }
            // The host page needs the guides folder as base URL: loadHTMLString grants read access to a file base
            // URL. The load waits for the content blocker, unless the view was released meanwhile.
            withNetworkBlocker(view.configuration.userContentController) {
                if (webView === view) view.loadHTMLString(page, baseURL = folder)
            }
            view
        },
        modifier = modifier,
        onRelease = { view ->
            if (webView === view) webView = null
            channel.stepSender = null
            view.stopLoading()
            view.navigationDelegate = null
            // The content controller retains its handlers: remove ours so nothing outlives the screen
            view.configuration.userContentController.removeScriptMessageHandlerForName(HANDLER)
            view.configuration.userContentController.removeAllContentRuleLists()
        },
    )

    // Pause the narration and animation while the app is in the background
    DisposableEffect(lifecycle, webView) {
        val view = webView ?: return@DisposableEffect onDispose {}
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_PAUSE) view.setAllMediaPlaybackSuspended(true, completionHandler = null)
            if (event == Lifecycle.Event.ON_RESUME) view.setAllMediaPlaybackSuspended(false, completionHandler = null)
        }
        lifecycle.addObserver(observer)
        onDispose { lifecycle.removeObserver(observer) }
    }
}

/** Adds the network content blocker to [controller] (compiling it on first use), then runs [then]. */
private fun withNetworkBlocker(controller: WKUserContentController, then: () -> Unit) {
    networkBlocker?.let { controller.addContentRuleList(it); then(); return }
    val store = WKContentRuleListStore.defaultStore()
    if (store == null) { then(); return }
    store.compileContentRuleListForIdentifier("esmarch-guide-offline", encodedContentRuleList = BLOCK_NETWORK_RULES) { list, _ ->
        // Called on the main thread; without a blocker the guide still works (its web font simply loads)
        if (list != null) { networkBlocker = list; controller.addContentRuleList(list) }
        then()
    }
}
