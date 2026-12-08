@file:OptIn(ExperimentalForeignApi::class, BetaInteropApi::class)

package vn.esmarch.shared

import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.backhandler.BackHandler
import io.ktor.client.engine.HttpClientEngineConfig
import io.ktor.client.engine.HttpClientEngineFactory
import io.ktor.client.engine.darwin.Darwin
import kotlinx.cinterop.BetaInteropApi
import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.cinterop.convert
import platform.Foundation.NSCalendar
import platform.Foundation.NSCalendarUnitDay
import platform.Foundation.NSCalendarUnitHour
import platform.Foundation.NSCalendarUnitMonth
import platform.Foundation.NSCalendarUnitYear
import platform.Foundation.NSDate
import platform.UIKit.UIApplication
import platform.UIKit.UIUserInterfaceStyle
import platform.posix.CLOCK_MONOTONIC
import platform.posix.clock_gettime_nsec_np

// iOS actuals of the expect declarations in commonMain/Platform.kt.

/**
 * CLOCK_MONOTONIC on Darwin keeps counting while the device sleeps (unlike CLOCK_UPTIME_RAW and
 * NSProcessInfo.systemUptime), like Android's elapsedRealtimeNanos.
 */
actual fun elapsedRealtimeNanos(): Long = clock_gettime_nsec_np(CLOCK_MONOTONIC.convert()).toLong()

actual fun localToday(): CalendarDate {
    val parts = NSCalendar.currentCalendar.components(NSCalendarUnitYear or NSCalendarUnitMonth or NSCalendarUnitDay, fromDate = NSDate())
    return CalendarDate(parts.year.toInt(), parts.month.toInt(), parts.day.toInt())
}

actual fun localHourOfDay(): Int = NSCalendar.currentCalendar.component(NSCalendarUnitHour, fromDate = NSDate()).toInt()

actual fun httpEngineFactory(): HttpClientEngineFactory<HttpClientEngineConfig> = Darwin

/** Nested [KeepScreenOn] callers: the idle timer comes back only when the last one leaves. */
private var keepScreenOnCount = 0

@Composable actual fun KeepScreenOn() {
    DisposableEffect(Unit) {
        keepScreenOnCount++
        UIApplication.sharedApplication.idleTimerDisabled = true
        onDispose {
            keepScreenOnCount--
            if (keepScreenOnCount <= 0) { keepScreenOnCount = 0; UIApplication.sharedApplication.idleTimerDisabled = false }
        }
    }
}

/** Nested [LightSystemBarIcons] callers. */
private var lightBarCount = 0

/**
 * The app is light-only (Info.plist UIUserInterfaceStyle = Light), so the status bar shows dark content. While a dark
 * page is composed the windows switch to the dark interface style, which makes the default status bar style light;
 * this works under the SwiftUI host, which ignores preferredStatusBarStyle of embedded controllers. The Compose
 * theme does not follow the system appearance, so only system chrome (status bar, keyboard, sheets) changes.
 */
@Composable actual fun LightSystemBarIcons() {
    DisposableEffect(Unit) {
        lightBarCount++
        applySystemBarStyle()
        onDispose {
            lightBarCount = (lightBarCount - 1).coerceAtLeast(0)
            applySystemBarStyle()
        }
    }
}

private fun applySystemBarStyle() {
    val style = if (lightBarCount > 0) UIUserInterfaceStyle.UIUserInterfaceStyleDark else UIUserInterfaceStyle.UIUserInterfaceStyleUnspecified
    appWindows().forEach { window ->
        window.overrideUserInterfaceStyle = style
        window.rootViewController?.setNeedsStatusBarAppearanceUpdate()
    }
}

@OptIn(ExperimentalComposeUiApi::class)
@Composable actual fun PlatformBackHandler(enabled: Boolean, onBack: () -> Unit) = BackHandler(enabled, onBack)
