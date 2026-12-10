package com.example.hardware

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import android.util.Log
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin

private const val TAG = "GlassAudioCueEngine"
private const val SAMPLE_RATE = 44_100

/**
 * Synthesizes minimal Apple-style crystal glass taps and harmonic chimes via in-memory PCM AudioTrack.
 * Zero bundled audio files, low trigger latency, and safe no-op when muted or in headless test environments.
 */
class GlassAudioCueEngine {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    @Volatile
    var isEnabled: Boolean = true

    fun playListeningTap() {
        if (!isEnabled) return
        scope.launch {
            playNotes(
                notes = listOf(
                    ChimeNote(freqHz = 1046.5, harmonicHz = 2093.0, durationMs = 55, gain = 0.20, delayMs = 0),
                    ChimeNote(freqHz = 1318.5, harmonicHz = 2637.0, durationMs = 75, gain = 0.22, delayMs = 45)
                )
            )
        }
    }

    fun playQuoteLocked() {
        if (!isEnabled) return
        scope.launch {
            playNotes(
                notes = listOf(
                    ChimeNote(freqHz = 783.99, harmonicHz = 1567.98, durationMs = 95, gain = 0.24, delayMs = 0),
                    ChimeNote(freqHz = 1174.66, harmonicHz = 2349.32, durationMs = 120, gain = 0.24, delayMs = 60)
                )
            )
        }
    }

    fun playTradeConfirmed() {
        if (!isEnabled) return
        scope.launch {
            // Shimmering C6 -> E6 -> G6 -> B6 crystal glass chord arpeggio
            playNotes(
                notes = listOf(
                    ChimeNote(freqHz = 1046.50, harmonicHz = 2093.00, durationMs = 150, gain = 0.22, delayMs = 0),
                    ChimeNote(freqHz = 1318.51, harmonicHz = 2637.02, durationMs = 170, gain = 0.22, delayMs = 65),
                    ChimeNote(freqHz = 1567.98, harmonicHz = 3135.96, durationMs = 200, gain = 0.24, delayMs = 130),
                    ChimeNote(freqHz = 1975.53, harmonicHz = 3951.06, durationMs = 260, gain = 0.18, delayMs = 195)
                )
            )
        }
    }

    fun playAlertPing() {
        if (!isEnabled) return
        scope.launch {
            playNotes(
                notes = listOf(
                    ChimeNote(freqHz = 1174.66, harmonicHz = 2349.32, durationMs = 110, gain = 0.25, delayMs = 0),
                    ChimeNote(freqHz = 1567.98, harmonicHz = 3135.96, durationMs = 180, gain = 0.26, delayMs = 95)
                )
            )
        }
    }

    fun playWarningThud() {
        if (!isEnabled) return
        scope.launch {
            playNotes(
                notes = listOf(
                    ChimeNote(freqHz = 246.94, harmonicHz = 493.88, durationMs = 110, gain = 0.26, delayMs = 0),
                    ChimeNote(freqHz = 174.61, harmonicHz = 349.23, durationMs = 140, gain = 0.24, delayMs = 85)
                )
            )
        }
    }

    fun release() {
        scope.cancel()
    }

    private data class ChimeNote(
        val freqHz: Double,
        val harmonicHz: Double,
        val durationMs: Int,
        val gain: Double,
        val delayMs: Int
    )

    private fun playNotes(notes: List<ChimeNote>) {
        if (notes.isEmpty()) return
        runCatching {
            val totalMs = notes.maxOf { it.delayMs + it.durationMs } + 20
            val totalSamples = (SAMPLE_RATE * totalMs) / 1000
            val mixBuffer = DoubleArray(totalSamples)

            for (note in notes) {
                val startSample = (SAMPLE_RATE * note.delayMs) / 1000
                val noteSamples = (SAMPLE_RATE * note.durationMs) / 1000
                val attackSamples = (SAMPLE_RATE * 6) / 1000 // crisp 6ms glass attack

                for (i in 0 until noteSamples) {
                    val idx = startSample + i
                    if (idx >= totalSamples) break
                    val tSec = i.toDouble() / SAMPLE_RATE
                    val attack = if (i < attackSamples) i.toDouble() / attackSamples.coerceAtLeast(1) else 1.0
                    val decay = exp(-5.2 * (i.toDouble() / noteSamples.coerceAtLeast(1)))
                    val fundamental = sin(2.0 * PI * note.freqHz * tSec)
                    val overtone = 0.24 * sin(2.0 * PI * note.harmonicHz * tSec)
                    mixBuffer[idx] += (fundamental + overtone) * attack * decay * note.gain
                }
            }

            val pcm = ShortArray(totalSamples) { i ->
                (mixBuffer[i].coerceIn(-0.95, 0.95) * Short.MAX_VALUE).toInt().toShort()
            }

            val minBufBytes = AudioTrack.getMinBufferSize(
                SAMPLE_RATE,
                AudioFormat.CHANNEL_OUT_MONO,
                AudioFormat.ENCODING_PCM_16BIT
            )
            if (minBufBytes <= 0) return

            val byteLen = pcm.size * 2
            val track = AudioTrack.Builder()
                .setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_ASSISTANCE_SONIFICATION)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                        .build()
                )
                .setAudioFormat(
                    AudioFormat.Builder()
                        .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                        .setSampleRate(SAMPLE_RATE)
                        .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                        .build()
                )
                .setBufferSizeInBytes(maxOf(minBufBytes, byteLen))
                .setTransferMode(AudioTrack.MODE_STATIC)
                .build()

            track.write(pcm, 0, pcm.size)
            track.play()
            Thread.sleep(totalMs.toLong() + 30L)
            runCatching {
                track.stop()
                track.release()
            }
        }.onFailure { err ->
            Log.d(TAG, "Audio cue skipped in current environment: ${err.message}")
        }
    }
}
