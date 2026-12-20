package com.apexchess.app.ui.audio

import android.content.Context
import android.content.Intent
import android.media.AudioAttributes
import android.speech.tts.TextToSpeech
import android.speech.tts.Voice
import android.util.Log
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.Locale

data class TtsEngineOption(
    val packageName: String, // "" = Phone's Built-in Default Engine
    val displayLabel: String
)

data class CoachVoiceOption(
    val voiceId: String, // "" = Phone's Natural Default Voice
    val displayLabel: String,
    val regionTag: String = "",
    val isHighQuality: Boolean = true
)

/**
 * Native On-Device Android Text-to-Speech controller.
 *
 * Uses the phone's inbuilt neural TTS engine (e.g., Samsung TTS `com.samsung.SMT` on Galaxy S26 Ultra
 * or Google Speech Services `com.google.android.tts`) with reactive engine & voice discovery,
 * natural voice preservation (zero artificial pitch warp in Phone Natural mode), and clean chess speech formatting.
 */
class CoachVoiceSpeaker(context: Context) {

    private val appContext = context.applicationContext

    @Volatile
    private var isReady: Boolean = false

    @Volatile
    private var tts: TextToSpeech? = null

    private var activeEnginePackage: String = ""
    private var configuredVoiceId: String = ""
    private var configuredRate: Float = 1.00f
    private var configuredPitch: Float = 1.00f

    private val _isTtsReady = MutableStateFlow(false)
    val isTtsReady: StateFlow<Boolean> = _isTtsReady.asStateFlow()

    private val _activeEngineLabel = MutableStateFlow("Phone Built-in TTS")
    val activeEngineLabel: StateFlow<String> = _activeEngineLabel.asStateFlow()

    private val _availableEngines = MutableStateFlow<List<TtsEngineOption>>(
        listOf(TtsEngineOption("", "Phone Default"))
    )
    val availableEngines: StateFlow<List<TtsEngineOption>> = _availableEngines.asStateFlow()

    private val _availableVoices = MutableStateFlow<List<CoachVoiceOption>>(
        listOf(CoachVoiceOption("", "Phone Natural Default"))
    )
    val availableVoices: StateFlow<List<CoachVoiceOption>> = _availableVoices.asStateFlow()

    init {
        initializeEngine(enginePackage = "")
    }

    @Synchronized
    private fun initializeEngine(enginePackage: String) {
        isReady = false
        _isTtsReady.value = false
        runCatching {
            tts?.stop()
            tts?.shutdown()
        }
        tts = null
        activeEnginePackage = enginePackage

        val listener = TextToSpeech.OnInitListener { status ->
            if (status == TextToSpeech.SUCCESS) {
                val engine = tts ?: return@OnInitListener
                runCatching {
                    engine.setAudioAttributes(
                        AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_ASSISTANT)
                            .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                            .build()
                    )
                }

                // Prefer keeping the phone's default voice if it's already English;
                // otherwise fall back cleanly to US/UK English.
                val defaultVoice = runCatching { engine.defaultVoice }.getOrNull()
                val defaultIsEnglish = defaultVoice?.locale?.language?.equals("en", ignoreCase = true) == true
                val langOk = if (defaultIsEnglish) {
                    true
                } else {
                    val res = runCatching { engine.setLanguage(Locale.US) }
                        .getOrDefault(TextToSpeech.LANG_NOT_SUPPORTED)
                    res != TextToSpeech.LANG_MISSING_DATA && res != TextToSpeech.LANG_NOT_SUPPORTED
                }

                isReady = langOk
                _isTtsReady.value = langOk
                refreshDiscoveryState(engine)
                if (langOk) {
                    applyInternal(configuredVoiceId, configuredRate, configuredPitch)
                }
            }
        }

