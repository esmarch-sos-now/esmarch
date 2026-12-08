@file:OptIn(ExperimentalForeignApi::class, BetaInteropApi::class)

package vn.esmarch.shared

import kotlinx.cinterop.BetaInteropApi
import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.MainScope
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import platform.AVFAudio.AVAudioEngine
import platform.AVFAudio.AVAudioSession
import platform.AVFAudio.AVAudioSessionCategoryOptionDefaultToSpeaker
import platform.AVFAudio.AVAudioSessionCategoryOptionMixWithOthers
import platform.AVFAudio.AVAudioSessionCategoryPlayAndRecord
import platform.AVFAudio.AVAudioSessionCategoryPlayback
import platform.AVFAudio.setActive
import platform.AVFAudio.AVAudioSessionModeDefault
import platform.AVFAudio.AVSpeechBoundary
import platform.AVFAudio.AVSpeechSynthesisVoice
import platform.AVFAudio.AVSpeechSynthesizer
import platform.AVFAudio.AVSpeechUtterance
import platform.AVFAudio.AVSpeechUtteranceDefaultSpeechRate
import platform.Foundation.NSLocale
import platform.Foundation.localeIdentifier
import platform.Speech.SFSpeechAudioBufferRecognitionRequest
import platform.Speech.SFSpeechRecognitionTask
import platform.Speech.SFSpeechRecognizer
import platform.Speech.SFTranscription

private const val LANGUAGE = "vi-VN"

/**
 * The shared AVAudioSession. Recognition needs play-and-record; otherwise the app uses playback (speech, the guide
 * narration, the metronome), mixed with other apps' audio. The session is never deactivated while the app runs, so
 * switching back after listening never cuts off speech that is still playing.
 */
internal object AudioSessions {
    private var recorders = 0

    /** Switches to play-and-record for a recogniser; false when the session refused (pair with [endRecording]). */
    fun beginRecording(): Boolean {
        recorders++
        val session = AVAudioSession.sharedInstance()
        val configured = session.setCategory(AVAudioSessionCategoryPlayAndRecord, mode = AVAudioSessionModeDefault,
            options = AVAudioSessionCategoryOptionDefaultToSpeaker or AVAudioSessionCategoryOptionMixWithOthers, error = null)
        return configured && session.setActive(true, error = null)
    }

    fun endRecording() {
        recorders = (recorders - 1).coerceAtLeast(0)
        preparePlayback()
    }

    /** Playback category (plays with the silent switch on), unless a recogniser is listening. */
    fun preparePlayback() {
        if (recorders > 0) return
        val session = AVAudioSession.sharedInstance()
        session.setCategory(AVAudioSessionCategoryPlayback, mode = AVAudioSessionModeDefault,
            options = AVAudioSessionCategoryOptionMixWithOthers, error = null)
        session.setActive(true, error = null)
    }
}

/**
 * One recognition run in Vietnamese: microphone audio from an [AVAudioEngine] input tap into an
 * [SFSpeechAudioBufferRecognitionRequest] with partial results. [onResult] gets the alternatives (best first) of every
 * result and [onEnd] is called once when the run ends by itself (final result or error), never after [cancel].
 * Main thread only.
 */
