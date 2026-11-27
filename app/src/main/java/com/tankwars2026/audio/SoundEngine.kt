package com.tankwars2026.audio

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import java.util.concurrent.Executors
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin
import kotlin.random.Random

/**
 * Zero-asset procedural PCM sound synthesizer for crisp modern arcade sound effects.
 */
class SoundEngine {
    @Volatile
    var enabled: Boolean = true

    private val executor = Executors.newSingleThreadExecutor()
    private val sampleRate = 22050

    fun playFire(isHeavy: Boolean = false) {
        if (!enabled) return
        executor.execute {
            val durSec = if (isHeavy) 0.28f else 0.19f
            val n = (sampleRate * durSec).toInt()
            val pcm = ShortArray(n)
            val startFreq = if (isHeavy) 160.0 else 220.0
            for (i in 0 until n) {
                val t = i.toFloat() / sampleRate
                val env = exp(-t * if (isHeavy) 10.0 else 15.0)
                val freq = startFreq * exp(-t * 8.0) + 42.0
                val thump = sin(2.0 * PI * freq * t)
                val noise = (Random.nextDouble() * 2.0 - 1.0) * 0.45
                val sample = ((thump * 0.75 + noise) * env * 22000.0).toInt().coerceIn(-32767, 32767)
                pcm[i] = sample.toShort()
            }
            playPcm(pcm)
        }
    }

    fun playExplosion(isNuke: Boolean = false) {
        if (!enabled) return
        executor.execute {
            val durSec = if (isNuke) 0.75f else 0.40f
            val n = (sampleRate * durSec).toInt()
            val pcm = ShortArray(n)
            var lp = 0.0
            for (i in 0 until n) {
                val t = i.toFloat() / sampleRate
                val env = exp(-t * if (isNuke) 3.4 else 6.8)
                val white = Random.nextDouble() * 2.0 - 1.0
                lp = lp * 0.86 + white * 0.14
                val sub = sin(2.0 * PI * (if (isNuke) 48.0 else 72.0) * t)
                val sample = ((lp * 1.4 + sub * 0.55) * env * 26000.0).toInt().coerceIn(-32767, 32767)
                pcm[i] = sample.toShort()
            }
            playPcm(pcm)
        }
    }

    fun playClick() {
        if (!enabled) return
        executor.execute {
            val n = (sampleRate * 0.045f).toInt()
            val pcm = ShortArray(n)
            for (i in 0 until n) {
                val t = i.toFloat() / sampleRate
                val env = exp(-t * 70.0)
                val sample = (sin(2.0 * PI * 920.0 * t) * env * 12000.0).toInt().coerceIn(-32767, 32767)
                pcm[i] = sample.toShort()
            }
            playPcm(pcm)
        }
    }

    private fun playPcm(pcm: ShortArray) {
        try {
            val track = AudioTrack.Builder()
                .setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_GAME)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                        .build()
                )
                .setAudioFormat(
                    AudioFormat.Builder()
                        .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                        .setSampleRate(sampleRate)
                        .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                        .build()
                )
                .setBufferSizeInBytes(pcm.size * 2)
                .setTransferMode(AudioTrack.MODE_STATIC)
                .build()
            track.write(pcm, 0, pcm.size)
            track.play()
            Thread.sleep(((pcm.size.toFloat() / sampleRate) * 1000f).toLong() + 20L)
            track.release()
        } catch (_: Throwable) {
            // Safe no-op on devices without audio output
        }
    }

    fun release() {
        executor.shutdownNow()
    }
}
