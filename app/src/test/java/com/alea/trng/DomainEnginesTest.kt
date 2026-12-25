package com.alea.trng.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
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
    fun diceEngineSupportsFudgeAndSpecialRules() {
        val engine = DiceEngine(trng)
        repeat(50) {
            val fudge = engine.roll(listOf(DiceSpec(DieType.DF, 4)))
            assertEquals(4, fudge.rolls.size)
            assertTrue(fudge.rolls.all { it.value in -1..1 })
            assertEquals(fudge.rolls.sumOf { it.value }, fudge.total)

            val adv = engine.roll(listOf(DiceSpec(DieType.D20, 1)), modifier = 2, rule = DiceRule.ADVANTAGE)
            assertTrue(adv.altTotal != null)
            assertTrue(adv.total >= adv.altTotal!!)

            val dis = engine.roll(listOf(DiceSpec(DieType.D20, 1)), modifier = 2, rule = DiceRule.DISADVANTAGE)
            assertTrue(dis.altTotal != null)
            assertTrue(dis.total <= dis.altTotal!!)

            val drop = engine.roll(listOf(DiceSpec(DieType.D6, 4)), rule = DiceRule.DROP_LOWEST)
            assertEquals(4, drop.rolls.size)
            assertEquals(1, drop.rolls.count { it.isDropped })
            assertEquals(drop.rolls.filterNot { it.isDropped }.sumOf { it.value }, drop.total)

            val exp = engine.roll(listOf(DiceSpec(DieType.D4, 3)), rule = DiceRule.EXPLODING)
            assertTrue(exp.rolls.size >= 3)
            assertTrue(exp.rolls.size <= 3 * (1 + DiceEngine.MAX_EXPLODE_CHAIN))
            assertEquals(exp.rolls.sumOf { it.value }, exp.total)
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
    fun teamSplitterDistributesMembersPairsAndSecretSanta() {
        val splitter = TeamSplitter(trng)
        val members = listOf("Олег", "Ірина", "Максим", "Софія", "Тарас", "Дарина", "Анна")
        val teams = splitter.splitIntoTeams(members, 3)
        assertEquals(3, teams.size)
        assertEquals(listOf(3, 2, 2), teams.map { it.size })
        val flattened = teams.flatten()
        assertEquals(members.size, flattened.size)
        assertEquals(members.toSet(), flattened.toSet())

        val pairs = splitter.makePairs(members)
        assertEquals(4, pairs.size)
        assertEquals(1, pairs.count { it.second == null })
        val pairMembers = pairs.flatMap { listOfNotNull(it.first, it.second) }
        assertEquals(members.toSet(), pairMembers.toSet())

        repeat(40) {
            val santa = splitter.generateSecretSanta(members)
            assertEquals(members.size, santa.size)
            assertEquals(members.toSet(), santa.map { it.giver }.toSet())
            assertEquals(members.toSet(), santa.map { it.receiver }.toSet())
            for (assignment in santa) {
                assertNotEquals(assignment.giver, assignment.receiver)
            }
        }
    }

    @Test
    fun dicewareWordlistsHave512UniqueWordsEach() {
        assertEquals(512, DicewareWords.UK_512.size)
        assertEquals(512, DicewareWords.UK_512.toSet().size)
        assertTrue(DicewareWords.UK_512.all { it.isNotBlank() && ' ' !in it })

        assertEquals(512, DicewareWords.EN_512.size)
        assertEquals(512, DicewareWords.EN_512.toSet().size)
        assertTrue(DicewareWords.EN_512.all { it.isNotBlank() && ' ' !in it })
    }

    @Test
    fun cryptoGeneratorsProduceValidUuidV4HexPasswordPassphraseAndPin() {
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

        val phraseUk = gen.generatePassphrase(6, PassphraseLang.UK, separator = "-", capitalize = true, appendDigit = true)
        val phraseParts = phraseUk.split("-")
        assertEquals(6, phraseParts.size)
        assertTrue(phraseUk.any { it.isDigit() })
        assertTrue(gen.calculatePassphraseEntropyBits(6, PassphraseLang.UK, appendDigit = true) >= 54)

        repeat(30) {
            val pin = gen.generatePin(8, avoidRepeatsAndSeq = true)
            assertEquals(8, pin.length)
            assertTrue(pin.all { it.isDigit() })
            for (i in 1 until pin.length) {
                assertNotEquals(pin[i - 1], pin[i])
            }
            for (i in 2 until pin.length) {
                val d1 = pin[i - 1] - pin[i - 2]
                val d2 = pin[i] - pin[i - 1]
                assertTrue(!((d1 == 1 && d2 == 1) || (d1 == -1 && d2 == -1)))
            }
        }
    }

    @Test
    fun trngRangeGaussianAndWeightedSelectionWorkProperly() {
        repeat(100) {
            val d = trng.nextDoubleRange(-5.0, 12.5)
            assertTrue(d in -5.0..12.5)

            val l = trng.nextLongRange(1000L, 5000L)
            assertTrue(l in 1000L..5000L)
        }
        val gaussSamples = List(500) { trng.nextGaussian(10.0, 2.0) }
        val avg = gaussSamples.average()
        assertTrue("Gaussian mean drifted: $avg", avg in 8.5..11.5)

        val counts = IntArray(3)
        repeat(1000) {
            counts[trng.pickWeightedIndex(listOf(1, 3, 6))]++
        }
        assertTrue("Expected heaviest weight to win most often: ${counts.toList()}", counts[2] > counts[1] && counts[1] > counts[0])
    }

    @Test
    fun alphabetEngineFiltersPoolsAccurately() {
        val alpha = AlphabetEngine(trng)
        assertEquals(33, alpha.pool(AlphabetLang.UK, LetterFilter.ALL).size)
        assertEquals(10, alpha.pool(AlphabetLang.UK, LetterFilter.VOWELS).size)
        assertEquals(23, alpha.pool(AlphabetLang.UK, LetterFilter.CONSONANTS).size)
        assertEquals(26, alpha.pool(AlphabetLang.UK, LetterFilter.NO_RARE).size)

        assertEquals(26, alpha.pool(AlphabetLang.EN, LetterFilter.ALL).size)
        assertEquals(5, alpha.pool(AlphabetLang.EN, LetterFilter.VOWELS).size)
        assertEquals(21, alpha.pool(AlphabetLang.EN, LetterFilter.CONSONANTS).size)
        assertEquals(21, alpha.pool(AlphabetLang.EN, LetterFilter.NO_RARE).size)
    }
}
