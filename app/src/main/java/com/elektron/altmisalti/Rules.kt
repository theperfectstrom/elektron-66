package com.elektron.altmisalti

/**
 * AUTO: 66'ya ulaşan eli anında kazanır, koz 9'u kendiliğinden değişir, kimse 66 yapamazsa son eli alan kazanır.
 * CALL: 66'ya ulaşan "Dur – 66!" demelidir; koz 9'unu oyuncu kendisi değiştirir; kimse demezse
 * puanı yüksek olan kazanır (eşitse berabere); desteyi kapatıp tutturamayan rakibe 3 puan verir.
 */
enum class RuleSet(val label: String, val hint: String) {
    AUTO("Otomatik 66", "66'ya ulaşınca el kendiliğinden biter; koz 9'u kendiliğinden değişir"),
    CALL("Dur – 66!", "66'ya ulaşınca \"Dur – 66!\" düğmesine basarsın; koz 9'unu sen değiştirirsin"),
}

/** Türk usulü Altmışaltı kuralları (iki kişilik). */
object Rules {
    const val PLAYERS = 2
    const val HAND_SIZE = 6
    const val WIN_POINTS = 66
    /** Kaybeden bu puanın altında kalırsa ("kör") kazanan 2 alır. */
    const val HALF_POINTS = 33
    const val MARRIAGE_POINTS = 20
    const val TRUMP_MARRIAGE_POINTS = 40
    const val LAST_TRICK_BONUS = 10
    /** Destede bu kadar ya da daha az kart kalınca kapatma ve koz 9 değişimi yapılamaz. */
    const val MIN_STOCK_FOR_ACTION = 2
    const val ONE_GAME_POINT = 1
    const val TWO_GAME_POINTS = 2
    const val THREE_GAME_POINTS = 3

    fun other(seat: Int): Int = (seat + 1) % PLAYERS

    /**
     * Deste açıkken her kart atılabilir. Deste bitince ya da kapatılınca:
     * renge uymak ve mümkünse büyütmek zorunlu; renk yoksa koz zorunlu.
     */
    fun legalMoves(hand: List<Card>, trick: List<Card>, trump: Suit, strict: Boolean): List<Card> {
        if (trick.isEmpty() || !strict) return hand
        val led = trick.first()
        val sameSuit = hand.filter { it.suit == led.suit }
        if (sameSuit.isNotEmpty()) {
            val higher = sameSuit.filter { it.power > led.power }
            return higher.ifEmpty { sameSuit }
        }
        val trumps = hand.filter { it.suit == trump }
        return trumps.ifEmpty { hand }
    }

    /** İkinci kart birinciyi alıyorsa true. */
    fun beats(follow: Card, lead: Card, trump: Suit): Boolean = when {
        follow.suit == lead.suit -> follow.power > lead.power
        else -> follow.suit == trump
    }

    /** 0 = ilk atan, 1 = ikinci atan aldı. */
    fun trickWinnerIndex(trick: List<Card>, trump: Suit): Int {
        require(trick.size == PLAYERS) { "El tamamlanmadı" }
        return if (beats(trick[1], trick[0], trump)) 1 else 0
    }

    /** 66'ya ulaşan kazananın oyun puanı: rakip hiç el almadıysa 3, 33'ün altındaysa 2, yoksa 1. */
    fun gamePoints(loserScore: Int, loserTricks: Int): Int = when {
        loserTricks == 0 -> THREE_GAME_POINTS
        loserScore < HALF_POINTS -> TWO_GAME_POINTS
        else -> ONE_GAME_POINT
    }

    /** Desteyi kapatan 66'yı tutturamazsa rakibe verilen puan. */
    fun closePenalty(opponentHadTrickAtClose: Boolean, rules: RuleSet = RuleSet.AUTO): Int = when {
        rules == RuleSet.CALL -> THREE_GAME_POINTS
        opponentHadTrickAtClose -> TWO_GAME_POINTS
        else -> THREE_GAME_POINTS
    }

    fun marriageValue(suit: Suit, trump: Suit): Int =
        if (suit == trump) TRUMP_MARRIAGE_POINTS else MARRIAGE_POINTS

    /**
     * İkinci kart olarak atılan papaz ya da kızın eşi eldeyse evlilik boşa gider:
     * evlilik ancak ilk kart olarak atılınca söylenir.
     */
    fun breaksMarriage(card: Card, hand: List<Card>, trick: List<Card>): Boolean =
        trick.isNotEmpty() && isMarriageLead(card, hand)

    /** Papaz ya da kız atılırken eşi eldeyse evliliktir. */
    fun isMarriageLead(card: Card, hand: List<Card>): Boolean {
        val partnerRank = when (card.rank) {
            RANK_KING -> RANK_QUEEN
            RANK_QUEEN -> RANK_KING
            else -> return false
        }
        return Card(card.suit, partnerRank) in hand
    }
}
