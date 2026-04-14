package org.example.chess.scene

import kotlinx.coroutines.delay
import org.example.chess.piece.PieceColor
import org.example.chess.piece.PieceType
import org.example.chess.ui.GameMode
import kotlin.math.PI

/**
 * Lightweight scene-state model prepared for 3D integration with Kool.
 * Keeps camera orientation and turns it by 180 deg in local 1v1 mode.
 */
class GameScene(
    private val mode: GameMode
) {
    val boardLightColor: Int = 0xFFFFFFFF.toInt()
    val boardDarkColor: Int = 0xFF000000.toInt()
    val moveSoundPath: String = "sound_effects/moving.mp3"

    var cameraYawRadians: Double = 0.0
        private set

    fun modelPath(pieceType: PieceType): String = when (pieceType) {
        PieceType.KING -> "textures/white/king/scene.gltf"
        PieceType.QUEEN -> "textures/white/queen/scene.gltf"
        PieceType.ROOK -> "textures/white/rook/scene.gltf"
        PieceType.BISHOP -> "textures/white/bishop/scene.gltf"
        PieceType.KNIGHT -> "textures/white/knight/scene.gltf"
        PieceType.PAWN -> "textures/white/pawn/scene.gltf"
    }

    fun tintFor(color: PieceColor): Int = if (color == PieceColor.WHITE) 0xFFFFFFFF.toInt() else 0xFF000000.toInt()

    suspend fun onMoveCompleted(movedBy: PieceColor) {
        if (mode != GameMode.VS_FRIEND) return
        delay(500)
        val target = if (movedBy == PieceColor.WHITE) PI else 0.0
        animateCameraTo(target, 500)
    }

    private suspend fun animateCameraTo(targetYaw: Double, durationMs: Long) {
        val start = cameraYawRadians
        val frames = 30
        repeat(frames) { frame ->
            val t = (frame + 1).toDouble() / frames.toDouble()
            val eased = easeInOutCubic(t)
            cameraYawRadians = lerp(start, targetYaw, eased)
            delay(durationMs / frames)
        }
    }

    private fun easeInOutCubic(t: Double): Double = if (t < 0.5) 4 * t * t * t else 1 - Math.pow(-2 * t + 2, 3.0) / 2

    private fun lerp(a: Double, b: Double, t: Double): Double = a + (b - a) * t
}
