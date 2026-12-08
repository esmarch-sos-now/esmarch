package vn.esmarch.shared

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject

/** Sends step changes to the guide page shown by [GuideWebView]; the platform web view installs [stepSender]. */
class GuidePageChannel {
    /** Runs `sendStep(index)` in the host page; null while no page is loaded. */
    var stepSender: ((Int) -> Unit)? = null

    /** Asks the guide to show step [index] (the page ignores an index past its last step). */
    fun sendStep(index: Int) { stepSender?.invoke(index) }
}

/** A message the guide posts to its parent page. */
sealed interface GuideMessage {
    /** `sosnow-guide-step-shown`: the guide now shows step [index]. */
    data class StepShown(val index: Int) : GuideMessage
    /** `sosnow-live-guide-narration`: the recorded narration started or stopped. */
    data class Narration(val active: Boolean) : GuideMessage

    companion object {
        /** Parses the JSON the host page forwards; null for unknown, malformed or invalid messages. */
        fun parse(json: String): GuideMessage? {
            val data = runCatching { Json.parseToJsonElement(json) as? JsonObject }.getOrNull() ?: return null
            return when (data.string("type")) {
                "sosnow-guide-step-shown" -> data.long("stepIndex")?.toInt()?.takeIf { it >= 0 }?.let(::StepShown)
                "sosnow-live-guide-narration" -> Narration(data.boolean("active") ?: false)
                else -> null
            }
        }
    }
}

/**
 * Host page that embeds the guide like the web does: a sandboxed iframe (scripts only) with `?voice=1`, so the guide
 * narrates every step with its recorded voice. The guide reports `sosnow-guide-step-shown` and
 * `sosnow-live-guide-narration` to its parent; the host forwards them as JSON with [postToApp] (a JavaScript function
 * expression taking the JSON string, e.g. `(json) => EsmarchGuide.post(json)` on Android or
 * `(json) => window.webkit.messageHandlers.esmarchGuide.postMessage(json)` on iOS), and `sendStep(index)` sends
 * `sosnow-live-guide-step` back, the message the guide already obeys. The page must be loaded with the guides folder
 * (`files/guides/` of the compose resources) as its base URL.
 */
fun guideHostPage(file: String, title: String, postToApp: String): String = """
<!doctype html><html lang="vi"><head><meta charset="utf-8">
<meta name="viewport" content="width=device-width, initial-scale=1">
<style>html,body{margin:0;height:100%;overflow:hidden;background:#e6ebf0}iframe{display:block;width:100%;height:100%;border:0;background:#e6ebf0}</style>
</head><body>
<iframe id="guide" src="$file?voice=1" title="$title" sandbox="allow-scripts" allow="autoplay; fullscreen"></iframe>
<script>
const frame = document.getElementById('guide');
const postToApp = $postToApp;
window.addEventListener('message', (event) => {
  if (event.source !== frame.contentWindow) return;
  const data = event.data || {};
  if (typeof data.type !== 'string') return;
  postToApp(JSON.stringify({ type: data.type, stepIndex: data.stepIndex, active: data.active }));
});
function sendStep(index) { frame.contentWindow.postMessage({ type: 'sosnow-live-guide-step', stepIndex: index }, '*'); }
</script></body></html>
""".trimIndent()
