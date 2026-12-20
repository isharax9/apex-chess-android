package com.apexchess.app.data.preferences

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.apexchess.app.domain.review.ReviewSpeed
import com.apexchess.app.ui.audio.HapticIntensity
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.chessDataStore by preferencesDataStore(name = "apex_chess_settings")

enum class BoardPalette(
    val displayName: String,
    val lightSquareHex: Long,
    val darkSquareHex: Long,
    val highlightFromHex: Long,
    val highlightToHex: Long
) {
    EMERALD("Classic Emerald", 0xFFEEEED2, 0xFF769656, 0xFFF6F669, 0xFFBACA44),
    SLATE("Ocean Slate", 0xFFDEE3E6, 0xFF8CA2AD, 0xFFAAD7EE, 0xFF72B5D9),
    WALNUT("Warm Walnut", 0xFFF0D9B5, 0xFFB58863, 0xFFCDD26A, 0xFFAAA23A),
    MIDNIGHT("Midnight Obsidian", 0xFFAEB8C4, 0xFF4B5563, 0xFF60A5FA, 0xFF3B82F6)
}

/**
 * 4 consumer-friendly Apex AI performance profiles so regular players never have to guess
 * technical CPU thread counts or hash table megabytes.
 */
enum class ApexAiProfile(
    val title: String,
    val tagline: String,
    val detailedDescription: String,
    val bestFor: String,
    val batteryLabel: String,
    val strengthLabel: String,
    val accentHex: Long,
    val threads: Int,
    val hashMb: Int,
    val reviewSpeed: ReviewSpeed
) {
    BATTERY_SAVER(
        title = "Battery Saver",
        tagline = "Cool, quiet & ultra-efficient",
        detailedDescription = "Runs Apex AI lightly on a single core with a compact position memory. Your phone stays cool and battery lasts for hours while opponents, hints, and fast game reviews remain responsive.",
        bestFor = "Flights, commuting, and casual offline games when battery life matters most.",
        batteryLabel = "Ultra Low",
        strengthLabel = "Club Strong",
        accentHex = 0xFF1BADA6,
        threads = 1,
        hashMb = 32,
        reviewSpeed = ReviewSpeed.FAST
    ),
    BALANCED(
        title = "Balanced",
        tagline = "Smooth everyday play & reviews",
        detailedDescription = "The recommended sweet spot for daily play. Gives Apex AI brisk calculation speed and smart position caching so coaching hints, puzzles, and Game Review feel snappy without noticeable battery drain.",
        bestFor = "Everyday bot matches, Coach mode, tactical puzzles, and regular post-game reviews.",
        batteryLabel = "Low",
        strengthLabel = "Master",
        accentHex = 0xFF81B64C,
        threads = 2,
        hashMb = 64,
        reviewSpeed = ReviewSpeed.BALANCED
    ),
    TOURNAMENT_PRO(
        title = "Tournament Pro",
        tagline = "Deeper calculation & sharper reviews",
        detailedDescription = "Allocates multiple CPU cores and a larger thinking memory so Apex AI looks significantly deeper down forcing lines, spots subtle positional inaccuracies, and delivers richer Game Reviews.",
        bestFor = "Serious improvement, dissecting critical mistakes, and challenging 2000+ Elo bots.",
        batteryLabel = "Moderate",
        strengthLabel = "Grandmaster",
        accentHex = 0xFFF0A500,
        threads = 4,
        hashMb = 128,
        reviewSpeed = ReviewSpeed.DEEP
    ),
    GRANDMASTER_MAX(
        title = "Grandmaster Max",
        tagline = "Maximum on-device neural power",
        detailedDescription = "Unleashes flagship multi-core performance and maximum memory cache for Apex AI. Calculates multi-line variations at full neural strength—ideal on high-end phones, though it uses more battery.",
        bestFor = "Deep Analysis Lab exploration, tough endgames, and facing Apex AI Max (3400+).",
        batteryLabel = "High",
        strengthLabel = "3400+ Peak",
        accentHex = 0xFFA855F7,
        threads = 6,
        hashMb = 256,
        reviewSpeed = ReviewSpeed.DEEP
    );

    companion object {
        fun fromNameOrDefault(name: String?): ApexAiProfile =
            entries.firstOrNull { it.name == name } ?: BALANCED
    }
}

