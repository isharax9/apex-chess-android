package com.apexchess.app.ui.audio

import android.content.Context
import android.speech.tts.TextToSpeech
import java.util.Locale

/**
 * 100% Offline Android Text-to-Speech wrapper for live Coach commentary.
 * Gracefully no-ops if the device has no TTS engine installed and uses QUEUE_FLUSH
 * so rapid chess moves never pile up stale voice lines.
 */
class CoachVoiceSpeaker(context: Context) {

    @Volatile
    private var isReady: Boolean = false

    private var tts: TextToSpeech? = null

    init {
        runCatching {
            tts = TextToSpeech(context.applicationContext) { status ->
                if (status == TextToSpeech.SUCCESS) {
                    val engine = tts
                    if (engine != null) {
                        val langResult = engine.setLanguage(Locale.US)
                        engine.setSpeechRate(1.04f)
                        engine.setPitch(0.98f)
                        isReady = langResult != TextToSpeech.LANG_MISSING_DATA &&
                            langResult != TextToSpeech.LANG_NOT_SUPPORTED
                    }
                }
            }
        }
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
