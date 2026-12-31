package com.elektron.altmisalti

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.AnimationSpec
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.IconButton
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay

// Yaşlı oyuncular için: yüksek karşıtlık, iri yazı. Düzen gerçek masaya benzer: rakip üstte,
// deste solda, alınan eller sağda, el altta; olaylar kısa süreli balonlarla duyurulur.
private val SpadeBlack = Color(0xFF111111)
private val PanelColor = Color(0xCC0B2410)
private val BalloonColor = Color(0xF0102A14)
private val Gold = Color(0xFFFFC107)
private val Scrim = Color(0x99000000)
private val ButtonColor = Color(0xFFFFD600)
private val ButtonText = Color(0xFF111111)
private val SoftGreen = Color(0xFF3E6B43)
private val HintColor = Color(0xFFE0E0E0)
private val AvatarBot = Color(0xFF6A1B9A)
private val AvatarYou = Color(0xFF1565C0)

private const val CARD_ASPECT = CARD_HEIGHT_PER_WIDTH
private val CARD_GAP = 4.dp
private val BUTTON_MIN_HEIGHT = 56.dp
private val TEXT_HUGE = 44.sp
private val TEXT_LARGE = 22.sp
private val TEXT_NORMAL = 18.sp
private val TEXT_SMALL = 16.sp
private val MENU_ICON_SIZE = 56.dp
private val TOP_BAR_GAP = 8.dp
private val MENU_BOTTOM_SPACE = 56.dp
private val TRUMP_LABEL_TEXT = 26.sp
private val TRUMP_SYMBOL_TEXT = 46.sp
private val MENU_ICON_TEXT = 34.sp
private val DIALOG_CARD_WIDTH = 90.dp
// Duyuru kartları: iki kart ve "+40" dar ekranda yan yana sığsın; balon üstte durduğu için
// masadaki kartlara inmeyecek kadar alçak kalsın.
private const val ANNOUNCE_CARD_WIDTH_RATIO = 0.22f
private const val ANNOUNCE_CARD_HEIGHT_RATIO = 0.18f
private val ANNOUNCE_TITLE_TEXT = 30.sp
private const val MARRIAGE_CARD_SHRINK = 0.8f
private val AVATAR_SIZE = 56.dp
private val BALLOON_BORDER = 2.dp
private const val FELT_LIGHT = 0.12f
private const val FELT_DARK = 0.25f

// Rakip yelpazesi: kart genişliği ekranın bu oranı, kartlar arası kayma kart genişliğinin bu oranı.
private const val OPPONENT_CARD_RATIO = 0.2f
private const val OPPONENT_MAX_CARD_HEIGHT_RATIO = 0.16f
private const val OPPONENT_STEP_RATIO = 0.45f
private const val OPPONENT_FAN_DEGREES = 4f
private val OPPONENT_FAN_DROP = 2.dp

// Masa ortası: birim kart genişliği alanın bu oranlarıyla sınırlı.
private const val TABLE_CARD_WIDTH_RATIO = 0.28f
private const val TABLE_CARD_HEIGHT_RATIO = 0.36f
private const val STOCK_SCALE = 0.85f
private const val TRUMP_PEEK = 0.55f
private const val PILE_SCALE = 0.55f
private const val TRICK_SPREAD = 0.32f
private const val TRICK_DROP = 0.12f
private const val TRICK_TILT = 6f
private val PILE_LAYER_OFFSET = 3.dp
private const val MAX_PILE_LAYERS = 4
private val PILE_LABEL_HEIGHT = 44.dp
private const val TRICK_LABEL_MS = 1200L
private const val ILLEGAL_HINT_MAX_SECONDS = 3

// Yelpaze el: kart başına eğim, ortadan uzaklaştıkça aşağı inme ve kartlar arası en fazla kayma.
private const val FAN_DEGREES = 3f
private val FAN_DROP = 3.dp
private val FAN_DROP_ROOM = 24.dp
private val FAN_SIDE_MARGIN = 8.dp
private const val FAN_MAX_STEP_RATIO = 0.75f
private const val MILLIS_PER_SECOND = 1000L

