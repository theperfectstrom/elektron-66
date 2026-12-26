package com.elektron.altmisalti

// Ekrandaki cümleler. "Sen" için fiil ikinci tekil şahısla çekilir ("aldın"), rakip için üçüncü ("aldı");
// bu yüzden cümleler kişiye göre ayrı ayrı yazılır. Rakibin adı her oyunda değişir (GameState.botName);
// adın arkasına ek gelmeyecek biçimde kurulur ki ünlü uyumu derdi olmasın.

private fun isYou(seat: Int): Boolean = seat == HUMAN_SEAT

fun seatName(state: GameState, seat: Int): String = if (isYou(seat)) "Sen" else state.botName

fun suitName(suit: Suit): String = when (suit) {
    Suit.SPADES -> "Maça"
    Suit.HEARTS -> "Kupa"
    Suit.DIAMONDS -> "Karo"
    Suit.CLUBS -> "Sinek"
}

/** Cümle içinde renk adı küçük harfle yazılır: "kupa evliliği". */
private fun suitNameLower(suit: Suit): String = suitName(suit).lowercase(TURKISH)

private val TURKISH = java.util.Locale.forLanguageTag("tr")

/** Menüdeki "Desteyi kapat" açıklaması; kural setine göre ceza değişir. */
fun closeHint(state: GameState): String {
    val penalty = if (state.rules == RuleSet.CALL) "3" else "en az 2"
    return "Artık kart çekilmez, katı kurallar geçerli. 66'ya ulaşamazsan ${state.botName} $penalty puan alır."
}

/** Oyuncunun elde birikmiş puanı; söylenen evlilik ilk el alınana kadar ayrıca gösterilir. */
fun pointsText(state: GameState, seat: Int): String {
    val pending = if (state.tricksWon[seat] == 0) state.marriagePoints[seat] else 0
    val base = "${state.score(seat)}"
    return if (pending > 0) "$base (+$pending)" else base
}

/**
 * Masada beliren duyuru balonu: kim, ne oldu, kaç puan.
 * [exchange]: koz 9'u değişiminde verilen 9 ve alınan kart; ikisi de balonda görünür.
 */
data class Announcement(
    val seat: Int,
    val title: String,
    val points: Int?,
    val suit: Suit?,
    val exchange: Pair<Card, Card>? = null,
)

fun announcement(state: GameState): Announcement? {
    val note = state.note ?: return null
    val you = isYou(note.seat)
    val name = state.botName
    val title = when (note.kind) {
        NoteKind.MARRIAGE -> if (you) "${note.points} ilan ettin!" else "$name ${note.points} ilan etti!"
        NoteKind.EXCHANGE -> if (you) "Koz 9'unu değiştirdin" else "$name koz 9'unu değiştirdi"
        NoteKind.CLOSED -> if (you) "Desteyi kapattın" else "$name desteyi kapattı"
    }
    val points = if (note.kind == NoteKind.MARRIAGE) note.points else null
    val taken = note.card
    val exchange = if (note.kind == NoteKind.EXCHANGE && taken != null) Card(state.trump, RANK_NINE) to taken else null
    return Announcement(note.seat, title, points, note.suit, exchange)
}

/** Geçersiz karta dokununca kısa uyarı. */
fun illegalMoveText(state: GameState): String {
    val led = state.trick.firstOrNull() ?: return "Şimdi bu kartı atamazsın"
    val hand = state.hands[HUMAN_SEAT]
    return when {
        hand.any { it.suit == led.suit } -> "${suitName(led.suit)} atmalı, büyütebiliyorsan büyütmelisin"
        else -> "${suitName(led.suit)} yok: koz atmalısın"
    }
}

/** Evliliği boşa harcayacak kart için onay sorusu. */
fun marriageWarningText(card: Card, trump: Suit): String {
    val partner = if (card.rank == RANK_KING) "kızı" else "papazı"
    val points = Rules.marriageValue(card.suit, trump)
    return "Elinde ${suitNameLower(card.suit)} ${partner} da var. Bu kartı şimdi atarsan " +
        "$points puanlık evliliğini söyleyemezsin. Evlilik, eşlerden biri ilk kart olarak atılınca söylenir."
}

fun lastTrickTitle(state: GameState): String {
    val winner = (state.lastTrickLeader + Rules.trickWinnerIndex(state.lastTrick, state.trump)) % Rules.PLAYERS
    val points = state.lastTrick.sumOf { it.points }
    return if (isYou(winner)) "Son eli sen aldın (+$points)" else "Son eli ${state.botName} aldı (+$points)"
}

