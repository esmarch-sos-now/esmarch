package vn.esmarch.shared

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import vn.esmarch.core.CprTiming

/** Sound and vibration of one metronome beat; the platform part of [ClockMetronome]. */
interface BeatFeedback {
    /** Prepares the tone and vibration for a run (called by [ClockMetronome.start]). */
    fun prepare(sound: Boolean, haptics: Boolean)
    /** Plays one beat (a 60 ms tone and/or a 45 ms vibration). */
    fun beat()
    /** Releases what [prepare] acquired and stops any vibration. */
    fun release()
}

/**
 * Platform-independent CPR metronome with the timing of the Android `CprMetronome`: foreground only, an absolute
 * monotonic clock prevents cumulative coroutine delay drift, and missed beats are skipped instead of bursting.
 * iOS can use it with a [BeatFeedback] of its own; Android keeps the :platform metronome shared with the watch.
 */
class ClockMetronome(private val feedback: BeatFeedback) : Metronome {
    private var job: Job? = null

    override fun start(scope: CoroutineScope, sound: Boolean, haptics: Boolean, onBeat: (Long) -> Unit) {
        stop()
        feedback.prepare(sound, haptics)
        job = scope.launch {
            val startedAt = elapsedRealtimeMillis()
            var beat = 0L
            while (isActive) {
                onBeat(beat)
                feedback.beat()
                beat++
                delay((startedAt + beat * CprTiming.INTERVAL_MS - elapsedRealtimeMillis()).coerceAtLeast(1))
                beat = maxOf(beat, CprTiming.beatAt(elapsedRealtimeMillis() - startedAt))
            }
        }
    }

    override fun stop() { job?.cancel(); job = null; feedback.release() }
}