/** Oyun ekranındaki kullanıcı eylemleri; ViewModel'e bağlanır. */
data class GameActions(
    val onPlay: (Card) -> Unit,
    val onClose: () -> Unit,
    val onCall: () -> Unit,
    val onExchange: () -> Unit,
    val onNextRound: () -> Unit,
    val onNewGame: () -> Unit,
    val onHome: () -> Unit,
    val onOpenSettings: () -> Unit,
    val onConfirmCard: () -> Unit,
    val onCancelCard: () -> Unit,
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GameScreen(
    state: GameState,
    settings: GameSettings,
    pendingCard: Card?,
    illegalHint: IllegalHint?,
    actions: GameActions,
) {
    var showMenu by remember { mutableStateOf(false) }
    var showLastTrick by remember { mutableStateOf(false) }
    var showRules by remember { mutableStateOf(false) }
    val look = CardLook(settings.fourColorDeck, settings.cardFace, settings.cardBack, settings.cornerSize)
    val motion = CardMotion(settings.animationsOn, settings.speed.trickPauseMs)
    Box(modifier = Modifier.fillMaxSize().background(feltBrush(Color(settings.tableTheme.argb)))) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(6.dp),
        ) {
            TopBar(state, look.fourColor, settings.showScoreOnTable, onMenu = { showMenu = true })
            OpponentFan(state, look)
            Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                TableMiddle(state, settings, look, motion)
            }
            BottomBar(state, actions)
            Hand(state, settings, look, motion, actions.onPlay)
        }
        AnnouncementBalloon(state, look, settings.messageSeconds)
        IllegalHintBalloon(illegalHint, settings.messageSeconds)
        RoundResultPopup(state, actions)
    }
    if (showMenu) {
        // Yarı açık durmasın: yarıdayken son satırlar gezinme çubuğunun altında kalıyordu.
        ModalBottomSheet(
            onDismissRequest = { showMenu = false },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        ) {
            GameMenu(
                state = state,
                showScore = !settings.showScoreOnTable,
                onDismiss = { showMenu = false },
                onShowLastTrick = { showLastTrick = true },
                onShowRules = { showRules = true },
                actions = actions,
            )
        }
    }
    if (pendingCard != null) {
        MarriageWarningDialog(pendingCard, state.trump, actions.onConfirmCard, actions.onCancelCard)
    }
    if (showLastTrick && state.lastTrick.isNotEmpty()) {
        LastTrickDialog(state, look, onDismiss = { showLastTrick = false })
    }
    if (showRules) {
        RulesDialog(state.rules, onDismiss = { showRules = false })
    }
}

/** Keçe görünümü: ortası biraz aydınlık, kenarlar koyu (masa lambası altındaki gibi). */
private fun feltBrush(base: Color): Brush =
    Brush.radialGradient(listOf(lerp(base, Color.White, FELT_LIGHT), base, lerp(base, Color.Black, FELT_DARK)))

@Composable
/** Solda menü, sağda skor ve koz: skor masada destenin üstünü kapatmasın diye burada. */
private fun TopBar(state: GameState, fourColor: Boolean, showScore: Boolean, onMenu: () -> Unit) {
    Row(
        // Alttaki rakip kartlarıyla arada boşluk kalsın: kutular kartlara değmesin.
        modifier = Modifier.fillMaxWidth().padding(bottom = TOP_BAR_GAP),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        IconButton(
            onClick = onMenu,
            modifier = Modifier.size(MENU_ICON_SIZE).semantics { contentDescription = "Menü" },
        ) {
            Text("☰", color = Color.White, fontSize = MENU_ICON_TEXT)
        }
        if (showScore) {
            ScoreBox(state, Modifier.weight(1f))
        } else {
            Spacer(modifier = Modifier.weight(1f))
        }
        TrumpBadge(state.trump, fourColor)
    }
}

@Composable
private fun TrumpBadge(trump: Suit, fourColor: Boolean) {
    // Koz oyunun en önemli bilgisi: uzaktan da seçilsin diye iri simge ve altın çerçeve.
    Row(
        modifier = Modifier
            .background(CardWhite, RoundedCornerShape(16.dp))
            .border(3.dp, Gold, RoundedCornerShape(16.dp))
            .padding(horizontal = 14.dp, vertical = 2.dp)
            .semantics { contentDescription = "Koz ${suitName(trump)}" },
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Text("KOZ", color = SpadeBlack, fontSize = TRUMP_LABEL_TEXT, fontWeight = FontWeight.Black)
        Text(trump.symbol, color = suitColor(trump, fourColor), fontSize = TRUMP_SYMBOL_TEXT, lineHeight = TRUMP_SYMBOL_TEXT)
    }
}

