package com.trillai.trillestradio.audio

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin

/**
 * Lightweight synthesized futuristic SFX for splash movements, cursive reveals, and cuff bounces.
 * Uses in-memory PCM AudioTrack synthesis (zero external media files, respects mute state).
 */
class SplashSoundEffects(
    private val scope: CoroutineScope,
) {
    @Volatile
    var isMuted: Boolean = false

    @Volatile
    private var lastBounceMs: Long = 0L

    fun playWhoosh() {
        if (isMuted) return
        playSweep(startHz = 220.0, endHz = 760.0, durationMs = 260, gain = 0.16)
    }

    fun playChime() {
        if (isMuted) return
        scope.launch(Dispatchers.Default) {
            playToneBurst(doubleArrayOf(523.25, 659.25, 783.99, 1046.5), stepMs = 85, gain = 0.14)
        }
    }

    fun playCuffBounce() {
        if (isMuted) return
        val now = System.currentTimeMillis()
        if (now - lastBounceMs < 450L) return
        lastBounceMs = now
        playSweep(startHz = 1480.0, endHz = 920.0, durationMs = 75, gain = 0.08)
    }

    fun playLockout() {
        if (isMuted) return
        playSweep(startHz = 320.0, endHz = 110.0, durationMs = 420, gain = 0.22)
    }

    fun playClick() {
        if (isMuted) return
        playSweep(startHz = 980.0, endHz = 520.0, durationMs = 55, gain = 0.10)
    }

    private fun playSweep(startHz: Double, endHz: Double, durationMs: Int, gain: Double) {
        scope.launch(Dispatchers.Default) {
            runCatching {
                val sampleRate = 22_050
                val sampleCount = (sampleRate * durationMs) / 1000
                val pcm = ShortArray(sampleCount)
                var phase = 0.0
                for (i in 0 until sampleCount) {
                    val t = i.toDouble() / sampleCount.toDouble()
                    val freq = startHz + (endHz - startHz) * t
                    val env = sin(t * PI) * exp(-1.8 * t)
                    phase += (2.0 * PI * freq) / sampleRate
                    val sample = (sin(phase) * env * gain * Short.MAX_VALUE).toInt()
                    pcm[i] = sample.coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
                }
                writeAndPlayPcm(pcm, sampleRate)
            }
        }
    }

    private fun playToneBurst(notesHz: DoubleArray, stepMs: Int, gain: Double) {
        runCatching {
            val sampleRate = 22_050
            val stepSamples = (sampleRate * stepMs) / 1000
            val tailSamples = (sampleRate * 180) / 1000
            val total = notesHz.size * stepSamples + tailSamples
            val pcm = ShortArray(total)
            notesHz.forEachIndexed { idx, hz ->
                val start = idx * stepSamples
                val len = if (idx == notesHz.lastIndex) stepSamples + tailSamples else stepSamples * 2
                for (i in 0 until len) {
                    val outIdx = start + i
                    if (outIdx >= total) break
                    val t = i.toDouble() / len.toDouble()
                    val env = sin(t.coerceAtMost(0.2) / 0.2 * (PI / 2.0)) * exp(-3.5 * t)
                    val s = sin(2.0 * PI * hz * i / sampleRate) * env * gain * Short.MAX_VALUE
                    val mixed = pcm[outIdx].toInt() + s.toInt()
                    pcm[outIdx] = mixed.coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
                }
            }
            writeAndPlayPcm(pcm, sampleRate)
        }
    }

    private fun writeAndPlayPcm(pcm: ShortArray, sampleRate: Int) {
        val byteLen = pcm.size * 2
        val track = AudioTrack.Builder()
            .setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_ASSISTANCE_SONIFICATION)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                    .build(),
            )
            .setAudioFormat(
                AudioFormat.Builder()
                    .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                    .setSampleRate(sampleRate)
                    .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                    .build(),
            )
            .setBufferSizeInBytes(byteLen.coerceAtLeast(AudioTrack.getMinBufferSize(sampleRate, AudioFormat.CHANNEL_OUT_MONO, AudioFormat.ENCODING_PCM_16BIT)))
            .setTransferMode(AudioTrack.MODE_STATIC)
            .build()
        try {
            track.write(pcm, 0, pcm.size)
            track.play()
            Thread.sleep(((pcm.size.toLong() * 1000L) / sampleRate) + 40L)
        } finally {
            runCatching {
                track.stop()
                track.release()
            }
        }
    }
}