enum class CoachVoicePreset(
    val title: String,
    val subtitle: String,
    val rate: Float,
    val pitch: Float
) {
    NATURAL_PHONE("Phone Natural", "Pure inbuilt neural voice", 1.00f, 1.00f),
    WARM_MENTOR("Warm Mentor", "Friendly, encouraging pace", 0.98f, 0.97f),
    CRISP_ANALYST("Crisp Analyst", "Brisk tournament tempo", 1.12f, 1.02f),
    CALM_MASTER("Calm Master", "Deep, relaxed GM cadence", 0.90f, 0.90f);

    companion object {
        fun fromNameOrDefault(name: String?): CoachVoicePreset =
            entries.firstOrNull { it.name == name } ?: NATURAL_PHONE
    }
}

data class AppSettings(
    val boardPalette: BoardPalette = BoardPalette.EMERALD,
    val showCoordinates: Boolean = true,
    val showLegalMoves: Boolean = true,
    val soundEnabled: Boolean = true,
    val hapticsEnabled: Boolean = true,
    val hapticIntensity: HapticIntensity = HapticIntensity.PRO_CRISP,
    val autoQueen: Boolean = false,
    val showEvalBarInBotGames: Boolean = false,
    val useFigurineNotation: Boolean = true,
    val showMoveTrails: Boolean = true,
    val coachVoiceEnabled: Boolean = false,
    val announceMovesEnabled: Boolean = false,
    val coachVoiceEngine: String = "",
    val coachVoicePreset: CoachVoicePreset = CoachVoicePreset.NATURAL_PHONE,
    val coachVoiceName: String = "",
    val coachVoiceRate: Float = CoachVoicePreset.NATURAL_PHONE.rate,
    val coachVoicePitch: Float = CoachVoicePreset.NATURAL_PHONE.pitch,
    val coachTeachLegalMoves: Boolean = true,
    val coachSuggestionArrows: Boolean = false,
    val coachThreatArrows: Boolean = true,
    val coachEvalBar: Boolean = true,
    val coachMoveFeedback: Boolean = true,
    val userAvatarPath: String = "",
    val aiProfile: ApexAiProfile = ApexAiProfile.BALANCED,
    val engineThreads: Int = ApexAiProfile.BALANCED.threads,
    val engineHashMb: Int = ApexAiProfile.BALANCED.hashMb,
    val reviewSpeed: ReviewSpeed = ApexAiProfile.BALANCED.reviewSpeed
) {
    fun withAiProfile(profile: ApexAiProfile): AppSettings = copy(
        aiProfile = profile,
        engineThreads = profile.threads,
        engineHashMb = profile.hashMb,
        reviewSpeed = profile.reviewSpeed
    )

    fun withVoicePreset(preset: CoachVoicePreset): AppSettings = copy(
        coachVoicePreset = preset,
        coachVoiceRate = preset.rate,
        coachVoicePitch = preset.pitch
    )
}

class SettingsRepository(private val context: Context) {

    private object Keys {
        val BOARD_PALETTE = stringPreferencesKey("board_palette")
        val SHOW_COORDINATES = booleanPreferencesKey("show_coordinates")
        val SHOW_LEGAL_MOVES = booleanPreferencesKey("show_legal_moves")
        val SOUND_ENABLED = booleanPreferencesKey("sound_enabled")
        val HAPTICS_ENABLED = booleanPreferencesKey("haptics_enabled")
        val HAPTIC_INTENSITY = stringPreferencesKey("haptic_intensity")
        val AUTO_QUEEN = booleanPreferencesKey("auto_queen")
        val SHOW_EVAL_BAR_BOT = booleanPreferencesKey("show_eval_bar_bot")
        val USE_FIGURINE_NOTATION = booleanPreferencesKey("use_figurine_notation")
        val SHOW_MOVE_TRAILS = booleanPreferencesKey("show_move_trails")
        val COACH_VOICE = booleanPreferencesKey("coach_voice")
        val ANNOUNCE_MOVES = booleanPreferencesKey("announce_moves")
        val COACH_VOICE_ENGINE = stringPreferencesKey("coach_voice_engine")
        val COACH_VOICE_PRESET = stringPreferencesKey("coach_voice_preset")
        val COACH_VOICE_NAME = stringPreferencesKey("coach_voice_name")
        val COACH_VOICE_RATE = floatPreferencesKey("coach_voice_rate")
        val COACH_VOICE_PITCH = floatPreferencesKey("coach_voice_pitch")
        val COACH_LEGAL_MOVES = booleanPreferencesKey("coach_legal_moves")
        val COACH_SUGGESTION_ARROWS = booleanPreferencesKey("coach_suggestion_arrows")
        val COACH_THREAT_ARROWS = booleanPreferencesKey("coach_threat_arrows")
        val COACH_EVAL_BAR = booleanPreferencesKey("coach_eval_bar")
        val COACH_MOVE_FEEDBACK = booleanPreferencesKey("coach_move_feedback")
        val USER_AVATAR_PATH = stringPreferencesKey("user_avatar_path")
        val AI_PROFILE = stringPreferencesKey("ai_profile")
        val ENGINE_THREADS = intPreferencesKey("engine_threads")
        val ENGINE_HASH_MB = intPreferencesKey("engine_hash_mb")
        val REVIEW_SPEED = stringPreferencesKey("review_speed")
    }

