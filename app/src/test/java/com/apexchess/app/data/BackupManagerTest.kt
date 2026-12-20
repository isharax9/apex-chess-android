package com.apexchess.app.data

import com.apexchess.app.data.local.GameEntity
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class BackupManagerTest {

    @Test
    fun backupSnapshotRoundTripsCleanlyWithProfileGamesBotsAndAwards() {
        val snapshot = ApexBackupSnapshot(
            formatTag = ApexBackupSnapshot.FORMAT_TAG,
            schemaVersion = ApexBackupSnapshot.CURRENT_SCHEMA_VERSION,
            appVersion = "1.3.0",
            exportedAtEpochMs = 1_797_767_000_000L,
            profile = BackupProfileDto(
                displayName = "isharax9",
                avatarInitials = "IS",
                rapidElo = 818,
                rapidGames = 4,
                currentStreakDays = 1,
                puzzlesSolvedCount = 1
            ),
            botProgress = listOf(
                BackupBotProgressDto("bot_pip", wins = 1, bestCrownTier = 1),
                BackupBotProgressDto("bot_nadia", wins = 3, bestCrownTier = 1)
            ),
            awards = listOf(
                BackupAwardDto("first_victory", 1_797_760_000_000L),
                BackupAwardDto("checkmate_artist", 1_797_761_000_000L)
            ),
            games = listOf(
                BackupGameDto(
                    whiteName = "You",
                    blackName = "Nadia",
                    whiteElo = 818,
                    blackElo = 850,
                    mode = "COACH",
                    playerColor = "WHITE",
                    botId = "bot_nadia",
                    result = "1-0",
                    termination = "CHECKMATE",
                    openingName = "Ruy Lopez",
                    startFen = "rnbqkbnr/pppppppp/8/8/8/8/PPPPPPPP/RNBQKBNR w KQkq - 0 1",
                    uciMovesJoined = "e2e4 e7e5 g1f3 b8c6 f1b5",
                    pgn = "[Result \"1-0\"]\n\n1. e4 e5 2. Nf3 Nc6 3. Bb5 1-0",
                    timeControlLabel = "Unlimited",
                    createdAtEpochMs = 1_797_762_000_000L
                )
            )
        )

        val encoded = BackupCodec.encodeSnapshot(snapshot)
        val decoded = BackupCodec.decodeSnapshot(encoded).getOrThrow()

        assertEquals("isharax9", decoded.profile?.displayName)
        assertEquals(818, decoded.profile?.rapidElo)
        assertEquals(2, decoded.botProgress.size)
        assertEquals(2, decoded.awards.size)
        assertEquals(1, decoded.games.size)
        assertEquals("Ruy Lopez", decoded.games.first().openingName)
    }

    @Test
    fun corruptOrNonApexJsonFailsGracefully() {
        assertTrue(BackupCodec.decodeSnapshot("not json at all").isFailure)
        assertTrue(BackupCodec.decodeSnapshot("""{"hello":"world"}""").isFailure)
        assertTrue(
            BackupCodec.decodeSnapshot("""{"formatTag":"APEX_CHESS_BACKUP","schemaVersion":999}""").isFailure
        )
    }

    @Test
    fun multiGamePgnExportJoinsNonBlankGamesWithBlankLine() {
        val g1 = GameEntity(
            whiteName = "You", blackName = "Pip", whiteElo = 800, blackElo = 250,
            mode = "BOT", playerColor = "WHITE", botId = "bot_pip", result = "1-0",
            termination = "CHECKMATE", startFen = "", uciMovesJoined = "",
            pgn = "[Event \"Game 1\"]\n\n1. e4 e5 1-0", timeControlLabel = "10 min"
        )
        val g2 = GameEntity(
            whiteName = "You", blackName = "Nadia", whiteElo = 818, blackElo = 850,
            mode = "BOT", playerColor = "WHITE", botId = "bot_nadia", result = "1-0",
            termination = "CHECKMATE", startFen = "", uciMovesJoined = "",
            pgn = "[Event \"Game 2\"]\n\n1. d4 d5 1-0", timeControlLabel = "10 min"
        )
        val combined = BackupCodec.buildMultiGamePgn(listOf(g1, g2))
        assertTrue(combined.contains("[Event \"Game 1\"]"))
        assertTrue(combined.contains("[Event \"Game 2\"]"))
        assertTrue(combined.contains("1-0\n\n[Event \"Game 2\"]"))
    }
}