/** Rakibin kapalı kartları üstte geniş bir yelpaze; altında sırası gelince yanan ok. */
@Composable
private fun OpponentFan(state: GameState, look: CardLook) {
    val count = state.hands[BOT_SEAT].size
    val botTurn = state.phase == Phase.PLAYING && state.turn == BOT_SEAT
    BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
        val byHeight = maxWidth * (OPPONENT_MAX_CARD_HEIGHT_RATIO * 2) / CARD_ASPECT
        val cardWidth = minOf(maxWidth * OPPONENT_CARD_RATIO, byHeight)
        val cardHeight = cardWidth * CARD_ASPECT
        val step = cardWidth * OPPONENT_STEP_RATIO
        val fanWidth = cardWidth + step * (Rules.HAND_SIZE - 1)
        Column(modifier = Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
            Box(modifier = Modifier.width(fanWidth).height(cardHeight + OPPONENT_FAN_DROP * 2)) {
                val middle = (count - 1) / 2f
                val start = (Rules.HAND_SIZE - count) / 2f
                repeat(count) { index ->
                    val fromMiddle = index - middle
                    CardBackView(
                        back = look.back,
                        modifier = Modifier
                            .offset(x = step * (start + index), y = OPPONENT_FAN_DROP * (fromMiddle * fromMiddle) / 4)
                            .size(cardWidth, cardHeight)
                            .rotate(-fromMiddle * OPPONENT_FAN_DEGREES),
                    )
                }
            }
            TurnArrow(up = true, visible = botTurn, name = state.botName)
        }
    }
}

/** Sıra göstergesi: sarı çift ok. Yer hep ayrılır ki görünüp kaybolunca masa kaymasın. */
@Composable
private fun TurnArrow(up: Boolean, visible: Boolean, name: String? = null) {
    Text(
        text = if (up) "︽" else "︾",
        color = Highlight,
        fontSize = TEXT_LARGE,
        fontWeight = FontWeight.Bold,
        modifier = Modifier
            .alpha(if (visible) 1f else 0f)
            .semantics { contentDescription = if (name != null) "Sıra $name'de" else "Sıra sende" },
    )
}

/** Masanın ortası: deste solda, atılan kartlar ortada, alınan eller sağda. */
@Composable
private fun TableMiddle(state: GameState, settings: GameSettings, look: CardLook, motion: CardMotion) {
    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val unit = minOf(maxWidth * TABLE_CARD_WIDTH_RATIO, maxHeight * TABLE_CARD_HEIGHT_RATIO) *
            settings.tableCardSize.scale
        val textScale = settings.cardTextSize.scale
        if (settings.showOpponentPoints) {
            PointsPill(state.botName, pointsText(state, BOT_SEAT), Modifier.align(Alignment.TopStart))
        }
        StockView(state, look, unit * STOCK_SCALE, textScale, Modifier.align(Alignment.CenterStart))
        TrickArea(state, look, motion, unit, textScale, Modifier.align(Alignment.Center))
        // Rakibin aldıkları onun tarafında (üst), seninkiler senin tarafında (alt).
        val pileWidth = unit * PILE_SCALE
        TrickPile(state, BOT_SEAT, look.back, pileWidth, Modifier.align(Alignment.TopEnd))
        TrickPile(state, HUMAN_SEAT, look.back, pileWidth, Modifier.align(Alignment.BottomEnd))
    }
}

@Composable
private fun ScoreBox(state: GameState, modifier: Modifier) {
    Column(
        modifier = modifier
            .background(PanelColor, RoundedCornerShape(14.dp))
            .border(1.dp, SoftGreen, RoundedCornerShape(14.dp))
            .padding(horizontal = 12.dp, vertical = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        // Yan yana tek satır: kutu geniş ama alçak kalsın, alttaki rakip kartlarına değmesin.
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            ScoreEntry("Sen", state.scores[HUMAN_SEAT], highlight = false)
            ScoreEntry(state.botName, state.scores[BOT_SEAT], highlight = state.turn == BOT_SEAT)
        }
        Text("Hedef ${state.target}", color = HintColor, fontSize = TEXT_SMALL)
    }
}

@Composable
private fun ScoreEntry(name: String, score: Int, highlight: Boolean) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(name, color = if (highlight) Highlight else HintColor, fontSize = TEXT_SMALL, fontWeight = FontWeight.Bold)
        Text("$score", color = Color.White, fontSize = TEXT_LARGE, fontWeight = FontWeight.Bold)
    }
}

