package vn.esmarch.shared

import androidx.compose.runtime.Composable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.ImageBitmap
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.StateFlow
import vn.esmarch.core.Session

/**
 * Everything the shared app needs from the operating system. Android implements it in `AndroidPlatform` (androidMain),
 * iOS in `IosPlatform` (iosMain). Screens read it through [LocalAppPlatform]; [vn.esmarch.mobile.EsmarchApp] provides it.
 *
 * Methods without `@Composable` may be called from any composable callback on the main thread. The `remember…`
 * members must be called unconditionally during composition (they register activity-result launchers on Android)
 * and return the function that starts the request.
 */
interface AppPlatform {
    /** True on iOS: no Wear OS app, so the watch entries are hidden. */
    val isIos: Boolean

    /** Whether a companion watch app exists: shows "Đồng hồ của bạn" and the watch SOS dialog. False on iOS. */
    val supportsWatch: Boolean get() = watch != null

    /** Backend base URL used while the user has not saved one in the settings ("" = offline list and demo mode). */
    val defaultBackendUrl: String

    /**
     * App preferences. Android: SharedPreferences file "esmarch", shared with the watch listener service. Keys in use:
     * onboarded, large_text, calm, backend, quiz_best, sos-now-stroke-days, signed_in, supporter_verified,
     * pending_sos, pending_sos_at, session.
     */
    val prefs: KeyValueStore

    /** The open support request of the requester screen (Android: SharedPreferences file "esmarch_support"). */
    val supportPrefs: KeyValueStore

    /** Link to the paired watch app, or null when the platform has none (iOS). */
    val watch: WatchLink?

    // ---- Other apps ----

    /** Opens the dialer with [number] filled in (never places the call). False when no app can dial. */
    fun dial(number: String): Boolean

    /** Turn-by-turn directions to a point in a maps app (Android: Google Maps by motorbike, any map app, then the web). */
    fun openMapsDirections(latitude: Double, longitude: Double, label: String): Boolean

    /** Opens a web page in the browser. */
    fun openUrl(url: String): Boolean

    /** Shares plain text through the system share sheet. */
    fun share(text: String): Boolean

    /** Opens the text-to-speech settings so the user can install a Vietnamese voice. */
    fun openTtsSettings(): Boolean

    // ---- Permissions ----

    fun hasPermission(permission: AppPermission): Boolean

    /** Whether notifications need a runtime permission on this OS version (Android 13+, iOS always). */
    val notificationPermissionNeeded: Boolean

    /** Registers a permission request; the returned function shows the system prompt and [onResult] gets the answer. */
    @Composable fun rememberPermissionRequest(permission: AppPermission, onResult: (granted: Boolean) -> Unit): () -> Unit

    // ---- Location ----

    /** A fresh position (recent fix first, then the location providers), or null without permission or fix (~25 s max). */
    suspend fun currentLocation(): GeoFix?

    // ---- Speech ----

    /**
     * One-shot speech recognition in Vietnamese (vi-VN) with the system UI and [prompt]. The returned function starts
     * it and returns false when the device has no recogniser.
     */
    @Composable fun rememberSpeechInput(prompt: String, onResult: (SpeechInputResult) -> Unit): () -> Boolean

    /** Whether continuous on-device recognition (the 3D guide voice commands) is available. */
    val commandRecognitionAvailable: Boolean

    /**
     * Keeps recognising Vietnamese phrases (partial results on) and restarts after each phrase or silence. [onPhrase]
     * gets the alternatives of one phrase and returns true once it used them, so later results of the same phrase
     * are skipped. [onDenied] is called when the microphone permission is missing. Call from the main thread.
     */
    fun startCommandListening(onPhrase: (alternatives: List<String>) -> Boolean, onDenied: () -> Unit): Stoppable

    /** Text-to-speech in Vietnamese; the caller closes it. */
    fun createSpeaker(): Speaker

    // ---- CPR ----

    /** Metronome with sound and vibration for the CPR rhythm screen. */
    fun createMetronome(): Metronome

    // ---- Photos (requester form) ----

    /**
     * Registers the system photo picker (images only, at most [maxItems]); [onPicked] gets opaque photo references
     * (Android: content URIs) that survive configuration changes and work with [loadPhotoThumbnail] and [compressPhoto].
     */
    @Composable fun rememberPhotoPicker(maxItems: Int, onPicked: (List<String>) -> Unit): () -> Unit

    /** Decodes a picked photo at least [minSide] px on its longest side, for a thumbnail; null when unreadable. */
    suspend fun loadPhotoThumbnail(photo: String, minSide: Int): ImageBitmap?

    /** The photo as JPEG (quality 80), longest side at most [maxSide] px, like the web compressPhoto; null when unreadable. */
    suspend fun compressPhoto(photo: String, maxSide: Int = 1280): ByteArray?

    // ---- Display ----

    /** True when the user turned system animations off (Android animator scale 0, iOS Reduce Motion). */
    val animationsDisabled: Boolean
}

/** The platform of the running app; provided by [vn.esmarch.mobile.EsmarchApp]. */
val LocalAppPlatform = staticCompositionLocalOf<AppPlatform> { error("No AppPlatform provided") }

enum class AppPermission { LOCATION, MICROPHONE, NOTIFICATIONS }

/**
 * A position fix. [elapsedRealtimeNanos] is on the clock of [elapsedRealtimeNanos] (monotonic, counts deep sleep),
 * so the age of the fix is `elapsedRealtimeNanos() - fix.elapsedRealtimeNanos`.
 */
data class GeoFix(val latitude: Double, val longitude: Double, val accuracyMeters: Float?, val elapsedRealtimeNanos: Long)

/** Outcome of [AppPlatform.rememberSpeechInput]: the best transcript (null or blank when nothing was recognised). */
data class SpeechInputResult(val text: String?, val cancelled: Boolean)

fun interface Stoppable { fun stop() }

/** Vietnamese text-to-speech. */
interface Speaker {
    /** True once a Vietnamese voice is available. */
    val ready: StateFlow<Boolean>
    /** Speaks [text], replacing what is being said; false when no Vietnamese voice is available. */
    fun speak(text: String): Boolean
    fun stop()
    /** Releases the engine; the speaker cannot be used afterwards. */
    fun close()
}

/** CPR metronome: [onBeat] gets the beat index on every beat of [vn.esmarch.core.CprTiming.INTERVAL_MS]. */
interface Metronome {
    fun start(scope: CoroutineScope, sound: Boolean, haptics: Boolean, onBeat: (Long) -> Unit)
    fun stop()
}

/** Session sync with the paired watch app (Android: Wearable Data Layer). */
interface WatchLink {
    /** Publishes the step-by-step session so the watch follows it. */
    suspend fun publish(session: Session)
    /** Display names of the reachable watches running the app. */
    suspend fun connectedDevices(): List<String>
}

/**
 * String/number/boolean preferences. Writes are applied asynchronously and visible to readers at once.
 * [changes] emits the key of every change, including changes made by other components (the watch listener service).
 */
interface KeyValueStore {
    fun getString(key: String, default: String? = null): String?
    fun putString(key: String, value: String)
    fun getInt(key: String, default: Int = 0): Int
    fun putInt(key: String, value: Int)
    fun getLong(key: String, default: Long = 0L): Long
    fun putLong(key: String, value: Long)
    fun getBoolean(key: String, default: Boolean = false): Boolean
    fun putBoolean(key: String, value: Boolean)
    fun remove(key: String)
    fun clear()
    val changes: Flow<String>
}
