package com.alea.trng.core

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
}
