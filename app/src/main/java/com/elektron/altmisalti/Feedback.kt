package com.elektron.altmisalti

/** Oyuncuya ses ya da titreşimle bildirilen anlar. */
enum class FeedbackEvent {
    DEALT,
    YOUR_TURN,
    CARD_PLAYED,
    MARRIAGE,
    /** Oynanamayan karta dokunuldu; durum geçişinden değil, doğrudan ViewModel'den çalınır. */
    ILLEGAL_MOVE,
    TRICK_WON,
    TRICK_LOST,
    ROUND_GOOD,
    ROUND_BAD,
    GAME_WON,
    GAME_LOST,
}

private const val FULL_STOCK_SIZE = 24 - Rules.HAND_SIZE * Rules.PLAYERS

/** Sıra insandaysa ve bir kart seçmesi bekleniyorsa true. */
fun humanMustAct(state: GameState): Boolean =
    state.phase == Phase.PLAYING && state.turn == HUMAN_SEAT

/** İki durum arasındaki geçişte oyuncuya bildirilecek anlar; sırayla çalınır. */
fun feedbackEvents(old: GameState, new: GameState): List<FeedbackEvent> {
    val events = mutableListOf<FeedbackEvent>()
    // Yeni dağıtılmış el: hiç kart oynanmamış, deste dolu ve eller değişmiş.
    val freshDeal = new.phase == Phase.PLAYING && new.played.isEmpty() && new.trick.isEmpty() &&
        new.stock.size == FULL_STOCK_SIZE && new.hands != old.hands
    if (freshDeal) events += FeedbackEvent.DEALT
    if (new.trick.size > old.trick.size) events += FeedbackEvent.CARD_PLAYED
    if (new.note != old.note && new.note?.kind == NoteKind.MARRIAGE) events += FeedbackEvent.MARRIAGE
    if (old.phase == Phase.TRICK_DONE && new.phase != Phase.TRICK_DONE) {
        val winner = trickWinnerSeat(old)
        events += if (winner == HUMAN_SEAT) FeedbackEvent.TRICK_WON else FeedbackEvent.TRICK_LOST
    }
    if (new.phase == Phase.ROUND_OVER && old.phase != Phase.ROUND_OVER && new.roundWinner != NO_WINNER) {
        events += if (new.roundWinner == HUMAN_SEAT) FeedbackEvent.ROUND_GOOD else FeedbackEvent.ROUND_BAD
    }
    if (new.phase == Phase.GAME_OVER && old.phase != Phase.GAME_OVER) {
        events += if (Engine.winnerSeat(new) == HUMAN_SEAT) FeedbackEvent.GAME_WON else FeedbackEvent.GAME_LOST
    }
    if (humanMustAct(new) && !humanMustAct(old)) events += FeedbackEvent.YOUR_TURN
    return events
}

/** Dağıtım sesi, masa ilk kez çizilene kadar bekler (yavaş cihazda ilk çizim gecikir). */
const val DEAL_SOUND_DELAY_MS = 350L

/**
 * Sesin ne kadar sonra çalınacağı: kart ve "sıra sende" sesi, kart kayarak yerine oturunca; dağıtım sesi masa
 * görününce. Böylece ses görüntünün önüne geçmez. Diğer anlar hemen bildirilir.
 */
fun soundDelayMs(event: FeedbackEvent, animationsOn: Boolean): Long = when (event) {
    FeedbackEvent.CARD_PLAYED, FeedbackEvent.YOUR_TURN -> if (animationsOn) PLAY_MS.toLong() else 0L
    FeedbackEvent.DEALT -> DEAL_SOUND_DELAY_MS
    else -> 0L
}
