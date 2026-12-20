package com.apexchess.app.ui.screens.play

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.apexchess.app.ApexChessApplication
import com.apexchess.app.core.chess.BoardState
import com.apexchess.app.core.chess.ChessMove
import com.apexchess.app.core.chess.GameOutcome
import com.apexchess.app.core.chess.GameTermination
import com.apexchess.app.core.chess.MoveGenerator
import com.apexchess.app.core.chess.OpeningEntry
import com.apexchess.app.core.chess.PgnCodec
import com.apexchess.app.core.chess.PieceColor
import com.apexchess.app.core.chess.PieceType
import com.apexchess.app.core.chess.SanFormatter
import com.apexchess.app.core.engine.EngineScore
import com.apexchess.app.core.engine.EngineState
import com.apexchess.app.core.engine.SearchParams
import com.apexchess.app.core.engine.WdlScore
import com.apexchess.app.data.local.GameEntity
import com.apexchess.app.data.preferences.ActiveGameSnapshot
import com.apexchess.app.domain.bots.BotCatalog
import com.apexchess.app.domain.bots.BotProfile
import com.apexchess.app.domain.coach.ArrowStyle
import com.apexchess.app.domain.coach.BoardArrow
import com.apexchess.app.domain.coach.CoachFeedback
import com.apexchess.app.domain.coach.CoachHint
import com.apexchess.app.domain.coach.HintLevel
import com.apexchess.app.domain.progression.RatingCategory
import com.apexchess.app.domain.review.MoveClassification
import com.apexchess.app.domain.review.ReviewSpeed
import com.apexchess.app.domain.review.WinProbability
import com.apexchess.app.ui.audio.ChessSound
import com.apexchess.app.ui.audio.ChessSpeechFormatter
import com.apexchess.app.ui.components.QuickReviewPreview
import com.apexchess.app.ui.components.SquareBadge
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

enum class PlayMode(val label: String) {
    BOT("Play vs Bot"),
    COACH("Play with Coach"),
    OTB("Pass & Play")
}

enum class TimeControl(
    val label: String,
    val initialMs: Long,
    val incrementMs: Long,
    val ratingCategory: RatingCategory
) {
    UNLIMITED("Unlimited", 0L, 0L, RatingCategory.RAPID),
    BULLET_1_0("1 min", 60_000L, 0L, RatingCategory.BULLET),
    BULLET_2_1("2 | 1", 2 * 60_000L, 1_000L, RatingCategory.BULLET),
    BLITZ_3_2("3 | 2", 3 * 60_000L, 2_000L, RatingCategory.BLITZ),
    BLITZ_5_0("5 min", 5 * 60_000L, 0L, RatingCategory.BLITZ),
    RAPID_10_0("10 min", 10 * 60_000L, 0L, RatingCategory.RAPID),
    RAPID_15_10("15 | 10", 15 * 60_000L, 10_000L, RatingCategory.RAPID)
}

data class PlayUiState(
    val mode: PlayMode = PlayMode.BOT,
    val bot: BotProfile = BotCatalog.findById("bot_nadia"),
    val playerColor: PieceColor = PieceColor.WHITE,
    val flipped: Boolean = false,
    val timeControl: TimeControl = TimeControl.UNLIMITED,
    val whiteTimeMs: Long = 0L,
    val blackTimeMs: Long = 0L,

    val states: List<BoardState> = listOf(BoardState.initial()),
    val moves: List<ChessMove> = emptyList(),
    val sanMoves: List<String> = emptyList(),
    val viewingPly: Int = 0, // 0 = initial, moves.size = live position

    val opening: OpeningEntry? = null,
    val outcome: GameOutcome = GameOutcome(GameTermination.IN_PROGRESS),
    val savedGameId: Long? = null,

    val isBotThinking: Boolean = false,
    val isCoachEvaluating: Boolean = false,
    val botQuip: String? = null,

    val currentEvalScore: EngineScore = EngineScore.EQUAL,
    val currentWdl: WdlScore? = null,
    val coachFeedback: CoachFeedback? = null,
    val coachReplyComment: String? = null,
    val suggestionArrow: BoardArrow? = null,
    val threatArrows: List<BoardArrow> = emptyList(),
    val activeHint: CoachHint? = null,
    val nextHintLevel: HintLevel = HintLevel.IDEA,
    val usedHintsOrTakebacks: Boolean = false,

    val arrows: List<BoardArrow> = emptyList(),
    val squareBadge: SquareBadge? = null,
    val followUpPreviewBoard: BoardState? = null,
    val showGameOverModal: Boolean = false,
    val eloDeltaLabel: String? = null,
    val quickReview: QuickReviewPreview = QuickReviewPreview()
) {
    val liveBoard: BoardState get() = states.last()
    val displayedBoard: BoardState get() = followUpPreviewBoard ?: states[viewingPly.coerceIn(0, states.lastIndex)]
    val isViewingLive: Boolean get() = followUpPreviewBoard == null && viewingPly == moves.size

    val lastMoveShown: ChessMove?
        get() = if (viewingPly in 1..moves.size) moves[viewingPly - 1] else null

    val isPlayersTurn: Boolean
        get() = when (mode) {
            PlayMode.OTB -> !outcome.isOver
            PlayMode.BOT, PlayMode.COACH -> !outcome.isOver && liveBoard.sideToMove == playerColor
        }
}

