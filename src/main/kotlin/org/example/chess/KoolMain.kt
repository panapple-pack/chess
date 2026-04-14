package org.example.chess

import de.fabmax.kool.KoolApplication
import de.fabmax.kool.addScene
import de.fabmax.kool.addUiScene
import de.fabmax.kool.input.PointerInput
import de.fabmax.kool.math.RayF
import de.fabmax.kool.modules.ui2.Colors
import de.fabmax.kool.modules.ui2.addPanelSurface
import de.fabmax.kool.pipeline.ClearColorLoad
import de.fabmax.kool.scene.Scene
import de.fabmax.kool.util.MdColor
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import org.example.chess.audio.MoveSoundPlayer
import org.example.chess.board.Move
import org.example.chess.board.Square
import org.example.chess.game.GameController
import org.example.chess.game.GameControllerHolder
import org.example.chess.game.MoveResult
import org.example.chess.piece.PieceColor
import org.example.chess.scene.BoardRayPick
import org.example.chess.scene.KoolChessScene
import org.example.chess.ui.ChessHudModel
import org.example.chess.ui.GameMode
import org.example.chess.ui.ScoreBoard
import org.example.chess.ui.Settings
import org.example.chess.ui.chessMainPanel

/** Доля ширины экрана слева, где находится панель (без Dock [isOnTop] всегда true — см. Kool UiSurface). */
private const val LEFT_UI_PANEL_WIDTH_FRAC = 0.32f

private fun isPointerOverLeftUiPanel(pointerX: Float, viewportWidth: Float): Boolean =
    pointerX <= viewportWidth * LEFT_UI_PANEL_WIDTH_FRAC

fun main() = KoolApplication {
    val scoreBoard = ScoreBoard()
    val holder = GameControllerHolder(
        GameController(Settings(), scoreBoard = scoreBoard)
    )
    val chessScene = KoolChessScene(holder)
    val hud = ChessHudModel()
    val moveAudio = MoveSoundPlayer()
    val clickMutex = Mutex()

    lateinit var uiSurface: de.fabmax.kool.modules.ui2.UiSurface

    lateinit var chessSceneRef: Scene

    addScene("Chess", fun(sc: Scene) {
        chessSceneRef = sc
        chessScene.setup(sc)

        sc.onUpdate { ev ->
            if (!hud.inMenu.value && hud.promotionMoves.value == null) {
                val ptr = PointerInput.primaryPointer
                if (ptr.isLeftButtonClicked && !isPointerOverLeftUiPanel(ptr.pos.x, ev.viewport.width.toFloat())) {
                    val g = holder.game
                    if (g.settings.mode == GameMode.VS_AI && g.board.currentTurn == PieceColor.BLACK) {
                        return@onUpdate
                    }
                    val ray = RayF()
                    if (!ev.camera.computePickRay(ray, ptr, ev.viewport)) return@onUpdate
                    val sq = BoardRayPick.intersectSquare(ray) ?: return@onUpdate
                    sc.coroutineScope.launch {
                        clickMutex.withLock {
                            handleBoardClick(sc, chessScene, holder, hud, sq, moveAudio, uiSurface)
                        }
                    }
                }
            }
        }
    })

    addUiScene(ClearColorLoad, "ChessUi") {
        uiSurface = addPanelSurface(colors = Colors.singleColorLight(MdColor.BLUE_GREY)) {
            chessMainPanel(
                model = hud,
                onStart = {
                    hud.inMenu.set(false)
                    hud.promotionMoves.set(null)
                    hud.selectedSquare.set(null)
                    hud.legalSquares.set(emptySet())
                    hud.statusLine.set("")
                    holder.game = GameController(
                        Settings(
                            mode = if (hud.modeVsAi.value) GameMode.VS_AI else GameMode.VS_FRIEND,
                            aiDifficulty = hud.aiLevel.value
                        ),
                        scoreBoard = scoreBoard
                    )
                    refreshHud(hud, holder, null)
                    chessSceneRef.coroutineScope.launch {
                        chessScene.rebuildPieces(chessSceneRef)
                        chessScene.setSelectionHighlights(chessSceneRef, null, emptySet())
                    }
                },
                onBackToMenu = {
                    hud.inMenu.set(true)
                    hud.promotionMoves.set(null)
                    hud.selectedSquare.set(null)
                    hud.legalSquares.set(emptySet())
                    uiSurface.triggerUpdate()
                    chessSceneRef.coroutineScope.launch {
                        chessScene.setSelectionHighlights(chessSceneRef, null, emptySet())
                    }
                },
                onNewGame = {
                    hud.promotionMoves.set(null)
                    hud.selectedSquare.set(null)
                    hud.legalSquares.set(emptySet())
                    hud.statusLine.set("")
                    holder.game = GameController(holder.game.settings, scoreBoard = scoreBoard)
                    refreshHud(hud, holder, null)
                    chessSceneRef.coroutineScope.launch {
                        chessScene.rebuildPieces(chessSceneRef)
                        chessScene.setSelectionHighlights(chessSceneRef, null, emptySet())
                    }
                    uiSurface.triggerUpdate()
                },
                onPromotion = { move ->
                    chessSceneRef.coroutineScope.launch {
                        clickMutex.withLock {
                            applyMove(
                                chessSceneRef, chessScene, holder, hud, moveAudio, uiSurface, move
                            )
                        }
                    }
                }
            )
        }
    }

    refreshHud(hud, holder, null)
}