/** El sonu penceresi: başlık, neden, satırlar (etiket : değer). won null ise berabere. */
data class RoundResult(val won: Boolean?, val title: String, val reason: String, val rows: List<Pair<String, String>>)

fun roundResult(state: GameState): RoundResult {
    val gameOver = state.phase == Phase.GAME_OVER
    val winner = state.roundWinner
    val won = if (winner == NO_WINNER) null else isYou(winner)
    val name = state.botName
    val title = when {
        won == null -> "Berabere"
        gameOver && won -> "Oyunu kazandın!"
        gameOver -> "Oyunu $name kazandı"
        won -> "Turu kazandın!"
        else -> "Turu $name kazandı"
    }
    val reason = when (state.roundEnd) {
        RoundEnd.REACHED_66 -> if (won == true) "66'ya ulaştın" else "$name 66'ya ulaştı"
        RoundEnd.CALLED -> if (won == true) "\"Dur – 66!\" dedin" else "$name \"Dur – 66!\" dedi"
        RoundEnd.CLOSE_FAILED ->
            if (isYou(requireNotNull(state.closedBy))) "Desteyi kapattın ama 66'ya ulaşamadın"
            else "$name desteyi kapattı ama 66'ya ulaşamadı"
        RoundEnd.LAST_TRICK -> "Kimse 66'ya ulaşamadı, son eli alan kazandı"
        RoundEnd.HIGHER_SCORE -> if (won == true) "Senin puanın daha yüksek" else "$name daha çok puan topladı"
        RoundEnd.DRAW, null -> "Puanlar eşit, kimse puan almadı"
    }
    val gained = when (won) {
        null -> "Oyun puanı" to "0"
        true -> "Kazandığın" to "+${state.roundPoints} oyun puanı"
        false -> "$name kazandı" to "+${state.roundPoints} oyun puanı"
    }
    val rows = listOf(
        "Kart puanları" to "${state.score(HUMAN_SEAT)} : ${state.score(BOT_SEAT)}",
        gained,
        "Skor" to "${state.scores[HUMAN_SEAT]} : ${state.scores[BOT_SEAT]}",
    )
    return RoundResult(won, title, reason, rows)
}

/** Kurallar penceresi; seçili kural setine göre son maddeler değişir. */
fun rulesText(rules: RuleSet): List<String> {
    val common = listOf(
        "24 kart (9'dan As'a). Kart değerleri: As 11, 10 10, Papaz 4, Kız 3, Vale 2, 9 0.",
        "Herkese 6 kart dağıtılır; destenin altındaki açık kart kozu belirler.",
        "Destede kart varken istediğini oynayabilirsin. Eli alan desteden önce çeker.",
        "Deste bitince veya kapatılınca renge uymalı ve yükseltebiliyorsan yükseltmelisin; o renk yoksa koz atmalısın.",
        "Aynı renkten Papaz + Kız (evlilik) ilk kart olarak atılınca ilan edilir: 20, kozda 40. Puan, ilk elini aldıktan sonra sayılır.",
        "Son eli almak 10 puan değerindedir.",
    )
    val specific = when (rules) {
        RuleSet.AUTO -> listOf(
            "El almışsan ve elinde koz 9'u varsa açıktaki kozla kendiliğinden değiştirilir.",
            "66'ya ilk ulaşan turu kazanır: rakip hiç el almadıysa 3, 33'ün altındaysa 2, aksi halde 1 oyun puanı.",
            "Desteyi kapatıp 66'ya ulaşamayan, rakibine en az 2 puan verir.",
            "Kimse 66'ya ulaşamazsa son eli alan 1 oyun puanı alır.",
        )
        RuleSet.CALL -> listOf(
            "Sıra sendeyken koz 9'unu açık kozla değiştirebilirsin (en az bir el aldıktan sonra).",
            "66'ya ulaşınca \"Dur – 66!\" düğmesine dokun. Rakip hiç el almadıysa 3, 33'ün altındaysa 2, aksi halde 1 oyun puanı.",
            "Desteyi kapatıp 66 diyemeyen, rakibine 3 puan verir.",
            "Sonuna kadar kimse 66 demezse puanı çok olan 1 oyun puanı alır; puanlar eşitse berabere.",
        )
    }
    return common + specific
}
