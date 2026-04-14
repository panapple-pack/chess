package org.example.chess.scene

import de.fabmax.kool.math.RayF
import org.example.chess.board.Square
import kotlin.math.abs
import kotlin.math.roundToInt

object BoardRayPick {
    /** Плоскость доски: y = 0 (центры клеток по целым координатам). */
    fun intersectSquare(ray: RayF): Square? {
        val oy = ray.origin.y
        val dy = ray.direction.y
        if (abs(dy) < 1e-5f) return null
        val t = -oy / dy
        if (t < 0f) return null
        val x = ray.origin.x + t * ray.direction.x
        val z = ray.origin.z + t * ray.direction.z
        val file = x.roundToInt().coerceIn(0, 7)
        val rank = z.roundToInt().coerceIn(0, 7)
        return Square(file, rank)
    }
}
