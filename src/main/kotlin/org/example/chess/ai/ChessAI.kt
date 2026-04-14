package org.example.chess.ai

import org.example.chess.board.Board
import org.example.chess.board.Move
import org.example.chess.piece.PieceColor
import org.example.chess.piece.PieceType
import kotlin.random.Random

class ChessAI(
    private val random: Random = Random.Default
) {
    fun chooseMove(board: Board, difficulty: Int): Move? {
        val level = difficulty.coerceIn(1, 10)
        val depth = when (level) {
            in 1..2 -> 1
            in 3..4 -> 2
            in 5..6 -> 3
            in 7..8 -> 4
            else -> 5
        }
        val randomness = (11 - level) * 0.035
        val moves = board.allLegalMoves(board.currentTurn)
        if (moves.isEmpty()) return null

        val maximizingColor = board.currentTurn
        val scored = moves.map { move ->
            val copy = board.copy()
            copy.makeMove(move)
            val score = minimax(copy, depth - 1, Int.MIN_VALUE, Int.MAX_VALUE, maximizingColor, maximizing = false)
            move to score
        }.sortedByDescending { it.second }

        if (scored.size == 1) return scored.first().first
        val topCount = (1 + (scored.size * randomness).toInt()).coerceAtMost(scored.size)
        return scored.take(topCount).random(random).first
    }

    private fun minimax(
        board: Board,
        depth: Int,
        alphaIn: Int,
        betaIn: Int,
        maximizingColor: PieceColor,
        maximizing: Boolean
    ): Int {
        if (depth == 0) return evaluate(board, maximizingColor)

        val side = board.currentTurn
        val legalMoves = board.allLegalMoves(side)
        if (legalMoves.isEmpty()) {
            return when {
                board.isInCheck(side) && side == maximizingColor -> -100_000
                board.isInCheck(side) && side != maximizingColor -> 100_000
                else -> 0
            }
        }

        var alpha = alphaIn
        var beta = betaIn

        return if (maximizing) {
            var value = Int.MIN_VALUE
            for (move in legalMoves) {
                val next = board.copy()
                next.makeMove(move)
                value = maxOf(value, minimax(next, depth - 1, alpha, beta, maximizingColor, false))
                alpha = maxOf(alpha, value)
                if (beta <= alpha) break
            }
            value
        } else {
            var value = Int.MAX_VALUE
            for (move in legalMoves) {
                val next = board.copy()
                next.makeMove(move)
                value = minOf(value, minimax(next, depth - 1, alpha, beta, maximizingColor, true))
                beta = minOf(beta, value)
                if (beta <= alpha) break
            }
            value
        }
    }

    private fun evaluate(board: Board, perspective: PieceColor): Int {
        var score = 0
        for (rank in 0..7) {
            for (file in 0..7) {
                val piece = board[file, rank] ?: continue
                val value = when (piece.type) {
                    PieceType.PAWN -> 100
                    PieceType.KNIGHT -> 320
                    PieceType.BISHOP -> 330
                    PieceType.ROOK -> 500
                    PieceType.QUEEN -> 900
                    PieceType.KING -> 20_000
                }
                score += if (piece.color == perspective) value else -value
            }
        }
        val mobility = board.allLegalMoves(perspective).size - board.allLegalMoves(perspective.opposite()).size
        score += mobility * 4
        return score
    }
}
