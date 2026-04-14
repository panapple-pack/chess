package org.example.chess.audio

import javazoom.jl.player.Player
import java.io.BufferedInputStream

class MoveSoundPlayer(
    private val resourcePath: String = "/sound_effects/moving.mp3"
) {
    fun play() {
        Thread {
            runCatching {
                val stream = javaClass.getResourceAsStream(resourcePath) ?: return@runCatching
                BufferedInputStream(stream).use { input ->
                    Player(input).play()
                }
            }
        }.start()
    }
}
