package vn.esmarch.shared

import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.ImageBitmap
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import platform.Foundation.NSUserDefaults
import platform.UIKit.UIAccessibilityIsReduceMotionEnabled

/**
 * iOS implementation of [AppPlatform]. Preferences, display settings and the clock work; every other service is a
 * safe stub (returns false/null, never throws) for the iOS implementation to replace. See the TODO(iOS) notes.
 */
class IosPlatform : AppPlatform {
    override val isIos = true
    override val defaultBackendUrl = ""
    override val prefs: KeyValueStore = UserDefaultsStore("esmarch")
    override val supportPrefs: KeyValueStore = UserDefaultsStore("esmarch_support")
    /** No Wear OS on iPhone: the watch screen and the watch SOS dialog are hidden. */
    override val watch: WatchLink? = null

    // TODO(iOS): tel:, maps (Apple Maps / Google Maps URL), Safari, UIActivityViewController, app settings.
    override fun dial(number: String): Boolean = false
    override fun openMapsDirections(latitude: Double, longitude: Double, label: String): Boolean = false
    override fun openUrl(url: String): Boolean = false
    override fun share(text: String): Boolean = false
    override fun openTtsSettings(): Boolean = false

    // TODO(iOS): CLLocationManager / AVAudioSession record permission / UNUserNotificationCenter authorization.
    override fun hasPermission(permission: AppPermission): Boolean = false
    override val notificationPermissionNeeded: Boolean = false
    @Composable override fun rememberPermissionRequest(permission: AppPermission, onResult: (Boolean) -> Unit): () -> Unit =
        { onResult(false) }

    // TODO(iOS): CLLocationManager.requestLocation with a ~25 s budget, GeoFix.elapsedRealtimeNanos on elapsedRealtimeNanos().
    override suspend fun currentLocation(): GeoFix? = null

    // TODO(iOS): SFSpeechRecognizer (vi-VN) for one-shot input and the continuous guide commands.
    @Composable override fun rememberSpeechInput(prompt: String, onResult: (SpeechInputResult) -> Unit): () -> Boolean = { false }
    override val commandRecognitionAvailable: Boolean = false
    override fun startCommandListening(onPhrase: (List<String>) -> Boolean, onDenied: () -> Unit): Stoppable = Stoppable {}

    // TODO(iOS): AVSpeechSynthesizer with a vi-VN voice; ready = a Vietnamese voice is installed.
    override fun createSpeaker(): Speaker = object : Speaker {
        private val state = MutableStateFlow(false)
        override val ready: StateFlow<Boolean> = state.asStateFlow()
        override fun speak(text: String): Boolean = false
        override fun stop() = Unit
        override fun close() = Unit
    }

    // TODO(iOS): a BeatFeedback with AudioServicesPlaySystemSound / UIImpactFeedbackGenerator.
    override fun createMetronome(): Metronome = ClockMetronome(object : BeatFeedback {
        override fun prepare(sound: Boolean, haptics: Boolean) = Unit
        override fun beat() = Unit
        override fun release() = Unit
    })

    // TODO(iOS): PHPickerViewController (images, selectionLimit = maxItems); references = copied temp file paths;
    // thumbnails and JPEG (quality 0.8, longest side <= maxSide) with UIImage.
    @Composable override fun rememberPhotoPicker(maxItems: Int, onPicked: (List<String>) -> Unit): () -> Unit = {}
    override suspend fun loadPhotoThumbnail(photo: String, minSide: Int): ImageBitmap? = null
    override suspend fun compressPhoto(photo: String, maxSide: Int): ByteArray? = null

    override val animationsDisabled: Boolean get() = UIAccessibilityIsReduceMotionEnabled()
}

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
