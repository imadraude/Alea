package com.alea.trng.core

enum class DieType(val sides: Int, val label: String, val isFudge: Boolean = false) {
    D4(4, "d4"),
    D6(6, "d6"),
    D8(8, "d8"),
    D10(10, "d10"),
    D12(12, "d12"),
    D20(20, "d20"),
    D100(100, "d100"),
    DF(3, "dF", isFudge = true)
}

enum class DiceRule(val labelUk: String, val shortTag: String) {
    NORMAL("Звичайний", ""),
    ADVANTAGE("Перевага", "↑"),
    DISADVANTAGE("Завада", "↓"),
    DROP_LOWEST("Без мін.", "dl1"),
    EXPLODING("Вибух", "!")
}

data class DiceSpec(
    val type: DieType,
    val count: Int = 1
)

data class DieRoll(
    val type: DieType,
    val value: Int,
    val isDropped: Boolean = false,
    val isExploded: Boolean = false
) {
    val displayValue: String
        get() = if (type.isFudge) {
            when (value) {
                1 -> "+"
                -1 -> "−"
                else -> "○"
            }
        } else {
            value.toString()
        }
}

data class DiceRollResult(
    val rolls: List<DieRoll>,
    val modifier: Int,
    val total: Int,
    val rule: DiceRule = DiceRule.NORMAL,
    val altTotal: Int? = null,
    val altRolls: List<DieRoll> = emptyList()
) {
    fun formulaText(): String {
        val baseRolls = rolls.filterNot { it.isExploded }
        val grouped = baseRolls.groupingBy { it.type }.eachCount()
        val parts = grouped.entries.joinToString(" + ") { "${it.value}${it.key.label}" }
        val modText = when {
            modifier > 0 -> "$parts + $modifier"
            modifier < 0 -> "$parts - ${-modifier}"
            else -> parts
        }
        return when (rule) {
            DiceRule.NORMAL -> modText
            DiceRule.ADVANTAGE -> "Перевага: $modText"
            DiceRule.DISADVANTAGE -> "Завада: $modText"
            DiceRule.DROP_LOWEST -> "$modText (без мін.)"
            DiceRule.EXPLODING -> "$modText (вибух!)"
        }
    }
}

class DiceEngine(private val trng: TrngEngine) {
    private fun rollSingle(type: DieType): Int {
        return if (type.isFudge) {
            trng.nextIntRange(-1, 1)
        } else {
            trng.nextIntRange(1, type.sides)
        }
    }

    private fun rollPool(specs: List<DiceSpec>, exploding: Boolean): List<DieRoll> {
        val rolls = mutableListOf<DieRoll>()
        for (spec in specs) {
            if (spec.count <= 0) continue
            repeat(spec.count) {
                val initial = rollSingle(spec.type)
                rolls.add(DieRoll(spec.type, initial))
                if (exploding && !spec.type.isFudge && initial == spec.type.sides) {
                    var chain = 0
                    var last = initial
                    while (last == spec.type.sides && chain < MAX_EXPLODE_CHAIN) {
                        last = rollSingle(spec.type)
                        rolls.add(DieRoll(spec.type, last, isExploded = true))
                        chain++
                    }
                }
            }
        }
        return rolls
    }

    fun roll(
        specs: List<DiceSpec>,
        modifier: Int = 0,
        rule: DiceRule = DiceRule.NORMAL
    ): DiceRollResult {
        return when (rule) {
            DiceRule.NORMAL -> {
                val rolls = rollPool(specs, exploding = false)
                val sum = rolls.sumOf { it.value } + modifier
                DiceRollResult(rolls = rolls, modifier = modifier, total = sum, rule = rule)
            }
            DiceRule.EXPLODING -> {
                val rolls = rollPool(specs, exploding = true)
                val sum = rolls.sumOf { it.value } + modifier
                DiceRollResult(rolls = rolls, modifier = modifier, total = sum, rule = rule)
            }
            DiceRule.DROP_LOWEST -> {
                val raw = rollPool(specs, exploding = false).toMutableList()
                if (raw.size >= 2) {
                    val minIdx = raw.indices.minByOrNull { raw[it].value } ?: 0
                    raw[minIdx] = raw[minIdx].copy(isDropped = true)
                }
                val sum = raw.filterNot { it.isDropped }.sumOf { it.value } + modifier
                DiceRollResult(rolls = raw, modifier = modifier, total = sum, rule = rule)
            }
            DiceRule.ADVANTAGE, DiceRule.DISADVANTAGE -> {
                val a = rollPool(specs, exploding = false)
                val b = rollPool(specs, exploding = false)
                val sumA = a.sumOf { it.value } + modifier
                val sumB = b.sumOf { it.value } + modifier
                val pickA = if (rule == DiceRule.ADVANTAGE) sumA >= sumB else sumA <= sumB
                val chosen = if (pickA) a else b
                val discarded = if (pickA) b else a
                val chosenTotal = if (pickA) sumA else sumB
                val discardedTotal = if (pickA) sumB else sumA
                DiceRollResult(
                    rolls = chosen,
                    modifier = modifier,
                    total = chosenTotal,
                    rule = rule,
                    altTotal = discardedTotal,
                    altRolls = discarded.map { it.copy(isDropped = true) }
                )
            }
        }
    }

    companion object {
        const val MAX_EXPLODE_CHAIN = 5
    }
}
