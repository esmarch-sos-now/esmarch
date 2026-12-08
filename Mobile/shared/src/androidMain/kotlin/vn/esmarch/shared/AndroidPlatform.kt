package vn.esmarch.shared

import android.Manifest
import android.app.Activity
import android.content.Context
import android.content.Intent
import android.content.SharedPreferences
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import android.provider.Settings
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.core.graphics.scale
import androidx.core.net.toUri
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.withContext
import vn.esmarch.core.Session
import vn.esmarch.platform.CprMetronome
import vn.esmarch.platform.EmergencyActions
import vn.esmarch.platform.GuidanceSpeaker
import vn.esmarch.platform.SessionStore
import vn.esmarch.platform.WearBridge
import java.io.ByteArrayOutputStream
import kotlin.math.max
import kotlin.math.roundToInt

/**
 * Android implementation of [AppPlatform] for one activity. Create it in `onCreate` and pass it to
 * [vn.esmarch.mobile.EsmarchApp]; it starts other apps from the activity and keeps the app preferences in the
 * SharedPreferences file "esmarch" shared with the watch listener service of :platform.
 *
 * [defaultBackendUrl] comes from the app module's build configuration (ESMARCH_BACKEND_URL, https only); empty when
 * the build has none, in which case the user enters the address in the app.
 */
