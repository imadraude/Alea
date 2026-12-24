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
        OracleAnswer("Точно так", OracleTone.POSITIVE),
        OracleAnswer("Зараз хороший момент", OracleTone.POSITIVE),
        OracleAnswer("Сміливо роби", OracleTone.POSITIVE),
        OracleAnswer("Шанси на твоєму боці", OracleTone.POSITIVE),
        OracleAnswer("Варто спробувати", OracleTone.POSITIVE),
        OracleAnswer("Усе має скластися", OracleTone.POSITIVE),
        OracleAnswer("Так, не тягни", OracleTone.POSITIVE),
        // 7 neutral
        OracleAnswer("Поки не ясно, спитай пізніше", OracleTone.NEUTRAL),
        OracleAnswer("Ще рано судити", OracleTone.NEUTRAL),
        OracleAnswer("Краще перепитати завтра", OracleTone.NEUTRAL),
        OracleAnswer("Придивись до деталей", OracleTone.NEUTRAL),
        OracleAnswer("Вирішуй сам", OracleTone.NEUTRAL),
        OracleAnswer("Залежить від твого кроку", OracleTone.NEUTRAL),
        OracleAnswer("Можливо, але без гарантій", OracleTone.NEUTRAL),
        // 7 negative
        OracleAnswer("Не розраховуй на це", OracleTone.NEGATIVE),
        OracleAnswer("Краще відмовитися", OracleTone.NEGATIVE),
        OracleAnswer("Ні", OracleTone.NEGATIVE),
        OracleAnswer("Занадто ризиковано", OracleTone.NEGATIVE),
        OracleAnswer("Навряд чи", OracleTone.NEGATIVE),
        OracleAnswer("Не зараз", OracleTone.NEGATIVE),
        OracleAnswer("Краще притримати коней", OracleTone.NEGATIVE)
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
