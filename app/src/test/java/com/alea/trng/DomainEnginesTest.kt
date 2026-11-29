package com.alea.trng.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class DomainEnginesTest {

    private val trng = TrngEngine()

    @Test
    fun diceEngineRespectsAllDieBoundsAndModifier() {
        val engine = DiceEngine(trng)
        val specs = listOf(DiceSpec(DieType.D4, 2), DiceSpec(DieType.D20, 1))
        repeat(100) {
            val res = engine.roll(specs, modifier = 3)
            assertEquals(3, res.rolls.size)
            assertTrue(res.rolls[0].value in 1..4)
            assertTrue(res.rolls[1].value in 1..4)
            assertTrue(res.rolls[2].value in 1..20)
            assertEquals(res.rolls.sumOf { it.value } + 3, res.total)
        }
    }

    @Test
    fun deckEngineCreatesUniqueDecksOfExpectedSizes() {
        val engine = DeckEngine(trng)
        val d36 = engine.createShuffledDeck(DeckType.DECK_36)
        val d52 = engine.createShuffledDeck(DeckType.DECK_52)
        val d54 = engine.createShuffledDeck(DeckType.DECK_54_JOKERS)

        assertEquals(36, d36.size)
        assertEquals(36, d36.toSet().size)
        assertEquals(52, d52.size)
        assertEquals(52, d52.toSet().size)
        assertEquals(54, d54.size)
        assertEquals(54, d54.toSet().size)

        val (drawn, rest) = engine.draw(d52, 5)
        assertEquals(5, drawn.size)
        assertEquals(47, rest.size)
    }

    @Test
    fun teamSplitterDistributesMembersEvenlyWithoutLoss() {
        val splitter = TeamSplitter(trng)
        val members = listOf("Олег", "Ірина", "Максим", "Софія", "Тарас", "Дарина", "Анна")
        val teams = splitter.splitIntoTeams(members, 3)
        assertEquals(3, teams.size)
        assertEquals(listOf(3, 2, 2), teams.map { it.size })
        val flattened = teams.flatten()
        assertEquals(members.size, flattened.size)
        assertEquals(members.toSet(), flattened.toSet())
    }

    @Test
    fun cryptoGeneratorsProduceValidUuidV4HexAndPassword() {
        val gen = CryptoGenerators(trng)
        val uuid = gen.generateUuidV4()
        val uuidRegex = Regex("^[0-9a-f]{8}-[0-9a-f]{4}-4[0-9a-f]{3}-[89ab][0-9a-f]{3}-[0-9a-f]{12}$")
        assertTrue("Invalid UUID v4: $uuid", uuidRegex.matches(uuid))

        val hex256 = gen.generateHexKey(256)
        assertEquals(64, hex256.length)
        assertTrue(hex256.all { it in '0'..'9' || it in 'a'..'f' })

        val pwd = gen.generatePassword(
            length = 24,
            useUpper = true,
            useLower = true,
            useDigits = true,
            useSymbols = false,
            excludeAmbiguous = true
        )
        assertEquals(24, pwd.length)
        assertTrue(pwd.none { it in setOf('0', 'O', 'o', '1', 'l', 'I') })
        assertTrue(pwd.any { it.isUpperCase() })
        assertTrue(pwd.any { it.isLowerCase() })
        assertTrue(pwd.any { it.isDigit() })
    }
}
