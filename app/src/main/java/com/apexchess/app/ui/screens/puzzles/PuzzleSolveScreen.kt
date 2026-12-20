package com.apexchess.app.ui.screens.puzzles

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Lightbulb
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.min
import com.apexchess.app.ApexChessApplication
import com.apexchess.app.core.chess.BoardState
import com.apexchess.app.core.chess.ChessMove
import com.apexchess.app.core.chess.FenCodec
import com.apexchess.app.core.chess.MoveGenerator
import com.apexchess.app.core.chess.PieceColor
import com.apexchess.app.core.chess.PieceType
import com.apexchess.app.core.chess.SanFormatter
import com.apexchess.app.core.engine.EngineState
import com.apexchess.app.data.preferences.AppSettings
import com.apexchess.app.domain.coach.ArrowStyle
import com.apexchess.app.domain.coach.BoardArrow
import com.apexchess.app.domain.puzzles.ChessPuzzle
import com.apexchess.app.domain.puzzles.PuzzleMoveVerdict
import com.apexchess.app.domain.puzzles.PuzzleSource
import com.apexchess.app.ui.audio.ChessSound
import com.apexchess.app.ui.audio.ChessSpeechFormatter
import com.apexchess.app.ui.components.ChessBoardCanvas
import com.apexchess.app.ui.theme.ApexColors
import com.apexchess.app.ui.theme.ApexTextStyles
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * Interactive Tactical Puzzle Solver backed by Official Stockfish alternate-win verification.
 */