internal class SpeechCapture(
    private val preferOnDevice: Boolean,
    private val onResult: (alternatives: List<String>, isFinal: Boolean) -> Unit,
    private val onEnd: () -> Unit,
) {
    private val engine = AVAudioEngine()
    private var request: SFSpeechAudioBufferRecognitionRequest? = null
    private var task: SFSpeechRecognitionTask? = null
    private var recording = false
    private var ended = false

    /** Starts listening; false when recognition or the microphone is not available. */
    fun start(): Boolean {
        val recognizer = recognizer ?: return false
        if (!recognizer.available) return false
        if (!AudioSessions.beginRecording()) { AudioSessions.endRecording(); return false }
        val input = engine.inputNode
        val format = input.outputFormatForBus(0uL)
        // No input route (e.g. a simulator without a microphone): installing a tap would raise an exception
        if (format.sampleRate <= 0.0 || format.channelCount == 0u) { AudioSessions.endRecording(); return false }
        val request = SFSpeechAudioBufferRecognitionRequest()
        request.shouldReportPartialResults = true
        // On-device recognition has no per-request duration or daily limits; Vietnamese may only exist on the server
        if (preferOnDevice && recognizer.supportsOnDeviceRecognition) request.requiresOnDeviceRecognition = true
        input.installTapOnBus(0uL, bufferSize = 1024u, format = format) { buffer, _ ->
            if (buffer != null) request.appendAudioPCMBuffer(buffer)
        }
        engine.prepare()
        if (!engine.startAndReturnError(null)) {
            input.removeTapOnBus(0uL)
            AudioSessions.endRecording()
            return false
        }
        recording = true
        this.request = request
        task = recognizer.recognitionTaskWithRequest(request) { result, error ->
            val alternatives = result?.transcriptions.orEmpty()
                .mapNotNull { (it as? SFTranscription)?.formattedString?.trim() }
                .filter { it.isNotEmpty() }
            val isFinal = result?.final == true
            val failed = error != null
            onMain {
                if (ended) return@onMain
                if (alternatives.isNotEmpty()) onResult(alternatives.take(3), isFinal)
                if (isFinal || failed) finish()
            }
        }
        return true
    }

    /** Stops the microphone; the recogniser then delivers its final result (or an error when nothing was said). */
    fun endAudio() {
        stopRecording()
        request?.endAudio()
    }

    /** Stops everything without calling [onEnd]. */
    fun cancel() {
        if (ended) return
        ended = true
        stopRecording()
        task?.cancel()
        task = null
        request = null
    }

    private fun finish() {
        if (ended) return
        ended = true
        stopRecording()
        task = null
        request = null
        onEnd()
    }

    private fun stopRecording() {
        if (!recording) return
        recording = false
        engine.stop()
        engine.inputNode.removeTapOnBus(0uL)
        AudioSessions.endRecording()
    }

    companion object {
        /** The vi-VN recogniser, or null when the device does not support Vietnamese. Main thread only. */
        private val recognizer: SFSpeechRecognizer? by lazy {
            val supported = SFSpeechRecognizer.supportedLocales().any { locale ->
                val id = (locale as? NSLocale)?.localeIdentifier?.replace('_', '-')
                id.equals(LANGUAGE, ignoreCase = true)
            }
            if (supported) SFSpeechRecognizer(locale = NSLocale(localeIdentifier = LANGUAGE)) else null
        }

        fun recognitionAvailable(): Boolean = recognizer?.available == true
    }
}

/**
 * One-shot speech input (the description boxes). iOS has no system dictation sheet, so the app's own listening UI
 * shows while this runs: it ends 1.5 s after the last recognised words, 8 s without any speech, or after 30 s.
 */
internal class OneShotSpeechInput(private val permissions: PermissionService) {
    private val scope = MainScope()
    private var capture: SpeechCapture? = null
    private var silence: Job? = null
    private var limit: Job? = null
    private var best: String? = null
    private var deliver: ((SpeechInputResult) -> Unit)? = null
    private var generation = 0

    fun start(onResult: (SpeechInputResult) -> Unit): Boolean {
        if (!SpeechCapture.recognitionAvailable()) return false
        cancel()
        val run = ++generation
        deliver = onResult
        if (permissions.granted(AppPermission.MICROPHONE)) {
            begin()
        } else {
            permissions.request(AppPermission.MICROPHONE) { granted ->
                if (run != generation) return@request
                if (granted) begin() else complete(cancelled = true)
            }
        }
        return true
    }

    /** Stops without reporting a result (the screen left the composition). */
    fun cancel() {
        generation++
        deliver = null
        stopTimers()
        capture?.cancel()
        capture = null
    }

    private fun begin() {
        best = null
        val capture = SpeechCapture(
            preferOnDevice = false,
            onResult = { alternatives, isFinal ->
                best = alternatives.first()
                if (isFinal) complete(cancelled = false) else armSilence(1_500)
            },
            onEnd = { complete(cancelled = false) },
        )
        if (!capture.start()) { complete(cancelled = true); return }
        this.capture = capture
        armSilence(8_000)
        limit = scope.launch { delay(30_000); finishListening() }
    }

    private fun armSilence(millis: Long) {
        silence?.cancel()
        silence = scope.launch { delay(millis); finishListening() }
    }