class AndroidPlatform(
    private val activity: ComponentActivity,
    override val defaultBackendUrl: String = "",
) : AppPlatform {
    private val context: Context get() = activity

    override val isIos = false
    override val prefs: KeyValueStore = SharedPreferencesStore(SessionStore(activity).preferences)
    override val supportPrefs: KeyValueStore =
        SharedPreferencesStore(activity.getSharedPreferences("esmarch_support", Context.MODE_PRIVATE))
    override val watch: WatchLink = AndroidWatchLink(WearBridge(activity))

    // ---- Other apps ----

    override fun dial(number: String): Boolean =
        EmergencyActions.launch(context, Intent(Intent.ACTION_DIAL, ("tel:" + Uri.encode(number)).toUri()))

    override fun openMapsDirections(latitude: Double, longitude: Double, label: String): Boolean {
        // Turn-by-turn navigation by motorbike in Google Maps, else any map app, else Google Maps on the web
        val destination = "$latitude,$longitude"
        return EmergencyActions.launch(context, Intent(Intent.ACTION_VIEW, "google.navigation:q=$destination&mode=l".toUri())
            .setPackage("com.google.android.apps.maps")) ||
            EmergencyActions.launch(context, Intent(Intent.ACTION_VIEW, "geo:$destination?q=$destination(${Uri.encode(label)})".toUri())) ||
            EmergencyActions.launch(context, Intent(Intent.ACTION_VIEW,
                "https://www.google.com/maps/dir/?api=1&destination=$destination&travelmode=two-wheeler".toUri()))
    }

    override fun openUrl(url: String): Boolean = EmergencyActions.launch(context, Intent(Intent.ACTION_VIEW, url.toUri()))

    override fun share(text: String): Boolean = EmergencyActions.launch(context,
        Intent.createChooser(Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT, text), "Chia sẻ yêu cầu hỗ trợ"))

    override fun openTtsSettings(): Boolean = EmergencyActions.launch(context, Intent("com.android.settings.TTS_SETTINGS"))

    // ---- Permissions ----

    private fun granted(permission: String) = context.checkSelfPermission(permission) == PackageManager.PERMISSION_GRANTED

    override fun hasPermission(permission: AppPermission): Boolean = when (permission) {
        AppPermission.LOCATION -> granted(Manifest.permission.ACCESS_FINE_LOCATION) || granted(Manifest.permission.ACCESS_COARSE_LOCATION)
        AppPermission.MICROPHONE -> granted(Manifest.permission.RECORD_AUDIO)
        AppPermission.NOTIFICATIONS -> Build.VERSION.SDK_INT < 33 || granted(Manifest.permission.POST_NOTIFICATIONS)
    }

    override val notificationPermissionNeeded: Boolean get() = Build.VERSION.SDK_INT >= 33

    @Composable override fun rememberPermissionRequest(permission: AppPermission, onResult: (Boolean) -> Unit): () -> Unit =
        when (permission) {
            AppPermission.LOCATION -> {
                val launcher = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { result ->
                    onResult(result.values.any { it })
                }
                remember(launcher) {
                    { launcher.launch(arrayOf(Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION)) }
                }
            }
            AppPermission.MICROPHONE -> {
                val launcher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission(), onResult)
                remember(launcher) { { launcher.launch(Manifest.permission.RECORD_AUDIO) } }
            }
            AppPermission.NOTIFICATIONS -> {
                val launcher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission(), onResult)
                remember(launcher) {
                    { if (Build.VERSION.SDK_INT >= 33) launcher.launch(Manifest.permission.POST_NOTIFICATIONS) else onResult(true) }
                }
            }
        }

    // ---- Location ----

    override suspend fun currentLocation(): GeoFix? = EmergencyActions.currentLocation(context)?.let {
        GeoFix(it.latitude, it.longitude, if (it.hasAccuracy()) it.accuracy else null, it.elapsedRealtimeNanos)
    }

    // ---- Speech ----

    @Composable override fun rememberSpeechInput(prompt: String, onResult: (SpeechInputResult) -> Unit): () -> Boolean {
        val launcher = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
            val text = result.data?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)?.firstOrNull()
            onResult(SpeechInputResult(text, result.resultCode == Activity.RESULT_CANCELED))
        }
        return remember(launcher, prompt) {
            {
                runCatching {
                    launcher.launch(Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                        putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                        putExtra(RecognizerIntent.EXTRA_LANGUAGE, "vi-VN")
                        putExtra(RecognizerIntent.EXTRA_PROMPT, prompt)
                    })
                }.isSuccess
            }
        }
    }

    override val commandRecognitionAvailable: Boolean get() = SpeechRecognizer.isRecognitionAvailable(context)

    override fun startCommandListening(onPhrase: (List<String>) -> Boolean, onDenied: () -> Unit): Stoppable {
        val listener = VoiceCommandListener(context, onPhrase, onDenied)
        listener.start()
        return Stoppable(listener::destroy)
    }

    override fun createSpeaker(): Speaker = AndroidSpeaker(context)

    // ---- CPR ----

    override fun createMetronome(): Metronome = object : Metronome {
        private val metronome = CprMetronome(context)
        override fun start(scope: CoroutineScope, sound: Boolean, haptics: Boolean, onBeat: (Long) -> Unit) =
            metronome.start(scope, sound, haptics, onBeat)
        override fun stop() = metronome.stop()
    }

    // ---- Photos ----

    @Composable override fun rememberPhotoPicker(maxItems: Int, onPicked: (List<String>) -> Unit): () -> Unit {
        val picker = rememberLauncherForActivityResult(ActivityResultContracts.PickMultipleVisualMedia(maxItems)) { uris ->
            onPicked(uris.map { it.toString() })
        }
        return remember(picker) { { picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) } }
    }

    override suspend fun loadPhotoThumbnail(photo: String, minSide: Int): ImageBitmap? = withContext(Dispatchers.IO) {
        runCatching { decodeSampled(photo.toUri(), minSide)?.asImageBitmap() }.getOrNull()
    }

    override suspend fun compressPhoto(photo: String, maxSide: Int): ByteArray? = withContext(Dispatchers.IO) {
        runCatching {
            val bitmap = decodeSampled(photo.toUri(), maxSide) ?: return@runCatching null
            val scale = minOf(1f, maxSide.toFloat() / max(bitmap.width, bitmap.height))
            val scaled = if (scale < 1f) bitmap.scale((bitmap.width * scale).roundToInt().coerceAtLeast(1),
                (bitmap.height * scale).roundToInt().coerceAtLeast(1)) else bitmap
            ByteArrayOutputStream().use { out ->
                scaled.compress(Bitmap.CompressFormat.JPEG, 80, out)
                if (scaled !== bitmap) scaled.recycle()
                bitmap.recycle()
                out.toByteArray()
            }
        }.getOrNull()
    }

    /** Decodes [uri] with a power-of-two sample size so the result is at least [target] px on its longest side. */
    private fun decodeSampled(uri: Uri, target: Int): Bitmap? {
        val resolver = context.contentResolver
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        resolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, bounds) } ?: return null
        val longest = max(bounds.outWidth, bounds.outHeight)
        if (longest <= 0) return null
        var sample = 1
        while (longest / (sample * 2) >= target) sample *= 2
        val options = BitmapFactory.Options().apply { inSampleSize = sample }
        return resolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, options) }
    }

    // ---- Display ----

    override val animationsDisabled: Boolean get() =
        runCatching { Settings.Global.getFloat(context.contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f) == 0f }.getOrDefault(false)
}

