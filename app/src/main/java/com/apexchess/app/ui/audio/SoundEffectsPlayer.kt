package com.apexchess.app.ui.audio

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
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin

enum class ChessSound {
    MOVE,
    CAPTURE,
    CHECK,
    CASTLE,
    PROMOTE,
    GAME_END,
    ILLEGAL
}

/**
 * Zero-asset procedural chess sound synthesizer & tactile haptics engine.
 * Synthesizes crisp wooden move thocks, capture snaps, check pings, and chords in PCM memory.
 */
class SoundEffectsPlayer(private val context: Context) {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val sampleRate = 22050

    private val samples: Map<ChessSound, ShortArray> by lazy {
        mapOf(
            ChessSound.MOVE to synthThock(baseFreq = 190.0, decay = 26.0, durationMs = 75, gain = 0.65),
            ChessSound.CAPTURE to synthThock(baseFreq = 290.0, decay = 22.0, durationMs = 95, gain = 0.85, click = true),
            ChessSound.CHECK to synthTonePair(f1 = 587.3, f2 = 880.0, durationMs = 150, gain = 0.55),
            ChessSound.CASTLE to concatWithGap(
                synthThock(185.0, 28.0, 65, 0.6),
                synthThock(215.0, 26.0, 70, 0.65),
                gapMs = 55
            ),
            ChessSound.PROMOTE to synthTonePair(f1 = 523.25, f2 = 1046.5, durationMs = 200, gain = 0.55),
            ChessSound.GAME_END to synthTonePair(f1 = 392.0, f2 = 523.25, durationMs = 280, gain = 0.5),
            ChessSound.ILLEGAL to synthThock(baseFreq = 110.0, decay = 18.0, durationMs = 90, gain = 0.4)
        )
    }

    fun play(sound: ChessSound, soundEnabled: Boolean, hapticsEnabled: Boolean) {
        if (hapticsEnabled) {
            triggerHaptic(sound)
        }
        if (!soundEnabled) return

        scope.launch {
            val pcm = samples[sound] ?: return@launch
            runCatching {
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
                    .setBufferSizeInBytes(pcm.size * 2)
                    .setTransferMode(AudioTrack.MODE_STATIC)
                    .build()
                track.write(pcm, 0, pcm.size)
                track.play()
                val durationMs = (pcm.size * 1000L) / sampleRate + 40L
                kotlinx.coroutines.delay(durationMs)
                track.release()
            }
        }
    }

    private fun triggerHaptic(sound: ChessSound) {
        runCatching {
            val vibrator = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                (context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager)?.defaultVibrator
            } else {
                @Suppress("DEPRECATION")
                context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
            } ?: return

            val duration = when (sound) {
                ChessSound.CAPTURE, ChessSound.CHECK -> 22L
                ChessSound.GAME_END -> 45L
                else -> 12L
            }
            val amp = when (sound) {
                ChessSound.CAPTURE, ChessSound.CHECK -> 150
                ChessSound.GAME_END -> 200
                else -> 75
            }
            vibrator.vibrate(VibrationEffect.createOneShot(duration, amp))
        }
    }

    private fun synthThock(
        baseFreq: Double,
        decay: Double,
        durationMs: Int,
        gain: Double,
        click: Boolean = false
    ): ShortArray {
        val count = (sampleRate * durationMs) / 1000
        val out = ShortArray(count)
        for (i in 0 until count) {
            val t = i.toDouble() / sampleRate
            val env = exp(-decay * t)
            val body = sin(2.0 * PI * baseFreq * t) * 0.7 +
                sin(2.0 * PI * (baseFreq * 2.15) * t) * 0.3
            val transient = if (click && t < 0.008) sin(2.0 * PI * 1450.0 * t) * exp(-250.0 * t) * 0.6 else 0.0
            val v = ((body + transient) * env * gain).coerceIn(-1.0, 1.0)
            out[i] = (v * Short.MAX_VALUE).toInt().toShort()
        }
        return out
    }

    private fun synthTonePair(f1: Double, f2: Double, durationMs: Int, gain: Double): ShortArray {
        val count = (sampleRate * durationMs) / 1000
        val out = ShortArray(count)
        val half = count / 2
        for (i in 0 until count) {
            val t = i.toDouble() / sampleRate
            val freq = if (i < half) f1 else f2
            val localT = (if (i < half) i else (i - half)).toDouble() / sampleRate
            val env = exp(-14.0 * localT)
            val v = (sin(2.0 * PI * freq * t) * env * gain).coerceIn(-1.0, 1.0)
            out[i] = (v * Short.MAX_VALUE).toInt().toShort()
        }
        return out
    }

    private fun concatWithGap(a: ShortArray, b: ShortArray, gapMs: Int): ShortArray {
        val gap = (sampleRate * gapMs) / 1000
        val out = ShortArray(a.size + gap + b.size)
        a.copyInto(out, 0)
        b.copyInto(out, a.size + gap)
        return out
    }
}
