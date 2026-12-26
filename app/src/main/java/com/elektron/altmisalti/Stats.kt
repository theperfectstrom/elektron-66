package com.elektron.altmisalti

/** 66'da bir elin kazanana kazandırabileceği en yüksek oyun puanı (1, 2 ya da 3). */
private const val MAX_ROUND_GAME_POINTS = Rules.THREE_GAME_POINTS

/** Oyuncunun (insan) birikmiş istatistikleri; yalnız cihazda saklanır. */
data class Stats(
    val gamesWon: Int = 0,
    val gamesLost: Int = 0,
    val gamesAbandoned: Int = 0,
    val currentStreak: Int = 0,
    val bestStreak: Int = 0,
    /** Rakip hiç oyun puanı alamadan kazanılan oyunlar. */
    val shutoutWins: Int = 0,
    /** [Difficulty.ordinal] sırasıyla. */
    val wonByDifficulty: List<Int> = perDifficulty(),
    val lostByDifficulty: List<Int> = perDifficulty(),
    val roundsWon: Int = 0,
    val roundsLost: Int = 0,
    val roundsDrawn: Int = 0,
    /** Kazanılan eller, kazandırdığı oyun puanına göre: [0] = 1 puan, [1] = 2, [2] = 3. */
    val roundWinsByPoints: List<Int> = List(MAX_ROUND_GAME_POINTS) { 0 },
    val marriages20: Int = 0,
    val marriages40: Int = 0,
    val calls: Int = 0,
    val closes: Int = 0,
    val closesWon: Int = 0,
    val ninesExchanged: Int = 0,
    /** Bir elde ulaşılan en yüksek kart + evlilik puanı. */
    val bestRoundScore: Int = 0,
) {
    val gamesPlayed: Int
        get() = gamesWon + gamesLost

    val roundsPlayed: Int
        get() = roundsWon + roundsLost + roundsDrawn
}

fun perDifficulty(): List<Int> = List(Difficulty.entries.size) { 0 }

/** Yüzde, tam sayıya yuvarlanmış; [total] sıfırsa null (gösterilecek oran yok). */
fun percent(part: Int, total: Int): Int? =
    if (total <= 0) null else Math.round(part * 100f / total)

/** Durum geçişinden istatistik çıkarır: koz 9 değişimi, el sonu ve oyun sonu. */
fun Stats.afterTransition(old: GameState, new: GameState, difficulty: Difficulty): Stats {
    var stats = this
    if (exchangedNow(old, new)) stats = stats.copy(ninesExchanged = stats.ninesExchanged + 1)
    if (old.phase.inRound && !new.phase.inRound) stats = stats.withRound(new)
    if (old.phase != Phase.GAME_OVER && new.phase == Phase.GAME_OVER) stats = stats.withGame(new, difficulty)
    return stats
}

/** Bitmemiş oyun yerine yeni oyun açıldı. */
fun Stats.afterAbandon(): Stats = copy(gamesAbandoned = gamesAbandoned + 1)

private val Phase.inRound: Boolean
    get() = this == Phase.PLAYING || this == Phase.TRICK_DONE

private fun exchangedNow(old: GameState, new: GameState): Boolean {
    val note = new.note ?: return false
    return note.kind == NoteKind.EXCHANGE && note.seat == HUMAN_SEAT && note != old.note
}

private fun Stats.withRound(state: GameState): Stats {
    val humanMarriages = state.marriages[HUMAN_SEAT]
    val trumpMarriages = humanMarriages.count { it == state.trump }
    val closedByHuman = state.closedBy == HUMAN_SEAT
    val won = state.roundWinner == HUMAN_SEAT
    val byPoints = roundWinsByPoints.toMutableList()
    if (won) {
        val index = state.roundPoints.coerceIn(1, MAX_ROUND_GAME_POINTS) - 1
        byPoints[index] += 1
    }
    return copy(
        roundsWon = roundsWon + if (won) 1 else 0,
        roundsLost = roundsLost + if (state.roundWinner == BOT_SEAT) 1 else 0,
        roundsDrawn = roundsDrawn + if (state.roundWinner == NO_WINNER) 1 else 0,
        roundWinsByPoints = byPoints,
        marriages20 = marriages20 + humanMarriages.size - trumpMarriages,
        marriages40 = marriages40 + trumpMarriages,
        calls = calls + if (won && state.roundEnd == RoundEnd.CALLED) 1 else 0,
        closes = closes + if (closedByHuman) 1 else 0,
        closesWon = closesWon + if (closedByHuman && won) 1 else 0,
        bestRoundScore = maxOf(bestRoundScore, state.score(HUMAN_SEAT)),
    )
}

private fun Stats.withGame(state: GameState, difficulty: Difficulty): Stats {
    val won = Engine.winnerSeat(state) == HUMAN_SEAT
    val streak = if (won) currentStreak + 1 else 0
    val wonBy = wonByDifficulty.toMutableList()
    val lostBy = lostByDifficulty.toMutableList()
    if (won) wonBy[difficulty.ordinal] += 1 else lostBy[difficulty.ordinal] += 1
    return copy(
        gamesWon = gamesWon + if (won) 1 else 0,
        gamesLost = gamesLost + if (won) 0 else 1,
        currentStreak = streak,
        bestStreak = maxOf(bestStreak, streak),
        shutoutWins = shutoutWins + if (won && state.scores[BOT_SEAT] == 0) 1 else 0,
        wonByDifficulty = wonBy,
        lostByDifficulty = lostBy,
    )
}