/** [KeyValueStore] over SharedPreferences; [changes] follows OnSharedPreferenceChangeListener. */
internal class SharedPreferencesStore(private val prefs: SharedPreferences) : KeyValueStore {
    override fun getString(key: String, default: String?): String? = prefs.getString(key, default)
    override fun putString(key: String, value: String) = prefs.edit().putString(key, value).apply()
    override fun getInt(key: String, default: Int): Int = prefs.getInt(key, default)
    override fun putInt(key: String, value: Int) = prefs.edit().putInt(key, value).apply()
    override fun getLong(key: String, default: Long): Long = prefs.getLong(key, default)
    override fun putLong(key: String, value: Long) = prefs.edit().putLong(key, value).apply()
    override fun getBoolean(key: String, default: Boolean): Boolean = prefs.getBoolean(key, default)
    override fun putBoolean(key: String, value: Boolean) = prefs.edit().putBoolean(key, value).apply()
    override fun remove(key: String) = prefs.edit().remove(key).apply()
    override fun clear() = prefs.edit().clear().apply()
    override val changes: Flow<String> = callbackFlow {
        // The listener is held strongly here: SharedPreferences only keeps a weak reference to it
        val listener = SharedPreferences.OnSharedPreferenceChangeListener { _, key -> trySend(key.orEmpty()) }
        prefs.registerOnSharedPreferenceChangeListener(listener)
        awaitClose { prefs.unregisterOnSharedPreferenceChangeListener(listener) }
    }
}

private class AndroidWatchLink(private val bridge: WearBridge) : WatchLink {
    override suspend fun publish(session: Session) = bridge.publish(session)
    override suspend fun connectedDevices(): List<String> = bridge.connectedDevices()
}

private class AndroidSpeaker(context: Context) : Speaker {
    private val state = MutableStateFlow(false)
    private val speaker = GuidanceSpeaker(context) { state.value = it }
    override val ready: StateFlow<Boolean> = state.asStateFlow()
    override fun speak(text: String): Boolean = speaker.speak(text)
    override fun stop() = speaker.stop()
    override fun close() = speaker.close()
}

/**
 * Keeps an Android [SpeechRecognizer] listening (vi-VN, partial results) and reports the alternatives of each phrase
 * until one is used. The recogniser ends after every phrase or silence; it is started again after a short pause, longer
 * after an immediate failure so an error cannot loop tightly.
 */
private class VoiceCommandListener(
    context: Context,
    private val onPhrase: (List<String>) -> Boolean,
    private val onDenied: () -> Unit,
) : RecognitionListener {
    private val handler = Handler(Looper.getMainLooper())
    private val recognizer = SpeechRecognizer.createSpeechRecognizer(context)
    private val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
        putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
        putExtra(RecognizerIntent.EXTRA_LANGUAGE, "vi-VN")
        putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
        putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 3)
    }
    private var live = true
    private var startedAt = 0L
    /** One command per phrase: the final result repeats what a partial result already fired. */
    private var fired = false
    private val restartTask = Runnable { start() }

    init { recognizer.setRecognitionListener(this) }

    fun start() {
        if (!live) return
        startedAt = SystemClock.elapsedRealtime(); fired = false
        runCatching { recognizer.startListening(intent) }.onFailure { restart() }
    }

    fun destroy() {
        live = false
        handler.removeCallbacks(restartTask)
        runCatching { recognizer.cancel() }
        runCatching { recognizer.destroy() }
    }

    private fun restart() {
        if (!live) return
        handler.removeCallbacks(restartTask)
        val quick = SystemClock.elapsedRealtime() - startedAt < 1000
        handler.postDelayed(restartTask, if (quick) 1000 else 250)
    }

    private fun handle(results: Bundle?) {
        if (fired) return
        val heard = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION) ?: return
        if (onPhrase(heard)) fired = true
    }

    override fun onPartialResults(partialResults: Bundle?) = handle(partialResults)
    override fun onResults(results: Bundle?) { handle(results); restart() }
    override fun onError(error: Int) {
        if (error == SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS) { live = false; onDenied() } else restart()
    }
    override fun onReadyForSpeech(params: Bundle?) {}
    override fun onBeginningOfSpeech() {}
    override fun onRmsChanged(rmsdB: Float) {}
    override fun onBufferReceived(buffer: ByteArray?) {}
    override fun onEndOfSpeech() {}
    override fun onEvent(eventType: Int, params: Bundle?) {}
}
