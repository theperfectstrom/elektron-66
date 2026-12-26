package com.elektron.altmisalti

import kotlin.random.Random

enum class Phase { PLAYING, TRICK_DONE, ROUND_OVER, GAME_OVER }

const val HUMAN_SEAT = 0
const val BOT_SEAT = 1

/** Rakibin adı her yeni oyunda bu listeden rastgele seçilir. */
val BOT_NAMES = listOf(
    "Can", "Ayşe", "Mehmet", "Zeynep", "Ali", "Elif", "Hasan", "Fatma", "Mustafa", "Emine",
    "Ahmet", "Hatice", "Hüseyin", "Selin", "Murat", "Deniz", "Kemal", "Leyla", "Osman", "Nur",
)

/** Masada duyurulan son olay; bir sonraki el toplanınca silinir. */
enum class NoteKind { MARRIAGE, EXCHANGE, CLOSED }

/** [card]: koz 9'u değişiminde alınan açık koz kartı (balonda gösterilir). */
data class Note(val seat: Int, val kind: NoteKind, val suit: Suit? = null, val points: Int = 0, val card: Card? = null)

/**
 * Elin nasıl bittiği; sonuç penceresinde açıklanır. CALLED: "Dur – 66!" dendi.
 * HIGHER_SCORE / DRAW: [RuleSet.CALL]'da kimse 66 demedi, puanlar karşılaştırıldı.
 */
enum class RoundEnd { REACHED_66, CALLED, CLOSE_FAILED, LAST_TRICK, HIGHER_SCORE, DRAW }

/** Berabere biten elde kazanan koltuk yerine konur. */
const val NO_WINNER = -1

data class GameState(
    val phase: Phase,
    val hands: List<List<Card>>,
    /** Kapalı deste; son kart açıkta duran koz kartıdır ve en son o çekilir. */
    val stock: List<Card>,
    val trump: Suit,
    val dealer: Int,
    val turn: Int,
    val trickLeader: Int,
    val target: Int,
    val scores: List<Int> = List(Rules.PLAYERS) { 0 },
    val round: Int = 1,
    val trick: List<Card> = emptyList(),
    val closedBy: Int? = null,
    val closerOpponentHadTrick: Boolean = false,
    val cardPoints: List<Int> = List(Rules.PLAYERS) { 0 },
    /** Söylenen evlilikler; oyuncu ilk elini alana kadar puana sayılmaz. */
    val marriagePoints: List<Int> = List(Rules.PLAYERS) { 0 },
    val marriages: List<List<Suit>> = List(Rules.PLAYERS) { emptyList() },
    val tricksWon: List<Int> = List(Rules.PLAYERS) { 0 },
    /** Toplanmış kartlar; zor bot hangi kartların çıktığını buradan bilir. */
    val played: List<Card> = emptyList(),
    val note: Note? = null,
    /** Son toplanan el ve onu ilk atan; oyuncu "Son el" ile yeniden bakabilir. */
    val lastTrick: List<Card> = emptyList(),
    val lastTrickLeader: Int = 0,
    val roundWinner: Int = NO_WINNER,
    val roundPoints: Int = 0,
    val roundEnd: RoundEnd? = null,
    val rules: RuleSet = RuleSet.AUTO,
    val botName: String = BOT_NAMES.first(),
) {
    /** Deste bitti ya da kapatıldı: renge uyma ve büyütme zorunlu. */
    val strict: Boolean
        get() = closedBy != null || stock.isEmpty()

    /** Açıkta görünen koz kartı; deste kapatılınca ya da bitince yok. */
    val faceUpTrump: Card?
        get() = if (closedBy == null) stock.lastOrNull() else null

    fun score(seat: Int): Int {
        val marriages = if (tricksWon[seat] > 0) marriagePoints[seat] else 0
        return cardPoints[seat] + marriages
    }

    fun legalMoves(): List<Card> = Rules.legalMoves(hands[turn], trick, trump, strict)

    /** Kart evliliği boşa harcıyorsa ve başka seçenek varsa uyarılır; zorunlu hamlede sorulmaz. */
    fun wastesMarriage(card: Card): Boolean =
        Rules.breaksMarriage(card, hands[turn], trick) && legalMoves().size > 1

    fun canClose(): Boolean =
        phase == Phase.PLAYING &&
            trick.isEmpty() &&
            closedBy == null &&
            stock.size > Rules.MIN_STOCK_FOR_ACTION

    /** [RuleSet.CALL]'da 66'ya ulaşan oyuncu el bitmeden "Dur – 66!" diyebilir. */
    fun canCall(seat: Int): Boolean =
        rules == RuleSet.CALL &&
            (phase == Phase.PLAYING || phase == Phase.TRICK_DONE) &&
            score(seat) >= Rules.WIN_POINTS
}

