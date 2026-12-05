package com.example.core

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.sin

object TransponderFeedback {
    private val scope = CoroutineScope(Dispatchers.Default)

    /**
     * Triggers transponder crossing feedback:
     * 1. Clean ~1800 Hz, 140 ms sine/triangular beep ("Pii")
     * 2. Vibration pattern [0, 180, 70, 180]
     */
    fun triggerLapCross(context: Context) {
        playTone(frequencyHz = 1800.0, durationMs = 140, volume = 0.75)
        vibratePattern(context, longArrayOf(0L, 180L, 70L, 180L))
    }

    /**
     * Subtle voice confirmation tone (900 Hz, 60 ms) when recognizing a command.
     */
    fun triggerVoiceConfirm() {
        playTone(frequencyHz = 900.0, durationMs = 60, volume = 0.45)
    }

    private fun playTone(frequencyHz: Double, durationMs: Int, volume: Double) {
        scope.launch {
            try {
                val sampleRate = 44100
                val numSamples = (sampleRate * durationMs) / 1000
                val buffer = ShortArray(numSamples)
                for (i in 0 until numSamples) {
                    val angle = 2.0 * PI * i * frequencyHz / sampleRate
                    // Smooth fade-in/out envelope to prevent clicks
                    val env = when {
                        i < 220 -> i / 220.0
                        i > numSamples - 220 -> (numSamples - i) / 220.0
                        else -> 1.0
                    }.coerceIn(0.0, 1.0)
                    val sample = (sin(angle) * Short.MAX_VALUE * volume * env).toInt().toShort()
                    buffer[i] = sample
                }

                val minBuffer = AudioTrack.getMinBufferSize(
                    sampleRate,
                    AudioFormat.CHANNEL_OUT_MONO,
                    AudioFormat.ENCODING_PCM_16BIT
                )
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
                            .setSampleRate(sampleRate)
                            .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                            .build()
                    )
                    .setBufferSizeInBytes(maxOf(minBuffer, buffer.size * 2))
                    .setTransferMode(AudioTrack.MODE_STATIC)
                    .build()

                track.write(buffer, 0, buffer.size)
                track.play()
                kotlinx.coroutines.delay(durationMs.toLong() + 40L)
                track.stop()
                track.release()
            } catch (_: Throwable) {
                // Ignore audio errors on headless/emulator devices
            }
        }
    }

    private fun vibratePattern(context: Context, pattern: LongArray) {
        try {
            val vibrator = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                val mgr = context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager
                mgr?.defaultVibrator
            } else {
                @Suppress("DEPRECATION")
                context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
            } ?: return

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                vibrator.vibrate(VibrationEffect.createWaveform(pattern, -1))
            } else {
                @Suppress("DEPRECATION")
                vibrator.vibrate(pattern, -1)
            }
        } catch (_: Throwable) {
            // Ignore vibration failures if hardware vibrator absent
        }
    }
}
