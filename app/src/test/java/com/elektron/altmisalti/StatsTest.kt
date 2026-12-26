package com.elektron.altmisalti

import kotlin.random.Random
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class StatsTest {
    private val playing = Engine.newGame(Random(1), target = 7)

    private fun roundOver(
        winner: Int,
        points: Int,
        phase: Phase = Phase.ROUND_OVER,
        scores: List<Int> = listOf(0, 0),
        closedBy: Int? = null,
        end: RoundEnd = RoundEnd.REACHED_66,
        humanMarriages: List<Suit> = emptyList(),
    ) = playing.copy(
        phase = phase,
        roundWinner = winner,
        roundPoints = points,
        scores = scores,
        closedBy = closedBy,
        roundEnd = end,
        marriages = listOf(humanMarriages, emptyList()),
        marriagePoints = listOf(humanMarriages.sumOf { Rules.marriageValue(it, playing.trump) }, 0),
        cardPoints = listOf(50, 30),
        tricksWon = listOf(3, 2),
    )

    @Test
    fun wonRoundCountsPointsMarriagesAndClose() {
        val other = Suit.entries.first { it != playing.trump }
        val end = roundOver(
            winner = HUMAN_SEAT,
            points = 2,
            closedBy = HUMAN_SEAT,
            humanMarriages = listOf(playing.trump, other),
        )
        val stats = Stats().afterTransition(playing, end, Difficulty.NORMAL)
        assertEquals(1, stats.roundsWon)
        assertEquals(listOf(0, 1, 0), stats.roundWinsByPoints)
        assertEquals(1, stats.marriages20)
        assertEquals(1, stats.marriages40)
        assertEquals(1, stats.closes)
        assertEquals(1, stats.closesWon)
        assertEquals(50 + 40 + 20, stats.bestRoundScore)
        assertEquals(0, stats.gamesPlayed)
    }

    @Test
    fun failedCloseAndDrawAreCounted() {
        val lost = Stats().afterTransition(playing, roundOver(BOT_SEAT, 3, closedBy = HUMAN_SEAT), Difficulty.HARD)
        assertEquals(1, lost.roundsLost)
        assertEquals(1, lost.closes)
        assertEquals(0, lost.closesWon)
        val drawn = lost.afterTransition(playing, roundOver(NO_WINNER, 0, end = RoundEnd.DRAW), Difficulty.HARD)
        assertEquals(1, drawn.roundsDrawn)
        assertEquals(2, drawn.roundsPlayed)
    }

    @Test
    fun gameOverUpdatesStreakDifficultyAndShutout() {
        val win = roundOver(HUMAN_SEAT, 3, Phase.GAME_OVER, scores = listOf(7, 0))
        val once = Stats().afterTransition(playing, win, Difficulty.HARD)
        val twice = once.afterTransition(playing, win, Difficulty.HARD)
        assertEquals(2, twice.gamesWon)
        assertEquals(2, twice.currentStreak)
        assertEquals(2, twice.bestStreak)
        assertEquals(2, twice.shutoutWins)
        assertEquals(2, twice.wonByDifficulty[Difficulty.HARD.ordinal])
        val loss = roundOver(BOT_SEAT, 1, Phase.GAME_OVER, scores = listOf(3, 7))
        val after = twice.afterTransition(playing, loss, Difficulty.EASY)
        assertEquals(0, after.currentStreak)
        assertEquals(2, after.bestStreak)
        assertEquals(1, after.lostByDifficulty[Difficulty.EASY.ordinal])
        assertEquals(3, after.gamesPlayed)
    }

    @Test
    fun nextRoundAndGameOverScreenDoNotCountTwice() {
        val end = roundOver(HUMAN_SEAT, 1, Phase.GAME_OVER, scores = listOf(7, 2))
        val stats = Stats().afterTransition(playing, end, Difficulty.NORMAL)
        assertEquals(stats, stats.afterTransition(end, end, Difficulty.NORMAL))
        val next = Engine.nextRound(roundOver(HUMAN_SEAT, 1), Random(2))
        assertEquals(stats, stats.afterTransition(roundOver(HUMAN_SEAT, 1), next, Difficulty.NORMAL))
    }

    @Test
    fun exchangeCountsOnceAndOnlyForHuman() {
        val exchanged = playing.copy(note = Note(HUMAN_SEAT, NoteKind.EXCHANGE))
        val stats = Stats().afterTransition(playing, exchanged, Difficulty.NORMAL)
        assertEquals(1, stats.ninesExchanged)
        assertEquals(stats, stats.afterTransition(exchanged, exchanged.copy(turn = BOT_SEAT), Difficulty.NORMAL))
        val bot = playing.copy(note = Note(BOT_SEAT, NoteKind.EXCHANGE))
        assertEquals(Stats(), Stats().afterTransition(playing, bot, Difficulty.NORMAL))
    }

    @Test
    fun callIsCountedWhenHumanSaysSixtySix() {
        val stats = Stats().afterTransition(playing, roundOver(HUMAN_SEAT, 1, end = RoundEnd.CALLED), Difficulty.NORMAL)
        assertEquals(1, stats.calls)
    }

    @Test
    fun percentRoundsAndHandlesZero() {
        assertNull(percent(0, 0))
        assertEquals(67, percent(2, 3))
        assertEquals(100, percent(5, 5))
    }

    @Test
    fun speedSettingKeepsSlowAndVeryFast() {
        assertEquals(BotSpeed.SLOW, parseSettings(null, "SLOW", null, null, null).speed)
        assertEquals(BotSpeed.VERY_FAST, parseSettings(null, "VERY_FAST", null, null, null).speed)
    }

    @Test
    fun cornerSizeSettingIsStored() {
        assertEquals(CornerSize.LARGE, parseSettings(null, null, null, null, null).cornerSize)
        assertEquals(CornerSize.HUGE, parseSettings(null, null, null, null, null, cornerSizeName = "HUGE").cornerSize)
    }

    @Test
    fun numberCardsHaveOnePipPerValue() {
        for (rank in 2..10) {
            val spots = pipSpots(rank)
            assertEquals(rank, spots.size)
            assertEquals(rank, spots.toSet().size)
            spots.forEach { assertTrue(it.x in 0f..1f && it.y in 0f..1f) }
        }
        assertTrue(pipSpots(RANK_ACE).isEmpty())
        assertTrue(pipSpots(RANK_KING).isEmpty())
    }

    @Test
    fun statsScreenReturnsHome() {
        assertEquals(Screen.HOME, backTarget(Screen.STATS, Screen.HOME))
    }
}
