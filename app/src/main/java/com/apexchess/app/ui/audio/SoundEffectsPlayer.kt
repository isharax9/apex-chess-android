package com.apexchess.app.ui.audio

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import com.apexchess.app.core.chess.ChessMove
import com.apexchess.app.core.chess.PieceType
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.cos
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
 * 44.1 kHz studio-grade procedural Staunton wood acoustic synthesizer + flagship LRA haptic engine.
 *
 * Every chess piece receives a physically modeled acoustic timbre (fundamental board-cavity resonance,
 * hardwood contact transient, and felt-base damping scaled by piece mass) paired tightly with
 * its corresponding piece signature in [ChessHapticsEngine].
 */
class SoundEffectsPlayer(private val context: Context) {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val sampleRate = 44100

    val haptics: ChessHapticsEngine = ChessHapticsEngine(context)

    private val pieceMoveSamples: Map<PieceType, ShortArray> by lazy {
        mapOf(
            // Light boxwood pawn — crisp, airy high-mid tock
            PieceType.PAWN to synthWoodPlacement(bodyHz = 288.0, cavityHz = 610.0, decay = 34.0, durationMs = 68, gain = 0.62, transientHz = 1850.0, transientGain = 0.24),
            // Sculpted knight — crisp mid-wood knock with subtle double resonance
            PieceType.KNIGHT to concatWithGap(
                synthWoodPlacement(bodyHz = 320.0, cavityHz = 680.0, decay = 48.0, durationMs = 28, gain = 0.26, transientHz = 1650.0, transientGain = 0.14),
                synthWoodPlacement(bodyHz = 236.0, cavityHz = 515.0, decay = 28.0, durationMs = 80, gain = 0.72, transientHz = 1720.0, transientGain = 0.30),
                gapMs = 26
            ),
            // Slender bishop — smooth, focused hardwood slide-click
            PieceType.BISHOP to synthWoodPlacement(bodyHz = 258.0, cavityHz = 560.0, decay = 30.0, durationMs = 76, gain = 0.66, transientHz = 1980.0, transientGain = 0.28),
            // Solid heavy rook — deep hollow wooden tower thunk
            PieceType.ROOK to synthWoodPlacement(bodyHz = 166.0, cavityHz = 368.0, decay = 23.0, durationMs = 96, gain = 0.80, transientHz = 1280.0, transientGain = 0.26),
            // Commanding queen — full-bodied rosewood strike with warm overtone
            PieceType.QUEEN to synthWoodPlacement(bodyHz = 184.0, cavityHz = 412.0, decay = 22.0, durationMs = 104, gain = 0.82, transientHz = 1560.0, transientGain = 0.32),
            // Heaviest weighted king — deepest solemn basswood thump
            PieceType.KING to synthWoodPlacement(bodyHz = 142.0, cavityHz = 315.0, decay = 20.0, durationMs = 112, gain = 0.85, transientHz = 1120.0, transientGain = 0.24)
        )
    }

    private val eventSamples: Map<ChessSound, ShortArray> by lazy {
        mapOf(
            ChessSound.MOVE to (pieceMoveSamples[PieceType.PAWN]
                ?: synthWoodPlacement(240.0, 520.0, 30.0, 75, 0.68, 1750.0, 0.26)),
            // Capture: sharp hardwood collision clack + weighted takedown thock
            ChessSound.CAPTURE to synthCaptureClack(),
            // Check: tense crystalline fifth harmonic + crisp strike
            ChessSound.CHECK to synthCheckAlert(),
            // Castle: King heavy thump + 62ms vault + Rook solid lock
            ChessSound.CASTLE to concatWithGap(
                synthWoodPlacement(bodyHz = 152.0, cavityHz = 340.0, decay = 25.0, durationMs = 74, gain = 0.72, transientHz = 1240.0, transientGain = 0.22),
                synthWoodPlacement(bodyHz = 178.0, cavityHz = 395.0, decay = 23.0, durationMs = 88, gain = 0.82, transientHz = 1420.0, transientGain = 0.30),
                gapMs = 60
            ),
            // Promotion: warm ascending major triad chime
            ChessSound.PROMOTE to synthChordArpeggio(doubleArrayOf(523.25, 659.25, 783.99, 1046.50), noteMs = 58, gain = 0.56),
            // Game end: rich resonant tonic cadence
            ChessSound.GAME_END to synthChordArpeggio(doubleArrayOf(392.0, 493.88, 587.33, 783.99), noteMs = 82, gain = 0.54),
            // Illegal: soft muffled felt bump
            ChessSound.ILLEGAL to synthWoodPlacement(bodyHz = 104.0, cavityHz = 195.0, decay = 22.0, durationMs = 90, gain = 0.44, transientHz = 420.0, transientGain = 0.10)
        )
    }

