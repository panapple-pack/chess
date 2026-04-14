package org.example.chess.ui

data class Settings(
    val mode: GameMode = GameMode.VS_AI,
    val aiDifficulty: Int = 5
) {
    init {
        require(aiDifficulty in 1..10) { "AI difficulty must be 1..10" }
    }
}

data class ScoreBoard(
    var white: Int = 0,
    var black: Int = 0
) {
    fun awardWhite() {
        white += 1
    }

    fun awardBlack() {
        black += 1
    }
}
