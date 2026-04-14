package org.example.chess

import kotlinx.coroutines.runBlocking
import org.example.chess.game.GameController
import org.example.chess.scene.GameScene
import org.example.chess.ui.ConsoleUi
import org.example.chess.ui.GameMode

fun consoleMain() = runBlocking {
    val settings = ConsoleUi.askSettings()
    val game = GameController(settings = settings)
    val scene = GameScene(settings.mode)

    while (true) {
        printBoard(game)
        println("Turn: ${game.board.currentTurn}")
        println("Score: White ${game.scoreBoard.white} - Black ${game.scoreBoard.black}")
        print("Enter move (e2e4, e7e8q) or 'exit': ")
        val input = readlnOrNull()?.trim() ?: break
        if (input.equals("exit", ignoreCase = true)) break
        val move = ConsoleUi.parseMove(input)
        if (move == null) {
            println("Invalid input.")
            continue
        }

        val sideMoved = game.board.currentTurn
        val result = game.playerMove(move)
        if (!result.applied) {
            println("Illegal move.")
            continue
        }

        if (settings.mode == GameMode.VS_FRIEND) {
            scene.onMoveCompleted(sideMoved)
            println("Camera yaw: ${"%.2f".format(scene.cameraYawRadians)}")
        }

        if (result.checkmate) {
            println("Checkmate! Winner: ${result.winner}")
            println("Session score: White ${game.scoreBoard.white} - Black ${game.scoreBoard.black}")
            break
        } else if (result.stalemate) {
            println("Stalemate.")
            break
        } else if (result.check) {
            println("Check!")
        }
    }
}

private fun printBoard(game: GameController) {
    for (rank in 7 downTo 0) {
        print("${rank + 1} ")
        for (file in 0..7) {
            val piece = game.board[file, rank]
            val char = if (piece == null) '.' else ConsoleUi.printBoardChar(piece.type, piece.color)
            print("$char ")
        }
        println()
    }
    println("  A B C D E F G H")
}
