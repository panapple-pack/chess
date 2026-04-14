package org.example.chess.board

import org.example.chess.piece.PieceType

data class Square(
    val file: Int,
    val rank: Int
) {
    init {
        require(file in 0..7 && rank in 0..7) { "Square out of board: $file,$rank" }
    }

    fun notation(): String = "${('A'.code + file).toChar()}${rank + 1}"

    companion object {
        fun fromNotation(value: String): Square {
            require(value.length == 2) { "Invalid coordinate: $value" }
            val file = value[0].uppercaseChar().code - 'A'.code
            val rank = value[1].digitToInt() - 1
            return Square(file, rank)
        }
    }
}

data class Move(
    val from: Square,
    val to: Square,
    val promotion: PieceType? = null,
    val isCastleKingSide: Boolean = false,
    val isCastleQueenSide: Boolean = false,
    val isEnPassant: Boolean = false
) {
    fun notation(): String = "${from.notation()}-${to.notation()}" + (promotion?.let { "=$it" } ?: "")
}

data class CastlingRights(
    val whiteKingSide: Boolean = true,
    val whiteQueenSide: Boolean = true,
    val blackKingSide: Boolean = true,
    val blackQueenSide: Boolean = true
)

data class BoardSnapshot(
    val board: Array<Array<org.example.chess.piece.Piece?>>,
    val turn: org.example.chess.piece.PieceColor,
    val castlingRights: CastlingRights,
    val enPassantTarget: Square?,
    val halfMoveClock: Int,
    val fullMoveNumber: Int
)
