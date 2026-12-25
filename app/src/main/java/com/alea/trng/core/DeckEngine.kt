package com.alea.trng.core

enum class Suit(val symbol: String, val nameUk: String, val isRed: Boolean) {
    SPADES("♠", "Піка", false),
    HEARTS("♥", "Чирва", true),
    DIAMONDS("♦", "Бубна", true),
    CLUBS("♣", "Хреста", false)
}

enum class Rank(val label: String, val value: Int) {
    TWO("2", 2),
    THREE("3", 3),
    FOUR("4", 4),
    FIVE("5", 5),
    SIX("6", 6),
    SEVEN("7", 7),
    EIGHT("8", 8),
    NINE("9", 9),
    TEN("10", 10),
    JACK("J", 11),
    QUEEN("Q", 12),
    KING("K", 13),
    ACE("A", 14),
    JOKER("★", 15)
}

data class PlayingCard(
    val rank: Rank,
    val suit: Suit?,
    val isRedJoker: Boolean = false
) {
    val isRed: Boolean
        get() = suit?.isRed ?: isRedJoker

    val shortTitle: String
        get() = if (rank == Rank.JOKER) {
            if (isRedJoker) "Червоний джокер" else "Чорний джокер"
        } else {
            "${rank.label}${suit?.symbol.orEmpty()}"
        }

    val compactTitle: String
        get() = if (rank == Rank.JOKER) {
            if (isRedJoker) "R★" else "B★"
        } else {
            "${rank.label}${suit?.symbol.orEmpty()}"
        }
}

enum class DeckType(val labelUk: String) {
    DECK_36("36 карт"),
    DECK_52("52 карти"),
    DECK_54_JOKERS("54 з джокерами")
}

class DeckEngine(private val trng: TrngEngine) {

    fun createShuffledDeck(type: DeckType): List<PlayingCard> {
        val ranks = when (type) {
            DeckType.DECK_36 -> listOf(
                Rank.SIX, Rank.SEVEN, Rank.EIGHT, Rank.NINE, Rank.TEN,
                Rank.JACK, Rank.QUEEN, Rank.KING, Rank.ACE
            )
            DeckType.DECK_52, DeckType.DECK_54_JOKERS -> listOf(
                Rank.TWO, Rank.THREE, Rank.FOUR, Rank.FIVE, Rank.SIX,
                Rank.SEVEN, Rank.EIGHT, Rank.NINE, Rank.TEN,
                Rank.JACK, Rank.QUEEN, Rank.KING, Rank.ACE
            )
        }
        val deck = mutableListOf<PlayingCard>()
        for (suit in Suit.entries) {
            for (rank in ranks) {
                deck.add(PlayingCard(rank = rank, suit = suit))
            }
        }
        if (type == DeckType.DECK_54_JOKERS) {
            deck.add(PlayingCard(rank = Rank.JOKER, suit = null, isRedJoker = true))
            deck.add(PlayingCard(rank = Rank.JOKER, suit = null, isRedJoker = false))
        }
        trng.shuffle(deck)
        return deck
    }

    fun draw(deck: List<PlayingCard>, count: Int): Pair<List<PlayingCard>, List<PlayingCard>> {
        if (deck.isEmpty() || count <= 0) return emptyList<PlayingCard>() to deck
        val actual = minOf(count, deck.size)
        return deck.take(actual) to deck.drop(actual)
    }
}
