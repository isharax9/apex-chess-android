package com.apexchess.app.ui.screens.analysis

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.apexchess.app.ApexChessApplication
import com.apexchess.app.core.chess.BoardState
import com.apexchess.app.core.chess.ChessMove
import com.apexchess.app.core.chess.FenCodec
import com.apexchess.app.core.chess.MoveGenerator
import com.apexchess.app.core.chess.OpeningEntry
import com.apexchess.app.core.chess.PgnCodec
import com.apexchess.app.core.chess.PieceType
import com.apexchess.app.core.chess.SanFormatter
import com.apexchess.app.core.engine.EngineLine
import com.apexchess.app.core.engine.EngineScore
import com.apexchess.app.core.engine.EngineState
import com.apexchess.app.domain.coach.ArrowStyle
import com.apexchess.app.domain.coach.BoardArrow
import com.apexchess.app.domain.review.MoveClassification
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class AnalysisUiState(
    val startFen: String = BoardState.START_FEN,
    val states: List<BoardState> = listOf(BoardState.initial()),
    val moves: List<ChessMove> = emptyList(),
    val sanMoves: List<String> = emptyList(),
    val currentPly: Int = 0,
    val flipped: Boolean = false,
    val multiPvCount: Int = 3,
    val engineEnabled: Boolean = true,
    val showBestArrow: Boolean = true,
    val opening: OpeningEntry? = null,
    val lines: List<EngineLine> = emptyList(),
    val statusMessage: String? = null,
    val gameTitle: String? = null,
    val gameResult: String? = null,
    val plyClassifications: Map<Int, MoveClassification> = emptyMap()
) {
    val currentBoard: BoardState get() = states[currentPly.coerceIn(0, states.lastIndex)]
    val lastMove: ChessMove? get() = if (currentPly in 1..moves.size) moves[currentPly - 1] else null

    val topScore: EngineScore get() = lines.firstOrNull()?.score ?: EngineScore.EQUAL
    val topWdl get() = lines.firstOrNull()?.wdl

    val arrows: List<BoardArrow>
        get() {
            if (!showBestArrow || !engineEnabled) return emptyList()
            val out = mutableListOf<BoardArrow>()
            val top = lines.firstOrNull()?.bestMoveUci
            if (top != null) {
                MoveGenerator.findMoveByUci(currentBoard, top)?.let {
                    out.add(BoardArrow(it.from, it.to, ArrowStyle.BEST_MOVE))
                }
            }
            val second = lines.getOrNull(1)?.bestMoveUci
            if (second != null && second != top) {
                MoveGenerator.findMoveByUci(currentBoard, second)?.let {
                    out.add(BoardArrow(it.from, it.to, ArrowStyle.HINT))
                }
            }
            return out
        }
}