class PlayViewModel(
    private val app: ApexChessApplication
) : ViewModel() {

    private val _uiState = MutableStateFlow(PlayUiState())
    val uiState: StateFlow<PlayUiState> = _uiState.asStateFlow()

    private var botTurnJob: Job? = null
    private var clockJob: Job? = null
    private var followUpJob: Job? = null
    private var quickReviewJob: Job? = null
    private var moveFeedbackJob: Job? = null
    @Volatile
    private var isScreenActive: Boolean = true
    private var lastBotEpLoss: Double = 0.0

    // Cached pre-move eval for instant Coach feedback
    private var preMoveEvalFen: String? = null
    private var preMoveBestUci: String? = null
    private var preMoveScore: EngineScore = EngineScore.EQUAL
    private var preMoveWdl: WdlScore? = null
    private var preMoveSecondEp: Double? = null

    fun startNewMatch(
        mode: PlayMode,
        botId: String,
        playerColor: PieceColor,
        timeControl: TimeControl
    ) {
        botTurnJob?.cancel()
        clockJob?.cancel()
        followUpJob?.cancel()
        quickReviewJob?.cancel()
        lastBotEpLoss = 0.0
        preMoveEvalFen = null

        val bot = BotCatalog.findById(botId)
        app.clearActiveGameAsync()
        _uiState.value = PlayUiState(
            mode = mode,
            bot = bot,
            playerColor = playerColor,
            flipped = (mode != PlayMode.OTB && playerColor == PieceColor.BLACK),
            timeControl = timeControl,
            whiteTimeMs = timeControl.initialMs,
            blackTimeMs = timeControl.initialMs,
            botQuip = if (mode == PlayMode.OTB) null else bot.greeting
        )

        viewModelScope.launch {
            ensureEngineReady()
            app.stockfishService.newGame()
            if (timeControl != TimeControl.UNLIMITED) startClockLoop()

            val current = _uiState.value
            if (current.mode != PlayMode.OTB && current.playerColor == PieceColor.BLACK) {
                triggerBotMove()
            } else if (current.mode == PlayMode.COACH) {
                preEvaluatePositionForCoach(current.liveBoard)
                val prefs = app.settingsRepository.settings.first()
                if (isScreenActive) {
                    app.coachVoiceSpeaker.speak("Hello there. Play any move at all, this game is just for practice.", prefs.coachVoiceEnabled)
                }
            }
        }
    }

    /**
     * Restores an interrupted match seamlessly from its saved ActiveGameSnapshot.
     */
    fun resumeSavedGame(snapshot: ActiveGameSnapshot) {
        botTurnJob?.cancel()
        clockJob?.cancel()
        followUpJob?.cancel()
        quickReviewJob?.cancel()
        lastBotEpLoss = 0.0
        preMoveEvalFen = null

        val mode = runCatching { PlayMode.valueOf(snapshot.modeName) }.getOrDefault(PlayMode.BOT)
        val bot = BotCatalog.findById(snapshot.botId)
        val playerColor = runCatching { PieceColor.valueOf(snapshot.playerColorName) }.getOrDefault(PieceColor.WHITE)
        val tc = runCatching { TimeControl.valueOf(snapshot.timeControlName) }.getOrDefault(TimeControl.UNLIMITED)

        val states = mutableListOf(BoardState.initial())
        val moves = mutableListOf<ChessMove>()
        val sans = mutableListOf<String>()
        var cursor = BoardState.initial()

        if (snapshot.uciMovesJoined.isNotBlank()) {
            for (uci in snapshot.uciMovesJoined.trim().split(' ')) {
                val m = MoveGenerator.findMoveByUci(cursor, uci) ?: break
                sans.add(SanFormatter.toSan(cursor, m))
                cursor = MoveGenerator.applyMove(cursor, m)
                moves.add(m)
                states.add(cursor)
            }
        }

        val outcome = MoveGenerator.evaluateOutcome(cursor)
        val opening = app.openingBook.identifyOpening(moves.map { it.toUci() })

        _uiState.value = PlayUiState(
            mode = mode,
            bot = bot,
            playerColor = playerColor,
            flipped = snapshot.flipped,
            timeControl = tc,
            whiteTimeMs = snapshot.whiteTimeMs,
            blackTimeMs = snapshot.blackTimeMs,
            states = states,
            moves = moves,
            sanMoves = sans,
            viewingPly = moves.size,
            opening = opening,
            outcome = outcome,
            usedHintsOrTakebacks = snapshot.usedHintsOrTakebacks,
            botQuip = if (mode == PlayMode.OTB) null else "Welcome back! Picking up right where we left off."
        )

        if (outcome.isOver) {
            handleGameFinished(outcome)
            return
        }

        viewModelScope.launch {
            ensureEngineReady()
            app.stockfishService.newGame()
            if (tc != TimeControl.UNLIMITED) startClockLoop()

            val current = _uiState.value
            if (current.mode != PlayMode.OTB && current.liveBoard.sideToMove != current.playerColor) {
                triggerBotMove()
            } else if (current.mode == PlayMode.COACH) {
                preEvaluatePositionForCoach(current.liveBoard)
            }
        }
    }

    private fun persistActiveSnapshot() {
        val s = _uiState.value
        if (s.outcome.isOver || s.moves.isEmpty()) return
        app.saveActiveGameAsync(
            ActiveGameSnapshot(
                modeName = s.mode.name,
                botId = s.bot.id,
                playerColorName = s.playerColor.name,
                timeControlName = s.timeControl.name,
                uciMovesJoined = s.moves.joinToString(" ") { it.toUci() },
                whiteTimeMs = s.whiteTimeMs,
                blackTimeMs = s.blackTimeMs,
                flipped = s.flipped,
                usedHintsOrTakebacks = s.usedHintsOrTakebacks,
                openingName = s.opening?.name,
                updatedAtEpochMs = System.currentTimeMillis()
            )
        )
    }

    fun onPlayerMove(move: ChessMove) {
        val state = _uiState.value
        if (!state.isViewingLive || state.outcome.isOver || state.isBotThinking) return
        if (state.mode != PlayMode.OTB && state.liveBoard.sideToMove != state.playerColor) return

        followUpJob?.cancel()
        val boardBefore = state.liveBoard
        val san = SanFormatter.toSan(boardBefore, move)
        val boardAfter = MoveGenerator.applyMove(boardBefore, move)
        val newMoves = state.moves + move
        val newSanMoves = state.sanMoves + san
        val newStates = state.states + boardAfter
        val outcome = MoveGenerator.evaluateOutcome(boardAfter)
        val opening = app.openingBook.identifyOpening(newMoves.map { it.toUci() })

        // Apply increment for side that just moved
        val (wTime, bTime) = if (state.timeControl != TimeControl.UNLIMITED) {
            if (boardBefore.sideToMove == PieceColor.WHITE) {
                (state.whiteTimeMs + state.timeControl.incrementMs) to state.blackTimeMs
            } else {
                state.whiteTimeMs to (state.blackTimeMs + state.timeControl.incrementMs)
            }
        } else {
            state.whiteTimeMs to state.blackTimeMs
        }

        _uiState.update {
            it.copy(
                states = newStates,
                moves = newMoves,
                sanMoves = newSanMoves,
                viewingPly = newMoves.size,
                opening = opening ?: it.opening,
                outcome = outcome,
                whiteTimeMs = wTime,
                blackTimeMs = bTime,
                activeHint = null,
                nextHintLevel = HintLevel.IDEA,
                arrows = emptyList(),
                squareBadge = null,
                followUpPreviewBoard = null
            )
        }

        playSoundForMove(boardBefore, move, boardAfter, outcome, state.mode, state.playerColor)

        if (outcome.isOver) {
            handleGameFinished(outcome)
            return
        }
        persistActiveSnapshot()

        when (state.mode) {
            PlayMode.OTB -> Unit
            PlayMode.BOT -> triggerBotMove()
            PlayMode.COACH -> {
                evaluateCoachMoveThenBotReply(boardBefore, move, boardAfter, newMoves.map { it.toUci() })
            }
        }
    }

    private fun evaluateCoachMoveThenBotReply(
        boardBefore: BoardState,
        playedMove: ChessMove,
        boardAfter: BoardState,
        uciHistoryAfter: List<String>
    ) {
        botTurnJob?.cancel()
        botTurnJob = viewModelScope.launch {
            ensureEngineReady()
            _uiState.update { it.copy(isCoachEvaluating = true) }

            // Ensure we have pre-move baseline (re-compute if not cached yet)
            val beforeFen = boardBefore.toFen()
            if (preMoveEvalFen != beforeFen) {
                preEvaluatePositionForCoach(boardBefore)
            }

            // Evaluate position after player's move (from opponent's perspective)
            val afterSearch = app.stockfishService.search(
                SearchParams(
                    fen = boardAfter.toFen(),
                    depth = 13,
                    moveTimeMs = 240L,
                    multiPv = 1,
                    limitStrength = false,
                    skillLevel = 20
                )
            )
            val afterTop = afterSearch.topLine
            val scoreAfterOpp = afterTop?.score ?: EngineScore.EQUAL
            val wdlAfterOpp = afterTop?.wdl
            val refutationPv = afterTop?.pvMoves.orEmpty()

            val feedback = app.coachEngine.buildFeedback(
                boardBefore = boardBefore,
                playedMove = playedMove,
                uciHistoryAfter = uciHistoryAfter,
                bestMoveUci = preMoveBestUci,
                scoreBefore = preMoveScore,
                wdlBefore = preMoveWdl,
                scoreAfterForOpponent = scoreAfterOpp,
                wdlAfterForOpponent = wdlAfterOpp,
                secondBestEp = preMoveSecondEp,
                refutationPvUci = refutationPv,
                previousOpponentEpLoss = lastBotEpLoss
            )

            _uiState.update {
                it.copy(
                    isCoachEvaluating = false,
                    coachFeedback = feedback,
                    currentEvalScore = scoreAfterOpp,
                    currentWdl = wdlAfterOpp,
                    arrows = feedback.arrows,
                    squareBadge = SquareBadge(playedMove.to, feedback.classification)
                )
            }

            val prefs = app.settingsRepository.settings.first()
            if (isScreenActive) {
                app.coachVoiceSpeaker.speak(feedback.explanation, prefs.coachVoiceEnabled)
            }

            // Short breathing room so player sees Coach badge before bot responds (unless they hit Retry!)
            delay(if (feedback.canRetry) 1400L else 550L)

            // Verify user didn't take back the move while waiting
            if (_uiState.value.liveBoard.zobristHash == boardAfter.zobristHash && !_uiState.value.outcome.isOver) {
                triggerBotMove()
            }
        }
    }

    private fun triggerBotMove() {
        botTurnJob?.cancel()
        botTurnJob = viewModelScope.launch {
            ensureEngineReady()
            _uiState.update { it.copy(isBotThinking = true) }

            val snapshot = _uiState.value
            val boardBeforeBot = snapshot.liveBoard
            if (snapshot.outcome.isOver) {
                _uiState.update { it.copy(isBotThinking = false) }
                return@launch
            }

            val startMs = System.currentTimeMillis()
            val uciHistory = snapshot.moves.map { it.toUci() }

            // Measure pre-bot EP in Coach mode so we can detect opponent blunders (Miss detection)
            var epBeforeBot = 0.5
            if (snapshot.mode == PlayMode.COACH) {
                val quick = app.stockfishService.search(
                    SearchParams(fen = boardBeforeBot.toFen(), depth = 10, moveTimeMs = 120L, multiPv = 1)
                )
                epBeforeBot = quick.topLine?.let {
                    WinProbability.expectedPointsForMover(it.score, it.wdl)
                } ?: 0.5
            }

            val decision = app.botMoveSelector.selectMove(
                bot = snapshot.bot,
                board = boardBeforeBot,
                uciHistory = uciHistory,
                engine = app.stockfishService
            )

            // Natural pacing so moves feel smooth, not instantaneous teleport
            val elapsed = System.currentTimeMillis() - startMs
            val minThink = if (snapshot.bot.elo < 1000) 450L else 320L
            if (elapsed < minThink) delay(minThink - elapsed)

            val botMove = decision.move
            val san = SanFormatter.toSan(boardBeforeBot, botMove)
            val boardAfterBot = MoveGenerator.applyMove(boardBeforeBot, botMove)
            val newMoves = snapshot.moves + botMove
            val newSanMoves = snapshot.sanMoves + san
            val newStates = snapshot.states + boardAfterBot
            val outcome = MoveGenerator.evaluateOutcome(boardAfterBot)
            val opening = app.openingBook.identifyOpening(newMoves.map { it.toUci() })

            val (wTime, bTime) = if (snapshot.timeControl != TimeControl.UNLIMITED) {
                if (boardBeforeBot.sideToMove == PieceColor.WHITE) {
                    (snapshot.whiteTimeMs + snapshot.timeControl.incrementMs) to snapshot.blackTimeMs
                } else {
                    snapshot.whiteTimeMs to (snapshot.blackTimeMs + snapshot.timeControl.incrementMs)
                }
            } else {
                snapshot.whiteTimeMs to snapshot.blackTimeMs
            }

            val replyComment = if (snapshot.mode == PlayMode.COACH) {
                app.coachEngine.generateCoachReplyComment(boardBeforeBot, botMove, boardAfterBot)
            } else null

            _uiState.update {
                it.copy(
                    states = newStates,
                    moves = newMoves,
                    sanMoves = newSanMoves,
                    viewingPly = newMoves.size,
                    opening = opening ?: it.opening,
                    outcome = outcome,
                    whiteTimeMs = wTime,
                    blackTimeMs = bTime,
                    isBotThinking = false,
                    botQuip = decision.quip ?: it.botQuip,
                    coachReplyComment = replyComment ?: it.coachReplyComment
                )
            }

            playSoundForMove(boardBeforeBot, botMove, boardAfterBot, outcome, snapshot.mode, snapshot.playerColor)

            if (outcome.isOver) {
                handleGameFinished(outcome)
                return@launch
            }
            persistActiveSnapshot()

            // Pre-compute baseline evaluation for player's upcoming turn (for Eval Bar & instant Coach feedback)
            val prefs = app.settingsRepository.settings.first()
            if (isScreenActive && replyComment != null && prefs.coachVoiceEnabled) {
                app.coachVoiceSpeaker.speak(replyComment, true, android.speech.tts.TextToSpeech.QUEUE_ADD)
            }
            if (snapshot.mode == PlayMode.COACH || prefs.showEvalBarInBotGames) {
                val playerLine = preEvaluatePositionForCoach(boardAfterBot)
                if (snapshot.mode == PlayMode.COACH && playerLine != null) {
                    val botEpAfter = 1.0 - WinProbability.expectedPointsForMover(playerLine.first, playerLine.second)
                    lastBotEpLoss = (epBeforeBot - botEpAfter).coerceAtLeast(0.0)
                }
            }
        }
    }

    private suspend fun preEvaluatePositionForCoach(board: BoardState): Pair<EngineScore, WdlScore?>? {
        val legal = MoveGenerator.generateLegalMoves(board)
        if (legal.isEmpty()) return null
        val res = app.stockfishService.search(
            SearchParams(
                fen = board.toFen(),
                depth = 13,
                moveTimeMs = 240L,
                multiPv = minOf(2, legal.size),
                limitStrength = false,
                skillLevel = 20
            )
        )
        val l1 = res.lines.firstOrNull { it.multiPv == 1 } ?: res.topLine
        val l2 = res.lines.firstOrNull { it.multiPv == 2 }
        preMoveEvalFen = board.toFen()
        preMoveBestUci = l1?.bestMoveUci ?: res.bestMoveUci
        preMoveScore = l1?.score ?: EngineScore.EQUAL
        preMoveWdl = l1?.wdl
        preMoveSecondEp = l2?.let { WinProbability.expectedPointsForMover(it.score, it.wdl) }

        val suggArrow = preMoveBestUci?.let { uci ->
            MoveGenerator.findMoveByUci(board, uci)?.let { m ->
                BoardArrow(m.from, m.to, ArrowStyle.BEST_MOVE)
            }
        }
        val threats = if (_uiState.value.mode == PlayMode.COACH) {
            app.coachEngine.detectOpponentThreats(board, _uiState.value.playerColor)
        } else emptyList()

        _uiState.update {
            it.copy(
                currentEvalScore = preMoveScore,
                currentWdl = preMoveWdl,
                suggestionArrow = suggArrow,
                threatArrows = threats
            )
        }
        return preMoveScore to preMoveWdl
    }

    fun requestHint() {
        val state = _uiState.value
        if (!state.isPlayersTurn || state.isBotThinking || state.outcome.isOver) return
        viewModelScope.launch {
            ensureEngineReady()
            // In Standard Bot / OTB mode, tapping Hint immediately draws Stockfish's pv[0] best-move arrow.
            // In Coach mode, step progressively through Idea -> Piece -> Exact Move.
            val level = if (state.mode == PlayMode.COACH) state.nextHintLevel else HintLevel.EXACT_MOVE
            val hint = app.coachEngine.generateHint(state.liveBoard, level, app.stockfishService)
            val next = if (state.mode == PlayMode.COACH) {
                when (level) {
                    HintLevel.IDEA -> HintLevel.PIECE
                    HintLevel.PIECE -> HintLevel.EXACT_MOVE
                    HintLevel.EXACT_MOVE -> HintLevel.EXACT_MOVE
                }
            } else {
                HintLevel.EXACT_MOVE
            }
            _uiState.update {
                it.copy(
                    activeHint = hint,
                    nextHintLevel = next,
                    usedHintsOrTakebacks = true,
                    arrows = listOfNotNull(hint.arrow)
                )
            }
            val prefs = app.settingsRepository.settings.first()
            if (isScreenActive && prefs.coachVoiceEnabled && state.mode == PlayMode.COACH) {
                app.coachVoiceSpeaker.speak(hint.message, true)
            }
        }
    }

    fun stepBack() {
        val s = _uiState.value
        if (s.viewingPly > 0) jumpToPly(s.viewingPly - 1)
    }

    fun stepForward() {
        val s = _uiState.value
        if (s.viewingPly < s.moves.size) jumpToPly(s.viewingPly + 1)
    }

    fun refreshEvalBar() {
        val s = _uiState.value
        if (s.outcome.isOver || s.isBotThinking) return
        viewModelScope.launch {
            ensureEngineReady()
            preEvaluatePositionForCoach(s.liveBoard)
        }
    }

    fun exportCurrentPgn(): String {
        val state = _uiState.value
        val whiteName = when {
            state.mode == PlayMode.OTB -> "White"
            state.playerColor == PieceColor.WHITE -> "You"
            else -> state.bot.name
        }
        val blackName = when {
            state.mode == PlayMode.OTB -> "Black"
            state.playerColor == PieceColor.BLACK -> "You"
            else -> state.bot.name
        }
        return PgnCodec.export(
            moves = state.moves,
            whiteName = whiteName,
            blackName = blackName,
            result = state.outcome.pgnResult,
            event = "Apex Chess · ${state.mode.label}",
            eco = state.opening?.eco,
            opening = state.opening?.name
        )
    }

    fun takeBackMove() {
        botTurnJob?.cancel()
        followUpJob?.cancel()
        val state = _uiState.value
        if (state.moves.isEmpty() || state.outcome.isOver) return

        // In Bot/Coach mode, roll back to the player's last decision point (1 ply if bot hasn't moved, 2 plies if bot replied)
        val pliesToPop = when {
            state.mode == PlayMode.OTB -> 1
            state.liveBoard.sideToMove == state.playerColor && state.moves.size >= 2 -> 2
            else -> 1
        }.coerceAtMost(state.moves.size)

        val newMoves = state.moves.dropLast(pliesToPop)
        val newSans = state.sanMoves.dropLast(pliesToPop)
        val newStates = state.states.dropLast(pliesToPop)

        _uiState.update {
            it.copy(
                states = newStates,
                moves = newMoves,
                sanMoves = newSans,
                viewingPly = newMoves.size,
                isBotThinking = false,
                isCoachEvaluating = false,
                coachFeedback = null,
                activeHint = null,
                nextHintLevel = HintLevel.IDEA,
                arrows = emptyList(),
                squareBadge = null,
                followUpPreviewBoard = null,
                usedHintsOrTakebacks = true
            )
        }

        if (_uiState.value.moves.isEmpty()) {
            app.clearActiveGameAsync()
        } else {
            persistActiveSnapshot()
        }

        if (_uiState.value.mode == PlayMode.COACH) {
            viewModelScope.launch {
                ensureEngineReady()
                preEvaluatePositionForCoach(_uiState.value.liveBoard)
            }
        }
    }

    fun showRefutationFollowUp() {
        val state = _uiState.value
        val pv = state.coachFeedback?.refutationPvUci.orEmpty()
        if (pv.isEmpty()) return
        followUpJob?.cancel()
        followUpJob = viewModelScope.launch {
            var cursor = state.liveBoard
            for (uci in pv.take(5)) {
                val m = MoveGenerator.findMoveByUci(cursor, uci) ?: break
                cursor = MoveGenerator.applyMove(cursor, m)
                _uiState.update {
                    it.copy(
                        followUpPreviewBoard = cursor,
                        arrows = listOf(BoardArrow(m.from, m.to, ArrowStyle.THREAT))
                    )
                }
                delay(750L)
            }
            delay(900L)
            _uiState.update { it.copy(followUpPreviewBoard = null) }
        }
    }

    fun jumpToPly(ply: Int) {
        followUpJob?.cancel()
        _uiState.update {
            it.copy(
                viewingPly = ply.coerceIn(0, it.moves.size),
                followUpPreviewBoard = null
            )
        }
    }

    fun toggleFlip() {
        _uiState.update { it.copy(flipped = !it.flipped) }
    }

    fun abortMatch() {
        isScreenActive = false
        clockJob?.cancel()
        botTurnJob?.cancel()
        followUpJob?.cancel()
        quickReviewJob?.cancel()
        moveFeedbackJob?.cancel()
        app.coachVoiceSpeaker.stop()
        app.clearActiveGameAsync()
    }

    fun resign() {
        val state = _uiState.value
        if (state.outcome.isOver) return
        botTurnJob?.cancel()
        val winner = if (state.mode == PlayMode.OTB) state.liveBoard.sideToMove.opposite else state.playerColor.opposite
        val outcome = GameOutcome(GameTermination.RESIGNED, winner = winner)
        _uiState.update { it.copy(outcome = outcome, isBotThinking = false) }
        handleGameFinished(outcome)
    }

    fun declareDraw() {
        val state = _uiState.value
        if (state.outcome.isOver) return
        botTurnJob?.cancel()
        val outcome = GameOutcome(GameTermination.DRAW_AGREED, winner = null)
        _uiState.update { it.copy(outcome = outcome, isBotThinking = false) }
        handleGameFinished(outcome)
    }

    fun dismissGameOverModal() {
        _uiState.update { it.copy(showGameOverModal = false) }
    }

    private fun handleGameFinished(outcome: GameOutcome) {
        clockJob?.cancel()
        botTurnJob?.cancel()
        quickReviewJob?.cancel()
        app.clearActiveGameAsync()
        _uiState.update {
            it.copy(
                showGameOverModal = true,
                quickReview = QuickReviewPreview(isLoading = it.moves.isNotEmpty())
            )
        }
        viewModelScope.launch {
            val prefs = app.settingsRepository.settings.first()
            val state = _uiState.value
            val isVictory = when {
                outcome.winner == null -> null
                state.mode == PlayMode.OTB -> true
                else -> outcome.winner == state.playerColor
            }
            // Only play standalone GAME_END sound/haptic for non-move terminations (resign/draw/timeout);
            // checkmate & stalemate already fired their finale through playSoundForMove!
            if (outcome.termination != GameTermination.CHECKMATE && outcome.termination != GameTermination.STALEMATE) {
                val endSig = when (isVictory) {
                    true -> com.apexchess.app.ui.audio.PieceHapticCatalog.checkmateVictorySignature()
                    false -> com.apexchess.app.ui.audio.PieceHapticCatalog.defeatSignature()
                    null -> com.apexchess.app.ui.audio.PieceHapticCatalog.drawSignature()
                }
                app.soundPlayer.previewEventSignature(
                    signature = endSig,
                    sound = ChessSound.GAME_END,
                    soundEnabled = prefs.soundEnabled,
                    hapticsEnabled = prefs.hapticsEnabled,
                    hapticIntensity = prefs.hapticIntensity
                )
                if (isScreenActive && prefs.announceMovesEnabled) {
                    val spokenEnd = when (outcome.termination) {
                        GameTermination.RESIGNED -> if (isVictory == true) "Opponent resigned. You win!" else "Game resigned."
                        GameTermination.TIMEOUT -> if (outcome.winner == PieceColor.WHITE) "Time out. White wins." else "Time out. Black wins."
                        else -> "Game drawn."
                    }
                    app.coachVoiceSpeaker.speakRaw(spokenEnd, true)
                }
            }
            val whiteName = when {
                state.mode == PlayMode.OTB -> "White"
                state.playerColor == PieceColor.WHITE -> "You"
                else -> state.bot.name
            }
            val blackName = when {
                state.mode == PlayMode.OTB -> "Black"
                state.playerColor == PieceColor.BLACK -> "You"
                else -> state.bot.name
            }
            val currentProfile = app.progressionRepository.getOrCreateProfile()
            val playerCurrentRating = when (state.timeControl.ratingCategory) {
                RatingCategory.BULLET -> currentProfile.bulletElo
                RatingCategory.BLITZ -> currentProfile.blitzElo
                else -> currentProfile.rapidElo
            }
            val whiteElo = if (state.mode != PlayMode.OTB && state.playerColor == PieceColor.BLACK) state.bot.elo else playerCurrentRating
            val blackElo = if (state.mode != PlayMode.OTB && state.playerColor == PieceColor.WHITE) state.bot.elo else playerCurrentRating

            val dateStr = SimpleDateFormat("yyyy.MM.dd", Locale.US).format(Date())
            val pgn = PgnCodec.export(
                moves = state.moves,
                whiteName = whiteName,
                blackName = blackName,
                result = outcome.pgnResult,
                event = "Apex Chess · ${state.mode.label}",
                date = dateStr,
                eco = state.opening?.eco,
                opening = state.opening?.name
            )

            val savedId = if (state.moves.isNotEmpty()) {
                app.gameRepository.saveGame(
                    GameEntity(
                        whiteName = whiteName,
                        blackName = blackName,
                        whiteElo = whiteElo,
                        blackElo = blackElo,
                        mode = state.mode.name,
                        playerColor = if (state.mode == PlayMode.OTB) "BOTH" else state.playerColor.name,
                        botId = if (state.mode == PlayMode.OTB) null else state.bot.id,
                        result = outcome.pgnResult,
                        termination = outcome.termination.name,
                        ecoCode = state.opening?.eco,
                        openingName = state.opening?.name,
                        startFen = BoardState.START_FEN,
                        uciMovesJoined = state.moves.joinToString(" ") { it.toUci() },
                        pgn = pgn,
                        timeControlLabel = state.timeControl.label
                    )
                )
            } else null

            // Update bot crowns + local Rapid/Blitz/Bullet Elo, Daily Streak & Awards
            var eloDeltaText: String? = null
            if (state.mode != PlayMode.OTB && state.moves.isNotEmpty()) {
                val playerWon = outcome.winner == state.playerColor
                val isDraw = outcome.winner == null
                val crownTier = when {
                    !playerWon -> 0
                    state.mode == PlayMode.COACH || state.usedHintsOrTakebacks -> 1
                    prefs.showEvalBarInBotGames -> 2
                    else -> 3
                }
                app.gameRepository.recordBotMatchResult(state.bot.id, playerWon, isDraw, crownTier)
                val delta = app.progressionRepository.recordGameCompleted(
                    category = state.timeControl.ratingCategory,
                    opponentElo = state.bot.elo,
                    playerWon = playerWon,
                    isDraw = isDraw,
                    wasCheckmate = outcome.termination == GameTermination.CHECKMATE
                )
                val updatedProfile = app.progressionRepository.getOrCreateProfile()
                val newRating = when (state.timeControl.ratingCategory) {
                    RatingCategory.BULLET -> updatedProfile.bulletElo
                    RatingCategory.BLITZ -> updatedProfile.blitzElo
                    else -> updatedProfile.rapidElo
                }
                val sign = if (delta >= 0) "+" else ""
                eloDeltaText = "${state.timeControl.ratingCategory.label} $newRating ($sign$delta)"
            } else {
                app.progressionRepository.recordGameCompleted(
                    category = null,
                    opponentElo = null,
                    playerWon = outcome.winner != null,
                    isDraw = outcome.winner == null,
                    wasCheckmate = outcome.termination == GameTermination.CHECKMATE
                )
            }

            val endQuip = if (state.mode != PlayMode.OTB) {
                when (outcome.winner) {
                    state.playerColor -> state.bot.defeatQuip
                    state.playerColor.opposite -> state.bot.victoryQuip
                    else -> "Hard-fought draw! Good game."
                }
            } else null

            _uiState.update {
                it.copy(
                    savedGameId = savedId,
                    eloDeltaLabel = eloDeltaText,
                    botQuip = endQuip ?: it.botQuip
                )
            }

            // Launch instant on-device quick review pass for the Game Over modal preview
            if (savedId != null && state.moves.isNotEmpty()) {
                launchQuickReviewPreview(savedId, state.moves, outcome.pgnResult, state.playerColor, state.mode)
            }
        }
    }

    private fun launchQuickReviewPreview(
        gameId: Long,
        moves: List<ChessMove>,
        resultPgn: String,
        playerColor: PieceColor,
        mode: PlayMode
    ) {
        quickReviewJob?.cancel()
        quickReviewJob = viewModelScope.launch {
            runCatching {
                ensureEngineReady()
                val report = app.reviewPipeline.reviewGame(
                    moves = moves,
                    resultPgn = resultPgn,
                    speed = ReviewSpeed.FAST
                )
                app.gameRepository.saveReviewReport(gameId, report)

                val focusColor = if (mode == PlayMode.OTB) PieceColor.WHITE else playerColor
                val counts = if (focusColor == PieceColor.WHITE) report.whiteCounts else report.blackCounts
                val acc = if (focusColor == PieceColor.WHITE) report.whiteAccuracy else report.blackAccuracy
                app.progressionRepository.recordReviewAccuracy(acc)

                val bestCount = (counts[MoveClassification.BEST] ?: 0) +
                    (counts[MoveClassification.GREAT] ?: 0) +
                    (counts[MoveClassification.BRILLIANT] ?: 0)
                val excCount = counts[MoveClassification.EXCELLENT] ?: 0
                val errCount = (counts[MoveClassification.MISTAKE] ?: 0) +
                    (counts[MoveClassification.MISS] ?: 0) +
                    (counts[MoveClassification.BLUNDER] ?: 0)

                val takeaway = when {
                    acc >= 90.0 -> "Clinical accuracy (${String.format("%.1f", acc)}%)! You controlled the key moments."
                    errCount == 0 -> "Super clean game with zero major mistakes—strong tactical discipline!"
                    errCount <= 2 -> "Solid play with $bestCount best moves. Check your $errCount key error${if (errCount == 1) "" else "s"} in Game Review!"
                    else -> "Good battle! Review your $errCount turning points to sharpen your tactics."
                }

                _uiState.update {
                    it.copy(
                        quickReview = QuickReviewPreview(
                            isLoading = false,
                            bestCount = bestCount,
                            excellentCount = excCount,
                            errorCount = errCount,
                            accuracyPercent = acc,
                            coachTakeaway = takeaway
                        )
                    )
                }
            }.onFailure {
                _uiState.update {
                    it.copy(
                        quickReview = QuickReviewPreview(
                            isLoading = false,
                            coachTakeaway = "Tap Game Review below for full move-by-move Apex AI analysis!"
                        )
                    )
                }
            }
        }
    }

    private fun startClockLoop() {
        clockJob?.cancel()
        clockJob = viewModelScope.launch {
            while (true) {
                delay(100L)
                val s = _uiState.value
                if (s.outcome.isOver || s.moves.isEmpty()) continue
                if (s.liveBoard.sideToMove == PieceColor.WHITE) {
                    val next = (s.whiteTimeMs - 100L).coerceAtLeast(0L)
                    if (next == 0L) {
                        val out = GameOutcome(GameTermination.TIMEOUT, winner = PieceColor.BLACK)
                        _uiState.update { it.copy(whiteTimeMs = 0L, outcome = out) }
                        handleGameFinished(out)
                        break
                    } else {
                        _uiState.update { it.copy(whiteTimeMs = next) }
                    }
                } else {
                    val next = (s.blackTimeMs - 100L).coerceAtLeast(0L)
                    if (next == 0L) {
                        val out = GameOutcome(GameTermination.TIMEOUT, winner = PieceColor.WHITE)
                        _uiState.update { it.copy(blackTimeMs = 0L, outcome = out) }
                        handleGameFinished(out)
                        break
                    } else {
                        _uiState.update { it.copy(blackTimeMs = next) }
                    }
                }
            }
        }
    }

    private fun playSoundForMove(
        boardBefore: BoardState,
        move: ChessMove,
        boardAfter: BoardState,
        outcome: GameOutcome,
        mode: PlayMode,
        playerColor: PieceColor
    ) {
        moveFeedbackJob?.cancel()
        moveFeedbackJob = viewModelScope.launch {
            val prefs = app.settingsRepository.settings.first()
            val movingPiece = boardBefore.pieceAt(move.from)?.type ?: PieceType.PAWN
            val isCheck = MoveGenerator.isInCheck(boardAfter)
            val isVictory = if (outcome.isOver) {
                when {
                    outcome.winner == null -> null
                    mode == PlayMode.OTB -> true
                    else -> outcome.winner == playerColor
                }
            } else null

            app.soundPlayer.playMove(
                pieceType = movingPiece,
                move = move,
                isCheck = isCheck,
                isGameOver = outcome.isOver,
                isVictory = isVictory,
                soundEnabled = prefs.soundEnabled,
                hapticsEnabled = prefs.hapticsEnabled,
                hapticIntensity = prefs.hapticIntensity
            )

            if (isScreenActive && prefs.announceMovesEnabled) {
                val spoken = ChessSpeechFormatter.formatMoveAnnouncement(
                    boardBefore = boardBefore,
                    move = move,
                    boardAfter = boardAfter,
                    outcome = outcome
                )
                app.coachVoiceSpeaker.speakRaw(spoken, enabled = true)
            }
        }
    }

    private suspend fun ensureEngineReady() {
        if (app.stockfishService.state.value !is EngineState.Ready) {
            val prefs = app.settingsRepository.settings.first()
            app.stockfishService.initialize(prefs.engineThreads, prefs.engineHashMb)
        }
    }

    override fun onCleared() {
        isScreenActive = false
        persistActiveSnapshot()
        app.coachVoiceSpeaker.stop()
        botTurnJob?.cancel()
        clockJob?.cancel()
        followUpJob?.cancel()
        quickReviewJob?.cancel()
        moveFeedbackJob?.cancel()
        super.onCleared()
    }

    class Factory(private val app: ApexChessApplication) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T = PlayViewModel(app) as T
    }
}
