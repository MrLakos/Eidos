package com.example.engine

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import com.example.model.EidosSettings
import java.util.concurrent.Executors
import kotlin.math.PI
import kotlin.math.sin

/**
 * Tactile and acoustic dialogue controller (§11).
 * Synthesizes warm, resonant glass-like chimes via AudioTrack and crisp subtle haptic patterns
 * so every target entry, rhythmic hold step, success, and retry feels responsive and alive.
 */
class FeedbackController(context: Context) {

    private val appContext = context.applicationContext
    private val audioExecutor = Executors.newSingleThreadExecutor()

    private val vibrator: Vibrator? = try {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val vm = appContext.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager
            vm?.defaultVibrator
        } else {
            @Suppress("DEPRECATION")
            appContext.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
        }
    } catch (_: Throwable) {
        null
    }

    fun playConceptAppear(conceptHz: Float, settings: EidosSettings) {
        if (!settings.soundEnabled || settings.soundVolume <= 0.01f) return
        val freq = if (settings.conceptSoundMarkerEnabled) conceptHz else 440f
        playToneAsync(
            frequencies = listOf(freq),
            durationMs = 135,
            volume = settings.soundVolume * 0.34f
        )
    }

    fun playTargetEnter(conceptHz: Float, settings: EidosSettings) {
        if (settings.soundEnabled && settings.soundVolume > 0.01f) {
            val base = if (settings.conceptSoundMarkerEnabled) conceptHz * 1.12f else 520f
            playToneAsync(
                frequencies = listOf(base),
                durationMs = 68,
                volume = settings.soundVolume * 0.24f
            )
        }
        vibrateShort(settings, durationMs = 10, amplitude = 55)
    }

    fun playHoldRhythmTick(step: Int, conceptHz: Float, settings: EidosSettings) {
        if (settings.soundEnabled && settings.soundVolume > 0.01f) {
            val ratio = if (step == 1) 1.25f else 1.5f
            val base = if (settings.conceptSoundMarkerEnabled) conceptHz * ratio else 480f * ratio
            playToneAsync(
                frequencies = listOf(base),
                durationMs = 75,
                volume = settings.soundVolume * 0.24f
            )
        }
        vibrateShort(settings, durationMs = 8, amplitude = 48)
    }

    fun playSuccess(conceptHz: Float, settings: EidosSettings) {
        if (settings.soundEnabled && settings.soundVolume > 0.01f) {
            // Warm ascending harmonic triad tailored slightly to concept pitch
            val root = if (settings.conceptSoundMarkerEnabled) {
                conceptHz.coerceIn(320f, 520f)
            } else {
                440f
            }
            playToneAsync(
                frequencies = listOf(root, root * 1.25f, root * 1.5f),
                durationMs = 185,
                volume = settings.soundVolume * 0.48f,
                staggerMs = 58
            )
        }
        vibrateWaveform(
            settings = settings,
            timings = longArrayOf(0, 20, 42, 32),
            amplitudes = intArrayOf(0, 88, 0, 130)
        )
    }

    fun playError(settings: EidosSettings) {
        if (settings.soundEnabled && settings.soundVolume > 0.01f) {
            playToneAsync(
                frequencies = listOf(246.9f, 207.6f),
                durationMs = 135,
                volume = settings.soundVolume * 0.34f,
                staggerMs = 68
            )
        }
        vibrateShort(settings, durationMs = 20, amplitude = 62)
    }

    fun playCalibrated(settings: EidosSettings) {
        if (settings.soundEnabled && settings.soundVolume > 0.01f) {
            playToneAsync(
                frequencies = listOf(440f, 554.37f, 659.25f),
                durationMs = 125,
                volume = settings.soundVolume * 0.36f,
                staggerMs = 45
            )
        }
        vibrateWaveform(
            settings = settings,
            timings = longArrayOf(0, 14, 36, 20),
            amplitudes = intArrayOf(0, 65, 0, 100)
        )
    }

    private fun vibrateShort(settings: EidosSettings, durationMs: Long, amplitude: Int) {
        if (!settings.vibrationEnabled) return
        val v = vibrator ?: return
        if (!v.hasVibrator()) return
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                v.vibrate(VibrationEffect.createOneShot(durationMs, amplitude.coerceIn(1, 255)))
            } else {
                @Suppress("DEPRECATION")
                v.vibrate(durationMs)
            }
        } catch (_: Throwable) {
            // Gracefully ignore on devices without haptic hardware
        }
    }

    private fun vibrateWaveform(settings: EidosSettings, timings: LongArray, amplitudes: IntArray) {
        if (!settings.vibrationEnabled) return
        val v = vibrator ?: return
        if (!v.hasVibrator()) return
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                v.vibrate(VibrationEffect.createWaveform(timings, amplitudes, -1))
            } else {
                @Suppress("DEPRECATION")
                v.vibrate(28L)
            }
        } catch (_: Throwable) {
            // Gracefully ignore
        }
    }

    private fun playToneAsync(
        frequencies: List<Float>,
        durationMs: Int,
        volume: Float,
        staggerMs: Int = 0
    ) {
        audioExecutor.execute {
            runCatching {
                val sampleRate = 22050
                val totalMs = durationMs + staggerMs * (frequencies.size - 1)
                val totalSamples = (sampleRate * totalMs) / 1000
                if (totalSamples <= 0) return@runCatching

                val pcm = ShortArray(totalSamples)
                val noteSamples = (sampleRate * durationMs) / 1000
                val staggerSamples = (sampleRate * staggerMs) / 1000
                val ampScale = (Short.MAX_VALUE * volume.coerceIn(0f, 0.72f)) /
                    frequencies.size.coerceAtLeast(1)

                frequencies.forEachIndexed { noteIdx, freq ->
                    val start = noteIdx * staggerSamples
                    val end = (start + noteSamples).coerceAtMost(totalSamples)
                    val len = (end - start).coerceAtLeast(1)
                    for (i in start until end) {
                        val local = (i - start).toFloat() / len.toFloat()
                        val env = when {
                            local < 0.09f -> local / 0.09f
                            else -> ((1f - local) / 0.91f).let { it * it }
                        }
                        val t = (i - start).toDouble() / sampleRate.toDouble()
                        // Warm glass-chime timbre: fundamental + gentle 2nd & 3rd overtone
                        val wave = sin(2.0 * PI * freq * t) * 0.78 +
                            sin(4.0 * PI * freq * t) * 0.16 +
                            sin(6.0 * PI * freq * t) * 0.06
                        val sample = (pcm[i].toInt() + (wave * env * ampScale).toInt())
                            .coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt())
                        pcm[i] = sample.toShort()
                    }
                }

                val minBuf = AudioTrack.getMinBufferSize(
                    sampleRate,
                    AudioFormat.CHANNEL_OUT_MONO,
                    AudioFormat.ENCODING_PCM_16BIT
                )
                val bufferBytes = maxOf(minBuf, pcm.size * 2)

                val track = AudioTrack.Builder()
                    .setAudioAttributes(
                        AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_GAME)
                            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                            .build()
                    )
                    .setAudioFormat(
                        AudioFormat.Builder()
                            .setSampleRate(sampleRate)
                            .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                            .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                            .build()
                    )
                    .setTransferMode(AudioTrack.MODE_STATIC)
                    .setBufferSizeInBytes(bufferBytes)
                    .build()

                track.write(pcm, 0, pcm.size)
                track.play()
                Thread.sleep((totalMs + 30).toLong())
                track.stop()
                track.release()
            }
        }
    }

    fun release() {
        audioExecutor.shutdownNow()
    }
}
