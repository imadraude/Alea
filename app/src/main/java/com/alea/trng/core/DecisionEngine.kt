package com.alea.trng.core

enum class OracleTone {
    POSITIVE,
    NEUTRAL,
    NEGATIVE
}

data class OracleAnswer(
    val text: String,
    val tone: OracleTone
)

class DecisionEngine(private val trng: TrngEngine) {

    val oracleAnswers: List<OracleAnswer> = listOf(
        // 7 positive
        OracleAnswer("Безперечно так", OracleTone.POSITIVE),
        OracleAnswer("Так, момент вдалий", OracleTone.POSITIVE),
        OracleAnswer("Можеш сміливо діяти", OracleTone.POSITIVE),
        OracleAnswer("Шанси на твоєму боці", OracleTone.POSITIVE),
        OracleAnswer("Однозначно варто", OracleTone.POSITIVE),
        OracleAnswer("Схоже, усе складеться добре", OracleTone.POSITIVE),
        OracleAnswer("Зелене світло", OracleTone.POSITIVE),
        // 7 neutral
        OracleAnswer("Поки що нечітко, спробуй пізніше", OracleTone.NEUTRAL),
        OracleAnswer("Недостатньо даних для висновку", OracleTone.NEUTRAL),
        OracleAnswer("Краще перепитати трохи згодом", OracleTone.NEUTRAL),
        OracleAnswer("Зваж деталі ще раз", OracleTone.NEUTRAL),
        OracleAnswer("Питання відкрите — вирішуй сам", OracleTone.NEUTRAL),
        OracleAnswer("Залежить від твого першого кроку", OracleTone.NEUTRAL),
        OracleAnswer("Можливо, але без гарантій", OracleTone.NEUTRAL),
        // 7 negative
        OracleAnswer("Не розраховуй на це", OracleTone.NEGATIVE),
        OracleAnswer("Краще відмовитися", OracleTone.NEGATIVE),
        OracleAnswer("Відповідь — ні", OracleTone.NEGATIVE),
        OracleAnswer("Ризик зараз завеликий", OracleTone.NEGATIVE),
        OracleAnswer("Малоймовірно", OracleTone.NEGATIVE),
        OracleAnswer("Не найкращий час для цього", OracleTone.NEGATIVE),
        OracleAnswer("Стримайся — умови не на твою користь", OracleTone.NEGATIVE)
    )

    fun flipYesNo(): Boolean = trng.nextBoolean()

    fun askOracle(): OracleAnswer {
        val index = trng.nextInt(oracleAnswers.size)
        return oracleAnswers[index]
    }

    fun pickFromList(items: List<String>, count: Int = 1): List<String> {
        val cleaned = items.map { it.trim() }.filter { it.isNotEmpty() }
        if (cleaned.isEmpty() || count <= 0) return emptyList()
        val actual = minOf(count, cleaned.size)
        val indices = trng.sampleUnique(0, cleaned.lastIndex, actual)
        return indices.map { cleaned[it] }
    }
}