    /** Ends the audio and waits briefly for the final transcript. */
    private fun finishListening() {
        stopTimers()
        capture?.endAudio()
        limit = scope.launch { delay(2_000); complete(cancelled = false) }
    }

    private fun stopTimers() {
        silence?.cancel(); silence = null
        limit?.cancel(); limit = null
    }

    private fun complete(cancelled: Boolean) {
        val callback = deliver ?: return
        deliver = null
        stopTimers()
        capture?.cancel()
        capture = null
        callback(SpeechInputResult(best, cancelled))
    }
}

/**
 * Keeps recognising Vietnamese phrases for the 3D guide voice commands, like the Android VoiceCommandListener: each
 * phrase is one recognition run that ends 1.2 s after the last words (or after 55 s, the server limit is about a
 * minute), then listening starts again after a short pause, longer after an immediate failure.
 */
internal class VoiceCommandListener(
    private val permissions: PermissionService,
    private val onPhrase: (List<String>) -> Boolean,
    private val onDenied: () -> Unit,
) {
    private val scope = MainScope()
    private var live = true
    private var capture: SpeechCapture? = null
    private var silence: Job? = null
    private var limit: Job? = null
    private var restartTask: Job? = null
    private var startedAt = 0L
    /** One command per phrase: later results of the same phrase repeat what an earlier one fired. */
    private var fired = false

    fun start() {
        if (permissions.granted(AppPermission.MICROPHONE)) {
            listen()
        } else {
            permissions.request(AppPermission.MICROPHONE) { granted ->
                if (!live) return@request
                if (granted) listen() else { stop(); onDenied() }
            }
        }
    }

    fun stop() {
        live = false
        scope.cancel()
        capture?.cancel()
        capture = null
    }

    private fun listen() {
        if (!live) return
        startedAt = elapsedRealtimeMillis()
        fired = false
        val capture = SpeechCapture(
            preferOnDevice = true,
            onResult = { alternatives, isFinal ->
                if (!fired && onPhrase(alternatives)) fired = true
                if (!isFinal) armSilence()
            },
            onEnd = { restart() },
        )
        if (!capture.start()) { restart(); return }
        this.capture = capture
        limit = scope.launch { delay(55_000); this@VoiceCommandListener.capture?.endAudio() }
    }

    private fun armSilence() {
        silence?.cancel()
        silence = scope.launch { delay(1_200); capture?.endAudio() }
    }

    private fun restart() {
        if (!live) return
        silence?.cancel(); limit?.cancel()
        capture?.cancel()
        capture = null
        val quick = elapsedRealtimeMillis() - startedAt < 1_000
        restartTask?.cancel()
        restartTask = scope.launch { delay(if (quick) 1_000 else 250); listen() }
    }
}

/** Vietnamese text-to-speech with AVSpeechSynthesizer at the default rate (Android's rate 1.0). */
internal class IosSpeaker : Speaker {
    private val synthesizer = AVSpeechSynthesizer()
    private var voice: AVSpeechSynthesisVoice? = vietnameseVoice()
    private val state = MutableStateFlow(voice != null)
    override val ready: StateFlow<Boolean> = state.asStateFlow()

    override fun speak(text: String): Boolean {
        val current = voice ?: vietnameseVoice()?.also { voice = it; state.value = true } ?: return false
        if (synthesizer.speaking) synthesizer.stopSpeakingAtBoundary(AVSpeechBoundary.AVSpeechBoundaryImmediate)
        AudioSessions.preparePlayback()
        val utterance = AVSpeechUtterance(string = text)
        utterance.voice = current
        utterance.rate = AVSpeechUtteranceDefaultSpeechRate
        synthesizer.speakUtterance(utterance)
        return true
    }

    override fun stop() {
        synthesizer.stopSpeakingAtBoundary(AVSpeechBoundary.AVSpeechBoundaryImmediate)
    }

    override fun close() = stop()
}

/** The default vi-VN voice, else any installed Vietnamese voice. */
private fun vietnameseVoice(): AVSpeechSynthesisVoice? =
    AVSpeechSynthesisVoice.voiceWithLanguage(LANGUAGE)
        ?: AVSpeechSynthesisVoice.speechVoices().filterIsInstance<AVSpeechSynthesisVoice>()
            .firstOrNull { it.language.startsWith("vi", ignoreCase = true) }
