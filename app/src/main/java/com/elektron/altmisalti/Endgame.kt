package com.elektron.altmisalti

/**
 * Deste bitince iki elin tamamı bilinir (açık oyun); kalan hamleler alfa-beta ile sonuna kadar aranır.
 * En çok 12 hamle ve renge uyma zorunluluğu olduğundan arama ağacı küçüktür.
 */
object Endgame {
    /** Oyun puanı kart puanı farkından her zaman ağır bassın. */
    private const val GAME_POINT_WEIGHT = 1000
    private const val INFINITY = Int.MAX_VALUE

    fun bestMove(state: GameState): Card {
        require(state.phase == Phase.PLAYING) { "Hamle sırası yok" }
        val seat = state.turn
        var best = state.legalMoves().first()
        var bestValue = -INFINITY
        for (card in state.legalMoves()) {
            val value = value(Engine.playCard(state, card), seat, bestValue, INFINITY)
            if (value > bestValue) {
                bestValue = value
                best = card
            }
        }
        return best
    }

    /** [seat] açısından sonucun değeri: kazanılan/kaybedilen oyun puanı, eşitlikte kart puanı farkı. */
    private fun value(state: GameState, seat: Int, alphaIn: Int, betaIn: Int): Int {
        val called = autoCall(state)
        if (called != null) return value(called, seat, alphaIn, betaIn)
        return when (state.phase) {
            Phase.ROUND_OVER, Phase.GAME_OVER -> outcome(state, seat)
            Phase.TRICK_DONE -> value(Engine.collectTrick(state), seat, alphaIn, betaIn)
            Phase.PLAYING -> {
                val maximizing = state.turn == seat
                var alpha = alphaIn
                var beta = betaIn
                var best = if (maximizing) -INFINITY else INFINITY
                for (card in state.legalMoves()) {
                    val v = value(Engine.playCard(state, card), seat, alpha, beta)
                    if (maximizing) {
                        best = maxOf(best, v)
                        alpha = maxOf(alpha, best)
                    } else {
                        best = minOf(best, v)
                        beta = minOf(beta, best)
                    }
                    if (alpha >= beta) break
                }
                best
            }
        }
    }

    /** "Dur – 66!" kuralında iki oyuncu da 66'ya ulaşır ulaşmaz der varsayılır. */
    private fun autoCall(state: GameState): GameState? {
        val caller = (0 until Rules.PLAYERS).firstOrNull { state.canCall(it) } ?: return null
        return Engine.callSixtySix(state, caller)
    }

    private fun outcome(state: GameState, seat: Int): Int {
        val margin = state.score(seat) - state.score(Rules.other(seat))
        val points = when (state.roundWinner) {
            NO_WINNER -> 0
            seat -> state.roundPoints
            else -> -state.roundPoints
        }
        return points * GAME_POINT_WEIGHT + margin
    }
}
