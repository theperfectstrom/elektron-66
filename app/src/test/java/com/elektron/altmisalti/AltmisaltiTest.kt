package com.elektron.altmisalti

import kotlin.random.Random
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class AltmisaltiTest {
    private fun c(suit: Suit, rank: Int) = Card(suit, rank)

    private val s9 = c(Suit.SPADES, RANK_NINE)
    private val sK = c(Suit.SPADES, RANK_KING)
    private val sQ = c(Suit.SPADES, RANK_QUEEN)
    private val sA = c(Suit.SPADES, RANK_ACE)
    private val s10 = c(Suit.SPADES, RANK_TEN)
    private val hA = c(Suit.HEARTS, RANK_ACE)
    private val h9 = c(Suit.HEARTS, RANK_NINE)
    private val hK = c(Suit.HEARTS, RANK_KING)
    private val hQ = c(Suit.HEARTS, RANK_QUEEN)
    private val dJ = c(Suit.DIAMONDS, RANK_JACK)
    private val d9 = c(Suit.DIAMONDS, RANK_NINE)
    private val cJ = c(Suit.CLUBS, RANK_JACK)

    /** Koz kupa; deste üstten [stock] sırasıyla çekilir, son kart açık koz. */
    private fun state(
        human: List<Card>,
        bot: List<Card>,
        stock: List<Card> = emptyList(),
        turn: Int = HUMAN_SEAT,
        trick: List<Card> = emptyList(),
        cardPoints: List<Int> = listOf(0, 0),
        tricksWon: List<Int> = listOf(0, 0),
        closedBy: Int? = null,
        rules: RuleSet = RuleSet.AUTO,
    ) = GameState(
        phase = Phase.PLAYING,
        hands = listOf(human, bot),
        stock = stock,
        trump = Suit.HEARTS,
        dealer = BOT_SEAT,
        turn = turn,
        trickLeader = if (trick.isEmpty()) turn else Rules.other(turn),
        target = 7,
        trick = trick,
        cardPoints = cardPoints,
        tricksWon = tricksWon,
        closedBy = closedBy,
        rules = rules,
        botName = "Ayşe",
    )

    @Test
    fun deckHas24CardsWorth120Points() {
        val deck = fullDeck()
        assertEquals(24, deck.size)
        assertEquals(120, deck.sumOf { it.points })
    }

    @Test
    fun dealGivesSixEachAndTwelveInStockWithTrumpUnderneath() {
        val state = Engine.newGame(Random(1), target = 7)
        assertEquals(6, state.hands[0].size)
        assertEquals(6, state.hands[1].size)
        assertEquals(12, state.stock.size)
        assertEquals(state.stock.last().suit, state.trump)
        assertEquals(HUMAN_SEAT, state.turn)
    }

    @Test
    fun tenBeatsKingAndTrumpBeatsAce() {
        assertTrue(Rules.beats(s10, sK, Suit.HEARTS))
        assertTrue(Rules.beats(h9, sA, Suit.HEARTS))
        assertFalse(Rules.beats(dJ, s9, Suit.HEARTS))
    }

    @Test
    fun anyCardIsLegalWhileStockIsOpen() {
        val hand = listOf(sA, hA, dJ)
        assertEquals(hand, Rules.legalMoves(hand, listOf(s9), Suit.HEARTS, strict = false))
    }

    @Test
    fun afterStockIsGoneMustFollowAndRaise() {
        val hand = listOf(sQ, sA, hA)
        assertEquals(listOf(sA), Rules.legalMoves(hand, listOf(sK), Suit.HEARTS, strict = true))
    }

    @Test
    fun afterStockIsGoneMustFollowLowerWhenCannotRaise() {
        val hand = listOf(sQ, s9, hA)
        assertEquals(listOf(sQ, s9), Rules.legalMoves(hand, listOf(sA), Suit.HEARTS, strict = true))
    }

    @Test
    fun voidInLedSuitMustTrumpWhenStrict() {
        val hand = listOf(dJ, h9)
        assertEquals(listOf(h9), Rules.legalMoves(hand, listOf(sA), Suit.HEARTS, strict = true))
        val noTrump = listOf(dJ, cJ)
        assertEquals(noTrump, Rules.legalMoves(noTrump, listOf(sA), Suit.HEARTS, strict = true))
    }

    @Test
    fun leadingKingWithQueenDeclaresMarriageButCountsOnlyAfterATrick() {
        val start = state(human = listOf(sK, sQ, dJ), bot = listOf(d9, cJ, s9))
        val after = Engine.playCard(start, sK)
        assertEquals(20, after.marriagePoints[HUMAN_SEAT])
        assertEquals(NoteKind.MARRIAGE, after.note?.kind)
        assertEquals(0, after.score(HUMAN_SEAT))
        val withTrick = after.copy(tricksWon = listOf(1, 0))
        assertEquals(20, withTrick.score(HUMAN_SEAT))
    }

    @Test
    fun trumpMarriageIsWorth40() {
        val start = state(human = listOf(hK, hQ, dJ), bot = listOf(d9, cJ, s9))
        val after = Engine.playCard(start, hQ)
        assertEquals(40, after.marriagePoints[HUMAN_SEAT])
    }

    @Test
    fun followingWithKingDoesNotDeclareMarriage() {
        val start = state(human = listOf(sK, sQ), bot = listOf(d9, cJ), turn = HUMAN_SEAT, trick = listOf(s9))
        val after = Engine.playCard(start, sK)
        assertEquals(0, after.marriagePoints[HUMAN_SEAT])
    }

    @Test
    fun marriageReaching66EndsRoundAtOnce() {
        val start = state(
            human = listOf(hK, hQ, dJ),
            bot = listOf(d9, cJ, s9),
            cardPoints = listOf(30, 40),
            tricksWon = listOf(2, 3),
        )
        val after = Engine.playCard(start, hK)
        assertEquals(Phase.ROUND_OVER, after.phase)
        assertEquals(HUMAN_SEAT, after.roundWinner)
        assertEquals(RoundEnd.REACHED_66, after.roundEnd)
        assertEquals(1, after.roundPoints)
    }

    @Test
    fun trickWinnerDrawsFirstAndLoserGetsFaceUpTrumpLast() {
        val faceUp = c(Suit.HEARTS, RANK_TEN)
        val start = state(human = listOf(sA), bot = listOf(s9), stock = listOf(dJ, faceUp))
        val played = Engine.playCard(Engine.playCard(start, sA), s9)
        val after = Engine.collectTrick(played)
        assertEquals(listOf(dJ), after.hands[HUMAN_SEAT])
        assertEquals(listOf(faceUp), after.hands[BOT_SEAT])
        assertTrue(after.stock.isEmpty())
        assertTrue(after.strict)
        assertEquals(11, after.cardPoints[HUMAN_SEAT])
    }

    @Test
    fun leaderWithTrickExchangesTrumpNine() {
        val faceUp = c(Suit.HEARTS, RANK_ACE)
        // Çekişten sonra destede 2'den fazla kart kalmalı ki değişim yapılabilsin.
        val stock = listOf(d9, cJ, s10, sQ, sK, faceUp)
        val start = state(
            human = listOf(sA, h9),
            bot = listOf(s9, dJ),
            stock = stock,
            tricksWon = listOf(1, 0),
        )
        val played = Engine.playCard(Engine.playCard(start, sA), s9)
        val after = Engine.collectTrick(played)
        assertTrue(faceUp in after.hands[HUMAN_SEAT])
        assertFalse(h9 in after.hands[HUMAN_SEAT])
        assertEquals(h9, after.stock.last())
        assertEquals(NoteKind.EXCHANGE, after.note?.kind)
    }

    @Test
    fun closingStopsDrawingAndMakesRulesStrict() {
        val start = state(
            human = listOf(sA, s9),
            bot = listOf(sK, dJ),
            stock = listOf(d9, cJ, s10, hA),
        )
        val closed = Engine.close(start)
        assertTrue(closed.strict)
        assertNull(closed.faceUpTrump)
        val played = Engine.playCard(Engine.playCard(closed, sA), sK)
        val after = Engine.collectTrick(played)
        assertEquals(1, after.hands[HUMAN_SEAT].size)
        assertEquals(4, after.stock.size)
    }

    @Test
    fun cannotCloseWithTwoCardsLeft() {
        val start = state(human = listOf(sA), bot = listOf(sK), stock = listOf(d9, hA))
        assertFalse(start.canClose())
    }

    @Test
    fun closerWhoMisses66GivesOpponentTwoPoints() {
        val start = state(
            human = listOf(s9),
            bot = listOf(sA),
            stock = listOf(d9, cJ, s10, hA),
            cardPoints = listOf(40, 10),
            tricksWon = listOf(3, 1),
        )
        val closed = Engine.close(start)
        val after = Engine.collectTrick(Engine.playCard(Engine.playCard(closed, s9), sA))
        assertEquals(Phase.ROUND_OVER, after.phase)
        assertEquals(BOT_SEAT, after.roundWinner)
        assertEquals(RoundEnd.CLOSE_FAILED, after.roundEnd)
        assertEquals(2, after.roundPoints)
    }

    @Test
    fun closerWhoMissesAgainstTricklessOpponentGivesThree() {
        val start = state(
            human = listOf(s9),
            bot = listOf(sA),
            stock = listOf(d9, cJ, s10, hA),
            cardPoints = listOf(40, 0),
            tricksWon = listOf(3, 0),
        )
        val closed = Engine.close(start)
        val after = Engine.collectTrick(Engine.playCard(Engine.playCard(closed, s9), sA))
        assertEquals(3, after.roundPoints)
    }

    @Test
    fun lastTrickGivesTenAndDecidesWhenNobodyReached66() {
        val start = state(
            human = listOf(sA),
            bot = listOf(s9),
            cardPoints = listOf(40, 55),
            tricksWon = listOf(5, 6),
        )
        val after = Engine.collectTrick(Engine.playCard(Engine.playCard(start, sA), s9))
        assertEquals(61, after.cardPoints[HUMAN_SEAT])
        assertEquals(RoundEnd.LAST_TRICK, after.roundEnd)
        assertEquals(HUMAN_SEAT, after.roundWinner)
        assertEquals(1, after.roundPoints)
    }

    @Test
    fun gamePointsDependOnLoser() {
        assertEquals(3, Rules.gamePoints(loserScore = 0, loserTricks = 0))
        assertEquals(2, Rules.gamePoints(loserScore = 32, loserTricks = 2))
        assertEquals(1, Rules.gamePoints(loserScore = 33, loserTricks = 2))
    }

    @Test
    fun fullGamesFinishForEveryDifficulty() {
        for (difficulty in Difficulty.entries) {
            repeat(20) { seed ->
                val random = Random(seed)
                var state = Engine.newGame(random, target = 7)
                var steps = 0
                while (state.phase != Phase.GAME_OVER) {
                    state = when (state.phase) {
                        Phase.TRICK_DONE -> Engine.collectTrick(state)
                        Phase.ROUND_OVER -> Engine.nextRound(state, random)
                        else -> if (Bot.shouldClose(state, difficulty)) {
                            Engine.close(state)
                        } else {
                            Engine.playCard(state, Bot.chooseCard(state, difficulty, random))
                        }
                    }
                    steps++
                    assertTrue("Oyun bitmedi", steps < 5000)
                }
                assertTrue(state.scores.max() >= 7)
            }
        }
    }

    @Test
    fun cardsAreNeverLostDuringRound() {
        val random = Random(7)
        var state = Engine.newGame(random, target = 7)
        while (state.phase == Phase.PLAYING || state.phase == Phase.TRICK_DONE) {
            val total = state.hands.sumOf { it.size } + state.stock.size + state.trick.size + state.played.size
            assertEquals(24, total)
            state = if (state.phase == Phase.TRICK_DONE) {
                Engine.collectTrick(state)
            } else {
                Engine.playCard(state, Bot.chooseCard(state, Difficulty.NORMAL, random))
            }
        }
    }

    @Test
    fun botDeclaresMarriageWhenLeading() {
        val start = state(human = listOf(d9, cJ, s9), bot = listOf(sK, sQ, dJ), turn = BOT_SEAT)
        val card = Bot.chooseCard(start, Difficulty.NORMAL)
        assertEquals(sQ, card)
    }

    @Test
    fun botTakesLedTenWithCheapTrump() {
        val start = state(
            human = listOf(d9),
            bot = listOf(h9, hA, dJ),
            stock = listOf(cJ, s9, sQ, hK),
            turn = BOT_SEAT,
            trick = listOf(s10),
        )
        assertEquals(h9, Bot.chooseCard(start, Difficulty.NORMAL))
    }

    @Test
    fun easyBotNeverCloses() {
        val start = state(
            human = listOf(s9),
            bot = listOf(hA, c(Suit.HEARTS, RANK_TEN)),
            stock = listOf(d9, cJ, s10, hK),
            turn = BOT_SEAT,
            cardPoints = listOf(10, 60),
            tricksWon = listOf(1, 4),
        )
        assertFalse(Bot.shouldClose(start, Difficulty.EASY))
        assertTrue(Bot.shouldClose(start, Difficulty.NORMAL))
    }

    @Test
    fun unknownStoredSettingsFallBackToDefaults() {
        val settings = parseSettings("YOK", null, "ACAYIP", null, null)
        assertEquals(GameSettings(), settings)
        assertEquals(7, settings.length.target)
    }

    @Test
    fun storedTableCardSizeIsRead() {
        val settings = parseSettings(null, null, null, null, null, tableCardSizeName = "EXTRA_LARGE")
        assertEquals(TableCardSize.EXTRA_LARGE, settings.tableCardSize)
        assertEquals(TableCardSize.LARGE, GameSettings().tableCardSize)
    }

    @Test
    fun cardTextGrowsWithSettingButNeverOverflowsCard() {
        val phoneCard = 62f
        val normal = fitCardText(phoneCard, CardTextSize.NORMAL.scale, minimum = 28)
        val large = fitCardText(phoneCard, CardTextSize.LARGE.scale, minimum = 28)
        val extra = fitCardText(phoneCard, CardTextSize.EXTRA_LARGE.scale, minimum = 28)
        assertEquals(28f, normal, 0.01f)
        assertTrue(large > normal)
        assertTrue(extra > large)
        // İki satır kartın yüksekliğine sığmalı.
        assertTrue(extra * 2 < phoneCard * CARD_HEIGHT_PER_WIDTH)
        val stored = parseSettings(null, null, null, null, null, cardTextSizeName = "LARGE")
        assertEquals(CardTextSize.LARGE, stored.cardTextSize)
    }

    @Test
    fun announcementsUseTheOpponentsName() {
        val married = Engine.playCard(state(human = listOf(hK, hQ, dJ), bot = listOf(d9, cJ, s9)), hK)
        assertEquals(Announcement(HUMAN_SEAT, "40 ilan ettin!", 40, Suit.HEARTS), announcement(married))
        val botMarried = Engine.playCard(state(human = listOf(d9, cJ, s9), bot = listOf(sK, sQ, dJ), turn = BOT_SEAT), sQ)
        assertEquals("Ayşe 20 ilan etti!", announcement(botMarried)?.title)
        assertNull(announcement(state(human = listOf(sA), bot = listOf(s9))))
    }

    @Test
    fun illegalMoveExplainsWhatMustBePlayed() {
        val mustFollow = state(human = listOf(sQ, dJ), bot = listOf(d9), trick = listOf(sK), closedBy = BOT_SEAT)
        assertEquals("Maça atmalı, büyütebiliyorsan büyütmelisin", illegalMoveText(mustFollow))
        val mustTrump = state(human = listOf(h9, dJ), bot = listOf(d9), trick = listOf(sK), closedBy = BOT_SEAT)
        assertEquals("Maça yok: koz atmalısın", illegalMoveText(mustTrump))
    }

    @Test
    fun roundResultSpeaksToYou() {
        val start = state(
            human = listOf(hK, hQ, dJ),
            bot = listOf(d9, cJ, s9),
            cardPoints = listOf(30, 40),
            tricksWon = listOf(2, 3),
        )
        val result = roundResult(Engine.playCard(start, hK))
        assertEquals(true, result.won)
        assertEquals("Turu kazandın!", result.title)
        assertEquals("66'ya ulaştın", result.reason)
        assertEquals("Kazandığın" to "+1 oyun puanı", result.rows[1])
    }

    @Test
    fun backButtonReturnsToMenuAndSettingsReturnsWhereItWasOpened() {
        assertEquals(Screen.HOME, backTarget(Screen.GAME, Screen.HOME))
        assertEquals(Screen.HOME, backTarget(Screen.ABOUT, Screen.HOME))
        assertEquals(Screen.GAME, backTarget(Screen.SETTINGS, settingsOpenedFrom = Screen.GAME))
        assertEquals(Screen.HOME, backTarget(Screen.SETTINGS, settingsOpenedFrom = Screen.HOME))
        assertNull(backTarget(Screen.HOME, Screen.HOME))
    }

    @Test
    fun handSizesGrowFromNormalToLarge() {
        val rows = CardSize.entries.map { it.cardsPerRow }
        assertEquals(listOf(6, 5, 4), rows)
        // Yelpazede de boy sırası korunur: büyük seçilince kart genişler.
        val fan = CardSize.entries.map { it.fanWidthRatio }
        assertEquals(fan.sorted(), fan)
        assertEquals(CardSize.MEDIUM, parseSettings(null, null, null, "MEDIUM", null).cardSize)
    }

    @Test
    fun followingWithKingWhileHoldingQueenWastesMarriage() {
        val follow = state(human = listOf(sK, sQ, dJ), bot = listOf(d9), turn = HUMAN_SEAT, trick = listOf(s9))
        assertTrue(follow.wastesMarriage(sK))
        assertFalse(follow.wastesMarriage(dJ))
        val lead = state(human = listOf(sK, sQ, dJ), bot = listOf(d9))
        assertFalse(lead.wastesMarriage(sK))
    }

    @Test
    fun collectedTrickIsKeptAsLastTrick() {
        val start = state(human = listOf(sA, dJ), bot = listOf(s9, d9))
        val after = Engine.collectTrick(Engine.playCard(Engine.playCard(start, sA), s9))
        assertEquals(listOf(sA, s9), after.lastTrick)
        assertEquals(HUMAN_SEAT, after.lastTrickLeader)
        assertEquals("Son eli sen aldın (+11)", lastTrickTitle(after))
    }

    @Test
    fun newLookSettingsAreStoredAndFallBack() {
        val stored = parseSettings(
            null, null, null, null, null,
            tableThemeName = "NAVY", cardBackName = "RED", cardFaceName = "ENGLISH", marriageWarning = false,
        )
        assertEquals(TableTheme.NAVY, stored.tableTheme)
        assertEquals(CardBack.RED, stored.cardBack)
        assertEquals(CardFaceStyle.ENGLISH, stored.cardFace)
        assertFalse(stored.marriageWarning)
        assertEquals(HandLayout.ROWS, parseSettings(null, null, null, null, null, handLayoutName = "ROWS").handLayout)
        val defaults = parseSettings(null, null, null, null, null, tableThemeName = "MOR")
        assertEquals(HandLayout.FAN, defaults.handLayout)
        assertTrue(defaults.animationsOn)
        assertFalse(parseSettings(null, null, null, null, null, animationsOn = false).animationsOn)
        assertEquals(TableTheme.WOOD, defaults.tableTheme)
        assertTrue(defaults.marriageWarning)
    }

    @Test
    fun yourTurnIsSignalledOnceWhenTurnReachesHuman() {
        val botTurn = state(human = listOf(sA), bot = listOf(s9, dJ), turn = BOT_SEAT)
        val humanTurn = Engine.playCard(botTurn, dJ)
        val events = feedbackEvents(botTurn, humanTurn)
        assertTrue(FeedbackEvent.YOUR_TURN in events)
        assertTrue(FeedbackEvent.CARD_PLAYED in events)
        assertFalse(FeedbackEvent.YOUR_TURN in feedbackEvents(humanTurn, humanTurn))
    }

    @Test
    fun callRulesDoNotEndTheRoundAt66UntilSomeoneCalls() {
        val start = state(
            human = listOf(hK, hQ, dJ),
            bot = listOf(d9, cJ, s9),
            cardPoints = listOf(30, 40),
            tricksWon = listOf(2, 3),
            rules = RuleSet.CALL,
        )
        val after = Engine.playCard(start, hK)
        assertEquals(Phase.PLAYING, after.phase)
        assertTrue(after.canCall(HUMAN_SEAT))
        assertFalse(after.canCall(BOT_SEAT))
        val called = Engine.callSixtySix(after, HUMAN_SEAT)
        assertEquals(Phase.ROUND_OVER, called.phase)
        assertEquals(RoundEnd.CALLED, called.roundEnd)
        assertEquals(HUMAN_SEAT, called.roundWinner)
        assertEquals(1, called.roundPoints)
    }

    @Test
    fun autoRulesNeverOfferTheCallButton() {
        val start = state(human = listOf(sA), bot = listOf(s9), cardPoints = listOf(70, 0), tricksWon = listOf(3, 0))
        assertFalse(start.canCall(HUMAN_SEAT))
    }

    @Test
    fun callRulesLetHigherScoreWinWhenNobodyCalled() {
        val start = state(
            human = listOf(sA),
            bot = listOf(s9),
            cardPoints = listOf(40, 55),
            tricksWon = listOf(5, 6),
            rules = RuleSet.CALL,
        )
        val after = Engine.collectTrick(Engine.playCard(Engine.playCard(start, sA), s9))
        // 40 + 11 + 10 (son el) = 61 > 55
        assertEquals(RoundEnd.HIGHER_SCORE, after.roundEnd)
        assertEquals(HUMAN_SEAT, after.roundWinner)
        assertEquals(1, after.roundPoints)
    }

    @Test
    fun callRulesEndInDrawOnEqualScores() {
        val start = state(
            human = listOf(sA),
            bot = listOf(s9),
            cardPoints = listOf(39, 60),
            tricksWon = listOf(5, 6),
            rules = RuleSet.CALL,
        )
        val after = Engine.collectTrick(Engine.playCard(Engine.playCard(start, sA), s9))
        assertEquals(RoundEnd.DRAW, after.roundEnd)
        assertEquals(NO_WINNER, after.roundWinner)
        assertEquals(listOf(0, 0), after.scores)
        assertEquals("Berabere", roundResult(after).title)
    }

    @Test
    fun callRulesCloserWhoMissesAlwaysGivesThree() {
        val start = state(
            human = listOf(s9),
            bot = listOf(sA),
            stock = listOf(d9, cJ, s10, hA),
            cardPoints = listOf(40, 10),
            tricksWon = listOf(3, 1),
            rules = RuleSet.CALL,
        )
        val closed = Engine.close(start)
        val after = Engine.collectTrick(Engine.playCard(Engine.playCard(closed, s9), sA))
        assertEquals(RoundEnd.CLOSE_FAILED, after.roundEnd)
        assertEquals(3, after.roundPoints)
    }

    @Test
    fun callRulesExchangeTrumpNineOnlyByHand() {
        val faceUp = c(Suit.HEARTS, RANK_ACE)
        val stock = listOf(d9, cJ, s10, sQ, sK, faceUp)
        val start = state(
            human = listOf(sA, h9),
            bot = listOf(s9, dJ),
            stock = stock,
            tricksWon = listOf(1, 0),
            rules = RuleSet.CALL,
        )
        val after = Engine.collectTrick(Engine.playCard(Engine.playCard(start, sA), s9))
        assertTrue(h9 in after.hands[HUMAN_SEAT])
        assertTrue(Engine.canExchangeNow(after, HUMAN_SEAT))
        val exchanged = Engine.exchange(after)
        assertTrue(faceUp in exchanged.hands[HUMAN_SEAT])
        assertEquals(h9, exchanged.stock.last())
        assertFalse(Engine.canExchangeNow(exchanged, HUMAN_SEAT))
    }

    @Test
    fun opponentNameIsPickedPerGameAndKeptBetweenRounds() {
        val names = (0 until 30).map { Engine.newGame(Random(it), target = 7).botName }.toSet()
        assertTrue(names.all { it in BOT_NAMES })
        assertTrue("İsim her oyunda değişmeli", names.size > 3)
        val game = Engine.newGame(Random(3), target = 7, rules = RuleSet.CALL)
        val next = Engine.nextRound(game, Random(4))
        assertEquals(game.botName, next.botName)
        assertEquals(RuleSet.CALL, next.rules)
    }

    @Test
    fun fullGamesFinishWithCallRules() {
        for (difficulty in Difficulty.entries) {
            repeat(10) { seed ->
                val random = Random(seed)
                var state = Engine.newGame(random, target = 7, rules = RuleSet.CALL)
                var steps = 0
                while (state.phase != Phase.GAME_OVER) {
                    val caller = (0 until Rules.PLAYERS).firstOrNull { state.canCall(it) }
                    state = when {
                        caller != null -> Engine.callSixtySix(state, caller)
                        state.phase == Phase.TRICK_DONE -> Engine.collectTrick(state)
                        state.phase == Phase.ROUND_OVER -> Engine.nextRound(state, random)
                        Engine.canExchangeNow(state, state.turn) -> Engine.exchange(state)
                        Bot.shouldClose(state, difficulty) -> Engine.close(state)
                        else -> Engine.playCard(state, Bot.chooseCard(state, difficulty, random))
                    }
                    steps++
                    assertTrue("Oyun bitmedi", steps < 5000)
                }
            }
        }
    }

    @Test
    fun veryHardBotTakesTheWinningLineInTheEndgame() {
        // Deste bitti, bot önde. Koz asla açarsa insan karo 9'u verir, son eli maça asla alıp kazanır.
        // Maça 9 ile açarsa insan asla alır ama karo açmak zorunda kalır: bot kozla alır, son elin
        // 10 puanıyla 50 + 11 + 10 = 71'e ulaşır. Zor bot önce kesin alan kartı (koz as) atardı.
        val start = state(
            human = listOf(sA, d9),
            bot = listOf(hA, s9),
            turn = BOT_SEAT,
            cardPoints = listOf(20, 50),
            tricksWon = listOf(2, 3),
        )
        assertEquals(s9, Bot.chooseCard(start, Difficulty.VERY_HARD))
        assertEquals(hA, Bot.chooseCard(start, Difficulty.HARD))
    }

    @Test
    fun exchangeAnnouncementShowsGivenNineAndTakenCard() {
        val exchanged = state(human = listOf(sA), bot = listOf(s9)).copy(note = Note(BOT_SEAT, NoteKind.EXCHANGE, card = hA))
        val shown = announcement(exchanged)
        assertEquals("Ayşe koz 9'unu değiştirdi", shown?.title)
        assertEquals(h9 to hA, shown?.exchange)
    }

    @Test
    fun opponentPointsShowPendingMarriage() {
        val botMarried = Engine.playCard(state(human = listOf(d9, cJ, s9), bot = listOf(sK, sQ, dJ), turn = BOT_SEAT), sQ)
        assertEquals("0 (+20)", pointsText(botMarried, BOT_SEAT))
        assertEquals("0", pointsText(botMarried, HUMAN_SEAT))
    }

    @Test
    fun opponentPointsSettingIsStored() {
        assertTrue(parseSettings(null, null, null, null, null).showOpponentPoints)
        assertFalse(parseSettings(null, null, null, null, null, showOpponentPoints = false).showOpponentPoints)
    }

    @Test
    fun newSettingsAreStoredAndOutOfRangeFallsBack() {
        val stored = parseSettings(null, null, null, null, null, rulesName = "CALL", messageSeconds = 6, showScoreOnTable = false)
        assertEquals(RuleSet.CALL, stored.rules)
        assertEquals(6, stored.messageSeconds)
        assertFalse(stored.showScoreOnTable)
        val broken = parseSettings(null, null, null, null, null, rulesName = "YOK", messageSeconds = 99)
        assertEquals(RuleSet.AUTO, broken.rules)
        assertEquals(DEFAULT_MESSAGE_SECONDS, broken.messageSeconds)
        assertTrue(broken.showScoreOnTable)
        assertEquals(CardFaceStyle.ENGLISH, broken.cardFace)
    }

    @Test
    fun newDealAndMarriagePlaySounds() {
        val random = Random(5)
        val game = Engine.newGame(random, target = 7)
        val over = game.copy(phase = Phase.ROUND_OVER, played = fullDeck().take(2))
        assertTrue(FeedbackEvent.DEALT in feedbackEvents(over, Engine.nextRound(over, random)))
        val start = state(human = listOf(sK, sQ, dJ), bot = listOf(d9, cJ, s9))
        assertTrue(FeedbackEvent.MARRIAGE in feedbackEvents(start, Engine.playCard(start, sK)))
        assertFalse(FeedbackEvent.DEALT in feedbackEvents(start, Engine.playCard(start, dJ)))
    }

    @Test
    fun cardImagesAreNamedLikeTheGeneratedFiles() {
        assertEquals("kart_hera_h10", cardImageName(c(Suit.HEARTS, RANK_TEN), "hera"))
        assertEquals("kart_byron_sq", cardImageName(sQ, "byron"))
        assertEquals("kart_bellot_c9", cardImageName(c(Suit.CLUBS, RANK_NINE), "bellot"))
        assertEquals("sirt_bellot_0062ff", cardBackImageName(CardBack.BRIGHT_BLUE))
        assertNull(CardFaceStyle.BIG.resourceSet)
    }

}
