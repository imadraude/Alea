package com.alea.trng.core

enum class DieType(val sides: Int, val label: String) {
    D4(4, "d4"),
    D6(6, "d6"),
    D8(8, "d8"),
    D10(10, "d10"),
    D12(12, "d12"),
    D20(20, "d20"),
    D100(100, "d100")
}

data class DiceSpec(
    val type: DieType,
    val count: Int = 1
)

data class DieRoll(
    val type: DieType,
    val value: Int
)

data class DiceRollResult(
    val rolls: List<DieRoll>,
    val modifier: Int,
    val total: Int
) {
    fun formulaText(): String {
        val grouped = rolls.groupingBy { it.type }.eachCount()
        val parts = grouped.entries.joinToString(" + ") { "${it.value}${it.key.label}" }
        return when {
            modifier > 0 -> "$parts + $modifier"
            modifier < 0 -> "$parts - ${-modifier}"
            else -> parts
        }
    }
}

class DiceEngine(private val trng: TrngEngine) {
    fun roll(specs: List<DiceSpec>, modifier: Int = 0): DiceRollResult {
        val rolls = mutableListOf<DieRoll>()
        for (spec in specs) {
            if (spec.count <= 0) continue
            repeat(spec.count) {
                val value = trng.nextIntRange(1, spec.type.sides)
                rolls.add(DieRoll(spec.type, value))
            }
        }
        val sum = rolls.sumOf { it.value } + modifier
        return DiceRollResult(rolls = rolls, modifier = modifier, total = sum)
    }
}
