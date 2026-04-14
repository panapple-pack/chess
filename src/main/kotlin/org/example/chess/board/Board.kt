package org.example.chess.board

import org.example.chess.piece.Piece
import org.example.chess.piece.PieceColor
import org.example.chess.piece.PieceType
import kotlin.math.abs

class Board(
    private val cells: Array<Array<Piece?>> = Array(8) { arrayOfNulls(8) },
    var currentTurn: PieceColor = PieceColor.WHITE,
    var castlingRights: CastlingRights = CastlingRights(),
    var enPassantTarget: Square? = null,
    var halfMoveClock: Int = 0,
    var fullMoveNumber: Int = 1
) {
    companion object {
        fun initial(): Board {
            val board = Board()
            for (file in 0..7) {
                board[file, 1] = Piece(PieceType.PAWN, PieceColor.WHITE)
                board[file, 6] = Piece(PieceType.PAWN, PieceColor.BLACK)
            }
            val order = listOf(
                PieceType.ROOK, PieceType.KNIGHT, PieceType.BISHOP, PieceType.QUEEN,
                PieceType.KING, PieceType.BISHOP, PieceType.KNIGHT, PieceType.ROOK
            )
            for ((file, type) in order.withIndex()) {
                board[file, 0] = Piece(type, PieceColor.WHITE)
                board[file, 7] = Piece(type, PieceColor.BLACK)
            }
            return board
        }
    }

    operator fun get(file: Int, rank: Int): Piece? = cells[rank][file]

    operator fun set(file: Int, rank: Int, piece: Piece?) {
        cells[rank][file] = piece
    }

    fun pieceAt(square: Square): Piece? = this[square.file, square.rank]

    fun copy(): Board {
        val copied = Array(8) { rank -> Array<Piece?>(8) { file -> cells[rank][file]?.copy() } }
        return Board(copied, currentTurn, castlingRights.copy(), enPassantTarget, halfMoveClock, fullMoveNumber)
    }

    fun snapshot(): BoardSnapshot = BoardSnapshot(
        board = Array(8) { rank -> Array<Piece?>(8) { file -> cells[rank][file]?.copy() } },
        turn = currentTurn,
        castlingRights = castlingRights.copy(),
        enPassantTarget = enPassantTarget,
        halfMoveClock = halfMoveClock,
        fullMoveNumber = fullMoveNumber
    )

    fun restore(snapshot: BoardSnapshot) {
        for (rank in 0..7) {
            for (file in 0..7) {
                cells[rank][file] = snapshot.board[rank][file]?.copy()
            }
        }
        currentTurn = snapshot.turn
        castlingRights = snapshot.castlingRights.copy()
        enPassantTarget = snapshot.enPassantTarget
        halfMoveClock = snapshot.halfMoveClock
        fullMoveNumber = snapshot.fullMoveNumber
    }

    fun allLegalMoves(color: PieceColor = currentTurn): List<Move> {
        val moves = mutableListOf<Move>()
        for (rank in 0..7) {
            for (file in 0..7) {
                val sq = Square(file, rank)
                val piece = pieceAt(sq) ?: continue
                if (piece.color != color) continue
                moves += legalMovesFrom(sq)
            }
        }
        return moves
    }

    fun legalMovesFrom(from: Square): List<Move> {
        val piece = pieceAt(from) ?: return emptyList()
        if (piece.color != currentTurn) return emptyList()
        val pseudo = pseudoMovesFrom(from, piece)
        return pseudo.filter { move ->
            val snap = snapshot()
            makeMove(move)
            val valid = !isInCheck(piece.color)
            restore(snap)
            valid
        }
    }

    fun isInCheck(color: PieceColor): Boolean {
        val kingSquare = findKing(color) ?: return false
        return isSquareAttacked(kingSquare, color.opposite())
    }

    fun isCheckmate(color: PieceColor = currentTurn): Boolean = isInCheck(color) && allLegalMoves(color).isEmpty()

    fun isStalemate(color: PieceColor = currentTurn): Boolean = !isInCheck(color) && allLegalMoves(color).isEmpty()

    fun tryMakeMove(move: Move): Boolean {
        val legal = legalMovesFrom(move.from).any { it == move || sameCoreMove(it, move) }
        if (!legal) return false
        makeMove(move)
        return true
    }

    private fun sameCoreMove(a: Move, b: Move): Boolean =
        a.from == b.from && a.to == b.to && (a.promotion ?: PieceType.QUEEN) == (b.promotion ?: PieceType.QUEEN)

    fun makeMove(move: Move) {
        val piece = pieceAt(move.from) ?: return
        val targetBefore = pieceAt(move.to)
        val from = move.from
        val to = move.to
        val isPawn = piece.type == PieceType.PAWN
        halfMoveClock = if (isPawn || targetBefore != null || move.isEnPassant) 0 else halfMoveClock + 1

        if (piece.type == PieceType.KING) {
            castlingRights = if (piece.color == PieceColor.WHITE) {
                castlingRights.copy(whiteKingSide = false, whiteQueenSide = false)
            } else {
                castlingRights.copy(blackKingSide = false, blackQueenSide = false)
            }
        }
        if (piece.type == PieceType.ROOK) {
            when (from) {
                Square(0, 0) -> castlingRights = castlingRights.copy(whiteQueenSide = false)
                Square(7, 0) -> castlingRights = castlingRights.copy(whiteKingSide = false)
                Square(0, 7) -> castlingRights = castlingRights.copy(blackQueenSide = false)
                Square(7, 7) -> castlingRights = castlingRights.copy(blackKingSide = false)
            }
        }
        if (targetBefore?.type == PieceType.ROOK) {
            when (to) {
                Square(0, 0) -> castlingRights = castlingRights.copy(whiteQueenSide = false)
                Square(7, 0) -> castlingRights = castlingRights.copy(whiteKingSide = false)
                Square(0, 7) -> castlingRights = castlingRights.copy(blackQueenSide = false)
                Square(7, 7) -> castlingRights = castlingRights.copy(blackKingSide = false)
            }
        }

        this[from.file, from.rank] = null

        if (move.isEnPassant) {
            val capturedRank = if (piece.color == PieceColor.WHITE) to.rank - 1 else to.rank + 1
            this[to.file, capturedRank] = null
        }

        if (move.isCastleKingSide || move.isCastleQueenSide) {
            if (move.isCastleKingSide) {
                val rookFrom = Square(7, from.rank)
                val rookTo = Square(5, from.rank)
                this[rookTo.file, rookTo.rank] = pieceAt(rookFrom)
                this[rookFrom.file, rookFrom.rank] = null
            } else {
                val rookFrom = Square(0, from.rank)
                val rookTo = Square(3, from.rank)
                this[rookTo.file, rookTo.rank] = pieceAt(rookFrom)
                this[rookFrom.file, rookFrom.rank] = null
            }
        }

        val promoted = if (piece.type == PieceType.PAWN && (to.rank == 0 || to.rank == 7)) {
            Piece(move.promotion ?: PieceType.QUEEN, piece.color)
        } else {
            piece
        }
        this[to.file, to.rank] = promoted

        enPassantTarget = if (piece.type == PieceType.PAWN && abs(to.rank - from.rank) == 2) {
            Square(from.file, (from.rank + to.rank) / 2)
        } else {
            null
        }

        currentTurn = currentTurn.opposite()
        if (currentTurn == PieceColor.WHITE) fullMoveNumber += 1
    }

    private fun pseudoMovesFrom(from: Square, piece: Piece): List<Move> {
        return when (piece.type) {
            PieceType.PAWN -> pawnMoves(from, piece.color)
            PieceType.KNIGHT -> knightMoves(from, piece.color)
            PieceType.BISHOP -> slidingMoves(from, piece.color, listOf(1 to 1, 1 to -1, -1 to 1, -1 to -1))
            PieceType.ROOK -> slidingMoves(from, piece.color, listOf(1 to 0, -1 to 0, 0 to 1, 0 to -1))
            PieceType.QUEEN -> slidingMoves(
                from, piece.color,
                listOf(1 to 1, 1 to -1, -1 to 1, -1 to -1, 1 to 0, -1 to 0, 0 to 1, 0 to -1)
            )
            PieceType.KING -> kingMoves(from, piece.color)
        }
    }

    private fun pawnMoves(from: Square, color: PieceColor): List<Move> {
        val result = mutableListOf<Move>()
        val direction = if (color == PieceColor.WHITE) 1 else -1
        val startRank = if (color == PieceColor.WHITE) 1 else 6
        val promotionRank = if (color == PieceColor.WHITE) 7 else 0
        val oneStepRank = from.rank + direction

        if (oneStepRank in 0..7 && this[from.file, oneStepRank] == null) {
            if (oneStepRank == promotionRank) {
                result += listOf(PieceType.QUEEN, PieceType.ROOK, PieceType.BISHOP, PieceType.KNIGHT).map {
                    Move(from, Square(from.file, oneStepRank), promotion = it)
                }
            } else {
                result += Move(from, Square(from.file, oneStepRank))
            }
            val twoStepRank = from.rank + direction * 2
            if (from.rank == startRank && this[from.file, twoStepRank] == null) {
                result += Move(from, Square(from.file, twoStepRank))
            }
        }

        for (df in listOf(-1, 1)) {
            val file = from.file + df
            if (file !in 0..7 || oneStepRank !in 0..7) continue
            val target = Square(file, oneStepRank)
            val targetPiece = pieceAt(target)
            if (targetPiece != null && targetPiece.color != color) {
                if (oneStepRank == promotionRank) {
                    result += listOf(PieceType.QUEEN, PieceType.ROOK, PieceType.BISHOP, PieceType.KNIGHT).map {
                        Move(from, target, promotion = it)
                    }
                } else {
                    result += Move(from, target)
                }
            }
            if (enPassantTarget == target) {
                result += Move(from, target, isEnPassant = true)
            }
        }

        return result
    }

    private fun knightMoves(from: Square, color: PieceColor): List<Move> {
        val result = mutableListOf<Move>()
        val offsets = listOf(
            1 to 2, 2 to 1, -1 to 2, -2 to 1,
            1 to -2, 2 to -1, -1 to -2, -2 to -1
        )
        for ((df, dr) in offsets) {
            val file = from.file + df
            val rank = from.rank + dr
            if (file !in 0..7 || rank !in 0..7) continue
            val targetPiece = this[file, rank]
            if (targetPiece == null || targetPiece.color != color) {
                result += Move(from, Square(file, rank))
            }
        }
        return result
    }

    private fun slidingMoves(from: Square, color: PieceColor, dirs: List<Pair<Int, Int>>): List<Move> {
        val result = mutableListOf<Move>()
        for ((df, dr) in dirs) {
            var file = from.file + df
            var rank = from.rank + dr
            while (file in 0..7 && rank in 0..7) {
                val targetPiece = this[file, rank]
                if (targetPiece == null) {
                    result += Move(from, Square(file, rank))
                } else {
                    if (targetPiece.color != color) result += Move(from, Square(file, rank))
                    break
                }
                file += df
                rank += dr
            }
        }
        return result
    }

    private fun kingMoves(from: Square, color: PieceColor): List<Move> {
        val result = mutableListOf<Move>()
        for (df in -1..1) {
            for (dr in -1..1) {
                if (df == 0 && dr == 0) continue
                val file = from.file + df
                val rank = from.rank + dr
                if (file !in 0..7 || rank !in 0..7) continue
                val targetPiece = this[file, rank]
                if (targetPiece == null || targetPiece.color != color) {
                    result += Move(from, Square(file, rank))
                }
            }
        }
        if (color == PieceColor.WHITE && from == Square(4, 0)) {
            if (castlingRights.whiteKingSide && canCastle(color, kingSide = true)) {
                result += Move(from, Square(6, 0), isCastleKingSide = true)
            }
            if (castlingRights.whiteQueenSide && canCastle(color, kingSide = false)) {
                result += Move(from, Square(2, 0), isCastleQueenSide = true)
            }
        } else if (color == PieceColor.BLACK && from == Square(4, 7)) {
            if (castlingRights.blackKingSide && canCastle(color, kingSide = true)) {
                result += Move(from, Square(6, 7), isCastleKingSide = true)
            }
            if (castlingRights.blackQueenSide && canCastle(color, kingSide = false)) {
                result += Move(from, Square(2, 7), isCastleQueenSide = true)
            }
        }
        return result
    }

    private fun canCastle(color: PieceColor, kingSide: Boolean): Boolean {
        val rank = if (color == PieceColor.WHITE) 0 else 7
        if (isInCheck(color)) return false
        val between = if (kingSide) listOf(5, 6) else listOf(1, 2, 3)
        if (between.any { this[it, rank] != null }) return false
        val passThrough = if (kingSide) listOf(5, 6) else listOf(3, 2)
        if (passThrough.any { isSquareAttacked(Square(it, rank), color.opposite()) }) return false
        val rookFile = if (kingSide) 7 else 0
        val rook = this[rookFile, rank]
        return rook?.type == PieceType.ROOK && rook.color == color
    }

    private fun findKing(color: PieceColor): Square? {
        for (rank in 0..7) {
            for (file in 0..7) {
                val piece = this[file, rank] ?: continue
                if (piece.type == PieceType.KING && piece.color == color) return Square(file, rank)
            }
        }
        return null
    }

    fun isSquareAttacked(square: Square, byColor: PieceColor): Boolean {
        val dir = if (byColor == PieceColor.WHITE) 1 else -1
        for (df in listOf(-1, 1)) {
            val file = square.file - df
            val rank = square.rank - dir
            if (file in 0..7 && rank in 0..7) {
                val piece = this[file, rank]
                if (piece?.color == byColor && piece.type == PieceType.PAWN) return true
            }
        }

        val knightOffsets = listOf(
            1 to 2, 2 to 1, -1 to 2, -2 to 1,
            1 to -2, 2 to -1, -1 to -2, -2 to -1
        )
        for ((df, dr) in knightOffsets) {
            val file = square.file + df
            val rank = square.rank + dr
            if (file in 0..7 && rank in 0..7) {
                val piece = this[file, rank]
                if (piece?.color == byColor && piece.type == PieceType.KNIGHT) return true
            }
        }

        val kingOffsets = listOf(
            1 to 1, 1 to 0, 1 to -1, 0 to 1, 0 to -1, -1 to 1, -1 to 0, -1 to -1
        )
        for ((df, dr) in kingOffsets) {
            val file = square.file + df
            val rank = square.rank + dr
            if (file in 0..7 && rank in 0..7) {
                val piece = this[file, rank]
                if (piece?.color == byColor && piece.type == PieceType.KING) return true
            }
        }

        val orthogonal = listOf(1 to 0, -1 to 0, 0 to 1, 0 to -1)
        val diagonal = listOf(1 to 1, 1 to -1, -1 to 1, -1 to -1)
        if (rayAttacked(square, byColor, orthogonal, setOf(PieceType.ROOK, PieceType.QUEEN))) return true
        if (rayAttacked(square, byColor, diagonal, setOf(PieceType.BISHOP, PieceType.QUEEN))) return true

        return false
    }

    private fun rayAttacked(
        square: Square,
        byColor: PieceColor,
        dirs: List<Pair<Int, Int>>,
        attackers: Set<PieceType>
    ): Boolean {
        for ((df, dr) in dirs) {
            var file = square.file + df
            var rank = square.rank + dr
            while (file in 0..7 && rank in 0..7) {
                val piece = this[file, rank]
                if (piece != null) {
                    if (piece.color == byColor && piece.type in attackers) return true
                    break
                }
                file += df
                rank += dr
            }
        }
        return false
    }
}
