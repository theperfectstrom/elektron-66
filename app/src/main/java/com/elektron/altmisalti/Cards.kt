package com.elektron.altmisalti

// U+FE0E metin biçimini zorlar; yoksa Android sembolü renkli emoji çizer ve renk ayarı işlemez.
private const val TEXT_STYLE = "︎"

enum class Suit(val symbol: String) {
    SPADES("♠$TEXT_STYLE"),
    HEARTS("♥$TEXT_STYLE"),
    DIAMONDS("♦$TEXT_STYLE"),
    CLUBS("♣$TEXT_STYLE"),
}

const val RANK_NINE = 9
const val RANK_TEN = 10
const val RANK_JACK = 11
const val RANK_QUEEN = 12
const val RANK_KING = 13
const val RANK_ACE = 14

/** 66 destesi: her renkten 9, 10, J, Q, K, A (24 kart). */
private val RANKS = listOf(RANK_NINE, RANK_TEN, RANK_JACK, RANK_QUEEN, RANK_KING, RANK_ACE)

data class Card(val suit: Suit, val rank: Int) {
    val label: String
        get() = when (rank) {
            RANK_JACK -> "J"
            RANK_QUEEN -> "Q"
            RANK_KING -> "K"
            RANK_ACE -> "A"
            else -> rank.toString()
        }

    /** Kartın el sonunda saydığı puan; destenin toplamı 120. */
    val points: Int
        get() = when (rank) {
            RANK_ACE -> 11
            RANK_TEN -> 10
            RANK_KING -> 4
            RANK_QUEEN -> 3
            RANK_JACK -> 2
            else -> 0
        }

    /** Güç sırası: A > 10 > K > Q > J > 9 (10, papazdan büyüktür). */
    val power: Int
        get() = when (rank) {
            RANK_ACE -> 6
            RANK_TEN -> 5
            RANK_KING -> 4
            RANK_QUEEN -> 3
            RANK_JACK -> 2
            else -> 1
        }
}

fun fullDeck(): List<Card> =
    Suit.entries.flatMap { suit -> RANKS.map { rank -> Card(suit, rank) } }

val handOrder: Comparator<Card> =
    compareBy<Card> { it.suit.ordinal }.thenByDescending { it.power }