        runCatching {
            tts = if (enginePackage.isNotBlank()) {
                TextToSpeech(appContext, listener, enginePackage)
            } else {
                TextToSpeech(appContext, listener)
            }
        }
    }

    private fun refreshDiscoveryState(engine: TextToSpeech) {
        // 1. Discover installed mobile TTS engines (Samsung TTS, Google Speech, etc.)
        val enginesList = mutableListOf(TtsEngineOption("", "Phone Default"))
        val rawEngines = runCatching { engine.engines.orEmpty() }.getOrDefault(emptyList())
        val systemDefaultPkg = runCatching { engine.defaultEngine }.getOrNull().orEmpty()

        for (info in rawEngines) {
            val pkg = info.name ?: continue
            val friendly = friendlyEngineName(pkg, info.label)
            val suffix = if (pkg == systemDefaultPkg) " (Default)" else ""
            enginesList.add(TtsEngineOption(pkg, "$friendly$suffix"))
        }
        _availableEngines.value = enginesList.distinctBy { it.packageName }

        val resolvedPkg = activeEnginePackage.ifBlank { systemDefaultPkg }
        val resolvedInfo = rawEngines.firstOrNull { it.name == resolvedPkg }
        _activeEngineLabel.value = friendlyEngineName(resolvedPkg, resolvedInfo?.label)

        // 2. Discover ONLY genuinely installed offline English voices (filter out `notInstalled`
        // catalog placeholders that silently fall back to the default voice and sound identical!)
        val voiceOptions = mutableListOf(
            CoachVoiceOption(
                voiceId = "",
                displayLabel = "Phone Natural Default",
                regionTag = "Auto",
                isHighQuality = true
            )
        )
        val defaultVoiceName = runCatching { engine.defaultVoice?.name }.getOrNull().orEmpty()
        val allEnglishVoices: List<Voice> = runCatching {
            engine.voices
                ?.filter { v -> v.locale.language.equals("en", ignoreCase = true) }
                .orEmpty()
        }.getOrDefault(emptyList())

        Log.i(
            "ApexTTS",
            "Engine=$resolvedPkg defaultVoice=$defaultVoiceName totalEnglish=${allEnglishVoices.size}"
        )

        val installedVoices = allEnglishVoices
            .filter { v -> isVoiceActuallyInstalledOffline(v) }
            .filterNot { v -> v.name == defaultVoiceName } // Avoid duplicating "Phone Natural Default"
            .distinctBy { v -> canonicalVoiceKey(v) }
            .sortedWith(
                compareByDescending<Voice> { isStudioNeuralVoice(it.name) }
                    .thenByDescending { it.quality }
                    .thenBy { countryPriority(it.locale.country) }
                    .thenBy { it.latency }
                    .thenBy { it.name }
            )
            .take(12)

        for (v in installedVoices) {
            Log.i(
                "ApexTTS",
                "Installed voice: name=${v.name} locale=${v.locale} q=${v.quality} lat=${v.latency} net=${v.isNetworkConnectionRequired} features=${v.features}"
            )
        }

        val regionCounters = mutableMapOf<String, Int>()
        for (v in installedVoices) {
            val region = when (v.locale.country.uppercase(Locale.US)) {
                "US" -> "US"
                "GB" -> "UK"
                "AU" -> "AU"
                "IN" -> "IN"
                "CA" -> "CA"
                "IE" -> "IE"
                "NG" -> "NG"
                else -> v.locale.country.ifBlank { "EN" }
            }
            val count = (regionCounters[region] ?: 0) + 1
            regionCounters[region] = count
            val qualityTag = when {
                isStudioNeuralVoice(v.name) -> "Neural"
                v.quality >= Voice.QUALITY_HIGH -> "HD"
                else -> "Classic"
            }
            val voiceCode = shortVoiceCode(v.name)
            val label = if (voiceCode.isNotBlank()) {
                "$region · $voiceCode ($qualityTag)"
            } else {
                "$region Voice $count ($qualityTag)"
            }
            voiceOptions.add(
                CoachVoiceOption(
                    voiceId = v.name,
                    displayLabel = label,
                    regionTag = region,
                    isHighQuality = v.quality >= Voice.QUALITY_HIGH || isStudioNeuralVoice(v.name)
                )
            )
        }
        _availableVoices.value = voiceOptions
    }

    fun applyConfig(
        enginePackage: String = activeEnginePackage,
        voiceName: String,
        rate: Float,
        pitch: Float
    ) {
        val cleanEngine = enginePackage.trim()
        configuredVoiceId = voiceName
        configuredRate = rate.coerceIn(0.70f, 1.40f)
        configuredPitch = pitch.coerceIn(0.70f, 1.35f)

        if (cleanEngine != activeEnginePackage) {
            // Reset voice selection if switching engines so old engine's voice ID doesn't stall
            configuredVoiceId = ""
            initializeEngine(cleanEngine)
            return
        }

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
                    return@runCatching
                }
            }
            // Restore phone's natural default voice when voiceName is blank
            val defaultVoice = engine.defaultVoice
            if (defaultVoice != null && defaultVoice.locale.language.equals("en", ignoreCase = true)) {
                engine.voice = defaultVoice
            } else {
                engine.setLanguage(Locale.US)
            }
        }
    }

    fun availableEnglishVoices(): List<CoachVoiceOption> = _availableVoices.value

    fun testVoice(
        enginePackage: String = activeEnginePackage,
        voiceName: String,
        rate: Float,
        pitch: Float
    ) {
        applyConfig(enginePackage, voiceName, rate, pitch)
        speak(
            "Knight to f 3! Controlling the center opens strong lines for your pieces.",
            enabled = true
        )
    }

    fun speak(
        text: String,
        enabled: Boolean,
        queueMode: Int = TextToSpeech.QUEUE_FLUSH
    ) {
        if (!enabled || !isReady || text.isBlank()) return
        val clean = ChessSpeechFormatter.sanitizeCoachText(text)
        if (clean.isBlank()) return
        runCatching {
            tts?.speak(clean, queueMode, null, "apex_tts_${System.nanoTime()}")
        }
    }

    fun speakRaw(
        spokenSentence: String,
        enabled: Boolean,
        queueMode: Int = TextToSpeech.QUEUE_FLUSH
    ) {
        if (!enabled || !isReady || spokenSentence.isBlank()) return
        runCatching {
            tts?.speak(spokenSentence.trim(), queueMode, null, "apex_move_${System.nanoTime()}")
        }
    }

    fun stop() {
        runCatching { tts?.stop() }
    }

    fun shutdown() {
        isReady = false
        _isTtsReady.value = false
        runCatching {
            tts?.stop()
            tts?.shutdown()
        }
        tts = null
    }

    private fun friendlyEngineName(pkg: String, rawLabel: String?): String = when {
        pkg.equals("com.samsung.SMT", ignoreCase = true) -> "Samsung TTS"
        pkg.equals("com.google.android.tts", ignoreCase = true) -> "Google Speech"
        !rawLabel.isNullOrBlank() -> rawLabel
        pkg.isBlank() -> "Phone Built-in TTS"
        else -> pkg.substringAfterLast('.')
    }

    private fun isVoiceActuallyInstalledOffline(voice: Voice): Boolean {
        if (voice.isNetworkConnectionRequired) return false
        val features = runCatching { voice.features }.getOrNull().orEmpty()
        // Critical Android/Google TTS check: voices with `notInstalled` are catalog entries only;
        // selecting them silently falls back to the single system default voice!
        if (features.any { it.equals(TextToSpeech.Engine.KEY_FEATURE_NOT_INSTALLED, ignoreCase = true) }) {
            return false
        }
        if (features.any { it.equals("notInstalled", ignoreCase = true) }) {
            return false
        }
        // Also ignore bare locale aliases (e.g. "en-US-language") that mirror the default voice
        if (voice.name.endsWith("-language", ignoreCase = true)) return false
        return true
    }

    private fun canonicalVoiceKey(voice: Voice): String {
        // Deduplicate `-local` / `-network` / `-multi` suffixes that point to the exact same speaker model
        return voice.name
            .lowercase(Locale.US)
            .removeSuffix("-local")
            .removeSuffix("-network")
            .removeSuffix("-embedded")
    }

    private fun shortVoiceCode(voiceName: String): String {
        val parts = voiceName.lowercase(Locale.US)
            .removeSuffix("-local")
            .removeSuffix("-network")
            .split('-', '_')
        val token = parts.lastOrNull { it.length in 3..7 && it != "x" && it != "en" && it != "us" && it != "gb" && it != "au" && it != "in" }
            ?: return ""
        return when (token) {
            "iob" -> "Aria"
            "iog" -> "Maya"
            "iol" -> "Leo"
            "iom" -> "Noah"
            "sfg" -> "Clara"
            "tpc" -> "Nora"
            "tpd" -> "Liam"
            "tpf" -> "Elena"
            "gba" -> "Sophie"
            "gbb" -> "Arthur"
            "gbc" -> "Emma"
            "gbd" -> "Oliver"
            "gbg" -> "Charlotte"
            "rjs" -> "George"
            "fis" -> "Grace"
            else -> token.replaceFirstChar { it.uppercase() }
        }
    }

    private fun isStudioNeuralVoice(voiceName: String): Boolean {
        val lower = voiceName.lowercase(Locale.US)
        // Android 16/17 & Galaxy S26 Ultra flagship on-device studio neural voices (star*, Samsung g02/l03)
        return lower.contains("star") ||
            lower.contains("studio") ||
            lower.contains("_g0") ||
            lower.contains("_l0")
    }

    private fun isLikelyNeuralVoice(voiceName: String): Boolean {
        val lower = voiceName.lowercase(Locale.US)
        return isStudioNeuralVoice(voiceName) ||
            lower.contains("neural") ||
            lower.contains("hd") ||
            lower.contains("-local")
    }

    private fun countryPriority(country: String): Int = when (country.uppercase(Locale.US)) {
        "US" -> 0
        "GB" -> 1
        "AU" -> 2
        "IN" -> 3
        "CA" -> 4
        else -> 5
    }

    companion object {
        fun openSystemTtsSettings(context: Context) {
            runCatching {
                val intent = Intent("com.android.settings.TTS_SETTINGS").apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                context.startActivity(intent)
            }
        }
    }
}