    val settings: Flow<AppSettings> = context.chessDataStore.data.map { prefs ->
        val profile = ApexAiProfile.fromNameOrDefault(prefs[Keys.AI_PROFILE])
        val voicePreset = CoachVoicePreset.fromNameOrDefault(prefs[Keys.COACH_VOICE_PRESET])
        AppSettings(
            boardPalette = prefs[Keys.BOARD_PALETTE]?.let { name ->
                BoardPalette.entries.firstOrNull { it.name == name }
            } ?: BoardPalette.EMERALD,
            showCoordinates = prefs[Keys.SHOW_COORDINATES] ?: true,
            showLegalMoves = prefs[Keys.SHOW_LEGAL_MOVES] ?: true,
            soundEnabled = prefs[Keys.SOUND_ENABLED] ?: true,
            hapticsEnabled = prefs[Keys.HAPTICS_ENABLED] ?: true,
            hapticIntensity = HapticIntensity.fromNameOrDefault(prefs[Keys.HAPTIC_INTENSITY]),
            autoQueen = prefs[Keys.AUTO_QUEEN] ?: false,
            showEvalBarInBotGames = prefs[Keys.SHOW_EVAL_BAR_BOT] ?: false,
            useFigurineNotation = prefs[Keys.USE_FIGURINE_NOTATION] ?: true,
            showMoveTrails = prefs[Keys.SHOW_MOVE_TRAILS] ?: true,
            coachVoiceEnabled = prefs[Keys.COACH_VOICE] ?: false,
            announceMovesEnabled = prefs[Keys.ANNOUNCE_MOVES] ?: false,
            coachVoiceEngine = prefs[Keys.COACH_VOICE_ENGINE] ?: "",
            coachVoicePreset = voicePreset,
            coachVoiceName = prefs[Keys.COACH_VOICE_NAME] ?: "",
            coachVoiceRate = prefs[Keys.COACH_VOICE_RATE] ?: voicePreset.rate,
            coachVoicePitch = prefs[Keys.COACH_VOICE_PITCH] ?: voicePreset.pitch,
            coachTeachLegalMoves = prefs[Keys.COACH_LEGAL_MOVES] ?: true,
            coachSuggestionArrows = prefs[Keys.COACH_SUGGESTION_ARROWS] ?: false,
            coachThreatArrows = prefs[Keys.COACH_THREAT_ARROWS] ?: true,
            coachEvalBar = prefs[Keys.COACH_EVAL_BAR] ?: true,
            coachMoveFeedback = prefs[Keys.COACH_MOVE_FEEDBACK] ?: true,
            userAvatarPath = prefs[Keys.USER_AVATAR_PATH] ?: "",
            aiProfile = profile,
            engineThreads = prefs[Keys.ENGINE_THREADS] ?: profile.threads,
            engineHashMb = prefs[Keys.ENGINE_HASH_MB] ?: profile.hashMb,
            reviewSpeed = prefs[Keys.REVIEW_SPEED]?.let { name ->
                ReviewSpeed.entries.firstOrNull { it.name == name }
            } ?: profile.reviewSpeed
        )
    }

