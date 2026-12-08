package vn.esmarch.shared

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import io.ktor.client.HttpClient
import io.ktor.client.engine.HttpClientEngineConfig
import io.ktor.client.engine.HttpClientEngineFactory
import io.ktor.client.plugins.HttpTimeout
import kotlin.time.Clock
import kotlin.time.ExperimentalTime

// Small platform hooks implemented with expect/actual (androidMain, iosMain). Services that need an Android
// Context or an activity live on AppPlatform instead.

/** Monotonic time in nanoseconds that keeps counting in deep sleep (Android SystemClock.elapsedRealtimeNanos). */
expect fun elapsedRealtimeNanos(): Long

/** Today's date in the device time zone. */
expect fun localToday(): CalendarDate

/** The hour of day (0–23) in the device time zone. */
expect fun localHourOfDay(): Int

/** Wall-clock time in milliseconds since the epoch (System.currentTimeMillis). */
@OptIn(ExperimentalTime::class)
fun currentTimeMillis(): Long = Clock.System.now().toEpochMilliseconds()

/** Monotonic milliseconds for measuring short intervals (Android SystemClock.elapsedRealtime). */
fun elapsedRealtimeMillis(): Long = elapsedRealtimeNanos() / 1_000_000

/** Ktor engine of the platform (Android: the HttpURLConnection engine, iOS: Darwin). */
expect fun httpEngineFactory(): HttpClientEngineFactory<HttpClientEngineConfig>

/** The app's HTTP client: redirects are not followed, timeouts are set per request, status codes are checked by callers. */
val httpClient: HttpClient by lazy {
    HttpClient(httpEngineFactory()) {
        followRedirects = false
        expectSuccess = false
        install(HttpTimeout)
    }
}

/** Keeps the display on while it is in the composition (first aid keeps the hands busy). */
@Composable expect fun KeepScreenOn()

/** Light (white) status and navigation bar icons while in the composition, for dark full-screen pages. */
@Composable expect fun LightSystemBarIcons()

/** System back (Android back button/gesture, iOS edge swipe) while [enabled]. */
@Composable expect fun PlatformBackHandler(enabled: Boolean, onBack: () -> Unit)

/**
 * The bundled interactive 3D guide `files/guides/<file>` (compose resources) embedded like the web does: the host page
 * of [guideHostPage] with a sandboxed iframe. Messages of the guide go to [onStepShown] and [onNarration];
 * [channel] sends step changes back. Network loads are blocked; the page is paused while the app is in the background.
 */
@Composable expect fun GuideWebView(
    file: String,
    title: String,
    channel: GuidePageChannel,
    onStepShown: (Int) -> Unit,
    onNarration: (Boolean) -> Unit,
    modifier: Modifier,
)