/** Deste ve altından yan yatmış görünen açık koz; altında kalan kart sayısı. */
@Composable
private fun StockView(state: GameState, look: CardLook, width: Dp, textScale: Float, modifier: Modifier) {
    val height = width * CARD_ASPECT
    val faceUp = state.faceUpTrump
    val caption = when {
        state.closedBy != null -> "Kapalı"
        state.stock.isEmpty() -> ""
        else -> "${state.stock.size}"
    }
    Column(modifier = modifier) {
        Box(modifier = Modifier.size(width * TRUMP_PEEK + height, height)) {
            if (faceUp != null) {
                CardFace(
                    card = faceUp,
                    textScale = textScale,
                    look = look,
                    modifier = Modifier
                        .offset(x = width * TRUMP_PEEK + (height - width) / 2)
                        .size(width, height)
                        .rotate(90f),
                )
            }
            if (state.stock.isNotEmpty()) {
                CardBackView(look.back, Modifier.size(width, height))
            }
        }
        // Sayı destenin tam altında: yerdeki kartlar kozun üstüne gelince bile görünsün.
        Text(caption, color = HintColor, fontSize = TEXT_NORMAL, textAlign = TextAlign.Center, modifier = Modifier.width(width))
    }
}

/** Yerdeki iki kart üst üste hafif kaydırılmış; ilk atılan altta. */
@Composable
private fun TrickArea(
    state: GameState,
    look: CardLook,
    motion: CardMotion,
    width: Dp,
    textScale: Float,
    modifier: Modifier,
) {
    val collecting = state.phase == Phase.TRICK_DONE
    val winner = if (collecting) trickWinnerSeat(state) else HUMAN_SEAT
    Box(modifier = modifier.size(width * (1 + TRICK_SPREAD * 2), width * CARD_ASPECT * (1 + TRICK_DROP * 2))) {
        state.trick.forEachIndexed { index, card ->
            val seat = (state.trickLeader + index) % Rules.PLAYERS
            val side = if (index == 0) -1 else 1
            key(card) {
                CardFace(
                    card = card,
                    textScale = textScale,
                    look = look,
                    modifier = Modifier
                        .align(Alignment.Center)
                        .offset(x = width * TRICK_SPREAD * side, y = width * CARD_ASPECT * TRICK_DROP * side)
                        .playedCardMotion(motion, fromBelow = seat == HUMAN_SEAT)
                        .collectedCardMotion(motion, collecting, towardBelow = winner == HUMAN_SEAT)
                        .size(width, width * CARD_ASPECT)
                        .rotate(TRICK_TILT * side),
                )
            }
        }
    }
}

/**
 * Oyuncunun aldığı eller: dik duran küçük kapalı deste (her el bir katman, en çok [MAX_PILE_LAYERS]).
 * El alınınca altında "+puan" belirip kaybolur; yazıya ayrı yer ayrılır, kartın üstüne binmez.
 */
@Composable
private fun TrickPile(state: GameState, seat: Int, back: CardBack, width: Dp, modifier: Modifier) {
    val layers = minOf(state.tricksWon[seat], MAX_PILE_LAYERS)
    val stackSpread = PILE_LAYER_OFFSET * (MAX_PILE_LAYERS - 1)
    Column(modifier = modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        Box(modifier = Modifier.size(width + stackSpread, width * CARD_ASPECT + stackSpread)) {
            repeat(layers) { layer ->
                CardBackView(
                    back = back,
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .offset(x = PILE_LAYER_OFFSET * layer, y = -PILE_LAYER_OFFSET * layer)
                        .size(width, width * CARD_ASPECT),
                )
            }
        }
        Box(modifier = Modifier.height(PILE_LABEL_HEIGHT), contentAlignment = Alignment.Center) {
            TrickPointsLabel(state, seat, Modifier)
        }
    }
}

@Composable
private fun TrickPointsLabel(state: GameState, seat: Int, modifier: Modifier) {
    if (state.lastTrick.isEmpty()) return
    val lastWinner = (state.lastTrickLeader + Rules.trickWinnerIndex(state.lastTrick, state.trump)) % Rules.PLAYERS
    if (lastWinner != seat) return
    var visible by remember(state.played.size) { mutableStateOf(true) }
    LaunchedEffect(state.played.size) {
        delay(TRICK_LABEL_MS)
        visible = false
    }
    AnimatedVisibility(visible = visible, enter = fadeIn(), exit = fadeOut(), modifier = modifier) {
        Text(
            text = "+${state.lastTrick.sumOf { it.points }}",
            color = Gold,
            fontSize = TEXT_HUGE * 0.7f,
            fontWeight = FontWeight.Bold,
            modifier = Modifier
                .background(PanelColor, RoundedCornerShape(12.dp))
                .padding(horizontal = 8.dp),
        )
    }
}