object Engine {
    fun newGame(
        random: Random,
        target: Int,
        rules: RuleSet = RuleSet.AUTO,
        botName: String = BOT_NAMES.random(random),
    ): GameState {
        require(target > 0) { "Hedef puan pozitif olmalı: $target" }
        val scores = List(Rules.PLAYERS) { 0 }
        // İlk elde dağıtan bot olur; böylece oyuna insan başlar.
        val first = deal(dealer = BOT_SEAT, scores = scores, round = 1, target = target, random = random)
        return first.copy(rules = rules, botName = botName)
    }

    fun nextRound(state: GameState, random: Random): GameState =
        deal(Rules.other(state.dealer), state.scores, state.round + 1, state.target, random)
            .copy(rules = state.rules, botName = state.botName)

    /** Dağıtmayan 6, dağıtan 6 kart alır; kalan 12 kart deste, en alttaki açık koz. */
    fun deal(dealer: Int, scores: List<Int>, round: Int, target: Int, random: Random): GameState {
        val deck = fullDeck().shuffled(random)
        val first = Rules.other(dealer)
        val hands = MutableList(Rules.PLAYERS) { emptyList<Card>() }
        hands[first] = deck.take(Rules.HAND_SIZE).sortedWith(handOrder)
        hands[dealer] = deck.drop(Rules.HAND_SIZE).take(Rules.HAND_SIZE).sortedWith(handOrder)
        val stock = deck.drop(Rules.HAND_SIZE * Rules.PLAYERS)
        return GameState(
            phase = Phase.PLAYING,
            hands = hands,
            stock = stock,
            trump = stock.last().suit,
            dealer = dealer,
            turn = first,
            trickLeader = first,
            target = target,
            scores = scores,
            round = round,
        )
    }

    /** İlk atılan papaz ya da kızın eşi eldeyse evlilik kendiliğinden söylenir. */
    fun playCard(state: GameState, card: Card): GameState {
        require(state.phase == Phase.PLAYING) { "Kart oynama sırası değil" }
        require(card in state.legalMoves()) { "Geçersiz kart: $card" }
        val seat = state.turn
        val hand = state.hands[seat]
        val hands = state.hands.toMutableList()
        hands[seat] = hand - card
        val trick = state.trick + card
        var next = state.copy(hands = hands, trick = trick)
        if (state.trick.isEmpty() && Rules.isMarriageLead(card, hand)) {
            next = declareMarriage(next, seat, card.suit)
            if (autoWins(next, seat)) return finishRound(next, seat, RoundEnd.REACHED_66)
        }
        return if (trick.size == Rules.PLAYERS) {
            next.copy(phase = Phase.TRICK_DONE)
        } else {
            next.copy(turn = Rules.other(seat))
        }
    }

    fun close(state: GameState): GameState {
        require(state.canClose()) { "Deste kapatılamaz" }
        val seat = state.turn
        return state.copy(
            closedBy = seat,
            closerOpponentHadTrick = state.tricksWon[Rules.other(seat)] > 0,
            note = Note(seat, NoteKind.CLOSED),
        )
    }

    /** "Dur – 66!": eli o anda bitirir; puanlar 66'ya ulaşılmış gibi hesaplanır. */
    fun callSixtySix(state: GameState, seat: Int): GameState {
        require(state.canCall(seat)) { "66 denemez" }
        return finishRound(state, seat, RoundEnd.CALLED)
    }

    /** Eli alan önce çeker; deste kapalıysa çekilmez. */
    fun collectTrick(state: GameState): GameState {
        require(state.phase == Phase.TRICK_DONE) { "Toplanacak el yok" }
        val winner = trickWinnerSeat(state)
        val loser = Rules.other(winner)
        val cardPoints = state.cardPoints.toMutableList()
        cardPoints[winner] += state.trick.sumOf { it.points }
        val tricksWon = state.tricksWon.toMutableList()
        tricksWon[winner] += 1
        val hands = state.hands.toMutableList()
        var stock = state.stock
        if (state.closedBy == null && stock.isNotEmpty()) {
            hands[winner] = (hands[winner] + stock[0]).sortedWith(handOrder)
            hands[loser] = (hands[loser] + stock[1]).sortedWith(handOrder)
            stock = stock.drop(Rules.PLAYERS)
        }
        val lastTrick = hands.all { it.isEmpty() }
        if (lastTrick && state.closedBy == null) cardPoints[winner] += Rules.LAST_TRICK_BONUS
        val next = state.copy(
            phase = Phase.PLAYING,
            hands = hands,
            stock = stock,
            trick = emptyList(),
            trickLeader = winner,
            turn = winner,
            cardPoints = cardPoints,
            tricksWon = tricksWon,
            played = state.played + state.trick,
            note = null,
            lastTrick = state.trick,
            lastTrickLeader = state.trickLeader,
        )
        return when {
            autoWins(next, winner) -> finishRound(next, winner, RoundEnd.REACHED_66)
            lastTrick && next.closedBy != null -> finishRound(next, loserOfClose(next), RoundEnd.CLOSE_FAILED)
            lastTrick && next.rules == RuleSet.CALL -> finishByScore(next)
            lastTrick -> finishRound(next, winner, RoundEnd.LAST_TRICK)
            next.rules == RuleSet.AUTO -> exchangeTrumpNine(next)
            else -> next
        }
    }

