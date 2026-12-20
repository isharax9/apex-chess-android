package com.apexchess.app.ui.audio

import android.content.Context
import android.speech.tts.TextToSpeech
import android.speech.tts.Voice
import java.util.Locale

data class CoachVoiceOption(
    val voiceId: String,
    val displayLabel: String
)

/**
 * 100% Offline Android Text-to-Speech wrapper for live Coach commentary
 * with customizable voice selection, speech speed, pitch, and instant preview.
 */
class CoachVoiceSpeaker(context: Context) {

    @Volatile
    private var isReady: Boolean = false

    private var tts: TextToSpeech? = null
    private var configuredVoiceId: String = ""
    private var configuredRate: Float = 1.00f
    private var configuredPitch: Float = 0.96f

    init {
        runCatching {
            tts = TextToSpeech(context.applicationContext) { status ->
                if (status == TextToSpeech.SUCCESS) {
                    val engine = tts
                    if (engine != null) {
                        val langResult = engine.setLanguage(Locale.US)
                        isReady = langResult != TextToSpeech.LANG_MISSING_DATA &&
                            langResult != TextToSpeech.LANG_NOT_SUPPORTED
                        applyInternal(configuredVoiceId, configuredRate, configuredPitch)
                    }
                }
            }
        }
    }

    fun applyConfig(voiceName: String, rate: Float, pitch: Float) {
        configuredVoiceId = voiceName
        configuredRate = rate.coerceIn(0.70f, 1.40f)
        configuredPitch = pitch.coerceIn(0.70f, 1.35f)
        if (isReady) {
            applyInternal(configuredVoiceId, configuredRate, configuredPitch)
        }
    }

    private fun applyInternal(voiceName: String, rate: Float, pitch: Float) {
        val engine = tts ?: return
        runCatching {
            engine.setSpeechRate(rate)
            engine.setPitch(pitch)
            if (voiceName.isNotBlank()) {
                val match = engine.voices?.firstOrNull { it.name == voiceName }
                if (match != null) {
                    engine.voice = match
                }
            } else {
                engine.setLanguage(Locale.US)
            }
        }
    }

    /**
     * Lists offline English voices installed on this Android device with human-friendly labels.
     */
    fun availableEnglishVoices(): List<CoachVoiceOption> {
        val out = mutableListOf(CoachVoiceOption("", "System Default"))
        val engine = tts ?: return out
        if (!isReady) return out
        val voices: List<Voice> = runCatching {
            engine.voices
                ?.filter { v ->
                    v.locale.language.equals("en", ignoreCase = true) && !v.isNetworkConnectionRequired
                }
                ?.sortedWith(compareBy<Voice> { it.locale.country }.thenBy { it.name })
                ?.take(8)
                .orEmpty()
        }.getOrDefault(emptyList())

        voices.forEachIndexed { idx, v ->
            val region = when (v.locale.country.uppercase()) {
                "US" -> "US"
                "GB" -> "UK"
                "AU" -> "AU"
                "IN" -> "IN"
                else -> v.locale.country.ifBlank { "EN" }
            }
            val qualityTag = if (v.quality >= Voice.QUALITY_HIGH) "HD" else "Lite"
            out.add(CoachVoiceOption(v.name, "Voice ${idx + 1} ($region · $qualityTag)"))
        }
        return out
    }

    fun testVoice(voiceName: String, rate: Float, pitch: Float) {
        applyConfig(voiceName, rate, pitch)
        speak("Great move! Controlling the center opens strong lines for your pieces.", enabled = true)
    }

    fun speak(text: String, enabled: Boolean) {
        if (!enabled || !isReady || text.isBlank()) return
        val clean = text
            .replace("♔", "King ")
            .replace("♕", "Queen ")
            .replace("♖", "Rook ")
            .replace("♗", "Bishop ")
            .replace("♘", "Knight ")
            .replace("♙", "")
            .replace("#", " checkmate")
            .replace("+", " check")
            .trim()
        runCatching {
            tts?.speak(clean, TextToSpeech.QUEUE_FLUSH, null, "coach_${System.nanoTime()}")
        }
    }

    fun stop() {
        runCatching { tts?.stop() }
    }

    fun shutdown() {
        isReady = false
        runCatching {
            tts?.stop()
            tts?.shutdown()
        }
        tts = null
    }
}