/** El kartlarının üstü: solda puanın, ortada sıra oku, sağda "Dur – 66!" ve "9'u değiştir". */
@Composable
private fun BottomBar(state: GameState, actions: GameActions) {
    val humanTurn = state.phase == Phase.PLAYING && state.turn == HUMAN_SEAT
    Row(
        modifier = Modifier.fillMaxWidth().heightIn(min = BUTTON_MIN_HEIGHT),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        PointsPill("Puan", pointsText(state, HUMAN_SEAT), Modifier)
        Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.Center) {
            TurnArrow(up = false, visible = humanTurn)
        }
        if (state.rules == RuleSet.CALL && Engine.canExchangeNow(state, HUMAN_SEAT)) {
            OutlinedButton(onClick = actions.onExchange, border = BorderStroke(1.dp, Color.White)) {
                Text("9'u değiştir", color = Color.White, fontSize = TEXT_NORMAL)
            }
        }
        if (state.canCall(HUMAN_SEAT)) {
            BigButton(onClick = actions.onCall) {
                Text("Dur – 66!", fontSize = TEXT_LARGE, fontWeight = FontWeight.Bold)
            }
        }
    }
}

/** Eldeki puan kutucuğu: altta senin, masanın sol üstünde (ayara bağlı) rakibin. */
@Composable
private fun PointsPill(label: String, points: String, modifier: Modifier) {
    Row(
        modifier = modifier
            .background(PanelColor, RoundedCornerShape(50))
            .padding(horizontal = 14.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text("$label ", color = HintColor, fontSize = TEXT_NORMAL)
        Text(points, color = Color.White, fontSize = TEXT_LARGE, fontWeight = FontWeight.Bold)
    }
}

@Composable
private fun BigButton(onClick: () -> Unit, content: @Composable () -> Unit) {
    Button(
        onClick = onClick,
        colors = ButtonDefaults.buttonColors(containerColor = ButtonColor, contentColor = ButtonText),
        modifier = Modifier.heightIn(min = BUTTON_MIN_HEIGHT).widthIn(min = 64.dp),
    ) {
        content()
    }
}

@Composable
private fun Hand(
    state: GameState,
    settings: GameSettings,
    look: CardLook,
    motion: CardMotion,
    onPlay: (Card) -> Unit,
) {
    val hand = state.hands[HUMAN_SEAT]
    val humanTurn = state.phase == Phase.PLAYING && state.turn == HUMAN_SEAT
    val legal = if (humanTurn) state.legalMoves() else emptyList()
    when (settings.handLayout) {
        HandLayout.FAN -> FanHand(hand, legal, humanTurn, settings, look, motion, onPlay)
        HandLayout.ROWS -> RowHand(hand, legal, humanTurn, settings, look, motion, onPlay)
    }
}

/**
 * Gerçek eldeki gibi yelpaze: kartlar üst üste biner, kenarlara doğru eğilip aşağı iner.
 * Sırası gelince her karta dokunulabilir: oynanamayan kart uyarı sesi ve açıklama verir.
 */
@Composable
private fun FanHand(
    hand: List<Card>,
    legal: List<Card>,
    humanTurn: Boolean,
    settings: GameSettings,
    look: CardLook,
    motion: CardMotion,
    onPlay: (Card) -> Unit,
) {
    BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
        val cardWidth = maxWidth * settings.cardSize.fanWidthRatio
        val cardHeight = cardWidth * CARD_ASPECT
        val count = hand.size
        val step = if (count > 1) {
            minOf((maxWidth - cardWidth - FAN_SIDE_MARGIN * 2) / (count - 1), cardWidth * FAN_MAX_STEP_RATIO)
        } else {
            cardWidth
        }
        val start = (maxWidth - cardWidth - step * (count - 1)) / 2
        val middle = (count - 1) / 2f
        Box(modifier = Modifier.fillMaxWidth().height(cardHeight + FAN_DROP_ROOM)) {
            hand.forEachIndexed { index, card ->
                key(card) {
                    val fromMiddle = index - middle
                    val playable = card in legal
                    // Kart atılınca kalanlar yeni yerlerine kayar; animasyon kapalıysa anında geçer.
                    val shiftSpec: AnimationSpec<Dp> = if (motion.enabled) tween(HAND_SHIFT_MS) else snap()
                    val x by animateDpAsState(start + step * index, shiftSpec, label = "elX")
                    val y by animateDpAsState(FAN_DROP * (fromMiddle * fromMiddle), shiftSpec, label = "elY")
                    val tilt by animateFloatAsState(
                        fromMiddle * FAN_DEGREES,
                        if (motion.enabled) tween(HAND_SHIFT_MS) else snap(),
                        label = "elEgim",
                    )
                    CardFace(
                        card = card,
                        textScale = settings.cardTextSize.scale,
                        look = look,
                        highlight = playable,
                        dimmed = humanTurn && !playable,
                        modifier = Modifier
                            .offset(x = x, y = y)
                            .drawnCardMotion(motion)
                            .size(cardWidth, cardHeight)
                            .rotate(tilt)
                            .clickable(enabled = humanTurn) { onPlay(card) },
                    )
                }
            }
        }
    }
}

