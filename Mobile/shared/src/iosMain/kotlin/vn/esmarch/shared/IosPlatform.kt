@file:OptIn(ExperimentalForeignApi::class, BetaInteropApi::class)

package vn.esmarch.shared

import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.graphics.ImageBitmap
import kotlinx.cinterop.BetaInteropApi
import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.asSharedFlow
import platform.CoreGraphics.CGRectGetMidX
import platform.CoreGraphics.CGRectGetMidY
import platform.CoreGraphics.CGRectMake
import platform.Foundation.NSBundle
import platform.Foundation.NSURL
import platform.Foundation.NSUserDefaults
import platform.UIKit.UIAccessibilityIsReduceMotionEnabled
import platform.UIKit.UIActivityViewController
import platform.UIKit.UIApplication
import platform.UIKit.UIApplicationOpenSettingsURLString
import platform.UIKit.popoverPresentationController

/**
 * iOS implementation of [AppPlatform]. Create one per app (see [MainViewController]); it keeps the location manager,
 * the permission state and the photo picker delegates alive for the lifetime of the app.
 */
class IosPlatform : AppPlatform {
    override val isIos = true
    /** Info.plist key `EsmarchBackendUrl` (build setting ESMARCH_BACKEND_URL); "" when unset or not a valid https URL. */
    override val defaultBackendUrl: String = run {
        val raw = (NSBundle.mainBundle.objectForInfoDictionaryKey("EsmarchBackendUrl") as? String)?.trim().orEmpty()
        if (Endpoint.valid(raw)) raw else ""
    }
    override val prefs: KeyValueStore = UserDefaultsStore("esmarch")
    override val supportPrefs: KeyValueStore = UserDefaultsStore("esmarch_support")
    /** No Wear OS on iPhone: the watch screen and the watch SOS dialog are hidden. */
    override val watch: WatchLink? = null

    private val location = LocationService()
    private val permissions = PermissionService(location)

    // ---- Other apps ----

    override fun dial(number: String): Boolean {
        val digits = number.filter { it.isDigit() || it == '+' || it == '*' || it == '#' }
        if (digits.isEmpty()) return false
        // Without a phone (iPad, simulator) canOpenURL is false and the caller shows its own notice
        return openExternal("tel:" + percentEncode(digits), check = true)
    }

    override fun openMapsDirections(latitude: Double, longitude: Double, label: String): Boolean {
        val destination = formatDecimal(latitude, 6) + "," + formatDecimal(longitude, 6)
        // Google Maps when installed (the usual app in Vietnam, like Android), else Apple Maps, else the web
        return openExternal("comgooglemaps://?daddr=$destination&directionsmode=driving", check = true) ||
            openExternal("maps://?daddr=$destination&dirflg=d", check = true) ||
            openExternal("https://www.google.com/maps/dir/?api=1&destination=$destination&travelmode=driving", check = false)
    }

    override fun openUrl(url: String): Boolean {
        val web = url.startsWith("https://", ignoreCase = true) || url.startsWith("http://", ignoreCase = true)
        return openExternal(url, check = !web)
    }

    override fun share(text: String): Boolean {
        val presenter = topViewController() ?: return false
        val controller = UIActivityViewController(activityItems = listOf(text), applicationActivities = null)
        // iPad shows the sheet as a popover, which needs an anchor (no arrow, centred on the screen)
        controller.popoverPresentationController?.let { popover ->
            val host = presenter.view
            popover.sourceView = host
            val bounds = host.bounds
            popover.sourceRect = CGRectMake(CGRectGetMidX(bounds), CGRectGetMidY(bounds), 0.0, 0.0)
            popover.permittedArrowDirections = 0uL
        }
        presenter.presentViewController(controller, animated = true, completion = null)
        return true
    }

    /** iOS has no public link to the voice settings: opens the app's page in Settings (the copy names the path). */
    override fun openTtsSettings(): Boolean = openExternal(UIApplicationOpenSettingsURLString, check = false)

    // ---- Permissions ----

    override fun hasPermission(permission: AppPermission): Boolean = permissions.granted(permission)

    /** Notifications are only used for watch SOS requests, and iOS has no watch app. */
    override val notificationPermissionNeeded: Boolean = false

    @Composable override fun rememberPermissionRequest(permission: AppPermission, onResult: (Boolean) -> Unit): () -> Unit {
        val callback = rememberUpdatedState(onResult)
        return remember(permission) { { permissions.request(permission) { granted -> callback.value(granted) } } }
    }

    // ---- Location ----

    override suspend fun currentLocation(): GeoFix? = location.current()

    // ---- Speech ----

