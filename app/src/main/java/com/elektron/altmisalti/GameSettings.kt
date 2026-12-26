package com.elektron.altmisalti

enum class Difficulty(val label: String, val hint: String) {
    EASY("Kolay", "Rakip sık sık hata yapar, desteyi hiç kapatmaz"),
    NORMAL("Orta", "Rakip dikkatli oynar"),
    HARD("Zor", "Rakip çıkan kartları aklında tutar, desteyi doğru anda kapatır"),
    VERY_HARD("Çok zor", "Zor rakip gibi oynar; deste bitince kalan eli sonuna kadar hesaplar"),
}

enum class BotSpeed(val label: String, val moveDelayMs: Long, val trickPauseMs: Long) {
    SLOW("Yavaş", moveDelayMs = 1700L, trickPauseMs = 2600L),
    NORMAL("Normal", moveDelayMs = 1100L, trickPauseMs = 1800L),
    FAST("Hızlı", moveDelayMs = 500L, trickPauseMs = 900L),
    // Toplama beklemesi Hızlı ile aynı: daha kısası yerdeki kartları görmeden götürüyordu.
    VERY_FAST("Çok hızlı", moveDelayMs = 250L, trickPauseMs = 900L),
}

/** Kaç oyun puanına oynanacağı; 66'da yaygın olan 7'dir. */
enum class GameLength(val label: String, val target: Int) {
    SHORT("3 puan", 3),
    MEDIUM("7 puan", 7),
    LONG("11 puan", 11),
}

/**
 * Eldeki kartların boyu. Sıralı düzende sıradaki kart sayısını (normalde tek sıra, orta ve büyükte iki sıra),
 * yelpazede kart genişliğinin ekran genişliğine oranını belirler. En küçük yazı boyu (sp) de büyür.
 */
enum class CardSize(val label: String, val cardsPerRow: Int, val fanWidthRatio: Float, val minTextSp: Int) {
    NORMAL("Normal", cardsPerRow = 6, fanWidthRatio = 0.27f, minTextSp = 28),
    MEDIUM("Orta", cardsPerRow = 5, fanWidthRatio = 0.30f, minTextSp = 32),
    LARGE("Büyük", cardsPerRow = 4, fanWidthRatio = 0.34f, minTextSp = 36),
}

/** Yelpaze: kartlar üst üste, gerçek eldeki gibi. Sıralı: her kart tam görünür, aralarında boşluk. */
enum class HandLayout(val label: String) {
    FAN("Yelpaze"),
    ROWS("Sıralı"),
}

/** Yerdeki kartların boyu: masada sığabilecek en büyük boyun bu oranı (ekrana göre ölçeklenir). */
enum class TableCardSize(val label: String, val scale: Float) {
    NORMAL("Normal", 0.7f),
    LARGE("Büyük", 0.85f),
    EXTRA_LARGE("Çok büyük", 1f),
    HUGE("En büyük", 1.2f),
}

/** Kartlardaki harf, rakam ve simgenin büyütme oranı; kartın dışına taşmayacak kadar sınırlanır. */
enum class CardTextSize(val label: String, val scale: Float) {
    NORMAL("Normal", 1f),
    LARGE("Büyük", 1.2f),
    EXTRA_LARGE("Çok büyük", 1.4f),
}

/** Masa zemini; hepsi koyu: beyaz kartlar ve sarı yazılar her renkte belirgin kalsın. */
enum class TableTheme(val label: String, val argb: Long) {
    GREEN("Yeşil", 0xFF0B5D3B),
    NAVY("Lacivert", 0xFF15294D),
    BURGUNDY("Bordo", 0xFF5C1622),
    WOOD("Ahşap", 0xFF5A3819),
}

/** Kapalı kartların (rakibin eli, deste) sırtı: David Bellot setinin renkleri (bkz. araclar/kart_gorselleri.py). */
enum class CardBack(val label: String, val resourceSuffix: String) {
    BLUE("Mavi", "blue"),
    RED("Kırmızı", "red"),
    GREEN("Yeşil", "green"),
    BLACK("Siyah", "black"),
    NAVY("Lacivert", "navy"),
    MAROON("Bordo", "maroon"),
    PURPLE("Mor", "purple"),
    TEAL("Petrol", "teal"),
    BRIGHT_BLUE("Açık mavi", "0062ff"),
    AQUA("Turkuaz", "aqua"),
    FUCHSIA("Pembe", "fuchsia"),
    GRAY("Gri", "gray"),
    LIME("Fıstık", "lime"),
    OLIVE("Zeytin", "olive"),
    SILVER("Gümüş", "silver"),
    YELLOW("Sarı", "yellow"),
}

/**
 * Büyük: sol üstte kocaman değer ve simge, ortada büyük simge; uzaktan en kolay okunan, varsayılan.
 * Diğerleri açık lisanslı gerçek iskambil çizimleri: Dört renk (heratexx, CC0), Klasik (Byron Knoll,
 * kamu malı), Fransız (David Bellot, LGPL).
 */
enum class CardFaceStyle(val label: String, val resourceSet: String?) {
    BIG("Büyük", null),
    FOUR_COLOR("Dört renk", "hera"),
    ENGLISH("Klasik", "byron"),
    FRENCH("Fransız", "bellot"),
}

