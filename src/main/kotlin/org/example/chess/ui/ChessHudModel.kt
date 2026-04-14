package org.example.chess.ui

import de.fabmax.kool.modules.ui2.mutableStateOf
import org.example.chess.board.Move
import org.example.chess.board.Square

class ChessHudModel {
    val inMenu = mutableStateOf(true)
    /** true = против ИИ, false = 1 на 1 */
    val modeVsAi = mutableStateOf(true)
    val aiLevel = mutableStateOf(5)
    val statusLine = mutableStateOf("")
    val scoreLine = mutableStateOf("Счёт белые 0 — 0 чёрные")
    val turnLine = mutableStateOf("")
    val selectedSquare = mutableStateOf<Square?>(null)
    val legalSquares = mutableStateOf(setOf<Square>())
    val promotionMoves = mutableStateOf<List<Move>?>(null)
}
