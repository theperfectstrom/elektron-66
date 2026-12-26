package com.elektron.altmisalti

import android.content.Context
import android.content.SharedPreferences

/** İstatistikleri ayarlardan ayrı SharedPreferences dosyasında saklar; okuma IO iş parçacığında yapılmalı. */
class StatsStore(context: Context) {
    private val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun load(): Stats = Stats(
        gamesWon = int(KEY_GAMES_WON),
        gamesLost = int(KEY_GAMES_LOST),
        gamesAbandoned = int(KEY_GAMES_ABANDONED),
        currentStreak = int(KEY_CURRENT_STREAK),
        bestStreak = int(KEY_BEST_STREAK),
        shutoutWins = int(KEY_SHUTOUT_WINS),
        wonByDifficulty = Difficulty.entries.map { int(KEY_WON_PREFIX + it.name) },
        lostByDifficulty = Difficulty.entries.map { int(KEY_LOST_PREFIX + it.name) },
        roundsWon = int(KEY_ROUNDS_WON),
        roundsLost = int(KEY_ROUNDS_LOST),
        roundsDrawn = int(KEY_ROUNDS_DRAWN),
        roundWinsByPoints = Stats().roundWinsByPoints.indices.map { int(KEY_ROUND_POINTS_PREFIX + (it + 1)) },
        marriages20 = int(KEY_MARRIAGES_20),
        marriages40 = int(KEY_MARRIAGES_40),
        calls = int(KEY_CALLS),
        closes = int(KEY_CLOSES),
        closesWon = int(KEY_CLOSES_WON),
        ninesExchanged = int(KEY_NINES),
        bestRoundScore = int(KEY_BEST_ROUND),
    )

    private fun int(key: String): Int = prefs.getInt(key, 0)

    /** apply() diske arka planda yazar. */
    fun save(stats: Stats) {
        val editor = prefs.edit()
            .putInt(KEY_GAMES_WON, stats.gamesWon)
            .putInt(KEY_GAMES_LOST, stats.gamesLost)
            .putInt(KEY_GAMES_ABANDONED, stats.gamesAbandoned)
            .putInt(KEY_CURRENT_STREAK, stats.currentStreak)
            .putInt(KEY_BEST_STREAK, stats.bestStreak)
            .putInt(KEY_SHUTOUT_WINS, stats.shutoutWins)
            .putInt(KEY_ROUNDS_WON, stats.roundsWon)
            .putInt(KEY_ROUNDS_LOST, stats.roundsLost)
            .putInt(KEY_ROUNDS_DRAWN, stats.roundsDrawn)
            .putInt(KEY_MARRIAGES_20, stats.marriages20)
            .putInt(KEY_MARRIAGES_40, stats.marriages40)
            .putInt(KEY_CALLS, stats.calls)
            .putInt(KEY_CLOSES, stats.closes)
            .putInt(KEY_CLOSES_WON, stats.closesWon)
            .putInt(KEY_NINES, stats.ninesExchanged)
            .putInt(KEY_BEST_ROUND, stats.bestRoundScore)
        Difficulty.entries.forEach { putDifficulty(editor, it, stats) }
        stats.roundWinsByPoints.forEachIndexed { index, count ->
            editor.putInt(KEY_ROUND_POINTS_PREFIX + (index + 1), count)
        }
        editor.apply()
    }

    private fun putDifficulty(editor: SharedPreferences.Editor, difficulty: Difficulty, stats: Stats) {
        editor.putInt(KEY_WON_PREFIX + difficulty.name, stats.wonByDifficulty[difficulty.ordinal])
        editor.putInt(KEY_LOST_PREFIX + difficulty.name, stats.lostByDifficulty[difficulty.ordinal])
    }

    private companion object {
        const val PREFS_NAME = "altmisalti_istatistik"
        const val KEY_GAMES_WON = "oyun_kazanilan"
        const val KEY_GAMES_LOST = "oyun_kaybedilen"
        const val KEY_GAMES_ABANDONED = "oyun_yarida"
        const val KEY_CURRENT_STREAK = "seri"
        const val KEY_BEST_STREAK = "en_uzun_seri"
        const val KEY_SHUTOUT_WINS = "sifirda_kazanilan"
        const val KEY_WON_PREFIX = "kazanilan_"
        const val KEY_LOST_PREFIX = "kaybedilen_"
        const val KEY_ROUNDS_WON = "el_kazanilan"
        const val KEY_ROUNDS_LOST = "el_kaybedilen"
        const val KEY_ROUNDS_DRAWN = "el_berabere"
        const val KEY_ROUND_POINTS_PREFIX = "el_puanla_"
        const val KEY_MARRIAGES_20 = "evlilik_20"
        const val KEY_MARRIAGES_40 = "evlilik_40"
        const val KEY_CALLS = "dur_66"
        const val KEY_CLOSES = "kapatma"
        const val KEY_CLOSES_WON = "kapatma_basarili"
        const val KEY_NINES = "dokuz_degisimi"
        const val KEY_BEST_ROUND = "en_yuksek_el"
    }
}