class AnalysisViewModel(
    private val app: ApexChessApplication
) : ViewModel() {

    private val _uiState = MutableStateFlow(AnalysisUiState())
    val uiState: StateFlow<AnalysisUiState> = _uiState.asStateFlow()

    private var collectJob: Job? = null
    private var analysisJob: Job? = null

    init {
        collectJob = viewModelScope.launch {
            app.stockfishService.liveLines.collect { lines ->
                if (_uiState.value.engineEnabled) {
                    _uiState.update { it.copy(lines = lines) }
                }
            }
        }
        restartAnalysis()
    }

    fun onMove(move: ChessMove) {
        val s = _uiState.value
        // Truncate future branch if user explores an alternative line from an earlier ply
        val prefixStates = s.states.subList(0, s.currentPly + 1)
        val prefixMoves = s.moves.subList(0, s.currentPly)
        val prefixSans = s.sanMoves.subList(0, s.currentPly)

        val boardBefore = s.currentBoard
        val movingPiece = boardBefore.pieceAt(move.from)?.type ?: PieceType.PAWN
        val san = SanFormatter.toSan(boardBefore, move)
        val after = MoveGenerator.applyMove(boardBefore, move)
        val outcome = MoveGenerator.evaluateOutcome(after)
        val newMoves = prefixMoves + move
        val opening = if (s.startFen == BoardState.START_FEN) {
            app.openingBook.identifyOpening(newMoves.map { it.toUci() })
        } else null

        _uiState.update {
            it.copy(
                states = prefixStates + after,
                moves = newMoves,
                sanMoves = prefixSans + san,
                currentPly = newMoves.size,
                opening = opening ?: it.opening,
                lines = emptyList(),
                statusMessage = null
            )
        }
        viewModelScope.launch {
            val prefs = app.settingsRepository.settings.first()
            app.soundPlayer.playMove(
                pieceType = movingPiece,
                move = move,
                isCheck = MoveGenerator.isInCheck(after),
                isGameOver = outcome.isOver,
                soundEnabled = prefs.soundEnabled,
                hapticsEnabled = prefs.hapticsEnabled,
                hapticIntensity = prefs.hapticIntensity
            )
        }
        restartAnalysis()
    }

    fun playPvMove(uciMove: String) {
        val m = MoveGenerator.findMoveByUci(_uiState.value.currentBoard, uciMove) ?: return
        onMove(m)
    }

    fun jumpToPly(ply: Int) {
        val max = _uiState.value.moves.size
        _uiState.update {
            it.copy(currentPly = ply.coerceIn(0, max), lines = emptyList())
        }
        restartAnalysis()
    }

    fun loadSavedGame(gameId: Long, initialPly: Int = 0) {
        viewModelScope.launch {
            val game = app.gameRepository.getGame(gameId) ?: return@launch
            val savedReview = app.gameRepository.loadSavedReview(gameId)
            var cursor = FenCodec.parse(game.startFen)
            val states = mutableListOf(cursor)
            val moves = mutableListOf<ChessMove>()
            val sans = mutableListOf<String>()

            if (game.uciMovesJoined.isNotBlank()) {
                for (uci in game.uciMovesJoined.trim().split(' ')) {
                    val m = MoveGenerator.findMoveByUci(cursor, uci) ?: break
                    sans.add(SanFormatter.toSan(cursor, m))
                    cursor = MoveGenerator.applyMove(cursor, m)
                    moves.add(m)
                    states.add(cursor)
                }
            }
            val opening = app.openingBook.identifyOpening(moves.map { it.toUci() })
            val classMap = savedReview?.plies?.associate { it.plyIndex to it.classification }.orEmpty()
            val clampedPly = initialPly.coerceIn(0, moves.size)

            _uiState.update {
                it.copy(
                    startFen = game.startFen,
                    states = states,
                    moves = moves,
                    sanMoves = sans,
                    currentPly = clampedPly,
                    flipped = game.playerColor == "BLACK",
                    opening = opening,
                    lines = emptyList(),
                    gameTitle = "${game.whiteName} – ${game.blackName} ${game.result}",
                    gameResult = game.result,
                    plyClassifications = classMap,
                    statusMessage = null
                )
            }
            restartAnalysis()
        }
    }

    fun resetBoard() {
        _uiState.update {
            it.copy(
                startFen = BoardState.START_FEN,
                states = listOf(BoardState.initial()),
                moves = emptyList(),
                sanMoves = emptyList(),
                currentPly = 0,
                opening = null,
                lines = emptyList(),
                statusMessage = null
            )
        }
        restartAnalysis()
    }

    fun loadFen(fen: String): Boolean {
        return runCatching {
            val board = FenCodec.parse(fen)
            _uiState.update {
                it.copy(
                    startFen = board.toFen(),
                    states = listOf(board),
                    moves = emptyList(),
                    sanMoves = emptyList(),
                    currentPly = 0,
                    opening = null,
                    lines = emptyList(),
                    statusMessage = "Loaded custom FEN"
                )
            }
            restartAnalysis()
            true
        }.getOrElse { err ->
            _uiState.update { it.copy(statusMessage = "Invalid FEN: ${err.message}") }
            false
        }
    }

    fun loadPgn(pgn: String): Boolean {
        return runCatching {
            val parsed = PgnCodec.parse(pgn)
            var cursor = FenCodec.parse(parsed.startFen)
            val states = mutableListOf(cursor)
            for (m in parsed.moves) {
                cursor = MoveGenerator.applyMove(cursor, m)
                states.add(cursor)
            }
            val opening = app.openingBook.identifyOpening(parsed.moves.map { it.toUci() })
            _uiState.update {
                it.copy(
                    startFen = parsed.startFen,
                    states = states,
                    moves = parsed.moves,
                    sanMoves = parsed.sanMoves,
                    currentPly = parsed.moves.size,
                    opening = opening,
                    lines = emptyList(),
                    statusMessage = "Loaded PGN (${parsed.moves.size} plies)"
                )
            }
            restartAnalysis()
            true
        }.getOrElse { err ->
            _uiState.update { it.copy(statusMessage = "Invalid PGN: ${err.message}") }
            false
        }
    }

    fun toggleEngine() {
        val next = !_uiState.value.engineEnabled
        _uiState.update { it.copy(engineEnabled = next, lines = if (next) it.lines else emptyList()) }
        if (next) restartAnalysis() else viewModelScope.launch { app.stockfishService.stop() }
    }

    fun setMultiPv(count: Int) {
        _uiState.update { it.copy(multiPvCount = count.coerceIn(1, 5), lines = emptyList()) }
        restartAnalysis()
    }

    fun toggleFlip() {
        _uiState.update { it.copy(flipped = !it.flipped) }
    }

    fun toggleArrows() {
        _uiState.update { it.copy(showBestArrow = !it.showBestArrow) }
    }

    fun exportPgn(): String {
        val s = _uiState.value
        return PgnCodec.export(
            moves = s.moves,
            startFen = s.startFen,
            whiteName = "Analysis",
            blackName = "Apex AI",
            eco = s.opening?.eco,
            opening = s.opening?.name
        )
    }

    fun pauseEngine() {
        analysisJob?.cancel()
        viewModelScope.launch { app.stockfishService.stop() }
    }

    fun restartAnalysis() {
        analysisJob?.cancel()
        val s = _uiState.value
        if (!s.engineEnabled) return
        val board = s.currentBoard
        val outcome = MoveGenerator.evaluateOutcome(board)
        if (outcome.isOver) {
            viewModelScope.launch { app.stockfishService.stop() }
            return
        }
        analysisJob = viewModelScope.launch {
            if (app.stockfishService.state.value !is EngineState.Ready) {
                val prefs = app.settingsRepository.settings.first()
                app.stockfishService.initialize(prefs.engineThreads, prefs.engineHashMb)
            }
            val legalCount = MoveGenerator.generateLegalMoves(board).size
            app.stockfishService.startInfiniteAnalysis(
                fen = board.toFen(),
                multiPv = minOf(s.multiPvCount, legalCount.coerceAtLeast(1))
            )
        }
    }

    override fun onCleared() {
        analysisJob?.cancel()
        collectJob?.cancel()
        viewModelScope.launch { app.stockfishService.stop() }
        super.onCleared()
    }

    class Factory(private val app: ApexChessApplication) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T = AnalysisViewModel(app) as T
    }
}