    @Composable override fun rememberSpeechInput(prompt: String, onResult: (SpeechInputResult) -> Unit): () -> Boolean {
        val callback = rememberUpdatedState(onResult)
        val input = remember { OneShotSpeechInput(permissions) }
        DisposableEffect(input) { onDispose { input.cancel() } }
        return remember(input) { { input.start { result -> callback.value(result) } } }
    }

    override val commandRecognitionAvailable: Boolean get() = SpeechCapture.recognitionAvailable()

    override fun startCommandListening(onPhrase: (List<String>) -> Boolean, onDenied: () -> Unit): Stoppable {
        val listener = VoiceCommandListener(permissions, onPhrase, onDenied)
        listener.start()
        return Stoppable(listener::stop)
    }

    override fun createSpeaker(): Speaker = IosSpeaker()

    // ---- CPR ----

    override fun createMetronome(): Metronome = ClockMetronome(IosBeatFeedback())

    // ---- Photos ----

    @Composable override fun rememberPhotoPicker(maxItems: Int, onPicked: (List<String>) -> Unit): () -> Unit {
        val callback = rememberUpdatedState(onPicked)
        val launcher = remember(maxItems) { PhotoPickerLauncher(maxItems) { picked -> callback.value(picked) } }
        DisposableEffect(launcher) { onDispose { launcher.dispose() } }
        return remember(launcher) { { launcher.launch() } }
    }

    override suspend fun loadPhotoThumbnail(photo: String, minSide: Int): ImageBitmap? = PhotoFiles.thumbnail(photo, minSide)

    override suspend fun compressPhoto(photo: String, maxSide: Int): ByteArray? = PhotoFiles.jpeg(photo, maxSide)

    // ---- Display ----

    override val animationsDisabled: Boolean get() = UIAccessibilityIsReduceMotionEnabled()
}

/**
 * Opens [url] in another app. With [check], schemes that no installed app handles (or that are not declared in
 * LSApplicationQueriesSchemes) return false so the caller can fall back.
 */
internal fun openExternal(url: String, check: Boolean): Boolean {
    val target = NSURL.URLWithString(url) ?: return false
    val app = UIApplication.sharedApplication
    if (check && !app.canOpenURL(target)) return false
    app.openURL(target, options = emptyMap<Any?, Any>(), completionHandler = null)
    return true
}

/** Percent-encodes everything except RFC 3986 unreserved characters and '+' (UTF-8). */
internal fun percentEncode(text: String): String = buildString {
    for (byte in text.encodeToByteArray()) {
        val c = byte.toInt() and 0xFF
        val ch = c.toChar()
        if (ch in 'A'..'Z' || ch in 'a'..'z' || ch in '0'..'9' || ch == '-' || ch == '.' || ch == '_' || ch == '~' || ch == '+') {
            append(ch)
        } else {
            append('%'); append(HEX[c shr 4]); append(HEX[c and 0x0F])
        }
    }
}

private const val HEX = "0123456789ABCDEF"

/** [KeyValueStore] in NSUserDefaults, keys prefixed with "<file>." so the two stores stay apart. */
internal class UserDefaultsStore(private val file: String) : KeyValueStore {
    private val defaults = NSUserDefaults.standardUserDefaults
    private val events = MutableSharedFlow<String>(extraBufferCapacity = 64)
    private fun full(name: String) = "$file.$name"
    private fun has(name: String) = defaults.objectForKey(full(name)) != null
    private fun changed(name: String) { events.tryEmit(name) }

    override fun getString(key: String, default: String?): String? = defaults.stringForKey(full(key)) ?: default
    override fun putString(key: String, value: String) { defaults.setObject(value, forKey = full(key)); changed(key) }
    override fun getInt(key: String, default: Int): Int = if (has(key)) defaults.integerForKey(full(key)).toInt() else default
    override fun putInt(key: String, value: Int) { defaults.setInteger(value.toLong(), forKey = full(key)); changed(key) }
    override fun getLong(key: String, default: Long): Long = if (has(key)) defaults.integerForKey(full(key)) else default
    override fun putLong(key: String, value: Long) { defaults.setInteger(value, forKey = full(key)); changed(key) }
    override fun getBoolean(key: String, default: Boolean): Boolean = if (has(key)) defaults.boolForKey(full(key)) else default
    override fun putBoolean(key: String, value: Boolean) { defaults.setBool(value, forKey = full(key)); changed(key) }
    override fun remove(key: String) { defaults.removeObjectForKey(full(key)); changed(key) }
    override fun clear() {
        defaults.dictionaryRepresentation().keys.map { it.toString() }.filter { it.startsWith("$file.") }
            .forEach { defaults.removeObjectForKey(it) }
        changed("")
    }
    override val changes: Flow<String> = events.asSharedFlow()
}
