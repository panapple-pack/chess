package org.example.chess.ui

import de.fabmax.kool.modules.ui2.*
import org.example.chess.board.Move
import org.example.chess.piece.PieceType

fun UiScope.chessMainPanel(
    model: ChessHudModel,
    onStart: () -> Unit,
    onBackToMenu: () -> Unit,
    onNewGame: () -> Unit,
    onPromotion: (Move) -> Unit
) {
    Column {
        modifier
            .size(340.dp, 560.dp)
            .align(AlignmentX.Start, AlignmentY.Top)
            .margin(all = 16.dp)
            .padding(horizontal = 16.dp, vertical = 16.dp)
            .background(RoundRectBackground(colors.background, 12.dp))

        if (model.inMenu.use()) {
            Text("Шахматы", "title") {
                modifier
                    .alignX(AlignmentX.Center)
                    .font(sizes.largeText)
                    .margin(bottom = sizes.largeGap)
            }
            Text("Режим", "m_label") {
                modifier.margin(bottom = sizes.gap)
            }
            Row {
                Button("Против ИИ", "m_ai") {
                    modifier
                        .width(Grow.Std)
                        .margin(end = sizes.gap)
                        .onClick { model.modeVsAi.set(true) }
                }
                Button("1 на 1", "m_fr") {
                    modifier
                        .width(Grow.Std)
                        .onClick { model.modeVsAi.set(false) }
                }
            }
            Text(
                if (model.modeVsAi.use()) "Режим: против ИИ"
                else "Режим: 1 на 1",
                "m_sel"
            ) {
                modifier
                    .margin(vertical = sizes.gap)
                    .alignX(AlignmentX.Center)
            }
            if (model.modeVsAi.use()) {
                Text("Сложность ИИ: ${model.aiLevel.use()}", "ai_lvl") {
                    modifier
                        .alignX(AlignmentX.Center)
                        .margin(top = sizes.gap)
                }
                Row {
                    Button("−", "ai_m") {
                        modifier
                            .width(Grow.Std)
                            .margin(end = sizes.gap)
                            .onClick {
                                model.aiLevel.set((model.aiLevel.value - 1).coerceIn(1, 10))
                            }
                    }
                    Button("+", "ai_p") {
                        modifier
                            .width(Grow.Std)
                            .onClick {
                                model.aiLevel.set((model.aiLevel.value + 1).coerceIn(1, 10))
                            }
                    }
                }
            }
            Button("Начать игру", "start") {
                modifier
                    .alignX(AlignmentX.Center)
                    .margin(top = sizes.largeGap * 2f)
                    .padding(horizontal = sizes.largeGap, vertical = sizes.gap)
                    .onClick {
                        onStart()
                        surface.triggerUpdate()
                    }
            }
        } else {
            Text(model.scoreLine.use(), "score") {
                modifier
                    .font(sizes.largeText)
                    .margin(bottom = sizes.gap)
            }
            Text(model.turnLine.use(), "turn") {
                modifier.margin(bottom = sizes.gap)
            }
            Text(model.statusLine.use(), "status") {
                modifier.margin(bottom = sizes.largeGap)
            }
            Row {
                Button("Новая партия", "new") {
                    modifier
                        .width(Grow.Std)
                        .margin(end = sizes.gap)
                        .onClick { onNewGame() }
                }
                Button("Меню", "menu") {
                    modifier
                        .width(Grow.Std)
                        .onClick { onBackToMenu() }
                }
            }
        }

        val prom = model.promotionMoves.use()
        if (prom != null && prom.isNotEmpty()) {
            Text("Превращение пешки", "prom_t") {
                modifier
                    .margin(top = sizes.largeGap)
                    .alignX(AlignmentX.Center)
            }
            val opts = prom.distinctBy { it.promotion }
            Row {
                for (m in opts.take(2)) {
                    promotionButton(m, onPromotion)
                }
            }
            if (opts.size > 2) {
                Row {
                    for (m in opts.drop(2)) {
                        promotionButton(m, onPromotion)
                    }
                }
            }
        }
    }
}

private fun RowScope.promotionButton(m: Move, onPromotion: (Move) -> Unit) {
    val label = when (m.promotion) {
        PieceType.QUEEN -> "Ферзь"
        PieceType.ROOK -> "Ладья"
        PieceType.BISHOP -> "Слон"
        PieceType.KNIGHT -> "Конь"
        else -> "?"
    }
    Button(label, "p_${m.promotion}") {
        modifier
            .width(Grow.Std)
            .margin(horizontal = 4.dp, vertical = 4.dp)
            .onClick { onPromotion(m) }
    }
}