    suspend fun update(transform: (AppSettings) -> AppSettings) {
        context.chessDataStore.edit { prefs ->
            val currentProfile = ApexAiProfile.fromNameOrDefault(prefs[Keys.AI_PROFILE])
            val currentVoicePreset = CoachVoicePreset.fromNameOrDefault(prefs[Keys.COACH_VOICE_PRESET])
            val current = AppSettings(
                boardPalette = prefs[Keys.BOARD_PALETTE]?.let { n ->
                    BoardPalette.entries.firstOrNull { it.name == n }
                } ?: BoardPalette.EMERALD,
                showCoordinates = prefs[Keys.SHOW_COORDINATES] ?: true,
                showLegalMoves = prefs[Keys.SHOW_LEGAL_MOVES] ?: true,
                soundEnabled = prefs[Keys.SOUND_ENABLED] ?: true,
                hapticsEnabled = prefs[Keys.HAPTICS_ENABLED] ?: true,
                hapticIntensity = HapticIntensity.fromNameOrDefault(prefs[Keys.HAPTIC_INTENSITY]),
                autoQueen = prefs[Keys.AUTO_QUEEN] ?: false,
                showEvalBarInBotGames = prefs[Keys.SHOW_EVAL_BAR_BOT] ?: false,
                useFigurineNotation = prefs[Keys.USE_FIGURINE_NOTATION] ?: true,
                showMoveTrails = prefs[Keys.SHOW_MOVE_TRAILS] ?: true,
                coachVoiceEnabled = prefs[Keys.COACH_VOICE] ?: false,
                announceMovesEnabled = prefs[Keys.ANNOUNCE_MOVES] ?: false,
                coachVoiceEngine = prefs[Keys.COACH_VOICE_ENGINE] ?: "",
                coachVoicePreset = currentVoicePreset,
                coachVoiceName = prefs[Keys.COACH_VOICE_NAME] ?: "",
                coachVoiceRate = prefs[Keys.COACH_VOICE_RATE] ?: currentVoicePreset.rate,
                coachVoicePitch = prefs[Keys.COACH_VOICE_PITCH] ?: currentVoicePreset.pitch,
                coachTeachLegalMoves = prefs[Keys.COACH_LEGAL_MOVES] ?: true,
                coachSuggestionArrows = prefs[Keys.COACH_SUGGESTION_ARROWS] ?: false,
                coachThreatArrows = prefs[Keys.COACH_THREAT_ARROWS] ?: true,
                coachEvalBar = prefs[Keys.COACH_EVAL_BAR] ?: true,
                coachMoveFeedback = prefs[Keys.COACH_MOVE_FEEDBACK] ?: true,
                userAvatarPath = prefs[Keys.USER_AVATAR_PATH] ?: "",
                aiProfile = currentProfile,
                engineThreads = prefs[Keys.ENGINE_THREADS] ?: currentProfile.threads,
                engineHashMb = prefs[Keys.ENGINE_HASH_MB] ?: currentProfile.hashMb,
                reviewSpeed = prefs[Keys.REVIEW_SPEED]?.let { n ->
                    ReviewSpeed.entries.firstOrNull { it.name == n }
                } ?: currentProfile.reviewSpeed
            )
            val updated = transform(current)
            prefs[Keys.BOARD_PALETTE] = updated.boardPalette.name
            prefs[Keys.SHOW_COORDINATES] = updated.showCoordinates
            prefs[Keys.SHOW_LEGAL_MOVES] = updated.showLegalMoves
            prefs[Keys.SOUND_ENABLED] = updated.soundEnabled
            prefs[Keys.HAPTICS_ENABLED] = updated.hapticsEnabled
            prefs[Keys.HAPTIC_INTENSITY] = updated.hapticIntensity.name
            prefs[Keys.AUTO_QUEEN] = updated.autoQueen
            prefs[Keys.SHOW_EVAL_BAR_BOT] = updated.showEvalBarInBotGames
            prefs[Keys.USE_FIGURINE_NOTATION] = updated.useFigurineNotation
            prefs[Keys.SHOW_MOVE_TRAILS] = updated.showMoveTrails
            prefs[Keys.COACH_VOICE] = updated.coachVoiceEnabled
            prefs[Keys.ANNOUNCE_MOVES] = updated.announceMovesEnabled
            prefs[Keys.COACH_VOICE_ENGINE] = updated.coachVoiceEngine
            prefs[Keys.COACH_VOICE_PRESET] = updated.coachVoicePreset.name
            prefs[Keys.COACH_VOICE_NAME] = updated.coachVoiceName
            prefs[Keys.COACH_VOICE_RATE] = updated.coachVoiceRate.coerceIn(0.70f, 1.40f)
            prefs[Keys.COACH_VOICE_PITCH] = updated.coachVoicePitch.coerceIn(0.70f, 1.35f)
            prefs[Keys.COACH_LEGAL_MOVES] = updated.coachTeachLegalMoves
            prefs[Keys.COACH_SUGGESTION_ARROWS] = updated.coachSuggestionArrows
            prefs[Keys.COACH_THREAT_ARROWS] = updated.coachThreatArrows
            prefs[Keys.COACH_EVAL_BAR] = updated.coachEvalBar
            prefs[Keys.COACH_MOVE_FEEDBACK] = updated.coachMoveFeedback
            prefs[Keys.USER_AVATAR_PATH] = updated.userAvatarPath
            prefs[Keys.AI_PROFILE] = updated.aiProfile.name
            prefs[Keys.ENGINE_THREADS] = updated.engineThreads.coerceIn(1, 8)
            prefs[Keys.ENGINE_HASH_MB] = updated.engineHashMb.coerceIn(16, 256)
            prefs[Keys.REVIEW_SPEED] = updated.reviewSpeed.name
        }
    }
}
