package org.example.chess.game

import kotlinx.coroutines.delay
import org.example.chess.ai.ChessAI
import org.example.chess.board.Board
import org.example.chess.board.Move
import org.example.chess.piece.PieceColor
import org.example.chess.ui.GameMode
import org.example.chess.ui.ScoreBoard
import org.example.chess.ui.Settings

data class MoveResult(
    val applied: Boolean,
    val check: Boolean = false,
    val checkmate: Boolean = false,
    val stalemate: Boolean = false,
    val winner: PieceColor? = null
)

class GameController(
    val settings: Settings,
    val board: Board = Board.initial(),
    val scoreBoard: ScoreBoard = ScoreBoard(),
    private val ai: ChessAI = ChessAI()
) {
    suspend fun playerMove(move: Move): MoveResult {
        val moved = board.tryMakeMove(move)
        if (!moved) return MoveResult(applied = false)
        val result = evaluateGameState()
        if (settings.mode == GameMode.VS_AI && board.currentTurn == PieceColor.BLACK && !result.checkmate && !result.stalemate) {
            delay(100)
            aiMove()
            return evaluateGameState()
        }
        return result
    }

    suspend fun aiMove(): Move? {
        if (settings.mode != GameMode.VS_AI || board.currentTurn != PieceColor.BLACK) return null
        val move = ai.chooseMove(board, settings.aiDifficulty) ?: return null
        board.makeMove(move)
        return move
    }

    fun evaluateGameState(): MoveResult {
        val sideToMove = board.currentTurn
        val inCheck = board.isInCheck(sideToMove)
        val mate = board.isCheckmate(sideToMove)
        val stale = board.isStalemate(sideToMove)

        if (mate) {
            val winner = sideToMove.opposite()
            if (winner == PieceColor.WHITE) scoreBoard.awardWhite() else scoreBoard.awardBlack()
            return MoveResult(applied = true, check = true, checkmate = true, winner = winner)
        }
        return MoveResult(applied = true, check = inCheck, checkmate = false, stalemate = stale)
    }
}