/** Kartlar üst üste binmez; her kart tam görünür ve kolay dokunulur. */
@Composable
private fun RowHand(
    hand: List<Card>,
    legal: List<Card>,
    humanTurn: Boolean,
    settings: GameSettings,
    look: CardLook,
    motion: CardMotion,
    onPlay: (Card) -> Unit,
) {
    BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
        val perRow = settings.cardSize.cardsPerRow
        val cardWidth = (maxWidth - CARD_GAP * (perRow - 1)) / perRow
        val cardHeight: Dp = cardWidth * CARD_ASPECT
        // Tablette kartlar genişler; yazı da kartla birlikte büyüsün, köşede küçük kalmasın.
        Column(
            verticalArrangement = Arrangement.spacedBy(CARD_GAP),
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.fillMaxWidth(),
        ) {
            hand.chunked(perRow).forEach { row ->
                Row(horizontalArrangement = Arrangement.spacedBy(CARD_GAP)) {
                    row.forEach { card ->
                        key(card) {
                            val playable = card in legal
                            CardFace(
                                card = card,
                                textScale = settings.cardTextSize.scale,
                                look = look,
                                highlight = playable,
                                dimmed = humanTurn && !playable,
                                        modifier = Modifier
                                    .drawnCardMotion(motion)
                                    .size(cardWidth, cardHeight)
                                    .clickable(enabled = humanTurn) { onPlay(card) },
                            )
                        }
                    }
                }
            }
        }
    }
}

/**
 * Evlilik, kapatma ve 9 değişimi kısa süreli bir balonla, ekranın üstünde duyurulur.
 * Süre ayarlardan ("Mesajların ekranda kalma süresi"); dokununca hemen kapanır.
 */
@Composable
private fun AnnouncementBalloon(state: GameState, look: CardLook, seconds: Int) {
    val note = state.note
    val announcement = announcement(state) ?: return
    // Yalnız yeni duyuruda açılır: kart atıldıkça yeniden belirip masayı örtmesin.
    var visible by remember(note) { mutableStateOf(true) }
    LaunchedEffect(note) {
        delay(seconds * MILLIS_PER_SECOND)
        visible = false
    }
    // Ortada masadaki kartları ve desteden çekileni örtüyordu: üstte, rakibin kartlarının hizasında.
    BoxWithConstraints(modifier = Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding()) {
        val cardWidth = minOf(maxWidth * ANNOUNCE_CARD_WIDTH_RATIO, maxHeight * ANNOUNCE_CARD_HEIGHT_RATIO)
        AnimatedVisibility(
            visible = visible,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier.align(Alignment.TopCenter).padding(top = 6.dp, start = 12.dp, end = 12.dp),
        ) {
            AnnouncementContent(state, announcement, look, cardWidth, onDismiss = { visible = false })
        }
    }
}

/** Kim, ne oldu (iri başlık); altında ilgili kartlar: evlilikte papaz + kız ve puan, değişimde 9 ⇄ alınan kart. */
@Composable
private fun AnnouncementContent(
    state: GameState,
    announcement: Announcement,
    look: CardLook,
    cardWidth: Dp,
    onDismiss: () -> Unit,
) {
    val fromBot = announcement.seat == BOT_SEAT
    Balloon(modifier = Modifier.clickable(onClick = onDismiss)) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Avatar(fromBot, seatName(state, announcement.seat))
            Text(
                text = announcement.title,
                color = Gold,
                fontSize = ANNOUNCE_TITLE_TEXT,
                fontWeight = FontWeight.Bold,
                lineHeight = ANNOUNCE_TITLE_TEXT,
            )
        }
        val exchange = announcement.exchange
        val suit = announcement.suit
        if (exchange != null) {
            val (given, taken) = exchange
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                AnnouncedCard(given, if (fromBot) "Verdi" else "Verdin", look, cardWidth)
                Text("⇄", color = Gold, fontSize = TEXT_HUGE * 1.3f, fontWeight = FontWeight.Bold)
                AnnouncedCard(taken, if (fromBot) "Aldı" else "Aldın", look, cardWidth)
            }
        } else if (suit != null) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                // İki kart ve "+40" dar ekranda yan yana sığsın: sayı alt satıra kaymasın.
                val marriageCard = cardWidth * MARRIAGE_CARD_SHRINK
                listOf(RANK_KING, RANK_QUEEN).forEach { rank -> AnnouncedCard(Card(suit, rank), null, look, marriageCard) }
                announcement.points?.let {
                    Text(
                        text = "+$it",
                        color = Gold,
                        fontSize = TEXT_HUGE * 1.3f,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        softWrap = false,
                    )
                }
            }
        }
    }
}