    fun winnerSeat(state: GameState): Int = state.scores.indices.maxBy { state.scores[it] }

    /** Elde koz 9'u olan, el almışsa ve deste açıksa onu açıktaki kozla değiştirebilir. */
    fun canExchange(state: GameState, seat: Int): Boolean =
        state.closedBy == null &&
            state.stock.size > Rules.MIN_STOCK_FOR_ACTION &&
            state.tricksWon[seat] > 0 &&
            Card(state.trump, RANK_NINE) in state.hands[seat]

    /** [RuleSet.CALL]'da sıra kendisindeyken ve yer boşken yapılan elle değişim. */
    fun canExchangeNow(state: GameState, seat: Int): Boolean =
        state.phase == Phase.PLAYING &&
            state.turn == seat &&
            state.trick.isEmpty() &&
            canExchange(state, seat)

    fun exchange(state: GameState): GameState {
        require(canExchangeNow(state, state.turn)) { "Koz 9'u değiştirilemez" }
        return exchangeTrumpNine(state)
    }

    private fun exchangeTrumpNine(state: GameState): GameState {
        val seat = state.turn
        if (!canExchange(state, seat)) return state
        val nine = Card(state.trump, RANK_NINE)
        val faceUp = state.stock.last()
        val hands = state.hands.toMutableList()
        hands[seat] = (hands[seat] - nine + faceUp).sortedWith(handOrder)
        return state.copy(
            hands = hands,
            stock = state.stock.dropLast(1) + nine,
            note = Note(seat, NoteKind.EXCHANGE, card = faceUp),
        )
    }

    /** [RuleSet.AUTO]'da 66'ya ulaşan anında kazanır; [RuleSet.CALL]'da "Dur" demesi gerekir. */
    private fun autoWins(state: GameState, seat: Int): Boolean =
        state.rules == RuleSet.AUTO && state.score(seat) >= Rules.WIN_POINTS

    private fun declareMarriage(state: GameState, seat: Int, suit: Suit): GameState {
        val value = Rules.marriageValue(suit, state.trump)
        val points = state.marriagePoints.toMutableList()
        points[seat] += value
        val marriages = state.marriages.toMutableList()
        marriages[seat] = marriages[seat] + suit
        return state.copy(
            marriagePoints = points,
            marriages = marriages,
            note = Note(seat, NoteKind.MARRIAGE, suit, value),
        )
    }

    private fun loserOfClose(state: GameState): Int = Rules.other(requireNotNull(state.closedBy))

    /** Kimse 66 demedi: puanı yüksek olan 1 oyun puanı alır, eşitse kimse almaz. */
    private fun finishByScore(state: GameState): GameState {
        val human = state.score(HUMAN_SEAT)
        val bot = state.score(BOT_SEAT)
        if (human == bot) {
            return state.copy(
                phase = Phase.ROUND_OVER,
                roundWinner = NO_WINNER,
                roundPoints = 0,
                roundEnd = RoundEnd.DRAW,
            )
        }
        val winner = if (human > bot) HUMAN_SEAT else BOT_SEAT
        return finishRound(state, winner, RoundEnd.HIGHER_SCORE)
    }

    private fun finishRound(state: GameState, winner: Int, end: RoundEnd): GameState {
        val loser = Rules.other(winner)
        val closer = state.closedBy
        val points = when {
            // Kapatan yatarsa rakip en az ceza puanı alır.
            closer != null && closer != winner -> maxOf(
                Rules.closePenalty(state.closerOpponentHadTrick, state.rules),
                Rules.gamePoints(state.score(loser), state.tricksWon[loser]),
            )
            end == RoundEnd.LAST_TRICK || end == RoundEnd.HIGHER_SCORE -> Rules.ONE_GAME_POINT
            else -> Rules.gamePoints(state.score(loser), state.tricksWon[loser])
        }
        val scores = state.scores.toMutableList()
        scores[winner] += points
        val gameOver = scores[winner] >= state.target
        val finalEnd = if (closer != null && closer != winner) RoundEnd.CLOSE_FAILED else end
        return state.copy(
            phase = if (gameOver) Phase.GAME_OVER else Phase.ROUND_OVER,
            scores = scores,
            roundWinner = winner,
            roundPoints = points,
            roundEnd = finalEnd,
        )
    }
}

/** Yerdeki eli alan oyuncunun koltuğu. */
fun trickWinnerSeat(state: GameState): Int {
    val index = Rules.trickWinnerIndex(state.trick, state.trump)
    return (state.trickLeader + index) % Rules.PLAYERS
}
