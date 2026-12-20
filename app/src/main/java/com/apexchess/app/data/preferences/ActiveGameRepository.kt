package com.apexchess.app.data.preferences

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

private val Context.activeGameDataStore by preferencesDataStore(name = "apex_active_game")

/**
 * Snapshot of an in-progress match automatically persisted whenever the user plays a move
 * or accidentally exits the board screen, allowing instant one-tap resumption from Home.
 */
@Serializable
data class ActiveGameSnapshot(
    val modeName: String,
    val botId: String,
    val playerColorName: String,
    val timeControlName: String,
    val uciMovesJoined: String,
    val whiteTimeMs: Long,
    val blackTimeMs: Long,
    val flipped: Boolean,
    val usedHintsOrTakebacks: Boolean,
    val openingName: String? = null,
    val updatedAtEpochMs: Long = System.currentTimeMillis()
) {
    val moveCount: Int
        get() = if (uciMovesJoined.isBlank()) 0 else uciMovesJoined.trim().split(' ').size

    val fullMoveNumber: Int
        get() = (moveCount / 2) + 1
}

class ActiveGameRepository(private val context: Context) {

    private val json = Json { ignoreUnknownKeys = true }
    private val keySnapshot = stringPreferencesKey("active_game_snapshot_json")

    val activeGame: Flow<ActiveGameSnapshot?> = context.activeGameDataStore.data.map { prefs ->
        val raw = prefs[keySnapshot] ?: return@map null
        runCatching { json.decodeFromString<ActiveGameSnapshot>(raw) }.getOrNull()
    }

    suspend fun getSnapshot(): ActiveGameSnapshot? = activeGame.first()

    suspend fun save(snapshot: ActiveGameSnapshot) {
        context.activeGameDataStore.edit { prefs ->
            prefs[keySnapshot] = json.encodeToString(snapshot)
        }
    }

    suspend fun clear() {
        context.activeGameDataStore.edit { prefs ->
            prefs.remove(keySnapshot)
        }
    }
}
