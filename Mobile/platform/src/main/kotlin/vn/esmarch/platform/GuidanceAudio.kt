package vn.esmarch.platform

import android.content.Context
import android.media.AudioManager
import android.media.ToneGenerator
import android.os.SystemClock
import android.os.VibrationEffect
import android.os.Vibrator
import android.speech.tts.TextToSpeech
import kotlinx.coroutines.*
import vn.esmarch.core.CprTiming
import java.util.Locale

class GuidanceSpeaker(context: Context, private val ready: (Boolean) -> Unit = {}) {
    private var available = false
    private var engine: TextToSpeech? = null
    init {
        engine = TextToSpeech(context.applicationContext) { status ->
            val language = if (status == TextToSpeech.SUCCESS) engine?.setLanguage(Locale.forLanguageTag("vi-VN")) else null
            available = language != null && language >= TextToSpeech.LANG_AVAILABLE
            ready(available)
        }
    }
    fun speak(text: String): Boolean {
        if (!available) return false
        return engine?.speak(text, TextToSpeech.QUEUE_FLUSH, null, "esmarch-step") == TextToSpeech.SUCCESS
    }
    fun stop() { engine?.stop() }
    fun close() { engine?.stop(); engine?.shutdown(); engine = null }
}

/** Foreground only; an absolute monotonic clock prevents cumulative coroutine delay drift. */
class CprMetronome(context: Context) {
    private val vibrator = context.getSystemService(Vibrator::class.java)
    private var tone: ToneGenerator? = null
    private var job: Job? = null
    fun start(scope: CoroutineScope, sound: Boolean, haptics: Boolean, onBeat: (Long) -> Unit) {
        stop()
        tone = if (sound) runCatching { ToneGenerator(AudioManager.STREAM_MUSIC, 65) }.getOrNull() else null
        job = scope.launch {
            val startedAt = SystemClock.elapsedRealtime()
            var beat = 0L
            while (isActive) {
                onBeat(beat)
                tone?.startTone(ToneGenerator.TONE_PROP_BEEP, 60)
                if (haptics && vibrator?.hasVibrator() == true) vibrator.vibrate(VibrationEffect.createOneShot(45, VibrationEffect.DEFAULT_AMPLITUDE))
                beat++
                delay((startedAt + beat * CprTiming.INTERVAL_MS - SystemClock.elapsedRealtime()).coerceAtLeast(1))
                // Skip missed beats after scheduling pauses; never burst through missed pulses.
                beat = maxOf(beat, CprTiming.beatAt(SystemClock.elapsedRealtime() - startedAt))
            }
        }
    }
    fun stop() { job?.cancel(); job = null; tone?.release(); tone = null; vibrator?.cancel() }
}