/** Kartın köşesindeki değerin boyu (kart genişliğine oranı). */
enum class CornerSize(val label: String, val ratio: Float) {
    NORMAL("Normal", 0.17f),
    LARGE("Büyük", 0.22f),
    HUGE("Çok büyük", 0.27f),
}

/** Masadaki duyuru balonlarının (evlilik, kapatma…) ekranda kalma süresi, saniye. */
const val MIN_MESSAGE_SECONDS = 1
const val MAX_MESSAGE_SECONDS = 8
const val DEFAULT_MESSAGE_SECONDS = 4

data class GameSettings(
    // Varsayılanlar, kullanıcının ana telefonda seçtiği ayarlardır (19.12.2026).
    val difficulty: Difficulty = Difficulty.VERY_HARD,
    val speed: BotSpeed = BotSpeed.FAST,
    val length: GameLength = GameLength.MEDIUM,
    val cardSize: CardSize = CardSize.MEDIUM,
    val handLayout: HandLayout = HandLayout.FAN,
    val tableCardSize: TableCardSize = TableCardSize.LARGE,
    val cardTextSize: CardTextSize = CardTextSize.LARGE,
    val tableTheme: TableTheme = TableTheme.WOOD,
    val cardBack: CardBack = CardBack.BLUE,
    val cardFace: CardFaceStyle = CardFaceStyle.ENGLISH,
    val rules: RuleSet = RuleSet.AUTO,
    val messageSeconds: Int = DEFAULT_MESSAGE_SECONDS,
    /** Kapalıysa skor yalnızca menüde görünür; masada kartlara yer kalır. */
    val showScoreOnTable: Boolean = true,
    /** Resimli setlerde köşedeki değerin boyu; büyüdükçe ortadaki simgeler küçülür. */
    val cornerSize: CornerSize = CornerSize.LARGE,
    /** Rakibin bu eldeki puanı masada görünür; kapalıysa yalnız kendi puanın görünür (sayarak oynamak isteyene). */
    val showOpponentPoints: Boolean = true,
    /** Papaz ya da kız evliliği boşa harcayacak şekilde atılırken onay sorulur. */
    val marriageWarning: Boolean = true,
    /** Kart atma, el toplama ve kart çekme hareketleri; kapalıysa kartlar anında yer değiştirir. */
    val animationsOn: Boolean = true,
    /** Kapalıysa klasik iki renk (karo kırmızı, sinek siyah). */
    val fourColorDeck: Boolean = false,
    val soundOn: Boolean = true,
    /** Sıra oyuncuya gelince kısa titreşim. */
    val vibrationOn: Boolean = true,
)

/** Saklanan değerlerden ayar üretir; bilinmeyen ya da eksik değer varsayılana döner. */
fun parseSettings(
    difficultyName: String?,
    speedName: String?,
    lengthName: String?,
    cardSizeName: String?,
    fourColorDeck: Boolean?,
    soundOn: Boolean? = null,
    vibrationOn: Boolean? = null,
    tableCardSizeName: String? = null,
    cardTextSizeName: String? = null,
    tableThemeName: String? = null,
    cardBackName: String? = null,
    cardFaceName: String? = null,
    marriageWarning: Boolean? = null,
    handLayoutName: String? = null,
    animationsOn: Boolean? = null,
    rulesName: String? = null,
    messageSeconds: Int? = null,
    showScoreOnTable: Boolean? = null,
    cornerSizeName: String? = null,
    showOpponentPoints: Boolean? = null,
): GameSettings {
    val defaults = GameSettings()
    return GameSettings(
        difficulty = enumOrDefault(difficultyName, defaults.difficulty),
        speed = enumOrDefault(speedName, defaults.speed),
        length = enumOrDefault(lengthName, defaults.length),
        cardSize = enumOrDefault(cardSizeName, defaults.cardSize),
        handLayout = enumOrDefault(handLayoutName, defaults.handLayout),
        tableCardSize = enumOrDefault(tableCardSizeName, defaults.tableCardSize),
        cardTextSize = enumOrDefault(cardTextSizeName, defaults.cardTextSize),
        tableTheme = enumOrDefault(tableThemeName, defaults.tableTheme),
        cardBack = enumOrDefault(cardBackName, defaults.cardBack),
        cardFace = enumOrDefault(cardFaceName, defaults.cardFace),
        marriageWarning = marriageWarning ?: defaults.marriageWarning,
        animationsOn = animationsOn ?: defaults.animationsOn,
        rules = enumOrDefault(rulesName, defaults.rules),
        messageSeconds = messageSeconds
            ?.takeIf { it in MIN_MESSAGE_SECONDS..MAX_MESSAGE_SECONDS }
            ?: defaults.messageSeconds,
        showScoreOnTable = showScoreOnTable ?: defaults.showScoreOnTable,
        cornerSize = enumOrDefault(cornerSizeName, defaults.cornerSize),
        showOpponentPoints = showOpponentPoints ?: defaults.showOpponentPoints,
        fourColorDeck = fourColorDeck ?: defaults.fourColorDeck,
        soundOn = soundOn ?: defaults.soundOn,
        vibrationOn = vibrationOn ?: defaults.vibrationOn,
    )
}

private inline fun <reified T : Enum<T>> enumOrDefault(name: String?, default: T): T =
    enumValues<T>().firstOrNull { it.name == name } ?: default