    /**
     * Full piece-aware move playback — triggers synchronized LRA piece haptics + 44.1 kHz wood acoustics.
     */
    fun playMove(
        pieceType: PieceType,
        move: ChessMove,
        isCheck: Boolean,
        isGameOver: Boolean,
        isVictory: Boolean? = null,
        soundEnabled: Boolean,
        hapticsEnabled: Boolean,
        hapticIntensity: HapticIntensity = HapticIntensity.PRO_CRISP
    ) {
        haptics.playMove(
            pieceType = pieceType,
            move = move,
            isCheck = isCheck,
            isGameOver = isGameOver,
            isVictory = isVictory,
            enabled = hapticsEnabled,
            intensity = hapticIntensity
        )
        if (!soundEnabled) return

        val pcm = when {
            isGameOver -> eventSamples[ChessSound.GAME_END]
            isCheck -> eventSamples[ChessSound.CHECK]
            move.promotion != null -> eventSamples[ChessSound.PROMOTE]
            move.isCastle -> eventSamples[ChessSound.CASTLE]
            move.isCapture -> eventSamples[ChessSound.CAPTURE]
            else -> pieceMoveSamples[pieceType] ?: eventSamples[ChessSound.MOVE]
        } ?: return

        playPcmAsync(pcm)
    }

    fun playPickup(
        pieceType: PieceType,
        hapticsEnabled: Boolean,
        hapticIntensity: HapticIntensity = HapticIntensity.PRO_CRISP
    ) {
        haptics.playPickup(pieceType, hapticsEnabled, hapticIntensity)
    }

    fun playDragHover(
        isCaptureTarget: Boolean,
        isLegalTarget: Boolean,
        hapticsEnabled: Boolean,
        hapticIntensity: HapticIntensity = HapticIntensity.PRO_CRISP
    ) {
        haptics.playDragHover(isCaptureTarget, isLegalTarget, hapticsEnabled, hapticIntensity)
    }

    /**
     * Preview any specific piece's tactile + acoustic signature (used in the Settings Haptics Studio).
     */
    fun previewPieceSignature(
        pieceType: PieceType,
        soundEnabled: Boolean,
        hapticsEnabled: Boolean,
        hapticIntensity: HapticIntensity
    ) {
        val dist = when (pieceType) {
            PieceType.ROOK -> 4
            PieceType.BISHOP -> 4
            PieceType.QUEEN -> 4
            else -> 1
        }
        if (hapticsEnabled) {
            haptics.playSignature(
                PieceHapticCatalog.moveSignature(pieceType, distanceSquares = dist),
                hapticIntensity
            )
        }
        if (soundEnabled) {
            pieceMoveSamples[pieceType]?.let { playPcmAsync(it) }
        }
    }

    fun previewEventSignature(
        signature: HapticSignature,
        sound: ChessSound,
        soundEnabled: Boolean,
        hapticsEnabled: Boolean,
        hapticIntensity: HapticIntensity
    ) {
        if (hapticsEnabled) {
            haptics.playSignature(signature, hapticIntensity)
        }
        if (soundEnabled) {
            eventSamples[sound]?.let { playPcmAsync(it) }
        }
    }

    /**
     * General event playback (puzzles, lessons, illegal moves, game end).
     */
    fun play(
        sound: ChessSound,
        soundEnabled: Boolean,
        hapticsEnabled: Boolean,
        pieceType: PieceType? = null,
        hapticIntensity: HapticIntensity = HapticIntensity.PRO_CRISP
    ) {
        if (hapticsEnabled) {
            val sig = when (sound) {
                ChessSound.MOVE -> PieceHapticCatalog.moveSignature(pieceType ?: PieceType.PAWN)
                ChessSound.CAPTURE -> PieceHapticCatalog.captureSignature(pieceType ?: PieceType.KNIGHT, PieceType.PAWN)
                ChessSound.CHECK -> PieceHapticCatalog.checkSignature()
                ChessSound.CASTLE -> PieceHapticCatalog.castleSignature()
                ChessSound.PROMOTE -> PieceHapticCatalog.promotionSignature()
                ChessSound.GAME_END -> PieceHapticCatalog.checkmateVictorySignature()
                ChessSound.ILLEGAL -> PieceHapticCatalog.illegalMoveSignature()
            }
            haptics.playSignature(sig, hapticIntensity)
        }
        if (!soundEnabled) return

        val pcm = if (sound == ChessSound.MOVE && pieceType != null) {
            pieceMoveSamples[pieceType] ?: eventSamples[sound]
        } else {
            eventSamples[sound]
        } ?: return

        playPcmAsync(pcm)
    }

