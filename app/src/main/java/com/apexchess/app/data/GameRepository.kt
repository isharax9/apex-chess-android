package com.apexchess.app.data

import com.apexchess.app.core.chess.PieceColor
import com.apexchess.app.core.engine.EngineScore
import com.apexchess.app.core.engine.WdlScore
import com.apexchess.app.data.local.BotProgressDao
import com.apexchess.app.data.local.BotProgressEntity
import com.apexchess.app.data.local.GameDao
import com.apexchess.app.data.local.GameEntity
import com.apexchess.app.data.local.PlyAnalysisEntity
import com.apexchess.app.domain.review.GameReviewReport
import com.apexchess.app.domain.review.MoveClassification
import com.apexchess.app.domain.review.PlyReview
import kotlinx.coroutines.flow.Flow

class GameRepository(
    private val gameDao: GameDao,
    private val botProgressDao: BotProgressDao
) {
    fun observeAllGames(): Flow<List<GameEntity>> = gameDao.observeAllGames()
    fun observeRecentGames(limit: Int = 5): Flow<List<GameEntity>> = gameDao.observeRecentGames(limit)
    fun observeBotProgress(): Flow<List<BotProgressEntity>> = botProgressDao.observeAllProgress()

    suspend fun saveGame(game: GameEntity): Long = gameDao.insertGame(game)
    suspend fun getGame(gameId: Long): GameEntity? = gameDao.getGameById(gameId)
    suspend fun deleteGame(gameId: Long) = gameDao.deleteGame(gameId)
    suspend fun getPersonalMistakePlies(limit: Int = 40) = gameDao.getPersonalMistakePlies(limit)

    suspend fun saveReviewReport(gameId: Long, report: GameReviewReport) {
        val entities = report.plies.map { ply ->
            PlyAnalysisEntity(
                gameId = gameId,
                plyIndex = ply.plyIndex,
                moverColor = ply.moverColor.name,
                uciMove = ply.uciMove,
                sanMove = ply.sanMove,
                fenBefore = ply.fenBefore,
                fenAfter = ply.fenAfter,
                isMate = ply.scoreAfterForWhite.isMate,
                scoreWhiteValue = ply.scoreAfterForWhite.value,
                wdlWhiteWin = ply.wdlAfterForWhite?.win ?: -1,
                wdlWhiteDraw = ply.wdlAfterForWhite?.draw ?: -1,
                wdlWhiteLoss = ply.wdlAfterForWhite?.loss ?: -1,
                whiteEpAfter = ply.whiteEpAfter,
                epLoss = ply.epLoss,
                classification = ply.classification.name,
                bestMoveUci = ply.bestMoveUci,
                bestMoveSan = ply.bestMoveSan,
                refutationPvJoined = ply.refutationPvUci.joinToString(" "),
                coachHeadline = ply.coachHeadline,
                coachExplanation = ply.coachExplanation
            )
        }
        gameDao.saveFullReview(
            gameId = gameId,
            ecoCode = report.openingEco,
            openingName = report.openingName,
            whiteAccuracy = report.whiteAccuracy,
            blackAccuracy = report.blackAccuracy,
            whiteEstimatedElo = report.whiteEstimatedElo,
            blackEstimatedElo = report.blackEstimatedElo,
            plies = entities
        )
    }

    suspend fun loadSavedReview(gameId: Long): GameReviewReport? {
        val game = gameDao.getGameById(gameId) ?: return null
        if (!game.isReviewed) return null
        val rows = gameDao.getPlyAnalyses(gameId)
        if (rows.isEmpty()) return null

        val plies = rows.map { row ->
            val wdl = if (row.wdlWhiteWin >= 0) {
                WdlScore(row.wdlWhiteWin, row.wdlWhiteDraw, row.wdlWhiteLoss)
            } else null
            PlyReview(
                plyIndex = row.plyIndex,
                moverColor = PieceColor.valueOf(row.moverColor),
                uciMove = row.uciMove,
                sanMove = row.sanMove,
                fenBefore = row.fenBefore,
                fenAfter = row.fenAfter,
                scoreAfterForWhite = EngineScore(row.isMate, row.scoreWhiteValue),
                wdlAfterForWhite = wdl,
                whiteEpAfter = row.whiteEpAfter,
                epLoss = row.epLoss,
                classification = runCatching { MoveClassification.valueOf(row.classification) }
                    .getOrDefault(MoveClassification.GOOD),
                bestMoveUci = row.bestMoveUci,
                bestMoveSan = row.bestMoveSan,
                refutationPvUci = row.refutationPvJoined.split(' ').filter { it.isNotBlank() },
                coachHeadline = row.coachHeadline,
                coachExplanation = row.coachExplanation
            )
        }

        val whiteCounts = MoveClassification.entries.associateWith { c ->
            plies.count { it.moverColor == PieceColor.WHITE && it.classification == c }
        }
        val blackCounts = MoveClassification.entries.associateWith { c ->
            plies.count { it.moverColor == PieceColor.BLACK && it.classification == c }
        }

        return GameReviewReport(
            startFen = game.startFen,
            openingEco = game.ecoCode,
            openingName = game.openingName,
            whiteAccuracy = game.whiteAccuracy ?: 0.0,
            blackAccuracy = game.blackAccuracy ?: 0.0,
            whiteEstimatedElo = game.whiteEstimatedElo ?: 1200,
            blackEstimatedElo = game.blackEstimatedElo ?: 1200,
            whiteCounts = whiteCounts,
            blackCounts = blackCounts,
            plies = plies
        )
    }

    suspend fun recordBotMatchResult(
        botId: String,
        playerWon: Boolean,
        isDraw: Boolean,
        crownTierEarned: Int
    ) {
        val prev = botProgressDao.getProgress(botId) ?: BotProgressEntity(botId = botId)
        val updated = prev.copy(
            wins = prev.wins + if (playerWon) 1 else 0,
            draws = prev.draws + if (isDraw) 1 else 0,
            losses = prev.losses + if (!playerWon && !isDraw) 1 else 0,
            bestCrownTier = if (playerWon) maxOf(prev.bestCrownTier, crownTierEarned) else prev.bestCrownTier
        )
        botProgressDao.upsert(updated)
    }
}