@Composable
fun PuzzleSolveScreen(
    app: ApexChessApplication,
    initialPuzzle: ChessPuzzle,
    puzzleQueue: List<ChessPuzzle>,
    settings: AppSettings,
    onBack: () -> Unit
) {
    val scope = rememberCoroutineScope()

    DisposableEffect(Unit) {
        onDispose { app.coachVoiceSpeaker.stop() }
    }

    var currentPuzzle by remember(initialPuzzle.id) { mutableStateOf(initialPuzzle) }
    var board by remember(currentPuzzle.id) { mutableStateOf(FenCodec.parse(currentPuzzle.fen)) }
    var stepIndex by remember(currentPuzzle.id) { mutableIntStateOf(0) }
    var lastMove by remember(currentPuzzle.id) { mutableStateOf<ChessMove?>(null) }
    var solved by remember(currentPuzzle.id) { mutableStateOf(false) }
    var madeMistake by remember(currentPuzzle.id) { mutableStateOf(false) }
    var isVerifying by remember(currentPuzzle.id) { mutableStateOf(false) }
    var showHintArrow by remember(currentPuzzle.id) { mutableStateOf(false) }
    var eloDelta by remember(currentPuzzle.id) { mutableStateOf<Int?>(null) }
    var feedbackText by remember(currentPuzzle.id) {
        val side = if (currentPuzzle.playerColor == PieceColor.WHITE) "White" else "Black"
        mutableStateOf("Find the best move for $side · ${currentPuzzle.theme}")
    }

    val flipped = currentPuzzle.playerColor == PieceColor.BLACK

    val hintArrows = remember(showHintArrow, board.zobristHash, stepIndex, currentPuzzle.id) {
        if (!showHintArrow) emptyList()
        else {
            val uci = currentPuzzle.solutionUci.getOrNull(stepIndex)
            val m = uci?.let { MoveGenerator.findMoveByUci(board, it) }
            if (m != null) listOf(BoardArrow(m.from, m.to, ArrowStyle.HINT)) else emptyList()
        }
    }

    fun resetPuzzle() {
        board = FenCodec.parse(currentPuzzle.fen)
        stepIndex = 0
        lastMove = null
        solved = false
        showHintArrow = false
        val side = if (currentPuzzle.playerColor == PieceColor.WHITE) "White" else "Black"
        feedbackText = "Try again! Find the best move for $side."
    }

    fun advanceToNextPuzzle() {
        val curIdx = puzzleQueue.indexOfFirst { it.id == currentPuzzle.id }
        val next = if (curIdx >= 0 && curIdx + 1 < puzzleQueue.size) puzzleQueue[curIdx + 1] else puzzleQueue.firstOrNull()
        if (next != null) {
            currentPuzzle = next
        } else {
            onBack()
        }
    }

    fun onUserMove(move: ChessMove) {
        if (solved || isVerifying) return
        scope.launch {
            isVerifying = true
            val engineClient = if (app.stockfishService.state.value is EngineState.Ready) app.stockfishService else null
            val verdict = app.puzzleEngine.verifyMove(board, move, currentPuzzle, stepIndex, engineClient)

            when (verdict) {
                PuzzleMoveVerdict.SOLVED -> {
                    val boardBefore = board
                    val movingPiece = boardBefore.pieceAt(move.from)?.type ?: PieceType.PAWN
                    val san = SanFormatter.toSan(boardBefore, move)
                    val boardAfter = MoveGenerator.applyMove(boardBefore, move)
                    board = boardAfter
                    lastMove = move
                    solved = true
                    showHintArrow = false
                    app.soundPlayer.playMove(
                        pieceType = movingPiece,
                        move = move,
                        isCheck = MoveGenerator.isInCheck(boardAfter),
                        isGameOver = true,
                        isVictory = true,
                        soundEnabled = settings.soundEnabled,
                        hapticsEnabled = settings.hapticsEnabled,
                        hapticIntensity = settings.hapticIntensity
                    )
                    if (settings.announceMovesEnabled || settings.coachVoiceEnabled) {
                        val moveSpoken = ChessSpeechFormatter.formatMoveAnnouncement(
                            boardBefore, move, boardAfter, MoveGenerator.evaluateOutcome(boardAfter)
                        )
                        app.coachVoiceSpeaker.speakRaw("$moveSpoken. Puzzle solved!", true)
                    }
                    val delta = app.progressionRepository.recordPuzzleResult(
                        puzzleId = currentPuzzle.id,
                        puzzleRating = currentPuzzle.rating,
                        solvedCleanly = !madeMistake,
                        isDailyPuzzle = currentPuzzle.source == PuzzleSource.DAILY
                    )
                    eloDelta = delta
                    val deltaStr = if (delta != 0) " (${if (delta > 0) "+" else ""}$delta Puzzle Elo)" else ""
                    feedbackText = "Solved with $san!$deltaStr"
                }

                PuzzleMoveVerdict.CORRECT_STEP -> {
                    val boardBefore = board
                    val movingPiece = boardBefore.pieceAt(move.from)?.type ?: PieceType.PAWN
                    val san = SanFormatter.toSan(boardBefore, move)
                    val boardAfter = MoveGenerator.applyMove(boardBefore, move)
                    board = boardAfter
                    lastMove = move
                    showHintArrow = false
                    app.soundPlayer.playMove(
                        pieceType = movingPiece,
                        move = move,
                        isCheck = MoveGenerator.isInCheck(boardAfter),
                        isGameOver = false,
                        soundEnabled = settings.soundEnabled,
                        hapticsEnabled = settings.hapticsEnabled,
                        hapticIntensity = settings.hapticIntensity
                    )
                    if (settings.announceMovesEnabled) {
                        val moveSpoken = ChessSpeechFormatter.formatMoveAnnouncement(
                            boardBefore, move, boardAfter, MoveGenerator.evaluateOutcome(boardAfter)
                        )
                        app.coachVoiceSpeaker.speakRaw(moveSpoken, true)
                    }
                    feedbackText = "Great move ($san)! Keep going..."
                    stepIndex += 1

                    // Play opponent's automatic reply move
                    delay(420L)
                    val replyUci = currentPuzzle.solutionUci.getOrNull(stepIndex)
                    val replyMove = replyUci?.let { MoveGenerator.findMoveByUci(board, it) }
                    if (replyMove != null) {
                        val replyBefore = board
                        val replyPiece = replyBefore.pieceAt(replyMove.from)?.type ?: PieceType.PAWN
                        val replyAfter = MoveGenerator.applyMove(replyBefore, replyMove)
                        board = replyAfter
                        lastMove = replyMove
                        stepIndex += 1
                        app.soundPlayer.playMove(
                            pieceType = replyPiece,
                            move = replyMove,
                            isCheck = MoveGenerator.isInCheck(replyAfter),
                            isGameOver = false,
                            soundEnabled = settings.soundEnabled,
                            hapticsEnabled = settings.hapticsEnabled,
                            hapticIntensity = settings.hapticIntensity
                        )
                        feedbackText = "Your turn—finish the combination!"
                    }
                }

                PuzzleMoveVerdict.WRONG -> {
                    madeMistake = true
                    app.soundPlayer.play(
                        sound = ChessSound.ILLEGAL,
                        soundEnabled = settings.soundEnabled,
                        hapticsEnabled = settings.hapticsEnabled,
                        hapticIntensity = settings.hapticIntensity
                    )
                    feedbackText = "Not quite! Look for a forcing check, capture, or threat. Tap Hint if stuck."
                }
            }
            isVerifying = false
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(ApexColors.Background)
            .statusBarsPadding()
    ) {
        // Slim Header
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
                .padding(horizontal = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Rounded.ArrowBack, "Back", tint = ApexColors.TextSecondary)
            }
            Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.weight(1f)) {
                Text(currentPuzzle.title, style = MaterialTheme.typography.titleMedium, color = ApexColors.TextPrimary)
                Text(
                    text = "${currentPuzzle.theme} · Rated ${currentPuzzle.rating}",
                    style = ApexTextStyles.TabularMove,
                    color = ApexColors.GoldAccent
                )
            }
            IconButton(onClick = { resetPuzzle() }) {
                Icon(Icons.Rounded.Refresh, "Retry", tint = ApexColors.TextSecondary)
            }
        }

        // Coach Feedback Card
        val accent = when {
            solved -> ApexColors.EmeraldPrimary
            madeMistake -> ApexColors.CrimsonBlunder
            else -> ApexColors.GoldAccent
        }
        val puzzleScroll = rememberScrollState()
        LaunchedEffect(feedbackText, showHintArrow) { puzzleScroll.scrollTo(0) }
        Surface(
            shape = RoundedCornerShape(12.dp),
            color = ApexColors.Surface,
            modifier = Modifier
                .fillMaxWidth()
                .height(86.dp)
                .padding(horizontal = 12.dp, vertical = 4.dp)
                .border(1.dp, accent.copy(alpha = 0.5f), RoundedCornerShape(12.dp))
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(puzzleScroll)
                    .padding(horizontal = 14.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.Center
            ) {
                Text(feedbackText, style = MaterialTheme.typography.bodyMedium, color = ApexColors.TextPrimary)
                if (showHintArrow && !currentPuzzle.hintText.isNullOrBlank()) {
                    Spacer(Modifier.height(3.dp))
                    Text(currentPuzzle.hintText!!, style = MaterialTheme.typography.bodyMedium, color = ApexColors.SkyGreat)
                }
            }
        }

        // Centered Edge-to-Edge Chessboard
        BoxWithConstraints(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            contentAlignment = Alignment.Center
        ) {
            val side = min(maxWidth, maxHeight)
            ChessBoardCanvas(
                board = board,
                flipped = flipped,
                interactive = !solved && !isVerifying,
                palette = settings.boardPalette,
                showCoordinates = settings.showCoordinates,
                showLegalMoves = settings.showLegalMoves,
                autoQueen = false,
                hapticsEnabled = settings.hapticsEnabled,
                hapticIntensity = settings.hapticIntensity,
                showMoveTrails = settings.showMoveTrails,
                cornerRadius = 0.dp,
                lastMoveFrom = lastMove?.from,
                lastMoveTo = lastMove?.to,
                arrows = hintArrows,
                allowedMoverColor = currentPuzzle.playerColor,
                onMoveSelected = ::onUserMove,
                modifier = Modifier.size(side)
            )
        }

        // Bottom Controls Bar (#262421)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(ApexColors.Surface)
                .navigationBarsPadding()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            if (!solved) {
                OutlinedButton(
                    onClick = { showHintArrow = true; madeMistake = true },
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                ) {
                    Icon(Icons.Rounded.Lightbulb, null, tint = ApexColors.GoldAccent, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Hint")
                }
                Button(
                    onClick = { resetPuzzle() },
                    colors = ButtonDefaults.buttonColors(containerColor = ApexColors.SurfaceBright),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                ) {
                    Text("Retry", color = ApexColors.TextPrimary)
                }
            } else {
                Button(
                    onClick = { advanceToNextPuzzle() },
                    colors = ButtonDefaults.buttonColors(containerColor = ApexColors.EmeraldPrimary),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                ) {
                    Text("Next Puzzle →", style = MaterialTheme.typography.titleMedium, color = Color.White, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}