    private fun playPcmAsync(pcm: ShortArray) {
        scope.launch {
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
                val durationMs = (pcm.size * 1000L) / sampleRate + 45L
                delay(durationMs)
                track.release()
            }
        }
    }

    /**
     * Physically modeled hardwood-on-board placement transient with deterministic micro-texture.
     */
    private fun synthWoodPlacement(
        bodyHz: Double,
        cavityHz: Double,
        decay: Double,
        durationMs: Int,
        gain: Double,
        transientHz: Double,
        transientGain: Double
    ): ShortArray {
        val count = (sampleRate * durationMs) / 1000
        val out = ShortArray(count)
        val attackSamples = (sampleRate * 0.0008).toInt().coerceAtLeast(1)
        var noiseSeed = (bodyHz * 997).toLong() xor 0x5DEECE66DL

        for (i in 0 until count) {
            val t = i.toDouble() / sampleRate
            val attack = if (i < attackSamples) {
                0.5 * (1.0 - cos(PI * i.toDouble() / attackSamples))
            } else 1.0

            // Coupled hardwood body + board cavity modes
            val bodyEnv = exp(-decay * t)
            val cavityEnv = exp(-(decay * 1.65) * t)
            val body = sin(2.0 * PI * bodyHz * t) * 0.64 * bodyEnv +
                sin(2.0 * PI * cavityHz * t) * 0.30 * cavityEnv +
                sin(2.0 * PI * (bodyHz * 3.12) * t) * 0.08 * exp(-(decay * 2.8) * t)

            // Crisp hardwood contact transient + deterministic LCG micro-noise (felt/wood grain)
            val transient = if (t < 0.012) {
                noiseSeed = (noiseSeed * 1103515245L + 12345L) and 0x7FFFFFFFL
                val white = (noiseSeed.toDouble() / 0x3FFFFFFF) - 1.0
                val clickTone = sin(2.0 * PI * transientHz * t) * 0.65 + white * 0.35
                clickTone * exp(-340.0 * t) * transientGain
            } else 0.0

            val sample = ((body + transient) * attack * gain).coerceIn(-0.98, 0.98)
            out[i] = (sample * Short.MAX_VALUE).toInt().toShort()
        }
        return out
    }

    private fun synthCaptureClack(): ShortArray {
        val snap = synthWoodPlacement(
            bodyHz = 310.0,
            cavityHz = 740.0,
            decay = 42.0,
            durationMs = 42,
            gain = 0.74,
            transientHz = 2350.0,
            transientGain = 0.48
        )
        val plant = synthWoodPlacement(
            bodyHz = 188.0,
            cavityHz = 430.0,
            decay = 24.0,
            durationMs = 92,
            gain = 0.88,
            transientHz = 1620.0,
            transientGain = 0.36
        )
        return concatWithGap(snap, plant, gapMs = 14)
    }

    private fun synthCheckAlert(): ShortArray {
        val strike = synthWoodPlacement(
            bodyHz = 210.0,
            cavityHz = 470.0,
            decay = 26.0,
            durationMs = 70,
            gain = 0.64,
            transientHz = 1750.0,
            transientGain = 0.28
        )
        val chime = synthChordArpeggio(doubleArrayOf(587.33, 880.0), noteMs = 65, gain = 0.48)
        return mixAligned(strike, chime)
    }

    private fun synthChordArpeggio(freqs: DoubleArray, noteMs: Int, gain: Double): ShortArray {
        val noteSamples = (sampleRate * noteMs) / 1000
        val tailSamples = (sampleRate * 160) / 1000
        val total = noteSamples * freqs.size + tailSamples
        val out = DoubleArray(total)
        val attackSamples = (sampleRate * 0.003).toInt().coerceAtLeast(1)

        freqs.forEachIndexed { idx, freq ->
            val start = idx * noteSamples
            val len = total - start
            for (j in 0 until len) {
                val t = j.toDouble() / sampleRate
                val attack = if (j < attackSamples) {
                    0.5 * (1.0 - cos(PI * j.toDouble() / attackSamples))
                } else 1.0
                val env = exp(-12.5 * t)
                val tone = sin(2.0 * PI * freq * t) * 0.78 +
                    sin(2.0 * PI * (freq * 2.0) * t) * 0.22 * exp(-20.0 * t)
                out[start + j] += tone * env * attack * (gain / 1.15)
            }
        }
        return ShortArray(total) { i ->
            (out[i].coerceIn(-0.96, 0.96) * Short.MAX_VALUE).toInt().toShort()
        }
    }

    private fun mixAligned(a: ShortArray, b: ShortArray): ShortArray {
        val len = maxOf(a.size, b.size)
        return ShortArray(len) { i ->
            val va = if (i < a.size) a[i].toInt() else 0
            val vb = if (i < b.size) b[i].toInt() else 0
            (va + vb).coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
        }
    }

    private fun concatWithGap(a: ShortArray, b: ShortArray, gapMs: Int): ShortArray {
        val gap = (sampleRate * gapMs) / 1000
        val out = ShortArray(a.size + gap + b.size)
        a.copyInto(out, 0)
        b.copyInto(out, a.size + gap)
        return out
    }
}
