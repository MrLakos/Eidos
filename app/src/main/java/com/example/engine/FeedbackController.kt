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
 * Generates clean, short, non-fatiguing synthesized audio tones via AudioTrack
 * and subtle haptic confirmation pulses via Vibrator / VibratorManager (§11).
 * No background music, no sharp jarring noises.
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
            volume = settings.soundVolume * 0.36f
        )
    }

    fun playSuccess(settings: EidosSettings) {
        if (settings.soundEnabled && settings.soundVolume > 0.01f) {
            playToneAsync(
                frequencies = listOf(523.25f, 659.25f),
                durationMs = 150,
                volume = settings.soundVolume * 0.44f,
                staggerMs = 65
            )
        }
        vibrateShort(settings, durationMs = 26, amplitude = 95)
    }

    fun playError(settings: EidosSettings) {
        if (settings.soundEnabled && settings.soundVolume > 0.01f) {
            playToneAsync(
                frequencies = listOf(246.9f, 207.6f),
                durationMs = 130,
                volume = settings.soundVolume * 0.34f,
                staggerMs = 70
            )
        }
        vibrateShort(settings, durationMs = 18, amplitude = 55)
    }

    fun playCalibrated(settings: EidosSettings) {
        if (settings.soundEnabled && settings.soundVolume > 0.01f) {
            playToneAsync(
                frequencies = listOf(440f, 554.37f),
                durationMs = 110,
                volume = settings.soundVolume * 0.32f,
                staggerMs = 55
            )
        }
        vibrateShort(settings, durationMs = 20, amplitude = 75)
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
            // Gracefully ignore on devices/emulators without haptic hardware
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
                val ampScale = (Short.MAX_VALUE * volume.coerceIn(0f, 0.7f)) / frequencies.size.coerceAtLeast(1)

                frequencies.forEachIndexed { noteIdx, freq ->
                    val start = noteIdx * staggerSamples
                    val end = (start + noteSamples).coerceAtMost(totalSamples)
                    val len = (end - start).coerceAtLeast(1)
                    for (i in start until end) {
                        val local = (i - start).toFloat() / len.toFloat()
                        // Smooth raised-sine attack/release envelope to eliminate clicks
                        val env = when {
                            local < 0.12f -> local / 0.12f
                            else -> ((1f - local) / 0.88f).let { it * it }
                        }
                        val t = (i - start).toDouble() / sampleRate.toDouble()
                        // Pure sine + gentle second harmonic for warm glass-like tone
                        val wave = sin(2.0 * PI * freq * t) * 0.85 + sin(4.0 * PI * freq * t) * 0.15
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
                Thread.sleep((totalMs + 35).toLong())
                track.stop()
                track.release()
            }
        }
    }

    fun release() {
        audioExecutor.shutdownNow()
    }
}
