package com.apexchess.app.ui.screens.review

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.apexchess.app.ApexChessApplication
import com.apexchess.app.core.chess.BoardState
import com.apexchess.app.core.chess.ChessMove
import com.apexchess.app.core.chess.FenCodec
import com.apexchess.app.core.chess.MoveGenerator
import com.apexchess.app.core.chess.PgnCodec
import com.apexchess.app.core.chess.PieceColor
import com.apexchess.app.core.chess.PieceType
import com.apexchess.app.core.chess.SanFormatter
import com.apexchess.app.core.engine.EngineState
import com.apexchess.app.core.engine.SearchParams
import com.apexchess.app.data.local.GameEntity
import com.apexchess.app.domain.coach.ArrowStyle
import com.apexchess.app.domain.coach.BoardArrow
import com.apexchess.app.domain.review.GameReviewReport
import com.apexchess.app.domain.review.GameSkillsAnalyzer
import com.apexchess.app.domain.review.GameSkillsSummary
import com.apexchess.app.domain.review.MoveClassification
import com.apexchess.app.domain.review.MoveClassifier
import com.apexchess.app.domain.review.PlyReview
import com.apexchess.app.domain.review.ReviewProgress
import com.apexchess.app.domain.review.ReviewSpeed
import com.apexchess.app.domain.review.WinProbability
import com.apexchess.app.ui.audio.ChessSound
import com.apexchess.app.ui.components.SquareBadge
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class RetryDrillState(
    val active: Boolean = false,
    val targetPlies: List<PlyReview> = emptyList(),
    val currentDrillIdx: Int = 0,
    val attemptMessage: String? = null,
    val solved: Boolean = false,
    val showBestArrow: Boolean = false
) {
    val currentTarget: PlyReview? get() = targetPlies.getOrNull(currentDrillIdx)
}

data class GameReviewUiState(
    val game: GameEntity? = null,
    val report: GameReviewReport? = null,
    val isAnalyzing: Boolean = false,
    val progress: ReviewProgress = ReviewProgress(0, 0),
    val selectedSpeed: ReviewSpeed = ReviewSpeed.FAST,
    val selectedPlyIndex: Int = 0, // 0 = start pos, 1..N = after ply N
    val flipped: Boolean = false,
    val isAutoPlaying: Boolean = false,
    val previewBoard: BoardState? = null,
    val previewArrows: List<BoardArrow> = emptyList(),
    val retryDrill: RetryDrillState = RetryDrillState(),
    val errorMessage: String? = null
) {
    val currentPly: PlyReview?
        get() = report?.plies?.getOrNull(selectedPlyIndex - 1)

    val displayedBoard: BoardState
        get() {
            if (previewBoard != null) return previewBoard
            if (retryDrill.active) {
                val target = retryDrill.currentTarget
                if (target != null) return FenCodec.parse(target.fenBefore)
            }
            val rep = report ?: return BoardState.initial()
            return if (selectedPlyIndex <= 0) {
                FenCodec.parse(rep.startFen)
            } else {
                val ply = rep.plies.getOrNull(selectedPlyIndex - 1)
                if (ply != null) FenCodec.parse(ply.fenAfter) else BoardState.initial()
            }
        }

    val activeArrows: List<BoardArrow>
        get() {
            if (previewArrows.isNotEmpty()) return previewArrows
            if (retryDrill.active) {
                val target = retryDrill.currentTarget ?: return emptyList()
                if (!retryDrill.showBestArrow) return emptyList()
                val before = FenCodec.parse(target.fenBefore)
                val best = target.bestMoveUci?.let { MoveGenerator.findMoveByUci(before, it) }
                return if (best != null) listOf(BoardArrow(best.from, best.to, ArrowStyle.BEST_MOVE)) else emptyList()
            }
            val ply = currentPly ?: return emptyList()
            val out = mutableListOf<BoardArrow>()
            if (ply.bestMoveUci != null && ply.bestMoveUci != ply.uciMove) {
                val before = FenCodec.parse(ply.fenBefore)
                MoveGenerator.findMoveByUci(before, ply.bestMoveUci)?.let { best ->
                    out.add(BoardArrow(best.from, best.to, ArrowStyle.BEST_MOVE))
                }
            }
            if (ply.classification.isKeyError) {
                val refUci = ply.refutationPvUci.firstOrNull()
                if (refUci != null) {
                    val after = FenCodec.parse(ply.fenAfter)
                    MoveGenerator.findMoveByUci(after, refUci)?.let { ref ->
                        out.add(BoardArrow(ref.from, ref.to, ArrowStyle.THREAT))
                    }
                }
            }
            return out
        }

    val activeBadge: SquareBadge?
        get() {
            if (previewBoard != null || retryDrill.active) return null
            val ply = currentPly ?: return null
            val before = FenCodec.parse(ply.fenBefore)
            val m = MoveGenerator.findMoveByUci(before, ply.uciMove) ?: return null
            return SquareBadge(m.to, ply.classification)
        }

    val focusColor: PieceColor
        get() = if (game?.playerColor == PieceColor.BLACK.name) PieceColor.BLACK else PieceColor.WHITE

    val skillsSummary: GameSkillsSummary?
        get() = report?.let { GameSkillsAnalyzer.analyze(it, focusColor) }
}