private fun refreshHud(hud: ChessHudModel, holder: GameControllerHolder, result: MoveResult?) {
    val g = holder.game
    hud.scoreLine.set("Счёт белые ${g.scoreBoard.white} — ${g.scoreBoard.black} чёрные")
    hud.turnLine.set(
        when (g.board.currentTurn) {
            PieceColor.WHITE -> "Ход: белые"
            PieceColor.BLACK -> "Ход: чёрные"
        }
    )
    when {
        result == null -> { }
        result.checkmate ->
            hud.statusLine.set(
                "Мат! Победили: " + if (result.winner == PieceColor.WHITE) "белые" else "чёрные"
            )
        result.stalemate -> hud.statusLine.set("Пат — ничья")
        result.check -> hud.statusLine.set("Шах!")
        else -> hud.statusLine.set("")
    }
}

private suspend fun handleBoardClick(
    scene: Scene,
    chessScene: KoolChessScene,
    holder: GameControllerHolder,
    hud: ChessHudModel,
    sq: Square,
    moveAudio: MoveSoundPlayer,
    uiSurface: de.fabmax.kool.modules.ui2.UiSurface
) {
    val game = holder.game
    val board = game.board
    if (game.settings.mode == GameMode.VS_AI && board.currentTurn == PieceColor.BLACK) return

    val selected = hud.selectedSquare.value
    val legalFromSelected = if (selected != null) {
        board.legalMovesFrom(selected).filter { it.to.file == sq.file && it.to.rank == sq.rank }
    } else emptyList()

    if (selected != null && legalFromSelected.isNotEmpty()) {
        if (legalFromSelected.size == 1) {
            applyMove(scene, chessScene, holder, hud, moveAudio, uiSurface, legalFromSelected.first())
        } else {
            hud.promotionMoves.set(legalFromSelected)
            uiSurface.triggerUpdate()
        }
        return
    }

    val piece = board.pieceAt(sq)
    if (piece != null && piece.color == board.currentTurn) {
        hud.selectedSquare.set(sq)
        val targets = board.legalMovesFrom(sq).map { it.to }.toSet()
        hud.legalSquares.set(targets)
        chessScene.setSelectionHighlights(scene, sq, targets)
        uiSurface.triggerUpdate()
    } else {
        hud.selectedSquare.set(null)
        hud.legalSquares.set(emptySet())
        chessScene.setSelectionHighlights(scene, null, emptySet())
        uiSurface.triggerUpdate()
    }
}

private suspend fun applyMove(
    scene: Scene,
    chessScene: KoolChessScene,
    holder: GameControllerHolder,
    hud: ChessHudModel,
    moveAudio: MoveSoundPlayer,
    uiSurface: de.fabmax.kool.modules.ui2.UiSurface,
    move: Move
) {
    val game = holder.game
    val movedBy = game.board.currentTurn
    val result = game.playerMove(move)
    if (!result.applied) {
        hud.statusLine.set("Недопустимый ход")
        uiSurface.triggerUpdate()
        return
    }

    hud.promotionMoves.set(null)
    hud.selectedSquare.set(null)
    hud.legalSquares.set(emptySet())
    chessScene.setSelectionHighlights(scene, null, emptySet())
    refreshHud(hud, holder, result)
    uiSurface.triggerUpdate()

    moveAudio.play()
    chessScene.rebuildPieces(scene)
    chessScene.onMoveCompleted(movedBy)
}
