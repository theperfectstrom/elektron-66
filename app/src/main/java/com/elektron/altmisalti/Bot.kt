package com.elektron.altmisalti

import kotlin.random.Random

object Bot {
    private const val EASY_MISTAKE_CHANCE = 0.4
    /** Orta bot bu puana gelince ve elinde koz as/10 varsa desteyi kapatır. */
    private const val NORMAL_CLOSE_SCORE = 50
    /** Bu puanlık kart rakipten gelirse kozla alınmaya değer (as ya da 10). */
    private const val VALUABLE_LEAD_POINTS = 10
    /** Kesin alınan bir elde rakipten ortalama gelen puan (kapatma tahmini için). */
    private const val AVERAGE_CAPTURE = 4

    fun shouldClose(state: GameState, difficulty: Difficulty): Boolean {
        if (!state.canClose()) return false
        val seat = state.turn
        val hand = state.hands[seat]
        return when (difficulty) {
            Difficulty.EASY -> false
            Difficulty.NORMAL -> state.score(seat) >= NORMAL_CLOSE_SCORE &&
                hand.any { it.suit == state.trump && (it.rank == RANK_ACE || it.rank == RANK_TEN) }
            Difficulty.HARD, Difficulty.VERY_HARD -> {
                val potential = state.score(seat) + sureWinners(state, seat).sumOf { it.points + AVERAGE_CAPTURE }
                state.tricksWon[seat] > 0 && potential >= Rules.WIN_POINTS
            }
        }
    }

    fun chooseCard(state: GameState, difficulty: Difficulty, random: Random = Random.Default): Card {
        val legal = state.legalMoves()
        if (difficulty == Difficulty.EASY && random.nextDouble() < EASY_MISTAKE_CHANCE) {
            return legal.random(random)
        }
        // Deste bitince bütün kartlar bilinir: çok zor bot kalan eli sonuna kadar hesaplar.
        if (difficulty == Difficulty.VERY_HARD && state.stock.isEmpty()) return Endgame.bestMove(state)
        val memory = difficulty == Difficulty.HARD || difficulty == Difficulty.VERY_HARD
        return if (state.trick.isEmpty()) lead(state, memory) else follow(state, legal, memory)
    }

    private fun lead(state: GameState, memory: Boolean): Card {
        val hand = state.hands[state.turn]
        marriageLead(hand, state.trump)?.let { return it }
        if (state.strict) {
            val unseen = if (memory) unseenCards(state, state.turn) else fullDeck() - hand.toSet()
            val winners = hand.filter { isTopRemaining(it, unseen) }
            // Önce kozları çekip rakibi kozsuz bırak, sonra büyük renk kartlarını al.
            val best = winners.sortedWith(compareByDescending<Card> { it.suit == state.trump }.thenByDescending { it.points })
            return best.firstOrNull() ?: hand.minWith(cheapestFirst(state.trump))
        }
        val safe = hand.filterNot { Rules.isMarriageLead(it, hand) || it.suit == state.trump }
        val candidates = safe.ifEmpty { hand }
        return candidates.minWith(cheapestFirst(state.trump))
    }

    private fun follow(state: GameState, legal: List<Card>, memory: Boolean): Card {
        val lead = state.trick.first()
        val winners = legal.filter { Rules.beats(it, lead, state.trump) }
        val cheapestWinner = winners.minWithOrNull(cheapestFirst(state.trump))
        if (state.strict) {
            return cheapestWinner ?: legal.minWith(cheapestFirst(state.trump))
        }
        val seat = state.turn
        val sameSuitWinner = winners.filter { it.suit == lead.suit }.minWithOrNull(cheapestFirst(state.trump))
        val reachesWin = cheapestWinner != null &&
            state.score(seat) + lead.points + cheapestWinner.points >= Rules.WIN_POINTS
        return when {
            memory && reachesWin -> requireNotNull(cheapestWinner)
            sameSuitWinner != null -> sameSuitWinner
            lead.points >= VALUABLE_LEAD_POINTS && cheapestWinner != null -> cheapestWinner
            else -> discard(state.hands[seat], state.trump)
        }
    }

    /**
     * Kapalı oyunda kesin alınacak kartlar: kalan en büyük kozlar; bunlar rakibin bütün
     * kozlarını çekmeye yetiyorsa renklerin en büyükleri de kesindir.
     */
    private fun sureWinners(state: GameState, seat: Int): List<Card> {
        val unseen = unseenCards(state, seat)
        val (trumps, others) = state.hands[seat].partition { it.suit == state.trump }
        val sureTrumps = trumps.filter { isTopRemaining(it, unseen) }
        val opponentTrumps = unseen.count { it.suit == state.trump }
        if (sureTrumps.size < opponentTrumps) return sureTrumps
        return sureTrumps + others.filter { isTopRemaining(it, unseen) }
    }

    /** Evlilik bozulmasın, koz harcanmasın: en değersiz renk kartını verir. */
    private fun discard(hand: List<Card>, trump: Suit): Card {
        val safe = hand.filterNot { Rules.isMarriageLead(it, hand) || it.suit == trump }
        return safe.ifEmpty { hand }.minWith(cheapestFirst(trump))
    }

    /** Evlilik varsa kızı atar (kozdaki 40 önce); puan kızla daha az riske girer. */
    private fun marriageLead(hand: List<Card>, trump: Suit): Card? =
        hand.filter { it.rank == RANK_QUEEN && Rules.isMarriageLead(it, hand) }
            .maxByOrNull { if (it.suit == trump) 1 else 0 }

    private fun cheapestFirst(trump: Suit): Comparator<Card> =
        compareBy<Card> { it.suit == trump }.thenBy { it.points }.thenBy { it.power }

    /** Oyuncunun görmediği kartlar: rakibin eli bunların içindedir. Açıktaki koz kartı bilinir. */
    fun unseenCards(state: GameState, seat: Int): Set<Card> {
        val known = state.hands[seat] + state.played + state.trick + listOfNotNull(state.stock.lastOrNull())
        return fullDeck().toSet() - known.toSet()
    }

    private fun isTopRemaining(card: Card, unseen: Collection<Card>): Boolean =
        unseen.none { it.suit == card.suit && it.power > card.power }
}
