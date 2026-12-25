package com.alea.trng.core

data class PairMatch(
    val first: String,
    val second: String?
)

data class SecretSantaAssignment(
    val giver: String,
    val receiver: String
)

class TeamSplitter(private val trng: TrngEngine) {

    fun shuffleList(items: List<String>): List<String> {
        val mutable = items.map { it.trim() }.filter { it.isNotEmpty() }.toMutableList()
        trng.shuffle(mutable)
        return mutable
    }

    fun splitIntoTeams(items: List<String>, teamCount: Int): List<List<String>> {
        require(teamCount >= 1) { "teamCount must be >= 1" }
        val shuffled = shuffleList(items)
        val teams = List(teamCount) { mutableListOf<String>() }
        for ((index, member) in shuffled.withIndex()) {
            teams[index % teamCount].add(member)
        }
        return teams
    }

    fun makePairs(items: List<String>): List<PairMatch> {
        val shuffled = shuffleList(items)
        if (shuffled.isEmpty()) return emptyList()
        val pairs = mutableListOf<PairMatch>()
        var i = 0
        while (i < shuffled.size) {
            val first = shuffled[i]
            val second = if (i + 1 < shuffled.size) shuffled[i + 1] else null
            pairs.add(PairMatch(first, second))
            i += 2
        }
        return pairs
    }

    /**
     * Generates a single random Hamiltonian cycle (uniform over all (n-1)! cycles)
     * so nobody ever draws themselves and there are no isolated 2-person loops for n >= 3.
     * Returned list stays in original participant order for predictable pass-the-phone flow.
     */
    fun generateSecretSanta(items: List<String>): List<SecretSantaAssignment> {
        val cleaned = items.map { it.trim() }.filter { it.isNotEmpty() }
        if (cleaned.size < 2) return emptyList()
        val n = cleaned.size
        val cycle = (0 until n).toMutableList()
        trng.shuffle(cycle)
        val receiverOf = IntArray(n)
        for (k in 0 until n) {
            val giverIdx = cycle[k]
            val receiverIdx = cycle[(k + 1) % n]
            receiverOf[giverIdx] = receiverIdx
        }
        return List(n) { idx ->
            SecretSantaAssignment(
                giver = cleaned[idx],
                receiver = cleaned[receiverOf[idx]]
            )
        }
    }
}