class GameReviewViewModel(
    private val app: ApexChessApplication
) : ViewModel() {

    private val _uiState = MutableStateFlow(GameReviewUiState())
    val uiState: StateFlow<GameReviewUiState> = _uiState.asStateFlow()

    private var reviewJob: Job? = null
    private var autoPlayJob: Job? = null
    private var previewJob: Job? = null

    fun loadGame(gameId: Long) {
        reviewJob?.cancel()
        autoPlayJob?.cancel()
        previewJob?.cancel()

        viewModelScope.launch {
            val prefs = app.settingsRepository.settings.first()
            val game = app.gameRepository.getGame(gameId)
            if (game == null) {
                _uiState.update { it.copy(errorMessage = "Game not found") }
                return@launch
            }
            val flipped = game.playerColor == PieceColor.BLACK.name
            val cached = app.gameRepository.loadSavedReview(gameId)

            _uiState.value = GameReviewUiState(
                game = game,
                report = cached,
                selectedSpeed = prefs.reviewSpeed,
                flipped = flipped,
                selectedPlyIndex = if (cached != null && cached.plies.isNotEmpty()) 1 else 0
            )

            if (cached == null) {
                runStockfishReview(prefs.reviewSpeed)
            }
        }
    }

    fun runStockfishReview(speed: ReviewSpeed) {
        val game = _uiState.value.game ?: return
        reviewJob?.cancel()
        autoPlayJob?.cancel()
        previewJob?.cancel()

        reviewJob = viewModelScope.launch {
            _uiState.update {
                it.copy(
                    isAnalyzing = true,
                    selectedSpeed = speed,
                    progress = ReviewProgress(0, 0),
                    errorMessage = null,
                    retryDrill = RetryDrillState()
                )
            }

            if (app.stockfishService.state.value !is EngineState.Ready) {
                val prefs = app.settingsRepository.settings.first()
                app.stockfishService.initialize(prefs.engineThreads, prefs.engineHashMb)
            }

            val moves = reconstructMoves(game.startFen, game.uciMovesJoined)
            if (moves.isEmpty()) {
                _uiState.update { it.copy(isAnalyzing = false, errorMessage = "No moves to review.") }
                return@launch
            }

            val report = app.reviewPipeline.reviewGame(
                moves = moves,
                startFen = game.startFen,
                resultPgn = game.result,
                speed = speed
            ) { progress ->
                _uiState.update { it.copy(progress = progress) }
            }

            app.gameRepository.saveReviewReport(game.id, report)
            val playerAcc = if (game.playerColor == PieceColor.BLACK.name) report.blackAccuracy else report.whiteAccuracy
            app.progressionRepository.recordReviewAccuracy(playerAcc)

            _uiState.update {
                it.copy(
                    report = report,
                    isAnalyzing = false,
                    selectedPlyIndex = if (report.plies.isNotEmpty()) 1 else 0
                )
            }
        }
    }

    fun selectPly(plyIndex: Int) {
        autoPlayJob?.cancel()
        previewJob?.cancel()
        val max = _uiState.value.report?.plies?.size ?: 0
        val clamped = plyIndex.coerceIn(0, max)
        _uiState.update {
            it.copy(
                selectedPlyIndex = clamped,
                isAutoPlaying = false,
                previewBoard = null,
                previewArrows = emptyList()
            )
        }
        playReviewPlyHaptic(clamped)
    }

    private fun playReviewPlyHaptic(plyIndex: Int) {
        val ply = _uiState.value.report?.plies?.getOrNull(plyIndex - 1) ?: return
        viewModelScope.launch {
            val prefs = app.settingsRepository.settings.first()
            val boardBefore = FenCodec.parse(ply.fenBefore)
            val move = MoveGenerator.findMoveByUci(boardBefore, ply.uciMove) ?: return@launch
            val pieceType = boardBefore.pieceAt(move.from)?.type ?: PieceType.PAWN
            val boardAfter = FenCodec.parse(ply.fenAfter)
            app.soundPlayer.playMove(
                pieceType = pieceType,
                move = move,
                isCheck = MoveGenerator.isInCheck(boardAfter),
                isGameOver = false,
                soundEnabled = prefs.soundEnabled,
                hapticsEnabled = prefs.hapticsEnabled,
                hapticIntensity = prefs.hapticIntensity
            )
        }
    }

    fun jumpToNextKeyMoment() {
        val rep = _uiState.value.report ?: return
        val cur = _uiState.value.selectedPlyIndex
        val next = rep.keyMomentPlies.firstOrNull { it.plyIndex > cur }
            ?: rep.keyMomentPlies.firstOrNull()
            ?: return
        selectPly(next.plyIndex)
    }

    fun toggleAutoPlay() {
        if (_uiState.value.isAutoPlaying) {
            autoPlayJob?.cancel()
            _uiState.update { it.copy(isAutoPlaying = false) }
            return
        }
        val total = _uiState.value.report?.plies?.size ?: return
        _uiState.update { it.copy(isAutoPlaying = true, previewBoard = null, previewArrows = emptyList()) }
        autoPlayJob = viewModelScope.launch {
            while (_uiState.value.selectedPlyIndex < total) {
                delay(1100L)
                _uiState.update { it.copy(selectedPlyIndex = (it.selectedPlyIndex + 1).coerceAtMost(total)) }
            }
            _uiState.update { it.copy(isAutoPlaying = false) }
        }
    }

    fun previewBestContinuation() {
        val ply = _uiState.value.currentPly ?: return
        val bestUci = ply.bestMoveUci ?: return
        previewJob?.cancel()
        previewJob = viewModelScope.launch {
            var cursor = FenCodec.parse(ply.fenBefore)
            val bestMove = MoveGenerator.findMoveByUci(cursor, bestUci) ?: return@launch
            cursor = MoveGenerator.applyMove(cursor, bestMove)
            _uiState.update {
                it.copy(
                    previewBoard = cursor,
                    previewArrows = listOf(BoardArrow(bestMove.from, bestMove.to, ArrowStyle.BEST_MOVE))
                )
            }
            // Ask Stockfish for 3 quick follow-up plies from that best move
            val res = app.stockfishService.search(
                SearchParams(fen = cursor.toFen(), depth = 10, moveTimeMs = 120L, multiPv = 1)
            )
            for (uci in res.topLine?.pvMoves.orEmpty().take(3)) {
                delay(700L)
                val next = MoveGenerator.findMoveByUci(cursor, uci) ?: break
                cursor = MoveGenerator.applyMove(cursor, next)
                _uiState.update {
                    it.copy(
                        previewBoard = cursor,
                        previewArrows = listOf(BoardArrow(next.from, next.to, ArrowStyle.BEST_MOVE))
                    )
                }
            }
            delay(1000L)
            _uiState.update { it.copy(previewBoard = null, previewArrows = emptyList()) }
        }
    }

    fun startRetryMistakesDrill() {
        val rep = _uiState.value.report ?: return
        val game = _uiState.value.game
        val focusColor = when (game?.playerColor) {
            PieceColor.BLACK.name -> PieceColor.BLACK
            PieceColor.WHITE.name -> PieceColor.WHITE
            else -> null
        }
        val mistakes = rep.plies.filter {
            it.classification.isKeyError && (focusColor == null || it.moverColor == focusColor)
        }.ifEmpty { rep.plies.filter { it.classification.isKeyError } }

        if (mistakes.isEmpty()) {
            _uiState.update {
                it.copy(errorMessage = "Zero Mistakes, Misses, or Blunders found—flawless game!")
            }
            return
        }

        _uiState.update {
            it.copy(
                retryDrill = RetryDrillState(
                    active = true,
                    targetPlies = mistakes,
                    currentDrillIdx = 0,
                    attemptMessage = "You played ${mistakes[0].sanMove} (${mistakes[0].classification.label}). Find a better move!"
                ),
                previewBoard = null,
                previewArrows = emptyList()
            )
        }
    }

    fun exitRetryDrill() {
        _uiState.update { it.copy(retryDrill = RetryDrillState()) }
    }

    fun submitDrillMove(move: ChessMove) {
        val drill = _uiState.value.retryDrill
        val target = drill.currentTarget ?: return
        if (drill.solved) return

        viewModelScope.launch {
            val prefs = app.settingsRepository.settings.first()
            val boardBefore = FenCodec.parse(target.fenBefore)
            val movingPiece = boardBefore.pieceAt(move.from)?.type ?: PieceType.PAWN
            val attemptedSan = SanFormatter.toSan(boardBefore, move)
            val boardAfter = MoveGenerator.applyMove(boardBefore, move)

            if (target.bestMoveUci != null && move.toUci().equals(target.bestMoveUci, ignoreCase = true)) {
                app.soundPlayer.playMove(
                    pieceType = movingPiece,
                    move = move,
                    isCheck = MoveGenerator.isInCheck(boardAfter),
                    isGameOver = true,
                    isVictory = true,
                    soundEnabled = prefs.soundEnabled,
                    hapticsEnabled = prefs.hapticsEnabled,
                    hapticIntensity = prefs.hapticIntensity
                )
                _uiState.update {
                    it.copy(
                        retryDrill = drill.copy(
                            solved = true,
                            showBestArrow = true,
                            attemptMessage = "Spot on! $attemptedSan is Apex AI's top move."
                        )
                    )
                }
                return@launch
            }

            // Evaluate the user's alternative candidate move with Stockfish
            val res = app.stockfishService.search(
                SearchParams(fen = boardAfter.toFen(), depth = 12, moveTimeMs = 200L, multiPv = 1)
            )
            val top = res.topLine
            val epBefore = target.whiteEpAfter.let {
                // Reconstruct approximate mover EP before using epLoss + after
                val afterMover = if (target.moverColor == PieceColor.WHITE) it else 1.0 - it
                (afterMover + target.epLoss).coerceIn(0.0, 1.0)
            }
            val epAfterAttempt = if (top != null) {
                1.0 - WinProbability.expectedPointsForMover(top.score, top.wdl)
            } else 0.5

            val loss = (epBefore - epAfterAttempt).coerceAtLeast(0.0)
            if (loss <= 0.035) {
                app.soundPlayer.playMove(
                    pieceType = movingPiece,
                    move = move,
                    isCheck = MoveGenerator.isInCheck(boardAfter),
                    isGameOver = true,
                    isVictory = true,
                    soundEnabled = prefs.soundEnabled,
                    hapticsEnabled = prefs.hapticsEnabled,
                    hapticIntensity = prefs.hapticIntensity
                )
                _uiState.update {
                    it.copy(
                        retryDrill = drill.copy(
                            solved = true,
                            showBestArrow = true,
                            attemptMessage = "Great find! $attemptedSan solves the problem (Apex AI's #1 was ${target.bestMoveSan ?: attemptedSan})."
                        )
                    )
                }
            } else {
                app.soundPlayer.play(
                    sound = ChessSound.ILLEGAL,
                    soundEnabled = prefs.soundEnabled,
                    hapticsEnabled = prefs.hapticsEnabled,
                    hapticIntensity = prefs.hapticIntensity
                )
                _uiState.update {
                    it.copy(
                        retryDrill = drill.copy(
                            attemptMessage = "$attemptedSan still loses ground. Try another candidate or tap Show Solution!"
                        )
                    )
                }
            }
        }
    }

    fun revealDrillSolution() {
        val drill = _uiState.value.retryDrill
        val target = drill.currentTarget ?: return
        _uiState.update {
            it.copy(
                retryDrill = drill.copy(
                    solved = true,
                    showBestArrow = true,
                    attemptMessage = "Best move: ${target.bestMoveSan ?: target.bestMoveUci}. ${target.coachExplanation}"
                )
            )
        }
    }

    fun nextDrillPuzzle() {
        val drill = _uiState.value.retryDrill
        val nextIdx = drill.currentDrillIdx + 1
        if (nextIdx >= drill.targetPlies.size) {
            exitRetryDrill()
        } else {
            val next = drill.targetPlies[nextIdx]
            _uiState.update {
                it.copy(
                    retryDrill = drill.copy(
                        currentDrillIdx = nextIdx,
                        solved = false,
                        showBestArrow = false,
                        attemptMessage = "You played ${next.sanMove} (${next.classification.label}). Find a better move!"
                    )
                )
            }
        }
    }

    fun toggleFlip() {
        _uiState.update { it.copy(flipped = !it.flipped) }
    }

    suspend fun importPgnAndSave(pgnText: String): Result<Long> = runCatching {
        val parsed = PgnCodec.parse(pgnText)
        require(parsed.moves.isNotEmpty()) { "PGN contains no legal chess moves." }
        val uciList = parsed.moves.map { it.toUci() }
        val opening = app.openingBook.identifyOpening(uciList)
        val id = app.gameRepository.saveGame(
            GameEntity(
                whiteName = parsed.headers["White"] ?: "White",
                blackName = parsed.headers["Black"] ?: "Black",
                whiteElo = parsed.headers["WhiteElo"]?.toIntOrNull() ?: 1500,
                blackElo = parsed.headers["BlackElo"]?.toIntOrNull() ?: 1500,
                mode = "IMPORTED",
                playerColor = "WHITE",
                result = parsed.result,
                termination = "IMPORTED",
                ecoCode = parsed.headers["ECO"] ?: opening?.eco,
                openingName = parsed.headers["Opening"] ?: opening?.name,
                startFen = parsed.startFen,
                uciMovesJoined = uciList.joinToString(" "),
                pgn = pgnText.trim(),
                timeControlLabel = "PGN"
            )
        )
        id
    }

    private fun reconstructMoves(startFen: String, uciMovesJoined: String): List<ChessMove> {
        var cursor = FenCodec.parse(startFen)
        val out = mutableListOf<ChessMove>()
        for (uci in uciMovesJoined.split(' ').filter { it.isNotBlank() }) {
            val move = MoveGenerator.findMoveByUci(cursor, uci) ?: break
            out.add(move)
            cursor = MoveGenerator.applyMove(cursor, move)
        }
        return out
    }

    override fun onCleared() {
        reviewJob?.cancel()
        autoPlayJob?.cancel()
        previewJob?.cancel()
        super.onCleared()
    }

    class Factory(private val app: ApexChessApplication) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T = GameReviewViewModel(app) as T
    }
}
