package com.apexchess.app.ui.audio

import android.util.Log
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.apexchess.app.core.chess.PieceType
import kotlinx.coroutines.delay
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class S26UltraHardwareAudioHapticsTest {

    @Test
    fun verifyFlagshipLraHapticsAndPieceCompositionsOnHardware() = runBlocking {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val haptics = ChessHapticsEngine(context)
        val profile = haptics.hardwareProfile
        Log.i("ApexHardwareTest", "HapticHardwareProfile: $profile")

        assertTrue("Device must report vibrator", profile.hasVibrator)
        assertTrue("Device must support amplitude control", profile.hasAmplitudeControl)
        assertTrue("Flagship device should support LRA primitives", profile.supportedPrimitiveCount >= 6)

        // Fire distinct piece signatures sequentially so VibratorManagerService records every composition
        for (piece in PieceType.entries) {
            haptics.playSignature(PieceHapticCatalog.moveSignature(piece, distanceSquares = 4), HapticIntensity.PRO_CRISP)
            delay(180L)
        }
        haptics.playSignature(PieceHapticCatalog.castleSignature(isQueenside = false), HapticIntensity.PRO_CRISP)
        delay(220L)
        haptics.playSignature(PieceHapticCatalog.checkmateVictorySignature(), HapticIntensity.PRO_CRISP)
        delay(260L)
    }

    @Test
    fun verifyNativePhoneTtsEngineAndVoiceDiscoveryOnHardware() = runBlocking {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val speaker = CoachVoiceSpeaker(context)

        // Wait up to 6 seconds for async TextToSpeech engine bind (Samsung TTS / Google Speech)
        var waitedMs = 0L
        while (!speaker.isTtsReady.value && waitedMs < 6000L) {
            delay(150L)
            waitedMs += 150L
        }

        val engines = speaker.availableEngines.value
        val voices = speaker.availableVoices.value
        val activeEngine = speaker.activeEngineLabel.value

        Log.i("ApexHardwareTest", "TTS Ready=${speaker.isTtsReady.value} ActiveEngine=$activeEngine")
        Log.i("ApexHardwareTest", "Discovered Engines (${engines.size}): ${engines.joinToString { "${it.displayLabel}[${it.packageName}]" }}")
        Log.i("ApexHardwareTest", "Discovered Voices (${voices.size}): ${voices.joinToString { "${it.displayLabel}[${it.voiceId}]" }}")

        assertTrue("Native phone TTS engine must initialize", speaker.isTtsReady.value)
        assertTrue("Must discover at least one installed TTS engine", engines.size >= 2)
        assertTrue("Must discover installed offline device voices", voices.size >= 2)

        speaker.shutdown()
    }
}
