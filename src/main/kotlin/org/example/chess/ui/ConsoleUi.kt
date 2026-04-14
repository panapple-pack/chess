package org.example.chess.ui

import org.example.chess.board.Move
import org.example.chess.board.Square
import org.example.chess.piece.PieceColor
import org.example.chess.piece.PieceType

object ConsoleUi {
    fun askSettings(): Settings {
        println("=== Chess ===")
        println("1) Vs AI")
        println("2) 1 vs 1")
        val mode = when (readlnOrNull()?.trim()) {
            "2" -> GameMode.VS_FRIEND
            else -> GameMode.VS_AI
        }
        val level = if (mode == GameMode.VS_AI) {
            println("AI difficulty (1-10): ")
            readlnOrNull()?.trim()?.toIntOrNull()?.coerceIn(1, 10) ?: 5
        } else {
            1
        }
        return Settings(mode, level)
    }

    fun parseMove(input: String): Move? {
        val text = input.trim().uppercase()
        if (text.length < 4) return null
        val from = Square.fromNotation(text.substring(0, 2))
        val to = Square.fromNotation(text.substring(2, 4))
        val promotion = if (text.length >= 5) {
            when (text[4]) {
                'Q' -> PieceType.QUEEN
                'R' -> PieceType.ROOK
                'B' -> PieceType.BISHOP
                'N' -> PieceType.KNIGHT
                else -> null
            }
        } else {
            null
        }
        return Move(from, to, promotion)
    }

    fun printBoardChar(type: PieceType, color: PieceColor): Char {
        val c = when (type) {
            PieceType.KING -> 'k'
            PieceType.QUEEN -> 'q'
            PieceType.ROOK -> 'r'
            PieceType.BISHOP -> 'b'
            PieceType.KNIGHT -> 'n'
            PieceType.PAWN -> 'p'
        }
        return if (color == PieceColor.WHITE) c.uppercaseChar() else c
    }
}