@Composable
private fun AnnouncedCard(card: Card, caption: String?, look: CardLook, width: Dp) {
    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(4.dp)) {
        CardFace(card = card, look = look, modifier = Modifier.size(width, width * CARD_ASPECT))
        if (caption != null) {
            Text(caption, color = Color.White, fontSize = TEXT_LARGE * 1.2f, fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
private fun Balloon(modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    Column(
        modifier = modifier
            .background(BalloonColor, RoundedCornerShape(24.dp))
            .border(BALLOON_BORDER, Gold, RoundedCornerShape(24.dp))
            .padding(horizontal = 20.dp, vertical = 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        content()
    }
}

@Composable
private fun Avatar(bot: Boolean, name: String) {
    Box(
        modifier = Modifier
            .size(AVATAR_SIZE)
            .background(if (bot) AvatarBot else AvatarYou, CircleShape)
            .border(3.dp, Gold, CircleShape),
        contentAlignment = Alignment.Center,
    ) {
        // Emoji yerine baş harf: Android 5 gibi eski sürümlerde emoji boş kutu çıkıyor.
        Text(name.take(1), color = Color.White, fontSize = TEXT_LARGE, fontWeight = FontWeight.Black)
    }
}

/** Oynanamayan karta dokununca elin üstünde kısa açıklama. */
@Composable
private fun IllegalHintBalloon(hint: IllegalHint?, seconds: Int) {
    hint ?: return
    var visible by remember(hint.id) { mutableStateOf(true) }
    LaunchedEffect(hint.id) {
        delay(minOf(seconds, ILLEGAL_HINT_MAX_SECONDS) * MILLIS_PER_SECOND)
        visible = false
    }
    Box(modifier = Modifier.fillMaxSize().navigationBarsPadding()) {
        AnimatedVisibility(
            visible = visible,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = 250.dp, start = 16.dp, end = 16.dp),
        ) {
            Balloon {
                Text(hint.text, color = Color.White, fontSize = TEXT_NORMAL, textAlign = TextAlign.Center)
            }
        }
    }
}

/** El sonu: masa kararır, ortada kupa, başlık, neden ve puan satırları. */
@Composable
private fun RoundResultPopup(state: GameState, actions: GameActions) {
    if (state.phase != Phase.ROUND_OVER && state.phase != Phase.GAME_OVER) return
    val result = roundResult(state)
    val gameOver = state.phase == Phase.GAME_OVER
    Box(
        modifier = Modifier.fillMaxSize().background(Scrim).clickable(enabled = false) {},
        contentAlignment = Alignment.Center,
    ) {
        Column(
            modifier = Modifier
                .padding(24.dp)
                .widthIn(max = 420.dp)
                .background(BalloonColor, RoundedCornerShape(20.dp))
                .border(BALLOON_BORDER, Gold, RoundedCornerShape(20.dp))
                .padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            val icon = when (result.won) {
                true -> "🏆"
                false -> "🃏"
                null -> "⚖"
            }
            Text(icon, fontSize = TEXT_HUGE)
            Text(result.title, color = Gold, fontSize = TEXT_LARGE * 1.2f, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center)
            Text(result.reason, color = HintColor, fontSize = TEXT_NORMAL, textAlign = TextAlign.Center)
            result.rows.forEach { (label, value) ->
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text(label, color = HintColor, fontSize = TEXT_NORMAL)
                    Text(value, color = Color.White, fontSize = TEXT_NORMAL, fontWeight = FontWeight.Bold)
                }
            }
            Spacer(modifier = Modifier.height(4.dp))
            if (gameOver) {
                BigButton(onClick = actions.onNewGame) { Text("Yeni oyun", fontSize = TEXT_LARGE) }
                TextButton(onClick = actions.onHome) {
                    Text("Ana menü", fontSize = TEXT_NORMAL, color = Color.White)
                }
            } else {
                Button(
                    onClick = actions.onNextRound,
                    colors = ButtonDefaults.buttonColors(containerColor = SoftGreen, contentColor = Color.White),
                    modifier = Modifier.heightIn(min = BUTTON_MIN_HEIGHT),
                ) {
                    Text("Sonraki tur", fontSize = TEXT_LARGE, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

/** Alttan açılan menü: oyun içi az kullanılan eylemler burada toplanır. */
@Composable
private fun GameMenu(
    state: GameState,
    showScore: Boolean,
    onDismiss: () -> Unit,
    onShowLastTrick: () -> Unit,
    onShowRules: () -> Unit,
    actions: GameActions,
) {
    fun close(then: () -> Unit): () -> Unit = {
        onDismiss()
        then()
    }
    // Uzun menü küçük ekranda kaydırılır; son satır gezinme çubuğunun altında kalmaz.
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(bottom = 16.dp),
    ) {
        if (showScore) {
            Text(
                text = "Sen ${state.scores[HUMAN_SEAT]} – ${state.botName} ${state.scores[BOT_SEAT]}  ·  Hedef ${state.target}",
                fontSize = TEXT_LARGE,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp),
            )
        }
        val canClose = state.turn == HUMAN_SEAT && state.canClose()
        MenuItem("🔒", "Desteyi kapat", closeHint(state), enabled = canClose, onClick = close(actions.onClose))
        if (state.lastTrick.isNotEmpty()) {
            MenuItem("🃏", "Son el", "Son toplanan eli göster", onClick = close(onShowLastTrick))
        }
        MenuItem("↻", "Yeni oyun", "Maçı 0 : 0 ile yeniden başlat", onClick = close(actions.onNewGame))
        MenuItem("⚙", "Ayarlar", "Zorluk, kurallar, kartlar, ses", onClick = close(actions.onOpenSettings))
        MenuItem("📖", "Kurallar", state.rules.label, onClick = close(onShowRules))
        MenuItem("⌂", "Ana menü", "Oyun kaldığı yerde bekler", onClick = close(actions.onHome))
        // Alt sayfada gezinme çubuğu payı sıfır okunuyor (MIUI); son satır düğmelerin altında kalmasın.
        Spacer(modifier = Modifier.height(MENU_BOTTOM_SPACE))
    }
}

@Composable
private fun MenuItem(icon: String, title: String, subtitle: String, enabled: Boolean = true, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(enabled = enabled, onClick = onClick)
            .alpha(if (enabled) 1f else 0.4f)
            .padding(horizontal = 20.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Text(icon, fontSize = TEXT_LARGE, modifier = Modifier.width(32.dp), textAlign = TextAlign.Center)
        Column {
            Text(title, fontSize = TEXT_LARGE, fontWeight = FontWeight.Bold)
            Text(subtitle, fontSize = TEXT_SMALL, color = HintColor)
        }
    }
}

@Composable
private fun RulesDialog(rules: RuleSet, onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("66 Kuralları", fontSize = TEXT_LARGE) },
        text = {
            Column(modifier = Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                rulesText(rules).forEach { Text("• $it", fontSize = TEXT_NORMAL) }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("Tamam", fontSize = TEXT_NORMAL) }
        },
    )
}

@Composable
private fun MarriageWarningDialog(card: Card, trump: Suit, onConfirm: () -> Unit, onCancel: () -> Unit) {
    AlertDialog(
        onDismissRequest = onCancel,
        title = { Text("Evliliğin boşa gidecek", fontSize = TEXT_LARGE) },
        text = { Text(marriageWarningText(card, trump), fontSize = TEXT_NORMAL) },
        confirmButton = {
            BigButton(onClick = onCancel) {
                Text("Vazgeç", fontSize = TEXT_LARGE)
            }
        },
        dismissButton = {
            TextButton(onClick = onConfirm) {
                Text("Yine de at", fontSize = TEXT_NORMAL, color = Color.White)
            }
        },
    )
}

/** Son toplanan el: iki kart, altında kimin attığı. */
@Composable
private fun LastTrickDialog(state: GameState, look: CardLook, onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(lastTrickTitle(state), fontSize = TEXT_LARGE) },
        text = {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                state.lastTrick.forEachIndexed { index, card ->
                    val seat = (state.lastTrickLeader + index) % Rules.PLAYERS
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        CardFace(
                            card = card,
                            look = look,
                            modifier = Modifier.size(DIALOG_CARD_WIDTH, DIALOG_CARD_WIDTH * CARD_ASPECT),
                        )
                        Text(seatName(state, seat), fontSize = TEXT_NORMAL, fontWeight = FontWeight.Bold)
                    }
                }
            }
        },
        confirmButton = {
            BigButton(onClick = onDismiss) {
                Text("Tamam", fontSize = TEXT_LARGE)
            }
        },
    )
}
