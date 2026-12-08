package vn.esmarch.shared

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.backhandler.BackHandler
import androidx.compose.ui.graphics.Color
import io.ktor.client.engine.HttpClientEngineConfig
import io.ktor.client.engine.HttpClientEngineFactory
import io.ktor.client.engine.darwin.Darwin
import platform.Foundation.NSCalendar
import platform.Foundation.NSCalendarUnitDay
import platform.Foundation.NSCalendarUnitHour
import platform.Foundation.NSCalendarUnitMonth
import platform.Foundation.NSCalendarUnitYear
import platform.Foundation.NSDate
import platform.Foundation.NSProcessInfo
import platform.UIKit.UIApplication

// iOS actuals of the expect declarations in commonMain/Platform.kt.

// TODO(iOS): systemUptime stops while the device sleeps; a GeoFix age needs a clock that keeps counting
// (e.g. clock_gettime_nsec_np(CLOCK_MONOTONIC)) and CLLocation timestamps converted onto it.
actual fun elapsedRealtimeNanos(): Long = (NSProcessInfo.processInfo.systemUptime * 1_000_000_000.0).toLong()

actual fun localToday(): CalendarDate {
    val parts = NSCalendar.currentCalendar.components(NSCalendarUnitYear or NSCalendarUnitMonth or NSCalendarUnitDay, fromDate = NSDate())
    return CalendarDate(parts.year.toInt(), parts.month.toInt(), parts.day.toInt())
}

actual fun localHourOfDay(): Int = NSCalendar.currentCalendar.component(NSCalendarUnitHour, fromDate = NSDate()).toInt()

actual fun httpEngineFactory(): HttpClientEngineFactory<HttpClientEngineConfig> = Darwin

@Composable actual fun KeepScreenOn() {
    DisposableEffect(Unit) {
        UIApplication.sharedApplication.idleTimerDisabled = true
        onDispose { UIApplication.sharedApplication.idleTimerDisabled = false }
    }
}

// TODO(iOS): light status bar content on the dark onboarding (preferredStatusBarStyle of the hosting controller).
@Composable actual fun LightSystemBarIcons() = Unit

@OptIn(ExperimentalComposeUiApi::class)
@Composable actual fun PlatformBackHandler(enabled: Boolean, onBack: () -> Unit) = BackHandler(enabled, onBack)

// TODO(iOS): WKWebView in a UIKitView: load guideHostPage(file, title,
// "(json) => window.webkit.messageHandlers.esmarchGuide.postMessage(json)") with the guides folder as base URL
// (Res.getUri("files/guides/$file") minus the file name, read access to that folder), forward WKScriptMessage bodies
// through GuideMessage.parse to onStepShown/onNarration, set channel.stepSender to evaluateJavaScript("sendStep(i)"),
// allow inline media playback without a user gesture, block navigation and network loads.
@Composable actual fun GuideWebView(
    file: String,
    title: String,
    channel: GuidePageChannel,
    onStepShown: (Int) -> Unit,
    onNarration: (Boolean) -> Unit,
    modifier: Modifier,
) {
    Box(modifier.background(Color(0xFFE6EBF0)))
}
