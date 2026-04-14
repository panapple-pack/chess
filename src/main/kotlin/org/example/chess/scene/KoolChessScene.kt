package org.example.chess.scene

import de.fabmax.kool.Assets
import de.fabmax.kool.math.Vec3f
import de.fabmax.kool.modules.ksl.KslPbrShader
import de.fabmax.kool.modules.gltf.loadGltfModel
import de.fabmax.kool.scene.Node
import de.fabmax.kool.scene.Scene
import de.fabmax.kool.scene.addColorMesh
import de.fabmax.kool.scene.defaultOrbitCamera
import de.fabmax.kool.util.Color
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import org.example.chess.board.Square
import org.example.chess.game.GameControllerHolder
import org.example.chess.piece.PieceColor
import org.example.chess.piece.PieceType
import org.example.chess.ui.GameMode
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

class KoolChessScene(
    private val holder: GameControllerHolder
) {
    private val board get() = holder.game.board
    private val gameMode get() = holder.game.settings.mode

    private val pieceNodes = mutableListOf<Node>()
    private val highlightNodes = mutableListOf<Node>()
    private var sceneRef: Scene? = null
    private var currentYaw = 0.0
    private val cameraRadius = 11.0
    private val cameraHeight = 9.0

    fun setup(scene: Scene) {
        sceneRef = scene
        scene.defaultOrbitCamera()
        applyCamera(scene, 0.0)

        scene.lighting.singleDirectionalLight {
            setup(Vec3f(-1f, -1.2f, -1f))
            setColor(Color.WHITE, 4f)
        }

        addBoard(scene)
        scene.coroutineScope.launch {
            rebuildPieces(scene)
        }
    }

    suspend fun rebuildPieces(scene: Scene) {
        pieceNodes.forEach { scene.removeNode(it) }
        pieceNodes.clear()

        for (rank in 0..7) {
            for (file in 0..7) {
                val piece = board[file, rank] ?: continue
                val path = modelPath(piece.type)
                val model = Assets.loadGltfModel(path).getOrThrow()
                model.transform.setIdentity()
                model.transform.translate(file.toFloat(), 0.06f, rank.toFloat())
                model.transform.scale(0.5f)

                val tint = if (piece.color == PieceColor.WHITE) Color.WHITE else Color.BLACK
                model.meshes.values.forEach { mesh ->
                    mesh.shader = KslPbrShader {
                        color { constColor(tint) }
                        metallic(0f)
                        roughness(0.6f)
                    }
                }
                scene.addNode(model)
                pieceNodes += model
            }
        }
    }

    suspend fun setSelectionHighlights(scene: Scene, selected: Square?, legal: Collection<Square>) {
        highlightNodes.forEach { scene.removeNode(it) }
        highlightNodes.clear()

        val yellow = Color(1f, 0.92f, 0.2f, 0.5f)
        val green = Color(0.15f, 0.85f, 0.25f, 0.4f)

        selected?.let { addHighlightTile(scene, it, yellow) }

        val sel = selected
        for (sq in legal) {
            if (sel != null && sq.file == sel.file && sq.rank == sel.rank) continue
            addHighlightTile(scene, sq, green)
        }
    }

    private fun addHighlightTile(scene: Scene, sq: Square, color: Color) {
        val mesh = scene.addColorMesh {
            generate {
                withColor(color) {
                    cube { }
                }
            }
            shader = KslPbrShader {
                color { vertexColor() }
                metallic(0f)
                roughness(0.9f)
            }
            isOpaque = false
            transform.translate(sq.file.toFloat(), 0.12f, sq.rank.toFloat())
            transform.scale(Vec3f(0.42f, 0.04f, 0.42f))
        }
        highlightNodes += mesh
    }

    fun onMoveCompleted(movedBy: PieceColor) {
        if (gameMode != GameMode.VS_FRIEND) return
        val scene = sceneRef ?: return
        val targetYaw = if (movedBy == PieceColor.WHITE) PI else 0.0
        scene.coroutineScope.launch {
            delay(500)
            animateCamera(targetYaw)
        }
    }

    private suspend fun animateCamera(targetYaw: Double) {
        val scene = sceneRef ?: return
        val start = currentYaw
        val frames = 30
        repeat(frames) { i ->
            val t = (i + 1).toDouble() / frames
            val eased = if (t < 0.5) 4 * t * t * t else 1 - Math.pow(-2 * t + 2, 3.0) / 2
            val yaw = start + (targetYaw - start) * eased
            applyCamera(scene, yaw)
            delay(500L / frames)
        }
    }

    private fun applyCamera(scene: Scene, yaw: Double) {
        currentYaw = yaw
        val cx = 3.5
        val cz = 3.5
        val x = cx + sin(yaw) * cameraRadius
        val z = cz + cos(yaw) * cameraRadius
        scene.camera.position.set(Vec3f(x.toFloat(), cameraHeight.toFloat(), z.toFloat()))
        scene.camera.lookAt.set(Vec3f(cx.toFloat(), 0f, cz.toFloat()))
    }

    private fun addBoard(scene: Scene) {
        for (rank in 0..7) {
            for (file in 0..7) {
                val isLight = (rank + file) % 2 == 0
                val color = if (isLight) Color.WHITE else Color.BLACK
                scene.addColorMesh {
                    generate {
                        this.color = color
                        cube { }
                    }
                    shader = KslPbrShader {
                        color { vertexColor() }
                        metallic(0f)
                        roughness(0.75f)
                    }
                    transform.translate(file.toFloat(), -0.04f, rank.toFloat())
                    transform.scale(Vec3f(0.96f, 0.08f, 0.96f))
                }
            }
        }
    }

    private fun modelPath(pieceType: PieceType): String = when (pieceType) {
        PieceType.KING -> "textures/white/king/scene.gltf"
        PieceType.QUEEN -> "textures/white/queen/scene.gltf"
        PieceType.ROOK -> "textures/white/rook/scene.gltf"
        PieceType.BISHOP -> "textures/white/bishop/scene.gltf"
        PieceType.KNIGHT -> "textures/white/knight/scene.gltf"
        PieceType.PAWN -> "textures/white/pawn/scene.gltf"
    }
}
