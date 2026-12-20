package com.apexchess.app.data.preferences

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.apexchess.app.core.engine.defaultMobileThreads
import com.apexchess.app.domain.review.ReviewSpeed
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

data class AppSettings(
    val boardPalette: BoardPalette = BoardPalette.EMERALD,
    val showCoordinates: Boolean = true,
    val showLegalMoves: Boolean = true,
    val soundEnabled: Boolean = true,
    val hapticsEnabled: Boolean = true,
    val autoQueen: Boolean = false,
    val showEvalBarInBotGames: Boolean = false,
    val useFigurineNotation: Boolean = true,
    val showMoveTrails: Boolean = true,
    val engineThreads: Int = defaultMobileThreads(),
    val engineHashMb: Int = 64,
    val reviewSpeed: ReviewSpeed = ReviewSpeed.FAST
)

class SettingsRepository(private val context: Context) {

    private object Keys {
        val BOARD_PALETTE = stringPreferencesKey("board_palette")
        val SHOW_COORDINATES = booleanPreferencesKey("show_coordinates")
        val SHOW_LEGAL_MOVES = booleanPreferencesKey("show_legal_moves")
        val SOUND_ENABLED = booleanPreferencesKey("sound_enabled")
        val HAPTICS_ENABLED = booleanPreferencesKey("haptics_enabled")
        val AUTO_QUEEN = booleanPreferencesKey("auto_queen")
        val SHOW_EVAL_BAR_BOT = booleanPreferencesKey("show_eval_bar_bot")
        val USE_FIGURINE_NOTATION = booleanPreferencesKey("use_figurine_notation")
        val SHOW_MOVE_TRAILS = booleanPreferencesKey("show_move_trails")
        val ENGINE_THREADS = intPreferencesKey("engine_threads")
        val ENGINE_HASH_MB = intPreferencesKey("engine_hash_mb")
        val REVIEW_SPEED = stringPreferencesKey("review_speed")
    }

    val settings: Flow<AppSettings> = context.chessDataStore.data.map { prefs ->
        AppSettings(
            boardPalette = prefs[Keys.BOARD_PALETTE]?.let { name ->
                BoardPalette.entries.firstOrNull { it.name == name }
            } ?: BoardPalette.EMERALD,
            showCoordinates = prefs[Keys.SHOW_COORDINATES] ?: true,
            showLegalMoves = prefs[Keys.SHOW_LEGAL_MOVES] ?: true,
            soundEnabled = prefs[Keys.SOUND_ENABLED] ?: true,
            hapticsEnabled = prefs[Keys.HAPTICS_ENABLED] ?: true,
            autoQueen = prefs[Keys.AUTO_QUEEN] ?: false,
            showEvalBarInBotGames = prefs[Keys.SHOW_EVAL_BAR_BOT] ?: false,
            useFigurineNotation = prefs[Keys.USE_FIGURINE_NOTATION] ?: true,
            showMoveTrails = prefs[Keys.SHOW_MOVE_TRAILS] ?: true,
            engineThreads = prefs[Keys.ENGINE_THREADS] ?: defaultMobileThreads(),
            engineHashMb = prefs[Keys.ENGINE_HASH_MB] ?: 64,
            reviewSpeed = prefs[Keys.REVIEW_SPEED]?.let { name ->
                ReviewSpeed.entries.firstOrNull { it.name == name }
            } ?: ReviewSpeed.FAST
        )
    }

    suspend fun update(transform: (AppSettings) -> AppSettings) {
        context.chessDataStore.edit { prefs ->
            val current = AppSettings(
                boardPalette = prefs[Keys.BOARD_PALETTE]?.let { n ->
                    BoardPalette.entries.firstOrNull { it.name == n }
                } ?: BoardPalette.EMERALD,
                showCoordinates = prefs[Keys.SHOW_COORDINATES] ?: true,
                showLegalMoves = prefs[Keys.SHOW_LEGAL_MOVES] ?: true,
                soundEnabled = prefs[Keys.SOUND_ENABLED] ?: true,
                hapticsEnabled = prefs[Keys.HAPTICS_ENABLED] ?: true,
                autoQueen = prefs[Keys.AUTO_QUEEN] ?: false,
                showEvalBarInBotGames = prefs[Keys.SHOW_EVAL_BAR_BOT] ?: false,
                useFigurineNotation = prefs[Keys.USE_FIGURINE_NOTATION] ?: true,
                showMoveTrails = prefs[Keys.SHOW_MOVE_TRAILS] ?: true,
                engineThreads = prefs[Keys.ENGINE_THREADS] ?: defaultMobileThreads(),
                engineHashMb = prefs[Keys.ENGINE_HASH_MB] ?: 64,
                reviewSpeed = prefs[Keys.REVIEW_SPEED]?.let { n ->
                    ReviewSpeed.entries.firstOrNull { it.name == n }
                } ?: ReviewSpeed.FAST
            )
            val updated = transform(current)
            prefs[Keys.BOARD_PALETTE] = updated.boardPalette.name
            prefs[Keys.SHOW_COORDINATES] = updated.showCoordinates
            prefs[Keys.SHOW_LEGAL_MOVES] = updated.showLegalMoves
            prefs[Keys.SOUND_ENABLED] = updated.soundEnabled
            prefs[Keys.HAPTICS_ENABLED] = updated.hapticsEnabled
            prefs[Keys.AUTO_QUEEN] = updated.autoQueen
            prefs[Keys.SHOW_EVAL_BAR_BOT] = updated.showEvalBarInBotGames
            prefs[Keys.USE_FIGURINE_NOTATION] = updated.useFigurineNotation
            prefs[Keys.SHOW_MOVE_TRAILS] = updated.showMoveTrails
            prefs[Keys.ENGINE_THREADS] = updated.engineThreads.coerceIn(1, 8)
            prefs[Keys.ENGINE_HASH_MB] = updated.engineHashMb.coerceIn(16, 256)
            prefs[Keys.REVIEW_SPEED] = updated.reviewSpeed.name
        }
    }
}
